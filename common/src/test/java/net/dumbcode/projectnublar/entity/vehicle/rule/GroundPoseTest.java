package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose.Heights;
import org.junit.jupiter.api.Test;

/** How the Jeep and the truck stand on slopes, over holes and on single raised blocks. */
class GroundPoseTest {

    private static final double TOLERANCE = 1.0E-9;
    private static final double NO_GROUND = Double.NaN;

    /** The Jeep: front left, rear left, front right, rear right. */
    private static final double[] JEEP_FORWARD = {1.69, -1.69, 1.69, -1.69};

    private static final double[] JEEP_LEFT = {1.08, 1.08, -1.08, -1.08};
    private static final double JEEP_BASELINE = 3.37;
    private static final double JEEP_TRACK = 2.16;
    private static final double JEEP_TRAVEL = 0.17;

    /** The truck: front, middle and rear on the left, then on the right. */
    private static final double[] TRUCK_FORWARD = {-0.50, -6.00, -7.82, -0.50, -6.00, -7.82};

    private static final double[] TRUCK_LEFT = {1.37, 1.37, 1.37, -1.37, -1.37, -1.37};
    private static final double TRUCK_BASELINE = 7.32;
    private static final double TRUCK_TRACK = 2.74;
    private static final double TRUCK_TRAVEL = 0.223;

    @Test
    void aSlopeOfOneInTwoGivesTwentySixPointSixDegrees() {
        GroundPose jeep = jeep((forward, left) -> forward / 2.0);
        assertEquals(26.6, jeep.pitchDegrees(), 0.5);
        assertEquals(0.0, jeep.rollDegrees(), TOLERANCE);
        assertEquals(-26.6, jeep((forward, left) -> -forward / 2.0).pitchDegrees(), 0.5);

        GroundPose truck = truck((forward, left) -> forward / 2.0);
        assertEquals(26.6, truck.pitchDegrees(), 0.5);
        assertEquals(-26.6, truck((forward, left) -> -forward / 2.0).pitchDegrees(), 0.5);

        // Across the slope: the right side is the high one, so the roll is positive.
        assertEquals(26.6, jeep((forward, left) -> -left / 2.0).rollDegrees(), 0.5);
        assertEquals(-26.6, truck((forward, left) -> left / 2.0).rollDegrees(), 0.5);
    }

    @Test
    void fiveRoundsAskTheGroundTwentyTimesAndOncePerWheelAtTheEnd() {
        int[] reads = new int[1];
        Heights counted =
                (forward, left) -> {
                    reads[0]++;
                    return forward / 2.0;
                };
        jeep(counted);
        assertEquals(24, reads[0]);
        reads[0] = 0;
        truck(counted);
        assertEquals(26, reads[0]);
    }

    @Test
    void theTiltIsNeverSteeperThanItsLimit() {
        GroundPose up = jeep((forward, left) -> forward * 5.0);
        assertEquals(37.0, up.pitchDegrees(), TOLERANCE);
        GroundPose aside = jeep((forward, left) -> -left * 5.0);
        assertEquals(32.0, aside.rollDegrees(), TOLERANCE);
    }

    @Test
    void theTruckUsesItsFirstAndLastAxle() {
        // A bump under the middle axle does not tilt the truck.
        GroundPose bump = truck((forward, left) -> forward < -5.0 && forward > -7.0 ? 0.2 : 0.0);
        assertEquals(0.0, bump.pitchDegrees(), TOLERANCE);
        assertEquals(0.0, bump.rollDegrees(), TOLERANCE);

        // A step under the last axle does: 0.732 over 7.32 blocks.
        GroundPose step = truck((forward, left) -> forward < -7.0 ? -0.732 : 0.0);
        assertEquals(5.739, step.pitchDegrees(), 1.0E-3);
        assertEquals(-4.16, step.pivotForward(), TOLERANCE);
    }

    @Test
    void aTruckOnASlopeStandsOnAllSixWheels() {
        // The truck's place is at its seats, far ahead of the middle of its axles.
        GroundPose truck = truck((forward, left) -> forward / 2.0);
        assertEquals(-2.08, truck.chassisHeight(), 0.02);
        for (int wheel = 0; wheel < 6; wheel++) {
            assertEquals(0.0, truck.wheelOffset(wheel), 0.02, "wheel " + wheel);
        }
    }

    @Test
    void theOrderOfTheWheelsDoesNotMatter() {
        GroundPose pose = new GroundPose(6);
        GroundPose.solve(
                pose,
                (forward, left) -> forward / 2.0 - left / 10.0,
                new double[] {-7.82, -0.50, -6.00, -6.00, -7.82, -0.50},
                new double[] {-1.37, 1.37, 1.37, -1.37, 1.37, -1.37},
                TRUCK_BASELINE,
                TRUCK_TRACK,
                TRUCK_TRAVEL);
        GroundPose same = truck((forward, left) -> forward / 2.0 - left / 10.0);
        assertEquals(same.pitchDegrees(), pose.pitchDegrees(), TOLERANCE);
        assertEquals(same.rollDegrees(), pose.rollDegrees(), TOLERANCE);
        assertEquals(same.chassisHeight(), pose.chassisHeight(), TOLERANCE);
    }

    @Test
    void aCornerWheelOverAHoleIsLeftOut() {
        // A slope to the side with a hole under the front left wheel: the three others give it.
        Heights ground = (forward, left) -> forward > 0.0 && left > 0.0 ? NO_GROUND : left / 4.0;
        GroundPose pose = jeep(ground);
        assertEquals(0.0, pose.pitchDegrees(), TOLERANCE);
        assertEquals(-14.0, pose.rollDegrees(), 0.5);
        assertEquals(-JEEP_TRAVEL, pose.wheelOffset(0), TOLERANCE);
        assertEquals(0.0, pose.wheelOffset(1), 0.02);
        assertEquals(0.0, pose.wheelOffset(2), 0.02);
        assertEquals(0.0, pose.wheelOffset(3), 0.02);
        assertEquals(0.0, pose.chassisHeight(), 0.02);

        GroundPose flat = jeep((forward, left) -> forward < 0.0 && left < 0.0 ? NO_GROUND : 0.0);
        assertEquals(0.0, flat.pitchDegrees(), TOLERANCE);
        assertEquals(0.0, flat.rollDegrees(), TOLERANCE);
    }

    @Test
    void withTwoCornerWheelsOnTheGroundTheTiltStays() {
        // Over a cliff edge the car stays level, on the height of its rear wheels.
        GroundPose level = jeep((forward, left) -> forward > 0.0 ? NO_GROUND : 3.0);
        assertEquals(0.0, level.pitchDegrees(), TOLERANCE);
        assertEquals(3.0, level.chassisHeight(), TOLERANCE);
        assertEquals(-JEEP_TRAVEL, level.wheelOffset(0), TOLERANCE);
        assertEquals(0.0, level.wheelOffset(1), TOLERANCE);

        // At the top of a slope it keeps the slope.
        GroundPose pose = jeep((forward, left) -> forward / 2.0);
        double pitch = pose.pitchDegrees();
        solveJeep(pose, (forward, left) -> forward > 0.0 ? NO_GROUND : forward / 2.0);
        assertEquals(pitch, pose.pitchDegrees(), TOLERANCE);
        assertEquals(26.6, pose.pitchDegrees(), 0.5);
    }

    @Test
    void withNoGroundTheHeightAndTheTiltStayAndTheWheelsHang() {
        GroundPose pose = jeep((forward, left) -> 0.4 + forward / 2.0);
        double pitch = pose.pitchDegrees();
        double height = pose.chassisHeight();
        assertEquals(0.4, height, 0.02);

        solveJeep(pose, (forward, left) -> NO_GROUND);
        assertEquals(pitch, pose.pitchDegrees(), TOLERANCE);
        assertEquals(height, pose.chassisHeight(), TOLERANCE);
        for (int wheel = 0; wheel < 4; wheel++) {
            assertEquals(-JEEP_TRAVEL, pose.wheelOffset(wheel), TOLERANCE);
        }
    }

    @Test
    void oneRaisedWheelLiftsOnlyThatWheel() {
        // A low bump under the middle left wheel of the truck: every wheel stays on its own ground.
        Heights truckGround =
                (forward, left) -> forward < -5.0 && forward > -7.0 && left > 0.0 ? 0.2 : 0.0;
        GroundPose truck = truck(truckGround);
        for (int wheel = 0; wheel < 6; wheel++) {
            double bottom = drawnHeight(truck, TRUCK_FORWARD[wheel], TRUCK_LEFT[wheel], wheel);
            assertEquals(wheel == 1 ? 0.2 : 0.0, bottom, TOLERANCE);
        }

        // The same under one corner of the Jeep, which also tilts the car a little.
        GroundPose jeep = jeep((forward, left) -> forward > 0.0 && left > 0.0 ? 0.2 : 0.0);
        for (int wheel = 0; wheel < 4; wheel++) {
            double bottom = drawnHeight(jeep, JEEP_FORWARD[wheel], JEEP_LEFT[wheel], wheel);
            assertEquals(wheel == 0 ? 0.2 : 0.0, bottom, 1.0E-6);
        }
    }

    @Test
    void noOffsetPassesTheTravel() {
        GroundPose pose = jeep((forward, left) -> forward > 0.0 && left > 0.0 ? 1.0 : 0.0);
        double lowest = 0.0;
        for (int wheel = 0; wheel < 4; wheel++) {
            assertTrue(Math.abs(pose.wheelOffset(wheel)) <= JEEP_TRAVEL);
            lowest = Math.min(lowest, pose.wheelOffset(wheel));
        }
        assertEquals(-JEEP_TRAVEL, lowest, TOLERANCE);
    }

    @Test
    void onASlopeOfOneInTwoEveryWheelOfTheJeepIsWithinATenthOfABlockOfTheGround() {
        // Straight up, straight across and at a slant.
        for (int degrees = 0; degrees < 360; degrees += 15) {
            double alongForward = Math.cos(Math.toRadians(degrees)) / 2.0;
            double alongLeft = Math.sin(Math.toRadians(degrees)) / 2.0;
            Heights ground = (forward, left) -> forward * alongForward + left * alongLeft;
            GroundPose pose = jeep(ground);
            for (int wheel = 0; wheel < 4; wheel++) {
                double forward = JEEP_FORWARD[wheel];
                double left = JEEP_LEFT[wheel];
                double height = ground.at(drawnForward(pose, forward, left), drawnLeft(pose, left));
                assertEquals(
                        height,
                        drawnHeight(pose, forward, left, wheel),
                        1.0E-6,
                        "wheel " + wheel + " at " + degrees + " degrees");
            }
            assertEquals(0.0, pose.chassisHeight(), 0.1);
        }
    }

    @Test
    void aWrongNumberOfWheelsIsRefused() {
        GroundPose pose = new GroundPose(6);
        assertThrows(IllegalArgumentException.class, () -> solveJeep(pose, (forward, left) -> 0.0));
    }

    /** With no ground a pose keeps its last tilt, and that can be the one of another car. */
    @Test
    void aPoseThatIsSetLevelHoldsNothingOfTheCarBefore() {
        GroundPose pose = jeep((forward, left) -> 0.5 * forward - 0.2 * left - 1.0);
        solveJeep(pose, (forward, left) -> NO_GROUND);
        assertTrue(pose.pitchDegrees() > 20.0 && pose.chassisHeight() < -0.5, "it kept its tilt");

        pose.setLevel();
        solveJeep(pose, (forward, left) -> NO_GROUND);
        assertEquals(0.0, pose.pitchDegrees());
        assertEquals(0.0, pose.rollDegrees());
        assertEquals(0.0, pose.chassisHeight());
    }

    /** Where the renderer draws the foot of a wheel: rolled, then pitched, about the pivot. */
    private static double drawnHeight(GroundPose pose, double forward, double left, int wheel) {
        double pitch = Math.toRadians(pose.pitchDegrees());
        double roll = Math.toRadians(pose.rollDegrees());
        return pose.chassisHeight()
                + (forward - pose.pivotForward()) * Math.sin(pitch)
                - left * Math.sin(roll) * Math.cos(pitch)
                + pose.wheelOffset(wheel);
    }

    private static double drawnForward(GroundPose pose, double forward, double left) {
        double pitch = Math.toRadians(pose.pitchDegrees());
        double roll = Math.toRadians(pose.rollDegrees());
        return pose.pivotForward()
                + (forward - pose.pivotForward()) * Math.cos(pitch)
                + left * Math.sin(roll) * Math.sin(pitch);
    }

    private static double drawnLeft(GroundPose pose, double left) {
        return left * Math.cos(Math.toRadians(pose.rollDegrees()));
    }

    private static GroundPose jeep(Heights ground) {
        GroundPose pose = new GroundPose(4);
        solveJeep(pose, ground);
        return pose;
    }

    private static void solveJeep(GroundPose pose, Heights ground) {
        GroundPose.solve(
                pose, ground, JEEP_FORWARD, JEEP_LEFT, JEEP_BASELINE, JEEP_TRACK, JEEP_TRAVEL);
    }

    private static GroundPose truck(Heights ground) {
        GroundPose pose = new GroundPose(6);
        GroundPose.solve(
                pose, ground, TRUCK_FORWARD, TRUCK_LEFT, TRUCK_BASELINE, TRUCK_TRACK, TRUCK_TRAVEL);
        return pose;
    }
}
