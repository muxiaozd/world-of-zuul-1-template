# 版本与提交索引

以下按提交日期从近到远排列。v0.1–v0.5 是回顾开发过程时使用的阶段编号，仓库没有创建对应的发布标签。打包后的 JAR 沿用 Maven 工程的 `1.0-SNAPSHOT` 版本号。

## 课程验收整理 · 2026-12-27

- 在 [PR #14](https://github.com/muxiaozd/world-of-zuul-1-template/pull/14) 中合入 Maven 验证、JaCoCo、Checkstyle 与 GitHub Actions。桌面游戏逻辑和存档格式保持不变。
- 补充[测试注释](https://github.com/muxiaozd/world-of-zuul-1-template/commit/e404183)、[过程记录](https://github.com/muxiaozd/world-of-zuul-1-template/commit/02eea12)、[需求追踪](docs/design/requirements.md)和[实测报告](docs/testing/test-report.md)。
- 本次保留单机版，取消了多人联机和其他候选玩法。

## v0.5 · 2026-12-22 · 图形手册

新增[只读页面](https://github.com/muxiaozd/world-of-zuul-1-template/commit/412f676)和 [Swing 窗口](https://github.com/muxiaozd/world-of-zuul-1-template/commit/ee47246)，支持点击地图、取放物品、存读档和阅读设置。存档新增可选的 `largePrint`，此前保存的单机进度仍可加载。操作示例和截图见 [f6cc146](https://github.com/muxiaozd/world-of-zuul-1-template/commit/f6cc146)。

## v0.4 · 2026-12-17 至 12-22 · 数据与进度

[地图改为 JSON 配置](https://github.com/muxiaozd/world-of-zuul-1-template/commit/6e573bc)，按稳定标识建立出口和道具。随后引入 [SQLite 命名存档](https://github.com/muxiaozd/world-of-zuul-1-template/commit/78976b9)，读取失败时保留当前局。

## v0.3 · 2026-12-15 · 背包

[取放及负重](https://github.com/muxiaozd/world-of-zuul-1-template/commit/d03016b)支持整批放下和超重拒绝。[魔法饼干](https://github.com/muxiaozd/world-of-zuul-1-template/commit/b6681e0)每局一块，可将上限从 5 提高到 7。

## v0.2 · 2026-12-15 · 探索

[重构命令表](https://github.com/muxiaozd/world-of-zuul-1-template/commit/ffa7a79)，增加[查看与逐步回退](https://github.com/muxiaozd/world-of-zuul-1-template/commit/45d5545)和[随机传送室](https://github.com/muxiaozd/world-of-zuul-1-template/commit/b93ecba)。

## v0.1 · 2026-12-14 至 12-15 · 原版基线

[分析原版](https://github.com/muxiaozd/world-of-zuul-1-template/commit/8665731)，补齐[源码标注](https://github.com/muxiaozd/world-of-zuul-1-template/commit/55fb787)并加入 [14 项基线测试](https://github.com/muxiaozd/world-of-zuul-1-template/commit/c9db1b9)。
