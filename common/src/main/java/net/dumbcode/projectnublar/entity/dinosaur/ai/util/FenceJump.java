package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.dumbcode.projectnublar.entity.dinosaur.JumpRules;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

/** The fences of the game as a jump sees them (F2.1, D754). */
enum FenceJump implements JumpEdge.Fences {
    IN_WORLD;

    @Override
    public boolean isFence(BlockGetter level, BlockPos pos) {
        return FenceAwareNodeEvaluator.isFenceLike(level, pos);
    }

    @Override
    public boolean isPowered(BlockGetter level, BlockPos pos) {
        return JumpRules.isPoweredFence(level, pos);
    }
}
