package net.dumbcode.projectnublar.client.processor;

import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.client.machine.ScreenLayer;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Axis;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Box;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Meter;
import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.client.sequencer.screens.ReadoutScroll;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;

/** Four meters and three screen pictures of one Processor in view. Render thread only. */
final class ProcessorScreens extends ScreenState {
    static final int PROGRESS = 0;
    static final int WATER = 1;
    private static final int COLUMN_A = 2;
    private static final int COLUMN_B = 3;
    private static final int METERS = 4;
    private static final int DRUM_HEIGHT = 8;
    private static final int COLUMN_HEIGHT = 6;
    private static final int PAINTED_A = 2;
    private static final int PAINTED_B = 3;
    private static final int COLUMN_STEP = 10; // D568 guess, in ticks.
    private static final int TEXTURE_SIZE = 128;
    // Cover the fossil at an angle across the 0.01 pixel gap between the two faces.
    private static final float PAPER_MARGIN = 0.04f;
    private static final float GHOST_ALPHA =
            0.6f; // Guess: at 0.35 nobody saw a skull. The lead asked for "translucent".

    /** North glass depth in model pixels, {@code processor.geo.json} body cube 2, origin[2]. */
    private static final double RIGHT_GLASS_Z = -1.3;

    /** Column depth in model pixels, {@code processor.geo.json} body cubes 3 and 4, origin[2]. */
    private static final double COLUMN_Z = -1.375;

    /** Shared tilt from {@code processor.geo.json} body cubes 2 to 4, rotation[0] in degrees. */
    private static final double RIGHT_TILT = Math.toRadians(10);

    private static final double FRONT = (COLUMN_Z - RIGHT_GLASS_Z) / 16;
    private static final double FRONT_Y = FRONT * Math.sin(RIGHT_TILT);
    private static final double FRONT_Z = FRONT * Math.cos(RIGHT_TILT);

    // The top two rows and the remaining track of the meters in processor.png.
    private static final int TRACK_TOP = 0x42485E;
    private static final int TRACK = 0x383A51;
    static final int LINE = 0x409BCF;

    private static final Box LEFT = new Box(84, 8, 10, 8);
    private static final Box FOSSIL = new Box(83, 76, 10, 8);
    private static final Box RIGHT = new Box(88, 56, 6, 8);
    private static final Box FIRST = new Box(78, 107, 1, COLUMN_HEIGHT);
    private static final Box SECOND = new Box(107, 103, 1, COLUMN_HEIGHT);
    private static final Box CONSOLE = new Box(84, 34, 8, 6);
    private static final Box DRUM = new Box(0, 0, 2, DRUM_HEIGHT);
    private static final Box COLUMN = new Box(0, 0, 1, COLUMN_HEIGHT);
    // Relative to body cube 2, the column planes are inset one row and one pixel at either side.
    private static final Box INSET_A = new Box(1, 1, 1, COLUMN_HEIGHT);
    private static final Box INSET_B = new Box(RIGHT.width() - 2, 1, 1, COLUMN_HEIGHT);
    private static final Meter BAR_A = new Meter(Axis.UP, INSET_A, COLUMN_A, Palette.COLUMN);
    private static final Meter BAR_B = new Meter(Axis.UP, INSET_B, COLUMN_B, Palette.COLUMN);
    private static final ScreenLayer left = new ScreenLayer("body", FOSSIL);
    private static final ScreenLayer right = new ScreenLayer("body", RIGHT);
    private static final ScreenLayer console = new ScreenLayer("body", CONSOLE);
    private static final ScreenLayer first = new ScreenLayer("body", FIRST);
    private static final ScreenLayer second = new ScreenLayer("body", SECOND);
    private static final ScreenLayer progress =
            new ScreenLayer("body", new Box(58, 104, DRUM.width(), DRUM.height()));
    private static final ScreenLayer water =
            new ScreenLayer("body", new Box(45, 106, DRUM.width(), DRUM.height()));

    private final ReadoutScroll readout = new ReadoutScroll();
    private final ItemStackRenderState input = new ItemStackRenderState();
    private int inputVersion;
    private boolean hasInput;
    private LeftPicture picture = LeftPicture.NONE;
    private final Display fossil = new Display(left, LEFT);
    private final Display bars = new Display(right, RIGHT);
    private final Display paper = new Display(console, CONSOLE);
    private final Gauge run =
            new Gauge(progress, new Meter(Axis.UP, DRUM, PROGRESS, Palette.PROGRESS));
    final ScreenLayer.Inks waterInks = new WaterInks();
    private final Gauge tank = new Gauge(water, new Meter(Axis.UP, DRUM, WATER, this.waterInks));
    private final Gauge columnA =
            new Gauge(first, new Meter(Axis.UP, COLUMN, COLUMN_A, Palette.COLUMN));
    private final Gauge columnB =
            new Gauge(second, new Meter(Axis.UP, COLUMN, COLUMN_B, Palette.COLUMN));
    private RunClock previous = RunClock.STOPPED;
    private boolean wasPowered;
    private boolean showLevels;
    private double lastFrame;
    private float pulse = 1;

    ProcessorScreens() {
        super(METERS);
    }

    void sample(
            RunClock clock,
            double fraction,
            int waterLevel,
            BlockPos position,
            long gameTime,
            float light) {
        this.picture = leftPicture(powered(), pictureLight(), this.hasInput);
        completed(PROGRESS, this.previous, clock);
        this.previous = clock;
        progress(PROGRESS, PROGRESS, fraction, clock.running());
        level(WATER, (double) waterLevel / ProcessorBlockEntity.WATER_STEPS);
        boolean moving = movingColumns();
        long block = position.asLong();
        level(COLUMN_A, (double) columnLevel(block, 0, gameTime, moving) / COLUMN_HEIGHT);
        level(COLUMN_B, (double) columnLevel(block, 1, gameTime, moving) / COLUMN_HEIGHT);

        if (powered()) {
            this.pulse = light;
            // Settle to the painted heights before handing the columns back to the glow.
            this.showLevels = moving || this.showLevels && loaded() && !atPaintedHeights();
            if (!this.wasPowered) {
                this.readout.step(Double.MAX_VALUE, false);
                this.lastFrame = frameSeconds();
            }
            this.readout.step(Math.max(0, frameSeconds() - this.lastFrame), moving);
            this.lastFrame = frameSeconds();
        }
        this.wasPowered = powered();
    }

    static int columnLevel(long position, int column, long gameTime, boolean moving) {
        if (!moving) {
            return column == 0 ? PAINTED_A : PAINTED_B;
        }
        long step = gameTime / COLUMN_STEP;
        int seed = Mth.murmurHash3Mixer(Long.hashCode(position)) ^ Long.hashCode(step * 2 + column);
        return Math.floorMod(Mth.murmurHash3Mixer(seed), COLUMN_HEIGHT + 1);
    }

    boolean movingColumns() {
        return active() && loaded();
    }

    private boolean atPaintedHeights() {
        return (float) fill(COLUMN_A) == (float) PAINTED_A / COLUMN_HEIGHT
                && (float) fill(COLUMN_B) == (float) PAINTED_B / COLUMN_HEIGHT;
    }

    double row() {
        return this.readout.row();
    }

    enum LeftPicture {
        NONE,
        SKULL,
        ITEM
    }

    static LeftPicture leftPicture(boolean powered, double pictureLight, boolean hasInput) {
        // The closing line and dot still need a draw until the last light fades.
        if (!powered && pictureLight == 0) {
            return LeftPicture.NONE;
        }
        return hasInput ? LeftPicture.ITEM : LeftPicture.SKULL;
    }

    /** Returns whether plain glass covers the solid skull of the model, also at full size. */
    static boolean coversModelSkull(LeftPicture picture) {
        return picture != LeftPicture.NONE;
    }

    /** Returns the opacity of the painted skull: a ghost until a fossil takes its place. */
    static float skullAlpha(boolean hasFossil) {
        return hasFossil ? 0 : GHOST_ALPHA;
    }

    void sampleInput(ProcessorBlockEntity machine, ItemModelResolver resolver) {
        int version = machine.shownInputVersion();
        if (this.inputVersion != version) {
            var stack = machine.shownInput();
            resolver.updateForTopItem(
                    this.input, stack, ItemDisplayContext.FIXED, machine.getLevel(), null, 0);
            this.hasInput = !stack.isEmpty();
            this.inputVersion = version;
        }
    }

    void submit(RenderPassInfo<?> pass, SubmitNodeCollector tasks, int order) {
        if (this.picture == LeftPicture.NONE) {
            return;
        }
        // Only a dot fades. Keep the Processor's own pulse until the closing line is bright.
        double light = powered() ? this.pulse : 1 + (this.pulse - 1) * height();
        if (height() == 0) {
            light = pictureLight();
        }
        boolean changing = !powered() || height() < 1 || width() < 1;
        if (coversModelSkull(this.picture)) {
            this.fossil.submit(pass, tasks, order, light, LINE);
        }
        if (changing) {
            submitRight(pass, tasks, order, light);
        } else if (this.showLevels) {
            this.columnA.submit(pass, tasks, order, this.pulse, LINE);
            this.columnB.submit(pass, tasks, order, this.pulse, LINE);
        }
        this.paper.submit(pass, tasks, order, light, LINE);
        if (powered() && height() == 1) {
            this.run.submit(pass, tasks, order, this.pulse, LINE);
            this.tank.submit(pass, tasks, order, this.pulse, LINE);
        } else if (!powered() && housingLight() > 0) {
            // Keep the last fill and pulse at their actual size during the lamp fade.
            this.run.submitWhole(pass, tasks, order, this.pulse);
            this.tank.submitWhole(pass, tasks, order, this.pulse);
        }
    }

    // The columns and glass share a pivot and tilt. The opening and closing picture must
    // cover the column fronts as well as the glass behind them.
    private void submitRight(
            RenderPassInfo<?> pass, SubmitNodeCollector tasks, int order, double light) {
        PoseStack poses = pass.poseStack();
        poses.pushPose();
        try {
            poses.translate(0, FRONT_Y, FRONT_Z);
            this.bars.submit(pass, tasks, order, light, LINE);
        } finally {
            poses.popPose();
        }
    }

    enum Palette implements ScreenLayer.Inks {
        PROGRESS(DRUM_HEIGHT, 0x30B029, 0x47C234, 0x65D23F),
        WATER(DRUM_HEIGHT, 0x2B5EAC, 0x3780C5, LINE),
        COLUMN(COLUMN_HEIGHT, 0x30B029, 0x47C234, 0x65D23F);

        private final int height;
        private final int low;
        private final int fill;
        private final int shine;

        Palette(int height, int low, int fill, int shine) {
            this.height = height;
            this.low = low;
            this.fill = fill;
            this.shine = shine;
        }

        @Override
        public int fill(int pixel) {
            return pixel == 0 ? this.low : this.fill;
        }

        @Override
        public int track(int pixel) {
            return pixel >= this.height - 2 ? TRACK_TOP : TRACK;
        }

        @Override
        public int shine() {
            return this.shine;
        }
    }

    /** The painted water meter's light row follows the visible surface, even during a load. */
    private final class WaterInks implements ScreenLayer.Inks {
        @Override
        public int fill(int pixel) {
            double rows = ProcessorScreens.this.fill(WATER) * DRUM_HEIGHT;
            if (pixel >= rows) {
                return 0;
            }
            return pixel + 1 >= rows ? shine() : Palette.WATER.fill(pixel);
        }

        @Override
        public int track(int pixel) {
            return Palette.WATER.track(pixel);
        }

        @Override
        public int shine() {
            return Palette.WATER.shine();
        }
    }

    private static final class Textures {
        private static final RenderType PAINT =
                RenderTypes.entityTranslucentEmissive(ProcessorRenderer.LOOK.texture());
        private static final RenderType STRIP =
                RenderTypes.entityTranslucentEmissive(
                        Constants.modLoc("textures/machine/processor_readout.png"));
    }

    /** Extends the paper past all four fossil edges in the local pixel plane. */
    static void fitLeftPaper(Matrix4f pose) {
        pose.translate(-PAPER_MARGIN, -PAPER_MARGIN, 0)
                .scale(
                        1 + 2 * PAPER_MARGIN / LEFT.width(),
                        1 + 2 * PAPER_MARGIN / LEFT.height(),
                        1);
    }

    private final class Display extends ScreenLayer.Picture {
        private final Box glass;
        private final CustomGeometryRenderer paper = this::paper;
        private final CustomGeometryRenderer detail = this::detail;

        Display(ScreenLayer layer, Box glass) {
            super(layer, ProcessorScreens.this);
            this.glass = glass;
        }

        @Override
        protected void paint(PoseStack poses, SubmitNodeCollector tasks, int order) {
            if (this.glass == LEFT) {
                // Only the paper grows. Keep the original UVs and the size of the skull and item.
                poses.pushPose();
                try {
                    fitLeftPaper(poses.last().pose());
                    tasks.order(order).submitCustomGeometry(poses, Textures.PAINT, this.paper);
                } finally {
                    poses.popPose();
                }
            } else {
                tasks.order(order).submitCustomGeometry(poses, Textures.PAINT, this.paper);
            }
            advanceLayer(poses);
            if (this.glass == LEFT && picture == LeftPicture.ITEM) {
                submitInput(poses, tasks);
                return;
            }
            RenderType type = Textures.PAINT;
            if (this.glass == CONSOLE) {
                type = Textures.STRIP;
            } else if (this.glass == RIGHT && showLevels) {
                type = RenderTypes.textBackground();
            }
            tasks.order(order + 1).submitCustomGeometry(poses, type, this.detail);
        }

        private void submitInput(PoseStack poses, SubmitNodeCollector tasks) {
            poses.pushPose();
            try {
                poses.translate(LEFT.width() / 2f, LEFT.height() / 2f, 0);
                // G8: fill the glass height. Undo generated items' FIXED Y rotation and the
                // downward pixel axis. Flatten only positions so the closing line stays in front.
                int size = LEFT.height();
                poses.last().pose().scale(-size, -size, 0);
                input.submit(
                        poses, tasks, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            } finally {
                poses.popPose();
            }
        }

        private void paper(PoseStack.Pose pose, VertexConsumer buffer) {
            // The console's six rows of paper are already painted in the source texture.
            copy(pose, buffer, this.glass, 0, 0, 1);
        }

        private void detail(PoseStack.Pose pose, VertexConsumer buffer) {
            if (this.glass == CONSOLE) {
                readout(pose, buffer, row(), CONSOLE.height(), ReadoutScroll.ROWS);
            } else if (this.glass == LEFT) {
                copy(pose, buffer, FOSSIL, 0, 0, skullAlpha(hasInput));
            } else if (showLevels) {
                meter(pose, buffer, BAR_A, lastFrame);
                meter(pose, buffer, BAR_B, lastFrame);
            } else {
                copy(pose, buffer, FIRST, INSET_A.u(), INSET_A.v(), 1);
                copy(pose, buffer, SECOND, INSET_B.u(), INSET_B.v(), 1);
            }
        }

        private void copy(
                PoseStack.Pose pose, VertexConsumer buffer, Box box, int x, int y, float opacity) {
            texture(
                    pose,
                    buffer,
                    x,
                    y,
                    box.width(),
                    box.height(),
                    box.u(),
                    box.v(),
                    TEXTURE_SIZE,
                    TEXTURE_SIZE,
                    opacity);
        }
    }

    private final class Gauge extends ScreenLayer.Picture {
        private final Meter scale;
        private final CustomGeometryRenderer draw = this::draw;

        Gauge(ScreenLayer layer, Meter scale) {
            super(layer, ProcessorScreens.this);
            this.scale = scale;
        }

        @Override
        protected int ink(int rgb) {
            return ARGB.scaleRGB(rgb, housingLight());
        }

        @Override
        protected void paint(PoseStack poses, SubmitNodeCollector tasks, int order) {
            tasks.order(order).submitCustomGeometry(poses, RenderTypes.textBackground(), this.draw);
        }

        private void draw(PoseStack.Pose pose, VertexConsumer buffer) {
            meter(pose, buffer, this.scale, lastFrame);
        }
    }
}
