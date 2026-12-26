# Infinity What 2.3.5 — 全版本 CI 与 2.3 平台移植

> **已归档，不要使用。** 本文是 2.3.5 发布前的过程快照：它引用的 `ci/versions.json`、旧 CI 工作流和“尚未 push / tag / release”均已过时，不能代表 2.3.5 的最终发布状态或当前仓库结构。当前 CI 见 [ci/README-branch-matrix.md](../../../ci/README-branch-matrix.md)。

## 本版本目标

- 把 `core/` 的 Forge / Fabric / NeoForge 全部适配器纳入 2.3.5 构建与 CI。
- 以 1.20.1 Forge 的 2.3 内容为基准，向可用版本移植：
  - Servers（治理/配置/命令/审计）
  - Loot Studio
  - Storage Controller
  - Transport Node
- 所有构建产物进入 `Build Outputs/Core/INFWHATBUILD/`。

## 版本范围

纳入 116 个适配器：

```text
Forge     54
Fabric    39
NeoForge  23
```

排除：

```text
Forge 1.13.2 / 1.14.2 / 1.14.3
Fabric 1.14 / 1.14.1 / 1.14.2 / 1.14.3 / 1.14.4 / 1.15 / 1.15.1 / 1.15.2 / 1.17
Forge 1.20.2+ 中缺少 fluid/FE/item API 的版本（实际核查 0 个）
```

## CI

- 工作流：`.github/workflows/ci.yml`
- 矩阵：`ci/versions.json`
- 准备：`ci/prepare_ci.py`（清理本机 Java/代理，预置 1.7.10 缓存）
- 汇总：`ci/collect_jars.py`
- 本地验证：`ci/local_matrix.ps1`

## 构建结果

```text
CI 矩阵：116 / 116 个 enabled 适配器 build 成功
2.3.5 jar：116 个已进入 Build Outputs/Core/INFWHATBUILD
2.3 完整内容：116 个适配器
```

## 已知缺口

- 1.6.4–1.12.2 的 Loot Studio 使用旧版兼容实现（1.12 及以下无数据包/原生 LootTableManager，用 config 下 override JSON + LivingDropsEvent；1.6.4/1.7.10 无结构化的 loot table 目录）。完整的功能集合已移植，但运行时行为与 1.16.5+ 的数据包路径不同。
- 旧版本无 Forge Energy（1.10.2 起才有 FE）、无 capability（1.6.4/1.7.10/1.8）的部分使用 legacy IInventory/IFluidHandler 适配。
- 1.6.4 的 2.3.5 jar 使用 Java 8 字节码；1.6.4 没有 Item.onItemUseFirst，连接器不能拦截任意第三方方块的右键。
- Fabric 没有统一能量 API；1.16.x 的能量通道不可用，1.17.1+ 使用 Team Reborn Energy。
- 没有 push / tag / release；GitHub Actions 尚未在远端执行，116/116 是本地矩阵验证结果。
