Initialize a new native Android project under the folder **Why**.
The name of the project or application is **Why**. 

### Technology stack
- Kotlin
- Jetpack Compose
- Gradle with Kotlin DSL
- Room + SQLite
- Kotlin Coroutines and Flow
- MVVM architecture with Repository pattern
- Hilt for dependency injection

### Development environment
- Development machine: Linux.
- Do not install the full Android Studio IDE (It should be already there, But not necessary).
- Do not install Android emulator images, virtual devices or mobile system images.
- Reuse existing Android SDK, JDK and command-line tooling wherever possible.
- Use Gradle CLI to build and run the application.
- For development, use Linux desktop tooling and deploy directly to my physical Android phone through USB debugging (I will test the USB Debugging with android, Do not need to do it automatically).
- Ensure ADB detects the connected device.
- Do not install unnecessary SDK components or emulator dependencies.

### Confirmed Project Configuration
- Application name: **Why**
- Package name / `applicationId`: `com.why.app`
- `minSdk`: `26` (Android 8.0)
- `compileSdk` / `targetSdk`: `36`
- JDK: Temurin JDK 21 (installed via `mise`)
- Android SDK location: `$HOME/Android/Sdk` (minimal install: `cmdline-tools`, `platform-tools`, `platforms;android-36`, `build-tools;36.0.0`; no emulator or system images)
- Gradle: Wrapper (`./gradlew`) — no global Gradle install required
- Starter screen: Minimal Home screen + Design System preview & dark/light theme toggle, wired to a Room + Hilt starter entity (`WhyEntry`)

### Project requirements
1. Initialize a clean, maintainable Android project.
2. Separate UI, domain and data layers.
3. Configure Room database.
4. Set up Hilt dependency injection.
5. Configure Kotlin Coroutines and Flow.
6. Configure AndroidManifest and necessary permissions.
7. Set up Git and `.gitignore`.
8. Ensure the application builds successfully using Gradle CLI.
9. Verify deployment to a physical Android device through ADB.

### Design Specifications
A Custom design system inspired by Linear + Nothing OS.
- Matte black / off-white palette.
- Minimal typography.
- No excessive rounded Material-style cards.
- Thin borders and subtle separators.
- Smooth, restrained animations.
- Custom buttons, dialogs and input fields.

### Constraints
- Android-only; no Flutter or React Native.
- No backend, authentication or cloud database.
- Do not implement monitoring or overlay functionality yet.
- Avoid unnecessary dependencies and over engineering.
- Use stable, compatible dependency versions.
- Explain important architectural decisions.

**First inspect my existing Linux development environment. Do not reinstall tools that are already available.**
