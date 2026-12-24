package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.client.vehicle.HeadlightField;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells {@link HeadlightField} which blocks come from the server. A light block of the server can
 * be the same as one of the headlights, and the block alone does not say whose it is. A mixin,
 * because NeoForge fires no event for a block that the server changes on a client.
 *
 * <p>The hooks are at the end of each method. The start also runs on the network thread.
 */
@Mixin(ClientPacketListener.class)
abstract class VehicleLightPacketMixin {
    @Inject(method = "handleBlockUpdate", at = @At("RETURN"))
    private void projectnublar$noteServerBlock(
            ClientboundBlockUpdatePacket packet, CallbackInfo callback) {
        HeadlightField.serverPut(packet.getPos());
    }

    @Inject(method = "handleChunkBlocksUpdate", at = @At("RETURN"))
    private void projectnublar$noteServerBlocks(
            ClientboundSectionBlocksUpdatePacket packet, CallbackInfo callback) {
        packet.runUpdates((pos, _) -> HeadlightField.serverPut(pos));
    }

    @Inject(method = "handleLevelChunkWithLight", at = @At("RETURN"))
    private void projectnublar$noteServerChunk(
            ClientboundLevelChunkWithLightPacket packet, CallbackInfo callback) {
        HeadlightField.serverSentChunk(packet.getX(), packet.getZ());
    }
}
