# AGENTS.md

> **红线**：本仓库所有 Python 操作走 `uv`（`uv run` / `uv add` / `uv sync`），禁止 `python3`、`pip`。理由与写法见下方「Python 工具链」。

本文件给在本仓库里工作的 agent 看：说清这个仓库从哪来、边界在哪、改动怎么记。

## 来源与基线（必读）

本仓库是 [flyun/chatAir](https://github.com/flyun/chatAir) 的派生版本，不是原创项目。

- 上游仓库：`https://github.com/flyun/chatAir`
- 上游基线提交：`8f192a4de4a9c0ece6cf1b0e171ddf78956610db`（短哈希 `8f192a4`）
- 该提交时间与说明：2025-07-16 08:22:09 +0800，*修复自动隐藏推理过程重启失效问题 fix #106 / 增加 gemini-2.5-pro、gemini-2.5-flash 模型*
- 基线所在上游分支：`chatair`

本仓库由该提交的**工作树快照**重新起史：本仓库的首次提交即基线内容（去掉了 `ScreenShots/` 图文素材与上游历史），不带上游的提交链、tag，也不是 GitHub 意义上的 fork（没有 fork 关系，只是一个独立仓库）。此后所有提交都是本仓库的改动。

上游仍是只读参考，不要把本仓库的改动当成上游行为来描述。

### 判断某段代码是不是我们改的

本仓库历史从"基线快照"这一次提交开始，所以**本仓库的每一次提交都是我们的改动**，首个提交（`git log --reverse --oneline | head -1`）等于上游基线内容。要确认某个文件与上游是否一致，先拿到上游对象：

```
git remote add upstream https://github.com/flyun/chatAir.git 2>/dev/null || true
git fetch upstream
```

然后：

- 工作树/HEAD 与基线比较：`git diff 8f192a4de4a9c0ece6cf1b0e171ddf78956610db -- <路径>`
- 本仓库自有改动列表：`git log --oneline`（全部都是）
- 上游后来又改了什么（仅参考，不要自动合入、也不要把上游提交并进本仓库历史）：`git log 8f192a4..upstream/chatair --oneline`

注意：本仓库历史**不以上游提交为父**，`8f192a4..HEAD` 这类区间写法在本仓库里不成立，别拿来判断归属。

### 溯源纪律

- 任何面向用户的改动说明、提交信息、对外文档，凡涉及"哪些是上游的、哪些是我们加的"，都以基线 `8f192a4de4a9c0ece6cf1b0e171ddf78956610db` 为分界线表述，不要含糊成"原项目"。
- 保持单一线性历史：不要为了"看起来像上游"而把上游提交、tag 合进来，也不要改写首个提交。
- 不要删除上游署名、GPL-3.0 许可文本这类来源信息。

## 仓库概况

ChatAir 是原生 Android 客户端（ChatGPT / Gemini / Claude / DeepSeek 等），基于 Telegram 的 `TMessagesProj` 骨架改造。

- 主模块：`lib/telegram-core/`（应用主体与 UI，Gradle 模块 id 仍为 `:TMessagesProj`）
- 各渠道壳工程：`apps/afat/`、`apps/huawei/`、`apps/hockeyapp/`（模块 id 仍为 `:TMessagesProj_App***`）
- API 层：`lib/openai-api/`、`lib/openai-client/`、`lib/openai-service/`
- Markdown 渲染：`lib/markwon-*`、`lib/base/`
- 界面语言只有两套：`res/values-zh/`（简体中文，**主维护**）与 `res/values/`（英文，**冻结**，只作缺失文案兜底，不追求措辞质量、不回头修老文案）。默认语言固定简体中文（`LocaleController` 不跟随系统语言），不要恢复其他语种目录。
- 新增字符串：先写准中文；`values/` 里补一条英文占位（可以直译或与中文同形），保证不漏 key 即可。中文文案改动不需要同步润色英文。
- 模拟器：`scripts/emu-start.sh` 经 launchd（`local.chat-air.emu`）后台启动 echo-test，不要再用 Terminal.app 手动拉起
- 工具脚本：`scripts/apk-diff.py`（比对两个 APK）、`scripts/apk-from-bundle.py`（从 AAB 还原 APK）、`scripts/emu-start.sh`（启动模拟器）；仓库根只放构建脚本与文档
- 构建脚本：Gradle 7.x + AGP 7.2.2，`compileSdk 34`、`minSdk 19`、`versionName` 见 `lib/telegram-core/build.gradle`
- 体积大头：`lib/telegram-core/`（约 380 MB，含 Telegram 骨架的 native 库与资源）；`ScreenShots/` 图文素材已在本仓库中移除，不要重新加回来

## 代码地图（改代码先看这里）

Java/Kotlin 的包名必须和目录一一对应，`org.telegram.*`、`com.theokanning.openai.*` 这类包路径不要动，动了编译就断。命名规范只作用于"我们自己新建的"目录和脚本。

- 应用入口：`lib/telegram-core/src/main/java/org/telegram/ui/LaunchActivity.java`
- 抽屉菜单项：`.../org/telegram/ui/Adapters/DrawerLayoutAdapter.java`
- AI 请求主链路（组装请求、流式回调、写回消息、工具块解析）：`.../org/telegram/messenger/SendMessagesHelper.java`
- 消息渲染（气泡、思考过程、Markdown）：`.../org/telegram/messenger/MessageObject.java`
- 本地长期记忆：`lib/telegram-core/src/main/java/org/telegram/chatair/ChatAirMemory.java`（SharedPreferences `air_memory.xml`）
- **自有代码统一放 `org.telegram.chatair` 包**：目前只有 `ChatAirMemory`，以后新增的工具协议、提示词模板等也放这里，与上游 `org.telegram.*` 代码分开，方便溯源和同步上游
- 服务商接入（每个服务商 = 一组 key + server + 模型号段 + LLMType）：新增一家要同时改 `UserConfig`（默认地址/字段/存取/`initXxx` 模型列表/`isJudgeByModelXxx`）、`NotificationCenter`（updateXxxApiKey/Server）、`SendMessagesHelper`（观察者、初始切换、`sendMessageXxx`、`switch` 分支）、`ServerSettingActivity`、两个 `ChangeXxxApiKey/ServerActivity`、`lib/openai-service` 的 `LLMType` 与 `OpenAiService.switchXxx`。现有号段：OpenAI 1-30、Gemini 8xx、Claude 9xx、DeepSeek 5xx、千问 6xx。
- 百炼（阿里云）也走 OpenAI 兼容，`LLMType.bailian`，模型号段 7xx。服务器地址默认**留空**，运行时由 `UserConfig.getApiServerBailian()` 回落到公用域名 `https://dashscope.aliyuncs.com/compatible-mode/v1/`；用户填业务空间专属域名 `https://{workspaceId}.{region}.maas.aliyuncs.com/compatible-mode/v1/` 则优先用填的。`{workspaceId}`（形如 `ws-oyn9d32iuza1973z`）是每人不同的空间 ID，属于半敏感信息，**只放 App 设置或 `secrets/`，绝不进仓库、文档、提交信息**。Anthropic 兼容入口 `.../apps/anthropic` 同样未接入。
- 千问（Qwen）走 OpenAI 兼容：默认地址 `https://maas.qianwenaiapi.com/compatible-mode/v1/`，`LLMType.qwen` 在 `processPrefixUrl` 里与 `openAi`/`deepseek` 同样处理，自动补 `chat/completions/`。**未接入**千问的 Anthropic 兼容入口 `https://maas.qianwenaiapi.com/apps/anthropic`（要用得另接 anthropic 协议分支）；key 申请页 `https://platform.qianwenai.com/home/api-keys`。
- 模型名一律不进 UI / 代码 / 文档：**所有服务商的内置模型表已清空**（OpenAI/Gemini/Claude/DeepSeek/千问/百炼），`initAiModelList` 只加载用户拉取或手输的模型 + 「自定义模型」。`defaultAiModel = 0`；旧配置里指向已删内置 id 的 `aiModel` 会在 `loadConfig` 里自动落到 0。用户通过「API 服务器设置 → 某服务商 → 模型列表」从服务端拉取，`org.telegram.chatair.AiModelFetcher` 按协议取：OpenAI 兼容 `GET <base>/models`（Bearer）、Gemini `GET <base>/v1beta/models?key=`（取 `models[].name` 去掉 `models/` 前缀、只留支持 `generateContent` 的）、Anthropic `GET <base>/v1/models`（`x-api-key` + `anthropic-version: 2023-06-01`）。拉取只代表"key 能看见"，不代表可调，手输的自定义模型必须一直保留。
- 拉来的模型存 `SharedPreferences`（`extraModels<OpenAi|Deepseek|Qwen|Bailian|Google|Claude>`），每行 `id` 或 `id<TAB>别名`；**id 永远是发给服务端的真名，改名只改别名**。「校验密钥」这类探活也不能写死型号，统一走 `org.telegram.chatair.ChatAirModels.firstModel(account, provider)` 取用户自己的第一条，没有就提示先去模型列表添加。号段：1001+/1101+/1201+/1301+/1401+/1501+，改号段时同步 `isJudgeByModelXxx` 的区间判断。列表页 `org.telegram.ui.AiModelListActivity` 点按勾选、长按可改名/删除。
- DeepSeek 思考模式（对照官方 `guides/thinking_mode` 与 `api/create-chat-completion`，2026-12）：请求体顶层 `thinking:{"type":"enabled|disabled"}` 控制开关，`reasoning_effort` 取 `none/low/high/max`（默认 high，`none` 等于关；`minimal→low`、`medium/xhigh→high`）。思考模式下 `temperature`/`presence_penalty`/`frequency_penalty` 无效，`max_tokens` 默认 64K（max 时 128K），思维链走 `reasoning_content`。我们只在 `isJudgeByModelDeepseek` 命中时下发这两个字段（其他服务商不传，避免未知参数 400），用户设置存 `UserConfig.deepseekEffort`（0 关 / 1 low / 2 high / 3 max），入口在设置页 DeepSeek 组「思考强度」。
- 模型接口层：`lib/openai-api/`（`com.theokanning.openai.*` 的 DTO）、`lib/openai-client/`（OkHttp/Retrofit 客户端）、`lib/openai-service/`（OpenAiService 封装）

## Python 工具链（强制）

跑任何 Python 一律走 `uv`，不要直接调 `python3` / `python` / `pip`。本机 `python3` 指向的是运行时自带的沙箱解释器（`.../sandbox_runtime/.../bin/python3`），版本和依赖都不可控，别用它。

- 跑脚本：`uv run scripts/apk-diff.py <a.apk> <b.apk>`
- 指定解释器版本：`uv run --python 3.12 scripts/xxx.py`
- 单文件脚本要在文件头写 PEP 723 内联元数据声明依赖，`uv run` 会自动准备环境，不要手工装包：
  ```python
  # /// script
  # requires-python = ">=3.10"
  # dependencies = ["requests"]
  # ///
  ```
- 需要项目级依赖时用 `uv add <pkg>` 并提交 `pyproject.toml` 与 `uv.lock`；不要往系统环境 `pip install`。
- `uv` 不可用或下载失败时，先报告，不要退回系统 Python 蒙混过关。

## 工程约定

- README 只写文字：功能、构建、安装、来源。不放产品截图轮播、不放商店徽章图，示例用代码块或命令行即可。
- README 只保留一份 `README.md`，用简体中文写；不维护英文版/双语副文件。托管平台默认渲染 `README.md`，中文就是默认展示内容。
- 素材分级：
  - **图片可以入库**——UI 资源、界面截图、说明配图都行，单张尽量压在 1 MB 内、总数别失控。图片对 agent 是友好的（能直接读、能拼版对比），但也别拿它替代文字说明。
  - **视频/GIF/录屏一律不入库**——放本地或发布产物/外部存储，文档里给链接即可。没人为了看一个 demo 去拉几百 MB 的历史。
  - apk、模型文件、`*.a` 以外的二进制产物同理，不进主仓库。
- 文档默认中文，面向开发者的说明保持简短、可执行。
- 构建走 `./gradlew assembleDebug` 之类标准入口，不要提交本地的 `local.properties`、签名文件、`*.keystore`、IDE 配置。
- 改动优先小而聚焦，一次提交一件事；提交信息首行写清"改了什么 + 为什么"。
- debug 版是冒烟测试用的：包名 `info.flyun.chatair.beta`、启动器名字 `ChatAir debug`、图标带 45° 红带、界面右上角有 DEBUG 角标。改完直接 `adb install -r` 装到真机或模拟器，不需要事先征求同意；装完说明一句就行。正式版走卸载重装，另说。
- 凭证一律放 `secrets/`（已在 `.gitignore` 里排除）：API key、token、临时密钥。代码和 `gradle.properties`、`local.properties` 里只写占位或环境变量名，绝不写实际值。
- `.gitignore` 用 `**/secrets/*` + `!**/secrets/README.md` 两条（`**/` 递归，子目录里的 `secrets/` 也一并覆盖）：目录里的真实凭证全部忽略，唯独 `secrets/README.md`（本工作流约定）必须入库，同时也让新克隆的仓库里保留 `secrets/` 目录。改写忽略规则时别退回整目录忽略。
- 仓库里同样不该出现 `.DS_Store`、`*.log`、`__pycache__/`，已在 `.gitignore`；发现被跟踪的直接 `git rm --cached` 掉。

## 头像（本地）

- 头像纯本地：`org.telegram.chatair.ChatAirAvatars` 把选中图片缩到 ≤720px 存 `filesDir/air_avatars/<dialogId>.jpg`，映射在 `air_avatars` 偏好里。
- 展示走 `ImageReceiver.setForUserOrChat` 顶部拦截（有本地图就用本地图），聊天列表、聊天页顶部、资料页大头像都吃这一层。
- 入口是资料页「设置头像」行，自己和 AI 对话都有。

## 服务商可见性

- Gemini / Claude 在 UI 上隐藏，开关 `ServerSettingActivity.SHOW_GEMINI_CLAUDE`；来龙去脉见 `docs/model-providers.md`。
- 自我资料页的「手机号码」行已去掉（本仓库不绑号），用户名 / 个人简介保留。

## 抽屉与设置页

- 抽屉只放高频入口：设置 / 提示词 / 记忆 / API 服务器设置 / 全局AI参数 / 对话设置。
- 语言、常见问题、向我们提问、给我发邮件收进「设置」（`ProfileActivity` 自页面）的「帮助」区。
- chat-air 下 FAQ 指向本项目仓库、提问指向本项目 issues，不要再用上游 flyun/chatAir 的地址。

## 文档索引

- `docs/model-providers.md`：服务商可见性与协议细节（Gemini/Claude 已隐藏）。
- `docs/export-import-design.md`：导出/导入的格式选项与待决策项，**实现前先读它**。
- 模拟器寿命：`scripts/emu-start.sh` 只管启动；`scripts/emu-idle.sh` 是硬 TTL 看门狗（默认 3 小时，装成 LaunchAgent `local.chat-air.emu-idle`，每 10 分钟检查一次）。不做"闲置判定"，因为有 adb 命令在跑就跳过、否则到点 `adb emu kill`。

## 许可证合规（GPL-3.0）

本仓库整体为 GPL-3.0 衍生作品，改动时必须守住这几条：

- 不删除源文件头部已有的著作权与许可注释，也不删 `LICENSE`、`NOTICE.md` 及第三方目录内的 `LICENSE`/`COPYING`。
- 新增文件同样以 GPL-3.0 授权；不引入与 GPL-3.0 不兼容的依赖（如专有许可、仅有 GPL-2.0-only 的组件）。新依赖要在 `NOTICE.md` 的组件表里补一行。
- 对上游作品的实质性修改（如移除素材、重写文档、改接口层）要在 `NOTICE.md` 的「来源与修改声明」里更新，写清改了是什么、日期。
- 分发二进制（APK）时，须同时提供对应提交的完整源代码或书面要约，并不得附加 GPL 之外的限制；这条写在 `NOTICE.md`「获取源代码」一节。

## 改动后要同步的文档

改到以下内容时，顺手更新对应文档，不要留旧说法：

- 新增/移除模块、调整构建配置 → 本文件"仓库概况"
- 引入本地特有行为（自定义服务器、模型列表、UI 改动）→ README 的功能段落里标明"本仓库相对上游的差异"
- 依赖升级或 SDK 版本变化 → 本文件构建参数与 README 构建说明

---

## 提交与推送的归属闸门

「改完直接 commit + push，不需要问人」这类授权**只在下列三条同时成立时**才生效；任何一条不成立，就停在本地，把 diff 和判断依据交给人。

状态：上文**未**给出无条件授权（只在人类明确要求时提交/推送）—— 本节不是授权，仍以人类指令为准。

1. **先看清远端是谁的**：`git remote get-url origin`。host 和 owner 段要和自己账号对得上。
   本仓库远端：`git@github.com:k4m7v2pz/chat-air.git`
2. **独有仓 / 自己的 fork / 别人的上游**：
   - 自己名下、且不是从别人项目 fork 出来的仓 → 直接推；
   - 是 fork 但在自己账号下 → 只推自己的分支；
   - 上游属于别人、自己只是协作者 → **不自动推、不强推**，只提改动或 PR，等明确指令。
3. **提交者审计**：`git log --format='%an <%ae>' | sort -u`。
   - 只有自己 + 已知 agent（Doubao / WorkBuddy / AtomCode / ZCode …）→ 单人项目，自动提交启用；
   - 出现任何**第三方真人**（别人的 GitHub/AtomGit 用户名、个人邮箱）→ 视为多人协作，自动提交降级：
     先说清要改什么、打算怎么提交，等人点头。

一句话：**判断依据是「远端归谁 + 历史里有没有别人」，不是仓库规模或 star 数。**

### 降级后怎么做

- 仍可 `git add` / `git commit` 到本地分支，**不 push**；
- 报告写清：改了哪些文件、提交哈希、为什么需要人工确认；
- 多人的仓库优先开分支或 PR，不直接动共享分支。
