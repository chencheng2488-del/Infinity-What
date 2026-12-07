# Infinity What × Modern Industrialization（MI）附属方案

> 日期：2026-11-18
> 状态：方案设计（未开工）
> 目标：做一个“狠狠加轮椅”的 MI 附属。MI 的资源供应已经被本体的无限物品/流体解决，所以本方案**不重复做资源**，只做：能量、结构、tier、条件、概率、热量/爆炸、读条、物流吞吐。
> 加速核心以**硬加速**为主：Mixin 直接改 `recipeEnergy`/`usedEnergy`，可 1 tick 完成、可免电；MI 官方升级只作为兼容模式。
> 内容量：**5 个 MVP + 5 个二期 + 2 个 QoL，共 12 项**；允许 Mixin，失败软降级。

---

## 1. 定位与原则

- 附属只依赖 MI 与 Infinity What 本体，本体不感知 MI。
- **不做“无限物品/流体能解决的事”**：
  - 无限蒸汽、水、油、核燃料、冷却液、矿石、机器输入；
  - 新的无限物品/流体源；
  - 核反应堆/聚变反应堆的燃料供应。
  - 这些由本体的无限物品/流体发生器 + MI 管道/hatch 直接解决，再做就是重复造轮子。
- **只做 MI 真正恶心人的部分**：
  - 多方块结构搭建；
  - casing/tier/hatch 限制；
  - 配方条件（维度/生物群系/相邻方块）；
  - 概率产出；
  - 核电热量/爆炸/效率；
  - 机器速度；
  - 电缆/管道布线。
- **允许 Mixin**：能 Mixin 就 Mixin，优先硬改运行时；失败时软降级（核心不生效，但物品/方块正常）。
- 每个功能独立开关；单人/管理员默认可以“狠狠开”，专用服务器由配置限制。
- 不改 MI 的配方注册表、世界生成、机器注册；只劫持“运行时”。

---

## 2. 功能总表

| # | 名称 | 类型 | 解决的痛点 | 轮椅分类 | 阶段 |
|---|---|---|---|---|---|
| 1 | 无限 EU 源 `infinite_eu_source` | 方块 | 发电链、电缆 tier | 资源无限 + 风险免疫 | MVP |
| 2 | EU 接入塔/配电塔 `eu_beacon` / `eu_anchor` | 方块 | 拉线、变压器、跨区域供电 | 自动化代劳 | MVP |
| 3 | 加速核心 `overclock_core` | 物品 | 机器太慢、电不够、电缆限制 | 时间压缩 + 条件豁免 | MVP |
| 4 | 产出核心 `output_core` | 物品/全局 | 产出少、概率产物看脸 | 结果确定化 + 时间压缩 | MVP |
| 5 | 结构建造器 `structure_builder` | 物品 | 多方块搭半天、摆错 hatch | 自动化代劳 | MVP |
| 6 | 条件豁免核心 `condition_core` | 物品/全局 | 维度/生物群系/相邻方块条件 | 条件豁免 | 二期 |
| 7 | Tier 解锁核心 `tier_unlock` | 物品/全局 | casing/tier/配方 EU 限制 | 条件豁免 | 二期 |
| 8 | 核电核心 `reactor_core` | 物品/全局 | 热量、爆炸、效率低 | 风险免疫 + 时间压缩 | 二期 |
| 9 | 创造能源仓 `creative_energy_hatch` | 方块/hatch | 多方块供能、电缆占地方 | 自动化代劳 | 二期（可选） |
| 10 | 通用机器核心 `universal_machine_core` | 物品 | 一台机器只能跑一种配方 | 自动化代劳 | 二期（实验性） |
| 11 | 无线物品/流体塔 `wireless_item_fluid` | 方块 | 管道布线 | 自动化代劳 | QoL |
| 12 | 输电塔扫描器/管道升级 `tower_scanner` / `pipe_upgrade` | 物品 | 查看无线状态、管道吞吐 | 操作简化 | QoL |

> 12 项中，1–5 是“真的会让人想砸电脑”的部分；6–8 是把 MI 的规则按在地上摩擦；9–12 是可选便利。

---

## 3. 各功能设计

### 3.1 无限 EU 源 `infinite_eu_source`（MVP）

- 一个方块，向相邻 MI 电缆/能源仓提供可配置的无限 EU。
- 实现 `MIEnergyStorage.NoInsert`，注册 `EnergyApi.SIDED`：
  - Fabric 1.19.2/1.20.1：`MIEnergyStorage extends EnergyStorage`，`extract(max, transaction)` 返回配置速率；
  - NeoForge 1.20.6/1.21.1：`MIEnergyStorage extends ILongEnergyStorage`，`extract(max, simulate)` 返回配置速率。
- GUI：EU/t、电缆 tier、六面开关、红石开关。
- 默认 LV 32 EU/t；高 tier 需显式开启；服务器可设上限。
- 电缆 tier 是硬上限：LV 256 EU/t、MV 1024、HV 8192、EV 65536、Superconductor 1.024B；tooltip 必须提示。
- 不实现“无限物品/流体”，那部分本体已有。

### 3.2 EU 接入塔/配电塔 `eu_beacon` / `eu_anchor`（MVP）

- 接入塔 `MIEnergyStorage.NoExtract`（只收）：电缆网络把电插入塔内缓冲。
- 配电塔 `MIEnergyStorage.NoInsert`（只发）：电缆网络从塔内抽取。
- 两座塔分别接两条 MI 电缆网；中间用 owner 网格 `SavedData` 传输。
- 不需要扫描机器，不需要自定义无线能源仓，不需要改 `ElectricityNetwork`。
- 支持 owner/队伍隔离、距离限制、跨维度开关、缓冲上限、损耗。
- 无线电网只做路由和短缓冲，不复制、不长期囤电。

### 3.3 加速核心 `overclock_core`（MVP，硬加速优先）

- 一个可安装到 MI 机器的核心物品，右键机器安装/拆卸；机器位置记录在 `SavedData`，Mixin 读取标记。
- 也支持 `global=true` 的全局模式：不装核心，对所有 MI crafting 机器生效；默认 `false`，核心物品优先。
- **硬加速是默认模式**，不依赖 MI 升级槽、不依赖发电：
  - MI 的进度是 `recipeEnergy = eu * duration`，每 tick `usedEnergy += 实际消耗EU`，`usedEnergy == recipeEnergy` 完成。
  - 硬加速首选：Mixin `CrafterComponent.updateActiveRecipe`，在 `recipeEnergy = recipe.getTotalEu()` 之后把它除以 `speedMultiplier`；这样 `==` 判断仍然成立，进度条也变短。
  - 备选：Mixin `CrafterComponent.tickRecipe`，在 `usedEnergy += eu` 处额外推进，但必须 `usedEnergy = Math.min(usedEnergy + extra, recipeEnergy)`，不能简单乘，否则会跳过 `==` 条件导致配方永远不完成。
  - `instant=true`：直接把 `recipeEnergy` 设为 1（或完成时直接产出），做到 1 tick 一件。
  - `ignoreEnergy=true`：硬加速不要求机器有电，即使 `behavior.consumeEu(...)` 返回 0 也推进进度；这就是真正的“硬加速”。
- **软加速是兼容模式**（`mode="soft"`）：
  - 1.20.1 Fabric：`UpgradeComponent.registerUpgrade(item, extraEu)`；
  - 1.21.x NeoForge：数据包 `data/<namespace>/data_maps/item/machine_upgrades.json`；
  - 提高 `getMaxRecipeEu()`，总 EU 不变，需要电，受电缆 tier 限制。
- 默认：`mode="hard"`、`speedMultiplier=10`、`instant=false`、`ignoreEnergy=true`；专用服务器默认关闭。
- Tooltip 必须警告：硬加速会跳过动画/音效/部分结算；免电 + 产出倍率可能导致输出风暴；建议先小倍率测试并备份。
- 蒸汽机器：硬加速只改进度，不改变蒸汽消耗；如果 `ignoreEnergy=true`，蒸汽机器也会被硬推（按配置允许/黑名单）。
- 与 MI 自带 Quantum Upgrade 差异化：我们不是“更大数字”，而是**直接改进度/免电**，并且可配置、可关闭。

### 3.4 产出核心 `output_core`（MVP）

- 目标：配方完成时按倍率复制物品/流体产出，并强制概率产物必出。
- 落点：`CrafterComponent.putItemOutputs` / `putFluidOutputs`，在概率判定处强制通过，在写入前乘数量。
- 实现方式二选一：
  - **全局配置**：`outputMultiplier` + `forceChance`，对所有 MI crafting 机器生效（最简单，推荐 MVP）；
  - **核心物品**：右键机器安装，机器位置存 SavedData，Mixin 读取标记（更精细，二期）。
- 必须处理：
  - 物品、流体、概率产物分别处理；
  - 输出槽/管道容量不足时按原逻辑阻塞或丢弃，不额外复制；
  - 倍率上限（默认 4x，服务器可调）；
  - 与加速核心叠加时，防止一次输出溢出。
- 不做“输入倍率”，输入由本体无限物品/流体解决。

### 3.5 结构建造器 `structure_builder`（MVP）

- 一个物品，右键 MI 多方块控制器，自动放置结构方块。
- 1.21.x NeoForge：`MultiblockMachineBlockEntity.createShapeMatcher()` 是 public，`ShapeMatcher.buildMultiblock(Level)` 是 public；直接调用即可放置 `simpleMembers`。
- 1.20.1 Fabric：没有 `buildMultiblock`，读取 `getActiveShape().simpleMembers`，用 `ShapeMatcher.toWorldPos(...)` 计算世界坐标，按 `SimpleMember.getPreviewState()` 放置；hatch 位置跳过。
- 建造器只放结构方块，不自动放 hatch；hatch 仍由玩家放置（后续可加“hatch 自动补位”）。
- 配置：
  - `freeBuild=false`：从玩家背包扣对应方块；不够就停止并提示；
  - `freeBuild=true`：创造/管理员直接放置；
  - `replaceExisting=false`：不覆盖已有方块；
  - `blacklist`：聚变、核电、特殊多方块可排除。
- 可选“免结构核心”：Mixin `ShapeMatcher.matches()` 强制 true，控制器单方块成型；但 hatch 不会自动 link，风险高，放二期。

### 3.6 条件豁免核心 `condition_core`（二期）

- 目标：忽略 MI 配方的 `MachineProcessCondition`。
- 落点：`MachineRecipe.conditionsMatch(Context)`；Mixin 在 HEAD 直接返回 true，或只忽略指定条件类型。
- 覆盖：维度、生物群系、相邻方块、自定义条件。
- 配置：`ignoreConditions=true`、`ignoreDimension`、`ignoreBiome`、`ignoreAdjacentBlock`、`blacklist`。
- 这能让采石场、EBF 等不再卡条件；不是无限物品/流体能解决的。

### 3.7 Tier 解锁核心 `tier_unlock`（二期）

- 目标：让任意机器接受任意电缆 tier，并运行任意 EU/t 的配方。
- 落点：
  - `CasingComponent.canInsertEu(CableTier)`：Mixin 返回 true；
  - `CasingComponent.getEuCapacity()`：Mixin 返回高值（如 `Integer.MAX_VALUE`）；
  - `CrafterComponent.banRecipe(recipe)`：Mixin 返回 false，或把 `getMaxRecipeEu()` 拉到 `Integer.MAX_VALUE`。
- 配置：
  - `unlockAllTiers=true`；
  - `maxRecipeEu=2147483647`；
  - `blacklist`。
- 1.20.1 的 `getRecipeMaxEu` 有 int 强转，必须限制上限，避免负数/死循环。
- 与无限 EU 源组合后，LV 机器也能跑聚变配方；这就是“狠狠加轮椅”的核心之一。

### 3.8 核电核心 `reactor_core`（二期）

- 目标：核电不再热、不再炸，并提高效率/产出。
- 落点：`NuclearGridHelper.simulate(...)`；Mixin：
  - `@Redirect`/`@Inject` 把 `putHeat(...)` 的加热量置 0；
  - 跳过爆炸/熔毁判定；
  - 可选：倍率 `neutronNumberPrime` 或能量输出。
- 1.20.1：`simulate(NuclearGrid, NuclearEfficiencyHistoryComponent)`；
- 1.21.x：`simulate(..., boolean useFuel)`；签名不同，分开写 Mixin。
- 燃料/冷却液不由本附属提供（本体无限物品/流体已解决）；本功能只做安全/效率/产出。
- 配置：`safeNuclear=true`、`nuclearOutputMultiplier=2`、`noExplosion=true`、`efficiencyMultiplier=2`。
- 聚变反应堆不单独做：它是普通 `AbstractElectricCraftingMultiblockBlockEntity`，无限 EU + 流体 + 加速/产出/条件/Tier 核心已经覆盖。

### 3.9 创造能源仓 `creative_energy_hatch`（二期，可选）

- 一个 hatch/方块，直接给多方块提供无限 EU，省掉电缆和能源仓。
- 如果 MI hatch 内部类太难注册，降级为“无限 EU 源方块贴着能源仓放”；不强行做 hatch。
- 配置：`enable=false`（默认关闭）、`euPerTick`、`tier`。
- 优先级低于无限 EU 源；只在“懒到不想拉线”的时候开。

### 3.10 通用机器核心 `universal_machine_core`（二期，实验性）

- 目标：一台机器通过右键切换，运行任意 `MachineRecipeType`。
- 落点：`CrafterComponent.Behavior.recipeType()`；Mixin 返回当前选中的 recipe type。
- 风险：
  - 不同配方的输入/输出槽数量不同，机器 inventory 可能不够；
  - `MachineRecipeType` 对 slot 有校验；
  - 与条件/概率/输出核心叠加时行为复杂。
- 建议：
  - 只对“输入/输出槽数量兼容”的机器开放；
  - 默认关闭，黑名单特殊机器；
  - 先做“同类机器多配方切换”，不要一上来做万能机。
- 如果实现成本过高，砍掉；结构建造器 + 无限资源已经能解决“机器多”的问题。

### 3.11 无线物品/流体塔 `wireless_item_fluid`（QoL）

- 一对方块：发送端从相邻容器/管道抽取，接收端向相邻容器/管道输出。
- Fabric 用 `ItemStorage.SIDED` / `FluidStorage.SIDED`；NeoForge 用 `Capabilities.ItemHandler` / `FluidHandler`。
- 支持 owner/队伍、距离、缓冲、速率上限；不做频道，不做复制。
- 不是“无限物品/流体”，只是把管道变成无线；所以允许做，但优先级低（MI 管道本身够用）。

### 3.12 输电塔扫描器/管道升级（QoL）

- `tower_scanner`：右键显示无线 EU 塔的 owner、缓冲、连接数、速率。
- `pipe_upgrade`（仅 1.21.x）：数据包 `item_pipe_upgrades`，自定义管道升级物品，提高单次抽取量；1.20.1 没有对应系统。
- 都是操作简化，不影响核心进度。

---

## 4. 方块 / 物品 / 配方清单

### 4.1 方块

- `infwhat_mi:infinite_eu_source`（无限 EU 源）
- `infwhat_mi:eu_beacon`（EU 接入塔）
- `infwhat_mi:eu_anchor`（EU 配电塔）
- `infwhat_mi:creative_energy_hatch`（创造能源仓，可选）
- `infwhat_mi:wireless_item_beacon` / `wireless_item_anchor`（无线物品塔，QoL）
- `infwhat_mi:wireless_fluid_beacon` / `wireless_fluid_anchor`（无线流体塔，QoL）

### 4.2 物品

- `infwhat_mi:overclock_core`（加速核心）
- `infwhat_mi:output_core`（产出核心）
- `infwhat_mi:structure_builder`（结构建造器）
- `infwhat_mi:condition_core`（条件豁免核心）
- `infwhat_mi:tier_unlock_core`（Tier 解锁核心）
- `infwhat_mi:reactor_core`（核电核心）
- `infwhat_mi:universal_machine_core`（通用机器核心，实验性）
- `infwhat_mi:tower_scanner`（输电塔扫描器）
- `infwhat_mi:pipe_upgrade`（管道升级，仅 1.21.x）

### 4.3 配方

- 上述物品/方块的合成配方；
- 可选：`structure_builder` 的合成需要对应 controller 或 casing，避免开局直接跳；
- 配方默认按本体风格，服务器可用数据包覆盖。

---

## 5. 技术实现

### 5.1 能源

- 1.20.1 Fabric：
  - `MIEnergyStorage extends team.reborn.energy.api.EnergyStorage`；
  - `EnergyApi.SIDED.registerForBlockEntities(...)`；
  - 依赖 Team Reborn Energy 3.0.0。
- 1.21.x NeoForge：
  - `MIEnergyStorage extends dev.technici4n.grandpower.api.ILongEnergyStorage`；
  - `event.registerBlockEntity(EnergyApi.SIDED, BE_TYPE, ...)`；
  - 依赖 GrandPower 3.0.0（编译期来自 modmaven，运行时 MI jarJar）。
- 无限源实现 `NoInsert`，`extract` 返回 `min(maxAmount, euPerTick)`；电缆网络主动抽取。
- 无线塔：beacon `NoExtract`，anchor `NoInsert`；owner 网格 `SavedData`；电缆网络负责两端。

### 5.2 加速核心（硬加速优先）

**硬加速（默认）：**

- 目标类：`aztech.modern_industrialization.machines.components.CrafterComponent`。
- 首选注入：`updateActiveRecipe` 中 `recipeEnergy = recipe.getTotalEu()` 之后，用 `@ModifyVariable`/`@Inject` 把 `recipeEnergy` 改为 `Math.max(1, totalEu / speedMultiplier)`；这样 MI 的 `usedEnergy == recipeEnergy` 判断仍然成立，进度条自然缩短。
- 备选注入：`tickRecipe` 中 `usedEnergy += eu` 之后，把 `usedEnergy` clamp 到 `recipeEnergy`；**不要直接乘 `usedEnergy`**，否则会跳过精确相等条件。
- `instant=true`：把 `recipeEnergy` 设为 1，或完成时直接触发产出；做到 1 tick 一件。
- `ignoreEnergy=true`：Mixin 让 `behavior.consumeEu(...)` 返回请求值，或无论 `eu` 是否为 0 都推进 `usedEnergy`；这样没电也能硬跑。
- 1.20.1 与 1.21.x 的 `CrafterComponent` 字段/方法基本同构，但 Mixin 类分开写；1.21.x 需要额外处理 `useFuel`/新签名的地方只在核电，不在 `CrafterComponent`。
- 失败时：核心物品仍可安装/拆卸，机器保持原速，日志记录 Mixin 未命中。

**软加速（兼容模式，`mode="soft"`）：**

- 1.20.1：`UpgradeComponent.registerUpgrade(item, extraEu)`；在 mod 初始化阶段调用。
- 1.21.x：数据包 `data/<namespace>/data_maps/item/machine_upgrades.json`；`extraMaxEu` 是 int。
- 只提高 `getMaxRecipeEu()`，需要电、受电缆 tier 限制；作为“不想用 Mixin 时的兼容模式”。

### 5.3 产出/条件/Tier/核电的 Mixin 表

| 功能 | 目标类 | 注入点 | 失败后果 | 风险 |
|---|---|---|---|---|
| 加速（硬） | `CrafterComponent` | `updateActiveRecipe` 的 `recipeEnergy`；`tickRecipe` 的 `usedEnergy` | 核心不生效，机器正常 | 精确相等、输出风暴 |
| 产出倍率/必出 | `CrafterComponent` | `putItemOutputs` / `putFluidOutputs` 的概率判定、写入前数量 | 核心不生效，机器正常 | 输出溢出、概率产物重复 |
| 条件豁免 | `MachineRecipe` | `conditionsMatch(Context)` HEAD | 条件仍然生效 | 低 |
| Tier 解锁 | `CasingComponent` | `canInsertEu` / `getEuCapacity` | tier 仍然限制 | 高 EU/t 溢出 |
| Tier 解锁 | `CrafterComponent` | `banRecipe` / `getMaxRecipeEu` | 高 EU 配方被拒 | 1.20.1 int 溢出 |
| 结构建造 | `MultiblockMachineBlockEntity` / `ShapeMatcher` | 1.21.x `createShapeMatcher().buildMultiblock(level)`；1.20.1 `ShapeTemplate.simpleMembers` | 建造失败，方块不放置 | 特殊结构/hatch 不兼容 |
| 核电安全/产出 | `NuclearGridHelper` | `simulate(...)` 内 `putHeat` / 爆炸 / 中子数 | 核电仍会热/炸 | 1.20.1/1.21.x 签名不同 |
| 通用机器 | `CrafterComponent.Behavior` | `recipeType()` | 只能跑原配方 | 槽位不兼容 |

**Mixin 原则：**

- 每个功能独立 Mixin 配置，`required=false` 或启动时探测类/方法存在；
- 失败时记录日志，核心物品仍可安装/拆卸，只是不生效；
- 1.20.1 与 1.21.x 分开 Mixin 类，不共用二进制；
- 不用 Mixin 改 MI 的注册表/世界生成。

### 5.4 结构建造器

**1.21.x：**

```java
if (level.getBlockEntity(pos) instanceof MultiblockMachineBlockEntity controller) {
    ShapeMatcher matcher = controller.createShapeMatcher();
    int placed = matcher.buildMultiblock(level);
    // 放置会触发 block update，控制器下一次 tick 的 link()/rematch 会识别新结构；
    // 如需立即成型，用 Mixin/AT 调用 protected 的 link()。
}
```

- `buildMultiblock` 只放置 `simpleMembers`，不放置 hatch；
- `link()` 是 `protected final`，不能从附属直接调用；靠 block update 触发，或用 Mixin/AT 立即调用。

**1.20.1：**

- `MultiblockMachineBlockEntity.getActiveShape()` 返回 `ShapeTemplate`；
- 遍历 `template.simpleMembers`，用 `ShapeMatcher.toWorldPos(...)` 算世界坐标；
- 按 `SimpleMember.getPreviewState()` 放置方块；跳过 controller 和已有方块；
- 通过 Mixin/AT 访问控制器的 private `shapeMatcher`，调用 `rematch(level)`；
- 或加一个“免结构”Mixin，直接强制 `shapeValid=true`（不作为 MVP）。

### 5.5 核电

- 1.20.1：`NuclearGridHelper.simulate(NuclearGrid, NuclearEfficiencyHistoryComponent)`；
- 1.21.x：`NuclearGridHelper.simulate(..., boolean useFuel)`；
- Mixin：
  - 安全模式：把 `tile.putHeat(...)` 的加热量置 0，或跳过爆炸/熔毁；
  - 产出模式：放大 `neutronNumberPrime` 或能量统计；
  - 效率模式：放大 `efficiencyHistory` 的增量。
- `NuclearFuel` 的温度/效率参数可读，但不要改全局燃料定义；按反应堆 Mixin 即可。
- 聚变：不单独做；`FusionReactorBlockEntity` 是普通电力多方块，走加速/产出/条件/Tier。

---

## 6. 配置草案（`config/infwhat_mi.toml`）

```toml
[infinite_eu]
    enable = true
    allowOnDedicatedServer = false
    defaultEuPerTick = 32
    maxEuPerTick = 8192
    minCableTier = "lv"
    allowActivePush = false

[eu_wireless]
    enable = true
    maxRange = 256              # 0 = 同维度无限
    gridBuffer = 1000000
    lossPercent = 0
    allowCrossDimension = false
    maxTransferPerTick = 8192

[overclock]
    enable = true
    mode = "hard"                # hard / soft
    global = false               # true = 不装核心，对所有机器生效
    speedMultiplier = 10
    maxSpeedMultiplier = 1000
    instant = false              # true = 1 tick 一件
    ignoreEnergy = true          # hard 模式是否无视 EU 供应
    allowOnDedicatedServer = false
    allowOnSteam = true
    machineBlacklist = []
    # soft 模式兼容参数
    extraEu = 100000
    maxExtraEu = 1000000

[output]
    enable = true
    outputMultiplier = 2
    maxOutputMultiplier = 4
    forceChance = true
    maxOutputPerTick = 4096
    machineBlacklist = []

[structure]
    enable = true
    freeBuild = false
    replaceExisting = false
    requireControllerItem = true
    blacklist = []

[condition]
    enable = true
    ignoreAll = false
    ignoreDimension = true
    ignoreBiome = true
    ignoreAdjacentBlock = true
    blacklist = []

[tier]
    enable = true
    unlockAllTiers = true
    maxRecipeEu = 2147483647
    blacklist = []

[reactor]
    enable = false
    safeNuclear = true
    noExplosion = true
    nuclearOutputMultiplier = 2
    efficiencyMultiplier = 2
    blacklist = []

[creative_energy_hatch]
    enable = false
    euPerTick = 8192
    tier = "ev"

[universal_machine]
    enable = false
    allowRecipeTypeSwitch = true
    machineBlacklist = []

[wireless_item_fluid]
    enable = false
    maxRange = 128
    maxTransferPerTick = 1024
    allowCrossDimension = false

[pipe_upgrade]
    enable = false
    maxExtractedItems = 4096

[qol]
    enableTowerScanner = true
```

- 默认在单人/管理员环境可以“狠狠开”；专用服务器默认关闭无限 EU、核电、通用机器。
- 维度黑名单用于阻止在任务维度/竞技场刷资源。
- 所有倍率都有硬上限；超出拒绝并提示。

---

## 7. 工程结构

```text
addons/Modern Industrialization/
├─ shared/                       # 设计文档、语言文本、贴图源文件
├─ fabric/
│  ├─ 1.20.1/                    # P0/P1：Fabric + Team Reborn Energy
│  ├─ 1.19.2/                    # P2：Fabric
│  └─ 1.18.2/                    # P3：旧能源 API
└─ neoforge/
   ├─ 1.20.6/                    # P2：NeoForge + GrandPower 2.0.0
   └─ 1.21.1/                    # P0：NeoForge + GrandPower 3.0.0
```

- mod id：`infwhat_mi`
- 产物命名：`infwhat-mi-<mc>-<loader>-1.0.0.jar`
- 附属版本从 `1.0.0` 起，本体依赖写 `infwhat [2.2.0,)`。
- 依赖：`infwhat`（必需）、`modern_industrialization`（必需）、Fabric API/Team Reborn Energy 或 NeoForge/GrandPower。
- 不 import 本体核心类；创造标签页独立或并入本体。
- Mixin 配置独立：`infwhat_mi.mixins.json` / `infwhat_mi.neoforge.mixins.json`。

---

## 8. 版本矩阵与里程碑

| 阶段 | 版本 | 内容 |
|---|---|---|
| M1 | 1.21.1 NeoForge | 无限 EU 源 + 无线 EU + 加速核心 + 产出核心 + 结构建造器 |
| M2 | 1.20.1 Fabric | 同 M1，验证 Team Reborn Energy/静态升级/1.20.1 结构建造 |
| M3 | 1.20.6 NeoForge / 1.19.2 Fabric | 视 MI 发布补齐；复用 M1/M2 |
| M4 | 二期 | 条件豁免、Tier 解锁、核电核心、创造能源仓、通用机器 |
| M5 | QoL | 无线物品/流体、输电塔扫描器、管道升级 |
| M6 | 1.18.2（可选） | 旧 `EnergyExtractable`/`EnergyInsertable` 适配；不做也合理 |

> MI 1.20.1 是 Fabric，1.20.6/1.21.1 是 NeoForge；不存在 1.20.1 NeoForge MI。
> MI 没有 1.12.2/1.7.10，不做老版本。

---

## 9. 风险与平衡

- **Mixin 维护**：MI 1.21.x 是活跃重构版本，`CrafterComponent`/`ShapeMatcher`/`NuclearGridHelper` 的签名可能变；每个版本锁定 Mixin。
- **硬加速的精确相等**：MI 用 `usedEnergy == recipeEnergy` 判断完成；硬加速必须 clamp 或缩短 `recipeEnergy`，不能简单乘 `usedEnergy`，否则配方可能永远不完成。
- **硬加速 + 免电 + 产出倍率**：三件套叠加会产生输出风暴；必须限制 `maxOutputPerTick`、机器黑名单、默认专用服务器关闭。
- **硬加速跳过动画/条件**：进度被硬推时，机器动画、音效、部分条件结算可能不同步；与条件核心/产出核心同开时要逐机器测试。
- **产出倍率**：最容易复制物品/流体；必须限制输出总量、上限、黑名单，避免溢出/刷物品。
- **结构建造器**：特殊多方块（核电、聚变、油井等）结构复杂，hatch 位置多；默认黑名单 + 失败回滚。
- **Tier 解锁**：让 LV 机器跑聚变配方会直接跳过进度；默认仅管理员/单人开启。
- **核电安全**：免热/免炸会让核电变成纯发电；默认关闭，开启后明确提示“这不是原版 MI”。
- **通用机器**：槽位/配方类型不兼容是硬伤；默认关闭，先做同类机器切换。
- **1.20.1 int 溢出**：`getRecipeMaxEu` 的 int 强转；`maxRecipeEu`/`extraEu` 必须限制。
- **MI KubeJS-first**：MI 官方扩展路径是 KubeJS/数据包；Java 附属要锁版本，不承诺跨版本。
- **服务器治理**：所有功能独立开关；无限 EU/核电/通用机器默认仅管理员。

---

## 10. 验收 / 冒烟点

- [ ] 未安装 MI：附属不加载、不注册方块、不报错；
- [ ] 未安装本体：附属不加载（硬依赖）；
- [ ] 无限 EU 源：LV/MV/HV/EV/Superconductor 电缆逐级验证；电缆 tier 限制生效；存档重载；
- [ ] 无线 EU：同 owner 两条电缆网互通；断源停止；不同 owner 隔离；跨维度开关；
- [ ] 加速核心（硬）：`speedMultiplier` 生效；`instant` 能 1 tick 一件；`ignoreEnergy` 在无电时也能完成；不会卡在 `usedEnergy != recipeEnergy`；拆卸后恢复原速；蒸汽机器按配置/黑名单；
- [ ] 加速核心（软）：1.20.1 静态注册/1.21.1 数据包 map 生效；高 EU/t 生效；电缆 tier 限制仍然存在；
- [ ] 产出核心：物品/流体/概率产物倍率正确；输出满时停跑；不复制；
- [ ] 结构建造器：1.21.x 自动放置结构方块；1.20.1 读取 shape 放置；hatch 不丢；失败不破坏存档；
- [ ] 条件豁免：维度/生物群系/相邻方块条件被忽略；黑名单机器不受影响；
- [ ] Tier 解锁：LV 机器可跑高 EU 配方；不出现负数/死循环；
- [ ] 核电核心：不热/不炸；产出倍率生效；1.20.1/1.21.x 均验证；
- [ ] 通用机器：同类机器可切换配方；槽位不兼容时拒绝；
- [ ] 无线物品/流体：同 owner 传输；不复制；跨维度开关；
- [ ] JEI/Jade 缺失时不崩；
- [ ] 与本体 2.2.0 的 1.20.1 Fabric / 1.21.1 NeoForge 联调通过。

---

## 11. 开工顺序建议

1. 建 `addons/Modern Industrialization/NeoForge/1.21.1`，接入 MI 1.21.x + GrandPower，跑通空附属。
2. 实现 `infinite_eu_source`，验证 `MIEnergyStorage.NoInsert` 与电缆 tier。
3. 实现 `overclock_core` 硬加速：先做 `recipeEnergy / speedMultiplier`，再做 `instant` 与 `ignoreEnergy`；软加速（数据包 map）作为兼容模式后补。
4. 实现 `output_core`（先全局配置，后核心物品），验证概率产物/流体。
5. 实现 `structure_builder`（1.21.x 先调用 `buildMultiblock`），验证常见多方块。
6. 1.20.1 Fabric 复刻 MVP：Team Reborn Energy、静态升级、1.20.1 结构建造。
7. 二期按“条件豁免 → Tier 解锁 → 核电核心 → 创造能源仓 → 通用机器”推进。
8. QoL 最后做：无线物品/流体、扫描器、管道升级。

---

## 12. 明确不做（因为无限物品/流体已经解决）

- 无限蒸汽、水、油、核燃料、冷却液、矿石、机器输入；
- 新的无限物品/流体源；
- 核反应堆/聚变反应堆的燃料供应；
- 无限作物/花肥/战利品；
- MI 的维护、污染、并行（这些系统不存在）；
- 新的 MI 机器/配方类型（如确需，随 jar 附带 KubeJS 脚本或数据包，不在 Java 里硬注册）。

> 一句话：**资源问题交给本体，MI 附属只负责“规则、结构、能量、概率、热量、读条”**。

