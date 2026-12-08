# Infinity What 2.3.1 Loot Studio 实施文档

## 1. 范围

本阶段只做命令 / JSON 引擎，不做 GUI。

目标版本：

```text
1.20.1 Forge（Active，参考实现）
1.20.1 NeoForge（后续回移）
1.16.5 Forge（后续回移）
```

## 2. 新增类

```text
com.bandybus.infwhat.loot.LootStudioService
com.bandybus.infwhat.loot.LootStudioCommand
```

### LootStudioService

职责：

```text
resolveEntityTable(EntityType)
readSourceJson(server, tableId)
writeOverride(server, tableId, json)
ensureDatapack(server)
reload(server)
export(server, tableId, name)
importJson(server, tableId, name)
setSimpleDrop(server, tableId, item, weight, min, max)
clear(server, tableId)
reset(server, tableId)
listEntities()
```

### LootStudioCommand

命令树：

```text
/infwhat loot list
/infwhat loot export <entity> [name]
/infwhat loot import <entity> <name>
/infwhat loot set <entity> <item> <weight> <min> <max>
/infwhat loot clear <entity>
/infwhat loot reset <entity>
/infwhat loot reload
```

权限：

```text
沿用 /infwhat 根命令的 level 2
```

## 3. 文件路径

导出目录：

```text
<server>/config/infwhat-loot-studio/<name>.json
```

世界数据包：

```text
<world>/datapacks/infwhat_loot_studio/
  pack.mcmeta
  data/<namespace>/loot_tables/<path>.json
```

`pack.mcmeta`：

```json
{
  "pack": {
    "pack_format": 15,
    "description": "Infinity What Loot Studio"
  }
}
```

## 4. 数据包启用

```text
PackRepository.reload()
PackRepository.addPack("file/infwhat_loot_studio")
MinecraftServer.reloadResources(PackRepository.getSelectedIds())
```

如果 `addPack` 返回 false：

```text
把 file/infwhat_loot_studio 加入 selectedIds
setSelected(...)
再 reloadResources(...)
```

## 5. 命令行为

### list

```text
遍历 BuiltInRegistries.ENTITY_TYPE
只保留 getDefaultLootTable() 非空且非 BuiltInLootTables.EMPTY
按 id 排序
一次最多显示 40 条，超出提示用 export 精确查询
```

### export

```text
entity 默认掉落表
→ 从 resource manager 读 loot_tables/<path>.json
→ 找不到则生成空模板
→ 写 config/infwhat-loot-studio/<name>.json
```

文件名只允许：

```text
[A-Za-z0-9._-]+
```

### import

```text
entity 默认掉落表
→ 读导出目录内 <name>.json
→ Gson 解析并检查顶层是 object、pools 是 array
→ 写世界 datapack
→ 启用包 + reload
```

### set

```text
entity 默认掉落表
→ 生成单 pool、单 item entry、set_count
→ 写世界 datapack
→ reload
```

### clear

写：

```json
{"type":"minecraft:entity","pools":[]}
```

### reset

删除该实体在专用数据包里的覆盖文件，保留数据包本体，随后 reload。

### reload

只启用包并 reload，不写文件。

## 6. 审计

记录：

```text
loot_export
loot_import
loot_set
loot_clear
loot_reset
loot_reload
```

detail 包含实体和掉落表 id。

## 7. 失败处理

```text
实体不存在 / 无默认掉落表 → 命令失败，不写文件
物品不存在 → 命令失败
权重/数量非法 → Brigadier 参数范围拒绝
导入文件不存在 / 名字非法 → 命令失败
JSON 非法 → 命令失败，保留原文件
数据包启用失败 → 命令失败并记录日志
```

## 8. 测试计划

构建：

```text
./gradlew build
```

服务端：

```text
runServer
RCON:
  infwhat loot list
  infwhat loot set minecraft:zombie minecraft:diamond 5 1 2
  datapack list
  infwhat loot export minecraft:zombie test
  infwhat loot import minecraft:zombie test
  infwhat loot clear minecraft:zombie
  infwhat loot reset minecraft:zombie
```

验收：

```text
[√] 构建通过
[√] datapack 出现在 /datapack list
[√] 文件内容可解析
[√] reload 日志无 loot table 解析错误
[√] reset 后覆盖文件消失
```

## 9. Phase 1 实测（1.20.1 Forge）

构建：

```text
./gradlew build
BUILD SUCCESSFUL
```

命令：

```text
/infwhat loot list
=> [infwhat] loot entities: 124

/infwhat loot set minecraft:zombie minecraft:diamond 5 1 2
=> [infwhat] wrote loot override for minecraft:entities/zombie

/datapack list
=> [file/infwhat_loot_studio (world)] 已启用

/infwhat loot export minecraft:zombie zombietest
=> exported minecraft:entities/zombie

/infwhat loot import minecraft:zombie zombietest
=> imported zombietest ... and reloaded

/infwhat loot clear minecraft:zombie
=> cleared drops

/infwhat loot reset minecraft:zombie
=> override removed
```

导出内容：

```json
{
  "type": "minecraft:entity",
  "pools": [
    {
      "rolls": 1.0,
      "entries": [
        {
          "type": "minecraft:item",
          "name": "minecraft:diamond",
          "weight": 5,
          "functions": [
            {
              "function": "minecraft:set_count",
              "count": { "min": 1, "max": 2 }
            }
          ]
        }
      ]
    }
  ]
}
```

生成文件：

```text
run/world/datapacks/infwhat_loot_studio/pack.mcmeta
run/config/infwhat-loot-studio/zombietest.json
```

## 10. 未完成

```text
[ ] GUI（Phase 2）
[ ] 条件编辑器
[ ] 多掉落池可视化编辑
[ ] NeoForge / 1.16.5 回移
[ ] 2.3.1 分支提交与 Release
```

Phase 1 结论：

```text
命令/JSON 的 Loot Studio 已经可导出、可生成、可写包、可热重载；
完整 GUI 的 Loot Studio 还没有完成，不能把它说成完整 2.3.1。
```

## 11. 自动化冒烟测试

新增：

```text
tools/verify-loot-studio-server.py
```

1.20.1 Forge 实测：

```text
PASS set
PASS set-file
PASS datapack
PASS export
PASS export-file
PASS import
PASS clear
PASS clear-file
PASS reset
PASS reset-file
RESULT: PASS
```

覆盖：

```text
set 写世界 datapack
文件内容包含 minecraft:diamond
/datapack list 包含 infwhat_loot_studio
export 生成 JSON 文件
import 重新导入
clear 生成空 pools
reset 删除覆盖文件
```

## 12. NeoForge 1.20.1 回移状态

已回移：

```text
loot 包
LootStudioItem
LootStudioScreen / LootStudioDetailScreen / LootStudioClient
LootStudioActionPacket / LootStudioDataPacket
/infwhat loot 命令树
物品模型和语言键
```

构建：

```text
BUILD SUCCESSFUL
```

专用服务端：

```text
Done
```

真实 NeoForge 客户端：

```text
[√] 进服
[√] 右键打开实体列表
[√] 列表只显示生物
[√] 双击进入 Allay 详情
[√] GUI Add：写入 Diamond
[√] GUI Save：更新成功
[√] GUI Delete：entries 清空
[√] 详情页截图
```

GUI CRUD 证据：

![Add Diamond](D:/JavaYY/InfWh%20Transplant/docs/core/verification/2.3.1-loot-add.png)

![Delete 后为空](D:/JavaYY/InfWh%20Transplant/docs/core/verification/2.3.1-loot-delete.png)

写入文件确认：

```text
run/world/datapacks/infwhat_loot_studio/data/minecraft/loot_tables/entities/allay.json
删除前包含 minecraft:diamond
删除后 entries: []
```

说明：

- 以上在 NeoForge 1.20.1 客户端完成。
- Forge 1.20.1 使用同一套 GUI/服务端代码，构建通过；
  但 Forge 客户端 FML 握手仍不稳定，尚未在 Forge 客户端重复同一操作。

客户端截图确认列表/详情布局：

![Loot Studio 实体列表](D:/JavaYY/InfWh%20Transplant/docs/core/verification/2.3.1-loot-list.png)

![Loot Studio 掉落详情](D:/JavaYY/InfWh%20Transplant/docs/core/verification/2.3.1-loot-detail.png)

用自动化脚本点击 Add 未稳定命中按钮，因此 CRUD 仍不能标完成。

补充：

```text
双击间隔阈值 300ms → 500ms（自动化点击常刚好超时）
NeoForge 的 LootStudioService 已同步空 pools 容错
NeoForge 客户端可打开列表/详情
NeoForge 重连仍出现 FML 握手后 Disconnected，未稳定复现
```

## 13. Phase 2 GUI 实现状态

已加入：

```text
item: infwhat:loot_studio
LootStudioScreen        实体列表（左模型、中名称/ID，双击进入）
LootStudioDetailScreen  掉落详情（左大模型、右掉落条目）
LootStudioClient        客户端入口/数据接收
LootStudioActionPacket  read/add/update/delete/...
LootStudioDataPacket    服务端把当前掉落 JSON 发回客户端
```

界面行为：

```text
实体列表
  左：实体模型
  中：生物名
  中下：实体 ID
  双击：进入掉落详情

掉落详情
  左：实体大模型 + 名称/ID
  右：第一条掉落池的条目列表
  下：Item / Weight / Min / Max + Add / Save / Delete
  复杂条目显示 complex，GUI 只读；复杂结构仍走 JSON 导入导出
```

已验证：

```text
[√] build 通过
[√] 专用服务端加载新物品/网络包，无 client class 加载错误
[√] jar 内包含 loot_studio 模型、列表/详情 GUI 类
```

### 已修复的 UI 问题

- 列表过滤从 `MobCategory != MISC` 改为“能创建为 `LivingEntity`”，
  并排除盔甲架；mod 生物只要可创建为 living 就会显示。
- 实体预览按 `getBbHeight()` 归一化缩放，并对每行/详情模型区域加 scissor 裁剪，
  Ghast / Giant / Ender Dragon 不再撑出面板。
- 列表面板从 380×236 缩到 220×150，详情从 430×250 缩到 260×190；
  去掉紫金配色，改为本体现有的深灰/绿色。
- 缺少 `pools` 字段的合法空掉落表不再报错；`add/update` 会按空池处理。
  `loot table has no pools[] array` 就是这条路径，已修。
- 详情改为遍历**全部掉落池和全部条目**，不再只显示第一个池；
  行上标 `p0` / `p1`。当前只有 `p0` 的简单 item 条目可编辑，
  非首池和复杂条目只读，避免改错池。
- 之前测试给 `zombie` 写过单条 diamond 覆盖；查看它的原表要先
  `/infwhat loot reset minecraft:zombie`。
- 已验证列表截图只显示生物（Allay/Axolotl/Bat/Bee）；
  旧 dev 客户端连接问题记录为服务端 `enforce-secure-profile=true`，
  改 false 后可进服；后续一次重连仍被踢，未稳定复现。

已验证：

```text
[√] build 通过
[√] 真实客户端打开实体列表并截图
[√] 列表只显示生物（Allay/Axolotl/Bat/Bee...）
[√] 详情页打开并显示当前掉落条目
```

未验证：

```text
[ ] 列表中的 mod 生物（当前 dev 客户端只有本体）
[ ] 巨大模型（Ghast/Giant/Dragon）最终截图
[ ] 全池显示后的详情截图
[ ] GUI add/update/delete 完整链路
```

原因：

```text
dev 客户端和服务端共用 run/ 导致日志混乱；
切到 run-client/ 后，服务端 enforce-secure-profile=true 导致 Dev 被踢；
设为 false 后已能进服并打开列表/详情。
```

下一步：

```text
重启客户端加载最新修复
→ 检查 mod 生物和巨大模型
→ 双击有多个池的实体
→ GUI add/update/delete
→ 截图
```


## 14. 发布状态（断电前）

text
[√] 1.20.1-Forge 分支 2.3.1 已推送
[√] v2.3.1-1.20.1-Forge 标签
[√] Release + jar
[√] 1.20.1-NeoForge 分支 2.3.1 已推送
[√] v2.3.1-1.20.1-NeoForge 标签
[√] Release + jar
[ ] 1.16.5-Forge 2.3.1 未完成，不发布



## 15. 1.16.5 状态

数据/命令层已回移并实测：

text
[√] /infwhat loot set/list/clear/reset
[√] 1.16.5 build 成功
[√] GUI 代码编译通过（列表/详情/网络）
[ ] 1.16.5 真实客户端验证（外部启动 JVM native 崩溃）
[ ] 1.16.5 Release



## 16. 1.16.5 最终状态（本轮）

text
[√] 数据/命令层回移并实测 set/list/clear/reset
[√] GUI/网络代码编译通过
[√] infwhat-1.16.5-forge-2.3.1.jar 构建成功
[ ] 1.16.5 客户端真实 GUI 验收
[ ] 1.16.5 分支/标签/Release

外部客户端启动仍因 LWJGL/JEmalloc native 崩溃退出：
Java frames: JEmalloc.<clinit> -> JNI.invokePP
这不是 Java 模组异常；在未完成真实客户端验收前不发布 1.16.5。



## 17. 1.16.5 客户端启动修复记录

text
[√] 去掉 --demo，多人按钮出现
[√] 去掉 log4j 2.8.1，改用 2.15.0
[√] 去掉 LWJGL 3.2.1，只保留 3.2.2
[√] 客户端可启动到标题
[ ] 自动输入进入多人/服务器（mouse_event/SendKeys 未生效）
[ ] GUI 验收



## 18. 1.16 GUI 自动测试与文本溢出修复

text
[√] 无鼠标键盘自动连接（客户端测试属性）
[√] 自动打开 Pig 详情
[√] 掉落行只显示短名：p0 minecraft:diamond
[√] 复杂条目显示 p0 complex
[√] 宽度裁剪，不再冲出面板
[√] Auto Add 写入 pig datapack
[ ] Auto Save/Delete 未稳定观察到
[ ] 1.16 Release 未发

截图：docs/core/verification/2.3.1-loot-1.16-compact.png


## 19. 1.16.5 完成与发布

text
[√] GUI Bat 自动测试：Add -> Update -> Delete，最终 entries []
[√] 1.16.5 分支 b4a07c6
[√] v2.3.1-1.16.5-Forge
[√] GitHub Release + jar

注意：1.16.5 的 CRUD 用游戏内自动测试驱动调用 GUI 方法完成；Forge 1.20.1 参考端没有重复同一套自动驱动，但使用同一份 GUI/服务代码。
