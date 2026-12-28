package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.FencePower;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFence;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount.Outcome;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BendBrake;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MoveOperation;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.world.FenceReports;
import net.dumbcode.projectnublar.world.SearchAdmission;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the new path that an animal asks when its way changes, and of the reports of a fence
 * (F2.2). Run a test with {@code /test run projectnublar:<name>}, where the name is the method name
 * in lower case.
 *
 * <p>The animals have no behaviours, so they go only where the test sends them, and each new path
 * is one that the navigation asked itself. Each test has an environment of its own, because it
 * watches that no chunk loads. In those of the tests about refused searches only 4 searches run in
 * a tick, as in a normal world.
 */
public final class ReplanGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int STAND_TICKS = LandPathGameTests.STAND_TICKS;

    /** The rows between the two side walls of an arena. */
    private static final int FIRST_ROW = 1;

    private static final int LAST_ROW = 22;

    /** An animal on its way comes through a new gap within so many ticks. */
    private static final int GAP_TICKS = 40;

    /** The least ticks from one new path of an animal to the next one. */
    private static final int PLAN_GAP_TICKS = 21;

    /** So long after a new path that found no way there is no other one to that goal. */
    private static final int FAILED_TICKS = 40;

    /** The time between two fallback paths of one herd member. */
    private static final int FALLBACK_TICKS = 60;

    /** A new herd has its leader by then. Before that a change of the leader ends its walk. */
    private static final int SETTLE_TICKS = 3;

    /** The searches of one tick in the environments of the tests about refusals. */
    private static final int PLACES = 4;

    // The fence stands at one x, from the wall of the arena on. The way round it leads along it to
    // its other end, and back behind it. Stone closes the land round that way: it has fewer places
    // than a search looks at.

    private static final int FENCE_X = 12;
    private static final int LAND_FIRST_X = 7;
    private static final int LAND_LAST_X = 18;
    private static final int LAND_LAST_Z = 16;

    /** Blocks in a Low Security post column. */
    private static final int POST_HEIGHT = 3;

    private static final BlockPos FIRST_POST = new BlockPos(FENCE_X, FLOOR_Y, FIRST_ROW);
    private static final BlockPos LAST_POST = new BlockPos(FENCE_X, FLOOR_Y, 11);

    /** The middle of the run between the two posts. */
    private static final BlockPos MIDDLE_WIRE = new BlockPos(FENCE_X, FLOOR_Y, 6);

    private static final BlockPos BEFORE_FENCE = new BlockPos(10, FLOOR_Y, 2);
    private static final BlockPos BEHIND_FENCE = new BlockPos(16, FLOOR_Y, 2);

    // A free way through the arena, from west to east.

    private static final BlockPos WEST = new BlockPos(3, FLOOR_Y, 12);
    private static final BlockPos EAST = new BlockPos(20, FLOOR_Y, 12);

    // A fence row across open ground, which appears ahead of six routes from north to south.

    private static final int ROW_FIRST_X = 40;
    private static final int ROW_LAST_X = 69;
    private static final int ROW_Z = 50;
    private static final int BLOCKS_TO_ROW = 30;

    /** A guess: just behind the row, and within the 35 blocks that a search reaches. */
    private static final int ROUTE_BLOCKS = BLOCKS_TO_ROW + 4;

    private ReplanGameTests() {
        throw new AssertionError("No ReplanGameTests instances");
    }

    // The mark and the ask.

    /** The trapdoor lies beside the way, so both paths are free. */
    public static void aTrapdoorTurnedOnTheRouteMarksItAndAFlowerPlacedOnItDoesNot(
            GameTestHelper helper) {
        BlockPos trapdoor = new BlockPos(12, FLOOR_Y, 14);
        BlockState closed = Blocks.OAK_TRAPDOOR.defaultBlockState();
        helper.setBlock(trapdoor, closed);
        Walker walker = new Walker(helper, EntityInit.VELOCIRAPTOR.get(), WEST);
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walker.walkTo(EAST))
                .thenExecuteAfter(2, () -> helper.setBlock(new BlockPos(12, 1, 10), Blocks.POPPY))
                .thenExecuteAfter(
                        5,
                        () -> {
                            walker.assertKeepsPath();
                            walker.assertSearches(Map.of(Outcome.FOUND, 1));
                            helper.setBlock(trapdoor, closed.setValue(TrapDoorBlock.OPEN, true));
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            walker.assertNewPathTo(EAST);
                            walker.assertSearches(Map.of(Outcome.FOUND, 2));
                            end(walker);
                        })
                .thenSucceed();
    }

    /** The stone lies on the way itself. */
    public static void theBlockChangeItselfStartsNoSearch(GameTestHelper helper) {
        Walker walker = new Walker(helper, EntityInit.VELOCIRAPTOR.get(), WEST);
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walker.walkTo(EAST))
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.setBlock(new BlockPos(12, FLOOR_Y, 12), Blocks.STONE);
                            walker.assertKeepsPath();
                            walker.assertSearches(Map.of(Outcome.FOUND, 1));
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            walker.assertNewPathTo(EAST);
                            walker.assertSearches(Map.of(Outcome.FOUND, 2));
                            end(walker);
                        })
                .thenSucceed();
    }

    /** Nine stones beside the way and a hole in a fence, for two animals. */
    public static void tenChangesInOneTickGiveOneReportPerAnimal(GameTestHelper helper) {
        placeFence(helper, new BlockPos(4, FLOOR_Y, 17), new BlockPos(18, FLOOR_Y, 17));
        List<Walker> walkers =
                List.of(
                        new Walker(helper, EntityInit.VELOCIRAPTOR.get(), WEST),
                        new Walker(helper, EntityInit.VELOCIRAPTOR.get(), WEST.north(3)));
        Heard heard = new Heard(helper);
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            walkers.get(0).walkTo(EAST);
                            walkers.get(1).walkTo(EAST.north(3));
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            heard.clear();
                            for (int x = 8; x <= 16; x++) {
                                helper.setBlock(new BlockPos(x, FLOOR_Y, 15), Blocks.STONE);
                            }
                            breakFence(helper, new BlockPos(11, FLOOR_Y, 17), 10);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertValueEqual(heard.calls, 1, "the calls of the listener");
                            for (Walker walker : walkers) {
                                walker.assertSearches(Map.of(Outcome.FOUND, 2));
                            }
                        })
                .thenExecuteAfter(
                        PLAN_GAP_TICKS + 5,
                        () -> {
                            for (Walker walker : walkers) {
                                walker.assertSearches(Map.of(Outcome.FOUND, 2));
                            }
                            end(walkers.toArray(Walker[]::new));
                        })
                .thenSucceed();
    }

    /** The first change is answered at the next tick, the second one 5 ticks later has to wait. */
    public static void afterANewPathTheNextOneWaitsTwentyOneTicks(GameTestHelper helper) {
        Walker walker = new Walker(helper, EntityInit.VELOCIRAPTOR.get(), WEST);
        long[] changed = new long[1];
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walker.walkTo(EAST))
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.setBlock(new BlockPos(17, FLOOR_Y, 15), Blocks.STONE);
                            changed[0] = helper.getLevel().getGameTime();
                        })
                .thenExecuteAfter(
                        5, () -> helper.setBlock(new BlockPos(17, FLOOR_Y, 16), Blocks.STONE))
                .thenExecuteAfter(
                        PLAN_GAP_TICKS + 5,
                        () -> {
                            List<Long> times = walker.searchTimes(Outcome.FOUND);
                            helper.assertValueEqual(times.size(), 3, "the searches");
                            helper.assertValueEqual(
                                    times.get(1) - changed[0], 1L, "ticks to the first answer");
                            helper.assertValueEqual(
                                    times.get(2) - times.get(1),
                                    (long) PLAN_GAP_TICKS,
                                    "ticks to the second answer");
                            end(walker);
                        })
                .thenSucceed();
    }

    /**
     * Walls close the goal while the animal walks to it. From then on a stone beside its way comes
     * and goes in each tick.
     */
    public static void aFailedReplacementKeepsTheOldPathAndAsksNoSecondOneForFortyTicks(
            GameTestHelper helper) {
        BlockPos start = new BlockPos(5, FLOOR_Y, 12);
        BlockPos goal = start.east(28);
        BlockPos stone = new BlockPos(24, FLOOR_Y, 16);
        Walker walker = new Walker(helper, EntityInit.VELOCIRAPTOR.get(), start);
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walker.walkTo(goal))
                .thenExecuteAfter(2, () -> wallIn(helper, goal))
                .thenExecuteFor(
                        FAILED_TICKS + 5,
                        () -> {
                            boolean isThere = helper.getBlockState(stone).is(Blocks.STONE);
                            helper.setBlock(stone, isThere ? Blocks.AIR : Blocks.STONE);
                            walker.assertKeepsPath();
                        })
                .thenExecute(() -> {
                    List<Long> times = walker.searchTimes(Outcome.PARTIAL);
                    helper.assertValueEqual(times.size(), 2, "the searches that failed");
                    helper.assertValueEqual(
                            times.get(1) - times.get(0),
                            (long) FAILED_TICKS,
                            "ticks between the two");
                    walker.assertSearches(Map.of(Outcome.FOUND, 1, Outcome.PARTIAL, 2));
                    double x = LandPathGameTests.relative(helper, walker.animal).x;
                    helper.assertTrue(x > start.getX() + 3, "it did not walk on, but is at x " + x);
                    end(walker);
                })
                .thenSucceed();
    }

    /** On its way the animal looks for a path to another place, but it does not go there. */
    public static void aSearchToAnotherPlaceDoesNotChangeTheGoalOfTheNewPath(
            GameTestHelper helper) {
        Walker walker = new Walker(helper, EntityInit.VELOCIRAPTOR.get(), WEST);
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walker.walkTo(EAST))
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(
                                    walker.look(new BlockPos(6, FLOOR_Y, 4)) != null,
                                    "no way to the other place");
                            helper.setBlock(new BlockPos(12, FLOOR_Y, 14), Blocks.STONE);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            walker.assertNewPathTo(EAST);
                            end(walker);
                        })
                .thenSucceed();
    }

    /** It looks twice for a path to another place, and it stays on its way both times. */
    public static void aSecondLookAtAnotherPlaceGivesNoPathToTheOldGoal(GameTestHelper helper) {
        BlockPos other = new BlockPos(6, FLOOR_Y, 4);
        Walker walker = new Walker(helper, EntityInit.VELOCIRAPTOR.get(), WEST);
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walker.walkTo(EAST))
                .thenExecuteAfter(
                        2,
                        () -> {
                            for (int i = 0; i < 2; i++) {
                                Path path = walker.look(other);
                                helper.assertTrue(path != null, "no way to the other place");
                                helper.assertValueEqual(
                                        path.getTarget(),
                                        helper.absolutePos(other),
                                        "the goal of the path of look " + (i + 1));
                            }
                            walker.assertKeepsPath();
                            end(walker);
                        })
                .thenSucceed();
    }

    /**
     * The search for the new path to the old goal is refused, and in the same tick the animal wants
     * to go elsewhere. The new goal takes the place in the line, and the old one gets no search.
     */
    public static void aWalkToANewGoalTakesThePlaceOfTheNewPathToTheOldOne(GameTestHelper helper) {
        BlockPos newGoal = new BlockPos(12, FLOOR_Y, 4);
        Walker walker = new Walker(helper, EntityInit.VELOCIRAPTOR.get(), WEST);
        Crowd crowd = new Crowd(helper, 1);
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walker.walkTo(EAST))
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.setBlock(new BlockPos(12, FLOOR_Y, 14), Blocks.STONE);
                            crowd.askForNextTick();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            walker.assertSearches(Map.of(Outcome.FOUND, 1, Outcome.REFUSED, 1));
                            helper.assertTrue(walker.look(newGoal) == null, "it was not refused");
                            walker.assertKeepsPath();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            Path path = walker.look(newGoal);
                            helper.assertTrue(
                                    path != null && path.canReach(), "no way to the new goal");
                            walker.assertSearches(Map.of(Outcome.FOUND, 2, Outcome.REFUSED, 2));
                            end(walker);
                        })
                .thenSucceed();
    }

    /** Vanilla searches in the tick of the change, and nothing of the mod counts it. */
    public static void aCowStillRecomputesAsInVanilla(GameTestHelper helper) {
        Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, WEST);
        Path[] first = new Path[1];
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            Path path =
                                    cow.getNavigation()
                                            .createPath(helper.absolutePos(WEST.east(10)), 0);
                            helper.assertTrue(
                                    path != null && cow.getNavigation().moveTo(path, 1),
                                    "the cow does not walk");
                            first[0] = path;
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.setBlock(WEST.east(5), Blocks.STONE);
                            Path path = cow.getNavigation().getPath();
                            helper.assertTrue(
                                    path != null && path != first[0],
                                    "it has no new path in the tick of the change");
                            cow.discard();
                        })
                .thenSucceed();
    }

    // Fences on the way.

    public static void
            cutTheWiresInFrontOfARaptorThatWalksRoundAFenceAndItComesThroughWithinFortyTicks(
                    GameTestHelper helper) {
        placeFence(helper, FIRST_POST, LAST_POST);
        comesThrough(helper, () -> breakFence(helper, MIDDLE_WIRE, 10));
    }

    /** The post in the middle holds two runs, and they go with it. */
    public static void
            aPostRemovedInFrontOfARaptorThatWalksRoundAFenceLetsItThroughWithinFortyTicks(
                    GameTestHelper helper) {
        placeFence(helper, FIRST_POST, MIDDLE_WIRE, LAST_POST);
        comesThrough(helper, () -> helper.setBlock(MIDDLE_WIRE, Blocks.AIR));
    }

    /** A command takes the blocks with the wires, and cuts none of them. */
    public static void
            wireBlocksTakenByACommandBeforeARaptorThatWalksRoundAFenceLetItThroughWithinFortyTicks(
                    GameTestHelper helper) {
        placeFence(helper, FIRST_POST, LAST_POST);
        comesThrough(
                helper,
                () -> {
                    for (int row = 0; row < POST_HEIGHT; row++) {
                        for (int side = -1; side <= 1; side++) {
                            helper.setBlock(MIDDLE_WIRE.offset(0, row, side), Blocks.AIR);
                        }
                    }
                });
    }

    /**
     * Opens the fence when the animal is near the middle of it, on its way to its far end. It must
     * get a new path: through a wide gap it also cuts across to a later place of the old one.
     */
    private static void comesThrough(GameTestHelper helper, Runnable opens) {
        Walker walker = beforeTheFence(helper);
        long[] opened = new long[1];
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walksRound(helper, walker))
                .thenWaitUntil(() -> assertPast(helper, walker, 3.7))
                .thenExecute(() -> {
                    opens.run();
                    opened[0] = helper.getTick();
                })
                .thenExecuteAfter(3, () -> walker.assertNewPathTo(BEHIND_FENCE))
                .thenWaitUntil(() -> {
                    Vec3 place = LandPathGameTests.relative(helper, walker.animal);
                    helper.assertTrue(place.x > FENCE_X + 1, "it is only at " + place);
                })
                .thenExecute(() -> {
                    long ticks = helper.getTick() - opened[0];
                    helper.assertTrue(ticks <= GAP_TICKS, "it came through after " + ticks);
                    Vec3 place = LandPathGameTests.relative(helper, walker.animal);
                    helper.assertTrue(place.z < 9, "it went round, to " + place);
                    end(walker);
                })
                .thenSucceed();
    }

    /** The mound of stone beside the fence is the step from which the animal can jump over it. */
    public static void withThePowerOffARaptorAtALowFenceWithATakeOffStepJumpsItWithinFortyTicks(
            GameTestHelper helper) {
        placeFence(helper, FIRST_POST, LAST_POST);
        fill(helper, FENCE_X - 2, FENCE_X - 1, 1, 7, 8, Blocks.STONE);
        Walker walker = beforeTheFence(helper);
        Power power = new Power(helper, FIRST_POST, LAST_POST);
        long[] off = new long[1];
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> power.set(300))
                .thenExecuteAfter(1, () -> walksRound(helper, walker))
                .thenWaitUntil(() -> {
                    power.set(300);
                    assertPast(helper, walker, 5.3);
                })
                .thenExecute(() -> {
                    power.assertIs(true);
                    helper.assertFalse(isJumping(walker.animal), "it jumps with the power on");
                    power.set(0);
                    power.assertIs(false);
                    off[0] = helper.getTick();
                })
                .thenWaitUntil(
                        () -> helper.assertTrue(isJumping(walker.animal), "it does not jump"))
                .thenExecute(() -> {
                    long ticks = helper.getTick() - off[0];
                    helper.assertTrue(ticks <= GAP_TICKS, "it jumped after " + ticks);
                })
                .thenWaitUntil(() -> {
                    Vec3 place = LandPathGameTests.relative(helper, walker.animal);
                    helper.assertTrue(place.x > FENCE_X + 1, "it is only at " + place);
                    helper.assertTrue(place.z < 10, "it went round, to " + place);
                })
                .thenExecute(() -> end(walker))
                .thenSucceed();
    }

    /** The fence goes from wall to wall, and there is no step to jump from. */
    public static void withThePowerOffAnIntactFenceThatIsTooHighStaysClosedAndTheRaptorStays(
            GameTestHelper helper) {
        BlockPos middle = new BlockPos(FENCE_X, FLOOR_Y, 12);
        BlockPos last = new BlockPos(FENCE_X, FLOOR_Y, LAST_ROW);
        placeFence(helper, FIRST_POST, middle, last);
        Walker walker =
                new Walker(helper, EntityInit.VELOCIRAPTOR.get(), new BlockPos(3, FLOOR_Y, 7));
        BlockPos goal = new BlockPos(18, FLOOR_Y, 7);
        Power power = new Power(helper, FIRST_POST, middle, last);
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> power.set(300))
                .thenExecuteAfter(
                        1,
                        () -> {
                            power.assertIs(true);
                            helper.assertFalse(walker.ask(goal).canReach(), "there is a way");
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            walker.assertSearches(Map.of(Outcome.PARTIAL, 1));
                            power.set(0);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            power.assertIs(false);
                            // The power is a change of the fence, and the answer is still no.
                            walker.assertSearches(Map.of(Outcome.PARTIAL, 2));
                            walker.assertKeepsPath();
                        })
                .thenExecuteFor(
                        120,
                        () -> {
                            Vec3 place = LandPathGameTests.relative(helper, walker.animal);
                            helper.assertTrue(place.x < FENCE_X, "it is out, at " + place);
                            helper.assertFalse(isJumping(walker.animal), "it jumps");
                        })
                .thenExecute(() -> {
                    Vec3 place = LandPathGameTests.relative(helper, walker.animal);
                    helper.assertTrue(place.x > FENCE_X - 3, "it is not at the fence: " + place);
                    helper.assertFalse(walker.ask(goal).canReach(), "there is a way now");
                    end(walker);
                })
                .thenSucceed();
    }

    private static Walker beforeTheFence(GameTestHelper helper) {
        closeLand(helper, LAND_FIRST_X, LAND_LAST_X, FIRST_ROW, LAND_LAST_Z);
        return new Walker(helper, EntityInit.VELOCIRAPTOR.get(), BEFORE_FENCE);
    }

    private static void walksRound(GameTestHelper helper, Walker walker) {
        Path path = walker.walkTo(BEHIND_FENCE);
        helper.assertTrue(
                path.getNodeCount() > 15, "the way has only " + path.getNodeCount() + " places");
    }

    private static void assertPast(GameTestHelper helper, Walker walker, double z) {
        Vec3 place = LandPathGameTests.relative(helper, walker.animal);
        helper.assertTrue(place.x < FENCE_X && place.z > z, "it is at " + place);
    }

    // The reports of a fence.

    /** The power of a fed post lasts 10 ticks. */
    public static void aPowerChangeReportsEachWireOfTheRun(GameTestHelper helper) {
        placeFence(helper, FIRST_POST, LAST_POST);
        Power power = new Power(helper, FIRST_POST);
        Heard heard = new Heard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            heard.clear();
                            power.set(100);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            power.assertIs(true);
                            heard.assertPlaces(rows(0, 1, 2), "with the power on");
                            heard.clear();
                        })
                .thenWaitUntil(() -> power.assertIs(false))
                .thenExecuteAfter(1, () -> heard.assertPlaces(rows(0, 1, 2), "with the power off"))
                .thenSucceed();
    }

    /**
     * Three posts in a row have energy, and the middle one runs empty and fills again. That happens
     * all the time in a long fence. Then the first and the middle post run empty in one tick: only
     * the run between them loses its power.
     */
    public static void aPostThatRunsEmptyBetweenFedPostsReportsNothing(GameTestHelper helper) {
        placeFence(helper, FIRST_POST, MIDDLE_WIRE, LAST_POST);
        Power all = new Power(helper, FIRST_POST, MIDDLE_WIRE, LAST_POST);
        Power middle = new Power(helper, MIDDLE_WIRE);
        Set<BlockPos> firstRun = rows(0, 1, 2);
        firstRun.removeIf(pos -> pos.getZ() > MIDDLE_WIRE.getZ());
        Heard heard = new Heard(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> all.set(300))
                .thenExecuteAfter(
                        2,
                        () -> {
                            all.assertIs(true);
                            heard.clear();
                            middle.set(0);
                            middle.assertIs(false);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            heard.assertPlaces(Set.of(), "after the post ran empty");
                            middle.set(300);
                            middle.assertIs(true);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            heard.assertPlaces(Set.of(), "after the post filled again");
                            new Power(helper, FIRST_POST, MIDDLE_WIRE).set(0);
                        })
                .thenExecuteAfter(
                        1, () -> heard.assertPlaces(firstRun, "after both its posts ran empty"))
                .thenSucceed();
    }

    /** Only the bottom row is cut. The two others still feed the far post. */
    public static void aWireCutBetweenTwoPolesThatKeepTheirEnergyReportsTheRun(
            GameTestHelper helper) {
        placeFence(helper, FIRST_POST, LAST_POST);
        Power power = new Power(helper, FIRST_POST, LAST_POST);
        Heard heard = new Heard(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> power.set(300))
                .thenExecuteAfter(
                        2,
                        () -> {
                            heard.clear();
                            breakFence(helper, MIDDLE_WIRE, 1);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            power.assertIs(true);
                            heard.assertPlaces(rows(0), "after the cut");
                        })
                .thenSucceed();
    }

    /** An animal that touches the fence far from the cut gets no shock in that tick any more. */
    public static void aCutWireTakesThePowerOfItsWholeRunInTheSameTick(GameTestHelper helper) {
        placeFence(helper, FIRST_POST, LAST_POST);
        Power power = new Power(helper, FIRST_POST, LAST_POST);
        BlockPos farWire = FIRST_POST.south(2);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> power.set(300))
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(hasPower(helper, farWire), "no power at all");
                            breakFence(helper, MIDDLE_WIRE, 1);
                            helper.assertBlockPresent(BlockInit.ELECTRIC_FENCE.get(), farWire);
                            helper.assertFalse(hasPower(helper, farWire), "power after the cut");
                        })
                .thenSucceed();
    }

    private static boolean hasPower(GameTestHelper helper, BlockPos wire) {
        return FencePower.isPowered(helper.getLevel(), helper.absolutePos(wire));
    }

    /** The block of one wire goes, so the rest of its run has no power any more. */
    public static void aWireBlockTakenByACommandReportsItsRun(GameTestHelper helper) {
        placeFence(helper, FIRST_POST, LAST_POST);
        Heard heard = new Heard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            heard.clear();
                            helper.setBlock(MIDDLE_WIRE.above(), Blocks.AIR);
                        })
                .thenExecuteAfter(1, () -> heard.assertPlaces(rows(1), "after the command"))
                .thenSucceed();
    }

    /** A post with no wires stands apart from the fence. */
    public static void aFenceThatIsStrungAndAPostThatIsRemovedReportEachOfTheirBlocks(
            GameTestHelper helper) {
        BlockPos lone = new BlockPos(18, FLOOR_Y, 18);
        Set<BlockPos> places = rows(0, 1, 2);
        for (int row = 0; row < POST_HEIGHT; row++) {
            places.add(lone.above(row));
        }
        Heard heard = new Heard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            placeFence(helper, FIRST_POST, LAST_POST);
                            helper.setBlock(lone, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            heard.assertPlaces(places, "after the fence was strung");
                            heard.clear();
                            helper.setBlock(LAST_POST.above(), Blocks.AIR);
                            helper.setBlock(lone.above(), Blocks.AIR);
                        })
                .thenExecuteAfter(1, () -> heard.assertPlaces(places, "after both were removed"))
                .thenSucceed();
    }

    /** Each block of the fence reads its own saved data again. */
    public static void aLoadOfAFenceReportsNothing(GameTestHelper helper) {
        placeFence(helper, FIRST_POST, LAST_POST);
        Heard heard = new Heard(helper);
        ServerLevel level = helper.getLevel();
        HolderLookup.Provider registries = level.registryAccess();
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            heard.clear();
                            int loaded = 0;
                            for (BlockPos pos : rows(0, 1, 2)) {
                                BlockEntity fence = level.getBlockEntity(helper.absolutePos(pos));
                                if (fence != null) {
                                    fence.loadWithComponents(
                                            TagValueInput.create(
                                                    ProblemReporter.DISCARDING,
                                                    registries,
                                                    fence.saveWithoutMetadata(registries)));
                                    loaded++;
                                }
                            }
                            helper.assertValueEqual(loaded, 33, "the blocks of the fence");
                        })
                .thenExecuteAfter(
                        2,
                        () -> helper.assertValueEqual(heard.calls, 0, "the reports after a load"))
                .thenSucceed();
    }

    /**
     * The game saves the posts of a chunk after the chunk left the level. Here the post stands in
     * land that is not loaded.
     */
    public static void aFencePostThatIsSavedAtItsUnloadLoadsNoChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos place = helper.absolutePos(new BlockPos(10_000, FLOOR_Y, 0));
        ElectricFencePostBlock block =
                (ElectricFencePostBlock) BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get();
        BlockEntityElectricFencePole post =
                new BlockEntityElectricFencePole(place, block.defaultBlockState());
        post.setLevel(level);
        helper.assertFalse(level.isLoaded(place), "the far land is loaded");
        post.saveWithoutMetadata(level.registryAccess());
        helper.assertFalse(level.isLoaded(place), "the save loaded the land");
        helper.succeed();
    }

    // A fence row.

    /**
     * Six animals, each on a way of its own, cross open ground. A fence row 30 blocks long, higher
     * than they jump, appears 30 blocks ahead of them. Five of the ways come within 8 blocks of it:
     * two lead through it near its ends, and three past an end, 6, 3 and 7 blocks away. The sixth
     * passes it 12 blocks away. Only four searches run in a tick, those of the test and the new
     * ones after the row alike: the fifth new one waits a tick.
     *
     * <p>No way leads through the middle of the row: a search looks at 200 places at most, and
     * behind the row it finds no way round from there.
     */
    public static void sixRoutesAndAFenceRowReplaceOnlyTheRoutesNearIt(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        List<Walker> near = routesAt(helper, 34, 42, 67, 72, 76);
        List<Walker> far = routesAt(helper, 28);
        List<Walker> all = new ArrayList<>(near);
        all.addAll(far);
        begin(helper);
        helper.startSequence()
                .thenIdle(STAND_TICKS)
                .thenExecuteFor(
                        4,
                        () -> {
                            for (Walker walker : all) {
                                walker.askUntilServed(walker.start.south(ROUTE_BLOCKS));
                            }
                        })
                .thenExecute(() -> {
                    all.forEach(walker -> walker.assertRan(Map.of(Outcome.FOUND, 1)));
                    fill(helper, ROW_FIRST_X, ROW_LAST_X, 3, ROW_Z, ROW_Z, Blocks.OAK_FENCE);
                    all.forEach(Walker::assertKeepsPath);
                })
                .thenExecuteAfter(
                        4,
                        () -> {
                            assertReplaced(near, far);
                            for (Walker walker : near) {
                                walker.assertNewPathTo(walker.start.south(ROUTE_BLOCKS));
                            }
                            far.forEach(Walker::assertKeepsPath);
                            helper.assertValueEqual(
                                    searchesPerTick(all),
                                    List.of(PLACES, 2, PLACES, 1),
                                    "per tick");
                        })
                .thenWaitUntil(() -> {
                    for (Walker walker : all) {
                        double z = LandPathGameTests.relative(helper, walker.animal).z;
                        helper.assertTrue(z > ROW_Z + 2, walker.animal + " is only at z " + z);
                    }
                })
                .thenExecute(() -> {
                    assertReplaced(near, far);
                    end(all.toArray(Walker[]::new));
                })
                .thenSucceed();
    }

    /** Spawns one Gallimimus in each of these columns, all in the row where the routes start. */
    private static List<Walker> routesAt(GameTestHelper helper, int... columns) {
        List<Walker> walkers = new ArrayList<>(columns.length);
        for (int x : columns) {
            BlockPos start = floor(x, ROW_Z - BLOCKS_TO_ROW);
            walkers.add(new Walker(helper, EntityInit.GALLIMIMUS.get(), start));
        }
        return walkers;
    }

    /**
     * Checks that each near route had its first path and one new one, and each far one the first.
     */
    private static void assertReplaced(List<Walker> near, List<Walker> far) {
        near.forEach(walker -> walker.assertRan(Map.of(Outcome.FOUND, 2)));
        far.forEach(walker -> walker.assertRan(Map.of(Outcome.FOUND, 1)));
    }

    // Herds and gates.

    /**
     * A follower walks on a path that it asked to get back to its herd. Such paths of one member
     * are 60 ticks apart, and a new one after a change counts too: it walks on along the old one
     * until then.
     */
    public static void aNewPlanOfAFallbackPathWaitsForTheSixtyTicksOfItsMember(
            GameTestHelper helper) {
        List<Walker> herd =
                List.of(
                        new Walker(helper, EntityInit.GALLIMIMUS.get(), floor(5, 7)),
                        new Walker(helper, EntityInit.GALLIMIMUS.get(), floor(5, 15)));
        Walker[] member = new Walker[1];
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> formHerd(helper, herd))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            member[0] = followerOf(helper, herd);
                            BlockPos goal = member[0].start.east(28);
                            ((HerdMoveControl) member[0].animal.getMoveControl())
                                    .fallbackRequested(helper.absolutePos(goal));
                            member[0].walkTo(goal);
                        })
                .thenExecuteAfter(
                        10, () -> helper.setBlock(member[0].start.offset(20, 0, 3), Blocks.STONE))
                .thenExecuteAfter(
                        FALLBACK_TICKS - 11,
                        () -> {
                            member[0].assertKeepsPath();
                            helper.assertValueEqual(
                                    member[0].searchTimes(Outcome.FOUND).size(), 1, "the paths");
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            List<Long> times = member[0].searchTimes(Outcome.FOUND);
                            helper.assertValueEqual(times.size(), 2, "the paths");
                            helper.assertValueEqual(
                                    times.get(1) - times.get(0),
                                    (long) FALLBACK_TICKS,
                                    "ticks between the two paths");
                            end(herd.toArray(Walker[]::new));
                        })
                .thenSucceed();
    }

    /**
     * A herd of large animals has one search in a tick. The second member waits for it, and then
     * its walk is over: the next search of the first one does not have to wait behind it.
     */
    public static void aWalkThatEndsWhileItsSearchWaitsHoldsNoPlaceOfItsHerd(
            GameTestHelper helper) {
        List<Walker> herd =
                List.of(
                        new Walker(helper, EntityInit.BRACHIOSAURUS.get(), floor(8, 12)),
                        new Walker(helper, EntityInit.BRACHIOSAURUS.get(), floor(24, 12)));
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> formHerd(helper, herd))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(
                                    herd.get(0).tryAsk(floor(8, 6)) != null, "no first path");
                            Dinosaur late = herd.get(1).animal;
                            BlockPos goal = helper.absolutePos(floor(24, 6));
                            BrainUtil.setMemory(
                                    late, MemoryModuleType.WALK_TARGET, new WalkTarget(goal, 1, 0));
                            helper.assertTrue(
                                    herd.get(1).tryAsk(floor(24, 6)) == null
                                            && SearchControl.isRefused(late),
                                    "the herd let two searches run in one tick");
                            BrainUtil.clearMemory(late, MemoryModuleType.WALK_TARGET);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    herd.get(0).tryAsk(floor(8, 5)) != null,
                                    "it waits behind a walk that is over");
                            end(herd.toArray(Walker[]::new));
                        })
                .thenSucceed();
    }

    /** The second member waits for its search, and then its land unloads. */
    public static void anAnimalThatUnloadsWhileItsSearchWaitsHoldsNoPlaceOfItsHerd(
            GameTestHelper helper) {
        List<Walker> herd =
                List.of(
                        new Walker(helper, EntityInit.BRACHIOSAURUS.get(), floor(8, 12)),
                        new Walker(helper, EntityInit.BRACHIOSAURUS.get(), floor(24, 12)));
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> formHerd(helper, herd))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(
                                    herd.get(0).tryAsk(floor(8, 6)) != null, "no first path");
                            Dinosaur late = herd.get(1).animal;
                            helper.assertTrue(
                                    herd.get(1).tryAsk(floor(24, 6)) == null
                                            && SearchControl.isRefused(late),
                                    "the herd let two searches run in one tick");
                            late.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    herd.get(0).tryAsk(floor(8, 5)) != null,
                                    "it waits behind an animal that is not there");
                            end(herd.get(0));
                        })
                .thenSucceed();
    }

    /**
     * The one narrow place of a wall has an oak fence to jump over, and a longer way leads through
     * an opening. The test pushes the animal back in its jump, and other animals take all searches
     * of the next ticks. A stone beside the way has given it a new path shortly before.
     */
    public static void aRaptorThatGivesItsJumpUpStandsAndAsksInEachTickUntilItGetsItsNewPath(
            GameTestHelper helper) {
        closeLand(helper, 5, 19, 7, 21);
        fill(helper, FENCE_X, FENCE_X, 4, 8, 20, Blocks.STONE);
        fill(helper, FENCE_X, FENCE_X, 4, 12, 12, Blocks.AIR);
        helper.setBlock(new BlockPos(FENCE_X, FLOOR_Y, 12), Blocks.OAK_FENCE);
        fill(helper, FENCE_X, FENCE_X, 4, 18, 19, Blocks.AIR);
        BlockPos takeOff = new BlockPos(FENCE_X - 1, FLOOR_Y, 12);
        Walker walker = new Walker(helper, EntityInit.VELOCIRAPTOR.get(), floor(7, 12));
        Dinosaur raptor = walker.animal;
        int crowdTicks = 14;
        Crowd crowd = new Crowd(helper, crowdTicks);
        Vec3[] waits = new Vec3[1];
        int[] waited = new int[1];
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walker.walkTo(floor(17, 12)))
                .thenWaitUntil(() -> {
                    double x = LandPathGameTests.relative(helper, raptor).x;
                    helper.assertTrue(x > 9.8, "it is only at x " + x);
                })
                .thenExecute(() -> helper.setBlock(new BlockPos(9, FLOOR_Y, 16), Blocks.STONE))
                .thenWaitUntil(() -> helper.assertTrue(isJumping(raptor), "it does not jump"))
                .thenExecute(() -> {
                    walker.assertSearches(Map.of(Outcome.FOUND, 2));
                    pushBack(helper, raptor, takeOff);
                    crowd.askForNextTick();
                })
                .thenExecuteFor(
                        crowdTicks - 1,
                        () -> {
                            crowd.askForNextTick();
                            int refusals = walker.searchTimes(Outcome.REFUSED).size();
                            double height = LandPathGameTests.relative(helper, raptor).y;
                            if (refusals == 0 && height > FLOOR_Y + 0.01) {
                                pushBack(helper, raptor, takeOff);
                            }
                            if (refusals > 0) {
                                waited[0]++;
                                waits[0] = waits[0] == null ? raptor.position() : waits[0];
                                helper.assertValueEqual(refusals, waited[0], "asks, one per tick");
                                assertStandsAndWaits(helper, raptor, waits[0]);
                            }
                        })
                .thenExecute(crowd::leave)
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertTrue(waited[0] >= 5, "it waited only " + waited[0]);
                            long firstAsk = walker.searchTimes(Outcome.REFUSED).getFirst();
                            long lastPlan = walker.searchTimes(Outcome.FOUND).get(1);
                            helper.assertTrue(
                                    firstAsk - lastPlan < PLAN_GAP_TICKS,
                                    "the scene shows nothing: " + (firstAsk - lastPlan));
                            helper.assertValueEqual(
                                    walker.searchTimes(Outcome.FOUND).size(), 3, "the paths");
                            helper.assertTrue(
                                    raptor.getNavigation().isInProgress(), "it does not walk");
                        })
                .thenWaitUntil(() -> {
                    Vec3 place = LandPathGameTests.relative(helper, raptor);
                    helper.assertFalse(isJumping(raptor), "it jumps again");
                    helper.assertTrue(place.x > FENCE_X + 1, "it is only at " + place);
                    helper.assertTrue(place.z > 14, "it did not take the opening, but " + place);
                })
                .thenExecute(() -> end(walker))
                .thenSucceed();
    }

    /** The gate has two wings, and the animal goes through beside its middle. */
    public static void aPathInDoubtLeadsThroughAnOpenDoubleGateWithNoStop(GameTestHelper helper) {
        closeLand(helper, 5, 20, 7, 18);
        fill(helper, FENCE_X, FENCE_X, 3, 8, 17, Blocks.STONE);
        fill(helper, FENCE_X, FENCE_X, 3, 12, 13, Blocks.AIR);
        BlockState gate =
                Blocks.OAK_FENCE_GATE
                        .defaultBlockState()
                        .setValue(FenceGateBlock.FACING, Direction.EAST)
                        .setValue(FenceGateBlock.OPEN, true);
        helper.setBlock(floor(FENCE_X, 12), gate);
        helper.setBlock(floor(FENCE_X, 13), gate);
        Walker walker = new Walker(helper, EntityInit.GALLIMIMUS.get(), floor(7, 12));
        walksInDoubt(helper, walker, floor(18, 12), floor(10, 16));
    }

    /** The stream is 2 blocks wide, so a part of the animal is always over a bank. */
    public static void aPathInDoubtLeadsATyrannosaurusAcrossAStreamWithNoStop(
            GameTestHelper helper) {
        WaterPathGameTests.fillWater(helper, FENCE_X, FENCE_X + 1, FIRST_ROW, LAST_ROW, 1);
        Walker walker = new Walker(helper, EntityInit.TYRANNOSAURUS_REX.get(), floor(5, 12));
        walksInDoubt(helper, walker, floor(19, 12), floor(9, 17));
    }

    /**
     * A stone beside the way marks the path, and other animals take all searches until the animal
     * is behind {@link #FENCE_X}. It may not stand on its way, and then the change costs one
     * search.
     */
    private static void walksInDoubt(
            GameTestHelper helper, Walker walker, BlockPos goal, BlockPos stone) {
        Crowd crowd = new Crowd(helper, 150);
        List<Vec3> stops = new ArrayList<>();
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walker.walkTo(goal))
                .thenExecuteAfter(2, () -> helper.setBlock(stone, Blocks.STONE))
                .thenWaitUntil(() -> {
                    crowd.askForNextTick();
                    Vec3 place = LandPathGameTests.relative(helper, walker.animal);
                    if (!walker.animal.getNavigation().isInProgress()) {
                        stops.add(place);
                    }
                    helper.assertTrue(place.x > FENCE_X + 2.5, "it is only at " + place);
                })
                .thenExecute(() -> {
                    helper.assertTrue(stops.isEmpty(), "it stood at " + stops);
                    walker.assertRan(Map.of(Outcome.FOUND, 1));
                    walker.assertKeepsPath();
                    crowd.leave();
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            walker.assertRan(Map.of(Outcome.FOUND, 2));
                            end(walker);
                        })
                .thenSucceed();
    }

    /** The lava lies as near before the animal as it can still stop. */
    public static void aRunnerStandsBeforeLavaUntilItsSearchRuns(GameTestHelper helper) {
        standsBeforeLava(helper, 0);
    }

    /**
     * The lava is not right before the animal yet. The animal looks at the whole way every 5 ticks,
     * so it sees the lava on its way before it must stop.
     */
    public static void aRunnerThatSeesLavaAheadStandsBeforeItUntilItsSearchRuns(
            GameTestHelper helper) {
        standsBeforeLava(helper, 3);
    }

    /**
     * Lava comes to lie across the arena before a running Velociraptor, and other animals take all
     * searches of the next second. The test ends before the lava flows.
     *
     * @param spareBlocks how much farther away the lava is than the way in which the animal stops
     */
    private static void standsBeforeLava(GameTestHelper helper, int spareBlocks) {
        int row = LandPathGameTests.MIDDLE_ROW;
        Walker walker = new Walker(helper, EntityInit.VELOCIRAPTOR.get(), floor(3, row));
        Dinosaur raptor = walker.animal;
        int restTicks = 18;
        int standTicks = 5;
        Crowd crowd = new Crowd(helper, restTicks + standTicks);
        Vec3[] stands = new Vec3[1];
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            walker.walkTo(floor(20, row));
                            raptor.getNavigation().setSpeedModifier(raptor.runModifier());
                        })
                .thenWaitUntil(() -> {
                    double x = LandPathGameTests.relative(helper, raptor).x;
                    double speed = BendBrake.speedOf(raptor);
                    helper.assertTrue(
                            x > 10.5 && speed > 2 * raptor.walkBlocksPerTick(),
                            "it does not run yet, at x " + x + " with " + speed);
                })
                .thenExecute(() ->
                        LandPathGameTests.fillLine(
                                helper,
                                firstFreeColumn(helper, raptor) + spareBlocks,
                                FLOOR_Y,
                                Blocks.LAVA.defaultBlockState()))
                .thenExecuteFor(
                        restTicks,
                        () -> {
                            crowd.askForNextTick();
                            helper.assertFalse(raptor.isOnFire(), "it ran into the lava");
                        })
                .thenExecuteFor(
                        standTicks,
                        () -> {
                            crowd.askForNextTick();
                            stands[0] = stands[0] == null ? raptor.position() : stands[0];
                            assertStandsAndWaits(helper, raptor, stands[0]);
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            int asks = walker.searchTimes(Outcome.REFUSED).size();
                            helper.assertTrue(asks >= standTicks, "it asked only " + asks);
                            // The lava closes the way, so a new path ends before it, or there is
                            // none for an animal that stands right at it.
                            int noWays =
                                    walker.searchTimes(Outcome.PARTIAL).size()
                                            + walker.searchTimes(Outcome.UNREACHABLE).size();
                            helper.assertValueEqual(noWays, 1, "the searches after the lava came");
                            helper.assertFalse(raptor.isOnFire(), "it went into the lava");
                            end(walker);
                        })
                .thenSucceed();
    }

    /** The first block column to the east that the animal does not reach when it brakes now. */
    private static int firstFreeColumn(GameTestHelper helper, Dinosaur animal) {
        double nose = LandPathGameTests.relative(helper, animal).x + animal.getBbWidth() / 2;
        double rest = BendBrake.rollBlocks(animal) + BendBrake.speedOf(animal);
        return Mth.ceil(nose + rest);
    }

    /**
     * A stone beside the way has marked the path, and other animals take all searches. The ditch is
     * one block wide, so the animal always has ground under a part of the way before it.
     */
    public static void aDitchThatOpensBeforeARaptorInDoubtStopsIt(GameTestHelper helper) {
        opensDitch(helper, 0);
    }

    /** The animal sees the ditch before it must stop, and goes on to the last place before it. */
    public static void aDitchThatOpensFartherAheadOfARaptorInDoubtStopsIt(GameTestHelper helper) {
        opensDitch(helper, 3);
    }

    private static void opensDitch(GameTestHelper helper, int spareBlocks) {
        int row = LandPathGameTests.MIDDLE_ROW;
        Walker walker = new Walker(helper, EntityInit.VELOCIRAPTOR.get(), floor(3, row));
        Dinosaur raptor = walker.animal;
        Crowd crowd = new Crowd(helper, 150);
        int restTicks = 40;
        Vec3[] stands = new Vec3[1];
        Runnable walksOnTheFloor =
                () -> {
                    crowd.askForNextTick();
                    double y = LandPathGameTests.relative(helper, raptor).y;
                    helper.assertTrue(y > FLOOR_Y - 0.1, "it fell in, to y " + y);
                };
        begin(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walker.walkTo(floor(20, row)))
                .thenExecuteAfter(2, () -> helper.setBlock(floor(7, row + 5), Blocks.STONE))
                .thenWaitUntil(() -> {
                    crowd.askForNextTick();
                    double x = LandPathGameTests.relative(helper, raptor).x;
                    helper.assertTrue(x > 8, "it is only at x " + x);
                })
                .thenExecute(() -> {
                    walker.assertKeepsPath();
                    int x = firstFreeColumn(helper, raptor) + spareBlocks;
                    WaterPathGameTests.fill(
                            helper,
                            x,
                            x,
                            FLOOR_Y - 3,
                            FLOOR_Y - 1,
                            FIRST_ROW,
                            LAST_ROW,
                            Blocks.AIR);
                })
                .thenExecuteFor(restTicks, walksOnTheFloor)
                .thenExecuteFor(
                        5,
                        () -> {
                            walksOnTheFloor.run();
                            stands[0] = stands[0] == null ? raptor.position() : stands[0];
                            assertStandsAndWaits(helper, raptor, stands[0]);
                        })
                .thenExecute(() -> {
                    crowd.leave();
                    end(walker);
                })
                .thenSucceed();
    }

    private static void pushBack(GameTestHelper helper, Dinosaur raptor, BlockPos place) {
        raptor.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(place)));
        raptor.setDeltaMovement(Vec3.ZERO);
    }

    private static void assertStandsAndWaits(GameTestHelper helper, Dinosaur raptor, Vec3 place) {
        helper.assertFalse(raptor.getNavigation().isDone(), "its walk is over");
        helper.assertFalse(raptor.getNavigation().isInProgress(), "it reads as walking");
        helper.assertFalse(isJumping(raptor), "it jumps");
        double way = raptor.position().distanceTo(place);
        helper.assertTrue(way < 0.3, "it went " + way + " blocks while it waits");
    }

    // The scene.

    /** Watches for chunk loads and counts the searches until the test is over. */
    private static void begin(GameTestHelper helper) {
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
    }

    private static void end(Walker... walkers) {
        for (Walker walker : walkers) {
            walker.animal.discard();
        }
    }

    private static BlockPos floor(int x, int z) {
        return new BlockPos(x, FLOOR_Y, z);
    }

    /** Fills blocks from the floor up, in one tick. */
    private static void fill(
            GameTestHelper helper,
            int firstX,
            int lastX,
            int height,
            int firstZ,
            int lastZ,
            Block block) {
        int lastY = FLOOR_Y + height - 1;
        WaterPathGameTests.fill(helper, firstX, lastX, FLOOR_Y, lastY, firstZ, lastZ, block);
    }

    /** Builds a wall 3 high along the four sides of a square of land. */
    private static void closeLand(
            GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ) {
        fill(helper, firstX, firstX, 3, firstZ, lastZ, Blocks.STONE);
        fill(helper, lastX, lastX, 3, firstZ, lastZ, Blocks.STONE);
        fill(helper, firstX, lastX, 3, lastZ, lastZ, Blocks.STONE);
        if (firstZ > FIRST_ROW) {
            fill(helper, firstX, lastX, 3, firstZ, firstZ, Blocks.STONE);
        }
    }

    /** Builds a wall 3 high on the 8 blocks round a place. */
    private static void wallIn(GameTestHelper helper, BlockPos middle) {
        BlockPos first = middle.offset(-1, 0, -1);
        BlockPos last = middle.offset(1, 2, 1);
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            if (pos.getX() != middle.getX() || pos.getZ() != middle.getZ()) {
                helper.setBlock(pos, Blocks.STONE);
            }
        }
    }

    /** Sets Low Security posts and strings the wires from each to the next, as a player does. */
    private static void placeFence(GameTestHelper helper, BlockPos... posts) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get(), 64));
        for (BlockPos post : posts) {
            helper.setBlock(post, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        }
        for (BlockPos post : posts) {
            BlockPos place = helper.absolutePos(post);
            BlockHitResult hit =
                    new BlockHitResult(Vec3.atCenterOf(place), Direction.NORTH, place, false);
            helper.getLevel()
                    .getBlockState(place)
                    .useItemOn(
                            player.getMainHandItem(),
                            helper.getLevel(),
                            player,
                            InteractionHand.MAIN_HAND,
                            hit);
        }
    }

    /** Breaks the middle of the run through a wire, as an animal does. */
    private static void breakFence(GameTestHelper helper, BlockPos wire, int intensity) {
        helper.getBlockEntity(wire, BlockEntityElectricFence.class).breakFence(intensity);
    }

    /** The blocks of the run between the two posts, with those of the posts. */
    private static Set<BlockPos> rows(int... rows) {
        Set<BlockPos> places = new HashSet<>();
        for (int row : rows) {
            for (BlockPos pos :
                    BlockPos.betweenClosed(FIRST_POST.above(row), LAST_POST.above(row))) {
                places.add(pos.immutable());
            }
        }
        return places;
    }

    private static boolean isJumping(Dinosaur animal) {
        return ((HerdMoveControl) animal.getMoveControl()).moveOperation() == MoveOperation.JUMP;
    }

    private static void formHerd(GameTestHelper helper, List<Walker> members) {
        ServerLevel level = helper.getLevel();
        for (Walker member : members) {
            new JoinGroup<Dinosaur>().tryStart(level, member.animal, level.getGameTime());
        }
        HerdScenes.assertOneHerd(helper, members.stream().map(member -> member.animal).toList());
    }

    /** Returns a member that does not lead. */
    private static Walker followerOf(GameTestHelper helper, List<Walker> herd) {
        Dinosaur leader =
                GroupManager.leaderOf(
                        GroupManager.groupOf(herd.getFirst().animal), helper.getLevel());
        for (Walker member : herd) {
            if (member.animal != leader) {
                return member;
            }
        }
        throw new IllegalStateException("a herd of one");
    }

    /** How many searches of the animals ran in each tick in which one ran. */
    private static List<Integer> searchesPerTick(List<Walker> walkers) {
        Map<Long, Integer> ran = new TreeMap<>();
        for (Walker walker : walkers) {
            walker.searches(search -> {
                if (search.outcome() != Outcome.REFUSED) {
                    ran.merge(search.gameTime(), 1, Integer::sum);
                }
            });
        }
        return List.copyOf(ran.values());
    }

    /**
     * The power of some posts. No generator feeds them: a block of one that goes would mark a path
     * near it, and a test of the reports would show nothing.
     */
    private static final class Power {
        private final GameTestHelper helper;
        private final List<BlockPos> posts;

        Power(GameTestHelper helper, BlockPos... posts) {
            this.helper = helper;
            this.posts = List.of(posts);
        }

        void set(int energy) {
            for (BlockPos post : this.posts) {
                this.helper
                        .getBlockEntity(post, BlockEntityElectricFencePole.class)
                        .getEnergyStorage()
                        .setEnergy(energy);
            }
        }

        void assertIs(boolean isOn) {
            for (BlockPos post : this.posts) {
                this.helper.assertValueEqual(
                        this.helper
                                .getBlockState(post)
                                .getValue(ElectricFencePostBlock.POWERED_PROPERTY),
                        isOn,
                        "the power of the post at " + post);
            }
        }
    }

    /** What the listeners of {@link FenceReports} hear of the arena of one test. */
    private static final class Heard {
        private static final List<Heard> OPEN = new ArrayList<>();

        static {
            FenceReports.listen(
                    (level, places) -> OPEN.forEach(heard -> heard.note(level, places)));
        }

        private final GameTestHelper helper;
        private final Set<BlockPos> places = new HashSet<>();
        private int calls;

        Heard(GameTestHelper helper) {
            this.helper = helper;
            OPEN.add(this);
            TestCleanup.atEnd(helper, () -> OPEN.remove(this));
        }

        private void note(ServerLevel level, Collection<BlockPos> told) {
            if (level == this.helper.getLevel()) {
                this.calls++;
                this.places.addAll(told);
            }
        }

        void clear() {
            this.calls = 0;
            this.places.clear();
        }

        /** Checks that exactly these places of the arena were told. */
        void assertPlaces(Set<BlockPos> expected, String when) {
            Set<BlockPos> missing = new HashSet<>();
            expected.forEach(pos -> missing.add(this.helper.absolutePos(pos)));
            Set<BlockPos> more = new HashSet<>(this.places);
            more.removeAll(missing);
            missing.removeAll(this.places);
            this.helper.assertTrue(
                    missing.isEmpty() && more.isEmpty(),
                    when + " no report of " + missing + ", and one too many of " + more);
        }
    }

    /**
     * Other animals that want a path before the animal of the test does. A level ticks before its
     * tests, so in one tick the crowd asks for the places of the next one.
     */
    private static final class Crowd {
        private final GameTestHelper helper;
        private final List<UUID> waiting = new ArrayList<>();

        /** Makes a crowd that takes the places of some ticks. */
        Crowd(GameTestHelper helper, int ticks) {
            this.helper = helper;
            for (int i = 0; i < ticks * PLACES; i++) {
                this.waiting.add(UUID.randomUUID());
            }
        }

        private SearchAdmission gate() {
            return SearchAdmission.of(this.helper.getLevel(), PLACES);
        }

        void askForNextTick() {
            long next = this.helper.getLevel().getGameTime() + 1;
            this.waiting.removeIf(id -> SearchAdmission.admitAll(id, next, this.gate()));
        }

        void leave() {
            this.waiting.forEach(id -> SearchAdmission.withdraw(id, this.gate()));
        }
    }

    /** An animal with no behaviours, and the path on which the test sent it. */
    private static final class Walker {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final BlockPos start;
        private @Nullable Path first;

        Walker(GameTestHelper helper, EntityType<? extends Dinosaur> type, BlockPos start) {
            this.helper = helper;
            this.start = start;
            this.animal = LandPathGameTests.walker(helper, type, start, 1);
        }

        /** Asks for a path, but does not take it; null when it was refused. */
        @Nullable
        Path look(BlockPos goal) {
            return this.animal.getNavigation().createPath(this.helper.absolutePos(goal), 0);
        }

        /** Asks for a new path and walks on it, wherever it ends; null when it was refused. */
        @Nullable
        Path tryAsk(BlockPos goal) {
            this.animal.getNavigation().stop();
            Path path = this.animal.getNavigation().createPath(this.helper.absolutePos(goal), 0);
            if (path != null) {
                this.first = path;
                this.animal.getNavigation().moveTo(path, 1);
            }
            return path;
        }

        Path ask(BlockPos goal) {
            Path path = this.tryAsk(goal);
            this.helper.assertTrue(path != null, "the animal cannot plan a path now");
            return path;
        }

        Path walkTo(BlockPos goal) {
            Path path = this.ask(goal);
            this.helper.assertTrue(
                    path.canReach(),
                    "no way to "
                            + this.helper.absolutePos(goal)
                            + ", only to "
                            + path.getEndNode()
                            + ", after a look at "
                            + SearchCount.visitedNodes()
                            + " places");
            return path;
        }

        void askUntilServed(BlockPos goal) {
            if (this.first == null && this.tryAsk(goal) != null) {
                this.helper.assertTrue(this.first.canReach(), "no way to " + goal);
            }
        }

        void assertKeepsPath() {
            this.helper.assertTrue(
                    this.first != null && this.animal.getNavigation().getPath() == this.first,
                    this.animal + " does not keep its path");
        }

        void assertNewPathTo(BlockPos goal) {
            Path path = this.animal.getNavigation().getPath();
            this.helper.assertTrue(
                    path != null && path != this.first && path.canReach(),
                    this.animal + " has no new path");
            this.helper.assertValueEqual(
                    path.getTarget(), this.helper.absolutePos(goal), "the goal of the new path");
        }

        void searches(Consumer<SearchCount.Search> visitor) {
            for (SearchCount.Search search : SearchCount.searches()) {
                if (search.animal().equals(this.animal.getUUID())) {
                    visitor.accept(search);
                }
            }
        }

        List<Long> searchTimes(Outcome outcome) {
            List<Long> times = new ArrayList<>();
            this.searches(search -> {
                if (search.outcome() == outcome) {
                    times.add(search.gameTime());
                }
            });
            return times;
        }

        private Map<Outcome, Integer> outcomes() {
            Map<Outcome, Integer> counts = new TreeMap<>();
            this.searches(search -> counts.merge(search.outcome(), 1, Integer::sum));
            return counts;
        }

        void assertSearches(Map<Outcome, Integer> expected) {
            this.helper.assertValueEqual(
                    this.outcomes(), new TreeMap<>(expected), "the searches of " + this.animal);
        }

        /** As {@link #assertSearches}, but a refused ask does not count. */
        void assertRan(Map<Outcome, Integer> expected) {
            Map<Outcome, Integer> ran = this.outcomes();
            ran.remove(Outcome.REFUSED);
            this.helper.assertValueEqual(
                    ran, new TreeMap<>(expected), "the searches of " + this.animal);
        }
    }
}
