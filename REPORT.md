# World of Zuul 软件工程实践一

**校园探险的命令重构与单机扩充**　[个人仓库](https://github.com/muxiaozd/world-of-zuul-1-template) · [运行说明](README.md#本地构建与测试) · [需求追踪](docs/design/requirements.md)

## 项目概述

样例程序允许玩家在五个房间之间移动。加入新动作后，如何确保命令行、帮助列表和图形按钮遵循同一套规则？本项目先为原版建立 14 项行为测试，再统一命令注册，将游戏状态从控制台移出。随后增加物品、路径历史、随机传送和背包，最后让 Swing 手册和命令行共用单机服务与 SQLite 存档。

按模板编号，交付 F1–F5、F7、F8 七项。F2 和 F3 共用历史栈，分别验证一次返回和连续回到起点。F6 多人联网已取消。Windows 本地和 GitHub Actions 均通过构建，最终 81 项自动化测试全部通过。各节中的累计数对应当时的版本。

| 阅读目的 | 对应章节与材料 |
| --- | --- |
| 还原原版运行过程 | 第 1–2 节的六类 UML、移动过程和实测记录 |
| 检查设计改进 | 第 3–4 节的职责分析、命令时序与注册测试 |
| 对照功能操作 | 第 5–8 节的回退、传送、负重与饼干，第 9–11 节的地图、存档与手册 |
| 复查验收和过程 | 第 12–14 节的质量分析、任务管理和局限，另见[任务索引](docs/process/board.md) |

## 1. 样例工程结构

基准版本为 `9c68839`。六个类都位于 `cn.edu.whut.sept.zuul` 包中。程序从控制台读取命令，每轮执行一条，直到玩家单独输入 `quit`。

### 1.1 UML 类图

下图保留与命令处理和房间移动相关的成员。实线表示对象持有的引用，虚线表示创建或临时使用。图中的组合关系表示对象由所属类创建并持有。

```mermaid
classDiagram
    class Main {
        +main(String[] args)$ void
    }
    class Game {
        -Parser parser
        -Room currentRoom
        -createRooms() void
        +play() void
        -processCommand(Command command) boolean
        -goRoom(Command command) void
        -quit(Command command) boolean
    }
    class Parser {
        -CommandWords commands
        -Scanner reader
        +getCommand() Command
        +showCommands() void
    }
    class CommandWords {
        -String[] validCommands$
        +isCommand(String aString) boolean
        +showAll() void
    }
    class Command {
        -String commandWord
        -String secondWord
        +getCommandWord() String
        +getSecondWord() String
        +isUnknown() boolean
        +hasSecondWord() boolean
    }
    class Room {
        -String description
        +setExit(String direction, Room neighbor) void
        +getExit(String direction) Room
        +getLongDescription() String
    }
    Main ..> Game : 创建并启动
    Game *-- Parser : 读取输入
    Parser *-- CommandWords : 校验命令词
    Parser ..> Command : 创建
    Game ..> Command : 处理
    Game --> "1" Room : 当前位置
    Room --> "0..*" Room : 按方向查找出口
```

### 1.2 从输入到移动

以从校门口输入 `go south` 为例。

1. `Main.main()` 创建 `Game`。构造期间，`createRooms()` 建立地图并把 `currentRoom` 指向校门口。随后 `play()` 启动循环。
2. `Parser.getCommand()` 读取一行，取出前两个词。它向 `CommandWords` 查询 `go` 是否有效，再返回保存了 `go` 和 `south` 的 `Command` 对象。
3. `Game.processCommand()` 根据第一个词调用 `goRoom()`。方向是否可用取决于当前房间，因此由 `currentRoom.getExit("south")` 查询。
4. 校门口的南出口指向实验室。游戏更新 `currentRoom` 并输出实验室的描述和出口。如果查询返回 `null`，原位置保持不变。两种情况下游戏都会继续读取输入。

### 1.3 地图与出口

每个房间用 `HashMap<String, Room>` 保存方向与目标房间的对应关系。`setExit()` 只写入一个方向。下面四条双向通路由八次调用建立，返回路线需要单独设置。

| 起点 | 去程 | 终点 | 回程 |
| --- | --- | --- | --- |
| 校门口 outside | east | 阶梯教室 theater | west |
| 校门口 outside | west | 酒吧 pub | east |
| 校门口 outside | south | 实验室 lab | north |
| 实验室 lab | east | 办公室 office | west |

## 2. 原版运行验证

在 Windows 上用 JDK 13.0.1 编译全部六个源文件，运行入口为 `cn.edu.whut.sept.zuul.Main`。以下为同一次控制台会话的实测结果，按表中顺序输入，每个命令占一行。

| 输入 | 观察结果 |
| --- | --- |
| `help` | 列出 `go`、`quit`、`help` |
| `go` | 提示 `Go where?` |
| `go north` | 提示 `There is no door!`，仍在校门口 |
| `go south` → `go east` → `go west` → `go north` | 依次到达实验室、办公室、实验室、校门口 |
| `GO east` | 命令无法识别，仍在校门口 |
| `go west extra` → `go east` | 第三个词被忽略，进入酒吧后返回校门口 |
| `go east` → `go west` | 进入阶梯教室后返回校门口 |
| `quit now` → `quit` | 第一次提示 `Quit what?` 并继续等待，第二次正常退出 |

这组检查覆盖了全部八个有向出口。后续测试应比较出口集合，因为散列表没有约定出口的显示顺序。

## 3. 原版设计分析

| 原版做法 | 扩充时遇到的问题 | 调整 |
| --- | --- | --- |
| Parser 从控制台取输入，Game 在循环中处理并输出 | 重放一个动作需要准备输入流，图形操作也需要同一套规则 | Game 处理控制台，Parser 解析一行，LocalGameService 执行动作 |
| Game 只持有当前房间 | 同一地点可能由不同路径抵达，检查出口无法还原来路 | Player 保存实际经过的路径，成功移动才压栈 |
| Room 可动态设置出口，具体连接由 Game.createRooms 写入 | 变更地图要改 Java，错误连接在游玩时才容易发现 | WorldLoader 读取配置，建图时检查目标和可达性 |
| 命令名与执行分支分别维护 | 新名称可能出现在帮助中却无法执行 | 将命令名和处理方法成对注册 |

命令名称保存在 `CommandWords.validCommands` 中，执行逻辑则由 `Game.processCommand()` 的条件分支选择。如果只把 `look` 加进数组，帮助列表会列出它，解析器也会接受它，但输入后没有任何分支负责执行。这种不一致很难从帮助列表看出来。

重构的验收分两步。先确认原有三条命令仍按原规则运行，特别是 `quit now` 继续游戏、`quit` 结束游戏。再在测试中注册一个新命令，检查它能否同时被识别、列出和执行。完整的[模块关系与操作流程](docs/design/architecture.md)展示了两种入口如何共用规则。

## 4. 命令分派重构

### 4.1 行为基线

在修改命令处理前，先用 14 项 JUnit 测试记录原版行为（提交 [c9db1b9](https://github.com/muxiaozd/world-of-zuul-1-template/commit/c9db1b9)）。其中 4 项检查命令词和参数，2 项检查单向出口与覆盖，8 项通过控制台脚本检查帮助、地图、错误输入和退出。原版的八个有向出口由同一项测试逐条验证。

### 4.2 处理一行输入的过程

原版的命令名称和处理逻辑分散在两个类中。改动后，每局游戏在自己的注册表中把命令名称关联到处理方法。解析器查询注册表，帮助命令读取同一组名称，执行时通过查表取得处理方法。

~~~mermaid
sequenceDiagram
    participant UI as Game
    participant S as LocalGameService
    participant P as Parser
    participant R as CommandWords
    UI->>S: execute("go south")
    S->>P: parse("go south")
    P->>R: isCommand("go")
    R-->>P: true
    P-->>S: Command("go", "south")
    S->>R: 查找 go 对应的处理方法
    R-->>S: handleGo
    S->>S: 检查南出口并更新位置
    S-->>UI: CommandResult(位置描述, false)
~~~

Game 只负责控制台交互，GameService 约定如何提交动作和读取位置。LocalGameService 负责单机规则，CommandResult 最初携带显示文本和退出标志，接入手册后增加了存读档成功标志。这样可以直接向服务提交命令并断言状态，无需在每个测试中替换标准输入输出。

### 4.3 检验扩展成本

在测试里注册一个临时命令，验证它同时出现在帮助中，并能接收参数、返回结果。该命令只属于测试创建的实例。原有分派流程保持不变。其他测试分别检查空白分隔、位置隔离、错误方向、退出标记和输入流结束。

重构后执行 Maven 打包，21 项测试全部通过。另用同一段导航、错误输入和退出脚本分别运行原版与重构后的程序，按行比较，28 行输出一致。

## 5. 房间物品与路径回退

### 5.1 房间里有什么

默认移动时显示位置和出口。输入 `look` 可随时查看物品，开启 `detail on` 后抵达房间时也会显示物品。Item 保存标识、描述和正整数重量。Room 按照放入顺序列出物品，拒绝重复标识。调用者只能读取物品集合，增删要通过房间的方法完成。

### 5.2 如何沿原路返回

单步返回只需记录上一个房间，连续返回则需要保留整条路径。Player 用一个栈同时支持这两种情况。只有成功移动才把出发房间压栈。回退时弹出栈顶并直接更新位置。如果把回退也当作一次普通移动，新压入的房间会让玩家在两个地点之间来回走。

| 操作 | 当前位置 | 栈顶到栈底 |
| --- | --- | --- |
| 开始 | 校门 | 空 |
| go south | 实验室 | 校门 |
| look | 实验室 | 校门 |
| go east | 办公室 | 实验室、校门 |
| go north（无出口） | 办公室 | 实验室、校门 |
| back | 实验室 | 校门 |
| back | 校门 | 空 |
| back | 校门，提示无路可退 | 空 |

### 5.3 改进后的类关系

~~~mermaid
classDiagram
    Game --> GameService
    GameService <|.. LocalGameService
    GameService ..> CommandResult
    LocalGameService *-- CommandWords
    LocalGameService *-- Parser
    Parser --> CommandWords
    Parser ..> Command
    LocalGameService *-- Player
    Player --> "1" Room : 当前位置
    Player --> "0..*" Room : 历史栈
    Room --> "0..*" Room : 方向出口
    Room --> "0..*" Item : 房间物品
~~~

接入 `look` 和 `back` 时，只在 LocalGameService 注册两个动作并实现对应方法。控制台、解析器和命令注册表的代码保持不变。

新增 13 项探索测试，覆盖重量边界、房间集合、空房、移动与查看的区别、参数错误、连续回退、改道、重访和玩家之间的隔离。执行 clean package 后总计 34 项通过，失败、错误、跳过均为 0。对打包后的 JAR 执行上表路线，回退顺序与预期一致。

## 6. 随机传送

保留原地图的八个有向出口，在阶梯教室北侧增加一个传送室。普通房间的 `resolveArrival()` 返回自己，PortalRoom 从四个普通房间中抽取一个。候选不包括教室和传送室，避免原地传送或连续触发。

移动分两步完成。先确定实际落点，再调用一次 `Player.moveTo()`。如果先进入传送室再移动，历史栈就会多出一个玩家无法停留的房间。现在回退时会直接回到教室。

测试通过指定随机数序列覆盖四个落点，检查每次进入都会重新选择、普通移动不消耗随机数、传送室不进入历史栈以及候选集合不会受外部修改影响。新增 4 项测试，累计 38 项通过。运行打包后的 JAR 连续两次进入传送室，分别到达办公室和实验室，回退均返回阶梯教室。

## 7. 拾取、丢弃与负重

Player 持有独立的 Inventory。房间和背包都用物品标识查找对象，转移时保留同一个 Item。负重根据当前物品实时求和，避免在多条命令中分别维护一个可能失准的总数。重量使用 long 累计，拾取时检查物品重量是否超过剩余容量。

### 为什么 drop all 要先检查再移动

背包里有书和电脑，地上已有另一个标识为 laptop 的物品。若边检查边移动，书会先被放下，随后电脑遇到冲突，指令只完成了一半。现在先检查全部标识，发现冲突就保持原状。只有检查通过才转移全部物品。该用例验证一条单机命令中多件物品的归属保持一致。

### 实际路线

| 操作 | 背包重量 | 关键结果 |
| --- | --- | --- |
| 实验室拾取书和电脑 | 5 / 5 | 刚好满载，两个物品都能带走 |
| 办公室拾取钥匙 | 5 / 5 | 超重，钥匙仍在办公室 |
| 放下书，再拿钥匙 | 4 / 5 | 书留在办公室 |
| 两次 back，再 drop all | 0 / 5 | 电脑与钥匙在校门口 |
| 再次走到办公室并 look | 0 / 5 | 书仍在办公室，钥匙未重新出现 |

物品命令集中在 ItemCommands 中，统一注册到 CommandWords。新增 8 项测试，累计 46 项通过，覆盖上限、超重、批量冲突、无效输入、历史隔离和大重量求和。上表路线另用 JAR 验证。

## 8. 魔法饼干与联合验证

创建游戏时，只从阶梯教室、酒吧、实验室和办公室中随机选一个房间放入饼干。传送和饼干分别使用独立的随机源。这样测试能指定饼干所在房间，同时保持原先的传送顺序。

`eat cookie` 只消耗背包里的饼干。地上的饼干要先拾取。Inventory 在移除饼干前检查是否持有以及上限能否安全增加。成功后，物品重量减少 1，负重上限增加 2。重复输入命令不会再次增加上限。新开一局时，负重上限重置为 5。

~~~mermaid
classDiagram
    GameService <|.. LocalGameService
    LocalGameService *-- Player
    LocalGameService *-- CommandWords
    CommandWords ..> ItemCommands : 绑定方法
    ItemCommands --> Player
    Player *-- Inventory
    Inventory --> "0..*" Item : 携带
    Player --> Room : 当前位置
    Room --> "0..*" Item : 地面物品
    Room <|-- PortalRoom
    PortalRoom --> "1..*" Room : 候选落点
~~~

新增 7 项测试后，运行 Maven 构建，累计 53 项通过，无失败、错误或跳过。另用 JAR 独立启动 12 局，逐局遍历四个候选房间，每局只成功拾取一块饼干。食用后再次尝试均未增加上限。最终均能带走书、电脑和钥匙（总重 6，上限 7），回到校门放下全部物品后，地面总重为 6，背包重量为 0。

第 8 节验证的是单机控制台当局内的操作。退出程序后的进度恢复见第 10 节。

## 9. 将地图和物品移到 JSON

完成第 8 节的功能后，`createRooms()` 已同时负责创建房间、连通出口、分配物品和选择饼干位置。修改一条路线也需要编辑 Java。现在房间数据保存在 [resources/world.json](resources/world.json) 中，WorldLoader 负责读取配置和校验，World 保存本局的房间与物品定义。LocalGameService 负责玩家操作。

### 从配置到一局游戏

1. 用 UTF-8 读取 JAR 中的配置，按稳定的房间编号建立索引。说明文字只用于展示。
2. 校验起点、出口目标、物品标识和随机候选。沿普通出口和传送落点遍历地图，拒绝从起点不可达的房间。
3. 建立普通房间，再把传送室的落点编号解析为房间引用，最后连接单向出口。新游戏按配置放置物品，独立抽取一次饼干位置。
4. 恢复存档时可以只创建地图结构，随后按记录分配物品，避免重新生成一份初始物资。

### 配置改动的验证

测试从内存读取修改后的 JSON，检查房间描述与连接、物品数据和随机落点，并构造错误地图验证拒绝原因。普通房间可以停留，传送室只作为路径中的中转点。因此传送室不能用作起点，也不能放置道具或设置普通出口。

新增 15 项配置测试，累计 68 项通过。移出工程目录单独运行打包后的 JAR，验证配置资源、传送与回退均可用。

## 10. 用 SQLite 保存单机进度与设置

### 存档边界

以槽名作为主键。每个槽保存一个玩家和一份独立的世界状态。位置和物品均使用地图中的编号，房间描述可以单独调整。存档只记录已经发生的结果，例如饼干的位置和玩家实际到达的房间。下次进入传送室仍会重新抽取落点。

~~~mermaid
classDiagram
    LocalGameService --> SaveStore : 读写存档
    LocalGameService ..> GameSnapshot : 转换进度
    LocalGameService ..> WorldLoader : 重建地图
    LocalGameService --> Player : 当前玩家
    LocalGameService --> World : 当前世界
    SaveStore ..> SaveRecord : 返回记录
    GameSnapshot ..> World : 恢复地面物品
    GameSnapshot ..> Player : 重建玩家
    Player --> Inventory : 持有背包
~~~

| saves 表字段 | 作用 |
| --- | --- |
| `slot` | 唯一槽名，缺省值由命令处理器指定为 `default` |
| `format_version` | 进度数据的格式版本 |
| `map_version` | 存档时使用的地图版本 |
| `detail_on` | 移动及回退时是否自动显示房间物品，0 表示关，1 表示开 |
| `progress_json` | 玩家姓名、当前位置、回退栈、负重上限、背包、各房间的物品清单和可选的大字设置 |

字段约束与出错后的处理路径见[存档表和读写时序图](docs/design/database.md)。

### 如何保护已有进度

保存时先生成进度数据，再用一条带参数的插入或更新语句写入指定槽。测试通过 SQLite 触发器中止一次覆盖操作，随后从新建的游戏服务读取旧档，检查原有进度是否保留。

读档时先检查版本和设置，再创建一份空地图，校验房间、物品、负重和饼干状态。回退栈按最近一次出发点优先的顺序恢复，重复经过的房间也会保留。校验全部通过后才替换正在使用的世界、玩家和设置，并将物品命令绑定到恢复出的玩家。

测试中将格式版本改为 `4294967297`，发现 JDBC 的 `getInt` 会把它截断为当前版本 `1`。修正后，读档会拒绝这个值，也会拒绝用小数或文本表示的非法显示设置。失败后仍能在原房间继续操作和回退。

### 验证结果

新增 7 项存档测试。执行 Maven 的 `clean package` 后，累计 75 项全部通过，无失败、错误或跳过。Javadoc 检查通过。

将打包后的 JAR 从工程目录外启动，共运行 9 个独立的 Java 进程，使用同一临时目录验证以下行为。

- 未存档时只移动和查看房间，目录中没有生成数据库。
- 吃掉饼干，带着书、电脑和钥匙存档。重启后背包总重为 6，上限为 7。在办公室放下钥匙，连续两次回退至校门。再次进入办公室时能看到钥匙。
- 读取另一份初始存档，背包为空，上限为 5。输入多余参数时不会误覆盖原档。省略槽名保存，退出再读档后仍在阶梯教室。
- 逐次修改临时库中的版本和设置字段，三次异常读档均被拒绝。玩家仍在酒吧，详细显示保持关闭，回退可以到达校门。

本节仅验证单机存档。图形版的读写操作和字号设置见第 11 节。

## 11. 单机图形界面

### 让两种入口共用游戏规则

图形版通过 `--gui` 启动，原有命令行入口仍可用。手册左页给出当前位置、场景图、文字描述和方向按钮。右页的地图和清单随玩家操作更新。游戏开始时就能移动，也可以直接读档。

![实验室中的物品与负重](docs/handbook-lab.png)

以点击地图上的计算实验室为例，手册先从当前位置的出口中查到方向 `south`，再将 `go south` 交给 LocalGameService。回退历史由 Player 维护。地图绘制只读取出口，不会触发传送或改变随机数序列。

~~~mermaid
classDiagram
    Main ..> Game : 命令行
    Main ..> AdventureBook : 图形版
    Game --> GameService
    GameService <|.. LocalGameService
    BookCanvas <|-- AdventureBook
    AdventureBook --> LocalGameService : 执行动作
    LocalGameService ..> JournalPage : 复制可见状态
    AdventureBook --> JournalPage : 读取状态
    AdventureBook --> BookPainting
    AdventureBook ..> JournalMenu
    BookPainting --> CampusMap
    BookPainting --> JournalArt
    CampusMap --> JournalArt
~~~

### 界面和存档

- JournalPage 按房间编号保存实际出口，复制当前地面、背包、负重和回退信息。读档替换玩家后重新生成页面，避免继续显示旧玩家的物品。
- 书页按设计尺寸等比缩放。按钮使用 Swing 的键盘焦点和动作监听，绘制与布局采用同一套坐标。六处校园地标在图上的排布和中文图注按当前地图设计，扩建地图时还需补充插图、坐标与图注。
- 读写 SQLite 由 SwingWorker 执行。等待期间锁定操作，完成后在事件分派线程刷新界面。保存和读档成功由 CommandResult 的同步标记确认。覆盖已有槽、放弃未保存进度之前均有确认框。
- 进度 JSON 新增可选布尔字段 `largePrint`。旧存档中没有这一字段时使用标准字号。图形版的移动提示与命令行的 `detail` 共用同一个设置。

### 验证记录

[页面测试](test/cn/edu/whut/sept/zuul/JournalPageTest.java)覆盖地标、回退、只读数据隔离和读档刷新。[控件测试](test/cn/edu/whut/sept/zuul/AdventureBookTest.java)在 Swing 事件分派线程触发真实按钮，检查传送与回退、超重拒绝、食用饼干、批量放下、字号兼容，并在 880、1280 和 1600 三种宽度检查组件边界和点击位置。

在 Windows、JDK 13.0.1 下运行 Maven 构建，累计 81 项测试通过，无失败、错误或跳过。Javadoc 检查通过。另在临时数据库中启动打包后的图形程序，验证了以下操作。

| 操作 | 实际结果 |
| --- | --- |
| 空库读档、输入非法槽名 | 显示说明，仍可返回或更正名称 |
| 保存后放下物品，取消覆盖，再取消读档 | 当前局保持放下后的状态 |
| 确认读档，打开背包 | 电脑和钥匙恢复，回退可返回实验室和校门 |
| 从教室进入传送室后回退 | 返回教室，仍可再次进入传送室 |
| 取消退出，再确认新旅程 | 取消后可继续操作，开启新旅程后回到校门 |

以上检查覆盖本地单人操作。两种入口可以依次读取同一份存档，不支持多名玩家同时共享世界。

## 12. 软件测试与质量分析

### 12.1 检查方法

对命令处理，先用同一组输入重放原版与交付版。新增传送室后，需要单独核对教室多出的北出口和出口顺序。对随机行为，测试指定随机数序列，逐个覆盖四个传送落点。对存档，分别检查正常恢复、错误输入、写入中止以及读档被拒绝后的当前状态。图形版除控件测试外，再单独启动 Windows 程序核对对话框。

2026 年 12 月 27 日从[个人仓库的 bd16188](https://github.com/muxiaozd/world-of-zuul-1-template/commit/bd16188) 重新克隆，使用 JDK 13.0.1 和 Maven Wrapper 3.9.9 执行 `clean verify`。补齐测试注释后再次运行。两次结果一致。[自动构建](https://github.com/muxiaozd/world-of-zuul-1-template/actions/runs/51989018984)另在 Ubuntu 和 JDK 17 上验证。

| 检查项 | 结果 | 说明 |
| --- | --- | --- |
| JUnit | 12 个测试类，81 项通过 | 失败、错误、跳过均为 0，包含数据库和 Swing 控件测试 |
| JaCoCo 行覆盖 | 1,375 / 1,743，78.89% | 主源码全量统计，包含手册界面 |
| JaCoCo 分支覆盖 | 642 / 932，68.88% | 未覆盖的条件路径仍需单独分析 |
| Checkstyle | 39 个 Java 文件，0 项违规 | 27 份主源码与 12 份测试，限于[六条已启用规则](config/checkstyle.xml) |
| Javadoc | 文档检查通过 | 包含非公开成员，本地同时检查了测试源码 |

### 12.2 对结果的解释

未覆盖的 368 行中，229 行集中在 `JournalMenu.java` 和 `AdventureBook.java`。无头测试可以触发按钮，却无法完整模拟窗口中取消覆盖存档或确认退出的过程。独立桌面验证补查了这些操作，其执行数据没有合入覆盖率。将来若改动读档确认，优先将「是否放弃未保存操作」的判断从窗口中分离出来，便于分别验证保存、取消和继续三个结果。

复验步骤见[测试计划](docs/testing/test-plan.md)。[测试报告](docs/testing/test-report.md)列出各测试类数量、覆盖率分母、独立进程和桌面结果。

## 13. 个人软件过程与项目管理

### 13.1 计划和实际进度

| 日期 | 可核对的工作 | 决策与结果 |
| --- | --- | --- |
| 12 月 14–15 日 | 原版结构分析、Javadoc、行为基线、分派重构 | 先保留 14 项原版测试，再加入 7 项分派测试，确认原有移动行为不变 |
| 12 月 15 日 | 查看、回退、传送、负重及饼干 | 每次只扩充一组规则，累计通过 53 项测试 |
| 12 月 17 日 | JSON 地图与校验 | 出口和物品使用稳定编号，为保存游戏进度提供依据 |
| 12 月 22 日 | SQLite、手册与操作说明 | 增加跨进程恢复和桌面验证，单机版累计 81 项通过 |
| 12 月 27 日 | 个人仓库合并检查、重新克隆、复验与报告核对 | 按最终单机范围整理需求、版本、测试和缺陷记录 |

[开发计划](docs/process/development-plan.md)中曾安排联机，另有玩法候选。单机版已有完整的探索、物品操作和存读档路径。联机还需要验证玩家身份、并发转移和断线恢复，因此在收尾时取消，相关任务按不计划实施关闭。原预算包含联机工作，合计 48–65 小时。未持续记录个人净工时，无法计算实际用时偏差。[时间记录](docs/process/time-log.md)只比较有依据的计划节点和实际交付日期。

### 13.2 版本和任务管理

从原版分析到图形操作说明，个人仓库保留了 [13 次分步提交](docs/process/development-log.md)。早期进度依据提交整理，12 月 22 日起用 Issue 与里程碑归类。收尾时将构建配置与文档分到独立分支，检查差异、执行测试，再合并到个人仓库的 `master`。[构建变更 #14](https://github.com/muxiaozd/world-of-zuul-1-template/pull/14)将测试、覆盖率、静态检查和 Javadoc 纳入自动验证。可通过[版本索引](CHANGELOG.md)追踪实现，通过[任务索引](docs/process/board.md)核对验收条件。

### 13.3 缺陷记录与复查

第 10 节的版本截断问题记录为 [D01](docs/process/defect-log.md)。故障在存档功能提交前发现，修正和回归用例一起提交。复查时既要得到错误提示，也要确认角色位置、物品提示和可回退路径均未改变。批量丢弃冲突、人工中止写入等属于预防性测试，未计入历史故障数。

## 14. 总结与局限

命令重构的效果可以用 `back` 检验。控制台输入和手册按钮进入同一个处理方法，由 Player 决定历史栈能否弹出。传送只记录真实出发点，读档又能恢复这条路径。这样，探索、随机移动和持久化都遵守「回到上一次出发的位置」这一规则。

地图连接和物品可通过 JSON 修改，新增地标仍需为手册补充插图、坐标和图注。测试也保留了明确边界，桌面弹窗依靠独立验证，未检查多用户并发。过程方面，最需要改进的是从任务开始就同步记录实际耗时和中断，便于在[阶段复盘](docs/process/retrospective.md)中判断估算偏差。

## 参考材料

- 课程附件《软件工程实践课程说明》《c7-样例工程结构基本说明》。
- 个人 Fork 中的[原版工程与任务说明](https://github.com/muxiaozd/world-of-zuul-1-template/tree/9c68839)。
- [项目构建配置](pom.xml)、[Java CI 工作流](.github/workflows/linter.yml)及[验收记录](docs/testing/test-report.md)。
