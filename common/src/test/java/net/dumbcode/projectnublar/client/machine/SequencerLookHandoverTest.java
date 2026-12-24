package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.QuadInstance;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.BlockFaceLightingTest.LightLevel;
import net.dumbcode.projectnublar.client.machine.BlockFaceLightingTest.Recorder;
import net.dumbcode.projectnublar.machine.MachineShapes;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.client.renderer.block.BlockModelLighter;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.Block;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The Sequencer keeps its light when its door opens, stands open and shuts: each face of its idle
 * block models gets the same light from the game's own flat block lighter, which lights the shut
 * Sequencer, and from {@link BlockFaceLighting}, which lights the renderer's model, and each face
 * of the door keeps that light while it swings. Each still face keeps its shade too, by the rule of
 * either loader.
 */
class SequencerLookHandoverTest {
    private static final String MODELS = "/assets/projectnublar/models/block/";

    private static final List<String> IDLE_MODELS =
            List.of("sequencer_idle.json", "sequencer_idle_unlit.json");

    private static final String GEO_MODEL =
            "/assets/projectnublar/geckolib/models/block/sequencer.geo.json";

    /** The blockstate's turn about y for each facing, in degrees. */
    private static final Map<Direction, Integer> TURNS =
            Map.of(
                    Direction.NORTH, 0,
                    Direction.EAST, 90,
                    Direction.SOUTH, 180,
                    Direction.WEST, 270);

    private static final BlockPos MASTER = new BlockPos(4, -60, 0);

    /** The master cell sees less sky than the open air around the machine. */
    private static final int MASTER_LIGHT = LightCoordsUtil.pack(0, 14);

    /** The master cell's lowest corner from a near and from a far camera. */
    private static final List<Vector3f> CORNERS =
            List.of(new Vector3f(3.3F, -1.62F, -5.7F), new Vector3f(-180.3F, 40.7F, 211.9F));

    private static final float PIXELS = 16.0F;

    /** A geo model's x and z count from the block's centre, and its x runs the other way. */
    private static final float HALF_BLOCK_PIXELS = 8.0F;

    /** Turns of the door in degrees, from shut to open, with both sides of a straight face. */
    private static final float[] DOOR_ANGLES = {0.0F, 0.5F, 30.0F, 45.0F, 89.1F, 89.9F, 90.0F};

    /** The grid that takes the rounding of a turn out of a corner, so a flat face stays flat. */
    private static final float ROUNDING = 1.0E5F;

    /** A colour channel step and the rounding of the shade into it. */
    private static final float SHADE_STEP = 1.5F / 255.0F;

    /** Below this difference of its two largest parts, a normal points halfway between faces. */
    private static final float HALFWAY = 1.0E-3F;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eachFaceKeepsItsLightWhenTheRendererTakesOver() throws IOException {
        // A shape that fills the cell would make the lighter ask the neighbour for every face.
        MachineShapes shapes = new MachineShapes(SequencerMachine.DEFINITION);
        int allParts = (1 << SequencerMachine.DEFINITION.parts().size()) - 1;
        for (Direction facing : TURNS.keySet()) {
            assertFalse(Block.isShapeFullBlock(shapes.cellShape(allParts, facing, 0)));
        }

        for (Face face : idleFaces()) {
            assertKeepsLight(face, new Vector3f(), 0.0F);
        }
    }

    /**
     * Vanilla's own lighter gives the shades of the nearest-face rule, which Fabric API's renderer
     * follows and NeoForge too with its enhanced lighting off.
     */
    @Test
    void eachFaceKeepsItsShadeWhenTheRendererTakesOver() throws IOException {
        LightLevel level = level();
        int sloped = 0;
        for (Face face : idleFaces()) {
            Vector3f normal = face.normal();
            float blend = enhancedShade(normal);
            assertEquals(blend, drawnShade(level, normal, true), SHADE_STEP, "enhanced " + face);
            float[] parts = {Math.abs(normal.x), Math.abs(normal.y), Math.abs(normal.z)};
            Arrays.sort(parts);
            if (parts[2] - parts[1] < HALFWAY) {
                // The two struts at 45 degrees: rounding alone picks a side for the block model.
                continue;
            }
            float nearest = ARGB.red(blockModelLight(level, face).getColor(0)) / 255.0F;
            assertEquals(nearest, drawnShade(level, normal, false), SHADE_STEP, "nearest " + face);
            if (Math.abs(nearest - blend) > SHADE_STEP) {
                sloped++;
            }
        }
        assertTrue(sloped > 0, "the two rules must differ on the sloped desk and small screen");
    }

    /** Returns every face of the idle block models on each facing. */
    private static List<Face> idleFaces() throws IOException {
        List<Face> faces = new ArrayList<>();
        for (int turn : TURNS.values()) {
            for (String model : IDLE_MODELS) {
                for (JsonElement element : read(MODELS + model).getAsJsonArray("elements")) {
                    var cube = element.getAsJsonObject();
                    for (var face : cube.getAsJsonObject("faces").entrySet()) {
                        assertFalse(face.getValue().getAsJsonObject().has("tintindex"), model);
                    }
                    faces.addAll(modelFaces(cube, facing(turn)));
                }
            }
        }
        return faces;
    }

    /** Returns the shade that the renderer draws a still face with. */
    private static float drawnShade(LightLevel level, Vector3f normal, boolean blendsSlopes) {
        var lighting = new BlockFaceLighting(() -> blendsSlopes);
        lighting.sample(level, MASTER, level.getBlockState(MASTER), 0);
        var recorder = new Recorder();
        lighting.wrap(recorder, new Matrix4f());
        lighting.addVertex(0, 0, 0, -1, 0, 0, 0, 0, normal.x, normal.y, normal.z);
        return ARGB.red(recorder.color) / 255.0F;
    }

    /**
     * Returns the shade of NeoForge's {@code EnhancedBlockModelLighter.prepareQuadFlat} under the
     * Overworld's face shades, written out from its source.
     */
    private static float enhancedShade(Vector3f normal) {
        return normal.x * normal.x * 0.6F
                + normal.y * normal.y * (normal.y > 0.0F ? 1.0F : 0.5F)
                + normal.z * normal.z * 0.8F;
    }

    /** The renderer tells the lighting the door's turn just before the door, its last bone. */
    @Test
    void theDoorKeepsItsLightThroughItsSwing() throws IOException {
        JsonArray bones =
                read(GEO_MODEL)
                        .getAsJsonArray("minecraft:geometry")
                        .get(0)
                        .getAsJsonObject()
                        .getAsJsonArray("bones");
        JsonObject door = bones.get(bones.size() - 1).getAsJsonObject();
        assertEquals(
                SequencerMachine.DEFINITION.parts().get(SequencerMachine.DOOR).bone(),
                door.get("name").getAsString(),
                "the model's last bone");

        for (int turn : TURNS.values()) {
            Matrix4f facing = facing(turn);
            Vector3f pivot = pixels(door.getAsJsonArray("pivot"));
            Vector3f hinge = facing.transformPosition(geoPlace(pivot));
            for (JsonElement cube : door.getAsJsonArray("cubes")) {
                for (Face face : cubeFaces(cube.getAsJsonObject(), facing)) {
                    for (float angle : DOOR_ANGLES) {
                        assertKeepsLight(face, hinge, (float) Math.toRadians(angle));
                    }
                }
            }
        }
    }

    /**
     * Checks that a face, drawn turned by the angle about the hinge, has the light that the shut
     * block model has there.
     */
    private static void assertKeepsLight(Face face, Vector3f hinge, float angle) {
        LightLevel level = level();
        BlockFaceLighting lighting = new BlockFaceLighting(() -> true);
        lighting.sample(level, MASTER, level.getBlockState(MASTER), 0);
        int shut = blockModelLight(level, face).getLightCoords(0);
        Matrix4f swing =
                new Matrix4f()
                        .translate(hinge)
                        .rotateY(angle)
                        .translate(-hinge.x, -hinge.y, -hinge.z);
        Vector3f normal = swing.transformDirection(face.normal(), new Vector3f());
        for (Vector3f masterCorner : CORNERS) {
            Matrix4f pose = new Matrix4f().translation(masterCorner);
            for (Vector3f corner : face.corners()) {
                Recorder recorder = new Recorder();
                Vector3f drawn = swing.transformPosition(corner, new Vector3f()).add(masterCorner);
                lighting.wrap(recorder, pose);
                lighting.turned(masterCorner.x + hinge.x, masterCorner.z + hinge.z, angle);
                lighting.addVertex(
                        drawn.x, drawn.y, drawn.z, -1, 0, 0, 0, 0, normal.x, normal.y, normal.z);
                assertEquals(shut, recorder.light, face + " turned " + angle);
            }
        }
    }

    /** Returns a level whose master cell and six neighbours each have a light of their own. */
    private static LightLevel level() {
        Map<BlockPos, Integer> lights = new HashMap<>();
        lights.put(MASTER, MASTER_LIGHT);
        for (Direction side : Direction.values()) {
            lights.put(MASTER.relative(side), LightCoordsUtil.pack(side.get3DDataValue() + 1, 15));
        }
        return new LightLevel(lights, MASTER.above(2), LightCoordsUtil.FULL_SKY);
    }

    /** Returns the light and shade that the game's flat block lighter gives a block model face. */
    private static QuadInstance blockModelLight(LightLevel level, Face face) {
        List<Vector3f> corners = face.corners();
        Vector3f normal = face.normal();
        BakedQuad quad =
                new BakedQuad(
                        corners.get(0),
                        corners.get(1),
                        corners.get(2),
                        corners.get(3),
                        0L,
                        0L,
                        0L,
                        0L,
                        Direction.getApproximateNearest(normal.x, normal.y, normal.z),
                        new BakedQuad.MaterialInfo(null, null, null, -1, true, 0));
        QuadInstance lit = new QuadInstance();
        new BlockModelLighter()
                .prepareQuadFlat(
                        level,
                        level.getBlockState(MASTER),
                        MASTER,
                        BlockModelLighter.CHECK_LIGHT,
                        quad,
                        lit);
        return lit;
    }

    /** Returns the blockstate's turn of the model about the master cell's centre. */
    private static Matrix4f facing(int degrees) {
        return new Matrix4f()
                .translate(0.5F, 0.5F, 0.5F)
                .rotateY((float) Math.toRadians(-degrees))
                .translate(-0.5F, -0.5F, -0.5F);
    }

    private static List<Face> modelFaces(JsonObject element, Matrix4f facing) {
        Vector3f from = pixels(element.getAsJsonArray("from")).div(PIXELS);
        Vector3f to = pixels(element.getAsJsonArray("to")).div(PIXELS);
        Matrix4f place = new Matrix4f(facing).mul(elementTurn(element.getAsJsonObject("rotation")));
        List<Face> faces = new ArrayList<>();
        for (String side : element.getAsJsonObject("faces").keySet()) {
            faces.add(face(from, to, Direction.byName(side), place));
        }
        return faces;
    }

    private static List<Face> cubeFaces(JsonObject cube, Matrix4f facing) {
        Vector3f origin = pixels(cube.getAsJsonArray("origin"));
        Vector3f end = pixels(cube.getAsJsonArray("size")).add(origin);
        Vector3f low = geoPlace(new Vector3f(end.x, origin.y, origin.z));
        Vector3f high = geoPlace(new Vector3f(origin.x, end.y, end.z));
        List<Face> faces = new ArrayList<>();
        for (Direction side : Direction.values()) {
            faces.add(face(low, high, side, facing));
        }
        return faces;
    }

    /** Returns a place of the geo model, in pixels, as a place in the master cell, in blocks. */
    private static Vector3f geoPlace(Vector3f pixels) {
        return new Vector3f(HALF_BLOCK_PIXELS - pixels.x, pixels.y, HALF_BLOCK_PIXELS + pixels.z)
                .div(PIXELS);
    }

    private static Face face(Vector3f from, Vector3f to, Direction side, Matrix4f place) {
        List<Vector3f> corners = new ArrayList<>();
        for (int i = 0; i < BakedQuad.VERTEX_COUNT; i++) {
            Vector3f corner = FaceInfo.fromFacing(side).getVertexInfo(i).select(from, to);
            corners.add(place.transformPosition(corner).mul(ROUNDING).round().div(ROUNDING));
        }
        return new Face(corners, place.transformDirection(side.getUnitVec3f(), new Vector3f()));
    }

    /** Returns the turn of a model element about its own origin, or no turn. */
    private static Matrix4f elementTurn(JsonObject rotation) {
        Matrix4f turn = new Matrix4f();
        if (rotation == null) {
            return turn;
        }
        Vector3f origin = pixels(rotation.getAsJsonArray("origin")).div(PIXELS);
        float angle = (float) Math.toRadians(rotation.get("angle").getAsDouble());
        Direction.Axis axis = Direction.Axis.byName(rotation.get("axis").getAsString());
        return turn.translate(origin)
                .rotate(angle, axis.getPositive().getUnitVec3f())
                .translate(origin.negate());
    }

    private static Vector3f pixels(JsonArray values) {
        return new Vector3f(
                values.get(0).getAsFloat(), values.get(1).getAsFloat(), values.get(2).getAsFloat());
    }

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = SequencerLookHandoverTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            JsonElement json =
                    JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            return json.getAsJsonObject();
        }
    }

    /**
     * One face in the master cell's space, in blocks.
     *
     * @param corners the four corners, in order around the face
     * @param normal the direction that the face looks to, of length 1
     */
    private record Face(List<Vector3f> corners, Vector3f normal) {}
}
