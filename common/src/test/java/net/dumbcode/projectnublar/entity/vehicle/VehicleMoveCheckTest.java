package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What the server's guard decides with no level; {@code VehicleGuardGameTests} has the rest. */
class VehicleMoveCheckTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The car model lifts the nose up to 47 degrees and lowers it to 43. Up is below 0 here. */
    @Test
    void theServerTakesEveryPitchThatACarHasInTheAir() {
        assertEquals(-47.0F, VehicleMoveCheck.MIN_PITCH);
        assertEquals(43.0F, VehicleMoveCheck.MAX_PITCH);
    }

    /** Each look reads the blocks under all wheels. */
    @Test
    void aParkedCarWithADriverLooksForAnEdgeOnceInTenMoves() {
        VehicleMoveCheck.State state = new VehicleMoveCheck.State();
        assertTrue(state.looksForAnEdge(false), "its first move");
        int looks = 0;
        for (int move = 0; move < 200; move++) {
            looks += state.looksForAnEdge(false) ? 1 : 0;
        }
        assertEquals(20, looks);
    }

    @Test
    void aCarThatRollsLooksForAnEdgeWithEachMove() {
        VehicleMoveCheck.State state = new VehicleMoveCheck.State();
        for (int move = 0; move < 20; move++) {
            assertTrue(state.looksForAnEdge(true), "move " + move);
        }
        assertFalse(state.looksForAnEdge(false), "it has looked at this place just now");
    }

    /** The last ground is at height 0, so 3 blocks are the least that a cable can lift. */
    @Test
    void aCableHoldsACarUpToTheHeightOfItsHook() {
        VehicleMoveCheck.State state = new VehicleMoveCheck.State();
        assertFalse(state.canHang(1.0, 3.0), "with no pull");
        state.pullsUpTo(1.0);
        assertTrue(state.canHang(3.25, 3.0));
        assertFalse(state.canHang(3.3, 3.0));
        state.pullsUpTo(5.0);
        assertTrue(state.canHang(5.25, 3.0));
        assertFalse(state.canHang(5.3, 3.0));
    }

    @Test
    void aVehicleWithNoCableSpeedCannotHang() {
        VehicleMoveCheck.State state = new VehicleMoveCheck.State();
        state.pullsUpTo(5.0);
        assertFalse(state.canHang(1.0, 0.0));
    }
}
