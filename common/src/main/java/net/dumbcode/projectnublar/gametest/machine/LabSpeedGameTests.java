package net.dumbcode.projectnublar.gametest.machine;

import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorMenu;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Runs the same lab at four speeds, each in its own config batch. Each batch checks both the
 * duration and the cost of every job, first without upgrades and then with the fastest survival
 * upgrades. The expected costs are for one run at normal speed.
 */
public final class LabSpeedGameTests {
    private static final BlockPos MASTER = new BlockPos(5, 1, 4);
    private static final String SPEED = "machines.speed_factor";
    private static final String RATE = "incubation.plant_matter_per_minute";

    private LabSpeedGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks the times, costs and half supply at half speed. */
    public static void eachMachineEndsARunInItsTimeDividedByTheFactor(GameTestHelper helper) {
        checkLab(helper, 0.5);
    }

    /** Checks the same runs at one and a half times normal speed, including half FE rounding. */
    public static void eachMachineUsesTheSameEnergyPerRun(GameTestHelper helper) {
        checkLab(helper, 1.5);
    }

    /** Checks the same runs at double speed, including the last tick of plant matter use. */
    public static void theIncubatorUsesTheSamePlantMatterPerRun(GameTestHelper helper) {
        checkLab(helper, 2.0);
    }

    /** Checks the reference runs and the effect of a half supply at normal speed. */
    public static void withTooLittlePowerAMachineSlowsDownAsBefore(GameTestHelper helper) {
        checkLab(helper, 1.0);
    }

    private static void checkLab(GameTestHelper helper, double factor) {
        helper.assertValueEqual(NublarConfig.labSpeed(), factor, "batch speed");
        var settings =
                List.of(
                        new CommonConfigTestEnvironment("sequencer.drive_seconds.hard_drive", 3),
                        new CommonConfigTestEnvironment("sequencer.synthesis_minutes.base", 2),
                        new CommonConfigTestEnvironment("sequencer.synthesis_minutes.diamond", 1),
                        new CommonConfigTestEnvironment("printer.minutes.base", 2),
                        new CommonConfigTestEnvironment("printer.minutes.diamond", 1));
        int[] before = new int[settings.size()];
        int applied = 0;
        try {
            for (var setting : settings) {
                before[applied] = setting.setup(helper.getLevel());
                applied++;
            }
            IncubatorFixtures.withServerValues(
                    Map.of(
                            "processor.base_run_time_ticks",
                            48,
                            "processor.run_time_ticks.diamond",
                            24,
                            "incubation.minutes",
                            1,
                            "incubation.bulb_scale.base",
                            0.1,
                            "incubation.bulb_scale.hot",
                            0.05,
                            RATE,
                            201),
                    () -> {
                        checkTier(helper, MASTER, factor, false);
                        checkTier(helper, MASTER.east(9), factor, true);
                    });
        } finally {
            for (int i = applied - 1; i >= 0; i--) {
                settings.get(i).teardown(helper.getLevel(), before[i]);
            }
        }
        helper.succeed();
    }

    private static void checkTier(
            GameTestHelper helper, BlockPos pos, double factor, boolean upgraded) {
        var processor = processor(helper, pos);
        processor.setItem(ProcessorBlockEntity.SLOT_CHIP_UPGRADE, chip(upgraded));
        run(
                helper,
                processor,
                () -> processor.waterMb() < 2000,
                (int) ((upgraded ? 24 : 48) / factor),
                upgraded ? 1104 : 960);
        // The rig has enough inputs for another run. Only every second tick can be paid.
        int draw = (int) ((upgraded ? 46 : 20) * factor);
        var buffer = processor.getEnergyStorage();
        buffer.setEnergy(0);
        for (int i = 0; i < 8; i++) {
            buffer.fill(i % 2 == 0 ? draw / 2 : draw - draw / 2, false);
            tick(helper, processor);
            helper.assertValueEqual(
                    ProcessorFixtures.progress(processor), (i + 1) / 2, "half supply");
        }

        var sequencer = SequencerGameTests.placeAssembled(helper, pos.south(5));
        SequencerMachine.rigSynthesis(sequencer);
        sequencer.setItem(SequencerMachine.SLOT_CHIP, chip(upgraded));
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigOtherSample());
        run(
                helper,
                sequencer,
                () -> sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty(),
                (int) (60 / factor),
                1200);
        tick(helper, sequencer);
        helper.assertTrue(sequencer.beginSynthesis(null), "synthesis did not start");
        int ticks = (int) ((upgraded ? 1200 : 2400) / factor);
        run(
                helper,
                sequencer,
                () -> !sequencer.isSynthesizing(),
                ticks,
                upgraded ? 138_000 : 48_000);
        helper.assertFalse(
                sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT).isEmpty(), "no result");

        var printer = EggPrinterFixtures.ready(helper, pos.south(10), 1);
        printer.setItem(EggPrinterMachine.SLOT_CHIP, chip(upgraded));
        run(
                helper,
                printer,
                () -> !printer.getItem(EggPrinterMachine.SLOT_EGG_OUTPUT).isEmpty(),
                ticks,
                upgraded ? 69_600 : 48_000);

        var incubator = IncubatorFixtures.ready(helper, pos.south(15));
        if (upgraded) {
            IncubatorFixtures.bulb(incubator, IncubatorFixtures.bulbs().get(3));
        }
        run(
                helper,
                incubator,
                () -> incubator.eggKind(0) == EggKind.READY,
                (int) ((upgraded ? 60 : 120) / factor),
                upgraded ? 2760 : 2400);
        helper.assertValueEqual(incubator.plantMatter(), upgraded ? 54 : 44, "plant matter left");
        helper.assertValueEqual(
                IncubatorFixtures.number(helper, incubator, "drain_milli"),
                upgraded ? 60_000 : 120_000,
                "use towards the next unit");
    }

    private static ItemStack chip(boolean upgraded) {
        return upgraded ? EggPrinterFixtures.chips().get(3) : ItemStack.EMPTY;
    }

    private static void run(
            GameTestHelper helper,
            MachineBlockEntity machine,
            BooleanSupplier finished,
            int ticks,
            int cost) {
        var buffer = machine.getEnergyStorage();
        int used = 0;
        int elapsed = 0;
        while (!finished.getAsBoolean() && elapsed <= ticks) {
            if (machine instanceof IncubatorBlockEntity) {
                // The bed counts use only once per world tick. A reload between manual ticks
                // also checks that a fractional unit survives each save.
                reload(helper, machine);
            }
            buffer.fill(buffer.getCapacity(), false);
            int before = buffer.getEnergy();
            tick(helper, machine);
            used += before - buffer.getEnergy();
            elapsed++;
        }
        String name = machine.definition().name();
        helper.assertTrue(finished.getAsBoolean(), name + " did not finish in " + ticks + " ticks");
        helper.assertValueEqual(elapsed, ticks, name + " ticks");
        helper.assertTrue(
                Math.abs(used - cost) * 20 <= cost,
                name + " used " + used + " FE, expected " + cost);
    }

    private static void reload(GameTestHelper helper, MachineBlockEntity machine) {
        var registries = helper.getLevel().registryAccess();
        var save = machine.saveWithFullMetadata(registries);
        // The load must restore the charge from the save, even above the new capacity.
        machine.getEnergyStorage().setEnergy(0);
        machine.loadWithComponents(
                TagValueInput.create(ProblemReporter.DISCARDING, registries, save));
    }

    private static ProcessorBlockEntity processor(GameTestHelper helper, BlockPos pos) {
        var machine = ProcessorFixtures.place(helper, pos);
        machine.definition().rig().accept(machine);
        return machine;
    }

    private static void tick(GameTestHelper helper, MachineBlockEntity machine) {
        AllowedTick.allow(machine, helper.getLevel());
        MachineBlockEntity.serverTick(
                helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
    }

    /** Begin needs all 1,150 FE and the first paid tick spends them. */
    public static void aSequencerAtFactor10PaysItsWholeDraw(GameTestHelper helper) {
        var machine = SequencerGameTests.placeAssembled(helper, MASTER);
        var buffer = machine.getEnergyStorage();
        helper.assertValueEqual(buffer.getEnergy(), 10_000, "creative charge");
        SequencerMachine.rigSynthesis(machine);
        machine.setItem(SequencerMachine.SLOT_CHIP, chip(true));
        buffer.setEnergy(1150);
        tick(helper, machine);
        helper.assertTrue(machine.canSynth(), "inputs and 1150 FE should permit Begin");
        buffer.setEnergy(1149);
        tick(helper, machine);
        helper.assertFalse(machine.beginSynthesis(null), "began one FE short");
        buffer.fill(1, false);
        tick(helper, machine);
        helper.assertTrue(machine.beginSynthesis(null), "did not begin with 1150 FE");
        tick(helper, machine);
        helper.assertValueEqual(buffer.getEnergy(), 0, "first payment");
        helper.assertValueEqual(
                machine.tasks().get(SequencerMachine.SYNTHESIS_TASK).progressTicks(),
                1,
                "paid tick");
        helper.succeed();
    }

    /** The update tag carries the full duration even when the menu reading stops at 32,767. */
    public static void aProcessorRunOf48000TicksShowsItsTimeLeft(GameTestHelper helper) {
        var machine = processor(helper, MASTER);
        tick(helper, machine);
        var client = new ProcessorBlockEntity(machine.getBlockPos(), machine.getBlockState());
        MachineFrameworkGameTests.assertUpdateTagRoundTrip(
                helper, machine, client, List.of(copy -> copy.clock(0)));
        var clock = client.clock(0);
        helper.assertValueEqual(clock.runTimeTicks(), 48_000, "whole run");
        helper.assertValueEqual(
                clock.runTimeTicks() - clock.ticksAt(clock.edgeGameTime()), 47_999, "time left");
        var player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        var menu = new ProcessorMenu(1, player.getInventory(), machine);
        helper.assertValueEqual(menu.ticksLeft(), (int) Short.MAX_VALUE, "short reading");

        var sequencer = SequencerGameTests.placeAssembled(helper, MASTER.east(9));
        SequencerMachine.rigSynthesis(sequencer);
        tick(helper, sequencer);
        helper.assertTrue(sequencer.beginSynthesis(null), "could not begin synthesis");
        tick(helper, sequencer);
        helper.assertValueEqual(
                sequencer.clock(SequencerMachine.SYNTHESIS_TASK).runTimeTicks(),
                120_000,
                "synthesis");
        helper.assertValueEqual(sequencer.finishRunsNow(), 1, "running synthesis");
        var data = sequencer.sequencerData();
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_SYNTH_TIME), (int) Short.MAX_VALUE, "progress");
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_MAX_SYNTH_TIME),
                (int) Short.MAX_VALUE,
                "duration");
        helper.succeed();
    }

    /** A double-speed run starts at half time. Turbo still sets both time and draw. */
    public static void theProcessorsTicksLeftHoldTheFactor(GameTestHelper helper) {
        var machine = processor(helper, MASTER);
        helper.assertValueEqual(machine.ticksLeft(), 2400, "before the first tick");
        tick(helper, machine);
        helper.assertValueEqual(machine.ticksLeft(), 2399, "after the first tick");
        boolean turbo = MachineTurbo.isOn();
        try {
            MachineTurbo.set(true);
            helper.assertValueEqual(machine.ticksLeft(), 20, "turbo time");
            helper.assertValueEqual(machine.powerDraw(), 20, "turbo draw");
        } finally {
            MachineTurbo.set(turbo);
        }
        helper.succeed();
    }

    /** Lowering the limit stops fills but each paid tick still draws from the saved surplus. */
    public static void energyAboveALoweredBufferStaysThroughASaveAndALoad(GameTestHelper helper) {
        var machine = SequencerGameTests.placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(machine);
        var buffer = machine.getEnergyStorage();
        buffer.setEnergy(0);
        helper.assertValueEqual(buffer.fill(12_000, true), 10_000, "simulated fill");
        helper.assertValueEqual(buffer.getEnergy(), 0, "simulation changed the charge");
        helper.assertValueEqual(buffer.fill(12_000, false), 10_000, "real fill");
        IncubatorFixtures.withServerValues(
                Map.of(SPEED, 1.0),
                () -> {
                    reload(helper, machine);
                    helper.assertValueEqual(buffer.getCapacity(), 1000, "new capacity");
                    helper.assertValueEqual(buffer.getEnergy(), 10_000, "stored FE");
                    helper.assertValueEqual(machine.roomFe(), 0, "room");
                    helper.assertValueEqual(buffer.fill(100, false), 0, "fill above capacity");
                    helper.assertValueEqual(
                            machine.menuData().get(MachineMenu.DATA_ENERGY_PER_MILLE), 1000, "bar");
                    tick(helper, machine);
                    helper.assertTrue(
                            machine.beginSynthesis(null), "surplus could not fund synthesis");
                    tick(helper, machine);
                    helper.assertValueEqual(buffer.getEnergy(), 9980, "surplus after one tick");
                });
        helper.succeed();
    }

    /** With an empty gauge a stack pays for 32 ticks at two units per tick. */
    public static void aStackOfPlantMatterPaysFor32TicksAtDoubleSpeed(GameTestHelper helper) {
        var bed = IncubatorFixtures.place(helper, MASTER);
        IncubatorFixtures.withServerValues(
                Map.of(SPEED, 2.0, RATE, 1200),
                () -> {
                    IncubatorFixtures.plantMatter(bed, 64);
                    IncubatorFixtures.putEgg(helper, bed);
                    for (int paid = 1; paid <= 32; paid++) {
                        // The bed counts once per world tick. Reload between manual ticks.
                        reload(helper, bed);
                        IncubatorFixtures.fillBuffer(bed);
                        tick(helper, bed);
                        IncubatorFixtures.assertProgress(helper, bed, 0, paid);
                        int inSlot = bed.getItem(IncubatorMachine.SLOT_PLANT_MATTER).getCount();
                        helper.assertValueEqual(
                                bed.plantMatter() + inSlot, 64 - 2 * paid, "plant matter left");
                    }
                    reload(helper, bed);
                    tick(helper, bed);
                    IncubatorFixtures.assertProgress(helper, bed, 0, 32);
                    helper.assertFalse(bed.tasks().getFirst().running(), "empty bed advanced");
                });
        helper.succeed();
    }

    /** The first two ticks take ten each. The last three units leave the bed empty. */
    public static void atTheTopPlantMatterRateAndFactor10EachTickTakes10Units(
            GameTestHelper helper) {
        var incubator = IncubatorFixtures.ready(helper, MASTER);
        IncubatorFixtures.withServerValues(
                Map.of(RATE, 1200),
                () -> {
                    IncubatorFixtures.setNumber(helper, incubator, "plant_matter", 23);
                    for (int left : List.of(13, 3, 0)) {
                        tick(helper, incubator);
                        helper.assertValueEqual(incubator.plantMatter(), left, "gauge");
                        if (left > 0) {
                            reload(helper, incubator);
                        }
                    }
                    tick(helper, incubator);
                    IncubatorFixtures.assertProgress(helper, incubator, 0, 3);
                    helper.assertFalse(
                            incubator.tasks().getFirst().running(), "empty bed advanced");
                    helper.assertValueEqual(
                            incubator.getEnergyStorage().getEnergy(), 400, "three payments");
                    // The third tick took the last three units. The next seven pay its balance.
                    reload(helper, incubator);
                    IncubatorFixtures.plantMatter(incubator, 7);
                    tick(helper, incubator);
                    IncubatorFixtures.assertProgress(helper, incubator, 0, 3);
                    helper.assertValueEqual(incubator.plantMatter(), 0, "unpaid balance");
                    helper.assertTrue(
                            incubator.getItem(IncubatorMachine.SLOT_PLANT_MATTER).isEmpty(),
                            "unspent balance");
                });
        helper.succeed();
    }

    /** A loader posts a server reload after the water cost changes in memory. */
    public static void processorReload(GameTestHelper helper, Runnable reload) {
        ModConfigSpec.IntValue cost =
                NublarConfig.SERVER_SPEC.getValues().get("processor.water_per_run_mb");
        int before = cost.getAsInt();
        try {
            cost.set(250);
            var machine = processor(helper, MASTER);
            machine.getFluidTank().setAmount(0, 200);
            tick(helper, machine);
            helper.assertValueEqual(machine.waterMb(), 200, "available water");
            helper.assertValueEqual(ProcessorFixtures.progress(machine), 0, "needs 250 mB");
            cost.set(200);
            tick(helper, machine);
            helper.assertValueEqual(ProcessorFixtures.progress(machine), 0, "before server reload");
            reload.run();
            tick(helper, machine);
            helper.assertValueEqual(ProcessorFixtures.progress(machine), 1, "after server reload");
        } finally {
            cost.set(before);
            reload.run();
        }
        helper.succeed();
    }

    /** A loader posts a common reload while a printer waits with eight units in the gauge. */
    public static void printerReload(GameTestHelper helper, Runnable reload) {
        ModConfigSpec.IntValue cost =
                NublarConfig.COMMON_SPEC.getValues().get("printer.bone_meal_per_egg");
        int before = cost.getAsInt();
        try {
            cost.set(16);
            var printer = EggPrinterFixtures.ready(helper, MASTER, 1);
            printer.setItem(EggPrinterMachine.SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, 8));
            tick(helper, printer);
            helper.assertValueEqual(printer.boneMeal(), 8, "available bone meal");
            helper.assertValueEqual(EggPrinterFixtures.progress(printer), 0, "needs 16 bone meal");
            cost.set(8);
            tick(helper, printer);
            helper.assertValueEqual(
                    EggPrinterFixtures.progress(printer), 0, "before common reload");
            reload.run();
            tick(helper, printer);
            helper.assertValueEqual(EggPrinterFixtures.progress(printer), 1, "after common reload");
        } finally {
            cost.set(before);
            reload.run();
        }
        helper.succeed();
    }

    /** An unchanged common file wakes a quiet machine for just one check. */
    public static void unchangedReload(GameTestHelper helper, Runnable reload) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        helper.startSequence()
                .thenExecuteAfter(
                        40,
                        () -> {
                            int checks = machine.edgeChecks();
                            tick(helper, machine);
                            helper.assertValueEqual(
                                    machine.edgeChecks(), checks, "machine was awake");
                            int loads = RuleReloads.count();
                            reload.run();
                            helper.assertValueEqual(RuleReloads.count(), loads + 1, "reload count");
                            tick(helper, machine);
                            tick(helper, machine);
                            helper.assertValueEqual(
                                    machine.edgeChecks(), checks + 1, "checks after reload");
                            helper.assertFalse(
                                    machine.tasks().getFirst().running(), "empty machine started");
                        })
                .thenSucceed();
    }
}
