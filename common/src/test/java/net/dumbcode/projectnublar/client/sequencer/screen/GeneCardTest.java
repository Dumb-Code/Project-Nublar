package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

/** When the gene name of the card has a tooltip with the full name. */
class GeneCardTest {
    @Test
    void aShortOrACutNameHasTheFullNameAsItsTooltip() {
        FittedText shortName = tip("Stomach capacity", "Stomach");
        assertTrue(shortName.cut(), "a short name");
        assertEquals("Stomach capacity", shortName.full().getString());

        FittedText cutName = tip("Intelligence", "Intelli…");
        assertTrue(cutName.cut(), "a cut name");
        assertEquals("Intelligence", cutName.full().getString());
    }

    @Test
    void aNameThatSaysItAllHasNoTooltip() {
        assertFalse(tip("Speed", "Speed").cut());
    }

    private static FittedText tip(String fullName, String shownName) {
        Component shown = Component.literal(shownName);
        FittedText name = new FittedText(shown, shown, 40, false);
        return GeneCard.withFullName(name, Component.literal(fullName));
    }
}
