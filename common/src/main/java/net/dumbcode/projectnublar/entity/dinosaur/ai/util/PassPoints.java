package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The places of a path through which an animal goes on a line (F2.2, rule 4): it is lined up when
 * it comes to one, and it goes straight on until its trunk is past.
 *
 * <ul>
 *   <li><b>An open door or gate</b>: the middle line of its free part ({@link DoorAim.Passages}).
 *   <li><b>A take-off</b>: the line of the flight. A lined-up animal goes straight on to the middle
 *       of the place, until its flight is free.
 *   <li><b>A plain gap in a wall</b>: its middle ({@link WallGap}). An animal that cannot line up
 *       with one goes through it as it can.
 *   <li><b>The edge of deep water</b>, where the path goes in or out: the line of the path behind
 *       it.
 * </ul>
 *
 * <p>An animal that is right before a gap or an edge when it sees that first, faces along the line
 * and is at most a block beside it, goes straight on: it has no room for another line. A swimmer
 * before its way out does so with any heading. An edge right before or behind a door has no line of
 * its own: the body is on that of the door there.
 *
 * <p>The place of the line-up lies so far before the opening, the fence or the bank that the trunk
 * does not swing into it in the end of the turn.
 *
 * <p>One per animal. It reads blocks for the doors, and once at each place for the gaps.
 */
final class PassPoints {
    /** The line of the path is read over so many blocks (a guess, as in {@link CurveLook}). */
    private static final double LINE_BLOCKS = 2.5;

    /** The places of a straight line of the path lie at most so far beside it, in blocks. */
    private static final double BESIDE_BLOCKS = 0.5;

    private final DoorAim.Passages doors = new DoorAim.Passages();

    /** The edges of deep water on the path, and the gaps in walls up to {@link #gapsUpTo}. */
    private final List<Edge> edges = new ArrayList<>();

    /** The last place of the path at which a gap was looked for. */
    private int gapsUpTo;

    /** The gap whose line was given up last, and where the body was then; null for none. */
    private @Nullable Edge givenUpGap;

    private Vec3 givenUpAt = Vec3.ZERO;

    /** The place of a gap whose line was given up already: it comes back once. */
    private int givenUpPlace = -1;

    /** Whether the animal goes backward, and how often it began to on this path. */
    private boolean isBack;

    private int backs;

    /** The line of the next jump of the path, and its take-off; null for no jump. */
    private @Nullable Straight flight;

    private int takeOff;

    /** The way that is left to the take-off for a body that is lined up; else null. */
    private @Nullable Straight runUp;

    private @Nullable Path path;
    private Vec3 feet = Vec3.ZERO;

    /**
     * The body that goes on the path.
     *
     * @param feet its place
     * @param pose its pose there
     * @param width the width of its movement box, in blocks
     * @param trunkReach how far its trunk reaches from its middle, in blocks
     */
    record Walker(Vec3 feet, Pose pose, float width, double trunkReach) {}

    /**
     * The straight way through a pass point.
     *
     * @param x the place where the body is lined up, in blocks
     * @param z the place where the body is lined up, in blocks
     * @param yaw the yaw of the line, in radians
     * @param blocks how far the body goes straight on from there
     */
    record Straight(double x, double z, double yaw, double blocks) {
        /** So far past the place of its line-up a body goes straight on, in blocks (a guess). */
        static final double RELEASE_BLOCKS = 0.5;

        /** A body that is farther beside the line than this goes another way, in blocks. */
        private static final double SIDE_BLOCKS = 1;

        /** Two yaws this near are the same, in radians. */
        private static final double ROUNDING = 1.0E-4;

        /** Returns the way through a gap for a trunk that is straight when it comes to the wall. */
        private static Straight through(WallGap gap, double trunkReach) {
            double before = trunkReach + CurveLook.ROOM;
            double blocks = before + gap.depth() + trunkReach;
            double start = gap.face() - before * gap.way().getAxisDirection().getStep();
            double yaw = Math.toRadians(gap.way().toYRot());
            return gap.way().getAxis() == Direction.Axis.X
                    ? new Straight(start, gap.middle(), yaw, blocks)
                    : new Straight(gap.middle(), start, yaw, blocks);
        }

        /** Returns how far a place is behind the line-up, in blocks; below 0 it is before it. */
        double along(double atX, double atZ) {
            return (atZ - this.z) * Math.cos(this.yaw) - (atX - this.x) * Math.sin(this.yaw);
        }

        private double beside(double atX, double atZ) {
            return Math.abs(
                    (atX - this.x) * Math.cos(this.yaw) + (atZ - this.z) * Math.sin(this.yaw));
        }

        private double angleTo(Pose pose) {
            return Math.abs(Math.IEEEremainder(this.yaw - pose.yaw(), 2 * Math.PI));
        }

        /**
         * Whether a step turns the body off the line. One that is off already may turn to it, and
         * the end of a turn may swing a little past it.
         */
        boolean isLeftBy(Pose from, Pose to) {
            double along = this.along(to.x(), to.z());
            double angle = this.angleTo(to);
            boolean isTurnBegun = along > 0 && Math.abs(to.bend()) > Math.abs(from.bend());
            boolean isOff = along > RELEASE_BLOCKS && angle > WalkPlanner.LINE_ANGLE;
            return (isTurnBegun || isOff)
                    && along < this.blocks
                    && this.beside(to.x(), to.z()) <= SIDE_BLOCKS
                    && angle > this.angleTo(from) + ROUNDING;
        }

        /**
         * Whether a body is on the line and on its way along it.
         *
         * @param least how far it is past the place of the line-up at least, in blocks; below 0 it
         *     may be so far before it
         */
        boolean isWalkedBy(Pose pose, double least) {
            double along = this.along(pose.x(), pose.z());
            return along > least
                    && along < this.blocks
                    && WalkPlanner.isOnLine(pose, this.x, this.z, this.yaw);
        }

        /** Returns the way that is left to the end for a body that goes straight on. */
        Straight from(Pose pose) {
            double left = Math.max(0, this.blocks - this.along(pose.x(), pose.z()));
            return new Straight(pose.x(), pose.z(), pose.yaw(), left);
        }

        /** Returns the pose of a lined-up body at a way along the line. */
        Pose at(double along) {
            return new Pose(
                    this.x - along * Math.sin(this.yaw),
                    this.z + along * Math.cos(this.yaw),
                    this.yaw,
                    0,
                    0);
        }
    }

    /**
     * A swimmer lines up so much farther from its ledge, in blocks (a guess): a curve ends up to
     * half a step past its place. Right at the ledge only some paces had the room there.
     */
    private static final double SWIM_STEP = 0.05;

    /** What a line leads through. */
    private enum Kind {
        INTO_WATER,
        OUT_OF_WATER,
        GAP
    }

    /**
     * An edge of deep water, or a gap in a wall.
     *
     * @param place the last place of the path before the edge, or the first one in the gap
     */
    private record Edge(int place, Straight straight, Kind kind) {}

    /** Forgets all. */
    void clear() {
        this.path = null;
        this.flight = null;
        this.runUp = null;
        this.edges.clear();
        this.doors.clear();
    }

    /**
     * Looks for the edges of deep water on a path that the animal takes up.
     *
     * @param path the path
     * @param body the animal
     * @param radius the radius of its smallest circle, in blocks
     */
    void findEdges(Path path, Walker body, double radius) {
        this.edges.clear();
        this.givenUpGap = null;
        this.givenUpPlace = -1;
        this.isBack = false;
        this.backs = 0;
        this.gapsUpTo = path.getNextNodeIndex();
        for (int i = path.getNextNodeIndex() + 1; i < path.getNodeCount() - 1; i++) {
            boolean isWayOut = isDeep(path, i);
            if (isDeep(path, i + 1) != isWayOut
                    && !JumpEdge.isTakeOff(path, i)
                    && !isAtDoor(path, i, 2 * body.trunkReach + 1)) {
                double yaw = yawBehind(path, i);
                double beforeLedge = isWayOut ? SWIM_STEP : 0;
                Straight straight = lineUp(path, i, yaw, body, beforeLedge, 2 * body.trunkReach);
                this.add(i, straight, isWayOut ? Kind.OUT_OF_WATER : Kind.INTO_WATER, body, radius);
            }
        }
    }

    /**
     * Looks for the gaps in walls on the next places of a path. Each place is looked at once.
     *
     * @param walls where the walls are
     * @param path the path
     * @param last the last place to which a curve can lead now
     * @param body the animal
     * @param radius the radius of its smallest circle, in blocks
     * @return whether there is a line now that was not there before
     */
    boolean findGaps(WallGap.Walls walls, Path path, int last, Walker body, double radius) {
        int linesBefore = this.edges.size();
        int end = Math.min(last, path.getNodeCount() - 2);
        while (this.gapsUpTo < end) {
            this.gapsUpTo++;
            if (!isDeep(path, this.gapsUpTo)) {
                WallGap gap = WallGap.at(walls, path, this.gapsUpTo, body);
                if (gap != null) {
                    Straight straight = Straight.through(gap, body.trunkReach);
                    this.add(this.gapsUpTo, straight, Kind.GAP, body, radius);
                }
            }
        }
        return this.edges.size() > linesBefore;
    }

    /**
     * Takes the line of a gap that was given up into use again, once, when the body has gone on by
     * the radius of its circle: it may have the room now that it did not have there. A way that
     * already leads through the gap needs no line: it can lie beside the middle of the gap.
     *
     * @param planned the last place to which the way in use leads, or -1 for none
     * @return whether there is a line now that was not there before
     */
    boolean takeUpGapAgain(Path path, Walker body, double radius, int planned) {
        Edge gap = this.givenUpGap;
        if (gap == null
                || gap.place <= planned
                || body.feet.distanceTo(this.givenUpAt) < radius) {
            return false;
        }
        this.givenUpGap = null;
        return gap.place >= path.getNextNodeIndex() && this.edges.add(gap);
    }

    /**
     * Notes a line, but none for a body that is right before it, and faces along it: with no room
     * to line up it goes straight on. A swimmer right before its way out has none with any heading:
     * a pool has no room to go back, and it climbs out as it comes.
     */
    private void add(int place, Straight straight, Kind kind, Walker body, double radius) {
        double way = -straight.along(body.feet.x, body.feet.z);
        if (way >= WalkPlanner.LINE_UP_RADII * radius
                || straight.beside(body.feet.x, body.feet.z) > Straight.SIDE_BLOCKS
                || (kind != Kind.OUT_OF_WATER
                        && straight.angleTo(body.pose) > WalkPlanner.LINE_ANGLE)) {
            this.edges.add(new Edge(place, straight, kind));
        }
    }

    /**
     * Notes the jump that is the next one on the path.
     *
     * @param path the path
     * @param last the last place to which the animal can walk
     * @param body the animal
     */
    void noteTakeOff(Path path, int last, Walker body) {
        this.takeOff = last;
        this.flight =
                JumpEdge.isTakeOff(path, last)
                        ? lineUp(path, last, JumpEdge.flightYaw(path, last), body, 0, 0)
                        : null;
    }

    /**
     * Returns the straight way from the line-up before a place to so far past it.
     *
     * @param more how much farther before the place it begins than the trunk and its room need
     */
    private static Straight lineUp(
            Path path, int place, double yaw, Walker body, double more, double past) {
        double x = ProbeGrid.nodeCentre(path.getNode(place).x, body.width);
        double z = ProbeGrid.nodeCentre(path.getNode(place).z, body.width);
        double room = body.trunkReach + CurveLook.ROOM + more;
        double needed = room - BlockReads.cells(body.width) / 2.0;
        double before = Math.max(0, needed);
        return new Straight(
                x + before * Math.sin(yaw), z - before * Math.cos(yaw), yaw, before + past);
    }

    /** Returns the line of the next jump, from the line-up to the take-off; null for no jump. */
    @Nullable
    Straight flight() {
        return this.flight;
    }

    private static boolean isDeep(Path path, int index) {
        return path.getNode(index).type == PathType.WATER;
    }

    /** Whether a door lies so near a place that the trunk is on its line there. */
    private static boolean isAtDoor(Path path, int place, double blocks) {
        for (int i = 0; i < path.getNodeCount(); i++) {
            if (path.getNode(i) instanceof DoorAim.DoorNode && stretch(path, place, i) <= blocks) {
                return true;
            }
        }
        return false;
    }

    private static double stretch(Path path, int from, int to) {
        return Math.hypot(
                path.getNode(to).x - path.getNode(from).x,
                path.getNode(to).z - path.getNode(from).z);
    }

    /** Returns the yaw of the path behind a place, as far as it goes straight on. */
    private static double yawBehind(Path path, int place) {
        int end = place + 1;
        while (end < path.getNodeCount() - 1
                && stretch(path, place, end) < LINE_BLOCKS
                && isStraight(path, place, end + 1)) {
            end++;
        }
        return yaw(path, place, end);
    }

    private static double yaw(Path path, int from, int to) {
        return Math.atan2(
                path.getNode(from).x - path.getNode(to).x,
                path.getNode(to).z - path.getNode(from).z);
    }

    private static boolean isStraight(Path path, int from, int to) {
        double yaw = yaw(path, from, to);
        for (int i = from + 1; i < to; i++) {
            double x = path.getNode(i).x - path.getNode(from).x;
            double z = path.getNode(i).z - path.getNode(from).z;
            if (Math.abs(x * Math.cos(yaw) + z * Math.sin(yaw)) > BESIDE_BLOCKS) {
                return false;
            }
        }
        return true;
    }

    /**
     * Reads the doors and gates on the next places of a path, and whether the body is lined up for
     * its jump, in each tick.
     *
     * @param last the last place to which a curve can lead now
     * @see DoorAim.Passages#read
     */
    void read(BlockGetter level, Path path, int last, Walker body, DoorAim.Gates gates) {
        this.path = path;
        this.feet = body.feet;
        this.runUp = this.flight == null ? null : this.runUpFrom(body.pose);
        this.doors.read(level, path, last, body, gates);
    }

    /** It goes on along its own heading: any turn would swing its trunk into the fence. */
    private @Nullable Straight runUpFrom(Pose pose) {
        double along = this.flight.along(pose.x(), pose.z());
        if (along < -WalkPlanner.LINE_BLOCKS
                || !WalkPlanner.isOnLine(pose, this.flight.x, this.flight.z, this.flight.yaw)) {
            return null;
        }
        Straight way = this.flight.from(pose);
        Pose end = way.at(way.blocks);
        return new Straight(end.x(), end.z(), end.yaw(), 0);
    }

    /** Returns the place on a line to which a place of a path belongs; null for none. */
    @Nullable
    Vec3 placeOf(Path path, int index) {
        Straight straight = path == this.path ? this.straightTo(index) : null;
        return straight == null
                ? this.doors.placeOf(path, index)
                : new Vec3(straight.x, 0, straight.z);
    }

    /** Returns the line of the take-off or the edge at a place; null for any other place. */
    private @Nullable Straight straightTo(int index) {
        if (this.flight != null && index == this.takeOff) {
            return this.runUp == null ? this.flight : this.runUp;
        }
        Edge edge = this.edgeAt(index);
        return edge == null ? null : edge.straight;
    }

    /** Returns the yaw of the line through a pass point, in radians; NaN for any other place. */
    double lineYaw(Path path, int index) {
        if (path != this.path) {
            return Double.NaN;
        }
        Straight straight = this.straightTo(index);
        return straight == null ? this.doors.lineYaw(path, index) : straight.yaw;
    }

    /** Returns the edge at a place that the body still has to cross, or null for none. */
    private @Nullable Edge edgeAt(int index) {
        for (Edge edge : this.edges) {
            if (edge.place == index) {
                boolean isPassed =
                        index < this.path.getNextNodeIndex()
                                && edge.straight.along(this.feet.x, this.feet.z)
                                        >= -Straight.RELEASE_BLOCKS;
                return isPassed ? null : edge;
            }
        }
        return null;
    }

    /** Returns the straight way through a pass point, or null for any other place. */
    @Nullable
    Straight straightAt(Path path, int index) {
        if (path != this.path) {
            return null;
        }
        Straight straight = this.straightTo(index);
        return straight == null ? this.doors.straightAt(path, index) : straight;
    }

    /**
     * Hears where the animal goes now. It goes backward once for the line of a way out of the
     * water. When that did not lead it out, another animal is in the way: the line is given up.
     *
     * @param isBackward whether it goes backward; else it goes forward
     */
    void noteWay(boolean isBackward) {
        if (isBackward && !this.isBack) {
            this.backs++;
            if (this.backs > 1) {
                this.edges.removeIf(edge -> edge.kind == Kind.OUT_OF_WATER);
            }
        }
        this.isBack = isBackward;
    }

    /** Whether a body is lined up in a pass point: it is not past it with its trunk yet. */
    boolean isOnLine(Pose pose) {
        for (Edge edge : this.edges) {
            if (edge.straight.isWalkedBy(pose, -Straight.RELEASE_BLOCKS)) {
                return true;
            }
        }
        return this.doors.isOnLine(pose);
    }

    /** Whether a step turns the body off the line on which it goes through a pass point. */
    boolean isLineLeftBy(Pose from, Pose to) {
        for (Edge edge : this.edges) {
            if (edge.straight.isLeftBy(from, to)) {
                return true;
            }
        }
        return this.doors.isLineLeftBy(from, to);
    }

    /**
     * Gives up the line of the next gap: the body has no room to line up with it, and goes through
     * as it can.
     *
     * @return whether there was one within the places of a look
     */
    boolean releaseGap(int last) {
        Edge gap = this.nextEdge(Kind.GAP, last);
        if (gap != null && gap.place != this.givenUpPlace) {
            this.givenUpGap = gap;
            this.givenUpAt = this.feet;
            this.givenUpPlace = gap.place;
        }
        return this.release(gap);
    }

    /**
     * Gives up the line of the next way out of the water: the body has no room to line up with it,
     * and climbs out on the heading that it has. Farther beside the line that leads past the ledge,
     * so the line stays.
     *
     * @return whether there was one within the places of a look
     */
    boolean releaseWayOut(int last) {
        Edge edge = this.nextEdge(Kind.OUT_OF_WATER, last);
        return edge != null
                && edge.straight.beside(this.feet.x, this.feet.z) <= Straight.SIDE_BLOCKS
                && this.release(edge);
    }

    private boolean release(@Nullable Edge edge) {
        return edge != null && this.edges.remove(edge);
    }

    /** Returns the next edge of a kind from the next place of the path on, or null for none. */
    private @Nullable Edge nextEdge(Kind kind, int last) {
        int next = this.path == null ? 0 : this.path.getNextNodeIndex();
        for (Edge edge : this.edges) {
            if (edge.kind == kind && edge.place >= next && edge.place <= last) {
                return edge;
            }
        }
        return null;
    }
}
