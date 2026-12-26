# 开发日志

## 单机阶段回顾

以下根据截至 2026 年 12 月 22 日的个人仓库提交和同期测试记录整理。日期按提交记录列示，测试数是各阶段的累计值。可用 `git log --reverse --format="%as %h %s" 9c68839..f6cc146` 核对范围。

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

- 在个人仓库建立里程碑与 [13 条任务](https://github.com/muxiaozd/world-of-zuul-1-template/issues?q=is%3Aissue)，开始整理开发计划、缺陷分类、设计和验收证据。先前的工作由上表追溯。
- 存档集成检查发现，[整数版本截断](defect-log.md)会造成错误进度被接受。测试加入畸形值，并核对失败后仍能回退。
- 构建插件第一次验证能通过，但日志提示 Checkstyle 不识别 `encoding`。核对插件描述后改为 `inputEncoding`。覆盖率、静态检查和未测区域见[质量记录](../testing/test-report.md)。

## 12 月 27 日　单机版收尾

1. [构建改动 #14](https://github.com/muxiaozd/world-of-zuul-1-template/pull/14) 通过 Java CI 后，快进合并到个人仓库主分支。重新克隆 `bd16188`，验证构建、导航输出、临时库恢复和真实桌面窗口。
2. 将交付范围固定为单机版。#6–#12 按不计划实施关闭，未将联机计入已交付功能。保留 [任务索引](board.md) 供复查。
3. 补充早期测试类的 Javadoc 和界面测试的异常说明。按源码差异核对断言和执行流程不变。使用 39 份 Java 源文件重新检查编码规范。
4. 将需求对应到实现、测试和历史提交，补充架构、数据表、复现步骤及证据边界。课程报告提交状态由 [#13](https://github.com/muxiaozd/world-of-zuul-1-template/issues/13) 单独核对。

## 后续记录方式

每次完成可验收的改动后追加日期、任务链接、关键决策、提交或 PR、验证环境、实际结果和遗留风险。失败的复现步骤放在缺陷记录中，避免与测试统计重复。
