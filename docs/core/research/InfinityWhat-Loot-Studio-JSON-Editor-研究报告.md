# Infinity What：游戏内 VS Code 风格 Loot JSON 编辑器 研究报告

```text
状态：设计基线
目标版本：1.20.1 Forge 先做参考端，再回移 1.20.1 NeoForge / 1.16.5 Forge
关联功能：Loot Studio 2.3.1+
```

## 1. 需求

在游戏内提供一个可编辑复杂掉落表的 JSON 编辑器，要求：

```text
[ ] 多行 JSON 文本编辑
[ ] 语法高亮
[ ] 行号、当前行、括号匹配
[ ] JSON 解析错误定位
[ ] 可折叠结构树（loot_table / pools / entries / functions / conditions）
[ ] 常用节点模块化表单
[ ] 服务端二次校验后写 world datapack
[ ] VS Code 风格，但使用 Minecraft 像素字体
[ ] 保留简单 item 的图形化 CRUD，不强迫用户写 JSON
```

非目标：

```text
[ ] 完整实现 VS Code 的扩展/命令面板/多文件工作区
[ ] 在客户端直接写磁盘
[ ] 绕过服务端权限/路径校验
[ ] 一次覆盖 Minecraft 全部战利品节点类型
```

## 2. VS Code 界面参考

采用 VS Code Dark+ 的信息层级，而不是复刻所有控件：

| 区域 | VS Code | 像素版 |
|---|---|---|
| 最左活动栏 | 图标 | 4 个 18px 图标：结构 / JSON / 表单 / 返回 |
| 侧栏 | 文件树 | 可折叠 loot 结构树 |
| 编辑区 | Monaco | 自绘多行文本 + 行号 + 高亮 |
| 顶部标签 | 文件 tab | `tableId` 单 tab |
| 面包屑 | 路径 | `entity > table > pools[0] > entries[0]` |
| 底部状态栏 | 语言/错误 | JSON / 行:列 / 错误数 / 保存状态 |

参考色（Dark+ 近似值）：

```text
editor bg      #1E1E1E
sidebar bg     #252526
activity bg    #333333
status bar     #007ACC
text           #D4D4D4
muted          #858585
keyword        #569CD6
string         #CE9178
number         #B5CEA8
comment        #6A9955
error          #F44747
selection      #264F78
```

实现时转成 `0xFF......` ARGB，并保持现有 Loot Studio 的深灰/绿色主调，只把蓝色状态栏用于编辑器。

## 3. Minecraft 客户端约束

### 3.1 没有原生多行输入

1.16/1.20 的 `EditBox` 是单行控件，缺少：

```text
多行换行
选区
语法着色
行号
括号匹配
错误行
```

不能把 JSON 塞进 `EditBox`。必须实现自定义文本缓冲和绘制。

### 3.2 输入事件

1.20.1：

```text
Screen#keyPressed(int keyCode, int scanCode, int modifiers)
Screen#charTyped(char codePoint, int modifiers)
Screen#mouseClicked(double, double, int)
Screen#mouseScrolled(double, double, double)
```

1.16.5 使用 `MatrixStack` 绘制，1.20 使用 `GuiGraphics`；文本缓冲/JSON 逻辑应独立于渲染层。

### 3.3 文本宽度与字体

像素字体宽度不等宽，不能用 `字符数 × 8`：

```text
font.width(String)
font.lineHeight
```

绘制必须按 token 分段，避免整行一个颜色。

### 3.4 剪贴板

通过 `Minecraft.getInstance().keyboardHandler` 读/写系统剪贴板。

### 3.5 性能

Loot JSON 通常小于 100 KB。编辑器仅绘制可见行，结构树只展开可见节点；不在每帧重新解析整份 JSON。

## 4. 数据与校验架构

```text
客户端：
  raw JSON string
  -> JsonParser 解析（用于高亮/树/错误）
  -> 结构树/表单（模型）
  -> 保存时序列化
  -> SendSaveJsonPacket(tableId, json)

服务端：
  接收 packet
  -> 长度上限（例如 1 MiB）
  -> Gson 解析 + 顶层对象校验
  -> 路径必须落在 loot_tables 数据目录
  -> 写 world datapack
  -> reload
  -> 回送 data packet 或错误消息
```

客户端解析只用于编辑体验，**不能作为安全边界**。服务端必须重新解析并限制文件路径。

## 5. 结构树模型

统一节点：

```text
JsonNode
  path: pools[0].entries[1].functions[0]
  type: pool / entry / function / condition / value
  kind: item / alternatives / group / sequence / loot_table / ...
  children
```

树只负责导航和展开；模块化表单只对已支持的类型生成输入控件，未知类型回退到只读 JSON 片段。

第一批支持：

```text
entries: item / alternatives / group / sequence / loot_table
conditions: random_chance / entity_properties / killed_by_player
functions: set_count / enchant_randomly / set_nbt
```

## 6. 分阶段与验收

### 阶段 1：文本编辑器

```text
[ ] 全屏 VS Code 布局
[ ] 行号、当前行、滚动
[ ] JSON token 高亮
[ ] 括号匹配
[ ] 错误行/错误消息
[ ] 光标、换行、退格、删除、Home/End
[ ] 保存包 + 服务端校验
```

### 阶段 2：结构树

```text
[ ] pools/entries/functions/conditions 折叠
[ ] 点击节点跳转到对应 JSON 行列
[ ] 面包屑
```

### 阶段 3：模块化表单

```text
[ ] item 表单
[ ] random_chance 表单
[ ] set_count 表单
[ ] 新增/删除条目
[ ] 表单与 JSON 双向同步
```

### 阶段 4：回移

```text
[ ] 1.20.1 NeoForge
[ ] 1.16.5 Forge（MatrixStack / Screen API 差异）
[ ] 分支、标签、Release
```

## 7. 风险

| 风险 | 处理 |
|---|---|
| 自绘文本编辑器输入状态复杂 | 先做无选区版本，逐步加 Shift 选择 |
| 中文 IME | JSON 以 ASCII 为主，先不支持中文输入法候选框 |
| 1.16 与 1.20 API 差异 | 逻辑层独立，渲染适配层分开 |
| 表单与 JSON 同步丢失注释/未知字段 | JSON 模型保留原始 JsonObject，表单只改已知字段 |
| 服务端写入安全 | 服务端二次解析、路径 normalize、大小上限 |
| 大文件卡顿 | 只绘制可见行，缓存 token 行 |

## 8. 参考

- VS Code Dark+ 默认主题色（VS Code 内置主题的近似色值，用于像素适配）
- Minecraft 1.20.1 `Screen` / `GuiGraphics` / `EditBox` API
- Minecraft 1.16.5 `Screen` / `MatrixStack` API
- 现有 Loot Studio 2.3.1 的 `LootStudioService`、`LootStudioDetailScreen`、`ModNetworking`
