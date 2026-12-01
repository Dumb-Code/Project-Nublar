package net.dumbcode.projectnublar.machine;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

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
 * Game-thread only, as every block entity.
 */
public abstract class MachineBlockEntity extends BaseContainerBlockEntity
        implements GeoBlockEntity {
    /** The save key of the slot count, a frozen save contract. */
    private static final String SLOT_COUNT_TAG = "slot_count";
    /** A saved slot index is an unsigned byte, so a save holds at most this many slots. */
    private static final int MAX_SAVED_SLOTS = 256;

    private final MachineDefinition definition;
    private final AnimatableInstanceCache animatableCache = GeckoLibUtil.createInstanceCache(this);
    private final ContainerData menuData = new SimpleContainerData(MachineMenu.DATA_FIRST_TASK);
    private NonNullList<ItemStack> items;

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

    /** Writes the slot count, the slots, then the subclass's data ({@link #saveMachine}). */
    @Override
    protected final void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(SLOT_COUNT_TAG, this.items.size());
        ContainerHelper.saveAllItems(output, this.items);
        saveMachine(output);
    }

    /**
     * Reads the slots at their saved count and fits them to the layout (one warning when the
     * counts differ), then the subclass's data ({@link #loadMachine}). A save with no slot count
     * has the layout's count.
     */
    @Override
    protected final void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        int savedCount = Math.clamp(input.getIntOr(SLOT_COUNT_TAG, this.items.size()), 0,
                MAX_SAVED_SLOTS);
        NonNullList<ItemStack> saved = NonNullList.withSize(savedCount, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, saved);
        this.items = this.definition.layout().fit(saved, this::warnResized);
        loadMachine(input);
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
}
