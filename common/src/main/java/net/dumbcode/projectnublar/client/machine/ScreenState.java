package net.dumbcode.projectnublar.client.machine;

import net.dumbcode.projectnublar.client.sequencer.screens.GlowPulse;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;

/**
 * The pulse and power fade of one machine in view. Subclasses only add machine-specific state.
 * Client render thread only.
 */
public class ScreenState {
    private boolean working;
    private double workEdgeSeconds;
    private double shareAtEdge;
    private double pulseStartSeconds;
    private float glowBrightness = 1;
    private float housingLight;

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
        double fade = flipAge < 0 ? 1 : Easing.STANDARD.apply(flipAge / ScreenTimes.HOUSING_FADE);
        this.housingLight = (float) (powered ? fade : 1 - fade);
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
