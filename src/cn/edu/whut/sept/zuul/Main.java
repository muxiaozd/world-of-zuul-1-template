package cn.edu.whut.sept.zuul;

/** 控制台程序入口。 */
public class Main {

    /**
     * 创建游戏并进入命令循环。
     *
     * @param args 启动参数，当前版本未使用
     */
    public static void main(String[] args) {
        Game game = new Game();
        game.play();
    }
}
