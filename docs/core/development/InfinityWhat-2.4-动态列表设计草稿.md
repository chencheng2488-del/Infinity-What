# Infinity What 2.4 动态列表设计草稿（未实现）

> 用途：把 B2/B3 仍缺的“真动态输入/输出列表”从零散固定槽推进到可实现设计。以下是设计提案，不是已实现功能，也不能作为验收记录。

> 进度（round 196）：仅新增了两版相同的 `com.bandybus.infwhat.inventory.DynamicItemList` 独立存储类（完整物品/组件 key、按 key 合并到 `Integer.MAX_VALUE` 饱和、插入/抽取/快照/NBT 保存/`replaceAll` 的初始代码），两版编译通过；**还没有接入 B2/B3 的 BE、菜单、自动化或旧 NBT 迁移，也没有跑运行探针**。该类目前没有被任何机器使用。
>
> 进度（round 197）：1.21.1 开发服务器一次性 `TempDynamicListProbe`（`Done (4.497s)!`）验证 `DynamicItemList`：小麦10+小麦5合并后 size=2、小麦count=15；模拟插入小麦1后仍15；模拟提取4返回4且count仍15；NBT save/load 后 size=2、小麦15；实际提取15返回15、剩余size=1。探针/监听行和 run 已清理、重建成功。1.20.1 仍未跑该探针；该类仍未接入任何机器。
>
> 进度（round 198）：两版新增自动化视图 `DynamicItemHandlerView`（实现对应加载器的 `IItemHandler`）：`getSlots()` 动态取 list.size，可配置只抽取或限制插入 predicate，插入/抽取调用 DynamicItemList，真实变更时回调标脏，返回栈副本且 getSlotLimit 返回 int 上限。两版编译通过；仍未接到任何 BE/菜单，未跑探针。
>
> 进度（round 199）：确认 B2 现有 `InfFastFurnaceBlockEntity.getInventory()` 被菜单/迁移与多个旧探针直接当作 `ItemStackHandler` 使用，tick 与 `giveOutputs` 也按9+9固定索引读写；直接替换字段会同时影响菜单槽位、自动化和旧探针，因此应先完成菜单 `DynamicSlot` 适配与临时兼容层，再做 BE 替换，不能只改库存数组。尚未开始替换。
>
> 进度（round 200）：两版 `DynamicItemList` 增加 `replaceSlot(index,replacement)` 菜单写回辅助：删除目标条目后把非空 replacement 通过 `insert` 重新并入，从而保持“一键一条目”的 key 唯一约束（这一过程可能改变条目顺序，菜单需在变更后刷新当前页）。两版编译通过；仍无任何机器/菜单接入或该方法的运行探针。
>
> 进度（round 201）：两版新增 `DynamicListSlot extends Slot` 适配器：页大小9、页号由 `IntSupplier` 提供，`getItem/hasItem` 读动态列表并返回副本；输入槽按 predicate `mayPlace`、输出槽禁止放入；`getMaxStackSize` 为 int 上限；`set/remove` 通过 `replaceSlot`/`extract` 写回并回调 changed。两版编译通过；仍未挂入任何菜单，未做 GUI/网络验证。
>
> 进度（round 202）：核对 B2 菜单/同步接入细节：`InfFastFurnaceMenu` 目前直接创建 `SlotItemHandler` 并固定 `INPUT_SLOT`/`OUTPUT_SLOT` 槽索引，`quickMoveStack` 的移动范围也写死9槽；`giveOutputs` 必须从后往前按动态索引抽取，避免删除条目后索引前移。另 BE 不能沿用默认 `getUpdateTag` 把全部动态条目发客户端；接入前需补充只含元数据/可见窗口的同步或覆写 update tag，并保留旧 9+9 NBT 迁移测试。此轮未改代码。
>
> 进度（round 203）：B2 后端已经接入 `DynamicItemList`/`DynamicItemHandlerView`/`DynamicListSlot`（两版 `bc067f0a`/`482add14`），并做了1.21.1 `TempB2DynamicListProbe`：12种可烧炼物品一次 tick 后输入12→0、输出12种。现在只缺菜单分页/页码同步（当前页固定0，第10种起只能自动化访问）、`quickMoveStack`分页、旧NBT运行探针及客户端验证；旧固定9+9的 B2 文档/探针结论已被这次替换改变，详见 `2.4-B2-中间记录.md`。B3 尚未接入动态层。
>
> 进度（round 204）：B2 菜单分页已接入（两版 `d5c8119d`/`467755b5`）：ContainerData 5项、DynamicListSlot 页 supplier、C2S 分页包、屏幕 `<`/`>` 与页码文字；1.21.1 开发服务器 `TempB2PageProbe` 验证12种时页数2、切页后槽45从 wheat 变 apple、越界页钳制到1。探针已清理。仍缺 quickMove 跨页、旧NBT运行探针、动态版 giveOutputs 重测和真实客户端/网络/1.20.1运行；B3 尚未接入。
>
> 进度（round 205）：两版 `quickMoveStack` 对玩家背包→输入槽的 shift-click 在服务端改为直接调用 `isValidInput` + `inputs.insert`，支持跨页新种类（`aa27e1a1`/`26f6783c`）；客户端仍用页面槽预测。两版编译通过，未跑 shift-click 探针。
>
> 进度（round 206）：1.21.1 `TempB2LegacyProbe` 验证旧 `Input0/Output0` NBT 回退迁移（BEEF×2、COOKED_BEEF×5、XP3.5 保留），并向动态 outputs 加 CARROT×3 后 `giveOutputs(mode2)` 总共移出8个且 outputs 空；探针已清理。1.20.1 未跑；旧格式无数字别名/其它索引与真实存档重开仍未测。
>
> 进度（round 207）：两版新增 B3 动态种子行存储 `DynamicSeedRows`（每行 Hold 完整种子栈+独立 progress；同 key 合并到 int 上限、插入/抽取/替换/清除、按行读写 progress、NBT Rows 保存读取）。两版编译通过；尚未接入 B3 BE/菜单/自动化，也未跑该存储类的探针。
>
> 进度（round 208）：B3 已接入动态 `DynamicSeedRows`/`DynamicItemList`/`DynamicSeedSlot`、分页菜单/C2S 包/屏幕按钮（两版 `e503d74d`/`aa179df9`）。1.21.1 `TempB3DynamicProbe`：11种原版种子一次 tick 后 seedsSize=11、outputTypes=13、automationSlots=25、progressSum=0。修了 B2/B3 自动化输入视图：输入视图 `getSlots()=list.size()+1` 供 append 槽，且输入视图不再可抽取；B3 自动化槽按 seedCount+1+outputCount 动态偏移。仍缺旧NBT迁移/客户端/1.20.1运行与模组种子机器内实测；B2/B3 的动态列表基础实现已齐，下一步验证/修复边界。
>
> 进度（round 209）：1.21.1 `TempB3LegacyProbe` 验证旧 `Seed0/Progress0`、`Seed1/Progress1`、`Output0/Output5`、Energy/Water 迁移：seedsSize=2、p0=5/p1=7、outputsSize=2、o0=4/o1=6、energy123/water456。探针已清理。1.20.1 未跑，别名/重复合并/存档重开/真实客户端与网络仍未测。
>
> 进度（round 212）：修正 `DynamicItemList.replaceSlot` 与 `DynamicSeedRows.replaceSlot`：替换可见槽时若 replacement 是同一 key 或未出现在其它条目的新 key，就在原 index 原位替换，不再删除后 append 导致行移动/订单重排；若 replacement 与其它条目同 key 才移出并合并到已有条目（B3 保存另一行 progress，新 key 行 progress 归零）。两版 `8fffa840`/`a64d82b8`，只编译，无新探针。
>
> 进度（round 215）：`DynamicItemHandlerView.isItemValid` 增加 `slot>=0 && slot<getSlots()` 范围检查，避免对越界槽（外部模组/管道误传索引）仍返回 true；两版 `7d295349`/`9a79a5db`，只编译，无新探针。
>
> 进度（round 218）：发现并修复 B3 收获时 `sendBlockUpdated` 与 metadata-only `getUpdateTag` 的冲突：块更新会让客户端清空本地动态列表（种子栈又没变，菜单可能不会重发），已移除 B3 tick 的块更新广播；两版 `85b2188c`/`9e8f9f7f`，只编译。真实客户端菜单同步仍未验证。

## 现状与问题

- B2 极速熔炉、B3 无土栽培室的内部库存目前都是固定槽 `ItemStackHandler`（B2 为9输入+9输出；B3 为9行种子+9输出）。单槽已支持到 `Integer.MAX_VALUE`，但最多只能容纳固定数量的“种类”。
- 计划要求按种类无限/动态列出输入和输出，并且 UI 不能一次全量同步所有条目，至少按页/可见窗口同步。继续加固定槽只能扩大常量，不是真正解。

## 建议的通用存储层

新增一个仅服务端逻辑的 `DynamicItemList`（放在每个版本相同的 common 包；不继承 `ItemStackHandler`）：

```text
entry: ItemStack template(count=1 semantics in key) + int count
key: item + data components/NBT（必须按完整差异区分，不可只用物品 ID）
```

- `insert(ItemStack, simulate)`：扫描同 key 条目累加（到 `Integer.MAX_VALUE` 饱和），找不到且有余量时 append 新条目；无容量上限（仅内存/存档实际限制）。
- `extract(index, amount, simulate)`：按入口返回最多 amount 的栈副本，count 低于等于0时移除条目；所有数量运算用 int 检查/上限，避免溢出和复制。
- `entries()` 返回不可变视图供 tick/自动化/快照读取；变更只通过上述方法或 `replaceEntry`.
- NBT：存 `Items` 列表（条目含完整 `ItemStack` 保存 + 计数）；读取时跳过空/重复 key 合并。新字段可带 `Version=2`；旧 `Input0..8`/`Output0..8` 或 B3 `Seed0..8`/`Progress0..8` 在 BE load 时迁移到新列表并继续兼容。

## B2 接入

- BE 改持 `DynamicItemList inputs`, `DynamicItemList outputs`；删除 18 个固定槽作为权威存储。
- tick：遍历输入条目，按当前 `CookingRecipeResolver` 选优先级最高的合法配方；输出先在副本上 `tryAddOutputs`（支持主产物、剩余物、未来概率/多产物），成功才扣输入、加 XP；`opsPerTick` 仍限制每 tick 处理次数。输出满时只跳过对应候选，找其他可放下的候选。
- 自动化 view：顶部暴露 inputs 的动态 `getSlots()/getStackInSlot/insertItem`；底部暴露 outputs 的动态 view，只允许抽取（`insertItem` 返回原栈），`getSlotLimit` int 上限。外部调用者不能通过槽索引触碰删除后的条目对象，返回副本。
- 保存/读取：新动态列表 NBT；旧 9+9 槽读入合并成同 key 条目；保存端不再固定 `Output0..8`（若需要也可为旧版导出只读镜像，但会复杂，第一版不导出）。
- 屏幕：沿用现有9行可见窗口，增加上一页/下一页按钮和 `第 x/y 页`；取出按钮仍作用于当前页可见输出。页不是库存真相，只影响菜单槽映射。

## B3 接入

- BE 改持 `List<SeedRow>`（`ItemStack seed` 保存完整组件、`int progress`）和 `DynamicItemList outputs`；不再有固定9个种子槽/9输出槽。
- tick 遍历所有行（按顺序或最久等待优先可后续调）；每行独立计算适配器、倍率、FE/水门槛；成熟时先对 outputs 副本模拟加入掉落，全部放下才提交并清进度；如实在需要限制单 tick 行数，可加配置但默认应为全部可见/全部行。
- 自动化：种子输入 view 映射 `SeedRow.seed` 动态条目，插入逻辑按完整 key 合并/追加行；输出 view 只读，按 key 合并 int 上限；源种子不被抽取。
- 保存/读取：`SeedRows` 带完整栈+progress；读旧 `Seed0..8`/`Progress0..8` 和更旧 `Seed`/`Progress` 时转为动态行（含旧行为：未知/非法种子可在 load 后跳过或保留为无效行）。
- 屏幕：种子/输出仍各用9格可见窗口，分别分页；升级槽仍单槽独立；进度显示按当前悬停行从服务器同步的可见窗口数据取。

## 菜单/网络

- 菜单只对当前页的9个索引创建自定义 `DynamicSlot`（`getItem`/`remove`/`set` 委托给服务端列表）；玩家背包槽索引保持不变。
- 每侧维护 `page`（菜单实例状态）与服务端计算的 `pageCount`。C2S：`DynamicListPagePayload(side,page)`；S2C 可以依赖 `AbstractContainerMenu.broadcastChanges` 重发9个可见槽，或新增 `DynamicListSnapshotPayload(side,page,entries,counts)` 做显式可见窗口同步。不能把全部条目一次发送。
- 页码变更需验证范围并只更新服务端菜单的 page，不把 page 当玩家数据；关闭重开回到第0页可以接受。若服务端列表因插入/删除变短，客户端 page 要在快照里钳制。

## 概率副产物/多产物（设计前提）

- 现在 `CookingRecipeResolver.Match` 已有主产物 + `getRemainingItems` 的确定性剩余物。概率副产物必须先确定它来自哪个版本/哪个配方类型的数据字段或扩展 API；在没有 baseline 规则前不应硬编码猜测。
- 若后续确认来源，建议每次结算按“输入份数 n × 每份产出概率 p”做一次 `Binomial(n,p)` 采样（使用该版本 `RandomSource`），结果叠加主产物/剩余物通过同一原子输出副本提交；不能逐份循环随机，也不能用 `n*p` 期望值替代整数随机产量。`n` 到 int 上限时用 long/二项分布安全实现，并测试整数边界。

## 实施顺序与验收要点

1. 先写纯 `DynamicItemList` 并用两版 javac 编译（先不替换现有槽），补 insert/extract/合并/NBT 序列化边界。
2. B2 替换权威库存 + 自动化 view；旧 9+9 NBT 迁移；现有 9 槽菜单槽位做临时适配或接自定义 DynamicSlot。
3. B3 替换种子行+输出；旧 NBT 迁移。
4. 菜单分页 C2S/S2C 与屏幕按钮；只同步可见页。
5. 大数量/多类型/超界、同 key 合并、输出满只停对应候选、自动化边界、旧/新 NBT、真实菜单网络/存档重开逐项验收；未完成项写清楚。

## 不该做什么

- 不要把 `ItemStackHandler` 的槽数量不断调大冒充动态列表。
- 不要把全部条目用同步包广播给客户端，也不要把客户端 page 作为库存真相。
- 不要用 `getRemainingItems` 冒充独立概率副产物，也不要用期望值抹平随机分布。
