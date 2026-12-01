package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The nine quads of a frame drawn in the world: together they cover the frame's rectangle once,
 * and the corners keep the source's border size and texture corner.
 */
class WorldNineSliceTest {

    private static final float TOLERANCE = 1.0E-6F;

    @Test
    void nineQuadsCoverTheRectangle() {
        List<float[]> quads = quads(60.0F, 20.0F, 4, 16);
        assertEquals(9, quads.size());
        float area = 0.0F;
        for (float[] quad : quads) {
            area += (quad[2] - quad[0]) * (quad[3] - quad[1]);
        }
        assertEquals(1_200.0F, area, TOLERANCE);
        for (int i = 0; i < quads.size(); i++) {
            for (int j = i + 1; j < quads.size(); j++) {
                assertEquals(0.0F, overlap(quads.get(i), quads.get(j)), TOLERANCE,
                        "quads " + i + " and " + j + " overlap");
            }
        }
    }

    @Test
    void cornersKeepTheirSize() {
        float[] first = quads(60.0F, 20.0F, 4, 16).getFirst();
        assertArrayEquals(new float[] {0.0F, 0.0F, 4.0F, 4.0F, 0.0F, 0.0F, 0.25F, 0.25F}, first,
                TOLERANCE);
    }

    @Test
    void aFrameSmallerThanItsBordersThrows() {
        WorldNineSlice.QuadSink ignore = (x0, y0, x1, y1, u0, v0, u1, v1) -> { };
        assertThrows(IllegalArgumentException.class,
                () -> WorldNineSlice.quads(7.0F, 20.0F, 4, 16, ignore));
        assertThrows(IllegalArgumentException.class,
                () -> WorldNineSlice.quads(60.0F, 7.0F, 4, 16, ignore));
    }

    private static List<float[]> quads(float width, float height, int border, int sourceSize) {
        List<float[]> quads = new ArrayList<>();
        WorldNineSlice.quads(width, height, border, sourceSize,
                (x0, y0, x1, y1, u0, v0, u1, v1) -> quads.add(
                        new float[] {x0, y0, x1, y1, u0, v0, u1, v1}));
        return quads;
    }

    /** Returns the area that two quads share. */
    private static float overlap(float[] a, float[] b) {
        float width = Math.min(a[2], b[2]) - Math.max(a[0], b[0]);
        float height = Math.min(a[3], b[3]) - Math.max(a[1], b[1]);
        return width <= 0.0F || height <= 0.0F ? 0.0F : width * height;
    }
}
