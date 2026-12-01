package net.dumbcode.projectnublar.client.machine;

import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

/**
 * The one render box of a machine (D413): the box around everything that its model can draw, so
 * the game draws the machine whenever any part of it is in view. Every machine renderer uses it.
 */
public final class MachineRenderBounds {
    private MachineRenderBounds() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the render box of a machine from its geo model's {@code visible_bounds_width},
     * {@code visible_bounds_height} and {@code visible_bounds_offset}, in blocks. The box is as
     * wide as the width on both horizontal axes and as tall as the height. Its centre is the
     * master cell's bottom centre plus the offset, turned to the facing.
     * <p>
     * The offset is in the geo model's axes: x goes to the counter-clockwise side of the facing
     * (the side where a machine's columns go, because GeckoLib draws model x mirrored), y goes up
     * and z goes to the back. With no x and z offset, the facing does not change the box.
     *
     * @param master              the machine's master cell
     * @param facing              the machine's facing, a horizontal direction
     * @param visibleBoundsWidth  the box's width on x and z, at least 0
     * @param visibleBoundsHeight the box's height, at least 0
     * @param offsetX             the centre's offset to the counter-clockwise side
     * @param offsetY             the centre's offset up from the master cell's bottom
     * @param offsetZ             the centre's offset to the back
     * @return the box in world coordinates
     * @throws IllegalArgumentException if {@code facing} is up or down, or a size is below 0 or
     *                                  not a number
     */
    public static AABB box(BlockPos master, Direction facing, float visibleBoundsWidth,
            float visibleBoundsHeight, float offsetX, float offsetY, float offsetZ) {
        Objects.requireNonNull(master, "master");
        if (facing.getAxis() == Direction.Axis.Y) {
            throw new IllegalArgumentException("facing " + facing + " is not horizontal");
        }
        // Written as "not at least 0" so that NaN fails too.
        if (!(visibleBoundsWidth >= 0.0F && visibleBoundsHeight >= 0.0F)) {
            throw new IllegalArgumentException("visible bounds " + visibleBoundsWidth + " wide and "
                    + visibleBoundsHeight + " high: a size is below 0 or not a number");
        }
        Direction side = facing.getCounterClockWise();
        Direction back = facing.getOpposite();
        double centreX = master.getX() + 0.5
                + side.getStepX() * offsetX + back.getStepX() * offsetZ;
        double centreY = master.getY() + (double) offsetY;
        double centreZ = master.getZ() + 0.5
                + side.getStepZ() * offsetX + back.getStepZ() * offsetZ;
        double halfWidth = visibleBoundsWidth / 2.0;
        double halfHeight = visibleBoundsHeight / 2.0;
        return new AABB(centreX - halfWidth, centreY - halfHeight, centreZ - halfWidth,
                centreX + halfWidth, centreY + halfHeight, centreZ + halfWidth);
    }
}
