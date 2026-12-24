package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.dumbcode.projectnublar.api.util.WholeNumber;

/**
 * One weight class of the {@link WeightClassSheet}: the body values that species of about one size
 * share (D758). A species file names its class and may override single values.
 *
 * <p>Immutable. The codec needs all four keys and holds each value inside its range: a missing key
 * or a value outside its range is a decode error that names the key.
 *
 * @param adultMassKg {@code adult_mass_kg}: the mass of an adult in kilograms, 0.1 to 200,000
 * @param accelerationTicks {@code acceleration_ticks}: the ticks that an adult takes from rest to
 *     full speed, 1 to 200
 * @param wadeShare {@code wade_share}: the water depth above which the animal swims, as a share of
 *     its height, 0.2 to 1.0
 * @param waterline {@code waterline}: the share of its height that is under water while it floats,
 *     0.2 to 0.9
 */
public record WeightClass(
        double adultMassKg, int accelerationTicks, double wadeShare, double waterline) {
    static final double MIN_ADULT_MASS_KG = 0.1;
    static final double MAX_ADULT_MASS_KG = 200_000;
    static final int MIN_ACCELERATION_TICKS = 1;
    static final int MAX_ACCELERATION_TICKS = 200;
    static final double MIN_WADE_SHARE = 0.2;
    static final double MAX_WADE_SHARE = 1.0;
    static final double MIN_WATERLINE = 0.2;
    static final double MAX_WATERLINE = 0.9;

    private static final Codec<Double> ADULT_MASS_KG =
            Codec.doubleRange(MIN_ADULT_MASS_KG, MAX_ADULT_MASS_KG);
    private static final Codec<Integer> ACCELERATION_TICKS =
            WholeNumber.CODEC.validate(
                    Codec.checkRange(MIN_ACCELERATION_TICKS, MAX_ACCELERATION_TICKS));
    private static final Codec<Double> WADE_SHARE =
            Codec.doubleRange(MIN_WADE_SHARE, MAX_WADE_SHARE);
    private static final Codec<Double> WATERLINE = Codec.doubleRange(MIN_WATERLINE, MAX_WATERLINE);

    /** The keys of one class in the weight class file. */
    static final MapCodec<WeightClass> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    field("adult_mass_kg", ADULT_MASS_KG)
                                            .forGetter(WeightClass::adultMassKg),
                                    field("acceleration_ticks", ACCELERATION_TICKS)
                                            .forGetter(WeightClass::accelerationTicks),
                                    field("wade_share", WADE_SHARE)
                                            .forGetter(WeightClass::wadeShare),
                                    field("waterline", WATERLINE).forGetter(WeightClass::waterline))
                            .apply(instance, WeightClass::new));

    /** One class as a JSON object. */
    static final Codec<WeightClass> CODEC = MAP_CODEC.codec();

    /** The required key {@code key}, with the key before each error of its value. */
    private static <A> MapCodec<A> field(String key, Codec<A> codec) {
        Decoder<A> decoder =
                new Decoder<>() {
                    @Override
                    public <T> DataResult<Pair<A, T>> decode(DynamicOps<T> ops, T input) {
                        return codec.decode(ops, input).mapError(message -> key + ": " + message);
                    }
                };
        return Codec.of(codec, decoder, key).fieldOf(key);
    }
}
