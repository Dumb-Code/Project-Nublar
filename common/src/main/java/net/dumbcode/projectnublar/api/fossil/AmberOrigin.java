package net.dumbcode.projectnublar.api.fossil;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Objects;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

/**
 * The provenance of mined amber.
 *
 * @param depthBand geological period of the deposit
 * @param biomeGroup fossil biome group of the deposit
 */
public record AmberOrigin(DepthBand depthBand, BiomeGroup biomeGroup) {
    public static final Codec<AmberOrigin> CODEC = RecordCodecBuilder.create(instance ->
            instance.group(
                    StringRepresentable.fromEnum(DepthBand::values)
                            .fieldOf("depth_band").forGetter(AmberOrigin::depthBand),
                    StringRepresentable.fromEnum(BiomeGroup::values)
                            .fieldOf("biome_group").forGetter(AmberOrigin::biomeGroup)
            ).apply(instance, AmberOrigin::new));
    public static final StreamCodec<ByteBuf, AmberOrigin> STREAM_CODEC =
            ByteBufCodecs.fromCodec(CODEC);

    /** Creates an origin from both properties of the mined ore. */
    public AmberOrigin {
        Objects.requireNonNull(depthBand, "depthBand");
        Objects.requireNonNull(biomeGroup, "biomeGroup");
    }
}
