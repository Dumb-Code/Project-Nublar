package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.client.sequencer.screen.SynthesisLayout.Tank;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisRun;

/** What the player sees for the switch and the one reason that the server sent. */
final class SynthesisTabRules {
    private static final int ANSWER_TICKS = 20;
    private static final int FULL_PERCENT = 100;

    private SynthesisTabRules() {
        throw new AssertionError("No instances");
    }

    enum Chip {
        HIDDEN,
        NEXT,
        FAULT,
        READY,
        RUNNING,
        DONE
    }

    enum Glow {
        NONE,
        WATER,
        SUGAR,
        BONE_MATTER,
        PLANT_MATTER,
        EMBRYO,
        RESULT,
        BEGIN
    }

    enum Begin {
        DIM,
        READY,
        CANCEL
    }

    static Chip chip(boolean running, SynthesisBlock reason) {
        return switch (reason) {
            case WAIT -> Chip.HIDDEN;
            case NONE -> running ? Chip.RUNNING : Chip.READY;
            case OUTPUT_FULL -> running ? Chip.FAULT : Chip.DONE;
            case NO_POWER -> Chip.FAULT;
            case DRIVE, DINOSAUR, DNA, WATER, SUGAR, BONE_MATTER, PLANT_MATTER, EMBRYO -> Chip.NEXT;
        };
    }

    static Glow glow(boolean running, SynthesisBlock reason) {
        return switch (reason) {
            case WAIT, DRIVE, DINOSAUR, DNA, NO_POWER -> Glow.NONE;
            case NONE -> running ? Glow.NONE : Glow.BEGIN;
            case OUTPUT_FULL -> running ? Glow.NONE : Glow.RESULT;
            case WATER -> Glow.WATER;
            case SUGAR -> Glow.SUGAR;
            case BONE_MATTER -> Glow.BONE_MATTER;
            case PLANT_MATTER -> Glow.PLANT_MATTER;
            case EMBRYO -> Glow.EMBRYO;
        };
    }

    static Begin begin(boolean running, SynthesisBlock reason) {
        if (running) {
            return Begin.CANCEL;
        }
        return reason == SynthesisBlock.NONE ? Begin.READY : Begin.DIM;
    }

    /** The chip can say Done while the button still explains why another run cannot start. */
    static SynthesisBlock offReason(boolean running, SynthesisBlock reason) {
        return running ? SynthesisBlock.NONE : reason;
    }

    static boolean canPress(boolean shown, boolean popup, boolean running, SynthesisBlock reason) {
        return shown && !popup && begin(running, reason) != Begin.DIM;
    }

    /** During a run the Edit data describes the next animal. */
    static boolean showsRisk(boolean running) {
        return !running;
    }

    /** The amount falls as the run uses it. Only the server can say the run lacks an input. */
    static boolean isTankLow(
            Tank tank, boolean running, SynthesisBlock reason, int level, int use) {
        if (!running) {
            return SynthesisRun.isLow(level, use);
        }
        return switch (tank) {
            case WATER -> reason == SynthesisBlock.WATER;
            case SUGAR -> reason == SynthesisBlock.SUGAR;
            case BONE_MATTER -> reason == SynthesisBlock.BONE_MATTER;
            case PLANT_MATTER -> reason == SynthesisBlock.PLANT_MATTER;
        };
    }

    static int tickX(int width, int use, int limit) {
        return limit <= 0 ? 0 : (int) Math.round((double) width * use / limit);
    }

    static int lit(int width, double level, int limit) {
        if (level <= 0 || limit <= 0) {
            return 0;
        }
        return Math.clamp(Math.round(width * level / limit), 1, width);
    }

    /** A smaller tank can still hold more than its limit. Only the bar stops at 100%. */
    static int waterPercent(int level, int limit) {
        return limit <= 0 ? 0 : (int) Math.round((double) level * FULL_PERCENT / limit);
    }

    static int progressPercent(int ticks, int total) {
        return total <= 0 ? 0 : Math.clamp((long) ticks * FULL_PERCENT / total, 0, FULL_PERCENT);
    }

    /** Shows a press at once. A short run can finish before the client sees the switch on. */
    static final class Press {
        private boolean starting;
        private int doneAtPress;
        private int ticksLeft;

        void begin(int done) {
            this.starting = true;
            this.doneAtPress = done;
            this.ticksLeft = ANSWER_TICKS;
        }

        void cancel() {
            this.starting = false;
            this.ticksLeft = ANSWER_TICKS;
        }

        void tick() {
            if (this.ticksLeft > 0) {
                this.ticksLeft--;
            }
        }

        boolean running(boolean serverOn, SynthesisBlock reason, int done) {
            if (this.ticksLeft == 0) {
                return serverOn;
            }
            boolean refusedOrDone = reason != SynthesisBlock.NONE || done != this.doneAtPress;
            if (serverOn == this.starting || (this.starting && refusedOrDone)) {
                this.ticksLeft = 0;
                return serverOn;
            }
            return this.starting;
        }
    }

    /** One message per change, even if a hopper has already taken the syringe. */
    static final class Completions {
        private int previous = -1;

        boolean changed(int done) {
            boolean changed = this.previous >= 0 && this.previous != done;
            this.previous = done;
            return changed;
        }

        void leave() {
            this.previous = -1;
        }
    }
}
