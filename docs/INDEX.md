# 文档与工作区索引

> 最近核对：2026-12-26。
>
> 当前口径：**2.3 功能开发已完成，统一发行版本为 2.3.5**（116 个构建）。**2.4 已获批准开工，按新增物品为主、微调为辅的方向实施；目标先做 1.20.1 Forge 与 1.21.1 NeoForge。** 基线构建、无 AE2 启动与 P1 的首批实现见下方记录。旧文中的「2.4 Profiles」属于已过时的路线图口径，不再作为排期依据。

## 目录结构

~~~text
docs/
├── INDEX.md
├── LTS-STRATEGY.md                     # 版本支持策略
├── .obsidian/                          # Obsidian 配置
├── core/
│   ├── public/                         # 本体中英文介绍
│   ├── items/thaumcraft/               # 本体内置的 Thaumcraft 联动资料
│   ├── release/                        # 2.1–2.3 发布说明与更新公告
│   ├── development/                    # 方向、2.2/2.3 实施记录、CI 文档
│   ├── research/                       # 版本、API 与功能可行性研究
│   └── verification/                   # 构建、冒烟清单、日志和截图
├── addons/
│   ├── shared/                         # 联动方向研究
│   ├── ars_nouveau/{overview,design,research}/
│   ├── botania/{overview,items,design,research}/
│   ├── gregtech/{design,research}/
│   ├── mekanism/                       # 介绍与版本兼容表
│   ├── modern_industrialization/{design,research}/
│   └── thaumcraft/{design,research}/
├── reports/                            # 2026-11-27 代码健康与工作区评估
├── guides/                             # 创作指南
├── assets/                             # 已整理的公开配图、横幅、图标
└── archive/                            # 历史方案与旧交接
~~~

主仓的说明入口在 [README.md](../README.md)，AI 使用声明在 [AI_DISCLOSURE.md](../AI_DISCLOSURE.md)；给后续 Agent 的仓库级约定在 [AGENTS.md](../AGENTS.md)（其中记录了 Windows 文件链接不能用 `/D:/...` 前导斜杠的规则）。

## 本体：入口与规则

- [产品方向与产品边界](core/development/Infinity-What-发展方向.md)：旧定位、非目标与路线图，文件开头已标“已归档，不要使用”。**文中 2.4 Profiles 一行已被新口径替代**，仅保留作背景。
- [版本支持策略（LTS）](LTS-STRATEGY.md)：Legacy LTS、Modern LTS、Active 的分工。正文仍按 2.3 之前的版本数量书写，引用版本清单时以现行 README 为准。
- [开发准则与交接](core/development/InfinityWhat-开发准则与交接.md)：第 1、4、5 节的硬性原则和构建坑仍有效；第 2 节是 2.2 开工前快照。
- [中文介绍](core/public/intro.zh_CN.md) · [English overview](core/public/intro.en_US.md)
- [Thaumcraft 联动四件套（逐件资料）](core/items/thaumcraft/README.md)：序理攫扼台、奥术录序晶片、奥术源质弥散仪、奥术相复仪。

## 2.4 内容与计划（已批准开工）

- [Infinity What 2.4 待加内容](core/development/InfinityWhat-2.4-待加内容.md)：经机制问答收敛的 2.4 内容与机制基线，含 A1/A2、B1–B4、C1 的机制口径；实现进行中，尚未发布。
- [Infinity What 2.4 实施计划](core/development/InfinityWhat-2.4-实施计划.md)：已批准执行的实施计划。基于远端 1.20.1 Forge / 1.21.1 NeoForge 的 2.3.5 源码，包含 API spike、P0–P8 分阶段工作、测试门槛、风险和通用抽象层取舍；当前进度见文首。
- [Infinity What 2.4 动态列表设计草稿（未实现）](core/development/InfinityWhat-2.4-动态列表设计草稿.md)：B2/B3 真动态多类型库存、旧 NBT 迁移、分页可见窗口与概率副产物设计提案；不是已实现功能。
- [2.4 P0 基线构建记录](core/verification/2.4-P0-基线构建.md)：两目标版本基线构建、无 AE2 的专用服务器启动、C1 配方 Jar 核对和实际执行的限制。
- [2.4 P8 clean build 中间快照](core/verification/2.4-P8-clean-build-中间快照.md)：round 251 最新候选两版 `clean build --offline` 成功记录与新 jar SHA-256（1.21.1 `02DF1D96…371B8`、1.20.1 `74A1987…34A`）；只是构建检查，不是 P8 或整体验收通过。
- [2.4 最终候选生产启动验证](core/verification/2.4-生产启动-最终候选-round252.md)：round 252 最新 jar 在两套临时生产目录（AE2/GuideME/Curios/Relics/OctoLib/Architectury）启动到 `Done`；旧测试世界有历史缺模组/registry/Curios 日志，未作为整体验收。
- [2.4 P8 独立加载与新世界](core/verification/2.4-P8-独立加载-新世界.md)：最新候选 jar 各自在只放 InfinityWhat 的新目录/全新世界启动到 `Done`（5.581s/11.240s，ERROR 0）；另在本地可用全部组合（AE2/GuideME/Curios/Relics/OctoLib/Architectury）的干净新世界启动到 `Done`（5.075s/14.597s），InfinityWhat 识别 AE2、无自身异常，Forge 有 Curios/更新检查等第三方日志；不含其它模组子组合、客户端或旧功能回归。
- [2.4 B4 行为验收与修复：真实三级调配台大额药水合并、即时效果、饱和与 hiddenEffect 链（两版）](core/verification/2.4-B4-药水合并溢出与hidden链修复.md)：真实`infwhat:inf_super_brewing_stand_iii`的`mixPotions()`+真实药水数据发现两版共有缺陷：`MobEffectInstance`拷贝构造器不复制hiddenEffect，旧`PotionEffectMerger.add`首次克隆用拷贝构造器导致第一瓶hidden链丢失且无法合并。两版各只改`brewing/PotionEffectMerger.java`：首次出现递归`copyPreservingHidden`深拷贝（Forge保留FactorData），新tips Neo`fae991c6`/Forge`a02b9e71`。Neo修复后真实三级台：A普通药水x2/B滞留药水x1颜色112233/445566，外层DAMAGE_BOOST时长`INT_MAX−5`+20→2147483647、输出等级255（increment饱和后1.21.1构造器钳255），即时HEAL时长1等级13，hidden1 MOVEMENT_SPEED时长`INT_MAX−10`+30饱和MAX等级8，hidden2 REGENERATION时长120等级2；输出滞留×1、A剩1、B空、颜色445566，`RESULT finalPass=true basicOk/outerDurationCappedAmplifierClamped255/instantDuration1AmplifierIncremented/hiddenChainMerged/colorOk全true`。Forge1.20.1原版NBT实测限制：Amplifier按byte存取、HiddenEffect递归复用外层效果类型；真实NBT路径三层同效果DAMAGE_BOOST、等级100/100得`NBT_OUTER amplifier=101 durationMAX`、HEAL时长1等级13、hidden时长MAX/120等级8/2、颜色445566，NBT各项全true；纯内存`PotionEffectMerger.merge`不同hidden类型（speed/regen）外层等级`INT_MAX−1`/0得`PURE_MERGE outerAmp=2147483647 pureOuter=true`、`PURE_HIDDEN speedDuration=MAX speedAmp8 regenDuration120 regenAmp2 pureHidden=true`。Forge最终`RESULT finalPass=true ... pureOuterAmplifierSaturatedIntMax=true pureHiddenDiffTypesMerged=true`。归档Neo7行/Forge9行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；纯生产重建无Temp/B4POTION类，jar Neo655,778/Forge654,410字节，工作树clean。边界：仅DAMAGE_BOOST+HEAL与两层hidden；Neo真实数据不同hidden类型，Forge真实NBT受格式限制同类型、不同类型仅纯内存；未测更深链/ambient等标志/非空FactorData/自定义cures/模组药水子类/GUI网络存档实际饮用。
- [2.4 A1 行为验收：真实 Curios 槽位中的不朽图腾识别、飞行/宽限与伤害保护（两版专用服）](core/verification/2.4-A1-Curios真实槽位实测.md)：两版隐藏专用服加载本地真实Curios（Neo `curios-neoforge-9.4.2+1.21.1.jar`、Forge `curios-forge-5.14.1+1.20.1.jar`）及测试数据包`data/curios/curios/entities/player.json`给`minecraft:player`分配10个真实槽位（jar本身只有槽位定义无玩家分配），无其它模组；探针通过真实Curios API `getCuriosInventory`+`setEquippedCurio("charm",0,stack)`装备/清空，原版主栏/盔甲/副手图腾始终0；真实`ServerPlayer`测试子类清出生保护（Neo `spawnInvulnerableTime`/Forge SRG `f_8921_`），生产`CuriosCompat`桥读取真实Curios装备栏并投递真实玩家tick/`hurt(generic,1000)`。两版一致：`SETUP selectedSlot=charm equipped=true inventoryTotem=0 equippedStacksTotem=1 initialOk=true`；`EQUIPPED_TICK flight=2147483647 immortality=-1 curiosEquipped=true potionDuration=200 ok=true`；`DAMAGE_PROTECTED applied=true health=6.0 alive=true curiosEquipped=true inventoryTotem=0 flightMAX potion200 amp1 ok=true`；清空槽后`REMOVED_TICK removed=true flight=1200 immortality=100 ok=true`；重置20血后受1000伤害`REMOVED_GRACE applied=true health=6.0 alive=true curiosEquipped=false flight=1200 immortality=100 potion200 ok=true`；下一tick重装`REEQUIPPED flightMAX immortality-1 curiosEquipped=true inventoryTotem=0 ok=true`，再受伤害`REEQUIPPED_PROTECTED applied=true health6 alive curiosEquipped=true inventoryTotem0 flightMAX potion200 ok=true`。两版`RESULT finalPass=true initialAndEquippedTickAndDamage/removedTick/removedGrace/reequipped/reequippedProtected全true`。各归档10行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；无生产改动tips仍`e6e61e86`/`b09a4b16`，清理目录探针后纯生产jar Neo655,660/Forge654,297字节无Temp/A1CURIOS类，工作树clean。边界：玩家无网络连接，槽位由Curios API装备/清空非真实客户端GUI；只测单图腾charm槽；Curios `isEquipped`按gameTime缓存，同tick取下重装立刻查会旧miss，重装检查放到下一tick；未测多槽/槽位修改/Curios掉落保存/属性同步或真实死亡界面。
- [2.4 B2 行为验收与修复：经验取整、机器余量保留、玩家 totalExperience 整数溢出防护（两版）](core/verification/2.4-B2-取经验取整与溢出修复.md)：B2规格要求说明经验取整边界。两版隐藏专用服新世界只装候选探针jar，真实3生牛肉→3熟牛肉累积`storedBefore=1.0499999821186066 returned=1 storedAfter=0.04999998211860657 playerTotal=1`。反射注入机器私有`storedExperience`边界：`0.9999→returned0 remaining0.9999`；`12.9→returned12 remaining≈0.9 playerTotal13`。发现真实生产缺陷：旧两版`takeStoredExperience`一次发`floor(storedExperience)`，而两版原版`Player.giveExperiencePoints`用`totalExperience+amount` int加法后clamp；修复前Neo探针在玩家total13时取2147483646，机器返回2147483646但玩家总数从13溢出回零（Forge修复前未单跑超大值，但代码/字节码同构）。两版各修改`block/entity/InfFastFurnaceBlockEntity.java`的`takeStoredExperience`：`capacity=max(0, INT_MAX-max(0,totalExperience))`、`grant=min(points,capacity)`，`grant<=0`返0不扣机器，否则只扣/只发`grant`并返回实际发放量。修复后两版：玩家total13取`2147483646.9→returned2147483634 remaining≈12.9 playerTotal2147483647`；玩家已满时`5.5→returned0 remaining5.5 totalMAX`；重置接收者后`2147483647.5→returnedMAX remaining0.5 totalMAX`；`5000000000.75`多取 step1 MAX/剩2852516353.75、step2满额0/不变、重置后step3 MAX/剩705032706.75、step4 705032706/剩0.75、step5 0/剩0.75，总发放5,000,000,000最终机器留0.75。两版`RESULT finalPass=true actualAccum/fractionBelowOne/fraction12_9/nearIntMaxCapped/saturatedNoGrant/intMaxPlusHalf/multiOverflowCapped全true`。归档两版各16行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；纯生产重建无Temp/B2XP类，新tips Neo`e6e61e86`/Forge`b09a4b16`，jar Neo655,660/Forge654,297字节，工作树clean。边界：超大值反射注入非真实十亿次累积；接收者FakePlayer无客户端/网络，只断言机器返回/剩余与玩家totalExperience不回绕，不断言超大值等级/进度/HUD；未测大额存档重开/NBT精度、负值NaN、XpChange事件交互或实际花经验释放容量（探针重置公开字段模拟容量）。
- [2.4 B4 行为验收：真实重力落砧精确10格不升级、11格升级的阈值边界（两版专用服）](core/verification/2.4-B4-落砧10与11格精确边界实测.md)：两版隐藏专用服新世界只装候选探针jar，在(8,180,8)与(12,180,12)放一级`infwhat:inf_super_brewing_stand`(顶面y181)，第80tick用原版`FallingBlockEntity.fall`从(8,191,8)/(12,192,12)生成真实下落铁砧(`entityStartY=191.0/192.0`)，服务器真实tick运行100tick，探针监听真实`EntityLeaveLevelEvent`。两版一致：两枚铁砧均`LEAVE currentY=181.0 blockPos={8,181,8}/{12,181,12} block=minecraft:anvil`；`CASE_DROP_10 startY=191.0 leaveY=181.0 delta=10.0 targetTier1Kept=true landingAnvil=true fallingRemaining=0 ok=true`，恰好10格不满足`>10`，目标仍一级且落点保留铁砧；`CASE_DROP_11 startY=192.0 leaveY=181.0 delta=11.0 targetTier2Upgraded=true landingAir=true fallingRemaining=0 ok=true`，11格升级为二级且落点清为空气；两版`RESULT finalPass=true case10Ok=true case11Ok=true rule=upgradeOnlyWhenDropStrictlyGreaterThan10`。两版各归档8行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；无生产改动tips仍`9ddd7f25`/`13ec23e1`，删目录探针后纯生产重建无Temp类。仅默认未损坏普通铁砧竖直落向一级台，未测其它铁砧材质/变体、碰撞偏移/推动、玩家路径、同tick多铁砧同目标、重启/卸载中断或升级后BE数据保留。
- [2.4 B4 行为验收：TNT 升级缺材料失败时按已投入种类各扣1、缺项不补、扣空丢弃实体（两版专用服）](core/verification/2.4-B4-TNT失败材料矩阵实测.md)：两版隐藏专用服新世界只装候选探针jar，三个相隔16格水池（中心(8,8)/(24,8)/(40,8)，y179石底、y180 3×3水源）各放二级物品与材料实体；所有`ItemEntity`无重力零速度，真实`PrimedTnt`源无重力fuse10000，直接`level.explode(tnt,center,0.1F,false,Level.ExplosionInteraction.TNT)`走生产`onExplosionDetonate`。两版一致：①只投火药×2、缺形态精华与龙息→目标仍`infwhat:inf_super_brewing_stand_ii`且未移除，`gunpowderAfter=1 gunpowderRemoved=false ok=true`；②投形态精华×2+龙息×2、缺火药→目标仍二级，`essenceAfter=1 breathAfter=1`两实体保留，`ok=true`；③只投形态精华×1、缺火药与龙息→目标仍二级，`essenceStackAfter=0 essenceRemoved=true ok=true`扣空后实体丢弃。两版最终`RESULT finalPass=true oneTypeOk=true twoTypesOk=true emptiesOk=true explosionStrength=0.1 directSource=PrimedTnt`。两版各归档6行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；无生产改动tips仍`9ddd7f25`/`13ec23e1`，删除目录探针后纯生产重建无Temp类。边界：0.1强度直接爆炸专测失败扣料，失败分支不保护目标/剩余材料，不宣称满强度自然爆炸下失败产物存活；未测同种材料多堆叠顺序、多目标/多TNT、极值数量或自定义名称目标失败。
- [2.4 B1 行为验收：自动充电默认关闭、仅放置者、离线不充、跨维在线、治理/机器开关门控与充电槽（两版专用服）](core/verification/2.4-B1-自动充电在线离线跨维实测.md)：两版隐藏专用服新世界只装候选探针jar，临时给`minecraft:stick`挂仅测试用真实`IEnergyStorage`能力（容量1000 FE、初始0可充可放；Neo `RegisterCapabilitiesEvent.registerItem`、Forge `AttachCapabilitiesEvent<ItemStack>`，测后删除夹具与探针）。真实`infwhat:inf_energy_generator`在(2,200,2)，输出开/ALWAYS；真实`ServerPlayer` owner、陌生人与下界owner放入真实`PlayerList.playersByUUID`做在线查询。`SETUP configAutoChargeDefault=false generatorAutoCharge=false outputEnabled=true redstone=ALWAYS infiniteConfig=true/true ownerFound=true netherOwnerDim=minecraft:the_nether capacity=1000`。默认关：`DEFAULT_OFF autoCharge=false ownerMain/armor/off=0 strangerMain=0`。手动开启后一tick：`ONLINE_OWNER ownerMain=1000 ownerArmor=1000 ownerOff=1000 strangerMain=0`；移除owner：`OFFLINE_OWNER ownerFound=false owner三处0 stranger0`。充电槽：`validStick=true validStoneBlockItem=false insertRemainderEmpty=true immediateEnergy=1000`，tick后仍`charged=1000`而离线owner物品0。owner置于下界ServerLevel：`CROSS_DIM generatorDim=minecraft:overworld ownerDim=minecraft:the_nether ownerFound=true netherOwnerStick=1000 strangerMain=0 offlineOwnerStick=0`。内存关全局治理：`GOVERNANCE_OFF infiniteConfig=false effectivelyInfinite=false autoCharge=true ownerOnline=true netherOwnerStick=0`；恢复治理但关机器输出：`OUTPUT_OFF input true/outputEnabled=false/effectivelyInfinite=false/netherOwnerStick=0`；恢复输出：`RESUME effectivelyInfinite=true netherOwnerStick=1000`。两版最终`RESULT finalPass=true defaultOff/onlineOwner/offline/chargeSlot/crossDim/governanceOff/outputOff/resumed/configRestored全true`。两版各归档13行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；无生产改动tips仍`9ddd7f25`/`13ec23e1`；清理目录探针夹具后纯生产重建无Temp/AUTOCHARGE类。边界：能力夹具是临时内存储能木棍，不是第三方真实可充电模组物品；在线/离线/未真实登录退出，跨维非真实传送；配置只改内存；红石仅ALWAYS，未断言HIGH/LOW/PULSE下自动充电语义。
- [2.4 B2 行为验收：输出部分容量、只停对应配方、阻塞不吞料与恢复处理（两版专用服）](core/verification/2.4-B2-输出满部分批量与恢复实测.md)：两版隐藏专用服新世界只装候选探针jar，真实`inf_fast_furnace`在(2,200,2)，真实`outputs.insert`预填`cooked_beef=2147483645`(`Integer.MAX_VALUE−2`)，输入生牛肉5+生鳕鱼3。首轮真实tick两版均`outputBeef=2147483647 outputCod=3 inputBeefRemaining=3 inputCodRemaining=0 storedXp=1.7499999701976776(≈1.75) partialOk=true`：熟牛肉只剩2容量所以二分批量只接收2份达int上限，生牛肉5→3不吞；生鳕鱼3份同tick照常处理为熟鳕鱼3份，经验=(2+3)×0.35。再等20t两版仍`outputBeef=2147483647 outputCod=3 inputBeefRemaining=3 storedXp≈1.75 stableOk=true`，阻塞期间原料不减少、经验与已完成输出不变。真实`outputs.extract(index,Integer.MAX_VALUE,false)`清掉熟牛肉输出（extractedBeef=2147483647,freed=true,inputBeefStill=3）后再3t：两版`outputBeef=3 outputCod=3 inputBeefRemaining=0 inputCodRemaining=0 storedXp=2.799999952316284(≈2.8) resumedOk=true`，总处理2+3+3=8份，无复制/吞料/重复经验，`RESULT finalPass=true setupOk/partialOk/stableOk/resumedOk全true`。两版各归档8行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；无生产改动tips仍`9ddd7f25`/`13ec23e1`，删测试目录探针后纯生产重建无Temp类。边界：BE真实列表API预填/清出而非GUI或管道；只测熟牛肉/熟鳕鱼两种确定性成品，未测容器剩余物、多输出剩余物或多配方同时堵塞、ops上限组合、owner提示节流。
- [2.4 B2 行为验收：同输入多配方优先级与三层 tie-break（两版专用服）](core/verification/2.4-B2-配方优先级与tie-break实测.md)：两版隐藏专用服新世界只装候选探针jar与13条自定义原版烹饪数据包配方`c2prio:*`（Neo pack_format48/recipe目录、Forge15/recipes目录，无其它模组）。生产`CookingRecipeResolver.select`四组实测：苹果的7条配方含smelting(时间1/经验100)、campfire(2/100)、smoking(3/100)、blasting_slow_highxp(时间100/经验100)、blasting_fast_lowxp(时间20/经验1)、blasting_b_tie(20/5/ID较大)、blasting_a_tie(20/5/ID较小)，两版均选`c2prio:blasting_a_tie`→`minecraft:emerald`经验5.0时间20优先级0，证明类型优先级压过更快更高经验、同类时间压过经验、经验压过ID、ID字典序最小者胜。羽毛3条smoking慢/低经验(时间50/经验0.1/皮革)仍压过更快更高经验campfire与smelting；骨头2条campfire(50/0.1/骨粉)压过smelting(时间1/经验100)；木炭仅smelting一条命中钻石经验7.5时间100；两版4组全`ok=true`。真实`infwhat:inf_fast_furnace`插入苹果2+羽毛1+骨头1+木炭1，两版均产出`emerald=2 leather=1 boneMeal=1 diamond=1 totalOutput=5 inputRemaining=0 machineOk=true`，无落败配方产物、无复制/吞料；`RESULT finalPass=true resolverOk=true machineOk=true`。两版各归档9行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；无生产改动tips仍`9ddd7f25`/`13ec23e1`，清理目录探针后纯生产重建无Temp类。仅原版四类序列化器的数据包配方，非第三方模组自定义RecipeType/子类；未测特殊字符/跨命名空间ID排序或非法值。
- [2.4 B2 行为验收：真实 `/reload` 配方缓存失效与机器切换产物（两版专用服）](core/verification/2.4-B2-真实reload配方缓存实测.md)：两版隐藏专用服、新世界只装候选探针jar与自定义数据包`c2probe:beef_blasting_test`（`minecraft:blasting`，`minecraft:beef`→`cooked_porkchop`，time20/exp0.35；Neo pack_format48/recipe单数，Forge15/recipes复数）。真实`CookingRecipeResolver.select`先以探针`ItemStack(beef,5)`填缓存`cacheSize=1`；真实`inf_fast_furnace`在(2,200,2)插入生牛肉100000份，临时内存ops64（旧值2147483647已恢复，`oldOpsRestored=true`）。基线两版`resolvedId=c2probe:beef_blasting_test result=cooked_porkchop cookingTime=20 priority=0 baselineOk=true`；首输出后`porkBefore=64 remainingBefore=99936 cacheBefore=2`。运行中改写数据包结果→`cooked_chicken`并通过服务器命令分发器执行真实`/reload`；两版均收到`OnDatapackSyncEvent`（`count=1 player=null relevantPlayers=0`），`triggerToUpdateTicks=1`时`result=cooked_chicken pork=64 chicken=64 remaining=99872 cacheSize=1`。再等40t：同一重载前缓存`ItemStack`对象重新解析为`c2probe:beef_blasting_test`结果`cooked_chicken`(`sameObjectResolvedAfter=true`)；真实机器`porkFinal=64 chickenFinal=2624 remainingFinal=97312`（总处理2688=42×64，无复制/吞料），两版`recipeUpdated/resolvedAfterChicken/machineChickenProduced/machineConsumedMore/pass/finalPass`全true。归档两版各11行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；无生产改动tips仍`9ddd7f25`/`13ec23e1`，清理目录探针后纯生产重建无Temp类。只覆写同一配方ID结果；未测增删配方ID/改原料时间经验/失败重载/4096上限压力或完整优先级tie-break向量。
- [2.4 C1 行为验收：AE2 简化处理器实际取走/消耗、配方治理移除与热恢复（两版生产环境）](core/verification/2.4-C1-AE2合成与配方治理恢复.md)：两版隐藏专用服分别跑正常+热重载、启动禁用+热恢复、无AE2六组，真实AE2/GuideME（Neo AE2 19.2.20+GuideME 21.1.22；Forge AE2 15.4.12+GuideME 20.1.15）。正常启动 Neo total1808/infwhat27/ae2491/other1290；Forge total1621/infwhat25/ae2422/other1174；两版原始`ae2:inscriber/calculation_processor`、`engineering_processor`、`logic_processor`(类型`ae2:inscriber`)均在。三种简化配方匹配正确ID/产物，真实服务端`ResultSlot.onTake`取走后均`gridEmpty=true added=true inventoryCount=1`（输出对应处理器×1），六个用例全ok，但仍非客户端光标/菜单网络点击。发现并修复生产缺陷：旧`RecipeGovernance.apply`在`disableRecipes=false`时直接返回且未缓存被移除配方，禁用后改回false并reload配方不恢复；两版修复为缓存被移除的`infwhat`配方、重复apply幂等、重新开启时按ID去重合并恢复并清缓存。修复后运行时禁用两版`infwhat`27→0/25→0、total1808→1781/1621→1596，AE2 491/422条与其它1290/1174条全保留，原三种原料匹配均none；再改回false+reload恢复27/25条，total/c1Present/AE2原配方全回基线，`idempotent=true liveReenableRestored=true finalPass=true`。启动前`disableRecipes=true`亦在ServerStarted移除27/25条，热恢复回1808/1621且totalMatches=true、restored=true；无AE2组total1314/infwhat24与1196/infwhat22、ae2=0、C1三条均缺失。六份完整日志自身ERROR0且全日志ERROR/FATAL0；清理测试目录/探针后纯生产重建无Temp类，两版新tips `9ddd7f25`/`13ec23e1`（各只改`RecipeGovernance.java`）。边界：未真实客户端JEI/EMI缺料显示、未运行AE2压印器机器、未走真实`/infwhat reload`命令/OP/AuditLog或数据包`/reload`组合。
- [2.4 A1 行为验收补全：真实 ServerPlayer.hurt 伤害管线、宽限期与副手/盔甲图腾（两版专用服）](core/verification/2.4-A1-实际伤害管线实测.md)：两版隐藏专用服新世界、无其它模组，用不接客户端的真实`ServerPlayer`（探针覆盖消息/效果同步钩子避免发包NPE、反射清出生保护）直接调用`hurt`/`kill`并投递真实玩家tick事件，伤害经真实`ServerPlayer.hurt→原版伤害/死亡处理→CommonHooks.onLivingDeath→LivingDeathEvent`进入生产处理器。主栏图腾+`DAMAGE_BOOST`(200t/amp1)：初始`flight=2147483647 immortality=-1 health=20 totem=1`；`generic 1000F`、`genericKill Float.MAX_VALUE`、`player.kill()`、`fellOutOfWorld Float.MAX_VALUE`四次均`applied=true health=6.0 alive=true totem=1 potionDuration=200 amplifier=1 flight=2147483647`；两版`LivingEntity.kill()`字节码均为`hurt(genericKill(),Float.MAX_VALUE)`。移走主栏图腾后tick得`totem=0 flight=1200 immortality=100 potionDuration=200`，期内再受`generic 1000F`仍受保护为6血不死、Immortality100与Flight1200保留、图腾0。副手或`armor[2]`放回图腾后tick均恢复Flight MAX、移除Immortality、totem1，再受1000伤害均受保护且图腾保留。两版`finalPass=true initial=true normal=true genericKill=true playerKillMethod=true void=true graceSilent=true offhand=true armor=true`；各归档12行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0。测试目录与探针已删，纯生产重建无Temp类，无生产改动tips仍`3e5cc892`/`0d880974`。边界：无网络/未入玩家列表的真实ServerPlayer，探针跳过聊天与效果同步，不是客户端死亡界面/真实`/kill`命令/Curios槽/保存重开；未测提示文本次数、宽限精确到期或其它伤害标签。
- [2.4 A2 行为验收补全：冷却、重复请求序号、登出清理与材料数量/副手边界（两版生产 Relics 环境）](core/verification/2.4-A2-冷却去重与材料边界实测.md)：两版隐藏专用服装真实Relics+Curios+OctoLib+Architectury，FakePlayer真实`reflective_necklace`/`reflection_necklace`4件+1阶图腾4个，主钻石3/副手3，XP10，经生产`RelicUpgradeServer.select`：第1次成功XP10→9主3→2图腾消耗；同tick新序号第2件被冷却拒且XP9/主2/副3/遗物/图腾全不变；等43t>冷却40后新序号成功XP9→8主2→1、第2件不可提升；临时cooldown0/materialCount2下重复序号1003被抑制（XP8/主1/副3/第3件仍可提升/图腾仍在），换1004成功XP8→7主1→0副3→2，再1005成功XP7→6副2→0；真实EVENT_BUS.post(PlayerLoggedOutEvent)后同序号1005首次接受、再重复被抑制。两版 `firstOk/cooldownBlockedOk/secondOk/duplicateBlockedOk/freshSequenceOk/offhandSplitOk/logoutClearedOk=true finalPass=true restored=true`。附2份摘录，自身ERROR0；完整日志仅有既有第三方RuntimeDistCleaner/Forge Curios talisman日志。无生产改动tips仍 `3e5cc892`/`0d880974`；仅服务端FakePlayer直接调用+真实登出总线，未测客户端/网络包/Curios槽/高阶物品。
- [2.4 B3 模组适配实测：Industrial Foregoing 录制型水培模拟处理器（两版专用服）](core/verification/2.4-B3-IF录制处理器实测.md)：两版隐藏专用服装真实IF+Titanium（Neo 3.6.40/4.0.58、Forge 3.5.28/3.8.37），用真实 `industrialforegoing:hydroponic_simulation_processor` 物品按IF Simulation格式写入有效录制数据（Neo真实DataComponent、Forge根NBT）。两版 `SeedAdapterRegistry.find` 均命中 `infwhat:industrial_foregoing_processor`；Executions=200/efficiency1.0/Count种子2000、钻石400直接产出种子10+钻石2，无数据与Executions=0处理器均被拒。放入真实B3（临时growth100、能量intmax、水1M）运行48t，两版恰产出 `seeds=40 diamonds=8 other=0`，能量2147483647→2147479647（−1000FE）、水1,000,000→999,960（−40mB），种子行仍1且适配器在行内命中，`directOk/machineOk/restored/finalPass=true`。Forge仍有IF既有Patchouli/forge:plastic两条第三方解析错误，自身ERROR0；归档两版摘录。无生产改动tips仍 `3e5cc892`/`0d880974`。录制负载为按格式构造，不是IF机器实际录制；未测分数随机/异常负载/存档重开/客户端。
- [2.4 P8 新功能存档回归：B1 无限 FE 发生器与 B4 超级调配台的保存/重启续跑（两版专用服）](core/verification/2.4-P8新功能B1B4重启持久化.md)：两版各新世界同jar先后启动两次。B1放(5,200,5)配置输出开/mask63/混合六面速率[11,22,33,44,55,66]/ALWAYS/脉冲7/13/owner UUID/autoCharge true，东侧B3接收；B4 III级放(10,200,5)真实tick把3瓶水酿成粗制药水后材料槽放glowstone_dust×5，并填转化splash_potion×2、形态精华form_essence×5、混合A potion×3、混合B splash_potion×4、输出lingering_potion×2。首启30t后两版 `b1Total=1980 b3Energy=1980 bottlesBrewed=true b4State=true firstOk=true restored=true saved=true`，优雅退出。二次启动尚未开治理两版 `SECOND_LOAD` 全部读回一致（owner/autoCharge/速率/脉冲/累计1980、B3 1980FE、B4 III级/3粗制药水/全部槽位与药水组件），`infiniteBeforeGovernance=false`；预热60t累计仍1980，开治理30t后 `totalAfter=3960 energyAfter=3960 b1Continued=true b3Continued=true b4Stable=true restored=true finalPass=true`。附首/次启动4份日志，自身ERROR0；无生产改动tips仍 `3e5cc892`/`0d880974`；仅B1/B4一次重启，autoCharge实际玩家/充电槽、PULSE相位、B4再操作及客户端未测。
- [2.4 P8 可选模组组合矩阵：补齐 MA / Industrial Foregoing / Ars Nouveau / Cobblemon（两版专用服）](core/verification/2.4-P8可选模组组合矩阵-补齐缺失版本.md)：从Modrinth临时下载并SHA-512校验缺失模组与前置（Neo 8个/Forge 7个，约310MB，不入库）。最终纯生产jar每组新世界/配置隐藏启动：Neo MA+Cucumber `Done4.671s`、IF+Titanium `4.968s`、Ars+Curios+GeckoLib `5.209s`、Cobblemon+Kotlin `4.891s`、本地6+新8共14jar全部 `6.624s`；Forge MA+Cucumber `15.569s`、IF+Titanium `13.791s`、Ars+Curios `12.270s`、Cobblemon+Kotlin `13.613s`、本地6+新7共13jar全部 `15.615s`。所有组InfinityWhat自身ERROR=0；Neo各单组无第三方ERROR，全部组合仅有既有RuntimeDistCleaner/Curios example日志；Forge IF有2条第三方错误（缺可选Patchouli的`patchouli:guide_book`解析与`forge:plastic`进度）、Cobblemon有13条第三方错误（coremod biome变换+12条`adorn:`掉落表）、Forge全部合并两类加既有2条共17条第三方ERROR，仍到Done，不是无错误整合包验收。缺前置负例两版均加载阶段退出：MA缺cucumber(Neo[8.0.16,)/Forge[7.0.5,))、IF缺titanium([3.2.8,)/[3.8.32,))、Cobblemon需kotlinforforge(5.10+/3+ language provider)、Ars缺curios [1.19-5.0.7.1,)及Neo缺geckolib [4.2.1,)。归档19份完整日志，下载jar/临时目录/进程清理；无生产改动tips仍 `3e5cc892`/`0d880974`。仅启动级，不含客户端或跨模组功能交互。
- [2.4 P8 长时运行观察：B2/B3 持续负载下的 tick、GC 与存活堆趋势（两版专用服）](core/verification/2.4-P8长时运行-GC与内存趋势.md)：两版各新世界专用服 `-Xms1G -Xmx4G -Xlog:gc`，隐藏 `javaw.exe`，强制chunk0,0，3600真实tick（约180s），每100t采样共36点。B2 ops=64持续轮换9种食材，184次×1024共188,416全部处理为同数产物、XP1,791→60,825；B3 11种子行+全部产物类型预填（Neo1356/Forge1276），growth100、能量int上限/水1M，产物43,392→53,147 / 40,832→50,532，能量−3.41M FE、水−34,100mB。基线显式GC后存活堆Neo181.8MB/Forge273.5MB，结束显式GC后181.5/273.8MB（−0.3/+0.3MB）；自然采样已用堆Neo209→355.3MB（自然GC0次0ms），Forge升到852.5后一次Young GC 2ms降至281.2再升至514.3MB；含结束显式GC总GC2次115ms/3次148ms。tick全部36窗平均mean0.337/1.123ms、平均p950.691/2.118ms、最坏sample max16.137/11.377ms均首窗，去首窗后最坏4.219/8.631ms。两版finalPass=true restored=true，自身ERROR/异常0；附服务器采样、GC日志。无生产改动tips仍 `3e5cc892`/`0d880974`；仅约3分钟合成专用服负载，非小时级/客户端/全资源证明。
- [2.4 P8 存档回归：旧 2.3.5 世界直接升级到 2.4（两版专用服）](core/verification/2.4-P8旧2.3.5世界直接升级.md)：从旧基线 `e0c73ac2`/`373efbc0` 离线构建2.3.5 jar，在全新专用服真实创建并保存旧世界：无限钻石发生器(2/t、脉冲7/11、输出开)、无限水发生器(1mB/t、脉冲9/13)、带无限绿宝石模板源的旧存储控制器、已链接的旧运输节点对(半径1、INPUT/OUTPUT、速率4、钻石过滤)。随后删除旧jar、同文件名换2.4候选jar，保留同一world/config直接启动。两版 `loadedOk=true`：模板/无限/输出/速率/脉冲/批量全保留，控制器 `1源/1项 emerald x2147483647`，节点链接UUID/方向/速率/过滤保留。升级后增加新箱子与新B3，向旧节点源箱放8钻石，40真实tick后两版均 `itemOut=80 waterOut=40 transportOut=8 transportIn=0`、`finalPass=true restored=true saved=true`；旧config自动补新键(Neo 3177→5889并留bak，Forge 2994→5430)，无InfinityWhat ERROR/异常/缺注册。附旧建世界与新加载4份日志；无生产改动tips仍 `3e5cc892`/`0d880974`。仅专用服一次旧→新→保存，未测客户端/第三方/二次重启/自定义旧配置全键保留。
- [2.4 P8 旧功能回归第六组：Loot Studio 世界数据包覆盖与 AuditLog 权限审计](core/verification/2.4-P8-LootStudio与AuditLog回归.md)：两版隐藏窗口专用服，对原版 pig 表 `minecraft:entities/pig` 直接调用 Loot Studio 服务并执行真实 `/infwhat loot` 命令。两版各15项检查全true：list含pig（Neo130/Forge124）、导出文件与原版结构化一致、非法文件名/非对象JSON/缺失与坏导入拒绝；setSimpleDrop→add→update→remove→clear→import→writeJsonOverride 每步下一tick资源管理器可见，Neo `loot_table`/format48、Forge `loot_tables`/format15，pack被选中；reset删除并恢复原版、二次reset返回false仍原版。非OP执行loot set返回0且无文件/审计；OP list/set/reset/reload返回1，set写出diamond3/2..4后reset恢复原版；AuditLog恰3条合法JSONL（loot_set/reset/reload），非OP不审计，引号反斜杠往返正确，auditEnabled=false跳过写入，最终配置恢复。附两版日志；无生产改动tips仍 `3e5cc892`/`0d880974`；未测GUI/网络/实际掉落掷骰/全部异常分支。
- [2.4 P8 旧功能回归第五组：配置复制器全量/分项粘贴与 ALL 模式红石修复](core/verification/2.4-P8配置复制器回归-ALL红石修复.md)：两版隐藏窗口专用服，用真实 `ServerPlayer` 调用旧复制器 `useOn/use`。首跑两版均复现 ALL 整份模式漏贴红石：卡带保存且单 REDSTONE 模式可写 `PULSE 7/13`，但物品/流体 ALL 后仍是基线 `ALWAYS 20/20`。两版生产修复在物品与流体 ALL 分支补 `applyRedstoneConfiguration`（提交 `3e5cc892`/`0d880974`）。修复后两版 `finalPass=true`：物品/流体 ALL 全字段（含 `PULSE 7/13`、`PULSE 9/15`）正确，OUTPUT/RATE/REDSTONE/BATCH 只改对应字段，空气循环 ALL→OUTPUT→RATE→REDSTONE→BATCH→ALL、清空后粘贴拒绝、空卡/物品↔流体/节点↔物品类型不匹配不改目标、节点半径6/视觉关/过滤两项复制粘贴及非owner无OP拒绝均通过。附修复前后4份日志；仅服务端典型配置，未测超限拒绝/旧卡迁移/存档重开/GUI。
- [2.4 P8 旧功能回归第四组：运输节点物品/流体/能量真实 tick 传输（两版专用服）](core/verification/2.4-P8运输节点回归-物品流体能量.md)：两版隐藏窗口专用服，两条已链接节点对。物品箱16钻石按4/次、B3水1000mB按100/次、旧能量发生器→B3 FE按100/次；首周期/第二周期各隔10t，`4/12、100/900、FE100` → `8/8、200/800、FE200`，第10周期终态物品16/16、水0/1000、FE1000。关闭能量通道35t严格保持1000，重开5t后+100到1100；两版 `setupOk/firstOk/secondOk/finalOk/stopOk/resumeOk=true`、`finalPass=true`、治理配置恢复、自身无ERROR/Exception。附原始日志；无生产改动tips仍 `f05caf12`/`fcf5cd9f`，仅基础三通道子集，过滤器/MIXED/满目标/重载/GUI等未测。
- [2.4 P8 旧功能回归第三组：存储控制器跨源扫描、聚合、抽取与重扫](core/verification/2.4-P8存储控制器回归.md)：两版隐藏窗口专用服真实tick，布置3个旧物品源（钻石×2、绿宝石×1）、3个旧流体源（水×2、熔岩×1）和装5金苹果的相邻箱子。自动扫描得 `itemSources=3/mergedItems=2`、`fluidSources=3/mergedFluids=2`，箱子未暴露；物品/流体能力为只读抽取门面，无限源模拟/真实抽取与 `Integer.MAX_VALUE` 请求均保模板且数量不耗尽，1000物品请求每次只回64；有限绿宝石源可从控制器抽出1并清空源、重扫后槽消失；拆熔岩发生器等待真实tick自动重扫为2流体源/1水罐。两版 `pass=true`、自身无ERROR/Exception，附原始日志；无生产改动tips仍 `f05caf12`/`fcf5cd9f`，仅基础聚合抽取子集。
- [2.4 P8 旧功能回归第二组：ServerGovernance 配置 reload](core/verification/2.4-P8治理配置reload回归.md)：两版隐藏窗口专用服真实修改 `config/infwhat.toml` 并调用 `ServerGovernance.reload(server)`，以旧物品/流体发生器为观察对象。默认/写false reload时严格0/0与80/40停住，写true reload后各产80个/40mB，再关停严格保持，再启到160/80；写非法布尔值reload返回false且上一份有效治理继续生效到240/120，恢复原文件reload成功且finalOverride=false，两版pass=true。附日志；无生产改动tips仍 `f05caf12`/`fcf5cd9f`，仅测dedicatedServerInfinite键，其它旧功能未回归。
- [2.4 P8 旧2.3.5功能回归第一组：旧物品/流体发生器与治理强制关闭](core/verification/2.4-P8旧发生器回归-治理强制关闭.md)：两版隐藏窗口专用服真实tick，旧物品发生器2钻石/t、旧流体发生器1mB/t；开启治理40t产出80/40，`ServerGovernance.forceOff` 期间严格保持80/40，恢复后到160/80。发现并修复旧流体发生器在forceOff下把无限模板1mB当有限流体排空、恢复后不产的缺陷：infinite模板必须治理允许才进入输出，有限模式保持原路径。提交 `f05caf12`/`fcf5cd9f`，附修复后原始日志；仅旧发生器+forceOff子集，其余P8旧功能未测。
- [2.4 P8 可选模组组合矩阵（本地可用子集，两版专用服）](core/verification/2.4-P8可选模组组合矩阵-本地可用.md)：最终纯生产jar每组换新世界/配置，NeoForge1.21.1/Forge1.20.1 各7组。两版无模组、仅Curios、Relics完整依赖栈、AE2+GuideME、本地全部均到 `Done`；无AE2走通用fluid capability，带AE2识别 `[ae2]` 并启用interop，无InfinityWhat异常。仅Relics负例准确报缺Curios/OctoLib、仅AE2报缺GuideME（预期加载器拒绝）。成功组仅有第三方RuntimeDistCleaner/Curios槽位日志。MA/IF/Ars/Cobblemon本地无jar未测，未做客户端/功能级互操作；附14份原始日志，无生产改动 tips仍 `e8871557`/`a7db8d28`。
- [2.4 P8 性能基准：B1 六面同时最大速率（两版专用服）](core/verification/2.4-P8性能基准-B1六面最大速率.md)：发生器 (5,200,5) 六面各接一个可吸收int上限的B3接收器（仅探针每tick开始清空能量），治理临时开启、红石ALWAYS、每面/总有效速率 `2,147,483,647` / `12,884,901,882 FE/t`。两版均 `pass=true`：120实测tick增量精确 `1,546,188,225,840 FE`（每tick六面合计12,884,901,882）、六接收器末态均int上限。NeoForge mean0.800ms/p99 2.089/max7.331/GC0；Forge mean3.790ms/p99 11.161/max13.062/GC1次4ms，空载基线分别0.931/3.805ms。无生产改动，tips仍 `e8871557`/`a7db8d28`，附原始日志与GC日志；P8其它回归/组合/发布仍未完成。
- [2.4 P8 性能基准：B2 int 上限批处理与 B3 多行/最多种类（两版专用服）](core/verification/2.4-P8性能基准-B2B3两版.md)：独立专用服120样本/阶段，NeoForge/Forge 验证13类×`Integer.MAX_VALUE` B2输入全部批处理（输出13类总堆叠27,917,287,411，阶段max 2.676/10.938ms）；修复 int 上限二分 `high-low+1` 溢出导致整批漏处理。B3 11个有效种子行×int上限+全部物品类型（Neo1356/Forge1276）压力下真实成熟扣费收获；新增 `DynamicItemList.canAcceptAll` 去掉每次成熟整表复制，Neo mean 2.839→0.984ms、p99 22.227→9.119ms、max 62.980→14.162ms；Forge max9.544ms，B2/B3阶段GC增量0。修复提交 `e8871557`/`a7db8d28`，附原始日志与GC日志；B1六面最大速率见上一条，P8其它项仍未完成。
- [2.4 4×3 新布局分页与取出按钮真实客户端点击验证（round 267）](core/verification/2.4-4x3分页与取出按钮点击验证.md)：两版真实客户端在13类B2数据与13类B3产物下点击新分页/取出坐标。B2输入/输出下一页均 `1/2→2/2`、第2页各1类（鸡肉200/熟鸡肉8）；取经验玩家总经验 Neo `0→34` / Forge `0→35`，取1个/一组/全部全命中；B3产物下一页 `2/2` 仅苹果32，三种取出后13类416个全进包（Neo背包258→674，Forge260→676）、输出清空缩回 `1/1`。附8张页面与取出后截图；本轮无生产代码修改，最终 tip 仍 `d0287639`/`6ea55c40`。
- [2.4 GUI 4×3 扩容与大堆叠存档重开验证（B2/B3，两版真实客户端）](core/verification/2.4-GUI4x3扩容与存档重开.md)：按反馈把 B2 箭头缩到约17px、输入/输出各扩为 4×3=12 格/页；B3 闲置右上区改成状态卡片、种子/产物各扩为 4×3=12 格/页（12种种子一页、13种产物12+1两页）。同时定位并修复大堆叠超过99导致 B2 整个方块实体无法写盘：新增 `LargeStackNbt` 以 `count=1 + InfWhatCount(int)` 保存任意 int 堆叠并兼容旧标签。两版各做“填充→保存→优雅退出→同世界二次启动”，NeoForge读回 B2 `10类/1910输入、12类/586输出、171XP`，Forge读回 `10类/1920输入、12类/576输出、167XP`，B3 12种子/13类416产物均保留，附8张首次/重开截图。最终 tip `d0287639` / `6ea55c40`。
- [2.4 GUI 材质与布局重设计（B2/B3，两版真实客户端）](core/verification/2.4-GUI材质与布局重设计.md)：B2 放大到 320×196，深钢蓝/琥珀炉火主题，XP 改成右舱顶部 96×37 状态条（经验球+居中数值），按钮移到物品栏右侧并与背包行对齐；B3 森绿主题、状态板三图标统一排版、按钮右置、`Inventory` 标题避开紫色插件槽；两版大数量（143/200、142/200）实机确认缩放右对齐、图标不遮字、无溢出残影，含两版 B2/B3 四张截图与两张计数放大图。生产提交 `d243fb56` / `9dfc95eb`（3×3 上一版，现已被后续 4×3 取代）。
- [2.4 真实客户端 GUI 验证（1.20.1 Forge）](core/verification/2.4-真实客户端GUI-1.20.1.md)：PCL Forge 1.20.1 隔离副本真实客户端打开 B2/B3、四个分页方向点击均切换、六张游戏内截图；修复客户端动态槽切页为空（`DynamicListSlot/DynamicSeedSlot` 客户端缓存）和 B2/B3 Screen 重叠/槽位底框（两版 `f82ca4a9` / `42e1a988`）。未测物理键鼠/取出按钮/存档重进。
- [2.4 真实客户端 GUI 验证（1.21.1 NeoForge）](core/verification/2.4-真实客户端GUI-1.21.1.md)：复用 PCL ATM10 的 NeoForge 1.21.1 客户端库/assets 建隔离客户端；跳过首次设置并静音后，真实客户端验证 B2/B3 打开、输入/输出/种子/输出四个方向分页点击均 `0→1`、六张截图；证实首次开屏空 BE 是探针放置同 tick 开屏所致，延时同步后正常。
- [2.4 真实客户端按钮操作验证（1.21.1 NeoForge）](core/verification/2.4-真实客户端按钮操作-1.21.1.md)：隔离真实客户端点击 B2 取经验/取1个/取一组/全部取出（经验0→13，背包0→12→192→255，机器继续烧炼）；B3 取1个/一组/全部（输出416个取空，背包255→268→671，页数2→1，空后再取无复制），附三张截图。
- [2.4 C1 中间记录](core/verification/2.4-C1-中间记录.md)：两条 AE2 简化处理器配方与 1.20.1 Forge 生产服务器（AE2 15.4.12 + GuideME 20.1.15）启动验证；未进行实际 AE2 合成。
- [2.4 A1 中间验收记录](core/verification/2.4-A1-验收记录.md)：不朽图腾两版实现、构建/加载结果、Curios 反射适配、获取配方和尚未完成的行为级验收。
- [2.4 A2 中间记录](core/verification/2.4-A2-中间记录.md)：Relics 升级数据层、可选编译依赖、八级/六级物品、获取配方、库存/Curios 选择界面（含当前等级 XP/材料费用显示）、网络入口、冷却与可配置材料费；1.21.1/1.20.1 生产 Relics 服务端探针都已过材料不足/成功扣费，实际玩家界面操作仍未完成。
- [2.4 B1 中间记录](core/verification/2.4-B1-中间记录.md)：无限 FE 发生器两版后端、充电、治理、速率/红石/比较器已做；满接收逐面退避实测20t/第21t恢复/设置清除立即恢复；新增两版真实tick PULSE 5开7关实测，24t逐tick到账与相位全匹配；逐面预算耗尽/自动充电跨维与存档等仍未验。
- [2.4 B2 中间记录](core/verification/2.4-B2-中间记录.md)：动态列表/分页/按钮、旧NBT、整批结算、主动推成品已有1.21.1与1.20.1服务端实测，并有两版真实客户端B2开屏/输入输出分页点击/第2页显示与客户端槽同步修复证据（`f82ca4a9`/`42e1a988`）；1.21.1真实客户端另验证取经验/取1个/取一组/全部取出实际影响玩家经验与背包；四类原版烹饪配方无概率副产物来源，完整存档重开/物理键鼠操作等仍缺。
- [2.4 B4 中间记录](core/verification/2.4-B4-中间记录.md)：1–3 级酿造台、128 堆叠钩子、雷击/落砧已做；TNT 已改为“无害流体中的二级掉落物+三种材料+TNT”，两版真实 fuse `pass=true`，并实测真实重力2.1格+fuse20（目标三级、三材料各剩1）；缺材料失败消耗两版均实测精华/火药各1、目标仍二级（1.20.1小强度直接爆炸）；两版真实重力落砧实测12格升2级并清除铁砧、7格不升级且台上留砧。更多TNT位置/失败边界/客户端存档仍缺。
- [2.4 B3 中间记录](core/verification/2.4-B3-中间记录.md)：原版11种种子、动态行/输出、分页/按钮/取组全、FE/水按操作结算、插件/进度；两版动态行/输出/旧NBT与操作扣费有服务端实测，并有两版真实客户端B3开屏/种子与输出分页点击/第2页显示及客户端槽同步修复证据（`f82ca4a9`/`42e1a988`）；1.21.1真实客户端另验证取1个/一组/全部，输出清空、页数收缩、背包到账、空后再取无复制；模组适配有 MA/Ars magebloom/Cobblemon cheri 生产实测，Ars树苗/IF处理器源码实现未运行；仍缺存档重开、具体催化/更多模组实测。
- [2.4 新机器采掘标签修复](core/verification/2.4-机器采掘标签修复.md)：给两版新增机器方块补 `mineable/pickaxe` 标签，修复有 `requiresCorrectToolForDrops` 却不在镐标签里导致不掉落的风险。
- [2.4 升级说明草稿（未正式发布）](core/verification/2.4-升级说明-草稿.md)：汇总 2.3.5 升级注意、当前新增配置和未完成边界；明确只是工作草稿，不能当发布公告或验收通过证明。

## 本体：2.3 交付与发布

- [2.3.5 全版本：统一 CI 与 2.3 平台移植](core/release/InfinityWhat-2.3.5-全版本.md)：已归档的发布前过程稿；其中旧 CI 脚本和“尚未发布”的说法已过时，不能代表 2.3.5 最终状态。2.3.5 的当前口径见[更新公告](core/release/InfinityWhat-2.3.5-更新公告.txt)及发布记录。
- [2.3.5 更新公告（文档版）](core/release/InfinityWhat-2.3.5-更新公告.txt)：面向发布的中文公告，覆盖治理、Loot Studio、运输节点、存储控制器与 116 个构建。
- [2.3.4 Transport Node](core/release/InfinityWhat-2.3.4-Transport-Node.md)：运输节点三端发布说明与 1.16.5 功能子集。
- [2.3.3 Loot Studio（Forge / NeoForge）](core/release/InfinityWhat-2.3.3-Forge-Neo.md) · [2.3.3 Loot Studio（1.16.5）](core/release/InfinityWhat-2.3.3-116.md)：Loot Studio 与 JSON 编辑器发布说明。
- [2.3.6 Storage Controller](core/release/InfinityWhat-2.3.6-Storage-Controller.md)：Storage Controller 的 1.20.1 Forge **工作快照**。它早于统一 2.3.5，Storage Controller 后来已并入 2.3.5 的正式发布，不应把 2.3.6 当成 2.4 之前的新版本。
- [2.2.0 更新公告](core/release/InfinityWhat-2.2.0-更新公告.md) · [2.1.1 发布说明草稿](core/release/InfinityWhat-2.1.1-发布说明.md)
- [CHANGELOG](core/release/CHANGELOG.md)：只更新到 2.3.4，未收录 2.3.5 与后续内容；不能用作 2.3 最终状态依据。

## 本体：2.3 研究与实施

- Servers：[研究报告](core/research/InfinityWhat-2.3.0-Servers-研究报告.md) · [实施文档](core/development/InfinityWhat-2.3.0-Servers-实施文档.md)
- Loot Studio：[研究报告](core/research/InfinityWhat-2.3.1-Loot-Studio-研究报告.md) · [实施文档](core/development/InfinityWhat-2.3.1-Loot-Studio-实施文档.md)
- JSON 编辑器：[研究报告](core/research/InfinityWhat-Loot-Studio-JSON-Editor-研究报告.md) · [实施文档](core/development/InfinityWhat-Loot-Studio-JSON-Editor-实施文档.md) · [任务清单](core/development/InfinityWhat-Loot-Studio-JSON-Editor-2.3.3-任务清单.md)
- Transport Node：[全阶段开发记录（重建版）](core/development/InfinityWhat-2.3.2-Transport-Node-全阶段-临时开发文档.md) · [行为规格（重建版）](core/development/InfinityWhat-2.3.2-Transport-Node-行为规格-临时.md)。原文已删除，这两份是发布后依据实现与记录重建，不是逐字副本。
- Storage Controller：[2.3.6 实施文档](core/development/InfinityWhat-2.3.6-Storage-Controller-实施文档.md) · [Mekanism 化学品兼容说明](core/development/InfinityWhat-StorageController-Mekanism.md)
- 全版本 CI（历史记录，均已归档）：[初步方案](core/development/InfinityWhat-全版本CI方案.md) · [阻塞审计](core/development/InfinityWhat-全版本CI-阻塞审计.md) · [2.3.5 CI 实施记录](core/development/InfinityWhat-2.3.5-CI-实施.md) · [2.3.5 全版本移植清单](core/development/InfinityWhat-2.3.5-全版本移植清单.md)。它们描述旧的 `core/` monorepo CI，不代表当前结构；当前是[分支矩阵 CI](../ci/README-branch-matrix.md) + [`ci/branches.json`](../ci/branches.json)。

## 本体：2.2 历史记录

- [2.2.0 功能清单](core/development/InfinityWhat-2.2.0-功能清单.md)：已执行完的记录，复选框未统一回填，不要用勾选状态判断完成度。
- [2.2.0 第一阶段实施笔记](core/development/InfinityWhat-2.2.0-第一阶段实施笔记.md)
- [2.2.0 Bug 修复清单](core/development/InfinityWhat-2.2.0-Bug修复清单.md)
- [2.2.0 1.6.4 开发可行性研究](core/research/InfinityWhat-2.2.0-1.6.4开发可行性研究.md)

## 本体：验证与证据

- 2.3.5：[版本检查清单（已归档）](core/verification/InfinityWhat-2.3.5-版本检查清单.md) · [116 个适配器本地构建证据](core/verification/InfinityWhat-2.3.5-CI-116.md)
- 2.3.0：[1.20.1 治理服务端 smoke](core/verification/InfinityWhat-1.20.1-governance-smoke.md)
- 2.2.0：[冒烟分批计划](core/verification/InfinityWhat-2.2.0-冒烟分批计划.md) · [未冒烟版本与冒烟测试点](core/verification/InfinityWhat-2.2.0-未冒烟版本与冒烟测试点.md) · [构建产物 SHA256](core/verification/InfinityWhat-2.2.0-构建产物SHA256.txt)
- Loot Studio 与 JSON 编辑器的界面截图、保存样例和日志（`2.3.1-*`、`2.3.3-*`）在同目录 `core/verification/` 下。
- 现有证据以本地构建、服务端 smoke 和抽查为主；2.3.5 清单的 P1 与全量实机项尚未全部勾选。

## 附属文档

- [附属联动方向研究](addons/shared/InfinityWhat-附属联动方向研究.md)：Botania、Ars Nouveau、能量附属等方向的早期排序与边界。
- **Ars Nouveau**：[附属介绍（玩家稿）](addons/ars_nouveau/overview/InfinityWhat-ArsNouveau附属介绍.md) · [MC 百科介绍（Markdown）](addons/ars_nouveau/overview/InfinityWhat-ArsNouveau-MC百科介绍.md) · [MC 百科介绍（HTML）](addons/ars_nouveau/overview/InfinityWhat-ArsNouveau-MC百科介绍.html) · [设计方案](addons/ars_nouveau/design/InfinityWhat-ArsNouveau附属方案.md) · [研究报告](addons/ars_nouveau/research/InfinityWhat-ArsNouveau研究报告.md)
- **Botania**：[附属介绍](addons/botania/overview/InfinityWhat-Botania附属介绍.md) · [逐件介绍（11 项）](addons/botania/items/README.md) · [设计方案](addons/botania/design/InfinityWhat-Botania附属方案.md) · [研究报告](addons/botania/research/InfinityWhat-Botania研究报告.md)
- **Mekanism**：[附属介绍](addons/mekanism/InfinityWhat-Mekanism-Addition-介绍.md) · [版本兼容表](addons/mekanism/InfinityWhat-Mekanism-版本兼容表.md)
- **GregTech**：[设计方案](addons/gregtech/design/InfinityWhat-GregTech附属方案.md) · [研究报告](addons/gregtech/research/InfinityWhat-GregTech研究报告.md)（未开工）
- **Modern Industrialization**：[设计方案](addons/modern_industrialization/design/InfinityWhat-ModernIndustrialization附属方案.md) · [研究报告](addons/modern_industrialization/research/InfinityWhat-ModernIndustrialization研究报告.md)（未开工）
- **Thaumcraft 联动研究**：[奥术机器合并方案](addons/thaumcraft/design/奥术机器合并方案评估.md) · [AE2 与神秘能源联动分析](addons/thaumcraft/research/AE2与神秘能源联动分析.md) · [注魔祭坛研究](addons/thaumcraft/research/Thaumatic-Linkage-注魔祭坛研究.md)。已内置的内容见上方 `core/items/thaumcraft/`。

附属工程源码位于 `addons/`，Mekanism、Botania、Ars Nouveau 各有独立 Git 仓库；文档索引与代码仓库分开维护。

## 公共库 Topolib

Topolib 已迁至独立仓库，主仓仅保留工作副本，不在主仓跟踪。入口：[README](../libraries/Topolib/README.md) · [文档索引](../libraries/Topolib/docs/README.md) · [当前状态](../libraries/Topolib/docs/status/STATUS.md) · [版本矩阵](../libraries/Topolib/docs/status/VERSION_MATRIX.md) · [设计文档](../libraries/Topolib/docs/guides/DESIGN.md) · [交接与下一步](../libraries/Topolib/AGENTS.md)。

旧方案 [BandyBus-Topolib 方案 v1](archive/topolib/BandyBus-Topolib方案-v1.md) 仅作对照。旧交接 [HANDOFF-2026-11-27](archive/HANDOFF-2026-11-27.md) 已归档。

## 旧评估与归档

- [2026-11-27 代码健康与开发路线评估](reports/2026-11-27-代码健康与开发路线评估.md)
- [2026-11-27 工作区状态与结构问题](reports/2026-11-27-工作区状态与结构问题.md)
- 以上两份报告写于 2.3 开工前，文件开头均已标“已归档，不要使用”；其中「2.3 Profiles」「2.4 仅路线图」和旧 `core/` 结构是当时快照，不能作为当前状态。
- [2026-12-26 仓库文本与分支垃圾审计](reports/2026-12-26-仓库文本与分支垃圾审计.md)：当前审计。记录已改正/已归档的文本、已从远端五个分支清理并推送的测试日志/世界目录/旧副本，以及未清理的机器路径/代理配置。

## 指南与配图

- [MC 模组像素徽章 Logo 绘制指南](guides/MC模组像素徽章Logo绘制指南.md)
- 本体图标与品牌预览：`assets/core/branding/`
- Ars Nouveau：[横幅 1664×1040](assets/ars_nouveau/InfinityWhat-ArsNouveau-banner-1664x1040.png) · `assets/ars_nouveau/logo_candidates/`（候选稿未采用）
- Botania：[横幅 720×450](assets/botania/InfinityWhat-Botania-banner-720x450.png)
- Mekanism：`assets/mekanism/`（辐射图标与产量模型）
- Wiki 图标：`assets/wiki_icons/`

## 工作区与本地目录

主仓当前 `main` 是独立的 26.3 NeoForge 工程，实际源码在 `src/main/java/`；顶层 `gradle.properties` 与发布构建对应。其余版本的独立工程在各远端版本分支上。2026-12-26 已核对 128 个版本分支全部存在，并把 `core/` 的本地工作副本从对应的 `origin/<版本>-<加载器>` 分支恢复到完整源码（此前一次 `main` 结构切换把 `core/` 的受跟踪文件删掉，只剩构建残留）。其他本地目录的处理方式：

| 路径 | 用途 | 主仓策略 |
|---|---|---|
| `drafts/` | 临时文件、随手草稿、未整理素材 | 根 `.gitignore` 整体忽略；正式的 2.4 构思写到上方 `docs/core/development/InfinityWhat-2.4-待加内容.md` |
| `core/` | 本地跨版本工作副本（已于 2026-12-26 从远端各分支恢复）；各版本另有独立分支 | 根 `.gitignore` 忽略，不污染 `main` 的独立工程；不要把这棵目录当作 Git 跟踪的源码 |
| `addons/`、`libraries/` | 独立 Git 仓库/工作副本（附属、Topolib） | 主仓忽略；在各自仓库内管理 |
| `local/`、`backups/`、`experiments/`、`art/` | 上游参考、缓存、备份、实验、创作源素材 | 根 `.gitignore` 忽略，仅本地保留 |
| `Build Outputs/`、根目录构建压缩包、`topolib-release-*/` | 构建/发布产物 | 根 `.gitignore` 忽略，不应当作源码提交 |
| `tools/gradle-builder/`、`tools/lib/` | 本地编译工具与随附二进制库 | 根 `.gitignore` 忽略 |
| `.vscode/settings.json` | 本机 Java/Gradle 设置 | 忽略；`.vscode/launch.json` 仍保留跟踪 |
| `*.ps1` / `*.py`（根 `tools/` 下其余脚本） | 构建、归档、验证辅助脚本 | 属于工具文件，不作为本地垃圾忽略 |

详细匹配规则见根 [.gitignore](../.gitignore)。

## 阅读状态提示

- 根 README 的旧“全版本主仓库”说法已改掉；产品方向、开发准则交接和旧 CI 文档仍有 2.2/2.3 时期的口径或过程记录，引用前先看文件开头/本页标注；旧 CI 与 11 月评估已标“已归档，不要使用”。2.3 实际落地范围比这些概述更大（治理、Loot Studio、Transport Node、Storage Controller）。
- 2.3.5 是最后一份完整的 2.3 发布记录；`CHANGELOG.md` 缺这一段。
- 2.4 已获批准开工（见上）；2026-12-26 已完成两版基线构建与无 AE2 的服务器启动，正在 P1 C1 的首版实现。尚未发布。现行方向口径是维护者确定的「新增物品为主，微调为辅」，不沿用旧的 2.4 Profiles 排期。
