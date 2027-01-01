package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WalkCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Curve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Path;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** The work of a look: what it skips and what it does in one tick, on the fakes of the planner. */
class CurveLookTest {

    /** Radius, seconds of a calm half turn and run of the adults (design, section 4). */
    private static final double[][] ADULTS = {
        {5, 4, 6.5}, {4, 6, 4.0}, {6, 9.5, 2.9}, {2.5, 2.5, 8.6}, {2, 1.4, 7.5}, {2.5, 2.7, 6.3}
    };

    private static final WalkPlannerTest.Species GALLIMIMUS = WalkPlannerTest.Species.GALLIMIMUS;

    /** Six blocks straight back to a stand, at the pace of a Gallimimus. */
    private static final Curve WAY_BACK =
            new Curve(new Pose(0.99, 0.5, 0, 0, 0), 0.99, -5.5, Double.NaN, -0.1296, 0, 1, false);

    @Test
    void noCurveLeadsInsideTheCircle() {
        for (double[] adult : ADULTS) {
            Limits limits =
                    new Limits(adult[0], Math.PI / (adult[1] * 20), 0.17, 0.01, 0.01, 0.0279);
            for (double pace : new double[] {0.0279, adult[2] / 40, adult[2] / 20}) {
                double circle = new CurveLook.Walk(pace, false, limits).circle(pace);
                double ease = CurveSums.easeWay(circle, limits.radius());
                Pose from = new Pose(0, 0, 0, pace, 0);
                int inside = 0;
                for (double x = 0; x <= 20; x += 0.5) {
                    for (double z = -8; z <= 12; z += 0.5) {
                        if (CurveSums.isInsideTheCircle(z, x, circle, ease)) {
                            inside++;
                            String place = adult[0] + " at " + pace + " to " + x + ", " + z;
                            assertNull(
                                    CurveStep.curveTo(
                                            from, x, z, Double.NaN, pace, pace, limits, false),
                                    place);
                        }
                    }
                }
                // Four places in each square block of the circle.
                assertTrue(inside > 0.6 * 4 * Math.PI * circle * circle, "only " + inside);
            }
        }
    }

    @Test
    void curvesThatArePlayedOverSeveralTicksGiveTheSameChoice() {
        for (WalkPlannerTest.Species species : WalkPlannerTest.Species.values()) {
            Path[] paths = {
                WalkPlannerTest.path(0, -10),
                WalkPlannerTest.path(3, 0, 6, 0, 6, 9, 0, 9, 0, 20),
                WalkPlannerTest.path(5, 5, -5, 5, -5, -5)
            };
            for (Path path : paths) {
                WalkPlannerTest.Scene noLimit =
                        new WalkPlannerTest.Scene(
                                species,
                                species.run,
                                WalkPlannerTest.NO_LIMIT,
                                WalkPlannerTest.NO_LIMIT);
                noLimit.body.posts.add(new BlockPos(3, 0, 6));
                noLimit.planner.adopt(path, 0);
                noLimit.tickToCurve();
                WalkPlannerTest.Scene scene =
                        new WalkPlannerTest.Scene(species, species.run, 64, 1);
                scene.body.posts.add(new BlockPos(3, 0, 6));
                scene.planner.adopt(path, 0);
                assertTrue(scene.tickToCurve() > 1);
                assertEquals(noLimit.planner.curve(), scene.planner.curve(), species.name());
            }
        }
    }

    @Test
    void aDeadEndEndsTheLookSoon() {
        // A path of 60 places has 240 candidates. Tested one by one they take over 800 ticks.
        for (WalkPlannerTest.Species species : WalkPlannerTest.Species.values()) {
            WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
            for (int z = -3; z <= 4; z++) {
                scene.body.posts.add(new BlockPos(-2, 0, z));
                scene.body.posts.add(new BlockPos(2, 0, z));
            }
            scene.body.posts.add(new BlockPos(0, 0, 4));
            int[] places = new int[120];
            for (int i = 0; i < 60; i++) {
                places[2 * i + 1] = -i - 3;
            }
            scene.planner.adopt(WalkPlannerTest.path(places), 0);
            int ticks = 0;
            while (scene.route.failed.isEmpty()) {
                scene.planner.tick();
                assertNull(scene.planner.curve());
                assertTrue(++ticks < 200, species.name());
            }
        }
    }

    @Test
    void theRecordTellsTheWorkAndTheReasons() {
        WalkPlannerTest.Species species = WalkPlannerTest.Species.BRACHIOSAURUS;
        WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
        scene.planner.recordLooks(true);
        scene.body.posts.add(new BlockPos(0, 0, -5));
        scene.planner.adopt(WalkPlannerTest.path(0, -10), 0);
        int ticks = scene.tickToCurve();
        LookRecord looks = scene.planner.looks();
        assertEquals(ticks, looks.ticks());
        assertEquals(ticks, looks.worstTicks());
        assertTrue(looks.worstIntervals() > WalkPlanner.TESTS_PER_TICK);
        assertTrue(looks.toString().contains(looks.worstIntervals() + " intervals"));
    }

    /** The many ways that meet one wall, and a small body whose run-up is longer than a tick. */
    @Test
    void aTickNeverTakesMoreThanItsIntervalTests() {
        for (WalkPlannerTest.Species species : WalkPlannerTest.Species.values()) {
            for (double pace : new double[] {species.stroll, species.run}) {
                Path[] paths = {
                    WalkPlannerTest.path(0, -10),
                    WalkPlannerTest.path(0, 6, 8, 6, 20, 6, 20, 20, 0, 20),
                    WalkPlannerTest.straight(60)
                };
                for (Path path : paths) {
                    WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, pace);
                    scene.planner.recordLooks(true);
                    // A quarter of its width, as an animal has it.
                    scene.body.interval = 0.5;
                    for (int x = -30; x < 15; x++) {
                        scene.body.posts.add(new BlockPos(x, 0, 12));
                        scene.body.posts.add(new BlockPos(-6, 0, x));
                    }
                    scene.planner.adopt(path, 0);
                    int most = 0;
                    for (int i = 0; i < 300 && !path.isDone(); i++) {
                        WalkCount.begin(null);
                        scene.planner.tick();
                        WalkCount.end(0);
                        most = Math.max(most, WalkCount.takeWork().intervals());
                    }
                    assertTrue(most > 0, species.name());
                    assertTrue(most <= WalkPlanner.TESTS_PER_TICK, species + " made " + most);
                }
            }
        }
    }

    /** The straight way through its gap is 40 blocks long, so that alone takes more than a tick. */
    @Test
    void theWayThroughAPassPointCountsToo() {
        WalkPlannerTest.Species species = WalkPlannerTest.Species.VELOCIRAPTOR;
        WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
        scene.planner.recordLooks(true);
        scene.body.interval = 0.5;
        scene.route.passPoint = new BlockPos(0, 0, 10);
        scene.route.lineYaw = 0;
        scene.route.blocksThrough = 40;
        scene.planner.adopt(WalkPlannerTest.straight(12), 0);
        int ticks = 0;
        while (scene.planner.curve() == null) {
            WalkCount.begin(null);
            scene.planner.tick();
            WalkCount.end(0);
            int tests = WalkCount.takeWork().intervals();
            assertTrue(tests <= WalkPlanner.TESTS_PER_TICK, "it made " + tests);
            assertTrue(++ticks < 10, "it found no way");
        }
        assertTrue(ticks > 1, "it did not look through the gap");
    }

    /** It takes its path up at a later place: the look for that and the next one share a tick. */
    @Test
    void theLookForAShortcutCountsToo() {
        WalkPlannerTest.Species species = WalkPlannerTest.Species.VELOCIRAPTOR;
        WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
        scene.planner.recordLooks(true);
        scene.body.interval = 0.5;
        WalkCount.begin(null);
        assertTrue(scene.planner.adopt(WalkPlannerTest.straight(60), 20));
        scene.planner.tick();
        WalkCount.end(0);
        int tests = WalkCount.takeWork().intervals();
        assertTrue(tests > WalkPlanner.TESTS_PER_TICK / 2, "it made only " + tests);
        assertTrue(tests <= WalkPlanner.TESTS_PER_TICK, "it made " + tests);
    }

    /**
     * The way through the gap at which it takes its path up is 40 blocks long. The look for it goes
     * on until that is tested. With a post in the last part of it the shortcut is refused then.
     */
    @Test
    void aShortcutThroughALongGapIsTakenWhenAllOfItIsTested() {
        WalkPlannerTest.Species species = WalkPlannerTest.Species.VELOCIRAPTOR;
        for (boolean isClosed : new boolean[] {false, true}) {
            WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
            scene.planner.recordLooks(true);
            scene.body.interval = 0.5;
            scene.route.passPoint = new BlockPos(0, 0, 10);
            scene.route.lineYaw = 0;
            scene.route.blocksThrough = 40;
            if (isClosed) {
                scene.body.posts.add(new BlockPos(0, 0, 49));
            }
            Path path = WalkPlannerTest.straight(12);
            int ticks = 0;
            boolean isTaken;
            do {
                WalkCount.begin(null);
                isTaken = scene.planner.adopt(path, 10);
                WalkCount.end(0);
                int tests = WalkCount.takeWork().intervals();
                assertTrue(tests <= WalkPlanner.TESTS_PER_TICK, "it made " + tests);
                assertTrue(++ticks < 10, "it does not end");
            } while (scene.planner.connectingPlace(path) == 10);
            assertTrue(ticks > 1, "it did not go on with its look");
            assertEquals(!isClosed, isTaken);
            assertEquals(isTaken ? 10 : 0, path.getNextNodeIndex());
        }
    }

    /** The end of the free way back before a wall is searched in half steps, in a lane. */
    @Test
    void aWayBackTakesNoMoreThanTheTestsOfATick() {
        int most = 0;
        for (int wall = -5; wall >= -20; wall--) {
            WalkPlannerTest.Species species = WalkPlannerTest.Species.TYRANNOSAURUS;
            WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
            scene.planner.recordLooks(true);
            scene.body.interval = 0.5;
            scene.body.backPace = species.stroll;
            for (int z = wall; z <= 4; z++) {
                scene.body.posts.add(new BlockPos(-2, 0, z));
                scene.body.posts.add(new BlockPos(2, 0, z));
            }
            scene.body.posts.add(new BlockPos(0, 0, wall));
            scene.body.posts.add(new BlockPos(0, 0, 4));
            scene.planner.adopt(WalkPlannerTest.path(0, 0, 0, -3, 0, -12, 0, -30), 0);
            for (int i = 0; i < 60; i++) {
                WalkCount.begin(null);
                scene.planner.tick();
                WalkCount.end(0);
                most = Math.max(most, WalkCount.takeWork().intervals());
            }
        }
        assertTrue(most > WalkPlanner.TESTS_PER_TICK / 2, "it made only " + most);
        assertTrue(most <= WalkPlanner.TESTS_PER_TICK, "it made " + most);
    }

    @Test
    void aFarGapInAWallIsNoLongLook() {
        // The goal lies behind a wall, straight ahead, and the path leads through a gap 40 blocks
        // along it. Each place behind the wall is near and closed.
        for (WalkPlannerTest.Species species : WalkPlannerTest.Species.values()) {
            WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
            for (int x = -30; x < 39; x++) {
                scene.body.posts.add(new BlockPos(x, 0, 12));
            }
            int[] places = new int[2 * 100];
            for (int i = 0; i < 100; i++) {
                places[2 * i] = i < 6 ? 0 : i < 46 ? i - 6 : i < 60 ? 40 : 99 - i;
                places[2 * i + 1] = i < 6 ? i : i < 46 ? 6 : i < 60 ? i - 40 : 19;
            }
            scene.planner.adopt(WalkPlannerTest.path(places), 0);
            int ticks = scene.tickToCurve();
            assertTrue(ticks < 40, species + " stood for " + ticks);
        }
    }

    @Test
    void aDirectPlaceThatMovesOnIsWalkedTo() {
        // To a place behind it a Brachiosaurus has a curve of more than 64 tests.
        WalkPlannerTest.Species species = WalkPlannerTest.Species.BRACHIOSAURUS;
        WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
        double z = -3.5;
        for (int i = 0; i < 1200; i++) {
            z -= i < 1000 ? 0.05 : 0;
            scene.planner.direct(0.5, 0, z, 1);
            scene.planner.tick();
        }
        assertEquals(z, scene.body.pose().z(), 10);
    }

    @Test
    void aDirectPlaceThatStopsIsNotOverrun() {
        // It runs away, slower than the animal, and stops when the animal can still brake.
        for (WalkPlannerTest.Species species : WalkPlannerTest.Species.values()) {
            Limits limits = species.limits;
            WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.run);
            double braking = species.run * species.run / (2 * limits.brake());
            double z = 10.5;
            boolean isStanding = false;
            for (int i = 0; i < 1500; i++) {
                isStanding |= z - scene.body.pose().z() < braking + 1;
                z += isStanding ? 0 : 0.75 * species.run;
                scene.planner.direct(0.5, 0, z, 1);
                scene.planner.tick();
                assertTrue(scene.body.pose().z() < z + 0.5, species + " overran it");
            }
            assertTrue(isStanding);
            // This body stands still when nothing drives it; a real one brakes to its rest.
            Pose end = scene.body.pose();
            double rest = end.z() + end.speed() * end.speed() / (2 * limits.brake());
            assertEquals(z, rest, 0.5, species.name());
        }
    }

    @Test
    void aDirectPlaceThatComesNearerAndStopsIsNotOverrun() {
        for (WalkPlannerTest.Species species : WalkPlannerTest.Species.values()) {
            WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.run);
            meetPlaceThatStops(scene, species.name());
        }
        WalkPlannerTest.Scene young = young();
        young.body.pace = 0.16;
        meetPlaceThatStops(young, "young");
    }

    /** A place comes towards the body and stops 2 blocks beyond its braking distance. */
    private static void meetPlaceThatStops(WalkPlannerTest.Scene scene, String name) {
        double brake = scene.body.limits.brake();
        double z = 40.5;
        boolean isStanding = false;
        for (int i = 0; i < 1000; i++) {
            Pose pose = scene.body.pose();
            isStanding |= z - pose.z() < pose.speed() * pose.speed() / (2 * brake) + 2;
            z -= isStanding ? 0 : 0.1;
            scene.planner.direct(0.5, 0, z, 1);
            scene.planner.tick();
        }
        assertTrue(isStanding);
        Pose end = scene.body.pose();
        assertEquals(z, end.z() + end.speed() * end.speed() / (2 * brake), 0.5, name);
    }

    @Test
    void aDirectPlaceThatMovedOnceIsNotOverrun() {
        for (WalkPlannerTest.Species species : WalkPlannerTest.Species.values()) {
            WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.run);
            for (int i = 0; i < 1000; i++) {
                scene.planner.direct(0.5, 0, i == 0 ? 10.5 : 20.5, 1);
                scene.planner.tick();
            }
            Pose end = scene.body.pose();
            double rest = end.z() + end.speed() * end.speed() / (2 * species.limits.brake());
            assertEquals(20.5, rest, 0.5, species.name());
        }
    }

    @Test
    void aNearDirectPlaceThatTremblesIsWalkedTo() {
        WalkPlannerTest.Species species = WalkPlannerTest.Species.BRACHIOSAURUS;
        WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
        for (int i = 0; i < 100; i++) {
            scene.planner.direct(i % 2 == 0 ? 0.1 : 0.9, 0, -1.5, 1);
            scene.planner.tick();
        }
        assertTrue(scene.body.pose().z() > 1, "still at " + scene.body.pose());
    }

    @Test
    void aDirectPlaceThatMovedALittleIsReached() {
        for (WalkPlannerTest.Species species : WalkPlannerTest.Species.values()) {
            WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
            walkToPlaceThatMoved(scene, species.name());
        }
        walkToPlaceThatMoved(young(), "young");
    }

    /** Returns a young Triceratops: radius 2, half a turn in 5 seconds, stroll 1.4 (design, 4). */
    private static WalkPlannerTest.Scene young() {
        WalkPlannerTest.Scene young =
                new WalkPlannerTest.Scene(WalkPlannerTest.Species.TRICERATOPS, 0.07);
        young.body.limits =
                new Limits(2, Math.PI / 100, Math.toRadians(10), 3.6 / 400, 5.0 / 400, 0.0279);
        return young;
    }

    @Test
    void aDirectPlaceIsFollowedInAnyRhythm() {
        for (int every : new int[] {1, 2, 5, 10}) {
            for (WalkPlannerTest.Species species : WalkPlannerTest.Species.values()) {
                follow(new WalkPlannerTest.Scene(species, species.stroll), every, species.name());
            }
            follow(young(), every, "young");
        }
    }

    /** Follows a place that begins 4 blocks behind the body and moves on by 0.05 in a tick. */
    private static void follow(WalkPlannerTest.Scene scene, int every, String name) {
        double z = -3.5;
        for (int i = 0; i < 1000; i++) {
            z -= i % every == 0 ? 0.05 * every : 0;
            scene.planner.direct(0.5, 0, z, 1);
            scene.planner.tick();
        }
        Pose end = scene.body.pose();
        double left = Math.hypot(end.x() - 0.5, end.z() - z);
        assertTrue(left < 15, name + ", each " + every + " ticks: " + left + " blocks behind");
    }

    private static void walkToPlaceThatMoved(WalkPlannerTest.Scene scene, String name) {
        double x = 0.5;
        for (int i = 0; i < 1500; i++) {
            x = i < 20 ? 0.5 : 1.4;
            scene.planner.direct(x, 0, 15.5, 1);
            scene.planner.tick();
        }
        Pose end = scene.body.pose();
        assertTrue(Math.hypot(end.x() - x, end.z() - 15.5) <= 0.5, name + " ends at " + end);
    }

    @Test
    void aFarDirectPlaceAtFullPaceIsFollowed() {
        for (WalkPlannerTest.Species species :
                new WalkPlannerTest.Species[] {
                    WalkPlannerTest.Species.TRICERATOPS, WalkPlannerTest.Species.BRACHIOSAURUS
                }) {
            WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.run);
            for (int i = 1; i <= 600; i++) {
                scene.planner.direct(0.5, 0, 20.5 + i * species.run, 1);
                scene.planner.tick();
            }
            double way = scene.body.pose().z() - 0.5;
            assertTrue(way > 0.8 * 600 * species.run, species + " came " + way + " blocks far");
        }
    }

    @Test
    void aLineUpComesBeforeTheNearerPlaces() {
        // From places near the gate, and from places with the gate 24 and more places ahead.
        for (WalkPlannerTest.Species species : WalkPlannerTest.Species.values()) {
            for (int start = 0; start < 60; start++) {
                int x = start % 15 * 2 - 14;
                int row = start / 15;
                lineUp(
                        species,
                        new Pose(x + 0.5, -7.5 - 3 * row, start, 0, 0),
                        WalkPlannerTest.path(
                                x, -8 - 3 * row, x, -3 * row / 2, x / 2, 4, 0, 6, 0, 8, 0, 14));
                int first = -16 - 3 * row;
                int[] places = new int[2 * (15 - first)];
                for (int i = 0; i < places.length / 2; i++) {
                    places[2 * i] = Integer.signum(x) * Math.max(0, Math.abs(x) - i);
                    places[2 * i + 1] = first + i;
                }
                lineUp(
                        species,
                        new Pose(x + 0.5, first + 0.5, start, 0, 0),
                        WalkPlannerTest.path(places));
            }
        }
    }

    /**
     * A large body faces away, and a long wall stands on the side to which it would turn. A small
     * one has room for its circle there.
     */
    @Test
    void besideAWallItComesOntoTheLineTheLongWayRound() {
        for (WalkPlannerTest.Species species :
                new WalkPlannerTest.Species[] {
                    WalkPlannerTest.Species.TYRANNOSAURUS,
                    WalkPlannerTest.Species.TRICERATOPS,
                    WalkPlannerTest.Species.BRACHIOSAURUS
                }) {
            WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
            scene.body.pose = new Pose(-0.5, 0.5, Math.PI, 0, 0);
            for (int z = -60; z <= 30; z++) {
                scene.body.posts.add(new BlockPos(3, 0, z));
            }
            scene.route.passPoint = new BlockPos(0, 0, 14);
            scene.route.lineYaw = 0;
            Path path = WalkPlannerTest.path(-1, 0, -1, 4, 0, 8, 0, 14, 0, 20);
            scene.planner.adopt(path, 0);
            scene.tickToCurve();
            assertTrue(scene.planner.isLiningUp(), species + " does not line up");
            scene.walk(path);
        }
    }

    /** Walks through a gate in a wall at z = 8, if the way onto its line is free. */
    private static void lineUp(WalkPlannerTest.Species species, Pose from, Path path) {
        WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
        scene.body.pose = from;
        for (int side = 2; side < 60; side++) {
            scene.body.posts.add(new BlockPos(-side, 0, 8));
            scene.body.posts.add(new BlockPos(side, 0, 8));
        }
        scene.route.passPoint = new BlockPos(0, 0, 8);
        scene.route.lineYaw = 0;
        scene.planner.adopt(path, 0);
        if (canLineUp(scene, species)) {
            scene.tickToCurve();
            assertTrue(scene.planner.isLiningUp(), species + " from " + from);
            scene.walk(path);
        }
    }

    private static boolean canLineUp(WalkPlannerTest.Scene scene, WalkPlannerTest.Species species) {
        Curve line =
                CurveStep.curveTo(
                        scene.body.pose, 0.5, 8.5, 0, species.stroll, 0, species.limits, false);
        return line != null
                && WalkPlannerTest.play(line, species.limits).stream()
                        .noneMatch(pose -> scene.body.overlaps(pose, 0.2));
    }

    /** Once in each pause: from a nearer pose there may be a way. */
    @Test
    void aWayOnThatIsClosedIsLookedForOnce() {
        WalkPlannerTest.Species species = WalkPlannerTest.Species.TYRANNOSAURUS;
        WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
        for (int z = 0; z <= 24; z++) {
            scene.body.posts.add(new BlockPos(-3, 0, z));
            scene.body.posts.add(new BlockPos(3, 0, z));
        }
        for (int x = -2; x <= 2; x++) {
            scene.body.posts.add(new BlockPos(x, 0, 24));
        }
        scene.planner.adopt(WalkPlannerTest.path(0, 20, 20, 20), 0);
        scene.tickToCurve();
        int lookTicks = 0;
        int lastLook = -WalkPlanner.CLOSED_TICKS;
        int looks = 0;
        for (int ticks = 0; scene.planner.curve() != null; ticks++) {
            int before = scene.body.tests;
            scene.planner.tick();
            // Some 11 tests are for the braking distance. A look for a sooner way takes one tick.
            boolean isLooking = scene.body.tests - before > 30;
            lookTicks = isLooking ? lookTicks + 1 : 0;
            if (lookTicks >= 2) {
                int pause = ticks - lastLook;
                // In some ticks of a look it only plays curves.
                boolean isSameLook = pause < WalkPlanner.CLOSED_TICKS / 2;
                assertTrue(isSameLook || pause >= WalkPlanner.CLOSED_TICKS - 1, "after " + pause);
                looks += isSameLook ? 0 : 1;
                lastLook = ticks;
            }
        }
        assertEquals(20.5, scene.body.pose.z(), 0.5);
        assertTrue(looks > 0);
    }

    @Test
    void aLastPlaceAtAnotherHeightFailsItsCorner() {
        for (WalkPlannerTest.Species species : WalkPlannerTest.Species.values()) {
            WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.stroll);
            scene.route.atAnotherHeight = new BlockPos(0, 0, 12);
            scene.planner.adopt(WalkPlannerTest.straight(12), 0);
            for (int ticks = 0; scene.route.failed.isEmpty(); ticks++) {
                assertTrue(ticks < 300, () -> species + " at " + scene.body.pose);
                scene.planner.tick();
            }
            assertEquals(new BlockPos(0, 0, 12), scene.route.failed.getFirst().to());
        }
    }

    /** The path goes on over a jump, and only the jump leads the body on. */
    @Test
    void atATakeOffTheWalkEndsUntilTheJump() {
        for (WalkPlannerTest.Species species : WalkPlannerTest.Species.values()) {
            WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, species.run);
            scene.route.takeOff = new BlockPos(0, 0, 12);
            Path path = WalkPlannerTest.straight(30);
            scene.planner.adopt(path, 0);
            for (int ticks = 0; ticks < 1000; ticks++) {
                scene.planner.tick();
                assertTrue(path.getNextNodeIndex() <= 12, () -> species + " at " + path);
            }
            assertEquals(12, path.getNextNodeIndex(), species + "");
            assertEquals(12.5, scene.body.pose.z(), 0.5, species + "");

            scene.route.takeOff = null;
            scene.planner.passJump(path);
            assertEquals(13, path.getNextNodeIndex());
            scene.walk(path);
        }
    }

    /**
     * The order is far faster than the pace of a calm half turn on the smallest circle. Between two
     * walls that leave just that circle the body turns at that pace, not at its slowest.
     */
    @Test
    void oneOfTheSpeedsIsTheFastestOnTheSmallestCircle() {
        WalkPlannerTest.Species species = WalkPlannerTest.Species.VELOCIRAPTOR;
        WalkPlannerTest.Scene scene = new WalkPlannerTest.Scene(species, 1.5 * species.run);
        // The half turn needs 4 blocks, and the body with its room 2.4 more.
        for (int z = -8; z <= 8; z++) {
            scene.body.posts.add(new BlockPos(-2, 0, z));
            scene.body.posts.add(new BlockPos(6, 0, z));
        }
        scene.planner.adopt(WalkPlannerTest.path(4, -6), 0);
        scene.tickToCurve();
        double onCircle = species.limits.calmRate() * species.limits.radius();
        assertEquals(onCircle, scene.planner.curve().wantedSpeed(), 1.0E-9);
    }

    /**
     * A push on its way back leaves the body less room beside its trunk than that way was found
     * with. It is tested again with no room, and it stays the same way: it ends in a stand, whether
     * the goal stands, runs off behind the tail, comes to it or runs past it.
     */
    @Test
    void aWayBackInDoubtEndsInAStandWhateverItsGoalDoes() {
        double[][] goalSpeeds = {{0, 0}, {0, -0.2}, {0, 0.2}, {0.2, 0}};
        for (double goalZ : new double[] {-9.5, 12.5}) {
            for (double[] goalSpeed : goalSpeeds) {
                CurveLook look = lookAtAWayBack(goalZ, goalSpeed, null, null);
                String goal = goalZ + " with " + Arrays.toString(goalSpeed);
                assertTrue(look.hasFound(), goal);
                assertEquals(0, look.margin(), goal);
                assertEquals(WAY_BACK, look.found(), goal);
                assertEquals(0, look.found().arriveSpeed(), goal);
                // It still goes backward there, and the last two ticks of its braking end that.
                double speed = CurveStep.endOf(look.found(), GALLIMIMUS.limits).speed();
                assertTrue(speed <= 0 && speed >= -2 * GALLIMIMUS.limits.brake(), goal);
            }
        }
    }

    /** With no room round the trunk both the way back and the turn behind it are tested. */
    @Test
    void aWayBackInDoubtIsTestedUpToTheEndOfItsExit() {
        double[] goalSpeed = {0, 0.2};
        Curve exit = exit();
        assertEquals(exit, lookAtAWayBack(12.5, goalSpeed, exit, null).found());

        BlockPos onTheWayBack = new BlockPos(0, 0, -5);
        BlockPos onTheExit = new BlockPos(-9, 0, 3);
        assertFalse(lookAtAWayBack(12.5, goalSpeed, exit, onTheWayBack).hasFound());
        assertFalse(lookAtAWayBack(12.5, goalSpeed, exit, onTheExit).hasFound());
    }

    /**
     * The way back itself has its room, and a post takes that beside the turn behind it. The look
     * begins again at the start of the way back: it is free with no room, and so is the turn.
     */
    @Test
    void aWayBackInDoubtIsKeptWhenOnlyItsExitLostItsRoom() {
        WalkPlannerTest.FakeBody body = new WalkPlannerTest.Scene(GALLIMIMUS, 0.1).body;
        body.posts.add(new BlockPos(-5, 0, -3));
        // Before the body, so the same turn is closed from where the way back begins.
        body.posts.add(new BlockPos(0, 0, 3));
        Curve exit = exit();
        assertTrue(isFree(body, WAY_BACK, CurveLook.ROOM));
        assertFalse(isFree(body, exit, CurveLook.ROOM));
        assertTrue(isFree(body, exit, 0));

        CurveLook look = newLook(body);
        testWayBack(look, body, 12.5, new double[] {0, 0.2}, exit);
        assertTrue(look.hasFound());
        assertEquals(0, look.margin());
        assertEquals(exit, look.found());
    }

    /** An ordinary look with the same planner knows nothing of the way back before it. */
    @Test
    void aLookAfterAWayBackInDoubtFindsItsOwnWay() {
        WalkPlannerTest.FakeBody body = new WalkPlannerTest.Scene(GALLIMIMUS, 0.1).body;
        body.posts.add(new BlockPos(2, 0, -2));
        // Straight on it has no room either, so this look comes to its second pass too.
        body.posts.add(new BlockPos(2, 0, 4));
        CurveLook look = newLook(body);
        testWayBack(look, body, 12.5, new double[] {0, 0}, exit());
        assertTrue(look.hasFound());

        DirectPlace goal = new DirectPlace(WAY_BACK.from().x(), 7.5, 1, 0, 0);
        CurveLook.Walk walk = new CurveLook.Walk(0.1, false, body.limits);
        look.begin(goal, 0, 0, WAY_BACK.from(), walk, null, false);
        finish(look);
        assertTrue(look.hasFound());
        assertEquals(0, look.margin());
        assertEquals(7.5, look.found().placeZ());
        assertTrue(look.found().wantedSpeed() > 0);
    }

    /** Returns the turn behind {@link #WAY_BACK}. */
    private static Curve exit() {
        Pose end = CurveStep.endOf(WAY_BACK, GALLIMIMUS.limits);
        return new Curve(end, -9, 4, Double.NaN, 0.1, 0, 1, false);
    }

    private static boolean isFree(WalkPlannerTest.FakeBody body, Curve curve, double margin) {
        return WalkPlannerTest.play(curve, body.limits).stream()
                .noneMatch(pose -> body.overlaps(pose, margin));
    }

    /**
     * Tests {@link #WAY_BACK} again, past a post that it clears by a hundredth of a block.
     *
     * @param then the curve behind it; null for none
     * @param closed a block in the way; null for none
     */
    private static CurveLook lookAtAWayBack(
            double goalZ, double[] goalSpeed, @Nullable Curve then, @Nullable BlockPos closed) {
        WalkPlannerTest.FakeBody body = new WalkPlannerTest.Scene(GALLIMIMUS, 0.1).body;
        body.posts.add(new BlockPos(2, 0, -2));
        if (closed != null) {
            body.posts.add(closed);
        }
        CurveLook look = newLook(body);
        testWayBack(look, body, goalZ, goalSpeed, then);
        return look;
    }

    private static CurveLook newLook(WalkPlannerTest.FakeBody body) {
        return new CurveLook(body, WalkPlanner.TESTS_PER_TICK, WalkPlanner.PLAYS_PER_TICK);
    }

    private static void testWayBack(
            CurveLook look,
            WalkPlannerTest.FakeBody body,
            double goalZ,
            double[] goalSpeed,
            @Nullable Curve then) {
        Pose pose = WAY_BACK.from();
        DirectPlace goal = new DirectPlace(pose.x(), goalZ, 1, goalSpeed[0], goalSpeed[1]);
        CurveLook.Walk walk = new CurveLook.Walk(0.1, false, body.limits);
        look.beginWith(goal, WAY_BACK, then, CurveLook.ROOM, pose, walk);
        finish(look);
    }

    /** Gives a look its ticks until it is through. */
    private static void finish(CurveLook look) {
        for (int tick = 0; look.isRunning(); tick++) {
            assertTrue(tick < 100, "it does not end");
            look.startTick();
            look.goOn();
        }
    }
}
