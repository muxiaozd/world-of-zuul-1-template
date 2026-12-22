package cn.edu.whut.sept.zuul;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 一局游戏进度的不可变快照，负责与 JSON 互转并在独立世界中校验和重建玩家状态。
 */
final class GameSnapshot
{
    /** 用于写出快照 JSON 的 Gson 实例。 */
    private static final Gson GSON = new Gson();

    /** 玩家姓名。 */
    private final String name;
    /** 玩家当前房间的稳定 ID。 */
    private final String currentRoomId;
    /** 从栈顶到栈底排列的历史房间稳定 ID 列表。 */
    private final List<String> history;
    /** 背包负重上限。 */
    private final long weightLimit;
    /** 手册是否使用大号正文，旧存档默认为否。 */
    final boolean largePrint;
    /** 背包内物品 ID 列表，保留原有顺序。 */
    private final List<String> backpack;
    /** 各房间稳定 ID 到房间内物品 ID 列表的映射，包含空房间。 */
    private final Map<String, List<String>> roomItems;

    /**
     * 创建经过结构校验的进度快照并复制可变集合。
     *
     * @param name 非空玩家姓名
     * @param currentRoomId 当前房间稳定 ID
     * @param history 历史房间 ID 列表
     * @param weightLimit 背包负重上限
     * @param largePrint 大字模式
     * @param backpack 背包物品 ID 列表
     * @param roomItems 房间 ID 到物品 ID 列表的映射
     */
    private GameSnapshot(String name, String currentRoomId, List<String> history,
            long weightLimit, boolean largePrint, List<String> backpack,
            Map<String, List<String>> roomItems)
    {
        this.name = name;
        this.currentRoomId = currentRoomId;
        this.history = Collections.unmodifiableList(new ArrayList<>(history));
        this.weightLimit = weightLimit;
        this.largePrint = largePrint;
        this.backpack = Collections.unmodifiableList(new ArrayList<>(backpack));
        Map<String, List<String>> roomCopy = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : roomItems.entrySet()) {
            roomCopy.put(entry.getKey(),
                    Collections.unmodifiableList(new ArrayList<>(entry.getValue())));
        }
        this.roomItems = Collections.unmodifiableMap(roomCopy);
    }

    /**
     * 把当前世界和玩家状态编码为使用稳定 ID 的进度 JSON。
     *
     * @param world 当前世界
     * @param player 当前玩家
     * @param largePrint 大字模式
     * @return 进度 JSON 文本
     * @throws IllegalArgumentException 参数为空、房间不属于世界或包含传送房间位置时抛出
     */
    static String toJson(World world, Player player, boolean largePrint)
    {
        if (world == null) {
            throw new IllegalArgumentException("world must not be null");
        }
        if (player == null) {
            throw new IllegalArgumentException("player must not be null");
        }
        Room currentRoom = player.getCurrentRoom();
        if (currentRoom instanceof PortalRoom) {
            throw new IllegalArgumentException("portal room cannot be saved as a position");
        }
        String currentRoomId = world.getRoomId(currentRoom);
        if (currentRoomId == null) {
            throw new IllegalArgumentException("current room does not belong to world");
        }

        JsonObject root = new JsonObject();
        root.addProperty("name", player.getName());
        root.addProperty("largePrint", largePrint);
        root.addProperty("currentRoom", currentRoomId);

        JsonArray historyArray = new JsonArray();
        for (Room room : player.getHistory()) {
            if (room instanceof PortalRoom) {
                throw new IllegalArgumentException("portal room cannot be saved in history");
            }
            String roomId = world.getRoomId(room);
            if (roomId == null) {
                throw new IllegalArgumentException("history room does not belong to world");
            }
            historyArray.add(roomId);
        }
        root.add("history", historyArray);
        root.addProperty("weightLimit", player.getInventory().getWeightLimit());

        JsonArray backpackArray = new JsonArray();
        for (Item item : player.getInventory().getItems().values()) {
            backpackArray.add(item.getId());
        }
        root.add("backpack", backpackArray);

        JsonObject roomsObject = new JsonObject();
        for (Map.Entry<String, Room> entry : world.getRooms().entrySet()) {
            JsonArray itemArray = new JsonArray();
            for (Item item : entry.getValue().getItems().values()) {
                itemArray.add(item.getId());
            }
            roomsObject.add(entry.getKey(), itemArray);
        }
        root.add("rooms", roomsObject);
        return GSON.toJson(root);
    }

    /**
     * 解析进度 JSON 并校验字段结构，世界相关的语义校验延后到恢复阶段。
     *
     * @param json 非空的进度 JSON 文本
     * @return 解析得到的进度快照
     * @throws IllegalArgumentException JSON 为空、无法解析或结构不合法时抛出
     */
    static GameSnapshot fromJson(String json)
    {
        if (json == null || json.trim().isEmpty()) {
            throw invalid("progress JSON is missing");
        }
        JsonElement parsed;
        try {
            parsed = JsonParser.parseString(json);
        } catch (RuntimeException exception) {
            throw invalid("progress JSON cannot be parsed");
        }
        if (parsed == null || !parsed.isJsonObject()) {
            throw invalid("progress JSON must be an object");
        }
        JsonObject root = parsed.getAsJsonObject();
        try {
            String name = requireString(root, "name");
            if (name.trim().isEmpty()) {
                throw invalid("player name must not be blank");
            }
            String currentRoomId = requireString(root, "currentRoom");
            if (currentRoomId.trim().isEmpty()) {
                throw invalid("current room must not be blank");
            }
            List<String> history = readStringArray(root, "history");
            long weightLimit = requireLong(root, "weightLimit");
            List<String> backpack = readStringArray(root, "backpack");
            Map<String, List<String>> rooms = readRooms(root);
            JsonElement large = root.get("largePrint");
            if (large != null && (!large.isJsonPrimitive() || !large.getAsJsonPrimitive().isBoolean())) {
                throw invalid("largePrint must be a boolean");
            }
            return new GameSnapshot(name, currentRoomId, history, weightLimit,
                    large != null && large.getAsBoolean(), backpack, rooms);
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw invalid("progress JSON has invalid structure");
        }
    }

    /**
     * 校验快照与给定世界的房间及物品完整性、唯一性和负重规则，
     * 并在该独立世界中放置物品和重建玩家。
     *
     * @param world 新加载的独立世界
     * @return 绑定到新世界并恢复完成的玩家
     * @throws IllegalArgumentException 世界为空或快照内容不合法时抛出
     */
    Player restoreInto(World world)
    {
        if (world == null) {
            throw new IllegalArgumentException("world must not be null");
        }
        Map<String, Room> worldRooms = world.getRooms();
        if (!roomItems.keySet().equals(worldRooms.keySet())) {
            for (String roomId : worldRooms.keySet()) {
                if (!roomItems.containsKey(roomId)) {
                    throw invalid("save is missing room: " + roomId);
                }
            }
            for (String roomId : roomItems.keySet()) {
                if (!worldRooms.containsKey(roomId)) {
                    throw invalid("save has unknown room: " + roomId);
                }
            }
        }

        Room currentRoom = worldRooms.get(currentRoomId);
        if (currentRoom == null) {
            throw invalid("unknown current room: " + currentRoomId);
        }
        if (currentRoom instanceof PortalRoom) {
            throw invalid("portal room cannot be the current room: " + currentRoomId);
        }

        List<Room> historyRooms = new ArrayList<>();
        for (String roomId : history) {
            Room room = worldRooms.get(roomId);
            if (room == null) {
                throw invalid("unknown room in history: " + roomId);
            }
            if (room instanceof PortalRoom) {
                throw invalid("portal room cannot be in history: " + roomId);
            }
            historyRooms.add(room);
        }

        if (weightLimit != Inventory.DEFAULT_WEIGHT_LIMIT
                && weightLimit != Inventory.DEFAULT_WEIGHT_LIMIT + 2L) {
            throw invalid("invalid weight limit: " + weightLimit);
        }

        Set<String> seenItems = new HashSet<>();
        for (String itemId : backpack) {
            validateItemId(world, itemId, "backpack");
            if (!seenItems.add(itemId)) {
                throw invalid("duplicate item in save: " + itemId);
            }
        }
        for (Map.Entry<String, List<String>> entry : roomItems.entrySet()) {
            Room room = worldRooms.get(entry.getKey());
            if (room instanceof PortalRoom && !entry.getValue().isEmpty()) {
                throw invalid("portal room cannot contain items: " + entry.getKey());
            }
            for (String itemId : entry.getValue()) {
                validateItemId(world, itemId, "room '" + entry.getKey() + "'");
                if (!seenItems.add(itemId)) {
                    throw invalid("duplicate item in save: " + itemId);
                }
            }
        }
        boolean cookiePresent = seenItems.contains(Inventory.MAGIC_COOKIE_ID);
        if (cookiePresent) {
            if (weightLimit != Inventory.DEFAULT_WEIGHT_LIMIT) {
                throw invalid("cookie present requires weight limit "
                        + Inventory.DEFAULT_WEIGHT_LIMIT);
            }
        } else if (weightLimit != Inventory.DEFAULT_WEIGHT_LIMIT + 2L) {
            throw invalid("eaten cookie requires weight limit "
                    + (Inventory.DEFAULT_WEIGHT_LIMIT + 2L));
        }
        for (String itemId : world.getItemDefinitions().keySet()) {
            if (!Inventory.MAGIC_COOKIE_ID.equals(itemId) && !seenItems.contains(itemId)) {
                throw invalid("missing item in save: " + itemId);
            }
        }

        Inventory inventory = new Inventory(weightLimit);
        for (String itemId : backpack) {
            Item item = copyDefinition(world, itemId);
            if (!inventory.canAdd(item)) {
                throw invalid("backpack exceeds weight limit");
            }
            inventory.addItem(item);
        }
        for (Map.Entry<String, List<String>> entry : roomItems.entrySet()) {
            Room room = worldRooms.get(entry.getKey());
            for (String itemId : entry.getValue()) {
                room.addItem(copyDefinition(world, itemId));
            }
        }

        Player restoredPlayer = new Player(name, currentRoom);
        restoredPlayer.restoreState(historyRooms, inventory);
        return restoredPlayer;
    }

    /**
     * 校验物品 ID 是否为当前世界已知定义。
     *
     * @param world 当前新世界
     * @param itemId 待检查的物品 ID
     * @param location 用于错误说明的位置名称
     * @throws IllegalArgumentException 物品定义不存在时抛出
     */
    private static void validateItemId(World world, String itemId, String location)
    {
        if (world.getItemDefinition(itemId) == null) {
            throw invalid("unknown item in " + location + ": " + itemId);
        }
    }

    /**
     * 从世界物品定义复制一个独立物品实例。
     *
     * @param world 当前新世界
     * @param itemId 已校验的物品 ID
     * @return 具有相同标识、描述和重量的新物品实例
     */
    private static Item copyDefinition(World world, String itemId)
    {
        Item definition = world.getItemDefinition(itemId);
        return new Item(definition.getId(), definition.getDescription(), definition.getWeight());
    }

    /**
     * 读取对象中的必填字符串字段。
     *
     * @param object 进度 JSON 根对象
     * @param key 字段名
     * @return 字段字符串值
     * @throws IllegalArgumentException 字段缺失或不是字符串时抛出
     */
    private static String requireString(JsonObject object, String key)
    {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isString()) {
            throw invalid("'" + key + "' must be a string");
        }
        return value.getAsString();
    }

    /**
     * 读取对象中的必填整数型 long 字段，拒绝小数和科学计数文本。
     *
     * @param object 进度 JSON 根对象
     * @param key 字段名
     * @return 字段 long 值
     * @throws IllegalArgumentException 字段缺失、不是数字或不是整数时抛出
     */
    private static long requireLong(JsonObject object, String key)
    {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonPrimitive()
                || !value.getAsJsonPrimitive().isNumber()) {
            throw invalid("'" + key + "' must be an integer");
        }
        try {
            return Long.parseLong(value.getAsString());
        } catch (NumberFormatException exception) {
            throw invalid("'" + key + "' must be an integer");
        }
    }

    /**
     * 读取对象中的字符串数组字段。
     *
     * @param object 进度 JSON 根对象
     * @param key 字段名
     * @return 字段中的字符串列表
     * @throws IllegalArgumentException 字段缺失、不是数组或包含非字符串空值时抛出
     */
    private static List<String> readStringArray(JsonObject object, String key)
    {
        JsonElement value = object.get(key);
        if (value == null || !value.isJsonArray()) {
            throw invalid("'" + key + "' must be an array");
        }
        return readStringArray(value, key);
    }

    /**
     * 读取 JSON 数组元素为非空字符串的列表。
     *
     * @param element 待读取的 JSON 数组
     * @param label 用于错误说明的字段名称
     * @return 按原顺序排列的字符串列表
     * @throws IllegalArgumentException 数组包含非字符串或空白文本时抛出
     */
    private static List<String> readStringArray(JsonElement element, String label)
    {
        JsonArray array = element.getAsJsonArray();
        List<String> values = new ArrayList<>();
        for (JsonElement item : array) {
            if (item == null || !item.isJsonPrimitive()
                    || !item.getAsJsonPrimitive().isString()) {
                throw invalid("'" + label + "' must contain only strings");
            }
            String value = item.getAsString();
            if (value.trim().isEmpty()) {
                throw invalid("'" + label + "' must not contain blank values");
            }
            values.add(value);
        }
        return values;
    }

    /**
     * 读取并校验各房间物品 ID 映射。
     *
     * @param root 进度 JSON 根对象
     * @return 保持字段顺序的房间 ID 到物品 ID 列表映射
     * @throws IllegalArgumentException 字段缺失、不是对象、房间 ID 为空或重复时抛出
     */
    private static Map<String, List<String>> readRooms(JsonObject root)
    {
        JsonElement roomsElement = root.get("rooms");
        if (roomsElement == null || !roomsElement.isJsonObject()) {
            throw invalid("'rooms' must be an object");
        }
        Map<String, List<String>> rooms = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry
                : roomsElement.getAsJsonObject().entrySet()) {
            String roomId = entry.getKey();
            if (roomId == null || roomId.trim().isEmpty()) {
                throw invalid("room id must not be blank");
            }
            if (rooms.containsKey(roomId)) {
                throw invalid("duplicate room in save: " + roomId);
            }
            JsonElement itemsElement = entry.getValue();
            if (itemsElement == null || !itemsElement.isJsonArray()) {
                throw invalid("items for room '" + roomId + "' must be an array");
            }
            rooms.put(roomId, readStringArray(itemsElement, "rooms." + roomId));
        }
        return rooms;
    }

    /**
     * 创建带统一说明的进度校验异常。
     *
     * @param message 具体错误说明
     * @return 进度数据不合法异常
     */
    private static IllegalArgumentException invalid(String message)
    {
        return new IllegalArgumentException(message);
    }
}
