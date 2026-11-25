#!/usr/bin/env bash
set -euo pipefail

# Self-contained Gradle APK build script for Self-Care Hero / BloomQuest.
# Supports building either:
#   - native     : Pure Kotlin + Jetpack Compose Android app (/native)
#   - capacitor  : Capacitor + native AlarmRingingService Android app (/android)
#   - all        : Both native and capacitor APKs (default)

TARGET="${1:-all}"
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

echo "=== Self-Care Hero / BloomQuest Gradle APK Builder ($TARGET) ==="

if ! command -v java >/dev/null 2>&1 || ! command -v javac >/dev/null 2>&1; then
  echo "ERROR: JDK (java/javac) is not installed on PATH. Install JDK 17+ or run via GitHub Actions (.github/workflows/native.yml or build-apk.yml)." >&2
  exit 1
fi

SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$SDK_DIR" ] || [ ! -d "$SDK_DIR" ]; then
  echo "ERROR: ANDROID_HOME / ANDROID_SDK_ROOT is not set to a valid Android SDK directory." >&2
  echo "Set ANDROID_HOME without creating local.properties, or build via GitHub Actions." >&2
  exit 1
fi

if [ -f "$ROOT_DIR/native/local.properties" ] || [ -f "$ROOT_DIR/android/local.properties" ]; then
  echo "WARNING: local.properties detected; CI builds must stay free of machine-specific local.properties." >&2
fi

build_native() {
  echo "--- Building Native Kotlin/Compose APK (/native) ---"
  cd "$ROOT_DIR/native"
  chmod +x gradlew
  ./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon

  local apk_src="app/build/outputs/apk/debug/app-debug.apk"
  if [ ! -f "$apk_src" ]; then
    echo "ERROR: Native debug APK not found at native/$apk_src" >&2
    exit 1
  fi
  mkdir -p dist
  cp "$apk_src" "dist/SelfCareHero-Native-debug.apk"
  sha256sum "dist/SelfCareHero-Native-debug.apk" | tee "dist/SelfCareHero-Native-debug.apk.sha256"
  cd "$ROOT_DIR"
}

build_capacitor() {
  echo "--- Verifying Web & Syncing Capacitor Assets (/android) ---"
  npm run verify:alarm-lock
  npm run build
  rm -rf "$ROOT_DIR/android/app/src/main/assets/public"
  npx cap copy android
  rm -rf "$ROOT_DIR/android/app/src/main/assets/public/downloads"
  rm -rf "$ROOT_DIR/android/app/src/main/assets/public/assets/aistudio"
  rm -f "$ROOT_DIR/android/app/src/main/assets/public/*.zip" "$ROOT_DIR/android/app/src/main/assets/public/*.apk"

  echo "--- Building Capacitor Android APK (/android) ---"
  cd "$ROOT_DIR/android"
  chmod +x gradlew
  ./gradlew testDebugUnitTest assembleDebug --no-daemon

  local apk_src="app/build/outputs/apk/debug/app-debug.apk"
  if [ ! -f "$apk_src" ]; then
    echo "ERROR: Capacitor debug APK not found at android/$apk_src" >&2
    exit 1
  fi
  mkdir -p dist-apk
  cp "$apk_src" "dist-apk/BloomQuest-debug-signed.apk"
  sha256sum "dist-apk/BloomQuest-debug-signed.apk" | tee "dist-apk/BloomQuest-debug-signed.apk.sha256"
  cd "$ROOT_DIR"
}

case "$TARGET" in
  native)
    build_native
    ;;
  capacitor)
    build_capacitor
    ;;
  all)
    build_native
    build_capacitor
    ;;
  *)
    echo "Usage: $0 [native|capacitor|all]" >&2
    exit 1
    ;;
esac

echo "=== APK Build Complete ==="
