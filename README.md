# ChatAir

A native Android chat client that talks to OpenAI-compatible endpoints (ChatGPT, Gemini, Claude, DeepSeek, self-hosted gateways). The UI is Telegram 7.x's messenger interface, carried over from Telegram's `TMessagesProj` — no Telegram account is involved, you just point it at an API address and key.

## Provenance

This repository starts from a working-tree snapshot of [flyun/chatAir](https://github.com/flyun/chatAir) at upstream commit `8f192a4de4a9c0ece6cf1b0e171ddf78956610db` (2025-07-16, "修复自动隐藏推理过程重启失效问题 fix #106 / 增加 gemini-2.5-pro、gemini-2.5-flash 模型", branch `chatair`). It is an independent repository, not a GitHub fork: upstream commit history, tags and screenshot assets are not carried over. Every commit here is maintained locally. See [AGENTS.md](AGENTS.md) for how provenance is tracked.

## Features

- **Native and fast**: a real Android UI instead of a WebView wrapper.
- **Multiple providers**: OpenAI-compatible APIs, Gemini, Claude and DeepSeek, with custom base URLs (OpenRouter, one-api, Ollama, self-hosted gateways).
- **Markdown and code highlighting** for readable answers.
- **Customizable**: system prompts, model choice, temperature, history length, reply length limits.
- **Themes**: dark mode and configurable color schemes.
- **Image input** for vision-capable models.
- **Multilingual**: English, Simplified Chinese, Traditional Chinese, French, Italian, Spanish, German, Dutch, Arabic, Portuguese, Japanese, Korean, Russian, Vietnamese, Indonesian.

## Build

Requirements: JDK 17, Android SDK with `compileSdk 34`, Gradle wrapper included.

```
./gradlew assembleDebug
```

Release builds for the different distribution channels live in `TMessagesProj_App*` modules. Put your own signing config in a local, uncommitted file — never commit keystores or `local.properties`.

## Layout

- `TMessagesProj/` — main app module (UI, chat, settings)
- `TMessagesProj_App*` — per-channel shells
- `openai_api/`, `openai_client/`, `openai_service/` — provider layer
- `markwon-*`, `base/` — Markdown rendering and shared code

## License and credits

GPL-3.0, inherited from upstream — see [LICENSE](LICENSE). Original project and authorship: [flyun/chatAir](https://github.com/flyun/chatAir). Thanks to JetBrains for open-source IDE licences.
