# Infinity What 2.3.0 Servers 研究报告

> 目标：为 2.3.0 Servers 提供可实现、可验收、可跨 LTS 版本落地的研究结论。
>
> 状态：研究完成，进入实施。
>
> 日期：2026-12-07

---

## 1. 范围

2.3.0 Servers 只解决“服务器敢装、管理员能控”的问题，不新增资源机器、不改无限源核心循环。

必须覆盖：

1. 专用服务器默认关闭无限模式
2. OP 权限门槛
3. 每机器 / 全局速率上限
4. 维度黑名单 / 白名单
5. 配方禁用
6. 配置热重载
7. `/infwhat` 管理命令
8. 审计日志

不覆盖：

- Loot Studio
- Trade Studio
- Transport Node
- Storage Controller
- 新的无限资源类型

这些是 2.3 的其他子项。

---

## 2. 现状盘点（1.20.1 Forge）

已实现：

```text
enableInfiniteSource          总开关，默认 true
finiteTankCapacity            有限模式容量
maxItemRatePerSide            每面物品速率上限
maxItemTotalRate              物品总速率上限
maxFluidRatePerSideMb         每面流体速率上限
maxFluidTotalRateMb           流体总速率上限
item_filter / fluid_filter    全局过滤
```

未实现：

```text
专用服务器默认关闭
OP 权限门槛
维度黑名单 / 白名单
配方禁用
配置热重载命令
/infwhat 管理命令
审计日志
每机器独立上限（当前只有全局上限）
```

结论：

```text
2.3.0 不是从零做治理，而是补完“权限、维度、命令、审计、默认值”。
```

---

## 3. 版本矩阵与 API 差异

### 目标顺序

按 LTS 策略：

```text
第一批（Active + Modern LTS）
  1.20.1 Forge      Active
  1.20.1 NeoForge   Modern LTS

第二批（回移）
  1.16.5 Forge      Modern LTS

暂不做
  1.21.1 NeoForge   Active，等 1.20.1 实现稳定后再适配
  26.x              API 变化大，后置
  1.7.10 / 1.12.2   单独实验，不复用现代实现
  Fabric            2.3.0 不纳入
```

### 事件与 API

| 能力 | Forge 1.20.1 | NeoForge 1.20.1 | Forge 1.16.5 |
|---|---|---|---|
| 命令注册 | `RegisterCommandsEvent` | `RegisterCommandsEvent` | `RegisterCommandsEvent` |
| 权限判断 | `CommandSourceStack.hasPermission(2)` / `Player.hasPermissions(2)` | 同名 | 同名 |
| 配置 | `ForgeConfigSpec` | `ModConfigSpec`（兼容层） | `ForgeConfigSpec` |
| 生命周期 | `ServerLifecycleHooks` / `FMLServerStartedEvent` | 类似 | 类似 |
| 配方移除 | `RecipeManager` / 服务端生命周期 | 类似 | 类似 |
| 维度 id | `level.dimension().location()` | 同名 | 同名 |
| 专用服务器判断 | `server.isDedicatedServer()` | 同名 | 同名 |

> 具体 import 在实施阶段逐项验证；不把未验证的类名写死进核心逻辑。

---

## 4. 功能研究

### 4.1 专用服务器默认关闭

问题：

```text
enableInfiniteSource 默认 true
公共服一装就能刷资源
```

方案：

```text
新增 governance.dedicatedServerInfinite，默认 false
专用服务器上必须显式开启
单机/局域网不受影响
```

为什么不直接改 `enableInfiniteSource` 的默认值：

- 单机玩家不想每次开
- 配置默认值无法优雅地随 dist 变化
- 拆成独立开关更清晰

判定：

```text
if server != null && server.isDedicatedServer()
    require governance.dedicatedServerInfinite
```

### 4.2 OP 权限门槛

需求：

```text
只有 OP 能制作/放置/打开无限源 GUI/切换无限模式
```

方案：

```text
governance.requireOp，默认 false（不破坏现有整合包）
为 true 时：
  - 方块 use 检查 player.hasPermissions(2)
  - 制作/放置事件检查
  - GUI 打开前再次检查
```

风险：

- 有些整合包用 FTB Ranks/LuckPerms 自定义权限，而不只是 OP
- 2.3.0 先只支持原版 OP 等级，权限节点后置

### 4.3 每机器 / 全局速率上限

现状：

```text
已有全局每面/总速率上限
没有每台机器独立上限
```

方案：

```text
2.3.0 先不新增每机器字段
复用现有 sideRates 和全局 limits
管理命令只读展示
```

原因：

- 每机器上限需要改 NBT、GUI、复制器、网络同步
- 它属于配置细化，放进 2.4 Profiles 更合适

### 4.4 维度黑名单 / 白名单

方案：

```text
governance.dimensionBlacklist  默认空
governance.dimensionWhitelist  默认空（空 = 不启用白名单）
```

判定：

```text
whitelist 非空：只允许列表内维度
blacklist 命中：禁止
```

应用点：

- 方块 use
- 方块实体输出 tick
- GUI 状态提示

不能只在 GUI 拦，否则管道仍能抽取。

### 4.5 配方禁用

需求：

```text
服务器可以禁止无限源机器/复制器的配方
```

方案：

```text
governance.disableRecipes，默认 false
服务端加载完成后，从 RecipeManager 移除本 mod 的配方
```

风险：

- 不同版本 RecipeManager API 差异
- 需要处理 JEI/REI 缓存
- 重新加载后要重新移除

结论：

```text
可行性中等，放在 2.3.0 第二阶段；
第一版先提供配置项和命令提示，不阻塞权限/维度上线。
```

### 4.6 配置热重载

现状：

```text
Forge/NeoForge 的 TOML 配置在文件变化时通常会重新加载；
但是否立即影响已缓存字段需要验证。
```

方案：

```text
/infwhat reload
  → 触发配置重载
  → 重新读取治理字段
  → 反馈成功/失败
```

不直接手写 TOML 解析器，避免和 Forge 配置系统冲突。

如果 API 不支持可靠重载：

```text
命令提示管理员重启
不假装热重载成功
```

### 4.7 `/infwhat` 管理命令

权限等级：2（OP）

```text
/infwhat stats
  当前维度/全局机器数量、总速率、治理开关状态

/infwhat inspect <pos>
  查看某台机器的速率、维度、是否被治理拦截

/infwhat reload
  重载配置

/infwhat forceoff
  临时关闭本服无限模式（内存态，不写配置）
```

`forceoff` 是应急开关：

- 不修改配置文件
- 重启后恢复
- 审计记录操作者

### 4.8 审计日志

记录：

```text
谁在什么时间
在哪个维度/坐标
做了什么（开启/关闭/改速率/forceoff/reload）
结果
```

形式：

```text
logs/infwhat-audit.log
JSON Lines
```

只记录管理操作和治理拦截，不记录每 tick 输出，避免刷屏。

---

## 5. 关键风险

| 风险 | 影响 | 处理 |
|---|---|---|
| 配置重载 API 不可靠 | `/reload` 假成功 | 验证后再实现，否则提示重启 |
| 配方移除跨版本差异 | 构建失败/残留配方 | 分阶段，第一版不阻塞 |
| 权限只看 OP | 与权限插件不兼容 | 2.3.0 明确只支持 OP，后续加权限节点 |
| 维度检查只在 GUI | 管道仍可抽取 | 必须同时拦 block entity 输出 |
| 审计日志写盘阻塞 | 服务器卡顿 | 异步/缓冲写入，限制大小 |
| 多版本复制代码 | 维护爆炸 | 先 1.20.1 Forge，再 NeoForge/1.16.5 |

---

## 6. 推荐 MVP

第一版只做：

```text
1. governance.dedicatedServerInfinite
2. governance.requireOp
3. governance.dimensionBlacklist / Whitelist
4. /infwhat stats
5. /infwhat inspect
6. /infwhat forceoff
7. 审计日志
```

延后：

```text
配方禁用
配置热重载的强保证
每机器上限
权限节点
```

原因：

- 前四项就能让公共服“敢装”
- 配方/热重载风险高，容易拖慢整个 2.3.0
- 审计和命令是后续 Loot/Trade Studio 的基础

---

## 7. 验收标准

```text
[ ] 专用服务器默认不产出无限资源
[ ] 显式开启后正常产出
[ ] requireOp=true 时非 OP 无法打开/切换
[ ] 维度黑名单生效，管道也抽不到
[ ] /infwhat stats 能返回机器数量与治理状态
[ ] /infwhat inspect 能定位机器
[ ] /infwhat forceoff 立即停止输出
[ ] 审计日志有操作者/坐标/结果
[ ] 单机行为不被破坏
[ ] 构建通过，服务端启动无异常
```

---

## 8. 结论

```text
2.3.0 Servers 可行。
先做权限、维度、命令、审计；
配方禁用和热重载放到第二阶段；
每机器上限留给 2.4 Profiles。
```

下一步见实施文档。
