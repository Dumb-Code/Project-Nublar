package net.dumbcode.projectnublar;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import net.dumbcode.projectnublar.gametest.FeatureConditionGameTests.ConditionProbe;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import net.neoforged.neoforge.common.conditions.ICondition;

/** Uses NeoForge's conditional file codec for the server GameTests. */
final class NeoForgeConditionProbe implements ConditionProbe {
    private static final Codec<Optional<JsonElement>> FILE =
            ConditionalOps.createConditionalCodec(ExtraCodecs.JSON);

    @Override
    public Optional<String> errorOf(JsonObject recipeFile) {
        var conditions = recipeFile.get(ConditionalOps.DEFAULT_CONDITIONS_KEY);
        if (conditions == null) {
            return Optional.empty();
        }
        return ICondition.LIST_CODEC
                .parse(JsonOps.INSTANCE, conditions)
                .error()
                .map(error -> error.message());
    }

    @Override
    public boolean loads(JsonObject recipeFile) {
        return FILE.parse(JsonOps.INSTANCE, recipeFile)
                .result()
                .orElse(Optional.empty())
                .isPresent();
    }
}
