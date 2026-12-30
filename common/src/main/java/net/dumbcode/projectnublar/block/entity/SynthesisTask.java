package net.dumbcode.projectnublar.block.entity;

import java.util.Optional;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.dinosaur.HiddenColours;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.item.ComputerChipItem;
import net.dumbcode.projectnublar.item.DiskStorageItem;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.item.api.DNADataItem;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.TagInit;
import net.dumbcode.projectnublar.sequencer.rule.SequenceRun;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisRun;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * The Sequencer's synthesis job (task 1 of {@link SequencerMachine}). One run turns one bird Embryo
 * Syringe into one dinosaur-embryo syringe and takes one use of water, sugar, bone matter and plant
 * matter. This class owns the four stores, the genome of the run and the rules; the Sequencer keeps
 * the switch and its sync.
 *
 * <ul>
 *   <li><b>Intake</b> ({@link #takeIngredients}): the ingredient slots fill the stores up to the
 *       limits of the tank upgrade. Pipes fill the water through {@link #waterTank}.
 *   <li><b>Use</b> (D931): nothing leaves a store before the last tick of a run. That tick takes
 *       one whole use, makes the syringe and takes one bird Embryo Syringe, in one step or not at
 *       all. The screen shows each level less the share that the run has used. {@link #cancel}
 *       takes that share.
 *   <li><b>Genome</b> (D931): Begin gives the run the genome that the Edit tab shows for the drive
 *       in the slot ({@link EditRules#genomeToPrint}), as an object of its own ({@link #begin}).
 *       The finished syringe carries it with the hidden colours that the Sequencer keeps for the
 *       run ({@link SequencerBlockEntity#runHiddenColours}). A run from a save of before F1.6 has
 *       no genome: at its end it takes the Edit data and their hidden colours.
 *   <li><b>Reason</b> ({@link #block}): why Begin cannot start, or why a run that is on waits. It
 *       is worked out at a rules check and at a flip of the switch, never on a tick. Only the power
 *       of a Begin is read at each call.
 * </ul>
 *
 * Game-thread only.
 */
final class SynthesisTask extends MachineTask {
    /** The save key of the water level. */
    private static final String WATER_LEVEL_TAG = "waterLevel";

    /** The save key of the bone matter level. */
    private static final String BONE_MATTER_LEVEL_TAG = "boneMatterLevel";

    /** The save key of the sugar level. */
    private static final String SUGAR_LEVEL_TAG = "sugarLevel";

    /** The save key of the plant matter level. */
    private static final String PLANT_MATTER_LEVEL_TAG = "plantMatterLevel";

    /** The number of the stores ({@link #store}). */
    static final int STORES = 4;

    /** The save key of the run's genome; a save has it only while a run has a genome. */
    private static final String RUN_GENOME_TAG = "synthesisGenome";

    private static final int SECONDS_PER_MINUTE = 60;

    private static final double HUNDREDTHS_PER_PERCENT = 100.0;

    private final SequencerBlockEntity sequencer;
    private final FluidTank waterTank = new WaterTank();

    /** The stored water in mB. Like the other stores, it can be above the limit of the tank. */
    private int waterMb;

    private int sugar;
    private int boneMatter;
    private int plantMatter;

    /** The genome that Begin gave the run; null with no run, and for a run of an older save. */
    private @Nullable DinoData runGenome;

    /** The reason of the last rules check or flip of the switch ({@link #updateBlock}). */
    private SynthesisBlock lastBlock = SynthesisBlock.WAIT;

    /**
     * Makes the task of one Sequencer.
     *
     * @param sequencer the Sequencer whose slots the task reads and changes
     */
    SynthesisTask(SequencerBlockEntity sequencer) {
        super(SequencerMachine.SYNTHESIS_TASK_KEY);
        this.sequencer = sequencer;
    }

    /** Returns the time with no chip ({@code sequencer.synthesis_minutes.base}). */
    @Override
    protected int baseRunTimeTicks() {
        return runTicks(0);
    }

    /** Returns the time of the chip's tier; the dev chip has a time of its own. */
    @Override
    protected int runTimeTicks() {
        ItemStack chip = this.sequencer.getItem(SequencerMachine.SLOT_CHIP);
        if (chip.is(ItemInit.DEV_COMPUTER_CHIP.get())
                && chip.getItem() instanceof ComputerChipItem dev) {
            return Math.max(1, dev.getMaxSynthTime());
        }
        return runTicks(this.sequencer.tier(SequencerMachine.CHIP_UPGRADE));
    }

    private static int runTicks(int chipTier) {
        return SequenceRun.runTicks(
                NublarConfig.sequencerSynthesisMinutes(chipTier) * SECONDS_PER_MINUTE);
    }

    /**
     * Returns true while synthesis is switched on, each store holds one use, a bird Embryo Syringe
     * is in and the output slot is empty. The drive is checked at Begin only: a run holds its own
     * genome.
     */
    @Override
    protected boolean canRun() {
        return this.sequencer.isSynthesizing() && runBlock() == SynthesisBlock.NONE;
    }

    /**
     * Ends one run in one step, or not at all: each store loses one use, the output slot gets the
     * dinosaur-embryo syringe, the input loses one bird Embryo Syringe and synthesis switches off.
     * When an input or the room is gone, it changes nothing. A run with no genome of its own takes
     * the Edit data ({@link SequencerBlockEntity#takeDinosaurBase}). With no dinosaur there, or
     * with a saved genome that has none, synthesis switches off with nothing made or taken. An end
     * with no syringe plays no {@code finished} sound ({@link #endWithoutResult}).
     */
    @Override
    protected void finish() {
        if (!canRun()) {
            endWithoutResult();
            return;
        }
        DinoData genome = this.runGenome;
        HiddenColours hidden = this.sequencer.runHiddenColours();
        if (genome == null && this.sequencer.takeDinosaurBase(null)) {
            genome = this.sequencer.getDinoData();
            hidden = this.sequencer.hiddenColours();
        }
        ItemStack syringe = genome == null ? ItemStack.EMPTY : SyringeItem.dinoEmbryo(genome);
        if (!DNADataItem.isDinoEmbryo(syringe)) {
            // Takes nothing: the work loop has already set the progress of this run to 0.
            this.sequencer.cancelSynthesis();
            endWithoutResult();
            return;
        }
        hidden.saveTo(syringe);
        this.waterMb -= NublarConfig.sequencerWaterPerRunMb();
        this.sugar -= NublarConfig.sequencerSugarPerRun();
        this.boneMatter -= NublarConfig.sequencerBoneMatterPerRun();
        this.plantMatter -= NublarConfig.sequencerPlantMatterPerRun();
        this.runGenome = null;
        this.sequencer.setItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, syringe);
        this.sequencer.removeItem(SequencerMachine.SLOT_EMBRYO_INPUT, 1);
        this.sequencer.synthesisDone();
    }

    /**
     * Moves what fits from the four ingredient slots into the stores, on the server. A water bucket
     * empties when at least half of it fits, the rest of it is lost (D932), and the empty bucket
     * stays in the slot. A stack of water buckets, which only an older save has, waits: its empty
     * bucket has no room. A bone block counts as 9 bone matter and waits until 9 fit.
     */
    void takeIngredients() {
        takeWaterBucket();
        int limit = matterLimit();
        int unitsBefore = this.boneMatter + this.sugar + this.plantMatter;
        ItemStack bones = this.sequencer.getItem(SequencerMachine.SLOT_BONE_MATTER);
        if (SequencerMachine.isBoneMatter(bones)) {
            int unitsPerItem = bones.is(Items.BONE_BLOCK) ? SynthesisRun.BONE_BLOCK_UNITS : 1;
            this.boneMatter += take(bones, unitsPerItem, this.boneMatter, limit);
        }
        ItemStack sugars = this.sequencer.getItem(SequencerMachine.SLOT_SUGAR);
        if (sugars.is(TagInit.SUGAR)) {
            this.sugar += take(sugars, 1, this.sugar, limit);
        }
        ItemStack plants = this.sequencer.getItem(SequencerMachine.SLOT_PLANT_MATTER);
        if (plants.is(TagInit.PLANT_MATTER)) {
            this.plantMatter += take(plants, 1, this.plantMatter, limit);
        }
        if (this.boneMatter + this.sugar + this.plantMatter != unitsBefore) {
            this.sequencer.setChanged();
        }
    }

    private void takeWaterBucket() {
        ItemStack bucket = this.sequencer.getItem(SequencerMachine.SLOT_WATER);
        if (!bucket.is(Items.WATER_BUCKET) || bucket.getCount() != 1) {
            return;
        }
        int fillMb =
                SynthesisRun.bucketFill(
                        this.waterMb + this.sequencer.hiddenWaterMb(), waterLimitMb());
        if (fillMb > 0) {
            this.waterMb += fillMb;
            this.sequencer.setItem(SequencerMachine.SLOT_WATER, new ItemStack(Items.BUCKET));
        }
    }

    /** Takes the items that fit from the stack, in place, and returns their units. */
    private static int take(ItemStack stack, int unitsPerItem, int level, int limit) {
        int items = SynthesisRun.intake(stack.getCount(), unitsPerItem, level, limit);
        stack.shrink(items);
        return items * unitsPerItem;
    }

    /**
     * Returns why Begin cannot start, or why a run that is on waits; {@code NONE} when Begin can
     * start or the run goes on. {@code WAIT} before the first rules check, and on the client.
     */
    SynthesisBlock block() {
        if (this.lastBlock != SynthesisBlock.NONE) {
            return this.lastBlock;
        }
        boolean noPower =
                this.sequencer.isDark() || (!this.sequencer.isSynthesizing() && !hasPowerToBegin());
        return noPower ? SynthesisBlock.NO_POWER : SynthesisBlock.NONE;
    }

    /**
     * Works out the reason of {@link #block} again, all but the power. The Sequencer calls it at
     * each rules check, after the intake, and at each flip of the switch.
     */
    void updateBlock() {
        this.lastBlock = this.sequencer.isSynthesizing() ? runBlock() : startBlock(null);
    }

    /**
     * Returns true when Begin can start a run now. It works out every reason new and changes
     * nothing.
     *
     * @param picked the dinosaur that Edit data with no dinosaur base would take, or null for none
     */
    boolean canBegin(@Nullable EntityType<?> picked) {
        return !this.sequencer.isDark()
                && startBlock(picked) == SynthesisBlock.NONE
                && hasPowerToBegin();
    }

    /**
     * Starts a new run at 0 ticks.
     *
     * @param genome the genome of the finished syringe; the run keeps this object
     */
    void begin(DinoData genome) {
        restart();
        this.runGenome = genome;
    }

    /**
     * Takes the share that the run has used from each store (D931), sets the progress to 0 and
     * drops the run's genome. The bird Embryo Syringe and the drive stay as they are. The Sequencer
     * calls it while the switch is still on.
     */
    void cancel() {
        this.waterMb = shownWaterMb();
        this.sugar = shownSugar();
        this.boneMatter = shownBoneMatter();
        this.plantMatter = shownPlantMatter();
        this.runGenome = null;
        restart();
    }

    /** The first reason why Begin cannot start, all but the power. */
    private SynthesisBlock startBlock(@Nullable EntityType<?> picked) {
        if (outputHoldsItem()) {
            return SynthesisBlock.OUTPUT_FULL;
        }
        SynthesisBlock genome = genomeBlock(picked);
        return genome != SynthesisBlock.NONE ? genome : runBlock();
    }

    /** The first reason why a run that is on waits, all but the power. */
    private SynthesisBlock runBlock() {
        if (outputHoldsItem()) {
            return SynthesisBlock.OUTPUT_FULL;
        }
        SynthesisBlock store = lowStore();
        if (store != SynthesisBlock.NONE) {
            return store;
        }
        return embryoMissing() ? SynthesisBlock.EMBRYO : SynthesisBlock.NONE;
    }

    /**
     * Checks the drive for the base that a run would take: the dinosaur of the Edit data, else the
     * drive's own one ({@link DefaultBase#forEdits}), as {@link SequencerBlockEntity#dinosaurBase}
     * gives it. The drive must hold DNA of it, also with a clone threshold of 0. Writes nothing.
     */
    private SynthesisBlock genomeBlock(@Nullable EntityType<?> picked) {
        ItemStack stack = this.sequencer.getItem(SequencerMachine.SLOT_STORAGE);
        if (!(stack.getItem() instanceof DiskStorageItem)) {
            return SynthesisBlock.DRIVE;
        }
        DriveData drive = DriveData.fromStack(stack);
        EditGates gates = NublarConfig.editing().gates();
        EntityType<?> base =
                DefaultBase.forEdits(
                        this.sequencer.getDinoData(),
                        drive,
                        DefaultBase::isDinosaur,
                        gates,
                        picked);
        if (base == null) {
            return SynthesisBlock.DINOSAUR;
        }
        int hundredths = drive.speciesHundredths(base);
        return hundredths > 0 && EditRules.canClone(hundredths / HUNDREDTHS_PER_PERCENT, gates)
                ? SynthesisBlock.NONE
                : SynthesisBlock.DNA;
    }

    /** Returns true when a store is below one use or no bird Embryo Syringe is in. */
    boolean inputMissing() {
        return lowStore() != SynthesisBlock.NONE || embryoMissing();
    }

    /** Returns true when the output slot holds an item, so a finished run has no room. */
    boolean outputHoldsItem() {
        return !this.sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT).isEmpty();
    }

    /** The first store that holds less than one use; {@code NONE} when each holds one. */
    private SynthesisBlock lowStore() {
        if (SynthesisRun.isLow(this.waterMb, NublarConfig.sequencerWaterPerRunMb())) {
            return SynthesisBlock.WATER;
        }
        if (SynthesisRun.isLow(this.sugar, NublarConfig.sequencerSugarPerRun())) {
            return SynthesisBlock.SUGAR;
        }
        if (SynthesisRun.isLow(this.boneMatter, NublarConfig.sequencerBoneMatterPerRun())) {
            return SynthesisBlock.BONE_MATTER;
        }
        if (SynthesisRun.isLow(this.plantMatter, NublarConfig.sequencerPlantMatterPerRun())) {
            return SynthesisBlock.PLANT_MATTER;
        }
        return SynthesisBlock.NONE;
    }

    private boolean embryoMissing() {
        return !DNADataItem.isBirdEmbryo(
                this.sequencer.getItem(SequencerMachine.SLOT_EMBRYO_INPUT));
    }

    /** Returns true when the buffer can pay the next tick with synthesis on. */
    private boolean hasPowerToBegin() {
        return this.sequencer.getEnergyStorage().getEnergy() >= this.sequencer.drawWith(true);
    }

    /** Returns the water that the screen shows, in mB: the level less the used share. */
    int shownWaterMb() {
        return shown(this.waterMb, NublarConfig.sequencerWaterPerRunMb());
    }

    /** Returns the sugar that the screen shows: the level less the used share. */
    int shownSugar() {
        return shown(this.sugar, NublarConfig.sequencerSugarPerRun());
    }

    /** Returns the bone matter that the screen shows: the level less the used share. */
    int shownBoneMatter() {
        return shown(this.boneMatter, NublarConfig.sequencerBoneMatterPerRun());
    }

    /** Returns the plant matter that the screen shows: the level less the used share. */
    int shownPlantMatter() {
        return shown(this.plantMatter, NublarConfig.sequencerPlantMatterPerRun());
    }

    private int shown(int level, int costPerRun) {
        // An older save can hold ticks with the switch off; they belong to no run.
        int ticks = this.sequencer.isSynthesizing() ? progressTicks() : 0;
        return SynthesisRun.shown(level, costPerRun, ticks, currentRunTimeTicks());
    }

    /** Returns the most water that the tank upgrade holds, in mB. */
    int waterLimitMb() {
        return NublarConfig.sequencerTankWaterMb(
                this.sequencer.tier(SequencerMachine.TANK_UPGRADE));
    }

    /** Returns the most sugar, bone matter and plant matter that the tank upgrade holds, each. */
    int matterLimit() {
        return NublarConfig.sequencerTankMatter(this.sequencer.tier(SequencerMachine.TANK_UPGRADE));
    }

    /**
     * Returns what a store holds.
     *
     * @param index 0 for the water, 1 for the sugar, 2 for the bone matter, 3 for the plant matter
     */
    int store(int index) {
        return switch (index) {
            case 0 -> this.waterMb;
            case 1 -> this.sugar;
            case 2 -> this.boneMatter;
            case 3 -> this.plantMatter;
            default -> throw new IndexOutOfBoundsException(index);
        };
    }

    /** Sets what a store holds, by the index of {@link #store}, and tells nobody. */
    void setStore(int index, int amount) {
        switch (index) {
            case 0 -> this.waterMb = amount;
            case 1 -> this.sugar = amount;
            case 2 -> this.boneMatter = amount;
            case 3 -> this.plantMatter = amount;
            default -> throw new IndexOutOfBoundsException(index);
        }
    }

    /** Returns the water store as a tank that pipes fill, the same object at each call. */
    FluidTank waterTank() {
        return this.waterTank;
    }

    /**
     * Writes the four levels, and the run's genome when a run has one.
     *
     * @param output where the Sequencer is saved
     */
    void save(ValueOutput output) {
        output.putInt(WATER_LEVEL_TAG, this.waterMb);
        output.putInt(BONE_MATTER_LEVEL_TAG, this.boneMatter);
        output.putInt(SUGAR_LEVEL_TAG, this.sugar);
        output.putInt(PLANT_MATTER_LEVEL_TAG, this.plantMatter);
        saveRunGenome(output, this.runGenome);
    }

    /**
     * Reads what {@link #save} wrote; a missing level reads as 0. It checks no limit and tells
     * nobody, so it works before the Sequencer has a level and on an unfinished one.
     *
     * @param input the saved Sequencer
     */
    void load(ValueInput input) {
        this.waterMb = input.getIntOr(WATER_LEVEL_TAG, 0);
        this.boneMatter = input.getIntOr(BONE_MATTER_LEVEL_TAG, 0);
        this.sugar = input.getIntOr(SUGAR_LEVEL_TAG, 0);
        this.plantMatter = input.getIntOr(PLANT_MATTER_LEVEL_TAG, 0);
        this.runGenome = loadRunGenome(input);
    }

    /** Writes the genome of a run; writes nothing for null. */
    static void saveRunGenome(ValueOutput output, @Nullable DinoData genome) {
        output.storeNullable(RUN_GENOME_TAG, DinoData.CODEC, genome);
    }

    /**
     * Returns the genome of a saved run, or null when the save has none. A genome that does not
     * load, for example of a dinosaur that is not registered, gives one with no base, so the run
     * makes nothing ({@link #finish}) and does not take the Edit data.
     */
    static @Nullable DinoData loadRunGenome(ValueInput input) {
        Optional<DinoData> genome = input.read(RUN_GENOME_TAG, DinoData.CODEC);
        if (genome.isEmpty() && input.child(RUN_GENOME_TAG).isPresent()) {
            return new DinoData();
        }
        return genome.orElse(null);
    }

    /**
     * The water store as Balm's fluid tank: water only, and nothing comes out. It holds no state of
     * its own. The loaders' transactions undo a fill through {@link #setFluid}, so that call sets
     * any level.
     */
    private final class WaterTank implements FluidTank {
        @Override
        public int fill(int slot, Fluid fluid, int maxFill, boolean simulate) {
            int fillMb = Math.min(maxFill, waterLimitMb() - waterMb);
            if (fillMb <= 0 || !canFill(slot, fluid)) {
                return 0;
            }
            if (!simulate) {
                setLevel(waterMb + fillMb);
            }
            return fillMb;
        }

        @Override
        public boolean canFill(int slot, Fluid fluid) {
            return slot == 0 && fluid.isSame(Fluids.WATER);
        }

        @Override
        public int drain(int slot, Fluid fluid, int maxDrain, boolean simulate) {
            return 0;
        }

        @Override
        public boolean canDrain(int slot, Fluid fluid) {
            return false;
        }

        @Override
        public Fluid getFluid(int slot) {
            return isEmpty(slot) ? Fluids.EMPTY : Fluids.WATER;
        }

        @Override
        public void setFluid(int slot, Fluid fluid, int amount) {
            if (slot == 0) {
                setLevel(fluid.isSame(Fluids.WATER) ? Math.max(0, amount) : 0);
            }
        }

        @Override
        public int getAmount(int slot) {
            return slot == 0 ? waterMb : 0;
        }

        @Override
        public void setAmount(int slot, int amount) {
            setFluid(slot, Fluids.WATER, amount);
        }

        @Override
        public int getCapacity(int slot) {
            return slot == 0 ? waterLimitMb() : 0;
        }

        @Override
        public boolean isEmpty(int slot) {
            return getAmount(slot) <= 0;
        }

        @Override
        public int getSlotCount() {
            return 1;
        }

        private void setLevel(int levelMb) {
            if (levelMb != waterMb) {
                waterMb = levelMb;
                sequencer.synthesisStoresChanged();
            }
        }
    }
}
