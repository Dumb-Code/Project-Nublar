package net.dumbcode.projectnublar.api.fossil;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;

/**
 * The provenance of mined amber.
 *
 * @param depthBand geological period of the deposit
 * @param biomeGroup fossil biome group of the deposit
 * @param biome the biome of the deposit, only for one that favours a pigment condition ({@link
 *     PigmentBiomes#stored}); empty for all other amber and for amber of an older save
 */
public record AmberOrigin(
        DepthBand depthBand, BiomeGroup biomeGroup, Optional<Identifier> biome) {
    public static final Codec<AmberOrigin> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    StringRepresentable.fromEnum(DepthBand::values)
                            .fieldOf("depth_band").forGetter(AmberOrigin::depthBand),
                    StringRepresentable.fromEnum(BiomeGroup::values)
                            .fieldOf("biome_group").forGetter(AmberOrigin::biomeGroup),
                    Identifier.CODEC.optionalFieldOf("biome").forGetter(AmberOrigin::biome)
            ).apply(instance, AmberOrigin::new));
    public static final StreamCodec<ByteBuf, AmberOrigin> STREAM_CODEC =
            ByteBufCodecs.fromCodec(CODEC);

    /** Checks that no part is null. */
    public AmberOrigin {
        Objects.requireNonNull(depthBand, "depthBand");
        Objects.requireNonNull(biomeGroup, "biomeGroup");
        Objects.requireNonNull(biome, "biome");
    }

    /** Creates an origin from both properties of the mined ore, with no biome. */
    public AmberOrigin(DepthBand depthBand, BiomeGroup biomeGroup) {
        this(depthBand, biomeGroup, Optional.empty());
    }
}
