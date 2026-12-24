package net.dumbcode.projectnublar.condition;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.config.NublarFeatures;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * The NeoForge load condition {@code projectnublar:feature_enabled}: a recipe, loot table or
 * advancement with it loads only while its feature switch is on
 * ({@link NublarFeatures#isEnabled(String)}). An unknown name gives a decode error.
 *
 * <pre>{@code
 * "neoforge:conditions": [{"type": "projectnublar:feature_enabled", "feature": "breeding"}]
 * }</pre>
 *
 * <p>A file that must load on both loaders also carries the Fabric key
 * {@code fabric:load_conditions}; each loader ignores the other loader's key.
 *
 * @param feature the switch name, not empty
 */
public record FeatureEnabledCondition(String feature) implements ICondition {

    /** Checks that {@code feature} names a known switch. */
    public static final MapCodec<FeatureEnabledCondition> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(ExtraCodecs.NON_EMPTY_STRING
                            .validate(NublarFeatures::checkName)
                            .fieldOf("feature")
                            .forGetter(FeatureEnabledCondition::feature))
                    .apply(instance, FeatureEnabledCondition::new));

    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITION_CODECS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, Constants.MODID);

    static {
        CONDITION_CODECS.register(NublarFeatures.LOAD_CONDITION_PATH, () -> CODEC);
    }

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

    /**
     * Adds the condition type to NeoForge's condition codec registry.
     *
     * @param modBus this mod's event bus
     */
    public static void register(IEventBus modBus) {
        CONDITION_CODECS.register(modBus);
    }

    @Override
    public boolean test(IContext context) {
        return NublarFeatures.isEnabled(this.feature);
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
