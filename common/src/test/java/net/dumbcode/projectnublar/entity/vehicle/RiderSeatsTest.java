package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.entity.vehicle.RiderSeats.Tilt;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * Where the tilted body of a vehicle has a point, for the server. At yaw 0 a vehicle looks to +z,
 * and its left side is at +x. The client has the same numbers in {@code RiderPoseTest}.
 */
class RiderSeatsTest {
    private static final double CLOSE = 0.001;

    /** The eyes of the driver of a Jeep on level ground. */
    private static final double FORWARD = -0.43;

    private static final double LEFT = 0.57;
    private static final double UP = 2.16;

    @Test
    void aLevelBodyMovesNothing() {
        Tilt level = new Tilt(0.0, 0.0, 0.0, 0.0);
        assertPoint(0.57, 2.16, -0.43, level.move(FORWARD, LEFT, UP, 0.0F));
        // At yaw 90 it looks to −x, and its left side is at +z.
        assertPoint(0.43, 2.16, 0.57, level.move(FORWARD, LEFT, UP, 90.0F));
    }

    /** On a slope of 1 in 2 the driver leans back by 0.92 and comes down by 0.42. */
    @Test
    void withTheNoseUpARiderGoesBackAndDown() {
        Tilt slope = new Tilt(26.565, 0.0, 0.0, 0.0);
        assertPoint(0.57, 1.7396, -1.3506, slope.move(FORWARD, LEFT, UP, 0.0F));
        assertPoint(1.3506, 1.7396, 0.57, slope.move(FORWARD, LEFT, UP, 90.0F));
    }

    @Test
    void withTheRightSideUpARiderGoesToTheLeft() {
        Tilt bank = new Tilt(0.0, 20.0, 0.0, 0.0);
        assertPoint(1.2744, 1.8348, -0.43, bank.move(FORWARD, LEFT, UP, 0.0F));
    }

    /** The truck turns about the middle of its axles, 4.16 behind its place. */
    @Test
    void theHeightAndThePlaceOfTheTurnCount() {
        Tilt up = new Tilt(30.0, 0.0, -1.5, -4.16);
        // The point is 4.16 ahead of the turn: it goes 2.08 up and 0.56 back.
        assertPoint(0.0, 0.58, -0.5573, up.move(0.0, 0.0, 0.0, 0.0F));
    }

    private static void assertPoint(double x, double y, double z, Vec3 point) {
        assertEquals(x, point.x, CLOSE, "x");
        assertEquals(y, point.y, CLOSE, "y");
        assertEquals(z, point.z, CLOSE, "z");
    }
}
