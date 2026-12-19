package net.dumbcode.projectnublar.block.entity;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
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
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.item.ComputerChipItem;
import net.dumbcode.projectnublar.item.DiskStorageItem;
import net.dumbcode.projectnublar.item.TankItem;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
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
 *       slots fill four levels, up to the limits of the tank upgrade. The intake runs at each slot
 *       change on the server ({@link #setChanged}) and takes all that fits; an idle machine does
 *       no work on a tick.</li>
 *   <li><b>Synthesis</b> (task 1, {@link SynthesisTask}): while switched on ({@link #toggleSynth})
 *       and while the inputs are there, it fills an empty test tube with the Edit tab's
 *       {@link DinoData}; its run time is the chip's synthesis time.</li>
 * </ol>
 * Both jobs can run at once, and then the Sequencer draws the sum of their draws (D506,
 * {@link #powerDraw}). The framework pays each tick from the 1,000 FE buffer and raises
 * {@code NO_POWER}; this class raises {@code NO_INPUT} and {@code OUTPUT_FULL}
 * ({@link #findIssues}).
 * <p>
 * A player dyes the finished Sequencer with a use of a vanilla dye on any cell
 * ({@link #useHeldItem}); the colour is saved and synced ({@link #dyeColor}). On the client each
 * sync writes the colour into {@link SequencerDyeCache#client()}, where the block tint of the idle
 * block model reads it, and a new colour asks for the chunk section to be built again; a removed
 * block entity takes its entry away ({@link #setRemoved}).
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
    /** The menu data index of the water level in mB. */
    public static final int DATA_WATER_LEVEL = 2;
    /** The menu data index of the bone matter level. */
    public static final int DATA_BONE_MATTER_LEVEL = 3;
    /** The menu data index of the sugar level. */
    public static final int DATA_SUGAR_LEVEL = 4;
    /** The menu data index of the plant matter level. */
    public static final int DATA_PLANT_MATTER_LEVEL = 5;
    /** The menu data index of the synthesis progress in ticks. */
    public static final int DATA_SYNTH_TIME = 6;
    /** The menu data index of the limit of the bone matter, sugar and plant matter levels. */
    public static final int DATA_MAX_PLANT_MATTER_LEVEL = 7;
    /** The menu data index of the water limit in mB. */
    public static final int DATA_MAX_WATER_LEVEL = 8;
    /**
     * The menu data index of the synthesis run time in ticks: the chip's (at most 12,000), or the
     * turbo time.
     */
    public static final int DATA_MAX_SYNTH_TIME = 9;
    /**
     * The menu data index of 1 while the drive already has all the DNA of the sample in the input
     * slot, so that no run starts; else 0. It names no species, also for an unidentified sample.
     */
    public static final int DATA_SAMPLE_FULL = 10;
    /** The number of menu data values of {@link #sequencerData}. */
    public static final int DATA_COUNT = 11;

    /**
     * The mod's logger, the one that {@code Constants.LOG} holds: SLF4J keeps one logger per name.
     * It is looked up by the inlined mod name, because a use of {@code Constants.LOG} here would
     * make {@code block.entity} depend on the root package and close a package cycle
     * ({@code ArchitectureTest}).
     */
    private static final Logger LOG = LoggerFactory.getLogger(Constants.MOD_NAME);

    /** The save key of the water level. */
    private static final String WATER_LEVEL_TAG = "waterLevel";
    /** The save key of the bone matter level. */
    private static final String BONE_MATTER_LEVEL_TAG = "boneMatterLevel";
    /** The save key of the sugar level. */
    private static final String SUGAR_LEVEL_TAG = "sugarLevel";
    /** The save key of the plant matter level. */
    private static final String PLANT_MATTER_LEVEL_TAG = "plantMatterLevel";
    /** The save and sync key of the Edit data. */
    private static final String DINO_DATA_TAG = "DinoData";
    /** The save and sync key of the synthesis switch. */
    private static final String SYNTHESIZING_TAG = "isSynthesizing";
    /** The save and sync key of the dye colour; a Sequencer with no colour has no such key. */
    private static final String DYE_COLOR_TAG = "dye_color";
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

    /** The water limit with no tank, in mB. */
    private static final int DEFAULT_MAX_WATER_LEVEL = 1_000;
    /** The limit of the other three levels with no tank. */
    private static final int DEFAULT_MAX_PLANT_MATTER_LEVEL = 16;
    /** The water of one bucket, in mB. */
    private static final int WATER_PER_BUCKET = 1_000;
    /** The water of one synthesis run, in mB. */
    private static final int SYNTH_WATER_COST = 500;
    /** The bone matter, sugar and plant matter of one synthesis run, each. */
    private static final int SYNTH_RESOURCE_COST = 8;
    /** The synthesis draw with no chip, or with a chip other than iron and gold, in FE. */
    private static final int BASE_SYNTHESIS_DRAW_FE = 32;
    /** The synthesis draw that a gold chip adds, in FE. */
    private static final int GOLD_CHIP_EXTRA_DRAW_FE = 32;
    /** The synthesis draw that an iron chip adds, in FE. */
    private static final int IRON_CHIP_EXTRA_DRAW_FE = 16;
    /** The most drives that the drive slot holds, so a run writes exactly one drive. */
    private static final int DRIVE_SLOT_LIMIT = 1;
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
    private int waterLevel;
    private int boneMatterLevel;
    private int sugarLevel;
    private int plantMatterLevel;
    private DinoData dinoData = new DinoData();
    /** The hidden colours beside {@link #dinoData}, with the saved keys of a newer build. */
    private HiddenColours.SavedCompound addedSave = HiddenColours.SavedCompound.EMPTY;
    private boolean synthesizing;
    private @Nullable DyeColor dyeColor;
    /** True when this block entity loaded the save of an old Sequencer's core cell. */
    private boolean oldSequencer;
    /** The drive data in the slot as the Sequencer last saw them, null for none; never saved. */
    private @Nullable DriveData seenDrive;
    /** How often other drive data came into the slot since the load ({@link #viewVersion}). */
    private int driveChanges;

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

    @Override
    protected boolean hasScreens() {
        return true;
    }

    /** Returns the sequencing task, then the synthesis task. */
    @Override
    protected List<MachineTask> createTasks() {
        return List.of(this.sequence, new SynthesisTask(this));
    }

    /**
     * Returns {@code NO_INPUT} while a sample waits for a drive or synthesis is switched on
     * with an input missing. Returns {@code OUTPUT_FULL} while a sequencing run holds at its
     * end for room in the leftover slot.
     */
    @Override
    protected int findIssues() {
        boolean hasDrive =
                getItem(SequencerMachine.SLOT_STORAGE).getItem() instanceof DiskStorageItem;
        boolean hasSample = SequencerMachine.isSample(getItem(SequencerMachine.SLOT_DNA_INPUT));
        boolean synthesisWaits = this.synthesizing && !hasSynthesisInputs();
        int issues = (hasSample && !hasDrive) || synthesisWaits
                ? 1 << MachineIssue.NO_INPUT.bit()
                : 0;
        if (this.sequence.waitsForRoom()) {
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
        List<MachineTask> all = tasks();
        int draw = 0;
        if (all.get(SequencerMachine.SEQUENCE_TASK).running()) {
            draw += this.sequence.drawFePerTick();
        }
        if (all.get(SequencerMachine.SYNTHESIS_TASK).running()) {
            draw += calculateEnergyConsumption();
        }
        return Math.min(draw, getEnergyStorage().getCapacity());
    }

    /**
     * Returns the synthesis draw per tick: 32 FE, plus 32 with a gold chip or 16 with an iron
     * chip (the values of the Sequencer before the framework; F1.6 sets the synthesis draw).
     *
     * @return the draw in FE per tick
     */
    public int calculateEnergyConsumption() {
        Item chip = getItem(SequencerMachine.SLOT_CHIP).getItem();
        if (chip == ItemInit.GOLD_COMPUTER_CHIP.get()) {
            return BASE_SYNTHESIS_DRAW_FE + GOLD_CHIP_EXTRA_DRAW_FE;
        }
        if (chip == ItemInit.IRON_COMPUTER_CHIP.get()) {
            return BASE_SYNTHESIS_DRAW_FE + IRON_CHIP_EXTRA_DRAW_FE;
        }
        return BASE_SYNTHESIS_DRAW_FE;
    }

    /** Returns the Edit tab's data: the species and genes of the next synthesis. */
    public DinoData getDinoData() {
        return this.dinoData;
    }

    /**
     * Sets the Edit tab's data; the server sends it to the clients that see the Sequencer. The old
     * colour of a layer that gets another one can become its hidden colour, and another base
     * species starts with no hidden colour ({@link HiddenColours#afterEdit}).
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
     * the screen and for the tube. In the save and in no update tag: none on the client.
     */
    public HiddenColours hiddenColours() {
        return this.addedSave.colours();
    }

    /**
     * Returns the view version (D927): the changes of the drive data in the slot that the Sequencer
     * did not write, plus {@link RuleReloads#count}; it only grows. In no save and no update tag.
     */
    public int viewVersion() {
        return this.driveChanges + RuleReloads.count();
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
     * screen's check passes a drive that went in after the screen opened. An empty slot is refused
     * here ({@link EditVerdict#NO_DRIVE}), because the check cannot tell it from a blank drive. A
     * refused wish changes nothing, and the genome goes to the clients again, so the screen that
     * sent the wish takes the stored genome back. The server thread only.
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
        EditVerdict verdict = EditRules.check(wish, context, this.dinoData);
        if (verdict == EditVerdict.OK) {
            setDinoData(EditRules.storedGenome(wish, context, this.dinoData));
        } else {
            markSyncDirty();
        }
        return verdict;
    }

    /**
     * Saves a colour preset of a player at the screen on the drive in the slot, under the base
     * species of the Edit data (F1.5 Task 11, D584), when {@link ColourPresets#check} passes; with
     * no drive in the slot it refuses with {@link EditVerdict#NO_DRIVE}. Two colours of one shade
     * are saved apart ({@link ApplyColours#resolvedPreset}). The genome does not change, and a
     * refused preset changes nothing. The server thread only.
     *
     * @param colours the layer colours of the preset; not kept
     * @param base the facts of the Edit data's base species
     * @return {@link EditVerdict#OK}, or the reason of the refusal
     */
    public EditVerdict saveColourPreset(Map<VariantLayer, LayerColour> colours, BaseSpecies base) {
        DriveData drive = driveInSlot();
        if (drive == null) {
            return EditVerdict.NO_DRIVE;
        }
        EditVerdict verdict = ColourPresets.check(colours, EditContext.of(drive, base));
        if (verdict == EditVerdict.OK
                && rewriteDrive(
                        drive,
                        drive.withColourPreset(
                                this.dinoData.getBaseDino(),
                                ApplyColours.resolvedPreset(colours, this.dinoData, base)))) {
            setChanged();
        }
        return verdict;
    }

    /**
     * Returns the colour that a dye gave the Sequencer, or null when no dye has (Task 8). On the
     * client, the last synced colour.
     */
    public @Nullable DyeColor dyeColor() {
        return this.dyeColor;
    }

    /**
     * Takes a vanilla dye that a player uses on any cell of the finished Sequencer: on the server
     * the dye's colour becomes the Sequencer's ({@link #dyeColor}), and the stack loses one dye,
     * none for a creative player (lead decision L6). The colour that the Sequencer has already
     * changes nothing and uses nothing; so does a player who may not build (adventure mode, as on
     * a vanilla sign) or whom the lock refuses ({@code canOpen}, which shows the lock's message, as
     * for the upgrade slots). The use ends with any dye, also on the client, so a dye never opens
     * the screen. A colour change sends one sync.
     *
     * @param player the player who uses the stack
     * @param hand   the hand that holds the stack
     * @return true for a stack of a vanilla dye; false for any other stack
     */
    @Override
    protected boolean useHeldItem(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        DyeColor color = held.getItem() instanceof DyeItem ? held.get(DataComponents.DYE) : null;
        if (color == null) {
            return false;
        }
        if (this.level == null || this.level.isClientSide() || color == this.dyeColor
                || !player.mayBuild() || !canOpen(player)) {
            return true;
        }
        this.dyeColor = color;
        held.consume(1, player);
        markSyncDirty();
        setChanged();
        return true;
    }

    /** Returns true while synthesis is switched on. On the client, the last synced value. */
    public boolean isSynthesizing() {
        return this.synthesizing;
    }

    /**
     * Returns true when Begin may switch synthesis on: an empty test tube and enough of each
     * level are there, and the buffer holds more than one tick of the synthesis draw (the rule of
     * the Sequencer before the framework).
     */
    public boolean canSynth() {
        return hasSynthesisInputs()
                && getEnergyStorage().getEnergy() > calculateEnergyConsumption();
    }

    /**
     * Begin: switches synthesis on when it is off and {@link #canSynth} holds, and off when it is
     * on. When {@code canSynth} does not hold, it switches synthesis off and sets the synthesis
     * progress back to 0, as the Sequencer before the framework did. A run that stops in any other
     * way keeps its progress, as every framework task does. Edit data with no dinosaur base takes
     * the drive's default base first, and Begin refuses it when the drive gives none at the clone
     * threshold ({@link #takeDinosaurBase}): synthesis stays off and prints nothing. This is Begin
     * with no pick, as a menu button press and the GameTests send it.
     */
    public void toggleSynth() {
        toggleSynth(null);
    }

    /**
     * Begin with the dinosaur that the Synthesis tab sends from the Sequence tab's selection
     * ({@code BasePickPayload}): as {@link #toggleSynth()}, where Edit data with no dinosaur base
     * takes the picked dinosaur when the drive holds it at the clone threshold.
     *
     * @param picked the picked dinosaur, or null for none
     */
    public void toggleSynth(@Nullable EntityType<?> picked) {
        boolean canStart = canSynth();
        boolean on = canStart && !this.synthesizing && takeDinosaurBase(picked);
        if (on != this.synthesizing) {
            this.synthesizing = on;
            markSyncDirty();
        }
        if (!canStart
                && tasks().get(SequencerMachine.SYNTHESIS_TASK) instanceof SynthesisTask synthesis) {
            synthesis.restartRun();
        }
        setChanged();
    }

    /**
     * Returns true when the Edit data has a dinosaur base for synthesis. Edit data with none, such
     * as that of a Sequencer that no edit has touched (its save gives it the Pig, P131), takes the
     * drive's default base first ({@link DefaultBase#of}): the server checks and stores a clean
     * genome of it as it does an edit ({@link #applyEdit}), so the printed tube has the base that
     * the Edit tab shows: the picked dinosaur when the drive holds it at the clone threshold, else
     * the drive's first dinosaur by id at the threshold. Edit data with a dinosaur base stays, so
     * a late pick never replaces a genome that a player's edit stored ({@code BasePickPayload}).
     * With no drive, no dinosaur DNA, or no dinosaur at the threshold ({@link
     * DefaultBase#missing}), the Edit data stays and this returns false. A clean genome has no
     * look, variant or colour pick, the only picks that read the species record, so the facts come
     * from the ids and tags alone ({@code BaseSpecies.of} with no projection): this package names
     * no class of the data package (no package cycle).
     *
     * @param picked the dinosaur that the client picks, or null for none
     * @return true when the Edit data has a dinosaur base now
     */
    public boolean takeDinosaurBase(@Nullable EntityType<?> picked) {
        if (DefaultBase.isDinosaur(this.dinoData.getBaseDino())) {
            return true;
        }
        DriveData drive = driveInSlot();
        EditGates gates = NublarConfig.editing().gates();
        if (drive == null
                || DefaultBase.missing(drive, DefaultBase::isDinosaur, gates)
                        != DefaultBase.Missing.NONE) {
            return false;
        }
        EntityType<?> base = DefaultBase.of(drive, DefaultBase::isDinosaur, gates, picked);
        if (base == null) {
            return false;
        }
        BaseSpecies facts = BaseSpecies.of(base, (SpeciesProjection) null);
        return applyEdit(DefaultBase.cleanGenome(base), facts) == EditVerdict.OK;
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
     * Returns true when an empty test tube ({@link SequencerMachine#isEmptyTube}: no DNA or
     * synthesis data) and enough of each level for one run are there.
     */
    boolean hasSynthesisInputs() {
        return SequencerMachine.isEmptyTube(getItem(SequencerMachine.SLOT_EMPTY_TUBE_INPUT))
                && this.waterLevel >= SYNTH_WATER_COST
                && this.boneMatterLevel >= SYNTH_RESOURCE_COST
                && this.sugarLevel >= SYNTH_RESOURCE_COST
                && this.plantMatterLevel >= SYNTH_RESOURCE_COST;
    }

    /**
     * Returns the synthesis run time: the chip's synthesis time (D139: iron 7, gold 4, diamond 2
     * minutes), or 10 minutes with no chip; at least 1 tick, because a run takes at least one.
     */
    int synthesisRunTicks() {
        ItemStack chip = getItem(SequencerMachine.SLOT_CHIP);
        int ticks = chip.getItem() instanceof ComputerChipItem item
                ? item.getMaxSynthTime()
                : SynthesisTask.BASE_RUN_TIME_TICKS;
        return Math.max(1, ticks);
    }

    /**
     * Ends one synthesis run: the levels pay its cost, a new test tube with the Edit data and its
     * hidden colours goes to the output slot (in place of what is there, the rule before the
     * framework), the empty tube input loses one tube and synthesis switches off. Does nothing when
     * the rules no longer hold. Edit data that has no dinosaur base at the end, and that the drive
     * in the slot cannot give one ({@link #takeDinosaurBase}), switches synthesis off with nothing
     * printed or paid.
     */
    void finishSynthesis() {
        if (!this.synthesizing || !hasSynthesisInputs()) {
            return;
        }
        if (!takeDinosaurBase(null)) {
            // Edit data with no dinosaur base, such as a run saved before Begin checked it, and
            // the drive gives none now: nothing is printed and nothing is paid.
            this.synthesizing = false;
            markSyncDirty();
            return;
        }
        this.waterLevel -= SYNTH_WATER_COST;
        this.boneMatterLevel -= SYNTH_RESOURCE_COST;
        this.sugarLevel -= SYNTH_RESOURCE_COST;
        this.plantMatterLevel -= SYNTH_RESOURCE_COST;
        this.synthesizing = false;
        markSyncDirty();
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        this.dinoData.saveTo(tube);
        hiddenColours().saveTo(tube);
        setItem(SequencerMachine.SLOT_DNA_TEST_TUBE_OUTPUT, tube);
        removeItem(SequencerMachine.SLOT_EMPTY_TUBE_INPUT, 1);
    }

    /** Returns the water limit: the tank's synthesis water, else 1,000 mB. */
    private int maxWaterLevel() {
        return getItem(SequencerMachine.SLOT_TANK).getItem() instanceof TankItem tank
                ? tank.getSynthFluid()
                : DEFAULT_MAX_WATER_LEVEL;
    }

    /** Returns the limit of bone matter, sugar and plant matter: the tank's, else 16. */
    private int maxPlantMatterLevel() {
        return getItem(SequencerMachine.SLOT_TANK).getItem() instanceof TankItem tank
                ? tank.getSynthPlant()
                : DEFAULT_MAX_PLANT_MATTER_LEVEL;
    }

    /**
     * Returns 1 for a drive, so the drive slot holds one drive and a run writes exactly one; for
     * any other item the container's limit. A drive goes into no other slot. The menu's slots
     * and the loaders' item wrappers ask this limit for each item.
     */
    @Override
    public int getMaxStackSize(ItemStack stack) {
        return stack.getItem() instanceof DiskStorageItem
                ? DRIVE_SLOT_LIMIT
                : super.getMaxStackSize(stack);
    }

    /**
     * Adds one rule to the framework's: the drive slot takes a drive only while it is empty. A
     * vanilla hopper grows a stack in a slot up to the item's own limit, so this keeps a hopper
     * from putting a second drive in.
     */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return super.canPlaceItem(slot, stack)
                && (slot != SequencerMachine.SLOT_STORAGE || getItem(slot).isEmpty());
    }

    /**
     * Takes the ingredients in and lets the sequencing run check its drive and sample
     * ({@link SequenceTask#slotsChanged}), then marks the block entity changed as the framework
     * does. Every slot change ends here, so the levels take what their slots hold at once, and a
     * swapped drive or sample starts the run again at once. A pipe that only tests a transfer
     * changes nothing: the item wrappers of both loaders call this method when a transaction is
     * committed, never for a proposed slot content ({@code SequencerPipeGameTests}). After the
     * run's check, the drive takes the hatches that wait for it ({@link #takeHatchNews}), and the
     * Edit data loses a sure pick that the drive does not allow ({@link #dropLostSure}).
     */
    @Override
    public void setChanged() {
        if (this.level instanceof ServerLevel server) {
            seeDrive(driveInSlot());
            takeIngredients();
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
     * genome as it was. The caller marks the change.
     *
     * @return true when the Edit data changed
     */
    private boolean dropLostSure() {
        DinoData genome = this.dinoData;
        DriveData drive = genome.genderSure() ? driveInSlot() : null;
        if (drive == null) {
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
     * Fills the levels from the ingredient slots: one water bucket while 1,000 mB fit (the bucket
     * stays as an empty one), and as many bone matter, sugar and plant matter items as fit. It
     * changes the stacks in place; the caller marks the change.
     */
    private void takeIngredients() {
        NonNullList<ItemStack> items = getItems();
        if (items.get(SequencerMachine.SLOT_WATER).is(Items.WATER_BUCKET)
                && this.waterLevel <= maxWaterLevel() - WATER_PER_BUCKET) {
            this.waterLevel += WATER_PER_BUCKET;
            items.set(SequencerMachine.SLOT_WATER, new ItemStack(Items.BUCKET));
        }
        int limit = maxPlantMatterLevel();
        this.boneMatterLevel = take(items.get(SequencerMachine.SLOT_BONE_MATTER),
                TagInit.BONE_MATTER, this.boneMatterLevel, limit);
        this.sugarLevel = take(items.get(SequencerMachine.SLOT_SUGAR), TagInit.SUGAR,
                this.sugarLevel, limit);
        this.plantMatterLevel = take(items.get(SequencerMachine.SLOT_PLANT_MATTER),
                TagInit.PLANT_MATTER, this.plantMatterLevel, limit);
    }

    /** Moves as many items of the tag from the stack into a level as fit under the limit. */
    private static int take(ItemStack stack, TagKey<Item> tag, int level, int limit) {
        if (level >= limit || !stack.is(tag)) {
            return level;
        }
        int taken = Math.min(stack.getCount(), limit - level);
        stack.shrink(taken);
        return level + taken;
    }

    /**
     * Gives the drive in the slot an id when it has none (F1.5 Task 9): a random UUID, as vanilla
     * makes an entity's. Only a screen opening and an applied edit call it, so a drive that a pipe
     * or a hopper puts in stays the stack it was. The caller marks the change.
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
     * so when nothing waits this makes no object.
     *
     * @return true when the drive changed
     */
    private boolean takeHatchNews(ServerLevel level) {
        DriveData drive = driveInSlot();
        return drive != null
                && drive.hasId()
                && rewriteDrive(drive, HatchLedger.of(level).collect(drive));
    }

    /** Counts drive data in the slot that differ from the ones the Sequencer last saw. */
    private void seeDrive(@Nullable DriveData now) {
        this.driveChanges += Objects.equals(now, this.seenDrive) ? 0 : 1;
        this.seenDrive = now;
    }

    /** Returns the data of the drive in the slot, or null when the slot holds no drive. */
    private @Nullable DriveData driveInSlot() {
        ItemStack stack = getItem(SequencerMachine.SLOT_STORAGE);
        return stack.getItem() instanceof DiskStorageItem ? DriveData.fromStack(stack) : null;
    }

    /**
     * Writes {@code after} onto the drive in the slot when it is not {@code before}, and tells the
     * sequencing run that the drive is the same one ({@link SequenceTask#driveRewritten}), so a
     * run in progress keeps its progress. Its own write raises no {@link #viewVersion}.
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
        this.seenDrive = after;
        this.sequence.driveRewritten(old);
        return true;
    }

    /**
     * Adds the Edit data and the synthesis switch, which the screen reads, and the dye colour (none
     * written when there is none) to the sync data.
     */
    @Override
    protected void writeSync(ValueOutput output) {
        super.writeSync(output);
        output.store(DINO_DATA_TAG, DinoData.CODEC, this.dinoData);
        output.putBoolean(SYNTHESIZING_TAG, this.synthesizing);
        output.storeNullable(DYE_COLOR_TAG, DyeColor.CODEC, this.dyeColor);
    }

    /**
     * Reads the Edit data, the synthesis switch and the dye colour from the sync data; a missing
     * colour reads as none. On the client it writes the colour into the client's dye cache; when
     * that changes the colour, it asks for the chunk section to be built again, so the idle block
     * model takes the new colour through its block tint.
     */
    @Override
    protected void readSync(ValueInput input) {
        super.readSync(input);
        this.dinoData = input.read(DINO_DATA_TAG, DinoData.CODEC).orElseGet(DinoData::new);
        this.synthesizing = input.getBooleanOr(SYNTHESIZING_TAG, false);
        this.dyeColor = input.read(DYE_COLOR_TAG, DyeColor.CODEC).orElse(null);
        if (this.level != null
                && this.level.isClientSide()
                && SequencerDyeCache.client().put(this.worldPosition, this.dyeColor)) {
            BlockState state = getBlockState();
            // On the client this marks the sections around the master for a new build.
            this.level.sendBlockUpdated(this.worldPosition, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Marks the block entity removed, as the base does; on the client it also takes its entry out
     * of the client's dye cache.
     */
    @Override
    public void setRemoved() {
        super.setRemoved();
        if (this.level != null && this.level.isClientSide()) {
            SequencerDyeCache.client().remove(this.worldPosition);
        }
    }

    /**
     * Writes the four levels, the Edit data, the synthesis switch, the dye colour (by its name;
     * none written when there is none), the sequencing run's hold and sample
     * ({@link SequenceTask#save}) and the hidden colours.
     */
    @Override
    protected void saveMachine(ValueOutput output) {
        output.putInt(WATER_LEVEL_TAG, this.waterLevel);
        output.putInt(BONE_MATTER_LEVEL_TAG, this.boneMatterLevel);
        output.putInt(SUGAR_LEVEL_TAG, this.sugarLevel);
        output.putInt(PLANT_MATTER_LEVEL_TAG, this.plantMatterLevel);
        output.store(DINO_DATA_TAG, DinoData.CODEC, this.dinoData);
        output.putBoolean(SYNTHESIZING_TAG, this.synthesizing);
        output.storeNullable(DYE_COLOR_TAG, DyeColor.CODEC, this.dyeColor);
        this.sequence.save(output);
        this.addedSave.save(output);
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
        this.waterLevel = input.getIntOr(WATER_LEVEL_TAG, 0);
        this.boneMatterLevel = input.getIntOr(BONE_MATTER_LEVEL_TAG, 0);
        this.sugarLevel = input.getIntOr(SUGAR_LEVEL_TAG, 0);
        this.plantMatterLevel = input.getIntOr(PLANT_MATTER_LEVEL_TAG, 0);
        this.dinoData = input.read(DINO_DATA_TAG, DinoData.CODEC).orElseGet(DinoData::new);
        this.synthesizing = input.getBooleanOr(SYNTHESIZING_TAG, false);
        this.dyeColor = input.read(DYE_COLOR_TAG, DyeColor.CODEC).orElse(null);
        this.sequence.load(input);
        this.addedSave = HiddenColours.SavedCompound.load(input);
        this.oldSequencer = input.read(OLD_SEQUENCER_TAG, Codec.BOOL).isPresent();
        this.seenDrive = driveInSlot();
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
                        SequencerBlockEntity.this.sequence.shownSecondsLeft();
                case DATA_WATER_LEVEL -> SequencerBlockEntity.this.waterLevel;
                case DATA_BONE_MATTER_LEVEL -> SequencerBlockEntity.this.boneMatterLevel;
                case DATA_SUGAR_LEVEL -> SequencerBlockEntity.this.sugarLevel;
                case DATA_PLANT_MATTER_LEVEL -> SequencerBlockEntity.this.plantMatterLevel;
                // A stopped run keeps its ticks, and a faster chip or turbo can make the run shorter.
                case DATA_SYNTH_TIME ->
                        Math.min(
                                tasks().get(SequencerMachine.SYNTHESIS_TASK).progressTicks(),
                                tasks().get(SequencerMachine.SYNTHESIS_TASK).currentRunTimeTicks());
                case DATA_MAX_PLANT_MATTER_LEVEL -> maxPlantMatterLevel();
                case DATA_MAX_WATER_LEVEL -> maxWaterLevel();
                case DATA_MAX_SYNTH_TIME ->
                        tasks().get(SequencerMachine.SYNTHESIS_TASK).currentRunTimeTicks();
                case DATA_SAMPLE_FULL ->
                        SequencerBlockEntity.this.sequence.sampleIsFull() ? 1 : 0;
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
