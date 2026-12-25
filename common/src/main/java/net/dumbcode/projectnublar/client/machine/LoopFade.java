package net.dumbcode.projectnublar.client.machine;

import net.minecraft.util.Mth;

/** Linear volume changes for one work loop. */
final class LoopFade {
    /** Start value for the time from silence to full volume. */
    private static final int FADE_IN_TICKS = 10;

    /** Start value for the time from full volume to silence. */
    private static final int FADE_OUT_TICKS = 40;

    private LoopFade() {
        throw new AssertionError("No LoopFade instances");
    }

    static float step(float fade, boolean working) {
        float target = working ? 1.0F : 0.0F;
        float step = 1.0F / (working ? FADE_IN_TICKS : FADE_OUT_TICKS);
        float next = Mth.approach(fade, target, step);
        // Float rounding can leave a small positive volume on the last tick.
        return Mth.equal(next, target) ? target : next;
    }
}
