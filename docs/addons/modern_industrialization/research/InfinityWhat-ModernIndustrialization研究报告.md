# Infinity What × Modern Industrialization（MI）联动研究报告

> 日期：2026-11-18
> 状态：源码研究完成；未修改任何 MI / Infinity What 代码，未创建附属工程
> 用途：后续开工 `Infinity What:Modern Industrialization Addition` 时的实现索引、版本决策和踩坑清单
> 说明：本文同时包含“联动方案草案”，因为 MI 目前没有单独的方案文档

---

## 0. 结论先行

### 0.1 版本与加载器矩阵

| 优先级 | MI 分支 | MC | 加载器 | Java | 关键依赖 | Infinity What 对应分支 |
|---|---|---|---|---|---|---|
| P0 | `1.21.x` | 1.21.1 | **NeoForge 21.1.238** | 21 | GrandPower 3.0.0、GuideME 21.1.19 | `core/NeoForge Ver/1.21.1` |
| P0/P1 | `1.20.1` | 1.20.1 | **Fabric Loader 0.15.7** | 17 | Fabric API 0.87.0、Team Reborn Energy 3.0.0 | `core/Fabric Ver/1.20.1` |
| P2 | `1.20.x` | 1.20.6 | **NeoForge 20.6.115** | 21 | GrandPower 2.0.0 | `core/NeoForge Ver/1.20.6` |
| P2 | `1.19` | 1.19.2 | Fabric Loader 0.14.21 | 17 | Fabric API 0.76.0 | `core/Fabric Ver/1.19.2` |
| P3 | `1.18` | 1.18.2 | Fabric Loader 0.14.6 | 17 | Fabric API 0.55.1 | `core/Fabric Ver/1.18.2` |
| — | `1.16` / `1.17` | 1.16.x / 1.17.x | Fabric | 17 | 旧 API | 有对应分支，但本次不研究 |
| — | 1.12.2 / 1.7.10 / Forge | — | — | — | **MI 不存在** | 不适用 |

**关键版本事实：**

- MI 的 mod id 是 `modern_industrialization`，许可是 **MIT**。
- MI **1.18–1.20.1 是 Fabric**；**1.20.6/1.21.1 已转 NeoForge**。
- 因此 **Infinity What 的 NeoForge 1.20.1 不能与 MI 1.20.1 配对**（MI 1.20.1 只有 Fabric）。1.20.1 必须用 Fabric 分支；1.20.6/1.21.1 用 NeoForge 分支。
- MI 没有 1.12.2 / 1.7.10 版本，GT 那种“老版本单独模块”在 MI 上不成立。
- 1.18.2 的 MI 能源 API 与 1.19+ 不同（见 §2.1.4），需要单独适配。

### 0.2 关键结论

1. **物品/流体联动已经天然可用，不需要写附属**：
   - Fabric 1.18.2 / 1.19.2 / 1.20.1：MI 物品管道用 `ItemStorage.SIDED`，流体管道用 `FluidStorage.SIDED`；Infinity What 的 `ModBlockEntities` 已经为两类无限源注册了同样的 Fabric Transfer API。
   - NeoForge 1.20.6 / 1.21.1：MI 物品管道用 `Capabilities.ItemHandler.BLOCK`，流体管道用 `Capabilities.FluidHandler.BLOCK`；Infinity What 的 `ModBlockEntities.registerCapabilities` 已经注册了这两个 capability。
   - 结论：**MI 的管道可以直接从 Infinity What 的无限物品/流体发生器抽取**，不需要额外的“MI 专用无限源方块”。
2. **MI 真正的缺口是 EU**：
   - MI 的 EU 不是 FE/RF，也不是 GT 的 EU，而是自己的 `MIEnergyStorage`（Fabric 底层是 Team Reborn Energy；NeoForge 底层是 GrandPower `ILongEnergyStorage`）。
   - MI 默认 `bidirectionalEnergyCompat = false`：外部 Team Reborn / GrandPower 能量仓只会被当作“可插入”的目标，**不能被电缆抽取**。所以无限 EU 源必须直接实现 `MIEnergyStorage.NoInsert`。
3. **无限 EU 源可以做得非常薄**：
   - 实现 `MIEnergyStorage.NoInsert`，`extract` 返回配置的 EU/t，注册 `EnergyApi.SIDED`。
   - MI 的电缆网络是**主动结算**的：`ElectricityNetwork.tick()` 会遍历节点，对 `canConnect(tier)` 的存储执行 `extract`，再把电 `insert/receive` 到其他存储。只要源暴露了 `MIEnergyStorage`，电缆会自己来抽。
   - MI 自带的 `CreativeStorageUnitBlockEntity` 就是现成参考：它把 `EnergyApi.CREATIVE` 注册到 `EnergyApi.SIDED`，并且每 tick 主动向相邻目标推电。
4. **无线 EU 可以复用 MI 的电缆网络，不需要扫描机器**：
   - 接入塔做成 `MIEnergyStorage.NoExtract`（只收），配电塔做成 `MIEnergyStorage.NoInsert`（只发）。
   - 两座塔分别接到两条 MI 电缆网：接入塔所在网络把电插入塔内缓冲；配电塔所在网络从塔里抽取。中间用 owner 网格 `SavedData` 传输。
   - 这样无线塔不需要知道目标机器位置，不需要自定义无线能源仓，也不需要改 MI 的 `ElectricityNetwork`。
5. **加速升级是 MI 官方支持的，零 mixin**：
   - MI 机器的“速度”本质是 EU/t：`CrafterComponent` 每 tick 消耗 EU，累计到 `recipe.eu * recipe.duration` 即完成。提高机器最大 EU/t 就会加速。
   - `ElectricCraftingMachineBlockEntity.getMaxRecipeEu() = tier.getMaxEu() + upgrades.getAddMaxEUPerTick()`。
   - 1.20.1：`UpgradeComponent.registerUpgrade(item, extraEu)` 是 public static，附属可以直接注册自定义升级物品。
   - 1.21.x：升级值改为 NeoForge **数据包 map**：`data/<namespace>/data_maps/item/machine_upgrades.json`，条目为 `{"extraMaxEu": N}`。附属只需带一个 JSON，不需要 Java 注册。
   - 官方自带的 Quantum Upgrade 已经是 `999999999` extra EU/t，接近无限；自定义加速升级如果只是“更大数字”，价值有限，建议做成“更便宜/可配置/可关闭”的版本。
6. **产出倍率没有官方钩子**：
   - MI 的配方进度是能量驱动的，产出在 `CrafterComponent.putItemOutputs` / `putFluidOutputs` 中写入，这两个方法是 protected，且没有公开的 per-machine 输出倍率接口。
   - 要复制产出必须 mixin `CrafterComponent`（或改 `MachineRecipe.itemOutputs`，但配方是共享对象，会污染所有机器）。
   - **建议 MVP 不做产出倍率**，只做速度；如果以后要做，作为独立高风险模块。
7. **MI 没有并行系统**：
   - 没有 GT 那种并行仓/并行数。想要更高吞吐，只能多放机器、提高 EU/t、提高管道吞吐。
   - 因此“并行核心”在 MI 上不适用。
8. **MI 没有维护/污染系统**：
   - GT 方案里的免维护盖板、污染净化器在 MI 上 N/A。
   - MI 的“风险”主要是电力 tier、机器 EU/t 上限、管道吞吐，不是维护/污染。
9. **MI 的官方 addon 路径是 KubeJS / 数据包，不是 Java API**：
   - `docs/ADDING_MACHINES.md`、`ADDING_RECIPES.md`、`ADDING_CABLE_TIERS.md`、`ADDING_HATCHES.md` 全部以 KubeJS 事件/JSON 为主。
   - `MIBlock`、`MIItem`、`MIRegistries`、`MachineDefinition` 是内部注册辅助，不是稳定的 Java addon API。
   - **Java 附属应该只做独立方块/物品/BE，通过标准 capability 接入；不要继承 MI 内部机器类来注册新机器**。如果确实需要新 MI 机器/配方类型，随 jar 附带 KubeJS 脚本或数据包。
10. **1.20.1 的大数值升级有 int 溢出风险**：
    - 1.20.1 的 `CrafterComponent.getRecipeMaxEu()` 里有 `(int) Math.floor(baseEu * 2^(efficiencyTicks/32))`，`Math.min` 之前就转 int。extra EU/t 过大时可能溢出成负数。
    - 1.21.x 改成线性公式 `baseEu + efficiencyTicks * totalEu / 600`，使用 long，安全得多。
    - 建议 1.20.1 的自定义升级 `extraEu` 控制在 1,000,000 以内，并在配置里限制。
11. **电缆 tier 是硬瓶颈**：
    - `CableTier.getMaxTransfer() = eu * 8`。
    - LV 32 EU/t → 网络 256 EU/t；MV 128 → 1024；HV 1024 → 8192；EV 8192 → 65536；Superconductor 128,000,000 → 1,024,000,000。
    - 无限源/加速升级再高，接到 LV 电缆也只能跑 256 EU/t。报告和 tooltip 必须提示玩家升级电缆。
12. **MI 1.18.2 的能源 API 是另一套**：
    - 1.18.2 使用 `EnergyApi` + `EnergyExtractable` / `EnergyInsertable` / `EnergyMoveable`，没有 `MIEnergyStorage`。
    - 1.19.2+ 才有 `MIEnergyStorage`（与 1.20.1 基本一致）。
    - 因此 1.18.2 要么单独写适配层，要么不做；建议 P3。
13. **MI 1.20.6 与 1.21.1 的能源 API 基本同构**：
    - 都是 NeoForge `BlockCapability<MIEnergyStorage, Direction>` + GrandPower `ILongEnergyStorage`。
    - 可以共用一套 NeoForge 代码，只做 MC 版本/映射差异；1.20.6 作为 P2。
14. **MI 的依赖获取方式**：
    - MI 自身发布在 CurseForge（project `405388`）和 Modrinth（project `Gov5Dboq`），没有稳定的公开 Maven 坐标可直接引用。
    - 推荐 CurseMaven：`curse.maven:modern-industrialization-405388:<fileId>`。
    - Fabric 编译还需要 Team Reborn Energy 3.0.0（`teamreborn:energy:3.0.0`）。
    - NeoForge 编译还需要 GrandPower（`dev.technici4n:GrandPower:2.0.0` / `3.0.0`，来自 `https://modmaven.dev`）；运行时由 MI 的 jarJar 提供。
15. **MIT 许可对附属友好**：可以闭源分发附属，保留 MI 的 MIT 声明即可；不涉及 GT 那种 LGPL 衍生讨论。

### 0.3 功能可行性总表

| # | 功能 | MI 1.21.1 NeoForge | MI 1.20.1 Fabric | MI 1.20.6 NeoForge | MI 1.19.2 Fabric | MI 1.18.2 Fabric | 需要 mixin？ |
|---|---|---|---|---|---|---|---|
| 1 | 无限物品/流体接入 MI 管道 | ✅ 已可用 | ✅ 已可用 | ✅ 已可用 | ✅ 已可用 | ✅ 已可用 | 否 |
| 2 | 无限 EU 源 `infinite_mi_eu` | ✅ | ✅ | ✅ | ✅ | ⚠️ 旧能源 API | 否 |
| 3 | 无线 EU 接入塔 `mi_eu_beacon` | ✅ | ✅ | ✅ | ✅ | ⚠️ | 否 |
| 4 | 无线 EU 配电塔 `mi_eu_anchor` | ✅ | ✅ | ✅ | ✅ | ⚠️ | 否 |
| 5 | 加速升级 `mi_accelerator_upgrade` | ✅ 数据包 map | ✅ 静态注册 | ✅ 数据包 map | ✅ 静态注册 | ✅ 静态注册（需核对） | 否 |
| 6 | 产出倍率核心 `mi_output_core` | ⚠️ 需 mixin | ⚠️ 需 mixin | ⚠️ 需 mixin | ⚠️ 需 mixin | ⚠️ 需 mixin | **是** |
| 7 | 管道吞吐升级 `mi_pipe_upgrade` | ✅ 数据包 map | ❌ 无对应系统 | ✅ 数据包 map | ❌ | ❌ | 否 |
| 8 | 无限蒸汽/油气/核冷却 | ✅ 现有流体源 | ✅ | ✅ | ✅ | ✅ | 否 |
| 9 | 多方块供料/能源输入 | ✅ 现有管道/电缆 | ✅ | ✅ | ✅ | ✅ | 否 |
| 10 | 免维护/污染净化 | ❌ MI 无此系统 | ❌ | ❌ | ❌ | ❌ | — |
| 11 | 并行核心 | ❌ MI 无并行 | ❌ | ❌ | ❌ | ❌ | — |

> 图例：✅ 可行；⚠️ 需要额外适配/有风险；❌ 系统不存在或不可行。

---

## 1. 研究范围与方法

### 1.1 已下载的源码树

源码位于被 `.gitignore` 忽略的 `local/` 下，不会被提交：

| 源码树 | 本地路径 | MC | 加载器 | 说明 |
|---|---|---|---|---|
| MI 1.18 | `local/references/modern_industrialization/mi-src/mi-1.18` | 1.18.2 | Fabric 0.14.6 | 旧能源 API |
| MI 1.19 | `local/references/modern_industrialization/mi-src/mi-1.19` | 1.19.2 | Fabric 0.14.21 | 已有 `MIEnergyStorage` |
| MI 1.20.1 | `local/references/modern_industrialization/mi-src/mi-1.20.1` | 1.20.1 | Fabric 0.15.7 | 主力 Fabric 版本 |
| MI 1.20.x | `local/references/modern_industrialization/mi-src/mi-1.20.x` | 1.20.6 | NeoForge 20.6.115 | 过渡 NeoForge 版本 |
| MI 1.21.x | `local/references/modern_industrialization/mi-src/mi-1.21.x` | 1.21.1 | NeoForge 21.1.238 | 当前主线 NeoForge |

下载的 zip 在解压后已删除。源码只读，没有修改。

### 1.2 官方开发文档

MI 仓库自带面向整合包/附属开发者的文档：

| 文档 | 内容 |
|---|---|
| `docs/README.md` | KubeJS/数据包集成入口、运行时 datagen |
| `docs/ADDING_MACHINES.md` | 机器、配方类型、多方块、升级、EBF tier（KubeJS） |
| `docs/ADDING_RECIPES.md` | 配方 JSON 格式、KubeJS 配方语法、process condition |
| `docs/ADDING_CABLE_TIERS.md` | 新增电缆 tier（KubeJS） |
| `docs/ADDING_HATCHES.md` | 新增 energy/fluid/item hatch（KubeJS） |
| `docs/ADDING_FLUIDS.md` | 新增流体 |
| `docs/ADDING_MATERIALS.md` | 新增材料 |
| `docs/MACHINE_MODELS.md` | 机器模型/overlay |

**重要结论**：这些文档全部以 **KubeJS 事件**或 **JSON** 为主，没有公开的 Java `MachineBuilder`/`BlockBuilder` API。Java 附属应避免依赖 MI 内部注册类。

### 1.3 重点阅读的文件

#### 1.3.1 能源与管道

| 主题 | 1.20.1 Fabric | 1.21.x NeoForge |
|---|---|---|
| 能源接口 | `api/energy/MIEnergyStorage.java` | `api/energy/MIEnergyStorage.java` |
| 能源 API/能力 | `api/energy/EnergyApi.java` | `api/energy/EnergyApi.java` |
| 电缆 tier | `api/energy/CableTier.java` | `api/energy/CableTier.java` |
| 电缆网络 | `pipes/electricity/ElectricityNetwork.java` | `pipes/electricity/ElectricityNetwork.java` |
| 电缆节点 | `pipes/electricity/ElectricityNetworkNode.java` | `pipes/electricity/ElectricityNetworkNode.java` |
| 无限能源参考 | `blocks/creativestorageunit/CreativeStorageUnitBlockEntity.java` | 同路径 |
| 机器能源组件 | `machines/components/EnergyComponent.java` | 同路径 |
| 机器输出能源 | `machines/helper/EnergyHelper.java` | 同路径 |
| 物品管道 | `pipes/item/ItemNetwork.java` | `pipes/item/ItemNetwork.java` |
| 流体管道 | `pipes/fluid/FluidNetwork.java` | `pipes/fluid/FluidNetwork.java` |
| NeoForge 能力注册 | — | `MICapabilities.java` |

#### 1.3.2 机器、配方与升级

| 主题 | 1.20.1 Fabric | 1.21.x NeoForge |
|---|---|---|
| 配方对象 | `machines/recipe/MachineRecipe.java` | 同路径 |
| 配方类型 | `machines/recipe/MachineRecipeType.java` | 同路径 |
| 单方块机器基类 | `machines/blockentities/AbstractCraftingMachineBlockEntity.java` | 同路径 |
| 电力单方块 | `machines/blockentities/ElectricCraftingMachineBlockEntity.java` | 同路径 |
| 多方块基类 | `machines/blockentities/multiblocks/AbstractCraftingMultiblockBlockEntity.java` | 同路径 |
| 配方执行核心 | `machines/components/CrafterComponent.java` | 同路径 |
| 升级组件 | `machines/components/UpgradeComponent.java` | 同路径（数据包 map） |
| 超频组件 | `machines/components/OverclockComponent.java` | 同路径 |
| 机器 tier | `machines/init/MachineTier.java` | 同路径 |
| 升级数据 map | — | `api/datamaps/MIDataMaps.java`、`MachineUpgrade.java` |
| 升级 JSON | — | `src/generated/resources/data/modern_industrialization/data_maps/item/machine_upgrades.json` |

#### 1.3.3 本体的能力暴露

| 主题 | 文件 |
|---|---|
| Fabric 物品/流体能力 | `core/Fabric Ver/1.20.1/src/main/java/com/bandybus/infwhat/block/entity/ModBlockEntities.java` |
| Fabric 物品源 | `.../InfItemGeneratorBlockEntity.java` |
| Fabric 流体源 | `.../InfFluidGeneratorBlockEntity.java` |
| NeoForge 物品/流体能力 | `core/NeoForge Ver/1.21.1/src/main/java/com/bandybus/infwhat/block/entity/ModBlockEntities.java` |
| NeoForge 物品源 | `.../InfItemGeneratorBlockEntity.java` |
| NeoForge 流体源 | `.../InfFluidGeneratorBlockEntity.java` |

---

## 2. MI 的资源与传输体系

### 2.1 EU 能源

#### 2.1.1 接口

**Fabric 1.19.2 / 1.20.1：**

```java
public interface MIEnergyStorage extends team.reborn.energy.api.EnergyStorage {
    boolean canConnect(CableTier cableTier);

    interface NoExtract extends MIEnergyStorage {
        @Override default boolean supportsExtraction() { return false; }
        @Override default long extract(long maxAmount, TransactionContext transaction) { return 0; }
    }

    interface NoInsert extends MIEnergyStorage {
        @Override default boolean supportsInsertion() { return false; }
        @Override default long insert(long maxAmount, TransactionContext transaction) { return 0; }
    }
}
```

**NeoForge 1.20.6 / 1.21.1：**

```java
public interface MIEnergyStorage extends dev.technici4n.grandpower.api.ILongEnergyStorage {
    boolean canConnect(CableTier cableTier);

    interface NoExtract extends MIEnergyStorage {
        @Override default boolean canExtract() { return false; }
        @Override default long extract(long maxExtract, boolean simulate) { return 0; }
    }

    interface NoInsert extends MIEnergyStorage {
        @Override default boolean canReceive() { return false; }
        @Override default long receive(long amount, boolean simulate) { return 0; }
    }
}
```

要点：

- 能源单位就是 MI 的 EU，和 FE/RF 不是 1:1；NeoForge 侧通过 GrandPower `ILongEnergyStorage` 表达。
- `canConnect(CableTier)` 决定某个电缆 tier 能否与这个存储交换能量。
- 无限源用 `NoInsert`（只能被抽取）；无限槽/无线接入塔用 `NoExtract`（只能被插入）。

#### 2.1.2 `EnergyApi` 与能力注册

**Fabric 1.20.1：**

```java
public class EnergyApi {
    public static final BlockApiLookup<MIEnergyStorage, Direction> SIDED =
            BlockApiLookup.get(new MIIdentifier("sided_mi_energy_storage"),
                    MIEnergyStorage.class, Direction.class);
    public static final ItemApiLookup<EnergyStorage, ContainerItemContext> ITEM = ...;

    public static final MIEnergyStorage CREATIVE = new MIEnergyStorage.NoInsert() {
        @Override public boolean canConnect(CableTier cableTier) { return true; }
        @Override public long extract(long maxAmount, TransactionContext transaction) { return maxAmount; }
        @Override public long getAmount() { return Long.MAX_VALUE; }
        @Override public long getCapacity() { return Long.MAX_VALUE; }
    };
}
```

注册方块能源：

```java
EnergyApi.SIDED.registerForBlockEntities(
        (be, direction) -> be instanceof MyEuBlockEntity eu ? eu.getEnergyStorage() : null,
        MY_BE_TYPE);
```

**NeoForge 1.21.1：**

```java
public class EnergyApi {
    public static final BlockCapability<MIEnergyStorage, Direction> SIDED =
            BlockCapability.createSided(MI.id("sided_mi_energy_storage"), MIEnergyStorage.class);
    public static final ItemCapability<ILongEnergyStorage, Void> ITEM = ...;
}
```

注册方块能源：

```java
public void registerCapabilities(RegisterCapabilitiesEvent event) {
    event.registerBlockEntity(EnergyApi.SIDED, MY_BE_TYPE.get(),
            (be, side) -> ((MyEuBlockEntity) be).getEnergyStorage());
}
```

**重要**：`EnergyApi.CREATIVE` 在两边都存在，语义就是“无限可抽取”。如果不需要配置速率，直接返回 `EnergyApi.CREATIVE` 就能做一个创造级无限源；要做可配置速率，则实现自己的 `NoInsert`。

#### 2.1.3 电缆网络如何取电

`ElectricityNetwork.tick()`（1.20.1 与 1.21.x 逻辑同构）：

```java
// 1) 收集所有节点和相邻 MIEnergyStorage
// 2) 过滤 canConnect(tier) == false 的存储
// 3) extract 阶段：从可抽取的存储抽电
// 4) insert/receive 阶段：把电送到可插入的存储
// 5) 剩余电平均分到网络节点缓冲
```

关键限制：

```java
long networkCapacity = loadedNodeCount * tier.getMaxTransfer();
long extractMaxAmount = Math.min(tier.getMaxTransfer(), networkCapacity - networkAmount);
long insertMaxAmount = Math.min(tier.getMaxTransfer(), networkAmount);
```

- 每个电缆 tier 有 `getMaxTransfer() = eu * 8`。
- 网络每 tick 最多抽取/插入 `tier.getMaxTransfer()`。
- 电缆网络是**主动**的：只要源暴露 `MIEnergyStorage` 且 `canConnect(tier)=true`，网络会自己来抽，不需要源每 tick 推电。

#### 2.1.4 电缆 tier 数值

| CableTier | EU/t 参数 | 网络最大传输（EU/t） |
|---|---|---|
| LV | 32 | 256 |
| MV | 128 | 1,024 |
| HV | 1,024 | 8,192 |
| EV | 8,192 | 65,536 |
| Superconductor | 128,000,000 | 1,024,000,000 |

来源：`CableTier.LV/MV/HV/EV/SUPERCONDUCTOR`；`getMaxTransfer() = eu * 8`。

**含义**：

- 无限 EU 源即使配置 1,000,000 EU/t，接 LV 电缆也只能输出 256 EU/t。
- 加速升级把机器 max EU/t 拉到 1,000,000，也必须配 EV/Superconductor 电缆，否则电缆网络是瓶颈。
- 配电塔的 tier 应可配置，并且要和目标电缆 tier 匹配。

#### 2.1.5 参考实现：Creative Storage Unit

`CreativeStorageUnitBlockEntity`（1.20.1）：

```java
public class CreativeStorageUnitBlockEntity extends FastBlockEntity implements Tickable {
    private final BlockApiCache<MIEnergyStorage, Direction>[] caches = new BlockApiCache[6];

    @Override
    public void tick() {
        if (!level.isClientSide) {
            for (Direction direction : Direction.values()) {
                if (caches[direction.ordinal()] == null) {
                    caches[direction.ordinal()] = BlockApiCache.create(
                            EnergyApi.SIDED, (ServerLevel) level, worldPosition.relative(direction));
                }
                var target = caches[direction.ordinal()].find(direction.getOpposite());
                if (target != null) {
                    try (var tx = Transaction.openOuter()) {
                        target.insert(Long.MAX_VALUE, tx);
                        tx.commit();
                    }
                }
            }
        }
    }
}
```

同时，`MIBlockEntityTypes` 里：

```java
EnergyApi.SIDED.registerForBlockEntities((be, d) -> EnergyApi.CREATIVE, CREATIVE_STORAGE_UNIT);
```

**两种模型：**

1. **被动源**：只注册 `EnergyApi.SIDED`，让电缆网络来抽；实现简单、尊重电缆 tier。
2. **主动源**：像 Creative Storage Unit 一样每 tick 向相邻目标 `insert/receive`；可以绕过电缆网络直接给机器，但不尊重电缆 tier，容易超压/超流。

推荐 Infinity What 的无限 EU 源采用**被动源 + 可选主动推送**：

- 默认只注册 `MIEnergyStorage.NoInsert`，由电缆网络抽取；
- 配置里可开启“主动向相邻机器推送”，用于没有电缆的简单场景；
- 主动推送时按目标 `canConnect` 和配置速率限流。

### 2.2 物品/流体传输

#### 2.2.1 Fabric：Fabric Transfer API

MI 1.18.2 / 1.19.2 / 1.20.1 的管道：

- 物品：`ItemNetwork` 通过 `ItemStorage.SIDED.find(...)` 找源，通过 `StorageUtil.move` 送到目标；
- 流体：`FluidNetworkNode` 通过 `FluidStorage.SIDED.find(...)` 找源/目标。

Infinity What Fabric 分支的 `ModBlockEntities`：

```java
FluidStorage.SIDED.registerForBlockEntities(
        (be, direction) -> be instanceof InfFluidGeneratorBlockEntity generator
                ? generator.getFluidStorage() : null,
        INF_FLUID_GENERATOR);

ItemStorage.SIDED.registerForBlockEntities(
        (be, direction) -> be instanceof InfItemGeneratorBlockEntity generator
                ? generator.getItemStorage() : null,
        INF_ITEM_GENERATOR);
```

**结论：直接兼容。** MI 物品/流体管道可以从 Infinity What 的无限源抽取，不需要任何附属代码。

#### 2.2.2 NeoForge：标准 capability

MI 1.20.6 / 1.21.1 的管道：

- 物品：`ItemNetwork` 使用 `Capabilities.ItemHandler.BLOCK`；
- 流体：`FluidNetwork` 使用 `Capabilities.FluidHandler.BLOCK` / `IFluidHandler`。

Infinity What NeoForge 分支的 `ModBlockEntities.registerCapabilities`：

```java
event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, INF_FLUID_GENERATOR.get(),
        (blockEntity, side) -> blockEntity.getFluidHandler());
event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, INF_ITEM_GENERATOR.get(),
        (blockEntity, side) -> blockEntity.getCapabilityHandler());
```

**结论：直接兼容。** MI 1.20.6/1.21.1 的管道可以从 Infinity What NeoForge 无限源抽取。

#### 2.2.3 速率与行为注意

- Infinity What 物品源的 `extract` 在无限模式下最多返回 **一个正常堆叠**（`stored.getMaxStackSize()`），不是 `Long.MAX_VALUE`。MI 管道每 tick 会调用一次抽取，单连接最多约 64 个/tick；多个连接/多次调用可以更高。
- 流体源同理，单次抽取通常按桶/配置速率限制；需要实测 MI 管道每 tick 调用次数。
- 如果目标机器/管道满了，MI 管道会停止抽取；不会复制。
- 无限源的“每面速率”配置仍然生效：MI 管道只能抽到该面允许的速率。
- 结论：**物品/流体联动是“配置与测试”问题，不是代码问题**。

### 2.3 管道网络

- `PipeNetwork` / `PipeNetworkManager`：按管道类型管理网络。
- `ItemNetwork`：按优先级从源抽取，向目标插入；支持白名单、颜色、tick rate。
- `FluidNetwork`：按流体类型/优先级传输；支持桶式交互。
- `ElectricityNetwork`：按电缆 tier 传输 EU；见 §2.1.3。

第三方方块不需要实现 MI 的管道接口；只要暴露标准 `ItemStorage.SIDED`/`FluidStorage.SIDED`（Fabric）或 `IItemHandler`/`IFluidHandler`（NeoForge），管道就会识别。

---

## 3. MI 的机器、配方与加速

### 3.1 配方

`MachineRecipe`（1.20.1/1.21.x 同名）：

```java
public class MachineRecipe implements Recipe<...> {
    public int eu;          // EU/t
    public int duration;    // ticks
    public List<ItemInput> itemInputs;
    public List<FluidInput> fluidInputs;
    public List<ItemOutput> itemOutputs;
    public List<FluidOutput> fluidOutputs;
    public List<MachineProcessCondition> conditions;

    public long getTotalEu() {
        return (long) eu * duration;
    }
}
```

- 配方 JSON 在 `data/modern_industrialization/recipes/`；
- `MachineRecipeType` 同时实现 `RecipeType` 与 `RecipeSerializer`，负责 JSON 加载；
- `ItemOutput`/`FluidOutput` 带 `probability`，产出时 roll；
- 1.21.x 使用 `RecipeHolder<MachineRecipe>` 包装，字段仍是 `eu`/`duration`。

**重要**：MI 的“进度”不是简单的 tick 计数，而是**能量累计**：

```java
recipeEnergy = recipe.getTotalEu();      // eu * duration
usedEnergy += euPerTick;                 // 每 tick 实际消耗
if (usedEnergy == recipeEnergy) {        // 完成
    putItemOutputs(...);
    putFluidOutputs(...);
}
```

所以“加速”有两种等价方式：

1. 提高每 tick 可消耗的 EU（`getMaxRecipeEu`）→ 官方升级路线；
2. 减少 `recipeEnergy`（改配方总 EU）→ 会影响所有使用该配方的机器，不推荐。

### 3.2 机器基类

#### 3.2.1 单方块

`AbstractCraftingMachineBlockEntity`：

```java
public abstract class AbstractCraftingMachineBlockEntity extends MachineBlockEntity
        implements CrafterComponent.Behavior, Tickable, CrafterComponentHolder {

    protected final CrafterComponent crafter;

    @Override
    public void tick() {
        if (!level.isClientSide) {
            boolean newActive = crafter.tickRecipe();
            isActiveComponent.updateActive(newActive, this);
            // 自动输出物品/流体
        }
    }

    @Override public long getBaseRecipeEu() { return tier.getBaseEu(); }
    @Override public long getMaxRecipeEu() { return tier.getMaxEu(); }
}
```

`ElectricCraftingMachineBlockEntity`：

```java
@Override
public long getMaxRecipeEu() {
    return tier.getMaxEu() + upgrades.getAddMaxEUPerTick();
}
```

- `tier.getMaxEu()`：LV = 32，MULTIBLOCK = 128，UNLIMITED = Integer.MAX_VALUE；
- `upgrades.getAddMaxEUPerTick()`：升级物品数量 × 每件 extra EU；
- 机器本身还有 `EnergyComponent` 缓冲，实际每 tick 能消耗多少还受缓冲/电缆限制。

#### 3.2.2 多方块

`AbstractCraftingMultiblockBlockEntity`：

```java
public abstract class AbstractCraftingMultiblockBlockEntity extends MultiblockMachineBlockEntity
        implements CrafterComponent.Behavior, Tickable {
    protected final CrafterComponent crafter;
    // link() 校验结构；crafter.tickRecipe() 或 tryContinueRecipe()
}
```

- 多方块通过 hatch 接收物品/流体/EU；
- 电力多方块有 `upgrades`，`getMaxRecipeEu()` 同样加 `upgrades.getAddMaxEUPerTick()`；
- 1.21.x 还有 `OverdriveComponent`（MI 自带 Overdrive Module），但不是公开的扩展槽。

#### 3.2.3 `CrafterComponent` 的核心公式

1.20.1：

```java
private long getRecipeMaxEu(long recipeEu, long totalEu, int efficiencyTicks) {
    long baseEu = Math.max(behavior.getBaseRecipeEu(), recipeEu);
    return Math.min(totalEu,
            Math.min((int) Math.floor(baseEu * Math.pow(2.0, efficiencyTicks / 32.0)),
                     behavior.getMaxRecipeEu()));
}
```

1.21.x：

```java
private long getRecipeMaxEu(long recipeEu, long totalEu, int efficiencyTicks) {
    long baseEu = Math.max(behavior.getBaseRecipeEu(), recipeEu);
    long overclockedEu = baseEu + efficiencyTicks * totalEu / (20 * 30);
    return Math.min(totalEu, Math.min(overclockedEu, behavior.getMaxRecipeEu()));
}
```

含义：

- `efficiencyTicks` 是机器连续运行积累的“效率”，会提高每 tick 可消耗的 EU；
- 1.20.1 是 2 的指数（每 32 tick 翻倍），且有 **int 强转**；
- 1.21.x 是线性（每 600 tick 增加一个 totalEu），使用 long，安全；
- `behavior.getMaxRecipeEu()` 是硬上限，由 tier + upgrades 决定。

### 3.3 升级与加速

#### 3.3.1 1.20.1 Fabric：静态注册

`UpgradeComponent`：

```java
private final static Map<ResourceLocation, Long> UPGRADES = new HashMap<>();

public static void registerUpgrade(ItemLike item, long extraEu) {
    registerUpgrade(BuiltInRegistries.ITEM.getKey(item.asItem()), extraEu);
}

public static void registerUpgrade(ResourceLocation itemId, long extraEu) {
    if (extraEu <= 0) throw new IllegalArgumentException("extraEu must be positive");
    if (UPGRADES.containsKey(itemId)) throw new IllegalArgumentException("Upgrade already registered: " + itemId);
    UPGRADES.put(itemId, extraEu);
}
```

内置值：

| 升级 | extra EU/t |
|---|---|
| Basic Upgrade | 2 |
| Advanced Upgrade | 8 |
| Turbo Upgrade | 32 |
| Highly Advanced Upgrade | 128 |
| Quantum Upgrade | 999,999,999 |

安装方式：玩家手持升级物品右键机器，`UpgradeComponent.onUse` 把物品放入机器的升级槽；同种物品可叠加，`getAddMaxEUPerTick() = count * extraEu`。

#### 3.3.2 1.21.x NeoForge：数据包 map

`UpgradeComponent`：

```java
public static long getExtraEu(ItemLike item) {
    var data = item.asItem().builtInRegistryHolder().getData(MIDataMaps.MACHINE_UPGRADES);
    return data == null ? 0 : data.extraMaxEu();
}
```

`MIDataMaps`：

```java
public static final DataMapType<Item, MachineUpgrade> MACHINE_UPGRADES = DataMapType
        .builder(MI.id("machine_upgrades"), Registries.ITEM, MachineUpgrade.CODEC)
        .synced(MachineUpgrade.CODEC, true)
        .build();
```

`MachineUpgrade`：

```java
public record MachineUpgrade(int extraMaxEu) {
    public static final Codec<MachineUpgrade> CODEC = ... "extraMaxEu" ...
}
```

数据包路径（由 MI 的 datagen 确认）：

```text
data/<namespace>/data_maps/item/machine_upgrades.json
```

示例：

```json
{
  "values": {
    "infwhat_mi:accelerator_upgrade": {
      "extraMaxEu": 100000
    }
  }
}
```

内置值（1.21.x）：

| 升级 | extra EU/t |
|---|---|
| Basic Upgrade | 2 |
| Advanced Upgrade | 16 |
| Turbo Upgrade | 64 |
| Highly Advanced Upgrade | 512 |
| Quantum Upgrade | 999,999,999 |

**重要差异**：

- 1.20.1 用 `long`，1.21.x 用 `int`（`ExtraCodecs.POSITIVE_INT`），所以 1.21.x 单件上限 2,147,483,647。
- 1.21.x 的叠加仍然是 `count * extraMaxEu`，最终是 long。
- 1.21.x 不需要 Java 注册升级；只要物品 ID 存在于数据包 map 中，`UpgradeComponent.onUse` 就会接受它。

#### 3.3.3 加速升级的可行性

- **速度**：官方支持；提高 max EU/t，机器会更快消耗 `recipeEnergy`，完成更快。
- **EU/t 成本**：总 EU 不变（`eu * duration`），只是消耗更快；需要更强的发电/电缆/无限源。
- **产出**：不变。MI 没有“产出倍率”升级。
- **蒸汽机器**：`SteamCraftingMachineBlockEntity` 不使用 `UpgradeComponent`，而是 `OverclockComponent`（火药催化剂 2x）。自定义升级对蒸汽机器无效。
- **多方块**：只要类里有 `UpgradeComponent`（电力多方块/蒸馏塔/EBF 等），自定义升级就有效。
- **MI 自带 Quantum Upgrade 已经接近无限**：如果只是加一个“更大的数字”，价值有限；建议做成“更便宜、可配置、可关闭”的版本，或者直接不做加速升级，只做无限 EU。

#### 3.3.4 产出倍率（不推荐）

`CrafterComponent` 的产出方法：

```java
protected boolean putItemOutputs(MachineRecipe recipe, boolean simulate, boolean toggleLock);
protected boolean putFluidOutputs(MachineRecipe recipe, boolean simulate, boolean toggleLock);
```

- 都是 protected，没有公开的 per-machine 输出倍率接口；
- 配方对象是共享的，直接改 `recipe.itemOutputs` 会影响所有机器；
- 要按机器倍率复制产出，只能 mixin `CrafterComponent`（或反射）；
- 需要判断“这台机器装了我们的核心”，而 `UpgradeComponent` 只暴露 `getAddMaxEUPerTick()`/`getDrop()`，没有按物品 ID 查询当前升级的公开方法；
- 结论：**产出倍率是高风险功能，建议 MVP 不做**。如果以后要做，单独模块 + mixin + 明确的版本锁定。

#### 3.3.5 1.21.x 的 Overdrive Module

MI 1.21.x 自带 `OverdriveComponent`：

- 只接受 `MIItem.OVERDRIVE_MODULE`；
- `shouldOverdrive()` 为 true 时，`CrafterComponent.tickRecipe()` 会走 `behavior.isOverdriving()` 分支；
- 该组件是 MI 内部机制，**不是公开的扩展槽**，不建议依赖。

### 3.4 MI 没有的系统

- **并行**：没有 `parallel` 字段/并行仓；`MTEMultiBlockBase` 的并行概念不存在。
- **维护**：没有维护仓/故障位。
- **污染**：没有污染系统。
- **多配方类型机器**：MI 一台机器通常一个 `MachineRecipeType`；多配方类型需要新机器或 KubeJS 注册。

因此 GT 方案里的免维护、污染净化、并行核心在 MI 上直接删除。

---

## 4. MI 的 addon 接入方式

### 4.1 官方路径：KubeJS / 数据包

MI 的 `docs/ADDING_MACHINES.md` 全部使用 KubeJS：

```js
MIMachineEvents.registerRecipeTypes(event => {
    PYROLYSE_OVEN = event.register("pyrolyse_oven")
        .withItemInputs()
        .withItemOutputs()
        .withFluidInputs()
        .withFluidOutputs();
});

MIMachineEvents.registerMachines(event => {
    event.craftingSingleBlock(
        "Circuit Assembler", "circuit_assembler", CIRCUIT_ASSEMBLER,
        ["bronze", "steel", "electric"],
        186, event.progressBar(...), event.efficiencyBar(...), event.energyBar(...),
        9, 3, 0, 0, 16,
        items => items.addSlots(...), fluids => {},
        true, true, false
    );
});
```

升级（1.20.1/1.21.x 的 KubeJS 入口）：

```js
MIMachineEvents.registerUpgrades(event => {
    event.register("minecraft:diamond", 42);
});
```

配方（KubeJS）：

```js
ServerEvents.recipes(event => {
    event.recipes.modern_industrialization.blast_furnace(128, 100)
        .itemIn("64x #minecraft:logs_that_burn")
        .itemOut("64x minecraft:charcoal")
        .fluidIn("modern_industrialization:oxygen", 1000)
        .fluidOut("modern_industrialization:creosote", 5000)
});
```

**含义**：

- 如果 MI 联动需要“新机器/新配方类型/新 hatch/新电缆 tier”，最稳的是随附属 jar 附带 KubeJS 脚本或数据包，而不是 Java 反射内部类。
- Java 附属只做独立方块/物品/BE；MI 管道/电缆会自动识别标准 capability。

### 4.2 Java 附属的可行边界

**推荐做：**

- 独立 `Block` + `BlockEntity` + `BlockEntityType` + `Item`；
- 实现 `MIEnergyStorage` 并注册 `EnergyApi.SIDED`；
- 注册自定义升级物品，并在 1.20.1 调用 `UpgradeComponent.registerUpgrade`，在 1.21.x 提供 data map JSON；
- 可选：注册 `ILongEnergyStorage`/`EnergyStorage` 兼容层，但默认不依赖 `bidirectionalEnergyCompat`；
- 可选：KubeJS 脚本/数据包用于配方、机器、hatch、电缆 tier。

**不建议做：**

- 继承 `MachineBlockEntity`/`AbstractCraftingMachineBlockEntity` 注册“MI 风格机器”——内部 API 不稳定，且需要大量资源/模型/GUI；
- 反射 `MIBlock`/`MIItem`/`MIRegistries` 的内部注册表；
- 直接改 `MachineRecipe` 共享对象；
- 依赖 `OverdriveComponent` 的私有逻辑。

### 4.3 能力注册入口

#### 4.3.1 Fabric 1.19.2 / 1.20.1

```java
// 方块/物品/BE 用标准 Fabric API 注册
EnergyApi.SIDED.registerForBlockEntities(
        (be, side) -> be instanceof MyEuBlockEntity eu ? eu.storage() : null,
        MY_BE_TYPE);
```

- 物品源/流体源的 `ItemStorage.SIDED`/`FluidStorage.SIDED` 不需要我们再注册（本体已注册）。
- 如果要做 EU 物品（电池/便携能源），需要 `EnergyApi.ITEM`，可选。

#### 4.3.2 NeoForge 1.20.6 / 1.21.1

```java
@SubscribeEvent
public static void registerCapabilities(RegisterCapabilitiesEvent event) {
    event.registerBlockEntity(EnergyApi.SIDED, MY_BE_TYPE.get(),
            (be, side) -> ((MyEuBlockEntity) be).storage());
}
```

- `EnergyApi.SIDED` 是 `BlockCapability<MIEnergyStorage, Direction>`，可以直接在标准 NeoForge 事件里注册。
- `MICapabilities.onEvent(...)` 是 MI 内部的延迟注册队列；不推荐依赖，除非确认调用顺序在 MI 初始化之前。
- 物品/流体 capability 由本体注册；MI 管道会直接使用。

### 4.4 初始化顺序

**Fabric 1.20.1：**

1. 注册 block/item/BE；
2. 注册 `EnergyApi.SIDED`；
3. 如果做加速升级，在 mod 初始化阶段调用 `UpgradeComponent.registerUpgrade(...)`（`UpgradeComponent` 的静态 map 在类加载时建立；之后注册仍然有效）；
4. 不要在世界加载后才注册升级（机器 GUI 可能已经缓存）。

**NeoForge 1.21.1：**

1. 注册 block/item/BE（`DeferredRegister`）；
2. `RegisterCapabilitiesEvent` 里注册 `EnergyApi.SIDED`；
3. 加速升级不需要 Java 注册：把 `data_maps/item/machine_upgrades.json` 放进 jar 的 `data/<modid>/` 下；
4. 确保 data map 的 item ID 与注册的物品 ID 一致。

---

## 5. 联动方案草案

### 5.1 功能总表

| # | 名称 | 类型 | 阶段 | 说明 |
|---|---|---|---|---|
| 1 | 无限物品/流体接入 | 无代码 | 已有 | MI 管道已能抽取本体无限源；只需配置/文档/测试 |
| 2 | 无限 EU 源 `infinite_mi_eu` | 方块 | MVP | 实现 `MIEnergyStorage.NoInsert` + `EnergyApi.SIDED` |
| 3 | EU 接入塔 `mi_eu_beacon` | 方块 | 二期 | 只收，写入 owner 网格缓冲 |
| 4 | EU 配电塔 `mi_eu_anchor` | 方块 | 二期 | 只发，从 owner 网格缓冲抽取 |
| 5 | 加速升级 `mi_accelerator_upgrade` | 物品 | MVP | 1.20.1 静态注册；1.21.x 数据包 map |
| 6 | 产出倍率核心 `mi_output_core` | 物品+mixin | 三期/可选 | 不推荐；需要 mixin `CrafterComponent` |
| 7 | 管道吞吐升级 `mi_pipe_upgrade` | 物品 | QoL（仅 1.21.x） | `ITEM_PIPE_UPGRADES` 数据包 map |
| 8 | 无限蒸汽/油气/核冷却 | 无代码/配置 | 已有 | 本体流体源可输出任意流体，MI 管道可抽 |
| 9 | 多方块供料/能源输入 | 无代码 | 已有 | MI hatch 接受标准物品/流体/EU |

### 5.2 无限 EU 源 `infinite_mi_eu`

**目标**：一个方块，向相邻 MI 电缆/能源仓提供可配置的无限 EU。

**实现（Fabric 1.19.2/1.20.1）：**

```java
public class InfiniteEuStorage implements MIEnergyStorage.NoInsert {
    private final long euPerTick;

    public InfiniteEuStorage(long euPerTick) {
        this.euPerTick = euPerTick;
    }

    @Override
    public boolean canConnect(CableTier cableTier) {
        // 允许配置的 tier 及更高 tier；也可以全部允许
        return cableTier.getEu() >= MIN_TIER.getEu();
    }

    @Override
    public long extract(long maxAmount, TransactionContext transaction) {
        return Math.min(maxAmount, euPerTick);
    }

    @Override
    public long getAmount() {
        return Long.MAX_VALUE;
    }

    @Override
    public long getCapacity() {
        return Long.MAX_VALUE;
    }
}
```

注册：

```java
EnergyApi.SIDED.registerForBlockEntities(
        (be, side) -> be instanceof InfiniteEuBlockEntity eu ? eu.storage() : null,
        INFINITE_EU_BE);
```

**实现（NeoForge 1.20.6/1.21.1）：**

```java
public class InfiniteEuStorage implements MIEnergyStorage.NoInsert {
    private final long euPerTick;

    @Override
    public boolean canConnect(CableTier cableTier) {
        return cableTier.getEu() >= MIN_TIER.getEu();
    }

    @Override
    public long extract(long maxAmount, boolean simulate) {
        return Math.min(maxAmount, euPerTick);
    }

    @Override
    public long getAmount() {
        return Long.MAX_VALUE;
    }

    @Override
    public long getCapacity() {
        return Long.MAX_VALUE;
    }
}
```

注册：

```java
event.registerBlockEntity(EnergyApi.SIDED, INFINITE_EU_BE.get(),
        (be, side) -> ((InfiniteEuBlockEntity) be).storage());
```

**配置草案：**

```toml
[infinite_mi_eu]
    enable = true
    defaultEuPerTick = 32          # LV
    maxEuPerTick = 8192            # EV；服务器硬上限
    minCableTier = "lv"            # 低于该 tier 的电缆不连接
    allowActivePush = false        # 是否每 tick 主动推给相邻机器
    activePushRate = 32            # 主动推送速率
    dimensionBlacklist = []
```

**行为：**

- 被动模式：电缆网络来抽，尊重电缆 tier；
- 主动模式：每 tick 向相邻 `MIEnergyStorage` `insert/receive` 配置速率；用于没有电缆的场景；
- 默认只开放 LV，避免一装就跳过整条电力进度；
- tooltip 显示“实际受电缆 tier 限制”。

**风险：**

- 电缆 tier 是硬上限（LV 256 EU/t）；
- 主动推送可能绕过电缆 tier，造成机器超压/超流；默认关闭；
- 高 tier 无限源（EV/Superconductor）会直接跳过 MI 的发电/电缆进度，默认关闭。

### 5.3 无线 EU 接入塔/配电塔

**设计：**

- `mi_eu_beacon`（接入塔）：`MIEnergyStorage.NoExtract`，只接受电缆网络插入；把电写入 owner 网格缓冲。
- `mi_eu_anchor`（配电塔）：`MIEnergyStorage.NoInsert`，只允许电缆网络抽取；从 owner 网格缓冲取电。
- 两座塔都接到各自位置的 MI 电缆网；**不需要扫描机器**，因为电缆网络会向接入塔插入、从配电塔抽取。
- owner 网格用 `SavedData` 保存：`owner UUID -> buffer, beacon/anchor endpoints`。
- 可选范围：限制 beacon 与 anchor 的最大距离，或同维度无限距离。
- 跨维度：默认关闭；开启时按维度建立网格。

**为什么可行：**

- MI 电缆网络的 `tick()` 会对所有相邻 `MIEnergyStorage` 做 `extract` 和 `insert/receive`：
  - 接入塔实现 `NoExtract`，所以网络只会 `insert/receive` 给它；
  - 配电塔实现 `NoInsert`，所以网络只会 `extract` 它。
- 因此两座塔天然就是“无线电网的两端”，不需要自定义无线能源仓，也不需要改 `ElectricityNetwork`。

**配置草案：**

```toml
[mi_wireless]
    enable = false
    beaconRange = 256              # 0 = 同维度无限
    anchorRange = 32
    maxAnchorsPerBeacon = 8
    gridBuffer = 1000000           # EU
    lossPercent = 0
    allowCrossDimension = false
    defaultCableTier = "mv"
    maxTransferPerTick = 1024
```

**风险：**

- 接入塔/配电塔所在的电缆网络必须加载；跨区块需要 chunk load。
- 电缆 tier 仍然限制吞吐；配电塔的 tier 必须与目标电缆匹配。
- owner/队伍：简单用放置者 UUID；FTB Teams/Argonauts 可选集成。
- 网格缓冲不是储能系统，只是路由缓冲；不复制、不长期囤电。

### 5.4 加速升级 `mi_accelerator_upgrade`

**目标**：一个可安装到 MI 电力机器的升级物品，提高机器最大 EU/t，从而加速配方。

**1.20.1 Fabric：**

```java
public static final Item ACCELERATOR_UPGRADE = new Item(new Item.Properties());

// mod 初始化
UpgradeComponent.registerUpgrade(ACCELERATOR_UPGRADE, 100_000L);
```

- 玩家右键机器安装；同种物品可叠加；
- `getAddMaxEUPerTick = count * 100_000`；
- 只影响有 `UpgradeComponent` 的机器（电力单方块/电力多方块）；
- 蒸汽机器无效；
- 建议 `extraEu` 配置上限 1,000,000，避免 1.20.1 的 int 强转溢出。

**1.21.x NeoForge：**

物品仍用标准 `DeferredRegister.Items` 注册；升级值放在数据包：

```text
src/main/resources/data/infwhat_mi/data_maps/item/machine_upgrades.json
```

```json
{
  "values": {
    "infwhat_mi:accelerator_upgrade": {
      "extraMaxEu": 100000
    }
  }
}
```

- `extraMaxEu` 是 int（最大 2,147,483,647）；
- 不需要 Java 注册；
- 玩家右键机器安装，逻辑与 MI 自带升级一致。

**配置草案：**

```toml
[mi_accelerator]
    enable = true
    extraEu = 100000               # 每件升级提供的额外 EU/t
    maxExtraEu = 1000000           # 服务器硬上限
    allowOnMultiblock = true
    machineBlacklist = []
```

**平衡：**

- MI 自带 Quantum Upgrade 已经是 999,999,999 extra EU/t；如果我们的升级比它便宜，会直接跳过 MI 的升级进度。
- 建议默认 `extraEu` 不要超过 Quantum（例如 100,000），并把它做成“可配置/可关闭”的服务器工具；
- 或者不做加速升级，只做无限 EU，靠玩家自己造 MI 升级。
- Tooltip 必须提示：需要匹配的电缆 tier 和足够的发电，否则机器仍然跑不满。

**产出倍率：**

- 不做。见 §3.3.4。

### 5.5 管道吞吐升级（仅 1.21.x，可选）

MI 1.21.x 有 `ITEM_PIPE_UPGRADES` 数据包 map：

```java
public record ItemPipeUpgrade(int maxExtractedItems) {}
```

路径：

```text
data/<namespace>/data_maps/item/item_pipe_upgrades.json
```

示例：

```json
{
  "values": {
    "infwhat_mi:pipe_upgrade": {
      "maxExtractedItems": 4096
    }
  }
}
```

- 只影响物品管道；
- 1.20.1 没有对应系统，不能做；
- 对“无限物品源 + MI 管道”有实际价值（默认管道吞吐有限）；
- 可选 QoL，不影响 MVP。

### 5.6 无限蒸汽/油气/核冷却（无代码）

Infinity What 的流体源可以输出任意流体；MI 的蒸汽机器、石油蒸馏、核反应堆冷却都接受标准流体管道/hatch。

需要做的只是：

- 在文档/配置里列出 MI 常用流体 ID（蒸汽、氧气、润滑油、冷却液等）；
- 确认流体 ID/标签与 MI 版本一致；
- 测试 MI 流体管道从 Infinity What 流体源抽取的速率；
- 不需要新方块。

### 5.7 多方块供料/能源输入（无代码）

- MI 多方块的 item/fluid hatch 接受标准 `IItemHandler`/`IFluidHandler`（NeoForge）或 `ItemStorage`/`FluidStorage`（Fabric）；
- energy hatch 接受 `MIEnergyStorage`，可以通过 MI 电缆连接无限 EU 源；
- 因此“无限源 → 管道 → 多方块 hatch”完全可用；
- 不需要自定义多方块，也不需要“零件总厂”。

---

## 6. 工程结构与构建

### 6.1 目录结构

```text
addons/Modern Industrialization/
├─ Fabric/
│  ├─ 1.20.1/                    # P0/P1：Fabric + Team Reborn Energy
│  ├─ 1.19.2/                    # P2：Fabric
│  └─ 1.18.2/                    # P3：旧 EnergyExtractable/Insertable API
└─ NeoForge/
   ├─ 1.20.6/                    # P2：NeoForge + GrandPower 2.0.0
   └─ 1.21.1/                    # P0：NeoForge + GrandPower 3.0.0
```

- 1.20.1 与 1.19.2 可以共用大部分 Fabric 代码（`MIEnergyStorage` 相同），只做版本/映射差异；
- 1.18.2 需要单独能源适配层；
- 1.20.6 与 1.21.1 可以共用大部分 NeoForge 代码（`MIEnergyStorage`/GrandPower 同构），只做 MC/映射差异；
- Fabric 与 NeoForge 不能共用二进制，只能共用设计/语言/贴图。

### 6.2 mod 信息

- mod id：`infwhat_mi`
- 依赖：`infwhat`（必需）、`modern_industrialization`（必需）
- 版本区间：
  - Fabric 1.20.1：`modern_industrialization` 任意 1.20.1 版本；建议 `>=0.8.0`（以实际 release 为准）
  - NeoForge 1.21.1：`modern_industrialization` 1.21.x；`grandpower [3.0.0,4)`（由 MI jarJar 提供）
- 许可：本体与 MI 都是 MIT/自有；附属可闭源，保留 MIT 声明。

### 6.3 Fabric 构建

```gradle
repositories {
    maven { url "https://www.cursemaven.com"; content { includeGroup "curse.maven" } }
    maven { url "https://maven.fabricmc.net/" }
}

dependencies {
    modImplementation "net.fabricmc:fabric-loader:0.15.7"
    modImplementation "net.fabricmc.fabric-api:fabric-api:0.87.0+1.20.1"
    modImplementation "curse.maven:modern-industrialization-405388:<fileId>"
    // MI 1.20.1 依赖 Team Reborn Energy 3.0.0；MI 已 include，但编译需要
    modApi "teamreborn:energy:3.0.0"
}
```

`fabric.mod.json`：

```json
{
  "depends": {
    "fabricloader": ">=0.15.7",
    "fabric": ">=0.87.0",
    "minecraft": "1.20.1",
    "team_reborn_energy": ">=3.0.0",
    "modern_industrialization": "*",
    "infwhat": ">=2.2.0"
  }
}
```

### 6.4 NeoForge 构建

```gradle
repositories {
    maven { url "https://www.cursemaven.com"; content { includeGroup "curse.maven" } }
    maven {
        url "https://modmaven.dev"
        content { includeGroup "dev.technici4n" }
    }
}

dependencies {
    implementation "curse.maven:modern-industrialization-405388:<fileId>"
    // 编译 MIEnergyStorage 需要 GrandPower 的类型；运行时由 MI jarJar 提供
    compileOnly "dev.technici4n:GrandPower:3.0.0"
}
```

`neoforge.mods.toml`：

```toml
[[dependencies.infwhat_mi]]
modId = "modern_industrialization"
type = "required"
versionRange = "[1.21,)"
ordering = "AFTER"
side = "BOTH"

[[dependencies.infwhat_mi]]
modId = "infwhat"
type = "required"
versionRange = "[2.2.0,)"
ordering = "AFTER"
side = "BOTH"
```

- `guideme` 是 MI 1.21.x 的必需依赖；玩家装 MI 时会一并装，附属不需要硬声明，但如果要做 guidebook 页面则需要。
- GrandPower 由 MI jarJar 嵌入，玩家不需要单独安装；附属编译期需要 `dev.technici4n:GrandPower`。

### 6.5 数据包路径

1.21.x 加速升级：

```text
src/main/resources/data/infwhat_mi/data_maps/item/machine_upgrades.json
```

1.21.x 管道升级（可选）：

```text
src/main/resources/data/infwhat_mi/data_maps/item/item_pipe_upgrades.json
```

1.20.1 加速升级不需要数据包；在 Java 初始化里 `UpgradeComponent.registerUpgrade`。

### 6.6 产物命名

```text
infwhat-mi-1.20.1-fabric-1.0.0.jar
infwhat-mi-1.19.2-fabric-1.0.0.jar
infwhat-mi-1.18.2-fabric-1.0.0.jar
infwhat-mi-1.20.6-neoforge-1.0.0.jar
infwhat-mi-1.21.1-neoforge-1.0.0.jar
```

附属版本从 `1.0.0` 起，本体保持 `2.2.0` 不变。

---

## 7. 风险清单

### 7.1 API 稳定性

- MI 1.21.x 是 NeoForge 大改版：GrandPower、数据包 map、`MachineBlockEntity`/`MachineComponent` 都变了；
- MI 的官方扩展路径是 KubeJS/数据包，Java 内部类没有稳定性承诺；
- 1.20.1 与 1.21.1 的升级注册方式完全不同（静态 map vs 数据包 map）；
- 1.18.2 的能源 API 是另一套（`EnergyExtractable`/`EnergyInsertable`/`EnergyMoveable`）；
- 建议每个 MC 版本锁定一个 MI release，并在 `mods.toml`/`fabric.mod.json` 写精确区间。

### 7.2 能源兼容

- **默认 `bidirectionalEnergyCompat=false`**：不要假设外部 FE/TR/GrandPower 能量仓能被 MI 电缆抽取；必须实现 `MIEnergyStorage`。
- 如果用户开启 `bidirectionalEnergyCompat=true`，我们的 `MIEnergyStorage` 仍然优先，不会被兼容层覆盖。
- 1.20.1 的 `Team Reborn Energy` 与 1.21.x 的 `GrandPower` 是两套 API，不能共用代码。

### 7.3 数值/溢出

- 1.20.1 `getRecipeMaxEu` 有 int 强转，extra EU/t 过大可能溢出；建议上限 1,000,000。
- 1.21.x `MachineUpgrade.extraMaxEu` 是 int，最大 2,147,483,647；`count * extra` 是 long，不会溢出，但机器 EU/t 可能超过电缆/发电能力。
- 无限 EU 源的 `extract` 如果没有 per-tick 限速，可能被电缆网络在一次 tick 内多次调用；建议用配置速率 + 网络 maxAmount 双重限流。

### 7.4 平衡

- 无限 EU 源直接跳过 MI 的发电/电缆进度；默认只开 LV，高 tier 需配置。
- 加速升级叠加 Quantum Upgrade 会让机器 1 tick 完成配方；默认 `extraEu` 不宜超过 100,000，且服务器可关闭。
- 无限 EU + 加速升级 + 无限物品/流体 = 整条 MI 进度被跳过；这是“轮椅”定位，必须默认保守。
- MI 的 Quantum Upgrade 已经是官方“接近无限”，我们的加速升级要有明确差异化，否则不如不做。

### 7.5 物品/流体兼容

- 已验证 Fabric 1.18.2/1.19.2/1.20.1 与 NeoForge 1.20.6/1.21.1 的 capability 路径；
- 仍需进游戏实测 MI 管道每 tick 抽取次数、无限源的每面速率、流体桶/管道吞吐；
- 如果 MI 管道对 `IItemHandler` 的 `extractItem` 调用次数有限，实际吞吐可能低于预期；这不是代码 bug，是管道设计。

### 7.6 其它

- MI 1.20.1 是 Fabric，Infinity What NeoForge 1.20.1 无法配对；不要做“1.20.1 NeoForge MI 附属”。
- MI 1.20.6 是过渡版本，受众/整合包少于 1.20.1/1.21.1，P2。
- MI 1.18.2/1.19.2 受众较少，P2/P3。
- MI 的 MIT 许可对附属友好；但仍建议保留 NOTICE。
- MI 的 KubeJS 集成是“实验性”的（官方文档明确说可能变化）；如果随 jar 附带 KubeJS 脚本，要锁 MI 版本。

---

## 8. 推荐实施顺序

### 阶段 0：确认“零代码兼容”

1. 在 1.20.1 Fabric 实例里放 Infinity What 物品/流体源 + MI 物品/流体管道；
2. 确认管道能从无限源抽取；
3. 在 1.21.1 NeoForge 实例重复；
4. 记录实际吞吐/每 tick 抽取量，写入测试报告。

### 阶段 1：1.21.1 NeoForge MVP

1. 建 `addons/Modern Industrialization/NeoForge/1.21.1`；
2. 无限 EU 源：`MIEnergyStorage.NoInsert` + `EnergyApi.SIDED`；
3. 加速升级：物品 + `data_maps/item/machine_upgrades.json`；
4. 测试 LV/MV/HV/EV/Superconductor 电缆、机器能源仓、存档/重载；
5. 确认 `grandpower` 编译依赖与 MI jarJar 运行时。

### 阶段 2：1.20.1 Fabric MVP

1. 建 `addons/Modern Industrialization/Fabric/1.20.1`；
2. 无限 EU 源：`MIEnergyStorage.NoInsert` + `EnergyApi.SIDED`；
3. 加速升级：`UpgradeComponent.registerUpgrade`；
4. 测试 Team Reborn Energy 3.0.0、Fabric API 0.87.0；
5. 注意 1.20.1 int 溢出，限制 extra EU。

### 阶段 3：无线 EU 塔（可选）

1. beacon/anchor + owner `SavedData`；
2. 接到 MI 电缆网，测试跨区块/跨维度；
3. 默认关闭，配置开启；
4. 与无限 EU 源共用网格/配置。

### 阶段 4：1.20.6 / 1.19.2 移植

1. 1.20.6：NeoForge + GrandPower 2.0.0，复用 1.21.1 代码；
2. 1.19.2：Fabric + `MIEnergyStorage`，复用 1.20.1 代码；
3. 只做无限 EU + 加速升级；无线塔可选。

### 阶段 5：1.18.2（可选）

1. 旧 `EnergyExtractable`/`EnergyInsertable`/`EnergyMoveable` 适配；
2. 如果没有明确需求，跳过。

### 阶段 6：可选模块

1. 管道吞吐升级（仅 1.21.x 数据包 map）；
2. 产出倍率核心（mixin，风险高，默认不做）；
3. GuideME 指南页/REI 信息（可选）。

---

## 9. 测试清单

### 9.1 物品/流体（零代码）

- [ ] 1.20.1 Fabric：MI 物品管道从 Infinity What 物品源抽取；
- [ ] 1.20.1 Fabric：MI 流体管道从 Infinity What 流体源抽取；
- [ ] 1.21.1 NeoForge：同上（`IItemHandler`/`IFluidHandler`）；
- [ ] 目标满时停止抽取，不吞不复制；
- [ ] 无限源每面速率配置生效；
- [ ] 流体蒸汽/氧气/润滑油能进入 MI 机器/hatch；
- [ ] 20 台机器并排时的 TPS。

### 9.2 无限 EU 源

- [ ] LV 电缆：源输出不超过 256 EU/t；
- [ ] MV/HV/EV/Superconductor 电缆：逐级验证；
- [ ] 接 MI 能源仓/机器，机器正常跑；
- [ ] 主动推送模式（如果实现）不绕过 tier；
- [ ] 区块卸载/重载后配置保留；
- [ ] 专用服务器多人使用；
- [ ] 与 MI 自带的 Creative Storage Unit 行为对比。

### 9.3 无线 EU 塔

- [ ] beacon 只收、anchor 只发；
- [ ] 同一 owner 的两条电缆网之间传输；
- [ ] 不同 owner 隔离；
- [ ] 距离限制/跨维度开关；
- [ ] 区块卸载/重载；
- [ ] 缓冲不复制、不长期囤电；
- [ ] 电缆 tier 限制吞吐。

### 9.4 加速升级

- [ ] 1.20.1：右键安装/叠加/拆卸；
- [ ] 1.21.1：数据包 map 生效；
- [ ] 单件/多件叠加的 EU/t；
- [ ] 机器 1 tick 完成配方；
- [ ] 蒸汽机器不受影响；
- [ ] 电力多方块生效；
- [ ] 1.20.1 大数值不溢出；
- [ ] 机器/区块存档重载后升级保留；
- [ ] 服务器上限/黑名单生效。

### 9.5 多方块/管道

- [ ] MI 多方块 item/fluid hatch 接收无限源；
- [ ] energy hatch 接收无限 EU；
- [ ] 管道吞吐升级（如果做）生效；
- [ ] 目标满/结构未成型时不报错。

---

## 10. 源码索引

以下路径相对于 `local/references/modern_industrialization/mi-src/`。

### 10.1 MI 1.20.1（Fabric）

```text
mi-1.20.1/
├─ gradle.properties                               # MC 1.20.1 / Fabric 0.15.7 / Team Reborn Energy 3.0.0
├─ src/main/resources/fabric.mod.json              # mod id modern_industrialization / MIT
├─ src/main/java/aztech/modern_industrialization/
│  ├─ MIBlock.java
│  ├─ MIItem.java
│  ├─ MIBlockEntityTypes.java
│  ├─ MIConfig.java
│  ├─ api/energy/MIEnergyStorage.java
│  ├─ api/energy/EnergyApi.java
│  ├─ api/energy/CableTier.java
│  ├─ blocks/creativestorageunit/CreativeStorageUnitBlockEntity.java
│  ├─ machines/components/CrafterComponent.java
│  ├─ machines/components/UpgradeComponent.java
│  ├─ machines/components/OverclockComponent.java
│  ├─ machines/components/EnergyComponent.java
│  ├─ machines/helper/EnergyHelper.java
│  ├─ machines/recipe/MachineRecipe.java
│  ├─ machines/recipe/MachineRecipeType.java
│  ├─ machines/blockentities/AbstractCraftingMachineBlockEntity.java
│  ├─ machines/blockentities/ElectricCraftingMachineBlockEntity.java
│  ├─ machines/blockentities/multiblocks/AbstractCraftingMultiblockBlockEntity.java
│  ├─ machines/init/MachineTier.java
│  ├─ pipes/electricity/ElectricityNetwork.java
│  ├─ pipes/electricity/ElectricityNetworkNode.java
│  ├─ pipes/item/ItemNetwork.java
│  ├─ pipes/fluid/FluidNetwork.java
│  └─ pipes/fluid/FluidNetworkNode.java
└─ docs/
   ├─ ADDING_MACHINES.md
   ├─ ADDING_RECIPES.md
   └─ ADDING_CABLE_TIERS.md
```

> 1.20.1 的 docs 没有 `ADDING_HATCHES.md`；hatch 注册文档是 1.21.x 才加的。

### 10.2 MI 1.21.x（NeoForge）

```text
mi-1.21.x/
├─ gradle.properties                               # MC 1.21.1 / NeoForge 21.1.238 / GrandPower 3.0.0
├─ src/main/java/aztech/modern_industrialization/
│  ├─ MI.java
│  ├─ MIBlock.java
│  ├─ MIItem.java
│  ├─ MIRegistries.java
│  ├─ MICapabilities.java
│  ├─ api/energy/MIEnergyStorage.java
│  ├─ api/energy/EnergyApi.java
│  ├─ api/energy/CableTier.java
│  ├─ api/datamaps/MIDataMaps.java
│  ├─ api/datamaps/MachineUpgrade.java
│  ├─ api/datamaps/ItemPipeUpgrade.java
│  ├─ blocks/creativestorageunit/CreativeStorageUnitBlockEntity.java
│  ├─ machines/components/CrafterComponent.java
│  ├─ machines/components/UpgradeComponent.java
│  ├─ machines/components/OverclockComponent.java
│  ├─ machines/components/OverdriveComponent.java
│  ├─ machines/recipe/MachineRecipe.java
│  ├─ machines/blockentities/ElectricCraftingMachineBlockEntity.java
│  ├─ machines/blockentities/multiblocks/AbstractCraftingMultiblockBlockEntity.java
│  ├─ machines/init/MachineDefinition.java
│  ├─ machines/init/MachineTier.java
│  ├─ pipes/electricity/ElectricityNetwork.java
│  ├─ pipes/item/ItemNetwork.java
│  └─ pipes/fluid/FluidNetwork.java
├─ src/generated/resources/data/modern_industrialization/data_maps/item/
│  ├─ machine_upgrades.json
│  ├─ item_pipe_upgrades.json
│  └─ item_tooltips.json
└─ docs/
   ├─ ADDING_MACHINES.md
   ├─ ADDING_RECIPES.md
   ├─ ADDING_CABLE_TIERS.md
   └─ ADDING_HATCHES.md
```

### 10.3 MI 1.20.6（NeoForge）

```text
mi-1.20.x/
├─ gradle.properties                               # MC 1.20.6 / NeoForge 20.6.115 / GrandPower 2.0.0
└─ src/main/java/aztech/modern_industrialization/
   ├─ api/energy/MIEnergyStorage.java
   ├─ api/energy/EnergyApi.java
   ├─ api/energy/CableTier.java
   └─ ...
```

### 10.4 MI 1.19.2 / 1.18.2

```text
mi-1.19/
└─ src/main/java/aztech/modern_industrialization/api/energy/
   ├─ MIEnergyStorage.java       # 与 1.20.1 同构
   └─ ...

mi-1.18/
└─ src/main/java/aztech/modern_industrialization/api/energy/
   ├─ EnergyApi.java
   ├─ EnergyExtractable.java
   ├─ EnergyInsertable.java
   └─ EnergyMoveable.java        # 旧 API，无 MIEnergyStorage
```

### 10.5 Infinity What 能力暴露

```text
core/Fabric Ver/1.20.1/src/main/java/com/bandybus/infwhat/block/entity/
├─ ModBlockEntities.java          # ItemStorage.SIDED / FluidStorage.SIDED 注册
├─ InfItemGeneratorBlockEntity.java
└─ InfFluidGeneratorBlockEntity.java

core/NeoForge Ver/1.21.1/src/main/java/com/bandybus/infwhat/block/entity/
├─ ModBlockEntities.java          # Capabilities.ItemHandler / FluidHandler 注册
├─ InfItemGeneratorBlockEntity.java
└─ InfFluidGeneratorBlockEntity.java
```

---

## 11. 与 GT 方案的关系

| 项目 | GT 附属 | MI 附属 |
|---|---|---|
| 主目标 | 无限 EU、无线电网、加速核心、零件总厂 | 无限 EU、无线 EU、加速升级；物品/流体已兼容 |
| 加载器 | 1.20.1 Forge、1.21.1 NeoForge | 1.20.1 Fabric、1.21.1 NeoForge |
| 能量 API | GT `IEnergyContainer` | MI `MIEnergyStorage`（Fabric TR Energy / NeoForge GrandPower） |
| 机器加速 | 盖板 + `RecipeLogic.setProgressDelta`；产出需 mixin | 官方升级物品；产出需 mixin |
| 多方块 | 需要注册 GT 多方块 | 不需要；MI 多方块用标准 hatch |
| 维护/污染 | 有 | 无 |
| 并行 | 有（但难） | 无 |
| 主要风险 | GTM 8.0 重构、产出 mixin | MI 1.21 重构、KubeJS-first API、数值溢出 |

**复用建议：**

- 无线电网的 **概念**（owner 网格、beacon/anchor、缓冲、限流）可以复用；
- **代码不能复用**：GT 的 `IEnergyContainer`/`EnergyNet` 与 MI 的 `MIEnergyStorage`/`ElectricityNetwork` 完全不同；
- 1.21.1 的 GT 附属与 MI 附属都是 NeoForge，可以共用 UI/网络/配置框架，但能量/机器适配层分开；
- 1.20.1 的 GT 附属是 Forge，MI 附属是 Fabric，连加载器都不同，完全独立。

---

## 12. 未决问题

1. **MI 1.20.1 的具体 release 版本号与 CurseMaven fileId**：源码分支 `mod_version=0.0.0-SNAPSHOT`，需要按实际 release 锁定。
2. **MI 1.21.1 的 GrandPower 编译坐标**：`dev.technici4n:GrandPower:3.0.0` 来自 `modmaven.dev`；需确认 addon 构建时能解析，且运行时由 MI jarJar 提供。
3. **MI 是否发布到公开 Maven**：`publishing` 指向 `modmaven.dev/artifactory/local-releases/`（需要凭据）；如果可公开读取，坐标可能是 `aztech:Modern-Industrialization`，需实际验证。否则统一用 CurseMaven/本地 jar。
4. **1.20.1 加速升级的安全上限**：需要实测 `getRecipeMaxEu` 的 int 溢出边界，确定配置上限。
5. **产出倍率是否值得做**：需要 mixin `CrafterComponent`，且无法可靠识别“我们的核心”；建议不做。
6. **无线塔的 owner/队伍**：是否接入 FTB Teams/Argonauts，还是只做放置者 UUID。
7. **跨维度无线**：是否允许，以及网格 SavedData 的存储位置。
8. **1.18.2 是否支持**：旧能源 API 需要独立适配层，受众少，建议 P3 或不做。
9. **1.16/1.17**：MI 有分支，但本次未研究；不建议。
10. **KubeJS 脚本的随包分发**：如果要做新 MI 机器/配方，是否随 jar 带 KubeJS 脚本，还是只写文档让整合包作者自己加。

---

## 13. 结语

MI 联动和 GT 联动最大的不同：

- **GT 的重点是“造一套 GT 风格的机器/能量层”**；
- **MI 的重点是“补 MI 缺的那一块 EU”**，因为物品/流体已经被标准 capability 打通了。

因此 MI 附属可以做得非常薄：

1. 一个无限 EU 源方块；
2. 一个加速升级物品（可选）；
3. 两座无线 EU 塔（可选）；
4. 物品/流体/多方块只做验证和文档，不写代码。

推荐 MVP：

- **1.21.1 NeoForge**：无限 EU 源 + 数据包加速升级；
- **1.20.1 Fabric**：无限 EU 源 + 静态加速升级；
- 无线塔和管道升级作为二期/QoL；
- 产出倍率不做。

这样既满足“MI 联动真的需要”的核心诉求，又避免为了一个已经被标准 capability 覆盖的物品/流体功能重复造轮子。



