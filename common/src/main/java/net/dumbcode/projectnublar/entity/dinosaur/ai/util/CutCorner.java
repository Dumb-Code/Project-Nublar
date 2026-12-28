package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The last corner that an animal cut, for the Debug Stick (F2.2): a place of its path that the body
 * went past without coming to it. A tester sees by it why an animal is beside its path. A place
 * that the body came to is none, and neither is the landing of a jump.
 *
 * <p>A straight way leaves places of the path out, often long before the body is beside them. Each
 * of them is a corner only when the body is level with it, when the path bends there and when the
 * way passes it outside the reach of an arrival. So a way that ends before its corner cuts none.
 *
 * <p>Cost: a look at two numbers per tick of a walk. While a straight way still has places to pass,
 * one dot product with no new object. Each place that the body passes makes a few small objects.
 */
final class CutCorner {
    /** A corner is shown for so long. In ticks. */
    static final int SHOWN_TICKS = 200;

    private @Nullable BlockPos place;
    private long time;

    /** The first place of the path that the body has not passed yet. */
    private int first;

    /**
     * Notes the corners of a straight way that the body has passed since the last call. Call it in
     * each tick of a walk, before the next place of the path changes.
     *
     * @param path the path; its next place is the end of the straight way
     * @param body where the animal stands
     * @param width the hitbox width, in blocks
     * @param wayFrom where the straight way began; null while the animal walks place by place
     * @param reach a body comes to a place that is less far away than this on each axis, in blocks
     * @param now the game time
     */
    void walkOn(Path path, Vec3 body, float width, @Nullable Vec3 wayFrom, double reach, long now) {
        int next = path.getNextNodeIndex();
        if (wayFrom == null) {
            this.first = next;
            return;
        }
        if (this.first >= next) {
            return;
        }
        double half = halfOf(width);
        Node end = path.getNextNode();
        double wayX = end.x + half - wayFrom.x;
        double wayZ = end.z + half - wayFrom.z;
        while (this.first < next) {
            Node left = path.getNode(this.first);
            double past = (body.x - left.x - half) * wayX + (body.z - left.z - half) * wayZ;
            if (past < 0) {
                return;
            }
            if (bendsAt(path, this.first) && isOutside(path, this.first, wayFrom, half, reach)) {
                this.note(path.getNodePos(this.first), now);
            }
            this.first++;
        }
    }

    /** Whether a straight way passes a place so far beside it that the body does not come to it. */
    private static boolean isOutside(
            Path path, int index, Vec3 wayFrom, double half, double reach) {
        Vec3 aside =
                PathFollow.blocksToLane(
                        wayFrom,
                        middleOf(path.getNextNode(), half),
                        middleOf(path.getNode(index), half));
        return Math.max(Math.abs(aside.x), Math.abs(aside.z)) >= reach;
    }

    /**
     * Notes the next place of the path when the body goes on without having come to it. Call it
     * right before the path advances.
     *
     * @param isThere whether the body came to the place
     */
    void goOn(Path path, boolean isThere, long now) {
        if (!isThere && !(path.getNextNode() instanceof JumpEdge.Landing)) {
            this.note(path.getNextNodePos(), now);
        }
        this.first = path.getNextNodeIndex() + 1;
    }

    private void note(BlockPos corner, long now) {
        this.place = corner;
        this.time = now;
    }

    private static boolean bendsAt(Path path, int index) {
        if (index == 0) {
            return false;
        }
        BlockPos at = path.getNodePos(index);
        BlockPos in = at.subtract(path.getNodePos(index - 1));
        return !in.equals(path.getNodePos(index + 1).subtract(at));
    }

    /** Where the middle of the body stands at a place, as {@link ProbeGrid#placeOnPath}. */
    private static Vec3 middleOf(Node node, double half) {
        return new Vec3(node.x + half, node.y, node.z + half);
    }

    private static double halfOf(float width) {
        return ProbeGrid.nodeCentre(0, width);
    }

    /** Returns the corner; null when there is none, or when it is too old. */
    @Nullable
    BlockPos place(long now) {
        return this.age(now) < 0 ? null : this.place;
    }

    /** Returns the age of the corner in ticks; -1 when there is none, or when it is too old. */
    int age(long now) {
        long ticks = now - this.time;
        return this.place == null || ticks > SHOWN_TICKS ? -1 : (int) ticks;
    }
}
