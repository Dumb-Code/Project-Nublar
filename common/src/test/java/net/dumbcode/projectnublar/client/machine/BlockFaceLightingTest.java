package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.CardinalLighting;
import org.joml.Vector3f;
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
    void aFaceAlongAnAxisGetsItsBlockShade() {
        for (CardinalLighting lighting : new CardinalLighting[] {CardinalLighting.DEFAULT,
                CardinalLighting.NETHER}) {
            for (Direction face : Direction.values()) {
                assertEquals(lighting.byFace(face), BlockFaceLighting.shade(lighting,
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
                BlockFaceLighting.shade(lighting, 0.0F, half, -half), EPSILON);
    }

    @Test
    void theShadeDoesNotDependOnTheNormalsLength() {
        CardinalLighting lighting = CardinalLighting.DEFAULT;

        assertEquals(BlockFaceLighting.shade(lighting, 0.3F, -0.4F, 0.5F),
                BlockFaceLighting.shade(lighting, 0.6F, -0.8F, 1.0F), EPSILON);
    }

    @Test
    void aZeroNormalGetsTheUpShade() {
        assertEquals(CardinalLighting.DEFAULT.up(),
                BlockFaceLighting.shade(CardinalLighting.DEFAULT, 0.0F, 0.0F, 0.0F), EPSILON);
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
    }

    /**
     * The vertex keeps its place and texture, takes its face's shade in its colour and the
     * light's normal; with no frame light taken yet, its light is 0.
     */
    @Test
    void aVertexTakesItsFaceShadeAndTheLightsNormal() {
        Recorder recorder = new Recorder();
        VertexConsumer lit = new BlockFaceLighting().wrap(recorder);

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

    /** Keeps the one vertex written in one call. */
    private static final class Recorder implements VertexConsumer {
        private int color;
        private int light;
        private int overlay;
        private float u;
        private final Vector3f normal = new Vector3f();

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay,
                int light, float normalX, float normalY, float normalZ) {
            this.color = color;
            this.light = light;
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
