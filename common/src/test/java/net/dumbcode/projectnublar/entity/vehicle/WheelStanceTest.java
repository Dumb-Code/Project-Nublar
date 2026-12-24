package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;

import org.junit.jupiter.api.Test;

/** How deep a body may sink on its wheels, and how fast it pitches. */
class WheelStanceTest {
    /**
     * A level body over one stone of 0.4 under its left front wheel. The springs of a Jeep lift the
     * wheel by 0.17, and its tyre may be 0.15 in the stone. A tyre of a truck may not.
     */
    @Test
    void aBodySinksOverAStoneAsFarAsItsSpringsLiftTheWheelAndAJeepALittleFurther() {
        assertEquals(64.08, lowestOverAStone(VehicleKind.JEEP), 1.0E-6);
        assertEquals(64.177, lowestOverAStone(VehicleKind.TRUCK), 1.0E-6);
    }

    /** By 1.4 blocks in a tick a Jeep goes at 28 blocks per second, by 1 a truck at 20. */
    @Test
    void aFastCarPitchesAsFastAsARampLiftsItsAxles() {
        assertEquals(16.66, new WheelStance(VehicleKind.JEEP).mostPitch(1.4), 0.01);
        assertEquals(11.17, new WheelStance(VehicleKind.TRUCK).mostPitch(1.0), 0.01);
        assertEquals(4.9, new WheelStance(VehicleKind.JEEP).mostPitch(0.2), 1.0E-9);
        assertEquals(4.9, new WheelStance(VehicleKind.TRUCK).mostPitch(0.2), 1.0E-9);
    }

    private static double lowestOverAStone(VehicleKind kind) {
        VehicleSpec spec = kind.spec();
        GroundPose pose = new GroundPose(spec.wheelCount());
        double front = spec.wheelForward()[0];
        GroundPose.solve(
                pose,
                (forward, left) -> left > 0.0 && forward > front - 0.5 ? 0.4 : 0.0,
                spec.wheelForward(),
                spec.wheelLeft(),
                spec.baseline(),
                spec.track(),
                kind == VehicleKind.TRUCK ? 0.223 : 0.17);
        WheelStance stance = new WheelStance(kind);
        stance.read(pose, 64.0);
        assertTrue(stance.touches(0), "the wheel on the stone");
        assertEquals(64.4, stance.highest(0.0, 0.0), 1.0E-6);
        return stance.lowest(0.0, 0.0);
    }
}
