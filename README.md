# 女仆护卫 (Maid Guard)

从「女仆微调」拆分出的独立护卫模组。主人被怪物锁定/攻击时，附近女仆切换武器反击。

## 功能

- 事件驱动：怪物锁定主人或女仆、主人被攻击时触发
- 睡觉中的女仆也会被叫醒参战
- 护卫期间强制 WORK 活动，保证枪械/近战任务真正运行
- 统一攻击评分：TACZ 枪械、近战（含 Sharpness/Smite/Bane）、弓、弩、三叉戟、弹幕、法术
- 远程优先；远程评分低于近战时改用近战
- TACZ 弹药匹配与创造弹药盒测试支持
- 小型目标额外伤害与按目标护甲的破甲追加伤害（可配置）
- 与女仆微调通过 NBT 标记 `maidguard_active` 松耦合

## 依赖

- Minecraft 1.21.1
- NeoForge 21.1.x
- [Touhou Little Maid](https://modrinth.com/mod/touhou-little-maid) `[1.5.4,1.6)`
- TACZ 可选

## 构建

```bash
./gradlew build
```

产物：`build/libs/maidguard-1.0.0.jar`

## 许可

MIT。拆分自 Maid Tweaks。