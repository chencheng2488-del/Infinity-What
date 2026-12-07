# Infinity What 2.2.0 第一阶段实施笔记（Control）

> 用途：记录 2026-11-09 起对 2.2.0「Control」的理解、已确认决策、文件级计划与第一至第五阶段实施记录，供后续对话直接复用。
>
> 状态：**第一至第五阶段（模型/迁移、单位切换、GUI 页面、复制器多模式、红石/脉冲/比较器、批量输出、§6 错误提示、防卡顿）已在 1.20.1 Forge、26.3 NeoForge 实施、构建并部署到测试区；1.20.1 Fabric、1.20.2 Fabric、1.20.4 Fabric 与 NeoForge 1.20.1 已完成移植、构建、部署并通过冒烟；Fabric 1.20.6、1.21.1 与 26.3 已通过冒烟；其余 10 个现代 Fabric 分支已移植并构建（未测试）；NeoForge 全部 16 个分支已移植（5 个通过冒烟，其余仅构建）；Fabric 19 个分支全部完成移植（现代分支 16 个中 6 个已冒烟、10 个仅构建，旧 GUI 3 个已冒烟）；Forge 7 个分支均已通过冒烟；现有 43 个分支全部完成移植并通过代表冒烟；另于 2026-11-15 新增 Forge 1.20.2 / 1.20.3 / 1.20.4 / 1.20.6 四个分支并构建通过（仅构建、未进游戏），测试版版本号 `2.2.0dev`**。三个关键决策已由用户确认：掩码 + 六面速率、物品/流体分开四键限速、先做统一设置再补每面输入。
>
> 依据文档：
> - [InfinityWhat-开发准则与交接.md](InfinityWhat-开发准则与交接.md)
> - [Infinity-What-发展方向.md](file:///d:/JavaYY/InfWh%20Transplant/%E7%B4%A0%E6%9D%90%E4%B8%8E%E9%9D%9E%E5%B7%A5%E4%BD%9C%E5%8C%BA/Infinity-What-%E5%8F%91%E5%B1%95%E6%96%B9%E5%90%91.md)
> - [InfinityWhat-2.2.0-功能清单.md](InfinityWhat-2.2.0-功能清单.md)
> - [InfinityWhat-Mekanism-版本兼容表.md](../../addons/mekanism/InfinityWhat-Mekanism-版本兼容表.md)

---

## 1. 当前状态

### 发布状态

- 核心 2.1.0 已发布；2.1.1 只覆盖 1.7.10 / 1.12.2 的 Thaumcraft 联动。
- Mekanism 附属 1.0.0 已发布：1.19.2 Forge、1.20.1 Forge、1.20.4 NeoForge、1.21.1 NeoForge。
- 2.2.0 开发中，尚未发布；1.20.1 Forge 与 26.3 NeoForge 已完成第一至第五阶段并通过阶段验收，版本号 `2.2.0dev`。
- 1.20.1 Fabric、1.20.2 Fabric、1.20.4 Fabric 与 NeoForge 1.20.1 已完成移植、构建、部署并通过冒烟（2026-11-13）；Fabric 1.20.6、1.21.1 与 26.3 已通过冒烟；1.21 / 1.21.4 / 1.21.5 / 1.21.8 / 1.21.9 / 1.21.10 / 1.21.11 / 26.1 / 26.1.2 / 26.2 已移植并构建（未测试）；NeoForge 全部 16 个分支已完成移植（1.20.1 / 1.20.6 / 1.21.5 / 1.21.11 / 26.3 已通过冒烟，其余仅构建）；Fabric 19 个分支全部完成移植（1.18.2 / 1.19.2 / 1.19.4 已于 2026-11-14 通过冒烟）；Forge 剩余 7 个分支已于 2026-11-14 完成移植、构建并部署，且全部通过冒烟；现有 43 个分支至此全部完成移植并通过代表冒烟。第六阶段按 P0 → P1 → P2 推进，完成前不把版本号改成 `2.2.0`。2026-11-15 新增 Forge 1.20.2 / 1.20.3 / 1.20.4 / 1.20.6 四个分支（1.20.2 / 1.20.3 / 1.20.4 共用源码），均构建通过，未部署、未进游戏。
- `main` = 26.3 NeoForge；26.3 与 1.20.1 工程当前 `mod_version=2.2.0dev`。
- 现有 43 个分支：Forge 8、Fabric 19、NeoForge 16。2.2.0 要求现有分支全部覆盖，8.3 新增版本争取；其中 8.3 的 Forge 1.20.2 / 1.20.3 / 1.20.4 / 1.20.6 已于 2026-11-15 建分支并构建通过（Forge 工程共 12 个）。

### 代码事实（2.2 动手前的历史基线，已核对 26.3 NeoForge 与 1.20.1 Forge）

- 两台机器都只有**一个全局速率** + 六面开关掩码 + 总输出开关。
  - 物品默认 8 个/t；流体默认 1000 mB/t；流体单面上限 `Integer.MAX_VALUE × 1000 mB`。
  - 代码位置：[InfItemGeneratorBlockEntity.java（26.3）](file:///d:/JavaYY/InfWh%20Transplant/NeoForge%20Ver/26.3/src/main/java/com/bandybus/infwhat/block/entity/InfItemGeneratorBlockEntity.java#L56-L61)、[InfFluidGeneratorBlockEntity.java（26.3）](file:///d:/JavaYY/InfWh%20Transplant/NeoForge%20Ver/26.3/src/main/java/com/bandybus/infwhat/block/entity/InfFluidGeneratorBlockEntity.java#L53-L60)。
- 每 tick 遍历六个方向，每个开启面都拿**完整全局速率**去插入，所以总吞吐 = 全局速率 × 开启面数。
- NBT：
  - 26.3 用 `ValueInput` / `ValueOutput`；1.20.1 用 `CompoundTag`。
  - 键：`InfiniteMode` / `Infinite`、`OutputEnabled`、`OutputSides`、`OutputRate` / `OutputRateMb`。
  - 流体还保留旧的 `OutputRateIndex` 预设迁移。
- 配置：`balance.enableInfiniteSource`、`finiteTankCapacity`、物品/流体黑白名单；26.3 注册为 `ModConfig.Type.LOCAL`，1.20.1 为 `COMMON`。
- 配置复制器只有“全量”行为：卡片存 `Type/OutputEnabled/OutputSides/OutputRate/InfiniteMode`，潜行复制、右键粘贴，没有模式字段，也不校验速率上限。
- GUI 是“主页 + I/O 页”，I/O 页只有一个速率输入框；网络包是服务端权威的单值速率更新。
- 当前没有红石、比较器、批量、脉冲、目标满休眠、邻居唤醒、面轮询；每 tick 都全量尝试插入。
- 1.20.1 Forge 与 26.3 NeoForge 都没有 `libs/` 本地依赖；JDK 分别是 17 / 25，构建用 ModDevGradle。
- Mekanism 附属没有 import 核心类，只把核心当运行前置；2.2 的 BE 改造不会直接破坏附属编译，但发布前仍要跑四个附属分支的构建和冒烟。

### 与 2.2 的差距

2.2 的「Control」是纯缺口，不是增量优化。第一阶段必须先定死数据模型和旧存档迁移，否则后面的 GUI、复制器、红石都会反复改。

---

## 2. 已确认的三个决策

1. **每面模型：掩码 + 六面速率**
   - `sideMask` 表示哪些面参与输出；`sideRates[6]` 保存每面速率。
   - 有效速率 = 掩码开启 ? 该面速率 : 0。
   - 这样 `0` 仍然表示该面不产出，同时保留“关面再开不丢速率”和复制器“输出 / 速率”两种模式互不覆盖的语义。
   - 不采用“仅六面速率、0=关闭”，因为那会让复制器“输出”和“速率”模式重叠，且关面会丢速率。

2. **服务器限速：物品/流体分开四键**
   - `maxItemRatePerSide`、`maxItemTotalRate`、`maxFluidRatePerSideMb`、`maxFluidTotalRateMb`。
   - 单位不混用；默认值保持 2.1.x 的隐含最大值，旧配置缺键时吞吐不变。

3. **第一阶段 GUI：单框统一设置六面**
   - 现有 I/O 页布局不动；输入框显示“六面共同值”，六面不一致时显示“混合”。
   - 完整每面输入、简单/高级模式放第二阶段。

---

## 3. 第一阶段范围

### 做

- 1.20.1 Forge + 26.3 NeoForge 的每面速率数据模型。
- NBT 版本号、旧存档迁移、旧配置复制器兼容。
- 配置限速四键与默认值。
- tick 改为读取每面有效速率。
- 现有单框 GUI 的统一设置桥接。
- 两个工程的静态审查与构建验证。

### 不做

- 每面独立 GUI、简单/高级模式、总输出显示（第二阶段）。
- 复制器多模式、Shift+右键空气循环（第三阶段）。
- 红石、比较器、批量、脉冲（第四阶段）。
- 目标满休眠、邻居唤醒、面轮询（第五阶段）。
- 新方块、新物品、新贴图、新配方、新硬依赖。
- 2.2.0 版本号、README、CHANGELOG、线上 Release 正文。
- 其余 41 个分支（第六阶段）。

---

## 4. 数据模型

### 4.1 物品发生器

字段：

```java
private boolean infiniteModeEnabled;
private boolean outputEnabled;
private int outputSideMask;          // 6 位
private final int[] sideRates;       // 个/t，长度 6，0 = 该面不产出
private final int[] lastNonZeroRates;// 仅内存，用于关面再开时恢复
```

规则：

- `sideIndex(direction) = direction.get3DDataValue()`，六面顺序与 `Direction.values()` 一致。
- `getSideRate(direction)`：配置值。
- `getEffectiveSideRate(direction)`：掩码关闭时返回 0。
- `getTotalEffectiveRate()`：所有开启面的有效速率之和，`long`，物品不会溢出。
- `getUniformSideRate()`：六面相同返回该值，否则返回 `-1`。
- `setSideRate(direction, amount)`：
  - `amount < 0` 或超过 `maxItemRatePerSide`：返回 false，不写入。
  - 新总量超过 `maxItemTotalRate`：返回 false，不写入。
  - 成功才写数组、更新 `lastNonZeroRates`、`markUpdated()`。
- `toggleOutputSide(direction)`：
  - 只翻掩码，不清速率。
  - 翻到开启且该面速率为 0 时，恢复 `lastNonZeroRates`；没有则用默认 8。
- `applyFullConfiguration(enabled, sideMask, int[6], infiniteMode)`：
  - 先校验数组长度、每面范围、总量；全部通过才一次性写入。
  - 用于复制器、后续模式粘贴，保证“不能先清空再写”。
- `applyOutputConfiguration(enabled, sideMask, amountPerTick, infiniteMode)`：
  - 保留为旧卡/旧调用入口，六面填同一个 `Math.max(1, amountPerTick)`，再走 `applyFullConfiguration`。
- tick：
  - `count = getEffectiveSideRate(direction)`；`count <= 0` 直接跳过。
  - 本阶段仍不做模拟插入/休眠/轮询。

### 4.2 流体发生器

与物品镜像，差异：

- `sideRates` 是 `long[6]`，单位 mB/t。
- `DEFAULT_OUTPUT_RATE_MB = 1000L`。
- `MAX_OUTPUT_RATE_MB = Integer.MAX_VALUE * 1000L`，保留为单面上限。
- `getTotalEffectiveRateMb()` 用 `long`；6 面最大值约 `1.29e13`，不会溢出。
- `getUniformSideRateMb()` 六面相同返回该值，否则 `-1`。
- `setUniformSideRateMb(amount)`、`setSideRateMb(direction, amount)`。
- `applyFullConfiguration(enabled, sideMask, long[6])`。
- 旧 `applyOutputConfiguration(enabled, sideMask, rateMb)` 保留，六面统一填 `Math.max(1L, rateMb)`。
- `pushToNeighbors` 每面读取有效速率，`<= 0` 跳过；有限模式仍按 `tank` 扣减。

### 4.3 关键语义

- **掩码关闭 + 速率 > 0**：该面不输出，但速率保留；重新开启后用原速率。
- **掩码开启 + 速率 = 0**：该面仍然“参与输出配置”，但实际不产出；GUI 显示 0。
- **关面再开**：如果该面速率是 0，恢复 `lastNonZeroRates` 或默认值；`lastNonZeroRates` 不持久化，重载后对显式 0 的面会回到默认值。
- **总吞吐**：旧存档迁移后 `旧全局速率 × 旧开启面数 = 新总有效速率`。

---

## 5. NBT 与旧存档迁移

### 5.1 新键

- `InfDataVersion`：`int`，2.2.0 写 2。
- 六面速率键（物品 `int`，流体 `long`）：
  - `SideRateDown`
  - `SideRateUp`
  - `SideRateNorth`
  - `SideRateSouth`
  - `SideRateWest`
  - `SideRateEast`
- 继续写：`OutputEnabled`、`OutputSides`、`InfiniteMode` / `Infinite`、`Item` / `Tank`。
- 不再写旧速率键：`OutputRate`、`OutputRateMb`、`OutputRateIndex`。旧键只读。
- 不保证降级到 2.1.x；旧客户端读新卡会缺少旧速率键，属于不支持场景。

### 5.2 迁移规则

| 旧存档 | 新结果 |
|---|---|
| 物品 `OutputRate=8`、`OutputSides=0b111111` | 六面各 8，总 48 |
| 物品 `OutputRate=8`、`OutputSides=0b000011` | 六面各 8，仅 DOWN/UP 生效，总 16 |
| 流体 `OutputRateMb=1000` | 六面各 1000，总 6000 |
| 流体 `OutputRateIndex=3` | 六面各 1000（预设第 3 项） |
| 速率键缺失 | 物品每面 8；流体每面 1000 |
| `OutputSides` 缺失 | 六面全开 |
| 掩码含越界位 | `mask & 0b111111` |
| 旧速率 <= 0 | 按旧行为钳到 1 |
| `InfDataVersion` 缺失 | 按 1 处理 |
| `InfDataVersion` > 2 | 只读已知键，不崩 |

补充：

- `InfDataVersion >= 2` 时优先读六面键；某个面键缺失时，如果旧速率键存在则回退旧速率，否则回退默认值。
- 掩码关闭的面也写入旧全局速率，保证“以后开启”时行为一致；当前总吞吐只看开启面。
- 读档先按每面上限钳制，再按固定顺序 `DOWN → UP → NORTH → SOUTH → WEST → EAST` 削减到总量上限。这个顺序是确定性的，不随 HashMap 或枚举顺序变化。
- 旧流体 `OutputRateIndex` 预设数组保持现有 10 项，索引越界钳到边界。
- 迁移必须幂等：`getUpdateTag → load` 在客户端也会跑一遍，不能在 load 里发包、`markUpdated` 或依赖服务端状态。
- 1.20.1 的 `handleUpdateTag` 直接调用 `load`；同样要求迁移幂等。

### 5.3 旧配置复制器

- 旧卡没有 `SideRate*` 键：读 `OutputSides` + `OutputRate` / `OutputRateMb`，六面统一填旧速率，保持旧“全量粘贴”行为。
- 旧卡缺 `OutputSides`：按旧代码 `getInt` 的默认 0 处理（全部关闭），不擅自改成全开。
- 旧卡缺速率：按旧代码默认 0，再按旧 `applyOutputConfiguration` 的 `Math.max(1, ...)` 钳到 1。
- 新卡写六面速率，不写旧速率键；新代码优先读六面键。
- 粘贴必须原子：`applyFullConfiguration` 全部校验通过才写；失败时目标机器一个字段都不变。

---

## 6. 配置限速

### 6.1 键与默认值

```toml
[limits]
    maxItemRatePerSide = 2147483647
    maxItemTotalRate = 12884901882
    maxFluidRatePerSideMb = 2147483647000
    maxFluidTotalRateMb = 12884901882000
```

- 物品：个/t；流体：mB/t。
- 默认值 = 2.1.x 的隐含最大值：
  - 物品每面 `Integer.MAX_VALUE`，总量 6×。
  - 流体每面 `MAX_OUTPUT_RATE_MB`，总量 6×。
- 旧配置缺这四键时由 Forge/NeoForge 配置框架自动补默认值，不需要手写迁移。
- 不新增“只读但不参与逻辑”的 `configVersion`。如果后续要求清单字面项，再加 `meta.configVersion` 并只在加载时记日志。
- 26.3 使用 `ModConfigSpec.LongValue`；1.20.1 使用 `ForgeConfigSpec.LongValue`。两者都已在实际 userdev 源中确认存在 `defineInRange(String, long, long, long)`。

### 6.2 执行规则

- 新写入（GUI、网络、复制器）超限：拒绝，返回失败，GUI/动作栏提示；不静默钳制。
- 读档：先按每面上限钳制，再按总量上限削减；这是“配置被管理员调低”后的预期行为。
- 总量上限低于单面上限时，单面也无法达到每面上限；这是正常结果。
- `0` 是合法速率，表示不产出；GUI 第一阶段允许输入 0。
- 配置值通过 `.get()` 读取，运行时改配置后下一次校验即生效；不做热重载逻辑。

---

## 7. 第一阶段文件级改动

### 7.1 26.3 NeoForge

| 文件 | 改动 |
|---|---|
| [InfItemGeneratorBlockEntity.java](file:///d:/JavaYY/InfWh%20Transplant/NeoForge%20Ver/26.3/src/main/java/com/bandybus/infwhat/block/entity/InfItemGeneratorBlockEntity.java) | 六面 `int[]`、掩码语义、总量、原子 apply、NBT 版本与迁移、tick 按面速率 |
| [InfFluidGeneratorBlockEntity.java](file:///d:/JavaYY/InfWh%20Transplant/NeoForge%20Ver/26.3/src/main/java/com/bandybus/infwhat/block/entity/InfFluidGeneratorBlockEntity.java) | 六面 `long[]`、旧预设链迁移、原子 apply、NBT、tick 按面速率 |
| [InfinityWhatConfig.java](file:///d:/JavaYY/InfWh%20Transplant/NeoForge%20Ver/26.3/src/main/java/com/bandybus/infwhat/config/InfinityWhatConfig.java) | `limits` 四键 + 四个静态访问器 |
| [InfItemGeneratorMenu.java](file:///d:/JavaYY/InfWh%20Transplant/NeoForge%20Ver/26.3/src/main/java/com/bandybus/infwhat/menu/InfItemGeneratorMenu.java) | `getUniformSideRate()`、`hasMixedSideRates()`；按钮 ID 不变 |
| [InfFluidGeneratorMenu.java](file:///d:/JavaYY/InfWh%20Transplant/NeoForge%20Ver/26.3/src/main/java/com/bandybus/infwhat/menu/InfFluidGeneratorMenu.java) | `getUniformSideRateMb()`、`hasMixedSideRates()` |
| [InfItemGeneratorScreen.java](file:///d:/JavaYY/InfWh%20Transplant/NeoForge%20Ver/26.3/src/main/java/com/bandybus/infwhat/client/screen/InfItemGeneratorScreen.java) | 输入框显示统一值/混合；应用改为统一六面；允许 0 |
| [InfFluidGeneratorScreen.java](file:///d:/JavaYY/InfWh%20Transplant/NeoForge%20Ver/26.3/src/main/java/com/bandybus/infwhat/client/screen/InfFluidGeneratorScreen.java) | 同上，保留 B/mB 解析 |
| [ModNetworking.java](file:///d:/JavaYY/InfWh%20Transplant/NeoForge%20Ver/26.3/src/main/java/com/bandybus/infwhat/network/ModNetworking.java) | 服务端调用统一设置；允许 0；返回实际接受/拒绝 |
| [InfiniteSourceConfigureReplicatorItem.java](file:///d:/JavaYY/InfWh%20Transplant/NeoForge%20Ver/26.3/src/main/java/com/bandybus/infwhat/item/InfiniteSourceConfigureReplicatorItem.java) | 复制写六面键；旧卡回退；原子粘贴；失败提示 |
| `assets/infwhat/lang/zh_cn.json`、`en_us.json` | “混合”、粘贴拒绝、统一六面 tooltip、0 的说明 |

不改：

- `InfItemGeneratorBlock` / `InfFluidGeneratorBlock`（红石/比较器在第四阶段）。
- `ModBlockEntities`、`ModItems`、`ModBlocks`、贴图、配方。
- `gradle.properties`、`mod_version`。

### 7.2 1.20.1 Forge

镜像上述 7 个 Java 文件 + 两个语言文件，差异：

- NBT 用 `CompoundTag`、`Tag.TAG_INT`、`Tag.TAG_LONG`，不用 `ValueInput/ValueOutput`。
- 配置用 `ForgeConfigSpec.LongValue`。
- 物品能力是 `IItemHandler` / `ItemStackHandler`；流体是 `IFluidHandler`。
- 插入路径仍走 `ItemHandlerHelper.insertItemStacked` / `fill`，第一阶段不做模拟插入。
- 复制器用 `card.getOrCreateTag()`，不用 `CustomData`。
- 其余模型、迁移规则、限速规则与 26.3 保持一致，方便复制到其他分支。

### 7.3 代码风格

- 模型代码保持 Java 8 风格：数组、普通循环、常量、标量 NBT 键；避免 `record`、`OptionalInt`、`List.of`，方便 1.7.10 / 1.8.9 / 1.12.2 分支移植。
- 代码注释沿用项目现有英文风格；文档用中文。
- 不新增硬依赖；不新增方块/物品/贴图。

---

## 8. 第一阶段验收与静态审查

### 8.1 迁移

- 物品旧 NBT：
  - 只有 `OutputRate`。
  - 只有 `OutputSides`。
  - 两者都缺。
  - 速率 0 / 负数。
  - 掩码含越界位。
- 流体旧 NBT：
  - 只有 `OutputRateMb`。
  - 只有 `OutputRateIndex`，索引 0–9 与越界。
  - 两者都缺。
- 断言：`旧全局速率 × 旧开启面数 = 新总有效速率`。

### 8.2 NBT 往返

- 六面不同速率、单面 0、掩码关闭但速率保留。
- `save → load` 数值完全一致。
- `getUpdateTag → handleUpdateTag/load` 后客户端数值完全一致。
- 客户端迁移不触发 `markUpdated`、不发包。

### 8.3 配置

- 旧配置缺四键时使用默认值。
- 管理员调低每面/总量后，读档按固定顺序钳制。
- 新写入超限被拒绝，目标字段不变。
- `0` 合法；`maxTotal < maxPerSide` 时单面无法达到每面上限。

### 8.4 复制器

- 旧卡可粘贴，吞吐与旧行为一致。
- 新卡写入六面速率。
- 类型不匹配拒绝。
- 超限拒绝且目标机器一个字段都不变。
- 旧卡缺 `OutputSides` 时保持旧行为（全部关闭）。

### 8.5 行为

- 速率 0 面不输出。
- 掩码关闭面不输出。
- 物品模板不被消耗。
- 有限流体仍正常扣减。
- 无吞物品/流体、无复制、无凭空产生。
- 目标满时本阶段行为与 2.1.x 一致（第五阶段再优化）。

### 8.6 构建

- 1.20.1 Forge：JDK 17。
- 26.3 NeoForge：JDK 25。
- 两个工程都没有 `libs/` 本地依赖；构建前确认 JDK，不使用 `-x createMinecraftArtifacts`。
- `./gradlew build` 必须通过；构建通过只是最低要求。
- 没有自动化测试框架；不伪造测试结果。不能验证的项明确记录。

### 8.7 静态审查至少三轮

1. API 签名核对：`ModConfigSpec.LongValue`、`ValueInput`、`ValueOutput`、`ForgeConfigSpec.LongValue`、`CompoundTag`。
2. 数据流与边界：所有写入都走 BE 方法；`applyFullConfiguration` 原子性；总量/掩码/0 值/旧键回退。
3. 客户端/服务端：`saveAdditional` / `loadAdditional` / `getUpdateTag` / `handleUpdateTag` 对称；`markUpdated` 只在服务端配置变更时调用。

---

## 9. 版本覆盖优先级（P0–P4）

> 现有 43 个分支全部是 2.2.0 必做；这里的优先级只决定移植/测试顺序，不决定是否做。新增版本才是“争取项”。

### 9.1 P0：首发必须最先跑通（7 个组合）

| MC | 加载器 | 理由 |
|---|---|---|
| 1.20.1 | Forge / Fabric / NeoForge | LTS，三加载器齐全，2.2 首发 |
| 1.21.1 | Fabric / NeoForge | 当前主流，2.2 首发 |
| 26.3 | Fabric / NeoForge | 最新，2.2 首发 |

- 1.20.1 Forge 与 26.3 NeoForge 是第一阶段的数据模型/迁移实现目标。
- P0 的每个组合必须完成：全功能、冒烟测试、Release 产物。

### 9.2 P1：现有分支中的高价值 LTS/主流（9 个组合）

| MC | 加载器 | 理由 |
|---|---|---|
| 1.12.2 | Forge | legacy 整合包基数；2.1.1 已有 Thaumcraft 投入 |
| 1.7.10 | Forge | legacy LTS；2.1.1 已有 Thaumcraft 投入 |
| 1.16.5 | Forge | 1.16.5 整合包基数大 |
| 1.18.2 | Forge / Fabric | 1.18.2 主流长期版本 |
| 1.19.2 | Forge / Fabric | 1.19.2 主流长期版本 |
| 1.19.4 | Forge / Fabric | 1.19.2 到 1.20.1 的桥梁 |

P0 + P1 = 16 个组合。时间被压缩时先保这 16 个，但 43 个仍是验收底线。

### 9.3 P2：现有分支其余部分（27 个组合，仍必做）

- Forge：1.8.9。
- Fabric + NeoForge 成对：
  - 1.20.2、1.20.4、1.20.6
  - 1.21、1.21.4、1.21.5
  - 1.21.8、1.21.9、1.21.10、1.21.11
  - 26.1、26.1.2、26.2

1 + 13×2 = 27；加上 P0/P1 正好 43。

### 9.4 P3：新增稳定正式版中优先争取（19 个组合）

| MC | 加载器 | 说明 |
|---|---|---|
| 1.16.5 | Fabric | 补 1.16.5 的另一加载器 |
| 1.17.1 | Forge / Fabric | Java 16，Forge 37.x，独立代际 |
| 1.18 / 1.18.1 | Forge / Fabric | 与 1.18.2 差异小 |
| 1.19 / 1.19.1 | Forge / Fabric | 与 1.19.2 差异小 |
| 1.19.3 | Forge / Fabric | 1.19.2 与 1.19.4 之间的短版本 |
| 1.20 | Forge / Fabric | NeoForge 1.20 不存在，不建该组合 |
| 1.20.2 / 1.20.3 / 1.20.4 / 1.20.6 | Forge | 已于 2026-11-15 构建通过（仅构建、未进游戏）；NeoForge/Fabric 已有 |

全部完成是 43 + 19 = 62 个稳定正式版组合。

### 9.5 P4：不优先、只做 best-effort

- 1.20.3 / 1.20.5：Fabric；NeoForge 是否存在按实际 Maven 确认，不存在就不建。
- 1.21.2 / 1.21.3 / 1.21.6 / 1.21.7：Fabric / NeoForge。
- 1.14.4 / 1.15.2：Forge / Fabric。
- 1.13.2：Forge。
- 1.9 / 1.10.2 / 1.11.2 / 1.12 / 1.12.1：Forge。

约 20 个组合；只保证可构建 + 基本冒烟，不承诺长期维护。快照/预发布不进入此清单。

### 9.6 不进入优先清单的组合

- Forge 1.21+：Forge 不再更新，改用 NeoForge。
- NeoForge < 1.20.1：不存在。
- Fabric 1.7.10–1.12.2：Fabric 从 1.14 起。
- 快照/预发布：即使有 Fabric，也不作为 2.2.0 稳定正式版验收项。

### 9.7 2.2.0 发布顺序

1. P0 的 7 个组合：全功能 + 冒烟。
2. P1 的 9 个组合：补齐 LTS/主流。
3. P2 的 27 个组合：完成 43 分支验收。
4. P3 的 18 个组合：按 8.3 争取；未完成不影响已发布分支验收。
5. P4：自动化就绪后按实验分支处理。

---

## 10. 后续阶段（概要）

### 10.1 第二阶段：每面 GUI（已完成）

- 简单模式：总速率 + 六面开关；高级模式：3×2 面入口进入二阶详情页；总输出显示；均已在第一阶段完成。
- 第二阶段已完成：单位切换 `/t` `/s` `/min`（四份 Screen 共用 `RateUnit`）；速率保存失败原因（非法输入、单面上限、总量上限）经结果包回传，动作栏显示具体文案；协议号升到 `3`。
- 尚未做：目标满、过滤器拒绝等“输出执行阶段”的提示（属后续防卡顿/行为阶段，不是速率保存错误）。

### 10.1.1 多页面/标签 GUI 架构（已实施）

- 目标：一个机器仍然是一个 `AbstractContainerMenu` + 一个 `AbstractContainerScreen`；内部用 `Page` 枚举 + 自绘标签栏切换视图，取代现在散落的 `ioPage` / `advancedMode` / `faceDetail` 组合。
- 页面集合（按需）：主界面、I/O 列表、面详情、红石；不预设“升级”页（2.2 不新增升级物品，也没有对应物品）。
- 服务端权威：客户端只发包描述“把哪个配置改成什么”，服务端校验并写入方块实体，再同步；不为每个按钮单独加一套包。
- 不引入前置 lib，也不复刻 Mekanism 的 `GuiElement` / `GuiElementHolder` 全套控件框架；只借“单菜单 + 页面/标签状态 + 服务端按钮包”的结构。
- 实施前置：先把四份 Screen（物品/流体 × 两个加载器）里重复的页面切换、字段显隐、按钮命中收成每个加载器内的公共基类或页面帮助类，避免每加一个标签页就是四份复制。
- 已实施（2026-11-11）：新增 `GeneratorPage { MAIN, IO_LIST, FACE_DETAIL }`；四份 Screen 以 `page` + `faceDetail` 取代 `ioPage` 组合，`setPage(page, face)` 统一处理页面切换、玩家槽/发生器槽/输入框显隐与焦点。标签栏常驻于 GUI 上边框之上（不占纹理行），含“主界面”“I/O”两个标签，点击即切换；面详情作为 I/O 子页，不单列标签。

### 10.2 第三阶段：复制器多模式

- 模式：`全部` / `输出` / `速率` / `红石`。
- 字段集：
  - 全部：输出开关、面掩码、六面速率、物品无限模式、红石模式/脉冲/比较器。
  - 输出：输出开关 + 面掩码。
  - 速率：六面速率（不碰面掩码）。
  - 红石：红石模式 + 脉冲参数 + 比较器模式。
- `Shift + 右键方块`：复制完整配置。
- `右键方块`：按当前模式粘贴。
- `Shift + 右键空气`：循环切换模式，动作栏提示。
- 旧卡无模式字段默认“全部”；旧卡无六面速率时按旧全局速率分发。
- tooltip 显示当前模式、已保存类型、包含字段。
- 粘贴前全部校验，失败不清空目标。

### 10.3 第四阶段：红石 / 比较器 / 批量 / 脉冲（红石部分已实施）

- 红石模式：`始终开启` / `有信号开启` / `无信号开启` / `脉冲`。
- 已实施（2026-11-12）：`RedstoneMode { ALWAYS, HIGH, LOW, PULSE }` + 每机器 `PulseOnTicks` / `PulseOffTicks`（1–12000，默认 20/20）；tick 顺序为 输出开关 → 内容/无限源 → 红石门控 → 每面速率；`PULSE` 忽略输入信号，用 `gameTime + pos` 做位置偏移的占空比；比较器输出 0 或 1–15（物品按个/t，流体按 B/t 取整）；协议号升到 `4`。
- 红石页面：顶部第三个标签“红石”；四个模式按钮、工作/停止 tick 输入与 `✓` 应用（Enter 同样提交）、状态行（运行中/输出关闭/无开启面/等待信号/等待信号消失/脉冲停止阶段）、比较器强度行。
- 尚未做：批量大小 `N`（§3），以及目标满/过滤器拒绝等输出执行期提示（§6 剩余项）。
- 脉冲：工作 `X` tick、停止 `Y` tick；脉冲模式忽略红石信号，优先级写清（已实现）。
- 脉冲相位用 `level.getGameTime()` + 方块位置偏移，避免所有机器同一 tick 输出造成尖峰（已实现）。
- 比较器：按“当前有效速率 + 是否工作中”输出 0–15；无限源下缓存量没有意义，故不采用缓存量。
- 批量：每面累加器，达到 `N` 再一次性输出；累加器仅内存，速率改变/读档时重置；平均速率不变。
- 批量、每面速率、红石、自动弹出的优先级写进文档，避免双重限速误解。

### 10.4 第五阶段：防卡顿

- 先模拟目标能否接收，再执行：
  - 1.20.1：`insertItemStacked(..., true)` / `fill(..., SIMULATE)`。
  - 26.3：事务内模拟或 `ResourceHandlerUtil` 的模拟路径。
- 目标满时退避：连续失败计数，降到每 N tick 探测一次；不在每个 tick 全量查询 capability。
- 唤醒：`neighborChanged`、红石变化、GUI 配置变化时重置退避。
- 目标容量变化不一定有通知，保留周期性探测作为兜底。
- 多面轮询：`nextSide` 游标，避免永远只喂第一面。
- 缓存 capability 查询结果，失效时清理。

### 10.5 第六阶段：43 分支

- 首发组合：1.20.1 Forge / Fabric / NeoForge、1.21.1 Fabric / NeoForge、26.3 Fabric / NeoForge。
- 再按加载器/版本移植其余分支；1.7.10 / 1.8.9 / 1.12.2 使用 Java 8 与旧 API，模型逻辑保持可复制。
- 每分支：`gradlew build` + 至少一次进入游戏/放置/输出/重载冒烟 + `2.2.0` 版本号 + README/CHANGELOG/兼容表同步。
- 不修改线上 Release 正文；Release 只在发布阶段处理。

### 10.6 第七阶段：8.3 新增版本

- 只在有稳定加载器/API、且与相邻分支差异可控时建分支。
- 优先玩家基数高、API 稳定的版本；legacy 版本最后。
- 阻塞项记录在案，不降低功能验收标准。

---

## 11. API 与环境核对记录

- 26.3 `ModConfigSpec.LongValue` 存在，`defineInRange(String, long, long, long)` 已从 `neoforge-26.3.0.83-sources.jar` 确认。
- 26.3 `ValueInput` 已确认：
  - `Optional<Integer> getInt(String)`
  - `int getIntOr(String, int)`
  - `Optional<Long> getLong(String)`
  - `long getLongOr(String, long)`
  - `boolean getBooleanOr(String, boolean)`
- 1.20.1 `ForgeConfigSpec.LongValue` 存在，`defineInRange(String, long, long, long)` 已从 `forge-1.20.1-47.4.10-sources.jar` 确认。
- 1.20.1 使用 `CompoundTag` / `Tag.TAG_INT` / `Tag.TAG_LONG`。
- 26.3 `mod_version=2.2.0dev`，`java_toolchain_version=25`；1.20.1 `mod_version=2.2.0dev`，`java_toolchain_version=17`。
- 两个工程均无 `libs/`；构建前检查 JDK，不使用 `-x createMinecraftArtifacts`。
- Mekanism 附属没有 import 核心类，2.2 核心改造不会造成附属编译依赖断裂；发布前仍需跑四个附属分支。

---

## 12. 已知风险与注意点

1. **客户端迁移**：`getUpdateTag → load` 会重复执行迁移，迁移必须幂等，不能在里面发网络包或 `markUpdated`。
2. **旧速率 0**：旧代码读档时 `Math.max(1, ...)`；迁移要保持这个行为，否则旧存档可能出现“原本 1、升级后 0”的吞吐变化。
3. **掩码越界位**：旧 NBT 可能带多余位，必须 `& 0b111111`。
4. **总量溢出**：物品总量用 `long`；流体总量用 `long`。不要用 `int` 相加。
5. **原子粘贴**：复制器/网络/旧卡都必须先校验后写入；不能先清空再逐字段写。
6. **旧卡缺字段**：保持旧代码默认行为（`OutputSides` 缺失 = 0，速率缺失 = 0 → 钳到 1），不要擅自改变语义。
7. **GUI 混合态**：第一阶段单框在六面不一致时显示“混合”，应用会统一六面；这是临时桥接，第二阶段会替换。
8. **不保证降级**：2.2 存档不再写旧速率键；降级到 2.1.x 不在支持范围。
9. **`lastNonZeroRates` 不持久化**：显式把某面设为 0 后重载，再关/开会回到默认值；这是可接受的折中，文档要写清。
10. **不面向结果编程**：不为了让验收“看起来通过”写特判；构建通过只是最低要求。

---

## 13. 实施记录与下一步

### 13.1 已完成（2026-11-10）

- 26.3 NeoForge 与 1.20.1 Forge 的第一阶段代码已实现：
  - 六面速率数组 + 面掩码；有效速率 = 开启面 ? 速率 : 0。
  - NBT `InfDataVersion=2` + `SideRate*` 六键；旧 `OutputRate` / `OutputRateMb` / `OutputRateIndex` 只读迁移。
  - 配置 `limits` 四键；读档钳制、写入拒绝。
  - tick 改为读取每面有效速率。
  - I/O 页：新增“一般/高级”切换。一般模式 = 原 3×2 面开关 + 统一速率；高级模式 = 六个面入口列表，点某个面进入该面的二阶页面，在二阶页里改该面是否输出、速率，并显示朝向方块名称、完整 ID 和坐标；标题显示当前总输出。
  - 网络包改为带面索引：`-1` 统一六面，`0..5` 单面；协议号升到 `2`。
  - 结果包与方块实体同步解耦：结果到达后延迟 10 帧再回读，避免旧值覆盖刚提交的输入。
  - 复制器写六面速率；旧卡回退旧字段；粘贴原子校验。
  - 语言：中英文新增“混合”、每面短名、总输出、粘贴拒绝、0 说明。
- GUI 第二轮修正（2026-11-11）：
  - 二阶面详情页改用独立纹理 `inf_source_face.png`（184×178，无物品栏区域），不再复用 I/O 列表背景。
  - 进入二阶页时隐藏 36 个玩家槽（`VisibilitySlot#isActive` + `setPlayerSlotsVisible(false)`），返回列表或主页面时恢复；物品发生器的模板槽仍按原逻辑在 I/O 页隐藏。
  - 高级模式一级页与一般模式共用同一套 3×2 面按钮网格（80×9，两列三行）和同一套居中文字（如“下方输出”/“Down”）：不显示“：开启/关闭”，状态只用底色表达（绿=开、深色=关），悬停只改变同色系明度；点整块进入该面二级页，速率只在该页设置。
  - 详情页文本按新纹理行距重排：朝向 56、ID 70、坐标 84、提示置于底部面板 137；一般模式的速率行按纹理的两个子框拆分：左侧标签框（12–52）内居中显示“速率”，数字输入框移到右侧输入框（x=58–150）；列表页与详情页的速率行文字均保持 y=39（竖直位置已回滚）。
  - 26.3 补建 `menu/VisibilitySlot.java`（此前只有 1.20.1 存在），两工程槽位隐藏行为一致。
  - 朝向方块提示不再使用 `\n` 两行格式：单组件工具提示不会拆分换行符，Unicode 字体会把它渲染成带 “LF” 的虚线控制字符框；改为单行“名称 · ID”。
- 静态审查发现并修复两个边界问题：
  - 关面设置速率时不再把未生效速率计入总量。
  - 重新开面时检查总量上限。

### 13.2 构建结果（2026-11-10）

- 26.3 NeoForge：`gradlew compileJava`、`gradlew build` 均通过；产物 `infwhat-26.3-neoforge-2.2.0dev.jar`。
- 1.20.1 Forge：`gradlew compileJava`、`gradlew build` 均通过（`build` 含 `reobfJar`）；产物 `infinity_what-1.20.1-forge-2.2.0dev.jar`。
- 两工程均无 `libs/` 本地依赖；未使用 `-x createMinecraftArtifacts`。
- 已部署到测试区：
  - `D:\xrk\versions\1.20.1-Forge_47.4.28\mods`
  - `D:\xrk\versions\26.3-NeoForge_26.3.0.102\mods`
  - 旧的 `2.1.0b` 与上一版 `2.2.0dev` 测试 jar 已移到对应实例的 `infwhat-backup`。
  - 最新部署 SHA256：1.20.1 `17419E8E9D9E256A2320A3DA6FB17197EFCE97349FFDAD22CB7B8038A36FCC90`；26.3 `A8522B966A5947D53479A089F85108A648AF1505CBE63766BE5BB3F66D4F9213`（2026-11-11 19:56 重新构建部署，上一版已备份为 `.bak-20261111195608`；两工程均使用 `--offline` 构建）。

### 13.3 尚未验证 / 未做

- 未启动游戏做真实存档迁移、GUI 交互、客户端同步冒烟；只做了代码级静态审查。
- 未验证真实 2.1.x 旧存档在游戏内升级后的数值；迁移矩阵需要后续冒烟测试。
- 未移植其余 41 个分支；测试版版本号已改为 `2.2.0dev`，但 README、CHANGELOG、兼容表、线上 Release 未改。
- 已知边界：
  - 管理员运行时调低限速后，已开启的机器不会自动收缩，直到下一次写入或读档。
  - `lastNonZeroRates` 不持久化。
  - 客户端本地配置低于服务器限速时，可能只影响显示钳制，不影响服务端实际输出。

### 13.4 下一步

1. 启动 1.20.1 Forge / 26.3 NeoForge 做冒烟：一般/高级切换、高级面列表进入二阶页、每面不同速率、单面 0、朝向方块名称/ID/坐标、总输出、重载存档、旧 NBT 迁移。
2. 单位切换与错误提示已实现（见 13.5），需在游戏内验收 `/s` `/min` 换算、非整除拒绝与三种失败文案。
3. 第二阶段末尾按 10.1.1 收敛页面/标签框架。
4. 再做复制器多模式、红石/比较器、批量/脉冲、防卡顿。
5. 最后按 P0–P4 移植其余分支并更新文档/版本。

### 13.5 第二阶段实施记录（2026-11-11）

- 复制器：`Shift + 右键空气` 清空已保存配置（1.20.1 `use(Level, Player, InteractionHand)`；26.3 `use(...)` 返回 `InteractionResult`）；`Shift + 右键` 非发生器方块返回 `CONSUME`，避免落入空手 `use` 误清空。
- 单位切换：新增 `client/screen/RateUnit`（`PER_TICK`/`PER_SECOND`/`PER_MINUTE`），四份 Screen 的列表页与面详情页速率行均可点击左框切换；内部仍按 `/t` 存储，单位不写 NBT。
  - 只接受能被 `ticksPerUnit` 整除的输入；`/s` 为 20、`/min` 为 1200，否则拒绝并提示 `io.rate.inexact`。
  - 列表页总输出标题、列表/详情速率标签均带当前单位后缀；输入框回写与失败清空按当前单位格式化。
  - 详情页速率标签命中区从 `DETAIL_RATE_X=56` 起算，避免标签宽度变化后覆盖输入框。
- 速率错误原因：
  - 新增 `network/RateRejectReason`（`NONE`/`INVALID`/`LIMIT_SIDE`/`LIMIT_TOTAL`/`REJECTED`）。
  - 服务端在写入前按顺序判定：非法值 → 单面上限（`maxItemRatePerSide` / `maxFluidRatePerSideMb`）→ 总量上限（统一六面按“本次数值 × 已开启面数”，单面按“当前总有效量 - 该面原有效量 + 本次数值”）。
  - `OutputRateResultPacket` 增加 `reason` 字节；1.20.1 `PROTOCOL` 与 26.3 双向 registrar 均升到 `"3"`。
  - 四份 Screen 的 `onOutputRateResult` 接收原因，失败时分别显示 `io.rate.limit_side` / `io.rate.limit_total` / `io.rate.invalid_item|invalid_fluid` / `io.rate.rejected`；上限文案带当前单位与换算后的数值。
- 构建与部署（均 `--offline`）：
  - 1.20.1：`compileJava`、`build`（含 `reobfJar`）通过；部署 SHA256 `D905CBD4A47AB29D1F27EA3972661099FB0B8807D4AB72083D383B9117A75FC1`。
  - 26.3：`compileJava`、`build` 通过；部署 SHA256 `B70C649E8CD60E411160B118C1EB5464DEA9CA620E0EEF2EB5196F0756B71DFB`。
  - 旧版备份：`.bak-20261111220403`（第二阶段第一增量）、`.bak-20261111222421` / `.bak-20261111222422`（错误原因版，尚未含 E 键修复）。
- 语言文件四个（中英 × 两工程）新增 `io.rate.limit_side`、`io.rate.limit_total`；`io.rate.rejected` 仍作为兜底文案。
- 验收反馈修复（2026-11-11）：速率输入框聚焦时按 `E` 会关闭界面。四份 Screen 的 `keyPressed` 改为先检查聚焦且可见的速率输入框：其余按键全部转交给输入框并吞掉（同原版铁砧命名框），`E` 正常输入、数字键也不再切换快捷栏；`Esc` 仍逐级返回，`Enter` 仍提交。列表页与面详情页共用该逻辑。

### 13.6 第二阶段收尾：页面/标签框架（2026-11-11）

- 新增 `client/screen/GeneratorPage`（两工程同源）：`MAIN` / `IO_LIST` / `FACE_DETAIL`，提供 `isIoPage()`、`isFaceDetail()`。
- 四份 Screen 删除 `boolean ioPage`，改用 `GeneratorPage page` + `int faceDetail`；新增 `setPage(page, face)`，在同一个入口处理：
  - 玩家物品栏显示/隐藏（仅面详情页隐藏）；物品发生器模板槽显示/隐藏（仅主界面显示）；
  - 总速率输入框与六面详情输入框的显隐、焦点清理；
  - 页面刷新（`refreshOutputRateFields`）。
- 原有 `setFaceDetail`、`returnToMainPage` 等入口统一改为调用 `setPage`；Esc、×、主页面 I/O 按钮、面按钮、标签点击行为保持一致。
- 可见标签栏：绘制在 GUI 上边框之上（相对坐标 y=-13..0），不占用任何纹理行，也不移动已定稿的内部元素。
  - 标签为“主界面”“I/O”，宽度随语言文本自适应；当前页绿色、非当前页深色、悬停高亮。
  - 主界面点“I/O”进入列表；I/O 列表或面详情点“主界面”返回；面详情点“I/O”返回列表。
- 语言文件四个新增 `gui.infwhat.page.main`、`gui.infwhat.page.io`。
- 构建与部署（均 `--offline`）：
  - 1.20.1：`compileJava`、`build`（含 `reobfJar`）通过；部署 SHA256 `F5D5ECB1AA3811E9620D87753F2CEA442CCAFFB053B0CEB142AC971F105E34F5`。
  - 26.3：`compileJava`、`build` 通过；部署 SHA256 `81E80824601E566707FBF5A3F9E13BDCD2416F4028F8E8A1A713176DE72692B8`。
  - 旧版备份：`.bak-20261111222957`（含 E 键修复、尚未含标签栏）。

### 13.7 红石控制与比较器（2026-11-12）

- 数据：两工程新增 `block/RedstoneMode`；两个方块实体新增 `RedstoneMode`、`PulseOnTicks`、`PulseOffTicks`，NBT 键同名，读档缺省为 `ALWAYS`/20/20；`InfDataVersion` 保持 `2`，不影响旧的六面速率迁移。
- 行为：
  - `ALWAYS` 忽略红石；`HIGH` 仅在 `level.hasNeighborSignal(pos)` 为真时输出；`LOW` 反之。
  - `PULSE` 忽略输入信号，按工作/停止周期运行；相位用 `gameTime + pos.asLong()` 偏移，避免相邻机器同 tick 峰值。
  - tick 判定顺序：输出开关 → 无限源/内容 → 红石门控 → 各面速率；门控不改变已配置速率。
  - 比较器：关闭、被门控或总有效速率为 0 时输出 0；否则物品按 `min(15, 个/t)`、流体按 `min(15, floor(mB/t ÷ 1000))` 输出 1–15。
- 网络：新增 `SetRedstonePacket` / `SetRedstonePayload`（模式 + 两个 tick），服务端校验容器、类型、模式范围与 1–12000；1.20.1 `PROTOCOL` 与 26.3 双向 registrar 升到 `"4"`。
- GUI：新增 `GeneratorPage.REDSTONE`、第三个标签“红石”与独立纹理 `inf_source_redstone.png`（184×178，无玩家物品栏，不再复用 I/O 纹理）：
  - 标题行与右上 `×` 沿用家族风格，红石页也有 `×` 并返回主界面；
  - 模式行 y=21：四个独立按钮框（10/51/92/133，41×13），当前/悬停只填充框内；
  - 工作行 y=39：标签框 + 输入框 58–150 + `✓` 155–175；
  - 停止行 y=50：左标签框 10–90，右输入框 94–174；
  - 状态/比较器行 y=63、说明行 y=76（左右两框）；
  - 下方帮助面板 y=90–133，三行说明模式规则；原 I/O 纹理残留的库存面板边框已彻底擦除，面板下方为干净背景；
  - 红石页隐藏玩家物品栏；脉冲输入框纳入 E 键聚焦保护。
- 构建与部署（均 `--offline`）：
  - 1.20.1：`compileJava`、`build`（含 `reobfJar`）通过；部署 SHA256 `A9C30D8A03E1F9638361BD2DE9653EA2C11327D46A95F3D7440FA24338DA8E8B`。
  - 26.3：`compileJava`、`build` 通过；部署 SHA256 `D7A855B8F0273EF607EA1B52D76BFD89203D23BA4B07FACCE2EF4D6A0AA03255`。
  - 旧版备份：`.bak-20261112112446` / `.bak-20261112112447`（红石初版）、`.bak-20261112153929` / `.bak-20261112153930`（对齐修正版）、`.bak-20261112160612` / `.bak-20261112160613`（复用 I/O 纹理版）、`.bak-20261112185152`（含残留边框的独立纹理版）。

### 13.8 配置复制器多模式（2026-11-12）

- 新增 `ReplicatorPasteMode { ALL, OUTPUT, RATE, REDSTONE }`，模式存在卡片根标签 `PasteMode`；旧卡无该键默认 `ALL`，无需迁移。
- 复制始终保存全量（类型、输出开关、六面掩码、无限模式、六面速率、红石模式与脉冲）；粘贴按模式只写对应字段：
  - `ALL`：沿用完整配置替换；
  - `OUTPUT`：只写输出开关与六面掩码，保留速率/无限/红石；
  - `RATE`：只写六面速率，按**目标当前掩码**校验单面与总量上限，保留掩码/无限/红石；
  - `REDSTONE`：只写红石模式与脉冲，保留其余字段。
- 所有部分粘贴均先校验后写入，不会先清空；旧卡缺红石字段时回退 `ALWAYS`/20/20。
- 手势（与清单冲突处按用户 2.2 的明确要求处理）：
  - 潜行右键方块：复制；
  - 右键方块：按当前模式粘贴；
  - **直接右键空气：循环切换模式**（动作栏提示）；
  - 潜行右键空气：清空已保存配置（保留当前模式）；
  - `use()` 用视线命中方块判定，避免普通方块交互后误触发切模式。
- tooltip 增加当前模式与“包含字段”说明；粘贴成功提示带模式名。
- 构建与部署（均 `--offline`）：
  - 1.20.1：`compileJava`、`build`（含 `reobfJar`）通过；部署 SHA256 `AA6CFD83AFF5DC5CF8B6668ABC0565C9A6323369DAB10F733266FA0CA48E5B87`。
  - 26.3：`compileJava`、`build` 通过；部署 SHA256 `5BDB8251E42C64220AB1111DAC627CAFC889DC147488AF8059768E98C86F39DA`。
  - 旧版备份：`.bak-20261112185913`（两个实例同时间戳，复制器多模式之前）。

### 13.9 批量输出 N（2026-11-13）

- 数据：两个方块实体新增 `BatchSize`（1–64，默认 1）与不持久化的 `batchCounter`；读档 clamp，旧档默认 1；`InfDataVersion` 保持 `2`。
- 行为：仅当“输出开启 + 无限源/内容存在 + 红石允许”时递增计数器；达到 N 清零并连续调用 N 次 `pushToNeighbors()`。
  - 与逐 tick 输出等价：同样的总推送次数、同样的接收/丢弃语义，只是把 N tick 的工作集中到一次突发，平均速率不变；
  - 红石关闭、输出关闭期间不累计；修改批量值立即清零计数。
- 网络：1.20.1 新增 `SetBatchPacket`（index 3）、26.3 新增 `SetBatchPayload` 与 `ClientRateRequestSender.sendBatch`；服务端校验容器、类型后调用 `setBatchSize`（越界保持原值）；协议 `PROTOCOL` / 双向 registrar 升到 `"5"`。
- GUI：新增 `GeneratorPage.BATCH`、第四个标签“批量”与独立纹理 `inf_source_batch.png`（184×178，无玩家物品栏，不复用 I/O/红石纹理）：
  - 标题“批量输出”与右上 `×`；批量行 y=39：标签框 10–52、输入框 58–150、`✓` 155–175；
  - 信息行 y=54：左“周期 N tick”、右“单次 N×总速率”；说明行 y=67；
  - 帮助面板 y=90–133 三行；批量输入框纳入 E 键聚焦保护与 Enter 提交；
  - 四个标签后把内边距从 10 收到 6，避免英文 “Redstone + Batch” 时标签总宽超出 184；
  - 语言键中英各 15 条（`page.batch`、`batch.*`）。
- 构建与部署（均 `--offline`）：
  - 1.20.1：`compileJava`、`build`（含 `reobfJar`）通过；部署 SHA256 `FAB4951AB7650C8013DECC1FB6782C2C43490FB55BE7BB987D5D220F534638C4`。
  - 26.3：`compileJava`、`build` 通过；部署 SHA256 `41EB1906F39051F0773CD455344E7BC79E9051823579F04A9D568C70A04FEB06`。
  - 旧版备份：`.bak-20261113105014`（批量输出之前）、`.bak-20261113105106`（标签间距修正前）。
- 第四阶段（红石/比较器/批量/脉冲）至此全部完成，等待统一验收。

### 13.10 首轮验收问题修复（2026-11-13）

- 输入框无法编辑（主要出现在普通模式）：
  - 原因：速率结果包返回时无条件 `setValue`，且每秒刷新会重置光标/高亮；服务端回包与本地输入存在竞争。
  - 修复：四份界面新增 `editingField`，点击输入框即锁定该字段；锁定期间任何服务端结果与周期刷新都不覆盖；每帧仅在焦点丢失时重新聚焦，保证光标可见；点击其他控件或切页时解除锁定并恢复同步。
- 红石/批量页文字省略：
  - 红石与批量的帮助面板由 y=90–133 扩展到 y=90–162，直接使用贴图下方原有的空白区；
  - 帮助文本改为 6 行、行距 11，可用宽度 158，恢复完整说明，不再依赖缩短文案；
  - 英文红石标题、状态、比较器、脉冲说明仍保持短标签以适配固定小框。
- 复制器模式无法切换：
  - 原因：`player.pick` 未命中时仍返回 `BlockHitResult`（类型 MISS），原 `instanceof BlockHitResult` 判断恒为真，模式循环永远被跳过。
  - 修复：改为判断 `getType() == HitResult.Type.MISS`。
- 复制器加入批量字段：卡片新增 `BatchSize`，`ALL` 一并粘贴；新增 `BATCH` 粘贴模式（只写批量值）；tooltip 与模式提示同步更新。
- 构建与部署（均 `--offline`）：
  - 1.20.1：`compileJava`、`build`（含 `reobfJar`）通过；部署 SHA256 `BF79FA17F61449C9BCD9645841B27BF50F67EAFC568D1889EBF5069B5C125657`。
  - 26.3：`compileJava`、`build` 通过；部署 SHA256 `5F9132127DD7E78CF47F2E02F8AF7A4F180AE9F858BBE087985717E9254A0C4A`。
  - 旧版备份：`.bak-20261113114959`（首轮修复）、`.bak-20261113115037`（焦点保护前）、`.bak-20261113115333`（扩展面板前）。

### 13.11 英文显示名修正（2026-11-13）

- 仅修改英文语言文件的显示名，不动注册 ID：`Infinity Fluid Generator` → `Infinite Fluid Generator`，`Infinity Item Generator` → `Infinite Item Generator`。
- 方块 ID 仍为 `infwhat:inf_fluid_generator` / `infwhat:inf_item_generator`，物品、方块实体、存档、配方与标签均不受影响，无需迁移。
- 构建与部署（均 `--offline`）：
  - 1.20.1：部署 SHA256 `8C8BCC6BE2AEC0A37BBC71D75DE51129E1AFA0AFFF9D3FD0A18E596001A9C9F1`。
  - 26.3：部署 SHA256 `C9B4D882671D695EA196384D49A81552D8138D3704C5222980772BDF259B9A39`。
  - 旧版备份：`.bak-20261113121314`。

### 13.12 输入框字符输入回归修复（2026-11-13）

- 现象：13.10 的输入框锁定补丁后，所有输入框只能显示焦点，无法输入字符。
- 原因：点击输入框时绕过了原版 `Screen.mouseClicked` 的焦点登记，`Screen.getFocused()` 仍为空；字符输入走 `charTyped` → `getFocused()`，因此全部被丢弃。
- 修复：点击输入框后仍调用 `super.mouseClicked(...)`，由原版完成屏幕级焦点登记；本地 `editingField` 继续用于防止服务端回包覆盖。
- 构建与部署（均 `--offline`）：
  - 1.20.1：部署 SHA256 `18A5BCA76713FF688872EFFC24569DE76A81842752E171768783270ED2794E06`。
  - 26.3：部署 SHA256 `A2A9C19E80272BD2B9F11F08FEEB136977FE7E18F8BA1330765EA79577385E64`。
  - 旧版备份：`.bak-20261113122042`。

### 13.13 §6 错误提示补齐（2026-11-13）

- 新增三类动作栏提示，仅发送给当前打开该发生器 GUI 的玩家，且最多每 100 tick 一次，避免目标长期满载时刷屏：
  - 无开启输出面：`message.infwhat.status.no_sides`；
  - 目标已满：`message.infwhat.status.target_full`；
  - 目标拒绝接收：`message.infwhat.status.target_rejected`。
- 判定逻辑（物品/流体一致）：
  - 本 tick 至少有一个目标接收 → 正常，不发提示；
  - 全部未接收，但存在“可接受该物品/流体”的目标槽/储罐 → 目标已满；
  - 全部未接收且所有目标都不接受该类型 → 目标拒绝。
- 物品通过 `IItemHandler.isItemValid` / `ResourceHandler<ItemResource>.isValid` 判定；流体通过 `IFluidHandler.isFluidValid` / `ResourceHandler<FluidResource>.isValid` 判定。
- 服务器限速提示此前已实现（速率提交失败原因），本轮无需改动。
- 构建与部署（均 `--offline`）：
  - 1.20.1：`compileJava`、`build`（含 `reobfJar`）通过；部署 SHA256 `11579B6025D96A5BBFF8AAEE38DBDB31D5AA718AF778E24351131ACBE46A7BAB`。
  - 26.3：`compileJava`、`build` 通过；部署 SHA256 `A17A4C0A93ABFC3D0394AEEF7EA62F1D0341D6C61CD78473D18A978A6180CF2F`。
  - 旧版备份：`.bak-20261113122654`。

### 13.14 第五阶段：防卡顿与按需输出（2026-11-13）

- 失败退避：`OUTPUT_RETRY_INTERVAL = 20`。一次批次输出没有接收（满/拒绝/无目标）后进入 20 tick 低频重试；成功立即恢复每 tick/每批次节奏。退避期间跳过 capability 查询与插入调用。
- 唤醒：输出由停用/红石门控转为可用时自动清零退避；方块 `neighborChanged`（1.20.1 六参、26.3 带 `Orientation`）转发到方块实体 `wakeOutput()`，放置/拆除容器或管道后下一 tick 立即重试；目标因内部容量变化恢复时最多等待 20 tick。
- 多面轮询：每次推送从 `pushStartSide` 开始并按面轮转，避免固定从 DOWN 开始总是先喂同一面。
- 未缓存 `IItemHandler` / `ResourceHandler`，避免邻居替换后引用失效；退避已足够降低查询频率。
- 语义不变：不缓存、不复制、不吞物品/流体；批量、脉冲、红石、比较器与复制器行为不变。
- 构建与部署（均 `--offline`）：
  - 1.20.1：`compileJava`、`build`（含 `reobfJar`）通过；部署 SHA256 `CD0048AD3431EEE8D4523F0DFB7CE8224D3AB2C8BECB556649C98BBD5C4131F5`。
  - 26.3：`compileJava`、`build` 通过；部署 SHA256 `3726568E49F924DDA573462A4323094EE24DB3788E855C41A00D3E11765D2BAF`。
  - 旧版备份：`.bak-20261113124520`。

### 13.15 小重构：OutputStatus 助手（2026-11-13）

- 新增 `OutputStatus`（1.20.1 / 26.3 各一份，位于 `block/entity`）：
  - 统一结果常量 `NONE / OK / FULL / REJECTED / NO_SIDES`；
  - 统一 `merge(...)` 合并多面/多批次结果；
  - 统一 20 tick 失败退避与 `wake()`；
  - 统一 100 tick 动作栏提示节流与“仅发给正在查看该 GUI 的玩家”。
- 物品/流体方块实体改为持有 `OutputStatus`，删除各自的常量、退避字段、`mergeOutcome`、`notifyOutcome`，行为不变。
- 评估后未改“手动渲染 EditBox”：1.20.1 的输入框没有 `addRenderableWidget`，`super.render` 不会绘制它们，手动 `render` 是必需的；删除会导致输入框不可见。
- 未改 `applyOutputConfiguration` 等旧入口，留待确认调用关系后处理。
- 构建与部署（均 `--offline`）：
  - 1.20.1：`compileJava`、`build`（含 `reobfJar`）通过；部署 SHA256 `300ABBDF25EF216545D2DB9F4A138564D7BB8E892F21321D52B4B4D9D47DD6B2`。
  - 26.3：`compileJava`、`build` 通过；部署 SHA256 `776E8FD9DAC1BCE497AA0E94B135267E882BF970D71D7CE82F83F83C0C6298ED`。
  - 旧版备份：`.bak-20261113190517`。

### 13.16 第六阶段 P0：1.20.1 Fabric 移植（2026-11-13）

- 工程环境：Fabric Loader `0.20.1`、Fabric API `0.92.12+1.20.1`、Loom `1.10.5`、官方 Mojang 映射、JDK 17；`mod_version=2.2.0dev`。
- 已移植第一至第五阶段全部功能：
  - 方块实体：六面速率（物品个/t、流体 mB/t）、红石模式、脉冲、批量 N、比较器输出、20 tick 失败退避、面轮询、`OutputStatus` 助手、`InfDataVersion=2` 与 2.1.x 旧档迁移。
  - 方块：`hasAnalogOutputSignal` / `getAnalogOutputSignal` 接 `getComparatorOutput()`；`neighborChanged` 调 `wakeOutput()`。
  - 菜单：`VisibilitySlot` 隐藏/恢复玩家背包；物品/流体红石按钮 ID 8..11；补齐六面速率、总速率、红石、脉冲、批量读取接口。
  - 网络：`set_output_rate`、`output_rate_result`、`set_redstone`、`set_batch` 四个 channel；服务端校验 `containerId`、`stillValid`、面范围与 `[limits]` 限速，再回执原因。
  - 界面：主页 / IO 列表 / 面详情 / 红石 / 批量五页与单位切换、错误提示；`inf_source_face/redstone/batch.png` 与中英文语言键已打包。
  - 复制器：`ALL / OUTPUT / RATE / REDSTONE / BATCH` 多模式、右键空气循环、潜行右键空气清空、潜行复制、普通粘贴。
  - 配置：`[limits]` 四键默认段、解析与钳制。
- Fabric 特化适配：
  - 物品/流体输出走 `ItemStorage.SIDED` / `FluidStorage.SIDED` + `Transaction.openOuter()`，只在接收量大于 0 时 `commit()`；目标侧查询用 `direction.getOpposite()`。
  - 流体内部 droplets 与 mB 换算（`DROPLETS_PER_MB = 81`），GUI、NBT、速率模型仍用 mB。
  - 流体预览用 `FluidRenderHandlerRegistry` 的 `getFluidSprites` / `getFluidColor`；流体显示名用 `FluidVariantAttributes.getName(variant)`，与 Forge `FluidStack.getDisplayName()` 对齐（避免显示成 “Water Bucket”）。
  - 菜单用 `ExtendedScreenHandlerFactory` + `ExtendedScreenHandlerType` 传递 BlockPos；块 `use` 调 `ServerPlayer.openMenu(generator)`。
- 构建：`gradlew build` 通过；产物 `core/Fabric Ver/1.20.1/build/libs/infwhat-1.20.1-fabric-2.2.0dev.jar`，SHA256 `B5BFE8CAF9A017CAEF8843DC0CDE72FBC76328BFF18DC04FFED46C6D9C2BFBE9`；已确认 jar 内含新增类、三张 GUI 纹理与语言文件。
- 语言修正（2026-11-13 冒烟反馈）：Fabric 分支合并 2.2 语言时保留了 2.1 的旧值，`gui.infwhat.io.rate.label` 仍是“速率/Tick”，而代码会再追加 `/t`、`/s`、`/min`，导致显示成“速率/Tick/t”并压到输入框。已将 Fabric/1.20.1/1.20.2/1.20.4 的 6 个差异键同步为 Forge 1.20.1 的 2.2 文案（速率标签、两条输入提示、两条 tooltip、复制器说明），其余键值逐项比对一致。
- 部署：`D:\xrk\versions\1.20.1-Fabric 0.20.1\mods\infwhat-1.20.1-fabric-2.2.0dev.jar`；复制后 SHA256 与产物一致。该实例还装有 Fabric API 0.92.12、Mod Menu 7.2.2、JEI 15.74.0、mezz config 0.7.1。语言修正版已重新部署，SHA256 `B5BFE8CAF9A017CAEF8843DC0CDE72FBC76328BFF18DC04FFED46C6D9C2BFBE9`；旧 jar 备份为 `mods/infwhat-backup/infwhat-1.20.1-fabric-2.2.0dev.jar.bak-20261113211615`。
- 未验证 / 已知边界：
  - 1.20.1 Fabric 已于 2026-11-13 通过冒烟（用户验收）；`功能清单` 8.2 已勾选。
  - Fabric `Storage.supportsInsertion()` 只能表示“是否支持插入”，无法像 Forge 的 `isItemValid` / `isFluidValid` 精确区分“目标满”与“类型拒绝”；类型不匹配时提示可能显示为“目标已满”。
  - 流体预览依赖已注册的 `FluidRenderHandler`；未注册的模组流体不画预览，但名称/ID/数量仍显示。
- 下一步：进入 Fabric 1.20.6（DataComponents 子家族）与 1.21.x；1.20.1 Fabric 冒烟已通过并勾选 8.2。

### 13.17 第六阶段：Fabric 1.20.x 近亲批与 NeoForge 1.20.1（2026-11-13）

- 策略：用户确认按 API 家族批量移植。Fabric 1.20.x 以 1.20.1 Fabric 为模板；NeoForge 1.20.1 以 Forge 1.20.1 为模板。
- Fabric 1.20.2：
  - 复制 20 个 2.2 源文件、6 张 GUI 纹理；语言文件合并后 182 键；`mod_version=2.2.0dev`。
  - 版本适配：`renderBackground(GuiGraphics, mouseX, mouseY, partialTick)`（1.20.2 起没有单参重载）。
  - `gradlew build` 通过；产物 SHA256 `C487790F2C8A1255666C912101C1C5B01D14C59AB2EC7E4E138F5CDDD857C40C`；已部署到 `D:\xrk\versions\1.20.2-Fabric 0.20.1\mods`，复制后哈希一致，2026-11-13 通过冒烟。
- Fabric 1.20.4：
  - 同 1.20.2，另加两处 1.20.4 API 适配：
    - `BaseEntityBlock.codec()` 为抽象方法 → 两个方块补 `MapCodec` + `simpleCodec(...)`。
    - `Block.playerWillDestroy(...)` 返回 `BlockState` → 物品发生器改为返回 `super.playerWillDestroy(...)`。
  - `gradlew build` 通过；产物 SHA256 `709247B766966E47B6990710912E309A8BB474F574303E8EF29663DCEF5F8EFB`；已部署到 `D:\xrk\versions\1.20.4-Fabric 0.20.1\mods`，复制后哈希一致，2026-11-13 通过冒烟。
- NeoForge 1.20.1：
  - 该分支构建在 Forge `47.1.106` 上、仍用 `net.minecraftforge.*` 包，可复用 Forge 1.20.1 的 20 个 2.2 源文件、纹理与语言合并。
  - 工程差异修复：
    - `ResourceLocation.fromNamespaceAndPath` 在该 Forge 版本不存在 → 两份屏幕 10 处与 `ModNetworking` 通道名改回 `new ResourceLocation(...)`。
    - 配置注册恢复为 `ModLoadingContext.get().registerConfig(...)` 的无参 `register()`。
  - `gradlew build --offline` 通过（在线会卡在 `maven.neoforged.net` 连接超时）；产物 SHA256 `667CBFCD565115FB8D9D7487910746B01A0C4E14270D99179C6CE968C6C3B4A8`；已部署到 `D:\xrk\versions\1.20.1-NeoForge_47.1.106\mods`，复制后哈希一致，2026-11-13 通过冒烟。
- 语言修正：Fabric 1.20.2 / 1.20.4 与 1.20.1 一起同步了 6 个 2.2 文案键，产物已重新构建（SHA256 见上）。
- 结论：Fabric 1.20.2 / 1.20.4 与 NeoForge 1.20.1 已完成移植、构建、部署，并于 2026-11-13 通过冒烟。`Fabric 1.19.x / 1.18.2` 属于 `PoseStack` GUI 子家族，`Fabric/NeoForge 1.20.6+` 属于 DataComponents 子家族，需要单独适配，不能直接复制。

### 13.18 第六阶段：Fabric 1.20.6（组件化子家族，2026-11-13）

- 以 Fabric 1.20.1 的 2.2 为逻辑模板、以 1.20.6 的 2.1 为 API 模板完成移植；`gradlew build` 通过。
- 关键适配：
  - 方块实体：`saveAdditional(tag, registries)` / `loadAdditional(tag, registries)` / `getUpdateTag(registries)`；物品存档用 `ItemStack.save(registries)` / `ItemStack.parseOptional(registries, ...)`。
  - 流体存档沿用 1.20.6 2.1 的 `Fluid`（注册 id 字符串）+ `Amount`（droplets）格式，兼容 2.1 世界；速率、红石、批量、`InfDataVersion` 用 2.2 新键。
  - 复制器卡片：`DataComponents.CUSTOM_DATA` + `CustomData.update`，卡片内部 NBT 结构（`Configuration`/`PasteMode`/六面速率/红石/批量）与 1.20.1 2.2 相同。
  - 网络：四个 `CustomPacketPayload`（`SetOutputRatePayload`、`OutputRateResultPayload`、`SetRedstonePayload`、`SetBatchPayload`），`PayloadTypeRegistry` + `StreamCodec`；服务端校验与回执逻辑照搬 2.2。
  - 菜单：客户端构造改为 `(int, Inventory, BlockPos)`，配合 `ExtendedScreenHandlerType(..., BlockPos.STREAM_CODEC)`；BE 实现 `ExtendedScreenHandlerFactory<BlockPos>` + `getScreenOpeningData`。
  - 方块：保留 1.20.6 的 `codec()` 与返回 `BlockState` 的 `playerWillDestroy`，补比较器输出与 `neighborChanged → wakeOutput()`。
  - 界面：2.2 五页 + 单位切换；`renderBackground(graphics, mouseX, mouseY, partialTick)`；速率/红石/批量发送改为 payload。
- 构建：产物 `core/Fabric Ver/1.20.6/build/libs/infwhat-1.20.6-fabric-2.2.0dev.jar`；SHA256 `FC14B0D1BD80B4629CFB3B277A58F11DCC73807489A8EA30161B66A5906D5771`。
- 部署：`D:\xrk\versions\1.20.6-Fabric 0.20.1\mods`，复制后哈希一致；2026-11-13 通过冒烟。
- 已知风险：首次在 1.20.6 加载 2.1 存档时，旧的单一 `OutputRate`/`OutputRateMb` 会迁移为六面统一值；`CustomData` 卡片在 1.20.1 与 1.20.6 之间不保证可直接互用。

### 13.19 第六阶段：Fabric 1.21.1 与 26.3 并行移植（2026-11-13）

- Fabric 1.21.1：
  - 以 1.20.6 的 2.2 为模板；唯一 API 差异是 `ResourceLocation` 构造器已移除，新代码 14 处改用 `ResourceLocation.fromNamespaceAndPath`。
  - `ModBlockEntities` 按编译需要改用 `getFluidHandler` / `getItemHandler`。
  - 构建通过；SHA256 `89953CE804E7C48528138660DAB9E9462E665F4F185B25A32A902F544E341B30`；已部署到 `D:\xrk\versions\1.21.1-Fabric 0.20.1\mods`，2026-11-13 通过冒烟。
  - 风险：实例 Fabric API `0.116.18` 与编译用 `0.116.17` 小版本不同，需实机确认。
- Fabric 26.3：
  - 以 1.20.6 的 2.2 为逻辑模板、26.3 的 2.1 为 API 模板。
  - 适配：`Identifier`（`fromNamespaceAndPath`/`tryParse`）；存档改为 `ValueOutput`/`ValueInput`，物品用 `ItemStack.OPTIONAL_CODEC`，流体保留 `Fluid` + `Amount`；2.2 新键用 `putInt/putLong/putBoolean` 与 `getIntOr/getLongOr/getBooleanOr`；`getUpdateTag` 返回 `saveWithoutMetadata(registries)`；`level.isClientSide()` 改为方法调用；payload 用 `FriendlyByteBuf` 与 `serverboundPlay()/clientboundPlay()`；界面适配 26.3 的 `GuiGraphicsExtractor`、`extractBackground/extractLabels/extractRenderState`、`MouseButtonEvent`。
  - 构建通过（JDK 25，`--offline`）；SHA256 `1FA622E1ECE2945BDF8A463B70AF76A35FD1EBF55A817FC52D02D5ACBC9B5AF8`；已部署到 `D:\xrk\versions\26.3-Fabric 0.20.1\mods`，2026-11-13 通过冒烟。
- 结论：Fabric 1.20.6、1.21.1、26.3 均完成移植、构建、部署，并于 2026-11-13 通过冒烟。

### 13.20 第六阶段：Fabric 1.21.x / 26.x 批量移植（2026-11-13）

按 API 形态分三组并行移植，全部 `gradlew build` 通过；本轮按要求只构建，未部署、未实机测试。

| 分支 | 分组/模板 | SHA256 |
|---|---|---|
| 1.21 | 1.21.1 | `1F03ED811BCC26130841671C1D37976E83DD9793D04EF53991A117AB4C36E878` |
| 1.21.4 | 1.21.1 | `92D9A9C700B15F34B6727155D923E62C3063A79E931B8A37380F979214565EF4` |
| 1.21.5 | 1.21.1 | `7D76EDF7F479178449078F20925C6E44659C3C32ED0A1A74B72DC61AD858889F` |
| 1.21.8 | 1.21.1 + ValueIO | `D4FE924CEF94319587B2E4EB3D0C92838259C23CBFBA4EBF1BCF22DD7C0DA8B1` |
| 1.21.9 | 1.21.1 + ValueIO | `B35A307C81FE481D6DFF8530EDF4A282DB04283FB86FD97E4F20B039F84B21B2` |
| 1.21.10 | 1.21.1 + ValueIO | `F57ADD293F94D6C51EB64A924A862C164950451A0D51DFB9EB91330C88B5D4D5` |
| 1.21.11 | 1.21.1 + ValueIO + Identifier | `DBD188C632369A1DA0FD2B9B104BE748A4C6B1F5CD1963E32D026CE8C5160EE6` |
| 26.1 | 26.3 | `8AD3B093208DB5E442900B1A7F3A99A4742C321AC842C083D76D86B3D85A1F06` |
| 26.1.2 | 26.3 | `90684AE0FED80D2B38466ECF2D942BD124876CB425F75D64A3299E395719E180` |
| 26.2 | 26.3 | `9EC536E76C5355CE2EA3CCE0890CEA146BF3AC35F2D481E720AD86D28335DDC6` |

- 1.21 / 1.21.4 / 1.21.5：以 1.21.1 为模板；1.21.4 起 `neighborChanged` 增加 `Orientation` 参数、`Item.use` 返回 `InteractionResult`、GUI 需要 `RenderType::guiTextured`；1.21.5 进一步改用 `getIntOr/getLongOr/getBooleanOr` 与 5 参 `appendHoverText`。
- 1.21.8–1.21.11：逻辑沿用 1.21.1，存档改用各分支 2.1 的 `ValueOutput/ValueInput`；1.21.11 改用 `Identifier`；1.21.9+ 适配 `isClientSide()` 方法、`MouseButtonEvent`、`RenderPipelines`、`setTooltipForNextFrame`。
- 26.1 / 26.1.2 / 26.2：以 26.3 为模板；差异为 `Minecraft.screen`/`gui.screen()`、`gui.setOverlayMessage`/`gui.hud`、`Prediction` 仅 26.3、`MouseButtonEvent.button()` 数值不同。
- 全部 `mod_version=2.2.0dev`，6 张 GUI 纹理与 182 键中英文语言已同步。
- 未测试 / 风险：仅编译级验证；旧存档迁移、GUI 布局、输入框交互、复制器卡片与错误提示未实机确认。

### 13.21 第六阶段：NeoForge 四个代表分支（2026-11-13）

按用户下载的测试实例，先移植并部署四个代表分支；其余 NeoForge 分支后续用同一组实例代表测试。

| 分支 | 关键适配 | SHA256 |
|---|---|---|
| 1.20.6 | `Capabilities.ItemHandler/FluidHandler.BLOCK`、payload 网络、`CompoundTag + HolderLookup.Provider`、`GuiGraphics` | `E00FD80C78CCC23EEE533871AB0996737F1C5576B8A978EA9C64E0540FF0EE98` |
| 1.21.5 | 同上，另加 `Item.use` 返回 `InteractionResult`、`RenderType::guiTextured`、`Orientation` 版 `neighborChanged` | `4A7DEB2D446A65C6FBA6C38BCA4EBFF554838FB12050766219CEB4AF103FF3F7` |
| 1.21.11 | `ResourceHandler<ItemResource/FluidResource>`、`ValueOutput/ValueInput`、`Identifier`、`GuiGraphics`、payload | `0266AFCB7A7217B6B14725F85C0E07962DE947F185610D8FB6B3634EA1B0E301` |
| 26.2 | 以 26.3 为模板；SDL 扫描码→GLFW 键值、`Prediction`→`player.drop(stack,false)`、配置 `LOCAL`→`COMMON` | `6362768CA89EDA564B1B913D13EE0EDE9E2C781D658364E2479BF5255544DBE5` |

- 部署：
  - `D:\xrk\versions\1.20.6-NeoForge_20.6.144\mods`
  - `D:\xrk\versions\1.21.5-NeoForge_21.5.101\mods`
  - `D:\xrk\versions\1.21.11-NeoForge_21.11.48\mods`
  - `D:\xrk\versions\26.2-NeoForge_26.2.0.93\mods`
  - 四个实例的 mods 目录原为空，未删除其他文件；复制后哈希与产物一致。
- 1.20.6 构建环境：曾为绕开 `maven.neoforged.net` 超时在 `settings.gradle` 加阿里云镜像、`build.gradle` 固定 log4j 2.11.2；已全部还原。开启外网后用原始配置重建成功，产物哈希仍为 `E00FD80C78CCC23EEE533871AB0996737F1C5576B8A978EA9C64E0540FF0EE98`，与已部署 jar 一致，无需重新部署。
- 未测试 / 风险：四个代表分支均只做了编译级验证；1.20.6/1.21.5 的能力仍走 `IItemHandler`，1.21.11/26.2 走 `ResourceHandler`，二者的“目标满/拒绝”提示精度不同；旧 2.1 存档迁移未实测。

### 13.22 NeoForge 26.x 模组列表图标修复（2026-11-14）

- 现象：26.2 / 26.3 的模组详情页能显示 logo，但左侧模组列表没有小图标。
- 原因：NeoForge 26.x 弃用了 `logoFile`，改为 `bannerFile`（详情横幅）+ `iconFile`（方形列表图标）；我们只写了旧的 `logoFile`，所以只有详情页生效。NeoForge 自己的元数据也是 `bannerFile="neoforge_logo.png"` + `iconFile="neoforge_icon.png"`。
- 修复：26.1 / 26.1.2 / 26.2 / 26.3 的 `neoforge.mods.toml` 模板改为：
  - `bannerFile="logo.png"`
  - `iconFile="logo.png"`
  - `logo.png` 为 256×256 方形 PNG，已在 jar 根目录，可直接作为方形图标。
- 重建：
  - 26.3：SHA256 `8B2CBA0664231FA35D9059F162A909B1115B1A6AA5A91BFE0FD2F6BF36A4C3CF`；已重新部署到 `D:\xrk\versions\26.3-NeoForge_26.3.0.102\mods`，旧 jar 备份在 `mods\infwhat-backup`。
  - 26.2：SHA256 `1003FC3D07FBB08428B96AF417C00B503EFBA9828C935FEFBA19D38B55B4201D`；26.2 测试实例目录已被移除（`D:\xrk` 只剩 libraries），暂未部署，待实例恢复后补。
- 其他 NeoForge 1.21.x / 1.20.x 分支仍使用 `logoFile`（这些版本没有 26.x 的拆分字段），本次未改。
- 待验证：重启 26.3 实例看列表小图标是否出现；26.2 实例恢复后同样验证。

### 13.23 第六阶段：NeoForge 剩余 10 个分支（2026-11-14）

以 1.20.6 / 1.21.5 / 1.21.11 / 26.2 四个代表分支为模板批量移植，全部 `gradlew build` 通过；按要求只构建，未部署、未实机测试。

| 分支 | 模板/关键差异 | SHA256 |
|---|---|---|
| 1.20.2 | 1.20.1 旧式 `ForgeCapabilities` + `SimpleChannel` + 物品 NBT | `01EE5921849AAF8B4D1735370CDD7C921FC48A723F792DCF4E7A91B3E4450E8B` |
| 1.20.4 | 1.20.6 的 `Capabilities.*.BLOCK` + payload | `E96F209AB464F29CBB0FBC9927EB9DB567BF33C40AEF84540123BDC8E31CC79A` |
| 1.21 | 1.21.5；`Item.use` 返回 `InteractionResultHolder`、6 参 `neighborChanged` | `8CA959CCE84219A287F32FFAB41DAEC6862B841954983E1B24D926BAF83414D4` |
| 1.21.1 | 同 1.21 | `6E4D04EA211EE63CAA7C8D7FAA168D55AC22BD738EA46384FB213DAECF31E12C` |
| 1.21.4 | 1.21.5；`InteractionResult`、`Orientation`、`RenderType` | `D5F789EB0DB1D85F1AC94A54B95643D7049C9426EE15C38B956060866D0FCD87` |
| 1.21.8 | 旧 `IItemHandler`/`IFluidHandler` + `ValueOutput/ValueInput`，GUI 回退 `double/int` 输入 | `7343090CC51F90A6B06AAF2A046C416E20A98720A5E73EF3C0C5945B13DBEA58` |
| 1.21.9 | `ResourceHandler` + `Transaction.open(null)` | `BCACCD67AF13314F30AAE88ABB04599022D62258275B6CD3D76896B9D9BEF5CA` |
| 1.21.10 | `ResourceHandler` + `openRoot()`；`FluidUtil` 声音/GameEvent 内联 | `26EFA3668C7160260E03309A1CAE743AAB44EB87F1D7F2A8F43E1ABAE67D5240` |
| 26.1 | 26.2；`gui.setOverlayMessage`、`minecraft.screen`、两参 `player.drop` | `42C30BE9BEF8E8E6A372C43EFFA4049B9C583AF1DA7715A075D4E6A695157C5B` |
| 26.1.2 | 同 26.1 | `4E46C1A95857CA8AC1FE5F78175D09B48A546AF947460F48E75BCDEC17C8C514` |

- 全部为 `mod_version=2.2.0dev`，6 张 GUI 纹理、182 键中英文语言（`gui.infwhat.io.rate.label` = 速率/Rate）。
- 26.1 / 26.1.2 的 `neoforge.mods.toml` 保留了 `bannerFile` + `iconFile`。
- 未测试 / 风险：仅编译级验证；1.20.2 仍用弃用的 `DistExecutor`，1.21.8 的旧 handler 吞吐受 `ItemStack` 上限影响，1.21.9/1.21.10 的声音逻辑为内联等价实现；这些都需要后续实机抽查。

### 13.24 第六阶段：Fabric 旧 GUI 家族（1.18.2 / 1.19.2 / 1.19.4，2026-11-14）

以 Forge 1.20.1 的 2.2 为逻辑模板、各分支 2.1 的 `PoseStack` 渲染为 API 模板完成移植；三支均 `gradlew build` 通过，已部署，2026-11-14 通过冒烟。

| 分支 | SHA256 |
|---|---|
| 1.18.2 | `53478BC71410E1FF5DE6A4982C8DBE34E76F32622983E6FB96063FD06941705E` |
| 1.19.2 | `392C249F48832671020DFC28767B44153CF0D379F5EFE7C419D679868B0207CB` |
| 1.19.4 | `3A214E6BDF08D9FD3AF4315CE948EAE6BD0819DFBA93F45B3185B24C86B6D639` |

- PoseStack 转换：`graphics.fill → GuiComponent.fill`、`drawString → Font.draw`、`drawCenteredString → GuiComponent.drawCenteredString`、`blit → GuiComponent.blit`（配合 `RenderSystem.setShaderTexture`）、`renderTooltip → Screen.renderTooltip(pose, ...)`；`renderBg/render` 使用 `PoseStack`，保留手动 `EditBox.render(pose, ...)`。
- 1.19.2 额外适配：`BuiltInRegistries → Registry`、`copyWithCount → copy + setCount`、`setFocused → setFocus`、`setHint → setSuggestion`；流体预览用 `POSITION_TEX_COLOR` 自绘四边形。
- 1.18.2 额外适配：`Component.translatable/literal/empty → TranslatableComponent/TextComponent`、`BuiltInRegistries → Registry`、移除不存在的 `handleUpdateTag` 覆写、复制器用 `getPlayerPOVHitResult` 替代 `player.pick`。
- 部署：`D:\xrk\versions\1.18.2-Fabric 0.20.1\mods`、`1.19.2-Fabric 0.20.1\mods`、`1.19.4-Fabric 0.20.1\mods`；复制后哈希与产物一致，三个 mods 目录原为空。
- 三支均为 `mod_version=2.2.0dev`，6 张 GUI 纹理、182 键语言（`gui.infwhat.io.rate.label` = 速率/Rate）。
- 已知风险：Fabric `Storage` 无法区分“目标满”和“类型拒绝”，`REJECTED` 提示基本不触发；1.19.2 流体叠图依赖自定义顶点绘制，图集绑定变化时可能偏色。三支已于 2026-11-14 通过冒烟。

### 13.25 第六阶段：Forge 剩余 7 个分支（2026-11-14）

以 Forge 1.20.1 的 2.2 为逻辑模板、各分支 2.1 的渲染/API 为模板完成移植；7 支均构建、部署并通过冒烟。

| 分支 | 渲染/API | SHA256 |
|---|---|---|
| 1.19.4 | `PoseStack` + `SimpleChannel` + `Capabilities` | `77D29015DC0F67FA4543BE47847E5864E5B826ECC06C9825FA8BED06B8FC7A66` |
| 1.19.2 | `PoseStack`；`Registry`、`copy+setCount`、`setFocus` | `D99DD2174F60338DE92334F51D340B9128D15654863A2FCE2167420FDB951089` |
| 1.18.2 | `PoseStack` + `SimpleChannel` + `Capabilities` | `3CA05671DF416FF03F55207461075B38B1F2E701749BF473CF050759FB5040AF` |
| 1.16.5 | `MatrixStack` + `TextFieldWidget` + `ITextComponent` + `ActionResult` | `9AEDDF22D7D33CD19C72A17D8AC32C4BD3041036676E4B80E7BF249D2A34BFDC` |
| 1.12.2 | `GlStateManager` + `GuiTextField` + `NBTTagCompound` + `IMessage` | `5C6A43F20F05B8EBF499AB61A52F15DE6904A1E079A5C817EB54F08ED4F89B80` |
| 1.8.9 | `GlStateManager` + `GuiTextField` + `Capabilities` | `042692E583E8EEDFA8487EDAFC03237E348C2EF2D552955376EAB4D6CFC746AB` |
| 1.7.10 | `GL11` + `GuiTextField` + `IFluidHandler`/`IInventory` | `5BA91FEB8B41E82D316A04C76801B369E7C8EFE64347B41B40B4DDCBEBC3FC23` |

- 部署位置：`D:\xrk\versions\{1.19.4-Forge_45.4.5, 1.19.2-Forge_43.5.0, 1.18.2-Forge_40.3.12, 1.16.5-Forge_36.2.42, 1.12.2-Forge_14.23.5.2859, 1.8.9-Forge_11.15.1.2318, 1.7.10-Forge_10.13.4.1614}\mods`；复制后哈希与产物一致。1.19.2 实例原有 JEI/Jade/Mekanism 等，未动其他 mod。
- 修复（2026-11-14）：`ModItems` 原先无条件注册 `ARCANE_ORD_RECORD_SHARD`（奥术录序晶片），导致未安装 TC4/TC6 时该联动物品仍出现在创造标签；1.7.10 / 1.12.2 均改为 `ThaumcraftIntegration.isActive()` 门控，与奥术方块的注册条件一致。两支持仓已重建并重新部署（上表为新哈希）。
- 修复（2026-11-14，1.7.10 / 1.8.9）：红石页“工作/停止”两个脉冲输入框都使用 `RS_PULSE_ON_LABEL_Y`，叠在同一行；同时右边界仍是旧值 74/114，只占大框左侧一小段。四份旧 GUI 屏幕的 `createPulseField` 增加 `y` 参数（工作=39、停止=52），右边界同步为 150/170；1.12.2 与 1.16.5+ 检查后无此问题。
- 修复（2026-11-14，1.19.4）：启动报 “needs language provider javafml:46 or above... We have found 45”。根因是 `gradle.properties` 的 `loader_version_range` 从 1.20.1 模板带成了 `[46,)`，而 Forge 45.4.5 的 FML 是 45；已改为 `[45,)`。1.19.2 / 1.18.2 / 1.16.5 分别为 43/40/36，检查后正确。该问题与 Java 版本无关，1.19.4 应使用 Java 17。
- 修复（2026-11-14，1.19.4）：流体 GUI 的水显示为暗蓝色条。根因是 1.19.4 的 `GuiComponent.blit(sprite, ...)` 带色重载不会绑定方块图集，sprite UV 从当前 GUI 纹理采样；已在绘制前补 `RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS)`。1.19.2 / 1.18.2 / 1.16.5 走自定义 `POSITION_TEX_COLOR` 四边形并已绑定图集，1.20.1 的 `GuiGraphics.blit` 自带绑定，均不受影响。
- 修复（2026-11-14，1.7.10 / 1.8.9 / 1.12.2）：配置器显示为“无限源配置复制器.name”。根因是 2.2 语言合并时把 1.20.1 的基键 `item.infwhat.infinite_source_config_replicator=...` 带进了三支旧版 `.lang`，与 1.7.10–1.12.2 使用的 `.name` 键冲突；三个分支的中英文基键均已删除。同时旧版 tooltip 不会自动换行，长说明会把 tooltip 撑到屏幕外；三支的 `addInformation` 改为按 `；` 拆成多行。1.7.10 / 1.8.9 / 1.12.2 均已通过冒烟（上表为新哈希）。
- 1.12.2 / 1.7.10 为编译保留 Thaumcraft 联动，在各自 `libs/` 补了 Thaumcraft 编译依赖（不打包）；1.7.10 的 Gradle 2.14 需 JDK 8（`gradle.properties` 已指向 `D:\Java\jdk8u504-b01`）。
- 资源：7 支均含 6 张 GUI 纹理；现代支语言为 JSON，legacy 为 `.lang`；`gui.infwhat.io.rate.label` 均为 Rate/速率；版本 `2.2.0dev`。
- 风险：均未进游戏验证；1.19.2 的 `EditBox` 无 hint/纵向重定位 API，提示与布局可能略简；1.16.5 流体染色为自定义顶点四边形；1.12.2/1.8.9/1.7.10 的输入框焦点、五页负坐标布局、tooltip 需实机确认；1.7.10 的 `OutputStatus` 提示走聊天栏。

### 13.26 第六阶段：8.3 第一批近亲补齐（2026-11-14）

第一批原列 16 支，实际 15 支：NeoForge 没有 1.20 的独立发布线（20.x 只有 20.1.x = MC 1.20.1，已覆盖），故跳过 NeoForge 1.20。15 支全部构建通过；本轮按家族代表制只构建，未逐支进游戏冒烟，产物未部署。

| 分支 | 加载器 / API | 构建工具链 | SHA256 |
|---|---|---|---|
| Fabric 1.20 | Fabric API `0.83.0+1.20` | Loom 1.10.5 / Java 17 | `9D20B34510CF697819CB2E5AADDA276DFE6A02DD0C4F79E919BFAB16AE0D25C2` |
| Fabric 1.20.3 | Fabric API `0.91.1+1.20.3` | Loom 1.10.5 / Java 17 | `E55F8EEE2F9E6AD4BA56210546F603B151B37E30F1731866119B73F5D0BAEAF6` |
| Fabric 1.20.5 | Fabric API `0.97.8+1.20.5` | Loom 1.10.5 / Java 21 | `047C5ACDC90096752B950A40436487271B334D06292584A3EA1BC13BD4314850` |
| Fabric 1.21.2 | Fabric API `0.106.1+1.21.2` | Loom 1.10.5 / Java 21 | `7185F0B47F36B9BC4476839073C9BC5D962C238DF22B1A07B2A8BF6AE1EB2D65` |
| Fabric 1.21.3 | Fabric API `0.114.1+1.21.3` | Loom 1.10.5 / Java 21 | `0C899A1447EE138BCB3D15CE6684B4E7FAAF6F031877B3A987C62F57B539D82F` |
| Fabric 1.21.6 | Fabric API `0.128.2+1.21.6` | Loom 1.12.7 / Java 21 | `11E9F4EF8795E990C9B2E9AD1FB600D267693761ED52D1B5B121B520963FDAC1` |
| Fabric 1.21.7 | Fabric API `0.129.0+1.21.7` | Loom 1.12.7 / Java 21 | `B31C17AC37F7DE571E7CFE738B7C66C88113130F7150BA23FB68AAE5B12C6D8D` |
| NeoForge 1.20.3 | NeoForge `20.3.8-beta` | NeoGradle 7.0.116 / Java 17 | `0CDE5F11C675B79E63888D87D004CFF9C183F465F7ABFEA752A36872CA694ACC` |
| NeoForge 1.20.5 | NeoForge `20.5.21-beta` | NeoGradle 7.0.142 / Java 21 | `7A9C34C545C45C15D8930F839429465454545850AA333AB2B6CAA495F3FD7AD3` |
| NeoForge 1.21.2 | NeoForge `21.2.1-beta` | MDG 2.0.148 / Java 21 | `6948A0B985F0AA4EB64FAD02CFCE3B9AE8BB28B96EA5C99DD42B1302EF2A9E39` |
| NeoForge 1.21.3 | NeoForge `21.3.100` | MDG 2.0.148 / Java 21 | `EA96DDA7A286E01E80A11F879507AB672A4C5C25A31E8EF96610C00F5B8A7388` |
| NeoForge 1.21.6 | NeoForge `21.6.20-beta` | MDG 2.0.148 / Java 21 | `A2DCF4D4832488F00CF2CC0D978470A7831B2B0006BE24BF150B0CDCCA7D1249` |
| NeoForge 1.21.7 | NeoForge `21.7.25-beta` | MDG 2.0.148 / Java 21 | `FF2F2915015DD026EA9211AB1AF2D2A5F51E3B81A079A518BC4745278AC2B140` |
| Forge 1.12 | Forge `14.21.1.2443` | FG 2.3.10 / Java 8 | `E90BC024E966E982E1126823C0E18464E7B242288F450FEB9908123214E1FA0D` |
| Forge 1.12.1 | Forge `14.22.1.2485` | FG 2.3.10 / Java 8 | `F6DC77CA2116FDAEB79E372721564F4BDE123992EBBA935B79E6D12F223C3E12` |

- Fabric 1.20.5：1.20.5 的 `ExtendedScreenHandlerType` 只接受 `StreamCodec<RegistryFriendlyByteBuf, D>`，而 `BlockPos.STREAM_CODEC` 的上界是 `ByteBuf`；在 `ModMenuTypes` 内新增显式收窄的 `BLOCK_POS_CODEC`。同一分支的 `ServerPlayNetworking.Context` 还没有 `server()`，改为 `player.server.execute(...)`。
- NeoForge 1.20.3 / 1.20.5：这两个 NeoForge 线只发布旧版 userdev，没有 MDG 需要的 `neoforge-moddev-bundle` 变体；两支改用 NeoGradle userdev 构建。1.20.3 仍是旧网络 API，`ModNetworking` 直接复用 1.20.2 分支的 `SimpleChannel` 实现，`InfinityWhat` 改为调用 `ModNetworking.register()`，方块打开 GUI 改用 `NetworkHooks.openScreen`。1.20.5 源码已使用 `RegisterPayloadHandlersEvent` / `PayloadRegistrar`，无需改动。
- NeoForge 1.21.6：`ClientPacketDistributor` 尚未出现；客户端发送改为 `PacketDistributor.sendToServer`。1.21.7 保持 `ClientPacketDistributor`。
- Forge 1.12 / 1.12.1：只能用 FG2 的 `userdev`，改用 ForgeGradle 2.3.10 + `stable_39`；最新构建分别为 14.21.1.2443 / 14.22.1.2485（早期 14.21.0.2322 在 `deobfMcMCP` 报 `AdvancementCommand$Mode` 重复类）。1.12 的 `IItemHandler` 还没有 `isItemValid(slot, stack)`，删除两处 `@Override`，邻居预检降级为 `target.getSlots() > 0`；`GameRegistry.registerTileEntity` 只接受字符串注册名。
- 构建经验：多个 Gradle 8 守护进程（每个 `-Xmx3G`）累积会耗尽宿主机内存；本轮后半段改为单进程构建，并在每轮结束后停止守护进程。后续批量构建沿用此方式。
- 风险：15 支均未进游戏验证；NeoForge 1.20.3 / 1.20.5 只有 beta 加载器；1.12 / 1.12.1 的 Thaumcraft 编译依赖仍是 1.12.2 的 jar（运行时按 `ThaumcraftIntegration.isActive()` 门控）；Fabric 1.20.3 / 1.20.5 / 1.21.2 / 1.21.3 的 `pack.mcmeta` 沿用相邻模板的格式号，模组资源包不按该值过滤。

### 13.27 第六阶段：8.3 第二批 1.17.1–1.19.3（2026-11-14）

计划 12 支（1.17.1 / 1.18 / 1.18.1 / 1.19 / 1.19.1 / 1.19.3 × Forge / Fabric），实际 11 支构建通过。**Forge 1.17.1 暂缓**：1.17 是 `fmllegacy` 过渡代，`RegistryObject` / `DeferredRegister` / `NetworkRegistry` / `NetworkEvent` / `IContainerFactory` 都在旧包，`BlockEntity` 仍用 `save(CompoundTag)` 且 `ClientboundBlockEntityDataPacket` 没有 `create`，与 1.18.2 不是近亲拷贝；工程目录已按 37.1.1 建好，留给 legacy 批。Fabric 1.17.1 已通过。11 支均只构建，未部署、未进游戏冒烟。

| 分支 | 加载器 / API | 构建工具链 | SHA256 |
|---|---|---|---|
| Fabric 1.17.1 | Fabric API `0.46.1+1.17` | Loom 1.10.5 / Java 17→16 | `6427F6F6999AC4E926858B43D5D533BEAEB30BC5D775BAA33948561BB6FDB2DC` |
| Fabric 1.18 | Fabric API `0.46.6+1.18` | Loom 1.10.5 / Java 17 | `271B94D06F099B0A42134FB7779592DEF428C64E993F68CE6D91227CE880304B` |
| Fabric 1.18.1 | Fabric API `0.46.6+1.18` | Loom 1.10.5 / Java 17 | `860A74F379B7C688492A02370F3FB5CF1688B10AD3B5C9DDD4C342A745436834` |
| Fabric 1.19 | Fabric API `0.58.0+1.19` | Loom 1.10.5 / Java 17 | `C5AD495499D0A95B2B36935952F88BD7E3438E89549533277222C05714E210CA` |
| Fabric 1.19.1 | Fabric API `0.58.5+1.19.1` | Loom 1.10.5 / Java 17 | `DA48B0F1F8F12401B660B36E286CE077E86AD7CAEBA88938BC16CA586F880D96` |
| Fabric 1.19.3 | Fabric API `0.76.1+1.19.3` | Loom 1.10.5 / Java 17 | `5782058CEE02E1016B4A834431176D3382EB8B8FAD8A411410504AD0CE000ECD` |
| Forge 1.18 | Forge `38.0.17` | MDG legacyforge 2.0.148 / Java 17 | `ED00F0E453C4D6E210D174835F5F1057876C9F43C029747FE0F0E08CCEE24DA7` |
| Forge 1.18.1 | Forge `39.1.2` | MDG legacyforge 2.0.148 / Java 17 | `D6A87BB29F5C68ABEAAC4650F65D6F8910497670BECCA2D3C057FB2C3403F72A` |
| Forge 1.19 | Forge `41.1.0` | MDG legacyforge 2.0.148 / Java 17 | `76E40AE45098B7591E0BE7364B2D3A2775FC987F496E4839607FE73380F90AA6` |
| Forge 1.19.1 | Forge `42.0.9` | MDG legacyforge 2.0.148 / Java 17 | `6AC20E70A2AAE26CB96B3DC201C85C152FEAB1D3C84E802E8E31C46A1DAD75C2` |
| Forge 1.19.3 | Forge `44.1.23` | MDG legacyforge 2.0.148 / Java 17 | `CF44069429F4B6217B7C513B268644878D5ADE3841752FC15235C38821511C96` |

- Fabric 1.18 / 1.18.1（API 0.46.6）：这一代没有公开的 `ExtendedScreenHandlerType`，菜单注册改用 `ScreenHandlerRegistry.registerExtended`；`MenuScreens.register` 仍是 private，客户端改用 Fabric 的 `ScreenRegistry.register`；`FluidVariantAttributes.getName` 改用 `FluidVariantRendering.getName`。
- Fabric 1.19（API 0.58.0）：`GuiComponent.enableScissor` 尚未出现；在屏幕内补了窗口坐标换算的 `enableScissor` 助手，关闭仍走 `RenderSystem.disableScissor`。
- Fabric 1.19.3（API 0.76.1）：`EditBox.setFocused` 仍是 protected，统一改 `setFocus`；`CreativeModeTab.displayItems` 是 3 参数（features, output, hasPermissions）；`GuiComponent.blit` 没有带 tint 的 sprite 重载，流体槽改回 `POSITION_TEX_COLOR` 四边形。
- Fabric 1.17.1（API 0.46.1）：沿用上述屏幕/菜单降级；此外 1.17 还没有 `Player.getLevel()`（改用 public 字段 `player.level`）、`BlockEntity.saveAdditional`（改用 `save(CompoundTag)` 并返回 tag）、`ClientboundBlockEntityDataPacket.create`（改用 `(pos, 1, getUpdateTag())` 构造器）；编译目标为 Java 16。
- Forge 1.18 / 1.18.1：直接复用 1.18.2 源码，只改 MC/Forge/loader 版本；为保证 1.18/1.18.1 的映射一致，去掉了模板里的 Parchment 块（官方 Mojang 映射即可编译）。
- Forge 1.19：1.19 没有 `ForgeCapabilities`，改用 `CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY` / `CapabilityItemHandler.ITEM_HANDLER_CAPABILITY`；物品实体内部的同名类 `CapabilityItemHandler` 改名为 `CapabilityViewItemHandler` 避免遮蔽；`ResourceLocation.fromNamespaceAndPath` 改构造器；`GuiComponent.enableScissor` 未出现，补窗口坐标助手。
- Forge 1.19.1：`ForgeCapabilities` / `fromNamespaceAndPath` 仍不存在，其余同 1.19；`GuiComponent.enableScissor` 在 1.19.1 已可用，保留原调用。
- Forge 1.19.3：`setFocused` → `setFocus`；创造标签 `displayItems` 3 参数；`GuiComponent.blit` 无 tint sprite 重载，流体槽改四边形（1.19.3 的 `Matrix4f` 已迁到 `org.joml`）；`FMLJavaModLoadingContext` 没有三参数 `registerConfig`，改用 `ModLoadingContext.get().registerConfig(..., "infwhat.toml")` 保住配置文件名；`fromNamespaceAndPath` 改构造器。
- 构建经验：本批全部 `--no-daemon` 单进程构建，未再出现守护进程堆积；构建后检查并清理残留 Java 进程。
- 风险：11 支均未进游戏验证；Fabric 1.17.1 / 1.18.x 使用较老的 Fabric API 线（0.46.x），菜单/流体名走的是当时的兼容入口；Forge 1.18–1.19.3 去掉了 Parchment（只影响参数名/Javadoc，不影响产物）；Forge 1.17.1 工程已存在但未构建，不能计入支持列表。

### 13.28 第六阶段：Forge 1.20 与 1.20.2+ 评估（2026-11-14）

**Forge 1.20**：从 1.20.1 模板复制，改用 Forge `46.0.14`、loader `[46,)`、MC 范围 `[1.20,1.20.1)`；仍是 MDG legacyforge 2.0.148 / Java 17。构建通过，产物 `infinity_what-1.20-forge-2.2.0dev.jar`，SHA256 `3920845D852A2ED68F1EBF83270E5632623B579DBCF8E90F482B2B913E77331C`。与 1.20.1 的两处差异：Forge 46 没有 `ResourceLocation.fromNamespaceAndPath`（改构造器）；`FMLJavaModLoadingContext` 没有三参数 `registerConfig`（改 `ModLoadingContext.get().registerConfig(..., "infwhat.toml")`）。

**Forge 1.20.2 / 1.20.4 / 1.20.6：暂缓**，原因有两条：

1. MDG legacyforge 无法解析 Forge 1.20.2+：`createMinecraftArtifacts` 报 `Unknown result: intermediaryToNamedMapping`，说明该插件只覆盖到 1.20.1。
2. 改用官方 ForgeGradle 6（Gradle 8.1.1 + JDK 17）后构建系统可用，但 1.20.1 源码在 1.20.2 上出现 121 个 API 错误，涉及 `@Mod` 构造、`RegisterMenuScreensEvent`、网络 `SimpleChannel` 移除/迁移、`DeferredRegister`、DataGen、创造标签等，不属于近亲拷贝。1.20.6 还叠加 1.20.5 的 DataComponents 迁移，工作量与 1.20.5 NeoForge 分支相当。

`core/Forge Ver\1.20.2` 目录已保留为 FG6 骨架（`net.minecraftforge.gradle [6.0.16,6.2)`、Gradle 8.1.1、JDK 17、Forge 48.1.0），后续做“现代 Forge”批时从它继续；1.20.4 / 1.20.6 再按 49.x / 50.x 建分支。该目录当前未通过编译，不能计入支持列表。

**2026-11-14 更新：Forge 1.20.2 / 1.20.4 / 1.20.6 按用户要求暂时放弃**，不再作为近期批次目标；1.20.2 骨架目录保留，后续需要时再续。

### 13.29 第六阶段：Fabric 1.16.5（2026-11-14）

第四批 1 支：`core/Fabric Ver\1.16.5` 从 Fabric 1.17.1 分支复制后降级，构建通过，仅构建、未部署、未进游戏冒烟。

| 分支 | 加载器 / API | 构建工具链 | SHA256 |
|---|---|---|---|
| Fabric 1.16.5 | Fabric API `0.42.0+1.16` | Loom 1.10.5 / Java 17→8 | `1CA7A39EB69C22B79AAF1F283FF340FA069B866E585C6253C82EA5E6839189E0` |

- 映射：继续使用 `loom.officialMojangMappings()`。1.16.5 官方映射与 1.17.1 相近（`PoseStack`、`GuiComponent`、`EditBox`、`AbstractContainerMenu`、`Component` 同名），但仍有下列差异。
- 方块实体：1.16.5 的 `BlockEntity` 只有 `(BlockEntityType<?>)` 构造器，没有 `(pos, state)`；`EntityBlock.newBlockEntity(BlockGetter)` 返回无坐标实体，`Level.setBlockEntity` 再调用 `setLevelAndPosition`。没有 `EntityBlock.getTicker` / `BlockEntityTicker`，改为实现 `TickableBlockEntity.tick()`；持久化改为 `load(BlockState, CompoundTag)`。
- 流体模型：1.16.5 原版没有 `FluidStack`，Fabric API 0.42 也没有 transfer API（`FluidStorage` / `ItemStorage` / `FluidVariant` / `ContainerItemContext` 均不存在）。水箱改为内部保存 `Fluid` + `long mB`；移除方块实体上的存储注册。流体主动输出降级为 no-op（没有通用接收方），GUI 内的速率/面/红石/批量配置保留；加注/排空只支持原版水桶、岩浆桶（手动交互，不依赖容器物品 API）。物品主动输出改为把物品插入相邻实现 `Container` 的方块（箱子、漏斗、熔炉及多数模组容器），不支持管道抽取。
- GUI：`RenderSystem` 在 1.16.5 没有 `setShaderTexture` / `setShader` / `setShaderColor`，改为 `RenderSystem.color4f(...)` + `minecraft.getTextureManager().bind(...)`；流体染色四边形改用 `buffer.begin(7, DefaultVertexFormat.POSITION_TEX_COLOR)` 和 `getBlitOffset()`。`AbstractContainerScreen` 没有 `playerInventoryTitle`，改用 `this.inventory.getDisplayName()`。流体贴图仍走 Fabric `FluidRenderHandlerRegistry`（1.16.5 的第一个参数是 `BlockAndTintGetter`）。
- Java 8 目标：编译 `options.release = 8`，移除 1.17.1 源码中的 record、`instanceof` 模式匹配、switch 表达式、文本块、`List.of` / `List.copyOf` / `Files.writeString`；日志从 slf4j 改为 Minecraft 自带的 log4j2（1.16.5 的 Fabric 没有 slf4j）。
- 其他 API：`Tag.TAG_*` 常量在 1.16.5 官方映射中不存在，`contains(key, type)` 改为 `contains(key)`；`Block.UPDATE_CLIENTS` 不存在，`sendBlockUpdated` 改用常量 3；`Player.getInventory()` 不存在，改用 public 字段 `player.inventory`；`ItemStack.isSameItemSameTags` 改为 `ItemStack.isSame`；`ItemStack.is(Item)` 改为 `getItem() ==`。
- 资源：数据包改成 1.16.5 格式（进度 `items` → `item`、战利品去掉 `bonus_rolls` / `random_sequence`、配方去掉 `category`），取自 Forge 1.16.5 的 DataGen 产物；`pack.mcmeta` 为 `pack_format 6`；`fabric.mod.json` 要求 MC `>=1.16.5 <1.17`、Java `>=8`、loader `>=0.11.0`。
- 风险：未进游戏验证；该分支没有管道/AE2 级别的流体互操作，流体机器只能靠桶；物品机器只能主动推入原版 `Container`，管道无法抽取；桶仅识别水/岩浆（不支持模组流体容器）；GUI 的 1.16.5 渲染路径（手动绑纹理 + 顶点四边形）需要实机确认颜色与裁剪。

### 13.30 第六阶段：Forge 1.17.1（2026-11-14）

第五批 1 支：`core/Forge Ver\1.17.1` 按 `fmllegacy` 过渡代迁移后构建通过，仅构建、未部署、未进游戏冒烟。

| 分支 | 加载器 / API | 构建工具链 | SHA256 |
|---|---|---|---|
| Forge 1.17.1 | Forge `37.1.1` | MDG legacyforge 2.0.148 / Java 17→16 | `82D0F8454811A8168AC18B7CCE9CEF23259415DC0BAE4BF3A97B6C9E7B701BE1` |

- 注册表：`DeferredRegister` 仍在 `net.minecraftforge.registries`，但 `RegistryObject` 移到 `net.minecraftforge.fmllegacy.RegistryObject`；`ModBlocks` / `ModItems` / `ModBlockEntities` / `ModMenuTypes` / `ModBlockLootProvider` 同步改导入。
- 网络：`NetworkRegistry` / `NetworkEvent` / `PacketDistributor` / `simple.SimpleChannel` 全部在 `net.minecraftforge.fmllegacy.network`；`SimpleChannel.registerMessage` 的处理器仍是 `BiConsumer<MSG, Supplier<Context>>`，现有 `handle` 方法签名无需改。消息发送回执仍走 `PacketDistributor.PLAYER`。
- 菜单：没有 `IForgeMenuType`，改用 `net.minecraftforge.common.extensions.IForgeContainerType.create(...)`；1.17.1 的 `MenuType` 已实现 `IForgeContainerType`，三参数 `create(id, inventory, buffer)` 会分派到 `IContainerFactory`。
- 方块实体：1.17.1 没有 `BlockEntity.saveAdditional`，改为 `public CompoundTag save(CompoundTag)` 并返回 tag；`getUpdatePacket()` 返回 `ClientboundBlockEntityDataPacket`，用 `new ClientboundBlockEntityDataPacket(pos, 1, getUpdateTag())` 构造（没有 `create(this)`）。
- 玩家/菜单：1.17.1 没有 `Player.getLevel()`，两个菜单改用 public 字段 `player.level`。
- 方块 GUI：`NetworkHooks` 在 `net.minecraftforge.fmllegacy.network`，方法仍是 `openGui(ServerPlayer, MenuProvider, BlockPos)`。
- 资源：`pack.mcmeta` 改为 `pack_format 7`；数据文件沿用 1.18.2 DataGen 产物，其中 `bonus_rolls` / `random_sequence` / `category` / `sends_telemetry_event` 是 1.17.1 不认识的键，1.17.1 的解析器会忽略，不影响加载；后续可用 `runData` 重新生成纯 1.17.1 版本。
- 风险：未进游戏验证；1.17.1 是 Forge 的过渡代，`fmllegacy` 包名只存在于这一代；数据文件未按 1.17.1 重新 DataGen；网络协议号仍为 `5`，与其它分支各自独立。

### 13.31 第六阶段：Forge 1.15.2（2026-11-14）

第六批 1 支：`core/Forge Ver\1.15.2` 新建 ForgeGradle 3 工程并从 Forge 1.16.5 源码回移，构建通过，仅构建、未部署、未进游戏冒烟。

| 分支 | 加载器 / API | 构建工具链 | SHA256 |
|---|---|---|---|
| Forge 1.15.2 | Forge `31.2.62` | ForgeGradle `3.+` / Gradle 5.6.4 / JDK 8 | `F979C893BD44C29B226650AA6F2BB97B704BC9AAB55D97EBA26FD90A8748FEC7` |

- 构建系统：ForgeGradle 3 + Gradle 5.6.4，必须用 JDK 8 运行；映射为 `official` 1.15.2，产物 `options.release`/`sourceCompatibility` 均为 Java 8。
- 方块 API：1.15.2 没有 `AbstractBlock`，属性类为 `Block.Properties`；没有 `requiresCorrectToolForDrops` 与 `isRedstoneConductor` 属性，前者去掉，后者在 `InfItemGeneratorBlock` 内重写 `isRedstoneConductor(BlockState, IBlockReader, BlockPos)` 返回 false；工具需求用 Forge 的 `harvestTool(ToolType.PICKAXE)` + `harvestLevel(0)`。
- 交互：`ActionResultType.sidedSuccess` 不存在，改为 `world.isClientSide ? SUCCESS : CONSUME`；方块掉落钩子用 `playerDestroy(World, PlayerEntity, BlockPos, BlockState, TileEntity, ItemStack)`（1.16.5 的 `playerWillDestroy` 在 1.15.2 不存在）。
- 方块实体：`TileEntity.load(CompoundNBT)` 只有一个参数，`handleUpdateTag(CompoundNBT)`、`onDataPacket` 直接读 `packet.getTag()`；`SUpdateTileEntityPacket` / `ITickableTileEntity` / capability 写法与 1.16.5 相同。
- GUI：1.15.2 的 `ContainerScreen` 渲染方法全部不带 `MatrixStack`（`renderBg(float,int,int)`、`renderLabels(int,int)`、`render(int,int,float)`）；`Screen.addWidget` 不存在，改用 `children.add(...)`；`AbstractGui.drawString/drawCenteredString` 是实例方法且只接受 `String`，统一传 `ITextComponent.getString()`；`FontRenderer.plainSubstrByWidth` 改名 `substrByWidth`；`TextFieldWidget` 最后一个构造参数是 `String`；没有 `titleLabelX/Y`、`inventoryLabelX/Y` 字段，标签坐标直接写字面量；`RenderSystem.enableScissor` 不存在，改用 `GL11.glEnable(GL_SCISSOR_TEST)` + `GL11.glScissor(...)`；流体染色四边形改用不带 `Matrix4f` 的 `buffer.vertex(...).uv(...).color(...)`。
- 其它 API：`IFormattableTextComponent` 不存在，统一为 `ITextComponent`；`FMLCommonSetupEvent` / `FMLClientSetupEvent` 没有 `enqueueWork`，改为事件内直接执行；`ItemGroup` / `ContainerType` / `RegistryObject` 的包与 1.16.5 相同（1.16.5 官方映射本身已使用这些名字）。
- 资源：`pack.mcmeta` 为 `pack_format 5`；资源与数据沿用 1.16.5 DataGen 产物（1.15.2 的进度、战利品、配方格式与 1.16.5 一致：`item` 字段、无 `bonus_rolls` / `category`）；本分支没有移植 `datagen` 包，后续数据变更需手写 JSON。
- 风险：未进游戏验证；1.15.2 的 GUI 代码是机械降级，文字/裁剪/流体染色需实机确认；`ItemGroup` 通过构造器注册到 `TABS`；Forge 31.2.62 是 1.15.2 后期版本；无 DataGen。

### 13.32 第六阶段：Forge 1.14.4（2026-11-14）

第七批 1 支：`core/Forge Ver\1.14.4` 从 1.15.2 分支回移，构建通过，仅构建、未部署、未进游戏冒烟。

| 分支 | 加载器 / API | 构建工具链 | SHA256 |
|---|---|---|---|
| Forge 1.14.4 | Forge `28.2.30` | ForgeGradle `3.+` / Gradle 5.6.4 / JDK 8 | `FA875B45C6BA3A4DEE16BA7E9EA72E905E0CFE59A2A6A4BE869552BE78A1D165` |

- 注册：1.14.4 没有 `DeferredRegister.create(...)` 静态工厂，改为 `new DeferredRegister<>(ForgeRegistries.X, modid)`；方块实体注册表字段仍是 `TILE_ENTITIES`。
- 方块交互：`Block.use(...)` 在 1.14.4 返回 **boolean**（不是 `ActionResultType`），两个方块改为成功返回 true、配置复制器返回 false；`ActionResultType` 只有 `SUCCESS` / `PASS` / `FAIL`，没有 `CONSUME`，复制器的 `CONSUME` 统一映射为 `SUCCESS`。
- 物品：`ActionResult` 没有 `pass/success/consume` 静态助手，改为 `new ActionResult<>(ActionResultType.X, card)`；`PlayerEntity.isShiftKeyDown()` 改为 `isSneaking()`。
- 客户端：`com.mojang.blaze3d.systems.RenderSystem` 不存在，改用 `GlStateManager.color4f`；`Minecraft.getWindow()` 不存在，改用 public 字段 `window`；`Minecraft.getTextureAtlas()` 无参并返回 `AtlasTexture`，用 `getSprite(...)` 取流体贴图；`FluidAttributes.getStillTexture()/getColor()` 无参；`AbstractGui.getBlitOffset()` 不存在，改用 protected 字段 `blitOffset`。
- 网络：`DistExecutor.unsafeRunWhenOn` 不存在，改为 `DistExecutor.runWhenOn`。
- 其余 `TileEntity.load/save`、`ITickableTileEntity`、`SUpdateTileEntityPacket`、`NetworkHooks.openGui`、`IForgeContainerType`、`TileEntityType.Builder.of` 与 1.15.2 一致。
- 资源：`pack_format 4`；数据沿用 1.16.5 DataGen 产物；无 DataGen。
- 风险：未进游戏验证；1.14.4 的方块交互 boolean 语义、复制器右键与 GUI 关闭逻辑、GUI 降级渲染需要实机确认；无 DataGen。

### 13.33 第六阶段：Forge 1.13.2 评估（2026-11-14）

接下来原计划 Forge 1.13.2。工具链已跑通（ForgeGradle `3.+` / Gradle 5.6.4 / JDK 8、Forge `25.0.223`、MCP snapshot `20180910-1.13`），但源码不是“改几个名字”能过的近亲：

- 1.13.2 仍使用 pre-1.14 MCP 名称：`IBlockState`（不是 `BlockState`）、`EntityPlayer` / `InventoryPlayer`、`NBTTagCompound`（不是 `CompoundNBT`）、`EnumFacing`（不是 `Direction`）、`TextComponentTranslation`（不是 `TranslationTextComponent`）、`GuiContainer` 的 `drawGuiContainerBackgroundLayer` / `drawGuiContainerForegroundLayer` / `drawScreen`（不是 `renderBg` / `renderLabels` / `render`）。
- 没有 `DeferredRegister`，方块/物品/方块实体/容器必须在 `RegistryEvent.Register<T>` 中注册并手动 `setRegistryName`；方块实体走 `ITileEntityProvider` 的旧钩子。
- `Item.Properties` 使用 `group(...)` / `maxStackSize(...)`，不是 1.14 的 `tab(...)` / `stacksTo(...)`；NBT 常量与网络包名也是 pre-1.14 一代。
- 因此 1.13.2 需要按 legacy 代际整体重写，不能复用 1.14.4 的源码直接编译；`core/Forge Ver\1.13.2` 已保留为工具链骨架，当前**未通过编译，不计入支持列表**。
- 结论：剩余目标（1.13.2、1.9–1.11.2、Fabric 1.14.4/1.15.2）都属于 legacy 重写，不能再按“近亲批量移植”处理；需要按代际单独建脚手架、单独验收。

### 13.34 第六阶段：Fabric 1.15.2（2026-11-14）

第八批 1 支：`core/Fabric Ver\1.15.2` 从 Fabric 1.16.5 降级移植，构建通过，仅构建、未部署、未进游戏冒烟。

| 分支 | 加载器 / API | 构建工具链 | SHA256 |
|---|---|---|---|
| Fabric 1.15.2 | Fabric API `0.28.5+1.15` | Loom 1.10.5 / Java 17→8 | `0134C991F68AE520D0BE5AC2FEE1231014802BCB5B0A73F1F6721568AC00C68A` |

- 菜单/容器：Fabric API 0.28.5 还没有 `screenhandler.v1`，改用旧的 `fabric-containers-v0`：服务端 `ContainerProviderRegistry.registerFactory(id, (syncId, id, player, buf) -> menu)`，客户端 `ScreenProviderRegistry.registerFactory(id, menu -> screen)`，方块通过 `ContainerProviderRegistry.openContainer(id, player, buf -> buf.writeBlockPos(pos))` 打开 GUI；`AbstractContainerMenu` 的 `MenuType` 参数传 `null`（旧 API 约定），不再注册 `MenuType`。
- 方块实体：`BlockEntity.load(CompoundTag)` 只有一个参数；移除 `ExtendedScreenHandlerFactory` / `createMenu` / `writeScreenOpeningData`。
- 方块：1.15.2 的 `Block.Properties` 没有 `requiresCorrectToolForDrops` 与 `isRedstoneConductor` 属性，`sound()` 是 protected；去掉这三项，物品机器的 `isRedstoneConductor` 改为在方块类内重写返回 false，声音退回默认。
- GUI：1.15.2 的 `AbstractContainerScreen` 渲染方法不带 `PoseStack`（`renderBg(float,int,int)` / `renderLabels(int,int)` / `render(int,int,float)`），`GuiComponent.blit/fill` 不接受 `PoseStack`，`Font.draw` 只接受 `String`，`EditBox` 标题参数是 `String`，`Screen.addWidget` 不存在（改 `children.add`），`RenderSystem.enableScissor` 不存在（改 `GL11` scissor）；`titleLabelX/Y`、`inventoryLabelX/Y` 字段不存在，标签坐标改为字面量；`plainSubstrByWidth` 改名 `substrByWidth`。
- 交互：`InteractionResult.sidedSuccess` 不存在，改为 `level.isClientSide ? SUCCESS : CONSUME`。
- 其余沿用 1.16.5 Fabric 的降级：无 transfer API，流体靠原版水/岩浆桶，物品主动输出到相邻 `Container`，不支持管道抽取；保留完整速率/面/红石/批量页面。
- 资源：`pack.mcmeta` 为 `pack_format 5`，数据沿用 1.16.5 产物（1.15.2 格式兼容）。
- 风险：未进游戏验证；旧 `fabric-containers-v0` 的 GUI 打开/关闭、`null` MenuType、GUI 降级渲染需实机确认；1.15.2 方块没有金属音效；无 transfer API。

### 13.35 第六阶段：Fabric 1.14.4（2026-11-14）

第九批 1 支：`core/Fabric Ver\1.14.4` 从 Fabric 1.15.2 回移，构建通过，仅构建、未部署、未进游戏冒烟。

| 分支 | 加载器 / API | 构建工具链 | SHA256 |
|---|---|---|---|
| Fabric 1.14.4 | Fabric API `0.28.5+1.14` | Loom 1.10.5 / Java 17→8 | `5B64B2770C9B1296AEBF5B160CB847F8858461125403001FC7768401AEE769A5` |

- 容器：继续使用旧 `fabric-containers-v0`（`ContainerProviderRegistry` / `ScreenProviderRegistry`），菜单 `MenuType` 传 `null`。
- GUI：1.14.4 也没有 `RenderSystem`，改用 `GlStateManager.color4f`；没有 `AtlasTexture`，改用 `TextureAtlas.LOCATION_BLOCKS`；`TextureAtlasSprite` 没有 `atlas()`；`getBlitOffset()` 不存在，改用 `blitOffset` 字段；`Minecraft.getWindow()` 不存在，改用 public 字段 `window`。
- 交互：`Block.use(...)` 返回 **boolean**；`InteractionResult` 只有 `SUCCESS` / `PASS` / `FAIL`，复制器的 `CONSUME` 映射为 `SUCCESS`，`InteractionResultHolder.pass/success/consume` 改为构造器；`Player.isShiftKeyDown()` 改为 `isSneaking()`。
- 其余沿用 1.15.2 Fabric 的降级：无 transfer API，流体靠水/岩浆桶，物品进相邻原版 `Container`；方块实体仍是 `BlockEntity` / `CompoundTag`，`load(CompoundTag)` 单参数。
- 资源：`pack_format 4`；数据沿用 1.16.5 产物。
- 风险：未进游戏验证；1.14.4 的 boolean 方块交互、旧容器 API、GUI 降级渲染需要实机确认；无 transfer API；无 DataGen。

### 13.36 第六阶段：Forge 1.13.2 重写完成（2026-11-14）

第十批 1 支：`core/Forge Ver\1.13.2` 从 1.14.4 源码按 pre-1.14 API 整体重写（不是逐错修补），构建通过，仅构建、未部署、未进游戏冒烟。

| 分支 | 加载器 / API | 构建工具链 | SHA256 |
|---|---|---|---|
| Forge 1.13.2 | Forge `25.0.223` | ForgeGradle `3.+` / Gradle 5.6.4 / JDK 8 | `0B69B30F8407B3C748158262B20D97CB261E0CBC46709F3B750FFC2A6606D06D` |

- 注册：没有 `DeferredRegister`。`ModBlocks` / `ModItems` / `ModBlockEntities` 用 `@Mod.EventBusSubscriber(bus = MOD)` + `RegistryEvent.Register<Block|Item|TileEntityType<?>>`，对象在静态初始化时创建并 `setRegistryName`。已确认 1.13.2 的 `AutomaticEventSubscriber` 存在，且 `FMLModContainer` 把注册事件投递到 mod 事件总线。
- 方块实体：`TileEntityType` 用 `new TileEntityType<>(supplier, null).setRegistryName(...)` 注册；`IBlockReader` 版本 `ITileEntityProvider.createNewTileEntity`；`ITickable.tick()`（不是 `update()`）；`TileEntity.readFromNBT/writeToNBT`、`markDirty`、`SPacketUpdateTileEntity`。已确认 `IRegistry.field_212626_o` 是 `GameData.getWrapper(TileEntityType.class)` 的 Forge 包装，所以 Forge 注册表里的类型可被 `TileEntity.create` 按存档 id 解析。
- 能力：1.13.2 已经是 `LazyOptional` 版 `getCapability`；流体仍用旧 `IFluidHandler`（`getTankProperties()` / `fill(stack, boolean)` / `drain(...)`，空栈为 `null`），用 `FluidTankProperties` 暴露 tank；物品用 `CapabilityItemHandler` / `IItemHandler` / `ItemStackHandler`。
- 流体标识：1.13.2 没有 `ForgeRegistries.FLUIDS`，`FluidRegistry` 也没有查询方法；配置过滤与 GUI 显示改用 `Fluid#getName()`，并在 `InfinityWhatConfig.isFluidAllowedName` 中把 `water` 与 `minecraft:water` 归一化。
- 菜单/GUI：没有 `ContainerType` / `ScreenManager`。方块实体实现 `IInteractionObject`（`getGuiID` / `createContainer`），服务端 `NetworkHooks.openGui(EntityPlayerMP, IInteractionObject, BlockPos)`；客户端通过 `ExtensionPoint.GUIFACTORY` 注册工厂，从 `OpenContainer` 的附加数据读回 BlockPos、取客户端方块实体并构造 `GuiContainer`。已确认 `GuiContainer.initGui()` 会把客户端容器赋给 `player.openContainer`，随后 FML 的 OpenContainer 处理器再写入服务端分配的 `windowId`。
- 容器：`Container` 在 `net.minecraft.inventory`；`windowId`、`slotClick`、`transferStackInSlot`、`enchantItem`、`canInteractWith`；`Slot.isItemValid/canTakeStack/isEnabled`；光标物品用 `InventoryPlayer.getItemStack/setItemStack`，`SPacketSetSlot(-1,-1,...)` 同步。
- 客户端 GUI：`GuiContainer` 的 `drawGuiContainerBackgroundLayer` / `drawGuiContainerForegroundLayer`；`GuiTextField`（`setText/getText`、`setFocused`、`drawTextField`、`setEnableBackgroundDrawing`）；`Gui.drawRect` / `drawModalRectWithCustomSizedTexture`；`GlStateManager` 在 `net.minecraft.client.renderer`；`TextureMap.getSprite` + `LOCATION_BLOCKS_TEXTURE`；`TextureAtlasSprite.getMinU/MaxU/MinV/MaxV`；`Tessellator.getBuffer()` + `POSITION_TEX_COLOR`；`SimpleSound.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F)`（`SoundEvents` 在 `net.minecraft.init`）。
- 物品/方块钩子：`Block.onBlockActivated` 返回 boolean；`Block.harvestBlock(...)` 接收方块实体（对应 1.14 的 `playerDestroy`），物品机器在破坏时掉出模板物品；`Block.onBlockActivated` 与 `neighborChanged` 均为旧签名；`getHarvestTool` 返回 `ToolType.PICKAXE`；物品机器重写 `isNormalCube` 代替 1.14 的 `isRedstoneConductor`。
- 复制器：`Item.onItemUse(ItemUseContext) -> EnumActionResult`；`onItemRightClick(World, EntityPlayer, EnumHand)`；`Player.rayTrace(5.0, 0, RayTraceFluidMode.NEVER)`；NBT 用 `NBTTagCompound` 的 `setInteger/getInteger/setBoolean/getBoolean/setLong/getLong/hasKey/getCompoundTag/removeTag`；文本样式用 `applyTextStyle`。
- 配置/网络：`ForgeConfigSpec` 与 `ModLoadingContext.registerConfig(COMMON, spec, "infwhat.toml")` 在 1.13.2 已存在；`SimpleChannel` 协议不变，服务端校验 `openContainer.windowId` 与 `canInteractWith`，客户端回执经 `DistExecutor.runWhenOn` 路由。
- 资源：`pack_format 4`；沿用 1.14.4 的 blockstate/model/recipe/loot_table/advancement 数据，1.13.2 格式兼容。
- 风险：未进游戏验证；GUI 工厂/窗口 id、旧 `IFluidHandler` 的管道互操作、`harvestBlock` 掉落、`isNormalCube` 红石行为、GUI 降级渲染需要实机确认；1.13.2 流体名无命名空间，过滤器已做兼容；无 DataGen。

### 13.37 第六阶段：Forge 1.9 / 1.10.2 / 1.11.2（2026-11-14）

第十一批 3 支：以已完成的 1.8.9 legacy 实现为基线，按各自 MCP/Forge API 逐代移植，三支均构建通过，仅构建、未进游戏冒烟。

| 分支 | Forge | MCP | 构建工具链 | SHA256 |
|---|---|---|---|---|
| Forge 1.9 | `1.9-12.16.1.1887` | `stable_24` | ForgeGradle 2.1.2 / Gradle 4.10.2 / JDK 8 | `1F4255D60DE0426FB1874229CCBB0705674118801BCCC89F9B3F7FEF61A4D4BA` |
| Forge 1.10.2 | `1.10.2-12.18.3.2511` | `stable_29` | ForgeGradle 2.2.2 / Gradle 4.10.2 / JDK 8 | `93CBD64BD8A9EC312ADA770554E1D5530378A86E0E055295AC1ABCDC3D11BCD4` |
| Forge 1.11.2 | `1.11.2-13.20.1.2386` | `stable_32` | ForgeGradle 2.2.2 / Gradle 4.10.2 / JDK 8 | `4B2D65046F9AB2332BDAFD00EB98104564DDC9A079CE2EB911A2BB04246A2691` |

- 工具链：1.9 必须用 ForgeGradle 2.1.2（2.2.2 的 MIN 是 1.9.4）；1.10.2 / 1.11.2 用 2.2.2（2.3.4 的 MIN 是 1.12）。MCP 索引复用 `gradle/mcp-versions.json` 的本地缓存。
- 1.9 差异：`worldObj`；`BlockPos` 在 `net.minecraft.util.math`；`getDescriptionPacket()` 返回 `Packet`；`ItemStack.stackSize`（无 `EMPTY`）；物品/方块交互带 `ItemStack` 参数；`ITickable.update()`；旧方向式 `IFluidHandler`（`fill(EnumFacing, FluidStack, boolean)` / `getTankInfo`）；`GameRegistry.registerBlock(block, ItemBlock.class, name)`；`CreativeTabs.getTabIconItem()` 返回 `Item`；GUI 用 `thePlayer/theWorld/fontRendererObj`、`xPosition/yPosition`、`addChatComponentMessage`。
- 1.10 差异：`world` / `player`；`Slot.xPos/yPos`；`getUpdatePacket()` 返回 `SPacketUpdateTileEntity`，且 `writeToNBT` 返回 `NBTTagCompound`；`neighborChanged(IBlockState, World, BlockPos, Block)` 为 4 参数；`sendStatusMessage(ITextComponent)` 单参数；其余同 1.9。
- 1.11 差异：`GameRegistry.register` + 手动 `ItemBlock`（不再有 `registerBlock/registerItem`）；`CreativeTabs.getTabIconItem()` 返回 `ItemStack`；`ItemStack.EMPTY/getCount/setCount/grow/shrink`；`IItemHandler.getSlotLimit`；流体改为 `net.minecraftforge.fluids.capability.IFluidHandler`（`getTankProperties/fill(stack,boolean)/drain`）并通过 `CapabilityFluidHandler` 暴露；`Block.onBlockActivated` 与 `Item.onItemUse/onItemRightClick` 不再接收 `ItemStack`；`neighborChanged` 为 5 参数；`fontRenderer`；`sendStatusMessage(ITextComponent, boolean)`；空 `ItemStack` 返回 `EMPTY`。
- 资源：1.9/1.10 `pack_format 2`、1.11.2 `pack_format 3`；blockstate 改为 `""` 变体并引用 `infwhat:block/...`；方块语言键改为 `tile.infwhat...`；复制器模型父级改为 `item/generated`；纹理仍使用 `textures/blocks` / `textures/items`。
- 风险：未进游戏验证；1.9/1.10 的旧注册与方向式流体、1.11 的能力式流体、GUI 旧输入框/聊天 API、模型路径与 `tile.` 本地化键需要实机确认；三支均无 DataGen。

### 13.38 第七阶段：Forge 1.20.2 / 1.20.3 / 1.20.4（2026-11-15）

第十二批 3 支：以 1.20.4 为基线源码，1.20.2 / 1.20.3 共用同一份源码分别出包；三支均构建通过，仅构建、未进游戏冒烟。

| 分支 | Forge | 构建工具链 | SHA256 |
|---|---|---|---|
| Forge 1.20.2 | `48.1.0` | ForgeGradle `6.0.54` / Gradle 8.14.4 / JDK 17 | `8DA648BBD7C2B80077D8319BF4128BF96D44991FD722DD9F6CD98F53D68A4AB8` |
| Forge 1.20.3 | `49.0.2` | ForgeGradle `6.0.54` / Gradle 8.14.4 / JDK 17 | `36F05B1118B4034846A351ECB1B2F5C2EA051D4AE31E693AE201F88B66797D8C` |
| Forge 1.20.4 | `49.2.13` | ForgeGradle `6.0.54` / Gradle 8.14.4 / JDK 17 | `5227AC04C5E12CDFD62EEC4EFFD4246B5E1A175EDCFDC7D8809FF150CF638C40` |

- 版本事实：Forge 官方 promotions 中 1.20.2 = `48.1.0`、1.20.3 = `49.0.2`、1.20.4 = `49.2.13`；Forge 没有 1.20.5 条目，因此 1.20.6 单独成组。
- 映射与资源：`mappings channel: 'official'`；`pack.mcmeta` 的 `pack_format` 分别为 18 / 22 / 22；`mods.toml` 的 `loaderVersion` 与 `minecraft` 依赖范围分别为 `[48,)` + `[1.20.2,1.20.3)`、`[49,)` + `[1.20.3,1.20.4)`、`[49,)` + `[1.20.4,1.20.5)`。
- 1.20.4 已确认 API：`NetworkHooks` 移除，改为 `serverPlayer.openMenu(menuProvider, pos)`（`IForgeServerPlayer`）；`BaseEntityBlock` 新增抽象 `codec()`，用 `simpleCodec(...)` 实现；`Block.playerWillDestroy` 返回 `BlockState`，物品掉落改到 `playerDestroy(...)`；网络改为 `ChannelBuilder.named(...).networkProtocolVersion(5)...simpleChannel()` + `messageBuilder(...).encoder/.decoder/.consumerMainThread/.add()`，上下文为 `net.minecraftforge.event.network.CustomPayloadEvent.Context`（`getSender` / `enqueueWork` / `setPacketHandled`），发包用 `PacketDistributor.SERVER.noArg()` / `PacketDistributor.PLAYER.with(player)`；数据生成用 `RecipeOutput`；屏幕背景为 `renderBackground(GuiGraphics, int, int, float)`。
- 1.20.2 差异：`BaseEntityBlock` 没有 `codec()`，不能写 `simpleCodec`；`ResourceLocation.fromNamespaceAndPath` 不存在，统一用 `new ResourceLocation(ns, path)`；`FMLJavaModLoadingContext.registerConfig(Type, Spec, String)` 不存在，改用 `ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, SPEC, "infwhat.toml")`。
- 1.20.3 差异：`codec()` 已存在（保留）；`ResourceLocation` 与配置注册同 1.20.2。
- 资源：`assets` 30 项、`data` 21 项，与既有分支一致；jar 内已确认包含 `META-INF/mods.toml` 与 `pack.mcmeta`。
- 风险：未进游戏验证；1.20.2/1.20.3 的 codec/配置注册差异仅靠编译验证，实际方块编解码、配置加载、网络握手（协议 5）与 GUI 交互需要实机确认；三支均未部署。

### 13.39 第七阶段：Forge 1.20.6（2026-11-15）

第十三批 1 支：1.20.5+ 组件化改动大，1.20.6 独立源码；构建通过，仅构建、未进游戏冒烟。

| 分支 | Forge | 构建工具链 | SHA256 |
|---|---|---|---|
| Forge 1.20.6 | `50.2.15` | ForgeGradle `6.0.54` / Gradle 8.14.4 / JDK 21 | `DB7CD0B190080185661327D55E7040519EF65AFEB24A934B2A21A26588E3E48C` |

- 工具链：JDK 21、`java_toolchain_version=21`；`pack_format 32`；`loaderVersion="[50,)"`，`minecraft` 依赖 `[1.20.6,1.20.7)`。
- 方块实体：`saveAdditional(CompoundTag, HolderLookup.Provider)`、`loadAdditional(CompoundTag, HolderLookup.Provider)`、`getUpdateTag(HolderLookup.Provider)`；`handleUpdateTag(CompoundTag)` 不再可覆写；`getUpdatePacket()` 返回 `Packet<ClientGamePacketListener>`，用 `ClientboundBlockEntityDataPacket.create(this)`。
- 物品组件化：`ItemStack` 无 `getTag/setTag/getOrCreateTag`；持久化改用 `stack.save(registries)` / `ItemStack.parseOptional(registries, tag)`；自定义数据改用 `DataComponents.CUSTOM_DATA` + `CustomData.update(...)`，读取用 `stack.get(DataComponents.CUSTOM_DATA)`；比较改用 `ItemStack.isSameItemSameComponents`。
- 方块交互：`use(...)` 拆成 `useItemOn(...)` / `useWithoutItem(BlockState, Level, BlockPos, Player, BlockHitResult)`；两个发生器改用 `useWithoutItem` 并以 `player.getMainHandItem()` 判断复制器。
- 提示文本：1.20.6 的 `TooltipContext` 是 `Item` 的嵌套类型，没有 `net.minecraft.world.item.TooltipContext` 顶层类（1.21 才提升为顶层）；`appendHoverText(ItemStack, TooltipContext, List<Component>, TooltipFlag)` 直接继承使用，不能写顶层 import。
- 数据生成：`RecipeProvider(PackOutput, CompletableFuture<HolderLookup.Provider>)`；`LootTableProvider(PackOutput, Set<ResourceKey<LootTable>>, List<SubProviderEntry>, CompletableFuture<HolderLookup.Provider>)`，均传入 `event.getLookupProvider()`。
- 流体：Forge 1.20.6 的 `FluidStack.writeToNBT` / `loadFluidStackFromNBT` 仍存在，罐体存取未改。
- 风险：未进游戏验证；组件化 `CustomData` 的存档/粘贴行为、`useWithoutItem` 与主手判断、菜单容器在 1.20.6 的同步、数据生成 provider 构造签名仅靠编译验证；未部署。


