#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

# Optional: pass a custom vper folder path as arg 1 to refresh bundled assets before building
if [[ $# -ge 1 && -d "$1" ]]; then
  echo "==> Syncing vper spritesheets from $1 ..."
  mkdir -p app/src/main/assets/vper
  if [[ -d "$1/animations/spritesheets" ]]; then
    mkdir -p app/src/main/assets/vper/animations/spritesheets
    cp -r "$1/animations/spritesheets/"* app/src/main/assets/vper/animations/spritesheets/
  else
    cp -r "$1/"*.png app/src/main/assets/vper/ 2>/dev/null || cp -r "$1/"* app/src/main/assets/vper/
  fi
fi

if [[ -z "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" && ! -f local.properties ]]; then
  for candidate in "$HOME/Android/Sdk" "/usr/lib/android-sdk" "/opt/android-sdk"; do
    if [[ -d "$candidate" ]]; then
      export ANDROID_HOME="$candidate"
      break
    fi
  done
fi

if [[ -z "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" && ! -f local.properties ]]; then
  echo "ERROR: Android SDK not found. Set ANDROID_HOME or create local.properties with sdk.dir=/path/to/Android/Sdk" >&2
  exit 1
fi

chmod +x ./gradlew
echo "==> Running unit tests..."
./gradlew testDebugUnitTest

echo "==> Building Debug APK..."
./gradlew assembleDebug

APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
if [[ -f "$APK_PATH" ]]; then
  mkdir -p dist
  cp "$APK_PATH" "dist/vpet-mobile-debug.apk"
  echo "==> SUCCESS! APK built at:"
  ls -lh "dist/vpet-mobile-debug.apk"
else
  echo "ERROR: Expected APK not found at $APK_PATH" >&2
  exit 1
fi
