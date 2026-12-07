# 女仆微调 1.0.2-beta 发布说明

> Beta 预发布：女仆床重生点已经实机验证；游泳跟随、步态、动态游荡、进食频率尚未完整实机回归。  
> 不建议直接放进长期存档，先在测试存档验证。

## 新增

### 睡觉与起床

- 女仆回床改为**走路回去**，不再从远处瞬移；走到床边 3 格内才上床
- 该睡但附近没床时，等待 200 tick 后自动切换班次：
  - 白班 → 夜班
  - 夜班 → 白班
- 切班后每 100 tick 重新找床；发现床后恢复原班次并走回床边
- 回床速度可配置 `sleep.walkSpeed`，默认 0.45
- 女仆床重生点改为调用原版 `BedBlock.findStandUpPosition`，再走 forced 重生；已在实机验证可复活

### 跟随与游荡

- 安全跟随分三档：
  - 近距离走路：`followWalkSpeed = 0.4`
  - 超过 8 格小跑：`followJogSpeed = 0.5`
  - 超过 14 格才切跑步动画/疾跑
- 主人移动时女仆主动跟上，64 格内不再瞬移，超过才允许传送
- 游荡圆心跟随主人移动：每 20 tick 检查，超过 4 格更新
- 游荡边界缓冲 `idleBoundaryMargin = 4`
- 新增游泳跟随上岸：主人上岸后，女仆从水里游向主人并在岸边跳跃

### 自主进食

- `eatChance = 0.3`：自主进食频率降到原版 30%，可改 0.5 或其他值
- 只影响女仆自主吃工作餐/家里餐，不影响玩家手动喂食

### 性能

- 进入世界时预热 REI 搜索索引，减少第一次搜索读条
- 保留创造页、物品模型、物品名称字形预热

## 修复

- 女仆床可睡觉但无法保存重生点
- 女仆回床时从远处瞬间消失
- 女仆在游荡边界立刻掉头折返
- 女仆在水里不跟随已上岸的主人

## 配置

完整配置见 `config/maidtweaks-common.toml`，新增项包括：

```toml
idleBoundaryMargin = 4
dynamicRoamCenter = true
roamCenterInterval = 20
roamCenterThreshold = 4
followWalkSpeed = 0.4
followJogSpeed = 0.5
followJogDistance = 8
followRunAnimationDistance = 14
followWalkDistance = 64
followSprintAnimation = true
swimFollowToLand = true
swimFollowInterval = 10
eatChance = 0.3
sleep.walkSpeed = 0.45
```

## 已知问题

- 游泳跟随上岸尚未实机验证，可能卡在岸边或目标被 TLM 任务擦除
- 跑步动作依赖模型自身的动画状态；不同 YSM/TLM 模型表现可能不同
- 寻路在复杂地形仍可能抽搐；动态圆心只对启用随机游荡的任务生效
- 女仆床上方被完全阻挡时，forced 重生仍可能失败
- 切班恢复逻辑在玩家手动改班次时可能覆盖玩家选择
- REI 搜索预热只处理第一次索引；后续资源重载仍可能重新构建

## 后续方向

- 游泳跟随与岸边寻路实机回归
- 护卫与女仆微调的联动配置
- 女仆工作区域与动态游荡中心的兼容处理
- 更多模型动画适配
- 苦力怕微调、光速船的独立测试与发布

## 兼容性

- Minecraft 1.21.1
- NeoForge 21.1.x（本地 21.1.235）
- Touhou Little Maid 1.5.4
- TACZ 1.1.8 可选
- 许可证：MIT