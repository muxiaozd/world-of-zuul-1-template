package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/** 将单行文本解析为命令，不访问控制台。 */
public class Parser
{
    /** 用于识别首词的命令注册表。 */
    private final CommandWords commands;

    /**
     * 使用指定命令注册表创建解析器。
     *
     * @param commands 用于识别首词的命令注册表，不能为 {@code null}
     */
    public Parser(CommandWords commands)
    {
        if (commands == null) {
            throw new IllegalArgumentException("commands must not be null");
        }
        this.commands = commands;
    }

    /**
     * 解析单行文本，以空白分词并保留前两个词和是否存在额外词的标记，保持大小写。
     * 空行和未知首词均产生未知命令。
     *
     * @param inputLine 单行输入文本，{@code null} 按空行处理
     * @return 解析出的命令，始终返回对象
     */
    public Command parse(String inputLine)
    {
        String word1 = null;
        String word2 = null;
        boolean hasThirdWord = false;
        String line = inputLine == null ? "" : inputLine;
        Scanner tokenizer = new Scanner(line);
        try {
            if (tokenizer.hasNext()) {
                word1 = tokenizer.next();
                if (tokenizer.hasNext()) {
                    word2 = tokenizer.next();
                    hasThirdWord = tokenizer.hasNext();
                }
            }
        } finally {
            tokenizer.close();
        }

        if (commands.isCommand(word1)) {
            return new Command(word1, word2, hasThirdWord);
        }
        return new Command(null, word2, hasThirdWord);
    }
}
