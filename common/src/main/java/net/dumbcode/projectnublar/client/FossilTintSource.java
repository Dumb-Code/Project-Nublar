package net.dumbcode.projectnublar.client;

import net.dumbcode.projectnublar.api.fossil.FossilOverlayTint;
import net.dumbcode.projectnublar.block.FossilBlock;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stateless tint source for fossil overlays. Tint strength varies by block position.
 * Instances are safe to call from section-compile worker threads.
 */
public final class FossilTintSource implements BlockTintSource {
    @Override
    public int color(BlockState state) {
        return switch (((FossilBlock) state.getBlock()).base()) {
            case STONE -> 0xFFFFFFFF;
            case SANDSTONE -> 0xFFE5D38C;
            case DEEPSLATE -> 0xFF4F4F56;
        };
    }

    @Override
    public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
        return FossilOverlayTint.tint(color(state), pos.asLong());
    }
}
