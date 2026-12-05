package net.dumbcode.projectnublar.block.entity;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.item.ComputerChipItem;
import net.dumbcode.projectnublar.item.DiskStorageItem;
import net.dumbcode.projectnublar.item.TankItem;
import net.dumbcode.projectnublar.item.api.DNADataItem;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.dumbcode.projectnublar.sequencer.rule.SequenceRun;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk.EntityCreationType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The Sequencer's master block entity on the machine framework ({@link SequencerMachine}). It has
 * three jobs:
 * <ol>
 *   <li><b>Sequencing</b> (task 0): a sample in the DNA input goes onto the drive, and its empty
 *       tube or syringe goes to the leftover slot. In this task it keeps the rules of the
 *       Sequencer before the framework; F1.4 Task 4 replaces it with {@code SequenceTask}.</li>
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
 * {@code NO_POWER}; this class raises {@code NO_INPUT} ({@link #findIssues}).
 * <p>
 * The client reads the Edit data and the synthesis switch from the update tag
 * ({@link #writeSync}); an open menu reads the levels and the progress of the old screen from
 * {@link #sequencerData}. A Sequencer of before the framework, from a world saved before F1.4,
 * removes itself with no drop at its first tick ({@link #beforePartCellCheck}). Game-thread only.
 */
public final class SequencerBlockEntity extends MachineBlockEntity {
    /** The menu data index of the sequencing progress in ticks. */
    public static final int DATA_SEQUENCING_TIME = 0;
    /** The menu data index of the drive's sequencing time in ticks; 0 with no drive. */
    public static final int DATA_TOTAL_SEQUENCING_TIME = 1;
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
    /** The menu data index of the synthesis run time in ticks. */
    public static final int DATA_MAX_SYNTH_TIME = 9;
    /** The number of menu data values of the old screen. */
    public static final int DATA_COUNT = 10;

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
    /** The most items that the leftover slot holds before the old sequencing rule waits. */
    private static final int VIAL_OUTPUT_STACK_LIMIT = 64;
    /** The config key of the Hard Drive, whose time is the base run time of sequencing. */
    private static final String HARD_DRIVE_KEY = "hard_drive";

    private final ContainerData sequencerData = new SequencerData();
    private int waterLevel;
    private int boneMatterLevel;
    private int sugarLevel;
    private int plantMatterLevel;
    private DinoData dinoData = new DinoData();
    private boolean synthesizing;
    /** True when this block entity loaded the save of an old Sequencer's core cell. */
    private boolean oldSequencer;

    /**
     * Makes the block entity; the Sequencer's block entity type calls this.
     *
     * @param pos   the master cell
     * @param state the master's block state
     */
    public SequencerBlockEntity(BlockPos pos, BlockState state) {
        super(BlockInit.SEQUENCER.masterType().get(), pos, state, SequencerMachine.DEFINITION);
    }

    @Override
    protected MachineMenu createMenu(int containerId, Inventory inventory) {
        return new SequencerMenu(containerId, inventory, this);
    }

    /** Returns the sequencing task, then the synthesis task. */
    @Override
    protected List<MachineTask> createTasks() {
        return List.of(new SequencingTask(), new SynthesisTask(this));
    }

    /**
     * Returns {@code NO_INPUT} while a job is asked for and one of its inputs is missing: a drive
     * with no sample or a sample with no drive, or synthesis switched on with an input missing.
     */
    @Override
    protected int findIssues() {
        boolean hasDrive = !getItem(SequencerMachine.SLOT_STORAGE).isEmpty();
        boolean hasSample = !getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty();
        boolean synthesisWaits = this.synthesizing && !hasSynthesisInputs();
        return hasDrive != hasSample || synthesisWaits ? 1 << MachineIssue.NO_INPUT.bit() : 0;
    }

    /**
     * Returns the sum of the draws of the running jobs (decision 7, D506): the sequencing draw
     * ({@code power.machine_draw.sequencer.sequence}) while sequencing runs, plus the synthesis
     * draw of the chip ({@link #calculateEnergyConsumption}) while synthesis runs; 0 while both
     * are idle. At most the buffer's size, because a tick is paid from the buffer. Allocates
     * nothing.
     */
    @Override
    public int powerDraw() {
        List<MachineTask> all = tasks();
        int draw = 0;
        if (all.get(SequencerMachine.SEQUENCE_TASK).running()) {
            draw += NublarConfig.sequencerSequenceDrawFePerTick();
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
     * Sets the Edit tab's data; the server sends it to the clients that see the Sequencer.
     *
     * @param dinoData the new data; the block entity keeps this object
     */
    public void setDinoData(DinoData dinoData) {
        this.dinoData = dinoData;
        markSyncDirty();
        setChanged();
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
     * way keeps its progress, as every framework task does.
     */
    public void toggleSynth() {
        boolean canStart = canSynth();
        boolean on = canStart && !this.synthesizing;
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
     * Returns the values that the old screen reads, at the {@code DATA_} indices of this class:
     * the server reads them now at each read. The menu sends them to its client.
     *
     * @return the data; game-thread only
     */
    public ContainerData sequencerData() {
        return this.sequencerData;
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
     * Ends one synthesis run: the levels pay its cost, a new test tube with the Edit data goes to
     * the output slot (in place of what is there, the rule before the framework), the empty tube
     * input loses one tube and synthesis switches off. Does nothing when the rules no longer
     * hold.
     */
    void finishSynthesis() {
        if (!this.synthesizing || !hasSynthesisInputs()) {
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

    /** Returns the drive's sequencing time in ticks; 0 with no drive. */
    private int driveTicks() {
        return getItem(SequencerMachine.SLOT_STORAGE).getItem() instanceof DiskStorageItem drive
                ? drive.getProcessingTime()
                : 0;
    }

    /**
     * Takes the ingredients in, then marks the block entity changed as the framework does. Every
     * slot change ends here, so the levels take what their slots hold at once.
     */
    @Override
    public void setChanged() {
        if (this.level != null && !this.level.isClientSide()) {
            takeIngredients();
        }
        super.setChanged();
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

    /** Adds the Edit data and the synthesis switch, which the screen reads, to the sync data. */
    @Override
    protected void writeSync(ValueOutput output) {
        super.writeSync(output);
        output.store(DINO_DATA_TAG, DinoData.CODEC, this.dinoData);
        output.putBoolean(SYNTHESIZING_TAG, this.synthesizing);
    }

    /** Reads the Edit data and the synthesis switch from the sync data. */
    @Override
    protected void readSync(ValueInput input) {
        super.readSync(input);
        this.dinoData = input.read(DINO_DATA_TAG, DinoData.CODEC).orElseGet(DinoData::new);
        this.synthesizing = input.getBooleanOr(SYNTHESIZING_TAG, false);
    }

    /** Writes the four levels, the Edit data and the synthesis switch. */
    @Override
    protected void saveMachine(ValueOutput output) {
        output.putInt(WATER_LEVEL_TAG, this.waterLevel);
        output.putInt(BONE_MATTER_LEVEL_TAG, this.boneMatterLevel);
        output.putInt(SUGAR_LEVEL_TAG, this.sugarLevel);
        output.putInt(PLANT_MATTER_LEVEL_TAG, this.plantMatterLevel);
        output.store(DINO_DATA_TAG, DinoData.CODEC, this.dinoData);
        output.putBoolean(SYNTHESIZING_TAG, this.synthesizing);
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
        this.oldSequencer = input.read(OLD_SEQUENCER_TAG, Codec.BOOL).isPresent();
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
     */
    @Override
    protected void beforePartCellCheck(ServerLevel level) {
        if (!this.oldSequencer) {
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
    }

    /**
     * Sequencing with the rules of the Sequencer before the framework: a drive, a sample with
     * DNA data whose drive entry is below 100 %, and a leftover slot that is empty, holds the
     * sample's item, or holds fewer than 64 items. The run time is the drive's time. F1.4 Task 4
     * replaces this task with {@code SequenceTask}.
     */
    private final class SequencingTask extends MachineTask {
        SequencingTask() {
            super(SequencerMachine.SEQUENCE_TASK_KEY);
        }

        /** Returns the Hard Drive's time ({@code sequencer.drive_seconds.hard_drive}). */
        @Override
        protected int baseRunTimeTicks() {
            return SequenceRun.runTicks(NublarConfig.sequencerDriveSeconds(HARD_DRIVE_KEY));
        }

        /** Returns the drive's time, or the Hard Drive's time with no drive. */
        @Override
        protected int runTimeTicks() {
            int ticks = driveTicks();
            return ticks > 0 ? ticks : baseRunTimeTicks();
        }

        @Override
        protected boolean canRun() {
            ItemStack drive = getItem(SequencerMachine.SLOT_STORAGE);
            ItemStack input = getItem(SequencerMachine.SLOT_DNA_INPUT);
            if (!(drive.getItem() instanceof DiskStorageItem) || input.isEmpty()
                    || !DNADataItem.hasSampleData(input)) {
                return false;
            }
            ItemStack leftover = getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT);
            boolean leftoverWaits = !leftover.isEmpty() && !leftover.is(input.getItem())
                    && leftover.getCount() >= VIAL_OUTPUT_STACK_LIMIT;
            String id = DNAData.fromStack(input).getStorageName();
            return !leftoverWaits
                    && DriveData.fromStack(drive).percentHundredths(id) < DriveData.FULL_HUNDREDTHS;
        }

        /**
         * Puts the sample on the drive, the sample's empty item in the leftover slot and takes the
         * sample; does nothing when the rules no longer hold.
         */
        @Override
        protected void finish() {
            if (!canRun()) {
                return;
            }
            ItemStack drive = getItem(SequencerMachine.SLOT_STORAGE);
            ItemStack input = getItem(SequencerMachine.SLOT_DNA_INPUT);
            // The drive component is immutable: a new value goes onto the stack in the slot.
            DriveData.fromStack(drive).withSample(DNAData.fromStack(input)).saveTo(drive);
            ItemStack leftover = getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT);
            if (leftover.isEmpty()) {
                setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, new ItemStack(input.getItem()));
            } else {
                leftover.grow(1);
            }
            removeItem(SequencerMachine.SLOT_DNA_INPUT, 1);
        }
    }

    /**
     * The server's data of the old screen: it reads the values at each read, so an open menu
     * sends a value only when it changes. It ignores a write; the client menu keeps its own copy.
     */
    private final class SequencerData implements ContainerData {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_SEQUENCING_TIME ->
                        tasks().get(SequencerMachine.SEQUENCE_TASK).progressTicks();
                case DATA_TOTAL_SEQUENCING_TIME -> driveTicks();
                case DATA_WATER_LEVEL -> SequencerBlockEntity.this.waterLevel;
                case DATA_BONE_MATTER_LEVEL -> SequencerBlockEntity.this.boneMatterLevel;
                case DATA_SUGAR_LEVEL -> SequencerBlockEntity.this.sugarLevel;
                case DATA_PLANT_MATTER_LEVEL -> SequencerBlockEntity.this.plantMatterLevel;
                case DATA_SYNTH_TIME -> tasks().get(SequencerMachine.SYNTHESIS_TASK).progressTicks();
                case DATA_MAX_PLANT_MATTER_LEVEL -> maxPlantMatterLevel();
                case DATA_MAX_WATER_LEVEL -> maxWaterLevel();
                case DATA_MAX_SYNTH_TIME -> synthesisRunTicks();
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
