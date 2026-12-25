package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * An adult Tyrannosaurus: it walks 0.11 and runs 0.325 blocks per tick, turns 10 degrees per tick
 * at its walk, and has a circle of 5 blocks at its run. It brakes in 13 ticks.
 */
class BendBrakeTest {
    private static final double WALK = 0.11;
    private static final double RUN = 0.325;
    private static final double TOP_RATE = 10;
    private static final double RADIUS_AT_RUN = 5;
    private static final int ACCELERATION_TICKS = 20;
    private static final int BRAKING_TICKS = 13;

    /** From the run to rest: 0.325 x 13 / 2. */
    private static final double BRAKING_BLOCKS = 2.1125;

    /** The slowest walk of each animal. */
    private static final double WALK_FLOOR = 0.0279;

    /** Half the width of an adult Tyrannosaurus: vanilla calls a path node reached from there. */
    private static final double NODE_REACH = 0.78;

    private static final double INFINITE = Double.POSITIVE_INFINITY;

    private static final DoubleUnaryOperator RADIUS = BendBrakeTest::radiusAtSpeed;

    /**
     * 57.3 x speed / rate, with a rate that falls in a line from 10 at the walk to 3.72 at the run.
     */
    private static double radiusAtSpeed(double speed) {
        double share = Math.clamp((speed - WALK) / (RUN - WALK), 0.0, 1.0);
        return speed / Math.toRadians(TOP_RATE - share * (TOP_RATE - 3.7242));
    }

    // The next place.

    /**
     * A place beside the body at 2 blocks, that counts from 0.5 on: (4 - 0.25) / (2 x 1.5) = 1.25
     * blocks, and not 1. One 0.71 blocks beside the way counts from 0.78 on, so it asks for
     * nothing.
     */
    @Test
    void aPlaceThatCountsFromSomeWayOffAllowsAWiderCircle() {
        double speed = BendBrake.speedToPlace(90, 2, 0.5, RADIUS, WALK, RUN);
        assertEquals(1.25, radiusAtSpeed(speed), 0.001);
        assertEquals(1, radiusAtSpeed(toPlace(90, 2)), 0.001);
        assertEquals(INFINITE, BendBrake.speedToPlace(45, 1, NODE_REACH, RADIUS, WALK, RUN));
    }

    @Test
    void aStraightOrWideTurnKeepsTheSpeed() {
        assertEquals(INFINITE, toPlace(0, 1));
        assertEquals(INFINITE, toPlace(10, 2));
        assertEquals(INFINITE, toPlace(90, 10.1));
        assertTrue(toPlace(90, 9.9) < RUN);
        assertEquals(INFINITE, limit(line(0, 0, 12, 0), 1));
        // The slant way over the block grid: a step east, then one south-east, again and again.
        assertEquals(INFINITE, limit(stairs(6), 1));
    }

    /**
     * A place 1 block to the side lies on a circle with the radius 0.5. That is inside the circle
     * of the walk, which is 0.6303: the speed is 0.11 x 0.5 / 0.6303 = 0.0873 blocks per tick.
     */
    @Test
    void aPlaceInsideTheTurningCircleSlowsTheAnimal() {
        assertEquals(0.0873, toPlace(90, 1), 0.0001);
        assertEquals(0.0873, toPlace(-90, 1), 0.0001);
        assertEquals(0.0873, toPlace(180, 1), 0.0001);
        // Between the walk and the run: 3 blocks to the side ask for the radius 1.5. At 0.1922
        // blocks per tick the rate
        // is 10 - 6.2758 x 0.0822 / 0.215 = 7.6 degrees, and 57.296 x 0.1922 / 7.6 = 1.449; at
        // 0.196 it is 1.5.
        assertEquals(0.196, toPlace(90, 3), 0.001);
    }

    @Test
    void theBrakeNeverStopsAnAnimalNorSpeedsItUp() {
        assertEquals(WALK_FLOOR, toPlace(180, 0.01), 0.0001);
        assertEquals(WALK_FLOOR, limit(line(0, 0, 1, 0), 1), 0.0001, "at the goal");
        assertEquals(WALK_FLOOR, limit(line(0, 0, 4, 0, 0, 0), 4), 0.0001, "a way straight back");
        // It gives a limit only, and none is above what the animal wants when there is nothing
        // ahead.
        assertEquals(INFINITE, limit(line(0, 0, 3, 0), 0), "the goal is 3 blocks away");
    }

    @Test
    void aBodyAtThePlaceKeepsTheModifier() {
        assertEquals(INFINITE, toPlace(0, 0));
        assertEquals(INFINITE, toPlace(180, 0));
    }

    /**
     * Half the speed for the braking ticks, and one tick at the speed: 0.3097 x 13 / 2 + 0.3097 =
     * 2.323, and 0.375 x 4 / 2 + 0.375 = 1.125 for a Velociraptor.
     */
    @Test
    void aFasterBodyRollsFarther() {
        assertEquals(2.323, BendBrake.rollBlocks(0.3097, 13), 0.001);
        assertEquals(2.813, BendBrake.rollBlocks(0.375, 13), 0.001);
        assertEquals(1.125, BendBrake.rollBlocks(0.375, 4), 0.001);
        assertEquals(0, BendBrake.rollBlocks(0, 13));
    }

    /**
     * A real body never goes on farther than that: its speed follows the step with vanilla's
     * friction.
     */
    @Test
    void aBodyThatBeginsToBrakeRestsWithinItsRoll() {
        for (int brakingTicks : new int[] {4, 5, 13, 20}) {
            SpeedStep step = new SpeedStep();
            step.stoppedByGuard(RUN);
            double move = RUN;
            double way = 0;
            for (int tick = 0; tick < 60; tick++) {
                move = 0.546 * move + 0.454 * step.next(0, 30, brakingTicks);
                way += move;
            }
            double roll = BendBrake.rollBlocks(RUN, brakingTicks);
            assertTrue(way <= roll, brakingTicks + " ticks: " + way + " of " + roll);
            assertTrue(way > 0.85 * roll, brakingTicks + " ticks: " + way + " of " + roll);
        }
    }

    // The bends of the path.

    /**
     * A bend of 90 degrees allows the radius 0.5 / (1 / cos 45 - 1) = 1.207, so 0.172 blocks per
     * tick: at the bend the animal is much nearer to its walk of 0.11 than to its run of 0.325. A
     * running animal 2 blocks before the bend comes down to that speed in time.
     */
    @Test
    void aRightAngleBendTwoBlocksAheadSlowsARunningTyrannosaurusToNearItsWalk() {
        Path path = line(0, 0, 8, 0, 8, 8);
        path.setNextNodeIndex(8);
        assertEquals(0.172, limitAt(path, 8), 0.001, "at the bend");
        assertEquals(0.265, limitAt(path, 7), 0.001, "a block before it");

        SpeedStep step = new SpeedStep();
        step.stoppedByGuard(RUN);
        double x = 6;
        double move = RUN;
        while (x < 8) {
            // Friction alone carries the body on by 0.546 / 0.454 of its last move.
            double wanted = Math.min(RUN, limitAt(path, x + move * 0.546 / 0.454));
            move = 0.546 * move + 0.454 * step.next(wanted, ACCELERATION_TICKS, BRAKING_TICKS);
            x += move;
        }
        assertTrue(move < 0.2, "it comes to the bend at " + move);
        assertTrue(move > WALK, "it does not stop there: " + move);
    }

    /** A path takes a corner in two halves of 45 degrees: 0.5 / (1 / cos 31.7 - 1) = 2.849. */
    @Test
    void aCornerInTwoHalvesSlowsTheAnimalToo() {
        Path path = line(0, 0, 8, 0, 9, 1, 9, 8);
        path.setNextNodeIndex(8);
        double atCorner = limitAt(path, 8);
        assertEquals(2.849, radiusAtSpeed(atCorner), 0.01);
        assertTrue(atCorner < RUN);
        // One half alone allows 6.07 blocks, more than the circle of the run.
        Path half = line(0, 0, 8, 0, 14, 6);
        half.setNextNodeIndex(8);
        assertEquals(INFINITE, limitAt(half, 8));
    }

    /** A bend behind the body no longer counts, and one that is too far away does not count yet. */
    @Test
    void onlyABendWithinTheBrakingDistanceCounts() {
        Path path = line(0, 0, 8, 0, 8, 8);
        path.setNextNodeIndex(5);
        assertEquals(INFINITE, limitAt(path, 5));
        path.setNextNodeIndex(11);
        Vec3 behindTheBend = new Vec3(8, 0, 2.5);
        assertEquals(
                INFINITE,
                BendBrake.speedLimit(path, behindTheBend, BRAKING_BLOCKS, RADIUS, WALK, RUN));
    }

    /** At the goal itself the slowest walk; 0.5 blocks before it, from there still in time. */
    @Test
    void atTheGoalTheLimitIsTheWalkFloor() {
        Path path = line(0, 0, 8, 0);
        path.setNextNodeIndex(8);
        assertEquals(WALK_FLOOR, limitAt(path, 8), 0.0001);
        // 6.5 blocks per block per tick: 0.0385 + the root of 0.0385 x 0.0385 + 0.0279 x 0.0279.
        assertEquals(0.0860, limitAt(path, 7.5), 0.0001);
        double atTheRun = limitAt(path, 6);
        assertTrue(atTheRun < RUN && atTheRun > 0.3, "at 2 blocks " + atTheRun);
    }

    /**
     * Prey that has run on by 2 blocks since the path was planned: the end is no place to stop at.
     */
    @Test
    void aHunterDoesNotBrakeAtTheEndOfItsPathWhilePreyRunsOn() {
        Path path = line(0, 0, 8, 0);
        path.setNextNodeIndex(8);
        assertTrue(limitOfHunter(path, 7.5, 2) > RUN);
        assertEquals(0.0860, limitOfHunter(path, 8, 0.5), 0.0001);
        assertEquals(WALK_FLOOR, limitOfHunter(path, 8, 0), 0.0001);
    }

    /** In tight ground an animal stops to turn, so it comes to each bend as to the goal. */
    @Test
    void inTightGroundTheAnimalComesToABendAtItsSlowestWalk() {
        Path path = line(0, 0, 8, 0, 8, 8);
        path.setNextNodeIndex(8);
        assertEquals(WALK_FLOOR, limitInTightGround(path, 8), 0.0001);
        assertEquals(0.0860, limitInTightGround(path, 7.5), 0.0001);
        Path half = line(0, 0, 8, 0, 14, 6);
        half.setNextNodeIndex(8);
        assertEquals(WALK_FLOOR, limitInTightGround(half, 8), 0.0001, "a bend of 45 degrees");
        assertEquals(INFINITE, limitInTightGround(line(0, 0, 12, 0), 0), "a straight way");
        Path stairs = stairs(6);
        stairs.setNextNodeIndex(4);
        Vec3 place = new Vec3(4, 0, 2);
        assertEquals(
                INFINITE,
                BendBrake.speedLimit(stairs, null, place, 0, BRAKING_BLOCKS, null, WALK, RUN),
                "the slant way over the grid");
    }

    /**
     * The path goes 8 blocks east and 8 south. A straight way that left the corner out comes to the
     * place 4 blocks behind it at 45 degrees, where the places of the path show no bend at all.
     */
    @Test
    void theBendAtTheEndOfAStraightWayIsMeasuredFromThatWay() {
        Path path = line(0, 0, 8, 0, 8, 12);
        path.setNextNodeIndex(12);
        Vec3 place = new Vec3(8, 0, 4);
        assertEquals(INFINITE, limitOnWay(path, null, place, RADIUS));
        Vec3 slant = new Vec3(4, 0, 0);
        // The same bend on the block grid allows the run, and one of 90 degrees does not.
        assertEquals(INFINITE, limitOnWay(path, slant, place, RADIUS));
        assertEquals(WALK_FLOOR, limitOnWay(path, slant, place, null), 0.0001, "in tight ground");
        Vec3 across = new Vec3(2, 0, 4);
        assertTrue(limitOnWay(path, across, place, RADIUS) < RUN);
        // From one block before the next place the bend two places on still knows the way in.
        path.setNextNodeIndex(7);
        Vec3 row = Vec3.ZERO;
        Vec3 before = new Vec3(6.5, 0, 0);
        assertEquals(
                limitOnWay(path, null, before, RADIUS),
                limitOnWay(path, row, before, RADIUS),
                0.0001);
    }

    private static double limitOnWay(
            Path path, Vec3 wayFrom, Vec3 feet, DoubleUnaryOperator radius) {
        return BendBrake.speedLimit(path, wayFrom, feet, 0, BRAKING_BLOCKS, radius, WALK, RUN);
    }

    // A body on its way.

    /**
     * Each place 1 to 3 blocks round the body: with the brake it gets there, without it circles.
     */
    @Test
    void aBodyThatWalksAndTurnsReachesEachPlaceAroundIt() {
        for (double distance = 1; distance <= 3; distance += 0.5) {
            for (int angle = 0; angle < 360; angle += 15) {
                assertTrue(reaches(distance, angle, true), distance + " blocks away at " + angle);
            }
        }
        assertFalse(reaches(1.5, 90, false), "a body with no brake does not circle");
    }

    /** Runs a body from the origin, with its heading along x, for 200 ticks. */
    private static boolean reaches(double distance, int angle, boolean hasBrake) {
        double placeX = distance * Math.cos(Math.toRadians(angle));
        double placeZ = distance * Math.sin(Math.toRadians(angle));
        double x = 0;
        double z = 0;
        double speedX = RUN;
        double speedZ = 0;
        double heading = 0;
        double turn = 0;
        SpeedStep step = new SpeedStep();
        step.stoppedByGuard(RUN);
        for (int tick = 0; tick < 200; tick++) {
            double dx = placeX - x;
            double dz = placeZ - z;
            if (Math.abs(dx) < NODE_REACH && Math.abs(dz) < NODE_REACH) {
                return true;
            }
            double wantedHeading = Math.toDegrees(Math.atan2(dz, dx));
            double gap = Math.IEEEremainder(wantedHeading - heading, 360);
            double wanted = hasBrake ? Math.min(RUN, toPlace(gap, Math.hypot(dx, dz))) : RUN;
            double real = Math.hypot(speedX, speedZ);
            double topTurn = Math.toDegrees(real / radiusAtSpeed(real));
            turn = TurnEasing.yawStep((float) gap, (float) turn, topTurn);
            heading += turn;
            double push = 0.454 * step.next(wanted, ACCELERATION_TICKS, BRAKING_TICKS);
            speedX = 0.546 * speedX + push * Math.cos(Math.toRadians(heading));
            speedZ = 0.546 * speedZ + push * Math.sin(Math.toRadians(heading));
            x += speedX;
            z += speedZ;
        }
        return false;
    }

    // The set-up.

    private static double toPlace(double angle, double distance) {
        return BendBrake.speedToPlace(angle, distance, 0, RADIUS, WALK, RUN);
    }

    /** The limit for a body on the first row of a path, with the next place that lies before it. */
    private static double limit(Path path, double x) {
        path.setNextNodeIndex((int) Math.ceil(x));
        return limitAt(path, x);
    }

    private static double limitAt(Path path, double x) {
        return BendBrake.speedLimit(path, new Vec3(x, 0, 0), BRAKING_BLOCKS, RADIUS, WALK, RUN);
    }

    private static double limitOfHunter(Path path, double x, double blocksToPrey) {
        return BendBrake.speedLimit(
                path, null, new Vec3(x, 0, 0), blocksToPrey, BRAKING_BLOCKS, RADIUS, WALK, RUN);
    }

    private static double limitInTightGround(Path path, double x) {
        Vec3 place = new Vec3(x, 0, 0);
        return BendBrake.speedLimit(path, null, place, 0, BRAKING_BLOCKS, null, WALK, RUN);
    }

    /** A path in steps of one block through the corners x, z, x, z and so on. */
    private static Path line(int... corners) {
        List<Node> nodes = new ArrayList<>();
        int x = corners[0];
        int z = corners[1];
        nodes.add(new Node(x, 0, z));
        for (int i = 2; i < corners.length; i += 2) {
            while (x != corners[i] || z != corners[i + 1]) {
                x += Integer.signum(corners[i] - x);
                z += Integer.signum(corners[i + 1] - z);
                nodes.add(new Node(x, 0, z));
            }
        }
        return new Path(nodes, new BlockPos(x, 0, z), true);
    }

    private static Path stairs(int steps) {
        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i <= 2 * steps; i++) {
            nodes.add(new Node(i, 0, i / 2));
        }
        return new Path(nodes, new BlockPos(2 * steps, 0, steps), true);
    }

    /**
     * The test for tight ground finds no ground under water, so it reads tight for each animal that
     * wades. It walks round its bends, as in open ground.
     */
    @Test
    void anAnimalThatWadesDoesNotStopAtABend() {
        assertTrue(BendBrake.stopsToTurn(Mode.LAND, true));
        assertFalse(BendBrake.stopsToTurn(Mode.LAND, false));
        assertFalse(BendBrake.stopsToTurn(Mode.WADE, true));
        assertFalse(BendBrake.stopsToTurn(Mode.SWIM, true));
    }
}
