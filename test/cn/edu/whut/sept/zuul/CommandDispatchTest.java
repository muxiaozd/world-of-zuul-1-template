package cn.edu.whut.sept.zuul;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 从注册、输入解析到执行，验证命令表与控制台的协作。 */
class CommandDispatchTest {

    /** 校门的位置提示片段。 */
    private static final String OUTSIDE = "outside the main entrance of the university";
    /** 阶梯教室的位置提示片段。 */
    private static final String THEATER = "in a lecture theater";

    /** 仅注册一次临时命令，检查帮助和处理器是否同时可用。 */
    @Test
    @DisplayName("CommandWords：注册测试命令后即可识别、列出并执行")
    void registeredCommandIsRecognizedListedAndExecuted() {
        LocalGameService service = new LocalGameService();
        service.registerCommand("dance", command -> new CommandResult(
                command.hasSecondWord() ? "You dance " + command.getSecondWord() : "You dance", false));

        assertTrue(service.execute("help").getDisplayText().contains("dance"));
        CommandResult result = service.execute("dance wildly");
        assertEquals("You dance wildly", result.getDisplayText());
        assertFalse(result.isQuit());
    }

    /** 空白会让一个命令名拆成多个词，注册时应拒绝这类名称及重复名称。 */
    @Test
    @DisplayName("CommandWords：注册时拒绝重复名和包含空白的名字")
    void registerRejectsDuplicateAndWhitespaceNames() {
        CommandWords commands = new CommandWords();
        commands.register("dance", command -> new CommandResult("You dance", false));

        assertThrows(IllegalArgumentException.class,
                () -> commands.register("dance", command -> new CommandResult("Again", false)));
        assertThrows(IllegalArgumentException.class,
                () -> commands.register("go east", command -> new CommandResult("Bad", false)));
        assertThrows(IllegalArgumentException.class,
                () -> commands.register("da\tnc\te", command -> new CommandResult("Bad", false)));
        assertFalse(commands.isCommand("go east"));
        assertFalse(commands.isCommand("da\tnc\te"));
    }

    /** 在两个服务中分别向东西移动，检查一局的位置不会改变另一局。 */
    @Test
    @DisplayName("LocalGameService：两个实例的地图和当前位置互相独立")
    void serviceInstancesHaveIndependentState() {
        LocalGameService first = new LocalGameService();
        LocalGameService second = new LocalGameService();

        first.execute("go east");

        assertTrue(first.getCurrentLocationDescription().contains("You are " + THEATER + "."));
        assertTrue(second.getCurrentLocationDescription().contains("You are " + OUTSIDE + "."));
        second.execute("go west");
        assertTrue(first.getCurrentLocationDescription().contains("You are " + THEATER + "."));
        assertTrue(second.getCurrentLocationDescription().contains("in the campus pub"));
    }

    /** 检查原版移动命令对多余空白和第三词的兼容行为。存档命令另行校验第三词。 */
    @Test
    @DisplayName("Parser：多余空白和第三个词被忽略，仅取前两个词")
    void extraWhitespaceAndThirdWordAreIgnored() {
        LocalGameService service = new LocalGameService();

        CommandResult result = service.execute("  go   east   extra  ");

        assertTrue(result.getDisplayText().contains("You are " + THEATER + "."));
        assertFalse(result.isQuit());
    }

    /** 调用者根据退出标记决定是否继续读取输入，带参数的退出请求必须被拒绝。 */
    @Test
    @DisplayName("LocalGameService：单独 quit 返回退出标记，quit 带参数不退出")
    void quitFlagBehavior() {
        LocalGameService service = new LocalGameService();

        CommandResult quit = service.execute("quit");
        assertTrue(quit.isQuit());
        assertEquals("", quit.getDisplayText());

        CommandResult quitWithArgument = service.execute("quit now");
        assertFalse(quitWithArgument.isQuit());
        assertEquals("Quit what?", quitWithArgument.getDisplayText());
    }

    /** 没有北出口时，既不能改变起点也不能终止游戏。 */
    @Test
    @DisplayName("LocalGameService：错误方向提示后保持原位置")
    void invalidDirectionKeepsState() {
        LocalGameService service = new LocalGameService();

        CommandResult result = service.execute("go north");

        assertEquals("There is no door!", result.getDisplayText());
        assertFalse(result.isQuit());
        assertTrue(service.getCurrentLocationDescription().contains("You are " + OUTSIDE + "."));
    }

    /** 用空输入流模拟输入结束，核对欢迎与告别输出并恢复标准流。 */
    @Test
    @DisplayName("Game：标准输入 EOF 时正常结束并输出告别语")
    void gameHandlesEof() {
        InputStream originalIn = System.in;
        PrintStream originalOut = System.out;
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try {
            System.setIn(new ByteArrayInputStream(new byte[0]));
            System.setOut(new PrintStream(output, true, StandardCharsets.UTF_8));
            new Game().play();
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
        String text = output.toString(StandardCharsets.UTF_8);
        assertTrue(text.contains("Welcome to the World of Zuul!"));
        assertTrue(text.contains("Thank you for playing.  Good bye."));
    }
}
