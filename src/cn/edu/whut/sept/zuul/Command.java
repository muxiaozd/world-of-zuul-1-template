package cn.edu.whut.sept.zuul;

/** 保存一次解析得到的命令词和可选参数。未知命令仍可保留第二个词。 */
public class Command
{
    /** 通过校验的命令词，未知时为 {@code null}。 */
    private String commandWord;
    /** 输入中的第二个词，缺失时为 {@code null}。 */
    private String secondWord;

    /**
     * 保存解析结果，命令词的校验由 {@link Parser} 完成。
     *
     * @param firstWord 有效命令词或 {@code null}
     * @param secondWord 可选参数或 {@code null}
     */
    public Command(String firstWord, String secondWord)
    {
        commandWord = firstWord;
        this.secondWord = secondWord;
    }

    /**
     * 读取命令词。
     *
     * @return 有效命令词，未知时返回 {@code null}
     */
    public String getCommandWord()
    {
        return commandWord;
    }

    /**
     * 读取参数。
     *
     * @return 第二个词，缺失时返回 {@code null}
     */
    public String getSecondWord()
    {
        return secondWord;
    }

    /**
     * 判断首词是否未被识别。
     *
     * @return 命令词为 {@code null} 时返回 {@code true}
     */
    public boolean isUnknown()
    {
        return (commandWord == null);
    }

    /**
     * 判断是否提供了参数。
     *
     * @return 第二个词非空引用时返回 {@code true}
     */
    public boolean hasSecondWord()
    {
        return (secondWord != null);
    }
}
