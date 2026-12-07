# Infinity What 2.2.0 未冒烟版本清单与冒烟测试点

> 生成日期：2026-11-15
>
> 判定口径：以 `docs/core/development/InfinityWhat-2.2.0-第一阶段实施笔记.md` 的记录为准。“已冒烟”指有明确记录显示已进入游戏/服务器并通过；“未冒烟”指仅构建、未部署、未进游戏，或没有冒烟记录。**本清单不区分此前是否说过“要测/不测/暂缓”**，只要没有冒烟记录就列入。
>
> 现状：工作区共 **128 个版本工程**（Forge 57、Fabric 48、NeoForge 23），其中 **127 个有产物**（Forge 1.10 无可用 MCP 映射、未构建）。截至 2026-11-17，127 个产物已**全部完成冒烟**（`docs/core/verification/InfinityWhat-2.2.0-冒烟分批计划.md` 的 28 组全部通过），并已全量重建为 2.2.0 发行产物。
>
> 本文件第 3 节保留原 63 个版本的逐版本冒烟点；未出现在原表、但有 2.2.0dev 产物的 42 个补录版本见 `docs/core/verification/InfinityWhat-2.2.0-冒烟分批计划.md` 第 4 节。

> 注意：部分分支本地 `build/libs` 仍留着旧版 jar（例如 2.2.0dev / 2.1.x），部署前先执行一次 `gradlew build`，确认产物为 `2.2.0`。**Forge 1.6.4 例外**：它没有可用的 ForgeGradle，构建脚本是 `core/Forge Ver/1.6.4/build/build-164.ps1`（`gradlew build` 只是转发到该脚本），产物为 `build/libs/infwhat-1.6.4-forge-2.2.0.jar`。

---

## 1. 未冒烟统计

| 加载器 | 工程总数 | 有产物 | 已冒烟 | 未冒烟 |
|---|---:|---:|---:|---:|
| Forge | 57 | 56 | 56 | 0 |
| Fabric | 48 | 48 | 48 | 0 |
| NeoForge | 23 | 23 | 23 | 0 |
| **合计** | **128** | **127** | **127** | **0** |

> Forge 1.10 没有 2.2.0dev 产物（无可用 MCP 映射，文档已注明以 1.10.2 覆盖），因此「工程总数」比「有产物」多 1。
> 原清单（63 个）的逐版本冒烟点在第 3 节；补录的 42 个版本与 30 组分批表在 `docs/core/verification/InfinityWhat-2.2.0-冒烟分批计划.md`。

已冒烟版本见附录 A；本轮 105 个版本的逐组通过记录见 `docs/core/verification/InfinityWhat-2.2.0-冒烟分批计划.md`。

---

## 2. 通用冒烟基线（S01–S14）

除非版本行注明“降级”，每个版本都要执行以下 14 项。

| ID  | 功能点       | 操作                                                | 通过标准                                                                                      |
| --- | --------- | ------------------------------------------------- | ----------------------------------------------------------------------------------------- |
| S01 | 加载与注册     | 启动客户端/专用服务器，进入世界；打开创造标签；检查日志                      | 无崩溃、无注册表重复；两台机器与复制器出现在创造标签；名称/tooltip 无 `item.infwhat...` 原始键；日志无 missing model/texture   |
| S02 | 放置、朝向、破坏  | 放置两台机器并旋转朝向；破坏；物品机内放一个模板物品后再破坏                    | 模型/碰撞/朝向正确；掉落自身；物品机额外掉出模板物品；流体机按设计保留或清空（记录实际行为）                                           |
| S03 | 流体机输入     | 水桶右键、管道/储罐输入；开启无限；尝试黑名单流体；手持复制器右键                 | 水进入并显示；无限开关生效；黑名单被拒绝；手持复制器时不打开机器 GUI                                                      |
| S04 | 物品机输入     | 放入物品；开启无限；从槽位抽取；关闭无限后消耗到耗尽                        | 内部只存 1 个模板；无限时抽取不减少；有限时按库存消耗并在耗尽后停止；破坏掉出模板                                                |
| S05 | 输出与每面控制   | 相邻箱子/储罐/管道；IO 页设统一速率；面页设六面不同速率、单面 0；关闭总输出         | 按面和速率输出；单面 0 不输出；总开关立即停止；关面再开恢复上次速率                                                       |
| S06 | GUI 五页与交互 | 主页/IO/面/红石/批量切换；输入框输入/退格/焦点；单位按钮；ESC 后重开          | 页面无重叠/截断；输入框可编辑且服务端校验；按钮状态正确；中英文无缺键                                                       |
| S07 | 单位切换      | 物品 `/t → /s → /min`；流体 `mB/t → B/t → B/s → B/min` | 显示值与实际输出换算正确；切换不改变实际速率；单位是 GUI 本地状态，重开后回到 `/t` 属预期                                        |
| S08 | 红石/脉冲/比较器 | 三种红石模式；脉冲 1/20/12000 tick；比较器读数                   | 信号启停正确；脉冲周期正确；比较器输出符合设计；无信号时默认模式正确                                                        |
| S09 | 批量输出      | 批量 1/8/64/越界；与速率、面、红石组合                           | 每 tick 输出 N 个/桶；越界不写入；组合逻辑正确                                                              |
| S10 | 配置复制器     | 潜行右键复制；右键粘贴；Shift+右键空气清空；类型不匹配；速率超限               | 各模式只复制/粘贴对应字段；不匹配或超限时拒绝且原配置不变；tooltip 正确                                                  |
| S11 | 持久化与旧存档   | 配置后退出重进、重启服务器、卸载区块；用 2.1.x 旧键存档测试                 | 所有配置保留；`OutputRate`/`OutputRateMb`/`OutputRateIndex` 迁移为六面统一值；`InfDataVersion` 幂等；客户端同步正确 |
| S12 | 配置与数据包    | 首次启动生成配置；改无限开关、黑白名单、四键限速；检查配方与掉落                  | `infwhat.toml` 生成且键名正确；开关对已放置机器生效；配方/战利品正确；`pack.mcmeta` 与版本匹配                            |
| S13 | 性能与唤醒     | 目标满/无目标；放置或拆除目标容器；20 台机器同时运行                      | 目标不可用时进入 20 tick 退避；目标变化后下一 tick 重试；TPS 稳定；日志不刷屏                                          |
| S14 | 多人/网络     | 专用服务器 + 客户端；两人同时开 GUI/改配置；断线重连                    | 修改同步；非法包被拒绝；协议版本匹配；重连后状态一致                                                                |

---

## 3. 各版本冒烟点

### 3.1 Forge（原清单 20 个，其中 1.6.4、1.20.4、1.20.6 已通过；补录 28 个见分批计划）

| 版本 | 执行基线 | 本版专属冒烟点 |
|---|---|---|
| 1.6.4（2026-11-15 已通过） | S01–S14 | **未安装 Thaumcraft 时**创造标签只应有 2 台机器 + 配置复制器，不应出现奥术录序晶片/奥术机器（1.6.4 在构造器里注册方块/物品，TC 内容必须延迟构造）；方块/物品**数字 ID**（`config/infwhat.cfg` 的 `ids` 分类，默认方块 3000–3004、物品 30000–30001）；流体走 Forge 9.11.1.1345 的 `IFluidHandler`（`net.minecraftforge.common.ForgeDirection`，不是 `EnumFacing`）；1.6.4 没有 S35 描述包，机器状态走自建 `infwhat` 通道（打开 GUI 发 `OP_REQUEST_SYNC`，服务端回 `OP_SYNC_TILE`，改动后向 64 格内广播）；GUI 纹理按 368×178 / 184×196 自绘，不能用 256 缩放的 `drawTexturedModalRect`；物品过滤器使用数字 id（`"264"` 或 `"264:0"`），不是 `minecraft:diamond`；TC4.1.0g 的 `IEssentiaTransport` 是 `takeVis/addVis`（无 side）、晶体源质对应 `itemWispEssence`、脑子是 `itemResource` meta 5；祭坛加速/稳定性走反射（`countDelay`/`instability`/`crafting`）；**未包含 EU/FE/RF/J 能量系统，也未包含 Thaumic Energistics**；未实现旧 `ITankContainer` 兼容层（只实现 Forge `IFluidHandler`）；创造标签索引用数组长度动态分配，避免覆盖 TC 的 12 号标签；Java 7 兼容（`Collections.sort`，构建带 JDK7 rt.jar） |
| 1.9 | S01–S14 | 旧方向式 `IFluidHandler`（`fill(EnumFacing, FluidStack, boolean)` / `getTankInfo`）与管道/储罐互操作；`ItemStack.stackSize` 下的物品输出计数；`GameRegistry.registerBlock` 的 ItemBlock 是否出现在创造标签并正常掉落；`fontRendererObj` 的 GUI 文本与 `addChatComponentMessage` 的输出提示 |
| 1.10.2 | S01–S14 | `SPacketUpdateTileEntity` 的客户端同步；4 参 `neighborChanged` 的唤醒；`Slot.xPos/yPos` 下槽位点击与 Shift 移动；单参 `sendStatusMessage` 的输出提示 |
| 1.11.2 | S01–S14 | `GameRegistry.register` + 手动 `ItemBlock`；能力式 `IFluidHandler` + `CapabilityFluidHandler`；`IItemHandler.getSlotLimit` 的槽位限制；5 参 `neighborChanged`；`ItemStack.EMPTY` 空槽逻辑 |
| 1.12 | S01–S14 | `IItemHandler` 没有 `isItemValid(slot, stack)`，验证邻居预检 `target.getSlots() > 0` 的降级行为；`GameRegistry.registerTileEntity` 字符串注册与存档重载；未装 Thaumcraft 时联动物品/方块不出现；FG2 产物在 1.12 客户端加载 |
| 1.12.1 | S01–S14 | 同 1.12；额外确认 Forge 14.22.1.2485 的 loader 范围与启动；Thaumcraft 未安装/已安装两种环境的联动门控 |
| 1.13.2 | S01–S14 | `IInteractionObject` + `NetworkHooks.openGui` 的窗口 id/坐标回传；`ExtensionPoint.GUIFACTORY` 客户端工厂；Forge 25 流体 API 为空壳（`FluidStack.getFluid()` 直接 NPE），流体机改为自建水/岩浆储罐（桶进出、无限模式、自定义 NBT，无管道互操作）；`Block.harvestBlock` 掉出模板物品；`isNormalCube` 红石导通；无 DataGen 的手写配方/战利品 |
| 1.14.4 | S01–S14 | `ActionResultType` 交互返回值；`playerDestroy` 掉模板；`TileEntity` 同步包；`pack_format 4` 数据包；无 DataGen 的手写数据 |
| 1.15.2 | S01–S14 | `ActionResultType.sidedSuccess` 的替代逻辑；`TileEntity.load(CompoundNBT)` 单参；`handleUpdateTag`/`onDataPacket` 直接读 tag；`ITextComponent` 文案；`FMLCommonSetupEvent` 无 `enqueueWork`；`pack_format 5` |
| 1.17.1 | S01–S14 | `fmllegacy` 的 `RegistryObject`/`DeferredRegister`/`NetworkRegistry`/`NetworkEvent`/`IContainerFactory`；`BlockEntity.save(CompoundTag)` 存档；`ClientboundBlockEntityDataPacket` 构造器同步；`player.level` 字段 |
| 1.18 | S01–S14 | 直接复用 1.18.2 源码（无 Parchment）：`Capabilities` 物品/流体被管道识别；`SimpleChannel` 握手；`PoseStack` GUI 五页；Forge 38.0.17 启动与 loader 范围 |
| 1.18.1 | S01–S14 | 同 1.18；额外确认 Forge 39.1.2 启动、方块/物品注册名与 1.18 一致 |
| 1.19 | S01–S14 | `CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY` / `CapabilityItemHandler.ITEM_HANDLER_CAPABILITY` 能力查询；内部类改名后的物品能力；`ResourceLocation` 构造器；`enableScissor` 助手下的 GUI 裁剪 |
| 1.19.1 | S01–S14 | 同 1.19；`enableScissor` 原生调用；Forge 42.0.9 启动与网络握手 |
| 1.19.3 | S01–S14 | `EditBox.setFocus`；3 参 `CreativeModeTab.displayItems`；`GuiComponent.blit` 无 tint 重载时的流体四边形绘制；JOML `Matrix4f` 渲染；`ModLoadingContext.registerConfig(..., "infwhat.toml")` 的配置文件名 |
| 1.20 | S01–S14 | Forge 46 下 `ResourceLocation` 构造器；`ModLoadingContext.registerConfig` 配置文件名；`pack_format 15`；1.20.1 近亲但 loader 范围不同，确认启动与网络握手 |
| 1.20.2 | S01–S14 | 无 `codec()` 的 `BaseEntityBlock`：方块状态保存/加载与破坏；`new ResourceLocation`；`ModLoadingContext.registerConfig`；协议 5 的客户端/服务端握手；`playerDestroy` 掉落；`pack_format 18` |
| 1.20.3 | S01–S14 | `codec()`/`simpleCodec` 的方块编解码；`new ResourceLocation`；`ModLoadingContext.registerConfig`；协议 5 握手；`pack_format 22` |
| 1.20.4（2026-11-15 已通过） | S01–S14 | `codec()`/`simpleCodec`；`NetworkHooks` 移除后的 `openMenu(generator, pos)`；`ChannelBuilder` 协议 5；`renderBackground(GuiGraphics, int, int, float)`；`playerDestroy` 掉落；`pack_format 22` |
| 1.20.6（2026-11-15 已通过） | S01–S14 | `HolderLookup.Provider` 的 `saveAdditional/loadAdditional/getUpdateTag`；组件化 `CustomData` 卡片的复制/粘贴/持久化；`useWithoutItem` 与主手复制器判断；`Item.TooltipContext` 提示；1.20.5+ 旧存档迁移；`pack_format 32`；Forge 50 的 ItemStack 流体能力为空，桶交互走直接处理 |

### 3.2 Fabric（原清单 26 个；补录 13 个见分批计划）

> 1.14.4 / 1.15.2 / 1.16.5 没有 Fabric Transfer API：S03/S04 按“原版桶 + 相邻原版 `Container`”降级验收，不要求管道/AE2 互操作。

| 版本 | 执行基线 | 本版专属冒烟点 |
|---|---|---|
| 1.14.4 | S01–S14（S03/S04 降级） | 旧 `fabric-containers-v0` 的菜单/屏幕注册；流体只认水/岩浆桶；物品只推入相邻原版 `Container`；`pack_format 4`；无 Transfer API 下的“目标满/拒绝”提示 |
| 1.15.2 | S01–S14（S03/S04 降级） | 同 1.14.4；`BlockEntity.load(CompoundTag)` 单参存档；`pack_format 5`；菜单/屏幕旧注册路径 |
| 1.16.5 | S01–S14（S03/S04 降级） | 无 `FluidStack`，内部 `Fluid + long mB`；桶只认水/岩浆；物品只推入原版 `Container`；`TickableBlockEntity.tick()`；`RenderSystem.color4f` + 手动绑纹理；`FluidRenderHandlerRegistry` 第一参 `BlockAndTintGetter`；`pack_format 6` |
| 1.17.1 | S01–S14 | 无 `Player.getLevel()`（`player.level` 字段）；`BlockEntity.save(CompoundTag)`；`ClientboundBlockEntityDataPacket` 构造器；Java 16 目标；旧屏幕/菜单降级注册 |
| 1.18 | S01–S14 | `ScreenHandlerRegistry.registerExtended` 注册菜单；`ScreenRegistry.register` 注册屏幕；`FluidVariantRendering.getName` 流体名；`GuiComponent.enableScissor` 尚不存在时的坐标换算 |
| 1.18.1 | S01–S14 | 同 1.18；Fabric API 0.46.6 下的菜单/屏幕注册与流体名 |
| 1.19 | S01–S14 | `GuiComponent.enableScissor` 未出现时的屏幕内坐标换算助手；流体槽裁剪；Fabric API 0.58.0 的菜单/网络 |
| 1.19.1 | S01–S14 | 同 1.19；Fabric API 0.58.5 启动与注册兼容 |
| 1.19.3 | S01–S14 | `EditBox.setFocus`；3 参 `CreativeModeTab.displayItems`；`GuiComponent.blit` 无 tint 重载时的 `POSITION_TEX_COLOR` 流体四边形；Fabric API 0.76.1 |
| 1.20 | S01–S14 | Fabric API 0.83.0；以 1.20.1 为近亲：菜单扩展、单位切换、五页 GUI、旧 NBT 迁移 |
| 1.20.3 | S01–S14 | Fabric API 0.91.1；以 1.20.2/1.20.4 为近亲：确认 DataComponents 前的物品 NBT 卡片、菜单/网络；`pack.mcmeta` 沿用模板格式号，验证资源加载 |
| 1.20.5 | S01–S14 | `ExtendedScreenHandlerType` 只接受 `StreamCodec<RegistryFriendlyByteBuf, D>`，验证 `BLOCK_POS_CODEC` 收窄后的菜单坐标；`ServerPlayNetworking.Context` 无 `server()`，验证 `player.server.execute(...)` 路径；组件化 `CustomData` 卡片；`pack_format 32` |
| 1.21 | S01–S14 | 以 1.21.1 为模板：`ResourceLocation.fromNamespaceAndPath`；payload 网络；`ExtendedScreenHandlerType` 菜单；五页 GUI 与单位切换 |
| 1.21.2 | S01–S14 | Fabric API 0.106.1；`RenderType::guiTextured` 渲染；`neighborChanged` 带 `Orientation`；4 参 `appendHoverText`；注册、payload、菜单 |
| 1.21.3 | S01–S14 | Fabric API 0.114.1；同 1.21.2；确认 1.21.3 的 `Item.use` / 邻居更新 / GUI 渲染无回归 |
| 1.21.4 | S01–S14 | `Item.use` 返回 `InteractionResult`；`RenderType::guiTextured`；`Orientation` 版 `neighborChanged`；4 参 tooltip；GUI 与唤醒 |
| 1.21.5 | S01–S14 | `getIntOr/getLongOr/getBooleanOr` 的配置/存档读取；5 参 `appendHoverText` 的 tooltip；`RenderType::guiTextured`；`Orientation` 版邻居更新 |
| 1.21.6 | S01–S14 | Fabric API 0.128.2；以 1.21.5 为模板：配置读取、tooltip、GUI；确认 1.21.6 的注册/网络无回归 |
| 1.21.7 | S01–S14 | Fabric API 0.129.0；同 1.21.6；额外确认 1.21.7 的 payload/菜单 API |
| 1.21.8 | S01–S14 | 以 1.21.1 逻辑 + `ValueOutput/ValueInput` 存档；旧 2.1 存档迁移；GUI 输入回退；确认 1.21.8 的 `ItemStack` 上限对无限输出的影响 |
| 1.21.9 | S01–S14 | `ValueOutput/ValueInput`；`isClientSide()` 方法调用；`MouseButtonEvent`；`RenderPipelines`；`setTooltipForNextFrame`；GUI 渲染与输入 |
| 1.21.10 | S01–S14 | 同 1.21.9；`ValueIO` 存档迁移；渲染管线/提示框 API；确认输入框与按钮事件 |
| 1.21.11 | S01–S14 | `Identifier`（`fromNamespaceAndPath`/`tryParse`）；`ValueOutput/ValueInput`；payload；GUI；旧存档迁移 |
| 26.1 | S01–S14 | 以 26.3 为模板：`Minecraft.screen` / `gui.screen()`、`gui.setOverlayMessage` / `gui.hud`、`MouseButtonEvent.button()`；`bannerFile` + `iconFile` 的模组列表图标 |
| 26.1.2 | S01–S14 | 同 26.1；确认 26.1.2 的屏幕/覆盖消息 API 与图标显示 |
| 26.2 | S01–S14 | 以 26.3 为模板但无 `Prediction`：验证物品丢弃路径、`MouseButtonEvent.button()` 数值、屏幕/覆盖消息；旧存档 `ValueIO` 迁移 |

### 3.3 NeoForge（原清单 17 个；补录 1 个见分批计划）

| 版本      | 执行基线    | 本版专属冒烟点                                                                                                                                               |
| ------- | ------- | ----------------------------------------------------------------------------------------------------------------------------------------------------- |
| 1.20.2  | S01–S14 | 旧式 `SimpleChannel` + 物品 NBT + `Capabilities` 能力；弃用的 `DistExecutor` 路径；协议握手、菜单打开、能力被管道识别                                                               |
| 1.20.3  | S01–S14 | NeoGradle userdev；旧网络 `SimpleChannel`；`NetworkHooks.openScreen` 打开 GUI；NeoForge 20.3.8-beta 启动；能力/存档与 1.20.2 同族                                       |
| 1.20.4  | S01–S14 | `Capabilities.*.BLOCK` + payload 网络；以 1.20.6 为模板的物品/流体能力；`pack_format 22`；协议握手与菜单                                                                     |
| 1.20.5  | S01–S14 | `RegisterPayloadHandlersEvent` / `PayloadRegistrar`；组件化 `CustomData` 卡片；NeoForge 20.5.21-beta 启动；`pack_format 32`；1.20.5 旧存档迁移                        |
| 1.21    | S01–S14 | 以 1.21.5 为模板：`Item.use` 返回 `InteractionResultHolder`；6 参 `neighborChanged`；`Orientation` 尚未引入时的邻居更新                                                   |
| 1.21.1  | S01–S14 | 同 1.21；NeoForge 21.1 启动、能力注册、payload 网络                                                                                                               |
| 1.21.2  | S01–S14 | MDG 构建；`InteractionResult`、`Orientation` 版 `neighborChanged`、4 参 tooltip；NeoForge 21.2.1-beta 启动、注册、网络、菜单                                             |
| 1.21.3  | S01–S14 | NeoForge 21.3.100；同 1.21.2；确认正式版加载器下的能力注册、payload、菜单                                                                                                  |
| 1.21.4  | S01–S14 | `InteractionResult`；`Orientation` 版 `neighborChanged`；`RenderType::guiTextured`；GUI 与唤醒                                                               |
| 1.21.6  | S01–S14 | `ClientPacketDistributor` 尚未出现，客户端发送走 `PacketDistributor.sendToServer`；NeoForge 21.6.20-beta 启动/网络                                                    |
| 1.21.7  | S01–S14 | `ClientPacketDistributor` 可用；以 1.21.6 为近亲：payload、菜单、能力                                                                                               |
| 1.21.8  | S01–S14 | 旧 `IItemHandler`/`IFluidHandler` + `ValueOutput/ValueInput`；GUI `double/int` 输入回退；确认 `ItemStack` 上限对物品吞吐的影响；旧存档迁移                                     |
| 1.21.9  | S01–S14 | `ResourceHandler<ItemResource/FluidResource>` + `Transaction.open(null)`；资源处理器下的管道/储罐互操作；GUI 输入与提示                                                    |
| 1.21.10 | S01–S14 | `ResourceHandler` + `Transaction.openRoot()`；`FluidUtil` 声音/GameEvent 内联实现；资源处理器互操作与旧存档                                                               |
| 26.1    | S01–S14 | 以 26.2 为模板：`gui.setOverlayMessage`、`minecraft.screen`、两参 `player.drop`；`bannerFile` + `iconFile` 列表图标                                                 |
| 26.1.2  | S01–S14 | 同 26.1；确认 26.1.2 的屏幕/覆盖消息与图标                                                                                                                          |
| 26.2    | S01–S14 | 以 26.3 为模板：SDL 扫描码→GLFW 键值、`Prediction`→`player.drop(stack, false)`、配置 `LOCAL`→`COMMON`；**测试实例已移除，先恢复 `D:\xrk\versions\26.2-NeoForge_26.2.0.93` 并部署** |

---

## 4. 建议执行顺序

> 分组执行与逐组勾选表见 `docs/core/verification/InfinityWhat-2.2.0-冒烟分批计划.md`（30 组，覆盖 105 个有 2.2.0dev 产物且无冒烟记录的版本）。

1. **现代主力优先**：Forge 1.20.6、Forge 1.20.4、Fabric 1.20.5、NeoForge 1.20.4、NeoForge 1.21.10、NeoForge 26.2。
2. **同族代表外推**：每族先测一个代表分支，通过后再测同族其余版本；同族失败点可批量修复。
3. **旧版回填**：Forge 1.6.4、Forge 1.9–1.15.2、Fabric 1.14.4–1.16.5、Forge 1.13.2 最后集中处理，重点看旧 GUI、旧流体/物品 API 与手写数据包。1.6.4 还要额外确认数字 ID 冲突、`IFluidHandler` 管道的方向参数与自建同步通道。
4. 每个版本按 S01–S14 记录；未执行项明确标“未测”，不要默认通过。

---

## 5. 记录模板

| 版本             | 日期         | 执行人 | 结果           | 失败项     | 日志/截图 | 备注  |
| -------------- | ---------- | --- | ------------ | ------- | ----- | --- |
| 例：Forge 1.20.4 | 2026-11-15 |     | 通过 / 失败 / 部分 | S03、S11 |       |     |

建议每项记录：`S编号 + 通过/失败 + 实际观察`。失败时附 `latest.log` 关键行、复现步骤、机器朝向/面配置。

---

## 6. 2.2.0 全量构建结果与已知限制（2026-11-15）

本轮把工作区里所有允许的版本都执行了一次 `gradlew build`，产物统一为 `2.2.0dev`。**以下全部版本仍属于“仅构建、未冒烟”**，冒烟时按第 2 节基线 + 第 3 节专属点执行。

### 6.1 本轮新补齐并通过构建

| 加载器 | 版本 |
|---|---|
| Forge | 1.16.1、1.16.2、1.16.3、1.16.4、1.15.1、1.15、1.14.4、1.14.3、1.14.2、1.11、1.10.2、1.9.4、1.8.8、1.8、1.7.10、1.6.4 |
| Fabric | 1.14、1.14.1、1.14.2、1.14.3、1.15、1.15.1、1.16、1.16.1、1.16.2、1.16.3、1.16.4、1.17、26.1.1 |
| NeoForge | 26.1.1 |

### 6.2 构建层面的真实限制（不是冒烟项）

| 版本 | 限制 | 原因与当前做法 |
|---|---|---|
| Forge 1.14.3 / 1.14.2 | 流体生成器为**自建水/岩浆储罐**，不是 Forge 流体能力 | Forge 27/26 的流体 API 仍是空壳：`FluidStack.getFluid()` 的注册代理为 null、`FluidStack.loadFluidStackFromNBT` 恒返回 null、`FluidBucketWrapper` 全部 TODO 返回 null。这两支的流体机因此只支持桶进出、无限模式和自定义 NBT 存档，不暴露 `IFluidHandler`（无管道互操作）；物品机仍走 `IItemHandler`。真正的流体能力从 Forge 28（1.14.4）起恢复。 |
| Forge 1.8.8 / 1.8 | 物品输出改用**单槽 `IInventory` + `ISidedInventory`**，不是 `IItemHandler` | Forge 11.15.0 / 11.14.4 没有 Capability 与 `net.minecraftforge.items`。1.8 的漏斗与物品管道读取的正是 `IInventory`，因此仍可输出；流体仍走旧 `IFluidHandler` + `FluidContainerRegistry`。 |
| Forge 1.10（1.10.0） | 不构建 | MC 1.10.0 没有可用的 MCP 映射（`mcp_stable`/`mcp_snapshot` 仅有 1.10.2）。以 **1.10.2** 覆盖 1.10.x 版本线。 |
| Fabric 1.14 / 1.14.1 / 1.14.2 / 1.14.3 | 使用 **Yarn 映射**，不是 Mojang 官方映射 | Mojang 官方映射从 1.14.4 才提供，这 4 个版本已整套改用 Yarn（`1.14+build.21`、`1.14.1+build.9`、`1.14.2+build.7`、`1.14.3+build.9`）。这三个早期 Yarn 版本的命名代际不同：1.14/1.14.1 的 `ItemStack` 仍是 `getAmount/setAmount/addAmount`，1.14/1.14.1/1.14.2 的文本类仍是 `Component/TranslatableComponent`，1.14.3 才是 `Text/TranslatableText`；1.14.2 的 Yarn 只有 v1 映射可用（v2 缺 official 命名空间）。 |
| NeoForge 26.1.1 | 构建所用 NeoForge 为 **26.1.1.15-beta** | 该版本线在官方 Maven 上只有 beta 构建（26.1.1.0-beta ~ 26.1.1.15-beta），没有稳定版；取最新的 15-beta。 |
| Forge 1.6.4 | **手工 MCP + SpecialSource 工具链**，不是 ForgeGradle | ForgeGradle 1.2 无法解析 1.6.4 映射，ForgeGradle 1.0 缺 userdev 包，Unimined 在 Windows 的 `jar-processors` 阶段被文件锁阻塞。当前流程：SpecialSource 用 Forge 自带 `joined.srg` + `fields.csv`/`methods.csv`/`packages.csv` 反混淆客户端与 Forge universal，`javac -source 1.6 -target 1.6` 编译，再用生成的 `mcp-to-srg.srg` 对「Minecraft + Forge + mod」胖 jar 做 reobf，最后只提取 `com/bandybus` 与 `assets/infwhat`。产物格式与 TC 4.1.0g 一致：MCP 类名 + SRG 成员名。静态链接校验（ASM 逐条解析 Minecraft/Forge/TC 引用）为 0 个未解析引用。 |
| Forge 1.6.4 | 能量与 ThE 不在本版范围 | 按既定范围不实现 EU/FE/RF/J，也不移植依赖 AE2 的 Thaumic Energistics；TC4 只保留奥术要素复制器、源质发散器、祭坛控制与配方/研究。 |

### 6.3 产物校验

- 每个版本的 `build/libs/*-2.2.0dev.jar` 均已生成；逐一计算 SHA256 的清单见 `docs/core/verification/InfinityWhat-2.2.0-构建产物SHA256.txt`。
- Fabric 26.1.1 需要 JDK 25（Loom 1.19.3 强制要求），工程 `gradle.properties` 已加 `org.gradle.java.home=D:\Java\jdk 25`。
- Forge 1.14.2/1.14.3/1.8/1.8.8 的版本专属冒烟点需按 6.2 的降级范围调整：流体生成器按自建储罐验收（桶进出、无限模式、自定义 NBT），不要求管道互操作；物品机按 `IInventory` 或物品生成器基线验收。
- Fabric 1.14–1.14.3 使用 Yarn 映射且存在两代命名：1.14/1.14.1 为 `ItemStack.getAmount/setAmount` + `Component`，1.14.2 为 `Component` + `getCount/setCount`，1.14.3 为 `Text`；冒烟时若出现 `NoSuchMethodError`，优先核对是否把错误版本的 jar 放进了实例。
- Forge 1.6.4 的产物体积明显大于其他版本（约 233 KB），因为数值 ID、内嵌 TC4 配方研究文本与五页 GUI 纹理都在同一个 jar 内；这是预期，不是打包错误。
- Forge 1.6.4 未实现旧 `net.minecraftforge.liquids.ITankContainer`：只暴露 Forge `IFluidHandler`。若冒烟目标只有旧液体 API 的管道，需要另做适配层（当前不在本版范围）。

---

## 附录 A：已冒烟版本（2026-11-15 记录 34 个；2026-11-17 分批补测至 127 个）

- **Forge（20）**：1.6.4、1.7.10、1.8、1.8.8、1.8.9、1.9、1.9.4、1.10.2、1.11、1.11.2、1.12、1.12.1、1.12.2、1.16.5、1.18.2、1.19.2、1.19.4、1.20.1、1.20.4、1.20.6
- **Fabric（9）**：1.18.2、1.19.2、1.19.4、1.20.1、1.20.2、1.20.4、1.20.6、1.21.1、26.3
- **NeoForge（5）**：1.20.1、1.20.6、1.21.5、1.21.11、26.3

> 已冒烟版本如果后续改过代码或资源，需要重新冒烟；本表只代表 2026-11-15 之前的记录。
>
> 待复验的小项：NeoForge 26.3 的模组列表小图标（`bannerFile`/`iconFile`）修复后仅完成构建与部署，图标显示仍需重启实例确认；NeoForge 26.2 的实例已移除，恢复后需重新部署并确认图标。

