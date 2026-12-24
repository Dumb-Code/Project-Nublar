package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.AreaWatch;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells the measured pens each changed block ({@link AreaWatch}). A mixin, because vanilla's block
 * updates reach only mobs that walk, and the loaders have no event for every change.
 *
 * <p>{@code Level.setBlock} calls this method after each change. It must be the head: the game
 * leaves the method early when the block means nothing to a villager, so nearly no change comes to
 * its end.
 */
@Mixin(ServerLevel.class)
abstract class ServerLevelBlockChangeMixin {
    @Inject(method = "updatePOIOnBlockStateChange", at = @At("HEAD"))
    private void projectnublar$tellPens(
            BlockPos pos, BlockState before, BlockState after, CallbackInfo info) {
        AreaWatch.blockChanged((ServerLevel) (Object) this, pos, before, after);
    }
}
