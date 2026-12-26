# 缺陷与设计问题

## D01　错误的格式版本被误读

**状态**　已修复并有回归用例。发现于 12 月 22 日的存档集成验证，修正包含在 [78976b9](https://github.com/muxiaozd/world-of-zuul-1-template/commit/78976b9)。该提交同时包含功能和修正，首版故障来自提交前的本地验证。

1. 在临时目录启动一局，开启 `detail on`，进入办公室并保存为 `pack`。
2. 只在测试数据库中执行 `UPDATE saves SET format_version = 4294967297 WHERE slot = 'pack'`。
3. 新开一局，走到酒馆，保持物品提示关闭，执行 `load pack`。

预期是拒绝异常版本并留在酒馆。首版读入后跳到了办公室，详细提示也被替换。JDBC 的 `getInt` 将原值截断为 1，恰好等于受支持的格式版本。

[SaveStore](../../src/cn/edu/whut/sept/zuul/SaveStore.java) 先核对 SQLite 实际字段类型，再按长整数解析和检查范围。重测时超范围版本、值为 1.5 或文本的显示设置都遭到拒绝，随后仍可回退到校门。测试见 [invalidColumnValuesAreRejectedWithoutStateChange](../../test/cn/edu/whut/sept/zuul/SaveStoreTest.java)。

## 设计调整与预防性检查

| 类别 | 观察 | 处理及验证 |
| --- | --- | --- |
| 可维护性 | 原版命令名称和执行分支分开维护，可能只注册名称 | 统一命令注册，临时命令同时出现在帮助和执行路径中 |
| 可配置性 | Room 原有 setExit 已可扩展，具体地图由 Game.createRooms 写死 | 将房间及连接移入 world.json，测试错误出口和不可达房间 |
| 重复解析 | 首版存档命令重复分词检查第三个词 | Parser 记录第三词标记。错误输入不得覆盖旧档，普通移动延续原有行为 |
| 一致性风险 | 批量丢弃若逐件校验，后续冲突可能造成部分成功 | 转移前先检查全部物品。InventoryTest.dropConflictsAreRejectedAtomically 构造冲突 |
| 写入故障注入 | 使用 SQLite 触发器中断覆盖更新 | SaveStoreTest.failedOverwriteKeepsPreviousSave 验证旧档仍可读取 |

本表只统计一项有明确复现记录的历史故障。设计调整、模拟失败与回归测试不并入故障数。样本不足以推算缺陷密度或平均修复时间。

后续通过[缺陷模板](../../.github/ISSUE_TEMPLATE/bug.yml)登记版本、环境、复现步骤和影响。修正后关联提交及回归结果，复现条件仍成立时重新打开。
