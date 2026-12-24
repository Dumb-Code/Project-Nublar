package net.dumbcode.projectnublar.api.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.codecs.PrimitiveCodec;

/**
 * The checked whole-number codec for species, weight classes, fossil sets and gene data. A separate
 * holder lets each file codec initialise without loading the other ones.
 *
 * <p>Immutable, so a reload worker thread may use it.
 */
public final class WholeNumber {
    /**
     * An {@code int}; a number with a fraction, or one outside the {@code int} range, is an error
     * that names it ({@code Codec.INT} would cut 45.5 to 45).
     */
    public static final Codec<Integer> CODEC =
            new PrimitiveCodec<>() {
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
