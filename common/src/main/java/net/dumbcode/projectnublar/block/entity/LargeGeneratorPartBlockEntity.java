package net.dumbcode.projectnublar.block.entity;

import com.mojang.serialization.MapCodec;
import java.util.function.Consumer;
import net.blay09.mods.balm.platform.energy.BalmEnergyStorageProvider;
import net.blay09.mods.balm.platform.energy.DefaultEnergyStorage;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.blay09.mods.balm.world.BalmContainerProvider;
import net.blay09.mods.balm.world.EmptyContainer;
import net.dumbcode.projectnublar.block.LargeGeneratorBlock;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.machine.rule.AddedSave;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/** A conducting cell with no local inventory, energy or tick. Game thread only. */
public final class LargeGeneratorPartBlockEntity extends BlockEntity
        implements BalmContainerProvider, BalmEnergyStorageProvider, HoverInfoProvider {
    private static final EnergyStorage NO_ENERGY =
            new DefaultEnergyStorage(0) {
                @Override
                public void setEnergy(int energy) {
                    // Shared by all parts without a loaded core.
                }
            };

    private static final String HANDOVER = "handover";
    private static final MapCodec<CompoundTag> WHOLE_SAVE =
            MapCodec.assumeMapUnsafe(CompoundTag.CODEC);

    private CompoundTag added = new CompoundTag();
    private @Nullable LargeGeneratorBlockEntity ownerAtRemoval;

    /** Creates a part whose state identifies its core. */
    public LargeGeneratorPartBlockEntity(BlockPos pos, BlockState state) {
        super(BlockInit.LARGE_GENERATOR_PART_BLOCK_ENTITY.get(), pos, state);
    }

    private @Nullable LargeGeneratorBlockEntity core() {
        return level == null
                ? null
                : LargeGeneratorBlock.findCore(level, worldPosition, getBlockState());
    }

    @Override
    @SuppressWarnings("deprecation") // Only the map reader can keep unknown root keys.
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        if (input.getInt("burn_ticks_left").isPresent()) {
            // The data belong to the old core, including its own projectnublar compound.
            added = new CompoundTag();
            added.put(HANDOVER, input.read(WHOLE_SAVE).orElseThrow().copy());
        } else {
            added = AddedSave.load(input);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        AddedSave.save(output, added);
    }

    @Nullable CompoundTag handover() {
        return added.get(HANDOVER) instanceof CompoundTag data ? data : null;
    }

    void clearHandover() {
        added.remove(HANDOVER);
        setChanged();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        ownerAtRemoval = core();
        if (ownerAtRemoval != null && handover() != null) {
            ownerAtRemoval.takeHandover();
        }
        super.preRemoveSideEffects(pos, state);
    }

    /** Returns the live core, or the core at removal for a player's later loot query. */
    public @Nullable LargeGeneratorBlockEntity ownerForDrops() {
        var owner = core();
        return owner != null ? owner : ownerAtRemoval;
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        PowerHooks.memberChanged(level, worldPosition);
    }

    @Override
    public void clearRemoved() {
        super.clearRemoved();
        PowerHooks.memberChanged(level, worldPosition);
    }

    @Override
    public Container getContainer() {
        var owner = core();
        return owner == null ? EmptyContainer.INSTANCE : owner;
    }

    @Override
    public EnergyStorage getEnergyStorage() {
        var owner = core();
        return owner == null ? NO_ENERGY : owner.getEnergyStorage();
    }

    @Override
    public void addHoverLines(Consumer<Component> lines, long gameTime) {
        var owner = core();
        if (owner != null) {
            owner.addHoverLines(lines, gameTime);
        }
    }

    @Override
    public long hoverLinesKey(long gameTime) {
        var owner = core();
        return owner == null ? Long.MIN_VALUE : owner.hoverLinesKey(gameTime);
    }
}
