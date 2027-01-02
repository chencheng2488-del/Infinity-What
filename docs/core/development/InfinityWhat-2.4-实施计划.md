# Infinity What 2.4 实施计划

> 状态：**已获维护者批准执行（2026-12-26）。** 截至 round 304：配方解锁进度补齐完成（新tips Neo `205f1cbb`/Forge `e8cbc52b`均已推送）：审计发现两版2.4新配方除早期7条外均缺 recipe advancement，生存配方书无法自动发现。新增Neo18/Forge16个advancement JSON，使现有配方全部有进度Neo25/25、Forge23/23。共同缺失11条：`botany_speed_upgrade`绿宝石、`form_essence`发酵蛛眼、`immortal_totem`/`inf_fast_furnace`/`inf_super_brewing_stand`/`mob_loot_editor`下界之星、`inf_botany_chamber`紫水晶块、3条AE2简化配方红石、`relic_upgrade_totem_1`紫水晶碎片；A2高阶Neo补`relic_upgrade_totem_2..8`、Forge补`2..6`，第n阶以持有上一阶图腾触发。每文件parent=`minecraft:recipes/root`，criteria含inventory_changed材料项与recipe_unlocked本配方项，requirements同时要求，rewards.recipes给同recipe id；Forge带`sends_telemetry_event:false`；未改Java/配方/旧7条advancement。两版各两组新世界隐藏专用服（无AE2纯候选jar；真实AE2+GuideME，Neo AE2 19.2.20/GuideME21.1.22，Forge AE2 15.4.12/GuideME20.1.15）。探针遍历真实RecipeManager所有infwhat配方并按`infwhat:recipes/misc/<path>`查真实ServerAdvancementManager，要求holder存在、criteria≥2、rewards recipes含同recipe ID。无AE2：Neo `infwhatRecipes=22 expected=22`、Forge20/20，全部已加载配方对齐，三条AE2配方按条件缺失、其advancement仍解析且rewardMatches=true、无解析错误；有AE2：Neo25/25、Forge23/23，三条AE2均recipePresent/advancementPresent/rewardMatches=true；四组均`RESULT finalPass=true checks=9 failed=0`。归档4份日志各16行，完整日志InfinityWhat自身ERROR/异常与全日志ERROR/FATAL均0。删探针/临时服后两版clean build成功，纯jar Neo `662,521`字节/配方25条/advancement25条、Forge `661,097`字节/配方23条/advancement23条，无Temp/探针类，两worktree clean、Java进程0。边界：只验证服务端advancement定义加载/奖励/配方关联，未启动真实客户端看配方书UI/toast或逐项用真实玩家拾取事件触发；每配方只选一项代表材料；无AE2时三条AE2 advancement为孤立奖励（不报错/不可达）；新配方与advancement仍手维护在src/generated，ModRecipeProvider未覆盖、datagen仍未完成。B4真实命令闪电2→3升级与遮挡/一级边界实测完成（两版无生产改动，tips仍Neo `17a7fea8`/Forge `21bf4328`）：两版各自新世界隐藏专用服只装候选探针jar、无其它模组。放三座真实台：`(2,200,2)`露天二级、`(8,200,8)`二级且正上方`(8,201,8)`放真实玻璃遮挡、`(12,200,12)`露天一级，记录原BE实例。三台原料槽放不参与酿造的`minecraft:stick×3`；露天二级另放转换槽`splash_potion×5`、形态精华`form_essence×7`、混合A`potion×2`、混合B`lingering_potion×1`，三水瓶模板默认水。第5 tick用真实`MinecraftServer.getCommands().performPrefixedCommand`权限4执行三条`summon minecraft:lightning_bolt`（2.5/8.5/12.5,201.0），Neo `ServerTickEvent.Post`/Forge `TickEvent.ServerTickEvent` END自然推进到第45 tick。Neo命令返回void但服务器日志3次`Summoned new Lightning Bolt`且`getEntitiesOfClass(LightningBolt.class,...)`三处各1；Forge命令返回1/1/1且实体1/1/1。两版露天二级均升级为`inf_super_brewing_stand_iii`、新BE实例tier3，`stick×3/splash_potion×5/form_essence×7/potion×2/lingering_potion×1`与三水瓶模板全保留（bottlesOk/dataOk true）；遮挡二级保持`_ii`/原BE/tier2/stick×3/玻璃仍在；露天一级保持一级/原BE/stick×3。Neo `RESULT finalPass=true checks=6 failed=0`，Forge `checks=7 failed=0`。首跑糖占位被Forge自然酿造消耗1个、Neo静默命令输出时未查询到实体，均修正探针后复跑通过，非生产缺陷。归档Neo16行（含3条Summoned）/Forge14行摘录，完整日志InfinityWhat自身ERROR/异常与全日志ERROR/FATAL均0；删探针及全部临时目录后两版clean build成功，纯jar Neo `655,051`/Forge `653,633`字节无Temp/探针类，两worktree clean、Java进程0。边界：仅标准命令LightningBolt正上方直接命中，未测自然天气/唤雷三叉戟/避雷针/其它模组闪电、侧面邻近AABB范围/其它遮挡/玻璃破坏后再雷击/升级后重复雷击/伤害/客户端视觉/升级后保存重启。B4二三级普通合成绕过修复完成（两版各删除2个生成配方JSON，新tips Neo `17a7fea8`/Forge `21bf4328`均已推送）：发现两版仍打包`inf_super_brewing_stand_ii/iii.json`工作台配方，能由一级台+金块/下界之星直接合成二三级而绕过落砧/TNT/闪电仪式，与计划P6“升级只由服务器判定、不能被利用成跳级”及B4记录早期“初版普通配方不是最终仪式实现”不符。修复仅删除两版`src/generated/resources/data/infwhat/recipe(s)/`中这两条配方；`ModRecipeProvider`不生成它们，clean build不重现；未改Java/方块/BE/事件/掉落表，保留一级台与形态精华配方及二三级blockstates/models/loot_tables。修复前后两版各自新世界隐藏专用服只装候选探针jar、无其它模组：探针直接遍历真实`RecipeManager.getRecipeIds()`并按`getResultItem`统计产物。修复前均`tier1_recipe_present=true, tier2_recipe_absent=false, tier3_recipe_absent=false, form_essence_recipe_present=true`、`resultTier1=1/resultTier2=1/resultTier3=1`、`RESULT finalPass=false checks=4 failed=2`（Neo `Loaded 1314 recipes`）；修复后均`tier1_recipe_present=true, tier2_recipe_absent=true, tier3_recipe_absent=true, form_essence_recipe_present=true`、`resultTier1=1/resultTier2=0/resultTier3=0`、`RESULT finalPass=true checks=4 failed=0`（Neo `Loaded 1312 recipes`恰少2条，Forge探针同样确认两ID和两产物均消失）。归档4份摘录各9行，完整日志自身ERROR/异常0且全日志ERROR/FATAL0；删探针/临时服后两版clean build成功，纯生产jar Neo `655,051`字节/包内配方25条、Forge `653,633`字节/配方23条，二三级配方条目0、无Temp/探针类，两worktree clean、Java进程0。边界：本轮验证普通配方注册与产物消失、一级/精华配方仍在；未在真实客户端工作台摆材料；仪式处理代码未改，本轮未重跑仪式矩阵，仍依赖round257/258/291/292证据；已有世界/旧版本已合成物品不自动删除；未补配方解锁进度。A2高阶Relic真实世界存档重开实测完成（两版无生产改动，tips仍Neo `fae991c6`/Forge `a02b9e71`）：两版各自新世界隐藏专用服只装候选探针jar与真实Relics/Curios/OctoLib/Architectury（版本同前），同一world/config/mods连续启动两次。首启在(2,200,2)放真实箱子，FakePlayer对新`relics:jellyfish_necklace`调生产`applyWithTotem(MAX_TIER)`升满，放箱子槽0，`saveEverything(false,true,true)`返回true后正常停服；次启用新FakePlayer从箱子槽0读回。Forge首启5/5、次启4/4：新项链level0→10，paralysis10/shock10/品质全10/canImprove=false；重启后level10/paralysis10/shock10/maxQuality=true/canImprove=false，重复applyWithTotem(6)返回false且不变。NeoForge首启5/5、次启6/6：首启level0→level70/rank5/maxLevel70/allResearched=true/maxQuality=true/canImprove=false；重启后箱子物品组件`componentAbilityKeys=[regeneration,shock] level=70 rank=5`，12属性全部`q=10/init=10/max=10/override=none`且满品质有效值保留（max_health1.5001、regeneration1.99985、shock十项）。关键口径：Relics 0.12.13 `ResearchData.setComponent`字节码写入`RelicsAttachments.PLAYER_RESEARCH`玩家附件，物品`AbilityComponent`字段/CODEC不含research；新FakePlayer无旧玩家附件故重启后`researched=false/complete=false/canImproveBefore=true`，是玩家归属设计而非物品数据丢失。生产`apply(player,savedStack,7)`为新FakePlayer补记研究返回true后`researchedAfter=true/maxQualityAfter=true/noMoreAfter=true`，物品等级/品阶/属性不变；再调满级`applyWithTotem(8)`返回false且不变。归档4份摘录：Neo初启9行/重启13行、Forge初启9行/重启8行；四份完整日志InfinityWhat自身ERROR/异常0，仅已知第三方RuntimeDistCleaner（Forge每轮另加Curios talisman提示）。删探针及所有临时世界/目录后两版clean build成功，纯jar Neo655,778/Forge654,410字节无Temp类，两worktree clean、Java进程0。边界：真实箱子物品持久化，不是玩家背包/Curios玩家存档；FakePlayer不入玩家列表，未验证真实玩家重启后PLAYER_RESEARCH附件保存；只测一次正常保存→停服→重启、只测水母项链满级，未测崩溃强杀/多次重启/跨版本迁移/Relics其它数据或技能游戏效果。A2真实Curios候选扫描与槽位满级升级实测完成（两版无生产改动，tips仍Neo `fae991c6`/Forge `a02b9e71`）：新世界隐藏专用服只装候选探针jar与真实本地Relics/Curios/OctoLib/Architectury；启动前预置`curios_probe`数据包给`minecraft:player`分配charm/ring/necklace/head/back/belt/hands/body/bracelet/curio十槽，正常Done。FakePlayer经真实Curios API `setEquippedCurio("necklace",0,新relics:jellyfish_necklace)` 和 `setEquippedCurio("charm",0,stick×3)`，生产`CuriosCompat.equippedStacks`找到`curios:2`、`isEquipped=true`；另三件新项链放快捷栏槽5、背包槽20、副手槽0，主栏槽6放非Relic木棍×7。只读反射调用生产`candidates`两版均恰4项`[curios:2, inv:items:20, inv:items:5, inv:offhand:0]`，itemId全relics:jellyfish_necklace、eligible全true，木棍/charm木棍不入选。默认配置给足XP（Neo105/Forge37）后，`select`对非Relic键`inv:items:6`、越界`curios:999`、越界`inv:offhand:9`全部拒绝，XP、满级图腾×1、钻石×1与四件等级0不变。调用`select("curios:2",MAX_TIER)`：Neo XP105→5、图腾/钻石清空、Curios项链level70/rank5/品质全满、otherLevels0/0/0、curioSameIndex=true；Forge XP37→5、图腾/钻石清空、curioLevel10/两能力点满/品质全满、otherLevels0/0/0、curioSameIndex=true；主栏/背包/副手三件仍初始可升。升级后再调候选仍4项仅curios:2=false其余true。两版各`RESULT finalPass=true checks=9 failed=0`。归档各16行摘录；完整日志InfinityWhat自身ERROR/异常0，全日志仅已知第三方（Neo1条RuntimeDistCleaner，Forge同条+Curios talisman槽位提示）。删探针/专用目录后两版clean build成功，纯jar Neo655,778/Forge654,410字节无Temp类，工作树clean、Java进程0。边界：FakePlayer+数据包槽位+Curios API装备，不是实际客户端Curios界面/拖拽/登录；只测necklace:0一个Relic与主/副手/快捷/背包四来源，未逐个测其它Curios槽/盔甲槽/每槽多件/真实open和select网络包/客户端高亮、存档重开或其它Relics物品。A2高阶Relic状态与满级图腾真实入口实测完成（两版无生产改动，tips仍Neo `fae991c6`/Forge `a02b9e71`）：新世界隐藏专用服只装候选探针jar与真实Relics/Curios/OctoLib/Architectury（Neo Relics0.12.13/Curios9.4.2/OctoLib0.6.3.3/Architectury13.0.12；Forge Relics0.8.0.13/Curios5.14.1/OctoLib0.5.0.2/Architectury9.2.14）。FakePlayer经生产`RelicUpgradeService`操作真实物品数据。Neo三件：`jellyfish_necklace`初始level0/rank0/上限20/maxRank5，1–4级5/10/15/20，5级rank0→5、上限20→70、等级20→70、品阶修正0/3→3/3，6级无待解锁严格无操作，7级regeneration/shock研究完成，8级12属性品质全10；`midnight_mantle`上限40/maxRank7/4能力21属性，1–4级10/20/30/40，5级rank0→7、上限40→220、等级40→220、品阶修正0/4→4/4，6级打开invisibility/constellation/starfall（open1→4/4），7级phase/invisibility/constellation/starfall研究完成，8级21属性品质全10；`ring_of_the_seven_deadly_sins`上限70/maxRank0/7能力15属性，1–4级18/35/53/70，5级无品阶工作无操作，6级7能力均已open严格无操作，7级七宗罪研究全完成，8级15属性品质全10。三件满级幂等，单张8级图腾与逐级1–8级快照完全一致，Neo39项服务检查全通过。Forge水母项链3条目中paralysis/shock为有属性能力各10级/1点，unsinkable为无属性被动maxLevel0；1–4级等级0→3→5→8→10且共享点同步0→3→5→8→10；5级两能力点0→10/10且isAbilityMaxLevel=true、共享点10不变/等级10不变/被动0；6级两属性品质全10、原始初始值到上限（有效值随能力点加成）、等级/共享点/能力点不变；满级幂等，单张6级图腾与逐级1–6级快照一致，Forge13项服务检查全通过。真实`RelicUpgradeServer.select`默认配置（cooldown40、diamond1）：Neo8级费用100，XP99不足/错级1级图腾/缺钻石三路径拒绝不扣，成功XP105→5、图腾与钻石清空、水母项链level70/rank5/品质全满且与直接满级一致，最终`RESULT finalPass=true checks=45 failed=0`；Forge6级费用32，XP31不足/错级1级图腾/缺钻石三路径拒绝不扣，成功XP37→5、图腾与钻石清空、level10/paralysis10/shock10/品质全满且一致，最终`RESULT finalPass=true checks=19 failed=0`。归档Neo67行/Forge34行摘录；完整日志InfinityWhat自身ERROR/异常0，全日志仅已知第三方：Neo1条RuntimeDistCleaner，Forge同条+Curios talisman槽位提示。删探针/目录后两版clean build成功，纯jar Neo655,778/Forge654,410字节无Temp类、工作树clean、Java进程0。边界：FakePlayer+直接生产服务/select，不是实际客户端GUI/网络/右键图腾/玩家界面；未测存档重开与高阶技能游戏效果，未覆盖全部Relics物品/随机重掷/研究小游戏/品阶修正手动开关/游戏效果，高阶select仅默认配置三条拒绝+一次成功。B4药水形态转换整摞与hidden链实测完成（两版真实二级台各13项断言全通过，无生产改动，tips仍Neo `fae991c6`/Forge `a02b9e71`）：真实`inf_super_brewing_stand_ii`经公开槽处理器写入普通药水×128、自定义名`InfTransformTest`、颜色`0x445566`、外层DAMAGE_BOOST时长600等级100、HEAL时长1等级13、两层hidden（时长MAX/120、等级8/2及标志），Neo不同hidden类型`DAMAGE_BOOST→MOVEMENT_SPEED→REGENERATION`、Forge真实NBT受原版格式限制同DAMAGE_BOOST并含`Potions.EMPTY`/额外`ProbeExtra=keep-tag`。两版`transformTo(2)`普通→滞留×128精华2→1、`transformTo(1)`滞留→喷溅×128精华清空，组件/NBT及hidden链全部保留；同级/目标3与-1/钻石×5/药箭×64/空精华/一级台全部拒绝不扣不变；各`RESULT finalPass=true checks=13 failed=0`。归档各16行摘录，完整日志自身ERROR/异常0且全日志ERROR/FATAL0；删探针/目录后两版clean build成功，纯jar Neo655,778/Forge654,410字节无Temp类，工作树clean、Java进程0。边界：直接槽处理器+transformTo非实际GUI网络背包，未测存档重开、实际饮用投掷、模组药水子类、超过128堆叠、多格同tick并发、三级台GUI、更多标签或更深hidden链。B4药水合并溢出与hiddenEffect链修复完成（两版各只改brewing/PotionEffectMerger.java，新tips Neo fae991c6/Forge a02b9e71）：真实三级调配台mixPotions+真实药水数据发现两版共有缺陷——MobEffectInstance拷贝构造器不复制hiddenEffect，旧add首次克隆丢失第一瓶hidden链导致无法递归合并(Neo修复前首次探针hidden missing日志被复跑覆盖)。修复首次出现递归copyPreservingHidden深拷贝(Forge保留FactorData)。Neo修复后真实三级台外层DAMAGE_BOOST时长INT_MAX−5+20饱和MAX、等级输出255(increment饱和后1.21.1构造器钳255)，即时HEAL时长1等级13，hidden1 MOVEMENT_SPEED时长INT_MAX−10+30饱和MAX等级8，hidden2 REGENERATION时长50+70=120等级2；输出滞留×1/A剩1/B空/颜色445566，finalPass及basicOk/outer.../instant/hiddenChainMerged/colorOk全true。Forge1.20.1 NBT限制Amplifier byte与HiddenEffect复用外层类型：真实NBT路径三层同DAMAGE_BOOST等级100/100得外层时长MAX等级101，HEAL1/13，hidden时长MAX/120等级8/2，颜色445566，NBT各项true；纯内存merge外层等级INT_MAX−1/0得outerAmp2147483647、HEAL1/13、hidden SPEED时长MAX等级8与REGEN120等级2，pureOuter/pureHidden true，最终Forge finalPass true含pureOuterAmplifierSaturatedIntMax/pureHiddenDiffTypesMerged。归档Neo7行/Forge9行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；删目录探针后clean build成功纯jar Neo655,778/Forge654,410无Temp/B4POTION类，工作树clean。边界：仅DAMAGE_BOOST+HEAL+两层hidden；Neo真实数据不同hidden类型，Forge真实NBT仅同外层类型、不同类型纯内存验证；未测更深链/标志/FactorData/自定义cures/模组子类/GUI网络存档饮用。此前A1真实Curios槽位实测完成（两版隐藏专用服，无生产改动tips仍e6e61e86/b09a4b16）： Neo Curios9.4.2+1.21.1/Forge Curios5.14.1+1.20.1本地jar+测试数据包data/curios/curios/entities/player.json给minecraft:player分配10种槽位（jar本身无玩家槽位分配），无其它模组。反射真实CuriosApi.getCuriosInventory取处理器，用ICuriosItemHandler.setEquippedCurio往真实charm槽装备/清空；原版主栏/盔甲/副手图腾始终0；真实ServerPlayer测试子类清出生保护并覆盖聊天/药水同步，真实玩家tick+真实player.hurt(generic,1000)经生产CuriosCompat与ImmortalTotemEvents。两版一致：SETUP slots charm=1 selectedSlot=charm equipped=true inventoryTotem0 equippedStacksTotem1 initialOk=true；EQUIPPED_TICK flight2147483647 immortality-1 curiosEquippedtrue potion200 ok=true；DAMAGE_PROTECTED appliedtrue health6 alive curiosEquippedtrue inventoryTotem0 flightMAX potion200 amp1 ok=true；REMOVED_TICK removedtrue health6 flight1200 immortality100 inventoryTotem0 potion200 ok=true；重置血后REMOVED_GRACE appliedtrue health6 alive curiosEquippedfalse flight1200 immortality100 inventoryTotem0 potion200 ok=true；下一tick REEQUIPPED flightMAX immortality-1 curiosEquippedtrue inventoryTotem0 ok=true；REEQUIPPED_PROTECTED appliedtrue health6 alive curiosEquippedtrue inventoryTotem0 flightMAX potion200 ok=true。两版RESULT finalPass=true initialAndEquippedTickAndDamage/removedTick/removedGrace/reequipped/reequippedProtected全true。各归档10行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；删目录探针后clean build成功纯jar Neo655,660/Forge654,297无Temp/A1CURIOS类，工作树clean。边界：玩家无网络连接，槽位由Curios API装备/清空非真实客户端界面；只测单图腾charm第0格；Curios isEquipped按gameTime缓存，同tick取下重装立刻查读旧miss，重装检查放下一tick；未测多槽/多图腾/槽位大小修改/Curios掉落保存/属性同步/真实死亡界面。此前B2取经验取整与玩家totalExperience溢出修复完成（两版各只改InfFastFurnaceBlockEntity.takeStoredExperience，新tips Neo e6e61e86/Forge b09a4b16）：两版隐藏专用服真实B2处理3生牛肉→3熟牛肉累积storedBefore1.0499999821186066 returned1 storedAfter0.04999998211860657 playerTotal1。反射注入机器storedExperience边界时发现旧实现把floor值一次交给原版giveExperiencePoints，原版totalExperience+amount int加法溢出后夹0：Neo修复前探针玩家total13取2147483646后玩家总数回0(Forge修复前未单跑但代码/字节码同构)。修复为capacity=max(0,INT_MAX-max(0,totalExperience))、grant=min(points,capacity)，grant<=0返0不扣机器，否则只扣只发grant返回实际发放量。修复后两版一致：0.9999返0留0.9999；12.9返12留≈0.9 total13；玩家total13取2147483646.9返2147483634留≈12.9 total2147483647；满额玩家取5.5返0留5.5；重置接收者后2147483647.5返MAX留0.5 totalMAX；5000000000.75多取step1返MAX留2852516353.75、step2满额返0不变、重置后step3返MAX留705032706.75、step4返705032706留0.75、step5返0留0.75，总发放5000000000最终留0.75。两版RESULT finalPass=true actualAccum/fractionBelowOne/fraction12_9/nearIntMaxCapped/saturatedNoGrant/intMaxPlusHalf/multiOverflowCapped全true。归档两版各16行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；删目录探针后clean build成功纯jar Neo655,660/Forge654,297无Temp/B2XP类，工作树clean，修复提交已推送。边界：超大值反射注入非真实十亿次累积；接收者FakePlayer无客户端网络，只断言机器返回/剩余和玩家totalExperience不回绕，不断言超大值等级进度HUD；未测大额存档重开/NBT精度、负值NaN、XpChange事件交互或实际花经验释放容量。此前B4落砧精确10/11格阈值边界实测完成（两版隐藏专用服只装候选jar，无生产改动tips仍9ddd7f25/13ec23e1）：两版在(8,180,8)/(12,180,12)放一级inf_super_brewing_stand(顶面y181)，第80tick用原版FallingBlockEntity.fall从(8,191,8)/(12,192,12)生成真实下落铁砧返回entityStartY191.0/192.0，真实tick100tick；探针监听真实EntityLeaveLevelEvent，两版两枚铁砧均LEAVE currentY=181.0 blockPos={8,181,8}/{12,181,12} block=minecraft:anvil。case10 delta=10.0：targetTier1Kept=true landingAnvil=true fallingRemaining=0 ok=true(恰10不满足>10，仍一级且落点保留铁砧)；case11 delta=11.0：targetTier2Upgraded=true landingAir=true fallingRemaining=0 ok=true(11>10升二级且落点y181清空)。RESULT finalPass=true case10Ok=true case11Ok=true rule=upgradeOnlyWhenDropStrictlyGreaterThan10。两版各归档8行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；删目录探针后clean build成功纯jar Neo655,576/Forge654,211无Temp/B4ANVILBOUNDARY类，工作树clean。仅默认未损坏普通铁砧竖直空柱落向一级台，未测其它铁砧材质/变体/碰撞偏移/推动/玩家路径/同tick多铁砧同目标/重启卸载中断/升级后BE数据保留/玩家放置。此前B4 TNT缺材料失败矩阵实测完成（两版隐藏专用服只装候选jar，无生产改动tips仍9ddd7f25/13ec23e1）：三个相隔16格水池中心(8,8)/(24,8)/(40,8)，y179石底、y180 3×3水源，放真实二级物品和材料ItemEntity(无重力零速度)，每池PrimedTnt源noGravity/fuse10000，直接level.explode(tnt,center,0.1F,false,Level.ExplosionInteraction.TNT)经生产onExplosionDetonate的PrimedTnt分支。两版一致：ONE_TYPE只投火药x2缺精华与龙息→目标仍inf_super_brewing_stand_ii未移除，gunpowderAfter1/gunpowderRemoved false/ok true；TWO_TYPES投精华x2+龙息x2缺火药→目标仍二级，essenceAfter1/breathAfter1两实体保留/ok true；SINGLE_COUNT_ONE只投精华x1缺火药与龙息→目标仍二级，essenceStackAfter0/essenceRemoved true/ok true。RESULT finalPass/oneTypeOk/twoTypesOk/emptiesOk全true，explosionStrength0.1 directSourcePrimedTnt。两版各归档6行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；删目录探针后clean build成功纯jar Neo655,576/Forge654,211无Temp/B4TNTFAIL类，工作树clean。失败分支按已投入每种材料扣1，缺项不生成，单件扣空丢弃实体；0.1强度仅分离扣料与爆炸销毁，失败不保护目标/剩余材料，不宣称满强度自然爆炸存活；未测同材料多实体顺序、多目标/多TNT、极值数量或自定义名称目标失败。此前B1自动充电在线/离线/跨维/门控实测完成（两版隐藏专用服只装候选探针jar，无生产改动tips仍9ddd7f25/13ec23e1）：jar内临时给minecraft:stick挂仅测试用真实IEnergyStorage(容量1000 FE初始0可充可放，Neo RegisterCapabilitiesEvent.registerItem、Forge AttachCapabilitiesEvent<ItemStack>+ForgeCapabilities.ENERGY，测后删除)。真实inf_energy_generator在(2,200,2)输出开ALWAYS；真实ServerPlayer owner/陌生人主世界、下界owner构造在真实Nether ServerLevel，放入PlayerList.playersByUUID(Forge f_11197_)模拟在线；内存临时开无限配置结束恢复。两版逐项一致：SETUP configAutoChargeDefault=false generatorAutoCharge=false output=true redstoneALWAYS infinite=true/true ownerFound=true netherOwnerDim=the_nether capacity1000；DEFAULT_OFF在线owner三处与陌生人全0；开启autoCharge后ONLINE_OWNER ownerMain1000/armor1000/off1000 stranger0；移除owner后OFFLINE_OWNER ownerFound=false三处0；CHARGE_SLOT木棍valid=true石头方块valid=false immediateEnergy1000，tick后1000而离线owner物品0；下界在线owner CROSS_DIM generatorDim overworld ownerDim the_nether found=true netherOwnerStick1000 stranger0；关全局无限配置GOVERNANCE_OFF effectivelyInfinite=false ownerOnline=true stick0；输出关闭OUTPUT_OFF effectivelyInfinite=false autoCharge=true stick0；恢复输出RESUME stick1000。两版RESULT finalPass=true defaultOff/onlineOwner/offline/chargeSlot/crossDim/governanceOff/outputOff/resumed/configRestored全true。各归档13行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；删目录探针夹具后clean build成功纯jar Neo655,576/Forge654,211无Temp/AUTOCHARGE类，工作树clean。边界：测试能力为挂原版木棍的内存储能夹具，非第三方真实可充电模组物品；在线离线由真实PlayerList映射模拟，未真实登录退出或跨维传送；配置只改内存；红石仅ALWAYS未断言其它模式自动充电语义。此前B2输出部分容量/只停对应配方/阻塞不吞料/恢复实测完成（两版隐藏专用服只装候选jar，无生产改动tips仍9ddd7f25/13ec23e1）：真实inf_fast_furnace在(2,200,2)，outputs.insert预填熟牛肉2147483645(Integer.MAX_VALUE−2)，inputs.insert生牛肉5+生鳕鱼3。首轮真实tick两版均outputBeef2147483647/outputCod3/inputBeefRemaining3/inputCodRemaining0/storedXp1.7499999701976776(≈1.75)/partialOk=true：只剩2容量只接收2份达int上限，生牛肉5→3不吞，生鳕鱼3同tick照常处理成3熟鳕鱼，XP(2+3)×0.35。再等20t两版仍outputBeefMAX/outputCod3/inputBeefRemaining3/XP≈1.75/stableOk=true，阻塞不吞料、不重复加经验、不改变已完成输出。真实outputs.extract(index,Integer.MAX_VALUE,false)清掉熟牛肉(extractedBeef2147483647 freed=true inputBeefStill3)后再3t：两版outputBeef3/outputCod3/inputBeef0/inputCod0/XP2.799999952316284(≈2.8)/resumedOk=true，总处理2+3+3=8无复制吞料重复经验，RESULT finalPass/setupOk/partialOk/stableOk/resumedOk全true。两版各归档8行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；删目录探针后clean build成功纯jar Neo655,576/Forge654,211无Temp/B2BLOCKED类，工作树clean。直接用BE真实列表API预填/清出而非GUI或管道；只测两种确定性烟熏成品，未测容器剩余物/多输出同时部分容量/两配方同时堵塞/ops上限组合/owner提示节流。此前B2配方优先级与tie-break向量实测完成（两版隐藏专用服只装候选jar与13条自定义原版烹饪数据包c2prio:*，无生产改动tips仍9ddd7f25/13ec23e1）：直接走生产CookingRecipeResolver.select四组。苹果7条含smelting(时间1/经验100)、campfire(2/100)、smoking(3/100)、blasting_slow_highxp(100/100)、blasting_fast_lowxp(20/1)、blasting_b_tie(20/5/ID较大)、blasting_a_tie(20/5/ID较小)，两版均选c2prio:blasting_a_tie→emerald exp5.0 time20 priority0，验证blasting>smoking>campfire_cooking>smelting类型优先级压过更快更高经验，同类时间20>100、经验5>1、ID字典序小者胜。羽毛3条smoking_slow_feather(时间50/经验0.1/皮革)压过更快的campfire与smelting(p1)；骨头2条campfire_slow_bone(50/0.1/骨粉)压过smelting(时间1/经验100)(p2)；木炭仅smelting_only_charcoal→钻石exp7.5 time100(p3)；两版四组全ok。真实inf_fast_furnace在(2,200,2)放入苹果2+羽毛1+骨头1+木炭1，两版均emerald2/leather1/boneMeal1/diamond1/totalOutput5/inputRemaining0/machineOk=true，无落败配方产物、无复制吞料，RESULT finalPass/resolverOk/machineOk全true。归档两版各9行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；删目录探针后clean build成功纯jar Neo655,576/Forge654,211无Temp/B2PRIORITY类，工作树clean。仅原版四类烹饪序列化器的数据包配方，非第三方模组自定义RecipeType/子类；未测跨命名空间/特殊字符ID或NaN负值非法输入。此前B2真实刷新缓存实测完成（两版隐藏专用服只装候选jar+自定义数据包，无生产改动tips仍9ddd7f25/13ec23e1）：数据包c2probe:beef_blasting_test为minecraft:blasting、minecraft:beef→cooked_porkchop、time20/exp0.35（Neo pack_format48/recipe目录，Forge15/recipes目录）。探针先用ItemStack(beef,5)走生产CookingRecipeResolver.select得cooked_porkchop/cookingTime20/priority0/cacheSize1/baselineOk=true；真实inf_fast_furnace在(2,200,2)插入生牛肉100000，内存临时ops64（旧值2147483647结束恢复oldOpsRestored=true）。首输出后两版porkBefore64 remainingBefore99936 cacheBefore2；运行中改数据包配方结果cooked_chicken，通过服务器命令分发器performPrefixedCommand执行真实/reload（权限4且抑制输出）。两版均收到真实OnDatapackSyncEvent count1 player=null relevantPlayers=0；1t后RecipeManager配方更新为cooked_chicken，pork64/chicken64/remaining99872/cacheSize1。再40t后同一重载前缓存ItemStack对象重新解析为c2probe:beef_blasting_test结果cooked_chicken(sameObjectResolvedAfter=true)，真实B2 porkFinal64 chickenFinal2624 remainingFinal97312(总处理2688=42×64无复制/吞料)，两版recipeUpdated/resolvedAfterChicken/machineChickenProduced/machineConsumedMore/pass/finalPass全true。归档两版各11行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；删两套目录探针后clean build成功纯jar Neo655,576/Forge654,211无Temp/B2RELOAD类，工作树clean。仅验证真实/reload触发清缓存和机器切换新产物；未测增删配方ID/改原料时间经验/失败重载/4096上限/真实客户端玩家发命令或完整优先级tie-break向量。此前C1实际合成与配方治理修复完成（两版隐藏专用服三组、真实AE2/GuideME、新tips 9ddd7f25/13ec23e1，两版各只改governance/RecipeGovernance.java）：正常启动Neo total1808/infwhat27/ae2491/other1290，Forge total1621/infwhat25/ae2422/other1174，原始ae2:inscriber/calculation_processor、engineering_processor、logic_processor(类型ae2:inscriber)均存在。三种简化配方命中infwhat:ae2_*_processor_simple并产出对应ae2:*_processor×1；真实服务端ResultSlot.onTake直接取走后三格全部消耗gridEmpty=true，成品放入真实ServerPlayer背包inventoryCount=1 added=true，六用例全ok（非客户端光标/菜单同步）。发现生产缺陷：旧RecipeGovernance.apply在disableRecipes=false时直接返回且不缓存被移除配方，禁用后改回false并reload不恢复、只能重启。修复两版为缓存被移除infwhat配方、绑定服务器实例、重复apply幂等、重新开启按ID去重合并恢复并清缓存记restored日志。修复后运行时禁用：Neo 27→0条total1808→1781，Forge25→0条total1621→1596，AE2 491/422条与其它1290/1174条全保留，原三种原料匹配均none；二次apply仍total1781/1596 infwhat0缓存不丢。改回false+reload恢复Neo27/Forge25条，total1808/1621、c1Present与AE2原配方全回基线，两版finalPass/baseline/crafts/governance/idempotent/liveReenableRestored全true。启动前disableRecipes=true组两版ServerStarted即移除27/25条，探针60t后infwhat0、C1缺失、AE2原配方仍在(Neo1781/Forge1596)，热恢复后total1808/1621 totalMatches=true restored=true，finalPass=true mode=startupDisabled。无AE2组Neo total1314/infwhat24/ae2=0、Forge total1196/infwhat22/ae2=0，C1三条条件配方均缺失(比带AE2少3条) pass=true。归档六份摘录，完整日志自身ERROR0且全日志ERROR/FATAL0；清理目录探针后clean build成功，纯jar Neo655,576/Forge654,211无Temp类，工作树clean，修复提交并推送。边界：未真实客户端JEI/EMI缺料显示、未运行AE2压印器机器仅验原配方保留、治理走生产reload/apply而非实际命令/OP/AuditLog，未测数据包/reload组合与反复开关/畸形TOML。此前A1实际伤害管线补验完成（真实ServerPlayer.hurt/kill路径、宽限期与副手/盔甲图腾，两版隐藏专用服无其它模组，tips仍3e5cc892/0d880974，无生产改动）：FakePlayer因isInvulnerableTo恒true/die空实现不能测伤害；改用不接网络、未入玩家列表的真实ServerPlayer，探针覆盖sendSystemMessage与效果同步钩子避免发包NPE，清出生保护（Neo spawnInvulnerableTime/Forge SRG f_8921_），直接调用player.hurt与player.kill()并投递真实玩家tick事件，通过真实伤害/死亡管线进入生产ImmortalTotemEvents。主栏图腾+DAMAGE_BOOST(200t/amp1,health20)：首tick两版flight=2147483647 immortality=-1 totem1 ok=true；generic1000F、genericKill Float.MAX_VALUE、player.kill()、fellOutOfWorld Float.MAX_VALUE四次均applied=true health6 alive totem1 potion200 amp1 flight2147483647；两版LivingEntity.kill()字节码均为hurt(genericKill(),Float.MAX_VALUE)。移走主栏图腾后tick得totem0 flight1200 immortality100 potion200，期内再受generic1000仍applied=true health6 alive totem0 immortality100 flight1200 potion200 ok=true。副手或armor[2]放回图腾后tick均resumed=true flight2147483647 immortality-1 totem1，再受generic1000均applied=true health6 alive totem1 ok=true。两版finalPass/initial/normal/genericKill/playerKillMethod/void/graceSilent/offhand/armor全true；归档两版12行摘录，完整日志自身ERROR0且全日志ERROR/FATAL0。删测试目录与探针后clean build无Temp类，工作树clean。边界：无网络/未入玩家列表、未自然tick、探针跳过聊天与效果同步，不是客户端死亡界面/重生/真实/kill命令/Curios槽/保存重开，未测提示文本次数/宽限精确到期/其它伤害标签。此前A2服务端边界补验完成（冷却/重复序号/登出清理/材料数量2与副手，两版真实Relics生产环境，tips仍3e5cc892/0d880974，无生产改动）：FakePlayer带4件独立1阶Relic与4个1阶图腾，XP10、主钻石3/副手3。临时配置cooldown40/material diamond count1：第1次成功XP10→9主3→2图腾消耗RelicA不可再升；同tick新序号请求RelicB被冷却拒且XP9/主2/副3/RelicB可升/图腾1全部不变；等43t（gameTime60→103≥40）新序号成功RelicB XP9→8主2→1图腾归0。临时cooldown0/count2：用成功过的序号1003请求RelicC被抑制（XP8/主1/副3/RelicC可升/图腾1不变）；新序号1004成功XP8→7主1→0副3→2 RelicC不可升图腾归0；新序号1005成功RelicD XP7→6副2→0。共4次成功扣XP等级4与钻石6颗，验证count2跨主栏+副手并扣空副手。真实NeoForge/MinecraftForge EVENT_BUS投递PlayerLoggedOutEvent后tracker同序号1005首次接受、再次重复被抑制。两版firstOk/cooldownBlockedOk/secondOk/duplicateBlockedOk/freshSequenceOk/offhandSplitOk/logoutClearedOk/finalPass/restored全true，自身ERROR0；完整日志仅有既有第三方RuntimeDistCleaner/Forge Curios talisman错误。归档两份摘录，删测试目录探针后clean build无Temp类。仅FakePlayer直接select+真实登出事件，不是客户端GUI/网络包重放，未测高阶Relic/Curios槽/非钻石材料/并发。此前B3 Industrial Foregoing录制处理器适配实测完成（两版隐藏专用服，tips仍3e5cc892/0d880974，无生产改动）：临时下载校验真实IF+Titanium（Neo IF3.6.40/Titanium4.0.58，Forge IF3.5.28/Titanium3.8.37），使用真实hydroponic_simulation_processor物品按IF Simulation格式构造有效录制Executions200/Crop小麦/Stats种子Count2000与钻石Count400（Neo写实际DataComponent类型，Forge写根NBT hydroponic_simulation_processor）。两版SeedAdapterRegistry.find命中infwhat:industrial_foregoing_processor，直接rollOutputs种子10+钻石2；无数据/Executions0均拒绝。真实B3临时growth100、能量intmax、水1M运行48t，两版恰seeds40/diamonds8/other0，能量2147483647→2147479647(−1000FE)、水1,000,000→999,960(−40mB)，种子行1且行内处理器仍被识别，directOk/machineOk/restored/finalPass=true。Neo全日志ERROR0；Forge自身ERROR0但IF既有2条第三方解析错误。归档两版摘录，清理下载/测试目录/探针后clean build无Temp类。录制负载手工构造不是IF机器实际录制，未测分数随机/畸形负载/存档重开/多行或客户端。此前P8新功能存档回归B1/B4保存→重启→续跑完成（两版隐藏专用服，tips仍3e5cc892/0d880974）：各新世界同候选jar先后启动两次。B1配置输出开/mask63/混合六面速率11,22,33,44,55,66/ALWAYS/脉冲7/13/owner UUID/autoCharge true，东侧B3接收；B4 III级真实tick把3瓶水酿成粗制药水后材料槽放glowstone_dust×5，转化splash_potion×2(SWIFTNESS)、形态精华form_essence×5、混合A potion×3(HEALING)、混合B splash_potion×4(SWIFTNESS)、输出lingering_potion×2(SWIFTNESS)。首启30t后两版b1Total=1980 b3Energy=1980 b1State/b3State/bottlesBrewed/b4State全true、firstOk=true restored=true saved=true，优雅退出。二次启动先不开治理读取，两版SECOND_LOAD全部一致：B1配置/精确owner/autoCharge/累计1980、infiniteBeforeGovernance=false redstoneAllowed=true；B3 1980FE水0；B4 tier3、3瓶AWKWARD、7槽物品数量与药水组件全恢复，secondLoadedOk=true。预热60t治理关闭期间total/energy仍1980，开治理30t后两版totalAfter=3960 energyAfter=3960 b1Continued/b3Continued/b4Stable/restored true、finalPass=true。首/次启动4份日志归档，自身ERROR/Exception0，清理目录探针后两版clean build无Temp类。仅B1/B4一次重启，未测autoCharge真实玩家或充电槽、PULSE相位、B4再操作、崩溃强杀或客户端。此前P8可选模组矩阵补齐缺失版本完成（两版隐藏专用服启动级，tips仍3e5cc892/0d880974，无生产改动）：从Modrinth临时下载MA/IF/Ars/Cobblemon及必需前置，逐个按API大小与SHA-512校验（Neo额外8个、Forge7个约310MB，临时目录最终删除不入库）。每组新世界/新配置纯生产jar：Neo MA+Cucumber Done4.671s、IF+Titanium4.968s、Ars+Curios+GeckoLib5.209s、Cobblemon+Kotlin4.891s、本地6+新8共14jar全部Done6.624s；Forge MA+Cucumber15.569s、IF+Titanium13.791s、Ars+Curios12.270s、Cobblemon+Kotlin13.613s、本地6+新7共13jar全部15.615s；InfinityWhat自身ERROR全0。Neo单组无第三方ERROR，全部组仅RuntimeDistCleaner/Screen与Curios example2条并识别AE2 fluid interop。Forge IF单组2条第三方解析错误（缺可选Patchouli的patchouli:guide_book、forge:plastic进度），Cobblemon单组13条第三方错误（coremod biome变换1+adorn掉落表12），全部组合17条合并上述+既有RuntimeDistCleaner/Curios talisman，仍到Done，因此只算启动级。缺前置负例两版均加载阶段退出：仅MA缺cucumber、仅IF缺titanium、仅Cobblemon缺kotlinforforge语言提供器、仅Ars缺curios且Neo另缺geckolib；Neo首次全部也因缺GeckoLib失败，补后成功，失败日志保留。归档19份日志，下载jar/测试目录/脚本清理，无Java进程、工作树clean。仅启动级不含客户端/实际跨模组交互；此前P8长时运行观察（B2/B3持续合成负载）完成（两版隐藏专用服，tips仍3e5cc892/0d880974）：两版各新世界，-Xms1G -Xmx4G -Xlog:gc，强制chunk0,0，3600真实tick约180s，每100t采样36点。B2临时ops64持续轮换9种原版可烹饪食材，每20t补1024共184次188416全部变成同数产物，XP1791→60825；B3 11有效种子行+全部物品类型各32预填（Neo1356/Forge1276），临时growth100、能量int上限充满、水1M充满，产物43,392→53,147（Neo）/40,832→50,532（Forge），能量−3.41M FE、水−34,100mB。基线两次显式GC后存活堆181.8/273.5MB，结束两次显式GC后181.5/273.8MB（−0.3/+0.3）；自然采样已用堆Neo209→355.3MB且自然GC0/0ms，Forge升至852.5后约tick1600一次Young GC2ms降至281.2再升至514.3MB；含结束显式GC总GC2次115ms/3次148ms。tick全部36窗平均sample mean0.337/1.123ms、平均p950.691/2.118ms、最坏sample max16.137/11.377ms均首窗，去首窗最坏4.219/8.631ms，全部窗口max<50ms。两版finalPass=true restored=true自身ERROR/异常0，服务器采样与GC日志已归档，测试目录/探针删除，clean build无Temp类。仅约3分钟合成专用服负载，不是小时/天级无泄漏/全资源/客户端或第三方共享负载证明。此前P8旧2.3.5世界直接升级回归完成（tips仍3e5cc892/0d880974，无生产改动）：旧基线e0c73ac2/373efbc0构建2.3.5 jar，在全新隐藏专用服真实创建并saveEverything旧世界：无限钻石发生器(2/t、pulse7/11、输出开)、无限水1mB(1mB/t、pulse9/13)、额外无限绿宝石源+存储控制器、已链接运输节点对(半径1 INPUT/OUTPUT速率4钻石过滤空箱)。删除旧jar、同名换2.4候选jar后直接启动同一world/config，两版loadedOk=true：旧模板/无限/输出/速率/脉冲/批量全部保留，控制器1源/1项 emerald×2147483647，节点linkUUID/互链/状态/方向/速率/过滤全部保留。升级后放新箱与新B3、向旧节点源箱加8钻石，40真实tick两版均itemOut=80 waterOut=40 transportIn=0 transportOut=8、outputsOk/transportOk/loadedOk true、saved=true restored=true finalPass=true。旧config自动补新键（Neo3177→5889留bak3177，Forge2994→5430），自身ERROR/Exception/缺注册0。4份旧建/新载日志已归档，临时旧worktree/测试目录/探针清理，两版clean build无Temp类。仅专用服一次旧→新→运行100t→保存，未测升级后二次重启/长期/第三方旧存档/自定义旧配置值全保留。此前P8旧功能回归第六组Loot Studio Phase1服务与AuditLog完成（两版隐藏窗口专用服，tips仍3e5cc892/0d880974）：对原版pig表minecraft:entities/pig调用LootStudioService并通过真实命令dispatcher执行/infwhat loot。两版15项检查全true：listEntities含pig（Neo130/Forge124）、导出与原版JSON结构一致、safeName拒绝穿越/空格/斜杠、非对象/缺pools导入/缺导出被拒；setSimpleDrop(diamond w7 c2..5)→add emerald w3 c1..2→update索引1 gold_ingot w5 c1..3→remove首项只剩gold→clear pools0→import from_import emerald w2→writeJsonOverride补空pools，每步下一tick资源管理器可见。Neo覆盖路径loot_table/format48，Forge loot_tables/format15，PackRepository选中file/infwhat_loot_studio；reset首次删文件恢复原版，二次返回false且20t后仍原版。命令：权限0 loot set返回0且无文件/无审计；权限4 list/set(diamond 3 2 4)/reset/reload返回1、反馈正确，set下一tick覆盖可见、reset恢复原版。AuditLog恰3条合法JSONL loot_set/reset/reload细节匹配，非OP不审计；引号反斜杠写入解析往返一致；auditEnabled=false跳过写入，临时改动恢复auditConfigRestored=true。两版自身ERROR/Exception/超时0，清理后clean build无Temp类。仅Phase1服务/命令，未测客户端GUI/网络、实际掉落掷骰、全部异常分支或其它权限/奖励路径。此前P8旧功能回归第五组配置复制器完成并修复ALL模式红石遗漏（生产提交NeoForge 3e5cc892 / Forge 0d880974）：两版隐藏窗口专用服用真实ServerPlayer子类调useOn/use。首跑两版均复现物品与流体ALL整份粘贴漏掉红石（卡带含PULSE7/13与9/15，单REDSTONE模式可写，但ALL后目标仍ALWAYS20/20）；在物品与流体ALL分支补applyRedstoneConfiguration后，两版最终finalPass=true：物品输出开/mask42/rates11-66/infinite/PULSE7/13/batch9全字段复制且煤炭模板保留，OUTPUT/RATE/REDSTONE/BATCH分项只改对应字段，空气循环ALL→OUTPUT→RATE→REDSTONE→BATCH→ALL、清空、空卡拒绝、物品↔流体及节点→物品类型不匹配均不改目标；流体mask21/rates101-606/PULSE9/15/batch11全量正确；节点非owner无OP复制被拒且卡带保留，owner改为玩家后半径6/视觉关/过滤2项复制粘贴成功。修复前后4份日志归档，两版clean build无Temp类。仅服务端典型配置，未测超限拒绝/旧卡迁移/存档重开/粘贴后真实输出时序/GUI。此前P8旧功能回归第四组运输节点完成（两版隐藏窗口专用服，tips仍f05caf12/fcf5cd9f）：两条链接节点对，物品源箱16钻石按4/周期、B3水1000mB按100/周期、旧能量发生器（输出开/ALWAYS/每面1000、治理临时允许）→只接收B3缓冲按100/周期，两版真实tick首周期等10t/第二周期隔10t精确物品4:12→8:8、水100/900→200/800、FE100→200；第10周期有限源耗尽时物品16/16、水0/1000、FE1000。关闭能量通道35t FE严格保持1000且物品16/水1000，重开5t后首个周期+100到1100；setupOk/firstOk/secondOk/finalOk/stopOk/resumeOk均true、finalPass=true、治理配置恢复、自身无ERROR/Exception。仅基础三通道单源单目标子集，过滤器/MIXED/满目标/断线/存档/GUI未测，其它旧功能仍未回归。此前P8旧功能回归第三组存储控制器完成（两版隐藏窗口专用服，tips仍f05caf12/fcf5cd9f）：布置相邻箱子与3旧物品源（钻石×2、绿宝石×1）、3旧流体源（水×2、熔岩×1），真实tick自动扫描得itemSources=3/mergedItems=2、fluidSources=3/mergedFluids=2，箱子5金苹果未暴露；物品/流体能力为只读抽取门面，物品插入原样退回、流体fill=0，无限物品模拟/真实提取64与请求1000只回64且两钻石模板保持1个无限，无限水模拟/真实1000、熔岩500、最大int模拟返回MAX且三流体模板保持1mB无限；有限绿宝石降为1→经控制器抽出1并清空源→重扫槽消失；拆熔岩发生器后真实tick自动重扫为2流体源/1水罐，物品只余1钻石槽，两版finalPass=true、配置恢复、自身无ERROR/Exception。仅基础聚合抽取子集，旧配置复制器/运输节点/Loot Studio/奖励权限/旧世界升级与客户端仍未回归。此前P0 与两版生产可选模组服务器已建；C1 三条简化配方两版均在 AE2 生产 RecipeManager/真实3×3输入匹配，真实玩家合成未验；A1 两版生产事件总线验证无限飞行/直接归零/LivingDeathEvent，真实 Curios 槽等未验；A2 两版 Relics 环境验证费用/材料/XP、选择界面费用/冷却与请求序号，真实 GUI/网络未验；B1 实现逐面速率/红石/比较器/充电/自动充电/脉冲/满接收者逐面退避等；满接收退避20t两版实测（满→换空后19/20t不传、第21t恢复传10000FE，改速率/红石/统一速率清退避立即恢复）；PULSE两版真实tick实测5开7关、24t逐tick到账与相位全匹配（窗口10次各1FE、预热另1FE正常），其余部分有服务器证据，逐面预算耗尽/自动充电跨维/存档等完整行为未验；B2 动态输入输出/分页/按钮/旧NBT/整批结算/主动推成品有1.21.1与1.20.1实际运行证据（1.21.1含百万整批、int上限、满箱退避；1.20.1含百万整批/推箱/满箱留10/部分空间只推4留6/旧NBT）；1.20.1与1.21.1真实客户端均已实测B2打开、输入/输出分页点击与第2页槽位显示，并修复客户端动态槽切页空与Screen重叠/槽位底框（两版f82ca4a9/42e1a988）；1.21.1真实客户端又验证取经验(总经验0→13)、取1个/取一组/全部取出(背包0→12→192→255，机器继续烧炼)，仍缺物理键鼠/完整存档重开，概率副产物在四类原版烹饪配方中无字段来源，GT/机械动力自定义RecipeType不在范围；B3 动态种子行/输出、分页/取出/自动化/光照/FE水、旧NBT 两版实测，FE水按IF默认每100生长tick一次1000FE+10mB初步对齐（两版均实测第1/101tick扣费边界），MA/Ars magebloom/Cobblemon cheri 生产实测，新增 Ars 四种树苗→果荚3个与IF录制处理器适配仅源码编译未运行；1.20.1与1.21.1真实客户端均已实测B3打开、种子/输出分页点击与第2页显示，并同修客户端切页空槽与Screen布局（两版f82ca4a9/42e1a988）；1.21.1真实客户端又验证取1个/一组/全部(输出416个取空、背包255→268→671、页数2→1、空后再取无复制)，仍缺物理键鼠/完整存档重开、具体催化配平/更多模组实测；B4 1–3级、转换/混合/128堆叠/雷击/落砧已做；TNT已改为无害流体掉落物路线，两版真实fuse成功实测并补真实重力下落2.1格+fuse20成功（目标三级、三材料各剩1）；缺材料失败消耗现两版均实测已投入精华/火药各消耗1、目标仍二级（1.21.1直接小爆炸，1.20.1用0.1强度直接爆炸隔离消耗，未测全强度存活数）；两版落砧真实重力实测12格升2级并清除落点铁砧、7格不升级且保留台上铁砧，但长距/偏移TNT、无水/超距等更多边界、完整客户端存档未验。当前工作树已提交；两版最新候选 clean build、生产模组环境启动到Done均有记录，并新增两版在无任何可选模组的新目录/新世界独立启动均Done且ERROR为0；本地可用全组合（AE2/GuideME/Curios/Relics/OctoLib/Architectury）的全新世界启动两版也都Done且InfinityWhat无自身异常（Forge有Curios槽位/更新检查等第三方日志）。P8旧功能回归第二组ServerGovernance配置reload完成（两版隐藏窗口专用服，tips仍f05caf12/fcf5cd9f）：真实改config/infwhat.toml的dedicatedServerInfinite并调ServerGovernance.reload，旧物品/流体发生器默认/reload false静默，reload true后80个/40mB，再false严格保持，再true到160/80；写非法布尔值reload拒绝并保留上一份有效治理到240/120，恢复原文件reload成功且finalOverride=false，两版均pass=true。仅测dedicatedServerInfinite键，旧配置复制器/运输节点/存储控制器/Loot Studio/奖励权限等仍未回归。此前P8旧功能回归第一组完成（最终tip f05caf12/fcf5cd9f）：两版隐藏窗口专用服真实tick，旧物品发生器2个/t、旧流体发生器1mB/t，治理开启40t产80个/40mB，ServerGovernance.forceOff期间严格保持，恢复后到160/80；实测发现旧流体发生器forceOff下把无限模板1mB当有限流体排空导致恢复不产，修复为infinite模板须治理允许才输出、有限模式保持原路径；两版纯生产构建通过无Temp类。仅旧物品/流体发生器+forceOff子集，旧配置复制器/运输节点/存储控制器/Loot Studio/奖励权限/重载/旧世界升级仍未回归。此前P8可选模组本地子集矩阵已测（最终纯生产jar，两版各7组新世界/配置）：NeoForge/Forge均无模组、仅Curios、Relics+Curios+OctoLib+Architectury、AE2+GuideME、本地全部组合到Done；负例仅Relics报缺Curios/OctoLib、仅AE2报缺GuideME属预期加载器拒绝；InfinityWhat无自身ERROR，带AE2识别[ae2]、无AE2走通用fluid capability；仅第三方RuntimeDistCleaner/Forge Curios talisman日志。MA/IF/Ars/Cobblemon本地无jar未测，仅启动级非功能互操作，本轮无生产改动tips仍e8871557/a7db8d28。此前P8性能三项B1/B2/B3均已完成独立专用服基准：B1六面各int上限FE/t于两版均pass=true，120实测tick增量1,546,188,225,840FE（每tick六面合计12,884,901,882、六接收器末态均int上限），Neo空载/负载mean0.931/0.800ms、max6.001/7.331、GC0/0，Forge mean3.805/3.790ms、max11.990/13.062、负载阶段GC1次4ms（Forge更新检查HTTP超时属第三方），本轮无生产改动tips仍e8871557/a7db8d28；此前P8性能基准B2/B3已完成并修复两处生产问题（最终tip e8871557/a7db8d28）：独立专用服强制加载区块，120真实tick样本/阶段；B2 13类×Integer.MAX_VALUE输入两版均全部结算为13类输出总堆叠27,917,287,411、XP点int上限，Neo阶段max2.676ms/Forge max10.938ms、GC增量0，同时修复批量二分上取整中点high-low+1溢出导致int上限limit返回0的缺陷；B3 11个有效种子行×int上限+全部物品类型（Neo1356/Forge1276）压力下真实成熟扣费成长，新增DynamicItemList.canAcceptAll只读容量检查去掉整表复制，Neo mean2.839→0.984ms、p99 22.227→9.119ms、max62.980→14.162ms，Forge mean2.805ms/p99 7.137ms/max9.544ms、两版B3阶段GC增量0；原始日志/GC日志已归档。长期GC/内存趋势、旧2.3.5功能回归、可选模组子组合、旧世界升级与发布仍未完成。此前4×3新布局交互已两版真实客户端点击补验（本轮无生产改动，最终tip仍d0287639/6ea55c40）：13类数据下B2输入/输出下一页均1/2→2/2、第2页各1类（鸡肉200/熟鸡肉8），取经验玩家总经验Neo 0→34/Forge 0→35，取1个/一组/全部全部result=true；B3产物下一页2/2仅苹果32、种子12种1/1，三个取出按钮后背包Neo 258→674/Forge 260→676（+416），输出清空回1/1；两版纯生产重建通过、jar无Temp类、隔离客户端/探针已清理，仍仅程序化mouseClicked非物理键鼠。此前GUI二轮扩容与大堆叠存档修复已完成并两版真实客户端验收（功能 `97a90861` / `34c6b8fe`，最终 tip `d0287639` / `6ea55c40`）：B2箭头缩到约17px、输入/输出各扩为4×3=12格/页；B3闲置右上区改为状态卡片、种子/产物各扩为4×3=12格/页（12种子1/1、13产物1/2）；定位并修复>99大堆叠使B2整个BE因ItemStack.save数量[1;99]异常而不写盘，新增LargeStackNbt以count=1+InfWhatCount(int)桥接并兼容旧标签；两版均完成填充→保存→mc.stop优雅退出→同世界二次启动，Neo读回B2 10类/1910输入、12类/586输出、171XP，Forge读回10类/1920输入、12类/576输出、167XP，B3 12种子/13类416产物两版均恢复并重开界面，隔离客户端/探针已清理。新布局按钮/分页点击未重跑，旧标签回退仅编译/代码复核。此前首轮GUI已按反馈重设计并两版真实客户端截图验收（1.21.1 `d243fb56` / 1.20.1 `9dfc95eb`）：B2 放大到320×196、深钢蓝琥珀炉火像素材质、XP改为右舱顶部96×37经验球状态条、四个94×17按钮在物品栏右侧并与背包行对齐；B3 森绿像素材质、状态板三图标统一行距并按66px自适应、按钮移到右舱、Inventory标题避开紫色插件槽、英文无效种子缩短为Invalid seed；两版三位数计数（143/200、142/200）实机确认缩放右对齐、不被图标遮字且无原版溢出残影，jar无Temp类、隔离客户端已清理。本轮只验证渲染/静态布局，新按钮坐标未重测点击。目标仍未完成：主要剩两版完整存档重开/物理键鼠/Shift-click/拖拽等操作、P8旧2.3.5回归/可选模组组合/性能与最终发布，以及需要明确模组版本/RecipeType的进一步扩展。
> 编写日期：2026-12-26。
> 需求与机制基线：[Infinity What 2.4 内容与机制基线](InfinityWhat-2.4-待加内容.md)。
>
> 这份计划先回答“从 2.3.5 的代码出发，要做到 2.4，具体先研究什么、怎么拆、每一步怎么验收”。未经验证的技术假设不会写成已定实现。

## 1. 完成定义与边界

2.4 的首个交付目标只有两个完整工程：

- Minecraft **1.20.1 / Forge**；
- Minecraft **1.21.1 / NeoForge**。

完成标准不是“能编译”，而是：

1. 两份工程都能从干净工作树构建、启动，且没有无关回归。
2. A1、A2、B1、B2、B3、B4、C1 按基线实现；其中 B4 的升级仪式/材料先在实施前由维护者确认。
3. 可选模组存在时对应功能可用；未安装时核心模组仍可启动，不出现缺类崩溃。
4. 新方块/物品有配方、掉落、标签、贴图/模型、中英文名称及必要 Tooltip；数据生成产物已提交。
5. 每项都留下实际验收记录：构建日志、客户端/服务端冒烟、存档重载、网络重进、异常场景。不能只写“代码看过了”。
6. 未在本轮批准的其他版本、其他加载器、定位/宣传改动不进入 2.4 首轮实现；1.20.1/1.21.1 稳定后再决定是否扩展。

## 2. 对当前仓库的研究结论

以下均为 2026-12-26 在仓库内实际核对过的依据，不是凭经验假设。

### 2.1 基线分支

| 项目 | 1.20.1 Forge | 1.21.1 NeoForge |
|---|---|---|
| 采用分支（远端） | `origin/1.20.1-Forge`，`373efbc0` | `origin/1.21.1-NeoForge`，`e0c73ac2` |
| 加载器 | Forge 47.4.10，ModDevGradle `legacyforge` 2.0.148 | NeoForge 21.1.262，ModDevGradle 2.0.148 |
| Java | 17 | 21 |
| `src/main/java` | 71 个 Java 文件 | 71 个 Java 文件；文件清单与 1.20.1 完全一致 |
| `src/test` | 不存在 | 不存在 |
| `build.gradle` 的额外依赖 | 空 | 空 |

- 当前仓库根目录在 **`main` = 26.3 NeoForge**，`mod_version=2.3.5`。2.4 首轮不在 `main` 上写。
- 2026-12-26 检查时，`core/` 下 128 个版本目录全部只剩 `.gradle`、`.eclipse`、`bin`、`build`、`run` 等残留产物；每个目录的 `src` 下都没有 `.java` 文件，也没有 `build.gradle`/`gradlew`。当时已核对：远端 128 个版本分支都存在，并全部有源码和构建文件；随后已按远端同名分支重新取回全部 128 个目录的源码。`core/` 被 `.gitignore` 排除，不能依赖 Git 恢复它们。
- 缺源码的原因可追到 Git 历史：2026-12-16 的 `60946ca3`（`fix: make main the standalone 26.3 NeoForge branch`）从 `main` 删除了 `core/` 下 16,965 个受 Git 跟踪的文件（约 219 万行删除），把 `main` 改成只保留 26.3 NeoForge 的独立工程；未跟踪的 `build`、`run` 等残留还在，本地 `.gitignore` 又加了 `/core/`，于是看起来只剩空壳和缓存。各版本的源码一直在各自的远端分支上。
- 恢复用的远端分支就是 `origin/<版本>-<加载器>`；目标两个版本分别对应 `origin/1.20.1-Forge`（清理垃圾后为 `373efbc0`）和 `origin/1.21.1-NeoForge`（`e0c73ac2`）。之前记为基线的本地 `2.3.5/...` 分支比远端各少一个提交（只差 `mob_loot_editor` 配方数据），不再作为源码基线。2026-12-26 已从这两个远端头新建开发分支 `2.4/1.20.1-Forge`、`2.4/1.21.1-NeoForge`，工作树在 `drafts/worktrees/`。
- 本地还有多个已失效的 `D:/JavaYY/InfWh-sync/*` worktree 记录。实施时应从远端分支重新建干净工作树，不要继续使用失效路径，也不要假定 `core/` 会由 Git 跟踪。
- 本地 `1.20.1-Forge` 分支已是 2.3.6 工作快照，不能拿来当 2.4 起点；以远端 `origin/1.20.1-Forge`（`mod_version=2.3.5`）为准。
- 两个目标版本的源码是两套独立实现，没有共同 Gradle 子模块。因此每个功能都要分别实现；不能只写一份然后假设能编译另一版。

### 2.2 现有可复用的结构

- 注册入口：`InfinityWhat` 中注册 `ModBlocks`、`ModItems`、`ModBlockEntities`、`ModMenuTypes`、`ModNetworking`、`ModCreativeTabs`，现代版用 `DeferredRegister`，1.20.1 Forge 用 Forge 的 `DeferredRegister`。
- 方块/实体模式：`BaseEntityBlock` + `BlockEntity` + `MenuProvider` + `AbstractContainerMenu` + Screen；参考 `InfFluidGeneratorBlock` / `InfFluidGeneratorBlockEntity` / `InfFluidGeneratorMenu` / `InfFluidGeneratorScreen` 这条完整链路。
- I/O 参考：`InfItemGeneratorBlockEntity` / `InfFluidGeneratorBlockEntity` 已有逐面速率、输出面掩码、红石门控、脉冲、比较器、输出状态与邻居唤醒；但这套逻辑现在是具体机器类内部实现，没有抽成通用库。
- 能量参考：`TransportEnergyTransfer` 已经用 `Capabilities.EnergyStorage.BLOCK`（NeoForge）和 `IEnergyStorage` 做逐面搬运；1.20.1 用 Forge 对应能力。新的 FE 发生器只需注册相同能力，现有运输节点就能扫描到它，但还要实测。
- 所有者参考：`TransportNodeBlockEntity.owner()` 已保存 UUID，`TransportNodeBlock` 在 `setPlacedBy` 时写入放置者。B1 的“仅放置者充电”和 B2 的“提示方块所有者”可沿用此模式。
- 数据生成：`ModRecipeProvider`、`ModBlockLootProvider`、`ModBlockStateProvider`、`ModBlockTagsProvider` 都在两版存在；生成产物位于 `src/generated/resources`。新配方不能只写手搓 JSON 而不考虑数据生成。
- 网络：`ModNetworking` 很大（约 3 万字符），`ModClientEvents` 负责注册 payload 和 Screen；新屏幕动作应新增独立 packet 类，不把逻辑继续堆进旧 packet。
- 治理：`ServerGovernance.isInfiniteAllowed()` 目前是 `forceOff`、全局开关、专用服务器开关、维度白名单/黑名单的 **AND** 关系；`RecipeGovernance` 会移除所有 `infwhat:` 命名空间配方。
- 兼容现状：`build.gradle` 没有声明任何可选模组依赖；`InfinityWhat` 只用 `ModList.get().isLoaded(...)` 输出提示。没有 mixin 配置。引入可选模组时不能顺带把硬依赖带进来。

### 2.3 研究后必须先记住的风险

- **没有现成自动化测试。** 两个分支都没有 `src/test`，也没有针对 UI/BlockEntity 的测试。需要先选一个最小测试手段（纯逻辑单测/调试命令/GameTest 三者取一），否则 B2 的批量概率、B4 的药水合并、A2 的层级判定只能靠手工试。
- **没有 mixin 基础设施。** 如果 A1 的死亡拦截或 B4 的全局药水 128 堆叠最终只能靠 mixin 实现，要先单独验证注入点、启动稳定性和与可选模组的兼容，再决定是否加。
- **FE 是 int，B1 已决定只按 int 展示（2026-12-26）。** `IEnergyStorage.getEnergyStored()/getMaxEnergyStored()` 及 Forge 对应接口是 int，上限约 21 亿；4.6×10^15 放不进去。原版 AE2 也没有通用的 FE 存储总线。用户已撤销“AE 显示 4.6P”的要求：对外读数使用 `Integer.MAX_VALUE`，本机 GUI 仍显示 ∞，内部实际抽取不受 int 读数限制。原截图里的 4.6P 是 AE 的 Mekanism 流体 long 存量，不是 FE 接口。
- **B1 的治理已定为 AND（2026-12-26 维护者确认）。** 仍走现有 `ServerGovernance.isInfiniteAllowed()`：`forceOff`、全局开关、专用服务器、维度、OP 等门槛全部保留，再叠加本机开关。任一门槛关闭都不能输出；不做 OR 绕过。实现时只补你自己的局部开关，不改写旧总闸。
- **A1 的“直接 `setHealth(0)` 也拦”不能只靠一个 Forge/NeoForge 事件保证。** 不同模组可能绕过正常受伤链。首版要按版本把 HBM、无尽贪婪、龙之研究、Mekanism、GregTech、机械动力、IC2 中实际存在的版本逐项实测；不经过事件且直接移除实体的路径要列为已知限制，除非适配成功。
- **B4 全局改变药水堆叠有连锁。** 从 1 改 128 可能影响酿造台、合成、物品栏合并、模组对 `Potion`/`PotionContents` 数据的假设。必须先在 P0 验证 1.20.1 的 NBT 路径和 1.21.1 的数据组件路径，再决定是否采用全局 mixin。
- **B3 最重，不适合和后段功能混在一起。** 它同时有五个模组的可选适配、原版战利品表、果树收获、IF 已录制处理器数据、动态列表和插件系统。必须单独排最后，并允许先做一个可回退的原型证明数据能取到。
- **没有插件系统。** B3 的催化剂与倍速升级都要通过“机器插件”实现，但现有代码里没有插件模型。需要先定义最小接口与存档，不然 B3 会变成未定需求的垃圾桶。

### 2.4 通用抽象层：结论与候选

**结论：只在单个版本工程内抽小而明确的公共件，不在 2.4 造跨版本 `common` 模块，也不先造大而全的 “Machine 基类”。**

- 两个版本虽然文件清单完全一致，但 Forge/NeoForge 的注册、Capability、事件、NBT/数据组件、菜单和网络 API 都不同；仓库也一直是“每版本一个完整独立工程”的组织方式，现有 128 个版本分支（其中 116 个有 2.3.5 构建），没有 Gradle 公共源码集。为了这两个版本加一套构建/同步层，收益不够，后续版本分支还要再背一套耦合。
- 对两个版本都相同的只有**行为规则和数值**（例如 A2 的 25/50/75/100% 阶梯、B2 的配方优先级、B4 的合并规则），保留为规格和测试向量即可；不强行把这些规则依赖类抽成跨版本 Java 库。
- 当前 `InfItemGeneratorBlockEntity` 约 800 行、`InfFluidGeneratorBlockEntity` 约 816 行，二者已有大量类似的速率/红石/I/O 方法，但这部分没有自动化测试。B1 需要相同语义时，**先不改旧发生器**；可以复制其行为约定并做旧行为回归，等 B1 验收后再决定是否只抽“无状态计算”的小函数（如面速率掩码、脉冲判定）。不在 P0 就重构成 generator 父类。

真正值得在 2.4 内抽的候选按出现顺序列下，实行“**第二次真正复用后再抽，第三次才考虑泛化**”：

| 候选项 | 使用者 | 抽取方式与时机 |
|---|---|---|
| 完整的物品键 + 按种类计数 | B2 输入/输出、B3 输出列表、B4 药水/原料（可能） | 放在各版本自己的工具包；键必须含组件/NBT，计量用 long/clamp。P5 先写出来并测试，P6/P7 只在实际用得上时复用。不要只用物品 ID 当 key。 |
| 所有者 UUID、在线解析、堵塞提示节流 | 现有 TransportNode、B1、B2 | 只抽很小的工具/接口；不要为此重写 TransportNode。P4 引入，P5 复用，旧的 owner 字段继续可用。 |
| 可滚动/分页动态物品列表显示与增量同步 | B2 上下栏、B3 种子/输出栏 | 先把 B2 的界面做出来，有第二个真实页面时再抽客户端 Widget/同步约定。抽象 UI 数据源而不是写“万能容器”。 |
| 可选模组加载守卫与适配器注册 | A2、AE2 配方、B3 五类适配 | 只规定每版 `compat/` 包和“先判断、再加载实现类”的纪律；不造全模组通用 API。B3 自己的 `SeedAdapterRegistry` 留在 B3 范围内，等有第二个使用它的机器再说。 |
| 药水合并/属性计算 | 只有 B4 | 不预抽框架；先写纯规则函数和测试向量。 |

抽象层的引入不得改变旧 2.3.5 的序列化字段、配置键或行为。若为了复用修改旧类，必须先有对应回归用例（至少无模组启动、旧发生器/节点功能、存档重载）。

## 3. 实施顺序

每个阶段都先做 1.21.1 NeoForge 参考实现（它有品阶、研究、组件这些更完整的进度模型），通过后立即移植到 1.20.1 Forge；不允许一个功能只留在一个版本里超过一个阶段。每个阶段通过下列验收门后才进入下一个。

| 阶段  | 内容                                      | 规模/风险       | 前置             |
| --- | --------------------------------------- | ----------- | -------------- |
| P0  | 干净分支、构建复现、可选依赖与 API 验证（spike）、确定未决项     | 阻塞          | 无              |
| P1  | C1：AE2 三种处理器简化配方                        | S / 低       | P0             |
| P2  | A1：不朽图腾                                 | M / 高（死亡事件） | P0             |
| P3  | A2：Relics 极速升级图腾（1.21.1 八级 / 1.20.1 六级） | L / 高       | P0、P2 的界面/物品经验 |
| P4  | B1：无限 FE 发生器                            | M / 中       | P0             |
| P5  | B2：极速熔炉                                 | L / 中       | P0             |
| P6  | B4：超级药物调配台（含升级仪式和形态精华）                  | XL / 高      | P0             |
| P7  | B3：超级无土栽培室（五类适配 + 插件）                   | XL / 最高     | P0；P4 的能量接入可复用 |
| P8  | 双版本回归、性能压测、文档与发布整理                      | M           | P1–P7          |

规模只表示相对投入，不是工期承诺。B3 必须可以独立延期；若延期不得把未完成的 B3 伪装成“已支持”。

## 4. 分阶段工作

### P0 — 证据先行（禁止写正式功能）

目标：把会决定实现路线的 API 逐个验证，产出一份有日期、有版本号、有成功/失败结论的兼容表。

1. 从 `origin/1.20.1-Forge` 和 `origin/1.21.1-NeoForge` 建干净工作树；先跑一次未改动的 `gradlew build`，保存日志和产物大小/哈希。`core/` 已从远端恢复，可作为源码副本查阅；正式开工仍用干净工作树。
2. 锁定测试用可选模组版本（不要上传 jar）：Curios、Relics（1.20.1 为 0.8.0.13，1.21.1 为 0.12.13 或当时可用的固定版本）、AE2、Mystical Agriculture、Industrial Foregoing、Ars Nouveau、Cobblemon；记录每版的实际 Maven/本地依赖来源。
3. 建 spike 清单，只写临时验证，不混进主代码：
   - 死亡：普通伤害、`/kill`、虚空、直接 `setHealth(0)` 在各版本的触发链；目标模组处死方式各选一例。记录哪种事件能取消、哪种不能。
   - 飞行：`Player` 能力字段、同步方式、创造模式/其他模组飞行的来源隔离。
   - Relics：两版 `IRelicItem` 的读写入口、等级/品阶/能力/研究/属性品质的 API 与存档位置；测试用命令构造指定状态的遗物。
   - FE：`IEnergyStorage` 的 int 返回值、`Integer.MAX_VALUE` 读数下的抽取表现；确认不用实现 AE 的 long 能量显示通道。
   - 配方：四类烹饪配方在 1.20.1/1.21.1 的获取接口、概率产物、容器剩余物、经验；重载数据包后的缓存失效方式。
   - 药水：两版的自定义效果存储、类型切换、全局堆叠上限修改点、TNT/落砧/闪电事件。
   - 种植：原版/MA 的战利品表读取，IF 处理器的数据字段，Ars/Cobblemon 的种子、果实、突变来源。
   - 插件：没有既有接口，先出一版最小 `machine plugin` 设计纸。
4. 输出“可行性结论 + 不成立的退路”：例如哪些死亡方式首版无法覆盖、AE 显示能否实现、全局药水堆叠是否需要 mixin。任何一项失败都要回到用户那里重新定义，不在实现时偷偷缩水。
5. 按已定的 B1 治理 AND 语义记录权限矩阵；与维护者确认仍悬着的 B4 提议的升级仪式与形态精华配方，再冻结入口文案/名称清单。
6. 登记 2.4 的抽象候选：P0 只做接口/复用点清点，不以“以后会复用”为理由先建空框架；每次引入公共件时在本节或记录中写明真实调用者和回归结果。

**验收门**：无正式功能代码；spike 结果全部有版本号和证据；R1、R2 已解决，R3–R5 有结论或明确延期；两份基线分支均可正常构建。

### P1 — C1：AE2 处理器简化配方

- 在两份 `ModRecipeProvider` 增加三条普通合成台无序配方；产物和投入按基线：Printed Silicon + Redstone + 各自的 Printed Processor → 对应 Processor，各 1 个材料、1 个产物。
- 使用各装载器支持的 `mod_loaded` 条件（1.20.1 Forge 与 1.21.1 NeoForge 条件类型不同），只在 AE2 存在时加载；没有 AE2 时不生成错误配方，也不声明硬依赖。
- 不改 AE2 原有压印器配方；不新增中间物品。`disableRecipes` 关闭时，`RecipeGovernance` 按 `infwhat` 命名空间清掉它们的行为要验证。
- **验收**：装 AE2 两版各三条可见可合成；卸 AE2 正常启动且无报错；原压印器仍工作；关闭配方治理后配方消失；配方在 JEI/EMI 中不会显示红色缺料。

### P2 — A1：不朽图腾

- 先按基线的效果拆分“持有判定”“飞行”“死亡拦截”“计数/提示”四个子单元。实现前用 P0 的死亡矩阵判定是否需要 mixin。
- 新增一件不可堆叠物品；新增可显示的特殊效果；监听玩家 tick/死亡事件。不要直接把原版不死图腾的触发方法改掉，也不要把飞行来源混入玩家创造模式。
- 持有判定覆盖物品栏、快捷栏、主/副手、Curios；光标上的物品按“离开”处理；放回刷新 1 分钟飞行和 5 秒不朽。Flight 撤销时只关自己给的那份权限。
- 致命伤拦截后回到 6 点生命、无额外无敌；死亡界面不出现、通常死亡会掉的药水效果不清除；首次/5 秒内重复的文案逐字按基线。粒子/音效可保留，图腾动画不做。
- 不改物品原有等级/经验；物品不消耗。
- **验收**：分别验证普通伤害、`/kill`、虚空、直接设血为 0、P0 确认可用的目标模组攻击；死亡后物品仍存在、生命 6 点、无死亡界面、药水效果仍在；高频攻击 5 秒内计数正确；创造模式飞行不受撤销影响；保存重进、服务端专用服务器多人同时在线正常。
- **风险未过就停**：如果某个“直接击杀”在目标版本无法从不可信事件拦截，只能在验收表标为不支持，不伪造“全部拦截”。

### P3 — A2：Relics 极速升级图腾

- 两个版本分别按基线的等级表实现：1.21.1 八件、1.20.1 六件；均为不同注册物品、一次性、高级包含低级全部效果。不得把两个版本的层级强行统一成一套存储。
- 实现隔离层：只有检测到 Relics 才加载 Relics 项与使用逻辑；不装 Relics 时不能因缺类崩。Relics 和 Curios 用独立 adapter 包，禁止在核心注册阶段直接引用其类型（用加载器条件/延迟入口）。
- 1.21.1 的每一步直接调用 Relics 的等级、品阶、研究组件/能力数据入口，不在未知 NBT/组件上硬写；1.20.1 用其 `IRelicItem` 的等级/能力点方法。锁孔、星座和品质必须通过 P0 验证的入口写入。
- 新菜单/界面：展示玩家物品栏和 Curios 槽，按当前手持图腾等级高亮可推进的遗物。服务端生成“可推进快照”；客户端只负责显示，点击后用新 C2S packet 传目标槽位/图腾槽位/请求序号，服务端重新校验后才结算。不能把全部遗物数据无限广播给客户端。
- 结算顺序固定为：升品阶（若该级覆盖）→ 按新上限算等级→开锁→完成研究→属性品质；确保 6/7 级在升阶后可以覆盖新解锁的能力。1.20.1 的 5 级直接写满能力，不依赖共享点余额。
- 消耗原版 XP 和材料、消耗图腾，冷却从 Config 读；数值与材料配方未定就先用可注入的配置/数据常量，不硬编码正式数值。
- **验收**：在 1.21.1 用命令构造不同品阶/研究状态的水母项链、午夜斗篷、七宗罪之戒；逐级比较等级上限、品阶、锁孔、星图、品质及品阶修正；1.20.1 用水母项链验证 5 级后两个能力满级；未装 Relics 不崩；背包/快捷栏/Curios 都能扫到，非允许槽位无效；重复点击/重放到已满不再次扣费。

### P4 — B1：无限 FE 发生器

- 新增方块、方块实体、菜单、屏幕与物品。按基线：无限抽、储能显示无限、每面默认 100000 FE/t 且每面各自 `Integer.MAX_VALUE`，六面总率及累计用 long，向接收方分批写入。
- 保留现有发生器的 I/O 页面语义（面开/关、逐面速率、红石门控、脉冲、比较器）和无批量页的决定。实现前决定“复制现有设置逻辑”还是“抽公共 helper”：如果抽 helper 必须回归旧物品/流体发生器；更保守的方案是新 BE 独立实现、只复用字段名和红石枚举，不改旧代码。
- 注册 `Capabilities.EnergyStorage.BLOCK`（对应 Forge 能力）；`canReceive=false`，无限 `extractEnergy` 但每面受速率约束。顺手验证现有 `TransportNode` 能否扫描到并搬运这个 FE 源。
- 1 格充电槽只接受不属 `BlockItem` 且带能量接收能力的物品，放入即满。自动充电只认放置者 UUID；只在其区块加载时运行，离线不充，跨维度可以充，默认关闭。
- **int 显示口径**：普通 FE 接口只返回 int，不再承诺 4.6P。对外 `getEnergyStored()` 和 `getMaxEnergyStored()` 返回 `Integer.MAX_VALUE`，`extractEnergy` 每次最多接收 int 量并按请求返回（实际不耗竭）；本机 GUI 显示 ∞。不得把“读数是 int 上限”实现成每 tick 或每次抽取真的减少该数值。
- 治理采用 AND：`ServerGovernance.isInfiniteAllowed()` 的现有门槛全部保留，再与本机开关做 AND。实现要记录可复现的权限矩阵：全局开/关 × 机器开关 × 维度限制 × OP 限制 × 专用服务器开关。
- **验收**：每面速率、默认值、int 上限、面开关、红石模式、脉冲、比较器、满接收方退避；长率组合不溢出；机器自身的 I/O 与旧发生器回归；运输节点能拉取；自动充电跨维/离线/默认关；存档重载；无接收方时零异常日志。

### P5 — B2：极速熔炉

- 新方块/BE/菜单/屏幕/物品。无燃料，四类烹饪配方，优先级 `blasting > smoking > campfire_cooking > smelting`；同类配方按最短烹饪时间→经验高→配方 ID 字典序。配方类型解析用各版本自己的 RecipeManager，不硬编码模组配方类。
- 缓存：服务端资源重载/数据包重载后重建“输入物品键→候选配方”索引。输入键必须包含完整物品组件/NBT 差异，不能只用物品 ID，也不能把附魔不同的东西合并。
- 批量结算按种类取整批；用 long 计算中间值，输出计数按种类以 int 封顶。每份独立随机的副产物在批量时用等价的批量分布（如二项分布）抽样，不能逐份循环，也不能换成期望值抹平随机。
- 输入/输出动态列表，同类可到 `Integer.MAX_VALUE`；外部插入仅进输入、抽取仅读输出，机器主动输出只推成品。输入物品没有合法配方时拒收；输出满只停对应配方；暂停时不能吞掉原料；剩余物（桶等）和多种产物按配方返回。
- XP 保存在机器里并可一键取给打开界面的玩家；取整溢出的边界要说明。提示方块所有者“堵塞”用放置者 UUID，加短时间节流，不能每 tick 刷屏。
- UI：上下两栏动态行，单个/整组/全部取出按钮。动态列表可能非常大，不能每次全量同步所有条目；首版至少按页/可见窗口同步，服务端结算后再增量更新库存快照。
- **验收**：4 类配方各至少 2 例、模组注册在四类中的配方；同输入多配方优先级；大数量（1、INT_MAX、超界）不溢出、不复制、不吞；概率副产物在大数量下与独立模型统计一致；输出满只停对应配方；外部自动化方向；重载；两版结果一致。

### P6 — B4：超级药物调配台

B4 是机制最多、最容易返工的一块；在 P6 开始前再次确认基线中由整理方补的“落砧/流体+TNT/闪电”和形态精华配方、材料名。实现拆成四个可独立验收的子包：

1. **方块与升级链**：1、2、3 级是三种不同方块/物品，0 级取消、不改原版酿造台。1→2 的落砧检测（下落 >10 格、正上方、任意铁砧、铁砧被消耗、方块变 2 级）；2→3 的 TNT 路线（物品实体、无害流体、1 形态精华 + 1 火药 + 1 龙息、4 格内 1 颗点燃 TNT）和雷电路线（2 级方块被任意闪电直接命中）。保护目标物品不被有效仪式炸毁，失败不降级但材料不退。升级只由服务器判定，掉落物/镐破坏不能被利用成跳级。
2. **形态精华与酿造**：形态精华无序配方 `发酵蛛眼 + 火药 + 龙息 → 3`。三格虚拟无限水瓶位；一次操作消耗 1 份材料作用于全部水瓶；现有酿造配方兼容；无“强化材料不消耗”。酿造原料不改堆叠上限。
3. **药水数据层**：按版本做 Adapter——1.20.1 的 NBT 药剂字段和 `CustomPotionEffects`，1.21.1 的 `PotionContents`/数据组件。两瓶→一瓶、类型优先级、效果并集、重复普通效果时长相加/最高等级+1、即时效果仅等级+1。保留自定义药水/模组数据；没有额外人工上限，但算术前防整数溢出。
4. **形态转换与全局堆叠**：2 级解锁形态转换、3 级解锁任意混合；一次消耗 1 形态精华，整摞同种药水转成目标形态，效果/时长/数量/数据全保留。所有作为药水体系的物品（普通、喷溅、滞留、模组药水；不含箭）改成 128 堆叠，酿造原料不改。全局堆叠如果必须用 mixin，先只启用已验证的版本路径，并在无该模组时不影响原版。

- 未解锁功能的 GUI、配方、管道/自动化都必须拒绝。
- **验收**：逐条跑 1→2、2→3 的 TNT/两路径、异常距离/流体/材料、成功消耗和爆炸保护；三格水瓶无限、单材料全瓶生效；类型优先级、并集、重复合并、即时效果；整摞转换保留数据；全部药水 128 堆叠且酿造原料不变；拒绝自动化绕过；1.20.1/1.21.1 数据格式分别重载验证。
- **若 P0 发现全局堆叠无法在不破坏其他模组的前提下做到 128**：停止在 P6 上报，不能悄悄改成“只限本机器产物”。

### P7 — B3：超级无土栽培室

先做最小骨架并证明数据可拿，再逐个接适配器；不要一开始就写五套硬编码。

1. **适配器接口**：每个适配器提供一个已注册种子/树苗的匹配规则、成熟时间来源、产物表提供器、是否可虚拟持续收获。不可识别的物品一律拒收并提示；不靠猜标签。P0 确认战利品表读取方式；不能读表时用该适配器显式的数据表，并记录覆盖范围。
2. **机器核心**：每种种子一行独立生长、独立进度，种子一直留在槽中作为虚拟植株；产物按原版/模组战利品表概率。默认 2 倍速，倍率和插件加速共同控制生长时间。需要水、光照（主世界不刷敌对生物水平）和 FE；水/FE 按目标版本的 IF 水培床规则校准；催化剂通过插件。免耕地、土壤、群系、季节和 Crux。
3. **五类适配**：原版；Mystical Agriculture（等级/耕地/Crux 全跳过，普通资源种子掉 essences 与肥料精华）；Industrial Foregoing（只接受带有效录制数据的处理器，不配种子、不消耗、产物照记录）；Ars Nouveau 的法师花种子、四种至高木树苗及果实；Cobblemon 的球果/树果/相关作物，含自然生成和突变全部条目。两个截图里的所有种子/树苗都必须在验收清单中逐项打勾。
4. **机器插件**：先定最小接口和存档；插件至少能提供催化剂条件与生长倍率；2.4 要实现至少一套倍速升级来源（档位与数值由实现/配平阶段定）。没有插件时基础机器要正常工作；不能把插件变成隐藏硬依赖。
5. **UI/自动化**：左种子列表（每行图标、进度、产物状态）与右输出动态列表，可滚动；插入只进种子列表、抽取只读输出，机器不主动输出。未知物品拒绝。支持自动化管道抽成品，不抽源种子。
6. **验收**：五类适配逐项覆盖截图清单；1.21.1/1.20.1 各自原版/模组行为差异；MA 的 Crux 跳过；IF 的空白处理器不产出、已录制处理器单独产出且不消耗；果树/突变条目；水/光/FE 条件；插件开关与倍率；重载持久化；无任一可选模组不崩；多行种子同时生长、长时压测无 TPS/内存异常。

### P8 — 集成、回归与交付

- 两版 clean build；删除 `.gradle`/构建缓存不改变结果（只验证，不提交缓存）。
- 旧 2.3.5 功能回归：物品/流体发生器、配置复制器、运输节点（item/fluid/energy）、存储控制器、Loot Studio、ServerGovernance、奖励/权限、重载。
- 可选组合：完全无其它模组；仅 Curios；仅 Relics + Curios；AE2；MA；IF；Ars；Cobblemon；全部；逐个验证加载顺序与缺少依赖。
- 存档测试：新世界、重进、区块卸载/加载、玩家跨维度、服务器重启。旧 2.3.5 世界直接升级，新增注册项不改变旧数据。
- 性能：B1 六面同时最大速率；B2 int 上限输入输出；B3 多行种子与最多种类；观察 tick 时间、GC、日志；不接受“多线程改世界”的捷径。
- 输出验收记录（构建哈希、日志、截图/Minecraft 命令证据）和一份简短升级说明。未完成项标“未完成”，不能写成通过。

## 5. 测试与证据工具

- 现有两分支没有测试目录，所以 P0 要补最小测试方案。优先把纯计算抽出，不依赖 Minecraft：
  - A2 各等级目标判定与比较；
  - B2 配方优先级、批量除法与二项分布；
  - B4 药水合并、等级/时长合成、形态优先级；
  - B3 成熟时间倍率、产物表选路。
  如果加 JUnit 需要改 `build.gradle`，只添加测试依赖，不改运行依赖。
- 涉及世界事件的用游戏内/GameTest/调试命令验证；不把“编译通过”当验收。
- 每阶段写入 `docs/core/verification/2.4-<阶段>-验收记录.md`（真实记录，按项目既有 verification 做法）；未实际测的不要勾。
- 测试用可选模组 jar 只放本地/构建缓存，按项目准则不提交到公开仓库。

## 6. 需要重新确认的阻塞与建议

这些不是“再收集点子”，是实施前必须落纸的决定；在它们有结论前不写对应阶段的正式代码。

| ID | 影响 | 需要确认 |
|---|---|---|
| R1（已解决） | B1 | 2026-12-26 定为 AND：现有统一治理全部保留，再叠加本机开关；不做 OR 绕过。 |
| R2（已解决） | B1 | 2026-12-26 维护者接受 int：对外按 FE 的 int 上限（`Integer.MAX_VALUE`）显示，本机∞；不要求 AE 显示 4.6P，也不做自定义 long 能量存储通道。 |
| R3 | B4 | 确认整理方补充的方案：形态精华配方与用途、1→2 落砧、2→3 TNT/闪电两条路线和所有判定；以及全局药水 128 如果需 mixin，是否允许。 |
| R4 | B3 | 机器插件的具体物品/槽位/档位数；水、FE、光照数值；种子/树苗在槽中是单株还是整摞；B3 把哪些内容列为首版内置插件。 |
| R5 | A1 | 若 P0 发现某个指定模组在目标版本无法从事件层拦截，接受它的“不支持”声明还是改用版本专用 mixin？不能对用户宣称全拦截。 |

R4 的未定项不影响先写 B3 的机械核心和原版适配；R5 只影响对应模组兼容范围；R1、R2 已有结论，其余 R3–R5 继续在 P0 处理。

## 7. 要改的文件（预判，不在计划阶段修改）

- 注册：`block/ModBlocks.java`、`item/ModItems.java`、`block/entity/ModBlockEntities.java`、`menu/ModMenuTypes.java`、`creative/ModCreativeTabs.java`。
- 新增内容：`block/`、`block/entity/`、`menu/`、`client/screen/`、`item/`、`network/` 下按功能拆新类；可选模组适配放独立 `compat/` 包。
- 事件/payload 注册：`InfinityWhat.java`、`client/ModClientEvents.java`、`network/ModNetworking.java`。
- 数据生成：`datagen/ModRecipeProvider.java`、`ModBlockLootProvider.java`、`ModBlockStateProvider.java`、`ModBlockTagsProvider.java`、`ModDataGenerators.java`（如需要）。
- 配置：`config/InfinityWhatConfig.java`（只加新配置段/读取入口；不改旧键默认值）。治理规则若需调整，只改 `ServerGovernance` 的相关检查并补旧行为回归。
- 语言资源：`assets/infwhat/lang/en_us.json`、`zh_cn.json`。
- 版本各自独立写；1.20.1 用 NBT/Forge API，1.21.1 用组件/NeoForge API，不以“以后合并 common 模块”为由拖慢首轮。

## 8. 下一步

**维护者已批准按本计划开工。** 2026-12-26 已建立 `2.4/1.20.1-Forge`、`2.4/1.21.1-NeoForge` 工作树并完成两版基线构建。C1、A1、A2 初始实现已进入分支；继续做行为级验证、P0 其余 API spike，并逐阶段推进 P4–P8。
