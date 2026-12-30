# Why

Native Android application built with Kotlin, Jetpack Compose, Room, Hilt, and Kotlin Coroutines/Flow using a custom monochromatic design system inspired by Linear and Nothing OS.

## Architecture

Layered MVVM + Repository structure:

- `app/src/main/java/com/why/app/domain/` — Pure Kotlin models (`WhyEntry`) and repository contracts (`WhyEntryRepository`). Zero Android or Room dependencies.
- `app/src/main/java/com/why/app/data/` — Room database (`WhyDatabase`), DAO (`WhyEntryDao`), entity mapping (`WhyEntryEntity`), and repository implementation (`WhyEntryRepositoryImpl`).
- `app/src/main/java/com/why/app/di/` — Hilt modules (`DatabaseModule`, `RepositoryModule`) binding concrete implementations to domain interfaces.
- `app/src/main/java/com/why/app/ui/theme/` — Centralized design tokens (`WhyColors`, `WhyTypography`, `WhySpacing`, `WhyShapes`) and `WhyTheme` provider with animated dark/light switching.
- `app/src/main/java/com/why/app/ui/components/` — Custom Compose primitives (`WhyButton`, `WhyTextField`, `WhyDialog`, `WhyDivider`, `WhyTopBar`, `WhySectionHeader`) built directly on `foundation`/`ui` without Material 3 defaults.
- `app/src/main/java/com/why/app/ui/home/` — Starter Home screen with Room-backed entries, live dark/light toggle, and design system preview.

## Key Architectural Decisions

1. **No Material 3 dependency:** By building directly on Compose `foundation` and `ui` (`BasicText`, `BasicTextField`), the app avoids M3 default styling, ripples, and pill/card shapes completely while keeping the APK smaller.
2. **System sans + monospace fonts first:** Typography tokens are centralized in `WhyTypography` so a custom font family can be swapped in at one location later without touching screens or components.
3. **Dark theme by default, animated switching:** `WhyTheme` exposes `CompositionLocal` tokens and smoothly interpolates color changes with restrained `tween(180ms)` transitions. Zero gradients are used anywhere.
4. **KSP over KAPT:** Room and Hilt both run on KSP for faster incremental builds with Kotlin 2.2.x.
5. **Minimal local SDK footprint:** Built against `compileSdk = 36`, `targetSdk = 36`, `minSdk = 26`, using Temurin JDK 21 and minimal Android SDK components (`cmdline-tools`, `platform-tools`, `platforms;android-36`, `build-tools;36.0.0`). No emulators or system images.

## Build & Deploy

```bash
# Build debug APK
./gradlew assembleDebug

# Run unit tests
./gradlew testDebugUnitTest

# Verify connected physical device
adb devices

# Install debug APK to connected device
./gradlew installDebug
```
