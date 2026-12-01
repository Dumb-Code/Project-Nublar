package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The look count of the hover box: the ticks in a row that the player looks at one target. The
 * box shows from {@link HoverLook#SHOW_AFTER_TICKS}; a new target or a look away starts again.
 */
class HoverLookTest {
    private static final BlockPos MACHINE = new BlockPos(4, 64, -2);
    private static final BlockPos OTHER_MACHINE = new BlockPos(9, 64, -2);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void fiveTicksOnOneTargetShows() {
        HoverLook look = new HoverLook();
        for (int tick = 1; tick < HoverLook.SHOW_AFTER_TICKS; tick++) {
            assertEquals(tick, look.tick(MACHINE));
        }
        int count = look.tick(MACHINE);
        assertEquals(5, HoverLook.SHOW_AFTER_TICKS);
        assertTrue(count >= HoverLook.SHOW_AFTER_TICKS, "the fifth tick shows the box");
        assertEquals(6, look.tick(MACHINE.immutable()), "an equal position is the same target");
    }

    @Test
    void aNewTargetStartsAgain() {
        HoverLook look = new HoverLook();
        for (int tick = 0; tick < HoverLook.SHOW_AFTER_TICKS; tick++) {
            look.tick(MACHINE);
        }
        assertEquals(1, look.tick(OTHER_MACHINE));
        assertEquals(1, look.tick(MACHINE), "going back to the first target starts again too");
    }

    @Test
    void lookingAwayResets() {
        HoverLook look = new HoverLook();
        for (int tick = 0; tick < HoverLook.SHOW_AFTER_TICKS; tick++) {
            look.tick(MACHINE);
        }
        assertEquals(0, look.tick(null));
        assertEquals(1, look.tick(MACHINE));
    }
}
