# BandyBus's Topolib 设计方案

> **已归档，不要使用。** 本方案已被 v2.1 取代，仅保留作差异对照。

> ⚠ **已被取代。** 当前设计见独立仓库 `libraries/Topolib/DESIGN.md`（v2.1）。
> 本文件保留仅作对照：v2.1 的[第 16 节](../../../../libraries/Topolib/DESIGN.md#16-与-v1-的差异对照)逐条列出了本方案的 14 处修订，其中 §14/§15 自相矛盾、§10 链接器规则与实现不符、§21 关于 Refined Storage 的断言不成立。

> 日期：2026-11-25
> 状态：方案设计（未开工）
> 定位：面向 BandyBus 系列模组的通用**节点拓扑 / 资源传输**库
> 首批消费者：Infinity What: Botania Additions、Infinity What: Ars Nouveau Additions

---

## 1. 命名与工程标识

| 项目 | 值 |
|---|---|
| 显示名 | **BandyBus's Topolib** |
| 中文名 | BandyBus 拓扑库 |
| mod id | `bandybus_topolib` |
| Java 包 | `com.bandybus.topolib` |
| 仓库/工程名 | `BandyBus-Topolib` |
| jar 命名 | `BandyBus_Topolib-<mc>-<loader>-<ver>.jar` |
| 子模块 | `topolib-api`、`topolib-core`、`topolib-forge`、`topolib-client`、`topolib-test` |

约束：

- 撇号只出现在显示名里；mod id、包名、jar 文件名、URL 一律不带 `'`。
- 库不依赖 Botania / Ars Nouveau；两个附属反过来依赖库。
- 每个 MC 版本/加载器一个分支，例如 `main` = 1.20.1 Forge，后续 `1.21.1-neoforge`。

---

## 2. 定位与原则

- **一切皆节点**：信标、锚点、魔源罐、Mana 池、未来的 GT 线缆/EU 缓冲，都是注册出来的 `NodeType`，库内不出现 `BEACON`/`ANCHOR`/`STORAGE` 这种硬编码枚举。
- **行为由规则组合**：节点类型只声明角色和规则，传输由规则引擎决定，不在每个方块里各写一套 tick。
- **资源可插拔**：魔源、Mana、EU、物品、流体都通过 `ResourceStorage` 适配器接入。
- **过滤是一等公民**：类型、方块、标签、维度、owner、资源、自定义谓词，四层过滤（节点/边/网络/自动扫描）。
- **库不管美术**：模型、贴图、GUI 底板、语言文本留在各附属；库只提供布局、控件和状态同步。
- **不面向结果编程**：传输必须守恒；不允许“看起来在传”的假实现；创造/无限源必须显式配置并默认排除。
- **先窄后宽**：第一版只做单资源、单图、核心规则；多资源、多口、跨维度放后续，避免过度抽象。

---

## 3. 为什么不再硬编码信标/锚点

现有两个附属的实现里，节点角色是写死的：

- Botania：`WELL` / `BEACON` / `ANCHOR` / `STORAGE`；
- Ars：`SOURCE_BEACON` / `SOURCE_ANCHOR` / `SOURCE_WELL` / `SOURCE_JAR`。

这套结构在第三个联动（GT/MI）会出现问题：EU 网络需要线缆、变压器、电池缓冲，角色组合和 Botania/Ars 不一样，硬编码枚举会不断膨胀。

Topolib 改成：

```text
NodeType = 元数据 + 角色 + 默认规则 + 默认过滤 + GUI 规格
Node     = NodeType 的世界实例 + 端口 + 缓冲 + 设置 + owner
```

两个附属现有的“信标/锚点/存储”只是用预设规则拼出来的 NodeType，不是库的固定类型。

---

## 4. 核心概念

| 概念 | 职责 |
|---|---|
| `NodeType` | 注册 id、显示名、图标、角色集合、默认规则、默认过滤、GUI 规格 |
| `Node` | 世界实例：类型、位置、owner、端口、缓冲、设置、过滤、启用状态 |
| `Link` | 两个 Node 之间的边：方向、速率、损耗、自动/手动、边级过滤 |
| `Network` | 连通分量：名称、owner、共享缓冲、网络级规则/黑名单 |
| `ResourceKey` | 资源类型标识（source / mana / eu / item / fluid / 自定义） |
| `ResourcePort` | 节点上的资源口：资源类型、容量、插入/抽取、过滤 |
| `ResourceStorage` | 对具体容器的适配器：读量/容量/空位/插入/抽取/速率/有效性 |
| `Rule` | 传输行为：推、拉、存、中继、无线、只收、只发、创造、销毁 |
| `NodeFilter` | 黑白名单：类型/方块/标签/维度/owner/资源/自定义谓词 |
| `NodeScreenSpec` | 声明式 GUI：页签、字段、按钮、分页、文案键 |

### 4.1 NodeType

```text
id            bandybus_topolib:storage / infwhat_ars:source_beacon ...
displayName   翻译键
icon          物品/方块图标
roles         SOURCE / SINK / BUFFER / RELAY / WIRELESS_TX / WIRELESS_RX / CONTROLLER
defaultRules  预设规则组合
defaultFilter 默认黑白名单
screenSpec    需要哪些 GUI 页签与字段
blockEntity   由附属注册，库只按接口访问
```

### 4.2 Node

```text
type           NodeType
key            维度 + 坐标
owner          放置者 UUID（可空，可配置关闭）
ports          ResourcePort 列表（第一版单口）
settings       rate / range / offset / showRange / enabled
filter         节点级黑白名单
state          给 GUI 的快照（缓冲、网络、链接、自动目标）
```

### 4.3 Link 与 Network

- Link 默认有向；`BOTH` 仅用于双向规则（例如中继）。
- 自动链接由接收端的范围扫描产生，标记 `auto=true`；手动断开写入排除列表，防止下次扫描又连回来。
- Network 是连通分量，不强制每个分量都有名字；需要跨端点共享缓冲时才使用网络缓冲。
- 合并/拆分分量时，网络名、owner、缓冲按配置迁移（默认保留主分量，另一个并入）。

---

## 5. 预设规则

| 规则 | 语义 | 典型用途 |
|---|---|---|
| `SOURCE_PUSH` | 主动向已连接的 sink 推送 | Botania 魔力井、Ars 锚点输出 |
| `SINK_PULL` | 主动从已连接的 source 拉取 | Botania 信标、Ars 信标输入 |
| `STORAGE` | 只存，不主动收发 | 魔源罐、Mana 池、电池 |
| `RELAY` | 收到即转发，缓存可配 | 中继器、线缆节点 |
| `WIRELESS_TX` | 把资源写入网络缓冲，按频道/网络发送 | 无线发送端 |
| `WIRELESS_RX` | 从网络缓冲取资源，向连接目标输出 | 无线接收端 |
| `AUTO_SCAN` | 按范围/偏移自动发现并连接目标 | 锚点、接收端 |
| `FILTER` | 只允许匹配的资源/节点通过 | 过滤节点 |
| `CONTROLLER` | 决定网络名、owner、权限 | 网络控制器 |
| `CREATIVE` | 无限源/无限汇，默认排除 | 创造模式测试 |
| `VOID` | 接收后销毁，需要显式允许 | 销毁溢出 |

规则冲突处理：

- 同一条边同时满足 `SOURCE_PUSH` 和 `SINK_PULL` 时，每 tick 只结算一次，不允许两端各传一遍。
- 方向由 NodeType 的角色决定，不由玩家点击顺序决定。
- 双向边必须显式声明 `BOTH`，否则按“源→汇”解析。
- 环路用访问集合 + 网络缓冲打断，禁止递归传输。

### 5.1 两个附属的映射示例

| 附属 | NodeType | 规则组合 |
|---|---|---|
| Botania | `mana_well` | `SOURCE_PUSH + STORAGE` |
| Botania | `mana_beacon` | `SINK_PULL + WIRELESS_TX` |
| Botania | `mana_anchor` | `WIRELESS_RX + SOURCE_PUSH + AUTO_SCAN` |
| Botania | `mana_pool` | `STORAGE` |
| Ars | `source_well` | `STORAGE`（可加 `SOURCE_PUSH` 作为可选） |
| Ars | `source_beacon` | `SINK_PULL + WIRELESS_TX` |
| Ars | `source_anchor` | `WIRELESS_RX + SOURCE_PUSH + AUTO_SCAN` |
| Ars | `source_jar` | `STORAGE` |

库本身不需要知道这些名字；附属注册时组合规则即可。

---

## 6. 黑白名单与过滤

四层过滤，全部服务端强制：

1. **节点级**：这个节点能连接哪些 NodeType / Block / Tag / 维度 / owner / 资源。
2. **边级**：某条 Link 单独允许/禁止某资源或方向（可选，第一版可只读）。
3. **网络级**：整个 Network 禁止某些 NodeType 或资源。
4. **自动扫描级**：范围扫描的白名单/黑名单 + 手动排除列表。

`NodeFilter` 建议字段：

```text
allowType / denyType
allowBlock / denyBlock
allowTag / denyTag
allowDimension / denyDimension
allowOwner / denyOwner
allowResource / denyResource
custom Predicate<Node>（代码注册，不写入 NBT）
```

规则：

- 黑名单优先于白名单。
- 过滤在连接时和传输时都检查；运行中改配置/过滤器要立即生效。
- 自动扫描只连接通过过滤器且未被排除的目标。
- GUI 的过滤页只编辑可序列化的字段；`Predicate` 由附属代码注册，不在 GUI 里编辑。

---

## 7. 资源模型

### 7.1 ResourceKey

- 每个资源一个 key，例如 `infwhat_ars:source`、`botania:mana`、`gtceu:eu`。
- key 由附属注册，库只负责匹配和路由。
- 第一版一个网络只承载一种资源；跨资源网络直接拒绝连接。

### 7.2 ResourceStorage 适配器

```java
public interface ResourceStorage {
    ResourceKey key();
    long amount();
    long capacity();
    long space();
    long insert(long amount, boolean simulate);
    long extract(long amount, boolean simulate);
    long transferRate();
    boolean isValid();
    boolean isCreative();
    String label();
}
```

- `insert/extract` 必须支持 `simulate`，传输引擎先模拟再提交。
- `isCreative()` 为 true 时默认不参与抽取/自动扫描；服务器可显式允许。
- `isValid()` 用于区块卸载/方块被替换后的失效清理。

### 7.3 端口

- 第一版：每个 Node 一个 `ResourcePort`。
- 后续：多口（EU 输入 + 物品输出、流体 + 能量），端口有方向、容量、过滤。
- `ResourcePort` 不直接暴露给 GUI；GUI 通过 `NodeScreenSpec` 读取摘要。

---

## 8. 传输引擎

每 tick 的固定阶段：

1. **刷新图**：处理新增/移除的 Node/Link，合并/拆分 Network。
2. **自动扫描**：带 `AUTO_SCAN` 的节点按范围/偏移扫描，生成/更新自动 Link；排除列表生效。
3. **发送端拉取**：`SINK_PULL` / `WIRELESS_TX` 从输入 Link 的存储抽取，写入本地缓冲或网络缓冲。
4. **网络结算**：按网络预算、丢损、端点上限分配；网络缓冲不足时降额。
5. **接收端输出**：`SOURCE_PUSH` / `WIRELESS_RX` 先算目标空位，再取缓冲，装不下的退回。
6. **清理与同步**：失效 Link/Node 清理；每 N tick 同步 GUI 状态和客户端连线数据。

守恒与公平：

- 发送端实际抽到多少，接收端才能发多少；禁止凭控复制。
- 网络缓冲是共享池，按端点轮询/优先级分配，避免一个端点饿死其他端点。
- 每条边可配速率/损耗；总速率受网络预算和服务器上限约束。
- 环路用访问集合打断；中继节点必须有缓冲或每 tick 限流。
- 区块未加载的端点不参与结算；跨维度默认关闭，开启时也只操作已加载端点，不强制加载区块。

---

## 9. GUI

库提供通用 `NodeScreenSpec`，附属只声明页签和文案：

| 页签 | 内容 |
|---|---|
| 状态 | 资源缓冲、网络名、owner、启用开关、当前速率 |
| 连接 | 链接列表、方向（IN/OUT/BOTH）、AUTO 标记、分页、手动断开 |
| 过滤 | 类型/方块/标签/维度/资源黑白名单编辑；自动排除列表 |
| 设置 | 速率、范围 X/Y/Z、偏移 X/Y/Z、显示范围、重置自动 |

要求：

- 布局、控件、分页、滚动、状态同步由库实现；附属提供底板、颜色、图标、翻译键。
- GUI 打开时向服务端请求快照；修改走 `SetRate` / `SetRange` / `SetFilter` / `ClearExcluded` / `Toggle` 等包。
- 所有修改服务端校验 owner/权限/上限，客户端只做显示。
- 不在 GUI 里直接写 NBT；统一走 `NodeSettings` 和 `NodeFilter` 的 setter。

---

## 10. 链接器

通用 `TopoLinkerItem`：

- 潜行 + 右键：选择源节点。
- 普通右键另一个节点：请求连接；由 `canConnect` + 规则决定方向。
- 已连接的两个节点再右键：断开。
- 右键空气：清除选择。
- 潜行 + 右键已连接节点：断开并写入自动排除（避免自动扫描重连）。

失败原因要具体：

```text
不是可连接节点
类型不允许
被节点/网络/边过滤
跨维度未开启
已连接
不能自连
端点数量已达上限
owner 不匹配
```

注意：原版在潜行时会跳过物品的 `useOn`，所以方块端要有兜底交互；这一点在 Ars 版已经踩过。

---

## 11. 可视化

- **显式 Link**：一种颜色（例如金色）。
- **自动 Link**：另一种颜色（例如青色），可开关。
- **选中节点**：描边/高亮。
- **范围框**：按实际扫描的 reach/offset 画线框，不能只画默认半径。
- **状态**：断源、满缓冲、被过滤的链接用不同颜色/闪烁；颜色由 NodeType/附属配置。
- 客户端只接收“当前维度、当前玩家附近”的链接摘要，不整图同步。

---

## 12. 持久化与生命周期

- 全局 `SavedData` 存 Node、Link、Network、过滤、缓冲、版本号。
- `NodeKey = dimension + BlockPos`；跨维度 Link 用两端 key 组合。
- 放置/加载时注册 Node；方块移除/替换时注销；失效存储由 `isValid()` 清理。
- owner 在放置时写入；GUI/链接器默认要求 owner 或 OP，服务器可配置为公开。
- 端点数量上限、每网络节点上限、每玩家上限都要可配。
- 数据带 `dataVersion`，升级时做迁移；未知字段保留，不静默丢弃。

---

## 13. 配置

三层：

1. **全局默认**：总开关、每网络容量、丢损、端点上限、跨维度、专用服务器开关、维度黑名单。
2. **NodeType 默认**：速率、范围、规则开关、默认过滤。
3. **单节点覆盖**：GUI 里的 rate/range/offset/filter/enabled。

约束：

- 专用服务器默认关闭“无限/跳过”类节点，管理员显式开启。
- 创造/无限源默认排除；`VOID` 默认关闭。
- 跨维度默认关闭；开启时也只传已加载端点。
- 所有配置服务端权威，客户端只读。

---

## 14. API 草案（概念级）

```java
public interface TopoNodeType {
    ResourceLocation id();
    Component displayName();
    Set<NodeRole> roles();
    RuleSet defaultRules();
    NodeFilter defaultFilter();
    NodeScreenSpec screenSpec();
}

public interface TopoNode {
    TopoNodeType type();
    NodeKey key();
    UUID owner();
    List<ResourcePort> ports();
    NodeSettings settings();
    NodeFilter filter();
    NodeState snapshot();
}

public final class TopoGraph {
    Optional<Network> networkOf(NodeKey key);
    List<Link> linksOf(NodeKey key);
    boolean connect(NodeKey a, NodeKey b, ConnectReason reason);
    boolean disconnect(NodeKey a, NodeKey b);
    void refresh();
}

public interface ResourceStorage {
    ResourceKey key();
    long amount();
    long capacity();
    long space();
    long insert(long amount, boolean simulate);
    long extract(long amount, boolean simulate);
    boolean isValid();
    boolean isCreative();
}

public interface NodeFilter {
    boolean test(NodeType type, BlockState state, ResourceKey key, UUID owner, ResourceLocation dimension);
}

public record NodeScreenSpec(
        List<ScreenTab> tabs,
        int rateMax,
        int rangeMax,
        boolean hasAutoScan
) {}
```

说明：

- `TopoNode` 由附属的 BlockEntity 实现；库不要求继承特定基类，用接口/能力注册。
- `TopoGraph` 不直接操作方块，只操作 Node 接口；方块查找通过 `NodeProvider`。
- `ResourceStorage` 每个 tick 懒创建/缓存，避免重复查方块实体。
- `NodeScreenSpec` 是声明式数据，GUI 由库统一渲染。

---

## 15. 模块与依赖

```text
BandyBus-Topolib/
├─ topolib-api/       # 接口、record、枚举、规则/过滤定义，不依赖加载器
├─ topolib-core/      # 图、规则引擎、传输调度、SavedData、自动扫描
├─ topolib-forge/     # Forge 1.20.1 注册、菜单、网络包、事件
├─ topolib-client/    # 通用 Screen、链接器渲染、光束/范围框
└─ topolib-test/      # 测试 mod：source/sink/relay/tx/rx 五种节点
```

依赖方向：

```text
topolib-api <- topolib-core <- topolib-forge <- topolib-client
                                      ^
                                      |
                              附属（Ars/Botania/GT/MI）
```

- 附属只依赖 `topolib-api` + `topolib-forge`（以及 client 模块，如果要用通用 GUI）。
- 不把 Forge/Minecraft 类放进 `topolib-api`，方便以后做 NeoForge 适配。
- 发布到本地 Maven / 独立仓库；附属用 `compileOnly` + `implementation` 或 `jarJar`，按分发方式决定。

---

## 16. 第一版（MVP）范围

必须做：

- 单资源、单图、同维度。
- `NodeType` 注册与 `Node` 实例。
- 6 条核心规则：`SOURCE_PUSH`、`SINK_PULL`、`STORAGE`、`RELAY`、`WIRELESS_TX`、`WIRELESS_RX`，加 `AUTO_SCAN`。
- 节点级过滤：类型/方块/标签/维度/owner/资源。
- 自动扫描 + 排除列表 + 重置自动。
- 通用 GUI：状态/连接/过滤/设置四页。
- 通用链接器、光束、范围框。
- 网络缓冲、守恒、速率/丢损、端点上限。
- `SavedData` 持久化、owner、失效清理。
- 服务端总开关/专用服务器开关。

暂不做：

- 多资源/多端口。
- 边级过滤编辑（先只读）。
- 网络级规则编辑（先配置）。
- 跨维度（接口预留，默认关）。
- 物品/流体/EU 的具体适配器（由附属提供）。
- NeoForge 版本。

---

## 17. 迁移计划

1. 先让 Ars 无线 MVP 验收通过（信标→锚点、自动扫描、GUI、光束）。
2. 用 Botania 和 Ars 两个附属的真实实现反推接口，冻结 `topolib-api`。
3. 建 `BandyBus-Topolib` 工程，先把 `topolib-core` + `topolib-forge` 跑通。
4. 把 Ars 的 `SourceNetworkData` / `SourceBeaconTile` / `SourceAnchorTile` / `SourceEndpointScreen` / `SourceLinkRenderer` 替换为库实现。
5. 把 Botania 的 `ManaNetworkData` / `ManaBeaconBlockEntity` / `ManaAnchorBlockEntity` / `ManaDeviceScreen` / `DeviceLinkRenderer` 替换为库实现。
6. 两边都通过冒烟后，再考虑 GT/MI 的 EU/物品适配。

原则：**先有两个真实消费者，再抽象**；不要让库先于需求长出来。

---

## 18. 验收点

- [ ] 未安装任何附属时，库可独立加载，不注册方块/物品，不报错。
- [ ] 注册两个 NodeType，能用链接器连接/断开，方向符合规则。
- [ ] 发送端抽不到资源时，接收端不凭空发；网络缓冲不复制。
- [ ] 自动扫描按 reach/offset 工作；排除后不再重连；“重置自动”恢复。
- [ ] 类型/方块/标签/维度/owner/资源过滤在连接和传输时都生效。
- [ ] 创造/无限源默认不参与抽取和自动扫描。
- [ ] 区块卸载重载后 Node/Link/缓冲/过滤不丢；失效容器被清理。
- [ ] 分量合并/拆分时网络名、owner、缓冲迁移正确。
- [ ] 端点上限、每网络上限、每玩家上限生效。
- [ ] GUI 四页签、分页、状态同步正常；修改服务端校验。
- [ ] 显式/自动/选中/范围框渲染正确，不在错误维度绘制。
- [ ] 跨维度开关默认关；开启后只操作已加载端点。
- [ ] Ars/Botania 两个附属替换为库实现后，原有功能不回退。

---

## 19. 风险与开放问题

- **过度抽象**：多资源/多口/跨维度同时上会拖慢第一版；按 MVP 收窄。
- **GUI 耦合**：通用 GUI 容易变成“万能但难看的表单”；用 `NodeScreenSpec` 限制可选字段，保留附属自定义页签的口子。
- **性能**：每 tick 全图扫描不可取；用脏标记 + 自动扫描间隔 + 缓存。
- **加载器耦合**：`topolib-api` 不碰 Forge；`topolib-forge` 只做注册/事件/包。
- **API 稳定性**：抽库后至少用两个附属验证一个版本再对外；破坏性改动升 minor。
- **owner/权限**：公开服务器可能需要“网络公开/私有”开关；第一版先 owner + OP。
- **跨维度**：不强制加载区块，只处理已加载端点；否则会变成 chunk loader。
- **资源语义**：Mana 的“可抽取比例”、EU 的电压/电流、物品的槽位限制，不能用一个 `long` 硬套；适配器要允许附属自定义规则。

---

## 20. 补充能力清单（Topo 视角）

叫 Topolib 就不能只做“点对点无线”。按拓扑库的标准，除第 4–13 节的节点/边/过滤/GUI 外，还应补下面这些。

### 20.1 必做

| 能力 | 内容 |
|---|---|
| 图算法 | 连通分量（并查集）、有向边、环检测、拓扑排序、脏标记增量刷新；不是每 tick 全图重算 |
| 路由 | 第一版只做显式边 + 自动扫描；接口预留“按路径路由”，为 GT 线缆/变压器留口 |
| 边属性 | 容量、速率、损耗、延迟、优先级、tier、启用状态、资源过滤；不只有“连/不连” |
| 节点端口 | 输入/输出/双向、容量、资源过滤、tier；一个节点可以有多个口 |
| 传输模式 | `CONTINUOUS`（魔源/Mana/EU）和 `PACKET`（物品/包裹）两种，第一版先做连续流 |
| 网络诊断 | 孤立节点、断开端点、满缓冲、堵塞边、环路、tier 不匹配、失效容器；GUI 和命令都能看 |
| 网络管理 | 网络列表、重命名、颜色、owner、合并/拆分、节点/边统计、吞吐/饱和度 |
| 事件 API | `NodeAdded/Removed`、`LinkAdded/Removed`、`NetworkMerged/Split`、`TransferPre/Post`（可取消） |
| 调试命令 | `/topolib inspect`、`network list`、`validate`、`stats`、`reload`、`debug` |
| 性能 | 空间索引做自动扫描、每 tick 预算、轮询分配、区块局部缓存；大网络不能卡主线程 |

### 20.2 应该做（第一版之后）

- **多资源/多端口**：魔源 + Mana + EU + 物品 + 流体同库，但不同网络不混传。
- **子网/网关/频道**：无线频道、跨网络桥、维度网关；为 GT 变压器、MI 物流子网留口。
- **路由策略**：最短路、最少负载、优先级、轮询、故障切换；`DIRECT` 之外的 `ROUTED` 模式。
- **图 GUI**：不只列表，给一个 2D 网络图（节点/边/吞吐/堵塞），可缩放、点选、定位。
- **条件/红石**：节点级红石模式（忽略/高/低）、阈值传感器、开关节点、按资源量触发。
- **权限**：owner、团队/好友、网络公开/私有、无线频道加密；不硬依赖 FTB Teams。
- **蓝图/复制**：复制一套节点设置/过滤/链接到另一个网络，做大型阵列时很实用。
- **遥测**：最近 N tick 的吞吐、峰值、平均、丢损；GUI 画小折线，不写盘。
- **集成**：Jade/Top 显示节点/网络信息；JEI 显示链接器/节点用途；可选，不硬依赖。
- **数据迁移**：`dataVersion` + 迁移器；库升级不能把存档网络清空。

### 20.3 可选/远期

- 最大流/最小割分析，给“瓶颈在哪”做建议。
- 延迟/队列模拟、丢包、重试；适合物品包裹，不适合第一版。
- 跨维度强制加载策略（默认不做，避免变 chunk loader）。
- 图布局算法（力导向/分层）用于图 GUI。
- NeoForge/多加载器适配。
- 数据驱动 NodeType（JSON），优先级低于代码注册。

### 20.4 明确不做

- 资源数值/注册、机器配方、方块/物品注册、模型贴图、GUI 底板、语言文本。
- GT 的电压/电流语义、MI 的物流配方、Botania/Ars 的机器逻辑；这些放适配器/附属。
- 世界生成、战利品、进度。
- 强制加载区块。

### 20.5 建议路线

| 版本 | 内容 |
|---|---|
| v0.1 | 图 + NodeType + Link + 自动扫描 + 过滤 + 连续传输 + 通用 GUI/链接器/渲染 + 基础诊断/命令 |
| v0.2 | 多端口/多资源、`PACKET` 模式、路由策略、网络管理、事件 API |
| v0.3 | 子网/网关/频道、图 GUI、权限、蓝图、遥测 |
| v1.0 | Botania + Ars + 一个 GT/MI 适配验证后冻结 API；再出 NeoForge |

一句话：**Topolib 的核心竞争力应该是“图 + 路由 + 诊断 + 网络管理”，而不是“又一个无线传输方块”。**

---

## 21. 前辈 mod 调研：可取之处与超越点

> 目的：Topolib 要做的是“能被别的 mod 当依赖”的通用拓扑库，而不是再做一个玩法网络。以下只记录架构层面的取舍，不复制任何实现。各模组许可证不同：Pipe Graph 为 All Rights Reserved，AE2 / Refined Storage / Mekanism / Cyclops Core 开源但协议各异，统一只参考思路。

### 21.1 速览

| 模组 | 形态 | 核心机制 | 值得借鉴 | 不能照搬 |
|---|---|---|---|---|
| Applied Energistics 2 | 大型 mod 的公开 API | Grid 由 GridNode 自动组建/解散，纯服务端；能力做成 Grid 服务 | 节点生命周期、服务注册、可变 tick 与休眠、拓扑变化才重算路径 | Grid 与 ME 语义强耦合，不能直接当通用层 |
| XNet | 玩法 mod | 线缆 + 连接器 + 控制器；每网络 8 频道，频道有类型；路由网络发布命名频道，上限 32 | 线缆不是 BE、工作集中在控制器；频道类型/命名/发布；条件频道 | 控制器必需、频道数与类型写死 |
| Refined Storage | 玩法 mod | 控制器中心，BFS 扫描线缆发现 `INetworkNode`；`INetwork` 统一管理缓存与能量 | 增量缓存、markDirty 重建、状态更新节流、卸载即失活 | 控制器必需、存储语义专用 |
| Mekanism | 玩法 mod | `TransmitterNetworkRegistry` 管理注册/合并/失效；每种资源一个 Network 子类 | 模拟→公平分配→余数→提交；每面 PUSH/PULL/NONE；tier 升级 | 每资源复制一套 Network 类，扩展成本高 |
| LaserIO | 玩法 mod | 节点 + 扳手连线 + 卡片（Insert/Extract/Stock/Sensor）；16 色频道；优先级/轮询 | 规则卡片化、Stock 模式、过滤器谱系、优先级+轮询 | 以“每对节点”为中心，缺少全局网络视图 |
| Integrated Dynamics / Cyclops Core | mod + 库 | 部件组成网络，网络级变量与求值；Cyclops Core 提供跨加载器能力抽象 | 库与 mod 分离、统一 capability 访问、网络快照 | 变量/表达式系统过重，不适合第一版 |
| Pipe Graph | 纯库 | 面向高性能方块管道图，需求汇总后每 tick 末尾统一发送 | 纯库定位、需求批处理、避免 tick 内逐边尝试 | 只覆盖管道，且 ARR，不能抄 |
| Nodeworks / Nodeflow | 玩法 mod | 可编程物流网络、Lua、跨维度天线、内置诊断 | 诊断一等公民、跨维度配对、只读快照/事件 | 玩法内实现，没有通用 API |

### 21.2 AE2：Grid 生命周期 + 网络服务

**机制**

- Grid 不是直接创建的，而是由 GridNode 自动组建/解散；Grid 只存在于服务端。
- 节点由方块/部件拥有，owner 不要求实现特定接口，通过 listener 接收状态变化。
- 网络能力做成服务（`IGridService`）：能量、存储、合成、安全、路径、tick 都是服务，附属也能注册自己的服务。
- `ITickManager` 支持可变 tick 频率、空闲休眠、事件唤醒；`IPathingService` 只在拓扑变化时重算路径。

**借鉴**

- `TopoService` 注册表：Network 不做上帝类，存储、传输、诊断、安全、遥测各是一个服务。
- `TopoTickManager`：Node 可声明 tick 间隔；无工作自动休眠；邻接/链接变化唤醒。
- 拓扑脏标记 + 延迟重算，替代每 tick 全图扫描。
- 客户端只拿摘要，服务端权威。

**青出于蓝**

AE2 的服务与 ME 网络强绑定，离开 ME 无意义。Topolib 的服务接口放在 `topolib-api`，不依赖加载器；任何 NodeType 都能挂服务，服务实现可由附属替换。

### 21.3 XNet：频道与轻量线缆

**机制**

- 网络 = 一段连通线缆 + 连接器 + 一个控制器；实际工作由控制器完成。
- 每网络最多 8 个频道，频道有类型（能量/物品/流体/逻辑）；逻辑频道用 7 种颜色做条件组合。
- 路由网络把命名频道发布出去，单路由网络最多 32 个发布频道。
- 线缆不是 TileEntity，12000 格和 5 格成本一样；物品/流体即时传输，网络里不存货；能量是 push 系统，所以连接器必须带缓冲。

**借鉴**

- Link 只存拓扑数据，不做每段 tick 的 BE；传输结算集中在 Network/控制器。
- 频道 = 名称 + 资源类型 + 发布状态；第一版先做“命名频道 + 类型绑定”，发布/路由留到 v0.3。
- 条件频道对应 Topolib 的红石/条件触发（20.2）。
- 语义分层：可即时结算的资源不建缓冲，push 型资源必须缓冲。

**青出于蓝**

XNet 的 8/32 是硬上限、频道类型写死、控制器是单点。Topolib 的上限可配、频道类型由附属注册、控制器可选；无控制器时退化为对等/直连网络。

### 21.4 Refined Storage：控制器中心 + 增量缓存

**机制**

- 控制器供电并协调；放置/通电时 BFS 扫描线缆，发现 `INetworkNode`，建立网络图。
- `INetwork` 统一管理 Storage Cache、Pattern Cache 和能量分配；缓存增量更新，设备增删时局部重建。
- `markDirty()` 触发缓存失效与重建；控制器状态变化做 block update 节流。
- 区块卸载时网络直接失活；跨维度使用成对的 Network Transmitter / Receiver。

**借鉴**

- `NetworkCache`：节点级缓存（缓冲、容量、端口摘要），只有变化时失效；按资源分片，避免一个大索引。
- `markDirty` + 批处理重建，不在 tick 中全量扫描。
- 网络维护费/每 tick 预算可作为可选服务（默认关）。
- 区块卸载即失活；跨维度必须显式配对，不强制加载。

**青出于蓝**

RS 必须有控制器，缓存服务的是存储语义。Topolib 控制器可选；缓存按 `ResourceKey` 分片，新增资源不需要改缓存核心。

### 21.5 Mekanism：多资源网络 + 公平分配

**机制**

- `TransmitterNetworkRegistry` 负责注册、合并、失效；放置时扫描相邻网络并合并。
- 每种资源一个 Network 子类（Energy/Fluid/Chemical/Heat），各自维护共享缓冲与容量。
- 分配流程：收集可接收目标 → 模拟可接收量 → 公平拆分 → 分配余数 → 提交实际传输。
- 每面 `ConnectionType`：NORMAL / PUSH / PULL / NONE；红石可禁用；合金升级 tier。

**借鉴**

- 传输引擎采用同样的“模拟 → 分配 → 提交”，天然满足守恒。
- 公平拆分 + 余数轮询，避免大端点饿死小端点。
- 每面连接类型对应 `ResourcePort` 的方向与模式。
- tier 对应节点/边的速率上限与升级。
- 网络合并时容量求和、缓冲迁移。

**青出于蓝**

Mekanism 每加一种资源就复制一套 Network 类。Topolib 用一个图引擎 + `ResourceStorage` 适配器 + `ResourceKey` 分片，新增资源不新增网络类；这是 Topolib 最大的结构优势。

### 21.6 LaserIO：卡式规则 + 过滤器

**机制**

- 节点贴在容器/机器上，扳手在 8 格内连线；卡片决定传输资源：Item / Fluid / Energy / Redstone / Chemical。
- 卡片模式：Insert / Extract / Stock / Sensor；16 色频道；优先级 + 轮询。
- 过滤器：Basic / Counting / Tag / Mod / Data；超频卡；高级连接器可跨维度。
- Stock 模式按目标存量维持，而不是一次性推满。

**借鉴**

- 规则对象化/卡片化：行为可序列化、可复制、可放进规则槽；`Rule` 接口保持无状态，参数放 `NodeSettings`。
- 新增预设规则 `STOCK`（目标低于阈值才发），比“推/拉”更贴近实际自动化。
- `NodeFilter` 扩展：tag、modid、NBT/Data 谓词、数量阈值。
- 优先级 + 轮询作为分配策略的一等选项。
- 频道支持颜色 + 名称双索引。

**青出于蓝**

LaserIO 以“每对节点”为中心，没有全局网络视图。Topolib 提供网络级统计、诊断和图视图，并把规则/过滤做成可序列化的公开 API。

### 21.7 Integrated Dynamics / Cyclops Core：库与能力抽象

**机制**

- 网络由部件组成，网络级变量与求值；逻辑能力强，但表达式系统重。
- Cyclops Core 是独立库，为 EvilCraft、Integrated Dynamics 等提供跨加载器抽象；Common Capabilities 统一 capability 访问。

**借鉴**

- 库与 mod 分离，`topolib-api` 不依赖加载器，为 NeoForge 留口。
- `ResourceStorage` 通过统一 provider 查找，避免每个附属各写一套 capability 适配。
- 网络快照只读，GUI/逻辑/命令共用。

**青出于蓝**

ID 的变量系统学习曲线陡、运行开销大。Topolib 第一版只做规则与数值，不引入表达式引擎；可编程放到 v0.3 的可选模块，核心保持轻。

### 21.8 Pipe Graph：纯图库与需求批处理

**机制（据其页面/wiki 说明）**

- 定位是 pipe graph library，只做高性能方块管道图，不提供玩法。
- 传输不是逐条边各自尝试，而是汇总连接块的总需求，每 tick 末尾统一发送一次，减少 tick 内计算。
- 许可证 All Rights Reserved，只能参考思路。

**借鉴**

- 需求汇总/批处理：Topolib 每 tick 先收集端点需求，再统一结算，禁止逐边“试一下”。
- 纯库定位：不注册方块/物品，不绑定具体资源。
- 面向性能的 API：避免每 tick 创建临时对象，能用 `long` 就不装箱。

**青出于蓝**

Pipe Graph 只覆盖管道且闭源。Topolib 覆盖无线、频道、过滤、诊断、GUI，且 API 开源可依赖。

### 21.9 Nodeworks / Nodeflow：可编程与诊断

**机制**

- Nodeworks：网络化自动化/存储，Lua IDE、跨维度天线、内置诊断工具，MIT。
- Nodeflow：Fabric 的可编程节点网络，覆盖 1.19–1.21。

**借鉴**

- 诊断是一等功能：孤立节点、断线、满缓冲、堵塞边、tier 不匹配、失效容器都要能在 GUI/命令里看到。
- 跨维度用“配对链路/天线”，默认关闭，不强制加载区块。
- 预留只读快照 + 事件 API，为将来的可编程层留口。

**青出于蓝**

它们都是玩法 mod，没有可复用 API。Topolib 从第一天就把诊断、事件、快照作为公开 API。

### 21.10 横向取舍

| 维度 | 前辈做法 | Topolib 取舍 |
|---|---|---|
| 组网 | AE2 自动组建、RS BFS 扫描、Mekanism registry 合并 | 注册 + 脏标记 + 增量合并/拆分，不做每 tick 全图扫描 |
| 网络对象 | Mekanism 每资源一个 Network 类 | 一个图 + `ResourceKey` 分片 + 适配器 |
| 调度 | AE2 TickManager、Pipe Graph 批处理、Mekanism 模拟-分配-提交 | 三者都吸收：休眠 + 批处理 + 模拟提交 |
| 频道 | XNet 8/32、LaserIO 16 色 | 上限可配、类型可注册、颜色+名称双索引 |
| 规则 | LaserIO 卡片 | 规则对象可序列化，新增 `STOCK` |
| 过滤 | LaserIO 多过滤器 | tag / modid / NBT / 数量阈值 |
| 控制器 | RS/XNet 必需 | 可选；无控制器退化为对等/直连 |
| 跨维度 | RS 成对、Nodeworks 天线 | 显式配对 + 默认关 + 不加载区块 |
| 诊断 | Nodeworks 内置 | 一等功能，GUI/命令/API 三处可用 |
| GUI | AE2/RS 终端式 | 声明式 `NodeScreenSpec` + 网络图（v0.2+） |
| 库定位 | Cyclops Core / Pipe Graph | 独立库，`topolib-api` 不依赖加载器 |

### 21.11 对前文的增补（不改 MVP 边界）

| 章节 | 增补 |
|---|---|
| 4 核心概念 | 增加 `TopoService`、`NetworkCache`、`TopoTickManager` |
| 5 预设规则 | 新增 `STOCK`（维持目标存量） |
| 6 黑白名单 | `NodeFilter` 增加 tag / modid / NBT / 数量阈值 |
| 8 传输引擎 | 明确五步：收集需求 → 模拟 → 公平分配 → 余数 → 提交；每 tick 末尾统一结算 |
| 9 GUI | 增加“诊断”页签：孤立节点、满缓冲、堵塞边、tier 不匹配、失效容器 |
| 12 生命周期 | 增加 tick 休眠/唤醒、缓存失效、状态更新节流 |
| 13 配置 | 增加网络维护费/每 tick 预算（可选，默认关） |
| 16 MVP | 仍单资源同维度；把需求批处理、公平分配、tick 休眠列为核心性能要求 |
| 20.1 必做 | 诊断指标细化；新增“网络服务注册”和“tick 休眠”两项 |

### 21.12 三个支点

1. **一个图引擎 + 资源适配器**：拒绝 Mekanism 式“每资源一套网络类”，新增资源只加适配器。
2. **服务化 + 休眠 + 批处理**：避免 AE2 式强耦合和 RS 式全量重建，大网络也不占主线程。
3. **规则/过滤/诊断/频道都是一等 API**：避免 XNet/LaserIO 的玩法内实现不可复用。

### 参考来源

- [AE2 Addon and Mod API（Grids and Nodes / Services / Tick / Pathing）](https://guide.appliedenergistics.org/1.18/api/)
- [XNet 官方文档（Networks / Channels / Routing）](https://mcjty.eu/docs/mods/xnet)
- [Refined Storage 网络架构（DeepWiki 对源码的梳理）](https://deepwiki.com/refinedmods/refinedstorage/2-network-architecture)
- [Mekanism Transmitter Network（DeepWiki 对源码的梳理）](https://deepwiki.com/mekanism/Mekanism/4-transmitter-network)
- [Mekanism Base Transmitter System](https://deepwiki.com/mekanism/Mekanism/4.1-base-transmitter-system)
- [LaserIO 指南（Nodes / Cards / Channels / Filters）](https://www.minecraft-guides.com/mod/laserio/)
- [Cyclops Core（Modrinth）](https://modrinth.com/mod/cyclops-core)
- [Integrated Dynamics（CurseForge）](https://www.curseforge.com/minecraft/mc-mods/integrated-dynamics)
- [Pipe Graph（CurseForge，ARR）](https://www.curseforge.com/minecraft/mc-mods/pipe-graph)
- [Pipe Graph Wiki（需求批处理说明）](https://wiki.9minecraft.net/java/mod/pipe-graph/)
- [Nodeworks（Modrinth，MIT）](https://modrinth.com/mod/nodeworks)
- [Nodeflow（MetaMods）](https://metamods.net/en/mods/nodeflow/addons)

## 22. 结论

`BandyBus's Topolib` 不是一个“无线魔源小工具”，而是一个**通用节点拓扑框架**：节点类型可注册、行为由规则组合、过滤分层、资源可插拔、GUI/链接器/渲染通用。

第一版只做单资源、同维度、核心规则和通用 GUI；Botania 与 Ars 作为前两个真实消费者，验收通过后再扩多资源、跨维度和更多加载器。
