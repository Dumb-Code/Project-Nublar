package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.client.model.SkinReload;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Counts the frames that the player sees and makes at most one dinosaur skin in each: the count
 * goes on before the world and the screen are extracted, and the skin is made after both. A mixin,
 * because no event of NeoForge fires before the world is extracted. The panorama screenshot
 * extracts from another method, so it counts for nothing here.
 */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(
            method = "renderFrame(Z)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/GameRenderer;"
                                            + "extract(Lnet/minecraft/client/DeltaTracker;Z)V"))
    private void projectnublar$startFrame(boolean advanceGameTime, CallbackInfo callback) {
        FrameCount.next();
        SkinReload.beforeFrame();
    }

    @Inject(
            method = "renderFrame(Z)V",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/GameRenderer;"
                                            + "extract(Lnet/minecraft/client/DeltaTracker;Z)V",
                            shift = At.Shift.AFTER))
    private void projectnublar$makeOneSkin(boolean advanceGameTime, CallbackInfo callback) {
        SkinBaker.get().runJob();
    }
}
