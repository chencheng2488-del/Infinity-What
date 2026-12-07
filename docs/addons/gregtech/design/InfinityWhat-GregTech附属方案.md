# Infinity What × GregTech（GTCEu）附属方案

> 日期：2026-11-18
> 状态：方案设计（未开工）
> 目标：做 GTCEu 的能量与机器联动附属。三条主线：
> 1. **能量**：规定电压/电流的无限 EU 源 + 接入塔/配电塔（GT 式 owner 电网、默认无限距离，配电塔实时调压调流）。
> 2. **机器**：可嵌入任意 GT 机器的**加速核心**，直接劫持运行速率与出产比例（翻倍）。
> 3. **机器整合**：零件总厂把车床/线材/弯曲/挤出等小零件配方收进一台多方块。
> 内容量：**4 个 MVP + 5 个二期 + 2 个 QoL，共 11 项**。

---

## 1. 定位与原则

- 附属按 GT 家族分模块（GTM/GTCEu、GTCE、GT5U/GTNH），每个 jar 只依赖对应家族与 Infinity What 本体，本体不感知 GT。
- 不 import 本体核心类，本体只做运行前置。
- “加速核心”是强破坏平衡功能：倍率由玩家手填，服务器设硬上限并允许整体禁用；tooltip 必须明确警告后果。
- 优先用对应 GT 家族的公开扩展点（如 GTM 的 `IEnergyContainer`、`CoverBehavior`、`RecipeLogic`）；只有无法通过扩展点实现时才用 mixin，失败软降级。
- 不改 GT 的配方注册表、矿石生成、机器注册；只劫持“运行时”。

---

## 2. 功能总表

| # | 名称 | 类型 | 解决的痛点 | 轮椅分类 | 阶段 |
|---|---|---|---|---|---|
| 1 | 无限 EU 源 `infinite_eu_source` | 方块 | 发电链太长 | 时间压缩 + 资源无限 | MVP |
| 2 | EU 接入塔 `eu_beacon` | 方块 | 维度级无线电网接入 + 主动输电 | 自动化代劳 | MVP |
| 3 | EU 配电塔 `eu_anchor` | 方块 | 区域配电、实时调压/调流 | 自动化代劳 | MVP |
| 4 | 加速核心 `overclock_core` | 物品 | 机器太慢 | 时间压缩 | MVP |
| 5 | 核心配置器 `core_configurator` | 物品 | 复制/粘贴核心参数 | 操作简化 | 二期 |
| 6 | 核心拆卸器 `core_remover` | 物品 | 拆核心 | 操作简化 | 二期 |
| 7 | 免维护盖板 `maintenance_free_cover` | 盖板 | 维护仓/故障 | 风险免疫 | 二期 |
| 8 | 污染净化器 `pollution_scrubber` | 方块/盖板 | 污染堆积 | 风险免疫 | 二期 |
| 9 | 零件总厂 `small_parts_factory` | 多方块 | 车床/线材/弯曲等多台机器 | 自动化代劳 | 二期 |
| 10 | 并行核心 `parallel_core` | 物品 | 多方块并行不足 | 时间压缩 | QoL |
| 11 | 输电塔扫描器 `tower_scanner` | 物品 | 查看塔的连接状态 | 操作简化 | QoL |

> 输电塔**不是独立无线电网**：它只是 GT 能源网的一段无线延伸，没有频道、没有独立储能、没有自定义传输协议；2/3 按 owner/队伍自动组网，默认无距离限制。

---

## 3. 核心机制：加速核心

### 3.1 玩家体验

- 加速核心是一个可配置物品：右键空气打开配置界面，手填“速度倍率”和“出产倍率”（整数，默认 1）。
- 手持核心右键任意 GT 机器：核心嵌入，机器 GUI 显示当前倍率。
- 嵌入后：
  - **运行速率**：配方耗时按速度倍率缩短。
  - **出产比例**：完成时产物按出产倍率结算；物品、流体、概率产物分别处理。
  - 默认不改变 EU/t；可选 EU 倍率（默认 1x）。
- 空手潜行右键或使用核心拆卸器取下；机器被破坏时核心掉落并保留参数。
- 核心配置器可复制一个核心的参数到另一个核心（类似本体的配置复制器）。

### 3.2 参数与上限

| 参数 | 玩家可填 | 默认 | 服务器硬上限 |
|---|---|---|---|
| 速度倍率 | 1–1000 | 1 | 配置 |
| 出产倍率 | 1–1000 | 1 | 配置 |
| EU 倍率 | 0.1–100 | 1 | 配置 |

- 超出硬上限时保存/安装失败，提示“超过服务器上限”。
- 出产倍率高时容易撑爆输出槽/管道，建议搭配大容量输出仓。

### 3.3 Tooltip 警告（固定显示）

核心 tooltip 必须显示当前倍率与以下后果，让玩家三思：

- 速度过高：单 tick 结算次数增加，可能导致配方跳过、机器动画/音效异常、区块 tick 超时。
- 出产过高：单次输出可能超过槽位/管道容量，造成溢出丢失；概率产物会多次结算，可能引发实体/事件风暴。
- 与并行仓、超频仓叠加时可能超过 `int` 上限，出现负数或复制；建议先小倍率测试并备份存档。
- 高倍率会显著增加服务器负载；多人服务器可能被管理员限制或禁用。
- 聚变、装配线、研究站等机器默认黑名单；不保证所有机器安全。

### 3.4 黑名单与冲突

- 默认黑名单：聚变反应堆、装配线、研究站、采矿场等配方逻辑特殊的机器（按 GTCEu 实际机器注册核对）。
- 配置可追加机器 ID；黑名单机器拒绝安装核心。
- 一台机器最多一个核心；与并行核心互斥。
- 多方块并行与加速核心叠加时，总出产倍率仍受配置上限约束（默认 64x），防止一次输出溢出。

### 3.5 实现路线

- **首选：`CoverBehavior` 扩展点**
  - 核心做成 GT 盖板，安装在机器侧面；盖板通过机器引用影响整台机器的 `RecipeLogic`。
  - 优点：官方扩展点、存档/掉落/拆卸行为由 GT 处理；缺点：盖板默认只影响所在一面，需要拿到整机引用。
- **兜底：右键安装 + SavedData + mixin**
  - 机器位置 → 核心参数存世界 SavedData；mixin 进 `RecipeLogic` 的配方启动/完成路径。
  - 优点：任意机器可用；缺点：需要按 GTCEu 版本维护 mixin，机器破坏时要清理记录。
- 无论哪条路线，都要在核心安装/移除/机器破坏时同步状态，避免“幽灵加速”。

---

## 4. 能量主线

### 4.1 无限 EU 源 `infinite_eu_source`

- 实现 GTCEu 的 `IEnergyContainer`：
  - `getOutputVoltage()` = 所选 tier 电压（LV 32 / MV 128 / HV 512 / EV 2048 / IV 8192 / LuV 32768 / ZPM 131072 / UV 524288…）。
  - `getOutputAmperage()` = 电流档位（1A/2A/4A/16A…）。
  - `getOutputEnergy()` = 电压 × 电流。
  - 只输出、不接受；每面独立开关。
- 默认只开放 LV/MV；高 tier 需显式开启，避免一装就跳过整条科技树。
- 电压是显式配置的，机器不会吃超压——这属于“风险免疫”，比单纯给电更值钱。

### 4.2 无线输电：接入塔 + 配电塔

- **不建频道系统**，电力走 owner/队伍共享的“无线电网”；它只是 GT 能源网的跨空间延伸，不是独立储能。

#### 4.2.1 `eu_beacon` 接入塔

- **覆盖范围极大**：默认 256 格，设为 -1 时覆盖整个维度（只作用于已加载区块）。
- **玩家可主动向内输电**：把 GT 电缆/能源仓接到接入塔输入面，或通过 GUI 选择“输入/输出/双向”；输入电力进入共享无线电网。
- 也可从无线电网取电，发给 `eu_anchor`。
- 不做长期储能，最多小缓冲；抽不到就不发，不复制。

#### 4.2.2 `eu_anchor` 配电塔

- 覆盖范围较小但成片：默认 32 格，可配置。
- 从无线电网取电，向覆盖范围内的**任意 GT 能源仓/电缆**输出，不需要无线能源仓。
- GUI 实时调整输出电压/电流（tier + amperage），改动立即生效；超过机器承受电压时给出警告。
- 只做配电，不产生电力；电网无电时停止输出。

#### 4.2.3 无线电网

- 按 owner/队伍组网，不同 owner 隔离；默认不限距离，跨维度可配。
- 只做路由和短缓冲，不复制、不长期囤电。
- 不是频道系统：没有链接器、没有手动配对、没有独立传输协议。

### 4.3 可选兼容

- GT 的 Laser Hatch/激光输电（LuV+）：能接就接，不重造轮子。
- FE/RF：只做单向转换适配器，独立开关，避免变成万能能量桥。
- IC2 EU：旧版可选，不进入首批。

---

## 5. 其他功能

### 5.1 免维护盖板 `maintenance_free_cover`

- 安装在机器上后，维护仓不再产生“维护故障”（扳手/螺丝刀/软锤问题）。
- 只消除维护故障，不改变机器配方与电压。
- 默认关闭；属于风险免疫类轮椅。

### 5.2 污染净化器 `pollution_scrubber`

- 方块或盖板形态：定期清除所在区块的 GT 污染，或阻止机器产生污染。
- 可配置清除速率/半径；默认只清除不阻止。
- 只影响 GT 污染系统，不动其他 mod。

### 5.3 零件总厂 `small_parts_factory`

一台多方块把常见“小零件”配方类型收进同一个结构，省掉车床、线材机、弯曲机、挤出机、切割机、成型机等多台单方块。

**分三档落地：**

1. **MVP：多配方类型、一次跑一种**
   - 注册车床、线材、弯曲、挤出、切割、成型、冲压等 `GTRecipeType`，GUI/编程电路选择当前模式。
   - 同一时间只跑一个配方，但一台机器覆盖多种零件。
2. **二期：同配方并行**
   - 在 1 的基础上加并行，同一配方多份同时跑；受并行上限与输出仓容量约束。
3. **三期：多 lane 同时跑不同配方**
   - 每个 lane 独立配方/进度，共享输入输出总线。
   - 必须给每个 lane 加 ghost 槽/配方锁，解决同一输入匹配多种配方的歧义；输出路由也要按 lane 校验。
   - 复杂度高，容易与 GT 的 `RecipeLogic`、并行仓、盖板冲突，建议最后评估。

**平衡与限制：**

- 配方类型按 tier 解锁；合成配方要求对应的单方块机器作为材料，避免完全跳过造机进度。
- 默认不包含聚变、装配线等特殊配方类型。
- 输出仓容量不足时停跑，不丢产物。

### 5.4 并行核心 `parallel_core`

- 嵌入多方块后增加并行数（按核心等级），与加速核心互斥（一台机器只能选一种核心）。
- 默认关闭；避免与 GT 的并行仓叠加导致输出爆炸。

---

## 6. 方块 / 物品清单

### 6.1 方块

- `infwhat_gt:infinite_eu_source`（无限 EU 源）
- `infwhat_gt:eu_beacon`（EU 接入塔）
- `infwhat_gt:eu_anchor`（EU 配电塔）
- `infwhat_gt:pollution_scrubber`（污染净化器）
- `infwhat_gt:small_parts_factory`（零件总厂，多方块）

### 6.2 物品 / 盖板

- `infwhat_gt:overclock_core`（加速核心，参数由玩家填写）
- `infwhat_gt:core_configurator`（核心配置器）
- `infwhat_gt:core_remover`（核心拆卸器）
- `infwhat_gt:tower_scanner`（输电塔扫描器）
- `infwhat_gt:parallel_core`（并行核心）
- `infwhat_gt:maintenance_free_cover`（免维护盖板）

---

## 7. 技术实现

### 7.1 能量

- GTCEu Modern 的 `IEnergyContainer` 字段/方法随版本变化，按分支薄适配。
- 无限源建议直接实现能力，不依赖电缆；电缆仍按 GT 规则取电。
- 接入塔输入面实现 `IEnergyContainer`（接受 EU）；输出侧按 owner 电网结算。
- 配电塔在覆盖范围内扫描 `IEnergyContainer`（能源仓/电缆），按 GUI 设定的电压/电流推送；不需要注册特殊无线仓。
- 电网按 owner 维护端点列表和小缓冲；每 tick 先收后发，抽多少发多少。

### 7.2 加速核心

- GTCEu 的 `RecipeLogic` 是配方运行状态机；速度倍率通过缩短 `maxProgress` 或额外推进 `progress` 实现。
- 出产倍率在配方完成结算处复制输出；注意区分物品/流体/概率产物，跳过容器与催化剂。
- 若用 `CoverBehavior`：盖板需要拿到整机引用；盖板被拆除/机器被破坏时清理状态。
- 若用 mixin：注入点要按 GTCEu 版本核对，失败时核心不生效但物品仍可正常安装/拆卸。

### 7.3 维护与污染

- 维护故障：接 GT 的维护系统，清除故障位；不改维护仓配方。
- 污染：读取/修改 GT 的污染数据（SavedData 或 chunk data），按配置清除。

---

## 8. 配置草案（`config/infwhat_gt.toml`）

```toml
[infinite_eu]
	enable = true
	allowOnDedicatedServer = false
	defaultTier = "LV"
	allowHighTier = false
	defaultAmperage = 1
	maxAmperage = 16
	dimensionBlacklist = []

[eu_tower]
	enable = true
	linkMode = "OWNER"
	beaconRange = 256        # -1 = 整个维度（仅已加载区块）
	anchorRange = 32
	maxAnchorsPerBeacon = 8
	gridBuffer = 1000000     # EU，0 = 不缓存
	lossPercent = 0
	allowCrossDimension = false
	defaultVoltage = "MV"
	defaultAmperage = 4
	allowAnchorVoltageOverride = true
	allowAnchorAmperageOverride = true

[overclock]
	enable = true
	maxSpeedMultiplier = 100
	maxOutputMultiplier = 64
	maxEuMultiplier = 10.0
	maxCombinedOutput = 64
	machineBlacklist = []

[parallel_core]
	enable = false
	maxParallel = 4

[small_parts_factory]
	enable = true
	allowParallel = false
	maxParallel = 8
	recipeTypes = ["lathe", "wiremill", "bender", "extruder", "cutting", "forming_press", "compressor"]

[maintenance]
	enableFreeMaintenanceCover = false

[pollution]
	enableScrubber = false
	radius = 1
	clearPerTick = 100
```

---

## 9. 工程结构（多 GT 家族）

```text
addons/GregTech/
├─ Forge/
│  ├─ 1.20.1/                 # GTM / GTCEu
│  ├─ 1.12.2/                 # GTCE
│  └─ 1.7.10/                 # GT5U / GTNH（可选）
└─ NeoForge/
   └─ 1.21.1/                 # GTM / GTCEu
```

- mod id：`infwhat_gt`
- 每个模块独立 jar、独立 `mods.toml`、独立依赖区间；**不做“一个 jar 兼容所有 GT”**。
- 新版（1.20.1/1.21.1）与老版（1.7.10/1.12.2）类加载、Forge 事件、渲染 API 全不兼容，代码不能共用二进制，只能共用设计、语言文本和贴图源文件。
- 依赖：`infwhat`（必需，运行前置）+ 对应 GT 家族（`gtceu` / `gregtech`）+ JEI/Jade（可选）。
- 不 import 本体类；创造标签页并入本体或 GT 标签页，没有公开 API 时用独立标签。
- 构建：新版用 ModDevGradle；GT5U/GTNH 用 RetroFuturaGradle（Java 8），CI 分开。

### 9.1 产物命名

```text
infwhat-<gt-family>-<mc>-<loader>-<addon-version>.jar
```

| family | 含义 | 版本 |
|---|---|---|
| `gtm` | GregTech Modern（GTCEu 的后续命名） | 1.20.1 / 1.21.1 NeoForge |
| `gtceu` | GregTech Community Edition Unofficial（旧名，按需构建） | 1.18.2 / 1.19.2 |
| `gtce` | GregTech Community Edition | 1.12.2 Forge |
| `gtnh` | GT: New Horizons 的 GT5U fork | 1.7.10 Forge |
| `gt5u` | 上游 GT5U（可选，不单独承诺） | 1.7.10 Forge |

示例：

- `infwhat-gtm-1.20.1-neoforge-1.0.0.jar`
- `infwhat-gtm-1.21.1-neoforge-1.0.0.jar`
- `infwhat-gtce-1.12.2-forge-1.0.0.jar`
- `infwhat-gtnh-1.7.10-forge-1.0.0.jar`

附属版本独立于本体：附属从 `1.0.0` 起，本体仍为 `2.2.0`；`mods.toml` 依赖写成 `infwhat [2.2.0,)`，不跟本体版本号绑定。

---

## 10. 多 GT 版本适配策略

### 10.1 家族划分

| 家族 | 代表版本 | API 特征 | 适配方式 | 优先级 |
|---|---|---|---|---|
| **GTM / GTCEu** | 1.20.1、1.21.1 NeoForge | `RecipeLogic`、`CoverBehavior`、`IEnergyContainer`、现代多方块 API | 主模块，按 MC 版本薄适配 | P0 |
| **GTCE** | 1.12.2 Forge | `RecipeMap`、`MetaTileEntity`、`IEnergyContainer`（包名/生命周期不同） | 独立 1.12.2 模块 | P1（视需求） |
| **GT5U / GTNH** | 1.7.10 Forge | `GT_MetaTileEntity_MultiBlockBase`、`GT_Recipe`、自有能源网 | 独立 1.7.10 模块；GTNH fork 需再适配 | P2（高成本） |
| **GT6** | 1.7.10 / 1.10.2 | 完全不同的机器、能源、配方体系 | 不计划 | 不做 |
| **GT4 / GT5（非 U）** | 1.7.10 | 更老的 API | 不计划 | 不做 |

### 10.2 关键结论

- **GTM 是 GTCEu 的后续命名**（同源，mod id 仍是 `gtceu`），但 1.20.1 与 1.21.1 之间也有 API 差异，按分支薄适配即可。
- **GTCE 与 GTCEu 名字像，代码不兼容**：1.12.2 的 `MetaTileEntity`/`RecipeMap` 与新版完全不同，必须独立 jar。
- **GTNH 不是单纯的 GT5U**：它是深度 fork，API、配方、能源网都有改动；且 GTNH 是高度策展的整合包，无限 EU/加速核心会直接破坏其进度，默认只能提供关闭状态或管理员工具，并遵循其 addon 规范。
- **GT6 不做**：受众小、API 封闭且差异过大，投入产出比最低。
- **许可证**：GT5U、GTCE、GTCEu/GTM、GT6 的许可证各不相同（部分 LGPL，GT6 为自定义许可），分发附属前逐项确认。

### 10.3 功能可移植性

| 功能 | GTM/GTCEu | GTCE 1.12.2 | GT5U/GTNH | GT6 |
|---|---|---|---|---|
| 无限 EU 源 | ✅ | ✅ | ✅ | ❌ |
| 输电塔（GT 网延伸） | ✅ | ✅（自有电网，需重写） | ✅（自有电网，需重写） | ❌ |
| 加速核心 | ✅ `RecipeLogic` | ✅ `RecipeMap` | ✅ `GT_Recipe` | ❌ |
| 零件总厂 | ✅ 现代多方块 | ✅ `MetaTileEntity` | ✅ `MultiBlockBase` | ❌ |
| 免维护/污染 | ✅ | ✅ | ✅ | ❌ |

### 10.4 实施原则

1. **设计共用、实现分家**：共享文档、语言文本、贴图源文件；代码按 GT 家族独立模块。
2. **抽象只在新版内部**：1.20.1 与 1.21.1 可以共用一层薄适配；不跨 1.7.10/1.12.2 做“统一抽象”，否则会被老 API 拖死。
3. **依赖锁定**：每个 jar 在 `mods.toml` 精确声明 GT 家族与版本区间，装错 GT 直接不加载，而不是运行时崩溃。
4. **功能分级交付**：无限 EU 源和加速核心优先；零件总厂按各 API 重写；无线 EU 在老 GT 上需要重写能源网逻辑。
5. **不承诺全家族同步更新**：GTM 主线维护；GTCE/GT5U 视社区需求启动，版本滞后是常态。
6. **GTNH 单独评估**：先做“可关闭的管理员工具”，不默认进入整合包；需要与 GTNH 的平衡/规范对齐。

### 10.5 里程碑

| 阶段 | 版本 | 内容 |
|---|---|---|
| M1 | GTM 1.20.1 NeoForge | 无限 EU 源 + 输电塔（信标/受电塔）+ 可配置加速核心 |
| M2 | GTM 1.21.1 NeoForge | 同 M1，验证 API 差异 |
| M3 | 二期 | 核心配置器/拆卸器、免维护盖板、污染净化器、零件总厂（多配方类型） |
| M4 | QoL | 并行核心、输电塔扫描器、零件总厂并行/多 lane |
| M5 | GTCE 1.12.2（条件启动） | 无限 EU + 加速核心 + 基础无线；零件总厂视 API 成本 |
| M6 | GT5U/GTNH 1.7.10（可选） | 管理员向最小集：无限 EU + 加速核心；需社区验证 |

> GT6/GT4/GT5（非 U）明确不支持。GTM 的 1.19.2/1.18.2 视实际发布再评估。

---

## 11. 风险与平衡

- **加速核心是最强破坏点**：速度与出产由玩家手填，等于免费复制产能；默认硬上限保守（速度 100x、出产 64x），服务器可禁用，tooltip 必须明确警告。
- **配方结算复制**：概率产物、副产物、容器、催化剂必须分开处理，避免复制容器或刷出不应有的物品。
- **机器黑名单**：聚变、装配线、研究站等特殊机器必须默认排除，否则容易崩存档或绕过进度。
- **无线守恒**：电网只做路由和短缓冲；接入塔抽不到 EU 时配电塔不能照发；跨维度默认关闭。
- **接入塔覆盖过大**：默认 256 格，可能让整个基地只靠一座塔；服务器可限制范围或直接禁用。
- **零件总厂的多 lane 调度**：同一输入可能匹配多种配方，必须用 ghost 槽/配方锁消歧；多 lane 与并行仓、盖板体系容易冲突，建议最后做。
- **mixin 维护**：GTCEu 版本迭代快，核心/零件总厂的注入点需要逐版本核对；失败必须软降级。
- **服务器治理**：无限 EU 与加速核心默认仅管理员/创造模式可用，或加权限节点。

---

## 12. 验收 / 冒烟点

- [ ] 未安装 GTCEu：附属不加载、不注册方块、不报错；
- [ ] 未安装本体：附属不加载（硬依赖）；
- [ ] 无限 EU 源：LV 32V/1A 输出正确；电缆可正常取电；高 tier 默认不可用；
- [ ] 接入塔：默认 256 格、-1 为全维度；只作用于已加载区块；不同 owner 隔离；
- [ ] 主动输入：电缆/能源仓接入后进入电网；接入塔可从电网取电送配电塔；
- [ ] 配电塔：覆盖内任意 GT 能源仓可受电；实时调压/调流立即生效；无需无线能源仓；
- [ ] 无复制、无长期囤电；跨维度开关生效；
- [ ] GT 电缆/变压器/机器在塔接入后仍正常工作；
- [ ] 加速核心：手填速度/出产倍率生效；EU/t 不变（默认）；概率产物结算正确；超出上限被拒绝；tooltip 显示警告；
- [ ] 核心安装/拆卸/机器破坏：状态同步，无幽灵加速；
- [ ] 黑名单机器拒绝安装；并行核心与加速核心互斥；
- [ ] 免维护盖板/污染净化器：只影响对应系统；
- [ ] 零件总厂：多配方类型切换正确；输出仓满时停跑不丢产物；并行/多 lane 按配置生效；
- [ ] JEI/Jade 缺失时不崩；
- [ ] 与本体 2.2.0 的 1.20.1 / 1.21.1 NeoForge 构建联调通过。

---

## 13. 开工顺序建议

1. 建 `addons/GregTech/NeoForge/1.20.1` 工程，接入 GTCEu 依赖，跑通空附属启动。
2. 实现 `infinite_eu_source`，先用 LV/MV 验证 `IEnergyContainer` 输出与电缆取电。
3. 加配置与专用服务器开关。
4. 实现接入塔/配电塔：接入塔大范围主动输入，配电塔覆盖内任意能源仓输出、实时调压调流。
5. 实现可配置加速核心：先只做速度倍率，再加出产倍率；确认机器黑名单与 tooltip 警告。
6. 1.21.1 NeoForge 复刻 MVP。
7. 二期按“核心配置器/拆卸器/输电塔扫描器 → 免维护盖板 → 污染净化器 → 并行核心 → 零件总厂并行/多 lane”推进。


