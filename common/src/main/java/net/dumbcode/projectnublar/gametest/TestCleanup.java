package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.world.LevelWork;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;

/**
 * Undoes what a GameTest switched on for the whole server, such as a count or a listener. It runs
 * once: at {@link #close}, or by itself {@value #MISSED_TICKS} ticks after the test is over,
 * whether the test passed, failed, timed out or was stopped. {@code
 * GameTestHelper.runBeforeTestEnd} does not do this: it runs near the time limit only.
 *
 * <p>The next batch can start before those ticks are over. So a state that would disturb another
 * test goes into the teardown of an environment ({@link WorldStateTestEnvironment}). Server thread
 * only.
 */
final class TestCleanup {
    /**
     * A test that misses this many ticks is over. A level ticks before the tests of the same tick,
     * and nothing marks the last tick of a test that times out, so a test that runs can miss two.
     */
    private static final int MISSED_TICKS = 3;

    private static final List<TestCleanup> OPEN = new ArrayList<>();

    static {
        LevelWork.everyTick(TestCleanup::closeEnded);
    }

    private final ServerLevel level;
    private final Runnable undo;
    private long lastTestTick;

    private TestCleanup(ServerLevel level, Runnable undo) {
        this.level = level;
        this.undo = undo;
        this.lastTestTick = level.getGameTime();
    }

    /**
     * Undoes something at the end of a test. Call it at the start of the test or in a step of a
     * sequence, but not in a tick action, because it adds one.
     *
     * @param undo what to do at the end; it must not fail
     */
    static TestCleanup atEnd(GameTestHelper helper, Runnable undo) {
        TestCleanup cleanup = new TestCleanup(helper.getLevel(), undo);
        OPEN.add(cleanup);
        helper.onEachTick(() -> cleanup.lastTestTick = cleanup.level.getGameTime());
        return cleanup;
    }

    /** Counts the path searches ({@link SearchCount}) until the test is over. */
    static void countSearches(GameTestHelper helper) {
        SearchCount.enable(true);
        atEnd(helper, () -> SearchCount.enable(false));
    }

    /** Undoes it now. A second call does nothing. */
    void close() {
        if (OPEN.remove(this)) {
            this.undo.run();
        }
    }

    private static void closeEnded(ServerLevel ticked) {
        if (!OPEN.isEmpty()) {
            List.copyOf(OPEN).stream()
                    .filter(cleanup -> cleanup.isOver(ticked))
                    .forEach(TestCleanup::close);
        }
    }

    /** Whether the test is over, seen from a level that has just ticked. */
    private boolean isOver(ServerLevel ticked) {
        return this.level.getServer() != ticked.getServer()
                || this.level.getGameTime() - this.lastTestTick >= MISSED_TICKS;
    }
}
