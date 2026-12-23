package net.dumbcode.projectnublar.client.incubator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.machine.LitPass;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Box;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.CardinalLighting;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Checks the pixels of the screen before the renderer applies the face lighting. */
final class IncubatorScreensTest {
    private static final int RUN_TICKS = 600;

    private final IncubatorScreens screen = new IncubatorScreens(new ScreenState());

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** Returns nine places with no egg but one, which has these ticks behind it. */
    private static RunClock[] clocks(int place, int ticks, boolean running) {
        RunClock[] clocks = new RunClock[9];
        Arrays.fill(clocks, RunClock.STOPPED);
        clocks[place] = new RunClock(0, ticks, RUN_TICKS, running);
        return clocks;
    }

    private void incubate(int ticks, @Nullable DyeColor bodyDye) {
        powered(clocks(0, ticks, true), bodyDye, 0, 0);
        assertTrue(screen.paints());
    }

    private void powered(
            RunClock[] clocks, @Nullable DyeColor bodyDye, long gameTime, float partialTick) {
        screen.sample(true, 0, 1, clocks, bodyDye, gameTime, partialTick);
    }

    /** Shows a frame of an Incubator that has lost its power, with its egg at half its run. */
    private void unpowered(long lossTime, float light, long gameTime) {
        screen.sample(false, lossTime, light, clocks(0, 300, false), null, gameTime, 0);
    }

    @Test
    void theScreenShowsOneRowPerSixthOfTheLargestProgress() throws IOException {
        int[] ticks = {0, 1, 100, 101, 200, 201, 300, 400, 500, 501, 600};
        int[] rows = {0, 1, 1, 2, 2, 3, 3, 4, 5, 6, 6};
        for (int i = 0; i < ticks.length; i++) {
            for (int largest : new int[] {0, 4, 8}) {
                RunClock[] clocks = clocks(largest, ticks[i], true);
                clocks[(largest + 1) % 9] = new RunClock(0, ticks[i] / 2, RUN_TICKS, true);
                powered(clocks, null, 0, 0);
                checkRows(rows[i], null, ticks[i] + " ticks at place " + largest);
            }
        }
    }

    /** The client works out the progress itself, also between two ticks. */
    @Test
    void theScreenFillsWithTheGameTime() throws IOException {
        RunClock[] clocks = clocks(2, 90, true);
        powered(clocks, null, 10, 0);
        checkRows(1, null, "after 10 ticks");
        powered(clocks, null, 10, 0.5F);
        checkRows(2, null, "half a tick later");
    }

    /** Checks that the lowest rows are lit and that the others are off. */
    private void checkRows(int lit, @Nullable DyeColor bodyDye, String when) throws IOException {
        BufferedImage painted = read(bodyDye == null ? "opaque" : "shade_royal_blue");
        BufferedImage off = read("lights_off");
        assertTrue(screen.paints(), when);
        for (int v = 81; v <= 86; v++) {
            BufferedImage file = v > 86 - lit ? painted : off;
            for (int u = 5; u <= 9; u++) {
                int expected = file.getRGB(u, v) & 0xFFFFFF;
                assertEquals(expected, screen.pixel(u, v), when + ", pixel " + u + "," + v);
            }
        }
    }

    @Test
    void nothingIsPaintedAtIdleAndWithNoPower() {
        incubate(300, null);
        powered(clocks(0, 0, false), null, 0, 0);
        assertFalse(screen.paints(), "at idle");
        incubate(300, null);
        powered(clocks(0, 300, false), null, 0, 0);
        assertFalse(screen.paints(), "with an egg that waits");
        incubate(300, null);
        unpowered(1, 0, 11);
        assertFalse(screen.paints(), "when the fade is over");
        unpowered(1, 0, 1000);
        assertFalse(screen.paints(), "with no power for longer");
    }

    /** One row is lit. The five others must not light up when the power goes. */
    @Test
    void aPowerLossFadesTheRowsOfTheLastPoweredFrame() throws IOException {
        incubate(50, null);
        unpowered(1, 1, 1);
        checkRows(1, null, "at the power loss");
        unpowered(1, 0.5F, 5);
        checkFadingRow("in the fade");
        unpowered(1, 0, 11);
        assertFalse(screen.paints(), "after the fade");
    }

    /** Checks a screen at half its light, with its lowest row lit and the others off. */
    private void checkFadingRow(String when) {
        assertTrue(screen.paints(), when);
        assertEquals(0x373737, screen.pixel(5, 81), when + ", an unlit row");
        // Half way from #313131 to #3780C5.
        assertEquals(0x34587B, screen.pixel(5, 86), when + ", the lit row");
    }

    /** The player looks away 9 ticks before the power loss and back in the fade. */
    @Test
    void theRowsStayToTheEndOfTheFadeAlsoWithNoFrameJustBeforeThePowerLoss() {
        powered(clocks(0, 50, true), null, 100, 0);
        unpowered(109, 0.5F, 111);
        checkFadingRow("back in view");
        unpowered(109, 0.5F, 118);
        checkFadingRow("in the last tick of the fade");
        unpowered(109, 0, 119);
        assertFalse(screen.paints(), "after the fade");
    }

    /** At idle the whole screen is lit, by the texture and its glow, which fade by themselves. */
    @Test
    void aPowerLossAtIdlePaintsNothing() {
        powered(clocks(0, 0, false), null, 0, 0);
        unpowered(1, 0.5F, 5);
        assertFalse(screen.paints());
    }

    @Test
    void anIncubatorThatComesIntoViewWithNoPowerIsDark() throws IOException {
        unpowered(499, 0.9F, 500);
        checkRows(0, null, "in view for the first time, in the fade");
        unpowered(499, 0, 510);
        assertFalse(screen.paints(), "after the fade");

        // In view again, with its last powered frame long before the power loss.
        powered(clocks(0, 600, true), null, 1000, 0);
        unpowered(1100, 0.9F, 1101);
        checkRows(0, null, "in view again, in the fade");
        powered(clocks(0, 0, false), null, 2000, 0);
        unpowered(2100, 0.9F, 2101);
        checkRows(0, null, "in view again after an idle frame");
    }

    /** What the game gets to draw: one square for each pixel, on its place of the model. */
    @Test
    void theDrawnScreenFillsTheModelsScreenFromTheBottomUp() throws IOException {
        BakedIncubator incubator = new BakedIncubator();
        incubate(200, null);
        Squares drawn = draw(incubator);
        assertEquals(30, drawn.colours.size());

        float lowestOff = Float.POSITIVE_INFINITY;
        float highestLit = Float.NEGATIVE_INFINITY;
        for (int v = 81; v <= 86; v++) {
            BufferedImage file = read(v >= 85 ? "opaque" : "lights_off");
            for (int u = 5; u <= 9; u++) {
                String pixel = "pixel " + u + "," + v;
                Vector3f middle = onScreen(incubator, u + 0.5F, v + 0.5F);
                int square = drawn.at(middle);
                assertEquals(file.getRGB(u, v), drawn.colours.get(square), pixel);
                Vector3f corner = onScreen(incubator, u, v);
                assertTrue(drawn.hasCorner(square, corner), pixel + " has another size");
                if (v >= 85) {
                    highestLit = Math.max(highestLit, middle.y);
                } else {
                    lowestOff = Math.min(lowestOff, middle.y);
                }
            }
        }
        assertTrue(highestLit < lowestOff, "the lit rows are not at the bottom");
    }

    private Squares draw(BakedIncubator incubator) {
        var evenLight = new CardinalLighting(1, 1, 1, 1, 1, 1);
        var pass = new LitPass(new PoseStack(), incubator.model, evenLight, true);
        var tasks = new SubmitNodeStorage();
        screen.submitWhole(pass, tasks, 0, 1);

        Squares squares = new Squares();
        tasks.drainPhases(phase ->
                phase.sortInto((submit, _) -> {
                    var geometry = (CustomFeatureRenderer.Submit) submit;
                    geometry.customGeometryRenderer().render(geometry.pose(), squares);
                }));
        return squares;
    }

    /** Returns where GeckoLib draws a point of the texture on the front of the screen's cube. */
    private static Vector3f onScreen(BakedIncubator incubator, float u, float v) {
        var bone = (CuboidGeoBone) incubator.model.getBone("arm_base").orElseThrow();
        GeoCube cube = bone.cubes[4];
        Vector3f topLeft = new Vector3f();
        Vector3f right = new Vector3f();
        Vector3f down = new Vector3f();
        for (GeoQuad quad : cube.quads()) {
            if (quad == null || quad.direction() != Direction.NORTH) {
                continue;
            }
            for (GeoVertex vertex : quad.vertices()) {
                boolean atRight = Math.round(vertex.texU() * 128) == 10;
                boolean atBottom = Math.round(vertex.texV() * 128) == 87;
                if (!atRight || !atBottom) {
                    Vector3f corner = atRight ? right : atBottom ? down : topLeft;
                    corner.set(vertex.posX(), vertex.posY(), vertex.posZ());
                }
            }
        }
        right.sub(topLeft).mul((u - 5) / 5);
        down.sub(topLeft).mul((v - 81) / 6);

        PoseStack turn = new PoseStack();
        cube.translateToPivotPoint(turn);
        cube.rotate(turn);
        cube.translateAwayFromPivotPoint(turn);
        return turn.last().pose().transformPosition(topLeft.add(right).add(down));
    }

    /** Keeps the four corners and the colour of each drawn square. */
    private static final class Squares implements VertexConsumer {
        /** The picture lies a hundredth of a pixel in front of the model. */
        private static final float NEAR = 0.02F / 16;

        private final List<Vector3f> corners = new ArrayList<>();
        private final List<Integer> colours = new ArrayList<>();

        /** Returns the square with its middle at a point. */
        int at(Vector3f point) {
            for (int square = 0; square < colours.size(); square++) {
                Vector3f middle = new Vector3f();
                for (int corner = 0; corner < 4; corner++) {
                    middle.add(corners.get(4 * square + corner));
                }
                if (middle.div(4).distance(point) < NEAR) {
                    return square;
                }
            }
            throw new AssertionError("nothing is drawn at " + point);
        }

        boolean hasCorner(int square, Vector3f point) {
            return corners.subList(4 * square, 4 * square + 4).stream()
                    .anyMatch(corner -> corner.distance(point) < NEAR);
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            corners.add(new Vector3f(x, y, z));
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            if (corners.size() % 4 == 0) {
                colours.add(argb);
            }
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return setColor(ARGB.color(alpha, red, green, blue));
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

    @Test
    void theRectangleIsThePixelsOfThePlan() throws IOException {
        assertEquals(new Box(5, 81, 5, 6), IncubatorScreens.SCREEN);
        BakedIncubator incubator = new BakedIncubator();
        var north =
                incubator.cubes("arm_base").get(4).getAsJsonObject("uv").getAsJsonObject("north");
        assertEquals(List.of(5.0, 81.0), boxed(BakedIncubator.numbers(north, "uv")));
        assertEquals(List.of(5.0, 6.0), boxed(BakedIncubator.numbers(north, "uv_size")));
        assertTrue(IncubatorScreens.screenLayer.resolve(incubator.model), "one face holds it");
    }

    private static List<Double> boxed(double[] numbers) {
        return Arrays.stream(numbers).boxed().toList();
    }

    @Test
    void eachColourIsItsPixelOfItsFile() throws IOException {
        incubate(RUN_TICKS, null);
        checkRows(6, null, "a full screen");
        incubate(0, null);
        checkRows(0, null, "an empty screen");
    }

    @Test
    void aLightBlueBodyTakesTheShadesColours() throws IOException {
        incubate(RUN_TICKS, DyeColor.LIGHT_BLUE);
        checkRows(6, DyeColor.LIGHT_BLUE, "a full screen");
        incubate(300, DyeColor.LIGHT_BLUE);
        checkRows(3, DyeColor.LIGHT_BLUE, "half a screen");
        incubate(300, DyeColor.CYAN);
        checkRows(3, null, "a cyan body");
    }

    private static BufferedImage read(String name) throws IOException {
        Path textures = Path.of("common/src/main/resources/assets/projectnublar/textures/block");
        return ImageIO.read(
                RepositoryFiles.resolve(textures.resolve("incubator_" + name + ".png")).toFile());
    }
}
