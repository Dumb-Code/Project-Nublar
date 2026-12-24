package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.world.ChunkLoads;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.level.block.entity.TestInstanceBlockEntity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Finds code of the mod that loads land. While it is armed for a test, it hears of each chunk that
 * loads in the test's area ({@link ChunkLoads}). It records a chunk that the mod loaded, with the
 * first line of the mod in the stack; a load with no such line (a ticket, vanilla) it only counts.
 *
 * <p>The area is the arena of the test and {@value #REACH_BLOCKS} blocks round it, or the reach
 * that the test gives. It is wide, because the reads that load land are the far ones: all land near
 * an animal that ticks is loaded.
 *
 * <p><b>Whose load it is.</b> A stack holds classes and no animal, so a load does not show which
 * test it comes from. The watch knows it another way: its test runs alone. All tests of one
 * environment run at the same time, and two environments never do. So {@link #arm} fails a test
 * that shares its environment, before it can blame it for the load of a neighbour. While a test
 * runs that is alone in its environment, each load by a line of the mod is its own, however far
 * away. The game's own loads have no line of the mod in the stack and blame nobody.
 *
 * <p>Arm the watch after the test has built its scene, because a line of a GameTest is a line of
 * the mod too. A watch is armed as long as its test runs, and it ends by itself with the test,
 * whether the test passed, failed or timed out. Server thread only.
 */
final class ChunkLoadWatch {
    /**
     * The reach of a watch, in blocks. The farthest place that an animal looks at is the target of
     * a roaming journey, at most 314 blocks from the leader ({@code JourneyPolicy.JOURNEY_MAX}).
     * The rest is for a leader outside the arena, as in the scenes that lay their own ground: the
     * farthest one begins 106 blocks from its arena.
     */
    static final int REACH_BLOCKS = 512;

    private static final String MOD_PACKAGE = "net.dumbcode.projectnublar.";
    private static final String GAME_PACKAGE = "net.minecraft.";

    /**
     * A test that misses this many ticks is over. A level ticks before the tests of the same tick,
     * so while its test runs, a watch is at most one tick behind.
     */
    private static final int MISSED_TICKS = 2;

    /** The watches of the test that runs now, and of tests that ended since the last chunk load. */
    private static final List<ChunkLoadWatch> ARMED = new ArrayList<>();

    private final GameTestHelper helper;
    private final ServerLevel level;
    private final AABB area;
    private final List<Load> modLoads = new ArrayList<>();
    private int otherLoads;
    private long lastTestTick;

    private ChunkLoadWatch(GameTestHelper helper, int reachBlocks) {
        this.helper = helper;
        this.level = helper.getLevel();
        this.area = helper.getBounds().inflate(reachBlocks);
        this.lastTestTick = this.level.getGameTime();
    }

    /**
     * A chunk that the mod loaded.
     *
     * @param pos the chunk
     * @param line the first line of the mod in the stack, as {@code class.method:line}
     */
    record Load(ChunkPos pos, String line) {}

    /** Arms a watch with the default reach of {@value #REACH_BLOCKS} blocks. */
    static ChunkLoadWatch arm(GameTestHelper helper) {
        return arm(helper, REACH_BLOCKS);
    }

    /**
     * Arms a watch for the area of the test. It records, and a chunk load does not fail the test by
     * itself. It fails here when another test has the same environment.
     *
     * @param reachBlocks how far round the arena the watch hears of loads, in blocks
     */
    static ChunkLoadWatch arm(GameTestHelper helper, int reachBlocks) {
        assertRunsAlone(helper);
        ChunkLoadWatch watch = new ChunkLoadWatch(helper, reachBlocks);
        ARMED.add(watch);
        ChunkLoads.listen(ChunkLoadWatch::hear);
        helper.onEachTick(() -> watch.lastTestTick = watch.level.getGameTime());
        return watch;
    }

    /**
     * Arms a watch with the default reach of {@value #REACH_BLOCKS} blocks, and fails the test in
     * the tick in which the mod has loaded a chunk.
     */
    static ChunkLoadWatch guard(GameTestHelper helper) {
        return guard(helper, REACH_BLOCKS);
    }

    /**
     * Arms a watch as {@link #arm(GameTestHelper, int)} does, and fails the test in the tick in
     * which the mod has loaded a chunk.
     *
     * @param reachBlocks how far round the arena the watch hears of loads, in blocks
     */
    static ChunkLoadWatch guard(GameTestHelper helper, int reachBlocks) {
        ChunkLoadWatch watch = arm(helper, reachBlocks);
        helper.onEachTick(watch::assertNoLoads);
        return watch;
    }

    /** Returns the chunks that the mod loaded since the watch was armed, the first one first. */
    List<Load> modLoads() {
        return List.copyOf(this.modLoads);
    }

    /** Returns how many chunks loaded with no line of the mod in the stack. */
    int otherLoads() {
        return this.otherLoads;
    }

    /** Fails the test when the mod has loaded a chunk; the message names the chunk and the line. */
    void assertNoLoads() {
        if (this.modLoads.isEmpty()) {
            return;
        }
        Load first = this.modLoads.getFirst();
        this.helper.fail(
                Component.literal(
                        "the mod loaded "
                                + this.modLoads.size()
                                + " chunks; the first is "
                                + first.pos()
                                + ", at "
                                + first.line()));
    }

    /** Fails the test when another test has its environment, and so runs at the same time. */
    private static void assertRunsAlone(GameTestHelper helper) {
        Registry<GameTestInstance> tests =
                helper.getLevel().registryAccess().lookupOrThrow(Registries.TEST_INSTANCE);
        Holder<TestEnvironmentDefinition<?>> environment = environmentOf(helper, tests);
        long sharers =
                tests.listElements()
                        .filter(test -> test.value().batch().equals(environment))
                        .count();
        helper.assertTrue(
                sharers == 1,
                "A test that watches chunk loads needs an environment of its own"
                        + " (ModGameTestProvider.ownGrowthTest): "
                        + environment.getRegisteredName()
                        + " has "
                        + sharers
                        + " tests, and the watch would blame this one for their loads.");
    }

    /**
     * Returns the environment of the running test. The test block names the test; it stands below
     * the north-west corner of the arena and its padding.
     */
    private static Holder<TestEnvironmentDefinition<?>> environmentOf(
            GameTestHelper helper, Registry<GameTestInstance> tests) {
        BlockPos corner = BlockPos.containing(helper.getBoundsWithPadding().getMinPosition());
        return helper.getLevel()
                .getBlockEntity(corner.offset(0, -1, -1), BlockEntityTypes.TEST_INSTANCE_BLOCK)
                .flatMap(TestInstanceBlockEntity::test)
                .flatMap(tests::get)
                .map(test -> test.value().batch())
                .orElseThrow(() ->
                        helper.assertionException(
                                Component.literal("the arena has no test block")));
    }

    /** Gives a load to each armed watch in whose area it lies, and drops the watches that ended. */
    private static void hear(ServerLevel level, ChunkPos pos) {
        ARMED.removeIf(watch -> watch.isOver(level));
        if (ARMED.isEmpty()) {
            ChunkLoads.listen(null);
            return;
        }
        String line = null;
        boolean lineIsKnown = false;
        for (ChunkLoadWatch watch : ARMED) {
            if (watch.level != level || !watch.covers(pos)) {
                continue;
            }
            // The stack is read once for each load, and only for a load that a watch covers.
            if (!lineIsKnown) {
                line = firstLineOfTheMod();
                lineIsKnown = true;
            }
            watch.record(pos, line);
        }
    }

    private void record(ChunkPos pos, @Nullable String line) {
        if (line == null) {
            this.otherLoads++;
        } else {
            this.modLoads.add(new Load(pos, line));
        }
    }

    /** Whether the test of this watch is over, seen from a level that has just loaded a chunk. */
    private boolean isOver(ServerLevel heard) {
        return this.level.getServer() != heard.getServer()
                || this.level.getGameTime() - this.lastTestTick > MISSED_TICKS;
    }

    private boolean covers(ChunkPos pos) {
        return pos.x() >= SectionPos.blockToSectionCoord(this.area.minX)
                && pos.x() <= SectionPos.blockToSectionCoord(this.area.maxX)
                && pos.z() >= SectionPos.blockToSectionCoord(this.area.minZ)
                && pos.z() <= SectionPos.blockToSectionCoord(this.area.maxZ);
    }

    /**
     * Returns the first line of the mod under the chunk load, or null when the stack has none. The
     * lines above the game's own are the hook itself: this class, {@link ChunkLoads}, the mod's
     * listener and the event code of the loader.
     */
    private static @Nullable String firstLineOfTheMod() {
        return StackWalker.getInstance()
                .walk(frames ->
                        frames.dropWhile(frame -> !frame.getClassName().startsWith(GAME_PACKAGE))
                                .filter(frame -> frame.getClassName().startsWith(MOD_PACKAGE))
                                .findFirst()
                                .map(ChunkLoadWatch::name)
                                .orElse(null));
    }

    private static String name(StackWalker.StackFrame frame) {
        String type = frame.getClassName();
        return type.substring(type.lastIndexOf('.') + 1)
                + "."
                + frame.getMethodName()
                + ":"
                + frame.getLineNumber();
    }
}
