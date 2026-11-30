package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.PrimitiveCodec;

/**
 * The codec of every whole-number key of a species file, {@link SpeciesData} and
 * {@link SleepWindow}. A holder class of its own: a block record of {@code SpeciesData} reads it
 * in its static initialiser, and a field of {@code SpeciesData} itself would start the root
 * codec's initialiser there, before that block's codec exists.
 *
 * <p>Immutable, so a reload worker thread may use it.
 */
final class WholeNumber {
    /**
     * An {@code int}; a number with a fraction, or one outside the {@code int} range, is an error
     * that names it ({@code Codec.INT} would cut 45.5 to 45).
     */
    static final Codec<Integer> CODEC = new PrimitiveCodec<>() {
        @Override
        public <T> DataResult<Integer> read(DynamicOps<T> ops, T input) {
            return ops.getNumberValue(input).flatMap(WholeNumber::toInt);
        }

        @Override
        public <T> T write(DynamicOps<T> ops, Integer value) {
            return ops.createInt(value);
        }

        @Override
        public String toString() {
            return "whole number";
        }
    };

    private WholeNumber() {
        throw new AssertionError("No instances");
    }

    private static DataResult<Integer> toInt(Number number) {
        double value = number.doubleValue();
        if (value != Math.rint(value)) {
            return DataResult.error(() -> "Not a whole number: " + number);
        }
        if (value < Integer.MIN_VALUE || value > Integer.MAX_VALUE) {
            return DataResult.error(() -> "Not a whole number in the int range: " + number);
        }
        return DataResult.success((int) value);
    }
}
