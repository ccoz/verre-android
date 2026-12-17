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
#   ./scripts/build-android.sh release    # builds release APK for all ABIs (arm64-v8a, armeabi-v7a, x86_64)

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MODE="${1:-debug}"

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
    -t arm64-v8a \
    -t armeabi-v7a \
    -t x86_64 \
    -o "$JNI_OUT" \
    build -p verre-mobile-ffi --release

  echo "==> Generating UniFFI Kotlin bindings"
  cargo build -p verre-mobile-ffi --release
  cargo run -p verre-mobile-ffi --features bindgen --bin uniffi-bindgen -- \
    generate \
    --library target/release/libverre_mobile_ffi.so \
    --config crates/verre-mobile-ffi/uniffi.toml \
    --language kotlin \
    --out-dir "$KOTLIN_OUT"

  echo "==> Assembling release APK"
  (cd apps/android && gradle assembleRelease)
else
  echo "==> Building verre-mobile-ffi (debug, arm64-v8a)"
  cargo ndk \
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
fi

echo "==> Done! APK output is under apps/android/app/build/outputs/apk/"
