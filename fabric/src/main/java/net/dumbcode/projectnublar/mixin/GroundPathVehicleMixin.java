package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.dumbcode.projectnublar.entity.api.ParkedVehicles;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps the goal of a walk on the parked vehicle on which it lies ({@link ParkedVehicles#goalOn}).
 * Vanilla moves it down to the ground, and it asks the blocks of the chunk itself, so no override
 * can answer. The navigation of the dinosaurs goes through the same method.
 */
@Mixin(GroundPathNavigation.class)
abstract class GroundPathVehicleMixin extends PathNavigation {
    /** Never runs: the mixin only borrows the fields of {@code PathNavigation}. */
    private GroundPathVehicleMixin(Mob mob, Level level) {
        super(mob, level);
    }

    @WrapOperation(
            method =
                    "createPath(Lnet/minecraft/core/BlockPos;I)"
                            + "Lnet/minecraft/world/level/pathfinder/Path;",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/ai/navigation/"
                                            + "GroundPathNavigation;findSurfacePosition("
                                            + "Lnet/minecraft/world/level/chunk/LevelChunk;"
                                            + "Lnet/minecraft/core/BlockPos;I)"
                                            + "Lnet/minecraft/core/BlockPos;"))
    private BlockPos projectnublar$stayOnVehicle(
            GroundPathNavigation navigation,
            LevelChunk chunk,
            BlockPos asked,
            int reachRange,
            Operation<BlockPos> original) {
        BlockPos onBlocks = original.call(navigation, chunk, asked, reachRange);
        return ParkedVehicles.goalOn(mob, asked, onBlocks);
    }
}
