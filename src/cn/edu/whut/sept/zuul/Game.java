package cn.edu.whut.sept.zuul;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * 控制台游戏外壳，负责欢迎信息、输入循环、提示符、打印和结束。
 *
 * @author Michael Kölling and David J. Barnes
 * @version 1.0
 */
public class Game
{
    /** 执行玩家动作的游戏服务。 */
    private final GameService service;

    /** 创建使用本地游戏服务的游戏。 */
    public Game()
    {
        service = new LocalGameService();
    }

    /**
     * 显示欢迎信息并逐条处理命令，直到玩家单独输入 {@code quit} 或标准输入结束。
     */
    public void play()
    {
        printWelcome();
        BufferedReader reader = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8));
        while (true) {
            System.out.print("> ");
            String inputLine = readLine(reader);
            if (inputLine == null) {
                break;
            }
            CommandResult result = service.execute(inputLine);
            if (!result.getDisplayText().isEmpty()) {
                System.out.println(result.getDisplayText());
            }
            if (result.isQuit()) {
                break;
            }
        }
        System.out.println("Thank you for playing.  Good bye.");
    }

    /**
     * 从读取器读取一行，仅在输入结束时返回 {@code null}。
     *
     * @param reader 标准输入读取器
     * @return 读取到的单行文本，输入结束时返回 {@code null}
     * @throws UncheckedIOException 读取输入发生 {@link IOException} 时抛出
     */
    private String readLine(BufferedReader reader)
    {
        try {
            return reader.readLine();
        } catch (IOException exception) {
            throw new UncheckedIOException("Failed to read input", exception);
        }
    }

    /** 显示欢迎语、帮助入口和起始位置。 */
    private void printWelcome()
    {
        System.out.println();
        System.out.println("Welcome to the World of Zuul!");
        System.out.println("World of Zuul is a new, incredibly boring adventure game.");
        System.out.println("Type 'help' if you need help.");
        System.out.println();
        System.out.println(service.getCurrentLocationDescription());
    }
}
