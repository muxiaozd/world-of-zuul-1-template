package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.JournalArt.*;

import java.awt.*;
import java.awt.geom.QuadCurve2D;
import java.util.Map;
import java.util.function.Consumer;

/** 只给校园的六个地标指定纸面位置，连线与可走方向均取自本局地图。 */
final class CampusMap
{
    /** 地标中心，右上角是传送入口。 */
    private static final Map<String, Point> NODES = Map.of(
            "pub", new Point(761, 306), "outside", new Point(924, 275),
            "theater", new Point(1105, 290), "portal", new Point(1120, 186),
            "lab", new Point(916, 405), "office", new Point(1100, 409));
    /** 地图使用的图集。 */
    private final JournalArt art;

    /** @param art 共享的手册资源 */
    CampusMap(JournalArt art)
    {
        this.art = art;
    }

    /** 绘制地形、路线和无法直接前往的地点。
     * @param g 当前画布
     * @param page 本轮操作完成后的只读页面
     */
    void draw(Graphics2D g, JournalPage page)
    {
        heading(g, 932, 131, "学院地图", 25);
        g.drawImage(art.icons[12], 697, 156, 78, 78, null);
        text(g, "N", 736, 153, 16, Font.decode("Serif-BOLD-14"), 13, RED);
        g.setComposite(AlphaComposite.SrcOver.derive(0.53f));
        g.drawImage(art.icons[7], 819, 135, 137, 90, null);
        trees(g, 802, 178, 44);
        trees(g, 966, 175, 41);
        trees(g, 703, 398, 49);
        trees(g, 761, 375, 60);
        trees(g, 1004, 339, 36);
        g.drawImage(art.icons[15], 816, 415, 41, 36, null);
        g.setComposite(AlphaComposite.SrcOver);
        for (String from : NODES.keySet()) {
            for (String to : page.routes.getOrDefault(from, Map.of()).values()) {
                if (!NODES.containsKey(to) || (from.compareTo(to) > 0
                        && page.routes.get(to).containsValue(from))) {
                    continue;
                }
                Point a = NODES.get(from);
                Point b = NODES.get(to);
                boolean open = from.equals(page.room) || to.equals(page.room);
                g.setColor(open ? RED : FAINT);
                g.setStroke(new BasicStroke(open ? 2.7f : 2, BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND, 0, new float[]{4, 6}, 0));
                g.draw(new QuadCurve2D.Double(a.x, a.y, (a.x + b.x) / 2.0 - 14,
                        (a.y + b.y) / 2.0 + 17, b.x, b.y));
            }
        }
        g.setStroke(new BasicStroke(1));
        for (String id : NODES.keySet()) {
            if (page.routes.containsKey(id) && (!page.exits().containsValue(id) || id.equals(page.room))) {
                Point p = NODES.get(id);
                Graphics2D child = (Graphics2D) g.create();
                child.translate(p.x - 60, p.y - 38);
                landmark(child, id, id.equals(page.room), false);
                child.dispose();
            }
        }
    }

    /** 在可达地标上叠加方向按钮。
     * @param canvas 承载地标按钮的书页
     * @param page 本轮操作完成后的只读页面
     * @param move 选择相邻地点后的移动操作
     */
    void controls(BookCanvas canvas, JournalPage page, Consumer<String> move)
    {
        page.exits().forEach((direction, id) -> {
            Point p = NODES.get(id);
            if (p != null && !id.equals(page.room)) {
                canvas.button("map " + direction, "前往" + place(id).name,
                        p.x - 60, p.y - 38, 120, 100, () -> move.accept(direction),
                        (g, hot) -> landmark(g, id, false, hot));
            }
        });
    }

    /** 绘制不规则树丛。
     * @param g 当前画布
     * @param x 横向位置
     * @param y 纵向位置
     * @param size 绘制尺寸
     */
    private void trees(Graphics2D g, int x, int y, int size)
    {
        g.drawImage(art.icons[6], x - size / 2, y + 11, size * 2 / 3, size * 2 / 3, null);
        g.drawImage(art.icons[6], x, y, size, size, null);
    }

    /** 朱红色标签表示当前地点，青色标签表示将要前往的地点。
     * @param g 当前画布
     * @param id 地标编号
     * @param current 是否为当前地点
     * @param hot 地标是否被选中
     */
    private void landmark(Graphics2D g, String id, boolean current, boolean hot)
    {
        Place site = place(id);
        int size = current || hot ? 76 : 66;
        if (current || hot) {
            g.setColor(new Color(0xc4ffe7b0, true));
            g.fillOval(19, 0, 82, 79);
            g.setColor(current ? RED : TEAL);
            g.setStroke(new BasicStroke(2));
            g.drawOval(19, 0, 82, 79);
        }
        g.drawImage(art.icons[site.index], 60 - size / 2, 72 - size, size, size, null);
        int half = site.name.length() * 9 + 10;
        g.setColor(current ? RED : hot ? TEAL : new Color(0xf1fce5b9, true));
        g.fillPolygon(new int[]{55-half, 60-half, 55-half, 65+half, 60+half, 65+half},
                new int[]{71, 83, 96, 96, 83, 71}, 6);
        text(g, site.name, 60, 83, 2 * half, TITLE.deriveFont(Font.BOLD), 17,
                current || hot ? CREAM : INK);
    }
}
