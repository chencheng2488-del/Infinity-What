# Loot Studio JSON 编辑器 2.3.3+ 任务清单

```text
目标轮数：1000
基线：2.3.2 已发布（编辑器 + 结构树 + 简单 item FORM + 三端保存）
原则：不面向结果编程；先实现、再测试、再回移、最后发布
```

## 阶段 A：精确错误定位（2.3.3）

```text
[ ] Gson 异常 -> 精确 line/column
[ ] 错误行红色背景 + 状态栏 Lx:Cy
[ ] 真实客户端错误 JSON 截图
[ ] 1.20.1 Forge 验收
```

## 阶段 B：语法纠错

```text
[ ] 检测：括号不配对 / 引号未闭合 / 尾逗号 / 缺逗号 / 根不是对象
[ ] 修复建议：文本差异预览，不自动应用
[ ] 显式“应用修复”后才改 buffer
[ ] 修复后重新解析；仍失败则保留原文本
[ ] 单元测试覆盖常见坏 JSON
```

## 阶段 C：复杂节点卡片

```text
[ ] alternatives / group / sequence 卡片（children）
[ ] loot_table 引用卡片
[ ] random_chance / entity_properties condition 卡片
[ ] set_count / enchant_randomly / set_nbt function 卡片
[ ] 卡片与 JSON 双向同步
```

## 阶段 D：Scratch 式编辑

```text
[ ] 左侧块调色板
[ ] 插槽：children / functions / conditions
[ ] 点击插入 + 卡片嵌套
[ ] 拖拽吸附（后置，不阻塞前一阶段）
```

## 阶段 E：回移与发布

```text
[ ] 1.20.1 NeoForge
[ ] 1.16.5 Forge
[ ] 三端真实客户端验收
[ ] 清理 AutoTest / 调试日志
[ ] 分支、版本、标签、GitHub Release
```

## 验收红线

```text
禁止：
- 只编译就标通过
- 用旧截图冒充新功能
- 自动修复静默写坏 JSON
- 未回移就发布三端
```


## 进度记录

text
[√] JsonRepair 纯逻辑（括号/引号/尾逗号/缺失闭合）
[√] 可执行测试 JSON_REPAIR_TESTS_PASS
[√] Forge 编辑器 FIX 按钮（显式应用，不自动改）
[√] Forge/Neo/1.16 编译
[ ] 真实客户端 FIX 截图
[ ] Neo/1.16 UI 接入 FIX

测试源：local/JsonRepairSelfTest.java


## 阶段 B 进度（三端编译）

text
[√] JsonRepair 单测通过
[√] Forge FIX 按钮
[√] Neo FIX 按钮（编辑器同步）
[√] 1.16 FIX 按钮
[√] 三端编译
[ ] FIX 真实客户端截图
[ ] 2.3.3 发布


## 阶段 C 只读复杂卡片（编译）

text
[√] alternatives/group/sequence NODE CARD
[√] children 数量 + 前 4 个子条目摘要
[√] loot_table name 显示
[√] Forge/Neo/1.16 编译
[ ] 真实客户端截图
[ ] 子节点增删改
[ ] conditions/functions 卡片


## 阶段 C 新增：ADD COMPLEX 模板

text
[√] FORM 内 ALT / GROUP / SEQ / TABLE / EMPTY 模板
[√] 插入到 pools[0].entries
[√] alternatives/group/sequence 自动带 item child
[√] loot_table 带默认引用
[√] 不自动保存，玩家编辑后 Save
[√] Forge/Neo/1.16 编译
[ ] 真实客户端截图
[ ] 自定义 child 数量/内容
[ ] 拖拽/插槽


## ADD COMPLEX 参数化

text
[√] 子节点数量 1..4
[√] 子节点类型 item/table
[√] 目标 pool 0..3（不足自动创建空 pool）
[√] ALT/GROUP/SEQ/TABLE/EMPTY
[√] Forge/Neo/1.16 编译
[ ] 真实客户端截图
[ ] 自定义每个 child 的字段


## FUNCTION / CONDITION 卡片（只读）

text
[√] 结构树选中 function/condition 显示独立卡片
[√] function 名称 + set_count min/max + levels
[√] condition 名称 + chance
[√] 不再误显示父 item 卡片
[√] Forge/Neo/1.16 编译
[ ] 卡片内直接编辑
[ ] 真实客户端截图


## FUNCTION / CONDITION 可编辑卡片

text
[√] set_count MIN/MAX -/+ 写回 JSON
[√] random_chance CHANCE% 1% 步进写回 JSON
[√] 三端编译
[ ] 真实客户端截图
[ ] chance 非 1% 步进/自定义
[ ] levels 编辑


## 测试实例/Demo 根因

text
版本 JSON 含 feature rule：is_demo_user=true -> --demo。
自定义 launcher 未解析 feature rules，把所有 value 都传入，故一直进 Demo。
修复：launcher 去除 --demo，使用实际实例 versions/1.20.1-Forge_47.4.29 + 新的世界。
入口：详情页 JSON / Complex 按钮（Complex 直接打开 FORM 的 ADD COMPLEX）。


## 编辑器快捷键/选区/撤销

text
[√] Ctrl+C / Ctrl+X / Ctrl+V / Ctrl+A
[√] Ctrl+Z / Ctrl+Shift+Z / Ctrl+Y
[√] Shift+方向键/Home/End 选区
[√] Enter 自动继承缩进，{ 或 [ 后额外缩进
[√] 撤销栈 100 步
[√] 三端编译
[√] JsonBufferSelfTest：JSON_BUFFER_TESTS_PASS
[ ] 实机键盘验证
[ ] 1.16 选区高亮


## 快捷键与点击插槽（三端编译）

text
[√] Ctrl+C/X/V/A/Z/Y、Ctrl+Shift+Z
[√] Shift 方向键/Home/End 选区
[√] Enter 自动缩进、{/[ 额外缩进
[√] 撤销栈 100 步
[√] Buffer 自测 JSON_BUFFER_TESTS_PASS
[√] NODE CARD 内 + ITEM/+ TABLE 子节点插入并自动选中
[√] Forge/Neo/1.16 编译
[ ] 实机键盘/插槽截图


## 语义检测（非语法错误）

text
[√] root 不是对象
[√] 缺 pools
[√] item 条目缺 name
[√] 疑似缺逗号（} {）
[√] 仅提示，不猜值自动修复
[√] 测试 JSON_REPAIR_TESTS_PASS
[√] 三端编译


## 结构树补 rolls/weight/conditions

text
[√] pool rolls
[√] entry weight
[√] pool conditions
[√] 三端 offline build
[ ] 实机截图（网络中断）


## 离线可执行测试

text
[√] JSON_BUFFER_TESTS_PASS
[√] JSON_REPAIR_TESTS_PASS
[√] JSON_STRUCTURE_TESTS_PASS（rolls/weight/condition）
[ ] 实机复验（网络/启动器不可用）


## 2.3.3 发布（2026-12-11）

text
[√] 物品 ID 改为 infwhat:mob_loot_editor
[√] 显示名：生物掉落表编辑器 / Mob Loot Editor
[√] 三端构建 2.3.3
[√] 分支推送
[√] tag：v2.3.3-1.20.1-Forge / v2.3.3-1.20.1-NeoForge / v2.3.3-1.16.5-Forge
[√] GitHub Release 三个
[√] 实际实例安装 2.3.3
[!] 1.16.5 仍是功能子集：NODES/Complex 弹窗/内联删除未回移
[!] 旧 ID loot_studio 不再注册，旧物品会失效
