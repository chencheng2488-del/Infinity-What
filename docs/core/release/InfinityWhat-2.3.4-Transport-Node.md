# Infinity What 2.3.4 — Transport Node

## 运输节点

- 方块 `infwhat:transport_node`，物品 `infwhat:node_connector`
- 两节点配对；超出范围或跨维度拒绝
- 驱动端破坏、被驱动端破坏、区块未加载时自动停止
- 每个节点只允许一个配对

## 逐方块状态

- 每个已连接方块单独设置 `NEUTRAL / INPUT / OUTPUT / MIXED`
- 反转只交换 `INPUT` 与 `OUTPUT`，`MIXED / NEUTRAL` 不变
- 配对时若无有效流向，第一节点全部 `INPUT`，第二节点全部 `OUTPUT`

## 三通道

- ITEM：`IItemHandler` 逐槽搬运
- FLUID：`IFluidHandler`，1000 mB/tick
- ENERGY：`IEnergyStorage`，1000 FE/tick
- 三通道独立开关与独立逐方块状态
- 物品过滤：每节点最多 9 个物品 ID，空列表表示全部允许

## GUI

- 主页面：范围、已连接方块、过滤、通道、关闭
- 范围页：半径 `- / +`、显示开关
- 已连接方块页：逐方块状态循环、逐方块显隐
- 过滤页：物品 ID 添加/移除，最多 9 个
- 通道页：FLUID / ENERGY 开关与方块计数
- 服务端权威快照；客户端不直接改状态

## 复制配置

- 无限源配置复制器支持节点
- 复制：半径、过滤列表、显示开关
- 不复制逐方块状态（与坐标绑定）

## 可视化

- GUI 打开或手持连接器时显示范围立方体线框
- 已连接方块显示彩虹线框
- 最多显示 64 个方块，超出时提示“方块过多，仅显示部分”
- owner / 同队 / OP 可见

## 构建

| 端 | 产物 |
|---|---|
| Forge 1.20.1 | `infwhat-1.20.1-forge-2.3.4.jar` |
| NeoForge 1.20.1 | `infwhat-1.20.1-neoforge-2.3.4.jar` |
| Forge 1.16.5 | `infwhat-1.16.5-forge-2.3.4.jar` |

## 1.16.5 差异

- 基础 GUI：半径、反转、重扫
- 未回移：范围立方体可视化、逐方块列表 GUI、过滤页
- 服务端已加载验证；客户端实机受该测试实例 log4j 环境问题阻塞

## 说明

- 传输层为 Infinity What 自有的逐方块 endpoint 实现，不使用 Topolib 的 TX/RX 网络作为实际搬运层（Topolib spike 结论：其无线是网络级共享，无法直接表达逐方块角色）
- 1.20.1 Forge / NeoForge 的方块、GUI、ITEM/FLUID/ENERGY 搬运已实机或服务端验证；NeoForge 与 1.16.5 的完整客户端回归仍建议在发布后补测

## SHA256

```text
Forge 1.20.1
55FAB1B7C6D5180CA3B7280EF2C140AEA29B82CF7B111B0E448C6919A77F1DAB

NeoForge 1.20.1
12D789AB33304AE76C107620C978F20CDFD27979D8921EFEC7599119B9F976E6

Forge 1.16.5
038BB29F435210EF0F290BE949C534FCB62DF5EE0152165CFF23016877057392
```
