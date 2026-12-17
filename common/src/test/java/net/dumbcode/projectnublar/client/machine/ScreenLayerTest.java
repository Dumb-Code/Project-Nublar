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
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Box;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Picture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.CardinalLighting;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ScreenLayerTest {
    private static final double TOLERANCE = 1e-6;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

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
    void monitorPaperClearsTheGlassAndTheBarAndReadoutClearThePaper() throws IOException {
        var layer = new ScreenLayer("monitor_primary", new Box(78, 79, 13, 8));
        var poses = new PoseStack();
        assertTrue(layer.resolve(bake("sequencer")));
        assertTrue(layer.pose(poses));
        // The monitor faces north. Smaller model Z is nearer the viewer.
        float glass = poses.last().pose().m32();
        Picture.advanceLayer(poses);
        float paper = poses.last().pose().m32();
        Picture.advanceLayer(poses);
        float ink = poses.last().pose().m32();
        assertTrue(paper < glass, "paper must clear the model and glow");
        assertTrue(ink < paper, "the bar and readout must clear the paper");
    }

    @Test
    void lineAndDotClearTheBlackCoverAlongEachTurnedFaceNormal() throws IOException {
        // The computer is a turned up face. The Processor console is a turned north face.
        checkPowerFrames(
                bake("sequencer"),
                "computer",
                new Box(33, 55, 7, 3),
                new Vector3f(0, 1, 0).rotateX((float) Math.toRadians(-65)));
        checkPowerFrames(
                bake("processor"),
                "body",
                new Box(84, 34, 8, 6),
                new Vector3f(0, 0, -1).rotateX((float) Math.toRadians(26.5)));
    }

    private static void checkPowerFrames(
            BakedGeoModel model, String bone, Box box, Vector3f normal) {
        var layer = new ScreenLayer(bone, box);
        assertTrue(layer.resolve(model));
        float x = box.width() / 2f;
        float y = box.height() / 2f;
        for (int age : new int[] {7, 12, 2}) {
            var state = new ScreenState();
            state.step(0, false, age == 2, age);
            var poses = new PoseStack();
            assertTrue(layer.pose(poses));
            var pose = poses.last().pose();
            var glass = pose.transformPosition(x, y, 0, new Vector3f());
            Picture.advanceLayer(poses);
            var cover = pose.transformPosition(x, y, 0, new Vector3f());
            layer.squeezePicture(poses, state);
            Picture.advanceLayer(poses);
            var shift = pose.transformPosition(x, y, 0, new Vector3f()).sub(cover);
            assertTrue(shift.dot(normal) > TOLERANCE, "line behind cover at " + age);
            assertEquals(0, shift.cross(normal).length(), TOLERANCE, "off centre at " + age);
            assertTrue(cover.sub(glass).dot(normal) > TOLERANCE, "cover must clear the glass");
        }
    }

    /** A drum meter stays in place while the housing fades, also when nobody saw it before. */
    @Test
    void aWholePictureOfAClosedScreenKeepsItsSizePulseAndFaceShade() throws IOException {
        var closed = new ScreenState();
        closed.step(0, false, false, 1000);
        assertEquals(0, closed.height(), TOLERANCE);
        var layer = new ScreenLayer("body", new Box(58, 104, 2, 8));
        var lamp =
                new Picture(layer, closed) {
                    @Override
                    protected void paint(PoseStack poses, SubmitNodeCollector tasks, int order) {
                        tasks.order(order)
                                .submitCustomGeometry(
                                        poses, RenderTypes.textBackground(), this::light);
                    }

                    private void light(PoseStack.Pose pose, VertexConsumer buffer) {
                        colour(pose, buffer, 0, 0, 2, 8, 0xFFFFFF);
                    }
                };
        var poses = new PoseStack();
        poses.mulPose(Axis.YP.rotationDegrees(-90));
        var tasks = new SubmitNodeStorage();
        var shades = new CardinalLighting(0.3F, 0.95F, 0.85F, 0.75F, 0.65F, 0.5F);
        lamp.submitWhole(new LitPass(poses, bake("processor"), shades, false), tasks, 0, 0.5);

        List<CustomFeatureRenderer.Submit> drawn = new ArrayList<>();
        tasks.drainPhases(phase ->
                phase.sortInto((submit, _) -> drawn.add((CustomFeatureRenderer.Submit) submit)));
        assertEquals(1, drawn.size(), "no cover and no bright line");
        var pose = drawn.getFirst().pose();
        Vector3f across = pose.pose().transformDirection(2, 0, 0, new Vector3f());
        assertEquals(2 / 16.0, across.length(), TOLERANCE, "the full width of the glass");
        var recorder = new BlockFaceLightingTest.Recorder();
        drawn.getFirst().customGeometryRenderer().render(pose, recorder);
        // Half the pulse on an east face of half shade.
        assertEquals(255 / 4, ARGB.red(recorder.color), 1);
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

    private static JsonObject geometry(String name) throws IOException {
        String path = "/assets/projectnublar/geckolib/models/block/" + name + ".geo.json";
        var file = Objects.requireNonNull(ScreenLayerTest.class.getResourceAsStream(path));
        try (var reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static JsonObject processor() throws IOException {
        return geometry("processor");
    }

    private static BakedGeoModel bake(String name) throws IOException {
        return bake(geometry(name), name);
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
        return bake(file, "processor");
    }

    private static BakedGeoModel bake(JsonObject file, String name) {
        return Geometry.GSON
                .fromJson(file, Geometry.class)
                .bake(Identifier.withDefaultNamespace(name));
    }
}
