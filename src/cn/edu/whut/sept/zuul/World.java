package cn.edu.whut.sept.zuul;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 一个游戏世界的数据集合，保存配置版本、起点、按稳定 ID 索引的房间
 * 以及全局物品定义模板，每个实例拥有独立的可变房间状态。
 */
public class World
{
    /** 配置版本。 */
    private final String version;
    /** 玩家起点房间。 */
    private final Room startRoom;
    /** 稳定房间 ID 到房间对象的只读映射，保留配置顺序。 */
    private final Map<String, Room> rooms;
    /** 房间对象反向查询稳定 ID 的身份映射。 */
    private final Map<Room, String> roomIds;
    /** 全局唯一的物品 ID 到物品定义模板的只读映射，包含魔法饼干。 */
    private final Map<String, Item> itemDefinitions;

    /**
     * 创建世界实例并建立只读查询索引。
     *
     * @param version 非空配置版本
     * @param startRoom 非空起点房间
     * @param rooms 按配置顺序排列的稳定 ID 到房间映射
     * @param itemDefinitions 包含魔法饼干在内的全局唯一物品定义映射
     */
    World(String version, Room startRoom, Map<String, Room> rooms,
            Map<String, Item> itemDefinitions)
    {
        this.version = version;
        this.startRoom = startRoom;
        this.rooms = Collections.unmodifiableMap(new LinkedHashMap<>(rooms));
        this.roomIds = new IdentityHashMap<>();
        for (Map.Entry<String, Room> entry : this.rooms.entrySet()) {
            roomIds.put(entry.getValue(), entry.getKey());
        }
        this.itemDefinitions = Collections.unmodifiableMap(new LinkedHashMap<>(itemDefinitions));
    }

    /**
     * 按稳定 ID 查询房间。
     *
     * @param id 房间稳定 ID
     * @return 对应房间，ID 为空或不存在时返回 {@code null}
     */
    public Room getRoom(String id)
    {
        return rooms.get(id);
    }

    /**
     * 反查房间对象的稳定 ID。
     *
     * @param room 待反查的房间对象
     * @return 对应稳定 ID，房间为空或不属于本世界时返回 {@code null}
     */
    public String getRoomId(Room room)
    {
        if (room == null) {
            return null;
        }
        return roomIds.get(room);
    }

    /**
     * 获取全部房间的只读视图，顺序与配置中的房间数组一致。
     *
     * @return 稳定 ID 到房间的不可修改映射
     */
    public Map<String, Room> getRooms()
    {
        return rooms;
    }

    /**
     * 获取全部物品定义模板的只读视图，包含魔法饼干。
     *
     * @return 全局唯一物品 ID 到物品定义的不可修改映射
     */
    public Map<String, Item> getItemDefinitions()
    {
        return itemDefinitions;
    }

    /**
     * 按标识查询物品定义模板。
     *
     * @param id 物品标识
     * @return 对应物品定义，不存在时返回 {@code null}
     */
    public Item getItemDefinition(String id)
    {
        return itemDefinitions.get(id);
    }

    /**
     * 获取玩家起点房间。
     *
     * @return 起点房间
     */
    public Room getStartRoom()
    {
        return startRoom;
    }

    /**
     * 获取起点房间的稳定 ID。
     *
     * @return 起点房间 ID
     */
    public String getStartRoomId()
    {
        return roomIds.get(startRoom);
    }

    /**
     * 获取配置版本。
     *
     * @return 配置版本字符串
     */
    public String getVersion()
    {
        return version;
    }
}
