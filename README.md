# 📚 MerlinLib

[![GitHub](https://img.shields.io/badge/GitHub-Merlin-181717?logo=github)](https://github.com/Huziyang520/Merlin)
[![Issues](https://img.shields.io/github/issues/Huziyang520/Merlin?color=2ea043)](https://github.com/Huziyang520/Merlin/issues)
[![License](https://img.shields.io/badge/license-CC0--1.0-4c9be8)](https://github.com/Huziyang520/Merlin/blob/master/LICENSE)

[English](#english) | [中文](#中文)

---

## English

A library mod for mod authors: three registration lines — enchantments, effects and potions — plus the parts a content mod ends up needing anyway: enchantment events and evolution, loot and drops, join notices, a server lifecycle, mob behaviour hooks, combat records, trades, advancements, and text and particle helpers.

### ✨ What you get

Everything is reached through one entry point, `com.huziyang520.merlinlib.api.MerlinApi`:

| Capability | What it is for |
|---|---|
| Enchantments | Register one from code, or describe it in `config/MerlinLib/*.json` and let the library register it at startup. |
| Effects | Register a mob effect; recolour or disable an existing one from the config. |
| Potions | Register potions, including the normal / long / strong variants of one effect. |
| Enchantment events | Eight built-in types, the equipment scan done for you, matched by enchantment id. |
| Evolution | Rules that upgrade an enchantment, transmute it into another, or fail — optionally requiring a source level and item tag, keeping the source on success, and limiting transmutation to a chosen set of enchantments. |
| Loot and drops | Put enchanted books or items into vanilla loot tables and mob drops; place a stack at a death or a block. |
| Join notices | A chat message shown when a player arrives, with the per-mod switch handled for you. |
| Server lifecycle | Starting / started / stopping and player join, the two start moments kept distinct. |
| Mob behaviour hooks | Veto a mob's target or make it keep its distance — ordinary mobs and brain mobs such as the piglin family. |
| Combat records | The last damage a mob took, the kill that landed and the vanilla damage cooldown — readable and clearable. |
| Cooldowns | Per-entity, per-name tick budgets, so a feature can rate-limit itself without its own map. |
| Trades and advancements | Villager trades by profession and level; a custom advancement trigger and progress by criterion. |
| Text | Rainbow and gradient names, plus a filter matcher that falls back to substring when pinyin support is absent. |
| Enchantment visuals | A configurable animated name gradient, an animated coloured glint for selected items, and an optional recolour of the vanilla glint. |
| Projectile block hits | A callback for projectiles that hit a block, plus a placement helper that follows vanilla block-placement rules. |
| Particles | Named particle profiles sent from the server, with a per-client draw ceiling. |
| Afterimages | A fading translucent ghost of an entity that replays its captured look and pose — for trails and speed effects. |
| Compatibility and helpers | Probe for other mods and resolve items by candidate id, each degrading to absent; colour parsing, counters and smelting lookups. |

### 📥 Install

Add the jar as a dependency and call `MerlinApi`. It must be present on both sides: the client switches, the configuration screen and the join notice page ship in the same file, so a mod that only wants the registration API still installs one jar.

### ⚙️ Configuration

Content is described in `config/MerlinLib/*.json` and registered at startup. The switches live in the loader's own config file. On Fabric, install Forge Config API Port to open the configuration screen from the mod list; changes apply on save.

### 🔗 Links

- Source and issue tracker: <https://github.com/Huziyang520/Merlin>
- Backup feedback address: <https://issue.mengcai.online/>

### 📜 Licence

CC0 1.0 Universal — do whatever you want with it. Copyright (c) 2026 Huziyang520.

---

## 中文

面向模组开发者的前置库：附魔 / 效果 / 药水三条注册主线，外加内容模组迟早都要用到的部分——附魔事件与进化、战利品与掉落、进服提示、服务器生命周期、生物行为挂钩、战斗记录、村民交易、进度，以及文本与粒子工具。

### ✨ 提供什么

统一入口是 `com.huziyang520.merlinlib.api.MerlinApi`：

| 能力 | 用途 |
|---|---|
| 附魔 | 代码注册，或在 `config/MerlinLib/*.json` 里写一份定义、启动时由库完成注册。 |
| 效果 | 注册状态效果；已有效果可以改色或禁用。 |
| 药水 | 注册药水，含单一效果的普通 / 长效 / 强力三连。 |
| 附魔事件 | 八种内置类型，装备扫描由库完成，按附魔 id 匹配。 |
| 进化 | 让一件附魔升级、转化成另一件，或失败；可要求源附魔等级与物品标签，成功时可保留源附魔。 |
| 战利品与掉落 | 往原版战利品表与生物掉落里塞附魔书或物品；在死亡点或方块处放下一叠物品。 |
| 进服提示 | 玩家进入世界时的聊天消息，逐模组开关由库处理。 |
| 服务器生命周期 | 启动中 / 已启动 / 停止与玩家进入，两个"启动"时机严格区分。 |
| 生物行为挂钩 | 否决生物的寻敌目标、让它主动远离——普通生物与 Brain 生物（如猪灵族）都覆盖。 |
| 战斗记录 | 生物最近受到的伤害、落下的击杀与原生受伤冷却——可读、可清。 |
| 冷却 | 按实体 + 名字记账的 tick 预算，功能自己限流不必另建表。 |
| 交易与进度 | 按职业与等级注册村民交易；自定义进度触发器与按条件给进度。 |
| 文本 | 彩虹与渐变名称；过滤匹配在缺少拼音支持时退回子串匹配。 |
| 附魔视觉 | 可配置的动态名称渐变、选中物品的动态彩色光效，以及可选的原版光效染色。 |
| 弹射物命中方块 | 弹射物命中方块时的回调，以及按原版放置规则落下方块的辅助方法。 |
| 粒子 | 由服务端发送的具名粒子方案，并带每客户端绘制上限。 |
| 残影 | 把实体当前外观与姿态定格成逐渐淡出的半透明虚影，可同时存在多个。 |
| 兼容与工具 | 探测其它模组、按候选 id 取物品，缺失时一律降级为"没有"；颜色解析、计数与熔炼查询。 |

### 📥 安装

把 jar 作为依赖引入并调用 `MerlinApi`。两端都必须安装：客户端开关、配置界面与进服提示页都在同一个 jar 里，所以只想要注册 API 的模组也只装一个文件。

### ⚙️ 配置

内容写在 `config/MerlinLib/*.json` 里，启动时注册；开关在加载器自己的配置文件里。Fabric 端需安装 Forge Config API Port，即可从模组列表打开配置界面，保存即生效。

### 🔗 链接

- 源码与问题反馈：<https://github.com/Huziyang520/Merlin>
- 备用反馈地址：<https://issue.mengcai.online/>

### 📜 许可证

本项目以 CC0 1.0 协议开源，可自由使用。Copyright (c) 2026 Huziyang520.

---

> ## **MerlinLib**
>
> 🧩 **Prerequisites:** Forge Config API Port (Fabric)
>
> 🗂️ **Repository:** [Huziyang520/Merlin](https://github.com/Huziyang520/Merlin)
>
> 🐛 **Issues:** [GitHub Issues](https://github.com/Huziyang520/Merlin/issues)
>
> 💬 **Backup feedback:** [issue.mengcai.online](https://issue.mengcai.online/)
>
> 👤 **Author:** Huziyang520
