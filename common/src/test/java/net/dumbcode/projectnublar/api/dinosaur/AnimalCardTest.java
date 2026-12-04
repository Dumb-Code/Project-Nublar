package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard.Diet;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The client half of {@link AnimalCard}: the synced cards go when the client leaves a server, and
 * the loaded cards of an integrated server stay. The test puts back the loaded cards that were
 * there before and leaves no synced card.
 */
class AnimalCardTest {
    private static final Identifier COW = Identifier.fromNamespaceAndPath("minecraft", "cow");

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
}
