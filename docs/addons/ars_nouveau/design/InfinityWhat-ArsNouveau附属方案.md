# Infinity What × Ars Nouveau（新生魔艺）附属方案

> 日期：2026-11-18
> 状态：功能完成（1.20.1 Forge）；使魔契约的召唤、配置开关、颜色切换已实机验证；炮塔核心已移出；荒野护符移出到本体下一版；旧档迁移不适用（本附属从未发布）
> 目标：做一个可配置的 Ars Nouveau 联动附属，把“魔源生产、仪式读条、法术解锁、附魔/灌注等待、使魔绑定”这些重复流程变成可跳过的“轮椅”。内容量：**7 个 MVP + 1 个二期 + 1 个 QoL，共 9 项**。

---

## 1. 定位与原则

- 附属只依赖 Ars Nouveau 与 Infinity What 本体，本体不感知 Ars。
- 不 import 本体核心类（沿用 Mek 附属做法），本体只做运行前置。
- 所有“跳过”类功能默认关闭或低倍率，服务器可整体禁用。
- 优先用 Ars 公开 API（Source / Ritual / Spell / Mana）；只有“加速读条”这类必须碰内部状态的才用 mixin，失败时软降级。
- Ars 的门槛是**魔源产量、仪式时间、法术知识、附魔/灌注配方、炮塔补料、使魔获取**，方案围绕这六点设计。

---

## 2. 功能总表

| # | 名称 | 类型 | 解决的痛点 | 轮椅分类 | 阶段 |
|---|---|---|---|---|---|
| 1 | 魔源之泉 `source_well` | 方块 | 魔源生产慢、占地方 | 时间压缩 + 自动化 | MVP |
| 2 | 魔源信标 `source_beacon` | 方块 | 魔源中继/布线 | 自动化代劳 | MVP |
| 3 | 魔源锚点 `source_anchor` | 方块 | 无线接收端 | 自动化代劳 | MVP |
| 4 | 全知法书 `omniscient_spellbook` | 物品 | 法术/雕文解锁 | 知识直给 | MVP |
| 5 | 强化仪式火盆 `better_ritual_brazier` | 方块 | 仪式读条 | 时间压缩 | MVP |
| 6 | 火盆升级 `ritual_brazier_upgrade` | 物品 | 升级原版火盆、保留仪式 | 操作简化 | MVP |
| 7 | 奥术加速器 `arcane_accelerator` | 方块 | 火盆/附魔装置/灌注室读条 | 时间压缩 | MVP |
| 8 | 使魔契约 `familiar_pact` | 物品 | 使魔绑定仪式/材料 | 条件豁免 | 二期 |
| 9 | 无限魔力之环 `mana_ring` | 物品 | 玩家魔力耗尽 | 风险/资源简化 | QoL |

> 已移出：
> - 炮塔核心 `turret_core`：不做；
> - 荒野战利品护符 `wilden_trophy`：标记给本体 Infinity What 下一版的“掉落物概率篡改者”，不在本附属实现。

> 2/3 共用频道链接器 `channel_linker`，不单独计入 13 项。

---

## 3. 各功能设计

### 3.1 魔源之泉 `source_well`（MVP）

- 一个方块，持续向相邻/半径内的 `ISourceTile`（魔源罐、中继、仪式火盆、炮塔等）注入 Source。
- GUI：速率（Source/tick）、半径（1–8）、六面开关、红石开关。
- 只做“供源”，不改 Ars 的 Source 网络规则。
- 默认 100 Source/tick，上限 10,000；专用服务器默认关闭。

### 3.2 魔源信标 / 魔源锚点（MVP）

- `source_beacon`：从相邻魔源罐或魔源之泉抽取 Source，按频道发送。
- `source_anchor`：接收频道 Source，向相邻 `ISourceTile` 输出。
- 频道用 `channel_linker` 配对；支持每频道速率上限、距离损耗（默认 0）、跨维度开关、端点上限。
- 守恒：信标实际抽到多少，锚点才能发多少；源不足时降额，不复制。
- 省掉 Ars 的魔源中继/罐子布线，属于纯操作简化。

### 3.3 全知法书 `omniscient_spellbook`（MVP）

- 一次性/可复用物品，右键解锁全部雕文与法术，或直接给一本“全法术”法书。
- 对应 TC6 的研究解锁，属于知识直给。
- 默认关闭；服务器可用权限/配置限制。

### 3.4 强化仪式火盆 `better_ritual_brazier`（MVP）

不再做外置“加速器”，而是直接提供**更好的仪式火盆**，替换原版火盆：

- 保留 Ars 原版火盆的全部功能、配方与自动化行为。
- 右键打开配置界面，玩家手填**速度倍率**（1–100，默认 1），可分别开启“免魔源”“免材料”。
- 高倍率通过多次推进仪式 tick 实现；倍率只影响进度，不改变仪式产物表。
- Tooltip 固定显示当前倍率与警告：高倍率可能导致仪式步骤重复结算、粒子/音效风暴、产物异常；免材料会跳过进度，建议备份存档。
- 服务器设硬上限并允许整体禁用；专用服务器默认关闭。

### 3.5 火盆升级 `ritual_brazier_upgrade`（MVP）

- 手持升级物品右键**原版仪式火盆**，原地转换为强化火盆。
- 必须保留：正在进行的仪式、已存 Source、火盆的增强/附魔数据；升级过程不打断仪式。
- 默认消耗一个升级物品（可配置为可复用）；破坏强化火盆时按配置掉落“强化火盆”或“原版火盆 + 升级物品”。
- 奥术加速器仍然保留（见 3.6）：不想换火盆的玩家可以直接放加速器，两种方式并存。

### 3.6 奥术加速器 `arcane_accelerator`（MVP）

一个方块同时覆盖三种设备的读条：

- 半径 3 内的仪式火盆（原版/强化）、附魔装置（Enchanting Apparatus）、灌注室（Imbuement Chamber）。
- 每方块倍率 1x–20x，默认 1x；右键打开配置面板，可开关。
- 与强化火盆自带倍率**乘算**，总倍率受服务器上限 `maxSpeedMultiplier` 约束。
- 多个加速器重叠时只有一个生效（最低坐标优先），避免无限叠加。
- 不改变仪式/配方产物表；高倍率同样有重复结算/粒子风暴风险。
- 专用服务器默认关闭，管理员显式开启。

### 3.7 炮塔核心 `turret_core`（已移出）

- 不做。原设计中的“炮塔免 Source / 缩短冷却”不再属于本附属范围。

### 3.8 使魔契约 `familiar_pact`（二期）

- 右键打开 GUI，列出**所有已注册的使魔种类**；
- 每一项同时显示：使魔名称、注册 ID、对应的实体建模预览；
- 玩家选中一个后，再点“确认”，才真正解锁该使魔；
- 默认关闭；配置可限制允许列表，避免无条件全解锁；
- 确认后：未解锁则先解锁，然后**直接在玩家坐标处召唤**这只使魔；已解锁则直接召唤；
- 召唤走 `FamiliarData.getEntity` + `FamiliarSummonEvent` + `setLastSummonedFamiliar`，与 Ars 法术书召唤同一套流程；
- 支持颜色变种的使魔在 GUI 里显示色板：星宝石兽、书龙、德格米、薇克西、旋风精灵；
- 所选颜色写入实体颜色数据后再生成，不额外新增使魔种类；
- 成功召唤后按配置消耗一个契约物品。

> GUI 的“建模预览”用 Ars 现有实体渲染器绘制，不额外做一套模型。

### 3.9 无限魔力之环 `mana_ring`（QoL）

- 佩戴后玩家魔力始终视为满值（或快速回复），可配置回复速率。
- 只影响施法资源，不影响 Source 机器。
- 默认关闭或低回复，避免无限连发。

### 3.10 荒野战利品护符 `wilden_trophy`（移出）

- 不在本附属实现。
- 标记给本体 **Infinity What 下一版**：作为改进版“掉落物概率篡改者”的一部分，而不是 Ars 专属护符。

---

## 4. 方块 / 物品 / 配方清单

### 4.1 方块

- `infwhat_ars:source_well`（魔源之泉）
- `infwhat_ars:source_beacon`（魔源信标）
- `infwhat_ars:source_anchor`（魔源锚点）
- `infwhat_ars:better_ritual_brazier`（强化仪式火盆）
- `infwhat_ars:arcane_accelerator`（奥术加速器）

### 4.2 物品

- `infwhat_ars:omniscient_spellbook`（全知法书）
- `infwhat_ars:ritual_brazier_upgrade`（火盆升级）
- `infwhat_ars:familiar_pact`（使魔契约）
- `infwhat_ars:mana_ring`（无限魔力之环）
- `infwhat_ars:channel_linker`（频道链接器）

### 4.3 配方

- 全知法书、使魔契约、魔力之环等物品的合成配方；
- 可选：魔源宝石短流程配方（默认关，属于材料降级）。

---

## 5. 技术实现

### 5.1 Source 接口

- Ars 的 `ISourceTile` / `SourceManager` / `ISourceProvider` 随版本变动，开工时按目标版本核对。
- 魔源之泉实现 `ISourceTile`，或直接调用接收端的 `addSource`/`setSource`（以实际 API 为准）。
- 无线传输自建频道表（SavedData），先结算“本 tick 可发送量”，再按端点分配。

### 5.2 强化仪式火盆

- 优先继承/复用 Ars 的 `RitualBrazierBlockEntity`：
  - 覆盖/扩展 tick，在每 tick 内按倍率多次推进仪式；
  - 免魔源/免材料通过拦截仪式的消耗路径实现，不改仪式产物表。
- 若该类不可继承，则用自定义方块实体 + mixin 注入 tick/消耗路径；失败时软降级为普通火盆。
- 升级转换：读取原版火盆方块实体的完整 NBT（进行中的仪式、Source、增强数据），替换方块后原样写回，保证仪式不中断。
- 防重复结算：同一 tick 内多次推进时，粒子/音效只播放一次；对“每 tick 只应触发一次”的仪式做单独白名单/黑名单。

### 5.3 Spell / 知识解锁

- 通过 Ars 的 Spell Registry 遍历全部雕文/法术，写入玩家已解锁集合，或直接给一本带全部法术的物品。
- 不改法术数值与配方，只解锁知识。

### 5.4 玩家魔力

- 通过 Ars 的 Mana capability（`IManaCap` 或等价接口）每 tick 补满/快速回复。
- 只影响玩家施法，不影响 Source。

### 5.5 使魔 / 掉落

- 使魔：调用 Familiar Registry 的绑定方法，或模拟绑定仪式的结果。
- 掉落：监听 Ars 荒野生物的掉落事件，按配置补足/必出；不改基础掉率表。

---

## 6. 配置草案（`config/infwhat_ars.toml`）

```toml
[source_well]
	enableSourceWell = true
	allowOnDedicatedServer = false
	sourcePerTick = 100
	maxSourcePerTick = 10000
	radius = 4
	dimensionBlacklist = []

[source_wireless]
	enableView = true
	maxPerChannel = 10000
	lossPercent = 0
	allowCrossDimension = false
	maxEndpoints = 32

[better_brazier]
	enable = true
	allowOnDedicatedServer = false
	maxSpeedMultiplier = 100
	allowFreeSource = false
	allowFreeItems = false
	consumeUpgrade = true

[arcane_accelerator]
	enable = true
	allowOnDedicatedServer = false
	maxSpeedMultiplier = 20
	radius = 3

[familiar_pact]
	enable = false
	consumeOnUse = true
	allowedFamiliars = []          # 空 = 全部已注册使魔

[mana_ring]
	enable = false
	regenPerTick = 100

[spellbook]
	enableOmniscientSpellbook = false
```

- 默认偏保守：魔源限速、跳过类默认关闭、加速类默认 1x。
- 专用服务器默认关闭魔源之泉；管理员显式开启后生效。
- 维度黑名单用于阻止在任务维度/竞技场刷魔源。

---

## 7. 工程结构

```text
addons/Ars Nouveau/
├─ Forge/
│  └─ 1.20.1/
└─ NeoForge/
   └─ 1.21.1/                 # 后续
```

- mod id：`infwhat_ars`
- 产物命名：`Infwhat_Ars_Additions-<mc>-<loader>-<ver>.jar`（与 Botania 附属命名保持一致）
- 附属版本从 `1.0.0` 起，本体依赖写 `infwhat [2.2.0,)`，不跟本体版本号绑定。
- 依赖（全部必需）：
  - `infwhat [2.2.0,)`：本体，运行前置；
  - `ars_nouveau [4.12,)`：联动目标；
  - `bandybus_topolib [0.1.0,)`：魔源网络；
  - `geckolib [4.4.0,)`：Ars 仪式火盆实现 `GeoBlockEntity` 所需；
  - JEI/Jade：无联动，不声明。
- 不 import 本体类；创造标签页并入本体提供的注册方式，没有公开 API 时用 Ars 标签页或独立标签，开工时确认。
- 构建：Forge 1.20.1 用 ModDevGradle legacyforge（与 Botania 附属一致），NeoForge 用 ModDevGradle；版本矩阵与本体一致。

---

## 8. 版本矩阵与里程碑

| 阶段 | 版本 | 内容 |
|---|---|---|
| M1 | 1.20.1 Forge | 魔源之泉 + 无线信标/锚点 + 强化仪式火盆/升级物品 + 奥术加速器 + 全知法书（默认关） |
| M2 | 1.20.1 Forge | 使魔契约 GUI（选择、名字/ID/建模预览、确认解锁）+ 魔力之环 |
| M3 | 1.21.1 NeoForge | 同 M1/M2，验证 NeoForge 注册/事件差异 |
| M4 | 1.19.2 / 1.20.4 | 视 Ars 实际发布情况补齐 |

> 炮塔核心已移出；荒野护符移交给本体 Infinity What 下一版。

> Ars Nouveau 的版本发布不跟本体完全同步，版本矩阵以“Ars 实际有构建”为准。

---

## 9. 风险与平衡

- **无限魔源**：直接跳过 Ars 的魔源经济；默认限速 + 专用服务器默认关闭。
- **无线魔源复制**：必须做守恒；信标抽不到 Source 时锚点不能照发。
- **仪式加速**：强化火盆与奥术加速器都通过多次推进 tick / 临时推进游戏时间实现，容易造成粒子/音效/实体风暴；两者乘算时必须设总倍率上限，且只影响进度不改产物表。
- **全知法书**：强知识跳过，默认关闭；多人服务器建议只给管理员。
- **无限魔力之环**：会让法术连发失去资源约束，默认关闭或低回复。
- **使魔契约**：可能跳过使魔进度，默认关闭，只允许已解锁种类。
- **荒野护符**：只改掉落确定性，不改怪物强度。

---

## 10. 验收 / 冒烟点

- [ ] 未安装 Ars Nouveau：附属不加载、不注册方块、不报错；
- [ ] 未安装本体：附属不加载（硬依赖）；
- [ ] 魔源之泉：相邻魔源罐持续充满；半径内多罐按容量分配；关闭后停止；
- [ ] 无线魔源：同频道信标→锚点可传输；断源后锚点停止；跨维度开关生效；无复制；
- [ ] 全知法书：默认关闭；开启后解锁全部法术；不影响法术数值；
- [ ] 强化仪式火盆：升级原版火盆后保留进行中的仪式/魔源/增强数据；速度倍率生效；tooltip 显示警告；
- [ ] 奥术加速器：对原版/强化火盆、附魔装置、灌注室都生效；与火盆倍率乘算且受总上限约束；多个加速器不叠加；
- [ ] 火盆升级：右键转换不打断仪式；消耗/可复用按配置；破坏掉落正确；
- [x] 使魔契约：GUI 列出全部使魔；每项显示名字、ID、实体建模；选中并确认后直接在玩家坐标召唤；有颜色变种的使魔可选颜色；配置开关生效；
- [ ] 魔力之环：按配置开关，不崩存档；
- [ ] JEI/Jade 缺失时不崩；
- [ ] 与本体 2.2.0 的 1.20.1 Forge / 1.21.1 NeoForge 构建联调通过。

---

## 11. 开工顺序建议

1. 建 `addons/Ars Nouveau/Forge/1.20.1` 工程，接入 Ars 依赖，跑通空附属启动。
2. 实现 `source_well`，验证魔源罐/中继的供源。
3. 加配置与专用服务器开关。
4. 实现 `source_beacon` / `source_anchor` + `channel_linker`，先做同维度守恒传输。
5. 实现 `omniscient_spellbook`（默认关）。
6. 实现强化火盆/升级物品 + 奥术加速器（火盆/附魔/灌注通用），确认总倍率上限。
7. 实现使魔契约 GUI（选择、名字/ID/建模预览、确认解锁）与魔力之环；
8. 1.21.1 NeoForge 复刻 MVP + 使魔契约；
9. 后续版本再评估本体 Infinity What 的“掉落物概率篡改者”，不在本附属做荒野护符。

---

## 12. 实现状态（2026-11-29）

- `familiar_pact`：物品、GUI（名字/ID/实体预览/选中/确认/滚动）、颜色选择、确认网络包、解锁/直接召唤与 cap 同步已实现；召唤、配置开关、颜色切换已实机验证；多人同步仍建议在服务器复测。
- `turret_core`：已移出，不实现。
- `wilden_trophy`：已移出，标记给本体下一版。
- 贴图：`familiar_pact.png` 使用最终版 32×32 羊皮纸图；模型为普通 `item/generated`。
- 旧档迁移：不需要；本附属此前没有 Release，不存在旧世界兼容包袱。
- 依赖：`infwhat`、`ars_nouveau`、`bandybus_topolib`、`geckolib` 均为必需。



