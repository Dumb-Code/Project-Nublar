package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.GeneratorHoverGameTests.assertClientState;
import static net.dumbcode.projectnublar.gametest.power.GeneratorHoverGameTests.assertSyncedSince;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.assertTripped;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.networkAt;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeConsumer;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeGenerator;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeRunningLab;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowGameTests.INITIAL_OFFER;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowGameTests.LINE_START;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowGameTests.LONG_LINE;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowGameTests.placeLine;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.List;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.block.ConduitBlock;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.CommonConfigTestEnvironment;
import net.dumbcode.projectnublar.gametest.machine.GeneratorGameTests;
import net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.Lab;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.rule.FlickerGuard;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * GameTests of overload and the flicker guard (F1.11 Task 6). Too much demand trips every generator
 * on a network: a tripped generator burns nothing, keeps its fuel and sends nothing, and the
 * network starts again when the supply covers the demand. Only generators that are switched on and
 * have fuel count as supply, so fuel put in or taken out counts at once, also in a tripped
 * generator. A network whose load crosses the limit again and again flips at most 4 times in 100
 * ticks, then stays unpowered for 100 ticks. The state that the hover box shows is checked as a
 * client sees it ({@link GeneratorHoverGameTests}). The switch, copper rate and creative supply
 * checks have separate config environments. {@link PowerTestInit} registers the bodies, and {@code
 * ModGameTestProvider} writes their test instances.
 *
 * <p>A value that a test reads at its tick {@code t} is the state after the level's tick {@code t}
 * (see {@link PowerFlowGameTests}). A change that a test makes at tick {@code t} reaches the
 * network at the level's tick {@code t + 1}, and a generator syncs it at its tick {@code t + 2}.
 *
 * <p>Many tests run the starter lab ({@link Lab}, 180 FE per tick) and add a second paddock of ten
 * consumers above its conduit run, 280 FE per tick in all (backlog F1.11, "Balance"). A second
 * generator stands at the east end of the run.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 220 for {@code
 * anetworkatitslimitdoesnotflipeverytick} (3 + 200 ticks); 40 for the others (at most 3 + 2 + 20
 * ticks), {@code acreativegeneratornevertrips} included (3 + 20 ticks).
 */
public final class PowerOverloadGameTests {
    /** Ticks before a test reads its first values: the network is built and feeds. */
    private static final int SETTLE_TICKS = 3;

    /** Ticks after a change by which the network has handled it and the generator synced it. */
    private static final int JOIN_TICKS = 2;

    /** Ticks over which a test watches a tripped or a sharing network. */
    private static final int WATCH_TICKS = 20;

    /** Cobblestone in each lab machine: two runs, more than any test of this class lasts. */
    private static final int LAB_COBBLESTONE = 2;

    /** The consumers of the second paddock (backlog F1.11, "Balance"). */
    private static final int PADDOCK = 10;

    /** The ticks over which the flicker test moves its load: two windows of the guard. */
    private static final int FLICKER_TICKS = 2 * FlickerGuard.WINDOW_TICKS;

    /** The coal in the slot of the tripped generator that keeps its fuel. */
    private static final int COAL_IN_SLOT = 2;

    /** Where the second generator stands: at the east end of the lab's conduit run. */
    private static final BlockPos SECOND_GENERATOR = Lab.RUN_START.east(Lab.RUN_LENGTH);

    /** The conduits east of the Creative Generator; three consumers touch each one. */
    private static final int CREATIVE_RUN_LENGTH = 10;

    private static final int SHORT_LINE = 4;
    private static final int LINE_DRAW = 190;
    private static final int NEAR_DRAW = 195;

    private PowerOverloadGameTests() {
        throw new AssertionError("No instances");
    }

    /** The same draw fits through four copper conduits but trips through forty. */
    public static void aLongCopperLineTripsAGeneratorThatAShortOneDoesNot(GameTestHelper helper) {
        GeneratorBlockEntity distant = loadedLine(helper, BlockInit.POWER_CONDUIT.get());
        BlockPos start = LINE_START.south(SHORT_LINE);
        GeneratorBlockEntity close = placeGenerator(helper, start);
        close.setItem(0, new ItemStack(Items.COAL));
        PowerNetworkGameTests.placeRun(helper, start.east(), SHORT_LINE);
        placeConsumer(helper, start.east(SHORT_LINE + 1)).setRatedDrawFePerTick(LINE_DRAW);
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS + PowerNetwork.LOAD_REFRESH_TICKS,
                        () -> {
                            assertTripped(helper, distant, true, "through forty copper conduits");
                            assertTripped(helper, close, false, "through four copper conduits");
                            helper.assertTrue(
                                    networkAt(helper, start).isPowered(), "short line is off");
                            assertLineLoad(helper, close, 192, 1);
                            assertLineLoad(helper, distant, 212, 10);
                        })
                .thenSucceed();
    }

    /** Forty gold conduits leave enough of the generator's output for the same load. */
    public static void aGoldLineOfTheSameLengthDoesNotTrip(GameTestHelper helper) {
        GeneratorBlockEntity generator = loadedLine(helper, BlockInit.GOLD_POWER_CONDUIT.get());
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS + PowerNetwork.LOAD_REFRESH_TICKS,
                        () -> {
                            assertTripped(helper, generator, false, "through forty gold conduits");
                            helper.assertTrue(
                                    networkAt(helper, LINE_START).isPowered(), "gold line is off");
                            assertLineLoad(helper, generator, 198, 4);
                        })
                .thenSucceed();
    }

    /**
     * The two draws cost 407 FE through the first generator alone. The second generator brings the
     * far line down to one copper conduit and the load to 386 FE, within their 400 FE.
     */
    public static void aFarGeneratorRestartsATrippedLine(GameTestHelper helper) {
        BlockPos end = placeLine(helper, BlockInit.POWER_CONDUIT.get(), LONG_LINE);
        GeneratorBlockEntity first = loadedLine(helper, end);
        placeConsumer(helper, LINE_START.south()).setRatedDrawFePerTick(NEAR_DRAW);
        BlockPos far = helper.absolutePos(end.south());
        GeneratorBlockEntity[] second = new GeneratorBlockEntity[1];
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertTripped(helper, first, true, "before the second generator");
                            helper.assertValueEqual(
                                    networkAt(helper, LINE_START).lineLossOf(far),
                                    LONG_LINE * NublarConfig.copperConduitLoss(),
                                    "loss through the whole line");
                            second[0] = placeGenerator(helper, end.east());
                            second[0].setItem(0, new ItemStack(Items.COAL));
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        networkAt(helper, LINE_START).supplyFePerTick(),
                                        2 * NublarConfig.basicOutputFePerTick(),
                                        "supply after the second generator joined"))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            PowerNetwork network = networkAt(helper, LINE_START);
                            assertTripped(helper, first, false, "after the second joined");
                            assertTripped(helper, second[0], false, "at the far end");
                            helper.assertTrue(network.isPowered(), "the line did not stay powered");
                            helper.assertValueEqual(
                                    network.lineLossOf(far),
                                    NublarConfig.copperConduitLoss(),
                                    "loss through one conduit");
                        })
                .thenSucceed();
    }

    /** Rebuilding a 212 FE line must not give it one tick at the loss-free price of 190 FE. */
    public static void replacingAConduitKeepsAnOverloadedLineTripped(GameTestHelper helper) {
        GeneratorBlockEntity generator = loadedLine(helper, BlockInit.POWER_CONDUIT.get());
        BlockPos conduit = LINE_START.east();
        PowerNetwork[] original = new PowerNetwork[1];
        int[] held = new int[1];
        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertTripped(helper, generator, true, "before replacing a conduit");
                            original[0] = networkAt(helper, LINE_START);
                            held[0] = generator.getEnergyStorage().getEnergy();
                            helper.setBlock(conduit, Blocks.AIR);
                            helper.setBlock(conduit, BlockInit.POWER_CONDUIT.get());
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            PowerNetwork rebuilt = networkAt(helper, LINE_START);
                            helper.assertTrue(rebuilt != original[0], "the line did not rebuild");
                            assertTripped(helper, generator, true, "on the first rebuilt tick");
                            helper.assertFalse(rebuilt.isPowered(), "the rebuilt line lit up");
                            helper.assertValueEqual(
                                    generator.getEnergyStorage().getEnergy(),
                                    held[0],
                                    "FE held through the rebuild");
                        })
                .thenSucceed();
    }

    private static GeneratorBlockEntity loadedLine(GameTestHelper helper, Block conduit) {
        return loadedLine(helper, placeLine(helper, conduit, LONG_LINE));
    }

    private static GeneratorBlockEntity loadedLine(GameTestHelper helper, BlockPos end) {
        GeneratorBlockEntity generator = placeGenerator(helper, LINE_START);
        generator.setItem(0, new ItemStack(Items.COAL));
        placeConsumer(helper, end.south()).setRatedDrawFePerTick(LINE_DRAW);
        return generator;
    }

    private static void assertLineLoad(
            GameTestHelper helper, GeneratorBlockEntity generator, int load, int percent) {
        GeneratorBlockEntity client =
                GeneratorGameTests.loadCopy(
                        helper,
                        generator,
                        generator.getUpdateTag(helper.getLevel().registryAccess()));
        List<Component> lines = new ArrayList<>();
        client.addHoverLines(lines::add, helper.getLevel().getGameTime());
        Component demand = lines.get(2);
        Component loss = lines.get(3);
        helper.assertTrue(
                demand.getContents() instanceof TranslatableContents text
                        && text.getKey().equals(GeneratorBlockEntity.LOAD_KEY)
                        && List.of(text.getArgs()).equals(List.of(load, 200)),
                "load line " + demand);
        helper.assertTrue(
                loss.getContents() instanceof TranslatableContents text
                        && text.getKey().equals(GeneratorBlockEntity.LINE_LOSS_KEY)
                        && List.of(text.getArgs()).equals(List.of(percent)),
                "loss line after the load " + loss);
        helper.assertValueEqual(
                loss.getStyle().getColor(),
                demand.getStyle().getColor(),
                "line loss detail colour");
    }

    /** A change of the copper rate alone restarts a settled, tripped generator. */
    public static void aLoweredLossStartsATrippedNetworkAgain(GameTestHelper helper) {
        GeneratorBlockEntity generator = loadedLine(helper, BlockInit.POWER_CONDUIT.get());
        PowerNetwork[] network = new PowerNetwork[1];
        long[] stable = new long[2];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    assertTripped(helper, generator, true, "before lowering the loss");
                    PowerNetwork current = networkAt(helper, LINE_START);
                    if (network[0] != current || stable[0] != current.sumsComputed()) {
                        network[0] = current;
                        stable[0] = current.sumsComputed();
                        stable[1] = helper.getTick();
                    }
                    helper.assertTrue(
                            helper.getTick() - stable[1] >= WATCH_TICKS,
                            "waiting for steady sums after the burn stopped");
                })
                .thenExecute(() ->
                        new CommonConfigTestEnvironment(ConduitBlock.Tier.COPPER.lossKey(), 0)
                                .setup(helper.getLevel()))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertTrue(
                                    networkAt(helper, LINE_START) == network[0], "line rebuilt");
                            helper.assertTrue(network[0].sumsComputed() > stable[0], "stale sums");
                            helper.assertValueEqual(
                                    network[0].demandFePerTick(), LINE_DRAW, "rated draw");
                            assertTripped(helper, generator, false, "with no copper loss");
                            helper.assertTrue(network[0].isPowered(), "line did not restart");
                        })
                .thenSucceed();
    }

    /** An unaffordable last FE empties the buffer and clears both flags in the same feed. */
    public static void aRestThatNoReceiverCanBePaidFromIsLostInThatTick(GameTestHelper helper) {
        checkLastFe(helper, false);
    }

    /** An adjacent consumer takes the last FE even with a distant consumer on the same line. */
    public static void aLastFeIsDeliveredWhileAReceiverCanBePaid(GameTestHelper helper) {
        checkLastFe(helper, true);
    }

    private static void checkLastFe(GameTestHelper helper, boolean withNear) {
        BlockPos end = placeLine(helper, BlockInit.POWER_CONDUIT.get(), SHORT_LINE);
        EnergyStorage buffer = placeGenerator(helper, LINE_START).getEnergyStorage();
        TestConsumerBlockEntity far = placeConsumer(helper, end.east());
        TestConsumerBlockEntity near = withNear ? placeConsumer(helper, LINE_START.south()) : null;
        buffer.setEnergy(INITIAL_OFFER);
        long[] before = new long[2];
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    networkAt(helper, LINE_START).isPowered() && far.isPowered(),
                                    "the first feed did not power the line");
                            before[0] = far.energyFe() + far.drainedFe();
                            if (near != null) {
                                before[1] = near.energyFe() + near.drainedFe();
                            }
                            buffer.setEnergy(1);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    buffer.getEnergy(), 0, "last FE in the generator");
                            helper.assertValueEqual(
                                    networkAt(helper, LINE_START).isPowered(),
                                    withNear,
                                    "network power on the last feed");
                            helper.assertValueEqual(far.isPowered(), withNear, "consumer power");
                            helper.assertValueEqual(
                                    far.energyFe() + far.drainedFe(),
                                    before[0],
                                    "unaffordable delivery");
                            if (near != null) {
                                helper.assertTrue(near.isPowered(), "near consumer lost power");
                                helper.assertValueEqual(
                                        near.energyFe() + near.drainedFe(),
                                        before[1] + 1,
                                        "last FE at the near consumer");
                            }
                        })
                .thenSucceed();
    }

    /**
     * A second paddock trips every generator (backlog F1.11, acceptance): the running starter lab
     * with a full generator buffer gets ten more consumers, 280 FE per tick. Within two ticks the
     * generator is tripped, the network is not powered, and the generator's synced hover state is
     * "Overload" in the fault colour. Over the next 20 ticks it burns nothing and sends nothing:
     * its burn ticks left and its buffer do not change.
     */
    public static void aSecondPaddockTripsEveryGenerator(GameTestHelper helper) {
        Lab lab = placeRunningLab(helper, 1);
        long[] held = new long[2];
        int[] updates = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, false, "with the starter lab");
                            updates[0] = lab.generator.blockUpdatesSent();
                            placeSecondPaddock(helper);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            PowerNetwork network = lab.network(helper);
                            helper.assertValueEqual(
                                    network.demandFePerTick(),
                                    paddockLabDemand(lab),
                                    "the network's demand with the second paddock");
                            assertTripped(helper, lab.generator, true, "by the second paddock");
                            helper.assertFalse(
                                    network.isPowered(), "the tripped network is powered");
                            assertSyncedSince(helper, lab.generator, updates[0], "the trip");
                            assertClientState(
                                    helper, lab.generator, GeneratorBlockEntity.OVERLOAD_KEY);
                            held[0] = lab.generator.burnTicksLeft();
                            held[1] = lab.generator.getEnergyStorage().getEnergy();
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, true, "while the paddock stays");
                            helper.assertValueEqual(
                                    (long) lab.generator.burnTicksLeft(),
                                    held[0],
                                    "the burn ticks left of the tripped generator");
                            helper.assertValueEqual(
                                    (long) lab.generator.getEnergyStorage().getEnergy(),
                                    held[1],
                                    "FE in the tripped generator, which sends nothing");
                        })
                .thenSucceed();
    }

    /**
     * A tripped generator keeps its fuel (plan decision 10): the running starter lab with two coal
     * in the slot trips by the second paddock. For 20 ticks the coal in the slot and the burn ticks
     * left of the lit coal stay, and the generator is not lit.
     */
    public static void aTrippedGeneratorKeepsItsFuel(GameTestHelper helper) {
        Lab lab = placeRunningLab(helper, COAL_IN_SLOT + 1);
        int[] held = new int[2];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> placeSecondPaddock(helper))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, true, "by the second paddock");
                            held[0] = lab.generator.burnTicksLeft();
                            held[1] = lab.generator.getItem(0).getCount();
                            helper.assertTrue(
                                    held[0] > 0 && held[1] == COAL_IN_SLOT,
                                    "the tripped generator holds "
                                            + held[0]
                                            + " burn ticks and "
                                            + held[1]
                                            + " coal");
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    lab.generator.burnTicksLeft(),
                                    held[0],
                                    "the burn ticks left of the tripped generator");
                            helper.assertValueEqual(
                                    lab.generator.getItem(0).getCount(),
                                    held[1],
                                    "the coal in the tripped generator");
                            helper.assertFalse(
                                    helper.getBlockState(Lab.GENERATOR)
                                            .getValue(GeneratorBlock.LIT),
                                    "the tripped generator is lit");
                        })
                .thenSucceed();
    }

    /**
     * Removing load starts the generator again: the starter lab trips by the second paddock; when
     * the paddock goes, within two ticks the generator is no longer tripped, the network is powered
     * and the lab's consumers are powered.
     */
    public static void removingLoadStartsTheGeneratorAgain(GameTestHelper helper) {
        Lab lab = placeRunningLab(helper, 1);

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> placeSecondPaddock(helper))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, true, "by the second paddock");
                            removeSecondPaddock(helper);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, false, "after the paddock went");
                            helper.assertTrue(
                                    lab.network(helper).isPowered(),
                                    "the network is not powered after the paddock went");
                            lab.assertConsumersPowered(helper, true, "after the paddock went");
                        })
                .thenSucceed();
    }

    /**
     * A second generator starts both again: the starter lab trips by the second paddock; a second
     * Basic Generator with coal at the east end of the run raises the supply to 400 FE per tick.
     * Within two ticks neither generator is tripped and the network is powered.
     */
    public static void aSecondGeneratorStartsBothAgain(GameTestHelper helper) {
        Lab lab = placeRunningLab(helper, 1);
        GeneratorBlockEntity[] second = new GeneratorBlockEntity[1];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> placeSecondPaddock(helper))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, true, "by the second paddock");
                            second[0] = placeGenerator(helper, SECOND_GENERATOR);
                            second[0].setItem(0, new ItemStack(Items.COAL));
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            PowerNetwork network = lab.network(helper);
                            helper.assertValueEqual(
                                    network.supplyFePerTick(),
                                    2 * NublarConfig.basicOutputFePerTick(),
                                    "the supply of two generators");
                            assertTripped(helper, lab.generator, false, "after a second generator");
                            assertTripped(helper, second[0], false, "as the second generator");
                            helper.assertTrue(
                                    network.isPowered(),
                                    "the network of two generators is not powered");
                        })
                .thenSucceed();
    }

    /**
     * No fuel is no power, not an overload (plan decision 11): the starter lab and the second
     * paddock (280 FE per tick) on a generator with no fuel and an empty buffer. For 20 ticks the
     * generator is not tripped, the network has no supply and is not powered, and the lab's
     * consumers are not powered.
     */
    public static void noFuelIsNoPowerNotOverload(GameTestHelper helper) {
        Lab lab = Lab.place(helper);
        lab.fillMachines(LAB_COBBLESTONE);
        placeSecondPaddock(helper);

        helper.startSequence()
                .thenIdle(SETTLE_TICKS)
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            PowerNetwork network = lab.network(helper);
                            assertTripped(helper, lab.generator, false, "with no fuel");
                            helper.assertValueEqual(
                                    network.supplyFePerTick(), 0, "the supply with no fuel");
                            helper.assertFalse(
                                    network.isPowered(), "the network with no fuel is powered");
                            lab.assertConsumersPowered(helper, false, "with no fuel");
                        })
                .thenSucceed();
    }

    /**
     * With {@code power.overload_trips} false (its own environment), nothing trips and the running
     * consumers share the supply: the starter lab and the second paddock (280 FE per tick) on a
     * burning generator with an empty buffer. For 20 ticks the generator is not tripped and the
     * network is powered. The generator keeps at most 1 FE per tick and each of the twenty
     * consumers takes energy.
     */
    public static void overloadTripsOffSharesTheSupply(GameTestHelper helper) {
        Lab lab = Lab.place(helper);
        lab.generator.setItem(0, new ItemStack(Items.COAL));
        lab.fillMachines(LAB_COBBLESTONE);
        TestConsumerBlockEntity[] paddock = placeSecondPaddock(helper);
        long[] received = new long[2 * PADDOCK];
        EnergyStorage buffer = lab.generator.getEnergyStorage();
        int[] stored = new int[1];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> stored[0] = buffer.getEnergy())
                .thenExecuteAfter(1, () -> readReceived(lab.consumers, paddock, received))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, false, "with trips off");
                            helper.assertTrue(
                                    lab.network(helper).isPowered(),
                                    "the network with trips off is not powered");
                            // A whole-FE split can cost 199 of 200 FE after loss. Earlier
                            // remainders stay in the buffer, so check only this tick's share.
                            int now = buffer.getEnergy();
                            int kept = now - stored[0];
                            helper.assertTrue(
                                    kept >= 0 && kept <= 1,
                                    "generator kept " + kept + " FE from this tick's offer");
                            stored[0] = now;
                        })
                .thenExecute(() -> {
                    long[] now = new long[received.length];
                    readReceived(lab.consumers, paddock, now);
                    for (int i = 0; i < now.length; i++) {
                        helper.assertTrue(
                                now[i] > received[i],
                                "consumer " + i + " took no energy while the supply was shared");
                    }
                })
                .thenSucceed();
    }

    /**
     * A network at its limit does not flip every tick (Review Focus 5): a burning generator with a
     * full buffer feeds one consumer whose rated draw crosses the generator's output at every tick,
     * 10 FE per tick above it and then below it. Each crossing trips the network or starts it
     * again. Over 200 ticks, no 100 ticks hold more than 4 flips of the {@code powered} flag, the
     * flag flips at least 3 times, and the network stays unpowered for at least 100 ticks in a row:
     * the flicker guard's hold.
     */
    public static void aNetworkAtItsLimitDoesNotFlipEveryTick(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        GeneratorBlockEntity generator = placeGenerator(helper, generatorPos);
        EnergyStorage buffer = generator.getEnergyStorage();
        buffer.setEnergy(buffer.getCapacity());
        generator.setItem(0, new ItemStack(Items.COAL));
        TestConsumerBlockEntity load = placeConsumer(helper, generatorPos.east());
        int below = NublarConfig.basicOutputFePerTick() - TestConsumerBlockEntity.DRAW_FE_PER_TICK;
        int above = NublarConfig.basicOutputFePerTick() + TestConsumerBlockEntity.DRAW_FE_PER_TICK;
        load.setRatedDrawFePerTick(below);
        PowerNetwork[] network = new PowerNetwork[1];
        LongArrayList flips = new LongArrayList();
        // The last version seen, the first tick of the current unpowered run, the longest run.
        long[] watch = new long[3];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            network[0] = networkAt(helper, generatorPos);
                            helper.assertTrue(
                                    network[0].isPowered(),
                                    "the network below its limit is not powered");
                            watch[0] = network[0].version();
                            watch[1] = -1L;
                        })
                .thenExecuteFor(
                        FLICKER_TICKS,
                        () -> {
                            helper.assertTrue(
                                    networkAt(helper, generatorPos) == network[0],
                                    "the network was built again: " + network[0]);
                            noteFlip(helper.getTick(), network[0], flips, watch);
                            load.setRatedDrawFePerTick(helper.getTick() % 2 == 0 ? above : below);
                        })
                .thenExecute(() -> assertNoFlicker(helper, flips, watch[2]))
                .thenSucceed();
    }

    /**
     * Switching off the only generator is not an overload (plan decision 24): the running starter
     * lab on a generator with a full buffer. Switched off, the generator has no supply against the
     * lab's 180 FE per tick, but for 20 ticks it is not tripped, the network is powered from its
     * buffer, the lab's consumers are powered, and its synced hover state is "Off".
     */
    public static void switchingOffTheOnlyGeneratorIsNotAnOverload(GameTestHelper helper) {
        Lab lab = placeRunningLab(helper, 1);
        int[] updates = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            updates[0] = lab.generator.blockUpdatesSent();
                            lab.generator.setSwitchedOn(false);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertSyncedSince(helper, lab.generator, updates[0], "the switch off");
                            assertClientState(helper, lab.generator, GeneratorBlockEntity.OFF_KEY);
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            PowerNetwork network = lab.network(helper);
                            helper.assertValueEqual(
                                    network.supplyFePerTick(),
                                    0,
                                    "the supply of a switched-off generator");
                            assertTripped(helper, lab.generator, false, "when switched off");
                            helper.assertTrue(
                                    network.isPowered(),
                                    "the network of the off generator's buffer is not powered");
                            lab.assertConsumersPowered(helper, true, "from the off buffer");
                        })
                .thenSucceed();
    }

    /**
     * Switching off one of two generators trips the other (plan decision 24): the running starter
     * lab, the second paddock (280 FE per tick) and a second Basic Generator with coal, 400 FE per
     * tick of supply. Neither is tripped. Switched off, the second generator leaves 200 FE per
     * tick: within two ticks both generators are tripped and the network is not powered.
     */
    public static void switchingOffOneOfTwoGeneratorsTripsTheOther(GameTestHelper helper) {
        Lab lab = placeRunningLab(helper, 1);
        GeneratorBlockEntity second = placeGenerator(helper, SECOND_GENERATOR);
        second.setItem(0, new ItemStack(Items.COAL));
        placeSecondPaddock(helper);

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, false, "with two generators");
                            assertTripped(helper, second, false, "with two generators");
                            second.setSwitchedOn(false);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, true, "after the switch off");
                            assertTripped(helper, second, true, "after its switch off");
                            helper.assertFalse(
                                    lab.network(helper).isPowered(),
                                    "the tripped network is powered");
                        })
                .thenSucceed();
    }

    /**
     * Switching a generator on starts a tripped network again (plan decision 24): the running
     * starter lab, the second paddock and a second Basic Generator with coal that is switched off;
     * the network trips. Switched on, the second generator counts as a new generator: within two
     * ticks neither generator is tripped and the network is powered.
     */
    public static void switchingAGeneratorOnStartsATrippedNetworkAgain(GameTestHelper helper) {
        Lab lab = placeRunningLab(helper, 1);
        GeneratorBlockEntity second = placeGenerator(helper, SECOND_GENERATOR);
        second.setItem(0, new ItemStack(Items.COAL));
        second.setSwitchedOn(false);
        placeSecondPaddock(helper);

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, true, "with one generator on");
                            assertTripped(helper, second, true, "while it is off");
                            second.setSwitchedOn(true);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, false, "after the switch on");
                            assertTripped(helper, second, false, "after its switch on");
                            helper.assertTrue(
                                    lab.network(helper).isPowered(),
                                    "the network is not powered after the switch on");
                        })
                .thenSucceed();
    }

    /**
     * A trip holds the buffer of an off generator (plan decision 24): the running starter lab, the
     * second paddock and a second Basic Generator that is switched off with a full buffer. The
     * network trips. For 20 ticks the off generator's buffer does not change and the network is not
     * powered.
     */
    public static void aTripHoldsTheBufferOfAnOffGenerator(GameTestHelper helper) {
        Lab lab = placeRunningLab(helper, 1);
        GeneratorBlockEntity second = placeGenerator(helper, SECOND_GENERATOR);
        EnergyStorage secondBuffer = second.getEnergyStorage();
        secondBuffer.setEnergy(secondBuffer.getCapacity());
        second.setSwitchedOn(false);
        placeSecondPaddock(helper);
        int[] held = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertTripped(helper, second, true, "while it is off");
                            held[0] = secondBuffer.getEnergy();
                            helper.assertTrue(held[0] > 0, "the off generator's buffer is empty");
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    secondBuffer.getEnergy(),
                                    held[0],
                                    "FE in the off generator on a tripped network");
                            helper.assertFalse(
                                    lab.network(helper).isPowered(),
                                    "the tripped network is powered");
                        })
                .thenSucceed();
    }

    /**
     * An empty generator that gets fuel starts a tripped network again (fix round 1): the running
     * starter lab trips by the second paddock, and a second Basic Generator placed with no fuel at
     * the east end of the run trips with it. Once it gets coal, the supply is 400 FE per tick:
     * within two ticks neither generator is tripped and the network is powered.
     */
    public static void anEmptyGeneratorThatGetsFuelStartsATrippedNetwork(GameTestHelper helper) {
        Lab lab = placeRunningLab(helper, 1);
        GeneratorBlockEntity[] second = new GeneratorBlockEntity[1];

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> placeSecondPaddock(helper))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, true, "by the second paddock");
                            second[0] = placeGenerator(helper, SECOND_GENERATOR);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertTripped(helper, second[0], true, "as an empty generator");
                            second[0].setItem(0, new ItemStack(Items.COAL));
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> assertRestarted(helper, lab, second[0], "after it got coal"))
                .thenSucceed();
    }

    /**
     * Refuelling an empty tripped generator starts the network again (fix round 1): the running
     * starter lab, the second paddock and a second Basic Generator with no fuel; the network trips
     * at 280 FE per tick against 200. Once the empty generator gets coal, within two ticks neither
     * generator is tripped and the network is powered.
     */
    public static void refuellingAnEmptyTrippedGeneratorStartsTheNetworkAgain(
            GameTestHelper helper) {
        Lab lab = placeRunningLab(helper, 1);
        GeneratorBlockEntity second = placeGenerator(helper, SECOND_GENERATOR);
        placeSecondPaddock(helper);

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertTripped(
                                    helper, lab.generator, true, "with one fuelled generator");
                            assertTripped(helper, second, true, "with no fuel");
                            helper.assertFalse(second.hasFuel(), "the empty generator has fuel");
                            second.setItem(0, new ItemStack(Items.COAL));
                        })
                .thenExecuteAfter(
                        JOIN_TICKS, () -> assertRestarted(helper, lab, second, "after the refuel"))
                .thenSucceed();
    }

    /**
     * Taking the fuel of a tripped generator ends the overload (fix round 1, plan decision 24): a
     * Basic Generator that is tripped with one unlit coal in its slot, as a chunk saved while it
     * was tripped loads, beside a consumer that draws more than its output. Once the coal is taken
     * out, no generator of the network has fuel: within two ticks the generator is no longer
     * tripped and the network's supply is 0.
     */
    public static void takingTheFuelOfATrippedGeneratorEndsTheOverload(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        GeneratorBlockEntity generator = placeGenerator(helper, generatorPos);
        generator.setItem(0, new ItemStack(Items.COAL));
        generator.setTripped(true);
        placeConsumer(helper, generatorPos.east())
                .setRatedDrawFePerTick(
                        NublarConfig.basicOutputFePerTick()
                                + TestConsumerBlockEntity.DRAW_FE_PER_TICK);

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertTripped(helper, generator, true, "with its coal unlit");
                            helper.assertValueEqual(
                                    generator.burnTicksLeft(),
                                    0,
                                    "the burn ticks left of the tripped generator");
                            generator.removeItem(0, 1);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertTripped(helper, generator, false, "after its coal was taken");
                            helper.assertValueEqual(
                                    networkAt(helper, generatorPos).supplyFePerTick(),
                                    0,
                                    "the supply with no fuel");
                        })
                .thenSucceed();
    }

    /**
     * The Creative Generator never trips (plan Task 4; final fix pass): it stands at the west end
     * of a run of ten conduits with thirty consumers, 300 FE per tick against its 256. For 20 ticks
     * it is not tripped and the network is powered. The consumers take its whole rated output at
     * each tick, each of them a share, and a client's hover box says "Burning", not "Overload".
     */
    public static void aCreativeGeneratorNeverTrips(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(1, FLOOR_Y, 2);
        helper.setBlock(generatorPos, BlockInit.CREATIVE_GENERATOR.get());
        GeneratorBlockEntity generator =
                helper.getBlockEntity(generatorPos, GeneratorBlockEntity.class);
        PowerNetworkGameTests.placeRun(helper, generatorPos.east(), CREATIVE_RUN_LENGTH);
        TestConsumerBlockEntity[] consumers = new TestConsumerBlockEntity[3 * CREATIVE_RUN_LENGTH];
        for (int i = 0; i < CREATIVE_RUN_LENGTH; i++) {
            BlockPos conduit = generatorPos.east(i + 1);
            consumers[3 * i] = placeConsumer(helper, conduit.north());
            consumers[3 * i + 1] = placeConsumer(helper, conduit.south());
            consumers[3 * i + 2] = placeConsumer(helper, conduit.above());
        }
        long[] start = new long[consumers.length + 1];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            helper.assertTrue(
                                    networkAt(helper, generatorPos).demandFePerTick()
                                            > generator.ratedOutputFePerTick(),
                                    "the consumers draw no more than the Creative Generator gives");
                            readReceived(consumers, start);
                            start[consumers.length] = helper.getTick();
                        })
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertTripped(helper, generator, false, "as the Creative Generator");
                            helper.assertTrue(
                                    networkAt(helper, generatorPos).isPowered(),
                                    "the Creative Generator's network is not powered");
                        })
                .thenExecute(() -> {
                    long[] now = new long[consumers.length + 1];
                    readReceived(consumers, now);
                    long taken = 0L;
                    for (int i = 0; i < consumers.length; i++) {
                        helper.assertTrue(now[i] > start[i], "consumer " + i + " took no share");
                        taken += now[i] - start[i];
                    }
                    helper.assertValueEqual(
                            taken,
                            (helper.getTick() - start[consumers.length])
                                    * generator.ratedOutputFePerTick(),
                            "FE that the consumers took from the Creative Generator");
                    assertClientState(helper, generator, GeneratorBlockEntity.BURNING_KEY);
                })
                .thenSucceed();
    }

    /** Returns the lab's demand with the second paddock: 280 FE per tick at the defaults. */
    private static int paddockLabDemand(Lab lab) {
        return lab.demandFePerTick() + PADDOCK * TestConsumerBlockEntity.DRAW_FE_PER_TICK;
    }

    /** Reads what each consumer took so far, its energy plus what it drained, into {@code into}. */
    private static void readReceived(TestConsumerBlockEntity[] consumers, long[] into) {
        for (int i = 0; i < consumers.length; i++) {
            into[i] = consumers[i].energyFe() + consumers[i].drainedFe();
        }
    }

    /** Places the second paddock: ten consumers on top of the lab's conduit run. */
    private static TestConsumerBlockEntity[] placeSecondPaddock(GameTestHelper helper) {
        TestConsumerBlockEntity[] paddock = new TestConsumerBlockEntity[PADDOCK];
        for (int i = 0; i < PADDOCK; i++) {
            paddock[i] = placeConsumer(helper, Lab.RUN_START.east(i).above());
        }
        return paddock;
    }

    private static void removeSecondPaddock(GameTestHelper helper) {
        for (int i = 0; i < PADDOCK; i++) {
            helper.setBlock(Lab.RUN_START.east(i).above(), Blocks.AIR);
        }
    }

    /** Reads what each consumer of both groups took so far: its energy plus what it drained. */
    private static void readReceived(
            TestConsumerBlockEntity[] lab, TestConsumerBlockEntity[] paddock, long[] into) {
        for (int i = 0; i < lab.length; i++) {
            into[i] = lab[i].energyFe() + lab[i].drainedFe();
        }
        for (int i = 0; i < paddock.length; i++) {
            into[lab.length + i] = paddock[i].energyFe() + paddock[i].drainedFe();
        }
    }

    /**
     * Notes one tick of the flicker test: a flip when the network's version rose since the last
     * tick, and the length of the current unpowered run.
     *
     * @param watch the last version seen, the first tick of the current unpowered run (-1 while
     *     powered) and the longest unpowered run so far
     */
    private static void noteFlip(
            long tick, PowerNetwork network, LongArrayList flips, long[] watch) {
        if (network.version() != watch[0]) {
            watch[0] = network.version();
            flips.add(tick);
        }
        if (network.isPowered()) {
            watch[1] = -1L;
            return;
        }
        if (watch[1] < 0L) {
            watch[1] = tick;
        }
        watch[2] = Math.max(watch[2], tick - watch[1] + 1);
    }

    /**
     * Fails unless the flips are at least 3, no 100 ticks hold more than 4 of them, and the longest
     * unpowered run lasted the guard's hold.
     */
    private static void assertNoFlicker(
            GameTestHelper helper, LongArrayList flips, long longestUnpowered) {
        helper.assertTrue(
                flips.size() >= FlickerGuard.FLIPS_TO_HOLD - 1,
                "the load that crosses the limit made only the flips " + flips);
        for (int i = 0; i + FlickerGuard.FLIPS_TO_HOLD < flips.size(); i++) {
            helper.assertTrue(
                    flips.getLong(i + FlickerGuard.FLIPS_TO_HOLD) - flips.getLong(i)
                            >= FlickerGuard.WINDOW_TICKS,
                    "more than "
                            + FlickerGuard.FLIPS_TO_HOLD
                            + " flips in "
                            + FlickerGuard.WINDOW_TICKS
                            + " ticks: flips at "
                            + flips);
        }
        helper.assertTrue(
                longestUnpowered >= FlickerGuard.HOLD_TICKS,
                "the longest unpowered run lasted "
                        + longestUnpowered
                        + " ticks, not the hold; flips at "
                        + flips);
    }

    /**
     * Fails unless the lab's network has the supply of two generators, neither the lab's generator
     * nor {@code second} is tripped, and the network is powered.
     */
    private static void assertRestarted(
            GameTestHelper helper, Lab lab, GeneratorBlockEntity second, String when) {
        PowerNetwork network = lab.network(helper);
        helper.assertValueEqual(
                network.supplyFePerTick(),
                2 * NublarConfig.basicOutputFePerTick(),
                "the supply of two generators " + when);
        assertTripped(helper, lab.generator, false, when);
        assertTripped(helper, second, false, "as the second generator " + when);
        helper.assertTrue(network.isPowered(), "the network is not powered " + when);
    }
}
