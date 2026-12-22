package cn.edu.whut.sept.zuul;

/** 保存一次解析得到的命令词、可选参数和额外词标记。未知命令仍可保留第二个词。 */
public class Command
{
    /** 通过校验的命令词，未知时为 {@code null}。 */
    private String commandWord;
    /** 输入中的第二个词，缺失时为 {@code null}。 */
    private String secondWord;
    /** 输入中第二个词之后是否还有额外词。 */
    private final boolean hasThirdWord;

    /**
     * 保存解析结果，命令词的校验由 {@link Parser} 完成。
     *
     * @param firstWord 有效命令词或 {@code null}
     * @param secondWord 可选参数或 {@code null}
     */
    public Command(String firstWord, String secondWord)
    {
        this(firstWord, secondWord, false);
    }

    /**
     * 保存包含额外词标记的解析结果，供解析器记录第二个词之后是否还有词。
     *
     * @param firstWord 有效命令词或 {@code null}
     * @param secondWord 可选参数或 {@code null}
     * @param hasThirdWord 第二个词之后是否还有额外词
     */
    Command(String firstWord, String secondWord, boolean hasThirdWord)
    {
        commandWord = firstWord;
        this.secondWord = secondWord;
        this.hasThirdWord = hasThirdWord;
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

    /**
     * 判断输入中第二个词之后是否还有额外词。
     *
     * @return 存在第三个或更多词时返回 {@code true}
     */
    boolean hasThirdWord()
    {
        return hasThirdWord;
    }
}
