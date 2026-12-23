package net.dumbcode.projectnublar.client.incubator;

import static net.dumbcode.projectnublar.client.incubator.EggsInNest.Drawing.CRACKED;
import static net.dumbcode.projectnublar.client.incubator.EggsInNest.Drawing.NOTHING;
import static net.dumbcode.projectnublar.client.incubator.EggsInNest.Drawing.WHOLE;
import static net.dumbcode.projectnublar.client.incubator.EggsInNest.drawing;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonElement;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.incubator.rule.ArmEvent;
import net.dumbcode.projectnublar.incubator.rule.ArmFrame;
import net.dumbcode.projectnublar.incubator.rule.ArmSolver;
import net.dumbcode.projectnublar.incubator.rule.ArmTimeline;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.incubator.rule.EggShapes;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.HandPose;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Each egg shows its look and lies at its spot, and the egg in the claw turns with the claw. */
final class EggsInNestTest {
    private static final double TOLERANCE_PX = 0.01;
    private static final double TRAY_Y = 19;
    private static final List<String> MODELS =
            List.of("round", "tall_3", "normal", "velociraptor", "tyrannosaurus");

    // The defaults of the three wobble values: 30 and 90 seconds, 4 degrees.
    private static final int MIN_TICKS = 600;
    private static final int MAX_TICKS = 1800;
    private static final float PEAK_DEGREES = 4;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void anIncubatingAndAReadyEggDrawTheWholeEgg() {
        assertEquals(WHOLE, drawing(EggKind.INCUBATING, true, true));
        assertEquals(WHOLE, drawing(EggKind.READY, true, true));
        assertEquals(0, WHOLE.crackStage);
    }

    @Test
    void aDeadEggDrawsWithCrackStageTwo() {
        assertEquals(CRACKED, drawing(EggKind.DEAD, true, true));
        assertEquals(2, CRACKED.crackStage);
    }

    @Test
    void aPlaceWithNoSpotDrawsNothing() {
        assertEquals(NOTHING, drawing(EggKind.INCUBATING, false, true));
        assertEquals(NOTHING, drawing(EggKind.DEAD, false, true));
    }

    @Test
    void anEmptyPlaceDrawsNothing() {
        assertEquals(NOTHING, drawing(EggKind.NONE, true, true));
        assertEquals(NOTHING, drawing(EggKind.NONE, false, true));
    }

    @Test
    void anUnfinishedIncubatorDrawsNoEgg() {
        for (EggKind kind : EggKind.values()) {
            assertEquals(NOTHING, drawing(kind, true, false));
        }
    }

    @Test
    void onlyAnEggWhoseClockRunsWobbles() {
        float widest = 0;
        for (int tick = 0; tick < MIN_TICKS + MAX_TICKS; tick++) {
            widest = Math.max(widest, Math.abs(wobble(true, tick)));
            assertEquals(0, wobble(false, tick));
        }
        assertEquals(PEAK_DEGREES, widest, 0.01);
    }

    private static float wobble(boolean clockRuns, long tick) {
        return EggsInNest.wobble(clockRuns, 7, tick, 0, MIN_TICKS, MAX_TICKS, PEAK_DEGREES);
    }

    @Test
    void theActiveEggTakesItsSpinFromTheTimeline() {
        ArmEvent event = turn(EggSpot.of(13.5F, 0, 80, 0, EggShapes.NORMAL), 3, 1, 180);
        // The turn of 180 degrees goes from tick 95 to tick 145.
        assertEquals(180, EggsInNest.spin(event, 3, 180, 95, 0), 0.01);
        assertEquals(270, EggsInNest.spin(event, 3, 180, 119, 1), 0.01);
        assertEquals(360, EggsInNest.spin(event, 3, 180, 145, 0), 0.01);
        assertEquals(180, EggsInNest.spin(event, 4, 180, 120, 0));

        ArmEvent back =
                new ArmEvent(ArmEvent.Kind.RETURN, 3, 0, 1, event.from(), event.to(), 15.9F, 90, 0);
        assertEquals(180, EggsInNest.spin(back, 3, 180, 5, 0));
        assertEquals(0, EggsInNest.spin(ArmEvent.AT_REST, 3, 0, 5, 0));
    }

    private static ArmEvent turn(EggSpot spot, int place, int chainStep, float spin) {
        return new ArmEvent(
                ArmEvent.Kind.TURN,
                place,
                0,
                chainStep,
                HandPose.REST,
                ArmSolver.grip(spot),
                EggShapes.gripDegrees(spot.shape()),
                spin,
                0);
    }

    @Test
    void theSameKindAndSpeciesKeepTheirStackObject() {
        var stacks = new EggsInNest.LastStack<Object, Object>((_, _) -> new Object());
        Object tyrannosaurus = new Object();
        Object velociraptor = new Object();
        Object first = stacks.of(WHOLE, tyrannosaurus);
        assertSame(first, stacks.of(WHOLE, tyrannosaurus));

        Object other = stacks.of(WHOLE, velociraptor);
        assertNotSame(first, other);
        Object dead = stacks.of(CRACKED, velociraptor);
        assertNotSame(other, dead);
        assertSame(dead, stacks.of(CRACKED, velociraptor));
    }

    @Test
    void eachEggRestsOnTheTrayAtItsSpotAlongItsDirection() throws IOException {
        for (int shape = 0; shape < MODELS.size(); shape++) {
            List<double[]> corners = eggCorners(shape);
            for (float pitch : new float[] {80, 55, 25}) {
                for (float yawOffset : new float[] {-60, 0, 45}) {
                    EggSpot spot = EggSpot.of(12, -3, pitch, yawOffset, shape);
                    String place = MODELS.get(shape) + " " + pitch + "/" + yawOffset;
                    double lowest = Double.POSITIVE_INFINITY;
                    for (double[] corner : corners) {
                        lowest = Math.min(lowest, inNest(spot, 0, 0, corner)[1]);
                    }
                    assertEquals(TRAY_Y, lowest, TOLERANCE_PX, place);

                    double[] base = inNest(spot, 0, 0, new double[] {0, 0, 0});
                    assertEquals(12, base[0], TOLERANCE_PX, place);
                    assertEquals(-3, base[2], TOLERANCE_PX, place);
                    double length = EggShapes.lengthPx(shape);
                    // The item is twice as large as the egg in the nest.
                    double[] top = inNest(spot, 0, 0, new double[] {0, 2 * length, 0});
                    assertEquals(base[0] + spot.dirX() * length, top[0], TOLERANCE_PX, place);
                    assertEquals(base[1] + spot.dirY() * length, top[1], TOLERANCE_PX, place);
                    assertEquals(base[2] + spot.dirZ() * length, top[2], TOLERANCE_PX, place);
                }
            }
        }
    }

    /** The egg leans toward the arm and back, about its base, and not to a side. */
    @Test
    void aWobbleRocksTheEggAlongItsDirectionAlsoWhenItIsTurned() {
        EggSpot spot = EggSpot.of(18, 5, 60, 30, EggShapes.NORMAL);
        double level = Math.hypot(spot.dirX(), spot.dirZ());
        for (float spin : new float[] {0, 180, 73}) {
            double[] base = inNest(spot, spin, 4, new double[] {0, 0, 0});
            double[] top = inNest(spot, spin, 4, new double[] {0, 10, 0});
            assertEquals(18, base[0], TOLERANCE_PX);
            assertEquals(5, base[2], TOLERANCE_PX);
            double lean = Math.toRadians(90 - 60 + 4);
            double out = 5 * Math.sin(lean) / level;
            assertEquals(base[0] + spot.dirX() * out, top[0], TOLERANCE_PX);
            assertEquals(base[1] + 5 * Math.cos(lean), top[1], TOLERANCE_PX);
            assertEquals(base[2] + spot.dirZ() * out, top[2], TOLERANCE_PX);
        }
    }

    /**
     * The drawn claw and the drawn egg turn as one piece: each corner of the egg keeps its distance
     * to each corner of both fingers. So the two turn to the same side, about the same line.
     */
    @Test
    void theEggTurnsWithTheClawThatHoldsIt() throws IOException {
        BakedIncubator incubator = new BakedIncubator();
        ArmBones bones = new ArmBones();
        ArmFrame frame = new ArmFrame();
        for (int shape = 0; shape < MODELS.size(); shape++) {
            EggSpot spot = EggSpot.of(13.5F, 6.5F, 70, 45, shape);
            for (int chainStep = 1; chainStep <= 2; chainStep++) {
                ArmEvent event = turn(spot, 0, chainStep, 180);
                int spinStart = chainStep == 1 ? 95 : 50;
                List<Double> held = null;
                for (int ticks = 0; ticks <= ArmTimeline.SPIN; ticks += 5) {
                    int time = spinStart + ticks;
                    ArmTimeline.pose(event, time, 0, frame);
                    bones.set(frame);
                    bones.turn(incubator.snapshots());
                    float spin = EggsInNest.spin(event, 0, 180, time, 0);
                    List<Double> gaps = gaps(incubator, spot, spin, eggCorners(shape));
                    if (held == null) {
                        held = gaps;
                    }
                    assertGaps(held, gaps, MODELS.get(shape) + " at tick " + time);
                }
            }
        }
    }

    private static List<Double> gaps(
            BakedIncubator incubator, EggSpot spot, float spin, List<double[]> egg) {
        List<double[]> claw = new ArrayList<>();
        for (String finger : List.of("RoboticHand5", "RoboticHand6")) {
            var cube = incubator.cubes(finger).getFirst();
            for (int corner = 0; corner < BakedIncubator.CORNERS; corner++) {
                claw.add(incubator.drawn(finger, BakedIncubator.corner(cube, corner)));
            }
        }
        List<Double> gaps = new ArrayList<>();
        for (double[] corner : egg) {
            double[] drawn = inNest(spot, spin, 0, corner);
            for (double[] point : claw) {
                gaps.add(
                        Math.hypot(
                                Math.hypot(drawn[0] - point[0], drawn[1] - point[1]),
                                drawn[2] - point[2]));
            }
        }
        return gaps;
    }

    private static void assertGaps(List<Double> expected, List<Double> actual, String place) {
        for (int i = 0; i < expected.size(); i++) {
            // The drawn elbow is 0.0125 px off the solved one.
            assertEquals(expected.get(i), actual.get(i), 0.05, place);
        }
    }

    /** Returns where a point of an egg model is drawn, from its base centre in item pixels. */
    private static double[] inNest(EggSpot spot, float spin, float wobble, double[] point) {
        PoseStack poses = new PoseStack();
        EggsInNest.place(poses, spot, spin, wobble, new Quaternionf());
        // The egg is an item, so its x is not mirrored on the way in.
        Vector3f item = new Vector3f((float) point[0], (float) point[1], (float) point[2]);
        return BakedIncubator.toFile(poses, item.div(16));
    }

    private static List<double[]> eggCorners(int shape) throws IOException {
        List<double[]> corners = new ArrayList<>();
        var file =
                BakedIncubator.read(
                        "/assets/projectnublar/models/egg/" + MODELS.get(shape) + ".json");
        for (JsonElement element : file.getAsJsonArray("elements")) {
            double[] from = BakedIncubator.numbers(element.getAsJsonObject(), "from");
            double[] to = BakedIncubator.numbers(element.getAsJsonObject(), "to");
            for (int corner = 0; corner < BakedIncubator.CORNERS; corner++) {
                corners.add(
                        new double[] {
                            ((corner & 1) == 0 ? from : to)[0] - 8,
                            ((corner & 2) == 0 ? from : to)[1],
                            ((corner & 4) == 0 ? from : to)[2] - 8
                        });
            }
        }
        return corners;
    }
}
