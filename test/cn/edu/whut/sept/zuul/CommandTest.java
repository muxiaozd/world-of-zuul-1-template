package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 验证命令是否已知和是否携带参数可以独立判断。 */
class CommandTest {

    /** 方向由第二个词提供，命令名和参数必须分别读取。 */
    @Test
    @DisplayName("Command：带参数命令保留命令词和参数")
    void keepCommandWordAndSecondWord() {
        Command command = new Command("go", "east");

        assertEquals("go", command.getCommandWord());
        assertEquals("east", command.getSecondWord());
        assertTrue(command.hasSecondWord());
        assertFalse(command.isUnknown());
    }

    /** 缺少方向仍能识别移动命令，具体提示由处理器决定。 */
    @Test
    @DisplayName("Command：缺少参数时第二个词为 null")
    void missingSecondWordIsNull() {
        Command command = new Command("go", null);

        assertEquals("go", command.getCommandWord());
        assertNull(command.getSecondWord());
        assertFalse(command.hasSecondWord());
        assertFalse(command.isUnknown());
    }

    /** 即使首词无法识别，第二个词仍可保留供调用者检查。 */
    @Test
    @DisplayName("Command：未知命令仍可保留第二个词")
    void unknownCommandCanKeepSecondWord() {
        Command command = new Command(null, "east");

        assertNull(command.getCommandWord());
        assertEquals("east", command.getSecondWord());
        assertTrue(command.isUnknown());
        assertTrue(command.hasSecondWord());
    }

    /** 空输入不提供命令或参数，两个查询应分别反映这两项缺失。 */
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
