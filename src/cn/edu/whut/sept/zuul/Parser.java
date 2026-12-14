package cn.edu.whut.sept.zuul;

import java.util.Scanner;

/** 从标准输入按行读取命令，参数的含义由游戏决定。 */
public class Parser
{
    /** 用于识别首词的命令表。 */
    private CommandWords commands;
    /** 跨轮次复用的标准输入读取器。 */
    private Scanner reader;

    /** 绑定标准输入并初始化命令表。 */
    public Parser()
    {
        commands = new CommandWords();
        reader = new Scanner(System.in);
    }

    /**
     * 读取一行，以空白分词，只取前两个词。空行和未知首词均产生未知命令。
     *
     * @return 本轮命令，始终返回对象
     * @throws java.util.NoSuchElementException 输入流中已没有下一行时抛出
     */
    public Command getCommand()
    {
        String inputLine;
        String word1 = null;
        String word2 = null;

        System.out.print("> ");

        inputLine = reader.nextLine();

        // 在单独的一行中分词，避免缺少参数时读到下一条命令。
        Scanner tokenizer = new Scanner(inputLine);
        if(tokenizer.hasNext()) {
            word1 = tokenizer.next();   
            if(tokenizer.hasNext()) {
                word2 = tokenizer.next();
            }
        }

        if(commands.isCommand(word1)) {
            return new Command(word1, word2);
        }
        else {
            return new Command(null, word2);
        }
    }

    /** 显示解析器能够识别的全部命令词。 */
    public void showCommands()
    {
        commands.showAll();
    }
}
