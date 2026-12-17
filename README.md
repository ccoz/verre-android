# Verre Android (Native Remote Thin Client)

Lightweight, high-performance native Android client for Verre built with **Rust + UniFFI + Kotlin / Jetpack Compose**.

It is strictly a **Remote Thin Client**: no local agent runtimes, no bundled Node/WebView, and no Tailscale browser required. Connect directly to your remote Verre host over LAN HTTP, WireGuard/Tailscale IP, HTTPS reverse proxy, or Tailscale Serve.

## Download

Prebuilt APKs are published automatically via GitHub Actions on the [Releases](https://github.com/ccoz/verre-android/releases) page:

- `verre-android-<tag>-release.apk` (recommended: R8-minified + Rust release LTO)
- `verre-android-<tag>-debug.apk`

## Architecture

- **`crates/verre-proto`**: Shared wire contract (`PROTOCOL_VERSION = 1`).
- **`crates/verre-client`**: Pure-Rust remote client SDK (`reqwest` + `tokio-tungstenite` + `rustls` + `flate2` gzip frame decoding, 25s heartbeat, exponential backoff reconnect, `app.presence`, `clientMessageId` idempotency/recovery, timeline `seq` state machine with 32 ms `text_delta` coalescing, and PCM16->WAV voice packaging).
- **`crates/verre-mobile-ffi`**: UniFFI bridge (`cdylib`) exposing `VerreMobileClient`, `FfiClientListener`, and typed DTOs to Kotlin, plus a built-in `uniffi-bindgen` binary.
- **`apps/android`**: Native Material 3 Jetpack Compose UI:
  - Android Keystore encrypted multi-host credential storage (`HostStore`).
  - Offline QR code pairing (`#pair=` links) + manual host & code pairing with idempotent `proposedSession` timeout recovery.
  - Thread list with project filter chips, full-text search (`search.threads`), and new-thread creation.
  - Progressive-disclosure conversation canvas: streaming prose + code blocks, collapsible reasoning and tool calls, interactive Permission & Multi-Question approval cards, fixed-order capability option slots (`model -> thinking -> mode`), `@` file mentions, `/` unrecognized command notice, raw wire log inspection, and host-powered offline voice dictation (`voice.transcribe`).
  - Read-only Git status, colorized Unified Diff viewer, and workspace file preview sheet.
  - Optional lightweight Foreground Service (`VerreMonitorService`) for background approval/completion alerts without FCM or browser push.

## Building an APK

### Prerequisites

1. Rust stable toolchain with Android targets:
   ```sh
   rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android
   cargo install cargo-ndk
   ```
2. Android SDK (API 35), Android NDK, JDK 17, and Gradle (or open `apps/android` in Android Studio).

### Build

```sh
chmod +x scripts/build-android.sh
./scripts/build-android.sh          # Debug APK (arm64-v8a)
./scripts/build-android.sh release  # Release APK (arm64-v8a, armeabi-v7a, x86_64)
```

### Regenerating UniFFI Kotlin bindings only

```sh
cargo build -p verre-mobile-ffi
cargo run -p verre-mobile-ffi --features bindgen --bin uniffi-bindgen -- \
  generate \
  --library target/debug/libverre_mobile_ffi.so \
  --config crates/verre-mobile-ffi/uniffi.toml \
  --language kotlin \
  --out-dir apps/android/app/src/main/java
```

## Connecting to a Remote Verre Host

On your host machine:
1. Open **Settings -> Remote access** (or run `verre serve --port 47600 --remote-url https://...`).
2. Enable **Local or private network** (for LAN / WireGuard / Tailscale IP), **HTTPS reverse proxy**, or **Tailscale Serve**.
3. Click **Pair a device**, then scan the QR code or enter the host address and one-time pairing code in the Verre Android app.
