package net.dumbcode.projectnublar.client.renderer.mask;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ModelSurfaceTest {
    private static final int SKIN = 32;
    private static final int GRID = 4;

    /** The left side of a cube of 2 units: x = -1, from y = 2 down to 0, from z = 0 to 2. */
    private static final ModelSurface.Face SIDE =
            new ModelSurface.Face(
                    "body", new float[] {-1, 2, 0, -1, 2, 2, -1, 0, 2, -1, 0, 0}, 0, 0, 8, 8);

    /** The top of the same cube, far from the side in the texture and mirrored in it. */
    private static final ModelSurface.Face TOP =
            new ModelSurface.Face(
                    "body", new float[] {-1, 2, 0, 1, 2, 0, 1, 2, 2, -1, 2, 2}, 24, 16, 16, 24);

    @Test
    void blocksOfTwoFacesAtOneCubeEdgeAreNeighbours() {
        ModelSurface surface = ModelSurface.of(List.of(SIDE, TOP), Map.of(), SKIN, GRID);
        // The highest block of the side (column 0, row 0) and the block of the top above it. The
        // box
        // of the top runs backwards, so its left end on the animal is column 5, row 4.
        int[] side = point(surface, 0);
        int[] top = point(surface, 4 * 8 + 5);

        assertArrayEquals(new int[] {-16, 24, 8}, side);
        assertArrayEquals(new int[] {-8, 32, 8}, top);
    }

    @Test
    void aBlockHasFourByFourTexelsOnATenTwentyFourSkin() throws IOException {
        ModelSurface surface = ShippedSurface.of("tyrannosaurus_rex_male");
        assertEquals(1024, surface.textureSize());
        assertEquals(256, surface.columns());

        // The eyes layer is painted at (934, 61) to (970, 66): the block of its first texel starts
        // at (932, 60), and all 16 texels of it are on the head.
        int number = surface.find(60 / 4 * 256 + 932 / 4);
        assertTrue(number >= 0);
        for (int v = 60; v < 64; v++) {
            for (int u = 932; u < 936; u++) {
                assertTrue(surface.covers(v * 1024 + u));
            }
        }
        // A texel is a quarter of a unit, so neighbour blocks lie about one unit, 16 steps,
        // apart; the artist drew the hips an eighth larger than their texture box.
        double[] apart = new double[surface.size()];
        int pairs = 0;
        for (int i = 1; i < surface.size(); i++) {
            if (surface.boneOf(i).equals("hips") && surface.block(i) == surface.block(i - 1) + 1) {
                long sum = 0;
                for (int axis = 0; axis < 3; axis++) {
                    long part = surface.point(axis, i) - surface.point(axis, i - 1);
                    sum += part * part;
                }
                apart[pairs++] = Math.sqrt(sum);
            }
        }
        assertTrue(pairs > 1000);
        Arrays.sort(apart, 0, pairs);
        assertEquals(18, apart[pairs / 2], 1);
    }

    @Test
    void aBlockOnTwoFacesHasThePointOfTheFirst() {
        ModelSurface.Face shared =
                new ModelSurface.Face(
                        "tail", new float[] {9, 2, 0, 9, 2, 2, 9, 0, 2, 9, 0, 0}, 0, 0, 8, 8);

        ModelSurface sideFirst = ModelSurface.of(List.of(SIDE, shared), Map.of(), SKIN, GRID);
        ModelSurface tailFirst = ModelSurface.of(List.of(shared, SIDE), Map.of(), SKIN, GRID);

        assertEquals(4, sideFirst.size());
        assertEquals(-16, point(sideFirst, 0)[0]);
        assertEquals("body", sideFirst.boneOf(0));
        assertEquals(144, point(tailFirst, 0)[0]);
        assertEquals("tail", tailFirst.boneOf(0));
    }

    @Test
    void theLeftOfAShippedModelIsBelowZeroAndItsNosePointsToMinusZ() throws IOException {
        ModelSurface surface = ShippedSurface.of("velociraptor");
        int checked = 0;
        for (int i = 0; i < surface.size(); i++) {
            switch (surface.boneOf(i)) {
                case "footLeft" -> assertTrue(surface.point(0, i) < 0);
                case "footRight" -> assertTrue(surface.point(0, i) > 0);
                case "snout1" -> assertTrue(surface.point(2, i) < -29 * 16);
                case "tail4" -> assertTrue(surface.point(2, i) > 40 * 16);
                default -> checked--;
            }
            checked++;
        }
        assertTrue(checked > 100, "only " + checked + " blocks were on the four bones");
    }

    @Test
    void aFaceOfNoWidthHasNoBlock() {
        ModelSurface.Face flat = new ModelSurface.Face("fin", new float[12], 4, 4, 4, 12);
        ModelSurface surface = ModelSurface.of(List.of(flat), Map.of("fin", "body"), SKIN, GRID);
        assertEquals(0, surface.size());
        assertFalse(surface.covers(4 * SKIN + 4));
        assertEquals("body", surface.parentOfBone().get("fin"));
    }

    @Test
    void aSkinMustHaveWholeBlocks() {
        assertThrows(
                IllegalArgumentException.class,
                () -> ModelSurface.of(List.of(SIDE), Map.of(), 30, GRID));
    }

    private static int[] point(ModelSurface surface, int block) {
        int i = surface.find(block);
        assertTrue(i >= 0, "block " + block + " is not on the model");
        return new int[] {surface.point(0, i), surface.point(1, i), surface.point(2, i)};
    }
}
