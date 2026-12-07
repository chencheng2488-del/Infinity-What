# Thaumatic Linkage Attempt：TC4/6 注魔祭坛加速与稳定度研究

> **项目定位：这是 Infinity What 2.1.0b 的 Thaumcraft 4/6 软联动开发，不新建独立 mod。**
>
> `Forge1.12.2` / `Forge1.7.10` 是 Infinity What 对应版本的工程副本；mod id、包名、名称、版本保持 `infwhat` / `com.bandybus.infwhat` / 2.1.0b 不变。
>
> TC 相关类必须隔离在独立包里，检测到 TC 才加载/注册；没有 TC 时核心照常工作。
>核心原则：不得面向结果型编程，要找到确切原因再修复。
> ****
>
> 不允许“看到现象就绕过去”或“为了让测试通过而写特判”；必须定位到具体字段、方法、生命周期或同步路径，确认根因后再改。
>
> 研究目标：为 TC4 / TC6 的注魔祭坛（Infusion Altar）做两件事：
>
> 1. 加速注魔；
> 2. 自定义 / 直接劫持稳定度。
>
> 研究结论：**TC6 可以先做，Mixin 路径可行；TC4 也能做，但需要 coremod/ASM 或额外的 Mixin 引导，工作量明显更高。**

---

## 一、输入文件与环境

### 1.1 已放置的 jar

| 文件 | 版本 | 大小 | SHA-256 |
|---|---|---|---|
| `Thaumcraft-1.12.2-6.1.BETA26.jar` | TC6 / 1.12.2 / 6.1.BETA26 | 11,360,786 B | `9425F8643581B27FF8845B087C8BC6FC10425A32942F1A3F0E265CE6B38F7B5F` |
| `Thaumcraft-1.7.10-4.2.3.5.jar` | TC4 / 1.7.10 / 4.2.3.5 | 12,565,807 B | `3DBA9786966974701578A658D1BB369BF35BDF5F363079F5AC9C4910A39113BE` |

### 1.2 目录现状

```text
Thaumatic Linkage Attempt/
├─ Thaumcraft-1.12.2-6.1.BETA26.jar
├─ Thaumcraft-1.7.10-4.2.3.5.jar
├─ Forge1.12.2/        （目前为空）
├─ Forge1.7.10/        （目前为空）
└─ _analysis/          （本次反编译/映射/研究产物，不应提交）
```

### 1.3 工具与映射

- CFR 0.152：反编译。
- `javap`：检查类/方法签名。
- MCP `stable_39-1.12`：TC6 方法映射，例如 `func_73660_a -> update`。
- MCP `stable_12-1.7.10`：TC4 方法映射，例如 `func_145845_h -> updateEntity`。
- 目标 JDK：8（1.7.10 / 1.12.2 构建和运行都不要用 17/21）。
- Forge 目标：1.12.2-14.23.5.2860 / 1.7.10-10.13.4.1614。

> `_analysis` 里是反编译产物，只用于研究；不要提交、不要打包、不要分发 TC 代码。

---

## 二、总体结论

### 能做什么

- **加速注魔**：可以。两条路径都能控制 `countDelay`，让 `craftCycle()` 更频繁。
- **稳定度自定义**：可以。TC6 的 `stability` / `stabilityCap` 是 public；TC4 的 `instability` 是 public，直接改字段或 hook `craftCycle` 都可行。
- **直接劫持稳定度**：可以。TC6 在 `craftCycle` 返回时强制 `stability`；TC4 在返回时强制 `instability`。
- **只靠 API**：只能做“增加稳定度的稳定器方块”，不能做加速，也不能直接劫持。加速/劫持必须改祭坛内部逻辑。

### 不能做什么

- 不能只靠 `IInfusionStabiliser` / `IInfusionStabiliserExt` 实现加速；它们只影响稳定度。
- TC6 BETA26 的祭坛不再实现 `IStabilizable`，不要按 BETA23 的旧结构写。
- 不能把 TC4/TC6 共用一套 hook 代码；类名、方法名、字段语义都不同。
- 不能在没有 Forge MDK / JDK 8 / 测试实例的情况下保证运行时行为。

### 建议顺序

1. **TC6 / 1.12.2 先做**：Mixin 可用，字段是 public，开发成本相对低。
2. **TC4 / 1.7.10 后做**：需要 coremod/ASM 或 Mixin 引导，旧工具链更重。
3. 先做“全局/范围配置 + 一个调节物品/方块”，不要一上来做每祭坛 GUI。

---

## 三、TC6 / 1.12.2 / BETA26 研究结果

### 3.1 目标类

```text
thaumcraft.common.tiles.crafting.TileInfusionMatrix
```

类声明：

```java
public class TileInfusionMatrix
    extends TileThaumcraft
    implements IInteractWithCaster, IAspectContainer, ITickable, IGogglesDisplayExtended
```

注意：**BETA26 不再 implements `IStabilizable`**。这和 BETA23 不同；不要依赖旧版接口。

### 3.2 关键字段

反编译位置：`_analysis/tc6_decompiled/thaumcraft/common/tiles/crafting/TileInfusionMatrix.java`

```java
private int cycleTime = 20;
public int stabilityCap = 25;
public float stability = 0.0f;
public float stabilityReplenish = 0.0f;
private int countDelay = this.cycleTime / 2;

private int recipeInstability = 0;
public boolean active = false;
public boolean crafting = false;
public boolean checkSurroundings = true;
public int count = 0;
public int craftCount = 0;
```

含义：

- `stability`：当前稳定度，范围大致 `-100 .. stabilityCap`；
- `stabilityCap`：默认 25；
- `stabilityReplenish`：每轮稳定度回补，由周围稳定器/对称性计算；
- `countDelay`：每多少 tick 执行一次 `craftCycle()`；
- `cycleTime`：基础周期，`countDelay = cycleTime / 2`；
- `active` / `crafting`：祭坛开关与是否正在注魔。

### 3.3 tick 流程

```java
public void func_73660_a() { // 映射后：update()
    ++this.count;
    if (this.checkSurroundings) {
        this.checkSurroundings = false;
        this.getSurroundings();
    }
    if (world.isRemote) {
        this.doEffects();
    } else {
        if (this.active && this.crafting && this.count % this.countDelay == 0) {
            this.craftCycle();
            this.func_70296_d();
        }
    }
}
```

关键点：

- `craftCycle()` 每 `countDelay` tick 执行一次；
- 加速就是让 `countDelay` 变小；
- `countDelay` 是 **private**，Mixin 需要 `@Shadow`；
- `getSurroundings()` 会重新计算 `cycleTime` / `countDelay`；
- `craftCycle()` 里还会临时改 `countDelay`（XP 阶段）。

### 3.4 `craftCycle()` 稳定度逻辑

```java
float ff = rand.nextFloat() * this.getLossPerCycle();
this.stability -= ff;
this.stability += this.stabilityReplenish;

if (this.stability < -100.0f) this.stability = -100.0f;
if (this.stability > this.stabilityCap) this.stability = this.stabilityCap;

if (!valid || (this.stability < 0.0f
        && rand.nextInt(1500) <= Math.abs(this.stability))) {
    // 失败事件：弹物品、warp、电击、伤害、爆炸...
    this.stability += 5.0f + rand.nextFloat() * 5.0f;
    this.inResAdd();
    if (valid) return;
}

if (!valid) {
    this.crafting = false;
    ...
    return;
}
```

关键点：

- 稳定度损失是 **随机** 的：`rand.nextFloat() * getLossPerCycle()`；
- `getLossPerCycle()` 是 **private**，返回 `recipeInstability / getModFromCurrentStability()`；
- `getStability()` 在 BETA26 里是 **private**，返回 `EnumStability`；
- 失败判定用 `stability < 0` 和随机数；
- 强制稳定度为高值（如 `stabilityCap`）可以完全绕过失败；
- 强制为负值可以制造“永远不稳定”。

### 3.5 `getSurroundings()` 与速度

```java
this.cycleTime = 10;
this.stabilityReplenish = 0.0f;
this.costMult = 1.0f;

// 周围稳定器/对称结构 -> stabilityReplenish
// 远古/邪术柱 -> cycleTime / costMult 调整
// matrixSpeed 方块 -> --cycleTime
// matrixCost 方块 -> ++cycleTime

this.countDelay = this.cycleTime / 2;
```

关键点：

- 基础 `cycleTime = 10`，`countDelay = 5`；
- `matrixSpeed` 方块每块 `--cycleTime`；
- `matrixCost` 方块每块 `++cycleTime`；
- 远古/邪术柱也会改 `cycleTime`；
- 想加速，可在 `getSurroundings()` 尾部或每 tick 修改 `countDelay`；
- 但 `craftCycle()` 里 XP 阶段会把 `countDelay = cycleTime` 或 `cycleTime / 2`，所以每 tick重新应用倍率更稳。

### 3.6 TC6 推荐 hook

#### 加速

```java
@Mixin(TileInfusionMatrix.class)
public abstract class TileInfusionMatrixSpeedMixin {
    @Shadow private int countDelay;
    @Shadow private int cycleTime;
    @Shadow public boolean active;
    @Shadow public boolean crafting;
    @Shadow private World field_145850_b; // 实际字段名/映射需按 Mixin refmap 调整

    @Inject(method = "func_73660_a", at = @At("HEAD"))
    private void thaumatic$speed(CallbackInfo ci) {
        if (!this.field_145850_b.isRemote && this.active && this.crafting) {
            int base = Math.max(1, this.cycleTime / 2);
            this.countDelay = Math.max(1, base / SpeedConfig.multiplier());
        }
    }
}
```

说明：

- `func_73660_a` 映射为 `update`；
- `countDelay` / `cycleTime` 私有，用 `@Shadow`；
- 每 tick HEAD 设置，能覆盖 `getSurroundings()` 和 XP 阶段对 `countDelay` 的修改；
- 倍率建议 1–10，服务器可封顶；
- 加速后要素消耗更快，测试时必须保证要素供应。

#### 稳定度自定义 / 劫持

```java
@Mixin(TileInfusionMatrix.class)
public abstract class TileInfusionMatrixStabilityMixin {
    @Shadow public float stability;
    @Shadow public int stabilityCap;
    @Shadow public boolean crafting;

    @Inject(method = "craftCycle", at = @At("RETURN"))
    private void thaumatic$stability(CallbackInfo ci) {
        if (!this.crafting) return;
        StabilityMode mode = StabilityConfig.mode();
        switch (mode) {
            case VANILLA -> { }
            case BONUS -> this.stability = Math.min(this.stabilityCap, this.stability + StabilityConfig.bonus());
            case FORCE -> this.stability = Math.min(this.stabilityCap, StabilityConfig.forced());
            case ALWAYS_STABLE -> this.stability = this.stabilityCap;
            case ALWAYS_UNSTABLE -> this.stability = -100.0f;
        }
    }
}
```

说明：

- `craftCycle` 有多个 return；`@At("RETURN")` 会匹配所有返回；
- `stability` / `stabilityCap` 是 public，`@Shadow` 简单；
- 最好在 `craftingStart` 的 RETURN 也应用一次，避免第一轮就失败；
- 写入后要确保 `func_70296_d()` / `syncTile` 在 tick 里仍会标记；如果 GUI 不同步，需要额外同步；
- “永远稳定” = `stabilityCap`；“永远不稳定” = `-100`；
- 自定义值应 clamp 到 `-100..stabilityCap`。

### 3.7 TC6 的 API-only 方案

TC6 有：

```java
IInfusionStabiliserExt:
  float getStabilizationAmount(World, BlockPos);
  default boolean hasSymmetryPenalty(...);
  default float getSymmetryPenalty(...);
```

可以做一个“稳定器方块”，放在祭坛周围，通过 `getStabilizationAmount` 增加稳定度。

- 优点：不需要 Mixin，兼容性好；
- 缺点：只能增加稳定度，不能加速，不能强制值/永远稳定；
- 所以它适合作为“温和模式”，不是“直接劫持”。

---

## 四、TC4 / 1.7.10 / 4.2.3.5 研究结果

### 4.1 目标类

```text
thaumcraft.common.tiles.TileInfusionMatrix
```

类声明：

```java
public class TileInfusionMatrix
    extends TileThaumcraft
    implements IWandable, IAspectContainer
```

TC4 没有 `IStabilizable`；稳定度不是“stability”，而是 `instability`（不稳定度，越低越稳）。

### 4.2 关键字段

反编译位置：`_analysis/tc4_decompiled/thaumcraft/common/tiles/TileInfusionMatrix.java`

```java
public int symmetry = 0;
public int instability = 0;
private int recipeInstability = 0;
private int countDelay = 10;

public boolean active = false;
public boolean crafting = false;
public int count = 0;
```

含义：

- `instability`：当前不稳定度；0 最稳，25 最不稳；
- `symmetry`：周围对称性/稳定器带来的修正；
- `recipeInstability`：配方自身的不稳定度；
- `countDelay`：每多少 tick 执行一次 `craftCycle()`，默认 10；
- TC4 没有 `cycleTime` 字段。

### 4.3 tick 流程

```java
public void func_145845_h() { // 映射后：updateEntity()
    super.func_145845_h();
    ++this.count;
    if (this.checkSurroundings) {
        this.checkSurroundings = false;
        this.getSurroundings();
    }
    if (world.isRemote) {
        this.doEffects();
    } else {
        if (this.active && this.crafting && this.count % this.countDelay == 0) {
            this.craftCycle();
            this.func_70296_d();
        }
    }
}
```

关键点：

- 加速 = 减小 `countDelay`；
- `countDelay` 是 private，需要 ASM/反射/Mixin `@Shadow`；
- `craftCycle()` 在 XP 阶段会临时把 `countDelay` 设为 20 / 10。

### 4.4 `craftCycle()` 不稳定度逻辑

```java
if (!valid || (this.instability > 0
        && rand.nextInt(500) <= this.instability)) {
    // 失败事件：弹物品、warp、电击、伤害...
    ...
}
```

在其他阶段还会随机增加 `instability`：

```java
if (rand.nextInt(50 - recipeInstability * 2) == 0) ++this.instability;
if (this.instability > 25) this.instability = 25;
```

关键点：

- 失败判定是 `instability > 0` 且随机；
- `instability = 0` = 永远稳定；
- `instability = 25` = 高概率不稳定；
- 自定义范围 0–25；
- `instability` 是 public，可直接改或 hook `craftCycle`。

### 4.5 `getSurroundings()` 与稳定度

TC4 的 `getSurroundings()` 主要计算：

```java
this.symmetry = 0;
// 对称基座 -> symmetry += 2 / +1
// 不稳定结构 -> symmetry -= 2 / -1
// 稳定器方块 -> symmetry += 0.1
this.symmetry = (int)((float)this.symmetry + sym);
```

- `symmetry` 会影响 `craftingStart` 里的 `instability = symmetry + recipeInstability`；
- TC4 没有 `matrixSpeed` 方块，速度不能靠原版结构控制；
- 加速只能改 `countDelay`。

### 4.6 TC4 推荐 hook

#### 加速

- 1.7.10 没有现代 Mixin 那么方便；
- 首选：`IFMLLoadingPlugin` + ASM transformer，修改 `TileInfusionMatrix.func_145845_h()` 的 `countDelay` 读取或在方法头插入调用；
- 备选：MixinBootstrap / UniMixins，如果整合包环境允许；
- 兜底：`WorldTickEvent` 扫描祭坛，用反射设置 `countDelay`；不推荐，性能和兼容性差。

伪代码（ASM 目标）：

```text
在 TileInfusionMatrix.updateEntity() 开头插入：
  if (server && active && crafting) {
      countDelay = max(1, 10 / multiplier);
  }
```

#### 稳定度劫持

- 在 `craftCycle()` 的每个 RETURN 前设置 `instability`：

```text
VANILLA -> 不改
BONUS   -> instability = max(0, instability - bonus)
FORCE   -> instability = clamp(value, 0, 25)
ALWAYS_STABLE -> instability = 0
ALWAYS_UNSTABLE -> instability = 25
```

- 在 `craftingStart()` 的 RETURN 也设置一次，避免开局 `instability = symmetry + recipeInstability` 太高；
- 写入后 `func_70296_d()` 会标记 dirty；GUI 同步需要测试。

### 4.7 TC4 的 API-only 方案

TC4 只有：

```java
IInfusionStabiliser:
  boolean canStabaliseInfusion(World, int x, int y, int z);
```

可以做一个稳定器方块，让 `canStabaliseInfusion` 返回 true；`getSurroundings` 会给 `symmetry += 0.1`。

- 只能增加稳定度，不能加速，不能强制值；
- 效果比 TC6 的 `IInfusionStabiliserExt` 弱，因为 TC4 没有“稳定度数值”接口。

---

## 五、TC4 vs TC6 对比

| 项目 | TC6 BETA26 | TC4 4.2.3.5 |
|---|---|---|
| 祭坛类 | `thaumcraft.common.tiles.crafting.TileInfusionMatrix` | `thaumcraft.common.tiles.TileInfusionMatrix` |
| tick 方法 | `func_73660_a` → `update` | `func_145845_h` → `updateEntity` |
| 速度字段 | `private int countDelay`、`private int cycleTime` | `private int countDelay` |
| 稳定度字段 | `public float stability`、`public int stabilityCap`、`public float stabilityReplenish` | `public int instability`、`public int symmetry` |
| 稳定度语义 | 越高越稳，范围 -100..25 | 越低越稳，范围 0..25 |
| 失败判定 | `stability < 0 && rand.nextInt(1500) <= abs(stability)` | `instability > 0 && rand.nextInt(500) <= instability` |
| 稳定度 API | `IInfusionStabiliserExt` 可加稳定度 | `IInfusionStabiliser` 只能布尔判定 |
| 加速 API | 无；靠 `matrixSpeed` 方块或 Mixin | 无；只能改 `countDelay` |
| 推荐实现 | Mixin | coremod/ASM（或 Mixin 引导） |
| 难度 | 中高 | 高 |

---

## 六、建议的产品形态

> 以下功能都作为 **Infinity What 内的可选 TC 集成**开发，不改变 mod 名称、mod id、包名和 2.1.0b 版本。
>
> 有 Thaumcraft 时才注册/启用；没有 Thaumcraft 时核心不加载相关类。

### 6.1 第一阶段：范围调节器

先做一个 **序理攫扼台（Ordo Usurpatory Matrix）**：

- 方块名：`序理攫扼台`
- 英文名：`Ordo Usurpatory Matrix`
- 方块 id：`ordo_usurpatory_matrix`
- 两个设置：
  - `speedMultiplier`：1x–`ordoMatrixMaxSpeed`（默认 10）；
  - `stabilityMode`：VANILLA / FORCE / ALWAYS_STABLE / ALWAYS_UNSTABLE；
- 作用方式：放在祭坛附近或祭坛结构内，自动绑定范围内的注魔祭坛；
- 默认开启（`thaumcraft.enableOrdoUsurpatoryMatrix`），只有检测到 TC 时才注册方块；
- 无容器 GUI，右击打开；修改通过专用网络包同步，服务器再次钳制数值。

#### 6.1.1 行为规格（按当前理解）

**放置与绑定**

- 默认作用半径：8 格（可配置 2–32），按方块中心的三维距离计算；
- 每 20 tick 扫描半径内的 `TileInfusionMatrix`；
- 结构模式优先（祭坛 3×3 footprint 内 / 矩阵上方 dy −1..+2），其次距离最近；
- 如果范围内没有祭坛，显示“未绑定”，继续定期扫描；
- 不要求替换祭坛结构方块；放在祭坛旁边、上方、内部空位都可以；
- 如果多个序理攫扼台覆盖同一个祭坛：结构模式优先于范围模式；同模式时距离最近者生效，其余台不会写入；
- 绑定关系保存在方块实体里用于 GUI 显示；真正的控制状态由 server-side manager 持有。

**自动劫持**

- 绑定成功后，每个 tick 把当前设置应用到祭坛：
  - TC6：`countDelay`、`stability`；
  - TC4：`countDelay`、`instability`；
- 默认值：`speedMultiplier = 1`、`stabilityMode = VANILLA`；
  - 也就是说，放下去会“接管”，但默认不改变数值；
  - 玩家通过 GUI 修改后才真正生效。

**玩家修改**

- 右击序理攫扼台打开 GUI（客户端 `GuiScreen`，无容器）；
- GUI 显示：
  - 绑定的祭坛坐标（未绑定时显示“未绑定祭坛”）；
  - 速度倍率（1x–配置上限，步进 0.5）；
  - 稳定度模式与数值（数值按钮只在 FORCE 模式可用）；
  - “重置”和“完成”按钮；
- 修改后立即通过 `SetOrdoSettingsMessage` 发送，服务器校验玩家距离并钳制后写入；
- 不需要拆掉重放。

**拆除/释放**

见 6.1.2 的“只停止覆盖 / 注魔中拆除”。实现上由 control state manager 负责：

- 拆除方块只把状态标记为 `releaseWhenIdle`，不主动写任何祭坛默认值；
- 祭坛不在注魔时立即移除状态（停止覆盖）；
- 祭坛正在注魔时继续应用当前设置，直到 `crafting == false` 再移除；
- `countDelay` 不需要手动复位：TC 自己在 `craftCycle()` / `getSurroundings()` 里会写回原值；
- `stability` / `instability` 也不需要手动复位：TC 自己的回补/重算会恢复。

**无 TC 时**

- 序理攫扼台只在检测到 Thaumcraft 时注册；
- 没有 TC 时不注册方块、不显示创造标签、不加载 TC 相关类；
- 配方/研究/战利品不能引用未注册方块，否则会留下缺失数据；第一版可以先不做静态配方，或用代码条件注册。

**多祭坛/多台**

- 每个祭坛只接受一个最近的序理攫扼台；
- 每个序理攫扼台只绑定一个最近的祭坛；
- 不叠加倍率/稳定度；
- 多个台覆盖同一祭坛时，非最近的台显示“被占用”，不生效。

#### 6.1.2 已确认的决策

1. **放置方式：两者都支持**
   - 范围模式：祭坛半径 8 格内，绑定最近祭坛；
   - 结构模式：放在祭坛 3×3 footprint 内 / 中央矩阵上方，优先绑定该祭坛；
   - 不替换祭坛的柱子/基座，不改变 `validLocation()` 的多方块验证；
   - 如果放在柱子位置导致祭坛失效，不算“结构模式”支持；第一版不做“替换柱子”的特殊方块。

2. **拆除复位：只停止覆盖**
   - 拆除时不主动写 `stability=0` / `instability=0` / `countDelay=base`；
   - 只停止每 tick 的覆盖，让 TC 自己重算/恢复；
   - 这样可以避免“拆除瞬间把正在注魔的祭坛打崩”。

3. **注魔中拆除：等本次注魔结束后再释放**
   - 如果祭坛正在 `crafting`，拆除后不要立即停止覆盖；
   - 保持当前设置直到 `crafting == false`；
   - 然后移除控制状态，停止覆盖，不做主动数值复位；
   - 如果祭坛不在注魔，拆除后立即停止覆盖。

4. **实现含义**
   - 不能只靠方块实体自己 tick；方块被拆掉后实体就没了；
   - 需要一个 server-side **control state manager**（按维度 + 祭坛坐标保存控制状态）；
   - 方块实体负责注册/更新控制状态；
   - 拆除时把状态标记为 `releaseWhenIdle`；
   - 全局 tick 控制器继续应用设置，直到祭坛 `crafting == false`，然后删除状态；
   - 跨区块卸载需要考虑 `WorldSavedData` 或 capability 持久化；第一版可以先只处理已加载祭坛。

### 6.2 第二阶段：每祭坛配置

- 给调节器加 GUI；
- 用 `BlockPos -> Settings` 的 map（server-side）关联祭坛；
- Mixin/ASM 读取当前祭坛的设置；
- 客户端同步设置与状态；
- 范围可视化（选中祭坛高亮）。

这一阶段复杂度明显上升，建议先不做。

### 6.3 备选：无 Mixin 的温和方案

- 只做稳定器方块：
  - TC6：实现 `IInfusionStabiliserExt`，`getStabilizationAmount` 返回配置值；
  - TC4：实现 `IInfusionStabiliser`，返回 true；
- 优点：不碰祭坛内部；兼容性好；
- 缺点：不能加速、不能强制值、不能永远稳定/不稳定。

如果用户只是“提高稳定度”，这个方案足够；但“直接劫持”必须 Mixin/ASM。

### 6.4 已实现：1.12.2 / TC6 与 1.7.10 / TC4

#### 6.4.1 文件位置

| 版本 | 集成包 | 方块 | 方块实体 | GUI | 网络包 |
|---|---|---|---|---|---|
| 1.12.2 / TC6 | `integration/thaumcraft6` | `block/OrdoUsurpatoryMatrixBlock` | `block/entity/OrdoUsurpatoryMatrixTileEntity` | `client/gui/GuiOrdoUsurpatoryMatrix` | `network/SetOrdoSettingsMessage` |
| 1.7.10 / TC4 | `integration/thaumcraft4` | 同名 | 同名 | 同名 | 同名 |

两个版本都保持 `infwhat` / `com.bandybus.infwhat` / `2.1.0b`。

#### 6.4.2 反射契约（javap 实测）

TC6 `thaumcraft.common.tiles.crafting.TileInfusionMatrix`：

| 字段 | 修饰符 | 用途 |
|---|---|---|
| `crafting` | public boolean | 判断注魔中 |
| `countDelay` | private int | 加速写入点 |
| `cycleTime` | private int | `countDelay` 基数 = `cycleTime / 2` |
| `stability` | public float | 稳定度写入点 |
| `stabilityCap` | public int | 稳定度上限 / ALWAYS_STABLE 值 |

TC4 `thaumcraft.common.tiles.TileInfusionMatrix`：

| 字段 | 修饰符 | 用途 |
|---|---|---|
| `crafting` | public boolean | 判断注魔中 |
| `instability` | public int | 不稳定度写入点（0–25） |
| `countDelay` | private int | 加速写入点（默认 10） |

#### 6.4.3 tick 时序（字节码实测）

TC6 `func_73660_a()`：

1. `count++`
2. 仅当 `checkSurroundings` 为 true 时调用 `getSurroundings()`（会重算 `cycleTime`、`countDelay`）
3. 客户端只做特效
4. `active && crafting && count % countDelay == 0` → `craftCycle()`

TC4 `func_145845_h()` 同构，只是没有 `cycleTime`，构造函数写 `countDelay = 10`。

结论：写入放在 `TickEvent.WorldTickEvent` 的 **START**，一定早于祭坛自己的 tick；`craftCycle()` 结束后写回的值会在下一 tick 被重新覆盖，所以加速持续有效。稳定度在 **END** 再写一次，才能压住 TC 本 tick 内的回补/损失。

1.12.2 的 `onPreWorldTick` 在 `worldserver.tick()` 之前、`onPostWorldTick` 在之后；1.7.10 的调用点相同（`MinecraftServer` 里 `onPreWorldTick` → `WorldServer.tick()` → `onPostWorldTick`）。

#### 6.4.4 静态审查发现并修复的问题（根因）

| 问题 | 根因（实测证据） | 修复 |
|---|---|---|
| 方块掉落列表不可变 | 1.12.2 `Block.dropBlockAsItemWithChance` 调用旧版 `getDrops(List)`，旧版默认实现转调 `getDrops(NonNullList)`；`Collections.singletonList` 不允许第三方 `HarvestDropsEvent` 追加掉落 | 改写 `getDrops(NonNullList, ...)`，两个入口都覆盖且列表可变 |
| 透明/非满方块标记 | `block/cube_all` 是满方块模型；`isOpaqueCube`/`isFullCube` 返回 false 会造成相邻面剔除与光照异常 | 删除两个重写，使用 `Block` 默认 `true` |
| 重复创建方块实体 | 1.12.2 `Block.createTileEntity` 默认回退到 `ITileEntityProvider.createNewTileEntity` | 删除多余的 `createTileEntity` 重写 |
| 拆除误伤其他维度 | `release()` / `unbind()` 只比较坐标，没有比较维度 | 增加 `dimension` 匹配 |
| 重放方块继承 release 标记 | 同坐标的新方块会让旧 `ControlState.releaseWhenIdle` 继续为 true | 同一控制器再次绑定成功时清除 `releaseWhenIdle` |
| 换世界残留状态 | `STATES` 是静态表，单人切换存档会保留旧祭坛坐标 | 监听 `WorldEvent.Unload`，按维度清理 |
| 客户端可发 NaN/Infinity | `setSettings` 只做 min/max，NaN 会穿透 | NBT/网络读写时先拒绝 NaN/Infinity |
| GUI 绑定文本压住按钮 | 绑定坐标绘制在 `top+120`，按钮在 `top+126` | 按钮下移到 `top+140`，文本放到 `top+124` |
| GUI 数值按钮在非 FORCE 模式仍可点 | 数值只在 FORCE 生效 | 非 FORCE 时 `button.enabled = false` |
| 1.7.10 注册 Class 无效 | 1.7.10 `EventBus.register(Object)` 用 `target.getClass()` 扫描，没有 `Class` 分支；传 `Class` 会静默注册 0 个处理器 | 改为注册 `ThaumcraftAltarControlManager.INSTANCE`，处理器改为实例方法 |
| 1.7.10 包处理线程不安全 | 1.7.10 没有 `MinecraftServer.addScheduledTask`，网络回调在 netty 线程 | 包处理器只入队 `ConcurrentLinkedQueue`，在 `WorldTickEvent.START` 于服务器线程消费 |
| 1.7.10 未启用时队列泄漏 | 集成未激活时没人消费队列，请求会一直持有玩家引用 | 处理器先检查 `ThaumcraftIntegration.isActive()` |
| TC4 稳定度域错误 | TC4 `instability` 只有 0–25，GUI 却允许 −100..100 | 1.7.10 配置上限改为 1–25（默认 25），GUI/方块实体都按 0..上限收敛 |

#### 6.4.5 其它已核对的事实

- 1.12.2 注册顺序：`GameData.fireCreateRegistryEvents()` → 所有 mod 的 `preInit`（配置在此加载）→ `RegistryEvent.Register<Block/Item>`；所以按配置条件注册是安全的。
- 1.12.2 方块实体同步：`World.notifyBlockUpdate` → `ServerWorldEventHandler.notifyBlockUpdate` → `PlayerChunkMap.markBlockForUpdate` → `PlayerChunkMapEntry.blockChanged` → 下一 tick 的 `sendBlockEntity(getUpdatePacket())`。
- 1.12.2 的 `FMLCommonHandler.bus()` 就是 `MinecraftForge.EVENT_BUS`；1.7.10 的 `WorldTickEvent` 只发在 `FMLCommonHandler.bus()`，`WorldEvent.Unload` 只发在 `MinecraftForge.EVENT_BUS`。
- TC4 的 mod id 是 `Thaumcraft`（大写 T），1.7.10 `Loader.isModLoaded` 区分大小写。
- 1.12.2 `Block.getTranslationKey()` = `"tile." + key`，`ItemBlock` 直接复用方块的 key，所以 `tile.infwhat.ordo_usurpatory_matrix.name` 是正确语言键。
- 1.7.10 `S35PacketUpdateTileEntity` 用 `getNbtCompound()`；1.12.2 用 `SPacketUpdateTileEntity#getNbtCompound()`。

#### 6.4.6 已知限制（未在本次实现）

- GUI 采用客户端乐观值：多人服务器上若客户端与服务端配置上限不同，界面显示可能与实际生效值不同（重新打开界面会显示同步后的值）。
- 控制状态只在内存中，跨服务器重启不保留；重启后绑定由方块实体重新建立，符合“只停止覆盖”的语义。
- 方块没有合成配方/研究，当前只能通过创造模式或外部手段获得。
- 未做“当前实际 `countDelay` / `stability`”的实时显示。
- 加速会同时覆盖 TC 自己的“慢阶段”（TC6 `craftCycle` 里的 `countDelay = cycleTime`、TC4 里的 `countDelay = 20`），这是加速功能的预期效果，但也意味着这些阶段节奏不再按原版。

---

## 七、风险清单

1. **SRG / 映射**
   - TC6 `func_73660_a`、`craftCycle`、`func_70296_d` 在开发/生产环境名字不同；
   - 需要 Mixin refmap / ForgeGradle mappings；
   - TC4 `func_145845_h` 需要 stable_12 映射。

2. **私有字段**
   - `countDelay`、`cycleTime` 私有；Mixin 要 `@Shadow`；
   - TC4 ASM 要处理字段访问/插入调用。

3. **多 RETURN**
   - `craftCycle` 多个返回点；`@At("RETURN")` 要覆盖所有；
   - 否则某些阶段（要素不足、物品阶段）不会强制稳定度。

4. **客户端/服务端**
   - 加速/稳定度主要在服务端；
   - GUI 数值来自 `writeSyncNBT`；强制值后可能不同步；
   - 需要测试单人/专用服务器。

5. **要素供应**
   - 加速后 `craftCycle` 更频繁，要素消耗更快；
   - 如果要素不足，TC 会扣稳定度；强制稳定可以掩盖问题，但会造成“假稳定”；
   - 需要提示/配置。

6. **附属冲突**
   - 附属可能也改祭坛/稳定度；
   - Mixin 优先级/兼容性要测试；
   - TC6 附属可能实现 `IInfusionStabiliserExt`，与强制稳定度叠加。

7. **TC4 工具链**
   - 1.7.10 ForgeGradle 1.2、Java 8、coremod/ASM；
   - Mixin 不是默认能力；
   - 需要单独的构建/测试环境。

8. **许可证**
   - TC 闭源；Mixin/ASM 目标可以，但不要打包/分发 TC 代码；
   - `_analysis` 反编译产物不进仓库。

9. **数据文件**
   - 调节器方块需要配方/研究/战利品；
   - TC4/6 的研究条目格式不同；独立模块更容易管理。

---

## 八、测试计划

### 8.1 TC6 原型

| 测试 | 内容 |
|---|---|
| 基础启动 | 无调节器/有调节器，TC 存在/不存在 |
| 加速 | 1x / 2x / 5x / 10x，原版注魔配方 |
| 要素供应 | 充足/不足时加速，是否跳过阶段、是否扣稳定度 |
| 稳定度 | Vanilla / Bonus / Force / Always stable / Always unstable |
| 失败事件 | 强制不稳定时是否触发弹物品/伤害/爆炸 |
| 保存/加载 | 退出重进后设置/稳定度是否保留 |
| 服务器 | 单人 + 专用服务器，客户端 GUI 是否同步 |
| 附属 | Thaumic Additions / Thaumic Energistics 等注魔配方 |
| 移除 | 移除本 mod 后祭坛是否恢复正常 |

预计：**10–15 轮**（TC6 原型）。

### 8.2 TC4 原型

| 测试 | 内容 |
|---|---|
| 基础启动 | 无调节器/有调节器，TC 存在/不存在 |
| 加速 | 1x / 2x / 5x，原版注魔配方 |
| 稳定度 | 0 / 自定义 / 25，失败概率 |
| 失败事件 | 不稳定时弹物品/伤害 |
| 保存/加载 | 退出重进 |
| 服务器 | 单人 + 专用服务器 |
| 附属 | Thaumic Tinkerer / Forbidden Magic / Gadomancy 等 |
| 移除 | 移除本 mod 后祭坛是否恢复 |

预计：**15–20 轮**（TC4 原型，工具链更重）。

### 8.3 总计

- 只做 TC6：10–15 轮；
- TC4 + TC6：25–35 轮；
- 每增加一个会改注魔/稳定度的附属：+2–4 轮；
- 每祭坛 GUI + 多人同步：再 +5–8 轮。

---

## 九、结论：可以开始开发了吗

**静态研究已经够了，可以开始开发。**

建议的开发顺序：

1. **TC6 / 1.12.2 原型**
   - 建 Forge 1.12.2 工程；
   - 加 Mixin（或先做 tick handler 验证思路）；
   - 目标：`speedMultiplier` + `stabilityMode` 全局配置；
   - 不做每祭坛 GUI。

2. **TC4 / 1.7.10 原型**
   - 建 Forge 1.7.10 工程；
   - 先确认 coremod/ASM 或 MixinBootstrap 可用；
   - 目标：同样的 `countDelay` / `instability` 控制。

3. **最后再做 UI/配置复制**
   - 调节器方块；
   - 范围/每祭坛配置；
   - 与 Infinity What 的配置风格统一。

### 开发前还缺什么

- `Forge1.12.2/` 和 `Forge1.7.10/` 目前是空的，需要放入对应 MDK 或可构建工程；
- JDK 8；
- TC6 + Baubles、TC4 + Baubles 的测试实例；
- 要测试的附属 jar；
- 如果要 Mixin：TC6 的 MixinBootstrap/refmap 配置；TC4 的 coremod/ASM 或 Mixin 引导。

### 不建议现在做

- 不要先做“每祭坛 GUI + 跨维度同步”；
- 不要先做“灵气（vis）”；
- 不要先做“无限要素罐”；
- 先把加速/稳定度这两个 hook 打通，再扩功能。

---

## 附录：分析产物路径

```text
_analysis/
├─ tc6_classes/                         # 从 BETA26 jar 提取的关键类
├─ tc6_decompiled/.../TileInfusionMatrix.java
├─ tc4_classes/                         # 从 4.2.3.5 jar 提取的关键类
└─ tc4_decompiled/.../TileInfusionMatrix.java
```

映射文件在临时分析目录中，已确认：

- `func_73660_a -> update`（TC6 / stable_39）
- `func_145845_h -> updateEntity`（TC4 / stable_12）

> 再次提醒：`_analysis` 里的反编译代码只用于兼容性研究，不提交、不打包、不公开分发。
