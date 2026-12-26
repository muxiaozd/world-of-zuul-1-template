# 测试与质量记录

2026 年 12 月 27 日重新克隆[个人仓库的 bd16188](https://github.com/muxiaozd/world-of-zuul-1-template/commit/bd16188)，运行了 12 个测试类中的 81 项 JUnit 测试。全部通过，没有失败、错误或跳过的用例。补充测试注释后再跑一次，结果相同。两次测试之间没有修改游戏代码。

| 验证环境 | 执行范围 | 证据 |
| --- | --- | --- |
| Windows，JDK 13.0.1 | Maven Wrapper 3.9.9，目标 Java 11，本地依赖缓存，`clean verify` | Surefire、JaCoCo XML、Checkstyle XML |
| Ubuntu，Temurin 17 | GitHub Actions 无头构建、测试、Javadoc | [PR #14](https://github.com/muxiaozd/world-of-zuul-1-template/actions/runs/51001907555) 和[主分支运行](https://github.com/muxiaozd/world-of-zuul-1-template/actions/runs/51989018984) 均通过 |
| Windows 桌面 | 单独启动打包后的游戏，使用独立临时数据库 | 桌面窗口脚本、[手册截图](../handbook.png)和[实验室截图](../handbook-lab.png) |

## 测试用例分布

| 测试类 | 数量 | 重点 |
| --- | ---: | --- |
| CommandTest、RoomTest、GameTest | 4 + 2 + 8 | 原版命令、出口映射和输入输出 |
| CommandDispatchTest | 7 | 注册、帮助、执行和退出 |
| ExplorationTest | 13 | 物品展示、失败移动、重访与回退 |
| PortalTest | 4 | 传送候选、触发和实际落点 |
| InventoryTest、CookieTest | 8 + 7 | 重量边界、转移冲突与饼干唯一性 |
| WorldLoaderTest | 15 | 配置有效性、可达性和实例隔离 |
| SaveStoreTest | 7 | 临时数据库、覆盖保护、异常字段与恢复 |
| JournalPageTest、AdventureBookTest | 2 + 4 | 页面隔离、按钮行为、尺寸与字号设置 |

其中包含临时数据库集成测试和 Swing 控件测试。下方独立运行的 Java 进程与桌面脚本不重复计入 81 项。

## 覆盖率与静态检查

JaCoCo 0.8.12 对本地 Maven 测试进程采集覆盖率。按报告根节点的计数汇总，没有排除界面和异常处理代码。

| 指标 | 已覆盖 | 未覆盖 | 总计 | 覆盖率 |
| --- | ---: | ---: | ---: | ---: |
| 指令 | 7,478 | 1,765 | 9,243 | 80.90% |
| 行 | 1,375 | 368 | 1,743 | 78.89% |
| 分支 | 642 | 290 | 932 | 68.88% |
| 方法 | 236 | 54 | 290 | 81.38% |

`LocalGameService.java` 覆盖了 163 行中的 157 行，`ItemCommands.java` 覆盖了 89 行中的 87 行。未覆盖的代码主要集中在图形界面。无头测试没有执行 `JournalMenu.java` 的 130 行代码，`AdventureBook.java` 另有 99 行未执行，合计占全部 368 行未覆盖代码中的 229 行。

桌面脚本另起进程检查了窗口操作，JaCoCo 没有采集这部分数据。若要补充自动测试，优先检查选择存档后又取消读取时，当前进度能否保留。

Checkstyle 对 27 份主源码和 12 份测试源码共 39 个 Java 文件执行[六条规则](../../config/checkstyle.xml)，发现 0 项违规。规则检查制表符、equals 与 hashCode 的配套、非法导入、空语句、switch 穿透和单行多语句。该结果只针对配置的规则。Javadoc 对主源码开启 `-private -Xdoclint:all`，本地另检查了测试源码的参数与异常标注。

## 进程与桌面复验

| 验证范围 | 实际观察 |
| --- | --- |
| T01、T04 导航回归 | 用原始程序与交付 JAR 重放 13 条输入。计入教室新增北出口并统一其方向顺序后，28 行输出一致 |
| T02、T03 负重与取放 | 装满书和电脑后无法拾取钥匙。放下书后取钥匙成功，回到校门时背包重量为 4 |
| T05–T07 跨进程 | 9 次独立启动共用临时目录。读回饼干已消耗的档案后背包为 6 / 7，默认槽和命名槽互不影响，错误第三词未覆盖已有槽 |
| T07 坏档保护 | 分别写入超出范围的版本号、小数和文本类型的显示设置。三次读档都被拒绝，玩家仍在酒吧，物品提示保持关闭，且能回退到校门。SQLite 完整性检查通过 |
| T08 独立窗口 | 触发帮助、空库读取、查看、移动、取放、设置、非法槽名、取消覆盖、取消读档和确认读档。重载后背包内仍有钥匙与电脑，传送后回退到教室，取消退出后可重新开始 |
| T08 兼容性 | 旧版无大字字段可读取。无头测试验证大字设置随存档恢复，独立窗口验证弹窗操作 |

## 复现与查看

按[验收计划](test-plan.md)执行 `clean verify`。查看 `target/surefire-reports/`、`target/site/jacoco/index.html` 和 `target/checkstyle-result.xml`。在线可在 [Java CI](https://github.com/muxiaozd/world-of-zuul-1-template/actions/workflows/linter.yml) 的运行页面下载 `test-quality-reports`。报告依赖具体提交和 JDK，历史构建产物过期后可按同一版本重新生成。
