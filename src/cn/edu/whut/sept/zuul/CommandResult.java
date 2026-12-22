package cn.edu.whut.sept.zuul;

/**
 * 一次命令执行的结果，保存需要显示的文本和退出标记。
 */
public final class CommandResult
{
    /** 执行命令后需要显示给玩家的文本，可为空字符串。 */
    private final String displayText;
    /** 是否应结束游戏循环。 */
    private final boolean quit;
    /** 本次操作是否已成功将进度写入存档或从存档恢复。 */
    private final boolean progressSynced;

    /**
     * 创建不可变的命令执行结果。
     *
     * @param displayText 需要显示的文本，不能为 {@code null}
     * @param quit 是否结束游戏循环
     */
    public CommandResult(String displayText, boolean quit)
    {
        this(displayText, quit, false);
    }

    /**
     * 构造已完成进度同步的结果，界面无需解析控制台提示。
     *
     * @param text 提示文本
     * @return 保存或读取成功的结果
     */
    static CommandResult progress(String text)
    {
        return new CommandResult(text, false, true);
    }

    /** @return 是否已成功完成保存或读档 */
    boolean isProgressSynced()
    {
        return progressSynced;
    }

    /**
     * @param displayText 提示文本
     * @param quit 是否退出
     * @param progressSynced 存档是否已与当前局同步
     */
    private CommandResult(String displayText, boolean quit, boolean progressSynced)
    {
        this.progressSynced = progressSynced;
        if (displayText == null) {
            throw new IllegalArgumentException("displayText must not be null");
        }
        this.displayText = displayText;
        this.quit = quit;
    }

    /**
     * 读取需要显示的文本。
     *
     * @return 显示文本，无内容时为空字符串
     */
    public String getDisplayText()
    {
        return displayText;
    }

    /**
     * 判断执行结果是否要求退出。
     *
     * @return 需要结束游戏循环时返回 {@code true}
     */
    public boolean isQuit()
    {
        return quit;
    }
}
