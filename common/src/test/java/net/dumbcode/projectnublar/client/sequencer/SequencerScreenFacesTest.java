package net.dumbcode.projectnublar.client.sequencer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.loading.definition.geometry.Geometry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.client.machine.ScreenLayer;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Box;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

class SequencerScreenFacesTest {
    @Test
    void eachGlassBoxHasExactlyOneFaceOnItsOwnBone() throws IOException {
        String path = "/assets/projectnublar/geckolib/models/block/sequencer.geo.json";
        var file = Objects.requireNonNull(getClass().getResourceAsStream(path));
        try (var reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
            var model =
                    Geometry.GSON
                            .fromJson(reader, Geometry.class)
                            .bake(Identifier.withDefaultNamespace("sequencer"));
            assertTrue(new ScreenLayer("monitor_primary", new Box(78, 79, 13, 8)).resolve(model));
            assertTrue(new ScreenLayer("computer", new Box(33, 55, 7, 3)).resolve(model));
            assertTrue(SequencerScreens.monitor().resolve(model));
            assertTrue(SequencerScreens.computer().resolve(model));
        }
    }

    @Test
    void theFirstReadoutAndEmptyBarMatchEveryMonitorPixelOfTheGlowMask() throws IOException {
        BufferedImage glow = texture("block/sequencer_glow");
        SequencerScreenState state = new SequencerScreenState();
        state.step(0, false, true, -1);
        state.sample(0, false, 0, false);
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
                        glow.getRGB(78 + x, 79 + y),
                        screen.pixels.getRGB(x, y),
                        "monitor pixel " + x + "," + y);
            }
        }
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
                            assertEquals(0xFFFFFFFF, argb);
                            argb =
                                    this.texture.getRGB(
                                            this.u + x - this.left, this.v + y - this.top);
                        }
                        if (argb != 0) {
                            this.pixels.setRGB(x, y, argb);
                        }
                    }
                }
            }
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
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
