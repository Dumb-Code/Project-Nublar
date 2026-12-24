package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;

/**
 * How high an animal gets up, or each animal of a herd (A9): a roaming leader takes no way on which
 * one of the others stays behind.
 *
 * <p>The two are apart, because a fence is passed by a jump only, and because no jump leads out of
 * a pen, where each may still step up.
 *
 * @param jumpRise the highest rise that it jumps, in blocks; 0 when it does not jump
 * @param climbRise the highest ground on which it gets by a step or a jump, in blocks
 */
record HerdReach(double jumpRise, double climbRise) {
    /** The reach of nobody: it holds no animal back. */
    static final HerdReach ANY = new HerdReach(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);

    /** Returns the reach of an animal as it is now. */
    static HerdReach of(Dinosaur animal) {
        return of(animal.maxUpStep(), YoungGuard.jumpRise(animal));
    }

    /**
     * Returns the reach of an animal.
     *
     * @param step its step height, in blocks
     * @param jumpRise the highest rise that it jumps, in blocks; 0 for none
     */
    static HerdReach of(double step, double jumpRise) {
        return new HerdReach(jumpRise, Math.max(step, jumpRise));
    }

    /** Returns what this one and the other both reach. */
    HerdReach and(HerdReach other) {
        return new HerdReach(
                Math.min(this.jumpRise, other.jumpRise), Math.min(this.climbRise, other.climbRise));
    }
}
