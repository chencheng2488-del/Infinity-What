# 分支矩阵 CI（方案 B）

当前 `main` 是独立的 **26.3 NeoForge** 工程，同时承载 CI 定义和矩阵清单。工作流的每个 job 会按 `ci/branches.json` 的 `ref` checkout 对应分支，然后在该分支的根目录构建。

## 远程分支的实际情况（2026-12-26 重新核对）

- 远端有 129 个分支头：`main` 加 128 个版本分支；版本分支都以**仓库根目录为适配器**。
- `main` 现在是 **26.3 NeoForge 2.3.5** 独立工程。`ci/branches.json` 里 26.3 NeoForge 这一项仍把 `ref` 指向 `main`；远端也已存在 `26.3-NeoForge` 分支。
- `ci/branches.json` 的 116 个 `enabled` 条目所引用的 116 个 `ref` 现在都能在远端找到，包括 `1.10-Forge`；此前“缺少 `1.10-Forge`”的记录已经过时。
- 这里的“实际”只描述远端分支是否存在及矩阵引用，不代表每个分支上的代码版本都等于 2.3.5；构建版本以各分支的 `gradle.properties` 和发布清单为准。

## 矩阵规则

- 普通版本：`ref` 就是 `<mc>-<Loader>` 分支名。
- 26.3 NeoForge：`main` 即 26.3 NeoForge 独立工程，矩阵当前用 `main`；`26.3-NeoForge` 分支虽已存在，矩阵没有切换到它。
- 1.10 Forge：远端已有 `1.10-Forge`，矩阵会构建它。

## Thaumcraft 依赖

1.6.4、1.7.10、1.12.2 的 TC 联动需要编译期 Thaumcraft jar；Thaumcraft 不允许
第三方分发，所以 jar 不入库，由工作流下载：

- 1.7.10：CurseForge 官方文件 `files/2227/552`
- 1.12.2：CurseForge 官方文件 `files/2628/773`
- 1.6.4：CurseForge 没有该文件；已在脚本中配置 Internet Archive 副本
  `Thaumcraft4.1.0g.zip`（内容与 `Thaumcraft4.1.0g.jar` 字节一致，SHA-256 相同）。
  如有合法授权源，可在 GitHub Secrets 或 Variables 中设置
  `THAUMCRAFT_164_URL` 覆盖。

下载后会校验 SHA-256，校验失败即停止。

## 触发

- 把它放在默认分支或 `ci/**` 分支后，`push` 会触发 116 个 job。
- `workflow_dispatch` 也可手动运行。
