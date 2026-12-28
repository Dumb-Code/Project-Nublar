package net.dumbcode.projectnublar.gametest.machine;

import java.util.function.Consumer;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.gametest.machine.SequencerPipeGameTests.Pipe;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

/** Checks the loader's item transfers at each face and without a face. */
public final class MachinePipeGameTests {
    private static final BlockPos MASTER = new BlockPos(5, MachineFrameworkGameTests.FLOOR_Y, 5);

    private MachinePipeGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks the input and output slots, including both states of each water slot. */
    public static void theMachinesOwnInputsGoInAndItsOutputComesOut(
            GameTestHelper helper, Pipe pipe) {
        var processor = ProcessorFixtures.place(helper, MASTER);
        var sequencer = SequencerGameTests.placeAssembled(helper, MASTER.east(6));
        var printer = EggPrinterFixtures.place(helper, MASTER.south(6));
        eachSide(helper, pipe, processor, MachinePipeGameTests::processorTransfers);
        eachSide(helper, pipe, sequencer, MachinePipeGameTests::sequencerTransfers);
        eachSide(helper, pipe, printer, MachinePipeGameTests::printerTransfers);
        helper.succeed();
    }

    private static void processorTransfers(Port port) {
        port.insert(ProcessorBlockEntity.SLOT_INPUT, new ItemStack(ItemInit.AMBER_ITEM.get()));
        port.insert(ProcessorBlockEntity.SLOT_FILTER, new ItemStack(ItemInit.IRON_FILTER.get()));
        port.insert(
                ProcessorBlockEntity.SLOT_TEST_TUBE, new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        port.water(ProcessorBlockEntity.SLOT_WATER);
        for (int i = 0; i < ProcessorBlockEntity.OUTPUT_SLOT_COUNT; i++) {
            port.extract(ProcessorBlockEntity.OUTPUT_SLOT_START + i, SequencerMachine.rigSample());
        }
        port.machine.clearContent();
    }

    private static void sequencerTransfers(Port port) {
        port.insert(SequencerMachine.SLOT_STORAGE, new ItemStack(ItemInit.SSD.get()));
        port.insert(SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigSample());
        port.insert(SequencerMachine.SLOT_BONE_MATTER, new ItemStack(Items.BONE_MEAL));
        port.insert(SequencerMachine.SLOT_SUGAR, new ItemStack(Items.SUGAR));
        port.insert(SequencerMachine.SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES));
        port.insert(SequencerMachine.SLOT_EMBRYO_INPUT, SequencerGameTests.birdEmbryos(1));
        port.water(SequencerMachine.SLOT_WATER);
        port.extract(
                SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        port.extract(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, EggPrinterFixtures.syringe());
        port.machine.clearContent();
    }

    private static void printerTransfers(Port port) {
        port.insert(EggPrinterMachine.SLOT_SYRINGE, EggPrinterFixtures.syringe());
        port.insert(EggPrinterMachine.SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL));
        port.extract(EggPrinterMachine.SLOT_EGG_OUTPUT, IncubatorFixtures.rexEgg());
        port.extract(EggPrinterMachine.SLOT_SYRINGE_OUTPUT, new ItemStack(ItemInit.SYRINGE.get()));
        port.machine.clearContent();
    }

    /** Checks that pipes cannot install upgrades or remove them or the inputs during a run. */
    public static void aChipATankUpgradeAndTheInputOfARunStay(GameTestHelper helper, Pipe pipe) {
        var processor = ProcessorFixtures.place(helper, MASTER);
        var sequencer = SequencerGameTests.placeAssembled(helper, MASTER.east(6));
        var printer = EggPrinterFixtures.place(helper, MASTER.south(6));
        checkRun(
                helper,
                pipe,
                processor,
                ProcessorBlockEntity.SLOT_CHIP_UPGRADE,
                ProcessorBlockEntity.SLOT_TANK_UPGRADE,
                ProcessorBlockEntity.SLOT_INPUT);
        checkRun(
                helper,
                pipe,
                sequencer,
                SequencerMachine.SLOT_CHIP,
                SequencerMachine.SLOT_TANK,
                SequencerMachine.SLOT_DNA_INPUT);
        checkRun(
                helper,
                pipe,
                printer,
                EggPrinterMachine.SLOT_CHIP,
                EggPrinterMachine.SLOT_SENSOR,
                EggPrinterMachine.SLOT_SYRINGE);
        eachSide(helper, pipe, sequencer, port -> port.keeps(SequencerMachine.SLOT_STORAGE));
        helper.succeed();
    }

    private static void checkRun(
            GameTestHelper helper,
            Pipe pipe,
            MachineBlockEntity machine,
            int chip,
            int upgrade,
            int input) {
        var chipStack = new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get());
        var other =
                new ItemStack(
                        machine instanceof EggPrinterBlockEntity
                                ? ItemInit.LEVELING_SENSOR.get()
                                : ItemInit.GOLD_TANK_UPGRADE.get());
        machine.definition().rig().accept(machine);
        var sample = machine.getItem(input).copyWithCount(1);
        machine.setItem(input, ItemStack.EMPTY);
        eachSide(
                helper,
                pipe,
                machine,
                port -> {
                    port.insert(input, sample);
                    machine.setItem(input, ItemStack.EMPTY);
                });
        eachSide(
                helper,
                pipe,
                machine,
                port -> {
                    port.refuses(chip, chipStack);
                    port.refuses(upgrade, other);
                });
        machine.setItem(input, sample);
        machine.setItem(chip, chipStack);
        machine.setItem(upgrade, other);
        AllowedTick.allow(machine, helper.getLevel());
        MachineBlockEntity.serverTick(
                helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
        var task = machine.tasks().getFirst();
        helper.assertTrue(
                task.progressTicks() > 0, "run did not start at " + machine.getBlockPos());
        int progress = task.progressTicks();
        eachSide(
                helper,
                pipe,
                machine,
                port -> {
                    port.keeps(chip);
                    port.keeps(upgrade);
                    port.keeps(input);
                });
        helper.assertValueEqual(task.progressTicks(), progress, "work after refused transfers");
    }

    /** Checks both halves of a cancelled exchange, then commits the same exchange. */
    public static void aTransferThatIsTakenBackChangesNothing(GameTestHelper helper, Pipe pipe) {
        var processor = ProcessorFixtures.place(helper, MASTER);
        var sequencer = SequencerGameTests.placeAssembled(helper, MASTER.east(6));
        var printer = EggPrinterFixtures.place(helper, MASTER.south(6));
        eachSide(
                helper,
                pipe,
                processor,
                port ->
                        port.exchange(
                                ProcessorBlockEntity.OUTPUT_SLOT_START,
                                SequencerMachine.rigSample(),
                                ProcessorBlockEntity.SLOT_INPUT,
                                new ItemStack(ItemInit.AMBER_ITEM.get())));
        eachSide(
                helper,
                pipe,
                sequencer,
                port ->
                        port.exchange(
                                SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                                new ItemStack(ItemInit.TEST_TUBE_ITEM.get()),
                                SequencerMachine.SLOT_DNA_INPUT,
                                SequencerMachine.rigSample()));
        eachSide(
                helper,
                pipe,
                printer,
                port ->
                        port.exchange(
                                EggPrinterMachine.SLOT_EGG_OUTPUT, IncubatorFixtures.rexEgg(),
                                EggPrinterMachine.SLOT_SYRINGE, EggPrinterFixtures.syringe()));
        helper.succeed();
    }

    /** Checks that the Incubator accepts leaves and keeps the leaves, egg and upgrades. */
    public static void theIncubatorTakesPlantMatterFromAPipeAndGivesNothingOut(
            GameTestHelper helper, Pipe pipe) {
        var incubator = IncubatorFixtures.place(helper, MASTER);
        IncubatorFixtures.putEgg(helper, incubator);
        IncubatorFixtures.bulb(incubator, new ItemStack(ItemInit.WARM_BULB.get()));
        IncubatorFixtures.container(
                incubator, new ItemStack(ItemInit.SMALL_CONTAINER_UPGRADE.get()));
        eachSide(helper, pipe, incubator, MachinePipeGameTests::incubatorTransfers);
        helper.succeed();
    }

    private static void incubatorTransfers(Port port) {
        port.insert(IncubatorMachine.SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES));
        port.keeps(IncubatorMachine.SLOT_PLANT_MATTER);
        port.keeps(IncubatorMachine.SLOT_FIRST_EGG);
        port.keeps(IncubatorMachine.SLOT_BULB);
        port.keeps(IncubatorMachine.SLOT_CONTAINER);
        port.machine.setItem(IncubatorMachine.SLOT_PLANT_MATTER, ItemStack.EMPTY);
    }

    private static void eachSide(
            GameTestHelper helper, Pipe pipe, MachineBlockEntity machine, Consumer<Port> check) {
        for (Direction side : Direction.values()) {
            check.accept(new Port(helper, pipe, machine, side));
        }
        check.accept(new Port(helper, pipe, machine, null));
    }

    private record Port(
            GameTestHelper helper,
            Pipe pipe,
            MachineBlockEntity machine,
            @Nullable Direction side) {
        private String where(int slot) {
            return "slot " + slot + " at " + machine.getBlockPos() + " through " + side;
        }

        private int move(ItemStack take, ItemStack put, boolean commit) {
            return pipe.move(helper.getLevel(), machine.getBlockPos(), side, take, put, commit);
        }

        private void check(int slot, ItemStack expected) {
            var actual = machine.getItem(slot);
            helper.assertTrue(
                    ItemStack.matches(actual, expected),
                    where(slot) + " holds " + actual + ", expected " + expected);
        }

        private void insert(int slot, ItemStack stack) {
            helper.assertValueEqual(move(ItemStack.EMPTY, stack, true), 1, "insert " + where(slot));
            check(slot, stack);
        }

        private void extract(int slot, ItemStack stack) {
            machine.setItem(slot, stack.copy());
            helper.assertValueEqual(
                    move(stack, ItemStack.EMPTY, true), 1, "extract " + where(slot));
            check(slot, ItemStack.EMPTY);
        }

        private void water(int slot) {
            insert(slot, new ItemStack(Items.WATER_BUCKET));
            keeps(slot);
            extract(slot, new ItemStack(Items.BUCKET));
        }

        private void refuses(int slot, ItemStack upgrade) {
            helper.assertTrue(
                    machine.canPlaceItem(slot, upgrade), "invalid upgrade " + where(slot));
            helper.assertValueEqual(
                    move(ItemStack.EMPTY, upgrade, true), 0, "insert " + where(slot));
            check(slot, ItemStack.EMPTY);
        }

        private void keeps(int slot) {
            ItemStack before = machine.getItem(slot).copy();
            helper.assertFalse(before.isEmpty(), "empty " + where(slot));
            helper.assertValueEqual(
                    move(before, ItemStack.EMPTY, true), 0, "extract " + where(slot));
            check(slot, before);
        }

        private void exchange(int output, ItemStack take, int input, ItemStack put) {
            machine.setItem(output, take.copy());
            helper.assertValueEqual(move(take, put, false), 2, "trial " + where(output));
            check(output, take);
            check(input, ItemStack.EMPTY);
            helper.assertValueEqual(move(take, put, true), 2, "commit " + where(output));
            check(output, ItemStack.EMPTY);
            check(input, put);
            keeps(input);
            machine.setItem(input, ItemStack.EMPTY);
        }
    }
}
