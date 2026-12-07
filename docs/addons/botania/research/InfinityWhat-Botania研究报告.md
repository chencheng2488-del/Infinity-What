# Infinity What × Botania 研究报告（实现层）

> 日期：2026-11-18
> 状态：源码研究完成，未改动任何 Botania 源码，也未开始附属工程
> 用途：后续开工 `Infinity What:Botania Addition` 时的实现索引、踩坑清单和版本决策依据
> 对应方案：[InfinityWhat-Botania附属方案.md](../design/InfinityWhat-Botania附属方案.md)

---

## 0. 结论先行

### 0.1 版本优先级

| 优先级 | 版本 | 理由 |
|---|---|---|
| 1 | **1.20.1 Forge** | Botania 最新稳定发布线（Maven 有 `1.20.1-456-FORGE`），API 完整，Forge capability 成熟，最适合首发 |
| 2 | **1.21.1 NeoForge** | 只有 `1.21.1-porting` 分支，**Maven 没有发布**，包名/ID/数据格式大量改动；作为第二目标必须先解决依赖来源 |
| 3 | 1.19.2 Forge | 与 1.20.1 结构接近，发布版 `1.19.2-440.2-FORGE`，移植成本中等 |
| 4 | 1.18.2 Forge | 与 1.19/1.20 接近，但接口仍叫 `IManaReceiver`，发布版 `1.18.2-435` |
| 5 | 1.16.5 Forge | **没有 ManaReceiver capability**，Botania 直接 `instanceof` 检查；Java 8、ForgeGradle 3，需单独适配层 |
| 6 | 1.12.2 Forge | `SubTile` 花架构、`recieveMana` 拼写、物品 metadata、无 Maven 发布；维护成本最高，建议最后做 |

### 0.2 关键结论

1. **MVP 功能可以零 mixin 完成**：魔力之井、无线信标/锚点、两条配方、泰拉凝聚板加速器，全部能用 Botania 公开 API 或直接接口实现。
2. **符文祭坛“加速”不是时间条，是魔力条**：祭坛只要魔力满 + 手持森林法杖右键 + 附近有活石就能产出；但每次合成后有 **60 tick 冷却**。只注魔 = 去掉魔力等待，吞吐上限仍是 20 符文/分钟/祭坛；要真正 20x 必须动 `cooldown`，需要 mixin/AT。
3. **产能花加速也可以零 mixin**：1.16–1.20 的 `tickFlower()`/`onUpdate()` 是 public，且每次调用会推进 `ticksExisted`；1.21.1 改为 `shouldUpdateThisTick()` + `gameTime`，额外调用只在“该 tick”成倍生效，平均倍率仍然成立。1.12 需要从 `TileSpecialFlower.getSubTile()` 取 `SubTileGenerating`。
4. **只有盖亚信标/召唤符必须 mixin**：所有版本的 `spawn` 都强制要求信标 + 4 盖亚柱 + 合法竞技场；1.21.1 还要求信标等级 > 0。没有公开的“跳过结构”入口。
5. **1.21.1 的魔力网络被重写**：`ManaNetworkHandler` 只处理 **客户端 COLLECTOR**，服务端 `POOL` 会直接抛异常；`ManaNetwork` 不再有 `getClosestPool`/`getAllPoolsInWorld`。1.20 及以前那套“自定义池 fire ADD/REMOVE 进网络”的做法在 1.21.1 **不能照搬**，花朵绑定改为 `ManaReceiver.LOOKUP` 能力扫描。
6. **1.21.1 有大量 ID 重命名**：`terra_plate` → `terrestrial_agglomeration_plate`、`rune_water` → `rune_of_water`、`life_essence` → `gaia_spirit`、`creative_pool` → `creative_mana_pool` 等；数据包目录 `recipes/` → `recipe/`，物品 JSON `"item"` → `"id"`。这是 1.20→1.21 移植最容易翻车的地方。
7. **“默认关闭的配方”不是配置项一句话**：1.16+ 配方是数据驱动的，配置里写 `enable=false` 不会让 JSON 消失。需要自定义 recipe serializer 做运行时门控，或者把配方放到可选数据包，或者接受“默认存在、默认可用”。报告第 6.1/6.2/6.3 节给出三种方案。

### 0.3 功能可行性总表

| # | 功能 | 1.20.1 实现落点 | 需要 mixin？ | 难度 | 建议 |
|---|---|---|---|---|---|
| 1 | 魔力之井 `mana_well` | 实现 `ManaReceiver`，每 tick 向半径内接收端 `receiveMana` | 否 | 低 | 首发做 |
| 2 | 魔力信标 `mana_beacon` | 从相邻 `ManaPool` 抽魔 / 接收井推送，存入频道 SavedData | 否 | 中 | 首发做 |
| 3 | 魔力锚点 `mana_anchor` | 从频道取魔，向相邻 `ManaReceiver` 输出 | 否 | 中 | 首发做 |
| 4 | 盖亚之魂直出 | 1.20 配方产出 `botania:life_essence`；1.21.1 产出 `botania:gaia_spirit` | 否 | 低 | 首发做（默认关需门控） |
| 5 | 泰拉钢短流程 | `botania:terra_plate` 配方（1.21.1 为 `botania:terrestrial_agglomeration_plate`） | 否 | 低（1.16+） | 首发做（默认关需门控） |
| 6 | 符文祭坛加速器 | 注魔 + 调 `onUsedByWand`；只去掉魔力等待 | 否（真加速才要） | 中 | 二期先做“注魔版” |
| 7 | 泰拉凝聚板加速器 | 注魔即可，板子自己完成 | 否 | 低 | 二期做 |
| 8 | 产能花加速器 | 额外调用 `tickFlower()`/`onUpdate()` | 否 | 中高（性能/平衡） | 二期做，默认关 |
| 9 | 盖亚信标 | 绕开 `spawn` 的信标/柱/竞技场检查 | **是** | 高 | 二期最后做 |
| 10 | 盖亚召唤符 | 同上 | **是** | 高 | 与 9 二选一 |
| 11 | 符文模板 | 自定义配方/方块，模板可复用 | 否 | 中高 | 二期/QoL，建议后置 |
| 12 | 永续花肥 | 复制花肥逻辑，不 shrink | 否 | 低 | 首发/QoL 做 |
| 13 | 频道链接器 | 物品 NBT/组件 + 右键配对 | 否 | 低 | 随 2/3 做 |

---

## 1. 研究范围与方法

### 1.1 已下载的源码分支

源码统一放在工作区 `local/references/botania/botania-src`（位于被 `.gitignore` 忽略的 `local/` 下，不会被提交）：

| 分支 | 本地路径 | MC | 加载器 |
|---|---|---|---|
| `1.12-final` | `d:\JavaYY\InfWh Transplant\local\references\botania\botania-src\1.12-final\Botania-1.12-final` | 1.12.2 | Forge |
| `1.16.x-forge` | `d:\JavaYY\InfWh Transplant\local\references\botania\botania-src\1.16.x-forge\Botania-1.16.x-forge` | 1.16.5 | Forge |
| `1.18.x` | `d:\JavaYY\InfWh Transplant\local\references\botania\botania-src\1.18.x\Botania-1.18.x` | 1.18.2 | Forge + Fabric |
| `1.19.2` | `d:\JavaYY\InfWh Transplant\local\references\botania\botania-src\1.19.2\Botania-1.19.2` | 1.19.2 | Forge + Fabric |
| `1.20.x` | `d:\JavaYY\InfWh Transplant\local\references\botania\botania-src\1.20.x\Botania-1.20.x` | 1.20.1 | Forge + Fabric |
| `1.21.1-porting` | `d:\JavaYY\InfWh Transplant\local\references\botania\botania-src\1.21.1-porting\Botania-1.21.1-porting` | 1.21.1 | NeoForge + Fabric |

### 1.2 重点阅读的文件

以 1.20.x 为例（其他版本同名/近名文件均已对照）：

| 主题 | 文件 |
|---|---|
| 接收端接口 | `Xplat/src/main/java/vazkii/botania/api/mana/ManaReceiver.java` |
| 魔力池接口 | `.../api/mana/ManaPool.java` |
| 魔力网络 | `.../api/internal/ManaNetwork.java`、`.../common/handler/ManaNetworkHandler.java` |
| 魔力池实现 | `.../common/block/block_entity/mana/ManaPoolBlockEntity.java` |
| 符文祭坛 | `.../common/block/block_entity/RunicAltarBlockEntity.java` |
| 泰拉凝聚板 | `.../common/block/block_entity/TerrestrialAgglomerationPlateBlockEntity.java` |
| 盖亚仪式 | `.../common/entity/GaiaGuardianEntity.java`、`.../common/item/material/ManaResourceItem.java` |
| 产能花基类 | `.../api/block_entity/GeneratingFlowerBlockEntity.java` |
| 功能花基类 | `.../api/block_entity/FunctionalFlowerBlockEntity.java` |
| 花绑定基类 | `.../api/block_entity/BindableSpecialFlowerBlockEntity.java` |
| Forge 能力 | `Forge/src/main/java/vazkii/botania/api/BotaniaForgeCapabilities.java` |
| Forge 注册 | `.../vazkii/botania/forge/ForgeCommonInitializer.java` |
| 配方 JSON | `Xplat/src/generated/resources/data/botania/recipes/...` |

### 1.3 版本与构建

| MC | 加载器 | Botania 发布版 | Forge / NeoForge | Java | 构建插件 |
|---|---|---|---|---|---|
| 1.12.2 | Forge | `r1.10-364`（Maven 无） | Forge 14.23.5.2768 | 8 | ForgeGradle 2.3-SNAPSHOT |
| 1.16.5 | Forge | `1.16.5-420.3`（420.4 是 SNAPSHOT） | Forge 36.2.35 | 8 | ForgeGradle 3.0.+ |
| 1.18.2 | Forge + Fabric | `1.18.2-435`（435.1/436 是 SNAPSHOT） | Forge 40.1.68 | 17 | ForgeGradle 5.1.+ |
| 1.19.2 | Forge + Fabric | `1.19.2-440.2-FORGE`（440.3 是 SNAPSHOT） | Forge 43.1.65 | 17 | ForgeGradle 6.0.25 |
| 1.20.1 | Forge + Fabric | `1.20.1-456-FORGE`（457 是 SNAPSHOT） | Forge 47.1.3 | 17 | `net.neoforged.moddev.legacyforge` 2.0.142 |
| 1.21.1 | NeoForge + Fabric | **无 Maven 发布**，只有 `1.21.1-porting` 分支 | NeoForge 21.1.262 | 21 | ModDevGradle（MDG） |

Maven 仓库：`https://maven.blamejared.com`。
Forge 依赖写法（README 原文）：

```gradle
compileOnly fg.deobf("vazkii.botania:Botania:[VERSION]:api")
runtimeOnly fg.deobf("vazkii.botania:Botania:[VERSION]")
```

1.21.1 分支的 README 仍写 `org.violetmoon.botania:Botania:[VERSION]:api` / `fg.deobf`，但这是 NeoForge 工程，实际接入时应使用 MDG 的 `implementation`/`compileOnly` 并确认 artifact 是否存在；**目前 Maven 上没有 1.21.1 条目**，最稳妥的做法是本地构建 `1.21.1-porting` 分支，把产出的 jar 放进 `libs/`。

---

## 2. 包名、接口与能力的跨版本演进

### 2.1 包名分水岭

| 版本 | 根包名 | 说明 |
|---|---|---|
| 1.12–1.20 | `vazkii.botania` | 所有 API 都在 `vazkii.botania.api.*` |
| 1.21.1 | `org.violetmoon.botania` | porting 分支整体改包，所有 import 都要改 |

### 2.2 `ManaReceiver` 演进

| 版本 | 接口名 | 方法 | 注册方式 |
|---|---|---|---|
| 1.12.2 | `vazkii.botania.api.mana.IManaReceiver` extends `IManaBlock` | `recieveMana(int)`（**拼写错误**）、`canRecieveManaFromBursts()`、`isFull()`、`getCurrentMana()` | 无 capability，Botania 直接 `instanceof` |
| 1.16.5 | `vazkii.botania.api.mana.IManaReceiver` extends `IManaBlock` | `receiveMana(int)`、`canReceiveManaFromBursts()`、`isFull()`、`getCurrentMana()` | 无 capability，直接 `instanceof` |
| 1.18.2 | `vazkii.botania.api.mana.IManaReceiver` | 增加 `getManaReceiverLevel()`、`getManaReceiverPos()`、`getCurrentMana()`、`receiveMana`、`isFull`、`canReceiveManaFromBursts` | Forge `BotaniaForgeCapabilities.MANA_RECEIVER` |
| 1.19.2 | `vazkii.botania.api.mana.ManaReceiver`（去掉 I） | 同 1.18 | Forge capability；Fabric `BlockApiLookup` |
| 1.20.1 | `vazkii.botania.api.mana.ManaReceiver` | 同 1.19 | Forge capability；Fabric `BotaniaFabricCapabilities.MANA_RECEIVER` |
| 1.21.1 | `org.violetmoon.botania.api.mana.ManaReceiver` | 同 1.20，另有 `ResourceLocation ID` 和 `BlockApiWithContext<ManaReceiver, Direction> LOOKUP` | `ManaReceiver.LOOKUP` + Botania 的 `ApiProviderRegistration` |

**实现层影响：**

- 1.12 的 `recieveMana` 必须原样拼错，写 `receiveMana` 不会被调用。
- 1.16 没有 capability。自定义 BE 只要 `implements IManaReceiver`，Botania 的发射器/火花就会认；但 1.16 没有“能力注册”这一步。
- 1.18/1.19/1.20 Forge 必须注册 capability，否则 Botania 的 `findManaReceiver` 找不到你，即使你的 BE 实现了接口。
- 1.20.1 Forge 推荐用 `RegisterCapabilitiesEvent` 或 `AttachCapabilitiesEvent<BlockEntity>` 注册；1.20.1 Fabric 用 `BotaniaFabricCapabilities.MANA_RECEIVER.registerForBlockEntities(...)`。
- 1.21.1 推荐用 `BotaniaNeoForgeCapabilities.getProviderRegistration(e)` 或 `getBlockApiLookupById(ManaReceiver.LOOKUP)` + `e.registerBlockEntity(...)`；Fabric 用 `BotaniaFabricCapabilities.getProviderRegistration()` / `getBlockApiLookupById(ManaReceiver.LOOKUP)`。

### 2.3 `ManaPool` 演进

| 版本 | 接口名 | 方法 | 颜色 |
|---|---|---|---|
| 1.12.2 | `IManaPool` | `isOutputtingPower()`；**没有 `getMaxMana()`** | `EnumDyeColor getColor()` / `setColor(EnumDyeColor)` |
| 1.16.5 | `IManaPool` | `isOutputtingPower()`；没有 `getMaxMana()` | `DyeColor getColor()` / `setColor(DyeColor)` |
| 1.18.2 | `IManaPool` | `isOutputtingPower()`；没有 `getMaxMana()` | `DyeColor` |
| 1.19.2 | `ManaPool` | `isOutputtingPower()`、`getMaxMana()` | `Optional<DyeColor>` |
| 1.20.1 | `ManaPool` | 同 1.19 | `Optional<DyeColor>` |
| 1.21.1 | `ManaPool` | `isOutputtingPower()`、`getMaxMana()` | **颜色方法已移除** |

**实现层影响：**

- 如果只做“魔力之井”这种供魔方块，**不要实现 `ManaPool`**，只实现 `ManaReceiver`，可以避开颜色/最大容量/火花分流的全部差异。
- 如果要做“可被功能花绑定的无线魔力池”，1.12–1.20 要补颜色方法；1.21.1 不要补。
- 1.12/1.16/1.18 的 `IManaPool` 没有 `getMaxMana()`，外部无法查询池容量；自定义池只能自己知道。
- 1.20.1 `ManaPoolBlockEntity` 的 `getColor()`/`setColor(Optional<DyeColor>)` 与 1.21.1 的“无颜色”是编译期差异，不能共用同一份实现。

### 2.4 `ManaCollector` 与绑定

`ManaCollector` 在 1.20/1.21.1 的方法：

```java
void onClientDisplayTick();
float getManaYieldMultiplier(ManaBurst burst);
int getMaxMana();
```

1.12/1.16/1.18 对应 `IManaCollector`，方法名接近，但包名/接口名不同。

**不要在附属里自己实现 `ManaCollector` 来做无线传输。** 原因：
- 产能花只会在 6 格内找最近的 collector，且 1.21.1 改成能力扫描；
- collector 的语义是“接收 burst”，不是“跨维度收魔力”；
- 自己实现 collector 还会被火花/发射器当成普通接收端，容易出现重复注入。

无线传输用自定义频道 + `ManaReceiver` 查询即可。

### 2.5 `ManaNetwork` 演进（重点）

| 版本 | 接口能力 | 服务端可用？ | 自定义池/收集器如何进网络 |
|---|---|---|---|
| 1.12.2 | `getClosestCollector/Pool`、`getAllCollectorsInWorld`（`Set<TileSignature>`）、`getAllPoolsInWorld` | 是 | `ManaNetworkEvent.addPool/addCollector` |
| 1.16.5 | 同上，返回 `Set<TileEntity>` | 是 | `ManaNetworkEvent.addPool/addCollector` |
| 1.18.2 | `IManaNetwork`，返回 `IManaPool`/`IManaCollector`，有 `fireManaNetworkEvent` | 是 | `ManaNetworkEvent` 或 `fireManaNetworkEvent` |
| 1.19.2 | `ManaNetwork`，返回 `ManaPool`/`ManaCollector` | 是 | 同上 |
| 1.20.1 | `ManaNetwork`，返回 `ManaPool`/`ManaCollector` | 是 | `fireManaNetworkEvent(..., POOL, ADD/REMOVE)` |
| 1.21.1 | **只剩 `getAllCollectorsInWorld`、`fireManaNetworkEvent`、`clear`**；没有 `getClosestPool`/`getAllPoolsInWorld` | **否**：`ManaNetworkHandler.onNetworkEvent` 在非客户端直接 `throw new IllegalArgumentException` | **不要 fire POOL**；绑定改用 `ManaReceiver.LOOKUP` |

1.21.1 的 `ManaNetworkHandler` 关键代码（`Xplat/src/main/java/org/violetmoon/botania/common/handler/ManaNetworkHandler.java`）：

```java
public void onNetworkEvent(ManaReceiver thing, ManaBlockType type, ManaNetworkAction action) {
    if (!thing.getManaReceiverLevel().isClientSide()) {
        throw new IllegalArgumentException("Mana network events are only supported on the client side");
    }
    if (type == ManaBlockType.COLLECTOR) {
        // 只维护 collector 集合
    }
}
```

这意味着：
- 1.21.1 的 `ManaNetwork` 现在主要是**客户端渲染/HUD 用的 collector 集合**；
- `ManaPoolBlockEntity` 在 1.21.1 里已经**不再 fire POOL 事件**；
- 外部附属如果照抄 1.20 的 `fireManaNetworkEvent(this, POOL, ADD)`，服务端会直接崩。

### 2.6 花朵绑定机制

| 版本 | 产能花绑定 | 功能花绑定 | 自动绑定时机 |
|---|---|---|---|
| 1.12.2 | `SubTileGenerating.linkCollector()` 查 `IManaNetwork.getClosestCollector` | `SubTileFunctional.linkPool()` 查 `getClosestPool` | `ticksExisted == 1` |
| 1.16.5 | `TileEntityGeneratingFlower.linkCollector()` | `TileEntityFunctionalFlower.linkPool()` | `ticksExisted == 1` |
| 1.18.2 | `TileEntityGeneratingFlower.findClosestTarget()` 查网络 | `TileEntityFunctionalFlower.findClosestTarget()` | `ticksExisted == 1` |
| 1.19.2 | `GeneratingFlowerBlockEntity.findClosestTarget()` 查网络 | `FunctionalFlowerBlockEntity.findClosestTarget()` | `ticksExisted == 1` |
| 1.20.1 | 同上，`LINK_RANGE=6` | 同上，`LINK_RANGE=10` | `ticksExisted == 1` |
| 1.21.1 | `BindableSpecialFlowerBlockEntity.findClosestTarget()` 用 `ManaReceiver.LOOKUP.find` 扫描附近 BE | 同上 | `autoBinding` 为真时下一 tick |

1.21.1 的 `BindableSpecialFlowerBlockEntity` 关键逻辑：

```java
protected BlockPos getClosestManaReceiver(Class<T> receiverType, Level level, BlockPos center, int rangeLimit) {
    return getClosestMatchingBlockEntity(level, center, rangeLimit,
        blockEntity -> receiverType.isInstance(ManaReceiver.LOOKUP.find(blockEntity, null)));
}
```

**实现层影响：**

- 1.18–1.20：自定义 `ManaPool`/`ManaCollector` 想让花**自动绑定**，必须在加载时把自身 fire 进网络；只注册 capability 不够。手动用森林法杖绑定则走 `findBindCandidateAt` 的 `instanceof`/类检查，不依赖网络。
- 1.21.1：不要 fire 网络；只要 capability 注册正确，花的 `ManaReceiver.LOOKUP` 扫描就能找到你，自动绑定反而更简单。
- 1.12/1.16：自动绑定依赖 `ManaNetworkEvent.addPool/addCollector`，且只在 `ticksExisted == 1` 时尝试一次；如果花先放置、池后放置，需要手动用杖绑定。

### 2.7 火花（Spark）

- 1.20 `SparkHelper.SPARK_SCAN_RANGE = 12`，火花只能在 12 格内找同网络火花，并且只能从/向已附着的 `ManaReceiver` 传。
- 1.21.1 `ManaSparkHelper` 类似，`ManaSparkAttachable` 注册在 `MANA_POOL`、`MANA_ENCHANTED`、`TERRESTRIAL_AGGLOMERATION_PLATE` 上。
- **不要用火花做远程无线**：12 格限制 + 需要附着方块 + 火花实体性能开销，不适合“信标/锚点”这种跨距离传输。

---

## 3. 关键方块/机器的真实行为

### 3.1 魔力池 `ManaPoolBlockEntity`

所有版本的共同数值：

| 项目 | 数值 |
|---|---|
| 普通池 `mana_pool` | `MAX_MANA = 1,000,000` |
| 稀释池 `diluted_pool` / `diluted_mana_pool` | `MAX_MANA_DILLUTED = 10,000` |
| 创造池 `creative_pool` / `creative_mana_pool` | `getCurrentMana()` 恒返回 `MAX_MANA` |
| 注入 | `receiveMana(int)` 内部 `clamp(current + mana, 0, max)` |
| 满判定 | `isFull()`：下方是 `mana_void` 时永远不满；否则 `current >= max` |
| 抽取 | 直接 `receiveMana(-n)`，池子自己 clamp 到 0 |
| 颜色 | 1.12 `EnumDyeColor`；1.16/1.18 `DyeColor`；1.19/1.20 `Optional<DyeColor>`；1.21.1 无 |

1.20.1 的 `initManaCapAndNetwork()` 会在服务端/客户端 tick 里确保池子进网络：

```java
if (getMaxMana() == -1) {
    manaCap = variant == DILUTED ? MAX_MANA_DILLUTED : MAX_MANA;
}
if (!ManaNetworkHandler.instance.isPoolIn(level, this) && !isRemoved()) {
    BotaniaAPI.instance().getManaNetworkInstance()
        .fireManaNetworkEvent(this, ManaBlockType.POOL, ManaNetworkAction.ADD);
}
```

1.21.1 的池子**没有这段**，`ManaPoolBlockEntity` 里搜不到 `fireManaNetworkEvent`。

**对附属的意义：**

- 从池子抽魔是安全的：`getCurrentMana()` 读当前量，`receiveMana(-n)` 扣量；创造池看起来无限，这是创造池本来的设计。
- 不要直接改 `mana` 字段；没有公开 setter，且 1.21.1 字段/同步逻辑不同。
- 如果自定义池，1.20 要模仿 `initManaCapAndNetwork` 的 ADD/REMOVE；1.21.1 不要。

### 3.2 符文祭坛 `RunicAltarBlockEntity` / `TileRuneAltar`

#### 共同流程

1. 玩家把符文材料丢在祭坛上方/周围，祭坛把物品吸进 16 格 inventory（每格 1 个）。
2. `updateRecipe()` 根据 inventory 查 `botania:runic_altar` 配方，设置 `manaToGet`。
3. 魔力接收端（发射器/火花/我们的井）调用 `receiveMana(n)`，祭坛把 `mana` 限制到 `manaToGet`。
4. 魔力满后，玩家用森林法杖右键，且祭坛方块空间内有一个**活石物品实体**，才会产出。
5. 产出后清空 inventory、消耗活石、设置 `cooldown = 60` tick，并保存 last recipe 400 tick。

#### 关键代码（1.20.1）

```java
@Override
public void receiveMana(int mana) {
    this.mana = Math.min(this.mana + mana, manaToGet);
}

@Override
public boolean isFull() {
    return mana >= manaToGet;
}

@Override
public boolean canReceiveManaFromBursts() {
    return !isFull();
}
```

完成逻辑在 `onUsedByWand(...)`：

```java
if (recipe != null && manaToGet > 0 && mana >= manaToGet) {
    // 找 AABB(worldPosition, worldPosition.offset(1,1,1)) 内的活石
    if (livingrock != null) {
        receiveMana(-recipe.getManaUsage());
        // 产出、消耗活石、清空 inventory
        level.blockEvent(getBlockPos(), BotaniaBlocks.runeAltar, SET_COOLDOWN_EVENT, 60);
    }
}
```

#### 1.21.1 差异

- `currentRecipe` 变成 `RecipeHolder<RunicAltarRecipe>`；
- 接口方法从 `getManaUsage()` 改为 `getMana()`；
- `onUsedByWand` 用 `recipe.value().getReagent()` 找试剂（默认仍是活石），并多了 `ItemSource`/`onCraftedBySystem`；
- `receiveMana` 仍然 `Math.min(..., manaToGet)`；
- `cooldown` 仍然是 60 tick。

#### 对“符文祭坛加速器”的意义

- **只注魔**：把 `manaToGet` 填满，然后调用 `onUsedByWand(null, ItemStack.EMPTY, Direction.UP)`（1.18+）或 `onWanded(null, ItemStack.EMPTY)`（1.12/1.16），就能自动产出；必须有活石物品实体，否则不会触发。
- **吞吐上限**：每次产出后 60 tick 冷却。只注魔的加速器最多 20 次/分钟/祭坛。想 20x 必须改 `cooldown`/`tickCooldown`，这需要 mixin 或 access transformer。
- **不要直接往祭坛 inventory 塞材料来绕过冷却**：`onUsedByWand` 本身不检查 `cooldown`，只要你绕过 `addItem` 直接塞 inventory，就能在冷却期间再次合成；这会变成“全自动符文机”，超出“加速器”的设计意图，也会破坏平衡。建议不做。

### 3.3 泰拉凝聚板 `TerrestrialAgglomerationPlateBlockEntity` / `TileTerraPlate`

#### 1.12.2

- `MAX_MANA = TilePool.MAX_MANA / 2 = 500,000`；
- 硬编码 3 个物品：manasteel ingot（`manaResource` meta 0）、mana pearl（meta 1）、mana diamond（meta 2）；
- `recieveMana` 把 mana clamp 到 `[0, MAX_MANA]`；
- `update()` 在 `mana >= MAX_MANA` 时把其中一个物品变成 terrasteel（meta 4），清掉另外两个；
- 没有 JSON 配方，想改材料只能改代码/mixin。

#### 1.16.5–1.20.1

- 配方 JSON `botania:terra_plate`，字段 `mana`、`ingredients`、`result`；
- 1.20.1 默认配方：`manasteel_ingot` + `mana_pearl` + `mana_diamond`，`mana: 500000`，产出 `terrasteel_ingot`；
- `receiveMana` **不设上限**，只 `Math.max(0, current + mana)`；
- `serverTick`：有效多方块 + 有配方时，`mana >= recipe.getMana()` 就产出；否则 `receiveMana(-1000)` 每 tick 泄魔；
- `isFull()`：无配方或 `current >= recipe.getMana()`；
- `canReceiveManaFromBursts()`：`isActive()`（有配方）。

#### 1.21.1

- 方块 ID 改为 `botania:terrestrial_agglomeration_plate`；
- 配方类型 ID 也跟着改为 `botania:terrestrial_agglomeration_plate`；
- BE 变成状态机：`serverCollectingTick` / `serverDissipatingTick` / `finishCrafting`；
- `manaToGet` 是字段，`receiveMana` 仍然不设上限；
- 完成时 `mana = 0; manaToGet = 0;`，方块状态设为 `DONE`，4 tick 后回到 `IDLE`；
- `canReceiveManaFromBursts()` 返回 `manaToGet > 0`；
- `isFull()` 返回 `mana >= manaToGet`。

#### 对“泰拉钢加速器”的意义

- 这个机器**本身没有冷却**，只要配方有效、多方块有效、魔力够，就会在当 tick/下一 tick 完成；
- 因此“加速器”只需要每 tick 往板子 `receiveMana(足够大的值)` 即可，**不需要 mixin**；
- 1.12 要自己处理 500k 硬上限和硬编码材料；1.16+ 用 JSON 配方，改材料很容易；
- 1.21.1 要等 `manaToGet > 0`（即板子进入 collecting 状态）再注魔，否则 `receiveMana` 只是把 mana 存着，可能被 `serverDissipatingTick` 每 tick 扣 1000。

### 3.4 盖亚仪式 `GaiaGuardianEntity` / `EntityDoppleganger`

#### 类名/实体类型

| 版本 | 类名 | 实体类型 |
|---|---|---|
| 1.12.2 | `EntityDoppleganger` | `ModEntities.DOPPLEGANGER` |
| 1.16.5 | `EntityDoppleganger` | `ModEntities.DOPPLEGANGER` |
| 1.18.2 | `EntityDoppleganger` | `ModEntities.DOPPLEGANGER` |
| 1.19.2 | `GaiaGuardianEntity` | `BotaniaEntities.DOPPLEGANGER` |
| 1.20.1 | `GaiaGuardianEntity` | `BotaniaEntities.DOPPLEGANGER` |
| 1.21.1 | `GaiaGuardianEntity` | `BotaniaEntities.GAIA_GUARDIAN` |

#### `spawn` 的硬性检查

所有版本的 `spawn(Player, ItemStack, Level, BlockPos, boolean hard)` 都要求：

1. `world.getBlockEntity(pos) instanceof BeaconBlockEntity`（1.12/1.16 为 `TileEntityBeacon`/`BeaconTileEntity`）；
2. 玩家是真实玩家（非假玩家）；
3. 附近没有已激活的盖亚；
4. 难度不是和平；
5. 4 个 `gaia_pylon` 在固定偏移；
6. 竞技场形状合法（地面有支撑、上方不遮挡；1.21.1 还要求信标等级 > 0）。

1.20.1 的关键代码：

```java
if (!(world.getBlockEntity(pos) instanceof BeaconBlockEntity) ||
        !isTruePlayer(player) ||
        countGaiaGuardiansAround(world, pos) > 0) {
    return false;
}
...
List<BlockPos> invalidPylonBlocks = checkPylons(world, pos);
...
List<BlockPos> invalidArenaBlocks = checkArena(world, pos);
...
stack.shrink(1);
GaiaGuardianEntity e = BotaniaEntities.DOPPLEGANGER.create(world);
e.setPos(pos.getX() + 0.5, pos.getY() + 3, pos.getZ() + 0.5);
e.setInvulTime(SPAWN_TICKS);
...
e.mobSpawnTicks = MOB_SPAWN_TICKS;
e.hardMode = hard;
```

1.21.1 把检查拆成 `public static boolean validateArena(...)`，`spawn` 先调用它；`checkArena` 还读 `BeaconBlockEntityAccessor.botania_getLevels()`，要求信标等级 > 0。

#### 对“盖亚信标/召唤符”的意义

- 没有公开 API 可以跳过信标/柱/竞技场检查；
- 不能简单地把自己的方块伪装成 `BeaconBlockEntity` 就完事，因为还有柱子和竞技场；1.21.1 还要求信标等级；
- 必须 mixin `spawn`/`validateArena`（或 `checkPylons`/`checkArena`）才能实现“单方块召唤”；
- 绕过竞技场检查后，盖亚的 AI/传送/刷怪仍以 `source` 为中心，建议在开阔区域测试，避免 AI 卡墙/窒息；
- 战利品/进度仍走原 `spawn` 路径，不要自己复制掉落表。

### 3.5 产能花 `GeneratingFlowerBlockEntity`

#### 1.12–1.20 的被动产能模式

大多数产能花在 `tickFlower()`/`onUpdate()` 里用 `ticksExisted % delay == 0` 做门控，例如 1.20 的 Endoflame：

```java
if (burnTime > 0 && ticksExisted % 2 == 0) {
    addMana(3);
}
```

1.16 的基类：

```java
if (canGeneratePassively()) {
    int delay = getDelayBetweenPassiveGeneration();
    if (delay > 0 && ticksExisted % delay == 0) {
        addMana(getValueForPassiveGeneration());
    }
}
emptyManaIntoCollector();
```

1.12 的 `SubTileGenerating.onUpdate()` 同样。

关键：1.12/1.16/1.18/1.19/1.20 的 `tickFlower()`/`onUpdate()` 会调用 `super`，而 `super` 会 `ticksExisted++`。所以**额外调用一次 tick，就相当于让花多活了一 tick**，天然可以加速。

#### 1.21.1 的变化

1.21.1 的 `SpecialFlowerBlockEntity` 不再有 `ticksExisted`，改成：

```java
protected int getUpdateInterval() { return 1; }

public boolean shouldUpdateThisTick() {
    return shouldTick(level.getGameTime(), getUpdateInterval());
}

protected boolean shouldTick(long gameTime, int interval) {
    if (interval <= 1) return true;
    return (int) ((gameTime + cachedSeed) % interval) == 0;
}
```

Endoflame 等改为 `if (shouldUpdateThisTick()) addMana(3);`。额外调用 `tickFlower()` 不会推进 `gameTime`，所以：
- 在“该 tick”调用 N 次 → 当 tick 产出 N 倍；
- 在“不该 tick”调用 → 不产出；
- 平均倍率仍然是 N，但输出是脉冲式的。

#### 对“产能花加速器”的意义

- 1.12–1.20：额外调用 `tickFlower()`/`onUpdate()` 是**平滑加速**，因为 `ticksExisted` 被推进；
- 1.21.1：额外调用是**脉冲加速**，平均倍率成立，但不要指望每 tick 均匀；
- 只对 `GeneratingFlowerBlockEntity`/`SubTileGenerating` 生效，不要碰功能花；
- 风险：燃料/寿命消耗也会成倍加快（Endoflame 的 `burnTime` 每次调用都减），这是合理的平衡，但要在 tooltip 里说明；
- 1.12 需要从 `TileSpecialFlower.getSubTile()` 取 `SubTileGenerating`，不能直接扫 BE 类型。

### 3.6 功能花 `FunctionalFlowerBlockEntity`

- 绑定范围 `LINK_RANGE = 10`（1.20/1.21.1）；
- 每 tick `drawManaFromPool()`：从绑定池 `receiveMana(-manaToRemove)`，给自己 `addMana(manaToRemove)`；
- 1.20 自动绑定依赖 `ManaNetwork.getClosestPool`；
- 1.21.1 自动绑定依赖 `ManaReceiver.LOOKUP` 扫描；
- 功能花只认 `ManaPool`，不认普通 `ManaReceiver`。所以“魔力之井”如果只做 `ManaReceiver`，功能花不能绑定它；这是方案里有意的限制。

---

## 4. 1.20.1 与 1.21.1 的数据/ID 差异（移植必看）

这一节是 1.20.1 Forge 首发、1.21.1 NeoForge 复刻时最容易踩的坑。**不要硬编码 1.20 的 ID 到 1.21.1 代码/数据包里。**

### 4.1 方块/物品 ID

| 1.20.1 | 1.21.1 | 备注 |
|---|---|---|
| `botania:terra_plate` | `botania:terrestrial_agglomeration_plate` | 方块、配方类型、配方目录都跟着改 |
| `botania:rune_water` | `botania:rune_of_water` | 16 个符文统一 `rune_*` → `rune_of_*` |
| `botania:life_essence` | `botania:gaia_spirit` | 盖亚之魂；1.21.1 datafixer 明确映射 |
| `botania:creative_pool` | `botania:creative_mana_pool` | 创造池 |
| `botania:diluted_pool` | `botania:diluted_mana_pool` | 稀释池 |
| `botania:fabulous_pool` | `botania:fabulous_mana_pool` | 华丽池 |
| `botania:redstone_spreader` | `botania:pulse_mana_spreader` | 红石发射器 |
| `botania:elven_spreader` | `botania:elven_mana_spreader` | 精灵发射器 |
| `botania:gaia_spreader` | `botania:gaia_mana_spreader` | 盖亚发射器 |
| `botania:mana_spreader` | `botania:mana_spreader` | 不变 |

### 4.2 Java 常量命名

| 1.20.1 | 1.21.1 |
|---|---|
| `BotaniaItems.runeWater` | `BotaniaItems.RUNE_OF_WATER` |
| `BotaniaItems.lifeEssence` | `BotaniaItems.GAIA_SPIRIT` |
| `BotaniaItems.gaiaIngot` | `BotaniaItems.GAIA_INGOT` |
| `BotaniaBlocks.terraPlate` | `BotaniaBlocks.TERRESTRIAL_AGGLOMERATION_PLATE` |
| `BotaniaBlocks.runeAltar` | `BotaniaBlocks.RUNIC_ALTAR` |
| `BotaniaBlocks.manaPool` | `BotaniaBlocks.MANA_POOL` |

1.20.1 是 camelCase 字段；1.21.1 是全大写常量。写跨版本代码时不要共用同一份源码，按版本拆 source set。

### 4.3 配方数据

| 项目 | 1.20.1 | 1.21.1 |
|---|---|---|
| 数据包目录 | `data/<ns>/recipes/` | `data/<ns>/recipe/`（单数） |
| 物品堆 JSON | `{ "item": "botania:xxx", "count": 2 }` | `{ "id": "botania:xxx", "count": 2 }` |
| 标签 | `botania:manasteel_ingots`、`forge:storage_blocks/lapis` | `c:ingots/manasteel`、`c:storage_blocks/lapis` 等 |
| 泰拉板配方类型 | `botania:terra_plate` | `botania:terrestrial_agglomeration_plate` |
| 符文祭坛配方类型 | `botania:runic_altar` | `botania:runic_altar` |
| 符文祭坛额外字段 | 无 `reagent`/`catalysts` | 有 `reagent`（默认活石）和 `catalysts` |
| 符文祭坛接口方法 | `getManaUsage()` | `getMana()` |
| 泰拉板接口 | `Recipe<Container>` | `Recipe<ProcessingRecipeInput>` |

1.20.1 符文祭坛示例：

```json
{
  "type": "botania:runic_altar",
  "ingredients": [
    { "tag": "botania:mana_dusts" },
    { "tag": "botania:manasteel_ingots" },
    { "item": "minecraft:bone_meal" },
    { "item": "minecraft:sugar_cane" },
    { "item": "minecraft:fishing_rod" }
  ],
  "mana": 5200,
  "output": { "count": 2, "item": "botania:rune_water" }
}
```

1.21.1 符文祭坛示例：

```json
{
  "type": "botania:runic_altar",
  "catalysts": [],
  "ingredients": [
    { "tag": "c:dusts/mana" },
    { "tag": "c:ingots/manasteel" },
    { "item": "minecraft:bone_meal" },
    { "item": "minecraft:sugar_cane" },
    { "tag": "c:tools/fishing_rod" }
  ],
  "mana": 5200,
  "output": { "count": 2, "id": "botania:rune_of_water" },
  "reagent": { "item": "botania:livingrock" }
}
```

1.20.1 泰拉板示例：

```json
{
  "type": "botania:terra_plate",
  "ingredients": [
    { "item": "botania:manasteel_ingot" },
    { "item": "botania:mana_pearl" },
    { "item": "botania:mana_diamond" }
  ],
  "mana": 500000,
  "result": { "item": "botania:terrasteel_ingot" }
}
```

1.21.1 泰拉板示例：

```json
{
  "type": "botania:terrestrial_agglomeration_plate",
  "ingredients": [
    { "tag": "c:ingots/manasteel" },
    { "tag": "c:gems/mana_pearl" },
    { "tag": "c:gems/mana_diamond" }
  ],
  "mana": 500000,
  "result": { "count": 1, "id": "botania:terrasteel_ingot" }
}
```

### 4.4 其他 1.21.1 变化

- `ManaPool` 颜色方法移除；
- `ManaNetwork` 不再有 `getClosestPool`/`getAllPoolsInWorld`；
- `ManaNetworkHandler` 只处理客户端 collector，服务端 fire POOL 会抛异常；
- 花朵绑定改为 `ManaReceiver.LOOKUP` + `autoBinding`；
- 实体类型 `DOPPLEGANGER` → `GAIA_GUARDIAN`；
- `ManaResourceItem` 拆分/改名为 `TerrasteelIngotItem`、`GaiaRitualSacrificeItem`；
- `GaiaGuardianEntity` 增加 `GaiaFightConfiguration`/`updateGaiaFight()`；
- 物品 NBT 全面改为 Data Components；
- SavedData/网络/注册 API 都按 NeoForge 1.21 改写。

---

## 5. 逐功能实现落点

### 5.1 魔力之井 `mana_well`

**目标**：一个“从无到有”的魔力源，按配置速率向半径内的 `ManaReceiver` 注魔；不实现完整 `ManaPool`，避免功能花/火花把它当无限池。

**实现**：

1. 方块 + BE，BE `implements ManaReceiver`（按版本实现对应接口）。
2. 每 tick（或每 N tick）扫描半径内的方块实体，查询 `ManaReceiver`：
   - 1.12/1.16：`level.getBlockEntity(pos) instanceof IManaReceiver`；
   - 1.18/1.19/1.20 Forge：`level.getCapability(BotaniaForgeCapabilities.MANA_RECEIVER, pos, side)`；
   - 1.20 Fabric：`BotaniaFabricCapabilities.MANA_RECEIVER.find(level, pos, side)`；
   - 1.21.1：`ManaReceiver.LOOKUP.find(level, pos, side)`。
3. 跳过自身、跳过其他 `mana_well`、跳过 `mana_void`、跳过 `isFull()` 为真的目标。
4. 把本 tick 的 `manaPerTick` 分配给目标（建议总量固定，均分或轮询，避免目标数越多总输出越高）。
5. 调用 `receiveMana(n)`；1.12 调用 `recieveMana(n)`。
6. 配置：`enable`、`manaPerTick`、`maxPerTick`、`radius`、`dimensionBlacklist`、`allowOnDedicatedServer`。
7. 专用服务器默认关闭：BE tick 里检查配置，关闭时直接 return；方块仍存在，避免注册条件化导致存档缺方块。

**注意**：

- 不要实现 `ManaPool`；否则功能花可以绑定它，等于无限池，超出“井”的定位。
- 不要检查 `canReceiveManaFromBursts()`：它是“能否被 burst 命中”的语义，不是“能否直接注魔”。用 `isFull()` 即可。
- 祭坛在 `manaToGet == 0` 时 `isFull()` 为 true（0 >= 0），井会自动跳过；有配方时才会注入。这是正确的。
- 泰拉板在无配方时 `isFull()` 为 true；有配方时才注入。正确。
- 池子 `receiveMana` 会 clamp，井不需要自己算容量；但为了均分，最好读 `getCurrentMana()` 和 `getMaxMana()`（1.19+ 的 `ManaPool` 有 max；1.18- 没有，只能按 `isFull` 跳过）。
- 性能：半径 4 的 9×9×9 扫描每 tick 做一次就够；更大半径建议每 5–10 tick 扫描并缓存端点。

**结论**：零 mixin，1.20.1 首发最稳。

### 5.2 魔力信标 `mana_beacon` / 魔力锚点 `mana_anchor`

**目标**：用频道把魔力从源端送到远端，替代“发射器 + 池子 + 视线”的布线。

**推荐架构**：

- `mana_beacon`：
  - 实现 `ManaReceiver` 作为内部缓冲（可选），或者只做“抽取端”；
  - 优先从相邻 `ManaPool` 抽取：`pool.getCurrentMana()` 读量，`pool.receiveMana(-n)` 扣量；1.12 用 `recieveMana(-n)`；
  - 如果没有相邻池，也可以接收 `mana_well` 的推送（井把 beacon 当普通 `ManaReceiver`）；
  - 每 tick 把抽到的量存入频道账本。
- `mana_anchor`：
  - 从频道账本取量；
  - 向相邻 `ManaReceiver` 调用 `receiveMana(n)`；
  - 检查 `isFull()`；如果目标 `ManaPool` 满了就停；
  - 输出速率可配置。
- `channel_linker`：
  - 物品带频道字符串/NBT（1.20.1）或 Data Component（1.21.1）；
  - 右键 beacon/anchor 设置频道；潜行右键清除；
  - 可选 GUI，但 MVP 建议右键循环，减少跨版本 GUI/网络包工作量。

**守恒**：

- 每 tick 先结算“信标实际抽到的量”，写入频道账本；锚点只能取账本里存在的量；
- 源不足时按比例降额；
- 不要两端各自缓存独立魔力，否则会出现复制；
- 跨维度默认关闭；开启时频道键要带 `ResourceKey<Level>`；
- 端点上限、每频道速率上限可配置。

**数据存储**：

- 1.12：`WorldSavedData` + `MapStorage`；
- 1.16–1.20：`SavedData` + `DimensionDataStorage`；
- 1.21.1：`SavedData.Factory`，`load/save` 带 `HolderLookup.Provider`；
- 频道数据存 `BlockPos` + dimension + channel + 端点类型；不要存 BE 引用。

**注意**：

- 创造池 `getCurrentMana()` 恒为 max，但 `receiveMana(-n)` 扣的是内部 `mana`；从创造池抽魔看起来无限，这是创造池本意。如果不想让信标白嫖创造池，可配置 `blacklistCreativePools`。
- 池子 `isOutputtingPower()` 为 true 时正在向物品输出；信标再抽会竞争。建议在 `isOutputtingPower()` 时降低/暂停抽取，或文档说明。
- 区块未加载时端点不应传输；不要强制加载区块。
- 1.21.1 不要用 `ManaNetwork` 找池；直接查相邻方块/能力。

**结论**：零 mixin，工作量主要在频道 SavedData 和跨版本能力查询。

### 5.3 盖亚之魂直出

**目标**：不用打盖亚，直接获得盖亚之魂。

**正确目标物品**：

- 1.12–1.20：`botania:life_essence`（中文“盖亚之魂”）；
  - 1.12 是 `ModItems.manaResource` meta 5；
- 1.21.1：`botania:gaia_spirit`（datafixer 从 `life_essence` 改名而来）。

注意：`botania:gaia_ingot`（盖亚魂锭）是 **life_essence + terrasteel** 合成的，用来召唤困难模式盖亚；不要把“盖亚之魂直出”做成 `gaia_ingot`，否则会多跳一步。

**实现**：

- 1.16+：数据包 `recipe`（1.21.1）或 `recipes`（1.20.1）里的 shaped/shapeless 配方，产出 `life_essence`/`gaia_spirit`；
- 1.12：`GameRegistry.addRecipe` / `CraftingHelper`，`new ItemStack(ModItems.manaResource, 1, 5)`；
- 默认关闭的门控见第 6 节。

**结论**：零 mixin，配方本身很简单；难点是“默认关闭”。

### 5.4 泰拉钢短流程

**目标**：降低泰拉钢的材料/魔力门槛。

**实现**：

- 1.16+：新增 `botania:terra_plate`（1.21.1 为 `botania:terrestrial_agglomeration_plate`）配方 JSON；
  - 例如 `iron_ingot` + `diamond` + `mana_diamond`，`mana: 100000`，产出 `terrasteel_ingot`；
  - 或保留原材料的“廉价版”，但把 `mana` 从 500k 降到 100k；
- 1.12：泰拉板没有 JSON 配方，`TileTerraPlate.areItemsValid` 硬编码 3 个 `manaResource` meta；要加新配方必须改代码/mixin，成本高。建议 1.12 **不做**这条，或只做“降低 mana 上限”的配置（也要 mixin/ASM）。
- 默认关闭的门控见第 6 节。

**结论**：1.16+ 零 mixin；1.12 不做或单独 mixin。

### 5.5 符文祭坛加速器 `rune_accelerator`

**目标**：让符文祭坛更快完成。

**先纠正一个认知**：符文祭坛没有“读条时间”。它的进度就是 `mana / manaToGet`；魔力满后，还需要玩家用森林法杖右键 + 活石。真正的时间瓶颈是：

1. 注魔速度；
2. 玩家右键；
3. **60 tick 合成冷却**。

**推荐实现（注魔版，零 mixin）**：

1. 方块放在祭坛半径 3 内；
2. 每 tick 找到附近的 `RunicAltarBlockEntity`/`TileRuneAltar`；
3. 读 `manaToGet`、`getCurrentMana()`；
4. 如果 `manaToGet > 0 && current < manaToGet`，调用 `receiveMana(manaToGet - current)`（1.12 `recieveMana`）；
5. 如果 `current >= manaToGet`，调用：
   - 1.18/1.19/1.20/1.21.1：`altar.onUsedByWand(null, ItemStack.EMPTY, Direction.UP)`；
   - 1.12/1.16：`altar.onWanded(null, ItemStack.EMPTY)`；
6. 如果祭坛上方没有活石物品实体，`onUsedByWand` 不会产出；加速器只负责注魔和触发，不负责提供活石。

**效果**：

- 魔力等待被消除；
- 但每次合成后 60 tick 冷却仍在，吞吐上限 20 次/分钟/祭坛；
- 这已经比“等魔力 + 手动右键”快很多，且完全用公开 API。

**真加速版（需要 mixin/AT）**：

- 目标：把 `cooldown` 缩短到 `60 / multiplier`，或直接清零；
- 1.20.1 `RunicAltarBlockEntity.tickCooldown()` 是 private，`cooldown` 是 private；
- 1.21.1 同样；
- 1.16/1.18/1.19 的 `cooldown` 也在 `tick()`/`serverTick` 里递减；
- 1.12 `TileRuneAltar.update()` 里 `cooldown--`；
- 跨版本 mixin 目标不统一，维护成本高。建议 v1 不做，或者只在 1.20.1 做 `@Mixin` + `@Inject` 到 `tickCooldown` 的 HEAD，用配置开关控制。

**结论**：注魔版零 mixin，建议先做；真 20x 后置。

### 5.6 泰拉凝聚板加速器 `terrasteel_accelerator`

**目标**：让泰拉凝聚板更快完成。

**实现**：

1. 方块放在板子半径 3 内；
2. 每 tick 找到 `TerrestrialAgglomerationPlateBlockEntity`/`TileTerraPlate`；
3. 1.16–1.20 用 `canReceiveManaFromBursts()` 判断板子是否在收魔；1.21.1 用 `manaToGet > 0`；然后调用 `receiveMana(足够大的值)`；
4. 板子自己会在 `mana >= recipe.getMana()` 时完成，不需要 trigger；
5. 1.12 用 `recieveMana`，注意 `MAX_MANA = 500k` 的 clamp。

**效果**：

- 500k 魔力可以在一 tick 内填满；
- 板子没有合成冷却，下一次放入材料就能立刻再做；
- 吞吐只受物品输入限制。

**结论**：零 mixin，最简单的一个加速器。

### 5.7 产能花加速器 `floral_overclock`

**目标**：加速附近的产能花。

**实现（1.16+，零 mixin）**：

1. 方块放在半径 3 内；
2. 每 tick 扫描附近 BE：
   - 1.16：`TileEntityGeneratingFlower`；
   - 1.18：`TileEntityGeneratingFlower`；
   - 1.19/1.20：`GeneratingFlowerBlockEntity`；
   - 1.21.1：`org.violetmoon.botania.api.block_entity.GeneratingFlowerBlockEntity`；
3. 对每个花，调用 `tickFlower()` 额外 `multiplier - 1` 次；
4. 只处理服务端；客户端不调用。

**实现（1.12，零 mixin）**：

1. 扫描 `TileSpecialFlower`；
2. `getSubTile()` 取 `SubTileEntity`；
3. `instanceof SubTileGenerating` 才处理；
4. 额外调用 `onUpdate()`。

**风险**：

- 1.12–1.20：每次额外调用都会推进 `ticksExisted`，花的寿命/被动衰减也会加快；这是合理的，但要让玩家知道；
- 1.21.1：额外调用不推进 `gameTime`，只在“该 tick”成倍产出，输出是脉冲式；
- `tickFlower()` 里可能包含 `sync()`/`markDirty()`/粒子逻辑；倍率高了会产生大量同步/粒子；建议倍率上限 5，且只对产能花；
- 不要加速功能花（刷木/刷石/催熟等会失控）；
- 1.21.1 的 `tickFlower()` 在 `GeneratingFlowerBlockEntity` 是 public，但基类是 protected；用 `GeneratingFlowerBlockEntity` 类型调用即可。

**结论**：零 mixin，但性能和平衡风险最高，建议默认关闭、倍率上限 5。

### 5.8 盖亚信标 `gaia_beacon`

**目标**：单方块替代“信标 + 4 盖亚柱 + 竞技场”。

**为什么必须 mixin**：

- `spawn` 的第一个检查就是 `world.getBlockEntity(pos) instanceof BeaconBlockEntity`；
- 后面还有 `checkPylons`（4 个 `gaia_pylon`）和 `checkArena`；
- 1.21.1 还要求信标等级 > 0；
- 没有公开 API 可以只跳过其中一部分。

**推荐方案**：

1. 不做“假信标 BE”。假信标会带来光束、GUI、付款逻辑等副作用，而且仍然过不了柱/竞技场检查。
2. 用 mixin 注入 `spawn`（1.20 及以前）或 `validateArena`（1.21.1）：
   - 在 HEAD 检查 `pos` 是否是我们的 `gaia_beacon`，或者是我们的召唤符设置的标志；
   - 如果是，跳过信标/柱/竞技场检查，直接走原 `spawn` 的后续逻辑；
   - 或者 `@Inject(at = @At("HEAD"), cancellable = true)` 复制一小段 spawn 逻辑，但这样会复制私有字段，不推荐。
3. 更稳的做法：mixin `checkPylons`/`checkArena` 返回空列表，并在 `spawn` 的信标检查处放行我们的方块；这样原 `spawn` 的主体完全复用，Boss 属性/战利品/进度都不变。
4. 1.21.1 额外放行 `BeaconBlockEntityAccessor.botania_getLevels() <= 0` 的检查。

**风险**：

- 绕过竞技场后，盖亚的 AI/传送/刷怪可能不正常；必须在开阔地测试；
- 1.21.1 的 `GaiaFightConfiguration`/`updateGaiaFight()` 可能依赖信标位置/等级，需要实测；
- mixin 目标方法在 1.19/1.20/1.21.1 之间不同（`EntityDoppleganger` vs `GaiaGuardianEntity`，`spawn` vs `validateArena`），维护成本高；
- mixin 失败通常不是“软降级”，而是加载崩溃；如果要做软降级，必须 `require = 0` 并在运行时检查目标方法是否注入成功。

**结论**：高难度，二期最后做；与召唤符二选一。

### 5.9 盖亚召唤符 `gaia_charm`

**目标**：右键直接召唤盖亚，不需要信标结构。

**实现**：

- 与 5.8 共用同一个 mixin/helper；
- 物品右键时设置一个 `ThreadLocal<Boolean>` 或 `static` 标志，然后调用 `GaiaGuardianEntity.spawn(player, stack, level, pos, hard)`；
- mixin 看到标志后跳过信标/柱/竞技场检查；
- 召唤位置用玩家脚下/视线前方，找一个安全点；
- 消耗品可配置：一次性消耗、消耗泰拉钢/盖亚魂锭、或可复用带冷却；
- 困难模式：传 `hard=true`，并消耗 `gaia_ingot`；普通模式传 `hard=false`。

**风险**：

- 与 5.8 相同；
- 如果在狭窄空间召唤，盖亚可能卡墙；建议召唤前检查 5×5×5 空间，不满足就提示玩家；
- 不要复制 Boss 掉落表；让原 `spawn` 走完整流程。

**结论**：与信标二选一，二期做。

### 5.10 符文模板 `rune_template`

**目标**：用“模板 + 石头 + 魔力”直接产出对应符文，跳过祭坛配方/材料。

**设计难点**：

- 1.20.1 的符文是 16 个独立物品（`rune_water`、`rune_fire`…），1.21.1 是 `rune_of_water`…；1.12 是单个 `ModItems.rune` + metadata 0–15；
- 要让模板“可复用”，不能在普通符文祭坛配方里把模板消耗掉；`RunicAltarBlockEntity.onUsedByWand` 只对 `RuneItem` 做返还，不处理任意 remaining items；
- 所以“模板 + 石头 + 魔力”不能简单做成一个 runic altar 配方。

**可行方案**：

1. **16 个模板物品**（`rune_template_water`…）：每个模板固定对应一个符文；自定义配方类型/方块，匹配模板 + 活石 + 魔力，产出对应符文，模板不消耗（返回剩余物）。跨版本最直观，但物品数量多。
2. **单模板 + 组件/NBT**：
   - 1.20.1：NBT `rune` 字符串；
   - 1.21.1：Data Component `rune`（`ResourceLocation` 或 `Holder<Item>`）；
   - 自定义配方 serializer 根据模板组件决定输出；
   - 1.12：metadata 或 NBT。
3. **专用模板方块**：把模板放进方块，方块记录符文类型，消耗活石 + 魔力产出；模板可取出复用。实现量最大，但体验最好。

**建议**：

- v1 不做，或只做“16 个模板物品 + 自定义配方”；
- 默认关闭；
- 如果做单模板 + 组件，注意 1.20.1 的 `Ingredient` 不直接支持组件匹配，需要自定义 `Ingredient` 或自定义配方类型；
- 1.12 的 metadata 符文映射：`water, fire, earth, air, spring, summer, autumn, winter, mana, lust, gluttony, greed, sloth, wrath, envy, pride` 对应 meta 0–15。

**结论**：中等偏高难度，建议后置。

### 5.11 永续花肥 `everlasting_fertilizer`

**目标**：无限使用的 Botania 花肥。

**实现**：

- 复制 `FloralFertilizerItem.useOn` 的逻辑，但**不 shrink**；
- 1.20.1 使用 `BotaniaTags.Blocks.MYSTICAL_FLOWERS` 和 `SHIMMERING_MUSHROOMS`；
- 1.21.1 使用同名标签/新 ID；
- 1.16/1.18/1.19 对应旧标签；
- 1.12 对应 `ModItems.fertilizer` 的旧逻辑，可能需要单独实现或跳过；
- 默认开启；不影响核心进度。

**结论**：零 mixin，低风险，建议首发/QoL 做。

### 5.12 频道链接器 `channel_linker`

**目标**：给 beacon/anchor 配对频道。

**实现**：

- 物品带频道字符串：
  - 1.20.1：NBT `channel`;
  - 1.21.1：Data Component `channel`;
  - 1.12/1.16：NBT；
- 右键 beacon/anchor：设置该端点频道；
- 潜行右键：清除；
- 右键空气：循环/复制频道（可选）；
- 可选 GUI：不建议 MVP 做，跨版本网络包/菜单成本高。

**结论**：零 mixin，低风险。

---

## 6. 配方门控：如何做到“默认关闭”

这是方案里最容易被低估的部分。1.16+ 的配方是数据驱动的，配置项 `enableXxxRecipe = false` **不会**让已经加载的 JSON 配方消失。

### 6.1 方案 A：自定义 RecipeSerializer 运行时门控

- 自定义 recipe 类型/序列化器，`matches` 或 `getRecipeFor` 时检查配置；
- 配置关闭时返回 `Optional.empty()` 或 `matches=false`；
- JEI/REI 插件里也检查配置，关闭时隐藏；
- 优点：默认关闭真正生效；缺点：要为每个配方写 serializer，1.12 还要单独注册。

### 6.2 方案 B：可选数据包

- 主 jar 不包含这些配方；
- 提供一个可选数据包（或下载包），玩家/整合包作者启用后才加载；
- 优点：实现简单，符合“默认关闭”；缺点：玩家需要额外安装数据包，体验差。

### 6.3 方案 C：默认存在但“昂贵/高级”

- 配方始终可用，但材料非常贵（例如需要下界之星/盖亚魂锭）；
- 优点：零门控代码；缺点：不是真正的“默认关闭”，服务器治理弱。

**建议**：

- 盖亚之魂、泰拉钢短流程：用方案 A（自定义 serializer 门控）+ JEI 隐藏；
- 符文模板：用方案 A 或 B；
- 1.12：配方在代码里注册，直接用配置 `if` 包住即可，最简单。

---

## 7. 推荐工程结构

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

建议：

- 不为“多版本共用”强行抽一套抽象；Botania API 差异太大，按版本拆工程更稳。
- 每个版本内部再分 `common`/`forge`/`fabric`（如果做 Fabric）。
- 公共逻辑（频道算法、配置模型、注入速率计算）可以复制，不要跨版本反射。
- 不要 import Botania 内部类（`common.*`、`xplat.*`），只依赖 `api.*` 和必要的 capability 类。
- 必需的公开类：
  - 1.20.1：`vazkii.botania.api.mana.*`、`vazkii.botania.api.block_entity.*`、`vazkii.botania.api.BotaniaForgeCapabilities`（Forge）；
  - 1.21.1：`org.violetmoon.botania.api.mana.*`、`org.violetmoon.botania.api.block_entity.*`、`org.violetmoon.botania.api.neoforge.BotaniaNeoForgeCapabilities`（NeoForge）。
- 本体依赖：`infwhat [2.2.0,)`；Botania 依赖：`botania`；JEI/Jade 可选。
- 产物命名：`infwhat-botania-<mc>-<loader>-1.0.0.jar`。
- mod id：`infwhat_botania`。

---

## 8. 推荐实现顺序

### M1：1.20.1 Forge（首发）

1. 建工程，接入 `vazkii.botania:Botania:1.20.1-456-FORGE:api` + 运行时 full jar；
2. 跑通空附属启动（Botania + Infinity What + 附属）；
3. `mana_well`：`ManaReceiver` + 半径注魔 + 配置；
4. `mana_beacon` / `mana_anchor` / `channel_linker`：频道 SavedData + 守恒；
5. 两条配方（盖亚之魂、泰拉钢短流程）+ 自定义 serializer 门控 + JEI 隐藏；
6. `terrasteel_accelerator`：注魔版；
7. `rune_accelerator`：注魔 + `onUsedByWand` 自动触发（接受 60 tick 冷却）；
8. `everlasting_fertilizer`；
9. `floral_overclock`：默认关闭，倍率 5，只加速产能花；
10. 测试：无复制、断源停止、区块卸载、专用服务器默认关闭。

### M2：1.21.1 NeoForge

1. 本地构建 `1.21.1-porting` 分支，拿到 jar；
2. 按第 4 节的 ID/数据差异逐项改；
3. `ManaReceiver.LOOKUP` 注册；
4. 配方目录 `recipe/`、JSON `"id"`、`c:` 标签；
5. `terra_plate` → `terrestrial_agglomeration_plate`；
6. `life_essence` → `gaia_spirit`；
7. 跑通同样的冒烟测试。

### M3：加速器与 QoL

- `rune_accelerator` 真加速（可选 mixin）；
- `rune_template`；
- `gaia_beacon` / `gaia_charm`（mixin，最后做）。

### M4：老版本

- 1.19.2 / 1.18.2：结构接近 1.20，优先；
- 1.16.5：去掉 capability，改直接 `instanceof`；
- 1.12.2：`SubTile`、`recieveMana`、metadata、无 Maven，最后做。

---

## 9. 测试/冒烟清单

### 9.1 魔力之井

- [ ] 相邻普通池能从 0 充到 1,000,000；
- [ ] 稀释池只充到 10,000；
- [ ] 创造池不被注入（已满）；
- [ ] 符文祭坛有配方时被注满，无配方时不被注入；
- [ ] 泰拉板有配方时被注满，无配方时不被注入；
- [ ] 半径内多个目标按预期分配，不出现“目标越多总输出越高”；
- [ ] 关闭配置后停止注魔；
- [ ] 专用服务器默认关闭；
- [ ] 维度黑名单生效。

### 9.2 信标/锚点

- [ ] 同频道信标→锚点可传输；
- [ ] 断源后锚点停止；
- [ ] 源不足时降额，不复制；
- [ ] 区块卸载后不传输，重新加载后恢复；
- [ ] 跨维度默认关闭，开启后可用；
- [ ] 端点上限/频道速率上限生效；
- [ ] 创造池抽取行为符合配置。

### 9.3 配方

- [ ] 默认关闭时 JEI 不显示；
- [ ] 开启后可合成/可注魔；
- [ ] 数据包可覆盖/移除；
- [ ] 1.21.1 的 `recipe/` 目录和 `"id"` 格式正确；
- [ ] 1.12 的 metadata 配方正确（如果做）。

### 9.4 加速器

- [ ] 1x 与原版一致；
- [ ] 倍率生效；
- [ ] 符文祭坛：有活石才产出，无活石不产出；
- [ ] 符文祭坛：60 tick 冷却仍生效（注魔版）；
- [ ] 泰拉板：500k 魔力一 tick 填满并产出；
- [ ] 产能花：只加速产能花，不加速功能花；
- [ ] 产能花：燃料/寿命消耗同步加快；
- [ ] 1.21.1 产能花：脉冲输出但平均倍率正确；
- [ ] 性能：半径 3、倍率 5、20 朵花不卡顿。

### 9.5 盖亚

- [ ] 普通/困难模式都能召唤；
- [ ] 不改变 Boss 血量/护甲/掉落；
- [ ] 狭窄空间有提示/安全位置；
- [ ] 1.21.1 的 `GaiaFightConfiguration` 不报错；
- [ ] 与信标结构同时存在时不冲突。

### 9.6 兼容性

- [ ] 未安装 Botania：附属不加载/不注册/不报错（如果做软依赖）；
- [ ] 未安装本体：附属不加载（硬依赖）；
- [ ] JEI/Jade 缺失时不崩；
- [ ] 与 Botania 自己的发射器/火花/池子共存不复制；
- [ ] 与其它附属（如有）不抢 capability。

---

## 10. 风险与缓解

| 风险 | 影响 | 缓解 |
|---|---|---|
| 无限魔力跳过花田经济 | 平衡崩坏 | 默认限速、专用服务器默认关闭、维度黑名单 |
| 无线复制 | 经济崩坏 | 单频道账本、先扣后发、断源停止、不两端缓存 |
| 符文祭坛 60 tick 冷却 | “20x”名不副实 | v1 只做注魔版；真加速用 mixin 且默认关 |
| 产能花加速性能 | 粒子/同步/实体爆炸 | 只加速产能花、倍率上限 5、半径 3、默认关 |
| 盖亚 mixin | 加载崩溃/竞技场 AI 异常 | 窄注入、`require=0`、运行时检查、最后做 |
| 配方默认关闭 | 配置不生效 | 自定义 serializer 门控 + JEI 隐藏，或可选数据包 |
| 1.21.1 无 Maven | 构建不稳定 | 本地构建并锁 jar；确认 porting 分支状态 |
| 1.21.1 ID 重命名 | 数据包/代码全错 | 用映射表，不硬编码 1.20 ID |
| 1.21.1 网络语义变化 | 服务端抛异常 | 不 fire POOL；用 `ManaReceiver.LOOKUP` |
| 1.16 无 capability | 接收端找不到 | 直接 `implements IManaReceiver`，不要注册 capability |
| 1.12 `recieveMana` 拼写 | 方法不被调用 | 按版本实现，不共用源码 |
| `isFull` 语义差异 | 注魔被错误跳过 | 用 `isFull()`，不要用 `canReceiveManaFromBursts()` 做直接注魔门控 |
| 创造池无限抽取 | 信标白嫖 | 可配置黑名单/限速 |
| mixin 失败不是软降级 | 启动崩溃 | `require=0` + 运行时检查，或干脆不做 |

---

## 11. 关键源码索引

### 11.1 1.20.1

- `Xplat/src/main/java/vazkii/botania/api/mana/ManaReceiver.java`
- `.../api/mana/ManaPool.java`
- `.../api/mana/ManaCollector.java`
- `.../api/internal/ManaNetwork.java`
- `.../common/handler/ManaNetworkHandler.java`
- `.../common/block/block_entity/mana/ManaPoolBlockEntity.java`
- `.../common/block/block_entity/RunicAltarBlockEntity.java`
- `.../common/block/block_entity/TerrestrialAgglomerationPlateBlockEntity.java`
- `.../common/entity/GaiaGuardianEntity.java`
- `.../common/item/material/ManaResourceItem.java`
- `.../api/block_entity/GeneratingFlowerBlockEntity.java`
- `.../api/block_entity/FunctionalFlowerBlockEntity.java`
- `.../api/block_entity/BindableSpecialFlowerBlockEntity.java`
- `Forge/src/main/java/vazkii/botania/api/BotaniaForgeCapabilities.java`
- `Forge/src/main/java/vazkii/botania/forge/ForgeCommonInitializer.java`
- `Xplat/src/generated/resources/data/botania/recipes/terra_plate/terrasteel_ingot.json`
- `.../recipes/runic_altar/water.json`

### 11.2 1.21.1

- `Xplat/src/main/java/org/violetmoon/botania/api/mana/ManaReceiver.java`
- `.../api/mana/ManaPool.java`
- `.../api/mana/ManaCollector.java`
- `.../api/internal/ManaNetwork.java`
- `.../common/handler/ManaNetworkHandler.java`
- `.../common/block/block_entity/mana/ManaPoolBlockEntity.java`
- `.../common/block/block_entity/RunicAltarBlockEntity.java`
- `.../common/block/block_entity/TerrestrialAgglomerationPlateBlockEntity.java`
- `.../common/entity/GaiaGuardianEntity.java`
- `.../api/block_entity/GeneratingFlowerBlockEntity.java`
- `.../api/block_entity/FunctionalFlowerBlockEntity.java`
- `.../api/block_entity/BindableSpecialFlowerBlockEntity.java`
- `.../common/capabilities/BlockCapabilities.java`
- `NeoForge/src/main/java/org/violetmoon/botania/api/neoforge/BotaniaNeoForgeCapabilities.java`
- `Xplat/src/generated/resources/data/botania/recipe/terrestrial_agglomeration_plate/terrasteel_ingot.json`
- `.../recipe/runic_altar/rune_of_water.json`

### 11.3 老版本

- 1.12：`src/main/java/vazkii/botania/api/mana/IManaReceiver.java`、`.../IManaPool.java`、`.../api/subtile/SubTileGenerating.java`、`.../SubTileFunctional.java`、`.../common/block/tile/TileRuneAltar.java`、`.../TileTerraPlate.java`、`.../common/entity/EntityDoppleganger.java`
- 1.16：`src/main/java/vazkii/botania/api/mana/IManaReceiver.java`、`.../api/subtile/TileEntityGeneratingFlower.java`、`.../common/block/tile/TileRuneAltar.java`、`.../TileTerraPlate.java`、`.../common/entity/EntityDoppleganger.java`
- 1.18：`Xplat/src/main/java/vazkii/botania/api/mana/IManaReceiver.java`、`.../api/subtile/TileEntityGeneratingFlower.java`、`.../common/block/tile/TileRuneAltar.java`、`.../TileTerraPlate.java`、`.../common/entity/EntityDoppleganger.java`
- 1.19：`Xplat/src/main/java/vazkii/botania/api/mana/ManaReceiver.java`、`.../api/block_entity/GeneratingFlowerBlockEntity.java`、`.../common/block/block_entity/RunicAltarBlockEntity.java`、`.../TerrestrialAgglomerationPlateBlockEntity.java`、`.../common/entity/GaiaGuardianEntity.java`

---

## 12. 最终建议

1. **先做 1.20.1 Forge**，把魔力之井 + 无线信标/锚点 + 两条配方跑通；这一套零 mixin，风险最低。
2. **1.21.1 单独工程**，按第 4 节映射表逐项改；不要试图共用 1.20 源码。先解决 Botania 1.21.1 依赖来源，再谈功能。
3. **加速器先做注魔版**：泰拉板加速器几乎零成本；符文祭坛加速器只去掉魔力等待，接受 60 tick 冷却；产能花加速器默认关、倍率 5。
4. **盖亚信标/召唤符最后做**，且只做一个；这是唯一必须 mixin 的功能，失败会影响启动。
5. **配方默认关闭要用自定义 serializer/数据包门控**，不要只写配置项。
6. **不要把 1.20 的 ID 写死到 1.21.1**：`terra_plate`、`rune_water`、`life_essence`、`creative_pool` 全都改了。
7. **1.21.1 不要碰 `ManaNetwork` 的 POOL**：服务端会抛异常；用 `ManaReceiver.LOOKUP`。

---

## 13. 备注

- 本报告只做研究，没有修改任何 Botania 源码，也没有创建附属工程代码。
- 源码研究副本在 `d:\JavaYY\InfWh Transplant\local\references\botania\botania-src\`，已在工作区 `local/` 下，不会被提交。
- 所有“行号/字段名”以报告撰写时的源码分支为准；开工时如果 Botania 发布了新 build，需重新核对 `ManaReceiver`/`ManaPool`/`GaiaGuardianEntity` 的签名。
- 1.21.1 的 `1.21.1-porting` 分支仍在变动，报告中的 1.21.1 结论按当前快照成立；正式开工前必须再确认一次依赖 jar 和 API。




