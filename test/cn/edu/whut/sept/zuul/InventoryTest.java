package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 背包、物品转移和物品列表命令的测试。
 */
class InventoryTest {

    /**
     * 验证校门向南取书、满载取钥匙超重、丢书取钥匙、连续回退及 drop all 的完整流程。
     */
    @Test
    @DisplayName("LocalGameService：取书满载超重后丢书取钥匙，连续回退并 drop all")
    void fullItemTransferScenario() {
        LocalGameService service = new LocalGameService();
        Player player = service.getPlayer();
        Inventory inventory = player.getInventory();

        assertEquals(5L, inventory.getWeightLimit());
        assertEquals(0L, inventory.getTotalWeight());
        assertTrue(inventory.getItems().isEmpty());

        service.execute("go south");
        Room lab = player.getCurrentRoom();
        Item book = lab.getItem("book");
        Item laptop = lab.getItem("laptop");
        assertNotNull(book);
        assertNotNull(laptop);

        assertTrue(service.execute("take book").getDisplayText().contains("You take book"));
        assertSame(book, inventory.getItem("book"));
        assertNull(lab.getItem("book"));

        assertTrue(service.execute("take laptop").getDisplayText().contains("You take laptop"));
        assertSame(laptop, inventory.getItem("laptop"));
        assertEquals(5L, inventory.getTotalWeight());

        String labItems = service.execute("items").getDisplayText();
        assertTrue(labItems.contains("Room items:"));
        assertTrue(labItems.contains("Room total weight:"));
        assertTrue(labItems.contains("Backpack items:"));
        assertTrue(labItems.contains("book"));
        assertTrue(labItems.contains("a computing textbook"));
        assertTrue(labItems.contains("weight 2"));
        assertTrue(labItems.contains("laptop"));
        assertTrue(labItems.contains("a portable computer"));
        assertTrue(labItems.contains("weight 3"));
        assertTrue(labItems.contains("Backpack total weight: 5"));
        assertTrue(labItems.contains("Backpack weight limit: 5"));
        assertTrue(labItems.contains("take <id>"));

        service.execute("go east");
        Room office = player.getCurrentRoom();
        Item key = office.getItem("key");
        assertNotNull(key);
        int historySize = player.getHistory().size();
        assertEquals(2, historySize);

        String overweight = service.execute("take key").getDisplayText();
        assertTrue(overweight.contains("Too heavy!"));
        assertSame(key, office.getItem("key"));
        assertNull(inventory.getItem("key"));
        assertEquals(5L, inventory.getTotalWeight());
        assertEquals(historySize, player.getHistory().size());

        assertTrue(service.execute("drop book").getDisplayText().contains("You drop book"));
        assertSame(book, office.getItem("book"));
        assertNull(inventory.getItem("book"));
        assertEquals(3L, inventory.getTotalWeight());

        assertTrue(service.execute("take key").getDisplayText().contains("You take key"));
        assertSame(key, inventory.getItem("key"));
        assertNull(office.getItem("key"));
        assertEquals(4L, inventory.getTotalWeight());

        String officeItems = service.execute("items").getDisplayText();
        assertTrue(officeItems.contains("book"));
        assertTrue(officeItems.contains("a computing textbook"));
        assertTrue(officeItems.contains("weight 2"));
        assertTrue(officeItems.contains("key"));
        assertTrue(officeItems.contains("a small brass key"));
        assertTrue(officeItems.contains("weight 1"));
        assertTrue(officeItems.contains("Backpack total weight: 4"));
        assertTrue(officeItems.contains("Backpack weight limit: 5"));
        assertEquals(historySize, player.getHistory().size());

        assertTrue(service.execute("back").getDisplayText()
                .contains("You are in a computing lab."));
        assertTrue(service.execute("back").getDisplayText()
                .contains("You are outside the main entrance of the university."));
        assertTrue(service.execute("back").getDisplayText().contains("nowhere to go back to"));
        assertSame(laptop, inventory.getItem("laptop"));
        assertSame(key, inventory.getItem("key"));
        assertSame(book, office.getItem("book"));
        assertTrue(player.getHistory().isEmpty());

        Room outside = player.getCurrentRoom();
        assertTrue(service.execute("drop all").getDisplayText().contains("You drop all items."));
        assertTrue(inventory.getItems().isEmpty());
        assertEquals(0L, inventory.getTotalWeight());
        assertSame(laptop, outside.getItem("laptop"));
        assertSame(key, outside.getItem("key"));
        assertSame(book, office.getItem("book"));

        String emptyDrop = service.execute("drop all").getDisplayText();
        assertTrue(emptyDrop.contains("empty"));
        assertTrue(inventory.getItems().isEmpty());

        String afterDrop = service.execute("items").getDisplayText();
        assertTrue(afterDrop.contains("Your backpack is empty."));
        assertTrue(afterDrop.contains("Backpack total weight: 0"));
    }

    /**
     * 验证缺参、未知物品、重复标识和非法参数均被拒绝且不改变状态与历史。
     */
    @Test
    @DisplayName("LocalGameService：缺参、未知物品和重复标识拒绝且不改变状态")
    void invalidTakeAndDropRequestsKeepState() {
        LocalGameService service = new LocalGameService();
        Player player = service.getPlayer();
        Inventory inventory = player.getInventory();
        Room start = player.getCurrentRoom();

        String takeMissing = service.execute("take").getDisplayText();
        assertTrue(takeMissing.contains("Take what?"));
        assertTrue(takeMissing.contains("take <id>"));
        String dropMissing = service.execute("drop").getDisplayText();
        assertTrue(dropMissing.contains("Drop what?"));
        assertTrue(dropMissing.contains("drop <id>"));
        String itemsExtra = service.execute("items extra").getDisplayText();
        assertTrue(itemsExtra.contains("Items what?"));

        assertTrue(service.execute("take ghost").getDisplayText().contains("no item"));
        assertTrue(service.execute("drop ghost").getDisplayText().contains("not carrying"));
        assertTrue(inventory.getItems().isEmpty());

        Item carried = new Item("book", "a carried textbook", 1);
        Item inRoom = new Item("book", "a room textbook", 1);
        inventory.addItem(carried);
        start.addItem(inRoom);
        String duplicate = service.execute("take book").getDisplayText();
        assertTrue(duplicate.contains("already have"));
        assertSame(carried, inventory.getItem("book"));
        assertSame(inRoom, start.getItem("book"));
        assertEquals(1, inventory.getItems().size());
        assertTrue(player.getHistory().isEmpty());
    }

    /**
     * 验证单件放下冲突和批量放下冲突都整批拒绝，原有物品不被覆盖。
     */
    @Test
    @DisplayName("LocalGameService：drop 与 drop all 遇到标识冲突时原子拒绝")
    void dropConflictsAreRejectedAtomically() {
        LocalGameService service = new LocalGameService();
        Player player = service.getPlayer();
        Inventory inventory = player.getInventory();

        service.execute("go south");
        assertTrue(service.execute("take book").getDisplayText().contains("You take book"));
        assertTrue(service.execute("take laptop").getDisplayText().contains("You take laptop"));
        Item book = inventory.getItem("book");
        Item laptop = inventory.getItem("laptop");
        service.execute("back");
        Room outside = player.getCurrentRoom();

        Item existingBook = new Item("book", "an existing room book", 1);
        outside.addItem(existingBook);
        assertTrue(service.execute("drop book").getDisplayText().contains("Cannot drop"));
        assertSame(book, inventory.getItem("book"));
        assertSame(existingBook, outside.getItem("book"));
        assertEquals(2, inventory.getItems().size());

        assertSame(existingBook, outside.removeItem("book"));
        Item existingLaptop = new Item("laptop", "an existing room laptop", 1);
        outside.addItem(existingLaptop);
        assertTrue(service.execute("drop all").getDisplayText().contains("Cannot drop all"));
        assertSame(book, inventory.getItem("book"));
        assertSame(laptop, inventory.getItem("laptop"));
        assertNull(outside.getItem("book"));
        assertSame(existingLaptop, outside.getItem("laptop"));
        assertTrue(player.getHistory().isEmpty());
    }

    /**
     * 验证背包只读视图不可修改，且两个本地游戏服务的背包互相隔离。
     */
    @Test
    @DisplayName("Inventory：只读视图不可修改，两局背包互相隔离")
    void inventoryViewIsReadOnlyAndGamesAreIsolated() {
        LocalGameService first = new LocalGameService();
        LocalGameService second = new LocalGameService();
        Inventory firstInventory = first.getPlayer().getInventory();
        Inventory secondInventory = second.getPlayer().getInventory();
        assertNotSame(firstInventory, secondInventory);

        assertThrows(UnsupportedOperationException.class,
                () -> firstInventory.getItems().put("key", new Item("key", "a key", 1)));
        assertThrows(UnsupportedOperationException.class,
                () -> firstInventory.getItems().remove("key"));
        assertThrows(UnsupportedOperationException.class,
                () -> firstInventory.getItems().clear());

        first.execute("go south");
        assertTrue(first.execute("take book").getDisplayText().contains("You take book"));
        assertNotNull(firstInventory.getItem("book"));
        assertTrue(secondInventory.getItems().isEmpty());

        second.execute("go south");
        Item secondBook = second.getPlayer().getCurrentRoom().getItem("book");
        assertNotNull(secondBook);
        assertTrue(second.execute("take book").getDisplayText().contains("You take book"));
        assertSame(secondBook, secondInventory.getItem("book"));
        assertNotSame(firstInventory.getItem("book"), secondInventory.getItem("book"));
        assertEquals(1, secondInventory.getItems().size());
    }

    /**
     * 验证独立房间与背包的空集合总重为 0、精确总重和刚好达到上限的边界。
     */
    @Test
    @DisplayName("Room 与 Inventory：空集合总重为 0，精确总重且刚好满载允许")
    void emptyAndExactWeightTotals() {
        Room room = new Room("store room");
        assertEquals(0L, room.getTotalWeight());
        assertTrue(room.getLongDescriptionWithItems().contains("There are no items in this room."));
        room.addItem(new Item("first", "first item", 2));
        room.addItem(new Item("second", "second item", 3));
        assertEquals(5L, room.getTotalWeight());
        String details = room.getLongDescriptionWithItems();
        assertTrue(details.contains("first"));
        assertTrue(details.contains("first item"));
        assertTrue(details.contains("weight 2"));
        assertTrue(details.contains("second"));
        assertTrue(details.contains("second item"));
        assertTrue(details.contains("weight 3"));

        Inventory inventory = new Inventory();
        assertEquals(5L, inventory.getWeightLimit());
        assertEquals(0L, inventory.getTotalWeight());
        assertTrue(inventory.canAdd(new Item("exact", "exact fill", 5)));
        inventory.addItem(new Item("exact", "exact fill", 5));
        assertEquals(5L, inventory.getTotalWeight());
        assertFalse(inventory.canAdd(new Item("extra", "one too many", 1)));
        assertThrows(IllegalArgumentException.class,
                () -> inventory.addItem(new Item("extra", "one too many", 1)));
        assertEquals(1, inventory.getItems().size());
        assertThrows(IllegalArgumentException.class, () -> new Inventory(0));
        assertThrows(IllegalArgumentException.class, () -> new Inventory(-1));
    }

    /**
     * 验证大重量求和和容量判断使用 long，不会发生 int 溢出。
     */
    @Test
    @DisplayName("Inventory 与 Room：大重量求和与容量判断不发生溢出")
    void largeWeightsDoNotOverflow() {
        long threeItems = 3L * Integer.MAX_VALUE;
        Inventory inventory = new Inventory(threeItems);
        assertTrue(inventory.canAdd(new Item("alpha", "heavy alpha", Integer.MAX_VALUE)));
        inventory.addItem(new Item("alpha", "heavy alpha", Integer.MAX_VALUE));
        inventory.addItem(new Item("beta", "heavy beta", Integer.MAX_VALUE));
        assertEquals(2L * Integer.MAX_VALUE, inventory.getTotalWeight());
        assertTrue(inventory.canAdd(new Item("gamma", "heavy gamma", Integer.MAX_VALUE)));
        inventory.addItem(new Item("gamma", "heavy gamma", Integer.MAX_VALUE));
        assertEquals(6442450941L, inventory.getTotalWeight());
        assertFalse(inventory.canAdd(new Item("delta", "one more", 1)));

        Room room = new Room("heavy room");
        room.addItem(new Item("one", "first heavy", Integer.MAX_VALUE));
        room.addItem(new Item("two", "second heavy", Integer.MAX_VALUE));
        assertEquals(2L * Integer.MAX_VALUE, room.getTotalWeight());
    }

    /**
     * 验证帮助和 items 为新玩家提供可用命令用法提示，且 items 显示空背包总重与上限。
     */
    @Test
    @DisplayName("LocalGameService：help 与 items 提供用法提示和空背包明细")
    void helpAndItemsGiveUsageHints() {
        LocalGameService service = new LocalGameService();

        String help = service.execute("help").getDisplayText();
        assertTrue(help.contains("take"));
        assertTrue(help.contains("drop"));
        assertTrue(help.contains("items"));
        assertTrue(help.contains("take <id>"));
        assertTrue(help.contains("drop <id>"));
        assertTrue(help.contains("drop all"));

        String items = service.execute("items").getDisplayText();
        assertTrue(items.contains("Room items:"));
        assertTrue(items.contains("Room total weight:"));
        assertTrue(items.contains("Backpack items:"));
        assertTrue(items.contains("Your backpack is empty."));
        assertTrue(items.contains("Backpack total weight: 0"));
        assertTrue(items.contains("Backpack weight limit: 5"));
        assertTrue(items.contains("take <id>"));
        assertTrue(items.contains("drop all"));
        assertFalse(service.execute("items").isQuit());
        assertTrue(service.getPlayer().getHistory().isEmpty());
    }

    /**
     * 验证所有物品命令都不改变历史，只有移动和 back 改变位置与历史。
     */
    @Test
    @DisplayName("LocalGameService：物品命令不改变历史，back 只改变位置")
    void itemCommandsDoNotChangeHistory() {
        LocalGameService service = new LocalGameService();
        Player player = service.getPlayer();
        service.execute("go south");
        assertTrue(player.getHistory().size() == 1);
        Room origin = player.getHistory().get(0);

        service.execute("take book");
        service.execute("items");
        service.execute("take laptop");
        service.execute("drop book");
        service.execute("drop all");
        service.execute("take ghost");
        service.execute("drop ghost");
        assertEquals(1, player.getHistory().size());
        assertSame(origin, player.getHistory().get(0));
        assertTrue(player.getCurrentRoom().getShortDescription().contains("computing lab"));

        service.execute("back");
        assertTrue(player.getHistory().isEmpty());
        assertSame(origin, player.getCurrentRoom());
        service.execute("items");
        service.execute("drop all");
        assertTrue(player.getHistory().isEmpty());
    }
}
