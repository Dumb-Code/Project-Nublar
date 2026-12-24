package net.dumbcode.projectnublar.client.renderer.mask;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The count of painted texels that show on no face of a model. */
class CoverageAuditTest {
    /** One face covers the texels 1 to 2 of the rows 1 to 2, of a skin of 4 x 4 texels. */
    private static final ModelSurface SURFACE =
            ModelSurface.of(
                    List.of(new ModelSurface.Face("body", new float[12], 1, 1, 3, 3)),
                    Map.of(),
                    4,
                    4);

    @Test
    void aTexelOutsideEveryUvBoxIsCounted() {
        int[] argb = new int[16];
        argb[5] = 0xFFFFFFFF;
        argb[10] = 0xFFFFFFFF;
        assertEquals(0, CoverageAudit.strayTexels(SURFACE, SparseLayer.of(argb, 4, 4)));

        argb[7] = 0xFFFFFFFF;
        argb[13] = 0xFFFFFFFF;
        assertEquals(2, CoverageAudit.strayTexels(SURFACE, SparseLayer.of(argb, 4, 4)));
    }
}
