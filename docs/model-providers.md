# 模型服务商支持情况

chat-air 只保留实际在用的服务商出现在设置页；其余代码留在仓库里但 UI 不展示。

## 当前展示（设置 → API 服务器设置）

| 服务商 | 服务器地址 | 协议 |
| --- | --- | --- |
| OpenAI 及兼容 | 用户自填（可留空用默认） | OpenAI Chat Completions |
| DeepSeek | `https://api.deepseek.com` | OpenAI 兼容 + `thinking` / `reasoning_effort` |
| 千问 | `https://maas.qianwenaiapi.com/compatible-mode/v1/` | OpenAI 兼容 |
| 百炼 | 留空 → `https://dashscope.aliyuncs.com/compatible-mode/v1/`；专属 `https://{workspaceId}.cn-beijing.maas.aliyuncs.com/compatible-mode/v1/` | OpenAI 兼容 |

模型名一律不内置：只在设置页「模型列表」里通过接口拉取，或手动添加；拉回来的条目可重命名（只改显示名）与删除。

## 已隐藏：Gemini / Claude

代码仍在（`AiModelFetcher` 的 `PROTOCOL_GEMINI`、`PROTOCOL_ANTHROPIC` 分支，`ChangeGoogle*`、`ChangeClaude*` 页面，`UserConfig.loadExtraModels` 的对应号段），但设置页不显示入口。开关是 `ServerSettingActivity.SHOW_GEMINI_CLAUDE`，改成 `true` 即恢复两组行。

隐藏原因：维护者不用这两家，无对应 key，无法验证行为，按“只服务自己”的原则从 UI 撤掉。

若以后要重新接：

- Gemini：`GET <base>/v1beta/models?key=...`，取 `models[].name` 去掉 `models/` 前缀，只保留 `supportedGenerationMethods` 含 `generateContent` 的项。
- Anthropic：`GET <base>/v1/models`，头 `x-api-key` + `anthropic-version: 2023-06-01`。
- 两者的 base 兜底版本可能随模型代数变化，接之前先看官方文档。

## 关于「测试模型」按钮

没有标准的“测试”接口。Chatbox 之类的测试按钮实际是发一条极小 chat 请求，会消耗极少量额度；`/models` 只能验证 key 是否可见模型列表，不代表能调通。