package net.dumbcode.projectnublar.client.renderer.mask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The texels of a layer file that show on the animal. */
class SparseLayerTest {
    @Test
    void alphaTwentyFiveIsLeftOutAndTwentySixIsKept() {
        int[] argb = {0x19112233, 0x1A445566, 0, 0xFF778899, 0x80AABBCC, 0};
        SparseLayer layer = SparseLayer.of(argb, 3, 2);

        assertEquals(3, layer.size());
        assertEquals(1, layer.index(0));
        assertEquals(0x1A445566, layer.argb(0));
        assertEquals(3, layer.index(1));
        assertEquals(0xFF778899, layer.argb(1));
        assertEquals(4, layer.index(2));
        assertEquals(0x80AABBCC, layer.argb(2));
    }

    /** The crest has the left half of a skin of 4 x 4 texels, the body the right half. */
    @Test
    void aLayerWithoutTheTexelsOfABoneKeepsEveryOtherTexel() {
        int[] argb = new int[16];
        argb[0] = 0xFF000001;
        argb[2] = 0xFF000002;
        argb[5] = 0xFF000003;
        argb[15] = 0xFF000004;
        ModelSurface surface =
                ModelSurface.of(
                        List.of(
                                new ModelSurface.Face("crest", new float[12], 0, 0, 2, 4),
                                new ModelSurface.Face("body", new float[12], 2, 0, 4, 4)),
                        Map.of("crest", "body"),
                        4,
                        4);

        SparseLayer layer =
                SparseLayer.of(argb, 4, 4).without(Occupancy.ofBones(surface, Set.of("crest")));

        assertEquals(2, layer.size());
        assertEquals(2, layer.index(0));
        assertEquals(0xFF000002, layer.argb(0));
        assertEquals(15, layer.index(1));
        assertEquals(0xFF000004, layer.argb(1));
    }
}
