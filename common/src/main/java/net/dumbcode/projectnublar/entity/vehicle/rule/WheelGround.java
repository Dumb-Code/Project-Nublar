package net.dumbcode.projectnublar.entity.vehicle.rule;

import java.util.Arrays;

/**
 * The ground that each wheel of a car stands on, made smooth: the world is a set of block columns,
 * and a car that stood on their bare tops would jerk at every slab, stair and kerb.
 *
 * <ul>
 *   <li>Between columns that differ by at most one step, a block high, the ground is an even slope
 *       from middle to middle. So a ramp of slabs is a plane.
 *   <li>A higher step down is a drop. The body does not follow a wheel over it: the wheel hangs.
 *       Over a drop ahead the car stays level. Over a drop beside it the car leans by at most one
 *       block, however deep the drop is.
 *   <li>With every wheel beyond a drop, while the body still lies on the edge, no wheel has ground.
 *       {@link GroundPose} then keeps the last pose, and the car falls from there.
 * </ul>
 *
 * <p>One object per vehicle and side; {@link #read} fills it anew. It reads each block column at
 * most once per call. Not thread-safe.
 */
public final class WheelGround implements GroundPose.Heights {
    /** A step from one column to the next that is higher than this is a drop, in blocks. */
    private static final double STEP = 1.05;

    /**
     * A part of the ground holds the car when its highest column is at most this far below the
     * car's place, in blocks. The car lies on the highest thing under its outline, and that can be
     * one stair further than the nose reaches along the wheels.
     */
    private static final double HOLDS = 1.3;

    /** The most that the ground beside a drop counts as lower, in blocks. */
    private static final double LEAN = 1.0;

    /** Two heights this close are the same one, in blocks. */
    private static final double TOUCH = 0.05;

    /** A way of less than this through a column is only its corner, in blocks. */
    private static final double CORNER = 0.1;

    /** A wheel this close to the top of its column stands on it: smooth ground is not flat. */
    private static final double STANDS = 0.3;

    /** The steepest smooth ground: a wheel rises or sinks by this much per block of way. */
    private static final double STEEPEST = 1.5;

    /** A wheel rises or sinks by this much more in one read, in blocks. */
    private static final double SETTLE = 0.1;

    /**
     * A wheel that has lost the edge that held it comes down by this much per read, in blocks. It
     * is about the speed of a fall of one block.
     */
    private static final double COMES_DOWN = 0.25;

    /** A car that is farther from its last place than this, in blocks, was not driven there. */
    private static final double SAME_DRIVE = 3.0;

    /** A car that rolls goes up or down by no more than this from one read to the next. */
    private static final double DEEPEST = 4.1;

    /** Two ways to an edge that differ by less than this are the same, in blocks. */
    private static final double ROUNDING = 1.0E-6;

    /** Columns are kept for this many blocks around the car; the truck reaches 10.3 blocks. */
    private static final int REACH = 13;

    private static final int GRID = 2 * REACH + 1;

    /** Marks a column that was not read yet. */
    private static final double UNREAD = Double.POSITIVE_INFINITY;

    private static final int LEFT = 0;
    private static final int RIGHT = 1;

    private final double nose;
    private final double halfTrack;
    private final double track;

    /** The axles from the front to the rear, in blocks ahead of the car's place. */
    private final double[] axles;

    private final Line[] lines;
    private final Line across;

    /** The height under each wheel, above the car's place: per side, then per axle. */
    private final double[][] heights;

    /** The height under each wheel in the last read that had one, in the world. NaN = none. */
    private final double[][] lastHeights;

    /** Whether each wheel hung beyond a drop in the last read. */
    private final boolean[][] hung;

    /** Whether each wheel is on its way down from an edge that it has lost. */
    private final boolean[][] comesDown;

    /** How far a wheel can rise or sink on smooth ground in this read, in blocks. */
    private double reach;

    /** Whether the car is lower than in the last read. */
    private boolean sinks;

    private double lastX = Double.NaN;
    private double lastY;
    private double lastZ;
    private float lastYaw;

    private final double[] columnTops = new double[GRID * GRID];
    private int gridX;
    private int gridZ;
    private int reads;

    private Columns columns = (x, z) -> Double.NaN;
    private double placeX;
    private double placeY;
    private double placeZ;
    private double sin;
    private double cos;

    /** Whether both wheels of the first and of the last axle are beyond a drop. */
    private boolean frontHangs;

    private boolean rearHangs;

    /** Whether the edge that the first hanging axle has lost runs along the car. */
    private boolean overASide;

    /**
     * Creates the reader for one kind of car.
     *
     * @param nose the nose, in blocks ahead of the car's place
     * @param tail the tail, in blocks ahead of the car's place; below 0
     * @param wheelForward the wheels ahead of the car's place: the left side from the front to the
     *     rear, then the right side
     * @param wheelLeft the wheels to the left of it; the same order
     */
    public WheelGround(double nose, double tail, double[] wheelForward, double[] wheelLeft) {
        this.nose = nose;
        halfTrack = wheelLeft[0];
        axles = Arrays.copyOf(wheelForward, wheelForward.length / 2);
        heights = new double[2][axles.length];
        lastHeights = new double[2][axles.length];
        hung = new boolean[2][axles.length];
        comesDown = new boolean[2][axles.length];
        lines = new Line[] {new Line(nose - tail), new Line(nose - tail)};
        track = 2.0 * halfTrack;
        across = new Line(track);
    }

    /** The world as block columns. */
    @FunctionalInterface
    public interface Columns {
        /**
         * Returns the height of the ground in a column.
         *
         * @param x the block column
         * @param z the block column
         * @return the mean height of the top faces in the world, or NaN where there is no ground
         *     that a wheel could reach. A wall gives any height more than a step above the car.
         */
        double top(int x, int z);
    }

    /** The columns under a straight way over the ground, from its start to its end. */
    private static final class Line {
        private final double length;

        /** Where the way enters each column, in blocks from its start. */
        private final double[] from;

        private final double[] top;

        /** The part of the ground to which each column belongs; a drop divides two parts. */
        private final int[] part;

        /** The highest top per part. */
        private final double[] partTop;

        private int count;

        Line(double length) {
            this.length = length;
            // A slanted way crosses at most this many columns.
            int most = 2 * (int) Math.ceil(length) + 4;
            from = new double[most];
            top = new double[most];
            part = new int[most];
            partTop = new double[most];
        }

        int columnAt(double way) {
            int index = 0;
            while (index + 1 < count && from[index + 1] <= way) {
                index++;
            }
            return index;
        }

        double end(int column) {
            return column + 1 < count ? from[column + 1] : length;
        }

        private void findParts() {
            int parts = 0;
            for (int i = 0; i < count; i++) {
                boolean joins = i > 0 && Math.abs(top[i] - top[i - 1]) <= STEP;
                if (!joins) {
                    partTop[parts] = Double.NEGATIVE_INFINITY;
                    parts++;
                }
                part[i] = parts - 1;
                if (top[i] > partTop[parts - 1]) {
                    partTop[parts - 1] = top[i];
                }
            }
        }
    }

    /**
     * Reads the ground under a car that stands at a place.
     *
     * @param ground the world
     * @param x the place of the car
     * @param y the height on which it stands
     * @param z the place of the car
     * @param yawDegrees the yaw of its body
     */
    public void read(Columns ground, double x, double y, double z, float yawDegrees) {
        columns = ground;
        place(x, y, z, yawDegrees);
        gridX = floor(x) - REACH;
        gridZ = floor(z) - REACH;
        reads = 0;
        Arrays.fill(columnTops, UNREAD);

        walk(lines[LEFT], nose, halfTrack, -1.0, 0.0);
        walk(lines[RIGHT], nose, -halfTrack, -1.0, 0.0);
        sinks = y < lastY;
        reach = STEEPEST * wayFromTheLastRead() + SETTLE;
        lastYaw = yawDegrees;
        for (int axle = 0; axle < axles.length; axle++) {
            boolean leftHung = hung[LEFT][axle];
            boolean rightHung = hung[RIGHT][axle];
            hung[LEFT][axle] = false;
            hung[RIGHT][axle] = false;
            readAxle(axle);
            ease(LEFT, axle, leftHung);
            ease(RIGHT, axle, rightHung);
        }
        boolean hungBefore = frontHangs || rearHangs;
        frontHangs = hangs(0);
        rearHangs = hangs(axles.length - 1);
        if (!frontHangs && !rearHangs) {
            overASide = false;
        } else if (!hungBefore) {
            overASide = isDropBeside(frontHangs ? 0 : axles.length - 1);
        }
    }

    /** Returns how far the car has driven since the last read; when it did not, it starts anew. */
    private double wayFromTheLastRead() {
        double way = Math.sqrt(square(placeX - lastX) + square(placeZ - lastZ));
        if (!(way <= SAME_DRIVE && Math.abs(placeY - lastY) <= DEEPEST)) {
            Arrays.fill(lastHeights[LEFT], Double.NaN);
            Arrays.fill(lastHeights[RIGHT], Double.NaN);
            Arrays.fill(comesDown[LEFT], false);
            Arrays.fill(comesDown[RIGHT], false);
            frontHangs = false;
            rearHangs = false;
            way = 0.0;
        }
        lastX = placeX;
        lastY = placeY;
        lastZ = placeZ;
        return way;
    }

    private static double square(double value) {
        return value * value;
    }

    /**
     * Lets a wheel go to its new ground no faster than the way that it has rolled allows. A wheel
     * that has lost its edge has rolled down nothing, so it comes down in a few reads and not in
     * one. In a fall the old ground does not count any more.
     */
    private void ease(int side, int axle, boolean wasHung) {
        double wanted = placeY + heights[side][axle];
        double last = lastHeights[side][axle];
        if (Double.isNaN(wanted)) {
            lastHeights[side][axle] = sinks ? Double.NaN : last;
            return;
        }
        double next = wanted;
        if (wanted < last && (wasHung || comesDown[side][axle] || wanted < last - reach)) {
            next = Math.max(wanted, last - COMES_DOWN);
        } else if (wanted > last + reach) {
            next = last + reach;
        }
        comesDown[side][axle] = next > wanted;
        lastHeights[side][axle] = next;
        heights[side][axle] = next - placeY;
    }

    private void place(double x, double y, double z, float yawDegrees) {
        placeX = x;
        placeY = y;
        placeZ = z;
        sin = Math.sin(Math.toRadians(yawDegrees));
        cos = Math.cos(Math.toRadians(yawDegrees));
    }

    /** Forgets where the wheels were: the next read is that of a car that has just come here. */
    public void forget() {
        lastX = Double.NaN;
    }

    /** Returns whether the next read is that of a car that has just come here. */
    boolean hasForgotten() {
        return Double.isNaN(lastX);
    }

    /** Returns whether the last read was for this place. */
    public boolean isAt(double x, double y, double z, float yawDegrees) {
        return x == lastX && y == lastY && z == lastZ && yawDegrees == lastYaw;
    }

    /** Returns how many block columns the last {@link #read} has asked for. */
    public int reads() {
        return reads;
    }

    /**
     * Returns the height of the lowest ground on which a wheel stands, in the world, or NaN when
     * all of them hang. It can be far below the car, whose nose or tail is still on a ledge.
     */
    public double lowestStanding() {
        double lowest = Double.NaN;
        for (int axle = 0; axle < axles.length; axle++) {
            for (int side = LEFT; side <= RIGHT; side++) {
                double height = placeY + heights[side][axle];
                boolean stands = Math.abs(height - topUnder(side, axle)) <= STANDS;
                if (stands && !(height >= lowest)) {
                    lowest = height;
                }
            }
        }
        return lowest;
    }

    /** Returns the height of the highest ground under a wheel, or NaN when no wheel has any. */
    public double highestUnderWheels() {
        double highest = Double.NaN;
        for (int axle = 0; axle < axles.length; axle++) {
            for (int side = LEFT; side <= RIGHT; side++) {
                double top = topUnder(side, axle);
                if (top > highest || Double.isNaN(highest)) {
                    highest = top;
                }
            }
        }
        return highest;
    }

    /**
     * Returns the top of the block column under a wheel above the car's place, or NaN when it has
     * no ground in reach. The car does not drive on it, but on the smooth ground of {@link #at}.
     *
     * @param wheel the index of the wheel: the left side from the front to the rear, then the right
     */
    public double top(int wheel) {
        return topUnder(wheel / axles.length, wheel % axles.length) - placeY;
    }

    /**
     * Returns the height of the ground under the middle of the car, in the world, or NaN when a
     * wheel of the first or the last axle has no ground.
     */
    public double middleHeight() {
        int last = axles.length - 1;
        double sum =
                heights[LEFT][0] + heights[RIGHT][0] + heights[LEFT][last] + heights[RIGHT][last];
        return placeY + sum / 4.0;
    }

    /**
     * Returns the ground under a point that a tilted wheel has moved to: it lies on the slope
     * between the wheels.
     */
    @Override
    public double at(double forward, double left) {
        double share = (halfTrack - left) / (2.0 * halfTrack);
        double leftSide = along(heights[LEFT], forward);
        double rightSide = along(heights[RIGHT], forward);
        return leftSide + (rightSide - leftSide) * share;
    }

    /**
     * Returns whether a corner wheel of a car in the air touches the ground: with the nose or a
     * side low, one does before the car itself has come down.
     *
     * @param ground the world
     * @param x the place of the car
     * @param y the place of the car
     * @param z the place of the car
     * @param yawDegrees the yaw of its body
     * @param pitchDegrees its pitch, above 0 with the nose up
     * @param rollDegrees its roll, above 0 with the right side up
     */
    public boolean touches(
            Columns ground,
            double x,
            double y,
            double z,
            float yawDegrees,
            double pitchDegrees,
            double rollDegrees) {
        place(x, y, z, yawDegrees);
        double pitch = Math.toRadians(pitchDegrees);
        double roll = Math.toRadians(rollDegrees);
        int last = axles.length - 1;
        double middle = (axles[0] + axles[last]) / 2.0;
        for (int axle = 0; axle <= last; axle += last) {
            double forward = axles[axle] - middle;
            for (int side = LEFT; side <= RIGHT; side++) {
                double left = side == LEFT ? halfTrack : -halfTrack;
                double rise = forward * Math.sin(pitch) - left * Math.sin(roll) * Math.cos(pitch);
                // The same turn as in GroundPose: first the roll, then the pitch.
                double ahead =
                        middle
                                + forward * Math.cos(pitch)
                                + left * Math.sin(roll) * Math.sin(pitch);
                double wheelX = worldX(ahead, left * Math.cos(roll));
                double wheelZ = worldZ(ahead, left * Math.cos(roll));
                double top = ground.top(floor(wheelX), floor(wheelZ));
                if (top >= y + rise && top <= y + STEP) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Returns the height at a way ahead on the line through the heights of one side. */
    private double along(double[] side, double forward) {
        int axle = 0;
        while (axle + 2 < axles.length && forward < axles[axle + 1]) {
            axle++;
        }
        double share = (axles[axle] - forward) / (axles[axle] - axles[axle + 1]);
        return side[axle] + (side[axle + 1] - side[axle]) * share;
    }

    // ---- The ground of one axle ----

    private void readAxle(int axle) {
        boolean leftHolds = holds(LEFT, axle);
        boolean rightHolds = holds(RIGHT, axle);
        if (!leftHolds && !rightHolds) {
            hang(axle);
            return;
        }
        boolean leftStands =
                leftHolds && (!rightHolds || topUnder(LEFT, axle) >= topUnder(RIGHT, axle));
        int standing = leftStands ? LEFT : RIGHT;
        int other = LEFT + RIGHT - standing;
        double drop = wayToDrop(axle, standing);
        heights[standing][axle] = smooth(standing, axle, drop < track);
        if (drop < track) {
            hangOne(axle, other, track - drop);
        } else {
            heights[other][axle] = smooth(other, axle, false);
        }
    }

    /**
     * One wheel is beyond a drop, and the one on the other side stands. Over an edge beside the car
     * the car leans, the more the further it is out. Over the end of a ramp, which one wheel leaves
     * a little before the other, it stays level.
     */
    private void hangOne(int axle, int hanging, double beyond) {
        double held = heights[LEFT + RIGHT - hanging][axle];
        Line line = lines[hanging];
        int edge = nearestAbove(line, nose - axles[axle], held + placeY - STEP);
        double beside = 1.0;
        double level = held;
        if (edge >= 0) {
            double back = wayTo(line, edge, nose - axles[axle]);
            beside = sideShare(back, beyond);
            level += (line.top[edge] - placeY - held) * (1.0 - beside);
        }
        double lean = beside * Math.min(LEAN, LEAN / 2.0 + beyond);
        double real = topUnder(hanging, axle) - placeY;
        hung[hanging][axle] = !(real > level - lean);
        heights[hanging][axle] = hung[hanging][axle] ? level - lean : real;
    }

    /**
     * Returns the height of a wheel that hangs beyond a drop. It is never below its real ground.
     * And a wheel that stands below the edge already stays there: it has come down over a lower
     * part of the ramp, and with no wheel of its axle on the ramp nothing lifts it up again.
     *
     * @param hangs the height at which it would hang, or NaN when there is no edge to hang from
     */
    private double beyondDrop(int side, int axle, double hangs) {
        double real = topUnder(side, axle) - placeY;
        double last = lastHeights[side][axle] - placeY;
        boolean isBelow =
                !(last >= hangs - TOUCH)
                        && (Math.abs(last - real) <= STANDS || comesDown[side][axle]);
        hung[side][axle] = !(real > hangs || isBelow);
        return hung[side][axle] ? hangs : real;
    }

    /** Both wheels are beyond a drop: they hang level with the edge that the axle has left. */
    private void hang(int axle) {
        double way = nose - axles[axle];
        double leftWay = wayToEdge(LEFT, axle);
        double rightWay = wayToEdge(RIGHT, axle);
        if (Math.min(leftWay, rightWay) == Double.POSITIVE_INFINITY) {
            heights[LEFT][axle] = beyondDrop(LEFT, axle, Double.NaN);
            heights[RIGHT][axle] = beyondDrop(RIGHT, axle, Double.NaN);
            return;
        }
        // The wheel that has left the edge first is the outer one, and the car leans to its side.
        int inner = leftWay <= rightWay ? LEFT : RIGHT;
        Line line = lines[inner];
        double lip = line.top[nearestHolding(line, way)] - placeY;
        double lean = LEAN * sideShare(Math.abs(leftWay - rightWay), track);
        heights[inner][axle] = beyondDrop(inner, axle, lip);
        int outer = LEFT + RIGHT - inner;
        heights[outer][axle] = beyondDrop(outer, axle, lip - lean);
    }

    /** Returns 0 for an edge that lies across the car, 1 for one along it, a share between. */
    private static double sideShare(double along, double across) {
        if (along == Double.POSITIVE_INFINITY) {
            return 1.0;
        }
        return along == 0.0 ? 0.0 : along / (along + across);
    }

    /**
     * Returns the way across the car from a wheel to the first drop, or the length of the way when
     * there is none.
     */
    private double wayToDrop(int axle, int standing) {
        double side = standing == LEFT ? 1.0 : -1.0;
        walk(across, axles[axle], side * halfTrack, 0.0, -side);
        double before = topUnder(standing, axle);
        for (int column = 0; column < across.count; column++) {
            double top = across.top[column];
            if (!(top >= before - STEP)) {
                return across.from[column];
            }
            before = top;
        }
        // The other wheel can stand on the corner of a column that the walk leaves out.
        boolean endsInDrop = !(topUnder(LEFT + RIGHT - standing, axle) >= before - STEP);
        return endsInDrop ? Math.nextDown(across.length) : across.length;
    }

    /** Returns the way along the car from a wheel to the ground that holds the car, or infinity. */
    private double wayToEdge(int side, int axle) {
        Line line = lines[side];
        int edge = nearestHolding(line, nose - axles[axle]);
        return edge < 0 ? Double.POSITIVE_INFINITY : wayTo(line, edge, nose - axles[axle]);
    }

    /** Returns whether both front wheels are beyond a drop. The body can still lie on its edge. */
    public boolean isFrontHanging() {
        return frontHangs;
    }

    /** Returns the same for the last axle. */
    public boolean isRearHanging() {
        return rearHangs;
    }

    /**
     * Returns whether the car has no wheel on any ground: only its body lies on an edge. A wheel on
     * low ground, far below the edge that holds the tail, is on the ground.
     */
    public boolean isHanging() {
        for (int axle = 0; axle < axles.length; axle++) {
            if (!hangs(axle)) {
                return false;
            }
        }
        return Double.isNaN(lowestStanding());
    }

    /**
     * Returns whether the drop beyond an axle that hangs lies across the way of the car: the edge
     * of a cliff or the end of a ramp, but not the side of a ramp that the car leaves at a slant.
     */
    public boolean isDropAcross(boolean front) {
        int axle = front ? 0 : axles.length - 1;
        return isDropAcross(wayToEdge(LEFT, axle), wayToEdge(RIGHT, axle));
    }

    private boolean isDropAcross(double leftWay, double rightWay) {
        return Math.max(leftWay, rightWay) < Double.POSITIVE_INFINITY
                && Math.abs(leftWay - rightWay) <= track;
    }

    /**
     * Returns whether an axle that hangs has an edge near it that runs along the car. An edge at 45
     * degrees counts too, or far away from the middle of the world the rounding would decide.
     */
    private boolean isDropBeside(int axle) {
        double leftWay = wayToEdge(LEFT, axle);
        double rightWay = wayToEdge(RIGHT, axle);
        return Math.min(leftWay, rightWay) < Double.POSITIVE_INFINITY
                && Math.abs(leftWay - rightWay) > track - ROUNDING;
    }

    /**
     * Returns whether the car has gone over the side of a ramp or a ledge, and not over its end:
     * the edge ran more along the car than across it when an axle lost it. That holds until both
     * end axles have ground again.
     */
    public boolean isOverASide() {
        return overASide;
    }

    private boolean hangs(int axle) {
        return !holds(LEFT, axle) && !holds(RIGHT, axle);
    }

    /** Returns whether a wheel stands on the ground that holds the car. */
    private boolean holds(int side, int axle) {
        Line line = lines[side];
        return holds(line, line.columnAt(nose - axles[axle]));
    }

    private boolean holds(Line line, int column) {
        return line.partTop[line.part[column]] >= placeY - HOLDS;
    }

    /** Returns the column nearest to a place on a line whose ground holds the car, or -1. */
    private int nearestHolding(Line line, double way) {
        int nearest = -1;
        double least = Double.POSITIVE_INFINITY;
        for (int column = 0; column < line.count; column++) {
            double distance = wayTo(line, column, way);
            if (distance < least && holds(line, column)) {
                least = distance;
                nearest = column;
            }
        }
        return nearest;
    }

    /** Returns the column on a line nearest to a place that is at least so high, or -1. */
    private static int nearestAbove(Line line, double way, double height) {
        int nearest = -1;
        double least = Double.POSITIVE_INFINITY;
        for (int column = 0; column < line.count; column++) {
            double distance = wayTo(line, column, way);
            if (distance < least && line.top[column] >= height) {
                least = distance;
                nearest = column;
            }
        }
        return nearest;
    }

    private static double wayTo(Line line, int column, double way) {
        return Math.max(0.0, Math.max(line.from[column] - way, way - line.end(column)));
    }

    // ---- Smooth ground ----

    /** Returns the top of the column under a wheel, or NaN when there is no ground. */
    private double topUnder(int side, int axle) {
        Line line = lines[side];
        return line.top[line.columnAt(nose - axles[axle])];
    }

    /**
     * Returns the ground under a standing wheel above the car's place: the slope between the
     * middles of the four columns around it. A drop ahead or behind is left out. A drop on the
     * outer side bends the ground down by half a block at its edge, so that the car starts to lean
     * before its wheel goes over.
     *
     * @param otherHangs whether the wheel on the other side is over a drop already
     */
    private double smooth(int side, int axle, boolean otherHangs) {
        double left = side == LEFT ? halfTrack : -halfTrack;
        double x = worldX(axles[axle], left);
        double z = worldZ(axles[axle], left);
        boolean alongZ = Math.abs(cos) >= Math.abs(sin);
        double ahead = (alongZ ? z : x) - 0.5;
        double beside = (alongZ ? x : z) - 0.5;
        int ownAhead = floor(ahead + 0.5);
        int ownBeside = floor(beside + 0.5);
        int nextAhead = ownAhead + (ahead < ownAhead ? -1 : 1);
        int nextBeside = ownBeside + (beside < ownBeside ? -1 : 1);

        double own = columnTop(alongZ, ownAhead, ownBeside);
        double standsOn = topUnder(side, axle);
        if (!(Math.abs(own - standsOn) <= STEP)) {
            // The wheel is over the corner of a column that the line leaves out.
            own = standsOn;
        }
        double next = columnTop(alongZ, ownAhead, nextBeside);
        double here = slope(own, columnTop(alongZ, nextAhead, ownBeside), ahead - ownAhead);
        double there;
        if (joins(own, next)) {
            there = slope(next, columnTop(alongZ, nextAhead, nextBeside), ahead - ownAhead);
        } else {
            double outward = (alongZ ? cos : sin) * left * (nextBeside - ownBeside);
            boolean leans = outward > 0.0 && !otherHangs && !(next > own);
            there = leans ? here - LEAN : here;
        }
        return here + (there - here) * Math.abs(beside - ownBeside) - placeY;
    }

    private double columnTop(boolean alongZ, int ahead, int beside) {
        return alongZ ? top(beside, ahead) : top(ahead, beside);
    }

    /** Returns the height on the way from one middle to the next; a drop does not count. */
    private double slope(double own, double next, double way) {
        return joins(own, next) ? own + (next - own) * Math.abs(way) : own;
    }

    /**
     * Returns whether the ground of a wheel goes on in the next column. A drop does not count, and
     * neither does a kerb beside the car: what is higher than the car stands is not under it.
     */
    private boolean joins(double own, double next) {
        return Math.abs(next - own) <= STEP && next <= Math.max(own, placeY) + TOUCH;
    }

    // ---- Block columns ----

    /**
     * Notes every column under a straight way, and the parts into which drops divide it.
     *
     * @param line takes them; its length is the length of the way
     * @param forward the start, in blocks ahead of the car's place
     * @param left the start, in blocks to the left
     * @param stepForward the direction in the frame of the car, of length 1
     * @param stepLeft the direction in the frame of the car
     */
    private void walk(Line line, double forward, double left, double stepForward, double stepLeft) {
        double x = worldX(forward, left);
        double z = worldZ(forward, left);
        double stepX = stepLeft * cos - stepForward * sin;
        double stepZ = stepLeft * sin + stepForward * cos;
        int columnX = floor(x);
        int columnZ = floor(z);
        double nextX = wayToBorder(x, columnX, stepX);
        double nextZ = wayToBorder(z, columnZ, stepZ);
        double way = 0.0;
        line.count = 0;
        while (way < line.length) {
            double end = Math.min(Math.min(nextX, nextZ), line.length);
            if (end - way >= CORNER || line.count == 0 || end == line.length) {
                double top = top(columnX, columnZ);
                line.from[line.count] = way;
                line.top[line.count] = top > placeY + STEP ? Double.NaN : top;
                line.count++;
            }
            way = end;
            if (nextX <= nextZ) {
                columnX += stepX > 0.0 ? 1 : -1;
                nextX += 1.0 / Math.abs(stepX);
            } else {
                columnZ += stepZ > 0.0 ? 1 : -1;
                nextZ += 1.0 / Math.abs(stepZ);
            }
        }
        line.findParts();
    }

    private static double wayToBorder(double place, int column, double step) {
        if (Math.abs(step) < 1.0E-9) {
            return Double.POSITIVE_INFINITY;
        }
        return step > 0.0 ? (column + 1 - place) / step : (place - column) / -step;
    }

    private double worldX(double forward, double left) {
        return placeX + left * cos - forward * sin;
    }

    private double worldZ(double forward, double left) {
        return placeZ + left * sin + forward * cos;
    }

    /**
     * Returns the top of a block column at the place of the last read, in the world. It asks the
     * world only for a column that the read did not need.
     */
    double columnTop(int x, int z) {
        return top(x, z);
    }

    private double top(int x, int z) {
        int index = (x - gridX) * GRID + z - gridZ;
        double top = columnTops[index];
        if (top == UNREAD) {
            top = columns.top(x, z);
            columnTops[index] = top;
            reads++;
        }
        return top;
    }

    private static int floor(double value) {
        return (int) Math.floor(value);
    }
}
