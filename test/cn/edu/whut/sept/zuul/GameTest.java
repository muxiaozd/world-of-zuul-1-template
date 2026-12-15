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

class GameTest {

    private static final String OUTSIDE = "outside the main entrance of the university";
    private static final String THEATER = "in a lecture theater";
    private static final String PUB = "in the campus pub";
    private static final String LAB = "in a computing lab";
    private static final String OFFICE = "in the computing admin office";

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

    @Test
    @DisplayName("Game：无效方向提示无门并停留在原地")
    void invalidDirectionKeepsPosition() {
        String output = runGame("go north\nquit\n");

        assertTrue(output.contains("There is no door!"));
        assertEquals(1, countOccurrences(output, "You are " + OUTSIDE + "."));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }

    @Test
    @DisplayName("Game：go 缺少方向时提示 Go where?")
    void goWithoutDirectionAsksWhere() {
        String output = runGame("go\nquit\n");

        assertTrue(output.contains("Go where?"));
        assertEquals(1, countOccurrences(output, "You are " + OUTSIDE + "."));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }

    @Test
    @DisplayName("Game：空行作为未知命令处理且游戏继续")
    void blankLineIsUnknownCommand() {
        String output = runGame("\nquit\n");

        assertTrue(output.contains("I don't know what you mean..."));
        assertEquals(1, countOccurrences(output, "You are " + OUTSIDE + "."));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }

    @Test
    @DisplayName("Game：大写命令不会被识别为有效命令")
    void uppercaseCommandsAreUnknown() {
        String output = runGame("HELP\nGO east\nquit\n");

        assertTrue(output.contains("I don't know what you mean..."));
        assertFalse(output.contains("Your command words are:"));
        assertFalse(output.contains("You are " + THEATER + "."));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }

    @Test
    @DisplayName("Game：quit now 提示后仍可继续游戏")
    void quitWithArgumentAllowsPlayToContinue() {
        String output = runGame("quit now\ngo east\nquit\n");

        assertTrue(output.contains("Quit what?"));
        assertTrue(output.contains("You are " + THEATER + "."));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }

    @Test
    @DisplayName("Game：单独 quit 正常结束游戏")
    void quitEndsGameNormally() {
        String output = runGame("quit\n");

        assertTrue(output.contains("Welcome to the World of Zuul!"));
        assertTrue(output.contains("Thank you for playing.  Good bye."));
    }

    private static void assertRoomReached(String input, String roomDescription, int expectedCount) {
        String output = runGame(input);
        assertEquals(expectedCount, countOccurrences(output, "You are " + roomDescription + "."),
                "应到达房间: " + roomDescription);
    }

    private static void assertHasWord(String output, String word) {
        Pattern pattern = Pattern.compile("(?<![A-Za-z0-9_])" + Pattern.quote(word) + "(?![A-Za-z0-9_])");
        assertTrue(pattern.matcher(output).find(), "帮助信息应包含命令词: " + word);
    }

    private static int countOccurrences(String text, String target) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(target, index)) >= 0) {
            count++;
            index += target.length();
        }
        return count;
    }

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
