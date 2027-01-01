# AGENTS.md — WHY

## Project purpose

WHY is a native Android digital-wellbeing app. It asks users to pause and state why they are opening selected third-party apps, choose how long they intend to use them, and reflect when that time expires.

WHY introduces increasing friction for repeated continued use. It must help users make intentional choices, not trap or punish them.

Before making changes, read:
- `docs/INIT.md` for the existing project setup and conventions.
- `docs/DESIGN.md` for the approved visual and interaction design.
- `docs/IMPLEMENTATION-PLAN.md` for the phased build plan.

Do not redo initialization, change the established stack, or introduce a competing design system.

## Core user experience

1. Users choose which third-party apps WHY monitors.
2. When a selected app is opened without a valid active session, WHY asks for the user's reason and intended duration.
3. The user can choose **“I don't know”**. In that case, do not create a session; attempt to send the user to the Android Home screen.
4. During a session, its timer counts down only while that monitored app is in the foreground. Switching away pauses the timer; returning resumes the remaining time.
5. When the timer expires, WHY asks the user to reflect again and complete a challenge before continuing.
6. The challenge cannot be skipped to continue using the monitored app. The user must always be able to choose **Exit app**.
7. Exiting does not complete the challenge. If the user returns, the unresolved challenge must appear again.
8. Each completed challenge followed by continued use increases that app's challenge difficulty at its next expiry. Difficulty must have a defined maximum.
9. Escalation is tracked separately for each app. It resets after the app has been unused for the configured inactivity period.
10. The inactivity-reset period is a **global setting**, initially 30 minutes. Users can view and change it in WHY. Do not add per-app reset settings in the initial version.

The exact challenge catalogue and difficulty progression are not finalized. Keep the system extensible; do not assume Wordle, quizzes, or any particular game is the only challenge type.

## Architecture

Keep these responsibilities separate:

- **App monitoring:** Detect foreground app changes using Android's user-enabled Accessibility Service. Filter to selected package IDs and emit events. It must not contain session or challenge business logic.
- **Session management:** Start, pause, resume, and expire sessions. Count only foreground-active time and preserve recoverable state.
- **Intervention coordination:** Decide whether to show the initial intention prompt, resume a session, show a pending challenge, or do nothing.
- **Challenge engine:** Select and manage challenges independently of app monitoring and session timing.
- **Challenge providers:** Implement individual challenge types behind a common contract so new types can be added without rewriting session logic.
- **Escalation policy:** Track difficulty per app, apply the global inactivity reset, and enforce a maximum level.
- **Persistence:** Store monitored apps, settings, session state, escalation state, and unresolved challenge state locally.
- **Android integration:** Isolate Accessibility Service, package discovery, Home action, permission checks, boot recovery, and intervention presentation behind Android-specific adapters.
- **Presentation:** Render the WHY screens and interventions. UI components must not own timer or escalation rules.

Prefer clear interfaces and explicit state transitions. Avoid unnecessary abstraction or building a generic framework before it is needed.

## Android and lifecycle requirements

- Accessibility Service permission is required for the monitoring feature. Explain why it is needed and require the user to enable it explicitly in Android settings.
- Monitoring should restore after reboot where Android permits. Handle service reconnection and process death by restoring persisted state.
- Do not assume Android guarantees that WHY can appear before the target app renders. Optimize for fast detection, test on real devices, and communicate limitations honestly.
- Keep foreground-event handling lightweight: no network calls or expensive work on the detection path.
- Do not use permanent polling as the primary monitoring mechanism.
- Do not assume Accessibility Service permission automatically grants overlay permission. Use an Android-compliant intervention mechanism and request any additional permission only when necessary.
- If permission is revoked or monitoring becomes unavailable, show the actual status in WHY.
- Exit should attempt to navigate Home. Do not force-stop or kill another app, and do not claim it has been closed if only Home navigation occurred.

## State and timing invariants

- A session timer measures foreground-active time; the inactivity reset measures real elapsed inactivity. They are different clocks and must be handled separately.
- Use a monotonic clock for active session timing. Persist enough information to recover correctly after process or service recreation.
- Pause a session when its app leaves the foreground and resume it when that app returns.
- Process duplicate or out-of-order foreground events safely.
- Expiry and challenge completion must be idempotent: duplicate callbacks must not create multiple challenges or increase difficulty twice.
- An unresolved challenge must survive app exit, process death, and service reconnection.
- Exiting is always allowed and never counts as challenge completion.
- “I don't know” creates no session and does not increase escalation.
- A challenge must be completed before the user can continue after expiry.
- Escalation is per application; the inactivity-reset duration is global.
- Never silently grant extra session time or bypass a pending challenge during recovery.

## Privacy and reliability

- Process only the package and event metadata required to detect selected apps.
- Do not collect keystrokes, passwords, messages, screenshots, window text, or unrelated accessibility content.
- Keep core functionality local-first; do not add a backend, analytics service, or network dependency without approval.
- Do not log private intentions or challenge answers.
- Handle missing permissions, service disconnection, unavailable apps, persistence errors, and challenge-provider failures explicitly.
- If a challenge cannot be created or restored, do not silently bypass it. Offer a safe retry or exit path.

## Engineering instructions

- Inspect the existing codebase before changing its structure.
- Follow  `DESIGN.md` and `AGENTS.md`, and the existing project conventions, Update files if any change is not similar to it.
- Keep domain logic independent of Android framework classes where practical.
- Do not put business rules in the Accessibility Service or UI.
- Do not let challenge providers manage session lifecycle.
- Add or update tests for meaningful behaviour changes.
- Test timing, escalation, recovery, and permission behaviour—not just the happy-path UI.
- Do not invent unresolved product decisions. Ask before making choices that materially affect user experience or architecture.
- Use Context7 (when available) to look up version-specific documentation for Jetpack Compose, Room, Hilt, Kotlin, AGP, and Android SDK APIs before implementing or upgrading dependencies.

## Confirmed product decisions

- **Difficulty progression:** 5 levels (`1` to `5`), scaling up one level per completed challenge followed by continued use, capped at `5`.
- **Challenge engine & catalogue:** Extensible `ChallengeProvider` architecture with a large pool of randomized challenges per level (tracking recently shown IDs to avoid back-to-back repeats):
  - Level 1: Punctuated phrase re-typing (deliberate punctuation to slow mindless tapping).
  - Level 2: Word unscramble / anagram puzzle.
  - Level 3: Mental math / number pattern puzzle.
  - Level 4: Memory sequence recall (flash and reproduce in order).
  - Level 5: Hard mixed punctuated phrase / multi-step brain challenge (with mixed case, numbers, and symbols).
- **Reason input (initial & post-expiry):** Free-text input with **one** quick-select option: **“I don't know”** (creates no session, does not escalate, navigates Home).
- **Session duration bounds:** `1–60` minutes (presets `2, 5, 10, 15, 30` minutes + custom value).
- **Global inactivity-reset bounds:** `5–240` minutes (default `30` minutes; single global setting, no per-app reset settings). Acts as a hard cycle cap per app counted from initial session start: when reached, active/extra session time, pending challenges, and escalation all reset to Level 1 and Why asks the initial "Why?" prompt again if the app is currently in use.
- **Daily app open stats:** Every foreground open of a monitored app is recorded locally by calendar date and displayed in the **Review** tab.
- **Time Windows:** Users can create multiple scheduled 24-hour time windows (supporting overnight ranges) on the **Windows** tab with per-app max open count (default `1`) and max session duration (default `1 min`). When a window's open limit is reached for an app, it is strictly blocked with an **Exit app** screen until the window ends.
- **Supported Android baseline:** `minSdk = 26` (Android 8.0), `compileSdk = 36`, `targetSdk = 36`.

## Decisions still open

Do not treat these as finalized:
- Detailed usage statistics and history.
- Device-specific OEM battery/background policy guidance.

When implementation depends on one of these decisions, raise the question rather than silently hard-coding an arbitrary answer. Also, Do not use comments while coding.
Delete any temporary files, scratch scripts, unused starter code, or ad-hoc test files created during development before finishing a task so the repository stays clean.
Commit every code change automatically using clean, professional, descriptive commit messages that follow conventional commit standards. Never push changes to the remote repository unless explicitly instructed. Do not include any `Co-authored-by` or `Authored-by` trailers in commit messages.

