package net.dumbcode.projectnublar.machine;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import java.util.List;
import java.util.Objects;
import net.blay09.mods.balm.platform.energy.BalmEnergyStorageProvider;
import net.blay09.mods.balm.platform.energy.DefaultEnergyStorage;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.blay09.mods.balm.platform.fluid.BalmFluidTankProvider;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.blay09.mods.balm.world.BalmContainerProvider;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.layout.MachineLayout;
import net.dumbcode.projectnublar.machine.layout.SlotEntry;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.machine.rule.RunCost;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * The block entity of a framework machine's master cell: the one block entity that holds the
 * machine's state. A machine package subclasses it, keeps its own data through
 * {@link #saveMachine} and {@link #loadMachine}, and makes its menu in {@link #createMenu}.
 * <p>
 * The inventory has one slot per entry of the definition's layout. The save holds the slot count,
 * so a save made with another layout loads, fits the layout ({@code MachineLayout.fit}) and logs
 * one warning. When the master cell is removed, vanilla's {@code preRemoveSideEffects} of a
 * container block entity drops the slots, once.
 * <p>
 * <b>Outside access.</b> A hopper, a pipe or a cable of another mod reaches the machine at any of
 * its cells: at the master directly, at a part cell through {@link MachinePartBlockEntity}, which
 * hands out this block entity's objects. Balm offers them to each loader's item, fluid and energy
 * lookups. The item rules come from the layout ({@link SlotEntry}): a slot takes an item from
 * outside only when its entry has {@code outsideInsert} and its {@code accepts} test passes, and
 * gives one out only when it has {@code outsideExtract}; both only on the faces of its
 * {@code sideMask}. The faces are world faces, the same for every facing of the machine. The
 * energy buffer ({@link #getEnergyStorage}) takes energy from outside and gives none out. The
 * tank is the subclass's ({@link #machineTank}).
 * <p>
 * <b>Work loop.</b> The machine's jobs are its {@link MachineTask}s ({@link #createTasks}). The
 * server ticks the master ({@link #serverTick}): it checks the rules (each task's
 * {@code canRun}, then {@link #findIssues}) only after a slot change, a tier change or a power
 * event ({@link #markRulesDirty}), and it returns at once when nothing is dirty and no task runs,
 * so an idle machine costs two field reads per tick. While a task runs, each tick takes
 * {@link #powerDraw} from the buffer and advances every running task by one tick; a buffer that
 * holds less sets {@code NO_POWER} and advances nothing, and the runs keep their progress.
 * <p>
 * Game-thread only, as every block entity.
 */
public abstract class MachineBlockEntity extends BaseContainerBlockEntity
        implements GeoBlockEntity, WorldlyContainer, BalmContainerProvider,
        BalmEnergyStorageProvider, BalmFluidTankProvider {
    /** The save key of the slot count, a frozen save contract. */
    private static final String SLOT_COUNT_TAG = "slot_count";
    /** The save key of the stored energy in FE, a frozen save contract. */
    private static final String ENERGY_TAG = "energy";
    /** The save key of the tasks' progress ticks, in task order, a frozen save contract. */
    private static final String PROGRESS_TAG = "task_progress";
    /** The save form of a machine with no task progress. */
    private static final int[] NO_PROGRESS = new int[0];
    /** The issue mask bit of {@code NO_POWER}, which the base sets and clears itself. */
    private static final int NO_POWER_BIT = 1 << MachineIssue.NO_POWER.bit();
    /** A saved slot index is an unsigned byte, so a save holds at most this many slots. */
    private static final int MAX_SAVED_SLOTS = 256;
    /** The number of block faces; {@code Direction.get3DDataValue()} counts them from 0. */
    private static final int FACES = 6;

    private final MachineDefinition definition;
    private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
    private final ContainerData menuData = new SimpleContainerData(MachineMenu.DATA_FIRST_TASK);
    private final DefaultEnergyStorage energy;
    /** The slots open to outside code on each face, by {@code Direction.get3DDataValue()}. */
    private final int[][] slotsByFace;
    private NonNullList<ItemStack> items;
    /** The tasks, made at the first {@link #tasks()} call; null until then. */
    private @Nullable List<MachineTask> tasks;
    /** True when the rules must be checked at the next tick; a new or loaded machine checks. */
    private boolean rulesDirty = true;
    /** The tasks whose last {@code canRun} check said yes. */
    private int runningTasks;
    private int issueMask;

    /**
     * Makes the block entity with empty slots, one per layout entry.
     *
     * @param type       the machine's block entity type
     * @param pos        the master cell
     * @param state      the master's block state
     * @param definition the machine's definition
     */
    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
            MachineDefinition definition) {
        super(type, pos, state);
        this.definition = Objects.requireNonNull(definition, "definition");
        this.items = NonNullList.withSize(definition.layout().slots().size(), ItemStack.EMPTY);
        this.energy = new MachineEnergyStorage(definition.energyCapacityFe());
        this.slotsByFace = slotsByFace(definition.layout());
    }

    /** Returns the machine's definition. */
    public MachineDefinition definition() {
        return this.definition;
    }

    /** Returns the placed parts from the master's block state, one bit per part index. */
    public int partsMask() {
        return getBlockState().getValue(MachineBlock.PARTS);
    }

    /**
     * Returns true when every part of the definition is placed. Bits for parts that the
     * definition does not have do not count.
     */
    public boolean isAssembled() {
        return MachineAssembly.isComplete(partsMask(), this.definition.parts().size());
    }

    @Override
    public int getContainerSize() {
        return this.items.size();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return this.items;
    }

    /** Takes the given slots, fitted to the layout. */
    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = this.definition.layout().fit(items, this::warnResized);
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    /**
     * Returns true when the slot's layout entry lets the item in: the role is not extract only
     * and the entry's {@code accepts} test passes. Hoppers and the loaders' item wrappers ask
     * this for every insert; a player's slot asks the same ({@link MachineSlot#mayPlace}).
     *
     * @return false for a slot outside the layout
     */
    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        SlotEntry entry = entry(slot);
        return entry != null && !entry.role().extractOnly() && entry.accepts().test(stack);
    }

    /**
     * Returns the slots that outside code may use on a world face: those whose entry has the face
     * in its {@code sideMask} and has {@code outsideInsert} or {@code outsideExtract}. The array
     * is shared; callers must not change it.
     */
    @Override
    public int[] getSlotsForFace(Direction side) {
        return this.slotsByFace[side.get3DDataValue()];
    }

    /**
     * Returns true when outside code may put the item into the slot on this world face: the
     * entry has {@code outsideInsert}, the face is in its {@code sideMask} and
     * {@link #canPlaceItem} is true. A null side (a lookup with no face) skips only the face
     * test.
     */
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        SlotEntry entry = entry(slot);
        return entry != null && entry.outsideInsert() && isOpenOn(entry, side)
                && canPlaceItem(slot, stack);
    }

    /**
     * Returns true when outside code may take the item out of the slot on this world face: the
     * entry has {@code outsideExtract} and the face is in its {@code sideMask}.
     */
    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) {
        SlotEntry entry = entry(slot);
        return entry != null && entry.outsideExtract() && isOpenOn(entry, side);
    }

    /** Returns this block entity: its own slots, with the outside rules above. */
    @Override
    public final Container getContainer() {
        return this;
    }

    /**
     * Returns the energy buffer: {@code energyCapacityFe} of the definition, which outside code
     * can fill up to its size in one go and cannot drain. A fill marks the chunk for saving, so
     * the stored energy is saved.
     */
    @Override
    public final EnergyStorage getEnergyStorage() {
        return this.energy;
    }

    /** Returns the machine's tank ({@link #machineTank}); null when the machine has none. */
    @Override
    public final @Nullable FluidTank getFluidTank() {
        return machineTank();
    }

    /**
     * Returns the machine's fluid tank, which outside code reaches through any cell of the
     * machine. The subclass that has a tank returns the same object at each call, saves it in
     * {@link #saveMachine} and loads it in {@link #loadMachine}.
     *
     * @return the tank; null, the default, for a machine with no tank
     */
    protected @Nullable FluidTank machineTank() {
        return null;
    }

    private @Nullable SlotEntry entry(int slot) {
        List<SlotEntry> slots = this.definition.layout().slots();
        return slot >= 0 && slot < slots.size() ? slots.get(slot) : null;
    }

    private static boolean isOpenOn(SlotEntry entry, @Nullable Direction side) {
        return side == null || (entry.sideMask() & (1 << side.get3DDataValue())) != 0;
    }

    /**
     * Marks the block entity removed (its block broken or its chunk unloaded) and refreshes the
     * loader's lookups at the part cells ({@code refreshPartLookups}).
     */
    @Override
    public void setRemoved() {
        super.setRemoved();
        refreshPartLookups();
    }

    /**
     * Marks the block entity in the level again (its block placed or its chunk loaded) and
     * refreshes the loader's lookups at the part cells ({@code refreshPartLookups}).
     */
    @Override
    public void clearRemoved() {
        super.clearRemoved();
        refreshPartLookups();
    }

    /**
     * On the server: tells the loader that what each part cell offers may have changed
     * ({@code IPlatformHelper.invalidateCapabilities}). A part cell hands out this block entity's
     * objects, or the empty ones while this block entity is not loaded. A loader refreshes its
     * cached lookups on its own only where a block entity comes or goes, and a machine can stand
     * across a chunk border; without this, a cable at a part cell in the other chunk would keep
     * this block entity's objects after its chunk unloads, or the empty ones after it loads.
     * Vanilla calls {@code setRemoved} and {@code clearRemoved} on the server thread, with the
     * level set. It loads no chunk.
     */
    private void refreshPartLookups() {
        BlockState state = getBlockState();
        if (!(this.level instanceof ServerLevel serverLevel)
                || !(state.getBlock() instanceof MachineBlock machine)) {
            return;
        }
        Direction facing = state.getValue(MachineBlock.FACING);
        for (int cell = 1; cell < this.definition.cellCount(); cell++) {
            Services.PLATFORM.invalidateCapabilities(serverLevel,
                    machine.cellPos(this.worldPosition, facing, cell));
        }
    }

    /**
     * Makes the server menu of this machine, a {@link MachineMenu} of the machine's menu type.
     * The menu opens through a use on any cell of the finished machine.
     *
     * @param containerId the menu id
     * @param inventory   the inventory of the player who opens the menu
     * @return the menu
     */
    @Override
    protected abstract MachineMenu createMenu(int containerId, Inventory inventory);

    /**
     * Returns the values that an open menu sends to the client, at the {@code DATA_} indices of
     * {@link MachineMenu}: issues, flags, energy per-mille, then one per-mille value per task.
     * The server menu reads it; the client menu keeps what the server sends. All values are 0,
     * and there is no task value, until the machine has issues, flags, energy and tasks.
     *
     * @return the menu data; game-thread only
     */
    public ContainerData menuData() {
        return this.menuData;
    }

    /**
     * Makes the machine's tasks, in the order that the save lists them. The base calls it once,
     * at the first {@link #tasks()} call and never from the constructor, so a subclass may make
     * tasks that read its own fields.
     *
     * @return the tasks; may be empty, never null and with no null element
     */
    protected abstract List<MachineTask> createTasks();

    /**
     * Returns the machine's tasks, which {@link #createTasks} makes at the first call.
     *
     * @return an unmodifiable list, the same at each call
     */
    public List<MachineTask> tasks() {
        List<MachineTask> made = this.tasks;
        if (made == null) {
            made = List.copyOf(createTasks());
            this.tasks = made;
        }
        return made;
    }

    /**
     * Returns the issues that stop the machine now, other than {@code NO_POWER}: one bit
     * ({@code 1 << issue.bit()}) per {@link MachineIssue}. The work loop calls it once at each
     * rules check, after each task's {@code canRun}. It must not change the machine. The base
     * ignores a {@code NO_POWER} bit in the result and sets that bit itself.
     *
     * @return the issue bits
     */
    protected abstract int findIssues();

    /**
     * Returns the machine's issues: those of the last rules check ({@link #findIssues}), plus
     * {@code NO_POWER} while a task can run and the buffer held less than one tick's
     * {@link #powerDraw} at the last tick. A machine with no task to run has no {@code NO_POWER}.
     *
     * @return one bit ({@code 1 << issue.bit()}) per {@link MachineIssue}
     */
    public int issueMask() {
        return this.issueMask;
    }

    /** Returns true when no task runs: at the last rules check, no task could run. */
    public boolean isIdle() {
        return this.runningTasks == 0;
    }

    /**
     * Returns the tier of the upgrade in an upgrade slot: the {@link MachineUpgrade#tier()} of
     * the item there, or 0 when the slot is empty or holds an item that is not an upgrade of the
     * slot's kind.
     *
     * @param upgradeSlot the index of the upgrade slot in the definition's {@code upgrades()}
     *                    list, not a layout slot index: 0 is the definition's first upgrade slot
     * @return the tier, 0 for none
     * @throws IndexOutOfBoundsException if the definition has no upgrade slot at that index
     */
    public int tier(int upgradeSlot) {
        UpgradeSlot upgrade = this.definition.upgrades().get(upgradeSlot);
        ItemStack stack = getItem(upgrade.slot());
        return stack.getItem() instanceof MachineUpgrade item && item.kind() == upgrade.kind()
                ? item.tier()
                : 0;
    }

    /**
     * Returns the energy that the machine takes per working tick, in FE: 0 while it is idle;
     * else the run-cost draw ({@link RunCost#drawFePerTick}) of its fastest running task, from
     * {@link #baseDraw}, the task's base and current run times, and the run-cost factor
     * ({@code NublarConfig.runCostFactor}) of the highest tier among the upgrade slots whose kind
     * raises the run cost. The fastest task has the highest draw. With turbo on, both run times
     * are the turbo time, so the draw is the base draw times the factor. Allocates nothing.
     *
     * @return the draw, at least 0
     */
    public int powerDraw() {
        if (isIdle()) {
            return 0;
        }
        int baseDraw = baseDraw();
        double factor = NublarConfig.runCostFactor(runCostTier());
        List<MachineTask> all = tasks();
        int draw = 0;
        for (int i = 0; i < all.size(); i++) {
            MachineTask task = all.get(i);
            if (task.running()) {
                draw = Math.max(draw, RunCost.drawFePerTick(baseDraw,
                        task.currentBaseRunTimeTicks(), task.currentRunTimeTicks(), factor));
            }
        }
        return draw;
    }

    /** Returns the highest tier among the upgrade slots whose kind raises the run cost. */
    private int runCostTier() {
        List<UpgradeSlot> upgrades = this.definition.upgrades();
        int highest = 0;
        for (int i = 0; i < upgrades.size(); i++) {
            if (upgrades.get(i).kind().raisesRunCost()) {
                highest = Math.max(highest, tier(i));
            }
        }
        return highest;
    }

    /**
     * Returns the energy that a task draws per working tick at the base tier, in FE. The run-cost
     * rule scales it for faster tiers ({@link #powerDraw}).
     *
     * @return the draw, at least 0; the default is the config's
     *         {@code power.machine_base_draw_fe_per_tick}
     */
    protected int baseDraw() {
        return NublarConfig.machineBaseDrawFePerTick();
    }

    /**
     * Asks the work loop to check the rules at its next tick: each task's {@code canRun}, then
     * {@link #findIssues}. The base calls it on every slot change ({@link #setChanged}; a tier
     * change is a slot change), at the end of each run, and on each change of the energy buffer
     * while {@code NO_POWER} is set. A subclass calls it when something else that its rules read
     * changes, such as its tank.
     */
    protected final void markRulesDirty() {
        this.rulesDirty = true;
    }

    /**
     * Marks the block entity changed, as vanilla does, and asks the work loop to check the rules
     * ({@link #markRulesDirty}). Every slot change ends here: {@code setItem}, {@code removeItem},
     * a menu slot's {@code setChanged} (a partial shift-click out of a slot calls only that), a
     * hopper and the loaders' item wrappers. A change in place of a stack that a subclass holds
     * must call it too. A change of the energy buffer does not come here.
     */
    @Override
    public void setChanged() {
        super.setChanged();
        markRulesDirty();
    }

    /**
     * Ticks the machine's work; the master block's server ticker calls it every tick. In order:
     * when the rules are not dirty and no task runs, it returns at once. When the rules are
     * dirty, it asks each task's {@code canRun} and then {@link #findIssues}, once. When a task
     * runs, it takes {@link #powerDraw} from the buffer and advances each running task by one
     * tick, ending a run at its run time; when the buffer holds less, it sets {@code NO_POWER}
     * and advances nothing. No stream, boxing or allocation, unless a task's {@code finish}
     * allocates.
     *
     * @param level   the server level
     * @param pos     the master cell
     * @param state   the master's block state
     * @param machine the master's block entity
     */
    public static void serverTick(Level level, BlockPos pos, BlockState state,
            MachineBlockEntity machine) {
        machine.work();
    }

    private void work() {
        if (!this.rulesDirty && this.runningTasks == 0) {
            return;
        }
        List<MachineTask> all = tasks();
        if (this.rulesDirty) {
            this.rulesDirty = false;
            checkRules(all);
            if (this.runningTasks == 0) {
                return;
            }
        }
        int draw = powerDraw();
        int stored = this.energy.getEnergy();
        if (stored < draw) {
            this.issueMask |= NO_POWER_BIT;
            return;
        }
        this.issueMask &= ~NO_POWER_BIT;
        // The buffer's change marks the chunk for saving, which also saves the progress below.
        this.energy.setEnergy(stored - draw);
        for (int i = 0; i < all.size(); i++) {
            MachineTask task = all.get(i);
            if (task.running() && task.advance()) {
                markRulesDirty();
            }
        }
    }

    /**
     * Asks each task's {@code canRun}, then {@link #findIssues}. {@code NO_POWER} stays as the
     * last tick left it while a task can run; with no task to run it clears.
     */
    private void checkRules(List<MachineTask> all) {
        int running = 0;
        for (int i = 0; i < all.size(); i++) {
            MachineTask task = all.get(i);
            task.checkRules();
            if (task.running()) {
                running++;
            }
        }
        this.runningTasks = running;
        int noPower = running > 0 ? this.issueMask & NO_POWER_BIT : 0;
        this.issueMask = (findIssues() & ~NO_POWER_BIT) | noPower;
    }

    /**
     * Handles a change of the energy buffer: marks the chunk for saving, with no comparator
     * update (the machine gives no comparator signal) and no allocation, since the work loop
     * takes energy every working tick. While {@code NO_POWER} is set it also marks the rules
     * dirty. The work loop decides about power from the stored energy that it reads itself, so a
     * simulated fill that a loader takes back (NeoForge fills, then sets the old value) costs at
     * most one extra rules check.
     */
    private void energyChanged() {
        if (this.level != null) {
            this.level.blockEntityChanged(this.worldPosition);
        }
        if ((this.issueMask & NO_POWER_BIT) != 0) {
            markRulesDirty();
        }
    }

    /**
     * Writes the slot count, the slots, the stored energy, the progress of each task, then the
     * subclass's data ({@link #saveMachine}).
     */
    @Override
    protected final void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(SLOT_COUNT_TAG, this.items.size());
        ContainerHelper.saveAllItems(output, this.items);
        output.putInt(ENERGY_TAG, this.energy.getEnergy());
        List<MachineTask> all = tasks();
        int[] progress = new int[all.size()];
        for (int i = 0; i < progress.length; i++) {
            progress[i] = all.get(i).progressTicks();
        }
        output.putIntArray(PROGRESS_TAG, progress);
        saveMachine(output);
    }

    /**
     * Reads the slots at their saved count and fits them to the layout (one warning when the
     * counts differ), the stored energy (cut to the buffer size), the progress of each task, then
     * the subclass's data ({@link #loadMachine}). A save with no slot count has the layout's
     * count; a save with no energy has none; a task with no saved progress starts at 0. The rules
     * are checked again at the next tick.
     */
    @Override
    protected final void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int savedCount = Math.clamp(input.getIntOr(SLOT_COUNT_TAG, this.items.size()), 0,
                MAX_SAVED_SLOTS);
        NonNullList<ItemStack> saved = NonNullList.withSize(savedCount, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, saved);
        this.items = this.definition.layout().fit(saved, this::warnResized);
        this.energy.setEnergy(
                Math.clamp(input.getIntOr(ENERGY_TAG, 0), 0, this.energy.getCapacity()));
        int[] progress = input.getIntArray(PROGRESS_TAG).orElse(NO_PROGRESS);
        List<MachineTask> all = tasks();
        for (int i = 0; i < Math.min(progress.length, all.size()); i++) {
            all.get(i).loadProgress(progress[i]);
        }
        loadMachine(input);
        this.rulesDirty = true;
    }

    private void warnResized(String message) {
        Constants.LOG.warn("Machine {} at {}: {}", this.definition.name(), this.worldPosition,
                message);
    }

    /**
     * Writes the subclass's own data; the base has written the slots already. The base writes
     * nothing here.
     *
     * @param output where the block entity is saved
     */
    protected void saveMachine(ValueOutput output) {
    }

    /**
     * Reads the subclass's own data; the base has read the slots already. The base reads nothing
     * here.
     *
     * @param input the saved block entity
     */
    protected void loadMachine(ValueInput input) {
    }

    /** Adds no controller: no machine clip exists, and the renderer moves the bones in code. */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.animatableCache;
    }

    /**
     * Lists, for each world face, the slots that outside code may use there: the entries whose
     * {@code sideMask} has the face and that have {@code outsideInsert} or
     * {@code outsideExtract}.
     */
    private static int[][] slotsByFace(MachineLayout layout) {
        int[][] byFace = new int[FACES][];
        for (int face = 0; face < FACES; face++) {
            IntArrayList open = new IntArrayList();
            for (SlotEntry entry : layout.slots()) {
                boolean outside = entry.outsideInsert() || entry.outsideExtract();
                if (outside && (entry.sideMask() & (1 << face)) != 0) {
                    open.add(entry.index());
                }
            }
            byFace[face] = open.toIntArray();
        }
        return byFace;
    }

    /**
     * The energy buffer: as big as the definition says, filled from outside up to its size at
     * once, never drained from outside; the work loop takes energy with {@code setEnergy}. A
     * change goes to {@link #energyChanged}.
     */
    private final class MachineEnergyStorage extends DefaultEnergyStorage {
        MachineEnergyStorage(int capacity) {
            super(capacity, capacity, 0);
        }

        @Override
        public void setChanged() {
            energyChanged();
        }
    }
}
