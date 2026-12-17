package cn.edu.whut.sept.zuul;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * JSON 世界配置加载、默认行为保持、内容变更、错误配置拒绝和实例隔离测试。
 */
class WorldLoaderTest {

    /**
     * 验证默认配置提供版本、起点、稳定 ID 查询、反向查询和只读枚举。
     */
    @Test
    @DisplayName("WorldLoader：默认配置暴露版本、起点、房间反查和只读物品定义")
    void defaultConfigExposesWorldMetadataAndDefinitions() {
        World world = WorldLoader.load(new SequenceRandom(), new SequenceRandom(0));

        assertEquals("1", world.getVersion());
        assertEquals("outside", world.getStartRoomId());
        assertSame(world.getRoom("outside"), world.getStartRoom());
        assertEquals("outside the main entrance of the university",
                world.getStartRoom().getShortDescription());
        assertEquals(6, world.getRooms().size());
        assertEquals("lab", world.getRoomId(world.getRoom("lab")));
        assertNull(world.getRoomId(new Room("elsewhere")));
        assertNull(world.getRoomId(null));
        assertNull(world.getRoom("missing"));

        assertEquals(4, world.getItemDefinitions().size());
        Item cookie = world.getItemDefinition("cookie");
        assertNotNull(cookie);
        assertEquals("a magic cookie", cookie.getDescription());
        assertEquals(1, cookie.getWeight());
        assertEquals(2, world.getItemDefinition("book").getWeight());
        assertEquals(3, world.getItemDefinition("laptop").getWeight());
        assertEquals(1, world.getItemDefinition("key").getWeight());
        assertNull(world.getItemDefinition("missing"));

        assertThrows(UnsupportedOperationException.class,
                () -> world.getRooms().put("extra", new Room("extra")));
        assertThrows(UnsupportedOperationException.class,
                () -> world.getItemDefinitions().remove("book"));
    }

    /**
     * 验证默认配置保留原有八条单向出口、固定物品以及饼干候选顺序和随机源调用。
     */
    @Test
    @DisplayName("WorldLoader：默认地图保留出口、物品和按候选顺序放置的饼干")
    void defaultConfigPreservesOriginalMapAndCookiePlacement() {
        for (int index = 0; index < 4; index++) {
            SequenceRandom cookieRandom = new SequenceRandom(index);
            SequenceRandom portalRandom = new SequenceRandom();
            World world = WorldLoader.load(portalRandom, cookieRandom);

            assertEquals(1, cookieRandom.getCalls());
            assertEquals(4, cookieRandom.getLastBound());
            assertEquals(0, portalRandom.getCalls());

            Room outside = world.getRoom("outside");
            Room theater = world.getRoom("theater");
            Room pub = world.getRoom("pub");
            Room lab = world.getRoom("lab");
            Room office = world.getRoom("office");
            Room portal = world.getRoom("portal");

            assertSame(theater, outside.getExit("east"));
            assertSame(lab, outside.getExit("south"));
            assertSame(pub, outside.getExit("west"));
            assertSame(outside, theater.getExit("west"));
            assertSame(portal, theater.getExit("north"));
            assertSame(outside, pub.getExit("east"));
            assertSame(outside, lab.getExit("north"));
            assertSame(office, lab.getExit("east"));
            assertSame(lab, office.getExit("west"));

            assertNull(outside.getItem("cookie"));
            assertEquals(2, lab.getItem("book").getWeight());
            assertEquals("a computing textbook", lab.getItem("book").getDescription());
            assertEquals(3, lab.getItem("laptop").getWeight());
            assertEquals(1, office.getItem("key").getWeight());

            Room[] candidates = { theater, pub, lab, office };
            int cookieCount = 0;
            for (int roomIndex = 0; roomIndex < candidates.length; roomIndex++) {
                Item cookie = candidates[roomIndex].getItem("cookie");
                if (roomIndex == index) {
                    assertNotNull(cookie);
                    assertEquals("cookie", cookie.getId());
                    assertEquals("a magic cookie", cookie.getDescription());
                    assertEquals(1, cookie.getWeight());
                    cookieCount++;
                } else {
                    assertNull(cookie);
                }
            }
            assertEquals(1, cookieCount);
        }
    }

    /**
     * 验证传送房间按 JSON 中的落点顺序抽取，且传送随机源与饼干随机源互不干扰。
     */
    @Test
    @DisplayName("WorldLoader：传送落点保持 JSON 顺序且随机源独立")
    void portalDestinationsFollowJsonOrder() {
        SequenceRandom portalRandom = new SequenceRandom(0, 1, 2, 3);
        SequenceRandom cookieRandom = new SequenceRandom(0);
        World world = WorldLoader.load(portalRandom, cookieRandom);

        Room portal = world.getRoom("portal");
        assertTrue(portal instanceof PortalRoom);
        assertEquals(0, portalRandom.getCalls());
        assertEquals(1, cookieRandom.getCalls());

        assertSame(world.getRoom("outside"), portal.resolveArrival());
        assertSame(world.getRoom("lab"), portal.resolveArrival());
        assertSame(world.getRoom("office"), portal.resolveArrival());
        assertSame(world.getRoom("pub"), portal.resolveArrival());
        assertEquals(4, portalRandom.getCalls());
        assertEquals(4, portalRandom.getLastBound());
        assertEquals(1, cookieRandom.getCalls());
    }

    /**
     * 验证本地游戏服务通过包级访问暴露其持有的世界，且玩家起点与世界一致。
     */
    @Test
    @DisplayName("LocalGameService：包级访问返回所持有的世界实例")
    void localServiceExposesHeldWorld() {
        LocalGameService service = new LocalGameService(
                new SequenceRandom(), new SequenceRandom(2));
        World world = service.getWorld();

        assertNotNull(world);
        assertSame(world.getStartRoom(), service.getPlayer().getCurrentRoom());
        assertEquals("outside", world.getRoomId(service.getPlayer().getCurrentRoom()));
        assertNotNull(world.getRoom("lab").getItem("cookie"));
    }

    /**
     * 验证无物品载入保留房间、出口、传送和物品模板，且所有房间物品为空。
     *
     * @throws IOException 读取测试用默认配置失败时抛出
     */
    @Test
    @DisplayName("WorldLoader：无物品载入保留结构与物品模板且不预置物品")
    void loadEmptyKeepsStructureAndDefinitionsWithoutItems() throws IOException {
        SequenceRandom portalRandom = new SequenceRandom(1);
        World world = WorldLoader.loadEmpty(portalRandom);

        assertEquals("1", world.getVersion());
        assertEquals("outside", world.getStartRoomId());
        assertEquals(6, world.getRooms().size());
        for (Room room : world.getRooms().values()) {
            assertTrue(room.getItems().isEmpty());
        }
        assertEquals(4, world.getItemDefinitions().size());
        assertNotNull(world.getItemDefinition("cookie"));
        assertNotNull(world.getItemDefinition("book"));
        assertEquals(0, portalRandom.getCalls());

        PortalRoom portal = (PortalRoom) world.getRoom("portal");
        assertSame(world.getRoom("lab"), portal.resolveArrival());
        assertEquals(1, portalRandom.getCalls());
        assertEquals(4, portalRandom.getLastBound());

        World fromReader = WorldLoader.loadEmpty(
                new StringReader(defaultJson()), new SequenceRandom());
        for (Room room : fromReader.getRooms().values()) {
            assertTrue(room.getItems().isEmpty());
        }
    }

    /**
     * 验证通过内存 JSON 变更可改变版本、房间描述、新增房间与出口、新增物品及候选顺序。
     *
     * @throws IOException 读取测试用默认配置失败时抛出
     */
    @Test
    @DisplayName("WorldLoader：内存 JSON 变更新增内容并改变描述与候选顺序")
    void inMemoryJsonChangesWorldContent() throws IOException {
        JsonObject config = defaultConfig();
        config.addProperty("version", "2");
        JsonArray roomArray = config.getAsJsonArray("rooms");

        findRoom(roomArray, "outside").getAsJsonObject("exits")
                .addProperty("north", "garden");
        findRoom(roomArray, "lab").addProperty("description", "in a robotics lab");

        JsonObject coin = new JsonObject();
        coin.addProperty("id", "coin");
        coin.addProperty("description", "a silver coin");
        coin.addProperty("weight", 1);
        findRoom(roomArray, "pub").getAsJsonArray("items").add(coin);

        JsonObject garden = new JsonObject();
        garden.addProperty("id", "garden");
        garden.addProperty("description", "in a walled garden");
        JsonObject gardenExits = new JsonObject();
        gardenExits.addProperty("south", "outside");
        garden.add("exits", gardenExits);
        garden.add("items", new JsonArray());
        roomArray.add(garden);

        JsonObject cookie = config.getAsJsonObject("cookie");
        JsonArray cookieCandidates = new JsonArray();
        cookieCandidates.add("office");
        cookieCandidates.add("theater");
        cookieCandidates.add("pub");
        cookieCandidates.add("lab");
        cookie.add("candidates", cookieCandidates);

        JsonArray destinations = new JsonArray();
        destinations.add("pub");
        destinations.add("lab");
        destinations.add("outside");
        destinations.add("office");
        findRoom(roomArray, "portal").getAsJsonObject("portal")
                .add("destinations", destinations);

        SequenceRandom portalRandom = new SequenceRandom(0);
        SequenceRandom cookieRandom = new SequenceRandom(0);
        World world = WorldLoader.load(new StringReader(config.toString()),
                portalRandom, cookieRandom);

        assertEquals("2", world.getVersion());
        assertEquals("in a robotics lab", world.getRoom("lab").getShortDescription());
        assertEquals("in a walled garden", world.getRoom("garden").getShortDescription());
        assertSame(world.getRoom("garden"), world.getRoom("outside").getExit("north"));
        assertSame(world.getRoom("outside"), world.getRoom("garden").getExit("south"));
        assertNotNull(world.getRoom("pub").getItem("coin"));
        assertEquals("a silver coin", world.getRoom("pub").getItem("coin").getDescription());
        assertEquals(1, world.getRoom("pub").getItem("coin").getWeight());
        assertNotNull(world.getItemDefinition("coin"));
        assertNull(world.getRoom("lab").getItem("coin"));

        assertEquals(1, cookieRandom.getCalls());
        assertEquals(4, cookieRandom.getLastBound());
        assertNotNull(world.getRoom("office").getItem("cookie"));
        assertNull(world.getRoom("theater").getItem("cookie"));
        assertNull(world.getRoom("lab").getItem("cookie"));
        assertNull(world.getRoom("pub").getItem("cookie"));

        assertEquals(0, portalRandom.getCalls());
        PortalRoom portal = (PortalRoom) world.getRoom("portal");
        assertSame(world.getRoom("pub"), portal.resolveArrival());
        assertEquals(1, portalRandom.getCalls());
        assertEquals(4, portalRandom.getLastBound());
    }

    /**
     * 验证不同世界实例的房间对象、物品状态和物品定义互相隔离。
     */
    @Test
    @DisplayName("World：不同实例的房间可变状态和物品定义互相隔离")
    void worldInstancesAreIsolated() {
        World first = WorldLoader.load(new SequenceRandom(), new SequenceRandom(0));
        World second = WorldLoader.load(new SequenceRandom(), new SequenceRandom(3));

        assertNotSame(first.getRoom("lab"), second.getRoom("lab"));
        assertNotSame(first.getItemDefinition("book"),
                second.getItemDefinition("book"));
        assertNotNull(first.getRoom("theater").getItem("cookie"));
        assertNotNull(second.getRoom("office").getItem("cookie"));

        assertNotNull(first.getRoom("lab").removeItem("book"));
        assertNull(first.getRoom("lab").getItem("book"));
        assertNotNull(second.getRoom("lab").getItem("book"));
        assertEquals(2, second.getRoom("lab").getItem("book").getWeight());

        first.getRoom("pub").addItem(new Item("coin", "a silver coin", 1));
        assertNull(second.getRoom("pub").getItem("coin"));
        assertNull(first.getItemDefinition("coin"));
    }

    /**
     * 验证重复房间 ID 和跨房间重复物品 ID 均被拒绝并给出明确说明。
     *
     * @throws IOException 读取测试用默认配置失败时抛出
     */
    @Test
    @DisplayName("WorldLoader：拒绝重复房间 ID 和全局重复物品 ID")
    void rejectsDuplicateIds() throws IOException {
        JsonObject duplicateRoom = defaultConfig();
        JsonArray rooms = duplicateRoom.getAsJsonArray("rooms");
        rooms.add(findRoom(rooms, "pub").deepCopy());
        assertInvalid(duplicateRoom, "duplicate room id", "pub");

        JsonObject duplicateItem = defaultConfig();
        JsonArray roomsWithItems = duplicateItem.getAsJsonArray("rooms");
        JsonObject book = findRoom(roomsWithItems, "lab").getAsJsonArray("items")
                .get(0).getAsJsonObject().deepCopy();
        findRoom(roomsWithItems, "office").getAsJsonArray("items").add(book);
        assertInvalid(duplicateItem, "duplicate item id", "book");

        JsonObject duplicateCookie = defaultConfig();
        JsonArray cookieRooms = duplicateCookie.getAsJsonArray("rooms");
        JsonObject cookieTemplate = duplicateCookie.getAsJsonObject("cookie").deepCopy();
        cookieTemplate.remove("candidates");
        findRoom(cookieRooms, "pub").getAsJsonArray("items").add(cookieTemplate);
        assertInvalid(duplicateCookie, "duplicate item id", "cookie");
    }

    /**
     * 验证保留物品 ID、空白房间描述和空白物品描述均被拒绝。
     *
     * @throws IOException 读取测试用默认配置失败时抛出
     */
    @Test
    @DisplayName("WorldLoader：拒绝物品 all 和空白描述")
    void rejectsReservedItemIdAndBlankDescriptions() throws IOException {
        JsonObject reserved = defaultConfig();
        JsonObject book = findRoom(reserved.getAsJsonArray("rooms"), "lab")
                .getAsJsonArray("items").get(0).getAsJsonObject();
        book.addProperty("id", "all");
        assertInvalid(reserved, "item id 'all'");

        JsonObject blankRoom = defaultConfig();
        findRoom(blankRoom.getAsJsonArray("rooms"), "pub")
                .addProperty("description", "   ");
        assertInvalid(blankRoom, "room 'pub' description must not be blank");

        JsonObject blankItem = defaultConfig();
        findRoom(blankItem.getAsJsonArray("rooms"), "office")
                .getAsJsonArray("items").get(0).getAsJsonObject()
                .addProperty("description", "");
        assertInvalid(blankItem, "item 'key' description must not be blank");
    }

    /**
     * 验证悬空出口、未知起点和无法解析的 JSON 均被拒绝。
     *
     * @throws IOException 读取测试用默认配置失败时抛出
     */
    @Test
    @DisplayName("WorldLoader：拒绝悬空出口、未知起点和非法 JSON")
    void rejectsDanglingExitInvalidStartAndMalformedJson() throws IOException {
        JsonObject dangling = defaultConfig();
        findRoom(dangling.getAsJsonArray("rooms"), "outside")
                .getAsJsonObject("exits").addProperty("east", "missing");
        assertInvalid(dangling, "unknown room", "missing");

        JsonObject invalidStart = defaultConfig();
        invalidStart.addProperty("start", "missing");
        assertInvalid(invalidStart, "start room does not exist", "missing");

        IllegalArgumentException malformed = assertThrows(IllegalArgumentException.class,
                () -> WorldLoader.load(new StringReader("{"), new SequenceRandom(),
                        new SequenceRandom(0)));
        assertNotNull(malformed.getMessage());
        assertTrue(malformed.getMessage().startsWith("Invalid world configuration: "));
        assertTrue(malformed.getMessage().contains("JSON"));
    }

    /**
     * 验证传送落点指向传送房间、空落点及多个传送房间均被拒绝。
     *
     * @throws IOException 读取测试用默认配置失败时抛出
     */
    @Test
    @DisplayName("WorldLoader：拒绝传送到传送室、空落点和多个传送房间")
    void rejectsInvalidPortalConfiguration() throws IOException {
        JsonObject selfDestination = defaultConfig();
        JsonArray selfDestinations = new JsonArray();
        for (String id : new String[] {"outside", "portal"}) {
            selfDestinations.add(id);
        }
        findRoom(selfDestination.getAsJsonArray("rooms"), "portal")
                .getAsJsonObject("portal").add("destinations", selfDestinations);
        assertInvalid(selfDestination, "portal room 'portal'", "teleport to itself");

        JsonObject emptyDestinations = defaultConfig();
        findRoom(emptyDestinations.getAsJsonArray("rooms"), "portal")
                .getAsJsonObject("portal").add("destinations", new JsonArray());
        assertInvalid(emptyDestinations, "destinations must not be empty");

        JsonObject multiplePortals = defaultConfig();
        JsonArray rooms = multiplePortals.getAsJsonArray("rooms");
        JsonObject portalConfig = findRoom(rooms, "portal")
                .getAsJsonObject("portal").deepCopy();
        findRoom(rooms, "pub").add("portal", portalConfig);
        assertInvalid(multiplePortals, "multiple portal rooms", "portal", "pub");
    }

    /**
     * 验证传送房间不能作为起点、不能放置普通物品也不能挂出普通出口。
     *
     * @throws IOException 读取测试用默认配置失败时抛出
     */
    @Test
    @DisplayName("WorldLoader：拒绝传送室作为起点、携带物品或设置出口")
    void rejectsPortalAsStartWithItemsOrExits() throws IOException {
        JsonObject portalStart = defaultConfig();
        portalStart.addProperty("start", "portal");
        assertInvalid(portalStart, "portal room 'portal' cannot be the start room");

        JsonObject portalItem = defaultConfig();
        JsonObject key = new JsonObject();
        key.addProperty("id", "hint");
        key.addProperty("description", "a hidden note");
        key.addProperty("weight", 1);
        findRoom(portalItem.getAsJsonArray("rooms"), "portal")
                .getAsJsonArray("items").add(key);
        assertInvalid(portalItem, "portal room 'portal' must not contain items");

        JsonObject portalExit = defaultConfig();
        findRoom(portalExit.getAsJsonArray("rooms"), "portal")
                .getAsJsonObject("exits").addProperty("south", "outside");
        assertInvalid(portalExit, "portal room 'portal' must not have exits");
    }

    /**
     * 验证出口方向包含前后或中间空白时被拒绝。
     *
     * @throws IOException 读取测试用默认配置失败时抛出
     */
    @Test
    @DisplayName("WorldLoader：拒绝包含空白的出口方向")
    void rejectsWhitespaceInExitDirections() throws IOException {
        for (String direction : new String[] {"east ", " east", "ea st", "e\tast"}) {
            JsonObject config = defaultConfig();
            JsonObject exits = findRoom(config.getAsJsonArray("rooms"), "outside")
                    .getAsJsonObject("exits");
            exits.addProperty(direction, "theater");
            assertInvalid(config, "exit direction", "must not contain whitespace");
        }
    }

    /**
     * 验证空饼干候选、错误饼干标识、非 1 重量和传送房间候选均被拒绝。
     *
     * @throws IOException 读取测试用默认配置失败时抛出
     */
    @Test
    @DisplayName("WorldLoader：拒绝空饼干候选及不符合约定的饼干定义")
    void rejectsInvalidCookieConfiguration() throws IOException {
        JsonObject emptyCandidates = defaultConfig();
        emptyCandidates.getAsJsonObject("cookie")
                .add("candidates", new JsonArray());
        assertInvalid(emptyCandidates, "cookie candidates must not be empty");

        JsonObject wrongId = defaultConfig();
        wrongId.getAsJsonObject("cookie").addProperty("id", "biscuit");
        assertInvalid(wrongId, "cookie id must be 'cookie'");

        JsonObject wrongWeight = defaultConfig();
        wrongWeight.getAsJsonObject("cookie").addProperty("weight", 2);
        assertInvalid(wrongWeight, "cookie weight must be 1");

        JsonObject portalCandidate = defaultConfig();
        JsonArray candidates = new JsonArray();
        candidates.add("portal");
        portalCandidate.getAsJsonObject("cookie").add("candidates", candidates);
        assertInvalid(portalCandidate, "cookie candidate must not be the portal room");
    }

    /**
     * 验证从起点不可达的房间被拒绝并在异常中列出房间 ID。
     *
     * @throws IOException 读取测试用默认配置失败时抛出
     */
    @Test
    @DisplayName("WorldLoader：拒绝从起点不可达的房间")
    void rejectsUnreachableRoom() throws IOException {
        JsonObject config = defaultConfig();
        JsonObject secret = new JsonObject();
        secret.addProperty("id", "secret");
        secret.addProperty("description", "in a secret room");
        secret.add("exits", new JsonObject());
        secret.add("items", new JsonArray());
        config.getAsJsonArray("rooms").add(secret);

        assertInvalid(config, "unreachable rooms", "secret");
    }

    /**
     * 断言内存配置加载抛出带统一前缀并包含指定片段的异常。
     *
     * @param config 待加载的非法配置
     * @param expectedParts 异常信息中必须出现的片段
     */
    private static void assertInvalid(JsonObject config, String... expectedParts) {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> WorldLoader.load(new StringReader(config.toString()),
                        new SequenceRandom(), new SequenceRandom(0)));
        String message = exception.getMessage();
        assertNotNull(message);
        assertTrue(message.startsWith("Invalid world configuration: "), message);
        for (String expectedPart : expectedParts) {
            assertTrue(message.contains(expectedPart), message);
        }
    }

    /**
     * 从类路径读取默认 UTF-8 JSON 配置文本并解析为可变更对象。
     *
     * @return 默认配置的可变 JSON 对象
     * @throws IOException 读取配置资源失败时抛出
     */
    private static JsonObject defaultConfig() throws IOException {
        return JsonParser.parseString(defaultJson()).getAsJsonObject();
    }

    /**
     * 读取类路径中的默认 UTF-8 JSON 配置文本。
     *
     * @return 默认配置文本
     * @throws IOException 读取配置资源失败时抛出
     */
    private static String defaultJson() throws IOException {
        try (InputStream stream = WorldLoaderTest.class.getResourceAsStream("/world.json")) {
            assertNotNull(stream, "missing /world.json on classpath");
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * 在房间数组中按 ID 查找房间定义。
     *
     * @param rooms 房间定义数组
     * @param id 目标房间 ID
     * @return 匹配的房间 JSON 对象
     */
    private static JsonObject findRoom(JsonArray rooms, String id) {
        for (int index = 0; index < rooms.size(); index++) {
            JsonObject room = rooms.get(index).getAsJsonObject();
            if (id.equals(room.get("id").getAsString())) {
                return room;
            }
        }
        throw new AssertionError("room not found: " + id);
    }

    /**
     * 按给定顺序返回 nextInt 结果并记录上界与调用次数的受控随机源。
     */
    private static final class SequenceRandom extends Random {
        /** 按调用顺序返回的随机值。 */
        private final List<Integer> values;
        /** 已调用 nextInt 的次数。 */
        private int calls;
        /** 最近一次 nextInt 使用的上界。 */
        private int lastBound;

        /**
         * 创建按指定顺序返回随机值的受控随机源。
         *
         * @param values 依次返回的随机值
         */
        SequenceRandom(int... values) {
            this.values = new ArrayList<>();
            for (int value : values) {
                this.values.add(value);
            }
        }

        /**
         * 返回下一个受控随机值并校验上界。
         *
         * @param bound 随机值上界，必须为正数
         * @return 本次受控随机值
         * @throws IllegalStateException 受控序列已用完时抛出
         * @throws IllegalArgumentException 上界非正或随机值越界时抛出
         */
        @Override
        public int nextInt(int bound) {
            if (calls >= values.size()) {
                throw new IllegalStateException("random sequence exhausted");
            }
            int value = values.get(calls++);
            if (bound <= 0 || value < 0 || value >= bound) {
                throw new IllegalArgumentException("unexpected random bound: " + bound);
            }
            lastBound = bound;
            return value;
        }

        /**
         * 读取已调用 nextInt 的次数。
         *
         * @return 调用次数
         */
        int getCalls() {
            return calls;
        }

        /**
         * 读取最近一次 nextInt 使用的上界。
         *
         * @return 最近一次随机上界，未调用时为 0
         */
        int getLastBound() {
            return lastBound;
        }
    }
}
