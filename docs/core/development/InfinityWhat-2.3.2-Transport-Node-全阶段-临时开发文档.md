# Infinity What 2.3.2 Transport Node — 全阶段临时开发文档

> **状态：临时文档（TEMP）**
>
> 本文覆盖 2.3.2 Transport Node 的 **Phase 0–5 全阶段**，不是只写 Phase 1。
>
> **2.3.2 全部阶段开发、验收、发布完成后，本文必须报废并删除。**
>
> 删除前把仍然有效的内容折叠进：
> - `docs/core/release/` 的 2.3.2 发布说明
> - `docs/INDEX.md` 的版本线状态
> - 必要时补 `CHANGELOG`
>
> 本文不进入正式文档索引，不作为长期设计文档保留。
>
> **玩家行为以同目录的《Transport Node 行为规格（临时）》为准；两者冲突时优先行为规格。**
>
> 删除条件见文末「文档生命周期」。

---

## 0. 全阶段总览

Transport Node 的目标不是复制 SFM，而是做一个**轻量、点对点、能力驱动**的无线传输节点。

```text
Phase 0  骨架与能力探测
Phase 1  物品点对点 MVP
Phase 2  流体 + FE 通道
Phase 3  范围扫描 + 每方块过滤
Phase 4  非标准资源适配
Phase 5  三端回移与发布
```

每个阶段都可以独立验收，但 **2.3.2 整体发布**要求 Phase 0–3 完成；Phase 4 可选，Phase 5 必须完成。

| 阶段 | 内容 | 是否必须 | 可独立发布 |
|---|---|---|---|
| Phase 0 | 方块/实体/绑定/能力探测 | 是 | 否 |
| Phase 1 | ITEM 点对点 | 是 | 可作为内部 MVP |
| Phase 2 | FLUID / FE | 是 | 否 |
| Phase 3 | 范围扫描 / 每方块过滤 | 是 | 否 |
| Phase 4 | Mekanism/Botania/AE2/KubeJS 适配 | 可选 | 可独立加 |
| Phase 5 | 1.16.5 回移、文档、发布 | 是 | 是 |

---

## 1. 与 SFM 的关系

相同点：

```text
都通过 capability 读取其他 Mod 的库存
都区分 ITEM / FLUID / ENERGY 等资源类型
都需要处理端点发现、过滤、速率、失败回滚
```

不同点：

```text
SFM：可编程网络、多端点、规则语言、资源抽象
Transport Node：固定点对点、固定通道、固定过滤
```

Transport Node 只学 SFM 的**能力抽象**，不学它的可编程规则。

---

## 2. 核心架构

### 2.1 节点对

```text
Transport Node A  ←→  Transport Node B
```

- 同一维度
- 一个节点只能有一个链接
- 距离 <= maxDistance
- 链接是双向的
- 不跨维度
- 不加载区块

### 2.2 端点

每个节点不自己存资源，只作为“无线管道”：

```text
发送端：从相邻方块的 capability 提取
接收端：向相邻方块的 capability 插入
```

Phase 1–3 扫描六个相邻方块；Phase 3 可改为范围扫描。

### 2.3 通道

```text
ITEM
FLUID
ENERGY
```

三个通道独立开关、独立过滤、独立速率。

Phase 1 只有 ITEM；Phase 2 加 FLUID/ENERGY；Phase 3 加范围/方块过滤。

### 2.4 资源抽象

Phase 1 直接使用 `IItemHandler`；Phase 2 起引入统一包装，避免三套传输代码分叉：

```text
TransportResourceType
  ITEM
  FLUID
  ENERGY
  CHEMICAL（Phase 4）
  MANA（Phase 4）

TransportEndpoint
  canExtract / canInsert
  extract / insert
  rollback / remaining
```

原则：

```text
标准 capability 优先
非标准资源用 adapter
不能让核心依赖具体 Mod
```

### 2.5 标准 capability

```text
Forge/NeoForge 1.20.1:
  IItemHandler
  IFluidHandler
  IEnergyStorage

Mekanism 等非标准:
  adapter 层处理
```

### 2.6 Topolib spike 结论（2026-12-11）

已验证 Topolib `1.0.2-fix`：

```text
编译：JitPack 依赖 + TopolibApi 引用通过
运行：Forge 1.20.1 dev server 与 Infinity What 同时加载
版本：Forge 显示 1.0.2，不再是 0.0NONE
无线：单 TX + 单 RX 能完成搬运
```

关键结论：

```text
Topolib 的无线是“网络缓冲 + TX/RX 成员”，不是天然点对点。
同一网络放两个 RX：
  第一个 RX 会拿走整份资源，第二个 RX 拿不到。
  这不是公平分流，是网络级共享。
```

因此 Transport Node 的配对约束必须自己加：

```text
一个网络只允许：
  1 个 TX
  1 个 RX
  1 条 TX -> RX 链接

第三个节点尝试接入同一网络时拒绝
或者直接拒绝同一网络出现第二个 TX/RX
```

实现上改为：

```text
Topolib 负责：
  配对/网络身份
  链接器基础
  持久化
  事件/诊断

Infinity What 自己负责：
  逐方块状态（行为规格）
  逐方块 endpoint 收集/分发
  配对守卫（1 TX + 1 RX）
  范围扫描
  彩虹框
  多级 GUI
```

**注意**：行为规格要求“一个节点同时对 A 输入、对 B 输出”，
这无法直接映射成 Topolib 的单一 TX/RX 角色。
因此 Topolib 的 settlement 只能作为参考/底层，最终传输层需要
Infinity What 的逐方块 endpoint 实现。

依赖坐标：

```groovy
implementation 'com.github.chencheng2488-del.Bandybus-Topolib:topolib-forge-1.20.1:v1.0.2-fix'
```

---

## 3. Phase 0：骨架与能力探测

### 目标

两个节点能放置、绑定、保存状态、探测相邻 capability，但不搬运。

### 内容

- [ ] `transport_node` 方块
- [ ] `transport_node_linker` 物品
- [ ] BlockEntity + NBT
- [ ] 绑定 / 解绑 / 距离 / 维度校验
- [ ] 六面 capability 探测
- [ ] 状态显示：未绑定 / 已连接 / 超距 / 目标丢失
- [ ] 占位模型/贴图
- [ ] 服务端权限与审计

### 数据

```text
Owner
LinkPos
LinkDim
LinkId
Direction
ItemEnabled / FluidEnabled / EnergyEnabled
FilterItem / FilterFluid / FilterEnergy
```

Phase 0 只实现 Item 字段占位。

### 验收

```text
放置两个节点
Linker 绑定成功
超距/跨维度失败
重启后链接仍在
拆一端，另一端变 Target Lost
```

---

## 4. Phase 1：物品点对点 MVP

### 目标

箱子 A → 箱子 B 稳定搬运物品，不复制、不吞。

### 内容

- [ ] 发送端扫描 `IItemHandler`
- [ ] 接收端扫描 `IItemHandler`
- [ ] 每 10 tick 搬运
- [ ] batch 上限 8
- [ ] 9 槽白名单过滤
- [ ] 方向交换
- [ ] GUI：状态/开关/方向/过滤
- [ ] C2S 配置 packet
- [ ] 失败回滚
- [ ] 审计绑定/解绑/配置

### 传输算法

```text
1. 遍历发送端所有 handler 槽位
2. 跳过空槽
3. filter 判断
4. 模拟提取 1..batch
5. 实际提取
6. 向接收端插入
7. 剩余放回原槽位
8. 总搬运量不超过 batch
```

禁止：

```text
先插入后提取
插入失败丢弃剩余
复制物品
```

### 验收

- [ ] 1000 tick 无复制/丢失
- [ ] 接收端满不丢
- [ ] 过滤生效
- [ ] 关闭通道停止
- [ ] 拆一端停止
- [ ] 非 owner 非 OP 不能改配置

---

## 5. Phase 2：流体 + FE

### 目标

三个通道独立工作，互不干扰。

### 内容

- [ ] `IFluidHandler` 提取/插入
- [ ] `IEnergyStorage` 提取/插入
- [ ] FLUID / ENERGY 独立开关
- [ ] 独立过滤
- [ ] 独立 batch/速率
- [ ] GUI 三个通道页签或分区
- [ ] 传输统计（可选）

### 资源规则

```text
ITEM   ：按物品 ID
FLUID  ：按 FluidStack / tag
ENERGY ：按 FE，不支持过滤列表，只有开关/速率
```

### 验收

- [ ] 物品/流体/能量可单独启停
- [ ] 同时传输不串资源
- [ ] 流体不满载时不复制
- [ ] 能量不超接收端容量
- [ ] 接收端满时回滚

---

## 6. Phase 3：范围扫描 + 每方块过滤

### 目标

不再只连相邻方块，而是扫描节点周围区域，按方块类型筛选端点。

### 内容

- [ ] 范围参数 `scanRadius`（默认 8，最大 16）
- [ ] 周期扫描，不是每 tick 全量
- [ ] 端点缓存
- [ ] 缓存失效：方块变化/区块卸载
- [ ] 每方块包含/排除列表
- [ ] 按方块 registry id 过滤
- [ ] 大范围性能上限
- [ ] GUI 范围/方块过滤

### 性能要求

```text
扫描周期 >= 20 tick
缓存命中时不遍历世界
单节点单次扫描方块数有上限
区块卸载时清理缓存
```

### 验收

- [ ] 范围内只连指定方块
- [ ] 方块被拆后缓存失效
- [ ] 区块卸载不加载世界
- [ ] 100 个端点场景无明显卡顿
- [ ] 空闲时不做全量扫描

---

## 7. Phase 4：非标准资源适配（可选）

### 目标

支持不走标准 capability 的资源，但不污染核心。

### 适配顺序

```text
1. Mekanism 化学品
2. Botania 魔力
3. AE2（可选）
4. KubeJS（可选脚本接口）
```

### 原则

```text
adapter 放在独立包
核心只认 TransportResourceType
没有对应 Mod 时类不加载
不能用反射硬接私有字段
```

### 验收

- [ ] 未安装目标 Mod 时正常启动
- [ ] 安装后可识别对应资源
- [ ] 不影响 ITEM/FLUID/ENERGY
- [ ] 适配器失败只禁用该资源，不崩服

---

## 8. Phase 5：回移与发布

### 顺序

```text
1.20.1 Forge 参考端
→ NeoForge 1.20.1
→ Forge 1.16.5
```

### 1.16.5 子集

1.16.5 优先回移：

```text
ITEM + FLUID + ENERGY
绑定/距离/过滤
基础 GUI
```

范围扫描/适配器可后置，但必须在发布说明中写清。

### 发布前

- [ ] Phase 0–3 验收
- [ ] 三端构建
- [ ] 服务端治理/审计
- [ ] 文档：发布说明、INDEX
- [ ] 删除本文

---

## 9. 数据与网络

### 9.1 NBT

```text
Owner
LinkPos / LinkDim / LinkId
Direction
Enabled channels
Filters
ScanRadius（Phase 3）
BlockFilter（Phase 3）
```

### 9.2 Packet

```text
C2S TransportNodeConfigPacket
  pos
  itemEnabled / fluidEnabled / energyEnabled
  direction
  itemFilter
  fluidFilter
  scanRadius
  blockFilter
```

服务端校验：

```text
玩家距离 <= 8
节点存在
owner 或 OP
列表长度/资源 ID 合法
```

### 9.3 审计

```text
绑定 / 解绑 / 配置修改 → AuditLog
传输失败不逐次写日志
```

---

## 10. 权限与安全

复用 Servers：

```text
requireOp
ServerGovernance.canUse
AuditLog
```

规则：

```text
绑定/改配置：owner 或 OP
拆节点：owner 或 OP
跨维度：禁止
超距：停止传输，不自动解绑
不加载区块
不复制资源
```

---

## 11. 性能预算

```text
Phase 1：每 10 tick，最多 6 邻接扫描
Phase 2：三通道各自限 batch
Phase 3：扫描周期 >= 20 tick，缓存端点
空闲节点：不做全量世界扫描
```

硬性：

```text
不允许每 tick 遍历范围内所有方块
不允许每 tick 写 NBT
不允许每次传输写审计日志
```

---

## 12. 全局验收

### 功能

- [ ] 绑定/解绑/距离/维度
- [ ] ITEM/FLUID/ENERGY 独立
- [ ] 过滤/方向/开关
- [ ] 范围扫描/方块过滤
- [ ] 接收端满不丢
- [ ] 拆一端/重启恢复

### 稳定性

- [ ] 1000 tick 无复制/丢失
- [ ] 接收端反复满/空不崩
- [ ] 区块卸载不加载
- [ ] 无刷屏日志

### 兼容

- [ ] 原版箱子/漏斗/投掷器
- [ ] 至少一个模组容器
- [ ] 至少一个流体容器
- [ ] 至少一个 FE 机器

---

## 13. 文件计划

```text
block/TransportNodeBlock.java
block/entity/TransportNodeBlockEntity.java
item/TransportNodeLinkerItem.java
menu/TransportNodeMenu.java
client/screen/TransportNodeScreen.java
network/TransportNodeConfigPacket.java
transport/
  TransportResourceType.java
  TransportEndpoint.java
  ItemEndpoint.java
  FluidEndpoint.java
  EnergyEndpoint.java
  EndpointScanner.java
  EndpointCache.java
  adapter/
    MekanismChemicalAdapter.java
    BotaniaManaAdapter.java
```

资源：

```text
blockstates/transport_node.json
models/block/transport_node.json
models/item/transport_node.json
models/item/transport_node_linker.json
textures/block/transport_node.png
textures/item/transport_node_linker.png
lang/en_us.json
lang/zh_cn.json
```

---

## 14. 非目标

```text
跨维度
多方网络
多端点广播
可编程规则语言
自动合成/排序
区块加载
复制/无限资源
替代 SFM
替代 AE2
```

---

## 15. 风险

| 风险 | 处理 |
|---|---|
| 范围扫描卡服 | 缓存 + 周期扫描 + 上限 |
| 非标准 Mod 适配崩服 | adapter 隔离，失败只禁用资源 |
| 物品复制/丢失 | 提取-插入-回滚严格顺序 |
| 三通道代码分叉 | 统一 TransportEndpoint |
| 1.16 API 差异 | Phase 5 单独回移，不混在 1.20 代码里 |
| 文档长期滞留 | 本文完成后强制删除 |

---

## 16. 文档生命周期

本文是**一次性全阶段开发文档**。

### 开发完成后的处理

```text
1. 把最终行为写进 2.3.2 发布说明
2. 把版本线状态写进 docs/INDEX.md
3. 把长期接口约定移入正式设计文档（如需要）
4. 删除本文件
5. 检查仓库内没有链接指向本文件
```

### 删除条件

- [ ] Phase 0–3 完成
- [ ] Phase 4 明确纳入或移出 2.3.2
- [ ] Phase 5 三端回移完成
- [ ] 2.3.2 已发布
- [ ] 发布说明和 INDEX 已更新
- [ ] 无其他文档引用本文件

> **不要**把本文改写成长期文档后保留。
> 需要长期保留的内容，先折叠进发布说明/INDEX/正式设计文档，再删除本文。
