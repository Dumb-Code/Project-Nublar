package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.networkAt;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeConsumer;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeGenerator;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import java.util.ArrayList;
import java.util.List;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.GeneratorBlock;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.GeneratorGameTests;
import net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.Lab;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.power.PowerNetwork;
import net.dumbcode.projectnublar.power.rule.FlickerGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * GameTests of overload, the flicker guard and the generator's hover lines (F1.11 Task 6). Too much
 * demand trips every generator on a network: a tripped generator burns nothing, keeps its fuel and
 * sends nothing, and the network starts again when the supply covers the demand. Only generators
 * that are switched on and have fuel count as supply. A network whose load crosses the limit again
 * and again flips at most 4 times in 100 ticks, then stays unpowered for 100 ticks. The hover box
 * shows the state, the network's load and the fuel time from synced values. Every test uses the
 * herd arena template and {@code minecraft:default} with the default config, except {@code
 * overloadtripsoffsharesthesupply}, whose own environment sets {@code power.overload_trips} to
 * false. {@link PowerTestInit} registers the bodies, and {@code ModGameTestProvider} writes their
 * test instances.
 *
 * <p>A value that a test reads at its tick {@code t} is the state after the level's tick {@code t}
 * (see {@link PowerFlowGameTests}). A change that a test makes at tick {@code t} reaches the
 * network at the level's tick {@code t + 1}, and a generator syncs it at its tick {@code t + 2}. A
 * test that checks what a client shows reads the lines of a second generator that loads the first
 * one's update tag, as a client does.
 *
 * <p>Many tests run the starter lab ({@link Lab}, 180 FE per tick) and add a second paddock of ten
 * consumers above its conduit run, 280 FE per tick in all (backlog F1.11, "Balance"). A second
 * generator stands at the east end of the run.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 220 for {@code
 * anetworkatitslimitdoesnotflipeverytick} (3 + 200 ticks); 140 for {@code
 * thefuellinecountsthelititemandtheslot} (22 + 100 + 2 ticks); 60 for {@code
 * thehoverloadlinefollowsthenetwork} (23 + 22 ticks); 20 for {@code
 * thehoverstateofanoffgeneratorisoff} (3 + 2 ticks); 40 for the others (at most 3 + 2 + 20 ticks).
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

    /** The ticks over which a steady burn must send no block update (plan, Task 6). */
    private static final int FUEL_WATCH_TICKS = 100;

    /** The burn ticks left of the lit coal in the fuel line test (plan, Task 6). */
    private static final int LIT_BURN_TICKS_LEFT = 1000;

    /** The coal in the slot in the fuel line test (plan, Task 6). */
    private static final int COAL_IN_SLOT = 2;

    /** The furnace burn time of one coal. */
    private static final int COAL_BURN_TICKS = 1600;

    /** The hover line with the state. */
    private static final int STATE_LINE = 1;

    /** The hover line with the network's load. */
    private static final int LOAD_LINE = 2;

    /** The RGB part of a colour; a component's colour keeps only it. */
    private static final int RGB_MASK = 0xFF_FFFF;

    /** The update tag key of the game time at which the burning fuel ends. */
    private static final String FUEL_END_TAG = "synced_fuel_end_game_time";

    /** The update tag key of the burn time held while nothing burns. */
    private static final String FUEL_TICKS_LEFT_TAG = "synced_fuel_ticks_left";

    /** The update tag key of the synced burning flag. */
    private static final String BURNING_TAG = "synced_burning";

    /** Where the second generator stands: at the east end of the lab's conduit run. */
    private static final BlockPos SECOND_GENERATOR = Lab.RUN_START.east(Lab.RUN_LENGTH);

    private PowerOverloadGameTests() {
        throw new AssertionError("No instances");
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

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, false, "with the starter lab");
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
     * network is powered; the generator keeps nothing, so it gives out all it makes; and each of
     * the twenty consumers takes energy.
     */
    public static void overloadTripsOffSharesTheSupply(GameTestHelper helper) {
        Lab lab = Lab.place(helper);
        lab.generator.setItem(0, new ItemStack(Items.COAL));
        lab.fillMachines(LAB_COBBLESTONE);
        TestConsumerBlockEntity[] paddock = placeSecondPaddock(helper);
        long[] received = new long[2 * PADDOCK];

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS, () -> readReceived(lab.consumers, paddock, received))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertTripped(helper, lab.generator, false, "with trips off");
                            helper.assertTrue(
                                    lab.network(helper).isPowered(),
                                    "the network with trips off is not powered");
                            helper.assertValueEqual(
                                    lab.generator.getEnergyStorage().getEnergy(),
                                    0,
                                    "FE that the generator kept under a load above its output");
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
     * The hover load line follows the network: after 20 ticks the running starter lab's generator
     * shows "Load: 180 / 200 FE/t" (the synced numbers); one more consumer makes it show 190 within
     * the next 20 ticks.
     */
    public static void theHoverLoadLineFollowsTheNetwork(GameTestHelper helper) {
        Lab lab = placeRunningLab(helper, 1);
        int output = NublarConfig.basicOutputFePerTick();

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS + PowerNetwork.LOAD_REFRESH_TICKS,
                        () -> {
                            assertClientLoad(helper, lab.generator, lab.demandFePerTick(), output);
                            placeConsumer(helper, Lab.RUN_START.above());
                        })
                .thenExecuteAfter(
                        JOIN_TICKS + PowerNetwork.LOAD_REFRESH_TICKS,
                        () ->
                                assertClientLoad(
                                        helper,
                                        lab.generator,
                                        lab.demandFePerTick()
                                                + TestConsumerBlockEntity.DRAW_FE_PER_TICK,
                                        output))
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

        helper.startSequence()
                .thenExecuteAfter(SETTLE_TICKS, () -> lab.generator.setSwitchedOn(false))
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () ->
                                assertClientState(
                                        helper, lab.generator, GeneratorBlockEntity.OFF_KEY))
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
     * The hover state of an off generator is "Off" (the synced flag): a burning Basic Generator
     * shows "Burning"; switched off, it shows "Off", and its synced fuel time is the burn time it
     * holds, paused, with no end time.
     */
    public static void theHoverStateOfAnOffGeneratorIsOff(GameTestHelper helper) {
        GeneratorBlockEntity generator = placeGenerator(helper, new BlockPos(2, FLOOR_Y, 2));
        generator.setItem(0, new ItemStack(Items.COAL));

        helper.startSequence()
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            assertClientState(helper, generator, GeneratorBlockEntity.BURNING_KEY);
                            generator.setSwitchedOn(false);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertClientState(helper, generator, GeneratorBlockEntity.OFF_KEY);
                            assertPausedFuel(helper, generator, "switched off");
                        })
                .thenSucceed();
    }

    /**
     * The fuel line counts the lit item and the slot (plan decision 21): a Basic Generator with a
     * full buffer, one lit coal with 1,000 burn ticks left and two coal in the slot. Its synced end
     * time is the setup's game time plus 4,200 ticks (1,000 + 2 x 1,600), and over the next 100
     * ticks it stays so and the generator sends no block update. Then a consumer that draws more
     * than the generator's output trips it, and it syncs the paused time left, with no end time.
     */
    public static void theFuelLineCountsTheLitItemAndTheSlot(GameTestHelper helper) {
        BlockPos generatorPos = new BlockPos(2, FLOOR_Y, 2);
        GeneratorBlockEntity generator = placeGenerator(helper, generatorPos);
        EnergyStorage buffer = generator.getEnergyStorage();
        buffer.setEnergy(buffer.getCapacity());
        generator.setItem(0, new ItemStack(Items.COAL, COAL_IN_SLOT));
        long setupTime = helper.getLevel().getGameTime();
        lightOneCoal(helper, generator, setupTime);
        long expectedEnd = setupTime + LIT_BURN_TICKS_LEFT + (long) COAL_IN_SLOT * COAL_BURN_TICKS;
        int[] updates = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS + PowerNetwork.LOAD_REFRESH_TICKS,
                        () -> {
                            assertFuelEnd(helper, generator, expectedEnd);
                            updates[0] = generator.blockUpdatesSent();
                        })
                .thenExecuteFor(
                        FUEL_WATCH_TICKS, () -> assertFuelEnd(helper, generator, expectedEnd))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            generator.blockUpdatesSent(),
                            updates[0],
                            "block updates of a generator that burns steadily");
                    placeConsumer(helper, generatorPos.east())
                            .setRatedDrawFePerTick(
                                    NublarConfig.basicOutputFePerTick()
                                            + TestConsumerBlockEntity.DRAW_FE_PER_TICK);
                })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            assertTripped(
                                    helper, generator, true, "by a consumer above its output");
                            assertPausedFuel(helper, generator, "tripped");
                        })
                .thenSucceed();
    }

    /**
     * Places the starter lab with {@code coal} coal in the generator, a full generator buffer and
     * cobblestone in each machine, so it runs at 180 FE per tick.
     */
    private static Lab placeRunningLab(GameTestHelper helper, int coal) {
        Lab lab = Lab.place(helper);
        lab.generator.setItem(0, new ItemStack(Items.COAL, coal));
        EnergyStorage buffer = lab.generator.getEnergyStorage();
        buffer.setEnergy(buffer.getCapacity());
        lab.fillMachines(LAB_COBBLESTONE);
        return lab;
    }

    /** Returns the lab's demand with the second paddock: 280 FE per tick at the defaults. */
    private static int paddockLabDemand(Lab lab) {
        return lab.demandFePerTick() + PADDOCK * TestConsumerBlockEntity.DRAW_FE_PER_TICK;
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
     * Makes the generator's slot coal lit with {@value #LIT_BURN_TICKS_LEFT} burn ticks left, as a
     * chunk load does: it saves the generator, sets the burn times in the save and loads it again.
     */
    private static void lightOneCoal(
            GameTestHelper helper, GeneratorBlockEntity generator, long gameTime) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        CompoundTag saved = generator.saveWithoutMetadata(registries);
        saved.putInt("burn_ticks_left", LIT_BURN_TICKS_LEFT);
        saved.putInt("lit_item_burn_ticks", COAL_BURN_TICKS);
        saved.putLong("last_burn_game_time", gameTime);
        try (ProblemReporter.ScopedCollector reporter =
                new ProblemReporter.ScopedCollector(generator.problemPath(), Constants.LOG)) {
            generator.loadWithComponents(TagValueInput.create(reporter, registries, saved));
        }
    }

    private static void assertTripped(
            GameTestHelper helper, GeneratorBlockEntity generator, boolean tripped, String when) {
        helper.assertValueEqual(generator.isTripped(), tripped, "the generator tripped " + when);
    }

    /** Fails unless the generator's update tag holds the burning flag and the fuel end time. */
    private static void assertFuelEnd(
            GameTestHelper helper, GeneratorBlockEntity generator, long expectedEnd) {
        CompoundTag tag = updateTag(helper, generator);
        helper.assertTrue(tag.getBooleanOr(BURNING_TAG, false), "no burning flag in " + tag);
        helper.assertValueEqual(
                tag.getLongOr(FUEL_END_TAG, -1L), expectedEnd, "the synced fuel end time");
    }

    /**
     * Fails unless the generator's update tag holds no burning flag, no end time, and the burn time
     * that it holds: the lit item's burn ticks left and the coal in its slot.
     */
    private static void assertPausedFuel(
            GameTestHelper helper, GeneratorBlockEntity generator, String when) {
        CompoundTag tag = updateTag(helper, generator);
        long held =
                generator.burnTicksLeft()
                        + (long) generator.getItem(0).getCount() * COAL_BURN_TICKS;
        helper.assertTrue(held > 0, "the generator holds no fuel " + when);
        helper.assertFalse(tag.getBooleanOr(BURNING_TAG, true), "a burning flag in " + tag);
        helper.assertValueEqual(
                tag.getLongOr(FUEL_END_TAG, -1L), 0L, "the synced fuel end time " + when);
        helper.assertValueEqual(
                tag.getLongOr(FUEL_TICKS_LEFT_TAG, -1L), held, "the synced fuel time " + when);
    }

    /**
     * Fails unless a client's hover box of the generator says {@code stateKey}, in the fault colour
     * for "Overload".
     */
    private static void assertClientState(
            GameTestHelper helper, GeneratorBlockEntity generator, String stateKey) {
        List<Component> lines = clientLines(helper, generator);
        Component state = lines.get(STATE_LINE);
        helper.assertTrue(
                isKey(state, stateKey), "the state line is " + state + ", not " + stateKey);
        if (GeneratorBlockEntity.OVERLOAD_KEY.equals(stateKey)) {
            TextColor colour = state.getStyle().getColor();
            helper.assertTrue(
                    colour != null
                            && colour.getValue() == (HoverInfoProvider.FAULT_COLOUR & RGB_MASK),
                    "the \"Overload\" line has the colour " + colour);
        }
    }

    /**
     * Fails unless a client's hover box of the generator shows the load {@code demand / supply}.
     */
    private static void assertClientLoad(
            GameTestHelper helper, GeneratorBlockEntity generator, int demand, int supply) {
        Component load = clientLines(helper, generator).get(LOAD_LINE);
        helper.assertTrue(
                isKey(load, GeneratorBlockEntity.LOAD_KEY)
                        && load.getContents() instanceof TranslatableContents text
                        && text.getArgs().length == 2
                        && text.getArgs()[0].equals(demand)
                        && text.getArgs()[1].equals(supply),
                "the load line is " + load + ", not " + demand + " / " + supply);
    }

    /** Returns the hover lines of a second generator that loaded the generator's update tag. */
    private static List<Component> clientLines(
            GameTestHelper helper, GeneratorBlockEntity generator) {
        GeneratorBlockEntity client =
                GeneratorGameTests.loadCopy(helper, generator, updateTag(helper, generator));
        List<Component> lines = new ArrayList<>();
        client.addHoverLines(lines::add, helper.getLevel().getGameTime());
        return lines;
    }

    private static CompoundTag updateTag(GameTestHelper helper, GeneratorBlockEntity generator) {
        return generator.getUpdateTag(helper.getLevel().registryAccess());
    }

    private static boolean isKey(Component line, String key) {
        return line.getContents() instanceof TranslatableContents text && text.getKey().equals(key);
    }
}
