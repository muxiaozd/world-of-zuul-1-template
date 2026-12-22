package cn.edu.whut.sept.zuul;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Random;

/**
 * 本地游戏服务，每个实例拥有独立的世界、当前位置和命令注册表。
 */
public class LocalGameService implements GameService
{
    /** 存档与详细显示命令的帮助提示。 */
    private static final String SAVE_USAGE_HINT =
            "Save commands: save [slot] (default slot: default), load [slot], saves.\n"
            + "Detail command: detail [on|off] (no argument shows the current setting).\n"
            + "Slot names: [a-zA-Z0-9_-]{1,32}.";

    /** 本实例使用的世界数据。 */
    private World world;
    /** 本实例使用的命令注册表。 */
    private final CommandWords commands;
    /** 将单行文本解析为命令的解析器。 */
    private final Parser parser;
    /** 本局唯一的玩家，保存姓名、当前位置和访问历史。 */
    private Player player;
    /** 绑定到当前玩家的物品命令处理器，读档成功后随玩家一起替换。 */
    private ItemCommands itemCommands;
    /** 当前实例使用的存档存储，构造时不创建数据库。 */
    private final SaveStore saveStore;
    /** 驱动传送落点选择的随机源，读档重建世界时继续使用。 */
    private final Random portalRandom;
    /** 是否在 go 和 back 后自动显示物品详情。 */
    private boolean detailOn;
    /** 随每个存档保留的阅读偏好。 */
    private boolean largePrint;

    /** @return 是否显示大号正文 */
    boolean isLargePrint()
    {
        return largePrint;
    }

    /** @param enabled 是否使用大号正文 */
    void setLargePrint(boolean enabled)
    {
        largePrint = enabled;
    }

    /**
     * 复制当前局的可见信息，供手册刷新时使用。
     *
     * @return 与可变游戏对象分离的页面数据
     */
    JournalPage page()
    {
        return new JournalPage(world, player, detailOn);
    }

    /**
     * 列出存档供图形界面选择。
     *
     * @return 已排序的存档名
     * @throws SaveStore.SaveException 读取数据库失败
     */
    List<String> slots() throws SaveStore.SaveException
    {
        return saveStore.listSlots();
    }

    /** 创建拥有独立世界、当前位置和命令注册表的本地游戏服务，使用默认随机源。 */
    public LocalGameService()
    {
        this(new Random(), new Random());
    }

    /**
     * 创建使用指定随机源的本地游戏服务。
     *
     * @param portalRandom 用于传送落点选择的非空随机源
     * @throws IllegalArgumentException 随机源为空或世界配置不合法时抛出
     */
    public LocalGameService(Random portalRandom)
    {
        this(portalRandom, new Random());
    }

    /**
     * 创建分别使用指定传送随机源和饼干随机源的本地游戏服务。
     *
     * @param portalRandom 用于传送落点选择的非空随机源
     * @param cookieRandom 用于魔法饼干初始位置选择的非空随机源
     * @throws IllegalArgumentException 任一随机源为空或世界配置不合法时抛出
     */
    public LocalGameService(Random portalRandom, Random cookieRandom)
    {
        this(portalRandom, cookieRandom, defaultDatabasePath());
    }

    /**
     * 创建使用指定随机源和注入存档路径的本地游戏服务。
     *
     * @param savePath 非空的存档数据库路径，构造时不创建文件
     * @throws IllegalArgumentException 存档路径为空或世界配置不合法时抛出
     */
    public LocalGameService(Path savePath)
    {
        this(new Random(), new Random(), savePath);
    }

    /**
     * 创建分别使用指定随机源和注入存档路径的本地游戏服务。
     *
     * @param portalRandom 用于传送落点选择的非空随机源
     * @param cookieRandom 用于魔法饼干初始位置选择的非空随机源
     * @param savePath 非空的存档数据库路径，构造时不创建文件
     * @throws IllegalArgumentException 任一随机源或存档路径为空、世界配置不合法时抛出
     */
    public LocalGameService(Random portalRandom, Random cookieRandom, Path savePath)
    {
        this(portalRandom, cookieRandom, new SaveStore(savePath));
    }

    /**
     * 创建使用指定随机源和存档存储的本地游戏服务。
     *
     * @param portalRandom 用于传送落点选择的非空随机源
     * @param cookieRandom 用于魔法饼干初始位置选择的非空随机源
     * @param saveStore 非空的存档存储
     * @throws IllegalArgumentException 任一参数为空或世界配置不合法时抛出
     */
    private LocalGameService(Random portalRandom, Random cookieRandom, SaveStore saveStore)
    {
        if (portalRandom == null) {
            throw new IllegalArgumentException("portalRandom must not be null");
        }
        if (cookieRandom == null) {
            throw new IllegalArgumentException("cookieRandom must not be null");
        }
        if (saveStore == null) {
            throw new IllegalArgumentException("saveStore must not be null");
        }
        this.portalRandom = portalRandom;
        this.saveStore = saveStore;
        detailOn = false;
        world = WorldLoader.load(portalRandom, cookieRandom);
        commands = new CommandWords();
        parser = new Parser(commands);
        player = new Player("Player", world.getStartRoom());
        itemCommands = new ItemCommands(player);
        commands.register("go", this::handleGo);
        commands.register("quit", this::handleQuit);
        commands.register("help", this::handleHelp);
        commands.register("back", this::handleBack);
        commands.register("look", this::handleLook);
        commands.register("take", command -> itemCommands.take(command));
        commands.register("drop", command -> itemCommands.drop(command));
        commands.register("items", command -> itemCommands.items(command));
        commands.register("eat", command -> itemCommands.eat(command));
        commands.register("save", this::handleSave);
        commands.register("load", this::handleLoad);
        commands.register("saves", this::handleSaves);
        commands.register("detail", this::handleDetail);
    }

    /**
     * 解析默认存档路径：优先使用 {@code -Dzuul.db=路径}，否则使用当前目录下的 zuul.db。
     *
     * @return 存档数据库路径，不创建任何文件
     */
    private static Path defaultDatabasePath()
    {
        String configured = System.getProperty("zuul.db");
        if (configured != null && !configured.trim().isEmpty()) {
            return Paths.get(configured);
        }
        return Paths.get("zuul.db");
    }

    /**
     * 获取本实例持有的世界数据，供包内存档逻辑读取和恢复地图状态。
     *
     * @return 当前世界实例
     */
    World getWorld()
    {
        return world;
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
     * 处理 {@code go} 命令，沿指定方向移动；进入传送房间时立即随机传送到候选房间，
     * 只记录一次移动并在结果中包含传送提示。未给出方向或出口不存在时保留当前位置。
     *
     * @param command 第二个词表示方向的移动命令
     * @return 移动后的位置描述、开启详细显示时附物品详情、带传送提示的落点描述或错误提示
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

        // 先解析实际落点，使传送房间本身不进入当前位置和历史。
        Room arrival = nextRoom.resolveArrival();
        boolean teleported = arrival != nextRoom;
        player.moveTo(arrival);
        String prefix = teleported
                ? "You are teleported by a mysterious portal!\n"
                : "";
        return new CommandResult(prefix + currentRoomDescription(), false);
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
     * @return 回退后的房间描述（开启详细显示时附物品详情）、无历史提示或参数错误提示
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
        return new CommandResult(currentRoomDescription(), false);
    }

    /**
     * 生成当前房间描述，开启详细显示时包含物品明细，否则只含位置与出口。
     *
     * @return 当前房间的描述文本
     */
    private String currentRoomDescription()
    {
        if (detailOn) {
            return player.getCurrentRoom().getLongDescriptionWithItems();
        }
        return player.getCurrentRoom().getLongDescription();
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
                + commands.describeCommands()
                + "\n\n"
                + ItemCommands.usageHint()
                + "\n"
                + SAVE_USAGE_HINT;
        return new CommandResult(message, false);
    }

    /**
     * 处理 {@code save [slot]} 命令，把当前进度写入指定槽或默认槽，拒绝额外词。
     *
     * @param command 可选第二个词为槽名的保存命令，第三词及以后视为参数错误
     * @return 保存成功提示、槽名错误提示、额外参数提示或写入失败提示
     */
    CommandResult handleSave(Command command)
    {
        if (command.hasThirdWord()) {
            return new CommandResult("Save takes at most one slot name.", false);
        }
        String slot = requestedSlot(command);
        if (!SaveStore.isValidSlot(slot)) {
            return invalidSlotResult(slot);
        }
        String progressJson;
        try {
            progressJson = GameSnapshot.toJson(world, player, largePrint);
        } catch (IllegalArgumentException exception) {
            return new CommandResult("Cannot save game to slot '" + slot + "': "
                    + exception.getMessage(), false);
        }
        try {
            saveStore.save(slot, world.getVersion(), detailOn, progressJson);
        } catch (SaveStore.SaveException exception) {
            return new CommandResult("Cannot save game to slot '" + slot + "': "
                    + exception.getMessage(), false);
        }
        return CommandResult.progress("Game saved to slot '" + slot + "'.");
    }

    /**
     * 处理 {@code load [slot]} 命令，校验并重建独立世界与玩家后替换当前会话；
     * 拒绝额外词，缺档、损坏、版本不符或校验失败时保持当前进度和详细显示设置不变。
     *
     * @param command 可选第二个词为槽名的读档命令，第三词及以后视为参数错误
     * @return 读取成功提示、缺档提示、槽名错误提示、额外参数提示或校验失败提示
     */
    CommandResult handleLoad(Command command)
    {
        if (command.hasThirdWord()) {
            return new CommandResult("Load takes at most one slot name.", false);
        }
        String slot = requestedSlot(command);
        if (!SaveStore.isValidSlot(slot)) {
            return invalidSlotResult(slot);
        }
        try {
            SaveStore.SaveRecord record = saveStore.load(slot);
            if (record == null) {
                return new CommandResult("No save found in slot '" + slot + "'.", false);
            }
            if (record.getFormatVersion() != SaveStore.FORMAT_VERSION) {
                return new CommandResult("Cannot load slot '" + slot
                        + "': save format version mismatch (expected "
                        + SaveStore.FORMAT_VERSION + ", found "
                        + record.getFormatVersion() + ").", false);
            }
            World restoredWorld = WorldLoader.loadEmpty(portalRandom);
            if (!restoredWorld.getVersion().equals(record.getMapVersion())) {
                return new CommandResult("Cannot load slot '" + slot
                        + "': map version mismatch (expected "
                        + restoredWorld.getVersion() + ", found "
                        + record.getMapVersion() + ").", false);
            }
            GameSnapshot snapshot = GameSnapshot.fromJson(record.getProgressJson());
            Player restoredPlayer = snapshot.restoreInto(restoredWorld);
            world = restoredWorld;
            player = restoredPlayer;
            itemCommands = new ItemCommands(restoredPlayer);
            detailOn = record.isDetailOn();
            largePrint = snapshot.largePrint;
            return CommandResult.progress("Game loaded from slot '" + slot + "'.");
        } catch (SaveStore.SaveException exception) {
            return new CommandResult("Cannot load slot '" + slot + "': "
                    + exception.getMessage(), false);
        } catch (IllegalArgumentException exception) {
            return new CommandResult("Cannot load slot '" + slot
                    + "': corrupt save data: " + exception.getMessage(), false);
        } catch (RuntimeException exception) {
            return new CommandResult("Cannot load slot '" + slot
                    + "': corrupt save data.", false);
        }
    }

    /**
     * 处理无参 {@code saves} 命令，列出全部已保存槽名且不创建数据库。
     *
     * @param command 列表命令，附带参数时拒绝执行
     * @return 槽名列表、无存档提示、参数错误提示或读取失败提示
     */
    CommandResult handleSaves(Command command)
    {
        if (command.hasSecondWord()) {
            return new CommandResult("Saves takes no arguments.", false);
        }
        try {
            List<String> slots = saveStore.listSlots();
            if (slots.isEmpty()) {
                return new CommandResult("No saved games.", false);
            }
            return new CommandResult("Saved slots: " + String.join(", ", slots), false);
        } catch (SaveStore.SaveException exception) {
            return new CommandResult("Cannot list saved games: "
                    + exception.getMessage(), false);
        }
    }

    /**
     * 处理 {@code detail [on|off]} 命令：缺参显示当前设置，带参切换详细显示开关，
     * 拒绝第二词之后的额外词。
     *
     * @param command 无参或第二个词为 on、off 的详细显示命令，第三词及以后视为参数错误
     * @return 当前设置提示、切换成功提示或用法错误提示
     */
    CommandResult handleDetail(Command command)
    {
        if (!command.hasSecondWord()) {
            return new CommandResult("Item detail mode is currently "
                    + (detailOn ? "on." : "off."), false);
        }
        if (command.hasThirdWord()) {
            return new CommandResult("Detail what? Usage: detail on|off", false);
        }
        String option = command.getSecondWord();
        if ("on".equals(option)) {
            detailOn = true;
            return new CommandResult("Item detail mode is on.", false);
        }
        if ("off".equals(option)) {
            detailOn = false;
            return new CommandResult("Item detail mode is off.", false);
        }
        return new CommandResult("Detail what? Usage: detail on|off", false);
    }

    /**
     * 解析命令参数中的槽名，缺省时返回默认槽。
     *
     * @param command 保存或读取命令
     * @return 显式槽名或 {@link SaveStore#DEFAULT_SLOT}
     */
    private static String requestedSlot(Command command)
    {
        if (command.hasSecondWord()) {
            return command.getSecondWord();
        }
        return SaveStore.DEFAULT_SLOT;
    }

    /**
     * 生成槽名不合法时的统一反馈。
     *
     * @param slot 不合法的槽名
     * @return 槽名规则提示
     */
    private static CommandResult invalidSlotResult(String slot)
    {
        return new CommandResult("Invalid slot name '" + slot
                + "'. Use 1-32 characters from [a-zA-Z0-9_-].", false);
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
