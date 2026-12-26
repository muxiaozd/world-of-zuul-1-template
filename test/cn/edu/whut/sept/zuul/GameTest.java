package cn.edu.whut.sept.zuul;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 按原版会话输入检查命令行回显，保留扩充功能之前的行为基线。 */
class GameTest {

    /** 校门的位置提示片段。 */
    private static final String OUTSIDE = "outside the main entrance of the university";
    /** 阶梯教室的位置提示片段。 */
    private static final String THEATER = "in a lecture theater";
    /** 酒馆的位置提示片段。 */
    private static final String PUB = "in the campus pub";
    /** 实验室的位置提示片段。 */
    private static final String LAB = "in a computing lab";
    /** 办公室的位置提示片段。 */
    private static final String OFFICE = "in the computing admin office";

    /** 帮助中保留三个原版命令，同时允许加入更多命令。 */
    @Test
    @DisplayName("Game：help 输出原版帮助信息和基础命令词")
    void helpShowsOriginalHelpAndCoreCommands() {
        String output = runGame("help\nquit\n");

        assertTrue(output.contains("You are lost. You are alone. You wander"));
        assertTrue(output.contains("around at the university."));
        assertTrue(output.contains("Your command words are:"));
        assertHasWord(output, "go");
        assertHasWord(output, "quit");
        assertHasWord(output, "help");
    }

    /** 用独立会话遍历原版的四对出口，允许地图另增传送入口。 */
    @Test
    @DisplayName("Game：地图存在八个有向出口")
    void eightDirectedExitsWork() {
        assertRoomReached("go east\nquit\n", THEATER, 1);
        assertRoomReached("go south\nquit\n", LAB, 1);
        assertRoomReached("go west\nquit\n", PUB, 1);
        assertRoomReached("go east\ngo west\nquit\n", OUTSIDE, 2);
        assertRoomReached("go west\ngo east\nquit\n", OUTSIDE, 2);
        assertRoomReached("go south\ngo north\nquit\n", OUTSIDE, 2);
        assertRoomReached("go south\ngo east\nquit\n", OFFICE, 1);
        assertRoomReached("go south\ngo east\ngo west\nquit\n", LAB, 2);
    }

    /** 校门没有北出口，错误提示后不应重复输出到达信息。 */
    @Test
    @DisplayName("Game：无效方向提示无门并停留在原地")
    void invalidDirectionKeepsPosition() {
        String output = runGame("go north\nquit\n");

        assertTrue(output.contains("There is no door!"));
        assertEquals(1, countOccurrences(output, "You are " + OUTSIDE + "."));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }

    /** 单独输入移动命令需要提示补充方向，同时允许正常退出。 */
    @Test
    @DisplayName("Game：go 缺少方向时提示 Go where?")
    void goWithoutDirectionAsksWhere() {
        String output = runGame("go\nquit\n");

        assertTrue(output.contains("Go where?"));
        assertEquals(1, countOccurrences(output, "You are " + OUTSIDE + "."));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }

    /** 空行触发未知命令提示，随后的退出命令仍应生效。 */
    @Test
    @DisplayName("Game：空行作为未知命令处理且游戏继续")
    void blankLineIsUnknownCommand() {
        String output = runGame("\nquit\n");

        assertTrue(output.contains("I don't know what you mean..."));
        assertEquals(1, countOccurrences(output, "You are " + OUTSIDE + "."));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }

    /** 大写帮助和移动命令不触发对应处理器。 */
    @Test
    @DisplayName("Game：大写命令不会被识别为有效命令")
    void uppercaseCommandsAreUnknown() {
        String output = runGame("HELP\nGO east\nquit\n");

        assertTrue(output.contains("I don't know what you mean..."));
        assertFalse(output.contains("Your command words are:"));
        assertFalse(output.contains("You are " + THEATER + "."));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }

    /** 在带参数的退出请求之后移动，确认循环仍在读取输入。 */
    @Test
    @DisplayName("Game：quit now 提示后仍可继续游戏")
    void quitWithArgumentAllowsPlayToContinue() {
        String output = runGame("quit now\ngo east\nquit\n");

        assertTrue(output.contains("Quit what?"));
        assertTrue(output.contains("You are " + THEATER + "."));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }

    /** 最短会话也应包含欢迎信息和正常退出时的告别语。 */
    @Test
    @DisplayName("Game：单独 quit 正常结束游戏")
    void quitEndsGameNormally() {
        String output = runGame("quit\n");

        assertTrue(output.contains("Welcome to the World of Zuul!"));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }

    /** 统计目的地描述出现次数，包含开局或重复进房时的回显。
     * @param input 模拟的命令行输入
     * @param roomDescription 房间的简短英文描述
     * @param expectedCount 到达提示应出现的次数
     */
    private static void assertRoomReached(String input, String roomDescription, int expectedCount) {
        String output = runGame(input);
        assertEquals(expectedCount, countOccurrences(output, "You are " + roomDescription + "."),
                "应到达房间: " + roomDescription);
    }

    /** 按单词边界核对帮助列表，避免子串误判。
     * @param output 完整会话输出
     * @param word 待查的命令名称
     */
    private static void assertHasWord(String output, String word) {
        Pattern pattern = Pattern.compile("(?<![A-Za-z0-9_])" + Pattern.quote(word) + "(?![A-Za-z0-9_])");
        assertTrue(pattern.matcher(output).find(), "帮助信息应包含命令词: " + word);
    }

    /** 统计互不重叠的匹配。
     * @param text 待查文本
     * @param target 非空目标串
     * @return 目标串出现次数
     */
    private static int countOccurrences(String text, String target) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(target, index)) >= 0) {
            count++;
            index += target.length();
        }
        return count;
    }

    /** 以 UTF-8 重放一局命令并在结束时还原标准流。
     * @param input 含换行符的命令序列
     * @return 控制台的完整输出
     */
    private static String runGame(String input) {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)));
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            new Game().play();
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
        return output.toString(StandardCharsets.UTF_8);
    }
}
