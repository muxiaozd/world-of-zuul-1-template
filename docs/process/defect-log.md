# 缺陷与设计问题

## D01　错误的格式版本被误读

12 月 22 日在本地测试存档时发现这个问题。提交 [78976b9](https://github.com/muxiaozd/world-of-zuul-1-template/commit/78976b9) 包含存档功能、修正和回归用例。以下步骤记录的是提交前的故障。

1. 在临时目录启动一局，开启 `detail on`，进入办公室并保存为 `pack`。
2. 只在测试数据库中执行 `UPDATE saves SET format_version = 4294967297 WHERE slot = 'pack'`。
3. 新开一局，走到酒吧，保持物品提示关闭，执行 `load pack`。

程序本应拒绝这个版本，让玩家留在酒吧。实际却读入了办公室的存档，连物品提示也开启了。原因是 JDBC 的 `getInt` 把版本号截断为 `1`，恰好等于当前支持的版本号。

[SaveStore](../../src/cn/edu/whut/sept/zuul/SaveStore.java) 先核对 SQLite 实际字段类型，再按长整数解析和检查范围。重测时超范围版本、值为 1.5 或文本的显示设置都遭到拒绝，随后仍可回退到校门。测试见 [invalidColumnValuesAreRejectedWithoutStateChange](../../test/cn/edu/whut/sept/zuul/SaveStoreTest.java)。

## 设计调整与预防性检查

| 类别 | 观察 | 处理及验证 |
| --- | --- | --- |
| 可维护性 | 原版命令名称和执行分支分开维护，可能只注册名称 | 统一命令注册，临时命令同时出现在帮助和执行路径中 |
| 可配置性 | Room 原有 setExit 已可扩展，具体地图由 Game.createRooms 写死 | 将房间及连接移入 world.json，测试错误出口和不可达房间 |
| 重复解析 | 首版存档命令重复分词检查第三个词 | Parser 记录第三词标记。错误输入不得覆盖旧档，普通移动延续原有行为 |
| 一致性风险 | 批量丢弃若逐件校验，后续冲突可能造成部分成功 | 转移前先检查全部物品。InventoryTest.dropConflictsAreRejectedAtomically 构造冲突 |
| 写入故障注入 | 使用 SQLite 触发器中断覆盖更新 | SaveStoreTest.failedOverwriteKeepsPreviousSave 验证旧档仍可读取 |

有完整复现记录的历史故障只有 D01。上表中的设计调整和人为模拟的写入失败没有计入缺陷数，仅凭这一例也无法估算平均修复时间。

[缺陷模板](../../.github/ISSUE_TEMPLATE/bug.yml)用于记录出错版本、运行环境、复现步骤和影响。修复后附上对应的提交和回归结果。
