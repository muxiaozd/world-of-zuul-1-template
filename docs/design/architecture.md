# 从输入到游戏状态

`Main` 默认启动控制台，加上 `--gui` 后打开 Swing 手册。两种界面都由 `LocalGameService` 执行游戏命令。控制台通过 `GameService` 取得提示文本和退出标志。手册还要绘制地图和背包，因此直接从 `LocalGameService` 取得只读的 `JournalPage`，并在存读档后检查进度是否已同步。

~~~mermaid
flowchart TB
    Main --> Game[控制台 Game]
    Main --> Book[手册 AdventureBook]
    Game --> API[GameService 接口]
    API --> Local[LocalGameService]
    Book --> Local
    Local --> Parser[Parser 与 CommandWords]
    Local --> World[World 与 Room]
    Local --> Player[Player 与 Inventory]
    Local --> ItemOps[ItemCommands]
    ItemOps --> Player
    JSON[(world.json)] --> Loader[WorldLoader]
    Loader --> World
    Local --> Snapshot[GameSnapshot]
    Local --> Store[SaveStore]
    Store --> DB[(SQLite)]
    Local --> Page[JournalPage 只读数据]
    Page --> Book
~~~

## 数据归属

| 状态 | 所属对象 | 必须保持的条件 |
| --- | --- | --- |
| 当前位置和历史 | Player | 只有成功移动才把出发房间压栈，传送室只作中转 |
| 出口和地面物品 | Room | 反向出口单独设置，同一标识不能覆盖已有物品 |
| 随身物品与上限 | Inventory | 物品总重不超过上限，食用饼干后该物品消失 |
| 物品和地点定义 | World | 存档按稳定标识匹配，描述只用于展示 |
| 抵达提示和字号 | LocalGameService | 与选中的存档一起恢复 |
| 地图、按钮和清单 | JournalPage | 从当前局复制视图，绘制不会移动玩家或抽取传送落点 |

## 校园路径

~~~mermaid
flowchart LR
    P[校园酒馆] <-->|东 / 西| G[学院正门]
    G <-->|东 / 西| T[阶梯教室]
    G <-->|南 / 北| L[计算实验室]
    L <-->|东 / 西| O[教务办公室]
    T -->|北| R[传送室]
    R -.-> G
    R -.-> P
    R -.-> L
    R -.-> O
~~~

实线是玩家可以选择的路线。例如，从正门向南到实验室，反向走就向北回到正门。虚线指向四个可能的传送落点。经过传送室时，历史栈只记一次出发地点，所以 `back` 会直接回到教室。

## 为什么先校验再取物

~~~mermaid
flowchart TD
    A[输入 take 或点击拾取] --> B{提供物品标识且物品在地面上？}
    B -->|否| R[提示失败并保持原状]
    B -->|是| C{背包已有同名物品？}
    C -->|是| R
    C -->|否| D{重量不超过剩余容量？}
    D -->|否| R
    D -->|是| E[从房间移除并加入背包]
    E --> F[返回成功提示并更新显示]
~~~

书和电脑共重 5，正好装满初始背包。这时在办公室拾取钥匙，程序检查到容量不足就会返回，钥匙还留在地上。批量放下物品时也一样，先逐件检查房间里是否有同名物品，再一次转移全部物品。

[需求追踪](requirements.md) · [存档与恢复](database.md) · [报告中的类图](../../REPORT.md)
