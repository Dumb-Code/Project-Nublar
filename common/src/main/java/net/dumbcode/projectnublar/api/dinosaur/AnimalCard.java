package net.dumbcode.projectnublar.api.dinosaur;

import io.netty.buffer.ByteBuf;
import io.netty.handler.codec.DecoderException;
import java.util.Map;
import java.util.Objects;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The Sequencer info card data of one animal (engineering backlog F1.4 "The card shows real species
 * data"): its diet. The file {@code data/<namespace>/animal_card/<entity path>.json} gives it as
 * {@code { "diet": "carnivore" }}; the file id is the id of the animal's entity type. A dinosaur's
 * time period comes from its species record, not from its card.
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
 */
public record AnimalCard(Diet diet) {

    /** The diet by its name. */
    public static final StreamCodec<ByteBuf, AnimalCard> STREAM_CODEC =
            Diet.STREAM_CODEC.map(AnimalCard::new, AnimalCard::diet);

    /** The cards of the last data pack load, by file id; empty before the first load. */
    private static volatile Map<Identifier, AnimalCard> loaded = Map.of();

    /** The cards of the last sync from the server, by file id; empty before the first sync. */
    private static volatile Map<Identifier, AnimalCard> synced = Map.of();

    /**
     * Checks the diet.
     *
     * @throws NullPointerException if {@code diet} is null
     */
    public AnimalCard {
        Objects.requireNonNull(diet, "diet");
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
}
