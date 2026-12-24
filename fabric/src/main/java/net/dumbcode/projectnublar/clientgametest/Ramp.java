package net.dumbcode.projectnublar.clientgametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** A ramp of the field that goes up to higher x, by what it is made of. */
enum Ramp {
    /** Half a block up on each block: 1 in 2. */
    SLABS,
    /** One block up on each block. */
    STAIRS,
    /** One block up on every second block. */
    BLOCKS;

    private static final int GROUND = VehicleScene.GROUND_Y;

    /**
     * Builds the ramp of stone with a level part behind it.
     *
     * @param west the first block of the ramp
     * @param height how high it goes, in blocks
     * @param east the last block of the level part; the ground goes on behind it
     * @param north the first block of its width
     * @param south the last block of its width
     */
    void build(VehicleScene scene, int west, int height, int east, int north, int south) {
        BlockState stone = Blocks.STONE.defaultBlockState();
        int steps = length(height);
        for (int step = 0; step < steps; step++) {
            int x = west + step;
            int full =
                    switch (this) {
                        case SLABS -> (step + 1) / 2;
                        case STAIRS -> step;
                        case BLOCKS -> step / 2 + 1;
                    };
            if (full > 0) {
                scene.box(stone, x, GROUND, north, x, GROUND + full - 1, south);
            }
            BlockState top = top(step);
            if (top != null) {
                scene.box(top, x, GROUND + full, north, x, GROUND + full, south);
            }
        }
        if (east >= west + steps) {
            scene.box(stone, west + steps, GROUND, north, east, GROUND + height - 1, south);
        }
    }

    /** Returns the blocks from its foot to its top. */
    int length(int height) {
        return this == STAIRS ? height : 2 * height;
    }

    /** Returns the piece that lies on the full blocks of a step, or null. */
    private @Nullable BlockState top(int step) {
        return switch (this) {
            case SLABS -> step % 2 == 0 ? Blocks.STONE_SLAB.defaultBlockState() : null;
            case STAIRS ->
                    Blocks.STONE_STAIRS
                            .defaultBlockState()
                            .setValue(StairBlock.FACING, Direction.EAST);
            case BLOCKS -> null;
        };
    }

    /** Takes everything away that stands on a part of the field, up to a height in blocks. */
    static void clear(VehicleScene scene, int west, int east, int north, int south, int height) {
        BlockState air = Blocks.AIR.defaultBlockState();
        scene.box(air, west, GROUND, north, east, GROUND + height, south);
    }

    /**
     * Returns the height of the ground under a place, or of the block that the place is in.
     *
     * @param x the place
     * @param y the place; what is more than a block above it is no ground
     * @param z the place
     */
    static double groundUnder(Level level, double x, double y, double z) {
        for (int blockY = Mth.floor(y + 1); blockY >= GROUND - 3; blockY--) {
            BlockPos pos = BlockPos.containing(x, blockY, z);
            double top = Double.NEGATIVE_INFINITY;
            for (AABB box : level.getBlockState(pos).getCollisionShape(level, pos).toAabbs()) {
                if (box.minX <= x - pos.getX()
                        && box.maxX >= x - pos.getX()
                        && box.minZ <= z - pos.getZ()
                        && box.maxZ >= z - pos.getZ()) {
                    top = Math.max(top, blockY + box.maxY);
                }
            }
            if (top > Double.NEGATIVE_INFINITY) {
                return top;
            }
        }
        return Double.NEGATIVE_INFINITY;
    }
}
