package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * The land beside the way of one path (F2.2). A block that changes there marks the path: the animal
 * then asks for a new one. In game only the members of a herd whose way leads past a new fence pick
 * another way, and the others walk on.
 *
 * <p>Only the way that is still before the animal counts: from its feet to the next place of the
 * path, and from there from place to place to the last one. The places are grouped by {@value
 * #SEGMENTS_PER_BOX} segments, with a box round each group, so a change far away costs one box test
 * per group, and the distance to a segment is measured only in a box that holds the block. Many
 * changes of one tick are first tested together, by one box round all of them ({@link #mayPass}).
 *
 * <p>Heights are those of the floor: a block at the height of the feet lies at the height of the
 * way. The class reads no block.
 */
final class RouteCorridor {
    /** So many segments of the way share a box. */
    static final int SEGMENTS_PER_BOX = 8;

    /** The numbers of a place: x, y and z. */
    private static final int AXES = 3;

    /** The numbers of a box: its least corner and its greatest one. */
    private static final int BOX_NUMBERS = 2 * AXES;

    private final double[] places;
    private final double[] boxes;
    private final double range;

    /** The least and the greatest corner of a box round the whole way, wider by the range. */
    private final double[] least = new double[AXES];

    private final double[] most = new double[AXES];
    private boolean isMarked;

    /**
     * Makes the corridor of a path.
     *
     * @param places the places of the path in their order, each with its x, y and z; the array is
     *     not copied
     * @param rangeBlocks how far beside the way a changed block still counts, in blocks
     */
    RouteCorridor(double[] places, double rangeBlocks) {
        this.places = places;
        this.range = rangeBlocks;
        int segments = Math.max(places.length / AXES - 1, 0);
        int groups = Math.ceilDiv(segments, SEGMENTS_PER_BOX);
        this.boxes = new double[groups * BOX_NUMBERS];
        for (int group = 0; group < groups; group++) {
            this.fillBox(group, Math.min((group + 1) * SEGMENTS_PER_BOX, segments));
        }
        for (int axis = 0; axis < AXES; axis++) {
            this.least[axis] = this.leastOf(axis, 0, segments) - rangeBlocks;
            this.most[axis] = this.mostOf(axis, 0, segments) + rangeBlocks;
        }
    }

    /** Sets the box round the places of a group, wider by the range on each side. */
    private void fillBox(int group, int lastPlace) {
        int firstPlace = group * SEGMENTS_PER_BOX;
        for (int axis = 0; axis < AXES; axis++) {
            this.boxes[group * BOX_NUMBERS + axis] =
                    this.leastOf(axis, firstPlace, lastPlace) - this.range;
            this.boxes[group * BOX_NUMBERS + AXES + axis] =
                    this.mostOf(axis, firstPlace, lastPlace) + this.range;
        }
    }

    private double leastOf(int axis, int firstPlace, int lastPlace) {
        double least = Double.POSITIVE_INFINITY;
        for (int place = firstPlace; place <= lastPlace; place++) {
            least = Math.min(least, this.places[place * AXES + axis]);
        }
        return least;
    }

    private double mostOf(int axis, int firstPlace, int lastPlace) {
        double most = Double.NEGATIVE_INFINITY;
        for (int place = firstPlace; place <= lastPlace; place++) {
            most = Math.max(most, this.places[place * AXES + axis]);
        }
        return most;
    }

    /**
     * Marks the path when a block that changed lies beside the rest of its way. It looks at nothing
     * when the path is marked already.
     *
     * @param changed the block
     * @param feet where the animal is on its way
     * @param next the number of the place to which it walks
     */
    void noteChange(BlockPos changed, Vec3 feet, int next) {
        if (this.isMarked) {
            return;
        }
        double x = changed.getX() + 0.5;
        double y = changed.getY();
        double z = changed.getZ() + 0.5;
        this.isMarked = this.isNearNextPlace(x, y, z, feet, next) || this.isNearRest(x, y, z, next);
    }

    /**
     * Whether one of the blocks in a box can lie beside the way. It says yes too often and never no
     * for one that does, and it is one test for all of them.
     *
     * @param changed the box of the blocks
     * @param feet where the animal is on its way
     */
    boolean mayPass(BoundingBox changed, Vec3 feet) {
        return this.overlaps(0, feet.x, changed.minX() + 0.5, changed.maxX() + 0.5)
                && this.overlaps(1, feet.y, changed.minY(), changed.maxY())
                && this.overlaps(2, feet.z, changed.minZ() + 0.5, changed.maxZ() + 0.5);
    }

    private boolean overlaps(int axis, double feet, double leastChanged, double mostChanged) {
        return mostChanged >= Math.min(this.least[axis], feet - this.range)
                && leastChanged <= Math.max(this.most[axis], feet + this.range);
    }

    /** Marks the path for a reason of the animal's own. */
    void mark() {
        this.isMarked = true;
    }

    /** Returns whether the path is marked. */
    boolean isMarked() {
        return this.isMarked;
    }

    /** Takes the mark away: the animal has its answer, and it keeps the path. */
    void clearMark() {
        this.isMarked = false;
    }

    private boolean isNearNextPlace(double x, double y, double z, Vec3 feet, int next) {
        int to = next * AXES;
        return this.isInRange(
                x - feet.x,
                y - feet.y,
                z - feet.z,
                this.places[to] - feet.x,
                this.places[to + 1] - feet.y,
                this.places[to + 2] - feet.z);
    }

    /** Whether a point lies beside the way from the next place on. */
    private boolean isNearRest(double x, double y, double z, int next) {
        int segments = this.places.length / AXES - 1;
        for (int group = next / SEGMENTS_PER_BOX; group * SEGMENTS_PER_BOX < segments; group++) {
            if (!this.isInBox(group, x, y, z)) {
                continue;
            }
            int first = Math.max(group * SEGMENTS_PER_BOX, next);
            int end = Math.min((group + 1) * SEGMENTS_PER_BOX, segments);
            for (int segment = first; segment < end; segment++) {
                if (this.isNearSegment(segment, x, y, z)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean isInBox(int group, double x, double y, double z) {
        int box = group * BOX_NUMBERS;
        return x >= this.boxes[box]
                && y >= this.boxes[box + 1]
                && z >= this.boxes[box + 2]
                && x <= this.boxes[box + 3]
                && y <= this.boxes[box + 4]
                && z <= this.boxes[box + 5];
    }

    private boolean isNearSegment(int segment, double x, double y, double z) {
        int from = segment * AXES;
        int to = from + AXES;
        double fromX = this.places[from];
        double fromY = this.places[from + 1];
        double fromZ = this.places[from + 2];
        return this.isInRange(
                x - fromX,
                y - fromY,
                z - fromZ,
                this.places[to] - fromX,
                this.places[to + 1] - fromY,
                this.places[to + 2] - fromZ);
    }

    /**
     * Whether a point is at most the range away from a segment. Both are given from the start of
     * the segment: the point by {@code px, py, pz}, the end by {@code wayX, wayY, wayZ}.
     */
    private boolean isInRange(
            double px, double py, double pz, double wayX, double wayY, double wayZ) {
        double length = wayX * wayX + wayY * wayY + wayZ * wayZ;
        double along = px * wayX + py * wayY + pz * wayZ;
        double share = length == 0 ? 0 : Math.clamp(along / length, 0.0, 1.0);
        double dx = px - share * wayX;
        double dy = py - share * wayY;
        double dz = pz - share * wayZ;
        return dx * dx + dy * dy + dz * dz <= this.range * this.range;
    }
}
