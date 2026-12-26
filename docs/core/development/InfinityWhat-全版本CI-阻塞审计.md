# Infinity What 全版本 CI 阻塞审计

> **已归档，不要使用。** 这是 2026-12-14 19:04 的一次性审计快照，涉及已不存在的 `core/` monorepo 跟踪方式和旧 `ci/` 脚本。当前 CI 说明见 [ci/README-branch-matrix.md](../../../ci/README-branch-matrix.md)。

- 审计时间：2026-12-14 19:04（Asia/Shanghai）
- 范围：`core/` 下 128 个适配器、构建配置、当前 git 状态，以及审计期间新增的 `ci/` 和 `.github/workflows/ci.yml`。
- 性质：只读审计。本次只写入 `ci/versions.json` 与本报告，未修改 source、gradle、workflow、launcher。
- 并发变更提示：审计期间 `ci/prepare_ci.py`、`ci/generate_manifest.py`、`.github/workflows/ci.yml` 已由 lead 新增；`core/Forge Ver/1.6.4` 的脚本与 `gradle.properties`、`Forge 1.16.5/1.21.1` 与 `Fabric 1.20.1` 源文件也在并发修改。以下结论以 19:04 快照为准。

## 1. 结论

> **修复进度（19:20）**：P0-2 已修复（Forge 1.10 改为 `1.10-12.18.0.2000-1.10.0`，本地构建成功）；P0-3 已修复（1.6.4 脚本移到 `tools/build-164.ps1`，构建成功）；P0-4 已修复（`prepare_ci.py --legacy` 生成 `versionJsons/1.7.10.json`，本地 1.7.10 构建成功）；P0-1/P0-5 待本轮核心源码与 CI 文件提交后关闭。1.7.10/1.8–1.12 在 CI 中使用 Windows runner，1.6.4 也是 Windows runner。

| 平台 | 目录数 | 纳入 CI（enabled） | 排除 |
|---|---:|---:|---:|
| Forge | 57 | 54 | 3 |
| Fabric | 48 | 39 | 9 |
| NeoForge | 23 | 23 | 0 |
| **合计** | **128** | **116** | **12** |

纳入版本的 Java 分布：8 → 23 个，17 → 38 个，21 → 40 个，25 → 15 个。

纳入版本的 Gradle wrapper 分布：8.14.4 → 65，9.3.1 → 16，4.10.2 → 9，9.2.1 → 7，7.6.4 → 5，9.8.2 → 5，5.6.4 → 4，4.9 → 3，2.14 → 1，9.4.1 → 1。

`ci/versions.json` 为兼容当前 `ci.yml`，同时输出 `minecraft`、`runner`、`gradle`、`excludedReason`；任务要求的 `mc`、`gradleWrapperVersion`、`reason` 也都保留。当前 `ci.yml` 依赖 `matrix.minecraft` 与 `matrix.runner`，缺这两个字段会直接让 workflow 失效，现已补齐。1.6.4 是 `windows-latest`，其余 127 个是 `ubuntu-latest`。

**当前全量 workflow 还不可能全绿**：`core/` 尚未入 git、Forge 1.10 版本解析失败、1.6.4 构建脚本被 gitignore、1.7.10 的 cache seed 不完整。详见第 4 节。

## 2. 排除清单与规则核对

| 平台 | 版本 | 数量 | 原因 |
|---|---|---:|---|
| Forge | 1.13.2、1.14.2、1.14.3 | 3 | 用户排除规则。 |
| Fabric | 1.14、1.14.1、1.14.2、1.14.3、1.14.4、1.15、1.15.1、1.15.2、1.17 | 9 | 没有通用流体/物品能力（Fabric Transfer API）；与 README 的能力说明一致。其中 1.14–1.14.3 还叠加了 API 版本错误，见 4.3。 |
| Forge 1.20.2+ | 20 个版本 | 0 | 按“平台 API 是否缺失”核对，没有命中。 |

Forge 1.20.2+ 的核对方式：下载并检查了 `1.20.2-48.1.0`、`1.20.4-49.2.13`、`1.20.6-50.2.15`、`1.21.1-52.1.21`、`1.21.4-54.1.22`、`1.21.11-61.2.5`、`26.3-66.1.8` 的 Forge universal jar。这 7 个版本全部包含：

- `net.minecraftforge.common.capabilities.ForgeCapabilities`，且含 `ENERGY`、`FLUID_HANDLER`、`ITEM_HANDLER`
- `net.minecraftforge.fluids.capability.IFluidHandler`
- `net.minecraftforge.items.IItemHandler`
- `net.minecraftforge.energy.IEnergyStorage`

因此没有 Forge 1.20.2+ 因“平台缺少 fluid/FE/item API”被排除。20 个版本的适配器源码也都保留了流体/物品 capability 代码。

需要注意的功能缺口：这 20 个 Forge 1.20.2+ 适配器中，审计快照时只有 `1.21.1` 有 Energy/Transport 源码（正在移植），其余 19 个没有 FE 实现；`1.16.5`、`1.20.1` 也有 Transport/FE。如果用户的真实意图是“适配器没有 FE/传输能力就排除”，则应再排除这 19 个，此时纳入数为 **97**（Forge 35 / Fabric 39 / NeoForge 23）。本矩阵按“平台 API 是否缺失”的字面规则保留 116 个；需要改口径时只改这 19 个 `enabled` 即可。

## 3. Java 与 Gradle 分档

Java 以各适配器 `gradle.properties` 的 `java_toolchain_version`、`build.gradle` 的 `JavaLanguageVersion` / `options.release`、以及旧 Forge 的 ForgeGradle/Gradle 版本为准；没有采用 README 中过度简化的表。

| 平台 | 版本段 | JDK | Gradle wrapper |
|---|---|---:|---|
| Forge | 1.6.4 | 8（脚本内 javac） | 8.14.4 |
| Forge | 1.7.10 – 1.16.5 | 8 | 2.14 / 4.9 / 4.10.2 / 5.6.4 / 7.6.4 |
| Forge | 1.17.1 – 1.20.4 | 17 | 8.14.4 |
| Forge | 1.20.6 – 1.21.11 | 21 | 8.14.4 / 9.3.1 |
| Forge | 26.1 – 26.3 | 25 | 9.3.1 |
| Fabric | 1.14 – 1.20.4 | 17 | 8.14.4 |
| Fabric | 1.20.5 – 1.21.11 | 21 | 8.14.4 / 9.2.1 / 9.4.1 |
| Fabric | 26.1 – 26.3 | 25 | 9.8.2 |
| NeoForge | 1.20.1 – 1.20.4 | 17 | 8.14.4 |
| NeoForge | 1.20.5 – 1.21.11 | 21 | 8.14.4 |
| NeoForge | 26.1 – 26.3 | 25 | 9.2.1 |

需要特别说明：

- Forge 1.6.4 的 wrapper 是 8.14.4，但真正编译的是 `tools/build-164.ps1` 里的 `javac`，必须用 JDK 8；当前脚本同时要求 Windows PowerShell。
- Forge 1.7.10/1.8/1.12.2/1.14.x 的 ForgeGradle 运行在 JDK 8。
- Fabric 1.14–1.20.4 的编译 release 是 8/17，但构建 JDK 是 17（`java_toolchain_version` 或 `JavaLanguageVersion.of(17)`）；README 的“Fabric 全系 21”与实际配置不一致。矩阵采用配置里的 17。
- NeoForge 1.20.2/1.20.3 使用 NeoGradle 7.0.116；NeoForge 1.20.5 使用 NeoGradle 7.0.142；其余 NeoForge 使用 ModDevGradle 2.0.148。
- 所有 128 个适配器都有 `gradlew`、`gradlew.bat`、`gradle-wrapper.jar`，没有缺失启动器。

## 4. 阻塞清单

### 4.1 当前会让全量 CI 必红的阻塞（P0）

| # | 阻塞 | 数量 | 位置/证据 | 影响 |
|---|---|---:|---|---|
| P0-1 | `core/` 未入 git | 128 个目录 | `git ls-files core` = 0；`git status` 显示 `?? core/` | GitHub checkout 看不到任何适配器，全部 job 都会失败。 |
| P0-2 | Forge 1.10 的 Forge 版本声明错误 | 1 | `core/Forge Ver/1.10/build.gradle:20` 使用 `1.10-12.18.0.2000-1.10.0`；`build-110.log` 报 `Could not find net.minecraftforge:forge:1.10-12.18.0.2000` | 1.10 是 enabled 的，workflow 必红。maven 上该版本实际坐标带 `-1.10.0` 后缀；ForgeGradle 2.2 解析时去掉了后缀。需要修 build.gradle，或把 1.10 设为 `enabled:false`。 |
| P0-3 | 1.6.4 构建脚本被 gitignore | 1 | `core/Forge Ver/1.6.4/build/build-164.ps1`；根 `.gitignore:17` 的 `build` 与适配器 `.gitignore` 都会忽略 `build/`；`build.gradle` 的 `build164` 任务只执行这个脚本 | 即使执行 `git add core`，该脚本也不会进入 checkout，1.6.4 job 会在 PowerShell 启动前失败。必须 `git add -f` 或把脚本移出 `build/`。 |
| P0-4 | 1.7.10 的 cache seed 不完整 | 1 | `build.gradle:34-38` 关闭 `downloadClient`、`downloadServer`、`getVersionJson`，依赖 `~/.gradle/caches/minecraft` 预置；`ci/prepare_ci.py --legacy` 只下载 client/server 两个 jar，没有生成 `caches/minecraft/versionJsons/1.7.10.json`（本机有该文件，14778 字节） | 1.7.10 在干净 runner 上可能因缺少 version JSON 失败；需要给 `prepare_ci.py` 补 version JSON，或证明该文件不是必需。 |
| P0-5 | CI 文件本身未入 git | 3 个文件 | `.github/workflows/ci.yml`、`ci/prepare_ci.py`、`ci/versions.json` 当前都是 untracked | 不提交则 workflow 不存在、`prepare_ci.py` 不存在；或者 checkout 后没有这些文件。 |

### 4.2 本地路径与代理（P1，当前由 `prepare_ci.py` 在 CI 内清理）

| 项目 | 数量 | 文件 |
|---|---:|---|
| `org.gradle.java.home` pin | **39 个 core 适配器** | Forge 25 个：`1.7.10, 1.8, 1.8.8, 1.8.9, 1.9, 1.9.4, 1.10, 1.10.2, 1.11, 1.11.2, 1.12, 1.12.1, 1.12.2, 1.13.2, 1.14.2, 1.14.3, 1.14.4, 1.15, 1.15.1, 1.15.2, 1.16.1, 1.16.2, 1.16.3, 1.16.4, 1.16.5`；Fabric 5 个：`26.1, 26.1.1, 26.1.2, 26.2, 26.3`；NeoForge 9 个：`1.20.1, 1.20.2, 1.20.3, 1.20.4, 26.1, 26.1.1, 26.1.2, 26.2, 26.3`。路径均为 `core/<平台目录>/<版本>/gradle.properties`。 |
| 仓库级 pin 合计 | **43** | 以上 39 个 + 根 `gradle.properties`（`D:\Java\jdk 25`）+ `addons/Botania/Forge/{1.7.10,1.12.2,1.16.5}/gradle.properties`（3 个）。addons 不在本次 CI 矩阵内。 |
| HTTP/HTTPS 代理 | **60 个文件 / 240 行** | `core/Fabric Ver/` 全部 48 个；`core/Forge Ver/{1.8,1.8.8,1.8.9,1.9,1.9.4,1.10,1.10.2,1.11,1.11.2,1.12,1.12.1,1.12.2}` 12 个。每个文件 4 行 `systemProp.http/https.proxyHost/Port=127.0.0.1:7890`。 |

`ci/prepare_ci.py` 的 `clean_properties()` 会从 `core/**/gradle.properties` 删除这两类行，因此在 CI 中这两个阻塞已被缓解；但源文件仍带着本机 `D:\Java\...` 和 `127.0.0.1:7890`，本地构建与可复现性仍有问题。clean 只覆盖 `core/`，不包括根与 addons。

### 4.3 版本/属性错误（P1）

- **Fabric 1.14、1.14.1、1.14.2、1.14.3**：`gradle.properties` 写的是 `fabric_api_version=0.28.5+1.14`，但 README 明确这三个版本需要旧版 API `0.2.7 / 0.3.0`，`0.28.5+1.14` 只适用于 1.14.4。共 4 个文件。它们已被用户排除，不影响本次 workflow，但保留矩阵时不能直接放开。
- **Forge 1.10**：见 P0-2。
- 128 个适配器的 `minecraft_version` 与目录名一致，没有发现 MC 版本填错。
- README 的 Java 表（Fabric 全系 21）和 1.10 的缺失行属于文档不一致，不是构建失败点。

### 4.4 build.gradle / 构建环境假设（P1/P2）

| 项目 | 数量 | 具体 |
|---|---:|---|
| `mavenLocal()` | 12 个文件 | Forge `1.17.1, 1.18, 1.18.1, 1.18.2, 1.19, 1.19.1, 1.19.2, 1.19.3, 1.19.4, 1.20, 1.20.1` + NeoForge `1.20.1`。CI runner 的 mavenLocal 为空；若依赖只存在本机仓库会失败。目前日志/配置看是额外仓库，不是唯一来源。 |
| 第三方镜像 `bmclapi2.bangbang93.com` | 16 个文件 | Forge 1.21、1.21.1、1.21.3–1.21.11、26.1–26.3。虽然同时配置了官方仓库，镜像不可达会增加失败面。 |
| 动态/快照 ForgeGradle 版本 | 34 个文件（其中 31 个 enabled） | `2.2-SNAPSHOT`（1.10–1.11.2，4 个）、`3.+`（1.12.2 与 1.13.2–1.15.2，8 个）、`5.1.+`（1.16.x，5 个）、`1.2-SNAPSHOT`（1.7.10，1 个）、ForgeGradle 插件范围 `[7.0.3,8)`（1.21+，16 个）。构建不可完全复现，上游发布变化可能让 CI 未来变红。 |
| 1.6.4 Windows/PowerShell 与 JDK 回退路径 | 1 个适配器 | `build/build-164.ps1:8` 依次取 `INFWHAT_JDK8`、`JAVA_HOME`，最后仍回退 `D:\Java\jdk8u504-b01`；`:41` 探测 `D:\Java\jdk7\jre\lib\rt.jar`，不存在时用 `$jdk\jre\lib\rt.jar`。脚本使用 `powershell`、Windows 路径、`.exe`、`Get-FileHash`，只能跑 Windows runner。当前 `ci.yml` 已给 1.6.4 配 `windows-latest`，setup-java 8 会提供 `JAVA_HOME`；前提是脚本已提交。 |
| 1.6.4 的 libs | 1 个适配器，25,168,046 字节 | 包含 Minecraft/Forge MCP 命名 jar、lwjgl、Thaumcraft、SpecialSource、`mcp-to-srg.srg`。必须随源码提交或在 CI 获取；否则 1.6.4 无法编译。 |
| 1.7.10/1.12.x 的 Thaumcraft jar | 4 个适配器，共 46,648,165 字节 | 1.7.10 需要 `libs/Thaumcraft-1.7.10-4.2.3.5.jar`（12,565,807 字节）；1.12、1.12.1、1.12.2 各需要 `libs/Thaumcraft-1.12.2-6.1.BETA26.jar`（11,360,786 字节）。`1.7.10/build.gradle:27` 的注释还写着“The jar is kept out of version control in libs/”，但当前没有 ignore 规则；如果按注释不入库，CI 必失败。需要明确决定提交或由 CI 下载。 |
| 1.14–1.14.3 的 Fabric API | 4 个文件 | 见 4.3；已排除。 |
| 适配器根目录日志 | 189 个文件，8,882,812 字节 | 根 `.gitignore` 只忽略 `/*.log`，不忽略 `core/**/*.log`。执行 `git add core` 会把 Forge 1.21.x 的 23 个 `build-*.log` 等一并提交，增加仓库体积。建议新增忽略规则。 |

已核对通过、不是阻塞的项目：

- 0 个适配器缺少 `gradlew`、`gradlew.bat`、`gradle-wrapper.jar`。
- 0 个适配器缺少 `build.gradle` 引用的 `src/main/templates` 或 `src/generated/resources`。
- 0 个适配器缺少 `build.gradle` 实际 `files('libs/...')` 引用的 jar（被引用的 4 个 jar 都在）。
- 0 个适配器 `minecraft_version` 与目录名不一致。
- `ci/prepare_ci.py` 已存在，且能清理 39 个 pin 与 60 个代理文件；它没有覆盖根和 addons，但 CI 矩阵只用 core。
- `ci/generate_manifest.py` 是本地生成脚本，硬编码 `D:\JavaYY\InfWh Transplant`，且 `gradle` 字段留空；如重跑会覆盖当前 `versions.json` 并丢掉 `mc`、`gradleWrapperVersion`、`reason`。当前 workflow 不调用它，但建议要么修正它，要么把 `ci/versions.json` 视为唯一数据源。

## 5. git 跟踪与体积

- `git ls-files core` = **0**；`core/` 整个未跟踪。`.github/`、`ci/` 也未跟踪。
- `core/` 全部内容：**5,020,085,144 字节**（约 4.68 GiB），29,998 个文件。
- `core/**/.gradle`：**4,507,579,503 字节**（约 4.20 GiB）——被 ignore，不要提交。
- `core/**/build`：**292,728,080 字节**（约 279.2 MiB）——被 ignore，不要提交。
- `core/**/libs`：**71,816,211 字节**（约 68.5 MiB）——**必须提交或由 CI 获取**；分布在 Forge 1.6.4（25.2 MB）、1.7.10（12.6 MB）、1.12 / 1.12.1 / 1.12.2（各 11.36 MB）。
- 根目录 `Build Outputs/`：**38,859,922 字节**（约 37.1 MiB，177 个文件），untracked；与 CI 构建无关，可不提交。
- 适配器根日志：189 个文件，8,882,812 字节（约 8.5 MiB），按当前 ignore 规则会被提交。
- 按当前 ignore 规则排除 `build/.gradle/bin/run` 后的 core 候选提交量：**147,908,621 字节（约 141.1 MiB），9,971 个文件**；其中含上述日志，若忽略日志约 139 MB（约 132.6 MiB）。

CI 需要从 git 看到的最小集合：

1. `core/**` 的源码、`gradle.properties`、`build.gradle`、`settings.gradle`、`gradlew`、`gradlew.bat`、`gradle/wrapper/*`、`src/main/templates`、`src/main/resources`、`src/generated/resources`。
2. `core/**/libs/*`（1.6.4、1.7.10、1.12 / 1.12.1 / 1.12.2）。
3. `core/Forge Ver/1.6.4/build/build-164.ps1`（必须 `git add -f` 或移出被 ignore 的 `build/`）。
4. `.github/workflows/ci.yml`、`ci/versions.json`、`ci/prepare_ci.py`。

不要提交：`core/**/build`、`core/**/.gradle`、`core/**/run*`、`core/**/bin`、适配器根日志、`.vscode`。根 `.gitignore` 目前额外加了 `/*.log`、`scratch/`、`.ci-work/`，但没有处理适配器日志。

## 6. 让当前 workflow 变绿的最小动作

1. 提交 `core/`、`.github/`、`ci/`；对 1.6.4 脚本使用 `git add -f`，确认 `libs` 入库。
2. 修复 Forge 1.10 的依赖坐标（`1.10-12.18.0.2000-1.10.0` 应如何传给 ForgeGradle 2.2 需要按该插件版本确认），或在修复前把 1.10 的 `enabled` 改为 `false`。这是当前 116 个 job 中唯一的已知构建失败点。
3. 给 `ci/prepare_ci.py --legacy` 补 `caches/minecraft/versionJsons/1.7.10.json`（可复用脚本里已用的 Mojang `version_manifest_v2.json` 数据），或验证 1.7.10 不依赖它。
4. 确认 1.6.4 在 Windows runner + JDK 8 上能拿到脚本、libs 与 `INFWHAT_JDK8`/`JAVA_HOME`；当前脚本已支持环境变量覆盖，硬编码路径只剩回退值。
5. 建议忽略适配器日志并考虑分阶段矩阵：116 个 job × 60 分钟、每个 job 都要下载 Gradle/Forge/Loom 依赖，GitHub 托管 runner 成本与并发压力很大。当前 `ci.yml` 是全量 `enabled` 矩阵，没有版本分片。
6. 若决定按“适配器 FE 功能”口径处理 Forge 1.20.2+，只把 19 个没有 FE 的版本改成 `enabled:false`（详情见第 2 节）。

## 7. 本次创建/更新的文件

- `ci/versions.json`：128 个 adapter 的完整矩阵，包含 116 个 enabled 与 12 个 excluded；字段见第 1 节。
- `docs/core/development/InfinityWhat-全版本CI-阻塞审计.md`：本报告。
