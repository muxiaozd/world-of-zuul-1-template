package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** 验证页面和命令行服务共用同一份进度。 */
class JournalPageTest
{
    /** 隔离真实玩家存档。 */
    @TempDir Path directory;

    /** 校验传送入口、回退与页面隔离。 */
    @Test
    void mapFollowsRealExitsWithoutResolvingPortal()
    {
        LocalGameService game = new LocalGameService(directory.resolve("test.db"));
        JournalPage gate = game.page();
        assertFalse(gate.canBack);
        assertEquals("theater", gate.exits().get("east"));
        game.execute("go east");
        assertEquals("portal", game.page().exits().get("north"));
        assertThrows(UnsupportedOperationException.class, () -> gate.exits().clear());
        game.execute("go north");
        assertTrue(List.of("lab", "pub", "outside", "office").contains(game.page().room));
        game.execute("back");
        assertEquals("theater", game.page().room);
        assertEquals("outside", gate.room);
    }

    /**
     * 验证保存、读取结果无须解析英文文本，新页面反映新玩家状态。
     * @throws SaveStore.SaveException 临时数据库不可读
     */
    @Test
    void pageReflectsLoadedPlayerAndSettings() throws SaveStore.SaveException
    {
        LocalGameService game = new LocalGameService(new Random(0), new Random(0),
                directory.resolve("test.db"));
        assertTrue(game.slots().isEmpty());
        game.execute("go south");
        JournalPage before = game.page();
        game.execute("take book");
        game.execute("detail on");
        assertTrue(game.execute("save lab").isProgressSynced());
        assertEquals(List.of("lab"), game.slots());
        assertFalse(game.execute("save lab extra").isProgressSynced());
        game.execute("drop all");
        game.execute("back");
        game.execute("detail off");
        assertFalse(game.execute("load missing").isProgressSynced());
        assertTrue(game.execute("load lab").isProgressSynced());
        JournalPage restored = game.page();
        assertTrue(restored.detail);
        assertEquals("lab", restored.room);
        assertTrue(restored.canBack);
        assertEquals(2, restored.weight);
        assertEquals(5, restored.limit);
        assertEquals("book", restored.bag.get(0).getId());
        assertTrue(before.bag.isEmpty());
        assertEquals(before.floor.size() - 1, restored.floor.size());
        assertThrows(UnsupportedOperationException.class, () -> restored.bag.clear());
    }
}
