# World of Zuul 软件工程实践一

**校园探险的命令重构与单机扩充**　[个人仓库](https://github.com/muxiaozd/world-of-zuul-1-template) · [运行说明](README.md#本地构建与测试) · [需求追踪](docs/design/requirements.md)

## 项目概述

在校门口输入 `go south`，玩家就到了实验室。原版游戏只要把当前位置改成实验室就能完成这一步。加上 `back` 以后，程序还得记住玩家是从校门来的。再加上存档，退出游戏后重新读档，这条来路也得保留下来。

现在由 `Player` 保存位置和行走历史。无论在控制台输入 `back`，还是在图形手册上点击「原路返回」，程序都从这一份历史记录里取出上一个房间。

按课程模板的编号，本次完成了 F1–F5、F7 和 F8 七项扩充。单步回退和连续回退分别对应 F2、F3，共用一条 `back` 命令。F6 多人联机已取消。文中各阶段的测试数是当时的累计值，最终 81 项测试全部通过。

| 内容 | 对应章节 |
| --- | --- |
| 样例工程 | 第 1–2 节，原版类图、地图和运行记录 |
| 命令重构 | 第 3–4 节，原有问题、分派过程和注册测试 |
| 功能实现 | 第 5–8 节，物品、回退、传送与负重。第 9–11 节，地图配置、存档与图形界面 |
| 测试和开发过程 | 第 12–14 节，测试结果、开发计划与总结。各阶段的提交和任务见[任务索引](docs/process/board.md) |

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

这次运行走遍了地图上的八个有向出口。`HashMap` 不保证遍历顺序，同一间教室的出口也可能换个顺序显示。因此，测试逐一检查每个方向通向哪个房间。

## 3. 原版设计分析

| 原版做法 | 扩充时遇到的问题 | 调整 |
| --- | --- | --- |
| Parser 从控制台取输入，Game 在循环中处理并输出 | 重放一个动作需要准备输入流，图形操作也需要同一套规则 | Game 处理控制台，Parser 解析一行，LocalGameService 执行动作 |
| Game 只持有当前房间 | 同一地点可能由不同路径抵达，检查出口无法还原来路 | Player 保存实际经过的路径，成功移动才压栈 |
| Room 可动态设置出口，具体连接由 Game.createRooms 写入 | 变更地图要改 Java，错误连接在游玩时才容易发现 | WorldLoader 读取配置，建图时检查目标和可达性 |
| 命令名与执行分支分别维护 | 新名称可能出现在帮助中却无法执行 | 将命令名和处理方法成对注册 |

以 `look` 为例。如果只把它加进 `CommandWords.validCommands`，输入 `help` 就能看见它，解析器也能认出它。但输入 `look` 后，`Game.processCommand()` 里找不到对应的分支，玩家仍然看不到房间里的物品。

这个例子给出了检验重构效果的办法。添加一条新命令时，只登记一次名称和处理方法，再依次检查帮助列表和执行结果。两种界面调用这些方法的过程见[模块关系与操作流程](docs/design/architecture.md)。

## 4. 命令分派重构

### 4.1 行为基线

在修改命令处理前，先用 14 项 JUnit 测试记录原版行为（提交 [c9db1b9](https://github.com/muxiaozd/world-of-zuul-1-template/commit/c9db1b9)）。其中 4 项检查命令词和参数，2 项检查单向出口与覆盖，8 项通过控制台脚本检查帮助、地图、错误输入和退出。原版的八个有向出口由同一项测试逐条验证。

### 4.2 处理一行输入的过程

现在每局游戏都有一张 `CommandWords` 注册表。以移动为例，`LocalGameService` 通过 `commands.register("go", this::handleGo)` 绑定命令和方法。`Parser` 用表里的名称识别输入，`help` 列出这些名称，执行时再用命令名查找对应的方法。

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

控制台的 `Game` 通过 `GameService` 提交输入、读取位置。`LocalGameService` 执行命令后返回 `CommandResult`，其中包含显示文本和退出标志。后来接入图形手册时，又加了一个标志来说明存档或读档是否成功。这样，窗口可以直接判断何时刷新页面，测试也能直接检查返回值。

### 4.3 用临时命令检验注册过程

[CommandDispatchTest](test/cn/edu/whut/sept/zuul/CommandDispatchTest.java) 在测试用的游戏实例里注册了一条 `dance` 命令。输入 `help`，列表里出现了 `dance`。再输入 `dance wildly`，返回 `You dance wildly`，游戏继续运行。这说明新命令已经接收了第二个词，整个过程只调用了一次注册方法。

其余用例检查了重复注册、多余空白、不同游戏实例的位置、无效方向、退出条件和输入流结束。重构后的 21 项测试全部通过。用同一组输入分别运行原版和重构版，两次得到的 28 行输出逐行一致。

## 5. 房间物品与路径回退

### 5.1 房间里有什么

输入 `look` 可以查看当前房间里每件物品的描述和重量。默认情况下，移动后只显示位置和出口。想在抵达时直接看到物品，可以输入 `detail on`。

`Item` 保存物品的标识、描述和重量，重量必须是正整数。`Room` 按物品放入的顺序列出清单，拒绝重复标识。外部只能读取清单，增删物品要调用房间提供的方法。

### 5.2 如何沿原路返回

玩家从校门经过实验室到达办公室，第一次输入 `back` 应当回到实验室，第二次应当回到校门。如果回退时也把办公室记入历史，第二次就会走回办公室。

因此，`Player` 只在成功移动时把出发房间压入栈。执行 `back` 时直接弹出栈顶，更新当前位置。下面这条路线还穿插了一次查看和一次失败的移动，两次操作都没有改变栈里的内容。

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

加上 `look` 和 `back` 时，命令分派部分只需在 `LocalGameService` 中注册两个处理方法。控制台、解析器和注册表都沿用了重构后的代码。

这一阶段增加了 13 项探索测试，除了表中的路线，还检查了空房间、物品重量、错误参数、改道、重访和不同玩家的历史记录。运行 `clean package` 后，34 项测试全部通过。用打包后的 JAR 重走上表路线，连续回退的结果也与表中一致。

## 6. 随机传送

从阶梯教室向北走会进入传送室。原有的八个出口保持不变。普通房间的 `resolveArrival()` 返回房间本身，`PortalRoom` 则从校门、酒吧、实验室和办公室中随机选择一处。落点排除了教室和传送室，玩家不会回到入口或连续触发传送。

这里容易出错的是回退。要是先将玩家移到传送室，再移到随机落点，栈顶就会留下一个无法停留的房间。程序先选好落点，再调用一次 `Player.moveTo()`，这样栈顶保存的始终是教室。

用打包后的程序连续试了两次，先后落在办公室和实验室，两次输入 `back` 都回到了阶梯教室。为了让另外两个落点也能稳定复现，4 项传送测试指定了随机数序列，还检查了重复进入、普通移动是否消耗随机数，以及外部修改候选集合的影响。至此，38 项测试全部通过。

## 7. 拾取、丢弃与负重

`Player` 的背包由 `Inventory` 管理。拾取一本书时，程序按标识从房间取出书对应的 `Item`，再把同一个对象放进背包。计算负重时用 `long` 累加背包中所有物品的重量，拾取前再比较新物品的重量和剩余容量。这样，`take`、`drop` 和 `eat` 就不用各自更新总重。

### 批量放下物品时的冲突

测试特意构造了一处冲突。背包里有书和电脑，地上也有一件标识为 `laptop` 的物品。如果 `drop all` 逐件检查、逐件放下，处理到电脑时才会发现冲突，书却已经在地上了。

`ItemCommands` 先检查背包里的全部标识，确认没有冲突后才开始转移。在这个用例中，命令失败后书和电脑都还在背包里。

### 实际路线

| 操作 | 背包重量 | 关键结果 |
| --- | --- | --- |
| 实验室拾取书和电脑 | 5 / 5 | 刚好满载，两个物品都能带走 |
| 办公室拾取钥匙 | 5 / 5 | 超重，钥匙仍在办公室 |
| 放下书，再拿钥匙 | 4 / 5 | 书留在办公室 |
| 两次 back，再 drop all | 0 / 5 | 电脑与钥匙在校门口 |
| 再次走到办公室并 look | 0 / 5 | 书仍在办公室，钥匙未重新出现 |

`ItemCommands` 中的物品命令都注册在 `CommandWords` 里。新增的 8 项测试包括满载、超重、批量冲突、无效输入、历史记录和大重量求和。46 项测试全部通过，上表记录了用 JAR 实际走过的路线。

## 8. 魔法饼干与负重上限

每局只有一块魔法饼干，随机出现在阶梯教室、酒吧、实验室或办公室。饼干和传送各用一个随机数生成器。这样，即使改变饼干的生成位置，原有传送测试里的落点顺序也不会变。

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

新增 7 项饼干测试后，53 项测试全部通过。另用 JAR 启动了 12 局，每局都把四个候选房间走一遍。每局只能拾取一块饼干，第二次输入 `eat cookie` 时负重上限仍为 7。吃完饼干后，书、电脑和钥匙可以同时装进背包，总重为 6。回到校门执行 `drop all` 后，地面物品总重为 6，背包重量归零。

吃过的饼干在读档后是否会重新出现，是第 10 节存档测试检查的问题之一。

## 9. 将地图和物品移到 JSON

加入魔法饼干后，`createRooms()` 既要建房间、连出口，又要分配物品、选择饼干的位置。哪怕只是把钥匙从办公室移到实验室，也得改 Java 代码。

现在只需在 [resources/world.json](resources/world.json) 中调整物品所属的房间，再重新打包。`WorldLoader` 负责读入和校验配置，`World` 保存本局的房间与物品定义，玩家的操作仍由 `LocalGameService` 处理。

### 从配置到一局游戏

1. 用 UTF-8 读取 JAR 中的配置，按稳定的房间编号建立索引。说明文字只用于展示。
2. 校验起点、出口目标、物品标识和随机候选。沿普通出口和传送落点遍历地图，拒绝从起点不可达的房间。
3. 建立普通房间，再把传送室的落点编号解析为房间引用，最后连接单向出口。新游戏按配置放置物品，独立抽取一次饼干位置。
4. 恢复存档时可以只创建地图结构，随后按记录分配物品，避免重新生成一份初始物资。

### 配置改动的验证

测试在内存中修改 JSON，再读回地图，检查房间描述、出口、物品和传送落点。传送室有几条特殊限制。玩家不能停留在里面，因此它不能作为起点，也不能存放道具或设置普通出口。对应的错误配置都应在建图时被拒绝。

增加 15 项地图测试后，68 项测试全部通过。把 JAR 移到工程目录外运行，仍能加载地图、进入传送室并回退到教室。

## 10. 用 SQLite 保存单机进度与设置

### 每个存档保存什么

SQLite 的 `saves` 表以槽名为主键。每行记录一个玩家和他所在的世界。房间和物品都用编号保存，所以修改房间描述不会影响读档。存档会记住饼干放在哪个房间、玩家上次传送到了哪里。下次进入传送室时，程序仍会重新抽取落点。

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

保存时，程序用一条带参数的 SQL 语句插入或更新整局进度。为了检验覆盖失败会不会损坏旧档，测试用 SQLite 触发器中止了一次更新，再新建游戏实例读取原来的槽。旧档仍能正常读出。

读档时，程序先检查版本和设置，再在一份临时地图里恢复物品和玩家。历史栈从最近的出发点开始还原，途中经过同一个房间几次，就保留几条记录。只有房间、物品、负重和饼干状态全部通过校验，程序才会换掉当前局，并把物品命令重新绑定到读档后的玩家。

测试时曾把格式版本改成 `4294967297`。这个存档本应被拒绝，程序却成功读了进去。原因是 JDBC 的 `getInt` 将它截断成了 `1`，刚好等于当前支持的版本号。改用长整数读取并检查范围后，这个值会被拒绝，玩家仍能在原房间继续操作和回退。

### 验证结果

7 项存档测试加入后，`clean package` 的 75 项测试和 Javadoc 检查均通过。

为了确认进度确实写进了数据库，另在工程目录外先后启动了 9 个独立的 Java 进程，让它们共用一个临时目录。

- 未存档时只移动和查看房间，目录中没有生成数据库。
- 吃掉饼干，带着书、电脑和钥匙存档。重启后背包总重为 6，上限为 7。在办公室放下钥匙，连续两次回退至校门。再次进入办公室时能看到钥匙。
- 读取另一份初始存档，背包为空，上限为 5。输入多余参数时不会误覆盖原档。省略槽名保存，退出再读档后仍在阶梯教室。
- 逐次修改临时库中的版本和设置字段，三次异常读档均被拒绝。玩家仍在酒吧，详细显示保持关闭，回退可以到达校门。

## 11. 单机图形界面

### 从点击地图到执行命令

图形版通过 `--gui` 启动，原有命令行入口仍可用。手册左页给出当前位置、场景图、文字描述和方向按钮。右页的地图和清单随玩家操作更新。游戏开始时就能移动，也可以直接读档。

![实验室中的物品与负重](docs/handbook-lab.png)

从校门点击地图上的计算实验室，手册会查到通往实验室的方向是 `south`，再把 `go south` 交给 `LocalGameService`。这和在控制台输入命令走的是同一条路径。绘制地图时只读取出口信息，所以重绘传送室不会意外抽取一次落点。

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

- `JournalPage` 按房间编号记录出口，并复制地面物品、背包、负重和回退信息。读档后重新生成页面，旧背包的内容就不会留在屏幕上。
- 书页等比缩放。绘图和按钮布局使用同一套坐标，窗口大小改变后，点击位置仍能对准图上的地标。按钮通过 Swing 的焦点和动作监听器响应键盘操作。
- `SwingWorker` 在后台读写 SQLite，等待期间暂停其他操作。任务结束后，界面在事件分派线程上刷新，并根据 `CommandResult` 的标志判断读写是否成功。覆盖旧档和放弃未保存的进度都需要玩家确认。
- 进度 JSON 新增可选布尔字段 `largePrint`。旧存档中没有这一字段时使用标准字号。图形版的移动提示与命令行的 `detail` 共用同一个设置。

### 验证记录

[页面测试](test/cn/edu/whut/sept/zuul/JournalPageTest.java)覆盖地标、回退、只读数据隔离和读档刷新。[控件测试](test/cn/edu/whut/sept/zuul/AdventureBookTest.java)在 Swing 事件分派线程触发真实按钮，检查传送与回退、超重拒绝、食用饼干、批量放下、字号兼容，并在 880、1280 和 1600 三种宽度检查组件边界和点击位置。

在 Windows 上用 JDK 13.0.1 构建，81 项测试和 Javadoc 检查均通过。弹窗操作另用打包后的程序和临时数据库验证。

| 操作 | 实际结果 |
| --- | --- |
| 空库读档、输入非法槽名 | 显示说明，仍可返回或更正名称 |
| 保存后放下物品，取消覆盖，再取消读档 | 当前局保持放下后的状态 |
| 确认读档，打开背包 | 电脑和钥匙恢复，回退可返回实验室和校门 |
| 从教室进入传送室后回退 | 返回教室，仍可再次进入传送室 |
| 取消退出，再确认新旅程 | 取消后可继续操作，开启新旅程后回到校门 |

命令行和手册可以先后读取同一个槽。游戏只支持单人游玩。

## 12. 软件测试与质量分析

### 12.1 检查方法

回归测试沿用原版的移动路线。以阶梯教室为例，原先只有西出口，加入传送室后还应有北出口。比较输出时要允许这处变化，也要防止原来的西出口被误删。传送测试则直接指定随机数序列，让四个落点都能复现。存档测试除了检查提示文字，还要核对失败后玩家的位置、设置和回退路径。

2026 年 12 月 27 日从[个人仓库的 bd16188](https://github.com/muxiaozd/world-of-zuul-1-template/commit/bd16188) 重新克隆，使用 JDK 13.0.1 和 Maven Wrapper 3.9.9 执行 `clean verify`。补齐测试注释后再次运行。两次结果一致。[自动构建](https://github.com/muxiaozd/world-of-zuul-1-template/actions/runs/51989018984)另在 Ubuntu 和 JDK 17 上验证。

| 检查项 | 结果 | 说明 |
| --- | --- | --- |
| JUnit | 12 个测试类，81 项通过 | 失败、错误、跳过均为 0，包含数据库和 Swing 控件测试 |
| JaCoCo 行覆盖 | 1,375 / 1,743，78.89% | 主源码全量统计，包含手册界面 |
| JaCoCo 分支覆盖 | 642 / 932，68.88% | 未覆盖的条件路径仍需单独分析 |
| Checkstyle | 39 个 Java 文件，0 项违规 | 27 份主源码与 12 份测试，限于[六条已启用规则](config/checkstyle.xml) |
| Javadoc | 文档检查通过 | 包含非公开成员，本地同时检查了测试源码 |

### 12.2 未覆盖的代码集中在哪里

在 368 行未覆盖的代码中，`JournalMenu.java` 占 130 行，`AdventureBook.java` 占 99 行。无头测试可以触发手册按钮，但取消覆盖存档、确认退出等操作需要打开窗口才能完整检查。第 11 节的桌面测试另起了进程，JaCoCo 没有采集到这些操作。

如果把「是否放弃当前进度」的判断从对话框里提取出来，就可以直接测试玩家取消读档后能否继续当前局。窗口测试再检查确认框的显示和按钮响应。

[测试计划](docs/testing/test-plan.md)列出了复验命令和预期结果。[测试报告](docs/testing/test-report.md)按测试类列出用例数，并附有覆盖率明细和独立运行记录。

## 13. 个人软件过程与项目管理

### 13.1 计划和实际进度

| 日期 | 主要工作 | 结果 |
| --- | --- | --- |
| 12 月 14–15 日 | 原版结构分析、Javadoc、行为基线、分派重构 | 先保留 14 项原版测试，再加入 7 项分派测试，确认原有移动行为不变 |
| 12 月 15 日 | 查看、回退、传送、负重及饼干 | 每次只扩充一组规则，累计通过 53 项测试 |
| 12 月 17 日 | JSON 地图与校验 | 出口和物品使用稳定编号，为保存游戏进度提供依据 |
| 12 月 22 日 | SQLite、手册与操作说明 | 增加跨进程恢复和桌面验证，单机版累计 81 项通过 |
| 12 月 27 日 | 合并构建配置，重新克隆仓库，复测并整理报告 | 核对单机版的功能、版本、测试结果和缺陷记录 |

按[开发计划](docs/process/development-plan.md)，数据库原定 12 月 21 日完成，实际在 22 日提交。手册原定 24 日接入联机版，22 日完成的是单机界面。联机还涉及身份识别、多人同时拾取物品和断线恢复，后来取消了这一部分，因此不能把界面提交早了两天算成整项任务提前完成。

原预算为 48–65 小时，包含联机工作。早期没有逐项记录实际用时，无法算出工时偏差。[时间记录](docs/process/time-log.md)列出了原排期和各项功能首次提交的日期。

### 13.2 版本和任务管理

从分析原版到补齐图形操作说明，仓库共有 [13 次分步提交](docs/process/development-log.md)。12 月 22 日开始用 GitHub Issue 和里程碑管理任务，此前的开发记录根据提交历史整理。

收尾时，构建配置和文档分别在两个分支上修改。先合入[构建变更 #14](https://github.com/muxiaozd/world-of-zuul-1-template/pull/14)，让 GitHub Actions 自动运行测试、统计覆盖率并检查代码规范和 Javadoc，再用这套检查验证报告和测试注释所在的分支。各次变更见[版本记录](CHANGELOG.md)，验收条件见[任务索引](docs/process/board.md)。

### 13.3 缺陷记录与复查

第 10 节的版本截断问题在提交存档功能前就已发现，修正和回归用例放在同一笔提交中。[缺陷记录 D01](docs/process/defect-log.md)保留了复现步骤。批量丢弃冲突和写入中断是测试时主动构造的情况，单独列在预防性检查中。

## 14. 总结与局限

回退看起来只是一条命令，实际牵涉到移动、传送和存档。最初要解决的是能不能连续回到校门。加入传送室后，还要保证回退时不会再次触发传送。支持读档以后，连重复经过同一房间的顺序也要保留。把历史栈放在 `Player` 里，控制台和手册就能共用这些规则。

地图配置也有局限。修改现有房间的出口或物品只需编辑 JSON，但手册上的六处地标都有固定的位置。新增房间时，仍要为它补上插图、坐标和图注。

[回顾开发过程](docs/process/retrospective.md)时，从提交历史能查到某个功能在哪天完成，却看不出时间花在编码还是排查错误上。今后的时间记录需要跟着任务一起开始，尤其要记下调试和中断的时间。

## 参考材料

- 课程附件《软件工程实践课程说明》《c7-样例工程结构基本说明》。
- 个人 Fork 中的[原版工程与任务说明](https://github.com/muxiaozd/world-of-zuul-1-template/tree/9c68839)。
- [项目构建配置](pom.xml)、[Java CI 工作流](.github/workflows/linter.yml)及[验收记录](docs/testing/test-report.md)。
