package net.dumbcode.projectnublar.api.dinosaur;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.Objects;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * The part of one species record that a client needs (engineering backlog M0.B00 "Species data"),
 * sent by the server in {@code SpeciesSyncPayload}. The species name does not travel: the client
 * takes it from the entity type's translation key. Variants join the projection when F2.2 fills
 * them; the variant list of every species file is empty today.
 *
 * <p>The medians are the {@code median} of each {@code look.palettes} entry that names one: the
 * recolour of a hatched clone's layers (F1.5 Task 8c, D587) moves each texel by the rolled colour
 * minus its layer's median, and a client of a dedicated server has no species record to read it
 * from.
 *
 * <p>Immutable.
 *
 * @param entityType       the id of the species' entity type
 * @param baseHeightBlocks {@code growth.base_height_blocks} of the species record: the adult body
 *                         height, in blocks
 * @param period           {@code fossil.period} of the species record: the geological period
 *                         word, such as {@code cretaceous}, that the Sequencer's info card shows
 * @param medians          the median of each colour layer that has one; at most
 *                         {@link #MAX_MEDIANS}
 */
public record SpeciesProjection(Identifier entityType, float baseHeightBlocks, String period,
                                List<LayerMedian> medians) {
    /** The most medians of one projection: the most {@code look.palettes} entries of a species. */
    public static final int MAX_MEDIANS = DinoData.MAX_LAYER_COLOURS;

    /**
     * The entity type id, the height as a 4-byte float, the period as a UTF-8 string, then the
     * medians. The decode refuses more than {@link #MAX_MEDIANS} medians before it reads them.
     */
    public static final StreamCodec<ByteBuf, SpeciesProjection> STREAM_CODEC =
            StreamCodec.composite(
                    Identifier.STREAM_CODEC, SpeciesProjection::entityType,
                    ByteBufCodecs.FLOAT, SpeciesProjection::baseHeightBlocks,
                    ByteBufCodecs.STRING_UTF8, SpeciesProjection::period,
                    LayerMedian.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_MEDIANS)),
                    SpeciesProjection::medians,
                    SpeciesProjection::new);

    /**
     * Checks the entity type id, the period and the medians, and copies the medians.
     *
     * @throws NullPointerException     if a component or a median is null
     * @throws IllegalArgumentException if there are more than {@link #MAX_MEDIANS} medians
     */
    public SpeciesProjection {
        Objects.requireNonNull(entityType, "entityType");
        Objects.requireNonNull(period, "period");
        medians = List.copyOf(medians);
        if (medians.size() > MAX_MEDIANS) {
            throw new IllegalArgumentException(
                    "At most " + MAX_MEDIANS + " medians, not " + medians.size());
        }
    }

    /**
     * A projection with no medians.
     *
     * @throws NullPointerException if {@code entityType} or {@code period} is null
     */
    public SpeciesProjection(Identifier entityType, float baseHeightBlocks, String period) {
        this(entityType, baseHeightBlocks, period, List.of());
    }

    /**
     * Returns the median of one layer of the animal's own set for one sex: the entry of that sex,
     * else the entry for both sexes. The renderer calls it each frame for each coloured layer, so
     * it walks the list by index and allocates nothing.
     *
     * @param layer the layer name, {@code base} for the base pass
     * @param sex   the animal's gender
     * @return the median, or null when the species names none for that layer and sex
     */
    public @Nullable Palette.Median medianOf(String layer, Gender sex) {
        Palette.Median forBothSexes = null;
        for (int i = 0; i < medians.size(); i++) {
            LayerMedian entry = medians.get(i);
            if (!entry.layer().variant().equals(VariantLayer.OWN_SET)
                    || !entry.layer().layer().equals(layer)) {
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
     * The median of one colour layer of one sex, or of both sexes. Immutable.
     *
     * @param layer  the variant and layer of the {@code look.palettes} entry
     * @param sex    the sex of the entry, or null for an entry of both sexes
     * @param median the entry's median saturation and lightness
     */
    public record LayerMedian(VariantLayer layer, @Nullable Gender sex, Palette.Median median) {
        /** The wire ids of the sex: an entry for both sexes, a male entry, a female entry. */
        private static final int BOTH_SEXES_ID = 0;

        private static final int MALE_ID = 1;
        private static final int FEMALE_ID = 2;

        private static final StreamCodec<ByteBuf, Gender> SEX_STREAM_CODEC =
                ByteBufCodecs.idMapper(LayerMedian::sexOfId, LayerMedian::idOfSex);

        /**
         * The variant, the layer, the sex id (0 for both sexes), then the saturation and the
         * lightness as 4-byte floats. A name longer than {@link VariantLayer#MAX_ID_LENGTH}, an
         * unknown sex id or a median outside 0 to 100 fails the decode.
         */
        public static final StreamCodec<ByteBuf, LayerMedian> STREAM_CODEC =
                StreamCodec.composite(
                        ByteBufCodecs.stringUtf8(VariantLayer.MAX_ID_LENGTH),
                        entry -> entry.layer().variant(),
                        ByteBufCodecs.stringUtf8(VariantLayer.MAX_ID_LENGTH),
                        entry -> entry.layer().layer(),
                        SEX_STREAM_CODEC, LayerMedian::sex,
                        ByteBufCodecs.FLOAT, entry -> entry.median().saturation(),
                        ByteBufCodecs.FLOAT, entry -> entry.median().lightness(),
                        LayerMedian::decoded);

        /**
         * Checks the components.
         *
         * @throws NullPointerException if {@code layer} or {@code median} is null
         */
        public LayerMedian {
            Objects.requireNonNull(layer, "layer");
            Objects.requireNonNull(median, "median");
        }

        private static LayerMedian decoded(String variant, String layer, @Nullable Gender sex,
                                           float saturation, float lightness) {
            try {
                return new LayerMedian(new VariantLayer(variant, layer), sex,
                        new Palette.Median(saturation, lightness));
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
