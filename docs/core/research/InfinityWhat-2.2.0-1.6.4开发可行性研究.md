# Infinity What 2.2.0 — Minecraft 1.6.4 开发可行性研究

> 研究日期：2026-11-15
> 范围：只做 API 与开发路径研究，不改代码、不新建 1.6.4 工程。
> 判定口径：**已验证** = 直接来自 Forge 1.6.4 jar 或对应 mod 的 1.6.4 源码；**待复核** = 结论合理，但落地前必须用实际 1.6.4 mod jar 再确认。

---

## 0. 结论摘要

先回答你的判断：**“1.6.4 只能靠和其他 mod 联动”并不准确。**

1.6.4 的 Forge 9.11.1.x 已经提供了**完整的通用流体 API**：

- `net.minecraftforge.fluids`：`Fluid`、`FluidStack`、`FluidRegistry`、`FluidContainerRegistry`、`FluidTank`、`FluidTankInfo`、`IFluidHandler`、`IFluidTank`、`IFluidContainerItem`、`IFluidBlock`、`BlockFluidBase`、`BlockFluidClassic`、`TileFluidHandler` 等。
- 同时还保留了旧的 `net.minecraftforge.liquids`：`LiquidStack`、`LiquidTank`、`ITankContainer`、`ILiquidTank`、`LiquidContainerRegistry`、`LiquidDictionary`、`IBlockLiquid`。

所以 1.6.4 的实际格局是：

- **物品侧**：`IInventory` / `ISidedInventory` 是通用接口。BuildCraft 物品管、原版漏斗、Thermal Expansion 物品管、AE 存储总线等都识别。
- **流体侧**：Forge 新流体 API 是通用接口。BuildCraft 4.2.2 的流体管、Tinkers' Construct 的排液口等直接使用 `IFluidHandler`；旧 mod 可能仍用 `ITankContainer` / `LiquidStack`。
- **核心功能**：内部储罐、GUI 桶/容器交互、速率/红石/批量、物品输出，都可以独立实现，不需要任何第三方 mod。
- **自动化**：只要目标 mod 使用 Forge `IFluidHandler`（BC 4.2.2、TiC 已验证；TE3 高概率），就不需要为它写专属代码。
- **真正需要专属适配的**：IC2 的 EU、AE1 的物品存储、Thaumcraft 4 的源质、GregTech 4 的自有流体/能量系统。这些是“可选扩展”，不是核心前提。

因此，1.6.4 的合理定位是：

> **核心可独立，自动化靠 Forge 通用接口，特殊 mod 做可选适配。**

最大的风险不是 API，而是：

1. 1.6.4 的旧构建工具链（JDK 8、旧 Gradle/ForgeGradle、reobf、MCP 映射）。
2. 1.6.4 生态里“新 `fluids` / 旧 `liquids`”两套 API 并存，必须决定兼容策略。
3. 部分 mod 的流体接口并不是 Forge 标准接口，需要逐 jar 复核。

---

## 1. 研究依据（真实 API 验证）

### 1.1 Forge 1.6.4 universal jar

研究使用：

- `forge-1.6.4-9.11.1.1345-universal.jar`（1.6.4 线最新 universal）
- 官方下载页：<https://files.minecraftforge.net/net/minecraftforge/forge/index_1.6.4.html>
- Maven：<https://maven.minecraftforge.net/net/minecraftforge/forge/1.6.4-9.11.1.1345/>

`jar tf` 已确认存在以下包：

```text
net/minecraftforge/fluids/
  Fluid.class
  FluidStack.class
  FluidRegistry.class
  FluidContainerRegistry.class
  FluidTank.class
  FluidTankInfo.class
  IFluidHandler.class
  IFluidTank.class
  IFluidContainerItem.class
  IFluidBlock.class
  BlockFluidBase.class
  BlockFluidClassic.class
  BlockFluidFinite.class
  ItemFluidContainer.class
  TileFluidHandler.class
  FluidEvent.class
  FluidIdMapPacket.class
  RenderBlockFluid.class

net/minecraftforge/liquids/
  LiquidStack.class
  LiquidTank.class
  ITankContainer.class
  ILiquidTank.class
  LiquidContainerRegistry.class
  LiquidDictionary.class
  IBlockLiquid.class
  LiquidEvent.class
```

结论：**1.6.4 不是“没有流体 API”，而是“新 API 已出现、旧 API 仍保留”的过渡版本。**

### 1.2 `IFluidHandler` 精确签名（javap）

```java
public interface IFluidHandler {
    int fill(ForgeDirection from, FluidStack resource, boolean doFill);
    FluidStack drain(ForgeDirection from, FluidStack resource, boolean doDrain);
    FluidStack drain(ForgeDirection from, int maxDrain, boolean doDrain);
    boolean canFill(ForgeDirection from, Fluid fluid);
    boolean canDrain(ForgeDirection from, Fluid fluid);
    FluidTankInfo[] getTankInfo(ForgeDirection from);
}
```

### 1.3 `FluidStack` / `FluidRegistry` / `FluidContainerRegistry`

`FluidStack` 的关键字段与方法：

```java
public class FluidStack {
    public int fluidID;
    public int amount;
    public NBTTagCompound tag;

    public FluidStack(Fluid fluid, int amount);
    public FluidStack(int fluidID, int amount);

    public static FluidStack loadFluidStackFromNBT(NBTTagCompound tag);
    public NBTTagCompound writeToNBT(NBTTagCompound tag);

    public final Fluid getFluid();
    public FluidStack copy();
    public boolean isFluidEqual(FluidStack other);
    public boolean containsFluid(FluidStack other);
}
```

`FluidRegistry`：

```java
public static final Fluid WATER;
public static final Fluid LAVA;

public static boolean registerFluid(Fluid fluid);
public static boolean isFluidRegistered(String name);
public static Fluid getFluid(String name);
public static Fluid getFluid(int fluidID);
public static String getFluidName(FluidStack stack);
public static int getFluidID(String name);
public static FluidStack getFluidStack(String name, int amount);
public static Fluid lookupFluidForBlock(Block block);
```

`FluidContainerRegistry`：

```java
public static final int BUCKET_VOLUME;

public static boolean registerFluidContainer(FluidStack fluid, ItemStack filled, ItemStack empty);
public static boolean registerFluidContainer(Fluid fluid, ItemStack filled, ItemStack empty);
public static FluidStack getFluidForFilledItem(ItemStack stack);
public static ItemStack fillFluidContainer(FluidStack fluid, ItemStack empty);
public static boolean isEmptyContainer(ItemStack stack);
public static boolean isFilledContainer(ItemStack stack);
```

`Fluid` 的显示相关方法：

```java
public final String getName();
public final int getBlockID();
public String getLocalizedName();
public int getColor();
public Icon getStillIcon();
public Icon getFlowingIcon();
```

> 1.6.4 的 `Icon` 是 `net.minecraft.util.Icon`，不是 1.7.10 的 `IIcon`。

### 1.4 旧液体 API `ITankContainer`（同样在 Forge 1.6.4 中）

```java
public interface ITankContainer {
    int fill(ForgeDirection from, LiquidStack resource, boolean doFill);
    int fill(int tankIndex, LiquidStack resource, boolean doFill);
    LiquidStack drain(ForgeDirection from, int maxDrain, boolean doDrain);
    LiquidStack drain(int tankIndex, int maxDrain, boolean doDrain);
    ILiquidTank[] getTanks(ForgeDirection from);
    ILiquidTank getTank(ForgeDirection from, LiquidStack resource);
}
```

这就是兼容策略的关键：**如果 TE 同时实现 `IFluidHandler` 和 `ITankContainer`，就能覆盖 1.6.4 新旧两代 mod 的流体接口。** 两者桥接到同一个内部 `FluidTank` 即可，不需要两套存储。

### 1.5 BuildCraft 4.2.2 源码验证

来源：<https://github.com/BuildCraft/BuildCraft/tree/4.2.2>

`common/buildcraft/BuildCraftCore.java` 明确声明：

```java
@Mod(
    name = "BuildCraft",
    version = Version.VERSION,
    useMetadata = false,
    modid = "BuildCraft|Core",
    acceptedMinecraftVersions = "[1.6.4,1.7)",
    dependencies = "required-after:Forge@[9.11.1.953,)"
)
```

并且源码直接使用：

```java
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;
```

已验证的联动点：

- `TileTank`、`TileGenericPipe` 直接 `implements IFluidHandler`。
- `PipeTransportFluids` 对相邻方块执行：
  ```java
  if (entity instanceof IFluidHandler) {
      int filled = ((IFluidHandler) entity).fill(side.getOpposite(), liquid, true);
  }
  ```
- `PipeTransportItems` 使用 `net.minecraft.inventory.IInventory` / `ISidedInventory`。
- `IPipeConnection` / `IPipeTile` 只用于 BuildCraft 自己的管道连接覆写，不是流体传输的必要条件。

结论：**我们的方块实体只要实现 `IFluidHandler`，BuildCraft 4.2.2 的流体管就能识别并向它注入/抽取；物品则实现 `IInventory`/`ISidedInventory`。**

### 1.6 Tinkers' Construct 1.6.4 源码验证

来源：<https://github.com/SlimeKnights/TinkersConstruct/tree/1.6.4_final>

已验证：

- `SmelteryComponent`、`LavaTankBlock` 等使用 `net.minecraftforge.fluids.FluidStack`、`IFluidHandler`、`FluidContainerRegistry`。
- `LavaTankBlock` 直接调用 `FluidContainerRegistry.getFluidForFilledItem(...)`。
- 自带 `cofh.api.energy.IEnergyContainerItem`、`ic2.api.item.*`、`powercrystals.minefactoryreloaded.api.*`、WAILA API，说明 1.6.4 的跨 mod API 生态是真实存在的。

结论：**TiC 的排液/储罐可以和 Forge `IFluidHandler` 对接；不需要 TiC 专属代码。**

---

## 2. 1.6.4 API 基线（与后续版本对比）

| 能力 | 1.6.4 | 1.7.10 | 现代版本（1.20+） |
|---|---|---|---|
| 方块/物品注册 | 数字 ID + `GameRegistry.registerBlock` | 数字 ID + `GameRegistry` | `RegistryEvent` / `ResourceLocation` |
| 物品自动化 | `IInventory` / `ISidedInventory` | 同左 | `IItemHandler` + Capability |
| 流体 API | `net.minecraftforge.fluids`（新）+ `net.minecraftforge.liquids`（旧） | `net.minecraftforge.fluids` | `FluidStack` + Capability |
| 流体容器 | `FluidContainerRegistry` + `IFluidContainerItem` | 同左 | `IFluidHandlerItem` |
| 能力系统 | 无 | 无 | Capability |
| 网络 | `Packet250CustomPayload` / FML `IPacketHandler` | 同左 | `SimpleChannel` / `PacketByteBuf` |
| GUI | `IGuiHandler` + `GuiContainer` + `Container` | 同左 | `MenuType` + `Screen` |
| 渲染 | `Icon` / `IconRegister` / `ISimpleBlockRenderingHandler` | `IIcon` / `ModelRegistry` | JSON 模型 / `BakedModel` |
| 配置 | `net.minecraftforge.common.Configuration` | 同左 | `ForgeConfigSpec` |
| 事件 | `@ForgeSubscribe`（Forge bus） | `@SubscribeEvent` | `@SubscribeEvent` |
| 方块实体 tick | `TileEntity.updateEntity()` | 同左 | `BlockEntityTicker` |
| 方块实体同步 | `getDescriptionPacket()` / `onDataPacket()` + `S35PacketUpdateTileEntity` | 同左 | `BlockEntityUpdateS2CPacket` / `BlockEntity` sync |
| 依赖检测 | `cpw.mods.fml.common.Loader.isModLoaded` | 同左 | `ModList` |
| Java | 目标 Java 6/7；构建建议 JDK 8 | Java 7/8 | Java 17/21 |

> 注意：1.6.4 没有 `IItemHandler`、没有 Capability、没有 `FluidRegistry` 之外的流体 capability。物品/流体都靠**接口 instanceof** 识别。

---

## 3. Infinity What 各功能在 1.6.4 的可行性

| 功能 | 1.6.4 实现方式 | 可行性 | 备注 |
|---|---|---|---|
| 无限物品生成器 | 模板槽 + `IInventory` / `ISidedInventory` + `TileEntity.updateEntity()` | 高 | 物品输出可独立工作 |
| 无限流体生成器 | `FluidTank` + `IFluidHandler` + `FluidStack` | 高 | 流体类型用 `FluidRegistry` 解析 |
| 桶/容器交互 | `FluidContainerRegistry` + `IFluidContainerItem` | 高 | 原版桶、BC 油桶、TiC 容器等已注册容器可通用 |
| 速率配置 | `Container` 按钮 + 自定义包 | 高 | 无 `PacketByteBuf`，用 `DataOutputStream`/`NBTTagCompound` |
| 面配置 | `ForgeDirection` + `TileEntity` 字段 | 高 | 6 面枚举 |
| 红石模式 | `updateEntity()` + `worldObj.isBlockIndirectlyGettingPowered` | 高 | 高低电平/脉冲 |
| 批量输出 | `TileEntity` 计数器 | 高 | 同现代逻辑 |
| 比较器 | `IInventory` 自动被原版比较器读取；流体比较器需覆写 Block 方法 | 中 | 需确认 1.6.4 `Block` 的比较器方法名 |
| 配置复制器 | `ItemStack` NBT + `onItemUse` | 高 | 与版本无关 |
| 流体 GUI 渲染 | `Fluid.getStillIcon()` + `getColor()` + `GuiContainer` | 高 | 图标为 null 时需 fallback |
| 任意 mod 流体 | `FluidRegistry.getFluid(name)` / `lookupFluidForBlock` | 高 | 流体 ID/名称由 Forge 注册表管理 |
| 流体方块放置 | `BlockFluidBase` / `BlockFluidClassic` | 中 | 只在需要“倒出来”时使用 |
| NBT 存档 | `FluidStack.writeToNBT` / `loadFluidStackFromNBT` | 高 | 直接可用 |
| 客户端同步 | `S35PacketUpdateTileEntity` 或自定义包 | 中 | 需要处理 FluidStack NBT |

### 3.1 物品侧为什么可以独立

- 1.6.4 的物品自动化标准就是 `IInventory` / `ISidedInventory`。
- BuildCraft 4.2.2 的 `PipeTransportItems` 已验证使用 `IInventory` / `ISidedInventory`。
- 原版漏斗、TE3 物品管、AE1 存储总线也以 `IInventory` 为通用入口（AE 的 `IMEInventoryHandler` 是另一套，但相邻 `IInventory` 仍可被接口/导出总线访问）。
- 因此物品生成器不需要任何 mod 依赖就能把物品输出到相邻容器。

### 3.2 流体侧为什么也可以独立

- `FluidTank` 是 Forge 自带的储罐实现，`IFluidHandler` 是 Forge 自带接口。
- `FluidContainerRegistry` 负责“桶/容器 ↔ 流体”的通用转换。
- `IFluidContainerItem` 允许 mod 的容器物品自行实现填充/排空。
- `FluidRegistry` 负责流体 ID/名称/方块映射。
- 所以“储 fluid、显示 fluid、用桶取放、被 BC/TiC 管道识别”都可以只依赖 Forge。

### 3.3 真正离不开第三方 mod 的部分

- **把流体送进只认自家接口的机器**：例如 IC2 的流体单元、GT4 的自有流体管、Railcraft 的自有 tank 接口（如果它不识别 Forge `IFluidHandler`）。
- **把物品送进只认自家存储系统的网络**：例如 AE1 的 ME 网络（需要 `IMEInventoryHandler` 或接口/导出总线）。
- **特殊资源系统**：Thaumcraft 4 的源质、Blood Magic 的生命源质等。
- **能量系统**：IC2 EU、RF（TE3/BC 能量）——如果机器本身不需要能量，可以不做。

---

## 4. 与其他 Mod 的联动矩阵

> “结论”列是当前研究判断；标“待复核”的项，落地前必须用对应 1.6.4 jar 实际 `javap`/反编译确认。

| Mod | 1.6.4 代表版本 | 流体接口 | 物品接口 | 我们需要写的代码 | 结论 |
|---|---|---|---|---|---|
| BuildCraft | 4.2.2 | Forge `IFluidHandler`（已验证） | `IInventory` / `ISidedInventory`（已验证） | 只实现 Forge 接口；可选 `IPipeConnection` | **强兼容** |
| Tinkers' Construct | 1.6.4_final | Forge `IFluidHandler`（已验证） | `IInventory` | 无专属代码 | **强兼容** |
| Thermal Expansion 3 | 3.x | 预期 Forge `IFluidHandler`（Forge 流体 API 源自 TE 线，待 jar 复核） | `IInventory` | 无专属代码 | 高概率 |
| MineFactory Reloaded | 1.6.4 | `FluidRegistry` 已在其 API 中出现（已验证） | `IInventory` | 无专属代码 | 高概率 |
| Railcraft | 8.x | 可能有自家 `ITankManager`；是否兼容 Forge `IFluidHandler` 待复核 | `IInventory` | 可能需要一个 `ITankManager` 适配器 | 待复核 |
| Forestry | 2.3.x | 自有 tank/容器体系，是否兼容 Forge 待复核 | `IInventory` | 容器注册 + 可能的 tank 适配 | 待复核 |
| IndustrialCraft 2 | 2.x experimental | 没有通用流体网络；流体单元是物品 | `IInventory` | 可选 EU `IEnergySink`/`IEnergySource` 适配 | 仅能量/电池适配 |
| Applied Energistics 1 | 1.x | **无流体支持** | `IMEInventoryHandler` / 相邻 `IInventory` | 可选 ME 物品适配 | 物品可，流体不可 |
| Thaumcraft 4 | 4.x | 源质（Essentia）独立系统 | — | 可选 `IAspectContainer` / `IEssentiaTransport` 适配 | 非核心 |
| GregTech 4 | 4.x | 自有流体/EU 系统 | `IInventory`（部分） | 专属适配，工作量大 | 不建议首发 |
| ComputerCraft | 1.5x | — | — | 可选 `IPeripheral` 状态/控制 | 可选 |
| WAILA / NEI | 1.6.4 | — | — | 可选信息显示/配方页 | 可选 |

### 4.1 BuildCraft 4.2.2（已验证）

- 流体：`IFluidHandler`，BC 流体管会向相邻 `IFluidHandler` 注入/抽取。
- 物品：`IInventory` / `ISidedInventory`。
- 可选：`IPipeConnection.overridePipeConnection(PipeType, ForgeDirection)` 用于强制/禁止某面连接。
- 结论：**不需要把 BuildCraft 作为硬依赖**；实现 Forge 接口即可。只有想控制“某面是否允许 BC 管连接”时才需要可选依赖 BC API。

### 4.2 Thermal Expansion 3（高概率）

- `cofh.api.energy` 在 1.6.4 已存在（TiC 源码自带 `cofh.api.energy.IEnergyContainerItem` 可证）。
- TE3 是 Forge 流体 API 的主要推动者之一，其流体管大概率使用 Forge `IFluidHandler`。
- 物品管大概率使用 `IInventory`。
- 待复核：TE3 的 `IFluidHandler`/`IEnergyHandler` 具体接口名与包名。

### 4.3 Tinkers' Construct（已验证）

- 使用 Forge `FluidStack` / `IFluidHandler` / `FluidContainerRegistry`。
- 我们的流体机可以被 TiC 排液口/储罐识别；反过来也可以用 TiC 的熔融液体作为流体类型（只要 `FluidRegistry` 中存在）。

### 4.4 Railcraft / Forestry（待复核）

- 这两个 mod 在 1.6.4 都有自己的液体/储罐体系，可能同时兼容 Forge `IFluidHandler`，也可能只认自家接口。
- 如果只认自家接口，建议做**薄适配层**：
  - Railcraft：实现其 `ITankManager`/`ITankTile`（具体类名待 jar 复核），内部仍读写同一个 `FluidTank`。
  - Forestry：注册其容器/胶囊，或实现其 tank 接口（待复核）。
- 不建议为了它们把核心逻辑改成多套存储。

### 4.5 IC2 / AE1 / Thaumcraft 4 / GT4（特殊系统）

- **IC2**：核心是 EU 能量与电池物品，不是 Forge 流体。若要做“无限 EU”或“EU 缓存”，实现 `ic2.api.energy.tile.IEnergySink` / `IEnergySource`（包名待复核）。流体单元是物品，不是通用流体网络。
- **AE1**：1.6.4 的 AE1 **没有流体存储**，只有物品 ME 网络。物品可通过相邻 `IInventory` 或 `IMEInventoryHandler` 接入；流体无法进 ME。
- **Thaumcraft 4**：源质是独立系统，和 Forge 流体无关。要做只能是“源质生成器/源质罐”的独立适配。
- **GT4**：自有 EU/流体系统，适配成本高；不建议放在首发范围。

---

## 5. 推荐架构

### 5.1 分层

```text
InfwhatCore
  ├─ 机器状态：速率、面配置、红石模式、批量、无限开关
  ├─ 配置复制：ItemStack NBT
  ├─ 物品存储：模板物品 + 输出逻辑
  └─ 流体存储：FluidTank（Forge）
        │
        ├─ ForgeFluidAdapter implements IFluidHandler
        ├─ LegacyLiquidAdapter implements ITankContainer（桥接同一个 tank）
        ├─ ForgeItemAdapter implements IInventory / ISidedInventory
        ├─ Optional: BC IPipeConnection（仅连接控制）
        ├─ Optional: Railcraft/Forestry/IC2/AE/TC 适配器
        └─ GUI: IGuiHandler + Container + GuiContainer
```

### 5.2 关键设计点

1. **只维护一份存储**
   - 内部只保留一个 `FluidTank`（或自定义 `FluidStack` + amount）。
   - `IFluidHandler` 和 `ITankContainer` 都是它的视图，避免两套数据不同步。

2. **物品侧只实现 `IInventory` / `ISidedInventory`**
   - `ISidedInventory` 用于面配置（输出面/输入面）。
   - 如果以后需要 BC 的 `ISpecialInventory`，用可选依赖或反射，不放进核心。

3. **流体侧优先实现 `IFluidHandler`**
   - `fill`：只接受与当前流体相同或空罐；遵守面配置和速率。
   - `drain`：按速率/批量输出；无限模式下不扣内部量。
   - `getTankInfo`：返回 `new FluidTankInfo[]{ tank.getInfo() }`，避免每 tick 分配大对象。

4. **兼容旧 API**
   - `ITankContainer` 的 `fill/drain` 转到 `IFluidHandler` 逻辑。
   - `getTanks` 返回一个 `ILiquidTank` 包装；`getTank` 做匹配。
   - 只在需要兼容旧 mod 时启用；代码量不大，但要注意 `LiquidStack` 与 `FluidStack` 的转换（旧 API 用 itemID/meta，新 API 用 fluidID）。

5. **GUI**
   - `IGuiHandler` 返回 `Container` / `GuiContainer`。
   - 服务端 `Container` 持有 `TileEntity`；客户端通过 `S35PacketUpdateTileEntity` 或自定义包同步 `FluidStack`。
   - 文本/按钮/输入框：1.6.4 没有 `TextFieldWidget` 之外的现代控件；需要自绘或使用 `GuiTextField`（1.6.4 已存在）。
   - 流体图标：`Fluid.getStillIcon()`；颜色：`Fluid.getColor()`；空图标 fallback 到通用液体图标。

6. **方块/物品注册**
   - 数字 ID 从 `Configuration` 读取，避免冲突。
   - `GameRegistry.registerBlock` / `registerTileEntity` / `LanguageRegistry`。
   - 流体 ID 由 `FluidRegistry` 管理，不需要自己分配。

7. **网络**
   - 1.6.4 用 `Packet250CustomPayload` + `IPacketHandler`，或 FML `PacketDispatcher`。
   - 复杂数据建议用 `NBTTagCompound` 序列化后写入 `byte[]`，避免手写字段顺序。
   - 不要依赖 1.7+ 的 `PacketByteBuf`/`SimpleChannel`。

8. **渲染**
   - 方块用 `IconRegister` + `Icon`；流体用 `Fluid.getStillIcon()`。
   - 如果需要世界内流体外观，使用 `BlockFluidBase`/`BlockFluidClassic`。
   - GUI 纹理 256x256；`GuiContainer` 的 `drawTexturedModalRect`。

---

## 6. 分阶段实施建议

### Phase 0：工具链验证（最高优先级）

1.6.4 的构建环境是最大不确定性。必须先做一个最小 “Hello Block” 工程，验证：

- JDK 8 编译。
- 旧 Gradle / ForgeGradle 或 MCP + reobf 流程。
- 生成 jar 能进 1.6.4 客户端 + 服务端。
- 方块/物品/TileEntity/GUI 能注册。

> 具体用哪套 Gradle/ForgeGradle 版本，需要在本机实测，不能直接照搬 1.7.10/1.12.2 的模板。若旧工具链不可用，备选方案是：
> - 使用 JDK 8 + 旧 Gradle 2.x + 对应的 ForgeGradle 1.x/0.9；
> - 或在虚拟机/容器里固定一套可复现的 1.6.4 构建环境；
> - 最后才考虑手工 MCP + reobf 脚本。

### Phase 1：物品生成器 MVP

- `BlockContainer` + `TileEntity` + `IInventory`/`ISidedInventory`。
- 模板槽、无限取出、相邻容器输出、速率/面配置/红石/批量。
- GUI + NBT 存档 + 配置复制器。
- 验收：原版漏斗、BuildCraft 物品管、TE3 物品管（若可用）。

### Phase 2：流体生成器 MVP

- `FluidTank` + `IFluidHandler`。
- 桶/容器交互（`FluidContainerRegistry` + `IFluidContainerItem`）。
- GUI 流体图标/液位/名称。
- `ITankContainer` 兼容层。
- 验收：BuildCraft 4.2.2 流体管、TiC 排液口、TE3 流体管（若可用）。

### Phase 3：自动化联调

- BuildCraft 4.2.2：流体抽出/注入、物品抽出/注入、面连接。
- TiC 1.6.4：熔融液体输入/输出。
- TE3：流体管/物品管（待复核）。
- Railcraft/Forestry：按实际接口补薄适配。

### Phase 4：可选适配

- IC2 EU：`IEnergySink` / `IEnergySource`（如果要做能量功能）。
- AE1：物品 ME 接入（流体不支持）。
- Thaumcraft 4：源质适配（如果要做）。
- ComputerCraft：`IPeripheral` 状态/控制。
- WAILA/NEI：信息显示与配方页。

### Phase 5：收尾

- 本地化、配置说明、ID 冲突处理、专用服务器测试、存档/区块卸载测试。

---

## 7. 风险与未决问题

| 风险 | 影响 | 应对 |
|---|---|---|
| 1.6.4 工具链不可复现 | 无法稳定构建 | Phase 0 先验证；准备 JDK 8 + 旧 Gradle 的隔离环境 |
| ForgeGradle/MCP 版本不匹配 | reobf 失败或运行时 NoSuchMethod | 用最小工程验证；保留手工 reobf 备选 |
| 新旧液体 API 并存 | 部分 mod 只认 `ITankContainer` | TE 同时实现 `IFluidHandler` 与 `ITankContainer`，桥接同一 tank |
| TE3/Railcraft/Forestry 接口不确定 | 联动失败 | 逐 jar `javap`/反编译复核，必要时做薄适配 |
| 数字 ID 冲突 | 方块/物品无法注册 | 全部 ID 走 `Configuration`，提供默认值与冲突提示 |
| 流体图标为 null | GUI/世界渲染异常 | fallback 到通用液体图标/颜色块 |
| 客户端同步不完整 | 液位/流体类型不一致 | 用 `S35PacketUpdateTileEntity` + 自定义包双保险 |
| 1.6.4 mod 测试环境缺失 | 无法验证联动 | 准备一个 1.6.4 测试实例，至少装 BC 4.2.2、TiC 1.6.4、TE3 |
| 许可证 | 不能直接复制 mod 代码 | 只调用公开 API；BC 为 MMPL，注意不要复制实现 |

---

## 8. 结论与建议

1. **1.6.4 不是“只能联动”**：Forge 9.11.1.x 已经提供 `net.minecraftforge.fluids` 全套通用流体 API，物品侧也有 `IInventory`/`ISidedInventory`。核心功能可以独立实现。
2. **自动化也不需要为每个 mod 写专属代码**：只要目标 mod 使用 Forge `IFluidHandler`（BC 4.2.2、TiC 已验证；TE3 高概率），我们的流体机就能被识别。
3. **真正需要专属适配的是特殊系统**：IC2 EU、AE1 物品存储、Thaumcraft 4 源质、GT4 自有流体/能量。这些应作为可选扩展，不进入 MVP。
4. **最大投入在工具链**：1.6.4 的构建环境比 API 难得多。建议先做 Phase 0，再决定是否全面移植。
5. **推荐 MVP 范围**：
   - 物品生成器（完整）。
   - 流体生成器（内部储罐 + GUI + 桶/容器 + `IFluidHandler`）。
   - BuildCraft 4.2.2 + TiC 1.6.4 联动验收。
   - 其余适配按需求后置。

---

## 9. 1.7.10 TC4 联动向下移植评估（1.7.10 → 1.6.4）

结论：**能移植，但不是整套复制。** 1.7.10 的 TC4 联动大约 **70%–80% 的逻辑可以复用**，真正的硬差异只有 2 处接口/物品映射和 1 个必须删除的子模块，其余是 1.6.4/1.7.10 基础 API 的机械改名。

### 9.1 已实际对比的两个 TC4 版本

| 版本 | 来源 | 用途 |
|---|---|---|
| Thaumcraft 4.2.3.5（1.7.10） | `core/Forge Ver/1.7.10/libs/Thaumcraft-1.7.10-4.2.3.5.jar` | 现有联动的编译目标 |
| Thaumcraft 4.1.0g（1.6.4） | FTB Magic World 2 分发文件 `Thaumcraft4.1.0g.jar`（10,651,521 B） | 向下移植的 API 对照 |

以下结论均来自对这两个 jar 的 `javap` 对比，不是凭印象。

### 9.2 硬差异（必须改）

| 项目 | 1.7.10（TC 4.2.3.5） | 1.6.4（TC 4.1.0g） | 处理 |
|---|---|---|---|
| 源质传输接口 | `IEssentiaTransport.takeEssentia(Aspect, int, ForgeDirection)`、`addEssentia(Aspect, int, ForgeDirection)` | `IEssentiaTransport.takeVis(Aspect, int)`、`addVis(Aspect, int)`，**没有 side 参数** | `ArcaneEssentiaEmanatorTileEntity` 的这两个方法改名并去掉 side；面限制继续由 `canOutputTo(side)` 负责 |
| 晶体源质物品 | `ConfigItems.itemCrystalEssence` | **不存在**；对应物是 `ConfigItems.itemWispEssence`，其 `ItemWispEssence implements IEssentiaContainerItem` | 把 `ArcaneMachineHelper` 里所有 `itemCrystalEssence` 换成 `itemWispEssence` |
| 僵尸大脑 | `ConfigItems.itemZombieBrain` | **不存在**；脑子是 `ConfigItems.itemResource` 的 meta 5（`ItemResource` 的 icon 数组第 6 项为 `thaumcraft:brain`） | 灌注配方里改为 `new ItemStack(ConfigItems.itemResource, 1, 5)` |
| 祭坛控制 | `TileInfusionMatrix` 有 `crafting`、`instability`、私有 `countDelay` | **同样有** `crafting`、`instability`、私有 `countDelay`（构造器初始 10，`count % countDelay`） | 反射字段名相同；**加速/稳定性控制都能移植**，只需改事件/ tick 注册 |

### 9.3 1.6.4 基础 API 的机械改名

| 1.7.10 写法 | 1.6.4 写法 |
|---|---|
| `net.minecraftforge.common.util.ForgeDirection` | `net.minecraftforge.common.ForgeDirection` |
| `S35PacketUpdateTileEntity` | `Packet132TileEntityData`（按 MCP 8.11 命名，落地时复核） |
| `@SubscribeEvent` + `TickEvent` | `@ForgeSubscribe` + `ITickHandler`/`TickRegistry`（1.6.4 FML 事件总线） |
| `ItemStack.getMetadata()` / `setMetadata()` | `ItemStack.getItemDamage()` / `setItemDamage()` |
| `IInventory.getInventoryName()` / `isCustomInventoryName()` | `IInventory.getInvName()` / `isInvNameLocalized()` |
| `GuiContainer.fontRendererObj` | 1.6.4 的 `fontRenderer`（落地时按实际反编译确认） |

> `@ForgeSubscribe`、`ITickHandler`、`TickRegistry`、`getInvName` 均已从 BuildCraft 4.2.2（1.6.4）源码验证。

### 9.4 可以原样保留的部分

以下 API 在 TC 4.1.0g（1.6.4）中存在，且与 1.7.10 用法兼容：

- `thaumcraft.api.aspects.Aspect`：`AIR/EARTH/FIRE/WATER/ORDER/ENTROPY/MAGIC/MIND`、`getTag()`、`isPrimal()`。
- `AspectList`：`add`、`size`、`getAspects`、`getAmount`。
- `IAspectContainer`、`IEssentiaContainerItem`：方法签名一致。
- `TileJarFillable.addToContainer(Aspect, int)`：存在。
- `ConfigItems`：`itemShard`、`itemEssence`、`itemResource`、`itemThaumometer`、`itemWandCasting`、`itemWispEssence` 均存在。
- `ItemWandCasting.getMaxVis/getVis/storeVis`：存在。
- `ThaumcraftApi.addArcaneCraftingRecipe(...)`、`ThaumcraftApi.getCraftingRecipes().add(...)`：存在。
- `InfusionRecipe` 构造器与 `matches(ArrayList<ItemStack>, ItemStack, World, EntityPlayer)`：签名一致。
- `ShapedArcaneRecipe` 构造器：一致。
- `ResearchItem`、`ResearchPage`：构造器与 `setParents`/`setPages`/`registerResearchItem` 一致。
- 研究分类/父节点 `ALCHEMY`、`ARTIFICE`、`INFUSION`、`BASICARTIFACE`、`DISTILESSENTIA`：在 4.1.0g 的 `ConfigResearch` 中均存在。

### 9.5 不能移植的部分

- **Thaumic Energistics 集成**：`ThaumicEnergisticsIntegration` 依赖 AE2 时代的 ThE API；1.6.4 是 AE1，没有对应版本。直接删除，不要尝试在 1.6.4 上保留。
- **`craftingFinish(Object, String)`**：1.6.4 是 `craftingFinish(Object)`；现有代码没有调用它，不影响，但如果以后要挂钩需按 1.6.4 签名。
- **`ItemResource`/`ConfigBlocks` 的 metadata**：1.6.4 与 1.7.10 的元数据顺序不一定完全一致。已确认脑子是 `itemResource` meta 5；配方里的 `itemResource` meta 15（primal charm）、`blockCosmeticSolid` meta 4、`blockMetalDevice` meta 0 等，落地时需在 4.1.0g 里逐项核对。

### 9.6 推荐移植范围

**第一优先级（可完整保留）**

- Arcane Aspect Replicator（奥术要素复制器）。
- Arcane Essentia Emanator（奥术源质发散器）+ 罐子补充。
- 奥术工作台配方、灌注配方、研究条目。
- Ordo Usurpatory Matrix 的稳定性控制与祭坛加速（反射字段名相同）。

**第二优先级（机械改名）**

- `IEssentiaTransport` 的 `takeVis`/`addVis` 适配。
- `itemCrystalEssence` → `itemWispEssence`。
- `itemZombieBrain` → `itemResource` meta 5。
- 事件/网络/基础 API 改名。

**直接删除**

- Thaumic Energistics 集成。
- 如果时间有限，祭坛加速可以后置；稳定性控制优先，因为它不依赖 `countDelay` 的额外时序。

### 9.7 结论

> 1.7.10 的 TC4 联动**可以向下移植到 1.6.4**，核心算法、GUI、NBT、配方、研究都能复用；真正要改的是 `IEssentiaTransport` 的两个方法、两个物品映射、祭坛/事件/网络的基础 API。它不是“重写一个联动”，而是“按 1.6.4 API 逐处改名 + 两个物品替换 + 删除 ThE”。

---

## 附录 A：已确认的 1.6.4 API 来源

- Forge 1.6.4 下载页：<https://files.minecraftforge.net/net/minecraftforge/forge/index_1.6.4.html>
- Forge 1.6.4 universal（9.11.1.1345）：
  <https://maven.minecraftforge.net/net/minecraftforge/forge/1.6.4-9.11.1.1345/forge-1.6.4-9.11.1.1345-universal.jar>
- BuildCraft 4.2.2 源码：<https://github.com/BuildCraft/BuildCraft/tree/4.2.2>
- Tinkers' Construct 1.6.4_final 源码：<https://github.com/SlimeKnights/TinkersConstruct/tree/1.6.4_final>

## 附录 B：待复核清单

落地前建议逐个 jar 执行 `javap` / 反编译确认：

- [ ] Thermal Expansion 3：`IFluidHandler`、`IEnergyHandler`/`IEnergyReceiver` 的实际包名与方法。
- [ ] Railcraft 8.x：`ITankManager`/`ITankTile` 是否存在，是否实现 Forge `IFluidHandler`。
- [ ] Forestry 2.3.x：tank/容器接口，是否兼容 Forge `IFluidHandler`。
- [ ] IndustrialCraft 2：`ic2.api.energy.tile.IEnergySink`/`IEnergySource` 的实际签名。
- [ ] Applied Energistics 1：`IMEInventoryHandler`、`IAEItemStack` 的实际签名。
- [ ] Thaumcraft 4：`IAspectContainer`/`IEssentiaTransport` 的实际签名。
- [ ] GregTech 4：自有流体/EU 接口（若决定适配）。
- [ ] 1.6.4 `Block` 的 comparator/redstone 方法名（`getComparatorInputOverride` 等）。
- [ ] 1.6.4 `TileEntity` 的 `getDescriptionPacket` / `onDataPacket` 与 `S35PacketUpdateTileEntity` 构造器。
- [ ] 1.6.4 `Container`/`GuiContainer` 的 `canInteractWith`、`detectAndSendChanges`、`slotClick`（BC 源码已给出方法名，落代码时再复核）。

---

## 附录 C：一句话版本

> 1.6.4 有 Forge 通用流体 API，核心功能不需要第三方 mod；自动化只要对方认 `IFluidHandler`/`IInventory` 就能直接互通。真正要单独适配的是 IC2、AE1、Thaumcraft、GregTech 这类自有系统，以及最麻烦的旧构建工具链。

