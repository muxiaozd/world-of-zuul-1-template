# 单机交付验收计划

## 准备

使用个人 Fork 的全新克隆，准备 JDK 11 或更高版本，设置 `JAVA_HOME`。首次构建需要网络下载 Maven 和依赖。命令示例在 Windows PowerShell 的仓库根目录运行。Linux 或 macOS 将 `.\mvnw.cmd` 换成 `./mvnw`。

~~~powershell
.\mvnw.cmd -B -ntp clean verify
$jar = "target/world-of-zuul-1.0-SNAPSHOT.jar"
$db = Join-Path $env:TEMP ("zuul-" + [guid]::NewGuid() + ".db")
java "-Dzuul.db=$db" -jar $jar
~~~

同一 PowerShell 窗口中用同一个 `$db` 重启，避免覆盖已有进度。只运行存档测试可使用 `.\mvnw.cmd "-Dtest=SaveStoreTest" test`。桌面验证在有图形显示的环境中另行运行。

## 验收用例

| 编号 | 操作 | 预期与失败判定 |
| --- | --- | --- |
| T01 解析 | 输入空行、`go`、`go north`、`quit now` | 各有提示，仍在校门，能够继续输入 |
| T02 查看与负重 | `go south`、`look`、`take book`、`take laptop`、`go east`、`take key`、`items` | 书和电脑共重 5，钥匙仍在办公室 |
| T03 改变物品归属 | 接上例，`drop book`、`take key`、`back`、`back`、`items`、`drop all` | 回到校门时背包重 4，放下后电脑与钥匙在校门，书留在办公室 |
| T04 传送 | 在校门 `go east`、`go north`、`back` | 经传送室落在普通房间，回退到教室。四个候选由 PortalTest 确定性验证 |
| T05 一次性道具 | 新开一局，依次在教室、酒馆、实验室和办公室找饼干。拾取后连续两次 `eat cookie` | 只有第一次增加上限。背包卸空后上限仍为 7 |
| T06 存档 | 另开新局，`go south`、`take book`、`detail on`、`save lab1`、`quit`，用相同数据库重启后 `load lab1`、`items`、`back` | 书仍在背包，历史能返回校门且显示物品详情 |
| T07 异常路径 | 运行 SaveStoreTest 中的非法版本、读档失败与覆盖中止用例 | 失败读档不改变当前局，写入中止后旧档仍能读出 |
| T08 图形操作 | 用下方命令启动手册。载入 lab1，修改字号，另存。拾取或放下后取消覆盖、取消读档，再确认读取 | 取消时状态保持，确认时恢复选定进度和设置。退出有未保存操作时可取消 |

~~~powershell
java "-Dzuul.db=$db" -jar $jar --gui
~~~

验收分开记录自动化断言、控制台进程和桌面交互。任何一步失败时保留输入、实际结果和版本号，按[缺陷记录](../process/defect-log.md)复现。网络多人游戏不在本轮测试范围内。

[实际测试结果](test-report.md) · [需求追踪](../design/requirements.md)
