package net.dumbcode.projectnublar.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard.ColourSet;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard.Diet;
import net.dumbcode.projectnublar.network.s2c.AnimalCardSyncPayload;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The animal card sync must read back exactly what it wrote, refuse more than {@link
 * AnimalCardSyncPayload#MAX_CARDS} cards before it allocates, refuse a diet word that a card cannot
 * hold, carry a card's colour set as exactly three RGB numbers or none, and stay under the
 * clientbound payload limit with the most cards it can carry.
 */
class AnimalCardSyncPayloadTest {
    /**
     * The cap on a mod payload that the server sends to a client: in 26.2, {@code
     * ClientboundCustomPayloadPacket.MAX_PAYLOAD_SIZE} (private there).
     */
    private static final int CLIENTBOUND_LIMIT_BYTES = 1_048_576;

    private static final int FORTY = 40;
    private static final int COUNTER_DIGITS = 4;

    /** The turtle's set of the approved mock-up. */
    private static final ColourSet TURTLE = new ColourSet(0x4E_9E_40, 0x8F_A8_4A, 0xC9_BC_86);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void fortyCardsRoundTrip() {
        Map<Identifier, AnimalCard> cards = HashMap.newHashMap(FORTY);
        for (int i = 0; i < FORTY; i++) {
            cards.put(
                    Identifier.fromNamespaceAndPath("projectnublar", "animal_" + i),
                    new AnimalCard(Diet.values()[i % Diet.values().length]));
        }
        AnimalCardSyncPayload payload = new AnimalCardSyncPayload(cards);
        RegistryFriendlyByteBuf buf = newBuffer();

        AnimalCardSyncPayload.STREAM_CODEC.encode(buf, payload);
        AnimalCardSyncPayload decoded = AnimalCardSyncPayload.STREAM_CODEC.decode(buf);

        assertEquals(payload, decoded);
        assertEquals(FORTY, decoded.cards().size());
        assertEquals(
                0, buf.readableBytes(), "the decoder must consume every byte the encoder wrote");
    }

    /**
     * The wire bytes of one card more than {@link AnimalCardSyncPayload#MAX_CARDS} fail the decode
     * with a {@link DecoderException}, which the map bound throws after it reads the count and
     * before it reads or allocates anything; the most cards decode. The constructor refuses one
     * card too many on the sending side as well.
     */
    @Test
    void oneCardAboveTheMostIsRejected() {
        int max = AnimalCardSyncPayload.MAX_CARDS;
        assertEquals(max, AnimalCardSyncPayload.STREAM_CODEC.decode(wireBytes(max)).cards().size());

        RegistryFriendlyByteBuf tooMany = wireBytes(max + 1);
        assertThrows(
                DecoderException.class, () -> AnimalCardSyncPayload.STREAM_CODEC.decode(tooMany));
        assertThrows(
                IllegalArgumentException.class, () -> new AnimalCardSyncPayload(cards(max + 1)));
    }

    /** A name that is no diet, also the right name in another case, fails the decode. */
    @Test
    void aDietWordThatNoCardHoldsFailsTheDecode() {
        for (String word : new String[] {"grass", "Carnivore"}) {
            RegistryFriendlyByteBuf buf = newBuffer();
            buf.writeVarInt(1);
            buf.writeIdentifier(Identifier.fromNamespaceAndPath("minecraft", "cow"));
            buf.writeUtf(word);

            assertThrows(
                    DecoderException.class,
                    () -> AnimalCardSyncPayload.STREAM_CODEC.decode(buf),
                    word);
        }
    }

    /** A diet travels as its lowercase name, the word of a card file, never as its ordinal. */
    @Test
    void aDietTravelsAsItsLowercaseName() {
        for (Diet diet : Diet.values()) {
            RegistryFriendlyByteBuf buf = newBuffer();

            AnimalCard.STREAM_CODEC.encode(buf, new AnimalCard(diet));

            assertEquals(diet.name().toLowerCase(Locale.ROOT), buf.readUtf());
            assertFalse(buf.readBoolean(), "the card has no colours");
            assertEquals(0, buf.readableBytes(), diet.toString());
        }
    }

    /**
     * The most cards, each with an id as long as the longest entity type id of the game, the
     * longest diet word and a colour set, stay under the clientbound payload limit.
     */
    @Test
    void theMostCardsWithTheLongestIdsStayUnderTheClientboundLimit() {
        String longestId = "";
        for (Identifier id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            if (id.getPath().length() > longestId.length()) {
                longestId = id.getPath();
            }
        }
        assertTrue(longestId.length() > COUNTER_DIGITS, longestId);
        String stem = longestId.substring(0, longestId.length() - COUNTER_DIGITS);
        Diet longestDiet = Diet.CARNIVORE;
        for (Diet diet : Diet.values()) {
            if (diet.getSerializedName().length() > longestDiet.getSerializedName().length()) {
                longestDiet = diet;
            }
        }
        Map<Identifier, AnimalCard> cards = HashMap.newHashMap(AnimalCardSyncPayload.MAX_CARDS);
        for (int i = 0; i < AnimalCardSyncPayload.MAX_CARDS; i++) {
            String path = stem + String.format(Locale.ROOT, "%0" + COUNTER_DIGITS + "d", i);
            cards.put(
                    Identifier.fromNamespaceAndPath("minecraft", path),
                    new AnimalCard(longestDiet, Optional.of(TURTLE)));
        }
        RegistryFriendlyByteBuf buf = newBuffer();

        AnimalCardSyncPayload.STREAM_CODEC.encode(buf, new AnimalCardSyncPayload(cards));

        int bytes = buf.readableBytes();
        assertTrue(
                bytes < CLIENTBOUND_LIMIT_BYTES,
                AnimalCardSyncPayload.MAX_CARDS + " cards took " + bytes + " bytes");
    }

    /** A sync with a coloured card and a plain one reads back equal, to the last byte. */
    @Test
    void aCardRoundTripsWithAndWithoutColours() {
        AnimalCardSyncPayload payload =
                new AnimalCardSyncPayload(
                        Map.of(
                                Identifier.fromNamespaceAndPath("minecraft", "turtle"),
                                new AnimalCard(Diet.HERBIVORE, Optional.of(TURTLE)),
                                Identifier.fromNamespaceAndPath("minecraft", "cat"),
                                new AnimalCard(Diet.CARNIVORE)));
        RegistryFriendlyByteBuf buf = newBuffer();

        AnimalCardSyncPayload.STREAM_CODEC.encode(buf, payload);
        AnimalCardSyncPayload decoded = AnimalCardSyncPayload.STREAM_CODEC.decode(buf);

        assertEquals(payload, decoded);
        assertEquals(0, buf.readableBytes());
    }

    /**
     * A card's colours follow its diet word as one flag and, when it is set, exactly three RGB
     * numbers of three bytes each; a card with no colours sends the flag alone.
     */
    @Test
    void theColoursTravelAsThreeRgbNumbersOrNone() {
        RegistryFriendlyByteBuf coloured = newBuffer();
        AnimalCard.STREAM_CODEC.encode(
                coloured, new AnimalCard(Diet.HERBIVORE, Optional.of(TURTLE)));

        assertEquals("herbivore", coloured.readUtf());
        assertTrue(coloured.readBoolean(), "the card has colours");
        for (int rgb : new int[] {TURTLE.first(), TURTLE.second(), TURTLE.third()}) {
            assertEquals(rgb, coloured.readUnsignedMedium());
        }
        assertEquals(0, coloured.readableBytes(), "three numbers, no more");

        RegistryFriendlyByteBuf plain = newBuffer();
        AnimalCard.STREAM_CODEC.encode(plain, new AnimalCard(Diet.HERBIVORE));

        assertEquals("herbivore", plain.readUtf());
        assertFalse(plain.readBoolean(), "the card has no colours");
        assertEquals(0, plain.readableBytes(), "no numbers");
    }

    /** A set flag with fewer than three numbers after it fails the decode. */
    @Test
    void fewerThanThreeNumbersFailTheDecode() {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeUtf("herbivore");
        buf.writeBoolean(true);
        buf.writeMedium(TURTLE.first());
        buf.writeMedium(TURTLE.second());

        assertThrows(IndexOutOfBoundsException.class, () -> AnimalCard.STREAM_CODEC.decode(buf));
    }

    /** The wire format written by hand: the count, then {@code count} cards. */
    private static RegistryFriendlyByteBuf wireBytes(int count) {
        RegistryFriendlyByteBuf buf = newBuffer();
        buf.writeVarInt(count);
        for (Map.Entry<Identifier, AnimalCard> card : cards(count).entrySet()) {
            buf.writeIdentifier(card.getKey());
            AnimalCard.STREAM_CODEC.encode(buf, card.getValue());
        }
        return buf;
    }

    private static Map<Identifier, AnimalCard> cards(int count) {
        Map<Identifier, AnimalCard> cards = HashMap.newHashMap(count);
        for (int i = 0; i < count; i++) {
            cards.put(
                    Identifier.fromNamespaceAndPath("projectnublar", "animal_" + i),
                    new AnimalCard(Diet.HERBIVORE));
        }
        return cards;
    }

    private static RegistryFriendlyByteBuf newBuffer() {
        return RegistryFriendlyByteBuf.decorator(RegistryAccess.EMPTY)
                .apply(new FriendlyByteBuf(Unpooled.buffer()));
    }
}
