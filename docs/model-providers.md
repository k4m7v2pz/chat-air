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

### 参考：阿里云 Token Plan（不进设置页）

百炼专属工作区的一种实例，base：`https://token-plan.cn-beijing.maas.aliyuncs.com/compatible-mode/v1`，OpenAI 兼容，路径 `/chat/completions`。同域名下也提供 Anthropic 兼容入口，但本应用不用。这里只做地址留档，不在 APP 里实现专门条目；历史买过的月付 key 已过期，无可用凭据。

### 参考：千问 AI 平台 = 阿里云百炼同一后端

「千问 AI 平台」（`platform.qianwenai.com`）和「阿里云百炼」（`bailian.console.aliyun.com`）看起来是两个平台，控制台界面、左上角品牌都不同，实际是同一套百炼 MaaS 后端的两套皮肤，API Key 互通。

两套控制台各自给出的按量付费 Base URL：

| 入口 | OpenAI 兼容 | Anthropic 兼容 |
| --- | --- | --- |
| 千问 AI 平台 | `https://maas.qianwenaiapi.com/compatible-mode/v1` | `https://maas.qianwenaiapi.com/apps/anthropic` |
| 百炼业务空间（`ws-oyn9d32iuza1973z`，华北2 北京） | `https://ws-oyn9d32iuza1973z.cn-beijing.maas.aliyuncs.com/compatible-mode/v1` | `https://ws-oyn9d32iuza1973z.cn-beijing.maas.aliyuncs.com/apps/anthropic` |

判断依据：

1. **控制台侧行为**：在千问 AI 平台创建一个 API Key，刷新阿里云百炼页面后，同一个 key 就凭空出现在百炼的列表里；反之亦然，说明两边读的是同一份凭证库。
2. **DNS 侧证据**：`dig +short` 两个调用域名，最终都 CNAME 到同一个内网负载均衡 `nlb-223avhe4h1xy7899ry.cn-beijing.nlb.aliyuncsslb.com`，解析到同一组 IP（`47.94.20.201`、`101.201.58.201`）。`maas.qianwenaiapi.com` 是公网短域名，百炼那条是业务空间专属域名，后端是同一套。

OpenAI 兼容路径 `/chat/completions`；Anthropic 兼容路径本应用不接。老的 `dashscope.aliyuncs.com` 域名 2026-09-30 起进入维护、不再支持新特性（仍可使用），新业务用上面的专属域名。

## 已隐藏：Gemini / Claude

代码仍在（`AiModelFetcher` 的 `PROTOCOL_GEMINI`、`PROTOCOL_ANTHROPIC` 分支，`ChangeGoogle*`、`ChangeClaude*` 页面，`UserConfig.loadExtraModels` 的对应号段），但设置页不显示入口。开关是 `ServerSettingActivity.SHOW_GEMINI_CLAUDE`，改成 `true` 即恢复两组行。

隐藏原因：维护者不用这两家，无对应 key，无法验证行为，按“只服务自己”的原则从 UI 撤掉。

若以后要重新接：

- Gemini：`GET <base>/v1beta/models?key=...`，取 `models[].name` 去掉 `models/` 前缀，只保留 `supportedGenerationMethods` 含 `generateContent` 的项。
- Anthropic：`GET <base>/v1/models`，头 `x-api-key` + `anthropic-version: 2023-06-01`。
- 两者的 base 兜底版本可能随模型代数变化，接之前先看官方文档。

## 关于「测试模型」按钮

没有标准的“测试”接口。Chatbox 之类的测试按钮实际是发一条极小 chat 请求，会消耗极少量额度；`/models` 只能验证 key 是否可见模型列表，不代表能调通。

## AtomGit AI（平台自带，按 token 月度免费额度）

- 入口固定：`https://api.gitcode.com/api/v5/`，OpenAI 兼容，**没有 /v1 这一层**；代码里单独走
  `processAtomgitPrefixUrl()`，不要套 OpenAI 那条「补 v1」的规则。
- **域名陷阱**：AI 路由只认 `api.gitcode.com`。`api.atomgit.com` 对同一路径返回 200 但零字节，
  看起来像成功、实际什么都没拿到。
- 模型列表 `GET /models`，对话 `POST /chat/completions`（messages 必须是对象数组）。
- 额度按月按 token 计量（约 2,000,000/月），只约束对话链路；**失败请求同样计费**，
  思考链也算进总量，所以 `max_tokens` 别给太小。
- 这把 key 是 **全 scope 的 AtomGit 用户令牌**（能建仓、改托管设置），不是「只有模型权限」的
  专用 key。UI 里为此加了一段提醒文案，别把它贴进聊天、issue 或仓库。
- 实测可用性（2026-12）：`deepseek-ai/DeepSeek-V4-Flash` 正常；`zai-org/GLM-5.1`、
  `Qwen/Qwen2.5-VL-72B` 会在正文里返回平台错误（ModelArts.81009/81016），属于平台侧没接。
- 偶发 504 是排队超时，重试即可；不要当密钥失效处理。
- 号段：模型 id 1601–1690（`loadExtraModels("Atomgit", 1601)`），预览设置项 `isJudgeByModelAtomgit()`。
