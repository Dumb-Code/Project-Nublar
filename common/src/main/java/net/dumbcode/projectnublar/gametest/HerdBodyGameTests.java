package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl.StuckRung;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdState;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MoveOperation;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the bodies of herd animals (F2.2): two herds that meet, the trunks of long animals,
 * and the wading of a follower. All but the stack and the two herds whose ways cross run on the
 * track of 64 x 24 blocks, and each has an environment of its own.
 */
public final class HerdBodyGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** A pair may stay under the hard minimum for so many ticks in a row. */
    private static final int CLOSE_TICKS = 20;

    /** A follower this near its slot has it, in blocks. */
    private static final double AT_SLOT = 1.5;

    /**
     * The radius of a herd area with no room for a second graze spot, in blocks: two spots of adult
     * Gallimimus lie 3.8 apart.
     */
    private static final double NO_SPOT_RADIUS = 3;

    /** The yaw of an animal that faces along x. */
    private static final float EAST = -90;

    /** The gene that makes an animal the leader of its herd. */
    private static final double STRONGEST = 50;

    /**
     * By this tick a member has passed the mate that stood 6 blocks before it. In 12 logged runs it
     * had passed by tick 120.
     */
    private static final int MOST_TICKS_TO_PASS_A_MATE = 200;

    /** For so long the four of a ring have not moved. The rule begins after 100 ticks. */
    private static final int TICKS_OF_THE_RING = 80;

    private HerdBodyGameTests() {
        throw new AssertionError("no instances");
    }

    // Two herds.

    /**
     * A herd of Gallimimus and a herd of Triceratops start 44 blocks apart and go to one place in
     * the middle. Both get there and graze, and no animal walks through one of the other herd.
     */
    public static void twoHerdsSentToOneSpotStepAsideAndNoMemberWalksThroughAMemberOfTheOtherHerd(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        List<Dinosaur> small = herdFacing(helper, EntityInit.GALLIMIMUS.get(), 10, -1);
        List<Dinosaur> large = herdFacing(helper, EntityInit.TRICERATOPS.get(), 54, 1);
        BlockPos middle = new BlockPos(32, FLOOR_Y, 12);
        PairWatch pairs = new PairWatch(helper, small, large);
        runTwo(helper, new Trip(helper, small, middle), new Trip(helper, large, middle), pairs);
    }

    /**
     * The two herds walk toward each other on one line, each to the place where the other one
     * started. The lighter ones step aside, and both herds get to their places.
     */
    public static void twoHerdsThatMeetHeadOnBothGetToTheOtherSide(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        List<Dinosaur> small = herdFacing(helper, EntityInit.GALLIMIMUS.get(), 14, -1);
        List<Dinosaur> large = herdFacing(helper, EntityInit.TRICERATOPS.get(), 46, 1);
        Trip smallTrip = new Trip(helper, small, new BlockPos(54, FLOOR_Y, 12));
        Trip largeTrip = new Trip(helper, large, new BlockPos(10, FLOOR_Y, 12));
        PairWatch pairs = new PairWatch(helper, small, large);
        runTwo(helper, smallTrip, largeTrip, pairs);
    }

    /**
     * The same with two herds of Triceratops. Their trunks are longer than wide, so an animal that
     * stepped aside can still stand in the way with its chest.
     */
    public static void twoTriceratopsHerdsThatMeetHeadOnBothGetToTheOtherSide(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        List<Dinosaur> west = herdFacing(helper, EntityInit.TRICERATOPS.get(), 14, -1);
        List<Dinosaur> east = herdFacing(helper, EntityInit.TRICERATOPS.get(), 46, 1);
        Trip westTrip = new Trip(helper, west, new BlockPos(54, FLOOR_Y, 12));
        Trip eastTrip = new Trip(helper, east, new BlockPos(10, FLOOR_Y, 12));
        runTwo(helper, westTrip, eastTrip, new PairWatch(helper, west, east));
    }

    /**
     * The ways of two herds of Brachiosaurus, the longest animals, cross at 45 degrees in the open
     * field. An animal that stepped aside stands askew to the other way then, and its chest or its
     * hip can still hold the other leader. The herds stand so far apart that they are two from the
     * start, and they are too large to become one: a herd has at most five.
     */
    public static void twoBrachiosaurusHerdsWhoseWaysCrossBothGetToTheirGoals(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        // Both ways lead through the middle of the field, (56, 56), after about 20 blocks.
        List<Dinosaur> straight =
                List.of(
                        hatch(helper, type, 36, 56, STRONGEST),
                        hatch(helper, type, 27, 51, 0),
                        hatch(helper, type, 27, 61, 0));
        List<Dinosaur> slanted =
                List.of(
                        hatch(helper, type, 70, 70, STRONGEST),
                        hatch(helper, type, 80, 73, 0),
                        hatch(helper, type, 73, 80, 0));
        join(helper, straight);
        join(helper, slanted);
        Trip straightTrip = new Trip(helper, straight, new BlockPos(74, FLOOR_Y, 56));
        Trip slantedTrip = new Trip(helper, slanted, new BlockPos(43, FLOOR_Y, 43));
        runTwo(helper, straightTrip, slantedTrip, new PairWatch(helper, straight, slanted));
    }

    /**
     * Two Triceratops that want to go east and two of another herd that want to go west stand as
     * four did at a gap in a fence: each holds another one, and no turn is free. There they stood
     * for 1,700 ticks. One of them goes back, and then all four get away.
     */
    public static void aRingOfFourThatHoldEachOtherOpens(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        // Far apart at first, so that they become two herds.
        List<Dinosaur> eastward =
                List.of(hatch(helper, type, 6, 8, STRONGEST), hatch(helper, type, 6, 16, 0));
        List<Dinosaur> westward =
                List.of(hatch(helper, type, 58, 8, STRONGEST), hatch(helper, type, 58, 16, 0));
        join(helper, eastward);
        join(helper, westward);
        List<Dinosaur> all = new ArrayList<>(eastward);
        all.addAll(westward);
        List<Vec3> places =
                List.of(
                        new Vec3(30.3, FLOOR_Y, 9),
                        new Vec3(31.4, FLOOR_Y, 14.9),
                        new Vec3(29.7, FLOOR_Y, 12.7),
                        new Vec3(34.2, FLOOR_Y, 12));
        float[] yaws = {-84, -150, -150, 120};
        for (int i = 0; i < all.size(); i++) {
            Dinosaur animal = all.get(i);
            GroupManager.groupOf(animal).pinGraze(true);
            // The steering below leads it, and nothing else.
            animal.removeFreeWill();
            place(helper, animal, places.get(i), yaws[i]);
        }

        PairWatch pairs = new PairWatch(helper, eastward, westward);
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            // They stand first: the snapshot of the herds takes the way to these places for speed.
            boolean isSteered = helper.getTick() >= LandPathGameTests.STAND_TICKS;
            for (int i = 0; isSteered && i < all.size(); i++) {
                double goalX = i < eastward.size() ? 56 : 8;
                Vec3 goal = helper.absoluteVec(new Vec3(goalX, FLOOR_Y, places.get(i).z));
                ((HerdMoveControl) all.get(i).getMoveControl()).steerTo(goal.x, goal.z, 1);
            }
            pairs.check();
        });
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS + TICKS_OF_THE_RING,
                        () -> {
                            List<Double> ways = waysFrom(helper, all, places);
                            helper.assertTrue(
                                    Collections.max(ways) < 0.5,
                                    "the four are no ring, they are already so far away: " + ways);
                        })
                .thenWaitUntil(() -> {
                    List<Double> ways = waysFrom(helper, all, places);
                    helper.assertTrue(
                            Collections.min(ways) > 6, "the four are only so far away: " + ways);
                })
                .thenSucceed();
    }

    /**
     * A Triceratops turns on the spot, and its turn leads into a Gallimimus of another herd that
     * stands behind its shoulder. It waits with the turn until that one has made way, and then it
     * turns and walks off. Before, its chest swung into the other animal and was held there.
     */
    public static void aTurnOnTheSpotStopsBeforeAnAnimalOfAnotherHerd(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Dinosaur walker = hatch(helper, EntityInit.TRICERATOPS.get(), 58, 8, STRONGEST);
        Dinosaur walkerMate = hatch(helper, EntityInit.TRICERATOPS.get(), 58, 16, 0);
        Dinosaur other = hatch(helper, EntityInit.GALLIMIMUS.get(), 6, 8, STRONGEST);
        Dinosaur otherMate = hatch(helper, EntityInit.GALLIMIMUS.get(), 6, 16, 0);
        join(helper, List.of(walker, walkerMate));
        join(helper, List.of(other, otherMate));
        for (Dinosaur animal : List.of(walker, walkerMate, other, otherMate)) {
            GroupManager.groupOf(animal).pinGraze(true);
            animal.removeFreeWill();
        }
        // The places of a red run. The turn to the west ends 0.4 blocks too near.
        place(helper, walker, new Vec3(35.5, FLOOR_Y, 14), -27);
        place(helper, other, new Vec3(32.6, FLOOR_Y, 13.4), -147);

        HerdMoveControl control = (HerdMoveControl) walker.getMoveControl();
        Vec3 goal = helper.absoluteVec(new Vec3(8.5, FLOOR_Y, 14));
        boolean[] hasTurnedOnTheSpot = new boolean[1];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            if (helper.getTick() >= LandPathGameTests.STAND_TICKS) {
                // With a danger ahead an animal turns where it stands.
                control.walkOnPath(goal.x, goal.y, goal.z, 1, Double.POSITIVE_INFINITY, true);
            }
            hasTurnedOnTheSpot[0] |= control.turnsOnPurpose();
            double spare = HerdSpacing.spareGapOf(walker, other);
            helper.assertTrue(
                    spare > -0.05,
                    "at yaw " + walker.getYRot() + " the two are too near: " + spare);
        });
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(hasTurnedOnTheSpot[0], "it never turned on the spot");
                    double x = relative(helper, walker).x;
                    helper.assertTrue(x < 26, "the walker is only at x " + x);
                })
                .thenSucceed();
    }

    /** Sets an animal down with its whole body in one direction. */
    private static void place(GameTestHelper helper, Dinosaur animal, Vec3 at, float yaw) {
        Vec3 place = helper.absoluteVec(at);
        animal.snapTo(place.x, place.y, place.z, yaw, 0);
        animal.setYBodyRot(yaw);
        animal.setYHeadRot(yaw);
    }

    /** How far each animal is from its place, in blocks. */
    private static List<Double> waysFrom(
            GameTestHelper helper, List<Dinosaur> animals, List<Vec3> places) {
        List<Double> ways = new ArrayList<>();
        for (int i = 0; i < animals.size(); i++) {
            ways.add(relative(helper, animals.get(i)).distanceTo(places.get(i)));
        }
        return ways;
    }

    /** Runs the two journeys, and watches the pairs until 200 ticks after both are over. */
    private static void runTwo(GameTestHelper helper, Trip first, Trip second, PairWatch pairs) {
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(pairs::check);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            first.start();
                            second.start();
                        })
                .thenWaitUntil(() -> {
                    first.assertOver();
                    second.assertOver();
                    first.assertAllCame();
                    second.assertAllCame();
                })
                .thenIdle(200)
                .thenExecute(pairs::assertMet)
                .thenSucceed();
    }

    /**
     * Two herds stand mixed and set off together. The followers of the Gallimimus are held at their
     * start, so their leader slows down for them, although the Triceratops are near it. The leader
     * of the Triceratops does not slow down for the held animals: while its own herd is behind it,
     * it walks on.
     */
    public static void theLeaderOfEachOfTwoMixedHerdsStillGathersOnlyItsOwnMembers(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        EntityType<? extends Dinosaur> smallType = EntityInit.GALLIMIMUS.get();
        EntityType<? extends Dinosaur> largeType = EntityInit.TRICERATOPS.get();
        List<Dinosaur> small =
                List.of(
                        hatch(helper, smallType, 12, 6, STRONGEST),
                        hatch(helper, smallType, 4, 10, 0),
                        hatch(helper, smallType, 4, 18, 0));
        List<Dinosaur> large =
                List.of(
                        hatch(helper, largeType, 14, 14, STRONGEST),
                        hatch(helper, largeType, 8, 11, 0),
                        hatch(helper, largeType, 8, 17, 0));
        join(helper, small);
        join(helper, large);
        List<Vec3> places = small.stream().map(Dinosaur::position).toList();
        Trip smallTrip = new Trip(helper, small, new BlockPos(56, FLOOR_Y, 6));
        Trip largeTrip = new Trip(helper, large, new BlockPos(56, FLOOR_Y, 14));
        int[] slowTicks = new int[2];
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            smallTrip.start();
                            largeTrip.start();
                        })
                .thenWaitUntil(() -> {
                    for (int i = 1; i < small.size(); i++) {
                        small.get(i).setPos(places.get(i));
                    }
                    slowTicks[0] += isSlowed(helper, small.getFirst()) ? 1 : 0;
                    boolean isSlowForNobody =
                            isTogether(large) && isSlowed(helper, large.getFirst());
                    slowTicks[1] += isSlowForNobody ? 1 : 0;
                    helper.assertTrue(
                            relative(helper, large.getFirst()).x > 40,
                            "the leader of the Triceratops is still on its way");
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            slowTicks[0] >= 100,
                            "the leader of the held herd was slow for only "
                                    + slowTicks[0]
                                    + " ticks");
                    helper.assertTrue(
                            slowTicks[1] == 0,
                            "the leader with its herd behind it was slow for "
                                    + slowTicks[1]
                                    + " ticks, its herd is at "
                                    + large.stream().map(one -> relative(helper, one)).toList());
                })
                .thenSucceed();
    }

    /**
     * Whether a leader on its straight way waits for its herd: it walks at less than 0.75 and not
     * at the 0.8 of a journey. The first and the last blocks do not count: it turns and stops
     * there.
     */
    private static boolean isSlowed(GameTestHelper helper, Dinosaur leader) {
        double x = relative(helper, leader).x;
        return x > 16
                && x < 40
                && leader.getNavigation().isInProgress()
                && leader.getMoveControl().getSpeedModifier() < 0.75;
    }

    /**
     * Whether all of a herd of Triceratops are so near to their leader that it does not wait for
     * them: at most 5 blocks farther than their slots, which are 6.29 blocks from it.
     */
    private static boolean isTogether(List<Dinosaur> herd) {
        Dinosaur leader = herd.getFirst();
        return herd.stream().allMatch(one -> one.position().distanceTo(leader.position()) < 11);
    }

    // One herd.

    /**
     * Three adults walk through a lane of 4 blocks, one behind the other. A trunk is 5.55 blocks
     * long, so the distance of two bodies side by side, 2.87, would let them walk into each other.
     */
    public static void aFileOfBrachiosaurusKeepsItsTrunksApart(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        for (int x = 1; x <= 62; x++) {
            for (int up = 0; up < 7; up++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, 9), Blocks.STONE);
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, 14), Blocks.STONE);
            }
        }
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        List<Dinosaur> herd = new ArrayList<>();
        for (int x : new int[] {24, 15, 6}) {
            Vec3 laneMiddle = new Vec3(x, FLOOR_Y, 12);
            herd.add(HerdGameTests.hatch(helper, type, laneMiddle, x == 24 ? STRONGEST : 0));
        }
        join(helper, herd);
        Trip trip = new Trip(helper, herd, new BlockPos(52, FLOOR_Y, 12));
        PairWatch pairs = new PairWatch(helper, herd, herd);
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(pairs::check);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, trip::start)
                .thenWaitUntil(trip::assertOver)
                .thenExecute(() -> {
                    double last = relative(helper, herd.getLast()).x;
                    helper.assertTrue(last > 25, "the last one of the file is only at " + last);
                })
                .thenSucceed();
    }

    /**
     * A channel with water one block deep lies across the track; only one block is dry at each end
     * of it. The follower steers through it behind its leader and not round it. It takes no path of
     * its own, which would lead it through in any case.
     */
    public static void aFollowerWadesThroughWaterOneBlockDeepToItsSlot(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        WaterGameTests.Pond.pit(helper, 18, 23, 1, 22, 1);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur leader = hatch(helper, type, 12, 12, STRONGEST);
        Dinosaur follower = hatch(helper, type, 8, 12, 0);
        List<Dinosaur> herd = List.of(leader, follower);
        join(helper, herd);
        Trip trip = new Trip(helper, herd, new BlockPos(48, FLOOR_Y, 12));
        int[] wetTicks = new int[1];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            if (follower.getNavigation().isInProgress()) {
                helper.fail("the follower takes a path at " + relative(helper, follower));
            }
            wetTicks[0] += follower.isInWater() ? 1 : 0;
        });
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, trip::start)
                .thenWaitUntil(() -> {
                    double x = relative(helper, follower).x;
                    double fromSlot = GroupManager.groupOf(leader).blocksFromSlot(follower);
                    helper.assertTrue(
                            x > 24 && fromSlot < AT_SLOT,
                            "the follower is at " + x + ", " + fromSlot + " from its slot");
                })
                .thenExecute(() ->
                        helper.assertTrue(
                                wetTicks[0] > 20,
                                "the follower went round the water: it was in it for "
                                        + wetTicks[0]
                                        + " ticks"))
                .thenSucceed();
    }

    /**
     * A herd grazes, and one member goes to the water. Its leader stands in its way. The leader
     * steps aside, as each other mate would, so the member is soon past it, and it gets to the
     * water. The member gets its walk target again when a walk ends, as a thirsty animal does: the
     * library ends each walk after 150 to 249 ticks.
     */
    public static void aMemberOnItsWayToWaterGetsPastItsGrazingLeader(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        WaterGameTests.Pond.pit(helper, 8, 11, 9, 15, 1);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur leader = hatch(helper, type, 26, 12, STRONGEST);
        Dinosaur member = hatch(helper, type, 32, 12, 0);
        join(helper, List.of(leader, member));
        Vec3 bank = helper.absoluteVec(new Vec3(13.5, FLOOR_Y, 12.5));
        boolean[] isPast = new boolean[1];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            if (helper.getTick() >= LandPathGameTests.STAND_TICKS
                    && !BrainUtil.hasMemory(member, MemoryModuleType.WALK_TARGET)) {
                BrainUtil.setMemory(
                        member, MemoryModuleType.WALK_TARGET, new WalkTarget(bank, 0.8F, 1));
            }
            // The way leads along -x.
            isPast[0] |= relative(helper, member).x < relative(helper, leader).x - 1;
            if (helper.getTick() > MOST_TICKS_TO_PASS_A_MATE && !isPast[0]) {
                helper.fail("the member is still behind its leader at " + relative(helper, member));
            }
        });
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                member.position().distanceTo(bank) < 3,
                                "the member is at " + relative(helper, member)))
                .thenSucceed();
    }

    /**
     * The leader of a grazing herd walks to a place behind a member, and the member steps aside for
     * it. It stands there until the leader is past, although its own way leads back at once. Then
     * it goes back.
     */
    public static void aMateThatSteppedAsideStandsUntilItsLeaderHasPassed(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        // A Triceratops needs more than one step to get out of the way, and between two of them
        // its leader still stands.
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur leader = hatch(helper, type, 18, 12, STRONGEST);
        Dinosaur mate = hatch(helper, type, 28, 12, 0);
        join(helper, List.of(leader, mate));
        GroupManager.groupOf(leader).pinGraze(true);
        // It has no walks of its own now: the steering below leads it back to its place.
        mate.removeFreeWill();
        Vec3 home = helper.absoluteVec(new Vec3(28.5, FLOOR_Y, 12.5));
        Vec3 goal = helper.absoluteVec(new Vec3(44.5, FLOOR_Y, 12.5));
        double[] farthestAside = new double[1];
        boolean[] isPast = new boolean[1];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            ((HerdMoveControl) mate.getMoveControl()).steerTo(home.x, home.z, 1);
            if (helper.getTick() >= LandPathGameTests.STAND_TICKS
                    && !BrainUtil.hasMemory(leader, MemoryModuleType.WALK_TARGET)) {
                BrainUtil.setMemory(
                        leader, MemoryModuleType.WALK_TARGET, new WalkTarget(goal, 0.8F, 1));
            }
            double aside = Math.abs(relative(helper, mate).z - 12.5);
            farthestAside[0] = Math.max(farthestAside[0], aside);
            isPast[0] |= relative(helper, leader).x > relative(helper, mate).x;
            if (!isPast[0] && aside < farthestAside[0] - 0.15) {
                helper.fail("it came back before its leader, from " + farthestAside[0]);
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(farthestAside[0] > 1, "the mate never stepped aside");
                    helper.assertTrue(isPast[0], "the leader is not past its mate");
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                mate.position().distanceTo(home) < 1.5,
                                "the mate is still at " + relative(helper, mate)))
                .thenSucceed();
    }

    /**
     * Two Gallimimus of one herd in a corridor 2 wide. The one in front stands, and the other one
     * asks it to make way. There is no room beside it, so it steps forward. It lets nobody pass
     * there, because nobody can, and walks on. Before, it stood up to 60 ticks for the other one,
     * and a whole file behind the two with it.
     */
    public static void aMateAskedAsideWhereNobodyCanPassWalksOnAtOnce(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        new BlockPos(8, FLOOR_Y, 10), new BlockPos(56, FLOOR_Y + 2, 13))) {
            if (pos.getZ() == 10 || pos.getZ() == 13) {
                helper.setBlock(pos, Blocks.STONE);
            }
        }
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur behind = hatch(helper, type, 20, 11, STRONGEST);
        Dinosaur front = hatch(helper, type, 24, 11, 0);
        join(helper, List.of(behind, front));
        GroupManager.groupOf(front).pinGraze(true);
        // The steering below leads them, and nothing else.
        behind.removeFreeWill();
        front.removeFreeWill();
        place(helper, behind, new Vec3(20, FLOOR_Y, 12), EAST);
        place(helper, front, new Vec3(24, FLOOR_Y, 12), EAST);

        HerdMoveControl walker = (HerdMoveControl) behind.getMoveControl();
        HerdMoveControl asked = (HerdMoveControl) front.getMoveControl();
        Vec3 goal = helper.absoluteVec(new Vec3(52, FLOOR_Y, 12));
        boolean[] hasStepped = new boolean[1];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            if (helper.getTick() < LandPathGameTests.STAND_TICKS) {
                return;
            }
            // It stands until the ask, so the first way that it makes is the step.
            hasStepped[0] |= relative(helper, front).x > 24.3;
            walker.steerTo(goal.x, goal.z, 1);
            asked.steerTo(goal.x, goal.z, hasStepped[0] ? 1 : 0);
            helper.assertFalse(asked.letsMatePass(), "it waits for a mate that cannot pass");
        });
        helper.startSequence()
                .thenWaitUntil(() -> {
                    double x = relative(helper, front).x;
                    helper.assertTrue(x > 34, "the one in front is only at x " + x);
                })
                .thenSucceed();
    }

    /**
     * As the test before, with two Brachiosaurus in a corridor 4 wide. The one in front is young: a
     * mate of its own size could pass it there, but not the adult behind it. Before, it stood up to
     * 60 ticks for the adult.
     */
    public static void aYoungMateDoesNotWaitForAnAdultThatCannotPassIt(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        for (int x = 8; x <= 56; x++) {
            for (int up = 0; up < 4; up++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, 9), Blocks.STONE);
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, 14), Blocks.STONE);
            }
        }
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        Dinosaur behind = hatch(helper, type, 18, 11, STRONGEST);
        Dinosaur front = hatch(helper, type, 26, 11, 0);
        front.setGrowthFraction(0.56);
        double width = front.spacingWidth();
        helper.assertTrue(
                width <= 1.5 && width + behind.spacingWidth() + 0.5 > 4,
                "the one in front is " + width + " wide");
        join(helper, List.of(behind, front));
        GroupManager.groupOf(front).pinGraze(true);
        // The steering below leads them, and nothing else.
        behind.removeFreeWill();
        front.removeFreeWill();
        place(helper, behind, new Vec3(18, FLOOR_Y, 12), EAST);
        place(helper, front, new Vec3(24.5, FLOOR_Y, 12), EAST);

        HerdMoveControl walker = (HerdMoveControl) behind.getMoveControl();
        HerdMoveControl asked = (HerdMoveControl) front.getMoveControl();
        Vec3 goal = helper.absoluteVec(new Vec3(52, FLOOR_Y, 12));
        boolean[] isAsked = new boolean[1];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            if (helper.getTick() < LandPathGameTests.STAND_TICKS) {
                return;
            }
            // It stands until the ask, and then it wants to go on.
            isAsked[0] |= asked.sideStepping();
            walker.steerTo(goal.x, goal.z, 1);
            asked.steerTo(goal.x, goal.z, isAsked[0] ? 1 : 0);
            helper.assertFalse(asked.letsMatePass(), "it waits for a mate that cannot pass");
        });
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(isAsked[0], "nobody asked it aside"))
                .thenIdle(100)
                .thenSucceed();
    }

    /**
     * Two mates have stood for 6 seconds. They want to pass each other in a corridor 2 wide for a
     * second, and then they want to go nowhere. No animal walks backward for that: they have held
     * each other for a moment only, and it is over.
     */
    public static void twoThatHeldEachOtherForAMomentDoNotGoBack(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        for (int x = 8; x <= 56; x++) {
            for (int up = 0; up < 3; up++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, 10), Blocks.STONE);
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, 13), Blocks.STONE);
            }
        }
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        // The leader has the lower entity id, so it is the one that would go back.
        Dinosaur west = hatch(helper, type, 26, 11, STRONGEST);
        Dinosaur east = hatch(helper, type, 32, 11, 0);
        join(helper, List.of(west, east));
        GroupManager.groupOf(west).pinGraze(true);
        west.removeFreeWill();
        east.removeFreeWill();
        place(helper, west, new Vec3(28, FLOOR_Y, 12), EAST);
        place(helper, east, new Vec3(31.1, FLOOR_Y, 12), -EAST);

        HerdMoveControl toEast = (HerdMoveControl) west.getMoveControl();
        HerdMoveControl toWest = (HerdMoveControl) east.getMoveControl();
        Vec3 eastGoal = helper.absoluteVec(new Vec3(52, FLOOR_Y, 12));
        Vec3 westGoal = helper.absoluteVec(new Vec3(12, FLOOR_Y, 12));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(120)
                .thenExecuteFor(
                        21,
                        () -> {
                            toEast.steerTo(eastGoal.x, eastGoal.z, 1);
                            toWest.steerTo(westGoal.x, westGoal.z, 1);
                            assertDoesNotGoBack(helper, toEast);
                        })
                .thenExecute(() -> {
                    double x = relative(helper, west).x;
                    helper.assertTrue(x < 28.5, "nobody held it, it is at x " + x);
                    toEast.stopSteering();
                    toWest.stopSteering();
                })
                .thenExecuteFor(45, () -> assertDoesNotGoBack(helper, toEast))
                .thenSucceed();
    }

    private static void assertDoesNotGoBack(GameTestHelper helper, HerdMoveControl control) {
        helper.assertTrue(control.moveOperation() != MoveOperation.REVERSE, "it walks backward");
    }

    /**
     * A member stands before a mate that closes its corridor, and wants to go on. Then its herd
     * holds it back, and it does not want to move any more: so a walker of any rank asks it aside.
     */
    public static void aMemberThatIsHeldBackDoesNotWantToMove(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        for (int x = 8; x <= 56; x++) {
            for (int up = 0; up < 3; up++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, 10), Blocks.STONE);
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, 13), Blocks.STONE);
            }
        }
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur mate = hatch(helper, type, 26, 11, STRONGEST);
        Dinosaur member = hatch(helper, type, 20, 11, 0);
        join(helper, List.of(mate, member));
        GroupManager.groupOf(mate).pinGraze(true);
        mate.removeFreeWill();
        member.removeFreeWill();
        mate.setNoAi(true);
        place(helper, mate, new Vec3(26, FLOOR_Y, 12), EAST);
        place(helper, member, new Vec3(20, FLOOR_Y, 12), EAST);

        HerdMoveControl control = (HerdMoveControl) member.getMoveControl();
        Vec3 goal = helper.absoluteVec(new Vec3(52, FLOOR_Y, 12));
        double[] speed = {1};
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            if (helper.getTick() >= LandPathGameTests.STAND_TICKS) {
                control.steerTo(goal.x, goal.z, speed[0]);
            }
        });
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                control.isWaiting() && wantsToMove(helper, member),
                                "it does not wait for its mate yet"))
                .thenExecute(() -> speed[0] = 0)
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(control.isWaiting(), "it is not held back");
                    helper.assertFalse(wantsToMove(helper, member), "it still wants to move");
                })
                .thenSucceed();
    }

    /** What the other herd animals know of an animal in this tick. */
    private static boolean wantsToMove(GameTestHelper helper, Dinosaur animal) {
        boolean[] wants = new boolean[1];
        LevelBodies.of(helper.getLevel())
                .forEachNear(
                        animal.getX(),
                        animal.getZ(),
                        2,
                        body ->
                                wants[0] |=
                                        body.entityId() == animal.getId() && body.wantsToMove());
        return wants[0];
    }

    /**
     * The leader of a grazing herd steps aside, and that step leads it out of the herd area. It is
     * its own step and no drag, so the herd stays and grazes.
     */
    public static void aGrazingLeaderThatStepsOutOfItsAreaStartsNoJourney(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur leader = hatch(helper, type, 32, 12, STRONGEST);
        Dinosaur member = hatch(helper, type, 40, 12, 0);
        join(helper, List.of(leader, member));
        leader.removeFreeWill();
        member.removeFreeWill();
        DinoGroup group = GroupManager.groupOf(leader);
        group.setAreaScale(1);
        group.setAreaScale(1 / HerdSpacing.herdRadius(group, leader));
        HerdMoveControl control = (HerdMoveControl) leader.getMoveControl();
        Vec3 start = leader.position();
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            if (helper.getTick() >= LandPathGameTests.STAND_TICKS && !control.isSteering()) {
                control.requestSideStep(start.x - 8, start.z);
            }
            helper.assertTrue(
                    group.state() == HerdState.GRAZE, "the step of the leader started a journey");
        });
        helper.startSequence()
                .thenWaitUntil(() -> {
                    double away = leader.position().distanceTo(start);
                    helper.assertTrue(away > 4, "the leader is " + away + " from its start");
                })
                // It left the area there: a drag starts 2 blocks outside the radius of 1.
                .thenExecute(() -> {
                    double moved = Math.abs(group.centreX() - start.x);
                    helper.assertTrue(moved < 0.5, "the area moved with the leader: " + moved);
                })
                .thenSucceed();
    }

    /**
     * A member that its herd steers stands in a pocket of glass. The stuck ladder starts a path for
     * it, and the herd knows that path as its own. Before, nobody ended such a path, and a mate
     * could hold the member on it for ever.
     */
    public static void aPathOfTheLadderForASteeredMemberIsAHerdPath(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        for (int height = 0; height < 3; height++) {
            for (int z = 8; z <= 16; z++) {
                helper.setBlock(new BlockPos(30, FLOOR_Y + height, z), Blocks.GLASS);
            }
            for (int x = 24; x < 30; x++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y + height, 8), Blocks.GLASS);
                helper.setBlock(new BlockPos(x, FLOOR_Y + height, 16), Blocks.GLASS);
            }
        }
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur leader = hatch(helper, type, 8, 12, STRONGEST);
        Dinosaur member = hatch(helper, type, 27, 12, 0);
        join(helper, List.of(leader, member));
        GroupManager.groupOf(leader).pinGraze(true);
        member.removeFreeWill();
        HerdMoveControl control = (HerdMoveControl) member.getMoveControl();
        Vec3 goal = helper.absoluteVec(new Vec3(40.5, FLOOR_Y, 12.5));
        int[] pathTicks = new int[1];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            control.steerTo(goal.x, goal.z, 1);
            pathTicks[0] = member.getNavigation().isInProgress() ? pathTicks[0] + 1 : 0;
            if (pathTicks[0] > 2 && !PairWatch.isPassing(member)) {
                helper.fail("nobody owns the path of the member");
            }
        });
        helper.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(pathTicks[0] > 5, "the ladder started no path"))
                .thenSucceed();
    }

    /**
     * A Triceratops follows its leader on an urgent trip, and glass closes round it. Its herd
     * steers it to a point 3 blocks ahead, less than its width and 2 blocks. It counts as stuck all
     * the same, and because no path leads out it looks for a free way, while its leader walks on.
     * On a roaming journey a member in a closed place stays there and grazes, and is not stuck.
     */
    public static void aSteeredTriceratopsThatBlocksHoldGoesUpTheStuckLadder(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur leader = hatch(helper, type, 18, 12, STRONGEST);
        Dinosaur member = hatch(helper, type, 10, 12, 0);
        join(helper, List.of(leader, member));
        Vec3 goal = helper.absoluteVec(new Vec3(56.5, FLOOR_Y, 12.5));
        WalkTarget need = new WalkTarget(goal, 0.8F, 1);
        HerdMoveControl control = (HerdMoveControl) member.getMoveControl();
        double[] leaderX = new double[1];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            // A walk of the leader to a need out of its area is an urgent trip. The library ends
            // each walk after some time.
            if (helper.getTick() >= LandPathGameTests.STAND_TICKS
                    && relative(helper, leader).x < 53
                    && !BrainUtil.hasMemory(leader, MemoryModuleType.WALK_TARGET)) {
                BrainUtil.setMemory(leader, MemoryModuleType.WALK_TARGET, need);
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> {
                    double x = relative(helper, member).x;
                    helper.assertTrue(x > 21, "the member follows, it is at x " + x);
                })
                .thenExecute(() -> {
                    shutIn(helper, member);
                    leaderX[0] = relative(helper, leader).x;
                })
                .thenWaitUntil(() -> {
                    StuckRung rung = control.stuckRung();
                    helper.assertTrue(rung == StuckRung.FREE_WAY, "it is on the rung " + rung);
                })
                .thenExecute(() -> {
                    double way = relative(helper, leader).x - leaderX[0];
                    helper.assertTrue(way > 2, "the leader walked on for only " + way);
                })
                .thenSucceed();
    }

    /**
     * Puts glass round an animal, 3 blocks high. Inside are 2 by 2 blocks, with it in the middle. A
     * Triceratops can go a quarter of a block there, so it does not count as getting on.
     */
    private static void shutIn(GameTestHelper helper, Dinosaur animal) {
        BlockPos first = BlockPos.containing(relative(helper, animal));
        place(helper, animal, Vec3.atLowerCornerOf(first).add(1, 0, 1), animal.getYRot());
        for (BlockPos pos :
                BlockPos.betweenClosed(first.offset(-1, 0, -1), first.offset(2, 2, 2))) {
            int x = pos.getX() - first.getX();
            int z = pos.getZ() - first.getZ();
            if (x < 0 || x > 1 || z < 0 || z > 1) {
                helper.setBlock(pos, Blocks.GLASS);
            }
        }
    }

    /**
     * A strip of fire lies beside the way, and the box would go 0.1 blocks into it. The steering
     * leads the animal past it, and it never touches the fire. The stand test alone, which rounds
     * the place to a quarter of a block, takes the straight way for free.
     */
    public static void aHerdTriceratopsThatIsSteeredPastFireDoesNotTouchIt(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        for (int x = 30; x < 34; x++) {
            helper.setBlock(new BlockPos(x, FLOOR_Y - 1, 14), Blocks.SOUL_SOIL);
            helper.setBlock(new BlockPos(x, FLOOR_Y, 14), Blocks.SOUL_FIRE);
        }
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur leader = hatch(helper, type, 8, 6, STRONGEST);
        Dinosaur walker = hatch(helper, type, 18, 12, 0);
        join(helper, List.of(leader, walker));
        // It has no walks of its own now: only the steering below moves it.
        walker.removeFreeWill();
        double z = 14.1 - walker.getBbWidth() / 2;
        AABB fire =
                AABB.encapsulatingFullBlocks(
                        helper.absolutePos(new BlockPos(30, FLOOR_Y, 14)),
                        helper.absolutePos(new BlockPos(33, FLOOR_Y, 14)));
        Vec3 goal = helper.absoluteVec(new Vec3(44, FLOOR_Y, z));
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            ((HerdMoveControl) walker.getMoveControl()).steerTo(goal.x, goal.z, 1);
            if (walker.getBoundingBox().deflate(1.0E-6).intersects(fire)) {
                helper.fail("it stands in the fire at " + relative(helper, walker));
            }
        });
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Vec3 start = helper.absoluteVec(new Vec3(22, FLOOR_Y, z));
                            walker.snapTo(start.x, start.y, start.z, EAST, 0);
                        })
                .thenWaitUntil(() -> {
                    Vec3 at = relative(helper, walker);
                    helper.assertTrue(at.x > 36, "it came only to " + at);
                    helper.assertBlockPresent(Blocks.SOUL_FIRE, new BlockPos(33, FLOOR_Y, 14));
                })
                .thenSucceed();
    }

    /**
     * The game moves the goal of a search down to the ground. A herd path to a goal in the air
     * above the ground is still the herd's own path, on which the member passes through its mates.
     */
    public static void aHerdPathToAGoalAboveTheGroundPassesThroughMates(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur leader = hatch(helper, type, 8, 12, STRONGEST);
        Dinosaur follower = hatch(helper, type, 4, 12, 0);
        join(helper, List.of(leader, follower));
        GroupManager.groupOf(leader).pinGraze(true);
        BlockPos goal = helper.absolutePos(new BlockPos(20, FLOOR_Y + 1, 12));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            ((HerdMoveControl) follower.getMoveControl()).fallbackRequested(goal);
                            BrainUtil.setMemory(
                                    follower,
                                    MemoryModuleType.WALK_TARGET,
                                    new WalkTarget(goal, 0.8F, 1));
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                follower.getNavigation().isInProgress(),
                                "the follower has no path yet"))
                .thenExecuteAfter(
                        2,
                        () ->
                                helper.assertTrue(
                                        PairWatch.isPassing(follower),
                                        "the follower does not know its path as the herd's"))
                .thenSucceed();
    }

    /**
     * A herd path is over 2 blocks before its goal. There a mate is 2 blocks behind the walker, too
     * near by 0.6, so the walker goes on to the end of its path. That end lies up to 1.5 blocks
     * before the middle of the goal block, and two Gallimimus in line keep 2.63 from middle to
     * middle: so the mate stands 4.3 before the middle of the goal.
     */
    public static void aHerdPathDoesNotEndInsideAMate(GameTestHelper helper) {
        List<Dinosaur> herd = standingHerd(helper, 17.2);
        Dinosaur walker = herd.get(1);
        Dinosaur mate = herd.get(2);
        BlockPos goal = helper.absolutePos(new BlockPos(21, FLOOR_Y, 12));
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> walkHerdPath(walker, goal))
                .thenWaitUntil(() -> assertWalks(helper, walker, true))
                .thenWaitUntil(() -> assertWalks(helper, walker, false))
                .thenExecute(() -> {
                    double room = HerdSpacing.spareGapOf(walker, mate);
                    helper.assertTrue(
                            room >= 0, "it stopped " + room + " blocks from the least gap");
                })
                .thenSucceed();
    }

    /**
     * A mate stands on the goal of a herd path. The end of the path is no better place, so the walk
     * is over 2 blocks before the goal, and the bodies do not touch.
     */
    public static void aHerdPathToAGoalOnWhichAMateStandsEndsBeforeIt(GameTestHelper helper) {
        List<Dinosaur> herd = standingHerd(helper, 21.5);
        Dinosaur walker = herd.get(1);
        BlockPos goal = helper.absolutePos(new BlockPos(21, FLOOR_Y, 12));
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> walkHerdPath(walker, goal))
                .thenWaitUntil(() -> assertWalks(helper, walker, true))
                .thenWaitUntil(() -> assertWalks(helper, walker, false))
                .thenExecute(() -> {
                    double x = relative(helper, walker).x;
                    helper.assertTrue(x > 18, "the walker came only to " + x);
                    double gap = HerdSpacing.trunkGapOf(walker, herd.get(2));
                    helper.assertTrue(gap > 0, "it stopped " + gap + " blocks from the mate");
                })
                .thenSucceed();
    }

    /**
     * A member walks on its herd path through two mates that stand one behind the other, 0.07
     * blocks over their least gap. It pushes neither of them into the other one.
     */
    public static void aHerdPathPushesNoMateIntoAnotherOne(GameTestHelper helper) {
        List<Dinosaur> herd = standingHerd(helper, 14.5, 17.2);
        Dinosaur walker = herd.get(1);
        BlockPos goal = helper.absolutePos(new BlockPos(30, FLOOR_Y, 12));
        double[] least = {Double.POSITIVE_INFINITY};
        helper.onEachTick(() ->
                least[0] = Math.min(least[0], HerdSpacing.spareGapOf(herd.get(2), herd.get(3))));
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> walkHerdPath(walker, goal))
                .thenWaitUntil(() -> assertWalks(helper, walker, true))
                .thenWaitUntil(() -> assertWalks(helper, walker, false))
                .thenExecute(() -> {
                    double x = relative(helper, walker).x;
                    helper.assertTrue(x > 26, "the walker came only to " + x);
                    helper.assertTrue(
                            least[0] >= 0, "the mates were " + least[0] + " blocks too near");
                })
                .thenSucceed();
    }

    /**
     * A herd on the track: its leader aside, a member at x 4 that walks later, and mates that only
     * stand, in a line in front of it.
     *
     * @param mates the x of each mate
     */
    private static List<Dinosaur> standingHerd(GameTestHelper helper, double... mates) {
        LandPathGameTests.setMorning(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        List<Dinosaur> herd = new ArrayList<>();
        herd.add(hatch(helper, type, 8, 4, STRONGEST));
        herd.add(hatch(helper, type, 4, 12, 0));
        for (double x : mates) {
            Vec3 place = new Vec3(x, FLOOR_Y, 12.5);
            Dinosaur mate = HerdGameTests.hatch(helper, type, place, 0);
            mate.removeFreeWill();
            mate.setYRot(EAST);
            mate.setYBodyRot(EAST);
            herd.add(mate);
        }
        join(helper, herd);
        GroupManager.groupOf(herd.getFirst()).pinGraze(true);
        ChunkLoadWatch.guard(helper);
        return herd;
    }

    /** Gives an animal a path as the herd layer does ({@code PathAsk}). */
    private static void walkHerdPath(Dinosaur walker, BlockPos goal) {
        ((HerdMoveControl) walker.getMoveControl()).fallbackRequested(goal);
        BrainUtil.setMemory(walker, MemoryModuleType.WALK_TARGET, new WalkTarget(goal, 1.2F, 2));
    }

    private static void assertWalks(GameTestHelper helper, Dinosaur walker, boolean isWalking) {
        helper.assertTrue(
                walker.getNavigation().isInProgress() == isWalking,
                isWalking ? "it has no path yet" : "it still walks");
    }

    /**
     * Three animals on one block part. The herd area is too small for a second graze spot, so none
     * of them walks off to graze: they part only because each one leaves the bodies to which it
     * yields.
     */
    public static void threeMembersOnOneBlockSeparateWithinOneHundredTicks(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        List<Dinosaur> herd = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            herd.add(hatch(helper, type, 12, 12, 0));
        }
        join(helper, herd);
        DinoGroup group = GroupManager.groupOf(herd.getFirst());
        group.setAreaScale(1);
        group.setAreaScale(NO_SPOT_RADIUS / HerdSpacing.herdRadius(group, herd.getFirst()));
        long start = helper.getTick();
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            double room = leastRoom(herd);
            if (room >= -0.05) {
                helper.succeed();
            } else if (helper.getTick() - start > 100) {
                helper.fail("two of them still stand in each other: " + room);
            }
        });
    }

    private static double leastRoom(List<Dinosaur> herd) {
        double least = Double.POSITIVE_INFINITY;
        for (int i = 0; i < herd.size(); i++) {
            for (int j = i + 1; j < herd.size(); j++) {
                least = Math.min(least, HerdSpacing.spareGapOf(herd.get(i), herd.get(j)));
            }
        }
        return least;
    }

    // The set-up.

    /**
     * A herd of four in the middle of the track: the leader, and the three others behind it.
     *
     * @param behind the way along x to the others: 1 or -1
     */
    private static List<Dinosaur> herdFacing(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, int x, int behind) {
        List<Dinosaur> herd =
                List.of(
                        hatch(helper, type, x, 12, STRONGEST),
                        hatch(helper, type, x + 6 * behind, 8, 0),
                        hatch(helper, type, x + 6 * behind, 12, 0),
                        hatch(helper, type, x + 6 * behind, 16, 0));
        join(helper, herd);
        return herd;
    }

    private static Dinosaur hatch(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            int x,
            int z,
            double aggression) {
        return HerdGameTests.hatch(helper, type, new BlockPos(x, FLOOR_Y, z), aggression);
    }

    private static void join(GameTestHelper helper, List<Dinosaur> herd) {
        for (Dinosaur animal : herd) {
            new JoinGroup<Dinosaur>()
                    .tryStart(helper.getLevel(), animal, helper.getLevel().getGameTime());
        }
        helper.assertTrue(HerdGameTests.herdOf(herd) != null, "the animals are not one herd");
    }

    private static Vec3 relative(GameTestHelper helper, Dinosaur animal) {
        return helper.relativeVec(animal.position());
    }

    /** The journey of one herd to a place. Its animals never tire, so none lies down. */
    private static final class Trip {
        /** The leader has been at the goal when it came as near as this, in blocks. */
        private static final double AT_GOAL = 6;

        private final GameTestHelper helper;
        private final List<Dinosaur> herd;
        private final Vec3 goal;
        private final Map<Dinosaur, Vec3> starts = new HashMap<>();
        private double nearest = Double.POSITIVE_INFINITY;

        Trip(GameTestHelper helper, List<Dinosaur> herd, BlockPos goal) {
            this.helper = helper;
            this.herd = herd;
            this.goal = helper.absoluteVec(Vec3.atBottomCenterOf(goal));
        }

        private DinoGroup group() {
            return GroupManager.groupOf(herd.getFirst());
        }

        void start() {
            Dinosaur leader = GroupManager.leaderOf(group(), helper.getLevel());
            helper.assertTrue(leader != null, "the herd has no leader");
            JourneyScenes.openGround(leader);
            helper.assertTrue(
                    LeaderJourney.beginRoam(leader, goal), "the leader starts no journey");
            herd.forEach(animal -> starts.put(animal, animal.position()));
            helper.onEachTick(() -> {
                for (Dinosaur animal : herd) {
                    DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal));
                }
                nearest = Math.min(nearest, leader.position().distanceTo(goal));
            });
        }

        /**
         * Fails while the herd travels, or when the journey ended before the goal. In a wait of a
         * sequence both only make it wait on, up to the time limit of the test.
         */
        void assertOver() {
            helper.assertTrue(
                    group().state() == HerdState.GRAZE,
                    "the herd is still on its way, " + nearest + " blocks from its goal");
            helper.assertTrue(
                    nearest <= AT_GOAL, "the journey ended " + nearest + " blocks from its goal");
        }

        /** Fails while a member is nearer to its start than to the goal: it was left behind. */
        void assertAllCame() {
            starts.forEach((animal, start) -> {
                Vec3 now = animal.position();
                helper.assertTrue(
                        now.distanceTo(goal) < now.distanceTo(start),
                        animal + " did not come along, it is at " + relative(helper, animal));
            });
        }
    }

    /**
     * Watches each pair of one animal of each of two lists: no pair is under the hard minimum for
     * more than {@link #CLOSE_TICKS} ticks in a row, and no two trunks ever overlap.
     */
    private static final class PairWatch {
        /** The two herds have met when two animals came as near as this, in blocks. */
        private static final double MET = 4;

        private final GameTestHelper helper;
        private final List<Dinosaur> first;
        private final List<Dinosaur> second;
        private final int[][] close;
        private double nearest = Double.POSITIVE_INFINITY;

        /**
         * Makes the watch.
         *
         * @param second the same list for the pairs of one herd
         */
        PairWatch(GameTestHelper helper, List<Dinosaur> first, List<Dinosaur> second) {
            this.helper = helper;
            this.first = first;
            this.second = second;
            this.close = new int[first.size()][second.size()];
        }

        void check() {
            for (int i = 0; i < first.size(); i++) {
                for (int j = first == second ? i + 1 : 0; j < second.size(); j++) {
                    check(i, j);
                }
            }
        }

        private void check(int i, int j) {
            Dinosaur a = first.get(i);
            Dinosaur b = second.get(j);
            double spare = HerdSpacing.spareGapOf(a, b);
            nearest = Math.min(nearest, spare);
            // On a herd fallback path an animal passes through the mates of its own herd.
            boolean passes = first == second && (isPassing(a) || isPassing(b));
            close[i][j] = spare < 0 && !passes ? close[i][j] + 1 : 0;
            if (close[i][j] > CLOSE_TICKS) {
                helper.fail(where(a) + where(b) + "too near for too long: " + spare);
            }
            double gap = HerdSpacing.trunkGapOf(a, b);
            if (gap < 0 && !passes) {
                helper.fail(where(a) + where(b) + "the trunks overlap: " + gap);
            }
        }

        private String where(Dinosaur animal) {
            Vec3 at = relative(helper, animal);
            return String.format(
                    "%s at %.2f %.2f yaw %.0f, ",
                    animal.getType().toShortString(), at.x, at.z, animal.getYRot());
        }

        private static boolean isPassing(Dinosaur animal) {
            return ((HerdMoveControl) animal.getMoveControl()).ghostExempt();
        }

        void assertMet() {
            helper.assertTrue(nearest < MET, "no two came nearer than " + nearest + " blocks");
        }
    }
}
