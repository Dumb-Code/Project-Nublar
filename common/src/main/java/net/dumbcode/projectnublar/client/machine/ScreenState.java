package net.dumbcode.projectnublar.client.machine;

import net.dumbcode.projectnublar.client.sequencer.screens.GlowPulse;
import net.dumbcode.projectnublar.client.sequencer.screens.MeterLook;
import net.dumbcode.projectnublar.client.sequencer.screens.ScreenSqueeze;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;

/**
 * The pulse, power motion and fixed set of meters of one machine in view. Subclasses add the
 * machine's own picture and supply its meter targets after each step. Client render thread only.
 */
public class ScreenState {
    private final Meter[] meters;
    private double frameSeconds;
    private double flipSeconds;
    private boolean powered;
    private boolean active;
    private double width;
    private double height;
    private double pictureLight;
    private double cutBrightness = 1;
    private boolean working;
    private double workEdgeSeconds;
    private double shareAtEdge;
    private double pulseStartSeconds;
    private float glowBrightness = 1;
    private float housingLight;

    /** Creates a view with no meters. */
    public ScreenState() {
        this(0);
    }

    /**
     * Creates a view with one reusable motion state per meter.
     *
     * @param count the fixed number of meters in this machine's view
     * @throws IllegalArgumentException if the count is negative
     */
    public ScreenState(int count) {
        if (count < 0) {
            throw new IllegalArgumentException("Negative meter count " + count);
        }
        this.meters = new Meter[count];
        for (int i = 0; i < count; i++) {
            this.meters[i] = new Meter();
        }
    }

    /**
     * Samples one frame. Work edges ease from the share already visible. The power fade uses only
     * the synced age, including when the first frame falls in the middle of a fade.
     *
     * @param frameSeconds the level's game time including the partial tick, in seconds
     * @param working whether the machine is working
     * @param powered whether the machine has power
     * @param flipAge ticks since the last power flip, including the partial tick, or negative for a
     *     machine with no flip
     */
    public final void step(double frameSeconds, boolean working, boolean powered, double flipAge) {
        this.frameSeconds = frameSeconds;
        this.flipSeconds =
                flipAge < 0 ? Double.POSITIVE_INFINITY : flipAge / ScreenTimes.TICKS_PER_SECOND;
        this.width = ScreenSqueeze.width(powered, this.flipSeconds);
        this.height = ScreenSqueeze.height(powered, this.flipSeconds);
        if (this.powered && !powered) {
            this.cutBrightness = this.glowBrightness;
        }
        if (powered && !this.powered) {
            for (Meter meter : this.meters) {
                meter.reset();
            }
            this.working = false;
            this.shareAtEdge = 0;
        }
        this.powered = powered;
        this.active = working;
        pulse(working && loaded());
        // A closing picture starts at the last pulse and reaches full brightness at the line.
        double brightness =
                powered ? this.glowBrightness : 1 + (this.cutBrightness - 1) * this.height;
        this.pictureLight = brightness * ScreenSqueeze.light(powered, this.flipSeconds);
        double fade = flipAge < 0 ? 1 : Easing.STANDARD.apply(flipAge / ScreenTimes.HOUSING_FADE);
        this.housingLight = (float) (powered ? fade : 1 - fade);
    }

    private void pulse(boolean working) {
        double frameSeconds = this.frameSeconds;
        double share =
                GlowPulse.workShare(
                        this.shareAtEdge, this.working, frameSeconds - this.workEdgeSeconds);
        if (working != this.working) {
            if (working && share == 0) {
                this.pulseStartSeconds = frameSeconds;
            }
            this.workEdgeSeconds = frameSeconds;
            this.shareAtEdge = share;
            this.working = working;
        }
        this.glowBrightness =
                share == 0
                        ? 1
                        : (float)
                                GlowPulse.brightness(frameSeconds - this.pulseStartSeconds, share);
    }

    /** Returns the time sampled by the last step, in seconds. */
    protected final double frameSeconds() {
        return this.frameSeconds;
    }

    /** Returns whether the picture has power, including during power-up. */
    protected final boolean powered() {
        return this.powered;
    }

    /** Returns whether work can move the picture, even while the meters are loading. */
    protected final boolean active() {
        return this.active && this.powered && this.height == 1;
    }

    /** Returns whether work lights may move after the meter load. */
    protected final boolean loaded() {
        return this.powered && ScreenSqueeze.meterShare(this.flipSeconds) == 1;
    }

    /** Returns the width share from a dot to the whole line. */
    public final double width() {
        return this.width;
    }

    /** Returns the height share from a line to the whole picture. */
    public final double height() {
        return this.height;
    }

    /** Returns the brightness of the picture, including the pulse and dot fade. */
    public final double pictureLight() {
        return this.pictureLight;
    }

    /**
     * Starts a completed meter's hold at the synced reset, even if the last frame missed the final
     * tick. A later frame sees only the part of the hold and drain still left.
     *
     * @throws IndexOutOfBoundsException if the meter index is outside this view
     */
    protected final void completed(int index, RunClock before, RunClock after) {
        if (this.powered
                && before != after
                && before.running()
                && before.runTimeTicks() > 0
                && after.ticksAtEdge() == 0
                && before.ticksAt(after.edgeGameTime()) == before.runTimeTicks()) {
            Meter meter = this.meters[index];
            double end = (double) after.edgeGameTime() / ScreenTimes.TICKS_PER_SECOND;
            meter.startChange(Math.min(end, this.frameSeconds), true);
            // The first sample of the next run must not restart the hold at this frame.
            meter.sampled = false;
        }
    }

    /**
     * Samples a job's progress after the frame step. A changed job eases from the visible value. A
     * completed run holds its full meter before it empties or moves to the next job.
     *
     * @throws IndexOutOfBoundsException if the meter index is outside this view
     */
    protected final void progress(int index, int job, double target, boolean running) {
        Meter meter = this.meters[index];
        if (this.powered) {
            if (meter.sampled && (meter.job != job || target < meter.target && meter.target == 1)) {
                meter.startChange(this.frameSeconds, meter.target == 1);
            }
            meter.job = job;
            meter.update(target, running && loaded(), this.frameSeconds);
        }
        display(meter, target);
    }

    /**
     * Eases a level meter to a changed fraction, including a drop from full, without a completion
     * hold or travelling light. Call after the frame step with a fraction from zero to one.
     *
     * @throws IndexOutOfBoundsException if the meter index is outside this view
     */
    protected final void level(int index, double fraction) {
        Meter meter = this.meters[index];
        if (this.powered) {
            if (meter.sampled && meter.target != fraction) {
                meter.startChange(this.frameSeconds, false);
            }
            meter.update(fraction, false, this.frameSeconds);
        }
        display(meter, fraction);
    }

    private void display(Meter meter, double target) {
        // First seen midway through a cut, only the synced target is available.
        meter.fill =
                meter.sampled
                        ? meter.look.displayedFill(this.powered, this.flipSeconds, meter.value)
                        : target;
    }

    /**
     * Returns the visible fraction of a meter, including loading and emptying.
     *
     * @throws IndexOutOfBoundsException if the meter index is outside this view
     */
    public final double fill(int index) {
        return this.meters[index].fill;
    }

    /**
     * Returns the travelling light's share on a meter.
     *
     * @throws IndexOutOfBoundsException if the meter index is outside this view
     */
    public final double lightShare(int index) {
        return this.meters[index].light;
    }

    private static final class Meter {
        private final MeterLook look = new MeterLook();
        private boolean sampled;
        private int job;
        private double target;
        private double value;
        private double fill;
        private double from;
        private double switchTime = Double.NEGATIVE_INFINITY;
        private boolean completed;
        private boolean running;
        private double light;
        private double lightAtEdge;
        private double lightEdge;

        void reset() {
            this.sampled = false;
            this.completed = false;
            this.running = false;
            this.lightAtEdge = 0;
            this.light = 0;
            this.switchTime = Double.NEGATIVE_INFINITY;
        }

        void startChange(double now, boolean completed) {
            this.completed = completed;
            this.from = this.value;
            this.switchTime = now;
        }

        void update(double target, boolean running, double now) {
            this.sampled = true;
            this.target = target;
            double age = now - this.switchTime;
            if (this.completed) {
                this.value = target + (1 - target) * MeterLook.completedFill(age);
            } else {
                this.value = MeterLook.switchJob(this.from, target, age);
            }
            this.light = GlowPulse.workShare(this.lightAtEdge, this.running, now - this.lightEdge);
            if (running != this.running) {
                this.lightAtEdge = this.light;
                this.lightEdge = now;
                this.running = running;
            }
        }
    }

    /** Returns the current work pulse, with full brightness at rest. */
    public final float glowBrightness() {
        return this.glowBrightness;
    }

    /** Returns the powered share of the housing, dye and lamp brightness, from dark to lit. */
    public final float housingLight() {
        return this.housingLight;
    }

    static double flipAgeTicks(long flipGameTime, long gameTime, float partialTick) {
        return flipGameTime < 0
                ? -1
                : Math.max(0, (gameTime - flipGameTime) + (double) partialTick);
    }
}
