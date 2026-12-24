package net.dumbcode.projectnublar.entity.dinosaur;

import net.dumbcode.projectnublar.block.FencePower;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

/**
 * What the two-block jump (F2.1, D754) reads from the species, the config and the electric fence.
 * The path search asks here, so that its package needs none of theirs.
 */
public final class JumpRules {
    private JumpRules() {
        throw new AssertionError("No JumpRules instances");
    }

    /**
     * Whether an animal can jump now: its species does, and it does not ride. Its size can still be
     * too small for a jump.
     *
     * @param animal the animal
     */
    public static boolean canJump(Dinosaur animal) {
        return !animal.isPassenger() && animal.getSpeciesData().movement().twoBlockJump();
    }

    /** Returns the shortest time from the start of a jump to the next one, in ticks. */
    public static int gapTicks() {
        return NublarConfig.species().jumpGapTicks();
    }

    /**
     * Whether a block is a post or a wire of an electric fence with power.
     *
     * @param level the blocks
     * @param pos the place of the block
     */
    public static boolean isPoweredFence(BlockGetter level, BlockPos pos) {
        return FencePower.isPowered(level, pos);
    }
}
