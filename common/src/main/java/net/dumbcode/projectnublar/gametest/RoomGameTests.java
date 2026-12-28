package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.GrowthCurve;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount.Outcome;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdLeading;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JourneyState.Phase;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecord;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecord.Result;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RoomRecords;
import net.dumbcode.projectnublar.gametest.JourneyScenes.Crowd;
import net.dumbcode.projectnublar.gametest.RoomScenes.EdgePen;
import net.dumbcode.projectnublar.gametest.RoomScenes.Herd;
import net.dumbcode.projectnublar.gametest.RoomScenes.Pen;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the measured ground of a herd (F2.2): what a pen reads, when it is measured again,
 * and that a herd makes its journeys inside it. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The pens of the herds stand in the middle of {@link WalkScenes#FIELD} (112 by 112, flat, under
 * the open sky), so there is much more ground outside. Most have an oak fence: an adult Gallimimus
 * and an adult Velociraptor can jump it, and nothing but the rule keeps them in. Vanilla closes the
 * arena with barriers, so also the ground outside is no open land: it reads closed, or unknown when
 * the barriers stand in the first chunk that does not tick.
 *
 * <p>The tests of the measure alone use one animal with no behaviours in the small arena. Each test
 * has an environment of its own, because it sets the day time.
 */
public final class RoomGameTests {
    private static final int FLOOR_Y = RoomScenes.FLOOR_Y;
    private static final int MIDDLE = RoomScenes.MIDDLE;
    private static final int FIRST = RoomScenes.FIRST;
    private static final int LAST = RoomScenes.LAST;
    private static final int ROW = RoomScenes.ROW;

    /** The floor cells in that pen: 13 by 13. */
    private static final int SMALL_PEN = 169;

    /** A place outside the pen of the small arena. */
    private static final BlockPos OUTSIDE = new BlockPos(20, FLOOR_Y, ROW);

    /** Velociraptors are awake for 11,400 ticks from here on. */
    private static final int RAPTORS_WAKE = 8_600;

    /** The ticks between two measures of one pen: {@code room.refill_gap_ticks}. */
    private static final int REFILL_GAP = 200;

    private static final int MOST_CELLS_PER_TICK = 1_024;

    private RoomGameTests() {
        throw new AssertionError("No RoomGameTests instances");
    }

    // Journeys inside a pen.

    public static void aFencedGallimimusHerdMakesFourJourneysInsideItsPenAndNoneEndsWithNoProgress(
            GameTestHelper helper) {
        Pen pen = Pen.oak(helper, 20);
        Herd herd = new Herd(helper, EntityInit.GALLIMIMUS.get(), 5, pen);
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(herd::assertInside);
        var sequence =
                helper.startSequence()
                        .thenWaitUntil(herd::join)
                        .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, 39 * 39));
        for (int i = 0; i < 4; i++) {
            sequence.thenWaitUntil(herd::setOff)
                    .thenExecute(() -> {
                        Vec3 target = herd.target();
                        helper.assertTrue(pen.holds(target), "the target is " + target);
                        double way = target.distanceTo(herd.place(herd.leader()));
                        helper.assertTrue(way > 11, "a journey of " + way + " blocks");
                    })
                    .thenWaitUntil(() -> herd.assertPhase(Phase.NONE))
                    .thenExecute(() -> {
                        String end = HerdLeading.lastJourneyEnd(herd.leader());
                        helper.assertTrue(end.contains("ROAM journey ended ARRIVED"), end);
                    });
        }
        sequence.thenExecute(herd::end).thenSucceed();
    }

    /**
     * The measure takes about 400 ticks here, because its environment gives it 16 cells per tick.
     * The leader calls for at most 60 ticks and then looks for its way.
     */
    public static void
            aNewHerdOfAdultGallimimusInAnOakFencePenWhoseJourneyIsDueBeforeTheFirstFillTakesATargetInsideAndNoMemberJumpsOut(
                    GameTestHelper helper) {
        Pen pen = Pen.oak(helper, 26);
        Herd herd = new Herd(helper, EntityInit.GALLIMIMUS.get(), 5, pen);
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(herd::assertInside);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    herd.join();
                    herd.setOff();
                })
                .thenWaitUntil(herd::assertWalks)
                .thenExecute(() -> {
                    helper.assertTrue(
                            RoomRecords.peek(herd.leader()) == null, "the pen is measured already");
                    herd.assertWalksNear();
                })
                .thenExecuteFor(1_200, () -> {})
                .thenExecute(herd::end)
                .thenSucceed();
    }

    public static void
            aHerdOfAdultGallimimusInAMeasuredOakFencePenNeverJumpsOutOnItsRoamingJourneysIn2400Ticks(
                    GameTestHelper helper) {
        Herd herd = new Herd(helper, EntityInit.GALLIMIMUS.get(), 5, Pen.oak(helper, 15));
        ChunkLoadWatch.guard(helper);
        int[] journeys = new int[1];
        helper.onEachTick(herd::assertInside);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, 29 * 29))
                .thenExecuteFor(
                        2_400,
                        () -> {
                            if (herd.phase() == Phase.NONE) {
                                LeaderJourney.makeJourneyDue(herd.leader());
                            }
                            journeys[0] += herd.hasSetOff() ? 1 : 0;
                        })
                .thenExecute(() -> {
                    helper.assertTrue(journeys[0] >= 2, "only " + journeys[0] + " journeys");
                    herd.end();
                })
                .thenSucceed();
    }

    /** Water lies 8 blocks behind the fence. */
    public static void onAnUrgentTripTheSameHerdJumpsTheOakFence(GameTestHelper helper) {
        Pen pen = Pen.oak(helper, 10);
        Herd herd = new Herd(helper, EntityInit.GALLIMIMUS.get(), 3, pen);
        SwimLake pool = SwimLake.pit(helper, 74, 74, MIDDLE, MIDDLE, 1);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, 19 * 19))
                .thenExecute(() -> {
                    herd.assertInside();
                    herd.setThirst(20);
                })
                .thenWaitUntil(() ->
                        helper.assertFalse(
                                pen.holds(herd.place(herd.leader())), "the leader is in the pen"))
                .thenExecute(() -> {
                    herd.assertPhase(Phase.WALKING, Phase.SETTLING);
                    herd.end();
                    pool.end();
                })
                .thenSucceed();
    }

    /** A15. The next check comes at least 2,400 ticks after the one that started the journey. */
    public static void
            aRaptorPackInAClosedPenWithNoWaterMakesOneJourneyPerIntervalInsideItsPenAndNoMemberLeaves(
                    GameTestHelper helper) {
        Herd pack = new Herd(helper, EntityInit.VELOCIRAPTOR.get(), 3, Pen.oak(helper, 16));
        helper.setTime(RAPTORS_WAKE);
        ChunkLoadWatch.guard(helper);
        int[] journeys = new int[1];
        helper.onEachTick(pack::assertInside);
        helper.startSequence()
                .thenWaitUntil(pack::join)
                .thenWaitUntil(() -> pack.assertReads(Result.COMPLETE, 31 * 31))
                .thenExecute(() -> LeaderJourney.makeJourneyDue(pack.leader()))
                .thenWaitUntil(() ->
                        helper.assertTrue(pack.phase() != Phase.NONE, "the pack stays at home"))
                .thenExecute(pack::hasSetOff)
                .thenExecuteFor(2_300, () -> journeys[0] += pack.hasSetOff() ? 1 : 0)
                .thenExecute(() -> {
                    pack.assertPhase(Phase.NONE);
                    helper.assertTrue(journeys[0] == 0, "one more journey in the interval");
                    String end = HerdLeading.lastJourneyEnd(pack.leader());
                    helper.assertTrue(end.contains("ROAM journey ended ARRIVED"), end);
                    pack.end();
                })
                .thenSucceed();
    }

    // Jumps.

    /**
     * The test says that the ground is open, so the leader plans its way over the fence. A follower
     * is on a herd path over the fence too. Then the gap on the other side of the pen is closed.
     */
    public static void
            whenTheLastGapOfAnOakFencePenIsClosedDuringARoamingLegTheLeaderGivesUpItsPathWithAJumpAndNoMemberJumpsOut(
                    GameTestHelper helper) {
        Pen pen = Pen.oak(helper, 16);
        BlockPos gap = new BlockPos(MIDDLE - 16, FLOOR_Y, MIDDLE);
        helper.setBlock(gap, Blocks.AIR);
        Herd herd = new Herd(helper, EntityInit.GALLIMIMUS.get(), 3, pen);
        BlockPos goal = new BlockPos(MIDDLE + 22, FLOOR_Y, MIDDLE);
        BlockPos otherGoal = goal.north(6);
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(herd::assertInside);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> herd.assertKnows(gap.west(), true))
                .thenExecute(() -> {
                    RoomRecords.setForTest(herd.leader(), Result.OPEN);
                    Vec3 place = helper.absoluteVec(Vec3.atBottomCenterOf(goal));
                    helper.assertTrue(LeaderJourney.beginRoam(herd.leader(), place), "no journey");
                })
                .thenWaitUntil(
                        () -> helper.assertTrue(hasJump(herd.leader()), "the leader plans no jump"))
                .thenExecute(() -> {
                    Dinosaur follower = herd.follower(0);
                    walkHerdPath(follower, helper.absolutePos(otherGoal));
                    helper.assertTrue(hasJump(follower), "the follower plans no jump");

                    helper.setBlock(gap, Blocks.OAK_FENCE);

                    RoomRecord record = RoomRecords.peek(herd.leader());
                    helper.assertTrue(record != null && record.stale(), "the pen is as before");
                    helper.assertFalse(hasJump(herd.leader()), "the leader still jumps");
                    helper.assertFalse(hasJump(follower), "the follower still jumps");
                    Path again =
                            herd.leader().getNavigation().createPath(helper.absolutePos(goal), 0);
                    helper.assertTrue(again != null, "no new path to the same place");
                    helper.assertFalse(hasJump(again), "a new path to the same place has a jump");
                })
                .thenExecuteFor(600, () -> {})
                .thenExecute(() -> {
                    herd.assertReads(Result.COMPLETE, 31 * 31);
                    herd.end();
                })
                .thenSucceed();
    }

    /** Sends a follower to a place as its herd does when it is stuck: with the limits of today. */
    private static void walkHerdPath(Dinosaur follower, BlockPos goal) {
        ((HerdMoveControl) follower.getMoveControl()).fallbackRequested(goal);
        SearchControl search = SearchControl.of(follower);
        search.setJourneyLimits(goal, search.jumpRiseBlocks(), false);
        follower.getNavigation().moveTo(follower.getNavigation().createPath(goal, 0), 1);
        BrainUtil.setMemory(follower, MemoryModuleType.WALK_TARGET, new WalkTarget(goal, 1, 1));
    }

    private static boolean hasJump(Dinosaur animal) {
        return hasJump(animal.getNavigation().getPath());
    }

    /** Whether the rest of a path has a step over more than one column. */
    private static boolean hasJump(@Nullable Path path) {
        if (path == null || path.isDone()) {
            return false;
        }
        for (int i = Math.max(1, path.getNextNodeIndex()); i < path.getNodeCount(); i++) {
            BlockPos way = path.getNodePos(i).subtract(path.getNodePos(i - 1));
            if (Math.max(Math.abs(way.getX()), Math.abs(way.getZ())) > 1) {
                return true;
            }
        }
        return false;
    }

    /**
     * The field has a second storey, so it has more cells than a measure takes. The measure begins
     * in one corner and ends 9 blocks before the fence that cuts off the opposite one: it meets no
     * fence. From there one leg goes over that fence.
     */
    public static void aFenceRightBehindTheMeasuredGroundIsNotJumpedOnARoamingJourney(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        RoomScenes.addStorey(helper);
        int fence = 86;
        for (int i = fence; i < WalkScenes.FIELD_BLOCKS; i++) {
            helper.setBlock(new BlockPos(fence, FLOOR_Y, i), Blocks.OAK_FENCE);
            helper.setBlock(new BlockPos(i, FLOOR_Y, fence), Blocks.OAK_FENCE);
        }
        Herd herd = new Herd(helper, EntityInit.GALLIMIMUS.get(), 2, new Pen(helper, 3, 3, 3));
        boolean[] isUnderWay = new boolean[1];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            if (isUnderWay[0]) {
                helper.assertFalse(hasJump(herd.leader()), "the leader plans a jump");
                Vec3 place = herd.place(herd.leader());
                helper.assertFalse(place.x > fence && place.z > fence, "it is at " + place);
            }
        });
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> herd.assertReads(Result.OPEN, 0))
                .thenExecute(() -> {
                    herd.assertKnows(new BlockPos(74, FLOOR_Y, 74), true);
                    herd.assertKnows(new BlockPos(fence - 4, FLOOR_Y, fence - 4), false);
                    herd.putAt(herd.leader(), 74, 74);
                    herd.putAt(herd.follower(0), 72, 72);
                    // No height, as a journey has it: the leader walks in legs of 24 blocks.
                    Vec3 corner = helper.absoluteVec(new Vec3(105.5, FLOOR_Y, 105.5));
                    Vec3 goal = new Vec3(corner.x, Double.NaN, corner.z);
                    helper.assertTrue(LeaderJourney.beginRoam(herd.leader(), goal), "no journey");
                    isUnderWay[0] = true;
                })
                .thenWaitUntil(herd::assertWalks)
                .thenExecuteAfter(600, () -> {})
                .thenExecute(herd::end)
                .thenSucceed();
    }

    /** Triceratops do not jump. The leader is put into a second pen in the middle of a leg. */
    public static void aHerdThatDoesNotJumpMeasuresTheGroundThatItsLeaderWalksInto(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Pen first = new Pen(helper, 28, MIDDLE, 16);
        Pen second = new Pen(helper, 84, MIDDLE, 16);
        first.build(Blocks.OAK_FENCE);
        second.build(Blocks.OAK_FENCE);
        Herd herd = new Herd(helper, EntityInit.TRICERATOPS.get(), 2, first);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, 0))
                .thenExecute(() -> {
                    Vec3 goal = helper.absoluteVec(new Vec3(40, FLOOR_Y, MIDDLE));
                    helper.assertTrue(LeaderJourney.beginRoam(herd.leader(), goal), "no journey");
                })
                .thenWaitUntil(herd::assertWalks)
                .thenExecute(() -> {
                    herd.putAt(herd.leader(), 84, MIDDLE);
                    helper.assertTrue(
                            RoomRecords.peek(herd.leader()) == null, "the pen is measured already");
                })
                .thenExecuteAfter(
                        30,
                        () -> {
                            helper.assertTrue(
                                    RoomRecords.peek(herd.leader()) != null, "nobody measures");
                            herd.end();
                        })
                .thenSucceed();
    }

    /**
     * A fence from wall to wall lies between a follower and the route of its herd. The test says
     * that the ground is open, so the follower asks for a path over the fence. Other animals stand
     * before it in the line. Meanwhile a block changes in the ground.
     */
    public static void aFollowerThatWaitsForItsPathGetsNoJumpWhenTheGroundHasChanged(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        for (int x = 0; x < WalkScenes.FIELD_BLOCKS; x++) {
            helper.setBlock(new BlockPos(x, FLOOR_Y, MIDDLE + 10), Blocks.OAK_FENCE);
        }
        Pen start = new Pen(helper, 24, MIDDLE, 8);
        Herd herd = new Herd(helper, EntityInit.GALLIMIMUS.get(), 3, start);
        Dinosaur far = herd.follower(1);
        Crowd crowd = new Crowd(helper, 10);
        boolean[] hasChanged = new boolean[1];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            crowd.askForNextTick();
            helper.assertFalse(hasChanged[0] && hasJump(far), "it plans a jump");
        });
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenExecute(() -> {
                    RoomRecords.setForTest(herd.leader(), Result.OPEN);
                    herd.putAt(far, 24, MIDDLE + 20);
                    TestCleanup.countSearches(helper);
                    Vec3 goal = helper.absoluteVec(new Vec3(100, FLOOR_Y, MIDDLE));
                    helper.assertTrue(LeaderJourney.beginRoam(herd.leader(), goal), "no journey");
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                JourneyScenes.refusalsOf(far) >= 3,
                                "the follower does not ask yet"))
                .thenExecute(() -> {
                    helper.setBlock(new BlockPos(24, FLOOR_Y, MIDDLE - 10), Blocks.STONE);
                    RoomScenes.assertStale(helper, herd.leader());
                    helper.assertFalse(hasJump(far), "it has its path already");
                    hasChanged[0] = true;
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                JourneyScenes.searchesOf(far).stream()
                                        .anyMatch(outcome -> outcome != Outcome.REFUSED),
                                "it still waits"))
                .thenExecuteAfter(
                        5,
                        () -> {
                            crowd.leave();
                            herd.end();
                        })
                .thenSucceed();
    }

    // Ground that is not known.

    /**
     * Two herds stand on islands in a lake. On the bank of one lake stands a fence. The leader of
     * the other one swims to a place on its bank; the first one finds no way and stays.
     */
    public static void aNearTargetOfAnUnmeasuredPenAcrossWaterIsTakenOnlyWhenItsPathReachesIt(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Pen closed = new Pen(helper, 27, MIDDLE, 9);
        Pen open = new Pen(helper, 84, MIDDLE, 22);
        SwimLake left = island(helper, closed);
        SwimLake right = island(helper, open);
        closed.build(Blocks.OAK_FENCE);
        open.build(Blocks.OAK_FENCE);
        Herd held = new Herd(helper, EntityInit.GALLIMIMUS.get(), 2, closed);
        Herd free = new Herd(helper, EntityInit.GALLIMIMUS.get(), 2, open);
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            held.assertInside();
            free.assertInside();
            helper.assertFalse(held.leader().isInWater(), "the leader with no way swims");
        });
        helper.startSequence()
                .thenWaitUntil(() -> {
                    held.join();
                    free.join();
                })
                .thenExecute(() -> {
                    RoomRecords.setForTest(held.leader(), Result.UNKNOWN);
                    RoomRecords.setForTest(free.leader(), Result.UNKNOWN);
                })
                .thenWaitUntil(() -> {
                    held.setOff();
                    free.setOff();
                })
                .thenWaitUntil(() -> {
                    Vec3 place = free.place(free.leader());
                    double away = Math.max(Math.abs(place.x - 84.5), Math.abs(place.z - 56.5));
                    helper.assertTrue(away > 8.5, "it is " + away + " blocks from its island");
                })
                .thenWaitUntil(() -> held.assertPhase(Phase.NONE))
                .thenExecute(() -> {
                    String end = HerdLeading.lastJourneyEnd(held.leader());
                    helper.assertTrue(end.contains("NO_FIRST_LEG"), end);
                    held.end();
                    free.end();
                    left.end();
                    right.end();
                })
                .thenSucceed();
    }

    /** A lake of 17 by 17 blocks round an island of 5 by 5 in the middle of a pen. */
    private static SwimLake island(GameTestHelper helper, Pen pen) {
        SwimLake lake =
                SwimLake.pit(
                        helper,
                        pen.middleX - 8,
                        pen.middleX + 8,
                        pen.middleZ - 8,
                        pen.middleZ + 8,
                        3);
        lake.fill(
                new BlockPos(pen.middleX - 2, FLOOR_Y - 3, pen.middleZ - 2),
                new BlockPos(pen.middleX + 2, FLOOR_Y - 1, pen.middleZ + 2),
                Blocks.STONE);
        return lake;
    }

    public static void whileAPenReadsUnknownItsHerdTakesOnlyNearTargetsAndJumpsNoFence(
            GameTestHelper helper) {
        Herd herd = new Herd(helper, EntityInit.GALLIMIMUS.get(), 4, Pen.oak(helper, 25));
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(herd::assertInside);
        var sequence =
                helper.startSequence()
                        .thenWaitUntil(herd::join)
                        .thenExecute(() -> RoomRecords.setForTest(herd.leader(), Result.UNKNOWN));
        for (int i = 0; i < 4; i++) {
            sequence.thenWaitUntil(herd::setOff)
                    .thenWaitUntil(herd::assertWalks)
                    .thenExecute(() -> {
                        herd.assertReads(Result.UNKNOWN, 0);
                        herd.assertWalksNear();
                    })
                    .thenWaitUntil(() -> herd.assertPhase(Phase.NONE));
        }
        sequence.thenExecute(herd::end).thenSucceed();
    }

    public static void rightAfterAGapInThePenIsClosedTheHerdTakesOnlyNearTargetsUntilTheRefill(
            GameTestHelper helper) {
        Pen pen = Pen.oak(helper, 25);
        BlockPos gap = new BlockPos(MIDDLE - 25, FLOOR_Y, MIDDLE);
        BlockPos outside = new BlockPos(MIDDLE - 40, FLOOR_Y, MIDDLE);
        helper.setBlock(gap, Blocks.AIR);
        Herd herd = new Herd(helper, EntityInit.GALLIMIMUS.get(), 4, pen);
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(herd::assertInside);
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> herd.assertKnows(outside, true))
                .thenExecute(() -> {
                    helper.setBlock(gap, Blocks.OAK_FENCE);
                    helper.assertTrue(
                            RoomRecords.peek(herd.leader()).stale(), "the pen reads as before");
                })
                .thenWaitUntil(herd::setOff)
                .thenWaitUntil(herd::assertWalks)
                .thenExecute(() -> {
                    helper.assertTrue(
                            RoomRecords.peek(herd.leader()).stale(), "the pen is measured again");
                    herd.assertWalksNear();
                })
                .thenWaitUntil(() -> herd.assertReads(Result.COMPLETE, 49 * 49))
                .thenExecute(() -> herd.assertKnows(outside, false))
                .thenWaitUntil(() -> herd.assertPhase(Phase.NONE))
                .thenWaitUntil(herd::setOff)
                .thenExecute(() -> {
                    Vec3 target = herd.target();
                    helper.assertTrue(pen.holds(target), "the target is " + target);
                    herd.end();
                })
                .thenSucceed();
    }

    // The edge of the loaded land.

    public static void aPenHalfOutsideTheLoadedAreaReadsUnknownAndNoChunkLoads(
            GameTestHelper helper) {
        EdgePen pen = new EdgePen(helper);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    RoomRecord record = pen.record();
                    helper.assertTrue(record != null, "it is not measured");
                    helper.assertValueEqual(record.result(), Result.UNKNOWN, "the pen");
                    helper.assertValueEqual(
                            record.floorCells(), EdgePen.HALF_CELLS, "the cells that tick");
                })
                .thenExecuteFor(40, () -> {})
                .thenExecute(pen::end)
                .thenSucceed();
    }

    public static void
            whenTheRestLoadsANewFillWaitsWithinTwentyTicksAndThePenReadsClosedWithinTwoHundredForty(
                    GameTestHelper helper) {
        EdgePen pen = new EdgePen(helper);
        long[] tickedAt = new long[1];
        ServerLevel level = helper.getLevel();
        helper.startSequence()
                .thenWaitUntil(() -> {
                    RoomRecord record = pen.record();
                    helper.assertTrue(record != null, "it is not measured");
                    helper.assertValueEqual(record.result(), Result.UNKNOWN, "the pen");
                })
                .thenExecute(pen::loadRest)
                .thenWaitUntil(
                        () -> helper.assertTrue(pen.restTicks(), "the rest does not tick yet"))
                .thenExecute(() -> tickedAt[0] = level.getGameTime())
                .thenWaitUntil(() -> {
                    long waited = level.getGameTime() - tickedAt[0];
                    if (waited > 21) {
                        helper.fail("no new measure waits after " + waited + " ticks");
                    }
                    helper.assertTrue(
                            RoomRecords.isMeasureQueued(pen.animal)
                                    || pen.record().result() == Result.COMPLETE,
                            "no new measure waits");
                })
                .thenWaitUntil(() -> {
                    long waited = level.getGameTime() - tickedAt[0];
                    if (waited > 240) {
                        helper.fail("not closed after " + waited + " ticks");
                    }
                    helper.assertValueEqual(pen.record().result(), Result.COMPLETE, "the pen");
                    helper.assertValueEqual(
                            pen.record().floorCells(), EdgePen.ALL_CELLS, "the cells of the pen");
                })
                .thenExecute(pen::end)
                .thenSucceed();
    }

    // Fences.

    /** Two posts stand in the gap. A wire closes it; later a post closes a gap of one block. */
    public static void aWireStrungAcrossAPenGapMakesThePenReadClosedAfterItsNextFill(
            GameTestHelper helper) {
        Pen pen = new Pen(helper, ROW, ROW, 7);
        pen.build(Blocks.OAK_FENCE);
        BlockPos north = new BlockPos(LAST, FLOOR_Y, ROW - 2);
        BlockPos south = new BlockPos(LAST, FLOOR_Y, ROW + 2);
        BlockPos second = new BlockPos(ROW, FLOOR_Y, FIRST);
        for (int z = ROW - 1; z <= ROW + 1; z++) {
            helper.setBlock(new BlockPos(LAST, FLOOR_Y, z), Blocks.AIR);
        }
        helper.setBlock(north, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        helper.setBlock(south, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        Dinosaur animal = RoomScenes.loner(helper);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertKnows(helper, animal, OUTSIDE, true))
                .thenExecute(() -> RoomScenes.stringWires(helper, List.of(north, south)))
                .thenWaitUntil(() -> RoomScenes.assertStale(helper, animal))
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, SMALL_PEN))
                .thenExecute(() -> {
                    RoomScenes.assertKnows(helper, animal, OUTSIDE, false);
                    helper.setBlock(second, Blocks.AIR);
                })
                .thenWaitUntil(() -> RoomScenes.assertKnows(helper, animal, OUTSIDE, true))
                .thenExecute(() ->
                        helper.setBlock(second, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get()))
                .thenWaitUntil(() -> RoomScenes.assertStale(helper, animal))
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, SMALL_PEN))
                .thenExecute(animal::discard)
                .thenSucceed();
    }

    /** The path search leads through an open gate too. */
    public static void anOpenGateIsAWayOutOfAPenAndAClosedOneIsNot(GameTestHelper helper) {
        new Pen(helper, ROW, ROW, 7).build(Blocks.OAK_FENCE);
        BlockPos gate = new BlockPos(LAST, FLOOR_Y, ROW);
        BlockState closed =
                Blocks.OAK_FENCE_GATE
                        .defaultBlockState()
                        .setValue(FenceGateBlock.FACING, Direction.EAST);
        helper.setBlock(gate, closed);
        Dinosaur animal = RoomScenes.loner(helper);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, SMALL_PEN))
                .thenExecute(() -> {
                    helper.setBlock(gate, closed.setValue(FenceGateBlock.OPEN, true));
                    RoomScenes.assertStale(helper, animal);
                })
                .thenWaitUntil(() -> RoomScenes.assertKnows(helper, animal, OUTSIDE, true))
                .thenExecute(animal::discard)
                .thenSucceed();
    }

    /** The animal is young: it is so small that it has room beside the panel of the door. */
    public static void aClosedDoorClosesAPenAlsoForASmallAnimal(GameTestHelper helper) {
        new Pen(helper, ROW, ROW, 7).build(Blocks.OAK_FENCE);
        BlockState door =
                Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
        BlockPos foot = new BlockPos(LAST, FLOOR_Y, ROW);
        helper.setBlock(foot, door);
        helper.setBlock(foot.above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        Dinosaur animal = RoomScenes.loner(helper);
        animal.setGrowthFraction(0.6);
        helper.assertTrue(animal.getBbWidth() < 0.6, "it is " + animal.getBbWidth() + " wide");
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, SMALL_PEN))
                .thenExecute(animal::discard)
                .thenSucceed();
    }

    /** The east side of the pen has no fence: the world ends there. */
    public static void aPenThatEndsAtTheWorldBorderReadsClosed(GameTestHelper helper) {
        WorldStateTestEnvironment.require(helper);
        new Pen(helper, ROW, ROW, 7).build(Blocks.OAK_FENCE);
        for (int z = FIRST + 1; z < LAST; z++) {
            helper.setBlock(new BlockPos(LAST, FLOOR_Y, z), Blocks.AIR);
        }
        WorldBorder border = helper.getLevel().getWorldBorder();
        BlockPos edge = helper.absolutePos(new BlockPos(LAST, FLOOR_Y, ROW));
        border.setCenter(edge.getX() - 100, edge.getZ());
        border.setSize(200);
        Dinosaur animal = RoomScenes.loner(helper);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, SMALL_PEN))
                .thenExecute(animal::discard)
                .thenSucceed();
    }

    /** A channel of 3 blocks divides the pen. A ditch that is one block deep is floor. */
    public static void deepWaterInAPenIsCrossedButIsNoFloor(GameTestHelper helper) {
        new Pen(helper, ROW, ROW, 7).build(Blocks.OAK_FENCE);
        SwimLake channel = SwimLake.pit(helper, 7, 9, FIRST + 1, LAST - 1, 3);
        SwimLake ditch = SwimLake.pit(helper, 14, 14, FIRST + 1, LAST - 1, 1);
        Dinosaur animal = RoomScenes.loner(helper);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, SMALL_PEN - 3 * 13))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            RoomRecords.peek(animal).cells(), SMALL_PEN, "all its cells");
                    channel.end();
                    ditch.end(animal);
                })
                .thenSucceed();
    }

    public static void withThePowerOffAnIntactFenceStillClosesThePen(GameTestHelper helper) {
        List<BlockPos> posts = RoomScenes.electricPen(helper);
        Dinosaur animal = RoomScenes.loner(helper);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, SMALL_PEN))
                .thenExecute(() -> {
                    RoomScenes.assertPower(helper, posts, false);
                    RoomScenes.assertKnows(helper, animal, OUTSIDE, false);
                    animal.discard();
                })
                .thenSucceed();
    }

    public static void aPowerChangeMarksTheRecordStaleAndTheRefillReadsClosedAgain(
            GameTestHelper helper) {
        List<BlockPos> posts = RoomScenes.electricPen(helper);
        Dinosaur animal = RoomScenes.loner(helper);
        ChunkLoadWatch.guard(helper);
        int[] version = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, SMALL_PEN))
                .thenExecuteAfter(
                        REFILL_GAP / 2,
                        () -> {
                            version[0] = RoomRecords.peek(animal).version();
                            RoomScenes.assertClosed(helper, animal, SMALL_PEN);
                            BlockPos generator = posts.getFirst().west();
                            helper.setBlock(generator, BlockInit.CREATIVE_GENERATOR.get());
                        })
                .thenWaitUntil(() -> RoomScenes.assertStale(helper, animal))
                .thenWaitUntil(() -> {
                    RoomScenes.assertClosed(helper, animal, SMALL_PEN);
                    RoomScenes.assertPower(helper, posts, true);
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            RoomRecords.peek(animal).version() > version[0], "no new result");
                    animal.discard();
                })
                .thenSucceed();
    }

    /** After a reload an animal can have another step, or other leaves can hold it. */
    public static void aReloadOfTheRulesMarksTheRecordStaleAndThePenIsMeasuredAgain(
            GameTestHelper helper) {
        new Pen(helper, ROW, ROW, 7).build(Blocks.OAK_FENCE);
        Dinosaur animal = RoomScenes.loner(helper);
        ChunkLoadWatch.guard(helper);
        int[] version = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, SMALL_PEN))
                .thenExecute(() -> {
                    version[0] = RoomRecords.peek(animal).version();
                    RuleReloads.changed();
                })
                .thenExecuteAfter(1, () -> RoomScenes.assertStale(helper, animal))
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, SMALL_PEN))
                .thenExecute(() -> {
                    helper.assertTrue(
                            RoomRecords.peek(animal).version() > version[0], "no new result");
                    animal.discard();
                })
                .thenSucceed();
    }

    /**
     * A block of stone 2 high stands in the pen, and a reload gives the species a step of 3. The
     * animal takes that step 8 ticks after its last growth pass, and the reload comes right after a
     * pass. The last measure is so old that a new one may begin at once.
     */
    public static void aPenIsMeasuredWithTheNewStepAfterAReload(GameTestHelper helper) {
        new Pen(helper, ROW, ROW, 7).build(Blocks.OAK_FENCE);
        BlockPos top = new BlockPos(ROW + 4, FLOOR_Y + 2, ROW);
        BlockPos.betweenClosed(top.offset(-1, -2, -1), top.offset(1, -1, 1))
                .forEach(place -> helper.setBlock(place, Blocks.STONE));
        Dinosaur animal = RoomScenes.loner(helper);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertKnows(helper, animal, top, false))
                .thenIdle(REFILL_GAP)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                (animal.tickCount + animal.getId()) % GrowthCurve.PASS_TICKS == 0,
                                "its growth pass is not now"))
                .thenExecute(() -> RoomScenes.swapStep(helper, EntityInit.GALLIMIMUS.get(), 3))
                // With its new step it reads a ground of its own, for which it must ask.
                .thenExecuteFor(2 * GrowthCurve.PASS_TICKS, () -> RoomRecords.recordFor(animal))
                .thenExecute(() -> {
                    helper.assertTrue(animal.maxUpStep() >= 2, "it has its old step");
                    RoomScenes.assertKnows(helper, animal, top, true);
                    animal.discard();
                })
                .thenSucceed();
    }

    /**
     * A block of stone 2 high stands in the pen of a Brachiosaurus that grows a little. Its size
     * stays in the same half block of width and block of height, but its step goes from 1.5 to 2.
     */
    public static void aPenIsMeasuredAgainWhenItsAnimalGrowsIntoAHigherStep(GameTestHelper helper) {
        new Pen(helper, ROW, ROW, 7).build(Blocks.OAK_FENCE);
        BlockPos top = new BlockPos(ROW + 4, FLOOR_Y + 2, ROW);
        BlockPos.betweenClosed(top.offset(-1, -2, -1), top.offset(1, -1, 1))
                .forEach(place -> helper.setBlock(place, Blocks.STONE));
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper,
                        EntityInit.BRACHIOSAURUS.get(),
                        new BlockPos(ROW, FLOOR_Y, ROW),
                        0.763);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertKnows(helper, animal, top, false))
                .thenExecute(() -> {
                    helper.assertTrue(animal.maxUpStep() == 1.5, "its step is not 1.5");
                    int width = Mth.ceil(animal.getBbWidth() * 2);
                    int height = Mth.ceil(animal.getBbHeight());
                    animal.setGrowthFraction(0.796);
                    helper.assertTrue(animal.maxUpStep() == 2, "its step is not 2");
                    helper.assertValueEqual(
                            Mth.ceil(animal.getBbWidth() * 2), width, "its width in half blocks");
                    helper.assertValueEqual(
                            Mth.ceil(animal.getBbHeight()), height, "its height in blocks");
                })
                .thenWaitUntil(() -> RoomScenes.assertKnows(helper, animal, top, true))
                .thenExecute(animal::discard)
                .thenSucceed();
    }

    /**
     * The first animal to ask hangs in the air, as one whose land stopped to tick while it fell.
     * The other one on the ground of the pen gets the measure all the same.
     */
    public static void anAnimalInTheAirDoesNotKeepItsMateFromAMeasure(GameTestHelper helper) {
        new Pen(helper, ROW, ROW, 7).build(Blocks.OAK_FENCE);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur mate = LandPathGameTests.walker(helper, type, new BlockPos(ROW, FLOOR_Y, ROW), 1);
        Dinosaur floating =
                LandPathGameTests.walker(helper, type, new BlockPos(ROW + 2, FLOOR_Y, ROW), 1);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            floating.setNoAi(true);
                            floating.setPos(floating.position().add(0, 3, 0));
                            floating.setOnGround(false);
                            helper.assertTrue(
                                    RoomRecords.recordFor(floating) == null,
                                    "its ground is known already");
                        })
                .thenExecuteAfter(
                        5,
                        () ->
                                helper.assertTrue(
                                        RoomRecords.isMeasureQueued(floating),
                                        "the one in the air asks for nothing"))
                .thenExecuteFor(20, () -> RoomRecords.recordFor(mate))
                .thenExecute(() -> {
                    helper.assertFalse(floating.onGround(), "it has come down");
                    RoomScenes.assertClosed(helper, mate, SMALL_PEN);
                    floating.discard();
                    mate.discard();
                })
                .thenSucceed();
    }

    /** The pen has a second part. The new measure of the first part waits for 200 ticks. */
    public static void aSecondPartOfAPenIsMeasuredWhileTheFirstPartWaitsForItsNewMeasure(
            GameTestHelper helper) {
        new Pen(helper, ROW, ROW, 7).build(Blocks.OAK_FENCE);
        int wall = ROW + 3;
        for (int z = FIRST + 1; z < LAST; z++) {
            helper.setBlock(new BlockPos(wall, FLOOR_Y, z), Blocks.OAK_FENCE);
        }
        Dinosaur animal = RoomScenes.loner(helper);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, 9 * 13))
                .thenExecute(() -> {
                    helper.setBlock(new BlockPos(ROW - 3, FLOOR_Y, ROW), Blocks.STONE);
                    RoomScenes.assertStale(helper, animal);
                    BlockPos second = new BlockPos(wall + 2, FLOOR_Y, ROW);
                    animal.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(second)));
                    helper.assertTrue(RoomRecords.recordFor(animal) == null, "it is known already");
                })
                .thenExecuteAfter(
                        20,
                        () -> {
                            RoomScenes.assertClosed(helper, animal, 3 * 13);
                            animal.discard();
                        })
                .thenSucceed();
    }

    /**
     * Its environment gives a measure 16 cells per tick, so each one takes more than 10 ticks, and
     * the block changes in each of them.
     */
    public static void aBlockThatMovesAllTheTimeCausesOneMeasurePerTwoHundredTicks(
            GameTestHelper helper) {
        new Pen(helper, ROW, ROW, 7).build(Blocks.OAK_FENCE);
        BlockPos place = new BlockPos(ROW + 3, FLOOR_Y, ROW);
        Dinosaur animal = RoomScenes.loner(helper);
        ChunkLoadWatch.guard(helper);
        int[] ticks = new int[1];
        int[] cells = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, SMALL_PEN))
                .thenExecuteFor(
                        2 * REFILL_GAP,
                        () -> {
                            cells[0] += RoomRecords.cellsOfLastTick(helper.getLevel());
                            boolean isUp = ticks[0]++ / 4 % 2 == 0;
                            helper.setBlock(place, isUp ? Blocks.STONE : Blocks.AIR);
                        })
                .thenExecute(() -> {
                    helper.assertTrue(cells[0] >= SMALL_PEN, "no new measure");
                    // Each new cell counts once, and each of the 52 sides at the fence 8 times.
                    // The block adds up to 62. Two measures fit, and three do not.
                    int most = 3 * (SMALL_PEN - 1 + 8 * 52) - 1;
                    helper.assertTrue(cells[0] <= most, cells[0] + " cells in 400 ticks");
                    animal.discard();
                })
                .thenSucceed();
    }

    /** A block of the wall goes and comes every 10 ticks, as in a pen with a piston door. */
    public static void aBlockSetInThePenWallMarksTheRecordStaleAndOneRefillRunsPerTwoHundredTicks(
            GameTestHelper helper) {
        new Pen(helper, ROW, ROW, 7).build(Blocks.OAK_FENCE);
        BlockPos place = new BlockPos(LAST, FLOOR_Y, ROW);
        Dinosaur animal = RoomScenes.loner(helper);
        ChunkLoadWatch.guard(helper);
        List<Long> measures = new ArrayList<>();
        int[] ticks = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> RoomScenes.assertClosed(helper, animal, SMALL_PEN))
                .thenExecuteFor(
                        1_050,
                        () -> {
                            RoomRecord record = RoomRecords.peek(animal);
                            if (measures.isEmpty() || measures.getLast() != record.measuredAt()) {
                                measures.add(record.measuredAt());
                            }
                            if (ticks[0]++ % 10 == 0) {
                                boolean isOpen = helper.getBlockState(place).isAir();
                                helper.setBlock(place, isOpen ? Blocks.OAK_FENCE : Blocks.AIR);
                                helper.assertTrue(record.stale(), "the pen reads as before");
                            }
                        })
                .thenExecute(() -> {
                    for (int i = 1; i < measures.size(); i++) {
                        long gap = measures.get(i) - measures.get(i - 1);
                        helper.assertTrue(gap >= REFILL_GAP, "only " + gap + " ticks between two");
                    }
                    helper.assertTrue(
                            measures.size() == 6, "there were " + measures.size() + " measures");
                    animal.discard();
                })
                .thenSucceed();
    }

    /**
     * The ground that a test sets stays, also when a measure runs in that moment. Its environment
     * gives a measure 16 cells per tick.
     */
    public static void aMeasureThatRunsDoesNotReplaceTheGroundThatATestSets(GameTestHelper helper) {
        new Pen(helper, ROW, ROW, 7).build(Blocks.OAK_FENCE);
        Dinosaur animal = RoomScenes.loner(helper);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertTrue(
                            RoomRecords.recordFor(animal) == null, "it was measured in one tick");
                    helper.assertTrue(
                            RoomRecords.cellsOfLastTick(helper.getLevel()) > 0, "no measure runs");
                })
                .thenExecute(() -> RoomRecords.setForTest(animal, Result.OPEN))
                .thenExecuteAfter(
                        40,
                        () -> {
                            RoomRecord record = RoomRecords.peek(animal);
                            helper.assertTrue(record != null, "nothing is known");
                            helper.assertValueEqual(record.result(), Result.OPEN, "the pen");
                            animal.discard();
                        })
                .thenSucceed();
    }

    // The cost.

    /** Five animals of five sizes ask in one tick, and each measure takes the whole field. */
    public static void noTickFillsMoreThanOneThousandTwentyFourCells(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        List<Dinosaur> animals = new ArrayList<>();
        List<EntityType<? extends Dinosaur>> types =
                List.of(
                        EntityInit.GALLIMIMUS.get(),
                        EntityInit.VELOCIRAPTOR.get(),
                        EntityInit.TRICERATOPS.get(),
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        EntityInit.BRACHIOSAURUS.get());
        for (int i = 0; i < types.size(); i++) {
            BlockPos place = new BlockPos(16 + 20 * i, FLOOR_Y, MIDDLE);
            animals.add(LandPathGameTests.walker(helper, types.get(i), place, 1));
        }
        ChunkLoadWatch.guard(helper);
        int[] most = new int[1];
        int[] sum = new int[1];
        helper.onEachTick(() -> {
            int cells = RoomRecords.cellsOfLastTick(helper.getLevel());
            most[0] = Math.max(most[0], cells);
            sum[0] += cells;
            helper.assertTrue(cells <= MOST_CELLS_PER_TICK, "a tick took " + cells + " cells");
        });
        helper.startSequence()
                .thenWaitUntil(() -> {
                    int known = 0;
                    for (Dinosaur animal : animals) {
                        known += RoomRecords.recordFor(animal) == null ? 0 : 1;
                    }
                    helper.assertTrue(known == animals.size(), "only " + known + " are measured");
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(most[0] > 1_000, "at most " + most[0] + " cells");
                            helper.assertTrue(sum[0] > 55_000, "in all " + sum[0] + " cells");
                            animals.forEach(Dinosaur::discard);
                        })
                .thenSucceed();
    }

    /** They all stand on magma, where a measure finds no place to begin. */
    public static void theBeginsOfManyMeasuresCountForTheLimitOfATick(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        int rows = 6;
        int inRow = 10;
        BlockPos first = new BlockPos(20, FLOOR_Y, 20);
        BlockPos.betweenClosed(first.offset(-2, -1, -2), first.offset(4 * inRow, -1, 4 * rows))
                .forEach(place -> helper.setBlock(place, Blocks.MAGMA_BLOCK));
        List<Dinosaur> animals = new ArrayList<>();
        for (int i = 0; i < rows * inRow; i++) {
            BlockPos place = first.offset(4 * (i % inRow), 0, 4 * (i / inRow));
            animals.add(LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), place, 1));
        }
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                animals.stream().allMatch(Dinosaur::onGround), "one falls still"))
                .thenExecute(() -> animals.forEach(RoomRecords::recordFor))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    animals.stream().anyMatch(RoomRecords::isMeasureQueued),
                                    "one tick looked for the ground of all");
                            int cells = RoomRecords.cellsOfLastTick(helper.getLevel());
                            helper.assertTrue(
                                    cells > 0 && cells <= MOST_CELLS_PER_TICK,
                                    "a tick took " + cells + " cells");
                        })
                .thenExecuteAfter(
                        20,
                        () -> {
                            helper.assertTrue(
                                    animals.stream().noneMatch(RoomRecords::isMeasureQueued),
                                    "a measure still waits");
                            animals.forEach(Dinosaur::discard);
                        })
                .thenSucceed();
    }

    // Grazing.

    /**
     * The walls are of glass, as for visitors. The test of the straight way to a spot goes in steps
     * of one block, and with the body of a Gallimimus such a step goes over a pane. The herd area
     * has a radius of 19 blocks, and the pen ends after 9.
     */
    public static void everyMemberOfAFencedHerdFindsAGrazeSpotInThePen(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Pen pen = new Pen(helper, MIDDLE, MIDDLE, 10);
        pen.buildOfPanes(Blocks.GLASS_PANE);
        Herd herd = new Herd(helper, EntityInit.GALLIMIMUS.get(), 12, pen);
        boolean[] isMeasured = new boolean[1];
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            herd.assertInside();
            for (Dinosaur member : herd.animals()) {
                Vec3 spot = isMeasured[0] ? herd.spotOf(member) : null;
                helper.assertTrue(spot == null || pen.holds(spot), "a spot at " + spot);
            }
        });
        helper.startSequence()
                .thenWaitUntil(herd::join)
                .thenWaitUntil(() -> {
                    for (Dinosaur member : herd.animals()) {
                        RoomScenes.assertClosed(helper, member, 19 * 19);
                    }
                })
                // A spot can be older than the measure. Once per second each member looks.
                .thenExecuteAfter(21, () -> isMeasured[0] = true)
                .thenExecuteAfter(200, () -> {})
                .thenWaitUntil(() -> {
                    for (Dinosaur follower : herd.followers()) {
                        helper.assertTrue(herd.spotOf(follower) != null, "a member has no spot");
                    }
                })
                .thenExecute(herd::end)
                .thenSucceed();
    }
}
