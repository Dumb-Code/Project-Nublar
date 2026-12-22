package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.networkAt;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeConsumer;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeGenerator;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.work;

import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.api.multiblock.MultiBlock;
import net.dumbcode.projectnublar.block.api.multiblock.MultiEntityBlock;
import net.dumbcode.projectnublar.block.entity.BlockEntityElectricFencePole;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.EnergySnapshot;
import net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.Lab;
import net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.LabWatch;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the energy flow of lab power (F1.11 Task 5): generators feed machines, the GameTest
 * consumers (stand-ins for fence posts) and the mod's other energy blocks through the power
 * networks. Running machines get their rated draw first, the power left over charges the buffers,
 * and the generator keeps only the rest; the energy sums hold; a network computes its sums only on
 * a change. The exact lossless energy checks have their own copper rate of zero. {@link
 * PowerTestInit} registers the bodies, and {@code ModGameTestProvider} writes their test instances.
 *
 * <p>The game ticks the level, then the GameTests, in each server tick, and the power network
 * manager feeds the networks at the end of the level's tick. So a value that a test reads at its
 * tick {@code t} is the state after the level's tick {@code t}: the generators burned, the machines
 * paid their draw, and the networks moved the energy.
 *
 * <p>Many tests build the starter lab ({@link Lab}): one Basic Generator, a conduit run, four Test
 * Machines (20 FE per tick each at the default base draw) and ten consumers (10 FE per tick each),
 * 180 FE per tick in all (backlog F1.11, "Balance"). {@link PowerFlowFixtures} holds it and the
 * other helpers that these tests share with {@link PowerOverloadGameTests}.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 220 for {@code
 * onebasicgeneratorrunsthestarterlab} (3 + 200 ticks); 160 for {@code
 * fuelendstopsthelabafterthegeneratorbuffer} (checks at tick 140); 260 for {@code
 * achargedmachinestopsfivesecondsafterthenetworklosespower} and {@code
 * anoffgeneratorstillemptiesitsbufferintothenetwork} (the buffer empties at about tick 100, then
 * 100 + 4 ticks); 130 for {@code anidlenetworkcomputesnosums} (5 + 100 + 2 ticks); 120 for {@code
 * energyisneithermadenorlost} (5 + 100 ticks); 60 for {@code
 * runningmachinesgettheirdrawbeforeanybuffercharges} (3 + 40 ticks), {@code
 * leftoverchargesmachinebuffersbeforethegeneratorbuffer} (about 32 ticks), {@code
 * aconduitonanypartpowersthemachine} (two phases of a few ticks) and {@code
 * azerogeneratorbufferstoresandoffersnothing} (40 + 1 ticks); 40 for the others (at most 30 ticks),
 * {@code arefusedsharestaysinthegenerator} included (3 + 20 ticks).
 */
public final class PowerFlowGameTests {
    /** Ticks after a change by which the manager has handled it. */
    private static final int JOIN_TICKS = 2;

    /** Ticks before a test reads its first values: the network is built and feeds. */
    private static final int SETTLE_TICKS = 3;

    /** The ticks over which the starter lab must run every machine every tick (plan, Task 5). */
    private static final int LAB_WATCH_TICKS = 200;

    /** How far the fuel-end stop may lie from the buffer's energy over the lab's draw (plan). */
    private static final int FUEL_END_TOLERANCE_TICKS = 5;

    /** The tick by which each lab machine shows "No power" after the fuel end (plan, Task 5). */
    private static final int NO_POWER_BY_TICK = 140;

    /** How far a machine's run on its own charge may lie from the five seconds (plan, Task 5). */
    private static final int FIVE_SECONDS_TOLERANCE_TICKS = 2;

    /** Ticks over which a test watches the split or a network that does not change. */
    private static final int WATCH_TICKS = 40;

    /** Ticks over which the sums test and the energy test watch the network. */
    private static final int LONG_WATCH_TICKS = 100;

    /** Ticks after which a burning generator has fed what is next to it. */
    private static final int FEED_TICKS = 20;

    /** Cobblestone in each lab machine: two runs, more than any test of this class lasts. */
    private static final int LAB_COBBLESTONE = 2;

    /** Blocks in a Low Security post column (fence parity F1). */
    private static final int POST_HEIGHT = 3;

    /** Ticks over which a generator with a buffer of 0 FE must run with no error. */
    private static final int ZERO_BUFFER_TICKS = 40;

    /**
     * A test consumer's rated draw above its drain, so a full buffer has less room than the draw
     * share: three times the drain.
     */
    private static final int REFUSING_DRAW_FE_PER_TICK =
            3 * TestConsumerBlockEntity.DRAW_FE_PER_TICK;

    static final BlockPos LINE_START = new BlockPos(1, FLOOR_Y + 1, 1);
    static final int LONG_LINE = 40;
    static final int INITIAL_OFFER = 100;

    private PowerFlowGameTests() {
        throw new AssertionError("No instances");
    }

    /** Five consumers pay for forty conduits each, while the one at the source pays no loss. */
    public static void theFarConsumersPayForTheirLineAndTheNearOneDoesNot(GameTestHelper helper) {
        BlockPos end = placeLine(helper, BlockInit.POWER_CONDUIT.get(), LONG_LINE);
        checkBothEnds(helper, end);
    }

    /** Leaving the whole branch in place adds nothing to the adjacent consumer's price. */
    public static void aBranchDoesNotCostTheNearConsumer(GameTestHelper helper) {
        placeLine(helper, BlockInit.POWER_CONDUIT.get(), LONG_LINE);
        checkSteadyFlow(helper, 200, LINE_START.south());
    }

    /** An empty, switched-off source at the far end cannot shorten the five consumers' lines. */
    public static void aSwitchedOffNearGeneratorWithAnEmptyBufferGivesNoFreeLine(
            GameTestHelper helper) {
        BlockPos end = placeLine(helper, BlockInit.POWER_CONDUIT.get(), LONG_LINE);
        // All five free faces of the last conduit carry loads. Join the source just behind them.
        placeGenerator(helper, end.north(2).above()).setSwitchedOn(false);
        checkBothEnds(helper, end);
    }

    private static void checkBothEnds(GameTestHelper helper, BlockPos end) {
        BlockPos[] loads = {
            LINE_START.south(), end.east(), end.west(), end.above(), end.below(), end.south()
        };
        checkSteadyFlow(helper, 1320, loads);
    }

    /** Bends at twenty blocks to keep both lengths inside the herd arena. */
    static BlockPos placeLine(GameTestHelper helper, Block conduit, int length) {
        BlockPos end = LINE_START;
        for (int i = 0; i < length; i++) {
            end = i < LONG_LINE / 2 ? end.east() : end.south();
            helper.setBlock(end, conduit);
        }
        return end;
    }

    private static void checkSteadyFlow(GameTestHelper helper, int expectedFe, BlockPos... loads) {
        GeneratorBlockEntity generator = placeGenerator(helper, LINE_START);
        generator.setItem(0, new ItemStack(Items.COAL));
        TestConsumerBlockEntity[] consumers = new TestConsumerBlockEntity[loads.length];
        for (int i = 0; i < loads.length; i++) {
            consumers[i] = placeConsumer(helper, loads[i]);
            consumers[i].fill(TestConsumerBlockEntity.CAPACITY_FE);
        }
        long[] start = new long[2];
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            start[0] = remainingFe(generator);
                            start[1] = drainedByFullBuffers(helper, consumers);
                        })
                .thenExecuteAfter(
                        FEED_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    drainedByFullBuffers(helper, consumers) - start[1],
                                    (long) loads.length
                                            * FEED_TICKS
                                            * TestConsumerBlockEntity.DRAW_FE_PER_TICK,
                                    "consumer drain");
                            helper.assertValueEqual(
                                    start[0] - remainingFe(generator),
                                    (long) expectedFe,
                                    "fuel burned less buffer growth");
                        })
                .thenSucceed();
    }

    private static long drainedByFullBuffers(
            GameTestHelper helper, TestConsumerBlockEntity[] consumers) {
        long drained = 0;
        for (TestConsumerBlockEntity consumer : consumers) {
            helper.assertValueEqual(consumer.roomFe(), 0, "room in the steady consumer");
            drained += consumer.drainedFe();
        }
        return drained;
    }

    // Each measured generator has lit its one coal and has headroom throughout the measurement.
    private static long remainingFe(GeneratorBlockEntity generator) {
        return (long) generator.burnTicksLeft() * generator.ratedOutputFePerTick()
                + generator.getEnergyStorage().getEnergy();
    }

    /** Removing only fuel and charge moves the consumer's price to the other end of the line. */
    public static void aNearGeneratorThatRunsOutHandsTheLineToTheFarOne(GameTestHelper helper) {
        BlockPos end = placeLine(helper, BlockInit.POWER_CONDUIT.get(), LONG_LINE);
        GeneratorBlockEntity far = placeGenerator(helper, LINE_START);
        GeneratorBlockEntity near = placeGenerator(helper, end.south());
        far.setItem(0, new ItemStack(Items.COAL));
        near.setItem(0, new ItemStack(Items.COAL));
        TestConsumerBlockEntity consumer = placeConsumer(helper, end.south(2));
        consumer.fill(TestConsumerBlockEntity.CAPACITY_FE);
        int draw = TestConsumerBlockEntity.DRAW_FE_PER_TICK;
        int loss = LONG_LINE * NublarConfig.copperConduitLoss();
        long price = Math.ceilDiv(draw * 10_000L, 10_000 - loss);
        long[] before = new long[1];
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS, () -> before[0] = remainingFe(far) + remainingFe(near))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    before[0] - remainingFe(far) - remainingFe(near),
                                    (long) draw,
                                    "draw with the near source");
                            GridMemoryFixtures.load(helper, near, new CompoundTag());
                            before[0] = remainingFe(far);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertFalse(near.hasFuel(), "the near generator still has fuel");
                            helper.assertValueEqual(
                                    before[0] - remainingFe(far),
                                    price,
                                    "price after the near source ran out");
                            helper.assertValueEqual(
                                    consumer.roomFe(), 0, "room after the handover");
                        })
                .thenSucceed();
    }

    /** A ten-FE draw that accepts just five FE costs six FE over forty copper conduits. */
    public static void aReceiverThatTakesLessCostsLess(GameTestHelper helper) {
        BlockPos end = placeLine(helper, BlockInit.POWER_CONDUIT.get(), LONG_LINE);
        GeneratorBlockEntity generator = placeGenerator(helper, LINE_START);
        TestConsumerBlockEntity consumer = placeConsumer(helper, end.south());
        // A powered, freshly loaded consumer waits for its first feed before it drains.
        CompoundTag saved = new CompoundTag();
        saved.putBoolean("powered", true);
        saved.putInt("energy", TestConsumerBlockEntity.CAPACITY_FE - 5);
        GridMemoryFixtures.load(helper, consumer, saved);
        generator.getEnergyStorage().setEnergy(INITIAL_OFFER);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    consumer.roomFe(), 0, "room after accepting five FE");
                            helper.assertValueEqual(
                                    generator.getEnergyStorage().getEnergy(),
                                    INITIAL_OFFER - 6,
                                    "buffer after sending five FE plus loss");
                        })
                .thenSucceed();
    }

    /**
     * One Basic Generator with coal runs the starter lab (180 FE per tick): over 200 ticks each of
     * the four working Test Machines advances by one tick of work at every tick, each consumer
     * stays powered, and the generator never trips.
     */
    public static void oneBasicGeneratorRunsTheStarterLab(GameTestHelper helper) {
        Lab lab = Lab.place(helper);
        lab.generator.setItem(0, new ItemStack(Items.COAL));
        lab.fillMachines(LAB_COBBLESTONE);
        long[] work = new long[lab.machines.length];
        long[] since = new long[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            lab.readWork(work);
                            since[0] = helper.getTick();
                        })
                .thenExecuteFor(
                        LAB_WATCH_TICKS,
                        () -> {
                            lab.assertEachMachineWorkedEveryTick(
                                    helper, work, since[0], "in the starter lab");
                            lab.assertConsumersPowered(helper, true, "in the starter lab");
                            helper.assertFalse(
                                    lab.generator.isTripped(), "the lab's generator tripped");
                        })
                .thenSucceed();
    }

    /**
     * Fuel end: a generator with no fuel and a full buffer (20,000 FE) runs the starter lab with
     * empty machine and consumer buffers. The machines advance until the buffer's energy over the
     * lab's draw (20,000 / 180 = tick 111), within 5 ticks: the power left over beyond the draw
     * charged the buffers a little. Each machine shows "No power" by tick 140, after the 20 unpaid
     * ticks of F1.10.
     */
    public static void fuelEndStopsTheLabAfterTheGeneratorBuffer(GameTestHelper helper) {
        Lab lab = Lab.place(helper);
        EnergyStorage buffer = lab.generator.getEnergyStorage();
        buffer.setEnergy(buffer.getCapacity());
        lab.emptyMachineBuffers();
        lab.fillMachines(LAB_COBBLESTONE);
        long expectedStop = buffer.getCapacity() / lab.demandFePerTick();
        LabWatch watch = new LabWatch(lab);
        helper.onEachTick(() -> watch.note(helper.getTick()));

        helper.startSequence()
                .thenExecuteAfter(
                        NO_POWER_BY_TICK,
                        () -> {
                            for (int i = 0; i < lab.machines.length; i++) {
                                helper.assertValueInBetween(
                                        expectedStop - FUEL_END_TOLERANCE_TICKS,
                                        watch.lastAdvanceAt[i],
                                        expectedStop + FUEL_END_TOLERANCE_TICKS,
                                        "the last tick of work of lab machine " + i);
                                helper.assertTrue(
                                        lab.machines[i].isDark(),
                                        "lab machine "
                                                + i
                                                + " shows no \"No power\" at tick "
                                                + NO_POWER_BY_TICK);
                            }
                        })
                .thenSucceed();
    }

    /**
     * A machine runs at most 5 s on its own charge after its network loses power: the starter lab
     * with full machine buffers (6,000 FE) and a generator with no fuel and a full buffer. Each
     * machine works on for {@code power.unpowered_run_ticks} (100) ticks, within 2, after the
     * generator's buffer is empty, and not longer; then it shows "No power" and still holds charge.
     */
    public static void aChargedMachineStopsFiveSecondsAfterTheNetworkLosesPower(
            GameTestHelper helper) {
        Lab lab = Lab.place(helper);
        EnergyStorage buffer = lab.generator.getEnergyStorage();
        buffer.setEnergy(buffer.getCapacity());
        lab.fillMachines(LAB_COBBLESTONE);
        checkStopAfterTheBuffer(helper, lab, new LabWatch(lab));
    }

    /**
     * A switched-off generator still empties its buffer into the network: the starter lab with full
     * machine buffers and a full, switched-off generator that holds one coal. The machines work
     * while the buffer lasts, the coal stays in the slot and nothing burns, and once the buffer is
     * empty the five-second rule stops each machine as in {@link
     * #aChargedMachineStopsFiveSecondsAfterTheNetworkLosesPower}.
     */
    public static void anOffGeneratorStillEmptiesItsBufferIntoTheNetwork(GameTestHelper helper) {
        Lab lab = Lab.place(helper);
        EnergyStorage buffer = lab.generator.getEnergyStorage();
        buffer.setEnergy(buffer.getCapacity());
        lab.generator.setSwitchedOn(false);
        lab.generator.setItem(0, new ItemStack(Items.COAL));
        lab.fillMachines(LAB_COBBLESTONE);
        helper.onEachTick(() -> {
            helper.assertValueEqual(
                    lab.generator.getItem(0).getCount(), 1, "coal in the off generator");
            helper.assertValueEqual(
                    lab.generator.burnTicksLeft(), 0, "burn ticks of the off generator");
            helper.assertFalse(
                    helper.getBlockState(Lab.GENERATOR).getValue(GeneratorBlock.LIT),
                    "the off generator is lit");
        });
        checkStopAfterTheBuffer(helper, lab, new LabWatch(lab));
    }

    /**
     * Running machines get their draw before any buffer charges. Each tick the test leaves exactly
     * one base draw in a generator with no fuel, so the network's offer equals the draw of the one
     * running Test Machine. Over 40 ticks the running machine advances at every tick and its full
     * buffer stays full (the network pays each draw), and the empty buffer of an idle Test Machine
     * on the same network gets nothing.
     */
    public static void runningMachinesGetTheirDrawBeforeAnyBufferCharges(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        GeneratorBlockEntity generator = placeGenerator(helper, generatorPos);
        PowerNetworkGameTests.placeRun(helper, generatorPos.east(), 4);
        TestMachineBlockEntity running =
                PowerNetworkGameTests.placeAssembledTestMachine(
                        helper, generatorPos.east(2).south());
        TestMachineBlockEntity idle =
                PowerNetworkGameTests.placeAssembledTestMachine(
                        helper, generatorPos.east(4).south());
        idle.getEnergyStorage().setEnergy(0);
        running.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
        int draw = NublarConfig.machineBaseDrawFePerTick();
        generator.getEnergyStorage().setEnergy(draw);
        helper.onEachTick(() -> generator.getEnergyStorage().setEnergy(draw));
        long[] start = new long[2];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            start[0] = work(running);
                            start[1] = helper.getTick();
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    work(running) - start[0],
                                    helper.getTick() - start[1],
                                    "ticks of work of the running machine since tick " + start[1]);
                            helper.assertValueEqual(
                                    running.getEnergyStorage().getEnergy(),
                                    TestMachine.ENERGY_CAPACITY_FE,
                                    "FE in the running machine's buffer, which the network refills");
                            helper.assertValueEqual(
                                    idle.getEnergyStorage().getEnergy(),
                                    0,
                                    "FE in the idle machine's buffer while the offer equals the"
                                            + " running draw");
                        })
                .thenSucceed();
    }

    /**
     * The power left over charges the machine buffers before the generator's buffer: a burning
     * generator with an empty buffer and an idle Test Machine with an empty buffer. While the
     * machine's buffer has room, the generator's buffer stays empty; once the machine is full, the
     * generator's buffer rises.
     */
    public static void leftoverChargesMachineBuffersBeforeTheGeneratorBuffer(
            GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        GeneratorBlockEntity generator = placeGenerator(helper, generatorPos);
        generator.setItem(0, new ItemStack(Items.COAL));
        PowerNetworkGameTests.placeRun(helper, generatorPos.east(), 1);
        TestMachineBlockEntity machine =
                PowerNetworkGameTests.placeAssembledTestMachine(helper, generatorPos.east(2));
        EnergyStorage machineBuffer = machine.getEnergyStorage();
        machineBuffer.setEnergy(0);
        EnergyStorage generatorBuffer = generator.getEnergyStorage();
        helper.onEachTick(() -> {
            if (machineBuffer.getEnergy() < machineBuffer.getCapacity()) {
                helper.assertValueEqual(
                        generatorBuffer.getEnergy(),
                        0,
                        "FE in the generator's buffer while the machine holds "
                                + machineBuffer.getEnergy());
            }
        });

        helper.succeedWhen(() ->
                helper.assertTrue(
                        machineBuffer.getEnergy() == machineBuffer.getCapacity()
                                && generatorBuffer.getEnergy() > 0,
                        "the machine holds "
                                + machineBuffer.getEnergy()
                                + " FE and the generator "
                                + generatorBuffer.getEnergy()
                                + " FE"));
    }

    /**
     * Charging a buffer does not trip the generator (Review Focus 3): an idle Test Machine with an
     * empty buffer joins the running starter lab. Its network's demand stays the lab's rated draw
     * (180 FE per tick): an empty buffer is no demand. Over 20 ticks the generator does not trip,
     * the four working machines still advance at every tick and their buffers stay full, so the
     * network paid each of their draws before it charged anything, and the new machine charges.
     */
    public static void chargingABufferDoesNotTripTheGenerator(GameTestHelper helper) {
        Lab lab = Lab.place(helper);
        lab.generator.setItem(0, new ItemStack(Items.COAL));
        lab.fillMachines(LAB_COBBLESTONE);
        BlockPos joinerPos = Lab.RUN_START.east(Lab.RUN_LENGTH - 1).north();
        TestMachineBlockEntity[] joiner = new TestMachineBlockEntity[1];
        long[] work = new long[lab.machines.length];
        long[] since = new long[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            joiner[0] =
                                    PowerNetworkGameTests.placeAssembledTestMachine(
                                            helper, joinerPos);
                            joiner[0].getEnergyStorage().setEnergy(0);
                            lab.readWork(work);
                            since[0] = helper.getTick();
                        })
                .thenExecuteFor(
                        FEED_TICKS,
                        () -> {
                            lab.assertEachMachineWorkedEveryTick(
                                    helper, work, since[0], "while the new machine charges");
                            lab.assertMachineBuffersFull(helper, "while the new machine charges");
                            helper.assertFalse(
                                    lab.generator.isTripped(), "the lab's generator tripped");
                        })
                .thenExecute(() -> {
                    PowerNetwork network = lab.network(helper);
                    helper.assertTrue(
                            network.hasEndpoint(helper.absolutePos(joinerPos)),
                            "the new machine is not on the lab's network");
                    helper.assertValueEqual(
                            network.demandFePerTick(),
                            lab.demandFePerTick(),
                            "the lab network's demand with an empty buffer on it");
                    helper.assertTrue(
                            joiner[0].getEnergyStorage().getEnergy() > 0,
                            "the new machine's buffer did not charge");
                })
                .thenSucceed();
    }

    /**
     * A conduit on any cell of a Test Machine powers it (D276): an idle machine with an empty
     * buffer and a burning generator. First a conduit links the generator to the lower cell (the
     * master); the buffer charges. Then that conduit goes, the buffer is emptied, and two conduits
     * link the generator to the upper cell only; the buffer charges again.
     */
    public static void aConduitOnAnyPartPowersTheMachine(GameTestHelper helper) {
        BlockPos master = new BlockPos(5, FLOOR_Y, 5);
        BlockPos generatorPos = master.east(3);
        BlockPos stub = master.east(2);
        BlockPos lowerLink = master.east();
        BlockPos upperLink = master.above().east();
        TestMachineBlockEntity machine =
                PowerNetworkGameTests.placeAssembledTestMachine(helper, master);
        EnergyStorage buffer = machine.getEnergyStorage();
        buffer.setEnergy(0);
        placeGenerator(helper, generatorPos).setItem(0, new ItemStack(Items.COAL));
        helper.setBlock(stub, BlockInit.POWER_CONDUIT.get());
        helper.setBlock(lowerLink, BlockInit.POWER_CONDUIT.get());

        helper.startSequence()
                .thenWaitUntil(() -> assertCharged(helper, buffer, "by its lower cell"))
                .thenExecute(() -> {
                    assertEndpointOf(helper, lowerLink, master, "by its lower cell");
                    helper.setBlock(lowerLink, Blocks.AIR);
                })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            buffer.setEnergy(0);
                            helper.setBlock(stub.above(), BlockInit.POWER_CONDUIT.get());
                            helper.setBlock(upperLink, BlockInit.POWER_CONDUIT.get());
                        })
                .thenWaitUntil(() -> assertCharged(helper, buffer, "by its upper cell"))
                .thenExecute(() -> assertEndpointOf(helper, upperLink, master, "by its upper cell"))
                .thenSucceed();
    }

    /**
     * A half-built machine on a live network takes no energy (fix {@code dc881603}): a Test Machine
     * with only its base part, on the network of a burning generator, holds 0 FE after 20 ticks,
     * and every FE that the generator made is still in the generator's buffer.
     */
    public static void aHalfBuiltMachineOnALiveNetworkTakesNoEnergy(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        BlockPos master = generatorPos.east(2);
        GeneratorBlockEntity generator = placeGenerator(helper, generatorPos);
        generator.setItem(0, new ItemStack(Items.COAL));
        PowerNetworkGameTests.placeRun(helper, generatorPos.east(), 1);
        TestMachineBlockEntity machine = placeBaseOnly(helper, master);

        helper.startSequence()
                .thenExecuteAfter(
                        FEED_TICKS,
                        () -> {
                            helper.assertFalse(
                                    machine.isAssembled(), "the base-only machine is finished");
                            assertEndpointOf(helper, generatorPos, master, "with its base only");
                            helper.assertValueEqual(
                                    machine.getEnergyStorage().getEnergy(),
                                    0,
                                    "FE in the half-built machine's buffer");
                            int burned = generator.litItemBurnTicks() - generator.burnTicksLeft();
                            helper.assertValueEqual(
                                    generator.getEnergyStorage().getEnergy(),
                                    burned * NublarConfig.basicOutputFePerTick(),
                                    "FE in the generator's buffer after "
                                            + burned
                                            + " burning ticks");
                        })
                .thenSucceed();
    }

    /**
     * An idle machine on a live network shows the powered dot: an idle Test Machine with an empty
     * buffer is not powered; on the network of a burning generator its buffer charges and it
     * becomes powered ({@code isPowered()}).
     */
    public static void anIdleMachineOnALiveNetworkShowsThePoweredDot(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        GeneratorBlockEntity generator = placeGenerator(helper, generatorPos);
        generator.setItem(0, new ItemStack(Items.COAL));
        PowerNetworkGameTests.placeRun(helper, generatorPos.east(), 1);
        TestMachineBlockEntity machine =
                PowerNetworkGameTests.placeAssembledTestMachine(helper, generatorPos.east(2));
        machine.getEnergyStorage().setEnergy(0);
        helper.assertFalse(machine.isPowered(), "the idle machine with an empty buffer is powered");

        helper.succeedWhen(() ->
                helper.assertTrue(
                        machine.isIdle() && machine.isPowered(),
                        "the idle machine on a live network shows no powered dot; it"
                                + " holds "
                                + machine.getEnergyStorage().getEnergy()
                                + " FE"));
    }

    /**
     * Energy is neither made nor lost (Review Focus 7): the starter lab with a burning generator
     * and empty buffers everywhere. Over 100 ticks, the energy that the burned fuel made equals the
     * change of every buffer (generator, machines, consumers) plus the energy that the machines
     * drew for their work and the consumers drained.
     */
    public static void energyIsNeitherMadeNorLost(GameTestHelper helper) {
        Lab lab = Lab.place(helper);
        lab.generator.setItem(0, new ItemStack(Items.COAL));
        lab.emptyMachineBuffers();
        lab.fillMachines(LAB_COBBLESTONE);
        long[] start = new long[EnergySnapshot.SIZE];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> EnergySnapshot.read(lab, start))
                .thenExecuteAfter(
                        LONG_WATCH_TICKS,
                        () -> {
                            long[] end = new long[EnergySnapshot.SIZE];
                            EnergySnapshot.read(lab, end);
                            EnergySnapshot.assertBalanced(helper, start, end);
                        })
                .thenSucceed();
    }

    /**
     * A receiver that refuses part of its share leaves that part in the generator (Review Focus 7):
     * a consumer with a rated draw of {@value #REFUSING_DRAW_FE_PER_TICK} FE per tick drains only
     * {@value TestConsumerBlockEntity#DRAW_FE_PER_TICK} FE per tick, so with a full buffer it has
     * less room than its draw share, beside a burning generator. Over 20 ticks its buffer stays
     * full, and the energy sum holds with the refused part in the generator: the generator's buffer
     * rises by the energy of the burned fuel less what the consumer took.
     */
    public static void aRefusedShareStaysInTheGenerator(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        GeneratorBlockEntity generator = placeGenerator(helper, generatorPos);
        generator.setItem(0, new ItemStack(Items.COAL));
        TestConsumerBlockEntity consumer = placeConsumer(helper, generatorPos.east());
        consumer.setRatedDrawFePerTick(REFUSING_DRAW_FE_PER_TICK);
        consumer.fill(TestConsumerBlockEntity.CAPACITY_FE);
        long[] start = new long[3];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            start[0] = generator.getEnergyStorage().getEnergy();
                            start[1] = generator.burnTicksLeft();
                            start[2] = consumer.drainedFe();
                        })
                .thenExecuteFor(
                        FEED_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        consumer.energyFe(),
                                        TestConsumerBlockEntity.CAPACITY_FE,
                                        "FE in the buffer of the consumer that refuses part of its"
                                                + " share"))
                .thenExecute(() -> {
                    long fuelFe =
                            (start[1] - generator.burnTicksLeft())
                                    * NublarConfig.basicOutputFePerTick();
                    long takenFe = consumer.drainedFe() - start[2];
                    long keptFe = generator.getEnergyStorage().getEnergy() - start[0];
                    helper.assertTrue(
                            fuelFe > 0 && takenFe > 0,
                            "nothing burned or nothing was taken: fuel "
                                    + fuelFe
                                    + " FE, taken "
                                    + takenFe
                                    + " FE");
                    helper.assertValueEqual(
                            keptFe + takenFe,
                            fuelFe,
                            "the generator kept "
                                    + keptFe
                                    + " FE and the full consumer took "
                                    + takenFe
                                    + " FE, against the fuel's energy");
                })
                .thenSucceed();
    }

    /**
     * A network with no change computes no sums (Review Focus 6): a burning generator, a working
     * and an idle Test Machine and a consumer. Over 100 ticks the network stays the same object
     * with the same membership version, and its {@code sumsComputed()} does not rise. Then the idle
     * machine gets work: within two ticks the network computes its sums again (its count and the
     * manager's level-wide count rise) and its demand holds both machines' draws.
     */
    public static void anIdleNetworkComputesNoSums(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        TestMachineBlockEntity idle = placeSumsNetwork(helper, generatorPos);
        int draw = NublarConfig.machineBaseDrawFePerTick();
        PowerNetworkManager manager = PowerNetworkManager.get(helper.getLevel());
        PowerNetwork[] network = new PowerNetwork[1];
        int[] version = new int[1];
        long[] sums = new long[2];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            network[0] = networkAt(helper, generatorPos);
                            assertSums(helper, network[0], draw, "with one machine working");
                            version[0] = network[0].membershipVersion();
                            sums[0] = network[0].sumsComputed();
                        })
                .thenExecuteFor(
                        LONG_WATCH_TICKS,
                        () -> {
                            helper.assertTrue(
                                    networkAt(helper, generatorPos) == network[0]
                                            && network[0].membershipVersion() == version[0],
                                    "the quiet network changed: " + network[0]);
                            helper.assertValueEqual(
                                    network[0].sumsComputed(),
                                    sums[0],
                                    "sums that the quiet network computed");
                        })
                .thenExecute(() -> {
                    sums[1] = manager.sumsComputed();
                    idle.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
                })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            long risen = network[0].sumsComputed() - sums[0];
                            helper.assertTrue(
                                    risen > 0 && manager.sumsComputed() - sums[1] >= risen,
                                    "after a demand change the network computed "
                                            + risen
                                            + " sums and the manager "
                                            + (manager.sumsComputed() - sums[1]));
                            assertSums(helper, network[0], 2 * draw, "with two machines working");
                        })
                .thenSucceed();
    }

    /**
     * Fails unless the sums of the network of {@link #anIdleNetworkComputesNoSums} are the
     * machines' draw plus the consumer's, and one burning Basic Generator's output.
     */
    private static void assertSums(
            GameTestHelper helper, PowerNetwork network, int machineDraw, String when) {
        helper.assertValueEqual(
                network.demandFePerTick(),
                machineDraw + TestConsumerBlockEntity.DRAW_FE_PER_TICK,
                "the network's demand " + when);
        helper.assertValueEqual(
                network.supplyFePerTick(),
                NublarConfig.basicOutputFePerTick(),
                "the network's supply " + when);
    }

    /**
     * Places the network of {@link #anIdleNetworkComputesNoSums}: a Basic Generator with coal at
     * {@code generatorPos}, a run of four conduits east of it, a working Test Machine and an idle
     * one south of the run and a consumer north of it.
     *
     * @return the idle machine
     */
    private static TestMachineBlockEntity placeSumsNetwork(
            GameTestHelper helper, BlockPos generatorPos) {
        placeGenerator(helper, generatorPos).setItem(0, new ItemStack(Items.COAL));
        PowerNetworkGameTests.placeRun(helper, generatorPos.east(), 4);
        PowerNetworkGameTests.placeAssembledTestMachine(helper, generatorPos.east().south())
                .setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
        helper.setBlock(generatorPos.east(2).north(), PowerTestInit.CONSUMER.get());
        return PowerNetworkGameTests.placeAssembledTestMachine(
                helper, generatorPos.east(3).south());
    }

    /**
     * A generator buffer of 0 FE stores and offers nothing and stops nothing (final fix pass): in
     * its own environment, {@code power.basic_buffer_fe} is 0. A Basic Generator with coal beside a
     * consumer burns for 40 ticks with no error; its buffer size, its energy and its offer stay 0,
     * and the consumer gets no energy.
     */
    public static void aZeroGeneratorBufferStoresAndOffersNothing(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        GeneratorBlockEntity generator = placeGenerator(helper, generatorPos);
        generator.setItem(0, new ItemStack(Items.COAL));
        TestConsumerBlockEntity consumer = placeConsumer(helper, generatorPos.east());

        helper.startSequence()
                .thenExecuteFor(
                        ZERO_BUFFER_TICKS,
                        () -> {
                            EnergyStorage buffer = generator.getEnergyStorage();
                            helper.assertValueEqual(
                                    buffer.getCapacity(), 0, "the buffer size of the generator");
                            helper.assertValueEqual(
                                    buffer.getEnergy(), 0, "FE in a buffer of 0 FE");
                            helper.assertValueEqual(
                                    generator.energyOnOfferFe(), 0, "the offer of a 0 FE buffer");
                            helper.assertValueEqual(
                                    consumer.energyFe() + consumer.drainedFe(),
                                    0L,
                                    "FE that the consumer got from a 0 FE buffer");
                        })
                .thenExecute(() ->
                        helper.assertTrue(
                                generator.burnTicksLeft() > 0
                                        && generator.burnTicksLeft() < generator.litItemBurnTicks(),
                                "the coal did not burn: "
                                        + generator.burnTicksLeft()
                                        + " of "
                                        + generator.litItemBurnTicks()
                                        + " burn ticks left"))
                .thenSucceed();
    }

    /**
     * A Basic Generator beside a fence post powers it, as the generator did before the networks: a
     * Low Security post with a burning generator beside its base has every block powered and energy
     * in its pole after 20 ticks.
     */
    public static void aGeneratorBesideAFencePostPowersIt(GameTestHelper helper) {
        BlockPos post = new BlockPos(3, FLOOR_Y, 3);
        helper.setBlock(post, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get());
        placeGenerator(helper, post.west()).setItem(0, new ItemStack(Items.COAL));

        helper.startSequence()
                .thenExecuteAfter(
                        FEED_TICKS,
                        () -> {
                            int energy =
                                    helper.getBlockEntity(post, BlockEntityElectricFencePole.class)
                                            .getEnergyStorage()
                                            .getEnergy();
                            helper.assertTrue(energy > 0, "the post's pole holds no energy");
                            for (int row = 0; row < POST_HEIGHT; row++) {
                                BlockState state = helper.getBlockState(post.above(row));
                                helper.assertTrue(
                                        state.is(BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get())
                                                && state.getValue(
                                                        ElectricFencePostBlock.POWERED_PROPERTY),
                                        "post block "
                                                + post.above(row)
                                                + " is "
                                                + state
                                                + ", with "
                                                + energy
                                                + " FE in its pole");
                            }
                        })
                .thenSucceed();
    }

    /**
     * An old machine is fed through a cell that its network touched before the machine's core stood
     * (carried review item d): a burning generator touches the far corner of an Incubator whose
     * other blocks stand, and the network forms with no endpoint there. Then the core is placed.
     * The generator does not touch the core, so only the core's own note of its cells (when its
     * block entity enters the level, as at a chunk load) makes the network look at the corner
     * again. The core becomes an endpoint and its buffer fills. The framework printer beside a
     * second generator must also join through its part when the master loads later.
     */
    public static void anOldMachineCoreThatComesLaterIsFed(GameTestHelper helper) {
        BlockPos core = new BlockPos(6, FLOOR_Y, 6);
        BlockPos printer = core.south(5);
        BlockPos supply = printer.west(2);
        placeGenerator(helper, supply).setItem(0, new ItemStack(Items.COAL));
        MultiEntityBlock incubator = (MultiEntityBlock) BlockInit.INCUBATOR.get();
        BlockState coreState =
                incubator.defaultBlockState().setValue(MultiBlock.FACING, Direction.NORTH);
        AABB footprint = incubator.getFootprint(core, coreState);
        int rows = (int) footprint.getYsize();
        int columns = (int) footprint.getXsize();
        int depth = (int) footprint.getZsize();
        BlockPos corner = core.above(rows - 1).west(columns - 1).south(depth - 1);
        BlockPos generatorPos = corner.west();
        placeGenerator(helper, generatorPos).setItem(0, new ItemStack(Items.COAL));
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                for (int deep = 0; deep < depth; deep++) {
                    if (row + column + deep > 0) {
                        helper.setBlock(
                                core.above(row).west(column).south(deep),
                                coreState
                                        .setValue(MultiBlock.ROWS, row)
                                        .setValue(MultiBlock.COLUMNS, column)
                                        .setValue(MultiBlock.DEPTH, deep));
                    }
                }
            }
        }

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    networkAt(helper, generatorPos).endpointCount(),
                                    0,
                                    "endpoints of the generator's network before the core");
                            helper.setBlock(core, coreState);
                            // The generator's initial lighting update would remove an orphan.
                            EggPrinterFixtures.placePartCell(
                                    helper.getLevel(), helper.absolutePos(printer));
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    networkAt(helper, supply).endpointCount(),
                                    0,
                                    "printer endpoint before master");
                            helper.assertTrue(
                                    helper.getBlockState(printer.west())
                                            .is(BlockInit.EGG_PRINTER.partBlock().get()),
                                    "printer part missing");
                            EggPrinterFixtures.place(
                                    helper.getLevel(), helper.absolutePos(printer));
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                helper.getBlockEntity(core, IncubatorBlockEntity.class)
                                                .getEnergyStorage()
                                                .getEnergy()
                                        > 0,
                                "the Incubator's core holds no energy"))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                helper.getBlockEntity(printer, EggPrinterBlockEntity.class)
                                                .getEnergyStorage()
                                                .getEnergy()
                                        > 0,
                                "printer has no power"))
                .thenExecute(() -> assertEndpointOf(helper, supply, printer, "by its west cell"))
                .thenExecute(() -> assertEndpointOf(helper, generatorPos, core, "by its corner"))
                .thenSucceed();
    }

    /**
     * Checks the stop of {@link #aChargedMachineStopsFiveSecondsAfterTheNetworkLosesPower}: it
     * waits until the generator's buffer is empty, then checks that each lab machine worked for
     * {@code power.unpowered_run_ticks} more ticks, within 2, and then shows "No power", does not
     * work and still holds charge.
     */
    private static void checkStopAfterTheBuffer(GameTestHelper helper, Lab lab, LabWatch watch) {
        int limit = NublarConfig.unpoweredRunTicks();
        helper.onEachTick(() -> watch.note(helper.getTick()));
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                watch.emptyAt >= 0, "the generator's buffer is not empty"))
                .thenExecuteAfter(
                        limit + 2 * FIVE_SECONDS_TOLERANCE_TICKS,
                        () -> {
                            for (int i = 0; i < lab.machines.length; i++) {
                                TestMachineBlockEntity machine = lab.machines[i];
                                helper.assertValueInBetween(
                                        (long) limit - FIVE_SECONDS_TOLERANCE_TICKS,
                                        watch.lastAdvanceAt[i] - watch.emptyAt,
                                        (long) limit + FIVE_SECONDS_TOLERANCE_TICKS,
                                        "ticks that lab machine "
                                                + i
                                                + " worked after the generator's buffer emptied");
                                helper.assertTrue(
                                        machine.isDark() && !machine.isActive(),
                                        "lab machine " + i + " has not stopped with \"No power\"");
                                helper.assertTrue(
                                        machine.getEnergyStorage().getEnergy() > 0,
                                        "lab machine " + i + " holds no charge");
                            }
                        })
                .thenSucceed();
    }

    /**
     * Places only the base part of a Test Machine with its master at {@code master}, as a survival
     * player who uses a base on the floor, and returns the master's block entity.
     */
    private static TestMachineBlockEntity placeBaseOnly(GameTestHelper helper, BlockPos master) {
        Player builder = helper.makeMockPlayer(GameType.SURVIVAL);
        builder.setItemInHand(
                InteractionHand.MAIN_HAND,
                new ItemStack(TestMachineInit.MACHINE.partItems().get(TestMachine.BASE).get()));
        BlockPos floor = helper.absolutePos(master.below());
        BlockHitResult hit =
                new BlockHitResult(
                        Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
        builder.getMainHandItem().useOn(new UseOnContext(builder, InteractionHand.MAIN_HAND, hit));
        return helper.getBlockEntity(master, TestMachineBlockEntity.class);
    }

    private static void assertCharged(GameTestHelper helper, EnergyStorage buffer, String how) {
        helper.assertTrue(buffer.getEnergy() > 0, "the machine has not charged " + how);
    }

    /**
     * Fails unless the network of the conductor at {@code conductor} has the block at {@code
     * endpoint} as an endpoint.
     */
    private static void assertEndpointOf(
            GameTestHelper helper, BlockPos conductor, BlockPos endpoint, String how) {
        helper.assertTrue(
                networkAt(helper, conductor).hasEndpoint(helper.absolutePos(endpoint)),
                "the machine at " + endpoint + " is not on the network " + how);
    }
}
