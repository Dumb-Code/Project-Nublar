package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoLocator;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.machine.MachineDefinition;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A machine's GeckoLib model is lit as its idle block model: each face gets the block face shade
 * of its direction, and the normal that the entity shader reads lights it fully, so the shader
 * adds no shade of its own.
 */
class BlockFaceLightingTest {
    private static final float EPSILON = 1.0E-5F;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aSideGlintStaysLightOverAWhiteEggOnTheShadedSide() {
        var lighting = new BlockFaceLighting(() -> false);
        var recorder = new Recorder();
        lighting.wrap(recorder, new Matrix4f());
        lighting.addVertex(0, 0, 0, 0x73F9FFFE, 0, 0, 0, 0, 1, 0, 0);
        double pane = 255 - (255 - ARGB.green(recorder.color)) * 115.0 / 255;
        lighting.wrap(recorder, new Matrix4f(), true);
        lighting.addVertex(0, 0, 0, 0x69FFFFFF, 0, 0, 0, 0, 1, 0, 0);
        assertTrue(ARGB.green(recorder.color) >= pane);
        assertEquals(105, ARGB.alpha(recorder.color));
    }

    @Test
    void theShadeOfTheArmAndOfThePumpNeverStepsByMoreThanTheLimit() {
        // The arm yaws up to a half turn in 20 ticks and rolls back up to 180 in 10.
        // The pump returns through 58 degrees in 6.4 ticks.
        for (float[] step : new float[][] {
                {9, 0, 0}, {0, 9, 0}, {0, 0, 18}, {9, 9, 18}, {0, 0, 58 / 6.4F}}) {
            for (Direction face : Direction.values()) {
                GeoBone root = faceBone(null, "turn", face);
                var pass = pass(root);
                var pose = BoneSnapshot.create(root);
                var lighting = new BlockFaceLighting(() -> false);
                lighting.keepLightWhileTurned(root);
                var level = new LightLevel(Map.of(), BlockPos.ZERO.above(2), 0);
                Recorder recorder = new Recorder();
                float previous = 0;
                boolean changed = false;
                pose.apply();
                try {
                    for (int tick = 0; tick <= 40; tick++) {
                        float radians = (float) Math.toRadians(tick);
                        pose.setRotation(step[0] * radians, step[1] * radians, step[2] * radians);
                        lighting.sample(level, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), tick);
                        for (int layer = 0; layer < 2; layer++) {
                            lighting.wrap(recorder, new Matrix4f());
                            lighting.render(pass, -1);
                            float next = ARGB.red(recorder.color) / 255F;
                            if (tick > 0) {
                                assertTrue(Math.abs(next - previous) <= .05F, face + " " + tick);
                                changed |= next != previous;
                            }
                            if (layer == 1) {
                                assertEquals(previous, next, EPSILON);
                            }
                            previous = next;
                        }
                    }
                    if (face == Direction.UP && step[2] != 0) {
                        assertTrue(changed);
                    }
                } finally {
                    pose.cleanup();
                }
            }
        }
    }

    @Test
    void aNewlyFittedArmStartsAtItsOwnShade() {
        GeoBone arm = faceBone(null, "arm", Direction.UP);
        var pass = pass(arm);
        var lighting = new BlockFaceLighting(() -> false);
        var level = new LightLevel(Map.of(), BlockPos.ZERO.above(2), 0);
        var recorder = new Recorder();
        lighting.keepLightWhileTurned(arm);
        var hidden = BoneSnapshot.create(arm).skipRender(true).skipChildrenRender(true);
        hidden.apply();
        try {
            lighting.sample(level, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), 0);
            lighting.wrap(recorder, new Matrix4f());
            lighting.render(pass, -1);
            assertEquals(0, recorder.vertices);
        } finally {
            hidden.cleanup();
        }
        lighting.sample(level, BlockPos.ZERO, Blocks.AIR.defaultBlockState(), 1);
        lighting.wrap(recorder, new Matrix4f());
        lighting.render(pass, -1);
        assertEquals(255, ARGB.red(recorder.color));
    }

    @Test
    void aBoneAfterATurnedBoneHasItsOwnLight() {
        GeoBone[] children = new GeoBone[1];
        GeoBone root = faceBone(null, "arm", Direction.EAST, children);
        children[0] = faceBone(root, "hand", Direction.UP);
        GeoBone next = faceBone(null, "cabinet", Direction.NORTH);
        var turn = BoneSnapshot.create(root).setRotation(.3F, .7F, .8F);
        var wrist = BoneSnapshot.create(children[0]).setRotation(.6F, -.2F, .4F);
        var master = BlockPos.ZERO;
        int east = LightCoordsUtil.pack(2, 1);
        int up = LightCoordsUtil.pack(4, 1);
        int north = LightCoordsUtil.pack(6, 1);
        var level = new LightLevel(Map.of(master.east(), east, master.above(), up,
                master.north(), north), master.above(2), 0);
        var lighting = new BlockFaceLighting(() -> false);
        lighting.sample(level, master, Blocks.AIR.defaultBlockState(), 0);
        var recorder = new Recorder();
        lighting.wrap(recorder, new Matrix4f());
        lighting.keepLightWhileTurned(root);
        turn.apply();
        wrist.apply();
        try {
            lighting.render(pass(root, next), -1);
            assertEquals(12, recorder.vertices);
            assertEquals(east, recorder.firstLight);
            assertEquals(up, recorder.secondLight);
            assertEquals(north, recorder.light);
        } finally {
            wrist.cleanup();
            turn.cleanup();
        }
    }

    private static LitPass pass(GeoBone... roots) {
        var model = new BakedGeoModel(roots, Map.of(), null);
        return new LitPass(new PoseStack(), model, CardinalLighting.DEFAULT, false);
    }

    private static GeoBone faceBone(GeoBone parent, String name, Direction face,
            GeoBone... children) {
        var corner = new GeoVertex(face.getStepX(), face.getStepY(), face.getStepZ());
        var quad = new GeoQuad(new GeoVertex[] {corner, corner, corner, corner},
                face.getStepX(), face.getStepY(), face.getStepZ(), face);
        var cube = new GeoCube(new GeoQuad[] {quad}, Vec3.ZERO, Vec3.ZERO, new Vec3(1, 1, 1));
        return new CuboidGeoBone(parent, name, children, new GeoCube[] {cube}, new GeoLocator[0],
                .25F, .5F, .75F, 0, 0, 0);
    }

    @Test
    void aSolidNeighbourOnAnySideKeepsTheProcessorFaceLit() {
        checkFaces(ProcessorMachine.DEFINITION);
    }

    @Test
    void aSolidNeighbourOnAnySideKeepsTheSequencerFaceLit() {
        checkFaces(SequencerMachine.DEFINITION);
    }

    private static void checkFaces(MachineDefinition machine) {
        // North-facing footprint. Its cells see less sky than the open space around it.
        BlockPos master = new BlockPos(4, -60, 0);
        Map<BlockPos, Integer> cells = new HashMap<>();
        for (int cell = 0; cell < machine.cellCount(); cell++) {
            var offset = machine.cellOffset(cell);
            cells.put(master.offset(-offset.getX(), offset.getY(), offset.getZ()),
                    LightCoordsUtil.pack(0, 12));
        }
        BlockFaceLighting lighting = new BlockFaceLighting(() -> true);
        long tick = 0;
        for (Direction side : Direction.values()) {
            var level = new LightLevel(cells, master.relative(side), LightCoordsUtil.FULL_SKY);
            lighting.sample(level, master, level.getBlockState(master), tick++);
            for (Direction face : Direction.values()) {
                int expected = face == side ? LightCoordsUtil.FULL_SKY
                        : cells.getOrDefault(master.relative(face), LightCoordsUtil.FULL_SKY);
                assertEquals(expected, vertexLight(lighting, face), side + " solid, face " + face);
            }
        }
    }

    @Test
    void aDarkFaceUsesAvailableBlockLightAndStaysDarkWhenNoneRemains() {
        BlockPos master = BlockPos.ZERO;
        var lighting = new BlockFaceLighting(() -> true);
        int torch = LightCoordsUtil.pack(9, 0);
        var level = new LightLevel(Map.of(master.east(), torch), master.west(), 0);
        lighting.sample(level, master, level.getBlockState(master), 0);
        assertEquals(torch, vertexLight(lighting, Direction.WEST));
        assertEquals(torch, vertexLight(lighting, Direction.UP));

        var mixed = new LightLevel(Map.of(master.east(), torch), master.west(),
                LightCoordsUtil.FULL_SKY);
        lighting.sample(mixed, master, mixed.getBlockState(master), 1);
        assertEquals(LightCoordsUtil.pack(9, 15), vertexLight(lighting, Direction.WEST));
        assertEquals(torch, vertexLight(lighting, Direction.EAST));

        var center = new LightLevel(Map.of(master, torch), master.west(), 0);
        lighting.sample(center, master, center.getBlockState(master), 2);
        assertEquals(torch, vertexLight(lighting, Direction.WEST));

        var dark = new LightLevel(Map.of(), master.west(), 0);
        lighting.sample(dark, master, dark.getBlockState(master), 3);
        assertEquals(0, vertexLight(lighting, Direction.WEST));
    }

    /** A face inside the master cell, or a sloped one, is lit from the master cell. */
    @Test
    void anInsetOrSlopedFaceTakesTheMasterCellsLight() {
        BlockPos master = BlockPos.ZERO;
        int inside = LightCoordsUtil.pack(0, 14);
        var level = new LightLevel(Map.of(master, inside), master.above(2),
                LightCoordsUtil.FULL_SKY);
        var lighting = new BlockFaceLighting(() -> true);
        lighting.sample(level, master, level.getBlockState(master), 0);
        for (Direction face : Direction.values()) {
            assertEquals(inside, vertexLight(lighting, new Vector3f(0.5F), face.getUnitVec3f()),
                    "inset " + face);
            assertEquals(LightCoordsUtil.FULL_SKY, vertexLight(lighting, face), "edge " + face);
        }
        float half = (float) Math.sqrt(0.5);
        assertEquals(inside, vertexLight(lighting, new Vector3f(0.0F),
                new Vector3f(-half, 0.0F, -half)), "sloped");
    }

    /** Returns the light of a vertex on the master cell's edge on the face's side. */
    private static int vertexLight(BlockFaceLighting lighting, Direction face) {
        return vertexLight(lighting, new Vector3f(Math.max(face.getStepX(), 0),
                Math.max(face.getStepY(), 0), Math.max(face.getStepZ(), 0)),
                face.getUnitVec3f());
    }

    private static int vertexLight(BlockFaceLighting lighting, Vector3fc place,
            Vector3fc normal) {
        Recorder recorder = new Recorder();
        lighting.wrap(recorder, new Matrix4f()).addVertex(place.x(), place.y(), place.z(), -1, 0,
                0, 0, LightCoordsUtil.FULL_BRIGHT, normal.x(), normal.y(), normal.z());
        return recorder.light;
    }

    @Test
    void aFaceAlongAnAxisGetsItsBlockShade() {
        for (CardinalLighting lighting : new CardinalLighting[] {CardinalLighting.DEFAULT,
                CardinalLighting.NETHER}) {
            for (Direction face : Direction.values()) {
                assertEquals(lighting.byFace(face), BlockFaceLighting.blendedShade(lighting,
                        face.getStepX(), face.getStepY(), face.getStepZ()), EPSILON,
                        face + " in " + lighting);
            }
        }
    }

    @Test
    void aNormalBetweenTwoFacesGetsTheirMeanShade() {
        float half = (float) Math.sqrt(0.5);
        CardinalLighting lighting = CardinalLighting.DEFAULT;

        assertEquals((lighting.up() + lighting.north()) / 2.0F,
                BlockFaceLighting.blendedShade(lighting, 0.0F, half, -half), EPSILON);
    }

    @Test
    void theShadeDoesNotDependOnTheNormalsLength() {
        CardinalLighting lighting = CardinalLighting.DEFAULT;

        assertEquals(BlockFaceLighting.blendedShade(lighting, 0.3F, -0.4F, 0.5F),
                BlockFaceLighting.blendedShade(lighting, 0.6F, -0.8F, 1.0F), EPSILON);
    }

    @Test
    void aZeroNormalGetsTheUpShade() {
        assertEquals(CardinalLighting.DEFAULT.up(),
                BlockFaceLighting.blendedShade(CardinalLighting.DEFAULT, 0.0F, 0.0F, 0.0F),
                EPSILON);
    }

    @Test
    void theNearestFaceIsTheLargestPart() {
        for (Direction face : Direction.values()) {
            assertEquals(face, BlockFaceLighting.nearestFace(face.getStepX(), face.getStepY(),
                    face.getStepZ()));
        }
        assertEquals(Direction.EAST, BlockFaceLighting.nearestFace(0.8F, 0.1F, -0.5F));
        assertEquals(Direction.NORTH, BlockFaceLighting.nearestFace(0.2F, -0.3F, -0.9F));
        assertEquals(Direction.UP, BlockFaceLighting.nearestFace(0.5F, 0.5F, 0.5F), "a tie");
        assertEquals(Direction.DOWN, BlockFaceLighting.nearestFace(0.70710683F, -0.7071067F,
                0.0F), "a tie after rounding");
    }

    /**
     * A sloped face that stands still takes the rule of the loader's block lighter. A swinging
     * door has no block model to match: on both loaders its shade moves with no jump.
     */
    @Test
    void aStillSlopeFollowsTheLoaderAndATurningPartAlwaysBlends() {
        for (boolean blendsSlopes : new boolean[] {false, true}) {
            var lighting = new BlockFaceLighting(() -> blendsSlopes);
            var level = new LightLevel(Map.of(), BlockPos.ZERO.above(2), 0);
            lighting.sample(level, BlockPos.ZERO, level.getBlockState(BlockPos.ZERO), 0);
            // Overworld sides are 0.8 and 0.6: one degree each side of halfway between them.
            assertEquals(blendsSlopes ? 0.7035F : 0.8F, sideShade(lighting, 44, false), 0.005F);
            assertEquals(blendsSlopes ? 0.6965F : 0.6F, sideShade(lighting, 46, false), 0.005F);
            assertEquals(0.7035F, sideShade(lighting, 44, true), 0.005F);
            assertEquals(0.6965F, sideShade(lighting, 46, true), 0.005F);
        }
    }

    /** Returns the drawn shade of a south face that looks the angle towards the east. */
    private static float sideShade(BlockFaceLighting lighting, int degrees, boolean turning) {
        GeoBone side = faceBone(null, "side", Direction.SOUTH);
        var pose = BoneSnapshot.create(side).setRotY((float) Math.toRadians(degrees));
        Recorder recorder = new Recorder();
        lighting.wrap(recorder, new Matrix4f());
        lighting.keepLightWhileTurned(turning ? side : null);
        pose.apply();
        try {
            lighting.render(pass(side), -1);
            assertEquals(4, recorder.vertices);
            return ARGB.red(recorder.color) / 255.0F;
        } finally {
            pose.cleanup();
        }
    }

    /**
     * The vertex keeps its place and texture, takes its face's shade in its colour and the
     * light's normal; with no frame light taken yet, its light is 0.
     */
    @Test
    void aVertexTakesItsFaceShadeAndTheLightsNormal() {
        Recorder recorder = new Recorder();
        VertexConsumer lit = new BlockFaceLighting(() -> true).wrap(recorder, new Matrix4f());

        lit.addVertex(1.0F, 2.0F, 3.0F, -1, 0.25F, 0.5F, 7, 0xF000F0, 1.0F, 0.0F, 0.0F);

        assertEquals(ARGB.scaleRGB(-1, CardinalLighting.DEFAULT.east()), recorder.color);
        assertEquals(0, recorder.light);
        assertEquals(7, recorder.overlay);
        assertEquals(0.25F, recorder.u, EPSILON);
        assertEquals(1.0F, recorder.normal.length(), EPSILON);
        assertFullyLit(recorder.normal, new Vector3f(0.2F, 1.0F, -0.7F).normalize(),
                new Vector3f(-0.2F, 1.0F, 0.7F).normalize(), "Overworld");
        assertFullyLit(recorder.normal, new Vector3f(0.2F, 1.0F, -0.7F).normalize(),
                new Vector3f(-0.2F, -1.0F, 0.7F).normalize(), "Nether");
    }

    /**
     * Checks the entity shader's light ({@code minecraft_mix_light} in {@code light.glsl}) for
     * a normal under the two diffuse lights of {@code Lighting}: it must reach 1.0.
     */
    private static void assertFullyLit(Vector3f normal, Vector3f light0, Vector3f light1,
            String where) {
        float accumulated = Math.max(0.0F, light0.dot(normal)) + Math.max(0.0F,
                light1.dot(normal));
        float lit = Math.min(1.0F, accumulated * 0.6F + 0.4F);
        assertTrue(lit >= 1.0F - EPSILON, "the shader lights the normal " + normal + " to " + lit
                + " in the " + where);
    }

    /** One opaque cell, with specified light levels inside the footprint and outside it. */
    record LightLevel(Map<BlockPos, Integer> cells, BlockPos solid, int outside,
            CardinalLighting cardinalLighting) implements BlockAndTintGetter {
        LightLevel {
            cells = Map.copyOf(cells);
        }

        LightLevel(Map<BlockPos, Integer> cells, BlockPos solid, int outside) {
            this(cells, solid, outside, CardinalLighting.DEFAULT);
        }

        @Override
        public int getBrightness(LightLayer layer, BlockPos pos) {
            int light = this.solid.equals(pos) ? 0 : this.cells.getOrDefault(pos, this.outside);
            return layer == LightLayer.SKY
                    ? LightCoordsUtil.sky(light) : LightCoordsUtil.block(light);
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return (this.solid.equals(pos) ? Blocks.STONE : Blocks.AIR).defaultBlockState();
        }

        @Override
        public LevelLightEngine getLightEngine() {
            return LevelLightEngine.EMPTY;
        }

        @Override
        public int getBlockTint(BlockPos pos, ColorResolver color) {
            return EMPTY.getBlockTint(pos, color);
        }

        @Override
        public @Nullable BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public int getHeight() {
            return EMPTY.getHeight();
        }

        @Override
        public int getMinY() {
            return EMPTY.getMinY();
        }
    }

    /** Keeps the one vertex written in one call, or the last colour written by itself. */
    static class Recorder implements VertexConsumer {
        int color;
        int light;
        private int vertices;
        private int firstLight;
        private int secondLight;
        private int overlay;
        private float u;
        private final Vector3f normal = new Vector3f();

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay,
                int light, float normalX, float normalY, float normalZ) {
            this.color = color;
            this.light = light;
            if (vertices == 0) {
                firstLight = light;
            } else if (vertices == 4) {
                secondLight = light;
            }
            vertices++;
            this.overlay = overlay;
            this.u = u;
            this.normal.set(normalX, normalY, normalZ);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int color) {
            this.color = color;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            return this;
        }
    }
}
