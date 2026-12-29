package net.dumbcode.projectnublar.block.entity;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.ApplyColours;
import net.dumbcode.projectnublar.api.dinosaur.BaseSpecies;
import net.dumbcode.projectnublar.api.dinosaur.ColourPresets;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditContext;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.EditVerdict;
import net.dumbcode.projectnublar.api.dinosaur.HatchLedger;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariants;
import net.dumbcode.projectnublar.api.dinosaur.SequencerEditState;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.item.DiskStorageItem;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk.EntityCreationType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The Sequencer's master block entity on the machine framework ({@link SequencerMachine}). It has
 * three jobs:
 * <ol>
 *   <li><b>Sequencing</b> (task 0, {@link SequenceTask}): a sample in the DNA input goes onto the
 *       drive, and its empty tube or syringe goes to the leftover slot; a run with no room there
 *       holds at its end with {@code OUTPUT_FULL}. The drive slot holds one drive
 *       ({@link #getMaxStackSize(ItemStack)}), so a run writes exactly one drive.</li>
 *   <li><b>Ingredient intake</b>: water buckets, bone matter, sugar and plant matter in their
 *       slots fill four levels, up to the limits of the tank upgrade, and pipes fill the water
 *       ({@link #machineTank}). The intake runs just before each rules check
 *       ({@link #prepareInputs}) and takes all that fits; an idle machine does no work on a
 *       tick.</li>
 *   <li><b>Synthesis</b> (task 1, {@link SynthesisTask}): while switched on
 *       ({@link #beginSynthesis}) and while the inputs are there, it turns a bird Embryo Syringe
 *       into a dinosaur-embryo syringe with the {@link DinoData} that the Edit tab had at Begin;
 *       its run time is the chip's synthesis time.</li>
 * </ol>
 * Both jobs can run at once, and then the Sequencer draws the sum of their draws (D506,
 * {@link #powerDraw}). The framework pays each tick from the 1,000 FE buffer and raises
 * {@code NO_POWER}; this class raises {@code NO_INPUT} and {@code OUTPUT_FULL}
 * ({@link #findIssues}).
 * <p>
 * A player can dye the finished Sequencer or remove its colour with a wet sponge on any cell.
 * The framework syncs the colour. The Sequencer keeps its original save key at the root.
 * <p>
 * The framework plays the work sounds of {@link SequencerMachine#SOUNDS}; this class adds the door
 * sounds at each flip of the screen flag ({@link #screenFlipped}) and counts every sound that
 * plays ({@link #soundsPlayed}).
 * <p>
 * The client reads the Edit data, the synthesis switch and the dye colour from the update tag
 * ({@link #writeSync}); an open menu reads the levels and the progress of both jobs from
 * {@link #sequencerData}. A Sequencer of before the framework, from a world saved before F1.4,
 * removes itself with no drop at its first tick ({@link #beforePartCellCheck}). Game-thread only.
 */
public final class SequencerBlockEntity extends MachineBlockEntity {
    /**
     * The menu data index of the sequencing progress in per-mille; 1,000 while the run holds at its
     * end for room in the leftover slot. Not ticks: a run can take 72,000
     * ({@code sequencer.drive_seconds}), and the menu sends each value as a signed short.
     */
    public static final int DATA_SEQUENCING_PER_MILLE = 0;
    /**
     * The menu data index of the sequencing time left in seconds; 0 with no progress and while the
     * run holds at its end.
     */
    public static final int DATA_SEQUENCING_SECONDS_LEFT = 1;
    /** The menu data index of the water level in mB, less the share that the run has used. */
    public static final int DATA_WATER_LEVEL = 2;
    /** The menu data index of the bone matter level, less the share that the run has used. */
    public static final int DATA_BONE_MATTER_LEVEL = 3;
    /** The menu data index of the sugar level, less the share that the run has used. */
    public static final int DATA_SUGAR_LEVEL = 4;
    /** The menu data index of the plant matter level, less the share that the run has used. */
    public static final int DATA_PLANT_MATTER_LEVEL = 5;
    /** Synthesis ticks done, capped at 32,767. No screen reads this slot. */
    public static final int DATA_SYNTH_TIME = 6;
    /** The menu data index of the limit of the bone matter, sugar and plant matter levels. */
    public static final int DATA_MAX_PLANT_MATTER_LEVEL = 7;
    /** The menu data index of the water limit in mB. */
    public static final int DATA_MAX_WATER_LEVEL = 8;
    /** Total synthesis ticks, capped at 32,767. No screen reads this slot. */
    public static final int DATA_MAX_SYNTH_TIME = 9;
    /**
     * The menu data index of 1 while the drive already has all the DNA of the sample in the input
     * slot, so that no run starts; else 0. It names no species, also for an unidentified sample.
     */
    public static final int DATA_SAMPLE_FULL = 10;
    /** The menu data index of the water that one synthesis run uses, in mB. */
    public static final int DATA_WATER_COST = 11;
    /** The menu data index of the sugar that one synthesis run uses. */
    public static final int DATA_SUGAR_COST = 12;
    /** The menu data index of the bone matter that one synthesis run uses. */
    public static final int DATA_BONE_MATTER_COST = 13;
    /** The menu data index of the plant matter that one synthesis run uses. */
    public static final int DATA_PLANT_MATTER_COST = 14;
    /**
     * The menu data index of why Begin cannot start, or why the run waits: the
     * {@link SynthesisBlock#id} of {@link #synthesisBlock}.
     */
    public static final int DATA_SYNTHESIS_BLOCK = 15;
    /**
     * The menu data index of the synthesis runs that ended with a syringe since the Sequencer was
     * made or loaded, modulo 32,768. The screen reads a change of it as "a run ended".
     */
    public static final int DATA_SYNTHESIS_DONE = 16;
    /** The number of menu data values of {@link #sequencerData}. */
    public static final int DATA_COUNT = 17;

    /**
     * The mod's logger, the one that {@code Constants.LOG} holds: SLF4J keeps one logger per name.
     * It is looked up by the inlined mod name, because a use of {@code Constants.LOG} here would
     * make {@code block.entity} depend on the root package and close a package cycle
     * ({@code ArchitectureTest}).
     */
    private static final Logger LOG = LoggerFactory.getLogger(Constants.MOD_NAME);

    /** The save and sync key of the Edit data. */
    private static final String DINO_DATA_TAG = "DinoData";
    /** The save and sync key of the synthesis switch. */
    private static final String SYNTHESIZING_TAG = "isSynthesizing";
    /**
     * A save key that only the Sequencer before the framework wrote, in its core cell's save; this
     * class writes it again only for a cell that it has not yet removed.
     */
    private static final String OLD_SEQUENCER_TAG = "hasComputer";
    /**
     * The flags of the first pass that removes an old Sequencer: tell clients, update no
     * neighbour, and drop nothing from the block entity.
     */
    private static final int OLD_CELL_REMOVAL_FLAGS = Block.UPDATE_CLIENTS
            | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_BLOCK_ENTITY_SIDEEFFECTS;

    /** One above the largest count of {@link #DATA_SYNTHESIS_DONE}, which a signed short holds. */
    private static final int SYNTHESIS_DONE_LIMIT = 32_768;
    /**
     * The most drives that the drive slot holds, so a run writes exactly one drive, and the most
     * water buckets that the water slot holds, so the empty bucket has room there.
     */
    private static final int ONE_ITEM_LIMIT = 1;
    /** The sounds that {@link #soundsPlayed} counts, in the order of its counters. */
    private static final List<Supplier<SoundEvent>> COUNTED_SOUNDS =
            List.of(
                    SequencerMachine.START_SOUND,
                    SequencerMachine.WORKING_SOUND,
                    SequencerMachine.FINISHED_SOUND,
                    SequencerMachine.POWER_DOWN_SOUND,
                    SequencerMachine.DOOR_OPEN_SOUND,
                    SequencerMachine.DOOR_CLOSE_SOUND,
                    SequencerMachine.SYNTHESIS_FINISHED_SOUND);

    private final ContainerData sequencerData = new SequencerData();
    /** How often each of {@link #COUNTED_SOUNDS} played on the server; never saved. */
    private final int[] soundCounts = new int[COUNTED_SOUNDS.size()];
    private final SequenceTask sequence = new SequenceTask(this);
    private final SynthesisTask synthesis = new SynthesisTask(this);
    /** The value of {@link #DATA_SYNTHESIS_DONE}; never saved. */
    private int synthesisDoneCount;
    private DinoData dinoData = new DinoData();
    /** The hidden colours of the Edit data and of the run. */
    private HiddenColours.SavedCompound addedSave = HiddenColours.SavedCompound.EMPTY;
    private boolean synthesizing;
    /** True when this block entity loaded the save of an old Sequencer's core cell. */
    private boolean oldSequencer;
    /** The drive changes of the view version ({@link #viewVersion}); never saved. */
    private final SequencerEditState editState = new SequencerEditState();

    /**
     * Makes the block entity; the Sequencer's block entity type calls this.
     *
     * @param pos   the master cell
     * @param state the master's block state
     */
    public SequencerBlockEntity(BlockPos pos, BlockState state) {
        super(BlockInit.SEQUENCER.masterType().get(), pos, state, SequencerMachine.DEFINITION);
    }

    /**
     * Makes the server menu of a player who opens the screen; only the server calls it. First the
     * drive in the slot gets an id when it has none ({@link #nameDrive}) and takes the hatches that
     * wait for it ({@link #takeHatchNews}), and the Edit data loses a sure pick that the drive does
     * not allow ({@link #dropLostSure}).
     */
    @Override
    protected MachineMenu createMenu(int containerId, Inventory inventory) {
        if (this.level instanceof ServerLevel server) {
            boolean changed = nameDrive(server);
            changed |= takeHatchNews(server);
            changed |= dropLostSure();
            if (changed) {
                setChanged();
            }
        }
        return new SequencerMenu(containerId, inventory, this);
    }

    /** Only the plain housing can use the idle block model. */
    @Override
    protected boolean hasStaticModel() {
        return dye().isNone();
    }

    @Override
    protected boolean hasScreens() {
        return true;
    }

    /** Returns the sequencing task, then the synthesis task. */
    @Override
    protected List<MachineTask> createTasks() {
        return List.of(this.sequence, this.synthesis);
    }

    /**
     * Returns {@code NO_INPUT} while a sample waits for a drive or synthesis is switched on
     * with an input missing. Returns {@code OUTPUT_FULL} while a sequencing run holds at its
     * end for room in the leftover slot, or synthesis is switched on with an item in its output
     * slot. It also works out why synthesis cannot start or waits ({@link
     * SynthesisTask#updateBlock}), for the Synthesis tab.
     */
    @Override
    protected int findIssues() {
        this.synthesis.updateBlock();
        boolean hasDrive =
                getItem(SequencerMachine.SLOT_STORAGE).getItem() instanceof DiskStorageItem;
        boolean hasSample = SequencerMachine.isSample(getItem(SequencerMachine.SLOT_DNA_INPUT));
        boolean synthesisWaits = this.synthesizing && this.synthesis.inputMissing();
        int issues = (hasSample && !hasDrive) || synthesisWaits
                ? 1 << MachineIssue.NO_INPUT.bit()
                : 0;
        if (this.sequence.waitsForRoom()
                || (this.synthesizing && this.synthesis.outputHoldsItem())) {
            issues |= 1 << MachineIssue.OUTPUT_FULL.bit();
        }
        return issues;
    }

    /**
     * Returns the sum of the draws of the running jobs (decision 7, D506): the sequencing draw of
     * the drive in the slot ({@link SequenceTask#drawFePerTick}: 20 FE with a Hard Drive, 42 with
     * an SSD by default) while sequencing runs, plus the synthesis draw of the chip
     * ({@link #calculateEnergyConsumption}) while synthesis runs; 0 while both are idle. At most
     * the buffer's size, because a tick is paid from the buffer. Allocates nothing.
     */
    @Override
    public int powerDraw() {
        return drawWith(this.synthesis.running());
    }

    /**
     * Returns the draw of a tick with synthesis on or off: the one sum of {@link #powerDraw} and
     * of the power that Begin needs.
     *
     * @param synthesis true to add the synthesis draw
     * @return the draw in FE, at most the buffer's size
     */
    int drawWith(boolean synthesis) {
        int draw = synthesis ? calculateEnergyConsumption() : 0;
        if (this.sequence.running()) {
            draw += this.sequence.drawFePerTick();
        }
        return limitedDraw(draw);
    }

    /**
     * Returns the synthesis draw per tick of the chip tier
     * ({@code power.machine_draw.sequencer.synthesis}: 20 FE with no chip, then 30, 55 and 115 by
     * default).
     *
     * @return the draw in FE per tick
     */
    public int calculateEnergyConsumption() {
        return NublarConfig.sequencerSynthesisDrawFePerTick(tier(SequencerMachine.CHIP_UPGRADE));
    }

    /** Returns the water store, which pipes fill through any cell; nothing comes out of it. */
    @Override
    protected FluidTank machineTank() {
        return this.synthesis.waterTank();
    }

    /**
     * Takes the ingredients in on a finished machine, as the Processor takes its water bucket. The
     * tiers are new here, so a tank that went in or out counts at once.
     */
    @Override
    protected void prepareInputs() {
        if (isAssembled()) {
            this.synthesis.takeIngredients();
        }
    }

    /** Returns the Edit tab's data: the species and genes of the next synthesis. */
    public DinoData getDinoData() {
        return this.dinoData;
    }

    /**
     * Sets the Edit tab's data; the server sends it to the clients that see the Sequencer. The old
     * colour of a layer that gets another one can become its hidden colour, and another base
     * species or another drive starts with no hidden colour ({@link HiddenColours#afterEdit}).
     *
     * @param dinoData the new data; the block entity keeps this object
     */
    public void setDinoData(DinoData dinoData) {
        this.addedSave = this.addedSave.with(hiddenColours().afterEdit(this.dinoData, dinoData));
        this.dinoData = dinoData;
        markSyncDirty();
        setChanged();
    }

    /**
     * Returns the hidden colours of the Edit data's layers (D927), for the view of the player at
     * the screen and for the next synthesis run. They belong to the drive of the Edit data ({@link
     * EditRules#isOfAnotherDrive}). In the save and in no update tag: none on the client.
     */
    public HiddenColours hiddenColours() {
        return this.addedSave.colours();
    }

    /**
     * Returns the hidden colours of the genome that Begin gave the synthesis run, for its syringe;
     * none with no run, and for a run of a save without them. As {@link #hiddenColours}, in the
     * save and in no update tag.
     */
    HiddenColours runHiddenColours() {
        return this.addedSave.runColours();
    }

    /**
     * Returns the view version (D927): the changes of the drive data in the slot that the Sequencer
     * did not write, plus {@link RuleReloads#count}; it only grows. In no save and no update tag.
     */
    public int viewVersion() {
        return this.editState.driveChanges() + RuleReloads.count();
    }

    /** Sends the Edit data to the clients again, as after a refused edit: a screen lets go. */
    public void resyncGenome() {
        markSyncDirty();
    }

    /**
     * Checks the edit wish of a player at the screen against the drive in the slot ({@link
     * EditRules#check}, F1.5 Task 10) and, when it passes, stores the server's own copy ({@link
     * EditRules#storedGenome}): the colours that the colour rules give, the sure flag of the click
     * or of the stored genome, the drive's id as its source and no rolled value. A drive with no id
     * gets one first, as at a screen opening ({@link #nameDrive}), so the copy can name it: the
     * screen's check passes a drive that went in after the screen opened. A named variant that the
     * drive no longer allows leaves the wish before the check, so the other edits are stored ({@link
     * NamedVariants#withoutLostPick}). The stored genome counts only for the drive that it was
     * edited on ({@link EditRules#ownEdits}): the first edit on another drive is stored alone, and
     * the edits of the first drive are gone from then on. A wish that names another drive than the
     * one in the slot was made from the edits of that drive, before a swap: it is refused ({@link
     * EditVerdict#STALE_VIEW}). An empty slot is refused here ({@link EditVerdict#NO_DRIVE}),
     * because the check cannot tell it from a blank drive. A refused wish changes nothing, and the
     * genome goes to the clients again, so the screen that sent the wish takes the stored genome
     * back. The server thread only.
     *
     * @param wish the genome that the screen sent; not kept
     * @param base the facts of the wish's base species
     * @return {@link EditVerdict#OK}, or the reason of the refusal
     */
    public EditVerdict applyEdit(DinoData wish, BaseSpecies base) {
        if (this.level instanceof ServerLevel server && nameDrive(server)) {
            setChanged();
        }
        DriveData drive = driveInSlot();
        if (drive == null || !drive.hasId()) {
            markSyncDirty();
            return EditVerdict.NO_DRIVE;
        }
        EditContext context = EditContext.of(drive, base);
        wish = NamedVariants.withoutLostPick(wish, this.dinoData, context);
        EditVerdict verdict =
                EditRules.isOfAnotherDrive(wish, drive)
                        ? EditVerdict.STALE_VIEW
                        : EditRules.check(wish, context, this.dinoData);
        if (verdict == EditVerdict.OK) {
            setDinoData(EditRules.storedGenome(wish, context, this.dinoData));
        } else {
            markSyncDirty();
        }
        return verdict;
    }

    /**
     * Saves a colour preset of a player at the screen on the drive in the slot, under the base
     * species of the Edit data that the drive has ({@link #editsInSlot}, D584), when {@link
     * ColourPresets#check} passes; with no drive in the slot it refuses with {@link
     * EditVerdict#NO_DRIVE}. Two colours of one shade are saved apart ({@link
     * ApplyColours#resolvedPreset}). The genome does not change, and a refused preset changes
     * nothing. The server thread only.
     *
     * @param colours the layer colours of the preset; not kept
     * @param shown the dinosaur that the player's Edit tab shows, which {@link #checkShown} allows
     * @param base the facts of the base species of {@link #editsInSlot} for that dinosaur
     * @return {@link EditVerdict#OK}, or the reason of the refusal
     */
    public EditVerdict saveColourPreset(
            Map<VariantLayer, LayerColour> colours, EntityType<?> shown, BaseSpecies base) {
        DriveData drive = driveInSlot();
        if (drive == null) {
            return EditVerdict.NO_DRIVE;
        }
        EditContext context = EditContext.of(drive, base);
        EditVerdict verdict = ColourPresets.check(colours, context);
        DinoData edits = editsInSlot(shown);
        if (verdict == EditVerdict.OK
                && rewriteDrive(drive, drive.withColourPreset(
                        edits.getBaseDino(),
                        ApplyColours.resolvedPreset(colours, edits, context)))) {
            setChanged();
        }
        return verdict;
    }

    /** A click on any cell colours the body. */
    @Override
    protected boolean takesDye() {
        return true;
    }

    /** Returns true while synthesis is switched on. On the client, the last synced value. */
    public boolean isSynthesizing() {
        return this.synthesizing;
    }

    /**
     * Returns why Begin cannot start a run, or, while synthesis is switched on, why the run waits:
     * the first reason that holds, {@code NONE} when nothing does. {@code WAIT} before the first
     * rules check. Server only: the client reads {@link #DATA_SYNTHESIS_BLOCK}.
     */
    public SynthesisBlock synthesisBlock() {
        return this.synthesis.block();
    }

    /**
     * Returns true when Begin can start a run: synthesis is switched off and {@link
     * #synthesisBlock} names no reason.
     */
    public boolean canSynth() {
        return !this.synthesizing && synthesisBlock() == SynthesisBlock.NONE;
    }

    /**
     * Starts a GameTest run only. Skips the drive check for stored edits because a fixture can
     * supply its own species facts. The base still needs enough DNA to clone.
     *
     * @param picked the picked dinosaur, or null for none
     * @return true when the run started
     */
    public boolean beginSynthesis(@Nullable EntityType<?> picked) {
        return startSynthesis(picked, null);
    }

    /**
     * Gives the run the genome that the Edit tab shows for the drive in the slot (D931, {@link
     * EditRules#genomeToPrint}): the Edit data when they were made on this drive and it allows
     * them, else their form for the Edit tab, else a clean genome of their base; for edits of
     * another drive always a clean one, of that drive's own dinosaur when it cannot make their
     * base ({@link DefaultBase#forEdits}). The Edit data themselves stay. Edit data with no
     * dinosaur base take the drive's default base first. A late Begin never stops a run.
     *
     * @param picked the dinosaur of the Sequence tab's selection, which Edit data with no dinosaur
     *               base takes when the drive holds it at the clone threshold; null for none
     * @param base the server's facts for the base that the run prints ({@link #dinosaurBase} of
     *             the pick); Begin takes that base only after its checks
     * @return true when the run started
     * @throws NullPointerException if the base facts are null
     */
    public boolean beginSynthesis(@Nullable EntityType<?> picked, BaseSpecies base) {
        return startSynthesis(picked, Objects.requireNonNull(base, "base"));
    }

    private boolean startSynthesis(@Nullable EntityType<?> picked, @Nullable BaseSpecies base) {
        if (this.synthesizing || !this.synthesis.canBegin(picked) || !takeDinosaurBase(picked)) {
            return false;
        }
        beginRun(dinosaurBase(picked), base);
        switchSynthesis(true);
        return true;
    }

    /**
     * Gives the run the genome and the hidden colours that Begin chooses ({@link
     * SequencerEditState#runStart}). For a dinosaur base a drive with no id gets one first.
     *
     * @param type the base that the run prints ({@link #dinosaurBase})
     * @param base the facts of that base; null for a GameTest run that prints the Edit data
     */
    private void beginRun(@Nullable EntityType<?> type, @Nullable BaseSpecies base) {
        EditContext context = null;
        // When the stored base was missing, takeDinosaurBase just checked a clean genome.
        if (base != null && base.dinosaur()) {
            if (this.level instanceof ServerLevel server && nameDrive(server)) {
                setChanged();
            }
            DriveData drive = DriveData.fromStack(getItem(SequencerMachine.SLOT_STORAGE));
            context = EditContext.of(drive, base);
        }
        var start = SequencerEditState.runStart(
                this.dinoData, type, hiddenColours(), context, this.level.registryAccess());
        this.synthesis.begin(start.genome());
        this.addedSave = this.addedSave.withRun(start.hidden());
    }

    /**
     * Cancel: switches synthesis off, takes the share of the ingredients that the run has used and
     * sets its progress to 0 ({@link SynthesisTask#cancel}). The bird Embryo Syringe stays in its
     * slot, and the drive is not read. Does nothing while synthesis is off.
     */
    public void cancelSynthesis() {
        if (!this.synthesizing) {
            return;
        }
        this.synthesis.cancel();
        switchSynthesis(false);
    }

    /**
     * Sets the switch, works out the reason for the new state and tells the clients. Off ends the
     * run, so its hidden colours go.
     */
    private void switchSynthesis(boolean on) {
        this.synthesizing = on;
        if (!on) {
            this.addedSave = this.addedSave.withRun(HiddenColours.NONE);
        }
        this.synthesis.updateBlock();
        markSyncDirty();
        setChanged();
    }

    /**
     * Asks for a rules check and marks the chunk for saving after a pipe filled the water store. It
     * does nothing with the chunk while the block entity has no level.
     */
    void synthesisStoresChanged() {
        markRulesDirty();
        if (this.level != null) {
            this.level.blockEntityChanged(this.worldPosition);
        }
    }

    /**
     * Counts a run that ended with a syringe ({@link #DATA_SYNTHESIS_DONE}) and switches off. An
     * open screen shows each count as a run that ends now, so a replay counts none.
     */
    void synthesisDone() {
        if (!replaying()) {
            this.synthesisDoneCount = (this.synthesisDoneCount + 1) % SYNTHESIS_DONE_LIMIT;
        }
        switchSynthesis(false);
    }

    /** Starts or cancels a GameTest run without a pick. */
    public void toggleSynth() {
        toggleSynth(null);
    }

    /**
     * Starts a GameTest run with a pick ({@link #beginSynthesis(EntityType)}) when synthesis is
     * off, and cancels it ({@link #cancelSynthesis}) when it is on.
     *
     * @param picked the picked dinosaur, or null for none
     */
    public void toggleSynth(@Nullable EntityType<?> picked) {
        if (this.synthesizing) {
            cancelSynthesis();
        } else {
            beginSynthesis(picked);
        }
    }

    /**
     * Returns true when the Edit data has a dinosaur base for synthesis. Edit data with none, such
     * as that of a Sequencer that no edit has touched (its save gives it the Pig, P131), takes the
     * drive's default base first ({@link DefaultBase#of}): the server checks and stores a clean
     * genome of it as it does an edit ({@link #applyEdit}), so the synthesized embryo has the base
     * that the Edit tab shows: the picked dinosaur when the drive holds it at the clone threshold,
     * else the drive's first dinosaur by id at the threshold. Edit data with a dinosaur base stays,
     * so a late pick never replaces a genome that a player's edit stored ({@code BasePickPayload}).
     * Edits of another drive stay too, also when Begin prints this drive's own dinosaur. With no
     * drive, no dinosaur DNA, or no dinosaur at the threshold ({@link DefaultBase#missing}), the
     * Edit data stays and this returns false. A clean genome has no look, variant or colour pick,
     * the only picks that read the species record, so the facts come from the ids and tags alone
     * ({@code BaseSpecies.of} with no projection): this package names no class of the data package
     * (no package cycle).
     *
     * @param picked the dinosaur that the client picks, or null for none
     * @return true when the Edit data has a dinosaur base now
     */
    public boolean takeDinosaurBase(@Nullable EntityType<?> picked) {
        EntityType<?> base = dinosaurBase(picked);
        if (base == null || DefaultBase.isDinosaur(this.dinoData.getBaseDino())) {
            return base != null;
        }
        BaseSpecies facts = BaseSpecies.of(base, (SpeciesProjection) null);
        return applyEdit(DefaultBase.cleanGenome(base), facts) == EditVerdict.OK;
    }

    /**
     * Returns the dinosaur base that Begin prints: the one of the Edit data, else the drive's own
     * one for this pick ({@link DefaultBase#forEdits}), which {@link #takeDinosaurBase} takes for
     * Edit data with none. Writes nothing, so Begin can read the facts of the base before its
     * checks.
     *
     * @param picked the dinosaur that the client picks, or null for none
     * @return the base, or null when the Edit data and the drive give none
     */
    public @Nullable EntityType<?> dinosaurBase(@Nullable EntityType<?> picked) {
        EntityType<?> stored = this.dinoData.getBaseDino();
        boolean hasBase = DefaultBase.isDinosaur(stored);
        DriveData drive = driveInSlot();
        EditGates gates = NublarConfig.editing().gates();
        if (drive == null
                || !hasBase
                        && DefaultBase.missing(drive, DefaultBase::isDinosaur, gates)
                                != DefaultBase.Missing.NONE) {
            return hasBase ? stored : null;
        }
        return DefaultBase.forEdits(
                this.dinoData, drive, DefaultBase::isDinosaur, gates, picked);
    }

    /**
     * Returns the Edit data that the drive in the slot has ({@link EditRules#ownEdits}), for the
     * server's answers to the Edit tab: the stored ones, or a clean genome while they are of
     * another drive. Its base is the one of {@link #dinosaurBase} for the dinosaur that the
     * player's Edit tab shows.
     *
     * @param shown the dinosaur that a request of the Edit tab names, or null for an answer to no
     *     request, as the server does not know the row that a player selects on the Sequence tab
     * @return the genome; it can be the stored one, so the caller must not change it
     */
    public DinoData editsInSlot(@Nullable EntityType<?> shown) {
        DriveData drive = driveInSlot();
        return drive == null
                ? this.dinoData
                : EditRules.ownEdits(this.dinoData, drive, dinosaurBase(shown));
    }

    /**
     * Returns whether this Sequencer takes a request of the Edit tab that names the dinosaur which
     * the tab shows ({@link DefaultBase#checkShown}). With no drive in the slot it takes each one,
     * and the answer to the request says what is missing.
     *
     * @param shown the dinosaur that the request names
     * @return {@link EditVerdict#OK}, or the reason of the refusal
     */
    public EditVerdict checkShown(EntityType<?> shown) {
        DriveData drive = driveInSlot();
        return drive == null
                ? EditVerdict.OK
                : DefaultBase.checkShown(
                        this.dinoData,
                        drive,
                        DefaultBase::isDinosaur,
                        NublarConfig.editing().gates(),
                        shown);
    }

    /**
     * Returns the values that the Sequence tab and the Synthesis tab read, at the {@code DATA_}
     * indices of this class: the server reads them now at each read. The menu sends them to its
     * client, each as a signed short.
     *
     * @return the data; game-thread only
     */
    public ContainerData sequencerData() {
        return this.sequencerData;
    }

    /**
     * Returns how many times this Sequencer played one of its sounds on the server since it was
     * made or loaded. Visible for GameTests only: they live in {@code gametest} and {@code
     * gametest.machine}, so package-private access cannot reach them, and the Sequencer's block
     * entity type has no test subclass. No game code calls it.
     *
     * @param sound one of the sound suppliers of {@link SequencerMachine}, such as {@link
     *     SequencerMachine#FINISHED_SOUND}
     * @return the count; 0 for any other supplier
     */
    public int soundsPlayed(Supplier<SoundEvent> sound) {
        int index = COUNTED_SOUNDS.indexOf(sound);
        return index < 0 ? 0 : this.soundCounts[index];
    }

    /** Selects the synthesis completion sound for the synthesis task (D567). */
    @Override
    protected @Nullable Supplier<SoundEvent> finishedSound(int taskIndex) {
        return taskIndex == SequencerMachine.SYNTHESIS_TASK
                ? SequencerMachine.SYNTHESIS_FINISHED_SOUND
                : super.finishedSound(taskIndex);
    }

    /** Plays the sound, then counts it on the server ({@link #soundsPlayed}). */
    @Override
    protected void playStateSound(@Nullable Supplier<SoundEvent> event) {
        if (replaying()) {
            return;
        }
        super.playStateSound(event);
        if (event == null || this.level == null || this.level.isClientSide()) {
            return;
        }
        int index = COUNTED_SOUNDS.indexOf(event);
        if (index >= 0) {
            this.soundCounts[index]++;
        }
    }

    /**
     * Plays the door sound of the flip at the master: {@link SequencerMachine#DOOR_OPEN_SOUND} when
     * the first player opens the screen, {@link SequencerMachine#DOOR_CLOSE_SOUND} when the last one
     * closes it.
     */
    @Override
    protected void screenFlipped(boolean open) {
        playStateSound(
                open ? SequencerMachine.DOOR_OPEN_SOUND : SequencerMachine.DOOR_CLOSE_SOUND);
    }

    /**
     * Returns 1 for a drive, so the drive slot holds one drive and a run writes exactly one, and
     * for a water bucket, also one that stacks; for any other item the container's limit. Each of
     * the two goes into no other slot. The menu's slots and the loaders' item wrappers ask this
     * limit for each item.
     */
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return goesInAlone(stack) ? ONE_ITEM_LIMIT : super.getMaxStackSize(stack);
    }

    /** Returns true for a drive and a water bucket: their slots hold one item. */
    private static boolean goesInAlone(ItemStack stack) {
        return stack.getItem() instanceof DiskStorageItem || stack.is(Items.WATER_BUCKET);
    }

    /**
     * Adds one rule to the framework's: the drive slot takes a drive, and the water slot a water
     * bucket, only while it is empty. A vanilla hopper grows a stack in a slot up to the item's own
     * limit, so this keeps a hopper from putting a second one in.
     */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return super.canPlaceItem(slot, stack)
                && (!goesInAlone(stack) || getItem(slot).isEmpty());
    }

    /** Adds one rule to the framework's: only an empty bucket comes out of the water slot. */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return (slot != SequencerMachine.SLOT_WATER || stack.is(Items.BUCKET))
                && super.canTakeItemThroughFace(slot, stack, side);
    }

    /**
     * Lets the sequencing run check its drive and sample ({@link SequenceTask#slotsChanged}), then
     * marks the block entity changed as the framework does. Every slot change ends here, so a
     * swapped drive or sample starts the run again at once; the ingredients go in at the next tick
     * ({@link #prepareInputs}). A pipe that only tests a transfer changes nothing: the item
     * wrappers of both loaders call this method when a transaction is committed, never for a
     * proposed slot content ({@code SequencerPipeGameTests}). After the run's check, the drive
     * takes the hatches that wait for it ({@link #takeHatchNews}), and the Edit data loses a sure
     * pick that the drive does not allow ({@link #dropLostSure}).
     */
    @Override
    public void setChanged() {
        if (this.level instanceof ServerLevel server) {
            this.editState.seeDrive(driveInSlot());
            this.sequence.slotsChanged();
            // After the run's check, so a drive that just went in has started the run again.
            takeHatchNews(server);
            dropLostSure();
        }
        super.setChanged();
    }

    /**
     * Takes the sure flag off the Edit data when the drive in the slot does not allow a sure pick
     * any more ({@link EditRules#withoutLostSure}): a slot change can bring a drive with less DNA
     * or fewer edit slots. It never sets the flag: only the player's click does (D906). The gender
     * choice stays. With no drive in the slot nothing changes, so a drive taken out leaves the
     * genome as it was; nor with another drive than the one of the edits, so the first drive has
     * its sure pick when it is back ({@link EditRules#isOfAnotherDrive}). The caller marks the
     * change.
     *
     * @return true when the Edit data changed
     */
    private boolean dropLostSure() {
        DinoData genome = this.dinoData;
        DriveData drive = genome.genderSure() ? driveInSlot() : null;
        if (drive == null || EditRules.isOfAnotherDrive(genome, drive)) {
            return false;
        }
        DinoData kept = EditRules.withoutLostSure(genome, drive, NublarConfig.editing().gates());
        if (kept == genome) {
            return false;
        }
        this.dinoData = kept;
        markSyncDirty();
        return true;
    }

    /**
     * Gives the drive in the slot an id when it has none (F1.5 Task 9). Opening the screen,
     * applying an edit or pressing Begin can give it an id. A pipe or hopper transfer alone
     * leaves the stack unchanged, so a new drive that goes in and out again still stacks with
     * other new ones. The caller marks the change.
     *
     * @return true when the drive changed
     */
    private boolean nameDrive(ServerLevel level) {
        DriveData drive = driveInSlot();
        return drive != null
                && drive.id().isEmpty()
                && rewriteDrive(drive, drive.withId(Mth.createInsecureUUID(level.getRandom())));
    }

    /**
     * Adds the hatches and failed eggs that wait for the drive in the slot in the world's hatch
     * ledger ({@link HatchLedger#collect}); a drive with no id has none. It runs at each slot
     * change, at the first tick after a load and when a player opens the screen, never in the
     * work loop. The caller marks the change. The first-tick hook repeats while part cells wait,
     * so when nothing waits this makes no object. In a replay the drive takes none, because the
     * hatches belong to now: {@link #afterReplay} takes them.
     *
     * @return true when the drive changed
     */
    private boolean takeHatchNews(ServerLevel level) {
        DriveData drive = replaying() ? null : driveInSlot();
        return drive != null
                && drive.hasId()
                && rewriteDrive(drive, HatchLedger.of(level).collect(drive));
    }

    @Override
    protected void afterReplay(ServerLevel level) {
        if (takeHatchNews(level)) {
            setChanged();
        }
    }

    /** Returns the data of the drive in the slot, or null when the slot holds no drive. */
    private @Nullable DriveData driveInSlot() {
        ItemStack stack = getItem(SequencerMachine.SLOT_STORAGE);
        return stack.getItem() instanceof DiskStorageItem ? DriveData.fromStack(stack) : null;
    }

    /**
     * Writes {@code after} onto the drive in the slot when it is not {@code before}, and tells the
     * sequencing run that the drive is the same one ({@link SequenceTask#driveRewritten}), so a
     * run in progress keeps its progress, and a drive that was there before a wait its credit. Its
     * own write raises no {@link #viewVersion}.
     *
     * @return true when the drive changed
     */
    private boolean rewriteDrive(DriveData before, DriveData after) {
        if (after.equals(before)) {
            return false;
        }
        ItemStack stack = getItem(SequencerMachine.SLOT_STORAGE);
        ItemStack old = stack.copy();
        after.saveTo(stack);
        this.editState.ownDrive(after);
        this.sequence.driveRewritten(old);
        stackRewritten(SequencerMachine.SLOT_STORAGE, old);
        return true;
    }

    @Override
    protected void slotsReplaced() {
        this.sequence.slotsReplaced();
    }

    /** The water, the sugar, the bone matter and the plant matter of the synthesis. */
    @Override
    protected int awayAmountCount() {
        return SynthesisTask.STORES;
    }

    @Override
    protected int awayAmount(int index) {
        return this.synthesis.store(index);
    }

    @Override
    protected void setAwayAmount(int index, int amount) {
        this.synthesis.setStore(index, amount);
    }

    /** Returns the water in mB that a running replay does not see ({@link #hiddenAwayAmount}). */
    int hiddenWaterMb() {
        return hiddenAwayAmount(0);
    }

    /** Adds the Edit data and the synthesis switch for the screen. */
    @Override
    protected void writeSync(ValueOutput output) {
        super.writeSync(output);
        output.store(DINO_DATA_TAG, DinoData.CODEC, this.dinoData);
        output.putBoolean(SYNTHESIZING_TAG, this.synthesizing);
    }

    /** Reads the Edit data and the synthesis switch from the sync. */
    @Override
    protected void readSync(ValueInput input) {
        super.readSync(input);
        this.dinoData = input.read(DINO_DATA_TAG, DinoData.CODEC).orElseGet(DinoData::new);
        this.synthesizing = input.getBooleanOr(SYNTHESIZING_TAG, false);
    }

    /**
     * Writes the four levels and the genome of a synthesis run ({@link SynthesisTask#save}), the
     * Edit data, the synthesis switch, the dye colour (by its name; none written when there is
     * none) with those of the parts when they differ, the sequencing run's hold and sample
     * ({@link SequenceTask#save}) and the hidden colours of the Edit data and of the synthesis run.
     */
    @Override
    protected void saveMachine(ValueOutput output) {
        this.synthesis.save(output);
        output.store(DINO_DATA_TAG, DinoData.CODEC, this.dinoData);
        output.putBoolean(SYNTHESIZING_TAG, this.synthesizing);
        dye().saveBody(output);
        this.sequence.save(output);
        this.addedSave.saveInto(added());
        if (this.oldSequencer) {
            output.putBoolean(OLD_SEQUENCER_TAG, true);
        }
    }

    /**
     * Reads what {@link #saveMachine} wrote; a value that is missing reads as 0 or empty. A save
     * with the old Sequencer's key marks this block entity for removal at its first tick
     * ({@link #beforePartCellCheck}).
     */
    @Override
    protected void loadMachine(ValueInput input) {
        this.synthesis.load(input);
        this.dinoData = input.read(DINO_DATA_TAG, DinoData.CODEC).orElseGet(DinoData::new);
        this.synthesizing = input.getBooleanOr(SYNTHESIZING_TAG, false);
        setDye(MachineDye.loadBody(input));
        this.sequence.load(input);
        this.addedSave = HiddenColours.SavedCompound.load(added());
        this.oldSequencer = input.read(OLD_SEQUENCER_TAG, Codec.BOOL).isPresent();
        this.editState.ownDrive(driveInSlot());
    }

    /**
     * Removes a Sequencer of before the framework, from a world saved before F1.4, with no drop;
     * decision 3 accepts the loss of its contents. The old Sequencer had eight cells in a 2×2×2
     * shape, and only its core cell had a block entity; each old cell loads as a Sequencer master
     * block with the base only. So this removes each {@code sequencer} block with no block entity
     * one block or less to the side of the core, on the core's layer or the one above, then the
     * core. A Sequencer of the framework is never one of them: its master always has a block
     * entity and its other cells are part blocks. The first pass updates no neighbour, as
     * {@code MachineBlock} removes part cells; the second sends the neighbour and shape updates.
     * Each removal writes one log line (D482).
     * <p>
     * A Sequencer of the framework lets its drive take the hatches that waited for it
     * ({@link #takeHatchNews}): this is the first tick after a load, with the level set. A repeat
     * while the part cells wait finds nothing new.
     */
    @Override
    protected void beforePartCellCheck(ServerLevel level) {
        if (!this.oldSequencer) {
            if (takeHatchNews(level)) {
                setChanged();
            }
            return;
        }
        Block sequencer = getBlockState().getBlock();
        BlockPos core = getBlockPos();
        List<BlockPos> cells = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(core.offset(-1, 0, -1), core.offset(1, 1, 1))) {
            if (!pos.equals(core) && level.isLoaded(pos) && level.getBlockState(pos).is(sequencer)
                    && level.getChunkAt(pos).getBlockEntity(pos, EntityCreationType.CHECK) == null) {
                cells.add(pos.immutable());
            }
        }
        cells.add(core);
        BlockState air = Blocks.AIR.defaultBlockState();
        for (BlockPos pos : cells) {
            level.setBlock(pos, air, OLD_CELL_REMOVAL_FLAGS);
        }
        for (BlockPos pos : cells) {
            level.updateNeighborsAt(pos, sequencer);
            air.updateNeighbourShapes(level, pos, Block.UPDATE_CLIENTS);
        }
        LOG.info("Removed a Sequencer from before F1.4 at {} ({} cells) with its contents (D482)",
                core, cells.size());
    }

    /**
     * The server's data of {@link #sequencerData}: it reads the values at each read, so an open
     * menu sends a value only when it changes. It ignores a write; the client menu keeps its own
     * copy.
     */
    private final class SequencerData implements ContainerData {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_SEQUENCING_PER_MILLE ->
                        SequencerBlockEntity.this.sequence.shownPerMille();
                case DATA_SEQUENCING_SECONDS_LEFT ->
                        Math.min(
                                Short.MAX_VALUE,
                                SequencerBlockEntity.this.sequence.shownSecondsLeft());
                case DATA_WATER_LEVEL -> SequencerBlockEntity.this.synthesis.shownWaterMb();
                case DATA_BONE_MATTER_LEVEL ->
                        SequencerBlockEntity.this.synthesis.shownBoneMatter();
                case DATA_SUGAR_LEVEL -> SequencerBlockEntity.this.synthesis.shownSugar();
                case DATA_PLANT_MATTER_LEVEL ->
                        SequencerBlockEntity.this.synthesis.shownPlantMatter();
                case DATA_SYNTH_TIME ->
                        Math.min(Short.MAX_VALUE, SequencerBlockEntity.this.synthesis.progressTicks());
                case DATA_MAX_PLANT_MATTER_LEVEL ->
                        SequencerBlockEntity.this.synthesis.matterLimit();
                case DATA_MAX_WATER_LEVEL -> SequencerBlockEntity.this.synthesis.waterLimitMb();
                case DATA_MAX_SYNTH_TIME ->
                        Math.min(
                                Short.MAX_VALUE,
                                SequencerBlockEntity.this.synthesis.currentRunTimeTicks());
                case DATA_SAMPLE_FULL ->
                        SequencerBlockEntity.this.sequence.sampleIsFull() ? 1 : 0;
                case DATA_WATER_COST -> NublarConfig.sequencerWaterPerRunMb();
                case DATA_SUGAR_COST -> NublarConfig.sequencerSugarPerRun();
                case DATA_BONE_MATTER_COST -> NublarConfig.sequencerBoneMatterPerRun();
                case DATA_PLANT_MATTER_COST -> NublarConfig.sequencerPlantMatterPerRun();
                case DATA_SYNTHESIS_BLOCK -> synthesisBlock().id();
                case DATA_SYNTHESIS_DONE -> SequencerBlockEntity.this.synthesisDoneCount;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // The values are the Sequencer's own; only the client menu stores what it is sent.
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    }
}
