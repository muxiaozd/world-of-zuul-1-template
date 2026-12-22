package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.JournalArt.*;

import java.awt.*;
import java.awt.geom.Path2D;
import java.util.List;

/** 双页中无需接收输入的装帧、场景和物品说明。 */
final class BookPainting
{
    /** 共享图集。 */
    private final JournalArt art;
    /** 可点击地图。 */
    final CampusMap map;

    /** @param art 已解码的图集 */
    BookPainting(JournalArt art)
    {
        this.art = art;
        map = new CampusMap(art);
    }

    /** 绘制页眉、左侧旅行笔记和右侧地图。
     * @param g 当前画布
     * @param page 本轮操作完成后的只读页面
     * @param extra 正文和按钮的字号增量
     */
    void spread(Graphics2D g, JournalPage page, int extra)
    {
        g.setPaint(new GradientPaint(0, 0, new Color(0x34231b), 0, 82, BookCanvas.DESK));
        g.fillRect(0, 0, 1280, 80);
        g.drawImage(art.icons[12], 28, 6, 57, 57, null);
        text(g, "冒险者手册", 178, 34, 174, TITLE.deriveFont(Font.BOLD), 32, CREAM);
        g.setColor(new Color(0x84603d));
        g.drawLine(279, 22, 279, 49);
        text(g, "W O R L D   O F   Z U U L", 396, 36, 198, Font.decode("Serif"), 16, GOLD);
        g.drawImage(art.book, 12, 70, 1256, 726, null);
        Place site = place(page.room);
        heading(g, 345, 132, "第一章  ·  秋日学城", 19);
        text(g, site.name, 345, 183, 460, TITLE.deriveFont(Font.BOLD), 46, INK);
        scene(g, site);
        text(g, site.first, 345, 467, 488, TITLE, 22 + extra, INK);
        text(g, site.second, 345, 498, 488, TITLE, 22 + extra, INK);
        heading(g, 345, 544, "选择去向", 20);
        map.draw(g, page);
        rule(g, 696, 1168, 476);
        rule(g, 283, 320, 735);
        text(g, site.index < 0 ? "·" : "0" + (site.index + 1), 345, 734, 44,
                Font.decode("Serif-ITALIC"), 18, FAINT);
        rule(g, 370, 407, 735);
    }

    /** 从图集中按行列取景，四周留出两像素避免相邻插画串色。
     * @param g 当前画布
     * @param site 当前地点图注
     */
    private void scene(Graphics2D g, Place site)
    {
        int i = site.index;
        if (i < 0) {
            g.drawImage(art.icons[14], 245, 230, 200, 200, null);
            return;
        }
        int w = art.scenes.getWidth() / 2, h = art.scenes.getHeight() / 3;
        int x = i % 2 * w, y = i / 2 * h;
        g.setColor(new Color(0x72522a));
        g.drawRect(99, 218, 492, 222);
        g.drawImage(art.scenes, 102, 221, 589, 438, x + 2, y + 2, x + w - 2, y + h - 2, null);
        for (int a : new int[]{99, 591}) {
            for (int b : new int[]{218, 440}) {
                Graphics2D edge = (Graphics2D) g.create();
                edge.translate(a, b);
                edge.scale(a == 99 ? 1 : -1, b == 218 ? 1 : -1);
                Polygon corner = new Polygon(new int[]{-2, 27, -2}, new int[]{-2, -2, 27}, 3);
                edge.setColor(INK);
                edge.fill(corner);
                edge.setColor(GOLD);
                edge.draw(corner);
                edge.fillOval(3, 3, 6, 6);
                edge.dispose();
            }
        }
    }

    /** 绘制负重条、列表与空物品提示。
     * @param g 当前画布
     * @param page 本轮操作完成后的只读页面
     * @param pack 是否显示背包
     * @param extra 正文和按钮的字号增量
     */
    void inventory(Graphics2D g, JournalPage page, boolean pack, int extra)
    {
        List<Item> items = pack ? page.bag : page.floor;
        g.drawImage(art.icons[13], 1018, 488, 42, 42, null);
        text(g, "负重  " + page.weight + " / " + page.limit, 1116, 499, 108,
                BODY, 15 + extra, INK);
        g.setColor(new Color(0x806039));
        g.fillRoundRect(1064, 516, 104, 7, 6, 6);
        g.setColor(page.weight == page.limit ? RED : TEAL);
        g.fillRoundRect(1064, 516, (int) (104 * page.weight / page.limit), 7, 6, 6);
        if (items.isEmpty()) {
            g.drawImage(art.icons[pack ? 13 : 15], 873, 550, 118, 102, null);
            text(g, pack ? "背包还是空的" : "四下静悄悄的，没有可拾取的物品。", 932, 680, 465,
                    TITLE, 21 + extra, FAINT);
        }
        int row = 0;
        for (Item item : items) {
            int y = 563 + row++ * 46;
            g.drawImage(art.icons[icon(item.getId())], 699, y - 21, 43, 43, null);
            text(g, item(item.getId()), 818, y, 142, TITLE.deriveFont(Font.BOLD), 20 + extra, INK);
            text(g, "重量 " + item.getWeight(), 931, y, 84, BODY, 15 + extra, FAINT);
            g.setColor(new Color(0x4a73491c, true));
            g.drawLine(698, y + 23, 1166, y + 23);
        }
        if (!items.isEmpty()) {
            text(g, (pack ? "随身" : "地面") + "物品   ·   共 " + items.size()
                    + " 件   /   总重 " + Item.totalWeight(items), 835, 734, 285,
                    BODY, 15 + extra, FAINT);
        }
    }

    /** 底部行动反馈与存档状态。
     * @param g 当前画布
     * @param message 最近的操作反馈
     * @param slot 最近一次同步的槽名
     * @param dirty 是否存在未保存的更改
     * @param extra 正文和按钮的字号增量
     */
    void status(Graphics2D g, String message, String slot, boolean dirty, int extra)
    {
        g.drawImage(art.icons[14], 36, 797, 36, 36, null);
        g.setFont(BODY.deriveFont(16f + extra));
        g.setColor(CREAM);
        g.drawString(message, 85, 821);
        text(g, (slot == null ? "新旅程" : slot) + (dirty ? "  ·  未保存" : "  ·  单机"),
                1083, 815, 318, BODY, 15 + extra, GOLD);
    }

    /** 在深色按钮内绘制箭头，避免依赖字体是否提供方向符号。
     * @param g 当前画布
     * @param direction 出口方向
     * @param x 横向位置
     * @param y 纵向位置
     */
    static void arrow(Graphics2D g, String direction, int x, int y)
    {
        Graphics2D a = (Graphics2D) g.create();
        a.translate(x, y);
        int angle = List.of("east", "south", "west", "north").indexOf(direction);
        a.rotate(Math.max(0, angle) * Math.PI / 2);
        a.setStroke(new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        a.setColor(GOLD);
        a.drawLine(-10, 0, 10, 0);
        a.drawPolyline(new int[]{2, 10, 2}, new int[]{-7, 0, 7}, 3);
        a.drawPolyline(new int[]{-12, -7, -12}, new int[]{-4, 0, 4}, 3);
        a.dispose();
    }

    /** 查看和回退按钮的线描图标。
     * @param g 当前画布
     * @param look 是否绘制眼睛图标
     */
    static void actionIcon(Graphics2D g, boolean look)
    {
        g.setColor(INK);
        g.setStroke(new BasicStroke(2));
        Path2D path = new Path2D.Double();
        if (look) {
            path.moveTo(47, 23);
            path.quadTo(59, 6, 72, 23);
            path.quadTo(59, 40, 47, 23);
            g.fillOval(56, 19, 8, 8);
        } else {
            path.moveTo(70, 33);
            path.quadTo(73, 18, 57, 18);
            path.lineTo(49, 18);
            g.drawPolyline(new int[]{56, 49, 56}, new int[]{11, 18, 25}, 3);
        }
        g.draw(path);
    }
}
