package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** How dark it has to be for the lights of a vehicle, and how often it looks. */
class VehicleLightsTest {
    /** The start value of {@code headlight_dark_level}. */
    private static final int DARK = 7;

    @Test
    void theLightsGoOnBelowTheDarkLevelAndOffTwoLevelsAboveIt() {
        assertTrue(VehicleLights.areOn(false, 6, DARK));
        assertFalse(VehicleLights.areOn(false, 7, DARK));

        assertTrue(VehicleLights.areOn(true, 8, DARK));
        assertFalse(VehicleLights.areOn(true, 9, DARK));
    }

    @Test
    void theDarkLevelMovesBothLimits() {
        assertTrue(VehicleLights.areOn(false, 2, 3));
        assertFalse(VehicleLights.areOn(false, 3, 3));
        assertTrue(VehicleLights.areOn(true, 4, 3));
        assertFalse(VehicleLights.areOn(true, 5, 3));

        // At 0 no place is dark enough.
        assertFalse(VehicleLights.areOn(false, 0, 0));
    }

    @Test
    void aVehicleLooksAtOnceAndThenOnceInTwentyTicks() {
        VehicleLights.State state = new VehicleLights.State();
        assertEquals(List.of(0, 20, 40), looksIn(state, 45));

        // With a new driver it looks at once again.
        state.lookNext();
        assertEquals(List.of(0, 20), looksIn(state, 30));
    }

    /** Returns the ticks in which the vehicle looks. */
    private static List<Integer> looksIn(VehicleLights.State state, int ticks) {
        List<Integer> looks = new ArrayList<>();
        for (int tick = 0; tick < ticks; tick++) {
            if (state.looksNow()) {
                looks.add(tick);
            }
        }
        return looks;
    }
}
