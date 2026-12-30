# Why — Implementation Plan

Phased, step-by-step plan to build **Why** in strict accordance with [AGENTS.md](../AGENTS.md) and [DESIGN.md](DESIGN.md). No phase starts until the previous phase compiles, passes tests, and is committed cleanly.

---

## Confirmed Product Decisions

- **Challenge Progression:** 5 levels (`1` to `5`), scaling `+1` per completed challenge followed by continued use, capped at `5`.
- **Challenge Pools:** Rich, randomized pool per level with recent-ID history to avoid repeating the same challenge back-to-back:
  - **Level 1 — Punctuated Typing:** Short phrases containing deliberate punctuation (`;`, `:`, `—`, `'`, `&`, `( )`) to break autopilot.
  - **Level 2 — Word Unscramble:** Anagrams of curated words (copy/paste disabled where appropriate).
  - **Level 3 — Mental Math & Patterns:** Multi-step arithmetic and number-sequence puzzles.
  - **Level 4 — Memory Sequence Recall:** Brief symbol/digit sequence flash that hides and must be re-entered in exact order.
  - **Level 5 — Hard Mixed Challenge:** Harder mixed-case punctuated phrases with numbers/symbols or chained brain teasers.
- **Reason Input (initial & post-expiry):** Free-text input with **one** quick-select action: **“I don't know”** (creates no session, does not escalate, navigates Home).
- **Session Duration Bounds:** `1–60` minutes (presets: `2, 5, 10, 15, 30` min + custom input).
- **Global Inactivity Reset:** `5–240` minutes (default `30` min). Single global setting; no per-app reset settings.
- **Platform:** Android `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36`. Local-first, no backend/analytics/network.

---

## Phase 1 — Domain Layer (Pure Kotlin, Zero Android Dependencies)

Define the core models, clock abstraction, repository contracts, and business rules so every invariant is unit-testable in milliseconds.

- **Clock abstractions:**
  - `MonotonicClock` (`elapsedRealtimeMillis()`) for active session timing.
  - `WallClock` (`currentTimeMillis()`) for global inactivity reset tracking & persistence timestamps.
- **Domain models:**
  - `MonitoredApp` (packageName, displayName, isEnabled, addedAtMillis)
  - `AppSettings` (inactivityResetMinutes = 30, darkTheme = true)
  - `SessionState` (Idle, Active, Paused, Expired) with `packageName`, `reason`, `remainingMillis`, `lastResumedMonotonicMillis`, `durationMillis`
  - `EscalationState` (packageName, level in `1..5`, lastUsedWallMillis)
  - `PendingChallenge` (id, packageName, providerId, level, payload, createdAtMillis, isResolved)
  - `ForegroundEvent` (packageName, timestampMonotonicMillis, timestampWallMillis)
- **Domain engines & policies:**
  - `EscalationPolicy`: per-app level increment capped at `5`, global inactivity-reset check using `WallClock`, idempotent completion.
  - `SessionManager`: start, pause, resume, expire, recover-from-persisted-state using `MonotonicClock`. Safely handles duplicate/out-of-order foreground events. Never grants extra time silently.
  - `InterventionCoordinator`: pure decision logic mapping `(ForegroundEvent, SessionState?, PendingChallenge?, MonitoredApps)` → `InterventionAction` (`None`, `ShowIntentionPrompt`, `ResumeSession`, `ShowPendingChallenge`).
- **Tests:** Exhaustive JUnit tests for `SessionManager`, `EscalationPolicy`, and `InterventionCoordinator` covering pause/resume, duplicate events, out-of-order events, idempotent expiry, inactivity reset, max level cap, and process-death recovery.

---

## Phase 2 — Challenge Engine & Extensible Providers

Build the challenge engine independently of app monitoring and session lifecycle.

- **Common contract:** `ChallengeProvider` interface:
  - `id: String`
  - `supportedLevels: Set<Int>`
  - `generate(level: Int, excludeIds: Set<String>): ChallengeInstance`
  - `verify(instance: ChallengeInstance, submission: String): ChallengeResult`
- **Built-in providers (Levels 1–5) with large randomized pools:**
  - `PunctuatedTypingProvider` (Level 1 + hard variant for Level 5)
  - `WordUnscrambleProvider` (Level 2)
  - `MentalMathProvider` (Level 3 — arithmetic & sequence patterns)
  - `MemorySequenceProvider` (Level 4 — flash & recall)
  - `HardMixedProvider` (Level 5 — complex punctuated mixed-case + symbols/numbers)
- **`ChallengeEngine`:**
  - Selects a provider supporting the requested level, excludes recently shown challenge IDs per app, handles provider failures explicitly (never silently bypasses—returns explicit error state offering safe retry or exit).
  - Serializes/deserializes challenge instances so unresolved challenges survive app exit, process death, and service reconnection.
- **Tests:** Unit tests verifying non-repeating selection, level coverage `1..5`, answer normalization/validation, serialization round-trip, and failure fallback behavior.

---

## Phase 3 — Persistence Layer (Room + SQLite + Migrations)

Replace the starter `WhyEntry` table with the production schema using Room with proper migrations (`exportSchema = true`).

- **Entities & DAOs:**
  - `MonitoredAppEntity` / `MonitoredAppDao`
  - `AppSettingsEntity` / `AppSettingsDao` (single row, default inactivity reset `30` min)
  - `ActiveSessionEntity` / `ActiveSessionDao` (persisted `remainingMillis`, `lastResumedMonotonicMillis`, `status`)
  - `EscalationStateEntity` / `EscalationStateDao` (per-package `level` and `lastUsedWallMillis`)
  - `PendingChallengeEntity` / `PendingChallengeDao` (unresolved challenge state + serialized payload)
  - `RecentChallengeEntity` / `RecentChallengeDao` (last N shown challenge IDs per package to prevent repeats)
- **Repositories:** Concrete implementations bound via Hilt `RepositoryModule`.
- **Clean migration:** Provide explicit Room migration or clean v2 schema transition (documenting the starter table removal).
- **Tests:** Repository tests with in-memory/fake DAOs verifying atomic/idempotent updates and recovery snapshots.

---

## Phase 4 — Android Integration Adapters

Isolate all Android framework details behind clean interfaces so domain logic stays pure.

- **Installed Apps Discovery (`InstalledAppsProvider`):** Lists launchable user-installed third-party apps (excluding Why itself) with app labels and icons. Needs `QUERY_ALL_PACKAGES` or `<queries>` intent filter for `ACTION_MAIN` + `CATEGORY_LAUNCHER` (prefer minimal `<queries>` declaration for privacy & Play compliance).
- **Home Navigation (`HomeNavigator`):** Launches `Intent.ACTION_MAIN` + `Intent.CATEGORY_HOME` safely. Never claims another app was killed/force-stopped.
- **Accessibility Service (`WhyAccessibilityService`):**
  - Lightweight event listener filtering to selected package IDs only.
  - Emits `ForegroundEvent`s on `TYPE_WINDOW_STATE_CHANGED`.
  - Reads **only** package metadata — never window text, keystrokes, messages, passwords, or screenshots.
  - Restores persisted state on `onServiceConnected()` and handles disconnection cleanly.
  - Zero business logic inside the service; delegates immediately to `InterventionCoordinator`.
- **Permission & Status Checker (`MonitoringStatusProvider`):** Reports actual Accessibility Service enabled status and handles revocation honestly in the UI.
- **Boot Recovery (`BootReceiver`):** Handles `BOOT_COMPLETED` to trigger state reconciliation/recovery where Android permits.
- **Intervention Launcher (`InterventionPresenter`):** Launches `InterventionActivity` (singleTask/singleInstance-friendly, `excludeFromRecents`) reliably without requiring overlay permission unless needed.

---

## Phase 5 — Presentation Layer (Custom Monochromatic Compose UI)

All screens built exclusively with the existing custom `WhyTheme` components (matte black / off-white, zero gradients, hairline borders, minimal corners, no Material 3 defaults).

- **Main App (Navigation inside Why):**
  1. **Home / Dashboard:** Real-time monitoring status banner (Accessibility active / disabled with direct CTA), active session indicator (if any), quick summary of monitored apps & current escalation levels.
  2. **Monitored Apps Picker:** Searchable list of launchable third-party apps with clean toggle switches to monitor/unmonitor, showing current escalation level badge per app.
  3. **Settings:** Global inactivity-reset duration control (`5–240 min`, default `30 min`), dark/light theme toggle, Accessibility permission explanation & shortcut to Android settings, honest disclosure of Android limitations.
- **Intervention Activity (Triggered over monitored apps):**
  1. **Intention Prompt Screen:** Shows app name, free-text reason input, duration selector (presets `2, 5, 10, 15, 30 min` + custom `1–60 min`), primary **Start session** button, and the single quick-select **“I don't know”** action (exits Home without session or escalation).
  2. **Post-Expiry Reflection + Challenge Screen:** Shows current escalation level (`LVL 1`–`LVL 5`), reflection reason input (with **“I don't know”** / **Exit app**), and the rendered challenge UI for the active provider:
     - Punctuated typing input (paste disabled)
     - Word unscramble input + shuffled letter tiles
     - Mental math / pattern input
     - Memory sequence flash timer + tap/type recall
     - Hard mixed challenge UI
  - **Exit app** is always visible, enabled, and never marks a challenge complete.
  - Safe retry/exit error state if a challenge cannot be generated or restored.
- **ViewModels:** Strictly state-mapping + intent dispatch; no timers, clocks, or escalation rules in UI components.

---

## Phase 6 — Lifecycle, Recovery & Edge-Case Hardening

- Verify monotonic vs wall-clock separation across pause/resume, screen off, and process death.
- Verify unresolved challenges persist across Home exit, task swipe, process kill, and Accessibility Service reconnect.
- Verify duplicate/rapid foreground events never spawn duplicate prompts, duplicate challenges, or double-increment difficulty.
- Add clear Compose UI tests / unit tests for ViewModels and edge cases.
- Verify real-device behavior over USB debugging (`make install`, `make logs`).

---

## Phase 7 — Final Polish & Verification

- Remove temporary starter `WhyEntry` UI/preview code once replaced by real screens.
- Confirm privacy invariants (no network permission, no private text logging, no window content scraping).
- Update `README.md`, `docs/COMMANDS.md` if any new targets/scripts are added.
- Run `make check` (`assembleDebug` + `testDebugUnitTest`) and `make lint`.
- Clean commit history following conventional commit standards.
