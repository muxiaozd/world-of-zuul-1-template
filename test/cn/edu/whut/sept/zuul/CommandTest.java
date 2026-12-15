package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandTest {

    @Test
    @DisplayName("Command：带参数命令保留命令词和参数")
    void keepCommandWordAndSecondWord() {
        Command command = new Command("go", "east");

        assertEquals("go", command.getCommandWord());
        assertEquals("east", command.getSecondWord());
        assertTrue(command.hasSecondWord());
        assertFalse(command.isUnknown());
    }

    @Test
    @DisplayName("Command：缺少参数时第二个词为 null")
    void missingSecondWordIsNull() {
        Command command = new Command("go", null);

        assertEquals("go", command.getCommandWord());
        assertNull(command.getSecondWord());
        assertFalse(command.hasSecondWord());
        assertFalse(command.isUnknown());
    }

    @Test
    @DisplayName("Command：未知命令仍可保留第二个词")
    void unknownCommandCanKeepSecondWord() {
        Command command = new Command(null, "east");

        assertNull(command.getCommandWord());
        assertEquals("east", command.getSecondWord());
        assertTrue(command.isUnknown());
        assertTrue(command.hasSecondWord());
    }

    @Test
    @DisplayName("Command：未知命令且无参数")
    void unknownCommandWithoutParameters() {
        Command command = new Command(null, null);

        assertNull(command.getCommandWord());
        assertNull(command.getSecondWord());
        assertTrue(command.isUnknown());
        assertFalse(command.hasSecondWord());
    }
}
