package net.dumbcode.projectnublar;

import net.blay09.mods.balm.world.BalmContainerProvider;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.Direction;

/**
 * Fabric's item lookup with no face at a machine's cells. Fabric's own wrapper then asks only
 * {@code canPlaceItem} before an insert and nothing before an extract, so a pipe could fill an
 * upgrade slot and empty each slot. This lookup answers as at a face.
 */
final class MachineItemLookup {
    /** Any face does: each slot of a machine is open on every face or on none. */
    private static final Direction ANY_FACE = Direction.UP;

    private MachineItemLookup() {
        throw new AssertionError("No instances");
    }

    static void register() {
        for (var machine : BlockInit.FACE_RULES_FOR_EVERY_PIPE) {
            // Fabric tries a block-specific provider before any fallback, including Balm's. Null
            // leaves a lookup with a face to them.
            ItemStorage.SIDED.registerForBlockEntities(
                    (entity, side) ->
                            side == null
                                    ? ContainerStorage.of(
                                            ((BalmContainerProvider) entity).getContainer(),
                                            ANY_FACE)
                                    : null,
                    machine.masterType().get(),
                    machine.partType().get());
        }
    }
}
