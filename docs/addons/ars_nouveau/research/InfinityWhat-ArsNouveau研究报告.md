# Infinity What × Ars Nouveau（新生魔艺）研究报告（实现层）

> 日期：2026-11-18
> 状态：源码研究完成，未改动 Ars Nouveau 源码，也未开始附属工程
> 用途：后续开工 `Infinity What:Ars Nouveau Addition` 时的实现索引、踩坑清单和版本决策依据
> 对应方案：[InfinityWhat-ArsNouveau附属方案.md](../design/InfinityWhat-ArsNouveau附属方案.md)

---

## 0. 结论先行

### 0.1 版本优先级

| 优先级 | 版本 | 理由 |
|---|---|---|
| 1 | **1.20.1 Forge** | 当前主线，Maven 有 `ars_nouveau-1.20.1:4.12.7.264`，Source/仪式/炮塔/使魔 API 齐全，最适合首发 |
| 2 | **1.21.1 NeoForge** | Maven 有 `ars_nouveau-1.21.1:5.13.5.1445`，Java 21、NeoForge capability；但 `ISourceTile`、capability 返回值、NBT/数据格式都有改动 |
| 3 | 1.19.2 Forge | Maven 有 `ars_nouveau-1.19.2:3.23.0.5`，与 1.20 接近，SourceManager 已存在；移植成本中等 |
| 4 | 1.18.2 Forge | Maven 有 `ars_nouveau-1.18.2:2.9.0.280`，有 Source/仪式/炮塔/使魔，但 `SourceUtil` 只认 `SourceJarTile`，没有 `SourceManager` |
| 5 | 1.16.5 | **不建议做**：`1.16` 分支仍是早期 0.0.1 结构，只有 `IMana`/`IManaBlock`，没有 Source、仪式、炮塔、使魔；`build.gradle` 甚至是 1.14.4 模板 |

> 方案里的“1.19.2 / 1.20.4”需要修正：Ars Nouveau 没有 1.20.4 分支；实际可做的是 1.18.2 / 1.19.2 / 1.20.1 / 1.21.1。1.16.5 只能做“附魔装置加速器”这类极少数功能，不值得单独维护。

### 0.2 关键结论

1. **Source 系统是 1.18 才引入的**。1.16 还是 Mana/`IManaBlock` 时代，方案里的魔源之泉、信标、锚点、仪式火盆、炮塔核心、使魔契约在 1.16 都不成立。**1.16 直接跳过**。
2. **`SourceUtil` 全程硬编码 `instanceof SourceJarTile`**。这是整个附属最重要的落点：想让 Ars 的机器“看见”你的魔源，最稳的做法是 **让自己的方块实体继承 `SourceJarTile`**，而不是只实现 `ISourceTile`。
   - 1.18.2 没有 `SourceManager`，只能靠 `SourceJarTile`；
   - 1.19.2/1.20.1/1.21.1 虽然有 `SourceManager` + `ISpecialSourceProvider`，但继承 `SourceJarTile` 仍是跨版本最省事的方案。
3. **魔源之泉可以做成“无限 `SourceJarTile`”**：
   - 1.18–1.20：继承 `SourceJarTile`，`getSource()` 恒返回 `getMaxSource()`，`removeSource()` 不真正扣量；或者直接继承 `CreativeSourceJarTile`；
   - 1.21.1：`ISourceTile` 新增 `addSource(int, boolean)`/`removeSource(int, boolean)` 模拟方法，`SourceUtil.takeSourceMultiple` 会用 `removeSource` 的返回值计算实际抽取量；无限源要同时实现“非模拟返回新值、模拟返回可抽量”，否则会被判定为抽不到。
4. **仪式加速不像 Botania 那样简单**。`RitualBrazierTile.tick()` 每 game tick 只调用一次 `ritual.tryTick(...)`；而绝大多数仪式在自己的 `tick()` 里用 `world.getGameTime() % N == 0` 做门控。
   - 额外调用 `tryTick`/`tick` **不会推进 `gameTime`**，所以对 `% 20`、`% 60`、`% 200` 门控的仪式**不会加速**；
   - 只有少数“每 tick 都推进”的仪式会受益；
   - 真正的全局倍率必须逐仪式 mixin 门控，或改 `Level.getGameTime()`（不推荐）。
5. **强化火盆可以零 mixin 实现“免魔源/免材料”和“部分仪式加速”**：继承 `RitualBrazierTile`/`RitualBrazierBlock`，覆盖 `tick()`/`takeSource()`/`tryBurnStack()`；但“速度倍率”要接受 `gameTime` 门控的限制，建议只对白名单仪式生效，或把这项功能降级为“免魔源/免材料 + 部分加速”。
6. **附魔装置/灌注室加速器可以零 mixin**：两者的 `tick()` 都是 public，外部方块可以每 tick 多调用几次。
   - 附魔装置：`counter` 每 tick +1，到 210 完成；多调用 `tick()` 就是加速。
   - 灌注室：`craftTicks` 每 tick -1，源足够时完成；多调用 `tick()` 加速，配合 `source_well` 供源即可。
7. **炮塔核心是唯一必须 mixin 的“安装型”功能**：炮塔的源消耗硬编码在 `BasicSpellTurret.shootSpell`（1.18–1.20）或 `BasicSpellTurretTile.shootSpell`（1.21.1），没有公开的升级槽/免源钩子。零 mixin 的替代方案是“在炮塔旁边放一个无限源方块”，让 `SourceUtil` 总能抽到源；但这不是“安装进炮塔”。
8. **全知法书、使魔契约、无限魔力之环可以零 mixin**：`IPlayerCap`、`IManaCap`、`FamiliarRegistry` 都是公开 API。
9. **荒野战利品护符在 1.19+ 基本没有意义**：
   - 1.18.2 的 Wilden Hunter/Guardian/Stalker 掉落是 `set_count 0–1`，确实随机；
   - 1.19.2/1.20.1/1.21.1 已经改成 `set_count 1`，**必掉 1 个**；
   - Wilden Chimera 的 `wilden_tribute` 在死亡时 `spawnAtLocation`，也是必掉；
   - 所以护符只能改成“额外 +1 / 提高数量 / 额外稀有掉落”，或者删掉这项。
10. **1.21.1 的 API 变动比 1.20→1.21 的常规变动更大**：
    - `ISourceTile` 去掉 `setMaxSource`，新增 `canProvideSource`、`addSource(int, boolean)`、`removeSource(int, boolean)`；
    - `AbstractSourceMachine` 改用 `SourceStorage`；
    - `SourceUtil` 新增 `takeSourceMultiple`，并特殊处理 `CreativeSourceJarTile`；
    - `RitualBrazierTile` 增加 `sourceBackoff`，仪式源消耗改为 `takeSourceMultipleWithParticles`；
    - `CapabilityRegistry.getMana/getPlayerDataCap` 从 `LazyOptional` 改为直接返回/nullable；
    - `AbstractRitual.write/read` 带 `HolderLookup.Provider`；
    - 数据包目录 `recipes/` → `recipe/`（与 1.21 原版一致）。

### 0.3 功能可行性总表

| # | 功能 | 1.20.1 实现落点 | 需要 mixin？ | 难度 | 建议 |
|---|---|---|---|---|---|
| 1 | 魔源之泉 `source_well` | 继承 `SourceJarTile`/`CreativeSourceJarTile`，无限源 | 否 | 低 | MVP 首发 |
| 2 | 魔源信标 `source_beacon` | 继承 `SourceJarTile`，频道缓冲 + 从邻近源抽取 | 否 | 中 | MVP 首发 |
| 3 | 魔源锚点 `source_anchor` | 继承 `SourceJarTile`，频道缓冲，机器自动来抽 | 否 | 中 | MVP 首发 |
| 4 | 全知法书 `omniscient_spellbook` | `GlyphRegistry` + `IPlayerCap.setKnownGlyphs` | 否 | 低 | MVP 首发（默认关） |
| 5 | 强化仪式火盆 `better_ritual_brazier` | 继承 `RitualBrazierTile`，覆盖 tick/takeSource/tryBurnStack | 否（速度受限） | 中高 | MVP，但建议缩小速度承诺 |
| 6 | 火盆升级 `ritual_brazier_upgrade` | 复制原火盆 NBT，替换方块 | 否 | 中 | MVP |
| 7 | 外置仪式加速器 `ritual_accelerator` | 找火盆，额外调用 `tick()`/`tryTick()` | 否（速度受限） | 中 | MVP，与 5 共用限制 |
| 8 | 附魔装置加速器 `enchanting_accelerator` | 额外调用 `EnchantingApparatusTile.tick()` | 否 | 低 | 二期 |
| 9 | 灌注室加速器 `imbuement_accelerator` | 额外调用 `ImbuementTile.tick()` + 供源 | 否 | 低 | 二期 |
| 10 | 炮塔核心 `turret_core` | 精确安装需 mixin；替代方案是邻近无限源 | **是**（精确安装） | 高 | 二期，建议先做邻近源方案 |
| 11 | 使魔契约 `familiar_pact` | `IPlayerCap.unlockFamiliar` + `FamiliarData.getEntity` | 否 | 低 | 二期 |
| 12 | 无限魔力之环 `mana_ring` | `IManaCap.addMana/setMana` | 否 | 低 | QoL |
| 13 | 荒野战利品护符 `wilden_trophy` | `LivingDropsEvent` 额外掉落 | 否 | 低 | QoL，建议改设计 |

---

## 1. 研究范围与方法

### 1.1 已下载的源码分支

源码在被 `.gitignore` 忽略的 `local/` 下，不会被提交：

| 分支 | 本地路径 | MC | 有效内容 |
|---|---|---|---|
| `1.16` | `local/references/ars_nouveau/ars-src/1.16` | 1.16.x | 早期 0.0.1；只有 Mana/附魔装置等，**不建议做** |
| `1.18.x` | `local/references/ars_nouveau/ars-src/1.18.x` | 1.18.2 | Source/仪式/炮塔/使魔，`SourceUtil` 只认 `SourceJarTile` |
| `1.19.x` | `local/references/ars_nouveau/ars-src/1.19.x` | 1.19.2 | Source + `SourceManager`，与 1.20 接近 |
| `1.20` | `local/references/ars_nouveau/ars-src/1.20` | 1.20.1 | 主线，API 最完整 |
| `1.21.x` | `local/references/ars_nouveau/ars-src/1.21.x` | 1.21.x | NeoForge，分支源码版本 5.1.0，**比 Maven 5.13.5 旧** |
| `1.21.1 Maven sources` | `local/references/ars_nouveau/ars-src/1.21.1-maven-sources` | 1.21.1 | 从 Maven `5.13.5.1445-sources.jar` 解出，**实现时以此为准** |

### 1.2 重点阅读的文件

以 1.20 为例（1.18/1.19/1.21 已对照）：

| 主题 | 文件 |
|---|---|
| Source 接口 | `api/source/ISourceTile.java`、`ISpecialSourceProvider.java`、`SourceProvider.java` |
| Source 管理 | `api/source/SourceManager.java`、`api/util/SourceUtil.java` |
| Source 容器 | `api/source/AbstractSourceMachine.java`、`common/block/tile/SourceJarTile.java`、`CreativeSourceJarTile.java` |
| 仪式火盆 | `common/block/tile/RitualBrazierTile.java`、`common/block/RitualBrazierBlock.java` |
| 仪式基类 | `api/ritual/AbstractRitual.java`、`RitualContext.java` |
| 附魔装置 | `common/block/tile/EnchantingApparatusTile.java` |
| 灌注室 | `common/block/tile/ImbuementTile.java` |
| 炮塔 | `common/block/BasicSpellTurret.java`、`common/block/tile/BasicSpellTurretTile.java` |
| 法术/知识 | `api/registry/GlyphRegistry.java`（1.20/1.21）、`common/capability/IPlayerCap.java` |
| 玩家魔力 | `api/mana/IManaCap.java`、`api/util/ManaUtil.java`、`setup/registry/CapabilityRegistry.java` |
| 使魔 | `api/familiar/*`、`api/registry/FamiliarRegistry.java`、`common/capability/FamiliarData.java` |
| 荒野掉落 | `common/entity/Wilden*.java`、`data/ars_nouveau/loot_tables/entities/wilden_*.json` |

### 1.3 版本与构建

| MC | 加载器 | Ars 发布版 | Forge / NeoForge | Java | 构建 |
|---|---|---|---|---|---|
| 1.18.2 | Forge | `2.9.0.280` | Forge 40.1.84 | 17 | ForgeGradle 5.1.+ |
| 1.19.2 | Forge | `3.23.0.5` | Forge 43.2.8 | 17 | ForgeGradle 5.1.+ |
| 1.20.1 | Forge | `4.12.7.264` | Forge 47.1.64 | 17 | NeoGradle 6.0.+（`net.neoforged.gradle`） |
| 1.21.1 | NeoForge | `5.13.5.1445` | NeoForge 21.1.13 | 21 | MDG userdev 7.0.145 |
| 1.16.5 | Forge | 分支 0.0.1（不建议） | build.gradle 写的是 1.14.4-28.2.0 | 8 | ForgeGradle 3.+ |

Maven 仓库：`https://maven.blamejared.com`。
Forge 依赖写法（README 原文）：

```gradle
implementation fg.deobf("com.hollingsworth.ars_nouveau:ars_nouveau-1.20.1:4.12.7.264")
```

1.21.1 NeoForge 用 MDG 时不要 `fg.deobf`：

```gradle
implementation "com.hollingsworth.ars_nouveau:ars_nouveau-1.21.1:5.13.5.1445"
```

Ars 还依赖 GeckoLib、Curios、Patchouli、Caelus、TerraBlender 等；构建时需要加对应 Maven（GeckoLib Cloudsmith、Illusive Soulworks、BlameJared、CurseMaven 等）。

---

## 2. Source 系统（1.18+）

### 2.1 `ISourceTile` 演进

| 版本 | 方法 |
|---|---|
| 1.18.2 | `getTransferRate()`、`canAcceptSource()`、`getSource()`、`getMaxSource()`、`setMaxSource(int)`、`setSource(int)`、`addSource(int)`、`removeSource(int)` |
| 1.19.2 | 同 1.18 |
| 1.20.1 | 同 1.18 |
| 1.21.1 | 去掉 `setMaxSource`；增加 `canProvideSource()`、`addSource(int, boolean simulate)`、`removeSource(int, boolean simulate)`；非模拟 `addSource`/`removeSource` 仍在 |

1.21.1 的 `addSource(int, boolean)` / `removeSource(int, boolean)` 默认实现会直接调用非模拟版本（官方 TODO 说明这是兼容旧附属的临时方案），所以自定义方块**必须覆盖模拟版本**，否则模拟会真的改数值。

### 2.2 `AbstractSourceMachine` / `SourceJarTile`

- 1.18–1.20：`AbstractSourceMachine` 内部直接存 `source`/`maxSource` 字段；`SourceJarTile.getMaxSource() = 10000`，`getTransferRate() = getMaxSource()`。
- 1.21.1：`AbstractSourceMachine` 改用 `SourceStorage`；`SourceJarTile.createDefaultStorage()` 返回 `new SourceStorage(10000, 10000)`；`CreativeSourceJarTile` 返回一个“接收/抽取都直接返回请求量、`getSource()` 恒 1000000”的 `SourceStorage`。
- `CreativeSourceJarTile` 在所有版本都是“无限源”语义，但 1.21.1 的 `SourceUtil.takeSourceMultiple` 会 **特殊识别 `CreativeSourceJarTile`**，直接返回它，不扣量。

**实现层影响：**

- 如果 `source_well` 继承 `SourceJarTile` 并覆盖 `getSource()` 恒为 `getMaxSource()`，1.20 的 `SourceUtil.takeSource` 会正常抽到；1.21.1 的 `takeSourceMultiple` 依赖 `removeSource` 返回值，需要额外覆盖。
- 如果直接继承 `CreativeSourceJarTile`，1.21.1 会被特殊识别，最省事；但它的构造器/方块类型是创造源罐，需要用自定义 BE 类型时要注意父类构造。
- `SourceJarTile` 是 `common.block.tile` 下的具体类，不是 `api` 包；跨版本继承它有一定“内部类”风险，但它是 Ars 自己所有 Source 容器的基类，稳定性比反射/mixin 高。

### 2.3 `SourceUtil` / `SourceManager`

| 版本 | 发现方式 |
|---|---|
| 1.18.2 | `SourceUtil` 只扫描 `SourceJarTile`；没有 `SourceManager`；没有 `takeSourceMultiple` |
| 1.19.2/1.20.1 | `SourceUtil` 先扫描 `SourceJarTile`，再合并 `SourceManager` 的 `ISpecialSourceProvider`；`takeSource` 单源 |
| 1.21.1 | 同上，但 `takeSource` 已标记 deprecated，主流程用 `takeSourceMultiple`；支持从多个源凑够数量；`CreativeSourceJarTile` 特殊处理 |

1.21.1 的 `takeSourceMultiple` 关键逻辑：

```java
int initial = sourceTile.getSource();
int available = Math.min(needed, initial);
int after = sourceTile.removeSource(available);
if (initial > after) {
    int extracted = initial - after;
    needed -= extracted;
    takenFrom.put(provider, extracted);
}
```

也就是说：**非模拟 `removeSource(amount)` 必须返回“扣除后的剩余量”**，`initial - after` 才是实际抽取量。`AbstractSourceMachine` 正是这么实现的。自定义源方块要遵守这个约定。

### 2.4 推荐落点：所有 Source 端点继承 `SourceJarTile`

**魔源之泉 `source_well`：**

- 继承 `SourceJarTile`（或 `CreativeSourceJarTile`）；
- `getSource()` 返回 `getMaxSource()`（无限）；
- `getMaxSource()` 返回配置值（默认 10,000）；
- `getTransferRate()` 返回配置速率（默认 100）；
- `canAcceptSource()` 返回 false（它只出，不进）；
- 1.20 及以前：`removeSource(n)` 返回 `Math.max(0, getMaxSource() - n)`（不真正扣量，但让调用方认为扣了）；
- 1.21.1：同时覆盖 `removeSource(n)` 返回“扣除后的剩余量”、`removeSource(n, true)` 返回 `n`（可抽量）、`addSource(n, true)` 返回 0；
- 覆盖 `updateBlock()`，避免 `SourceJar.fill` 方块状态不存在时出错（`SourceJarTile.updateBlock` 已经用 `state.hasProperty(SourceJar.fill)` 保护，一般不用改）。

**魔源信标/锚点：**

- 同样继承 `SourceJarTile`，但 `getSource()`/`addSource`/`removeSource` 改为读写频道缓冲（SavedData）；
- `getMaxSource()` 返回频道缓冲上限；
- `canAcceptSource()` 返回缓冲未满；
- `getTransferRate()` 返回频道速率；
- 1.21.1 同样要实现模拟方法；
- 这样 Ars 的 `SourceUtil` 会自然把锚点当“可抽的源罐”，把信标当“可接收的源罐”，机器不需要任何特殊适配。

**注意：**

- 信标/锚点也是 `SourceJarTile`，会被附近的 `SourceUtil` 扫描到；如果信标要主动从邻近源抽取，要自己扫描并排除自身，避免“自己抽自己”。
- 频道缓冲建议用 `SavedData` 存，不存 BE 引用；跨维度默认关闭，开启时频道键带 `ResourceKey<Level>`。
- 1.18 没有 `SourceManager`，所以 1.18 必须继承 `SourceJarTile`；1.19+ 也可以只实现 `ISourceTile` 并注册 `SourceManager`，但跨版本统一用继承更省事。

---

## 3. 仪式系统

### 3.1 `RitualBrazierTile` 的 tick 流程

以 1.20 为例：

```java
if (ritual != null) {
    if (ritual.getContext().isDone) { ... 结束 ... }
    if (!ritual.isRunning() && !level.isClientSide && level.getGameTime() % 5 == 0) {
        // 烧附近物品，供仪式消费
    }
    if (ritual.consumesSource() && ritual.needsSourceNow()) {
        int cost = ritual.getSourceCost();
        if (SourceUtil.takeSourceWithParticles(getBlockPos(), getLevel(), 6, cost) != null) {
            ritual.setNeedsSource(false);
        } else {
            return;
        }
    }
    ritual.tryTick(this);
}
```

关键点：

- 每 game tick 最多 `ritual.tryTick(this)` 一次；
- 源不够时直接 `return`，不推进仪式；
- 物品燃烧仅在 `!ritual.isRunning()` 时尝试；
- 仪式完成后 `ritual = null`，方块 LIT 熄灭；
- 1.21.1 增加 `sourceBackoff`：抽不到源时退避 20 tick，并用 `takeSourceMultipleWithParticles` 从多个源凑；
- 1.18 的 `AbstractRitual.tryTick()` 无参数；1.19+ 是 `tryTick(RitualBrazierTile)`。

### 3.2 `AbstractRitual`

- `tryTick(...)` 是 public，检查 `isStarted`/`isDone` 后调用 `protected abstract void tick()`；
- `getContext()` 含 `progress`、`isDone`、`isStarted`、`needsSourceToRun`、`consumedItems`；
- `incrementProgress()` / `getProgress()` public；
- `getSourceCost()`/`consumesSource()`/`needsSourceNow()` public；
- `takeSourceNow()` 会 `setNeedsSource(true)` 然后 `tile.takeSource()`；
- `onItemConsumed(ItemStack)`：1.20/1.21.1 是 `consumedItems.add(stack.split(1))`，1.18 是 `consumedItems.add(stack.copy()); stack.shrink(1)`；两者都会消耗传入的 stack；
- 1.21.1 的 `write/read` 带 `HolderLookup.Provider`。

### 3.3 仪式的时间门控（核心问题）

绝大多数仪式在自己的 `tick()` 里用 `gameTime % N` 做门控，例如：

| 仪式 | 门控 |
|---|---|
| `RitualBinding` | `world.getGameTime() % 20 == 0`，进度 +1，3 次完成 |
| `RitualAwakening` | `world.getGameTime() % 20 == 0` |
| `RitualWildenSummoning` | `% 20` 进度 +1，`% 60` 执行 |
| `RitualAnimalSummoning` | `% 60` |
| `RitualHarvest` | `% 200` |
| `RitualOvergrowth` | `% 200` |
| `RitualHealing` | `% 100` |
| `RitualDig` / `RitualScrying` / `RitualWarp` / `RitualPillagerRaid` | `% 20` |
| `RitualSunrise` / `RitualMoonfall` | 部分每 tick，部分 `% 20` |

**结论：**

- 在同一个 game tick 里多次调用 `tryTick`/`tick`，`gameTime` 不变，所有 `% N` 门控仍然只在原 tick 通过；
- 对 `% 20` 的仪式，额外调用只会让“该 tick 的逻辑”重复执行（可能重复粒子/音效/进度 +1），不会把 20 tick 压缩成 1 tick；
- 对“每 tick 都推进”的仪式，额外调用才会真正加速；
- 真正的全局速度倍率必须改每个仪式的门控（逐仪式 mixin），或者改 `Level.getGameTime()`（会污染整个世界，不推荐）。

### 3.4 强化仪式火盆 `better_ritual_brazier`

**可行部分（零 mixin）：**

- 继承 `RitualBrazierTile`（1.18/1.19/1.20/1.21.1 类名一致），传入自己的 BE 类型；
- 继承 `RitualBrazierBlock`，覆盖 `newBlockEntity` 返回自己的 BE；
- 保留原火盆的 `ritual`、`color`、`isDecorative`、`isOff`、`relayPos` 字段和 NBT；
- 覆盖 `tryBurnStack(ItemStack)`：
  - 免费材料：调用 `ritual.onItemConsumed(stack.copy())`，不消耗原物品；
  - 正常模式：调用 `super.tryBurnStack(stack)`。
- 覆盖 `takeSource()`：
  - 免费源：直接 `ritual.setNeedsSource(false); return true;`（不扣源）；
  - 正常模式：`return super.takeSource();`。
- 覆盖 `tick()`：
  - 正常调用一次 `super.tick()`；
  - 如果要加速，再调用 `super.tick()` 或 `ritual.tryTick(this)` `multiplier - 1` 次；
  - 每多调用一次都要重新检查 `ritual != null && ritual.isRunning()`；
  - 免费源/材料要在覆盖的 `tick()` 里处理，否则父类内联的 `SourceUtil` 路径仍会扣源。

**限制：**

- 由于 3.3 的 `gameTime` 门控，倍率对多数仪式**不是线性加速**；
- 建议只对“每 tick 推进”的仪式生效，或者提供白名单；
- 高倍率会重复粒子/音效/进度检查，可能造成卡顿或重复结算；
- 真实 100x 需要逐仪式 mixin，不建议在 v1 承诺。

**升级/转换：**

- `RitualBrazierTile` 没有“已存 Source”字段；Source 在附近的罐子/中继里，不在火盆里。方案里的“已存 Source”需要修正为“已存仪式上下文/已消耗物品/中继位置/颜色”。
- 右键原火盆时：
  1. 读取原 BE 的完整 NBT（`saveWithoutMetadata` 或 `saveAdditional`）；
  2. 替换方块为强化火盆（保留 `LIT` 等方块状态）；
  3. 让新 BE 读取同一份 NBT；
  4. 不要让旧 BE 的 `setRemoved` 触发额外逻辑（`RitualBrazierTile` 没有额外清理，问题不大）。
- 1.21.1 的 `save/load` 带 `HolderLookup.Provider`，复制 NBT 时要用对应重载。

### 3.5 外置仪式加速器 `ritual_accelerator`

- 方块放在火盆半径 3 内；
- 找到 `RitualBrazierTile`，每 tick 额外调用 `brazier.tick()` `multiplier - 1` 次；
- 与强化火盆的倍率乘算，但要有服务器总上限；
- 同样受 3.3 的 `gameTime` 门控限制；
- 额外调用 `tick()` 会重复源检查/物品检查/粒子，建议用 `ritual.tryTick(brazier)` 并手动检查 `needsSourceNow()`，或只在 `brazier.ritual != null && brazier.ritual.isRunning()` 时调用；
- 零 mixin，但效果有限。

---

## 4. 附魔装置 / 灌注室 / 炮塔

### 4.1 附魔装置 `EnchantingApparatusTile`

1.20 关键逻辑：

```java
if (isCrafting) {
    if (this.getRecipe(stack, null) == null) { isCrafting = false; setChanged(); }
    counter += 1;
}
if (counter > craftingLength) {
    counter = 0;
    if (this.isCrafting) { ... 产出 ... }
}
```

- `craftingLength = 210`；
- 1.21.1 改成 `counter >= craftingLength`；
- 源只在 `attemptCraft` 时抽取一次（`SourceUtil.takeSourceWithParticles(..., 10, recipe.getSourceCost())`），不在每 tick 扣；
- `tick()` 是 public。

**加速器：**

- 外部方块找到 `EnchantingApparatusTile`，每 tick 多调用 `tick()` `multiplier - 1` 次；
- 不需要 mixin；不需要每 tick 供源；
- 如果配方需要源且当前没有源，`attemptCraft` 根本不会开始；`source_well` 可以在 10 格内供源；
- 注意 `tick()` 里有客户端粒子分支，外部只应在服务端调用。

### 4.2 灌注室 `ImbuementTile`

关键逻辑：

- `ImbuementTile extends AbstractSourceMachine`，`getMaxSource = 10,000,000`，`getTransferRate = 0`（不主动输出，但可以接收）；
- 每 20 game tick 检查一次源，若 `getSource() < cost`，从 2 格内 `SourceUtil.takeSource` 抽 `min(200, cost)`，然后 `addSource(200)`；
- `craftTicks` 初始 100，每 tick -1；
- 源够 + `craftTicks <= 0` 时产出；
- `tick()` 是 public。

**加速器：**

- 外部方块每 tick 多调用 `tick()`，直接加速 `craftTicks`；
- `source_well` 可以在 2 格内被 `SourceUtil` 抽到，或者直接 `addSource`（因为 `ImbuementTile` 是 `AbstractSourceMachine`）；
- 零 mixin。

### 4.3 炮塔 `BasicSpellTurret` / `BasicSpellTurretTile`

- 1.18–1.20：源消耗在 `BasicSpellTurret.shootSpell`：

```java
int manaCost = tile.getManaCost();
if (manaCost > 0 && SourceUtil.takeSourceWithParticles(pos, world, 10, manaCost) == null)
    return;
```

- 1.21.1：源消耗在 `BasicSpellTurretTile.shootSpell`，改为 `takeSourceMultipleWithParticles`；
- 炮塔没有升级槽/物品栏，`turret_core` 没有公开的安装钩子。

**方案：**

1. **精确安装（需要 mixin）**：mixin `shootSpell`，检查炮塔 BE 上的标记（自定义 capability 或 persistent NBT），有标记就跳过 `SourceUtil`。标记由 `turret_core` 物品右键设置。1.18–1.20 目标是 block 方法，1.21.1 目标是 tile 方法。
2. **邻近无限源（零 mixin）**：在炮塔 10 格内放一个 `source_well`/无限源罐；`SourceUtil` 总能抽到源，炮塔就不会停火。缺点：其他机器也能用这个源，不是“只给炮塔”。
3. **计时炮塔**：`TimerSpellTurretTile.ticksPerSignal` 可用支配之杖/`addTime` 调整，但这不是“免源”，且只对计时炮塔有效。

**建议**：v1 先用邻近无限源方案，把 `turret_core` 设计成“可放置的微型无限源/核心方块”，或者干脆后置；精确安装留给 mixin 阶段。

---

## 5. 法术 / 魔力 / 使魔 / 掉落

### 5.1 全知法书 `omniscient_spellbook`

**API 落点：**

- 1.18/1.19：`ArsNouveauAPI.getInstance().getSpellpartMap()`；
- 1.20/1.21.1：`GlyphRegistry.getSpellpartMap()`；
- `IPlayerCap.setKnownGlyphs(Collection<AbstractSpellPart>)` 或 `unlockGlyph(part)`；
- `CapabilityRegistry.getPlayerDataCap(player)`：
  - 1.18–1.20 返回 `LazyOptional<IPlayerCap>`；
  - 1.21.1 返回 `ANPlayerDataCap`（nullable）。
- 同步：`CapabilityRegistry.EventHandler.syncPlayerCap(player)`。

Ars 自带的 `/ars-glyph` 命令就是现成参考（1.21.1 `LearnGlyphCommand`）：

```java
playerCap.setKnownGlyphs(GlyphRegistry.getSpellpartMap().values().stream()
    .filter(g -> !g.defaultedStarterGlyph()).toList());
CapabilityRegistry.EventHandler.syncPlayerCap(player);
```

**实现建议：**

- 右键后遍历全部 spell part，`unlockGlyph` 或 `setKnownGlyphs`；
- 不要改 `IManaCap.setBookTier`/`setGlyphBonus`，否则等于额外加魔力上限；只解锁知识；
- 默认关闭；多人服可只允许管理员/权限节点；
- 1.21.1 的 `defaultedStarterGlyph` 仍然存在，可以过滤掉 starter，避免覆盖玩家已有进度。

### 5.2 无限魔力之环 `mana_ring`

- `IManaCap`：`getCurrentMana()`、`getMaxMana()`、`setMana(double)`、`addMana(double)`、`removeMana(double)`；
- `CapabilityRegistry.getMana(player)`：
  - 1.18–1.20：`LazyOptional<IManaCap>`；
  - 1.21.1：`ManaCap`（nullable）。
- `ManaUtil.getMaxMana(player)` 会计算属性/装备加成，建议用它作为上限。

**实现：**

- 玩家 tick 时，如果戴着环，`cap.addMana(regenPerTick)` 或 `cap.setMana(ManaUtil.getMaxMana(player))`；
- 只影响玩家施法，不影响 Source 机器；
- 默认关闭或低回复；
- 物品用 Curios `ring` 槽；1.18–1.21.1 都有 Curios 集成。

### 5.3 使魔契约 `familiar_pact`

Ars 的使魔流程：

1. `RitualBinding` 把附近符合条件的实体转换成 `FamiliarScript`（Bound Script）；
2. 玩家右键 `FamiliarScript`，调用 `IPlayerCap.unlockFamiliar(holder)` 解锁；
3. 法术书 GUI 发送 `PacketSummonFamiliar`；
4. 服务端 `PacketSummonFamiliar.handle`：
   - `cap.getFamiliarData(id).getEntity(level)`；
   - `setOwnerID`、`setPos`；
   - post `FamiliarSummonEvent`；
   - 未取消则 `level.addFreshEntity`，`cap.setLastSummonedFamiliar(id)`。

**实现：**

- `familiar_pact` 右键：
  1. 选择 `AbstractFamiliarHolder`（配置列表/循环/组件）；
  2. 如果 `!cap.ownsFamiliar(holder)`，`cap.unlockFamiliar(holder)`；
  3. 取 `FamiliarData data = cap.getFamiliarData(holder.getRegistryName())`；
  4. `IFamiliar familiar = data.getEntity(player.level())`；
  5. `familiar.setOwnerID(player.getUUID())`，`familiar.getThisEntity().setPos(player.getX(), player.getY(), player.getZ())`；
  6. `FamiliarSummonEvent` post，未取消则 `player.level().addFreshEntity(...)`；
  7. `cap.setLastSummonedFamiliar(id)`；
  8. `syncPlayerCap(player)`。
- 默认关闭；只允许已解锁/配置白名单；不新增使魔种类。
- 1.18/1.19/1.20 的 `CapabilityRegistry.getPlayerDataCap` 是 `LazyOptional`，注意 `.orElse(null)`。

### 5.4 荒野战利品护符 `wilden_trophy`

**实际掉落：**

| 版本 | Wilden Hunter/Guardian/Stalker | Wilden Chimera |
|---|---|---|
| 1.18.2 | `set_count` uniform 0–1，**50% 概率** | `dropCustomDeathLoot` 里 `spawnAtLocation(wilden_tribute)`，必掉 |
| 1.19.2 | `set_count 1`，**必掉 1 个** | 同上，必掉 tribute |
| 1.20.1 | `set_count 1`，**必掉 1 个** | 同上，必掉 tribute |
| 1.21.1 | `set_count 1`，**必掉 1 个** | 同上，必掉 tribute |

**结论：**

- 1.19+ 的“必出”功能没有意义；
- 想做的话，改成“额外 +1 个”或“提高 looting 效果”；
- 1.18.2 可以用 `LivingDropsEvent` 补足缺失的 horn/spike/wing；
- 不改怪物数值，只改掉落；
- 默认关闭。

---

## 6. 1.20.1 与 1.21.1 的关键差异

| 项目 | 1.20.1 | 1.21.1 |
|---|---|---|
| `ISourceTile` | 有 `setMaxSource`；无模拟方法 | 去掉 `setMaxSource`；新增 `canProvideSource`、`addSource(int, boolean)`、`removeSource(int, boolean)` |
| `AbstractSourceMachine` | 直接存 `source`/`maxSource` | 改用 `SourceStorage` |
| `SourceUtil` | `takeSource` 单源 | `takeSource` deprecated；主流程 `takeSourceMultiple`，可多源凑量；特殊识别 `CreativeSourceJarTile` |
| `SourceJarTile` | `getMaxSource=10000`，`getTransferRate=max` | `createDefaultStorage()` 返回 `SourceStorage(10000,10000)` |
| `CreativeSourceJarTile` | `getSource()` 恒 max | `createDefaultStorage()` 返回无限 `SourceStorage`；`SourceUtil` 特殊识别 |
| `RitualBrazierTile` | 每 tick 抽一次单源 | 增加 `sourceBackoff`，用 `takeSourceMultipleWithParticles` |
| `AbstractRitual` NBT | `write(CompoundTag)`/`read(CompoundTag)` | `write(HolderLookup.Provider, CompoundTag)`/`read(...)` |
| `EnchantingApparatusTile` | `counter > craftingLength` | `counter >= craftingLength` |
| 炮塔源检查 | `BasicSpellTurret.shootSpell` | `BasicSpellTurretTile.shootSpell` |
| `CapabilityRegistry.getMana` | `LazyOptional<IManaCap>` | 直接返回 `ManaCap`（nullable） |
| `CapabilityRegistry.getPlayerDataCap` | `LazyOptional<IPlayerCap>` | 直接返回 `ANPlayerDataCap`（nullable） |
| `IPlayerCap` 位置/方法 | `common.capability.IPlayerCap`，方法相同 | 同左，方法相同 |
| `GlyphRegistry` | `GlyphRegistry.getSpellpartMap()` | 同左 |
| 数据包目录 | `data/<ns>/recipes/` | `data/<ns>/recipe/`（单数） |
| 物品 JSON | `{ "item": "...", "count": 1 }` | `{ "id": "...", "count": 1 }` |
| 物品 NBT | NBT | Data Components |
| 注册/事件 | Forge | NeoForge（`DeferredRegister`、`RegisterCapabilitiesEvent`、`Payload` 网络） |

**1.21.1 的 `ISourceTile` 模拟语义：**

- `addSource(n, true)` 应返回“还能加多少”，不改变存量；
- `removeSource(n, true)` 应返回“能抽多少”，不改变存量；
- 非模拟 `removeSource(n)` 返回“扣除后的剩余量”，供 `takeSourceMultiple` 计算 `initial - after`；
- 如果只实现非模拟版本，1.21.1 的 `hasSourceNearby`/模拟会真的改数值，导致幽灵扣源。

---

## 7. 逐功能实现落点

### 7.1 魔源之泉 `source_well`

- 方块 + BE，BE 继承 `SourceJarTile`；
- 无限源实现见 2.4；
- 配置：`sourcePerTick`、`maxSource`、`radius`（如果做“向半径内源罐充能”）、维度黑名单、专用服务器开关；
- 如果只做“无限源罐”，`radius` 不需要：Ars 的 `SourceUtil` 会自己在 6/10 格内找到它；
- 默认 100 Source/tick 的“速率”对 `SourceUtil.takeSource` 没有意义（它直接抽任意量）；如果要限速，需要自己记录每 tick 已抽取量，或改用 `SourceManager` 自定义 provider 并在 `removeSource` 里限流；
- 建议 v1 就做“无限源罐 + 配置最大容量”，不做复杂限速；专用服务器默认关闭通过 BE tick/抽取拦截实现。

### 7.2 魔源信标 `source_beacon` / 锚点 `source_anchor`

- 两者都继承 `SourceJarTile`，用频道缓冲作为 `getSource`/`addSource`/`removeSource` 的后端；
- 信标：
  - `canAcceptSource()` 返回缓冲未满；`addSource` 把 Source 存入频道；
  - 可选主动抽取：扫描 6 格内 `SourceJarTile`（排除自己），`takeSource` 后存入频道；
  - `getSource()` 可返回缓冲（这样别人也能从信标抽）。
- 锚点：
  - `getSource()` 返回缓冲；
  - `removeSource` 从缓冲扣；
  - `canAcceptSource` 也可为 true（允许别人反向充入），或按模式关闭；
  - 由于它是 `SourceJarTile`，`EnchantingApparatus`/`Imbuement`/`RitualBrazier`/`Turret` 会自动从它抽源，不需要主动推送。
- 频道 `SavedData`：
  - 1.18–1.20：`SavedData` + `DimensionDataStorage`；
  - 1.21.1：`SavedData.Factory`，`load/save` 带 `HolderLookup.Provider`；
  - 频道键：`channel` + `ResourceKey<Level>`；跨维度默认关闭；
  - 守恒：缓冲是唯一账本，信标存入、锚点/机器取走；不复制。
- `channel_linker`：物品 NBT/组件存频道，右键端点设置。

### 7.3 全知法书

见 5.1。默认关闭；只解锁 glyph，不改魔力上限。

### 7.4 强化仪式火盆 + 升级

见 3.4。升级物品右键原火盆，复制 NBT，替换方块；保留仪式/颜色/中继/已消耗物品；Source 不在火盆里，不需要复制。

### 7.5 外置仪式加速器

见 3.5。零 mixin，但速度受 `gameTime` 门控限制；建议与强化火盆共用“倍率上限/白名单”配置。

### 7.6 附魔装置加速器

见 4.1。外部方块调用 `tick()` 多次；零 mixin；只作用于附魔装置。

### 7.7 灌注室加速器

见 4.2。外部方块调用 `tick()` 多次；零 mixin；配合 `source_well` 供源。

### 7.8 炮塔核心

见 4.3。精确安装要 mixin；v1 建议“邻近无限源”或后置。

### 7.9 使魔契约

见 5.3。零 mixin；默认关闭；只允许已解锁/白名单。

### 7.10 无限魔力之环

见 5.2。零 mixin；默认关闭或低回复。

### 7.11 荒野战利品护符

见 5.4。1.19+ 已必掉，建议改成“额外 +1”或删除；默认关闭。

---

## 8. 推荐工程结构

```text
addons/Ars Nouveau/
├─ Forge/
│  ├─ 1.20.1/                 # 当前工程
│  ├─ 1.19.2/                 # 后续
│  └─ 1.18.2/                 # 后续
└─ NeoForge/
   └─ 1.21.1/                 # 后续
```

研究源码：`local/references/ars_nouveau/ars-src/`。

- mod id：`infwhat_ars`；
- 产物：`infwhat-ars-<mc>-<loader>-1.0.0.jar`；
- 依赖：`infwhat`（必需）、`ars_nouveau`（必需）、JEI/Jade（可选）；
- 不 import 本体类；Ars 依赖用 Maven/CurseMaven；
- 1.18/1.19/1.20 用 ForgeGradle；1.21.1 用 MDG；
- 1.18/1.19/1.20 的 `IPlayerCap`/`IManaCap` 是 `LazyOptional`；1.21.1 是直接返回，建议按版本拆工程，不强行共用源码。

---

## 9. 推荐实现顺序

### M1：1.20.1 Forge（首发）

1. 建工程，接入 `ars_nouveau-1.20.1:4.12.7.264` + GeckoLib/Curios/Patchouli；
2. 跑通空附属启动；
3. `source_well`：继承 `SourceJarTile`，无限源；测试 `SourceUtil`/仪式火盆/附魔装置/灌注室都能抽到；
4. `source_beacon`/`source_anchor`/`channel_linker`：频道 SavedData + 守恒；
5. `omniscient_spellbook`（默认关）；
6. `better_ritual_brazier` + `ritual_brazier_upgrade`：先做免源/免材料，速度倍率按“部分仪式”验证；
7. `ritual_accelerator`：外置倍率，接受 `gameTime` 门控限制；
8. `enchanting_accelerator` / `imbuement_accelerator`：调用 `tick()` 多次；
9. 测试并决定 `turret_core` 是“邻近源”还是 mixin。

### M2：1.21.1 NeoForge

1. 用 Maven `ars_nouveau-1.21.1:5.13.5.1445`；
2. 按第 6 节改 `ISourceTile` 模拟方法、`SourceStorage`、capability 返回值；
3. 数据包 `recipe/` 单数、物品 JSON `id`；
4. 跑同样的冒烟测试。

### M3：1.19.2 / 1.18.2

- 1.19.2 与 1.20 接近，优先；
- 1.18.2 的 `SourceUtil` 只认 `SourceJarTile`，没有 `SourceManager`；如果已经继承 `SourceJarTile`，移植量不大；
- 1.18.2 的 Wilden 掉落是 0–1，护符在这里才有意义。

### M4：二期/QoL

- 炮塔核心（mixin 或邻近源）；
- 使魔契约；
- 魔力之环；
- 荒野护符（改设计）。

---

## 10. 测试/冒烟清单

### 10.1 Source

- [ ] `source_well` 能被 `SourceUtil.hasSourceNearby` 找到；
- [ ] 仪式火盆能从 `source_well` 抽到源并推进；
- [ ] 附魔装置/灌注室/炮塔能从 `source_well` 抽到源；
- [ ] 1.21.1 的 `takeSourceMultiple` 能正确识别无限源（不出现“抽不到”或“幽灵扣源”）；
- [ ] 信标/锚点同频道传输，断源停止，不复制；
- [ ] 区块卸载/重载后频道数据恢复；
- [ ] 跨维度开关生效。

### 10.2 仪式

- [ ] 原版火盆升级后仪式不中断，进度/已消耗物品/颜色/中继保留；
- [ ] 强化火盆免源/免材料开关生效；
- [ ] 速度倍率对“每 tick 推进”的仪式生效；
- [ ] 对 `% 20`/`% 60`/`% 200` 门控仪式的实际效果被记录（不要误以为线性加速）；
- [ ] 高倍率下无重复产出/崩溃；
- [ ] 外置加速器与原版/强化火盆都兼容，总倍率有上限。

### 10.3 附魔/灌注/炮塔

- [ ] 附魔装置加速器只加速附魔装置，不影响其他机器；
- [ ] 灌注室加速器只加速灌注室，源足够时正常产出；
- [ ] 炮塔核心方案（邻近源或 mixin）能让炮塔持续开火；
- [ ] 炮塔伤害/射速未被修改。

### 10.4 法术/魔力/使魔

- [ ] 全知法书解锁全部 glyph，不改变魔力上限；
- [ ] 默认关闭时 JEI/创造栏不显示或不可用；
- [ ] 魔力之环只影响玩家魔力，不影响 Source；
- [ ] 使魔契约只允许已解锁/白名单，召唤事件可被取消；
- [ ] 荒野护符只改掉落，不改怪物数值。

### 10.5 兼容性

- [ ] 未安装 Ars：附属不加载/不注册/不报错（如果做软依赖）；
- [ ] 未安装本体：附属不加载（硬依赖）；
- [ ] JEI/Jade 缺失时不崩；
- [ ] 与 Ars 自己的中继/源罐/仪式火盆共存不复制；
- [ ] 1.20.1 Forge / 1.21.1 NeoForge 联调通过。

---

## 11. 风险与缓解

| 风险 | 影响 | 缓解 |
|---|---|---|
| 无限源跳过 Ars 魔源经济 | 平衡崩坏 | 默认限速/专用服务器默认关闭/维度黑名单 |
| 无线源复制 | 经济崩坏 | 单频道缓冲、先扣后发、断源停止 |
| 仪式 `gameTime` 门控 | 速度倍率名不副实 | 只承诺“免源/免材料 + 部分加速”，或逐仪式 mixin |
| 强化火盆重复结算 | 产物/进度异常 | 每次 tick 后检查 `ritual` 状态；高倍率默认关；白名单 |
| 炮塔核心 mixin | 加载崩溃/兼容性差 | 优先邻近源方案；mixin 用窄注入 + 运行时检查 |
| 全知法书 | 强知识跳过 | 默认关；只给管理员/权限 |
| 魔力之环 | 无限连发 | 默认关/低回复 |
| 使魔契约 | 跳过使魔进度 | 默认关；只允许已解锁/白名单 |
| 荒野护符 | 1.19+ 无实际效果 | 改成额外掉落或删除 |
| 1.21.1 API 变动 | 编译/运行错 | 按第 6 节逐项适配；用 Maven 5.13.5 源码核对 |
| `SourceJarTile` 是内部类 | 未来版本可能改 | 锁版本；封装一个适配层；必要时改 `SourceManager` |
| 1.18 无 `SourceManager` | 自定义源不被发现 | 必须继承 `SourceJarTile` |
| 1.16 不可用 | 功能缺失 | 不做 1.16，或只做极少数功能 |

---

## 12. 关键源码索引

### 12.1 1.20.1

- `src/main/java/com/hollingsworth/arsnouveau/api/source/ISourceTile.java`
- `.../api/source/AbstractSourceMachine.java`
- `.../api/source/SourceManager.java`
- `.../api/source/SourceProvider.java`
- `.../api/source/ISpecialSourceProvider.java`
- `.../api/util/SourceUtil.java`
- `.../common/block/tile/SourceJarTile.java`
- `.../common/block/tile/CreativeSourceJarTile.java`
- `.../common/block/tile/RitualBrazierTile.java`
- `.../common/block/RitualBrazierBlock.java`
- `.../api/ritual/AbstractRitual.java`
- `.../api/ritual/RitualContext.java`
- `.../common/block/tile/EnchantingApparatusTile.java`
- `.../common/block/tile/ImbuementTile.java`
- `.../common/block/BasicSpellTurret.java`
- `.../common/block/tile/BasicSpellTurretTile.java`
- `.../api/registry/GlyphRegistry.java`
- `.../common/capability/IPlayerCap.java`
- `.../api/mana/IManaCap.java`
- `.../api/util/ManaUtil.java`
- `.../setup/registry/CapabilityRegistry.java`
- `.../api/registry/FamiliarRegistry.java`
- `.../common/capability/FamiliarData.java`
- `.../common/entity/WildenHunter.java` / `WildenGuardian.java` / `WildenStalker.java` / `WildenChimera.java`
- `src/generated/resources/data/ars_nouveau/loot_tables/entities/wilden_*.json`

### 12.2 1.21.1（Maven 5.13.5.1445）

- `com/hollingsworth/arsnouveau/api/source/ISourceTile.java`
- `.../api/source/AbstractSourceMachine.java`
- `.../api/util/SourceUtil.java`
- `.../common/block/tile/SourceJarTile.java`
- `.../common/block/tile/CreativeSourceJarTile.java`
- `.../common/block/tile/RitualBrazierTile.java`
- `.../api/ritual/AbstractRitual.java`
- `.../common/block/tile/EnchantingApparatusTile.java`
- `.../common/block/tile/ImbuementTile.java`
- `.../common/block/tile/BasicSpellTurretTile.java`
- `.../api/registry/GlyphRegistry.java`
- `.../common/capability/IPlayerCap.java`
- `.../setup/registry/CapabilityRegistry.java`
- `.../common/capability/FamiliarData.java`

### 12.3 1.18.2 / 1.19.2

- 1.18.2：`api/source/ISourceTile.java`、`api/util/SourceUtil.java`（jar-only）、`common/block/tile/SourceJarTile.java`、`common/block/tile/RitualBrazierTile.java`、`api/ritual/AbstractRitual.java`（`tryTick()` 无参）、`common/block/tile/EnchantingApparatusTile.java`、`common/block/tile/ImbuementTile.java`、`common/block/BasicSpellTurret.java`
- 1.19.2：与 1.20 接近；`api/source/SourceManager.java` 已存在；`common/block/tile/RitualBrazierTile.java` 的 `tryTick(this)` 与 1.20 一致。

---

## 13. 备注

- 本报告只做研究，没有修改任何 Ars Nouveau 源码，也没有创建附属工程代码。
- 源码副本在 `d:\JavaYY\InfWh Transplant\local\references\ars_nouveau\ars-src\`，位于被 `.gitignore` 忽略的 `local/` 下，不会被提交。
- 1.21.1 以 Maven `5.13.5.1445-sources.jar` 为准；分支源码 `1.21.x` 的 `mod_version=5.1.0` 较旧，只能作为结构参考。
- 所有“行号/字段名”以报告撰写时的源码为准；开工时如果 Ars 发布了新 build，需要重新核对 `ISourceTile`、`RitualBrazierTile`、`BasicSpellTurretTile` 的签名。
- 方案里的“已存 Source”“荒野掉落随机”等描述已按实际源码修正：火盆不存 Source；1.19+ 荒野基础掉落已必出。




