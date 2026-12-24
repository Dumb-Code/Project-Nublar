package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import org.junit.jupiter.api.Test;

/** Which vehicles lay a red shine on the road: the eight nearest within 64 blocks. */
class ShineRankTest {
    private static final VehicleSpec.Point LAMP = new VehicleSpec.Point(2.0, 0.9, 1.0);

    private final ShineRank rank = new ShineRank();

    private boolean note(int id, double distance) {
        return rank.note(id, LAMP, distance);
    }

    /** Lets a row of vehicles have one tick; the first is 10 blocks away, the next one 13. */
    private void tickRow(int vehicles) {
        for (int id = 1; id <= vehicles; id++) {
            note(id, 7.0 + 3.0 * id);
        }
        rank.endTick();
    }

    @Test
    void theNearestEightHaveAShine() {
        tickRow(12);
        tickRow(12);
        for (int id = 1; id <= 12; id++) {
            assertTrue(note(id, 7.0 + 3.0 * id) == id <= 8, "vehicle " + id);
        }
    }

    @Test
    void whoComesNewHasItInHisFirstTick() {
        assertTrue(note(1, 60.0));
        tickRow(12);
        // Nearer than all: he brakes and shines, and the last of the eight gives his place up.
        assertTrue(note(99, 2.0));
        tickRow(12);
        assertTrue(note(99, 2.0));
        assertFalse(note(8, 31.0));
        // Farther than eight others.
        assertFalse(note(98, 50.0));
    }

    @Test
    void beyondSixtyFourBlocksNobodyHasIt() {
        assertTrue(note(1, 64.0));
        assertFalse(note(1, 64.1));
        assertFalse(note(2, 65.0));
    }

    /** Side by side as the eighth and the ninth, two cars would else change places all the time. */
    @Test
    void aVehicleKeepsItsShineUntilAnotherOneIsNearerByTwoBlocks() {
        tickRow(8);
        for (int tick = 0; tick < 3; tick++) {
            tickRow(8);
            assertFalse(note(20, 30.0));
        }
        for (int tick = 0; tick < 2; tick++) {
            tickRow(8);
            note(20, 28.0);
        }
        tickRow(8);
        assertTrue(note(20, 28.0));
    }

    /** A vehicle that is gone, or whose lamps are dark, is not noted any more. */
    @Test
    void whoGoesGivesHisPlaceToTheNext() {
        tickRow(9);
        tickRow(9);
        assertFalse(note(9, 34.0));
        for (int tick = 0; tick < 3; tick++) {
            for (int id = 2; id <= 9; id++) {
                note(id, 7.0 + 3.0 * id);
            }
            rank.endTick();
        }
        assertTrue(note(9, 34.0));
    }

    /**
     * Eight vehicles brake for a moment with their lights off. A tick later none of them holds a
     * place any more, also when nobody else brakes and also when they were in another world.
     */
    @Test
    void whoBrakesNoMoreKeepsNobodyFromAShine() {
        for (int group = 0; group < 20; group++) {
            for (int car = 1; car <= 8; car++) {
                assertTrue(note(10 * group + car, 10.0), "group " + group + ", car " + car);
            }
            rank.endTick();
            rank.endTick();
            assertTrue(note(1000 + group, 30.0), "a farther one after group " + group);
            rank.endTick();
            rank.endTick();
        }
    }
}
