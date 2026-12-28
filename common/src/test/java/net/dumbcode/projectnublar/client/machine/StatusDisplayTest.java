package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.IntStream;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.machine.HoverInfoProvider;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.MachineBlockEntity.TaskRow;
import net.dumbcode.projectnublar.machine.MachineMenu;
import net.dumbcode.projectnublar.machine.MachineTask;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Which machines show a status panel, how it fades and scales with distance, how much of each
 * bar is filled, and which rows it has.
 */
class StatusDisplayTest {
    private static final double EPSILON = 1.0E-6;
    private static final int PLACES = 9;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eightBlocksShowsAndNineDoesNot() {
        assertTrue(StatusDisplay.visible(64.0, 8, true, true), "8 blocks away at range 8");
        assertFalse(StatusDisplay.visible(81.0, 8, true, true), "9 blocks away at range 8");
    }

    @Test
    void offShowsNothing() {
        assertFalse(StatusDisplay.visible(0.0, 8, false, true));
        assertFalse(StatusDisplay.visible(64.0, 32, false, true));
    }

    @Test
    void anUnfinishedMachineShowsNoPanel() {
        assertFalse(StatusDisplay.visible(0.0, 8, true, false), "a base alone, close by");
        assertFalse(StatusDisplay.visible(64.0, 32, true, false), "a base alone, in range");
    }

    @Test
    void barPixelsClamp() {
        assertEquals(0, StatusDisplay.barPixels(-0.1F, 40));
        assertEquals(20, StatusDisplay.barPixels(0.5F, 40));
        assertEquals(40, StatusDisplay.barPixels(1.2F, 40));
    }

    @Test
    void thePanelDrawsOneBlockNearerButNeverPastHalfTheWay() {
        assertEquals(0.1, StatusDisplay.nearerShare(10), EPSILON);
        assertEquals(0.5, StatusDisplay.nearerShare(2), EPSILON);
        assertEquals(0.5, StatusDisplay.nearerShare(0.5), EPSILON);
        assertEquals(0.5, StatusDisplay.nearerShare(0), EPSILON);
    }

    @Test
    void thePanelIsOpaqueUpToThreeQuartersOfItsRange() {
        assertEquals(1.0, StatusDisplay.opacity(0.0, 12), EPSILON);
        assertEquals(1.0, StatusDisplay.opacity(9.0, 12), EPSILON);
        assertEquals(1.0, StatusDisplay.opacity(6.0, 8), EPSILON);
    }

    @Test
    void thePanelIsGoneAtItsRange() {
        assertEquals(0.0, StatusDisplay.opacity(12.0, 12), EPSILON);
        assertEquals(0.0, StatusDisplay.opacity(8.0, 8), EPSILON);
        assertEquals(0.0, StatusDisplay.opacity(13.0, 12), EPSILON);
    }

    @Test
    void theOpacityFallsEvenlyInTheLastQuarter() {
        assertEquals(0.75, StatusDisplay.opacity(9.75, 12), EPSILON);
        assertEquals(0.5, StatusDisplay.opacity(10.5, 12), EPSILON);
        assertEquals(0.25, StatusDisplay.opacity(11.25, 12), EPSILON);
        assertEquals(0.5, StatusDisplay.opacity(7.0, 8), EPSILON);
    }

    @Test
    void thePanelTextIsAtLeastSixPixelsFromTwoToTenBlocks() {
        StatusDisplay panel = processor();
        for (int fov : new int[] {70, 90, 110}) {
            double projection = 1 / Math.tan(Math.toRadians(fov / 2.0));
            for (int distance = 2; distance <= 10; distance++) {
                var camera = processorCamera(distance, fov);
                double scale = panel.scale(BlockPos.ZERO, camera, distance);
                double pixels = 5 * scale * 480 * projection / (2 * processorDepth(distance));
                assertEquals(6, pixels, 2.0E-6);
            }
        }
    }

    @Test
    void thePanelHasNoSizeStepOnAWalkFromOneToTwelveBlocks() {
        StatusDisplay panel = processor();
        for (int fov : new int[] {70, 90, 110}) {
            double previous = 0;
            for (int step = 100; step <= 1200; step++) {
                double distance = step / 100.0;
                // Keep the eye level and look at the panel throughout the walk.
                double across = Math.sqrt(distance * distance - .75 * .75);
                var camera = lookingAtPanel(fov, .5, 1.25, .5 - across, 0, 3.5, 1);
                double scale = panel.scale(BlockPos.ZERO, camera, distance);
                double clamped = Math.clamp(distance, 2, 10);
                double run = Math.sqrt(clamped * clamped - .75 * .75);
                double depth = Math.hypot(Math.hypot(run + .5, .5), 2.25);
                assertEquals(.005 * depth * Math.tan(Math.toRadians(fov / 2.0)), scale, EPSILON);
                if (step > 100) {
                    assertTrue(Math.abs(scale - previous) < .0001, "at " + distance);
                }
                previous = scale;
            }
        }
    }

    @Test
    void theIncubatorBoxFollowsThePanelAtTwoTenAndThirtyBlocks() {
        var machine = IncubatorMachine.DEFINITION;
        var panel = new StatusDisplay(new Font(null), machine.taskCount());
        panel.place(machine, Direction.NORTH);
        // Nine rows before the first text update. Include the model, raised lid and arm.
        var body = new AABB(-1.5, -.5, -1, 2, 3, 2);
        panel.buildBounds(BlockPos.ZERO, body);
        var near = incubatorBox(panel, 2, 90, 12);
        assertEquals(2.188664, near.maxX, EPSILON);
        assertEquals(4.645, near.maxY, EPSILON);
        var far = incubatorBox(panel, 10, 90, 12);
        assertEquals(8.025101, far.maxX, EPSILON);
        assertEquals(10.365, far.maxY, EPSILON);
        // Range 32 can still show this panel at 30. The usual range is 12.
        assertSame(far, incubatorBox(panel, 30, 90, 32));
        assertSame(body, incubatorBox(panel, 30, 90, 12));
        assertEquals(5.836437, incubatorBox(panel, 10, 70, 12).maxX, EPSILON);
        assertSame(near, incubatorBox(panel, 2, 90, 12));
    }

    private static AABB incubatorBox(StatusDisplay panel, double distance, int fov, int range) {
        var camera = lookingAtPanel(fov, .5, .5, .5 + distance, 0, 2.5, .5);
        return panel.bounds(BlockPos.ZERO, camera, range, true, true);
    }

    private static StatusDisplay processor() {
        var panel = new StatusDisplay(new Font(null), 1);
        panel.place(ProcessorMachine.DEFINITION, Direction.NORTH);
        return panel;
    }

    private static CameraRenderState processorCamera(double distance, int fov) {
        double across = Math.sqrt(distance * distance - 1.12 * 1.12);
        return lookingAtPanel(fov, .5, 1.62, .5 - across, 0, 3.5, 1);
    }

    private static CameraRenderState lookingAtPanel(int fov, double x, double y, double z,
            double targetX, double targetY, double targetZ) {
        var camera = new CameraRenderState();
        camera.pos = new Vec3(x, y, z);
        camera.viewRotationMatrix.setLookAt(0, 0, 0, (float) (targetX - x),
                (float) (targetY - y), (float) (targetZ - z), 0, 1, 0);
        camera.projectionMatrix.m11((float) (1 / Math.tan(Math.toRadians(fov / 2.0))));
        return camera;
    }

    // The Processor master is the front corner. Look at the bottom of the panel.
    private static double processorDepth(int distance) {
        double across = Math.sqrt(distance * distance - 1.12 * 1.12);
        return Math.hypot(Math.hypot(across + .5, .5), 3.5 - 1.62);
    }

    @Test
    void theSizeFactorStopsAtItsFloor() {
        StatusDisplay panel = processor();
        var near = processorCamera(1.5, 70);
        assertEquals(.010169, panel.scale(BlockPos.ZERO, near, 1.5), EPSILON);
    }

    @Test
    void theWidestPanelFitsTheServersSmokeAllowance() {
        StatusDisplay panel = processor();
        // The server reserves 66 font pixels on each side at 110 degrees.
        double[] halfWidths = {1.368929, 3.150048, 5.003594};
        for (int i = 0; i < halfWidths.length; i++) {
            int distance = 2 + 4 * i;
            var camera = processorCamera(distance, 110);
            double scale = panel.scale(BlockPos.ZERO, camera, distance);
            assertEquals(halfWidths[i], 66 * scale, 2.0E-6);
        }
    }

    // The rows. A bed of nine places stands for the Incubator, which needs a registered block.

    @Test
    void anEmptyIncubatorHasNoRow() {
        Drawn empty = new Bed().draw();
        assertEquals(List.of(), empty.lines);
        assertEquals(Map.of(), empty.bars);
        assertTrue(empty.hasDot, "the power dot");
    }

    @Test
    void threeEggsGiveThreeRowsWithTheirPlaceNumbers() {
        var bed = new Bed();
        bed.put(0, TaskRow.BAR, 0.25F);
        bed.put(2, TaskRow.BAR, 0.5F);
        bed.put(8, TaskRow.BAR, 0);
        Drawn drawn = bed.draw();
        assertEquals(List.of(white("Egg 1 25 %", 4), white("Egg 3 50 %", 19),
                white("Egg 9 0 %", 34)), drawn.lines);
        assertEquals(Map.of(14, 10, 29, 20, 44, 0), drawn.bars);
    }

    @Test
    void aReadyEggShowsAFullBar() {
        var bed = new Bed();
        // The machine clears the progress of an egg that is ready.
        bed.put(2, TaskRow.DONE, 0);
        Drawn drawn = bed.draw();
        assertEquals(List.of(white("Egg 3 100 %", 4)), drawn.lines);
        assertEquals(Map.of(14, 40), drawn.bars);
    }

    @Test
    void aDeadEggShowsItsLineAndNoFill() {
        var bed = new Bed();
        bed.put(2, TaskRow.FAILED, 0);
        Drawn drawn = bed.draw();
        assertEquals(List.of(red("Egg 3 died", 4)), drawn.lines);
        assertEquals(Map.of(14, 0), drawn.bars);
    }

    /** The percent stays 0 when an egg dies at the start, and only the kind of its row changes. */
    @Test
    void anEggThatDiesAtTheStartChangesItsLine() {
        var bed = new Bed();
        bed.put(0, TaskRow.BAR, 0);
        assertEquals(List.of(white("Egg 1 0 %", 4)), bed.draw().lines);
        bed.put(0, TaskRow.FAILED, 0);
        assertEquals(List.of(red("Egg 1 died", 4)), bed.draw().lines);
        bed.put(0, TaskRow.HIDDEN, 0);
        assertEquals(List.of(), bed.draw().lines);
    }

    @Test
    void theIssueLineStandsUnderTheLastShownRow() {
        var bed = new Bed();
        bed.issues = 1 << MachineIssue.NO_POWER.bit();
        assertEquals(List.of(red("No power", 4)), bed.draw().lines);
        bed.put(4, TaskRow.BAR, 0.5F);
        bed.put(6, TaskRow.BAR, 0.5F);
        assertEquals(List.of(white("Egg 5 50 %", 4), white("Egg 7 50 %", 19),
                red("No power", 34)), bed.draw().lines);
    }

    @Test
    void theHeightFollowsTheShownRows() {
        var bed = new Bed();
        int empty = bed.draw().height;
        assertEquals(2 * 4 + MachineSprites.POWER_ICON_SIZE, empty);
        for (int eggs = 1; eggs <= PLACES; eggs++) {
            bed.put(PLACES - eggs, TaskRow.BAR, 0.5F);
            assertEquals(2 * 4 + 15 * eggs, bed.draw().height, eggs + " eggs");
        }
        for (int place = 0; place < PLACES; place++) {
            bed.put(place, TaskRow.HIDDEN, 0);
        }
        assertEquals(empty, bed.draw().height);
    }

    @Test
    void nothingIsMadeWhileNoRowChanges() {
        var bed = new Bed();
        bed.put(0, TaskRow.BAR, 0.5F);
        bed.put(1, TaskRow.DONE, 0);
        bed.put(2, TaskRow.FAILED, 0);
        bed.draw();
        var threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        long made = Long.MAX_VALUE;
        // The JVM makes objects of its own in some rounds, as when it loads a class. What the
        // code makes is there in each round.
        for (int round = 0; round < 5; round++) {
            long before = threads.getCurrentThreadAllocatedBytes();
            for (int call = 0; call < 1000; call++) {
                bed.panel.update(bed, ++bed.gameTime);
            }
            made = Math.min(made, threads.getCurrentThreadAllocatedBytes() - before);
        }
        assertEquals(0, made, "bytes in 1,000 updates");
    }

    private static Line white(String text, int y) {
        return new Line(text, y, 0xFF_FF_FF_FF);
    }

    private static Line red(String text, int y) {
        return new Line(text, y, ARGB.color(0xFF, HoverInfoProvider.FAULT_COLOUR));
    }

    /** One line of text, with its top edge in panel pixels. */
    private record Line(String text, int y, int colour) {}

    /** A machine with nine tasks, "Egg 1" to "Egg 9", whose synced state the test sets. */
    private static final class Bed extends MachineBlockEntity {
        private final TaskRow[] rows = new TaskRow[PLACES];
        private final float[] fractions = new float[PLACES];
        private final StatusDisplay panel;
        private int issues;
        private long gameTime;

        Bed() {
            super(BlockEntityTypes.FURNACE, BlockPos.ZERO, Blocks.FURNACE.defaultBlockState(),
                    IncubatorMachine.DEFINITION);
            Arrays.fill(this.rows, TaskRow.HIDDEN);
            this.panel = new StatusDisplay(new CharFont(), PLACES);
            this.panel.place(IncubatorMachine.DEFINITION, Direction.NORTH);
        }

        void put(int place, TaskRow row, float fraction) {
            this.rows[place] = row;
            this.fractions[place] = fraction;
        }

        /** Takes the state in the next tick and draws the panel from ten blocks away. */
        Drawn draw() {
            Language before = Language.getInstance();
            Language.inject(new PanelTexts());
            try {
                this.panel.update(this, ++this.gameTime);
                var drawn = new Drawn();
                var camera = lookingAtPanel(70, .5, .5, -9.5, 0, 2.5, .5);
                this.panel.submit(new PoseStack(), drawn, camera, BlockPos.ZERO, 5, 32);
                return drawn;
            } finally {
                Language.inject(before);
            }
        }

        @Override
        public TaskRow taskRow(int task) {
            return this.rows[task];
        }

        @Override
        public float progressFraction(int task, long gameTime, float partialTick) {
            return this.fractions[task];
        }

        @Override
        public int issueMask() {
            return this.issues;
        }

        @Override
        protected List<MachineTask> createTasks() {
            return IntStream.rangeClosed(1, PLACES).<MachineTask>mapToObj(Egg::new).toList();
        }

        @Override
        protected MachineMenu createMenu(int containerId, Inventory inventory) {
            throw new UnsupportedOperationException("The bed has no screen");
        }

        @Override
        protected int findIssues() {
            return this.issues;
        }
    }

    private static final class Egg extends MachineTask {
        Egg(int number) {
            super("task.projectnublar.incubator.egg_" + number);
        }

        @Override
        protected int baseRunTimeTicks() {
            return 1;
        }

        @Override
        protected int runTimeTicks() {
            return 1;
        }

        @Override
        protected boolean canRun() {
            return false;
        }

        @Override
        protected void finish() {}
    }

    /** What the panel sends in one frame, in panel pixels from its top left corner. */
    private static final class Drawn extends SubmitNodeStorage {
        private static final RenderType FRAME =
                RenderTypes.text(MachineSprites.STATUS_PANEL_TEXTURE);
        private static final RenderType TRACK =
                RenderTypes.text(MachineSprites.PANEL_BAR_TRACK_TEXTURE);
        private static final RenderType FILL =
                RenderTypes.text(MachineSprites.PANEL_BAR_FILL_TEXTURE);
        private static final RenderType DOT =
                RenderTypes.text(MachineSprites.POWER_OFF_TEXTURE);

        private final List<Line> lines = new ArrayList<>();
        /** The filled pixels of each bar, by its top edge. */
        private final Map<Integer, Integer> bars = new TreeMap<>();
        private int height;
        private boolean hasDot;

        @Override
        public void submitCustomGeometry(PoseStack pose, RenderType type,
                CustomGeometryRenderer renderer) {
            var box = new Corners();
            // Without the panel's place and scale, the corners are in panel pixels.
            renderer.render(new PoseStack().last(), box);
            if (type.equals(FRAME)) {
                this.height = box.bottom;
            } else if (type.equals(TRACK)) {
                box.widths.keySet().forEach(top -> this.bars.put(top, 0));
            } else if (type.equals(FILL)) {
                box.widths.forEach((top, width) -> {
                    assertTrue(this.bars.containsKey(top), "a fill without a bar at " + top);
                    this.bars.put(top, width);
                });
            } else if (type.equals(DOT)) {
                this.hasDot = true;
            }
        }

        @Override
        public SubmitNodeCollection order(int order) {
            return new SubmitNodeCollection() {
                @Override
                public void submitText(PoseStack pose, float x, float y,
                        FormattedCharSequence text, boolean shadow, Font.DisplayMode mode,
                        int light, int colour, int background, int outline) {
                    Drawn.this.lines.add(new Line(string(text), Math.round(y), colour));
                }
            };
        }
    }

    /** Keeps the bottom edge of all quads and the width of the last quad at each top edge. */
    private static final class Corners implements VertexConsumer {
        private final Map<Integer, Integer> widths = new TreeMap<>();
        private int bottom;
        private int corners;
        private float left;
        private float top;

        /** A quad has its corners in the order top left, bottom left, bottom right, top right. */
        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            this.bottom = Math.max(this.bottom, Math.round(y));
            if (this.corners % 4 == 0) {
                this.left = x;
                this.top = y;
            } else if (this.corners % 4 == 3) {
                this.widths.put(Math.round(this.top), Math.round(x - this.left));
            }
            this.corners++;
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int colour) {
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

    /** A font with letters of one width, which needs no font files. */
    private static final class CharFont extends Font {
        CharFont() {
            super(null);
        }

        @Override
        public int width(FormattedCharSequence text) {
            return 6 * string(text).length();
        }
    }

    /** The English texts of the panel. */
    private static final class PanelTexts extends Language {
        @Override
        public String getOrDefault(String key, String defaultValue) {
            String egg = "task.projectnublar.incubator.egg_";
            if (key.startsWith(egg)) {
                return "Egg " + key.substring(egg.length());
            }
            if (key.equals(MachineIssue.NO_POWER.translationKey())) {
                return "No power";
            }
            return switch (key) {
                case StatusDisplay.TASK_KEY -> "%s %s %%";
                case StatusDisplay.TASK_FAILED_KEY -> "%s died";
                default -> defaultValue;
            };
        }

        @Override
        public boolean has(String key) {
            return true;
        }

        @Override
        public boolean isDefaultRightToLeft() {
            return false;
        }

        @Override
        public FormattedCharSequence getVisualOrder(FormattedText text) {
            return FormattedCharSequence.forward(text.getString(), Style.EMPTY);
        }
    }

    private static String string(FormattedCharSequence text) {
        var builder = new StringBuilder();
        text.accept((index, style, codepoint) -> {
            builder.appendCodePoint(codepoint);
            return true;
        });
        return builder.toString();
    }
}
