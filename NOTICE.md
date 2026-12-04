# NOTICE

本文件用于满足 GPL-3.0 的信息保留与修改声明要求，并给出第三方组件的许可位置。

## 本仓库的许可

本仓库整体按 GNU General Public License v3.0 发布，全文见 [LICENSE](LICENSE)。本仓库新增的代码同样以 GPL-3.0 授权，不引入任何附加限制。

## 来源与修改声明

- 上游项目：[flyun/chatAir](https://github.com/flyun/chatAir)，其自身派生自 Telegram for Android（Copyright Nikolai Kudashov）。
- 基线提交：`8f192a4de4a9c0ece6cf1b0e171ddf78956610db`（2025-07-16，分支 `chatair`）。
- 修改说明：本仓库自 2026-12-04 起，以该提交的工作树快照为起点独立维护。**原作品已被修改**：改写了 README 与 AGENTS.md、移除了 `ScreenShots/` 图文素材、不再携带上游的提交历史与 tag。此后所有改动均记录在本仓库的提交历史中。
- 版权与作者署名声明（源文件头部的著作权与许可注释）予以保留，未作删改。

## 第三方组件

以下组件随仓库分发，各自许可证文本随源码位于对应目录，未作修改地保留：

| 组件 | 位置 | 许可 |
|------|------|------|
| BoringSSL | `lib/telegram-core/jni/boringssl/` | OpenSSL/ISC 风格，见目录内 `LICENSE` |
| FFmpeg | `lib/telegram-core/jni/ffmpeg/` | LGPL-2.1+，若构建时启用 `--enable-gpl` 则为 GPL；见 `COPYING.*` 与 `LICENSE.md` |
| SQLite | `lib/telegram-core/jni/sqlite/` | 公有领域 |
| Opus | `lib/telegram-core/jni/opus/` | BSD，见 `COPYING` |
| libwebp | `lib/telegram-core/jni/libwebp/` | BSD，见 `COPYING` |
| mozjpeg | `lib/telegram-core/jni/mozjpeg/` | IJG/BSD 风格 |
| rlottie | `lib/telegram-core/jni/rlottie/` | 见 `licenses/` 下各文件 |
| WebRTC / tgcalls 相关 | `lib/telegram-core/jni/voip/`、`lib/telegram-core/jni/third_party/` | BSD 等，见各子目录 `LICENSE`/`COPYING` |
| ExoPlayer | `lib/telegram-core/jni/exoplayer/` | Apache-2.0 |
| Markwon | `lib/markwon-*/` | Apache-2.0 |
| OkHttp / Retrofit / RxJava / Jackson | Gradle 依赖 | Apache-2.0 |

新增依赖时必须选择与本仓库 GPL-3.0 兼容的许可证，并在本表补一行。

## 获取源代码

本仓库即对应源代码。分发本软件的二进制（APK）时，须同时提供本仓库在对应构建提交上的完整源代码，或提供书面要约与获取途径；不得对接收者施加 GPL 之外的额外限制。构建方式见 [README.md](README.md) 的「构建」一节。
