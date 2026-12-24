package net.dumbcode.projectnublar;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import net.dumbcode.projectnublar.gametest.FeatureConditionGameTests.ConditionProbe;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.fabricmc.fabric.impl.resource.conditions.ResourceConditionsImpl;

/** Uses Fabric's condition codec and file check for the server GameTests. */
final class FabricConditionProbe implements ConditionProbe {
    @Override
    public Optional<String> errorOf(JsonObject recipeFile) {
        var conditions = recipeFile.get(ResourceConditions.CONDITIONS_KEY);
        if (conditions == null) {
            return Optional.empty();
        }
        return ResourceCondition.CONDITION_CODEC
                .parse(JsonOps.INSTANCE, conditions)
                .error()
                .map(error -> error.message());
    }

    @Override
    public boolean loads(JsonObject recipeFile) {
        return ResourceConditionsImpl.applyResourceConditions(
                recipeFile, "recipe", Constants.modLoc("gametest/feature_condition"), null);
    }
}
