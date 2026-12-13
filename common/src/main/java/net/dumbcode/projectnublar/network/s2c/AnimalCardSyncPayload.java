package net.dumbcode.projectnublar.network.s2c;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Server-to-client: every animal card of the server's current data pack load. The server sends it
 * to a player who joins and to every player after {@code /reload}; the client replaces its cards
 * with these. Wire format: the card count as a var-int, then each card's file id, diet word and
 * colour set ({@link AnimalCard#STREAM_CODEC}: one flag, then three RGB numbers or none).
 *
 * <p>Immutable. The decode refuses a count above {@link #MAX_CARDS} before it reads or allocates a
 * card.
 *
 * @param cards the cards by file id, the id of the animal's entity type; at most {@link #MAX_CARDS}
 */
public record AnimalCardSyncPayload(Map<Identifier, AnimalCard> cards)
        implements CustomPacketPayload {

    /** The most cards that one payload carries. */
    public static final int MAX_CARDS = 1_024;

    /** The payload id, {@code projectnublar:animal_card_sync}. */
    public static final Type<AnimalCardSyncPayload> TYPE =
            new Type<>(Constants.modLoc("animal_card_sync"));

    /** The bounded map of file ids to cards. */
    public static final StreamCodec<RegistryFriendlyByteBuf, AnimalCardSyncPayload> STREAM_CODEC =
            ByteBufCodecs.<ByteBuf, Identifier, AnimalCard, Map<Identifier, AnimalCard>>map(
                            HashMap::newHashMap,
                            Identifier.STREAM_CODEC,
                            AnimalCard.STREAM_CODEC,
                            MAX_CARDS)
                    .map(AnimalCardSyncPayload::new, AnimalCardSyncPayload::cards)
                    .cast();

    /**
     * Keeps an immutable copy of the cards.
     *
     * @throws NullPointerException if {@code cards}, one of its keys or one of its values is null
     * @throws IllegalArgumentException if {@code cards} holds more than {@link #MAX_CARDS} cards
     */
    public AnimalCardSyncPayload {
        cards = Map.copyOf(cards);
        if (cards.size() > MAX_CARDS) {
            throw new IllegalArgumentException(
                    "An animal card sync carries at most "
                            + MAX_CARDS
                            + " cards, not "
                            + cards.size());
        }
    }

    @Override
    public Type<AnimalCardSyncPayload> type() {
        return TYPE;
    }
}
