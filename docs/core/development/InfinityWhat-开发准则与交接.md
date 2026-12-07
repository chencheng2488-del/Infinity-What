# Infinity What 开发准则与交接

> 用途：新对话 / 新接手者的最小上下文。先读本文件，再读发展方向和 2.2 清单。
>
> **本文档的阶段**：写于第二代（TraeCN）——2.1.0 开发完毕、即将进入 2.2.0 时，作为「入场快照」留给下一段对话。
> 因此第 2 节「当前状态」反映的是 2.2.0 开工前的情况，**已过时**；第 1 节硬性原则、第 4 节构建环境、第 5 节已知坑仍然有效。
> 判断当前状态请看 [docs/INDEX.md](../../INDEX.md) 的「版本线状态」与「文档代际、可信度与过时度」。

## 1. 硬性原则

1. **不得面向结果编程**：不伪造测试、不跳过验证、不为“看起来完成”写特判。
2. 以多次静态审查、代码上找不到明显 Bug 为结束标准；构建通过只是最低要求。
3. 需要的文件自行下载；一次性依赖、临时脚本、临时目录用完必须清理。
4. 破坏性操作（删目录、改 Release 正文、改远程历史）先确认；用户没让改 Release 就不要改。
5. 不加未经要求的新方块、新物品、新硬依赖；2.2 明确“不新增物品”。
6. `main` 分支 = 最高版本；不同 Minecraft 版本不同分支；每个分支是完整独立工程。
7. 版本号按分支独立；2.1.1 只有 1.7.10 / 1.12.2，其他版本仍是 2.1.0；2.2.0 当前仅有 1.20.1 Forge / 26.3 NeoForge 为 `2.2.0dev`。
8. 不把第三方 jar、反编译源码、研究用 jar 上传到公开仓库；`libs/` 已 gitignore。
9. 中文回复；代码注释按项目现有语言；英文名以项目 lang 文件为准。
10. 先看代码再改；不要猜 API；不确定就查依赖 jar、反编译或静态审查。

## 2. 当前状态

> **阶段提示**：以下是 2.2.0 开工前的状态快照，原文保留以便回溯，**不要当作现状**。2.2.0 已于其后完成发布（127 个构建），2.3.0 尚未开工。当前状态见 [docs/INDEX.md](../../INDEX.md) 的「版本线状态」。

### 核心仓库

- 仓库：<https://github.com/chencheng2488-del/Infinity-What>
- `main` = 26.3 NeoForge。
- 2.1.0 已发布；2.1.1 只发 1.7.10 / 1.12.2（Thaumcraft 4/6 联动）。
- 2.1.1 tag：`v2.1.1-1.7.10-Forge`、`v2.1.1-1.12.2-Forge`。
- 最新 Release 仍是 `v2.1.0b-26.3-NeoForge`（2.1.1 没有设 latest）。
- 线上 Release 正文是正式版；`docs/core/release/InfinityWhat-2.1.1-发布说明.md` 是评论风格草稿，**不要拿它覆盖线上正文**，除非用户明确要求。
- 2.1.1 jar：`infwhat-1.7.10-forge-2.1.1.jar`、`infwhat-1.12.2-forge-2.1.1.jar`。

### Mekanism 附属仓库

- 仓库：<https://github.com/chencheng2488-del/InfinityWhat-Mekanism-Addition>
- `main` = 1.21.1；分支 `1.20.4` / `1.20.1` / `1.19.2`。
- Release：`v1.0.0-1.19.2-Forge`、`v1.0.0-1.20.1-Forge`、`v1.0.0-1.20.4-NeoForge`、`v1.0.0-1.21.1-NeoForge`；1.21.1 为 latest。
- jar 命名：`InfWhat_Mekanism_Addition_<MC><Loader>_1.0.0.jar`。

### 2.2.0

- 开发中，版本号 `2.2.0dev`，尚未发布。
- 已完成：1.20.1 Forge、26.3 NeoForge（第一至第五阶段 + §6 错误提示，已构建并部署到测试区）。
- 第六阶段：P0 剩余 1.20.1 Fabric、1.21.1 Fabric / NeoForge、26.3 Fabric；之后按 P1 → P2 移植其余分支。
- 兼容：2.1.x 存档可直接升级；旧存档缺少 `BatchSize` 时默认 1，红石默认“始终”。
- 清单已写：[InfinityWhat-2.2.0-功能清单.md](InfinityWhat-2.2.0-功能清单.md)。
- 实施记录：[InfinityWhat-2.2.0-第一阶段实施笔记.md](InfinityWhat-2.2.0-第一阶段实施笔记.md)。

## 3. 目录与产物

- 核心：`core/Fabric Ver/`、`core/Forge Ver/`、`core/NeoForge Ver/`，每个子目录是一个 MC 版本的完整工程。
- 附属：`addons/Mekanism/`（Forge 1.19.2、Forge 1.20.1、NeoForge 1.20.4、NeoForge 1.21.1）。
- 文档：`docs/`（方向、2.2 清单、版本兼容表、附属介绍、物品文档、发布说明）。
- 发布产物：`Build Outputs/Addons/InfWh_MEKA_BUILD/`（附属）+ 各项目 `build/libs/`（核心）。
- 外部留档：`d:\JavaYY-Local-Archive\2.1.1-thaumcraft`（Thaumcraft jar、研究用 jar、反编译产物；**不要上传**）。
- `Thaumatic Linkage Attempt` 已删除；研究 md 已移到 `docs/`；临时 `.tmp/` 已清理。

## 4. 构建环境

- 1.7.10 / 1.8.9 / 1.12.2：Java 8，Forge。
- 1.16.5：Java 8，Forge / Fabric 按分支。
- 1.18.2 / 1.19.2 / 1.19.4 / 1.20.1 / 1.20.4：Java 17。
- 1.20.6 – 1.21.11：Java 21。
- 26.x：Java 25。
- 附属：1.19.2 / 1.20.1 / 1.20.4 用 Java 17；1.21.1 用 Java 21。
- 1.19.2 / 1.20.1 的 Forge 现代工程使用 `net.neoforged.moddev.legacyforge`；1.20.4 / 1.21.1 使用 `net.neoforged.moddev`（以各项目 build.gradle 为准）。
- 附属 1.19.2 / 1.20.1 的最终 jar 由 `reobfJar` 产出；命名覆盖要用 `tasks.matching { it.name == 'reobfJar' }.configureEach`。
- 构建：`./gradlew build`；不要用 `-x createMinecraftArtifacts` 跳过依赖生成（会缺 `net.minecraft` 包）。
- `libs/` 是本地编译依赖，已 gitignore；构建前确认对应 jar 在 `libs/`。核心 2.1.1 的 Thaumcraft jar 已移到外部留档，重新构建前需复制回来。

## 5. 已知坑

- Mekanism 10.7（1.21.1）统一 Gas / Infusion / Pigment / Slurry 为 `Chemical`；翻译键前缀是 `chemical.`；1.21.1 附属只剩一台无限化学品发生器，灌注 / 浆液发生器已删除。
- 1.21.1 的 `setupInputConfig` / `setupOutputConfig` 不再自动设置每面 `DataType`，需要 `SideConfigDefaults.setAll(...)`。
- 1.20.4 / 1.21.1 的机器方块物品最大堆叠是 64；1.19.2 / 1.20.1 是 1。
- 1.19.2+ 没有数字 metadata；用 BlockState（`facing` / `active` / `saturated` 等）。
- 附属方块只注册了 `minecraft:mineable/pickaxe`，没有 `forge:` / `c:` 矿物词典。
- 无限化学品发生器的速率实际是**每面各发一份**（总吞吐 = 单面速率 × 开启面数）；2.2 改每面独立速率前先定义语义，旧存档迁移为每面 = 旧全局值。
- 配置复制器已在 1.20.1 Forge / 26.3 NeoForge 支持模式：复制全量、粘贴全部 / 输出 / 速率 / 红石 / 批量子集。
- 1.20.1 Forge / 26.3 NeoForge 已实现红石、批量 / 脉冲、目标满退避与邻居唤醒；其余分支待移植。
- 2.1.1 的 Release 正文不要改；用户明确拒绝过把 Release 改成评论风格。
- 不新增物品 / 方块是 2.2 的硬约束；卡的模式扩展现有物品。

## 6. 2.2.0 摘要

- 主题：Control；不新增方块 / 物品 / 硬依赖。
- 功能：每面独立速率、红石 / 比较器、批量 / 脉冲、防卡顿、配置复制器多模式、GUI / 迁移。
- 覆盖：现有 43 个分支必做；1.7.10–26.3 新增版本争取；不存在的加载器组合不强行建。
- 首发：`1.20.1 Forge / Fabric / NeoForge`、`1.21.1 Fabric / NeoForge`、`26.3 Fabric / NeoForge`。
- 完整清单：[InfinityWhat-2.2.0-功能清单.md](InfinityWhat-2.2.0-功能清单.md)。

## 7. 文件索引

- 产品方向：[Infinity-What-发展方向.md](Infinity-What-发展方向.md)
- 2.2 清单：[InfinityWhat-2.2.0-功能清单.md](InfinityWhat-2.2.0-功能清单.md)
- 版本兼容表：[InfinityWhat-Mekanism-版本兼容表.md](../../addons/mekanism/InfinityWhat-Mekanism-版本兼容表.md)
- 附属介绍：[InfinityWhat-Mekanism-Addition-介绍.md](../../addons/mekanism/InfinityWhat-Mekanism-Addition-介绍.md)
- 附属 README：[Mekanism 附属 README](../../../Build%20Outputs/Addons/InfWh_MEKA_BUILD/README.md)
- 核心 README：[本体 README](../../../README.md)
- 附属物品文档：`docs/addons/mekanism/InfinityWhat-Mekanism-*.md`
- 2.1.1 发布说明草稿：[InfinityWhat-2.1.1-发布说明.md](../release/InfinityWhat-2.1.1-发布说明.md)（评论风格，非线上正文）

## 8. 新对话开场提示（可复制）

```text
项目根目录：d:\JavaYY\InfWh Transplant
先读：docs/INDEX.md（版本线状态 + 文档代际与可信度）、docs/core/development/Infinity-What-发展方向.md
当前任务：先按 docs/INDEX.md 的「版本线状态」确认阶段。2.2.0（Control）已完成并发布，2.3.0（Profiles）未开工；当前重点在联动附属（Ars 附属 Dev 阶段）与 BandyBus's Topolib。
约束：不新增方块/物品；不改线上 Release 正文；破坏性操作先确认；构建前检查 libs/。
```



