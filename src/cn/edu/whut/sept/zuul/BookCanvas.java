package cn.edu.whut.sept.zuul;

import java.awt.*;
import java.awt.event.ActionEvent;
import javax.swing.*;

/** 书页以固定设计坐标排版，缩放时同步布局真实 Swing 按钮与焦点框。 */
abstract class BookCanvas extends JPanel
{
    /** 设计稿宽度、高度。 */
    static final int WIDTH = 1280, HEIGHT = 836;
    /** 书页外的深色桌面。 */
    static final Color DESK = new Color(0x201611);
    /** 正文字号增量。 */
    int extra;

    /** 自绘内容区域，保留 Swing 的键盘遍历和无障碍按钮语义。 */
    BookCanvas()
    {
        super(null);
        setBackground(DESK);
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
    }

    /** 一个按钮的局部绘制函数。 */
    interface Painter
    {
        /** 在原始设计尺寸中画出按钮。
         * @param g 当前画布
         * @param over 指针悬停或获得键盘焦点
         */
        void paint(Graphics2D g, boolean over);
    }

    /** @return 等比缩放倍数 */
    private double zoom()
    {
        return Math.min(getWidth() / (double) WIDTH, getHeight() / (double) HEIGHT);
    }

    /** @return 居中后左边距 */
    private int left()
    {
        return (int) ((getWidth() - WIDTH * zoom()) / 2);
    }

    /** @return 居中后上边距 */
    private int top()
    {
        return (int) ((getHeight() - HEIGHT * zoom()) / 2);
    }

    /** 按设计尺寸布局，避免实际点击位置和绘制位置分离。 */
    @Override public void doLayout()
    {
        double z = zoom();
        for (Component c : getComponents()) {
            Rectangle r = (Rectangle) ((JComponent) c).getClientProperty("layout");
            c.setBounds(left() + (int) Math.round(r.x * z), top() + (int) Math.round(r.y * z),
                    (int) Math.ceil(r.width * z), (int) Math.ceil(r.height * z));
        }
    }

    /** 在等比画布内绘制书本和固定内容。 */
    @Override protected void paintComponent(Graphics graphics)
    {
        super.paintComponent(graphics);
        Graphics2D g = JournalArt.graphics((Graphics2D) graphics.create());
        g.translate(left(), top());
        g.scale(zoom(), zoom());
        drawBook(g);
        g.dispose();
    }

    /** @param g 已缩放并居中的画布 */
    abstract void drawBook(Graphics2D g);

    /** 添加一个可通过 Tab 和空格键操作的按钮。
     * @param action 按钮标识
     * @param label 按钮文字
     * @param x 横向位置
     * @param y 纵向位置
     * @param w 控件宽度
     * @param h 控件高度
     * @param run 点击时执行的动作
     * @param painter 局部内容绘制函数
     * @return 加入界面的按钮
     */
    JButton button(String action, String label, int x, int y, int w, int h,
            Runnable run, Painter painter)
    {
        JButton control = new JButton(label) {
            @Override protected void paintComponent(Graphics canvas)
            {
                Graphics2D g = JournalArt.graphics((Graphics2D) canvas.create());
                g.scale(getWidth() / (double) w, getHeight() / (double) h);
                if (!isEnabled()) {
                    g.setComposite(AlphaComposite.SrcOver.derive(0.5f));
                }
                if (getModel().isPressed()) {
                    g.translate(0, 1);
                }
                painter.paint(g, getModel().isRollover() || hasFocus());
                if (hasFocus()) {
                    g.setStroke(new BasicStroke(2));
                    g.setColor(JournalArt.GOLD);
                    g.drawRoundRect(2, 2, w - 5, h - 5, 7, 7);
                }
                g.dispose();
            }
        };
        control.setName(action);
        control.setToolTipText(label);
        control.setOpaque(false);
        control.setBorderPainted(false);
        control.setContentAreaFilled(false);
        control.setRolloverEnabled(true);
        control.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        control.addActionListener(event -> run.run());
        control.putClientProperty("layout", new Rectangle(x, y, w, h));
        add(control);
        return control;
    }

    /** 绑定本窗口内的快捷键。
     * @param key 键盘组合
     * @param action 触发时执行的动作
     */
    void bind(String key, Runnable action)
    {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override public void actionPerformed(ActionEvent event)
            {
                action.run();
            }
        });
    }
}
