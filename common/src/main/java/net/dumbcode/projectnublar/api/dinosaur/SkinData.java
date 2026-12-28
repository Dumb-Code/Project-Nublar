package net.dumbcode.projectnublar.api.dinosaur;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import io.netty.handler.codec.EncoderException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.api.fossil.BiomeGroup;
import net.dumbcode.projectnublar.api.util.BoundedText;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

/**
 * What a client knows of the look of a species: each skin set with its files, model, size, movement
 * and biome groups, and the colour of the eyes in the dark. It is a part of the {@link
 * SpeciesProjection}, because a client of a dedicated server has no species record. {@link
 * SkinSets#of(SkinData)} gives the sets for use. Immutable.
 *
 * @param sets the skin sets, the base set first, then those of the species file in file order; 1 to
 *     {@link #MAX_SETS}
 * @param eyeshine the {@code eyeshine} block of the species; empty when its eyes do not shine
 */
public record SkinData(List<Entry> sets, Optional<SpeciesData.Eyeshine> eyeshine) {
    /** The most sets of one species: the base set and every set that a species file may list. */
    public static final int MAX_SETS = SpeciesProjection.MAX_VARIANTS + 1;

    /**
     * The colour as a 4-byte integer and the pupil as a double. A colour outside 0 to {@link
     * LayerColour#MAX_RGB} and a pupil outside 0 to 1 fail the decode.
     */
    private static final StreamCodec<ByteBuf, SpeciesData.Eyeshine> EYESHINE =
            StreamCodec.composite(
                    ByteBufCodecs.INT,
                    SpeciesData.Eyeshine::colour,
                    ByteBufCodecs.DOUBLE,
                    SpeciesData.Eyeshine::pupil,
                    SkinData::decodedEyeshine);

    /**
     * The sets, the optional gait, the gaits by model, then the optional eyeshine. The gaits are
     * the same in each set, so they travel one time: with 17 sets they would take 20 kilobytes
     * more. More than {@link #MAX_SETS} sets fail the decode before one is read, and so do a list
     * that does not start with the base set and a gait that a species file may not have.
     */
    public static final StreamCodec<ByteBuf, SkinData> STREAM_CODEC =
            StreamCodec.composite(
                    Entry.STREAM_CODEC.apply(ByteBufCodecs.list(MAX_SETS)),
                    SkinData::sets,
                    ByteBufCodecs.optional(SpeciesGait.STREAM_CODEC),
                    data -> data.baseNumbers().gait(),
                    SpeciesGait.BY_MODEL_STREAM_CODEC,
                    data -> data.baseNumbers().gaitByModel(),
                    ByteBufCodecs.optional(EYESHINE),
                    SkinData::eyeshine,
                    SkinData::decoded);

    /**
     * Copies the sets and checks them.
     *
     * @throws NullPointerException if a component or a set is null
     * @throws IllegalArgumentException if there are more than {@link #MAX_SETS} sets, the first one
     *     is not the base set, or two sets have different gaits
     */
    public SkinData {
        sets = List.copyOf(sets);
        Objects.requireNonNull(eyeshine, "eyeshine");
        if (sets.size() > MAX_SETS) {
            throw new IllegalArgumentException(
                    "At most " + MAX_SETS + " skin sets, not " + sets.size());
        }
        if (sets.isEmpty() || !sets.getFirst().set().id().equals(SkinSets.BASE)) {
            throw new IllegalArgumentException(
                    "The first skin set is not the base set: "
                            + sets.stream().map(entry -> entry.set().id()).toList());
        }
        SkinNumbers base = sets.getFirst().set().numbers();
        for (Entry entry : sets) {
            if (!entry.set().numbers().hasGaitsOf(base)) {
                throw new IllegalArgumentException(
                        "The skin set \""
                                + entry.set().id()
                                + "\" has other gaits than the base set");
            }
        }
    }

    /**
     * Returns what the clients get of a species. Server side.
     *
     * @param species the species record
     */
    public static SkinData of(SpeciesData species) {
        return new SkinData(
                SkinSets.of(species).stream().map(Entry::new).toList(), species.eyeshine());
    }

    /**
     * Returns the data of a species of which only the size and the turn rates are known: the base
     * set alone, with no speed and no eyeshine.
     *
     * @param numbers the size and the movement of its animals
     */
    static SkinData baseOnly(SkinNumbers numbers) {
        SkinSet base =
                new SkinSet(
                        SkinSets.BASE,
                        "",
                        List.of(BiomeGroup.values()),
                        Optional.empty(),
                        numbers,
                        SkinSet.FULL_COLOUR_STRENGTH);
        return new SkinData(List.of(new Entry(base)), Optional.empty());
    }

    private SkinNumbers baseNumbers() {
        return sets.getFirst().set().numbers();
    }

    private static SkinData decoded(
            List<Entry> sets,
            Optional<SpeciesGait> gait,
            Map<String, SpeciesGait> gaitByModel,
            Optional<SpeciesData.Eyeshine> eyeshine) {
        List<String> breaks = SpeciesValidation.gaitBreaks(gait, gaitByModel);
        if (!breaks.isEmpty()) {
            throw new DecoderException("Bad gaits: " + breaks);
        }
        List<Entry> whole = sets.stream().map(entry -> entry.withGaits(gait, gaitByModel)).toList();
        try {
            return new SkinData(whole, eyeshine);
        } catch (IllegalArgumentException e) {
            throw new DecoderException("Bad skin sets: " + e.getMessage(), e);
        }
    }

    private static SpeciesData.Eyeshine decodedEyeshine(int colour, double pupil) {
        // Not "pupil < 0 || pupil > 1": NaN is neither.
        boolean isShare = pupil >= 0 && pupil <= 1;
        if (colour < 0 || colour > LayerColour.MAX_RGB || !isShare) {
            throw new DecoderException("Bad eyeshine: colour " + colour + ", pupil " + pupil);
        }
        return new SpeciesData.Eyeshine(colour, pupil);
    }

    /**
     * One skin set, as it goes to the clients. Immutable.
     *
     * @param set the skin set, with every value that the server has
     */
    public record Entry(SkinSet set) {
        /**
         * The biome group of each id on the wire: the id is the place in this list, kept apart from
         * the order of the enum. A new group goes at the end, and no group moves.
         */
        private static final List<BiomeGroup> GROUP_IDS =
                List.of(
                        BiomeGroup.DESERT,
                        BiomeGroup.BADLANDS,
                        BiomeGroup.PLAINS,
                        BiomeGroup.FOREST,
                        BiomeGroup.TAIGA,
                        BiomeGroup.HILLS,
                        BiomeGroup.SWAMP,
                        BiomeGroup.RIVER,
                        BiomeGroup.CAVES);

        /** A valid name for a check that is not about the name. */
        private static final String ANY_NAME = "set";

        private static final StreamCodec<ByteBuf, BiomeGroup> GROUP =
                ByteBufCodecs.idMapper(Entry::groupOfId, Entry::idOfGroup);

        /** The file name, then the height and the two bounds as doubles. */
        private static final StreamCodec<ByteBuf, SkinModel> MODEL =
                StreamCodec.composite(
                        BoundedText.utf8(SkinModel.MAX_FILES_BYTES)
                                .map(Identifier::parse, Identifier::toString),
                        SkinModel::files,
                        ByteBufCodecs.DOUBLE,
                        SkinModel::heightBlocks,
                        ByteBufCodecs.DOUBLE,
                        SkinModel::boundsWidth,
                        ByteBufCodecs.DOUBLE,
                        SkinModel::boundsHeight,
                        SkinModel::new);

        /**
         * Six doubles, so that a client has exactly the numbers of the server. The gaits are not in
         * it: {@link SkinData#STREAM_CODEC} has them one time for all sets.
         */
        private static final StreamCodec<ByteBuf, SkinNumbers> NUMBERS =
                StreamCodec.composite(
                        ByteBufCodecs.DOUBLE,
                        SkinNumbers::adultHeightBlocks,
                        ByteBufCodecs.DOUBLE,
                        SkinNumbers::walkSpeed,
                        ByteBufCodecs.DOUBLE,
                        SkinNumbers::runSpeed,
                        ByteBufCodecs.DOUBLE,
                        SkinNumbers::ambleSpeed,
                        ByteBufCodecs.DOUBLE,
                        SkinNumbers::turnRateDegrees,
                        ByteBufCodecs.DOUBLE,
                        SkinNumbers::hatchlingTurnRateDegrees,
                        (height, walk, run, amble, turnRate, hatchlingTurnRate) ->
                                new SkinNumbers(
                                        height,
                                        walk,
                                        run,
                                        amble,
                                        turnRate,
                                        hatchlingTurnRate,
                                        Optional.empty(),
                                        Map.of()));

        /**
         * The id, the texture folder, the biome groups by id, the optional model, the numbers and
         * the colour strength of the males as a double; the gaits are not in it. A text over its
         * byte bound, more groups than there are and an unknown group id fail the decode, and so
         * does a folder or a number that a species file may not have.
         */
        public static final StreamCodec<ByteBuf, Entry> STREAM_CODEC =
                StreamCodec.composite(
                                BoundedText.utf8(SpeciesProjection.MAX_VARIANT_BYTES),
                                SkinSet::id,
                                BoundedText.utf8(SkinSet.MAX_TEXTURE_SET_BYTES),
                                SkinSet::textureSet,
                                GROUP.apply(ByteBufCodecs.list(GROUP_IDS.size())),
                                SkinSet::biomeGroups,
                                ByteBufCodecs.optional(MODEL),
                                SkinSet::model,
                                NUMBERS,
                                SkinSet::numbers,
                                ByteBufCodecs.DOUBLE,
                                SkinSet::maleColourStrength,
                                SkinSet::new)
                        .map(Entry::decoded, Entry::set);

        /**
         * Checks the set.
         *
         * @throws NullPointerException if {@code set} is null
         */
        public Entry {
            Objects.requireNonNull(set, "set");
        }

        /**
         * Refuses a set that would break the drawing of its animals in a later frame: a folder that
         * is no path, or a height of 0.
         */
        private static Entry decoded(SkinSet set) {
            List<String> breaks = new ArrayList<>(lookBreaks(set));
            breaks.addAll(numberBreaks(set.numbers()));
            if (!breaks.isEmpty()) {
                throw new DecoderException("Bad skin set \"" + set.id() + "\": " + breaks);
            }
            return new Entry(set);
        }

        /** Returns this set with the gaits of its species. */
        private Entry withGaits(Optional<SpeciesGait> gait, Map<String, SpeciesGait> gaitByModel) {
            return new Entry(
                    new SkinSet(
                            set.id(),
                            set.textureSet(),
                            set.biomeGroups(),
                            set.model(),
                            set.numbers().withGaits(gait, gaitByModel),
                            set.maleColourStrength()));
        }

        // The rules are those of the server, asked in its own code. So a set that a server loads
        // always decodes, also after a range changes.

        /** The rules for the folder, the model and the colour strength; an empty folder is good. */
        private static List<String> lookBreaks(SkinSet set) {
            String folder = set.textureSet().isEmpty() ? ANY_NAME : set.textureSet();
            return SpeciesValidation.variantBreaks(
                    ANY_NAME,
                    new SpeciesData.Variant(
                            ANY_NAME,
                            folder,
                            List.of(),
                            set.model(),
                            set.maleColourStrength(),
                            SkinProfile.Overrides.NONE));
        }

        /** The rules for the height, the speeds and the turn rates. */
        private static List<String> numberBreaks(SkinNumbers numbers) {
            var overrides =
                    new SkinProfile.Overrides(
                            new SkinProfile.GrowthValues(
                                    Optional.of(numbers.adultHeightBlocks()),
                                    Optional.empty(),
                                    Optional.empty()),
                            new SkinProfile.MovementValues(
                                    speed(numbers.walkSpeed()),
                                    speed(numbers.runSpeed()),
                                    Optional.empty(),
                                    Optional.of(numbers.turnRateDegrees()),
                                    Optional.of(numbers.hatchlingTurnRateDegrees())),
                            SkinProfile.BodyValues.NONE);
            List<String> breaks =
                    new ArrayList<>(
                            SpeciesValidation.overrideBreaks(SpeciesData.FALLBACK, overrides));
            breaks.addAll(
                    SpeciesValidation.ambleBreaks(
                            numbers.ambleSpeed(), numbers.walkSpeed(), numbers.runSpeed()));
            return breaks;
        }

        /** The speed as a species file has it: 0 is a species that names none. */
        private static Optional<Double> speed(double blocksPerSecond) {
            return blocksPerSecond == 0 ? Optional.empty() : Optional.of(blocksPerSecond);
        }

        private static BiomeGroup groupOfId(int id) {
            if (id < 0 || id >= GROUP_IDS.size()) {
                throw new DecoderException("Unknown biome group id " + id + " in a skin set");
            }
            return GROUP_IDS.get(id);
        }

        private static int idOfGroup(BiomeGroup group) {
            int id = GROUP_IDS.indexOf(group);
            if (id < 0) {
                throw new EncoderException("Biome group " + group + " has no id in a skin set");
            }
            return id;
        }
    }
}
