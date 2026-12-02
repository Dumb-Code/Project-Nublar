package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The {@code ANIMATED} rule: the block entity renderer draws an unfinished machine, a working
 * machine and a machine in the 60 ticks after its work stops; else the block model draws it.
 */
class MachineFlagsTest {
    /** The game time of the last tick of work in these tests. */
    private static final long STOPPED_AT = 1_000L;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void unfinishedIsAnimated() {
        assertTrue(MachineBlockEntity.animated(false, false, STOPPED_AT + 500L, STOPPED_AT));
        assertTrue(MachineBlockEntity.animated(false, false, 0L, Long.MIN_VALUE));
    }

    @Test
    void activeIsAnimated() {
        assertTrue(MachineBlockEntity.animated(true, true, STOPPED_AT + 500L, STOPPED_AT));
        assertTrue(MachineBlockEntity.animated(true, true, 0L, Long.MIN_VALUE));
    }

    @Test
    void fiftyNineTicksAfterWorkIsAnimated() {
        assertTrue(MachineBlockEntity.animated(true, false, STOPPED_AT, STOPPED_AT));
        assertTrue(MachineBlockEntity.animated(true, false,
                STOPPED_AT + MachineBlockEntity.ACTIVE_LOOK_TICKS - 1, STOPPED_AT));
    }

    @Test
    void sixtyTicksAfterWorkIsStill() {
        assertFalse(MachineBlockEntity.animated(true, false,
                STOPPED_AT + MachineBlockEntity.ACTIVE_LOOK_TICKS, STOPPED_AT));
        assertFalse(MachineBlockEntity.animated(true, false, 0L, Long.MIN_VALUE),
                "a machine that never worked is still");
    }
}
