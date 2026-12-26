# Infinity What 全版本 CI 方案（暂定）

> **已归档，不要使用。** 本文件是 2026-12-12 的旧 monorepo CI 草案；其中的 `core/` 工作方式、`ci/versions.json` 等脚本路径已不适用于当前仓库。当前 CI 说明见 [ci/README-branch-matrix.md](../../../ci/README-branch-matrix.md)。

> 状态：方案记录，未实施。  
> 日期：2026-12-12。

## 1. 目标

把 `core/` 下所有版本纳入 CI，而不只是 1.20.1 Forge / 1.20.1 NeoForge / 1.16.5 Forge。

## 2. 当前规模

```text
Fabric Ver    48
Forge Ver     57
NeoForge Ver  23
合计         128 个版本目录
```

现状：

```text
128 个目录都有 build.gradle
128 个目录都有 gradlew.bat
.github/workflows 为空
git ls-files core = 0
```

**关键阻塞：core 全部是本地 untracked 文件，CI 拉不到源码。**

## 3. 前置条件

1. 把 core 纳入 git，或建立被跟踪的构建清单。
2. 全量可构建性审计：不是 128 个版本都天然能构建。
3. 按 Java/Gradle 分代：
   - 1.6.4–1.16.5：JDK 8
   - 1.17–1.20.4：JDK 17
   - 1.20.5+：JDK 21
   - 26.x：更高 JDK
4. 各版本依赖源、Gradle 版本、映射不同，需要逐项确认。

## 4. 推荐结构

```text
ci/versions.json
  每个版本：
    platform
    minecraft_version
    project_path
    java_version
    gradle_version
    enabled
```

```text
PR / push
  只构建改动版本 + 受影响共享代码

nightly
  全量 128 个版本

tag
  只构建发布目标并上传 artifact
```

不要每次 push 跑 128 个 Gradle 构建；托管 runner 成本和时间都不可控。

## 5. 分阶段

```text
第一阶段：只上 1.20.1 Forge / 1.20.1 NeoForge / 1.16.5 Forge
第二阶段：manifest + 已审计版本
第三阶段：nightly 全量，PR 只跑改动版本
```

## 6. CI 边界

CI 只能保证编译/构建通过，不能替代：

```text
游戏内启动
GUI 交互
模型/光束显示
搬运回归
客户端环境问题
```

需要另行增加 GameTest、专用测试服或人工实机验收。

## 7. 当前结论

能做，但前提是 core 入 git + 构建审计 + 分级矩阵。直接 128 全矩阵不可取。
