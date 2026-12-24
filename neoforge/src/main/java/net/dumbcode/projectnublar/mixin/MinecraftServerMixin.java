package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.config.ConfigFiles;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** NeoForge corrects the world's settings during server init, before its first server event. */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Inject(method = "runServer()V", at = @At("HEAD"))
    private void projectnublar$migrateSettings(CallbackInfo callback) {
        MinecraftServer server = (MinecraftServer) (Object) this;
        ConfigFiles.migrateWorld(server.getWorldPath(LevelResource.ROOT));
    }
}
