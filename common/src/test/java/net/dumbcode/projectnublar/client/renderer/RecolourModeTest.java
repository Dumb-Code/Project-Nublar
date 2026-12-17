package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.LayerTint;
import net.dumbcode.projectnublar.client.renderer.layer.LayerVertexColours;
import net.dumbcode.projectnublar.client.renderer.layer.RecolourMask;
import org.junit.jupiter.api.Test;

/**
 * The lead's rule for shader packs (F1.5 Task 8c, "try Iris's own hook"): with no Iris, or Iris
 * with no pack, the layers draw recoloured; with a pack in use and the pipelines handed to Iris,
 * they draw their grey mask with a tint; when any step of the hook failed, every layer draws as
 * before Task 8c, never invisible. Iris itself is not on the test class path: only the choice is
 * tested here.
 */
class RecolourModeTest {
    private static final int PACKED = 0xFF0D8866;
    private static final int COLOUR = 0x80462C20;

    @Test
    void withNoIrisTheLayersDrawRecoloured() {
        assertEquals(RecolourMode.RECOLOUR, RecolourMode.choose(false, false, false));
    }

    @Test
    void withIrisAndNoShaderPackTheLayersDrawRecoloured() {
        assertEquals(RecolourMode.RECOLOUR, RecolourMode.choose(true, true, false));
    }

    @Test
    void withAShaderPackAndThePipelinesHandedToIrisTheLayersDrawTheirMaskWithATint() {
        assertEquals(RecolourMode.PACK_TINT, RecolourMode.choose(true, true, true));
    }

    @Test
    void whenTheHookFailedEveryLayerDrawsAsBefore() {
        assertEquals(RecolourMode.VANILLA, RecolourMode.choose(true, false, true));
        assertEquals(RecolourMode.VANILLA, RecolourMode.choose(true, false, false));
    }

    @Test
    void eachModeGivesItsVertexColourAndALayerWithNoColourAlwaysDrawsAsBefore() {
        LayerVertexColours colours =
                LayerVertexColours.of(
                        new int[] {PACKED, LayerTint.NONE},
                        new int[] {COLOUR, COLOUR},
                        new boolean[] {true, true});

        assertEquals(PACKED, RecolourMode.RECOLOUR.vertexColour(colours, 0));
        assertEquals(RecolourMask.tint(COLOUR), RecolourMode.PACK_TINT.vertexColour(colours, 0));
        assertNull(RecolourMode.VANILLA.vertexColour(colours, 0));
        for (RecolourMode mode : RecolourMode.values()) {
            assertNull(mode.vertexColour(colours, 1), mode.name());
        }
    }

    @Test
    void theHookPrefersAnEntityProgramElseTextured() {
        String[] withEntities = {"BASIC", "TEXTURED", "ENTITIES", "ENTITIES_TRANSLUCENT"};
        String[] texturedOnly = {"BASIC", "TEXTURED"};

        assertEquals(2, IrisHook.firstWanted(withEntities, IrisHook.CUTOUT_PROGRAMS));
        assertEquals(3, IrisHook.firstWanted(withEntities, IrisHook.TRANSLUCENT_PROGRAMS));
        assertEquals(1, IrisHook.firstWanted(texturedOnly, IrisHook.TRANSLUCENT_PROGRAMS));
        assertEquals(-1, IrisHook.firstWanted(new String[] {"BASIC"}, List.of("TEXTURED")));
    }
}
