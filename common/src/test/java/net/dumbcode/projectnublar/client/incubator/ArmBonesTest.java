package net.dumbcode.projectnublar.client.incubator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.HandPose;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The turned bones bring the claw to the place that the rules of the arm give. GeckoLib's own code
 * bakes the model file and places its bones, so the order and the sides of its turns are its own.
 */
final class ArmBonesTest {
    private static final double TOLERANCE_PX = 0.05;
    private static final String HAND = "RoboticHand4";
    private static final List<String> FINGERS = List.of("RoboticHand5", "RoboticHand6");
    private static final List<String> ARM =
            List.of(
                    "RoboticHand1",
                    "RoboticHand2",
                    "RoboticHand3",
                    HAND,
                    FINGERS.get(0),
                    FINGERS.get(1));

    private BakedIncubator incubator;
    private final ArmBones bones = new ArmBones();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @BeforeEach
    void bakeModel() throws IOException {
        incubator = new BakedIncubator();
    }

    @Test
    void theRestPoseTurnsNoBone() {
        ArmFrame rest = new ArmFrame();
        ArmTimeline.pose(ArmEvent.AT_REST, 0, 0, rest);
        show(rest);

        // The elbow of the file is 0.0125 px in front of the shoulder: 0.07 degrees.
        double tolerance = Math.toRadians(0.1);
        for (String name : ARM) {
            var bone = incubator.snapshots().get(name).orElseThrow();
            assertEquals(0, bone.getRotX(), tolerance, name);
            assertEquals(0, bone.getRotY(), tolerance, name);
            assertEquals(0, bone.getRotZ(), tolerance, name);
        }
        for (String finger : FINGERS) {
            for (int corner = 0; corner < BakedIncubator.CORNERS; corner++) {
                double[] file = BakedIncubator.corner(fingerCube(finger), corner);
                assertPoint(file, incubator.drawn(finger, file), finger + " corner " + corner);
            }
        }
        assertArm(rest, "rest");
    }

    @Test
    void theWristAndTheFingersOfTwentySpotsAreWhereTheRulesPutThem() {
        List<EggSpot> spots = fittingSpots();
        assertEquals(20, spots.size());
        for (EggSpot spot : spots) {
            float grip = EggShapes.gripDegrees(spot.shape());
            for (HandPose hand : List.of(ArmSolver.grip(spot), ArmSolver.carry(spot))) {
                for (float roll : new float[] {0, 90, 270}) {
                    for (float claw : new float[] {0, grip, ArmTimeline.CLAW_OPEN}) {
                        ArmFrame frame = frame(hand, roll, claw);
                        assertTrue(ArmSolver.solve(frame), spot::toString);
                        show(frame);
                        String place = spot + " roll " + roll + " claw " + claw;
                        assertArm(frame, place);
                        if (claw == grip) {
                            assertPoint(tips(frame), middleOfTheTips(), place + ": finger tips");
                        }
                    }
                }
            }
        }
    }

    /** One spot for each pitch and yaw offset. No egg model comes twice at one yaw offset. */
    private static List<EggSpot> fittingSpots() {
        List<EggSpot> spots = new ArrayList<>();
        for (int row = 0; row < 4; row++) {
            float pitch = 50 + 10 * row;
            for (float yawOffset : new float[] {-60, -30, 0, 30, 60}) {
                int shape = (spots.size() + row) % EggShapes.COUNT;
                spots.add(fittingSpot(pitch, yawOffset, shape));
            }
        }
        return spots;
    }

    private static EggSpot fittingSpot(float pitch, float yawOffset, int shape) {
        for (float x = 9; x <= 23; x++) {
            for (float z = -7; z <= 7; z++) {
                EggSpot spot = EggSpot.of(x, z, pitch, yawOffset, shape);
                if (ArmClearance.fits(spot, new EggSpot[0], 0)) {
                    return spot;
                }
            }
        }
        throw new AssertionError("no spot for " + pitch + "/" + yawOffset + " of egg " + shape);
    }

    /** The move passes through poses in which the y turn of the hand is 90 degrees. */
    @Test
    void theClawFollowsTheRulesThroughAChainAndTheReturn() {
        EggSpot first = EggSpot.of(13.5F, 0, 80, 0, EggShapes.NORMAL);
        EggSpot second = EggSpot.of(18.5F, 6.5F, 70, -45, EggShapes.ROUND);
        ArmEvent out = turn(HandPose.REST, first, 1);
        ArmEvent across = turn(handAtEnd(out, ArmTimeline.FIRST_TURN_TICKS), second, 2);
        ArmEvent back =
                new ArmEvent(
                        ArmEvent.Kind.RETURN,
                        0,
                        0,
                        2,
                        handAtEnd(across, ArmTimeline.CHAIN_TURN_TICKS),
                        across.to(),
                        across.gripDegrees(),
                        0,
                        0);

        follow(out, ArmTimeline.FIRST_TURN_TICKS);
        follow(across, ArmTimeline.CHAIN_TURN_TICKS);
        follow(back, ArmTimeline.RETURN_TICKS);
    }

    private static ArmEvent turn(HandPose from, EggSpot spot, int chainStep) {
        return new ArmEvent(
                ArmEvent.Kind.TURN,
                0,
                0,
                chainStep,
                from,
                ArmSolver.grip(spot),
                EggShapes.gripDegrees(spot.shape()),
                0,
                0);
    }

    private static HandPose handAtEnd(ArmEvent event, int ticks) {
        ArmFrame frame = new ArmFrame();
        ArmTimeline.pose(event, ticks, 0, frame);
        return frame.toHandPose();
    }

    private void follow(ArmEvent event, int ticks) {
        ArmFrame frame = new ArmFrame();
        for (int quarter = 0; quarter <= 4 * ticks; quarter++) {
            ArmTimeline.pose(event, quarter / 4, quarter % 4 / 4F, frame);
            show(frame);
            assertArm(frame, event.kind() + " " + event.chainStep() + " at tick " + quarter / 4F);
        }
    }

    /** The hand points down, square to a level forearm, and its side turns onto the forearm. */
    @Test
    void theHandKeepsItsTurnWhereTwoOfItsAnglesShareAnAxis() {
        for (float roll : new float[] {89.99F, 90, 90.01F, 270}) {
            for (float lean : new float[] {0, 1.0E-6F, 1.0E-3F}) {
                ArmFrame frame = frame(HandPose.REST, roll, 20);
                frame.yaw = 90;
                frame.upper = 60;
                frame.fore = 0;
                frame.dirX = lean;
                frame.dirY = (float) -Math.sqrt(1 - lean * lean);
                frame.dirZ = 0;
                show(frame);
                assertFingers(frame, "roll " + roll + " lean " + lean);
            }
        }
    }

    @Test
    void aHandBesideTheArmsDirectionStillPointsAlongItsDirection() {
        EggSpot spot = EggSpot.of(10, 0, 30, 45, EggShapes.ROUND);
        ArmFrame frame = frame(ArmSolver.grip(spot), 0, 0);
        assertTrue(ArmSolver.solve(frame));
        show(frame);
        assertPoint(tips(frame), middleOfTheTips(), "finger tips");
        assertArm(frame, "beside the arm");
    }

    @Test
    void aRollTurnsTheHandAboutItsOwnAxisAndMovesNoJoint() {
        EggSpot spot = EggSpot.of(13.5F, 0, 60, 30, EggShapes.NORMAL);
        ArmFrame frame = frame(ArmSolver.grip(spot), 0, 0);
        assertTrue(ArmSolver.solve(frame));
        show(frame);
        double[] wrist = drawnPivot(HAND);
        double[] tips = middleOfTheTips();
        double[] side = minus(tip(FINGERS.get(1)), tip(FINGERS.get(0)));

        frame.roll = 90;
        show(frame);
        double[] rolled = minus(tip(FINGERS.get(1)), tip(FINGERS.get(0)));

        assertPoint(wrist, drawnPivot(HAND), "wrist");
        assertPoint(tips, middleOfTheTips(), "finger tips");
        assertEquals(length(side), length(rolled), TOLERANCE_PX);
        assertTrue(length(side) > 1);
        // A right-handed quarter turn about the line from the tips to the wrist.
        double[] back = {-frame.dirX, -frame.dirY, -frame.dirZ};
        assertPoint(cross(back, side), rolled, "side after the roll");
    }

    @Test
    void theClawFingersTurnInOppositeDirections() {
        show(frame(HandPose.REST, 0, 0));
        double closed = length(minus(tip(FINGERS.get(1)), tip(FINGERS.get(0))));
        ArmFrame open = frame(HandPose.REST, 0, 30);
        ArmSolver.solve(open);
        show(open);

        var left = incubator.snapshots().get(FINGERS.get(0)).orElseThrow();
        var right = incubator.snapshots().get(FINGERS.get(1)).orElseThrow();
        assertEquals(Math.toRadians(30), Math.abs(left.getRotY()), 1.0E-6);
        assertEquals(-left.getRotY(), right.getRotY(), 1.0E-6);
        // Each tip goes 3 px x sin 30 to its own side.
        double opened = length(minus(tip(FINGERS.get(1)), tip(FINGERS.get(0))));
        assertTrue(opened > closed + 2.5, "from " + closed + " to " + opened);
    }

    private void show(ArmFrame frame) {
        bones.set(frame);
        bones.turn(incubator.snapshots());
    }

    private static ArmFrame frame(HandPose hand, float roll, float claw) {
        ArmFrame frame = new ArmFrame();
        frame.x = hand.x();
        frame.y = hand.y();
        frame.z = hand.z();
        frame.dirX = hand.dirX();
        frame.dirY = hand.dirY();
        frame.dirZ = hand.dirZ();
        frame.roll = roll;
        frame.claw = claw;
        return frame;
    }

    private void assertArm(ArmFrame frame, String place) {
        assertPoint(new double[] {frame.x, frame.y, frame.z}, drawnPivot(HAND), place + ": wrist");
        assertFingers(frame, place);
        if (frame.claw == 0) {
            assertPoint(tips(frame), middleOfTheTips(), place + ": finger tips");
        }
        assertTipsOnTheHandsLine(frame, place);
    }

    private void assertFingers(ArmFrame frame, String place) {
        float[] corners = new float[2 * 3 * BakedIncubator.CORNERS];
        ArmClearance.fingerCorners(frame, corners);
        int at = 0;
        for (String finger : FINGERS) {
            for (int corner = 0; corner < BakedIncubator.CORNERS; corner++) {
                double[] expected = {corners[at], corners[at + 1], corners[at + 2]};
                double[] file = BakedIncubator.corner(fingerCube(finger), corner);
                assertPoint(
                        expected,
                        incubator.drawn(finger, file),
                        place + ": " + finger + " corner " + corner);
                at += 3;
            }
        }
    }

    /**
     * An open finger swings its tip back toward the wrist. The middle of the two tips stays on the
     * line of the hand, at the depth that the file's finger has at this opening.
     */
    private void assertTipsOnTheHandsLine(ArmFrame frame, String place) {
        double[] joint = incubator.pivot(FINGERS.get(0));
        double[] tip = fileTip(FINGERS.get(0));
        double claw = Math.toRadians(frame.claw);
        double depth =
                incubator.pivot(HAND)[2]
                        - joint[2]
                        + (joint[2] - tip[2]) * Math.cos(claw)
                        + (tip[0] - joint[0]) * Math.sin(claw);
        double[] expected = {
            frame.x + frame.dirX * depth, frame.y + frame.dirY * depth, frame.z + frame.dirZ * depth
        };
        assertPoint(expected, middleOfTheTips(), place + ": middle of the tips");
    }

    private static double[] tips(ArmFrame frame) {
        float[] points = new float[12];
        ArmSolver.points(frame, points);
        return new double[] {points[9], points[10], points[11]};
    }

    private double[] middleOfTheTips() {
        double[] left = tip(FINGERS.get(0));
        double[] right = tip(FINGERS.get(1));
        double[] middle = new double[3];
        for (int axis = 0; axis < 3; axis++) {
            middle[axis] = (left[axis] + right[axis]) / 2;
        }
        return middle;
    }

    private double[] tip(String finger) {
        return incubator.drawn(finger, fileTip(finger));
    }

    /** Returns the middle of the end face of a finger in the file; the arm at rest points to -z. */
    private double[] fileTip(String finger) {
        double[] near = BakedIncubator.corner(fingerCube(finger), 0);
        double[] far = BakedIncubator.corner(fingerCube(finger), 3);
        return new double[] {(near[0] + far[0]) / 2, (near[1] + far[1]) / 2, near[2]};
    }

    private JsonObject fingerCube(String finger) {
        JsonObject cube = incubator.cubes(finger).getFirst();
        assertNotNull(cube, finger);
        return cube;
    }

    private double[] drawnPivot(String bone) {
        return incubator.drawn(bone, incubator.pivot(bone));
    }

    private static double[] minus(double[] a, double[] b) {
        return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {
            a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]
        };
    }

    private static double length(double[] a) {
        return Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
    }

    private static void assertPoint(double[] expected, double[] actual, String place) {
        double apart = length(minus(expected, actual));
        assertTrue(apart <= TOLERANCE_PX, () -> place + " is " + apart + " px away");
    }
}
