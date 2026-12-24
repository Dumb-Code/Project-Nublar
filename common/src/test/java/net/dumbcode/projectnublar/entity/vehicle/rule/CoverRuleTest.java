package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.vehicle.rule.CoverRule.Attack;
import org.junit.jupiter.api.Test;

/** What a closed roof keeps from the riders. */
class CoverRuleTest {
    private static final Attack BITE = new Attack(true, true, false);
    private static final Attack ARROW = new Attack(false, false, false);

    /** A creeper is the one who touches in its own explosion too: only the damage type differs. */
    private static final Attack CREEPER_EXPLOSION = new Attack(false, true, false);

    private static final Attack SONIC_BOOM = new Attack(false, true, false);
    private static final Attack PUNCH_FROM_THE_NEXT_SEAT = new Attack(true, true, true);

    @Test
    void aBiteBehindTheSoftTopIsStopped() {
        assertTrue(CoverRule.stops(true, BITE));
    }

    @Test
    void anArrowIsNot() {
        assertFalse(CoverRule.stops(true, ARROW));
        // Nor is a thrown thing that some mod gives a melee damage type.
        assertFalse(CoverRule.stops(true, new Attack(true, false, false)));
    }

    @Test
    void aCreeperExplosionIsNot() {
        assertFalse(CoverRule.stops(true, CREEPER_EXPLOSION));
    }

    @Test
    void aSonicBoomIsNot() {
        assertFalse(CoverRule.stops(true, SONIC_BOOM));
    }

    @Test
    void aFellowRiderCanStillPunch() {
        assertFalse(CoverRule.stops(true, PUNCH_FROM_THE_NEXT_SEAT));
    }

    @Test
    void theOpenJeepStopsNothing() {
        assertFalse(CoverRule.stops(false, BITE));
        assertFalse(CoverRule.stops(false, ARROW));
        assertFalse(CoverRule.stops(false, CREEPER_EXPLOSION));
        assertFalse(CoverRule.stops(false, PUNCH_FROM_THE_NEXT_SEAT));
    }
}
