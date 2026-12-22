package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.JournalArt.*;

import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.*;

/** 单机手册入口。所有操作经过同一游戏服务，数据库操作完成后才更新页面。 */
final class AdventureBook extends BookCanvas
{
    /** 书页绘制器。 */
    private final BookPainting painting;
    /** 正在进行的单机游戏。 */
    private LocalGameService game;
    /** 上次操作完成时的只读状态。 */
    private JournalPage page;
    /** 当前显示背包或地面清单。 */
    private boolean pack;
    /** 是否存在未保存的改动。 */
    private boolean dirty;
    /** 是否正在访问存档，期间禁止重入。 */
    private boolean busy;
    /** 最近同步的槽名。 */
    private String slot;
    /** 底栏反馈。 */
    private String message = "旅程从学院正门开始。点击地图中的相邻地点，或选择左页的路线。";

    /** @param game 当前单机服务
     * @param art 已解码的图像
     */
    AdventureBook(LocalGameService game, JournalArt art)
    {
        this.game = game;
        painting = new BookPainting(art);
        bind("UP", () -> move("north"));
        bind("DOWN", () -> move("south"));
        bind("RIGHT", () -> move("east"));
        bind("LEFT", () -> move("west"));
        bind("BACK_SPACE", this::back);
        bind("B", () -> showPack(!pack));
        bind("L", this::look);
        bind("F1", () -> JournalMenu.help(this));
        bind("control S", () -> archive(true));
        bind("control O", () -> archive(false));
        refresh();
    }

    /** 预载图片和游戏后，在事件分派线程创建窗口。 */
    static void launch()
    {
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("图形界面需要桌面环境。去掉 --gui 参数可在终端玩。");
            return;
        }
        JournalArt art = new JournalArt();
        LocalGameService service = new LocalGameService();
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("冒险者手册  ·  World of Zuul");
            AdventureBook book = new AdventureBook(service, art);
            frame.setContentPane(book);
            frame.setIconImage(art.icons[12]);
            frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent event)
                {
                    book.close();
                }
            });
            frame.pack();
            Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getMaximumWindowBounds();
            frame.setMinimumSize(new Dimension(Math.min(880, bounds.width),
                    Math.min(590, bounds.height)));
            frame.setSize(Math.min(frame.getWidth(), bounds.width),
                    Math.min(frame.getHeight(), bounds.height));
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    /** 绘制书页内容，不在绘制时改变游戏状态。 */
    @Override void drawBook(Graphics2D g)
    {
        painting.spread(g, page, extra);
        painting.inventory(g, page, pack, extra);
        painting.status(g, busy ? "正在访问存档，请稍候…" : message, slot, dirty, extra);
    }

    /** 根据新页面重建按钮，保留仍存在的键盘焦点。 */
    private void refresh()
    {
        Component focus = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        String previous = focus == null ? null : focus.getName();
        removeAll();
        page = game.page();
        extra = game.isLargePrint() ? 4 : 0;
        menu(0, "new", "新旅程", this::restart);
        menu(1, "save", "存档", () -> archive(true));
        menu(2, "load", "读档", () -> archive(false));
        menu(3, "settings", "设置", this::settings);
        menu(4, "help", "帮助", () -> JournalMenu.help(this));
        menu(5, "quit", "退出", this::close);
        routes();
        action(true, 100, "look", "查看四周", this::look);
        action(false, 355, "back", "原路返回", this::back).setEnabled(page.canBack);
        painting.map.controls(this, page, this::move);
        tab(false, "地面物品", page.floor.size(), 693);
        tab(true, "我的背包", page.bag.size(), 850);
        int y = 546;
        for (Item i : pack ? page.bag : page.floor) {
            String id = i.getId();
            if (pack && Inventory.MAGIC_COOKIE_ID.equals(id)) {
                small("eat cookie", "食用", 983, y, true);
            }
            small((pack ? "drop " : "take ") + id, pack ? "放下" : "拾取", 1080, y, !pack);
            y += 46;
        }
        if (pack && !page.bag.isEmpty()) {
            small("drop all", "全部放下", 1078, 717, false);
        }
        revalidate();
        repaint();
        for (Component c : getComponents()) {
            if (c.getName().equals(previous) && c.isEnabled()) {
                c.requestFocusInWindow();
            }
        }
    }

    /** 页眉菜单。
     * @param i 菜单中的位置序号
     * @param id 控件标识
     * @param label 按钮文字
     * @param action 触发时执行的动作
     */
    private void menu(int i, String id, String label, Runnable action)
    {
        button(id, label, 613 + 107 * i, 10, 106, 48, action, (g, over) -> {
            if (over) {
                g.setColor(new Color(0x25eabe75, true));
                g.fillRoundRect(3, 3, 100, 42, 8, 8);
            }
            g.setColor(new Color(0x946e43));
            if (i != 0) {
                g.drawLine(0, 14, 0, 34);
            }
            text(g, label, 53, 24, 99, BODY, 18 + extra, over ? CREAM : GOLD);
        });
    }

    /** 展示实际可用的方向。 */
    private void routes()
    {
        List<String> directions = new ArrayList<>(page.exits().keySet());
        List<String> order = List.of("west", "north", "south", "east");
        directions.sort(java.util.Comparator.comparingInt(order::indexOf));
        int width = 502 / Math.max(1, directions.size()) - 12;
        int x = 100;
        for (String d : directions) {
            String name = place(page.exits().get(d)).name;
            button("go " + d, "前往" + name, x, 574, width, 59, () -> move(d), (g, over) -> {
                frame(g, width, 59, true, over);
                int center = width / 2;
                int label = Math.min(width - 50, name.length() * (21 + extra));
                BookPainting.arrow(g, d, center - label / 2 - 6, 29);
                text(g, name, center + 15, 29, width - 49, TITLE.deriveFont(Font.BOLD),
                        21 + extra, CREAM);
            });
            x += width + 12;
        }
    }

    /** 查看或回退。
     * @param inspect 是否使用查看图标
     * @param x 横向位置
     * @param id 控件标识
     * @param label 按钮文字
     * @param run 点击时执行的动作
     * @return 加入界面的按钮
     */
    private JButton action(boolean inspect, int x, String id, String label, Runnable run)
    {
        return button(id, label, x, 651, 235, 48, run, (g, over) -> {
            frame(g, 235, 48, false, over);
            BookPainting.actionIcon(g, inspect);
            text(g, label, 137, 23, 119, BODY, 18 + extra, INK);
        });
    }

    /** 切换地面和背包。
     * @param bag 是否为背包页
     * @param label 按钮文字
     * @param count 该页物品件数
     * @param x 横向位置
     */
    private void tab(boolean bag, String label, int count, int x)
    {
        button(bag ? "bag" : "floor", label, x, 483, 148, 52, () -> showPack(bag), (g, over) -> {
            boolean selected = pack == bag;
            text(g, label + "  " + count, 74, 25, 144, TITLE.deriveFont(Font.BOLD),
                    21 + extra, selected ? RED : over ? TEAL : FAINT);
            if (selected || over) {
                g.setColor(selected ? RED : TEAL);
                g.fillRoundRect(8, 47, 132, 3, 3, 3);
            }
        });
    }

    /** 单件或批量物品操作按钮。
     * @param command 发送给游戏服务的命令
     * @param label 按钮文字
     * @param x 横向位置
     * @param y 纵向位置
     * @param solid 是否使用深色底纹
     */
    private void small(String command, String label, int x, int y, boolean solid)
    {
        button(command, label, x, y, 90, 35, () -> transfer(command), (g, over) -> {
            frame(g, 90, 35, solid, over);
            text(g, label, 45, 17, 77, BODY, 15 + extra, solid ? CREAM : INK);
        });
    }

    /** 翻到物品标签。
     * @param bag 是否为背包页
     */
    private void showPack(boolean bag)
    {
        pack = bag;
        refresh();
    }

    /** 移动只接受本页有效方向；传送由游戏服务执行一次。
     * @param direction 出口方向
     */
    private void move(String direction)
    {
        String target = page.exits().get(direction);
        if (target == null) {
            inform("这个方向没有出口。");
            return;
        }
        boolean portal = game.getWorld().getRoom(target) instanceof PortalRoom;
        game.execute("go " + direction);
        arrived(portal ? "你穿过了传送门，落在" : "你来到了");
    }

    /** 返回实际出发点。 */
    private void back()
    {
        if (page.canBack) {
            game.execute("back");
            arrived("你沿原路回到了");
        } else {
            inform("已经回到旅程的起点。");
        }
    }

    /** 移动完成后刷新地面物品并按偏好提示。
     * @param prefix 抵达提示的前半句
     */
    private void arrived(String prefix)
    {
        dirty = true;
        showPack(false);
        inform(prefix + place(page.room).name + "。" + (page.detail ? nearby() : ""));
    }

    /** @return 地面物品摘要 */
    private String nearby()
    {
        List<String> names = new ArrayList<>();
        page.floor.forEach(i -> names.add(item(i.getId())));
        return names.isEmpty() ? "这里没有可拾取的物品。" : "你发现了" + String.join("、", names) + "。";
    }

    /** 查看场景说明和地面清单。 */
    private void look()
    {
        showPack(false);
        JournalMenu.inspect(this, page, nearby());
    }

    /** 物品转移是否成功由游戏状态决定，不匹配英文命令回显。
     * @param command 发送给游戏服务的命令
     */
    private void transfer(String command)
    {
        String id = command.split(" ")[1];
        game.execute(command);
        JournalPage after = game.page();
        if (after.bag.equals(page.bag)) {
            inform("背包负重不足。先放下一件物品，或吃掉魔法饼干。");
            return;
        }
        dirty = true;
        if (command.startsWith("eat ")) {
            inform("魔法饼干让你充满力量！负重上限提升至 " + after.limit + "。");
        } else if (command.startsWith("take ")) {
            inform("已将" + item(id) + "放入背包。切换到「我的背包」可使用或放下物品。");
        } else {
            inform("已放下" + ("all".equals(id) ? "全部物品" : item(id)) + "。");
        }
        refresh();
    }

    /** 开启阅读设置。 */
    private void settings()
    {
        JournalMenu.settings(this, page.detail, game.isLargePrint(), (detail, large) -> {
            if (page.detail != detail || game.isLargePrint() != large) {
                game.execute(detail ? "detail on" : "detail off");
                game.setLargePrint(large);
                dirty = true;
                inform("阅读设置已更新，存档后将随进度保留。");
                refresh();
            }
        });
    }

    /** 选择存档，已有进度被替换之前单独确认。
     * @param save 是否为保存操作
     */
    private void archive(boolean save)
    {
        background(game::slots, names -> JournalMenu.archive(this, names, slot, save, name -> {
            if (save && names.contains(name)
                    && !JournalMenu.confirm(this, "覆盖存档", "确认替换「" + name + "」中的进度？")) {
                return;
            }
            if (!save && !discard()) {
                return;
            }
            background(() -> game.execute((save ? "save " : "load ") + name), result -> {
                if (result.isProgressSynced()) {
                    slot = name;
                    dirty = false;
                    if (!save) {
                        pack = false;
                    }
                    refresh();
                    inform(save ? "已保存至「" + name + "」。" : "已读取「" + name
                            + "」，你在" + place(page.room).name + "。");
                } else {
                    JournalMenu.error(this, result.getDisplayText());
                }
            });
        }));
    }

    /** 使用后台线程读写数据库，等待期间只重画只读页面。
     * @param <T> 后台操作的返回类型
     * @param task 后台访问数据库的任务
     * @param done 在事件线程中接收成功结果
     */
    private <T> void background(Callable<T> task, Consumer<T> done)
    {
        if (busy) {
            return;
        }
        busy = true;
        setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        for (Component c : getComponents()) {
            c.setEnabled(false);
        }
        repaint();
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception
            {
                return task.call();
            }

            @Override protected void done()
            {
                busy = false;
                setCursor(Cursor.getDefaultCursor());
                refresh();
                try {
                    done.accept(get());
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    inform("存档操作中断。");
                } catch (java.util.concurrent.ExecutionException exception) {
                    JournalMenu.error(AdventureBook.this, exception.getCause().getMessage());
                }
            }
        }.execute();
    }

    /** 数据库忙时不处理手册快捷键。 */
    @Override protected boolean processKeyBinding(KeyStroke key, java.awt.event.KeyEvent event,
            int condition, boolean pressed)
    {
        return !busy && super.processKeyBinding(key, event, condition, pressed);
    }

    /** @return 是否允许舍弃未保存的操作 */
    private boolean discard()
    {
        return !dirty || JournalMenu.confirm(this, "未保存的旅程", "继续会丢失上次存档之后的进度，确定继续？");
    }

    /** 开始独立的新一局。 */
    private void restart()
    {
        if (!busy && discard()) {
            game = new LocalGameService();
            dirty = false;
            slot = null;
            showPack(false);
            inform("新旅程已开始，魔法饼干的位置已重新抽取。");
        }
    }

    /** 窗口关闭与页眉退出共用保护逻辑。 */
    private void close()
    {
        if (!busy && discard()) {
            SwingUtilities.getWindowAncestor(this).dispose();
        }
    }

    /** 更新底栏消息。
     * @param text 提示内容
     */
    private void inform(String text)
    {
        message = text;
        repaint();
    }
}
