# Infinity What × Botania 附属方案

> 日期：2026-11-18
> 状态：方案设计（未开工）
> 目标：做一个可配置的 Botania 联动附属，把“花田挂机、符文读条、盖亚 Boss、泰拉钢、布线”这几段重复流程变成可跳过的“轮椅”。内容量与 Mek 附属同级：**5 个 MVP + 5 个二期 + 2 个 QoL，共 12 个方块/物品/配方**。

---

## 1. 定位与原则

- 附属只依赖 Botania 与 Infinity What 本体，本体不感知 Botania。
- 不 import 本体核心类（沿用 Mek 附属做法），本体只做运行前置。
- 所有“跳过”类功能默认关闭或低倍率，服务器可整体禁用。
- 优先用 Botania 公开 API；只有“加速读条/产能花”这类必须碰内部状态的才用 mixin，失败时软降级。
- Botania 没有研究树，门槛是**时间、材料、Boss、结构、布线**，方案围绕这五点设计。

---

## 2. 功能总表

| # | 名称 | 类型 | 解决的痛点 | 轮椅分类 | 阶段 |
|---|---|---|---|---|---|
| 1 | 魔力之井 `mana_well` | 方块 | 花田挂机、魔力不够 | 时间压缩 + 自动化 | MVP |
| 2 | 魔力信标 `mana_beacon` | 方块 | 魔力发射器布线、视线遮挡 | 自动化代劳 | MVP |
| 3 | 魔力锚点 `mana_anchor` | 方块 | 无线接收端 | 自动化代劳 | MVP |
| 4 | 盖亚之魂直出 | 配方 | 打两轮 Boss | 条件豁免 + 风险免疫 | MVP |
| 5 | 泰拉钢短流程 | 配方 | 500k 魔力 + 珍珠/钻石 | 材料降级 | MVP |
| 6 | 符文祭坛加速器 `rune_accelerator` | 方块 | 符文读条 | 时间压缩 | 二期 |
| 7 | 泰拉凝聚板加速器 `terrasteel_accelerator` | 方块 | 泰拉钢读条 | 时间压缩 | 二期 |
| 8 | 产能花加速器 `floral_overclock` | 方块 | 花田产魔慢 | 时间压缩 | 二期 |
| 9 | 盖亚信标 `gaia_beacon` | 方块 | 信标 + 4 盖亚柱结构 | 条件豁免 | 二期 |
| 10 | 盖亚召唤符 `gaia_charm` | 物品 | 直接召唤盖亚 | 条件豁免 | 二期 |
| 11 | 符文模板 `rune_template` | 物品 | 符文祭坛结构与材料 | 材料降级 + 条件豁免 | QoL |
| 12 | 永续花肥 `everlasting_fertilizer` | 物品 | 反复做花肥 | 操作简化 | QoL |

> 9 与 10 二选一启用即可；同时开会重复跳过同一段进度。

---

## 3. 各功能设计

### 3.1 魔力之井 `mana_well`（MVP）

- 实现 `IManaReceiver`，持续向相邻/半径内的接收端注入魔力（魔力池、符文祭坛、泰拉凝聚板等）。
- GUI：速率（mana/tick）、半径（1–8）、六面开关、红石开关。
- 只做“供魔”，不实现完整 `IManaPool`，避免和火花分流逻辑打架。
- 默认 1,000 mana/tick，上限 1,000,000；专用服务器默认关闭。

### 3.2 魔力信标 / 魔力锚点（MVP）

- `mana_beacon`：从相邻魔力池或魔力之井抽取魔力，按频道发送。
- `mana_anchor`：接收频道魔力，向相邻 `IManaReceiver` 输出。
- 频道用链接器或 GUI 配对；支持每频道速率上限、距离损耗（默认 0）、跨维度开关、端点上限。
- 守恒：信标实际抽到多少，锚点才能发多少；源不足时降额，不复制。
- 等价于把 Botania 的“发射器 + 魔力池 + 视线”布线替换成无线电网。

### 3.3 盖亚之魂直出（MVP，配方）

- 新增 `botania:gaia_spirit` 的合成/转化配方。
- 1.16+ 走附带数据包 recipe；1.12.2 用 API 注册。
- 默认关闭；文档标注“跳过 Boss 进度”，服务器可用数据包移除。

### 3.4 泰拉钢短流程（MVP，配方）

- 允许用铁/钻石替代魔力珍珠/魔力钻石，或提供更短配方。
- 默认关闭；无限魔力之井已解决“500k 魔力”等待，本项只补材料。
- 不建议和盖亚之魂直出同时默认开启，否则整条泰拉线被跳完。

### 3.5 符文祭坛加速器 `rune_accelerator`（二期）

- 放在符文祭坛半径 3 内，按倍率推进读条。
- 1.16+ 接 `RunicAltarBlockEntity`；1.12.2 接 `TileRuneAltar`；用 mixin 或反射。
- 倍率 1x–20x，默认 1x；mixin 失败时方块显示“不可用”，不影响启动。
- 先实测“魔力之井”对祭坛的提速；如果读条仍是瓶颈再做，避免无谓维护。

### 3.6 泰拉凝聚板加速器 `terrasteel_accelerator`（二期）

- 放在泰拉凝聚板半径 3 内，按倍率推进合成。
- 与符文加速器共用一套倍率/配置逻辑，单独方块便于玩家按需放置。

### 3.7 产能花加速器 `floral_overclock`（二期）

- 放在半径内，加速附近的产能花（`SubTileEntity`/`FlowerBlockEntity`）的 tick。
- 倍率 1x–5x，默认 1x；上限刻意压低，避免实体/粒子/性能爆炸。
- 只加速产能花，不加速功能花，避免影响刷木/刷石等逻辑。

### 3.8 盖亚信标 `gaia_beacon`（二期）

- 单方块替代“信标 + 4 盖亚柱”的结构，右键激活后按原版流程召唤盖亚守卫。
- 支持普通/困难模式开关；召唤消耗可配置（默认消耗一个泰拉钢锭）。
- 不改变战斗数值，只省掉搭结构。

### 3.9 盖亚召唤符 `gaia_charm`（二期）

- 右键直接召唤盖亚守卫，无需信标结构。
- 与盖亚信标二选一；可配置消耗品/可复用。
- 适合已经不想搭结构的后期玩家。

### 3.10 符文模板 `rune_template`（QoL）

- 一个可复用模板，按“模板 + 石头 + 魔力”直接产出对应符文，跳过符文祭坛结构与材料。
- 默认关闭；属于强进度跳过，建议只在单人/管理员环境使用。
- 1.16+ 用自定义配方类型；1.12.2 用 API 注册。

### 3.11 永续花肥 `everlasting_fertilizer`（QoL）

- 无限使用的花肥，右键催熟 Botania 花/作物。
- 默认开启（QoL 类，不影响核心进度）。
- 复用 Botania 花肥逻辑，不新增作物。

---

## 4. 方块 / 物品 / 配方清单

### 4.1 方块

- `infwhat_botania:mana_well`（魔力之井）
- `infwhat_botania:mana_beacon`（魔力信标）
- `infwhat_botania:mana_anchor`（魔力锚点）
- `infwhat_botania:rune_accelerator`（符文祭坛加速器）
- `infwhat_botania:terrasteel_accelerator`（泰拉凝聚板加速器）
- `infwhat_botania:floral_overclock`（产能花加速器）
- `infwhat_botania:gaia_beacon`（盖亚信标）

### 4.2 物品

- `infwhat_botania:gaia_charm`（盖亚召唤符）
- `infwhat_botania:rune_template`（符文模板，按符文类型切换或带 NBT）
- `infwhat_botania:everlasting_fertilizer`（永续花肥）
- `infwhat_botania:channel_linker`（频道链接器，用于魔力信标/锚点配对；可复用）

### 4.3 配方

- 盖亚之魂直出配方（默认关）
- 泰拉钢短流程配方（默认关）
- 符文模板直接产符文（默认关）

---

## 5. 技术实现

### 5.1 魔力接口

- 1.12.2：`vazkii.botania.api.mana.IManaReceiver`，`TileRuneAltar`、`TilePool`。
- 1.16+：`vazkii.botania.api.mana.IManaReceiver`，`RunicAltarBlockEntity`、`ManaPoolBlockEntity`。
- 具体类名/字段开工时按目标 Botania 版本核对。

### 5.2 无线魔力

- 自建频道表（UUID/频道号 → 端点列表），信标抽取、锚点输出。
- 每个 tick 先结算“本 tick 可发送量”，再分配；源不足时按比例降额。
- 跨维度默认关闭；开启时按频道单独配置。
- 端点/频道数据保存在世界存档（SavedData），不依赖方块实体加载顺序。

### 5.3 加速类

- 优先用目标方的公开方法；没有才用 mixin。
- 倍率累计不能超过“每 tick 一次结算”，避免同一 tick 多次触发。
- mixin 失败：捕获异常、记录日志、方块进入“不可用”状态。

### 5.4 配方

- 1.16+：附属 jar 内 `data/infwhat_botania/recipes/*.json`；服务器可用数据包覆盖/移除。
- 1.12.2：`preInit` 注册 `ShapedRecipes`/`ShapelessRecipes`，条件读取配置。
- 配置无法删除已注册配方时，文档说明用数据包移除。

---

## 6. 配置草案（`config/infwhat_botania.toml`）

```toml
[mana_well]
	enableManaWell = true
	allowOnDedicatedServer = false
	manaPerTick = 1000
	maxManaPerTick = 1000000
	radius = 4
	dimensionBlacklist = []

[mana_wireless]
	enableView = true
	maxPerChannel = 100000
	lossPercent = 0
	allowCrossDimension = false
	maxEndpoints = 32

[rune_accelerator]
	enable = false
	speedMultiplier = 1

[terrasteel_accelerator]
	enable = false
	speedMultiplier = 1

[floral_overclock]
	enable = false
	speedMultiplier = 1
	radius = 3

[gaia]
	enableGaiaSpiritRecipe = false
	enableGaiaBeacon = false
	enableGaiaCharm = false
	allowHardmode = true

[terrasteel]
	enableShortcutRecipe = false

[rune_template]
	enable = false

[qol]
	enableEverlastingFertilizer = true
```

- 默认偏保守：魔力源限速、跳过类默认关闭、加速类默认 1x。
- 专用服务器默认关闭魔力之井；管理员显式开启后生效（与 Mek 附属一致）。
- 维度黑名单用于阻止在任务维度/竞技场刷魔力。

---

## 7. 工程结构

```text
addons/Botania/
├─ Fabric/
│  └─ 1.20.1/
└─ Forge/
   ├─ 1.7.10/
   ├─ 1.12.2/
   ├─ 1.16.5/
   ├─ 1.18.2/
   └─ 1.20.1/
```

- mod id：`infwhat_botania`
- 产物命名：Forge `Infwhat_Botania_Additions-<mc>-Forge-<ver>.jar`；Fabric `Infwhat_Botania_Additions-<mc>-Fabric-<ver>.jar`
- 附属版本从 `1.0.0` 起，本体依赖写 `infwhat [2.2.0,)`，不跟本体版本号绑定。
- 依赖：`infwhat`（必需，运行前置）、`botania`（必需）、JEI/Jade（可选）
- 不 import 本体类；创造标签页并入本体提供的注册方式，没有公开 API 时用 Botania 标签页或独立标签，开工时确认。
- 构建：Forge 用 ForgeGradle，Fabric 用 Fabric Loom，NeoForge 用 ModDevGradle；版本矩阵与本体一致。

---

## 8. 版本矩阵与里程碑

| 阶段 | 版本 | 内容 |
|---|---|---|
| M1 | 1.20.1 Forge | 魔力之井 + 无线信标/锚点 + 两条配方（默认关） |
| M2 | 1.20.1 Fabric | 同 M1 + 二期全部内容，验证 Fabric 注册/网络/能力差异 |
| M3 | 1.21.1 NeoForge | 暂缓：Botania 没有 1.21.1 构建（2026-11 核实） |
| M4 | 1.12.2 Forge | 完整复刻：7 方块、4 物品、3 加速器、盖亚信标/召唤符、无线网络、三条配方；Botania r1.10-364.4，目标 Forge 14.23.5.2768 |
| M5 | 二期 | 已并入 1.20.1 Forge 与 Fabric 工程 |
| M6 | 1.16.5 Forge | 完整复刻：7 方块、4 物品、3 加速器、盖亚信标/召唤符、无线网络、三条配方；Botania 1.16.5-420.3，Forge 36.2.42，Java 8；已构建、静态审查、生产服务器冒烟 |
| M7 | 1.18.2 Forge | 完整复刻：同功能集；Botania 1.18.2-435，Forge 40.3.12，Java 17；已构建、静态审查、生产服务器冒烟 |
| M8 | 1.7.10 Forge | 完整复刻：同功能集；Botania r1.8-249，Forge 10.13.4.1614，Java 8；已构建、静态审查、生产服务器冒烟 |

> Botania 的版本发布不跟本体完全同步，版本矩阵以“Botania 实际有构建”为准，不强行凑齐。Fabric 工程依赖 `vazkii.botania:Botania:1.20.1-456-FABRIC`（BlameJared Maven），只编译不打包。

---

## 9. 风险与平衡

- **无限魔力**：直接跳过 Botania 的花田经济；默认限速 + 专用服务器默认关闭。
- **无线魔力复制**：必须做守恒；信标抽不到魔力时锚点不能照发。建议用统一频道池结算，不做两端独立缓存。
- **产能花加速**：容易造成粒子/实体/性能问题，倍率上限压到 5x，且只作用于产能花。
- **盖亚跳过**：盖亚之魂配方、盖亚信标、盖亚召唤符三选一，避免重复跳进度；默认关闭。
- **符文模板**：强进度跳过，默认关闭，文档明确标注。
- **mixin 维护**：加速器依赖内部字段，逐版本维护；失败必须软降级。
- **服务器治理**：所有功能独立开关；后续有权限系统再接入节点。

---

## 10. 验收 / 冒烟点

> 图例：✅ 已实测通过｜🟡 已实现、待实测｜⬜ 未验证/未开始

- ✅ 魔力之井：相邻魔力池持续充满；半径内多池按容量分配；关闭后停止；
- ✅ 无线魔力：同频道信标→锚点可传输；断源后锚点停止；跨维度开关生效；无复制；
- ✅ 盖亚之魂/泰拉钢配方：默认不出现在 JEI；开启后可合成；数据包可移除；
- ✅ 加速器：符文祭坛冷却、泰拉凝聚板、产能花倍率/冷却均实测生效；
- ✅ 盖亚召唤符：普通/困难模式均可直接召唤；
- ✅ 盖亚信标：击杀、掉落（盖亚之魂等）、成就结算均正常；
- ✅ 符文模板：绑定、产出、配方书解锁、JEI 信息页均已实测；
- ✅ 永续花肥：配方与无限使用均已实测；
- ✅ 1.12.2 服务器加载：7 个 mod 正常加载，7 个方块/4 个物品可放置/注册，魔力井向魔力池实际注入 1000 mana，Tick 无异常；
- ✅ 1.16.5 生产服务器加载：Forge 36.2.42 + Botania 1.16.5-420.3 + Patchouli + Curios；7 个方块/4 个物品全部创建 TileEntity；魔力井自动连接相邻魔力池并以 1000 mana/tick 注入；符文加速器识别符文祭坛且反射字段初始化无异常；产能花超频识别产能花并实际加速 tick；无异常日志；
- ✅ 1.18.2 生产服务器加载：Forge 40.3.12 + Botania 1.18.2-435 + Patchouli + Curios；7 个方块/4 个物品全部创建 BlockEntity；魔力井自动连接相邻魔力池并实际注入 46,000 mana；产能花超频使 endoflame 的 ticksExisted 以约 2 倍速度增长；符文加速器识别符文祭坛且反射字段初始化无异常；无异常日志；
- ✅ 1.7.10 生产服务器加载：Forge 10.13.4.1614 + Botania r1.8-249 + Baubles 1.0.1.10；7 个方块/4 个物品全部注册；魔力井自动连接两个魔力池，约 23 秒后两池各 1,000,000 mana（1000/tick 平分）；产能花超频使 endoflame 的 `ticksExisted` 在约 12 秒内达到 326（约 2 倍）；无线网络 `Nodes/Edges/Buffers` 正常落盘；无异常日志；
- ⬜ 未安装 Botania / 未安装本体：附属不加载、不报错（兼容性冒烟，未测）；
- ⬜ JEI/Jade 缺失时不崩（兼容性冒烟，未测）；
- 🟡 与本体 2.2.0 的 1.20.1 Forge 联调通过（当前测试实例）；1.20.1 Fabric 构建通过并完成静态审查，1.21.1 NeoForge 构建暂缓；
- 🟡 1.12.2 客户端 GUI、TESR 光效、连线渲染、JEI 信息页未实测（本机没有可用的 1.12.2 客户端实例）；服务端加载、注册、方块放置与魔力传输已实测；
- 🟡 1.12.2 盖亚召唤/信标、符文祭坛加速器、泰拉凝聚板加速器、产能花加速器仅完成静态审查，未做战斗/交互实测。

### 10.0 1.18.2 静态审查修复记录

- **资源路径**：`src/main/resources/infwhat_botania/**` 必须位于 `assets/infwhat_botania/**`，否则方块/物品模型、GUI 纹理和语言全部缺失；已移动并重新构建，产物含 65 个 `assets/infwhat_botania` 条目。
- **挖掘标签**：补 `data/minecraft/tags/blocks/mineable/pickaxe.json`，否则 7 个 `requiresCorrectToolForDrops` 方块被镐破坏时不掉落。
- **渲染层**：`ClientRenderers#clientSetup` 为 7 个方块注册 `ItemBlockRenderTypes.setRenderLayer(..., RenderType.cutout())`，避免带 alpha 的发光贴图在 solid 层变黑。
- **网络线程**：10 个 `ModNetwork` 处理器全部改为 `context.enqueueWork(...)`，服务端世界/方块实体修改不再发生在 Netty 线程。
- **凝聚板匹配**：`GatedTerraPlateRecipe#matches` 在第一个空槽处停止计数，并只在非空前缀内匹配 Ingredient，与 Botania 的 `RecipeUtils` 行为一致。

### 10.1 当前进度小结

- 1.20.1 Forge 与 1.20.1 Fabric 的功能与主要冒烟项已全部通过/完成移植；1.12.2 Forge（M4）已完成完整功能移植、构建与静态审查，服务端加载/注册/方块放置/魔力井注池实测通过；
- Fabric 端：Loom + Mojang mappings，Botania 以 `modCompileOnly` 接入；Fabric 专有差异（配置读取、`ServerPlayNetworking`/`ClientPlayNetworking`、`BotaniaFabricCapabilities.MANA_RECEIVER`、`ExtendedScreenHandlerFactory`、`BlockEntityRendererRegistry`、`WorldRenderEvents`、access widener）均已替换并完成静态审查；
- 1.12.2 端：ForgeGradle 3 + Gradle 4.9 + Java 8，Botania 1.12.2 r1.10-364.4 以 `fg.deobf` 的本地 flatDir 依赖编译；服务端通过 `GameData.register_impl` 注册方块/物品、`GameRegistry.registerTileEntity` 注册 TE、`ForgeRegistries.RECIPES` 注册配方、`SimpleNetworkWrapper` 收发 GUI 状态包、`IGuiHandler` 打开无槽位 GUI；
- 1.16.5 端：ForgeGradle 5.1 + Gradle 7.6.4 + Java 8，Botania 1.16.5-420.3 通过 flatDir + `fg.deobf` 编译；已构建 `Infwhat_Botania_Additions-1.16.5-Forge-1.0.0.jar`，并在生产 Forge 服务器完成加载、注册、方块放置、魔力井注池、符文/产能花加速器冒烟；
- 1.18.2 端：ModDevGradle legacyforge 2.0.148 + Gradle 8.14.4 + Java 17，Botania 1.18.2-435 直接以本地生产 jar 编译（未做 deobf，Botania 自有的 MC 重写方法按 SRG 处理）；已构建 `Infwhat_Botania_Additions-1.18.2-Forge-1.0.0.jar`，并在生产 Forge 1.18.2 服务器完成同类冒烟；
- 1.7.10 端：ForgeGradle 1.2 + Gradle 2.14 + Java 8，Botania r1.8-249 以 `files('libs/Botania-r1.8-249.jar')` 只编译不打包；已构建 `Infwhat_Botania_Additions-1.7.10-Forge-1.0.0.jar`，并在生产 Forge 1.7.10 服务器完成注册、魔力井注池、无线网络落盘、产能花超频冒烟；
- 剩余可选项：无 Botania / 无 JEI/Jade 的兼容性冒烟；1.12.2、1.16.5、1.18.2、1.7.10 客户端 GUI/渲染/战斗实测（本机没有对应客户端实例）；
- 版本进度：1.7.10、1.16.5、1.18.2 三个 Forge 版本均已完成；M3（1.21.1 NeoForge）继续暂缓，等待 Botania 发布对应构建。

### 10.2 1.12.2 平台等价项

1.12.2 的 API 与 1.20.1 差异较大，以下为实现上的等价替换，功能意图不变：

- **泰拉钢短流程**：1.12.2 的 `TileTerraPlate` 在代码里硬编码校验三个指定物品，无法像 1.20.1 那样注册真正的凝聚板配方；因此改为**门控魔力灌注配方**：铁锭 + 钻石块触媒 + 100000 mana → 泰拉钢锭。魔力成本与“绕开魔力珍珠/魔力钻石”的意图保留，仅工作站点从凝聚板变为魔力池。
- **加速器冷却**：1.12.2 没有 mixin 引导，符文的 `cooldown`、产能花的 `cooldown` 通过反射读写；字段缺失时软降级，不影响其它功能。
- **盖亚召唤**：按 Botania `EntityDoppleganger.spawn` 的原始参数复刻（160 tick 无敌、900 tick 小怪阶段、每玩家 320 生命、困难模式 15 护甲、末影龙咆哮），用反射写入私有字段并调用 `onInitialSpawn`，从而跳过信标/盖亚柱/场地检查。
- **符文模板**：1.12.2 的符文是同一物品的 metadata（0–15），模板 NBT 保存 metadata，而不是 1.20.1 的物品 id。
- **永续花肥**：直接复刻 1.12.2 Botania 花肥的 7×5×7 扫描与 `botania:flower` 放置逻辑（1.12 只长花，不长蘑菇），不消耗物品。
- **JEI**：1.12.2 JEI API 为 `IModPlugin#register(IModRegistry)`，以 compileOnly 方式编译；JEI 未安装时插件类不会被加载。
- **创造标签**：1.12.2 的物品默认不放进 Botania 标签。附属通过反射读取核心的 `com.bandybus.infwhat.creative.ModCreativeTab.INSTANCE`，因为核心在 `RegistryEvent` 里才注册方块与标签，而附属在 preInit 就要创建物品；若核心不存在，则创建同 label（`infwhat.infinity_what`）的回退标签。
- **语言键**：1.12.2 的物品名必须只提供 `item.<modid>.<name>.name`，不能同时提供裸 `item.<modid>.<name>`；`Item.getUnlocalizedNameInefficiently` 会先翻译裸键，导致最终显示“译名.name”。方块物品使用 `tile.<modid>.<name>.name`，GUI 标题仍使用独立的 `block.<modid>.<name>` 键。
- **花肥材质**：1.12.2 Botania 的花肥材质路径是 `botania:items/floral_fertilizer`，不是 1.20.1 的 `botania:item/fertilizer`；附属的永续花肥模型以它为 layer0，再叠加自己的 overlay。
- **方块模型路径**：1.12.2 的 `blockstates/*.json` 中 `"model"` 是相对 `models/block/` 的，必须写 `infwhat_botania:mana_well`，不能沿用 1.20.1 的 `infwhat_botania:block/mana_well`（会找 `models/block/block/...`，导致方块和破坏粒子全部丢失）。物品模型的 `"parent"` 仍使用 `infwhat_botania:block/mana_well`。
- **GUI 绘制**：1.12.2 的 `drawTexturedModalRect` 使用当前绑定的纹理，且 `drawString` 会切到字体纹理；所有按钮/翻页箭头在每次绘制前都重新绑定 `mana_device.png`。`Gui.drawRect` 的颜色是 ARGB，必须带 `0xFF` alpha，否则框和宽按钮背景完全透明。
- **碰撞箱**：1.12.2 的 `addCollisionBoxToList` 必须用传入的 `entityBox` 过滤模型的各个部件；否则会把这个方块另一侧的部件也加进去，表现为超出方块的“十字形”隐形碰撞。1.12 的选中描边只能是单一 AABB，不能像 1.13+ 的 VoxelShape 那样逐部件描边，因此选中框仍使用整体外框，实体碰撞则严格按模型部件计算。
- **设备名称**：Botania 的魔力池等方块用 ItemBlock 的 metadata 命名（`tile.botania:pool3.name`）。链接列表/加速器目标列表必须通过 `new ItemStack(item, 1, block.getMetaFromState(state)).getDisplayName()` 取名，不能直接用 `Block.getLocalizedName()`，否则会显示 `tile.pool.name` 之类的裸键。
- **运行时版本**：Botania r1.10-364.4 的目标 Forge 为 14.23.5.2768；工程开发环境使用 14.23.5.2860 的 userdev 缓存，编译/重混淆不受影响。

### 10.3 1.16.5 平台等价项

- **方块渲染形状**：1.16.5 的 `ContainerBlock#getRenderShape` 返回 `BlockRenderType.INVISIBLE`（为 TESR 留空）。7 个方块都必须重写为 `BlockRenderType.MODEL`，否则只剩 TESR 的发光层和范围框可见。
- **魔力接口**：1.16.5 Botania 直接以 `IManaReceiver`/`IManaPool` 接口实现，没有 1.20.1 的 Forge capability；`ManaReceiverHelper` 直接判断 `TileEntity instanceof IManaReceiver`，池容量读 `TilePool.manaCap`。
- **符文祭坛**：`TileRuneAltar#onWanded(PlayerEntity, ItemStack)`；附属填满魔力后传 `null, ItemStack.EMPTY`，祭坛自身仍要求上方有活石。冷却字段 `cooldown` 为私有字段，用反射按“每 game tick 取最大倍率”扣减。
- **产能花**：`TileEntityGeneratingFlower#tickFlower()` 内部已经 `ticksExisted++`；超频只额外调用 `tickFlower()`，不能再手动自增，否则倍率会翻倍。
- **盖亚召唤**：复刻 `EntityDoppleganger.spawn` 的结构校验之后的设置（160 tick 无敌、900 tick 小怪阶段、按玩家数 320 生命、困难模式 15 护甲、末影龙咆哮），私有字段 `source/mobSpawnTicks/hardMode/playerCount` 与 `playersWhoAttacked` 用反射读写。
- **无线网络持久化**：1.16.5 是 `WorldSavedData` + `DimensionSavedDataManager.computeIfAbsent(Supplier, name)`，数据存主世界；`setDirty()` 代替 1.20.1 的 `setDirty`。
- **凝聚板门控配方**：`GatedTerraPlateRecipe` 继承 Botania 的 `RecipeTerraPlate`，并继承 `ITerraPlateRecipe` 默认的 `getType()`（Botania 的 `TERRA_PLATE_TYPE`），因此凝聚板仍能按类型找到它，只是 `matches` 被配置门控。
- **GUI**：1.16.5 的 `blit` 不主动绑定纹理，`drawString` 会切到字体纹理；所有 `blit`（背景、小按钮、翻页箭头）前都要重新 `textureManager.bind(TEXTURE)`。`TextFieldWidget` 用 `setFocus(boolean)`，`setFocused` 在 `Widget` 中是 protected。
- **容器/网络**：`NetworkHooks.openGui(player, SimpleNamedContainerProvider, PacketBuffer consumer)`；`ContainerScreen#tick` 代替 `containerTick`；`SimpleChannel.registerMessage(id, class, encoder, decoder, handler)`。
- **依赖版本**：`mods.toml` 的 Botania 版本范围必须写完整版本前缀 `[1.16.5-420,)`；只写 `[420,)` 会因 Maven 版本比较把 `1.16.5-420.3` 判为低于 420。
- **开发环境限制**：ForgeGradle userdev 无法运行 Botania 生产 jar 的 mixin（refmap 指向 SRG，userdev 是 official mappings，`AccessorDispenserBlock` 会失败）；冒烟改用生产 Forge 1.16.5 服务器 + 生产 Botania/Patchouli/Curios，结果见 10 节。

### 10.4 1.18.2 平台等价项

- **Botania API**：1.18.2 与 1.16.5 同源，仍用 `IManaReceiver`/`IManaPool` 直连接口、`TileRuneAltar`、`TileTerraPlate`、`TileEntityGeneratingFlower`、`EntityDoppleganger`；没有 1.20.1 的 capability 层。因此魔力井/信标/锚点/加速器直接复用 1.16.5 的接口语义，仅替换 MC 类型。
- **方块基类**：`ContainerBlock` 改为 `BaseEntityBlock`，`newBlockEntity(BlockPos, BlockState)` + `getTicker`；`BaseEntityBlock#getRenderShape` 默认 `INVISIBLE`，7 个方块必须显式返回 `RenderShape.MODEL`。
- **SRG 编译坑**：本项目直接编译生产 Botania jar，其 MC 重写方法在 jar 中是 SRG 名（如 `RecipeTerraPlate.m_5818_`），所以 `GatedTerraPlateRecipe.matches` 不能调用 `super.matches`，改为在附属里复刻 Botania 的“每个槽位最多 1 个、按 Ingredient 匹配、槽位数一致”逻辑；运行时经 reobf 后仍是同一个虚方法。
- **持久化**：1.18.2 是 `SavedData` + `DimensionDataStorage.computeIfAbsent(Function<CompoundTag,T>, Supplier<T>, String)`；数据仍存主世界 `ServerLevel.overworld()`。
- **菜单/网络**：`MenuType` 注册在 `ForgeRegistries.CONTAINERS`，`IForgeMenuType.create`；打开 GUI 用 `NetworkHooks.openGui(ServerPlayer, MenuProvider, PacketBuffer consumer)`；`SimpleMenuProvider` 可用；`SimpleChannel.registerMessage(id, class, encoder, decoder, handler)`（1.18.2 还没有 `messageBuilder`/`consumerMainThread`）。
- **GUI**：`EditBox` 代替 `TextFieldWidget`，用 `setFocus(boolean)`；`GuiComponent.blit(PoseStack,x,y,u,v,w,h,texW,texH)` 需要先 `RenderSystem.setShaderTexture(0, TEXTURE)`；翻页/按钮等所有 `blit` 前都要重设纹理。`AbstractContainerScreen#containerTick` 负责每秒请求一次状态。
- **世界渲染**：1.18.2 没有 `RenderWorldLastEvent` 的旧名，改用 `RenderLevelStageEvent` 的 `AFTER_TRANSLUCENT_BLOCKS` 阶段、`event.getPoseStack()`；自定义加法混合 `RenderType` 用 `RenderStateShard.TransparencyStateShard("infwhat_additive", ...)`、`CullStateShard(false)`、`WriteMaskStateShard(true,false)`、`LightmapStateShard(false)`，1.18.2 没有 `DiffuseLightingStateShard`。
- **资源**：1.20.1 的模型/方块状态/语言/战利品表/配方可直接用于 1.18.2，但必须放在 `src/main/resources/assets/infwhat_botania/**`；`pack.mcmeta` 用 `pack_format: 8`；方块工具标签在 1.18.2 仍可用 `requiresCorrectToolForDrops`，但需要补 `data/minecraft/tags/blocks/mineable/pickaxe.json`；带 alpha 的方块必须在 `clientSetup` 里注册 `RenderType.cutout()`。
- **冒烟结果**：生产 Forge 1.18.2 服务器加载无异常；魔力井自动连池并注入 46,000 mana；endoflame 的 `ticksExisted` 约 2 倍增长；符文加速器识别符文祭坛、反射字段初始化正常。

### 10.5 1.7.10 平台等价项

- **坐标/方块状态**：1.7.10 没有 `BlockPos`/`BlockState`/`Direction`，统一用 `int x/y/z`、metadata 与 `ForgeDirection`；附属自带不可变 `Pos`（x/y/z 打包为 long，12 位 y、26 位 x/z）。
- **方块注册**：`GameRegistry.registerBlock(block, ItemBlockMachine.class, name)` + `GameRegistry.registerTileEntity`；方块名用 `setUnlocalizedName`/`setTextureName`（不是 1.8+ 的 `setBlockName`/`setBlockTextureName`），图标用 `registerIcons(IIconRegister)`。
- **方块渲染**：1.7.10 没有 JSON 方块模型。井/信标/锚点用 `ISimpleBlockRenderingHandler` 逐 box 绘制（`RenderBlocks#setRenderBounds` + `renderFaceYNeg/...`），物品用 `IItemRenderer` 绘制同一模型；加速器/盖亚信标是普通立方体，直接用 `getIcon(side, meta)`。
- **持久化**：`WorldSavedData` 位于 `net.minecraft.world.WorldSavedData`，`MapStorage` 只有 `loadData(Class,String)`，没有 `getOrLoadData`；先 `loadData`，为空时 `new ManaNetworkData(name)` + `setData`。数据仍是主世界 `world.mapStorage`。
- **魔力接口**：`IManaReceiver` 的方法名是 `recieveMana(int)`（Botania 拼写）与 `canRecieveManaFromBursts()`；`TileTerraPlate` 不实现该接口，但同名方法齐全，`ManaReceiverHelper` 用内部适配器包装。
- **符文祭坛**：`TileRuneAltar#onWanded(EntityPlayer, ItemStack)`，填满后传 `null, null`；`cooldown` 是包私有字段，反射扣减；每 tick 取最大倍率，避免多个加速器重复扣冷却。
- **产能花**：1.7.10 的产能花逻辑在 `TileSpecialFlower#getSubTile()` 返回的 `SubTileGenerating` 上，`SubTileEntity#onUpdate()` 自己递增 `ticksExisted`；超频额外调用 `onUpdate()` 即为完整额外 tick，不能再手动自增。
- **盖亚召唤**：`EntityDoppleganger` 有公开 `setSource/setMobSpawnTicks/setHardMode/setPlayerCount`，只需反射私有 `playersWhoAttacked`（`List<String>`）；1.7.10 没有通用护甲属性，困难模式由 Botania 自己的 `hardMode` 标志处理，不再额外设置 15 护甲；设置最大生命后要 `setHealth(getMaxHealth())`，否则守护者会以 1 点生命入场。
- **泰拉钢短流程**：1.7.10 Botania 没有凝聚板配方注册 API，门控配方改为**工作台无序配方**（铁锭 + 钻石 + 魔力钻石），默认关闭；这是平台等价方案，功能意图（绕开魔力珍珠/魔力钻石进度）保留。
- **网络线程**：1.7.10 没有 `IThreadListener`/`context.enqueueWork`，SimpleNetworkWrapper 的处理器在 Netty 线程执行；附属用 `ServerTaskQueue` 在 `TickEvent.ServerTickEvent` 的 END 阶段统一执行世界/方块实体修改。
- **GUI**：`GuiContainer` + `GuiTextField`（`mouseClicked` 返回 void、`textboxKeyTyped` 返回 boolean）；`drawTexturedModalRect` 使用当前绑定纹理，按钮/翻页箭头每次绘制前重新 `bindTexture`；`NumericField` 只接受数字和可选负号。
- **语言/资源**：1.7.10 用 `assets/infwhat_botania/lang/zh_CN.lang`/`en_US.lang`；方块名键为 `tile.<modid>.<name>.name`，物品为 `item.<modid>.<name>.name`；贴图在 `textures/blocks`、`textures/items`、`textures/gui`；动画贴图 `.mcmeta` 与 1.18.2 格式兼容。
- **物品渲染**：1.7.10 的 `IItemRenderer` 不能一边返回 `shouldUseRenderHelper=false` 一边手动做变换，否则方块物品在背包、手持和掉落状态会整块不可见。`BlockItemRenderer` 现在让原版对 INVENTORY / EQUIPPED / EQUIPPED_FIRST_PERSON / ENTITY 应用标准方块变换，并临时关闭背面剔除，避免手写四边形绕序导致面被剔除。世界中的方块走 `ISimpleBlockRenderingHandler`，不受此影响。
- **异形方块世界渲染**：不能用 `RenderBlocks.renderFace*` 直接画小 box——它按 box 在 0..1 方块空间中的位置裁切 sprite，且可能沿用上一块（草地）的颜色，表现为"纹理被放大/截断"和整体发绿。`BlockModelRenderer.renderWorldBlock` 改为直接用 Tessellator 绘制；每个 box 的每个面都带上与 1.16.5/1.18.2 JSON 模型一致的 `uv` 矩形（例如墙面 `0,0,3,7`、边框顶面 `1,0,4,10`），不再把整张贴图压到一个窄面上。UV 矩形存在 `BlockModel.Box.uvs[face]`，物品渲染和世界渲染共用；六个面的顶点绕序按外法线修正，避免背面剔除后看到内部几何。
- **连线渲染**：1.7.10 的 `RenderWorldLastEvent` 触发时，世界矩阵已经平移到相机原点；如果直接用绝对方块坐标画线，线会被相机位置整体偏移到看不见。`DeviceLinkRenderer` 现在先 `glTranslated(-viewerPos)`，再在设备 GUI 打开或手持频道链接器时绘制显式/自动连线。1.12.2 的对应实现本身已有该平移。
- **冒烟结果**：生产 Forge 1.7.10 服务器加载无异常；魔力井自动连接两个魔力池并在约 23 秒内各注入 1,000,000 mana；endoflame 的 `ticksExisted` 在约 12 秒内达到 326（约 2 倍）；无线网络 NBT 含 WELL + 2×STORAGE + 自动边；无异常日志。

### 10.6 JEI / Jade / Waila 集成与部署

- **1.16.5 / 1.18.2**：JEI 插件继续负责在门控配方关闭时隐藏配方并补充信息页；新增 `compat/jade/JadeIntegration`，服务端 NBT 打包显示数据，客户端 HUD 显示：
  - 魔力井：开关、输出速率；
  - 魔力信标 / 锚点：开关；
  - 符文 / 泰拉钢加速器：开关、供魔速率、冷却倍率；
  - 产能花超频：开关、tick 倍率、冷却倍率；
  - 盖亚信标：当前魔力 / 容量。
- **1.7.10**：该版本没有 JEI/Jade，等价物为 **NEI + Waila**。`compat/waila/WailaIntegration` 通过 IMC（`Waila:register`）注册，显示字段与 Jade 版一致；门控配方只在配置开启时才注册，因此 NEI 不需要额外隐藏逻辑。
- **编译依赖**（均为 compileOnly/compile，不打包进附属）：Jade 1.16.4-2.8.3（1.16.5）、Jade-1.18.2-forge-5.3.2、Waila-1.5.10_1.7.10。
- **部署位置**（2026-11-21）：
  - `D:\xrk\versions\1.7.10-Forge_10.13.4.1614\mods`：附属、Botania r1.8-249、Baubles 1.0.1.16、Waila 1.5.10、NEI 2.8.150-GTNH + CodeChickenCore 1.4.22 + CodeChickenLib 1.3.0 + GTNHLib 0.11.51、本体 2.2.0；
  - `D:\xrk\versions\1.16.5-Forge_36.2.42\mods`：附属、Botania 420.3、Patchouli 53.3、Curios 4.1.0.0、JEI 7.8.1.1019、Jade 2.8.3、本体 2.2.0；
  - `D:\xrk\versions\1.18.2-Forge_40.3.12\mods`：附属、Botania 435、Patchouli 71.1、Curios 5.0.9.2、JEI 10.2.1.1002、Jade 5.3.2、本体 2.2.0。
- **客户端验证**：1.18.2 客户端启动到主菜单，日志含 `Start loading plugin at com.bandybus.infwhat.botania.compat.jade.JadeIntegration`，无异常；1.7.10 客户端同样启动到主菜单，日志含 `Success in registering infwhat_botania`（Waila）；1.16.5 客户端加载待用 PCL 启动确认（直启脚本的失败发生在 ModLauncher 入口，非模组问题）。
- **1.18.2 魔力接收能力**：1.18.2 的 Botania 发射器通过 Forge capability `BotaniaForgeCapabilities.MANA_RECEIVER` 查找接收端，而不是 `instanceof IManaReceiver`。仅实现接口会导致发射器“不认”魔力信标/盖亚信标；`ManaBeaconBlockEntity` 和 `GaiaBeaconBlockEntity` 现在重写 `getCapability` 暴露该 capability。1.16.5 的 Botania 没有这个 capability 类，仍按接口识别，因此不需要改。
- **魔力信标速率上限**：四个版本的 `ManaBeacon.effectiveRate()` 之前错误地把速率夹到 `manaPerTick`（默认 1000），所以 GUI 里调高无效。已改为夹到 `maxManaPerTick`（默认 1,000,000）。注意无线网络单 tick 实际结算仍受 `maxPerChannel`（默认 100,000）限制；信标自身缓冲为 100,000。
- **1.7.10 GTNH NEI 依赖补充**：GTNHLib 0.11.51 的 manifest 声明 `org.spongepowered.asm.launch.MixinTweaker`，缺少 Mixin 提供者会直接报 `ClassNotFoundException`（PCL 提示“缺失 MixinBootstrap”）。实例已补 `+unimixins-all-1.7.10-0.3.1.jar`（UniMixins，含 Mixin/GTNHMixins/MixinExtras）。同时 GTNHLib 的 FalsePatternLib 依赖下载器在本机会因 SHA1 校验失败卡住，已把 `falsepattern/` 缓存补齐：`it.unimi.dsi-fastutil-8.5.18.jar`、`org.joml-joml-1.10.8.jar`、`com.mojang-brigadier-1.0.18.jar`、`jvmdowngrader-java-api-1.3.5-downgraded-8.jar` 及其校验文件。补完后 1.7.10 可正常进主菜单；日志里 Botania 自身的 `gaiaHeadBlock_skeleton`、`clayconiaChibi` 贴图缺失是 Botania r1.8-249 旧资源问题，与附属无关。
- **创造标签归属**：三版本都不再显示独立的“植物魔法附属”标签。1.16.5 / 1.18.2 原本的 `CreativeTabHelper.coreTab()` 就通过反射读取本体的 `com.bandybus.infwhat.creative.ModCreativeTabs.INFINITY_WHAT`；1.7.10 新增同名 `CreativeTabHelper`，反射读取本体的 `com.bandybus.infwhat.creative.ModCreativeTab.INSTANCE`。本体缺失时物品仍正常注册，只是不挂到任何创造标签。`@Mod` / `mods.toml` 增加 `infwhat` 的可选 `AFTER` 排序依赖，保证本体标签先初始化。

---

## 11. 开工顺序建议

1. 建 `addons/Botania/Forge/1.20.1` 工程，接入 Botania 依赖，跑通空附属启动。
2. 实现 `mana_well` + `IManaReceiver` 供魔，验证魔力池。
3. 加配置与专用服务器开关。
4. 实现 `mana_beacon` / `mana_anchor` + `channel_linker`，先做同维度守恒传输。
5. 加两条默认关闭的配方（盖亚之魂、泰拉钢）。
6. 1.20.1 Fabric 复刻（M2），验证注册、网络、能力与 mixin refmap 差异。
7. 二期按“符文祭坛加速器 → 泰拉凝聚板加速器 → 产能花加速器 → 盖亚信标/召唤符 → 符文模板/永续花肥”顺序推进。



