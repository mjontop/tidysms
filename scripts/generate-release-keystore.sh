#!/usr/bin/env bash
set -euo pipefail

PROJECT_ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
KEYSTORE_FILE="${1:-release.keystore}"
ALIAS="${2:-tidysms}"
KEYSTORE_PATH="$PROJECT_ROOT/$KEYSTORE_FILE"
PROPS_PATH="$PROJECT_ROOT/keystore.properties"

if [ -f "$KEYSTORE_PATH" ] && [ "${FORCE:-0}" != "1" ]; then
  echo "Release keystore already exists at: $KEYSTORE_PATH"
  echo "Set FORCE=1 to overwrite (WARNING: changing keys prevents upgrading existing installs)."
  exit 0
fi

if ! command -v keytool >/dev/null 2>&1; then
  echo "Error: keytool not found. Install JDK 17+ or set JAVA_HOME." >&2
  exit 1
fi

PASSWORD=$(LC_ALL=C tr -dc 'A-Za-z0-9' </dev/urandom | head -c 32)

keytool -genkeypair -v \
  -keystore "$KEYSTORE_PATH" \
  -storetype PKCS12 \
  -alias "$ALIAS" \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -storepass "$PASSWORD" \
  -keypass "$PASSWORD" \
  -dname "CN=Tidy SMS, OU=Open Source, O=Tidy SMS, L=Global, ST=Global, C=US"

cat > "$PROPS_PATH" <<EOF
storeFile=$KEYSTORE_FILE
storePassword=$PASSWORD
keyAlias=$ALIAS
keyPassword=$PASSWORD
EOF

echo ""
echo "Generated $PROPS_PATH (gitignored)."
keytool -list -v -keystore "$KEYSTORE_PATH" -storepass "$PASSWORD" -alias "$ALIAS" | grep -m1 "SHA256:" || true
echo ""
echo "Add these 4 GitHub Repository Secrets to sign GitHub Releases with the same key:"
echo "  RELEASE_KEY_ALIAS         = $ALIAS"
echo "  RELEASE_KEYSTORE_PASSWORD = $PASSWORD"
echo "  RELEASE_KEY_PASSWORD      = $PASSWORD"
echo "  RELEASE_KEYSTORE_BASE64   = $(base64 < "$KEYSTORE_PATH" | tr -d '\n')"
