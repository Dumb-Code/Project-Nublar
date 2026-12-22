package net.dumbcode.projectnublar.client.printer;

import static net.dumbcode.projectnublar.client.printer.EggCutMath.CUT;
import static net.dumbcode.projectnublar.client.printer.EggCutMath.DROPPED;
import static net.dumbcode.projectnublar.client.printer.EggCutMath.KEPT;
import static net.dumbcode.projectnublar.client.printer.EggCutMath.cut;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** The cut keeps the texture in place and closes only the shell below the needle. */
final class EggCutMathTest {
    private static float[] side() {
        return new float[] {0, 4, 1, 0, 0, 1, 2, 0, 1, 2, 4, 1};
    }

    private static float[] texture() {
        return new float[] {0, 0, 0, 4, 2, 4, 2, 0};
    }

    @Test
    void aQuadUnderTheCutIsKept() {
        float[] xyz = side();
        float[] uv = texture();
        assertEquals(KEPT, cut(xyz, uv, 5));
        assertEquals(KEPT, cut(xyz, uv, 4));
        assertArrayEquals(side(), xyz);
        assertArrayEquals(texture(), uv);
    }

    @Test
    void aQuadOverTheCutIsDropped() {
        float[] xyz = side();
        float[] uv = texture();
        assertEquals(DROPPED, cut(xyz, uv, -1));
        assertEquals(DROPPED, cut(xyz, uv, 0));
        assertArrayEquals(side(), xyz);
        assertArrayEquals(texture(), uv);
    }

    @Test
    void aSideQuadIsCutAndItsTexturePointsMoveWithIt() {
        float[] xyz = side();
        float[] uv = texture();
        assertEquals(CUT, cut(xyz, uv, 1));
        assertArrayEquals(new float[] {0, 1, 1, 0, 0, 1, 2, 0, 1, 2, 1, 1}, xyz);
        assertArrayEquals(new float[] {0, 3, 0, 4, 2, 4, 2, 3}, uv);
    }

    @Test
    void aTopFaceOnTheCutIsDropped() {
        float[] top = {0, 1, 0, 0, 1, 2, 2, 1, 2, 2, 1, 0};
        assertEquals(DROPPED, cut(top, texture(), 1));
    }

    @Test
    void aBottomFaceOnTheCutIsDropped() {
        float[] bottom = {0, 1, 2, 0, 1, 0, 2, 1, 0, 2, 1, 2};
        assertEquals(DROPPED, cut(bottom, texture(), 1));
    }

    @Test
    void aBottomFaceUnderTheCutIsKept() {
        float[] bottom = {0, 1, 2, 0, 1, 0, 2, 1, 0, 2, 1, 2};
        assertEquals(KEPT, cut(bottom, texture(), 2));
    }

    @Test
    void theCutNeverMovesACornerUnderIt() {
        // Start on a lower corner and turn the texture so both coordinates vary along an edge.
        float[] xyz = {2, 2, 0, 2, 2, 3, 2, 6, 3, 2, 6, 0};
        float[] uv = {8, 1, 0, 4, 4, 0, 0, 5};
        assertEquals(CUT, cut(xyz, uv, 3));
        assertArrayEquals(new float[] {2, 2, 0, 2, 2, 3, 2, 3, 3, 2, 3, 0}, xyz);
        assertArrayEquals(new float[] {8, 1, 0, 4, 1, 3, 6, 2}, uv);
    }

    @Test
    void atEachBoxEdgeOfTheFiveModelsTheCapIsTheShellUnderTheCut() throws IOException {
        for (String egg : EggPrintFilesTest.EGGS) {
            JsonArray shell = EggPrintFilesTest.elements(egg);
            JsonArray stamp = EggPrintFilesTest.elements(egg + "_stamp");
            SortedSet<Float> edges = new TreeSet<>();
            for (JsonArray boxes : List.of(shell, stamp)) {
                for (JsonElement box : boxes) {
                    edges.add(coordinate(box, "from", 1));
                    edges.add(coordinate(box, "to", 1));
                }
            }

            float previous = edges.first();
            for (float edge : edges) {
                if (edge > previous) {
                    checkCap(egg, shell, stamp, (previous + edge) / 2);
                }
                checkCap(egg, shell, stamp, edge);
                previous = edge;
            }
        }
    }

    private static void checkCap(String egg, JsonArray shell, JsonArray stamp, float height) {
        EggCutMath.Cap cap = new EggCutMath.Cap();
        cutFaces(cap, shell, height, true);
        cutFaces(cap, stamp, height, false);
        String label = egg + " at " + height;
        if (height == 0) {
            assertTrue(cap.isEmpty(), label);
            return;
        }
        assertFalse(cap.isEmpty(), label);

        // Work from solid boxes, independently of the faces that survived the cut.
        float minX = Float.POSITIVE_INFINITY;
        float minZ = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float maxZ = Float.NEGATIVE_INFINITY;
        for (JsonElement box : shell) {
            if (coordinate(box, "from", 1) < height && coordinate(box, "to", 1) >= height) {
                minX = Math.min(minX, coordinate(box, "from", 0));
                minZ = Math.min(minZ, coordinate(box, "from", 2));
                maxX = Math.max(maxX, coordinate(box, "to", 0));
                maxZ = Math.max(maxZ, coordinate(box, "to", 2));
            }
        }
        assertEquals(minX, cap.minX, label);
        assertEquals(minZ, cap.minZ, label);
        assertEquals(maxX, cap.maxX, label);
        assertEquals(maxZ, cap.maxZ, label);
        if (egg.equals("tyrannosaurus") && height == 1) {
            assertEquals(3F, cap.maxX - cap.minX);
            assertEquals(3F, cap.maxZ - cap.minZ);
        }
    }

    private static void cutFaces(EggCutMath.Cap cap, JsonArray boxes, float height, boolean shell) {
        for (JsonElement box : boxes) {
            JsonObject faces = box.getAsJsonObject().getAsJsonObject("faces");
            for (String face : faces.keySet()) {
                float[] xyz = corners(box, face);
                int result = cut(xyz, texture(), height);
                EggCutMath.includeInCap(cap, xyz, height, result, shell, face.equals("up"));
            }
        }
    }

    private static float[] corners(JsonElement box, String face) {
        float x = coordinate(box, "from", 0);
        float y = coordinate(box, "from", 1);
        float z = coordinate(box, "from", 2);
        float right = coordinate(box, "to", 0);
        float top = coordinate(box, "to", 1);
        float back = coordinate(box, "to", 2);
        return switch (face) {
            case "up" -> new float[] {x, top, z, x, top, back, right, top, back, right, top, z};
            case "down" -> new float[] {x, y, back, x, y, z, right, y, z, right, y, back};
            case "north" -> new float[] {right, top, z, right, y, z, x, y, z, x, top, z};
            case "south" ->
                    new float[] {x, top, back, x, y, back, right, y, back, right, top, back};
            case "west" -> new float[] {x, top, z, x, y, z, x, y, back, x, top, back};
            case "east" ->
                    new float[] {right, top, back, right, y, back, right, y, z, right, top, z};
            default -> throw new AssertionError(face);
        };
    }

    private static float coordinate(JsonElement box, String edge, int axis) {
        return box.getAsJsonObject().getAsJsonArray(edge).get(axis).getAsFloat();
    }

    @Test
    void theStampNeverWidensTheCap() {
        EggCutMath.Cap cap = new EggCutMath.Cap();
        float[] stamp = {-1, 4, 3, -1, 0, 3, 3, 0, 3, 3, 4, 3};
        int result = cut(stamp, texture(), 1);
        assertEquals(CUT, result);
        EggCutMath.includeInCap(cap, stamp, 1, result, false, false);
        assertTrue(cap.isEmpty());

        float[] top = {0, 1, 0, 0, 1, 2, 2, 1, 2, 2, 1, 0};
        EggCutMath.includeInCap(cap, top, 1, cut(top, texture(), 1), true, true);
        EggCutMath.includeInCap(cap, stamp, 1, result, false, false);
        assertEquals(0F, cap.minX);
        assertEquals(0F, cap.minZ);
        assertEquals(2F, cap.maxX);
        assertEquals(2F, cap.maxZ);
    }
}
