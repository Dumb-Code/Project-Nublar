package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.entity.dinosaur.CarnivoreDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.LedgeSwimmer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount.Outcome;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.world.SearchAdmission;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.behaviour.base.GroupBehaviour;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of how a path search of a dinosaur runs and ends (F2.2). Run a test with {@code /test
 * run projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>Most animals have no behaviours, so only the test asks for a path; {@link FewHabits} has one
 * behaviour. Each test has an environment of its own, because it watches that no chunk loads. In
 * the environments of the tests about a refused search only 4 searches run in a tick, as in a
 * normal world, and other askers of the test take these places.
 */
public final class PathSearchGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** About 8 blocks from the start, over open ground. */
    private static final BlockPos FREE_GOAL = new BlockPos(12, FLOOR_Y, 6);

    /** One block with walls round it. */
    private static final BlockPos WALLED_PLACE = new BlockPos(17, FLOOR_Y, 15);

    /** Higher than an animal steps or jumps. */
    private static final int WALL_HEIGHT = 3;

    /** The end of a walk from its goal, in blocks on each axis. */
    private static final double ARRIVAL_BLOCKS = 2.5;

    /** So long after a second search that failed there is no other one for the same goal. */
    private static final int RETRY_TICKS = 40;

    /** So far from the arena no land is loaded. */
    private static final int FAR_BLOCKS = 10_000;

    /** A way from one side of the arena to the other, in blocks. */
    private static final double ARENA_WAY_BLOCKS = 24;

    /** The searches of one tick in the environments of the tests about refusals. */
    private static final int PLACES = 4;

    private static final int LONE_ANIMALS = 10;

    /** The {@code movement.path_node_cap} of all species: the places of a search on land. */
    private static final int NODE_CAP = 200;

    /** The places of a search that comes to water in which the animal swims. */
    private static final int SWIM_PLACES = 560;

    /** A search of an adult Brachiosaurus over 24 blocks reads fewer blocks than this. */
    private static final int MOST_READS = 20_000;

    /** Higher than a Brachiosaurus steps, and as high as its movement box. */
    private static final int TALL_WALL = 6;

    /** A leg of a journey, in an arena 64 blocks long. */
    private static final BlockPos LEG_START = new BlockPos(9, FLOOR_Y, 12);

    private static final BlockPos LEG_GOAL = LEG_START.east(24);

    /** Vanilla gives two places so far apart from north to south the same node number. */
    private static final int SAME_NUMBER_BLOCKS = 256;

    /** The middle of a patch of cactus, snow or fire. */
    private static final BlockPos PATCH = new BlockPos(9, FLOOR_Y, 11);

    /** Ticks for a swimmer to come to rest at its waterline. */
    private static final int FLOAT_TICKS = 40;

    private static final int LAKE_DEPTH = 4;

    /** A Gallimimus needs 30 ticks to the corner of the fence. */
    private static final int ON_FENCE_TICKS = 100;

    private static final float TIRED_SHARE = 0.3F;

    /** The top of a Low Security fence above the ground, in blocks. */
    private static final double FENCE_TOP = 2.76;

    /** The behaviours of {@link FewHabits}, by their names. */
    private static final String WALK = "ChaseWalk";

    private static final String CLIMB_OUT = "ClimbOutOfWater";

    private PathSearchGameTests() {
        throw new AssertionError("No PathSearchGameTests instances");
    }

    /**
     * A walk to a free goal costs one search, however long the animal walks. A goal behind walls
     * costs one search for each request, and a walk to food or water near water one more, but only
     * once in 40 ticks.
     */
    public static void aWalkCountsItsSearches(GameTestHelper helper) {
        wallIn(helper, WALLED_PLACE);
        // Only near water is there a second search.
        WaterPathGameTests.fillWater(helper, 17, 17, 18, 18, 1);
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.GALLIMIMUS.get(), LandPathGameTests.START, 1);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path walk = LandPathGameTests.findPath(helper, animal, FREE_GOAL);
                            helper.assertTrue(walk.canReach(), "no way to the free goal");
                            Path again =
                                    animal.getNavigation()
                                            .createPath(helper.absolutePos(FREE_GOAL), 0);
                            helper.assertTrue(again == walk, "it does not keep the path in use");
                            assertSearches(helper, animal, Map.of(Outcome.FOUND, 1));
                        })
                .thenWaitUntil(() -> assertArrived(helper, animal))
                .thenExecute(() -> {
                    assertSearches(helper, animal, Map.of(Outcome.FOUND, 1));

                    assertNoWay(helper, animal);
                    assertSearches(helper, animal, Map.of(Outcome.FOUND, 1, Outcome.PARTIAL, 1));

                    // As a walk to food or water: the search and the second one.
                    NeedWalkNavigation.name(animal, helper.absolutePos(WALLED_PLACE));
                    assertNoWay(helper, animal);
                    assertSearches(helper, animal, Map.of(Outcome.FOUND, 1, Outcome.PARTIAL, 3));

                    // The second search waits now.
                    assertNoWay(helper, animal);
                    assertSearches(helper, animal, Map.of(Outcome.FOUND, 1, Outcome.PARTIAL, 4));
                })
                .thenExecuteAfter(
                        RETRY_TICKS,
                        () -> {
                            assertNoWay(helper, animal);
                            assertSearches(
                                    helper, animal, Map.of(Outcome.FOUND, 1, Outcome.PARTIAL, 6));
                            WaterPathGameTests.end(helper, animal);
                        })
                .thenSucceed();
    }

    /**
     * An animal behind walls gets a path that ends where it stands. No path comes back only when no
     * search runs: for a goal in land that is not loaded, and for an animal in the air.
     */
    public static void theNavigationTellsHowItsLastSearchEnded(GameTestHelper helper) {
        wallIn(helper, WALLED_PLACE);
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.GALLIMIMUS.get(), LandPathGameTests.START, 1);
        Dinosaur prisoner =
                LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), WALLED_PLACE, 1);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path free = ask(helper, animal, FREE_GOAL);
                            helper.assertTrue(
                                    free != null && free.canReach(), "no way to the free goal");
                            assertLastResult(helper, animal, SearchResult.PATH);

                            assertStaysWalledIn(helper, prisoner);
                            assertUnloadedGoalFails(helper, animal);

                            helper.assertTrue(
                                    ask(helper, animal, FREE_GOAL) != null, "no second path");
                            assertLastResult(helper, animal, SearchResult.PATH);
                            assertFailsInTheAir(helper, animal);
                            assertSearches(helper, animal, Map.of(Outcome.FOUND, 2));

                            animal.discard();
                            prisoner.discard();
                        })
                .thenSucceed();
    }

    private static void assertStaysWalledIn(GameTestHelper helper, Dinosaur prisoner) {
        Path path = ask(helper, prisoner, FREE_GOAL);
        helper.assertTrue(path != null, "the animal behind walls gets no path");
        helper.assertFalse(path.canReach(), "there is a way through the walls");
        helper.assertValueEqual(
                path.getEndNode().asBlockPos(), prisoner.blockPosition(), "the end of the path");
        assertLastResult(helper, prisoner, SearchResult.PATH);
        assertSearches(helper, prisoner, Map.of(Outcome.UNREACHABLE, 1));
    }

    private static void assertUnloadedGoalFails(GameTestHelper helper, Dinosaur animal) {
        BlockPos far = FREE_GOAL.offset(FAR_BLOCKS, 0, 0);
        BlockPos place = helper.absolutePos(far);
        helper.assertFalse(helper.getLevel().isLoaded(place), "the far land is loaded");
        helper.assertTrue(ask(helper, animal, far) == null, "a path to land that is not loaded");
        helper.assertFalse(helper.getLevel().isLoaded(place), "the request loaded the land");
        assertLastResult(helper, animal, SearchResult.FAILED);
    }

    private static void assertFailsInTheAir(GameTestHelper helper, Dinosaur animal) {
        animal.setPos(animal.getX(), animal.getY() + 3, animal.getZ());
        animal.setOnGround(false);
        helper.assertTrue(ask(helper, animal, FREE_GOAL) == null, "it plans a path in the air");
        assertLastResult(helper, animal, SearchResult.FAILED);
    }

    // Many animals want a path in one tick. The level lets 4 searches run in it.

    /** Each has only the walk to its walk target, and they get their goals in one tick. */
    public static void
            tenLoneAnimalsThatAllWantAPathInOneTickSearchFourPerTickAndAllWalkWithinFiveTicks(
                    GameTestHelper helper) {
        List<Dinosaur> animals = new ArrayList<>();
        for (int row = 2; row < 2 + 2 * LONE_ANIMALS; row += 2) {
            animals.add(FewHabits.spawn(helper, new BlockPos(4, FLOOR_Y, row), WALK));
        }
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            for (Dinosaur animal : animals) {
                                sendTo(animal, animal.blockPosition().east(12));
                            }
                        })
                .thenExecuteAfter(
                        5,
                        () -> {
                            Map<Long, Integer> searches = new TreeMap<>();
                            for (Dinosaur animal : animals) {
                                helper.assertTrue(
                                        animal.getNavigation().isInProgress(),
                                        animal + " does not walk");
                                for (SearchCount.Search search : searchesOf(animal)) {
                                    if (search.outcome() != Outcome.REFUSED) {
                                        searches.merge(search.gameTime(), 1, Integer::sum);
                                    }
                                }
                            }
                            helper.assertValueEqual(
                                    List.copyOf(searches.values()),
                                    List.of(4, 4, 2),
                                    "searches per tick");
                        })
                .thenWaitUntil(() -> {
                    for (Dinosaur animal : animals) {
                        double x = LandPathGameTests.relative(helper, animal).x;
                        helper.assertTrue(x > 15, animal + " is only at x " + x);
                    }
                })
                .thenExecute(() -> endCount(animals.toArray(Dinosaur[]::new)))
                .thenSucceed();
    }

    /** Other animals take the places of two ticks. In the third one it gets its path and goes. */
    public static void aRefusedNeedWalkKeepsItsGoalAndWritesNoCannotReachTime(
            GameTestHelper helper) {
        Dinosaur animal = FewHabits.spawn(helper, LandPathGameTests.START, WALK);
        Crowd crowd = new Crowd(helper, 2);
        WalkTarget[] walk = new WalkTarget[1];
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            BlockPos goal = helper.absolutePos(FREE_GOAL);
                            walk[0] = sendTo(animal, goal);
                            NeedWalkNavigation.name(animal, goal);
                            crowd.askForNextTick();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertWaits(helper, animal, walk[0], 1);
                            crowd.askForNextTick();
                        })
                .thenExecuteAfter(1, () -> assertWaits(helper, animal, walk[0], 2))
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertSearches(
                                    helper, animal, Map.of(Outcome.REFUSED, 2, Outcome.FOUND, 1));
                            helper.assertTrue(
                                    animal.getNavigation().isInProgress(), "it does not walk");
                        })
                .thenWaitUntil(() -> assertArrived(helper, animal))
                .thenExecute(() -> endCount(animal))
                .thenSucceed();
    }

    private static void assertWaits(
            GameTestHelper helper, Dinosaur animal, WalkTarget walk, int refusals) {
        assertLastResult(helper, animal, SearchResult.REFUSED);
        assertSearches(helper, animal, Map.of(Outcome.REFUSED, refusals));
        helper.assertTrue(
                BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET) == walk,
                "it lost its goal");
        helper.assertFalse(
                BrainUtil.hasMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE),
                "it takes its goal for one that it cannot reach");
        helper.assertTrue(animal.getNavigation().isDone(), "it walks to another place");
    }

    /**
     * Two behaviours of an animal can each want a way in every tick, as those of a swimmer that
     * hunts and looks for a bank. The second one does not take the place of the first in the line.
     */
    public static void fiveAnimalsThatEachAskForTwoWaysInEachTickAllGetAPath(
            GameTestHelper helper) {
        List<Dinosaur> waiting = new ArrayList<>();
        for (int row = 3; row <= 19; row += 4) {
            BlockPos start = new BlockPos(4, FLOOR_Y, row);
            waiting.add(LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), start, 1));
        }
        List<Dinosaur> animals = List.copyOf(waiting);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            takePlaces(helper, PLACES);
                            waiting.removeIf(animal -> asksForTwoWays(helper, animal));
                            helper.assertValueEqual(waiting.size(), 5, "the animals that wait");
                        })
                .thenExecuteFor(5, () -> waiting.removeIf(animal -> asksForTwoWays(helper, animal)))
                .thenExecute(() -> {
                    helper.assertValueEqual(waiting.size(), 0, "the animals with no path");
                    endCount(animals.toArray(Dinosaur[]::new));
                })
                .thenSucceed();
    }

    /** Asks for the ways to two places as two behaviours do. Returns whether it got one. */
    private static boolean asksForTwoWays(GameTestHelper helper, Dinosaur animal) {
        BlockPos start = relative(helper, animal.blockPosition());
        return ask(helper, animal, start.east(12)) != null
                || ask(helper, animal, start.east(6)) != null;
    }

    /** The walk of an animal is over while its search waits: it has no walk target any more. */
    public static void aWalkThatEndsWhileItsSearchWaitsHoldsNoPlaceInTheLine(
            GameTestHelper helper) {
        leaveTheLine(helper, animal -> BrainUtil.clearMemory(animal, MemoryModuleType.WALK_TARGET));
    }

    /** The land of an animal unloads while its search waits. */
    public static void anAnimalThatUnloadsWhileItsSearchWaitsHoldsNoPlaceInTheLine(
            GameTestHelper helper) {
        leaveTheLine(helper, animal -> animal.setRemoved(Entity.RemovalReason.UNLOADED_TO_CHUNK));
    }

    /** An animal dies while its search waits. Its body stays in the world for the death clip. */
    public static void anAnimalThatDiesWhileItsSearchWaitsHoldsNoPlaceInTheLine(
            GameTestHelper helper) {
        leaveTheLine(helper, animal -> animal.kill(helper.getLevel()));
    }

    /**
     * An animal is refused, and in the next tick it still holds one of the 4 places. Then it goes,
     * and in the tick after that another animal gets the last place.
     *
     * @param end what happens to the one that waits
     */
    private static void leaveTheLine(GameTestHelper helper, Consumer<Dinosaur> end) {
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        BlockPos start = LandPathGameTests.START;
        Dinosaur waiting = LandPathGameTests.walker(helper, type, start.north(5), 1);
        Dinosaur next = LandPathGameTests.walker(helper, type, start.south(5), 1);
        BlockPos goal = start.north(5).east(6);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            takePlaces(helper, PLACES);
                            BrainUtil.setMemory(
                                    waiting,
                                    MemoryModuleType.WALK_TARGET,
                                    new WalkTarget(helper.absolutePos(goal), 1, 0));
                            assertRefused(helper, waiting, goal);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            takePlaces(helper, PLACES - 1);
                            helper.assertFalse(
                                    gateOf(helper)
                                            .admitNoQueue(
                                                    UUID.randomUUID(),
                                                    helper.getLevel().getGameTime()),
                                    "the animal that waits holds no place");
                            end.accept(waiting);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            takePlaces(helper, PLACES - 1);
                            helper.assertTrue(
                                    ask(helper, next, start.south(5).east(6)) != null,
                                    "it waits behind an animal that asks no more");
                            next.discard();
                            if (!waiting.isRemoved()) {
                                waiting.discard();
                            }
                        })
                .thenSucceed();
    }

    /** The lead asks for a way in each tick. The holder goes 2 blocks to the side. */
    public static void anAnimalOnALeadKeepsItsPathWhileItsNextSearchIsRefused(
            GameTestHelper helper) {
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.GALLIMIMUS.get(), LandPathGameTests.START, 1);
        Mob holder =
                helper.spawnWithNoFreeWill(EntityTypes.CHICKEN, LandPathGameTests.START.east(4));
        Crowd crowd = new Crowd(helper, 2);
        Path[] first = new Path[1];
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> animal.setLeashedTo(holder, true))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                animal.getNavigation().isInProgress(), "it does not follow"))
                .thenExecute(() -> {
                    first[0] = animal.getNavigation().getPath();
                    holder.setPos(holder.position().add(0, 0, 2));
                    crowd.askForNextTick();
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertKeepsPath(helper, animal, first[0]);
                            crowd.askForNextTick();
                        })
                .thenExecuteAfter(1, () -> assertKeepsPath(helper, animal, first[0]))
                .thenExecuteAfter(
                        1,
                        () -> {
                            Path next = animal.getNavigation().getPath();
                            helper.assertTrue(
                                    next != null && next != first[0], "it has no new path");
                            animal.removeLeash();
                            holder.discard();
                            endCount(animal);
                        })
                .thenSucceed();
    }

    /** Its prey goes 3 blocks away when the hunter is near it. */
    public static void aHunterNearTheEndOfItsPathKeepsThatPathWhileItsNextSearchIsRefused(
            GameTestHelper helper) {
        Dinosaur hunter = FewHabits.spawn(helper, LandPathGameTests.START, WALK);
        Mob prey = helper.spawn(EntityTypes.COW, FREE_GOAL.offset(2, 0, 4));
        prey.setNoAi(true);
        Crowd crowd = new Crowd(helper, 2);
        Path[] first = new Path[1];
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            BrainUtil.setTargetOfEntity(hunter, prey);
                            BrainUtil.setMemory(
                                    hunter,
                                    MemoryModuleType.WALK_TARGET,
                                    new WalkTarget(new EntityTracker(prey, false), 1, 0));
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(hunter.distanceTo(prey) < 2.2, "it is not near its prey"))
                .thenExecute(() -> {
                    first[0] = hunter.getNavigation().getPath();
                    helper.assertTrue(first[0] != null, "it does not walk");
                    assertSearches(helper, hunter, Map.of(Outcome.FOUND, 1));
                    prey.setPos(prey.position().add(3, 0, 0));
                    crowd.askForNextTick();
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertKeepsPath(helper, hunter, first[0]);
                            crowd.askForNextTick();
                        })
                .thenExecuteAfter(1, () -> assertKeepsPath(helper, hunter, first[0]))
                .thenExecuteAfter(
                        1,
                        () -> {
                            Path next = hunter.getNavigation().getPath();
                            helper.assertTrue(
                                    next != null && next != first[0], "it has no new path");
                            helper.assertValueEqual(
                                    next.getTarget(),
                                    prey.blockPosition(),
                                    "the end of the new path");
                            prey.discard();
                            endCount(hunter);
                        })
                .thenSucceed();
    }

    private static void assertKeepsPath(GameTestHelper helper, Dinosaur animal, Path path) {
        assertLastResult(helper, animal, SearchResult.REFUSED);
        helper.assertTrue(animal.getNavigation().getPath() == path, "it lost its path");
        helper.assertTrue(animal.getNavigation().isInProgress(), "it does not walk on");
    }

    /**
     * One place is left in the tick: the first search takes it. The next request begins with the
     * second one, which finds the way over the streams.
     */
    public static void aRefusedSecondTryNearWaterRunsInALaterTick(GameTestHelper helper) {
        WaterPathGameTests.fillStreams(helper);
        Dinosaur animal = velociraptorBeforeStreams(helper);
        BlockPos goal = WaterPathGameTests.BEHIND_STREAMS;
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            takePlaces(helper, PLACES - 1);
                            NeedWalkNavigation.name(animal, helper.absolutePos(goal));
                            assertRefused(helper, animal, goal);
                            assertSearches(
                                    helper, animal, Map.of(Outcome.PARTIAL, 1, Outcome.REFUSED, 1));
                            assertRefused(helper, animal, goal);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            Path path = ask(helper, animal, goal);
                            helper.assertTrue(
                                    path != null && path.canReach(), "no way over the streams");
                            assertLastResult(helper, animal, SearchResult.PATH);
                            assertSearches(
                                    helper,
                                    animal,
                                    Map.of(
                                            Outcome.PARTIAL,
                                            1,
                                            Outcome.REFUSED,
                                            2,
                                            Outcome.FOUND,
                                            1));
                            WaterPathGameTests.end(helper, animal);
                            endCount(animal);
                        })
                .thenSucceed();
    }

    public static void
            aHunterOnOneRouteWhoseSecondTryForANewGoalIsRefusedNeverGetsTheOldRouteAsThePathToTheNewGoal(
                    GameTestHelper helper) {
        WaterPathGameTests.fillStreams(helper);
        Dinosaur hunter = velociraptorBeforeStreams(helper);
        BlockPos oldGoal = WaterPathGameTests.BEFORE_STREAMS.north(8);
        BlockPos newGoal = WaterPathGameTests.BEHIND_STREAMS;
        Mob prey = helper.spawn(EntityTypes.COW, newGoal);
        prey.setNoAi(true);
        BlockPos place = helper.absolutePos(newGoal);
        Path[] oldRoute = new Path[1];
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> oldRoute[0] = LandPathGameTests.findPath(helper, hunter, oldGoal))
                .thenExecuteAfter(
                        1,
                        () -> {
                            BrainUtil.setTargetOfEntity(hunter, prey);
                            takePlaces(helper, PLACES - 1);
                            Path path = hunter.getNavigation().createPath(place, 0);
                            helper.assertTrue(path == null, "a path for a refused search");
                            assertKeepsPath(helper, hunter, oldRoute[0]);
                            helper.assertValueEqual(
                                    hunter.getNavigation().getTargetPos(),
                                    helper.absolutePos(oldGoal),
                                    "the goal of the path in use");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            takePlaces(helper, PLACES - 1);
                            Path path = hunter.getNavigation().createPath(place, 0);
                            helper.assertTrue(
                                    path != null && path.canReach(), "no way to the prey");
                            helper.assertTrue(
                                    path != oldRoute[0], "the old route is the way to the prey");
                            helper.assertValueEqual(path.getTarget(), place, "the end of the path");
                            assertSearches(
                                    helper,
                                    hunter,
                                    Map.of(
                                            Outcome.PARTIAL,
                                            1,
                                            Outcome.REFUSED,
                                            1,
                                            Outcome.FOUND,
                                            2));
                            prey.discard();
                            WaterPathGameTests.end(helper, hunter);
                            endCount(hunter);
                        })
                .thenSucceed();
    }

    /**
     * The prey stands behind walls to the east of the hunter, near water. While the second try
     * waits it comes to stand behind walls to the west, so that try finds no way either.
     */
    public static void aHunterWhosePreyGoesElsewhereWhileItsSecondTryWaitsGetsNoWayToTheOldPlace(
            GameTestHelper helper) {
        BlockPos start = new BlockPos(11, FLOOR_Y, 12);
        BlockPos oldPlace = WALLED_PLACE;
        BlockPos newPlace = new BlockPos(4, FLOOR_Y, 10);
        wallIn(helper, oldPlace);
        wallIn(helper, newPlace);
        WaterPathGameTests.fillWater(helper, 11, 12, 15, 15, 1);
        Dinosaur hunter = LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), start, 1);
        Mob prey = helper.spawn(EntityTypes.COW, oldPlace);
        prey.setNoAi(true);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            BrainUtil.setTargetOfEntity(hunter, prey);
                            takePlaces(helper, PLACES - 1);
                            assertRefused(helper, hunter, oldPlace);
                            assertSearches(
                                    helper, hunter, Map.of(Outcome.PARTIAL, 1, Outcome.REFUSED, 1));
                            prey.snapTo(helper.absoluteVec(Vec3.atBottomCenterOf(newPlace)));
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            Path path = ask(helper, hunter, newPlace);
                            assertSearches(
                                    helper, hunter, Map.of(Outcome.PARTIAL, 2, Outcome.REFUSED, 1));
                            helper.assertTrue(path != null, "no path at all");
                            helper.assertValueEqual(
                                    path.getTarget(),
                                    helper.absolutePos(newPlace),
                                    "the goal of the path");
                            int endX = relative(helper, path.getEndNode().asBlockPos()).getX();
                            helper.assertTrue(endX < start.getX(), "the path leads to x " + endX);
                            prey.discard();
                            WaterPathGameTests.end(helper, hunter);
                            endCount(hunter);
                        })
                .thenSucceed();
    }

    /** The first animal shows which ledge a search with no refusal takes from this place. */
    public static void aRefusedLedgeSearchMarksNoLedgeFailedAndGoesOnInTheNextTick(
            GameTestHelper helper) {
        SwimLake lake = smallLake(helper);
        List<Dinosaur> swimmers = new ArrayList<>();
        swimmers.add(lake.swimmer(EntityInit.VELOCIRAPTOR.get(), 1, 10, 11));
        BlockPos[] ledge = new BlockPos[1];
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        FLOAT_TICKS,
                        () -> {
                            ledge[0] = findLedge(helper, swimmers.getFirst()).getTarget();
                            swimmers.removeFirst().discard();
                        })
                .thenExecuteAfter(
                        1,
                        () -> swimmers.add(lake.swimmer(EntityInit.VELOCIRAPTOR.get(), 1, 10, 11)))
                .thenExecuteAfter(
                        FLOAT_TICKS,
                        () -> {
                            Dinosaur second = swimmers.getFirst();
                            takePlaces(helper, PLACES);
                            for (int i = 0; i < 2; i++) {
                                Path way = climber(second).findPathToLedge();
                                helper.assertTrue(way == null, "a way for a refused search");
                                assertLastResult(helper, second, SearchResult.REFUSED);
                            }
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            Dinosaur second = swimmers.getFirst();
                            helper.assertValueEqual(
                                    findLedge(helper, second).getTarget(), ledge[0], "the ledge");
                            assertSearches(
                                    helper, second, Map.of(Outcome.REFUSED, 2, Outcome.FOUND, 1));
                            lake.end(second);
                            endCount(second);
                        })
                .thenSucceed();
    }

    /** With no refusal it asks once in 100 ticks. The tick of its first search is by its id. */
    public static void aSwimmerWhoseClimbOutSearchIsRefusedAsksAgainInTheNextTick(
            GameTestHelper helper) {
        SwimLake lake = smallLake(helper);
        Dinosaur swimmer = FewHabits.spawn(helper, new BlockPos(11, FLOOR_Y - 2, 11), CLIMB_OUT);
        Crowd crowd = new Crowd(helper, 2);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenWaitUntil(() -> crowd.assertComesBefore(swimmer))
                .thenExecute(() -> {
                    assertSearches(helper, swimmer, Map.of(Outcome.REFUSED, 1));
                    crowd.askForNextTick();
                })
                .thenExecuteAfter(
                        1, () -> assertSearches(helper, swimmer, Map.of(Outcome.REFUSED, 2)))
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertSearches(
                                    helper, swimmer, Map.of(Outcome.REFUSED, 2, Outcome.FOUND, 1));
                            helper.assertTrue(
                                    swimmer.getNavigation().isInProgress(), "it stays there");
                        })
                .thenWaitUntil(() -> lake.assertOnBank(swimmer))
                .thenExecute(() -> {
                    lake.end(swimmer);
                    endCount(swimmer);
                })
                .thenSucceed();
    }

    /**
     * No ledge is in reach, so it looks for a way to the bank 18 blocks away. A refused search that
     * closed the bank would end the run, and the next one comes 200 ticks later.
     *
     * <p>Its environment sets {@code water.bank_search_radius} to 18. The search looks through
     * walls, and with the 32 blocks of a normal world it found the floor of the arenas beside this
     * one: a second bank, for which it asks once more.
     */
    public static void aRefusedBankSearchClosesNoBank(GameTestHelper helper) {
        SwimLake lake = SwimLake.pit(helper, 1, 42, 1, 22, LAKE_DEPTH);
        TestSwimmer swimmer = lake.add(TestSwimmer.onlySeeking(helper), 1, 25, 12);
        lake.setStamina(swimmer, TIRED_SHARE);
        WalkTarget old = sendTo(swimmer, helper.absolutePos(new BlockPos(30, FLOOR_Y - 1, 12)));
        Crowd crowd = new Crowd(helper, 2);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenWaitUntil(() -> crowd.assertComesBefore(swimmer))
                .thenExecute(() -> {
                    assertStillSeeks(helper, swimmer, old, 1);
                    crowd.askForNextTick();
                })
                .thenExecuteAfter(1, () -> assertStillSeeks(helper, swimmer, old, 2))
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertSearches(
                                    helper,
                                    swimmer,
                                    Map.of(Outcome.REFUSED, 2, Outcome.PARTIAL, 1));
                            helper.assertTrue(swimmer.seeksBank(), "it gave up");
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertValueEqual(swimmer.searches.size(), 1, "the runs");
                            helper.assertTrue(
                                    swimmer.getNavigation().isInProgress(), "it does not swim");
                            BlockPos bank = swimmer.getNavigation().getPath().getTarget();
                            helper.assertTrue(
                                    TestSwimmer.walksTo(swimmer, bank), "not to the bank");
                            double way = Math.abs(bank.getX() + 0.5 - swimmer.getX());
                            helper.assertTrue(way > 15, "the bank is only " + way + " blocks away");
                            lake.end(swimmer);
                            endCount(swimmer);
                        })
                .thenSucceed();
    }

    private static void assertStillSeeks(
            GameTestHelper helper, TestSwimmer swimmer, WalkTarget walk, int refusals) {
        assertSearches(helper, swimmer, Map.of(Outcome.REFUSED, refusals));
        helper.assertTrue(swimmer.seeksBank(), "it gave up");
        helper.assertTrue(
                BrainUtil.getMemory(swimmer, MemoryModuleType.WALK_TARGET) == walk,
                "it lost the walk target that it had");
    }

    /** A block changed beside its path. Without the path its walk would end. */
    public static void aRefusedPlanAfterABlockChangeKeepsThePathAndRunsInTheNextTick(
            GameTestHelper helper) {
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.GALLIMIMUS.get(), LandPathGameTests.START, 1);
        Path[] first = new Path[1];
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> first[0] = LandPathGameTests.findPath(helper, animal, FREE_GOAL))
                .thenExecuteAfter(
                        1,
                        () -> {
                            takePlaces(helper, PLACES);
                            SearchControl.of(animal).requestReplacement();
                            assertKeepsPath(helper, animal, first[0]);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            Path next = animal.getNavigation().getPath();
                            helper.assertTrue(
                                    next != null && next != first[0], "it has no new path");
                            helper.assertValueEqual(
                                    next.getTarget(), first[0].getTarget(), "its goal");
                            assertSearches(
                                    helper, animal, Map.of(Outcome.REFUSED, 1, Outcome.FOUND, 2));
                            endCount(animal);
                        })
                .thenSucceed();
    }

    // After a search that failed.

    public static void aChangedGoalInTheTickOfAFailedSearchIsRefusedAndRunsInTheNextTick(
            GameTestHelper helper) {
        wallIn(helper, WALLED_PLACE);
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.VELOCIRAPTOR.get(), LandPathGameTests.START, 1);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            assertNoWay(helper, animal);
                            assertLastResult(helper, animal, SearchResult.PATH);
                            assertRefused(helper, animal, FREE_GOAL);
                            assertSearches(
                                    helper, animal, Map.of(Outcome.PARTIAL, 1, Outcome.REFUSED, 1));
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            Path path = ask(helper, animal, FREE_GOAL);
                            helper.assertTrue(
                                    path != null && path.canReach(), "no way to the free goal");
                            endCount(animal);
                        })
                .thenSucceed();
    }

    public static void aBoxedInAnimalFailsAtMostOneNewSearchPerTick(GameTestHelper helper) {
        wallIn(helper, WALLED_PLACE);
        Dinosaur prisoner =
                LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), WALLED_PLACE, 1);
        int[] ticks = new int[1];
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenIdle(LandPathGameTests.STAND_TICKS)
                .thenExecuteFor(
                        3,
                        () -> {
                            ticks[0]++;
                            for (int away = 2; away <= 10; away += 2) {
                                ask(helper, prisoner, WALLED_PLACE.west(away));
                            }
                            assertSearches(
                                    helper,
                                    prisoner,
                                    Map.of(
                                            Outcome.UNREACHABLE,
                                            ticks[0],
                                            Outcome.REFUSED,
                                            4 * ticks[0]));
                        })
                .thenExecute(() -> endCount(prisoner))
                .thenSucceed();
    }

    /** The second search near water, and a new plan of the same way. */
    public static void aSecondTryForTheSameTargetIsNotThrottled(GameTestHelper helper) {
        wallIn(helper, WALLED_PLACE);
        WaterPathGameTests.fillWater(helper, 17, 17, 18, 18, 1);
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.VELOCIRAPTOR.get(), LandPathGameTests.START, 1);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            NeedWalkNavigation.name(animal, helper.absolutePos(WALLED_PLACE));
                            assertNoWay(helper, animal);
                            assertSearches(helper, animal, Map.of(Outcome.PARTIAL, 2));
                            assertNoWay(helper, animal);
                            assertSearches(helper, animal, Map.of(Outcome.PARTIAL, 3));
                            WaterPathGameTests.end(helper, animal);
                            endCount(animal);
                        })
                .thenSucceed();
    }

    // What one search costs.

    /** The goal has walls round it, so the search looks at each place that it may. */
    public static void aBrachiosaurusSearchVisitsNoMoreNodesThanItsCap(GameTestHelper helper) {
        wallIn(helper, WALLED_PLACE);
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.BRACHIOSAURUS.get(), LandPathGameTests.START, 1);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            assertNoWay(helper, animal);
                            assertStopsAtTheCap(helper, SearchCount.visitedNodes());
                            endCount(animal);
                        })
                .thenSucceed();
    }

    /**
     * A Triceratops wades in water 1 block deep, so such a pond is ground for its search. Then the
     * pond is deep, but the search has land enough and does not come to a place in the water.
     */
    public static void aSearchOnLandBesideAShallowPondStopsAtTwoHundredPlaces(
            GameTestHelper helper) {
        WaterPathGameTests.fillWater(helper, 12, 20, 6, 10, 1);
        searchesBehindTheWalls(
                helper,
                animal -> {
                    assertStopsAtTheCap(helper, SearchCount.visitedNodes());
                    WaterPathGameTests.fillWater(helper, 12, 20, 6, 10, 3);
                    assertNoWay(helper, animal);
                    assertStopsAtTheCap(helper, SearchCount.visitedNodes());
                });
    }

    /**
     * A river lies before the goal. With the swim off, as on some journeys, the animal has only the
     * 168 places of its own bank.
     */
    public static void aSearchThatComesToDeepWaterLooksAtMoreThanTwoHundredPlaces(
            GameTestHelper helper) {
        WaterPathGameTests.fillWater(helper, 10, 13, 1, 22, 3);
        searchesBehindTheWalls(
                helper,
                animal -> {
                    int nodes = SearchCount.visitedNodes();
                    helper.assertTrue(
                            nodes > NODE_CAP + 50 && nodes <= SWIM_PLACES,
                            "it looked at " + nodes + " places");
                    limit(helper, animal, WALLED_PLACE, 2, false);
                    assertNoWay(helper, animal);
                    int dry = SearchCount.visitedNodes();
                    helper.assertTrue(dry <= NODE_CAP, "with no swim " + dry + " places");
                });
    }

    /** The goal has walls round it, so the search ends only when it may look at no more places. */
    private static void searchesBehindTheWalls(GameTestHelper helper, Consumer<Dinosaur> check) {
        wallIn(helper, WALLED_PLACE);
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.TRICERATOPS.get(), LandPathGameTests.START, 1);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            assertNoWay(helper, animal);
                            check.accept(animal);
                            WaterPathGameTests.end(helper, animal);
                            endCount(animal);
                        })
                .thenSucceed();
    }

    private static void assertStopsAtTheCap(GameTestHelper helper, int nodes) {
        helper.assertTrue(
                nodes <= NODE_CAP && nodes > NODE_CAP - 5, "it looked at " + nodes + " places");
    }

    /** A leg of a journey on open ground, and one with a wall 7 blocks wide in the way. */
    public static void eachSpeciesStillFindsATwentyFourBlockLeg(GameTestHelper helper) {
        List<Dinosaur> animals = new ArrayList<>();
        for (EntityType<? extends Dinosaur> type : species()) {
            animals.add(LandPathGameTests.walker(helper, type, LEG_START, 1));
        }
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> animals.forEach(animal -> assertLeg(helper, animal, "open ground")))
                .thenExecuteAfter(
                        1,
                        () -> {
                            fillStone(helper, 20, 21, 8, 14);
                            animals.forEach(animal -> assertLeg(helper, animal, "a wall"));
                            endCount(animals.toArray(Dinosaur[]::new));
                        })
                .thenSucceed();
    }

    private static void assertLeg(GameTestHelper helper, Dinosaur animal, String scene) {
        Path path = ask(helper, animal, LEG_GOAL);
        helper.assertTrue(
                path != null && path.canReach(),
                animal
                        + " finds no way of 24 blocks with "
                        + scene
                        + ", it looked at "
                        + SearchCount.visitedNodes()
                        + " places");
    }

    // The start of a search.

    /** Vanilla starts a wide body up to a block beside the place where it stands. */
    public static void
            anAdultTyrannosaurusBesideAWallAndAnAdultBrachiosaurusInADoorwayThreeWideEachFindAPathOnTheFirstSearch(
                    GameTestHelper helper) {
        // The wall fills the rows 1 to 5, and the doorway the rows 14 to 16.
        fillStone(helper, 4, 18, 1, 5);
        fillWall(helper, 8, 9, 10, 13, TALL_WALL);
        fillWall(helper, 8, 9, 17, 22, TALL_WALL);
        Dinosaur tyrannosaurus =
                LandPathGameTests.walker(
                        helper, EntityInit.TYRANNOSAURUS_REX.get(), new BlockPos(6, FLOOR_Y, 7), 1);
        Dinosaur brachiosaurus =
                LandPathGameTests.walker(
                        helper, EntityInit.BRACHIOSAURUS.get(), new BlockPos(8, FLOOR_Y, 15), 1);
        putAt(helper, tyrannosaurus, 6.5, 6.79);
        putAt(helper, brachiosaurus, 9, 15.5);
        List<AABB> walls =
                List.of(
                        new AABB(4, FLOOR_Y, 1, 19, FLOOR_Y + WALL_HEIGHT, 6),
                        new AABB(8, FLOOR_Y, 10, 10, FLOOR_Y + TALL_WALL, 14),
                        new AABB(8, FLOOR_Y, 17, 10, FLOOR_Y + TALL_WALL, 23));
        WalkVerdict verdict = WalkVerdict.of(helper, walls);
        verdict.watch(tyrannosaurus);
        verdict.watch(brachiosaurus);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            assertStartsUnderTheBody(
                                    helper, tyrannosaurus, new BlockPos(17, FLOOR_Y, 6));
                            assertStartsUnderTheBody(
                                    helper, brachiosaurus, new BlockPos(17, FLOOR_Y, 15));
                        })
                .thenWaitUntil(() -> {
                    for (Dinosaur animal : List.of(tyrannosaurus, brachiosaurus)) {
                        double walked = verdict.walkedBlocks(animal);
                        helper.assertTrue(walked > 7, animal + " walked only " + walked);
                    }
                })
                .thenExecute(() -> endCount(tyrannosaurus, brachiosaurus))
                .thenSucceed();
    }

    private static void assertStartsUnderTheBody(
            GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        Path path = LandPathGameTests.findPath(helper, animal, goal);
        helper.assertTrue(path.canReach(), "no way for " + animal);
        assertSearches(helper, animal, Map.of(Outcome.FOUND, 1));
        Vec3 start = path.getEntityPosAtNode(animal, 0);
        double away =
                Math.max(Math.abs(start.x - animal.getX()), Math.abs(start.z - animal.getZ()));
        helper.assertTrue(away <= 0.51, animal + " starts " + away + " blocks beside its place");
    }

    // Hazards.

    /**
     * Cacti on every second place round it, as in a field, so each way out goes over one of them.
     */
    public static void aGallimimusStandingInACactusPatchWalksOutOfIt(GameTestHelper helper) {
        for (int x = PATCH.getX() - 2; x <= PATCH.getX() + 2; x++) {
            for (int z = PATCH.getZ() - 2; z <= PATCH.getZ() + 2; z++) {
                if ((x + z - PATCH.getX() - PATCH.getZ()) % 2 != 0) {
                    BlockPos place = new BlockPos(x, FLOOR_Y, z);
                    helper.setBlock(place.below(), Blocks.SAND);
                    helper.setBlock(place, Blocks.CACTUS);
                }
            }
        }
        walksOutOfThePatch(helper, 0.13);
    }

    public static void aGallimimusStandingInPowderSnowWalksOutOfIt(GameTestHelper helper) {
        fillPatch(helper, FLOOR_Y, Blocks.POWDER_SNOW);
        walksOutOfThePatch(helper, 0);
    }

    /** Rain does not put out the fire of souls. */
    public static void aGallimimusStandingInAFireWalksOutOfIt(GameTestHelper helper) {
        fillPatch(helper, FLOOR_Y - 1, Blocks.SOUL_SOIL);
        fillPatch(helper, FLOOR_Y, Blocks.SOUL_FIRE);
        walksOutOfThePatch(helper, 0);
    }

    /**
     * The animal stands in a patch of powder snow. On its straight way lies another one, then fire,
     * and then powder snow in the ground, level with it. There is room beside each of them. Vanilla
     * takes the top of powder snow for ground, but a dinosaur sinks into it.
     */
    public static void aWayOutOfAPatchLeadsIntoNoOtherHazard(GameTestHelper helper) {
        fillPatch(helper, FLOOR_Y, Blocks.POWDER_SNOW);
        List<BlockPos> others = new ArrayList<>();
        fillStrip(helper, 13, FLOOR_Y, Blocks.POWDER_SNOW, others);
        fillStrip(helper, 15, FLOOR_Y - 1, Blocks.SOUL_SOIL, new ArrayList<>());
        fillStrip(helper, 15, FLOOR_Y, Blocks.SOUL_FIRE, others);
        fillStrip(helper, 17, FLOOR_Y - 1, Blocks.POWDER_SNOW, others);
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), PATCH, 1);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            BlockPos goal = new BlockPos(20, FLOOR_Y, PATCH.getZ());
                            Path way = ask(helper, animal, goal);
                            helper.assertTrue(way != null && way.canReach(), "no way out");
                            for (int i = 0; i < way.getNodeCount(); i++) {
                                BlockPos place = relative(helper, way.getNodePos(i));
                                helper.assertFalse(
                                        others.contains(place) || others.contains(place.below()),
                                        "it goes into another hazard at " + place);
                            }
                            animal.discard();
                            fillPatch(helper, FLOOR_Y, Blocks.AIR);
                        })
                .thenSucceed();
    }

    /** Sets a line of blocks across the way out of the patch, and notes their places. */
    private static void fillStrip(
            GameTestHelper helper, int x, int y, Block block, List<BlockPos> places) {
        for (int z = PATCH.getZ() - 2; z <= PATCH.getZ() + 2; z++) {
            BlockPos place = new BlockPos(x, y, z);
            helper.setBlock(place, block);
            places.add(place);
        }
    }

    private static void fillPatch(GameTestHelper helper, int y, Block block) {
        BlockPos first = PATCH.atY(y);
        for (BlockPos pos :
                BlockPos.betweenClosed(first.offset(-2, 0, -2), first.offset(2, 0, 2))) {
            helper.setBlock(pos, block);
        }
    }

    /**
     * An animal outside such a patch takes no way through it.
     *
     * @param aside how far from the middle of its block it stands, so that it touches the hazard
     */
    private static void walksOutOfThePatch(GameTestHelper helper, double aside) {
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur outside = LandPathGameTests.walker(helper, type, PATCH.west(5), 1);
        Dinosaur inside = LandPathGameTests.walker(helper, type, PATCH, 1);
        putAt(helper, inside, PATCH.getX() + 0.5 + aside, PATCH.getZ() + 0.5);
        BlockPos goal = PATCH.east(6);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path way = LandPathGameTests.findPath(helper, inside, goal);
                            helper.assertTrue(way.canReach(), "no way out");
                            helper.assertTrue(
                                    inside.getPathfindingMalus(PathType.DAMAGING) < 0
                                            && inside.getPathfindingMalus(PathType.FIRE) < 0
                                            && inside.getPathfindingMalus(PathType.POWDER_SNOW) < 0,
                                    "the hazards stay open after the search");
                            Path past = ask(helper, outside, goal);
                            helper.assertTrue(past != null && past.canReach(), "no way round");
                            for (int i = 0; i < past.getNodeCount(); i++) {
                                BlockPos place = relative(helper, past.getNodePos(i));
                                helper.assertTrue(
                                        place.distChessboard(PATCH.atY(place.getY())) > 2,
                                        "it goes through the patch at " + place);
                            }
                        })
                .thenWaitUntil(() -> {
                    helper.assertTrue(inside.isAlive(), "it died in the patch");
                    double x = LandPathGameTests.relative(helper, inside).x;
                    helper.assertTrue(x > PATCH.getX() + 5, "it is only at x " + x);
                })
                .thenExecute(() -> {
                    inside.discard();
                    outside.discard();
                    fillPatch(helper, FLOOR_Y, Blocks.AIR);
                })
                .thenSucceed();
    }

    // The cache of one search.

    /** The corridor of the herd tests is 3 blocks wide between x 24 and 43. */
    public static void withTheCompareSwitchOnTheColumnCacheMatchesInTheCorridor(
            GameTestHelper helper) {
        List<Dinosaur> animals = new ArrayList<>();
        for (EntityType<? extends Dinosaur> type : species()) {
            animals.add(LandPathGameTests.walker(helper, type, new BlockPos(21, FLOOR_Y, 11), 1));
        }
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            for (Dinosaur animal : animals) {
                                Path path = compared(helper, animal, new BlockPos(46, FLOOR_Y, 11));
                                helper.assertTrue(
                                        path != null && path.canReach(),
                                        animal + " finds no way through the corridor");
                                animal.discard();
                            }
                        })
                .thenSucceed();
    }

    /** Asks for a path. Each answer of the cache that differs from the blocks fails the test. */
    private static @Nullable Path compared(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        SearchCount.compareCache(true);
        try {
            return ask(helper, animal, goal);
        } finally {
            SearchCount.compareCache(false);
        }
    }

    private static @Nullable Path uncached(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        SearchCount.bypassCache(true);
        try {
            return ask(helper, animal, goal);
        } finally {
            SearchCount.bypassCache(false);
        }
    }

    /** Over the strips the feet of the swimmer lie on the ground, between them at its line. */
    public static void aSwimmerInShallowWaterGetsTheSameNodesWithTheCacheOnAndOff(
            GameTestHelper helper) {
        WaterPathGameTests.fillWater(helper, 1, 22, 1, 22, 4);
        int bottom = FLOOR_Y - 4;
        for (int x : new int[] {7, 13}) {
            WaterPathGameTests.fill(helper, x, x + 2, bottom, bottom, 1, 22, Blocks.STONE);
        }
        BlockPos start = new BlockPos(4, FLOOR_Y - 3, 12);
        Dinosaur swimmer =
                LandPathGameTests.walker(helper, EntityInit.TYRANNOSAURUS_REX.get(), start, 1);
        BlockPos goal = new BlockPos(18, FLOOR_Y - 1, 14);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        FLOAT_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    swimmer.waterMode(), WaterMotion.Mode.SWIM, "how it moves");
                            Path with = ask(helper, swimmer, goal);
                            Path without = uncached(helper, swimmer, goal);
                            helper.assertTrue(with != null && with.canReach(), "no way");
                            assertSamePlaces(helper, with, without);
                            assertSamePlaces(helper, with, compared(helper, swimmer, goal));
                            WaterPathGameTests.end(helper, swimmer);
                        })
                .thenSucceed();
    }

    private static void assertSamePlaces(
            GameTestHelper helper, Path expected, @Nullable Path path) {
        helper.assertTrue(path != null, "no path");
        helper.assertValueEqual(placesOf(path), placesOf(expected), "the places of the path");
        helper.assertValueEqual(typesOf(path), typesOf(expected), "what lies at these places");
    }

    private static List<PathType> typesOf(Path path) {
        List<PathType> types = new ArrayList<>();
        for (int i = 0; i < path.getNodeCount(); i++) {
            types.add(path.getNode(i).type);
        }
        return types;
    }

    private static List<BlockPos> placesOf(Path path) {
        List<BlockPos> places = new ArrayList<>();
        for (int i = 0; i < path.getNodeCount(); i++) {
            places.add(path.getNodePos(i));
        }
        return places;
    }

    /** The way of 24 blocks leads round a wall. The animal walks it twice, first with no cache. */
    public static void
            aLoneAdultBrachiosaurusWalksAFixedRouteWithTheCacheOnAndOffOnTheSamePathWithFewerThanTwentyThousandBlockReads(
                    GameTestHelper helper) {
        fillWall(helper, 20, 21, 8, 14, TALL_WALL);
        Dinosaur animal =
                LandPathGameTests.walker(helper, EntityInit.BRACHIOSAURUS.get(), LEG_START, 1);
        AABB wall = new AABB(20, FLOOR_Y, 8, 22, FLOOR_Y + TALL_WALL, 15);
        WalkVerdict verdict = WalkVerdict.of(helper, List.of(wall));
        verdict.watch(animal);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path without = uncached(helper, animal, LEG_GOAL);
                            long readsWithout = SearchCount.blockReads();
                            helper.assertTrue(without != null && without.canReach(), "no way");
                            Path with = ask(helper, animal, LEG_GOAL);
                            long reads = SearchCount.blockReads();
                            assertSamePlaces(helper, without, with);
                            helper.assertTrue(
                                    reads < MOST_READS && 3 * reads < readsWithout,
                                    "it read "
                                            + reads
                                            + " blocks, and "
                                            + readsWithout
                                            + " with no cache");
                            animal.getNavigation().moveTo(without, 1);
                        })
                .thenWaitUntil(() -> assertAtLegGoal(helper, animal))
                .thenExecute(() -> {
                    animal.getNavigation().stop();
                    verdict.allowOneLongStep(animal);
                    putAt(helper, animal, LEG_START.getX() + 0.5, LEG_START.getZ() + 0.5);
                })
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path with = LandPathGameTests.findPath(helper, animal, LEG_GOAL);
                            helper.assertTrue(with.canReach(), "no way the second time");
                        })
                .thenWaitUntil(() -> assertAtLegGoal(helper, animal))
                .thenExecute(() -> endCount(animal))
                .thenSucceed();
    }

    private static void assertAtLegGoal(GameTestHelper helper, Dinosaur animal) {
        double x = LandPathGameTests.relative(helper, animal).x;
        helper.assertTrue(x > LEG_GOAL.getX() - 1.5, "it is only at x " + x);
    }

    public static void aBlockPlacedOnTheRouteBetweenTwoSearchesChangesTheSecondPath(
            GameTestHelper helper) {
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.VELOCIRAPTOR.get(), LandPathGameTests.START, 1);
        BlockPos goal = LandPathGameTests.START.east(12);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path first = ask(helper, animal, goal);
                            helper.assertTrue(first != null && first.canReach(), "no way");
                            BlockPos middle = first.getNodePos(first.getNodeCount() / 2);
                            for (int up = 0; up < WALL_HEIGHT; up++) {
                                helper.getLevel()
                                        .setBlockAndUpdate(
                                                middle.above(up), Blocks.STONE.defaultBlockState());
                            }
                            Path second = ask(helper, animal, goal);
                            helper.assertTrue(second != null && second.canReach(), "no way round");
                            helper.assertTrue(placesOf(first).contains(middle), "the first path");
                            helper.assertFalse(
                                    placesOf(second).contains(middle), "it goes into the block");
                            animal.discard();
                        })
                .thenSucceed();
    }

    // Tight corners. The tail of a Velociraptor reaches 3.1 blocks.

    /**
     * Two ways lead through a rock. The shorter one is an alley one block wide with two corners, in
     * which the tail swings into the rock; the other one is 3 wide and 4 blocks longer. The way of
     * a leader is a search like this one.
     */
    public static void withTwoRoutesTheLeaderTakesTheRoomierTurn(GameTestHelper helper) {
        walksThroughTheRock(helper, true);
    }

    public static void withOneRouteItTakesTheTightTurnAndArrives(GameTestHelper helper) {
        walksThroughTheRock(helper, false);
    }

    private static void walksThroughTheRock(GameTestHelper helper, boolean hasRoomyWay) {
        fillStone(helper, 8, 15, 1, 22);
        if (hasRoomyWay) {
            clear(helper, 8, 11, 10, 10);
            clear(helper, 11, 11, 10, 13);
            clear(helper, 11, 15, 13, 13);
            clear(helper, 8, 15, 16, 18);
        } else {
            // The circle of 2 blocks needs a lane of 1.87 blocks round a corner.
            clear(helper, 8, 12, 9, 11);
            clear(helper, 10, 12, 9, 14);
            clear(helper, 10, 15, 12, 14);
        }
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.VELOCIRAPTOR.get(), new BlockPos(5, FLOOR_Y, 10), 1);
        BlockPos goal = new BlockPos(18, FLOOR_Y, 13);
        double[] zInTheRock = new double[1];
        WalkVerdict verdict =
                WalkVerdict.of(
                        helper,
                        List.of(
                                new AABB(8, FLOOR_Y, 1, 16, FLOOR_Y + WALL_HEIGHT, 9),
                                new AABB(8, FLOOR_Y, 15, 16, FLOOR_Y + WALL_HEIGHT, 16)));
        verdict.watch(animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path path = LandPathGameTests.findPath(helper, animal, goal);
                            helper.assertTrue(path.canReach(), "no way through the rock");
                        })
                .thenWaitUntil(() -> {
                    Vec3 place = LandPathGameTests.relative(helper, animal);
                    if (Math.abs(place.x - 11.5) < 1) {
                        zInTheRock[0] = place.z;
                    }
                    helper.assertTrue(place.x > 17, "it is only at " + place);
                })
                .thenExecute(() -> {
                    double z = zInTheRock[0];
                    helper.assertTrue(
                            hasRoomyWay ? z > 16 && z < 19 : z > 10 && z < 14,
                            "it went through the rock at z " + z);
                    animal.discard();
                })
                .thenSucceed();
    }

    /**
     * The alley is 33 blocks long, and an animal sees 35. With the price of its three corners in
     * the length, the way would be 45 long, and the longest one that vanilla takes is 43.
     */
    public static void aWindingOnlyRouteWithThreeTightTurnsThatFitsTheSearchRangeIsStillFound(
            GameTestHelper helper) {
        fillStone(helper, 1, 22, 1, 22);
        clear(helper, 3, 18, 4, 4);
        clear(helper, 18, 18, 4, 8);
        clear(helper, 8, 18, 8, 8);
        clear(helper, 8, 8, 8, 12);
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.VELOCIRAPTOR.get(), new BlockPos(3, FLOOR_Y, 4), 1);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path path = ask(helper, animal, new BlockPos(8, FLOOR_Y, 12));
                            helper.assertTrue(path != null && path.canReach(), "no way");
                            helper.assertValueEqual(path.getNodeCount(), 34, "the places");
                            animal.discard();
                        })
                .thenSucceed();
    }

    /**
     * A wall with two gaps, 4 blocks apart, goes across an open field. One animal stands 6 blocks
     * before the wall and one right before the avoided gap. Then the other gap is shut.
     */
    public static void withItsOnlyRouteThroughTheAvoidedCellsTheSearchStillFindsIt(
            GameTestHelper helper) {
        BlockPos near = new BlockPos(56, FLOOR_Y, 56);
        BlockPos far = near.south(4);
        BlockPos goal = near.east(6);
        fillStone(helper, 56, 56, 1, 110);
        clear(helper, 56, 56, near.getZ(), near.getZ());
        clear(helper, 56, 56, far.getZ(), far.getZ());
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur away = LandPathGameTests.walker(helper, type, near.west(6), 1);
        Dinosaur held = LandPathGameTests.walker(helper, type, near.west(), 1);
        BlockPos nearGap = helper.absolutePos(near);
        BlockPos farGap = helper.absolutePos(far);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            for (Dinosaur animal : List.of(away, held)) {
                                Path first = LandPathGameTests.findPath(helper, animal, goal);
                                helper.assertTrue(
                                        first.canReach() && placesOf(first).contains(nearGap),
                                        "the first path");
                                Path round = searchAvoiding(helper, animal, goal, near);
                                helper.assertTrue(
                                        round.canReach() && placesOf(round).contains(farGap),
                                        animal + " does not take the other gap");
                            }

                            fillStone(helper, 56, 56, far.getZ(), far.getZ());
                            for (Dinosaur animal : List.of(away, held)) {
                                animal.getNavigation().stop();
                                Path only = searchAvoiding(helper, animal, goal, near);
                                helper.assertTrue(only.canReach(), "a price is a wall");
                                helper.assertTrue(
                                        placesOf(only).contains(nearGap), "the only path");
                                animal.discard();
                            }
                        })
                .thenSucceed();
    }

    /** With the price the search looks at 200 places and does not come through the gap. */
    public static void anAnimalKeepsItsPathWhenTheWayRoundDoesNotReachItsGoal(
            GameTestHelper helper) {
        BlockPos gap = new BlockPos(56, FLOOR_Y, 56);
        fillStone(helper, 56, 56, 1, 110);
        clear(helper, 56, 56, gap.getZ(), gap.getZ());
        Dinosaur animal =
                LandPathGameTests.walker(helper, EntityInit.VELOCIRAPTOR.get(), gap.west(12), 1);
        BlockPos goal = gap.east(12);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path first = LandPathGameTests.findPath(helper, animal, goal);
                            helper.assertTrue(first.canReach(), "no way through the gap");
                            helper.assertTrue(
                                    searchAvoiding(helper, animal, goal, gap) == first,
                                    "it gives its path up for one that does not reach the goal");
                            animal.discard();
                        })
                .thenSucceed();
    }

    private static Path searchAvoiding(
            GameTestHelper helper, Dinosaur animal, BlockPos goal, BlockPos avoided) {
        Path path =
                SearchControl.of(animal)
                        .searchAvoiding(helper.absolutePos(goal), helper.absolutePos(avoided));
        helper.assertTrue(path != null, "no path");
        return path;
    }

    /**
     * On open ground a Triceratops goes round the avoided cells: two straight steps and four
     * slanted ones. Vanilla lets a wide body go no slanted step beside a place with a price, so the
     * price of a step must be gone before the next step is looked at. With it the way has one
     * slanted step less and is 9.2 blocks long.
     */
    public static void aWideAnimalStillTakesSlantedStepsBesideAPlaceThatPaidAPrice(
            GameTestHelper helper) {
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.TRICERATOPS.get(), LandPathGameTests.START, 1);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path path =
                                    searchAvoiding(
                                            helper,
                                            animal,
                                            LandPathGameTests.START.east(7),
                                            LandPathGameTests.START.east(3));
                            helper.assertTrue(path.canReach(), "no way");
                            double length = 0;
                            for (int i = 1; i < path.getNodeCount(); i++) {
                                length += path.getNode(i - 1).distanceTo(path.getNode(i));
                            }
                            GrowthGameTests.assertNear(
                                    helper, length, 7.66, 0.01, "the blocks of " + placesOf(path));
                            animal.discard();
                        })
                .thenSucceed();
    }

    // The limits of a journey.

    /** A fence stands before the goals of one animal, a river before those of the other. */
    public static void aSearchWithJourneyLimitsPlansNoJumpAndNoSwimToThatGoalAndBothToAnotherGoal(
            GameTestHelper helper) {
        fillStone(helper, 1, 22, 11, 11);
        for (int z = 1; z <= 10; z++) {
            helper.setBlock(new BlockPos(12, FLOOR_Y, z), Blocks.OAK_FENCE);
        }
        WaterPathGameTests.fillWater(helper, 11, 13, 12, 22, 3);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur jumper = LandPathGameTests.walker(helper, type, new BlockPos(7, FLOOR_Y, 5), 1);
        Dinosaur swimmer = LandPathGameTests.walker(helper, type, new BlockPos(7, FLOOR_Y, 17), 1);
        BlockPos overFence = new BlockPos(17, FLOOR_Y, 5);
        BlockPos overRiver = new BlockPos(17, FLOOR_Y, 17);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    SearchControl.of(jumper).jumpRiseBlocks(), 2.0, "its jump");
                            limit(helper, jumper, overFence, 0, true);
                            limit(helper, swimmer, overRiver, 2, false);
                            assertWay(helper, jumper, overFence, false);
                            assertWay(helper, swimmer, overRiver, false);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertWay(helper, jumper, overFence.north(3), true);
                            assertWay(helper, swimmer, overRiver.south(3), true);
                            // The limits stay for their goal.
                            assertWay(helper, jumper, overFence, false);
                            assertWay(helper, swimmer, overRiver, false);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            Path part = ask(helper, jumper, overFence);
                            jumper.getNavigation().moveTo(part, 1);
                            limit(helper, jumper, overFence.south(6), 2, true);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            // A new plan of the path in use has the limits of that path.
                            assertWay(helper, jumper, overFence.north(), false);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            // The fence is 1.5 blocks high.
                            limit(helper, jumper, overFence, 1.5, false);
                            assertWay(helper, jumper, overFence, true);
                            SearchControl.of(swimmer).clearJourneyLimits();
                            assertWay(helper, swimmer, overRiver, true);
                            jumper.discard();
                            WaterPathGameTests.end(helper, swimmer);
                        })
                .thenSucceed();
    }

    /** A Triceratops never jumps, and a fence is too high for the limit of the other one. */
    public static void
            whenTheLimitsOfItsGoalGetLowerAPathInUseWithAJumpAheadIsGivenUpAndOneWithNoneStays(
                    GameTestHelper helper) {
        for (int z = 1; z <= 22; z++) {
            helper.setBlock(new BlockPos(12, FLOOR_Y, z), Blocks.OAK_FENCE);
        }
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur jumper = LandPathGameTests.walker(helper, type, new BlockPos(7, FLOOR_Y, 5), 1);
        Dinosaur walker = LandPathGameTests.walker(helper, type, new BlockPos(3, FLOOR_Y, 15), 1);
        Dinosaur heavy =
                LandPathGameTests.walker(
                        helper, EntityInit.TRICERATOPS.get(), new BlockPos(3, FLOOR_Y, 20), 1);
        BlockPos overFence = new BlockPos(17, FLOOR_Y, 5);
        BlockPos before = new BlockPos(9, FLOOR_Y, 15);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    SearchControl.of(heavy).jumpRiseBlocks(), 0.0, "no jump");
                            Path jump = LandPathGameTests.findPath(helper, jumper, overFence);
                            Path walk = LandPathGameTests.findPath(helper, walker, before);
                            helper.assertTrue(jump.canReach() && walk.canReach(), "no way");

                            limit(helper, jumper, overFence, 1.5, false);
                            helper.assertTrue(
                                    jumper.getNavigation().getPath() == jump,
                                    "it gives up a jump that is as high as the limit");
                            limit(helper, jumper, before, 0, false);
                            helper.assertTrue(
                                    jumper.getNavigation().getPath() == jump,
                                    "it gives up a path to another goal");
                            limit(helper, jumper, overFence, 1.4, false);
                            helper.assertTrue(
                                    jumper.getNavigation().getPath() == null,
                                    "it keeps a path with a jump over the limit");
                            limit(helper, walker, before, 0, false);
                            helper.assertTrue(
                                    walker.getNavigation().getPath() == walk,
                                    "it gives up a path with no jump");
                            assertWay(helper, jumper, overFence, false);
                            List.of(jumper, walker, heavy).forEach(Dinosaur::discard);
                        })
                .thenSucceed();
    }

    /**
     * A bank of 2 blocks, which an adult Brachiosaurus steps up. With a limit of 1 block it still
     * goes down there, and not up. A path in use that leads up is given up.
     */
    public static void aSearchWithAStepLimitGoesDownAHighBankAndNotUpIt(GameTestHelper helper) {
        fillWall(helper, 1, 11, 1, 22, 2);
        EntityType<? extends Dinosaur> type = EntityInit.BRACHIOSAURUS.get();
        BlockPos top = new BlockPos(5, FLOOR_Y + 2, 6);
        BlockPos foot = new BlockPos(17, FLOOR_Y, 17);
        Dinosaur above = LandPathGameTests.walker(helper, type, top, 1);
        Dinosaur below = LandPathGameTests.walker(helper, type, foot, 1);
        BlockPos down = foot.north(11);
        BlockPos up = top.south(11);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            limitStep(helper, above, down, 1);
                            assertWay(helper, above, down, true);
                            Path way = LandPathGameTests.findPath(helper, below, up);
                            helper.assertTrue(way.canReach(), "it finds no way up at all");
                            limitStep(helper, below, up, 2);
                            helper.assertTrue(
                                    below.getNavigation().getPath() == way,
                                    "it gives up a step that is as high as the limit");
                            limitStep(helper, below, up, 1.9);
                            helper.assertTrue(
                                    below.getNavigation().getPath() == null,
                                    "it keeps a path with a step over the limit");
                        })
                .thenExecuteAfter(1, () -> assertWay(helper, below, up, false))
                .thenExecuteAfter(
                        1,
                        () -> {
                            limitStep(helper, below, up, 2);
                            assertWay(helper, below, up, true);
                            List.of(above, below).forEach(Dinosaur::discard);
                        })
                .thenSucceed();
    }

    private static void limitStep(
            GameTestHelper helper, Dinosaur animal, BlockPos goal, double rise) {
        SearchControl.of(animal).setJourneyLimits(helper.absolutePos(goal), 0, rise, true);
    }

    private static void limit(
            GameTestHelper helper, Dinosaur animal, BlockPos goal, double rise, boolean maySwim) {
        double anyStep = Double.POSITIVE_INFINITY;
        SearchControl.of(animal).setJourneyLimits(helper.absolutePos(goal), rise, anyStep, maySwim);
    }

    private static void assertWay(
            GameTestHelper helper, Dinosaur animal, BlockPos goal, boolean isExpected) {
        Path path = ask(helper, animal, goal);
        helper.assertTrue(path != null, "no path at all to " + goal);
        helper.assertValueEqual(path.canReach(), isExpected, "a way to " + goal);
    }

    // The top of a fence.

    /**
     * An electric fence with no power runs east and then south. The top of a wire is thin, so an
     * animal that cuts the corner falls down. Its circle has no room on that top: it goes no
     * farther than the corner post, and turns nowhere on the way.
     */
    public static void aGallimimusOnAFenceStaysOnTopUpToTheCornerPost(GameTestHelper helper) {
        BlockPos west = new BlockPos(8, FLOOR_Y, 8);
        BlockPos corner = new BlockPos(14, FLOOR_Y, 8);
        BlockPos south = new BlockPos(14, FLOOR_Y, 14);
        placeWires(helper, List.of(west, corner, south));
        double top = FLOOR_Y + FENCE_TOP;
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.GALLIMIMUS.get(), new BlockPos(11, FLOOR_Y + 3, 8), 1);
        MoveMetrics.noStandingTurn(helper, animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            BlockPos goal = new BlockPos(14, FLOOR_Y + 3, 11);
                            Path path = LandPathGameTests.findPath(helper, animal, goal);
                            helper.assertTrue(path.canReach(), "no way over the fence");
                            helper.assertTrue(
                                    placesOf(path).contains(helper.absolutePos(corner.above(3))),
                                    "the path cuts the corner");
                        })
                .thenExecuteFor(
                        ON_FENCE_TICKS,
                        () -> {
                            Vec3 place = LandPathGameTests.relative(helper, animal);
                            helper.assertTrue(
                                    place.y > top - 0.05, "it fell from the fence at " + place);
                        })
                .thenExecute(() -> {
                    double x = LandPathGameTests.relative(helper, animal).x;
                    helper.assertTrue(x > corner.getX() - 0.5, "it is only at x " + x);
                    animal.discard();
                })
                .thenSucceed();
    }

    /** Sets a post at each place and strings the wires from each to the next, as a player does. */
    private static void placeWires(GameTestHelper helper, List<BlockPos> posts) {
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

    // A goal far away.

    /**
     * Vanilla keeps the nodes of a search by a number that far places share. A goal with the number
     * of the start was taken for the start: the path had one node and "reached" the goal.
     */
    public static void aSearchToAGoalWithTheNodeNumberOfItsStartDoesNotEndAtTheStart(
            GameTestHelper helper) {
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.GALLIMIMUS.get(), LandPathGameTests.START, 1);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            BlockPos start = animal.blockPosition();
                            // Away from z = 0, where the sign and with it the number changes.
                            int sign = start.getZ() < 0 ? -1 : 1;
                            BlockPos goal = start.south(sign * SAME_NUMBER_BLOCKS);
                            helper.assertValueEqual(
                                    numberOf(goal), numberOf(start), "the node number of the goal");

                            Path path = animal.getNavigation().createPath(Set.of(goal), 0);

                            helper.assertTrue(path != null, "no path at all");
                            helper.assertFalse(path.canReach(), "the path reaches a goal far away");
                            helper.assertTrue(
                                    path.getNodeCount() > 1, "the path ends at the start");
                        })
                .thenSucceed();
    }

    private static int numberOf(BlockPos place) {
        return Node.createHash(place.getX(), place.getY(), place.getZ());
    }

    // The edge of the world.

    public static void noSearchRunsBelowTheWorldFloor(GameTestHelper helper) {
        Dinosaur animal =
                LandPathGameTests.walker(
                        helper, EntityInit.VELOCIRAPTOR.get(), LandPathGameTests.START, 1);
        ChunkLoadWatch.guard(helper);
        TestCleanup.countSearches(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            double floor = helper.getLevel().getMinY();
                            animal.setPos(animal.getX(), floor - 1, animal.getZ());
                            // It counts as standing, so nothing but the floor stops the search.
                            animal.setOnGround(true);
                            helper.assertTrue(
                                    ask(helper, animal, FREE_GOAL) == null, "a path below it");
                            assertLastResult(helper, animal, SearchResult.FAILED);
                            assertSearches(helper, animal, Map.of());
                            endCount(animal);
                        })
                .thenSucceed();
    }

    // Each order ends (F2.2). The animal has only the walk to its walk target.

    /** The goal stands behind walls. It walks to them, and then its tries bring it no nearer. */
    public static void aGoalThatNothingCanReachEndsInNoWay(GameTestHelper helper) {
        wallIn(helper, WALLED_PLACE);
        Dinosaur animal = FewHabits.spawn(helper, LandPathGameTests.START, WALK);
        endsInNoWay(helper, animal, helper.absolutePos(WALLED_PLACE));
    }

    /** The land of the goal is not loaded, so no search runs. It takes one detour. */
    public static void withNoFirstPathAtAll(GameTestHelper helper) {
        Dinosaur animal = FewHabits.spawn(helper, LandPathGameTests.START, WALK);
        endsInNoWay(helper, animal, helper.absolutePos(FREE_GOAL).east(FAR_BLOCKS));
    }

    /** As the test before, and its behaviour never begins a walk: it gets no path at all. */
    public static void aFirstSearchThatFindsNothingStillEndsTheOrder(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur animal = LandPathGameTests.walker(helper, type, LandPathGameTests.START, 1);
        helper.onEachTick(
                () -> helper.assertTrue(animal.getNavigation().getPath() == null, "it has a path"));
        endsInNoWay(helper, animal, helper.absolutePos(FREE_GOAL).east(FAR_BLOCKS));
    }

    /** Until "no way" it walks a path that ends short, and that says nothing about the goal. */
    public static void aPartialResultMarksNoFailedGoal(GameTestHelper helper) {
        wallIn(helper, WALLED_PLACE);
        Dinosaur animal = FewHabits.spawn(helper, LandPathGameTests.START, WALK);
        boolean[] hadPartialPath = new boolean[1];
        helper.onEachTick(() -> {
            Path path = animal.getNavigation().getPath();
            hadPartialPath[0] |= path != null && !path.canReach();
            boolean hasNoWay = animal.orderProgress().answer() == Answer.NO_WAY;
            helper.assertValueEqual(
                    BrainUtil.hasMemory(animal, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE),
                    hasNoWay,
                    "whether it takes its goal for one that it cannot reach");
            helper.assertTrue(!hasNoWay || hadPartialPath[0], "it had no path that ends short");
        });
        endsInNoWay(helper, animal, helper.absolutePos(WALLED_PLACE));
    }

    /**
     * Sends an animal off and waits for "no way". It comes in the time of a walk over the arena, of
     * 3 tries and of the wait before them.
     */
    private static void endsInNoWay(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        ChunkLoadWatch.guard(helper);
        long[] startTick = new long[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            sendTo(animal, goal);
                            startTick[0] = helper.getTick();
                        })
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                animal.orderProgress().answer(), Answer.NO_WAY, "its answer"))
                .thenExecute(() -> {
                    double walkTicks = ARENA_WAY_BLOCKS / animal.walkBlocksPerTick();
                    long ticks = helper.getTick() - startTick[0];
                    helper.assertTrue(
                            ticks <= walkTicks + 4 * OrderProgress.OVERDUE_TICKS,
                            "no way only after " + ticks + " ticks");
                })
                .thenExecuteFor(
                        20,
                        () -> {
                            helper.assertFalse(
                                    BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET),
                                    "it still has a walk target");
                            helper.assertTrue(
                                    animal.getNavigation().isDone(), "it still has a path");
                        })
                .thenExecute(animal::discard)
                .thenSucceed();
    }

    /**
     * Others take each place for longer than a try lasts: 480 of them, 4 in a tick. The animal
     * keeps its three tries, and then it gets its path and goes.
     */
    public static void aRefusedSearchUsesNoTry(GameTestHelper helper) {
        int waitTicks = OrderProgress.OVERDUE_TICKS + 20;
        Dinosaur animal = FewHabits.spawn(helper, LandPathGameTests.START, WALK);
        Crowd crowd = new Crowd(helper, waitTicks);
        boolean[] isSent = new boolean[1];
        helper.onEachTick(() -> {
            if (isSent[0]) {
                crowd.askForNextTick();
            }
        });
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            sendTo(animal, helper.absolutePos(FREE_GOAL));
                            isSent[0] = true;
                            crowd.askForNextTick();
                        })
                .thenIdle(2)
                .thenExecuteFor(
                        waitTicks - 8,
                        () -> {
                            assertLastResult(helper, animal, SearchResult.REFUSED);
                            helper.assertValueEqual(
                                    animal.orderProgress().triesLeft(), 3, "its tries");
                            helper.assertTrue(
                                    animal.orderProgress().isRunning(), "its order is over");
                        })
                .thenWaitUntil(() -> assertArrived(helper, animal))
                .thenExecute(animal::discard)
                .thenSucceed();
    }

    /**
     * An animal behind walls uses its first try, and that search is refused. Then its walk target
     * goes, and in the tick after the next one another animal gets the last place.
     */
    public static void aRemovedTargetWithdrawsItsRequest(GameTestHelper helper) {
        wallIn(helper, WALLED_PLACE);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        BlockPos start = LandPathGameTests.START;
        Dinosaur waiting = LandPathGameTests.walker(helper, type, WALLED_PLACE, 1);
        Dinosaur next = LandPathGameTests.walker(helper, type, start, 1);
        Crowd crowd = new Crowd(helper, 2 * OrderProgress.OVERDUE_TICKS);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> sendTo(waiting, helper.absolutePos(FREE_GOAL)))
                .thenWaitUntil(() -> {
                    crowd.askForNextTick();
                    helper.assertValueEqual(
                            waiting.orderProgress().triesLeft(), 2, "the tries that it has");
                    assertLastResult(helper, waiting, SearchResult.REFUSED);
                })
                .thenExecute(() -> {
                    crowd.goAway();
                    BrainUtil.clearMemory(waiting, MemoryModuleType.WALK_TARGET);
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            takePlaces(helper, PLACES - 1);
                            helper.assertTrue(
                                    ask(helper, next, start.east(6)) != null,
                                    "it waits behind an animal that asks no more");
                            endCount(waiting, next);
                        })
                .thenSucceed();
    }

    /**
     * The short way leads round a corner in a lane that is one block wide, and there is none round
     * the lane but the long one. No smallest circle of the animal gets round that corner. When that
     * is closed, it plans once more, as after a change of a block. From then on it never gets a
     * path round that corner, and it takes the long way.
     */
    public static void aCornerWithNoWayIsNotOfferedTwiceAndTheWideWayIsTaken(
            GameTestHelper helper) {
        fillStone(helper, 7, 11, 8, 14);
        fillStone(helper, 0, 7, 14, 14);
        clear(helper, 7, 9, 11, 11);
        clear(helper, 9, 9, 11, 14);
        BlockPos corner = helper.absolutePos(new BlockPos(9, FLOOR_Y, 11));
        BlockPos goal = new BlockPos(9, FLOOR_Y, 18);
        Dinosaur animal = FewHabits.spawn(helper, new BlockPos(3, FLOOR_Y, 11), WALK);
        boolean[] wasOffered = new boolean[1];
        Path[] failed = new Path[1];
        helper.onEachTick(() -> {
            Path path = animal.getNavigation().getPath();
            boolean isOffered = path != null && path.canReach() && leadsFromTheWest(path, corner);
            wasOffered[0] |= isOffered;
            // On the middle of the corner it is the next place to which no curve leads.
            OrderProgress progress = animal.orderProgress();
            boolean isClosed =
                    progress.hasClosureAt(corner) || progress.hasClosureAt(corner.south());
            if (failed[0] == null && isClosed) {
                failed[0] = path;
                animal.getNavigation().recomputePath();
            }
            helper.assertFalse(
                    failed[0] != null && path != failed[0] && isOffered,
                    "it gets the corner again: " + path);
        });
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> sendTo(animal, helper.absolutePos(goal)))
                .thenWaitUntil(() -> {
                    Vec3 at = LandPathGameTests.relative(helper, animal);
                    helper.assertTrue(
                            at.distanceTo(Vec3.atBottomCenterOf(goal)) < ARRIVAL_BLOCKS,
                            "it is at " + at + " and " + animal.orderProgress().answer());
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            wasOffered[0] && failed[0] != null, "it never tried the short way");
                    animal.discard();
                })
                .thenSucceed();
    }

    /** Whether a path leaves a place to the south and does not enter it but from the west. */
    private static boolean leadsFromTheWest(Path path, BlockPos corner) {
        for (int i = 0; i < path.getNodeCount() - 1; i++) {
            if (path.getNodePos(i).equals(corner)) {
                return (i == 0 || path.getNodePos(i - 1).equals(corner.west()))
                        && path.getNodePos(i + 1).equals(corner.south());
            }
        }
        return false;
    }

    // The scene.

    /** Builds a wall on the 8 blocks round a place. */
    private static void wallIn(GameTestHelper helper, BlockPos middle) {
        BlockPos first = middle.offset(-1, 0, -1);
        BlockPos last = middle.offset(1, WALL_HEIGHT - 1, 1);
        for (BlockPos pos : BlockPos.betweenClosed(first, last)) {
            if (pos.getX() != middle.getX() || pos.getZ() != middle.getZ()) {
                helper.setBlock(pos, Blocks.STONE);
            }
        }
    }

    /** The seven species, the largest one first. */
    private static List<EntityType<? extends Dinosaur>> species() {
        return List.of(
                EntityInit.BRACHIOSAURUS.get(),
                EntityInit.TYRANNOSAURUS_REX.get(),
                EntityInit.PARASAUROLOPHUS.get(),
                EntityInit.TRICERATOPS.get(),
                EntityInit.DILOPHOSAURUS.get(),
                EntityInit.GALLIMIMUS.get(),
                EntityInit.VELOCIRAPTOR.get());
    }

    /** Fills blocks {@value #WALL_HEIGHT} high with stone. */
    private static void fillStone(
            GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ) {
        fillWall(helper, firstX, lastX, firstZ, lastZ, WALL_HEIGHT);
    }

    private static void fillWall(
            GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ, int height) {
        int lastY = FLOOR_Y + height - 1;
        WaterPathGameTests.fill(helper, firstX, lastX, FLOOR_Y, lastY, firstZ, lastZ, Blocks.STONE);
    }

    private static void clear(GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ) {
        int lastY = FLOOR_Y + WALL_HEIGHT - 1;
        WaterPathGameTests.fill(helper, firstX, lastX, FLOOR_Y, lastY, firstZ, lastZ, Blocks.AIR);
    }

    private static SwimLake smallLake(GameTestHelper helper) {
        return SwimLake.pit(helper, 8, 14, 8, 14, LAKE_DEPTH);
    }

    private static Dinosaur velociraptorBeforeStreams(GameTestHelper helper) {
        return LandPathGameTests.walker(
                helper, EntityInit.VELOCIRAPTOR.get(), WaterPathGameTests.BEFORE_STREAMS, 1);
    }

    private static void putAt(GameTestHelper helper, Dinosaur animal, double x, double z) {
        Vec3 place = helper.absoluteVec(new Vec3(x, FLOOR_Y, z));
        animal.setPos(place);
    }

    /** The place of a node in the arena. {@code relativePos} gives it with the other sign. */
    private static BlockPos relative(GameTestHelper helper, BlockPos pos) {
        return BlockPos.containing(helper.relativeVec(Vec3.atCenterOf(pos)));
    }

    /** Gives an animal a place to walk to. */
    private static WalkTarget sendTo(Dinosaur animal, BlockPos place) {
        WalkTarget walk = new WalkTarget(place, 1, 0);
        BrainUtil.setMemory(animal, MemoryModuleType.WALK_TARGET, walk);
        return walk;
    }

    private static LedgeSwimmer climber(Dinosaur animal) {
        return (LedgeSwimmer) animal.getMoveControl();
    }

    private static Path findLedge(GameTestHelper helper, Dinosaur swimmer) {
        Path way = climber(swimmer).findPathToLedge();
        helper.assertTrue(way != null && way.canReach(), "no way to a ledge");
        return way;
    }

    // Other animals.

    /** Lets other animals search in this tick. Their places are gone for the rest of it. */
    private static void takePlaces(GameTestHelper helper, int count) {
        long now = helper.getLevel().getGameTime();
        for (int i = 0; i < count; i++) {
            helper.assertTrue(
                    gateOf(helper).admit(UUID.randomUUID(), now),
                    "the tick has fewer than " + count + " places");
        }
    }

    private static SearchAdmission gateOf(GameTestHelper helper) {
        return SearchAdmission.of(helper.getLevel(), PLACES);
    }

    /**
     * Other animals that want a path before the animal of the test does. A level ticks before its
     * tests, so in one tick the crowd asks for the places of the next one.
     */
    private static final class Crowd {
        private final GameTestHelper helper;
        private final List<UUID> waiting = new ArrayList<>();

        private final int ticks;

        /** Makes a crowd that takes the places of some ticks. */
        Crowd(GameTestHelper helper, int ticks) {
            this.helper = helper;
            this.ticks = ticks;
            this.fill();
        }

        private void fill() {
            for (int i = 0; i < this.ticks * PLACES; i++) {
                this.waiting.add(UUID.randomUUID());
            }
        }

        /**
         * Checks that an animal has asked for a path. It can ask for the first time in any tick, so
         * until then a new crowd takes the places of each next tick.
         */
        void assertComesBefore(Dinosaur animal) {
            boolean hasAsked = !searchesOf(animal).isEmpty();
            if (!hasAsked) {
                this.goAway();
                this.fill();
                this.askForNextTick();
            }
            this.helper.assertTrue(hasAsked, animal + " asks for no path");
        }

        void goAway() {
            this.waiting.forEach(gateOf(this.helper)::withdraw);
            this.waiting.clear();
        }

        void askForNextTick() {
            long next = this.helper.getLevel().getGameTime() + 1;
            this.waiting.removeIf(id -> gateOf(this.helper).admit(id, next));
        }
    }

    /** A Velociraptor with one of its behaviours only. It looks for nothing itself. */
    private static final class FewHabits extends CarnivoreDinosaur {
        private static final EntityDimensions BOX = EntityDimensions.scalable(0.67F, 2.1F);

        /** The constructor of an animal asks for its behaviours, before a field is set. */
        private static String habit = WALK;

        private FewHabits(Level level) {
            super(EntityInit.VELOCIRAPTOR.get(), level, 1);
        }

        static Dinosaur spawn(GameTestHelper helper, BlockPos pos, String habit) {
            FewHabits.habit = habit;
            FewHabits animal = new FewHabits(helper.getLevel());
            EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
            GrowthGameTests.place(helper, animal, pos, DefaultBase.cleanGenome(type), 1);
            animal.setNoAi(false);
            return animal;
        }

        private static List<? extends BehaviorControl<?>> only(
                Iterable<? extends BehaviorControl<?>> behaviours) {
            for (BehaviorControl<?> behaviour : behaviours) {
                if (behaviour.debugString().equals(habit)) {
                    return List.of(behaviour);
                }
            }
            return List.of();
        }

        @Override
        public List<? extends ExtendedSensor<? extends Dinosaur>> getSensors(Dinosaur owner) {
            return List.of();
        }

        @Override
        public List<? extends BehaviorControl<?>> getAlwaysRunningBehaviours(Dinosaur owner) {
            return only(super.getAlwaysRunningBehaviours(owner));
        }

        @Override
        public List<? extends BehaviorControl<?>> getIdleBehaviours(Dinosaur owner) {
            return only(
                    ((GroupBehaviour<?>) super.getIdleBehaviours(owner).getFirst())
                            .getBehaviours());
        }

        @Override
        public float adultScaleOffset() {
            return 0.6F;
        }

        @Override
        public EntityDimensions correctedBaseBox() {
            return BOX;
        }

        @Override
        public EntityDimensions modelBounds() {
            return EntityDimensions.scalable(10.35F, 3.49F);
        }
    }

    /** Asks for a new path, but does not go. */
    private static @Nullable Path ask(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        animal.getNavigation().stop();
        return animal.getNavigation().createPath(helper.absolutePos(goal), 0);
    }

    // Checks.

    private static void assertNoWay(GameTestHelper helper, Dinosaur animal) {
        Path path = ask(helper, animal, WALLED_PLACE);
        helper.assertTrue(
                path != null && !path.canReach(), "the search behind the walls did not fail");
    }

    private static void assertRefused(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        helper.assertTrue(ask(helper, animal, goal) == null, "a path for a refused search");
        assertLastResult(helper, animal, SearchResult.REFUSED);
    }

    private static void assertArrived(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(animal.getNavigation().isDone(), "it still walks");
        Vec3 place = LandPathGameTests.relative(helper, animal);
        GrowthGameTests.assertNear(helper, place.x, FREE_GOAL.getX() + 0.5, ARRIVAL_BLOCKS, "x");
        GrowthGameTests.assertNear(helper, place.z, FREE_GOAL.getZ() + 0.5, ARRIVAL_BLOCKS, "z");
    }

    private static void assertLastResult(
            GameTestHelper helper, Dinosaur animal, SearchResult expected) {
        SearchControl control = SearchControl.of(animal);
        helper.assertTrue(control != null, "the navigation does not tell how a search ends");
        helper.assertValueEqual(control.lastResult(), expected, "the end of the last search");
    }

    /**
     * Checks the searches of one animal since the count began. An outcome with none is left out.
     */
    private static void assertSearches(
            GameTestHelper helper, Dinosaur animal, Map<Outcome, Integer> expected) {
        Map<Outcome, Integer> counts = new EnumMap<>(Outcome.class);
        for (SearchCount.Search search : searchesOf(animal)) {
            counts.merge(search.outcome(), 1, Integer::sum);
        }
        helper.assertValueEqual(counts, expected, "the searches");
    }

    private static List<SearchCount.Search> searchesOf(Dinosaur animal) {
        return SearchCount.searches().stream()
                .filter(search -> search.animal().equals(animal.getUUID()))
                .toList();
    }

    /** Takes the animals away. The count goes on until the test is over. */
    private static void endCount(Dinosaur... animals) {
        for (Dinosaur animal : animals) {
            animal.discard();
        }
    }
}
