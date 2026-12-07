package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DnaSource;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.SequenceRun;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * The places, samples, reads and checks that the sequencing GameTests share ({@link
 * SequencingGameTests}, {@link SequencingHoldGameTests}, {@link SequencerMenuGameTests}). Like
 * those classes, it lives in {@code gametest} and names no class of the {@code machine} package
 * ({@code ArchitectureTest}).
 */
final class SequencingFixtures {
    /** The config key of the Hard Drive's run time ({@code sequencer.drive_seconds}). */
    static final String HARD_DRIVE_KEY = "hard_drive";

    /** The config key of the SSD's run time. */
    static final String SSD_KEY = "ssd";

    /** The arena's floor top, where a machine's lowest cells stand. */
    private static final int FLOOR_Y = 1;

    /** The master cell of the Sequencer in most tests. */
    static final BlockPos MASTER = new BlockPos(6, FLOOR_Y, 6);

    /** The master cell of the second Sequencer of a test. */
    static final BlockPos SECOND_MASTER = new BlockPos(12, FLOOR_Y, 6);

    /** The ticks after a slot change by which the rules have run. */
    static final int RULES_TICKS = 3;

    /** The ticks after which a test changes something in the middle of an SSD run. */
    static final int MID_RUN_TICKS = 40;

    /** The progress of a whole run, in per-mille. */
    static final int FULL_PER_MILLE = 1_000;

    /** The items of a stack that a player or a hopper puts in. */
    static final int SMALL_STACK = 5;

    /** The DNA of most samples: 40 % of a genome, as a fraction. */
    static final double FORTY_PERCENT = 0.4;

    static final int FORTY_PERCENT_HUNDREDTHS = 4_000;

    private SequencingFixtures() {
        throw new AssertionError("No instances");
    }

    /**
     * Places a finished Sequencer with a full buffer and a Creative Generator east of the master,
     * and puts {@code drive} in the drive slot.
     */
    static SequencerBlockEntity placePowered(
            GameTestHelper helper, BlockPos master, ItemStack drive) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, master);
        placeGenerator(helper, master);
        sequencer.setItem(SequencerMachine.SLOT_STORAGE, drive);
        return sequencer;
    }

    /**
     * Places a finished Sequencer with a full buffer, a Creative Generator east of the master and
     * an empty SSD.
     */
    static SequencerBlockEntity placeWithSsd(GameTestHelper helper, BlockPos master) {
        return placePowered(helper, master, new ItemStack(ItemInit.SSD.get()));
    }

    static void placeGenerator(GameTestHelper helper, BlockPos master) {
        helper.setBlock(master.east(), BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
    }

    static HopperBlockEntity placeHopper(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(
                pos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, facing));
        return helper.getBlockEntity(pos, HopperBlockEntity.class);
    }

    static DNAData dna(EntityType<?> species, double fraction) {
        DNAData dna = new DNAData();
        dna.setEntityType(species);
        dna.setDnaPercentage(fraction);
        return dna;
    }

    static DNAData fossilDna(EntityType<?> species, double fraction, BiomeGroup group) {
        DNAData dna = dna(species, fraction);
        dna.setSource(DnaSource.FOSSIL);
        dna.setBiomeGroup(group);
        return dna;
    }

    static ItemStack sample(Item item, DNAData dna) {
        ItemStack stack = new ItemStack(item);
        dna.saveTo(stack);
        return stack;
    }

    static ItemStack tube(EntityType<?> species, double fraction) {
        return sample(ItemInit.TEST_TUBE_ITEM.get(), dna(species, fraction));
    }

    /** Returns a tube of 40 % Tyrannosaurus DNA, the sample of most tests. */
    static ItemStack rexTube() {
        return tube(EntityInit.TYRANNOSAURUS_REX.get(), FORTY_PERCENT);
    }

    /** Returns a parrot syringe of one colour, as {@code SyringeItem} makes it. */
    static ItemStack parrot(Parrot.Variant colour, double fraction) {
        DNAData dna = dna(EntityTypes.PARROT, fraction);
        dna.setSource(DnaSource.SYRINGE);
        dna.setVariant(colour.getSerializedName());
        return sample(ItemInit.SYRINGE.get(), dna);
    }

    /** Returns a full stack of plain test tubes: a full leftover slot. */
    static ItemStack fullTubes() {
        ItemStack tubes = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        tubes.setCount(tubes.getMaxStackSize());
        return tubes;
    }

    static String storageName(ItemStack sample) {
        return DNAData.fromStack(sample).getStorageName();
    }

    static DriveData drive(SequencerBlockEntity sequencer) {
        return DriveData.fromStack(sequencer.getItem(SequencerMachine.SLOT_STORAGE));
    }

    static void assertDna(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            String id,
            int hundredths,
            String when) {
        helper.assertValueEqual(
                drive(sequencer).percentHundredths(id), hundredths, "DNA of " + id + " " + when);
    }

    /** Checks that the drive holds 40 % DNA of {@code id}: one 40 % sample went on. */
    static void assertForty(
            GameTestHelper helper, SequencerBlockEntity sequencer, String id, String when) {
        assertDna(helper, sequencer, id, FORTY_PERCENT_HUNDREDTHS, when);
    }

    static void assertPlainStack(
            GameTestHelper helper, ItemStack stack, Item item, int count, String where) {
        helper.assertTrue(
                ItemStack.isSameItemSameComponents(stack, new ItemStack(item))
                        && stack.getCount() == count,
                where + " holds " + stack + ", not " + count + " plain " + item);
    }

    static void assertPlainTubes(GameTestHelper helper, ItemStack stack, int count, String where) {
        assertPlainStack(helper, stack, ItemInit.TEST_TUBE_ITEM.get(), count, where);
    }

    static void assertIssue(
            GameTestHelper helper, SequencerBlockEntity sequencer, MachineIssue issue) {
        helper.assertTrue(
                hasIssue(sequencer, issue),
                "no " + issue + " in issue mask " + sequencer.issueMask());
    }

    static boolean hasIssue(SequencerBlockEntity sequencer, MachineIssue issue) {
        return (sequencer.issueMask() & (1 << issue.bit())) != 0;
    }

    /** Returns the progress that the screen shows, in per-mille. */
    static int progress(SequencerBlockEntity sequencer) {
        return sequencer.sequencerData().get(SequencerBlockEntity.DATA_SEQUENCING_PER_MILLE);
    }

    /** Returns the time left that the screen shows, in seconds. */
    static int secondsLeft(SequencerBlockEntity sequencer) {
        return sequencer.sequencerData().get(SequencerBlockEntity.DATA_SEQUENCING_SECONDS_LEFT);
    }

    /** Returns the save of the Sequencer, as its chunk holds it. */
    static CompoundTag saved(GameTestHelper helper, SequencerBlockEntity sequencer) {
        return sequencer.saveWithFullMetadata(helper.getLevel().registryAccess());
    }

    /**
     * Loads a save into a fresh block entity, as a chunk does, and puts the fresh one in the place
     * of {@code sequencer}.
     */
    static SequencerBlockEntity loadedFrom(
            GameTestHelper helper, SequencerBlockEntity sequencer, CompoundTag save) {
        ServerLevel level = helper.getLevel();
        BlockEntity loaded =
                BlockEntity.loadStatic(
                        sequencer.getBlockPos(),
                        sequencer.getBlockState(),
                        save,
                        level.registryAccess());
        if (!(loaded instanceof SequencerBlockEntity fresh)) {
            throw helper.assertionException(Component.literal("the save loaded as " + loaded));
        }
        level.setBlockEntity(fresh);
        return fresh;
    }

    /** Returns the stack in the leftover slot. */
    static ItemStack leftover(SequencerBlockEntity sequencer) {
        return sequencer.getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT);
    }

    /** Returns the count of samples in the DNA input slot. */
    static int samples(SequencerBlockEntity sequencer) {
        return sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).getCount();
    }

    /** Returns a drive's config run time in ticks ({@code sequencer.drive_seconds.<drive>}). */
    static int configRunTicks(String drive) {
        return SequenceRun.runTicks(NublarConfig.sequencerDriveSeconds(drive));
    }
}
