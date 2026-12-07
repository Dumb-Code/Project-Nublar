package net.dumbcode.projectnublar;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * The pipe of the Sequencer's pipe GameTest on NeoForge ({@code SequencerPipeGameTests.Pipe}): item
 * transfers through NeoForge's resource handlers.
 */
final class NeoForgeItemPipe {
    private NeoForgeItemPipe() {
        throw new AssertionError("No instances");
    }

    static int move(
            ServerLevel level, BlockPos cell, ItemStack take, ItemStack put, boolean commit) {
        ResourceHandler<ItemResource> handler =
                level.getCapability(Capabilities.Item.BLOCK, cell, null);
        if (handler == null) {
            return 0;
        }
        try (Transaction transaction = Transaction.openRoot()) {
            int moved = 0;
            if (!take.isEmpty()) {
                moved += handler.extract(ItemResource.of(take), take.getCount(), transaction);
            }
            if (!put.isEmpty()) {
                moved += handler.insert(ItemResource.of(put), put.getCount(), transaction);
            }
            if (commit) {
                transaction.commit();
            }
            return moved;
        }
    }
}
