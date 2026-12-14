# Infinity What 2.3.5 — 全版本移植与 CI 清单

> 版本：1.6.4–26.3，按用户排除规则过滤。
> 目标：每个适配器都构建 2.3.5，并通过 CI；本文件逐项画勾。

- 纳入：116
- 排除：12

## 排除项

- forge 1.13.2：用户排除规则：Forge 1.13.2/1.14.2/1.14.3 不纳入 CI
- forge 1.14.2：用户排除规则：Forge 1.13.2/1.14.2/1.14.3 不纳入 CI
- forge 1.14.3：用户排除规则：Forge 1.13.2/1.14.2/1.14.3 不纳入 CI
- fabric 1.14：Fabric 1.14–1.15.2/1.17 无通用流体/物品能力 API（Transfer API 缺失）；且 fabric_api_version=0.28.5+1.14 与 README 的 0.2.7/0.3.0 不符，仅支持 1.14.4
- fabric 1.14.1：Fabric 1.14–1.15.2/1.17 无通用流体/物品能力 API（Transfer API 缺失）；且 fabric_api_version=0.28.5+1.14 与 README 的 0.2.7/0.3.0 不符，仅支持 1.14.4
- fabric 1.14.2：Fabric 1.14–1.15.2/1.17 无通用流体/物品能力 API（Transfer API 缺失）；且 fabric_api_version=0.28.5+1.14 与 README 的 0.2.7/0.3.0 不符，仅支持 1.14.4
- fabric 1.14.3：Fabric 1.14–1.15.2/1.17 无通用流体/物品能力 API（Transfer API 缺失）；且 fabric_api_version=0.28.5+1.14 与 README 的 0.2.7/0.3.0 不符，仅支持 1.14.4
- fabric 1.14.4：Fabric 1.14–1.15.2/1.17 无通用流体/物品能力 API（Transfer API 缺失）；按用户规则排除
- fabric 1.15：Fabric 1.14–1.15.2/1.17 无通用流体/物品能力 API（Transfer API 缺失）；按用户规则排除
- fabric 1.15.1：Fabric 1.14–1.15.2/1.17 无通用流体/物品能力 API（Transfer API 缺失）；按用户规则排除
- fabric 1.15.2：Fabric 1.14–1.15.2/1.17 无通用流体/物品能力 API（Transfer API 缺失）；按用户规则排除
- fabric 1.17：Fabric 1.14–1.15.2/1.17 无通用流体/物品能力 API（Transfer API 缺失）；按用户规则排除

## Forge（54）

- [ ] 1.6.4 — Java 8 — `core/Forge Ver/1.6.4`
- [ ] 1.7.10 — Java 8 — `core/Forge Ver/1.7.10`
- [ ] 1.8 — Java 8 — `core/Forge Ver/1.8`
- [ ] 1.8.8 — Java 8 — `core/Forge Ver/1.8.8`
- [ ] 1.8.9 — Java 8 — `core/Forge Ver/1.8.9`
- [ ] 1.9 — Java 8 — `core/Forge Ver/1.9`
- [ ] 1.9.4 — Java 8 — `core/Forge Ver/1.9.4`
- [ ] 1.10 — Java 8 — `core/Forge Ver/1.10`
- [ ] 1.10.2 — Java 8 — `core/Forge Ver/1.10.2`
- [ ] 1.11 — Java 8 — `core/Forge Ver/1.11`
- [ ] 1.11.2 — Java 8 — `core/Forge Ver/1.11.2`
- [ ] 1.12 — Java 8 — `core/Forge Ver/1.12`
- [ ] 1.12.1 — Java 8 — `core/Forge Ver/1.12.1`
- [ ] 1.12.2 — Java 8 — `core/Forge Ver/1.12.2`
- [ ] 1.14.4 — Java 8 — `core/Forge Ver/1.14.4`
- [ ] 1.15 — Java 8 — `core/Forge Ver/1.15`
- [ ] 1.15.1 — Java 8 — `core/Forge Ver/1.15.1`
- [ ] 1.15.2 — Java 8 — `core/Forge Ver/1.15.2`
- [ ] 1.16.1 — Java 8 — `core/Forge Ver/1.16.1`
- [ ] 1.16.2 — Java 8 — `core/Forge Ver/1.16.2`
- [ ] 1.16.3 — Java 8 — `core/Forge Ver/1.16.3`
- [ ] 1.16.4 — Java 8 — `core/Forge Ver/1.16.4`
- [ ] 1.16.5 — Java 8 — `core/Forge Ver/1.16.5`
- [ ] 1.17.1 — Java 17 — `core/Forge Ver/1.17.1`
- [ ] 1.18 — Java 17 — `core/Forge Ver/1.18`
- [ ] 1.18.1 — Java 17 — `core/Forge Ver/1.18.1`
- [ ] 1.18.2 — Java 17 — `core/Forge Ver/1.18.2`
- [ ] 1.19 — Java 17 — `core/Forge Ver/1.19`
- [ ] 1.19.1 — Java 17 — `core/Forge Ver/1.19.1`
- [ ] 1.19.2 — Java 17 — `core/Forge Ver/1.19.2`
- [ ] 1.19.3 — Java 17 — `core/Forge Ver/1.19.3`
- [ ] 1.19.4 — Java 17 — `core/Forge Ver/1.19.4`
- [ ] 1.20 — Java 17 — `core/Forge Ver/1.20`
- [ ] 1.20.1 — Java 17 — `core/Forge Ver/1.20.1`
- [ ] 1.20.2 — Java 17 — `core/Forge Ver/1.20.2`
- [ ] 1.20.3 — Java 17 — `core/Forge Ver/1.20.3`
- [ ] 1.20.4 — Java 17 — `core/Forge Ver/1.20.4`
- [ ] 1.20.6 — Java 21 — `core/Forge Ver/1.20.6`
- [ ] 1.21 — Java 21 — `core/Forge Ver/1.21`
- [ ] 1.21.1 — Java 21 — `core/Forge Ver/1.21.1`
- [ ] 1.21.3 — Java 21 — `core/Forge Ver/1.21.3`
- [ ] 1.21.4 — Java 21 — `core/Forge Ver/1.21.4`
- [ ] 1.21.5 — Java 21 — `core/Forge Ver/1.21.5`
- [ ] 1.21.6 — Java 21 — `core/Forge Ver/1.21.6`
- [ ] 1.21.7 — Java 21 — `core/Forge Ver/1.21.7`
- [ ] 1.21.8 — Java 21 — `core/Forge Ver/1.21.8`
- [ ] 1.21.9 — Java 21 — `core/Forge Ver/1.21.9`
- [ ] 1.21.10 — Java 21 — `core/Forge Ver/1.21.10`
- [ ] 1.21.11 — Java 21 — `core/Forge Ver/1.21.11`
- [ ] 26.1 — Java 25 — `core/Forge Ver/26.1`
- [ ] 26.1.1 — Java 25 — `core/Forge Ver/26.1.1`
- [ ] 26.1.2 — Java 25 — `core/Forge Ver/26.1.2`
- [ ] 26.2 — Java 25 — `core/Forge Ver/26.2`
- [ ] 26.3 — Java 25 — `core/Forge Ver/26.3`

## Fabric（39）

- [ ] 1.16 — Java 17 — `core/Fabric Ver/1.16`
- [ ] 1.16.1 — Java 17 — `core/Fabric Ver/1.16.1`
- [ ] 1.16.2 — Java 17 — `core/Fabric Ver/1.16.2`
- [ ] 1.16.3 — Java 17 — `core/Fabric Ver/1.16.3`
- [ ] 1.16.4 — Java 17 — `core/Fabric Ver/1.16.4`
- [ ] 1.16.5 — Java 17 — `core/Fabric Ver/1.16.5`
- [ ] 1.17.1 — Java 17 — `core/Fabric Ver/1.17.1`
- [ ] 1.18 — Java 17 — `core/Fabric Ver/1.18`
- [ ] 1.18.1 — Java 17 — `core/Fabric Ver/1.18.1`
- [ ] 1.18.2 — Java 17 — `core/Fabric Ver/1.18.2`
- [ ] 1.19 — Java 17 — `core/Fabric Ver/1.19`
- [ ] 1.19.1 — Java 17 — `core/Fabric Ver/1.19.1`
- [ ] 1.19.2 — Java 17 — `core/Fabric Ver/1.19.2`
- [ ] 1.19.3 — Java 17 — `core/Fabric Ver/1.19.3`
- [ ] 1.19.4 — Java 17 — `core/Fabric Ver/1.19.4`
- [ ] 1.20 — Java 17 — `core/Fabric Ver/1.20`
- [ ] 1.20.1 — Java 17 — `core/Fabric Ver/1.20.1`
- [ ] 1.20.2 — Java 17 — `core/Fabric Ver/1.20.2`
- [ ] 1.20.3 — Java 17 — `core/Fabric Ver/1.20.3`
- [ ] 1.20.4 — Java 17 — `core/Fabric Ver/1.20.4`
- [ ] 1.20.5 — Java 21 — `core/Fabric Ver/1.20.5`
- [ ] 1.20.6 — Java 21 — `core/Fabric Ver/1.20.6`
- [ ] 1.21 — Java 21 — `core/Fabric Ver/1.21`
- [ ] 1.21.1 — Java 21 — `core/Fabric Ver/1.21.1`
- [ ] 1.21.2 — Java 21 — `core/Fabric Ver/1.21.2`
- [ ] 1.21.3 — Java 21 — `core/Fabric Ver/1.21.3`
- [ ] 1.21.4 — Java 21 — `core/Fabric Ver/1.21.4`
- [ ] 1.21.5 — Java 21 — `core/Fabric Ver/1.21.5`
- [ ] 1.21.6 — Java 21 — `core/Fabric Ver/1.21.6`
- [ ] 1.21.7 — Java 21 — `core/Fabric Ver/1.21.7`
- [ ] 1.21.8 — Java 21 — `core/Fabric Ver/1.21.8`
- [ ] 1.21.9 — Java 21 — `core/Fabric Ver/1.21.9`
- [ ] 1.21.10 — Java 21 — `core/Fabric Ver/1.21.10`
- [ ] 1.21.11 — Java 21 — `core/Fabric Ver/1.21.11`
- [ ] 26.1 — Java 25 — `core/Fabric Ver/26.1`
- [ ] 26.1.1 — Java 25 — `core/Fabric Ver/26.1.1`
- [ ] 26.1.2 — Java 25 — `core/Fabric Ver/26.1.2`
- [ ] 26.2 — Java 25 — `core/Fabric Ver/26.2`
- [ ] 26.3 — Java 25 — `core/Fabric Ver/26.3`

## NeoForge（23）

- [ ] 1.20.1 — Java 17 — `core/NeoForge Ver/1.20.1`
- [ ] 1.20.2 — Java 17 — `core/NeoForge Ver/1.20.2`
- [ ] 1.20.3 — Java 17 — `core/NeoForge Ver/1.20.3`
- [ ] 1.20.4 — Java 17 — `core/NeoForge Ver/1.20.4`
- [ ] 1.20.5 — Java 21 — `core/NeoForge Ver/1.20.5`
- [ ] 1.20.6 — Java 21 — `core/NeoForge Ver/1.20.6`
- [ ] 1.21 — Java 21 — `core/NeoForge Ver/1.21`
- [ ] 1.21.1 — Java 21 — `core/NeoForge Ver/1.21.1`
- [ ] 1.21.2 — Java 21 — `core/NeoForge Ver/1.21.2`
- [ ] 1.21.3 — Java 21 — `core/NeoForge Ver/1.21.3`
- [ ] 1.21.4 — Java 21 — `core/NeoForge Ver/1.21.4`
- [ ] 1.21.5 — Java 21 — `core/NeoForge Ver/1.21.5`
- [ ] 1.21.6 — Java 21 — `core/NeoForge Ver/1.21.6`
- [ ] 1.21.7 — Java 21 — `core/NeoForge Ver/1.21.7`
- [ ] 1.21.8 — Java 21 — `core/NeoForge Ver/1.21.8`
- [ ] 1.21.9 — Java 21 — `core/NeoForge Ver/1.21.9`
- [ ] 1.21.10 — Java 21 — `core/NeoForge Ver/1.21.10`
- [ ] 1.21.11 — Java 21 — `core/NeoForge Ver/1.21.11`
- [ ] 26.1 — Java 25 — `core/NeoForge Ver/26.1`
- [ ] 26.1.1 — Java 25 — `core/NeoForge Ver/26.1.1`
- [ ] 26.1.2 — Java 25 — `core/NeoForge Ver/26.1.2`
- [ ] 26.2 — Java 25 — `core/NeoForge Ver/26.2`
- [ ] 26.3 — Java 25 — `core/NeoForge Ver/26.3`

## 验收口径

- [ ] 全部纳入版本 `gradlew build` 成功
- [ ] 全部 jar 放入 `Build Outputs/Core/INFWHATBUILD/`
- [ ] 2.3 内容（Servers / Loot Studio / Transport Node / Storage Controller）按版本可用 API 落地
- [ ] CI 工作流本地矩阵全绿
- [ ] 不 push / tag / release
