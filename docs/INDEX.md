# 文档与资料索引

文档按项目归属和用途组织。本地介绍、研究报告与设计方案用于开发维护；三个公开仓库各自的 README 独立维护，不由这些资料互相替代。

## 目录结构

~~~text
docs/
├── INDEX.md
├── .obsidian/                          # Obsidian vault 配置
├── core/
│   ├── public/                         # 本体中英文介绍
│   ├── items/                          # 本体逐件资料（Thaumcraft 联动四件套）
│   ├── release/                        # 更新日志和发布说明
│   ├── development/                    # 方向、功能、实施、Bug、交接
│   ├── verification/                   # 冒烟、测试点、SHA256
│   └── research/                       # 本体版本/API 可行性
├── addons/
│   ├── shared/                         # 联动方向研究
│   ├── ars_nouveau/{overview,design,research}/
│   ├── botania/{overview,items,design,research}/
│   ├── gregtech/{design,research}/
│   ├── mekanism/                       # 附属介绍与兼容表
│   ├── modern_industrialization/{design,research}/
│   └── thaumcraft/{design,research}/
├── archive/                            # 历史方案与交接（不再作为当前依据）
│   ├── HANDOFF-2026-11-27.md
│   └── topolib/
├── guides/
└── assets/
    ├── ars_nouveau/
    ├── botania/
    ├── core/branding/
    ├── mekanism/
    └── wiki_icons/
~~~

## 本体文档

- [中文介绍](core/public/intro.zh_CN.md) · [English overview](core/public/intro.en_US.md)
- [Thaumcraft 联动四件套（逐件资料）](core/items/thaumcraft/README.md)
- [产品方向与产品边界](core/development/Infinity-What-发展方向.md)（路线图、五问过滤器、非目标清单）
- [更新日志](core/release/CHANGELOG.md)
- [2.1.1 发布说明草稿](core/release/InfinityWhat-2.1.1-发布说明.md)
- [2.2.0 更新公告](core/release/InfinityWhat-2.2.0-更新公告.md)
- [2.2.0 功能清单](core/development/InfinityWhat-2.2.0-功能清单.md)
- [第一阶段实施笔记](core/development/InfinityWhat-2.2.0-第一阶段实施笔记.md)
- [Bug 修复清单](core/development/InfinityWhat-2.2.0-Bug修复清单.md)
- [开发准则与交接](core/development/InfinityWhat-开发准则与交接.md)
- [冒烟分批计划](core/verification/InfinityWhat-2.2.0-冒烟分批计划.md)
- [未冒烟版本与测试点](core/verification/InfinityWhat-2.2.0-未冒烟版本与冒烟测试点.md)
- [构建产物 SHA256](core/verification/InfinityWhat-2.2.0-构建产物SHA256.txt)
- [1.6.4 开发可行性研究](core/research/InfinityWhat-2.2.0-1.6.4开发可行性研究.md)

## 联动方向与研究

- [附属联动方向研究](addons/shared/InfinityWhat-附属联动方向研究.md)
- 公共库：**BandyBus's Topolib** —— 工程与文档已迁至独立仓库 `libraries/Topolib/`
  - [设计文档 v2.1](../../libraries/Topolib/DESIGN.md)（分层架构 / 算法选型 / 里程碑）
  - [模组介绍](../../libraries/Topolib/README.md)
  - [v1 旧方案（已归档，仅作对照）](archive/topolib/BandyBus-Topolib方案-v1.md)
- Thaumcraft：
  - [奥术机器合并方案](addons/thaumcraft/design/奥术机器合并方案评估.md)
  - [AE2 与神秘能源联动分析](addons/thaumcraft/research/AE2与神秘能源联动分析.md)
  - [注魔祭坛研究](addons/thaumcraft/research/Thaumatic-Linkage-注魔祭坛研究.md)

| 联动 | 本地介绍/兼容 | 设计方案 | 研究报告 |
|---|---|---|---|
| Ars Nouveau | [本地附属介绍](addons/ars_nouveau/overview/InfinityWhat-ArsNouveau附属介绍.md) | [方案](addons/ars_nouveau/design/InfinityWhat-ArsNouveau附属方案.md) | [研究](addons/ars_nouveau/research/InfinityWhat-ArsNouveau研究报告.md) |
| Botania | [本地附属介绍](addons/botania/overview/InfinityWhat-Botania附属介绍.md) · [逐件介绍](addons/botania/items/README.md) | [方案](addons/botania/design/InfinityWhat-Botania附属方案.md) | [研究](addons/botania/research/InfinityWhat-Botania研究报告.md) |
| GregTech | — | [方案](addons/gregtech/design/InfinityWhat-GregTech附属方案.md) | [研究](addons/gregtech/research/InfinityWhat-GregTech研究报告.md) |
| Mekanism | [介绍](addons/mekanism/InfinityWhat-Mekanism-Addition-介绍.md) · [兼容表](addons/mekanism/InfinityWhat-Mekanism-版本兼容表.md) | — | — |
| Modern Industrialization | — | [方案](addons/modern_industrialization/design/InfinityWhat-ModernIndustrialization附属方案.md) | [研究](addons/modern_industrialization/research/InfinityWhat-ModernIndustrialization研究报告.md) |

各附属的本地介绍不等同于公开仓库 README，也不等同于 CurseForge / MC百科 的页面文案；它们有各自用途，分别维护。

## 指南与配图

- [MC 模组像素徽章 Logo 绘制指南](guides/MC模组像素徽章Logo绘制指南.md)
- Botania 横幅：assets/botania/InfinityWhat-Botania-banner-720x450.png
- Ars Nouveau 标志：沿用 mod 内 `addons/Ars Nouveau/src/main/resources/logo.png`（2026-11-24 版，候选稿未采用）
- Ars Nouveau 16:10 图：assets/ars_nouveau/InfinityWhat-ArsNouveau-banner-1664x1040.png（透明扩边，无重绘）
- Ars Nouveau 标志候选稿（未采用）：assets/ars_nouveau/logo_candidates/
- 本体标志预览：assets/core/branding/
- Mekanism 辐射图标与产量模型：assets/mekanism/
- Wiki 图标：assets/wiki_icons/

## 版本线状态

本体按「一个版本一个主题」推进，与附属联动**分开排期**：

| 阶段 | 状态 | 依据 |
|---|---|---|
| 2.2 Control | 已发布；127 个构建全量重建并通过冒烟 | `core/verification/`、`Build Outputs/Core/INFWHATBUILD`、根 README |
| 2.3.0 Servers | **已实现**（代码在 2.3.x 分支，含治理/限速/白名单/审计/热重载） | `governance/ServerGovernance`、`config/InfinityWhatConfig`、`command/InfWhatCommand` |
| 2.3.1 Loot Studio | **已发布 2.3.3**（三端） | GitHub Releases `v2.3.3-*`；1.16.5 为功能子集 |
| 2.3.4 Transport Node | **已实现 2.3.4**（三端构建） | [产品方向](core/development/Infinity-What-发展方向.md) 第十二节 |
| 2.3.3 Storage Controller | 未开工 | 同上 |
| 2.4 Profiles / 2.5 Trade Studio / 2.6 Taps / 3.0 Core | 仅路线图 | 同上 |

附属可以独立于本体推进；2.3.1 Loot Studio 已随 2.3.3 发布，2.3.4 Transport Node 已实现并在三端构建。

## 文档代际、可信度与过时度

本仓经历三代开发工具接力，每一代留下的文档都是**当时那一步的快照**，不会随后续开发自动更新：

| 代际 | 工具 | 覆盖区间 | 留下的特征 |
|---|---|---|---|
| 一 | ChatGPT Codex（GPT 6Luna） | 至 2.1.0 | 更新日志止于 2.1.0，顶部 2.2.0dev 段是没写完的草头 |
| 二 | TraeCN（Deepseek 4pro / Seedance Evolving） | 2.1.0 收尾 → **2.2.0 开发完成并发布**（127 构建全量冒烟）；**Botania、Mekanism 附属同期完成** | 开发准则与交接、2.2.0 功能清单、实施笔记、Bug 清单、冒烟计划与 SHA256、2.2.0 更新公告、Botania / Mekanism 附属文档 |
| 三 | DSH | **2.3.0 时代**：2.3 已立项未开工；当前主力是联动附属（Ars 附属 Dev）与 Topolib；兼做工程与文档重组 | Topolib 方案、Ars 附属方案与研究、`WORKSPACE.md` / 本索引的工程地图与可信度表 |

判读规则：

- 阶段按**内容描述的版本状态**判定，不按作者和存放位置；同一份文件被后续代际补写过时，只有「最后更新」能说明最近动过。
- 多数文档的修改时间集中在 11-23，那是**整体搬进 `docs/` 目录的时间，不代表写作时间**；只有 11-25 之后的改动才是第三代的新增内容。
- 任何文档都不是「当前状态」的权威源，只作为它所属阶段的记录。

### 权威度分级

| 级 | 内容 | 能用来判断什么 |
|---|---|---|
| A 权威 | GitHub Releases、`Build Outputs/` 产物、`core/verification/`（冒烟记录、SHA256） | 发布了什么、哪个版本、是否可用 |
| B 有效 | 根 `README.md`、`WORKSPACE.md`、产品方向、各附属 `research/` | 产品边界与路线图、版本怎么排、目标 mod 的 API 事实 |
| C 快照 | 开发准则与交接、2.2.0 功能清单、实施笔记 | 当时怎么分工、怎么想；**不能**当现状 |
| D 历史 | `CHANGELOG.md`、2.1.1 发布说明 | 只做回溯 |

### 逐份文档的阶段与过时度

| 文档 | 内容阶段 | 过时度 | 说明 |
|---|---|---|---|
| 根 `README.md` | 二 · 2.2.0 发行 | 当前适用 | 版本覆盖表、安装与配置说明以 2.2.0 为准 |
| `WORKSPACE.md` | 三 · 2.3 期工程地图 | 当前适用 | 工程分布与「当前阶段」；阶段判断以本文件为准 |
| `docs/INDEX.md`（本文件） | 三 · 2.3 期 | 维护中 | 版本线状态与可信度表的新增/修订入口 |
| `core/public/intro.zh_CN.md`、`intro.en_US.md` | 一 → 二 · 2.1.x | 部分过时 | 仍停在 2.1.1 的 Thaumcraft 联动口径，未反映 2.2.0 |
| `core/release/CHANGELOG.md` | 一（止于 2.1.0） | 已过时 | 2.1.0 后停更；2.1.1 与 2.2.0 另见对应发布文档 |
| `core/release/InfinityWhat-2.1.1-发布说明.md` | 2.1.1（代际待确认） | 历史 | 评论风格草稿，不是线上 Release 正文 |
| `core/release/InfinityWhat-2.2.0-更新公告.md` | 二 · 2.2.0 发行 | 当前适用 | 「127 构建、相对 2.1.x 新增 84 构建」的口径出处 |
| `core/development/Infinity-What-发展方向.md` | 二起草 → 三迁入（11-27） | 长期有效 | 路线图与「非目标清单」；2.2 行已兑现，2.3 起仍待做 |
| `core/development/InfinityWhat-开发准则与交接.md` | 二 · 2.2.0 入场快照 | 第 2 节已过时 | 第 1、4、5 节的硬性原则与构建/踩坑信息仍有效 |
| `core/development/InfinityWhat-2.2.0-功能清单.md` | 二 · 2.2.0 方案 | 已执行完，转记录 | 勾选框整份未回填，不要按复选框判断完成度 |
| `core/development/InfinityWhat-2.2.0-第一阶段实施笔记.md` | 二 · 2.2.0 实施 | 当前适用 | 逐版本移植的权威技术记录 |
| `core/development/InfinityWhat-2.2.0-Bug修复清单.md` | 二 · 2.2.0 | 部分过时 | 需与实际产物核对 |
| `core/verification/` 三份 | 二 · 2.2.0 验收（数据截至 11-15 / 11-17） | 当前适用 | 带明确截止日期；产物改动后需重跑 |
| `core/research/InfinityWhat-2.2.0-1.6.4开发可行性研究.md` | 二 · 2.2.0 规划 | 已执行，转记录 | 1.6.4 已产出 |
| `addons/shared/InfinityWhat-附属联动方向研究.md` | 二 · 2.2.0 发布后（11-18） | 部分过时 | 优先级排序仍有效；实际进度已改写：Botania / Mekanism 已发、Ars 开发中、GT/MI 未建 |
| `addons/mekanism/` 两份 | 二 · 1.0.x 已发布 | 当前适用 | 附属介绍与版本兼容表 |
| `addons/botania/` 三份 | 二 · 已发布 6 个工程 | 部分过时 | 方案里的「先做 MVP」已推进到 6 个工程 |
| `addons/ars_nouveau/` 三份 | 三 · Dev 进行中（design 11-26；overview 12-08） | 当前适用（进行中） | 对应 Ars 附属 **Dev 阶段**，是当前主力；overview 是面向玩家的发布用介绍稿 |
| `addons/gregtech/`、`addons/modern_industrialization/` 各两份 | 仅研究（代际未确认） | 长期有效（未开工） | 只有研究与方案，无工程 |
| `addons/thaumcraft/` 三份 | 二 · 已内置 2.1.1 | 转记录 | 联动已内置到本体 1.7.10 / 1.12.2 |
| `libraries/Topolib/DESIGN.md`（独立仓库） | 三 · 11-27 定稿 | **当前适用** | 设计文档 v2.1；四层架构，核心三层零 MC 依赖 |
| `libraries/Topolib/README.md`（独立仓库） | 三 · 11-27 | **当前适用** | 模组介绍（玩家 / 开发者双视角） |
| `archive/topolib/BandyBus-Topolib方案-v1.md` | 三 · 11-25 方案 | **已归档** | 仅作对照；其中 §21 有断言不成立（RS2 无控制器要求） |
| `archive/HANDOFF-2026-11-27.md` | 2026-11-27 交接 | **已归档** | Topolib 早期交接；当前状态以独立仓库文档为准 |

> 阶段归属按文件内容、文档自述与修改时间推定；需要精确到人或逐份复核时，先看文件自己的日期与「状态」段落。



