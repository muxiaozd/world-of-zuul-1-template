package cn.edu.whut.sept.zuul;

/** 维护解析和帮助信息共用的命令词表。 */
public class CommandWords
{
    /** 按帮助信息中的显示顺序排列的命令词。 */
    private static final String[] validCommands = {
            "go", "quit", "help"
    };

    /** 创建使用共享词表的校验器。 */
    public CommandWords()
    {
    }

    /**
     * 区分大小写，逐项匹配完整命令词。
     *
     * @param aString 输入的首词，空行对应 {@code null}
     * @return 词表包含该词时返回 {@code true}，否则返回 {@code false}
     */
    public boolean isCommand(String aString)
    {
        for(int i = 0; i < validCommands.length; i++) {
            if(validCommands[i].equals(aString))
                return true;
        }
        return false;
    }

    /** 在控制台的一行内列出可用命令。 */
    public void showAll()
    {
        for(String command: validCommands) {
            System.out.print(command + "  ");
        }
        System.out.println();
    }
}
