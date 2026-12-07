package net.dumbcode.projectnublar;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

/**
 * The pipe of the Sequencer's pipe GameTest on Fabric ({@code SequencerPipeGameTests.Pipe}): item
 * transfers through the Fabric Transfer API.
 */
final class FabricItemPipe {
    private FabricItemPipe() {
        throw new AssertionError("No instances");
    }

    static int move(
            ServerLevel level, BlockPos cell, ItemStack take, ItemStack put, boolean commit) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, cell, null);
        if (storage == null) {
            return 0;
        }
        try (Transaction transaction = Transaction.openOuter()) {
            long moved = 0;
            if (!take.isEmpty()) {
                moved += storage.extract(ItemVariant.of(take), take.getCount(), transaction);
            }
            if (!put.isEmpty()) {
                moved += storage.insert(ItemVariant.of(put), put.getCount(), transaction);
            }
            if (commit) {
                transaction.commit();
            }
            return (int) moved;
        }
    }
}
