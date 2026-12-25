package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.BodySpine;
import net.dumbcode.projectnublar.api.dinosaur.BodySpine.TrunkBox;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Whether an animal has room to turn where it stands: its trunk does not go through a block at any
 * angle of the turn. A Triceratops in a narrow lane has none and backs out. Pure on the blocks that
 * it gets.
 *
 * <p>The trunk is the two square boxes of the species' {@link BodySpine}, at the size of the
 * animal. A square stays in line with the blocks when the body turns, only its middle moves. The
 * movement box does not count, because it never turns. Neck, head and tail do not count: they
 * collide with nothing.
 *
 * <p>Cost: the blocks round both boxes at each angle, about 1,000 reads for the half turn of an
 * adult Triceratops and 2,000 for a Brachiosaurus. {@link TurnGate} asks once and keeps the answer.
 */
final class TurnRoom {
    /** The turn is tested in steps of at most so many degrees. */
    private static final double STEP_DEGREES = 15;

    /**
     * The trunk may lie so deep in a block, in blocks. The boxes are measured to a hundredth, and a
     * path takes an animal with an even width to the edge between two blocks: with no tolerance an
     * adult Triceratops 2 blocks from a wall misses its room by 0.005.
     */
    private static final double TOLERANCE = 0.05;

    private TurnRoom() {
        throw new AssertionError("No TurnRoom instances");
    }

    /**
     * Returns whether the trunk is free of blocks through a turn, the shorter way round. A box of
     * the trunk that is in a block already before the turn does not count, else an animal at a wall
     * could never turn. With both boxes in a block there is no room: a wide animal in a narrow lane
     * touches the walls with both as soon as it looks a little aside.
     *
     * @param level the blocks to read, all in loaded chunks
     * @param filter which blocks the animal passes
     * @param spine the trunk of an adult of the species
     * @param sizeRatio the size of the animal against that adult
     * @param feet the place of the animal
     * @param yawNow the yaw at the start, in degrees
     * @param yawWanted the yaw at the end, in degrees
     */
    static boolean hasRoom(
            BlockGetter level,
            BlockFilter filter,
            BodySpine spine,
            double sizeRatio,
            Vec3 feet,
            float yawNow,
            float yawWanted) {
        boolean isFrontFree = isFree(level, filter, boxAt(spine.front(), sizeRatio, feet, yawNow));
        boolean isRearFree = isFree(level, filter, boxAt(spine.rear(), sizeRatio, feet, yawNow));
        if (!isFrontFree && !isRearFree) {
            return false;
        }
        return (!isFrontFree
                        || isFreeThroughTurn(
                                level, filter, spine.front(), sizeRatio, feet, yawNow, yawWanted))
                && (!isRearFree
                        || isFreeThroughTurn(
                                level, filter, spine.rear(), sizeRatio, feet, yawNow, yawWanted));
    }

    /** Whether a box of the trunk that is free now stays free through the turn. */
    private static boolean isFreeThroughTurn(
            BlockGetter level,
            BlockFilter filter,
            TrunkBox box,
            double sizeRatio,
            Vec3 feet,
            float yawNow,
            float yawWanted) {
        float turn = Mth.wrapDegrees(yawWanted - yawNow);
        int steps = Mth.ceil(Math.abs(turn) / STEP_DEGREES);
        for (int step = 1; step <= steps; step++) {
            double yaw = yawNow + (double) turn * step / steps;
            if (!isFree(level, filter, boxAt(box, sizeRatio, feet, yaw))) {
                return false;
            }
        }
        return true;
    }

    private static AABB boxAt(TrunkBox box, double sizeRatio, Vec3 feet, double yaw) {
        double radians = Math.toRadians(yaw);
        double ahead = box.ahead() * sizeRatio;
        double x = feet.x - Math.sin(radians) * ahead;
        double z = feet.z + Math.cos(radians) * ahead;
        double half = box.side() * sizeRatio / 2;
        return new AABB(
                        x - half,
                        feet.y + box.bottom() * sizeRatio,
                        z - half,
                        x + half,
                        feet.y + box.top() * sizeRatio,
                        z + half)
                .deflate(TOLERANCE);
    }

    private static boolean isFree(BlockGetter level, BlockFilter filter, AABB box) {
        VoxelShape boxShape = Shapes.create(box);
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        // From one row down: a fence there is 1.5 blocks high.
        int lowest = Mth.floor(box.minY) - 1;
        for (int y = lowest; y <= Mth.floor(box.maxY); y++) {
            for (int x = Mth.floor(box.minX); x <= Mth.floor(box.maxX); x++) {
                for (int z = Mth.floor(box.minZ); z <= Mth.floor(box.maxZ); z++) {
                    cell.set(x, y, z);
                    VoxelShape shape =
                            BlockReads.shape(level, cell, level.getBlockState(cell), filter);
                    if (touches(shape, cell, box, boxShape)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    /** Vanilla's test of its block collisions, with its short way for air and for a full block. */
    private static boolean touches(VoxelShape shape, BlockPos cell, AABB box, VoxelShape boxShape) {
        if (shape.isEmpty()) {
            return false;
        }
        if (shape == Shapes.block()) {
            return box.minY < cell.getY() + 1;
        }
        return Shapes.joinIsNotEmpty(shape.move(cell), boxShape, BooleanOp.AND);
    }
}
