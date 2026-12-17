package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The Sequencer info card data of one animal (engineering backlog F1.4 "The card shows real species
 * data"): its diet, and the three colours that the Edit tab draws for it as a donor (F1.5 decision
 * 15). The file {@code data/<namespace>/animal_card/<entity path>.json} gives it as {@code {
 * "diet": "carnivore", "colours": [5152320, 9414730, 13220998] }}, where {@code colours} is
 * optional; the file id is the id of the animal's entity type. A dinosaur's time period comes from
 * its species record, not from its card.
 *
 * <p>Two sets of cards live here, each one immutable map by file id, as {@code SpeciesRegistry}
 * keeps its records apart from its client projections:
 *
 * <ul>
 *   <li>The loaded cards ({@link #loaded()}), server only: the server's {@code
 *       AnimalCardReloadListener} publishes each data pack load ({@link #publishLoaded}).
 *   <li>The synced cards ({@link #of}), client only: what the server sent in its {@code
 *       AnimalCardSyncPayload} ({@link #acceptSynced}), until the client leaves the server ({@link
 *       #clearSynced}). In an integrated game the sync never replaces the cards that the server
 *       reads, also when the server cut it to its most cards.
 * </ul>
 *
 * <p>Thread-safe. Each set is published through one {@code volatile} write of an immutable map, so
 * a reader on any thread sees the whole old set or the whole new one.
 *
 * @param diet the animal's diet
 * @param colours the animal's three colours on the Edit tab, for its swatch, its slider, its part
 *     of the mix bar and its part of each effect bar; empty when the card has none, as no dinosaur
 *     card has (the base dinosaur uses the screen's own cyan-to-blue set, D300)
 */
public record AnimalCard(Diet diet, Optional<ColourSet> colours) {

    /** The file form: {@code diet}, the lowercase name, and the optional {@code colours}. */
    public static final Codec<AnimalCard> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Diet.CODEC.fieldOf("diet").forGetter(AnimalCard::diet),
                                    ColourSet.CODEC
                                            .optionalFieldOf("colours")
                                            .forGetter(AnimalCard::colours))
                            .apply(instance, AnimalCard::new));

    /** The diet by its name, then one flag and, when it is set, the three colours. */
    public static final StreamCodec<ByteBuf, AnimalCard> STREAM_CODEC =
            StreamCodec.composite(
                    Diet.STREAM_CODEC,
                    AnimalCard::diet,
                    ByteBufCodecs.optional(ColourSet.STREAM_CODEC),
                    AnimalCard::colours,
                    AnimalCard::new);

    /** The cards of the last data pack load, by file id; empty before the first load. */
    private static volatile Map<Identifier, AnimalCard> loaded = Map.of();

    /** The cards of the last sync from the server, by file id; empty before the first sync. */
    private static volatile Map<Identifier, AnimalCard> synced = Map.of();

    /**
     * Checks the diet and the colours.
     *
     * @throws NullPointerException if {@code diet} or {@code colours} is null
     */
    public AnimalCard {
        Objects.requireNonNull(diet, "diet");
        Objects.requireNonNull(colours, "colours");
    }

    /**
     * Creates the card of an animal with no colours: a card file of before the {@code colours} key
     * reads as one.
     *
     * @param diet the animal's diet
     * @throws NullPointerException if {@code diet} is null
     */
    public AnimalCard(Diet diet) {
        this(diet, Optional.empty());
    }

    /**
     * Returns the card that the server sent for {@code type}, the one whose file id is the type's
     * id, or null when none came: before the first sync, or when the server has no card for the
     * type. Client side: a dedicated server receives no sync, so server code reads {@link
     * #loaded()}. Safe to call every frame: it takes no lock and does not allocate.
     *
     * @param type an entity type
     * @return the card, or null
     * @throws NullPointerException if {@code type} is null
     */
    public static @Nullable AnimalCard of(EntityType<?> type) {
        return synced.get(EntityType.getKey(Objects.requireNonNull(type, "type")));
    }

    /**
     * Returns every card that the server sent, by file id: an immutable map. Each sync makes
     * another map, so a screen sees a data pack reload as another one ({@code !=}). Client side;
     * safe to call every frame.
     *
     * @return the synced cards; empty before the first sync
     */
    public static Map<Identifier, AnimalCard> synced() {
        return synced;
    }

    /**
     * Returns the cards of the last data pack load in this game, by file id: an immutable map.
     * Server side; a client of a dedicated server loads no server data.
     *
     * @return the loaded cards; empty before the first load
     */
    public static Map<Identifier, AnimalCard> loaded() {
        return loaded;
    }

    /**
     * Replaces the loaded cards with {@code cards}, as an immutable copy in one assignment. For the
     * reload listener and tests. The synced cards do not change.
     *
     * @param cards the cards of one load, by file id
     * @throws NullPointerException if {@code cards}, one of its keys or one of its values is null
     */
    public static void publishLoaded(Map<Identifier, AnimalCard> cards) {
        loaded = Map.copyOf(cards);
    }

    /**
     * Replaces the synced cards with {@code cards}, as an immutable copy in one assignment. Client
     * side: the sync handler calls it on the client thread. The loaded cards do not change.
     *
     * @param cards the cards of one sync, by file id
     * @throws NullPointerException if {@code cards}, one of its keys or one of its values is null
     */
    public static void acceptSynced(Map<Identifier, AnimalCard> cards) {
        synced = Map.copyOf(cards);
    }

    /**
     * Removes the synced cards; a client calls it when it leaves a server, so the next world shows
     * only the cards that its own server sends. The loaded cards do not change.
     */
    public static void clearSynced() {
        synced = Map.of();
    }

    /**
     * The diet of an animal: the three words of the F2.0 species table. A card file and the sync
     * carry the lowercase name ({@link #getSerializedName()}), never the ordinal.
     */
    public enum Diet implements StringRepresentable {
        /** Eats meat. */
        CARNIVORE("carnivore"),
        /** Eats plants. */
        HERBIVORE("herbivore"),
        /** Eats meat and plants. */
        OMNIVORE("omnivore");

        /** The diet by its lowercase name, as a card file holds it. */
        public static final StringRepresentable.EnumCodec<Diet> CODEC =
                StringRepresentable.fromEnum(Diet::values);

        /** The longest name: the bound of a diet on the wire. */
        private static final int LONGEST_NAME_LENGTH = longestNameLength();

        /**
         * The lowercase name as a UTF-8 string; the decode refuses a name that is no diet with a
         * {@link DecoderException}.
         */
        public static final StreamCodec<ByteBuf, Diet> STREAM_CODEC =
                ByteBufCodecs.stringUtf8(LONGEST_NAME_LENGTH)
                        .map(Diet::byWireName, Diet::getSerializedName);

        private final String serializedName;

        Diet(String serializedName) {
            this.serializedName = serializedName;
        }

        /** Returns the lowercase name that a card file and the sync carry. */
        @Override
        public String getSerializedName() {
            return this.serializedName;
        }

        private static Diet byWireName(String name) {
            Diet diet = CODEC.byName(name);
            if (diet == null) {
                throw new DecoderException("No diet has the name " + name);
            }
            return diet;
        }

        private static int longestNameLength() {
            int longest = 0;
            for (Diet diet : values()) {
                longest = Math.max(longest, diet.serializedName.length());
            }
            return longest;
        }
    }

    /**
     * The three colours of an animal on the Edit tab, each an RGB number {@code 0xRRGGBB}, in the
     * order that the screen draws them: the top, middle and bottom stripe of the swatch, and the
     * left, middle and right stop of a bar's gradient. A card file and the sync carry exactly three
     * numbers. Immutable.
     *
     * @param first the first colour, 0 to {@link #MAX_RGB}
     * @param second the second colour, 0 to {@link #MAX_RGB}
     * @param third the third colour, 0 to {@link #MAX_RGB}
     */
    public record ColourSet(int first, int second, int third) {
        /** The largest colour value: white. */
        public static final int MAX_RGB = 0xFF_FF_FF;

        /** The number of colours in a set. */
        private static final int SIZE = 3;

        /** The second colour of a coat with one colour: the first one, 25 % darker. */
        private static final float SECOND_SHADE = 0.75F;

        /** The third colour of a coat's set: the first one, 45 % darker. */
        private static final float THIRD_SHADE = 0.55F;

        /** A list of exactly three numbers, each 0 to {@link #MAX_RGB}; else a decode error. */
        public static final Codec<ColourSet> CODEC =
                Codec.intRange(0, MAX_RGB)
                        .listOf(SIZE, SIZE)
                        .xmap(ColourSet::fromList, ColourSet::toList);

        /** One colour on the wire: vanilla's three bytes, read back as {@code 0xRRGGBB}. */
        private static final StreamCodec<ByteBuf, Integer> RGB =
                ByteBufCodecs.RGB_COLOR.map(ARGB::transparent, rgb -> rgb);

        /** The three colours of three bytes each and no count: exactly three numbers. */
        public static final StreamCodec<ByteBuf, ColourSet> STREAM_CODEC =
                StreamCodec.composite(
                        RGB,
                        ColourSet::first,
                        RGB,
                        ColourSet::second,
                        RGB,
                        ColourSet::third,
                        ColourSet::new);

        /**
         * Checks the colours.
         *
         * @throws IllegalArgumentException if a colour is outside 0 to {@link #MAX_RGB}
         */
        public ColourSet {
            checkRgb("first", first);
            checkRgb("second", second);
            checkRgb("third", third);
        }

        /**
         * Returns the set of one coat of an animal's gene data, by the rule of the card files: the
         * first colour; the second colour, or the first one 25 % darker when the coat has one
         * colour only; the first one 45 % darker.
         *
         * @param coat the coat's colours, at least one; only the RGB part of a colour counts
         * @return the set
         * @throws java.util.NoSuchElementException if the coat has no colour
         */
        public static ColourSet ofCoat(List<Integer> coat) {
            int first = coat.getFirst() & MAX_RGB;
            int second =
                    coat.size() > 1 ? coat.get(1) & MAX_RGB : ARGB.scaleRGB(first, SECOND_SHADE);
            return new ColourSet(first, second, ARGB.scaleRGB(first, THIRD_SHADE));
        }

        private static void checkRgb(String name, int rgb) {
            if (rgb < 0 || rgb > MAX_RGB) {
                throw new IllegalArgumentException(
                        "The " + name + " colour must be 0 to " + MAX_RGB + ": " + rgb);
            }
        }

        private static ColourSet fromList(List<Integer> colours) {
            return new ColourSet(colours.get(0), colours.get(1), colours.get(2));
        }

        private List<Integer> toList() {
            return List.of(this.first, this.second, this.third);
        }
    }
}
