package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Decoder;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.api.util.WholeNumber;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.StringRepresentable;

/**
 * One species file, {@code data/projectnublar/species/<species>.json} (engineering backlog M0.B00
 * "Species data"). The keys sit in blocks, one record each, because a record codec takes at most
 * 16 fields. Each block of a file carries a {@code _basis} note that names the source of its
 * values. The codec skips notes and every other key it does not know;
 * {@link SpeciesValidation#unknownKeys} names those keys and {@link SpeciesValidation#ruleBreaks}
 * checks the value rules.
 *
 * <p>Immutable: the compact constructors copy every list and map. A null component throws a
 * {@link NullPointerException} in the constructor; an absent optional key is
 * {@link Optional#empty()}. Every whole-number key rejects a fraction: {@code 45.5} is a decode
 * error, not 45.
 *
 * @param entityType  {@code entity_type}: the entity type the file describes
 * @param clade       {@code clade}: the species' clade, the key of other species'
 *                    {@code prey_preferences}
 * @param stats       the {@code stats} block
 * @param group       the {@code group} block
 * @param breeding    the {@code breeding} block
 * @param growth      the {@code growth} block
 * @param behaviour   the {@code behaviour} block
 * @param diet        the {@code diet} block
 * @param fossil      the {@code fossil} block
 * @param movement    the {@code movement} block; {@link Movement#NONE} when the file has none
 * @param look        the {@code look} block; {@link Look#NONE} when the file has none
 * @param carriedOver the {@code carried_over} block
 * @param body        the {@code body} block as the file writes it; empty when the file has none
 * @param mouth       the {@code mouth} block; {@link Mouth#NONE} when the file has none
 * @param bodyProfile the body values that the game uses: the weight class of the {@code body} block
 *                    with the block's own values. Not a file key: a decode gives
 *                    {@link BodyProfile#FALLBACK}, and {@code SpeciesReloadListener} puts the
 *                    resolved profile in ({@link #withBodyProfile})
 * @param eyeshine    the {@code eyeshine} block: the eyes of the species shine in the dark; empty
 *                    for a file with no block, whose eyes stay dark
 * @param skins       the skin sets of the species with their size and movement values, made from
 *                    the blocks above. Not a file key: every constructor but the canonical one,
 *                    and every method that changes a block, makes them again. {@link SkinSets}
 *                    reads them
 */
public record SpeciesData(
        Identifier entityType,
        Optional<String> clade,
        Stats stats,
        Group group,
        Breeding breeding,
        Growth growth,
        Behaviour behaviour,
        Diet diet,
        Fossil fossil,
        Movement movement,
        Look look,
        CarriedOver carriedOver,
        Optional<Body> body,
        Mouth mouth,
        BodyProfile bodyProfile,
        Optional<Eyeshine> eyeshine,
        SkinSets.Resolved skins) {
    private static final String STATS_KEY = "stats";
    private static final String GROUP_KEY = "group";
    private static final String BREEDING_KEY = "breeding";
    private static final String GROWTH_KEY = "growth";
    private static final String BEHAVIOUR_KEY = "behaviour";
    private static final String DIET_KEY = "diet";
    private static final String FOSSIL_KEY = "fossil";
    private static final String MOVEMENT_KEY = "movement";
    private static final String LOOK_KEY = "look";
    private static final String CARRIED_OVER_KEY = "carried_over";
    private static final String BODY_KEY = "body";
    private static final String MOUTH_KEY = "mouth";
    private static final String EYESHINE_KEY = "eyeshine";
    private static final String ENTITY_TYPE_KEY = "entity_type";
    private static final String CLADE_KEY = "clade";

    /**
     * The keys at the root of a species file. A decode error starts with the block or root key it
     * comes from, such as {@code stats: } or {@code entity_type: }; a missing required block is
     * named by the error itself.
     */
    public static final MapCodec<SpeciesData> MAP_CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                    placed(ENTITY_TYPE_KEY, Identifier.CODEC).fieldOf(ENTITY_TYPE_KEY)
                            .forGetter(SpeciesData::entityType),
                    placed(CLADE_KEY, Codec.STRING).optionalFieldOf(CLADE_KEY)
                            .forGetter(SpeciesData::clade),
                    placed(STATS_KEY, Stats.CODEC).fieldOf(STATS_KEY)
                            .forGetter(SpeciesData::stats),
                    placed(GROUP_KEY, Group.CODEC).fieldOf(GROUP_KEY)
                            .forGetter(SpeciesData::group),
                    placed(BREEDING_KEY, Breeding.CODEC).fieldOf(BREEDING_KEY)
                            .forGetter(SpeciesData::breeding),
                    placed(GROWTH_KEY, Growth.CODEC).fieldOf(GROWTH_KEY)
                            .forGetter(SpeciesData::growth),
                    placed(BEHAVIOUR_KEY, Behaviour.CODEC).fieldOf(BEHAVIOUR_KEY)
                            .forGetter(SpeciesData::behaviour),
                    placed(DIET_KEY, Diet.CODEC).fieldOf(DIET_KEY)
                            .forGetter(SpeciesData::diet),
                    placed(FOSSIL_KEY, Fossil.CODEC).fieldOf(FOSSIL_KEY)
                            .forGetter(SpeciesData::fossil),
                    placed(MOVEMENT_KEY, Movement.CODEC)
                            .optionalFieldOf(MOVEMENT_KEY, Movement.NONE)
                            .forGetter(SpeciesData::movement),
                    placed(LOOK_KEY, Look.CODEC).optionalFieldOf(LOOK_KEY, Look.NONE)
                            .forGetter(SpeciesData::look),
                    placed(CARRIED_OVER_KEY, CarriedOver.CODEC).fieldOf(CARRIED_OVER_KEY)
                            .forGetter(SpeciesData::carriedOver),
                    placed(BODY_KEY, Body.CODEC).optionalFieldOf(BODY_KEY)
                            .forGetter(SpeciesData::body),
                    placed(MOUTH_KEY, Mouth.CODEC).optionalFieldOf(MOUTH_KEY, Mouth.NONE)
                            .forGetter(SpeciesData::mouth),
                    placed(EYESHINE_KEY, Eyeshine.CODEC).optionalFieldOf(EYESHINE_KEY)
                            .forGetter(SpeciesData::eyeshine)
            ).apply(instance, SpeciesData::fromFile));

    /** A whole species file. */
    public static final Codec<SpeciesData> CODEC = MAP_CODEC.codec();

    /**
     * Each block's key at the root of a species file, with the codec of the keys inside it. The
     * one list of blocks: {@link SpeciesValidation#unknownKeys} reads the known keys from it. Its
     * iteration order is unspecified.
     */
    public static final Map<String, MapCodec<?>> BLOCK_CODECS = Map.ofEntries(
            Map.entry(STATS_KEY, Stats.MAP_CODEC),
            Map.entry(GROUP_KEY, Group.MAP_CODEC),
            Map.entry(BREEDING_KEY, Breeding.MAP_CODEC),
            Map.entry(GROWTH_KEY, Growth.MAP_CODEC),
            Map.entry(BEHAVIOUR_KEY, Behaviour.MAP_CODEC),
            Map.entry(DIET_KEY, Diet.MAP_CODEC),
            Map.entry(FOSSIL_KEY, Fossil.MAP_CODEC),
            Map.entry(MOVEMENT_KEY, Movement.MAP_CODEC),
            Map.entry(LOOK_KEY, Look.MAP_CODEC),
            Map.entry(CARRIED_OVER_KEY, CarriedOver.MAP_CODEC),
            Map.entry(BODY_KEY, Body.MAP_CODEC),
            Map.entry(MOUTH_KEY, Mouth.MAP_CODEC),
            Map.entry(EYESHINE_KEY, Eyeshine.MAP_CODEC));

    /**
     * Each record nested in a block, by its path {@code <block>.<key>}, with the codec of its keys:
     * an object, or each entry of a list. A record inside a nested record adds its own key to the
     * path, with no list index ({@code look.palettes.offset}). The one list of nested records:
     * {@link SpeciesValidation#unknownKeys} reads their known keys from it. The free-form maps
     * {@code fossil.biomes}, {@code diet.prey_preferences} and {@code behaviour.idle.acts} are not
     * records, so they are not in it. Neither is {@code movement.gait_by_model}, whose keys are
     * names of models: each of its entries is a {@code movement.gait}. Its iteration order is
     * unspecified.
     */
    static final Map<String, MapCodec<?>> NESTED_CODECS = Map.ofEntries(
            Map.entry(GROUP_KEY + ".dominance_weights", DominanceWeights.MAP_CODEC),
            Map.entry(BODY_KEY + ".spine", BodySpine.MAP_CODEC),
            Map.entry(BODY_KEY + ".spine.trunk", BodySpine.TrunkBox.MAP_CODEC),
            Map.entry(MOVEMENT_KEY + ".leaves", LeafRule.MAP_CODEC),
            Map.entry(MOVEMENT_KEY + ".pace", Pace.MAP_CODEC),
            Map.entry(MOVEMENT_KEY + ".heights", Heights.MAP_CODEC),
            Map.entry(MOVEMENT_KEY + ".gait", SpeciesGait.MAP_CODEC),
            Map.entry(MOVEMENT_KEY + ".gait.leg_shifts", SpeciesGait.LegShifts.MAP_CODEC),
            Map.entry(GROWTH_KEY + ".young_size_ratios", YoungSizeRatios.MAP_CODEC),
            Map.entry(GROWTH_KEY + ".gender_size_weights", GenderSizeWeights.MAP_CODEC),
            Map.entry(BEHAVIOUR_KEY + ".sleep_windows", SleepWindow.MAP_CODEC),
            Map.entry(BEHAVIOUR_KEY + ".shifted_sleep_windows", SleepWindow.MAP_CODEC),
            Map.entry(BEHAVIOUR_KEY + ".idle", IdleHabits.MAP_CODEC),
            Map.entry(LOOK_KEY + ".variants", Variant.MAP_CODEC),
            Map.entry(LOOK_KEY + ".variants.model", SkinModel.MAP_CODEC),
            Map.entry(LOOK_KEY + ".variants.overrides", SkinProfile.Overrides.MAP_CODEC),
            Map.entry(LOOK_KEY + ".variants.overrides." + GROWTH_KEY,
                    SkinProfile.GrowthValues.MAP_CODEC),
            Map.entry(LOOK_KEY + ".variants.overrides." + MOVEMENT_KEY,
                    SkinProfile.MovementValues.MAP_CODEC),
            Map.entry(LOOK_KEY + ".variants.overrides." + BODY_KEY,
                    SkinProfile.BodyValues.MAP_CODEC),
            Map.entry(LOOK_KEY + ".palettes", Palette.Layer.MAP_CODEC),
            Map.entry(LOOK_KEY + ".palettes.palettes", Palette.MAP_CODEC),
            Map.entry(LOOK_KEY + ".palettes.offset", Palette.Offset.MAP_CODEC),
            Map.entry(LOOK_KEY + ".palettes.median", Palette.Median.MAP_CODEC),
            Map.entry(LOOK_KEY + ".colour_families", ColourFamily.MAP_CODEC),
            Map.entry(LOOK_KEY + ".colour_links", ColourLink.MAP_CODEC),
            Map.entry(LOOK_KEY + ".named_variants", NamedVariant.MAP_CODEC),
            Map.entry(MOUTH_KEY + ".spit_opening", SpitOpening.MAP_CODEC));

    /**
     * The record of a dinosaur whose species has no file: {@code minecraft:pig}, diurnal, alone
     * (group size 1 to 1), with no diet ({@code projectnublar:none}).
     *
     * <p>Basis, the 1.20.1 common values: stats max health 200, attack damage 5, defense 2,
     * energy 200, hunger 100, thirst 100, speed 0.5; {@code carried_over} the values that all six
     * 1.20.1 species configs share (eat and drink rate 5 per day, stamina drain 2 per second, rage
     * 0.4, social need 50, taming trust 100, vision 100, aggression 80, intelligence 10, fertility
     * 100, immunity 10), except {@code can_form_group} false. The other values of the needs are not
     * those of 1.20.1: hunger from full to empty in 2 days and thirst in 1, uncomfortable 0.75, a
     * full thirst bar in 20 seconds, and a stay of 100 to 200 ticks after a drink and a meal.
     *
     * <p>Inert placeholders for the other required keys: nothing reads these keys yet, so the
     * values only have to pass the rules. Dominance weights age 0.5, size 0.3, aggression 0.2;
     * clutch 0 to 0; both hatch rates 0;
     * incubation 30 minutes; growth 45 days; base height 1.0 block; young size ratios 0.08 and
     * 0.32; call interval 3,000 ticks; stress threshold 50; flees; personal space 5 blocks;
     * intelligence rating 1 to 1; tracking range 10 chunks; period cretaceous; no biomes. Every
     * optional key is absent, and the record breaks no {@link SpeciesValidation} rule. Its body
     * values are {@link BodyProfile#FALLBACK}.
     */
    public static final SpeciesData FALLBACK = new SpeciesData(
            Identifier.withDefaultNamespace("pig"),
            Optional.empty(),
            new Stats(200, Optional.empty(), 5, 2, 0.5, 200, 100, 100, 20,
                    new InclusiveRange<>(100, 200), new InclusiveRange<>(100, 200)),
            new Group(1, 1, new DominanceWeights(0.5, 0.3, 0.2)),
            new Breeding(0, 0, 0, 0, 30),
            new Growth(45, 1.0, Optional.empty(), Optional.empty(),
                    new YoungSizeRatios(0.08, 0.32), Optional.empty()),
            new Behaviour(ActivityWindow.DIURNAL, List.of(), List.of(), 3000, 50, FleeOrStand.FLEES,
                    5, 1, 1, Optional.empty(), 10, Optional.empty(), Optional.empty(),
                    Optional.empty(), Senses.DEFAULT, IdleHabits.DEFAULT),
            new Diet(Constants.modLoc("none"), Map.of(), List.of(), List.of()),
            new Fossil("cretaceous", Optional.empty(), Optional.empty(), Map.of(), Optional.empty(),
                    Optional.empty()),
            Movement.NONE,
            Look.NONE,
            new CarriedOver(5.0, 5.0, 2, 1, 2.0, 0.75, 0.4, false, 50, 100, 100, 80, 10, 100, 10),
            Optional.empty(),
            Mouth.NONE,
            BodyProfile.FALLBACK);

    /** Checks every component; the record holds no collection of its own. */
    public SpeciesData {
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(clade, "clade");
        Objects.requireNonNull(stats, "stats");
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(breeding, "breeding");
        Objects.requireNonNull(growth, "growth");
        Objects.requireNonNull(behaviour, "behaviour");
        Objects.requireNonNull(diet, "diet");
        Objects.requireNonNull(fossil, "fossil");
        Objects.requireNonNull(movement, "movement");
        Objects.requireNonNull(look, "look");
        Objects.requireNonNull(carriedOver, "carriedOver");
        Objects.requireNonNull(body, "body");
        Objects.requireNonNull(mouth, "mouth");
        Objects.requireNonNull(bodyProfile, "bodyProfile");
        Objects.requireNonNull(eyeshine, "eyeshine");
        Objects.requireNonNull(skins, "skins");
    }

    /**
     * A record with the skin sets that its {@code look}, {@code growth}, {@code movement} and body
     * values give.
     */
    public SpeciesData(Identifier entityType, Optional<String> clade, Stats stats, Group group,
                       Breeding breeding, Growth growth, Behaviour behaviour, Diet diet,
                       Fossil fossil, Movement movement, Look look, CarriedOver carriedOver,
                       Optional<Body> body, Mouth mouth, BodyProfile bodyProfile,
                       Optional<Eyeshine> eyeshine) {
        this(entityType, clade, stats, group, breeding, growth, behaviour, diet, fossil, movement,
                look, carriedOver, body, mouth, bodyProfile, eyeshine,
                SkinSets.resolved(growth, movement, bodyProfile, look.variants()));
    }

    /** A record with no eyeshine, and with the skin sets that its own blocks give. */
    public SpeciesData(Identifier entityType, Optional<String> clade, Stats stats, Group group,
                       Breeding breeding, Growth growth, Behaviour behaviour, Diet diet,
                       Fossil fossil, Movement movement, Look look, CarriedOver carriedOver,
                       Optional<Body> body, Mouth mouth, BodyProfile bodyProfile) {
        this(entityType, clade, stats, group, breeding, growth, behaviour, diet, fossil, movement,
                look, carriedOver, body, mouth, bodyProfile, Optional.empty());
    }

    /** The record of a species file's own keys, before the weight class of its body is known. */
    private static SpeciesData fromFile(Identifier entityType, Optional<String> clade, Stats stats,
                                        Group group, Breeding breeding, Growth growth,
                                        Behaviour behaviour, Diet diet, Fossil fossil,
                                        Movement movement, Look look, CarriedOver carriedOver,
                                        Optional<Body> body, Mouth mouth,
                                        Optional<Eyeshine> eyeshine) {
        return new SpeciesData(entityType, clade, stats, group, breeding, growth, behaviour, diet,
                fossil, movement, look, carriedOver, body, mouth, BodyProfile.FALLBACK, eyeshine);
    }

    /**
     * Returns the record with {@code profile} as its body values; every file key stays.
     *
     * @param profile the resolved body values of the species
     */
    public SpeciesData withBodyProfile(BodyProfile profile) {
        return new SpeciesData(entityType, clade, stats, group, breeding, growth, behaviour, diet,
                fossil, movement, look, carriedOver, body, mouth, profile, eyeshine);
    }

    /**
     * Returns the record with {@code newLook} as its {@code look} block; every other block stays.
     *
     * @param newLook the look of the species
     */
    public SpeciesData withLook(Look newLook) {
        return new SpeciesData(entityType, clade, stats, group, breeding, growth, behaviour, diet,
                fossil, movement, newLook, carriedOver, body, mouth, bodyProfile, eyeshine);
    }

    /**
     * Returns the record with each palette of a colour layer one time
     * ({@link Look#withoutRepeats}); this record itself when no palette repeats.
     */
    public SpeciesData withoutRepeatedPalettes() {
        Look single = this.look.withoutRepeats();
        return single == this.look ? this : withLook(single);
    }

    /**
     * Returns {@code true} while the species sleeps at this day time (engineering backlog F2.0
     * "Sleep windows"): diurnal 16,000 to 24,000, nocturnal 4,000 to 12,000, cathemeral its own
     * {@code sleep_windows}. {@code Rest} lets an animal sleep on at full stamina only inside it,
     * and a herd lies down for it.
     *
     * @param dayTime the overworld clock; any day, only the time of day counts
     */
    public boolean inSleepWindow(long dayTime) {
        int dayTick = Math.floorMod(dayTime, SleepWindow.DAY_TICKS);
        return switch (this.behaviour.activityWindow()) {
            case DIURNAL -> SleepWindow.DIURNAL.contains(dayTick);
            case NOCTURNAL -> SleepWindow.NOCTURNAL.contains(dayTick);
            case CATHEMERAL -> inAny(this.behaviour.sleepWindows(), dayTick);
        };
    }

    /** A plain loop: the herd code asks every tick, for every leader and resting animal. */
    private static boolean inAny(List<SleepWindow> windows, int dayTick) {
        for (SleepWindow window : windows) {
            if (window.contains(dayTick)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns {@code codec} with {@code place} and a colon before each decode error, so that the
     * one log line of a broken file names the block or root key that failed, as in
     * {@code stats: Not a number: "35"}: the codec's own message names only the value. Encoding
     * is unchanged.
     */
    private static <A> Codec<A> placed(String place, Codec<A> codec) {
        Decoder<A> decoder = new Decoder<>() {
            @Override
            public <T> DataResult<Pair<A, T>> decode(DynamicOps<T> ops, T input) {
                return codec.decode(ops, input).mapError(message -> place + ": " + message);
            }
        };
        return Codec.of(codec, decoder, place);
    }

    /**
     * The {@code stats} block: the species' base stats. None is negative.
     *
     * @param maxHealth                    {@code max_health}
     * @param healthRegenTicksPerHalfHeart {@code health_regen_ticks_per_half_heart}: ticks to heal
     *                                     half a heart; absent when the species has no value yet
     * @param attackDamage                 {@code attack_damage}
     * @param defense                      {@code defense}
     * @param speed                        {@code speed}: 0.05 to 2.0 for every species
     * @param energy                       {@code energy}
     * @param hunger                       {@code hunger}
     * @param thirst                       {@code thirst}
     * @param drinkSecondsToFull           {@code drink_seconds_to_full}: the seconds of its drink
     *                                     clip in which an empty thirst bar gets full
     * @param stayAfterDrinkTicks          {@code stay_after_drink_ticks}: how long an animal with
     *                                     no herd stays at the water after it drank enough, the
     *                                     least and the most
     * @param stayAfterMealTicks           {@code stay_after_meal_ticks}: the same at the food,
     *                                     after a meal from the ground or from a feeder
     */
    public record Stats(
            double maxHealth,
            Optional<Integer> healthRegenTicksPerHalfHeart,
            double attackDamage,
            double defense,
            double speed,
            double energy,
            double hunger,
            double thirst,
            double drinkSecondsToFull,
            InclusiveRange<Integer> stayAfterDrinkTicks,
            InclusiveRange<Integer> stayAfterMealTicks) {
        /** The keys of the {@code stats} block. */
        public static final MapCodec<Stats> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.DOUBLE.fieldOf("max_health").forGetter(Stats::maxHealth),
                        WholeNumber.CODEC.optionalFieldOf("health_regen_ticks_per_half_heart")
                                .forGetter(Stats::healthRegenTicksPerHalfHeart),
                        Codec.DOUBLE.fieldOf("attack_damage").forGetter(Stats::attackDamage),
                        Codec.DOUBLE.fieldOf("defense").forGetter(Stats::defense),
                        Codec.DOUBLE.fieldOf("speed").forGetter(Stats::speed),
                        Codec.DOUBLE.fieldOf("energy").forGetter(Stats::energy),
                        Codec.DOUBLE.fieldOf("hunger").forGetter(Stats::hunger),
                        Codec.DOUBLE.fieldOf("thirst").forGetter(Stats::thirst),
                        Codec.DOUBLE.fieldOf("drink_seconds_to_full")
                                .forGetter(Stats::drinkSecondsToFull),
                        InclusiveRange.codec(WholeNumber.CODEC).fieldOf("stay_after_drink_ticks")
                                .forGetter(Stats::stayAfterDrinkTicks),
                        InclusiveRange.codec(WholeNumber.CODEC).fieldOf("stay_after_meal_ticks")
                                .forGetter(Stats::stayAfterMealTicks)
                ).apply(instance, Stats::new));

        /** The {@code stats} block as a JSON object. */
        public static final Codec<Stats> CODEC = MAP_CODEC.codec();

        /** Checks every reference component. */
        public Stats {
            Objects.requireNonNull(healthRegenTicksPerHalfHeart, "healthRegenTicksPerHalfHeart");
            Objects.requireNonNull(stayAfterDrinkTicks, "stayAfterDrinkTicks");
            Objects.requireNonNull(stayAfterMealTicks, "stayAfterMealTicks");
        }
    }

    /**
     * The {@code group} block: herd or pack size, who leads it, and how it walks. A herd above its
     * {@code bandLimit} walks in bands of {@code bandSize} animals; a species with no limit never
     * makes bands, and nobody reads the band size and the band gap then.
     *
     * @param groupSizeMin     {@code group_size_min}: the smallest group, in animals
     * @param groupSizeMax     {@code group_size_max}: the largest group, in animals
     * @param dominanceWeights {@code dominance_weights}
     * @param bandLimit        {@code band_limit}: the largest herd that walks as one band; empty
     *                         for a species that never makes bands
     * @param bandSize         {@code band_size}: the most animals of one band; the limit when the
     *                         key is absent
     * @param bandGapBlocks    {@code band_gap_blocks}: the free ground between two bands on a
     *                         relaxed journey in open ground, in blocks
     * @param roamsFreely      {@code roams_freely}: whether the group makes roaming journeys at any
     *                         time; {@code false} for one that makes them only when its home area
     *                         lacks food or water
     * @param pitchOpenBlocks  {@code pitch_open_blocks}: the distance between two rows of a herd in
     *                         open ground; empty for the distance that the bodies give
     * @param pitchTightBlocks {@code pitch_tight_blocks}: the same in tight ground and on an urgent
     *                         trip
     */
    public record Group(
            int groupSizeMin,
            int groupSizeMax,
            DominanceWeights dominanceWeights,
            Optional<Integer> bandLimit,
            int bandSize,
            double bandGapBlocks,
            boolean roamsFreely,
            Optional<Double> pitchOpenBlocks,
            Optional<Double> pitchTightBlocks) {
        /** The fewest animals of a band, and the smallest limit. */
        static final int MIN_BAND_SIZE = 2;

        /** The band gap of a file that names none, in blocks. */
        public static final double DEFAULT_BAND_GAP_BLOCKS = 12;

        /** The keys of the {@code group} block. */
        public static final MapCodec<Group> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        WholeNumber.CODEC.fieldOf("group_size_min")
                                .forGetter(Group::groupSizeMin),
                        WholeNumber.CODEC.fieldOf("group_size_max")
                                .forGetter(Group::groupSizeMax),
                        DominanceWeights.CODEC.fieldOf("dominance_weights")
                                .forGetter(Group::dominanceWeights),
                        WholeNumber.CODEC.optionalFieldOf("band_limit")
                                .forGetter(Group::bandLimit),
                        WholeNumber.CODEC.optionalFieldOf("band_size")
                                .forGetter(Group::ownBandSize),
                        Codec.DOUBLE.optionalFieldOf("band_gap_blocks", DEFAULT_BAND_GAP_BLOCKS)
                                .forGetter(Group::bandGapBlocks),
                        Codec.BOOL.optionalFieldOf("roams_freely", true)
                                .forGetter(Group::roamsFreely),
                        Codec.DOUBLE.optionalFieldOf("pitch_open_blocks")
                                .forGetter(Group::pitchOpenBlocks),
                        Codec.DOUBLE.optionalFieldOf("pitch_tight_blocks")
                                .forGetter(Group::pitchTightBlocks)
                ).apply(instance, Group::fromFile));

        /** The {@code group} block as a JSON object. */
        public static final Codec<Group> CODEC = MAP_CODEC.codec();

        /** Checks the weights and the optional keys. */
        public Group {
            Objects.requireNonNull(dominanceWeights, "dominanceWeights");
            Objects.requireNonNull(bandLimit, "bandLimit");
            Objects.requireNonNull(pitchOpenBlocks, "pitchOpenBlocks");
            Objects.requireNonNull(pitchTightBlocks, "pitchTightBlocks");
        }

        /** A block that names none of the optional keys: no bands, and it roams freely. */
        public Group(int groupSizeMin, int groupSizeMax, DominanceWeights dominanceWeights) {
            this(groupSizeMin, groupSizeMax, dominanceWeights, Optional.empty(), MIN_BAND_SIZE,
                    DEFAULT_BAND_GAP_BLOCKS, true, Optional.empty(), Optional.empty());
        }

        private static Group fromFile(int groupSizeMin, int groupSizeMax,
                                      DominanceWeights dominanceWeights,
                                      Optional<Integer> bandLimit, Optional<Integer> bandSize,
                                      double bandGapBlocks, boolean roamsFreely,
                                      Optional<Double> pitchOpenBlocks,
                                      Optional<Double> pitchTightBlocks) {
            return new Group(groupSizeMin, groupSizeMax, dominanceWeights, bandLimit,
                    bandSize.orElseGet(() -> bandSizeWithNoKey(bandLimit)), bandGapBlocks,
                    roamsFreely, pitchOpenBlocks, pitchTightBlocks);
        }

        private static int bandSizeWithNoKey(Optional<Integer> bandLimit) {
            return bandLimit.orElse(MIN_BAND_SIZE);
        }

        /** Returns the band size, or empty when a file needs no key for it. */
        Optional<Integer> ownBandSize() {
            return bandSize == bandSizeWithNoKey(bandLimit)
                    ? Optional.empty()
                    : Optional.of(bandSize);
        }
    }

    /**
     * How much each trait counts toward an animal's dominance in its group; the three sum to 1.
     *
     * @param age        {@code age}: the weight of growth
     * @param size       {@code size}: the weight of body size
     * @param aggression {@code aggression}: the weight of the aggression gene
     */
    public record DominanceWeights(double age, double size, double aggression) {
        /**
         * The keys of the {@code dominance_weights} object, for {@link SpeciesData#NESTED_CODECS}.
         */
        static final MapCodec<DominanceWeights> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.DOUBLE.fieldOf("age").forGetter(DominanceWeights::age),
                        Codec.DOUBLE.fieldOf("size").forGetter(DominanceWeights::size),
                        Codec.DOUBLE.fieldOf("aggression").forGetter(DominanceWeights::aggression)
                ).apply(instance, DominanceWeights::new));

        /** The {@code dominance_weights} object. */
        public static final Codec<DominanceWeights> CODEC = MAP_CODEC.codec();
    }

    /**
     * The {@code breeding} block: eggs and hatching.
     *
     * @param eggClutchMin      {@code egg_clutch_min}: the fewest eggs in a clutch
     * @param eggClutchMax      {@code egg_clutch_max}: the most eggs in a clutch
     * @param hatchSuccess      {@code hatch_success}: the chance, 0 to 1, that a nest egg hatches
     * @param labHatchSuccess   {@code lab_hatch_success}: the chance, 0 to 1, that a lab egg
     *                          hatches
     * @param incubationMinutes {@code incubation_minutes}: the incubation time, in minutes
     */
    public record Breeding(
            int eggClutchMin,
            int eggClutchMax,
            double hatchSuccess,
            double labHatchSuccess,
            int incubationMinutes) {
        /** The keys of the {@code breeding} block. */
        public static final MapCodec<Breeding> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        WholeNumber.CODEC.fieldOf("egg_clutch_min")
                                .forGetter(Breeding::eggClutchMin),
                        WholeNumber.CODEC.fieldOf("egg_clutch_max")
                                .forGetter(Breeding::eggClutchMax),
                        Codec.DOUBLE.fieldOf("hatch_success").forGetter(Breeding::hatchSuccess),
                        Codec.DOUBLE.fieldOf("lab_hatch_success")
                                .forGetter(Breeding::labHatchSuccess),
                        WholeNumber.CODEC.fieldOf("incubation_minutes")
                                .forGetter(Breeding::incubationMinutes)
                ).apply(instance, Breeding::new));

        /** The {@code breeding} block as a JSON object. */
        public static final Codec<Breeding> CODEC = MAP_CODEC.codec();
    }

    /**
     * The {@code growth} block: adult size and how the young grow to it.
     *
     * @param growthDays        {@code growth_days}: in-game days from hatch to full size
     * @param baseHeightBlocks  {@code base_height_blocks}: the adult body height
     * @param heightRangeMin    {@code height_range_min}: the lowest adult height, in blocks
     * @param heightRangeMax    {@code height_range_max}: the highest adult height, in blocks
     * @param youngSizeRatios   {@code young_size_ratios}
     * @param genderSizeWeights {@code gender_size_weights}
     */
    public record Growth(
            int growthDays,
            double baseHeightBlocks,
            Optional<Double> heightRangeMin,
            Optional<Double> heightRangeMax,
            YoungSizeRatios youngSizeRatios,
            Optional<GenderSizeWeights> genderSizeWeights) {
        /** The keys of the {@code growth} block. */
        public static final MapCodec<Growth> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        WholeNumber.CODEC.fieldOf("growth_days").forGetter(Growth::growthDays),
                        Codec.DOUBLE.fieldOf("base_height_blocks")
                                .forGetter(Growth::baseHeightBlocks),
                        Codec.DOUBLE.optionalFieldOf("height_range_min")
                                .forGetter(Growth::heightRangeMin),
                        Codec.DOUBLE.optionalFieldOf("height_range_max")
                                .forGetter(Growth::heightRangeMax),
                        YoungSizeRatios.CODEC.fieldOf("young_size_ratios")
                                .forGetter(Growth::youngSizeRatios),
                        GenderSizeWeights.CODEC.optionalFieldOf("gender_size_weights")
                                .forGetter(Growth::genderSizeWeights)
                ).apply(instance, Growth::new));

        /** The {@code growth} block as a JSON object. */
        public static final Codec<Growth> CODEC = MAP_CODEC.codec();

        /** Checks every reference component. */
        public Growth {
            Objects.requireNonNull(heightRangeMin, "heightRangeMin");
            Objects.requireNonNull(heightRangeMax, "heightRangeMax");
            Objects.requireNonNull(youngSizeRatios, "youngSizeRatios");
            Objects.requireNonNull(genderSizeWeights, "genderSizeWeights");
        }
    }

    /**
     * The height of a young animal as a fraction of the adult height.
     *
     * @param hatchling {@code hatchling}: the fraction at hatch
     * @param infant    {@code infant}: the fraction as an infant
     */
    public record YoungSizeRatios(double hatchling, double infant) {
        /**
         * The keys of the {@code young_size_ratios} object, for {@link SpeciesData#NESTED_CODECS}.
         */
        static final MapCodec<YoungSizeRatios> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.DOUBLE.fieldOf("hatchling").forGetter(YoungSizeRatios::hatchling),
                        Codec.DOUBLE.fieldOf("infant").forGetter(YoungSizeRatios::infant)
                ).apply(instance, YoungSizeRatios::new));

        /** The {@code young_size_ratios} object. */
        public static final Codec<YoungSizeRatios> CODEC = MAP_CODEC.codec();
    }

    /**
     * The size weight of each gender.
     *
     * @param male   {@code male}
     * @param female {@code female}
     */
    public record GenderSizeWeights(double male, double female) {
        /**
         * The keys of the {@code gender_size_weights} object, for
         * {@link SpeciesData#NESTED_CODECS}.
         */
        static final MapCodec<GenderSizeWeights> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.DOUBLE.fieldOf("male").forGetter(GenderSizeWeights::male),
                        Codec.DOUBLE.fieldOf("female").forGetter(GenderSizeWeights::female)
                ).apply(instance, GenderSizeWeights::new));

        /** The {@code gender_size_weights} object. */
        public static final Codec<GenderSizeWeights> CODEC = MAP_CODEC.codec();
    }

    /**
     * The {@code behaviour} block: sleep, calls, stress, threat response and senses.
     *
     * @param activityWindow        {@code activity_window}
     * @param sleepWindows          {@code sleep_windows}: a cathemeral species' own windows;
     *                              empty when the key is absent
     * @param shiftedSleepWindows   {@code shifted_sleep_windows}: the windows of a herbivore that
     *                              the nocturnal gene shifts; empty when the key is absent
     * @param callIntervalTicks     {@code call_interval_ticks}: ticks between two calls
     * @param stressThreshold       {@code stress_threshold}
     * @param fleeOrStand           {@code flee_or_stand}
     * @param personalSpaceRadius   {@code personal_space_radius}: in blocks
     * @param intelligenceRatingMin {@code intelligence_rating_min}
     * @param intelligenceRatingMax {@code intelligence_rating_max}
     * @param defaultSpecialGene    {@code default_special_gene}: the gene every animal carries
     *                              from hatch
     * @param trackingRangeChunks   {@code tracking_range_chunks}
     * @param followRange           {@code follow_range}: in blocks
     * @param viewConeDegrees       {@code view_cone_degrees}
     * @param attackReach           {@code attack_reach}: in blocks, for the hit tick
     * @param senses                the keys of {@link Senses}, flat in this block
     * @param idle                  {@code idle}: how the animal spends its time while it stands;
     *                              {@link IdleHabits#DEFAULT} when the key is absent
     */
    public record Behaviour(
            ActivityWindow activityWindow,
            List<SleepWindow> sleepWindows,
            List<SleepWindow> shiftedSleepWindows,
            int callIntervalTicks,
            int stressThreshold,
            FleeOrStand fleeOrStand,
            double personalSpaceRadius,
            double intelligenceRatingMin,
            double intelligenceRatingMax,
            Optional<String> defaultSpecialGene,
            int trackingRangeChunks,
            Optional<Double> followRange,
            Optional<Double> viewConeDegrees,
            Optional<Double> attackReach,
            Senses senses,
            IdleHabits idle) {
        /** The keys of the {@code behaviour} block. */
        public static final MapCodec<Behaviour> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        ActivityWindow.CODEC.fieldOf("activity_window")
                                .forGetter(Behaviour::activityWindow),
                        SleepWindow.CODEC.listOf().optionalFieldOf("sleep_windows", List.of())
                                .forGetter(Behaviour::sleepWindows),
                        SleepWindow.CODEC.listOf()
                                .optionalFieldOf("shifted_sleep_windows", List.of())
                                .forGetter(Behaviour::shiftedSleepWindows),
                        WholeNumber.CODEC.fieldOf("call_interval_ticks")
                                .forGetter(Behaviour::callIntervalTicks),
                        WholeNumber.CODEC.fieldOf("stress_threshold")
                                .forGetter(Behaviour::stressThreshold),
                        FleeOrStand.CODEC.fieldOf("flee_or_stand")
                                .forGetter(Behaviour::fleeOrStand),
                        Codec.DOUBLE.fieldOf("personal_space_radius")
                                .forGetter(Behaviour::personalSpaceRadius),
                        Codec.DOUBLE.fieldOf("intelligence_rating_min")
                                .forGetter(Behaviour::intelligenceRatingMin),
                        Codec.DOUBLE.fieldOf("intelligence_rating_max")
                                .forGetter(Behaviour::intelligenceRatingMax),
                        Codec.STRING.optionalFieldOf("default_special_gene")
                                .forGetter(Behaviour::defaultSpecialGene),
                        WholeNumber.CODEC.fieldOf("tracking_range_chunks")
                                .forGetter(Behaviour::trackingRangeChunks),
                        Codec.DOUBLE.optionalFieldOf("follow_range")
                                .forGetter(Behaviour::followRange),
                        Codec.DOUBLE.optionalFieldOf("view_cone_degrees")
                                .forGetter(Behaviour::viewConeDegrees),
                        Codec.DOUBLE.optionalFieldOf("attack_reach")
                                .forGetter(Behaviour::attackReach),
                        Senses.MAP_CODEC.forGetter(Behaviour::senses),
                        IdleHabits.CODEC.optionalFieldOf("idle", IdleHabits.DEFAULT)
                                .forGetter(Behaviour::idle)
                ).apply(instance, Behaviour::new));

        /** The {@code behaviour} block as a JSON object. */
        public static final Codec<Behaviour> CODEC = MAP_CODEC.codec();

        /** Checks every reference component and copies both window lists. */
        public Behaviour {
            Objects.requireNonNull(activityWindow, "activityWindow");
            sleepWindows = List.copyOf(Objects.requireNonNull(sleepWindows, "sleepWindows"));
            shiftedSleepWindows = List.copyOf(
                    Objects.requireNonNull(shiftedSleepWindows, "shiftedSleepWindows"));
            Objects.requireNonNull(fleeOrStand, "fleeOrStand");
            Objects.requireNonNull(defaultSpecialGene, "defaultSpecialGene");
            Objects.requireNonNull(followRange, "followRange");
            Objects.requireNonNull(viewConeDegrees, "viewConeDegrees");
            Objects.requireNonNull(attackReach, "attackReach");
            Objects.requireNonNull(senses, "senses");
            Objects.requireNonNull(idle, "idle");
        }
    }

    /**
     * Four optional keys of the {@code behaviour} block. A record of their own, because a record
     * codec takes at most 16 fields; in the file they lie flat in the block.
     *
     * @param hearing          {@code hearing}: the factor on the distance at which the species
     *                         hears a sound, 0 to 2
     * @param blindSpotDegrees {@code blind_spot_degrees}: the angle ahead of the snout in which the
     *                         species sees nothing; 0 for no blind spot
     * @param corneredDefence  {@code cornered_defence}: whether a cornered adult attacks the
     *                         threat; only the Gallimimus may have it
     * @param leadSnapDistance {@code lead_snap_distance}: the distance at which a lead on the
     *                         animal snaps, in blocks
     */
    public record Senses(
            double hearing,
            double blindSpotDegrees,
            boolean corneredDefence,
            double leadSnapDistance) {
        /** The hearing factor of a file that names none: every sound at its own distance. */
        public static final double DEFAULT_HEARING = 1.0;
        /** The blind spot of a file that names none. */
        public static final double DEFAULT_BLIND_SPOT_DEGREES = 0;
        /** The lead distance of a file that names none: vanilla's. */
        public static final double DEFAULT_LEAD_SNAP_DISTANCE = 12;

        /** A block that names none of the four keys. */
        public static final Senses DEFAULT = new Senses(DEFAULT_HEARING,
                DEFAULT_BLIND_SPOT_DEGREES, false, DEFAULT_LEAD_SNAP_DISTANCE);

        /** The four keys, for {@link Behaviour#MAP_CODEC}. */
        static final MapCodec<Senses> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.DOUBLE.optionalFieldOf("hearing", DEFAULT_HEARING)
                                .forGetter(Senses::hearing),
                        Codec.DOUBLE.optionalFieldOf("blind_spot_degrees",
                                        DEFAULT_BLIND_SPOT_DEGREES)
                                .forGetter(Senses::blindSpotDegrees),
                        Codec.BOOL.optionalFieldOf("cornered_defence", false)
                                .forGetter(Senses::corneredDefence),
                        Codec.DOUBLE.optionalFieldOf("lead_snap_distance",
                                        DEFAULT_LEAD_SNAP_DISTANCE)
                                .forGetter(Senses::leadSnapDistance)
                ).apply(instance, Senses::new));
    }

    /** What an animal does when a threat comes near (backlog M0.B00 table, D13, D50). */
    public enum FleeOrStand implements StringRepresentable {
        /** It runs away. */
        FLEES("flees"),
        /** It holds its ground. */
        STANDS("stands"),
        /** It stands or retreats by threat and group size. */
        STANDS_OR_RETREATS("stands_or_retreats"),
        /** It stands and fights back, with a warning first. */
        DEFENDS("defends");

        /** The species file form: the lower-case name. */
        public static final Codec<FleeOrStand> CODEC =
                StringRepresentable.fromEnum(FleeOrStand::values);

        private final String name;

        FleeOrStand(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }
    }

    /**
     * The {@code movement} block, optional: gait speeds in blocks per second, turns, steps, jumps,
     * and what the animal does at leaves and logs.
     *
     * @param walkSpeed            {@code walk_speed}: the normal pace of an adult, its ground speed
     *                             at the speed modifier 1.0; a file has both speeds or neither
     * @param runSpeed             {@code run_speed}: the run of an adult to its attack target, at
     *                             or above {@code walkSpeed}
     * @param walkToRunSwitchSpeed {@code walk_to_run_switch_speed}: the speed at which the walk
     *                             becomes a run
     * @param turnRateDegPerTick   {@code turn_rate_deg_per_tick}: the top turn rate of an adult, in
     *                             degrees per tick; {@link #DEFAULT_TURN_RATE} when the key is
     *                             absent
     * @param hatchlingTurnRateDegPerTick {@code hatchling_turn_rate_deg_per_tick}: the top turn
     *                             rate at hatch, in degrees per tick; the adult rate when the key
     *                             is absent
     * @param twoBlockJump         {@code two_block_jump}: whether the species jumps a rise of two
     *                             blocks; only the Velociraptor and the Gallimimus may have it
     * @param turnRadiusBlocks     {@code turn_radius_blocks}: the radius of the tightest circle of
     *                             an adult at its run speed; 0 for no limit
     * @param walkTurnRadiusBlocks {@code walk_turn_radius_blocks}: the radius of the curve on which
     *                             an adult turns at its walk in open ground; 0 for the curve that
     *                             its slow turn on the spot gives. It is never wider than the
     *                             circle at the run. With a tighter curve than that of the slow
     *                             turn the species also turns faster on the spot
     * @param adultStepHeightBlocks {@code adult_step_height_blocks}: the highest step of an adult;
     *                             empty for the step that the height of the movement box gives
     * @param pathNodeCap          {@code path_node_cap}: the most places that one path search of
     *                             the animal looks at on land; one that comes to water in which it
     *                             swims looks at 560, or at this number when it is higher
     * @param leaves               {@code leaves}: what the animal does at leaves
     * @param breaksLogsOnCharge   {@code breaks_logs_on_charge}: whether a charge breaks logs
     * @param pace                 {@code pace}: the slowest pace of the species and how it turns
     *                             and changes its speed while it is calm; empty for a species whose
     *                             amble is its walk ({@link #ambleSpeed})
     * @param heights              {@code heights}: the free height that it needs to walk; empty for
     *                             the height of its movement box
     * @param gait                 {@code gait}: how its clips step; empty for a species that shows
     *                             its walk clip at every pace
     * @param options              the keys {@code gait_by_model} and {@code jumps_with_gene}
     */
    public record Movement(
            Optional<Double> walkSpeed,
            Optional<Double> runSpeed,
            Optional<Double> walkToRunSwitchSpeed,
            double turnRateDegPerTick,
            double hatchlingTurnRateDegPerTick,
            boolean twoBlockJump,
            double turnRadiusBlocks,
            double walkTurnRadiusBlocks,
            Optional<Double> adultStepHeightBlocks,
            int pathNodeCap,
            LeafRule leaves,
            boolean breaksLogsOnCharge,
            Optional<Pace> pace,
            Optional<Heights> heights,
            Optional<SpeciesGait> gait,
            MovementOptions options) {
        /** The adult's top turn rate in a file that names none, in degrees per tick. */
        public static final double DEFAULT_TURN_RATE = 10;

        /** The turning circle of a file that names none: no limit. */
        public static final double DEFAULT_TURN_RADIUS_BLOCKS = 0;

        /** The curve at the walk of a file that names none: that of its slow turn on the spot. */
        public static final double DEFAULT_WALK_TURN_RADIUS_BLOCKS = 0;

        /** The node cap of a path search in a file that names none. */
        public static final int DEFAULT_PATH_NODE_CAP = 200;

        /** A file with no {@code movement} block: every speed absent, no jump. */
        public static final Movement NONE = new Movement(Optional.empty(), Optional.empty(),
                Optional.empty(), DEFAULT_TURN_RATE, DEFAULT_TURN_RATE, false);

        /** The keys of the {@code movement} block. */
        public static final MapCodec<Movement> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.DOUBLE.optionalFieldOf("walk_speed").forGetter(Movement::walkSpeed),
                        Codec.DOUBLE.optionalFieldOf("run_speed").forGetter(Movement::runSpeed),
                        Codec.DOUBLE.optionalFieldOf("walk_to_run_switch_speed")
                                .forGetter(Movement::walkToRunSwitchSpeed),
                        Codec.DOUBLE.optionalFieldOf("turn_rate_deg_per_tick", DEFAULT_TURN_RATE)
                                .forGetter(Movement::turnRateDegPerTick),
                        Codec.DOUBLE.optionalFieldOf("hatchling_turn_rate_deg_per_tick")
                                .forGetter(Movement::ownHatchlingTurnRate),
                        Codec.BOOL.optionalFieldOf("two_block_jump", false)
                                .forGetter(Movement::twoBlockJump),
                        Codec.DOUBLE
                                .optionalFieldOf("turn_radius_blocks", DEFAULT_TURN_RADIUS_BLOCKS)
                                .forGetter(Movement::turnRadiusBlocks),
                        Codec.DOUBLE
                                .optionalFieldOf("walk_turn_radius_blocks",
                                        DEFAULT_WALK_TURN_RADIUS_BLOCKS)
                                .forGetter(Movement::walkTurnRadiusBlocks),
                        Codec.DOUBLE.optionalFieldOf("adult_step_height_blocks")
                                .forGetter(Movement::adultStepHeightBlocks),
                        WholeNumber.CODEC.optionalFieldOf("path_node_cap", DEFAULT_PATH_NODE_CAP)
                                .forGetter(Movement::pathNodeCap),
                        LeafRule.CODEC.optionalFieldOf("leaves", LeafRule.DEFAULT)
                                .forGetter(Movement::leaves),
                        Codec.BOOL.optionalFieldOf("breaks_logs_on_charge", false)
                                .forGetter(Movement::breaksLogsOnCharge),
                        Pace.CODEC.optionalFieldOf("pace").forGetter(Movement::pace),
                        Heights.CODEC.optionalFieldOf("heights").forGetter(Movement::heights),
                        SpeciesGait.CODEC.optionalFieldOf("gait").forGetter(Movement::gait),
                        MovementOptions.MAP_CODEC.forGetter(Movement::options)
                ).apply(instance, Movement::fromFile));

        /** The {@code movement} block as a JSON object. */
        public static final Codec<Movement> CODEC = MAP_CODEC.codec();

        /** Checks every reference component. */
        public Movement {
            Objects.requireNonNull(walkSpeed, "walkSpeed");
            Objects.requireNonNull(runSpeed, "runSpeed");
            Objects.requireNonNull(walkToRunSwitchSpeed, "walkToRunSwitchSpeed");
            Objects.requireNonNull(adultStepHeightBlocks, "adultStepHeightBlocks");
            Objects.requireNonNull(leaves, "leaves");
            Objects.requireNonNull(pace, "pace");
            Objects.requireNonNull(heights, "heights");
            Objects.requireNonNull(gait, "gait");
            Objects.requireNonNull(options, "options");
        }

        /**
         * A block that names no turning circle, no step height, no node cap, nothing about leaves
         * and logs, no pace, no heights and no gait.
         */
        public Movement(Optional<Double> walkSpeed, Optional<Double> runSpeed,
                        Optional<Double> walkToRunSwitchSpeed, double turnRateDegPerTick,
                        double hatchlingTurnRateDegPerTick, boolean twoBlockJump) {
            this(walkSpeed, runSpeed, walkToRunSwitchSpeed, turnRateDegPerTick,
                    hatchlingTurnRateDegPerTick, twoBlockJump, DEFAULT_TURN_RADIUS_BLOCKS,
                    DEFAULT_WALK_TURN_RADIUS_BLOCKS, Optional.empty(), DEFAULT_PATH_NODE_CAP,
                    LeafRule.DEFAULT, false, Optional.empty(), Optional.empty(), Optional.empty(),
                    MovementOptions.DEFAULT);
        }

        private static Movement fromFile(Optional<Double> walkSpeed, Optional<Double> runSpeed,
                                         Optional<Double> walkToRunSwitchSpeed,
                                         double turnRateDegPerTick,
                                         Optional<Double> hatchlingTurnRate,
                                         boolean twoBlockJump, double turnRadiusBlocks,
                                         double walkTurnRadiusBlocks,
                                         Optional<Double> adultStepHeightBlocks,
                                         int pathNodeCap, LeafRule leaves,
                                         boolean breaksLogsOnCharge, Optional<Pace> pace,
                                         Optional<Heights> heights, Optional<SpeciesGait> gait,
                                         MovementOptions options) {
            return new Movement(walkSpeed, runSpeed, walkToRunSwitchSpeed, turnRateDegPerTick,
                    hatchlingTurnRate.orElse(turnRateDegPerTick), twoBlockJump, turnRadiusBlocks,
                    walkTurnRadiusBlocks, adultStepHeightBlocks, pathNodeCap, leaves,
                    breaksLogsOnCharge, pace, heights, gait, options);
        }

        /** Returns the hatchling rate, or empty when it is the adult rate: a file needs no key. */
        Optional<Double> ownHatchlingTurnRate() {
            return Double.compare(hatchlingTurnRateDegPerTick, turnRateDegPerTick) == 0
                    ? Optional.empty()
                    : Optional.of(hatchlingTurnRateDegPerTick);
        }

        /**
         * Returns the slowest pace of an adult, in blocks per second: that of {@code pace}, else
         * its walk; 0 for a species that names no speed.
         */
        public double ambleSpeed() {
            // Tested first, so that no default is boxed.
            if (pace.isPresent()) {
                return pace.orElseThrow().ambleSpeed();
            }
            return walkSpeed.isPresent() ? walkSpeed.orElseThrow() : 0;
        }

        /**
         * Returns whether an animal with a raised jump gene jumps by it: {@code jumps_with_gene},
         * else {@code two_block_jump}.
         */
        public boolean jumpsWithGene() {
            return options.jumpsWithGene().orElse(twoBlockJump);
        }
    }

    /**
     * The {@code movement.pace} object: the slow end of the range of an adult, whose fast end is
     * {@code run_speed}, and how it turns and changes its speed while it is calm. A hunt and a
     * flight have times of their own ({@link BodyProfile#accelerationTicks}).
     *
     * @param ambleSpeed          {@code amble_speed}: the slowest pace, in blocks per second, below
     *                            the run speed
     * @param calmHalfTurnSeconds {@code calm_half_turn_seconds}: the time of a half turn on the
     *                            smallest circle ({@code turn_radius_blocks}) at the fastest calm
     *                            pace on it. It gives the top turn rate of a calm animal
     * @param speedUpPerSecond    {@code speed_up_per_second}: how much faster the animal gets in a
     *                            second, in blocks per second
     * @param brakePerSecond      {@code brake_per_second}: how much slower it gets in a second, in
     *                            blocks per second
     */
    public record Pace(double ambleSpeed, double calmHalfTurnSeconds, double speedUpPerSecond,
                       double brakePerSecond) {
        /** The keys of the {@code pace} object, for {@link #NESTED_CODECS}. */
        static final MapCodec<Pace> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.DOUBLE.fieldOf("amble_speed").forGetter(Pace::ambleSpeed),
                        Codec.DOUBLE.fieldOf("calm_half_turn_seconds")
                                .forGetter(Pace::calmHalfTurnSeconds),
                        Codec.DOUBLE.fieldOf("speed_up_per_second")
                                .forGetter(Pace::speedUpPerSecond),
                        Codec.DOUBLE.fieldOf("brake_per_second").forGetter(Pace::brakePerSecond)
                ).apply(instance, Pace::new));

        /** The {@code pace} object. */
        public static final Codec<Pace> CODEC = MAP_CODEC.codec();
    }

    /**
     * The {@code movement.heights} object: the free height above the floor that an adult of the
     * base height needs to walk, in blocks.
     *
     * @param walk {@code walk}: upright, with its head and neck
     * @param duck {@code duck}: with the body low, less than {@code walk}; empty for a species that
     *             does not duck
     */
    public record Heights(double walk, Optional<Double> duck) {
        /** The keys of the {@code heights} object, for {@link #NESTED_CODECS}. */
        static final MapCodec<Heights> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.DOUBLE.fieldOf("walk").forGetter(Heights::walk),
                        Codec.DOUBLE.optionalFieldOf("duck").forGetter(Heights::duck)
                ).apply(instance, Heights::new));

        /** The {@code heights} object. */
        public static final Codec<Heights> CODEC = MAP_CODEC.codec();

        /** Checks the reference component. */
        public Heights {
            Objects.requireNonNull(duck, "duck");
        }
    }

    /**
     * Two optional keys of the {@code movement} block. A record of their own, because a record
     * codec takes at most 16 fields; in the file they lie flat in the block.
     *
     * @param gaitByModel   {@code gait_by_model}: the gait of each model that does not step as the
     *                      model of the species does, by the name of the model, such as
     *                      {@code velociraptor_sorna}; empty when the key is absent
     * @param jumpsWithGene {@code jumps_with_gene}: whether an animal with a raised jump gene jumps
     *                      by it; empty for a file with no key ({@link Movement#jumpsWithGene})
     */
    public record MovementOptions(
            Map<String, SpeciesGait> gaitByModel, Optional<Boolean> jumpsWithGene) {
        /** A block that names neither of the two keys. */
        public static final MovementOptions DEFAULT =
                new MovementOptions(Map.of(), Optional.empty());

        /** The two keys, for {@link Movement#MAP_CODEC}. */
        static final MapCodec<MovementOptions> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.unboundedMap(Codec.STRING, SpeciesGait.CODEC)
                                .optionalFieldOf("gait_by_model", Map.of())
                                .forGetter(MovementOptions::gaitByModel),
                        Codec.BOOL.optionalFieldOf("jumps_with_gene")
                                .forGetter(MovementOptions::jumpsWithGene)
                ).apply(instance, MovementOptions::new));

        /** Copies the map and checks both components. */
        public MovementOptions {
            gaitByModel = Map.copyOf(gaitByModel);
            Objects.requireNonNull(jumpsWithGene, "jumpsWithGene");
        }
    }

    /** The shell data common to a species record and its client projection. */
    public interface EggAppearance {
        /** Returns the model named in the file, if any. */
        Optional<Identifier> eggModel();

        /** Returns the shell tint in RGB. */
        int eggTint();

        /** Returns the shell size relative to the model. */
        float eggScale();

        /** Returns the shell model to draw, including the default for an unnamed model. */
        default Identifier resolvedEggModel() {
            return EggModels.orDefault(eggModel());
        }
    }

    /**
     * The {@code look} block, optional: the egg model, the skin sets, the natural colour
     * palettes, the spread of the colours that they roll, the layers whose colours belong together
     * ({@link ColourUnits} reads these two lists), and the named variants.
     *
     * @param eggModel {@code egg_model}: the species' egg model
     * @param eggTint  the shell tint in RGB, white when {@code egg_tint} is absent
     * @param variants {@code variants}; empty when the key is absent
     * @param palettes {@code palettes}: the natural colours of each colour layer that the hatch
     *                 rolls ({@link CloneRoll}), one entry per layer; empty when the key is absent
     * @param colourRange {@code colour_range}: how far each rolled colour lies from its layer's
     *                    centre ({@link Palette.Layer#centre}), as a factor from 0 to 3: below 1
     *                    narrows the species' colours, above 1 widens them;
     *                    {@link #DEFAULT_COLOUR_RANGE} when the key is absent
     * @param colourFamilies {@code colour_families}: the layers that often hatch in a colour near
     *                       their lead's; empty when the key is absent, and {@link ColourUnits}
     *                       then makes one family of the body layer and the others (D925)
     * @param colourLinks {@code colour_links}: the layers that always follow another layer's
     *                    colour; empty when the key is absent
     * @param namedVariants {@code named_variants}: the variants with a name and genes of their own
     *                      (D800); empty when the key is absent
     * @param eggScale the size of the shell in the world and in the printer
     */
    public record Look(Optional<Identifier> eggModel, int eggTint, List<Variant> variants,
                       List<Palette.Layer> palettes, double colourRange,
                       List<ColourFamily> colourFamilies, List<ColourLink> colourLinks,
                       List<NamedVariant> namedVariants, float eggScale) implements EggAppearance {
        /** The smallest and largest shells that a species file can request. */
        static final float MIN_EGG_SCALE = 0.5F;
        static final float MAX_EGG_SCALE = 2F;

        /** The original size of a shell when the species gives no scale. */
        public static final float DEFAULT_EGG_SCALE = 1F;

        /** The most {@code variants} entries of one species. */
        public static final int MAX_VARIANTS = 16;

        /** The factor of a file that names none: the rolled colours stay as they are. */
        public static final double DEFAULT_COLOUR_RANGE = 1.0;

        /** A file with no {@code look} block: no egg model, no variant, no palette. */
        public static final Look NONE = new Look(Optional.empty(), List.of(), List.of());

        /**
         * The keys of the {@code look} block. The palette list holds at most one entry per layer
         * colour that a genome can hold ({@link DinoData#MAX_LAYER_COLOURS}); the two variant lists
         * are bounded because the Edit tab's view sends them.
         */
        public static final MapCodec<Look> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Identifier.CODEC.optionalFieldOf("egg_model").forGetter(Look::eggModel),
                        ExtraCodecs.STRING_RGB_COLOR.xmap(ARGB::transparent, ARGB::opaque)
                                .optionalFieldOf("egg_tint", LayerColour.MAX_RGB)
                                .forGetter(Look::eggTint),
                        Variant.CODEC.sizeLimitedListOf(MAX_VARIANTS)
                                .optionalFieldOf("variants", List.of())
                                .forGetter(Look::variants),
                        Palette.Layer.CODEC.sizeLimitedListOf(DinoData.MAX_LAYER_COLOURS)
                                .optionalFieldOf("palettes", List.of())
                                .forGetter(Look::palettes),
                        Codec.DOUBLE.optionalFieldOf("colour_range", DEFAULT_COLOUR_RANGE)
                                .forGetter(Look::colourRange),
                        ColourFamily.CODEC.listOf().optionalFieldOf("colour_families", List.of())
                                .forGetter(Look::colourFamilies),
                        ColourLink.CODEC.listOf().optionalFieldOf("colour_links", List.of())
                                .forGetter(Look::colourLinks),
                        NamedVariant.CODEC.sizeLimitedListOf(NamedVariant.MAX_PER_SPECIES)
                                .optionalFieldOf("named_variants", List.of())
                                .forGetter(Look::namedVariants),
                        Codec.FLOAT.optionalFieldOf("egg_scale", DEFAULT_EGG_SCALE)
                                .forGetter(Look::eggScale)
                ).apply(instance, Look::new));

        /** The {@code look} block as a JSON object. */
        public static final Codec<Look> CODEC = MAP_CODEC.codec();

        /** Checks the egg model and copies the lists. */
        public Look {
            Objects.requireNonNull(eggModel, "eggModel");
            variants = List.copyOf(Objects.requireNonNull(variants, "variants"));
            palettes = List.copyOf(Objects.requireNonNull(palettes, "palettes"));
            colourFamilies =
                    List.copyOf(Objects.requireNonNull(colourFamilies, "colourFamilies"));
            colourLinks = List.copyOf(Objects.requireNonNull(colourLinks, "colourLinks"));
            namedVariants = List.copyOf(Objects.requireNonNull(namedVariants, "namedVariants"));
        }

        /** A block that keeps the original shell size. */
        public Look(Optional<Identifier> eggModel, int eggTint, List<Variant> variants,
                    List<Palette.Layer> palettes, double colourRange,
                    List<ColourFamily> colourFamilies, List<ColourLink> colourLinks,
                    List<NamedVariant> namedVariants) {
            this(eggModel, eggTint, variants, palettes, colourRange, colourFamilies, colourLinks,
                    namedVariants, DEFAULT_EGG_SCALE);
        }

        /** A block that names no {@code named_variants}. */
        public Look(Optional<Identifier> eggModel, int eggTint, List<Variant> variants,
                    List<Palette.Layer> palettes, double colourRange,
                    List<ColourFamily> colourFamilies, List<ColourLink> colourLinks) {
            this(eggModel, eggTint, variants, palettes, colourRange, colourFamilies, colourLinks,
                    List.of());
        }

        /** A block that names no {@code colour_families} and no {@code colour_links}. */
        public Look(Optional<Identifier> eggModel, int eggTint, List<Variant> variants,
                    List<Palette.Layer> palettes, double colourRange) {
            this(eggModel, eggTint, variants, palettes, colourRange, List.of(), List.of());
        }

        /** A block that names no {@code egg_tint} and no {@code colour_range}. */
        public Look(Optional<Identifier> eggModel, List<Variant> variants,
                    List<Palette.Layer> palettes) {
            this(eggModel, LayerColour.MAX_RGB, variants, palettes, DEFAULT_COLOUR_RANGE);
        }

        /**
         * Returns the block with each palette of a layer one time
         * ({@link Palette.Layer#withoutRepeats}); this block itself when no palette repeats.
         */
        public Look withoutRepeats() {
            List<Palette.Layer> single =
                    palettes.stream().map(Palette.Layer::withoutRepeats).toList();
            if (single.equals(palettes)) {
                return this;
            }
            return new Look(eggModel, eggTint, variants, single, colourRange, colourFamilies,
                    colourLinks, namedVariants, eggScale);
        }

        /**
         * Returns the block with {@code newNamedVariants} as its named variants.
         *
         * @param newNamedVariants the {@code named_variants} entries, in file order
         */
        public Look withNamedVariants(List<NamedVariant> newNamedVariants) {
            return new Look(eggModel, eggTint, variants, palettes, colourRange, colourFamilies,
                    colourLinks, newNamedVariants, eggScale);
        }

        /**
         * Returns the block with {@code newVariants} as its skin sets.
         *
         * @param newVariants the {@code variants} entries, in file order
         */
        public Look withVariants(List<Variant> newVariants) {
            return new Look(eggModel, eggTint, newVariants, palettes, colourRange, colourFamilies,
                    colourLinks, namedVariants, eggScale);
        }
    }

    /**
     * One skin set of the species: an entry of {@code look.variants}. {@link SkinSets} makes the
     * set that the game uses from it. Each text has at most {@link VariantLayer#MAX_ID_LENGTH}
     * characters, and the id and the texture folder at least 1: the empty id is the base set.
     * {@link SpeciesValidation#variantBreaks} has the rules that the codec does not check.
     *
     * @param id          {@code id}: the name of the set
     * @param textureSet  {@code texture_set}: the texture folder of the set
     * @param biomeGroups {@code biome_groups}: the names of the biome groups whose fossils give the
     *                    set; empty when the key is absent. The older key {@code biome_group} holds
     *                    one name, which counts as one more entry of the list
     * @param model       {@code model}: the model of the set; empty when it draws on the model of
     *                    the species
     * @param maleColourStrength {@code male_colour_strength}: how strong the colours of a male are,
     *                    0.1 to 1; {@link SkinSet#FULL_COLOUR_STRENGTH} when the key is absent
     * @param overrides   {@code overrides}: the size, movement and body values that the set has for
     *                    itself; {@link SkinProfile.Overrides#NONE} when the key is absent
     */
    public record Variant(String id, String textureSet, List<String> biomeGroups,
                          Optional<SkinModel> model, double maleColourStrength,
                          SkinProfile.Overrides overrides) {
        private static final Codec<String> BIOME_GROUP =
                Codec.sizeLimitedString(VariantLayer.MAX_ID_LENGTH);

        /** The keys of one {@code variants} entry, for {@link SpeciesData#NESTED_CODECS}. */
        static final MapCodec<Variant> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        VariantLayer.ID.fieldOf("id").forGetter(Variant::id),
                        VariantLayer.ID.fieldOf("texture_set").forGetter(Variant::textureSet),
                        BIOME_GROUP.listOf().optionalFieldOf("biome_groups", List.of())
                                .forGetter(Variant::biomeGroups),
                        // The older key is read only: every record writes the list.
                        BIOME_GROUP.optionalFieldOf("biome_group")
                                .forGetter(_ -> Optional.empty()),
                        SkinModel.CODEC.optionalFieldOf("model").forGetter(Variant::model),
                        Codec.DOUBLE.optionalFieldOf("male_colour_strength",
                                        SkinSet.FULL_COLOUR_STRENGTH)
                                .forGetter(Variant::maleColourStrength),
                        SkinProfile.Overrides.CODEC
                                .optionalFieldOf("overrides", SkinProfile.Overrides.NONE)
                                .forGetter(Variant::overrides)
                ).apply(instance, Variant::fromFile));

        /** One entry of the {@code variants} list. */
        public static final Codec<Variant> CODEC = MAP_CODEC.codec();

        /** Checks every component and copies the biome groups. */
        public Variant {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(textureSet, "textureSet");
            biomeGroups = List.copyOf(Objects.requireNonNull(biomeGroups, "biomeGroups"));
            Objects.requireNonNull(model, "model");
            Objects.requireNonNull(overrides, "overrides");
        }

        /**
         * A set with no model and no value of its own.
         *
         * @param id         the name of the set
         * @param biomeGroup the one biome group of the set; empty for none
         * @param textureSet the texture folder of the set
         */
        public Variant(String id, String biomeGroup, String textureSet) {
            this(id, textureSet, biomeGroup.isEmpty() ? List.of() : List.of(biomeGroup),
                    Optional.empty(), SkinSet.FULL_COLOUR_STRENGTH, SkinProfile.Overrides.NONE);
        }

        private static Variant fromFile(String id, String textureSet, List<String> biomeGroups,
                                        Optional<String> biomeGroup, Optional<SkinModel> model,
                                        double maleColourStrength,
                                        SkinProfile.Overrides overrides) {
            List<String> groups = Stream.concat(biomeGroups.stream(), biomeGroup.stream()).toList();
            return new Variant(id, textureSet, groups, model, maleColourStrength, overrides);
        }

        /**
         * Returns the entry with {@code newOverrides} as the values of its own.
         *
         * @param newOverrides the size, movement and body values of the set
         */
        public Variant withOverrides(SkinProfile.Overrides newOverrides) {
            return new Variant(id, textureSet, biomeGroups, model, maleColourStrength,
                    newOverrides);
        }
    }

    /**
     * One colour family of the species (D718): a lead layer, and the layers that a lab clone often
     * hatches in a colour near the lead's. It holds in every variant and sex that has the lead.
     * {@link SpeciesValidation} checks the names and the ranges.
     *
     * @param lead    {@code lead}: the name of the lead layer
     * @param members {@code members}: the names of the layers that follow it, at least one
     * @param chance  {@code chance}: the chance, 0 to 1, that a member matches the lead; absent for
     *                the config's {@code colors.family_chance}
     * @param hueSpan {@code hue_span}: how far in degrees, 0 to 180 each way, the hue of a match
     *                can be from the lead's; absent for the config's {@code colors.family_hue_span}
     */
    public record ColourFamily(String lead, List<String> members, Optional<Double> chance,
                               Optional<Integer> hueSpan) {
        /** The keys of one {@code colour_families} entry, for {@link SpeciesData#NESTED_CODECS}. */
        static final MapCodec<ColourFamily> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        VariantLayer.ID.fieldOf("lead").forGetter(ColourFamily::lead),
                        VariantLayer.ID.listOf().fieldOf("members")
                                .forGetter(ColourFamily::members),
                        Codec.DOUBLE.optionalFieldOf("chance").forGetter(ColourFamily::chance),
                        WholeNumber.CODEC.optionalFieldOf("hue_span")
                                .forGetter(ColourFamily::hueSpan)
                ).apply(instance, ColourFamily::new));

        /** One entry of the {@code colour_families} list. */
        public static final Codec<ColourFamily> CODEC = MAP_CODEC.codec();

        /** Checks every component and copies the member list. */
        public ColourFamily {
            Objects.requireNonNull(lead, "lead");
            members = List.copyOf(Objects.requireNonNull(members, "members"));
            Objects.requireNonNull(chance, "chance");
            Objects.requireNonNull(hueSpan, "hueSpan");
        }
    }

    /**
     * Two linked colour layers (D796): the follower always hatches in a colour near its lead's, and
     * moves with the lead on an edit. The link holds in every variant and sex that has both layers.
     * {@link SpeciesValidation} checks the names.
     *
     * @param lead     {@code lead}: the name of the layer that the follower follows
     * @param follower {@code follower}: the name of the following layer
     */
    public record ColourLink(String lead, String follower) {
        /** The keys of one {@code colour_links} entry, for {@link SpeciesData#NESTED_CODECS}. */
        static final MapCodec<ColourLink> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        VariantLayer.ID.fieldOf("lead").forGetter(ColourLink::lead),
                        VariantLayer.ID.fieldOf("follower").forGetter(ColourLink::follower)
                ).apply(instance, ColourLink::new));

        /** One entry of the {@code colour_links} list. */
        public static final Codec<ColourLink> CODEC = MAP_CODEC.codec();

        /** Checks every component. */
        public ColourLink {
            Objects.requireNonNull(lead, "lead");
            Objects.requireNonNull(follower, "follower");
        }
    }

    /**
     * The {@code diet} block: what the species eats and hunts.
     *
     * @param diet            {@code diet}: the diet id
     * @param preyPreferences {@code prey_preferences}: prey clade to weight; empty when the key is
     *                        absent
     * @param avoids          {@code avoids}: the clades that the species hunts only when it
     *                        starves; empty when the key is absent
     * @param neverAttacks    {@code never_attacks}: the clades that the species never hunts; empty
     *                        when the key is absent
     */
    public record Diet(Identifier diet, Map<String, Double> preyPreferences, List<String> avoids,
                       List<String> neverAttacks) {
        /** The keys of the {@code diet} block. */
        public static final MapCodec<Diet> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Identifier.CODEC.fieldOf("diet").forGetter(Diet::diet),
                        Codec.unboundedMap(Codec.STRING, Codec.DOUBLE)
                                .optionalFieldOf("prey_preferences", Map.of())
                                .forGetter(Diet::preyPreferences),
                        Codec.STRING.listOf().optionalFieldOf("avoids", List.of())
                                .forGetter(Diet::avoids),
                        Codec.STRING.listOf().optionalFieldOf("never_attacks", List.of())
                                .forGetter(Diet::neverAttacks)
                ).apply(instance, Diet::new));

        /** The {@code diet} block as a JSON object. */
        public static final Codec<Diet> CODEC = MAP_CODEC.codec();

        /** Checks the diet id and copies the three prey lists. */
        public Diet {
            Objects.requireNonNull(diet, "diet");
            preyPreferences = Map.copyOf(
                    Objects.requireNonNull(preyPreferences, "preyPreferences"));
            avoids = List.copyOf(Objects.requireNonNull(avoids, "avoids"));
            neverAttacks = List.copyOf(Objects.requireNonNull(neverAttacks, "neverAttacks"));
        }
    }

    /**
     * The {@code fossil} block: where the species' fossils generate.
     *
     * @param period      {@code period}: the geological period, a key of the
     *                    {@code fossils.periods} config
     * @param depthMin    {@code depth_min}: the lowest fossil y; absent with {@code depthMax} for
     *                    the period's band
     * @param depthMax    {@code depth_max}: the highest fossil y
     * @param biomes      {@code biomes}: biome group to the species' share of fossil ore there, in
     *                    percent
     * @param fossilSet   {@code fossil_set}: the fossil piece set
     * @param amberWeight {@code amber_weight}
     */
    public record Fossil(
            String period,
            Optional<Integer> depthMin,
            Optional<Integer> depthMax,
            Map<String, Integer> biomes,
            Optional<String> fossilSet,
            Optional<Double> amberWeight) {
        /** The keys of the {@code fossil} block. */
        public static final MapCodec<Fossil> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.STRING.fieldOf("period").forGetter(Fossil::period),
                        WholeNumber.CODEC.optionalFieldOf("depth_min")
                                .forGetter(Fossil::depthMin),
                        WholeNumber.CODEC.optionalFieldOf("depth_max")
                                .forGetter(Fossil::depthMax),
                        Codec.unboundedMap(Codec.STRING, WholeNumber.CODEC).fieldOf("biomes")
                                .forGetter(Fossil::biomes),
                        Codec.STRING.optionalFieldOf("fossil_set").forGetter(Fossil::fossilSet),
                        Codec.DOUBLE.optionalFieldOf("amber_weight").forGetter(Fossil::amberWeight)
                ).apply(instance, Fossil::new));

        /** The {@code fossil} block as a JSON object. */
        public static final Codec<Fossil> CODEC = MAP_CODEC.codec();

        /** Checks every reference component and copies the biome map. */
        public Fossil {
            Objects.requireNonNull(period, "period");
            Objects.requireNonNull(depthMin, "depthMin");
            Objects.requireNonNull(depthMax, "depthMax");
            biomes = Map.copyOf(Objects.requireNonNull(biomes, "biomes"));
            Objects.requireNonNull(fossilSet, "fossilSet");
            Objects.requireNonNull(amberWeight, "amberWeight");
        }
    }

    /**
     * The {@code carried_over} block: values of the 1.20.1 species configs, under their old keys,
     * until later packages replace them, and the pace of hunger and thirst.
     *
     * @param eatRatePerDay         {@code eat_rate_per_day}: the hunger steps of a day
     * @param drinkRatePerDay       {@code drink_rate_per_day}: the thirst steps of a day
     * @param hungerDrainDays       {@code hunger_drain_days}: the days in which the steps empty a
     *                              full hunger bar
     * @param thirstDrainDays       {@code thirst_drain_days}: the same for the thirst bar
     * @param staminaDrainPerSecond {@code stamina_drain_per_second}
     * @param uncomfortableThreshold {@code uncomfortable_threshold}: below this share of its thirst
     *                              bar an animal looks for water
     * @param rageThreshold         {@code rage_threshold}
     * @param canFormGroup          {@code can_form_group}
     * @param maxSocialNeed         {@code max_social_need}
     * @param tamingTrustThreshold  {@code taming_trust_threshold}
     * @param visionQuality         {@code vision_quality}
     * @param aggressionLevel       {@code aggression_level}
     * @param intelligence          {@code intelligence}
     * @param fertilityChance       {@code fertility_chance}
     * @param immunity              {@code immunity}
     */
    public record CarriedOver(
            double eatRatePerDay,
            double drinkRatePerDay,
            double hungerDrainDays,
            double thirstDrainDays,
            double staminaDrainPerSecond,
            double uncomfortableThreshold,
            double rageThreshold,
            boolean canFormGroup,
            double maxSocialNeed,
            double tamingTrustThreshold,
            double visionQuality,
            double aggressionLevel,
            double intelligence,
            double fertilityChance,
            double immunity) {
        /** The keys of the {@code carried_over} block. */
        public static final MapCodec<CarriedOver> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.DOUBLE.fieldOf("eat_rate_per_day")
                                .forGetter(CarriedOver::eatRatePerDay),
                        Codec.DOUBLE.fieldOf("drink_rate_per_day")
                                .forGetter(CarriedOver::drinkRatePerDay),
                        Codec.DOUBLE.fieldOf("hunger_drain_days")
                                .forGetter(CarriedOver::hungerDrainDays),
                        Codec.DOUBLE.fieldOf("thirst_drain_days")
                                .forGetter(CarriedOver::thirstDrainDays),
                        Codec.DOUBLE.fieldOf("stamina_drain_per_second")
                                .forGetter(CarriedOver::staminaDrainPerSecond),
                        Codec.DOUBLE.fieldOf("uncomfortable_threshold")
                                .forGetter(CarriedOver::uncomfortableThreshold),
                        Codec.DOUBLE.fieldOf("rage_threshold")
                                .forGetter(CarriedOver::rageThreshold),
                        Codec.BOOL.fieldOf("can_form_group").forGetter(CarriedOver::canFormGroup),
                        Codec.DOUBLE.fieldOf("max_social_need")
                                .forGetter(CarriedOver::maxSocialNeed),
                        Codec.DOUBLE.fieldOf("taming_trust_threshold")
                                .forGetter(CarriedOver::tamingTrustThreshold),
                        Codec.DOUBLE.fieldOf("vision_quality")
                                .forGetter(CarriedOver::visionQuality),
                        Codec.DOUBLE.fieldOf("aggression_level")
                                .forGetter(CarriedOver::aggressionLevel),
                        Codec.DOUBLE.fieldOf("intelligence").forGetter(CarriedOver::intelligence),
                        Codec.DOUBLE.fieldOf("fertility_chance")
                                .forGetter(CarriedOver::fertilityChance),
                        Codec.DOUBLE.fieldOf("immunity").forGetter(CarriedOver::immunity)
                ).apply(instance, CarriedOver::new));

        /** The {@code carried_over} block as a JSON object. */
        public static final Codec<CarriedOver> CODEC = MAP_CODEC.codec();
    }

    /**
     * The {@code body} block, optional: the weight class of the species, the values of the class
     * that the species replaces with its own ({@link BodyProfile#of} joins the two), and the
     * measures of its body.
     *
     * @param weightClass       {@code weight_class}: a class name of the weight class file
     * @param adultMassKg       {@code adult_mass_kg}: the adult mass; absent for the class value
     * @param accelerationTicks {@code acceleration_ticks}: ticks from rest to full speed; absent
     *                          for the class value
     * @param wadeShare         {@code wade_share}: the share of the body height that is under water
     *                          when the animal starts to swim; absent for the class value
     * @param waterline         {@code waterline}: the share of the body height under water while
     *                          the animal floats; absent for the class value
     * @param spine             {@code spine}: the reaches and the trunk of an adult; absent when
     *                          the species has only its box ({@link BodySpine#ofBox})
     */
    public record Body(
            String weightClass,
            Optional<Double> adultMassKg,
            Optional<Integer> accelerationTicks,
            Optional<Double> wadeShare,
            Optional<Double> waterline,
            Optional<BodySpine> spine) {
        /** The keys of the {@code body} block. */
        public static final MapCodec<Body> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.STRING.fieldOf("weight_class").forGetter(Body::weightClass),
                        Codec.DOUBLE.optionalFieldOf("adult_mass_kg").forGetter(Body::adultMassKg),
                        WholeNumber.CODEC.optionalFieldOf("acceleration_ticks")
                                .forGetter(Body::accelerationTicks),
                        Codec.DOUBLE.optionalFieldOf("wade_share").forGetter(Body::wadeShare),
                        Codec.DOUBLE.optionalFieldOf("waterline").forGetter(Body::waterline),
                        BodySpine.CODEC.optionalFieldOf("spine").forGetter(Body::spine)
                ).apply(instance, Body::new));

        /** The {@code body} block as a JSON object. */
        public static final Codec<Body> CODEC = MAP_CODEC.codec();

        /** Checks every component. */
        public Body {
            Objects.requireNonNull(weightClass, "weightClass");
            Objects.requireNonNull(adultMassKg, "adultMassKg");
            Objects.requireNonNull(accelerationTicks, "accelerationTicks");
            Objects.requireNonNull(wadeShare, "wadeShare");
            Objects.requireNonNull(waterline, "waterline");
            Objects.requireNonNull(spine, "spine");
        }

        /** A block that names no {@code spine}. */
        public Body(String weightClass, Optional<Double> adultMassKg,
                    Optional<Integer> accelerationTicks, Optional<Double> wadeShare,
                    Optional<Double> waterline) {
            this(weightClass, adultMassKg, accelerationTicks, wadeShare, waterline,
                    Optional.empty());
        }
    }

    /**
     * The {@code mouth} block, optional.
     *
     * @param spitOpening {@code spit_opening}: where the spit leaves the mouth; empty when the key
     *                    is absent
     */
    public record Mouth(Optional<SpitOpening> spitOpening) {
        /** A file with no {@code mouth} block. */
        public static final Mouth NONE = new Mouth(Optional.empty());

        /** The keys of the {@code mouth} block. */
        public static final MapCodec<Mouth> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        SpitOpening.CODEC.optionalFieldOf("spit_opening")
                                .forGetter(Mouth::spitOpening)
                ).apply(instance, Mouth::new));

        /** The {@code mouth} block as a JSON object. */
        public static final Codec<Mouth> CODEC = MAP_CODEC.codec();

        /** Checks the opening. */
        public Mouth {
            Objects.requireNonNull(spitOpening, "spitOpening");
        }
    }

    /**
     * The point where the spit leaves the mouth, in blocks from the feet of an adult of the
     * species' base height.
     *
     * @param side    {@code side}: toward the animal's right; negative for its left
     * @param up      {@code up}: up from the feet
     * @param forward {@code forward}: ahead of the feet
     */
    public record SpitOpening(double side, double up, double forward) {
        /**
         * The keys of the {@code spit_opening} object, for {@link SpeciesData#NESTED_CODECS}.
         */
        static final MapCodec<SpitOpening> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        Codec.DOUBLE.fieldOf("side").forGetter(SpitOpening::side),
                        Codec.DOUBLE.fieldOf("up").forGetter(SpitOpening::up),
                        Codec.DOUBLE.fieldOf("forward").forGetter(SpitOpening::forward)
                ).apply(instance, SpitOpening::new));

        /** The {@code spit_opening} object. */
        public static final Codec<SpitOpening> CODEC = MAP_CODEC.codec();
    }

    /**
     * The {@code eyeshine} block, optional: the eyes of the species shine in the dark, as those of
     * a spider do (D812).
     *
     * @param colour {@code colour}: the colour of the iris in the dark, as 0xRRGGBB
     * @param pupil  {@code pupil}: how bright the pupil is, 0 to 1 of that colour;
     *               {@link #DEFAULT_PUPIL} when the key is absent
     */
    public record Eyeshine(int colour, double pupil) {
        /** The pupil of a file that names none. */
        public static final double DEFAULT_PUPIL = 0.55;

        /** The keys of the {@code eyeshine} block. */
        public static final MapCodec<Eyeshine> MAP_CODEC = RecordCodecBuilder.mapCodec(
                instance -> instance.group(
                        ExtraCodecs.STRING_RGB_COLOR.xmap(ARGB::transparent, ARGB::opaque)
                                .fieldOf("colour").forGetter(Eyeshine::colour),
                        Codec.DOUBLE.optionalFieldOf("pupil", DEFAULT_PUPIL)
                                .forGetter(Eyeshine::pupil)
                ).apply(instance, Eyeshine::new));

        /** The {@code eyeshine} block as a JSON object. */
        public static final Codec<Eyeshine> CODEC = MAP_CODEC.codec();
    }
}
