#!/usr/bin/env bash
set -euo pipefail

echo "=== 1. Checking / Installing Java & Signing Tools ==="
if ! command -v java >/dev/null 2>&1 || ! command -v javac >/dev/null 2>&1 || ! command -v keytool >/dev/null 2>&1; then
  echo "Installing openjdk-17-jdk-headless..."
  apt-get update -qq
  apt-get install -y --no-install-recommends openjdk-17-jdk-headless zipalign apksigner
fi

echo "Java version:"
java -version

echo "=== 2. Checking / Installing Android SDK (Platform 36 & Build-Tools 36) ==="
export ANDROID_HOME=/opt/android-sdk
export ANDROID_SDK_ROOT=/opt/android-sdk

if [ ! -f "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" ]; then
  echo "Downloading Android cmdline-tools..."
  mkdir -p "$ANDROID_HOME/cmdline-tools"
  curl -sS -o /tmp/cmdline-tools.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
  unzip -q /tmp/cmdline-tools.zip -d "$ANDROID_HOME/cmdline-tools"
  mv "$ANDROID_HOME/cmdline-tools/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
  rm -f /tmp/cmdline-tools.zip
fi

export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"

if [ ! -d "$ANDROID_HOME/platforms/android-36" ] || [ ! -d "$ANDROID_HOME/build-tools/36.0.0" ]; then
  echo "Installing Android platform 36 and build-tools 36.0.0..."
  yes | sdkmanager --licenses >/dev/null 2>&1 || true
  yes | sdkmanager "platforms;android-36" "build-tools;36.0.0"
fi

export PATH="$ANDROID_HOME/build-tools/36.0.0:$PATH"

echo "=== 3. Verifying Permanent Release Keystore ==="
LOCAL_SIGNING_ENV=".local-signing/.env.release-signing"
if [ -f "$LOCAL_SIGNING_ENV" ]; then
  set -a
  # shellcheck disable=SC1090
  source "$LOCAL_SIGNING_ENV"
  set +a
fi

KEYSTORE_PATH="${RELEASE_KEYSTORE_PATH:-.local-signing/cairn-release.keystore}"
KEY_ALIAS="${RELEASE_KEY_ALIAS:-cairn_release}"
KEYSTORE_PASS="${RELEASE_KEYSTORE_PASSWORD:-}"
KEY_PASS="${RELEASE_KEY_PASSWORD:-$KEYSTORE_PASS}"

if [ ! -f "$KEYSTORE_PATH" ]; then
  echo "ERROR: Permanent release keystore not found at $KEYSTORE_PATH." >&2
  echo "Refusing to auto-generate a replacement keystore (OPEN-001 Option B policy)." >&2
  exit 1
fi

if [ -z "$KEYSTORE_PASS" ] || [ -z "$KEY_PASS" ]; then
  echo "ERROR: RELEASE_KEYSTORE_PASSWORD / RELEASE_KEY_PASSWORD must be provided via env or $LOCAL_SIGNING_ENV." >&2
  exit 1
fi

echo "=== 4. Compiling Native Compose Release & Debug APKs ==="
chmod +x native/gradlew

export JAVA_HOME=/usr/lib/jvm/java-17-openjdk-amd64
export RELEASE_KEYSTORE_PATH="$KEYSTORE_PATH"
export RELEASE_KEYSTORE_PASSWORD="$KEYSTORE_PASS"
export RELEASE_KEY_ALIAS="$KEY_ALIAS"
export RELEASE_KEY_PASSWORD="$KEY_PASS"

./native/gradlew -p native assembleRelease assembleDebug --no-daemon --console=plain

RELEASE_APK_SRC="native/app/build/outputs/apk/release/app-release.apk"
DEBUG_APK_SRC="native/app/build/outputs/apk/debug/app-debug.apk"

if [ ! -f "$RELEASE_APK_SRC" ]; then
  echo "ERROR: Release APK was not found at $RELEASE_APK_SRC"
  exit 1
fi

echo "=== 5. Staging Deliverables into public/downloads/ ==="
mkdir -p public/downloads

cp "$RELEASE_APK_SRC" "public/downloads/Cairn-v3.5.0-release.apk"
cp "$RELEASE_APK_SRC" "public/downloads/BloomQuest-v3.5.0-release.apk"
cp "$DEBUG_APK_SRC" "public/downloads/Cairn-v3.5.0-debug.apk"
cp "$DEBUG_APK_SRC" "public/downloads/BloomQuest-v3.5.0-debug.apk"

cd public/downloads
sha256sum Cairn-v3.5.0-release.apk > Cairn-v3.5.0-release.apk.sha256
sha256sum BloomQuest-v3.5.0-release.apk > BloomQuest-v3.5.0-release.apk.sha256
sha256sum Cairn-v3.5.0-debug.apk > Cairn-v3.5.0-debug.apk.sha256
sha256sum BloomQuest-v3.5.0-debug.apk > BloomQuest-v3.5.0-debug.apk.sha256
cd ../..

echo "=== 6. APK Verification (apksigner, aapt2, zip check) ==="
echo "--- apksigner verify release ---"
apksigner verify --print-certs --verbose public/downloads/Cairn-v3.5.0-release.apk

echo "--- aapt2 badging release ---"
aapt2 dump badging public/downloads/Cairn-v3.5.0-release.apk | grep -E "package:|application-label:"

echo "--- Verifying zero webview assets inside native APK ---"
WEB_MATCHES=$(unzip -l public/downloads/Cairn-v3.5.0-release.apk | grep -E "index\.html|assets/web|capacitor" || true)
if [ -n "$WEB_MATCHES" ]; then
  echo "ERROR: Found bundled web assets in native APK!"
  exit 1
else
  echo "Clean pure native binary verified (0 web assets)."
fi

echo "=== 7. Build Completed Successfully ==="
ls -lh public/downloads/*.apk
