# Verre Android (Rust Core + UniFFI + Jetpack Compose)

Native Android remote client for **Verre** supporting both **phones and tablets**, built with a shared pure-Rust protocol & WebSocket core (`verre-proto` + `verre-client` + `verre-mobile-ffi` via UniFFI) and a native Jetpack Compose UI replicating **Verre Remote** (`v0.0.9` / Verre `v0.7.10`) 1:1.

专为控制远程 **Verre** 主机打造的原生 Android（手机 + 平板）客户端：底层采用纯 Rust 协议/网络引擎并通过 UniFFI 桥接至 Jetpack Compose，完整复刻 Verre Remote 桌面端视觉风格与全部核心能力。

## Features

- **Adaptive Phone & Tablet Layout / 手机与平板自适应布局**：
  - **Phone (`< 600dp`)**：单栈流畅导航 + 底部抽屉检查栏（Git / 文件 / 旁白 `/btw` / Raw 日志）。
  - **Tablet (`>= 600dp` / `>= 1024dp`)**：可折叠左侧边栏（Projects + Quick Chats）+ 居中对话阅读区（`780dp`）+ 右侧常驻检查面板，对齐桌面端多栏体验。
- **1:1 Verre Theme & Bilingual UI / 主题与双语切换**：
  - 完整对齐 Verre Light / Dark 语义色板，支持在「设置」中实时切换 **跟随系统 / 浅色 / 深色** 与 **跟随系统 / 简体中文 / English**。
- **Full Verre v0.7.10 Conversation Parity / 完整对话与代理能力**：
  - 流式 Markdown、代码块与彩色 Unified Diff、可点击文件定位、折叠思考/工具调用、Claude Code 内嵌子代理步骤（`subagentItems`）与关联子会话跳转。
  - 交互式 **权限审批（Permission）** 与 **多选/问答（Questions）** 卡片。
  - **单轮分支（Per-turn Fork）**、**整会话分支**、**历史消息编辑/回滚（Rollback / Branch Edit）**、**文件回退（Rewind Files 含 dry-run 预览）**、**`/btw` 旁白追问**、**会话内查找（`threads.find`）**、**删除会话（含子会话预览）** 以及 **Markdown 复制/分享**。
  - 跨 Agent 固定顺序能力槽（`model -> thinking -> mode -> approval`）、`/` 命令补全、`@` 文件与技能补全、相册选图、语音听写（`AudioRecord` -> 主机 Whisper/Voice）、排队/中途引导/打断与断网幂等恢复。
- **Android-Native Integrations / Android 原生能力**：
  - 离线二维码扫码配对（ZXing）+ `#pair=` Deep Link、Android Keystore 加密会话存储、可选后台保活监听通知服务、16 KB 页对齐与 V1+V2+V3 官方 `apksigner` 发布签名。

## Architecture

- `crates/verre-proto`: Wire contract shared with Verre (`PROTOCOL_VERSION = 1`, synced with Verre `v0.7.10`).
- `crates/verre-client`: Pure-Rust thin client SDK (`reqwest` + `tokio-tungstenite` + `rustls(ring)` + `flate2` gzip, heartbeat, exponential backoff reconnect, timeline state machine, PCM16 WAV encoder).
- `crates/verre-mobile-ffi`: UniFFI bridge exposing `VerreMobileClient`, RPC commands, history-edit resolver, subagent step extractor, and Markdown exporter to Kotlin.
- `apps/android`: Native Jetpack Compose app (`dev.verre.mobile`).

## Building Locally

```sh
# 1. Rust checks & tests
cargo test -p verre-client -p verre-mobile-ffi
cargo clippy --workspace --all-targets -- -D warnings

# 2. Cross-compile Rust libraries for Android ABIs
cargo ndk --platform 26 -t arm64-v8a -t armeabi-v7a -t x86_64 \
  -o apps/android/app/src/main/jniLibs \
  build -p verre-mobile-ffi --release

# 3. Generate UniFFI Kotlin bindings
cargo build -p verre-mobile-ffi
cargo run -p verre-mobile-ffi --features bindgen --bin uniffi-bindgen -- \
  generate --library target/debug/libverre_mobile_ffi.so \
  --config crates/verre-mobile-ffi/uniffi.toml \
  --language kotlin --out-dir apps/android/app/src/main/java

# 4. Build & sign Release APK
(cd apps/android && SKIP_GRADLE_RELEASE_SIGNING=true gradle assembleRelease assembleDebug -PverreVersionName=1.0.0 -PverreVersionCode=10000)
./scripts/sign-android.sh \
  apps/android/app/build/outputs/apk/release/app-release-unsigned.apk \
  apps/android/app/build/outputs/apk/release/app-release.apk
```
