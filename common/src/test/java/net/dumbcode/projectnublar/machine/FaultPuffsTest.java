package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.TestBootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The fault smoke timing ({@code MachineBlockEntity.puffsDue}): a power loss puffs 3 times, at
 * the loss and 10 and 20 ticks later, and never before the loss. Each test steps the game time
 * one tick at a time, as the work loop does, and keeps the count that the helper returns.
 */
class FaultPuffsTest {
    /** The game time of the power loss in these tests. */
    private static final long LOST_AT = 100L;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void threePuffsOverTwentyTicks() {
        int done = 0;
        for (long time = LOST_AT; time <= 200L; time++) {
            int due = MachineBlockEntity.puffsDue(time, LOST_AT, done);
            boolean puffTick = time == LOST_AT || time == LOST_AT + 10L || time == LOST_AT + 20L;
            assertEquals(puffTick ? done + 1 : done, due, "puffs due at game time " + time);
            done = due;
            if (time == LOST_AT) {
                assertEquals(1, done, "puffs at the loss");
            } else if (time == LOST_AT + 10L) {
                assertEquals(2, done, "puffs 10 ticks after the loss");
            } else if (time == LOST_AT + 20L) {
                assertEquals(3, done, "puffs 20 ticks after the loss");
            }
        }
        assertEquals(3, done, "puffs 100 ticks after the loss");
    }

    @Test
    void noPuffBeforeThePowerLoss() {
        for (long time = 0L; time < LOST_AT; time++) {
            assertEquals(0, MachineBlockEntity.puffsDue(time, LOST_AT, 0),
                    "puffs due at game time " + time);
        }
    }
}
