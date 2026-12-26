# 从输入到游戏状态

`Main` 默认进入控制台，携带 `--gui` 时启动 Swing。两种界面都将游戏动作交给 LocalGameService。控制台只需要文本和退出标志。手册还需了解房间、物品和存档同步状态，因此持有具体的 LocalGameService，并从它取得只读 JournalPage。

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

每条双向实线代表两条出口，方向标注按左至右、右至左的顺序书写。实线表示可选择的移动，虚线表示随机落点。一次传送只增加一条历史记录，`back` 直接返回教室。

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

用书和电脑占满初始背包后，拾取钥匙会在容量判断处停止。先从地面移走钥匙再判断容量会引入额外的恢复步骤。当前实现直到校验全部通过才转移物品。批量放下也在转移前逐件检查目标房间是否有同名物品。

[需求追踪](requirements.md) · [存档与恢复](database.md) · [报告中的类图](../../REPORT.md)
