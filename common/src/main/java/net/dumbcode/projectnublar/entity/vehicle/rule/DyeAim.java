package net.dumbcode.projectnublar.entity.vehicle.rule;

import java.util.List;

/**
 * Where a dye goes that a player uses on a vehicle: what his look ray meets first on its body, the
 * number, the seats or neither.
 *
 * <p>Every place is given in the frame of the body: forward, left and up from the vehicle's place,
 * in blocks. {@link #turnIntoBody} brings a ray into it when the vehicle stands on a slope.
 */
public final class DyeAim {
    private static final int FORWARD = 0;
    private static final int LEFT = 1;
    private static final int UP = 2;

    private static final double NEVER = Double.POSITIVE_INFINITY;

    private DyeAim() {
        throw new AssertionError("No instances");
    }

    /** What a ray meets first. */
    public enum Target {
        /** The lettering of the vehicle. */
        NUMBER,

        /** A cushion or a backrest. */
        SEATS,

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

    /**
     * A flat field on the outside of the body, such as the paint around a number. A ray meets it
     * only from its outer side, so nobody finds the number of the far side through the vehicle.
     *
     * @param middle the middle of the field
     * @param halfLength the way from the middle to one edge
     * @param halfWidth the way from the middle to the next edge, square to the first one. Seen from
     *     outside it is a quarter turn to the left from {@code halfLength}.
     */
    public record Plate(Place middle, Place halfLength, Place halfWidth) {}

    /**
     * A box that stands straight in the frame of the body.
     *
     * @param low the rear right corner at the bottom
     * @param high the front left corner at the top
     */
    public record Box(Place low, Place high) {}

    /**
     * What counts on one version of a vehicle.
     *
     * @param numbers the fields of the number
     * @param seats the cushions and the backrests that a dye from outside can reach
     * @param walls the parts of the body that hide a seat or a number behind them
     */
    public record Shape(List<Plate> numbers, List<Box> seats, List<Box> walls) {
        /** Copies the lists. */
        public Shape {
            numbers = List.copyOf(numbers);
            seats = List.copyOf(seats);
            walls = List.copyOf(walls);
        }
    }

    /**
     * Returns what a look ray meets first. Of a number and a seat on the ray the nearer one wins,
     * and a wall before both hides them.
     *
     * @param shape the fields of the vehicle
     * @param eye the eye: forward, left and up in the frame of the body
     * @param look the direction of the view in the same frame, of any length
     */
    public static Target first(Shape shape, double[] eye, double[] look) {
        double number = NEVER;
        for (Plate plate : shape.numbers()) {
            number = Math.min(number, distance(plate, eye, look));
        }
        double seat = nearest(shape.seats(), eye, look);

        double target = Math.min(number, seat);
        if (target == NEVER || nearest(shape.walls(), eye, look) < target) {
            return Target.NONE;
        }
        return number <= seat ? Target.NUMBER : Target.SEATS;
    }

    /**
     * Returns how many lengths of the look the ray goes to a seat, or infinity when it meets none
     * or something of the vehicle hides it.
     *
     * @param shape the fields of the vehicle
     * @param eye the eye: forward, left and up in the frame of the body
     * @param look the direction of the view in the same frame, of any length
     */
    public static double distanceToSeat(Shape shape, double[] eye, double[] look) {
        return first(shape, eye, look) == Target.SEATS ? nearest(shape.seats(), eye, look) : NEVER;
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

    /** Returns how many lengths of the look the ray goes to a field, or {@link #NEVER}. */
    private static double distance(Plate plate, double[] eye, double[] look) {
        Place length = plate.halfLength();
        Place width = plate.halfWidth();
        // The direction out of the body.
        Place out =
                new Place(
                        length.left() * width.up() - length.up() * width.left(),
                        length.up() * width.forward() - length.forward() * width.up(),
                        length.forward() * width.left() - length.left() * width.forward());
        Place toMiddle =
                new Place(
                        plate.middle().forward() - eye[FORWARD],
                        plate.middle().left() - eye[LEFT],
                        plate.middle().up() - eye[UP]);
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
                Math.abs(dot(fromMiddle, length)) <= dot(length, length)
                        && Math.abs(dot(fromMiddle, width)) <= dot(width, width);
        return inside ? distance : NEVER;
    }

    private static double dot(Place a, Place b) {
        return a.forward() * b.forward() + a.left() * b.left() + a.up() * b.up();
    }

    private static double nearest(List<Box> boxes, double[] eye, double[] look) {
        double nearest = NEVER;
        for (Box box : boxes) {
            nearest = Math.min(nearest, distance(box, eye, look));
        }
        return nearest;
    }

    /**
     * Returns how many lengths of the look the ray goes to a box, 0 from inside it, or {@link
     * #NEVER}.
     */
    private static double distance(Box box, double[] eye, double[] look) {
        double[] low = {box.low().forward(), box.low().left(), box.low().up()};
        double[] high = {box.high().forward(), box.high().left(), box.high().up()};
        double enters = 0.0;
        double leaves = NEVER;
        for (int axis = FORWARD; axis <= UP; axis++) {
            if (look[axis] == 0.0) {
                if (eye[axis] < low[axis] || eye[axis] > high[axis]) {
                    return NEVER;
                }
                continue;
            }
            double toLow = (low[axis] - eye[axis]) / look[axis];
            double toHigh = (high[axis] - eye[axis]) / look[axis];
            enters = Math.max(enters, Math.min(toLow, toHigh));
            leaves = Math.min(leaves, Math.max(toLow, toHigh));
        }
        return enters <= leaves ? enters : NEVER;
    }
}
