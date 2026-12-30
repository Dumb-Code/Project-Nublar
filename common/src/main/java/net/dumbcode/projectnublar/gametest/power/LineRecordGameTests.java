package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.AdvancedGeneratorFixtures.LEFT;
import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.setLoaded;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.NOT_TICKING_CHUNKS_APART;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.UNLOADED_CHUNKS_APART;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.blockEntityAt;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.isLoaded;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.gametest.FenceGameTests;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.Lab;
import net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.SplitRun;
import net.dumbcode.projectnublar.power.LineRecord;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.api.AwayMember;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.TickingBlockEntity;

/**
 * A power line remembers its generators, its lab machines and what its other users drew, and the
 * manager can say what the line may do in the tick that comes.
 *
 * <p>A line whose members change gives up its record in the next tick and makes a new one. So a
 * test that wants the old record of a changed line holds a member of it before the change: such a
 * line gets no verdict.
 */
public final class LineRecordGameTests {
    // Regions of the far west that no other test uses. GeneratorSocketGameTests has 18 and 19.
    private static final int KEPT_REGION = 45;
    private static final int MIDDLE_REGION = 46;
    private static final int LOADED_REGION = 20;
    private static final int NOT_TICKING_REGION = 21;
    private static final int BUILT_ON_REGION = 22;
    private static final int CORE_REGION = 23;
    private static final int LOOSE_CABLE_REGION = 24;
    private static final int LONG_LAB_REGION = 25;

    /**
     * The parts of a lab so long that its east end leaves the memory while a forced chunk {@link
     * GridMemoryFixtures#UNLOADED_CHUNKS_APART} chunks west of it keeps its west end there.
     */
    private static final int LONG_LAB_PARTS = 6;

    /** The generator at the west end of the row that most tests build. */
    private static final BlockPos GENERATOR = new BlockPos(2, FLOOR_Y, 2);

    private static final BlockPos RUN = GENERATOR.east();
    private static final int RUN_LENGTH = 3;

    /** The Test Machine at the east end of the row. */
    private static final BlockPos MACHINE = RUN.east(RUN_LENGTH);

    /** Conduits between the posts of a fence, those beside the posts included. */
    private static final int RUN_BETWEEN_FENCES = 7;

    /** What a fence post with power spends. */
    private static final int POST_FE_PER_TICK = 10;

    /** Ticks for a placed or broken block to change its line. */
    private static final int JOIN_TICKS = 2;

    private static final int WATCH_TICKS = 20;
    private static final long TICKS_BACK = 100;

    /** Above the roof of the Nether. */
    private static final int NETHER_Y = 180;

    private LineRecordGameTests() {
        throw new AssertionError("No instances");
    }

    // What the tests share.

    private static PowerNetworkManager manager(GameTestHelper helper) {
        return PowerNetworkManager.get(helper.getLevel());
    }

    /** Places a Basic Generator, three conduits and a Test Machine in a row. */
    private static GeneratorBlockEntity placeRow(GameTestHelper helper) {
        GeneratorBlockEntity generator = PowerFlowFixtures.placeGenerator(helper, GENERATOR);
        PowerNetworkGameTests.placeRun(helper, RUN, RUN_LENGTH);
        PowerNetworkGameTests.placeAssembledTestMachine(helper, MACHINE);
        return generator;
    }

    /** Returns the record that knows the member at the absolute position {@code member}. */
    private static LineRecord recordAt(GameTestHelper helper, BlockPos member) {
        LineRecord record = manager(helper).recordAt(member);
        if (record == null) {
            throw helper.assertionException(Component.literal("no record knows " + member));
        }
        return record;
    }

    private static void assertMembers(GameTestHelper helper, BlockPos member, int count) {
        LineRecord record = recordAt(helper, member);
        helper.assertValueEqual(record.members().size(), count, "members in " + record);
    }

    private static void assertVerdict(
            GameTestHelper helper, BlockPos member, Verdict expected, String when) {
        helper.assertValueEqual(manager(helper).verdictAt(member), expected, "the verdict " + when);
    }

    private static LineRecord.Member generatorAt(BlockPos pos) {
        return new LineRecord.Member(pos.asLong(), true, false);
    }

    private static LineRecord.Member machineAt(BlockPos pos) {
        return new LineRecord.Member(pos.asLong(), false, false);
    }

    private static PowerNetwork networkAt(GameTestHelper helper, BlockPos conductor) {
        PowerNetwork network = manager(helper).networkOf(conductor);
        if (network == null) {
            throw helper.assertionException(Component.literal("no network at " + conductor));
        }
        return network;
    }

    // The record.

    /**
     * A generator, a conduit, a Processor and a consumer: the record has the two members and
     * remembers the draw of the consumer. A machine on a conduit with no generator has no record.
     */
    public static void aLineWithAGeneratorGetsARecord(GameTestHelper helper) {
        BlockPos master = new BlockPos(8, FLOOR_Y, 8);
        BlockPos conduit = master.east();
        BlockPos generator = conduit.east();
        BlockPos consumer = conduit.north();
        ProcessorFixtures.place(helper, master);
        helper.setBlock(conduit, BlockInit.POWER_CONDUIT.get());
        PowerFlowFixtures.placeGenerator(helper, generator);
        PowerFlowFixtures.placeConsumer(helper, consumer);

        BlockPos darkConduit = new BlockPos(2, FLOOR_Y, 2);
        helper.setBlock(darkConduit, BlockInit.POWER_CONDUIT.get());
        PowerNetworkGameTests.placeAssembledTestMachine(helper, darkConduit.east());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            LineRecord record = recordAt(helper, helper.absolutePos(master));
                            helper.assertValueEqual(
                                    record.members(),
                                    List.of(
                                            generatorAt(helper.absolutePos(generator)),
                                            machineAt(helper.absolutePos(master))),
                                    "members");
                            helper.assertValueEqual(record.networks().size(), 1, "networks");
                            BlockPos user = helper.absolutePos(consumer);
                            int loss =
                                    networkAt(helper, helper.absolutePos(conduit)).lineLossOf(user);
                            helper.assertValueEqual(
                                    record.restLoads(),
                                    List.of(
                                            new LineRecord.RestLoad(
                                                    user.asLong(),
                                                    TestConsumerBlockEntity.DRAW_FE_PER_TICK,
                                                    loss,
                                                    false)),
                                    "remembered loads");
                            helper.assertTrue(
                                    manager(helper).recordAt(helper.absolutePos(darkConduit.east()))
                                            == null,
                                    "a line with no generator has a record");
                        })
                .thenSucceed();
    }

    /**
     * Both posts of one fence stand at the cable. A second fence has one post there and one at the
     * end of its wires. The record counts each of the four posts once. The far one is broken, which
     * no block at the cable notices: the record soon counts three.
     */
    public static void aRecordCountsEachPostOfAFenceOnce(GameTestHelper helper) {
        PowerFlowFixtures.placeGenerator(helper, GENERATOR);
        PowerNetworkGameTests.placeRun(helper, RUN, RUN_BETWEEN_FENCES);
        BlockPos farPost = RUN.east(3).south(7);
        FenceGameTests.placeFence(
                helper,
                helper.absolutePos(RUN.north()),
                helper.absolutePos(RUN.east(RUN_BETWEEN_FENCES - 1).north()));
        FenceGameTests.placeFence(
                helper, helper.absolutePos(farPost.north(6)), helper.absolutePos(farPost));

        helper.startSequence()
                .thenExecuteAfter(JOIN_TICKS, () -> assertPostsInRecord(helper, 4))
                .thenExecute(() -> helper.destroyBlock(farPost))
                .thenExecuteAfter(
                        PowerNetworkManager.HEARTBEAT_TICKS + 1,
                        () -> assertPostsInRecord(helper, 3))
                .thenSucceed();
    }

    /**
     * One post of a fence of 33 stands at the cable. It shares at most 300 FE per tick, which pays
     * for 30 posts, so the record counts no more than these and itself.
     */
    public static void aLongFenceCountsTheThirtyPostsThatItsCablePostCanPay(GameTestHelper helper) {
        PowerFlowFixtures.placeGenerator(helper, GENERATOR);
        PowerNetworkGameTests.placeRun(helper, RUN, 1);
        placeFenceOf33(helper);

        helper.startSequence()
                .thenExecuteAfter(
                        PowerNetworkManager.HEARTBEAT_TICKS + JOIN_TICKS,
                        () -> assertPostsInRecord(helper, 31))
                .thenSucceed();
    }

    /**
     * The first two posts of the same fence stand at one cable. The one that is read first counts
     * 31 posts, the other one among them. That one still pays for the two posts behind these.
     */
    public static void twoPostsAtTheCableCountAllPostsOfALongFence(GameTestHelper helper) {
        PowerFlowFixtures.placeGenerator(helper, GENERATOR);
        for (int i = 1; i <= 4; i++) {
            helper.setBlock(GENERATOR.south(i), BlockInit.POWER_CONDUIT.get());
        }
        placeFenceOf33(helper);

        helper.startSequence()
                .thenExecuteAfter(
                        PowerNetworkManager.HEARTBEAT_TICKS + JOIN_TICKS,
                        () -> assertPostsInRecord(helper, 33))
                .thenSucceed();
    }

    /** Places one line of 33 posts, from the south side of the run on in rows to and fro. */
    private static void placeFenceOf33(GameTestHelper helper) {
        List<BlockPos> posts = new ArrayList<>(List.of(RUN.south(), RUN.south(4)));
        for (int i = 0; i < 31; i++) {
            int row = i / 10;
            int step = row % 2 == 0 ? i % 10 : 9 - i % 10;
            posts.add(RUN.south(7 + 3 * row).east(2 * step));
        }
        for (int i = 1; i < posts.size(); i++) {
            FenceGameTests.placeFence(
                    helper, helper.absolutePos(posts.get(i - 1)), helper.absolutePos(posts.get(i)));
        }
    }

    /** Fails unless the fences in the record of the generator draw as {@code posts} posts do. */
    private static void assertPostsInRecord(GameTestHelper helper, int posts) {
        int draw = 0;
        for (LineRecord.RestLoad load :
                recordAt(helper, helper.absolutePos(GENERATOR)).restLoads()) {
            draw += load.surplus() ? load.drawFePerTick() : 0;
        }
        helper.assertValueEqual(draw, posts * POST_FE_PER_TICK, "FE per tick of the fences");
    }

    /**
     * The chunk of the Processor and the consumer goes. A second consumer stands at the generator,
     * so the line runs on without them after 20 seconds and makes its record again: it still knows
     * the Processor, as one that it left behind, and what the far consumer drew.
     */
    public static void theRecordKeepsAMemberWhoseChunkIsNotLoaded(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, KEPT_REGION, 2);
        BlockPos nearConsumer = lab.generator().north();
        LineRecord[] before = new LineRecord[1];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() ->
                        helper.getLevel()
                                .setBlockAndUpdate(
                                        nearConsumer,
                                        PowerTestInit.CONSUMER.get().defaultBlockState()))
                .thenWaitUntil(() -> {
                    assertMembers(helper, lab.generator(), 2);
                    helper.assertValueEqual(
                            lab.record().restLoads().size(), 2, "remembered loads at first");
                })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, false)))
                .thenExecute(() -> before[0] = lab.record())
                .thenWaitUntil(() ->
                        helper.assertTrue(lab.record() != before[0], "the record is the old one"))
                .thenExecute(() -> {
                    lab.assertNotLoaded(1);
                    LineRecord record = lab.record();
                    helper.assertValueEqual(
                            record.members(),
                            List.of(
                                    generatorAt(lab.generator()),
                                    new LineRecord.Member(lab.machine(0).asLong(), false, true)),
                            "members");
                    helper.assertValueEqual(record.restLoads().size(), 2, "remembered loads");
                    LineRecord.RestLoad load = loadAt(helper, record, lab.consumer());
                    helper.assertValueEqual(
                            load,
                            loadAt(helper, before[0], lab.consumer()),
                            "the load of the far consumer");
                    helper.assertValueEqual(
                            load.drawFePerTick(),
                            TestConsumerBlockEntity.DRAW_FE_PER_TICK,
                            "its draw");
                })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenExecute(() -> {
                    helper.getLevel().removeBlock(nearConsumer, false);
                    lab.clear();
                })
                .thenSucceed();
    }

    /** Returns what the record remembers of the user at the absolute place {@code user}. */
    private static LineRecord.RestLoad loadAt(
            GameTestHelper helper, LineRecord record, BlockPos user) {
        for (LineRecord.RestLoad load : record.restLoads()) {
            if (load.pos() == user.asLong()) {
                return load;
            }
        }
        throw helper.assertionException(Component.literal("no load at " + user + ": " + record));
    }

    /** A Test Machine between two generators that touch nothing else: one line of two networks. */
    public static void aMachineOnTwoLinesGivesOneRecordWithTwoNetworks(GameTestHelper helper) {
        BlockPos machine = new BlockPos(4, FLOOR_Y, 4);
        BlockPos east = helper.absolutePos(machine.east());
        BlockPos west = helper.absolutePos(machine.west());
        PowerNetworkGameTests.placeAssembledTestMachine(helper, machine);
        PowerFlowFixtures.placeGenerator(helper, machine.east());
        PowerFlowFixtures.placeGenerator(helper, machine.west());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            LineRecord record = recordAt(helper, helper.absolutePos(machine));
                            helper.assertTrue(
                                    recordAt(helper, east) == record
                                            && recordAt(helper, west) == record,
                                    "the generators have records of their own");
                            helper.assertValueEqual(record.members().size(), 3, "members");
                            helper.assertValueEqual(record.networks().size(), 2, "networks");
                            for (LineRecord.Network network : record.networks()) {
                                helper.assertValueEqual(
                                        network.generators().size(), 1, "generators of a network");
                            }
                            assertVerdict(helper, east, Verdict.RUN, "of the line");
                        })
                .thenSucceed();
    }

    /** The records go through the save, with the time of the last feed: that of this tick. */
    public static void theManagerSavesItsRecords(GameTestHelper helper) {
        placeRow(helper);
        PowerFlowFixtures.placeConsumer(helper, RUN.north());
        BlockPos generator = helper.absolutePos(GENERATOR);

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            PowerNetworkManager manager = manager(helper);
                            helper.assertTrue(manager.isDirty(), "the manager has nothing to save");
                            Tag saved =
                                    PowerNetworkManager.CODEC
                                            .encodeStart(NbtOps.INSTANCE, manager)
                                            .getOrThrow();
                            PowerNetworkManager loaded =
                                    PowerNetworkManager.CODEC
                                            .parse(NbtOps.INSTANCE, saved)
                                            .getOrThrow();
                            helper.assertFalse(loaded.isDirty(), "a loaded manager wants a save");

                            LineRecord before = recordAt(helper, generator);
                            LineRecord after = loaded.recordAt(generator);
                            helper.assertTrue(after != null, "the record is not in the save");
                            helper.assertValueEqual(before.members().size(), 2, "members");
                            helper.assertValueEqual(before.restLoads().size(), 1, "loads");
                            helper.assertValueEqual(after.members(), before.members(), "members");
                            helper.assertValueEqual(
                                    after.networks(), before.networks(), "networks");
                            helper.assertValueEqual(
                                    after.fedTo(),
                                    helper.getLevel().getGameTime(),
                                    "the time of the last feed");
                        })
                .thenSucceed();
    }

    /** An Advanced Generator with a part missing stands beside the conduit of a running line. */
    public static void anUnfinishedGeneratorIsInNoRecord(GameTestHelper helper) {
        AdvancedGeneratorFixtures unfinished = AdvancedGeneratorFixtures.unfinished(helper);
        helper.setBlock(LEFT, BlockInit.POWER_CONDUIT.get());
        PowerFlowFixtures.placeGenerator(helper, LEFT.west());
        BlockPos basic = helper.absolutePos(LEFT.west());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    recordAt(helper, basic).members(),
                                    List.of(generatorAt(basic)),
                                    "members");
                            helper.assertTrue(
                                    manager(helper).recordAt(unfinished.core().getBlockPos())
                                            == null,
                                    "the unfinished generator has a record");
                            assertVerdict(helper, basic, Verdict.RUN, "of the line");
                        })
                .thenSucceed();
    }

    // The verdict of a whole line, and of one with a part away.

    /** A loaded lab runs in every tick. With its clocks 100 ticks back it owes that time. */
    public static void aLoadedLineGetsTheVerdictRun(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.home(helper, LOADED_REGION);

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenWaitUntil(() -> {
                    assertMembers(helper, lab.generator(), 2);
                    helper.assertTrue(lab.owesNothing(), "the lab has not ticked yet");
                })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            lab.assertTicks();
                            helper.assertTrue(lab.owesNothing(), "the lab owes time");
                            assertVerdict(helper, lab.generator(), Verdict.RUN, "of a loaded lab");
                            assertVerdict(helper, lab.machine(0), Verdict.RUN, "of its machine");
                        })
                .thenExecute(() -> {
                    lab.setBack(TICKS_BACK);
                    helper.assertFalse(lab.owesNothing(), "the lab owes nothing");
                    assertVerdict(helper, lab.generator(), Verdict.SETTLE, "of a lab set back");
                    lab.clear();
                })
                .thenSucceed();
    }

    /** The chunk of the machine is loaded and does not tick, so the machine is away. */
    public static void aMachineWhoseChunkDoesNotTickCountsAsAway(GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, NOT_TICKING_REGION, NOT_TICKING_CHUNKS_APART);
        int lastConduit = run.runLength() - 1;
        GeneratorBlockEntity[] generator = new GeneratorBlockEntity[1];
        TestMachineBlockEntity[] machine = new TestMachineBlockEntity[1];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    generator[0] = run.placeHomeGenerator();
                    machine[0] = run.placeMachine(lastConduit);
                })
                .thenWaitUntil(() -> {
                    assertMembers(helper, generator[0].getBlockPos(), 2);
                    assertVerdict(helper, generator[0].getBlockPos(), Verdict.RUN, "at first");
                })
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, () -> assertLoadedWithNoTick(helper, run.away)))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertLoadedWithNoTick(helper, run.away);
                            assertVerdict(
                                    helper,
                                    generator[0].getBlockPos(),
                                    Verdict.WAIT,
                                    "with a machine that does not tick");
                        })
                .thenExecute(() -> {
                    run.clearMachine(lastConduit, machine[0]);
                    run.clear(0, null);
                })
                .thenSucceed();
    }

    private static void assertLoadedWithNoTick(GameTestHelper helper, ChunkPos chunk) {
        ServerLevel level = helper.getLevel();
        helper.assertTrue(isLoaded(level, chunk), "the chunk " + chunk + " is not loaded");
        helper.assertFalse(
                level.isPositionTickingWithEntitiesLoaded(chunk.pack()),
                "the chunk " + chunk + " ticks");
    }

    /**
     * A generator, conduits and a Processor in three parts. All leave memory; then the outer parts
     * load and the middle one does not. The two ends are on networks of their own, but the part
     * between them can still load: the line waits. With the middle it runs.
     */
    public static void theMiddleChunkLoadsLastAndTheLineWaits(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, MIDDLE_REGION, 3);
        BlockEntity[] placed = new BlockEntity[3];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenWaitUntil(() -> assertMembers(helper, lab.generator(), 2))
                .thenExecute(() -> {
                    placed[0] = lab.generatorEntity();
                    placed[1] = helper.getLevel().getBlockEntity(lab.conduitIn(1));
                    placed[2] = lab.processor();
                })
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    for (int i = 0; i < placed.length; i++) {
                                        setLoaded(lab, i, false);
                                    }
                                }))
                // The server takes a chunk out of the memory only in a tick with time left, and a
                // chunkWait leaves none.
                .thenWaitUntil(() -> {
                    for (BlockEntity part : placed) {
                        helper.assertTrue(part.isRemoved(), "still in memory: " + part);
                    }
                })
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    setLoaded(lab, 0, true);
                                    setLoaded(lab, 2, true);
                                }))
                .thenWaitUntil(() -> assertTwoOpenEnds(helper, lab))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertTwoOpenEnds(helper, lab);
                            assertMembers(helper, lab.generator(), 2);
                            assertVerdict(
                                    helper, lab.generator(), Verdict.WAIT, "with no middle part");
                        })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenWaitUntil(() ->
                        assertVerdict(helper, lab.generator(), Verdict.RUN, "with the middle part"))
                .thenExecute(() -> {
                    assertMembers(helper, lab.generator(), 2);
                    lab.clear();
                })
                .thenSucceed();
    }

    /**
     * A Test Machine between a generator that runs and a loose conduit run that ends at a chunk
     * that is not loaded. The loose network keeps its last state, but the line runs: it has a
     * record that follows each feed and takes in a new machine, and the record keeps the load that
     * stands on the loose run.
     */
    public static void aLooseCableIntoAnUnloadedChunkStopsNoRecord(GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, LOOSE_CABLE_REGION, UNLOADED_CHUNKS_APART);
        int conduits = run.away.getMinBlockX() - run.runStart.getX();
        BlockPos machine = run.runStart.south();
        BlockPos generator = machine.south();
        BlockPos secondMachine = run.runStart.east(2).south();
        TestMachineBlockEntity[] machines = new TestMachineBlockEntity[2];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, run::assertAwayNotLoaded))
                .thenExecute(() -> {
                    run.placeConduits(0, conduits);
                    run.placeConsumer(1);
                    machines[0] = run.placeMachine(0);
                    run.level.setBlockAndUpdate(
                            generator, BlockInit.BASIC_GENERATOR.get().defaultBlockState());
                })
                .thenWaitUntil(() -> assertMembers(helper, generator, 2))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            PowerNetwork loose = networkAt(helper, run.runStart);
                            helper.assertTrue(
                                    loose.isOpen() && loose.holdsGridMemory(),
                                    "not in grid memory: " + loose);
                            assertLooseRunIsRecorded(helper, generator);
                        })
                .thenExecute(() -> machines[1] = run.placeMachine(2))
                .thenWaitUntil(() -> assertMembers(helper, generator, 3))
                .thenExecute(() -> {
                    helper.assertTrue(
                            recordAt(helper, secondMachine) == recordAt(helper, generator),
                            "the new machine has a record of its own");
                    assertLooseRunIsRecorded(helper, generator);
                    run.clearMachine(2, machines[1]);
                    run.level.setBlockAndUpdate(generator, Blocks.AIR.defaultBlockState());
                    run.setAwayForced(true);
                })
                .thenWaitUntil(chunkWait(helper, run::assertAllLoaded))
                .thenExecute(() -> run.clear(2, machines[0]))
                .thenSucceed();
    }

    private static void assertLooseRunIsRecorded(GameTestHelper helper, BlockPos generator) {
        LineRecord record = recordAt(helper, generator);
        helper.assertValueEqual(
                record.fedTo(), helper.getLevel().getGameTime(), "the time of the last feed");
        helper.assertValueEqual(record.networks().size(), 2, "networks");
        helper.assertValueEqual(record.restLoads().size(), 1, "remembered loads");
        assertVerdict(helper, generator, Verdict.RUN, "beside a loose cable");
    }

    /**
     * Both ends of a long lab go, but only the far one leaves the memory. The near end comes back
     * with the same blocks, and no hook tells the manager: it is on a network again, the record
     * still knows both ends, and the line waits for the far one.
     */
    public static void aNearEndThatNeverLeftTheMemoryIsOnANetworkAgain(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, LONG_LAB_REGION, LONG_LAB_PARTS);
        ServerLevel level = helper.getLevel();
        ChunkPos keeper =
                new ChunkPos(
                        SectionPos.blockToSectionCoord(lab.generator().getX())
                                - UNLOADED_CHUNKS_APART,
                        SectionPos.blockToSectionCoord(lab.generator().getZ()));
        BlockEntity[] ends = new BlockEntity[2];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenWaitUntil(() -> assertMembers(helper, lab.generator(), 2))
                .thenExecute(() -> {
                    ends[0] = lab.generatorEntity();
                    ends[1] = lab.processor();
                    level.setChunkForced(keeper.x(), keeper.z(), true);
                })
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    for (int i = 0; i < LONG_LAB_PARTS; i++) {
                                        setLoaded(lab, i, false);
                                    }
                                    helper.assertTrue(
                                            ends[1].isRemoved(), "the far end is in memory");
                                    helper.assertTrue(
                                            manager(helper).networkOf(lab.generator()) == null,
                                            "the near end still has its old network");
                                }))
                .thenExecute(() -> {
                    helper.assertFalse(ends[0].isRemoved(), "the near end left the memory");
                    assertMembers(helper, lab.generator(), 2);
                })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertTrue(
                                    lab.generatorEntity() == ends[0],
                                    "the near end was loaded from its save");
                            helper.assertTrue(
                                    networkAt(helper, lab.generator()).isOpen(),
                                    "no open end toward the far end");
                            assertMembers(helper, lab.generator(), 2);
                            assertVerdict(
                                    helper, lab.generator(), Verdict.WAIT, "with the far end away");
                        })
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    for (int i = 1; i < LONG_LAB_PARTS; i++) {
                                        setLoaded(lab, i, true);
                                    }
                                }))
                .thenWaitUntil(
                        () -> assertVerdict(helper, lab.generator(), Verdict.RUN, "with both ends"))
                .thenExecute(() -> {
                    assertMembers(helper, lab.generator(), 2);
                    level.setChunkForced(keeper.x(), keeper.z(), false);
                    lab.clear();
                })
                .thenSucceed();
    }

    /** Fails unless the outer parts tick, the middle is not loaded, and each end knows a gap. */
    private static void assertTwoOpenEnds(GameTestHelper helper, Lab lab) {
        lab.assertNotLoaded(1);
        PowerNetwork west = networkAt(helper, lab.generator());
        PowerNetwork east = networkAt(helper, lab.lastConduit());
        helper.assertTrue(west != east, "the ends are on one network: " + west);
        helper.assertTrue(west.isOpen(), "no open end in the west: " + west);
        helper.assertTrue(east.isOpen(), "no open end in the east: " + east);
    }

    /**
     * An Advanced Generator stands across a chunk border, and the chunk of half of its cells goes:
     * its network has an open end there. The core does not tick then, so the line waits.
     */
    public static void aCoreWithACellInAChunkThatIsNotLoadedGivesAnOpenEnd(GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, CORE_REGION, UNLOADED_CHUNKS_APART);
        BlockPos start = run.runStart;
        // The last block before the away chunk. The west socket is north of the core, in the row
        // of the conduits.
        BlockPos core = new BlockPos(run.away.getMinBlockX() - 1, start.getY(), start.getZ() + 1);
        BlockPos stub = start.west();
        TestMachineBlockEntity[] machine = new TestMachineBlockEntity[1];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeConduits(0, core.getX() - start.getX());
                    run.level.setBlockAndUpdate(
                            stub, BlockInit.POWER_CONDUIT.get().defaultBlockState());
                    machine[0] = run.placeMachine();
                    AdvancedGeneratorFixtures.placeInRun(helper, core);
                })
                .thenWaitUntil(() -> {
                    assertMembers(helper, core, 2);
                    assertVerdict(helper, core, Verdict.RUN, "of the whole generator");
                })
                .thenExecute(() -> {
                    helper.assertFalse(
                            networkAt(helper, core).isOpen(), "an open end with all cells loaded");
                    run.setAwayForced(false);
                })
                .thenWaitUntil(chunkWait(helper, run::assertAwayNotLoaded))
                // A lost conductor makes the network look at every cell again.
                .thenExecute(() -> run.level.removeBlock(stub, false))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            run.assertAwayNotLoaded();
                            blockEntityAt(helper, core, AdvancedGeneratorBlockEntity.class);
                            helper.assertTrue(
                                    networkAt(helper, core).isOpen(),
                                    "no open end at the missing cells");
                            assertVerdict(helper, core, Verdict.WAIT, "with cells away");
                            assertVerdict(
                                    helper,
                                    machine[0].getBlockPos(),
                                    Verdict.WAIT,
                                    "of the machine");
                        })
                .thenExecute(() -> run.setAwayForced(true))
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.level.removeBlock(core, false);
                    run.clear(0, machine[0]);
                })
                .thenSucceed();
    }

    // A line that is not the recorded one.

    /** All of the line is loaded and a conduit breaks: no part can still come. */
    public static void aSplitLineGetsTheVerdictDrop(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeRow(helper);
        BlockPos pos = generator.getBlockPos();

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertMembers(helper, pos, 2);
                            assertVerdict(helper, pos, Verdict.RUN, "of the whole line");
                            generator.setHeldForTests(true);
                            helper.setBlock(RUN.east(), Blocks.AIR);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertVerdict(helper, pos, Verdict.DROP, "of a split line");
                            assertVerdict(
                                    helper,
                                    helper.absolutePos(MACHINE),
                                    Verdict.DROP,
                                    "of the part with no generator");
                        })
                .thenSucceed();
    }

    /** A conduit joins two lines that each have a record. Neither record knows the other half. */
    public static void twoJoinedLinesGetTheVerdictDrop(GameTestHelper helper) {
        BlockPos gap = GENERATOR.east(2);
        GeneratorBlockEntity west = PowerFlowFixtures.placeGenerator(helper, GENERATOR);
        GeneratorBlockEntity east = PowerFlowFixtures.placeGenerator(helper, gap.east(2));
        helper.setBlock(gap.west(), BlockInit.POWER_CONDUIT.get());
        helper.setBlock(gap.east(), BlockInit.POWER_CONDUIT.get());
        PowerNetworkGameTests.placeAssembledTestMachine(helper, gap.west().south());
        PowerNetworkGameTests.placeAssembledTestMachine(helper, gap.east().south());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            for (GeneratorBlockEntity generator : List.of(west, east)) {
                                assertMembers(helper, generator.getBlockPos(), 2);
                                assertVerdict(
                                        helper,
                                        generator.getBlockPos(),
                                        Verdict.RUN,
                                        "of a line alone");
                                generator.setHeldForTests(true);
                            }
                            helper.setBlock(gap, BlockInit.POWER_CONDUIT.get());
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertTrue(
                                    networkAt(helper, west.getBlockPos())
                                            == networkAt(helper, east.getBlockPos()),
                                    "the lines did not join");
                            assertVerdict(
                                    helper, west.getBlockPos(), Verdict.DROP, "of the west line");
                            assertVerdict(
                                    helper, east.getBlockPos(), Verdict.DROP, "of the east line");
                        })
                .thenSucceed();
    }

    /** The machine of a line breaks: at once, and after the networks took the change. */
    public static void aRecordWithAMemberThatIsGoneGetsTheVerdictDrop(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeRow(helper);
        BlockPos pos = generator.getBlockPos();

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertMembers(helper, pos, 2);
                            generator.setHeldForTests(true);
                            helper.setBlock(MACHINE, Blocks.AIR);
                            assertVerdict(helper, pos, Verdict.DROP, "at the break");
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> assertVerdict(helper, pos, Verdict.DROP, "after the break"))
                .thenSucceed();
    }

    /** The generator's chunk is away when the player places a second machine on the line. */
    public static void aLineThatWasBuiltOnGetsTheVerdictDrop(GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, BUILT_ON_REGION, UNLOADED_CHUNKS_APART);
        int secondPlace = 4;
        TestMachineBlockEntity[] machines = new TestMachineBlockEntity[2];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    run.placeGenerator();
                    machines[0] = run.placeMachine();
                })
                .thenWaitUntil(() -> assertMembers(helper, run.generatorPos, 2))
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, run::assertAwayNotLoaded))
                .thenExecute(() -> {
                    assertVerdict(
                            helper, machines[0].getBlockPos(), Verdict.WAIT, "before the change");
                    machines[0].setHeldForTests(true);
                    machines[1] = run.placeMachine(secondPlace);
                })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            run.assertAwayNotLoaded();
                            assertVerdict(
                                    helper,
                                    machines[0].getBlockPos(),
                                    Verdict.DROP,
                                    "with a new machine");
                        })
                .thenExecute(() -> run.setAwayForced(true))
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.clearMachine(secondPlace, machines[1]);
                    run.clear(0, machines[0]);
                })
                .thenSucceed();
    }

    /** An Advanced Generator beside the conduit of a line gets its last part. */
    public static void aGeneratorThatGetsItsLastPartGivesTheVerdictDrop(GameTestHelper helper) {
        AdvancedGeneratorFixtures unfinished = AdvancedGeneratorFixtures.unfinished(helper);
        helper.setBlock(LEFT, BlockInit.POWER_CONDUIT.get());
        GeneratorBlockEntity basic = PowerFlowFixtures.placeGenerator(helper, LEFT.west());
        BlockPos pos = basic.getBlockPos();
        BlockPos core = unfinished.core().getBlockPos();

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertMembers(helper, pos, 1);
                            basic.setHeldForTests(true);
                            unfinished.core().setHeldForTests(true);
                            unfinished.finishAssembly();
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertTrue(
                                    networkAt(helper, core) == networkAt(helper, pos),
                                    "the finished generator is not on the line");
                            assertMembers(helper, pos, 1);
                            assertVerdict(helper, pos, Verdict.DROP, "with a new generator");
                        })
                .thenSucceed();
    }

    // Time.

    /**
     * A generator owes 100 ticks. Another one is placed where it stood: it has done no tick, so it
     * owes nothing, although the line was last fed 100 ticks ago.
     */
    public static void aNewBlockAtAnOldMembersPlaceOwesNothing(GameTestHelper helper) {
        GeneratorBlockEntity generator = PowerFlowFixtures.placeGenerator(helper, GENERATOR);
        BlockPos pos = generator.getBlockPos();

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertMembers(helper, pos, 1);
                            manager(helper).setBackForTests(pos, TICKS_BACK);
                            assertVerdict(helper, pos, Verdict.SETTLE, "of the old generator");

                            helper.setBlock(GENERATOR, Blocks.AIR);
                            GeneratorBlockEntity placed =
                                    PowerFlowFixtures.placeGenerator(helper, GENERATOR);
                            helper.assertTrue(placed != generator, "it is the old generator");
                            helper.assertValueEqual(
                                    placed.awayClock(), AwayMember.NO_CLOCK, "the new clock");
                            assertVerdict(helper, pos, Verdict.RUN, "of the new generator");
                        })
                .thenSucceed();
    }

    /**
     * The game time that the manager expects before a level ticks is the one that the block
     * entities of the level then see: in the Overworld, which moves the time, and in the Nether,
     * which ticks after it.
     */
    public static void theTickThatComesIsRightInEveryDimension(GameTestHelper helper) {
        ServerLevel overworld = helper.getLevel();
        ServerLevel nether = overworld.getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether != null, "the server has no Nether");
        ChunkPos chunk = ChunkPos.containing(helper.absolutePos(GENERATOR));
        BlockPos far = chunk.getBlockAt(8, NETHER_Y, 8);
        nether.setChunkForced(chunk.x(), chunk.z(), true);
        nether.setBlockAndUpdate(far, BlockInit.BASIC_GENERATOR.get().defaultBlockState());
        GeneratorBlockEntity farGenerator = (GeneratorBlockEntity) nether.getBlockEntity(far);
        GeneratorBlockEntity generator = PowerFlowFixtures.placeGenerator(helper, GENERATOR);
        long[] coming = new long[2];

        helper.startSequence()
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () ->
                                        helper.assertValueEqual(
                                                farGenerator.lastTickGameTime(),
                                                nether.getGameTime(),
                                                "the last tick in the Nether")))
                .thenExecute(() -> {
                    coming[0] = PowerNetworkManager.get(overworld).comingTick(overworld);
                    // The Overworld ticks before the Nether, so this runs between the two.
                    overworld.addBlockEntityTicker(
                            new OneTick(
                                    generator.getBlockPos(),
                                    () -> {
                                        coming[1] =
                                                PowerNetworkManager.get(nether).comingTick(nether);
                                    }));
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    generator.lastTickGameTime(), coming[0], "in the Overworld");
                            helper.assertValueEqual(
                                    farGenerator.lastTickGameTime(), coming[1], "in the Nether");
                            nether.removeBlock(far, false);
                            nether.setChunkForced(chunk.x(), chunk.z(), false);
                        })
                .thenSucceed();
    }

    /** Runs an action once among the block entity ticks of a level. */
    private static final class OneTick implements TickingBlockEntity {
        private final BlockPos pos;
        private final Runnable action;
        private boolean done;

        private OneTick(BlockPos pos, Runnable action) {
            this.pos = pos;
            this.action = action;
        }

        @Override
        public void tick() {
            if (!this.done) {
                this.done = true;
                this.action.run();
            }
        }

        @Override
        public boolean isRemoved() {
            return this.done;
        }

        @Override
        public BlockPos getPos() {
            return this.pos;
        }

        @Override
        public String getType() {
            return "projectnublar:gametest_one_tick";
        }
    }
}
