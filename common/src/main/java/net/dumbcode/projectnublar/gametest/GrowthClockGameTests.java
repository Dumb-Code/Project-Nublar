package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.api.dinosaur.GrowthClock;
import net.dumbcode.projectnublar.data.ReloadHooks;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.Level;

/**
 * GameTests of the growth clock and of the hook of each data load (F2.1). Run a test with {@code
 * /test run projectnublar:<name>}, where the name is the method name in lower case:
 *
 * <ul>
 *   <li>{@code timeaddmovestheclockbyitsticksandsendsonepacket}
 *   <li>{@code withnojumpnopacketgoesoutin200ticks}
 *   <li>{@code abackwardtimesetaddsnothing}
 *   <li>{@code thenetherreadstheoverworldclock}
 *   <li>{@code thedataloadhookranfortheserverstart}
 * </ul>
 *
 * The first four move or watch the world's day time, so each runs alone in a {@link
 * GrowthClockTestEnvironment} of its own, which puts the day time and the skipped ticks back. The
 * clock counts at the end of the overworld's tick, before the tests of that tick run, so a test
 * waits {@link #SETTLE_TICKS} ticks after each move: that also shows that a move counts one time.
 */
public final class GrowthClockGameTests {
    /** The ticks of one move of the day time: about a night's sleep. */
    private static final int MOVE_TICKS = 12_000;

    /** The ticks between a move of the day time and the checks. */
    private static final int SETTLE_TICKS = 5;

    /** The ticks in which no packet may go out. */
    private static final int QUIET_TICKS = 200;

    private GrowthClockGameTests() {
        throw new AssertionError("No GrowthClockGameTests instances");
    }

    /** A {@code /time add 12000} gives 12,000 skipped ticks and one packet, one time. */
    public static void timeAddMovesTheClockByItsTicksAndSendsOnePacket(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GrowthClock clock = GrowthClock.get(level.getServer());
        long skippedBefore = clock.skippedTicks();
        int packetsBefore = clock.packetsSent();

        level.getServer().clockManager().addTicks(overworldClock(level), MOVE_TICKS);

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    clock.skippedTicks() - skippedBefore,
                                    12_000L,
                                    "ticks that the move added");
                            helper.assertValueEqual(
                                    clock.packetsSent() - packetsBefore, 1, "packets for one move");
                        })
                .thenSucceed();
    }

    /** While the day time runs as usual for 200 ticks, no packet goes out. */
    public static void withNoJumpNoPacketGoesOutIn200Ticks(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GrowthClock clock = GrowthClock.get(level.getServer());
        long skippedBefore = clock.skippedTicks();
        int packetsBefore = clock.packetsSent();
        long dayBefore = level.getOverworldClockTime();

        helper.startSequence()
                .thenExecuteAfter(
                        QUIET_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    level.getOverworldClockTime() - dayBefore,
                                    200L,
                                    "ticks that the day time ran");
                            helper.assertValueEqual(
                                    clock.packetsSent(), packetsBefore, "packets with no jump");
                            helper.assertValueEqual(
                                    clock.skippedTicks(), skippedBefore, "skipped ticks");
                        })
                .thenSucceed();
    }

    /**
     * A {@code /time set} to an earlier time adds nothing and sends nothing. The day time first
     * goes forward, so there is always room for the way back.
     */
    public static void aBackwardTimeSetAddsNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        GrowthClock clock = GrowthClock.get(level.getServer());
        level.getServer().clockManager().addTicks(overworldClock(level), MOVE_TICKS);
        long[] skippedBefore = new long[1];
        int[] packetsBefore = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            skippedBefore[0] = clock.skippedTicks();
                            packetsBefore[0] = clock.packetsSent();
                            level.getServer()
                                    .clockManager()
                                    .setTotalTicks(
                                            overworldClock(level),
                                            level.getOverworldClockTime() - MOVE_TICKS);
                        })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    clock.skippedTicks(), skippedBefore[0], "skipped ticks");
                            helper.assertValueEqual(
                                    clock.packetsSent(),
                                    packetsBefore[0],
                                    "packets for a backward move");
                        })
                .thenSucceed();
    }

    /**
     * After a move of the day time the Nether and the overworld read one clock, so an animal that
     * goes through a portal keeps its age.
     */
    public static void theNetherReadsTheOverworldClock(GameTestHelper helper) {
        ServerLevel overworld = helper.getLevel();
        ServerLevel nether = overworld.getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether != null, "the server has no Nether");
        long skippedBefore = GrowthClock.get(overworld.getServer()).skippedTicks();

        overworld.getServer().clockManager().addTicks(overworldClock(overworld), MOVE_TICKS);

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            long expected = overworld.getGameTime() + skippedBefore + 12_000L;
                            helper.assertValueEqual(
                                    GrowthClock.now(overworld),
                                    expected,
                                    "the clock in the overworld");
                            helper.assertValueEqual(
                                    GrowthClock.now(nether), expected, "the clock in the Nether");
                        })
                .thenSucceed();
    }

    /** The first data load of the server ran the hook, not only a later {@code /reload}. */
    public static void theDataLoadHookRanForTheServerStart(GameTestHelper helper) {
        helper.assertTrue(
                ReloadHooks.runs() >= 1, "the data load hook ran " + ReloadHooks.runs() + " times");
        helper.succeed();
    }

    /** Returns the clock that holds the overworld's day time. */
    static Holder<WorldClock> overworldClock(ServerLevel level) {
        return level.registryAccess().getOrThrow(WorldClocks.OVERWORLD);
    }
}
