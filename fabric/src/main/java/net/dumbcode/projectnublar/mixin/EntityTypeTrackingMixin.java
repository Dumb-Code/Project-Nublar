package net.dumbcode.projectnublar.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.dumbcode.projectnublar.data.SpeciesTracking;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Gives each dinosaur the tracking range of its species file ({@link SpeciesTracking}). A mixin,
 * because an entity type takes one fixed range when it is built, before any data pack loads.
 */
@Mixin(EntityType.class)
abstract class EntityTypeTrackingMixin {
    @ModifyReturnValue(method = "clientTrackingRange", at = @At("RETURN"))
    private int projectnublar$speciesTrackingRange(int builtInChunks) {
        return SpeciesTracking.rangeChunks((EntityType<?>) (Object) this, builtInChunks);
    }
}
