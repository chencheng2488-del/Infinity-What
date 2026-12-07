2.1.1 的主要更新内容：

2.1.1 只发 1.7.10 和 1.12.2，其他版本仍是 2.1.0。这个版本不是通用更新，内容全部是 Thaumcraft 4/6 联动：没装 Thaumcraft 时不会注册任何新方块/物品，核心的无限源机器和 2.1.0 一致。

一、新增内容

· 序理攫扼台：放在注魔祭坛附近或结构内自动绑定，默认范围 8 格（可配 2–32）；速度倍率 1x–10x（配置上限可到 100x）；稳定度模式支持原版 / 强制数值 / 永远稳定 / 永远不稳定。1.12.2 操作 TC6 的 stability，1.7.10 操作 TC4 的 instability（0–25）。

· 奥术相复仪：放入要素样本锁定后无限供给。1.7.10 给法杖补满 vis、给晶化源质写要素；1.12.2 每 tick 给区块灵气 +1 vis，并给晶化源质写要素。

· 奥术源质溢散仪：无限源质源，零吸力、只能被抽；可按面输出，也会给半径 1–8 格内的源质罐补满，带范围预览。

· 奥术录序晶片：潜行复制奥术机器设置，对同类机器粘贴；只保存设置，不保存样本、源质和祭坛坐标。

· 配方与研究：1.12.2 是奥术工作台/注魔配方 + Thaumonomicon 研究；1.7.10 同样有对应配方和研究。

· 1.7.10 额外注册了 Thaumic Energistics 的源质提取权限，源质存储总线可以直接从溢散仪抽。

· 1.12.2 额外加了 /infwhat thaumcraftallcollect [玩家]，解锁全部 TC6 研究与要素，测试用。

二、修复

· 方块掉落列表不可变：1.12.2 的 dropBlockAsItemWithChance 走旧版 getDrops(List)，改成可追加的 getDrops(NonNullList...)，两个入口都覆盖。

· 透明/非满方块标记：删掉错误的 isOpaqueCube/isFullCube 重写，避免相邻面剔除和光照异常。

· 重复创建方块实体：删掉多余的 createTileEntity 重写。

· 拆除误伤其他维度：release/unbind 补上维度比较。

· 换世界残留状态：WorldEvent.Unload 按维度清理。

· 客户端可发 NaN/Infinity：NBT/网络读写直接拒绝。

· GUI 绑定文本压按钮、数值按钮在非 FORCE 模式仍可点：调整位置并禁用。

· 1.7.10 事件总线注册无效：1.7.10 的 EventBus.register(Object) 只按 target.getClass() 扫描，传 Class 会静默注册 0 个处理器；改为注册 ThaumcraftAltarControlManager.INSTANCE。

· 1.7.10 网络包线程不安全：没有 MinecraftServer.addScheduledTask，包处理改为入队 ConcurrentLinkedQueue，在 WorldTickEvent.START 于服务器线程消费；未启用联动时直接丢弃，避免积压。

· TC4 稳定度范围：instability 只有 0–25，GUI/方块实体都按上限收敛。

三、兼容

· 1.7.10：Forge 10.13.4.1614 + Thaumcraft 4.2.3.5 + Java 8；可选 Thaumic Energistics。

· 1.12.2：Forge 14.23.5.2860 + Thaumcraft 6.1.BETA26 + Java 8。

· 直接替换 2.1.0 的 jar，mod id 仍是 infwhat，旧存档不用迁移。

四、文件

· 1.7.10：infwhat-1.7.10-forge-2.1.1.jar
· 1.12.2：infwhat-1.12.2-forge-2.1.1.jar
