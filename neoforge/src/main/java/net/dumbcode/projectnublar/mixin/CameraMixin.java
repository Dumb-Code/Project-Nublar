package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.client.vehicle.DeckRide;
import net.dumbcode.projectnublar.client.vehicle.VehicleView;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The views of a rider of a park vehicle: over the steering wheel, from outside behind the whole
 * vehicle, and the look back. {@link VehicleView} works them out; the game still turns the mirrored
 * view, steps back by the rider's camera distance and stops at walls. A player on the deck of a
 * truck turns and tilts along with it ({@link DeckRide}).
 *
 * <p>As on Fabric, but NeoForge's camera has a roll. What another mod sets in {@code
 * ViewportEvent.ComputeCameraAngles} stays, the roll too.
 */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow private @Nullable Entity entity;
    @Shadow private Vec3 position;
    @Shadow private float xRot;
    @Shadow private float yRot;
    @Shadow private float roll;
    @Shadow @Final private Vector3f forwards;
    @Shadow @Final private Vector3f up;
    @Shadow @Final private Vector3f left;
    @Shadow @Final private Quaternionf rotation;

    @Shadow
    protected abstract void setRotation(float yRot, float xRot, float roll);

    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    /** The first question for the kind of view comes when the game has aimed the camera. */
    @Inject(
            method = "alignWithEntity(F)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/Options;getCameraType()"
                                            + "Lnet/minecraft/client/CameraType;",
                            ordinal = 0))
    private void projectnublar$sitInVehicle(float partialTicks, CallbackInfo callback) {
        projectnublar$take(VehicleView.of(entity, partialTicks, yRot, xRot));
        float turn = DeckRide.viewTurn(entity, partialTicks);
        if (turn != 0.0F) {
            setRotation(yRot + turn, xRot, roll);
        }
    }

    @Inject(method = "alignWithEntity(F)V", at = @At("TAIL"))
    private void projectnublar$moveWithVehicle(float partialTicks, CallbackInfo callback) {
        projectnublar$take(VehicleView.lookBack(entity, partialTicks));
        VehicleView.tilt(entity, rotation, forwards, up, left);
        double shake =
                VehicleView.shakeUp(entity, partialTicks) + DeckRide.viewUp(entity, partialTicks);
        if (shake != 0.0) {
            setPosition(position.x, position.y + shake, position.z);
        }
    }

    @Unique
    private void projectnublar$take(@Nullable VehicleView view) {
        if (view != null) {
            setRotation(view.yaw(), view.pitch(), roll);
            setPosition(view.x(), view.y(), view.z());
        }
    }
}
