package net.dumbcode.projectnublar.entity.vehicle.rule;

import java.util.Arrays;
import java.util.function.DoubleUnaryOperator;

/**
 * The solid things around a car as plain numbers, and how far the car gets between them. A caller
 * fills it once per move with {@link #addSolid}, sets the car down with {@link #at} and then asks
 * any number of questions. One object is reused, so a move makes no new one. Not thread-safe.
 *
 * <p>The car is the grid of boxes of {@link Footprint}. All of them make the same step, so the one
 * that meets something first stops the whole car. What the car stands in already would hold it for
 * ever, so a caller takes that out first with {@link #dropOverlapping}.
 */
public final class CarSpace {
    /**
     * How deep a turn may bring a box into the side of a wall, in blocks. Nobody sees it, and
     * without it a car that slides along a wall could not turn at all.
     */
    public static final double SKIN = 0.03;

    /**
     * The one number for the edge of a solid thing, in blocks. A box that is in it by no more than
     * this is beside it: it passes, and it does not stand on it. A box that is in it by more stands
     * on its top. The server's guard uses the same number, so a car never climbs on the side of a
     * wall, and a car on the edge of a ledge stands there for both sides.
     */
    public static final double EDGE = SKIN + 0.001;

    /** A car stands on what is at most this far below it, in blocks. */
    public static final double GROUND_REACH = 0.05;

    /** A car at an edge has fallen by no more than this between two boxes, in blocks. */
    public static final double EDGE_FALL = 0.25;

    /** Two flat faces this close touch and do not overlap. */
    private static final double TOUCH = 1.0E-6;

    /** Two ways this close are the same one. */
    private static final double SAME_WAY = 1.0E-7;

    private static final double HALF = Footprint.BOX_SIZE / 2.0;
    private static final int FIRST_ROOM = 256;

    // The three axes, as indices of the arrays below.
    private static final int X = 0;
    private static final int Y = 1;
    private static final int Z = 2;

    /** The low faces of the solid boxes, one array per axis. */
    private final double[][] min = new double[3][FIRST_ROOM];

    /** The high faces of the solid boxes, one array per axis. */
    private final double[][] max = new double[3][FIRST_ROOM];

    /** The place of the car. */
    private final double[] at = new double[3];

    /** The answer of {@link #aim}, per axis. */
    private final double[] from = new double[3];

    private final double[] to = new double[3];

    /** The farthest place that {@link #move} has found so far. */
    private final double[] best = new double[3];

    private int solids;

    /** The lowest top of the solid things that ended the last flat way; infinite = none did. */
    private double blockingTop;

    /**
     * The measures of one kind of car and the height of each of its boxes. Immutable.
     *
     * @see #of
     */
    public static final class Outline {
        private final double length;
        private final double width;
        private final double nose;
        private final double[] tops;
        private final double highest;

        private Outline(double length, double width, double nose, double[] tops) {
            this.length = length;
            this.width = width;
            this.nose = nose;
            this.tops = tops;
            this.highest = Arrays.stream(tops).max().orElseThrow();
        }

        /**
         * Returns the outline of a car.
         *
         * @param length the length, in blocks; more than 1
         * @param width the width without the mirrors, in blocks; more than 1
         * @param nose the nose, in blocks ahead of the car's place
         * @param topAt gives the height of the car, in blocks, at a way ahead of its place
         */
        public static Outline of(
                double length, double width, double nose, DoubleUnaryOperator topAt) {
            int boxes = Footprint.boxesAlong(length) * Footprint.boxesAlong(width);
            double[] left = new double[boxes];
            double[] forward = new double[boxes];
            // At yaw 0 the car looks along z, so z is the way ahead.
            Footprint.boxes(length, width, nose, 0.0, left, forward);
            return new Outline(length, width, nose, Arrays.stream(forward).map(topAt).toArray());
        }

        /**
         * Returns the outline of this car with another one on its deck. Each box that is under the
         * load, also with a part only, reaches up to the top of the load. So whatever the load
         * would meet stops this car.
         *
         * @param load the outline of the car on top
         * @param place where that one stands on this car
         * @param top its top, in blocks above the place of this car
         */
        public Outline withLoad(Outline load, LashRule.Place place, double top) {
            double[] left = new double[tops.length];
            double[] forward = new double[tops.length];
            Footprint.boxes(length, width, nose, 0.0, left, forward);
            double[] raised = tops.clone();
            for (int box = 0; box < raised.length; box++) {
                double ahead = forward[box] - place.forward();
                if (load.covers(ahead, left[box] - place.left(), place.yaw())) {
                    raised[box] = Math.max(raised[box], top);
                }
            }
            return new Outline(length, width, nose, raised);
        }

        /** Whether this car, turned to a yaw, is over a box; its middle is given from its place. */
        private boolean covers(double forward, double left, double yawDegrees) {
            double sin = Math.sin(Math.toRadians(yawDegrees));
            double cos = Math.cos(Math.toRadians(yawDegrees));
            double ahead = forward * cos - left * sin;
            double aside = left * cos + forward * sin;
            double reach = HALF * (Math.abs(sin) + Math.abs(cos)) - TOUCH;
            return Math.abs(ahead - nose + length / 2.0) < length / 2.0 + reach
                    && Math.abs(aside) < width / 2.0 + reach;
        }

        /** Returns the height of the highest box, in blocks. */
        public double highest() {
            return highest;
        }
    }

    /** The boxes of a car at one yaw. One object is reused for every yaw. */
    public static final class Boxes {
        /** The middles of the boxes from the car's place, one array per flat axis. */
        private final double[][] middle = new double[3][0];

        /** The lowest and the highest middle per flat axis. */
        private final double[] first = new double[3];

        private final double[] last = new double[3];

        private double[] tops = new double[0];
        private double highest;
        private int count;

        // The turned rectangle that touches the corners of the outer boxes.
        private double sin;
        private double cos;
        private double middleAhead;
        private double halfLength;
        private double halfWidth;

        /**
         * Turns the boxes of a car to a yaw.
         *
         * @param outline the car
         * @param yawDegrees the yaw, as the game counts it: 0 is south, 90 is west
         */
        public void set(Outline outline, float yawDegrees) {
            tops = outline.tops;
            highest = outline.highest;
            if (middle[X].length < tops.length) {
                middle[X] = new double[tops.length];
                middle[Z] = new double[tops.length];
            }
            count =
                    Footprint.boxes(
                            outline.length,
                            outline.width,
                            outline.nose,
                            yawDegrees,
                            middle[X],
                            middle[Z]);
            measure(X);
            measure(Z);

            sin = Math.sin(Math.toRadians(yawDegrees));
            cos = Math.cos(Math.toRadians(yawDegrees));
            double corner = HALF * (Math.abs(sin) + Math.abs(cos)) - HALF;
            middleAhead = outline.nose - outline.length / 2.0;
            halfLength = outline.length / 2.0 + corner;
            halfWidth = outline.width / 2.0 + corner;
        }

        private void measure(int axis) {
            double[] middles = middle[axis];
            double lowest = middles[0];
            double greatest = middles[0];
            for (int box = 1; box < count; box++) {
                lowest = Math.min(lowest, middles[box]);
                greatest = Math.max(greatest, middles[box]);
            }
            first[axis] = lowest;
            last[axis] = greatest;
        }

        /** Returns the most western point of all boxes, from the car's place. */
        public double minX() {
            return first[X] - HALF;
        }

        /** Returns the most eastern point of all boxes, from the car's place. */
        public double maxX() {
            return last[X] + HALF;
        }

        /** Returns the most northern point of all boxes, from the car's place. */
        public double minZ() {
            return first[Z] - HALF;
        }

        /** Returns the most southern point of all boxes, from the car's place. */
        public double maxZ() {
            return last[Z] + HALF;
        }
    }

    /** What became of a wanted step. One object is reused. */
    public static final class Way {
        /** The way that the car gets to the east, in blocks. */
        public double x;

        /** The way that the car gets upward, in blocks. */
        public double y;

        /** The way that the car gets to the south, in blocks. */
        public double z;

        /** Whether something shortened the way along x. */
        public boolean cutX;

        /** Whether the ground ended a fall or a ceiling a rise. */
        public boolean cutY;

        /** Whether something shortened the way along z. */
        public boolean cutZ;

        /** Whether the car climbed a ledge on its way. */
        public boolean stepped;
    }

    /** Forgets every solid thing. */
    public void clear() {
        solids = 0;
    }

    /** Returns how many solid boxes there are. */
    public int solids() {
        return solids;
    }

    /**
     * Forgets the solid boxes that came last.
     *
     * @param kept how many of the first ones stay
     */
    public void keepFirst(int kept) {
        solids = Math.min(solids, kept);
    }

    /** Adds one solid box, in the coordinates of the world. A side can be infinite. */
    public void addSolid(
            double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (solids == min[X].length) {
            for (int axis = X; axis <= Z; axis++) {
                min[axis] = Arrays.copyOf(min[axis], 2 * solids);
                max[axis] = Arrays.copyOf(max[axis], 2 * solids);
            }
        }
        min[X][solids] = minX;
        min[Y][solids] = minY;
        min[Z][solids] = minZ;
        max[X][solids] = maxX;
        max[Y][solids] = maxY;
        max[Z][solids] = maxZ;
        solids++;
    }

    /**
     * Adds every box of another car. Two cars that count each other in this way stop where their
     * outlines meet, so neither of them stands in the other one afterwards.
     *
     * @param car the boxes of the other car at its yaw
     * @param x the place of the other car
     * @param y the place of the other car
     * @param z the place of the other car
     */
    public void addCar(Boxes car, double x, double y, double z) {
        for (int box = 0; box < car.count; box++) {
            double middleX = x + car.middle[X][box];
            double middleZ = z + car.middle[Z][box];
            addSolid(
                    middleX - HALF,
                    y,
                    middleZ - HALF,
                    middleX + HALF,
                    y + car.tops[box],
                    middleZ + HALF);
        }
    }

    /**
     * Sets the car down at a place, in the coordinates of the world.
     *
     * @return this space, for the question that follows
     */
    public CarSpace at(double x, double y, double z) {
        at[X] = x;
        at[Y] = y;
        at[Z] = z;
        return this;
    }

    /** Returns the place of the car. */
    public double x() {
        return at[X];
    }

    /** Returns the place of the car. */
    public double y() {
        return at[Y];
    }

    /** Returns the place of the car. */
    public double z() {
        return at[Z];
    }

    // ---- Moving ----

    /**
     * Moves the car as the method below does, and looks first whether it stands.
     *
     * @param boxes the boxes of the car at the yaw of the move
     * @param stepX the wanted way to the east, in blocks
     * @param stepY the wanted way upward
     * @param stepZ the wanted way to the south
     * @param climb the highest ledge that the car climbs, in blocks
     * @param out takes what became of the step
     */
    public void move(Boxes boxes, double stepX, double stepY, double stepZ, double climb, Way out) {
        move(boxes, stands(boxes), stepX, stepY, stepZ, climb, out);
    }

    /**
     * Moves the car by a step as far as it gets, up or down first and then along the two flat axes,
     * as vanilla does. When something stops it on the flat and it stood, it tries again from as
     * high as the thing in its way, and then from as high as the next one. It takes the way that
     * goes farthest. It never climbs higher than it must, so a low door over a threshold lets it
     * in. The car is at its new place afterwards.
     *
     * @param boxes the boxes of the car at the yaw of the move
     * @param stood whether the car stood before this step. A car that is at the edge of a stair
     *     with one corner, and turns, has nothing under it for a moment; it climbs on all the same.
     * @param stepX the wanted way to the east, in blocks
     * @param stepY the wanted way upward
     * @param stepZ the wanted way to the south
     * @param climb the highest ledge that the car climbs, in blocks
     * @param out takes what became of the step
     */
    public void move(
            Boxes boxes,
            boolean stood,
            double stepX,
            double stepY,
            double stepZ,
            double climb,
            Way out) {
        double startX = at[X];
        double startY = at[Y];
        double startZ = at[Z];
        out.stepped = false;
        slide(boxes, Y, stepY);
        out.cutY = differ(at[Y] - startY, stepY);
        if (!slidesFlat(boxes, stepX, stepZ)) {
            // A car that comes down climbs from the ground that it has met, not from the air.
            boolean lands = out.cutY && stepY < 0.0;
            double base = lands ? at[Y] : startY;
            remember();
            if (lands || stood) {
                at(startX, base, startZ);
                out.stepped = climbs(boxes, stepX, stepZ, climb, base + Math.max(stepY, 0.0));
                out.cutY &= lands || !out.stepped;
            }
            at(best[X], best[Y], best[Z]);
        }

        out.x = at[X] - startX;
        out.y = at[Y] - startY;
        out.z = at[Z] - startZ;
        out.cutX = differ(out.x, stepX);
        out.cutZ = differ(out.z, stepZ);
    }

    /**
     * Tries a flat way again from as high as the thing that has ended it, and so on. {@link #best}
     * holds the farthest place so far, and takes a farther one.
     *
     * @param end the height to which the car comes down again
     * @return whether a climb gave a farther place
     */
    private boolean climbs(Boxes boxes, double stepX, double stepZ, double climb, double end) {
        double startX = at[X];
        double base = at[Y];
        double startZ = at[Z];
        double farthest = flatWay(best[X] - startX, best[Z] - startZ);
        double top = blockingTop;
        boolean helps = false;
        while (top <= base + climb + TOUCH) {
            at(startX, base, startZ);
            slide(boxes, Y, top - base);
            if (differ(at[Y], top)) {
                // The ceiling is too low.
                return helps;
            }
            boolean whole = slidesFlat(boxes, stepX, stepZ);
            top = blockingTop;
            double way = flatWay(at[X] - startX, at[Z] - startZ);
            if (way > farthest + SAME_WAY) {
                farthest = way;
                helps = true;
                slide(boxes, Y, end - at[Y]);
                remember();
            }
            if (whole) {
                return helps;
            }
        }
        return helps;
    }

    private static double flatWay(double x, double z) {
        return Math.sqrt(x * x + z * z);
    }

    private void remember() {
        System.arraycopy(at, 0, best, 0, best.length);
    }

    /**
     * Moves along the two flat axes, the shorter way last.
     *
     * @return whether the car made the whole way; else {@link #blockingTop} tells what to climb
     */
    private boolean slidesFlat(Boxes boxes, double stepX, double stepZ) {
        blockingTop = Double.POSITIVE_INFINITY;
        boolean whole;
        if (Math.abs(stepX) < Math.abs(stepZ)) {
            whole = !differ(slide(boxes, Z, stepZ), stepZ);
            whole &= !differ(slide(boxes, X, stepX), stepX);
        } else {
            whole = !differ(slide(boxes, X, stepX), stepX);
            whole &= !differ(slide(boxes, Z, stepZ), stepZ);
        }
        return whole;
    }

    private double slide(Boxes boxes, int axis, double step) {
        if (step == 0.0) {
            return 0.0;
        }
        double way;
        if (axis != Y) {
            way = cutFlat(boxes, axis, step);
        } else {
            way = step > 0.0 ? roomAbove(boxes, step) : cutFall(boxes, step);
        }
        at[axis] += way;
        return way;
    }

    private static boolean differ(double way, double wanted) {
        return Math.abs(way - wanted) > SAME_WAY;
    }

    /** Returns the part of a flat step that every box can make. */
    private double cutFlat(Boxes boxes, int axis, double step) {
        int side = X + Z - axis;
        double direction = Math.signum(step);
        double[] faces = step > 0.0 ? min[axis] : max[axis];
        double[] middles = boxes.middle[axis];
        double[] sides = boxes.middle[side];
        double foremost = step > 0.0 ? boxes.last[axis] : -boxes.first[axis];
        double way = Math.abs(step);
        double top = Double.POSITIVE_INFINITY;
        for (int solid = 0; solid < solids; solid++) {
            // A box that is not higher than this passes below the solid thing.
            double under = min[Y][solid] - at[Y] + TOUCH;
            // How far a box gets whose middle is the place of the car.
            double room = direction * (faces[solid] - at[axis]) - HALF;
            if (max[Y][solid] <= at[Y] + TOUCH
                    || boxes.highest <= under
                    || room - foremost >= way) {
                continue;
            }

            aim(solid, side, 0.0, EDGE);
            for (int box = 0; box < boxes.count; box++) {
                if (sides[box] > from[side] && sides[box] < to[side] && boxes.tops[box] > under) {
                    double gap = room - direction * middles[box];
                    if (gap >= -EDGE - TOUCH && gap < way) {
                        way = Math.max(gap, 0.0);
                        top = max[Y][solid];
                    }
                }
            }
        }
        blockingTop = Math.min(blockingTop, top);
        return direction * way;
    }

    /** Returns the part of a fall that every box can make. */
    private double cutFall(Boxes boxes, double step) {
        double way = -step;
        for (int solid = 0; solid < solids && way > 0.0; solid++) {
            double gap = at[Y] - max[Y][solid];
            if (gap >= -EDGE && gap < way && isUnderCar(boxes, solid)) {
                way = Math.max(gap, 0.0);
            }
        }
        return -way;
    }

    /** Returns the part of a rise that every box can make. */
    private double roomAbove(Boxes boxes, double step) {
        double way = step;
        for (int solid = 0; solid < solids; solid++) {
            double room = min[Y][solid] - at[Y];
            if (room <= 0.0 || room - boxes.highest >= way) {
                continue;
            }

            aim(solid, X, 0.0, EDGE);
            aim(solid, Z, 0.0, EDGE);
            for (int box = 0; box < boxes.count; box++) {
                double gap = room - boxes.tops[box];
                if (gap >= -EDGE && gap < way && isAimed(boxes, box)) {
                    way = Math.max(gap, 0.0);
                }
            }
        }
        return way;
    }

    // ---- Asking ----

    /**
     * Returns whether the car stands: a solid thing is under one of its boxes, at most {@link
     * #GROUND_REACH} below it.
     *
     * @param boxes the boxes of the car
     */
    public boolean stands(Boxes boxes) {
        for (int solid = 0; solid < solids; solid++) {
            double gap = at[Y] - max[Y][solid];
            if (gap >= -EDGE && gap <= GROUND_REACH && isUnderCar(boxes, solid)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns whether the car stands, or still has the edge of what it stood on between its boxes.
     * At a slant the side of the outline is a saw blade. When a car leaves a ramp over the side,
     * the corner of the ramp is under a box, then between two boxes, then under the next one.
     * Between them the car may climb back up. If it were put down at once it would shake up and
     * down. Beside the car, outside of the line through the corners of its boxes, is no edge.
     *
     * @param boxes the boxes of the car
     */
    public boolean isAtEdge(Boxes boxes) {
        for (int solid = 0; solid < solids; solid++) {
            double gap = at[Y] - max[Y][solid];
            if (gap >= -EDGE_FALL && gap <= GROUND_REACH && isUnderHull(boxes, solid)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns whether the server takes a car for one that stands. A car that rolls slowly over an
     * edge can have it between two boxes for many ticks, and it must not count as flying. But the
     * blocks of a wall are edges for nobody: where something higher is at the same place, only what
     * is under a box counts.
     *
     * @param boxes the boxes of the car
     */
    public boolean isHeld(Boxes boxes) {
        return stands(boxes) || (isAtEdge(boxes) && !isBesideSomethingHigher(boxes));
    }

    /**
     * Returns whether something carries the car on all four sides of its middle: ahead, behind,
     * left and right. So it is on a bridge with gaps, also when each wheel is over one of them, but
     * not on the edge of a ledge and not on a pillar one block wide.
     *
     * @param boxes the boxes of the car
     * @param from how far from its middle the car must be carried to each side, in blocks
     */
    public boolean isCarriedAround(Boxes boxes, double from) {
        double ahead = 0.0;
        double behind = 0.0;
        double left = 0.0;
        double right = 0.0;
        for (int solid = 0; solid < solids; solid++) {
            double gap = at[Y] - max[Y][solid];
            if (gap < -EDGE || gap > GROUND_REACH || !isUnderCar(boxes, solid)) {
                continue;
            }
            for (int box = 0; box < boxes.count; box++) {
                if (isAimed(boxes, box)) {
                    double x = nearest(solid, X, boxes.middle[X][box]);
                    double z = nearest(solid, Z, boxes.middle[Z][box]);
                    double forward = z * boxes.cos - x * boxes.sin - boxes.middleAhead;
                    double toTheLeft = x * boxes.cos + z * boxes.sin;
                    ahead = Math.max(ahead, forward);
                    behind = Math.max(behind, -forward);
                    left = Math.max(left, toTheLeft);
                    right = Math.max(right, -toTheLeft);
                }
            }
        }
        return Math.min(Math.min(ahead, behind), Math.min(left, right)) > from;
    }

    /** Returns the place on a solid thing that is nearest to one from the car's place. */
    private double nearest(int solid, int axis, double place) {
        return Math.clamp(place, min[axis][solid] - at[axis], max[axis][solid] - at[axis]);
    }

    private boolean isBesideSomethingHigher(Boxes boxes) {
        for (int solid = 0; solid < solids; solid++) {
            if (max[Y][solid] > at[Y] + EDGE_FALL
                    && min[Y][solid] < at[Y] + boxes.highest
                    && isUnderHull(boxes, solid)) {
                return true;
            }
        }
        return false;
    }

    /** Returns whether a solid thing, whatever its height, is in the turned rectangle of a car. */
    private boolean isUnderHull(Boxes boxes, int solid) {
        aim(solid, X, 0.0, EDGE);
        aim(solid, Z, 0.0, EDGE);
        if (!reaches(boxes, X) || !reaches(boxes, Z)) {
            return false;
        }
        double halfX = (max[X][solid] - min[X][solid]) / 2.0;
        double halfZ = (max[Z][solid] - min[Z][solid]) / 2.0;
        double x = min[X][solid] + halfX - at[X] + boxes.middleAhead * boxes.sin;
        double z = min[Z][solid] + halfZ - at[Z] - boxes.middleAhead * boxes.cos;
        double ahead = Math.abs(z * boxes.cos - x * boxes.sin);
        double aside = Math.abs(x * boxes.cos + z * boxes.sin);
        double sin = Math.abs(boxes.sin);
        double cos = Math.abs(boxes.cos);
        return ahead < boxes.halfLength + halfX * sin + halfZ * cos - EDGE
                && aside < boxes.halfWidth + halfX * cos + halfZ * sin - EDGE;
    }

    /**
     * Returns whether a car can still climb in this step: it stands, or it has just begun to fall
     * at an edge. A car that creeps at an edge falls faster and faster, and then it comes down;
     * else it would hang there.
     *
     * @param boxes the boxes of the car
     * @param stepY the wanted way upward, in blocks; below 0 it falls
     */
    public boolean canClimb(Boxes boxes, double stepY) {
        return stepY >= -EDGE_FALL && isAtEdge(boxes);
    }

    /** Returns whether a solid thing, whatever its height, is under or over the car. */
    private boolean isUnderCar(Boxes boxes, int solid) {
        aim(solid, X, 0.0, EDGE);
        aim(solid, Z, 0.0, EDGE);
        if (!reaches(boxes, X) || !reaches(boxes, Z)) {
            return false;
        }
        for (int box = 0; box < boxes.count; box++) {
            if (isAimed(boxes, box)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the lowest top of a solid thing that is higher than a height.
     *
     * @param height the height, in the coordinates of the world
     * @return the top, or infinity when nothing is higher
     */
    public double nextTop(double height) {
        double next = Double.POSITIVE_INFINITY;
        for (int solid = 0; solid < solids; solid++) {
            double top = max[Y][solid];
            if (top > height + TOUCH && top < next) {
                next = top;
            }
        }
        return next;
    }

    /**
     * Returns whether the car has room where it is.
     *
     * @param boxes the boxes of the car
     * @param margin how deep a box may stand in something solid, in blocks
     */
    public boolean isFree(Boxes boxes, double margin) {
        return isWayFree(boxes, 0.0, 0.0, 0.0, margin);
    }

    /**
     * Returns whether nothing solid is in the space that the car passes through on a straight way.
     * The answer is exact for a way along one axis. The car does not move.
     *
     * @param boxes the boxes of the car
     * @param wayX the way to the east, in blocks
     * @param wayY the way upward
     * @param wayZ the way to the south
     * @param margin how deep a box may stand in something solid, in blocks
     */
    public boolean isWayFree(Boxes boxes, double wayX, double wayY, double wayZ, double margin) {
        for (int solid = 0; solid < solids; solid++) {
            if (meets(boxes, solid, wayX, wayY, wayZ, margin)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Forgets each solid box that the car stands in already: a door has closed on it, or a block
     * was placed there. So the car can drive out. The order of the others stays.
     *
     * @param boxes the boxes of the car
     * @param margin how deep a box may stand in something solid, in blocks
     * @return whether there was such a box
     */
    public boolean dropOverlapping(Boxes boxes, double margin) {
        int kept = 0;
        for (int solid = 0; solid < solids; solid++) {
            if (meets(boxes, solid, 0.0, 0.0, 0.0, margin)) {
                continue;
            }
            if (kept < solid) {
                for (int axis = X; axis <= Z; axis++) {
                    min[axis][kept] = min[axis][solid];
                    max[axis][kept] = max[axis][solid];
                }
            }
            kept++;
        }
        boolean dropped = kept < solids;
        solids = kept;
        return dropped;
    }

    private boolean meets(
            Boxes boxes, int solid, double wayX, double wayY, double wayZ, double margin) {
        double under = min[Y][solid] - at[Y] - Math.max(wayY, 0.0) + margin;
        if (boxes.highest <= under || max[Y][solid] <= at[Y] + Math.min(wayY, 0.0) + margin) {
            return false;
        }

        aim(solid, X, wayX, margin);
        aim(solid, Z, wayZ, margin);
        if (!reaches(boxes, X) || !reaches(boxes, Z)) {
            return false;
        }
        for (int box = 0; box < boxes.count; box++) {
            if (boxes.tops[box] > under && isAimed(boxes, box)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Works out between which two places the middle of a box must be to overlap a solid thing along
     * an axis, on a way along that axis. {@link #from} and {@link #to} take them.
     */
    private void aim(int solid, int axis, double way, double margin) {
        from[axis] = min[axis][solid] - at[axis] - HALF - Math.max(way, 0.0) + margin;
        to[axis] = max[axis][solid] - at[axis] + HALF - Math.min(way, 0.0) - margin;
    }

    private boolean isAimed(Boxes boxes, int box) {
        double x = boxes.middle[X][box];
        double z = boxes.middle[Z][box];
        return x > from[X] && x < to[X] && z > from[Z] && z < to[Z];
    }

    /** Returns whether any box can overlap along an axis. It saves the look at every box. */
    private boolean reaches(Boxes boxes, int axis) {
        return boxes.last[axis] > from[axis] && boxes.first[axis] < to[axis];
    }
}
