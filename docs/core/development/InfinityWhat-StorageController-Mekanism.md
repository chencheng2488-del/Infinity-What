# Storage Controller × Mekanism Addition 兼容

适用：Infinity What 2.3.5 / 2.3.6 与 Infinity What: Mekanism Addition 1.0.1 的四个构建版本。

| 版本 | 加载器 | 实现方式 |
|---|---|---|
| 1.19.2 | Forge | `AttachCapabilitiesEvent<BlockEntity>` |
| 1.20.1 | Forge | `AttachCapabilitiesEvent<BlockEntity>` |
| 1.20.4 | NeoForge | `RegisterCapabilitiesEvent` + `Capabilities.*.block()` |
| 1.21.1 | NeoForge | `RegisterCapabilitiesEvent` + 统一 `Capabilities.CHEMICAL` |

## 行为

- Storage Controller 通过附加/注册的 Mekanism 化学品能力暴露自己的化学品视图。
- 只扫描 Infinity What: Mekanism Addition 自己的无限源：
  - `GasTapBlockEntity`
  - `InfiniteInfusionGeneratorTileEntity`（1.19.2/1.20.1/1.20.4）
  - `InfiniteSlurryGeneratorTileEntity`（1.19.2/1.20.1/1.20.4）
  - 1.21.1 只有统一化学品类型的 `GasTapBlockEntity`
- 不会扫描或暴露 Mekanism 普通储罐、其他模组的化学品容器或箱子。
- 按化学品类型合并；读取/抽取都委托给原无限源，不复制、不创造化学品。
- 遍历路径与核心 Storage Controller 一致：穿过其他 Storage Controller 和源相邻方块，上限 256 个源。
- 1.19.2/1.20.1：四个类型化能力（gas / infusion / pigment / slurry）。
- 1.20.4：四个类型化 NeoForge 能力。
- 1.21.1：一个统一 `IChemicalHandler`（`Capabilities.CHEMICAL`）。

## 构建产物

- `addons/Mekanism/Forge/1.19.2/build/libs/InfWhat_Mekanism_Addition_1.19.2Forge_1.0.1.jar`
- `addons/Mekanism/Forge/1.20.1/build/libs/InfWhat_Mekanism_Addition_1.20.1Forge_1.0.1.jar`
- `addons/Mekanism/NeoForge/1.20.4/build/libs/InfWhat_Mekanism_Addition_1.20.4NeoForge_1.0.1.jar`
- `addons/Mekanism/NeoForge/1.21.1/build/libs/InfWhat_Mekanism_Addition_1.21.1NeoForge_1.0.1.jar`

已同步到 `Build Outputs/Addons/InfWh_MEKA_BUILD/`。

## Applied Mekanistics（AE2 化学品扩展）

Applied Mekanistics 1.4.3 的 Storage Bus 查询的是它自己的能力令牌：

```text
me.ramidzkh.mekae2.MekCapabilities.GAS_HANDLER_CAPABILITY
me.ramidzkh.mekae2.MekCapabilities.INFUSION_HANDLER_CAPABILITY
me.ramidzkh.mekae2.MekCapabilities.PIGMENT_HANDLER_CAPABILITY
me.ramidzkh.mekae2.MekCapabilities.SLURRY_HANDLER_CAPABILITY
```

而不是 Mekanism 的 `Capabilities.GAS_HANDLER` 等。因此 1.19.2/1.20.1 的集成额外通过反射把同一组聚合 handler 挂到上述能力上；Applied Mekanistics 未安装时这部分自动跳过。`AttachCapabilitiesEvent` 是 Forge 的 `GenericEvent`，必须通过 `MinecraftForge.EVENT_BUS.addGenericListener(BlockEntity.class, ...)` 注册；仅用 `@SubscribeEvent`/自动订阅不会收到该事件。监听器使用 `EventPriority.HIGHEST`，保证 Storage Controller 的能力先于 Applied Mekanistics 自带的 generic wrapper 被查到。

## 已知限制

- 只做了编译/构建验证，没有在游戏内实际接 AE2 化学品总线或 Mekanism 管道抽取。
- Storage Controller 原 GUI 仍然只显示物品/流体统计；化学品通过能力接口提供给外部，不改 GUI。
- 旧版附加 jar 的 `libs/infwhat-*` 是 2.1.0b，不包含 Storage Controller；运行需要带 `infwhat:storage_controller` 的核心 2.3.5+。旧核心下集成会报警告并禁用。
- 上述 Applied Mekanistics 反射适配目前只加在 1.19.2/1.20.1 Forge 构建；1.20.4/1.21.1 的 Applied Mekanistics 能力体系未验证。
