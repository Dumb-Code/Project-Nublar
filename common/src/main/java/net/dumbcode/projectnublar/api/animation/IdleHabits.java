package net.dumbcode.projectnublar.api.animation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.api.util.BoundedText;
import net.dumbcode.projectnublar.api.util.WholeNumber;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.InclusiveRange;
import org.jetbrains.annotations.Nullable;

/**
 * How a species spends its time while nothing is due, the {@code behaviour.idle} object of its
 * file: how it strolls and stands, when it looks at somebody, and the chance of each small act. The
 * server alone holds these values. Only {@code calm_ticks} and {@code acts} go to the clients,
 * which still pick the acts that play. Immutable.
 *
 * @param calmTicks {@code calm_ticks}: the least and the most ticks in which the animal is calm
 *     before an act
 * @param actWeights {@code acts}: how often an act comes against the others, by the name of its
 *     clip. An act with no entry has the weight 1, and one with the weight 0 never comes. The
 *     constructor leaves out each entry of 1, which says nothing
 * @param strolls {@code strolls}: the kinds of walk and stand that the species mixes
 * @param looks {@code looks}: when it looks at somebody, and how often it checks for danger
 * @param actChances {@code act_chances}: the chance of a small act when it has its reason, by
 *     {@link Act#key()}
 * @param relaxedAfterTicks {@code relaxed_after_ticks}: the least and the most ticks that it stands
 *     with nobody near and no need before one relaxed act
 * @param usedToTicks {@code used_to_ticks}: how long somebody stays around until the animal is used
 *     to them
 * @param shallows {@code shallows}: how much it likes to stand in shallow water, 0 for not at all
 */
public record IdleHabits(
        InclusiveRange<Integer> calmTicks,
        Map<String, Integer> actWeights,
        List<Stroll> strolls,
        Looks looks,
        Map<String, Double> actChances,
        InclusiveRange<Integer> relaxedAfterTicks,
        int usedToTicks,
        double shallows) {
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

    /**
     * The habits of a species whose file names none: the calm time of a large animal (guess), one
     * kind of stroll, no small act and no wish for shallow water.
     */
    public static final IdleHabits DEFAULT =
            new IdleHabits(
                    new InclusiveRange<>(240, 440),
                    Map.of(),
                    List.of(
                            new Stroll(
                                    "stroll",
                                    new InclusiveRange<>(100, 200),
                                    null,
                                    new InclusiveRange<>(200, 600),
                                    Stroll.DEFAULT_WEIGHT)),
                    new Looks(0.5, 16, 400, 600, 1_200),
                    Map.of(),
                    new InclusiveRange<>(400, 600),
                    2_400,
                    0);

    /** The keys of the object. */
    public static final MapCodec<IdleHabits> MAP_CODEC =
            RecordCodecBuilder.mapCodec(instance ->
                    instance.group(
                                    InclusiveRange.codec(WholeNumber.CODEC)
                                            .fieldOf("calm_ticks")
                                            .forGetter(IdleHabits::calmTicks),
                                    Codec.unboundedMap(Codec.STRING, WholeNumber.CODEC)
                                            .optionalFieldOf("acts", Map.of())
                                            .forGetter(IdleHabits::actWeights),
                                    Stroll.CODEC
                                            .listOf()
                                            .optionalFieldOf("strolls", DEFAULT.strolls)
                                            .forGetter(IdleHabits::strolls),
                                    Looks.CODEC
                                            .optionalFieldOf("looks", DEFAULT.looks)
                                            .forGetter(IdleHabits::looks),
                                    Codec.unboundedMap(Codec.STRING, Codec.DOUBLE)
                                            .optionalFieldOf("act_chances", DEFAULT.actChances)
                                            .forGetter(IdleHabits::actChances),
                                    Stroll.Bounds.CODEC
                                            .comapFlatMap(
                                                    IdleHabits::relaxedRange, Stroll.Bounds::of)
                                            .optionalFieldOf(
                                                    "relaxed_after_ticks",
                                                    DEFAULT.relaxedAfterTicks)
                                            .forGetter(IdleHabits::relaxedAfterTicks),
                                    WholeNumber.CODEC
                                            .optionalFieldOf("used_to_ticks", DEFAULT.usedToTicks)
                                            .forGetter(IdleHabits::usedToTicks),
                                    Codec.DOUBLE
                                            .optionalFieldOf("shallows", DEFAULT.shallows)
                                            .forGetter(IdleHabits::shallows))
                            .apply(instance, IdleHabits::new));

    /** The species file form. */
    public static final Codec<IdleHabits> CODEC = MAP_CODEC.codec();

    /**
     * The two calm numbers and the weights that are not 1, and nothing else: what is read back has
     * the other values of {@link #DEFAULT}. The decode refuses more than {@link #MAX_ACTS} of them
     * and a name over {@link #MAX_ACT_BYTES} before it reads them. It does not check the numbers.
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

    /** Checks each part, and copies the lists, the chances and the weights that are not 1. */
    public IdleHabits {
        Objects.requireNonNull(calmTicks, "calmTicks");
        actWeights =
                actWeights.entrySet().stream()
                        .filter(entry -> entry.getValue() != DEFAULT_WEIGHT)
                        .collect(
                                Collectors.toUnmodifiableMap(
                                        Map.Entry::getKey, Map.Entry::getValue));
        strolls = List.copyOf(strolls);
        Objects.requireNonNull(looks, "looks");
        actChances = Map.copyOf(actChances);
        Objects.requireNonNull(relaxedAfterTicks, "relaxedAfterTicks");
    }

    /** Habits with the calm time and the weights of a client, and the rest of {@link #DEFAULT}. */
    public IdleHabits(InclusiveRange<Integer> calmTicks, Map<String, Integer> actWeights) {
        this(
                calmTicks,
                actWeights,
                DEFAULT.strolls,
                DEFAULT.looks,
                DEFAULT.actChances,
                DEFAULT.relaxedAfterTicks,
                DEFAULT.usedToTicks,
                DEFAULT.shallows);
    }

    /** Returns how often an act comes against the others: 0 for never. */
    public int weightOf(String act) {
        return this.actWeights.getOrDefault(act, DEFAULT_WEIGHT);
    }

    /**
     * Returns the chance of a small act when it has its reason: 0 for an act that the file does not
     * name, and for a look to one side, whose chance is {@link Looks#chance()}.
     */
    public double chanceOf(Act act) {
        if (act.key().isEmpty()) {
            return 0;
        }
        Double chance = this.actChances.get(act.key());
        return chance == null ? 0 : chance;
    }

    /** Names the key in the error, as a stroll does: the codec of the range names none. */
    private static DataResult<InclusiveRange<Integer>> relaxedRange(Stroll.Bounds bounds) {
        if (bounds.isBackwards()) {
            return DataResult.error(() ->
                    "idle.relaxed_after_ticks: %d to %d: the least is above the most"
                            .formatted(bounds.least, bounds.most));
        }
        return DataResult.success(bounds.toRange());
    }

    private static IdleHabits decoded(int least, int most, Map<String, Integer> weights) {
        if (least > most) {
            throw new DecoderException("Bad calm ticks: " + least + " to " + most);
        }
        return new IdleHabits(new InclusiveRange<>(least, most), weights);
    }

    /**
     * One kind of walk and the stand after it, an entry of {@code behaviour.idle.strolls}. A walk
     * goes by its time or by its way: a file that gives both or none does not load.
     *
     * @param name {@code name}: what the kind is called in a message
     * @param walkTicks {@code walk_ticks}: the least and the most ticks of the walk; null for a
     *     walk by its way
     * @param walkBlocks {@code walk_blocks}: the least and the most blocks of the walk; null for a
     *     walk by its time
     * @param standTicks {@code stand_ticks}: the least and the most ticks of the stand
     * @param weight {@code weight}: how often the kind comes against the others
     */
    public record Stroll(
            String name,
            @Nullable InclusiveRange<Integer> walkTicks,
            @Nullable InclusiveRange<Integer> walkBlocks,
            InclusiveRange<Integer> standTicks,
            int weight) {
        /** The most kinds of one species. */
        public static final int MAX_KINDS = 8;

        private static final int DEFAULT_WEIGHT = 1;

        /** The keys of an entry. */
        public static final MapCodec<Stroll> MAP_CODEC =
                Written.MAP_CODEC.flatXmap(
                        Written::toStroll, stroll -> DataResult.success(Written.of(stroll)));

        /** The species file form. */
        public static final Codec<Stroll> CODEC = MAP_CODEC.codec();

        /** Checks the parts that each kind has. */
        public Stroll {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(standTicks, "standTicks");
        }

        /** An entry as the file has it, so that an error can name the kind and the key. */
        private record Written(
                String name,
                Optional<Bounds> walkTicks,
                Optional<Bounds> walkBlocks,
                Bounds standTicks,
                int weight) {
            static final MapCodec<Written> MAP_CODEC =
                    RecordCodecBuilder.mapCodec(instance ->
                            instance.group(
                                            Codec.STRING.fieldOf("name").forGetter(Written::name),
                                            Bounds.CODEC
                                                    .optionalFieldOf("walk_ticks")
                                                    .forGetter(Written::walkTicks),
                                            Bounds.CODEC
                                                    .optionalFieldOf("walk_blocks")
                                                    .forGetter(Written::walkBlocks),
                                            Bounds.CODEC
                                                    .fieldOf("stand_ticks")
                                                    .forGetter(Written::standTicks),
                                            WholeNumber.CODEC
                                                    .optionalFieldOf("weight", DEFAULT_WEIGHT)
                                                    .forGetter(Written::weight))
                                    .apply(instance, Written::new));

            static Written of(Stroll stroll) {
                return new Written(
                        stroll.name,
                        Optional.ofNullable(stroll.walkTicks).map(Bounds::of),
                        Optional.ofNullable(stroll.walkBlocks).map(Bounds::of),
                        Bounds.of(stroll.standTicks),
                        stroll.weight);
            }

            DataResult<Stroll> toStroll() {
                if (this.walkTicks.isPresent() && this.walkTicks.get().isBackwards()) {
                    return backwards("walk_ticks", this.walkTicks.get());
                }
                if (this.walkBlocks.isPresent() && this.walkBlocks.get().isBackwards()) {
                    return backwards("walk_blocks", this.walkBlocks.get());
                }
                if (this.standTicks.isBackwards()) {
                    return backwards("stand_ticks", this.standTicks);
                }
                return DataResult.success(
                        new Stroll(
                                this.name,
                                this.walkTicks.map(Bounds::toRange).orElse(null),
                                this.walkBlocks.map(Bounds::toRange).orElse(null),
                                this.standTicks.toRange(),
                                this.weight));
            }

            private DataResult<Stroll> backwards(String key, Bounds bounds) {
                return DataResult.error(() ->
                        "idle.strolls: the kind %s has %s %d to %d: the least is above the most"
                                .formatted(this.name, key, bounds.least, bounds.most));
            }
        }

        /** Two numbers of a file, in any order. */
        private record Bounds(int least, int most) {
            /** Takes every form that {@link InclusiveRange#codec(Codec)} takes. */
            static final Codec<Bounds> CODEC =
                    ExtraCodecs.intervalCodec(
                            WholeNumber.CODEC,
                            "min_inclusive",
                            "max_inclusive",
                            (least, most) -> DataResult.success(new Bounds(least, most)),
                            Bounds::least,
                            Bounds::most);

            static Bounds of(InclusiveRange<Integer> range) {
                return new Bounds(range.minInclusive(), range.maxInclusive());
            }

            boolean isBackwards() {
                return this.least > this.most;
            }

            InclusiveRange<Integer> toRange() {
                return new InclusiveRange<>(this.least, this.most);
            }
        }
    }

    /**
     * When an animal looks at somebody, the {@code behaviour.idle.looks} object.
     *
     * @param chance {@code chance}: the chance of a look at somebody who walks by
     * @param rangeBlocks {@code range_blocks}: how near somebody must be for that look
     * @param againAfterTicks {@code again_after_ticks}: how long the same one gets no further look
     * @param checkEveryTicks {@code check_every_ticks}: the middle of the time from one look for
     *     danger to the next one
     * @param ownGroupEveryTicks {@code own_group_every_ticks}: the time between two looks at its
     *     own group
     */
    public record Looks(
            double chance,
            int rangeBlocks,
            int againAfterTicks,
            int checkEveryTicks,
            int ownGroupEveryTicks) {
        /** The keys of the object. */
        public static final MapCodec<Looks> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        Codec.DOUBLE.fieldOf("chance").forGetter(Looks::chance),
                                        WholeNumber.CODEC
                                                .fieldOf("range_blocks")
                                                .forGetter(Looks::rangeBlocks),
                                        WholeNumber.CODEC
                                                .fieldOf("again_after_ticks")
                                                .forGetter(Looks::againAfterTicks),
                                        WholeNumber.CODEC
                                                .fieldOf("check_every_ticks")
                                                .forGetter(Looks::checkEveryTicks),
                                        WholeNumber.CODEC
                                                .fieldOf("own_group_every_ticks")
                                                .forGetter(Looks::ownGroupEveryTicks))
                                .apply(instance, Looks::new));

        /** The species file form. */
        public static final Codec<Looks> CODEC = MAP_CODEC.codec();
    }
}
