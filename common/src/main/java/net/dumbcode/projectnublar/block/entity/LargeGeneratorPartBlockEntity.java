package net.dumbcode.projectnublar.block.entity;

import java.util.function.Consumer;
import net.blay09.mods.balm.platform.energy.BalmEnergyStorageProvider;
import net.blay09.mods.balm.platform.energy.DefaultEnergyStorage;
import net.blay09.mods.balm.platform.energy.EnergyStorage;
import net.blay09.mods.balm.world.BalmContainerProvider;
import net.blay09.mods.balm.world.EmptyContainer;
import net.dumbcode.projectnublar.block.LargeGeneratorBlock;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.power.api.PowerHooks;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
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
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        ownerAtRemoval = core();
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
