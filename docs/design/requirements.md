# 需求与验收追踪

模板列出八项扩充，建议选做约三项。单机版完成其中七项。F2 和 F3 共用 `back`，前者检查能否返回上一个房间，后者检查能否连续回到起点，以及到达起点后再回退会怎样。表中的提交链接指向首次实现该功能的版本，测试链接指向当前源码。

## 课程任务

| 任务 | 输出与核对方法 |
| --- | --- |
| 阅读、运行、绘制 UML | [报告](../../REPORT.md)第 1–2 节对照原版六个类和四对通路，[8665731](https://github.com/muxiaozd/world-of-zuul-1-template/commit/8665731) |
| 源码标注与规范 | [55fb787](https://github.com/muxiaozd/world-of-zuul-1-template/commit/55fb787) 补充包、类和方法注释，[e404183](https://github.com/muxiaozd/world-of-zuul-1-template/commit/e404183) 补齐测试说明。见[规则集](../../config/checkstyle.xml) |
| 设计分析和命令分派 | [CommandWords](../../src/cn/edu/whut/sept/zuul/CommandWords.java) 统一注册，[CommandDispatchTest](../../test/cn/edu/whut/sept/zuul/CommandDispatchTest.java) 的 `registeredCommandIsRecognizedListedAndExecuted` 检查识别、帮助和执行，[ffa7a79](https://github.com/muxiaozd/world-of-zuul-1-template/commit/ffa7a79) |
| 测试用例与结果 | [基线测试](https://github.com/muxiaozd/world-of-zuul-1-template/commit/c9db1b9)、[测试计划](../testing/test-plan.md)、[实测报告](../testing/test-report.md) |
| 个人项目管理 | [阶段记录](../process/development-log.md)、[任务索引](../process/board.md)、[缺陷分析](../process/defect-log.md) |

## 玩家操作

| 编号和目标 | 关键实现 | 验收依据 | 首次提交 |
| --- | --- | --- | --- |
| F1 查看物品 | [Room](../../src/cn/edu/whut/sept/zuul/Room.java)、[Item](../../src/cn/edu/whut/sept/zuul/Item.java) | [ExplorationTest](../../test/cn/edu/whut/sept/zuul/ExplorationTest.java) 检查空房、多件物品、描述及重量 | [45d5545](https://github.com/muxiaozd/world-of-zuul-1-template/commit/45d5545) |
| F2 单步回退 | [Player](../../src/cn/edu/whut/sept/zuul/Player.java) | [ExplorationTest](../../test/cn/edu/whut/sept/zuul/ExplorationTest.java) 的 `backReturnsOneRoom` 验证上一个出发点 | [45d5545](https://github.com/muxiaozd/world-of-zuul-1-template/commit/45d5545) |
| F3 连续回退 | [Player](../../src/cn/edu/whut/sept/zuul/Player.java) 的历史栈 | [ExplorationTest](../../test/cn/edu/whut/sept/zuul/ExplorationTest.java) 的 `consecutiveBackTracksToStart` 检查栈空，另有重访及改道测试 | [45d5545](https://github.com/muxiaozd/world-of-zuul-1-template/commit/45d5545) |
| F4 传送 | [PortalRoom](../../src/cn/edu/whut/sept/zuul/PortalRoom.java) | [PortalTest](../../test/cn/edu/whut/sept/zuul/PortalTest.java) 用确定的随机序列覆盖四个落点，回退到阶梯教室 | [b93ecba](https://github.com/muxiaozd/world-of-zuul-1-template/commit/b93ecba) |
| F5 玩家与负重 | [Inventory](../../src/cn/edu/whut/sept/zuul/Inventory.java)、[ItemCommands](../../src/cn/edu/whut/sept/zuul/ItemCommands.java) | [InventoryTest](../../test/cn/edu/whut/sept/zuul/InventoryTest.java) 验证满载和拒绝，[CookieTest](../../test/cn/edu/whut/sept/zuul/CookieTest.java) 验证一次性增重 | [d03016b](https://github.com/muxiaozd/world-of-zuul-1-template/commit/d03016b)、[b6681e0](https://github.com/muxiaozd/world-of-zuul-1-template/commit/b6681e0) |
| F6 多人登录 | 范围调整时取消 | 无联机验收结果，见[关闭的任务](https://github.com/muxiaozd/world-of-zuul-1-template/milestone/4?closed=1) | 无 |
| F7 图形操作 | [AdventureBook](../../src/cn/edu/whut/sept/zuul/AdventureBook.java)、[JournalPage](../../src/cn/edu/whut/sept/zuul/JournalPage.java) | [AdventureBookTest](../../test/cn/edu/whut/sept/zuul/AdventureBookTest.java) 检查按钮、地图、物品和尺寸，另有桌面验证 | [412f676](https://github.com/muxiaozd/world-of-zuul-1-template/commit/412f676)、[ee47246](https://github.com/muxiaozd/world-of-zuul-1-template/commit/ee47246) |
| F8 保存进度与设置 | [SaveStore](../../src/cn/edu/whut/sept/zuul/SaveStore.java)、[GameSnapshot](../../src/cn/edu/whut/sept/zuul/GameSnapshot.java) | [SaveStoreTest](../../test/cn/edu/whut/sept/zuul/SaveStoreTest.java) 验证跨实例恢复、坏档拒绝和写入失败保护 | [78976b9](https://github.com/muxiaozd/world-of-zuul-1-template/commit/78976b9) |
| 地图数据配置 | [WorldLoader](../../src/cn/edu/whut/sept/zuul/WorldLoader.java)、[world.json](../../resources/world.json) | [WorldLoaderTest](../../test/cn/edu/whut/sept/zuul/WorldLoaderTest.java) 验证单向出口、物品和可达性 | [6e573bc](https://github.com/muxiaozd/world-of-zuul-1-template/commit/6e573bc) |

## 质量要求与限制

命令行和图形手册共用游戏规则。移动失败后，回退路线应当不变。拾取超重物品时，物品应留在地上。读到损坏的存档时，玩家应能继续当前局。

Windows 本地测试和 Linux 自动构建都使用 Maven Wrapper。房间和出口可以在 JSON 里配置。手册上的地标按当前校园图排布，添加新房间时还要补充插图和位置。

[总体设计](architecture.md) · [存档格式](database.md) · [返回报告](../../REPORT.md)
