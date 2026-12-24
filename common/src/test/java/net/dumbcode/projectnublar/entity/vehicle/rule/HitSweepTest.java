package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The part is a square of 2 blocks, the creature a player: 0.6 wide. */
class HitSweepTest {
    private static final double SIZE = 2.0;
    private static final double PLAYER = 0.6;

    @Test
    void aPartWithNoReachMeetsOnlyWhatItTouches() {
        HitSweep sweep = still(0.0F, 0.0);

        assertTrue(sweep.meets(1.29, 0.0, PLAYER));
        assertFalse(sweep.meets(1.31, 0.0, PLAYER));
        assertTrue(sweep.meets(-1.29, 1.29, PLAYER));
        assertFalse(sweep.meets(0.0, -1.31, PLAYER));
    }

    @Test
    void theReachIsOnAllSides() {
        HitSweep sweep = still(0.0F, 0.3);

        assertTrue(sweep.meets(1.59, 0.0, PLAYER));
        assertTrue(sweep.meets(0.0, -1.59, PLAYER));
        assertFalse(sweep.meets(1.61, 0.0, PLAYER));
        assertFalse(sweep.meets(0.0, -1.61, PLAYER));
    }

    /**
     * Beside the turned side the player stands with a corner of his box to it: his middle is 0.424
     * from the side when he touches it. Along the axes the corner of the part is at 1.414.
     */
    @Test
    void aTurnedPartReachesNoFurtherFromItsSideThanAStraightOne() {
        HitSweep sweep = still(45.0F, 0.3);

        // 1 + 0.424 + 0.3 = 1.724 from the middle, along the diagonal: 1.219 along each axis.
        assertTrue(sweep.meets(1.21, 1.21, PLAYER));
        assertFalse(sweep.meets(1.23, 1.23, PLAYER));
        assertTrue(sweep.meets(-1.21, 1.21, PLAYER));
        assertFalse(sweep.meets(-1.23, 1.23, PLAYER));
        // 1.414 + 0.3 + 0.3 = 2.014 from the middle, along an axis.
        assertTrue(sweep.meets(2.0, 0.0, PLAYER));
        assertFalse(sweep.meets(2.03, 0.0, PLAYER));
    }

    /**
     * At yaw 30 the left side looks to (0.866, 0.5), and the player reaches 0.41 to it. With the
     * yaw the wrong way round the two directions would change places.
     */
    @Test
    void theSideTurnsWithTheYawOfTheGame() {
        HitSweep sweep = still(30.0F, 0.0);

        assertTrue(sweep.meets(1.40 * 0.866, 1.40 * 0.5, PLAYER));
        assertFalse(sweep.meets(1.42 * 0.866, 1.42 * 0.5, PLAYER));
        assertTrue(sweep.meets(1.60 * 0.5, 1.60 * 0.866, PLAYER));
        assertFalse(sweep.meets(1.65 * 0.5, 1.65 * 0.866, PLAYER));
    }

    /** The part went 4 blocks to the east in one move, and nothing on that way is left out. */
    @Test
    void aFastPartMeetsWhatWasOnItsWay() {
        HitSweep sweep = new HitSweep();
        sweep.start(0.0F, 0.0, 0.0);
        sweep.part(SIZE, -4.0, 0.0);

        assertTrue(sweep.meets(1.29, 0.0, PLAYER));
        assertTrue(sweep.meets(-2.6, 1.2, PLAYER));
        assertTrue(sweep.meets(-5.2, 0.0, PLAYER));
        assertFalse(sweep.meets(-5.4, 0.0, PLAYER));
        assertFalse(sweep.meets(-2.6, 1.31, PLAYER));
        assertFalse(sweep.meets(1.31, 0.0, PLAYER));
    }

    /** It went 3 blocks to the south-east, so the corner of that way is empty. */
    @Test
    void aWayAtASlantLeavesOutTheCornersBesideIt() {
        HitSweep sweep = new HitSweep();
        sweep.start(-45.0F, 0.0, 0.0);
        sweep.part(SIZE, -2.121, -2.121);

        assertTrue(sweep.meets(-1.06, -1.06, PLAYER));
        assertFalse(sweep.meets(1.2, -2.5, PLAYER));
        assertFalse(sweep.meets(-2.5, 1.2, PLAYER));
    }

    /** A slow vehicle takes along who is ahead of it, and nobody beside it or behind it. */
    @Test
    void theReachAheadIsOnlyAlongTheWay() {
        HitSweep sweep = new HitSweep();
        sweep.start(0.0F, 0.0, 0.3);
        sweep.part(SIZE, -0.2, 0.0);

        assertTrue(sweep.meets(1.59, 0.0, PLAYER));
        assertFalse(sweep.meets(1.61, 0.0, PLAYER));
        assertFalse(sweep.meets(0.0, 1.31, PLAYER));
        assertFalse(sweep.meets(-1.51, 0.0, PLAYER));
        assertTrue(sweep.meets(-1.49, 0.0, PLAYER));
    }

    @Test
    void aPartAtRestHasNothingAheadOfIt() {
        HitSweep sweep = new HitSweep();
        sweep.start(0.0F, 0.0, 0.3);
        sweep.part(SIZE, 0.0, 0.0);

        assertFalse(sweep.meets(1.31, 0.0, PLAYER));
        assertFalse(sweep.meets(0.0, 1.31, PLAYER));
    }

    private static HitSweep still(float yaw, double around) {
        HitSweep sweep = new HitSweep();
        sweep.start(yaw, around, 0.0);
        sweep.part(SIZE, 0.0, 0.0);
        return sweep;
    }
}
