package net.dumbcode.projectnublar.api.dinosaur;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The Sequencer info card data of one animal (engineering backlog F1.4 "The card shows real species
 * data"): its diet word. The file {@code data/<namespace>/animal_card/<entity path>.json} gives it
 * as {@code { "diet": "carnivore" }}; the file id is the id of the animal's entity type. A
 * dinosaur's time period comes from its species record, not from its card.
 *
 * <p>The cards of the last load live here as one immutable map, by file id. The server's {@code
 * AnimalCardReloadListener} publishes each data pack load, and a client publishes the cards that
 * the server sent in its {@code AnimalCardSyncPayload}. In an integrated game both sides publish
 * the same load into the one map: a sync of an older load that is still on its way when the server
 * loads again is followed by the sync of the new load.
 *
 * <p>Thread-safe. Each publication is one {@code volatile} write of an immutable map, so a reader
 * on any thread sees the whole old set of cards or the whole new one.
 *
 * @param diet the animal's diet word, one of {@link #DIETS}
 */
public record AnimalCard(String diet) {

    /** The diet words that a card can hold, the words of the F2.0 species table. */
    public static final List<String> DIETS = List.of("carnivore", "herbivore", "omnivore");

    /** The longest word of {@link #DIETS}: the bound of the diet on the wire. */
    private static final int LONGEST_DIET_LENGTH =
            DIETS.stream().mapToInt(String::length).max().orElseThrow();

    /** The diet word as a UTF-8 string of at most the longest diet word's length. */
    public static final StreamCodec<ByteBuf, AnimalCard> STREAM_CODEC =
            ByteBufCodecs.stringUtf8(LONGEST_DIET_LENGTH).map(AnimalCard::new, AnimalCard::diet);

    /** The cards of the last publication, by file id; empty before the first one. */
    private static volatile Map<Identifier, AnimalCard> cards = Map.of();

    /**
     * Checks the diet word.
     *
     * @throws NullPointerException if {@code diet} is null
     * @throws IllegalArgumentException if {@code diet} is not one of {@link #DIETS}
     */
    public AnimalCard {
        Objects.requireNonNull(diet, "diet");
        if (!isDiet(diet)) {
            throw new IllegalArgumentException(
                    "An animal card diet is one of " + DIETS + ", not " + diet);
        }
    }

    /**
     * Returns whether {@code word} is one of {@link #DIETS}; the case counts.
     *
     * @param word a word
     * @return true for a diet word
     */
    public static boolean isDiet(String word) {
        return DIETS.contains(word);
    }

    /**
     * Returns the card of {@code type}, the one whose file id is the type's id, or null when the
     * last publication has none. On the server it reads the last data pack load; on a client it
     * reads what the server sent. Takes no lock and does not allocate.
     *
     * @param type an entity type
     * @return the card, or null
     * @throws NullPointerException if {@code type} is null
     */
    public static @Nullable AnimalCard of(EntityType<?> type) {
        return cards.get(EntityType.getKey(Objects.requireNonNull(type, "type")));
    }

    /**
     * Returns every card of the last publication, by file id: an immutable map.
     *
     * @return the cards; empty before the first publication
     */
    public static Map<Identifier, AnimalCard> all() {
        return cards;
    }

    /**
     * Replaces every card with {@code loaded}, as an immutable copy in one assignment. For the
     * reload listener, the client's sync handler and tests.
     *
     * @param loaded the cards of one load or sync, by file id
     * @throws NullPointerException if {@code loaded}, one of its keys or one of its values is null
     */
    public static void publish(Map<Identifier, AnimalCard> loaded) {
        cards = Map.copyOf(loaded);
    }
}
