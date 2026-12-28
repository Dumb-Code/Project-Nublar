package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.dumbcode.projectnublar.client.vehicle.RoofCover;
import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives the display clock each server time before vanilla sets the level time, and lets no rain
 * splash under the closed roof of a park vehicle ({@link RoofCover}).
 */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @Inject(method = "setTimeFromServer", at = @At("HEAD"))
    private void projectnublar$serverTime(long gameTime, CallbackInfo callback) {
        ClientClock.serverTime((Level) (Object) this, gameTime);
    }

    /**
     * The first place in the method is that of a splash; the second one is for the sound of rain
     * over the player's head and stays. The game leaves out a splash at the bottom of the level.
     */
    @ModifyExpressionValue(
            method = "tickWeatherEffects",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/multiplayer/ClientLevel;"
                                            + "getHeightmapPos("
                                            + "Lnet/minecraft/world/level/levelgen/Heightmap$Types;"
                                            + "Lnet/minecraft/core/BlockPos;)"
                                            + "Lnet/minecraft/core/BlockPos;",
                            ordinal = 0))
    private BlockPos projectnublar$noSplashUnderRoof(BlockPos ground) {
        if (RoofCover.isUnder(ground.getY(), ground.getX(), ground.getZ())) {
            return ground.atY(((Level) (Object) this).getMinY());
        }
        return ground;
    }
}
