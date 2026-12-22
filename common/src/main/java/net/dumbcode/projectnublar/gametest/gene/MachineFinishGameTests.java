package net.dumbcode.projectnublar.gametest.gene;

import java.util.OptionalInt;
import java.util.function.BooleanSupplier;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EggHatch;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.entity.dinosaur.PlacedEggEntity;
import net.dumbcode.projectnublar.gametest.EggTestSupport;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.command.MachineCommand;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of {@code /projectnublar machine finish} (F1.4d A5): it ends the run of each timed
 * machine, also from a part of the machine, hatches a placed egg, and leaves an idle machine as it
 * is. Each test calls the command's function with the block or the player that looks.
 *
 * <p>No machine here has a chip or turbo, so a run without the command takes longer than the time
 * limit of its test. The class lives in this package because no other package of the mod names it:
 * a test in {@code gametest} that names the command closes a package cycle.
 */
public final class MachineFinishGameTests {
    /** The cell of the machine that holds its block entity. */
    private static final BlockPos MACHINE = new BlockPos(10, 1, 10);

    /** Places of the other machines of the idle test, clear of {@link #MACHINE}. */
    private static final BlockPos SECOND = new BlockPos(5, 1, 4);

    private static final BlockPos THIRD = new BlockPos(17, 1, 4);

    /** The run ends in the machine's next tick; a server tick runs the machines, then the tests. */
    private static final int END_TICKS = 1;

    /** The ticks after a slot change by which every machine has checked its rules. */
    private static final int RULES_TICKS = 3;

    /** How far the player stands from the egg of the egg test, inside the block reach. */
    private static final double EGG_DISTANCE_BLOCKS = 2.5;

    private static final int EGG_SLOT = 0;
    private static final int BONE_MEAL = 16;

    /** The fossils of the Processor's rig after one run. */
    private static final int FOSSILS_LEFT = 3;

    private MachineFinishGameTests() {
        throw new AssertionError("No instances");
    }

    /** The Processor makes the first of the rig's four fossils into a tube. */
    public static void finishEndsAProcessorRun(GameTestHelper helper) {
        ProcessorBlockEntity processor = riggedProcessor(helper);
        finishAndCheck(helper, MACHINE, () -> oneFossilUsed(processor));
    }

    /** A part cell of the Processor finds its master. */
    public static void finishOnAProcessorPartFindsItsMaster(GameTestHelper helper) {
        ProcessorBlockEntity processor = riggedProcessor(helper);
        Vec3i offset = processor.definition().cellOffset(1);
        BlockPos part = MACHINE.offset(-offset.getX(), offset.getY(), offset.getZ());
        assertPartOf(helper, part, processor);
        finishAndCheck(helper, part, () -> oneFossilUsed(processor));
    }

    /** The rig's sample goes onto the Hard Drive. */
    public static void finishEndsASequencingRun(GameTestHelper helper) {
        SequencerBlockEntity sequencer = riggedSequencer(helper);
        finishAndCheck(helper, MACHINE, () -> sampleIsOnTheDrive(sequencer));
    }

    /**
     * A synthesis gives its dinosaur-embryo syringe. Right after its end, before the machine's next
     * tick, the command finds nothing to end, so the next synthesis starts at 0.
     */
    public static void finishEndsASynthesisRun(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MACHINE);
        // It has no sample, so only the synthesis runs.
        SequencerMachine.rigSynthesis(sequencer);
        GameTestSequence started =
                helper.startSequence()
                        .thenWaitUntil(
                                () -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                        .thenExecute(sequencer::toggleSynth);
        finishRun(helper, started, MACHINE, () -> embryoMade(sequencer))
                .thenExecute(() -> assertRuns(helper, MACHINE, OptionalInt.of(0)))
                .thenExecuteAfter(END_TICKS, () -> assertNextStartsAtZero(helper, sequencer))
                .thenSucceed();
    }

    /** A run that stands still with no power is moved, and its chunk is marked for saving. */
    public static void finishSavesARunWithNoPower(GameTestHelper helper) {
        ProcessorBlockEntity processor = riggedProcessor(helper);
        processor.getEnergyStorage().setEnergy(0);
        helper.startSequence()
                .thenExecuteAfter(RULES_TICKS, () -> assertFinishMarksTheChunk(helper, processor))
                .thenSucceed();
    }

    /** The Egg Printer makes the egg with the genome of its syringe. */
    public static void finishEndsAnEggPrint(GameTestHelper helper) {
        EggPrinterBlockEntity printer = printingEggPrinter(helper);
        finishAndCheck(helper, MACHINE, () -> eggMade(printer));
    }

    /** The Egg Printer's second block finds its core. */
    public static void finishOnAnEggPrinterPartFindsItsCore(GameTestHelper helper) {
        EggPrinterBlockEntity printer = printingEggPrinter(helper);
        BlockPos part = secondColumn(printer);
        assertPartOf(helper, part, printer);
        finishAndCheck(helper, part, () -> eggMade(printer));
    }

    /**
     * An egg is incubated in the tick of the command, also right after a step of the game clock,
     * when the next step is the furthest away. The egg keeps its genome.
     */
    public static void finishMakesAnIncubatedEggAtOnce(GameTestHelper helper) {
        IncubatorBlockEntity incubator = incubatorWithEgg(helper, MACHINE);
        // The fastest of the survival bulbs, for a short wait.
        incubator.setBulbStack(new ItemStack(ItemInit.HOT_BULB.get()));
        helper.startSequence()
                .thenWaitUntil(() -> assertJustAfterAStep(helper, incubator))
                .thenExecute(() -> assertFinishIncubatesTheEgg(helper, incubator))
                .thenSucceed();
    }

    private static void assertJustAfterAStep(
            GameTestHelper helper, IncubatorBlockEntity incubator) {
        helper.assertValueEqual(
                helper.getLevel().getGameTime() % incubator.getTicksPerPercent(),
                1L,
                "ticks since the last incubation step");
    }

    private static void assertFinishIncubatesTheEgg(
            GameTestHelper helper, IncubatorBlockEntity incubator) {
        assertFinishes(helper, MACHINE);
        assertIncubated(helper, incubator);
        helper.assertValueEqual(
                DinoData.fromStack(incubator.getItem(EGG_SLOT)).getBaseDino(),
                EntityInit.TYRANNOSAURUS_REX.get(),
                "the dinosaur of the incubated egg");
    }

    /** The Incubator's upper block finds its core. */
    public static void finishOnAnIncubatorPartFindsItsCore(GameTestHelper helper) {
        IncubatorBlockEntity incubator = incubatorWithEgg(helper, MACHINE);
        BlockPos part = MACHINE.above();
        assertPartOf(helper, part, incubator);
        assertFinishes(helper, part);
        assertIncubated(helper, incubator);
        helper.succeed();
    }

    /**
     * A Processor with only a fossil, an Egg Printer with only an embryo and an Incubator whose egg
     * is incubated run nothing: the command says 0 and their items stay. A block that is no machine
     * gives no answer at all.
     */
    public static void finishChangesNothingOnAnIdleMachine(GameTestHelper helper) {
        ProcessorBlockEntity processor = ProcessorFixtures.place(helper, MACHINE);
        processor.setItem(ProcessorBlockEntity.SLOT_INPUT, FossilItem.pristineRexSkull());
        EggPrinterBlockEntity printer = EggPrinterFixtures.place(helper, SECOND);
        printer.setItem(EggPrinterMachine.SLOT_SYRINGE, rexEmbryo());
        IncubatorBlockEntity incubator =
                place(helper, BlockInit.INCUBATOR.get(), THIRD, IncubatorBlockEntity.class);
        incubator.setItem(EGG_SLOT, new ItemStack(ItemInit.INCUBATED_EGG.get()));
        helper.startSequence()
                .thenExecuteAfter(RULES_TICKS, () -> assertNothingRuns(helper))
                .thenExecuteAfter(END_TICKS, () -> assertIdle(helper, processor, printer))
                .thenExecute(() -> assertIncubated(helper, incubator))
                .thenSucceed();
    }

    /**
     * The command hatches the egg that the player looks at, long before its hatch time. A block in
     * front of the egg hides it.
     */
    public static void finishHatchesTheEggInSight(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack stack = new ItemStack(ItemInit.INCUBATED_EGG.get());
        DefaultBase.cleanGenome(EntityInit.VELOCIRAPTOR.get()).saveTo(stack);
        Vec3 position = Vec3.atBottomCenterOf(helper.absolutePos(MACHINE));
        PlacedEggEntity egg =
                EggTestSupport.sureEgg(PlacedEggEntity.place(level, position, stack).orElseThrow());
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.snapTo(position.add(0, 0, -EGG_DISTANCE_BLOCKS));
        player.lookAt(EntityAnchorArgument.Anchor.EYES, egg.getBoundingBox().getCenter());

        BlockPos wall = MACHINE.north();
        helper.setBlock(wall, Blocks.STONE);
        assertInSight(helper, player, OptionalInt.empty());
        helper.assertTrue(egg.isAlive(), "the egg behind the wall hatched");

        helper.setBlock(wall, Blocks.AIR);
        assertInSight(helper, player, OptionalInt.of(1));
        helper.assertTrue(egg.isRemoved(), "the egg in sight did not hatch");
        Entity baby = level.getEntity(EggHatch.babyId(egg.getUUID()));
        helper.assertTrue(baby != null && baby.isAlive(), "the hatch left no baby");
        helper.succeed();
    }

    private static void assertInSight(GameTestHelper helper, Player player, OptionalInt runs) {
        helper.assertValueEqual(MachineCommand.finishInSight(player), runs, "runs in sight");
    }

    private static void assertNothingRuns(GameTestHelper helper) {
        assertRuns(helper, MACHINE, OptionalInt.of(0));
        assertRuns(helper, SECOND, OptionalInt.of(0));
        assertRuns(helper, THIRD, OptionalInt.of(0));
        assertRuns(helper, MACHINE.below(), OptionalInt.empty());
    }

    private static void assertIdle(
            GameTestHelper helper, ProcessorBlockEntity processor, EggPrinterBlockEntity printer) {
        helper.assertValueEqual(ProcessorFixtures.progress(processor), 0, "progress");
        helper.assertValueEqual(
                processor.getItem(ProcessorBlockEntity.SLOT_INPUT).getCount(), 1, "fossils");
        helper.assertTrue(
                printer.getItem(EggPrinterMachine.SLOT_EGG_OUTPUT).isEmpty(),
                "the idle Egg Printer made an egg");
    }

    private static void finishAndCheck(
            GameTestHelper helper, BlockPos look, BooleanSupplier ended) {
        finishRun(helper, helper.startSequence(), look, ended).thenSucceed();
    }

    /**
     * Calls the command on {@code look} until the machine there runs and the command moves its one
     * run, then checks that the run has not ended yet and that the machine's next tick ends it.
     *
     * @param ended whether the result of the run is there
     */
    private static GameTestSequence finishRun(
            GameTestHelper helper,
            GameTestSequence sequence,
            BlockPos look,
            BooleanSupplier ended) {
        return sequence.thenWaitUntil(() -> assertFinishes(helper, look))
                .thenExecute(() -> assertEnded(helper, ended, false))
                .thenExecuteAfter(END_TICKS, () -> assertEnded(helper, ended, true));
    }

    private static void assertEnded(GameTestHelper helper, BooleanSupplier ended, boolean yes) {
        helper.assertValueEqual(ended.getAsBoolean(), yes, "the result of the run is there");
    }

    private static void assertNextStartsAtZero(
            GameTestHelper helper, SequencerBlockEntity sequencer) {
        helper.assertValueEqual(
                sequencer.tasks().get(SequencerMachine.SYNTHESIS_TASK).progressTicks(),
                0,
                "progress for the next synthesis");
    }

    private static void assertFinishMarksTheChunk(
            GameTestHelper helper, ProcessorBlockEntity processor) {
        LevelChunk chunk = helper.getLevel().getChunkAt(processor.getBlockPos());
        chunk.tryMarkSaved();
        assertFinishes(helper, MACHINE);
        helper.assertTrue(chunk.isUnsaved(), "the chunk of the moved run is not marked for saving");
    }

    private static void assertFinishes(GameTestHelper helper, BlockPos look) {
        assertRuns(helper, look, OptionalInt.of(1));
    }

    private static void assertRuns(GameTestHelper helper, BlockPos look, OptionalInt runs) {
        helper.assertValueEqual(
                MachineCommand.finishRuns(helper.getLevel(), helper.absolutePos(look)),
                runs,
                "runs that the command moved at " + look);
    }

    /** Checks that {@code part} is another block than the one with the machine's block entity. */
    private static void assertPartOf(GameTestHelper helper, BlockPos part, BlockEntity machine) {
        BlockPos pos = helper.absolutePos(part);
        helper.assertTrue(
                !pos.equals(machine.getBlockPos())
                        && !helper.getLevel().getBlockState(pos).isAir()
                        && helper.getLevel().getBlockEntity(pos) != machine,
                "no part of the machine at " + part);
    }

    private static ProcessorBlockEntity riggedProcessor(GameTestHelper helper) {
        ProcessorBlockEntity processor = ProcessorFixtures.place(helper, MACHINE);
        processor.definition().rig().accept(processor);
        return processor;
    }

    private static boolean oneFossilUsed(ProcessorBlockEntity processor) {
        return processor.getItem(ProcessorBlockEntity.SLOT_INPUT).getCount() == FOSSILS_LEFT;
    }

    private static SequencerBlockEntity riggedSequencer(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MACHINE);
        sequencer.definition().rig().accept(sequencer);
        return sequencer;
    }

    private static boolean sampleIsOnTheDrive(SequencerBlockEntity sequencer) {
        DriveData drive = DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE));
        return sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty()
                && drive.speciesHundredths(EntityInit.TYRANNOSAURUS_REX.get()) > 0;
    }

    private static boolean embryoMade(SequencerBlockEntity sequencer) {
        return SyringeItem.isDinoEmbryo(sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT));
    }

    /** Returns a dinosaur-embryo syringe of a Tyrannosaurus, as a synthesis makes it. */
    private static ItemStack rexEmbryo() {
        return SyringeItem.dinoEmbryo(DefaultBase.cleanGenome(EntityInit.TYRANNOSAURUS_REX.get()));
    }

    /** Places an Egg Printer with power, an embryo and the bone meal of one print. */
    private static EggPrinterBlockEntity printingEggPrinter(GameTestHelper helper) {
        EggPrinterBlockEntity printer = EggPrinterFixtures.place(helper, MACHINE);
        printer.getEnergyStorage().setEnergy(printer.getEnergyStorage().getCapacity());
        // With a sensor no egg cracks.
        printer.setItem(
                EggPrinterMachine.SLOT_SENSOR, new ItemStack(ItemInit.LEVELING_SENSOR.get()));
        printer.setItem(EggPrinterMachine.SLOT_SYRINGE, rexEmbryo());
        printer.setItem(
                EggPrinterMachine.SLOT_BONE_MEAL, new ItemStack(Items.BONE_MEAL, BONE_MEAL));
        return printer;
    }

    private static boolean eggMade(EggPrinterBlockEntity printer) {
        ItemStack egg = printer.getItem(EggPrinterMachine.SLOT_EGG_OUTPUT);
        return egg.is(ItemInit.UNINCUBATED_EGG.get())
                && DinoData.fromStack(egg).getBaseDino() == EntityInit.TYRANNOSAURUS_REX.get();
    }

    /** Places an Incubator with one unincubated Tyrannosaurus egg. */
    private static IncubatorBlockEntity incubatorWithEgg(GameTestHelper helper, BlockPos core) {
        IncubatorBlockEntity incubator =
                place(helper, BlockInit.INCUBATOR.get(), core, IncubatorBlockEntity.class);
        ItemStack egg = new ItemStack(ItemInit.UNINCUBATED_EGG.get());
        DinoData genome = new DinoData();
        genome.setBaseDino(EntityInit.TYRANNOSAURUS_REX.get());
        genome.saveTo(egg);
        incubator.setItem(EGG_SLOT, egg);
        return incubator;
    }

    private static void assertIncubated(GameTestHelper helper, IncubatorBlockEntity incubator) {
        ItemStack egg = incubator.getItem(EGG_SLOT);
        helper.assertTrue(egg.is(ItemInit.INCUBATED_EGG.get()), "the Incubator holds " + egg);
    }

    /** Places an Egg Printer or an Incubator with its item, as a creative player does. */
    private static <T extends BlockEntity> T place(
            GameTestHelper helper, Block block, BlockPos core, Class<T> type) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block));
        BlockPos floor = helper.absolutePos(core.below());
        BlockHitResult top =
                new BlockHitResult(
                        Vec3.atCenterOf(floor).relative(Direction.UP, 0.5),
                        Direction.UP,
                        floor,
                        false);
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, top));
        return helper.getBlockEntity(core, type);
    }

    /** Returns the Egg Printer's block beside its core. */
    private static BlockPos secondColumn(EggPrinterBlockEntity printer) {
        Direction facing = printer.getBlockState().getValue(MachineBlock.FACING);
        return MACHINE.relative(facing.getCounterClockWise());
    }
}
