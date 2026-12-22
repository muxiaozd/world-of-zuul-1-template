package cn.edu.whut.sept.zuul;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SQLite 存档命令、详细显示设置、跨实例恢复、坏档保护与覆盖原子性测试。
 */
class SaveStoreTest
{
    /** 每个测试使用的独立临时目录。 */
    @TempDir
    Path tempDir;

    /**
     * 验证存档数据库只在保存时创建，未创建前读取返回明确反馈且不写入文件。
     */
    @Test
    @DisplayName("LocalGameService：未保存前不创建数据库，detail 控制 go/back 并保留 look")
    void noDatabaseBeforeSaveAndDetailControlsDescriptions()
    {
        Path database = tempDir.resolve("zuul.db");
        LocalGameService service = newService(database, 0);

        assertFalse(Files.exists(database));
        assertTrue(run(service, "detail").contains("off"));
        assertFalse(run(service, "go east").contains("cookie"));
        assertTrue(run(service, "look").contains("cookie"));
        assertTrue(run(service, "go west").contains("You are outside"));
        assertFalse(run(service, "go south").contains("book"));
        assertTrue(run(service, "look").contains("book"));
        assertTrue(run(service, "go north").contains("You are outside"));
        assertTrue(run(service, "detail on").contains("on"));
        assertTrue(run(service, "detail").contains("on"));
        String detailedLab = run(service, "go south");
        assertTrue(detailedLab.contains("book"));
        assertTrue(detailedLab.contains("a computing textbook"));
        assertTrue(detailedLab.contains("laptop"));
        String detailedBack = run(service, "back");
        assertTrue(detailedBack.contains("There are no items in this room."));
        assertTrue(run(service, "detail maybe").contains("Usage"));
        assertTrue(run(service, "detail off").contains("off"));
        assertFalse(run(service, "go south").contains("book"));

        assertTrue(run(service, "load").contains("No save found"));
        assertTrue(run(service, "saves").contains("No saved games"));
        assertTrue(run(service, "save bad!").contains("Invalid slot"));
        assertTrue(run(service, "save a b").contains("at most one"));
        assertTrue(run(service, "load a b").contains("at most one"));
        assertTrue(run(service, "saves extra").contains("no arguments"));
        assertTrue(run(service, "detail on extra").contains("Usage"));
        assertFalse(Files.exists(database));

        String help = run(service, "help");
        for (String word : new String[] {"save", "load", "saves", "detail"}) {
            assertTrue(help.contains(word), "help should mention " + word);
        }
    }

    /**
     * 验证跨实例读档恢复姓名、位置、历史顺序、背包、物品归属、负重上限和详细设置，
     * 并验证读档后物品命令绑定到新玩家且已食用饼干不会随机再生。
     */
    @Test
    @DisplayName("LocalGameService：跨实例恢复完整进度、饼干状态与物品命令绑定")
    void saveLoadRestoresProgressAcrossInstances()
    {
        Path database = tempDir.resolve("saves.db");
        LocalGameService first = newService(database, 0);
        first.execute("go east");
        assertTrue(run(first, "take cookie").contains("You take cookie"));
        first.execute("go west");
        first.execute("go south");
        assertTrue(run(first, "take book").contains("You take book"));
        Player originalFirstPlayer = first.getPlayer();
        first.execute("detail on");
        assertTrue(run(first, "save alpha").contains("Game saved"));

        assertTrue(run(first, "eat cookie").contains("7"));
        assertTrue(run(first, "take laptop").contains("You take laptop"));
        assertTrue(run(first, "drop book").contains("You drop book"));
        assertTrue(run(first, "save beta").contains("Game saved"));

        LocalGameService second = newService(database, 3);
        Player preLoadPlayer = second.getPlayer();
        second.execute("go west");
        assertTrue(run(second, "load alpha").contains("Game loaded"));
        Player loadedPlayer = second.getPlayer();
        assertNotSame(preLoadPlayer, loadedPlayer);
        assertTrue(preLoadPlayer.getCurrentRoom().getShortDescription().contains("campus pub"));
        assertTrue(preLoadPlayer.getInventory().getItems().isEmpty());

        assertEquals("Player", loadedPlayer.getName());
        assertEquals("lab", second.getWorld().getRoomId(loadedPlayer.getCurrentRoom()));
        List<Room> history = loadedPlayer.getHistory();
        assertEquals(3, history.size());
        assertEquals("outside", second.getWorld().getRoomId(history.get(0)));
        assertEquals("theater", second.getWorld().getRoomId(history.get(1)));
        assertEquals("outside", second.getWorld().getRoomId(history.get(2)));
        assertEquals(5L, loadedPlayer.getInventory().getWeightLimit());
        assertEquals(3L, loadedPlayer.getInventory().getTotalWeight());
        assertEquals(List.of("cookie", "book"),
                List.copyOf(loadedPlayer.getInventory().getItems().keySet()));
        assertNull(second.getWorld().getRoom("lab").getItem("book"));
        assertNotNull(second.getWorld().getRoom("lab").getItem("laptop"));
        assertNotNull(second.getWorld().getRoom("office").getItem("key"));
        assertNull(second.getWorld().getRoom("office").getItem("cookie"));
        assertNull(second.getWorld().getRoom("theater").getItem("cookie"));
        assertTrue(run(second, "detail").contains("on"));
        assertTrue(run(second, "back").contains("There are no items in this room."));
        assertTrue(run(second, "drop book").contains("You drop book"));
        assertNotNull(second.getWorld().getRoom("outside").getItem("book"));
        assertNull(loadedPlayer.getInventory().getItem("book"));
        assertNotNull(originalFirstPlayer.getInventory().getItem("laptop"));
        assertNull(originalFirstPlayer.getInventory().getItem("book"));

        String saves = run(second, "saves");
        assertTrue(saves.contains("alpha"));
        assertTrue(saves.contains("beta"));
        assertTrue(run(second, "load beta").contains("Game loaded"));
        Player betaPlayer = second.getPlayer();
        assertEquals("lab", second.getWorld().getRoomId(betaPlayer.getCurrentRoom()));
        assertEquals(7L, betaPlayer.getInventory().getWeightLimit());
        assertEquals(List.of("laptop"),
                List.copyOf(betaPlayer.getInventory().getItems().keySet()));
        assertNull(second.getWorld().getRoom("lab").getItem("laptop"));
        assertNotNull(second.getWorld().getRoom("lab").getItem("book"));
        assertNull(second.getWorld().getRoom("outside").getItem("book"));
        for (Room room : second.getWorld().getRooms().values()) {
            assertNull(room.getItem("cookie"));
        }

        LocalGameService third = newService(database, 0);
        assertTrue(run(third, "load beta").contains("Game loaded"));
        for (Room room : third.getWorld().getRooms().values()) {
            assertNull(room.getItem("cookie"));
        }
        assertTrue(run(third, "eat cookie").contains("not carrying"));
        assertTrue(run(third, "go east").contains("office"));
        assertTrue(run(third, "take key").contains("You take key"));
        assertEquals(4L, third.getPlayer().getInventory().getTotalWeight());
        assertDoesNotThrow(() -> Files.delete(database));
    }

    /**
     * 验证默认槽、命名槽覆盖、槽间隔离、非法槽名拒绝以及路径系统属性生效。
     *
     * @throws IOException 创建临时文件失败时抛出
     */
    @Test
    @DisplayName("LocalGameService：默认槽覆盖、槽隔离、槽名校验和 -Dzuul.db 路径")
    void slotsOverwriteAndPropertyPathWork() throws IOException
    {
        Path database = tempDir.resolve("slots.db");
        String originalProperty = System.getProperty("zuul.db");
        try {
            System.setProperty("zuul.db", database.toString());
            LocalGameService writer = new LocalGameService(
                    new Random(0), new SequenceRandom(0));
            assertFalse(Files.exists(database));
            assertTrue(run(writer, "save").contains("default"));
            writer.execute("go east");
            assertTrue(run(writer, "take cookie").contains("You take cookie"));
            assertTrue(run(writer, "save custom_1").contains("saved"));
            writer.execute("go west");
            assertTrue(run(writer, "detail on").contains("on"));
            assertTrue(run(writer, "save").contains("saved"));

            LocalGameService reader = newService(database, 3);
            String saves = run(reader, "saves");
            assertTrue(saves.contains("default"));
            assertTrue(saves.contains("custom_1"));
            assertTrue(run(reader, "load custom_1").contains("loaded"));
            assertEquals("theater",
                    reader.getWorld().getRoomId(reader.getPlayer().getCurrentRoom()));
            assertTrue(run(reader, "detail").contains("off"));
            assertNotNull(reader.getPlayer().getInventory().getItem("cookie"));
            assertTrue(run(reader, "load").contains("loaded"));
            assertEquals("outside",
                    reader.getWorld().getRoomId(reader.getPlayer().getCurrentRoom()));
            assertTrue(run(reader, "detail").contains("on"));
            assertNotNull(reader.getPlayer().getInventory().getItem("cookie"));

            String tooLong = "a".repeat(33);
            assertTrue(run(writer, "save " + tooLong).contains("Invalid slot"));
            assertTrue(run(writer, "save bad.slot").contains("Invalid slot"));
            assertTrue(run(writer, "load bad.slot").contains("Invalid slot"));
            assertTrue(run(reader, "load no_such").contains("No save found"));
            assertFalse(run(reader, "saves").contains("no_such"));
        } finally {
            if (originalProperty == null) {
                System.clearProperty("zuul.db");
            } else {
                System.setProperty("zuul.db", originalProperty);
            }
        }
        assertDoesNotThrow(() -> Files.deleteIfExists(database));
    }

    /**
     * 验证缺档、坏档、版本不符、房间或物品不完整、物品重复、传送室位置和负重不一致
     * 都不会改变当前会话状态，损坏的数据库文件也能返回英文错误。
     *
     * @throws SQLException 修改测试数据库失败时抛出
     * @throws IOException 创建损坏文件失败时抛出
     */
    @Test
    @DisplayName("LocalGameService：坏档与缺档读取失败时保持当前局和详细设置不变")
    void invalidSavesDoNotModifyCurrentSession() throws SQLException, IOException
    {
        Path database = tempDir.resolve("bad.db");
        LocalGameService source = newService(database, 0);
        source.execute("go east");
        source.execute("take cookie");
        assertTrue(run(source, "save alpha").contains("saved"));
        String validProgress = readProgress(database, "alpha");

        LocalGameService target = newService(database, 3);
        target.execute("go west");
        assertTrue(run(target, "detail on").contains("on"));
        Player playerBefore = target.getPlayer();
        World worldBefore = target.getWorld();
        String detailBefore = run(target, "detail");
        assertEquals("pub", worldBefore.getRoomId(playerBefore.getCurrentRoom()));
        assertEquals(1, playerBefore.getHistory().size());

        assertLoadFailsWithoutStateChange(target, "load missing", "No save found",
                playerBefore, worldBefore, detailBefore);

        writeSave(database, "alpha", 1, "1", "{not json");
        assertLoadFailsWithoutStateChange(target, "load alpha", "corrupt save data",
                playerBefore, worldBefore, detailBefore);

        writeSave(database, "alpha", 999, "1", validProgress);
        assertLoadFailsWithoutStateChange(target, "load alpha", "format version mismatch",
                playerBefore, worldBefore, detailBefore);

        writeSave(database, "alpha", 1, "999", validProgress);
        assertLoadFailsWithoutStateChange(target, "load alpha", "map version mismatch",
                playerBefore, worldBefore, detailBefore);

        JsonObject snapshot = parseObject(validProgress);
        snapshot.addProperty("currentRoom", "portal");
        writeSave(database, "alpha", 1, "1", snapshot.toString());
        assertLoadFailsWithoutStateChange(target, "load alpha", "portal room",
                playerBefore, worldBefore, detailBefore);

        snapshot = parseObject(validProgress);
        snapshot.getAsJsonObject("rooms").getAsJsonArray("outside").add("cookie");
        writeSave(database, "alpha", 1, "1", snapshot.toString());
        assertLoadFailsWithoutStateChange(target, "load alpha", "duplicate item",
                playerBefore, worldBefore, detailBefore);

        snapshot = parseObject(validProgress);
        removeValue(snapshot.getAsJsonObject("rooms").getAsJsonArray("lab"), "book");
        writeSave(database, "alpha", 1, "1", snapshot.toString());
        assertLoadFailsWithoutStateChange(target, "load alpha", "missing item",
                playerBefore, worldBefore, detailBefore);

        snapshot = parseObject(validProgress);
        snapshot.addProperty("weightLimit", 7);
        writeSave(database, "alpha", 1, "1", snapshot.toString());
        assertLoadFailsWithoutStateChange(target, "load alpha", "cookie present",
                playerBefore, worldBefore, detailBefore);

        snapshot = parseObject(validProgress);
        snapshot.getAsJsonArray("backpack").remove(0);
        writeSave(database, "alpha", 1, "1", snapshot.toString());
        assertLoadFailsWithoutStateChange(target, "load alpha", "eaten cookie",
                playerBefore, worldBefore, detailBefore);

        snapshot = parseObject(validProgress);
        snapshot.getAsJsonArray("history").add("portal");
        writeSave(database, "alpha", 1, "1", snapshot.toString());
        assertLoadFailsWithoutStateChange(target, "load alpha", "history",
                playerBefore, worldBefore, detailBefore);

        Path corruptDatabase = tempDir.resolve("corrupt.db");
        Files.write(corruptDatabase, "not a sqlite database".getBytes(StandardCharsets.UTF_8));
        LocalGameService corruptService = newService(corruptDatabase, 0);
        corruptService.execute("go south");
        String roomBefore = corruptService.getWorld()
                .getRoomId(corruptService.getPlayer().getCurrentRoom());
        assertTrue(run(corruptService, "load").contains("Cannot load"));
        assertTrue(run(corruptService, "saves").contains("Cannot list"));
        assertEquals(roomBefore, corruptService.getWorld()
                .getRoomId(corruptService.getPlayer().getCurrentRoom()));

        Path directoryPath = tempDir.resolve("directory.db");
        Files.createDirectory(directoryPath);
        LocalGameService blocked = newService(directoryPath, 0);
        assertTrue(run(blocked, "save").contains("Cannot save"));
    }

    /**
     * 验证数据库触发器中断覆盖更新时返回明确反馈且旧存档仍可完整读取。
     *
     * @throws SQLException 安装测试触发器失败时抛出
     */
    @Test
    @DisplayName("LocalGameService：写入失败时保留旧存档且不破坏当前局")
    void failedOverwriteKeepsPreviousSave() throws SQLException
    {
        Path database = tempDir.resolve("trigger.db");
        LocalGameService writer = newService(database, 0);
        writer.execute("go east");
        assertTrue(run(writer, "take cookie").contains("You take cookie"));
        assertTrue(run(writer, "save alpha").contains("saved"));
        executeSql(database,
                "CREATE TRIGGER block_save_update BEFORE UPDATE ON saves "
                + "BEGIN SELECT RAISE(ABORT, 'simulated write failure'); END");

        writer.execute("go west");
        String failed = run(writer, "save alpha");
        assertTrue(failed.contains("Cannot save"), failed);
        assertTrue(writer.getCurrentLocationDescription().contains("You are outside"));

        LocalGameService reader = newService(database, 3);
        assertTrue(run(reader, "load alpha").contains("loaded"));
        assertEquals("theater",
                reader.getWorld().getRoomId(reader.getPlayer().getCurrentRoom()));
        assertNotNull(reader.getPlayer().getInventory().getItem("cookie"));
        assertEquals(1, reader.getPlayer().getHistory().size());
        assertEquals("outside", reader.getWorld()
                .getRoomId(reader.getPlayer().getHistory().get(0)));
    }

    /**
     * 验证数据库列中的文本、小数和溢出整数都会被拒绝且不改变当前会话状态。
     *
     * @throws SQLException 修改测试数据库失败时抛出
     */
    @Test
    @DisplayName("SaveStore：拒绝非整数、小数和溢出版本值且保持当前局不变")
    void invalidColumnValuesAreRejectedWithoutStateChange() throws SQLException
    {
        Path database = tempDir.resolve("types.db");
        LocalGameService source = newService(database, 0);
        source.execute("go east");
        source.execute("take cookie");
        assertTrue(run(source, "save alpha").contains("saved"));

        LocalGameService target = newService(database, 3);
        target.execute("go west");
        assertTrue(run(target, "detail on").contains("on"));
        Player playerBefore = target.getPlayer();
        World worldBefore = target.getWorld();
        String detailBefore = run(target, "detail");

        executeSql(database, "UPDATE saves SET detail_on = 'bad' WHERE slot = 'alpha'");
        assertLoadFailsWithoutStateChange(target, "load alpha",
                "detail_on must be an integer", playerBefore, worldBefore, detailBefore);

        executeSql(database, "UPDATE saves SET detail_on = 1.5 WHERE slot = 'alpha'");
        assertLoadFailsWithoutStateChange(target, "load alpha",
                "detail_on must be an integer", playerBefore, worldBefore, detailBefore);

        executeSql(database, "UPDATE saves SET detail_on = 0 WHERE slot = 'alpha'");
        executeSql(database,
                "UPDATE saves SET format_version = 4294967297 WHERE slot = 'alpha'");
        assertLoadFailsWithoutStateChange(target, "load alpha",
                "format version is out of range", playerBefore, worldBefore, detailBefore);
    }

    /**
     * 验证 save 和 load 拒绝第三词而不覆盖旧档，且读档后临时注册的命令仍可执行。
     */
    @Test
    @DisplayName("LocalGameService：额外参数不覆盖旧档，读档后临时命令仍可执行")
    void extraArgumentsDoNotOverwriteAndCustomCommandsSurviveLoad()
    {
        Path database = tempDir.resolve("extra.db");
        LocalGameService service = newService(database, 0);
        assertTrue(run(service, "save foo").contains("saved"));
        service.execute("go east");

        String saveExtra = run(service, "save foo extra");
        assertTrue(saveExtra.contains("at most one"), saveExtra);
        String loadExtra = run(service, "load foo extra");
        assertTrue(loadExtra.contains("at most one"), loadExtra);
        String detailExtra = run(service, "detail on extra");
        assertTrue(detailExtra.contains("Usage"), detailExtra);
        assertTrue(run(service, "detail").contains("off"));
        assertEquals("theater",
                service.getWorld().getRoomId(service.getPlayer().getCurrentRoom()));

        LocalGameService reader = newService(database, 3);
        reader.registerCommand("dance", command -> new CommandResult(
                command.hasSecondWord()
                        ? "You dance " + command.getSecondWord()
                        : "You dance",
                false));
        assertTrue(run(reader, "load foo").contains("loaded"));
        assertEquals("outside",
                reader.getWorld().getRoomId(reader.getPlayer().getCurrentRoom()));
        assertTrue(run(reader, "detail").contains("off"));
        assertEquals("You dance wildly", run(reader, "dance wildly"));
        assertEquals("You dance wildly", run(reader, "dance wildly extra"));
        assertTrue(run(reader, "go west extra").contains("pub"));
    }

    /**
     * 创建使用确定性饼干位置和固定传送随机源的测试服务。
     *
     * @param database 测试存档数据库路径
     * @param cookieIndex 饼干在候选房间列表中的下标
     * @return 新的本地游戏服务
     */
    private static LocalGameService newService(Path database, int cookieIndex)
    {
        return new LocalGameService(new Random(0), new SequenceRandom(cookieIndex), database);
    }

    /**
     * 执行一条命令并返回显示文本。
     *
     * @param service 目标游戏服务
     * @param command 命令文本
     * @return 命令反馈文本
     */
    private static String run(LocalGameService service, String command)
    {
        return service.execute(command).getDisplayText();
    }

    /**
     * 断言读档失败且当前玩家、世界、详细显示和基本状态保持不变。
     *
     * @param service 目标服务
     * @param command 读档命令
     * @param expectedFragment 反馈中必须包含的片段
     * @param playerBefore 读档前的玩家对象
     * @param worldBefore 读档前的世界对象
     * @param detailBefore 读档前的 detail 查询反馈
     */
    private static void assertLoadFailsWithoutStateChange(LocalGameService service,
            String command, String expectedFragment, Player playerBefore,
            World worldBefore, String detailBefore)
    {
        String result = run(service, command);
        assertTrue(result.contains(expectedFragment), result);
        assertSame(playerBefore, service.getPlayer());
        assertSame(worldBefore, service.getWorld());
        assertEquals(detailBefore, run(service, "detail"));
        assertEquals("pub", worldBefore.getRoomId(playerBefore.getCurrentRoom()));
        assertEquals(1, playerBefore.getHistory().size());
        assertTrue(playerBefore.getInventory().getItems().isEmpty());
        assertEquals(5L, playerBefore.getInventory().getWeightLimit());
    }

    /**
     * 解析进度 JSON 文本为可变对象。
     *
     * @param json 进度 JSON 文本
     * @return 可修改的根 JSON 对象
     */
    private static JsonObject parseObject(String json)
    {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    /**
     * 从字符串数组中移除首个匹配项。
     *
     * @param array 待修改数组
     * @param value 要移除的字符串
     */
    private static void removeValue(JsonArray array, String value)
    {
        for (int index = 0; index < array.size(); index++) {
            if (value.equals(array.get(index).getAsString())) {
                array.remove(index);
                return;
            }
        }
        throw new AssertionError("value not found in array: " + value);
    }

    /**
     * 读取指定槽的进度 JSON。
     *
     * @param database 数据库路径
     * @param slot 槽名
     * @return 进度 JSON 文本
     * @throws SQLException 查询失败时抛出
     */
    private static String readProgress(Path database, String slot) throws SQLException
    {
        try (Connection connection = openConnection(database);
                PreparedStatement statement = connection.prepareStatement(
                        "SELECT progress_json FROM saves WHERE slot = ?")) {
            statement.setString(1, slot);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                return resultSet.getString(1);
            }
        }
    }

    /**
     * 直接更新测试存档行的版本列与进度 JSON。
     *
     * @param database 数据库路径
     * @param slot 槽名
     * @param formatVersion 存档格式版本
     * @param mapVersion 地图版本
     * @param progressJson 进度 JSON 文本
     * @throws SQLException 更新失败时抛出
     */
    private static void writeSave(Path database, String slot, int formatVersion,
            String mapVersion, String progressJson) throws SQLException
    {
        try (Connection connection = openConnection(database);
                PreparedStatement statement = connection.prepareStatement(
                        "UPDATE saves SET format_version = ?, map_version = ?, "
                        + "progress_json = ? WHERE slot = ?")) {
            statement.setInt(1, formatVersion);
            statement.setString(2, mapVersion);
            statement.setString(3, progressJson);
            statement.setString(4, slot);
            assertEquals(1, statement.executeUpdate());
        }
    }

    /**
     * 执行一条测试用 SQL 更新语句。
     *
     * @param database 数据库路径
     * @param sql SQL 语句
     * @throws SQLException 执行失败时抛出
     */
    private static void executeSql(Path database, String sql) throws SQLException
    {
        try (Connection connection = openConnection(database);
                Statement statement = connection.createStatement()) {
            statement.executeUpdate(sql);
        }
    }

    /**
     * 打开测试数据库连接。
     *
     * @param database 数据库路径
     * @return SQLite JDBC 连接
     * @throws SQLException 连接失败时抛出
     */
    private static Connection openConnection(Path database) throws SQLException
    {
        return DriverManager.getConnection("jdbc:sqlite:" + database.toAbsolutePath());
    }

    /** 按给定顺序返回 nextInt 结果的受控随机源。 */
    private static final class SequenceRandom extends Random
    {
        /** 依次返回的随机值。 */
        private final int[] values;
        /** 下一次读取的下标。 */
        private int index;

        /**
         * 创建按指定顺序返回随机值的受控随机源。
         *
         * @param values 依次返回的随机值
         */
        SequenceRandom(int... values)
        {
            this.values = values;
        }

        /**
         * 返回下一个受控随机值并校验上界。
         *
         * @param bound 随机值上界，必须为正数
         * @return 本次受控随机值
         * @throws IllegalArgumentException 上界非正或随机值越界时抛出
         * @throws IllegalStateException 受控序列已用完时抛出
         */
        @Override
        public int nextInt(int bound)
        {
            if (bound <= 0) {
                throw new IllegalArgumentException("bound must be positive");
            }
            if (index >= values.length) {
                throw new IllegalStateException("random sequence exhausted");
            }
            int value = values[index++];
            if (value < 0 || value >= bound) {
                throw new IllegalArgumentException("unexpected random bound: " + bound);
            }
            return value;
        }
    }
}
