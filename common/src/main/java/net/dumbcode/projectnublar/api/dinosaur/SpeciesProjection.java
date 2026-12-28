package net.dumbcode.projectnublar.api.dinosaur;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
import net.dumbcode.projectnublar.api.util.BoundedText;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The part of one species record that a client needs (engineering backlog M0.B00 "Species data"),
 * sent by the server in {@code SpeciesSyncPayload}. The species name does not travel: the client
 * takes it from the entity type's translation key.
 *
 * <p>The medians are the {@code median} of each {@code look.palettes} entry that names one: the
 * recolour of a hatched clone's layers (F1.5 Task 8c, D587) moves each texel by the rolled colour
 * minus its layer's median, and a client of a dedicated server has no species record to read it
 * from. Each entry also carries the painted colour of its layer ({@link #paintedOf}, F1.5b): the
 * look of a layer with no colour, which a tint strength of 0 % goes back to.
 *
 * <p>The growth days, the two turn rates and the adult mass are what a client needs for the growth
 * fraction, the body turn and the push share of an animal (F2.1).
 *
 * <p>The skin sets give a client the look, the height, the speeds and the turn rates of an animal
 * of each set, and the colour of the eyes in the dark ({@link SkinData}). The size weights give the
 * previews of the Sequencer the larger sex of a species. The idle habits say how often a standing
 * animal acts: each client picks the acts itself.
 *
 * <p>Every text has a bound in UTF-8 bytes ({@link #MAX_TYPE_BYTES} and the constants beside it).
 * The codec refuses a longer one on both sides.
 *
 * <p>Immutable.
 *
 * @param entityType       the id of the species' entity type
 * @param baseHeightBlocks {@code growth.base_height_blocks} of the species record: the adult body
 *                         height, in blocks
 * @param period           {@code fossil.period} of the species record: the geological period
 *                         word, such as {@code cretaceous}, that the Sequencer's info card shows
 * @param layers           every palette entry in file order, including entries without a median,
 *                         at most {@link #MAX_MEDIANS}
 * @param eggModel         the optional shell model named by the species
 * @param eggTint          the shell colour as 0xRRGGBB
 * @param labHatchSuccess  the chance that a printed egg hatches
 * @param growthDays       {@code growth.growth_days}: the in-game days from hatch to full size
 * @param turnRateDegPerTick the top turn rate of an adult, in degrees per tick
 * @param hatchlingTurnRateDegPerTick the top turn rate at hatch, in degrees per tick
 * @param adultMassKg      the mass of an adult of the base height, in kilograms
 * @param eggScale         the shell scale for placed eggs and the printer
 * @param skins            the skin sets, the base set first, and the eyeshine
 * @param genderSizeWeights {@code growth.gender_size_weights} of the species record; empty when both
 *                         sexes have one size
 * @param idle             {@code behaviour.idle} of the species record
 */
public record SpeciesProjection(Identifier entityType, float baseHeightBlocks, String period,
                                List<LayerMedian> layers, Optional<Identifier> eggModel,
                                int eggTint, double labHatchSuccess, int growthDays,
                                float turnRateDegPerTick, float hatchlingTurnRateDegPerTick,
                                float adultMassKg, float eggScale, SkinData skins,
                                Optional<SpeciesData.GenderSizeWeights> genderSizeWeights,
                                IdleHabits idle)
        implements SpeciesData.EggAppearance {
    /** The most UTF-8 bytes of the entity type id. */
    public static final int MAX_TYPE_BYTES = 64;

    /** The most UTF-8 bytes of the period. */
    public static final int MAX_PERIOD_BYTES = 32;

    /** The most UTF-8 bytes of a variant id. */
    public static final int MAX_VARIANT_BYTES = 32;

    /** The most UTF-8 bytes of a layer name. */
    public static final int MAX_LAYER_BYTES = 64;

    /** The most UTF-8 bytes of the egg model's id. */
    public static final int MAX_EGG_MODEL_BYTES = 64;

    /** The most skin sets that a species file may list; the base set comes on top of them. */
    public static final int MAX_VARIANTS = SpeciesData.Look.MAX_VARIANTS;

    /** The most medians of one projection: the most {@code look.palettes} entries of a species. */
    public static final int MAX_MEDIANS = DinoData.MAX_LAYER_COLOURS;

    /**
     * Every value but the skin sets, the size weights and the idle habits: a composite codec has
     * room for 12.
     */
    private static final StreamCodec<ByteBuf, SpeciesProjection> WITH_NO_SKIN_SETS =
            StreamCodec.composite(
                    id(MAX_TYPE_BYTES), SpeciesProjection::entityType,
                    ByteBufCodecs.FLOAT, SpeciesProjection::baseHeightBlocks,
                    BoundedText.utf8(MAX_PERIOD_BYTES), SpeciesProjection::period,
                    LayerMedian.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_MEDIANS)),
                    SpeciesProjection::layers,
                    ByteBufCodecs.optional(id(MAX_EGG_MODEL_BYTES)), SpeciesProjection::eggModel,
                    ByteBufCodecs.INT, SpeciesProjection::eggTint,
                    ByteBufCodecs.DOUBLE, SpeciesProjection::labHatchSuccess,
                    ByteBufCodecs.VAR_INT, SpeciesProjection::growthDays,
                    ByteBufCodecs.FLOAT, SpeciesProjection::turnRateDegPerTick,
                    ByteBufCodecs.FLOAT, SpeciesProjection::hatchlingTurnRateDegPerTick,
                    ByteBufCodecs.FLOAT, SpeciesProjection::adultMassKg,
                    ByteBufCodecs.FLOAT, SpeciesProjection::eggScale,
                    SpeciesProjection::new);

    /** The weight of the males and the one of the females, as doubles. */
    private static final StreamCodec<ByteBuf, SpeciesData.GenderSizeWeights> SIZE_WEIGHTS =
            StreamCodec.composite(
                    ByteBufCodecs.DOUBLE, SpeciesData.GenderSizeWeights::male,
                    ByteBufCodecs.DOUBLE, SpeciesData.GenderSizeWeights::female,
                    SpeciesData.GenderSizeWeights::new);

    /**
     * The entity type id, the height as a 4-byte float, the period, then the layers, optional egg
     * model, RGB integer, lab hatch probability as a double, the growth days as a var-int, the two
     * turn rates, the adult mass and the egg scale as 4-byte floats, the {@link SkinData}, the
     * optional size weights as two doubles, and the {@link IdleHabits}. The decode refuses more
     * than {@link #MAX_MEDIANS} layers and a text over its byte bound before it reads them, and
     * size weights and idle habits that no species file may have.
     */
    public static final StreamCodec<ByteBuf, SpeciesProjection> STREAM_CODEC =
            StreamCodec.composite(
                    WITH_NO_SKIN_SETS, projection -> projection,
                    SkinData.STREAM_CODEC, SpeciesProjection::skins,
                    ByteBufCodecs.optional(SIZE_WEIGHTS), SpeciesProjection::genderSizeWeights,
                    IdleHabits.STREAM_CODEC, SpeciesProjection::idle,
                    SpeciesProjection::withDecodedSkins);

    /**
     * Copies the layer entries and checks the projection.
     *
     * @throws NullPointerException     if a component or a layer entry is null
     * @throws IllegalArgumentException for too many layers or an invalid egg scale
     */
    public SpeciesProjection {
        layers = List.copyOf(layers);
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(period, "period");
        Objects.requireNonNull(eggModel, "eggModel");
        Objects.requireNonNull(skins, "skins");
        Objects.requireNonNull(genderSizeWeights, "genderSizeWeights");
        Objects.requireNonNull(idle, "idle");
        if (!(eggScale >= SpeciesData.Look.MIN_EGG_SCALE
                && eggScale <= SpeciesData.Look.MAX_EGG_SCALE)) {
            throw new IllegalArgumentException("Invalid egg scale " + eggScale);
        }
        if (layers.size() > MAX_MEDIANS) {
            throw new IllegalArgumentException(
                    "At most " + MAX_MEDIANS + " layers, not " + layers.size());
        }
    }

    /**
     * A projection of a species with sexes of one size, an egg of the original size and the default
     * idle habits.
     */
    public SpeciesProjection(Identifier entityType, float baseHeightBlocks, String period,
                             List<LayerMedian> layers, Optional<Identifier> eggModel, int eggTint,
                             double labHatchSuccess, int growthDays, float turnRateDegPerTick,
                             float hatchlingTurnRateDegPerTick, float adultMassKg, SkinData skins) {
        this(entityType, baseHeightBlocks, period, layers, eggModel, eggTint, labHatchSuccess,
                growthDays, turnRateDegPerTick, hatchlingTurnRateDegPerTick, adultMassKg,
                SpeciesData.Look.DEFAULT_EGG_SCALE, skins, Optional.empty(), IdleHabits.DEFAULT);
    }

    /**
     * A projection of a species of which no skin set is known: it has the base set alone, with the
     * height and the turn rates of the projection, with no speed and no eyeshine. It has the
     * default idle habits.
     */
    public SpeciesProjection(Identifier entityType, float baseHeightBlocks, String period,
                             List<LayerMedian> layers, Optional<Identifier> eggModel, int eggTint,
                             double labHatchSuccess, int growthDays, float turnRateDegPerTick,
                             float hatchlingTurnRateDegPerTick, float adultMassKg, float eggScale) {
        this(entityType, baseHeightBlocks, period, layers, eggModel, eggTint, labHatchSuccess,
                growthDays, turnRateDegPerTick, hatchlingTurnRateDegPerTick, adultMassKg, eggScale,
                SkinData.baseOnly(new SkinNumbers(baseHeightBlocks, 0, 0, turnRateDegPerTick,
                        hatchlingTurnRateDegPerTick)), Optional.empty(), IdleHabits.DEFAULT);
    }

    /** A projection with no known skin set and an egg of the original size. */
    public SpeciesProjection(Identifier entityType, float baseHeightBlocks, String period,
                             List<LayerMedian> layers, Optional<Identifier> eggModel, int eggTint,
                             double labHatchSuccess, int growthDays, float turnRateDegPerTick,
                             float hatchlingTurnRateDegPerTick, float adultMassKg) {
        this(entityType, baseHeightBlocks, period, layers, eggModel, eggTint, labHatchSuccess,
                growthDays, turnRateDegPerTick, hatchlingTurnRateDegPerTick, adultMassKg,
                SpeciesData.Look.DEFAULT_EGG_SCALE);
    }

    /**
     * Uses the fallback species' egg, growth, turn and mass values when only the layers are known.
     */
    public SpeciesProjection(Identifier entityType, float baseHeightBlocks, String period,
                             List<LayerMedian> layers) {
        this(entityType, baseHeightBlocks, period, layers, Optional.empty(), LayerColour.MAX_RGB,
                SpeciesData.FALLBACK.breeding().labHatchSuccess(),
                SpeciesData.FALLBACK.growth().growthDays(),
                (float) SpeciesData.FALLBACK.movement().turnRateDegPerTick(),
                (float) SpeciesData.FALLBACK.movement().hatchlingTurnRateDegPerTick(),
                (float) SpeciesData.FALLBACK.bodyProfile().adultMassKg());
    }

    /**
     * A projection with no medians.
     *
     * @throws NullPointerException if {@code entityType} or {@code period} is null
     */
    public SpeciesProjection(Identifier entityType, float baseHeightBlocks, String period) {
        this(entityType, baseHeightBlocks, period, List.of());
    }

    /** The codec of an id of at most {@code maxBytes} UTF-8 bytes. */
    private static StreamCodec<ByteBuf, Identifier> id(int maxBytes) {
        return BoundedText.utf8(maxBytes).map(Identifier::parse, Identifier::toString);
    }

    /** Returns this projection with other size weights, empty for none. */
    public SpeciesProjection withSizeWeights(Optional<SpeciesData.GenderSizeWeights> weights) {
        return withLastValues(skins, weights, idle);
    }

    private SpeciesProjection withLastValues(SkinData sets,
                                             Optional<SpeciesData.GenderSizeWeights> weights,
                                             IdleHabits habits) {
        return new SpeciesProjection(entityType, baseHeightBlocks, period, layers, eggModel, eggTint,
                labHatchSuccess, growthDays, turnRateDegPerTick, hatchlingTurnRateDegPerTick,
                adultMassKg, eggScale, sets, weights, habits);
    }

    /**
     * Asks the server's own rules with its own height, so values that a server loads always
     * decode.
     */
    private SpeciesProjection withDecodedSkins(
            SkinData sets, Optional<SpeciesData.GenderSizeWeights> weights, IdleHabits habits) {
        double heightBlocks = sets.sets().getFirst().set().numbers().adultHeightBlocks();
        List<String> breaks = weights
                .map(read -> SpeciesValidation.sizeWeightBreaks(read, heightBlocks))
                .orElse(List.of());
        if (!breaks.isEmpty()) {
            throw new DecoderException("Bad size weights of " + entityType + ": " + breaks);
        }
        List<String> idleBreaks = SpeciesValidation.idleBreaks(habits);
        if (!idleBreaks.isEmpty()) {
            throw new DecoderException("Bad idle habits of " + entityType + ": " + idleBreaks);
        }
        return withLastValues(sets, weights, habits);
    }

    /**
     * Returns the size of an average adult of a sex against the adult height of its skin set, by
     * the rule of the hatch roll ({@link CloneRoll#genderSizeWeight}), but not yet held to the
     * height range of the species, which no client gets. 1 for a species whose two sexes have one
     * size.
     *
     * @param sex the sex
     */
    public double sizeWeightOf(Gender sex) {
        return genderSizeWeights
                .map(weights -> CloneRoll.genderSizeWeight(weights, sex))
                .orElse(1.0);
    }

    /** Returns just the medians present for recolouring, in palette order. */
    public List<LayerMedian> medians() {
        return layers.stream().filter(entry -> entry.median() != null).toList();
    }

    /** Measures one complete projection with its wire codec for the join and reload budget. */
    public int encodedBytes() {
        ByteBuf buffer = Unpooled.buffer();
        try {
            STREAM_CODEC.encode(buffer, this);
            return buffer.readableBytes();
        } finally {
            buffer.release();
        }
    }

    /**
     * Returns the median of one layer of one skin set for one sex: the entry of that sex, else the
     * entry for both sexes. It walks the list by index and allocates nothing.
     *
     * @param layer the skin set and the layer name, {@code base} for the base pass
     * @param sex   the animal's gender
     * @return the median, or null when the species names none for that layer of that set and sex
     */
    public Palette.@Nullable Median medianOf(VariantLayer layer, Gender sex) {
        Palette.Median forBothSexes = null;
        for (int i = 0; i < layers.size(); i++) {
            LayerMedian entry = layers.get(i);
            if (entry.median() == null || !entry.layer().equals(layer)) {
                continue;
            }
            if (entry.sex() == sex) {
                return entry.median();
            }
            if (entry.sex() == null) {
                forBothSexes = entry.median();
            }
        }
        return forBothSexes;
    }

    /**
     * Returns the colour that a layer is painted in, as one colour (D924): the entry of the sex,
     * else the entry for both sexes, else the other sex's entry, as the Edit tab lists the layers
     * of both sexes while the sex is Random.
     *
     * @param layer the variant and layer
     * @param sex   the animal's gender
     * @return the colour, {@code 0xRRGGBB}; white when no entry names the layer
     */
    public int paintedOf(VariantLayer layer, Gender sex) {
        LayerMedian found = null;
        for (LayerMedian entry : layers) {
            if (!entry.layer().equals(layer)) {
                continue;
            }
            if (entry.sex() == sex) {
                return entry.paintedRgb();
            }
            if (found == null || entry.sex() == null) {
                found = entry;
            }
        }
        return found == null ? LayerColour.MAX_RGB : found.paintedRgb();
    }

    /**
     * The median and the painted colour of one colour layer of one sex, or of both sexes.
     * Immutable.
     *
     * @param layer      the variant and layer of the {@code look.palettes} entry
     * @param sex        the sex of the entry, or null for an entry of both sexes
     * @param median     the entry's median saturation and lightness, or null if absent or over
     *                   budget
     * @param paintedRgb the colour that the layer is painted in ({@link Palette.Layer#paintedRgb}),
     *                   0 to {@link LayerColour#MAX_RGB}; white when the entry gives none
     */
    public record LayerMedian(VariantLayer layer, @Nullable Gender sex,
                              Palette.@Nullable Median median, int paintedRgb) {
        /** The wire ids of the sex: an entry for both sexes, a male entry, a female entry. */
        private static final int BOTH_SEXES_ID = 0;

        private static final int MALE_ID = 1;
        private static final int FEMALE_ID = 2;

        private static final StreamCodec<ByteBuf, Gender> SEX_STREAM_CODEC =
                ByteBufCodecs.idMapper(LayerMedian::sexOfId, LayerMedian::idOfSex);

        private static final StreamCodec<ByteBuf, Palette.Median> MEDIAN =
                StreamCodec.composite(ByteBufCodecs.FLOAT, Palette.Median::saturation,
                        ByteBufCodecs.FLOAT, Palette.Median::lightness, LayerMedian::decodeMedian);

        /**
         * The variant, the layer, the sex id (0 for both sexes), optionally the saturation and
         * lightness as 4-byte floats, then the painted colour as a 4-byte integer. A variant id
         * over {@link #MAX_VARIANT_BYTES}, a layer name over {@link #MAX_LAYER_BYTES}, an unknown
         * sex id, a median outside 0 to 100 or a colour outside 0 to {@link LayerColour#MAX_RGB}
         * fails the decode.
         */
        public static final StreamCodec<ByteBuf, LayerMedian> STREAM_CODEC =
                StreamCodec.composite(
                        BoundedText.utf8(MAX_VARIANT_BYTES),
                        entry -> entry.layer().variant(),
                        BoundedText.utf8(MAX_LAYER_BYTES),
                        entry -> entry.layer().layer(),
                        SEX_STREAM_CODEC, LayerMedian::sex,
                        ByteBufCodecs.optional(MEDIAN),
                        entry -> Optional.ofNullable(entry.median()),
                        ByteBufCodecs.INT, LayerMedian::paintedRgb,
                        LayerMedian::decodeEntry);

        /**
         * Checks the components.
         *
         * @throws NullPointerException     if {@code layer} is null
         * @throws IllegalArgumentException if {@code paintedRgb} is outside 0 to
         *                                  {@link LayerColour#MAX_RGB}
         */
        public LayerMedian {
            Objects.requireNonNull(layer, "layer");
            if (paintedRgb < 0 || paintedRgb > LayerColour.MAX_RGB) {
                throw new IllegalArgumentException("Not a painted colour: " + paintedRgb);
            }
        }

        /** An entry that gives no painted colour: white. */
        public LayerMedian(
                VariantLayer layer, @Nullable Gender sex, Palette.@Nullable Median median) {
            this(layer, sex, median, LayerColour.MAX_RGB);
        }

        private static LayerMedian decodeEntry(
                String variant,
                String layer,
                @Nullable Gender sex,
                Optional<Palette.Median> value,
                int paintedRgb) {
            try {
                return new LayerMedian(
                        new VariantLayer(variant, layer), sex, value.orElse(null), paintedRgb);
            } catch (IllegalArgumentException e) {
                throw new DecoderException("Bad species layer: " + e.getMessage(), e);
            }
        }

        private static Palette.Median decodeMedian(float saturation, float lightness) {
            try {
                return new Palette.Median(saturation, lightness);
            } catch (IllegalArgumentException e) {
                throw new DecoderException("Bad species median: " + e.getMessage(), e);
            }
        }

        private static @Nullable Gender sexOfId(int id) {
            return switch (id) {
                case BOTH_SEXES_ID -> null;
                case MALE_ID -> Gender.MALE;
                case FEMALE_ID -> Gender.FEMALE;
                default -> throw new DecoderException("Unknown sex id " + id + " in a median");
            };
        }

        private static int idOfSex(@Nullable Gender sex) {
            if (sex == null) {
                return BOTH_SEXES_ID;
            }
            return switch (sex) {
                case MALE -> MALE_ID;
                case FEMALE -> FEMALE_ID;
            };
        }
    }
}
