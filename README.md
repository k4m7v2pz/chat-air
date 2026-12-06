# ChatAir

面向大模型 API 的 Android 聊天客户端。界面沿用 Telegram 7.x 自绘的 Messenger，来自 Telegram 的 `TMessagesProj` 骨架；不涉及 Telegram 账号，配置 API 地址与密钥即可使用。

## 来源

本仓库以 [flyun/chatAir](https://github.com/flyun/chatAir) 上游提交 `8f192a4de4a9c0ece6cf1b0e171ddf78956610db`（2025-07-16，*修复自动隐藏推理过程重启失效问题 fix #106 / 增加 gemini-2.5-pro、gemini-2.5-flash 模型*，分支 `chatair`）的工作树快照为起点。它是独立仓库，不是 GitHub fork——上游的提交历史、tag 与截图素材都没有带过来，此后的每次提交均由本仓库维护。溯源方式见 [AGENTS.md](AGENTS.md)。

## 功能

- **流畅**：Java 直绘 View，不使用 WebView，也不套跨平台框架。
- **多后端**：支持 OpenAI 兼容接口、Gemini、Claude、DeepSeek，可换 OpenRouter / one-api / Ollama 等自定义服务器地址。
- **专业**：Markdown 渲染与代码高亮。
- **定制**：自定义 Prompt、模型、温度、历史记录与回复长度限制。
- **主题**：暗黑模式与自定义配色。
- **识图**：支持图片输入（需模型具备视觉能力）。
- **界面语言**：简体中文（默认，不跟随系统语言）；英文仅作缺失文案兜底，其余语种资源已移除

## 构建

需要 JDK 17 与 `compileSdk 34` 的 Android SDK，仓库自带 Gradle wrapper：

```
./gradlew assembleDebug
```

各发行渠道的壳工程在 `apps/` 下的 afat、huawei、hockeyapp 模块。签名配置请放本地未纳入版本控制的文件，不要提交 keystore 或 `local.properties`。

## 目录

- `lib/telegram-core/` —— 应用主体（UI、聊天、设置）
- `apps/afat`、`apps/huawei`、`apps/hockeyapp` —— 各渠道壳工程
- `lib/openai-api/`、`lib/openai-client/`、`lib/openai-service/` —— 模型接口层
- `markwon-*`、`base/` —— Markdown 渲染与公共代码

## 许可与致谢

GPL-3.0，继承自上游，全文见 [LICENSE](LICENSE)。修改声明、第三方组件许可位置与源代码获取方式见 [NOTICE.md](NOTICE.md)。原作者与项目：[flyun/chatAir](https://github.com/flyun/chatAir)、Telegram for Android（Nikolai Kudashov）。开发过程主要靠各家 AI Agent 平台完成，感谢这些平台在项目期间提供的免费额度与对话能力（不逐一点名，也不代表任何背书关系）。
