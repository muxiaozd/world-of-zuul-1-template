package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 集中处理物品命令的物品拾取、放下和列表展示，并提供用法提示。
 */
final class ItemCommands
{
    /** 物品命令的用法提示。 */
    private static final String USAGE_HINT =
            "Item commands: take <id>, drop <id>, drop all, items, eat cookie.";

    /** 执行物品命令的当前玩家。 */
    private final Player player;

    /**
     * 创建绑定到指定玩家的物品命令处理器。
     *
     * @param player 当前玩家，不能为 {@code null}
     * @throws IllegalArgumentException 玩家为空引用时抛出
     */
    ItemCommands(Player player)
    {
        if (player == null) {
            throw new IllegalArgumentException("player must not be null");
        }
        this.player = player;
    }

    /**
     * 获取物品命令的用法提示。
     *
     * @return 物品命令用法提示文本
     */
    static String usageHint()
    {
        return USAGE_HINT;
    }

    /**
     * 处理 {@code take} 命令，把当前房间中指定标识的物品移入背包。
     * 缺少参数、物品不存在、标识重复或超出负重上限时拒绝且不改变任何状态。
     *
     * @param command 第二个词表示物品标识的拾取命令
     * @return 拾取成功提示或错误提示
     */
    CommandResult take(Command command)
    {
        if (!command.hasSecondWord()) {
            return new CommandResult("Take what? Usage: take <id>", false);
        }
        String id = command.getSecondWord();
        Room room = player.getCurrentRoom();
        Item item = room.getItem(id);
        if (item == null) {
            return new CommandResult("There is no item here with id: " + id, false);
        }
        Inventory inventory = player.getInventory();
        if (inventory.contains(id)) {
            return new CommandResult("You already have an item with id: " + id, false);
        }
        if (!inventory.canAdd(item)) {
            return new CommandResult("Too heavy! You cannot carry " + id
                    + " (weight " + item.getWeight() + "). Current weight "
                    + inventory.getTotalWeight() + ", limit "
                    + inventory.getWeightLimit() + ".", false);
        }
        room.removeItem(id);
        inventory.addItem(item);
        return new CommandResult("You take " + id + ".", false);
    }

    /**
     * 处理 {@code drop} 命令，把指定物品或背包中全部物品放入当前房间。
     * 缺少参数、未携带、空背包或房间标识冲突时拒绝且不改变状态。
     *
     * @param command 参数为物品标识或 {@code all} 的放下命令
     * @return 放下成功提示或错误提示
     */
    CommandResult drop(Command command)
    {
        if (!command.hasSecondWord()) {
            return new CommandResult("Drop what? Usage: drop <id> or drop all", false);
        }
        String id = command.getSecondWord();
        if ("all".equals(id)) {
            return dropAllItems();
        }
        Inventory inventory = player.getInventory();
        Item item = inventory.getItem(id);
        if (item == null) {
            return new CommandResult("You are not carrying an item with id: " + id, false);
        }
        Room room = player.getCurrentRoom();
        if (room.getItem(id) != null) {
            return new CommandResult(
                    "Cannot drop " + id + ": the room already has an item with that id.", false);
        }
        inventory.removeItem(id);
        room.addItem(item);
        return new CommandResult("You drop " + id + ".", false);
    }

    /**
     * 处理 {@code eat} 命令，只允许食用背包中的魔法饼干。
     * 缺少参数、标识不是 cookie、饼干仍在地上、未携带、重复食用或容量无法安全增加时
     * 拒绝执行且不改变任何状态；成功后移除饼干、减少 1 点重量并提示新的负重上限。
     *
     * @param command 第二个词表示物品标识的食用命令
     * @return 食用成功及新上限提示，或明确的错误提示
     */
    CommandResult eat(Command command)
    {
        if (!command.hasSecondWord()) {
            return new CommandResult("Eat what? Usage: eat cookie", false);
        }
        String id = command.getSecondWord();
        if (!Inventory.MAGIC_COOKIE_ID.equals(id)) {
            return new CommandResult("You can only eat cookie.", false);
        }
        Inventory inventory = player.getInventory();
        if (!inventory.contains(id)) {
            if (player.getCurrentRoom().getItem(id) != null) {
                return new CommandResult("You are not carrying the cookie. "
                        + "It is on the ground here; take it before eating.", false);
            }
            return new CommandResult("You are not carrying a cookie to eat.", false);
        }
        if (!inventory.eatMagicCookie()) {
            return new CommandResult(
                    "The magic cookie cannot increase your weight limit any further.", false);
        }
        return new CommandResult("You eat the magic cookie. "
                + "Your backpack weight limit is now " + inventory.getWeightLimit() + ".", false);
    }

    /**
     * 把背包中的全部物品移入当前房间；任一标识冲突时整批拒绝。
     * 空背包给出明确反馈。
     *
     * @return 批量放下提示、空背包提示或冲突提示
     */
    private CommandResult dropAllItems()
    {
        Inventory inventory = player.getInventory();
        if (inventory.getItems().isEmpty()) {
            return new CommandResult("Your backpack is empty. There is nothing to drop.", false);
        }
        Room room = player.getCurrentRoom();
        for (Item item : inventory.getItems().values()) {
            if (room.getItem(item.getId()) != null) {
                return new CommandResult("Cannot drop all: the room already has an item with id: "
                        + item.getId(), false);
            }
        }
        List<Item> carriedItems = new ArrayList<>(inventory.getItems().values());
        for (Item item : carriedItems) {
            inventory.removeItem(item.getId());
            room.addItem(item);
        }
        return new CommandResult("You drop all items.", false);
    }

    /**
     * 处理无参 {@code items} 命令，列出当前房间和背包的物品明细、各自总重与背包负重上限。
     *
     * @param command 物品列表命令，附带参数时拒绝执行
     * @return 物品明细、总重、负重上限和用法提示，或参数错误提示
     */
    CommandResult items(Command command)
    {
        if (command.hasSecondWord()) {
            return new CommandResult("Items what?", false);
        }
        Room room = player.getCurrentRoom();
        Inventory inventory = player.getInventory();
        StringBuilder message = new StringBuilder();
        message.append("Room items:\n");
        appendItemDetails(message, room.getItems(), "There are no items in this room.");
        message.append("Room total weight: ").append(room.getTotalWeight()).append('\n');
        message.append("Backpack items:\n");
        appendItemDetails(message, inventory.getItems(), "Your backpack is empty.");
        message.append("Backpack total weight: ").append(inventory.getTotalWeight()).append('\n');
        message.append("Backpack weight limit: ").append(inventory.getWeightLimit()).append('\n');
        message.append(USAGE_HINT);
        return new CommandResult(message.toString(), false);
    }

    /**
     * 向消息追加一组物品的明细，集合为空时追加明确提示。
     *
     * @param message 接收文本的消息构造器
     * @param items 标识到物品的映射
     * @param emptyMessage 集合为空时的提示文本
     */
    private static void appendItemDetails(
            StringBuilder message, Map<String, Item> items, String emptyMessage)
    {
        if (items.isEmpty()) {
            message.append("  ").append(emptyMessage).append('\n');
            return;
        }
        for (Item item : items.values()) {
            message.append("  ").append(item.getDetails()).append('\n');
        }
    }
}
