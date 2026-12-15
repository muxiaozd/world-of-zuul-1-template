package cn.edu.whut.sept.zuul;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 传送房间及其在本地游戏服务中移动、回退和历史记录的测试。
 */
class PortalTest {

    private static final String OUTSIDE = "outside the main entrance of the university";
    private static final String THEATER = "in a lecture theater";
    private static final String PUB = "in the campus pub";
    private static final String LAB = "in a computing lab";
    private static final String OFFICE = "in the computing admin office";
    private static final String PORTAL = "in a mysterious portal chamber";

    /**
     * 验证普通房间解析抵达位置时返回自身，传送房间按受控随机值覆盖全部候选。
     */
    @Test
    @DisplayName("PortalRoom：普通房间返回自身，传送房间按随机值命中全部候选")
    void resolveArrivalCoversAllCandidates() {
        Room outside = new Room(OUTSIDE);
        Room lab = new Room(LAB);
        Room office = new Room(OFFICE);
        Room pub = new Room(PUB);
        assertSame(outside, outside.resolveArrival());

        SequenceRandom random = new SequenceRandom(0, 1, 2, 3, 0);
        PortalRoom portal = new PortalRoom(PORTAL,
                Arrays.asList(outside, lab, office, pub), random);

        assertSame(outside, portal.resolveArrival());
        assertSame(lab, portal.resolveArrival());
        assertSame(office, portal.resolveArrival());
        assertSame(pub, portal.resolveArrival());
        assertSame(outside, portal.resolveArrival());
        assertEquals(5, random.getCalls());
    }

    /**
     * 验证候选集合为空、含空元素或随机源为空时拒绝构造，并保护性复制候选集合。
     */
    @Test
    @DisplayName("PortalRoom：校验候选集合与随机源，并复制候选集合")
    void validatesAndCopiesCandidates() {
        Room first = new Room("first");
        Room second = new Room("second");
        List<Room> candidates = new ArrayList<>(Arrays.asList(first, second));
        PortalRoom portal = new PortalRoom(PORTAL, candidates, new SequenceRandom(1));

        candidates.clear();

        assertSame(second, portal.resolveArrival());
        assertThrows(IllegalArgumentException.class,
                () -> new PortalRoom(PORTAL, Collections.emptyList(), new SequenceRandom(0)));
        assertThrows(IllegalArgumentException.class,
                () -> new PortalRoom(PORTAL, null, new SequenceRandom(0)));
        assertThrows(IllegalArgumentException.class,
                () -> new PortalRoom(PORTAL, Arrays.asList(first, null), new SequenceRandom(0)));
        assertThrows(IllegalArgumentException.class,
                () -> new PortalRoom(PORTAL, Collections.singletonList(first), null));
    }

    /**
     * 验证进入传送房间立即到达受控候选、只记录一次移动，并可按历史逐层返回。
     */
    @Test
    @DisplayName("LocalGameService：传送到达全部候选、历史不含传送室且可逐层 back")
    void teleportUsesControlledCandidatesAndBackTracks() {
        SequenceRandom random = new SequenceRandom(2, 3, 0, 1);
        LocalGameService service = new LocalGameService(random);
        service.execute("go east");

        assertTeleportResult(service.execute("go north"), OFFICE);
        assertTeleportResult(service.execute("back"), THEATER, false);
        assertTeleportResult(service.execute("go north"), PUB);
        assertTeleportResult(service.execute("back"), THEATER, false);
        assertTeleportResult(service.execute("go north"), OUTSIDE);
        assertTeleportResult(service.execute("back"), THEATER, false);
        assertTeleportResult(service.execute("go north"), LAB);

        assertEquals(2, service.getPlayer().getHistory().size());
        for (Room room : service.getPlayer().getHistory()) {
            assertFalse(PORTAL.equals(room.getShortDescription()));
        }
        assertTrue(service.execute("back").getDisplayText().contains("You are " + THEATER + "."));
        assertTrue(service.execute("back").getDisplayText().contains("You are " + OUTSIDE + "."));
        assertTrue(service.execute("back").getDisplayText().contains("nowhere to go back to"));
        assertEquals(4, random.getCalls());
    }

    /**
     * 验证普通移动不触发传送且不消耗随机数，错误方向不改变位置和历史。
     */
    @Test
    @DisplayName("LocalGameService：普通移动不传送，错误方向不改变状态")
    void normalMovementAndInvalidDirectionKeepState() {
        SequenceRandom random = new SequenceRandom();
        LocalGameService service = new LocalGameService(random);

        assertNoTeleport(service.execute("go east"), THEATER);
        assertNoTeleport(service.execute("go west"), OUTSIDE);
        assertNoTeleport(service.execute("go south"), LAB);
        assertNoTeleport(service.execute("go east"), OFFICE);
        assertNoTeleport(service.execute("go west"), LAB);
        assertEquals(0, random.getCalls());

        LocalGameService fresh = new LocalGameService(random);
        assertTrue(fresh.execute("go north").getDisplayText().contains("There is no door!"));
        assertTrue(fresh.getCurrentLocationDescription().contains(OUTSIDE));
        assertFalse(fresh.getPlayer().hasHistory());
        fresh.execute("go east");
        assertTrue(fresh.execute("go south").getDisplayText().contains("There is no door!"));
        assertTrue(fresh.getCurrentLocationDescription().contains(THEATER));
        assertEquals(1, fresh.getPlayer().getHistory().size());
        assertEquals(0, random.getCalls());
    }

    /**
     * 断言移动结果是从传送房间出发并随机落点的提示。
     *
     * @param result 进入传送室后的命令结果
     * @param destination 期望的落点描述
     */
    private static void assertTeleportResult(CommandResult result, String destination) {
        assertTeleportResult(result, destination, true);
    }

    /**
     * 断言房间描述包含期望落点和出口，并按需检查传送提示。
     *
     * @param result 命令结果
     * @param destination 期望的房间描述
     * @param expectTeleport 是否期望包含传送提示
     */
    private static void assertTeleportResult(
            CommandResult result, String destination, boolean expectTeleport) {
        String text = result.getDisplayText();
        assertTrue(text.contains("You are " + destination + "."));
        assertTrue(text.contains("Exits:"));
        if (expectTeleport) {
            assertTrue(text.contains("teleport"));
        } else {
            assertFalse(text.contains("teleport"));
        }
        assertFalse(text.contains(PORTAL));
    }

    /**
     * 断言普通移动结果仅包含目标房间描述和出口，不含传送提示。
     *
     * @param result 普通移动后的命令结果
     * @param destination 期望到达的房间描述
     */
    private static void assertNoTeleport(CommandResult result, String destination) {
        assertTeleportResult(result, destination, false);
    }

    /**
     * 按给定顺序返回 nextInt 结果并记录调用次数的受控随机源。
     */
    private static final class SequenceRandom extends Random {
        /** 按调用顺序返回的随机值。 */
        private final List<Integer> values;
        /** 已调用 nextInt 的次数。 */
        private int calls;

        /**
         * 创建按指定顺序返回结果的随机源。
         *
         * @param values 依次返回的随机值
         */
        SequenceRandom(int... values) {
            this.values = new ArrayList<>();
            for (int value : values) {
                this.values.add(value);
            }
        }

        /**
         * 返回下一个受控随机值并校验范围。
         *
         * @param bound 随机值上界，必须为正数
         * @return 本次受控随机值
         * @throws IllegalStateException 受控序列已用完时抛出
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
    }
}
