package cn.edu.whut.sept.zuul;

/**
 * 本地游戏服务，每个实例拥有独立的地图和当前位置。
 */
public class LocalGameService implements GameService
{
    /** 本实例使用的命令注册表。 */
    private final CommandWords commands;
    /** 将单行文本解析为命令的解析器。 */
    private final Parser parser;
    /** 本局唯一的玩家，保存姓名、当前位置和访问历史。 */
    private final Player player;

    /** 创建拥有独立地图、当前位置和命令注册表的本地游戏服务。 */
    public LocalGameService()
    {
        commands = new CommandWords();
        parser = new Parser(commands);
        commands.register("go", this::handleGo);
        commands.register("quit", this::handleQuit);
        commands.register("help", this::handleHelp);
        commands.register("back", this::handleBack);
        commands.register("look", this::handleLook);
        player = new Player("Player", createRooms());
    }

    /**
     * 向本实例的命令注册表注册扩展命令。
     *
     * @param name 区分大小写且不含空白的命令词
     * @param handler 命令处理方法
     * @throws IllegalArgumentException 命令词不合法、重复或处理方法为空时抛出
     */
    void registerCommand(String name, CommandWords.CommandHandler handler)
    {
        commands.register(name, handler);
    }

    /**
     * 建立五个房间、设置双向通路和初始物品。
     *
     * @return 作为玩家起点的校门口房间
     */
    private Room createRooms()
    {
        Room outside, theater, pub, lab, office;

        outside = new Room("outside the main entrance of the university");
        theater = new Room("in a lecture theater");
        pub = new Room("in the campus pub");
        lab = new Room("in a computing lab");
        office = new Room("in the computing admin office");

        // 出口是单向的，例如从教室返回校门还需要设置 west。
        outside.setExit("east", theater);
        outside.setExit("south", lab);
        outside.setExit("west", pub);

        theater.setExit("west", outside);

        pub.setExit("east", outside);

        lab.setExit("north", outside);
        lab.setExit("east", office);

        office.setExit("west", lab);

        lab.addItem(new Item("book", "a computing textbook", 2));
        lab.addItem(new Item("laptop", "a portable computer", 3));
        office.addItem(new Item("key", "a small brass key", 1));

        return outside;
    }

    /**
     * 获取本局唯一的玩家。
     *
     * @return 当前玩家对象
     */
    public Player getPlayer()
    {
        return player;
    }

    /**
     * 解析并执行单行文本动作，未知命令提示后继续游戏。
     *
     * @param inputLine 玩家输入的一行文本动作
     * @return 不可变的命令执行结果
     */
    @Override
    public CommandResult execute(String inputLine)
    {
        Command command = parser.parse(inputLine);
        if (command.isUnknown()) {
            return new CommandResult("I don't know what you mean...", false);
        }
        return commands.getHandler(command.getCommandWord()).execute(command);
    }

    /**
     * 获取当前房间的详细描述。
     *
     * @return 当前位置与出口信息
     */
    @Override
    public String getCurrentLocationDescription()
    {
        return player.getCurrentRoom().getLongDescription();
    }

    /**
     * 处理 {@code go} 命令，沿指定方向移动；未给出方向或出口不存在时保留当前位置。
     *
     * @param command 第二个词表示方向的移动命令
     * @return 移动后的位置描述或错误提示
     */
    CommandResult handleGo(Command command)
    {
        if (!command.hasSecondWord()) {
            return new CommandResult("Go where?", false);
        }

        String direction = command.getSecondWord();
        Room nextRoom = player.getCurrentRoom().getExit(direction);

        if (nextRoom == null) {
            return new CommandResult("There is no door!", false);
        }

        // 只有找到出口后才能记录出发点并更新位置。
        player.moveTo(nextRoom);
        return new CommandResult(player.getCurrentRoom().getLongDescription(), false);
    }

    /**
     * 处理无参 {@code look} 命令，列出当前房间信息、出口和全部物品。
     *
     * @param command 查看命令，附带参数时拒绝执行
     * @return 当前房间完整描述，或参数错误提示
     */
    CommandResult handleLook(Command command)
    {
        if (command.hasSecondWord()) {
            return new CommandResult("Look what?", false);
        }
        return new CommandResult(player.getCurrentRoom().getLongDescriptionWithItems(), false);
    }

    /**
     * 处理无参 {@code back} 命令，从历史栈返回上一房间。
     *
     * @param command 回退命令，附带参数时拒绝执行
     * @return 回退后的房间描述、无历史提示或参数错误提示
     */
    CommandResult handleBack(Command command)
    {
        if (command.hasSecondWord()) {
            return new CommandResult("Back what?", false);
        }
        if (!player.hasHistory()) {
            return new CommandResult(
                    "You are at the start. There is nowhere to go back to.", false);
        }
        player.back();
        return new CommandResult(player.getCurrentRoom().getLongDescription(), false);
    }

    /**
     * 处理 {@code help} 命令，返回游戏提示和注册表中的全部命令词。
     *
     * @param command 帮助命令，参数未被使用
     * @return 包含命令列表的帮助信息
     */
    CommandResult handleHelp(Command command)
    {
        String message = "You are lost. You are alone. You wander\n"
                + "around at the university.\n\n"
                + "Your command words are:\n"
                + commands.describeCommands();
        return new CommandResult(message, false);
    }

    /**
     * 处理 {@code quit} 命令，附带参数时提示并继续游戏。
     *
     * @param command 玩家输入的退出命令
     * @return 无参数时退出标记为 {@code true}，否则附带提示且不退出
     */
    CommandResult handleQuit(Command command)
    {
        if (command.hasSecondWord()) {
            return new CommandResult("Quit what?", false);
        }
        return new CommandResult("", true);
    }
}
