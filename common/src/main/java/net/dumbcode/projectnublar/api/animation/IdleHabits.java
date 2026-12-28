package net.dumbcode.projectnublar.api.animation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.api.util.BoundedText;
import net.dumbcode.projectnublar.api.util.WholeNumber;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.InclusiveRange;

/**
 * How a species spends its time while it stands, the {@code behaviour.idle} object of its file: it
 * is calm for some seconds, does one act, such as a sniff or a look round, and is calm again. The
 * clients pick the acts, so the server sends it to them. Immutable.
 *
 * @param calmTicks {@code calm_ticks}: the least and the most ticks in which the animal is calm
 *     before an act
 * @param actWeights {@code acts}: how often an act comes against the others, by the name of its
 *     clip. An act with no entry has the weight 1, and one with the weight 0 never comes. The
 *     constructor leaves out each entry of 1, which says nothing
 */
public record IdleHabits(InclusiveRange<Integer> calmTicks, Map<String, Integer> actWeights) {
    /**
     * The most calm ticks. With it three acts of 9 seconds each still fit into two minutes: a
     * visitor should see at least three in that time.
     */
    public static final int MAX_CALM_TICKS = 600;

    /** The most acts with a weight that is not 1. */
    public static final int MAX_ACTS = 24;

    /** The most UTF-8 bytes of the name of an act. */
    public static final int MAX_ACT_BYTES = 32;

    /** The largest weight. */
    public static final int MAX_WEIGHT = 100;

    private static final int DEFAULT_WEIGHT = 1;

    /** The habits of a species whose file names none: the calm time of a large animal (guess). */
    public static final IdleHabits DEFAULT =
            new IdleHabits(new InclusiveRange<>(240, 440), Map.of());

    /** The keys of the object. */
    public static final MapCodec<IdleHabits> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    InclusiveRange.codec(WholeNumber.CODEC)
                                            .fieldOf("calm_ticks")
                                            .forGetter(IdleHabits::calmTicks),
                                    Codec.unboundedMap(Codec.STRING, WholeNumber.CODEC)
                                            .optionalFieldOf("acts", Map.of())
                                            .forGetter(IdleHabits::actWeights))
                            .apply(instance, IdleHabits::new));

    /** The species file form. */
    public static final Codec<IdleHabits> CODEC = MAP_CODEC.codec();

    /**
     * The two calm numbers and the weights that are not 1. The decode refuses more than {@link
     * #MAX_ACTS} of them and a name over {@link #MAX_ACT_BYTES} before it reads them. It does not
     * check the numbers.
     */
    public static final StreamCodec<ByteBuf, IdleHabits> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    habits -> habits.calmTicks.minInclusive(),
                    ByteBufCodecs.VAR_INT,
                    habits -> habits.calmTicks.maxInclusive(),
                    ByteBufCodecs.map(
                            HashMap::new,
                            BoundedText.utf8(MAX_ACT_BYTES),
                            ByteBufCodecs.VAR_INT,
                            MAX_ACTS),
                    habits -> new HashMap<>(habits.actWeights),
                    IdleHabits::decoded);

    /** Checks the calm time and copies the weights that are not 1. */
    public IdleHabits {
        Objects.requireNonNull(calmTicks, "calmTicks");
        actWeights =
                actWeights.entrySet().stream()
                        .filter(entry -> entry.getValue() != DEFAULT_WEIGHT)
                        .collect(
                                Collectors.toUnmodifiableMap(
                                        Map.Entry::getKey, Map.Entry::getValue));
    }

    /** Returns how often an act comes against the others: 0 for never. */
    public int weightOf(String act) {
        return this.actWeights.getOrDefault(act, DEFAULT_WEIGHT);
    }

    private static IdleHabits decoded(int least, int most, Map<String, Integer> weights) {
        if (least > most) {
            throw new DecoderException("Bad calm ticks: " + least + " to " + most);
        }
        return new IdleHabits(new InclusiveRange<>(least, most), weights);
    }
}
