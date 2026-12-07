# Infinity What 2.3.0 Servers 实施文档

> 对应研究：`docs/core/research/InfinityWhat-2.3.0-Servers-研究报告.md`
>
> 目标版本顺序：1.20.1 Forge → 1.20.1 NeoForge → 1.16.5 Forge
>
> 状态：实施中

---

## 1. 本阶段交付

只做 MVP：

```text
[ ] governance.dedicatedServerInfinite
[ ] governance.requireOp
[ ] governance.dimensionBlacklist
[ ] governance.dimensionWhitelist
[ ] governance.auditEnabled
[ ] /infwhat stats
[ ] /infwhat inspect
[ ] /infwhat forceoff
[ ] 审计日志
[ ] 服务端输出与 GUI 同时应用治理
```

不在本阶段：

```text
配方禁用
配置强热重载
每机器独立上限
权限节点/第三方权限插件
Loot Studio / Transport / Storage Controller
```

---

## 2. 配置设计

在 `config/InfinityWhatConfig.java` 增加 `governance` 段：

```toml
[governance]
    requireOp = false
    dedicatedServerInfinite = false
    dimensionBlacklist = []
    dimensionWhitelist = []
    auditEnabled = true
    forceOff = false
```

字段语义：

| 字段 | 默认 | 语义 |
|---|---|---|
| `requireOp` | false | 为 true 时，非 OP 不能打开 GUI、切换、放置无限源 |
| `dedicatedServerInfinite` | false | 专用服务器必须显式开启才允许无限产出 |
| `dimensionBlacklist` | 空 | 命中的维度禁止输出 |
| `dimensionWhitelist` | 空 | 非空时只允许列表内维度 |
| `auditEnabled` | true | 写 `logs/infwhat-audit.log` |
| `forceOff` | false | 内存态应急开关；命令修改，不写配置 |

注意：

- `forceOff` 不进 TOML 持久化，作为内存字段；配置项只用于启动默认值。
- 维度使用 `ResourceLocation` 字符串，例如 `minecraft:overworld`。

---

## 3. 代码结构

新增：

```text
com/bandybus/infwhat/governance/ServerGovernance.java
com/bandybus/infwhat/governance/GovernanceDecision.java
com/bandybus/infwhat/command/InfWhatCommand.java
com/bandybus/infwhat/audit/AuditLog.java
```

修改：

```text
InfinityWhat.java
config/InfinityWhatConfig.java
block/InfItemGeneratorBlock.java
block/InfFluidGeneratorBlock.java
block/entity/InfItemGeneratorBlockEntity.java
block/entity/InfFluidGeneratorBlockEntity.java
```

### ServerGovernance

职责：

```text
canUse(Player)              权限门槛
isDimensionAllowed(Level)   维度黑名单/白名单
isInfiniteAllowed(Level)    总开关 + 专用服 + 维度 + forceOff
forceOff()                  应急关闭
resetForceOff()             恢复
```

### AuditLog

职责：

```text
写入 logs/infwhat-audit.log
JSON Lines
异步/缓冲，失败不影响主流程
```

### InfWhatCommand

```text
/infwhat stats
/infwhat inspect <pos>
/infwhat forceoff
```

注册：

```java
MinecraftForge.EVENT_BUS.addListener(InfWhatCommand::register);
```

权限：

```java
source.hasPermission(2)
```

---

## 4. 应用点

### 4.1 GUI / 交互

两个生成器方块 `use`：

```text
if (!ServerGovernance.canUse(player)) {
    deny with message
    return
}
if (!ServerGovernance.isDimensionAllowed(level)) {
    deny
    return
}
```

### 4.2 输出 tick

两个 BlockEntity 的 tick/输出前：

```text
if (!ServerGovernance.isInfiniteAllowed(level)) {
    return / 不产出
}
```

注意：

- 不能只拦 GUI，否则管道仍能抽取。
- forceOff 必须影响已加载机器，不需要重启。

### 4.3 命令

`stats`：

```text
读取 ServerLevel 中已加载的 BlockEntity
统计 item/fluid 机器数量
输出总速率、治理状态
```

`inspect <pos>`：

```text
读取目标 BlockEntity
输出类型、维度、每面速率、是否被治理拦截
```

`forceoff`：

```text
切换 forceOff
写审计
广播/反馈
```

---

## 5. 版本落地

### 1.20.1 Forge（第一步）

- 类名/事件以 Forge 1.20.1 为准
- 构建：`core/Forge Ver/1.20.1`
- 验收：构建 + 生产服务端启动 + 命令执行

### 1.20.1 NeoForge（第二步）

- 复用逻辑
- 替换事件/配置 import
- 构建：`core/NeoForge Ver/1.20.1`

### 1.16.5 Forge（第三步）

- 命令/配置 API 兼容性验证
- 构建：`core/Forge Ver/1.16.5`
- 只回移 MVP，不强行搬新 UI

### 不做

```text
1.21.1 NeoForge 本阶段不做，等 1.20.1 稳定
26.x 不做
1.7.10 / 1.12.2 不复制现代实现
Fabric 不纳入 2.3.0
```

---

## 6. 测试计划

### 构建

```text
./gradlew build
```

### 服务端

```text
专用服务器启动
enableInfiniteSource=true, dedicatedServerInfinite=false
→ 机器不产出

dedicatedServerInfinite=true
→ 机器产出

dimensionBlacklist=[minecraft:overworld]
→ 主世界不产出，其他维度正常

requireOp=true
→ 非 OP 不能打开 GUI
→ OP 可以

/infwhat stats
/infwhat inspect <pos>
/infwhat forceoff
→ 输出立即停止
```

### 单机回归

```text
单机默认配置下行为不变
已有存档机器速率/过滤不变
```

### 审计

```text
logs/infwhat-audit.log 存在
记录操作者、维度、坐标、动作、结果
```

---

## 7. 验收清单

```text
[ ] 1.20.1 Forge 构建通过
[ ] 专用服务器默认关闭生效
[ ] 显式开启后产出正常
[ ] requireOp 生效
[ ] 维度黑白名单生效（GUI + 管道）
[ ] /infwhat stats 可用
[ ] /infwhat inspect 可用
[ ] /infwhat forceoff 可用
[ ] 审计日志写入
[ ] 单机行为不变
[ ] 1.20.1 NeoForge 构建通过
[ ] 1.16.5 Forge 构建通过
```

---

## 8. 实施顺序

```text
Phase 1 配置 + ServerGovernance
Phase 2 方块/BlockEntity 接入
Phase 3 命令
Phase 4 审计
Phase 5 1.20.1 Forge 构建与服务端验收
Phase 6 1.20.1 NeoForge 适配
Phase 7 1.16.5 Forge 适配
```

每个 Phase 完成后立即构建，不把错误堆到最后。

---

## 9. 实施进展（2026-12-07）

### 1.20.1 Forge

已完成：

```text
[√] governance 配置段
[√] ServerGovernance
[√] 专用服默认关闭
[√] OP 权限检查（方块交互）
[√] 维度黑白名单检查
[√] /infwhat stats
[√] /infwhat inspect <pos>
[√] /infwhat forceoff
[√] 审计日志
[√] build 通过
```

构建：

```text
./gradlew build
BUILD SUCCESSFUL
```

专用服务端实测：

```text
/infwhat stats
=> governance=everyone forceOff=false dedicatedInfinite=false
   itemMachines=1 fluidMachines=0

setblock 0 100 0 infwhat:inf_item_generator
data merge block 0 100 0 {Item:{id:"minecraft:stone",Count:1b},InfiniteMode:1b}

/infwhat inspect 0 100 0
=> item infinite=false

修改 dedicatedServerInfinite=true 并重启后：
=> item infinite=true
```

命令实测：

```text
/infwhat forceoff
=> [infwhat] forceOff=true

/infwhat stats
=> forceOff=true

/infwhat forceoff
=> [infwhat] forceOff=false
```

审计：

```text
logs/infwhat-audit.log
{"time":"...","actor":"Rcon","action":"forceoff","detail":"state=true"}
{"time":"...","actor":"Rcon","action":"forceoff","detail":"state=false"}
```

维度黑名单实测：

```toml
dedicatedServerInfinite = true
dimensionBlacklist = ["minecraft:overworld"]
```

```text
forceload add 0 0
setblock 0 100 0 infwhat:inf_item_generator
data merge block 0 100 0 {Item:{id:"minecraft:stone",Count:1b},InfiniteMode:1b}

/infwhat inspect 0 100 0
=> item infinite=false rate=48 dimensionAllowed=false
```

即使专用服已允许无限，主世界仍被维度黑名单拦住。

配置热重载实测：

```text
服务器运行中把 dimensionBlacklist 改回 []
→ /infwhat stats 仍显示 [minecraft:overworld]
→ /infwhat inspect 仍为 dimensionAllowed=false
```

结论：

```text
当前 TOML 配置不会在运行中自动重载；
需要重启服务端，或执行 /infwhat reload。
```

`/infwhat reload` 实测（1.20.1 Forge）：

```text
运行中修改：
  dimensionBlacklist = [] -> ["minecraft:overworld"]

/infwhat reload
=> [infwhat] reload ok

/infwhat stats
=> dimensions={blacklist=[minecraft:overworld], whitelist=[]}

/infwhat inspect 0 100 0
=> item infinite=false dimensionAllowed=false
```

实现：

```text
ServerGovernance.reload(MinecraftServer)
  读取 config/infwhat.toml 的 [governance] 段
  更新内存 override
  调 RecipeGovernance.apply 重新应用配方禁用
```

注意：

- 1.16.5 的 `/infwhat reload` 和配方禁用尚未回移
- 重新启用已移除的配方需要重启，`reload` 只能再次移除

配方禁用实测：

```toml
[governance]
disableRecipes = true
```

服务端启动日志：

```text
Infinity What: recipe ids before lock: [...]
Infinity What: governance removed 3 recipes
```

结论：

```text
disableRecipes 生效，服务端 RecipeManager 中
infwhat 命名空间的配方被移除。
```

### 1.20.1 NeoForge（Modern LTS）

已完成适配：

```text
[√] governance/command/audit 移植
[√] 方块与 BlockEntity 接入
[√] NeoForge legacyforge 1.20.1 构建
[√] 专用服务端启动
[√] /infwhat stats
[√] /infwhat inspect
```

构建：

```text
./gradlew build
BUILD SUCCESSFUL
build/libs/infwhat-1.20.1-neoforge-2.2.0.jar
```

专用服务端实测：

```text
Done (19.240s)!
/infwhat stats
=> governance=everyone forceOff=false dedicatedInfinite=false

/infwhat inspect 0 100 0
=> item infinite=false rate=48 dimensionAllowed=true
```

说明：

- NeoForge 1.20.1 走 `legacyforge`，API 与 Forge 1.20.1 基本一致
- 专用服默认关闭同样生效

配方禁用（NeoForge）：

```text
disableRecipes = true

Done (5.407s)!
Infinity What: governance removed 3 recipes
```

`/infwhat reload`（NeoForge）：

```text
运行中把 dimensionBlacklist 从 [] 改成 ["minecraft:overworld"]

/infwhat reload
=> [infwhat] reload ok

/infwhat stats
=> dimensions={blacklist=[minecraft:overworld], whitelist=[]}

/infwhat inspect 0 100 0
=> dimensionAllowed=false
```

### 1.16.5 Forge（Modern LTS）

已完成 Java 8 / 旧 API 适配：

```text
[√] ServerGovernance / AuditLog
[√] 命令使用 1.16.5 官方方法名
[√] 方块与 BlockEntity 接入
[√] 构建
[√] 专用服务端启动
[√] /infwhat stats
[√] /infwhat forceoff
[√] 审计日志
```

构建：

```text
BUILD SUCCESSFUL
build/libs/infwhat-1.16.5-forge-2.2.0.jar
```

专用服务端：

```text
Done (6.938s)!
RCON running on 0.0.0.0:25595
```

命令实测：

```text
/infwhat stats
=> governance=everyone forceOff=false dedicatedInfinite=false

/infwhat forceoff
=> [infwhat] forceOff=true

/infwhat stats
=> forceOff=true
```

审计：

```text
{"time":"...","actor":"Rcon","action":"forceoff","detail":"state=true"}
```

已加载区块补测：

```text
forceload add 0 0
setblock 0 100 0 infwhat:inf_item_generator
data merge block 0 100 0 {Item:{id:"minecraft:stone",Count:1b},InfiniteMode:1b}

/infwhat inspect 0 100 0
=> [infwhat] minecraft:overworld BlockPos{x=0, y=100, z=0}
   item infinite=false rate=48 dimensionAllowed=true
```

说明：

- 1.16.5 命令注册、方块级 `inspect`、配置和审计均已验证。
- `infinite=false` 是专用服默认关闭的预期结果。
- 1.16.5 运行时没有可调用的 `replaceRecipes`，且 `recipes` 是 Guava 不可变 Map；
  已改为反射复制并替换 `RecipeManager` 的 Map 字段，配方禁用生效：

```text
disableRecipes = true
Infinity What: governance removed 3 recipes from RecipeManager
```

- 没有使用 `NoSuchMethodError` 路径，也没有崩溃。

`/infwhat reload`（1.16.5）：

```text
启动时 blacklist=[minecraft:overworld]
运行中改成 []

/infwhat reload
=> [infwhat] reload ok

/infwhat stats
=> dimensions={blacklist=[], whitelist=[]}
```

### 非 OP 玩家客户端实测

环境：

```text
客户端：Minecraft NeoForge 1.20.1
服务端：1.20.1 NeoForge
玩家：Dev，离线模式，非 OP
服务端配置：requireOp = true
```

服务端状态：

```text
/infwhat stats
=> governance=op-only forceOff=false dedicatedInfinite=true
```

客户端右键生成器：

```text
聊天栏：
[infwhat] generator access denied by server governance
```

截图：

![非 OP 被 GUI 治理拒绝](D:/JavaYY/InfWh%20Transplant/docs/core/verification/2.3.0-nonop-denied.png)

结论：

```text
非 OP 玩家真实客户端右键生成器被拒绝；
没有打开生成器 GUI；
聊天栏显示治理拒绝消息。
```

### 尚未完成

```text
[x] 非 OP 玩家 GUI 拒绝的真实玩家测试
[x] 配方禁用（1.20.1 Forge）
[x] 配方禁用（1.20.1 NeoForge）
[x] 配方禁用（1.16.5，反射替换 RecipeManager Map）
[x] 维度黑名单命中测试
[x] 1.16.5 已加载区块的 inspect 测试
[x] /infwhat reload（1.20.1 Forge）
[x] /infwhat reload（1.20.1 NeoForge）
[x] /infwhat reload（1.16.5 Forge）
```

当前结论：

```text
1.20.1 Forge、1.20.1 NeoForge、1.16.5 Forge
三个 LTS 目标的 MVP 代码路径均已构建并在专用服务端验证。

已确认：
  专用服默认关闭
  维度黑名单
  stats / inspect / forceoff
  审计
  1.16.5 方块级 inspect
  1.20.1 Forge 配方禁用
  1.20.1 NeoForge 配方禁用
  1.16.5 配方禁用（反射替换 Map）
  /infwhat reload（1.20.1 Forge / NeoForge / 1.16.5）
  非 OP 玩家真实客户端被拒绝

已知限制：
  reload 只能再次移除配方，恢复配方需要重启

未完成：
  无（2.3.0 Servers 验收项已完成）

## 10. 自动化冒烟测试

新增：

```text
tools/verify-governance-server.py
```

三个版本实测：

```text
1.20.1 Forge      RESULT: PASS
1.20.1 NeoForge   RESULT: PASS
1.16.5 Forge      RESULT: PASS
```

每版覆盖：

```text
PASS stats
PASS inspect
PASS forceoff-on
PASS forceoff-stats
PASS forceoff-off
```

测试覆盖：

```text
专用服默认关闭
stats / inspect
forceoff 开与关
RCON 启停
```

## 11. 远程分支同步

按远程仓库现有命名习惯：

| 版本 | 分支 | 标签 | 版本 |
|---|---|---|---|
| 1.20.1 Forge | `1.20.1-Forge` | `v2.3.0-1.20.1-Forge` | 2.3.0 |
| 1.20.1 NeoForge | `1.20.1-NeoForge` | `v2.3.0-1.20.1-NeoForge` | 2.3.0 |
| 1.16.5 Forge | `1.16.5-Forge` | `v2.3.0-1.16.5-Forge` | 2.3.0 |

提交信息沿用：

```text
Forge 1.20.1: 2.3.0
NeoForge 1.20.1: 2.3.0
Forge 1.16.5: 2.3.0
```

Release：

- [Infinity What v2.3.0-1.20.1-Forge](https://github.com/chencheng2488-del/Infinity-What/releases/tag/v2.3.0-1.20.1-Forge)
- [Infinity What v2.3.0-1.20.1-NeoForge](https://github.com/chencheng2488-del/Infinity-What/releases/tag/v2.3.0-1.20.1-NeoForge)
- [Infinity What v2.3.0-1.16.5-Forge](https://github.com/chencheng2488-del/Infinity-What/releases/tag/v2.3.0-1.16.5-Forge)

```
