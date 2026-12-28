package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.api.util.WholeNumber;

/**
 * What the server knows of the size, the movement and the body of the animals of one skin set: the
 * values of the species, each replaced by the one that the set names (D795). Immutable.
 *
 * @param growth the {@code growth} block for the set
 * @param movement the {@code movement} block for the set
 * @param body the body values for the set
 */
public record SkinProfile(
        SpeciesData.Growth growth, SpeciesData.Movement movement, BodyProfile body) {
    /**
     * Checks the components.
     *
     * @throws NullPointerException if a component is null
     */
    public SkinProfile {
        Objects.requireNonNull(growth, "growth");
        Objects.requireNonNull(movement, "movement");
        Objects.requireNonNull(body, "body");
    }

    /**
     * The {@code overrides} object of a {@code look.variants} entry: the values that a skin set has
     * instead of those of its species. Only the keys of the three records can differ; every other
     * value is one per species. {@link SpeciesValidation#overrideBreaks} checks them. Immutable.
     *
     * @param growth {@code growth}: the heights; {@link GrowthValues#NONE} without the key
     * @param movement {@code movement}: the speeds and turn rates; {@link MovementValues#NONE}
     *     without the key
     * @param body {@code body}: the body values; {@link BodyValues#NONE} without the key
     */
    public record Overrides(GrowthValues growth, MovementValues movement, BodyValues body) {
        /** A set that has every value of its species. */
        public static final Overrides NONE =
                new Overrides(GrowthValues.NONE, MovementValues.NONE, BodyValues.NONE);

        /** The keys of the {@code overrides} object, for {@link SpeciesData#NESTED_CODECS}. */
        static final MapCodec<Overrides> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        GrowthValues.MAP_CODEC
                                                .codec()
                                                .optionalFieldOf("growth", GrowthValues.NONE)
                                                .forGetter(Overrides::growth),
                                        MovementValues.MAP_CODEC
                                                .codec()
                                                .optionalFieldOf("movement", MovementValues.NONE)
                                                .forGetter(Overrides::movement),
                                        BodyValues.MAP_CODEC
                                                .codec()
                                                .optionalFieldOf("body", BodyValues.NONE)
                                                .forGetter(Overrides::body))
                                .apply(instance, Overrides::new));

        /** The {@code overrides} object. */
        public static final Codec<Overrides> CODEC = MAP_CODEC.codec();

        /**
         * Checks the components.
         *
         * @throws NullPointerException if a component is null
         */
        public Overrides {
            Objects.requireNonNull(growth, "growth");
            Objects.requireNonNull(movement, "movement");
            Objects.requireNonNull(body, "body");
        }

        /**
         * Returns the values of a species, each replaced by the one that this set names.
         *
         * @param speciesGrowth the {@code growth} block of the species
         * @param speciesMovement the {@code movement} block of the species
         * @param speciesBody the body values of the species
         */
        SkinProfile over(
                SpeciesData.Growth speciesGrowth,
                SpeciesData.Movement speciesMovement,
                BodyProfile speciesBody) {
            return new SkinProfile(
                    growth.over(speciesGrowth),
                    movement.over(speciesMovement),
                    body.over(speciesBody));
        }
    }

    /**
     * The keys of the {@code growth} block that a skin set can have for itself.
     *
     * @param baseHeightBlocks {@code base_height_blocks}: the height of an adult
     * @param heightRangeMin {@code height_range_min}: the lowest height of an adult
     * @param heightRangeMax {@code height_range_max}: the highest height of an adult
     */
    public record GrowthValues(
            Optional<Double> baseHeightBlocks,
            Optional<Double> heightRangeMin,
            Optional<Double> heightRangeMax) {
        /** A set that is as large as its species. */
        public static final GrowthValues NONE =
                new GrowthValues(Optional.empty(), Optional.empty(), Optional.empty());

        /** The keys, for {@link SpeciesData#NESTED_CODECS}. */
        static final MapCodec<GrowthValues> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        Codec.DOUBLE
                                                .optionalFieldOf("base_height_blocks")
                                                .forGetter(GrowthValues::baseHeightBlocks),
                                        Codec.DOUBLE
                                                .optionalFieldOf("height_range_min")
                                                .forGetter(GrowthValues::heightRangeMin),
                                        Codec.DOUBLE
                                                .optionalFieldOf("height_range_max")
                                                .forGetter(GrowthValues::heightRangeMax))
                                .apply(instance, GrowthValues::new));

        /**
         * Checks the components.
         *
         * @throws NullPointerException if a component is null
         */
        public GrowthValues {
            Objects.requireNonNull(baseHeightBlocks, "baseHeightBlocks");
            Objects.requireNonNull(heightRangeMin, "heightRangeMin");
            Objects.requireNonNull(heightRangeMax, "heightRangeMax");
        }

        /** Returns {@code species} with each height that this set names. */
        SpeciesData.Growth over(SpeciesData.Growth species) {
            return new SpeciesData.Growth(
                    species.growthDays(),
                    baseHeightBlocks.orElse(species.baseHeightBlocks()),
                    heightRangeMin.or(species::heightRangeMin),
                    heightRangeMax.or(species::heightRangeMax),
                    species.youngSizeRatios(),
                    species.genderSizeWeights());
        }
    }

    /**
     * The keys of the {@code movement} block that a skin set can have for itself.
     *
     * @param walkSpeed {@code walk_speed}
     * @param runSpeed {@code run_speed}
     * @param walkToRunSwitchSpeed {@code walk_to_run_switch_speed}
     * @param turnRateDegPerTick {@code turn_rate_deg_per_tick}
     * @param hatchlingTurnRateDegPerTick {@code hatchling_turn_rate_deg_per_tick}
     */
    public record MovementValues(
            Optional<Double> walkSpeed,
            Optional<Double> runSpeed,
            Optional<Double> walkToRunSwitchSpeed,
            Optional<Double> turnRateDegPerTick,
            Optional<Double> hatchlingTurnRateDegPerTick) {
        /** A set that moves as its species does. */
        public static final MovementValues NONE =
                new MovementValues(
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty(),
                        Optional.empty());

        /** The keys, for {@link SpeciesData#NESTED_CODECS}. */
        static final MapCodec<MovementValues> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        Codec.DOUBLE
                                                .optionalFieldOf("walk_speed")
                                                .forGetter(MovementValues::walkSpeed),
                                        Codec.DOUBLE
                                                .optionalFieldOf("run_speed")
                                                .forGetter(MovementValues::runSpeed),
                                        Codec.DOUBLE
                                                .optionalFieldOf("walk_to_run_switch_speed")
                                                .forGetter(MovementValues::walkToRunSwitchSpeed),
                                        Codec.DOUBLE
                                                .optionalFieldOf("turn_rate_deg_per_tick")
                                                .forGetter(MovementValues::turnRateDegPerTick),
                                        Codec.DOUBLE
                                                .optionalFieldOf("hatchling_turn_rate_deg_per_tick")
                                                .forGetter(
                                                        MovementValues
                                                                ::hatchlingTurnRateDegPerTick))
                                .apply(instance, MovementValues::new));

        /**
         * Checks the components.
         *
         * @throws NullPointerException if a component is null
         */
        public MovementValues {
            Objects.requireNonNull(walkSpeed, "walkSpeed");
            Objects.requireNonNull(runSpeed, "runSpeed");
            Objects.requireNonNull(walkToRunSwitchSpeed, "walkToRunSwitchSpeed");
            Objects.requireNonNull(turnRateDegPerTick, "turnRateDegPerTick");
            Objects.requireNonNull(hatchlingTurnRateDegPerTick, "hatchlingTurnRateDegPerTick");
        }

        /**
         * Returns {@code species} with each value that this set names. As in a species file, a
         * hatchling with no rate of its own turns as fast as the adult: the adult of this set.
         */
        SpeciesData.Movement over(SpeciesData.Movement species) {
            double adultRate = turnRateDegPerTick.orElse(species.turnRateDegPerTick());
            return new SpeciesData.Movement(
                    walkSpeed.or(species::walkSpeed),
                    runSpeed.or(species::runSpeed),
                    walkToRunSwitchSpeed.or(species::walkToRunSwitchSpeed),
                    adultRate,
                    hatchlingTurnRateDegPerTick.or(species::ownHatchlingTurnRate).orElse(adultRate),
                    species.twoBlockJump(),
                    species.turnRadiusBlocks(),
                    species.walkTurnRadiusBlocks(),
                    species.adultStepHeightBlocks(),
                    species.pathNodeCap(),
                    species.leaves(),
                    species.breaksLogsOnCharge(),
                    species.pace(),
                    species.heights(),
                    species.gait(),
                    species.options());
        }
    }

    /**
     * The keys of the {@code body} block that a skin set can have for itself.
     *
     * @param accelerationTicks {@code acceleration_ticks}
     * @param wadeShare {@code wade_share}
     * @param waterline {@code waterline}
     */
    public record BodyValues(
            Optional<Integer> accelerationTicks,
            Optional<Double> wadeShare,
            Optional<Double> waterline) {
        /** A set with the body of its species. */
        public static final BodyValues NONE =
                new BodyValues(Optional.empty(), Optional.empty(), Optional.empty());

        /** The keys, for {@link SpeciesData#NESTED_CODECS}. */
        static final MapCodec<BodyValues> MAP_CODEC =
                RecordCodecBuilder.mapCodec(instance ->
                        instance.group(
                                        WholeNumber.CODEC
                                                .optionalFieldOf("acceleration_ticks")
                                                .forGetter(BodyValues::accelerationTicks),
                                        Codec.DOUBLE
                                                .optionalFieldOf("wade_share")
                                                .forGetter(BodyValues::wadeShare),
                                        Codec.DOUBLE
                                                .optionalFieldOf("waterline")
                                                .forGetter(BodyValues::waterline))
                                .apply(instance, BodyValues::new));

        /**
         * Checks the components.
         *
         * @throws NullPointerException if a component is null
         */
        public BodyValues {
            Objects.requireNonNull(accelerationTicks, "accelerationTicks");
            Objects.requireNonNull(wadeShare, "wadeShare");
            Objects.requireNonNull(waterline, "waterline");
        }

        /** Returns {@code species} with each value that this set names. */
        BodyProfile over(BodyProfile species) {
            return new BodyProfile(
                    species.adultMassKg(),
                    accelerationTicks.orElse(species.accelerationTicks()),
                    wadeShare.orElse(species.wadeShare()),
                    waterline.orElse(species.waterline()));
        }
    }
}
