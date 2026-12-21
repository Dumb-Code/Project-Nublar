package net.dumbcode.projectnublar.particle;

import static net.minecraft.core.particles.ScalableParticleOptionsBase.MAX_SCALE;
import static net.minecraft.core.particles.ScalableParticleOptionsBase.MIN_SCALE;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/**
 * Immutable colour and size of a single dust puff.
 *
 * @param argb packed tint with the starting opacity in the high byte
 * @param scale multiplier of the sprite size, from 0.01 to 4 inclusive
 */
public record DustPuffOptions(int argb, float scale) implements ParticleOptions {
    /** The command form accepts either a packed colour or an RGBA list. */
    public static final MapCodec<DustPuffOptions> CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    ExtraCodecs.ARGB_COLOR_CODEC
                                            .fieldOf("color")
                                            .forGetter(DustPuffOptions::argb),
                                    ExtraCodecs.floatRange(MIN_SCALE, MAX_SCALE)
                                            .fieldOf("scale")
                                            .forGetter(DustPuffOptions::scale))
                            .apply(instance, DustPuffOptions::new));

    /** The packed ARGB integer followed by the scale as a float. */
    public static final StreamCodec<ByteBuf, DustPuffOptions> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.INT,
                    DustPuffOptions::argb,
                    ByteBufCodecs.FLOAT,
                    DustPuffOptions::scale,
                    DustPuffOptions::new);

    /**
     * The instance registered by {@code ParticleInit.DUST_PUFF}. Keeping it here lets the registry
     * depend on the options without a dependency back to the registry package.
     */
    public static final ParticleType<DustPuffOptions> TYPE =
            new ParticleType<>(false) {
                @Override
                public MapCodec<DustPuffOptions> codec() {
                    return CODEC;
                }

                @Override
                public StreamCodec<ByteBuf, DustPuffOptions> streamCodec() {
                    return STREAM_CODEC;
                }
            };

    /**
     * Checks the scale for direct callers and packets as well as commands.
     *
     * @throws IllegalArgumentException if the scale is outside the range or is not finite
     */
    public DustPuffOptions {
        if (!(scale >= MIN_SCALE && scale <= MAX_SCALE)) {
            throw new IllegalArgumentException("Invalid dust puff scale " + scale);
        }
    }

    @Override
    public ParticleType<DustPuffOptions> getType() {
        return TYPE;
    }
}
