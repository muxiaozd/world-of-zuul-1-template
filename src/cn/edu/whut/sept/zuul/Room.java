package cn.edu.whut.sept.zuul;

import java.util.Set;
import java.util.HashMap;

/** 地图上的一个地点，每个出口按方向指向另一个房间。 */
public class Room
{
    /** 用于拼接位置提示的短语。 */
    private String description;
    /** 从方向名到目标房间的单向映射。 */
    private HashMap<String, Room> exits;

    /**
     * 创建尚未设置出口的房间。
     *
     * @param description 房间的位置描述
     */
    public Room(String description)
    {
        this.description = description;
        exits = new HashMap<>();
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
}


