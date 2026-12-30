.DEFAULT_GOAL := help

PACKAGE_NAME := com.why.app
MAIN_ACTIVITY := .MainActivity
APK_DEBUG := app/build/outputs/apk/debug/app-debug.apk
MISE_JAVA_HOME := $(HOME)/.local/share/mise/installs/java/temurin-21.0.13.1+2.0.LTS

# Use mise-installed JDK 21 when available, otherwise fall back to existing JAVA_HOME
ifneq ($(wildcard $(MISE_JAVA_HOME)),)
  export JAVA_HOME := $(MISE_JAVA_HOME)
endif

GRADLE := ./gradlew

.PHONY: help env build release build-light clean test lint check verify \
        devices install run uninstall scrcpy logs logs-err refresh deps release-tag

help: ## Show available make targets
	@grep -E '^[a-zA-Z_-]+:.*?## .*$$' $(MAKEFILE_LIST) | \
		awk 'BEGIN {FS = ":.*?## "}; {printf "  \033[36m%-14s\033[0m %s\n", $$1, $$2}'

env: ## Check JDK, ADB, and installed Android SDK components
	@echo "JAVA_HOME=$(JAVA_HOME)"
	@mise current 2>/dev/null || true
	@java -version
	@adb version
	@ls -la $(HOME)/Android/Sdk/platforms $(HOME)/Android/Sdk/build-tools

build: ## Build debug APK
	$(GRADLE) assembleDebug

release: ## Build minified release APK
	$(GRADLE) assembleRelease

build-light: ## Build debug APK without Gradle daemon (lower RAM)
	$(GRADLE) assembleDebug --no-daemon

clean: ## Clean build outputs
	$(GRADLE) clean

test: ## Run local unit tests
	$(GRADLE) testDebugUnitTest

lint: ## Run Android lint checks
	$(GRADLE) lintDebug

check: ## Build debug APK and run unit tests
	$(GRADLE) assembleDebug testDebugUnitTest

verify: ## Run full pre-push CI check locally (tests + lint + debug build)
	$(GRADLE) testDebugUnitTest lintDebug assembleDebug

release-tag: ## Verify locally, create a git tag (e.g. make release-tag TAG=v0.1.0), and push it
	@if [ -z "$(TAG)" ]; then echo "Usage: make release-tag TAG=v0.1.0"; exit 1; fi
	$(MAKE) verify
	git tag -a $(TAG) -m "Release $(TAG)"
	@echo "Tag $(TAG) created. Push with: git push origin $(TAG)"

devices: ## List connected ADB devices
	adb devices -l

install: ## Build and install debug APK to connected device
	$(GRADLE) installDebug

run: ## Launch Why on connected device
	adb shell am start -n $(PACKAGE_NAME)/$(MAIN_ACTIVITY)

uninstall: ## Uninstall Why from connected device
	adb uninstall $(PACKAGE_NAME)

scrcpy: ## Mirror connected Android device screen
	scrcpy

logs: ## Stream logcat output for Why only
	adb logcat --pid=$$(adb shell pidof -s $(PACKAGE_NAME))

logs-err: ## Clear logs and watch errors / AndroidRuntime crashes
	adb logcat -c && adb logcat *:E AndroidRuntime:E

refresh: ## Refresh Gradle dependencies and build debug APK
	$(GRADLE) --refresh-dependencies assembleDebug

deps: ## Print debug runtime dependency tree
	$(GRADLE) :app:dependencies --configuration debugRuntimeClasspath
