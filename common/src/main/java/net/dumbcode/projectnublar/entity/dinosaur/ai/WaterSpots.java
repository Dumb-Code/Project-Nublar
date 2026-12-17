package net.dumbcode.projectnublar.entity.dinosaur.ai;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/** The one rule for where a dinosaur drinks: the search, the walk and the drink all ask it. */
public final class WaterSpots {
    private WaterSpots() {
        throw new AssertionError("no instances");
    }

    /** Returns whether the block holds water, also as a waterlogged block; lava never counts. */
    public static boolean isWater(BlockState state) {
        return state.getFluidState().is(FluidTags.WATER);
    }

    /** Returns whether {@code pos} holds water now; false in a chunk that is not loaded. */
    public static boolean isWater(Level level, BlockPos pos) {
        return level.isLoaded(pos) && isWater(level.getBlockState(pos));
    }

    /**
     * Returns the spot in {@code memory} if it still holds water. Otherwise forgets the spot, ends
     * the walk that leads to it, if there is one, and returns null. Any other walk goes on.
     */
    public static @Nullable BlockPos keepIfWater(
            LivingEntity entity, MemoryModuleType<BlockPos> memory) {
        BlockPos spot = BrainUtil.getMemory(entity, memory);
        if (spot == null || isWater(entity.level(), spot)) {
            return spot;
        }

        BrainUtil.clearMemory(entity, memory);
        // The walk to water has this very block as its target, so the two positions are equal.
        WalkTarget walk = BrainUtil.getMemory(entity, MemoryModuleType.WALK_TARGET);
        if (walk != null && walk.getTarget().currentBlockPosition().equals(spot)) {
            BrainUtil.clearMemory(entity, MemoryModuleType.WALK_TARGET);
        }
        return null;
    }
}
