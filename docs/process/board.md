# 任务与里程碑

12 月 22 日以前的开发进度可以从提交记录中查到。此后用 GitHub Issue 跟踪任务。下表列出了个人仓库的公开链接，无需访问私有看板。

| 范围 | 跟踪入口 | 验收材料 |
| --- | --- | --- |
| 单机开发 | [M1 工程基础](https://github.com/muxiaozd/world-of-zuul-1-template/milestone/1) · [M2 单机探索](https://github.com/muxiaozd/world-of-zuul-1-template/milestone/2) · [M3 存档与手册](https://github.com/muxiaozd/world-of-zuul-1-template/milestone/3) | [13 次历史提交](development-log.md)、[版本变化](../../CHANGELOG.md) |
| 过程记录 | [#1 开发计划](https://github.com/muxiaozd/world-of-zuul-1-template/issues/1) · [#2 缺陷管理](https://github.com/muxiaozd/world-of-zuul-1-template/issues/2) | [计划](development-plan.md)、[时间预算](time-log.md)、[缺陷复现](defect-log.md)、[开发回顾](retrospective.md) |
| 实践报告 | [#3 报告与设计图](https://github.com/muxiaozd/world-of-zuul-1-template/issues/3) | [正文](../../REPORT.md)、[需求追踪](../design/requirements.md) |
| 自动验证 | [#4 CI](https://github.com/muxiaozd/world-of-zuul-1-template/issues/4) · [#5 度量](https://github.com/muxiaozd/world-of-zuul-1-template/issues/5) | [PR #14](https://github.com/muxiaozd/world-of-zuul-1-template/pull/14)、[构建记录](https://github.com/muxiaozd/world-of-zuul-1-template/actions/runs/51989018984)、[测试报告](../testing/test-report.md) |
| 交付检查 | [#13 交付核对](https://github.com/muxiaozd/world-of-zuul-1-template/issues/13) | [单机验收步骤](../testing/test-plan.md)。课程提交渠道与回执单独确认 |
| 已取消 | [M4 联机](https://github.com/muxiaozd/world-of-zuul-1-template/milestone/4) · [M6 玩法候选](https://github.com/muxiaozd/world-of-zuul-1-template/milestone/6) | #6–#12 对应的联机任务已取消 |

## 分支与检查记录

构建配置在 `build/java-quality` 分支上修改，报告和注释在 `docs/software-process` 分支上整理。两个分支都已合并到个人仓库的 `master`。

[合并请求](https://github.com/muxiaozd/world-of-zuul-1-template/pulls?q=is%3Apr)里可以查看文件差异。[Java CI](https://github.com/muxiaozd/world-of-zuul-1-template/actions/workflows/linter.yml) 保存了测试、覆盖率和代码规范检查的结果。桌面窗口的操作记录见测试报告。

仓库使用三种任务模板，分别用于[功能开发](../../.github/ISSUE_TEMPLATE/feature.yml)、[缺陷反馈](../../.github/ISSUE_TEMPLATE/bug.yml)和[工程维护](../../.github/ISSUE_TEMPLATE/task.yml)。
