package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleMoveCheck;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets the server check the moves of a park vehicle with the whole length of the vehicle. Vanilla
 * looks at the small box at the seats only, and it would drive a Jeep's nose through a wall.
 *
 * <p>The hook is at the first place where vanilla reads the vehicle's position. By then vanilla has
 * checked that the numbers are numbers and that the sender drives this vehicle. The rest of
 * vanilla's check never runs for a park vehicle.
 */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class VehicleMovePacketMixin {
    @Shadow public ServerPlayer player;

    @Shadow
    private void handlePlayerKnownMovement(Vec3 movement) {
        throw new AssertionError("Mixin puts vanilla's method here");
    }

    @Inject(
            method = "handleMoveVehicle",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/world/entity/Entity;getX()D",
                            ordinal = 0),
            cancellable = true)
    private void projectnublar$guardParkVehicle(
            ServerboundMoveVehiclePacket packet, CallbackInfo callback) {
        if (player.getRootVehicle() instanceof VehicleEntity vehicle) {
            Vec3 movement = VehicleMoveCheck.handle(vehicle, player, packet);
            if (movement != null) {
                handlePlayerKnownMovement(movement);
            }
            callback.cancel();
        }
    }
}
