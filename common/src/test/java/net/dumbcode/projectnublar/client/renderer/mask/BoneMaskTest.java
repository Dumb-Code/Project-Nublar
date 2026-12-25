package net.dumbcode.projectnublar.client.renderer.mask;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Which bones a masked pass draws, and which it only passes through. */
class BoneMaskTest {
    private static final int SIZE = 8;

    /** A chain root, neck, head, eye and a tail beside it; each has one face of 2 x 2 texels. */
    private static final ModelSurface SURFACE =
            ModelSurface.of(
                    List.of(
                            face("root", 0, 0),
                            face("neck", 2, 0),
                            face("head", 4, 0),
                            face("eye", 6, 0),
                            face("tail", 0, 4)),
                    Map.of("neck", "root", "head", "neck", "eye", "head", "tail", "root"),
                    SIZE,
                    2);

    @Test
    void aBoneWithATexelInItsUvBoxDraws() {
        BoneMask mask = BoneMask.scan(SURFACE, texel(3, 1, 0xFFFFFFFF));

        assertTrue(mask.draws("neck"));
        assertFalse(mask.draws("head"));
        assertFalse(mask.draws("root"));
        assertFalse(mask.isBad());
    }

    @Test
    void aTexelOfAlphaOneCounts() {
        assertTrue(BoneMask.scan(SURFACE, texel(0, 5, 0x01FFFFFF)).draws("tail"));
    }

    @Test
    void aClearBoneWithADrawingGrandchildIsWalkedAndNotDrawn() {
        BoneMask mask = BoneMask.scan(SURFACE, texel(6, 0, 0xFFFFFFFF));

        assertTrue(mask.draws("eye"));
        assertTrue(mask.walks("eye"));
        assertFalse(mask.draws("head"), "the texel is the first one right of the box of the head");
        assertTrue(mask.walks("neck"));
        assertFalse(mask.draws("neck"));
        assertTrue(mask.walks("root"));
        assertFalse(mask.walks("tail"));
    }

    /** The texel lies on no face; a texel of alpha 0 on a face is no texel at all. */
    @Test
    void aMaskWithNoDrawingBoneIsBad() {
        assertTrue(BoneMask.scan(SURFACE, texel(7, 7, 0xFFFFFFFF)).isBad());
        assertTrue(BoneMask.scan(SURFACE, texel(3, 1, 0x00FFFFFF)).isBad());
        assertTrue(BoneMask.ofBones(SURFACE, Set.of("horn")).isBad());
    }

    @Test
    void aMaskOfNamedBonesWalksOnlyToThem() {
        BoneMask mask = BoneMask.ofBones(SURFACE, Set.of("head"));

        assertTrue(mask.draws("head"));
        assertTrue(mask.walks("head"));
        assertTrue(mask.walks("neck"));
        assertFalse(mask.draws("neck"));
        assertTrue(mask.walks("root"));
        assertFalse(mask.walks("eye"));
        assertFalse(mask.walks("tail"));
    }

    private static ModelSurface.Face face(String bone, int u, int v) {
        return new ModelSurface.Face(bone, new float[12], u, v, u + 2, v + 2);
    }

    private static Occupancy texel(int x, int y, int argb) {
        int[] file = new int[SIZE * SIZE];
        file[y * SIZE + x] = argb;
        return Occupancy.of(file, SIZE, SIZE);
    }
}
