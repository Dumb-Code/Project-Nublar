package net.dumbcode.projectnublar.entity.dinosaur.ai;

import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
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

    /**
     * An animal that drinks. It knows who wrote its walk. A dinosaur is one; this package cannot
     * name that class without a package cycle.
     */
    public interface Drinker {
        /** Returns who wrote the walk, the look and the poses of this animal last. */
        WriteLedger ledger();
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
     * the walk for water that leads to it, if there is one, and returns null. Any other walk goes
     * on, also one that leads to the same block for another reason.
     *
     * @param <E> the animal
     */
    public static <E extends LivingEntity & Drinker> @Nullable BlockPos keepIfWater(
            E entity, MemoryModuleType<BlockPos> memory) {
        BlockPos spot = BrainUtil.getMemory(entity, memory);
        if (spot == null || isWater(entity.level(), spot)) {
            return spot;
        }

        BrainUtil.clearMemory(entity, memory);
        // The walk to water has this very block as its target, so the two positions are equal.
        WalkTarget walk = BrainUtil.getMemory(entity, MemoryModuleType.WALK_TARGET);
        Owner walker = entity.ledger().ownerOf(Slot.WALK, walk);
        if (walk != null
                && walk.getTarget().currentBlockPosition().equals(spot)
                && walker != null
                && walker.kind() == Kind.NEED_WALK) {
            BrainUtil.clearMemory(entity, MemoryModuleType.WALK_TARGET);
        }
        return null;
    }
}
