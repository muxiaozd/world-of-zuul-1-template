package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ExplorationTest {

    private static final String OUTSIDE = "outside the main entrance of the university";
    private static final String THEATER = "in a lecture theater";
    private static final String LAB = "in a computing lab";
    private static final String OFFICE = "in the computing admin office";

    @Test
    @DisplayName("Item：重量必须为正整数，标识为小写单词")
    void itemValidationAndBoundaries() {
        Item minimum = new Item("book", "a computing textbook", 1);
        assertEquals("book", minimum.getId());
        assertEquals("a computing textbook", minimum.getDescription());
        assertEquals(1, minimum.getWeight());

        assertThrows(IllegalArgumentException.class,
                () -> new Item("book", "zero weight", 0));
        assertThrows(IllegalArgumentException.class,
                () -> new Item("book", "negative weight", -2));
        assertThrows(IllegalArgumentException.class,
                () -> new Item("Book", "uppercase id", 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Item("two words", "space in id", 1));
        assertThrows(IllegalArgumentException.class,
                () -> new Item("book", " ", 1));
    }

    @Test
    @DisplayName("Room：可放多个物品，空房有明确提示且只读视图不可修改")
    void multipleItemsAndEmptyRoom() {
        Room room = new Room("仓库");
        assertFalse(room.getLongDescription().contains("no items"));
        assertTrue(room.getLongDescriptionWithItems().contains("There are no items in this room."));
        assertTrue(room.getItems().isEmpty());

        Item book = new Item("book", "a computing textbook", 2);
        Item laptop = new Item("laptop", "a portable computer", 3);
        room.addItem(book);
        room.addItem(laptop);

        assertSame(book, room.getItem("book"));
        assertEquals(2, room.getItems().size());
        String description = room.getLongDescription();
        assertTrue(description.contains("仓库"));
        assertTrue(description.contains("Exits:"));
        assertFalse(description.contains("book"));
        assertFalse(description.contains("laptop"));

        String descriptionWithItems = room.getLongDescriptionWithItems();
        assertTrue(descriptionWithItems.contains("book"));
        assertTrue(descriptionWithItems.contains("a computing textbook"));
        assertTrue(descriptionWithItems.contains("weight 2"));
        assertTrue(descriptionWithItems.contains("laptop"));
        assertTrue(descriptionWithItems.contains("a portable computer"));
        assertTrue(descriptionWithItems.contains("weight 3"));
        assertFalse(descriptionWithItems.contains("There are no items in this room."));

        assertThrows(IllegalArgumentException.class,
                () -> room.addItem(new Item("book", "another book", 1)));
        assertThrows(UnsupportedOperationException.class,
                () -> room.getItems().put("key", new Item("key", "a key", 1)));

        assertSame(laptop, room.removeItem("laptop"));
        assertNull(room.getItem("laptop"));
    }

    @Test
    @DisplayName("LocalGameService：普通移动保留两行房间输出，仅 look 展开物品详情")
    void moveKeepsBriefDescriptionAndLookExpandsItems() {
        LocalGameService service = new LocalGameService();

        String moveResult = service.execute("go south").getDisplayText();
        assertTrue(moveResult.contains("You are " + LAB + "."));
        assertTrue(moveResult.contains("Exits:"));
        assertFalse(moveResult.contains("book"));
        assertFalse(moveResult.contains("laptop"));
        assertFalse(moveResult.contains("weight"));

        String lookResult = service.execute("look").getDisplayText();
        assertTrue(lookResult.contains("book"));
        assertTrue(lookResult.contains("laptop"));
        assertTrue(lookResult.contains("weight 2"));
        assertTrue(lookResult.contains("weight 3"));

        service.execute("go east");
        String backResult = service.execute("back").getDisplayText();
        assertTrue(backResult.contains("You are " + LAB + "."));
        assertTrue(backResult.contains("Exits:"));
        assertFalse(backResult.contains("book"));
    }

    @Test
    @DisplayName("LocalGameService：初始房间物品分布与 look 输出")
    void initialItemsAndLookOutput() {
        LocalGameService service = new LocalGameService();

        CommandResult outsideLook = service.execute("look");
        assertTrue(outsideLook.getDisplayText().contains("You are " + OUTSIDE + "."));
        assertTrue(outsideLook.getDisplayText().contains("Exits:"));
        assertTrue(outsideLook.getDisplayText().contains("There are no items in this room."));

        service.execute("go south");
        String labLook = service.execute("look").getDisplayText();
        assertTrue(labLook.contains("book"));
        assertTrue(labLook.contains("a computing textbook"));
        assertTrue(labLook.contains("weight 2"));
        assertTrue(labLook.contains("laptop"));
        assertTrue(labLook.contains("a portable computer"));
        assertTrue(labLook.contains("weight 3"));

        service.execute("go east");
        String officeLook = service.execute("look").getDisplayText();
        assertTrue(officeLook.contains("key"));
        assertTrue(officeLook.contains("a small brass key"));
        assertTrue(officeLook.contains("weight 1"));
    }

    @Test
    @DisplayName("LocalGameService：help 显示注册表中的 back 和 look")
    void helpShowsBackAndLook() {
        LocalGameService service = new LocalGameService();

        String help = service.execute("help").getDisplayText();

        assertTrue(help.contains("go"));
        assertTrue(help.contains("quit"));
        assertTrue(help.contains("help"));
        assertTrue(help.contains("back"));
        assertTrue(help.contains("look"));
    }

    @Test
    @DisplayName("LocalGameService：look 和 back 附带参数时被拒绝且不改变状态")
    void lookAndBackRejectArguments() {
        LocalGameService service = new LocalGameService();

        CommandResult lookResult = service.execute("look east");
        assertEquals("Look what?", lookResult.getDisplayText());
        assertTrue(service.getCurrentLocationDescription().contains("You are " + OUTSIDE + "."));

        CommandResult backResult = service.execute("back now");
        assertEquals("Back what?", backResult.getDisplayText());
        assertFalse(service.getPlayer().hasHistory());
        assertTrue(service.getCurrentLocationDescription().contains("You are " + OUTSIDE + "."));
    }

    @Test
    @DisplayName("LocalGameService：back 一次返回上一房间")
    void backReturnsOneRoom() {
        LocalGameService service = new LocalGameService();
        service.execute("go south");
        service.execute("go east");

        String result = service.execute("back").getDisplayText();

        assertTrue(result.contains("You are " + LAB + "."));
    }

    @Test
    @DisplayName("LocalGameService：连续 back 逐层回退直到栈空")
    void consecutiveBackTracksToStart() {
        LocalGameService service = new LocalGameService();
        service.execute("go south");
        service.execute("go east");

        assertTrue(service.execute("back").getDisplayText().contains("You are " + LAB + "."));
        assertTrue(service.execute("back").getDisplayText().contains("You are " + OUTSIDE + "."));

        String empty = service.execute("back").getDisplayText();
        assertTrue(empty.contains("nowhere to go back to"));
        assertFalse(service.getPlayer().hasHistory());
        assertTrue(service.getCurrentLocationDescription().contains("You are " + OUTSIDE + "."));
    }

    @Test
    @DisplayName("LocalGameService：起点无历史时 back 给出明确提示")
    void backWithoutHistoryAtStart() {
        LocalGameService service = new LocalGameService();

        String result = service.execute("back").getDisplayText();

        assertTrue(result.contains("nowhere to go back to"));
        assertTrue(service.getCurrentLocationDescription().contains("You are " + OUTSIDE + "."));
        assertFalse(service.getPlayer().hasHistory());
    }

    @Test
    @DisplayName("LocalGameService：无效移动、look 和错误参数不污染历史")
    void failedCommandsDoNotPolluteHistory() {
        LocalGameService service = new LocalGameService();

        service.execute("go north");
        service.execute("go");
        service.execute("look");
        service.execute("look extra");
        service.execute("back extra");
        assertFalse(service.getPlayer().hasHistory());
        assertTrue(service.execute("back").getDisplayText().contains("nowhere to go back to"));

        service.execute("go south");
        assertEquals(1, service.getPlayer().getHistory().size());
        assertTrue(service.execute("go west").getDisplayText().contains("There is no door!"));
        assertEquals(1, service.getPlayer().getHistory().size());
        assertTrue(service.execute("back").getDisplayText().contains("You are " + OUTSIDE + "."));
    }

    @Test
    @DisplayName("LocalGameService：back 后改道并按新路径记录历史")
    void rerouteAfterBackUsesNewPath() {
        LocalGameService service = new LocalGameService();
        service.execute("go south");
        service.execute("go east");
        service.execute("back");
        service.execute("go north");

        assertTrue(service.getCurrentLocationDescription().contains("You are " + OUTSIDE + "."));
        assertTrue(service.execute("back").getDisplayText().contains("You are " + LAB + "."));
        assertTrue(service.execute("back").getDisplayText().contains("You are " + OUTSIDE + "."));
        assertFalse(service.getPlayer().hasHistory());
    }

    @Test
    @DisplayName("LocalGameService：重访同一房间仍按实际路径回退")
    void revisitingRoomFollowsActualPath() {
        LocalGameService service = new LocalGameService();
        service.execute("go east");
        service.execute("go west");
        service.execute("go south");

        assertTrue(service.execute("back").getDisplayText().contains("You are " + OUTSIDE + "."));
        assertTrue(service.execute("back").getDisplayText().contains("You are " + THEATER + "."));
        assertTrue(service.execute("back").getDisplayText().contains("You are " + OUTSIDE + "."));
        assertFalse(service.getPlayer().hasHistory());
    }

    @Test
    @DisplayName("Player：两个玩家的位置和历史互相隔离")
    void twoPlayersAreIsolated() {
        LocalGameService firstService = new LocalGameService();
        LocalGameService secondService = new LocalGameService();
        Player first = firstService.getPlayer();
        Player second = secondService.getPlayer();

        assertFalse(first.getName().trim().isEmpty());
        assertFalse(second.getName().trim().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> new Player(" ", new Room("起点")));

        firstService.execute("go south");
        firstService.execute("go east");
        secondService.execute("go west");

        assertTrue(first.getCurrentRoom().getShortDescription().contains("computing admin office"));
        assertTrue(second.getCurrentRoom().getShortDescription().contains("campus pub"));
        assertEquals(2, first.getHistory().size());
        assertEquals(1, second.getHistory().size());

        assertTrue(firstService.execute("back").getDisplayText().contains("You are " + LAB + "."));
        assertTrue(secondService.execute("back").getDisplayText().contains("You are " + OUTSIDE + "."));
        assertTrue(first.hasHistory());
        assertFalse(second.hasHistory());
        assertEquals(1, first.getHistory().size());
        assertTrue(second.getHistory().isEmpty());
    }
}
