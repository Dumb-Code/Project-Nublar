package net.dumbcode.projectnublar.incubator.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance.Boxes;
import net.dumbcode.projectnublar.incubator.rule.ArmGeometry.Cube;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver.LyingEgg;
import org.junit.jupiter.api.Test;

/** Where an egg can lie in the nest, and which poses of the arm cut the machine. */
class ArmClearanceTest {
    private static final double TOLERANCE = 0.001;
    private static final double FOLDED_OUT = 12.050_07;
    private static final EggSpot[] EMPTY_BED = {};
    private static final int NO_EGG = -1;

    @Test
    void twoBoxesThatTouchAreApartAndTwoThatCutAreNot() {
        Boxes boxes =
                Boxes.of(
                        List.of(
                                Cube.of(0, 0, 0, 1, 1, 1),
                                Cube.of(1, 0, 0, 1, 1, 1),
                                Cube.of(0.99, 0, 0, 1, 1, 1),
                                Cube.of(1.1, 0, 0, 1, 1, 1)));
        assertTrue(ArmClearance.apart(boxes, 0, boxes, 1, 0));
        assertFalse(ArmClearance.apart(boxes, 0, boxes, 2, 0));
        assertEquals(-0.01, gap(boxes, 0, boxes, 2), TOLERANCE);

        assertTrue(ArmClearance.apart(boxes, 0, boxes, 3, 0.1));
        assertFalse(ArmClearance.apart(boxes, 0, boxes, 3, 0.11));
        assertFalse(ArmClearance.apart(boxes, 0, boxes, 1, 0.1));
    }

    @Test
    void aTurnedBoxIsTestedOnItsOwnAxes() {
        // On x and y alone the two would part at a middle of 2.414. In truth they part at 1.707.
        Cube upright = Cube.of(-1, -1, -1, 2, 2, 2);
        Boxes boxes = Boxes.of(List.of(upright, diamond(1.75), diamond(1.65)));
        assertTrue(ArmClearance.apart(boxes, 0, boxes, 1, 0));
        assertFalse(ArmClearance.apart(boxes, 0, boxes, 2, 0));
    }

    private static Cube diamond(double middle) {
        return Cube.of(middle - 1, middle - 1, -1, 2, 2, 2).turnedZ(45, middle, middle);
    }

    @Test
    void twoCrossedBarsArePartedByTheDirectionAcrossTheirEdges() {
        // Each bar has an edge toward the other, half the diagonal of its end from its middle.
        Cube alongX = Cube.of(-5, -1, -1, 10, 2, 2).turnedX(45, 0, 0);
        Boxes boxes = Boxes.of(List.of(alongX, barAlongZ(2.85), barAlongZ(2.8)));
        assertTrue(ArmClearance.apart(boxes, 0, boxes, 1, 0));
        assertEquals(2.85 - 2 * Math.sqrt(2), gap(boxes, 0, boxes, 1), TOLERANCE);
        assertFalse(ArmClearance.apart(boxes, 0, boxes, 2, 0));
    }

    private static Cube barAlongZ(double height) {
        return Cube.of(-1, height - 1, -5, 2, 2, 10).turnedZ(45, 0, height);
    }

    @Test
    void theSphereTestNeverRefusesAPairThatTheExactTestAccepts() {
        Random random = new Random(18);
        int partedBySpheres = 0;
        for (int i = 0; i < 20_000; i++) {
            Boxes boxes = Boxes.of(List.of(randomCube(random), randomCube(random)));
            for (double clear : new double[] {0, 0.1, 1}) {
                if (ArmClearance.spheresApart(boxes, 0, boxes, 1, clear)) {
                    partedBySpheres++;
                    double gap = gap(boxes, 0, boxes, 1);
                    assertTrue(gap >= clear - 1.0E-9, "pair " + i + " has a gap of " + gap);
                }
            }
        }
        assertTrue(partedBySpheres > 1000, "Too few pairs: " + partedBySpheres);
    }

    private static Cube randomCube(Random random) {
        Cube cube =
                Cube.of(
                        5 * random.nextDouble(),
                        5 * random.nextDouble(),
                        5 * random.nextDouble(),
                        0.2 + 2 * random.nextDouble(),
                        0.2 + 2 * random.nextDouble(),
                        0.2 + 2 * random.nextDouble());
        double degrees = 360 * random.nextDouble();
        return random.nextBoolean() ? cube.turnedX(degrees, 2, 2) : cube.turnedZ(degrees, 2, 2);
    }

    /** The box of this egg crosses a leaf strip of the model. The leaves are no obstacle. */
    @Test
    void anEggInTheLeavesFits() {
        assertTrue(fitsAlone(EggSpot.of(12.1F, 0, 80, 0, EggShapes.TALL_3)));
    }

    @Test
    void anEggThatPokesThroughTheGlassDoesNotFit() {
        EggSpot side = EggSpot.of(10, 0, 25, 0, EggShapes.TYRANNOSAURUS);
        assertFalse(ArmClearance.eggFits(side, EMPTY_BED, 0));
        assertFalse(fitsAlone(side));
        EggSpot rim = EggSpot.of(7.5F, 0, 80, 0, EggShapes.TYRANNOSAURUS);
        assertFalse(ArmClearance.eggFits(rim, EMPTY_BED, 0));
        assertFalse(fitsAlone(rim));
        assertTrue(fitsAlone(EggSpot.of(16.5F, -0.9F, 80, 0, EggShapes.TYRANNOSAURUS)));
    }

    @Test
    void twoEggsThatCutEachOtherDoNotFit() {
        EggSpot first = EggSpot.of(16.5F, -0.9F, 80, 0, EggShapes.TYRANNOSAURUS);
        EggSpot second = EggSpot.of(16.5F, 0.9F, 80, 0, EggShapes.TYRANNOSAURUS);
        assertTrue(fitsAlone(first));
        assertTrue(fitsAlone(second));
        assertFalse(ArmClearance.eggFits(second, new EggSpot[] {first}, 1));
        assertFalse(ArmClearance.fits(second, new EggSpot[] {first}, 1));
    }

    @Test
    void anEggThatWouldCutItsNeighbourWhileItTurnsDoesNotFit() {
        EggSpot first = EggSpot.of(16.5F, -1.4F, 80, 0, EggShapes.NORMAL);
        EggSpot second = EggSpot.of(16.5F, 1.6F, 80, 0, EggShapes.NORMAL);
        assertEquals(0.22, eggGap(first, second), 0.01);
        assertTrue(fitsAlone(second));
        assertFalse(ArmClearance.eggFits(second, new EggSpot[] {first}, 1));
    }

    private static double eggGap(EggSpot first, EggSpot second) {
        Boxes eggs = new Boxes(2 * ArmClearance.EGG_BOXES);
        ArmClearance.placeEgg(first, 0, eggs, 0);
        ArmClearance.placeEgg(second, 0, eggs, ArmClearance.EGG_BOXES);
        double smallest = Double.MAX_VALUE;
        for (int i = 0; i < ArmClearance.EGG_BOXES; i++) {
            for (int j = 0; j < ArmClearance.EGG_BOXES; j++) {
                smallest = Math.min(smallest, gap(eggs, i, eggs, ArmClearance.EGG_BOXES + j));
            }
        }
        return smallest;
    }

    @Test
    void aPlacedEggRestsOnTheTrayWithItsLowestCorner() {
        Boxes egg = new Boxes(ArmClearance.EGG_BOXES);
        for (int shape = 0; shape < EggShapes.COUNT; shape++) {
            ArmClearance.placeEgg(EggSpot.of(15, 4, 50, 30, shape), 0, egg, 0);
            double lowest = Double.MAX_VALUE;
            for (int box = 0; box < ArmClearance.EGG_BOXES; box++) {
                for (int corner = 0; corner < 8; corner++) {
                    lowest = Math.min(lowest, egg.corner(box, corner, 1));
                }
            }
            assertEquals(19, lowest, TOLERANCE);
        }
    }

    /** So the fit rule, which knows only eggs at a spin of 0, holds for every egg at rest. */
    @Test
    void aShellAtAQuarterTurnHasTheBoxesOfRest() {
        for (int shape = 0; shape < EggShapes.COUNT; shape++) {
            EggSpot spot = EggSpot.of(15, 4, 50, 30, shape);
            for (int box = 0; box < EggShapes.boxCount(shape); box++) {
                Set<String> atRest = corners(spot, 0, box);
                assertEquals(8, atRest.size());
                for (int spin : new int[] {90, 180, 270}) {
                    assertEquals(
                            atRest, corners(spot, spin, box), "shape " + shape + " at " + spin);
                }
                assertNotEquals(atRest, corners(spot, 45, box));
            }
        }
    }

    /** Returns the eight corners of one box of an egg, to a hundredth of a pixel. */
    private static Set<String> corners(EggSpot spot, double spin, int box) {
        Boxes egg = new Boxes(ArmClearance.EGG_BOXES);
        ArmClearance.placeEgg(spot, spin, egg, 0);
        Set<String> corners = new TreeSet<>();
        for (int corner = 0; corner < 8; corner++) {
            corners.add(
                    Math.round(100 * egg.corner(box, corner, 0))
                            + ", "
                            + Math.round(100 * egg.corner(box, corner, 1))
                            + ", "
                            + Math.round(100 * egg.corner(box, corner, 2)));
        }
        return corners;
    }

    @Test
    void aLyingEggIsRefusedBecauseTheClawCannotTurnAboutIt() {
        for (float pitch : new float[] {12, 25, 30, 45}) {
            EggSpot lying = EggSpot.of(16.5F, 0, pitch, 0, EggShapes.ROUND);
            assertTrue(ArmClearance.eggFits(lying, EMPTY_BED, 0), "pitch " + pitch);
            assertFalse(ArmClearance.armFits(lying, EMPTY_BED, 0), "pitch " + pitch);
        }
        for (float pitch : new float[] {50, 60, 80}) {
            EggSpot tilted = EggSpot.of(16.5F, 0, pitch, 0, EggShapes.ROUND);
            assertTrue(fitsAlone(tilted), "pitch " + pitch);
        }
    }

    @Test
    void theElbowNeedsOnePixelBesideTheTowerWhenItReturns() {
        // At 53 degrees the smallest gap to the side glass is 1.017 px. At 52 it is 0.892 px.
        EggSpot clear = EggSpot.of(10.5F, -2.5F, 53, 0, EggShapes.TALL_3);
        EggSpot close = EggSpot.of(10.5F, -2.5F, 52, 0, EggShapes.TALL_3);
        assertTrue(fitsAlone(clear));
        assertTrue(ArmClearance.eggFits(close, EMPTY_BED, 0));
        assertFalse(ArmClearance.armFits(close, EMPTY_BED, 0));
        assertFalse(fitsAlone(close));
    }

    @Test
    void anEggBesideAnotherIsRefusedWhenItsClawWouldCutIt() {
        EggSpot first = EggSpot.of(16.5F, -0.9F, 80, 0, EggShapes.TYRANNOSAURUS);
        EggSpot second = EggSpot.of(16.5F, 2.6F, 80, 0, EggShapes.TYRANNOSAURUS);
        EggSpot[] bed = {first};
        assertTrue(fitsAlone(second));
        assertTrue(ArmClearance.eggFits(second, bed, 1));
        assertFalse(ArmClearance.armFits(second, bed, 1));
        assertFalse(ArmClearance.fits(second, bed, 1));
    }

    @Test
    void aNewEggThatBlocksTheClawOfAnOldOneIsRefused() {
        EggSpot old = EggSpot.of(14.3F, 0, 80, 0, EggShapes.TALL_3);
        EggSpot tall = EggSpot.of(18.5F, 0, 80, 0, EggShapes.TYRANNOSAURUS);
        EggSpot[] bed = {old};
        assertTrue(fitsAlone(old));
        assertTrue(ArmClearance.eggFits(tall, bed, 1));
        assertTrue(ArmClearance.armFits(tall, bed, 1));
        assertFalse(ArmClearance.fits(tall, bed, 1));
    }

    @Test
    void aRoundEggAtTheFarEdgeHasNoDirection() {
        assertNull(ArmClearance.firstFit(24.5F, 0, EggShapes.ROUND, EMPTY_BED, 0));
        assertFalse(ArmClearance.spotFits(24.5F, 0, EggShapes.ROUND, EMPTY_BED, 0));

        EggSpot leaning = ArmClearance.firstFit(22, 0, EggShapes.ROUND, EMPTY_BED, 0);
        assertNotNull(leaning);
        assertEquals(50, Math.toDegrees(Math.asin(leaning.dirY())), TOLERANCE);
    }

    @Test
    void theRestPoseIsFivePixelsOrMoreFromTheClosedLidAndThreeAboveTheArmBase() {
        ArmFrame rest = new ArmFrame();
        ArmTimeline.pose(ArmEvent.AT_REST, 0, 0, rest);
        double toLid = armGap(rest, Boxes.of(ArmGeometry.LID));
        assertTrue(toLid >= 5, "The lid is " + toLid + " px away.");
        double toBase = armGap(rest, Boxes.of(ArmGeometry.ARM_BASE));
        assertTrue(toBase >= 3, "The arm base is " + toBase + " px away.");
        assertTrue(ArmClearance.frameClear(rest, 0, EMPTY_BED, 0, NO_EGG));
    }

    @Test
    void theFingerCornersAreTheOnesOfTheModelAtRestAndGoOutwardInAnOpenClaw() {
        ArmFrame rest = new ArmFrame();
        ArmTimeline.pose(ArmEvent.AT_REST, 0, 0, rest);
        float[] corners = new float[48];
        ArmClearance.fingerCorners(rest, corners);
        assertCorner(-3, 30, -16.987_5, corners, 0);
        assertCorner(-1.975, 33, -13.987_5, corners, 7);
        assertCorner(-1.025, 30, -16.987_5, corners, 8);
        assertCorner(0, 33, -13.987_5, corners, 15);

        rest.claw = 90;
        ArmClearance.fingerCorners(rest, corners);
        assertCorner(-5.987_5, 30, -13.975, corners, 0);
        assertCorner(2.987_5, 30, -13.975, corners, 9);
    }

    private static void assertCorner(double x, double y, double z, float[] corners, int number) {
        assertEquals(x, corners[3 * number], 0.02, "x of corner " + number);
        assertEquals(y, corners[3 * number + 1], 0.02, "y of corner " + number);
        assertEquals(z, corners[3 * number + 2], 0.02, "z of corner " + number);
    }

    @Test
    void theFoldedArmTurnsUnderTheLiftedLidWithTwoPixelsToSpare() {
        Boxes lifted = new Boxes(ArmGeometry.LID.size());
        ArmClearance.placeLid(LidLift.LIFT_PX, lifted);
        for (int yaw = 0; yaw <= 120; yaw += 3) {
            ArmFrame frame = folded(yaw);
            double gap = armGap(frame, lifted);
            assertTrue(gap >= 2 - TOLERANCE, "At a yaw of " + yaw + " the gap is " + gap);
            assertTrue(ArmClearance.frameClear(frame, LidLift.LIFT_PX, EMPTY_BED, 0, NO_EGG));
        }
    }

    /** This is why the arm waits until the lid is up. */
    @Test
    void aTurnWhileTheLidLiftsWouldCutTheLid() {
        assertFalse(ArmClearance.frameClear(folded(54), 10.5F, EMPTY_BED, 0, NO_EGG));
        assertTrue(ArmClearance.frameClear(folded(54), LidLift.LIFT_PX, EMPTY_BED, 0, NO_EGG));
    }

    @Test
    void aSkippedEggIsNotTested() {
        EggSpot egg = EggSpot.of(16.5F, 0, 80, 0, EggShapes.NORMAL);
        ArmFrame through = new ArmFrame();
        through.set(ArmSolver.grip(egg));
        // One pixel lower than the grip, the fingers are in the egg.
        through.claw = 0;
        through.y -= 1;
        assertTrue(ArmSolver.solve(through));
        EggSpot[] bed = {egg};
        assertFalse(ArmClearance.frameClear(through, LidLift.LIFT_PX, bed, 1, NO_EGG));
        assertTrue(ArmClearance.frameClear(through, LidLift.LIFT_PX, bed, 1, 0));
    }

    @Test
    void theScanGoesFromSteepToFlatAndFromTheMiddleToBothSides() {
        float[] offsets = {0, 15, -15, 30, -30, 45, -45, 60, -60};
        int index = 0;
        for (float pitch = 80; pitch >= 25; pitch -= 5) {
            for (float offset : offsets) {
                EggSpot expected = EggSpot.of(12, 3, pitch, offset, EggShapes.NORMAL);
                assertEquals(expected, ArmClearance.scanSpot(12, 3, EggShapes.NORMAL, index));
                index++;
            }
        }
        assertEquals(108, index);
        assertThrows(
                IndexOutOfBoundsException.class,
                () -> ArmClearance.scanSpot(12, 3, EggShapes.NORMAL, 108));
    }

    @Test
    void theDirectionsOfTheScanHaveTheseNumbers() {
        assertScanned(0, -0.169_612, 0.984_808, -0.037_220);
        assertScanned(1, -0.173_466, 0.984_808, 0.007_948);
        assertScanned(2, -0.154_200, 0.984_808, -0.079_850);
        assertScanned(9, -0.252_804, 0.965_926, -0.055_475);
        assertScanned(107, -0.274_390, 0.422_618, -0.863_773);
    }

    private static void assertScanned(int index, double dirX, double dirY, double dirZ) {
        EggSpot spot = ArmClearance.scanSpot(12, 3, EggShapes.NORMAL, index);
        assertSpot(spot, 12, 3, dirX, dirY, dirZ, EggShapes.NORMAL);
    }

    /**
     * The scan tests each direction with no {@link EggSpot}, and it returns one of the same bits.
     */
    @Test
    void theTestedDirectionIsExactlyTheReturnedOne() {
        LyingEgg tried = new LyingEgg();
        for (float x = 7.5F; x <= 24.5F; x += 1.7F) {
            for (float z = -8.5F; z <= 8.5F; z += 1.7F) {
                tried.setPlace(x, z, EggShapes.TALL_3);
                for (int index = 0; index < 108; index++) {
                    EggSpot spot = ArmClearance.scanSpot(x, z, EggShapes.TALL_3, index);
                    tried.lean(80 - 5 * (index / 9), offsetOf(index));
                    var same =
                            new EggSpot(
                                    tried.x,
                                    tried.z,
                                    tried.dirX,
                                    tried.dirY,
                                    tried.dirZ,
                                    tried.shape);
                    assertEquals(spot, same);
                }
            }
        }
    }

    private static float offsetOf(int index) {
        return new float[] {0, 15, -15, 30, -30, 45, -45, 60, -60}[index % 9];
    }

    /**
     * Each line has a place, the first direction of the scan that fits there, and the shapes that
     * get it. The numbers come from a second program, which was written from the text of the rule
     * and shares no code with this one: it moves the corners of the boxes.
     */
    @Test
    void theScanAndTheFitRuleAgree() {
        assertFirstFit(8.5F, -6.5F, -0.145_344, 0.984_808, 0.095_020, 0, 1, 2, 3);
        assertFirstFit(8.5F, -6.5F, -0.115_799, 0.984_808, 0.129_400, 4);
        assertFirstFit(22, 2, -0.604_887, 0.766_044, -0.217_457, 0);
        assertFirstFit(22, 2, -0.539_757, 0.819_152, -0.194_043, 1);
        assertFirstFit(22, 2, -0.470_518, 0.866_025, -0.169_152, 2, 3);
        assertFirstFit(22, 2, -0.410_706, 0.866_025, -0.285_167, 4);
        assertFirstFit(22, -7, -0.615_768, 0.766_044, 0.184_405, 1, 2, 3);
        assertFirstFit(22, -7, -0.549_467, 0.819_152, 0.164_549, 4);
        assertFirstFit(23.5F, 3, -0.656_732, 0.707_107, -0.262_114, 1, 2, 3);
        assertFirstFit(23.5F, 3, -0.596_995, 0.766_044, -0.238_272, 4);
        assertFirstFit(16, 3.5F, -0.725_139, 0.642_788, 0.246_976, 1, 4);
        assertFirstFit(18.5F, 1.5F, -0.279_942, 0.766_044, -0.578_626, 0);

        assertNothingFits(22, -7, 0);
        assertNothingFits(23.5F, 3, 0);
        assertNothingFits(16, 3.5F, 0, 2, 3);
        assertNothingFits(18.5F, 1.5F, 1, 2, 3, 4);
        assertNothingFits(9.5F, 1, 0, 1, 2, 3, 4);
    }

    private static void assertFirstFit(
            float x, float z, double dirX, double dirY, double dirZ, int... shapes) {
        EggSpot[] bed = twoEggs();
        for (int shape : shapes) {
            EggSpot found = ArmClearance.firstFit(x, z, shape, bed, bed.length);
            assertNotNull(found, "shape " + shape + " at " + x + ", " + z);
            assertSpot(found, x, z, dirX, dirY, dirZ, shape);
            assertTrue(ArmClearance.spotFits(x, z, shape, bed, bed.length));
        }
    }

    private static void assertNothingFits(float x, float z, int... shapes) {
        EggSpot[] bed = twoEggs();
        for (int shape : shapes) {
            String egg = "shape " + shape + " at " + x + ", " + z;
            assertNull(ArmClearance.firstFit(x, z, shape, bed, bed.length), egg);
            assertFalse(ArmClearance.spotFits(x, z, shape, bed, bed.length), egg);
        }
    }

    private static EggSpot[] twoEggs() {
        return new EggSpot[] {
            EggSpot.of(13.5F, 0, 80, 0, EggShapes.ROUND),
            EggSpot.of(18.5F, 6.5F, 70, -45, EggShapes.NORMAL)
        };
    }

    private static void assertSpot(
            EggSpot spot, float x, float z, double dirX, double dirY, double dirZ, int shape) {
        String egg = "shape " + shape + " at " + x + ", " + z;
        assertEquals(x, spot.x(), egg);
        assertEquals(z, spot.z(), egg);
        assertEquals(dirX, spot.dirX(), 1.0E-5, egg);
        assertEquals(dirY, spot.dirY(), 1.0E-5, egg);
        assertEquals(dirZ, spot.dirZ(), 1.0E-5, egg);
        assertEquals(shape, spot.shape(), egg);
    }

    private static boolean fitsAlone(EggSpot spot) {
        return ArmClearance.fits(spot, EMPTY_BED, 0);
    }

    /** Returns the folded arm at a yaw, solved. */
    private static ArmFrame folded(double yawDegrees) {
        double sin = Math.sin(Math.toRadians(yawDegrees));
        double cos = Math.cos(Math.toRadians(yawDegrees));
        ArmFrame frame = new ArmFrame();
        frame.x = (float) (-1.5 + FOLDED_OUT * sin);
        frame.y = 31.5F;
        frame.z = (float) (0.037_57 - FOLDED_OUT * cos);
        frame.dirX = (float) sin;
        frame.dirZ = (float) -cos;
        assertTrue(ArmSolver.solve(frame));
        return frame;
    }

    private static double armGap(ArmFrame frame, Boxes others) {
        Boxes arm = new Boxes(ArmClearance.ARM_CUBES);
        ArmClearance.placeArm(frame, arm, 0);
        double smallest = Double.MAX_VALUE;
        for (int i = 0; i < arm.size(); i++) {
            for (int j = 0; j < others.size(); j++) {
                smallest = Math.min(smallest, gap(arm, i, others, j));
            }
        }
        return smallest;
    }

    private static double gap(Boxes a, int i, Boxes b, int j) {
        return ArmClearance.gap(a, i, b, j, Double.POSITIVE_INFINITY);
    }
}
