# Infinity What 2.2.0 冒烟分批计划

> 依据：`docs/core/verification/InfinityWhat-2.2.0-未冒烟版本与冒烟测试点.md`，并按工作区实际工程目录与 `build/libs/*-2.2.0dev.jar` 补全。
> 范围：**105 个**有 2.2.0dev 产物、且没有冒烟记录的版本 = Forge 48 + Fabric 39 + NeoForge 18。
> 原清单的 63 个是这 105 个的子集；差额 42 个见第 4 节。
> 分组原则：同加载器 + 相邻版本 + 同一套源码分支；1.6.4 单独一组。
> 用法：每组通过后把「状态」改成 `[x]`、填「通过日期」，再按第 5 节同步其他文档。

---

## 1. 口径

| 集合 | Forge | Fabric | NeoForge | 合计 |
|---|---:|---:|---:|---:|
| 实际工程目录 | 57 | 48 | 23 | 128 |
| 有 2.2.0dev 产物 | 56 | 48 | 23 | 127 |
| 已冒烟（附录 A） | 19 | 9 | 5 | 33 |
| **本表覆盖（未冒烟）** | **37** | **39** | **18** | **93** |

- Forge 1.10 没有 2.2.0dev 产物（无可用 MCP 映射，文档已注明以 1.10.2 覆盖），不计入。
- 已冒烟的 Forge 1.6.4、1.7.10、1.8、1.8.8、1.8.9、1.9、1.9.4、1.10.2、1.11、1.11.2、1.12、1.12.1、1.12.2、1.16.5、1.18.2、1.19.2、1.19.4、1.20.1、1.20.4、1.20.6，Fabric 1.18.2、1.19.2、1.19.4、1.20.1、1.20.2、1.20.4、1.20.6、1.21.1、26.3，NeoForge 1.20.1、1.20.6、1.21.5、1.21.11、26.3 均不在本表内。

---

## 2. 进度总览

| 加载器 | 组数 | 版本数 | 已通过 | 剩余组 |
|---|---:|---:|---:|---:|
| Forge | 15 | 48 | 15 | 0 |
| Fabric | 10 | 39 | 10 | 0 |
| NeoForge | 3 | 18 | 3 | 0 |
| **合计** | **28** | **105** | **28** | **0** |

---

## 3. 分批表

「代表版本」跑完整 S01–S14；同组其余版本跑 S01–S05 + 该版本专属点 + S11（旧存档迁移）。

| 组 | 加载器 | 版本 | 数量 | 代表版本（S01–S14） | 其余版本执行项 | 状态 | 通过日期 |
|---|---|---|---:|---|---|---|---|
| F1 | Forge | 1.6.4 | 1 | 1.6.4 | —（单独一组） | `[x]` | 2026-11-15 |
| F2 | Forge | 1.8 / 1.8.8 | 2 | 1.8 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| F3 | Forge | 1.9 / 1.9.4 / 1.10.2 | 3 | 1.9 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| F4 | Forge | 1.11 / 1.11.2 / 1.12 / 1.12.1 | 4 | 1.11.2 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| F5 | Forge | 1.13.2 / 1.14.2 / 1.14.3 | 3 | 1.13.2 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| F6 | Forge | 1.14.4 / 1.15 / 1.15.1 / 1.15.2 | 4 | 1.14.4 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| F7 | Forge | 1.16.1 / 1.16.2 / 1.16.3 / 1.16.4 | 4 | 1.16.1 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| F8 | Forge | 1.17.1 / 1.18 / 1.18.1 | 3 | 1.17.1 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| F9 | Forge | 1.19 / 1.19.1 / 1.19.3 | 3 | 1.19 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| F10 | Forge | 1.20 / 1.20.2 / 1.20.3 | 3 | 1.20 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| F11 | Forge | 1.20.4 / 1.20.6 | 2 | 1.20.4 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-15 |
| F12 | Forge | 1.21 / 1.21.1 / 1.21.3 / 1.21.4 | 4 | 1.21 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| F13 | Forge | 1.21.5 / 1.21.6 / 1.21.7 / 1.21.8 | 4 | 1.21.5 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| F14 | Forge | 1.21.9 / 1.21.10 / 1.21.11 | 3 | 1.21.9 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| F15 | Forge | 26.1 / 26.1.1 / 26.1.2 / 26.2 / 26.3 | 5 | 26.1 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-16 |
| A1 | Fabric | 1.14 / 1.14.1 / 1.14.2 / 1.14.3 | 4 | 1.14.3 | S01–S05 + 专属点 + S11（Yarn 两代命名） | `[x]` | 2026-11-16 |
| A2 | Fabric | 1.14.4 / 1.15 / 1.15.1 / 1.15.2 | 4 | 1.14.4 | S01–S05 + 专属点 + S11（S03/S04 降级） | `[x]` | 2026-11-16 |
| A3 | Fabric | 1.16 / 1.16.1 / 1.16.2 / 1.16.3 / 1.16.4 / 1.16.5 | 6 | 1.16.5 | S01–S05 + 专属点 + S11（Transfer API 输出） | `[x]` | 2026-11-17 |
| A4 | Fabric | 1.17 / 1.17.1 / 1.18 / 1.18.1 | 4 | 1.17.1 | S01–S05 + 专属点 + S11（1.17.0 降级） | `[x]` | 2026-11-17 |
| A5 | Fabric | 1.19 / 1.19.1 / 1.19.3 | 3 | 1.19 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-17 |
| A6 | Fabric | 1.20 / 1.20.3 / 1.20.5 | 3 | 1.20 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-17 |
| A7 | Fabric | 1.21 / 1.21.2 / 1.21.3 / 1.21.4 | 4 | 1.21 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-17 |
| A8 | Fabric | 1.21.5 / 1.21.6 / 1.21.7 / 1.21.8 | 4 | 1.21.5 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-17 |
| A9 | Fabric | 1.21.9 / 1.21.10 / 1.21.11 | 3 | 1.21.9 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-17 |
| A10 | Fabric | 26.1 / 26.1.1 / 26.1.2 / 26.2 / 26.3 | 5 | 26.1 | S01–S05 + 专属点 + S11（26.3 原已冒烟，随本组复测） | `[x]` | 2026-11-17 |
| N1 | NeoForge | 1.20.2 / 1.20.3 / 1.20.4 / 1.20.5 | 4 | 1.20.2 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-17 |
| N2 | NeoForge | 1.21 / 1.21.1 / 1.21.2 / 1.21.3 / 1.21.4 / 1.21.6 / 1.21.7 / 1.21.8 / 1.21.9 / 1.21.10 | 10 | 1.21 / 1.21.4 / 1.21.6 / 1.21.10 | S01–S05 + 专属点 + S11（原 N2+N3+N4 合并） | `[x]` | 2026-11-17 |
| N5 | NeoForge | 26.1 / 26.1.1 / 26.1.2 / 26.2 | 4 | 26.1 | S01–S05 + 专属点 + S11 | `[x]` | 2026-11-17 |

---

## 4. 相对原清单的 42 个补录版本

原未冒烟清单第 3 节只列了 63 个；以下版本有 2.2.0dev 产物、没有冒烟记录，但未出现在原表，已补进第 3 节：

- **Forge（28）**：1.8、1.8.8、1.9.4、1.11、1.14.2、1.14.3、1.15、1.15.1、1.16.1、1.16.2、1.16.3、1.16.4、1.21、1.21.1、1.21.3、1.21.4、1.21.5、1.21.6、1.21.7、1.21.8、1.21.9、1.21.10、1.21.11、26.1、26.1.1、26.1.2、26.2、26.3
- **Fabric（13）**：1.14、1.14.1、1.14.2、1.14.3、1.15、1.15.1、1.16、1.16.1、1.16.2、1.16.3、1.16.4、1.17、26.1.1
- **NeoForge（1）**：26.1.1

核对：63 + 28 + 13 + 1 = 105。

> 如果其中某些目录只是实验副本、不属于允许范围，从第 3 节删掉对应版本并同步改第 1、2 节数量即可；不影响其余分组。

---

## 5. 每组通过后的同步动作

1. **本文件**：把该组「状态」改为 `[x]`，填「通过日期」；更新第 2 节总览的「已通过 / 剩余组」。
2. **未冒烟清单**（`InfinityWhat-2.2.0-未冒烟版本与冒烟测试点.md`）：
   - 若确认采用 105 口径：第 1 节统计改为 Forge 56 / Fabric 48 / NeoForge 23（有产物）、未冒烟 48 / 39 / 18，总数 127 / 105；第 3 节按第 4 节补录行；
   - 若维持原 63 口径：只更新原表内版本的「已冒烟 / 未冒烟」与附录 A，补录版本仅在本文档跟踪；
   - 附录 A：把该组版本加入对应加载器的已冒烟列表。
3. **SHA256 清单**（`InfinityWhat-2.2.0-构建产物SHA256.txt`）：仅当该组版本重新构建过、jar 变了才更新对应行；否则不动。
4. **失败时**：不要勾选整组。保留失败版本 + 一个已通过的同族版本做对照，记录失败项（S 编号、日志关键行、复现步骤），修复并重建后只重测失败版本 + 一个邻居。

---

## 6. 口径备注

- 1.6.4 不与其他版本并组：手工 MCP + SpecialSource 工具链、数字 ID、自建同步通道、TC 4.1.0g 接口，失败模式与其他版本没有交集。
- Fabric 1.14–1.14.3 使用 Yarn 映射且有两代命名：1.14/1.14.1 是 `ItemStack.getAmount/setAmount` + `Component`，1.14.2 是 `Component` + `getCount/setCount`，1.14.3 是 `Text`；A1 组内失败优先核对 jar 与版本是否放错。
- Fabric A2/A3 按降级验收：没有 Fabric Transfer API，S03/S04 只要求“原版桶 + 相邻原版 `Container`”，不要求管道/AE2 互操作。
- 每组的「代表版本」可以替换：如果组内某个版本风险明显更高（例如 1.8/1.8.8 的 `IInventory` 降级、1.6.4 的独立工具链），把它提为代表版本先跑全量。
- Forge 1.20.6（Forge 50.2.15）上游把 ItemStack 流体能力写死为空（`FluidUtil.getFluidHandler(ItemStack)` 恒返回空、`BucketItem#initCapabilities` 被注释），`FluidUtil` 的桶交互必然失败；该分支已改为直接处理原版桶。后续任何使用 `FluidUtil` 容器方法的 1.20.5+ 分支需按同型排查。
- 1.11.2 在本测试启动环境下 JEI 4.5.x（含 4.5.1.296）会在首次资源重载时 NPE（`IngredientInformation.onResourceReload`，`LanguageManager` 为空）；改用 JEI 4.3.6.282 正常。该崩溃位于 JEI，与 mod 无关。
- 1.11/1.11.2 的 `Item.getItemStackDisplayName` 仍先翻译基础键再拼 `.name`，方块物品会显示“名称.name”；这两支已改用 `InfinityItemBlock` 直接翻译 `tile.infwhat.*` 键。1.11 的 Forge `GuiIngame.setOverlayMessage(ITextComponent)` 只取 `getUnformattedText()`，动作栏样式会丢失，颜色需内嵌 `§` 代码（这两支的消息键已加 `§a/§b/§c`）。1.10.2 以及 1.12/1.12.1/1.12.2 同样走动作栏且同样丢样式，已按同法处理；1.9/1.9.4 的反馈走聊天栏（`addChatComponentMessage`），颜色本来就正常。
- 1.13.2 的 JEI 5.0.0.31 会在 `FMLCommonSetupEvent` 触发 `ListenerList.register` 的 AIOOBE（eventbus 0.9.3），5.0.0.30 正常；1.14.2/1.14.3 使用 JEI 6.0.0.3 / 6.0.0.8。Forge 1.13+ 安装器只补补丁所需库，用官方 `--installClient` 装完后需再补齐父版本 `libraries`（1.13.2 缺 15 个、1.14.2 缺 14 个，含 `realms`），否则 ModLauncher 会 `Unable to locate ... RealmsVersion`。
- Forge 1.13 的 `ExtensionPoint.GUIFACTORY` 路径只会在 `displayGuiScreen` 之后改 `player.openContainer.windowId`；客户端工厂必须先 `player.openContainer = menu`，否则槽位点击带着旧窗口 id，物品/流体全部无法放入。1.13.2 已修；输入框聚焦时 ESC 也要先于输入框处理，否则无法关闭 GUI。
- 1.13.2 的方块实体必须显式实现 `onDataPacket`（Forge 1.13 默认空实现），否则服务端按钮/储罐状态永远不同步；战利品表的条目类型和条件在 1.13.2 是字面量 `item` / `survives_explosion`（不能写 `minecraft:` 前缀），1.14+ 才改回命名空间形式。1.13.2 的 JEI 5.x 在并行加载下有 eventbus 竞态，暂时不装 JEI。Forge 25 的 `FluidStack.getFluid()` 会直接 NPE（`fluidDelegate` 被写死为 null），1.13.2 的流体机已改为自建水/岩浆储罐：只支持桶进出、无限模式和自定义 NBT 存档，不再暴露 Forge 流体能力（无管道互操作）；GUI 也不再额外压暗背景。
- 1.14.2/1.14.3 的流体机按同一方案移植为自建储罐（桶进出、无限模式、自定义 NBT，无管道互操作）；这两支的 `Container` 玩家槽列表字段仍叫 `inventorySlots`（1.15+ 才是 `slots`），战利品表的条目类型/条件必须带 `minecraft:` 前缀，方块实体仍要显式实现 `onDataPacket` 同步储罐/按钮状态。物品/流体两个 GUI 均不再调用 `renderBackground()`，与 1.13.2 一样不压暗世界。两支已分别构建并启动到主菜单，无缺失模型/纹理或注册报错。
- F8（1.17.1/1.18/1.18.1）的方块实体必须显式实现 `onDataPacket(Connection, ClientboundBlockEntityDataPacket)`；这三支原先只实现了 `handleUpdateTag`，服务端改按钮/储罐后客户端不重读 NBT，表现为按钮状态不变、流体槽已放液体却不显示。三支的物品机和流体机均已补上该回调。
- Fabric 1.14–1.14.3 的 Fabric API 最新版只有 0.2.7/0.3.0，mod id 是 `fabric`；0.28.5+1.14 实际只面向 1.14.4，`fabric-loot-tables-v1` 的 mixin 在 1.14.0 上会注入失败。这四支已把依赖改为 `fabric`、网络层改回旧 `fabric.api.network`（`ServerSidePacketRegistry` / `ClientSidePacketRegistry`），实例使用各自版本的旧 API；0.28.5 不再用于 1.14–1.14.3。
- Fabric API 0.28.5+1.14 / 0.28.5+1.15 / 0.42.0+1.16 的 mod id 仍然是 `fabric`（`fabric-api` 这个 id 是更晚的打包方案才有的），所以 1.14.4–1.16.5 原先写 `"fabric-api": "*"` 会报「有不兼容的模组：需要 fabric-api 但没有安装」。这 10 支的 `fabric.mod.json` 已统一改回 `"fabric": "*"`；1.17+ 的构建继续用 `fabric-api`，不要改。
- 同批还有 `minecraft` 版本区间是从组内最新版复制来的：1.15 / 1.15.1 / 1.16 / 1.16.1–1.16.4 的 `fabric.mod.json` 分别写着 `>=1.15.2` / `>=1.16.5`，导致 1.15.0 实例报「需要 1.15.2–1.16 的 Minecraft」。已按各自版本改成精确区间（如 1.15 → `>=1.15 <1.15.1`，1.16.3 → `>=1.16.3 <1.16.4`）。
- 1.14.4–1.16.5 的 Fabric 构建用到 `fabric-networking-api-v1` 与 `fabric-rendering-fluids-v1`，这两个模块要到 0.28.5+1.15 / 0.28.5+1.14 这一代 API 才随包提供。1.15 / 1.15.1 实例原先装的是 0.4.24 / 0.4.27（只有 `fabric-networking-v0`），启动即 `NoClassDefFoundError: net/fabricmc/fabric/api/networking/v1/PacketSender`；两个实例已统一换成 `fabric-api-0.28.5+1.15.jar`（与 1.15.2 相同）。
- Fabric API 0.2.7/0.3.0 里没有 `fabric-rendering-fluids-v1`（`FluidRenderHandlerRegistry` 类不存在），流体槽一旦有液体就会在 `renderFluid()` 抛 `NoClassDefFoundError` 崩客户端。退而用原版方块图集的 `block/water_still` + `POSITION_UV_COLOR` 顶点染色也不行：1.14 的 `BufferBuilder` 对该自定义格式会写越界，第二次 `putFloat` 就 `IndexOutOfBoundsException`（22:08 崩溃报告），且贴图会错位成泥土。A1 四支最终只用 `DrawableHelper.fill` 画液体：水/岩浆底色 + 每 6px 一条随时间的移动高光条（模拟液面）+ 顶部亮线，全部在裁剪框内绘制，不再碰精灵/顶点缓冲。1.14.4+ 的 API 带 rendering-fluids 模块，A2/A3 保持原精灵实现。
- 去掉 `renderBackground()` 之后 GUI 会整体变暗：`ContainerScreen.render` 在结尾会调用 `GuiLighting.enable()` 并重新打开光照，自绘的文字/色块若在此之前不重置状态，就会被 GUI 光照压暗（表现为标题正常、按钮和说明文字发灰）。A1 四支已在 `drawBackground()` 开头和 `super.render()` 之后统一执行 `GuiLighting.disable()` + `disableLighting()` + `disableDepthTest()` + `color4f(1,1,1,1)`。
- Fabric 1.14–1.16.5 的 `blit(x, y, z, u, v, width, height, textureWidth, textureHeight)` 九参重载把最后两个参数当作「u 除数、v 除数」使用（内部调用 `innerBlit(..., textureHeight, textureWidth)`），与形参名顺序相反；1.17+ 才修正。本 mod 的主页纹理是 368×178 的非方纹理，用九参重载会把整张图（左右两半）压进 184 宽、同时只取上方 48% 纵向拉满，表现为主界面「左右两个面板并列、整体拉长、按钮点了没反应」。这 11 支（1.14–1.16.5）的物品机与流体机已统一改用八参 `blit(x, y, u, v, width, height, textureWidth, textureHeight)`（1.16+ 多一个 `PoseStack`），八参重载传参顺序正确，与 Forge 1.14.4 `AbstractGui.blit` 同一实现。
- Fabric 1.14 的自定义方块实体不能靠 `BlockEntityUpdateS2CPacket` 同步：1.14 的客户端 `ClientPlayNetworkHandler#onBlockEntityUpdate` 只对原版方块实体（刷怪笼/命令方块/告示牌等）调用 `fromTag`，actionId 不匹配就整包丢弃。表现是点了 GUI 按钮服务端已改、客户端界面一直不刷新，放进流体也不显示。A1 四支的两个方块实体已实现 `BlockEntityClientSerializable`（`toClientTag`/`fromClientTag`），并删除自定义 `toUpdatePacket()`（不删会盖掉 Fabric 的 HEAD 注入，导致仍然走原版 actionId 1）。发包仍用 `world.updateListeners(pos, state, state, 3)` 排队，由 Fabric 注入的 `toUpdatePacket` 换成 actionId 127 的包；**不能调用 `BlockEntityClientSerializable.sync()`**——实例里的 API 0.2.7/0.3.0 该默认方法不存在，一点按钮就会 `NoSuchMethodError: ...sync()` 崩服务端（21:45 崩溃报告即此）。
- 同一问题在 A2/A3（1.14.4/1.15/1.15.1/1.15.2/1.16/1.16.1–1.16.5）也存在：这两批方块实体各自覆盖了 `getUpdatePacket()` 并写死 actionId 1，客户端同样丢弃，1.16 甚至因为默认实现返回 null 什么都不发。10 支现已统一改为 `BlockEntityClientSerializable` + `sendBlockUpdated`，`toClientTag` 走 `save(tag)`、`fromClientTag` 走 `load(tag)`（1.16+ 是 `load(getBlockState(), tag)`），并删除 `getUpdatePacket()` 覆盖；语言文件同步了带 `§` 的动作栏颜色码。1.17+ 的原版 `BlockEntityUpdateS2CPacket` 已对任意方块实体生效（1.18.2 已通过），不需要改。
- 其余同类风险已核对：`FluidRenderHandlerRegistry` 在 1.14.4（API 0.28.5+1.14）、1.15（0.28.5+1.15）、1.16.x（0.42.0+1.16）都已随 API 提供，只有 1.14–1.14.3 的 0.2.7/0.3.0 缺模块；九参 `blit` 的 uv 除数问题已在 1.14–1.16.5 全部改成八参；`sync()` 只在 A1 用过，已移除。
- Fabric 1.14 的动作栏只渲染纯字符串：`InGameHud#setOverlayMessage(Component, boolean)` 内部调用 `getString()`，`ChatFormat` 样式全部丢失（与 1.10.2/1.11/1.12 的 Forge 同一问题）。A1 四支已在物品/流体 GUI、复制器和 `OutputStatus` 用到的消息键里内嵌 `§a/§b/§c` 颜色码（`zh_cn.json` 与 `en_us.json` 各一份，四支共用同一份），代码里的 `applyFormat` 保留但不再起作用。
- A1 四支的 `render()` 已去掉 `this.renderBackground()`，与 Forge 1.13.2/1.14.x 一致，不再额外压暗世界（用户反馈「界面太暗」）。
- Fabric 1.14–1.16 没有通用流体能力（`fabric-transfer-api` 要到 1.17+），原先 `pushToNeighbors()` 是空实现，所以「主动输出」按钮能切换但机器不往任何地方送流体。A1 四支与 A2 四支（1.14.4/1.15/1.15.1/1.15.2）已实现唯一可行的原版目标：把相邻炼药锅逐级灌满（每 tick 尝试填 1 级 = 1000 mB，仅水；Mojang 映射分支用 `worldPosition.relative(dir)` + `state.setValue`/`setBlock`）。
- A3（1.16–1.16.5）的 API 0.42 实际自带 `fabric-transfer-api-v1`，六支已改为**真正的流体输出**：按每面速率把 `FluidVariant` 通过 `FluidStorage.SIDED.find(...)` 插入相邻储罐/管道的 `Storage<FluidVariant>`（`Transaction.openOuter()` 提交后 `extractFluid`），目标没有流体存储时退回灌炼药锅。这是 Fabric 线第一个能对接其他 mod 流体储罐的版本组。
- Forge 1.21 / 1.21.1 / 1.21.3 / 1.21.4 / 1.21.5 / 1.21.6 / 1.21.7 / 1.21.8 / 1.21.9 / 1.21.10 / 1.21.11 的 ItemStack 流体能力与 1.20.6 一样不可用，`FluidUtil` 的容器方法拿不到桶的流体处理器，表现为 GUI 流体槽放不进液体；以上版本已统一改为直接判断原版桶并调用储罐 `fill/drain`（保留桶音效）。
- 1.19.3 / 1.19.4 以及 F10 的 1.20 / 1.20.2 / 1.20.3 不能用 `InfinityWhat(FMLJavaModLoadingContext)` 构造器（这些 Forge 版本只反射无参构造，启动报 `NoSuchMethodException: InfinityWhat.<init>()`）；以上版本已改回无参构造并从 `FMLJavaModLoadingContext.get()` 取事件总线，配置注册改用 `ModLoadingContext`。1.20.1 / 1.20.4 / 1.20.6 的 Forge 构建支持构造器注入，已冒烟通过，暂不改。
- F6（1.14.4/1.15/1.15.1/1.15.2）实例已装好并启动到主菜单。启动脚本改为 Forge 子 profile 的库优先于原版父 profile，否则 1.15.2 会先加载原版 log4j 2.8.1 而崩溃（Forge 31.2.62 需要 2.15.0）；同时保留父 profile 的 natives 解压，否则 1.15.2 缺 `lwjgl.dll`。1.15/1.15.1/1.15.2 共用 assets index `1.15`，需补下该索引及缺失的 250 个 object，否则日志报 `Can't find the resource index file` 且缺声音。JEI：1.14.4 用 6.0.1.30、1.15.2 用 6.0.3.16 正常；1.15.1 的 6.0.0.1 在 Forge 30.0.51 上缺 `ConfigChangedEvent$OnConfigChangedEvent` 而崩溃，已移除 JEI；1.15.0 没有可用的 JEI 6.x 构建，暂不装。
- A3 六支的「方块→方块」输出仍无效的根因：`pushToNeighbors()` 只在**目标**位置查 `FluidStorage.SIDED`，而本 mod 的机器自己没注册 provider，发电机→发电机时目标返回 null，只剩炼药锅兜底。六支已在 `ModBlockEntities.register()` 补 `FluidStorage.SIDED.registerForBlockEntity(...)` 和 `ItemStorage.SIDED.registerForBlockEntity(...)`，并在推送时对相邻同类机器**直接取对方 Storage**（不再依赖查询）；物品机的邻接写入改为 `ItemStorage.SIDED.find(...)`（原版 `Container` 由 transfer API 自动包装），两台机器各用 `SnapshotParticipant` 实现事务安全的 `SingleSlotStorage`（无限模式按 `Integer.MAX_VALUE` 上报，提取不扣减）。实测时还遇到「流体机不输出」其实是红石页被设成「高电平」且无信号，属预期门控，冒烟时应先确认红石页为「始终」。
- A3 六支的 GUI 桶交互原先只在服务端执行：1.16.5 的 `AbstractContainerMenu#broadcastChanges()` 只同步槽位、不同步光标物品（`Inventory.carried`，服务端只在 mismatch/full-refresh 时补发），客户端不预测时就表现成「倒水后水桶不减、装水后光标仍空，重开背包才刷新」。六支已改为客户端与服务端执行同一套 `handleFluidContainer()` 预测，服务端再显式补发 `ClientboundContainerSetSlotPacket(-1, -1, carried)` 校正光标。
- A4 开测前又抓到一批 `fabric.mod.json` 版本区间写错：1.17 写成 `>=1.17.1 <1.18`（应为 `>=1.17 <1.17.1`）、1.21 写成 `<1.22`、26.1/26.1.1 都写成 `>=26.1 <26.1.2`。已按各自版本改成精确区间并重建（1.21、26.1、26.1.1 的 SHA 已更新）。26.1 工程还缺 `org.gradle.java.home`，已补 `D:\Java\jdk 25`，否则 Gradle 在 JDK 21 上配置 fabric-loom 1.19.3 会直接失败。
- **2026-11-17 收尾（发行版）**：28 组全部通过后，已将全部工程的 `mod_version` 由 `2.2.0dev` 统一升为 `2.2.0` 并全量重建：Forge 56（1.10 无产物）、Fabric 48、NeoForge 23，共 **127 个发行产物**，已同步到 `Build Outputs/Core/INFWHATBUILD` 并重新生成 `docs/core/verification/InfinityWhat-2.2.0-构建产物SHA256.txt`。版本号变更只影响元数据，未改逻辑代码。构建环境补充：Forge 1.13.2/1.14.4/1.15.2/1.16.x 固定 JDK 8（`jdk8u504-b01`），Forge 1.7.10 需以 `JAVA_HOME=jdk8u504-b01` 启动 Gradle 2.14（`org.gradle.java.home` 来不及生效），NeoForge 1.20.1–1.20.4 固定 JDK 17、26.x 固定 JDK 25；NeoForge 1.20.4/1.20.6 的 `log4j-core:2.11.+` 动态版本必须联网解析，不能 `--offline`。
- A4 的版本矩阵还有一个硬限制：Fabric API 0.37+ 全部声明 `minecraft: ~1.17.1-rc`，能用于 1.17.0 的最后一版 0.36.0+1.17 **不含 `fabric-transfer-api-v1`**。因此 1.17 支已按降级方式单独维护：`Fluid` + 液滴储罐、GUI 原版桶、主动输出只灌炼药锅、物品机只推原版 `Container`，并改用 API 0.36.0+1.17 构建（168026 B）；1.18.0 则是因为 0.46.6+1.18 声明只支持 `1.18.1`，已换成 0.46.0+1.18（含 transfer API，产物字节不变）。
- 启动时若报「需要 fabric-api 但没有安装」，先看实例里 Fabric API 的 `fabric.mod.json` 的 id：**1.14–1.18.1、1.19、1.19.1 的 API 都叫 `fabric`，1.18.2 与 1.19.2+ 才改叫 `fabric-api`**。A4 四支与 1.19/1.19.1 原先写 `fabric-api: *`，已在 `fabric.mod.json` 改回 `fabric` 并重建；后续 A5 直接从 1.19.2 起才用 `fabric-api`。
- A4 四支的 GUI 仍会「双面板被压进 184 宽 + 文字/按钮错位」：1.17 的**九参 `GuiComponent.blit`（带 blitOffset）最后两个纹理参数的实际顺序与八参不同**，把 `GUI_WIDTH/GUI_HEIGHT` 当纹理尺寸传进去会把 368 宽的主纹理整张压进 184。四支的流体/物品主界面已统一改用**八参 `blit(pose,x,y,u,v,w,h,texW,texH)`**（与 1.16.x 相同的重载），主纹理除数用 `TEXTURE_WIDTH/TEXTURE_HEIGHT`，副页纹理为 184×178 保持不变。后续 1.19+ 分支沿用八参写法。
- 1.17/1.17.1 的「按钮/状态不同步、流体槽看似同步」根因是方块实体同步方式：Fabric 的 `BlockEntityClientSerializable` 混入只在 `ClientboundBlockEntityDataPacket` 的**类型 id = 127** 时才调用 `fromClientTag`，其他 id 会被混入直接 cancel 掉；而原版客户端本身也只对刷怪笼/告示牌等少数已知类型执行 `load()`，自定义机发包一律无效。流体槽看似同步只是客户端桶交互的本地预测。两支已实现 `BlockEntityClientSerializable`（`toClientTag`/`fromClientTag`）并把更新包类型改为 **127**，按钮切换后还会直接把包发给点击者。1.18+ 的包已改为携带 `BlockEntityType`，不受此影响。
