package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.time.ClientClock;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives the display clock each server time before vanilla sets the level time. */
@Mixin(ClientLevel.class)
abstract class ClientLevelMixin {
    @Inject(method = "setTimeFromServer", at = @At("HEAD"))
    private void projectnublar$serverTime(long gameTime, CallbackInfo callback) {
        ClientClock.serverTime((Level) (Object) this, gameTime);
    }
}
