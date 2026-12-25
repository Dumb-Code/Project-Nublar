package net.dumbcode.projectnublar.mixin;

import net.dumbcode.projectnublar.entity.dinosaur.LeafShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Lets a dinosaur walk through leaves ({@link LeafShapes#shapeFor}). It adds an override of
 * vanilla's {@code BlockBehaviour.getCollisionShape} to {@code LeavesBlock}, which has none, so no
 * other block pays for the question. A mixin, because the blocks are vanilla's.
 */
@Mixin(LeavesBlock.class)
abstract class LeavesBlockMixin extends Block {
    /** Never runs: the mixin only borrows the methods of {@code Block}. */
    private LeavesBlockMixin(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getCollisionShape(
            BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape own = LeafShapes.shapeFor(state, context);
        return own == null ? super.getCollisionShape(state, level, pos, context) : own;
    }
}
