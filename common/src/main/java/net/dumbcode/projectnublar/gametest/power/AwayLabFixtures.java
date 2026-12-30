package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.Lab;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedDataType;
import org.jetbrains.annotations.Nullable;

/**
 * Two equal labs for the tests of {@link AwayLabGameTests}, and the steps of their time. The chunks
 * of the first one stay loaded, and it does each tick by the live rules. The test lets the chunks
 * of the second one go and loads them again.
 *
 * <p>Tick 0 is the tick in which both labs get their items, so tick 1 is the first one in which
 * they can work. A step "at tick n" runs after the blocks did tick n. All ticks are real ones.
 */
final class AwayLabFixtures {
    /** The most ticks in which a chunk that a test let go leaves the loaded land. */
    private static final int UNLOAD_TICKS = 20;

    private final GameTestHelper helper;
    private final Lab loaded;
    private final Lab away;
    private final GameTestSequence sequence;
    private final List<Trip> trips = new ArrayList<>();

    /** The game time of tick 0. */
    private long startTime;

    /** The slices that the loaded lab had before tick 0; a lab that stays gets no others. */
    private long slicesOfLoaded;

    /** The game time from which on no chunk of the second lab was loaded; -1 while one is. */
    private long leftAt = -1;

    /** The generator of the second lab before it left. */
    private @Nullable GeneratorBlockEntity generatorThatLeft;

    /** The first fault that a check of {@link #watchUntil} found. */
    private @Nullable GameTestAssertException fault;

    /**
     * One time away of the second lab.
     *
     * @param leftAt the game time from which on none of its chunks was loaded
     * @param backAt the game time at which all of them ticked again
     */
    private record Trip(long leftAt, long backAt) {}

    private AwayLabFixtures(GameTestHelper helper, Lab loaded, Lab away) {
        this.helper = helper;
        this.loaded = loaded;
        this.away = away;
        this.sequence = helper.startSequence();
    }

    /**
     * Builds two labs of a Processor beside a Basic Generator, each in one chunk.
     *
     * @param region the first of two region numbers, unique among all tests with regions
     */
    static AwayLabFixtures oneChunk(GameTestHelper helper, int region) {
        return oneChunk(helper, region, helper.getLevel());
    }

    /**
     * As {@link #oneChunk(GameTestHelper, int)}, but the lab that is left behind stands in another
     * level. It is the only lab there, so a test may do something to the power lines of that level.
     */
    static AwayLabFixtures oneChunk(GameTestHelper helper, int region, ServerLevel levelOfAway) {
        return new AwayLabFixtures(
                helper,
                AwayLineFixtures.oneChunk(helper, helper.getLevel(), region),
                AwayLineFixtures.oneChunk(helper, levelOfAway, region + 1));
    }

    /** As {@link #oneChunk(GameTestHelper, int)}, with an Incubator in place of the Processor. */
    static AwayLabFixtures withIncubators(GameTestHelper helper, int region) {
        return new AwayLabFixtures(
                helper,
                AwayLineFixtures.oneChunkWithIncubator(helper, region),
                AwayLineFixtures.oneChunkWithIncubator(helper, region + 1));
    }

    /**
     * Builds two labs with the same run of conduits between the generator, in part 0, and the
     * Processor, in part 1.
     */
    static AwayLabFixtures withConduits(GameTestHelper helper, int region) {
        return new AwayLabFixtures(
                helper,
                AwayLineFixtures.home(helper, region),
                AwayLineFixtures.away(helper, region + 1, 2));
    }

    /** Returns the lab whose chunks stay loaded. */
    Lab loaded() {
        return this.loaded;
    }

    /** Returns the lab that the test leaves behind. */
    Lab away() {
        return this.away;
    }

    // The steps.

    /** Waits until both labs run, and gives them the same items in one tick: tick 0. */
    AwayLabFixtures start(Consumer<Lab> stock) {
        waitUntil(
                chunkWait(
                        this.helper,
                        () -> {
                            for (Lab lab : List.of(this.loaded, this.away)) {
                                lab.assertTicks();
                                assertOwesNothing(lab);
                            }
                        }));
        return then(() -> {
            stock.accept(this.loaded);
            stock.accept(this.away);
            this.startTime = now();
            this.slicesOfLoaded = this.loaded.record().settlements();
        });
    }

    /** Runs a step in the tick in which the last one ended; a check that is red ends the test. */
    AwayLabFixtures then(Runnable step) {
        this.sequence.thenExecute(step);
        return this;
    }

    /** Waits until a check is green. */
    AwayLabFixtures waitUntil(Runnable check) {
        this.sequence.thenWaitUntil(check);
        return this;
    }

    /** Runs a check in each of the next ticks. */
    AwayLabFixtures during(int ticks, Runnable check) {
        this.sequence.thenExecuteFor(ticks, check);
        return this;
    }

    /** Waits for tick {@code tick}. When the second lab is away, it must be so all of the time. */
    AwayLabFixtures untilTick(int tick) {
        return watchUntil(
                tick,
                () -> {
                    if (this.leftAt >= 0) {
                        this.away.assertAway();
                    }
                });
    }

    /**
     * Waits for tick {@code tick} and runs a check in each tick up to it. The test ends with the
     * first fault when that tick has come.
     */
    AwayLabFixtures watchUntil(int tick, Runnable check) {
        waitUntil(() -> {
            if (this.fault == null) {
                try {
                    check.run();
                } catch (GameTestAssertException red) {
                    // In a wait it would only mean "not yet".
                    this.fault = red;
                }
            }
            this.helper.assertTrue(tick() >= tick, "it is not tick " + tick + " yet");
        });
        return then(() -> {
            if (this.fault != null) {
                throw this.fault;
            }
            this.helper.assertValueEqual(tick(), (long) tick, "the tick, after a step that ended");
        });
    }

    /** Lets all chunks of the second lab go at tick {@code tick}. It must owe nothing then. */
    AwayLabFixtures leaveAt(int tick) {
        untilTick(tick);
        then(() -> {
            assertOwesNothing(this.away);
            this.generatorThatLeft = this.away.generatorEntity();
            this.away.setForced(false);
        });
        waitUntil(chunkWait(this.helper, this.away::assertAway));
        return then(() -> {
            this.helper.assertTrue(
                    tick() - tick <= UNLOAD_TICKS, "the lab left only at tick " + tick());
            this.leftAt = now();
        });
    }

    /** Loads one part of the second lab, while the others stay away. */
    AwayLabFixtures loadPart(int part) {
        then(this::assertLeftTheMemory);
        return waitUntil(
                chunkWait(this.helper, () -> AwayLineFixtures.setLoaded(this.away, part, true)));
    }

    /** Loads the whole second lab, and notes its time away. */
    AwayLabFixtures load() {
        then(() -> {
            assertLeftTheMemory();
            this.away.setForced(true);
        });
        waitUntil(chunkWait(this.helper, this.away::assertTicks));
        return then(() -> {
            this.trips.add(new Trip(this.leftAt, now()));
            this.leftAt = -1;
        });
    }

    /** Waits until the second lab owes nothing. */
    AwayLabFixtures settle() {
        return waitUntil(() -> assertOwesNothing(this.away));
    }

    /** Removes both labs and ends the test. */
    void clearAndSucceed() {
        then(() -> {
            this.loaded.clear();
            this.away.clear();
        });
        this.sequence.thenSucceed();
    }

    // The checks.

    private long now() {
        return this.helper.getLevel().getGameTime();
    }

    /** Returns the ticks since the labs got their items. */
    private long tick() {
        return now() - this.startTime;
    }

    private void assertOwesNothing(Lab lab) {
        this.helper.assertTrue(lab.owesNothing(), "a lab still owes time: " + lab.record());
    }

    /** Fails when a chunk only stopped, so that its blocks never went through their save. */
    private void assertLeftTheMemory() {
        this.helper.assertTrue(
                this.generatorThatLeft != null && this.generatorThatLeft.isRemoved(),
                "the generator is still in memory");
    }

    /**
     * Fails unless the first lab lived all of the time and the second one was away for this number
     * of times.
     *
     * @param leastTicks the fewest ticks of each time away
     */
    void assertTimesAway(int count, int leastTicks) {
        assertOwesNothing(this.loaded);
        this.helper.assertValueEqual(
                this.loaded.record().settlements(),
                this.slicesOfLoaded,
                "slices of the lab that stayed loaded");
        this.helper.assertValueEqual(this.trips.size(), count, "times away");
        for (Trip trip : this.trips) {
            this.helper.assertTrue(
                    trip.backAt() - trip.leftAt() >= leastTicks, "a time away was short: " + trip);
        }
    }

    /**
     * Fails unless both labs, read in this tick, are at most one tick apart in what they did and
     * hold ({@link AwayLineFixtures#assertWithinOneTick}), with as many tubes in their output. Only
     * a compare while the coal burns sees each lost tick: a dark lab stays as it is.
     *
     * @param leastWork the fewest ticks of work of the first lab
     */
    void assertTwins(int leastWork) {
        AwayLineFixtures.assertWithinOneTick(this.helper, this.loaded, this.away, leastWork);
        this.helper.assertValueEqual(
                this.away.tubesInOutput(), this.loaded.tubesInOutput(), "tubes in the output");
    }

    // The save of a level.

    /**
     * Puts the second lab and the power lines of its level through their save, as a stop and a
     * start of the server do.
     *
     * @param level the level of the second lab, which holds no other lab
     */
    void restartAway(ServerLevel level) {
        long fedTo = this.away.record().fedTo();
        Tag saved =
                PowerNetworkManager.CODEC
                        .encodeStart(NbtOps.INSTANCE, PowerNetworkManager.get(level))
                        .getOrThrow();
        PowerNetworkManager after =
                PowerNetworkManager.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow();
        // The storage finds the data of a level by the id of its type alone.
        level.getDataStorage()
                .set(
                        new SavedDataType<>(
                                Constants.modLoc("power_networks"),
                                () -> after,
                                PowerNetworkManager.CODEC,
                                null),
                        after);
        this.helper.assertTrue(
                PowerNetworkManager.get(level) == after, "the level kept its old power lines");
        after.setReplayBudgetForTests(AwayReplayTestEnvironment.BUDGET_MEMBER_TICKS);

        this.helper.assertValueEqual(
                this.away.record().fedTo(), fedTo, "the time of the last feed in the save");
        // The lines are there first, as in a start: each block that loads tells them of itself.
        for (BlockPos pos : List.of(this.away.machine(0), this.away.generator())) {
            AwayMember member = memberAt(level, pos);
            long clock = member.awayClock();
            AwayLineFixtures.saveAndLoad(level, pos);
            AwayMember loadedAgain = memberAt(level, pos);
            this.helper.assertTrue(loadedAgain != member, "it is the old block at " + pos);
            this.helper.assertValueEqual(
                    loadedAgain.awayClock(), clock, "the saved clock of the block at " + pos);
        }
    }

    private AwayMember memberAt(ServerLevel level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof AwayMember member) {
            return member;
        }
        throw this.helper.assertionException(Component.literal("no member of a line at " + pos));
    }
}
