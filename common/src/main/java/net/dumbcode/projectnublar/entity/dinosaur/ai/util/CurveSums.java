package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.minecraft.util.Mth;

/**
 * Quick sums of the way and the time of a curve, for {@link CurveLook}: it ranks its candidates by
 * them, and plays and tests only the soonest ones. A curve is a part of a circle and the straight
 * line from it to the place. While the bend grows and goes back, the body goes on by {@link
 * #easeWay}, half of it before the circle and half behind it.
 *
 * <p>Pure numbers in the units of {@link CurveStep}. One object holds the results of the last sum,
 * so that a look with some thousand sums makes no objects.
 */
final class CurveSums {

    /** The bend grows from straight to full over this share of the radius (design, "Turn"). */
    private static final double EASE_RADII = 0.4;

    /** Nearer to the middle of its circle than this share of the radius a body cannot come. */
    private static final double INSIDE_SHARE = 0.95;

    /** A curve can end this far beside its place, in blocks ({@link CurveStep#isAtEnd}). */
    private static final double END_BLOCKS = 0.25;

    /** To a place in this small angle ahead the body goes straight, in radians (a guess). */
    private static final double STRAIGHT = 0.05;

    private static final double FULL_CIRCLE = Math.PI * 2;

    /** The most turn of a curve to its side ({@link CurveStep}), a little less for its easing. */
    private static final double MOST_LONG_TURN = Math.toRadians(260);

    private double turnWay;
    private double straightWay;
    private double turn;

    /** Returns the way on which the bend grows to that of a circle, in blocks. */
    static double easeWay(double circle, double radius) {
        return EASE_RADII * radius * radius / circle;
    }

    /**
     * Whether a place lies well inside the circle that a body with no bend goes into at a steady
     * speed. No curve gets there.
     *
     * @param ahead how far the place is ahead of the body, in blocks
     * @param aside how far it is beside it, to any side, in blocks
     * @param circle the radius of the tightest circle at that speed, in blocks
     * @param easeWay the way on which the bend grows, in blocks
     */
    static boolean isInsideTheCircle(double ahead, double aside, double circle, double easeWay) {
        return blocksInside(ahead, aside, circle, easeWay)
                > (1 - INSIDE_SHARE) * circle + END_BLOCKS;
    }

    /**
     * Returns how deep a place lies inside the tightest circle of a body, in blocks; below 0 for
     * one outside of it. The parameters are those of {@link #isInsideTheCircle}.
     */
    static double blocksInside(double ahead, double aside, double circle, double easeWay) {
        // While the bend grows the body goes on, so the circle lies half of that way ahead.
        return circle - Mth.length(ahead - easeWay / 2, Math.abs(aside) - circle);
    }

    /**
     * Whether a body may have the room to come onto a line up to a place. The sums do not know the
     * line, and the play of a curve that never gets onto it is long. This bound takes two parts of
     * the smallest circle with no easing, so it refuses no curve that there is.
     *
     * @param along how far the place is ahead, along the line, in blocks
     * @param right how far the line lies to the right of the body, in blocks; below 0 to its left
     * @param heading the yaw of the body less that of the line, in radians
     * @param circle the radius of the circle, in blocks
     */
    static boolean canLineUp(double along, double right, double heading, double circle) {
        double away = Math.copySign(1, right) * Math.IEEEremainder(heading, FULL_CIRCLE);
        double share = Math.max(0, Math.abs(right) - END_BLOCKS) / circle;
        double cos = Math.cos(away);
        // Too near to the line for its heading, it goes over it and comes back.
        boolean isOver = away > 0 && share < 1 - cos;
        double angle = Math.acos(Math.clamp((1 + cos + (isOver ? share : -share)) / 2, -1, 1));
        double side = isOver ? 1 : -1;
        double needed = circle * (2 * Math.sin(angle) + side * Math.sin(away));
        return along >= needed - END_BLOCKS && 2 * angle + side * away <= MOST_LONG_TURN;
    }

    /**
     * Sums up the curve to a place: {@link #turnWay}, {@link #straightWay} and {@link #turn}.
     *
     * @param ahead how far the place is ahead of the body, in blocks
     * @param right how far it is to its right, in blocks; below 0 to its left
     * @param circle the radius of the circle, in blocks
     * @param easeWay the way on which the bend grows, in blocks
     * @return false when the place lies inside the circle, so that no curve leads there
     */
    boolean curveTo(double ahead, double right, double circle, double easeWay) {
        double aside = Math.abs(right);
        if (aside <= STRAIGHT * ahead) {
            this.turn = Angles.atan2(right, ahead);
            this.turnWay = 0;
            this.straightWay = Mth.length(ahead, aside);
            return true;
        }
        if (isInsideTheCircle(ahead, right, circle, easeWay)) {
            return false;
        }
        this.sumUp(ahead, aside, circle, easeWay);
        this.turn = Math.copySign(this.turn, right);
        return true;
    }

    /**
     * As {@link #curveTo}, for the long way round to a place beside the body or behind it: the turn
     * begins to the other side.
     *
     * @return false when no curve of three quarters of a circle at most leads there that way
     */
    boolean longWayTo(double ahead, double right, double circle, double easeWay) {
        this.sumUp(ahead, -Math.abs(right), circle, easeWay);
        if (ahead > 0 || this.turn > MOST_LONG_TURN) {
            return false;
        }
        this.turn = Math.copySign(this.turn, -right);
        return true;
    }

    /** Sums up a curve that turns to one side; {@code aside} is below 0 on its other side. */
    private void sumUp(double ahead, double aside, double circle, double easeWay) {
        double onward = ahead - easeWay / 2;
        double toMiddle = Mth.length(onward, circle - aside);
        double straight = Math.sqrt(Math.max(0, toMiddle * toMiddle - circle * circle));
        double angle = Angles.atan2(onward, circle - aside) - Angles.atan2(straight, circle);
        // The rounding of a small angle is no whole circle.
        angle = angle < -STRAIGHT ? angle + FULL_CIRCLE : Math.max(0, angle);
        this.turn = angle;
        this.turnWay = Math.min(easeWay, angle * circle) + angle * circle;
        this.straightWay = Math.max(0, straight + easeWay / 2 - Math.min(easeWay, angle * circle));
    }

    /** Returns the way of the turn with its easing, in blocks. */
    double turnWay() {
        return this.turnWay;
    }

    /** Returns the straight way behind the turn, in blocks. */
    double straightWay() {
        return this.straightWay;
    }

    /** Returns by how much the body turns, in radians; above 0 to the right. */
    double turn() {
        return this.turn;
    }

    /**
     * Returns the ticks for a straight way, with speeding up and braking.
     *
     * @param way the way, in blocks, not shorter than the braking from the first speed to the last
     * @param from the speed at its start, in blocks per tick
     * @param wanted the most speed on it, in blocks per tick
     * @param to the speed at its end, in blocks per tick
     * @param limits what the body can do
     */
    static double straightTicks(double way, double from, double wanted, double to, Limits limits) {
        return straightTicks(way, from, wanted, to, limits.speedUp(), limits.brake());
    }

    /**
     * Returns the ticks for a way straight back, from a stand to a stand.
     *
     * @param way the way, in blocks, above 0
     * @param wanted the most speed on it, in blocks per tick, above 0
     * @param limits what the body can do
     */
    static double straightBackTicks(double way, double wanted, Limits limits) {
        return straightTicks(way, 0, wanted, 0, limits.backSpeedUp(), limits.backBrake());
    }

    private static double straightTicks(
            double way, double from, double wanted, double to, double up, double brake) {
        double reached = Math.sqrt(from * from + 2 * up * way);
        if (reached <= to) {
            return (reached - from) / up;
        }
        // The speed at which the speeding up and the braking just fill the way.
        double top =
                Math.sqrt(
                        (2 * way * up * brake + from * from * brake + to * to * up) / (up + brake));
        double most = Math.min(top, Math.max(wanted, Math.max(from, to)));
        double changes =
                (most * most - from * from) / (2 * up) + (most * most - to * to) / (2 * brake);
        return (most - from) / up + (most - to) / brake + Math.max(0, way - changes) / most;
    }

    /** Returns the way in which a body brakes from one speed to a lower one, in blocks. */
    static double brakeWay(double from, double to, Limits limits) {
        return from <= to ? 0 : (from * from - to * to) / (2 * limits.brake()) + from;
    }
}
