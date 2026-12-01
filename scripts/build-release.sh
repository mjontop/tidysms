#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_ROOT"

if [ ! -f "$PROJECT_ROOT/keystore.properties" ] && [ -z "${RELEASE_KEYSTORE_PATH:-}" ]; then
  echo "No keystore.properties found. Generating a persistent local release keystore..."
  bash "$PROJECT_ROOT/scripts/generate-release-keystore.sh"
fi

chmod +x ./gradlew
./gradlew assembleRelease --no-daemon

RELEASE_DIR="$PROJECT_ROOT/app/build/outputs/apk/release"
APK_FILE=$(find "$RELEASE_DIR" -maxdepth 1 -name '*.apk' | head -n 1)
if [ -z "$APK_FILE" ]; then
  echo "Error: No release APK found in $RELEASE_DIR" >&2
  exit 1
fi

SDK_DIR="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -n "$SDK_DIR" ] && [ -d "$SDK_DIR/build-tools" ]; then
  APKSIGNER=$(find "$SDK_DIR/build-tools" -name apksigner | sort -V | tail -n 1 || true)
  if [ -n "$APKSIGNER" ]; then
    "$APKSIGNER" verify --verbose --print-certs "$APK_FILE"
  fi
fi

APK_BASENAME=$(basename "$APK_FILE")
(cd "$RELEASE_DIR" && sha256sum "$APK_BASENAME" > SHA256SUMS.txt)
echo "Release APK: $APK_FILE"
cat "$RELEASE_DIR/SHA256SUMS.txt"
