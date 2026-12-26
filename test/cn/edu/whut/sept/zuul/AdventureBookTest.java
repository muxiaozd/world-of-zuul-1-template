package cn.edu.whut.sept.zuul;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import javax.swing.JButton;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** 直接触发手册上的真实控件，无需屏幕、鼠标或玩家数据库。 */
class AdventureBookTest
{
    /** 共享只读图集以避免重复解码。 */
    private static JournalArt art;
    /** 临时存档目录。 */
    @TempDir Path temp;
    /** 当前用例的游戏服务。 */
    private LocalGameService game;
    /** 当前用例的界面。 */
    private AdventureBook book;

    /** 预载 JAR 需要的全部图像。 */
    @BeforeAll static void loadArt()
    {
        art = new JournalArt();
    }

    /** 固定随机源，让每局的饼干出现在实验室。 */
    private void start()
    {
        game = new LocalGameService(new Random(0), new Random(0), temp.resolve("book.db"));
        book = new AdventureBook(game, art);
    }

    /**
     * @param action 按钮标识
     * @return 当前书页上的真实按钮
     */
    private JButton button(String action)
    {
        for (Component c : book.getComponents()) {
            if (action.equals(c.getName())) {
                return (JButton) c;
            }
        }
        throw new AssertionError("缺少控件 " + action);
    }

    /** @param actions 按下控件的顺序 */
    private void click(String... actions)
    {
        for (String action : actions) {
            JButton control = button(action);
            assertTrue(control.isEnabled(), action);
            control.doClick(0);
        }
    }

    /** 地图、方向按钮和回退使用同一条实际路径。
     * @throws Exception 等待事件分派线程时被中断，或控件操作抛出异常
     */
    @Test void mapAndButtonsShareHistory() throws Exception
    {
        SwingUtilities.invokeAndWait(() -> {
            start();
            assertFalse(button("back").isEnabled());
            click("map east", "go north");
            assertNotEquals("portal", game.page().room);
            click("back");
            assertEquals("theater", game.page().room);
            click("back");
            assertEquals("outside", game.page().room);
            assertFalse(button("back").isEnabled());
        });
    }

    /** 先验证满载拒绝，再放下物品、进食、重新拾取与全部丢弃。
     * @throws Exception 等待事件分派线程时被中断，或控件操作抛出异常
     */
    @Test void controlsRespectCapacityAndCookie() throws Exception
    {
        SwingUtilities.invokeAndWait(() -> {
            start();
            click("go south", "take laptop", "take book", "take cookie");
            assertEquals(5, game.page().weight);
            assertEquals(1, game.page().floor.size());
            click("bag", "drop book", "floor", "take cookie", "bag", "eat cookie");
            assertEquals(7, game.page().limit);
            click("floor", "take book", "map east", "take key");
            assertEquals(6, game.page().weight);
            click("bag", "drop all");
            assertEquals(0, game.page().weight);
            assertEquals(3, game.page().floor.size());
        });
    }

    /** 校验不同窗口比例下的真实点击区域、资源渲染与大字模式。
     * @throws Exception 等待事件分派线程时被中断，或控件操作抛出异常
     */
    @Test void layoutAtDifferentSizes() throws Exception
    {
        SwingUtilities.invokeAndWait(() -> {
            start();
            game.setLargePrint(true);
            click("map south");
            for (int width : List.of(880, 1280, 1600)) {
                book.setSize(width, 780);
                book.doLayout();
                BufferedImage image = new BufferedImage(width, 780, BufferedImage.TYPE_INT_RGB);
                Graphics2D g = image.createGraphics();
                book.printAll(g);
                g.dispose();
                assertNotEquals(BookCanvas.DESK.getRGB(), image.getRGB(width / 4, 390));
                for (Component c : book.getComponents()) {
                    assertTrue(book.getBounds().contains(c.getBounds()), c.getName());
                    assertSame(c, book.getComponentAt(c.getX() + c.getWidth() / 2,
                            c.getY() + c.getHeight() / 2), c.getName());
                }
            }
        });
    }

    /** 旧格式缺少大字偏好时使用标准字号，并拒绝错误类型。 */
    @Test void largePrintSurvivesReloadAndOldSavesRemainReadable()
    {
        LocalGameService service = new LocalGameService(temp.resolve("test.db"));
        service.setLargePrint(true);
        assertTrue(service.execute("save trip").isProgressSynced());
        service.setLargePrint(false);
        assertTrue(service.execute("load trip").isProgressSynced());
        assertTrue(service.isLargePrint());
        String json = GameSnapshot.toJson(service.getWorld(), service.getPlayer(), true);
        assertFalse(GameSnapshot.fromJson(json.replace("\"largePrint\":true,", "")).largePrint);
        assertThrows(IllegalArgumentException.class,
                () -> GameSnapshot.fromJson(json.replace("\"largePrint\":true", "\"largePrint\":1")));
    }
}
