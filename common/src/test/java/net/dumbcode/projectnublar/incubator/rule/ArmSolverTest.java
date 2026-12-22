package net.dumbcode.projectnublar.incubator.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import org.junit.jupiter.api.Test;

/** The angles of the arm for a known place of the claw, and the claw's place at an egg. */
class ArmSolverTest {
    private static final double TOLERANCE = 0.001;
    private static final double REST_TOLERANCE = 0.02;
    private static final double SHOULDER_X = 0.537_57;
    private static final double AXIS_Z = 0.037_57;

    @Test
    void theRestHandPoseSolvesToTheRestPoseOfTheModel() {
        ArmFrame frame = new ArmFrame();
        frame.set(HandPose.REST);
        assertTrue(ArmSolver.solve(frame));
        assertEquals(0, frame.yaw, TOLERANCE);
        assertEquals(90, frame.upper, 0.1);
        assertEquals(0, frame.fore, 0.1);

        float[] points = points(frame);
        double[] rest = {-1.5, 21.5, -2, -1.5, 31.5, -2, -1.5, 31.5, -12, -1.5, 31.5, -16.975};
        for (int i = 0; i < rest.length; i++) {
            assertEquals(rest[i], points[i], REST_TOLERANCE, "number " + i);
        }
    }

    @Test
    void aWristStraightOutAtShoulderHeightGivesAFlatTriangle() {
        ArmFrame frame = hand(SHOULDER_X + 16, 21.5, AXIS_Z);
        assertTrue(ArmSolver.solve(frame));
        assertEquals(36.87, frame.upper, 0.01);
        assertEquals(-36.87, frame.fore, 0.01);
        float[] points = points(frame);
        assertEquals(SHOULDER_X + 8, points[3], TOLERANCE);
        assertEquals(27.5, points[4], TOLERANCE);
    }

    @Test
    void theYawPointsAtTheWristPoint() {
        double[][] places = {{12, 0, 90}, {0, -12, 0}, {-12, 0, -90}, {8, -8, 45}, {8, 8, 135}};
        for (double[] place : places) {
            ArmFrame frame = hand(-1.5 + place[0], 25, AXIS_Z + place[1]);
            assertTrue(ArmSolver.solve(frame));
            assertEquals(place[2], frame.yaw, TOLERANCE);
        }
    }

    @Test
    void theWristOfThePointsIsTheAskedPlace() {
        ArmFrame frame = hand(14, 27, 6);
        assertTrue(ArmSolver.solve(frame));
        float[] points = points(frame);
        assertEquals(14, points[6], TOLERANCE);
        assertEquals(27, points[7], TOLERANCE);
        assertEquals(6, points[8], TOLERANCE);
        assertEquals(10, distance(points, 0, 3), TOLERANCE);
        assertEquals(10, distance(points, 3, 6), TOLERANCE);
    }

    @Test
    void theGripPointPutsTheFingerTipsOneAndAHalfPixelsBelowTheEggsTop() {
        // The rise of the base centre at this tilt, and the length: round, tall_3, normal,
        // velociraptor, tyrannosaurus.
        double[] rises = {0.742_46, 0.530_33, 0.671_75, 0.671_75, 0.530_33};
        double[] lengths = {3.2, 4.95, 5.05, 5.05, 6.3};
        for (int shape = 0; shape < EggShapes.COUNT; shape++) {
            EggSpot spot = EggSpot.of(16, 0, 45, 0, shape);
            assertEquals(19 + rises[shape], ArmSolver.baseY(spot), TOLERANCE);

            HandPose grip = ArmSolver.grip(spot);
            double depth = lengths[shape] - 1.5;
            double tipX = grip.x() + grip.dirX() * 4.975;
            double tipY = grip.y() + grip.dirY() * 4.975;
            double tipZ = grip.z() + grip.dirZ() * 4.975;
            assertEquals(16 + spot.dirX() * depth, tipX, TOLERANCE);
            assertEquals(19 + rises[shape] + spot.dirY() * depth, tipY, TOLERANCE);
            assertEquals(spot.dirZ() * depth, tipZ, TOLERANCE);
            assertEquals(-0.707_11, grip.dirY(), TOLERANCE);
        }
    }

    @Test
    void theCarryPointIsStraightAboveTheGripPointAtY31() {
        // The base centre is 0.95 px x cos 70 above the tray. The wrist is 8.525 px along the egg.
        EggSpot spot = EggSpot.of(13, 4, 70, 30, EggShapes.NORMAL);
        assertHand(ArmSolver.grip(spot), 27.335_80);
        assertHand(ArmSolver.carry(spot), 31);
    }

    private static void assertHand(HandPose hand, double y) {
        assertEquals(10.179_92, hand.x(), TOLERANCE);
        assertEquals(y, hand.y(), TOLERANCE);
        assertEquals(4.740_67, hand.z(), TOLERANCE);
        assertEquals(0.330_80, hand.dirX(), TOLERANCE);
        assertEquals(-0.939_69, hand.dirY(), TOLERANCE);
        assertEquals(-0.086_88, hand.dirZ(), TOLERANCE);
        assertEquals(0, hand.roll(), TOLERANCE);
        assertEquals(15.99, hand.claw(), TOLERANCE);
    }

    @Test
    void noSolvedAngleIsNaNOrInfinite() {
        Random random = new Random(18);
        for (int i = 0; i < 2000; i++) {
            ArmFrame frame =
                    hand(
                            8 + 60 * (random.nextDouble() - 0.5),
                            20 + 60 * (random.nextDouble() - 0.5),
                            60 * (random.nextDouble() - 0.5));
            ArmSolver.solve(frame);
            assertFinite(frame);
        }
    }

    @Test
    void aPointOutOfReachIsClampedAndReportedAsNotReached() {
        ArmFrame frame = hand(SHOULDER_X + 40, 21.5, AXIS_Z);
        assertFalse(ArmSolver.solve(frame));
        assertFinite(frame);
        float[] points = points(frame);
        assertEquals(SHOULDER_X + 19.9, points[6], TOLERANCE);
        assertEquals(21.5, points[7], TOLERANCE);
    }

    @Test
    void aPointOnTheShoulderIsClampedAndGivesNoNaN() {
        ArmFrame frame = hand(SHOULDER_X, 21.5, AXIS_Z);
        assertFalse(ArmSolver.solve(frame));
        assertFinite(frame);
        assertEquals(0.5, distance(points(frame), 0, 6), TOLERANCE);
    }

    @Test
    void aPointOnTheUprightAxisGivesNoNaN() {
        ArmFrame frame = hand(-1.5, 30, AXIS_Z);
        ArmSolver.solve(frame);
        assertFinite(frame);
    }

    @Test
    void theHandAxesAreTheOnesOfTheModelAtRestAndTheRollTurnsXTowardY() {
        ArmFrame frame = new ArmFrame();
        frame.set(HandPose.REST);
        ArmSolver.solve(frame);
        assertAxes(new double[] {1, 0, 0, 0, 1, 0, 0, 0, 1}, frame);
        frame.roll = 90;
        assertAxes(new double[] {0, 1, 0, -1, 0, 0, 0, 0, 1}, frame);
    }

    private static void assertAxes(double[] expected, ArmFrame frame) {
        double[] axes = new double[9];
        ArmSolver.handAxes(frame, axes);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], axes[i], TOLERANCE, "number " + i);
        }
    }

    private static ArmFrame hand(double x, double y, double z) {
        ArmFrame frame = new ArmFrame();
        frame.x = (float) x;
        frame.y = (float) y;
        frame.z = (float) z;
        frame.dirY = -1;
        return frame;
    }

    private static float[] points(ArmFrame frame) {
        float[] points = new float[12];
        ArmSolver.points(frame, points);
        return points;
    }

    private static double distance(float[] points, int first, int second) {
        double x = points[first] - points[second];
        double y = points[first + 1] - points[second + 1];
        double z = points[first + 2] - points[second + 2];
        return Math.sqrt(x * x + y * y + z * z);
    }

    private static void assertFinite(ArmFrame frame) {
        assertTrue(Float.isFinite(frame.yaw), "yaw");
        assertTrue(Float.isFinite(frame.upper), "upper");
        assertTrue(Float.isFinite(frame.fore), "fore");
    }
}
