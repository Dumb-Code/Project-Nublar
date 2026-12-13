package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.minecraft.util.ARGB;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The base pass of a dinosaur draws opaque: a screen draws its animal into a picture whose alpha
 * it blends, so a clear base pass made the animal see-through there (lead, 2026-12-13).
 */
class DinosaurRendererTest {
    /** GeckoLib's colour of an animal that shows: opaque white. */
    private static final int SHOWN = 0xFFFFFFFF;

    /** GeckoLib's colour of an invisible animal that the player still sees: white, faint. */
    private static final int FAINT = 0x26FFFFFF;

    @BeforeAll
    static void bootstrap() {
        // The renderer class loads GeckoLib's and the game's renderer classes.
        TestBootstrap.ensure();
    }

    @Test
    void theBaseOfAnAnimalWithNoColourDrawsOpaqueWhite() {
        int unset = LayerColour.UNSET.argb();

        assertEquals(0, ARGB.alpha(unset));
        assertEquals(0xFFFFFFFF, DinosaurRenderer.baseColour(unset, SHOWN));
    }

    @Test
    void theBaseDrawsItsColourButNotItsOpacity() {
        int colour = new LayerColour(0x804020, 100, 40, 100).argb();

        assertEquals(ARGB.opaque(colour), DinosaurRenderer.baseColour(colour, SHOWN));
    }

    @Test
    void anInvisibleAnimalThatThePlayerSeesKeepsGeckoLibsFaintAlpha() {
        int colour = LayerColour.of(0x804020).argb();

        assertEquals(
                ARGB.color(ARGB.alpha(FAINT), colour),
                DinosaurRenderer.baseColour(colour, FAINT));
        assertEquals(FAINT, DinosaurRenderer.baseColour(LayerColour.UNSET.argb(), FAINT));
    }
}
