package net.dumbcode.projectnublar.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.dumbcode.projectnublar.api.fossil.FossilBase;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleTest;

/**
 * A fossil vein's host and shape.
 *
 * @param target rule for replacing the existing stone
 * @param base host stone of the placed fossil
 * @param size number of steps in the vein
 * @param discardChanceOnAirExposure probability of rejecting an exposed block
 */
public record FossilConfiguration(RuleTest target, FossilBase base, int size,
                                 float discardChanceOnAirExposure) implements FeatureConfiguration {
    public static final Codec<FossilConfiguration> CODEC = RecordCodecBuilder.create(i -> i.group(
            RuleTest.CODEC.fieldOf("target").forGetter(FossilConfiguration::target),
            StringRepresentable.fromEnum(FossilBase::values).fieldOf("base")
                    .forGetter(FossilConfiguration::base),
            Codec.intRange(0, 64).fieldOf("size").forGetter(FossilConfiguration::size),
            Codec.floatRange(0.0F, 1.0F).fieldOf("discard_chance_on_air_exposure")
                    .forGetter(FossilConfiguration::discardChanceOnAirExposure)
    ).apply(i, FossilConfiguration::new));
}
