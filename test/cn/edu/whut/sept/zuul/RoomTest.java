package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** 独立验证单向出口映射，不依赖默认校园地图。 */
class RoomTest {

    /** 仅为起点设置北出口，终点不会自动获得南出口。 */
    @Test
    @DisplayName("Room：出口是单向的，不会自动生成反向出口")
    void exitIsOneWay() {
        Room from = new Room("起点");
        Room to = new Room("终点");

        from.setExit("north", to);

        assertSame(to, from.getExit("north"));
        assertNull(to.getExit("south"));
        assertNull(from.getExit("south"));
    }

    /** 同一方向重新绑定后应到达新目标，房间描述仍列出该方向。 */
    @Test
    @DisplayName("Room：同一方向重复设置出口会覆盖旧目标")
    void settingSameDirectionReplacesExit() {
        Room room = new Room("大厅");
        Room oldTarget = new Room("旧房间");
        Room newTarget = new Room("新房间");

        room.setExit("east", oldTarget);
        room.setExit("east", newTarget);

        assertSame(newTarget, room.getExit("east"));
        String description = room.getLongDescription();
        assertTrue(description.contains("大厅"));
        assertTrue(description.contains("east"));
        assertFalse(description.contains("旧房间"));
    }
}
