package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When a car is close enough behind another one to feel its slipstream. */
class SlipstreamRuleTest {

    private static final VehicleHandling JEEP = VehicleHandling.JEEP_START;

    @Test
    void sixBlocksBehindCounts() {
        assertTrue(SlipstreamRule.follows(6.0, 0.0, 20.0, JEEP));
        assertTrue(SlipstreamRule.follows(0.0, 0.0, 20.0, JEEP));
    }

    @Test
    void sevenDoesNot() {
        assertFalse(SlipstreamRule.follows(7.0, 0.0, 20.0, JEEP));
    }

    @Test
    void besideTheLeaderDoesNot() {
        assertFalse(SlipstreamRule.follows(-0.1, 0.0, 20.0, JEEP));
    }

    @Test
    void twoBlocksToTheSideDoesNot() {
        assertFalse(SlipstreamRule.follows(3.0, 2.0, 20.0, JEEP));
        assertFalse(SlipstreamRule.follows(3.0, -2.0, 20.0, JEEP));
        assertTrue(SlipstreamRule.follows(3.0, 1.9, 20.0, JEEP));
        assertTrue(SlipstreamRule.follows(3.0, -1.9, 20.0, JEEP));
    }

    @Test
    void aStandingFollowerDoesNot() {
        assertFalse(SlipstreamRule.follows(3.0, 0.0, 0.0, JEEP));
        assertFalse(SlipstreamRule.follows(3.0, 0.0, -9.0, JEEP));
    }
}
