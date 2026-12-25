package net.dumbcode.projectnublar;

import net.blay09.mods.balm.world.BalmContainerProvider;
import net.dumbcode.projectnublar.machine.MachineDefinitions;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
import org.jetbrains.annotations.Nullable;

/**
 * Applies the face rules to machine and generator lookups without a face. NeoForge's wrapper skips
 * the extraction check when the face is null.
 */
final class MachineItemLookup {
    /** Each slot has the same rules on all six faces. */
    private static final Direction ANY_FACE = Direction.UP;

    private MachineItemLookup() {
        throw new AssertionError("No instances");
    }

    /** Adds the lookup before Balm's, which registers its own at the lowest event priority. */
    static void register(RegisterCapabilitiesEvent event) {
        for (var machine : MachineDefinitions.all()) {
            register(event, machine.masterType().get());
            register(event, machine.partType().get());
        }
        register(event, BlockInit.GENERATOR.get());
        register(event, BlockInit.ADVANCED_GENERATOR_BLOCK_ENTITY.get());
        register(event, BlockInit.ADVANCED_GENERATOR_PART_BLOCK_ENTITY.get());
    }

    private static void register(RegisterCapabilitiesEvent event, BlockEntityType<?> type) {
        event.registerBlockEntity(
                Capabilities.Item.BLOCK,
                type,
                (entity, side) -> side == null ? atAnyFace(entity) : null);
    }

    /** Null, for a part cell with no master, leaves the lookup to Balm, which finds no slot. */
    private static @Nullable ResourceHandler<ItemResource> atAnyFace(BlockEntity entity) {
        return ((BalmContainerProvider) entity).getContainer() instanceof WorldlyContainer container
                ? new WorldlyContainerWrapper(container, ANY_FACE)
                : null;
    }
}
