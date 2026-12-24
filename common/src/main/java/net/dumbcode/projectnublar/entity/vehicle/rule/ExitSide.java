package net.dumbcode.projectnublar.entity.vehicle.rule;

import java.util.function.Predicate;

/**
 * Where a rider stands after he got out: on his own side of the vehicle, else on the next side that
 * has room. The numbers are in the vehicle's own frame, in blocks ahead of its place and to the
 * left of it.
 */
public enum ExitSide {
    /** Beside the vehicle on the left. */
    LEFT,
    /** Beside the vehicle on the right. */
    RIGHT,
    /** Behind the tail. */
    TAIL,
    /** Ahead of the nose. */
    NOSE,
    /** On top of the vehicle, for one who has no room anywhere else. */
    TOP;

    /** The way from the outline of the model to the middle of the rider. */
    private static final double BESIDE_BLOCKS = 0.5;

    /** Two boxes that touch exactly would count as one inside the other. */
    private static final double GAP_BLOCKS = 0.05;

    /**
     * What a rider must be clear of: the outline of the model, and the solid boxes of the body. The
     * boxes do not turn with the vehicle, so at a slant their corners stand out.
     *
     * @param nose the nose of the model, in blocks ahead of the vehicle's place
     * @param tail its tail, in blocks ahead of the vehicle's place; below 0
     * @param halfWidth half of the width of the model
     * @param foremost the middle of the first box, in blocks ahead of the vehicle's place
     * @param rearmost the middle of the last box, in blocks ahead of the vehicle's place
     * @param outermost the middle of the outer boxes, in blocks to the side
     * @param halfBox half of the width of the largest box
     */
    public record Body(
            double nose,
            double tail,
            double halfWidth,
            double foremost,
            double rearmost,
            double outermost,
            double halfBox) {}

    /**
     * Returns the side on which a rider gets out.
     *
     * @param seatLeft how far to the left his seat is; a seat in the middle counts as a left one
     * @param hasRoom answers for each side but {@link #TOP} whether he can stand there
     * @return the first side with room: his own, the other one, behind the tail, ahead of the nose;
     *     {@link #TOP} when none has
     */
    public static ExitSide choose(double seatLeft, Predicate<ExitSide> hasRoom) {
        ExitSide own = seatLeft < 0.0 ? RIGHT : LEFT;
        if (hasRoom.test(own)) {
            return own;
        }
        ExitSide other = own == LEFT ? RIGHT : LEFT;
        if (hasRoom.test(other)) {
            return other;
        }
        if (hasRoom.test(TAIL)) {
            return TAIL;
        }
        return hasRoom.test(NOSE) ? NOSE : TOP;
    }

    /**
     * Returns how far ahead of the vehicle's place he stands.
     *
     * @param seatForward how far ahead his seat is
     * @param body the vehicle
     * @param halfRider half of the width of the rider
     * @param yawDegrees the yaw of the vehicle
     */
    public double forward(double seatForward, Body body, double halfRider, double yawDegrees) {
        double clear = clearance(body, halfRider, yawDegrees);
        return switch (this) {
            case LEFT, RIGHT -> seatForward;
            case TAIL -> Math.min(body.tail() - BESIDE_BLOCKS, body.rearmost() - clear);
            case NOSE -> Math.max(body.nose() + BESIDE_BLOCKS, body.foremost() + clear);
            case TOP -> 0.0;
        };
    }

    /**
     * Returns how far to the left of the vehicle's place he stands; below 0 on the right.
     *
     * @param body the vehicle
     * @param halfRider half of the width of the rider
     * @param yawDegrees the yaw of the vehicle
     */
    public double left(Body body, double halfRider, double yawDegrees) {
        double side =
                Math.max(
                        body.halfWidth() + BESIDE_BLOCKS,
                        body.outermost() + clearance(body, halfRider, yawDegrees));
        return switch (this) {
            case LEFT -> side;
            case RIGHT -> -side;
            case TAIL, NOSE, TOP -> 0.0;
        };
    }

    /**
     * Returns how far from the middle of a box he must stay, so that he is clear of it now and
     * while the vehicle rolls on straight ahead.
     */
    private static double clearance(Body body, double halfRider, double yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double slant = Math.abs(Math.sin(yaw)) + Math.abs(Math.cos(yaw));
        return (body.halfBox() + halfRider) * slant + GAP_BLOCKS;
    }
}
