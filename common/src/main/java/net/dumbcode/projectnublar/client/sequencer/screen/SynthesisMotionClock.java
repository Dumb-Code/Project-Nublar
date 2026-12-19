package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.Arrays;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import org.jetbrains.annotations.Nullable;

/** The start plays once per run. The page and its frame read this clock on the client thread. */
final class SynthesisMotionClock {
    private static final int ANSWER_TICKS = 20;
    private static final double JOIN_SECONDS = 60;
    private static final double BLEND_SECONDS = 0.4;
    private static final double FLOAT_IN_SECONDS = 1.8;
    private static final double FLOAT_OUT_SECONDS = 0.4;

    enum State {
        REST,
        PENDING,
        RUN
    }

    private State state = State.REST;
    private boolean shown;
    private boolean switchOn;
    private boolean waitForOff;
    private int cancelTicksLeft;
    private int done = -1;
    private int pendingTicks;

    private double lastFrame = Double.NaN;
    private double seconds;
    private boolean reduced;
    private double phase;
    private double ramp;
    private final double[] extraTurns = new double[SynthesisMotion.RING_COUNT];

    private double blendEnd;
    private double part = 1;
    private final double[] fromScale = new double[SynthesisMotion.RING_COUNT];
    private final double[] fromSpeed = new double[SynthesisMotion.RING_COUNT];
    private double fromEmbryo;
    private double fromDim;
    private double fromLogo;
    private double fromCyan;
    private double fromPale;
    private double fromGlow;

    boolean isShown() {
        return this.shown;
    }

    State state() {
        return this.state;
    }

    /** A resize, a pop-up close and a click on the same tab keep the current sample. */
    void enter(boolean on, SynthesisBlock reason, boolean working, int done) {
        if (this.shown) {
            return;
        }
        this.shown = true;
        this.lastFrame = Double.NaN;
        this.done = -1;
        tick(on, reason, working, done);
    }

    void leave() {
        this.shown = false;
        this.state = State.REST;
        this.waitForOff = false;
        this.cancelTicksLeft = 0;
        this.lastFrame = Double.NaN;
        this.seconds = 0;
        this.part = 1;
        this.ramp = 0;
        this.reduced = false;
        Arrays.fill(this.extraTurns, 0);
    }

    void begin() {
        if (this.state != State.REST) {
            return;
        }
        if (this.part < 1) {
            startBlend();
        }
        this.state = State.PENDING;
        this.seconds = this.reduced ? JOIN_SECONDS : 0;
        this.pendingTicks = 0;
    }

    void cancel() {
        this.waitForOff = true;
        this.cancelTicksLeft = ANSWER_TICKS;
        stop();
    }

    /** A finished run can reach the menu before the block sends its switch update. */
    void tick(boolean on, SynthesisBlock reason, boolean working, int done) {
        if (!this.shown) {
            return;
        }
        boolean switchedOn = on && !this.switchOn;
        boolean switchedOff = !on && this.switchOn && !this.waitForOff;
        this.switchOn = on;
        // Cancel and Begin can reach the server in one tick. Accept progress on tick 20
        // before the new Begin times out, even if the switch stayed on.
        this.waitForOff &= on;
        if (this.waitForOff && this.cancelTicksLeft > 0) {
            this.cancelTicksLeft--;
            this.waitForOff = this.cancelTicksLeft > 0;
        }
        boolean progressing = on && !this.waitForOff && reason == SynthesisBlock.NONE && working;

        // WAIT has no count or switch edge. The first answer sets the starting state.
        if (this.done < 0) {
            if (reason != SynthesisBlock.WAIT) {
                this.done = done;
            }
            if (progressing) {
                this.state = State.RUN;
                this.seconds = JOIN_SECONDS;
            }
            return;
        }
        boolean finished = reason != SynthesisBlock.WAIT && done != this.done;
        if (reason != SynthesisBlock.WAIT) {
            this.done = done;
        }
        if (finished || switchedOff) {
            endRun(on);
            return;
        }

        boolean wasPending = this.state == State.PENDING;
        if (switchedOn && !this.waitForOff) {
            begin();
        }
        if (progressing) {
            progress();
        } else if (this.state == State.RUN) {
            stop();
        } else if (wasPending) {
            waitForProgress(reason);
        }
    }

    private void endRun(boolean on) {
        this.waitForOff = on;
        this.cancelTicksLeft = 0;
        stop();
    }

    private void waitForProgress(SynthesisBlock reason) {
        this.pendingTicks++;
        boolean refused = !this.switchOn && reason != SynthesisBlock.NONE;
        if (refused || this.pendingTicks >= ANSWER_TICKS) {
            stop();
        }
    }

    private void progress() {
        if (this.state == State.REST) {
            startBlend();
            this.seconds = JOIN_SECONDS;
        }
        this.state = State.RUN;
    }

    private void stop() {
        if (this.state == State.REST) {
            return;
        }
        if (this.seconds > 0 || this.part < 1) {
            startBlend();
        }
        this.state = State.REST;
        this.seconds = 0;
    }

    /** Keep the last drawn values, including any part of an earlier blend. */
    private void startBlend() {
        if (this.reduced || Double.isNaN(this.lastFrame)) {
            this.part = 1;
            return;
        }
        for (int ring = 0; ring < this.fromScale.length; ring++) {
            this.fromScale[ring] = ringScale(ring);
            this.fromSpeed[ring] = ringSpeed(ring);
        }
        this.fromEmbryo = embryoScale();
        this.fromDim = dim();
        this.fromLogo = logoAlpha();
        this.fromCyan = ringCyan();
        this.fromPale = ringPale();
        this.fromGlow = glow();
        this.blendEnd = this.lastFrame + BLEND_SECONDS;
        this.part = 0;
    }

    /** Returns null when the frame can use the original rings and logo. */
    @Nullable
    SynthesisMotionClock sample(double frameSeconds, boolean reducedMotion) {
        double step = Double.isNaN(this.lastFrame) ? 0 : frameSeconds - this.lastFrame;
        this.lastFrame = frameSeconds;
        this.reduced = reducedMotion;
        if (reducedMotion) {
            this.part = 1;
            this.ramp = 0;
            this.seconds = this.state == State.REST ? 0 : JOIN_SECONDS;
        } else if (step > 0) {
            advance(step);
        }
        if (this.state != State.REST || this.part < 1 || this.ramp > 0) {
            return this;
        }
        for (double turn : this.extraTurns) {
            if (turn != 0) {
                return this;
            }
        }
        return null;
    }

    private void advance(double step) {
        if (this.state != State.REST) {
            this.seconds += step;
        }
        if (this.part < 1) {
            double remaining = this.blendEnd - this.lastFrame;
            this.part = Easing.STANDARD.apply(1 - remaining / BLEND_SECONDS);
        }
        advanceFloat(step);
        if (this.state != State.REST || this.part < 1) {
            for (int ring = 0; ring < this.extraTurns.length; ring++) {
                this.extraTurns[ring] += (ringSpeed(ring) - SynthesisMotion.IDLE_SPEED) * step;
            }
        }
    }

    private void advanceFloat(double step) {
        // A long frame can include both the return from a stop and the end of a new gather.
        double floating =
                this.state == State.RUN
                        ? Math.clamp(this.seconds - SynthesisMotion.OPEN_AT, 0, step)
                        : 0;
        this.ramp = Math.max(0, this.ramp - (step - floating) / FLOAT_OUT_SECONDS);
        this.phase += floating;
        this.ramp = Math.min(1, this.ramp + floating / FLOAT_IN_SECONDS);
    }

    private double blend(double from, double target) {
        return this.part == 1 ? target : from + (target - from) * this.part;
    }

    double seconds() {
        return this.seconds;
    }

    double ringScale(int ring) {
        return blend(this.fromScale[ring], SynthesisMotion.ringScale(ring, this.seconds));
    }

    double ringSpeed(int ring) {
        return this.reduced
                ? 0
                : blend(this.fromSpeed[ring], SynthesisMotion.ringSpeed(ring, this.seconds));
    }

    double extraTurn(int ring) {
        return this.reduced ? 0 : this.extraTurns[ring];
    }

    double embryoScale() {
        return blend(this.fromEmbryo, SynthesisMotion.embryoScale(this.seconds));
    }

    double dim() {
        return this.reduced ? 0 : blend(this.fromDim, SynthesisMotion.dim(this.seconds));
    }

    double logoAlpha() {
        return blend(this.fromLogo, SynthesisMotion.logoAlpha(this.seconds));
    }

    double ringCyan() {
        if (this.reduced) {
            return this.state == State.RUN ? SynthesisMotion.RUN_CYAN : 0;
        }
        return blend(this.fromCyan, SynthesisMotion.ringCyan(this.seconds));
    }

    double ringPale() {
        return this.reduced ? 0 : blend(this.fromPale, SynthesisMotion.ringPale(this.seconds));
    }

    double glow() {
        if (this.reduced) {
            return this.state == State.RUN ? SynthesisMotion.RUN_GLOW : 0;
        }
        return blend(this.fromGlow, SynthesisMotion.glow(this.seconds));
    }

    double lightFront() {
        return this.state == State.REST ? 0 : SynthesisMotion.lightFront(this.seconds);
    }

    double litShare(double progress) {
        return this.state == State.REST
                ? progress
                : SynthesisMotion.litShare(this.seconds, progress);
    }

    double shockAlpha() {
        return SynthesisMotion.shockAlpha(this.seconds);
    }

    double burstAlpha() {
        return SynthesisMotion.burstAlpha(this.seconds);
    }

    double phase() {
        return this.phase;
    }

    double floatX() {
        return this.ramp == 0 ? 0 : SynthesisMotion.floatX(this.phase, this.ramp);
    }

    double floatY() {
        return this.ramp == 0 ? 0 : SynthesisMotion.floatY(this.phase, this.ramp);
    }
}
