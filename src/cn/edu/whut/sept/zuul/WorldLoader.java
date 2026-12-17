package cn.edu.whut.sept.zuul;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * 从 UTF-8 JSON 加载并校验世界配置，构造具有独立状态的世界实例。
 */
public final class WorldLoader
{
    /** 世界配置文件在类路径中的位置。 */
    private static final String WORLD_RESOURCE = "/world.json";

    /** 工具类不允许实例化。 */
    private WorldLoader()
    {
    }

    /**
     * 从类路径配置文件加载完整初始世界，使用默认随机源放置饼干并驱动传送。
     *
     * @return 含初始固定物品和一块随机魔法饼干的世界
     * @throws IllegalArgumentException 配置内容不合法时抛出
     * @throws IllegalStateException 类路径缺少配置文件时抛出
     */
    public static World load()
    {
        return load(new Random(), new Random());
    }

    /**
     * 从类路径配置文件加载完整初始世界。
     *
     * @param portalRandom 用于传送落点选择的非空随机源
     * @param cookieRandom 用于魔法饼干位置选择的非空随机源
     * @return 含初始固定物品和一块随机魔法饼干的世界
     * @throws IllegalArgumentException 随机源为空或配置内容不合法时抛出
     * @throws IllegalStateException 类路径缺少配置文件时抛出
     */
    public static World load(Random portalRandom, Random cookieRandom)
    {
        return build(readClasspathDefinition(), portalRandom, cookieRandom, true);
    }

    /**
     * 从调用方提供的 JSON 读取器加载完整初始世界。
     *
     * @param reader 非空 JSON 字符流，由调用方负责关闭
     * @param portalRandom 用于传送落点选择的非空随机源
     * @param cookieRandom 用于魔法饼干位置选择的非空随机源
     * @return 含初始固定物品和一块随机魔法饼干的世界
     * @throws IllegalArgumentException 读取器为空、随机源为空或配置内容不合法时抛出
     */
    public static World load(Reader reader, Random portalRandom, Random cookieRandom)
    {
        return build(parse(reader), portalRandom, cookieRandom, true);
    }

    /**
     * 从类路径配置文件加载无物品的初始地图结构，使用默认随机源驱动传送。
     *
     * @return 保留全部房间、出口、传送和物品模板但不预置任何物品的世界
     * @throws IllegalArgumentException 配置内容不合法时抛出
     * @throws IllegalStateException 类路径缺少配置文件时抛出
     */
    public static World loadEmpty()
    {
        return loadEmpty(new Random());
    }

    /**
     * 从类路径配置文件加载无物品的初始地图结构。
     *
     * @param portalRandom 用于传送落点选择的非空随机源
     * @return 保留全部房间、出口、传送和物品模板但不预置任何物品的世界
     * @throws IllegalArgumentException 随机源为空或配置内容不合法时抛出
     * @throws IllegalStateException 类路径缺少配置文件时抛出
     */
    public static World loadEmpty(Random portalRandom)
    {
        return build(readClasspathDefinition(), portalRandom, null, false);
    }

    /**
     * 从调用方提供的 JSON 读取器加载无物品的初始地图结构。
     *
     * @param reader 非空 JSON 字符流，由调用方负责关闭
     * @param portalRandom 用于传送落点选择的非空随机源
     * @return 保留全部房间、出口、传送和物品模板但不预置任何物品的世界
     * @throws IllegalArgumentException 读取器为空、随机源为空或配置内容不合法时抛出
     */
    public static World loadEmpty(Reader reader, Random portalRandom)
    {
        return build(parse(reader), portalRandom, null, false);
    }

    /**
     * 读取类路径中的 UTF-8 配置文件并解析为原始定义。
     *
     * @return 解析得到的配置定义
     * @throws IllegalArgumentException 配置内容无法解析时抛出
     * @throws IllegalStateException 类路径缺少配置文件时抛出
     */
    private static WorldDefinition readClasspathDefinition()
    {
        InputStream stream = WorldLoader.class.getResourceAsStream(WORLD_RESOURCE);
        if (stream == null) {
            throw new IllegalStateException("Missing world configuration resource: " + WORLD_RESOURCE);
        }
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return parse(reader);
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to read world configuration: " + WORLD_RESOURCE,
                    exception);
        }
    }

    /**
     * 使用 Gson 解析 JSON 字符流。
     *
     * @param reader JSON 字符流
     * @return 非空的配置定义
     * @throws IllegalArgumentException 读取器为空、内容为空或 JSON 无法解析时抛出
     */
    private static WorldDefinition parse(Reader reader)
    {
        if (reader == null) {
            throw new IllegalArgumentException("world configuration reader must not be null");
        }
        try {
            WorldDefinition definition = new Gson().fromJson(reader, WorldDefinition.class);
            if (definition == null) {
                throw invalid("configuration content must not be empty");
            }
            return definition;
        } catch (JsonParseException exception) {
            throw invalid("cannot parse JSON: " + exception.getMessage());
        }
    }

    /**
     * 校验配置并按需放置初始物品和魔法饼干。
     *
     * @param definition 原始配置定义
     * @param portalRandom 传送随机源
     * @param cookieRandom 饼干随机源，不放置物品时可为空
     * @param placeItems 是否放置固定物品和魔法饼干
     * @return 构造完成的世界实例
     * @throws IllegalArgumentException 随机源为空或配置内容不合法时抛出
     */
    private static World build(WorldDefinition definition, Random portalRandom,
            Random cookieRandom, boolean placeItems)
    {
        if (portalRandom == null) {
            throw new IllegalArgumentException("portalRandom must not be null");
        }
        if (placeItems && cookieRandom == null) {
            throw new IllegalArgumentException("cookieRandom must not be null");
        }
        if (definition.version == null || definition.version.trim().isEmpty()) {
            throw invalid("version must not be blank");
        }
        if (definition.rooms == null || definition.rooms.isEmpty()) {
            throw invalid("rooms must not be empty");
        }
        if (definition.start == null || definition.start.trim().isEmpty()) {
            throw invalid("start room id must not be blank");
        }

        Map<String, WorldDefinition.RoomDefinition> definitionsById = new LinkedHashMap<>();
        Map<String, Item> itemDefinitions = new LinkedHashMap<>();
        Map<String, List<Item>> roomItems = new LinkedHashMap<>();
        for (WorldDefinition.RoomDefinition roomDefinition : definition.rooms) {
            if (roomDefinition == null) {
                throw invalid("room entry must not be null");
            }
            if (roomDefinition.id == null || roomDefinition.id.trim().isEmpty()) {
                throw invalid("room id must not be blank");
            }
            if (definitionsById.containsKey(roomDefinition.id)) {
                throw invalid("duplicate room id: " + roomDefinition.id);
            }
            if (roomDefinition.description == null
                    || roomDefinition.description.trim().isEmpty()) {
                throw invalid("room '" + roomDefinition.id + "' description must not be blank");
            }
            definitionsById.put(roomDefinition.id, roomDefinition);

            List<Item> items = new ArrayList<>();
            if (roomDefinition.items != null) {
                for (WorldDefinition.ItemDefinition itemDefinition : roomDefinition.items) {
                    if (itemDefinition == null) {
                        throw invalid("room '" + roomDefinition.id
                                + "' item entry must not be null");
                    }
                    Item item = createItem(itemDefinition, "room '" + roomDefinition.id + "'");
                    if (itemDefinitions.containsKey(item.getId())) {
                        throw invalid("duplicate item id: " + item.getId());
                    }
                    itemDefinitions.put(item.getId(), item);
                    items.add(item);
                }
            }
            roomItems.put(roomDefinition.id, items);
        }
        if (!definitionsById.containsKey(definition.start)) {
            throw invalid("start room does not exist: " + definition.start);
        }

        String portalId = validatePortalRoom(definition.start, definition.rooms, roomItems);
        validateExits(definition.rooms, definitionsById);

        Item cookieItem = validateCookieItem(definition.cookie, itemDefinitions);
        List<String> cookieCandidates = validateCookieCandidates(
                definition.cookie.candidates, definitionsById, portalId);
        List<String> portalDestinations = validatePortalDestinations(
                portalId, definitionsById);
        validateReachability(
                definition.start, definitionsById, portalDestinations);

        Map<String, Room> rooms = new LinkedHashMap<>();
        for (WorldDefinition.RoomDefinition roomDefinition : definition.rooms) {
            if (roomDefinition.id.equals(portalId)) {
                rooms.put(roomDefinition.id, null);
            } else {
                rooms.put(roomDefinition.id, new Room(roomDefinition.description));
            }
        }
        if (portalId != null) {
            List<Room> destinations = new ArrayList<>();
            for (String destinationId : portalDestinations) {
                destinations.add(rooms.get(destinationId));
            }
            WorldDefinition.RoomDefinition portalDefinition = definitionsById.get(portalId);
            rooms.put(portalId, new PortalRoom(
                    portalDefinition.description, destinations, portalRandom));
        }
        for (WorldDefinition.RoomDefinition roomDefinition : definition.rooms) {
            Room room = rooms.get(roomDefinition.id);
            if (roomDefinition.exits != null) {
                for (Map.Entry<String, String> exit : roomDefinition.exits.entrySet()) {
                    room.setExit(exit.getKey(), rooms.get(exit.getValue()));
                }
            }
            if (placeItems) {
                for (Item item : roomItems.get(roomDefinition.id)) {
                    room.addItem(copyItem(item));
                }
            }
        }
        if (placeItems) {
            Room target = rooms.get(
                    cookieCandidates.get(cookieRandom.nextInt(cookieCandidates.size())));
            target.addItem(copyItem(cookieItem));
        }
        return new World(definition.version, rooms.get(definition.start),
                rooms, itemDefinitions);
    }

    /**
     * 校验传送房间数量不超过一个，并拒绝将其配置为起点、携带物品或设置出口。
     *
     * @param startId 起点房间 ID
     * @param roomDefinitions 全部房间定义
     * @param roomItems 各房间已校验的物品定义列表
     * @return 传送房间 ID，无传送房间时返回 {@code null}
     * @throws IllegalArgumentException 存在多个传送房间、传送房间为起点、含物品或设置出口时抛出
     */
    private static String validatePortalRoom(String startId,
            List<WorldDefinition.RoomDefinition> roomDefinitions,
            Map<String, List<Item>> roomItems)
    {
        String portalId = null;
        WorldDefinition.RoomDefinition portalDefinition = null;
        for (WorldDefinition.RoomDefinition roomDefinition : roomDefinitions) {
            if (roomDefinition.portal != null) {
                if (portalId != null) {
                    throw invalid("multiple portal rooms are not supported: '"
                            + portalId + "', '" + roomDefinition.id + "'");
                }
                portalId = roomDefinition.id;
                portalDefinition = roomDefinition;
            }
        }
        if (portalId == null) {
            return null;
        }
        if (portalId.equals(startId)) {
            throw invalid("portal room '" + portalId + "' cannot be the start room");
        }
        if (!roomItems.get(portalId).isEmpty()) {
            throw invalid("portal room '" + portalId + "' must not contain items");
        }
        if (portalDefinition.exits != null && !portalDefinition.exits.isEmpty()) {
            throw invalid("portal room '" + portalId + "' must not have exits");
        }
        return portalId;
    }

    /**
     * 校验所有出口方向非空且指向已定义房间。
     *
     * @param roomDefinitions 全部房间定义
     * @param definitionsById 稳定房间 ID 到房间定义的映射
     * @throws IllegalArgumentException 方向为空、含空白或目标房间不存在时抛出
     */
    private static void validateExits(List<WorldDefinition.RoomDefinition> roomDefinitions,
            Map<String, WorldDefinition.RoomDefinition> definitionsById)
    {
        for (WorldDefinition.RoomDefinition roomDefinition : roomDefinitions) {
            if (roomDefinition.exits == null) {
                continue;
            }
            for (Map.Entry<String, String> exit : roomDefinition.exits.entrySet()) {
                String direction = exit.getKey();
                String targetId = exit.getValue();
                if (direction == null || direction.trim().isEmpty()) {
                    throw invalid("room '" + roomDefinition.id
                            + "' must not contain a blank exit direction");
                }
                for (int index = 0; index < direction.length(); index++) {
                    if (Character.isWhitespace(direction.charAt(index))) {
                        throw invalid("room '" + roomDefinition.id + "' exit direction '"
                                + direction + "' must not contain whitespace");
                    }
                }
                if (targetId == null || targetId.trim().isEmpty()) {
                    throw invalid("room '" + roomDefinition.id + "' exit '" + direction
                            + "' target must not be blank");
                }
                if (!definitionsById.containsKey(targetId)) {
                    throw invalid("room '" + roomDefinition.id + "' exit '" + direction
                            + "' refers to unknown room: " + targetId);
                }
            }
        }
    }

    /**
     * 校验物品定义并创建不可变物品实例。
     *
     * @param itemDefinition 物品定义
     * @param location 用于异常信息的位置说明
     * @return 创建完成的物品实例
     * @throws IllegalArgumentException 物品 ID 为保留字、描述为空或重量非正时抛出
     */
    private static Item createItem(WorldDefinition.ItemDefinition itemDefinition, String location)
    {
        if (itemDefinition.id == null || itemDefinition.id.trim().isEmpty()) {
            throw invalid(location + " item id must not be blank");
        }
        if ("all".equals(itemDefinition.id)) {
            throw invalid(location + " item id 'all' is reserved for drop all");
        }
        if (itemDefinition.description == null || itemDefinition.description.trim().isEmpty()) {
            throw invalid(location + " item '" + itemDefinition.id
                    + "' description must not be blank");
        }
        try {
            return new Item(itemDefinition.id, itemDefinition.description, itemDefinition.weight);
        } catch (IllegalArgumentException exception) {
            throw invalid(location + " item '" + itemDefinition.id + "': "
                    + exception.getMessage());
        }
    }

    /**
     * 校验魔法饼干定义并将饼干模板加入物品定义映射。
     *
     * @param cookieDefinition 饼干定义
     * @param itemDefinitions 已收集的全局物品定义映射
     * @return 饼干物品模板
     * @throws IllegalArgumentException 饼干定义缺失、ID 或重量不符合约定或 ID 重复时抛出
     */
    private static Item validateCookieItem(WorldDefinition.CookieDefinition cookieDefinition,
            Map<String, Item> itemDefinitions)
    {
        if (cookieDefinition == null) {
            throw invalid("cookie definition must not be null");
        }
        if (!Inventory.MAGIC_COOKIE_ID.equals(cookieDefinition.id)) {
            throw invalid("cookie id must be '" + Inventory.MAGIC_COOKIE_ID + "'");
        }
        if (cookieDefinition.weight != 1) {
            throw invalid("cookie weight must be 1");
        }
        if (cookieDefinition.description == null
                || cookieDefinition.description.trim().isEmpty()) {
            throw invalid("cookie description must not be blank");
        }
        Item cookieItem;
        try {
            cookieItem = new Item(cookieDefinition.id, cookieDefinition.description,
                    cookieDefinition.weight);
        } catch (IllegalArgumentException exception) {
            throw invalid("cookie item: " + exception.getMessage());
        }
        if (itemDefinitions.containsKey(cookieItem.getId())) {
            throw invalid("duplicate item id: " + cookieItem.getId());
        }
        itemDefinitions.put(cookieItem.getId(), cookieItem);
        return cookieItem;
    }

    /**
     * 校验饼干候选房间非空、有序、不重复且均为非传送房间。
     *
     * @param candidates 候选房间 ID 列表
     * @param definitionsById 稳定房间 ID 到房间定义的映射
     * @param portalId 传送房间 ID，无传送房间时为空
     * @return 保持配置顺序的候选房间 ID 列表
     * @throws IllegalArgumentException 候选为空、含未知房间、重复或指向传送房间时抛出
     */
    private static List<String> validateCookieCandidates(List<String> candidates,
            Map<String, WorldDefinition.RoomDefinition> definitionsById, String portalId)
    {
        if (candidates == null || candidates.isEmpty()) {
            throw invalid("cookie candidates must not be empty");
        }
        List<String> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String candidate : candidates) {
            if (candidate == null || candidate.trim().isEmpty()) {
                throw invalid("cookie candidate room id must not be blank");
            }
            if (!definitionsById.containsKey(candidate)) {
                throw invalid("cookie candidate refers to unknown room: " + candidate);
            }
            if (candidate.equals(portalId)) {
                throw invalid("cookie candidate must not be the portal room: " + candidate);
            }
            if (!seen.add(candidate)) {
                throw invalid("duplicate cookie candidate room: " + candidate);
            }
            result.add(candidate);
        }
        return result;
    }

    /**
     * 校验传送房间候选落点非空、有序、不重复且不传送到传送房间自身。
     *
     * @param portalId 传送房间 ID，无传送房间时为空
     * @param definitionsById 稳定房间 ID 到房间定义的映射
     * @return 保持配置顺序的传送落点 ID 列表，无传送房间时为空列表
     * @throws IllegalArgumentException 候选为空、含未知房间、重复或指向传送房间时抛出
     */
    private static List<String> validatePortalDestinations(String portalId,
            Map<String, WorldDefinition.RoomDefinition> definitionsById)
    {
        List<String> result = new ArrayList<>();
        if (portalId == null) {
            return result;
        }
        WorldDefinition.PortalDefinition portalDefinition =
                definitionsById.get(portalId).portal;
        if (portalDefinition.destinations == null || portalDefinition.destinations.isEmpty()) {
            throw invalid("portal room '" + portalId + "' destinations must not be empty");
        }
        Set<String> seen = new HashSet<>();
        for (String destination : portalDefinition.destinations) {
            if (destination == null || destination.trim().isEmpty()) {
                throw invalid("portal destination room id must not be blank");
            }
            if (!definitionsById.containsKey(destination)) {
                throw invalid("portal destination refers to unknown room: " + destination);
            }
            if (destination.equals(portalId)) {
                throw invalid("portal room '" + portalId
                        + "' must not teleport to itself");
            }
            if (!seen.add(destination)) {
                throw invalid("duplicate portal destination: " + destination);
            }
            result.add(destination);
        }
        return result;
    }

    /**
     * 校验从起点沿普通出口和传送落点可以到达全部房间。
     *
     * @param startId 起点房间 ID
     * @param definitionsById 稳定房间 ID 到房间定义的映射
     * @param portalDestinations 传送落点 ID 列表
     * @throws IllegalArgumentException 存在不可达房间时抛出
     */
    private static void validateReachability(String startId,
            Map<String, WorldDefinition.RoomDefinition> definitionsById,
            List<String> portalDestinations)
    {
        Set<String> visited = new HashSet<>();
        Deque<String> pending = new ArrayDeque<>();
        visited.add(startId);
        pending.add(startId);
        while (!pending.isEmpty()) {
            String currentId = pending.removeFirst();
            WorldDefinition.RoomDefinition roomDefinition = definitionsById.get(currentId);
            if (roomDefinition.exits != null) {
                for (String targetId : roomDefinition.exits.values()) {
                    if (visited.add(targetId)) {
                        pending.addLast(targetId);
                    }
                }
            }
            if (roomDefinition.portal != null) {
                for (String destination : portalDestinations) {
                    if (visited.add(destination)) {
                        pending.addLast(destination);
                    }
                }
            }
        }
        List<String> unreachable = new ArrayList<>();
        for (String roomId : definitionsById.keySet()) {
            if (!visited.contains(roomId)) {
                unreachable.add(roomId);
            }
        }
        if (!unreachable.isEmpty()) {
            throw invalid("unreachable rooms: " + unreachable);
        }
    }

    /**
     * 复制不可变物品作为放置到房间中的实例，避免模板与房间物品共享引用。
     *
     * @param item 待复制的物品模板
     * @return 具有相同标识、描述和重量的新物品实例
     */
    private static Item copyItem(Item item)
    {
        return new Item(item.getId(), item.getDescription(), item.getWeight());
    }

    /**
     * 创建带统一前缀的非法配置异常。
     *
     * @param message 具体错误说明
     * @return 带配置错误前缀的异常对象
     */
    private static IllegalArgumentException invalid(String message)
    {
        return new IllegalArgumentException("Invalid world configuration: " + message);
    }
}
