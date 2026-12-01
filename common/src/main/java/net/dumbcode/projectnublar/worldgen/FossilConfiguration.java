package net.dumbcode.projectnublar.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * A configured fossil vein.
 *
 * @param form the piece distribution and config key
 * @param discardChanceOnAirExposure probability of rejecting an exposed block
 */
public record FossilConfiguration(FossilForm form,
                                 float discardChanceOnAirExposure) implements FeatureConfiguration {
    public static final Codec<FossilConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
            FossilForm.CODEC.fieldOf("form").forGetter(FossilConfiguration::form),
            Codec.floatRange(0.0F, 1.0F).fieldOf("discard_chance_on_air_exposure")
                    .forGetter(FossilConfiguration::discardChanceOnAirExposure)
    ).apply(i, FossilConfiguration::new));
}
