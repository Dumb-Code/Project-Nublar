package net.dumbcode.projectnublar.client.ghost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

/** The colours of the ghosts, as on the approved page ghosts-and-arms ("strong"). */
class GhostTintTest {
    private static final int BLUE = 0x3399FF;

    @Test
    void aBlackTexelGetsColour() {
        assertEquals(0x1D568F, GhostTint.mix(0x000000, BLUE));
    }

    @Test
    void aMidTexelIsMixed() {
        assertEquals(0x4391DF, GhostTint.mix(0x808080, BLUE));
    }

    @Test
    void aWhiteTexelStaysBright() {
        assertEquals(0x69CCFF, GhostTint.mix(0xFFFFFF, BLUE));
    }

    @Test
    void theFourColoursAndTheStrengthAreThoseOfThePage() {
        assertEquals(BLUE, GhostTint.MACHINE_RGB);
        assertEquals(0x55FF55, GhostTint.GENERATOR_RGB);
        assertEquals(0xFF891C, GhostTint.VEHICLE_RGB);
        assertEquals(0xFF5555, GhostTint.BLOCKED_RGB);
        assertEquals(0.78F, GhostTint.MIX);
        assertEquals(0.50F, GhostTint.ALPHA);
    }

    @Test
    void theSecondCallGivesTheSameTexture() {
        List<Identifier> loaded = new ArrayList<>();
        Identifier nest = Constants.modLoc("textures/block/ghost_tint_test.png");
        Identifier blue = GhostTint.texture(nest, BLUE, (copy, _) -> loaded.add(copy));
        assertSame(blue, GhostTint.texture(nest, BLUE, (copy, _) -> loaded.add(copy)));
        assertEquals(List.of(blue), loaded);

        Identifier red =
                GhostTint.texture(nest, GhostTint.BLOCKED_RGB, (copy, _) -> loaded.add(copy));
        assertNotEquals(blue, red);
        assertEquals(List.of(blue, red), loaded);
    }
}
