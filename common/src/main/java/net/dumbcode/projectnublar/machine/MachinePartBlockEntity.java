package net.dumbcode.projectnublar.machine;

import com.mojang.serialization.MapCodec;
import net.blay09.mods.balm.platform.energy.BalmEnergyStorageProvider;
import net.blay09.mods.balm.platform.energy.DefaultEnergyStorage;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.blay09.mods.balm.platform.fluid.BalmFluidTankProvider;
import net.blay09.mods.balm.platform.fluid.DefaultFluidTank;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.blay09.mods.balm.world.BalmContainerProvider;
import net.blay09.mods.balm.world.EmptyContainer;
import net.dumbcode.projectnublar.machine.rule.AddedSave;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Container;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * A part cell has no ticker. After a mirror it keeps the old master's save until the new
 * master takes it. Its block state holds its index. It keeps a reference
 * to the master at removal so the player's break can get the parts after the master is gone.
 * <p>
 * A hopper, a pipe or a cable of another mod at a part cell reaches the master: the container,
 * the energy storage and the tank that this block entity hands out are the master's objects, so
 * the master's per-slot and per-face rules apply (the face is the part cell's world face). Balm
 * offers them to each loader's item, fluid and energy lookups. While the master's chunk is not
 * loaded, or with no master, it hands out a container with no slot, an energy storage of size 0
 * and a tank of size 0, so a lookup finds nothing to move. It never loads a chunk.
 */
public final class MachinePartBlockEntity extends BlockEntity
        implements BalmContainerProvider, BalmEnergyStorageProvider, BalmFluidTankProvider {
    /** What a part cell with no loaded master offers for items: no slot. */
    private static final Container NO_CONTAINER = EmptyContainer.INSTANCE;
    /** What a part cell with no loaded master offers for energy: size 0, which never changes. */
    private static final EnergyStorage NO_ENERGY = new DefaultEnergyStorage(0) {
        @Override
        public void setEnergy(int energy) {
        }
    };
    /** What a part cell with no loaded master offers for fluid: size 0, which never changes. */
    private static final FluidTank NO_TANK = new DefaultFluidTank(0) {
        @Override
        public void setFluid(int slot, Fluid fluid, int amount) {
        }

        @Override
        public void setAmount(int slot, int amount) {
        }
    };

    private static final String HANDOVER = "handover";
    private static final MapCodec<CompoundTag> WHOLE_SAVE =
            MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    private CompoundTag added = new CompoundTag();
    private @Nullable MachineBlockEntity ownerAtRemoval;

    /**
     * Makes the block entity of one part cell.
     *
     * @param type  the machine's part block entity type
     * @param pos   the part cell
     * @param state the part cell's block state
     */
    public MachinePartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * Returns the block entity of this cell's master. It never loads a chunk.
     *
     * @return the master's block entity; null when this block entity is not in a level, or the
     *         master cell is unloaded or holds no master of this machine, or the master's block
     *         entity is removed
     */
    public @Nullable MachineBlockEntity master() {
        return this.level == null
                ? null
                : findMaster(this.level, this.worldPosition, getBlockState());
    }

    static @Nullable MachineBlockEntity findMaster(Level level, BlockPos pos, BlockState state) {
        BlockPos masterPos = MachineBlock.findMaster(level, pos, state);
        if (masterPos == null) {
            return null;
        }
        return level.getBlockEntity(masterPos) instanceof MachineBlockEntity machine
                        && !machine.isRemoved()
                ? machine
                : null;
    }

    @Override
    @SuppressWarnings("deprecation") // Only the map reader can keep unknown root keys.
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        if (input.getInt(MachineBlockEntity.SLOT_COUNT_TAG).isPresent()) {
            // The data belong to the old master, including its own projectnublar compound.
            this.added = new CompoundTag();
            this.added.put(HANDOVER, input.read(WHOLE_SAVE).orElseThrow().copy());
        } else {
            this.added = AddedSave.load(input);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        AddedSave.save(output, this.added);
    }

    @Nullable CompoundTag handover() {
        return this.added.get(HANDOVER) instanceof CompoundTag data ? data : null;
    }

    void clearHandover() {
        this.added.remove(HANDOVER);
        setChanged();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        this.ownerAtRemoval = master();
        if (this.ownerAtRemoval != null && handover() != null) {
            this.ownerAtRemoval.takeHandover();
        }
        super.preRemoveSideEffects(pos, state);
    }

    /** Only loot may use a removed master. Pipes and cables still need a live one. */
    @Nullable MachineBlockEntity ownerForDrops() {
        MachineBlockEntity owner = master();
        return owner != null ? owner : this.ownerAtRemoval;
    }

    /**
     * Marks the block entity removed (its cell broken or its chunk unloaded) and tells the power
     * networks, which feed the master through any cell ({@link PowerHooks}).
     */
    @Override
    public void setRemoved() {
        super.setRemoved();
        PowerHooks.memberChanged(this.level, this.worldPosition);
    }

    /**
     * Marks the block entity in the level again (its cell placed or its chunk loaded) and tells the
     * power networks ({@link PowerHooks}).
     */
    @Override
    public void clearRemoved() {
        super.clearRemoved();
        PowerHooks.memberChanged(this.level, this.worldPosition);
    }

    /** Returns the master's container; a container with no slot when no master is loaded. */
    @Override
    public Container getContainer() {
        MachineBlockEntity master = master();
        return master == null ? NO_CONTAINER : master.getContainer();
    }

    /** Returns the master's energy buffer; a buffer of size 0 when no master is loaded. */
    @Override
    public EnergyStorage getEnergyStorage() {
        MachineBlockEntity master = master();
        return master == null ? NO_ENERGY : master.getEnergyStorage();
    }

    /**
     * Returns the master's tank; a tank of size 0 when no master is loaded.
     *
     * @return null when the loaded master has no tank, as the master itself
     */
    @Override
    public @Nullable FluidTank getFluidTank() {
        MachineBlockEntity master = master();
        return master == null ? NO_TANK : master.getFluidTank();
    }
}
