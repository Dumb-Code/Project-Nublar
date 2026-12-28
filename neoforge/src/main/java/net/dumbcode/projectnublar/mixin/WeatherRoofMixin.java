package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.dumbcode.projectnublar.client.vehicle.RoofCover;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.state.level.WeatherRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets the drawn rain and snow end on the closed roof of a park vehicle ({@link RoofCover}). A
 * mixin, because the game asks only the blocks of a column how far down it falls, and no loader has
 * an event for one column.
 */
@Mixin(WeatherEffectRenderer.class)
abstract class WeatherRoofMixin {
    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void projectnublar$findRoofs(
            ClientLevel level,
            float partialTicks,
            Vec3 cameraPos,
            WeatherRenderState renderState,
            CallbackInfo callback) {
        RoofCover.frame(level, cameraPos, partialTicks);
    }

    /** Before the two of the column, the method has the three of the block of the camera. */
    @ModifyExpressionValue(
            method = "extractRenderState",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/multiplayer/ClientLevel;getHeight("
                                            + "Lnet/minecraft/world/level/levelgen/"
                                            + "Heightmap$Types;II)I"))
    private int projectnublar$endOnRoof(
            int height, @Local(ordinal = 3) int z, @Local(ordinal = 4) int x) {
        return RoofCover.raise(height, x, z);
    }
}
