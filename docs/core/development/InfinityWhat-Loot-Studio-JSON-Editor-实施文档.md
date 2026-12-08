# Infinity What：游戏内 Loot JSON 编辑器 实施文档

```text
目标：1.20.1 Forge 参考端先完成，再回移 NeoForge / 1.16.5
前置：Loot Studio 2.3.1 已发布
原则：先逻辑层，再渲染层；每阶段可独立验收
```

## 1. 现有基线

1.20.1 Forge：

```text
client/screen/LootStudioScreen.java
client/screen/LootStudioDetailScreen.java
loot/LootStudioService.java
network/ModNetworking.java（action id 4，data id 5）
```

详情页当前有简单 item 的 Add/Save/Delete，但复杂条目只读。  
编辑器入口将放在详情页的 `JSON` 按钮。

## 2. 新增文件（1.20.1 Forge）

```text
client/screen/LootStudioJsonEditorScreen.java
client/screen/json/JsonTextBuffer.java
client/screen/json/JsonToken.java
client/screen/json/JsonTokenizer.java
client/screen/json/JsonLine.java
client/screen/json/JsonStructureNode.java
client/screen/json/JsonStructureBuilder.java
```

后续阶段：

```text
client/screen/json/JsonModuleForm.java
client/screen/json/JsonFormRegistry.java
```

服务端：

```text
loot/LootStudioService#writeJsonOverride
network/ModNetworking：id 6 SaveJsonPacket
```

## 3. 文本缓冲

`JsonTextBuffer` 不依赖 Minecraft 渲染：

```text
List<String> lines
cursorLine / cursorColumn
desiredColumn
scrollLine / scrollColumn
dirty
```

操作：

```text
insert(String)
newline()
backspace()
delete()
moveLeft/Right/Up/Down/Home/End
setText(String)
getText()
```

先不做选区；Shift+方向键留到阶段 1B。  
所有文本操作使用 `String`/`StringBuilder`，不直接操作 `Font`。

## 4. Tokenizer

`JsonTokenizer` 按 JSON 语法切 token：

```text
STRING
NUMBER
LITERAL（true/false/null）
PUNCTUATION（{ } [ ] : ,）
KEY（对象键中的字符串）
WHITESPACE
ERROR
```

高亮规则：

```text
key         #9CDCFE
string      #CE9178
number      #B5CEA8
literal     #569CD6
punct       #D4D4D4
error       #F44747
```

括号匹配：光标位于括号旁时查找同层配对，配对括号使用 `#FFD700` 边框或背景。

## 5. 错误定位

客户端：

```text
Gson JsonParser.parseString
成功：清空错误
失败：JsonSyntaxException 的 message；无法稳定拿到 offset 时标到第 1 行
```

阶段 2 可加入手写解析器，提供精确 offset。  
服务端保存时再次解析，失败返回 `[infwhat] JSON 错误: ...`。

## 6. 屏幕布局

```text
┌ 活动栏 ┬ 侧栏结构树 ┬ 编辑区 ─────────────┐
│ 结构   │ loot_table   │ tab: tableId        │
│ JSON   │ └ pools[0]   │ 1  {                │
│ 表单   │   └ entries  │ 2    "pools": [     │
│ 返回   │              │ 3      ...          │
├────────┴──────────────┴─────────────────────┤
│ 状态栏：JSON  行:列  错误:0  已保存/未保存  │
└─────────────────────────────────────────────┘
```

尺寸：

```text
活动栏 22
侧栏 110
顶部 tab 18
状态栏 14
编辑区 = 剩余
```

小窗口时侧栏可折叠；不把编辑区压到 260×190。

## 7. 保存协议

新增 packet id 6：

```text
SaveJsonPacket
  table: String
  json: String
```

服务端 `handleSaveJson`：

```text
1. sender 必须存在
2. table 必须在 ForgeRegistries.ENTITIES 有默认 loot table
3. json 长度 <= 1 MiB
4. Gson 解析为 JsonObject
5. LootStudioService.writeJsonOverride(server, table, json)
6. reload
7. 回送 LootStudioDataPacket
```

失败回送 action 消息，不抛到客户端线程。

## 8. 验收

阶段 1：

```text
[ ] 打开 JSON 编辑器
[ ] 高亮正确（key/string/number/punct）
[ ] 编辑后保存
[ ] 服务端文件内容等于编辑器内容
[ ] 错误 JSON 不写文件
[ ] 真实客户端截图
```

阶段 2：

```text
[ ] 结构树展开/折叠
[ ] 节点跳转到对应行
```

阶段 3：

```text
[ ] item 表单修改 weight
[ ] random_chance 表单修改 chance
[ ] 表单修改与 JSON 文本同步
```

## 9. 回移策略

逻辑层尽量复制：

```text
JsonTextBuffer / JsonTokenizer / JsonStructureNode
```

渲染层分开：

```text
1.20.1 Forge / NeoForge：GuiGraphics
1.16.5 Forge：MatrixStack + AbstractGui
```

网络层：

```text
1.20.1 Forge/Neo：FriendlyByteBuf
1.16.5：PacketBuffer
```

## 10. 实施顺序

```text
1. JsonTextBuffer + tokenizer + 单元测试
2. 1.20.1 编辑器屏幕（只读/编辑/高亮）
3. 详情页 JSON 按钮 + 保存包
4. 服务端 writeJsonOverride + 校验
5. 结构树
6. 模块化表单
7. 回移 Neo/1.16
8. 分支/标签/Release
```


## 11. 阶段 1 进度（本轮）

text
[√] JsonTextBuffer
[√] JsonTokenizer
[√] 结构树模型
[√] VS Code 布局（活动栏/侧栏/编辑区/状态栏）
[√] 行号、语法高亮、括号高亮
[√] 横向滚动条 / Shift+滚轮 / Ctrl+左右
[√] A-/A+ 字号（0.75~2.0）
[√] 活动栏 JSON / 结构树 / 表单 视图切换
[√] 结构树折叠点击
[ ] 结构树节点跳转 JSON 行列
[ ] 表单实装
[ ] 保存包端到端测试

截图：docs/core/verification/2.3.1-json-editor-stage1.png


## 12. NeoForge 保存端到端证据（通过）

text
[√] Neo 客户端连接 dedicated server
[√] 编辑器 testSetJson -> SaveJsonPacket id 6
[√] 服务端二次解析 + writeOverride
[√] run/world/datapacks/infwhat_loot_studio/.../pig.json
[√] 文件 weight=7 与编辑器输入一致

证据：
- docs/core/verification/2.3.1-json-editor-save.log
- docs/core/verification/2.3.1-json-editor-save-pig.json

未完成：
[ ] 表单按钮改 weight -> 保存的端到端复测（当前只有代码与编译）
[ ] 1.20.1 Forge 参考端同样的保存复测
[ ] 1.16.5 回移


## 13. 表单保存端到端证据（通过）

text
[√] 选中简单 item 条目
[√] FORM 卡片显示 WEIGHT / MIN / MAX
[√] testAdjust(weight, +6) 从 5 改到 11
[√] SaveJsonPacket -> 服务端 -> pig.json weight=11

证据：
- docs/core/verification/2.3.1-json-editor-form-save.png
- docs/core/verification/2.3.1-json-editor-form-pig.json
- docs/core/verification/2.3.1-json-editor-form-save.log


## 14. Forge 参考端表单保存证据（通过）

text
[√] 真实 Forge 1.20.1 客户端连接 Forge dedicated server
[√] 编辑器 FORM 卡片 weight 5 -> 11
[√] SaveJsonPacket -> pig.json weight=11

证据：
- docs/core/verification/2.3.1-json-editor-form-save-forge.png
- docs/core/verification/2.3.1-json-editor-form-pig-forge.json
- docs/core/verification/2.3.1-json-editor-form-save-forge.log


## 15. 1.16.5 回移进度

text
[√] JsonTextBuffer / JsonTokenizer / JsonStructureNode 复制
[√] 1.16 JsonTokenizer 改为 Java 8（去掉 record/switch expression）
[√] LootStudioJsonEditorScreen（MatrixStack 版）编译
[√] 详情页 JSON 按钮 + rawJson
[√] SaveJsonPacket id 6（PacketBuffer）
[√] LootStudioService.writeJsonOverride
[ ] 1.16 真实客户端渲染测试
[ ] 1.16 保存测试
[ ] 1.16 FORM/结构树完整功能


## 16. 1.16.5 真实客户端渲染（通过）

text
[√] 1.16.5 客户端启动
[√] JSON 编辑器打开
[√] 结构树显示
[√] 语法高亮/行号
[√] 侧栏裁剪
[ ] 1.16 FORM
[ ] 1.16 保存端到端

截图：docs/core/verification/2.3.1-json-editor-116-render.png


## 17. 1.16.5 FORM 渲染（通过）

text
[√] 1.16 FORM 卡片显示 WEIGHT/MIN/MAX
[√] 1.16 testAdjust(weight,+6) -> 11
[√] 非 JSON 视图只画主区，消除双树重叠
[ ] 1.16 保存端到端（测试服未成功进服/落盘）

截图：docs/core/verification/2.3.1-json-editor-116-form.png


## 18. 1.16.5 保存端到端（通过）

text
[√] 1.16 客户端显式 ConnectingScreen 进服
[√] FORM weight 5 -> 11
[√] SaveJsonPacket -> 服务端
[√] pig.json weight=11

根因修复：客户端 screen 为空时测试不再提前 return；详情页 level==null 不创建预览实体。

证据：
- docs/core/verification/2.3.1-json-editor-116-save.png
- docs/core/verification/2.3.1-json-editor-116-save-pig.json
- docs/core/verification/2.3.1-json-editor-116-save.log


## 19. 2.3.2 发布

text
[√] v2.3.2-1.20.1-Forge
[√] v2.3.2-1.20.1-NeoForge
[√] v2.3.2-1.16.5-Forge
[√] clean build，jar 内无 AutoTest

发布范围：JSON 编辑器、结构树、简单 item FORM、服务端保存。

仍未完成：
[ ] 复杂 entry/condition/function 的模块化卡片
[ ] Scratch 式插槽/拖拽
[ ] 精确 JSON 错误 offset
[ ] 1.16 结构树跳转细节

Release: https://github.com/chencheng2488-del/Infinity-What/releases


## 20. 错误定位（已实现，未发布）

text
[√] Gson 异常 message 提取 line/column
[√] 错误行红色背景
[√] 状态栏显示 Lx:Cy
[√] Forge / Neo / 1.16 编译通过
[ ] 真实客户端错误 JSON 截图

这些改动未进入 2.3.2 release，需 2.3.3。
