package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import org.jetbrains.annotations.Nullable;


/**
 * The points the herd leader actually walked on the current journey, one per {@link #SPACING} block, in a
 * ring buffer (spec "Trail"). It holds the whole column of the herd and {@link #SPARE_BLOCKS} more, and at
 * least {@link #MIN_CAPACITY} points ({@link #holdColumn}, F2.2). Each point keeps its arc length from the
 * journey start, the side room beside it on both sides, measured once with the leader's own box
 * ({@code HerdLeading}), and how the leader came to it ({@link Mark}).
 * Followers project themselves on the trail and steer to points by arc, so they inherit a route the
 * leader's same-size body has walked and their targets move smoothly. Pure.
 */
final class LeaderTrail {

    /** The fewest points that the trail holds. */
    static final int MIN_CAPACITY = 128;
    /** The trail goes on so far behind the last animal of the column, in blocks. */
    static final double SPARE_BLOCKS = 16D;
    /** The leader records a point every this many blocks walked. */
    static final double SPACING = 1.0D;

    /** How the leader came to a point of the trail. */
    enum Mark {
        /** It walked. */
        NONE,
        /** It jumped on its way from the point before ({@link #jumpRiseAt} says how high). */
        JUMP,
        /** It swam. */
        SWIM
    }

    /**
     * A point on the trail: position, the unit travel direction there, its arc length, and the side room
     * toward {@code (-dirZ, dirX)} ({@code roomPos}) and toward {@code (dirZ, -dirX)} ({@code roomNeg}).
     * Room is NaN until measured. A single-point trail has direction (0, 0).
     */
    record TrailPoint(double x, double y, double z, double dirX, double dirZ, double arc, float roomPos, float roomNeg) {
    }

    private double[] xs = new double[MIN_CAPACITY];
    private double[] ys = new double[MIN_CAPACITY];
    private double[] zs = new double[MIN_CAPACITY];
    private double[] arcs = new double[MIN_CAPACITY];
    private float[] roomPos = new float[MIN_CAPACITY];
    private float[] roomNeg = new float[MIN_CAPACITY];
    /** The rise of the jump that led to each point, in blocks; 0 for none. */
    private double[] jumpRises = new double[MIN_CAPACITY];
    /** The rise of the high step that led to each point, in blocks; 0 for none ({@link #markStep}). */
    private double[] stepRises = new double[MIN_CAPACITY];
    private boolean[] swims = new boolean[MIN_CAPACITY];
    private int newest = -1;
    private int size;
    /** What the leader did since the newest point: the next point gets it. */
    private double nextJumpRise;
    private boolean nextSwim;
    /** The last high step, and the arc up to which its edge can lie. */
    private double stepRise;
    private double stepEnd = Double.NEGATIVE_INFINITY;

    int size() {
        return this.size;
    }

    /** Returns how many points the trail can hold. */
    int capacity() {
        return this.xs.length;
    }

    /** Forgets the points. The trail keeps its capacity. */
    void clear() {
        this.newest = -1;
        this.size = 0;
        this.nextJumpRise = 0D;
        this.nextSwim = false;
        this.stepRise = 0D;
        this.stepEnd = Double.NEGATIVE_INFINITY;
    }

    /**
     * Makes room for a column of animals that reaches {@code blocks} behind the leader, so the place of the last
     * one stays on the trail. The trail only grows; its points stay.
     */
    void holdColumn(double blocks) {
        int wanted = (int) Math.ceil(blocks + SPARE_BLOCKS);
        if (wanted <= capacity()) {
            return;
        }
        int first = this.size == 0 ? 0 : at(0);
        this.xs = unrolled(this.xs, first, wanted);
        this.ys = unrolled(this.ys, first, wanted);
        this.zs = unrolled(this.zs, first, wanted);
        this.arcs = unrolled(this.arcs, first, wanted);
        this.jumpRises = unrolled(this.jumpRises, first, wanted);
        this.stepRises = unrolled(this.stepRises, first, wanted);
        this.roomPos = unrolled(this.roomPos, first, wanted);
        this.roomNeg = unrolled(this.roomNeg, first, wanted);
        boolean[] swam = new boolean[wanted];
        System.arraycopy(this.swims, first, swam, 0, this.swims.length - first);
        System.arraycopy(this.swims, 0, swam, this.swims.length - first, first);
        this.swims = swam;
        this.newest = this.size - 1;
    }

    /** A larger ring with the same values: the one at {@code first} comes first. */
    private static double[] unrolled(double[] ring, int first, int capacity) {
        double[] larger = new double[capacity];
        System.arraycopy(ring, first, larger, 0, ring.length - first);
        System.arraycopy(ring, 0, larger, ring.length - first, first);
        return larger;
    }

    private static float[] unrolled(float[] ring, int first, int capacity) {
        float[] larger = new float[capacity];
        System.arraycopy(ring, first, larger, 0, ring.length - first);
        System.arraycopy(ring, 0, larger, ring.length - first, first);
        return larger;
    }

    /** {@link #record(double, double, double, Mark, double)} for a leader that walks. */
    int record(double x, double y, double z) {
        return record(x, y, z, Mark.NONE, 0D);
    }

    /**
     * Appends the position if it is at least {@link #SPACING} from the newest point. Call it in each tick: what the
     * leader does between two points goes to the next point, so a short jump is not lost.
     *
     * @param mark how the leader moves in this tick
     * @param jumpRise how high it jumps, in blocks; read only with {@link Mark#JUMP}
     * @return the buffer index of the new point (for {@link #setRoom} and {@link #before}), good until the next
     *     point, or -1 if nothing was recorded
     */
    int record(double x, double y, double z, Mark mark, double jumpRise) {
        if (mark == Mark.JUMP) {
            this.nextJumpRise = Math.max(this.nextJumpRise, jumpRise);
        }
        this.nextSwim |= mark == Mark.SWIM;
        double arc = 0D;
        boolean isAtStep = false;
        if (this.size > 0) {
            double dx = x - this.xs[this.newest];
            double dz = z - this.zs[this.newest];
            double step = Math.sqrt(dx * dx + dz * dz);
            if (step < SPACING) {
                return -1;
            }
            arc = this.arcs[this.newest] + step;
            isAtStep = this.arcs[this.newest] < this.stepEnd;
        }
        this.newest = (this.newest + 1) % capacity();
        this.xs[this.newest] = x;
        this.ys[this.newest] = y;
        this.zs[this.newest] = z;
        this.arcs[this.newest] = arc;
        this.roomPos[this.newest] = Float.NaN;
        this.roomNeg[this.newest] = Float.NaN;
        this.jumpRises[this.newest] = this.nextJumpRise;
        this.stepRises[this.newest] = isAtStep ? this.stepRise : 0D;
        this.swims[this.newest] = this.nextSwim;
        this.nextJumpRise = 0D;
        this.nextSwim = false;
        if (this.size < capacity()) {
            this.size++;
        }
        return this.newest;
    }

    /**
     * Notes that the leader stepped up higher than each animal can, at a place at or past the newest point. The
     * points from there to behind the edge get the rise.
     *
     * @param rise how high it stepped, in blocks
     * @param edgeBlocks how far ahead of the place the edge can lie, in blocks
     */
    void markStep(double x, double z, double rise, double edgeBlocks) {
        if (this.size == 0) {
            return;
        }
        double arc = headArc() + Math.hypot(x - this.xs[this.newest], z - this.zs[this.newest]);
        // Of two steps close to each other the higher one counts.
        this.stepRise = headArc() < this.stepEnd ? Math.max(this.stepRise, rise) : rise;
        this.stepEnd = arc + edgeBlocks;
    }

    /** Returns the buffer index of the point before the one at the buffer index {@code index}. */
    int before(int index) {
        return Math.floorMod(index - 1, capacity());
    }

    /**
     * Returns how the leader came through the place at {@code arc}: the mark of the first point at or past it. A
     * jump out of the water reads as a jump. {@link Mark#NONE} for an empty trail.
     */
    Mark markAt(double arc) {
        if (this.size == 0) {
            return Mark.NONE;
        }
        int point = at(pointPast(arc));
        if (this.jumpRises[point] > 0D) {
            return Mark.JUMP;
        }
        return this.swims[point] ? Mark.SWIM : Mark.NONE;
    }

    /** Returns the rise of the jump by which the leader came through the place at {@code arc}; 0 for none. */
    double jumpRiseAt(double arc) {
        return this.size == 0 ? 0D : this.jumpRises[at(pointPast(arc))];
    }

    /** Returns the highest rise that the leader jumped between two places of the trail; 0 for none. */
    double highestJump(double fromArc, double toArc) {
        return highest(this.jumpRises, fromArc, toArc);
    }

    /** Returns the highest rise that the leader stepped up between two places of the trail; 0 for no high step. */
    double highestStep(double fromArc, double toArc) {
        return highest(this.stepRises, fromArc, toArc);
    }

    private double highest(double[] rises, double fromArc, double toArc) {
        double highest = 0D;
        if (this.size > 0) {
            int last = pointPast(toArc);
            for (int k = pointPast(fromArc); k <= last; k++) {
                highest = Math.max(highest, rises[at(k)]);
            }
        }
        return highest;
    }

    /** Returns whether the leader swam between two places of the trail. */
    boolean hasSwim(double fromArc, double toArc) {
        if (this.size > 0) {
            int last = pointPast(toArc);
            for (int k = pointPast(fromArc); k <= last; k++) {
                if (this.swims[at(k)]) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Logical index of the first point at or past {@code arc}, clamped to the trail. The trail must not be empty. */
    private int pointPast(double arc) {
        if (this.size == 1 || arc <= tailArc()) {
            return 0;
        }
        int start = segmentAt(arc);
        return this.arcs[at(start)] >= arc ? start : start + 1;
    }

    /** x of the recorded point at logical index {@code k} (0 = oldest, {@link #size} - 1 = newest). Debug visuals. */
    double x(int k) {
        return this.xs[at(k)];
    }

    /** y of the recorded point at logical index {@code k}. */
    double y(int k) {
        return this.ys[at(k)];
    }

    /** z of the recorded point at logical index {@code k}. */
    double z(int k) {
        return this.zs[at(k)];
    }

    /** Arc length of the newest point; NaN if empty. */
    double headArc() {
        return this.size == 0 ? Double.NaN : this.arcs[this.newest];
    }

    /** Arc length of the oldest kept point; NaN if empty. */
    double tailArc() {
        return this.size == 0 ? Double.NaN : this.arcs[at(0)];
    }

    /** The newest point, with the direction of the last segment; {@code null} if empty. */
    @Nullable TrailPoint newest() {
        return this.size == 0 ? null : pointAt(headArc());
    }

    /** The point at {@code arc}, clamped to the trail and interpolated; side room is the tighter of the two ends. */
    @Nullable TrailPoint pointAt(double arc) {
        if (this.size == 0) {
            return null;
        }
        if (this.size == 1) {
            int i = this.newest;
            return new TrailPoint(this.xs[i], this.ys[i], this.zs[i], 0D, 0D, this.arcs[i], this.roomPos[i], this.roomNeg[i]);
        }
        double clamped = Math.max(tailArc(), Math.min(headArc(), arc));
        int segment = segmentAt(clamped);
        int a = at(segment);
        int b = at(segment + 1);
        double length = this.arcs[b] - this.arcs[a];
        double t = (clamped - this.arcs[a]) / length;
        return new TrailPoint(this.xs[a] + (this.xs[b] - this.xs[a]) * t,
                this.ys[a] + (this.ys[b] - this.ys[a]) * t,
                this.zs[a] + (this.zs[b] - this.zs[a]) * t,
                (this.xs[b] - this.xs[a]) / length, (this.zs[b] - this.zs[a]) / length, clamped,
                Math.min(this.roomPos[a], this.roomPos[b]), Math.min(this.roomNeg[a], this.roomNeg[b]));
    }

    /**
     * Arc of the trail point closest to (x, z). With a hint (not NaN), only segments within {@code window}
     * of the hint are searched, so a follower does not jump to a nearby later leg after a U-turn, and a long
     * trail costs no more than a short one; if none is in the window, the whole trail is searched. NaN if empty.
     */
    double project(double x, double z, double hintArc, double window) {
        if (this.size == 0) {
            return Double.NaN;
        }
        if (this.size == 1) {
            return this.arcs[this.newest];
        }
        double arc = Double.isNaN(hintArc) ? Double.NaN : nearest(x, z, hintArc - window, hintArc + window);
        return Double.isNaN(arc) ? nearest(x, z, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY) : arc;
    }

    /**
     * Arc of the place (x, z) as {@link #project} gives it, but a place behind the first point of the trail lies
     * below {@link #tailArc}: as far as it is behind that point, against the direction of the first segment.
     */
    double placeOf(double x, double z, double hintArc, double window) {
        double arc = project(x, z, hintArc, window);
        if (this.size < 2 || arc > tailArc()) {
            return arc;
        }
        int a = at(0);
        int b = at(1);
        double ahead = ((x - this.xs[a]) * (this.xs[b] - this.xs[a]) + (z - this.zs[a]) * (this.zs[b] - this.zs[a]))
                / (this.arcs[b] - this.arcs[a]);
        return arc + Math.min(0D, ahead);
    }

    void setRoom(int index, float roomPos, float roomNeg) {
        this.roomPos[index] = roomPos;
        this.roomNeg[index] = roomNeg;
    }

    /**
     * The tightest side room on one side ({@code positive}: toward {@code (-dirZ, dirX)}) over the trail from
     * {@code fromArc} to {@code toArc}, both clamped to the trail: the points of every segment the range
     * touches. NaN if any of them is unmeasured, or the trail is empty. Followers clamp their lane offset
     * with it, so they move in before a narrowing instead of hitting its edge.
     */
    float minRoom(double fromArc, double toArc, boolean positive) {
        if (this.size == 0) {
            return Float.NaN;
        }
        float[] room = positive ? this.roomPos : this.roomNeg;
        if (this.size == 1) {
            return room[this.newest];
        }
        double from = Math.max(tailArc(), Math.min(headArc(), fromArc));
        double to = Math.max(from, Math.min(headArc(), toArc));
        int last = Math.min(this.size - 1, segmentAt(to) + 1);
        float min = Float.POSITIVE_INFINITY;
        for (int k = segmentAt(from); k <= last; k++) {
            min = Math.min(min, room[at(k)]);
        }
        return min;
    }

    private double nearest(double x, double z, double fromArc, double toArc) {
        double bestArc = Double.NaN;
        double bestDistance = Double.MAX_VALUE;
        int last = segmentAt(toArc);
        for (int k = segmentAt(fromArc); k <= last; k++) {
            int a = at(k);
            int b = at(k + 1);
            if (this.arcs[b] < fromArc || this.arcs[a] > toArc) {
                continue;
            }
            double sx = this.xs[b] - this.xs[a];
            double sz = this.zs[b] - this.zs[a];
            double lengthSqr = sx * sx + sz * sz;
            double t = Math.max(0D, Math.min(1D, ((x - this.xs[a]) * sx + (z - this.zs[a]) * sz) / lengthSqr));
            double px = this.xs[a] + sx * t - x;
            double pz = this.zs[a] + sz * t - z;
            double distance = px * px + pz * pz;
            if (distance < bestDistance) {
                bestDistance = distance;
                bestArc = this.arcs[a] + (this.arcs[b] - this.arcs[a]) * t;
            }
        }
        return bestArc;
    }

    /** Logical index (0 = oldest) of the segment start whose arc is the largest not above {@code arc}. */
    private int segmentAt(double arc) {
        int low = 0;
        int high = this.size - 2;
        while (low < high) {
            int mid = (low + high + 1) >>> 1;
            if (this.arcs[at(mid)] <= arc) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        return low;
    }

    /** Buffer index of logical index {@code k} (0 = oldest). */
    private int at(int k) {
        return Math.floorMod(this.newest - (this.size - 1) + k, capacity());
    }
}
