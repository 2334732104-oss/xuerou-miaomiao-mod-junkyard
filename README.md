# 苦力怕微调 (Creeper Tweaks)

> ## ⚠️ 未完成 / 未测试（WIP）
>
> 本项目仍是开发中的早期版本。**不要直接用于正常存档。**
> 实机测试通过后会把这里改成 ✅ 可用，并在 GitHub 发布可下载 jar。

Creeper Overhaul（苦力怕革新）联动扩展，同时调整原版苦力怕行为：

- **原版苦力怕中立化**：不主动锁定玩家；被打一次后才追击并自爆
- **雪原苦力怕和平化**：不攻击、不爆炸，可当宠物养
- **雪原苦力怕喂食**：右键喂任意物品，潜行右键喂整组；不繁殖、无副作用
- **兼容 Creeper Overhaul**：通过实体注册名识别变体，不复制其代码

## 兼容性

| 组件 | 要求 |
|---|---|
| Minecraft | 1.21.1 |
| NeoForge | 21.1.x |
| Creeper Overhaul | 可选（雪原苦力怕功能需要） |
| Maid Guard | 可选（后续联动远程击杀） |

## 配置

`config/creepertweaks-common.toml`

```toml
[creeper]
vanillaCreeperNeutral = true
snowyCreeperPeaceful = true
snowyEatAnything = true
snowySneakFeedsStack = true
snowyFeedCooldownTicks = 10
```

## 行为说明

### 原版苦力怕

- 默认不锁定玩家，不靠近、不膨胀
- 被玩家/女仆打中一次后标记激怒，开始追击并自爆
- 被火打火石主动点燃时仍按原版爆炸

### 雪原苦力怕

- `creeperoverhaul:snowy_creeper` 视为和平宠物
- 不攻击、不膨胀、不爆炸
- 任意物品可喂；物品被消耗，不产生药水/状态效果
- 不会繁殖，不会长大

## 构建

```bash
./gradlew build
```

产物：`build/libs/creepertweaks-0.1.0.jar`

## 许可与第三方声明

- 本项目：MIT，见 [LICENSE](LICENSE)
- 第三方声明：见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)
- 上游参考：[Creeper Overhaul](https://modrinth.com/mod/creeper-overhaul)
- 相关项目：[Maid Guard](https://github.com/2334732104-oss/xuerou-miaomiao-mod-junkyard/releases/tag/maidguard-v1.0.2)

本项目不复制 Creeper Overhaul 的源代码，仅通过实体注册名与事件进行兼容。
