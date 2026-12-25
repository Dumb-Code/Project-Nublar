package net.dumbcode.projectnublar.client.renderer.mask;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A small animal of boxes for the patch tests: even on both sides of x = 0, with no eye bone, and
 * with a texture box of its own for every face, so no texture block lies on two faces.
 */
final class BoxAnimal {
    static final int SKIN = 512;
    static final int GRID = 4;
    private static final int COLUMNS = SKIN / GRID;

    private static final Map<String, String> PARENTS =
            Map.ofEntries(
                    Map.entry("chest", "body"),
                    Map.entry("neck1", "body"),
                    Map.entry("head", "neck1"),
                    Map.entry("snout1", "head"),
                    Map.entry("tail1", "body"),
                    Map.entry("tail2", "tail1"),
                    Map.entry("tail3", "tail2"),
                    Map.entry("bicepLeft", "body"),
                    Map.entry("bicepRight", "body"),
                    Map.entry("thighLeft", "body"),
                    Map.entry("thighRight", "body"),
                    Map.entry("footLeft", "thighLeft"),
                    Map.entry("footRight", "thighRight"));

    private final List<ModelSurface.Face> faces = new ArrayList<>();
    private int nextColumn;
    private int nextRow;
    private int rowHeight;

    private BoxAnimal() {}

    static ModelSurface surface() {
        BoxAnimal animal = new BoxAnimal();
        animal.box("body", -6, 12, -16, 6, 24, 16);
        animal.box("chest", -5, 9, -15, 5, 12, -5);
        animal.box("neck1", -3, 18, -24, 3, 24, -16);
        animal.box("head", -4, 18, -34, 4, 26, -24);
        animal.box("snout1", -3, 18, -42, 3, 22, -34);
        animal.box("tail1", -4, 16, 16, 4, 23, 26);
        animal.box("tail2", -3, 17, 26, 3, 22, 36);
        animal.box("tail3", -2, 18, 36, 2, 21, 46);
        animal.box("bicepLeft", -8, 6, -14, -6, 14, -10);
        animal.box("bicepRight", 6, 6, -14, 8, 14, -10);
        animal.box("thighLeft", -6, 4, 4, -2, 12, 10);
        animal.box("thighRight", 2, 4, 4, 6, 12, 10);
        animal.box("footLeft", -6, 0, 2, -2, 4, 10);
        animal.box("footRight", 2, 0, 2, 6, 4, 10);
        return ModelSurface.of(animal.faces, PARENTS, SKIN, GRID);
    }

    /**
     * The eyes layer: one texture block on each side of the head, the third from its front edge and
     * the third from its top.
     */
    static Occupancy eyes(ModelSurface surface) {
        int[] argb = new int[SKIN * SKIN];
        for (int i = 0; i < surface.size(); i++) {
            boolean isEye =
                    surface.boneOf(i).equals("head")
                            && Math.abs(surface.point(0, i)) == 4 * 16
                            && surface.point(1, i) == 23 * 16 + 8
                            && surface.point(2, i) == -32 * 16 + 8;
            if (isEye) {
                fill(argb, surface.block(i), 0xFFFFAA00);
            }
        }
        return Occupancy.of(argb, SKIN, SKIN);
    }

    /** Paints all texels of a texture block. */
    static void fill(int[] argb, int block, int colour) {
        for (int v = 0; v < GRID; v++) {
            for (int u = 0; u < GRID; u++) {
                argb[(block / COLUMNS * GRID + v) * SKIN + block % COLUMNS * GRID + u] = colour;
            }
        }
    }

    private void box(String bone, int x0, int y0, int z0, int x1, int y1, int z1) {
        int w = x1 - x0;
        int h = y1 - y0;
        int d = z1 - z0;
        // Top left corner, the right edge and the down edge of each side.
        face(bone, w, h, x1, y1, z0, -w, 0, 0, 0, -h, 0);
        face(bone, w, h, x0, y1, z1, w, 0, 0, 0, -h, 0);
        face(bone, d, h, x1, y1, z1, 0, 0, -d, 0, -h, 0);
        face(bone, d, h, x0, y1, z0, 0, 0, d, 0, -h, 0);
        face(bone, w, d, x0, y1, z0, w, 0, 0, 0, 0, d);
        face(bone, w, d, x0, y0, z1, w, 0, 0, 0, 0, -d);
    }

    private void face(String bone, int columns, int rows, int... p) {
        if (nextColumn + columns > COLUMNS) {
            nextColumn = 0;
            nextRow += rowHeight;
            rowHeight = 0;
        }
        float[] corners = new float[12];
        for (int axis = 0; axis < 3; axis++) {
            corners[axis] = p[axis];
            corners[3 + axis] = p[axis] + p[3 + axis];
            corners[6 + axis] = p[axis] + p[3 + axis] + p[6 + axis];
            corners[9 + axis] = p[axis] + p[6 + axis];
        }
        faces.add(
                new ModelSurface.Face(
                        bone,
                        corners,
                        nextColumn * GRID,
                        nextRow * GRID,
                        (nextColumn + columns) * GRID,
                        (nextRow + rows) * GRID));
        nextColumn += columns;
        rowHeight = Math.max(rowHeight, rows);
    }
}
