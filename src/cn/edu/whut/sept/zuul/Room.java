package cn.edu.whut.sept.zuul;

import java.util.Collections;
import java.util.Set;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** 地图上的一个地点，每个出口按方向指向另一个房间。 */
public class Room
{
    /** 用于拼接位置提示的短语。 */
    private String description;
    /** 从方向名到目标房间的单向映射。 */
    private HashMap<String, Room> exits;
    /** 按标识保存房间内物品的映射，保留放入顺序且标识不可覆盖。 */
    private final Map<String, Item> items;

    /**
     * 创建尚未设置出口的房间。
     *
     * @param description 房间的位置描述
     */
    public Room(String description)
    {
        this.description = description;
        exits = new HashMap<>();
        items = new LinkedHashMap<>();
    }

    /**
     * 向房间放入一件物品，已有相同标识时拒绝覆盖。
     *
     * @param item 要放入的物品
     * @throws IllegalArgumentException 物品为空或标识已存在时抛出
     */
    public void addItem(Item item)
    {
        if (item == null) {
            throw new IllegalArgumentException("item must not be null");
        }
        if (items.containsKey(item.getId())) {
            throw new IllegalArgumentException("item id already exists: " + item.getId());
        }
        items.put(item.getId(), item);
    }

    /**
     * 按标识查询房间内的物品。
     *
     * @param id 物品标识
     * @return 对应物品，不存在时返回 {@code null}
     */
    public Item getItem(String id)
    {
        return items.get(id);
    }

    /**
     * 按标识移出房间内的物品，供后续物品转移使用。
     *
     * @param id 物品标识
     * @return 被移出的物品，不存在时返回 {@code null}
     */
    public Item removeItem(String id)
    {
        return items.remove(id);
    }

    /**
     * 获取房间内物品的只读视图。
     *
     * @return 标识到物品的不可修改映射
     */
    public Map<String, Item> getItems()
    {
        return Collections.unmodifiableMap(items);
    }

    /**
     * 计算房间内全部物品的总重量。
     *
     * @return 以 long 表示的总重量，空房间为 0
     */
    public long getTotalWeight()
    {
        return Item.totalWeight(items.values());
    }

    /**
     * 读取实际出口，供地图按世界配置绘制路线。
     *
     * @return 不允许增删出口的视图
     */
    Map<String, Room> getExits()
    {
        return Collections.unmodifiableMap(exits);
    }

    /**
     * 设置一个单向出口。同一方向重复设置时覆盖原目标，反向出口需另行设置。
     *
     * @param direction 离开当前房间的方向
     * @param neighbor 沿该方向到达的房间
     */
    public void setExit(String direction, Room neighbor)
    {
        exits.put(direction, neighbor);
    }

    /**
     * 读取房间的简短描述。
     *
     * @return 不含出口信息的位置短语
     */
    public String getShortDescription()
    {
        return description;
    }

    /**
     * 生成抵达房间时的提示。
     *
     * @return 分两行显示的当前位置与出口列表
     */
    public String getLongDescription()
    {
        return "You are " + description + ".\n" + getExitString();
    }

    /**
     * 生成包含房间信息、出口和全部物品详情的查看描述。
     *
     * @return 当前房间、出口以及物品标识、描述和重量信息
     */
    public String getLongDescriptionWithItems()
    {
        return getLongDescription() + "\n" + getItemString();
    }

    /**
     * 列出房间内所有物品的标识、描述和重量，空房给出明确提示。
     *
     * @return 物品列表或空房提示文本
     */
    private String getItemString()
    {
        if (items.isEmpty()) {
            return "There are no items in this room.";
        }
        StringBuilder descriptionBuilder = new StringBuilder("Items:");
        for (Item item : items.values()) {
            descriptionBuilder.append("\n  ").append(item.getDetails());
        }
        return descriptionBuilder.toString();
    }

    /**
     * 列出可用方向，顺序由散列表的迭代次序决定。
     *
     * @return 以 {@code Exits:} 开头的出口信息
     */
    private String getExitString()
    {
        String returnString = "Exits:";
        Set<String> keys = exits.keySet();
        for(String exit : keys) {
            returnString += " " + exit;
        }
        return returnString;
    }

    /**
     * 查询指定方向的目标，不改变玩家位置。
     *
     * @param direction 要查询的方向
     * @return 对应的房间，未设置出口时返回 {@code null}
     */
    public Room getExit(String direction)
    {
        return exits.get(direction);
    }

    /**
     * 确定进入房间后实际抵达的位置。普通房间返回自身，传送房间可覆写为随机目的地。
     *
     * @return 实际抵达的房间，默认返回当前房间
     */
    public Room resolveArrival()
    {
        return this;
    }
}
