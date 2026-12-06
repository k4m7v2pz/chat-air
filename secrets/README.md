# secrets/

本地专用目录，**不入库**（已在根 `.gitignore` 里排除）。

放这些东西：

- 各家 API key / token，例如 AtomGit 的免费 token
- 打包或脚本要用的临时凭证

约定：

- 一个来源一个文件，纯文本，键值用 `KEY=value` 或 JSON 都行，文件名能看懂就够
- 脚本读的时候走环境变量或本目录文件，别把值写进代码、`gradle.properties`、`local.properties`
- 提交前自查：`git status` 里不该出现这里的任何文件

## 签名私钥（重要）

- `release.keystore`：ChatAir 自有发布签名私钥，4096 位 RSA，有效期 10000 天，alias `chatair`。
- `keystore.properties`：该私钥的口令与 alias，gradle 从这里读；两个文件都在 `.gitignore` 里，**永远不要提交**。
- `apps/afat/build.gradle` 先找这两个文件，找到了就用它们签名；找不到才回落到仓库里上游那份公共测试密钥。
- 证书 SHA-256 指纹（公开，用于校验下载的包）：`1B:FD:87:80:58:90:06:88:76:16:CA:45:CD:8A:25:09:67:09:5E:AA:4B:28:4E:F1:8B:AE:79:9B:CC:5A:0E:F1`
- 备份要求：拷到离线介质（外接硬盘、加密 U 盘），口令与私钥分开存。丢失即无法再出可直接覆盖升级的包，只能换钥匙重装。
