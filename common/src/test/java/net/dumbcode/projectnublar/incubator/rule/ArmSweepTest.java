package net.dumbcode.projectnublar.incubator.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.incubator.rule.ArmClearance.Boxes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Every move of the arm over full beds of eggs, with the real boxes of the model. The tests print
 * the counts and the smallest gaps that they find. A gap is the widest one on the 15 axes of the
 * separating-axis test, so the real distance is that gap or more.
 */
class ArmSweepTest {
    private static final int EGGS = 9;
    private static final int FILLS = 20;

    /** The fills of each kind over which the arm is followed: the seeds 0 to 4. */
    private static final int WALKED_FILLS = 5;

    private static final int MIXED = EggShapes.COUNT;
    private static final int NO_EGG = -1;
    private static final int BOXES = ArmClearance.EGG_BOXES;
    private static final double WIDER_CLEAR_PX = 0.2;

    /** The bound of the fit rule: {@link ArmClearance#fits} says why a cut is accepted. */
    private static final double DEEPEST_CUT_PX = 0.4;

    /**
     * How deep an egg may go into the tray while it turns. It is the geometric maximum of any egg
     * at a pitch of 25 to 80 degrees: 0.469 px, at 25 degrees and half way between two sides.
     */
    private static final double DEEPEST_EGG_IN_TRAY_PX = 0.47;

    /** The fingers touch the egg that they hold. This is only the room for rounded numbers. */
    private static final double TOUCH_PX = 0.001;

    /** The steps between the points of a finger's face that are looked up in the held egg. */
    private static final int FACE_STEPS = 6;

    /**
     * How far a finger corner may go in half a tick. The largest move over the six beds is 0.916
     * px, where the folded arm turns about its axis. A claw that snaps round moves by 5 px.
     */
    private static final double LONGEST_FINGER_STEP_PX = 0.92;

    /** The free spots lie half a pixel apart: 35 on x and 35 on z. */
    private static final int SPOTS_PER_SIDE = 35;

    private static final int SPOTS = SPOTS_PER_SIDE * SPOTS_PER_SIDE;

    static final List<String> FILL_NAMES =
            List.of("round", "tall_3", "normal", "velociraptor", "tyrannosaurus", "mixed");

    /** The beds of each name that reach nine eggs. */
    private static final List<Integer> FULL_BEDS = List.of(14, 20, 20, 20, 19, 15);

    /** The six beds of the plan: the pitch and the yaw offset of the eggs 1 to 9. */
    private static final Map<String, EggSpot[]> LAYOUTS = layouts();

    /** The beds that were filled by hand: for each name of a fill, one bed for each seed. */
    private static final List<List<EggSpot[]>> handFills = new ArrayList<>();

    /** The fills share no state. In parallel they took 1.7 s in place of 6.3 s on 12 cores. */
    @BeforeAll
    static void fillTheBedsByHand() {
        for (int kind = 0; kind < FILL_NAMES.size(); kind++) {
            int filled = kind;
            handFills.add(
                    IntStream.range(0, FILLS)
                            .parallel()
                            .mapToObj(seed -> handFill(filled, seed, EGGS))
                            .toList());
        }
    }

    /** What the arm does at a tick, for the smallest gap of each kind of move. */
    private enum Part {
        WAIT,
        TURN_UNDER_LID,
        REACH_OR_FOLD,
        CARRY,
        DOWN_OR_UP,
        FINGERS,
        TURN_WITH_EGG,
        TURNING_EGG
    }

    /**
     * One event of the arm over a bed.
     *
     * @param egg the egg that a turn takes, or the egg that is gone in a return, or -1
     */
    private record Move(String name, ArmEvent event, LidLift lid, int egg) {
        int ticks() {
            if (event.kind() == ArmEvent.Kind.RETURN) {
                return ArmTimeline.RETURN_TICKS;
            }
            return event.chainStep() == 1
                    ? ArmTimeline.FIRST_TURN_TICKS
                    : ArmTimeline.CHAIN_TURN_TICKS;
        }

        /** The ticks before the wrist goes down. */
        int downStart() {
            return event.chainStep() == 1 ? 75 : 30;
        }

        Part partAt(double tick) {
            if (event.kind() == ArmEvent.Kind.RETURN) {
                if (tick < 10) {
                    return Part.DOWN_OR_UP;
                }
                return tick < 30 ? Part.REACH_OR_FOLD : Part.TURN_UNDER_LID;
            }
            double fromDown = tick - downStart();
            if (fromDown < 0) {
                return partBeforeDown(tick);
            }
            if (fromDown < 10) {
                return Part.DOWN_OR_UP;
            }
            boolean turns = fromDown >= 20 && fromDown < 70;
            return turns ? Part.TURN_WITH_EGG : Part.FINGERS;
        }

        private Part partBeforeDown(double tick) {
            if (event.chainStep() > 1) {
                return tick < 10 ? Part.DOWN_OR_UP : Part.CARRY;
            }
            if (tick < 20) {
                return Part.WAIT;
            }
            return tick < 55 ? Part.TURN_UNDER_LID : Part.REACH_OR_FOLD;
        }
    }

    private static Map<String, EggSpot[]> layouts() {
        Map<String, EggSpot[]> layouts = new LinkedHashMap<>();
        layouts.put(
                "round",
                layout(
                        new int[] {0},
                        new int[] {80, 80, 80, 80, 80, 80, 70, 80, 70},
                        new int[] {0, 0, 0, 45, 0, -45, 45, 0, -45}));
        layouts.put(
                "tall_3",
                layout(
                        new int[] {1},
                        new int[] {80, 80, 80, 80, 80, 80, 70, 80, 70},
                        new int[] {0, 0, 0, 15, 0, -15, 45, 0, -45}));
        layouts.put(
                "normal",
                layout(
                        new int[] {2},
                        new int[] {80, 80, 80, 80, 80, 80, 70, 80, 70},
                        new int[] {0, 0, 0, 30, 0, -30, 45, 0, -45}));
        layouts.put(
                "velociraptor",
                layout(
                        new int[] {3},
                        new int[] {80, 80, 80, 80, 80, 80, 70, 80, 70},
                        new int[] {0, 0, 0, 30, 0, -30, 45, 0, -45}));
        layouts.put(
                "tyrannosaurus",
                layout(
                        new int[] {4},
                        new int[] {80, 80, 80, 80, 80, 80, 80, 80, 75},
                        new int[] {15, 45, -15, 15, -30, -15, 15, -15, -30}));
        layouts.put(
                "mixed",
                layout(
                        new int[] {0, 1, 2, 3, 4},
                        new int[] {80, 80, 80, 80, 80, 80, 70, 80, 70},
                        new int[] {0, 0, 0, 60, 0, -45, 45, 0, -45}));
        return layouts;
    }

    /** Returns three rows of three eggs, whose shapes repeat in the given order. */
    private static EggSpot[] layout(int[] shapes, int[] pitches, int[] yawOffsets) {
        float[] xs = {8.5F, 13.5F, 18.5F};
        float[] zs = {-6.5F, 0, 6.5F};
        EggSpot[] eggs = new EggSpot[EGGS];
        for (int i = 0; i < EGGS; i++) {
            int shape = shapes[i % shapes.length];
            eggs[i] = EggSpot.of(xs[i / 3], zs[i % 3], pitches[i], yawOffsets[i], shape);
        }
        return eggs;
    }

    @Test
    void nineEggsOfEachModelFitAndSoDoesAMixedNine() {
        LAYOUTS.forEach((name, eggs) -> {
            for (int i = 0; i < EGGS; i++) {
                String egg = name + " egg " + (i + 1);
                assertTrue(ArmClearance.fits(eggs[i], eggs, i), egg);
                assertTrue(ArmClearance.fits(eggs[i], eggs, i, WIDER_CLEAR_PX), egg + ", wider");
            }
        });
    }

    @Test
    void theScanFindsTheFreeSpotsOfThePlan() {
        int[] planned = {978, 1186, 1167, 1167, 1197};
        for (int shape = 0; shape < EggShapes.COUNT; shape++) {
            int free = 0;
            for (int spot = 0; spot < SPOTS; spot++) {
                if (ArmClearance.spotFits(spotX(spot), spotZ(spot), shape, new EggSpot[0], 0)) {
                    free++;
                }
            }
            print("free spots, %s: %d of %d%n", FILL_NAMES.get(shape), free, SPOTS);
            assertEquals(planned[shape], free, 10, FILL_NAMES.get(shape));
        }
    }

    /**
     * The seeds are 0 to 19. Measured on 2026-12-22 with the seeds 0 to 99, as the lowest count,
     * the middle count and the runs of 100 that reach nine eggs: round 7, 9, 52; tall_3 9, 9, 100;
     * normal and velociraptor 8, 9, 92; tyrannosaurus 7, 9, 97; mixed 8, 9, 87.
     */
    @Test
    void aPlayerWhoPlacesByHandReachesNine() {
        List<String> tooFew = new ArrayList<>();
        for (int kind = 0; kind < FILL_NAMES.size(); kind++) {
            int[] counts = new int[FILLS];
            int full = 0;
            for (int seed = 0; seed < FILLS; seed++) {
                counts[seed] = handFills.get(kind).get(seed).length;
                full += counts[seed] == EGGS ? 1 : 0;
            }
            Arrays.sort(counts);
            int lowest = counts[0];
            int middle = counts[FILLS / 2];
            String name = FILL_NAMES.get(kind);
            print("hand fills, %s: lowest %d, middle %d, ", name, lowest, middle);
            print("nine eggs in %d of %d%n", full, FILLS);
            assertEquals(FULL_BEDS.get(kind), full, name);
            if (middle != EGGS || lowest < 6) {
                tooFew.add(name + " (lowest " + lowest + ", middle " + middle + ")");
            }
        }
        assertEquals(List.of(), tooFew);
    }

    @Test
    void everyMoveOverTheNineEggLayoutsIsClear() {
        Map<Part, Double> gaps = new EnumMap<>(Part.class);
        LAYOUTS.forEach((name, eggs) -> {
            Walk walk = new Walk(name, eggs, gaps);
            walk.follow(moves(eggs));
            assertNothingIsCut(walk);
            print("turning egg in the tray, %s: %.3f px%n", name, walk.eggInTrayPx);
        });
        gaps.forEach((part, gap) -> print("smallest gap, %s: %.3f px%n", part, gap));
        gaps.forEach((part, gap) -> assertTrue(gap >= 0, part + " has a gap of " + gap));
        assertEquals(Part.values().length, gaps.size());
    }

    private static void assertNothingIsCut(Walk walk) {
        assertNull(walk.refusedAt, "The rule for a clear pose refuses one");
        assertEquals(0, walk.deepestPx, walk.deepestAt);
        assertTheHeldEggLiesWell(walk);
    }

    private static void assertTheHeldEggLiesWell(Walk walk) {
        String fingers = walk.name + ": the fingers go " + walk.fingersInEggPx + " px into the egg";
        assertTrue(walk.fingersInEggPx <= TOUCH_PX, fingers);
        String egg = walk.name + ": an egg goes " + walk.eggInTrayPx + " px into the tray";
        assertTrue(walk.eggInTrayPx <= DEEPEST_EGG_IN_TRAY_PX, egg);
    }

    @Test
    void noFingerJumpsOnAnyMove() {
        Map<ArmEvent.Kind, Double> longest = new EnumMap<>(ArmEvent.Kind.class);
        LAYOUTS.forEach((name, eggs) -> {
            for (Move move : moves(eggs)) {
                double step = longestFingerStep(move);
                longest.merge(move.event().kind(), step, Math::max);
                String at = name + ", " + move.name() + ": " + step;
                assertTrue(step <= LONGEST_FINGER_STEP_PX, at);
            }
        });
        longest.forEach((kind, px) -> print("longest finger step, %s: %.3f px%n", kind, px));
    }

    /**
     * The hand points to opposite sides at the two eggs, exactly in the first case and nearly in
     * the others. Two mixed direction vectors go through the vertical or close by it here, and the
     * claw snapped round by 5 px in half a tick.
     */
    @Test
    void theClawDoesNotSnapRoundBetweenTwoEggsThatLeanOppositeWays() {
        float[][] yawOffsets = {
            {56.825_066F, -57.127_716F},
            {56.825_066F, -57.127F},
            {56.8F, -57.1F},
            {56.825_066F, -56.5F},
            {56, -57.127_716F}
        };
        for (float[] offsets : yawOffsets) {
            EggSpot first = EggSpot.of(8.5F, -6.5F, 80, offsets[0], EggShapes.NORMAL);
            EggSpot second = EggSpot.of(8.5F, 6.5F, 80, offsets[1], EggShapes.NORMAL);
            Move there = chainTurn("there", 2, afterTurn(first, 270), second, 1);
            Move back = chainTurn("back", 3, afterTurn(second, -270), first, 0);
            for (Move move : List.of(there, back)) {
                double step = longestFingerStep(move);
                String at = move.name() + " with " + Arrays.toString(offsets) + ": " + step;
                assertTrue(step <= LONGEST_FINGER_STEP_PX, at);
            }
        }
    }

    /** Returns the longest way of a finger corner in half a tick of the move, in pixels. */
    private static double longestFingerStep(Move move) {
        ArmFrame frame = new ArmFrame();
        float[] last = new float[48];
        float[] now = new float[48];
        ArmTimeline.pose(move.event(), 0, 0, frame);
        ArmClearance.fingerCorners(frame, last);
        double longest = 0;
        for (int half = 1; half <= 2 * move.ticks(); half++) {
            ArmTimeline.pose(move.event(), half / 2, half % 2 * 0.5F, frame);
            ArmClearance.fingerCorners(frame, now);
            for (int i = 0; i < now.length; i += 3) {
                double level = Math.hypot(now[i] - last[i], now[i + 2] - last[i + 2]);
                longest = Math.max(longest, Math.hypot(level, now[i + 1] - last[i + 1]));
            }
            System.arraycopy(now, 0, last, 0, now.length);
        }
        return longest;
    }

    /**
     * The fit rule tests the arm in poses and not on the way between them, so on these beds the
     * claw can cut an egg for a moment. Measured on 2026-12-22 with the seeds 0 to 99: the deepest
     * cut is 0.365 px, and the longest one lasts 3.5 ticks.
     */
    @Test
    void noMoveOverHandFillsCutsDeeperThanFourTenthsOfAPixel() {
        List<Walk> walks =
                IntStream.range(0, WALKED_FILLS * FILL_NAMES.size())
                        .parallel()
                        .mapToObj(i -> walkOverFill(i / WALKED_FILLS, i % WALKED_FILLS))
                        .toList();
        double deepestPx = 0;
        String deepestAt = "nothing is cut";
        for (Walk walk : walks) {
            assertTheHeldEggLiesWell(walk);
            if (walk.deepestPx > deepestPx) {
                deepestPx = walk.deepestPx;
                deepestAt = walk.deepestAt;
            }
        }
        print("deepest cut over hand fills: %.3f px, %s%n", deepestPx, deepestAt);
        assertTrue(deepestPx <= DEEPEST_CUT_PX, "A cut of " + deepestPx + " px, " + deepestAt);
    }

    /**
     * The arm swings each egg of the beds to the end that random draws give it, then it goes to
     * each other egg and back to rest from there. It also goes back to rest from the middle of the
     * swing, when a player takes the egg out.
     */
    @Test
    void aTurnToANewDirectionCutsNoDeeperThanATurnInPlace() {
        List<Walk> walks =
                IntStream.range(0, WALKED_FILLS * FILL_NAMES.size())
                        .parallel()
                        .mapToObj(i -> walkOverDrawnTurns(i / WALKED_FILLS, i % WALKED_FILLS))
                        .flatMap(List::stream)
                        .toList();
        double deepestPx = 0;
        String deepestAt = "nothing is cut";
        for (Walk walk : walks) {
            assertTheHeldEggLiesWell(walk);
            if (walk.deepestPx > deepestPx) {
                deepestPx = walk.deepestPx;
                deepestAt = walk.deepestAt;
            }
        }
        print("deepest cut with drawn ends: %.3f px, %s%n", deepestPx, deepestAt);
        assertTrue(deepestPx <= DEEPEST_CUT_PX, "A cut of " + deepestPx + " px, " + deepestAt);
    }

    /** Follows the turn of each egg of one bed, by turns an odd and an even step of a chain. */
    private static List<Walk> walkOverDrawnTurns(int kind, int seed) {
        EggSpot[] eggs = handFills.get(kind).get(seed);
        String name = FILL_NAMES.get(kind) + " fill " + seed;
        Random random = new Random(seed);
        List<Walk> walks = new ArrayList<>();
        for (int egg = 0; egg < eggs.length; egg++) {
            int step = 1 + egg % 2;
            Move inPlace =
                    chainTurn("drawn turn of egg " + egg, step, HandPose.REST, eggs[egg], egg);
            EggSpot[] others = without(eggs, egg);
            ArmEvent turn =
                    ArmClearance.withDrawnEnd(
                            inPlace.event(), eggs[egg], others, others.length, random::nextFloat);
            Walk there = new Walk(name, eggs, null);
            there.follow(List.of(new Move(inPlace.name(), turn, inPlace.lid(), egg)));
            there.follow(returnsInMidTurn(turn, inPlace.downStart() + 20, egg));
            walks.add(there);

            EggSpot[] turned = eggs.clone();
            turned[egg] = turn.turnTo() == null ? eggs[egg] : turn.turnTo();
            Walk away = new Walk(name + " after the turn", turned, null);
            away.follow(movesFrom(turn, inPlace.ticks(), turned, egg));
            walks.add(away);
        }
        return walks;
    }

    /** Returns the returns from four ticks of the swing, which begins at this tick. */
    private static List<Move> returnsInMidTurn(ArmEvent turn, int swingStart, int egg) {
        List<Move> returns = new ArrayList<>();
        for (int tick : new int[] {5, 15, 25, 40}) {
            ArmFrame frame = new ArmFrame();
            ArmTimeline.pose(turn, swingStart + tick, 0, frame);
            String name = "return from egg " + egg + " in tick " + tick + " of its swing";
            returns.add(returnFrom(name, frame.toHandPose(), egg));
        }
        return returns;
    }

    /** Returns the eggs beside one of them. */
    static EggSpot[] without(EggSpot[] eggs, int egg) {
        return IntStream.range(0, eggs.length)
                .filter(i -> i != egg)
                .mapToObj(i -> eggs[i])
                .toArray(EggSpot[]::new);
    }

    private static List<Move> movesFrom(ArmEvent turn, int ticks, EggSpot[] eggs, int egg) {
        ArmFrame frame = new ArmFrame();
        ArmTimeline.pose(turn, ticks, 0, frame);
        HandPose hand = frame.toHandPose();
        List<Move> moves = new ArrayList<>();
        moves.add(returnFrom("return from egg " + egg, hand, NO_EGG));
        for (int next = 0; next < eggs.length; next++) {
            if (next != egg) {
                String name = "step from egg " + egg + " to egg " + next;
                moves.add(chainTurn(name, turn.chainStep() + 1, hand, eggs[next], next));
            }
        }
        return moves;
    }

    /** The hand fills hold more leaning eggs than the ones over which the arm is followed. */
    @Test
    void aTurningEggGoesNoDeeperIntoTheTrayThanItsShapeAllows() {
        double deepestPx = 0;
        for (List<EggSpot[]> fills : handFills) {
            for (EggSpot[] eggs : fills) {
                for (EggSpot egg : eggs) {
                    deepestPx = Math.max(deepestPx, deepestInTray(egg));
                }
            }
        }
        print("turning egg in the tray, hand fills: %.3f px%n", deepestPx);

        double anyPx = 0;
        for (int shape = 0; shape < EggShapes.COUNT; shape++) {
            for (int pitch = 25; pitch <= 80; pitch++) {
                anyPx = Math.max(anyPx, deepestInTray(EggSpot.of(16, 0, pitch, 0, shape)));
            }
        }
        print("turning egg in the tray, any egg: %.3f px%n", anyPx);
        assertTrue(deepestPx <= anyPx, "A hand fill has an egg at " + deepestPx + " px");
        assertEquals(DEEPEST_EGG_IN_TRAY_PX, anyPx, 0.001);
    }

    private static double deepestInTray(EggSpot egg) {
        Boxes turned = new Boxes(BOXES);
        double deepestPx = 0;
        for (int spin = 0; spin <= 180; spin++) {
            ArmClearance.placeEgg(egg, spin, turned, 0);
            deepestPx = Math.max(deepestPx, depthInTray(turned));
        }
        return deepestPx;
    }

    /** Returns how far the lowest corner of the boxes is under the top of the tray. */
    private static double depthInTray(Boxes egg) {
        double lowest = Double.POSITIVE_INFINITY;
        for (int box = 0; box < egg.size(); box++) {
            for (int corner = 0; corner < 8; corner++) {
                lowest = Math.min(lowest, egg.corner(box, corner, 1));
            }
        }
        return IncubatorRules.TRAY_TOP_Y - lowest;
    }

    private static Walk walkOverFill(int kind, int seed) {
        EggSpot[] eggs = handFills.get(kind).get(seed);
        Walk walk = new Walk(FILL_NAMES.get(kind) + " fill " + seed, eggs, null);
        walk.follow(moves(eggs));
        return walk;
    }

    @Test
    void theArmStaysOutOfANeighboursDomeAtTheSides() {
        List<ArmGeometry.Cube> glass = new ArrayList<>();
        for (int x : new int[] {-32, 32}) {
            for (int z : new int[] {-16, 0, 16}) {
                glass.add(ArmGeometry.Cube.of(x + 6, 19, z - 10, 20, 6, 20));
                glass.add(ArmGeometry.Cube.of(x + 7, 25, z - 9, 18, 4, 18));
            }
        }
        Boxes domes = Boxes.of(glass);
        Set<HandPose> returns = new HashSet<>();
        for (EggSpot[] eggs : LAYOUTS.values()) {
            checkSides(eggs, domes, returns);
        }
        for (List<EggSpot[]> fills : handFills) {
            for (int seed = 0; seed < WALKED_FILLS; seed++) {
                checkSides(fills.get(seed), domes, returns);
            }
        }
    }

    private static void checkSides(EggSpot[] eggs, Boxes domes, Set<HandPose> returns) {
        ArmFrame frame = new ArmFrame();
        Boxes arm = new Boxes(ArmClearance.ARM_CUBES);
        for (Move move : moves(eggs)) {
            ArmEvent event = move.event();
            for (int tick = 0; tick <= move.ticks(); tick++) {
                ArmTimeline.pose(event, tick, 0, frame);
                assertOutsideGlass(frame, arm, domes, move, tick, -1);
                if (event.kind() != ArmEvent.Kind.TURN) {
                    continue;
                }
                // The return depends only on the hand at release. Many chains end alike.
                HandPose hand = frame.toHandPose();
                if (!returns.add(hand)) {
                    continue;
                }
                ArmEvent back = event.startReturn(tick, hand, false);
                for (int step = 0; step <= 65; step++) {
                    ArmTimeline.pose(back, tick + step, 0, frame);
                    assertOutsideGlass(frame, arm, domes, move, tick, step);
                }
            }
        }
    }

    private static void assertOutsideGlass(
            ArmFrame frame, Boxes arm, Boxes domes, Move move, int tick, int step) {
        ArmClearance.placeArm(frame, arm, 0);
        for (int part = 0; part < arm.size(); part++) {
            for (int box = 0; box < domes.size(); box++) {
                if (!ArmClearance.apart(arm, part, domes, box, 0)) {
                    throw new AssertionError(
                            move
                                    + " tick "
                                    + tick
                                    + " return "
                                    + step
                                    + " arm box "
                                    + part
                                    + " glass box "
                                    + box);
                }
            }
        }
    }

    @Test
    void aReturnFromAnyTickOfATurnIsClear() {
        EggSpot[] eggs = LAYOUTS.get("mixed");
        List<Move> returns = new ArrayList<>();
        for (int egg = 0; egg < EGGS; egg++) {
            ArmEvent turn = firstTurn(eggs[egg], egg);
            for (int tick : new int[] {30, 60, 80, 90, 120, 150}) {
                ArmFrame frame = new ArmFrame();
                ArmTimeline.pose(turn, tick, 0, frame);
                String name = "return from egg " + egg + " at tick " + tick;
                returns.add(returnFrom(name, frame.toHandPose(), egg));
            }
        }
        Walk walk = new Walk("mixed", eggs, null);
        walk.follow(returns);
        assertNothingIsCut(walk);
    }

    @Test
    void noPoseOfTheSweepIsNaN() {
        ArmFrame frame = new ArmFrame();
        LAYOUTS.forEach((name, eggs) -> {
            for (Move move : moves(eggs)) {
                for (int half = 0; half <= 2 * move.ticks(); half++) {
                    ArmTimeline.pose(move.event(), half / 2, half % 2 * 0.5F, frame);
                    float place = frame.x + frame.y + frame.z + frame.roll + frame.claw;
                    float direction = frame.dirX + frame.dirY + frame.dirZ;
                    float angles = frame.yaw + frame.upper + frame.fore;
                    boolean finite = Float.isFinite(place + direction + angles);
                    assertTrue(finite, name + " " + move.name() + " half tick " + half);
                }
            }
        });
    }

    /** Returns each first turn, each step between two eggs in both senses, and each return. */
    private static List<Move> moves(EggSpot[] eggs) {
        List<Move> moves = new ArrayList<>();
        LidLift lid = LidLift.DOWN.flipped(true, 0);
        for (int egg = 0; egg < eggs.length; egg++) {
            moves.add(new Move("first turn of egg " + egg, firstTurn(eggs[egg], egg), lid, egg));
            HandPose done = afterTurn(eggs[egg], 270);
            moves.add(returnFrom("return from egg " + egg, done, NO_EGG));
            for (int next = 0; next < eggs.length; next++) {
                if (next != egg) {
                    String name = "step from egg " + egg + " to egg " + next;
                    moves.add(chainTurn(name + " after +270", 2, done, eggs[next], next));
                    HandPose other = afterTurn(eggs[egg], -270);
                    moves.add(chainTurn(name + " after -270", 3, other, eggs[next], next));
                }
            }
        }
        return moves;
    }

    private static ArmEvent firstTurn(EggSpot spot, int egg) {
        HandPose grip = ArmSolver.grip(spot);
        float degrees = EggShapes.gripDegrees(spot.shape());
        return new ArmEvent(ArmEvent.Kind.TURN, egg, 0, 1, HandPose.REST, grip, degrees, 0, 0);
    }

    private static Move chainTurn(String name, int step, HandPose from, EggSpot spot, int egg) {
        HandPose grip = ArmSolver.grip(spot);
        float degrees = EggShapes.gripDegrees(spot.shape());
        ArmEvent event = new ArmEvent(ArmEvent.Kind.TURN, egg, 0, step, from, grip, degrees, 0, 0);
        return new Move(name, event, LidLift.settled(true), egg);
    }

    /** Returns a return whose lid comes down as soon as the arm is beside it. */
    private static Move returnFrom(String name, HandPose from, int gone) {
        ArmEvent event = new ArmEvent(ArmEvent.Kind.RETURN, 0, 0, 1, from, from, 0, 0, 0);
        LidLift lid = LidLift.settled(true).flipped(false, ArmTimeline.LID_HOLD_TICKS);
        return new Move(name, event, lid, gone);
    }

    /** Returns the hand at the end of a turn: open at the grip point. */
    private static HandPose afterTurn(EggSpot spot, float roll) {
        HandPose grip = ArmSolver.grip(spot);
        return new HandPose(
                grip.x(),
                grip.y(),
                grip.z(),
                grip.dirX(),
                grip.dirY(),
                grip.dirZ(),
                roll,
                ArmTimeline.CLAW_OPEN);
    }

    private static float spotX(int spot) {
        return IncubatorRules.NEST_MIN_X + spot / SPOTS_PER_SIDE * 0.5F;
    }

    private static float spotZ(int spot) {
        return IncubatorRules.NEST_MIN_Z + spot % SPOTS_PER_SIDE * 0.5F;
    }

    /**
     * Returns the eggs of a player who puts each one on a random free spot until nine lie there or
     * no spot is free. An egg more on the bed never frees a spot. So a random spot without room is
     * struck out for its shape and another is drawn, which picks each free spot with the same
     * chance as a draw from the list of all free spots.
     *
     * <p>The plan's script makes that list for each egg and draws once. So one seed gives another
     * bed here than there, and only the counts over many seeds compare.
     *
     * @param kind the place of the bed's name in {@link #FILL_NAMES}
     * @param most the eggs after which the player stops, nine at most
     */
    static EggSpot[] handFill(int kind, int seed, int most) {
        Random random = new Random(seed);
        List<List<Integer>> open = new ArrayList<>();
        for (int shape = 0; shape < EggShapes.COUNT; shape++) {
            List<Integer> spots = new ArrayList<>(SPOTS);
            for (int spot = 0; spot < SPOTS; spot++) {
                spots.add(spot);
            }
            open.add(spots);
        }
        EggSpot[] eggs = new EggSpot[most];
        int count = 0;
        while (count < most) {
            int shape = kind == MIXED ? (seed + count) % EggShapes.COUNT : kind;
            EggSpot egg = placeByHand(random, shape, open.get(shape), eggs, count);
            if (egg == null) {
                break;
            }
            eggs[count] = egg;
            count++;
        }
        return Arrays.copyOf(eggs, count);
    }

    /** Returns an egg on a random free spot, with the direction that the server gives it. */
    private static EggSpot placeByHand(
            Random random, int shape, List<Integer> open, EggSpot[] eggs, int count) {
        while (!open.isEmpty()) {
            int drawn = random.nextInt(open.size());
            float x = spotX(open.get(drawn));
            float z = spotZ(open.get(drawn));
            EggSpot scanned = ArmClearance.firstFit(x, z, shape, eggs, count);
            if (scanned != null) {
                EggSpot tried = randomDirection(random, x, z, shape, eggs, count);
                return tried == null ? scanned : tried;
            }
            // The order of the open spots does not matter: the last one fills the hole.
            open.set(drawn, open.getLast());
            open.removeLast();
        }
        return null;
    }

    private static EggSpot randomDirection(
            Random random, float x, float z, int shape, EggSpot[] eggs, int count) {
        for (int i = 0; i < ArmClearance.RANDOM_TRIES; i++) {
            float pitch = 25 + 55 * random.nextFloat();
            float yawOffset = -60 + 120 * random.nextFloat();
            EggSpot spot = EggSpot.of(x, z, pitch, yawOffset, shape);
            if (ArmClearance.fits(spot, eggs, count)) {
                return spot;
            }
        }
        return null;
    }

    private static void print(String format, Object... values) {
        System.out.printf(Locale.ROOT, format, values);
    }

    /** Follows the arm over one bed and keeps the deepest cut that it makes. */
    private static final class Walk {
        private final String name;
        private final EggSpot[] eggs;

        /** The smallest gap of each kind of move over all beds, or null when none is asked. */
        private final Map<Part, Double> gaps;

        private final ArmFrame frame = new ArmFrame();
        private final Boxes arm = new Boxes(ArmClearance.ARM_CUBES);
        private final Boxes lid = new Boxes(ArmGeometry.LID.size());
        private final Boxes held = new Boxes(BOXES);
        private final Boxes bed;

        /** How far a box reaches into another one at the worst pose, 0 when every pose is clear. */
        private double deepestPx;

        private String deepestAt = "nothing is cut";

        /** The first pose that {@link ArmClearance#frameClear} refuses, or null for none. */
        private String refusedAt;

        /** How far the fingers reach into the egg that they hold. */
        private double fingersInEggPx;

        /** How far a held egg reaches into the tray. */
        private double eggInTrayPx;

        Walk(String name, EggSpot[] eggs, Map<Part, Double> gaps) {
            this.name = name;
            this.eggs = eggs;
            this.gaps = gaps;
            bed = new Boxes(eggs.length * BOXES);
            for (int i = 0; i < eggs.length; i++) {
                ArmClearance.placeEgg(eggs[i], 0, bed, i * BOXES);
            }
        }

        void follow(List<Move> moves) {
            for (Move move : moves) {
                for (int half = 0; half <= 2 * move.ticks(); half++) {
                    checkPose(move, half / 2, half % 2 * 0.5F);
                }
            }
        }

        private void checkPose(Move move, int tick, float partialTick) {
            ArmEvent event = move.event();
            ArmTimeline.pose(event, tick, partialTick, frame);
            double ticks = tick + partialTick;
            boolean isTurn = event.kind() == ArmEvent.Kind.TURN;
            boolean holds = isTurn && ticks >= move.downStart() + ArmTimeline.DOWN;
            int skip = isTurn && !holds ? NO_EGG : move.egg();
            float lidPx = move.lid().heightPx(tick, partialTick);
            ArmClearance.placeArm(frame, arm, 0);
            ArmClearance.placeLid(lidPx, lid);

            double gap = 0;
            if (!ArmClearance.frameClear(frame, lidPx, eggs, eggs.length, skip)) {
                gap = armGap(skip, 0);
                refusedAt = refusedAt == null ? place(move, ticks) : refusedAt;
            }
            if (holds) {
                float spin = ArmTimeline.eggSpin(event, tick, partialTick);
                ArmClearance.placeEgg(heldEgg(move, ticks), spin, held, 0);
                gap = Math.min(gap, Math.min(palmGap(), heldEggGap(move.egg(), 0)));
                fingersInEggPx = Math.max(fingersInEggPx, fingersInEgg());
                eggInTrayPx = Math.max(eggInTrayPx, depthInTray(held));
            }
            if (-gap > deepestPx) {
                deepestPx = -gap;
                deepestAt = place(move, ticks);
            }
            if (gaps != null) {
                Part part = move.partAt(ticks);
                gaps.put(part, armGap(skip, knownGap(part)));
                if (holds) {
                    gaps.put(Part.TURNING_EGG, heldEggGap(move.egg(), knownGap(Part.TURNING_EGG)));
                }
            }
        }

        /** Returns where the egg in the claw is, which a turn swings to its new direction. */
        private EggSpot heldEgg(Move move, double ticks) {
            EggSpot spot = eggs[move.egg()];
            ArmEvent event = move.event();
            if (event.turnTo() == null) {
                return spot;
            }
            // The claw holds the egg from 20 ticks after the start of the way down, for 50 ticks.
            double turned = Math.clamp((ticks - move.downStart() - 20) / 50, 0.0, 1.0);
            return ArmSolver.between(ArmSolver.grip(spot), event.turnTo(), turned);
        }

        private String place(Move move, double ticks) {
            return name + ", " + move.name() + " at tick " + ticks;
        }

        private double knownGap(Part part) {
            return gaps.getOrDefault(part, Double.MAX_VALUE);
        }

        /** Returns the smallest gap around the arm, or the known gap when that is smaller. */
        private double armGap(int skip, double known) {
            Boxes fixed = ArmClearance.obstacles;
            int cubes = arm.size();
            double smallest = smallestGap(arm, cubes, fixed, 0, fixed.size(), known);
            smallest = smallestGap(arm, cubes, lid, 0, lid.size(), smallest);
            for (int egg = 0; egg < eggs.length; egg++) {
                if (egg != skip) {
                    smallest = smallestGap(arm, cubes, bed, egg * BOXES, BOXES, smallest);
                }
            }
            return smallest;
        }

        /** Returns the gap from the held egg to the arm without the fingers, 0 for a clear one. */
        private double palmGap() {
            return smallestGap(arm, ArmClearance.FIRST_FINGER, held, 0, BOXES, 0);
        }

        /**
         * Returns how far the fingers reach into the held egg. Only the outer face of a finger is
         * drawn: the low end on x of the first one and the high end of the second one.
         */
        private double fingersInEgg() {
            double deepest = 0;
            int left = ArmClearance.FIRST_FINGER;
            for (int across = 0; across <= FACE_STEPS; across++) {
                for (int along = 0; along <= FACE_STEPS; along++) {
                    deepest = Math.max(deepest, depthInEgg(left, 0, across, along));
                    deepest = Math.max(deepest, depthInEgg(left + 1, 1, across, along));
                }
            }
            return deepest;
        }

        /** Returns how deep a point of a finger's face on x is in the held egg, 0 for outside. */
        private double depthInEgg(int finger, int face, int across, int along) {
            double[] point = new double[3];
            for (int axis = 0; axis < 3; axis++) {
                double start = arm.corner(finger, face, axis);
                double onY = arm.corner(finger, face + 2, axis) - start;
                double onZ = arm.corner(finger, face + 4, axis) - start;
                point[axis] = start + (onY * across + onZ * along) / FACE_STEPS;
            }
            double deepest = 0;
            for (int box = 0; box < BOXES; box++) {
                deepest = Math.max(deepest, depthInBox(box, point));
            }
            return deepest;
        }

        private double depthInBox(int box, double[] point) {
            double depth = Double.MAX_VALUE;
            for (int own = 0; own < 3; own++) {
                double length = 0;
                double place = 0;
                for (int axis = 0; axis < 3; axis++) {
                    double start = held.corner(box, 0, axis);
                    double edge = held.corner(box, 1 << own, axis) - start;
                    length += edge * edge;
                    place += edge * (point[axis] - start);
                }
                length = Math.sqrt(length);
                place /= length;
                depth = Math.min(depth, Math.min(place, length - place));
            }
            return depth;
        }

        /** Returns the smallest gap between the held egg and the others, or the known gap. */
        private double heldEggGap(int egg, double known) {
            double smallest = known;
            for (int other = 0; other < eggs.length; other++) {
                if (other != egg) {
                    smallest = smallestGap(held, BOXES, bed, other * BOXES, BOXES, smallest);
                }
            }
            return smallest;
        }

        /** Compares the first boxes of one group with a part of another group. */
        private static double smallestGap(
                Boxes a, int countA, Boxes b, int firstB, int countB, double known) {
            double smallest = known;
            for (int i = 0; i < countA; i++) {
                for (int j = firstB; j < firstB + countB; j++) {
                    if (!ArmClearance.spheresApart(a, i, b, j, Math.max(smallest, 0))) {
                        smallest = Math.min(smallest, ArmClearance.gap(a, i, b, j, smallest));
                    }
                }
            }
            return smallest;
        }
    }
}
