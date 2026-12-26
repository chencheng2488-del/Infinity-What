# Infinity What 2.3.5 — 全版本 CI 实施文档

> **已归档，不要使用。** 本文记录的是 2026-12-14 前后 `core/` monorepo 时期的旧 CI（`ci/versions.json`、`ci/prepare_ci.py`、`.github/workflows/ci.yml`）；这些脚本已不在当前 `main`。当前按版本分支构建的 CI 见 [ci/README-branch-matrix.md](../../../ci/README-branch-matrix.md)。

> 状态：CI 工作流、版本矩阵、本地构建脚本已建立；部分旧版本/加载器的 2.3 特性仍在移植。

## 1. 目标

- 版本范围：1.6.4–26.3。
- 排除项：
  - Forge 1.13.2 / 1.14.2 / 1.14.3；
  - Fabric 1.14 / 1.14.1 / 1.14.2 / 1.14.3 / 1.14.4 / 1.15 / 1.15.1 / 1.15.2 / 1.17；
  - Forge 1.20.2+ 中平台确实缺少 fluid/FE/item API 的版本（核查 0 个）。
- 纳入数量：Forge 54、Fabric 39、NeoForge 23，合计 **116**。

## 2. 文件

```text
ci/versions.json         版本矩阵（enabled / java / runner / gradle / 排除原因）
ci/prepare_ci.py         清理 org.gradle.java.home / 代理；为 1.7.10 预置 client/server/versionJson
ci/collect_jars.py       把 2.3.5 jar 收进 Build Outputs/Core/INFWHATBUILD
ci/local_matrix.ps1      本地按矩阵逐一构建的验证脚本
.github/workflows/ci.yml  GitHub Actions 全版本矩阵
```

## 3. GitHub Actions 结构

```text
prepare
  用 jq 从 ci/versions.json 生成 matrix
build
  strategy.matrix.include = 矩阵
  runs-on = matrix.runner（1.6.4 与旧 Forge 用 windows-latest，其余 ubuntu-latest）
  setup-java = matrix.java
  setup-python
  prepare_ci.py
  ./gradlew build --no-daemon --stacktrace
  上传 build/libs/*.jar
```

## 4. Java 分档

```text
Forge 1.6.4–1.16.5: 8
Forge 1.17.1–1.20.4: 17
Forge 1.20.6–1.21.11: 21
Forge 26.x: 25
Fabric 1.16.5–1.20.4: 17
Fabric 1.20.5–1.21.11: 21
Fabric 26.x: 25
NeoForge 1.20.1–1.20.4: 17
NeoForge 1.20.5–1.21.11: 21
NeoForge 26.x: 25
```

## 5. 已处理的 CI 阻塞

```text
Forge 1.10 的 Forge 版本坐标从 1.10-12.18.0.2000 修正为 1.10-12.18.0.2000-1.10.0
1.6.4 手工构建脚本从被忽略的 build/ 移到 tools/build-164.ps1
1.7.10 增加 Mojang client/server/versionJson 预置
旧 Forge 的 gradle.properties 本地 Java home / 代理由 prepare_ci.py 在 CI checkout 中清理
```

## 6. 本地验证结果

```text
116 / 116 个 enabled 适配器 build 成功
116 个 infwhat-*-2.3.5.jar 已进入 Build Outputs/Core/INFWHATBUILD
2.3 内容覆盖：116 / 116（旧 Forge 使用兼容实现）
```

矩阵失败项（Forge 1.21.9–1.21.11 的旧结果、Forge 26.1/26.1.2/26.2 的网络超时）
已通过重试补齐；工作流已加入 3 次自动重试。

## 7. 风险与未完成项

- 旧 Forge（1.6.4–1.12.2）没有 Forge Capability API，Storage/Transport 的 1.20.1 实现不能直接照搬；需要 legacy inventory/fluid shim。
- Fabric 没有统一能量 API；1.20.1 使用 Team Reborn Energy，需确认是否接受硬依赖。
- 动态/快照 ForgeGradle 依赖在 CI 首次下载时依赖网络；本地 caches 不能随仓库提交。
- 21 个 Fabric 旧版本、Forge 1.13–1.15、Forge 1.21.5+、NeoForge 1.20.2+ 仍需逐版本移植。
