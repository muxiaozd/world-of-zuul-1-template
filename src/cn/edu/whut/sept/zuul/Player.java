package cn.edu.whut.sept.zuul;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * 玩家，保存非空姓名、当前所在房间和独立的访问历史栈。
 */
public class Player
{
    /** 玩家姓名。 */
    private final String name;
    /** 玩家当前所在房间。 */
    private Room currentRoom;
    /** 玩家移动前所在房间构成的历史栈，栈顶为最近一次出发点。 */
    private final Deque<Room> history;
    /** 玩家独立拥有的背包。 */
    private Inventory inventory;

    /**
     * 创建位于指定房间的玩家。
     *
     * @param name 非空且不全为空白的玩家姓名
     * @param currentRoom 玩家初始所在房间
     * @throws IllegalArgumentException 姓名或房间不合法时抛出
     */
    public Player(String name, Room currentRoom)
    {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (currentRoom == null) {
            throw new IllegalArgumentException("currentRoom must not be null");
        }
        this.name = name;
        this.currentRoom = currentRoom;
        this.history = new ArrayDeque<>();
        this.inventory = new Inventory();
    }

    /**
     * 读取玩家姓名。
     *
     * @return 玩家姓名
     */
    public String getName()
    {
        return name;
    }

    /**
     * 读取玩家当前所在房间。
     *
     * @return 当前房间
     */
    public Room getCurrentRoom()
    {
        return currentRoom;
    }

    /**
     * 移动到目标房间，并把出发房间压入历史栈。
     *
     * @param nextRoom 要进入的房间
     * @throws IllegalArgumentException 目标房间为空时抛出
     */
    public void moveTo(Room nextRoom)
    {
        if (nextRoom == null) {
            throw new IllegalArgumentException("nextRoom must not be null");
        }
        history.push(currentRoom);
        currentRoom = nextRoom;
    }

    /**
     * 判断历史栈中是否还有可回退的房间。
     *
     * @return 存在历史房间时返回 {@code true}
     */
    public boolean hasHistory()
    {
        return !history.isEmpty();
    }

    /**
     * 回退到历史栈顶房间，不把当前房间反向压栈。
     *
     * @return 回退后的当前房间，历史栈为空时返回 {@code null}
     */
    public Room back()
    {
        if (history.isEmpty()) {
            return null;
        }
        currentRoom = history.pop();
        return currentRoom;
    }

    /**
     * 获取访问历史栈的只读视图，顺序为从栈顶到栈底。
     *
     * @return 不可修改的历史房间列表
     */
    public List<Room> getHistory()
    {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }

    /**
     * 获取玩家独立拥有的背包。
     *
     * @return 当前玩家的背包对象
     */
    public Inventory getInventory()
    {
        return inventory;
    }

    /**
     * 使用校验后的历史房间和背包替换当前历史与背包，用于读档时重建玩家状态。
     *
     * @param historyRooms 从栈顶到栈底排列的历史房间列表
     * @param restoredInventory 已按存档重建的背包
     * @throws IllegalArgumentException 参数为空或历史列表包含空元素时抛出
     */
    void restoreState(List<Room> historyRooms, Inventory restoredInventory)
    {
        if (historyRooms == null) {
            throw new IllegalArgumentException("historyRooms must not be null");
        }
        if (restoredInventory == null) {
            throw new IllegalArgumentException("restoredInventory must not be null");
        }
        for (Room room : historyRooms) {
            if (room == null) {
                throw new IllegalArgumentException("history room must not be null");
            }
        }
        history.clear();
        for (int index = historyRooms.size() - 1; index >= 0; index--) {
            history.push(historyRooms.get(index));
        }
        inventory = restoredInventory;
    }
}
