package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.PathCosts;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyMove;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.CalfFollow;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.SetWalkTargetToWaterSource;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.tslat.smartbrainlib.api.core.behaviour.custom.move.MoveToWalkTarget;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the path search in water (F2.1): the prices, the bank toll, the second search of a
 * need walk and the things on and above the water. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>Each route is walked: a test looks at where the animal goes, not only at the planned path. In
 * the tests of routes the animal has no behaviours, so only the walk that the test asks for moves
 * it. The tests of the second search run the animal's own brain.
 *
 * <p>The water lies in the floor of the arena, with its surface 1/9 of a block below the ground. An
 * adult Velociraptor wades in water 1 block deep and swims in water 2 blocks deep; an adult
 * Triceratops wades in 1 block too and swims in 3. Where an animal swims to land, a shelf of water
 * 1 block deep lies before the bank. Each test takes its water away at its end, because an animal
 * of the next test sees water up to 20 blocks away.
 */
public final class WaterPathGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The highest cell of the water. */
    private static final int WATER_Y = FLOOR_Y - 1;

    private static final int MIDDLE_ROW = LandPathGameTests.MIDDLE_ROW;
    private static final int FIRST_ROW = 1;
    private static final int LAST_ROW = 22;
    private static final int DEEP = 3;

    /**
     * The farthest end of a path from its goal, in blocks from the middle of the body to each side.
     * The path of an adult Triceratops ends two blocks before a goal in deep water.
     */
    private static final double ARRIVAL_BLOCKS = 2;

    /** The streams of the second search: a path over all four pays eight tolls. */
    private static final int[] STREAMS = {7, 10, 13, 16};

    static final BlockPos BEFORE_STREAMS = new BlockPos(4, FLOOR_Y, MIDDLE_ROW);
    static final BlockPos BEHIND_STREAMS = new BlockPos(18, FLOOR_Y, MIDDLE_ROW);

    /** The swim price with no gene, and the one of a second search: a quarter of it. */
    private static final float SWIM_PRICE = 8;

    private static final float RETRY_PRICE = 2;

    private static final float HALF_FULL = 0.5F;

    /** So long after a second search that failed there is no other one for the same goal. */
    private static final int RETRY_TICKS = 40;

    /** How long a test watches that no target comes: ten scans of the 20-tick entity sensor. */
    private static final int WATCH_TICKS = 200;

    /** The longest run of a calf after its parent. */
    private static final int FOLLOW_RUN_TICKS = 60;

    /** The longest climb out of the water. */
    private static final int LIFT_TICKS = 10;

    private static final int IDLE_ANIMALS = 100;
    private static final int IDLE_TICKS = 1_200;

    private WaterPathGameTests() {
        throw new AssertionError("No WaterPathGameTests instances");
    }

    // The prices.

    /** The straight way swims 4 blocks, the way round the pond is about 6 blocks longer. */
    public static void aBabyTyrannosaurusWalksRoundAThreeDeepPond(GameTestHelper helper) {
        fillWater(helper, 10, 13, 7, 17, DEEP);
        Dinosaur baby =
                LandPathGameTests.walker(
                        helper, EntityInit.TYRANNOSAURUS_REX.get(), LandPathGameTests.START, 0);
        Route route = new Route(helper, baby);
        walkTo(helper, route, new BlockPos(17, FLOOR_Y, MIDDLE_ROW))
                .thenExecute(() -> {
                    helper.assertValueEqual(route.modes, Set.of(Mode.LAND), "how it went");
                    end(helper, baby);
                })
                .thenSucceed();
    }

    /** The river is 3 blocks wide. The way over dry ground is 30 blocks longer. */
    public static void anAdultTriceratopsCrossesAOneDeepRiverAndDoesNotTakeTheThirtyBlockDetour(
            GameTestHelper helper) {
        fillWater(helper, 11, 13, FIRST_ROW, 18, 1);
        Dinosaur triceratops =
                LandPathGameTests.walker(
                        helper, EntityInit.TRICERATOPS.get(), new BlockPos(6, FLOOR_Y, 4), 1);
        Route route = new Route(helper, triceratops);
        walkTo(helper, route, new BlockPos(18, FLOOR_Y, 4))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            route.modes, EnumSet.of(Mode.LAND, Mode.WADE), "how it went");
                    helper.assertTrue(route.highestZ < 8, "it went round to z " + route.highestZ);
                    end(helper, triceratops);
                })
                .thenSucceed();
    }

    /**
     * Two lanes of the same length. One leads through 8 blocks of shallow water, the other through
     * 2, over a sand bar and through 2 again: 4 cheaper, but it pays 4 tolls and not 2.
     */
    public static void oneCrossingBeatsTheSandBarRouteThatIsFourCheaperWithNoToll(
            GameTestHelper helper) {
        takesTheLane(helper, 4, true);
    }

    /** The same two lanes with {@code water.bank_toll} at 0. */
    public static void withATollOfZeroTheIslandRouteWins(GameTestHelper helper) {
        takesTheLane(helper, 0, false);
    }

    private static void takesTheLane(GameTestHelper helper, double toll, boolean isOneCrossing) {
        fill(helper, 7, 16, FLOOR_Y, FLOOR_Y + 2, FIRST_ROW, LAST_ROW, Blocks.STONE);
        for (int z : new int[] {MIDDLE_ROW - 1, MIDDLE_ROW + 1}) {
            fill(helper, 7, 16, FLOOR_Y, FLOOR_Y + 2, z, z, Blocks.AIR);
        }
        fillWater(helper, 8, 15, MIDDLE_ROW - 1, MIDDLE_ROW - 1, 1);
        fillWater(helper, 8, 9, MIDDLE_ROW + 1, MIDDLE_ROW + 1, 1);
        fillWater(helper, 14, 15, MIDDLE_ROW + 1, MIDDLE_ROW + 1, 1);
        Dinosaur raptor =
                LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), BEFORE_STREAMS, 1);
        Route route = new Route(helper, raptor);
        BlockPos goal = new BlockPos(19, FLOOR_Y, MIDDLE_ROW);
        walk(helper, route, () -> withPrice("water.bank_toll", toll, () -> route.start(goal)))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            route.zAt(12) < MIDDLE_ROW, isOneCrossing, "it took the wet lane");
                    end(helper, raptor);
                })
                .thenSucceed();
    }

    /**
     * The pond leaves a way round it along the wall. With a swim price of 0.5 the animal swims
     * through. With 20 it takes the way on land, from the same place to the same goal.
     */
    public static void aReloadThatMakesDeepWaterCostlyMovesTheRouteToLand(GameTestHelper helper) {
        fillWater(helper, 9, 14, 12, LAST_ROW, 1);
        fillWater(helper, 10, 13, 12, LAST_ROW, DEEP);
        BlockPos west = new BlockPos(6, FLOOR_Y, 19);
        BlockPos east = new BlockPos(17, FLOOR_Y, 19);
        Dinosaur raptor = LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), west, 1);
        Route deep = new Route(helper, raptor);
        Route land = new Route(helper, raptor);
        walk(helper, deep, () -> withPrice("water.swim_cost", 0.5, () -> deep.start(east)))
                .thenExecute(() -> {
                    helper.assertTrue(deep.modes.contains(Mode.SWIM), "it did not swim");
                    helper.assertTrue(deep.lowestZ > 16, "it left its way to z " + deep.lowestZ);
                    raptor.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(west)));
                })
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            // Now the animal knows the low price, and only the reload changes it.
                            withPrice(
                                    "water.swim_cost",
                                    0.5,
                                    () -> assertReaches(helper, raptor, east));
                            withPrice("water.swim_cost", 20, () -> land.start(east));
                        })
                .thenWaitUntil(land::assertArrived)
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            land.modes, Set.of(Mode.LAND), "how it went the second time");
                    end(helper, raptor);
                })
                .thenSucceed();
    }

    /**
     * An adult that walks needs its prices once. Then they stay until the rules are loaded again.
     */
    public static void
            oneHundredIdleAnimalsRebuildNoPricesIn1200TicksAndAtMostOneHundredAfterAReload(
                    GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        List<Dinosaur> animals = new ArrayList<>();
        for (int i = 0; i < IDLE_ANIMALS; i++) {
            BlockPos pos = new BlockPos(2 + 2 * (i % 10), FLOOR_Y, 2 + 2 * (i / 10));
            Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), pos, 1);
            animal.setNoAi(false);
            animals.add(animal);
        }
        long[] rebuilds = new long[1];
        Runnable planAll =
                () ->
                        animals.forEach(animal ->
                                animal.getNavigation()
                                        .createPath(animal.blockPosition().offset(3, 0, 0), 0));
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            planAll.run();
                            rebuilds[0] = PathCosts.rebuilds();
                        })
                .thenExecuteAfter(
                        IDLE_TICKS,
                        () -> {
                            planAll.run();
                            helper.assertValueEqual(
                                    PathCosts.rebuilds() - rebuilds[0], 0L, "the rebuilds");
                            RuleReloads.changed();
                            planAll.run();
                            planAll.run();
                            long after = PathCosts.rebuilds() - rebuilds[0];
                            helper.assertTrue(
                                    after > 0 && after <= IDLE_ANIMALS,
                                    "after a reload there were " + after + " rebuilds");
                            animals.forEach(Dinosaur::discard);
                        })
                .thenSucceed();
    }

    /**
     * A lane 1 block wide leads through water 1 block deep and past a pool of deep water at its
     * side. The price of a place depends only on the water in it and on the 24 blocks beside it:
     * water in which the animal wades makes no shore. NeoForge asks for the real water there.
     */
    public static void aWadePlaceAndAShoreHaveTheTypeOfTheRule(GameTestHelper helper) {
        fill(helper, 3, 20, FLOOR_Y, FLOOR_Y + 2, FIRST_ROW, LAST_ROW, Blocks.STONE);
        fill(helper, 3, 20, FLOOR_Y, FLOOR_Y + 2, MIDDLE_ROW, MIDDLE_ROW, Blocks.AIR);
        fillWater(helper, 7, 9, MIDDLE_ROW, MIDDLE_ROW, 1);
        int side = MIDDLE_ROW + 1;
        fillWater(helper, 14, 15, side, side, DEEP);
        fill(helper, 14, 15, FLOOR_Y, FLOOR_Y + 2, side, side, Blocks.AIR);
        Dinosaur raptor =
                LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), BEFORE_STREAMS, 1);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            BlockPos goal = new BlockPos(19, FLOOR_Y, MIDDLE_ROW);
                            Path path = LandPathGameTests.findPath(helper, raptor, goal);
                            helper.assertTrue(path.canReach(), "there is no way along the lane");
                            for (int x = 5; x <= 18; x++) {
                                if (x >= 7 && x <= 9) {
                                    assertPlace(helper, path, x, PathType.BREACH, 1);
                                } else if (x >= 13 && x <= 16) {
                                    assertPlace(helper, path, x, PathType.WATER_BORDER, SWIM_PRICE);
                                } else {
                                    assertPlace(helper, path, x, PathType.WALKABLE, 0);
                                }
                            }
                            end(helper, raptor);
                        })
                .thenSucceed();
    }

    private static void assertPlace(
            GameTestHelper helper, Path path, int x, PathType type, float price) {
        for (int i = 0; i < path.getNodeCount(); i++) {
            Node node = path.getNode(i);
            if (relative(helper, node).getX() == x) {
                helper.assertValueEqual(node.type, type, "the type at x " + x);
                helper.assertValueEqual(node.costMalus, price, "the price at x " + x);
                return;
            }
        }
        helper.fail("the path has no place at x " + x);
    }

    // The second search.

    /** The path over the four streams is too long with the toll, and short enough without it. */
    public static void aHungryAnimalRetriesOnceAndReachesTheSpotBesideItsFeeder(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        fillStreams(helper);
        BlockPos feeder = BEHIND_STREAMS.east();
        Meal.placeFeeder(helper, feeder, Items.BEEF);
        LoggingRaptor raptor = LoggingRaptor.spawn(helper, BEFORE_STREAMS);
        raptor.setNoAi(false);
        helper.onEachTick(() -> assertNormalPrices(helper, raptor));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(
                                        raptor, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get()),
                                "the animal does not find the feeder"))
                .thenExecute(() -> {
                    float halfFull = DinoNeedsUtils.getMaxHunger(raptor) * HALF_FULL;
                    DinoNeedsUtils.setCurrentHunger(raptor, halfFull);
                    DinoNeedsUtils.updateHungryFlag(raptor);
                })
                .thenWaitUntil(() -> assertAt(helper, raptor, BEHIND_STREAMS))
                .thenExecute(() -> {
                    raptor.assertRetriedOnce(helper);
                    helper.setBlock(feeder, Blocks.AIR);
                    end(helper, raptor);
                })
                .thenSucceed();
    }

    /**
     * The nearest water lies behind a wall. The way to it is a lane that leads over three streams,
     * which are farther away, and back behind the wall. The animal drinks at its end or, when a
     * stream has become the nearest water, from the stream.
     */
    public static void aThirstyAnimalRetriesOnTheWayToItsWater(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        int back = MIDDLE_ROW + 3;
        fill(helper, 1, LAST_ROW, FLOOR_Y, FLOOR_Y + 2, FIRST_ROW, LAST_ROW, Blocks.STONE);
        fill(helper, 4, 16, FLOOR_Y, FLOOR_Y + 2, MIDDLE_ROW, MIDDLE_ROW, Blocks.AIR);
        fill(helper, 16, 16, FLOOR_Y, FLOOR_Y + 2, MIDDLE_ROW, back, Blocks.AIR);
        fill(helper, 4, 16, FLOOR_Y, FLOOR_Y + 2, back, back, Blocks.AIR);
        for (int x : new int[] {8, 11, 14}) {
            fillWater(helper, x, x, MIDDLE_ROW, MIDDLE_ROW, 1);
        }
        BlockPos water = new BlockPos(4, WATER_Y, back);
        fillWater(helper, water.getX(), water.getX(), water.getZ(), water.getZ(), 1);
        LoggingRaptor raptor = LoggingRaptor.spawn(helper, BEFORE_STREAMS);
        float halfFull = DinoNeedsUtils.getMaxThirst(raptor) * HALF_FULL;
        DinoNeedsUtils.setCurrentThirst(raptor, halfFull);
        BrainUtil.setMemory(raptor, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
        raptor.setNoAi(false);
        helper.onEachTick(() -> assertNormalPrices(helper, raptor));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    Path path = raptor.getNavigation().getPath();
                    helper.assertTrue(
                            path != null && path.getTarget().equals(helper.absolutePos(water)),
                            "the animal does not walk to the water behind the wall");
                    helper.assertTrue(path.canReach(), "the path does not reach the water");
                    raptor.assertRetriedOnce(helper);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                DinoNeedsUtils.getCurrentThirst(raptor) > halfFull,
                                "the animal does not drink"))
                .thenExecute(() -> end(helper, raptor))
                .thenSucceed();
    }

    /** The hunter picks its prey itself and gets into reach of it. */
    public static void aHunterRetriesOnTheWayToItsPrey(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        fillStreams(helper);
        LoggingRaptor raptor = LoggingRaptor.spawn(helper, BEFORE_STREAMS);
        makeHunter(raptor);
        LivingEntity prey = spawnPrey(helper, BEHIND_STREAMS);
        helper.onEachTick(() -> assertNormalPrices(helper, raptor));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                raptor.isWithinMeleeAttackRange(prey),
                                "it is not at its prey, it is at " + place(helper, raptor)))
                .thenExecute(() -> {
                    helper.assertTrue(raptor.retries() > 0, "there was no second search");
                    prey.discard();
                    end(helper, raptor);
                })
                .thenSucceed();
    }

    /**
     * A wall stands before the goal. The second search gets to the wall, the first one ends before
     * the last stream, and the animal walks to the end of the first one.
     */
    public static void aRetryThatDoesNotReachTheGoalKeepsTheFirstResult(GameTestHelper helper) {
        fillStreams(helper);
        fill(helper, 19, 19, FLOOR_Y, FLOOR_Y + 2, FIRST_ROW, LAST_ROW, Blocks.STONE);
        BlockPos goal = new BlockPos(21, FLOOR_Y, MIDDLE_ROW);
        LoggingRaptor raptor = LoggingRaptor.spawn(helper, BEFORE_STREAMS);
        raptor.setNoAi(false);
        raptor.removeFreeWill();
        BlockPos[] ends = new BlockPos[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path first = LandPathGameTests.findPath(helper, raptor, goal);
                            ends[0] = relative(helper, first.getEndNode());
                            helper.assertValueEqual(raptor.retries(), 0, "the second searches");
                            NeedWalkNavigation.name(raptor, helper.absolutePos(goal));
                            Path kept = LandPathGameTests.findPath(helper, raptor, goal);
                            helper.assertValueEqual(raptor.retries(), 1, "the second searches");
                            helper.assertFalse(kept.canReach(), "there is a way");
                            helper.assertValueEqual(
                                    relative(helper, kept.getEndNode()),
                                    ends[0],
                                    "the end of the path");
                            assertNormalPrices(helper, raptor);
                        })
                .thenWaitUntil(() -> helper.assertTrue(raptor.getNavigation().isDone(), "it walks"))
                .thenExecute(() -> {
                    assertAt(helper, raptor, ends[0]);
                    helper.assertTrue(place(helper, raptor).x < 16, "it is at the wall");
                    end(helper, raptor);
                })
                .thenSucceed();
    }

    /**
     * A wall stands before both goals. The place that one animal walks to and the prey of the other
     * one change by a block or more in each tick, and they stay the same goals.
     */
    public static void afterASecondSearchThatFailsTheNextOneForTheGoalWaits40Ticks(
            GameTestHelper helper) {
        fillStreams(helper);
        fill(helper, 19, 19, FLOOR_Y, FLOOR_Y + 2, FIRST_ROW, LAST_ROW, Blocks.STONE);
        LoggingRaptor walker = LoggingRaptor.spawn(helper, BEFORE_STREAMS.north(3));
        LoggingRaptor hunter = LoggingRaptor.spawn(helper, BEFORE_STREAMS.south(3));
        for (LoggingRaptor raptor : List.of(walker, hunter)) {
            raptor.setNoAi(false);
            raptor.removeFreeWill();
        }
        BlockPos goal = new BlockPos(21, FLOOR_Y, MIDDLE_ROW);
        LivingEntity prey = spawnPrey(helper, goal);
        LivingEntity otherPrey = spawnPrey(helper, goal);
        int[] ticks = new int[1];
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            int side = ticks[0]++ % 2;
                            plan(helper, walker, goal.north(side));
                            BlockPos place = goal.north(5 * side);
                            prey.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(place)));
                            hunt(helper, hunter, prey);
                        })
                .thenExecute(() -> {
                    int retries = WATCH_TICKS / RETRY_TICKS;
                    assertRetries(helper, retries, walker, hunter);
                    // The wait of 40 ticks is over in this tick, and begins again.
                    plan(helper, walker, goal);
                    hunt(helper, hunter, prey);
                    assertRetries(helper, retries + 1, walker, hunter);
                })
                // Another goal does not wait for the 40 ticks, only for the next tick: a search
                // of the animal failed in this one.
                .thenExecuteAfter(
                        1,
                        () -> {
                            int retries = WATCH_TICKS / RETRY_TICKS;
                            plan(helper, walker, goal.north(6));
                            hunt(helper, hunter, otherPrey);
                            assertRetries(helper, retries + 2, walker, hunter);
                            prey.discard();
                            otherPrey.discard();
                            end(helper, walker, hunter);
                        })
                .thenSucceed();
    }

    private static void assertRetries(
            GameTestHelper helper, int retries, LoggingRaptor walker, LoggingRaptor hunter) {
        helper.assertValueEqual(walker.retries(), retries, "the second searches of the walk");
        helper.assertValueEqual(hunter.retries(), retries, "the second searches of the hunt");
    }

    /** Plans a walk to food or water, but does not go. */
    private static void plan(GameTestHelper helper, LoggingRaptor raptor, BlockPos goal) {
        BlockPos place = helper.absolutePos(goal);
        NeedWalkNavigation.name(raptor, place);
        assertNoWay(helper, raptor.getNavigation().createPath(place, 0));
    }

    /** Plans a walk to prey, but does not go. */
    private static void hunt(GameTestHelper helper, LoggingRaptor raptor, LivingEntity prey) {
        BrainUtil.setTargetOfEntity(raptor, prey);
        helper.assertTrue(raptor.getTarget() == prey, "it does not hunt the prey");
        assertNoWay(helper, raptor.getNavigation().createPath(prey, 0));
    }

    private static void assertNoWay(GameTestHelper helper, @Nullable Path path) {
        helper.assertTrue(path != null && !path.canReach(), "the search did not fail: " + path);
    }

    /** The same streams, and no need: it walks as in a wander, after an old walk to food. */
    public static void aWanderWalkDoesNotRetry(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        fillStreams(helper);
        LoggingRaptor wanderer = LoggingRaptor.spawn(helper, BEFORE_STREAMS.north(6));
        wanderer.setNoAi(false);
        wanderer.removeFreeWill();
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            NeedWalkNavigation.name(wanderer, wanderer.blockPosition());
                            BlockPos goal = BEHIND_STREAMS.north(6);
                            Path path = LandPathGameTests.findPath(helper, wanderer, goal);
                            helper.assertFalse(path.canReach(), "there is a way with the toll");
                        })
                .thenWaitUntil(() -> {
                    Vec3 place = place(helper, wanderer);
                    helper.assertTrue(place.x > STREAMS[0] + 1, "it is only at " + place);
                })
                .thenExecute(() -> {
                    helper.assertValueEqual(wanderer.retries(), 0, "the second searches");
                    end(helper, wanderer);
                })
                .thenSucceed();
    }

    /**
     * The same streams, and no need: one animal walks as in a wander, after an old walk to food at
     * another place; the other one leads its herd over the streams.
     */
    public static void aWanderWalkAndAHerdWalkDoNotRetry(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        fillStreams(helper);
        LoggingRaptor wanderer = LoggingRaptor.spawn(helper, BEFORE_STREAMS.north(6));
        wanderer.setNoAi(false);
        wanderer.removeFreeWill();
        LoggingRaptor first = LoggingRaptor.spawn(helper, BEFORE_STREAMS);
        LoggingRaptor second = LoggingRaptor.spawn(helper, BEFORE_STREAMS.south(2));
        List<LoggingRaptor> herd = List.of(first, second);
        herd.forEach(member -> member.setNoAi(false));
        formHerd(helper, herd);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            NeedWalkNavigation.name(wanderer, wanderer.blockPosition());
                            BlockPos goal = BEHIND_STREAMS.north(6);
                            Path path = LandPathGameTests.findPath(helper, wanderer, goal);
                            helper.assertFalse(path.canReach(), "there is a way with the toll");
                            helper.assertTrue(
                                    GroupManager.groupOf(first) != null
                                            && GroupManager.groupOf(first)
                                                    == GroupManager.groupOf(second),
                                    "the two are no herd");
                            Vec3 far = helper.absoluteVec(Vec3.atBottomCenterOf(BEHIND_STREAMS));
                            JourneyScenes.openGround(leaderOf(first, second));
                            helper.assertTrue(
                                    LeaderJourney.beginRoam(leaderOf(first, second), far),
                                    "the herd does not go");
                        })
                .thenWaitUntil(() -> {
                    for (LoggingRaptor raptor : List.of(wanderer, leaderOf(first, second))) {
                        Vec3 place = place(helper, raptor);
                        helper.assertTrue(place.x > STREAMS[0] + 1, "it is only at " + place);
                    }
                })
                .thenExecute(() -> {
                    for (LoggingRaptor raptor : List.of(wanderer, first, second)) {
                        helper.assertValueEqual(raptor.retries(), 0, "the second searches");
                    }
                    end(helper, wanderer, first, second);
                })
                .thenSucceed();
    }

    /**
     * A wall stands before the water, so no walk there finds a way. The animal stands still, and
     * the test starts and ends its walks. A new plan of the walk to drink has a second search too.
     * When that walk is over, the walk of a herd leader to the same place has none, and the next
     * walk to drink has one again.
     */
    public static void aHerdWalkToTheGoalOfANeedWalkThatEndedDoesNotRetry(GameTestHelper helper) {
        fillStreams(helper);
        fill(helper, 19, 19, FLOOR_Y, FLOOR_Y + 2, FIRST_ROW, LAST_ROW, Blocks.STONE);
        fillWater(helper, 21, 21, MIDDLE_ROW, MIDDLE_ROW, 1);
        BlockPos water = helper.absolutePos(new BlockPos(21, WATER_Y, MIDDLE_ROW));
        LoggingRaptor raptor = LoggingRaptor.spawn(helper, BEFORE_STREAMS);
        // An animal in the air plans no path.
        raptor.setOnGround(true);
        ServerLevel level = helper.getLevel();
        MoveToWalkTarget<Dinosaur> walk = new MoveToWalkTarget<>();
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecute(() -> {
                    walkToDrink(helper, raptor, water, walk);
                    helper.assertValueEqual(raptor.retries(), 1, "after the walk to drink");
                })
                .thenExecuteAfter(
                        RETRY_TICKS + 1,
                        () -> {
                            SearchControl.of(raptor).requestReplacement();
                            helper.assertValueEqual(raptor.retries(), 2, "after its new plan");
                            walk.doStop(level, raptor, level.getGameTime());
                        })
                .thenExecuteAfter(
                        RETRY_TICKS + 1,
                        () -> {
                            BrainUtil.setMemory(
                                    raptor,
                                    MemoryModuleType.WALK_TARGET,
                                    new WalkTarget(water, 1, 1));
                            startWalk(helper, raptor, walk);
                            helper.assertValueEqual(raptor.retries(), 2, "after the herd walk");
                            walk.doStop(level, raptor, level.getGameTime());

                            walkToDrink(helper, raptor, water, walk);
                            helper.assertValueEqual(raptor.retries(), 3, "after the next drink");
                            end(helper, raptor);
                        })
                .thenSucceed();
    }

    /** Starts a walk as a thirsty animal does that knows the water. */
    private static void walkToDrink(
            GameTestHelper helper,
            LoggingRaptor raptor,
            BlockPos water,
            MoveToWalkTarget<Dinosaur> walk) {
        BrainUtil.setMemory(raptor, MemoryModuleTypeInit.HAS_FOUND_WATER.get(), water);
        BrainUtil.setMemory(raptor, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
        ServerLevel level = helper.getLevel();
        helper.assertTrue(
                new SetWalkTargetToWaterSource<Dinosaur>()
                        .tryStart(level, raptor, level.getGameTime()),
                "it does not want to drink");
        startWalk(helper, raptor, walk);
    }

    private static void startWalk(
            GameTestHelper helper, LoggingRaptor raptor, MoveToWalkTarget<Dinosaur> walk) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(
                walk.tryStart(level, raptor, level.getGameTime()), "the walk does not start");
        assertNoWay(helper, raptor.getNavigation().getPath());
    }

    private static void formHerd(GameTestHelper helper, List<? extends Dinosaur> animals) {
        for (Dinosaur animal : animals) {
            new JoinGroup<Dinosaur>()
                    .tryStart(helper.getLevel(), animal, helper.getLevel().getGameTime());
        }
    }

    private static LoggingRaptor leaderOf(LoggingRaptor first, LoggingRaptor second) {
        return GroupManager.isLeader(first) ? first : second;
    }

    // A calf that follows.

    /**
     * Its mother stands behind a pond 6 blocks deep: 8 blocks to swim, or some 22 to walk. The
     * library sets the price of water to 0 for a follow run, and with that the calf would swim.
     */
    public static void aCalfThatFollowsItsParentPaysTheWaterPriceAndTheToll(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        fillWater(helper, 7, 11, 5, LAST_ROW, 6);
        Dinosaur mother = motherAt(helper, new BlockPos(13, FLOOR_Y, MIDDLE_ROW));
        LoggingRaptor calf = calfOf(helper, mother, new BlockPos(5, FLOOR_Y, MIDDLE_ROW));
        Route route = new Route(helper, calf);
        helper.onEachTick(() -> assertOwnWaterPrice(helper, calf));
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenWaitUntil(() -> {
                    route.note();
                    double away = calf.distanceTo(mother);
                    helper.assertTrue(away < 5, "it is " + away + " blocks from its mother");
                })
                .thenExecuteFor(FOLLOW_RUN_TICKS, route::note)
                .thenExecute(() -> {
                    helper.assertValueEqual(route.modes, Set.of(Mode.LAND), "how it went");
                    helper.assertValueEqual(
                            Set.copyOf(calf.searches), Set.of(SWIM_PRICE), "the search prices");
                    end(helper, mother, calf);
                })
                .thenSucceed();
    }

    /** The price also stays between two searches, and a new price stays after the run. */
    public static void aFollowRunLeavesTheWaterPriceOfACalfAsItIs(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        Dinosaur mother = motherAt(helper, new BlockPos(13, FLOOR_Y, MIDDLE_ROW));
        LoggingRaptor calf = calfOf(helper, mother, new BlockPos(5, FLOOR_Y, MIDDLE_ROW));
        CalfFollow follow = new CalfFollow();
        ServerLevel level = helper.getLevel();
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                follow.tryStart(level, calf, level.getGameTime()),
                                "the calf does not follow"))
                .thenExecute(() -> {
                    assertOwnWaterPrice(helper, calf);
                    calf.setPathfindingMalus(PathType.WATER, RETRY_PRICE);
                    follow.doStop(level, calf, level.getGameTime());
                    helper.assertValueEqual(
                            calf.getPathfindingMalus(PathType.WATER),
                            RETRY_PRICE,
                            "the new price after the run");
                    end(helper, mother, calf);
                })
                .thenSucceed();
    }

    private static Dinosaur motherAt(GameTestHelper helper, BlockPos pos) {
        Dinosaur mother = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), pos, 1);
        mother.setDinoFamilyUuid(UUID.randomUUID());
        return mother;
    }

    /** A hatchling that only follows. */
    private static LoggingRaptor calfOf(GameTestHelper helper, Dinosaur mother, BlockPos pos) {
        LoggingRaptor calf = LoggingRaptor.spawn(helper, pos, 0);
        calf.setDinoFamilyUuid(mother.getFamilyId());
        // Alone: a place in a herd would move it too.
        calf.setAlone(true);
        BabyGameTests.stopStrolls(calf);
        calf.setNoAi(false);
        return calf;
    }

    private static void assertOwnWaterPrice(GameTestHelper helper, Dinosaur animal) {
        helper.assertValueEqual(
                animal.getPathfindingMalus(PathType.WATER),
                PathCosts.of(animal).swim(),
                "the price of water");
    }

    // Bridges and streams.

    /**
     * An adult swims with 1.65 blocks of its body above the water. The whole arena is water, and
     * the bridge leaves a way round it along one wall.
     */
    public static void aSwimmingTriceratopsGoesRoundABridgeOneAboveTheWaterAndUnderOneFiveAbove(
            GameTestHelper helper) {
        fillWater(helper, FIRST_ROW, LAST_ROW, FIRST_ROW, LAST_ROW, DEEP);
        BlockPos west = new BlockPos(7, WATER_Y, 14);
        BlockPos east = new BlockPos(16, WATER_Y, 14);
        fillBridge(helper, WATER_Y + 2, Blocks.STONE);
        Dinosaur triceratops =
                LandPathGameTests.walker(helper, EntityInit.TRICERATOPS.get(), west.below(), 1);
        Route round = new Route(helper, triceratops);
        Route under = new Route(helper, triceratops);
        walkTo(helper, round, east)
                .thenExecute(() -> {
                    helper.assertValueEqual(round.modes, Set.of(Mode.SWIM), "how it went");
                    helper.assertTrue(round.zAt(12) < 10, "it went under at z " + round.zAt(12));
                    fillBridge(helper, WATER_Y + 2, Blocks.AIR);
                    fillBridge(helper, WATER_Y + 6, Blocks.STONE);
                    under.start(west);
                })
                .thenWaitUntil(under::assertArrived)
                .thenExecute(() -> {
                    helper.assertTrue(under.lowestZ > 12, "it went round to z " + under.lowestZ);
                    fillBridge(helper, WATER_Y + 6, Blocks.AIR);
                    end(helper, triceratops);
                })
                .thenSucceed();
    }

    private static void fillBridge(GameTestHelper helper, int y, Block block) {
        fill(helper, 11, 12, y, y, 10, LAST_ROW, block);
    }

    /**
     * A lane 3 blocks wide, with water 1 block deep on the blocks 14 to 16 and the goal 30 blocks
     * ahead. The way is 29.8 blocks long. With the toll in its length it is 37.8, and vanilla's
     * limit is 35.
     */
    public static void aStreamHalfWayDoesNotShortenTheWalk(GameTestHelper helper) {
        for (int z : new int[] {MIDDLE_ROW - 2, MIDDLE_ROW + 2}) {
            fill(helper, 4, 40, FLOOR_Y, FLOOR_Y + 1, z, z, Blocks.STONE);
        }
        fillWater(helper, 20, 22, MIDDLE_ROW - 1, MIDDLE_ROW + 1, 1);
        BlockPos goal = LandPathGameTests.START.east(30);
        Dinosaur triceratops =
                LandPathGameTests.walker(
                        helper, EntityInit.TRICERATOPS.get(), LandPathGameTests.START, 1);
        Route route = new Route(helper, triceratops);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            withPrice(
                                    "water.bank_toll",
                                    0,
                                    () -> assertReaches(helper, triceratops, goal));
                            withPrice("water.bank_toll", 4, () -> route.start(goal));
                        })
                .thenWaitUntil(route::assertArrived)
                .thenExecute(() -> end(helper, triceratops))
                .thenSucceed();
    }

    /**
     * The move of the climb-out lifts the body for 10 ticks to the next place of its path. The path
     * waits, also when the animal asks for another one, and then the animal swims on along it.
     */
    public static void aPathWaitsWhileItsAnimalClimbsOutOfTheWater(GameTestHelper helper) {
        climbsOnItsPath(helper, false);
    }

    /** Vanilla plans a path near a changed block again. Here it does that after the climb. */
    public static void aBlockChangeDuringTheClimbDoesNotTakeThePathAway(GameTestHelper helper) {
        climbsOnItsPath(helper, true);
    }

    private static void climbsOnItsPath(GameTestHelper helper, boolean isBlockChanged) {
        fillWater(helper, FIRST_ROW, LAST_ROW, FIRST_ROW, LAST_ROW, DEEP);
        BlockPos start = new BlockPos(6, WATER_Y, MIDDLE_ROW);
        Dinosaur raptor =
                LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), start.below(), 1);
        HerdMoveControl control = (HerdMoveControl) raptor.getMoveControl();
        PathNavigation navigation = raptor.getNavigation();
        BlockPos goal = new BlockPos(15, WATER_Y, MIDDLE_ROW);
        Lift lift = new Lift();
        Path[] path = new Path[1];
        int[] next = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertReaches(helper, raptor, goal))
                .thenWaitUntil(() -> {
                    // So near that the climb takes the body past the next place.
                    double nextX = navigation.getPath().getNextEntityPos(raptor).x;
                    double away = Math.abs(nextX - raptor.getX());
                    helper.assertTrue(away < 0.8, "the next place is " + away + " away");
                })
                .thenExecute(() -> {
                    path[0] = navigation.getPath();
                    next[0] = path[0].getNextNodeIndex();
                    helper.assertTrue(
                            control.request(MoveOperation.CLIMB_OUT, lift),
                            "the climb does not start");
                    if (isBlockChanged) {
                        helper.setBlock(new BlockPos(11, WATER_Y, MIDDLE_ROW + 1), Blocks.STONE);
                    }
                })
                .thenExecuteFor(
                        LIFT_TICKS - 1,
                        () -> {
                            BlockPos other = helper.absolutePos(start);
                            helper.assertTrue(
                                    navigation.createPath(other, 0) == path[0]
                                            && navigation.getPath() == path[0]
                                            && path[0].getNextNodeIndex() == next[0],
                                    "the path did not wait, in tick " + lift.ticks);
                        })
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                control.moveOperation(), MoveOperation.NONE, "the operation"))
                .thenWaitUntil(() -> {
                    Path now = navigation.getPath();
                    helper.assertTrue(now != null && now.canReach(), "its path is " + now);
                    helper.assertValueEqual(now != path[0], isBlockChanged, "a new path");
                    double x = place(helper, raptor).x;
                    helper.assertTrue(x > 11, "it does not swim on, it is at x " + x);
                })
                .thenExecute(() -> end(helper, raptor))
                .thenSucceed();
    }

    /** A climb over nothing: 2 blocks up, and as far ahead as the longest crossing, 0.6 blocks. */
    private static final class Lift implements BodyMove {
        private int ticks;

        @Override
        public Vec3 motion(Dinosaur animal) {
            this.ticks++;
            return new Vec3(0.06, 0.2, 0);
        }

        @Override
        public boolean afterMove(Dinosaur animal) {
            return this.ticks < LIFT_TICKS;
        }
    }

    /**
     * The clearance box of a Triceratops was 0.8 blocks wider than its body, so it had no room
     * beside a bank. The animal swims to the bank and climbs out.
     */
    public static void aTriceratopsFindsItsWayOutOfDeepWater(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillWater(helper, 4, 12, 6, 18, DEEP);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        BlockPos start = new BlockPos(9, WATER_Y - 1, MIDDLE_ROW);
        Dinosaur animal = LandPathGameTests.walker(helper, type, start, 1);
        Route route = new Route(helper, animal);
        walkTo(helper, route, new BlockPos(16, FLOOR_Y, MIDDLE_ROW))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            route.modes, EnumSet.of(Mode.LAND, Mode.SWIM), "how it went");
                    end(helper, animal);
                })
                .thenSucceed();
    }

    // Uneven bottoms.

    /**
     * The whole arena is water 4 blocks deep, with two strips across it that are 3 deep. Between
     * them the animal floats with its feet 0.19 blocks lower than on a strip.
     */
    public static void anAdultTyrannosaurusSwimsOverABottomOfThreeAndFourBlocks(
            GameTestHelper helper) {
        fillWater(helper, FIRST_ROW, LAST_ROW, FIRST_ROW, LAST_ROW, 4);
        for (int x : new int[] {7, 13}) {
            fill(helper, x, x + 2, WATER_Y - 3, WATER_Y - 3, FIRST_ROW, LAST_ROW, Blocks.STONE);
        }
        BlockPos start = new BlockPos(4, WATER_Y, MIDDLE_ROW);
        Dinosaur tyrannosaurus =
                LandPathGameTests.walker(
                        helper, EntityInit.TYRANNOSAURUS_REX.get(), start.below(2), 1);
        Route route = new Route(helper, tyrannosaurus);
        walkTo(helper, route, new BlockPos(18, WATER_Y, MIDDLE_ROW))
                .thenExecute(() -> {
                    helper.assertValueEqual(route.modes, Set.of(Mode.SWIM), "how it went");
                    assertFeetAt(helper, route, 8.5, -2);
                    assertFeetAt(helper, route, 11.5, -2.191);
                    assertFeetAt(helper, route, 14.5, -2);
                    end(helper, tyrannosaurus);
                })
                .thenSucceed();
    }

    public static void aGallimimusGetsOntoAShelfOneDeepFromWaterThreeDeep(GameTestHelper helper) {
        goesOverShelves(helper, EntityInit.GALLIMIMUS.get(), 3, 1, 1);
    }

    public static void aDilophosaurusGetsOntoAShelfOneDeepFromWaterThreeDeep(
            GameTestHelper helper) {
        goesOverShelves(helper, EntityInit.DILOPHOSAURUS.get(), 3, 1, 1);
    }

    public static void aTyrannosaurusGetsOntoAShelfOneDeepFromWaterThreeDeep(
            GameTestHelper helper) {
        goesOverShelves(helper, EntityInit.TYRANNOSAURUS_REX.get(), 3, 1, 1);
    }

    /** Before the bank, 2 blocks over the first shelf, lies a second one 1 block deep. */
    public static void aTyrannosaurusGetsOntoAShelfTwoDeepFromWaterFourDeep(GameTestHelper helper) {
        goesOverShelves(helper, EntityInit.TYRANNOSAURUS_REX.get(), 4, 2, 1);
    }

    /** Each rise is one block, as high as its step. */
    public static void aTyrannosaurusStepsOntoAShelfTwoDeepFromWaterThreeDeep(
            GameTestHelper helper) {
        goesOverShelves(helper, EntityInit.TYRANNOSAURUS_REX.get(), 3, 2, 0);
    }

    /**
     * The bridge lies 2 blocks over the water and ends before the bank. On the shelf the head of
     * the animal is 0.4 blocks under it. One step over the water the body has no room.
     */
    public static void aGallimimusGetsOntoAShelfUnderALowBridge(GameTestHelper helper) {
        helper.runBeforeTestEnd(() -> fillLowBridge(helper, Blocks.AIR));
        fillLowBridge(helper, Blocks.STONE);
        goesOverShelves(helper, EntityInit.GALLIMIMUS.get(), 3, 1, 1);
    }

    private static void fillLowBridge(GameTestHelper helper, Block block) {
        fill(helper, 7, 13, WATER_Y + 3, WATER_Y + 3, FIRST_ROW, LAST_ROW, block);
    }

    /**
     * An adult swims to a shelf of 4 blocks, goes on over water 1 block deep, also 4 blocks, and
     * walks onto the bank. All of it lies across the whole arena, so there is no way round.
     *
     * @param depth how deep the water is where it starts, in blocks
     * @param shelfDepth how deep it is over the first shelf
     * @param kicks how often the animal kicks itself up on its whole way
     */
    private static void goesOverShelves(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            int depth,
            int shelfDepth,
            int kicks) {
        fillWater(helper, FIRST_ROW, 16, FIRST_ROW, LAST_ROW, depth);
        int lowest = WATER_Y - depth + 1;
        fill(helper, 9, 12, lowest, WATER_Y - shelfDepth, FIRST_ROW, LAST_ROW, Blocks.STONE);
        fill(helper, 13, 16, lowest, WATER_Y - 1, FIRST_ROW, LAST_ROW, Blocks.STONE);
        BlockPos start = new BlockPos(4, lowest, MIDDLE_ROW);
        Dinosaur animal = LandPathGameTests.walker(helper, type, start, 1);
        KickCount kickCount = new KickCount(helper, animal);
        Route route = new Route(helper, animal);
        walkTo(helper, route, new BlockPos(20, FLOOR_Y, MIDDLE_ROW))
                .thenExecute(() -> {
                    assertFeetAt(helper, route, 11, FLOOR_Y - shelfDepth);
                    assertFeetAt(helper, route, 15, FLOOR_Y - 1);
                    assertFeetAt(helper, route, 19, FLOOR_Y);
                    helper.assertValueEqual(
                            route.modes,
                            EnumSet.of(Mode.SWIM, Mode.WADE, Mode.LAND),
                            "how it went");
                    helper.assertValueEqual(kickCount.kicks, kicks, "the kicks");
                    end(helper, animal);
                })
                .thenSucceed();
    }

    /** Counts the kicks of one animal. It looks in each tick. */
    private static final class KickCount {
        private int kicks;
        private boolean isKicking;

        KickCount(GameTestHelper helper, Dinosaur animal) {
            HerdMoveControl control = (HerdMoveControl) animal.getMoveControl();
            helper.onEachTick(() -> {
                boolean wasKicking = this.isKicking;
                this.isKicking = control.moveOperation() == MoveOperation.CLIMB_OUT;
                if (this.isKicking && !wasKicking) {
                    this.kicks++;
                }
            });
        }
    }

    private static void assertFeetAt(GameTestHelper helper, Route route, double x, double height) {
        GrowthGameTests.assertNear(
                helper, route.placeAt(x).y, height, 0.05, "the height of the feet at x " + x);
    }

    // Long swims.

    /**
     * Counted with the speed on land, both seem to stand still, and lose their path in 5 seconds.
     */
    public static void aGallimimusAndATyrannosaurusKeepTheirPathOnALongSwimAtRunSpeed(
            GameTestHelper helper) {
        fillWater(helper, FIRST_ROW, LAST_ROW, FIRST_ROW, LAST_ROW, DEEP);
        LongSwim gallimimus = new LongSwim(helper, EntityInit.GALLIMIMUS.get(), 6);
        LongSwim tyrannosaurus = new LongSwim(helper, EntityInit.TYRANNOSAURUS_REX.get(), 17);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            gallimimus.start(gallimimus.animal.runModifier());
                            tyrannosaurus.start(tyrannosaurus.animal.runModifier());
                        })
                .thenWaitUntil(gallimimus::assertSwamItsPath)
                .thenWaitUntil(tyrannosaurus::assertSwamItsPath)
                .thenExecute(() -> end(helper, gallimimus.animal, tyrannosaurus.animal))
                .thenSucceed();
    }

    /** The swim takes some 700 ticks. The time limit of vanilla for the whole path is 386. */
    public static void aVelociraptorKeepsItsPathOnALongSwimAtWalkSpeed(GameTestHelper helper) {
        fillWater(helper, FIRST_ROW, LAST_ROW, FIRST_ROW, LAST_ROW, DEEP);
        LongSwim raptor = new LongSwim(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE_ROW);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> raptor.start(1))
                .thenWaitUntil(raptor::assertSwamItsPath)
                .thenExecute(() -> end(helper, raptor.animal))
                .thenSucceed();
    }

    /** The wall comes with no block update, so the animal does not plan a new path. */
    public static void aSwimmerBeforeAWallThatItsPathDoesNotKnowIsStuck(GameTestHelper helper) {
        fillWater(helper, FIRST_ROW, LAST_ROW, FIRST_ROW, LAST_ROW, DEEP);
        LongSwim raptor = new LongSwim(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE_ROW);
        PathNavigation navigation = raptor.animal.getNavigation();
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            raptor.start(1);
                            BlockPos first = helper.absolutePos(new BlockPos(6, WATER_Y - 2, 1));
                            BlockPos last = helper.absolutePos(new BlockPos(6, FLOOR_Y + 1, 22));
                            BlockState stone = Blocks.STONE.defaultBlockState();
                            for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
                                helper.getLevel().setBlock(pos, stone, Block.UPDATE_KNOWN_SHAPE);
                            }
                        })
                .thenWaitUntil(() -> {
                    helper.assertTrue(navigation.isStuck(), "the animal is not stuck");
                    helper.assertTrue(navigation.isDone(), "it keeps its path");
                })
                .thenExecute(() -> {
                    double x = place(helper, raptor.animal).x;
                    helper.assertTrue(x > 5 && x < 6, "it is not at the wall, but at x " + x);
                    end(helper, raptor.animal);
                })
                .thenSucceed();
    }

    /** One swim across the arena on a path that nobody plans again. */
    private static final class LongSwim {
        private static final int LEAST_PLACES = 16;

        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final BlockPos goal;
        private @Nullable Path path;

        LongSwim(GameTestHelper helper, EntityType<? extends Dinosaur> type, int z) {
            this.helper = helper;
            BlockPos start = new BlockPos(2, WATER_Y - 1, z);
            this.animal = LandPathGameTests.walker(helper, type, start, 1);
            this.goal = new BlockPos(20, WATER_Y, z);
        }

        void start(double speedModifier) {
            this.path = LandPathGameTests.findPath(this.helper, this.animal, this.goal);
            this.helper.assertTrue(this.path.canReach(), "there is no way over the water");
            this.helper.assertTrue(
                    this.path.getNodeCount() >= LEAST_PLACES,
                    "the path has only " + this.path.getNodeCount() + " places");
            this.animal.getNavigation().moveTo(this.path, speedModifier);
        }

        void assertSwamItsPath() {
            this.helper.assertTrue(
                    this.animal.getNavigation().getPath() == this.path,
                    "it lost its path, it is at " + place(this.helper, this.animal));
            this.helper.assertTrue(
                    this.path.isDone(), "it is only at " + place(this.helper, this.animal));
        }
    }

    // Lily pads.

    /** The pads lie on each block of the pond, and walls of stone keep the animal in it. */
    public static void aSwimmerFindsAPathThroughAPondFullOfLilyPads(GameTestHelper helper) {
        fill(helper, 3, 20, FLOOR_Y, FLOOR_Y + 1, 8, 16, Blocks.STONE);
        fill(helper, 4, 19, FLOOR_Y + 1, FLOOR_Y + 1, 9, 15, Blocks.AIR);
        fillWater(helper, 4, 19, 9, 15, DEEP);
        fill(helper, 4, 19, FLOOR_Y, FLOOR_Y, 9, 15, Blocks.LILY_PAD);
        BlockPos start = new BlockPos(6, WATER_Y, MIDDLE_ROW);
        Dinosaur raptor =
                LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), start.below(), 1);
        Route route = new Route(helper, raptor);
        walkTo(helper, route, new BlockPos(17, WATER_Y, MIDDLE_ROW))
                .thenExecute(() -> {
                    helper.assertValueEqual(route.modes, Set.of(Mode.SWIM), "how it went");
                    end(helper, raptor);
                })
                .thenSucceed();
    }

    /** The pads lie on each block of the water, and it wades through them as if they were none. */
    public static void aGallimimusWadesThroughLilyPadsAndIsNotStopped(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillWater(helper, 9, 14, FIRST_ROW, LAST_ROW, 1);
        fill(helper, 9, 14, FLOOR_Y, FLOOR_Y, FIRST_ROW, LAST_ROW, Blocks.LILY_PAD);
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur animal = LandPathGameTests.walker(helper, type, LandPathGameTests.START, 1);
        Route route = new Route(helper, animal);
        walkTo(helper, route, new BlockPos(18, FLOOR_Y, MIDDLE_ROW))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            route.modes, EnumSet.of(Mode.LAND, Mode.WADE), "how it went");
                    helper.assertTrue(route.lowestY < FLOOR_Y - 0.9, "it walked on the pads");
                    end(helper, animal);
                })
                .thenSucceed();
    }

    /** The environment turns {@code mob_griefing} off, so the pads are ground. */
    public static void withMobGriefingOffThePathGoesOverTheLilyPads(GameTestHelper helper) {
        fillWater(helper, 9, 14, FIRST_ROW, LAST_ROW, 1);
        fill(helper, 9, 14, FLOOR_Y, FLOOR_Y, FIRST_ROW, LAST_ROW, Blocks.LILY_PAD);
        Dinosaur triceratops =
                LandPathGameTests.walker(
                        helper, EntityInit.TRICERATOPS.get(), LandPathGameTests.START, 1);
        Route route = new Route(helper, triceratops);
        walkTo(helper, route, new BlockPos(18, FLOOR_Y, MIDDLE_ROW))
                .thenExecute(() -> {
                    helper.assertTrue(
                            route.lowestY > FLOOR_Y - 0.01, "it went down to " + route.lowestY);
                    end(helper, triceratops);
                })
                .thenSucceed();
    }

    // Prey in water.

    /**
     * A cow is 1.4 blocks high: its eyes are above water that is 1 block deep. The hunter sees both
     * cows, for the pond is so wide that its bank does not hide the one on its ground.
     */
    public static void aHunterTargetsPreyInTheShallowsAndNotPreyUnderWater(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        fillWater(helper, 7, 18, 8, 16, DEEP);
        fillWater(helper, 3, 5, 19, 21, 1);
        LoggingRaptor raptor = LoggingRaptor.spawn(helper, BEFORE_STREAMS);
        LivingEntity diver = spawnPrey(helper, new BlockPos(15, WATER_Y - 2, 12));
        LivingEntity[] wader = new LivingEntity[1];
        boolean[] seen = new boolean[1];
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> makeHunter(raptor))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            seen[0] |= raptor.getSensing().hasLineOfSight(diver);
                            helper.assertTrue(
                                    BrainUtil.getTargetOfEntity(raptor) == null,
                                    "it hunts prey under water");
                        })
                .thenExecute(() -> {
                    helper.assertTrue(seen[0], "it never saw the prey under water");
                    wader[0] = spawnPrey(helper, new BlockPos(4, WATER_Y, 20));
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.getTargetOfEntity(raptor) == wader[0],
                                "it does not hunt prey in the shallows"))
                .thenExecute(() -> {
                    diver.discard();
                    wader[0].discard();
                    end(helper, raptor);
                })
                .thenSucceed();
    }

    private static void makeHunter(Dinosaur raptor) {
        DinoNeedsUtils.setCurrentHunger(raptor, DinoNeedsUtils.getMaxHunger(raptor) * HALF_FULL);
        DinoNeedsUtils.setCurrentStamina(raptor, DinoNeedsUtils.getMaxStamina(raptor));
        raptor.setNoAi(false);
    }

    /** A cow that stays where it is, also in water. */
    private static LivingEntity spawnPrey(GameTestHelper helper, BlockPos pos) {
        Mob cow = helper.spawn(EntityTypes.COW, pos);
        cow.setNoAi(true);
        return cow;
    }

    // Blocks.

    /** One block of water in every row at each of {@link #STREAMS}. */
    static void fillStreams(GameTestHelper helper) {
        for (int x : STREAMS) {
            fillWater(helper, x, x, FIRST_ROW, LAST_ROW, 1);
        }
    }

    /** Fills a pit in the floor with water. Stone lies under it and round its deeper part. */
    static void fillWater(
            GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ, int depth) {
        int lowest = WATER_Y - depth + 1;
        for (int y = lowest - 1; y < WATER_Y; y++) {
            for (int x = firstX - 1; x <= lastX + 1; x++) {
                for (int z = firstZ - 1; z <= lastZ + 1; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (helper.getBlockState(pos).isAir()) {
                        helper.setBlock(pos, Blocks.STONE);
                    }
                }
            }
        }
        fill(helper, firstX, lastX, lowest, WATER_Y, firstZ, lastZ, Blocks.WATER);
        helper.runBeforeTestEnd(() -> drain(helper));
    }

    static void fill(
            GameTestHelper helper,
            int firstX,
            int lastX,
            int firstY,
            int lastY,
            int firstZ,
            int lastZ,
            Block block) {
        BlockPos first = new BlockPos(firstX, firstY, firstZ);
        for (BlockPos pos : BlockPos.betweenClosed(first, new BlockPos(lastX, lastY, lastZ))) {
            helper.setBlock(pos, block);
        }
    }

    /** Takes the animals, the water and what lies on it away. */
    static void end(GameTestHelper helper, Dinosaur... animals) {
        for (Dinosaur animal : animals) {
            animal.discard();
        }
        drain(helper);
    }

    private static void drain(GameTestHelper helper) {
        // No drops and no neighbour updates: water beside a block that goes must not flow.
        int flags =
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
        BlockPos first = new BlockPos(0, WATER_Y - 6, 0);
        BlockPos last = new BlockPos(LAST_ROW, FLOOR_Y, LAST_ROW);
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            BlockState state = helper.getBlockState(pos);
            if (state.is(Blocks.LILY_PAD) || state.is(Blocks.WATER)) {
                Block block = pos.getY() > WATER_Y ? Blocks.AIR : Blocks.STONE;
                BlockPos place = helper.absolutePos(pos);
                helper.getLevel().setBlock(place, block.defaultBlockState(), flags);
            }
        }
    }

    // Walks.

    /** The steps that send an animal to a goal, check that its path reaches it, and wait there. */
    private static GameTestSequence walkTo(GameTestHelper helper, Route route, BlockPos goal) {
        return walk(helper, route, () -> route.start(goal));
    }

    private static GameTestSequence walk(GameTestHelper helper, Route route, Runnable start) {
        return helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, start)
                .thenWaitUntil(route::assertArrived);
    }

    static void assertReaches(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        Path path = LandPathGameTests.findPath(helper, animal, goal);
        helper.assertTrue(
                path.canReach(),
                "no way to " + goal + ", only to " + relative(helper, path.getEndNode()));
    }

    private static void assertAt(GameTestHelper helper, Dinosaur animal, BlockPos pos) {
        Vec3 place = place(helper, animal);
        double away =
                Math.max(
                        Math.abs(place.x - pos.getX() - 0.5), Math.abs(place.z - pos.getZ() - 0.5));
        helper.assertTrue(away < ARRIVAL_BLOCKS, "it is at " + place + " and not at " + pos);
    }

    /** The place of a node in the arena. {@code relativePos} gives it with the other sign. */
    static BlockPos relative(GameTestHelper helper, Node node) {
        return BlockPos.containing(helper.relativeVec(Vec3.atCenterOf(node.asBlockPos())));
    }

    static Vec3 place(GameTestHelper helper, Dinosaur animal) {
        return LandPathGameTests.relative(helper, animal);
    }

    private static void assertNormalPrices(GameTestHelper helper, LoggingRaptor raptor) {
        if (!raptor.searches.isEmpty()) {
            helper.assertValueEqual(
                    raptor.getPathfindingMalus(PathType.WATER), SWIM_PRICE, "the swim price");
        }
    }

    /** Plans a walk with another price in the server config, and puts the price back at once. */
    private static void withPrice(String path, double value, Runnable plan) {
        ModConfigSpec.ConfigValue<Double> price = serverConfig(path);
        double before = price.get();
        price.set(value);
        RuleReloads.changed();
        try {
            plan.run();
        } finally {
            price.set(before);
            RuleReloads.changed();
        }
    }

    @SuppressWarnings("unchecked")
    private static ModConfigSpec.ConfigValue<Double> serverConfig(String path) {
        return (ModConfigSpec.ConfigValue<Double>) NublarConfig.SERVER_SPEC.getValues().get(path);
    }

    /** One walk of one animal, and where it went. */
    static final class Route {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final Set<Mode> modes = EnumSet.noneOf(Mode.class);
        private final List<Vec3> places = new ArrayList<>();
        private BlockPos goal = BlockPos.ZERO;
        private double lowestY = Double.MAX_VALUE;
        private double lowestZ = Double.MAX_VALUE;
        private double highestZ = -Double.MAX_VALUE;

        Route(GameTestHelper helper, Dinosaur animal) {
            this.helper = helper;
            this.animal = animal;
        }

        void start(BlockPos walkGoal) {
            this.goal = walkGoal;
            assertReaches(this.helper, this.animal, walkGoal);
        }

        /** Waits for the end of the walk; notes the place of each tick until then. */
        void assertArrived() {
            this.note();
            this.helper.assertTrue(
                    this.animal.getNavigation().isDone(),
                    "it still walks, it is at " + place(this.helper, this.animal));
            assertAt(this.helper, this.animal, this.goal);
        }

        void note() {
            Vec3 place = place(this.helper, this.animal);
            this.places.add(place);
            this.modes.add(this.animal.waterMode());
            this.lowestY = Math.min(this.lowestY, place.y);
            this.lowestZ = Math.min(this.lowestZ, place.z);
            this.highestZ = Math.max(this.highestZ, place.z);
        }

        /** The z of the animal in the tick in which it was nearest to an x. */
        double zAt(double x) {
            return this.placeAt(x).z;
        }

        /** The place of the animal in the tick in which it was nearest to an x. */
        Vec3 placeAt(double x) {
            Vec3 nearest = this.places.getFirst();
            for (Vec3 place : this.places) {
                if (Math.abs(place.x - x) < Math.abs(nearest.x - x)) {
                    nearest = place;
                }
            }
            return nearest;
        }
    }

    /** A Velociraptor that notes the swim price of each of its path searches. */
    private static final class LoggingRaptor extends CarnivoreDinosaur {
        private final List<Float> searches = new ArrayList<>();

        LoggingRaptor(Level level) {
            super(EntityInit.VELOCIRAPTOR.get(), level, 1);
        }

        static LoggingRaptor spawn(GameTestHelper helper, BlockPos pos) {
            return spawn(helper, pos, 1);
        }

        static LoggingRaptor spawn(GameTestHelper helper, BlockPos pos, double fraction) {
            LoggingRaptor raptor = new LoggingRaptor(helper.getLevel());
            EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
            GrowthGameTests.place(helper, raptor, pos, DefaultBase.cleanGenome(type), fraction);
            return raptor;
        }

        @Override
        public void onPathfindingDone() {
            super.onPathfindingDone();
            this.searches.add(this.getPathfindingMalus(PathType.WATER));
        }

        int retries() {
            int count = 0;
            for (float price : this.searches) {
                count += price == RETRY_PRICE ? 1 : 0;
            }
            return count;
        }

        /** One second search, right after the first search of the walk. */
        void assertRetriedOnce(GameTestHelper helper) {
            helper.assertValueEqual(this.retries(), 1, "the second searches of " + this.searches);
            helper.assertTrue(
                    this.searches.indexOf(RETRY_PRICE) > 0, "it began with a second search");
        }

        @Override
        public float adultScaleOffset() {
            return 0.6F;
        }

        @Override
        public EntityDimensions correctedBaseBox() {
            return EntityDimensions.scalable(0.67F, 2.1F);
        }

        @Override
        public EntityDimensions modelBounds() {
            return EntityDimensions.scalable(10.35F, 3.49F);
        }
    }
}
