package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.api.util.BoundedText;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * How the walk clip and the run clip of a model step over the ground: the {@code movement.gait}
 * object of a species file, and each entry of {@code movement.gait_by_model} for a model of its
 * own. The legs show a mix of both clips at every pace, so both must step alike.
 *
 * <p>All speeds are in blocks per second and all lengths in blocks, for an adult of the species'
 * base height as the game draws it. A reader multiplies them by the size ratio of the animal. A
 * share or a shift of 1 is one whole step cycle. {@link SpeciesValidation} checks the ranges.
 *
 * <p>Immutable.
 *
 * @param feetSettleSeconds {@code feet_settle_seconds}: the time from a stop until the legs go back
 *     to their default pose; empty for an animal whose feet stay as they landed
 * @param walkClipSpeed {@code walk_clip_speed}: the ground speed that the walk clip is made for
 * @param runClipSpeed {@code run_clip_speed}: the ground speed that the run clip is made for
 * @param walkCycleBlocks {@code walk_cycle_blocks}: the way of one step cycle of the walk clip
 * @param runCycleBlocks {@code run_cycle_blocks}: the way of one step cycle of the run clip
 * @param runShift {@code run_shift}: how far behind the common point of the step the run clip is
 *     sampled
 * @param legShifts {@code leg_shifts}: the shift of each leg
 * @param stalkCycleBlocks {@code stalk_cycle_blocks}: the way of one step cycle of the stalk clip,
 *     which a species that ducks shows in its low pose; empty for any other one
 * @param uprightWalk {@code upright_walk}: the walk on two legs of a species that walks on four too
 *     and runs on two. On four legs it shows its walk clip alone, and on two the mix of this walk
 *     and the run. Empty for a species with one walk
 */
public record SpeciesGait(
        Optional<Double> feetSettleSeconds,
        double walkClipSpeed,
        double runClipSpeed,
        double walkCycleBlocks,
        double runCycleBlocks,
        double runShift,
        LegShifts legShifts,
        Optional<Double> stalkCycleBlocks,
        Optional<UprightWalk> uprightWalk) {
    /** The most entries of {@code movement.gait_by_model}: the clients get them all. */
    public static final int MAX_MODELS = 8;

    /** The most UTF-8 bytes of the name of a model in {@code movement.gait_by_model}. */
    public static final int MAX_MODEL_BYTES = SkinModel.MAX_FILES_BYTES;

    /** The keys of the {@code gait} object, for {@link SpeciesData#NESTED_CODECS}. */
    static final MapCodec<SpeciesGait> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    Codec.DOUBLE
                                            .optionalFieldOf("feet_settle_seconds")
                                            .forGetter(SpeciesGait::feetSettleSeconds),
                                    Codec.DOUBLE
                                            .fieldOf("walk_clip_speed")
                                            .forGetter(SpeciesGait::walkClipSpeed),
                                    Codec.DOUBLE
                                            .fieldOf("run_clip_speed")
                                            .forGetter(SpeciesGait::runClipSpeed),
                                    Codec.DOUBLE
                                            .fieldOf("walk_cycle_blocks")
                                            .forGetter(SpeciesGait::walkCycleBlocks),
                                    Codec.DOUBLE
                                            .fieldOf("run_cycle_blocks")
                                            .forGetter(SpeciesGait::runCycleBlocks),
                                    Codec.DOUBLE
                                            .fieldOf("run_shift")
                                            .forGetter(SpeciesGait::runShift),
                                    LegShifts.CODEC
                                            .fieldOf("leg_shifts")
                                            .forGetter(SpeciesGait::legShifts),
                                    Codec.DOUBLE
                                            .optionalFieldOf("stalk_cycle_blocks")
                                            .forGetter(SpeciesGait::stalkCycleBlocks),
                                    UprightWalk.CODEC
                                            .optionalFieldOf("upright_walk")
                                            .forGetter(SpeciesGait::uprightWalk))
                            .apply(instance, SpeciesGait::new));

    /** The {@code gait} object. */
    public static final Codec<SpeciesGait> CODEC = MAP_CODEC.codec();

    /**
     * The settling time, both speeds, both ways per cycle, the shift of the run clip, the {@link
     * LegShifts}, the way per cycle of the stalk clip and the {@link UprightWalk}: doubles, so that
     * a client steps exactly as the server counts. It does not check the numbers.
     */
    static final StreamCodec<ByteBuf, SpeciesGait> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.optional(ByteBufCodecs.DOUBLE),
                    SpeciesGait::feetSettleSeconds,
                    ByteBufCodecs.DOUBLE,
                    SpeciesGait::walkClipSpeed,
                    ByteBufCodecs.DOUBLE,
                    SpeciesGait::runClipSpeed,
                    ByteBufCodecs.DOUBLE,
                    SpeciesGait::walkCycleBlocks,
                    ByteBufCodecs.DOUBLE,
                    SpeciesGait::runCycleBlocks,
                    ByteBufCodecs.DOUBLE,
                    SpeciesGait::runShift,
                    LegShifts.STREAM_CODEC,
                    SpeciesGait::legShifts,
                    ByteBufCodecs.optional(ByteBufCodecs.DOUBLE),
                    SpeciesGait::stalkCycleBlocks,
                    ByteBufCodecs.optional(UprightWalk.STREAM_CODEC),
                    SpeciesGait::uprightWalk,
                    SpeciesGait::new);

    /**
     * The gaits of {@code movement.gait_by_model}. More than {@link #MAX_MODELS} of them and a name
     * over {@link #MAX_MODEL_BYTES} fail the decode before they are read.
     */
    static final StreamCodec<ByteBuf, Map<String, SpeciesGait>> BY_MODEL_STREAM_CODEC =
            ByteBufCodecs.map(
                    HashMap::new, BoundedText.utf8(MAX_MODEL_BYTES), STREAM_CODEC, MAX_MODELS);

    /** Checks every reference component. */
    public SpeciesGait {
        Objects.requireNonNull(feetSettleSeconds, "feetSettleSeconds");
        Objects.requireNonNull(legShifts, "legShifts");
        Objects.requireNonNull(stalkCycleBlocks, "stalkCycleBlocks");
        Objects.requireNonNull(uprightWalk, "uprightWalk");
    }

    /**
     * The walk clip on two legs, as {@code walk_clip_speed} and {@code walk_cycle_blocks} are those
     * of the walk on four.
     *
     * @param clipSpeed {@code clip_speed}: the ground speed that the clip is made for
     * @param cycleBlocks {@code cycle_blocks}: the way of one step cycle of the clip
     */
    public record UprightWalk(double clipSpeed, double cycleBlocks) {
        /** The keys of the {@code upright_walk} object, for {@link SpeciesData#NESTED_CODECS}. */
        static final MapCodec<UprightWalk> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        Codec.DOUBLE
                                                .fieldOf("clip_speed")
                                                .forGetter(UprightWalk::clipSpeed),
                                        Codec.DOUBLE
                                                .fieldOf("cycle_blocks")
                                                .forGetter(UprightWalk::cycleBlocks))
                                .apply(instance, UprightWalk::new));

        private static final Codec<UprightWalk> CODEC = MAP_CODEC.codec();

        private static final StreamCodec<ByteBuf, UprightWalk> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.DOUBLE,
                        UprightWalk::clipSpeed,
                        ByteBufCodecs.DOUBLE,
                        UprightWalk::cycleBlocks,
                        UprightWalk::new);
    }

    /**
     * The shift of each leg, by its name, so that no order can be read wrong. The walk clip of the
     * leg is sampled ahead of the common point of the step by the shift times the share of the run
     * clip, and the run clip behind it by the rest of the shift. An animal on two legs names no
     * front leg.
     *
     * @param left {@code left}: the left hind leg
     * @param right {@code right}: the right hind leg
     * @param frontLeft {@code front_left}: the left front leg; empty for an animal on two legs
     * @param frontRight {@code front_right}: the right front leg; empty for an animal on two legs
     */
    public record LegShifts(
            double left, double right, Optional<Double> frontLeft, Optional<Double> frontRight) {
        /** The keys of the {@code leg_shifts} object, for {@link SpeciesData#NESTED_CODECS}. */
        static final MapCodec<LegShifts> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        Codec.DOUBLE.fieldOf("left").forGetter(LegShifts::left),
                                        Codec.DOUBLE.fieldOf("right").forGetter(LegShifts::right),
                                        Codec.DOUBLE
                                                .optionalFieldOf("front_left")
                                                .forGetter(LegShifts::frontLeft),
                                        Codec.DOUBLE
                                                .optionalFieldOf("front_right")
                                                .forGetter(LegShifts::frontRight))
                                .apply(instance, LegShifts::new));

        /** The {@code leg_shifts} object. */
        public static final Codec<LegShifts> CODEC = MAP_CODEC.codec();

        /** Each leg has its own place, so a packet cannot name a fifth one. */
        private static final StreamCodec<ByteBuf, LegShifts> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.DOUBLE,
                        LegShifts::left,
                        ByteBufCodecs.DOUBLE,
                        LegShifts::right,
                        ByteBufCodecs.optional(ByteBufCodecs.DOUBLE),
                        LegShifts::frontLeft,
                        ByteBufCodecs.optional(ByteBufCodecs.DOUBLE),
                        LegShifts::frontRight,
                        LegShifts::new);

        /** Checks both front legs. */
        public LegShifts {
            Objects.requireNonNull(frontLeft, "frontLeft");
            Objects.requireNonNull(frontRight, "frontRight");
        }
    }
}
