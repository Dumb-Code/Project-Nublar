package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.dumbcode.projectnublar.client.SyncedEdgePairing;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells {@link SyncedEdgePairing} when a packet adds an entity and when a bundle starts and ends. A
 * mixin, because NeoForge fires no event for the end of a bundle.
 */
@Mixin(ClientPacketListener.class)
abstract class ClientPacketListenerMixin {
    @Unique private final SyncedEdgePairing projectnublar$edgePairing = new SyncedEdgePairing();

    /** After the thread check: before it, the method also runs on the network thread. */
    @Inject(
            method = "handleBundlePacket",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/network/protocol/PacketUtils;"
                                            + "ensureRunningOnSameThread("
                                            + "Lnet/minecraft/network/protocol/Packet;"
                                            + "Lnet/minecraft/network/PacketListener;"
                                            + "Lnet/minecraft/network/PacketProcessor;)V",
                            shift = At.Shift.AFTER))
    private void projectnublar$startBundle(ClientboundBundlePacket packet, CallbackInfo callback) {
        projectnublar$edgePairing.bundleStarted();
    }

    @Inject(
            method = "handleAddEntity",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/multiplayer/ClientLevel;"
                                            + "addEntity(Lnet/minecraft/world/entity/Entity;)V",
                            shift = At.Shift.AFTER))
    private void projectnublar$noteAddedEntity(
            ClientboundAddEntityPacket packet, CallbackInfo callback, @Local Entity entity) {
        projectnublar$edgePairing.entityAdded(entity);
    }

    @Inject(method = "handleBundlePacket", at = @At("RETURN"))
    private void projectnublar$endBundle(ClientboundBundlePacket packet, CallbackInfo callback) {
        projectnublar$edgePairing.bundleEnded();
    }
}
