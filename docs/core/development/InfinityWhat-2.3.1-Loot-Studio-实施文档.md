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

## 11. Phase 2 GUI 实现状态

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

未验证：

```text
[ ] 真实客户端打开实体列表
[ ] 双击进入详情
[ ] read/add/update/delete 的客户端完整链路
[ ] GUI 截图
```

原因：

```text
dev 客户端 quickPlay 能发出连接，但服务端最后记录
"lost connection: Disconnected"，客户端回到标题界面；
没有拿到可用的 GUI 画面，因此不能标记 GUI 已验收。
```

下一步：

```text
修复客户端连接/启动参数
→ 进服
→ /give Dev infwhat:loot_studio
→ 右键打开列表
→ 双击实体
→ 增删改一条掉落
→ 截图
```
