# 数据导出 / 导入

> 状态：**导出已实现（方案 A）**；导入未实现。
> 选型结论：用户没法在 JSON / JSONL 里做选择，工程侧直接拍 A（单个 JSON）。理由：一个文件、人眼可读、`jq`/Python 直接能验；流式写出 + 200 条 flush 一次，避免几千条消息撑爆堆。真正需要 JSONL 的规模（十万条以上）当前不存在，等有实测再换格式，`schema` 字段留给迁移。
> 入口：设置页 →「导出数据」，走系统文件选择器（SAF，`ACTION_CREATE_DOCUMENT`），不需要 root，也不需要存储权限。

## 要导出什么

| 组 | 内容 | 大小量级 | 是否必须 |
|---|---|---|---|
| 会话元数据 | 会话 id、显示名、prompt（系统提示词）、模型名、temperature、上下文条数、token 上限、思考强度 | 每会话几百字节 | 必须 |
| 消息 | 每条消息的 role、文本、时间、token 用量、（可选）思考过程 | 决定总量 | 必须 |
| 模型列表 | 各服务商拉取到的模型 id + 别名 | 几十行 | 必须 |
| 配置 | API 服务器地址、全局参数、界面语言 | 少量 | 必须 |
| 记忆 | `air_memory.xml` 里的记忆条目 | 少量 | 建议 |
| 凭证 | API Key | — | **默认不导出**，见下 |

## 三个格式选项

### A. 单个 JSON

```json
{
  "schema": 1,
  "exported_at": "2026-12-07T05:20:00+08:00",
  "app": {"version": "1.2.7", "code": 27},
  "chats": [
    {"id": 10001, "title": "闲聊", "prompt": "", "model": "deepseek-flash",
     "messages": [{"role": "user", "text": "…", "ts": 1790000000000}]}
  ],
  "models": {"openai": [{"id": "gpt-x", "alias": null}]},
  "memory": ["…"]
}
```

- 优点：一个文件即完整状态，人肉打开就能读，导入时一次解析即可；工具链最通用（`jq`、Python `json`）。
- 缺点：全量在内存里拼字符串，几千条消息以上容易吃满堆；写到一半进程被杀就得到半截文件（需要先写临时文件再改名）。
- 适合：会话数量几十个、消息总量几万条以内。

### B. JSONL（一行一条消息）

```
{"type":"meta","schema":1,"exported_at":"…"}
{"type":"chat","id":10001,"title":"闲聊","prompt":"","model":"deepseek-flash"}
{"type":"message","chat":10001,"role":"user","text":"…","ts":…}
```

- 优点：流式写，内存恒定，几十万条也不炸；追加写天然安全；`grep`/`jq -c` 逐行处理方便；坏了只坏最后一行。
- 缺点：单文件看不出结构，导入要按 `type` 分支；不适合手工整体编辑。
- 适合：以"备份"为目的、消息可能很多。

### C. zip 包（meta.json + messages.jsonl + 附件）

- 优点：结构清晰、可分流大小；将来要带图片/语音附件只能这样。
- 缺点：实现最重；Android 上要用 `ZipOutputStream`；用户拿到手要先解压。
- 适合：确定要带附件时再上，现在没有附件需求。

## 推荐（供参考，不是替你决定）

**先做 A，把 schema 号写进文件头。** 理由是当前数据量小、导入逻辑简单、你自己用 `cat` 就能看；将来消息量真上来了，同一个 schema 换成 B 只是"外层从数组变成逐行"，字段名不用改，导入端加一个嗅探（首字符是 `{` 且只有一行 → A，多行且每行独立 → B）就能同时吃两种。

如果更在意"永远不炸内存"，那就直接上 B，代价是以后别人（包括未来的你）拿到文件第一眼看不懂。

## 凭证怎么处理

导出的 JSON 里**不要默认带 API Key**。给一个勾选项"包含 API 密钥"，默认关闭，勾选时在文件里显式标记 `"contains_secrets": true`，并在导出完成的提示里写明"这个文件里有密钥，别随手发人"。理由和之前聊签名一致：文件一旦流出去，等于把账号额度送人。

## 导入的边界（后做）

- 只做"整包导入到一个空数据"的场景，不做增量合并——增量合并的冲突规则（同名会话怎么办、消息去重）比导出复杂一个量级。
- 导入前必须让用户确认"这会覆盖当前数据"，并要求先自动导出一份当前状态做保险。

## 落地顺序（建议）

1. 导出 A 格式（含 schema、meta、chats、models、config、memory），入口放 设置 → 数据 → 导出。
2. 落盘到 `Downloads/ChatAir/chat-air-YYYYMMDD-HHMM.json`，完成后给"分享"按钮（`FileProvider`）。
3. 导入：读文件 → 校验 schema → 清空重建 → 提示重启生效。
4. 视情况加 B 格式导出（同一个入口，长按或二级菜单选"流式导出"）。

## 已实现的导出（v1）

- 实现：`lib/telegram-core/src/main/java/org/telegram/chatair/ChatAirExporter.java`，在 storage 线程读 `messages_v2` / `users` 表，直接反序列化 `data` blob，不经过内存消息缓存，因此历史消息（即使从未滚到过）也能导出。
- 入口 UI：`ProfileActivity`（设置页，chat-air 专属行）「导出数据」，`REQUEST_EXPORT_DATA = 6114`。
- 文件：`chatair-backup-yyyyMMdd-HHmm.json`，用户自己选目录（下载、U 盘、网盘客户端均可）。
- 字段：`schema` / `version` / `exported_at` / `app_version` / `contains_secrets` / `dialogs[]`（`id`、`title`、可选 `prompt`、`messages[]`）/ `settings` / `stats`。
- 每条消息：`id`、`date`、`out`、`type`（text/photo/document/webpage/location/contact）、`text`。
- 凭证（API Key、token）**不导出**，`contains_secrets` 固定 `false`；要带走 key 自己抄，不放进备份文件。
- 冒烟：模拟器导出得到合法 JSON，`stats` 与会话数、消息数一致，标题已去掉数据库里的 `;;;` 分隔符。

## 待办

- 导入：只做整包重建（先建会话与用户行，再 `putMessages`），导入前自动备份当前库。
- 附件（图片/语音）目前不在备份内，只有文本与 `type` 标记。
