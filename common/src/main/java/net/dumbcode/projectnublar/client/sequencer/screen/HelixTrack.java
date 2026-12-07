package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.SharedConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * The DNA helix of the Sequence tab: {@code gui/dna_spiral.png} fills from left to right with the
 * progress of the run, as {@code helix} of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html} draws it (D316). The strands stay fixed.
 *
 * <ul>
 *   <li>While a sample runs, light flows along the lit part toward a read head at the fill edge,
 *       and the three newest slices flash. The light is drawn in 5 px slices of {@code
 *       helix_light}.
 *   <li>When a run ends ({@link #finish}), one sweep of light crosses the full helix. The helix
 *       stays full for the 0.8 s of the sweep, also when the next sample runs already.
 *   <li>The lit part has a soft glow while a sample runs and while the result is in the machine.
 *   <li>The text under the pointer gives the time left and the percent ("9s (13%)").
 * </ul>
 *
 * With reduced motion the fill, the steady glow and the read head show, and no light moves. Client
 * thread only.
 */
final class HelixTrack {
    /** The size of the helix in GUI pixels. */
    static final int WIDTH = 241;

    /** The size of the helix in GUI pixels. */
    static final int HEIGHT = 19;

    private static final Identifier SPIRAL = Constants.modLoc("textures/gui/dna_spiral.png");
    private static final String TIP_KEY = "gui." + Constants.MODID + ".sequencer.helix.";
    private static final int PERCENT = 100;
    private static final int SECONDS_PER_MINUTE = 60;

    /** The percent and every other value moves in about 0.15 s on this spring. */
    private static final ExactSpring.Tuning VALUE = new ExactSpring.Tuning(900, 1);

    private static final int SLICE = 5;
    private static final float FAINTEST = 0.02F;

    /** The flowing light: one bright band in 50 px, which moves on by half of that in a second. */
    private static final float FLOW_ALPHA = 0.45F;

    private static final double FLOW_LENGTH = 50;
    private static final double FLOW_TURNS_PER_SECOND = 0.5;

    /** The flash of the newest rungs: three slices, each a third weaker than the next. */
    private static final float FLASH_ALPHA = 0.6F;

    private static final int FLASH_SLICES = 3;

    /**
     * The sweep at the end of a run: five slices that cross 265 px from 12 px left of the helix.
     */
    private static final double SWEEP_SECONDS = 0.8;

    private static final float SWEEP_ALPHA = 0.75F;
    private static final int SWEEP_TRAVEL = 265;
    private static final int SWEEP_START = -12;
    private static final int SWEEP_REACH = 2;

    /** The read head sprite: its line is 7 px from its left edge, and it starts 7 px higher. */
    private static final int HEAD_WIDTH = 15;

    private static final int HEAD_HEIGHT = 33;
    private static final int HEAD_OFFSET = 7;

    /**
     * The glow is the light strip in cyan, drawn at the 12 places up to 2 px around the helix, each
     * with the weight that a soft shadow has there. The first four places are 1 px away, the next
     * four 1 px both ways, and the last four 2 px.
     */
    private static final int[] GLOW_X = {1, -1, 0, 0, 1, 1, -1, -1, 2, -2, 0, 0};

    private static final int[] GLOW_Y = {0, 0, 1, -1, 1, -1, 1, -1, 0, 0, 2, -2};
    private static final int GLOW_RING = 4;

    /** The blur of the mock-up's shadow: 5 in a run, plus or minus 2 in the pulse; 4 at the end. */
    private static final double RUN_BLUR = 5;

    private static final double RUN_BLUR_PULSE = 2;
    private static final double RUN_PULSE_RATE = 5;
    private static final double DONE_BLUR = 4;

    /** The spread of a shadow in GUI pixels for each unit of blur: the mock-up has 2 px for 1. */
    private static final double SPREAD_PER_BLUR = 0.25;

    private final ExactSpring progress = new ExactSpring(VALUE, 0);

    /**
     * Draws a slice of light on {@link #lightTarget}; a field, so that no frame makes a new one.
     */
    private final LightSink drawLight = this::extractLight;

    /** The graphics of the frame while {@link #extract} draws the light, else null. */
    private @Nullable GuiGraphicsExtractor lightTarget;

    private int x;
    private int y;
    private Run run = Run.NONE;
    private boolean stepped;
    private double nowSeconds;

    /** How far the flowing light is in its period, 0 to 1. */
    private double flow;

    private boolean sweeping;
    private double sweepStart;

    /** The text under the pointer and the values that it shows. */
    private Component tip = Component.empty();

    private int tipSeconds = -1;
    private int tipPercent = -1;

    /**
     * Places the helix. Call it when the screen places its parts, on open and on resize.
     *
     * @param x the left edge in GUI pixels
     * @param y the top edge in GUI pixels
     */
    void place(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Returns the time left in whole seconds, rounded up.
     *
     * @param doneTicks the ticks that the run has done
     * @param totalTicks the ticks of the whole run
     */
    static int secondsLeft(int doneTicks, int totalTicks) {
        int left = Math.max(0, totalTicks - doneTicks);
        return Math.ceilDiv(left, SharedConstants.TICKS_PER_SECOND);
    }

    /**
     * Returns the progress in whole percent, rounded down; 0 for a run with no time.
     *
     * @param doneTicks the ticks that the run has done
     * @param totalTicks the ticks of the whole run
     */
    static int percent(int doneTicks, int totalTicks) {
        if (totalTicks <= 0) {
            return 0;
        }
        return Math.clamp((long) doneTicks * PERCENT / totalTicks, 0, PERCENT);
    }

    /**
     * Starts the sweep of light over the full helix: a run put its DNA on the drive. A sweep that
     * is under way goes on. With reduced motion there is no sweep.
     *
     * @param nowSeconds the frame time in seconds
     */
    void finish(double nowSeconds) {
        if (MotionSettings.reducedMotion() || this.sweeping) {
            return;
        }
        this.sweeping = true;
        this.sweepStart = nowSeconds;
        this.progress.snap(1);
    }

    /**
     * Moves the helix on to this frame. The first frame shows the progress with no motion.
     *
     * @param nowSeconds the frame time in seconds
     * @param shownProgress the progress to show, 0 to 1
     * @param run what the machine does
     */
    void step(double nowSeconds, double shownProgress, Run run) {
        double stepSeconds = Math.max(0, nowSeconds - this.nowSeconds);
        this.nowSeconds = nowSeconds;
        this.run = run;
        if (this.sweeping
                && (MotionSettings.reducedMotion()
                        || nowSeconds - this.sweepStart >= SWEEP_SECONDS)) {
            this.sweeping = false;
        }
        this.progress.set(this.sweeping ? 1 : shownProgress);
        this.progress.step(this.stepped ? stepSeconds : Double.POSITIVE_INFINITY);
        this.stepped = true;
        if (lightFlows()) {
            this.flow = (this.flow + stepSeconds * FLOW_TURNS_PER_SECOND) % 1;
        }
    }

    private boolean isRunning() {
        return this.run == Run.RUNNING && !this.sweeping;
    }

    private boolean lightFlows() {
        return isRunning() && !MotionSettings.reducedMotion();
    }

    /** Returns the width of the lit part at this frame in whole GUI pixels. */
    int litWidth() {
        return Math.clamp((long) Math.floor(WIDTH * this.progress.value()), 0, WIDTH);
    }

    /** Returns true while the read head shows: a sample runs and the fill edge is on the helix. */
    boolean showsReadHead() {
        int lit = litWidth();
        return isRunning() && lit > 0 && lit < WIDTH;
    }

    /** Returns where the line of the read head is: the fill edge, from the left of the helix. */
    int readHeadX() {
        return litWidth();
    }

    /**
     * Passes each slice of light of this frame to a sink, in the order in which they are drawn. No
     * slice is wider than 5 px or leaves the lit part.
     *
     * @param sink what takes the slices
     */
    void forEachLight(LightSink sink) {
        int lit = litWidth();
        if (lightFlows()) {
            for (int left = 0; left < lit; left += SLICE) {
                double turns = (left + SLICE / 2.0) / FLOW_LENGTH - this.flow;
                double wave = Math.max(0, Math.sin(turns * 2 * Math.PI));
                slice(sink, lit, left, FLOW_ALPHA * (float) (wave * wave * wave * wave));
            }
            for (int i = 0; i < FLASH_SLICES; i++) {
                float alpha = FLASH_ALPHA * (FLASH_SLICES - i) / FLASH_SLICES;
                slice(sink, lit, lit - SLICE * (i + 1), alpha);
            }
        }
        if (this.sweeping) {
            double part = (this.nowSeconds - this.sweepStart) / SWEEP_SECONDS;
            int middle = (int) Math.round(Easing.STANDARD.apply(part) * SWEEP_TRAVEL) + SWEEP_START;
            for (int i = -SWEEP_REACH; i <= SWEEP_REACH; i++) {
                float alpha = SWEEP_ALPHA * (1 - Math.abs(i) / (SWEEP_REACH + 1F));
                slice(sink, lit, middle + i * SLICE - SLICE / 2, alpha);
            }
        }
    }

    private static void slice(LightSink sink, int lit, int left, float alpha) {
        int from = Math.max(0, left);
        int to = Math.min(lit, left + SLICE);
        if (to > from && alpha > FAINTEST) {
            sink.slice(from, to - from, alpha);
        }
    }

    /**
     * Draws the glow, the lit part, the light and the read head.
     *
     * @param graphics the graphics of the frame
     * @param artColour white with the alpha of the page's art
     */
    void extract(GuiGraphicsExtractor graphics, int artColour) {
        int lit = litWidth();
        if (lit <= 0) {
            return;
        }
        extractGlow(graphics, lit, artColour);
        graphics.blit(
                RenderPipelines.GUI_TEXTURED,
                SPIRAL,
                this.x,
                this.y,
                0,
                0,
                lit,
                HEIGHT,
                WIDTH,
                HEIGHT,
                artColour);
        this.lightTarget = graphics;
        forEachLight(this.drawLight);
        this.lightTarget = null;
        if (showsReadHead()) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.HELIX_READ_HEAD,
                    this.x + readHeadX() - HEAD_OFFSET,
                    this.y - HEAD_OFFSET,
                    HEAD_WIDTH,
                    HEAD_HEIGHT);
        }
    }

    private void extractLight(int left, int width, float alpha) {
        GuiGraphicsExtractor graphics = Objects.requireNonNull(this.lightTarget, "lightTarget");
        lightStrip(graphics, left, width, this.x, this.y, ARGB.white(alpha));
    }

    /** Draws a part of the white light strip, with the helix's left top corner at a place. */
    private static void lightStrip(
            GuiGraphicsExtractor graphics, int left, int width, int x, int y, int colour) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.HELIX_LIGHT,
                WIDTH,
                HEIGHT,
                left,
                0,
                x + left,
                y,
                width,
                HEIGHT,
                colour);
    }

    private void extractGlow(GuiGraphicsExtractor graphics, int lit, int artColour) {
        double blur;
        if (isRunning()) {
            double pulse =
                    MotionSettings.reducedMotion() ? 0 : Math.sin(this.nowSeconds * RUN_PULSE_RATE);
            blur = RUN_BLUR + RUN_BLUR_PULSE * pulse;
        } else if (this.sweeping || this.run == Run.DONE) {
            blur = DONE_BLUR;
        } else {
            return;
        }
        // The weights of a soft (Gaussian) shadow at 1 px, 1.4 px and 2 px, which sum to 1 with the
        // middle.
        double spread = blur * SPREAD_PER_BLUR;
        double near = Math.exp(-1 / (2 * spread * spread));
        double corner = near * near;
        double far = corner * corner;
        double sum = 1 + GLOW_RING * (near + corner + far);
        for (int i = 0; i < GLOW_X.length; i++) {
            double weight = i < GLOW_RING ? near : i < 2 * GLOW_RING ? corner : far;
            int colour = ARGB.multiplyAlpha(SequencerWidgetLooks.HIGHLIGHT, (float) (weight / sum));
            lightStrip(
                    graphics,
                    0,
                    lit,
                    this.x + GLOW_X[i],
                    this.y + GLOW_Y[i],
                    ARGB.multiply(colour, artColour));
        }
    }

    /**
     * Returns the time left and the percent while the pointer is on the helix and a run has
     * progress, else null. The same object comes back until one of the two numbers changes.
     *
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param doneTicks the ticks that the run has done; 0 for no run
     * @param totalTicks the ticks of the whole run
     */
    @Nullable
    Component tooltip(int mouseX, int mouseY, int doneTicks, int totalTicks) {
        boolean over =
                mouseX >= this.x
                        && mouseX < this.x + WIDTH
                        && mouseY >= this.y
                        && mouseY < this.y + HEIGHT;
        if (!over || doneTicks <= 0 || totalTicks <= 0) {
            return null;
        }
        updateTip(secondsLeft(doneTicks, totalTicks), percent(doneTicks, totalTicks));
        return this.tip;
    }

    private void updateTip(int seconds, int percent) {
        if (seconds == this.tipSeconds && percent == this.tipPercent) {
            return;
        }
        this.tipSeconds = seconds;
        this.tipPercent = percent;
        this.tip =
                seconds < SECONDS_PER_MINUTE
                        ? Component.translatable(TIP_KEY + "seconds", seconds, percent)
                        : Component.translatable(
                                TIP_KEY + "minutes",
                                seconds / SECONDS_PER_MINUTE,
                                seconds % SECONDS_PER_MINUTE,
                                percent);
    }

    /** What the machine does, as far as the helix shows it. */
    enum Run {
        /** Nothing runs: the helix shows its progress with no light and no glow. */
        NONE,
        /** A sample runs and makes progress. */
        RUNNING,
        /** The last run ended, and its leftover item waits in the machine. */
        DONE
    }

    /** Takes the slices of light of one frame. */
    @FunctionalInterface
    interface LightSink {
        /**
         * Takes one slice.
         *
         * @param x the left edge of the slice, from the left of the helix
         * @param width the width of the slice, 1 to 5
         * @param alpha the strength of the light, above 0 and up to 1
         */
        void slice(int x, int width, float alpha);
    }
}
