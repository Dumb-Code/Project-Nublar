package net.dumbcode.projectnublar;

import net.blay09.mods.balm.world.BalmContainerProvider;
import net.dumbcode.projectnublar.machine.MachineDefinitions;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Applies the face rules to machine and generator lookups without a face. Fabric's wrapper skips
 * both face checks when the face is null.
 */
final class MachineItemLookup {
    /** Each slot has the same rules on all six faces. */
    private static final Direction ANY_FACE = Direction.UP;

    private MachineItemLookup() {
        throw new AssertionError("No instances");
    }

    static void register() {
        for (var machine : MachineDefinitions.all()) {
            ItemStorage.SIDED.registerForBlockEntities(
                    MachineItemLookup::withoutFace,
                    machine.masterType().get(),
                    machine.partType().get());
        }
        ItemStorage.SIDED.registerForBlockEntities(
                MachineItemLookup::withoutFace, BlockInit.GENERATOR.get());
        // Fabric keeps one provider per block. The core and part types share this block.
        ItemStorage.SIDED.registerForBlocks(
                (level, pos, state, entity, side) -> withoutFace(entity, side),
                BlockInit.ADVANCED_GENERATOR.get());
    }

    /** Leaves requests with a face to Fabric and Balm. A part can have no loaded core. */
    private static @Nullable ContainerStorage withoutFace(
            @Nullable BlockEntity entity, @Nullable Direction side) {
        if (side != null || !(entity instanceof BalmContainerProvider provider)) {
            return null;
        }
        var container = provider.getContainer();
        return container == null ? null : ContainerStorage.of(container, ANY_FACE);
    }
}
