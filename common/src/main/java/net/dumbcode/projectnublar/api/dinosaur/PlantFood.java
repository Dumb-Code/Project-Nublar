package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.InclusiveRange;
import net.minecraft.world.level.block.Block;

/**
 * One kind of block that an animal eats where it stands in the world: one entry of {@code
 * food_blocks} in a diet file. An animal looks for the first entry of its diet first.
 *
 * @param blocks {@code tag}: the blocks
 * @param points {@code points}: the hunger points that one bite gives
 * @param reachBlocks {@code reach_blocks}: how high above its feet an adult reaches such a block,
 *     the lowest and the highest; a young animal reaches the share of its growth
 * @param afterEmptyScans {@code after_empty_scans}: the animal also looks for these blocks after so
 *     many searches since the last bite of its first choice gave it nothing: they found none, or
 *     one that it could not get to, and such a walk counts as the searches for which it had the
 *     time, but as three at most; 0 for the first choice
 */
public record PlantFood(
        TagKey<Block> blocks,
        float points,
        InclusiveRange<Double> reachBlocks,
        int afterEmptyScans) {
    /** One entry of {@code food_blocks}. */
    public static final Codec<PlantFood> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    TagKey.codec(Registries.BLOCK)
                                            .fieldOf("tag")
                                            .forGetter(PlantFood::blocks),
                                    ExtraCodecs.POSITIVE_FLOAT
                                            .fieldOf("points")
                                            .forGetter(PlantFood::points),
                                    InclusiveRange.codec(Codec.DOUBLE)
                                            .fieldOf("reach_blocks")
                                            .forGetter(PlantFood::reachBlocks),
                                    ExtraCodecs.NON_NEGATIVE_INT
                                            .optionalFieldOf("after_empty_scans", 0)
                                            .forGetter(PlantFood::afterEmptyScans))
                            .apply(instance, PlantFood::new));
}
