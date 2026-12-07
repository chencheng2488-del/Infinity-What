# Infinity What 2.3.1 Loot Studio 研究报告

## 1. 目标

生物掉落表热编辑：

```text
选择实体
→ 读取/导出原始掉落表
→ 编辑掉落池、权重、数量
→ 写入世界 datapack
→ /reload 生效
→ 导入/导出 JSON
```

2.3.1 是 2.3 Platform 的第二个子项，复用 2.3.0 的 OP 权限、审计和 `/infwhat` 命令基础。

## 2. 阶段拆分

### Phase 1（本次）

```text
命令 / JSON 引擎
  /infwhat loot list
  /infwhat loot export <entity> [name]
  /infwhat loot import <entity> <name>
  /infwhat loot set <entity> <item> <weight> <min> <max>
  /infwhat loot clear <entity>
  /infwhat loot reset <entity>
  /infwhat loot reload
```

能力：

```text
选择实体
导出原始 JSON
生成单掉落池
设置物品、权重、最小/最大数量
写入世界 datapack
热重载
导入任意合法 JSON（覆盖条件等复杂结构）
```

### Phase 2（进行中）

```text
GUI
  - 实体选择列表
  - 掉落池树
  - 权重/数量输入
  - 条件编辑
  - 预览
```

当前已实现最小 GUI 物品/界面/动作包，构建和专用服加载通过；
真实客户端打开与按钮链路尚未验收，仍不能标为完成。

## 3. 1.20.1 关键 API

| 用途 | API |
|---|---|
| 实体注册表 | `BuiltInRegistries.ENTITY_TYPE` |
| 默认掉落表 | `EntityType#getDefaultLootTable()` |
| 空表 | `BuiltInLootTables.EMPTY` |
| 读原表 | `MinecraftServer#getResourceManager()` |
| 数据包路径 | `MinecraftServer#getWorldPath(LevelResource.ROOT)` |
| 数据包仓库 | `MinecraftServer#getPackRepository()` |
| 热重载 | `MinecraftServer#reloadResources(...)` |
| JSON | Gson |

## 4. 数据包布局

生成包：

```text
<world>/datapacks/infwhat_loot_studio/
  pack.mcmeta
  data/<namespace>/loot_tables/<path>.json
```

`<path>` 来自实体默认掉落表，例如：

```text
minecraft:entities/zombie
→ data/minecraft/loot_tables/entities/zombie.json
```

包 id：

```text
file/infwhat_loot_studio
```

## 5. 编辑模型

Phase 1 的 `set` 生成：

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

复杂条件不通过参数拼装，走：

```text
export → 外部编辑 → import
```

这样不会在 Phase 1 造一个不完整的条件编辑器。

## 6. 风险

| 风险 | 处理 |
|---|---|
| 实体没有默认掉落表 | 命令拒绝并提示 |
| 数据包未选中 | 写入后 `PackRepository.addPack` |
| 同名数据包已存在 | 复用专用包目录，不覆盖其他包 |
| 导入路径穿越 | 只允许导出目录内的文件名 |
| JSON 非法 | 解析失败，拒绝写入 |
| 热重载异步 | 调用 `reloadResources`，记录日志 |
| 多版本 API 差异 | Phase 1 先在 1.20.1 Forge 验证，再回移 |
| GUI 复杂 | 明确留到 Phase 2 |

## 7. MVP 验收

```text
[√] /infwhat loot list 返回实体列表
[√] export 生成 JSON 文件
[√] set 生成掉落表并写入 datapack
[√] import 导入合法 JSON
[√] clear 生成空掉落表
[√] reset 删除覆盖文件
[√] /datapack list 能看到 infwhat_loot_studio
[√] reload 后无掉落表解析错误
[ ] 非 OP 无法执行（沿用 2.3.0 根命令权限，未单独做客户端测试）
[√] 审计记录 set/import/reset
```

## 8. 结论

Phase 1 用命令和 JSON 完成“可选择、可编辑、可写包、可重载、可导入导出”的闭环；
Phase 2 再做人机界面。这样 2.3.1 不依赖一个尚未成型的 GUI 才能落地。
