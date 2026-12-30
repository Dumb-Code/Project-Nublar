package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveLook.Walk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.WalkPlannerTest.Scene;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.WalkPlannerTest.Species;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Path;
import org.junit.jupiter.api.Test;

/** What a look chooses among short ways, slow ways and ways back, on the fakes of the planner. */
class LookChoiceTest {
    /** A dinosaur that stands longer is stuck for a player, in ticks (the scenes in the game). */
    private static final int STALL_TICKS = 25;

    private static final double HALF_WIDTH = 0.8;
    private static final double BACK_PACE = 0.12;

    /** The corners of the path that winds round in the hall, as x and z. */
    private static final int[][] HALL_CORNERS = {{0, 5}, {5, 5}, {5, -5}, {-5, -5}, {-5, 10}};

    /** A square corner after 20 blocks. */
    private static final int[][] CORNER = {{0, 20}, {16, 20}};

    /** Longer than a walk through the gap takes, in ticks. */
    private static final int WALK_TICKS = 900;

    /**
     * What a body did on its way.
     *
     * @param isThere whether it came to the end of its path
     * @param ticks the time that it took
     * @param firstStand how long it stood before it set off, in ticks
     * @param longestStand how long it stood at most, in ticks
     * @param waysBack how often it began to go backward
     */
    private record Walked(
            boolean isThere, int ticks, int firstStand, int longestStand, int waysBack) {}

    /** The first ways back that it finds lead into the corner beside the gap. */
    @Test
    void itTakesTheWayBackFromWhichTheWayGoesOn() {
        Walked walked = walkThroughAGap(Species.BRACHIOSAURUS, 0, -6, 4, 6);
        assertTrue(walked.isThere(), walked.toString());
        assertEquals(1, walked.waysBack());
    }

    /** All the exits of its ways back take 59 ticks to look at. */
    @Test
    void itGoesBackwardWhileItStillChooses() {
        Walked walked = walkThroughAGap(Species.TRICERATOPS, 135, 2, 4, 9);
        assertTrue(walked.isThere(), walked.toString());
        assertEquals(1, walked.waysBack());
        assertTrue(walked.longestStand() <= STALL_TICKS, walked.toString());
    }

    /**
     * Something pushes it aside on its way out, after it has come nearer to its goal: its order has
     * a new try, but not for a second way back out of the same turn.
     */
    @Test
    void forTheSameTurnItGoesBackwardOnce() {
        Scene scene = beforeAGap(Species.TYRANNOSAURUS, 0, -6, 4, 6);
        Path path = pathThrough(-6, 4);
        scene.planner.adopt(path, 0);
        boolean wentBack = false;
        for (int tick = 0; tick < WALK_TICKS && path.getNextNodeIndex() < 3; tick++) {
            scene.planner.tick();
            wentBack |= scene.body.pose.speed() < 0;
        }
        assertTrue(wentBack, "it did not go backward");
        scene.progress.noteWayLeft(20, 0, 1);
        scene.progress.noteWayLeft(10, 10, 2);
        Pose now = scene.body.pose;
        scene.body.pose = new Pose(now.x() + 0.5, now.z(), now.yaw(), 0, 0);
        assertEquals(0, walk(scene, path).waysBack());
    }

    /** Each way forward ends before the same corner. With them all it takes 436 ticks. */
    @Test
    void behindARefusedWayForwardItGoesBackAtOnce() {
        Walked walked = walkThroughAGap(Species.BRACHIOSAURUS, 45, -2, 4, 6);
        assertTrue(walked.isThere(), walked.toString());
        assertTrue(walked.ticks() < 350, walked.toString());
    }

    /** The path winds round in a hall, and no way leads far on: it would look for 78 ticks. */
    @Test
    void withAShortWayInHandItSetsOffAfterThreeSeconds() {
        Walked walked = walk(inAHall(), pathAlong(HALL_CORNERS));
        assertTrue(walked.firstStand() <= 61, walked.toString());
    }

    private static Scene inAHall() {
        Species species = Species.BRACHIOSAURUS;
        Scene scene = new Scene(species, species.stroll);
        scene.body.setBody(HALF_WIDTH, BACK_PACE);
        scene.body.interval = HALF_WIDTH / 2;
        scene.body.pose = new Pose(0.5, 0.5, Math.toRadians(225), 0, 0);
        for (int along = -9; along <= 14; along++) {
            scene.body.posts.add(new BlockPos(-9, 0, along));
            scene.body.posts.add(new BlockPos(9, 0, along));
            scene.body.posts.add(new BlockPos(Math.min(along, 9), 0, -9));
            scene.body.posts.add(new BlockPos(Math.min(along, 9), 0, 14));
        }
        return scene;
    }

    /**
     * The goal lies half a block beside it, just inside the circle at its pace. On a slower curve
     * it would go round for 1100 ticks; a few steps straight on make room for the faster one.
     */
    @Test
    void aGoalRightBesideItIsReachedAtItsPace() {
        Species species = Species.BRACHIOSAURUS;
        Scene scene = new Scene(species, species.stroll);
        scene.body.setBody(HALF_WIDTH, BACK_PACE);
        scene.body.interval = HALF_WIDTH / 2;
        scene.body.pose = new Pose(1.049, 0.523, Math.toRadians(212.2), 0, 0);
        Walked walked = walk(scene, WalkPlannerTest.path(0, 0));
        assertTrue(walked.isThere(), walked.toString());
        assertTrue(walked.ticks() < 600, walked.toString());
        assertEquals(0, walked.waysBack());
    }

    /**
     * A gate behind a pass point is shut, and the corner before it fails. Then the gate opens: the
     * next order goes through it at once, and so does the present one.
     */
    @Test
    void anOpenedCornerIsNoFailedOneAnyMore() {
        for (Species species : Species.values()) {
            for (boolean isNewOrder : new boolean[] {false, true}) {
                String what = species + (isNewOrder ? " with a new order" : " with the same order");
                Scene scene = beforeAGate(species);
                BlockPos gate = new BlockPos(0, 0, 15);
                scene.body.posts.add(gate);
                assertFalse(walk(scene, WalkPlannerTest.straight(24)).isThere(), what);

                scene.body.posts.remove(gate);
                if (isNewOrder) {
                    scene.progress.end(Answer.NO_WAY);
                    scene.progress.begin("other target", null, new BlockPos(50, 0, 50), 10);
                } else {
                    scene.progress.close(scene.route.failed.getFirst());
                    scene.progress.noteChange(new BlockPos(0, 1, 0));
                }
                scene.route.failed.clear();
                scene.planner.stop();
                scene.body.pose = new Pose(0.5, 0.5, 0, 0, 0);
                Walked walked = walk(scene, WalkPlannerTest.straight(24));
                assertTrue(walked.isThere(), what + ": " + walked);
                assertEquals(0, walked.waysBack(), what);
            }
        }
    }

    /** Ten orders end in the hall while it still looks. The next one has its whole time too. */
    @Test
    void eachWalkHasItsWholeTimeToChoose() {
        for (boolean isStopped : new boolean[] {false, true}) {
            Scene scene = inAHall();
            for (int i = 0; i < 10; i++) {
                Path path = pathAlong(HALL_CORNERS);
                scene.planner.adopt(path, 0);
                for (int tick = 0; tick < 8; tick++) {
                    scene.planner.tick();
                }
                if (isStopped) {
                    scene.planner.stop();
                } else {
                    path.setNextNodeIndex(path.getNodeCount());
                    scene.planner.tick();
                }
            }
            Walked walked = walk(scene, pathAlong(HALL_CORNERS));
            assertTrue(walked.firstStand() >= 60, walked.toString());
        }
    }

    /** One way forward whose first steps are not free says nothing about the others. */
    @Test
    void behindAWayThatItCannotSetOffOnItStillGoesForward() {
        Scene scene = new Scene(Species.GALLIMIMUS, Species.GALLIMIMUS.stroll);
        CurveLook look = new CurveLook(scene.body, 64, 1500);
        scene.body.setBody(HALF_WIDTH, BACK_PACE);
        Walk walk = new Walk(Species.GALLIMIMUS.stroll, false, scene.body.limits());
        look.setMayGoBack(true);
        look.begin(new DirectPlace(6, 12, 1, 0, 0), 0, 0, scene.body.pose, walk, null, true);
        for (int way = 0; way < 2; way++) {
            while (look.isRunning()) {
                look.startTick();
                look.goOn();
            }
            assertTrue(look.hasFound() && !look.goesBack(), "way " + way);
            look.refuseFound();
        }
    }

    /**
     * The curves from all of its ways back share their bends, and the look has two passes: with
     * room round the body and with none. A few intervals lose their place to newer ones. With
     * nothing kept 223 are tested again, and 171 when the second pass begins anew.
     */
    @Test
    void aFreeIntervalIsHardlyEverTestedAgainInItsLook() {
        Scene scene = beforeAGap(Species.TYRANNOSAURUS, 0, -6, 4, 6);
        scene.body.freeIntervals = new HashSet<>();
        scene.planner.adopt(pathThrough(-6, 4), 0);
        for (int tick = 0; tick < STALL_TICKS && scene.body.pose.speed() == 0; tick++) {
            scene.planner.tick();
        }
        assertTrue(scene.body.tests > 1000, "only " + scene.body.tests);
        assertTrue(
                scene.body.repeats < scene.body.tests / 15,
                scene.body.repeats + " of " + scene.body.tests);
    }

    /**
     * Three times something is near while it sets off. Each time it takes another way forward, and
     * it does not go backward for that.
     */
    @Test
    void afterRefusedFirstStepsItStillGoesForward() {
        Scene scene = beforeAGap(Species.GALLIMIMUS, 180, 2, 4, 8);
        scene.body.closedFirstSteps = 3;
        Walked walked = walk(scene, pathThrough(2, 4));
        assertTrue(walked.isThere(), walked.toString());
        assertEquals(0, walked.waysBack());
        assertEquals(0, scene.body.closedFirstSteps);
    }

    /**
     * A lane 2 blocks wide turns by a square corner, and the path leads along its inner side. From
     * there no circle of the animal gets round. It swings out to the other side and cuts through,
     * and it keeps its pace on the way there.
     */
    @Test
    void aRunningBodySwingsWideBeforeATightCorner() {
        Path path = pathAlong(CORNER);
        Scene scene = inALane(path, 1, Species.GALLIMIMUS.run);
        Approach approach = walkToTheCorner(scene, path);
        assertTrue(approach.isWide(), approach.toString());
        assertTrue(approach.leastSpeed() > 0.99 * Species.GALLIMIMUS.run, approach.toString());
        Walked walked = walkOn(scene, path);
        assertTrue(walked.isThere(), walked + " at " + scene.body.pose);
        assertEquals(0, walked.waysBack());
        assertEquals(0, walked.longestStand());
    }

    /** With open ground on the other side of its path it has room for a turn of its own. */
    @Test
    void onOpenGroundItDoesNotSwing() {
        Path path = pathAlong(CORNER);
        Scene scene = inALane(path, 1, Species.GALLIMIMUS.run);
        scene.body.posts.removeIf(post -> post.getX() < 0 || post.getZ() > 20);
        Approach approach = walkToTheCorner(scene, path);
        assertFalse(approach.isWide(), approach.toString());
        assertTrue(walkOn(scene, path).isThere(), "at " + scene.body.pose);
    }

    /** Only a running animal swings wide (the lead, for W10). */
    @Test
    void atAStrollItDoesNotSwing() {
        Path path = pathAlong(CORNER);
        Scene scene = inALane(path, 1, Species.GALLIMIMUS.stroll);
        Approach approach = walkToTheCorner(scene, path);
        assertFalse(approach.isWide(), approach.toString());
    }

    /** Beside a path that climbs the body can come to a step. */
    @Test
    void onASlopeItDoesNotSwing() {
        Path path = pathAlong(CORNER);
        Scene scene = inALane(path, 1, Species.GALLIMIMUS.run);
        scene.route.isLevel = false;
        Approach approach = walkToTheCorner(scene, path);
        assertFalse(approach.isWide(), approach.toString());
    }

    /** The corner of a new path is another one, also when it is as many places away. */
    @Test
    void onANewPathItSwingsAgain() {
        Path path = pathAlong(CORNER);
        Scene scene = inALane(path, 1, Species.GALLIMIMUS.run);
        Pose start = scene.body.pose;
        Walked first = walk(scene, path);
        assertTrue(first.isThere(), first.toString());
        scene.body.pose = start;
        assertEquals(first, walk(scene, pathAlong(CORNER)));
    }

    /**
     * The lane turns back by two corners. It swings for the second one only when it is round the
     * first, whether the path leads along the inner side of the lane or along the outer one.
     */
    @Test
    void ofTwoTightCornersItSwingsForOneAfterTheOther() {
        for (int side = -1; side <= 1; side += 2) {
            Path path = pathAlong(new int[][] {{0, 12}, {12, 12}, {12, 2}});
            Scene scene = inALane(path, side, Species.GALLIMIMUS.run);
            Walked walked = walk(scene, path);
            assertTrue(walked.isThere(), walked + " at " + scene.body.pose);
            assertEquals(0, walked.waysBack());
            assertTrue(walked.longestStand() <= walked.firstStand(), walked.toString());
        }
    }

    private static Walked walkThroughAGap(Species species, int yaw, int gap, int wall, int behind) {
        return walk(beforeAGap(species, yaw, gap, wall, behind), pathThrough(gap, wall));
    }

    /**
     * Returns an adult before a gap 3 wide in a wall, with another wall behind it.
     *
     * @param yaw where it looks at the start, in degrees; 0 looks to the wall
     * @param gap how far beside it the middle of the gap is, in blocks
     * @param wall how far before it the wall is, in blocks
     * @param behind how far behind it the other wall is, in blocks
     */
    private static Scene beforeAGap(Species species, int yaw, int gap, int wall, int behind) {
        Scene scene = new Scene(species, species.stroll);
        scene.body.setBody(HALF_WIDTH, BACK_PACE);
        scene.body.interval = HALF_WIDTH / 2;
        scene.body.pose = new Pose(0.5, 0.5, Math.toRadians(yaw), 0, 0);
        for (int x = -16; x <= 16; x++) {
            if (Math.abs(x - gap) > 1) {
                scene.body.posts.add(new BlockPos(x, 0, wall));
            }
            scene.body.posts.add(new BlockPos(x, 0, -behind));
        }
        return scene;
    }

    /** Returns an adult 15 blocks before a gate in a wall, with a pass point 3 blocks before it. */
    private static Scene beforeAGate(Species species) {
        Scene scene = new Scene(species, species.stroll);
        scene.body.setBody(HALF_WIDTH, 0);
        scene.body.interval = HALF_WIDTH / 2;
        scene.route.passPoint = new BlockPos(0, 0, 12);
        scene.route.lineYaw = 0;
        for (int x = -12; x <= 12; x++) {
            if (Math.abs(x) > 1) {
                scene.body.posts.add(new BlockPos(x, 0, 15));
            }
        }
        return scene;
    }

    /** One step per place: slanting to the row two blocks before the gap, and straight on. */
    private static Path pathThrough(int gap, int wall) {
        int before = Math.max(wall - 2, Math.abs(gap));
        int[] places = new int[2 * (before + 17)];
        for (int i = 0; i < places.length / 2; i++) {
            places[2 * i] = Integer.signum(gap) * Math.min(i, Math.abs(gap));
            places[2 * i + 1] = Math.min(i, wall - 2) + Math.max(0, i - before);
        }
        return WalkPlannerTest.path(places);
    }

    /** Returns a path through places on straight lines, one place in each block. */
    private static Path pathAlong(int[]... corners) {
        List<Integer> places = new ArrayList<>(List.of(0, 0));
        int x = 0;
        int z = 0;
        for (int[] corner : corners) {
            while (x != corner[0] || z != corner[1]) {
                x += Integer.signum(corner[0] - x);
                z += Integer.signum(corner[1] - z);
                places.add(x);
                places.add(z);
            }
        }
        return WalkPlannerTest.path(places.stream().mapToInt(place -> place).toArray());
    }

    /**
     * Returns an animal at the start of a lane 2 blocks wide.
     *
     * @param path the path that leads through the lane
     * @param side on which side of the lane the path begins: 1 or -1, for greater or smaller x
     * @param pace how fast the animal goes, in blocks per tick
     */
    private static Scene inALane(Path path, int side, double pace) {
        Scene scene = new Scene(Species.GALLIMIMUS, pace);
        scene.body.setBody(HALF_WIDTH / 2, BACK_PACE);
        scene.body.interval = HALF_WIDTH / 4;
        Set<BlockPos> lane = new HashSet<>();
        for (int i = 0; i < path.getNodeCount(); i++) {
            BlockPos place = path.getNodePos(i);
            lane.addAll(List.of(place, place.west(side), place.south(), place.south().west(side)));
        }
        Set<BlockPos> walls = new LinkedHashSet<>();
        for (BlockPos place : lane) {
            for (int beside = 0; beside < 9; beside++) {
                walls.add(place.offset(beside / 3 - 1, 0, beside % 3 - 1));
            }
        }
        walls.removeAll(lane);
        scene.body.posts.addAll(walls);
        return scene;
    }

    /**
     * How a body came to the tight corner.
     *
     * @param leastX its place farthest to the outer side of the lane; the path is at 0.5
     * @param leastSpeed its lowest speed behind the first half of the way, in blocks per tick
     */
    private record Approach(double leastX, double leastSpeed) {
        private boolean isWide() {
            return this.leastX < 0;
        }
    }

    /** Lets an animal walk to where one that does not swing begins its turn. */
    private static Approach walkToTheCorner(Scene scene, Path path) {
        scene.planner.adopt(path, 0);
        double leastX = scene.body.pose.x();
        double leastSpeed = Double.POSITIVE_INFINITY;
        for (int tick = 0; tick < WALK_TICKS && scene.body.pose.z() < 16; tick++) {
            scene.planner.tick();
            Pose pose = scene.body.pose;
            leastX = Math.min(leastX, pose.x());
            leastSpeed = pose.z() < 8 ? leastSpeed : Math.min(leastSpeed, pose.speed());
        }
        return new Approach(leastX, leastSpeed);
    }

    private static Walked walk(Scene scene, Path path) {
        scene.planner.adopt(path, 0);
        return walkOn(scene, path);
    }

    /** Lets an animal walk to the end of the path that it has. */
    private static Walked walkOn(Scene scene, Path path) {
        int ticks = 0;
        int stand = 0;
        int firstStand = -1;
        int longestStand = 0;
        int waysBack = 0;
        double last = 0;
        while (!path.isDone() && scene.route.failed.isEmpty() && ticks < WALK_TICKS) {
            scene.planner.tick();
            ticks++;
            double speed = scene.body.pose.speed();
            firstStand = speed != 0 && firstStand < 0 ? stand : firstStand;
            stand = speed == 0 ? stand + 1 : 0;
            longestStand = Math.max(longestStand, stand);
            waysBack += speed < 0 && last >= 0 ? 1 : 0;
            last = speed;
        }
        return new Walked(path.isDone(), ticks, firstStand, longestStand, waysBack);
    }
}
