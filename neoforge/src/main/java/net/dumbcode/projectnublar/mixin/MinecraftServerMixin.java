package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.config.ConfigFiles;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Migrates before either server loads the world's settings in {@code initServer}. The call must
 * stay inside the {@code try} block so a failure reaches the server's crash handler.
 */
@Mixin(MinecraftServer.class)
abstract class MinecraftServerMixin {
    @Inject(
            method = "runServer()V",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/server/MinecraftServer;initServer()Z"),
            require = 1,
            allow = 1)
    private void projectnublar$migrateSettings(CallbackInfo callback) {
        MinecraftServer server = (MinecraftServer) (Object) this;
        ConfigFiles.migrateWorld(server.getWorldPath(LevelResource.ROOT));
    }
}
