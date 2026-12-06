# 光速船 (Lightspeed Boat)

> ## ⚠️ 未完成 / 未测试（WIP）
>
> 这是 **1.21.1 NeoForge 移植骨架**，只完成了核心“台阶/气泡柱上取消船摩擦”的 mixin。
>
> **尚未实机验证，不能直接用于正常存档。** 实机测试通过后会把这里改成 ✅ 可用。

NeoForge 1.21.1 移植版，基于原作者 **yezhiyi9670** 的
[Lightspeed Boat](https://github.com/yezhiyi9670/lightspeed-boat)（MIT）。

## 当前已移植

- 台阶上高速船：速度超过阈值时取消水平摩擦
- 气泡柱/踏板条件
- 最大速度上限
- 可配置：阈值、台阶高度区间、摩擦、最大速度

## 尚未完成

- `allowPlayerDrive` / `allowPlayerTurn` 控制限制
- 原版的完整状态机、客户端同步
- 实机验证与服务端兼容测试
- 配置说明与实机演示

## 配置

`config/lightspeedboat-common.toml`

```toml
[lightspeed]
threshold = 2.4
slabHeightMin = 0.4999
slabHeightMax = 0.5241
lightspeedDrag = 0.0
maxLightspeed = 72.73
requireLevitating = false
```

## 构建

```bash
./gradlew build
```

产物：`build/libs/lightspeedboat-1.0.0.jar`

## 许可与署名

MIT，基于原作者 yezhiyi9670 的 Lightspeed Boat 移植。
