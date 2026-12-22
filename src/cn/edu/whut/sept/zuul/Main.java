package cn.edu.whut.sept.zuul;

/** 文字版和图形版的共同程序入口。 */
public class Main {

    /**
     * 按启动参数选择图形手册或原有命令行。
     *
     * @param args 使用 {@code --gui} 打开图形版，默认进入命令行
     */
    public static void main(String[] args) {
        if (args.length == 1 && "--gui".equals(args[0])) {
            AdventureBook.launch();
            return;
        }
        Game game = new Game();
        game.play();
    }
}
