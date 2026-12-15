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

class CommandDispatchTest {

    private static final String OUTSIDE = "outside the main entrance of the university";
    private static final String THEATER = "in a lecture theater";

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

    @Test
    @DisplayName("Parser：多余空白和第三个词被忽略，仅取前两个词")
    void extraWhitespaceAndThirdWordAreIgnored() {
        LocalGameService service = new LocalGameService();

        CommandResult result = service.execute("  go   east   extra  ");

        assertTrue(result.getDisplayText().contains("You are " + THEATER + "."));
        assertFalse(result.isQuit());
    }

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

    @Test
    @DisplayName("LocalGameService：错误方向提示后保持原位置")
    void invalidDirectionKeepsState() {
        LocalGameService service = new LocalGameService();

        CommandResult result = service.execute("go north");

        assertEquals("There is no door!", result.getDisplayText());
        assertFalse(result.isQuit());
        assertTrue(service.getCurrentLocationDescription().contains("You are " + OUTSIDE + "."));
    }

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
