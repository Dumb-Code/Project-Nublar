package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.UNLOADED_CHUNKS_APART;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.fillBuffer;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.load;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeConsumer;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeGenerator;
import static net.dumbcode.projectnublar.power.rule.LineWait.SETTLE_WAIT_TICKS;

import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.SplitRun;
import net.dumbcode.projectnublar.power.LineRecord;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * GameTests of the edges of grid memory (F1.11 Task 7, review fix rounds 1 and 2): a consumer that
 * a rebuild leaves on no network goes unpowered, but one at the edge of a chunk that went away
 * keeps its flag; a full, powered consumer that loads from a save drains again; and a network whose
 * generator is away never trips (plan decision 29): after the wait of its line, its loaded side
 * shares the supply of the generator that ticks. {@link PowerTestInit} registers the bodies, and
 * {@code ModGameTestProvider} writes their test instances.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 100 for {@code
 * aconsumerleftonnonetworkgoesunpowered} (a few ticks to fill, then 2 + 37 ticks); 60 for {@code
 * afullpoweredconsumerfromasavedrainsagain} (a few ticks to fill, then 3 ticks); 1200 for {@code
 * anetworkwithanawaygeneratordoesnottrip} (the chunks load and the machines start, the away chunk
 * goes, then about 400 + 5 + 20 ticks, and the away chunk loads again); 200 for {@code
 * aconsumeratanunloadedchunkedgekeepsitsflag} (the chunks load and the consumer fills, the away
 * chunk goes, then 2 ticks, and the away chunk loads again).
 */
public final class GridMemoryEdgeGameTests {
    /** Ticks after a change by which the manager has handled it. */
    private static final int JOIN_TICKS = 2;

    /** Ticks after a change by which the network feeds as it will from then on. */
    private static final int SETTLE_TICKS = 3;

    /** Ticks in which a consumer uses its own full buffer, and two more. */
    private static final int OWN_CHARGE_TICKS =
            TestConsumerBlockEntity.CAPACITY_FE / TestConsumerBlockEntity.DRAW_FE_PER_TICK
                    + JOIN_TICKS;

    /**
     * The Test Machines of the mixed test: with all of them at their base draw, more than one
     * generator's output and less than two generators' outputs (plan decision 29, Review Focus 1).
     */
    private static final int MACHINES = 14;

    /** How long the mixed test watches the machines share the supply. */
    private static final int SHARE_WATCH_TICKS = 20;

    /** Cobblestone in each machine: 1,600 ticks of work, more than the test lasts. */
    private static final int MACHINE_COBBLESTONE = 8;

    /**
     * The region of the mixed test ({@link GridMemoryFixtures#regionChunk}); {@link
     * GridMemoryGameTests} uses regions 0 to 5.
     */
    private static final int MIXED_REGION = 6;

    /** The region of the chunk-edge test. */
    private static final int EDGE_REGION = 7;

    /** Region 8 belongs to the network tabs test. */
    private static final int LOSS_REGION = 9;

    /** Conduits in the branch north of the run, from the run to the edge consumer's neighbour. */
    private static final int BRANCH_CONDUITS = 2;

    private GridMemoryEdgeGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A consumer that ends up on no network goes unpowered (fix round 1, item 1): a generator with
     * a full buffer, a conduit, and a consumer that fills up and is powered. When the conduit
     * breaks, the rebuild leaves the consumer on no network: within 2 ticks it is not powered, and
     * 37 ticks later it has used up its own 350 FE.
     */
    public static void aConsumerLeftOnNoNetworkGoesUnpowered(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        BlockPos conduitPos = generatorPos.east();
        fillBuffer(placeGenerator(helper, generatorPos));
        helper.setBlock(conduitPos, BlockInit.POWER_CONDUIT.get());
        TestConsumerBlockEntity consumer = placeConsumer(helper, conduitPos.east());

        helper.startSequence()
                .thenWaitUntil(() -> assertFullAndPowered(helper, consumer, "the consumer"))
                .thenExecute(() -> helper.setBlock(conduitPos, Blocks.AIR))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () ->
                                helper.assertFalse(
                                        consumer.isPowered(),
                                        "the consumer on no network is powered"))
                .thenExecuteAfter(
                        OWN_CHARGE_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        consumer.energyFe(), 0, "FE in the consumer on no network"))
                .thenSucceed();
    }

    /**
     * A full, powered consumer that loads from a save drains again (fix round 1, item 2): a
     * generator with a full buffer, a conduit, and a consumer that fills up and is powered. A
     * second consumer beside the conduit loads the first one's save (a full buffer and the powered
     * flag) before its first tick, as a consumer does when its chunk loads. The network offers it
     * its draw, which its full buffer cannot take; still, 3 ticks later it has drained energy and
     * is powered.
     */
    public static void aFullPoweredConsumerFromASaveDrainsAgain(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        BlockPos conduitPos = generatorPos.east();
        fillBuffer(placeGenerator(helper, generatorPos));
        helper.setBlock(conduitPos, BlockInit.POWER_CONDUIT.get());
        TestConsumerBlockEntity first = placeConsumer(helper, conduitPos.east());
        TestConsumerBlockEntity[] loaded = new TestConsumerBlockEntity[1];

        helper.startSequence()
                .thenWaitUntil(() -> assertFullAndPowered(helper, first, "the first consumer"))
                .thenExecute(() -> {
                    CompoundTag saved =
                            first.saveWithoutMetadata(helper.getLevel().registryAccess());
                    loaded[0] = placeConsumer(helper, conduitPos.north());
                    load(helper, loaded[0], saved);
                    assertFullAndPowered(helper, loaded[0], "the consumer from the save");
                })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () ->
                                helper.assertTrue(
                                        loaded[0].drainedFe() > 0 && loaded[0].isPowered(),
                                        "the full, powered consumer from the save drained "
                                                + loaded[0].drainedFe()
                                                + " FE, powered "
                                                + loaded[0].isPowered()))
                .thenSucceed();
    }

    /**
     * A network whose generator is away never trips (plan decision 29): a run with a generator at
     * each end, both burning coal, and 14 working Test Machines south of the run's first conduits,
     * which draw more than one generator gives. The test lets the far generator's chunk go. The
     * line does not feed for 400 ticks. Then it replays them without the far generator: the
     * machines get all of the home generator's output for each tick, and it does not trip. In the
     * 20 live ticks after it the home generator is not tripped, the network is powered and not in
     * grid memory, every machine works every tick from its buffer, and the machines share the
     * output: their energy drops each tick by exactly their draw less that output.
     */
    public static void aNetworkWithAnAwayGeneratorDoesNotTrip(GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, MIXED_REGION, UNLOADED_CHUNKS_APART);
        GeneratorBlockEntity[] home = new GeneratorBlockEntity[1];
        TestMachineBlockEntity[] machines = new TestMachineBlockEntity[MACHINES];
        ShareWatch[] watch = new ShareWatch[1];
        long[] lastFeed = new long[1];
        long[] deliveredFe = new long[1];
        boolean[] fedEarly = new boolean[1];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    run.placeGenerator().setItem(0, new ItemStack(Items.COAL));
                    home[0] = run.placeHomeGenerator();
                    home[0].setItem(0, new ItemStack(Items.COAL));
                    for (int i = 0; i < MACHINES; i++) {
                        machines[i] = placeWorkingMachine(run, i);
                    }
                })
                .thenWaitUntil(() -> assertWorking(helper, machines))
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, run::assertAwayNotLoaded))
                .thenExecute(() -> {
                    lastFeed[0] = lastFeedOf(run, home[0]);
                    deliveredFe[0] = deliveredFe(machines);
                })
                .thenWaitUntil(() -> {
                    fedEarly[0] |=
                            run.level.getGameTime() - lastFeed[0] < SETTLE_WAIT_TICKS
                                    && lastFeedOf(run, home[0]) != lastFeed[0];
                    helper.assertTrue(
                            AwayLineFixtures.owesNothing(run.level, home[0].getBlockPos()),
                            "the line still waits");
                })
                .thenExecute(() -> {
                    helper.assertFalse(fedEarly[0], "the line fed before 400 ticks");
                    assertNotTripped(helper, run, home[0]);
                    helper.assertValueEqual(
                            deliveredFe(machines) - deliveredFe[0],
                            (run.level.getGameTime() - lastFeed[0])
                                    * NublarConfig.basicOutputFePerTick(),
                            "FE for the machines since the far generator's last tick");
                    for (TestMachineBlockEntity machine : machines) {
                        machine.getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
                    }
                })
                .thenWaitUntil(() -> assertWorking(helper, machines))
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            watch[0] = new ShareWatch(helper, machines);
                            watch[0].assertOverloaded(helper);
                        })
                .thenExecuteFor(
                        SHARE_WATCH_TICKS,
                        () -> {
                            assertNotTripped(helper, run, home[0]);
                            watch[0].check(helper);
                        })
                .thenExecute(() -> run.setAwayForced(true))
                .thenWaitUntil(chunkWait(helper, run::assertAllLoaded))
                .thenExecute(() -> {
                    for (int i = 0; i < MACHINES; i++) {
                        run.clearMachine(i, machines[i]);
                    }
                    run.clear(0, null);
                })
                .thenSucceed();
    }

    /** Returns the game time of the last feed of the generator's line; fails with no record. */
    private static long lastFeedOf(SplitRun run, GeneratorBlockEntity generator) {
        LineRecord record = PowerNetworkManager.get(run.level).recordAt(generator.getBlockPos());
        run.helper.assertTrue(record != null, "the line has no record");
        return record.fedTo();
    }

    /** Returns the FE that the machines hold and the FE that their work used. */
    private static long deliveredFe(TestMachineBlockEntity[] machines) {
        long sum = 0;
        for (TestMachineBlockEntity machine : machines) {
            sum +=
                    machine.storedFe()
                            + PowerFlowFixtures.work(machine)
                                    * NublarConfig.machineBaseDrawFePerTick();
        }
        return sum;
    }

    /**
     * A consumer at the edge of a chunk that went away keeps its flag (fix round 2): a run to a
     * generator with a full buffer, whose conduit at the away chunk's west edge has a branch of two
     * conduits north. A consumer west of the branch's end stands in the last loaded chunk and
     * touches only that branch. When the generator's chunk goes away and a consumer placed at the
     * run's start builds the network again, the new network cannot reach the branch, so the edge
     * consumer is on no network; still, 2 ticks later it is powered and holds its energy.
     */
    public static void aConsumerAtAnUnloadedChunkEdgeKeepsItsFlag(GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, EDGE_REGION, UNLOADED_CHUNKS_APART);
        BlockPos branchEnd =
                new BlockPos(run.away.getBlockX(0), run.runStart.getY(), run.runStart.getZ())
                        .north(BRANCH_CONDUITS);
        BlockPos edgePos = branchEnd.west();
        TestConsumerBlockEntity[] edge = new TestConsumerBlockEntity[1];
        int[] edgeFe = new int[1];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    fillBuffer(run.placeGenerator());
                    edge[0] = placeBranch(helper, branchEnd, edgePos);
                })
                .thenWaitUntil(() -> assertFullAndPowered(helper, edge[0], "the edge consumer"))
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, run::assertAwayNotLoaded))
                .thenExecute(() -> {
                    edgeFe[0] = edge[0].energyFe();
                    run.placeConsumer(0);
                })
                .thenExecuteAfter(JOIN_TICKS, () -> assertEdgeKept(helper, run, edge[0], edgeFe[0]))
                .thenExecute(() -> run.setAwayForced(true))
                .thenWaitUntil(chunkWait(helper, run::assertAllLoaded))
                .thenExecute(() -> {
                    ServerLevel level = helper.getLevel();
                    BlockState air = Blocks.AIR.defaultBlockState();
                    level.setBlockAndUpdate(edgePos, air);
                    for (int i = 0; i < BRANCH_CONDUITS; i++) {
                        level.setBlockAndUpdate(branchEnd.south(i), air);
                    }
                    run.clear(1, null);
                })
                .thenSucceed();
    }

    /**
     * A generator at each end of a run, and a consumer beside the far end's one. That generator is
     * switched off and empty when its chunk goes with the consumer. The home generator has no user
     * near it, so its line waits with no limit. When the chunk is back, only the home generator
     * offers power, and the loss at the consumer is that of the whole run. With the generator
     * beside it on again, the consumer has no loss.
     */
    public static void withTheNearGeneratorAwayTheFarGeneratorsLineCounts(GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, LOSS_REGION, UNLOADED_CHUNKS_APART);
        BlockPos consumer = run.generatorPos.north();
        GeneratorBlockEntity[] far = new GeneratorBlockEntity[1];
        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    far[0] = run.placeHomeGenerator();
                    far[0].setItem(0, new ItemStack(Items.COAL));
                    run.placeGenerator().setItem(0, new ItemStack(Items.COAL));
                    run.placeConsumer(run.runLength());
                })
                .thenWaitUntil(() -> assertBothOffering(run, consumer))
                .thenExecute(() -> {
                    run.generator().setSwitchedOn(false);
                    run.generator().getEnergyStorage().setEnergy(0);
                    run.setAwayForced(false);
                })
                .thenWaitUntil(chunkWait(helper, run::assertAwayNotLoaded))
                .thenExecuteAfter(
                        1,
                        () -> {
                            run.assertAwayNotLoaded();
                            AwayLineFixtures.assertVerdict(
                                    helper, far[0].getBlockPos(), Verdict.WAIT);
                            helper.assertTrue(
                                    far[0].lastTickGameTime() < run.level.getGameTime(),
                                    "the home generator does not wait");
                            run.setAwayForced(true);
                        })
                .thenWaitUntil(
                        chunkWait(helper, () -> assertOnlyFarOffering(run, far[0], consumer)))
                .thenExecute(() -> run.generator().setSwitchedOn(true))
                .thenWaitUntil(() -> assertBothOffering(run, consumer))
                .thenExecute(() -> {
                    run.level.setBlockAndUpdate(consumer, Blocks.AIR.defaultBlockState());
                    run.clear(0, null);
                })
                .thenSucceed();
    }

    private static void assertOnlyFarOffering(
            SplitRun run, GeneratorBlockEntity far, BlockPos consumer) {
        run.assertAllLoaded();
        run.helper.assertTrue(
                AwayLineFixtures.owesNothing(run.level, far.getBlockPos()),
                "the line still owes time");
        assertLineLoss(run, consumer, run.runLength() * 25);
    }

    private static void assertBothOffering(SplitRun run, BlockPos consumer) {
        GeneratorBlockEntity near = run.generator();
        run.helper.assertTrue(
                near.lastTickGameTime() == run.level.getGameTime() && near.burnTicksLeft() > 0,
                "the near generator has not ticked and burned yet");
        assertLineLoss(run, consumer, 0);
    }

    private static void assertLineLoss(SplitRun run, BlockPos consumer, int loss) {
        PowerNetwork network = run.assertNetwork();
        run.helper.assertTrue(
                network.isPowered()
                        && !network.holdsGridMemory()
                        && network.sourceCount() == 2
                        && network.hasEndpoint(consumer),
                "expected both sources and the consumer on a live network, got " + network);
        run.helper.assertValueEqual(network.lineLossOf(consumer), loss, "loss at " + consumer);
    }

    /**
     * Places the branch conduits from {@code branchEnd} south to the run, and the edge consumer at
     * {@code edgePos}; returns the consumer. Every chunk of the run must be loaded.
     */
    private static TestConsumerBlockEntity placeBranch(
            GameTestHelper helper, BlockPos branchEnd, BlockPos edgePos) {
        ServerLevel level = helper.getLevel();
        BlockState conduit = BlockInit.POWER_CONDUIT.get().defaultBlockState();
        for (int i = 0; i < BRANCH_CONDUITS; i++) {
            level.setBlockAndUpdate(branchEnd.south(i), conduit);
        }
        level.setBlockAndUpdate(edgePos, PowerTestInit.CONSUMER.get().defaultBlockState());
        return GridMemoryFixtures.blockEntityAt(helper, edgePos, TestConsumerBlockEntity.class);
    }

    /**
     * Fails unless the run's network, built again while its generator is away, is open, has no
     * generator and lacks the edge consumer, and the edge consumer is powered and holds {@code fe}.
     */
    private static void assertEdgeKept(
            GameTestHelper helper, SplitRun run, TestConsumerBlockEntity edge, int fe) {
        PowerNetwork rebuilt = run.assertNetwork();
        helper.assertTrue(
                rebuilt.isOpen()
                        && rebuilt.sourceCount() == 0
                        && !rebuilt.hasEndpoint(edge.getBlockPos()),
                "the network built again while its generator is away is " + rebuilt);
        helper.assertTrue(
                edge.isPowered(),
                "the consumer at the edge of the chunk that went away lost its flag");
        helper.assertValueEqual(
                edge.energyFe(), fe, "FE in the consumer at the edge of the chunk that went away");
    }

    /** Places a Test Machine south of the run's conduit {@code index}, with cobblestone to work. */
    private static TestMachineBlockEntity placeWorkingMachine(SplitRun run, int index) {
        TestMachineBlockEntity machine = run.placeMachine(index);
        machine.setItem(
                TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE, MACHINE_COBBLESTONE));
        return machine;
    }

    /** Fails unless the consumer is powered and its buffer is full. */
    private static void assertFullAndPowered(
            GameTestHelper helper, TestConsumerBlockEntity consumer, String which) {
        helper.assertTrue(
                consumer.isPowered() && consumer.energyFe() == TestConsumerBlockEntity.CAPACITY_FE,
                which + " is not full and powered: " + consumer.energyFe() + " FE");
    }

    /** Fails unless each machine works and is powered. */
    private static void assertWorking(GameTestHelper helper, TestMachineBlockEntity[] machines) {
        for (int i = 0; i < machines.length; i++) {
            helper.assertTrue(
                    machines[i].isActive() && machines[i].isPowered(),
                    "machine " + i + " does not work yet");
        }
    }

    /**
     * Fails unless the home generator is not tripped and burns, and the run's network is powered
     * and not in grid memory.
     */
    private static void assertNotTripped(
            GameTestHelper helper, SplitRun run, GeneratorBlockEntity home) {
        helper.assertFalse(home.isTripped(), "the loaded generator tripped");
        helper.assertTrue(home.burnTicksLeft() > 0, "the loaded generator does not burn");
        PowerNetwork network = run.assertNetwork();
        helper.assertTrue(
                network.isPowered() && !network.holdsGridMemory(),
                "the network with an away generator is " + network);
    }

    /**
     * Checks once per tick that every machine worked since the last check and that the machines'
     * energy dropped by exactly their summed draw less one generator's output for each tick: the
     * network gives them that output, all of it, every tick.
     */
    private static final class ShareWatch {
        private final TestMachineBlockEntity[] machines;
        private final long[] work;
        private final int drop;
        private long energy;
        private long checkedTick;

        ShareWatch(GameTestHelper helper, TestMachineBlockEntity[] machines) {
            this.machines = machines;
            this.checkedTick = helper.getTick();
            this.work = new long[machines.length];
            int draw = 0;
            for (int i = 0; i < machines.length; i++) {
                this.work[i] = PowerFlowFixtures.work(machines[i]);
                draw += machines[i].ratedDrawFePerTick();
            }
            this.drop = draw - NublarConfig.basicOutputFePerTick();
            this.energy = energyOf(machines);
        }

        /** Fails unless the machines draw more than one generator's output. */
        void assertOverloaded(GameTestHelper helper) {
            helper.assertTrue(
                    this.drop > 0,
                    "the machines draw no more than one generator's output: "
                            + (this.drop + NublarConfig.basicOutputFePerTick())
                            + " FE per tick");
        }

        /**
         * Checks the ticks since the last check, or since the watch was made; in the same tick it
         * checks nothing.
         */
        void check(GameTestHelper helper) {
            long tick = helper.getTick();
            if (tick == this.checkedTick) {
                return;
            }
            for (int i = 0; i < this.machines.length; i++) {
                long now = PowerFlowFixtures.work(this.machines[i]);
                helper.assertValueEqual(
                        now - this.work[i],
                        tick - this.checkedTick,
                        "ticks that machine " + i + " worked since the last check");
                this.work[i] = now;
            }
            long now = energyOf(this.machines);
            helper.assertValueEqual(
                    this.energy - now,
                    (long) this.drop * (tick - this.checkedTick),
                    "the FE that the machines lost in "
                            + (tick - this.checkedTick)
                            + " ticks, while the network gives them one generator's output");
            this.energy = now;
            this.checkedTick = tick;
        }

        private static long energyOf(TestMachineBlockEntity[] machines) {
            long sum = 0L;
            for (TestMachineBlockEntity machine : machines) {
                sum += machine.getEnergyStorage().getEnergy();
            }
            return sum;
        }
    }
}
