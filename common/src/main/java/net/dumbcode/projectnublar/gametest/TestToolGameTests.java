package net.dumbcode.projectnublar.gametest;

import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.TravelKeys;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing;
import net.dumbcode.projectnublar.gametest.machine.ServerConfigTestEnvironment;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.registry.SensorTypesInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.api.core.sensor.ExtendedSensor;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the test tools of F2.2: the path budget of the GameTest server, {@link WalkVerdict},
 * {@link ChunkLoadWatch}, {@link MoveMetrics} and {@link HerdScenes}. The two feeder tests hold the
 * one reader of the mod that loaded land when the watch came: the feeder sensor.
 */
public final class TestToolGameTests {
    /**
     * Land so many chunks from an arena was most likely never loaded, and a watch still hears of
     * it.
     */
    private static final int LEAST_CHUNKS_AWAY = 12;

    private static final int MOST_CHUNKS_AWAY = 28;

    private static final int FLOOR_Y = 1;
    private static final BlockPos MIDDLE = new BlockPos(12, FLOOR_Y, 12);

    /** The key of the path budget in the server config. */
    private static final String PATH_BUDGET_KEY = "ai.path_budget_per_tick";

    /** The solid block of the walk verdict test, and how deep the body goes into it. */
    private static final BlockPos SOLID = new BlockPos(18, FLOOR_Y, 12);

    private static final double DEPTH = 0.1;

    /** Ticks for which the verdict test watches an animal. */
    private static final int WATCHED_TICKS = 5;

    /** The step of a run, and of a fall of 6 blocks before it ends, in blocks per tick. */
    private static final double RUN_STEP = 0.43;

    private static final double FALL_STEP = 0.85;

    /** The most that a hunter goes down, in blocks. */
    private static final int HIGHEST_FALL = 6;

    /** The oak fence of the jump test: its column, and its shape from wall to wall. */
    private static final int FENCE_X = LandPathGameTests.BANK_X;

    private static final AABB FENCE =
            new AABB(FENCE_X + 0.375, FLOOR_Y, 1, FENCE_X + 0.625, FLOOR_Y + 1.5, 23);

    private static final BlockPos BEHIND_THE_FENCE = new BlockPos(FENCE_X + 6, FLOOR_Y, 12);

    /** The farthest target of a roaming journey, in blocks ({@code JourneyPolicy.JOURNEY_MAX}). */
    private static final int FARTHEST_TARGET = 314;

    /** A reach that is shorter than that. */
    private static final int SHORT_REACH = 64;

    /** The scanning animal and its feeder stand this far, in blocks, from the edge of the land. */
    private static final int ANIMAL_BEFORE_EDGE = 3;

    private static final int FEEDER_BEFORE_EDGE = 7;

    /** The scan of 20 blocks lies within this many chunks of the first one past the edge. */
    private static final int SCAN_CHUNKS = 2;

    /** The land south of the arena ends within this many chunks of the arena's middle. */
    private static final int MOST_CHUNKS_SOUTH = 4;

    /** The scripted walk of the metrics test. */
    private static final double STEP = 0.25;

    private static final int WALK_TICKS = 40;
    private static final int CORNER_TICK = 20;
    private static final int METRIC_TICKS = 45;

    private static final int FIFTY = 50;
    private static final int FIFTY_COLUMNS = 8;
    private static final double FIFTY_STEP = 3;

    /** The first animal of the fifty: their ground, 21 by 18 blocks, lies in the middle. */
    private static final BlockPos FIFTY_FIRST = new BlockPos(46, FLOOR_Y, 47);

    private TestToolGameTests() {
        throw new AssertionError("no instances");
    }

    // The path budget.

    /** So the many tests of one level do not share the four searches per tick of a normal world. */
    public static void theGameTestServerRunsWithAPathBudgetOfOneThousand(GameTestHelper helper) {
        assertBudget(helper, 1_000);
        helper.succeed();
    }

    /** Its environment sets the value 4, as each test of load or of a refused search has it. */
    public static void inAnEnvironmentWithTheValueFourTheBudgetReadsFour(GameTestHelper helper) {
        assertBudget(helper, 4);
        helper.succeed();
    }

    /**
     * The environment puts back the value that it found, which is 1,000 and not the default 4. The
     * batches of a run have no fixed order, so the test cannot lean on the one above having run: it
     * takes one such environment through its setup and its teardown itself.
     */
    public static void afterAnEnvironmentWithTheValueFourTheBudgetReadsOneThousandAgain(
            GameTestHelper helper) {
        assertBudget(helper, 1_000);
        ServerConfigTestEnvironment four = new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "4");
        Object before = four.setup(helper.getLevel());
        int inside = TravelKeys.pathBudgetPerTick();
        four.teardown(helper.getLevel(), before);
        helper.assertValueEqual(inside, 4, "the path budget inside the environment");
        assertBudget(helper, 1_000);
        helper.succeed();
    }

    private static void assertBudget(GameTestHelper helper, int expected) {
        helper.assertValueEqual(
                TravelKeys.pathBudgetPerTick(),
                expected,
                PATH_BUDGET_KEY + " (GameTestInit.onServerStarted sets it on the GameTest server)");
    }

    // The walk verdict.

    /**
     * A body that touches the face of a solid block passes, and one that is a tenth of a block
     * inside fails. An animal that the verdict watches is checked on every tick.
     */
    public static void theWalkVerdictFailsForABodyInsideAFixtureBlock(GameTestHelper helper) {
        Dinosaur raptor = HerdGameTests.hatch(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE, 0D);
        raptor.setNoAi(true);
        WalkVerdict verdict = verdict(helper);

        Vec3 atTheFace =
                new Vec3(SOLID.getX() - raptor.getBbWidth() / 2D, FLOOR_Y, SOLID.getZ() + 0.5);
        raptor.setPos(helper.absoluteVec(atTheFace));
        verdict.check(raptor);
        raptor.setPos(helper.absoluteVec(atTheFace.add(DEPTH, 0, 0)));
        helper.assertTrue(fails(() -> verdict.check(raptor)), "a body inside a solid block passes");

        raptor.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)));
        WalkVerdict watching = verdict(helper);
        watching.watch(raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        WATCHED_TICKS,
                        () ->
                                helper.assertTrue(
                                        watching.ticksChecked() >= WATCHED_TICKS,
                                        "the verdict did not check every tick"))
                .thenSucceed();
    }

    /**
     * An animal that comes from one side of a solid block to the other in one tick was moved: its
     * body is free before and after, and the verdict fails. The step of a run, that of a fall and a
     * rise of the step height pass; a longer fall and a higher rise fail. A test can allow one long
     * step, which does not count as walked; the next one fails again.
     */
    public static void theWalkVerdictFailsForAStepThatNoAnimalTakes(GameTestHelper helper) {
        Dinosaur raptor = HerdGameTests.hatch(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE, 0D);
        raptor.setNoAi(true);
        Vec3 before = Vec3.atBottomCenterOf(SOLID.west());
        Vec3 behind = Vec3.atBottomCenterOf(SOLID.east());

        WalkVerdict wall = verdict(helper);
        checkAt(helper, wall, raptor, before);
        helper.assertTrue(
                fails(() -> checkAt(helper, wall, raptor, behind)),
                "an animal that comes through a block in one tick passes");

        WalkVerdict snap = verdict(helper);
        checkAt(helper, snap, raptor, before);
        snap.allowOneLongStep(raptor);
        checkAt(helper, snap, raptor, behind);
        helper.assertValueEqual(snap.longSteps(raptor), 1, "the long steps");
        assertNear(helper, snap.walkedBlocks(raptor), 0, "the walk of a snapped animal");
        helper.assertTrue(
                fails(() -> checkAt(helper, snap, raptor, before)),
                "one allowance lets two long steps pass");

        Vec3 high = Vec3.atBottomCenterOf(MIDDLE.above(HIGHEST_FALL));
        WalkVerdict walk = verdict(helper);
        checkAt(helper, walk, raptor, high);
        checkAt(helper, walk, raptor, high.add(RUN_STEP, 0, 0));
        checkAt(helper, walk, raptor, high.add(2 * RUN_STEP, -FALL_STEP, 0));
        assertNear(helper, walk.walkedBlocks(raptor), 0.86, "the walked blocks");
        helper.assertTrue(
                fails(() -> checkAt(helper, walk, raptor, high.add(0.86, -FALL_STEP - 1.2, 0))),
                "a drop of 1.2 blocks in one tick passes");

        // The step height of an adult Brachiosaurus: it climbs that high in one tick.
        raptor.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(2.5);
        WalkVerdict rise = verdict(helper);
        checkAt(helper, rise, raptor, high);
        checkAt(helper, rise, raptor, high.add(0, 2.5, 0));
        helper.assertTrue(
                fails(() -> checkAt(helper, rise, raptor, high.add(0, 5.2, 0))),
                "a rise over the step height passes");
        helper.succeed();
    }

    /** A dead animal and one that is gone keep their last box, which lies free: both fail. */
    public static void theWalkVerdictFailsForADeadAndForARemovedAnimal(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur killed = HerdGameTests.hatch(helper, type, MIDDLE, 0D);
        Dinosaur removed = HerdGameTests.hatch(helper, type, MIDDLE.west(4), 0D);
        WalkVerdict verdict = verdict(helper);
        verdict.check(killed);
        verdict.check(removed);
        killed.kill(helper.getLevel());
        removed.discard();
        helper.assertTrue(fails(() -> verdict.check(killed)), "a dead animal passes");
        helper.assertTrue(fails(() -> verdict.check(removed)), "an animal that is gone passes");
        helper.succeed();
    }

    /**
     * The end of a test discards its animals, and a watch can still run in that tick. It must not
     * turn the pass into a failure, so the first tick after the discard passes. When a second one
     * comes, the test goes on without its animal, and the watch fails. The test calls the ticks of
     * the watch itself: vanilla runs a watch and the end of a test in no fixed order.
     */
    public static void theEndOfATestIsNoLossOfAWatchedAnimal(GameTestHelper helper) {
        Dinosaur raptor = HerdGameTests.hatch(helper, EntityInit.VELOCIRAPTOR.get(), MIDDLE, 0D);
        WalkVerdict verdict = verdict(helper);
        verdict.tick(raptor);
        raptor.discard();
        helper.assertFalse(
                fails(() -> verdict.tick(raptor)),
                "a watch fails in the tick in which a test ends");
        helper.assertTrue(
                fails(() -> verdict.tick(raptor)), "a watched animal that is gone passes");
        helper.succeed();
    }

    /**
     * A Gallimimus jumps over an oak fence that goes from wall to wall, and another one falls 6
     * blocks: the fastest moves of F2.1. Both pass the verdict on every tick. The jumper comes 3
     * blocks past the fence, at least 8 blocks from its start.
     */
    public static void aJumpOverAFenceAndAFallOfSixBlocksPassTheWalkVerdict(GameTestHelper helper) {
        LandPathGameTests.fillLine(helper, FENCE_X, FLOOR_Y, Blocks.OAK_FENCE.defaultBlockState());
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Dinosaur jumper = LandPathGameTests.walker(helper, type, LandPathGameTests.START, 1);
        BlockPos below = new BlockPos(6, FLOOR_Y, 4);
        Dinosaur faller = LandPathGameTests.walker(helper, type, below.above(HIGHEST_FALL), 1);
        WalkVerdict verdict = WalkVerdict.of(helper, List.of(FENCE));
        verdict.watch(jumper);
        verdict.watch(faller);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> LandPathGameTests.findPath(helper, jumper, BEHIND_THE_FENCE))
                .thenWaitUntil(() -> {
                    double x = LandPathGameTests.relative(helper, jumper).x;
                    helper.assertTrue(x > FENCE_X + 3, "the jumper is at x " + x);
                    helper.assertTrue(
                            faller.onGround()
                                    && faller.blockPosition().getY()
                                            == helper.absolutePos(below).getY(),
                            "the other one has not fallen to the floor");
                })
                .thenExecute(() ->
                        helper.assertTrue(
                                verdict.walkedBlocks(jumper) >= 8,
                                "the jumper walked only "
                                        + verdict.walkedBlocks(jumper)
                                        + " blocks"))
                .thenSucceed();
    }

    /** A verdict for the one solid block of these tests, which lies in the list only. */
    private static WalkVerdict verdict(GameTestHelper helper) {
        return WalkVerdict.of(helper, List.of(new AABB(SOLID)));
    }

    private static void checkAt(
            GameTestHelper helper, WalkVerdict verdict, Dinosaur animal, Vec3 place) {
        animal.setPos(helper.absoluteVec(place));
        verdict.check(animal);
    }

    // The chunk-load watch.

    /**
     * A plain block read past the edge of the loaded land loads the chunk. The watch names the
     * chunk and the line of the read, and it fails the test that asks. A chunk that a ticket loads
     * has no line of the mod in its stack: the watch counts it and does not fail.
     */
    public static void theChunkLoadWatchCatchesAPlainBlockReadPastTheEdgeAndNamesItsLine(
            GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkLoadWatch watch = ChunkLoadWatch.arm(helper);
        ChunkPos[] ticketed = new ChunkPos[1];
        int[] others = new int[1];
        ChunkPos[] far = new ChunkPos[1];
        helper.startSequence()
                // Not the land beside the arena: what an earlier test left there can wait for its
                // end for long on a busy server, and a read brings it back with no load.
                .thenWaitUntil(() -> {
                    far[0] = randomFarChunk(helper);
                    helper.assertFalse(isLoaded(level, far[0]), "the far chunk is loaded already");
                    helper.assertFalse(
                            isLoaded(level, eastOf(far[0])), "the chunk beside is loaded already");
                })
                .thenExecute(() -> {
                    watch.assertNoLoads();
                    readABlockIn(level, far[0]);
                    assertTheReadIsNamed(helper, watch, far[0]);

                    ticketed[0] = eastOf(far[0]);
                    helper.assertFalse(
                            isLoaded(level, ticketed[0]), "the chunk beside is loaded already");
                    others[0] = watch.otherLoads();
                    level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, ticketed[0], 0);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                watch.otherLoads() > others[0],
                                "the watch did not count the chunk that a ticket loads"))
                .thenExecute(() ->
                        helper.assertFalse(
                                watch.modLoads().stream()
                                        .anyMatch(load -> load.pos().equals(ticketed[0])),
                                "the watch blames the mod for the load of a ticket"))
                .thenSucceed();
    }

    /**
     * The reads that load land are the far ones. A read as far away as the farthest target of a
     * journey is caught by a watch with the default reach, and a watch with a shorter reach does
     * not hear of it.
     */
    public static void aLoadAtTheDistanceOfAJourneyTargetIsCaught(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos far = ChunkPos.containing(helper.absolutePos(MIDDLE.south(FARTHEST_TARGET)));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertFalse(isLoaded(level, far), "the far chunk is loaded already"))
                .thenExecute(() -> {
                    ChunkLoadWatch watch = ChunkLoadWatch.arm(helper);
                    ChunkLoadWatch shorter = ChunkLoadWatch.arm(helper, SHORT_REACH);
                    readABlockIn(level, far);
                    assertTheReadIsNamed(helper, watch, far);
                    helper.assertValueEqual(
                            shorter.modLoads().size(), 0, "the loads in the shorter reach");
                })
                .thenSucceed();
    }

    /**
     * This test shares its environment with many others, which run at the same time. A chunk that
     * one of them loads must not be blamed on it, and nothing in a load tells the tests apart. So
     * it gets no watch at all.
     */
    public static void aTestThatSharesItsEnvironmentGetsNoChunkLoadWatch(GameTestHelper helper) {
        helper.assertTrue(
                fails(() -> ChunkLoadWatch.arm(helper)),
                "a test with neighbours in its batch can arm a watch");
        helper.succeed();
    }

    /** The plain read: a line of the mod that loads a chunk. */
    private static void readABlockIn(ServerLevel level, ChunkPos chunk) {
        level.getBlockState(chunk.getMiddleBlockPosition(level.getMinY()));
    }

    private static void assertTheReadIsNamed(
            GameTestHelper helper, ChunkLoadWatch watch, ChunkPos chunk) {
        List<ChunkLoadWatch.Load> loads = watch.modLoads();
        helper.assertTrue(
                loads.stream()
                        .anyMatch(load ->
                                load.pos().equals(chunk)
                                        && load.line()
                                                .matches(
                                                        "TestToolGameTests"
                                                                + "\\.readABlockIn:\\d+")),
                "the watch does not name the read of " + chunk + ", it has " + loads);
        helper.assertTrue(fails(watch::assertNoLoads), "a test with a chunk load passes");
    }

    // The feeder scan.

    /**
     * The animal stands three blocks before the edge of the loaded land, and its feeder sensor,
     * with a radius of 20 blocks, reaches 17 blocks past it. One scan finds the feeder on the
     * loaded side, so the scan ran, and loads no chunk.
     */
    public static void aDinosaurAtTheEdgeOfTheLoadedLandScansForFeedersAndLoadsNoChunk(
            GameTestHelper helper) {
        Dinosaur animal = HerdGameTests.hatch(helper, EntityInit.GALLIMIMUS.get(), MIDDLE, 0D);
        animal.setNoAi(true);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    assertTheLandEnds(helper);
                    assertNoChunkIsLoading(helper, firstUnloadedChunk(helper));
                })
                .thenExecute(() -> scanAtTheEdge(helper, animal))
                .thenSucceed();
    }

    private static void scanAtTheEdge(GameTestHelper helper, Dinosaur animal) {
        ServerLevel level = helper.getLevel();
        ChunkPos unloaded = firstUnloadedChunk(helper);
        BlockPos place = onTheGround(level, unloaded, ANIMAL_BEFORE_EDGE);
        BlockPos feeder = onTheGround(level, unloaded, FEEDER_BEFORE_EDGE);
        BlockState before = level.getBlockState(feeder);
        Meal.placeFeeder(helper, relative(helper, feeder), Items.WHEAT);
        try {
            animal.setPos(Vec3.atBottomCenterOf(place));
            helper.assertFalse(level.isLoaded(place.south(ANIMAL_BEFORE_EDGE)), "the land goes on");
            ChunkLoadWatch watch = ChunkLoadWatch.arm(helper);

            // A new sensor scans at its first tick.
            feederSensor(helper, animal).tick(level, animal);

            assertKnows(helper, animal, feeder);
            watch.assertNoLoads();
            helper.assertFalse(isLoaded(level, unloaded), "the scan loaded the land past the edge");
        } finally {
            // The place lies outside the arena, where a later test can stand.
            level.setBlock(
                    feeder, before, Block.UPDATE_CLIENTS | Block.UPDATE_SKIP_ALL_SIDEEFFECTS);
            animal.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)));
        }
    }

    /** With all land in reach loaded, the animal's own brain finds the feeder, as before. */
    public static void aFeederInLoadedLandIsStillFound(GameTestHelper helper) {
        BlockPos feeder = MIDDLE.east(6);
        Meal.placeFeeder(helper, feeder, Items.WHEAT);
        Dinosaur animal = HerdGameTests.hatch(helper, EntityInit.GALLIMIMUS.get(), MIDDLE, 0D);
        helper.startSequence()
                .thenWaitUntil(() -> assertKnows(helper, animal, helper.absolutePos(feeder)))
                .thenSucceed();
    }

    private static void assertKnows(GameTestHelper helper, Dinosaur animal, BlockPos feeder) {
        BlockPos known = BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        helper.assertTrue(
                feeder.equals(known), "the animal knows the feeder " + known + ", not " + feeder);
    }

    // Every sensor that getSensors makes takes the dinosaur that it was made for.
    @SuppressWarnings("unchecked")
    private static ExtendedSensor<Dinosaur> feederSensor(GameTestHelper helper, Dinosaur animal) {
        for (ExtendedSensor<? extends Dinosaur> sensor : animal.getSensors(animal)) {
            if (sensor.type() == SensorTypesInit.NEAREST_FEEDER_SENSOR.get()) {
                return (ExtendedSensor<Dinosaur>) sensor;
            }
        }
        throw helper.assertionException(Component.literal("the animal has no feeder sensor"));
    }

    // The move metrics.

    /**
     * Three animals walk by script, all in one tick. One goes 10 blocks straight on; one goes 5
     * blocks, turns by 90 degrees and goes 5 more; one wants to walk and stands. So the walked
     * length is 20 blocks for 17.07 blocks of straight line, with one heading change and one stuck
     * episode, and the first two are never nearer than 7 blocks from middle to middle.
     */
    public static void theMoveMetricsReadAScriptedWalk(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        Vec3 straightStart = new Vec3(3.5, FLOOR_Y, 3.5);
        Vec3 cornerStart = new Vec3(3.5, FLOOR_Y, 10.5);
        List<Dinosaur> animals =
                HerdScenes.hatch(
                        helper,
                        type,
                        List.of(straightStart, cornerStart, new Vec3(18.5, FLOOR_Y, 20.5)));
        Dinosaur held = animals.get(2);
        held.getMoveControl().setWantedPosition(held.getX() + 4, held.getY(), held.getZ(), 1);

        MoveMetrics metrics = MoveMetrics.start("the scripted walk", animals);
        for (int tick = 1; tick <= METRIC_TICKS; tick++) {
            int steps = Math.min(tick, WALK_TICKS);
            int east = Math.min(steps, CORNER_TICK);
            Vec3 straight = straightStart.add(STEP * steps, 0, 0);
            Vec3 corner = cornerStart.add(STEP * east, 0, STEP * (steps - east));
            animals.get(0).setPos(helper.absoluteVec(straight));
            animals.get(1).setPos(helper.absoluteVec(corner));
            metrics.tick();
            if (tick == WALK_TICKS) {
                metrics.reachedGoal();
            }
        }

        assertNear(helper, metrics.pathShare(), 1.1716, "the path share");
        assertNear(helper, metrics.leastGap(), 7 - held.getBbWidth(), "the least gap");
        helper.assertValueEqual(metrics.headingChanges(), 1, "the heading changes");
        helper.assertValueEqual(metrics.stuckEpisodes(), 1, "the stuck episodes");
        helper.assertTrue(
                metrics.line().contains("3 animals, goal in 40 ticks, path / straight line 1.17"),
                "the line of the scene is: " + metrics.line());
        helper.succeed();
    }

    private static void assertNear(
            GameTestHelper helper, double actual, double expected, String what) {
        helper.assertTrue(
                Math.abs(actual - expected) < 0.001, what + " is " + actual + ", not " + expected);
    }

    // The herd scene.

    /**
     * Fifty Gallimimus, whose shipped record gives a herd at most 12, become one herd of fifty with
     * one leader. The herd area has the default scale: a radius of about 40 blocks, and 17 at the
     * scale 1 of the old herd arenas.
     */
    public static void aHerdSceneOfFiftyIsOneHerdOfFifty(GameTestHelper helper) {
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        HerdScenes.swapCapacity(helper, type, FIFTY);
        HerdGameTests.removeLeftoverDinosaurs(helper);
        List<Dinosaur> animals =
                HerdScenes.hatch(
                        helper,
                        type,
                        HerdScenes.grid(FIFTY_FIRST, FIFTY_COLUMNS, FIFTY, FIFTY_STEP));
        helper.startSequence()
                .thenWaitUntil(() -> HerdScenes.assertOneHerd(helper, animals))
                .thenExecute(() -> {
                    DinoGroup herd = HerdScenes.herdOf(animals);
                    helper.assertValueEqual(herd.size(), 50, "the members of the herd");
                    long leaders = animals.stream().filter(Dinosaur::isGroupLeader).count();
                    helper.assertValueEqual(leaders, 1L, "the leaders of the herd");
                    double radius = HerdSpacing.herdRadius(herd, animals.getFirst());
                    helper.assertTrue(
                            radius > 30 && radius < 56, "the herd area has a radius of " + radius);
                })
                .thenSucceed();
    }

    // Helpers.

    /** Waits until the land south of the arena ends: a test before this one can leave it loaded. */
    private static void assertTheLandEnds(GameTestHelper helper) {
        helper.assertTrue(
                firstUnloadedChunk(helper) != null, "all land south of the arena is loaded");
    }

    /** Returns some chunk far from the arena, on any side of it. */
    private static ChunkPos randomFarChunk(GameTestHelper helper) {
        ChunkPos middle = ChunkPos.containing(helper.absolutePos(MIDDLE));
        RandomSource random = helper.getLevel().getRandom();
        int along = Mth.nextInt(random, LEAST_CHUNKS_AWAY, MOST_CHUNKS_AWAY);
        int across = Mth.nextInt(random, -MOST_CHUNKS_AWAY, MOST_CHUNKS_AWAY);
        return switch (random.nextInt(4)) {
            case 0 -> new ChunkPos(middle.x() + along, middle.z() + across);
            case 1 -> new ChunkPos(middle.x() - along, middle.z() + across);
            case 2 -> new ChunkPos(middle.x() + across, middle.z() + along);
            default -> new ChunkPos(middle.x() + across, middle.z() - along);
        };
    }

    private static ChunkPos eastOf(ChunkPos chunk) {
        return new ChunkPos(chunk.x() + 1, chunk.z());
    }

    /** Returns the first chunk south of the arena that is not loaded, or null with none near. */
    private static @Nullable ChunkPos firstUnloadedChunk(GameTestHelper helper) {
        ChunkPos middle = ChunkPos.containing(helper.absolutePos(MIDDLE));
        for (int south = 1; south <= MOST_CHUNKS_SOUTH; south++) {
            ChunkPos chunk = new ChunkPos(middle.x(), middle.z() + south);
            if (!isLoaded(helper.getLevel(), chunk)) {
                return chunk;
            }
        }
        return null;
    }

    /**
     * Waits until no chunk round this one is on its way. Such a chunk counts as loaded, and a read
     * of it ends its load inside the call of the reader, which the watch would blame.
     */
    private static void assertNoChunkIsLoading(GameTestHelper helper, ChunkPos middle) {
        ServerLevel level = helper.getLevel();
        ChunkPos.rangeClosed(middle, SCAN_CHUNKS)
                .forEach(chunk ->
                        helper.assertTrue(
                                !isLoaded(level, chunk)
                                        || level.getChunkSource().getChunkNow(chunk.x(), chunk.z())
                                                != null,
                                "the chunk " + chunk + " still loads"));
    }

    private static boolean isLoaded(ServerLevel level, ChunkPos chunk) {
        return level.getChunkSource().hasChunk(chunk.x(), chunk.z());
    }

    /** The first free block over the ground, {@code blocks} north of the edge of the chunk. */
    private static BlockPos onTheGround(ServerLevel level, ChunkPos chunk, int blocks) {
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMinBlockZ() - blocks;
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
    }

    /** A place in the world, relative to the test. {@code relativePos} gives it mirrored. */
    private static BlockPos relative(GameTestHelper helper, BlockPos pos) {
        return BlockPos.containing(helper.relativeVec(Vec3.atCenterOf(pos)));
    }

    /** Whether a check fails the test. */
    private static boolean fails(Runnable check) {
        try {
            check.run();
            return false;
        } catch (GameTestException _) {
            // The failure is what the caller asks for.
            return true;
        }
    }
}
