package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Where a new driver starts: from where he sees the car, or from where the server has it. */
class VehicleDriveTest {
    private static final Vec3 SEEN = new Vec3(100.0, 64.0, 200.0);

    /** At 28 blocks per second the car is drawn up to three ticks behind: 4.2 blocks. */
    @Test
    void aPassengerWhoTakesTheWheelAtTopSpeedGoesOnFromWhereHeSeesTheCar() {
        assertTrue(VehicleDrive.goesOnFrom(SEEN, SEEN.add(4.2, 0.0, 0.0)));
        assertTrue(VehicleDrive.goesOnFrom(SEEN, SEEN.add(-3.0, 0.0, 3.0)));
    }

    /** 44 blocks per second is the highest speed that a server can set: 6.6 blocks. */
    @Test
    void aLongerWayIsATeleport() {
        assertTrue(VehicleDrive.goesOnFrom(SEEN, SEEN.add(6.5, 0.0, 0.0)));
        assertFalse(VehicleDrive.goesOnFrom(SEEN, SEEN.add(6.7, 0.0, 0.0)));
    }

    /** Else a parked car would turn by up to 0.83 degrees when somebody gets in at once. */
    @Test
    void theYawOfTheServerCountsForACarThatStands() {
        assertFalse(VehicleDrive.goesOnFrom(SEEN, SEEN));
        assertFalse(VehicleDrive.goesOnFrom(SEEN, SEEN.add(0.005, 0.0, 0.005)));
        assertTrue(VehicleDrive.goesOnFrom(SEEN, SEEN.add(0.02, 0.0, 0.0)));
    }

    /** Else the car would start inside the ledge that it has just climbed. */
    @Test
    void atAnotherHeightThePlaceOfTheServerCounts() {
        assertFalse(VehicleDrive.goesOnFrom(SEEN, SEEN.add(1.0, 0.5, 0.0)));
        assertFalse(VehicleDrive.goesOnFrom(SEEN, SEEN.add(1.0, -0.04, 0.0)));
    }
}
