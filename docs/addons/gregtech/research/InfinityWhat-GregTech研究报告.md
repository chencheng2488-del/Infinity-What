# Infinity What × GregTech 研究报告（实现层）

> 日期：2026-11-18
> 状态：源码研究完成；未修改任何 GT / Infinity What 代码，未创建附属工程
> 用途：后续开工 `Infinity What:GregTech Addition` 时的实现索引、踩坑清单和版本决策依据
> 对应方案：[InfinityWhat-GregTech附属方案.md](../design/InfinityWhat-GregTech附属方案.md)

---

## 0. 结论先行

### 0.1 版本优先级

| 优先级 | 版本 | 实际加载器/版本 | 理由 |
|---|---|---|---|
| 1 | **GTM 1.20.1** | Forge 47.4.0，GTCEu `8.0.0` | 当前主分支，API 文档最全，能源/盖板/多方块扩展点齐全；**不是 NeoForge** |
| 2 | **GTM 1.21.1** | NeoForge 21.1.248，GTCEu `8.0.0` | 与 1.20.1 同一套 8.0 架构，主要差异在 capability 注册与网络/数据包 |
| 3 | GTCE 1.12.2 | Forge 14.23.5.2847，GTCE `1.17.1.0` | 独立 1.12.2 代码线；能源/配方/多方块可做，但**没有维护与污染系统** |
| 4 | GT5U / GTNH 1.7.10 | Forge 10.13.4.1614 | 字段最开放，改机器最容易；但 GTNH 是高度策展整合包，默认只能提供关闭的管理员工具 |
| 5 | GTCEu 1.19.2 | Forge 43.2.19，GTCEu `1.2.3.a` | 旧 8.0 前架构，仅在有明确需求时做 |
| — | 1.18.2 GTCEu | **不存在可用分支** | `GregTechCEu/GregTech` 目前只有 master（1.12.2）与 2.8.x 发布分支；`GregTech-Modern` 最早只有 1.19.2 |
| — | GT6 | 不做 | 机器/能源/配方体系完全不同，受众小，公开仓库未确认，投入产出比最低 |

### 0.2 关键结论

1. **方案中的“1.20.1 NeoForge”需要修正**：1.20.1 分支使用 **Forge 47.4.0 + ModDevGradle `legacyforge`**；只有 1.21.1 使用 NeoForge 21.1.248。
2. **GTM 8.0 是一次大重构，旧教程基本失效**：
   - `MetaTileEntity` 已删除，`MetaMachine` 直接成为 BlockEntity；
   - 机器行为集中到 `MachineDefinition`（配方类型、RecipeModifier、beforeWorking/onWorking/afterWorking 回调）；
   - 新增 `MachineTrait` 系统，traits 必须在机器 `onLoad()` 之前附加；
   - GUI 从 LDLib 迁移到 **ModularUI2（MUI2）**；
   - 存档/同步改为 `sync_system`（`@SaveField`、`@SyncToClient`）；
   - 多方块 `FactoryBlockPattern` → `MultiblockPatternBuilder`，`aisle` → `slice`，方向参数顺序反转。
3. **加速核心的“速度”部分可以零 mixin 实现**：`CoverBehavior` 通过 `ICoverable.subscribeServerTick` 订阅 tick，拿到 `IRecipeLogicMachine` 后调用 `RecipeLogic.setProgressDelta(speed - 1)`。EU/t 默认不变，符合方案。
4. **加速核心的“产出倍率”没有干净的公开钩子**：
   - `GTRecipe.outputModifier` 会被 `NotifiableItemStackHandler` / `NotifiableFluidTank` 调用，但流体分支随后执行 `output.setAmount(amount)`，会把倍率覆盖掉；
   - 物品分支可以放大，但记录用量时仍有边界问题；
   - 要同时支持物品/流体/概率产物，必须 mixin `RecipeLogic.onRecipeFinish` 或 `RecipeHelper.handleRecipeIO`，或在配方启动前替换 `lastRecipe.outputs`。
5. **并行核心不能靠改 `GTRecipe.parallels`**：GTM 的并行由 `RecipeModifier` 在配方启动前用 `ContentModifier.multiplier(parallel)` 把输入/输出/耗时一起放大；`parallels` 字段本身只影响 EUt 分摊和 `getTotalRuns()`（后者影响概率产物的 roll 次数）。运行中改 `parallels` 不会复制物品/流体的确定性产出。
6. **无限 EU 源有官方参考实现**：`CreativeEnergyContainerMachine` 继承 `TieredMachine`，`onLoad()` 订阅 server tick，每 tick 向相邻 `IEnergyContainer` 调用 `acceptEnergyFromNetwork(...)`。我们的无限源可以照这个模型做，不需要改能源网。
7. **无线输电塔不需要改 GT 能源网**：
   - 接入塔实现 `IEnergyContainer`（只收），作为电缆网端点；
   - 配电塔每 tick 扫描范围内的 `IEnergyContainer` 并主动推电；
   - owner/队伍直接用 `MachineOwner.getOwner(uuid).getMembers()`，天然兼容 FTB Teams / Argonauts。
8. **免维护盖板在 GTM 可行且零 mixin**：扫描多方块控制器的 `MaintenanceHatchPartMachine`，每 N tick `setMaintenanceProblems(NO_PROBLEMS)`（`NO_PROBLEMS = 0b111111`）。
9. **GTM 8.0 的“污染”已改名为环境危害（Environmental Hazard）**：数据在 `EnvironmentalHazardSavedData`，按 `ChunkPos` 存 `HazardZone`；净化就是 `removeZone(chunkPos)`。GT 自带的 `EnvironmentalHazardCleanerTrait` 只能在机器工作时清理，不能直接用于独立方块。
10. **GTCE 1.12.2 没有维护系统，也没有污染系统**：全源码搜索 `maintenance` / `pollution` 无命中。方案中的 7、8 两项在 GTCE 上应标记为 N/A，而不是“低优先级”。
11. **GTCE 的加速核心成本高于 GTM**：
    - `Recipe` 不可变，`duration` 是 final；
    - `AbstractRecipeLogic.setMaxProgress(int)` 是 public，但 `MetaTileEntity` 没有公开的 trait getter，`mteTraits` 是 protected；
    - 因此要么反射 `mteTraits` 找 `AbstractRecipeLogic`，要么 mixin；1.12.2 还没有原生 Mixin。
12. **GT5U/GTNH 的加速核心反而最容易**：`MTEMultiBlockBase` 和 `MTEBasicMachine` 的 `mProgresstime`、`mMaxProgresstime`、`mOutputItems`、`mOutputFluids` 都是 public 字段；盖板有 `doCoverThings(byte, long)` tick 钩子。
13. **GT5U 的污染可以直接负数清除**：`Pollution.addPollution(world, chunkX, chunkZ, -amount)` 明确允许负值并在 0 处钳制。
14. **GTM / GTCE 的 mod id 都会造成“看起来一样”**：
    - GTM/GTCEu：`gtceu`
    - GTCE 1.12.2 与 GT5U/GTNH：`gregtech`
    - 不能只靠 modid 判断家族，必须结合 MC 版本、加载器、类是否存在（`com.gregtechceu.gtceu` vs `gregtech`）。
15. **GTM 8.0 的 `MachineTrait` 不能在机器加载后动态附加**：`MachineTraitHolder.attachTrait` 在 `allowTraitAttachment=false` 后会抛异常。因此“给任意 GT 机器装核心”应走**盖板 + tick + 公开字段**或 **SavedData + mixin**，不要设计成运行时挂 trait。
16. **GTCEu 1.12.2 legacy 与 GTCE 1.12.2 是两条线**：`GregTechCEu/GregTech` 的 master 是 1.12.2 的 GTCEu fork（README 写 “GregTech CE: Unofficial”），`GregTechCE/GregTech` 才是原版 GTCE。二者包名都从 `gregtech` 开始，但 API 和版本不同，不能混用。

### 0.3 功能可行性总表

| # | 功能 | GTM 1.20.1 | GTM 1.21.1 | GTCE 1.12.2 | GT5U/GTNH | 需要 mixin？ |
|---|---|---|---|---|---|---|
| 1 | 无限 EU 源 `infinite_eu_source` | ✅ 参考 `CreativeEnergyContainerMachine` | ✅ | ✅ `IEnergyContainer` + `EnergyContainerHandler` | ✅ `IEnergyConnected` | 否 |
| 2 | EU 接入塔 `eu_beacon` | ✅ `IEnergyContainer` 端点 + SavedData | ✅ | ⚠️ 需自建端点/电网 | ⚠️ 需接 GT5U E-net | 否 |
| 3 | EU 配电塔 `eu_anchor` | ✅ 扫描 + `acceptEnergyFromNetwork` | ✅ | ⚠️ 需自建推电 | ⚠️ 需 `emitEnergyToNetwork` | 否 |
| 4 | 加速核心 `overclock_core` | ✅ 速度；⚠️ 产出需 mixin | ✅ | ⚠️ 反射或 mixin | ✅ public 字段 | 部分 |
| 5 | 核心配置器 `core_configurator` | ✅ NBT | ✅ | ✅ NBT | ✅ NBT | 否 |
| 6 | 核心拆卸器 `core_remover` | ✅ | ✅ | ✅ | ✅ | 否 |
| 7 | 免维护盖板 `maintenance_free_cover` | ✅ `MaintenanceHatchPartMachine` | ✅ | ❌ 无维护系统 | ✅ `MTEHatchMaintenance` 布尔量 | 否 |
| 8 | 污染净化器 `pollution_scrubber` | ✅ 环境危害 | ✅ | ❌ 无污染系统 | ✅ `Pollution.addPollution(..., -n)` | 否 |
| 9 | 零件总厂 `small_parts_factory` | ✅ 多 recipeTypes 多方块 | ✅ | ✅ `RecipeMapMultiblockController` | ✅ `MTEMultiBlockBase` | 否 |
| 10 | 并行核心 `parallel_core` | ⚠️ 需 mixin/RecipeModifier | ⚠️ | ❌ 无并行系统 | ✅ `maxParallel` | 是（GTM） |
| 11 | 输电塔扫描器 `tower_scanner` | ✅ | ✅ | ✅ | ✅ | 否 |

> 图例：✅ 可行且路径清晰；⚠️ 可行但需要额外适配/风险较高；❌ 该系统不存在，功能不适用。

---

## 1. 研究范围与方法

### 1.1 已下载的源码树

源码位于被 `.gitignore` 忽略的 `local/` 下，不会被提交：

| 源码树 | 本地路径 | MC | 加载器 | 说明 |
|---|---|---|---|---|
| GTM 1.20.1 | `local/references/gregtech/gt-src/gtm-1.20.1` | 1.20.1 | Forge 47.4.0 | 主线，GTCEu 8.0.0 |
| GTM 1.21.1 | `local/references/gregtech/gt-src/gtm-1.21` | 1.21.1 | NeoForge 21.1.248 | 主线新平台，GTCEu 8.0.0 |
| GTM 1.19.2 | `local/references/gregtech/gt-src/gtm-1.19.2` | 1.19.2 | Forge 43.2.19 | 旧架构，GTCEu 1.2.3.a |
| GTCE 1.12.2 | `local/references/gregtech/gt-src/gtce-1.12.2` | 1.12.2 | Forge 14.23.5.2847 | 原版 GTCE 1.17.1.0 |
| GTCEu 1.12.2 legacy | `local/references/gregtech/gt-src/gtceu-1.12.2-legacy` | 1.12.2 | Forge | GTCEu 的 1.12.2 fork，2.8.x 系列 |
| GT5U / GTNH | `local/references/gregtech/gt-src/gtnh-gt5u` | 1.7.10 | Forge 10.13.4.1614 | GTNewHorizons/GT5-Unofficial master |

下载的 zip 在解压后已删除。源码只读，没有修改。

### 1.2 版本与构建矩阵

| 家族 | MC | 加载器 | Java | 构建工具 | mod id | 版本 |
|---|---|---|---|---|---|---|
| GTM 1.20.1 | 1.20.1 | Forge 47.4.0 | 17 | ModDevGradle 2.0.86（`legacyforge`） | `gtceu` | `8.0.0` |
| GTM 1.21.1 | 1.21.1 | NeoForge 21.1.248 | 21 | ModDevGradle 2.0.141 | `gtceu` | `8.0.0` |
| GTM 1.19.2 | 1.19.2 | Forge 43.2.19 | 17 | Architectury Loom | `gtceu` | `1.2.3.a` |
| GTCE 1.12.2 | 1.12.2 | Forge 14.23.5.2847 | 8（Jabel 可写高版本语法） | ForgeGradle 2.3 fork（`build.gradle.kts`） | `gregtech` | `1.17.1.0` |
| GTCEu 1.12.2 legacy | 1.12.2 | Forge | 8 目标 | RetroFuturaGradle | `gregtech` | 2.8.x |
| GT5U / GTNH | 1.7.10 | Forge 10.13.4.1614 | 8 目标（JVM Downgrader） | RetroFuturaGradle | `gregtech` | master |

### 1.3 Maven / 依赖

GTM 官方 Maven：`https://maven.gtceu.com`

README 给出的依赖写法（按平台）：

```gradle
// Forge 1.20.1
implementation fg.deobf("com.gregtechceu.gtceu:gtceu-1.20.1:8.0.0")

// NeoForge 1.21.1（MDG，不要 fg.deobf）
implementation "com.gregtechceu.gtceu:gtceu-1.21.1:8.0.0"
```

> 分支内 `mod_version = 8.0.0`；Maven 上实际可用的 release 版本以 `maven.gtceu.com` 为准。若 8.0.0 尚未发布，需要改用对应的 release 版本并重新核对 8.0 重构是否已进入该版本。

GTCE 1.12.2 没有官方 Maven（源码构建/CurseForge 发布为主），附属一般用 `compileOnly` + 本地 jar 或 CurseMaven。

### 1.4 重点阅读的文件

#### GTM 1.20.1

| 主题 | 文件 |
|---|---|
| 能源接口 | `src/main/java/com/gregtechceu/gtceu/api/capability/IEnergyContainer.java` |
| 能源 capability | `.../api/capability/GTCapability.java`、`GTCapabilityHelper.java` |
| 电缆能源网 | `.../common/pipelike/cable/EnergyNetHandler.java`、`EnergyNet.java` |
| 机器能源容器 | `.../api/machine/trait/notifiable/NotifiableEnergyContainer.java` |
| 无限 EU 参考 | `.../common/machine/storage/CreativeEnergyContainerMachine.java` |
| 配方状态机 | `.../api/machine/trait/recipe/RecipeLogic.java` |
| 配方对象 | `.../api/recipe/GTRecipe.java`、`RecipeHelper.java` |
| 机器基类 | `.../api/machine/MetaMachine.java`、`MachineDefinition.java` |
| 机器 trait | `.../api/machine/trait/MachineTrait.java`、`MachineTraitHolder.java` |
| 多方块 | `.../api/machine/multiblock/WorkableMultiblockMachine.java`、`WorkableElectricMultiblockMachine.java` |
| 盖板 | `.../api/cover/CoverBehavior.java`、`CoverDefinition.java`、`.../api/capability/ICoverable.java` |
| 盖板注册/物品 | `.../common/data/GTCovers.java`、`GTItems.java` |
| 机器注册 | `.../api/registry/registrate/GTRegistrate.java`、`MachineBuilder.java`、`MultiblockMachineBuilder.java` |
| 配方类型 | `.../common/data/GTRecipeTypes.java` |
| 多方块范例 | `.../common/data/machines/GCYMMachines.java`（`LARGE_MATERIAL_PRESS`、`LARGE_CUTTER`） |
| 维护 | `.../common/machine/multiblock/part/MaintenanceHatchPartMachine.java` |
| 环境危害 | `.../common/capability/EnvironmentalHazardSavedData.java`、`.../common/machine/trait/hazard/EnvironmentalHazardCleanerTrait.java` |
| 排气/危害源 | `.../common/machine/multiblock/part/MufflerPartMachine.java` |
| owner/队伍 | `.../common/machine/owner/MachineOwner.java`、`PlayerOwner.java` |
| 电压表 | `.../api/GTValues.java` |
| 8.0 迁移 | `docs/content/Modpacks/Changes/v8.0.0.md` |
| 配方执行 | `docs/content/Development/Recipe-Logic/Recipe-Execution.md` |
| 自定义机器 | `docs/content/Modpacks/Examples/Custom-Machines.md` |
| 多方块结构 | `docs/content/Modpacks/Multiblocks/Patterns.md` |

#### GTCE 1.12.2

| 主题 | 文件 |
|---|---|
| 能源接口 | `src/main/java/gregtech/api/capability/IEnergyContainer.java` |
| 能源实现 | `.../api/capability/impl/EnergyContainerHandler.java` |
| 能源 capability | `.../api/capability/GregtechCapabilities.java` |
| 配方 | `.../api/recipes/Recipe.java`、`RecipeMap.java` |
| 配方逻辑 | `.../api/capability/impl/AbstractRecipeLogic.java`、`MultiblockRecipeLogic.java` |
| 机器基类 | `.../api/metatileentity/MetaTileEntity.java` |
| 多方块 | `.../api/metatileentity/multiblock/MultiblockControllerBase.java`、`MultiblockWithDisplayBase.java`、`RecipeMapMultiblockController.java` |
| 结构 | `.../api/multiblock/FactoryBlockPattern.java`、`BlockPattern.java` |
| 盖板 | `.../api/cover/CoverBehavior.java` |
| 注册 | `.../api/GregTechAPI.java`、`.../common/metatileentities/MetaTileEntities.java` |
| 工作接口 | `.../api/capability/IWorkable.java` |

#### GT5U / GTNH

| 主题 | 文件 |
|---|---|
| 能源接口 | `src/main/java/gregtech/api/interfaces/tileentity/IEnergyConnected.java` |
| 基础机器 | `.../api/metatileentity/BaseMetaTileEntity.java` |
| 多方块基类 | `.../api/metatileentity/implementations/MTEMultiBlockBase.java` |
| 单方块基类 | `.../api/metatileentity/implementations/MTEBasicMachine.java` |
| 维护仓 | `.../api/metatileentity/implementations/MTEHatchMaintenance.java` |
| 配方 | `.../api/util/GTRecipe.java` |
| 配方表 | `.../api/recipe/RecipeMaps.java` |
| 污染 | `.../common/pollution/Pollution.java`、`PollutionHelper.java` |
| 盖板 | `.../common/covers/Cover.java` |
| 注册 | `.../loaders/preload/LoaderMetaTileEntities.java` |
| Mixin | `src/main/resources/mixins.gregtech.json`、`mixins.gregtech.early.json`、`mixins.gregtech.late.json` |

---

## 2. GTM 1.20.1 / 1.21.1（GTCEu 8.0）

### 2.1 架构变化（8.0）

这是本次研究最重要的发现。GTM 8.0 与 1.7.x/1.6.x 的写法差异巨大，方案里提到的 `MetaTileEntity` 在 8.0 已不存在。

#### 2.1.1 `MetaMachine` 直接是 BlockEntity

- `MetaMachine extends ManagedSyncBlockEntity implements IGregtechBlockEntity, ...`
- 机器实例创建函数签名：`(BlockEntityCreationInfo) -> MetaMachine`
- 旧的 `MetaTileEntity` / `MetaMachineBlockEntity` 双类结构已合并。
- 机器销毁钩子：`onMachineDestroyed`；放置钩子：`onMachinePlaced`；交互：`onUse` / `onUseWithItem`。

#### 2.1.2 `MachineDefinition` 承载机器定义

`MachineDefinition` 保存：

- `GTRecipeType[] recipeTypes`
- `RecipeModifier recipeModifier`
- `beforeWorking` / `onWorking` / `afterWorking` / `onWaiting` 回调
- `allowCoverOnFront`、`rotationState`、`appearance`、`tooltipBuilder`
- `recipeOutputLimits`

机器本身只负责状态与 trait；配方类型、配方修改器、回调都在 definition 上。**definition 是按机器类型共享的，不是按机器实例**，所以不能把“每台机器的加速核心参数”写进 definition。

#### 2.1.3 `MachineTrait` 系统

- `MachineTrait` 是通用行为/能力载体；`MachineTraitHolder` 管理 traits。
- **traits 必须在机器 `onLoad()` 之前附加**；`MachineTraitHolder` 在加载后会设置 `allowTraitAttachment = false`，之后 `attachTrait` 抛 `IllegalStateException`。
- `MachineTrait` 可以订阅 server tick：`subscribeServerTick(...)`。
- 如果 trait 实现 capability 接口，`MetaMachine#getCapability` 会按 `capabilityValidator` 返回它。
- `attachPersistentTrait(name, trait)` 可让 trait 数据随机器存档。

**对附属的含义**：不要设计“右键机器 → 给它挂一个加速 trait”的方案；这条路径在 8.0 不可行（除非 mixin 改 `allowTraitAttachment`，不值得）。

#### 2.1.4 其它 8.0 变化

- 同步系统：`@SaveField` / `@SyncToClient` / `@RerenderOnChanged`。
- GUI：ModularUI2（`brachy.modularui`），不再使用 LDLib。
- 多方块：`MultiblockPatternBuilder.start(sliceDir, stringDir, charDir)`，`slice` 替代 `aisle`；旧代码方向参数需要反转。
- 维护接口：`IMaintenanceMachine` 删除，直接用 `MaintenanceHatchPartMachine`。
- 环境危害：`IEnvironmentalHazardCleaner` 删除，改用 `EnvironmentalHazardCleanerTrait`。

### 2.2 能源系统

#### 2.2.1 `IEnergyContainer`

路径：`com.gregtechceu.gtceu.api.capability.IEnergyContainer`

核心方法：

```java
long acceptEnergyFromNetwork(Direction side, long voltage, long amperage);
boolean inputsEnergy(Direction side);
default boolean outputsEnergy(Direction side) { return false; }
long changeEnergy(long differenceAmount);
long getEnergyStored();
long getEnergyCapacity();
long getInputAmperage();
long getInputVoltage();
default long getOutputAmperage() { return 0; }
default long getOutputVoltage() { return 0; }
```

约定：

- 机器之间传电必须用 `acceptEnergyFromNetwork`，不要用 `changeEnergy`。
- `acceptEnergyFromNetwork` 返回“实际使用的安培数”，0 表示没接受。
- 输入电压超过机器承受值会爆炸（电压是机器 tier 决定的）。
- `getEnergyCanBeInserted() = capacity - stored`。

#### 2.2.2 能源网是“被动推送”

`EnergyNetHandler` 实现 `IEnergyContainer`，但它只在**有人调用 `acceptEnergyFromNetwork`** 时才转发：

- 发电机/电池/无限源每 tick 主动找相邻 `IEnergyContainer` 并调用 `acceptEnergyFromNetwork`；
- 电缆网再按路径把电送到目标机器/能源仓；
- 电缆不会主动“抽”发电机的电。

因此：

- **无限 EU 源**必须自己每 tick 主动推电（或作为发电机接入 GT 的 generator 逻辑）。
- **配电塔**也必须自己每 tick 扫描并推电，不能只实现一个“无线能源仓”等着别人来抽。

#### 2.2.3 官方参考：`CreativeEnergyContainerMachine`

路径：`com.gregtechceu.gtceu.common.machine.storage.CreativeEnergyContainerMachine`

关键结构：

```java
public class CreativeEnergyContainerMachine extends TieredMachine
        implements ILaserContainer, IMuiMachine, IControllable {

    @SaveField private long voltage = 0;
    @SaveField private int amps = 1;
    @SaveField private boolean source = true;

    @Override
    public void onLoad() {
        super.onLoad();
        subscribeServerTick(this::updateEnergyTick);
    }

    protected void updateEnergyTick() {
        // ... 每 20 tick 统计 IO
        if (!workingEnabled || !source || voltage <= 0 || amps <= 0) return;
        int ampsUsed = 0;
        for (var facing : GTUtil.DIRECTIONS) {
            var opposite = facing.getOpposite();
            IEnergyContainer container = GTCapabilityHelper.getEnergyContainer(
                    getLevel(), getBlockPos().relative(facing), opposite);
            if (container == null) {
                container = GTCapabilityHelper.getLaser(
                        getLevel(), getBlockPos().relative(facing), opposite);
            }
            if (container != null && container.inputsEnergy(opposite)
                    && container.getEnergyCanBeInserted() > 0) {
                ampsUsed += container.acceptEnergyFromNetwork(opposite, voltage, amps - ampsUsed);
                if (ampsUsed >= amps) break;
            }
        }
    }
}
```

附属的无限 EU 源可以：

- 直接继承 `TieredMachine`（或普通 `MetaMachine`），实现 `IEnergyContainer`；
- 用 `@SaveField` 保存 tier/amperage/开关；
- `onLoad()` 里 `subscribeServerTick`；
- 每 tick 按 GUI 配置推电；
- 默认只开放 LV/MV，高 tier 需配置开启。

#### 2.2.4 无线输电塔的落点

**接入塔 `eu_beacon`**：

- 实现 `IEnergyContainer`，`inputsEnergy(side) = true`（可配置面），`acceptEnergyFromNetwork` 把电记入“无线电网”缓冲；
- 电极/电缆把接入塔当成一个普通能源仓端点；
- 每 tick 从缓冲向同一 owner 的配电塔分配。

**配电塔 `eu_anchor`**：

- 每 N tick（默认 10 或 20）扫描半径内所有 `BlockEntity`，通过 `GTCapabilityHelper.getEnergyContainer(level, pos, side)` 找到 `IEnergyContainer`；
- 按 GUI 设定的 `voltage` / `amperage` 调用 `acceptEnergyFromNetwork(side, voltage, amps)`；
- 超过目标机器输入电压时给出警告（或按配置拒绝输出）。

**无线电网**：

- 不需要改 `EnergyNet`；
- 建议用 `SavedData`（每个 `ServerLevel` 一个，或主世界一个全局表）保存 `owner -> endpoints + buffer`；
- 只做路由与短缓冲，不复制、不长期囤电；
- owner 用 `MachineOwner.getOwner(uuid).getMembers()` 判断同队；
- 跨维度默认关闭，开启时按维度分别存端点。

> 注意：`MetaMachine` 自带 `ownerUUID` 字段和 `MachineOwner` 体系；如果塔做成 GT 机器，可以直接复用；如果做成普通 BlockEntity，需要自己存 UUID 并调用 `MachineOwner`。

### 2.3 配方与 `RecipeLogic`

#### 2.3.1 状态机

路径：`com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic`

状态：`IDLE` / `WORKING` / `WAITING` / `SUSPEND`

关键字段（Lombok getter）：

| 字段 | 类型 | 说明 |
|---|---|---|
| `status` | `Status` | 当前状态 |
| `isActive` | `boolean` | 是否运行 |
| `lastRecipe` | `GTRecipe` | 当前运行配方（copy，可能不在 RecipeManager 中） |
| `lastUnrolledRecipe` | `GTRecipe` | 展示用未 roll 配方 |
| `lastOriginRecipe` | `GTRecipe` | 修改前的原始配方 |
| `progress` | `int` | 当前进度 |
| `duration` | `int` | 配方总时长 |
| `chanceCaches` | `IdentityHashMap` | 概率缓存 |
| `consumedInputs` | `ConsumedInputsData` | 已消耗输入记录 |

关键方法：

```java
public void setProgress(int progress);
public void setProgressDelta(int delta);
public double getProgressPercent();
public void serverTick();
public void setupRecipe(GTRecipe recipe);
public void onRecipeFinish();
public ActionResult handleRecipeIO(GTRecipe recipe, IO io);
public ActionResult handleTickRecipeIO(GTRecipe recipe, IO io);
public void resetRecipeLogic();
```

运行流程：

1. `serverTick()`：如果 `progress < duration` → `handleRecipeWorking()`（每 tick 推进 1，并处理 tick 输入/输出/EU）。
2. `progress >= duration` → `onRecipeFinish()`。
3. `onRecipeFinish()` → `afterWorking()` → `handleRecipeIO(lastRecipe, IO.OUT)` → 重新检查/启动下一配方。

#### 2.3.2 产出结算与 `outputModifier`

`GTRecipe` 的字段：

```java
public final Map<RecipeCapability<?>, List<Content>> inputs;
public final Map<RecipeCapability<?>, List<Content>> outputs;
public final Map<RecipeCapability<?>, List<Content>> tickInputs;
public final Map<RecipeCapability<?>, List<Content>> tickOutputs;
public int duration;
public int parallels;
public int subtickParallels;
public int batchParallels;
public BiConsumer<GTRecipe, Object> outputModifier = (recipe, object) -> {};
public CompoundTag data;
```

`GTRecipe.mutateOutput(Object stack)`：

```java
public void mutateOutput(Object stack) {
    if (this.outputModifier != null) outputModifier.accept(this, stack);
}
```

调用点：

- `NotifiableItemStackHandler.handleRecipe` 的物品输出分支：
  ```java
  ItemStack output = items[0].copyWithCount(amount);
  if (recipe != null) recipe.mutateOutput(output);
  // insertItem(output)
  ```
- `NotifiableFluidTank.handleRecipe` 的流体输出分支：
  ```java
  FluidStack output = fluids[0].copy();
  if (recipe != null) recipe.mutateOutput(output);
  output.setAmount(amount);   // ← 覆盖 modifier 对 amount 的修改
  ```

结论：

- **物品**：`outputModifier` 可以放大数量（例如 `stack.setCount(stack.getCount() * multiplier)`）。
- **流体**：`outputModifier` 改 `amount` 会被后面的 `setAmount(amount)` 覆盖，**不能靠它做流体倍率**。
- **概率产物**：概率在 `RecipeRunner` 里已经 roll 过，`outputModifier` 只能放大已 roll 出的产物，不能增加 roll 次数。
- **ME/其它输出仓**：只有实现了 `mutateOutput` 调用的 handler 才受 `outputModifier` 影响；GT 自带的 item bus / fluid tank 会调用，第三方输出仓不一定。

#### 2.3.3 并行语义

`GTRecipe.parallels` 不是“运行时并行数”：

- `getTotalRuns() = parallels * subtickParallels * batchParallels`
- `RecipeHelper.getRecipeEUtTier` 等处在 `parallels > 1` 时把 EUt 除以 `parallels`；
- `RecipeRunner` 在 roll 概率产物时使用 `recipe.getTotalRuns()` 作为 roll 次数：
  ```java
  chancedContents = logic.roll(cap, chancedContents, cache, recipe.getTotalRuns());
  ```
- 真正的确定性产出放大发生在 `RecipeModifier` 阶段，例如 `GTRecipeModifiers.hatchParallel`：
  ```java
  recipe.copy(ContentModifier.multiplier(parallel))
  ```
  这会把输入、输出、duration 一起缩放。

因此：

- 运行中改 `lastRecipe.parallels` **不会复制物品/流体的确定性产出**；它只会改变 EUt 分摊和概率产物的 roll 次数（可能让概率产物变多，但不是“并行”语义）；
- 要做“并行核心”，需要在配方启动前通过 `RecipeModifier`/`doModifyRecipe` 复制配方，或者 mixin `RecipeHelper.handleRecipeIO` 的 `IO.OUT` 分支；
- 方案里的“并行核心默认关闭、与加速核心互斥”是合理的，但实现成本比预期高。

#### 2.3.4 加速核心的实现建议

**速度倍率（零 mixin）**：

```java
// 盖板每 server tick
if (machine instanceof IRecipeLogicMachine rlm) {
    RecipeLogic logic = rlm.getRecipeLogic();
    if (logic.isWorking()) {
        logic.setProgressDelta(speedMultiplier - 1);
    }
}
```

- `setProgressDelta` 是 public；
- EU/t 仍由 `handleRecipeWorking()` 每 tick 消耗一次，默认不随速度翻倍，符合方案“EU 倍率默认 1x”；
- 进度可能超过 `duration`，`serverTick` 在同一个 tick 只结算一次，超出部分浪费；
- 高倍率时建议钳制 `speedMultiplier`，避免 `progress` 溢出或 tick 卡死。

**产出倍率（需要 mixin 或配方复制）**：

- 方案 A（物品可用，流体不可用）：盖板在 `lastRecipe` 变化时设置 `outputModifier`。
- 方案 B（推荐，完整覆盖）：mixin `RecipeLogic.onRecipeFinish`，在 `handleRecipeIO(lastRecipe, IO.OUT)` 之前把 `lastRecipe.outputs`/`tickOutputs` 的 `Content` 复制并乘以倍率；或用 `ContentModifier.multiplier` 生成新列表。
- 方案 C：mixin `RecipeHelper.handleRecipeIO`，只对 `io == IO.OUT` 的调用做倍率。
- 方案 D：在 `setupRecipe` 之后替换 `lastRecipe`（需要 mixin/反射，因为 `lastRecipe` 没有 public setter）。

**防重复放大**：`onRecipeFinish` 可能会用 `lastOriginRecipe.copy()` 重新修改并再次 `setupRecipe`。如果直接改 `lastRecipe.outputs`，必须用 `GTRecipe.data` 标记（例如 `data.putBoolean("infwhat_scaled", true)`）或按 recipe id + 机器位置记录，避免每周期重复乘。

**EU 倍率**：方案要求可选 `EU 倍率`。GTM 的 EU 消耗在 `tickInputs` 的 `EURecipeCapability` 上；运行中改 EU 需要改 `lastRecipe.tickInputs` 或 `RecipeModifier`，比速度复杂，建议二期再做。

### 2.4 机器注册与 trait

#### 2.4.1 注册入口

- `GTRegistrate.create(modId)` / `create(modId, registerEvents)`
- `GTRegistrate#registerEventListeners(IEventBus bus)`
- 机器 builder：`MachineBuilder`、`MultiblockMachineBuilder`
- 注册表：`GTRegistries.MACHINES`（`GTRegistry.RL<MachineDefinition>`）

简单机器：

```java
// 文档示例
public static final MachineDefinition[] TEST_ELECTRIC = new SimpleMachineBuilder(
        ADDON_REGISTRATE, "extractor", AddonRecipeTypes.TEST_RECIPE_TYPE)
        .tiers(GTValues.LV, GTValues.MV, GTValues.HV)
        .tankScalingFunction(tier -> tier * 3200)
        .register();
```

多方块：

```java
public final static MultiblockMachineDefinition LARGE_MATERIAL_PRESS = REGISTRATE
        .multiblock("large_material_press", WorkableElectricMultiblockMachine::new)
        .recipeTypes(BENDER_RECIPES, COMPRESSOR_RECIPES, FORGE_HAMMER_RECIPES, FORMING_PRESS_RECIPES)
        .recipeModifiers(GTRecipeModifiers.PARALLEL_HATCH, OC_NON_PERFECT_SUBTICK, BATCH_MODE)
        .appearanceBlock(CASING_STRESS_PROOF)
        .pattern(definition -> MultiblockPatternBuilder.start(FRONT, UP, RIGHT)
                .slice(...)
                .where('S', controller(blocks(definition.get())))
                .where('X', blocks(CASING_STRESS_PROOF.get()).setMinGlobalLimited(40)
                        .and(autoAbilities(definition.getRecipeTypes()))
                        .and(autoAbilities(true, false, true)))
                .build())
        .workableCasingModel(...)
        .register();
```

#### 2.4.2 `SimpleMachineBuilder`

位置：`com.gregtechceu.gtceu.common.data.machines.GTMachineUtils.SimpleMachineBuilder`

`GTMachineUtils` 还提供：

- `registerSimpleMachines(...)`（已废弃，建议用 `SimpleMachineBuilder`）
- `registerSimpleGenerator(...)`
- `registerSimpleSteamMachines(...)`
- `registerTieredMachines(...)`
- `registerFluidHatches(...)`
- `registerTransformerMachines(...)`
- `registerLaserHatch(...)`
- `registerMultiblockTank(...)`
- `registerLargeBoiler(...)` / `registerLargeTurbine(...)`

#### 2.4.3 修改现有机器

`ModifyMachineEvent`（Forge 事件）在机器注册前触发，可以拿到 `MachineBuilder` 修改定义；KJS 对应 `GTCEuStartupEvents.machineModification`。

用途：

- 给现有机器追加 recipeType（例如把车床配方加到某个多方块）；
- 改 tooltip / recipeModifier；
- **不能**用来做“每台机器实例不同”的核心参数。

### 2.5 盖板

#### 2.5.1 生命周期

`CoverBehavior` 关键方法：

```java
public boolean canAttach();
public void onAttached(ItemStack itemStack, @Nullable ServerPlayer player);
public void onLoad();
public void onUnload();
public void onRemoved();
public void onNeighborChanged(Block block, BlockPos fromPos, boolean isMoving);
public InteractionResult onScrewdriverClick(ExtendedUseOnContext context);
public InteractionResult onSoftMalletClick(ExtendedUseOnContext context);
```

**没有 tick 方法**。盖板要 tick，需要通过 `ICoverable`：

```java
public interface ICoverable extends ITickSubscription, ISyncManaged, ICopyable {
    default TickableSubscription subscribeServerTick(@NotNull Runnable runnable) {
        return getHolder().subscribeServerTick(runnable);
    }
    default void unsubscribe(@Nullable TickableSubscription current) { ... }
}
```

即：

```java
@Override
public void onLoad() {
    if (!coverHolder.getLevel().isClientSide()) {
        tickSub = coverHolder.subscribeServerTick(this::onServerTick);
    }
}

@Override
public void onRemoved() {
    if (tickSub != null) coverHolder.unsubscribe(tickSub);
}
```

#### 2.5.2 注册

```java
CoverDefinition def = new CoverDefinition(
        new ResourceLocation("infwhat_gt", "overclock_core"),
        (definition, coverable, side) -> new OverclockCoreCover(definition, coverable, side),
        () -> () -> new SimpleCoverRenderer(new ResourceLocation("infwhat_gt", "block/cover/overclock_core")));
GTRegistries.COVERS.register(def.getId(), def);
```

盖板物品需要单独注册（参考 `GTItems` 的 `COVER_FACADE` / `SOLAR_PANEL`）：

```java
REGISTRATE.item("overclock_core", ComponentItem::create)
        .onRegister(attach(new CoverPlaceBehavior(COVER_DEFINITION)))
        .register();
```

`CoverPlaceBehavior` 负责右键把盖板装到机器侧面。

#### 2.5.3 加速核心盖板可行性

- `CoverBehavior.onAttached` 可以读取物品 NBT 里的倍率参数；
- `onLoad` 订阅 tick；
- tick 里 `MetaMachine.getMachine(level, pos)` 拿机器；
- `machine instanceof IRecipeLogicMachine` 拿 `RecipeLogic`；
- `logic.isWorking()` 时 `setProgressDelta`；
- `logic.getLastRecipe()` 设置 `outputModifier` 或走 mixin。

**限制**：

- 盖板默认只能装在允许的侧面（`canPlaceCoverOnSide`、`allowCoverOnFront`）；
- 多方块控制器不一定允许所有侧面装盖板；
- 盖板被拆/机器被拆时 `onRemoved` 必须取消 tick 订阅；
- 一台机器多个盖板核心需要互斥（可在 `canAttach` 检查同位置是否已有核心盖板）。

### 2.6 多方块（零件总厂）

#### 2.6.1 现成范式

`GCYMMachines.LARGE_MATERIAL_PRESS` 一台机器挂了 4 个 recipeType：

```java
.recipeTypes(BENDER_RECIPES, COMPRESSOR_RECIPES, FORGE_HAMMER_RECIPES, FORMING_PRESS_RECIPES)
```

`GCYMMachines.LARGE_CUTTER` 挂了 2 个：

```java
.recipeTypes(CUTTER_RECIPES, LATHE_RECIPES)
```

`WorkableMultiblockMachine` 内部用 `GTRecipeType[] recipeTypes` + `activeRecipeType` 切换；GUI 可以通过 `setActiveRecipeType(int)` 切换。

**零件总厂 MVP 可以直接照抄 `LARGE_MATERIAL_PRESS` 的结构**：

- 继承 `WorkableElectricMultiblockMachine`；
- `.recipeTypes(LATHE_RECIPES, WIREMILL_RECIPES, BENDER_RECIPES, EXTRUDER_RECIPES, CUTTER_RECIPES, FORMING_PRESS_RECIPES, COMPRESSOR_RECIPES)`
- `.recipeModifiers(GTRecipeModifiers.PARALLEL_HATCH, OC_NON_PERFECT_SUBTICK, BATCH_MODE)`
- 结构用 `MultiblockPatternBuilder`；
- 用 `autoAbilities(definition.getRecipeTypes())` 自动生成输入/输出仓能力。

#### 2.6.2 配方类型常量

`GTRecipeTypes`（`com.gregtechceu.gtceu.common.data.GTRecipeTypes`）：

| 常量 | ID |
|---|---|
| `LATHE_RECIPES` | `lathe` |
| `WIREMILL_RECIPES` | `wiremill` |
| `BENDER_RECIPES` | `bender` |
| `EXTRUDER_RECIPES` | `extruder` |
| `CUTTER_RECIPES` | `cutter` |
| `FORMING_PRESS_RECIPES` | `forming_press` |
| `COMPRESSOR_RECIPES` | `compressor` |
| `FORGE_HAMMER_RECIPES` | `forge_hammer` |
| `POLARIZER_RECIPES` | `polarizer` |
| `ASSEMBLER_RECIPES` | `assembler` |
| `MIXER_RECIPES` | `mixer` |
| `CIRCUIT_ASSEMBLER_RECIPES` | `circuit_assembler` |

#### 2.6.3 多 lane（三期）不建议

`WorkableMultiblockMachine` 只有一个 `RecipeLogic` 和一个 `activeRecipeType`。要做“多条 lane 同时跑不同配方”，需要：

- 多个 `RecipeLogic` 实例，各自独立的 `lastRecipe`/`progress`；
- 每 lane 独立的输入/输出槽或 ghost 槽；
- 输出路由按 lane 校验；
- 与并行仓、盖板、清洁室等 trait 的交互。

这与 GT 的单一 `RecipeLogic` 假设冲突，建议只在有明确需求时做一个独立机器类，不要改通用多方块基类。

### 2.7 维护

路径：`com.gregtechceu.gtceu.common.machine.multiblock.part.MaintenanceHatchPartMachine`

关键成员：

```java
public static final byte ALL_PROBLEMS = 0;
public static final byte NO_PROBLEMS = 0b111111;  // 63

@Getter @SaveField @SyncToClient
protected byte maintenanceProblems = startProblems();

public int getNumMaintenanceProblems();
public boolean hasMaintenanceProblems();
public void setMaintenanceFixed(int index);
public void causeRandomMaintenanceProblems();
public void setMaintenanceProblems(byte problems);
public void fixAllMaintenanceProblems();
public void calculateMaintenance(int duration);
```

语义：

- 位 0-5 分别代表 6 种问题；**置位 = 已修复**；
- `NO_PROBLEMS = 63` 表示全部修复；
- `hasMaintenanceProblems()` 返回 `maintenanceProblems < 63`；
- 维护问题会让 `modifyRecipe` 返回 null，机器停摆；
- `isFullAuto()`（自动维护仓）会跳过 `calculateMaintenance`。

**免维护盖板实现**：

```java
// 每 20 tick
MetaMachine machine = MetaMachine.getMachine(level, pos);
if (machine instanceof MultiblockControllerMachine controller) {
    for (MultiblockPartMachine part : controller.getParts()) {
        if (part instanceof MaintenanceHatchPartMachine hatch) {
            hatch.setMaintenanceProblems(MaintenanceHatchPartMachine.NO_PROBLEMS);
        }
    }
}
```

注意：

- `getParts()` 只在结构已成型时有内容；结构未成型时无需处理；
- 不要每 tick 写 `@SaveField` + `@SyncToClient` 字段，建议每 20/40 tick 一次；
- 只消除维护故障，不改配方/电压/EU。

### 2.8 环境危害（原污染）

GTM 8.0 不再使用 “pollution” 命名，改为 **environmental hazard**：

- `EnvironmentalHazardSavedData extends SavedData`
  - 每个 `ServerLevel` 一份，key `"gtceu_environmental_hazard_tracker"`；
  - `Map<ChunkPos, HazardZone> hazardZones`；
  - `getOrCreate(ServerLevel)`；
  - `getZoneByPos(ChunkPos)` / `getZoneByContainedPos(BlockPos)`；
  - `removeZone(ChunkPos)` / `removeZone(BlockPos)` / `removeZone(BlockPos, MedicalCondition)`；
  - `addZone(...)`；
  - `tick()` 负责扩散/衰减/玩家伤害。
- `HazardZone`：
  - `source`、`strength`、`canSpread`、`trigger`、`condition`；
  - `addStrength(float)` / `removeStrength(float)`。
- 产生源：`MufflerPartMachine` 的 `EnvironmentalHazardEmitterTrait`（CO 中毒）。
- 清理：`EnvironmentalHazardCleanerTrait`（只在机器 `onWorking` 时清理，要求相邻有 hazard container/管道）。

**污染净化器实现**：

```java
if (level instanceof ServerLevel serverLevel) {
    EnvironmentalHazardSavedData data = EnvironmentalHazardSavedData.getOrCreate(serverLevel);
    for (int dx = -r; dx <= r; dx++) {
        for (int dz = -r; dz <= r; dz++) {
            ChunkPos cp = new ChunkPos(chunkX + dx, chunkZ + dz);
            if (data.getZoneByPos(cp) != null) {
                data.removeZone(cp);
            }
        }
    }
}
```

注意：

- 受 `ConfigHolder.INSTANCE.gameplay.environmentalHazards` 开关控制；
- `removeZone` 会向追踪该区块的玩家发 `SPacketRemoveHazardZone`；
- 只清除，不阻止产生（方案默认“只清除不阻止”）。

### 2.9 GTM 1.21.1 与 1.20.1 的差异

| 项目 | 1.20.1 | 1.21.1 | 影响 |
|---|---|---|---|
| 加载器 | Forge 47.4.0 | NeoForge 21.1.248 | capability 注册、事件总线、网络包不同 |
| capability | `CapabilityManager.get(new CapabilityToken<>(){})` | `BlockCapability.createSided(...)` / `ItemCapability` | 附属注册 capability 的代码必须分平台 |
| `IEnergyContainer` | 同名同方法 | 同名同方法 | 能源逻辑可共用 |
| `GTCapability` | Forge `Capability` 字段 | NeoForge `BlockCapability</*T*/, Direction>` | 不能直接共用 |
| `RecipeLogic` | `api.machine.trait.recipe.RecipeLogic` | 同路径 | 字段/方法一致 |
| `GTRecipe` | `duration`/`parallels`/`outputModifier` | 同名 | 一致 |
| `CoverBehavior` | 同路径、同生命周期 | 同路径 | 一致 |
| `CoverDefinition` | 同路径 | 同路径 | 一致 |
| `MachineBuilder` | `api.registry.registrate.MachineBuilder` | `api.registry.registrate.builder.MachineBuilder` | 包名变化 |
| `GTRecipeTypes` | `common.data.GTRecipeTypes` | `common.data.GTRecipeTypes` | 一致 |
| 维护 | `MaintenanceHatchPartMachine` | 同路径，`NO_PROBLEMS` 仍在 | 一致 |
| 环境危害 | `EnvironmentalHazardSavedData` | 同路径，`removeZone` 仍在 | 一致 |
| 多方块 | `WorkableMultiblockMachine` | 同路径 | 一致 |
| Mixin | `gtceu.mixins.json` | `gtceu.mixins.json` + `mixin_configs/` | 附属可自带 mixin 配置 |
| 数据包目录 | `recipes/` | `recipe/`（1.21 原版） | 配方 JSON 路径不同 |
| GUI | MUI2 | MUI2 | 一致 |

**结论**：能源、配方、盖板、维护、环境危害的核心逻辑可以在 1.20.1/1.21.1 之间共用一层薄适配；capability 注册、网络包、`MachineBuilder` 包名、数据包路径需要分平台。

---

## 3. GTCE 1.12.2（GregTech Community Edition）

### 3.1 版本与构建

| 项目 | 值 |
|---|---|
| MC | 1.12.2 |
| Forge | 14.23.5.2847 |
| 版本 | 1.17.1.0（`GregTechVersion` MAJOR=1, MINOR=17, REVISION=1） |
| Java | 8 目标（`enableModernJavaSyntax` 可用 Jabel） |
| 构建 | ForgeGradle 2.3 fork（`build.gradle.kts`） |
| mod id | `gregtech`（`GTValues.MODID`） |
| 许可 | LGPL-3.0 |
| Mixin | 源码内无 mixin 配置；1.12.2 没有原生 Mixin |

### 3.2 能源

- `gregtech.api.capability.IEnergyContainer`
- `gregtech.api.capability.GregtechCapabilities.CAPABILITY_ENERGY_CONTAINER`
- `gregtech.api.capability.impl.EnergyContainerHandler`
  - 构造：`(MetaTileEntity, maxCapacity, maxInputVoltage, maxInputAmperage, maxOutputVoltage, maxOutputAmperage)`
  - `update()` 每 tick 向相邻 `CAPABILITY_ENERGY_CONTAINER` 推电；
  - `acceptEnergyFromNetwork(...)` 接收；
  - `getOutputVoltage()` / `getOutputAmperage()` 输出参数。

**无限 EU 源**：

- 实现 `IEnergyContainer`，`getOutputVoltage`/`getOutputAmperage` 返回配置值；
- 或者直接复用 `EnergyContainerHandler`，把容量设成极大、每 tick 补满；
- 每 tick 主动扫描相邻 `IEnergyContainer` 并 `acceptEnergyFromNetwork`。

**无线塔**：

- GTCE 的电缆网也是被动推送；
- 接入塔可作为 `IEnergyContainer` 端点接收；
- 配电塔主动扫描并推电；
- 没有 owner 体系（需要自己存 UUID）。

### 3.3 配方

- `gregtech.api.recipes.Recipe`：
  - **不可变**：`duration`、`EUt`、`inputs`、`outputs` 都是 final（`outputs` 是 `NonNullList`，但列表本身不是给你改 duration 的）；
  - `getDuration()`、`getEUt()`、`getOutputs()`、`getChancedOutputs()`、`getFluidOutputs()`。
- `gregtech.api.recipes.RecipeMap`：
  - `findRecipe(maxVoltage, itemInputs, fluidInputs, tankCapacity)`；
  - `recipeBuilder()`；
  - 静态配方表在 `RecipeMaps`。
- `gregtech.api.capability.impl.AbstractRecipeLogic`：
  - `public final RecipeMap<?> recipeMap`；
  - `protected int progressTime`、`maxProgressTime`；
  - `public void setMaxProgress(int)` / `public int getMaxProgress()`；
  - `protected void updateRecipeProgress()` 每 tick `++progressTime`，超过 `maxProgressTime` 调 `completeRecipe()`；
  - `completeRecipe()` 把 `itemOutputs`/`fluidOutputs` 输出。

**加速核心**：

- 速度：如果拿到 `AbstractRecipeLogic`，直接 `setMaxProgress(original / speed)`；
- 但 `MetaTileEntity.mteTraits` 是 protected，没有公开 getter；
- `IWorkable` 只有 `getProgress()/getMaxProgress()/isActive()`，没有 setter；
- 可行路径：
  1. **反射** `MetaTileEntity.mteTraits`，找 `AbstractRecipeLogic`，调用 `setMaxProgress`；
  2. **mixin** `AbstractRecipeLogic.updateRecipeProgress` / `completeRecipe`；
  3. 给机器额外调用 `MetaTileEntity.update()`（会推进所有 trait，副作用较大，不推荐）。
- 产出：`itemOutputs`/`fluidOutputs` 是 protected 字段；反射或 mixin `completeRecipe`。

**结论**：GTCE 的加速核心不是零 mixin，且 1.12.2 的 mixin 基础设施需要额外依赖（MixinBooter/ASM）。如果只做 GTCE，建议先做无限 EU + 输电塔 + 零件总厂，加速核心作为可选高风险功能。

### 3.4 机器与多方块

- 机器基类：`gregtech.api.metatileentity.MetaTileEntity`
  - `update()` 每 tick；
  - `getCapability(...)`；
  - `placeCoverOnSide(...)` / `getCoverAtSide(...)`；
  - 交互：`onRightclick`、`onScrewdriverClick` 等。
- 单体可工作机器：`WorkableTieredMetaTileEntity` + `RecipeLogicEnergy`。
- 多方块：
  - `MultiblockControllerBase`（结构检查/部件）；
  - `MultiblockWithDisplayBase`（显示）；
  - `RecipeMapMultiblockController`（带 `MultiblockRecipeLogic recipeMapWorkable`）；
  - 结构：`FactoryBlockPattern` / `BlockPattern`。
- 注册：
  - `GregTechAPI.registerMetaTileEntity(int id, MetaTileEntity mte)`；
  - `MetaTileEntities` 里统一定义 ID 和实例；
  - 附属需要自己分配不冲突的 ID 段。

**零件总厂**：

- 参考 `RecipeMapMultiblockController`，构造时传入 `RecipeMap`；
- 多配方类型需要自己维护 `RecipeMap[]` + 当前选择；
- GTCE 没有 GTM 那样的 `GTRecipeType[]` 自动能力，需要手动处理输入/输出仓。

### 3.5 盖板

- `gregtech.api.cover.CoverBehavior`
  - `canAttach`、`onAttached`、`onRemoved`、`onLeftClick`、`onRightClick`、`onScrewdriverClick`；
  - **没有 tick 钩子**，也没有 `subscribeServerTick`。
- 如果盖板需要周期逻辑，只能：
  - 让盖板所在机器（`MetaTileEntity.update()`）主动调用盖板；
  - 或改用方块/世界 tick 事件；
  - 或 mixin。
- 因此“免维护盖板/污染净化器”在 GTCE 上本来也没有对应系统，不需要考虑。

### 3.6 缺失的系统

- **没有维护系统**：全源码无 `maintenance` 命中。
- **没有污染系统**：全源码无 `pollution` 命中。
- **没有并行系统**：`MultiblockRecipeLogic` 无 parallel 相关字段/方法。
- **没有 owner/队伍体系**：需要自己实现。

因此方案中的 7、8、10 在 GTCE 上应标记为 N/A 或“自行实现但不推荐”。

### 3.7 附属接入点总结

| 功能 | GTCE 落点 | 难度 |
|---|---|---|
| 无限 EU 源 | 实现 `IEnergyContainer` + tick 推电；或复用 `EnergyContainerHandler` | 低 |
| 接入塔 | 实现 `IEnergyContainer` 端点 + SavedData | 中 |
| 配电塔 | tick 扫描 + `acceptEnergyFromNetwork` | 中 |
| 加速核心 | 反射 `mteTraits` + `setMaxProgress`；或 mixin | 高 |
| 零件总厂 | 继承 `RecipeMapMultiblockController` | 中高 |
| 免维护/污染 | N/A（系统不存在） | — |
| 并行核心 | N/A（无并行系统） | — |

---

## 4. GT5U / GTNH 1.7.10

### 4.1 版本与构建

| 项目 | 值 |
|---|---|
| MC | 1.7.10 |
| Forge | 10.13.4.1614 |
| Java | 8 目标（`enableModernJavaSyntax = jvmDowngrader`） |
| 构建 | RetroFuturaGradle |
| mod id | `gregtech` |
| 许可 | LGPL-3.0 |
| Mixin | 有：`mixins.gregtech.json`、`mixins.gregtech.early.json`、`mixins.gregtech.late.json` |

### 4.2 能源

- `gregtech.api.interfaces.tileentity.IEnergyConnected`
  - `long injectEnergyUnits(ForgeDirection side, long voltage, long amperage)`
  - `boolean inputEnergyFrom(ForgeDirection side)`
  - `boolean outputsEnergyTo(ForgeDirection side)`
  - `IEnergyConnected.Util.emitEnergyToNetwork(long voltage, long amperage, IEnergyConnected emitter)`
- `BaseMetaTileEntity`：
  - `getOutputVoltage()` / `getOutputAmperage()` 从 `MetaTileEntity.maxEUOutput()/maxAmperesOut()` 读取；
  - `injectEnergyUnits` 校验方向/电压/容量/安培；
  - 输出时调用 `Util.emitEnergyToNetwork`，兼容 IC2 `IEnergySink` 与 RF `IEnergyReceiver`。

**无限 EU 源**：

- 继承 `MTEBasicTieredMachine` 或 `MetaTileEntity`，实现 `IEnergyConnected`；
- 或直接做一个 `BaseMetaTileEntity` 风格的方块，每 tick `emitEnergyToNetwork`；
- 也可以用 `MTEHatch` 的能量仓变体。

**无线塔**：

- 接入塔实现 `IEnergyConnected` 接收；
- 配电塔每 tick 扫描范围内 `IEnergyConnected`/`IEnergySink` 并 `injectEnergyUnits`；
- GT5U 的 E-net 是老式 `EnergyNet`（`BaseMetaTileEntity` 内部），跨空间延伸需要自己推电。

### 4.3 配方

- `gregtech.api.util.GTRecipe`
  - `mInputs` / `mOutputs` / `mFluidInputs` / `mFluidOutputs`
  - `mChances`
  - `mDuration` / `mEUt`
- `gregtech.api.recipe.RecipeMaps`
  - `latheRecipes`、`wiremillRecipes`、`benderRecipes`、`extruderRecipes`、`cutterRecipes`、`formingPressRecipes`、`compressorRecipes`、`hammerRecipes` 等；
  - 类型为 `RecipeMap<...>`（`RecipeMapBuilder` 构建）。
- 单方块：`MTEBasicMachine`
  - `public int mProgresstime = 0, mMaxProgresstime = 0, mEUt = 0`
  - `public ItemStack[] mOutputItems`
  - `public FluidStack[] mOutputFluids`
  - `checkRecipe(ItemStack)` / `onRunningTick` 等。
- 多方块：`MTEMultiBlockBase`
  - `public int mPollution = 0, mProgresstime = 0, mMaxProgresstime = 0, mEUt = 0`
  - `public ItemStack[] mOutputItems` / `FluidStack[] mOutputFluids`
  - `public boolean checkRecipe(ItemStack)`
  - `public boolean checkMachine(IGregTechTileEntity, ItemStack)`
  - `public boolean addItemOutputs(ItemStack[])`
  - `protected int maxParallel = 1`、`getMaxParallelRecipes()`、`getTrueParallel()`

**加速核心**：

- 速度：直接改 `mMaxProgresstime`（在配方开始时）或每 tick 推进 `mProgresstime`；
- 产出：配方完成前乘 `mOutputItems` / `mOutputFluids`；
- 字段都是 public，**不需要 mixin**；
- 注意 `mOutputItems` 可能为 null，且输出槽数量有限，倍率过高会溢出。

### 4.4 盖板

- `gregtech.common.covers.Cover`
  - `public void doCoverThings(byte aRedstone, long aTickTimer)` —— tick 钩子；
  - `getTickRate()` / `getMinimumTickRate()` / `tickRateAddition`，可配置 tick 间隔；
  - `onCoverAttach` / `onCoverRemove` 等生命周期。
- 盖板注册：`CoverRegistry` / `CoverRegistration` / `CoverFactory`（`gregtech.api.covers`）。
- 加速核心可以做成盖板：`doCoverThings` 里找 `BaseMetaTileEntity` 的 `MetaTileEntity`，改 `mMaxProgresstime`/`mProgresstime`。

### 4.5 维护

- `gregtech.api.metatileentity.implementations.MTEHatchMaintenance`
  - `public boolean mWrench, mScrewdriver, mSoftMallet, mHardHammer, mSolderingTool, mCrowbar, mAuto;`
  - `onMaintenancePerformed(MTEMultiBlockBase)`
  - `autoMaintainance()`
  - `isRecipeInputEqual(boolean)`
- 免维护：
  - 扫描多方块 `getBaseMetaTileEntity()` 的维护仓，把所有布尔量置 true；
  - 或直接安装自动维护仓（`mAuto=true`）。
- 与 GTM 不同，GT5U 的维护是“布尔量 + 自动维护仓”，没有位掩码。

### 4.6 污染

- `gregtech.common.pollution.Pollution`
  - `addPollution(World, int chunkX, int chunkZ, int delta)` —— **负数允许**，钳制到 0；
  - `getPollution(World, int chunkX, int chunkZ)`；
  - `hasPollution(Chunk)`；
  - 数据按区块存在 `Pollution` 的 `STORAGE`。
- `PollutionHelper.furnaceAddPollutionOnUpdate(...)` 是熔炉排污示例。
- 净化器：
  - 每 N tick 对半径内区块 `addPollution(world, x, z, -clearAmount)`；
  - 受 `GTMod.proxy.mPollution` 开关控制；
  - 不需要 mixin。

### 4.7 注册

- `gregtech.loaders.preload.LoaderMetaTileEntities` 里集中构造机器；
- `MetaTileEntityIDs` 统一分配 ID；
- 附属通常：
  - 继承 `MTEBasicMachine` / `MTEMultiBlockBase`；
  - 在 `preInit`/`load` 阶段构造实例并 `getStackForm(1)`；
  - 注册合成/NEI。

> GT5U 的 ID 空间是全局的，附属必须避免与 GTNH 已有 ID 冲突；GTNH 对 addon 有额外规范，需要按其文档申请 ID 段。

### 4.8 GTNH 特别风险

- GTNH 是高度策展的整合包，无限 EU/加速核心会直接破坏进度；
- GTNH 对 addon 有代码规范、配方规范、ID 规范；
- 默认应提供“关闭状态”或“管理员工具”，不默认进入整合包；
- GT5U 上游与 GTNH fork 的 API 可能继续分叉；
- 许可 LGPL-3.0，分发附属需保留版权/许可声明。

---

## 5. 11 项功能的逐项落点

### 5.1 无限 EU 源 `infinite_eu_source`

| 家族 | 落点 | mixin | 备注 |
|---|---|---|---|
| GTM 1.20.1 | `TieredMachine` 或 `MetaMachine` 实现 `IEnergyContainer`；`onLoad` 订阅 tick；每 tick 向相邻 `IEnergyContainer.acceptEnergyFromNetwork` 推电（参考 `CreativeEnergyContainerMachine`） | 否 | 默认只开 LV/MV；高 tier 配置开启 |
| GTM 1.21.1 | 同上；capability 用 NeoForge `BlockCapability` 注册 | 否 | `GTCapability.CAPABILITY_ENERGY_CONTAINER` 已是 `BlockCapability` |
| GTCE 1.12.2 | 实现 `IEnergyContainer`；或复用 `EnergyContainerHandler`；tick 推电 | 否 | 需要自己注册 `MetaTileEntity` |
| GT5U/GTNH | 实现 `IEnergyConnected`；或继承能量仓；`emitEnergyToNetwork` | 否 | GTNH 默认关闭 |

**配置**：tier、amperage、每面开关、维度黑名单、高 tier 开关。

**风险**：

- 电压超过目标机器承受值 → 爆炸；
- 无限源直接接电线，电缆可能因电压过高烧毁；
- 需要限制每 tick 推电总量，避免一次把整条电网灌满。

### 5.2 EU 接入塔 `eu_beacon`

| 家族 | 落点 | mixin |
|---|---|---|
| GTM | 实现 `IEnergyContainer`（`inputsEnergy=true`），`acceptEnergyFromNetwork` 把电写入无线电网缓冲；tick 里按 owner 分给 anchor | 否 |
| GTCE | 同上，自建 owner 表 | 否 |
| GT5U | 实现 `IEnergyConnected` 接收；或从相邻能源仓 `injectEnergyUnits` | 否 |

**关键**：

- 接入塔是 GT 能源网的端点，电缆/发电机把电推给它；
- 它不主动“抽”电缆，除非自己扫描相邻 `IEnergyContainer` 并调用 `acceptEnergyFromNetwork`（但这是“输入端”，不应该由塔主动抽）；
- 无线电网只做路由 + 短缓冲，不复制。

### 5.3 EU 配电塔 `eu_anchor`

| 家族 | 落点 | mixin |
|---|---|---|
| GTM | 每 N tick 扫描半径内 `IEnergyContainer`，`acceptEnergyFromNetwork(side, voltage, amps)` | 否 |
| GTCE | 同上 | 否 |
| GT5U | 扫描 `IEnergyConnected`/`IEnergySink`，`injectEnergyUnits` | 否 |

**关键**：

- 输出电压/电流可 GUI 实时调整；
- 超过目标机器输入电压 → 警告/拒绝；
- 只配电，不产电；
- 扫描频率默认 10-20 tick，避免大半径卡服；
- 只作用于已加载区块。

### 5.4 加速核心 `overclock_core`

| 家族 | 速度 | 产出 | mixin |
|---|---|---|---|
| GTM | 盖板 + `RecipeLogic.setProgressDelta` | 需要 mixin `onRecipeFinish`/`handleRecipeIO`，或物品专用 `outputModifier` | GTM：产出需要 |
| GTCE | 反射 `mteTraits` + `AbstractRecipeLogic.setMaxProgress`；或 mixin | 反射/mixin `completeRecipe` | 需要 |
| GT5U | 盖板 `doCoverThings` + 改 `mMaxProgresstime`/`mProgresstime` | 乘 `mOutputItems`/`mOutputFluids` | 否 |

**GTM 详细落点**：

- 核心做成盖板（`CoverBehavior`）；
- 参数存 `ItemStack` NBT 或盖板 `@SaveField`；
- `onLoad` 订阅 `coverHolder.subscribeServerTick`；
- tick：
  ```java
  MetaMachine machine = MetaMachine.getMachine(coverHolder.getLevel(), coverHolder.getBlockPos());
  if (!(machine instanceof IRecipeLogicMachine rlm)) return;
  RecipeLogic logic = rlm.getRecipeLogic();
  if (!logic.isWorking()) return;
  logic.setProgressDelta(speed - 1);
  GTRecipe recipe = logic.getLastRecipe();
  if (recipe != null) {
      // 产出：优先 outputModifier（仅物品）；流体/完整支持走 mixin
  }
  ```
- 黑名单：按 `machine.getDefinition().getId()` 或机器类过滤（聚变、装配线、研究站、采矿场等）；
- 与并行核心互斥：盖板 `canAttach` 检查同机器是否已有核心；
- 机器被拆：盖板 `onRemoved` 取消 tick；
- 服务器硬上限：配置 `maxSpeedMultiplier` / `maxOutputMultiplier`。

**产出 mixin 注入点**：

```java
// 目标类：com.gregtechceu.gtceu.api.machine.trait.recipe.RecipeLogic
// 目标方法：onRecipeFinish()
// 注入点：调用 handleRecipeIO(lastRecipe, IO.OUT) 之前
```

在注入里按 `outputMultiplier` 复制 `lastRecipe.outputs` / `tickOutputs` 的 `Content`，或用 `ContentModifier.multiplier`。必须处理：

- 物品、流体、概率产物；
- 不要重复放大同一配方（用 `GTRecipe.data` 标记）；
- 输出槽/管道容量不足时按 GT 原逻辑阻塞或丢弃，不额外复制。

### 5.5 核心配置器 `core_configurator`

- 物品右键核心：复制参数（速度/产出/EU 倍率/黑名单标记）。
- GTM/GTCE/GT5U 都只是 NBT 操作，不需要 GT API。
- 参考本体 `MachineConfigCopyBehaviour`（GTM）或自己实现。

### 5.6 核心拆卸器 `core_remover`

- 物品右键机器：找到核心盖板并拆除，掉落带参数的核心物品。
- GTM：盖板可以用撬棍拆；拆卸器可以复用 `removeCover`。
- GTCE/GT5U：按各自盖板 API 拆。
- 需要清理“幽灵加速”：拆卸后取消 tick 订阅/恢复原始 duration。

### 5.7 免维护盖板 `maintenance_free_cover`

| 家族 | 落点 | mixin |
|---|---|---|
| GTM | 盖板 tick 扫描 `MultiblockControllerMachine.getParts()`，`MaintenanceHatchPartMachine.setMaintenanceProblems(NO_PROBLEMS)` | 否 |
| GTCE | N/A（无维护系统） | — |
| GT5U | 盖板 tick 扫描维护仓，`mWrench=...=true`；或 `mAuto=true` | 否 |

**注意**：

- 只在结构成型时处理；
- 每 20/40 tick 一次；
- 只消除维护故障，不改配方；
- 默认关闭（方案要求）。

### 5.8 污染净化器 `pollution_scrubber`

| 家族 | 落点 | mixin |
|---|---|---|
| GTM | `EnvironmentalHazardSavedData.getOrCreate(serverLevel).removeZone(chunkPos)` | 否 |
| GTCE | N/A（无污染系统） | — |
| GT5U | `Pollution.addPollution(world, chunkX, chunkZ, -amount)` | 否 |

**注意**：

- GTM 8.0 是环境危害，不是“污染”；清除的是 `HazardZone`；
- 半径/频率可配置；
- 只清除，不阻止产生；
- 默认关闭。

### 5.9 零件总厂 `small_parts_factory`

| 家族 | 落点 | mixin |
|---|---|---|
| GTM | 继承 `WorkableElectricMultiblockMachine`，`.recipeTypes(LATHE, WIREMILL, BENDER, EXTRUDER, CUTTER, FORMING_PRESS, COMPRESSOR)`；照抄 `LARGE_MATERIAL_PRESS` | 否 |
| GTCE | 继承 `RecipeMapMultiblockController`，手动维护多个 `RecipeMap` | 否 |
| GT5U | 继承 `MTEMultiBlockBase`，`checkRecipe` 里按模式选 `RecipeMap` | 否 |

**GTM MVP**：

- 一台机器，一次跑一种配方；
- GUI 选择当前 recipeType；
- 结构用 `MultiblockPatternBuilder`；
- 输入/输出仓用 `autoAbilities(definition.getRecipeTypes())`；
- 默认不含聚变/装配线。

**二期并行**：

- `GTRecipeModifiers.PARALLEL_HATCH` 或自定义 `RecipeModifier`；
- 受输出仓容量限制。

**三期多 lane**：

- 不建议改通用基类；如要做，独立机器类 + 多 `RecipeLogic`。

### 5.10 并行核心 `parallel_core`

| 家族 | 落点 | mixin |
|---|---|---|
| GTM | 运行中改 `parallels` 不会复制确定性产出（只影响 EUt 分摊和概率 roll 次数）；需要 mixin `RecipeHelper.handleRecipeIO` 或在配方启动前用 `RecipeModifier` 复制 | 是 |
| GTCE | 无并行系统，N/A | — |
| GT5U | 改 `maxParallel` / `getMaxParallelRecipes()` | 否 |

**建议**：

- 默认关闭；
- GTM 版本如果要“任意机器安装”，需要 mixin；
- 或者改成“只对零件总厂生效”的定义级 `RecipeModifier`，避免全局 mixin；
- 与加速核心互斥。

### 5.11 输电塔扫描器 `tower_scanner`

- 物品右键：显示目标塔的 owner、范围、连接数、缓冲、电压/电流；
- GTM 可以用 `Component`/tooltip；也可以做 Jade 插件；
- 不需要 GT 内部 API，只需要访问我们自己的塔 BlockEntity/SavedData。

---

## 6. Mixin 必要性矩阵与风险

| 功能 | GTM 1.20.1 | GTM 1.21.1 | GTCE 1.12.2 | GT5U/GTNH |
|---|---|---|---|---|
| 无限 EU 源 | 不需要 | 不需要 | 不需要 | 不需要 |
| 接入塔 | 不需要 | 不需要 | 不需要 | 不需要 |
| 配电塔 | 不需要 | 不需要 | 不需要 | 不需要 |
| 加速核心·速度 | 不需要（盖板 + `setProgressDelta`） | 不需要 | 需要反射或 mixin | 不需要（public 字段） |
| 加速核心·产出 | **需要**（`onRecipeFinish`/`handleRecipeIO`） | **需要** | 需要反射或 mixin | 不需要（public 字段） |
| 零件总厂 | 不需要 | 不需要 | 不需要 | 不需要 |
| 免维护盖板 | 不需要 | 不需要 | N/A | 不需要 |
| 污染净化 | 不需要 | 不需要 | N/A | 不需要 |
| 并行核心 | **需要**（除非只做定义级） | **需要** | N/A | 不需要 |

### 6.1 GTM mixin 风险

- GTM 8.0 是活跃重构分支，`RecipeLogic` 的方法名/签名可能变；
- 注入点优先选 `onRecipeFinish`（稳定）而不是 `setupRecipe`（内部逻辑多）；
- 失败时必须软降级：核心仍可安装/拆卸，只是产出倍率不生效；
- mixin 配置要独立（`infwhat_gt.mixins.json`），`required=false` 或在 `onLoad` 里探测类/方法存在性；
- 不要在 mixin 里调用可能递归的 `handleRecipeIO`，只改数据。

### 6.2 GTCE mixin 风险

- 1.12.2 没有原生 Mixin；需要 MixinBooter 或 coremod；
- 反射 `mteTraits` 的字段名在 GTCE 版本间可能变；
- 建议先做“无限 EU + 输电塔 + 零件总厂”，加速核心作为可选模块；
- 如果只做反射，不 mixin，失败时核心不生效但物品正常。

### 6.3 GT5U mixin 风险

- 基本不需要 mixin；
- GTNH 对 addon 的 mixin 有额外规范；
- 直接改 public 字段要注意多人同步/存档；
- `mMaxProgresstime` 改小后，配方完成时 `mProgresstime` 可能越界，需要同时修正。

---

## 7. 工程结构与构建

### 7.1 修正后的目录结构

方案 §9 的结构需要按实际版本修正：

```text
addons/GregTech/
├─ Forge/
│  ├─ 1.20.1/                     # GTM 8.0 / Forge 47.4.0 / Java 17
│  ├─ 1.19.2/                     # GTM 旧架构
│  ├─ 1.12.2/                     # GTCE 1.17.1.0 / Forge 14.23.5.2847 / Java 8
│  └─ 1.7.10/                     # GT5U / GTNH
└─ NeoForge/
   └─ 1.21.1/                     # GTM 8.0 / NeoForge 21.1.248 / Java 21
```

- 删除 `gtceu/1.18.2-neoforge`：该分支不存在。
- `gtm/1.20.1-forge` 不是 NeoForge。
- GTCE 与 GT5U 不能共用 1.12.2/1.7.10 代码；只能共用设计、语言文本、贴图源。

### 7.2 构建工具

| 模块 | 构建 |
|---|---|
| GTM 1.20.1 | ModDevGradle `net.neoforged.moddev.legacyforge` 2.0.86 |
| GTM 1.21.1 | ModDevGradle `net.neoforged.moddev` 2.0.141 |
| GTCE 1.12.2 | ForgeGradle 2.3 fork（`com.github.GregTechCE:ForgeGradle:FG_2.3-SNAPSHOT`） |
| GT5U/GTNH | RetroFuturaGradle 1.4.0 |

### 7.3 依赖声明

GTM 1.20.1 `mods.toml`：

```toml
[[dependencies.infwhat_gt]]
modId = "forge"
mandatory = true
versionRange = "[47.4.0,)"
ordering = "NONE"
side = "BOTH"

[[dependencies.infwhat_gt]]
modId = "gtceu"
mandatory = true
versionRange = "[8.0.0,)"
ordering = "AFTER"
side = "BOTH"

[[dependencies.infwhat_gt]]
modId = "infwhat"
mandatory = true
versionRange = "[2.2.0,)"
ordering = "AFTER"
side = "BOTH"
```

GTM 1.21.1 `neoforge.mods.toml`：

```toml
[[dependencies.infwhat_gt]]
modId = "neoforge"
type = "required"
versionRange = "[21.1.248,)"
ordering = "NONE"
side = "BOTH"

[[dependencies.infwhat_gt]]
modId = "gtceu"
type = "required"
versionRange = "[8.0.0,)"
ordering = "AFTER"
side = "BOTH"
```

GTCE/GT5U 用 `mcmod.info` / `@Mod(dependencies = "required-after:gregtech;required-after:infwhat")`。

### 7.4 产物命名

```text
infwhat-gtm-1.20.1-forge-1.0.0.jar
infwhat-gtm-1.21.1-neoforge-1.0.0.jar
infwhat-gtce-1.12.2-forge-1.0.0.jar
infwhat-gtnh-1.7.10-forge-1.0.0.jar
infwhat-gt5u-1.7.10-forge-1.0.0.jar
```

附属版本从 `1.0.0` 起，本体保持 `2.2.0` 不变；`mods.toml` 依赖 `infwhat [2.2.0,)`。

---

## 8. 风险清单

### 8.1 API 稳定性

- GTM 8.0 是刚刚完成的大重构，`RecipeLogic`/`MachineDefinition`/trait 仍在演进；
- 1.20.1 与 1.21.1 虽然同版号，但 capability/注册/数据包有差异；
- GTCE 1.12.2 的 `mteTraits`、`AbstractRecipeLogic` 字段是内部实现，版本间可能变；
- GT5U/GTNH 的 public 字段也可能在重构中改。

### 8.2 平衡

- 无限 EU 源直接跳过发电链；
- 加速核心速度/产出倍率会放大一切资源；
- 并行核心与加速核心叠加会指数级放大；
- 聚变/装配线/研究站等特殊机器必须默认黑名单；
- 输出倍率过高会撑爆槽位/管道，造成溢出丢失或实体风暴。

### 8.3 性能

- 配电塔大范围扫描（256 格）每 tick 会遍历大量方块实体；建议 20 tick 一次 + 缓存；
- 无线电网每 tick 先收后发，端点数量大时需要限流；
- 加速核心高倍率会让配方完成频率暴增，增加 tick 负载；
- 多 lane 零件总厂会成倍增加 `RecipeLogic` 负载。

### 8.4 兼容

- GTNH 高度策展，无限 EU/加速核心可能被管理员禁用；
- 与 GT 的并行仓、超频仓、清洁室、维护仓、激光仓叠加时行为复杂；
- 与 AE2/ME 输出仓：`outputModifier` 不一定被调用，产出倍率可能不生效；
- 与 Jade/TOP：需要提供塔/核心的 tooltip provider。

### 8.5 许可

- GTM、GTCE、GT5U 均为 LGPL-3.0；
- 附属如果通过 mixin 修改 GT 类，可能被视为衍生作品；分发时保留 LGPL 声明与源码获取方式；
- GTNH 对 addon 有额外规范，需按其文档执行；
- GT6 不纳入，避免额外许可风险。

### 8.6 存档/迁移

- 核心参数存在物品 NBT、盖板 `@SaveField` 或世界 `SavedData`，要保证：
  - 机器被拆 → 核心掉落并保留参数；
  - 区块卸载/重载 → 核心状态恢复；
  - 服务器重启 → 无线电网端点恢复；
  - GT 版本升级 → 数据键名兼容/迁移。

---

## 9. 推荐实施顺序

### 阶段 0：工程脚手架（GTM 1.20.1）

1. 建立 `addons/GregTech/Forge/1.20.1`；
2. `build.gradle` 使用 MDG legacyforge + `maven.gtceu.com`；
3. `mods.toml` 声明 `gtceu [8.0.0,)`、`infwhat [2.2.0,)`；
4. 确认能加载 GTCEu 8.0.0 并进入游戏。

### 阶段 1：能量主线（无 mixin）

1. 无限 EU 源：`TieredMachine` + `IEnergyContainer` + tick 推电；
2. 接入塔：`IEnergyContainer` 端点 + SavedData；
3. 配电塔：范围扫描 + `acceptEnergyFromNetwork`；
4. 输电塔扫描器；
5. 测试：单机、专用服务器、跨区块、存档重载。

### 阶段 2：加速核心（先速度，后产出）

1. 核心盖板 + 参数 NBT；
2. `setProgressDelta` 速度倍率；
3. 配置上限/黑名单/互斥；
4. 产出倍率：先做物品 `outputModifier`，再评估 mixin；
5. 核心配置器/拆卸器。

### 阶段 3：维护与净化

1. 免维护盖板（GTM）；
2. 环境危害净化器（GTM）；
3. 默认关闭，配置开启。

### 阶段 4：零件总厂

1. 照抄 `LARGE_MATERIAL_PRESS` 的多 recipeType 结构；
2. 结构/贴图/GUI；
3. 二期并行（可选）；
4. 三期多 lane 暂不做。

### 阶段 5：GTM 1.21.1 移植

1. capability 注册改为 NeoForge；
2. 网络包/数据包路径；
3. `MachineBuilder` 包名；
4. 重新跑阶段 1-4 的测试。

### 阶段 6：GTCE / GT5U（可选）

1. GTCE：无限 EU + 输电塔 + 零件总厂；加速核心反射/mixin 评估；
2. GT5U：无限 EU + 加速核心盖板 + 维护/污染；GTNH 默认关闭；
3. 不承诺与 GTM 同步更新。

---

## 10. 测试清单

### 10.1 无限 EU 源

- [ ] LV 32 EU/t 接 LV 机器，机器正常跑；
- [ ] 接到 MV 机器，不爆炸；
- [ ] 电压调高后接低压机器，按预期爆炸/警告；
- [ ] 每面开关生效；
- [ ] 区块卸载/重载后配置保留；
- [ ] 专用服务器多人同时使用。

### 10.2 接入塔/配电塔

- [ ] 接入塔从电缆收电，缓冲增长；
- [ ] 配电塔向范围内机器推电；
- [ ] 无电时停止输出；
- [ ] owner 隔离：不同玩家/队伍不互通；
- [ ] 跨维度关闭时不能跨维度；
- [ ] 半径 -1（整维度）只作用于已加载区块；
- [ ] 塔被拆后电网端点清理；
- [ ] 扫描器显示正确。

### 10.3 加速核心

- [ ] 安装后机器 GUI/状态显示倍率；
- [ ] 速度倍率生效，EU/t 不变（默认）；
- [ ] 产出倍率对物品生效；
- [ ] 产出倍率对流体生效（若实现 mixin）；
- [ ] 概率产物多次结算符合预期；
- [ ] 高倍率不导致负数/复制；
- [ ] 黑名单机器拒绝安装；
- [ ] 与并行核心互斥；
- [ ] 机器被拆，核心掉落并保留参数；
- [ ] 拆卸后机器恢复正常速度；
- [ ] 服务器上限生效。

### 10.4 免维护/净化

- [ ] 维护仓问题被清除；
- [ ] 结构未成型时不报错；
- [ ] 净化器清除半径内危害；
- [ ] 配置关闭时不生效；
- [ ] 与 GT 自身维护/危害逻辑不冲突。

### 10.5 零件总厂

- [ ] 结构成型；
- [ ] 7 种 recipeType 都能选择并运行；
- [ ] 输入/输出仓自动识别；
- [ ] 输出满时停跑，不丢产物；
- [ ] 与并行仓/超频仓兼容；
- [ ] 区块卸载/重载后结构恢复。

### 10.6 通用

- [ ] 存档/读档；
- [ ] 专用服务器；
- [ ] 多人 owner/队伍；
- [ ] JEI/EMI 显示；
- [ ] Jade/TOP 显示；
- [ ] 与 GTNH/其它 GT addon 共存（若做 GT5U）。

---

## 11. 未决问题

1. **GTM 8.0.0 是否已发布到 Maven**：分支版本号为 8.0.0，需要确认 `maven.gtceu.com` 上的实际 release；若没有，需要改用 1.20.1 的 release 版本并重新核对 API。
2. **产出倍率的完整实现**：物品可用 `outputModifier`，流体/概率产物需要 mixin；是否值得为流体引入 mixin，需要在 MVP 后评估。
3. **并行核心的语义**：是“运行中并行”还是“配方启动时复制”？后者更接近 GT 的并行仓语义，但需要 `RecipeModifier` 或 mixin。
4. **无线电网的持久化粒度**：每维度一份 SavedData，还是主世界全局一份？跨维度开启时如何迁移？
5. **EU 倍率**：加速核心的 EU 倍率是否真的需要？GTM 改 EU 需要动 `tickInputs`，复杂度高于速度/产出。
6. **GTNH 许可/规范**：如果要做 GTNH 版本，需要先读 GTNH addon 规范并确认 ID 段/功能准入。
7. **GT6 是否完全放弃**：目前没有公开仓库/分支可供研究，建议维持“不做”。
8. **1.18.2**：没有源码分支，方案中的 1.18.2 应删除或改为“不承诺”。

---

## 12. 源码索引

以下路径均相对于 `local/references/gregtech/gt-src/`。

### 12.1 GTM 1.20.1

```text
gtm-1.20.1/
├─ gradle/libs.versions.toml                       # MC 1.20.1 / Forge 47.4.0 / MDG 2.0.86
├─ gradle.properties                               # mod_version 8.0.0 / modid gtceu / LGPL-3.0
├─ src/main/java/com/gregtechceu/gtceu/
│  ├─ api/capability/IEnergyContainer.java
│  ├─ api/capability/GTCapability.java
│  ├─ api/capability/GTCapabilityHelper.java
│  ├─ api/capability/ICoverable.java
│  ├─ api/cover/CoverBehavior.java
│  ├─ api/cover/CoverDefinition.java
│  ├─ api/machine/MetaMachine.java
│  ├─ api/machine/MachineDefinition.java
│  ├─ api/machine/MultiblockMachineDefinition.java
│  ├─ api/machine/MachineCoverContainer.java
│  ├─ api/machine/multiblock/WorkableMultiblockMachine.java
│  ├─ api/machine/multiblock/WorkableElectricMultiblockMachine.java
│  ├─ api/machine/trait/MachineTrait.java
│  ├─ api/machine/trait/MachineTraitHolder.java
│  ├─ api/machine/trait/recipe/RecipeLogic.java
│  ├─ api/machine/trait/notifiable/NotifiableEnergyContainer.java
│  ├─ api/machine/trait/notifiable/NotifiableItemStackHandler.java
│  ├─ api/machine/trait/notifiable/NotifiableFluidTank.java
│  ├─ api/machine/feature/IRecipeLogicMachine.java
│  ├─ api/recipe/GTRecipe.java
│  ├─ api/recipe/RecipeHelper.java
│  ├─ api/registry/GTRegistries.java
│  ├─ api/registry/registrate/GTRegistrate.java
│  ├─ api/registry/registrate/MachineBuilder.java
│  ├─ api/registry/registrate/MultiblockMachineBuilder.java
│  ├─ common/pipelike/cable/EnergyNet.java
│  ├─ common/pipelike/cable/EnergyNetHandler.java
│  ├─ common/machine/storage/CreativeEnergyContainerMachine.java
│  ├─ common/machine/multiblock/part/MaintenanceHatchPartMachine.java
│  ├─ common/machine/multiblock/part/MufflerPartMachine.java
│  ├─ common/machine/trait/hazard/EnvironmentalHazardCleanerTrait.java
│  ├─ common/machine/owner/MachineOwner.java
│  ├─ common/capability/EnvironmentalHazardSavedData.java
│  ├─ common/data/GTCovers.java
│  ├─ common/data/GTItems.java
│  ├─ common/data/GTRecipeTypes.java
│  ├─ common/data/GTMachines.java
│  ├─ common/data/GTRecipeModifiers.java
│  ├─ common/data/machines/GTMachineUtils.java
│  ├─ common/data/machines/GCYMMachines.java
│  └─ api/GTValues.java
├─ docs/content/Modpacks/Changes/v8.0.0.md
├─ docs/content/Development/Recipe-Logic/Recipe-Execution.md
├─ docs/content/Modpacks/Examples/Custom-Machines.md
├─ docs/content/Modpacks/Multiblocks/Patterns.md
└─ docs/content/Modpacks/Other-Topics/Machine-Modification.md
```

### 12.2 GTM 1.21.1

```text
gtm-1.21/
├─ gradle/libs.versions.toml                       # MC 1.21.1 / NeoForge 21.1.248 / MDG 2.0.141
├─ gradle.properties                               # 8.0.0
└─ src/main/java/com/gregtechceu/gtceu/
   ├─ api/capability/GTCapability.java             # BlockCapability / ItemCapability
   ├─ api/machine/trait/recipe/RecipeLogic.java
   ├─ api/cover/CoverBehavior.java
   ├─ api/machine/MetaMachine.java
   ├─ api/machine/multiblock/WorkableMultiblockMachine.java
   ├─ common/capability/EnvironmentalHazardSavedData.java
   ├─ common/machine/multiblock/part/MaintenanceHatchPartMachine.java
   ├─ common/machine/storage/CreativeEnergyContainerMachine.java
   ├─ common/data/GTRecipeTypes.java
   ├─ common/data/machines/GCYMMachines.java
   └─ api/registry/registrate/builder/MachineBuilder.java
```

### 12.3 GTCE 1.12.2

```text
gtce-1.12.2/
├─ build.properties                                # MC 1.12.2 / Forge 14.23.5.2847
├─ build.gradle.kts                                # ForgeGradle 2.3 fork
├─ src/main/java/gregtech/
│  ├─ GregTechVersion.java                         # 1.17.1.0
│  ├─ GregTechMod.java                             # @Mod(modid = gregtech)
│  ├─ api/GregTechAPI.java                         # registerMetaTileEntity
│  ├─ api/capability/IEnergyContainer.java
│  ├─ api/capability/GregtechCapabilities.java
│  ├─ api/capability/IWorkable.java
│  ├─ api/capability/impl/EnergyContainerHandler.java
│  ├─ api/capability/impl/AbstractRecipeLogic.java
│  ├─ api/capability/impl/MultiblockRecipeLogic.java
│  ├─ api/recipes/Recipe.java
│  ├─ api/recipes/RecipeMap.java
│  ├─ api/metatileentity/MetaTileEntity.java
│  ├─ api/metatileentity/WorkableTieredMetaTileEntity.java
│  ├─ api/metatileentity/multiblock/MultiblockControllerBase.java
│  ├─ api/metatileentity/multiblock/MultiblockWithDisplayBase.java
│  ├─ api/metatileentity/multiblock/RecipeMapMultiblockController.java
│  ├─ api/cover/CoverBehavior.java
│  ├─ api/multiblock/FactoryBlockPattern.java
│  └─ common/metatileentities/MetaTileEntities.java
└─ LICENSE                                         # LGPL-3.0
```

### 12.4 GT5U / GTNH

```text
gtnh-gt5u/
├─ gradle.properties                               # MC 1.7.10 / Forge 10.13.4.1614
├─ LICENSE.txt                                     # LGPL-3.0
├─ src/main/resources/mixins.gregtech*.json
└─ src/main/java/gregtech/
   ├─ api/interfaces/tileentity/IEnergyConnected.java
   ├─ api/metatileentity/BaseMetaTileEntity.java
   ├─ api/metatileentity/implementations/MTEMultiBlockBase.java
   ├─ api/metatileentity/implementations/MTEBasicMachine.java
   ├─ api/metatileentity/implementations/MTEHatchMaintenance.java
   ├─ api/util/GTRecipe.java
   ├─ api/recipe/RecipeMaps.java
   ├─ common/pollution/Pollution.java
   ├─ common/pollution/PollutionHelper.java
   ├─ common/covers/Cover.java
   └─ loaders/preload/LoaderMetaTileEntities.java
```

---

## 13. 与方案原文的差异汇总

| 方案原文 | 研究结论 | 建议修改 |
|---|---|---|
| “GTM（GregTech Modern，1.20.1/1.21.1 NeoForge）” | 1.20.1 是 Forge 47.4.0，1.21.1 才是 NeoForge | 改为 `1.20.1 Forge / 1.21.1 NeoForge` |
| “GTCEu 1.18.2/1.19.2，旧名” | 1.18.2 分支不存在；1.19.2 存在但是 1.2.3.a 旧架构 | 删除 1.18.2；1.19.2 降为 P4 |
| “`MetaTileEntity`、`GT_MetaTileEntity_MultiBlockBase`” | GTM 8.0 已删除 `MetaTileEntity`；GT5U 是 `MTEMultiBlockBase` | 更新 API 名称 |
| “GTCE 1.12.2 维护/污染可用” | GTCE 没有维护/污染系统 | 7/8 在 GTCE 标记 N/A |
| “加速核心用 `CoverBehavior` 扩展点” | GTM 8.0 `CoverBehavior` 无 tick，但可通过 `ICoverable.subscribeServerTick` 订阅 | 保留盖板方案，补 tick 订阅 |
| “出产倍率在配方完成结算处复制输出” | 需要用 mixin；`outputModifier` 只能可靠处理物品 | 明确 mixin 必要性 |
| “并行核心改并行数” | `parallels` 运行中改无效，产出在 RecipeModifier 阶段放大 | 改为配方启动前复制或 mixin |
| “污染净化器读取/修改 GT 的污染数据” | GTM 8.0 是 Environmental Hazard，不是 pollution | 改为 `EnvironmentalHazardSavedData` |
| “GTCE 与 GTCEu 名字像，代码不兼容” | 正确；且 GTCEu 1.12.2 legacy 与 GTCE 1.12.2 也是两条线 | 保留并强调 |
| “GT6 不做” | 同意；公开仓库未确认 | 保留 |
| 目录 `gtceu/1.18.2-neoforge` | 不存在 | 删除 |
| 目录 `gt-modern/1.20.1-neoforge` | 实际是 Forge | 改为 `gtm/1.20.1-forge` |

---

## 14. 结语

GTM 8.0 的扩展点比预期更集中：

- **能源**：`IEnergyContainer` + 主动推电，简单直接；
- **盖板**：`CoverBehavior` + `ICoverable.subscribeServerTick`，可以做“安装型”核心；
- **机器**：`MachineDefinition` + `RecipeModifier` + `MachineTrait`，适合做新机器，不适合运行时改任意机器；
- **维护/危害**：都有公开类可操作，零 mixin；
- **产出倍率/并行**：是仅有的两个必须 mixin 的点。

因此建议的 MVP 是：

1. 无限 EU 源；
2. 接入塔 + 配电塔 + 扫描器；
3. 加速核心（速度零 mixin，产出先做物品级，mixin 后置）；
4. 免维护盖板 + 环境危害净化器；
5. 零件总厂（照抄 `LARGE_MATERIAL_PRESS` 多 recipeType 模式）。

GTCE 与 GT5U 作为后续独立模块，不承诺与 GTM 同步；GT6 不做。



