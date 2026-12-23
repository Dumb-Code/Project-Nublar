package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.SpeciesCoreConfig;

/**
 * How far and how long an animal walks backward in one go (F2.1, D753), from the {@code
 * movement.reverse} keys of the server config.
 *
 * @param maxBlocks the longest way in blocks; 0 turns the walk backward off
 * @param maxTicks the longest time in ticks
 * @param clearBlocks the free space in blocks that the animal makes in front of it
 */
public record ReverseLimits(double maxBlocks, int maxTicks, double clearBlocks) {
    /** Returns the limits as the config has them now. */
    public static ReverseLimits current() {
        SpeciesCoreConfig config = NublarConfig.species();
        return new ReverseLimits(
                config.reverseMaxBlocks(),
                config.reverseMaxTicks(),
                config.reverseDepartureClearBlocks());
    }

    /** Whether an animal may walk backward at all. */
    public boolean areOn() {
        return this.maxBlocks > 0;
    }
}
