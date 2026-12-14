package cn.edu.whut.sept.zuul;

/**
 * 管理校园地图、当前位置和命令循环。调用 {@link #play()} 开始游戏。
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Game
{
    /** 读取本局命令的解析器。 */
    private Parser parser;
    /** 玩家当前所在的房间，初始位置为校门口。 */
    private Room currentRoom;

    /** 建立地图并准备读取控制台输入。 */
    public Game()
    {
        createRooms();
        parser = new Parser();
    }

    /** 建立五个房间，为每条双向通路分别设置去程与回程。 */
    private void createRooms()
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

        currentRoom = outside;
    }

    /** 显示欢迎信息并逐条处理命令，直到玩家单独输入 {@code quit}。 */
    public void play()
    {
        printWelcome();


        boolean finished = false;
        while (! finished) {
            Command command = parser.getCommand();
            finished = processCommand(command);
        }
        System.out.println("Thank you for playing.  Good bye.");
    }

    /** 显示欢迎语、帮助入口和起始位置。 */
    private void printWelcome()
    {
        System.out.println();
        System.out.println("Welcome to the World of Zuul!");
        System.out.println("World of Zuul is a new, incredibly boring adventure game.");
        System.out.println("Type 'help' if you need help.");
        System.out.println();
        System.out.println(currentRoom.getLongDescription());
    }

    /**
     * 分派本轮命令，遇到未知命令时提示玩家并继续。
     *
     * @param command 解析器返回的命令
     * @return 仅当玩家请求退出且未附加参数时返回 {@code true}
     */
    private boolean processCommand(Command command)
    {
        boolean wantToQuit = false;

        if(command.isUnknown()) {
            System.out.println("I don't know what you mean...");
            return false;
        }

        String commandWord = command.getCommandWord();
        if (commandWord.equals("help")) {
            printHelp();
        }
        else if (commandWord.equals("go")) {
            goRoom(command);
        }
        else if (commandWord.equals("quit")) {
            wantToQuit = quit(command);
        }
        return wantToQuit;
    }


    /** 显示游戏提示和解析器支持的命令列表。 */
    private void printHelp()
    {
        System.out.println("You are lost. You are alone. You wander");
        System.out.println("around at the university.");
        System.out.println();
        System.out.println("Your command words are:");
        parser.showCommands();
    }

    /**
     * 尝试沿指定方向移动。未给出方向或出口不存在时保留当前位置。
     *
     * @param command 第二个词表示方向的移动命令
     */
    private void goRoom(Command command)
    {
        if(!command.hasSecondWord()) {
            System.out.println("Go where?");
            return;
        }

        String direction = command.getSecondWord();

        Room nextRoom = currentRoom.getExit(direction);

        if (nextRoom == null) {
            System.out.println("There is no door!");
        }
        else {
            // 只有找到出口后才能更新位置。
            currentRoom = nextRoom;
            System.out.println(currentRoom.getLongDescription());
        }
    }

    /**
     * 检查退出请求。附带参数时打印提示并返回命令循环。
     *
     * @param command 玩家输入的退出命令
     * @return 没有第二个词时返回 {@code true}，否则返回 {@code false}
     */
    private boolean quit(Command command)
    {
        if(command.hasSecondWord()) {
            System.out.println("Quit what?");
            return false;
        }
        else {
            return true;
        }
    }
}