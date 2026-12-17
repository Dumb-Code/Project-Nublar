package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard.ColourSet;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard.Diet;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The client half of {@link AnimalCard}: the synced cards go when the client leaves a server, and
 * the loaded cards of an integrated server stay. The test puts back the loaded cards that were
 * there before and leaves no synced card.
 *
 * <p>The card's file form ({@link AnimalCard#CODEC}): the optional {@code colours} key holds
 * exactly three RGB numbers, and a card with no {@code colours} reads and writes as before.
 */
class AnimalCardTest {
    private static final Identifier COW = Identifier.fromNamespaceAndPath("minecraft", "cow");

    /** The turtle's set of the approved mock-up. */
    private static final ColourSet TURTLE = new ColourSet(0x4E_9E_40, 0x8F_A8_4A, 0xC9_BC_86);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void clearSyncedRemovesWhatTheServerSentAndKeepsTheLoadedCards() {
        Map<Identifier, AnimalCard> before = AnimalCard.loaded();
        Map<Identifier, AnimalCard> cards = Map.of(COW, new AnimalCard(Diet.HERBIVORE));
        try {
            AnimalCard.publishLoaded(cards);
            AnimalCard.acceptSynced(cards);
            assertEquals(new AnimalCard(Diet.HERBIVORE), AnimalCard.of(EntityTypes.COW));

            AnimalCard.clearSynced();

            assertNull(AnimalCard.of(EntityTypes.COW), "the synced cow card is gone");
            assertEquals(cards, AnimalCard.loaded(), "the loaded cards stay");
        } finally {
            AnimalCard.publishLoaded(before);
            AnimalCard.clearSynced();
        }
    }

    /**
     * A card with colours writes them as a list of three numbers under {@code colours} and reads
     * back equal; a card with none writes no {@code colours} key and reads back equal.
     */
    @Test
    void theSaveRoundTripsWithAndWithoutColours() {
        AnimalCard coloured = new AnimalCard(Diet.HERBIVORE, Optional.of(TURTLE));
        AnimalCard plain = new AnimalCard(Diet.CARNIVORE);

        JsonElement colouredJson =
                AnimalCard.CODEC.encodeStart(JsonOps.INSTANCE, coloured).getOrThrow();
        JsonElement plainJson = AnimalCard.CODEC.encodeStart(JsonOps.INSTANCE, plain).getOrThrow();

        assertEquals(
                JsonParser.parseString(
                        "{\"diet\": \"herbivore\", \"colours\": [5152320, 9414730, 13220998]}"),
                colouredJson);
        assertEquals(JsonParser.parseString("{\"diet\": \"carnivore\"}"), plainJson);
        assertEquals(coloured, AnimalCard.CODEC.parse(JsonOps.INSTANCE, colouredJson).getOrThrow());
        assertEquals(plain, AnimalCard.CODEC.parse(JsonOps.INSTANCE, plainJson).getOrThrow());
    }

    /** A card file of before the colours key, a diet alone, reads as a card with no colours. */
    @Test
    void aCardWithNoColoursStillLoads() {
        AnimalCard card = parse("{\"diet\": \"herbivore\"}").getOrThrow();

        assertEquals(new AnimalCard(Diet.HERBIVORE), card);
        assertEquals(Optional.empty(), card.colours());
    }

    /**
     * Four colours fail the read, and so do two, a number that is no RGB colour and a word; a set
     * cannot be made with a value outside 0 to {@code 0xFF_FF_FF}.
     */
    @Test
    void fourColoursAreRefused() {
        for (String colours :
                new String[] {
                    "[1, 2, 3, 4]", "[1, 2]", "[]", "[1, 2, 16777216]", "[-1, 2, 3]", "\"red\""
                }) {
            assertTrue(
                    parse("{\"diet\": \"herbivore\", \"colours\": " + colours + "}").isError(),
                    colours);
        }
        assertThrows(IllegalArgumentException.class, () -> new ColourSet(0x1_00_00_00, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new ColourSet(0, -1, 0));
        assertThrows(IllegalArgumentException.class, () -> new ColourSet(0, 0, 0x1_00_00_00));
    }

    /** The lowest and the highest RGB colour, black and white, make a set. */
    @Test
    void blackAndWhiteMakeASet() {
        ColourSet set = new ColourSet(0x00_00_00, 0xFF_FF_FF, 0x7F_7F_7F);

        assertEquals(0x00_00_00, set.first());
        assertEquals(0xFF_FF_FF, set.second());
        assertEquals(0x7F_7F_7F, set.third());
        assertFalse(
                parse("{\"diet\": \"omnivore\", \"colours\": [0, 16777215, 8355711]}").isError());
    }

    /**
     * The set of a coat by the rule of the card files: the second colour, or the first one 25 %
     * darker; the first one 45 % darker. The donkey's and the cod's sets are the card files' own.
     */
    @Test
    void ofCoatFollowsTheProvidersRule() {
        assertEquals(
                new ColourSet(0x8A_76_66, 0x67_58_4C, 0x4B_40_38),
                ColourSet.ofCoat(List.of(0x8A_76_66)));
        assertEquals(
                new ColourSet(0xAF_98_78, 0x77_5B_49, 0x60_53_42),
                ColourSet.ofCoat(List.of(0xAF_98_78, 0x77_5B_49)));
        assertEquals(
                new ColourSet(0xAF_98_78, 0x77_5B_49, 0x60_53_42),
                ColourSet.ofCoat(List.of(0xFF_AF_98_78, 0xFF_77_5B_49, 0x11_22_33)),
                "opaque colours and a third one");
        assertThrows(NoSuchElementException.class, () -> ColourSet.ofCoat(List.of()));
    }

    private static DataResult<AnimalCard> parse(String json) {
        return AnimalCard.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json));
    }
}
