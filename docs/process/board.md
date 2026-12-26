# 交付任务索引

按阶段回顾代码，按任务检查验收。链接均指向个人 Fork。早期开发用提交记录追溯，12 月 22 日起使用 Issue 整理工作。下表无需访问私有 Projects 即可查阅。

| 范围 | 跟踪入口 | 验收材料 |
| --- | --- | --- |
| 单机开发 | [M1 工程基础](https://github.com/muxiaozd/world-of-zuul-1-template/milestone/1) · [M2 单机探索](https://github.com/muxiaozd/world-of-zuul-1-template/milestone/2) · [M3 存档与手册](https://github.com/muxiaozd/world-of-zuul-1-template/milestone/3) | [13 次历史提交](development-log.md)、[版本变化](../../CHANGELOG.md) |
| 过程记录 | [#1 开发计划](https://github.com/muxiaozd/world-of-zuul-1-template/issues/1) · [#2 缺陷管理](https://github.com/muxiaozd/world-of-zuul-1-template/issues/2) | [计划](development-plan.md)、[用时口径](time-log.md)、[缺陷复现](defect-log.md)、[复盘](retrospective.md) |
| 实践报告 | [#3 结构与证据](https://github.com/muxiaozd/world-of-zuul-1-template/issues/3) | [正文](../../REPORT.md)、[需求追踪](../design/requirements.md) |
| 自动验证 | [#4 CI](https://github.com/muxiaozd/world-of-zuul-1-template/issues/4) · [#5 度量](https://github.com/muxiaozd/world-of-zuul-1-template/issues/5) | [PR #14](https://github.com/muxiaozd/world-of-zuul-1-template/pull/14)、[构建记录](https://github.com/muxiaozd/world-of-zuul-1-template/actions/runs/51989018984)、[测试报告](../testing/test-report.md) |
| 交付检查 | [#13 交付核对](https://github.com/muxiaozd/world-of-zuul-1-template/issues/13) | [单机验收步骤](../testing/test-plan.md)。课程提交渠道与回执单独确认 |
| 取消的范围 | [M4 联机](https://github.com/muxiaozd/world-of-zuul-1-template/milestone/4) · [M6 玩法候选](https://github.com/muxiaozd/world-of-zuul-1-template/milestone/6) | #6–#12 因范围调整关闭。没有实现联机，不计入通过项 |

## 如何复查一次变更

1. 查看任务中的目标、修改范围和验收条件。[功能模板](../../.github/ISSUE_TEMPLATE/feature.yml)、[缺陷模板](../../.github/ISSUE_TEMPLATE/bug.yml)和[工程模板](../../.github/ISSUE_TEMPLATE/task.yml)分别记录不同信息。
2. 检查[合并请求](https://github.com/muxiaozd/world-of-zuul-1-template/pulls?q=is%3Apr)的差异和验证结果。质量配置独立在 `build/java-quality`，报告与注释位于 `docs/software-process`。两者的目标分支均为个人仓库的 `master`。
3. 检查 [Java CI](https://github.com/muxiaozd/world-of-zuul-1-template/actions/workflows/linter.yml) 的测试、覆盖率及规则报告。自动检查不能覆盖的桌面步骤单独列出。
4. 以实际结果更新任务。取消的工作标为不计划实施，未获得回执的提交不记为已提交。
