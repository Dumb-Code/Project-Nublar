package net.dumbcode.projectnublar.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.BakedGeoModel;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** How the cube faces of a GeckoLib model become plain numbers. */
class ModelSurfacesTest {
    /** A cube from 2 to 4, 0 to 6 and 0 to 8, its mirrored twin, and one with a turned face. */
    private static final String MODEL =
            """
            {"format_version": "1.12.0", "minecraft:geometry": [{
              "description": {
                "identifier": "geometry.test", "texture_width": 32, "texture_height": 32},
              "bones": [
                {"name": "body", "pivot": [0, 0, 0], "cubes": [
                  {"origin": [2, 0, 0], "size": [2, 6, 8], "uv": [0, 0]}]},
                {"name": "leg", "parent": "body", "pivot": [0, 0, 0], "mirror": true, "cubes": [
                  {"origin": [2, 0, 0], "size": [2, 6, 8], "uv": [0, 0]}]},
                {"name": "ear", "parent": "body", "pivot": [0, 0, 0], "cubes": [
                  {"origin": [2, 0, 0], "size": [2, 6, 8], "uv": {
                    "north": {"uv": [0, 0], "uv_size": [6, 2], "uv_rotation": 90}}}]}
              ]}]}
            """;

    /** Where north, east, south, west, up and down lie on the animal. */
    private static final int[][] SIDES = {
        {0, 0, -1}, {1, 0, 0}, {0, 0, 1}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}
    };

    /** The same on a mirrored cube, whose east and west have changed places. */
    private static final int[][] MIRRORED_SIDES = {
        {0, 0, -1}, {-1, 0, 0}, {0, 0, 1}, {1, 0, 0}, {0, 1, 0}, {0, -1, 0}
    };

    private static final float[] MIDDLE_OF_CUBE = {-3, 3, 4};

    @AfterEach
    void forgetTheSurfaces() {
        ModelSurfaces.reload();
    }

    private static ModelSurface surface(int skinSize) {
        JsonObject file = JsonParser.parseString(MODEL).getAsJsonObject();
        return ModelSurfaces.make(GlowRig.bake("test", file), skinSize);
    }

    private static List<ModelSurface.Face> facesOf(ModelSurface surface, String bone) {
        return surface.faces().stream().filter(face -> face.bone().equals(bone)).toList();
    }

    @Test
    void theSidesOfACubeComeInOneOrderAndTheirCornersRunClockwiseSeenFromOutside() {
        ModelSurface surface = surface(1024);

        assertEquals(Map.of("leg", "body", "ear", "body"), surface.parentOfBone());
        checkSides(facesOf(surface, "body"), SIDES);
        checkSides(facesOf(surface, "leg"), MIRRORED_SIDES);
    }

    private static void checkSides(List<ModelSurface.Face> faces, int[][] sides) {
        assertEquals(6, faces.size());
        for (int i = 0; i < 6; i++) {
            float[] corners = faces.get(i).corners();
            for (int axis = 0; axis < 3; axis++) {
                String place = "side " + i + ", axis " + axis;
                assertEquals(sides[i][axis], (int) Math.signum(outwards(corners, axis)), place);
                // Each side also lies on that side of the middle of the cube.
                float middle = (corners[axis] + corners[6 + axis]) / 2;
                float side = middle - MIDDLE_OF_CUBE[axis];
                assertEquals(sides[i][axis], (int) Math.signum(side), place);
            }
        }
    }

    /** One coordinate of the direction from which the four corners run clockwise. */
    private static float outwards(float[] corners, int axis) {
        int b = (axis + 1) % 3;
        int c = (axis + 2) % 3;
        float right = corners[3 + b] - corners[b];
        float down = corners[9 + c] - corners[c];
        float rightOfC = corners[3 + c] - corners[c];
        float downOfB = corners[9 + b] - corners[b];
        return downOfB * rightOfC - down * right;
    }

    @Test
    void aFaceHasItsPlaceInUnitsAndItsBoxInTexelsOfTheSkin() {
        ModelSurface.Face front = facesOf(surface(1024), "body").getFirst();

        // The front of a cube of 2 x 6 x 8 has its box at (8, 8), 2 x 6; a unit is 32 texels here.
        assertEquals(List.of(256, 256, 320, 448), box(front));
        float[] corners = front.corners();
        assertEquals(6, corners[1], 1e-4F, "the first row of the box is at the top");
        assertEquals(0, corners[10], 1e-4F);
        assertEquals(2, Math.abs(corners[3] - corners[0]), 1e-4F);
        assertEquals(List.of(512, 512, 640, 896), box(facesOf(surface(2048), "body").getFirst()));
        assertEquals(4, surface(1024).grid());
        assertEquals(8, surface(2048).grid());
        assertEquals(1, surface(32).grid());
    }

    /** The texture of the face lies on its side: its 6 columns run down the cube. */
    @Test
    void aFaceWithATurnedTextureKeepsItsPlacesUnderItsTexels() {
        ModelSurface.Face turned = facesOf(surface(1024), "ear").getFirst();

        List<Integer> box = box(turned);
        assertEquals(192, Math.abs(box.get(2) - box.get(0)));
        assertEquals(64, Math.abs(box.get(3) - box.get(1)));
        float[] corners = turned.corners();
        assertEquals(6, Math.abs(corners[4] - corners[1]), 1e-4F, "across the box");
        assertEquals(2, Math.abs(corners[9] - corners[0]), 1e-4F, "down the box");
        assertTrue(outwards(corners, 2) < 0, "clockwise, seen from the front");
    }

    /** GeckoLib makes other models when the resource packs load again. */
    @Test
    void aModelThatIsLoadedAgainHasASurfaceOfItsOwn() {
        BakedGeoModel first = new GlowRig().model("again", "body - 0 0");
        BakedGeoModel second = new GlowRig().model("again", "body - 0 0", "tail body 0 2");
        Identifier name = GlowRig.id("again");
        ModelSurface before = ModelSurfaces.of(name, first, 1024);

        assertSame(before, ModelSurfaces.of(name, first, 1024), "one surface for each model");
        assertEquals(6, before.faces().size());
        assertNotSame(before, ModelSurfaces.of(name, first, 2048), "and for each size");

        ModelSurface after = ModelSurfaces.of(name, second, 1024);
        assertEquals(12, after.faces().size());
        assertSame(after, ModelSurfaces.of(name, second, 1024));

        ModelSurfaces.reload();
        assertNotSame(after, ModelSurfaces.of(name, second, 1024));
    }

    private static List<Integer> box(ModelSurface.Face face) {
        return List.of(face.u0(), face.v0(), face.u1(), face.v1());
    }
}
