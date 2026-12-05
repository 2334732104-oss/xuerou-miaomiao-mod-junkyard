# 女仆微调 (Maid Tweaks)

Touhou Little Maid 的体验向微调模组。所有功能都尽量采用事件驱动实现，避免常驻轮询。

## 功能

- **女仆床可用**：玩家可以在女仆床上睡觉、设置重生点；白天/雷暴规则与原版一致
- **按工作状态睡觉**：白班夜里睡、夜班白天睡、全天班不睡；只在该休息（REST）时找床
- **任意床**：女仆会睡原版床、女仆床以及没有注册 POI 的模组床（范围 48 格）
- **危险方块规避**：营火、火、岩浆、岩浆块、仙人掌、甜浆果、凋零玫瑰、细雪等
- **悬崖/深水规避**：寻路对落差和水域加高代价，狭窄空间仍可贴墙通过
- **坠落保护**：女仆不会受到坠落伤害
- **游泳 buff**：和女仆一起游泳时，双方获得海豚的恩惠 + 水下呼吸
- **摇铃召唤**：绑定女仆后右键摇铃即可召唤；跨维度通过手动迁移实体实现，未加载区块会强制加载并等待实体出现\n- **与 Maid Guard 配合**：护卫功能已拆分为独立模组 `maidguard`，本模组只保留睡觉/床/摇铃/安全/游泳/保存等体验修正
- **手动存档**：暂停菜单底部新增「保存世界」按钮

## 依赖与兼容性

- Minecraft 1.21.1
- NeoForge 21.1.x
- [Touhou Little Maid](https://modrinth.com/mod/touhou-little-maid) **1.5.4（`[1.5.4,1.6)`）**
- **不需要 Farmer's Delight 或其他模组**；危险方块标签只引用原版方块
- 客户端与服务端都建议安装；仅在客户端安装时服务端侧行为不会生效

> 女仆的驯服/诱惑食物由 TLM 自己的配置 `touhou_little_maid-common.toml` 决定。
> TLM 默认是蛋糕；本整合使用 **原版南瓜派 `minecraft:pumpkin_pie`**（易获取、有仪式感，且不依赖其他模组）。
> 如需改回蛋糕或换别的食物，修改该文件的 `MaidTamedItem` / `MaidTemptationItem` 即可。

## 安装

把 jar 放进 `mods/` 目录即可，客户端与服务端都需要安装（部分功能仅客户端）。

## 构建

```bash
./gradlew build
```

产物在 `build/libs/maidtweaks-1.0.0.jar`。

## 配置

首次启动会生成 `config/maidtweaks-common.toml`，所有功能都通过它控制（无 GUI）：

| 分组 | 选项 |
|---|---|
| `general` | `enabled` 总开关 |
| `guard` | `enabled`、`radius`、`threatRadius`、`wakeSleepingMaids`、`graceTicks`、`watchTicks`、`minGuardTicks`、`arrowThreshold` |
| `sleep` | `enabled`、`bedSearchRadius`、`playerRadius`、`retryIntervalTicks`、`maxRetries` |
| `bed` | `maidBedForPlayer`、`protectBedsWithSleepingMaid` |
| `safety` | `enabled`、`fallImmunity`、`hazardRescue`、`avoidCliffs`、`cliffDepth`、`avoidDeepWater` |
| `swim` | `enabled`、`radius`、`dolphinsGrace`、`waterBreathing`、`buffDurationTicks` |
| `bell` | `enabled`、`crossDimension`、`instantSummon`、`loadUnloadedChunk` |
| `client` | `saveButton` |

## 已知限制

- 女仆饥饿速率未修改：TLM 1.5.4 中没有被动饥饿递减逻辑
- 跨维度摇铃依赖 TLM 记录的最近位置；女仆死亡后无法召回

## 许可

MIT
## 致谢

- 原模组：[Touhou Little Maid](https://modrinth.com/mod/touhou-little-maid)（作者 Tartaric Acid）
- 本模组是独立的附属扩展，不包含原模组代码，与原作者无隶属关系
- 图标：本项目自制
## A/B 版本说明

同一份代码、同一套默认参数，只区分发布对象：

- **A 版本地全量**：完整模组环境（可搭配附属、TACZ 枪包、任务扩展等）
- **B 版外发轻量**：只保证 **原版游戏 + 原版女仆 + 原版 TACZ** 环境可用，不依赖任何附属

两个版本功能与配置完全一致，区别只在测试/发布环境。