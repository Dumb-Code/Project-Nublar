package net.dumbcode.projectnublar;

import net.blay09.mods.balm.world.BalmContainerProvider;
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
 * NeoForge's item lookup with no face at a machine's cells. NeoForge's own wrapper then asks
 * nothing before an extract, so a pipe could empty each slot. This lookup answers as at a face.
 */
final class MachineItemLookup {
    /** Any face does: each slot of a machine is open on every face or on none. */
    private static final Direction ANY_FACE = Direction.UP;

    private MachineItemLookup() {
        throw new AssertionError("No instances");
    }

    /** Adds the lookup before Balm's, which registers its own at the lowest event priority. */
    static void register(RegisterCapabilitiesEvent event) {
        for (var machine : BlockInit.FACE_RULES_FOR_EVERY_PIPE) {
            register(event, machine.masterType().get());
            register(event, machine.partType().get());
        }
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
