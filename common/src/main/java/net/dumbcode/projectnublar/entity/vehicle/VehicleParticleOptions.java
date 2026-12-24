package net.dumbcode.projectnublar.entity.vehicle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Objects;
import java.util.function.IntFunction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.StringRepresentable;

/**
 * Colour, size and life of one puff of smoke, one spark or one wind line of a vehicle. The way it
 * flies is not here: that is the speed that the particle is added with. A piece of a tyre mark has
 * options of its own, {@link TyreMark}. Immutable.
 *
 * @param type the registered type: smoke, spark or wind line of {@link VehicleInit}
 * @param argb packed tint with the starting opacity in the high byte
 * @param sizeBlocks width of the picture in blocks, above 0 and at most {@link #MAX_SIZE_BLOCKS}
 * @param lifeTicks time until it is gone, from 1 to {@link #MAX_LIFE_TICKS}
 * @param birthShare width of a puff of smoke at its birth as a share of its size, above 0 and at
 *     most 1; below 1 it is born small and grows, as a puff that comes out of an exhaust does
 */
public record VehicleParticleOptions(
        ParticleType<VehicleParticleOptions> type,
        int argb,
        float sizeBlocks,
        int lifeTicks,
        float birthShare)
        implements ParticleOptions {
    /** The largest size in blocks. The largest puff of the plan is about 2.7 blocks. */
    public static final float MAX_SIZE_BLOCKS = 8.0F;

    /** The longest life in ticks. The longest one of the plan is 30 ticks. */
    public static final int MAX_LIFE_TICKS = 200;

    /** The {@link #birthShare} of a particle that is born with its full size. */
    private static final float FULL_SIZE = 1.0F;

    private static final Codec<Float> SIZE_CODEC =
            Codec.FLOAT.validate(size ->
                    isSize(size)
                            ? DataResult.success(size)
                            : DataResult.error(() -> sizeError(size)));

    private static final Codec<Float> SHARE_CODEC =
            Codec.FLOAT.validate(share ->
                    isShare(share)
                            ? DataResult.success(share)
                            : DataResult.error(() -> shareError(share)));

    /**
     * Checks the values for direct callers and packets as well as commands.
     *
     * @throws NullPointerException if the type is null
     * @throws IllegalArgumentException if the size, the life or the share is outside its range
     */
    public VehicleParticleOptions {
        Objects.requireNonNull(type, "type");
        if (!isSize(sizeBlocks)) {
            throw new IllegalArgumentException(sizeError(sizeBlocks));
        }
        if (lifeTicks < 1 || lifeTicks > MAX_LIFE_TICKS) {
            throw new IllegalArgumentException("Invalid vehicle particle life " + lifeTicks);
        }
        if (!isShare(birthShare)) {
            throw new IllegalArgumentException(shareError(birthShare));
        }
    }

    /**
     * Makes the options of a particle that is born with its full size.
     *
     * @param type the registered type
     * @param argb packed tint with the starting opacity in the high byte
     * @param sizeBlocks width of the picture in blocks
     * @param lifeTicks time until it is gone
     * @throws NullPointerException if the type is null
     * @throws IllegalArgumentException if the size or the life is outside its range
     */
    public VehicleParticleOptions(
            ParticleType<VehicleParticleOptions> type, int argb, float sizeBlocks, int lifeTicks) {
        this(type, argb, sizeBlocks, lifeTicks, FULL_SIZE);
    }

    /** Also false for NaN. */
    private static boolean isSize(float size) {
        return size > 0.0F && size <= MAX_SIZE_BLOCKS;
    }

    private static String sizeError(float size) {
        return "Invalid vehicle particle size " + size;
    }

    /** Also false for NaN. */
    private static boolean isShare(float share) {
        return share > 0.0F && share <= FULL_SIZE;
    }

    private static String shareError(float share) {
        return "Invalid share of a vehicle particle at birth " + share;
    }

    @Override
    public ParticleType<VehicleParticleOptions> getType() {
        return type;
    }

    /** Creates a new particle type with these options, ready to register. */
    static ParticleType<VehicleParticleOptions> newType() {
        return new ParticleType<>(false) {
            private final MapCodec<VehicleParticleOptions> codec = codecOf(this);
            private final StreamCodec<ByteBuf, VehicleParticleOptions> streamCodec =
                    streamCodecOf(this);

            @Override
            public MapCodec<VehicleParticleOptions> codec() {
                return codec;
            }

            @Override
            public StreamCodec<ByteBuf, VehicleParticleOptions> streamCodec() {
                return streamCodec;
            }
        };
    }

    /**
     * The command form: {@code {color:[0.5,0.5,0.5,0.8],size:1.5,life:20,birth:0.25}}, red to
     * opacity. With no {@code birth} the particle is born with its full size.
     */
    private static MapCodec<VehicleParticleOptions> codecOf(
            ParticleType<VehicleParticleOptions> type) {
        return RecordCodecBuilder.mapCodec(instance ->
                instance.group(
                                ExtraCodecs.ARGB_COLOR_CODEC
                                        .fieldOf("color")
                                        .forGetter(VehicleParticleOptions::argb),
                                SIZE_CODEC
                                        .fieldOf("size")
                                        .forGetter(VehicleParticleOptions::sizeBlocks),
                                ExtraCodecs.intRange(1, MAX_LIFE_TICKS)
                                        .fieldOf("life")
                                        .forGetter(VehicleParticleOptions::lifeTicks),
                                SHARE_CODEC
                                        .optionalFieldOf("birth", FULL_SIZE)
                                        .forGetter(VehicleParticleOptions::birthShare))
                        .apply(
                                instance,
                                (argb, size, life, birth) ->
                                        new VehicleParticleOptions(type, argb, size, life, birth)));
    }

    private static StreamCodec<ByteBuf, VehicleParticleOptions> streamCodecOf(
            ParticleType<VehicleParticleOptions> type) {
        return StreamCodec.composite(
                ByteBufCodecs.INT,
                VehicleParticleOptions::argb,
                ByteBufCodecs.FLOAT,
                VehicleParticleOptions::sizeBlocks,
                ByteBufCodecs.VAR_INT,
                VehicleParticleOptions::lifeTicks,
                ByteBufCodecs.FLOAT,
                VehicleParticleOptions::birthShare,
                (argb, size, life, birth) ->
                        new VehicleParticleOptions(type, argb, size, life, birth));
    }

    /** The two tyre prints. Each has its own picture; the vehicle's spec has its size in blocks. */
    public enum Tread implements StringRepresentable {
        /** The print of the Jeep's tyres. */
        JEEP(0, "jeep"),
        /** The print of the truck's tyres. */
        TRUCK(1, "truck");

        /** The command form: the name in lower case. */
        public static final Codec<Tread> CODEC = StringRepresentable.fromEnum(Tread::values);

        private static final IntFunction<Tread> BY_ID =
                ByIdMap.continuous(Tread::id, values(), ByIdMap.OutOfBoundsStrategy.ZERO);

        /** The packet form: the id. An unknown id is the Jeep's print. */
        public static final StreamCodec<ByteBuf, Tread> STREAM_CODEC =
                ByteBufCodecs.idMapper(BY_ID, Tread::id);

        private final int id;
        private final String serializedName;

        Tread(int id, String serializedName) {
            this.id = id;
            this.serializedName = serializedName;
        }

        /** Returns the fixed number of this print in packets. */
        public int id() {
            return id;
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }
    }

    /**
     * One square piece of a tyre mark, as wide as the tyre. It lies flat on the ground, and the
     * particle stands at its middle. A tyre mark is a row of these squares: the print of the Jeep
     * is two squares long, so each square shows one half of it, and the print of the truck is one
     * square. Immutable.
     *
     * @param tread which vehicle's tyre made it
     * @param yaw way of the tyre over the ground, in degrees as an entity's yaw
     * @param printStart where the shown part of the print starts along that way, 0 to 1
     * @param printEnd where the shown part ends, above the start and at most 1
     */
    public record TyreMark(Tread tread, float yaw, float printStart, float printEnd)
            implements ParticleOptions {
        private static final Codec<Float> YAW_CODEC =
                Codec.FLOAT.validate(yaw ->
                        Float.isFinite(yaw)
                                ? DataResult.success(yaw)
                                : DataResult.error(() -> yawError(yaw)));

        private static final Codec<InclusiveRange<Float>> PRINT_CODEC =
                InclusiveRange.codec(Codec.FLOAT, 0.0F, 1.0F)
                        .validate(part ->
                                isPart(part.minInclusive(), part.maxInclusive())
                                        ? DataResult.success(part)
                                        : DataResult.error(() ->
                                                partError(
                                                        part.minInclusive(), part.maxInclusive())));

        /** The command form: {@code {tread:"jeep",yaw:90.0,print:[0.0,0.5]}}. */
        public static final MapCodec<TyreMark> CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        Tread.CODEC.fieldOf("tread").forGetter(TyreMark::tread),
                                        YAW_CODEC.fieldOf("yaw").forGetter(TyreMark::yaw),
                                        PRINT_CODEC.fieldOf("print").forGetter(TyreMark::print))
                                .apply(
                                        instance,
                                        (tread, yaw, part) ->
                                                new TyreMark(
                                                        tread,
                                                        yaw,
                                                        part.minInclusive(),
                                                        part.maxInclusive())));

        /** The id of the tread, then the three numbers as floats. */
        public static final StreamCodec<ByteBuf, TyreMark> STREAM_CODEC =
                StreamCodec.composite(
                        Tread.STREAM_CODEC,
                        TyreMark::tread,
                        ByteBufCodecs.FLOAT,
                        TyreMark::yaw,
                        ByteBufCodecs.FLOAT,
                        TyreMark::printStart,
                        ByteBufCodecs.FLOAT,
                        TyreMark::printEnd,
                        TyreMark::new);

        /** The type that {@code VehicleInit.TYRE_MARK} registers. */
        static final ParticleType<TyreMark> TYPE =
                new ParticleType<>(false) {
                    @Override
                    public MapCodec<TyreMark> codec() {
                        return CODEC;
                    }

                    @Override
                    public StreamCodec<ByteBuf, TyreMark> streamCodec() {
                        return STREAM_CODEC;
                    }
                };

        /**
         * Checks the values for direct callers and packets as well as commands.
         *
         * @throws NullPointerException if the tread is null
         * @throws IllegalArgumentException if the yaw is not finite, or if the part is empty or
         *     outside 0 to 1
         */
        public TyreMark {
            Objects.requireNonNull(tread, "tread");
            if (!Float.isFinite(yaw)) {
                throw new IllegalArgumentException(yawError(yaw));
            }
            if (!isPart(printStart, printEnd)) {
                throw new IllegalArgumentException(partError(printStart, printEnd));
            }
        }

        /** Also false for NaN. */
        private static boolean isPart(float start, float end) {
            return start >= 0.0F && start < end && end <= 1.0F;
        }

        private static String yawError(float yaw) {
            return "Invalid tyre mark yaw " + yaw;
        }

        private static String partError(float start, float end) {
            return "Invalid part of a tyre print: " + start + " to " + end;
        }

        private InclusiveRange<Float> print() {
            return new InclusiveRange<>(printStart, printEnd);
        }

        @Override
        public ParticleType<TyreMark> getType() {
            return TYPE;
        }
    }
}
