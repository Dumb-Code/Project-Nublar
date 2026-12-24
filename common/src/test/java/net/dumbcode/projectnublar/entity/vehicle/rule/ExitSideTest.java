package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** On which side of a vehicle a rider gets out, and how far from it he stands. */
class ExitSideTest {
    private static final ExitSide.Body JEEP =
            new ExitSide.Body(2.80, -3.09, 1.485, 1.85, -2.14, 0.52, 0.95);
    private static final ExitSide.Body TRUCK =
            new ExitSide.Body(1.63, -10.04, 1.995, 0.43, -8.84, 0.62, 1.2);

    /** The middles of the truck's boxes along the vehicle; each pair stands 0.62 to a side. */
    private static final double[] TRUCK_BOXES = {0.43, -1.12, -2.66, -4.21, -5.75, -7.30, -8.84};

    private static final double HALF_PLAYER = 0.3;
    private static final double TOLERANCE = 1.0E-4;

    @Test
    void theDriverGetsOutLeftAndThePassengerRight() {
        assertEquals(ExitSide.LEFT, ExitSide.choose(0.57, side -> true));
        assertEquals(ExitSide.RIGHT, ExitSide.choose(-0.57, side -> true));

        // Half a block beyond the mirrors, level with the seat.
        assertEquals(1.985, ExitSide.LEFT.left(JEEP, HALF_PLAYER, 0.0), TOLERANCE);
        assertEquals(-1.985, ExitSide.RIGHT.left(JEEP, HALF_PLAYER, 0.0), TOLERANCE);
        assertEquals(-0.43, ExitSide.LEFT.forward(-0.43, JEEP, HALF_PLAYER, 0.0), TOLERANCE);
        assertEquals(2.495, ExitSide.LEFT.left(TRUCK, HALF_PLAYER, 90.0), TOLERANCE);
    }

    /** The rear seats are 0.47 to each side and 1.67 behind the place of the Jeep. */
    @Test
    void theRearRightRiderGetsOutOnTheRight() {
        ExitSide right = ExitSide.choose(-0.47, side -> true);
        assertEquals(ExitSide.RIGHT, right);
        assertEquals(-1.985, right.left(JEEP, HALF_PLAYER, 0.0), TOLERANCE);
        assertEquals(-1.67, right.forward(-1.67, JEEP, HALF_PLAYER, 0.0), TOLERANCE);

        ExitSide left = ExitSide.choose(0.47, side -> true);
        assertEquals(ExitSide.LEFT, left);
        assertEquals(1.985, left.left(JEEP, HALF_PLAYER, 0.0), TOLERANCE);
        assertEquals(-1.67, left.forward(-1.67, JEEP, HALF_PLAYER, 0.0), TOLERANCE);
    }

    @Test
    void aSeatInTheMiddleCountsAsALeftOne() {
        assertEquals(ExitSide.LEFT, ExitSide.choose(0.0, side -> true));
    }

    @Test
    void withAWallOnTheRightThePassengerTakesTheNextFreeSide() {
        Set<ExitSide> allButRight = EnumSet.complementOf(EnumSet.of(ExitSide.RIGHT));
        assertEquals(ExitSide.LEFT, firstWithRoom(-0.57, allButRight));
        assertEquals(ExitSide.TAIL, firstWithRoom(-0.57, EnumSet.of(ExitSide.TAIL, ExitSide.NOSE)));
        assertEquals(ExitSide.NOSE, firstWithRoom(-0.57, EnumSet.of(ExitSide.NOSE)));

        assertEquals(-3.59, ExitSide.TAIL.forward(-0.43, JEEP, HALF_PLAYER, 0.0), TOLERANCE);
        assertEquals(3.30, ExitSide.NOSE.forward(-0.43, JEEP, HALF_PLAYER, 0.0), TOLERANCE);
        assertEquals(0.0, ExitSide.TAIL.left(JEEP, HALF_PLAYER, 0.0), TOLERANCE);
    }

    @Test
    void noPlaceIsInsideASectionOfTheTruck() {
        for (int yaw = 0; yaw < 360; yaw++) {
            for (ExitSide side : EnumSet.complementOf(EnumSet.of(ExitSide.TOP))) {
                assertClearOfTheTruck(side, yaw, 0.0);
            }
        }
    }

    @Test
    void theTruckRollsOnPastTheRiderWhoGotOutBesideIt() {
        for (int yaw = 0; yaw < 360; yaw++) {
            for (double way = 0.0; way < 14.0; way += 0.25) {
                assertClearOfTheTruck(ExitSide.LEFT, yaw, way);
                assertClearOfTheTruck(ExitSide.RIGHT, yaw, way);
            }
        }
    }

    @Test
    void onlyWithNoFreeSideHeStandsOnTop() {
        assertEquals(ExitSide.TOP, firstWithRoom(0.57, EnumSet.noneOf(ExitSide.class)));
        assertEquals(ExitSide.NOSE, firstWithRoom(0.57, EnumSet.of(ExitSide.NOSE, ExitSide.TOP)));
        assertEquals(0.0, ExitSide.TOP.forward(-0.43, JEEP, HALF_PLAYER, 0.0), TOLERANCE);
        assertEquals(0.0, ExitSide.TOP.left(JEEP, HALF_PLAYER, 0.0), TOLERANCE);
    }

    private static ExitSide firstWithRoom(double seatLeft, Set<ExitSide> withRoom) {
        return ExitSide.choose(seatLeft, withRoom::contains);
    }

    /** The boxes stand straight in the world, whatever the yaw; only their middles turn. */
    private static void assertClearOfTheTruck(ExitSide side, int yaw, double rolledOn) {
        double sin = Math.sin(Math.toRadians(yaw));
        double cos = Math.cos(Math.toRadians(yaw));
        double forward = side.forward(0.0, TRUCK, HALF_PLAYER, yaw) - rolledOn;
        double left = side.left(TRUCK, HALF_PLAYER, yaw);
        double x = left * cos - forward * sin;
        double z = left * sin + forward * cos;
        for (double boxForward : TRUCK_BOXES) {
            for (double boxLeft : new double[] {0.62, -0.62}) {
                double boxX = boxLeft * cos - boxForward * sin;
                double boxZ = boxLeft * sin + boxForward * cos;
                boolean inside = Math.abs(x - boxX) < 1.5 && Math.abs(z - boxZ) < 1.5;
                assertFalse(inside, side + " at yaw " + yaw + " after " + rolledOn + " blocks");
            }
        }
    }
}
