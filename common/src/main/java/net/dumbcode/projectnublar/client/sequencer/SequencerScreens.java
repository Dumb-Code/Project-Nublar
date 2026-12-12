package net.dumbcode.projectnublar.client.sequencer;

import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.machine.ScreenLayer;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Axis;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Box;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Meter;
import net.dumbcode.projectnublar.client.sequencer.screens.MeterLook;
import net.dumbcode.projectnublar.client.sequencer.screens.ReadoutScroll;
import net.dumbcode.projectnublar.client.sequencer.screens.RunRing;
import net.dumbcode.projectnublar.client.sequencer.screens.ScreenColours;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;

/** The two pictures of one Sequencer view. All positions are texture pixels in the D518 mock-up. */
final class SequencerScreens {
    // D551, the same per-channel gain as MONITOR_GAIN in sequencer_looks.py.
    private static final double MONITOR_GAIN = 1.3;
    private static final int TEXTURE_SIZE = 128;
    private static final int MONITOR_X = 78;
    private static final int MONITOR_Y = 79;
    private static final int MONITOR_WIDTH = MeterLook.MONITOR_PIXELS;
    private static final int MONITOR_HEIGHT = 8;
    private static final int READOUT_ROWS = 6;
    private static final int BAR = MONITOR_HEIGHT - 1;
    // The first four painted pixels under the bar are green. The rest keep the artist's track.
    private static final int PAINTED_FILL = 4;
    private static final int COMPUTER_X = 33;
    private static final int COMPUTER_Y = 55;
    private static final int COMPUTER_WIDTH = 7;
    private static final int COMPUTER_HEIGHT = 3;
    private static final int MARKS_SIZE = 3;
    private static final int LEFT_COLUMN = 37 - COMPUTER_X;
    private static final int RIGHT_COLUMN = 39 - COMPUTER_X;
    private static final Meter PROGRESS =
            new Meter(
                    Axis.RIGHT,
                    new Box(0, BAR, MONITOR_WIDTH, 1),
                    SequencerScreenState.MONITOR,
                    Palette.BAR_INKS);
    private static final Meter SEQUENCING =
            new Meter(
                    Axis.UP,
                    new Box(LEFT_COLUMN, 0, 1, COMPUTER_HEIGHT),
                    SequencerScreenState.LEFT,
                    Palette.COLUMN_INKS);
    private static final Meter SYNTHESIS =
            new Meter(
                    Axis.UP,
                    new Box(RIGHT_COLUMN, 0, 1, COMPUTER_HEIGHT),
                    SequencerScreenState.RIGHT,
                    Palette.COLUMN_INKS);
    private static final ScreenLayer monitor = monitor();
    private static final ScreenLayer computer = computer();

    private final SequencerScreenState state;
    private final Monitor large;
    private final Computer small;

    SequencerScreens(SequencerScreenState state) {
        this.state = state;
        this.large = new Monitor(state);
        this.small = new Computer(state);
    }

    static ScreenLayer monitor() {
        return new ScreenLayer(
                "monitor_primary", new Box(MONITOR_X, MONITOR_Y, MONITOR_WIDTH, MONITOR_HEIGHT));
    }

    static ScreenLayer computer() {
        return new ScreenLayer(
                "computer", new Box(COMPUTER_X, COMPUTER_Y, COMPUTER_WIDTH, COMPUTER_HEIGHT));
    }

    void submit(RenderPassInfo<?> pass, SubmitNodeCollector tasks, int order) {
        int line = ScreenColours.line(this.state.width());
        this.large.submit(pass, tasks, order, this.state.pictureLight(), line);
        this.small.submit(pass, tasks, order, this.state.pictureLight(), line);
    }

    private static final class Textures {
        private static final RenderType READOUT =
                RenderTypes.entityTranslucentEmissive(
                        Constants.modLoc("textures/machine/sequencer_readout.png"));
        private static final RenderType PAINT =
                RenderTypes.entityTranslucentEmissive(SequencerRenderer.LOOK.texture());
        // The painted part of the track already carries D551's gain in the mask.
        private static final RenderType TRACK =
                RenderTypes.entityTranslucentEmissive(SequencerRenderer.LOOK.glowMask());
    }

    private enum Palette implements ScreenLayer.Inks {
        BAR_INKS(2, 0),
        COLUMN_INKS(1, ScreenColours.TRACK);

        private final int lowPixels;
        private final int track;

        Palette(int lowPixels, int track) {
            this.lowPixels = lowPixels;
            this.track = track;
        }

        @Override
        public int fill(int pixel) {
            return pixel < this.lowPixels ? ScreenColours.LOW : ScreenColours.HIGH;
        }

        @Override
        public int track(int pixel) {
            return this.track;
        }

        @Override
        public int shine() {
            return ScreenColours.SHINE;
        }
    }

    static final class Monitor extends ScreenLayer.Picture {
        private final SequencerScreenState state;
        private final CustomGeometryRenderer paper = this::paper;
        private final CustomGeometryRenderer bar = this::bar;
        private final CustomGeometryRenderer strip = this::strip;
        private final CustomGeometryRenderer track = this::track;

        Monitor(SequencerScreenState state) {
            super(monitor, state);
            this.state = state;
        }

        @Override
        protected int ink(int rgb) {
            return gained(rgb >> 16) << 16 | gained(rgb >> 8) << 8 | gained(rgb);
        }

        // NumPy rounds half-way values to the even integer when baking the glow mask.
        private static int gained(int channel) {
            return Math.min(255, (int) Math.rint((channel & 255) * MONITOR_GAIN));
        }

        @Override
        protected void paint(PoseStack poses, SubmitNodeCollector tasks, int order) {
            tasks.order(order)
                    .submitCustomGeometry(poses, RenderTypes.textBackground(), this.paper);
            // Keep the adjoining fill, gap and track aligned on one plane above the paper.
            advanceLayer(poses);
            tasks.order(order + 1)
                    .submitCustomGeometry(poses, RenderTypes.textBackground(), this.bar);
            tasks.order(order + 1).submitCustomGeometry(poses, Textures.READOUT, this.strip);
            double value = this.state.fill(SequencerScreenState.MONITOR);
            if (MeterLook.monitorTrackCoverage(MONITOR_WIDTH - 2, value) > 0) {
                tasks.order(order + 2).submitCustomGeometry(poses, Textures.TRACK, this.track);
            }
        }

        void paper(PoseStack.Pose pose, VertexConsumer buffer) {
            for (int row = 0; row < MONITOR_HEIGHT; row++) {
                colour(pose, buffer, 0, row, MONITOR_WIDTH, 1, ScreenColours.paper(row));
            }
        }

        void strip(PoseStack.Pose pose, VertexConsumer buffer) {
            readout(pose, buffer, this.state.row(), READOUT_ROWS, ReadoutScroll.ROWS);
        }

        void bar(PoseStack.Pose pose, VertexConsumer buffer) {
            double value = this.state.fill(SequencerScreenState.MONITOR);
            meter(pose, buffer, PROGRESS, this.state.workSeconds());
            for (int i = 0; i < PAINTED_FILL; i++) {
                float width = (float) MeterLook.monitorTrackCoverage(i, value);
                if (width > 0) {
                    colour(pose, buffer, i + 1 - width, BAR, width, 1, ScreenColours.TRACK);
                }
            }
            float stop = (float) MeterLook.monitorStopCoverage(MONITOR_WIDTH - 1, value);
            if (stop > 0) {
                colour(pose, buffer, MONITOR_WIDTH - stop, BAR, stop, 1, ScreenColours.HIGH);
            }
        }

        void track(PoseStack.Pose pose, VertexConsumer buffer) {
            double value = this.state.fill(SequencerScreenState.MONITOR);
            float width = 0;
            for (int i = PAINTED_FILL; i < MONITOR_WIDTH - 1; i++) {
                width += (float) MeterLook.monitorTrackCoverage(i, value);
            }
            float start = MONITOR_WIDTH - 1 - width;
            texture(
                    pose,
                    buffer,
                    start,
                    BAR,
                    width,
                    1,
                    MONITOR_X + start,
                    MONITOR_Y + BAR,
                    TEXTURE_SIZE,
                    TEXTURE_SIZE,
                    1);
        }
    }

    private static final class Computer extends ScreenLayer.Picture {
        private final SequencerScreenState state;
        private final CustomGeometryRenderer paper = this::paper;
        private final CustomGeometryRenderer content = this::content;
        private final CustomGeometryRenderer marks = this::marks;

        Computer(SequencerScreenState state) {
            super(computer, state);
            this.state = state;
        }

        @Override
        protected void paint(PoseStack poses, SubmitNodeCollector tasks, int order) {
            tasks.order(order)
                    .submitCustomGeometry(poses, RenderTypes.textBackground(), this.paper);
            advanceLayer(poses);
            tasks.order(order + 1)
                    .submitCustomGeometry(poses, RenderTypes.textBackground(), this.content);
            if (this.state.ringShare() < 1) {
                advanceLayer(poses);
                tasks.order(order + 2).submitCustomGeometry(poses, Textures.PAINT, this.marks);
            }
        }

        private void paper(PoseStack.Pose pose, VertexConsumer buffer) {
            for (int row = 0; row < COMPUTER_HEIGHT; row++) {
                colour(pose, buffer, 0, row, COMPUTER_WIDTH, 1, ScreenColours.paper(row));
            }
        }

        private void content(PoseStack.Pose pose, VertexConsumer buffer) {
            double seconds = this.state.workSeconds();
            if (this.state.ringShare() > 0) {
                for (int y = 0; y < MARKS_SIZE; y++) {
                    for (int x = 0; x < MARKS_SIZE; x++) {
                        colour(pose, buffer, x, y, 1, 1, RunRing.colour(x, y, seconds));
                    }
                }
            }
            meter(pose, buffer, SEQUENCING, seconds);
            meter(pose, buffer, SYNTHESIS, seconds);
        }

        private void marks(PoseStack.Pose pose, VertexConsumer buffer) {
            texture(
                    pose,
                    buffer,
                    0,
                    0,
                    MARKS_SIZE,
                    MARKS_SIZE,
                    COMPUTER_X,
                    COMPUTER_Y,
                    TEXTURE_SIZE,
                    TEXTURE_SIZE,
                    1 - this.state.ringShare());
        }
    }
}
