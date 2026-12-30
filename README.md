# Why

**Why** is a local-first native Android digital-wellbeing app. Whenever you open a selected third-party app, Why asks you to pause, state why you're opening it, and choose how long you intend to stay. When time runs out, it asks you to reflect again and complete an escalating friction challenge before continuing—or simply exit back to Home.

Built with **Kotlin**, **Jetpack Compose**, **Room**, **Hilt**, and **Coroutines/Flow**, styled with a custom monochromatic design system inspired by Linear and Nothing OS (no Material 3 defaults, no gradients).

## Core Flow

1. Choose which third-party apps Why monitors (with app icons and per-app escalation badges).
2. Opening a monitored app without an active session triggers an intention prompt (free-text reason + duration `1–60 min`, or **“I don't know”** to return Home without creating a session). Starting a session resumes the underlying monitored app seamlessly.
3. Active session timers count **only foreground-active time** using a monotonic clock; switching away pauses and returning resumes.
4. When time expires, Why requires a reflection and a challenge (Levels `1–5`, per-app escalation, resetting globally after configurable inactivity—default `30 min`).
5. **Exit app** is always available and never completes a pending challenge.
6. Every submitted reason is logged locally and viewable on the **Review** tab with a top-apps bar chart. Why works **100% offline** with zero internet permission.

## Documentation

- [AGENTS.md](AGENTS.md) — Architecture boundaries, invariants, privacy rules, and confirmed decisions.
- [docs/IMPLEMENTATION-PLAN.md](docs/IMPLEMENTATION-PLAN.md) — Step-by-step phased build plan.
- [docs/DESIGN.md](docs/DESIGN.md) — Monochromatic custom Compose design system tokens and direction.
- [docs/INIT.md](docs/INIT.md) — Tech stack, SDK versions, and initial project setup.
- [docs/COMMANDS.md](docs/COMMANDS.md) — CLI and `Makefile` commands for building, testing, and deploying.

## Quick Start

```bash
make help     # List all commands
make build    # Build debug APK
make test     # Run unit tests
make install  # Install to USB-connected Android device
make run      # Launch Why
```
