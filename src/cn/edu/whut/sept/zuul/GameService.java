package cn.edu.whut.sept.zuul;

/**
 * 游戏服务接口，接收单行文本动作并返回执行结果。
 */
public interface GameService
{
    /**
     * 执行一条单行文本动作。
     *
     * @param inputLine 玩家输入的一行文本动作
     * @return 不可变的命令执行结果
     */
    CommandResult execute(String inputLine);

    /**
     * 获取当前所在位置的描述。
     *
     * @return 当前房间的位置与出口信息
     */
    String getCurrentLocationDescription();
}
