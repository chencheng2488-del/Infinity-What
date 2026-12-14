# Infinity What 2.3.5 — 全版本 CI 与 2.3 平台移植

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

以实际 `Build Outputs` 和 `ci/local_matrix.ps1` 结果为准。未运行的适配器不会在本文档中标记为已通过。

## 已知缺口

- 1.6.4–1.12.2 的旧 Forge 没有统一的 fluid/FE/item capability，需 legacy shim；截至本文档写入，1.12.2 已用旧 API 实现 Storage/Transport，其余旧版本仍未全部移植。
- Fabric 没有统一能量 API；1.20.1 使用 Team Reborn Energy。
- 部分适配器已完成 Storage/Transport 但尚未完成 Servers/Loot Studio；完整清单见 `docs/core/development/InfinityWhat-2.3.5-全版本移植清单.md`。
- 没有 push / tag / release。
