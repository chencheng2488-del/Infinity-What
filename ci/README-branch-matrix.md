# 分支矩阵 CI（方案 B）

这个分支只存放 CI 定义和矩阵清单，不承载业务源码。工作流的每个 job 会按
`ci/branches.json` 的 `ref` checkout 对应的版本分支，然后在该分支的根目录构建。

## 远程分支的实际情况（2026-12-14 检查）

- 远程有 127 个 head：`main` 加 126 个版本分支，版本分支都是**仓库根目录即适配器**。
- 本分支的 `main` 内容已更新为 **26.3 NeoForge 2.3.5**；推送前远程 `main` 仍是 2.2.0。
- 其他版本分支当前仍为 2.3.4（本分支只改了 26.3 NeoForge 与 CI）。
- 如果版本分支不更新到 2.3.5，方案 B 只会构建分支上的旧代码。
- 远程缺少 `1.10-Forge` 分支（只有 `1.10.2-Forge`）。
- 1.7.10 分支的 `build.gradle` 依赖未入库的 `libs/Thaumcraft-1.7.10-4.2.3.5.jar`，
  1.6.4 分支的旧脚本依赖本地 JDK/MCP 路径；这两个分支在把 2.3.5 的构建适配推上远程前，
  不能直接作为可信 CI 目标。

## 矩阵规则

- 普通版本：`ref` 就是 `<mc>-<Loader>` 分支名。
- 26.3 NeoForge：因为远程没有 `26.3-NeoForge`，当前用 `main`。
- 1.10 Forge：远程缺分支，清单暂时保留 `1.10-Forge`，该 job 会显式失败，直到分支创建。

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
