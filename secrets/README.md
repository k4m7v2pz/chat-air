# secrets/

本地专用目录，**不入库**（已在根 `.gitignore` 里排除）。

放这些东西：

- 各家 API key / token，例如 AtomGit 的免费 token
- 打包或脚本要用的临时凭证

约定：

- 一个来源一个文件，纯文本，键值用 `KEY=value` 或 JSON 都行，文件名能看懂就够
- 脚本读的时候走环境变量或本目录文件，别把值写进代码、`gradle.properties`、`local.properties`
- 提交前自查：`git status` 里不该出现这里的任何文件
