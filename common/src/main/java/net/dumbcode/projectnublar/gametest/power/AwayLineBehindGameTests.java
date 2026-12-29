package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.assertVerdict;
import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.setKeptLoaded;
import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.setLoaded;
import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.stopTicking;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;
import static net.dumbcode.projectnublar.power.rule.LineWait.SETTLE_WAIT_TICKS;

import java.util.List;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.api.fence.EnumConnectionType;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.Lab;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.power.LineRecord;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;

/**
 * The time away of a part that lost the rest of its line: a part that was left behind and comes
 * back first, a machine without its cable, and machines that cannot or need not wait. The tests run
 * in the environment {@link AwayReplayTestEnvironment}.
 */
public final class AwayLineBehindGameTests {
    // Regions of the far west, beside those of AwayLineEdgeGameTests and AwayLineGameTests.
    private static final int NO_GENERATOR_REGION = 37;
    private static final int OWN_GENERATOR_REGION = 38;
    private static final int TORN_DOWN_REGION = 39;
    private static final int CUT_REGION = 43;
    private static final int OTHER_CABLE_REGION = 44;
    // After those of AwayCreditGameTests.
    private static final int BRANCH_REGION = 80;
    private static final int TWO_LABS_REGION = 81;
    private static final int MIDDLE_LAST_REGION = 82;
    private static final int NEXT_TRIP_REGION = 83;
    private static final int LIT_FENCE_REGION = 84;
    private static final int DARK_FENCE_REGION = 85;
    private static final int NO_GENERATOR_FENCE_REGION = 86;
    private static final int STOPPED_TRIP_REGION = 87;
    // After those of AwayLabGameTests.
    private static final int DEAD_CABLE_REGION = 90;
    private static final int FAR_FENCE_REGION = 91;

    private static final BlockPos MASTER = new BlockPos(6, FLOOR_Y, 6);

    /** Ticks of a wait that must have no limit: longer than one that has it. */
    private static final int LONG_WAIT_TICKS = SETTLE_WAIT_TICKS + 50;

    private static final int WATCH_TICKS = 20;

    /** Ticks inside the wait of a line; a full fence post lasts 35 ticks on its own charge. */
    private static final int FENCE_TICKS = SETTLE_WAIT_TICKS - 100;

    /** Ticks in which no part of a lab is loaded. */
    private static final int AWAY_TICKS = 100;

    private AwayLineBehindGameTests() {
        throw new AssertionError("No instances");
    }

    // A part that was left behind.

    /**
     * The near lab ran on without the far Incubator, and then only the Incubator is loaded. It has
     * no generator, so it waits with no limit and its egg stands. With the near lab it gets the
     * ticks since that one stopped.
     */
    public static void aMachineThatWasLeftBehindWaitsForItsGenerator(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, NO_GENERATOR_REGION, 2, true);
        int[] egg = new int[2];
        long[] stoppedAt = new long[1];

        leaveTheFarPartBehind(helper, lab, 3)
                .thenWaitUntil(chunkWait(helper, () -> onlyTheFarPart(lab)))
                .thenWaitUntil(() -> assertNotBehind(helper, lab))
                .thenExecute(() -> {
                    egg[0] = eggTicks(lab);
                    egg[1] = eggStall(helper, lab);
                    stoppedAt[0] = lab.record().fedTo();
                })
                .thenExecuteFor(
                        LONG_WAIT_TICKS,
                        () -> {
                            assertVerdict(helper, lab.machine(1), Verdict.WAIT);
                            helper.assertValueEqual(eggTicks(lab), egg[0], "work for the egg");
                            helper.assertValueEqual(eggStall(helper, lab), egg[1], "its stall");
                        })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenWaitUntil(() -> assertOwesNothing(helper, lab))
                .thenExecute(() -> {
                    assertEggWorkedSince(helper, lab, egg[0], stoppedAt[0]);
                    lab.clear();
                })
                .thenSucceed();
    }

    /**
     * As above, but the far part has a generator of its own: after the wait it gets its time, lives
     * on, and the near part is the one that is behind.
     */
    public static void aLabThatWasLeftBehindRunsOnWithoutTheOther(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, OWN_GENERATOR_REGION, 2, true);
        BlockPos farGenerator = lab.addFarGenerator(8);
        int[] egg = new int[1];
        long[] stoppedAt = new long[1];

        leaveTheFarPartBehind(helper, lab, 4)
                .thenWaitUntil(chunkWait(helper, () -> onlyTheFarPart(lab)))
                .thenWaitUntil(() -> assertNotBehind(helper, lab))
                .thenExecute(() -> {
                    assertVerdict(helper, farGenerator, Verdict.WAIT);
                    egg[0] = eggTicks(lab);
                    stoppedAt[0] = lab.record().fedTo();
                })
                .thenWaitUntil(() -> assertFarPartLives(helper, lab, farGenerator))
                .thenExecute(() -> {
                    LineRecord record = lab.record();
                    helper.assertTrue(
                            isBehind(record, lab.generator()) && isBehind(record, lab.machine(0)),
                            "the near part is not behind: " + record.members());
                    assertEggWorkedSince(helper, lab, egg[0], stoppedAt[0]);
                })
                .thenExecuteFor(WATCH_TICKS, () -> assertFarPartLives(helper, lab, farGenerator))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenWaitUntil(() -> assertOwesNothing(helper, lab))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /** The near part is torn down while the far one is behind: the far one lives on for good. */
    public static void aLabThatWasLeftBehindRunsOnWhenTheOtherIsTornDown(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, TORN_DOWN_REGION, 2, true);
        BlockPos farGenerator = lab.addFarGenerator(8);

        leaveTheFarPartBehind(helper, lab, 4)
                .thenExecute(lab::tearDownNearPart)
                .thenExecuteAfter(2, () -> {})
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenWaitUntil(() -> assertFarPartLives(helper, lab, farGenerator))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertFarPartLives(helper, lab, farGenerator);
                            helper.assertValueEqual(
                                    recordAt(helper, farGenerator).members().size(), 2, "members");
                        })
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /**
     * The player stays where only the near lab ticks, and the far Incubator is left behind. Then
     * the player goes on a trip, and on the return the near lab ticks first. It waits for the
     * Incubator, and the egg gets the ticks since the near lab stopped.
     */
    public static void aPartLeftBehindGetsTheTimeOfTheNextTrip(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, NEXT_TRIP_REGION, 2, true);
        int[] egg = new int[1];
        long[] stoppedAt = new long[1];

        leaveTheFarPartBehind(helper, lab, 3, egg)
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, false)))
                .thenExecute(() -> stoppedAt[0] = lab.record().fedTo())
                .thenIdle(AWAY_TICKS)
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertNotBehind(helper, lab);
                            assertVerdict(helper, lab.generator(), Verdict.WAIT);
                        })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenWaitUntil(() -> assertOwesNothing(helper, lab))
                .thenExecute(() -> {
                    assertNotBehind(helper, lab);
                    assertEggWorkedSince(helper, lab, egg[0], stoppedAt[0]);
                    lab.clear();
                })
                .thenSucceed();
    }

    /**
     * As above, but on the trip both parts stay loaded and only stop to tick, as a lab beyond the
     * simulation distance does.
     */
    public static void aPartLeftBehindGetsItsTimeAfterATripThatOnlyStoppedTheLab(
            GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, STOPPED_TRIP_REGION, 2, true);
        int[] egg = new int[1];
        long[] stoppedAt = new long[1];

        leaveTheFarPartBehind(helper, lab, 3, egg)
                .thenExecute(() -> {
                    setKeptLoaded(lab, 0, true);
                    setKeptLoaded(lab, 1, true);
                })
                .thenWaitUntil(chunkWait(helper, () -> stopTicking(lab, 1)))
                .thenExecute(() ->
                        helper.assertTrue(
                                isBehind(lab.record(), lab.machine(1)),
                                "the near lab runs and the Incubator is not behind"))
                .thenWaitUntil(chunkWait(helper, () -> stopTicking(lab, 0)))
                .thenWaitUntil(() -> assertNotBehind(helper, lab))
                .thenExecute(() -> stoppedAt[0] = lab.record().fedTo())
                .thenIdle(AWAY_TICKS)
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertNotBehind(helper, lab);
                            assertVerdict(helper, lab.generator(), Verdict.WAIT);
                        })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenWaitUntil(() -> assertOwesNothing(helper, lab))
                .thenExecute(() -> {
                    assertEggWorkedSince(helper, lab, egg[0], stoppedAt[0]);
                    setKeptLoaded(lab, 0, false);
                    setKeptLoaded(lab, 1, false);
                    lab.clear();
                })
                .thenSucceed();
    }

    // A fence near the player, on the line of a lab of which one part is away.

    /**
     * An Incubator of the line goes out of range, and the near lab waits 20 seconds for it. The
     * fence of the line has power all the time, at the conduit and over the wires.
     */
    public static void aFenceKeepsItsPowerWhileItsLineWaits(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, LIT_FENCE_REGION, 2, true);
        List<BlockPos> posts = lab.addFence(9);

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> lab.stock(8, 3))
                .thenWaitUntil(() -> {
                    assertNearPartWorks(helper, lab);
                    assertFence(helper, posts, true);
                    helper.assertValueEqual(lab.record().members().size(), 3, "members");
                })
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    assertFence(helper, posts, true);
                                    setLoaded(lab, 1, false);
                                }))
                .thenExecuteFor(
                        FENCE_TICKS,
                        () -> {
                            assertVerdict(helper, lab.generator(), Verdict.WAIT);
                            assertFence(helper, posts, true);
                        })
                .thenExecuteFor(LONG_WAIT_TICKS, () -> assertFence(helper, posts, true))
                .thenExecute(() -> assertNearPartWorks(helper, lab))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /** As above, but the generator is off and the fence is dark: it stays dark. */
    public static void aDarkFenceStaysDarkWhileItsLineWaits(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, DARK_FENCE_REGION, 2, true);
        List<BlockPos> posts = lab.addFence(9);

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> lab.stock(8, 3))
                .thenWaitUntil(() -> {
                    assertFence(helper, posts, true);
                    helper.assertValueEqual(lab.record().members().size(), 3, "members");
                })
                .thenExecute(() -> {
                    lab.generatorEntity().setSwitchedOn(false);
                    lab.generatorEntity().buffer().setEnergy(0);
                })
                .thenWaitUntil(() -> assertFence(helper, posts, false))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, false)))
                .thenExecuteFor(
                        FENCE_TICKS,
                        () -> {
                            assertVerdict(helper, lab.generator(), Verdict.WAIT);
                            assertFence(helper, posts, false);
                        })
                .thenExecuteFor(LONG_WAIT_TICKS, () -> assertFence(helper, posts, false))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /**
     * The cable of a fence goes on into land that is not loaded, and the player breaks the only
     * generator. No line can feed the fence any more, so it goes dark on its own charge.
     */
    public static void aFenceWithoutItsGeneratorGoesDarkThoughItsCableHasALooseEnd(
            GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, NO_GENERATOR_FENCE_REGION, 2, false);
        List<BlockPos> posts = lab.addFence(9);

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> lab.stock(8, 3))
                .thenWaitUntil(() -> {
                    assertNearPartWorks(helper, lab);
                    assertFence(helper, posts, true);
                })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, false)))
                .thenExecuteFor(WATCH_TICKS, () -> assertFence(helper, posts, true))
                .thenExecute(() -> AwayLineFixtures.remove(helper.getLevel(), lab.generator()))
                // Two full posts share what they have: 35 ticks each, and some to spare.
                .thenIdle(100)
                .thenExecuteFor(WATCH_TICKS, () -> assertFence(helper, posts, false))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /** The generator of a fence is in land that is not loaded: the fence keeps its power. */
    public static void aFenceKeepsItsPowerWhileItsGeneratorIsUnloaded(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, FAR_FENCE_REGION, 2, false);
        List<BlockPos> posts = lab.addFarFence();

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> lab.stock(8, 3))
                .thenWaitUntil(() -> assertFence(helper, posts, true))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, false)))
                .thenExecuteFor(FENCE_TICKS, () -> assertFence(helper, posts, true))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /**
     * A fence post stands between the cable of the generator and one that has no generator and goes
     * on into land that is not loaded. The generator stops: the fence goes dark on its own charge,
     * because the cable with the loose end never gave it power.
     */
    public static void aFenceBesideADeadCableWithALooseEndGoesDark(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, DEAD_CABLE_REGION, 2, false);
        List<BlockPos> posts = lab.cutRunWithFence(9);
        // The first conduit of the far part is missing.
        BlockPos middle = lab.conduitIn(1);
        BlockPos gap = middle.west(SectionPos.sectionRelative(middle.getX()));
        helper.getLevel().setBlockAndUpdate(gap, Blocks.AIR.defaultBlockState());

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> lab.stock(8, 3))
                .thenWaitUntil(() -> {
                    assertNearPartWorks(helper, lab);
                    assertFence(helper, posts, true);
                })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, false)))
                .thenExecuteFor(WATCH_TICKS, () -> assertFence(helper, posts, true))
                // Put down again, the last loaded conduit reaches into land that nobody knows.
                .thenExecute(() -> {
                    BlockState conduit = helper.getLevel().getBlockState(gap.west(2));
                    int flags = GridMemoryFixtures.NO_NEIGHBOUR_FLAGS;
                    BlockState air = Blocks.AIR.defaultBlockState();
                    helper.getLevel().setBlock(gap.west(), air, flags);
                    helper.getLevel().setBlock(gap.west(), conduit, flags);
                })
                .thenIdle(2)
                .thenExecute(() -> {
                    PowerNetworkManager manager = PowerNetworkManager.get(helper.getLevel());
                    BlockPos deadConduit = posts.getFirst().east();
                    helper.assertTrue(
                            manager.networkOf(deadConduit).holdsGridMemory()
                                    && manager.networkOf(deadConduit).hasEndpoint(posts.getFirst()),
                            "the dead cable has no loose end, or does not touch the fence: "
                                    + manager.networkOf(deadConduit));
                    lab.generatorEntity().setSwitchedOn(false);
                    lab.generatorEntity().buffer().setEnergy(0);
                })
                // Two full posts share what they have: 35 ticks each, and some to spare.
                .thenIdle(100)
                .thenExecuteFor(WATCH_TICKS, () -> assertFence(helper, posts, false))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /** Fails unless each block of each post shows {@code powered}. */
    private static void assertFence(GameTestHelper helper, List<BlockPos> posts, boolean powered) {
        for (BlockPos post : posts) {
            for (int row = 0; row < EnumConnectionType.LOW_SECURITY.getHeight(); row++) {
                helper.assertValueEqual(
                        helper.getLevel()
                                .getBlockState(post.above(row))
                                .getValue(ElectricFencePostBlock.POWERED_PROPERTY),
                        powered,
                        "power of the post at " + post.above(row));
            }
        }
    }

    // Two halves with a generator each, and the part between them.

    /**
     * The middle of a lab is away for good, and each half has a generator. After the wait each half
     * runs, with a record of its own. So on the next return each half gets its time away, also the
     * one that was left behind. With the middle they are one lab again.
     */
    public static void eachHalfWithAGeneratorGetsItsTimeAway(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, TWO_LABS_REGION, 3, true);
        BlockPos farGenerator = lab.addFarGenerator(8);
        HalvesAtWork halves = new HalvesAtWork(helper, lab, farGenerator);

        GameTestSequence sequence = halves.start();
        halves.leave(sequence);
        halves.comeBackWithNoMiddle(sequence);
        sequence.thenExecute(() -> assertVerdict(helper, lab.generator(), Verdict.WAIT))
                .thenWaitUntil(() -> {
                    halves.assertOweNothing();
                    helper.assertValueEqual(lab.record().members().size(), 2, "near members");
                    helper.assertValueEqual(
                            recordAt(helper, farGenerator).members().size(), 2, "far members");
                })
                .thenExecute(halves::noteWork);
        halves.leave(sequence);
        sequence.thenIdle(AWAY_TICKS);
        halves.comeBackWithNoMiddle(sequence);
        sequence.thenWaitUntil(halves::assertOweNothing)
                .thenExecute(halves::assertWorkedAllTheTime)
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(lab.record().members().size(), 4, "members");
                    halves.assertOweNothing();
                })
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /**
     * A lab with a generator in each half, whose middle part loads last on each return. The halves
     * wait for it, and the whole lab gets its time away, on the second return as on the first.
     */
    public static void aLabWithTwoGeneratorsSettlesWholeOnEachReturn(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, MIDDLE_LAST_REGION, 3, true);
        BlockPos farGenerator = lab.addFarGenerator(8);
        HalvesAtWork halves = new HalvesAtWork(helper, lab, farGenerator);

        GameTestSequence sequence = halves.start();
        for (int trip = 0; trip < 2; trip++) {
            sequence.thenExecute(halves::noteWork);
            halves.leave(sequence);
            sequence.thenIdle(AWAY_TICKS);
            halves.comeBackWithNoMiddle(sequence);
            sequence.thenExecuteFor(
                            WATCH_TICKS,
                            () -> {
                                assertVerdict(helper, lab.generator(), Verdict.WAIT);
                                halves.assertOneRecord();
                            })
                    .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                    .thenWaitUntil(halves::assertOweNothing)
                    .thenExecute(() -> {
                        halves.assertOneRecord();
                        halves.assertWorkedAllTheTime();
                    });
        }
        sequence.thenExecute(lab::clear).thenSucceed();
    }

    /**
     * A lab in three parts: a generator and a Processor in the first, a generator and an Incubator
     * in the last, and only conduits between them.
     */
    private static final class HalvesAtWork {
        private final GameTestHelper helper;
        private final Lab lab;
        private final BlockPos farGenerator;
        private final BlockEntity[] placed = new BlockEntity[3];
        private long since;
        private long processorTicks;
        private int eggTicks;

        HalvesAtWork(GameTestHelper helper, Lab lab, BlockPos farGenerator) {
            this.helper = helper;
            this.lab = lab;
            this.farGenerator = farGenerator;
        }

        GameTestSequence start() {
            return this.helper
                    .startSequence()
                    .thenWaitUntil(chunkWait(this.helper, this.lab::assertTicks))
                    .thenExecute(() -> {
                        this.lab.stock(8, 10);
                        IncubatorFixtures.prepare(this.helper, this.lab.incubatorEntity());
                    })
                    .thenWaitUntil(() -> {
                        assertOneRecord();
                        assertNearPartWorks(this.helper, this.lab);
                        this.helper.assertTrue(eggTicks(this.lab) >= 5, "the egg has not begun");
                    });
        }

        /**
         * Lets all parts go until none is in the memory. A chunk beside a loaded one keeps its
         * conduits there, and they would still join the halves.
         */
        void leave(GameTestSequence sequence) {
            sequence.thenExecute(
                            () -> {
                                this.placed[0] = this.lab.generatorEntity();
                                this.placed[1] = this.lab.processor();
                                this.placed[2] = this.lab.incubatorEntity();
                            })
                    .thenWaitUntil(
                            chunkWait(
                                    this.helper,
                                    () -> {
                                        for (int i = 0; i < 3; i++) {
                                            setLoaded(this.lab, i, false);
                                        }
                                    }))
                    // The server takes a chunk out of the memory only in a tick with time left, and
                    // a chunkWait leaves none.
                    .thenWaitUntil(() -> {
                        for (BlockEntity part : this.placed) {
                            this.helper.assertTrue(part.isRemoved(), "still in memory: " + part);
                        }
                    });
        }

        void comeBackWithNoMiddle(GameTestSequence sequence) {
            sequence.thenWaitUntil(
                    chunkWait(
                            this.helper,
                            () -> {
                                setLoaded(this.lab, 0, true);
                                setLoaded(this.lab, 2, true);
                            }));
        }

        void noteWork() {
            this.since = now(this.helper);
            this.processorTicks = this.lab.ticksOfWork();
            this.eggTicks = eggTicks(this.lab);
        }

        /** Fails unless both machines have each tick of work since {@link #noteWork}. */
        void assertWorkedAllTheTime() {
            assertEggWorkedSince(this.helper, this.lab, this.eggTicks, this.since);
            long owed = now(this.helper) - this.since;
            long worked = this.lab.ticksOfWork() - this.processorTicks;
            this.helper.assertTrue(
                    worked >= owed - 2 && worked <= owed + 2,
                    "the Processor worked " + worked + " ticks of " + owed);
        }

        void assertOweNothing() {
            assertOwesNothing(this.helper, this.lab);
            this.helper.assertTrue(
                    AwayLineFixtures.owesNothing(this.helper.getLevel(), this.farGenerator),
                    "the far half still owes time");
        }

        /** Fails unless all four members are in one record and none is behind. */
        void assertOneRecord() {
            LineRecord record = this.lab.record();
            this.helper.assertValueEqual(record.members().size(), 4, "members");
            for (LineRecord.Member member : record.members()) {
                this.helper.assertFalse(member.behind(), "one half is behind");
            }
        }
    }

    /** Starts a near and far lab at work, and lets the far part go until it is behind. */
    private static GameTestSequence leaveTheFarPartBehind(
            GameTestHelper helper, Lab lab, int members) {
        return leaveTheFarPartBehind(helper, lab, members, new int[1]);
    }

    /**
     * As above.
     *
     * @param egg gets the ticks that the egg had worked when the far part went
     */
    private static GameTestSequence leaveTheFarPartBehind(
            GameTestHelper helper, Lab lab, int members, int[] egg) {
        // The test keeps the Incubator: a read through the level would load its chunk again.
        IncubatorBlockEntity[] far = new IncubatorBlockEntity[1];
        return helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> {
                    lab.stock(8, 3);
                    far[0] = lab.incubatorEntity();
                    IncubatorFixtures.prepare(helper, far[0]);
                })
                .thenWaitUntil(() -> {
                    assertNearPartWorks(helper, lab);
                    helper.assertValueEqual(lab.record().members().size(), members, "members");
                    helper.assertTrue(eggTicks(lab) >= 5, "the egg has not begun");
                })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, false)))
                .thenExecute(() -> egg[0] = eggTicks(far[0]))
                .thenWaitUntil(() -> {
                    helper.assertTrue(
                            isBehind(lab.record(), lab.machine(1)), "the Incubator is not behind");
                    assertNearPartWorks(helper, lab);
                });
    }

    private static void onlyTheFarPart(Lab lab) {
        setLoaded(lab, 0, false);
        setLoaded(lab, 1, true);
    }

    private static void assertNotBehind(GameTestHelper helper, Lab lab) {
        helper.assertFalse(isBehind(lab.record(), lab.machine(1)), "it is still behind");
    }

    private static void assertNearPartWorks(GameTestHelper helper, Lab lab) {
        helper.assertTrue(
                ProcessorFixtures.progress(lab.processor()) >= 5
                        && lab.processor().didTick(now(helper)),
                "the near lab does not work");
    }

    private static void assertFarPartLives(GameTestHelper helper, Lab lab, BlockPos farGenerator) {
        LineRecord record = recordAt(helper, farGenerator);
        helper.assertValueEqual(record.fedTo(), now(helper), "the time of the last feed");
        helper.assertFalse(isBehind(record, farGenerator), "its generator is behind");
        helper.assertFalse(isBehind(record, lab.machine(1)), "the Incubator is behind");
        helper.assertTrue(
                lab.incubatorEntity().didTick(now(helper)) && lab.incubatorEntity().isActive(),
                "the Incubator does not work");
    }

    /** Fails unless the egg has each tick of work after the game time {@code since}. */
    private static void assertEggWorkedSince(
            GameTestHelper helper, Lab lab, int eggTicksThen, long since) {
        long owed = now(helper) - since;
        long worked = eggTicks(lab) - eggTicksThen;
        helper.assertTrue(
                worked >= owed - 2 && worked <= owed + 2,
                "the egg worked " + worked + " ticks of " + owed);
    }

    // A machine without its line.

    /**
     * The generator is in a chunk that is not loaded, so a Processor and a Test Machine wait. The
     * player takes the last conduit away: no cable can come back for the Processor, and it runs
     * alone from then on. The Test Machine is still on the line and waits on.
     */
    public static void aMachineTakenOffItsCableDoesNotWait(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, CUT_REGION, 2);
        BlockPos onTheLine = lab.lastConduit().west(3).south();

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> {
                    lab.stock(3, 2);
                    lab.addTestMachine(3);
                })
                .thenWaitUntil(() -> {
                    assertNearPartWorks(helper, lab);
                    helper.assertValueEqual(lab.record().members().size(), 3, "members");
                })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, false)))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertVerdict(helper, lab.machine(0), Verdict.WAIT);
                            helper.assertFalse(
                                    lab.processor().didTick(now(helper)), "it did not wait");
                        })
                .thenExecute(() ->
                        helper.getLevel()
                                .setBlockAndUpdate(
                                        lab.lastConduit(), Blocks.AIR.defaultBlockState()))
                .thenWaitUntil(() ->
                        helper.assertTrue(lab.processor().didTick(now(helper)), "it still waits"))
                // The change of the line lets its other machine do one tick.
                .thenIdle(1)
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertVerdict(helper, onTheLine, Verdict.WAIT);
                            helper.assertFalse(
                                    machineAt(helper, onTheLine).didTick(now(helper)),
                                    "the machine on the line does not wait");
                            helper.assertTrue(
                                    lab.processor().didTick(now(helper)), "it waits again");
                            helper.assertTrue(
                                    manager(helper).recordAt(lab.machine(0)) == null,
                                    "a record still knows it");
                        })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /**
     * The cable of a loaded lab goes on into land that is not loaded. The player takes one machine
     * off the cable: the lab runs on without it, and keeps its record for the time away.
     */
    public static void aLabRunsOnWhenAMachineIsTakenOffItsCable(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, BRANCH_REGION, 2, false);
        BlockPos branch = lab.addTestMachineOnBranch(9);
        BlockPos machine = branch.south();

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> lab.stock(8, 3))
                .thenWaitUntil(() -> {
                    assertNearPartWorks(helper, lab);
                    helper.assertValueEqual(lab.record().members().size(), 3, "members");
                })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, false)))
                .thenExecuteFor(
                        WATCH_TICKS, () -> assertVerdict(helper, lab.generator(), Verdict.RUN))
                .thenExecute(() ->
                        helper.getLevel().setBlockAndUpdate(branch, Blocks.AIR.defaultBlockState()))
                .thenWaitUntil(
                        () -> helper.assertValueEqual(lab.record().members().size(), 2, "members"))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertVerdict(helper, lab.generator(), Verdict.RUN);
                            assertNearPartWorks(helper, lab);
                            helper.assertValueEqual(lab.record().members().size(), 2, "members");
                            helper.assertTrue(
                                    machineAt(helper, machine).didTick(now(helper)),
                                    "the machine without its cable stands still");
                        })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /**
     * A cable of another mod feeds a Processor on a dark line, and the generator of the line is in
     * a chunk that is not loaded: it has power, so it works on and does not wait.
     */
    public static void aMachineThatAnotherCableFeedsDoesNotWait(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, OTHER_CABLE_REGION, 2);
        int[] progress = new int[1];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> {
                    lab.stock(0, 2);
                    lab.generatorEntity().setSwitchedOn(false);
                })
                .thenWaitUntil(
                        () -> helper.assertValueEqual(lab.record().members().size(), 2, "members"))
                .thenExecute(() -> {
                    ProcessorBlockEntity processor = lab.processor();
                    CompoundTag save =
                            processor.saveWithoutMetadata(helper.getLevel().registryAccess());
                    save.getCompoundOrEmpty("projectnublar").putBoolean("outside_fed", true);
                    GridMemoryFixtures.load(helper, processor, save);
                })
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    fillFromOutside(lab);
                                    setLoaded(lab, 0, false);
                                }))
                .thenExecuteAfter(
                        1, () -> progress[0] = ProcessorFixtures.progress(lab.processor()))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertVerdict(helper, lab.machine(0), Verdict.WAIT);
                            fillFromOutside(lab);
                        })
                .thenExecute(() ->
                        helper.assertTrue(
                                ProcessorFixtures.progress(lab.processor())
                                        >= progress[0] + WATCH_TICKS - 2,
                                "it waited for its line"))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    private static void fillFromOutside(Lab lab) {
        ProcessorBlockEntity processor = lab.processor();
        processor.getEnergyStorage().fill(100, false);
    }

    /** The world border passes a lab: nothing ticks there, so the lab waits as an unloaded one. */
    public static void aLabOutsideTheWorldBorderWaits(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.compact(helper, MASTER, BlockInit.CREATIVE_GENERATOR.get());

        helper.startSequence()
                .thenWaitUntil(() -> assertOwesNothing(helper, lab))
                .thenExecute(() -> {
                    assertVerdict(helper, lab.generator(), Verdict.RUN);
                    // No tick passes in here, so no other test sees the border move.
                    WorldBorder border = helper.getLevel().getWorldBorder();
                    double x = border.getCenterX();
                    double z = border.getCenterZ();
                    double size = border.getSize();
                    try {
                        border.setSize(16);
                        border.setCenter(lab.generator().getX() + 100, lab.generator().getZ());
                        assertVerdict(helper, lab.generator(), Verdict.WAIT);
                    } finally {
                        border.setSize(size);
                        border.setCenter(x, z);
                    }
                    assertVerdict(helper, lab.generator(), Verdict.RUN);
                })
                .thenSucceed();
    }

    // What the tests share.

    private static long now(GameTestHelper helper) {
        return helper.getLevel().getGameTime();
    }

    private static PowerNetworkManager manager(GameTestHelper helper) {
        return PowerNetworkManager.get(helper.getLevel());
    }

    private static MachineBlockEntity machineAt(GameTestHelper helper, BlockPos master) {
        return GridMemoryFixtures.blockEntityAt(helper, master, MachineBlockEntity.class);
    }

    private static LineRecord recordAt(GameTestHelper helper, BlockPos member) {
        LineRecord record = manager(helper).recordAt(member);
        helper.assertTrue(record != null, "no record knows " + member);
        return record;
    }

    private static void assertOwesNothing(GameTestHelper helper, Lab lab) {
        helper.assertTrue(lab.owesNothing(), "the lab still owes time");
    }

    private static boolean isBehind(LineRecord record, BlockPos member) {
        for (LineRecord.Member known : record.members()) {
            if (known.pos() == member.asLong()) {
                return known.behind();
            }
        }
        return false;
    }

    private static int eggTicks(Lab lab) {
        return eggTicks(lab.incubatorEntity());
    }

    private static int eggTicks(IncubatorBlockEntity incubator) {
        return incubator.tasks().getFirst().progressTicks();
    }

    private static int eggStall(GameTestHelper helper, Lab lab) {
        IncubatorBlockEntity incubator = lab.incubatorEntity();
        return IncubatorFixtures.count(helper, incubator, 0, "stall");
    }
}
