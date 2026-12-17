package cn.edu.whut.sept.zuul;

import java.util.List;
import java.util.Map;

/**
 * 与 {@code world.json} 结构对应的配置数据模型，仅用于 Gson 反序列化。
 */
final class WorldDefinition
{
    /** 配置版本。 */
    String version;
    /** 起点房间的稳定 ID。 */
    String start;
    /** 房间定义数组。 */
    List<RoomDefinition> rooms;
    /** 魔法饼干定义及其有序候选房间。 */
    CookieDefinition cookie;

    /** 单个房间的定义。 */
    static final class RoomDefinition
    {
        /** 房间稳定 ID。 */
        String id;
        /** 房间位置描述。 */
        String description;
        /** 方向到目标房间 ID 的单向出口映射。 */
        Map<String, String> exits;
        /** 房间初始物品定义数组。 */
        List<ItemDefinition> items;
        /** 传送配置，普通房间为空引用。 */
        PortalDefinition portal;
    }

    /** 单个物品的定义。 */
    static final class ItemDefinition
    {
        /** 全局唯一物品 ID。 */
        String id;
        /** 物品描述。 */
        String description;
        /** 物品正整数重量。 */
        int weight;
    }

    /** 传送房间的配置。 */
    static final class PortalDefinition
    {
        /** 按固定顺序排列的传送候选房间 ID 数组。 */
        List<String> destinations;
    }

    /** 魔法饼干及其候选房间的配置。 */
    static final class CookieDefinition
    {
        /** 饼干物品 ID，必须为 {@code cookie}。 */
        String id;
        /** 饼干描述。 */
        String description;
        /** 饼干重量，必须为 1。 */
        int weight;
        /** 按固定顺序排列的候选房间 ID 数组。 */
        List<String> candidates;
    }
}
