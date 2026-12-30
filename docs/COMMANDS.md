# Commands Reference

Quick reference for setting up, building, testing, and deploying **Why** on Linux using the CLI.

> **Tip:** All common commands are wrapped in the root [Makefile](../Makefile). Run `make help` to list targets.
>
> **Note:** JDK 21 is pinned per-project via `mise.toml`. The `Makefile` automatically uses the `mise` Temurin JDK 21 path. If running `./gradlew` directly without `mise` active, prefix with:
> `JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21.0.13.1+2.0.LTS`

---

## Quick `make` Shortcuts

```bash
make help         # List all available targets
make env          # Check JDK, ADB, and SDK components
make build        # Build debug APK
make release      # Build minified release APK
make build-light  # Build debug APK without daemon (lower RAM)
make clean        # Clean build outputs
make test         # Run unit tests
make lint         # Run Android lint checks
make check        # Build debug APK + run unit tests
make verify       # Full pre-push CI check locally (tests + lint + debug build)
make release-tag TAG=v0.1.0  # Verify locally and create a release tag
make devices      # List connected ADB devices
make install      # Build and install debug APK to phone
make run          # Launch Why on connected phone
make uninstall    # Uninstall Why from connected phone
make scrcpy       # Mirror phone screen
make logs         # Stream logcat for Why only
make logs-err     # Clear logs and watch crashes/errors
make refresh      # Refresh Gradle dependencies and rebuild
make deps         # Print debug runtime dependency tree
```

---

## 1. Environment Check & Init

```bash
# Check pinned JDK (mise) and Android tools
mise current
java -version
adb version

# Check installed SDK components (no emulators/system images)
ls ~/Android/Sdk/platforms ~/Android/Sdk/build-tools

# Re-install minimal SDK packages if ever needed
sdkmanager --sdk_root=$HOME/Android/Sdk \
  "platform-tools" "platforms;android-36" "build-tools;36.0.0"

# Regenerate Gradle wrapper (only if updating Gradle version)
gradle wrapper --gradle-version 8.13
```

---

## 2. Build

```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK (minified & shrunk)
./gradlew assembleRelease

# Build without background Gradle daemon (lower RAM usage)
./gradlew assembleDebug --no-daemon

# Clean build outputs
./gradlew clean
```

Debug APK output path:
`app/build/outputs/apk/debug/app-debug.apk`

---

## 3. Test & Checks

```bash
# Run local unit tests
./gradlew testDebugUnitTest

# Run Android lint checks
./gradlew lintDebug

# Build + run unit tests together
./gradlew assembleDebug testDebugUnitTest
```

---

## 4. Deploy & Run on Physical Device (ADB)

```bash
# Verify phone is connected and authorized via USB debugging
adb devices -l

# Build and install debug APK to connected device
./gradlew installDebug

# Launch the app
adb shell am start -n com.why.app/.MainActivity

# Uninstall the app
adb uninstall com.why.app

# Mirror phone screen to Linux desktop (optional)
scrcpy
```

---

## 5. Debugging & Logs

```bash
# Stream logs for Why only
adb logcat --pid=$(adb shell pidof -s com.why.app)

# Clear old logs and watch crashes / AndroidRuntime errors
adb logcat -c && adb logcat *:E AndroidRuntime:E
```

---

## 6. Common Maintenance

```bash
# Refresh Gradle dependencies
./gradlew --refresh-dependencies assembleDebug

# Inspect dependency tree
./gradlew :app:dependencies --configuration debugRuntimeClasspath
```
