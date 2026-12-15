package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 魔法饼干的确定性位置生成、食用规则、容量变化和跨局隔离测试。
 */
class CookieTest {

    private static final String OUTSIDE = "outside the main entrance of the university";
    private static final String THEATER = "in a lecture theater";
    private static final String PUB = "in the campus pub";
    private static final String LAB = "in a computing lab";
    private static final String OFFICE = "in the computing admin office";

    /**
     * 验证饼干随机源取 0 到 3 时分别放入教室、酒吧、实验室和办公室，
     * 每局恰好一块且起点始终为空。
     */
    @Test
    @DisplayName("LocalGameService：固定随机值确定性覆盖魔法饼干四个可能位置且每局唯一")
    void cookiePlacementCoversAllRoomsDeterministically() {
        for (int index = 0; index < 4; index++) {
            ControlledRandom cookieRandom = new ControlledRandom(index);
            LocalGameService service = new LocalGameService(new ControlledRandom(), cookieRandom);

            assertEquals(1, cookieRandom.getCalls());
            assertEquals(4, cookieRandom.getLastBound());
            Room[] rooms = candidateRooms(service);
            assertEquals(OUTSIDE, service.getPlayer().getCurrentRoom().getShortDescription());
            assertNull(service.getPlayer().getCurrentRoom().getItem("cookie"));
            assertEquals(1, countCookies(rooms));
            for (int roomIndex = 0; roomIndex < rooms.length; roomIndex++) {
                Item cookie = rooms[roomIndex].getItem("cookie");
                if (roomIndex == index) {
                    assertNotNull(cookie);
                    assertEquals("cookie", cookie.getId());
                    assertEquals("a magic cookie", cookie.getDescription());
                    assertEquals(1, cookie.getWeight());
                } else {
                    assertNull(cookie);
                }
            }
        }
    }

    /**
     * 验证单参构造器的随机源只用于传送，双参构造器分别消耗各自随机源且互不干扰。
     */
    @Test
    @DisplayName("LocalGameService：饼干随机源与既有随机传送互相独立")
    void cookieRandomIsIndependentFromPortalRandom() {
        ControlledRandom portalRandom = new ControlledRandom(2, 3, 0, 1);
        ControlledRandom cookieRandom = new ControlledRandom(1);
        LocalGameService service = new LocalGameService(portalRandom, cookieRandom);

        assertEquals(1, cookieRandom.getCalls());
        assertEquals(0, portalRandom.getCalls());
        assertNotNull(candidateRooms(service)[1].getItem("cookie"));
        service.execute("go east");
        assertTrue(service.execute("go north").getDisplayText()
                .contains("You are " + OFFICE + "."));
        assertEquals(1, portalRandom.getCalls());
        assertEquals(1, cookieRandom.getCalls());

        ControlledRandom legacyPortalRandom = new ControlledRandom(3, 2, 1, 0);
        LocalGameService legacy = new LocalGameService(legacyPortalRandom);
        assertEquals(0, legacyPortalRandom.getCalls());
        assertEquals(1, countCookies(candidateRooms(legacy)));
        legacy.execute("go east");
        assertTrue(legacy.execute("go north").getDisplayText()
                .contains("You are " + PUB + "."));
        assertEquals(1, legacyPortalRandom.getCalls());

        assertThrows(IllegalArgumentException.class,
                () -> new LocalGameService(null, new ControlledRandom(0)));
        assertThrows(IllegalArgumentException.class,
                () -> new LocalGameService(new ControlledRandom(), null));
    }

    /**
     * 验证缺参、非饼干物品、饼干仍在地上及丢弃后食用都给出明确提示且不改变背包与房间状态。
     */
    @Test
    @DisplayName("LocalGameService：食用约束失败给出提示且不修改状态")
    void failedEatRequestsKeepState() {
        LocalGameService service = new LocalGameService(
                new ControlledRandom(), new ControlledRandom(0));
        Player player = service.getPlayer();
        Inventory inventory = player.getInventory();

        String missing = service.execute("eat").getDisplayText();
        assertTrue(missing.contains("Eat what?"));
        assertTrue(missing.contains("eat cookie"));
        assertTrue(inventory.getItems().isEmpty());
        assertEquals(5L, inventory.getWeightLimit());

        String wrong = service.execute("eat book").getDisplayText();
        assertTrue(wrong.contains("only eat cookie"));
        assertTrue(inventory.getItems().isEmpty());
        assertEquals(5L, inventory.getWeightLimit());

        service.execute("go east");
        Room theater = player.getCurrentRoom();
        Item cookie = theater.getItem("cookie");
        assertNotNull(cookie);
        String onGround = service.execute("eat cookie").getDisplayText();
        assertTrue(onGround.contains("not carrying"));
        assertTrue(onGround.contains("ground"));
        assertTrue(onGround.contains("take"));
        assertSame(cookie, theater.getItem("cookie"));
        assertTrue(inventory.getItems().isEmpty());
        assertEquals(5L, inventory.getWeightLimit());

        service.execute("go west");
        service.execute("go south");
        assertTrue(service.execute("take book").getDisplayText().contains("You take book"));
        Item book = inventory.getItem("book");
        String wrongCarried = service.execute("eat book").getDisplayText();
        assertTrue(wrongCarried.contains("only eat cookie"));
        assertSame(book, inventory.getItem("book"));
        assertEquals(2L, inventory.getTotalWeight());
        assertEquals(5L, inventory.getWeightLimit());

        service.execute("go north");
        service.execute("go east");
        assertTrue(service.execute("take cookie").getDisplayText().contains("You take cookie"));
        assertTrue(service.execute("drop cookie").getDisplayText().contains("You drop cookie"));
        assertNotNull(theater.getItem("cookie"));
        assertNull(inventory.getItem("cookie"));
        assertEquals(2L, inventory.getTotalWeight());
        String afterDrop = service.execute("eat cookie").getDisplayText();
        assertTrue(afterDrop.contains("not carrying"));
        assertTrue(afterDrop.contains("cookie"));
        assertNotNull(theater.getItem("cookie"));
        assertSame(book, inventory.getItem("book"));
        assertEquals(2L, inventory.getTotalWeight());
        assertEquals(5L, inventory.getWeightLimit());
    }

    /**
     * 验证取放后再次取起可以食用，食用移除饼干、减少 1 点重量、容量由 5 永久变为 7，
     * 同一局重复食用无效且不会重新生成饼干。
     */
    @Test
    @DisplayName("LocalGameService：取放后食用成功、新上限 7、重复食用无效且不重复生成")
    void eatAfterTransferUpdatesCapacityAndRejectsRepeat() {
        LocalGameService service = new LocalGameService(
                new ControlledRandom(), new ControlledRandom(3));
        Player player = service.getPlayer();
        Inventory inventory = player.getInventory();
        Room[] rooms = candidateRooms(service);

        service.execute("go south");
        service.execute("go east");
        assertTrue(player.getCurrentRoom().getShortDescription().contains("computing admin office"));
        assertTrue(service.execute("take cookie").getDisplayText().contains("You take cookie"));
        assertNotNull(inventory.getItem("cookie"));
        assertNull(rooms[3].getItem("cookie"));
        assertEquals(1L, inventory.getTotalWeight());
        assertTrue(service.execute("drop cookie").getDisplayText().contains("You drop cookie"));
        assertNotNull(rooms[3].getItem("cookie"));
        assertTrue(service.execute("take cookie").getDisplayText().contains("You take cookie"));

        String eaten = service.execute("eat cookie").getDisplayText();
        assertTrue(eaten.contains("You eat"));
        assertTrue(eaten.contains("7"));
        assertTrue(eaten.contains("weight limit"));
        assertNull(inventory.getItem("cookie"));
        assertEquals(0L, inventory.getTotalWeight());
        assertEquals(7L, inventory.getWeightLimit());
        assertTrue(service.execute("items").getDisplayText()
                .contains("Backpack weight limit: 7"));

        String repeated = service.execute("eat cookie").getDisplayText();
        assertTrue(repeated.contains("not carrying"));
        assertEquals(7L, inventory.getWeightLimit());
        assertEquals(0L, inventory.getTotalWeight());
        assertTrue(inventory.getItems().isEmpty());
        assertEquals(0, countCookies(rooms));
    }

    /**
     * 验证食用饼干后负重上限增加使原本超重的物品可以拾取，且不再出现超重提示。
     */
    @Test
    @DisplayName("LocalGameService：食用饼干后原本超重的物品可以拾取")
    void eatingCookieAllowsPreviouslyOverweightItem() {
        LocalGameService service = new LocalGameService(
                new ControlledRandom(), new ControlledRandom(0));
        Player player = service.getPlayer();
        Inventory inventory = player.getInventory();

        service.execute("go east");
        assertTrue(service.execute("take cookie").getDisplayText().contains("You take cookie"));
        service.execute("go west");
        service.execute("go south");
        assertTrue(service.execute("take book").getDisplayText().contains("You take book"));
        assertEquals(3L, inventory.getTotalWeight());

        String tooHeavy = service.execute("take laptop").getDisplayText();
        assertTrue(tooHeavy.contains("Too heavy!"));
        assertNotNull(player.getCurrentRoom().getItem("laptop"));
        assertNull(inventory.getItem("laptop"));
        assertEquals(3L, inventory.getTotalWeight());
        assertEquals(5L, inventory.getWeightLimit());

        assertTrue(service.execute("eat cookie").getDisplayText().contains("7"));
        assertEquals(7L, inventory.getWeightLimit());
        assertEquals(2L, inventory.getTotalWeight());
        assertTrue(service.execute("take laptop").getDisplayText().contains("You take laptop"));
        assertNotNull(inventory.getItem("laptop"));
        assertEquals(5L, inventory.getTotalWeight());
    }

    /**
     * 验证不同对局的背包容量和饼干互不影响，并验证容量增加在 long 边界附近不会溢出，
     * 溢出失败时不消耗背包中的饼干。
     */
    @Test
    @DisplayName("LocalGameService 与 Inventory：不同局容量独立且容量增加防溢出")
    void capacityIsPerGameAndGuardedAgainstOverflow() {
        LocalGameService first = new LocalGameService(
                new ControlledRandom(), new ControlledRandom(0));
        LocalGameService second = new LocalGameService(
                new ControlledRandom(), new ControlledRandom(3));

        first.execute("go east");
        first.execute("take cookie");
        assertTrue(first.execute("eat cookie").getDisplayText().contains("7"));
        assertEquals(7L, first.getPlayer().getInventory().getWeightLimit());
        assertEquals(5L, second.getPlayer().getInventory().getWeightLimit());
        assertTrue(second.getPlayer().getInventory().getItems().isEmpty());

        second.execute("go south");
        second.execute("go east");
        second.execute("take cookie");
        assertTrue(second.execute("eat cookie").getDisplayText().contains("7"));
        assertEquals(7L, second.getPlayer().getInventory().getWeightLimit());
        assertEquals(7L, first.getPlayer().getInventory().getWeightLimit());

        Inventory overflowInventory = new Inventory(Long.MAX_VALUE);
        overflowInventory.addItem(new Item("cookie", "a magic cookie", 1));
        assertFalse(overflowInventory.eatMagicCookie());
        assertTrue(overflowInventory.contains("cookie"));
        assertEquals(Long.MAX_VALUE, overflowInventory.getWeightLimit());

        Inventory boundaryInventory = new Inventory(Long.MAX_VALUE - 2L);
        boundaryInventory.addItem(new Item("cookie", "a magic cookie", 1));
        assertTrue(boundaryInventory.eatMagicCookie());
        assertFalse(boundaryInventory.contains("cookie"));
        assertEquals(Long.MAX_VALUE, boundaryInventory.getWeightLimit());
    }

    /**
     * 验证帮助信息列出 eat 命令及 eat cookie 用法提示。
     */
    @Test
    @DisplayName("LocalGameService：help 包含 eat 命令和 eat cookie 用法")
    void helpIncludesEatCommand() {
        LocalGameService service = new LocalGameService();
        String help = service.execute("help").getDisplayText();
        assertTrue(help.contains("eat"));
        assertTrue(help.contains("eat cookie"));
    }

    /**
     * 返回起点外四个候选普通房间，顺序与饼干随机下标一致：教室、酒吧、实验室、办公室。
     *
     * @param service 尚未移动过的本地游戏服务
     * @return 按随机下标排列的四个普通房间
     */
    private static Room[] candidateRooms(LocalGameService service) {
        Room start = service.getPlayer().getCurrentRoom();
        Room lab = start.getExit("south");
        return new Room[] {
            start.getExit("east"), start.getExit("west"), lab, lab.getExit("east")
        };
    }

    /**
     * 统计给定房间中魔法饼干的总数量。
     *
     * @param rooms 待检查的房间
     * @return 包含 cookie 物品的房间数量
     */
    private static int countCookies(Room... rooms) {
        int count = 0;
        for (Room room : rooms) {
            if (room.getItem("cookie") != null) {
                count++;
            }
        }
        return count;
    }

    /**
     * 按给定顺序返回 nextInt 结果并校验上界与调用次数的受控随机源。
     */
    private static final class ControlledRandom extends Random {
        /** 按调用顺序返回的随机值。 */
        private final List<Integer> values;
        /** 已调用 nextInt 的次数。 */
        private int calls;
        /** 最近一次 nextInt 使用的上界。 */
        private int lastBound;

        /**
         * 创建按指定顺序返回随机值的受控随机源。
         *
         * @param values 依次返回的随机值
         */
        ControlledRandom(int... values) {
            this.values = new ArrayList<>();
            for (int value : values) {
                this.values.add(value);
            }
        }

        /**
         * 返回下一个受控随机值并记录本次上界。
         *
         * @param bound 随机值上界，必须为正数
         * @return 本次受控随机值
         * @throws IllegalStateException 受控序列已用完时抛出
         * @throws IllegalArgumentException 上界非正或随机值越界时抛出
         */
        @Override
        public int nextInt(int bound) {
            if (calls >= values.size()) {
                throw new IllegalStateException("random sequence exhausted");
            }
            int value = values.get(calls++);
            if (bound <= 0 || value < 0 || value >= bound) {
                throw new IllegalArgumentException("unexpected random bound: " + bound);
            }
            lastBound = bound;
            return value;
        }

        /**
         * 读取已调用 nextInt 的次数。
         *
         * @return 调用次数
         */
        int getCalls() {
            return calls;
        }

        /**
         * 读取最近一次 nextInt 使用的上界。
         *
         * @return 最近一次随机上界，未调用时为 0
         */
        int getLastBound() {
            return lastBound;
        }
    }
}
