#!/usr/bin/env bash
set -euo pipefail

# Align (16 KB page boundary + 4-byte ZIP alignment) and sign an Android release APK
# using the official Android SDK zipalign + apksigner with V1 + V2 + V3 schemes enabled.
#
# Usage:
#   ./scripts/sign-android.sh <input-apk> [output-apk]
#
# Signing credentials are read from environment variables:
#   ANDROID_KEYSTORE_PATH
#   ANDROID_KEYSTORE_PASSWORD
#   ANDROID_KEY_ALIAS
#   ANDROID_KEY_PASSWORD
#
# When ANDROID_KEYSTORE_PATH is unset, this script automatically loads local credentials
# from ${VERRE_SIGNING_INFO:-$HOME/.verre-android-signing/signing-info.txt}.

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
INPUT_APK="${1:-}"
OUTPUT_APK="${2:-$ROOT_DIR/apps/android/app/build/outputs/apk/release/app-release.apk}"

if [[ -z "$INPUT_APK" || ! -f "$INPUT_APK" ]]; then
  echo "Error: input APK not found: ${INPUT_APK:-<empty>}" >&2
  echo "Usage: $0 <input-apk> [output-apk]" >&2
  exit 1
fi

# Auto-load local Android build environment if available.
if [[ -z "${ANDROID_HOME:-}" && -z "${ANDROID_SDK_ROOT:-}" && -f /etc/profile.d/android-build.sh ]]; then
  # shellcheck disable=SC1091
  source /etc/profile.d/android-build.sh
fi

# Auto-load local keystore metadata when CI env vars are not already set.
SIGNING_INFO_FILE="${VERRE_SIGNING_INFO:-$HOME/.verre-android-signing/signing-info.txt}"
if [[ -z "${ANDROID_KEYSTORE_PATH:-}" && -f "$SIGNING_INFO_FILE" ]]; then
  echo "==> Loading local signing config from $SIGNING_INFO_FILE"
  while IFS='=' read -r raw_key raw_val; do
    key="${raw_key#"${raw_key%%[![:space:]]*}"}"
    key="${key%"${key##*[![:space:]]}"}"
    [[ -z "$key" || "$key" == \#* ]] && continue
    val="${raw_val%$'\r'}"
    case "$key" in
      KEYSTORE|ANDROID_KEYSTORE_PATH) ANDROID_KEYSTORE_PATH="$val" ;;
      ALIAS|ANDROID_KEY_ALIAS) ANDROID_KEY_ALIAS="$val" ;;
      PASSWORD)
        ANDROID_KEYSTORE_PASSWORD="${ANDROID_KEYSTORE_PASSWORD:-$val}"
        ANDROID_KEY_PASSWORD="${ANDROID_KEY_PASSWORD:-$val}"
        ;;
      ANDROID_KEYSTORE_PASSWORD) ANDROID_KEYSTORE_PASSWORD="$val" ;;
      ANDROID_KEY_PASSWORD) ANDROID_KEY_PASSWORD="$val" ;;
    esac
  done < "$SIGNING_INFO_FILE"
fi

export ANDROID_KEYSTORE_PATH="${ANDROID_KEYSTORE_PATH:-}"
export ANDROID_KEYSTORE_PASSWORD="${ANDROID_KEYSTORE_PASSWORD:-}"
export ANDROID_KEY_ALIAS="${ANDROID_KEY_ALIAS:-}"
export ANDROID_KEY_PASSWORD="${ANDROID_KEY_PASSWORD:-$ANDROID_KEYSTORE_PASSWORD}"

if [[ -z "$ANDROID_KEYSTORE_PATH" || -z "$ANDROID_KEYSTORE_PASSWORD" || -z "$ANDROID_KEY_ALIAS" || -z "$ANDROID_KEY_PASSWORD" ]]; then
  echo "Error: release signing credentials are missing." >&2
  echo "Set ANDROID_KEYSTORE_PATH, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD" >&2
  echo "or place them in $SIGNING_INFO_FILE." >&2
  exit 1
fi

if [[ ! -f "$ANDROID_KEYSTORE_PATH" ]]; then
  echo "Error: keystore file does not exist: $ANDROID_KEYSTORE_PATH" >&2
  exit 1
fi

SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$SDK_ROOT" && -f "$ROOT_DIR/apps/android/local.properties" ]]; then
  SDK_ROOT="$(sed -n 's/^sdk\.dir=//p' "$ROOT_DIR/apps/android/local.properties" | head -n 1 | tr -d '\r')"
fi

if [[ -z "$SDK_ROOT" || ! -d "$SDK_ROOT/build-tools" ]]; then
  echo "Error: Android SDK build-tools not found (set ANDROID_HOME)." >&2
  exit 1
fi

BUILD_TOOLS="$(find "$SDK_ROOT/build-tools" -mindepth 1 -maxdepth 1 -type d | sort -V | tail -n 1)"
ZIPALIGN="$BUILD_TOOLS/zipalign"
APKSIGNER="$BUILD_TOOLS/apksigner"

if [[ ! -x "$ZIPALIGN" || ! -x "$APKSIGNER" ]]; then
  echo "Error: zipalign/apksigner missing in $BUILD_TOOLS" >&2
  exit 1
fi

mkdir -p "$(dirname "$OUTPUT_APK")"
TMP_DIR="$(mktemp -d)"
trap 'rm -rf "$TMP_DIR"' EXIT

ALIGNED_APK="$TMP_DIR/aligned.apk"
SIGNED_TMP="$TMP_DIR/signed.apk"

echo "==> Aligning APK (16 KB page alignment) with $(basename "$BUILD_TOOLS")/zipalign"
"$ZIPALIGN" -f -P 16 4 "$INPUT_APK" "$ALIGNED_APK"

echo "==> Signing APK (V1 + V2 + V3) with $(basename "$BUILD_TOOLS")/apksigner"
"$APKSIGNER" sign \
  --ks "$ANDROID_KEYSTORE_PATH" \
  --ks-key-alias "$ANDROID_KEY_ALIAS" \
  --ks-pass env:ANDROID_KEYSTORE_PASSWORD \
  --key-pass env:ANDROID_KEY_PASSWORD \
  --v1-signer-name CERT \
  --v1-signing-enabled true \
  --v2-signing-enabled true \
  --v3-signing-enabled true \
  --v4-signing-enabled false \
  --out "$SIGNED_TMP" \
  "$ALIGNED_APK"

mv -f "$SIGNED_TMP" "$OUTPUT_APK"

echo "==> Verifying alignment and signatures"
"$ZIPALIGN" -c -P 16 4 "$OUTPUT_APK"
"$APKSIGNER" verify --verbose --Werr --print-certs "$OUTPUT_APK"

V1_CHECK="$("$APKSIGNER" verify --verbose --min-sdk-version 21 "$OUTPUT_APK" 2>&1)"
for scheme in \
  "Verified using v1 scheme (JAR signing): true" \
  "Verified using v2 scheme (APK Signature Scheme v2): true" \
  "Verified using v3 scheme (APK Signature Scheme v3): true"; do
  if ! grep -Fq "$scheme" <<< "$V1_CHECK"; then
    echo "Error: signature check failed — missing '$scheme'" >&2
    echo "$V1_CHECK" >&2
    exit 1
  fi
done

echo "==> Verified V1 + V2 + V3 signed release APK: $OUTPUT_APK"
