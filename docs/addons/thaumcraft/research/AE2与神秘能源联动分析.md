# 奥术机器 × AE2 / 神秘能源（Thaumic Energistics）联动分析

> 结论先行：**“无限要素源被神秘能源终端读取”可以实现，但只对“源质（essentia）”成立，对 vis/灵气不成立。**
> 推荐零代码路线：把神秘能源的 **源质存储总线（Essentia Storage Bus）** 贴在溢散仪上，终端即可读取并无限抽取。
> 不建议给机器写 AE2 线缆直连（`IGridHost` + 源质频道），工作量大且版本脆弱。

---

## 一、先划清资源边界

| 资源 | 载体 | AE2 / 神秘能源能否读取 |
|---|---|---|
| 源质（Essentia） | 罐子、管道、`AspectList` | **可以**，神秘能源把源质接入了 AE2 存储频道 |
| vis（法杖） | `ItemWandCasting` | 不能，AE2/ThE 没有 vis 频道 |
| 灵气（TC6 区块） | `AuraHelper` | 不能，是区块全局数值 |
| 晶化源质 | 物品（ItemStack） | 只能作为**物品**走 AE2 物品频道，里面的“要素”不是独立资源 |

因此：

- **溢散仪**（无限源质）→ 可以作为神秘能源的外部源质存储。
- **相复仪**（vis / 晶化源质）→ 不能作为源质资源；晶化源质只能当普通物品传输。
- 不要把“要素”和“源质”混为一谈：神秘能源终端显示的是源质，不是 vis。

---

## 二、路线 A：神秘能源“源质存储总线”（推荐，零代码）

**原理**

ThE 的 Essentia Storage Bus 贴在任意源质容器上，把该容器作为 AE 网络的外部存储；终端读取、请求时，通过总线向容器抽取。

**与当前实现的匹配度**

溢散仪已经实现：

- `IAspectContainer.getAspects()`：锁定要素 + `Integer.MAX_VALUE`；
- `IEssentiaTransport.takeEssentia()`：无限返回，受侧面开关与“源质/Tick”速率限制；
- `addEssentia()` / `addToContainer()`：返回 0，只出不进；
- `isConnectable()`：六面可连；
- `canOutputTo()`：无限模式 + 已锁定 + 该面启用。

所以存储总线看到的是一個“装有海量源质、只出不进”的容器：终端能读、能抽，抽不完。

**需要实测 / 注意的点**

1. **版本兼容**：需要确认对应版本的 ThE 存储总线是否接受任意 `IAspectContainer`，而不是只认罐子/蒸馏器。1.7.10 的 ThE 通常基于 `IAspectContainer`；1.12.2 需要实测。
2. **数量显示**：2,147,483,647 会显示成超大数字。若 ThE 内部用 int 做容量/差值计算，可能出现显示溢出或“容量不足”提示，但抽取本身不受影响。
3. **优先级**：把存储总线优先级调高，避免网络优先从有限的源质元件取。
4. **频道与电力**：存储总线占 AE2 频道并按配置耗电。
5. **侧面开关**：总线所在的面必须在溢散仪的启用方向内，默认六面全开。
6. **速率**：`takeEssentia` 每次最多返回“源质/Tick”的设定值；终端一次请求大量源质时会分批抽取。嫌慢就把速率调大。
7. **不要用导入总线灌元件**：那只会把源质元件填满，终端读的是元件，不是无限源。

---

## 三、路线 B：AE2 物品总线（自动化，已具备条件）

**1.12.2**

已为两台机器补上 `IItemHandler` capability：

- 槽 0（样本）：无限供给中不可抽取；未供给时可插入/抽取。
- 槽 1（目标）：可插入空容器，可抽取成品；不同物品不会被覆盖。

AE2 用法：

- **输出总线** → 槽 1，送入空安瓿 / 空晶化源质 / 法杖；
- **输入总线** ← 槽 1，抽取满安瓿 / 充能物品。

注意：

- 相复仪的“主动输出”会和 AE2 输入总线抢成品；用 AE2 时把主动输出关掉，或只保留一个抽取方向。
- 样本槽建议手动放置；无限模式锁定后，输出总线会被 `isItemValidForSlot` 拒绝。
- 溢散仪的“主动输出”开关控制的是源质供给，不是物品，物品只走管道/总线。

**1.7.10**

没有 capability，但 AE2 1.7.10 的物品总线通过 `IInventory` 适配，通常仍可抽取/插入（需按具体 AE2 版本实测）。

---

## 四、路线 C：方块直接插 AE 线缆（不推荐）

AE2 线缆只连接实现了 `IGridHost` / `IGridNode` 的方块或 AE 部件，普通方块不会成为网络节点。要让机器直接插线缆，需要：

1. 实现 `IGridHost` 并创建 grid node；
2. 注册到 AE2 的 grid，处理频道与电力；
3. 使用神秘能源的源质存储频道 `IStorageChannel` 暴露源质；
4. 处理优先级、安全、NBT、破坏/卸载；
5. 同时适配 AE2 rv3（1.7.10）与 rv6（1.12.2）、ThE 两个分支的 API 差异。

这相当于把 ThE 的存储总线“内置”进机器，收益有限、风险高。除非要做“专用源质接口方块”，否则不建议。

---

## 五、路线 D：专用桥接方块（折中）

做一个独立的“奥术源质接口”方块：

- 内部委托给相邻溢散仪或任意 `IAspectContainer`；
- 对外表现为 ThE 存储总线或 AE 部件；
- 机器本体不需要 AE 依赖，接口单独软依赖、可按版本适配。

优点：不污染机器本体，版本隔离清晰。
缺点：多一个方块/配方，仍然要写 AE2/ThE API。

---

## 六、版本与前置参考

| 版本 | AE2 | 神秘能源 | 物品侧 | 源质侧 |
|---|---|---|---|---|
| 1.7.10 | rv2 / rv3 | ThE 1.7.10 | `IInventory`，AE2 总线可适配 | 存储总线 + `IAspectContainer` |
| 1.12.2 | rv6 | ThE 1.12.2 | 已注册 `IItemHandler` | 存储总线 + `IAspectContainer` |

ThE 具体版本对 `IAspectContainer` 的支持必须实测；如果存储总线不认，退路是“导入总线 + 源质元件”，但那就不是“无限直读”了。

---

## 七、实测清单

1. 安装对应版本的 AE2 + 神秘能源，确认能启动。
2. 溢散仪锁定要素、开启无限模式，打开“显示”确认范围。
3. 在溢散仪侧面放 **Essentia Storage Bus**，接入 AE 网络并供电。
4. 打开源质终端：应看到该要素，数量为超大值；请求少量，确认能取出且源质不减少。
5. 把存储总线优先级调高，确认网络优先使用它。
6. 用 AE2 输出总线向目标槽送空安瓿，输入总线抽成品；关闭主动输出避免抢物品。
7. 若存储总线读不到：先试导入总线 + 源质元件确认基础连通性，再判断是否需要专用桥接。

---

## 八、建议

1. **先做 A + B 的零代码验证**。如果存储总线能识别溢散仪，你的目标已经达成，不需要写任何 AE2/ThE 代码。
2. 只有 A 验证失败，才考虑 D（专用接口方块）。
3. C（机器直连线缆）最后考虑。
4. 不建议把 AE2 API 直接写进两台机器本体：会破坏“无神秘时代也能加载”的软依赖结构，而且 AE2/ThE 版本差异大。

---

## 九、反编译验证结果（ThE 1.1.3.0 / 2.2.4）

### 9.1 1.12.2（thaumicenergistics-2.2.4）——无需代码

- `PartEssentiaStorageBus.getConnectedContainer()` 只检查相邻 Tile 是否 `instanceof IAspectContainer`，**没有类白名单**。
- `EssentiaContainerAdapter`：
  - `getAvailableItems` 读取 `getAspects()` + `containerContains()`；
  - `extractItems` 直接调用 `takeFromContainer(aspect, max)`；
  - `injectItems` 先检查 `doesContainerAccept()`，我们的机器返回 false，因此不会写入。
- 结论：溢散仪可以直接被源质存储总线读取，终端显示 `2,147,483,647`，抽取无限；不需要任何适配代码。
- 注意：
  - `extractItems` 走 `takeFromContainer`，不经过 `IEssentiaTransport.takeEssentia`，所以 I/O 页的“侧面开关”和“源质/Tick”**不会限制 AE 的抽取速度**。
  - 该版本 `getPriority()` 固定返回 0，不能像 1.7.10 那样调优先级。

### 9.2 1.7.10（thaumicenergistics-1.1.3.0）——只需一个白名单注册

- 存储总线会把任意 `IAspectContainer` 交给 `HandlerEssentiaStorageBusContainer`，但：
  - `ThETransportPermissions.canExtractFromAspectContainerTile()` 使用**精确类白名单**（`tileExtractWhiteList.contains(container.getClass())`）；
  - 溢散仪不在默认白名单里，因此 `getContainerEssentia()` 返回 null，`extractFromContainer()` 返回 0，终端看不到任何源质。
- ThE 提供了公开 API 白名单注册：
  `ThEApi.instance().transportPermissions().addAspectContainerTileToExtractPermissions(Class, capacity)`
- 在 `FMLLoadCompleteEvent` 用反射调用即可，不产生硬依赖：

  ```java
  Object api = Class.forName("thaumicenergistics.api.ThEApi").getMethod("instance").invoke(null);
  Object perms = api.getClass().getMethod("transportPermissions").invoke(api);
  perms.getClass().getMethod("addAspectContainerTileToExtractPermissions",
          Class.class, int.class)
      .invoke(perms, ArcaneEssentiaEmanatorTileEntity.class, 64);
  ```

  只注册“抽取”即可；不要注册“注入”，因为我们只出不进。
- 注册后行为与 1.12.2 相同；1.7.10 的存储总线优先级可调（`IPriorityHost`），建议调高。
- 传输会按 0.3 AE / 源质单位耗电；无限抽取等于持续耗电。

### 9.3 共同结论

- 路线 A 可行：**1.12.2 零代码，1.7.10 仅需一个反射白名单钩子**。
- 存储总线绕过 `takeEssentia`，因此侧面/速率设置对 AE 无效；如果希望 AE 也限速，需要额外在 `takeFromContainer` 上加预算（可选）。
- 不需要专用桥接方块，更不需要给机器写 `IGridHost`。

