package cn.edu.whut.sept.zuul;

import static cn.edu.whut.sept.zuul.JournalArt.*;

import java.awt.*;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** 使用模态便笺承载短时操作。只有确认后才向主界面送出选择。 */
final class JournalMenu extends JDialog
{
    /** 控件容器。 */
    private final JPanel paper = new JPanel();
    /** 输入框下方的错误提示。 */
    private final JLabel warning = new JLabel(" ", SwingConstants.CENTER);

    /** @param owner 所属界面
     * @param title 便笺标题
     */
    private JournalMenu(Component owner, String title)
    {
        super(SwingUtilities.getWindowAncestor(owner), title, ModalityType.APPLICATION_MODAL);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setResizable(false);
        paper.setLayout(new BoxLayout(paper, BoxLayout.Y_AXIS));
        paper.setBackground(new Color(0xf9e7c2));
        paper.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FAINT, 3), new EmptyBorder(18, 26, 20, 26)));
        setContentPane(paper);
        label(title, TITLE.deriveFont(Font.BOLD, 27f), RED);
        paper.add(Box.createVerticalStrut(12));
        getRootPane().registerKeyboardAction(event -> dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /** 添加一行居中文字。
     * @param value 显示内容
     * @param font 文字字体
     * @param ink 文字颜色
     */
    private void label(String value, Font font, Color ink)
    {
        JLabel label = new JLabel(value);
        label.setFont(font);
        label.setForeground(ink);
        label.setAlignmentX(Component.CENTER_ALIGNMENT);
        paper.add(label);
        paper.add(Box.createVerticalStrut(5));
    }

    /** 添加说明行。
     * @param value 显示内容
     */
    private void line(String value)
    {
        label(value, BODY.deriveFont(16f), INK);
    }

    /** 创建确认或取消按钮。
     * @param text 提示内容
     * @param primary 是否使用主按钮配色
     * @param run 确认时执行的操作
     * @return 加入界面的按钮
     */
    private JButton action(String text, boolean primary, Runnable run)
    {
        JButton button = new JButton(text);
        button.setFont(BODY.deriveFont(16f));
        button.setBackground(primary ? TEAL : CREAM);
        button.setForeground(primary ? CREAM : INK);
        button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(FAINT),
                new EmptyBorder(8, 26, 8, 26)));
        button.addActionListener(event -> run.run());
        return button;
    }

    /** 显示已排版的对话框。关闭、取消与 Escape 均不执行确认动作。
     * @param positive 确认按钮文字
     * @param run 确认时执行的操作
     */
    private void open(String positive, Runnable run)
    {
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttons.setOpaque(false);
        buttons.setPreferredSize(new Dimension(390, 42));
        if (run != null) {
            buttons.add(action("取消", false, this::dispose));
        }
        JButton accept = action(positive, true, run == null ? this::dispose : run);
        buttons.add(accept);
        paper.add(Box.createVerticalStrut(14));
        paper.add(buttons);
        getRootPane().setDefaultButton(accept);
        pack();
        setLocationRelativeTo(getOwner());
        setVisible(true);
    }

    /** 显示破坏性操作确认框。
     * @param owner 所属界面
     * @param title 提示标题
     * @param text 提示内容
     * @return 仅明确确认时返回真
     */
    static boolean confirm(Component owner, String title, String text)
    {
        JournalMenu menu = new JournalMenu(owner, title);
        menu.line(text);
        boolean[] accepted = {false};
        menu.open("确认", () -> {
            accepted[0] = true;
            menu.dispose();
        });
        return accepted[0];
    }

    /** 显示可复制的存档诊断，避免长路径撑宽窗口。
     * @param owner 所属界面
     * @param reason 失败原因
     */
    static void error(Component owner, String reason)
    {
        JournalMenu menu = new JournalMenu(owner, "存档操作未完成");
        menu.line("当前旅程仍然保留。请检查存档版本和文件权限。");
        JTextArea details = new JTextArea(reason, 4, 32);
        details.setFont(BODY.deriveFont(14f));
        details.setLineWrap(true);
        details.setWrapStyleWord(true);
        details.setEditable(false);
        menu.paper.add(new JScrollPane(details));
        menu.open("返回", null);
    }

    /** 存档允许手输新名称，读档只允许选择已有槽。
     * @param owner 所属界面
     * @param slots 数据库中已有的存档名
     * @param last 上一次同步的槽名
     * @param save 是否为保存操作
     * @param selected 确认后接收合法槽名
     */
    static void archive(Component owner, List<String> slots, String last, boolean save,
            Consumer<String> selected)
    {
        JournalMenu menu = new JournalMenu(owner, save ? "记录旅程" : "继续旅程");
        if (!save && slots.isEmpty()) {
            menu.line("还没有存档。先在手册上方选择「存档」。");
            menu.open("返回", null);
            return;
        }
        menu.line(save ? "输入新的存档名，或选择一个已有存档。" : "选择要恢复的存档。");
        JComboBox<String> box = new JComboBox<>(slots.toArray(new String[0]));
        box.setName("slot");
        box.setEditable(save);
        box.setFont(BODY.deriveFont(17f));
        box.setPreferredSize(new Dimension(405, 38));
        if (last != null && slots.contains(last)) {
            box.setSelectedItem(last);
        } else if (save) {
            box.setSelectedItem(SaveStore.DEFAULT_SLOT);
        }
        menu.paper.add(box);
        if (save) {
            menu.label("可用 1 至 32 个英文字母、数字、下划线或连字符。", BODY.deriveFont(14f), FAINT);
        }
        menu.warning.setForeground(RED);
        menu.warning.setFont(BODY.deriveFont(15f));
        menu.warning.setAlignmentX(Component.CENTER_ALIGNMENT);
        menu.paper.add(menu.warning);
        menu.open(save ? "保存" : "读取", () -> {
            Object value = save ? box.getEditor().getItem() : box.getSelectedItem();
            String name = value == null ? "" : value.toString();
            if (!SaveStore.isValidSlot(name)) {
                menu.warning.setText("请检查存档名的长度和字符。");
                return;
            }
            menu.dispose();
            selected.accept(name);
        });
    }

    /** 选择阅读偏好。
     * @param owner 所属界面
     * @param detail 是否提示地面物品
     * @param large 是否使用大号正文
     * @param apply 应用两个阅读选项
     */
    static void settings(Component owner, boolean detail, boolean large, BiConsumer<Boolean, Boolean> apply)
    {
        JournalMenu menu = new JournalMenu(owner, "阅读设置");
        JCheckBox hints = new JCheckBox("移动时提示地面物品", detail);
        JCheckBox size = new JCheckBox("使用大号正文与按钮文字", large);
        for (JCheckBox option : List.of(hints, size)) {
            option.setFont(BODY.deriveFont(17f));
            option.setForeground(INK);
            option.setOpaque(false);
            option.setAlignmentX(Component.CENTER_ALIGNMENT);
            menu.paper.add(option);
        }
        menu.line("保存旅程时会一同记录这两项设置。");
        menu.open("应用", () -> {
            menu.dispose();
            apply.accept(hints.isSelected(), size.isSelected());
        });
    }

    /** 详细查看房间。
     * @param owner 所属界面
     * @param page 本轮操作完成后的只读页面
     * @param items 地面物品摘要
     */
    static void inspect(Component owner, JournalPage page, String items)
    {
        Place site = place(page.room);
        JournalMenu menu = new JournalMenu(owner, site.name);
        menu.line(site.first);
        menu.line(site.second);
        menu.label(items, BODY.deriveFont(16f), TEAL);
        for (Item i : page.floor) {
            menu.line(item(i.getId()) + "   ·   " + i.getDescription() + "   ·   重量 " + i.getWeight());
        }
        menu.line("地面物品总重  " + Item.totalWeight(page.floor));
        menu.open("返回手册", null);
    }

    /** 玩法与快捷键。
     * @param owner 所属界面
     */
    static void help(Component owner)
    {
        JournalMenu menu = new JournalMenu(owner, "旅行指南");
        menu.line("点击相邻地标或按方向键移动。红色标签是你所在的位置。");
        menu.line("阶梯教室向北通往传送室，落点随机。退格键可逐步回退。");
        menu.line("按 L 查看四周，按 B 切换背包。点击物品旁的按钮取放。");
        menu.line("试着寻找魔法饼干，拾取后在背包中食用，负重上限会增加 2。");
        menu.line("按 Ctrl + S 存档，Ctrl + O 读档。退出前记得手动保存。");
        menu.line("用 Tab 选择按钮，空格键执行。按 Esc 关闭便笺。");
        menu.open("返回手册", null);
    }
}
