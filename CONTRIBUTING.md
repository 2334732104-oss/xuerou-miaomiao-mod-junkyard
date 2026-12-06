# Contributing

## 开发环境

- Minecraft 1.21.1
- NeoForge 21.1.x
- Java 21
- Gradle 8.x

## 提交规范

1. 先开 issue 描述问题或功能。
2. 一个 PR 只做一件事。
3. 提交信息使用 `type(scope): summary`，例如 `fix(creeper): keep snowy creeper passive`。
4. 新增行为必须附配置项和 README 说明。
5. 不要复制第三方模组源码；通过公开 API、事件或实体注册名兼容。

## 测试要求

- 至少覆盖原版苦力怕、雪原苦力怕、爆炸变体三类。
- 说明测试用的 Minecraft、NeoForge、Creeper Overhaul 版本。
- WIP 功能不要直接标记为稳定。

## 许可

提交代码即表示同意以 MIT 许可发布。