package cn.edu.whut.sept.zuul;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import javax.imageio.ImageIO;

/** 手册的插图、字体和绘图工具。图集只解码一次，窗口缩放时重用。 */
final class JournalArt
{
    /** 书页墨色和装帧配色。 */
    static final Color INK = new Color(0x392314), FAINT = new Color(0x755034),
            RED = new Color(0x922f22), GOLD = new Color(0xe8c384),
            TEAL = new Color(0x174d48), CREAM = new Color(0xffedc4);
    /** 中文正文与标题优先使用本地字体，其他环境使用系统逻辑字体。 */
    static final Font BODY = font("Microsoft YaHei", "PingFang SC", "Noto Sans CJK SC");
    /** 手写标题字体。 */
    static final Font TITLE = font("KaiTi", "STKaiti", "Kaiti SC", "Noto Serif CJK SC");
    /** 地点名称、图集序号和画面说明，按稳定编号匹配。 */
    static final Map<String, Place> PLACES = Map.of(
            "outside", new Place(0, "学院正门", "金黄的藤蔓爬过拱门。风从山间吹来，",
                    "越过石板路，捎来了远处的钟声。"),
            "theater", new Place(1, "阶梯教室", "光穿过彩色玻璃，照亮一排排木椅。",
                    "北侧的门缝里，透出一线不安分的蓝光。"),
            "pub", new Place(2, "校园酒馆", "炉火噼啪作响，空气里浮着麦芽香。",
                    "吧台上搁着几只铜杯，客人们已不见踪影。"),
            "lab", new Place(3, "计算实验室", "黄铜齿轮缓缓咬合，仪器在桌上低鸣。",
                    "一缕阳光落在工作台上，照亮了细小的灰尘。"),
            "office", new Place(4, "教务办公室", "厚窗帘遮住了半扇窗。摊开的羊皮纸旁，",
                    "一支羽毛笔斜倚在墨水瓶上。"),
            "portal", new Place(5, "传送室", "石拱门内蓝光回旋。", "落点无法预知。"));
    /** 物品名称与图集的对应顺序。 */
    private static final String[] ITEMS = {"book", "laptop", "key", "cookie"};
    /** 简短的物品中文名称。 */
    private static final String[] NAMES = {"计算机课本", "便携电脑", "黄铜钥匙", "魔法饼干"};
    /** 书本与场景原图。 */
    final BufferedImage book = read("book"), scenes = read("scenes");
    /** 4 × 4 图集中的透明底建筑、道具和装饰。 */
    final BufferedImage[] icons = new BufferedImage[16];

    /** 将纸白转为透明度，保留线条抗锯齿，再缩小地图图标。 */
    JournalArt()
    {
        BufferedImage sheet = read("icons");
        for (int i = 0; i < icons.length; i++) {
            int width = sheet.getWidth() / 4;
            int height = sheet.getHeight() / 4;
            BufferedImage tile = sheet.getSubimage(i % 4 * width, i / 4 * height, width, height);
            BufferedImage ink = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int rgb = tile.getRGB(x, y);
                    int min = Math.min(rgb >> 16 & 255, Math.min(rgb >> 8 & 255, rgb & 255));
                    int alpha = Math.min(255, Math.max(0, (248 - min) * 6));
                    ink.setRGB(x, y, (alpha << 24) | (rgb & 0xffffff));
                }
            }
            icons[i] = new BufferedImage(156, 156, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = graphics(icons[i].createGraphics());
            g.drawImage(ink, 0, 0, 156, 156, null);
            g.dispose();
        }
    }

    /** 一处地点的中文图注与图集位置。 */
    static final class Place
    {
        /** 图集序号。 */
        final int index;
        /** 标题与两行场景文字。 */
        final String name, first, second;

        /** @param index 图集序号
         * @param name 地点名称
         * @param first 首行
         * @param second 次行
         */
        Place(int index, String name, String first, String second)
        {
            this.index = index;
            this.name = name;
            this.first = first;
            this.second = second;
        }
    }

    /** @param id 地点编号
     * @return 未配置插画的地点以编号代替
     */
    static Place place(String id)
    {
        return PLACES.getOrDefault(id, new Place(-1, id, "手册上还没有这里的插画。", ""));
    }

    /** @param id 物品编号
     * @return 物品图标下标
     */
    static int icon(String id)
    {
        for (int i = 0; i < ITEMS.length; i++) {
            if (ITEMS[i].equals(id)) {
                return 8 + i;
            }
        }
        return 14;
    }

    /** @param id 物品编号
     * @return 物品名
     */
    static String item(String id)
    {
        int i = icon(id) - 8;
        return i < NAMES.length ? NAMES[i] : id;
    }

    /** @param names 备选字体
     * @return 支持中文的可用字体
     */
    private static Font font(String... names)
    {
        for (String name : names) {
            Font face = new Font(name, Font.PLAIN, 16);
            if (!"Dialog".equals(face.getFamily()) && face.canDisplay('冒')) {
                return face;
            }
        }
        return new Font(Font.DIALOG, Font.PLAIN, 16);
    }

    /** @param name 资源文件名
     * @return 解码后的图片
     */
    private static BufferedImage read(String name)
    {
        try (InputStream stream = JournalArt.class.getResourceAsStream("/journal/" + name + ".png")) {
            if (stream != null) {
                BufferedImage image = ImageIO.read(stream);
                if (image != null) {
                    return image;
                }
            }
            throw new IOException(name);
        } catch (IOException exception) {
            throw new IllegalStateException("无法读取手册插图 " + name, exception);
        }
    }

    /** @param g 独立画布
     * @return 启用插值和文字抗锯齿的画布
     */
    static Graphics2D graphics(Graphics2D g)
    {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        return g;
    }

    /** 以给定中心和最大宽度绘制单行文字，长名称自动缩小。
     * @param g 当前画布
     * @param value 显示内容
     * @param x 横向位置
     * @param y 纵向位置
     * @param width 文字占用的最大宽度
     * @param face 字形
     * @param size 绘制尺寸
     * @param color 文字颜色
     */
    static void text(Graphics2D g, String value, int x, int y, int width,
            Font face, int size, Color color)
    {
        g.setFont(face.deriveFont((float) size));
        int length = g.getFontMetrics().stringWidth(value);
        if (length > width) {
            g.setFont(face.deriveFont((float) size * width / length));
        }
        FontMetrics fm = g.getFontMetrics();
        g.setColor(color);
        g.drawString(value, x - fm.stringWidth(value) / 2,
                y + (fm.getAscent() - fm.getDescent()) / 2);
    }

    /** 以菱形收尾的分隔线。
     * @param g 当前画布
     * @param x 横向位置
     * @param end 右端点位置
     * @param y 纵向位置
     */
    static void rule(Graphics2D g, int x, int end, int y)
    {
        g.setColor(new Color(0x98602f));
        g.setStroke(new BasicStroke(1));
        g.drawLine(x, y, end, y);
        for (int at : new int[]{x, end}) {
            g.fillPolygon(new int[]{at - 4, at, at + 4, at}, new int[]{y, y - 3, y, y + 3}, 4);
        }
    }

    /** 绘制手册小标题。
     * @param g 当前画布
     * @param center 标题中心的横坐标
     * @param y 纵向位置
     * @param caption 标题文字
     * @param size 绘制尺寸
     */
    static void heading(Graphics2D g, int center, int y, String caption, int size)
    {
        int gap = size * caption.length() / 2 + 15;
        rule(g, center - 236, center - gap, y);
        rule(g, center + gap, center + 236, y);
        text(g, caption, center, y, gap * 2 - 12, TITLE.deriveFont(Font.BOLD), size, RED);
    }

    /** 绘制八角切边按钮，内线随底色切换。
     * @param g 当前画布
     * @param w 控件宽度
     * @param h 控件高度
     * @param solid 是否使用深色底纹
     * @param over 指针悬停或获得键盘焦点
     */
    static void frame(Graphics2D g, int w, int h, boolean solid, boolean over)
    {
        Polygon p = new Polygon(new int[]{7, w-8, w-1, w-1, w-8, 7, 0, 0},
                new int[]{1, 1, 8, h-9, h-2, h-2, h-9, 8}, 8);
        g.setPaint(solid ? new GradientPaint(0, 0, over ? new Color(0x36776b) : new Color(0x246059),
                0, h, TEAL.darker()) : new GradientPaint(0, 0, over ? CREAM : new Color(0x66fff4d4, true),
                0, h, new Color(0x40b57935, true)));
        g.fill(p);
        g.setColor(solid ? INK : new Color(0x996332));
        g.draw(p);
        if (solid) {
            g.setColor(GOLD);
            g.drawRoundRect(4, 5, w - 10, h - 11, 10, 10);
        }
    }
}
