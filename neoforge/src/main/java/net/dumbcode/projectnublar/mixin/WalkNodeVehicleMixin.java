package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.dumbcode.projectnublar.entity.api.ParkedVehicles;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.NodeEvaluator;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets the path of a cow, a villager and each other animal that walks as vanilla does lead over a
 * parked vehicle ({@link ParkedVehicles}). Vanilla's search reads blocks only, and it has no hook
 * for an entity that is a floor. The dinosaurs' own evaluator, and those of vanilla for the air and
 * the water, are subclasses and stay as they are.
 */
@Mixin(WalkNodeEvaluator.class)
abstract class WalkNodeVehicleMixin extends NodeEvaluator {
    @Unique private ParkedVehicles projectnublar$vehicles = ParkedVehicles.NONE;

    @Inject(method = "prepare", at = @At("TAIL"))
    private void projectnublar$findVehicles(
            PathNavigationRegion level, Mob entity, CallbackInfo callback) {
        if (((Object) this).getClass() == WalkNodeEvaluator.class) {
            projectnublar$vehicles = ParkedVehicles.forVanilla(entity);
        }
    }

    @Inject(method = "done", at = @At("HEAD"))
    private void projectnublar$forgetVehicles(CallbackInfo callback) {
        projectnublar$vehicles = ParkedVehicles.NONE;
    }

    @ModifyReturnValue(method = "getPathTypeOfMob", at = @At("RETURN"))
    private PathType projectnublar$typeOnVehicle(
            PathType type,
            @Local(ordinal = 0, argsOnly = true) int x,
            @Local(ordinal = 1, argsOnly = true) int y,
            @Local(ordinal = 2, argsOnly = true) int z) {
        return projectnublar$vehicles.typeAt(
                projectnublar$middle(x), y, projectnublar$middle(z), type);
    }

    @ModifyReturnValue(method = "getFloorLevel(Lnet/minecraft/core/BlockPos;)D", at = @At("RETURN"))
    private double projectnublar$floorOnVehicle(
            double floor, @Local(argsOnly = true) BlockPos pos) {
        double top =
                projectnublar$vehicles.floorAt(
                        projectnublar$middle(pos.getX()),
                        pos.getY(),
                        projectnublar$middle(pos.getZ()));
        return Double.isNaN(top) ? floor : Math.max(floor, top);
    }

    /** Where vanilla puts the middle of the body at a node, on one axis. */
    @Unique
    private double projectnublar$middle(int node) {
        return node + entityWidth * 0.5;
    }
}
