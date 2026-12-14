# Infinity What 2.3.6 — Storage Controller 实施文档

> 状态：已实现“仅聚合两个无限源”的抽屉式控制器，待 GUI/存档实机验收。  
> 目标：完成路线图 Storage Controller 的 1.20.1 Forge 版本。  
> 路线图中的 2.3.3 版本号已被历史发布占用，因此本版本使用 **2.3.6**。

## 1. 定义

存储控制器**只**服务 Infinity What 自己的两种无限源：

```text
InfItemGeneratorBlockEntity（无限物品发生器）
InfFluidGeneratorBlockEntity（无限流体发生器）
```

它不是通用容器网络：

```text
不扫描箱子
不扫描其他模组的 IItemHandler / IFluidHandler
不兼容 AE2 / RS / Pipez 的存储方块
```

行为类似抽屉控制器的“同名抽屉”：

```text
相同物品的多个物品发生器 → 合并成 1 个虚拟槽
相同流体的多个流体发生器 → 合并成 1 个虚拟储罐
不同物品/流体 → 各自 1 格/1 罐
```

## 2. 聚合规则

```text
从控制器六个面开始 BFS
只接受 InfItemGeneratorBlockEntity / InfFluidGeneratorBlockEntity
控制器本身作为网络中继，可以继续穿过
可以沿着相邻的无限源和控制器继续扩展
其他方块直接跳过，不穿透
同一个 BlockEntity 只收一次
最大 256 个源
```

缓存：

```text
放置/相邻方块变化 → 标记 dirty
每隔 20 tick 或 dirty 时重建一次
```

## 3. 虚拟库存

物品：

```text
每个不同物品类型 1 个槽
getStackInSlot 返回合并后的模板
无限源返回 Integer.MAX_VALUE 数量
抽取时轮流委托给对应发生器
插入恒失败（无限源只出不进）
```

流体：

```text
每种不同流体 1 个储罐
getFluidInTank 返回合并后的流体
无限源返回 Integer.MAX_VALUE mB
drain 时轮流委托给对应发生器
fill 恒返回 0
```

控制器不缓存 ItemStack / FluidStack 资源实体，只缓存发生器引用和展示用模板。
抽取始终走原发生器 handler，因此不会复制或吞资源。

## 4. GUI / 交互

```text
右侧显示物品容器数 / 物品槽数
下方显示流体容器数 / 流体储罐数
重新扫描按钮
```

## 5. 验收

```text
1. 两个同名物品发生器 → 物品槽 = 1，物品容器 = 2
2. 一个流体发生器 → 流体储罐 = 1，流体容器 = 1
3. 旁边放箱子 → 控制器忽略，不增加槽位
4. 从控制器抽取物品/流体 → 原发生器被调用
5. 拆掉一个发生器后重扫 → 合并视图更新
6. 两个控制器串联，各自背后的同名发生器 → 两边都能读到同 1 格
7. 空闲时不每 tick 扫描
8. 退出重进存档后可重建
9. AE2 / 其他模组的存储总线通过控制器暴露的 IItemHandler / IFluidHandler 读取
```

## 6. 非目标

```text
通用容器兼容
AE2 / RS / 其他模组存储总线
优先级、过滤、槽位映射
自动拉取/推送
能量聚合
```
