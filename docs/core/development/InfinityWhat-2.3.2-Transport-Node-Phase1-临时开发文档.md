# Infinity What 2.3.2 Transport Node — Phase 1 临时开发文档

> **状态：临时文档（TEMP）**
>
> 本文只服务于 **2.3.2 Transport Node Phase 1（物品点对点 MVP）** 的开发。
>
> **开发、验收、发布完成后，本文必须报废并删除。**
>
> 删除前需要把仍然有效的结论折叠进：
> - `docs/core/release/` 的发布说明
> - `docs/INDEX.md` 的版本线状态
> - 必要时补进 `CHANGELOG`
>
> 本文不是长期设计文档，不进入 `docs/INDEX.md` 的正式文档索引。
>
> 删除条件见文末「文档生命周期」。

---

## 1. 阶段目标

Phase 1 只做一件事：

```text
两个 Transport Node 绑定
→ 把发送端相邻容器里的物品
→ 单向搬到接收端相邻容器
```

不做流体、不做 FE、不做范围扫描、不做多端点、不做 AE/KubeJS。

### 1.1 必须完成

- [ ] `transport_node` 方块与 BlockEntity
- [ ] `transport_node_linker` 绑定工具
- [ ] 两节点绑定 / 解绑 / 距离校验
- [ ] 物品 capability 探测（`IItemHandler`）
- [ ] 定时单向搬运，失败不吞物品
- [ ] 过滤白名单
- [ ] 基础 GUI（状态、开关、过滤）
- [ ] 服务端权限与审计
- [ ] 1.20.1 Forge 实机验收
- [ ] NeoForge 1.20.1 回移
- [ ] 1.16.5 子集回移（可后置到 Phase 1.5）

### 1.2 明确不做

- 流体 / FE
- 跨维度
- 多方网络 / 多端点
- 范围扫描
- 每方块过滤
- AE2 / Mekanism / Botania 适配
- KubeJS
- 区块加载
- 自动合成 / 自动排序

---

## 2. 玩家流程

### 2.1 绑定

```text
1. 放置两个 Transport Node
2. 手持 Node Linker
3. 右键第一个节点：记录 A
4. 右键第二个节点：尝试绑定 A ↔ B
5. 成功：两个节点状态变为 Linked
6. 失败：超出距离 / 不同维度 / 已被占用 / 目标不是节点
```

绑定规则：

```text
同一维度
距离 <= 32 格（配置项可调）
一个节点只能有一个链接
绑定是双向的
潜行 + 右键节点：解绑
```

### 2.2 传输

```text
发送节点：从相邻 IItemHandler 提取
接收节点：向相邻 IItemHandler 插入
每 10 tick 执行一次
单向：A → B
```

方向：

```text
Phase 1 固定为“先绑定的 A 为发送端，后绑定的 B 为接收端”
GUI 可交换方向
```

### 2.3 打开 GUI

```text
空手右键节点 → 打开 GUI
手持 Linker 右键 → 只处理绑定，不打开 GUI
```

GUI 内容：

```text
状态：未绑定 / 已连接 / 超出范围 / 目标丢失 / 已禁用
距离：当前距离 / 最大距离
通道：ITEM 开关（Phase 1 只有这一个）
方向：A → B / B → A
过滤：9 个幽灵槽，只记录物品 ID，不消耗物品
按钮：保存 / 解绑
```

---

## 3. 方块与物品

### 3.1 Block

```text
registry id: infwhat:transport_node
硬度：3.0
抗性：6.0
需要正确工具：镐
掉落：保留 BlockEntity 数据
```

外观：

```text
Phase 1 先用简单模型
  - 底座：深色金属
  - 顶部：蓝色端点
  - 绑定后：端点变为绿色
  - 未绑定：灰色
```

模型/贴图可后置，先用占位贴图跑通逻辑。

### 3.2 Linker

```text
registry id: infwhat:transport_node_linker
堆叠：1
右键节点：绑定
潜行 + 右键节点：解绑
右键空气：清除本地选择
```

提示：

```text
选择 A 后 actionbar：已选择 A，右键另一个节点绑定
绑定成功：A ↔ B，距离 N
失败：超距 / 跨维度 / 已占用
```

---

## 4. 数据模型

### 4.1 BlockEntity NBT

```text
Owner        UUID
LinkPos      BlockPos（可选）
LinkDim      ResourceLocation（可选）
LinkId       UUID（绑定对唯一 ID）
Direction    SEND / RECEIVE
ItemEnabled  boolean
Filter       List<String>（物品 registry id）
```

约束：

```text
LinkPos 与 LinkDim 必须同时存在
LinkId 两边一致
目标 BlockEntity 必须是 TransportNodeBlockEntity
目标 LinkId 必须回指自己
```

### 4.2 绑定数据

不引入全局网络。绑定只存在两个 BlockEntity 的 NBT 中，靠 `LinkId` 互相校验。

原因：

```text
Phase 1 是点对点
不需要 SavedData
减少服务器重启后的恢复复杂度
```

---

## 5. 传输算法

### 5.1 触发

```text
每 10 tick 执行一次
仅发送端 tick
仅当：
  - 已绑定
  - 同维度
  - 距离 <= maxDistance
  - ItemEnabled
  - 两端 BlockEntity 都加载
```

### 5.2 端点探测

发送端：

```text
扫描六个相邻方块
找 IItemHandler capability
```

接收端：

```text
扫描六个相邻方块
找 IItemHandler capability
```

Phase 1 不做缓存；每 10 tick 扫一次，最多 6 个邻居，开销可接受。

### 5.3 搬运

```text
1. 遍历发送端所有相邻 handler 的槽位
2. 跳过空槽
3. 用 filter 判断是否允许
4. 模拟提取 1..batch 个
5. 实际提取
6. 向接收端 handler 插入
7. 插入不进去的剩余物品放回原槽位
8. 每 tick 总搬运量受 maxItemsPerTransfer 限制
```

关键：

```text
禁止先插入再提取
禁止在插入失败时丢弃剩余
禁止复制物品
```

### 5.4 数量

```text
batch = min(8, 配置 maxItemsPerTransfer)
每 10 tick 最多搬 batch 个
```

Phase 1 先固定 8，配置后置。

---

## 6. 过滤

Phase 1 只做物品白名单：

```text
Filter 为空 → 允许所有物品
Filter 非空 → 只允许列表中的 registry id
```

GUI：

```text
9 个幽灵槽
放入物品只记录 ID，不消耗
再次点击清除
```

服务端只信任 `List<String>`，不信任客户端槽位内容。

---

## 7. GUI 与网络

### 7.1 Menu

```text
TransportNodeMenu
  0..8   幽灵过滤槽（客户端交互）
  9..    玩家背包
```

幽灵槽：

```text
不实现真正的 Container 存储
客户端点击时只保存 ItemStack 的 registry id
保存时通过 packet 发送 List<String>
```

### 7.2 Packet

```text
C2S TransportNodeConfigPacket
  BlockPos pos
  boolean itemEnabled
  int direction
  List<String> filter
```

服务端校验：

```text
玩家在 8 格内
节点存在
玩家是 owner 或 OP
List 长度 <= 9
每个 id 是合法 ResourceLocation
```

### 7.3 审计

```text
绑定 / 解绑 / 修改配置
写入 AuditLog
```

Phase 1 不写每次传输，避免刷日志。

---

## 8. 权限与治理

复用现有 Servers 基础：

```text
requireOp
ServerGovernance.canUse
AuditLog
```

Phase 1 规则：

```text
绑定：owner 或 OP
改配置：owner 或 OP
破坏：owner 或 OP（或正常方块保护）
跨维度：禁止
超距：停止传输，不自动解绑
```

不新增全局速率配置；Phase 1 用固定 batch。

---

## 9. 失败模式

| 情况 | 行为 |
|---|---|
| 目标未加载 | 停止，状态 Target Lost |
| 目标被拆 | 停止，状态 Target Lost，可保留链接等待恢复 |
| 超距 | 停止，状态 Out of Range，不自动解绑 |
| 接收端满 | 本次不搬，剩余放回 |
| 发送端空 | 空操作，不写日志 |
| 过滤全禁 | 空操作 |
| 节点被拆 | 对方链接清空，避免悬挂 |
| 区块卸载 | 不传输，不加载区块 |

---

## 10. 文件计划（1.20.1 Forge）

```text
src/main/java/com/bandybus/infwhat/
  block/TransportNodeBlock.java
  block/entity/TransportNodeBlockEntity.java
  item/TransportNodeLinkerItem.java
  menu/TransportNodeMenu.java
  client/screen/TransportNodeScreen.java
  network/TransportNodeConfigPacket.java
  registry/ModBlocks.java（已有则追加）
  registry/ModBlockEntities.java（已有则追加）
  registry/ModItems.java（已有则追加）
```

资源：

```text
assets/infwhat/blockstates/transport_node.json
assets/infwhat/models/block/transport_node.json
assets/infwhat/models/item/transport_node.json
assets/infwhat/models/item/transport_node_linker.json
assets/infwhat/textures/block/transport_node.png
assets/infwhat/textures/item/transport_node_linker.png
assets/infwhat/lang/en_us.json
assets/infwhat/lang/zh_cn.json
```

Phase 1 允许占位贴图。

---

## 11. 验收清单

### 功能

- [ ] 两个节点可绑定
- [ ] 超出 32 格无法绑定
- [ ] 不同维度无法绑定
- [ ] 已绑定节点不能被第三个节点抢占
- [ ] 潜行右键可解绑
- [ ] 箱子 A → 箱子 B 稳定搬运
- [ ] 接收端满时物品不丢失
- [ ] 过滤白名单生效
- [ ] 交换方向生效
- [ ] 关闭 ITEM 通道后停止
- [ ] 拆掉一端，另一端状态变为 Target Lost
- [ ] 重启服务器后链接仍在
- [ ] 非 owner 非 OP 不能改配置

### 稳定性

- [ ] 1000 tick 连续搬运无复制/丢失
- [ ] 接收端反复满/空不崩
- [ ] 区块卸载不加载区块
- [ ] 无每 tick 全量扫描
- [ ] 日志无刷屏

### 兼容

- [ ] 原版箱子
- [ ] 原版漏斗/投掷器
- [ ] 至少一个模组容器（Iron Chests / Mekanism 等）

---

## 12. 实施顺序

```text
1. Block + BlockEntity + 注册 + 占位资源
2. Linker + 绑定/解绑 + 距离/维度校验
3. capability 探测 + 发送/接收
4. 过滤 + NBT
5. GUI + 配置 packet
6. 权限 + 审计
7. 实机验收
8. NeoForge 回移
9. 1.16.5 子集回移
10. 发布 2.3.2
```

---

## 13. 文档生命周期

本文是**一次性开发文档**。

### 开发完成后的处理

```text
1. 把最终行为写进 2.3.2 发布说明
2. 把版本线状态写进 docs/INDEX.md
3. 把仍需长期保留的接口约定移入正式设计文档（如需要）
4. 删除本文件
5. 检查仓库内没有文档链接指向本文件
```

### 删除条件

以下全部满足后删除：

- [ ] Phase 1 已合并
- [ ] 1.20.1 Forge 实机验收通过
- [ ] NeoForge 回移通过
- [ ] 1.16.5 子集回移完成或明确移出 2.3.2
- [ ] 2.3.2 已发布
- [ ] 发布说明和 INDEX 已更新
- [ ] 没有其他文档引用本文件

> **不要**把本文改写成长期文档后保留。
> 需要长期保留的内容，先折叠进发布说明/INDEX/正式设计文档，再删除本文。
