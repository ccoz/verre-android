#!/usr/bin/env bash
set -euo pipefail

# Build the native Android thin client (Rust core + UniFFI + Jetpack Compose APK).
#
# Requirements:
#   - Rust toolchain with targets: aarch64-linux-android, armv7-linux-androideabi, x86_64-linux-android
#   - cargo-ndk (`cargo install cargo-ndk`)
#   - Android SDK + NDK (ANDROID_HOME & ANDROID_NDK_HOME)
#   - JDK 17 + Gradle (or Android Studio)
#
# Usage:
#   ./scripts/build-android.sh            # builds debug APK (arm64-v8a by default for fast iteration)
#   ./scripts/build-android.sh release    # builds signed release APK (V1+V2+V3) for all ABIs

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MODE="${1:-debug}"

# Auto-load local Android/Rust toolchain environment when invoked from a non-login shell.
if [[ -z "${ANDROID_HOME:-}" && -f /etc/profile.d/android-build.sh ]]; then
  # shellcheck disable=SC1091
  source /etc/profile.d/android-build.sh
fi
if ! command -v cargo >/dev/null 2>&1 && [[ -f "$HOME/.cargo/env" ]]; then
  # shellcheck disable=SC1091
  source "$HOME/.cargo/env"
fi

cd "$ROOT_DIR"

if ! command -v cargo-ndk >/dev/null 2>&1; then
  echo "Error: cargo-ndk is not installed. Run: cargo install cargo-ndk" >&2
  exit 1
fi

JNI_OUT="$ROOT_DIR/apps/android/app/src/main/jniLibs"
KOTLIN_OUT="$ROOT_DIR/apps/android/app/src/main/java"

if [ "$MODE" = "release" ]; then
  echo "==> Building verre-mobile-ffi (release, arm64-v8a + armeabi-v7a + x86_64)"
  cargo ndk \
    --platform 26 \
    -t arm64-v8a \
    -t armeabi-v7a \
    -t x86_64 \
    -o "$JNI_OUT" \
    build -p verre-mobile-ffi --release

  echo "==> Generating UniFFI Kotlin bindings"
  cargo build -p verre-mobile-ffi
  cargo run -p verre-mobile-ffi --features bindgen --bin uniffi-bindgen -- \
    generate \
    --library target/debug/libverre_mobile_ffi.so \
    --config crates/verre-mobile-ffi/uniffi.toml \
    --language kotlin \
    --out-dir "$KOTLIN_OUT"

  echo "==> Assembling unsigned release APK"
  GRADLE_ARGS=()
  if [[ -n "${VERRE_VERSION_NAME:-}" ]]; then
    GRADLE_ARGS+=("-PverreVersionName=${VERRE_VERSION_NAME}")
  fi
  if [[ -n "${VERRE_VERSION_CODE:-}" ]]; then
    GRADLE_ARGS+=("-PverreVersionCode=${VERRE_VERSION_CODE}")
  fi
  (cd apps/android && SKIP_GRADLE_RELEASE_SIGNING=true gradle assembleRelease "${GRADLE_ARGS[@]}")

  UNSIGNED_APK="$ROOT_DIR/apps/android/app/build/outputs/apk/release/app-release-unsigned.apk"
  SIGNED_APK="$ROOT_DIR/apps/android/app/build/outputs/apk/release/app-release.apk"
  "$ROOT_DIR/scripts/sign-android.sh" "$UNSIGNED_APK" "$SIGNED_APK"
  rm -f "$UNSIGNED_APK"
  echo "==> Done! Signed release APK: $SIGNED_APK"
else
  echo "==> Building verre-mobile-ffi (debug, arm64-v8a)"
  cargo ndk \
    --platform 26 \
    -t arm64-v8a \
    -o "$JNI_OUT" \
    build -p verre-mobile-ffi

  echo "==> Generating UniFFI Kotlin bindings"
  cargo build -p verre-mobile-ffi
  cargo run -p verre-mobile-ffi --features bindgen --bin uniffi-bindgen -- \
    generate \
    --library target/debug/libverre_mobile_ffi.so \
    --config crates/verre-mobile-ffi/uniffi.toml \
    --language kotlin \
    --out-dir "$KOTLIN_OUT"

  echo "==> Assembling debug APK"
  (cd apps/android && gradle assembleDebug)
  echo "==> Done! Debug APK: $ROOT_DIR/apps/android/app/build/outputs/apk/debug/app-debug.apk"
fi
