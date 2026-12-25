package net.dumbcode.projectnublar.client.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.loading.definition.geometry.Geometry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.client.machine.LitPass;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.processor.rule.WaterGauge;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.CardinalLighting;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ProcessorScreensTest {
    private static final double EPSILON = 1e-7;
    private static final RunClock RUN = new RunClock(0, 0, 200, true);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theProgressMeterReadsTheRun() {
        var screens = new ProcessorScreens();
        sample(screens, 0, RUN, 0);
        sample(screens, 100, RUN, 0);
        assertEquals(.5, screens.fill(ProcessorScreens.PROGRESS), EPSILON);
        assertTrue(screens.lightShare(ProcessorScreens.PROGRESS) > 0);
        sample(screens, 199, RUN, 0);
        // The reset can reach the renderer before it sees the last tick.
        RunClock finished = new RunClock(200, 0, 200, false);
        sample(screens, 200, finished, 0);
        assertEquals(1, screens.fill(ProcessorScreens.PROGRESS), EPSILON);
        sample(screens, 240, finished, 0);
        assertEquals(0, screens.fill(ProcessorScreens.PROGRESS), EPSILON);
    }

    @Test
    void lookingBackAfterTheDrainDoesNotReplayTheFinish() {
        int end = RUN.runTimeTicks();
        RunClock finished = new RunClock(end, 0, end, false);
        for (int lastSeen = end - 1; lastSeen <= end; lastSeen++) {
            var screens = new ProcessorScreens();
            sample(screens, lastSeen, RUN, 0);
            sample(screens, end + ScreenTimes.TICKS_PER_SECOND, finished, 0);
            assertEquals(0, screens.fill(ProcessorScreens.PROGRESS), EPSILON);
        }
    }

    @Test
    void theWaterMeterReadsTheTankLevelAlsoAtIdle() {
        var screens = new ProcessorScreens();
        sample(screens, 0, RunClock.STOPPED, 16);
        assertEquals(.5, screens.fill(ProcessorScreens.WATER), EPSILON);
        sample(screens, 1, RunClock.STOPPED, 24);
        assertEquals(.5, screens.fill(ProcessorScreens.WATER), EPSILON);
        sample(screens, 6, RunClock.STOPPED, 24);
        double middle = screens.fill(ProcessorScreens.WATER);
        assertTrue(middle > .5 && middle < .75);
        sample(screens, 6, RunClock.STOPPED, 4);
        assertEquals(middle, screens.fill(ProcessorScreens.WATER), EPSILON);
        sample(screens, 26, RUN, 4);
        assertEquals(.125, screens.fill(ProcessorScreens.WATER), EPSILON);
        assertEquals(0, screens.lightShare(ProcessorScreens.WATER), EPSILON);
        sample(screens, 27, RUN, 32);
        sample(screens, 32, RUN, 32);
        double rising = screens.fill(ProcessorScreens.WATER);
        sample(screens, 32, RUN, 16);
        assertEquals(rising, screens.fill(ProcessorScreens.WATER), EPSILON);
        sample(screens, 52, RUN, 16);
        assertEquals(.5, screens.fill(ProcessorScreens.WATER), EPSILON);
    }

    @Test
    void onlyTheTopFilledWaterRowHasAStillHighlight() {
        var screens = new ProcessorScreens();
        sample(screens, 0, RunClock.STOPPED, 0);
        assertEquals(0, screens.fill(ProcessorScreens.WATER), EPSILON);
        assertEquals(0, screens.waterInks.fill(0));

        sample(screens, 1, RUN, 16);
        sample(screens, 11, RUN, 16);
        assertEquals(0x2B5EAC, screens.waterInks.fill(0));
        assertEquals(0x3780C5, screens.waterInks.fill(2));
        assertEquals(0x409BCF, screens.waterInks.fill(3));
        assertEquals(0, screens.waterInks.fill(4));
        sample(screens, 21, RUN, 16);
        assertEquals(0x409BCF, screens.waterInks.fill(3));
        assertEquals(0, screens.lightShare(ProcessorScreens.WATER), EPSILON);

        // The next quarter pixel gets the highlight as soon as it has water.
        sample(screens, 22, RUN, 17);
        assertEquals(0x409BCF, screens.waterInks.fill(3));
        sample(screens, 27, RUN, 17);
        assertEquals(0x3780C5, screens.waterInks.fill(3));
        assertEquals(0x409BCF, screens.waterInks.fill(4));
        sample(screens, 37, RunClock.STOPPED, 32);
        sample(screens, 47, RunClock.STOPPED, 32);
        assertEquals(0x409BCF, screens.waterInks.fill(7));
    }

    @Test
    void theWaterLevelKeepsTheFirstDropAndCapsOverfullTanks() {
        int steps = ProcessorBlockEntity.WATER_STEPS;
        assertEquals(32, steps);
        assertEquals(0, WaterGauge.fillRows(0, 2000, steps));
        assertEquals(1, WaterGauge.fillRows(1, 2000, steps));
        assertEquals(32, WaterGauge.fillRows(2000, 2000, steps));
        assertEquals(32, WaterGauge.fillRows(2500, 2000, steps));
        assertEquals(0, WaterGauge.fillRows(1, 0, steps));
    }

    @Test
    void theWaterMeterIsBlue() throws IOException {
        var water = ProcessorScreens.Palette.WATER;
        var progress = ProcessorScreens.Palette.PROGRESS;
        assertEquals(0x2B5EAC, water.fill(0));
        assertEquals(0x3780C5, water.fill(1));
        assertEquals(0x409BCF, water.shine());
        var greens = Set.of(progress.fill(0), progress.fill(1), progress.shine());
        var colours = sourceColours();
        for (int ink : Set.of(water.fill(0), water.fill(1), water.shine())) {
            assertTrue(colours.contains(ink));
            assertFalse(greens.contains(ink));
        }
    }

    @Test
    void everyMeterInkAndTheClosingLineComeFromTheTexture() throws IOException {
        var colours = sourceColours();
        assertEquals(0x409BCF, ProcessorScreens.LINE);
        assertTrue(colours.contains(ProcessorScreens.LINE));
        for (var inks : ProcessorScreens.Palette.values()) {
            assertTrue(colours.contains(inks.shine()));
            int height = inks == ProcessorScreens.Palette.COLUMN ? 6 : 8;
            for (int pixel = 0; pixel < height; pixel++) {
                assertTrue(colours.contains(inks.fill(pixel)));
                int track = pixel >= height - 2 ? 0x42485E : 0x383A51;
                assertEquals(track, inks.track(pixel));
                assertTrue(colours.contains(inks.track(pixel)));
            }
        }
    }

    @Test
    void theColumnsMoveOnlyWhileARunWorks() {
        var screens = new ProcessorScreens();
        sample(screens, 0, RunClock.STOPPED, 0);
        assertFalse(screens.movingColumns());
        sample(screens, 1, RUN, 0);
        assertTrue(screens.movingColumns());
        sample(screens, 2, RunClock.STOPPED, 0);
        assertFalse(screens.movingColumns());
        for (int column = 0; column < 2; column++) {
            int first = ProcessorScreens.columnLevel(0, column, 0, true);
            boolean moved = false;
            for (int tick = 0; tick < 200; tick++) {
                assertEquals(2 + column, ProcessorScreens.columnLevel(0, column, tick, false));
                int level = ProcessorScreens.columnLevel(0, column, tick, true);
                assertTrue(level >= 0 && level <= 6);
                assertEquals(
                        ProcessorScreens.columnLevel(0, column, tick - tick % 10, true), level);
                moved |= level != first;
            }
            assertTrue(moved);
        }
    }

    @Test
    void theColumnsAreTheSameForTheSameBlockAndTime() {
        boolean differentColumns = false;
        boolean differentBlocks = false;
        for (int tick = 0; tick < 200; tick++) {
            int level = ProcessorScreens.columnLevel(1, 0, tick, true);
            assertEquals(level, ProcessorScreens.columnLevel(1, 0, tick, true));
            differentColumns |= level != ProcessorScreens.columnLevel(1, 1, tick, true);
            differentBlocks |= level != ProcessorScreens.columnLevel(2, 0, tick, true);
        }
        assertTrue(differentColumns);
        assertTrue(differentBlocks);
    }

    @Test
    void theReadoutIsStillAtIdle() {
        var screens = new ProcessorScreens();
        sample(screens, 0, RunClock.STOPPED, 0);
        sample(screens, 20, RunClock.STOPPED, 0);
        assertEquals(0, screens.row(), EPSILON);
        sample(screens, 21, RUN, 0);
        sample(screens, 41, RUN, 0);
        double moving = screens.row();
        assertTrue(moving > 0);
        sample(screens, 42, RunClock.STOPPED, 0);
        assertTrue(screens.row() > moving);
        sample(screens, 100, RunClock.STOPPED, 0);
        assertEquals(0, screens.row(), EPSILON);
    }

    @Test
    void thePictureWaitsForTheMetersToLoadAfterPowerReturns() {
        var screens = new ProcessorScreens();
        int load = ScreenTimes.POWER_UP + ScreenTimes.METER_LOAD;
        for (int tick = 0; tick < load; tick++) {
            screens.step((double) tick / ScreenTimes.TICKS_PER_SECOND, true, true, tick);
            screens.sample(RUN, .5, 16, BlockPos.ZERO, tick, 1);
            assertEquals(0, screens.row(), EPSILON);
            assertEquals(0, screens.lightShare(ProcessorScreens.PROGRESS), EPSILON);
            assertFalse(screens.movingColumns());
            if (tick <= ScreenTimes.POWER_UP) {
                assertEquals(0, screens.fill(ProcessorScreens.WATER), EPSILON);
                assertEquals(0, screens.fill(ProcessorScreens.PROGRESS), EPSILON);
            }
        }
        sample(screens, load, RUN, 16);
        assertTrue(screens.movingColumns());
        assertEquals(.5, screens.fill(ProcessorScreens.WATER), EPSILON);
    }

    @Test
    void anItemInTheSlotHidesThePaintedSkull() {
        assertEquals(
                ProcessorScreens.LeftPicture.ITEM, ProcessorScreens.leftPicture(true, 1, true));
        assertEquals(
                ProcessorScreens.LeftPicture.ITEM, ProcessorScreens.leftPicture(true, 0, true));
        assertEquals(
                ProcessorScreens.LeftPicture.ITEM, ProcessorScreens.leftPicture(false, .5, true));
    }

    @Test
    void anEmptySlotShowsThePaintedSkull() {
        assertEquals(
                ProcessorScreens.LeftPicture.SKULL, ProcessorScreens.leftPicture(true, 1, false));
        assertEquals(
                ProcessorScreens.LeftPicture.SKULL, ProcessorScreens.leftPicture(false, .5, false));
    }

    @Test
    void anEmptyProcessorDrawsTheSkullSeeThrough() {
        // Fully open with an empty slot: without the cover the model's solid skull shows.
        var open = ProcessorScreens.leftPicture(true, 1, false);
        assertTrue(ProcessorScreens.coversModelSkull(open));
        float ghost = ProcessorScreens.skullAlpha(false);
        // Vanilla's entity shader drops a pixel below a tenth.
        assertTrue(ghost > .1f && ghost < .75f);
        assertEquals(0, ProcessorScreens.skullAlpha(true));
    }

    @Test
    void theLeftPaperCoversTheFossilAndClearsTheFrame() throws IOException {
        String path = "/assets/projectnublar/geckolib/models/block/processor.geo.json";
        var file = Objects.requireNonNull(getClass().getResourceAsStream(path));
        Geometry geometry;
        try (var reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
            geometry = Geometry.GSON.fromJson(reader, Geometry.class);
        }
        var model = geometry.bake(Identifier.withDefaultNamespace("processor"));
        var pass = new LitPass(new PoseStack(), model, CardinalLighting.DEFAULT, true);
        var screens = new ProcessorScreens();
        sample(screens, 0, RunClock.STOPPED, 0);
        var tasks = new SubmitNodeStorage();
        screens.submit(pass, tasks, 0);

        var paper = new PaperCorners();
        tasks.drainPhases(phase ->
                phase.sortInto((submit, _) -> {
                    var draw = (CustomFeatureRenderer.Submit) submit;
                    draw.customGeometryRenderer().render(draw.pose(), paper);
                }));
        assertEquals(4, paper.corners.size());

        var body = (CuboidGeoBone) model.getBone("body").orElseThrow();
        var min = new Vector3f(Float.POSITIVE_INFINITY);
        var max = new Vector3f(Float.NEGATIVE_INFINITY);
        for (var corner : north(body.cubes[0]).vertices()) {
            var point = new Vector3f(corner.posX(), corner.posY(), corner.posZ());
            min.min(point);
            max.max(point);
        }
        for (var point : paper.corners) {
            assertTrue(point.x > min.x && point.x < max.x);
            assertTrue(point.y > min.y && point.y < max.y);
            assertTrue(point.z < min.z, "paper behind the frame");
        }

        // Extend each fossil corner away from the centre before the glass tilts.
        var fossil = body.cubes[5];
        var face = north(fossil);
        var centre = new Vector3f();
        for (var corner : face.vertices()) {
            centre.add(corner.posX(), corner.posY(), corner.posZ());
        }
        centre.div(4);
        var turn = new PoseStack();
        fossil.translateToPivotPoint(turn);
        fossil.rotate(turn);
        fossil.translateAwayFromPivotPoint(turn);
        for (var corner : face.vertices()) {
            float dx = Math.copySign(.04f / 16, corner.posX() - centre.x);
            float dy = Math.copySign(.04f / 16, corner.posY() - centre.y);
            var expected = new Vector3f(corner.posX(), corner.posY(), corner.posZ());
            turn.last().pose().transformPosition(expected.add(dx, dy, -.01f / 16));
            assertTrue(
                    paper.corners.stream().anyMatch(point -> point.distance(expected) < 1e-6),
                    expected::toString);
        }
    }

    private static GeoQuad north(GeoCube cube) {
        for (var face : cube.quads()) {
            if (face != null && face.direction() == Direction.NORTH) {
                return face;
            }
        }
        throw new AssertionError("Missing north face on " + cube);
    }

    /** Records the left paper by its texture corners, independently of submission order. */
    private static final class PaperCorners implements VertexConsumer {
        private final List<Vector3f> corners = new ArrayList<>();
        private final Vector3f position = new Vector3f();

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.position.set(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            if ((u * 128 == 84 || u * 128 == 94) && (v * 128 == 8 || v * 128 == 16)) {
                this.corners.add(new Vector3f(this.position));
            }
            return this;
        }

        @Override
        public VertexConsumer setColor(int argb) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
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
    void aDarkScreenShowsNeither() {
        assertEquals(
                ProcessorScreens.LeftPicture.NONE, ProcessorScreens.leftPicture(false, 0, true));
        assertEquals(
                ProcessorScreens.LeftPicture.NONE, ProcessorScreens.leftPicture(false, 0, false));
    }

    private static void sample(ProcessorScreens screens, int tick, RunClock clock, int water) {
        screens.step((double) tick / ScreenTimes.TICKS_PER_SECOND, clock.running(), true, -1);
        screens.sample(clock, clock.fractionAt(tick, 0), water, BlockPos.ZERO, tick, 1);
    }

    private static Set<Integer> sourceColours() throws IOException {
        String path = "/assets/projectnublar/textures/block/processor.png";
        try (var file =
                Objects.requireNonNull(ProcessorScreensTest.class.getResourceAsStream(path))) {
            var texture = ImageIO.read(file);
            var colours = new HashSet<Integer>();
            for (int y = 0; y < texture.getHeight(); y++) {
                for (int x = 0; x < texture.getWidth(); x++) {
                    int pixel = texture.getRGB(x, y);
                    if (pixel >>> 24 == 255) {
                        colours.add(pixel & 0xFFFFFF);
                    }
                }
            }
            return colours;
        }
    }
}
