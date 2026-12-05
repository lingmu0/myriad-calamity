# 许可范围与第三方来源 / Licensing Scope & Third-party Notices

## 许可范围说明 / Dual Licensing Scope

- **源代码（Code）— GNU Affero General Public License v3.0 (AGPL-3.0)**：本仓库中的 Java 源代码（`src/main/java/**`、`src/test/java/**`）、构建脚本与开发工具脚本（`build.gradle`、`tools/**`）采用 **AGPL-3.0** 协议开源，全文见 [LICENSE](LICENSE)。
- **美术与创意资产（Assets）— All Rights Reserved (ARR)**：本仓库中的模型与 Blockbench 工程（`modeling/**`）、贴图、特效图集、骨骼动画、客户端视觉资源及音频资产（`src/main/resources/assets/**`）均**保留所有权利（All Rights Reserved）**，未经作者明确书面许可不得单独提取、修改或用于其他项目，详见 [LICENSE-ASSETS](LICENSE-ASSETS)。

## Mutant Monsters 源码

突变僵尸、突变骷髅、箭矢、骷髅散落部件与相关实体 AI 及技能机制源码改编自 [Mutant Monsters 1.21.1](https://github.com/Fuzss/mutantmonsters/tree/15e00d5b8cacfffeafc484a28743897ba03cec13)。上游列出的作者为 shcott21、Chumbanotz、Fuzs 和 tdstress。Copyright (c) the Mutant Monsters authors and contributors.

移植部分采用 GNU Affero General Public License version 3。万象灾厄于 2026-12-01 修改了包名、NeoForge 注册、动画同步、伤害与地形处理、斗场归属和清场规则，并移除了上游客户端模型类。对应源码可在本项目仓库取得。协议全文见 [LICENSE](LICENSE)。

Forge 1.20.1 工作树于 2026-12-01 进一步适配了 Forge 注册与伤害事件、实体生成包、Java 17 GeckoLib 渲染接入和 1.20.1 数据包格式。

## 美术与音效资产说明

突变僵尸、突变骷髅（含一体式重型骨弩）、突变箭矢、骷髅散落碎骨部件的 GeckoLib 几何模型、骨骼动画、客户端渲染器与实体贴图，以及巨力锤与全部突变骷髅掉落物图标，均为万象灾厄从零制作的原创资产；对应生物音效事件已全部映射至 Minecraft 原版音效事件。项目中不包含任何上游 Mutant Monsters 的保留所有权利（All Rights Reserved）贴图、模型或 Ogg 音频文件。
