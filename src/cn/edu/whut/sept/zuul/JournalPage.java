package cn.edu.whut.sept.zuul;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 手册的只读页面。只复制标识、数值和不可变物品，不持有可变的房间与玩家。 */
final class JournalPage
{
    /** 当前所在的普通房间。 */
    final String room;
    /** 各地点按方向索引的出口，传送室只标出入口，不预先抽取落点。 */
    final Map<String, Map<String, String>> routes;
    /** 当前房间的地面物品，保留摆放顺序。 */
    final List<Item> floor;
    /** 背包内物品。 */
    final List<Item> bag;
    /** 当前负重。 */
    final long weight;
    /** 当前负重上限。 */
    final long limit;
    /** 是否还能原路返回。 */
    final boolean canBack;
    /** 移动时是否提示地面物品。 */
    final boolean detail;

    /**
     * @param world 本局地图
     * @param player 当前玩家
     * @param detail 物品提示偏好
     */
    JournalPage(World world, Player player, boolean detail)
    {
        Map<String, Map<String, String>> graph = new LinkedHashMap<>();
        world.getRooms().forEach((id, location) -> {
            Map<String, String> exits = new LinkedHashMap<>();
            location.getExits().forEach((direction, target) ->
                    exits.put(direction, world.getRoomId(target)));
            graph.put(id, Map.copyOf(exits));
        });
        routes = Collections.unmodifiableMap(graph);
        room = world.getRoomId(player.getCurrentRoom());
        floor = List.copyOf(player.getCurrentRoom().getItems().values());
        Inventory inventory = player.getInventory();
        bag = List.copyOf(inventory.getItems().values());
        weight = inventory.getTotalWeight();
        limit = inventory.getWeightLimit();
        canBack = player.hasHistory();
        this.detail = detail;
    }

    /** @return 当前实际开放的方向和目标 */
    Map<String, String> exits()
    {
        return routes.get(room);
    }
}
