package net.dumbcode.projectnublar.gametest;

import java.util.EnumMap;
import java.util.Map;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.NeedWalkNavigation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount.Outcome;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchResult;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of how a path search of a dinosaur runs and ends (F2.2). Run a test with {@code /test
 * run projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The animals have no behaviours, so only the test asks for a path. Each test has an environment
 * of its own, because it watches that no chunk loads.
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
        SearchCount.enable(true);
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
                            SearchCount.enable(false);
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
        SearchCount.enable(true);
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

                            SearchCount.enable(false);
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
        for (SearchCount.Search search : SearchCount.searches()) {
            if (search.animal().equals(animal.getUUID())) {
                counts.merge(search.outcome(), 1, Integer::sum);
            }
        }
        helper.assertValueEqual(counts, expected, "the searches");
    }
}
