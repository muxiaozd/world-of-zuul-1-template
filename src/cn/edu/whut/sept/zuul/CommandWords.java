package cn.edu.whut.sept.zuul;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 唯一的命令注册表，按注册顺序保存命令词与处理方法。
 */
public class CommandWords
{
    /**
     * 命令处理方法，接收解析后的命令并返回执行结果。
     */
    @FunctionalInterface
    public interface CommandHandler
    {
        /**
         * 处理一条已识别的命令。
         *
         * @param command 解析得到的命令
         * @return 命令执行结果
         */
        CommandResult execute(Command command);
    }

    /** 命令词到处理方法的映射，迭代顺序即帮助显示顺序。 */
    private final Map<String, CommandHandler> handlers;

    /** 创建空的命令注册表。 */
    public CommandWords()
    {
        handlers = new LinkedHashMap<>();
    }

    /**
     * 注册一个命令词及其处理方法，结果立即用于识别、帮助显示和执行。
     *
     * @param name 区分大小写且不含空白的命令词，不能为 {@code null} 或空字符串
     * @param handler 命令处理方法，不能为 {@code null}
     * @throws IllegalArgumentException 命令词为空、包含空白、已注册或处理方法为空时抛出
     */
    public void register(String name, CommandHandler handler)
    {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("name must not be empty");
        }
        for (int i = 0; i < name.length(); i++) {
            if (Character.isWhitespace(name.charAt(i))) {
                throw new IllegalArgumentException("name must not contain whitespace");
            }
        }
        if (handler == null) {
            throw new IllegalArgumentException("handler must not be null");
        }
        if (handlers.containsKey(name)) {
            throw new IllegalArgumentException("command already registered: " + name);
        }
        handlers.put(name, handler);
    }

    /**
     * 判断命令词是否已在注册表中，区分大小写。
     *
     * @param name 待识别的首词，空行对应 {@code null}
     * @return 已注册该命令词时返回 {@code true}
     */
    public boolean isCommand(String name)
    {
        return name != null && handlers.containsKey(name);
    }

    /**
     * 按注册顺序生成帮助信息中的命令列表。
     *
     * @return 以两个空格分隔每个命令词、末尾带两个空格的文本
     */
    public String describeCommands()
    {
        StringBuilder description = new StringBuilder();
        for (String command : handlers.keySet()) {
            description.append(command).append("  ");
        }
        return description.toString();
    }

    /**
     * 查询命令词对应的处理方法。
     *
     * @param name 已注册的命令词
     * @return 对应的处理方法，未注册时返回 {@code null}
     */
    CommandHandler getHandler(String name)
    {
        return handlers.get(name);
    }
}
