package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Box;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class ScreenLayerTest {
    private static final double TOLERANCE = 1e-6;

    @Test
    void aBoxNeedsExactlyOneContainingFaceOnItsBone() throws IOException {
        JsonObject file = processor();
        BakedGeoModel original = bake(file);
        Box glass = new Box(84, 34, 8, 6);
        ScreenLayer console = new ScreenLayer("body", glass);
        assertTrue(console.resolve(original));
        assertFalse(new ScreenLayer("FossilProcessor", glass).resolve(original));
        assertFalse(new ScreenLayer("body", new Box(84, 34, 8, 7)).resolve(original));

        JsonArray cubes = body(file);
        cubes.add(cubes.get(8).deepCopy());
        assertFalse(console.resolve(bake(file)));
        assertTrue(console.resolve(original));
    }

    @Test
    void consoleCornersTurnAroundTheCubePivotAfterBaking() throws IOException {
        JsonObject file = processor();
        JsonObject console = body(file).get(8).getAsJsonObject();
        assertEquals(-26.5, console.getAsJsonArray("rotation").get(0).getAsDouble(), TOLERANCE);
        BakedGeoModel model = bake(file);
        GeoCube cube = ((CuboidGeoBone) model.getBone("body").orElseThrow()).cubes[8];
        ScreenLayer layer = new ScreenLayer("body", new Box(84, 33, 8, 7));
        assertTrue(layer.resolve(model));
        PoseStack stack = new PoseStack();
        layer.pose(stack);
        for (var quad : cube.quads()) {
            if (quad == null || quad.direction() != Direction.NORTH) {
                continue;
            }
            for (var corner : quad.vertices()) {
                Vector3f baked = new Vector3f(corner.posX(), corner.posY(), corner.posZ());
                // Bedrock X rotations have the opposite sign in the baked model.
                Vector3f turned =
                        new Vector3f(baked)
                                .sub(0, 14f / 16, -5f / 16)
                                .rotateX((float) Math.toRadians(26.5))
                                .add(0, 14f / 16, -5f / 16);
                Vector3f drawn =
                        stack.last()
                                .pose()
                                .transformPosition(
                                        corner.texU() * 128 - 84,
                                        corner.texV() * 128 - 33,
                                        0,
                                        new Vector3f());
                assertEquals(0, drawn.distance(turned), TOLERANCE);
                if (corner.texV() * 128 == 33) {
                    assertNotEquals(baked.z, drawn.z, TOLERANCE);
                }
            }
            return;
        }
        throw new AssertionError("Missing console north face");
    }

    @Test
    void anUnturnedCubeKeepsItsBakedCorners() throws IOException {
        BakedGeoModel model = bake(processor());
        ScreenLayer screen = new ScreenLayer("body", new Box(58, 104, 2, 8));
        assertTrue(screen.resolve(model));
        PoseStack stack = new PoseStack();
        screen.pose(stack);
        GeoCube cube = ((CuboidGeoBone) model.getBone("body").orElseThrow()).cubes[10];
        assertEquals(0, cube.rotation().x(), TOLERANCE);
        for (var quad : cube.quads()) {
            if (quad != null && quad.direction() == Direction.NORTH) {
                for (var corner : quad.vertices()) {
                    Vector3f drawn =
                            stack.last()
                                    .pose()
                                    .transformPosition(
                                            corner.texU() * 128 - 58,
                                            corner.texV() * 128 - 104,
                                            0,
                                            new Vector3f());
                    assertEquals(
                            0,
                            drawn.distance(corner.posX(), corner.posY(), corner.posZ()),
                            TOLERANCE);
                }
                return;
            }
        }
        throw new AssertionError("Missing left drum meter north face");
    }

    @Test
    void squeezingEitherAxisKeepsItsCentreAndStaysOnGlass() {
        for (int size : new int[] {13, 8, 7, 3}) {
            for (double share : new double[] {0, .25, .6, 1}) {
                double start = ScreenLayer.squeeze(0, size, share);
                double end = ScreenLayer.squeeze(size, size, share);
                assertTrue(start >= 0 && end <= size);
                assertEquals(size / 2.0, (start + end) / 2, TOLERANCE);
                assertEquals(1 + (size - 1) * share, end - start, TOLERANCE);
            }
        }
    }

    private static JsonObject processor() throws IOException {
        String path = "/assets/projectnublar/geckolib/models/block/processor.geo.json";
        var file = Objects.requireNonNull(ScreenLayerTest.class.getResourceAsStream(path));
        try (var reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static JsonArray body(JsonObject file) {
        var model = file.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        for (var bone : model.getAsJsonArray("bones")) {
            if ("body".equals(bone.getAsJsonObject().get("name").getAsString())) {
                return bone.getAsJsonObject().getAsJsonArray("cubes");
            }
        }
        throw new AssertionError("Missing body");
    }

    private static BakedGeoModel bake(JsonObject file) {
        return Geometry.GSON
                .fromJson(file, Geometry.class)
                .bake(Identifier.withDefaultNamespace("processor"));
    }
}
