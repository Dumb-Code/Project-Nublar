package net.dumbcode.projectnublar.client.machine;

import net.minecraft.util.Mth;

/** Pitch of a Advanced Generator at the load of its whole power line. */
final class LoopPitch {
    /** Start value for the pitch with no load. */
    private static final float IDLE_PITCH = 0.95F;

    /** Start value for the pitch at full load. */
    private static final float FULL_LOAD_PITCH = 1.05F;

    /** Start value for the largest pitch change in one tick. */
    private static final float MAX_STEP = 0.01F;

    private LoopPitch() {
        throw new AssertionError("No LoopPitch instances");
    }

    static float target(int demandFePerTick, int supplyFePerTick) {
        if (supplyFePerTick <= 0) {
            return IDLE_PITCH;
        }
        float load = Mth.clamp((float) demandFePerTick / supplyFePerTick, 0.0F, 1.0F);
        return Mth.lerp(load, IDLE_PITCH, FULL_LOAD_PITCH);
    }

    static float step(float pitch, float target) {
        float next = Mth.approach(pitch, target, MAX_STEP);
        // A step across 1 can round up past the limit. Move back one float in that case.
        return Math.abs(next - pitch) > MAX_STEP ? Math.nextAfter(next, pitch) : next;
    }
}
