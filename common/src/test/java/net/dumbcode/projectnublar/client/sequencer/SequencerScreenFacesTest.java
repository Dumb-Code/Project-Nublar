package net.dumbcode.projectnublar.client.sequencer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.loading.definition.geometry.Geometry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.machine.LitPass;
import net.dumbcode.projectnublar.client.machine.ScreenLayer;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Box;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.CardinalLighting;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SequencerScreenFacesTest {
    private static final Box MONITOR = new Box(78, 79, 13, 8);
    private static final Box COMPUTER = new Box(33, 55, 7, 3);

    /** The turn of the model about y for each facing, as GeckoLib's block renderer turns it. */
    private static final Map<Direction, Float> TURNS =
            Map.of(
                    Direction.NORTH, 0.0F,
                    Direction.WEST, 90.0F,
                    Direction.SOUTH, 180.0F,
                    Direction.EAST, -90.0F);

    /** The Overworld, and a made-up level with another shade on each side. */
    private static final List<CardinalLighting> LEVELS =
            List.of(
                    CardinalLighting.DEFAULT,
                    new CardinalLighting(0.3F, 0.95F, 0.85F, 0.75F, 0.65F, 0.55F));

    /**
     * How much of the up shade NeoForge blends into the small screen, which leans 65 degrees
     * forward: the square of cos 65. The rest is the shade of the machine's front. In the Overworld
     * that gives 0.671 east and west and 0.836 north and south.
     */
    private static final float SMALL_SCREEN_UP_SHARE = 0.17861F;

    /** The two diffuse lights of a level, {@code Lighting}. */
    private static final Vector3f LIGHT_0 = new Vector3f(0.2F, 1.0F, -0.7F).normalize();

    private static final Vector3f LIGHT_1 = new Vector3f(-0.2F, 1.0F, 0.7F).normalize();

    /** Two roundings to a whole channel value. */
    private static final int ROUNDING = 2;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eachGlassBoxHasExactlyOneFaceOnItsOwnBone() throws IOException {
        BakedGeoModel model = model();
        assertTrue(new ScreenLayer("monitor_primary", MONITOR).resolve(model));
        assertTrue(new ScreenLayer("computer", COMPUTER).resolve(model));
        assertTrue(SequencerScreens.monitor().resolve(model));
        assertTrue(SequencerScreens.computer().resolve(model));
    }

    /**
     * The door swap: the idle block model shows the glow mask in the shade of its face, and the
     * renderer draws the pictures over it while the door moves. Both show the same colours, with
     * NeoForge's enhanced lighting and with the nearest-face rule of vanilla and Fabric.
     */
    @Test
    void bothScreensKeepTheColoursOfTheIdleBlockModelOnEveryFacing() throws IOException {
        SequencerScreenState state = idle();
        for (CardinalLighting level : LEVELS) {
            for (Direction facing : TURNS.keySet()) {
                float front = level.byFace(facing);
                float blend =
                        SMALL_SCREEN_UP_SHARE * level.up() + (1 - SMALL_SCREEN_UP_SHARE) * front;
                for (boolean enhanced : new boolean[] {true, false}) {
                    var poses = new PoseStack();
                    poses.mulPose(Axis.YP.rotationDegrees(TURNS.get(facing)));
                    var pass = new LitPass(poses, model(), level, enhanced);
                    String where = facing + (enhanced ? ", enhanced" : ", nearest face");
                    assertBlockColours(
                            new SequencerScreens.Monitor(state), pass, MONITOR, front, where);
                    assertBlockColours(
                            new SequencerScreens.Computer(state),
                            pass,
                            COMPUTER,
                            enhanced ? blend : front,
                            where);
                }
            }
        }
    }

    private static void assertBlockColours(
            ScreenLayer.Picture picture, LitPass pass, Box glass, float shade, String where)
            throws IOException {
        var tasks = new SubmitNodeStorage();
        picture.submit(pass, tasks, 0, 1, 0);
        GlassPixels screen = draw(tasks);

        BufferedImage glow = texture("block/sequencer_glow");
        for (int y = 0; y < glass.height(); y++) {
            for (int x = 0; x < glass.width(); x++) {
                int block = ARGB.scaleRGB(glow.getRGB(glass.u() + x, glass.v() + y), shade);
                int drawn = screen.pixels.getRGB(x, y);
                String pixel =
                        "%s pixel %d,%d facing %s: block %06X, renderer %06X"
                                .formatted(
                                        picture.getClass().getSimpleName(),
                                        x,
                                        y,
                                        where,
                                        block & 0xFFFFFF,
                                        drawn & 0xFFFFFF);
                assertEquals(ARGB.red(block), ARGB.red(drawn), ROUNDING, pixel);
                assertEquals(ARGB.green(block), ARGB.green(drawn), ROUNDING, pixel);
                assertEquals(ARGB.blue(block), ARGB.blue(drawn), ROUNDING, pixel);
            }
        }
    }

    @Test
    void theFirstReadoutAndEmptyBarMatchEveryMonitorPixelOfTheGlowMask() throws IOException {
        BufferedImage glow = texture("block/sequencer_glow");
        SequencerScreenState state = idle();
        var monitor = new SequencerScreens.Monitor(state);
        var pose = new PoseStack().last();
        var screen = new GlassPixels();
        monitor.paper(pose, screen);
        monitor.bar(pose, screen);
        screen.texture = texture("machine/sequencer_readout");
        monitor.strip(pose, screen);
        screen.texture = glow;
        monitor.track(pose, screen);

        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 13; x++) {
                assertEquals(
                        glow.getRGB(MONITOR.u() + x, MONITOR.v() + y),
                        screen.pixels.getRGB(x, y),
                        "monitor pixel " + x + "," + y);
            }
        }
    }

    /** Returns the screens of a powered Sequencer with no job. */
    private static SequencerScreenState idle() {
        SequencerScreenState state = new SequencerScreenState();
        state.step(0, false, true, -1);
        state.sample(0, false, 0, false);
        return state;
    }

    private static BakedGeoModel model() throws IOException {
        String path = "/assets/projectnublar/geckolib/models/block/sequencer.geo.json";
        var file = Objects.requireNonNull(SequencerScreenFacesTest.class.getResourceAsStream(path));
        try (var reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
            return Geometry.GSON
                    .fromJson(reader, Geometry.class)
                    .bake(Identifier.withDefaultNamespace("sequencer"));
        }
    }

    /** Draws each submitted geometry in its draw order, flat in the pixels of the glass. */
    private static GlassPixels draw(SubmitNodeStorage tasks) throws IOException {
        // RenderTypes makes one type for each texture, so the types compare by identity.
        Map<RenderType, BufferedImage> textures =
                Map.of(
                        emissive("machine/sequencer_readout"),
                        texture("machine/sequencer_readout"),
                        emissive("block/sequencer"),
                        texture("block/sequencer"),
                        emissive("block/sequencer_glow"),
                        texture("block/sequencer_glow"));
        var screen = new GlassPixels();
        tasks.drainPhases(phase ->
                phase.sortInto((submit, _) -> {
                    var geometry = (CustomFeatureRenderer.Submit) submit;
                    RenderType type = geometry.renderType();
                    screen.texture = textures.get(type);
                    assertEquals(
                            type == RenderTypes.textBackground(),
                            screen.texture == null,
                            "unknown texture");
                    var flat = new PoseStack().last();
                    flat.normal().set(geometry.pose().normal());
                    geometry.customGeometryRenderer().render(flat, screen);
                }));
        return screen;
    }

    private static RenderType emissive(String texture) {
        return RenderTypes.entityTranslucentEmissive(
                Constants.modLoc("textures/" + texture + ".png"));
    }

    private static BufferedImage texture(String name) throws IOException {
        String file = "/assets/projectnublar/textures/" + name + ".png";
        try (var stream =
                Objects.requireNonNull(SequencerScreenFacesTest.class.getResourceAsStream(file))) {
            return ImageIO.read(stream);
        }
    }

    // The unsqueezed, stationary quads have integer edges and one texel per glass pixel.
    private static final class GlassPixels implements VertexConsumer {
        private final BufferedImage pixels = new BufferedImage(13, 8, BufferedImage.TYPE_INT_ARGB);
        private @Nullable BufferedImage texture;
        private int corner;
        private int left;
        private int top;
        private int right;
        private int bottom;
        private int u;
        private int v;
        private int colour;
        private float entityLight;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            if (this.corner == 0) {
                this.left = Math.round(x);
                this.top = Math.round(y);
            } else if (this.corner == 2) {
                this.right = Math.round(x);
                this.bottom = Math.round(y);
            }
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            this.colour = argb;
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if (this.corner == 0) {
                BufferedImage source = Objects.requireNonNull(this.texture);
                this.u = Math.round(u * source.getWidth());
                this.v = Math.round(v * source.getHeight());
            }
            return this;
        }

        @Override
        public VertexConsumer setLight(int light) {
            assertEquals(LightCoordsUtil.FULL_BRIGHT, light);
            this.corner = (this.corner + 1) % 4;
            if (this.corner == 0) {
                for (int y = this.top; y < this.bottom; y++) {
                    for (int x = this.left; x < this.right; x++) {
                        int argb = this.colour;
                        if (this.texture != null) {
                            int texel =
                                    this.texture.getRGB(
                                            this.u + x - this.left, this.v + y - this.top);
                            argb = ARGB.scaleRGB(ARGB.multiply(texel, argb), this.entityLight);
                        }
                        if (ARGB.alpha(argb) != 0) {
                            this.pixels.setRGB(x, y, argb);
                        }
                    }
                }
            }
            return this;
        }

        /** Takes the light that the entity shader gives the normal, {@code light.glsl}. */
        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            float lights = Math.max(0, LIGHT_0.dot(x, y, z)) + Math.max(0, LIGHT_1.dot(x, y, z));
            this.entityLight = Math.min(1, lights * 0.6F + 0.4F);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            throw new AssertionError("Expected packed light");
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            throw new AssertionError("Expected quads");
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            throw new AssertionError("Expected packed colour");
        }
    }
}
