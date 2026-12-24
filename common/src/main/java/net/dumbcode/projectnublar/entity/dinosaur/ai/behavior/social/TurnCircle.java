package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.minecraft.world.phys.Vec3;

/**
 * How far one animal turns in one tick at its speed (D1100, D1111). An animal walks its turns: a
 * body that moves {@code v} blocks and turns {@code w} radians per tick walks a circle with the
 * radius {@code v / w}. No animal spins on the spot (ruling of the lead, 2026-12-24). Pure.
 *
 * <ul>
 *   <li><b>On the spot</b> it turns at its slow rate, with small steps ({@link #slowTurnDegrees}).
 *       A nimble species, whose curve at the walk is tighter than that rate gives, turns there as
 *       fast as at its walk.
 *   <li><b>At its walk</b> it keeps the curve of its species, or turns at its slow rate. One that
 *       wants to go faster turns quicker there, up to its top rate for a run ({@link #withEffort}):
 *       no chase and no herd gets slower. The slower it moves, the less of that is left: a hunter
 *       that stands turns slowly too.
 *   <li><b>At its run</b> it keeps the circle of its species, so a player can step aside.
 * </ul>
 *
 * Between two of these speeds the rate changes in a straight line. A faster animal never walks a
 * tighter circle than a slower one, but for a species with no circle at the run.
 *
 * @param walkSpeed its walk, in blocks per tick
 * @param runSpeed its run, in blocks per tick
 * @param runRadius the radius of its smallest circle at the run, in blocks; 0 for no limit
 * @param walkRadius the radius of its curve at the walk, in blocks; 0 for that of its slow rate
 * @param topRate the most that it ever turns, in degrees per tick
 * @param slowRate its turn on the spot, in degrees per tick, at most the top rate
 * @param effort how far the speed that it wants is above its walk: 0 for a walk, 1 for its run
 */
public record TurnCircle(
        double walkSpeed,
        double runSpeed,
        double runRadius,
        double walkRadius,
        double topRate,
        double slowRate,
        double effort) {
    /** An animal with this effort or more runs. */
    private static final double RUNS = 0.5;

    /**
     * An animal of this length, nose to tail, turns on the spot at its top rate; a longer one turns
     * slower in proportion, so the tips of all tails move equally fast. In blocks. Start value for
     * the playtest: with it an adult Brachiosaurus takes 4 seconds for a half turn.
     */
    private static final double TOP_RATE_BODY_BLOCKS = 2.6;

    /**
     * Returns how far an animal turns on the spot in one tick, in degrees.
     *
     * @param topRate the most that it ever turns, in degrees per tick
     * @param bodyBlocks its length from the nose to the tip of the tail, in blocks
     */
    public static double slowTurnDegrees(double topRate, double bodyBlocks) {
        return bodyBlocks <= TOP_RATE_BODY_BLOCKS
                ? topRate
                : topRate * TOP_RATE_BODY_BLOCKS / bodyBlocks;
    }

    /**
     * Returns how far a wanted speed is above the walk of an animal: 0 up to its walk, 1 from its
     * run on.
     */
    public static double effort(double wantedSpeed, double walkSpeed, double runSpeed) {
        return runSpeed <= walkSpeed
                ? 0
                : Math.clamp((wantedSpeed - walkSpeed) / (runSpeed - walkSpeed), 0.0, 1.0);
    }

    /**
     * Returns the way from the start of a curve to a point on it.
     *
     * @param yaw the yaw of the animal at the start, in degrees
     * @param turned how far it has turned at the point, in degrees; below 0 to its left
     * @param radius the radius of the curve, in blocks
     */
    public static Vec3 wayOnCurve(double yaw, double turned, double radius) {
        double from = Math.toRadians(yaw);
        double to = Math.toRadians(yaw + turned);
        double side = Math.signum(turned) * radius;
        return new Vec3(
                side * (Math.cos(to) - Math.cos(from)), 0, side * (Math.sin(to) - Math.sin(from)));
    }

    /**
     * Returns the circle of the animal while it wants a speed. A species whose file asks for a
     * wider curve than its length gives, such as the Brachiosaurus, keeps that curve at each speed
     * but in a hunt: also when it catches up with its herd.
     *
     * @param wantedSpeed the speed that its walk asks for, in blocks per tick
     * @param hunts whether it has an attack target
     */
    public TurnCircle withEffort(double wantedSpeed, boolean hunts) {
        boolean isWide =
                this.walkRadius > 0
                        && Math.toDegrees(this.walkSpeed / this.walkRadius) < this.slowRate;
        if (isWide && !hunts) {
            return this;
        }
        return new TurnCircle(
                this.walkSpeed,
                this.runSpeed,
                this.runRadius,
                this.walkRadius,
                this.topRate,
                this.slowRate,
                effort(wantedSpeed, this.walkSpeed, this.runSpeed));
    }

    /** Whether the animal wants to run, and not only to walk a little faster. */
    boolean isRunning() {
        return this.effort >= RUNS;
    }

    /**
     * Returns the most that the animal turns in one tick, in degrees.
     *
     * @param groundSpeed how fast it moves now, in blocks per tick
     */
    public double turnDegrees(double groundSpeed) {
        double atWalk = this.degreesAtWalk();
        if (groundSpeed <= this.walkSpeed) {
            double share = this.walkSpeed > 0 ? groundSpeed / this.walkSpeed : 1;
            double onSpot = Math.max(this.slowRate, this.degreesOnCurve());
            return onSpot + share * (atWalk - onSpot);
        }
        if (groundSpeed >= this.runSpeed) {
            return this.onRunCircle(groundSpeed);
        }
        double share = (groundSpeed - this.walkSpeed) / (this.runSpeed - this.walkSpeed);
        return atWalk + share * (this.onRunCircle(this.runSpeed) - atWalk);
    }

    private double degreesAtWalk() {
        // The curve of the walk is no wider than the circle of the run.
        double least = this.runRadius > 0 ? this.onRunCircle(this.walkSpeed) : 0;
        double calm = Math.max(this.degreesOnCurve(), least);
        return calm + this.effort * (this.topRate - calm);
    }

    /**
     * The turn at the walk on the curve of the species, or the slow rate for a species with none.
     */
    private double degreesOnCurve() {
        return this.walkRadius > 0
                ? Math.min(this.topRate, Math.toDegrees(this.walkSpeed / this.walkRadius))
                : this.slowRate;
    }

    private double onRunCircle(double groundSpeed) {
        return this.runRadius <= 0
                ? this.topRate
                : Math.min(this.topRate, Math.toDegrees(groundSpeed / this.runRadius));
    }

    /**
     * Returns the radius of the smallest circle that the animal walks at a speed, in blocks. It
     * rises with the speed, from 0 for an animal that stands.
     *
     * @param groundSpeed how fast it moves, in blocks per tick
     */
    public double radiusBlocks(double groundSpeed) {
        return groundSpeed / Math.toRadians(this.turnDegrees(groundSpeed));
    }
}
