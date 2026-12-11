package net.dumbcode.projectnublar.client.sequencer;

import net.dumbcode.projectnublar.client.machine.ScreenState;
import net.dumbcode.projectnublar.client.sequencer.screens.GlowPulse;
import net.dumbcode.projectnublar.client.sequencer.screens.ReadoutScroll;
import net.dumbcode.projectnublar.machine.rule.RunClock;

/**
 * The screen motion and screen-controlled door pose of one Sequencer. Client render thread only.
 */
public final class SequencerScreenState extends ScreenState {
    static final int LEFT = 0;
    static final int RIGHT = 1;
    static final int MONITOR = 2;
    private static final int METERS = 3;

    final SequencerScreens pictures = new SequencerScreens(this);
    private final ReadoutScroll readout = new ReadoutScroll();
    private RunClock sequenceClock = RunClock.STOPPED;
    private RunClock synthesisClock = RunClock.STOPPED;
    private int monitorJob = LEFT;
    private boolean wasPowered;
    private boolean moving;
    private double lastFrame;
    private double edge;
    private double ringAtEdge;
    private double ringShare;
    private double started;
    private double workSeconds;

    /** Extracted door angle in degrees, shared by all layers of this frame. */
    float doorAngle;

    SequencerScreenState() {
        super(METERS);
    }

    // A synced reset can arrive between frames, before the renderer ever samples 100%.
    void clocks(RunClock sequence, RunClock synthesis) {
        if (completed(this.sequenceClock, sequence)) {
            finish(LEFT);
        }
        if (completed(this.synthesisClock, synthesis)) {
            finish(RIGHT);
        }
        this.sequenceClock = sequence;
        this.synthesisClock = synthesis;
    }

    private static boolean completed(RunClock before, RunClock after) {
        return before != after
                && before.running()
                && before.runTimeTicks() > 0
                && after.ticksAtEdge() == 0
                && before.ticksAt(after.edgeGameTime()) == before.runTimeTicks();
    }

    private void finish(int job) {
        progress(job, job, 1, false);
        if (this.monitorJob == job) {
            progress(MONITOR, job, 1, false);
        }
    }

    void sample(double left, boolean sequencing, double right, boolean synthesising) {
        progress(LEFT, LEFT, left, sequencing);
        progress(RIGHT, RIGHT, right, synthesising);
        // The hover box takes the first running clock. With neither running, prefer held work
        // in the same order. Keep the last job while its empty meter drains.
        if (sequencing || !synthesising && left > 0) {
            this.monitorJob = LEFT;
        } else if (synthesising || right > 0) {
            this.monitorJob = RIGHT;
        }
        progress(
                MONITOR,
                this.monitorJob,
                this.monitorJob == LEFT ? left : right,
                this.monitorJob == LEFT ? sequencing : synthesising);
        movePicture();
    }

    private void movePicture() {
        if (!powered()) {
            this.wasPowered = false;
            return;
        }
        double now = frameSeconds();
        if (!this.wasPowered) {
            // Complete any interrupted settle before opening on the first six rows.
            this.readout.step(Double.MAX_VALUE, false);
            this.ringAtEdge = 0;
            this.moving = false;
            this.lastFrame = now;
            this.wasPowered = true;
        }
        this.readout.step(Math.max(0, now - this.lastFrame), active());
        this.lastFrame = now;
        this.ringShare = GlowPulse.workShare(this.ringAtEdge, this.moving, now - this.edge);
        if (this.moving != active()) {
            if (active() && this.ringShare == 0) {
                this.started = now;
            }
            this.ringAtEdge = this.ringShare;
            this.edge = now;
            this.moving = active();
        }
        this.workSeconds = now - this.started;
    }

    double row() {
        return this.readout.row();
    }

    double ringShare() {
        return this.ringShare;
    }

    double workSeconds() {
        return this.workSeconds;
    }

    /** Returns the extracted door angle in degrees, zero when the door is shut. */
    public float doorAngle() {
        return this.doorAngle;
    }
}
