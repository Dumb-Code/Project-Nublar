package net.dumbcode.projectnublar.block.entity;

import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.item.DiskStorageItem;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.MachineTurbo;
import net.dumbcode.projectnublar.machine.rule.MachineProgress;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.LeftoverRule;
import net.dumbcode.projectnublar.sequencer.rule.SequenceRun;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * The Sequencer's sequencing job (task 0 of {@link SequencerMachine}). Each run consumes one DNA
 * input and puts its empty tube or syringe in the leftover slot. It adds the sample's DNA to the
 * drive ({@link DriveData#withSample}).
 *
 * <ul>
 *   <li><b>Run time</b>: the drive's ({@code sequencer.drive_seconds}). A Hard Drive is the base
 *       tier; an SSD is tier 1. The dev SSD keeps its own time ({@link
 *       DiskStorageItem#getProcessingTime}) and counts as an SSD.
 *   <li><b>Draw</b> ({@link #drawFePerTick}): the run-cost rule ({@link SequenceRun#drawFePerTick})
 *       from {@code power.machine_draw.sequencer.sequence}: a Hard Drive draws the base draw, an
 *       SSD and the dev SSD the SSD's draw.
 *   <li><b>Leftover</b>: a run ends only when the leftover slot has room for the empty item ({@link
 *       LeftoverRule}). Without room the run holds at its end: it uses no input, writes nothing,
 *       and the Sequencer raises {@code OUTPUT_FULL} ({@link #waitsForRoom}). While it holds, its
 *       run time is 1 tick, so it ends in the first powered tick with room.
 *   <li><b>Start again</b> ({@link #slotsChanged}): a drive taken out or swapped, or a sample of
 *       another species or variant, sets the progress back to 0 and ends a hold. The same sample
 *       put back keeps the progress. So DNA never goes onto a drive or under a species that the run
 *       did not start with.
 * </ul>
 *
 * The hold and the sample's id are saved with the Sequencer ({@link #save}); the base saves the
 * progress. Game-thread only.
 */
final class SequenceTask extends MachineTask {
    /** The config key of the Hard Drive, whose time is the base run time. */
    static final String HARD_DRIVE_KEY = "hard_drive";

    /** The config key of the SSD. */
    static final String SSD_KEY = "ssd";

    /** The upgrade tier of the SSD and the dev SSD for the run-cost factor (decision 6). */
    private static final int SSD_TIER = 1;

    /** The run time of a run that holds at its end: it ends at the next powered tick. */
    private static final int HELD_RUN_TICKS = 1;

    /** The save key of the hold. */
    private static final String HELD_TAG = "sequence_held";

    /** The save key of the id of the sample that the progress belongs to. */
    private static final String SAMPLE_TAG = "sequence_sample";

    private final SequencerBlockEntity sequencer;

    /** A copy of the drive that the progress belongs to; empty for none. */
    private ItemStack runDrive = ItemStack.EMPTY;

    /** The id of the sample that the progress belongs to; null before the first sample. */
    private @Nullable String runSampleId;

    /** True while a run holds at its end for room in the leftover slot. */
    private boolean held;

    /** True while the drive already has all the DNA of the sample ({@link #sampleIsFull}). */
    private boolean sampleFull;

    /**
     * Makes the task of one Sequencer.
     *
     * @param sequencer the Sequencer whose slots the task reads and changes
     */
    SequenceTask(SequencerBlockEntity sequencer) {
        super(SequencerMachine.SEQUENCE_TASK_KEY);
        this.sequencer = sequencer;
    }

    /** Returns the Hard Drive's time ({@code sequencer.drive_seconds.hard_drive}). */
    @Override
    protected int baseRunTimeTicks() {
        return SequenceRun.runTicks(NublarConfig.sequencerDriveSeconds(HARD_DRIVE_KEY));
    }

    /** A held run ends on the next paid tick with room, even with turbo on. */
    @Override
    public int currentRunTimeTicks() {
        return this.held ? HELD_RUN_TICKS : super.currentRunTimeTicks();
    }

    /** Returns the time of the drive in the slot, or the Hard Drive's time with no drive. */
    @Override
    protected int runTimeTicks() {
        int ticks = driveRunTicks(drive());
        return ticks > 0 ? ticks : baseRunTimeTicks();
    }

    /**
     * Returns true for a drive and a sample that can add DNA or a missing fish colour. A run held
     * at its end also requires room in the leftover slot.
     */
    @Override
    protected boolean canRun() {
        ItemStack sample = sample();
        return inputsReady(drive(), sample) && (!this.held || leftoverHasRoom(sample));
    }

    /**
     * Ends one run in one step, or not at all. With room in the leftover slot, the run consumes one
     * sample, returns its empty item and adds its DNA to the drive. If the leftover cannot fit, the
     * run holds at its end. In that case or if an input is missing, no slot changes and no {@code
     * finished} sound plays ({@link #endWithoutResult}).
     */
    @Override
    protected void finish() {
        ItemStack drive = drive();
        ItemStack sample = sample();
        if (!inputsReady(drive, sample)) {
            endWithoutResult();
            return;
        }
        if (!leftoverHasRoom(sample)) {
            this.held = true;
            endWithoutResult();
            return;
        }
        this.held = false;
        DriveData.fromStack(drive).withSample(DNAData.fromStack(sample)).saveTo(drive);
        this.runDrive = drive.copy();
        ItemStack leftover = this.sequencer.getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT);
        if (leftover.isEmpty()) {
            this.sequencer.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, emptyForm(sample));
        } else {
            leftover.grow(1);
        }
        // removeItem marks the change, also of the leftover stack grown in place.
        this.sequencer.removeItem(SequencerMachine.SLOT_DNA_INPUT, 1);
    }

    /**
     * Returns true while a run holds at its end and the leftover slot still has no room for the
     * sample's empty item: the Sequencer then raises {@code OUTPUT_FULL}.
     */
    boolean waitsForRoom() {
        ItemStack sample = sample();
        return this.held && SequencerMachine.isSample(sample) && !leftoverHasRoom(sample);
    }

    /** Keeps the run clock full while the work loop waits to return the empty item. */
    @Override
    public int progressTicks() {
        return this.held ? currentRunTimeTicks() : super.progressTicks();
    }

    /**
     * Returns the progress that the screen shows, in per-mille of the run time that the work loop
     * uses now ({@link #perMille}, so also with turbo); a whole run while the run holds at its end.
     */
    int shownPerMille() {
        return this.held ? MachineProgress.FULL : perMille();
    }

    /**
     * Returns the time left that the screen shows, in whole seconds at the run time that the work
     * loop uses now; 0 for a run that has not started or holds at its end.
     */
    int shownSecondsLeft() {
        if (this.held || progressTicks() == 0) {
            return 0;
        }
        return SequenceRun.secondsLeft(progressTicks(), currentRunTimeTicks());
    }

    /**
     * Returns true when the drive has 100 % of the sample and no fish colour to learn from it. This
     * also covers unidentified samples without revealing their species to the client.
     */
    boolean sampleIsFull() {
        return this.sampleFull;
    }

    /**
     * Returns the energy that a run draws per working tick: the run-cost draw of the drive in the
     * slot (Hard Drive tier 0, SSD and dev SSD tier 1, at the SSD's time). With turbo on, both
     * times are the turbo time, as for every framework task.
     */
    int drawFePerTick() {
        ItemStack drive = drive();
        boolean hardDrive =
                !(drive.getItem() instanceof DiskStorageItem)
                        || drive.is(ItemInit.HARD_DRIVE.get());
        int hardDriveTicks = MachineTurbo.isOn() ? MachineTurbo.RUN_TIME_TICKS : baseRunTimeTicks();
        int driveTicks;
        if (MachineTurbo.isOn() || hardDrive) {
            driveTicks = hardDriveTicks;
        } else {
            driveTicks = SequenceRun.runTicks(NublarConfig.sequencerDriveSeconds(SSD_KEY));
        }
        return SequenceRun.drawFePerTick(
                NublarConfig.sequencerSequenceDrawFePerTick(),
                hardDriveTicks,
                driveTicks,
                NublarConfig.runCostFactor(hardDrive ? 0 : SSD_TIER));
    }

    /**
     * Checks the drive and the sample after a slot change on the server. A drive that is not the
     * run's drive (taken out, swapped, or changed by other code), or a sample of another id, sets
     * the progress back to 0 and ends a hold. An empty input slot keeps the run's sample id, so the
     * same sample put back keeps the progress.
     */
    void slotsChanged() {
        ItemStack drive = drive();
        if (!ItemStack.matches(drive, this.runDrive)) {
            this.runDrive = drive.copy();
            startAgain();
        }
        ItemStack sample = sample();
        if (SequencerMachine.isSample(sample)) {
            String id = sampleId(sample);
            if (!id.equals(this.runSampleId)) {
                this.runSampleId = id;
                startAgain();
            }
        }
        this.sampleFull = isFull(drive, sample);
    }

    /**
     * Takes the drive in the slot as the run's own and starts nothing again: a replay changes what
     * the slots show. An empty slot keeps the id of the last sample.
     */
    void slotsReplaced() {
        this.runDrive = drive().copy();
        this.sampleFull = isFull(drive(), sample());
    }

    /**
     * Writes the hold and the run's sample id.
     *
     * @param output where the Sequencer is saved
     */
    void save(ValueOutput output) {
        output.putBoolean(HELD_TAG, this.held);
        if (this.runSampleId != null) {
            output.putString(SAMPLE_TAG, this.runSampleId);
        }
    }

    /**
     * Reads what {@link #save} wrote, after the slots: the run's drive is the drive in the slot,
     * because a drive that leaves the slot sets the progress back to 0 at once.
     *
     * @param input the saved Sequencer
     */
    void load(ValueInput input) {
        // The base loads progress next. The full meter of a one-tick hold gives zero work.
        this.held = input.getBooleanOr(HELD_TAG, false);
        this.runSampleId = input.getString(SAMPLE_TAG).orElse(null);
        slotsReplaced();
    }

    /** Sets the progress back to 0 and ends a hold. */
    private void startAgain() {
        restart();
        this.held = false;
    }

    private ItemStack drive() {
        return this.sequencer.getItem(SequencerMachine.SLOT_STORAGE);
    }

    private ItemStack sample() {
        return this.sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT);
    }

    /** Returns true for a sample the drive can still use. */
    private static boolean inputsReady(ItemStack drive, ItemStack sample) {
        return hasInputs(drive, sample) && !isFull(drive, sample);
    }

    private static boolean hasInputs(ItemStack drive, ItemStack sample) {
        return drive.getItem() instanceof DiskStorageItem && SequencerMachine.isSample(sample);
    }

    /** Returns true when the sample has nothing left to add ({@link DriveData#hasAllOf}). */
    private static boolean isFull(ItemStack drive, ItemStack sample) {
        if (!hasInputs(drive, sample)) {
            return false;
        }
        DNAData dna = sample.get(DataComponentInit.DNA_DATA.get());
        return dna != null && DriveData.fromStack(drive).hasAllOf(dna);
    }

    /** Returns true when the leftover slot can take one more empty item of the sample. */
    private boolean leftoverHasRoom(ItemStack sample) {
        ItemStack leftover = this.sequencer.getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT);
        return LeftoverRule.hasRoom(
                leftover.isEmpty(),
                ItemStack.isSameItemSameComponents(leftover, emptyForm(sample)),
                leftover.getCount(),
                this.sequencer.getMaxStackSize(leftover));
    }

    /** Returns the sample's empty item: a new tube or syringe with no data component. */
    private static ItemStack emptyForm(ItemStack sample) {
        return new ItemStack(sample.getItem());
    }

    /**
     * Returns the drive entry id (species and variant) of a sample with DNA data. A sample of every
     * variant also has the hash of its list, so it is another sample than a plain one of its
     * species. Java defines the hash of a list of strings, so a saved id stays valid.
     */
    private static String sampleId(ItemStack sample) {
        // Read only: component values are shared between stack copies.
        DNAData dna = sample.get(DataComponentInit.DNA_DATA.get());
        if (dna == null) {
            return "";
        }
        List<String> variants = dna.getAllVariants();
        return variants.isEmpty()
                ? dna.getStorageName()
                : dna.getStorageName() + "#" + Integer.toHexString(variants.hashCode());
    }

    /**
     * Returns the run time of a drive in ticks: the config time of the Hard Drive and the SSD, the
     * dev SSD's own time; 0 for no drive.
     */
    private static int driveRunTicks(ItemStack drive) {
        if (drive.is(ItemInit.HARD_DRIVE.get())) {
            return SequenceRun.runTicks(NublarConfig.sequencerDriveSeconds(HARD_DRIVE_KEY));
        }
        if (drive.is(ItemInit.SSD.get())) {
            return SequenceRun.runTicks(NublarConfig.sequencerDriveSeconds(SSD_KEY));
        }
        return drive.getItem() instanceof DiskStorageItem other ? other.getProcessingTime() : 0;
    }

    /**
     * Keeps the progress of a run whose drive the Sequencer itself gave a new value (its id, the
     * hatches that waited for it; F1.5 Task 9): when the run tracked the drive as {@code before},
     * it tracks the drive in the slot now. A drive that the run did not track still starts the run
     * again at the next {@link #slotsChanged}, as a swap does.
     *
     * @param before a copy of the drive in the slot before the Sequencer's write
     */
    void driveRewritten(ItemStack before) {
        if (ItemStack.matches(before, this.runDrive)) {
            this.runDrive = drive().copy();
        }
    }
}
