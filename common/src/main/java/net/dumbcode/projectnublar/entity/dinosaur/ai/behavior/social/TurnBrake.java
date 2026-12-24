package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * Slows an animal down that would else walk in a circle round the place that it goes to. Pure.
 *
 * <p>A body that moves {@code v} blocks and turns {@code w} radians per tick walks a circle with
 * the radius {@code v / w}. A place inside that circle is one that it never reaches: a
 * Tyrannosaurus on a hunt walks a circle of 1.7 blocks, and a path counts its next place as reached
 * within 0.8.
 */
public final class TurnBrake {

    private TurnBrake() {
        throw new AssertionError("No TurnBrake instances");
    }

    /**
     * Returns the speed modifier at which the body turns tightly enough to reach a place.
     *
     * <p>One circle touches the heading at the body and leads through the place; its radius is half
     * the distance, divided by the sine of the angle between them. For a place beside or behind the
     * body it is half the distance. The speed on that circle is the limit. An animal does not walk
     * slower than the slowest walk of a herd member, unless it was sent slower.
     *
     * @param modifier the wanted speed modifier
     * @param speedAttribute the animal's {@code MOVEMENT_SPEED}
     * @param maxTurnDegrees the most that the animal turns in one tick, in degrees
     * @param angleDegrees the angle between the heading and the way to the place, -180 to 180
     * @param distance the horizontal distance to the place, in blocks
     * @return the wanted modifier, or a lower one; the wanted one for a body that is at the place
     */
    public static double modifier(
            double modifier,
            double speedAttribute,
            double maxTurnDegrees,
            double angleDegrees,
            double distance) {
        if (distance == 0) {
            return modifier;
        }
        double angle = Math.toRadians(Math.min(Math.abs(angleDegrees), 90));
        double widestRadius = distance / (2 * Math.sin(angle));
        double limit = widestRadius * Math.toRadians(maxTurnDegrees);
        double speed = GroundSpeed.groundSpeed(modifier, speedAttribute);
        if (speed <= limit) {
            return modifier;
        }
        double slower = modifier * GroundSpeed.modifierFactor(limit / speed);
        return Math.max(slower, Math.min(modifier, GroundSpeed.MIN_WALK_MODIFIER));
    }

    /**
     * Returns how far a body at full speed goes on when it is told to stop one tick late: the move
     * of that tick, and then what is left of its speed after each tick on ordinary ground.
     *
     * @param modifier the speed modifier
     * @param speedAttribute the animal's {@code MOVEMENT_SPEED}
     * @return the distance, in blocks
     */
    public static double rollBlocks(double modifier, double speedAttribute) {
        return GroundSpeed.groundSpeed(modifier, speedAttribute) / (1 - GroundSpeed.VELOCITY_KEPT);
    }
}
