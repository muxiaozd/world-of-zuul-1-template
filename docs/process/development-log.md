# 开发日志

## 单机阶段回顾

下表依据 2026 年 12 月 14 日至 22 日的提交和测试记录整理。测试数按各阶段累计。可以用 `git log --reverse --format="%as %h %s" 9c68839..f6cc146` 查看这 13 次提交。

| 日期 | 提交 | 变更 | 检查结果 |
| --- | --- | --- | --- |
| 12/14 | [8665731](https://github.com/muxiaozd/world-of-zuul-1-template/commit/8665731) | 核对 UML、命令流程和五个房间 | 按顺序走完原版八个有向出口 |
| 12/14 | [55fb787](https://github.com/muxiaozd/world-of-zuul-1-template/commit/55fb787) | 给包和原版六个类补充 Javadoc | 标明方向、参数和返回结果 |
| 12/15 | [c9db1b9](https://github.com/muxiaozd/world-of-zuul-1-template/commit/c9db1b9) | 引入 Maven 和 JUnit 基线 | 14 项，冻结原版行为 |
| 12/15 | [ffa7a79](https://github.com/muxiaozd/world-of-zuul-1-template/commit/ffa7a79) | 统一命令识别、帮助与分派 | 21 项，导航脚本 28 行一致 |
| 12/15 | [45d5545](https://github.com/muxiaozd/world-of-zuul-1-template/commit/45d5545) | 建立房间物品与移动历史 | 34 项，连续回退到起点 |
| 12/15 | [b93ecba](https://github.com/muxiaozd/world-of-zuul-1-template/commit/b93ecba) | 给教室增加随机传送入口 | 38 项，回退不再次传送 |
| 12/15 | [d03016b](https://github.com/muxiaozd/world-of-zuul-1-template/commit/d03016b) | 实现负重限制和物品转移 | 46 项，验证边界与批量操作 |
| 12/15 | [b6681e0](https://github.com/muxiaozd/world-of-zuul-1-template/commit/b6681e0) | 随机放置一块可食用饼干 | 53 项，手动脚本另启动 12 局 |
| 12/17 | [6e573bc](https://github.com/muxiaozd/world-of-zuul-1-template/commit/6e573bc) | 从 JSON 校验并建立地图 | 68 项，脱离工程目录验证资源读取 |
| 12/22 | [78976b9](https://github.com/muxiaozd/world-of-zuul-1-template/commit/78976b9) | 增加 SQLite 单机存档 | 75 项，另用 9 个进程验证跨局和坏档 |
| 12/22 | [412f676](https://github.com/muxiaozd/world-of-zuul-1-template/commit/412f676) | 为界面提供只读页面数据 | 77 项，核对读档后绑定与回退栈 |
| 12/22 | [ee47246](https://github.com/muxiaozd/world-of-zuul-1-template/commit/ee47246) | 实现 Swing 手册 | 81 项，另启动桌面窗口操作弹窗 |
| 12/22 | [f6cc146](https://github.com/muxiaozd/world-of-zuul-1-template/commit/f6cc146) | 补充界面截图、操作方法与类图 | 形成单机阶段报告 |

## 12 月 22 日　工程管理与质量检查

- 在个人仓库建立里程碑和 [13 条任务](https://github.com/muxiaozd/world-of-zuul-1-template/issues?q=is%3Aissue)，整理开发计划、缺陷和设计文档。此前的工作按上表中的提交记录追溯。
- 测试存档时发现，[版本号被截断](defect-log.md)后，不兼容的存档也能载入。补上超范围的版本号用例，并检查读档失败后能否沿原路回退。
- 第一次构建虽然通过了，日志中却有一条警告，提示 Checkstyle 不识别 `encoding`。查过插件参数后改为 `inputEncoding`。复测数据见[质量记录](../testing/test-report.md)。

## 12 月 27 日　单机版收尾

1. [构建改动 #14](https://github.com/muxiaozd/world-of-zuul-1-template/pull/14) 通过 Java CI 后，快进合并到个人仓库主分支。重新克隆 `bd16188`，从头构建，比较命令行输出，用临时数据库读档并打开手册检查弹窗。
2. 最终保留单机版，取消联机开发。在 GitHub 上将 #6–#12 标为不计划实施。相关里程碑见[任务索引](board.md)。
3. 补齐早期测试类的 Javadoc 和界面测试的异常说明。对照修改前后的源码，确认测试步骤和断言没变，再对 39 个 Java 文件运行 Checkstyle。
4. 在需求表里列出每项功能对应的源码、测试和提交，补上架构图、存档表结构和复测步骤。报告提交情况单独记在 [#13](https://github.com/muxiaozd/world-of-zuul-1-template/issues/13)。
