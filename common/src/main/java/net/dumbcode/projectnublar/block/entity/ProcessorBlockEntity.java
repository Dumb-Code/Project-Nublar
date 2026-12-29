package net.dumbcode.projectnublar.block.entity;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.function.Supplier;
import net.blay09.mods.balm.platform.fluid.DefaultFluidTank;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.dumbcode.projectnublar.api.dinosaur.DNAData;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.item.FilterItem;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.processor.rule.ByproductTable;
import net.dumbcode.projectnublar.processor.rule.FilterBoost;
import net.dumbcode.projectnublar.processor.rule.WaterGauge;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.registry.SoundInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/** Game-thread master of the Fossil Processor, with one extraction task and a water tank. */
public final class ProcessorBlockEntity extends MachineBlockEntity {
    /** Bucket slot. */
    public static final int SLOT_WATER = 0;
    /** Fossil or amber input slot. */
    public static final int SLOT_INPUT = 1;
    /** Plain test tube slot. */
    public static final int SLOT_TEST_TUBE = 2;
    /** First output slot. */
    public static final int OUTPUT_SLOT_START = 3;
    /** Size of the output grid. */
    public static final int OUTPUT_SLOT_COUNT = 9;
    /** Filter slot. */
    public static final int SLOT_FILTER = 12;
    /** Tank upgrade slot. */
    public static final int SLOT_TANK_UPGRADE = 13;
    /** Chip upgrade slot. */
    public static final int SLOT_CHIP_UPGRADE = 14;
    /** Four steps per pixel on the eight-pixel water meter. */
    public static final int WATER_STEPS = 32;
    private static final int BUCKET_MB = 1000;
    private static final String TANK_TAG = "tank";
    private static final String WATER_LEVEL_TAG = "water_level";
    private static final String SHOWN_INPUT_TAG = "shown_input";
    // ValueInput can return a partial result on a codec error. Ignore partial pictures too.
    private static final Codec<ItemStack> SHOWN_INPUT_CODEC =
            ItemStack.OPTIONAL_CODEC.orElse(ItemStack.EMPTY);
    // Plain single-item probes in ByproductTable order. Only copies enter the inventory.
    private static final List<ItemStack> byproducts = List.of(new ItemStack(Items.SAND),
            new ItemStack(Items.GRAVEL), new ItemStack(Items.IRON_NUGGET),
            new ItemStack(Items.GOLD_NUGGET), new ItemStack(Items.DIAMOND));
    private final WaterTank tank = new WaterTank();
    // The progress belongs to this fossil or amber, regardless of its stack size.
    private ItemStack runInput = ItemStack.EMPTY;
    private ItemStack shownInput = ItemStack.EMPTY;
    private int shownInputVersion;
    // Only an update tag supplies a level. A chunk save always restores the actual tank.
    private int syncedWaterLevel = -1;
    // In a tight grid, remember which stacks match the fossil in every component except yield.
    // The rules compare the yield with live config even after a server data reload.
    private int compatibleOutputs;
    // Bit i marks a ByproductTable item that can join an existing stack in a tight grid.
    private int stackableByproducts;
    private int startSounds;
    private int finishedSounds;
    private int powerDownSounds;

    /** Creates a master at the registered block position. */
    public ProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(BlockInit.PROCESSOR_MACHINE.masterType().get(), pos, state,
                ProcessorMachine.DEFINITION);
    }

    @Override
    protected ProcessorMenu createMenu(int containerId, Inventory inventory) {
        return new ProcessorMenu(containerId, inventory, this);
    }

    @Override
    protected boolean hasStaticModel() {
        return false;
    }

    @Override
    protected void playStateSound(@Nullable Supplier<SoundEvent> event) {
        if (replaying()) {
            return;
        }
        super.playStateSound(event);
        if (event == SoundInit.PROCESSOR_START) {
            this.startSounds++;
        } else if (event == SoundInit.PROCESSOR_FINISHED) {
            this.finishedSounds++;
        } else if (event == SoundInit.PROCESSOR_POWER_DOWN) {
            this.powerDownSounds++;
        }
    }

    /** Returns the number of start events played by this master. */
    public int startSounds() {
        return this.startSounds;
    }

    /** Returns the number of finished events played by this master. */
    public int finishedSounds() {
        return this.finishedSounds;
    }

    /** Returns the number of power-down events played by this master. */
    public int powerDownSounds() {
        return this.powerDownSounds;
    }

    @Override
    protected List<MachineTask> createTasks() {
        return List.of(new Extraction());
    }

    /** Returns the water currently stored, including water above a downgraded capacity. */
    public int waterMb() {
        return this.tank.getAmount(0);
    }

    /** Returns the current tank capacity in millibuckets. */
    public int tankMb() {
        return NublarConfig.processorTankMb(tier(ProcessorMachine.TANK_UPGRADE));
    }

    /** Returns the water meter level from zero to {@link #WATER_STEPS}, synced on the client. */
    public int waterLevel() {
        return this.syncedWaterLevel >= 0 ? this.syncedWaterLevel
                : WaterGauge.fillRows(waterMb(), tankMb(), WATER_STEPS);
    }

    /** Returns a copy of the single fossil or amber shown on the left screen, or an empty stack. */
    public ItemStack shownInput() {
        return this.shownInput.copy();
    }

    /** Returns a local version so the renderer need only copy and resolve a changed input. */
    public int shownInputVersion() {
        return this.shownInputVersion;
    }

    private boolean updateShownInput(ItemStack stack) {
        if (ItemStack.isSameItemSameComponents(stack, this.shownInput)) {
            return false;
        }
        this.shownInput = stack.copyWithCount(1);
        this.shownInputVersion++;
        return true;
    }

    @Override
    protected void writeSync(ValueOutput output) {
        super.writeSync(output);
        // The framework already marks a tier change dirty after updating the capacity.
        output.putInt(WATER_LEVEL_TAG, waterLevel());
        output.store(SHOWN_INPUT_TAG, SHOWN_INPUT_CODEC, this.shownInput);
    }

    @Override
    protected void readSync(ValueInput input) {
        super.readSync(input);
        this.syncedWaterLevel = Math.clamp(input.getIntOr(WATER_LEVEL_TAG, 0), 0, WATER_STEPS);
        updateShownInput(input.read(SHOWN_INPUT_TAG, SHOWN_INPUT_CODEC).orElse(ItemStack.EMPTY));
    }

    /** Returns the ticks still required at the current speed. */
    public int ticksLeft() {
        MachineTask task = tasks().getFirst();
        return Math.max(0, task.currentRunTimeTicks() - task.progressTicks());
    }

    private int runTime() {
        return NublarConfig.processorRunTimeTicks(tier(ProcessorMachine.CHIP_UPGRADE));
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (this.level != null && !this.level.isClientSide()) {
            ItemStack stack = getItem(SLOT_INPUT);
            if (updateShownInput(stack)) {
                markSyncDirty();
            }
            if ((stack.isEmpty() || !ItemStack.isSameItemSameComponents(stack, this.runInput))
                    && tasks().getFirst() instanceof Extraction extraction) {
                this.runInput = stack.copy();
                extraction.restartRun();
            }
            refreshCompatibleOutputs();
        }
    }

    @Override
    protected void slotsReplaced() {
        this.runInput = getItem(SLOT_INPUT).copy();
        updateShownInput(this.runInput);
        refreshCompatibleOutputs();
    }

    /** The tank. */
    @Override
    protected int awayAmountCount() {
        return 1;
    }

    @Override
    protected int awayAmount(int index) {
        return waterMb();
    }

    @Override
    protected void setAwayAmount(int index, int amount) {
        this.tank.setQuietly(amount);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        return (slot != SLOT_WATER || stack.is(Items.BUCKET))
                && super.canTakeItemThroughFace(slot, stack, side);
    }

    @Override
    protected void prepareInputs() {
        if (isAssembled() && getItem(SLOT_WATER).is(Items.WATER_BUCKET)
                && this.tank.fill(0, Fluids.WATER, BUCKET_MB, true) == BUCKET_MB) {
            setItem(SLOT_WATER, new ItemStack(Items.BUCKET));
            this.tank.fill(0, Fluids.WATER, BUCKET_MB, false);
        }
    }

    private boolean usableFilter() {
        return getItem(SLOT_FILTER).getItem() instanceof FilterItem;
    }

    private boolean hasInputs(@Nullable ProcessorInput input) {
        return input != null && input.canExtract()
                && ProcessorMachine.plainTube(getItem(SLOT_TEST_TUBE))
                && waterMb() >= NublarConfig.processorWaterPerRunMb();
    }

    private int outputSlot(ItemStack stack, int reservedSlot) {
        int empty = -1;
        for (int i = OUTPUT_SLOT_START; i < OUTPUT_SLOT_START + OUTPUT_SLOT_COUNT; i++) {
            if (i == reservedSlot) {
                continue;
            }
            ItemStack output = getItem(i);
            if (output.isEmpty()) {
                if (empty < 0) {
                    empty = i;
                }
            } else if (output.getCount() < output.getMaxStackSize()
                    && ItemStack.isSameItemSameComponents(output, stack)) {
                return i;
            }
        }
        return empty;
    }

    private int firstEmptyFrom(int start) {
        for (int slot = start; slot < OUTPUT_SLOT_START + OUTPUT_SLOT_COUNT; slot++) {
            if (getItem(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    private void refreshCompatibleOutputs() {
        this.compatibleOutputs = 0;
        this.stackableByproducts = 0;
        int empty = firstEmptyFrom(OUTPUT_SLOT_START);
        if (empty >= 0 && firstEmptyFrom(empty + 1) >= 0) {
            return;
        }
        for (int i = 0; i < ByproductTable.COUNT; i++) {
            if (outputSlot(byproducts.get(i), empty) >= 0) {
                this.stackableByproducts |= 1 << i;
            }
        }
        if (!ProcessorInput.FOSSIL.matches(getItem(SLOT_INPUT))) {
            return;
        }
        DNAData sample = ProcessorInput.fossilSample(getItem(SLOT_INPUT));
        ItemStack probe = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        for (int i = 0; i < OUTPUT_SLOT_COUNT; i++) {
            ItemStack output = getItem(OUTPUT_SLOT_START + i);
            DNAData stored = output.get(DataComponentInit.DNA_DATA.get());
            if (stored != null && output.getCount() < output.getMaxStackSize()) {
                sample.setDnaPercentage(stored.getDnaPercentage());
                sample.saveTo(probe);
                if (ItemStack.isSameItemSameComponents(output, probe)) {
                    this.compatibleOutputs |= 1 << i;
                }
            }
        }
    }

    private boolean hasOutputRoom() {
        int empty = firstEmptyFrom(OUTPUT_SLOT_START);
        if (empty >= 0 && firstEmptyFrom(empty + 1) >= 0) {
            return true;
        }
        boolean tubeStacks = canStackTube();
        if (empty < 0 && !tubeStacks) {
            return false;
        }
        if (empty >= 0 && tubeStacks) {
            return true;
        }
        // The tube uses the last empty slot, or stacks in a grid with no empty slots.
        for (int i = 0; i < ByproductTable.COUNT; i++) {
            if ((this.stackableByproducts & (1 << i)) == 0
                    && NublarConfig.processorByproductWeight(i) > 0) {
                return false;
            }
        }
        return true;
    }

    private boolean canStackTube() {
        if (this.compatibleOutputs == 0 || !usableFilter()) {
            return false;
        }
        DNAData fossil = getItem(SLOT_INPUT).get(DataComponentInit.DNA_DATA.get());
        double yield = filteredYield(fossil == null ? 0 : fossil.getDnaPercentage());
        for (int i = 0; i < OUTPUT_SLOT_COUNT; i++) {
            if ((this.compatibleOutputs & (1 << i)) != 0) {
                var stored = getItem(OUTPUT_SLOT_START + i).get(DataComponentInit.DNA_DATA.get());
                if (stored != null && stored.getDnaPercentage() == yield) {
                    return true;
                }
            }
        }
        return false;
    }

    private double filteredYield(double inputYield) {
        int tier = ((FilterItem) getItem(SLOT_FILTER).getItem()).tier();
        // Wear never lowers the boost (D556), so tubes of one fossil on one filter type stack.
        return FilterBoost.tubeYield(inputYield, NublarConfig.processorFilterBoost(tier),
                NublarConfig.processorRounding());
    }

    private ItemStack filteredTube(DNAData sample) {
        sample.setDnaPercentage(filteredYield(sample.getDnaPercentage()));
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        sample.saveTo(tube);
        return tube;
    }

    private void placeOutput(int slot, ItemStack stack) {
        if (getItem(slot).isEmpty()) {
            setItem(slot, stack);
        } else {
            getItem(slot).grow(1);
            setChanged();
        }
    }

    private void wearFilter() {
        ItemStack filter = getItem(SLOT_FILTER);
        if (filter.isDamageableItem()) {
            int tier = ((FilterItem) filter.getItem()).tier();
            int durability = NublarConfig.processorFilterDurability(tier);
            filter.set(DataComponents.MAX_DAMAGE, durability);
            int damage = filter.getDamageValue();
            if (FilterBoost.isLastRun(damage, durability)) {
                setItem(SLOT_FILTER, ItemStack.EMPTY);
            } else {
                filter.setDamageValue(damage + 1);
                setChanged();
            }
        }
    }

    @Override
    protected int findIssues() {
        int issues = usableFilter() ? 0 : 1 << MachineIssue.NO_FILTER.bit();
        ProcessorInput input = ProcessorInput.matching(getItem(SLOT_INPUT));
        if (input != null && !hasInputs(input)) {
            issues |= 1 << MachineIssue.NO_INPUT.bit();
        }
        if (!hasOutputRoom()) {
            issues |= 1 << MachineIssue.OUTPUT_FULL.bit();
        }
        return issues;
    }

    private final class Extraction extends MachineTask {
        Extraction() {
            super("task.projectnublar.processor.extract");
        }

        private void restartRun() {
            restart();
        }

        @Override
        protected int baseRunTimeTicks() {
            return NublarConfig.processorRunTimeTicks(0);
        }

        @Override
        protected int runTimeTicks() {
            return runTime();
        }

        @Override
        protected boolean canRun() {
            return canRun(ProcessorInput.matching(getItem(SLOT_INPUT)));
        }

        private boolean canRun(@Nullable ProcessorInput input) {
            return hasInputs(input) && usableFilter() && hasOutputRoom();
        }

        @Override
        protected void finish() {
            ItemStack stack = getItem(SLOT_INPUT);
            ProcessorInput input = ProcessorInput.matching(stack);
            if (input == null || !canRun(input) || level == null) {
                endWithoutResult();
                return;
            }
            DNAData sample = input.extract(stack, level.getRandom());
            if (sample == null) {
                endWithoutResult();
                return;
            }
            ItemStack tube = filteredTube(sample);
            int slot = outputSlot(tube, -1);
            if (slot < 0) {
                endWithoutResult();
                return;
            }
            int[] weights = new int[ByproductTable.COUNT];
            for (int i = 0; i < weights.length; i++) {
                weights[i] = NublarConfig.processorByproductWeight(i);
            }
            int pick = ByproductTable.pick(weights, level.getRandom().nextDouble());
            int byproductSlot = pick < 0 ? -1 : outputSlot(byproducts.get(pick), slot);
            if (pick >= 0 && byproductSlot < 0) {
                endWithoutResult();
                return;
            }
            removeItem(SLOT_INPUT, 1);
            removeItem(SLOT_TEST_TUBE, 1);
            tank.setAmount(0, waterMb() - NublarConfig.processorWaterPerRunMb());
            wearFilter();
            placeOutput(slot, tube);
            if (pick >= 0) {
                placeOutput(byproductSlot, byproducts.get(pick).copy());
            }
        }
    }

    @Override
    protected FluidTank machineTank() {
        return this.tank;
    }

    /** Accepts body dye and the wet sponge on each cell of a finished Processor. */
    @Override
    protected boolean takesDye() {
        return true;
    }

    @Override
    protected void saveMachine(ValueOutput output) {
        this.tank.serialize(output.child(TANK_TAG));
        dye().save(added());
    }

    @Override
    protected void loadMachine(ValueInput input) {
        slotsReplaced();
        this.tank.deserialize(input.childOrEmpty(TANK_TAG));
        setDye(MachineDye.load(added()));
    }

    private final class WaterTank extends DefaultFluidTank {
        /** True while a level comes in that is no change of the machine. */
        private boolean quiet;

        WaterTank() {
            super(0);
        }

        /** Sets the level with no check, also a higher one, and tells nobody. */
        void setQuietly(int waterMb) {
            this.quiet = true;
            // The base sets the fluid only here, and an empty tank has none.
            super.setFluid(0, waterMb == 0 ? Fluids.EMPTY : Fluids.WATER, waterMb);
            this.quiet = false;
        }

        @Override
        public int getCapacity(int slot) {
            return slot == 0 ? tankMb() : 0;
        }

        @Override
        public boolean canFill(int slot, Fluid fluid) {
            return slot == 0 && fluid.isSame(Fluids.WATER);
        }

        @Override
        public boolean canDrain(int slot, Fluid fluid) {
            return false;
        }

        @Override
        public void setFluid(int slot, Fluid fluid, int amount) {
            if (slot != 0) {
                return;
            }
            int water = fluid.isSame(Fluids.WATER) ? Math.max(0, amount) : 0;
            if (water == getAmount(slot) || (water > getAmount(slot) && !isAssembled())) {
                return;
            }
            int previousLevel = waterLevel();
            super.setFluid(slot, water == 0 ? Fluids.EMPTY : Fluids.WATER, water);
            if (waterLevel() != previousLevel) {
                markSyncDirty();
            }
        }

        @Override
        public void setAmount(int slot, int amount) {
            setFluid(slot, Fluids.WATER, amount);
        }

        @Override
        public int fill(int slot, Fluid fluid, int amount, boolean simulate) {
            if (!canFill(slot, fluid)) {
                return 0;
            }
            int room = tankMb() - waterMb() - hiddenAwayAmount(0);
            int accepted = Math.max(0, Math.min(amount, room));
            if (!simulate && accepted > 0) {
                setFluid(slot, Fluids.WATER, waterMb() + accepted);
            }
            return accepted;
        }

        @Override
        public void setChanged() {
            if (!this.quiet) {
                ProcessorBlockEntity.this.setChanged();
            }
        }
    }
}
