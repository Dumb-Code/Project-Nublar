package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.AnimalCard;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;

/**
 * The animal card data on a running server (engineering backlog F1.4 "The card shows real species
 * data"): the server's data pack load, through the reload listener that each loader registers,
 * reads a card file that ships in the mod.
 */
public final class AnimalCardGameTests {

    /**
     * The GameTest fixture card, {@code data/projectnublar/animal_card/gametest/card_probe.json}: a
     * herbivore card whose id names no entity type, so no animal ever shows it.
     */
    private static final Identifier PROBE = Constants.modLoc("gametest/card_probe");

    private AnimalCardGameTests() {}

    /** Checks that the server holds the fixture card with its diet word. */
    public static void theServerHoldsACardForAShippedFile(GameTestHelper helper) {
        helper.assertValueEqual(
                new AnimalCard("herbivore"),
                AnimalCard.all().get(PROBE),
                "the server's card of " + PROBE);
        helper.succeed();
    }
}
