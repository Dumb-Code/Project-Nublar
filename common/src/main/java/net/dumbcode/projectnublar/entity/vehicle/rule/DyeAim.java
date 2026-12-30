package net.dumbcode.projectnublar.entity.vehicle.rule;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Where a dye goes that a player uses on a vehicle: which place with a colour of its own his look
 * ray meets first on its body, or none.
 *
 * <p>Every place is given in the frame of the body: forward, left and up from the vehicle's place,
 * in blocks. {@link #turnIntoBody} brings a ray into it when the vehicle stands on a slope.
 */
public final class DyeAim {
    private static final int FORWARD = 0;
    private static final int LEFT = 1;
    private static final int UP = 2;

    private static final double NEVER = Double.POSITIVE_INFINITY;

    /** In their order; the array of {@code values()} would be a new one for each look. */
    private static final List<Target> TARGETS = List.of(Target.values());

    private DyeAim() {
        throw new AssertionError("No instances");
    }

    /** What a ray meets first. Where two lie on each other, the first one here counts. */
    public enum Target {
        /** The lettering of the vehicle. */
        NUMBER,

        /** The stripes. */
        STRIPES,

        /** A cushion or a backrest. */
        SEATS,

        /** A door. */
        DOORS,

        /** A wheel. */
        WHEELS,

        /** The canvas of the soft top. */
        SOFT_TOP,

        /** Any other part of the vehicle, or nothing at all. */
        NONE
    }

    /**
     * A place on the body, or a way from one place to another.
     *
     * @param forward blocks ahead of the vehicle's place
     * @param left blocks to the left of it
     * @param up blocks above it
     */
    public record Place(double forward, double left, double up) {}

    /** A piece of a vehicle that a ray can meet. */
    public sealed interface Area permits Plate, Box, Wheel {
        /**
         * Returns how many lengths of the look the ray goes to this piece, or infinity when it
         * meets none of it.
         *
         * @param eye the eye: forward, left and up in the frame of the body
         * @param look the direction of the view in the same frame, of any length
         */
        double distance(double[] eye, double[] look);
    }

    /**
     * A flat field on the outside of the body, such as the paint around a number. A ray meets it
     * only from its outer side, so nobody finds the number of the far side through the vehicle.
     *
     * @param middle the middle of the field
     * @param halfLength the way from the middle to one edge
     * @param halfWidth the way from the middle to the next edge, square to the first one. Seen from
     *     outside it is a quarter turn to the left from {@code halfLength}.
     */
    public record Plate(Place middle, Place halfLength, Place halfWidth) implements Area {
        @Override
        public double distance(double[] eye, double[] look) {
            // The direction out of the body.
            Place out =
                    new Place(
                            halfLength.left() * halfWidth.up() - halfLength.up() * halfWidth.left(),
                            halfLength.up() * halfWidth.forward()
                                    - halfLength.forward() * halfWidth.up(),
                            halfLength.forward() * halfWidth.left()
                                    - halfLength.left() * halfWidth.forward());
            Place toMiddle =
                    new Place(
                            middle.forward() - eye[FORWARD],
                            middle.left() - eye[LEFT],
                            middle.up() - eye[UP]);
            double outward = dot(out, new Place(look[FORWARD], look[LEFT], look[UP]));
            double depth = dot(out, toMiddle);
            if (outward >= 0.0 || depth > 0.0) {
                return NEVER;
            }

            double distance = depth / outward;
            Place fromMiddle =
                    new Place(
                            look[FORWARD] * distance - toMiddle.forward(),
                            look[LEFT] * distance - toMiddle.left(),
                            look[UP] * distance - toMiddle.up());
            boolean inside =
                    Math.abs(dot(fromMiddle, halfLength)) <= dot(halfLength, halfLength)
                            && Math.abs(dot(fromMiddle, halfWidth)) <= dot(halfWidth, halfWidth);
            return inside ? distance : NEVER;
        }

        private static double dot(Place a, Place b) {
            return a.forward() * b.forward() + a.left() * b.left() + a.up() * b.up();
        }
    }

    /**
     * A box that stands straight in the frame of the body.
     *
     * @param low the rear right corner at the bottom
     * @param high the front left corner at the top
     */
    public record Box(Place low, Place high) implements Area {
        /** From inside the box it is 0. */
        @Override
        public double distance(double[] eye, double[] look) {
            double[] lows = {low.forward(), low.left(), low.up()};
            double[] highs = {high.forward(), high.left(), high.up()};
            double enters = 0.0;
            double leaves = NEVER;
            for (int axis = FORWARD; axis <= UP; axis++) {
                if (look[axis] == 0.0) {
                    if (eye[axis] < lows[axis] || eye[axis] > highs[axis]) {
                        return NEVER;
                    }
                    continue;
                }
                double toLow = (lows[axis] - eye[axis]) / look[axis];
                double toHigh = (highs[axis] - eye[axis]) / look[axis];
                enters = Math.max(enters, Math.min(toLow, toHigh));
                leaves = Math.min(leaves, Math.max(toLow, toHigh));
            }
            return enters <= leaves ? enters : NEVER;
        }
    }

    /**
     * A wheel that stands straight in the frame of the body: a drum whose axle goes from the left
     * to the right. The corners of a box round it would take the clicks on the mudguard.
     *
     * @param middle the middle of the wheel
     * @param radius its radius
     * @param halfWidth half the width of the tyre
     */
    public record Wheel(Place middle, double radius, double halfWidth) implements Area {
        /** From inside the wheel it is 0. */
        @Override
        public double distance(double[] eye, double[] look) {
            // Between the two flat sides.
            double left = eye[LEFT] - middle.left();
            double enters = 0.0;
            double leaves = NEVER;
            if (look[LEFT] != 0.0) {
                double toRight = (-halfWidth - left) / look[LEFT];
                double toLeft = (halfWidth - left) / look[LEFT];
                enters = Math.max(enters, Math.min(toRight, toLeft));
                leaves = Math.max(toRight, toLeft);
            } else if (Math.abs(left) > halfWidth) {
                return NEVER;
            }

            // Within the circle, as it is seen from the side.
            double forward = eye[FORWARD] - middle.forward();
            double up = eye[UP] - middle.up();
            double square = look[FORWARD] * look[FORWARD] + look[UP] * look[UP];
            double outside = forward * forward + up * up - radius * radius;
            if (square == 0.0) {
                return outside <= 0.0 && enters <= leaves ? enters : NEVER;
            }
            double half = forward * look[FORWARD] + up * look[UP];
            double root = half * half - square * outside;
            if (root < 0.0) {
                return NEVER;
            }
            enters = Math.max(enters, (-half - Math.sqrt(root)) / square);
            leaves = Math.min(leaves, (-half + Math.sqrt(root)) / square);
            return enters <= leaves ? enters : NEVER;
        }
    }

    /**
     * What counts on one version of a vehicle.
     *
     * @param areas the pieces of each place that takes a dye of its own; a place that this version
     *     does not have is not here
     * @param walls the parts of the body that hide such a piece behind them
     */
    public record Shape(Map<Target, List<Area>> areas, List<Area> walls) {
        /** Copies the lists. */
        public Shape {
            Map<Target, List<Area>> copies = new EnumMap<>(Target.class);
            areas.forEach((target, pieces) -> copies.put(target, List.copyOf(pieces)));
            areas = Map.copyOf(copies);
            walls = List.copyOf(walls);
        }

        /**
         * Returns the pieces of one place; none when this version does not have it.
         *
         * @param target the place
         */
        public List<Area> of(Target target) {
            return areas.getOrDefault(target, List.of());
        }
    }

    /**
     * Returns what a look ray meets first. The nearest piece on the ray wins, and a wall before all
     * of them hides them.
     *
     * @param shape the pieces of the vehicle
     * @param eye the eye: forward, left and up in the frame of the body
     * @param look the direction of the view in the same frame, of any length
     */
    public static Target first(Shape shape, double[] eye, double[] look) {
        Target first = Target.NONE;
        double least = NEVER;
        for (Target target : TARGETS) {
            double distance = nearest(shape.of(target), eye, look);
            if (distance < least) {
                least = distance;
                first = target;
            }
        }
        return nearest(shape.walls(), eye, look) < least ? Target.NONE : first;
    }

    /**
     * Returns how many lengths of the look the ray goes to the place that {@link #first} finds, or
     * infinity when it finds none.
     *
     * @param shape the pieces of the vehicle
     * @param eye the eye: forward, left and up in the frame of the body
     * @param look the direction of the view in the same frame, of any length
     */
    public static double distance(Shape shape, double[] eye, double[] look) {
        return nearest(shape.of(first(shape, eye, look)), eye, look);
    }

    private static double nearest(List<Area> areas, double[] eye, double[] look) {
        double nearest = NEVER;
        for (Area area : areas) {
            nearest = Math.min(nearest, area.distance(eye, look));
        }
        return nearest;
    }

    /**
     * Turns a look ray from the level frame of a vehicle into the frame of its tilted body: it
     * undoes the way in which {@link GroundPose} draws the model.
     *
     * @param pose how the vehicle stands
     * @param eye forward, left and up from the vehicle's place on level ground; written
     * @param look the direction of the view in the same frame; written
     */
    public static void turnIntoBody(GroundPose pose, double[] eye, double[] look) {
        eye[FORWARD] -= pose.pivotForward();
        eye[UP] -= pose.chassisHeight();
        turnBack(pose, eye);
        eye[FORWARD] += pose.pivotForward();
        turnBack(pose, look);
    }

    /** Takes the pitch off, then the roll: the model takes them on in the other order. */
    private static void turnBack(GroundPose pose, double[] way) {
        double pitch = Math.toRadians(pose.pitchDegrees());
        double forward = way[FORWARD] * Math.cos(pitch) + way[UP] * Math.sin(pitch);
        double up = way[UP] * Math.cos(pitch) - way[FORWARD] * Math.sin(pitch);

        double roll = Math.toRadians(pose.rollDegrees());
        way[FORWARD] = forward;
        way[UP] = up * Math.cos(roll) + way[LEFT] * Math.sin(roll);
        way[LEFT] = way[LEFT] * Math.cos(roll) - up * Math.sin(roll);
    }
}
