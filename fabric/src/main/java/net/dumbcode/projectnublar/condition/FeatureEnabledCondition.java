package net.dumbcode.projectnublar.condition;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarFeatures;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.resources.RegistryOps;
import net.minecraft.util.ExtraCodecs;
import org.jspecify.annotations.Nullable;

/**
 * The Fabric load condition {@code projectnublar:feature_enabled}: a recipe, loot table or
 * advancement with it loads only while its feature switch is on
 * ({@link NublarFeatures#isEnabled(String)}). An unknown name gives a decode error.
 * Fabric still loads a recipe whose condition does not decode.
 *
 * <pre>{@code
 * "fabric:load_conditions": [{"condition": "projectnublar:feature_enabled", "feature": "breeding"}]
 * }</pre>
 *
 * <p>A file that must load on both loaders also carries the NeoForge key
 * {@code neoforge:conditions}; each loader ignores the other loader's key.
 *
 * @param feature the switch name, not empty
 */
public record FeatureEnabledCondition(String feature) implements ResourceCondition {

    /** Checks that {@code feature} names a known switch. */
    public static final MapCodec<FeatureEnabledCondition> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(ExtraCodecs.NON_EMPTY_STRING
                            .validate(NublarFeatures::checkName)
                            .fieldOf("feature")
                            .forGetter(FeatureEnabledCondition::feature))
                    .apply(instance, FeatureEnabledCondition::new));

    /** The condition type, {@code projectnublar:feature_enabled}. */
    public static final ResourceConditionType<FeatureEnabledCondition> TYPE = ResourceConditionType
            .create(Constants.modLoc(NublarFeatures.LOAD_CONDITION_PATH), CODEC);

    /**
     * Creates the condition.
     *
     * @throws NullPointerException     if {@code feature} is {@code null}
     * @throws IllegalArgumentException if {@code feature} is empty
     */
    public FeatureEnabledCondition {
        Objects.requireNonNull(feature, "feature");
        if (feature.isEmpty()) {
            throw new IllegalArgumentException("feature is empty");
        }
    }

    /** Adds {@link #TYPE} to Fabric API's resource condition types; call it once, at start-up. */
    public static void register() {
        ResourceConditions.register(TYPE);
    }

    @Override
    public ResourceConditionType<?> getType() {
        return TYPE;
    }

    @Override
    public boolean test(RegistryOps.@Nullable RegistryInfoLookup registryInfo) {
        return NublarFeatures.isEnabled(this.feature);
    }
}
