package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * How an animal gathers speed and slows down (D525): a Gallimimus is at its pace almost at once, a
 * Brachiosaurus needs 30 ticks, and each brakes in two thirds of its time. One per animal, held by
 * its {@link HerdMoveControl}, which asks it once per tick for the speed of that tick.
 *
 * <p>All speeds are ground speeds, in blocks per tick ({@link GroundSpeed}).
 *
 * <ul>
 *   <li><b>Up:</b> from rest an animal reaches any speed in its acceleration ticks.
 *   <li><b>Down:</b> it comes to rest in its braking ticks. The step is a share of the speed at
 *       which the braking began. A share of the speed of each tick would never reach rest.
 *   <li><b>Roll-out:</b> an animal whose goal is gone brakes by the same step along its heading. It
 *       ends at once at an edge, at a hazard and at the edge of its home ({@link #mayRollOn}).
 *   <li><b>Beside its prey</b> a hunter does not roll out: it runs on as fast as the prey ({@link
 *       #speedBesidePrey}).
 * </ul>
 *
 * <p>The server thread only.
 */
final class SpeedStep {
    /** Speeds this close are equal: the rounding error of a sum of steps. */
    private static final double SAME_SPEED = 1.0E-9;

    /**
     * Prey this far beyond the reach of a bite is still beside the hunter, in blocks: as far as a
     * bite that has started still lands ({@code BiteAttack}).
     */
    private static final double BESIDE_PREY_BLOCKS = 1.0;

    /** The speed that the last tick asked for. */
    private double speed;

    /** The speed at which the braking began that goes on now; 0 for none. */
    private double brakingFrom;

    private boolean isExempt;

    /** Whether the animal follows an attack target at a run that its stamina does not end. */
    private boolean runsInChase;

    /** Whether the last tick kept the animal beside its prey ({@link #speedBesidePrey}). */
    private boolean runsBesidePrey;

    // The step. Pure.

    /**
     * Returns the ground speed of this tick: one step nearer to the wanted one.
     *
     * @param wanted the wanted speed; 0 to stop
     * @param accelerationTicks the ticks from rest to any speed, 1 or more
     * @param brakingTicks the ticks from any speed to rest, 1 or more
     */
    double next(double wanted, int accelerationTicks, int brakingTicks) {
        if (this.isExempt || Math.abs(wanted - this.speed) <= SAME_SPEED) {
            this.speed = wanted;
            this.brakingFrom = 0;
        } else if (wanted > this.speed) {
            this.speed = Math.min(wanted, this.speed + wanted / accelerationTicks);
            this.brakingFrom = 0;
        } else {
            if (this.brakingFrom == 0) {
                this.brakingFrom = this.speed;
            }
            this.speed = Math.max(wanted, this.speed - this.brakingFrom / brakingTicks);
        }
        return this.speed;
    }

    /**
     * The guard stopped the body in this tick, and that is not smoothed. The next step starts from
     * the speed that the body still has.
     *
     * @param realSpeed how far the body still moves in this tick, 0 or more
     */
    void stoppedByGuard(double realSpeed) {
        this.speed = realSpeed;
        this.brakingFrom = 0;
        this.runsBesidePrey = false;
    }

    /** Returns whether the last tick asked for a speed: the animal walks, runs or rolls out. */
    boolean isMoving() {
        return this.speed > SAME_SPEED;
    }

    /**
     * Returns whether the last tick kept a hunter beside prey that runs from it. It has no path
     * then, but it moves itself, so the run costs stamina. A roll-out costs none.
     */
    boolean runsBesidePrey() {
        return this.runsBesidePrey;
    }

    /**
     * Lets a move with its own timing, such as a charge or a pounce, take each wanted speed at
     * once. When the exemption ends, the step goes on from the speed at that time.
     */
    void setExempt(boolean exempt) {
        this.isExempt = exempt;
    }

    // The step of one animal.

    /**
     * Returns the speed modifier of this tick: the wanted one, lowered by the stamina ({@link
     * RunGait#allowedPace}) but not below the slowest walk of the animal, one step nearer. A
     * swimmer gets the wanted one: the ground speed does not hold in water, and its sprint has a
     * ramp and a stamina rule of its own ({@code SwimEffort}). Call it once per tick, before
     * vanilla moves the body.
     *
     * @param animal the animal
     * @param wantedModifier the wanted speed modifier; 0 to stop, also when the goal is gone
     */
    double nextModifier(Dinosaur animal, double wantedModifier) {
        double attribute = animal.getAttributeValue(Attributes.MOVEMENT_SPEED);
        boolean hasGoal = wantedModifier > 0;
        double besidePrey = hasGoal ? 0 : speedBesidePrey(animal);
        double pace = hasGoal ? wantedModifier : GroundSpeed.modifierFor(besidePrey, attribute);
        double allowed = this.allowedPace(animal, pace, attribute);
        if (animal.waterMode() == Mode.SWIM) {
            this.followBody(animal);
            return wantedModifier;
        }
        double wanted = GroundSpeed.groundSpeed(allowed, attribute);
        double now =
                this.next(
                        wanted, BodyMass.accelerationTicks(animal), BodyMass.brakingTicks(animal));
        this.runsBesidePrey = besidePrey > 0;
        if (!hasGoal && now > 0 && !mayRollOn(animal, now)) {
            return this.stop();
        }
        return now == wanted ? allowed : GroundSpeed.modifierFor(now, attribute);
    }

    /**
     * Returns how fast a hunter with no path runs on along its heading, in blocks per tick; 0 for
     * any other animal. While the prey is in reach the brain takes the walk away, also when the
     * prey runs. A bite takes 20 ticks, and a hunter that braked in that time missed a player who
     * walked away.
     */
    private static double speedBesidePrey(Dinosaur animal) {
        LivingEntity prey = preyBeside(animal);
        if (prey == null) {
            return 0;
        }
        Vec3 way = prey.position().subtract(animal.position());
        return speedBeside(way, prey.getKnownSpeed(), heading(animal), animal.runBlocksPerTick());
    }

    /**
     * Returns the attack target of a hunter with no path that is in the reach of its bite, or a
     * little beyond it; {@code null} for none.
     */
    static @Nullable LivingEntity preyBeside(Dinosaur animal) {
        LivingEntity prey = animal.getTarget();
        return prey != null
                        && !animal.getNavigation().isInProgress()
                        && animal.isWithinBiteReach(prey, BESIDE_PREY_BLOCKS)
                ? prey
                : null;
    }

    /**
     * Returns the speed with which a hunter keeps its place behind prey that runs from it: that of
     * the prey along the heading of the hunter, at most the run of the hunter. 0 for prey that
     * stands, comes nearer or is behind the hunter, and for a speed below the slowest walk.
     *
     * @param way the way from the hunter to its prey
     * @param preySpeed how far the prey moved in the last tick, in blocks
     * @param heading the heading of the hunter, of length 1
     * @param run the run of the hunter, in blocks per tick
     */
    static double speedBeside(Vec3 way, Vec3 preySpeed, Vec3 heading, double run) {
        double along = preySpeed.dot(heading);
        boolean runsAhead = way.dot(heading) > 0 && along >= GroundSpeed.MIN_WALK_BLOCKS_PER_TICK;
        return runsAhead ? Math.min(along, run) : 0;
    }

    private double allowedPace(Dinosaur animal, double wantedModifier, double attribute) {
        double stamina =
                DinoNeedsUtils.getCurrentStamina(animal) / DinoNeedsUtils.getMaxStamina(animal);
        this.runsInChase =
                RunGait.runsInChase(this.runsInChase, animal.getTarget() != null, stamina);
        double allowed = RunGait.allowedPace(wantedModifier, stamina, this.runsInChase);
        // The slowest walk of a slow animal has a high modifier, and it is no run.
        return Math.max(allowed, Math.min(wantedModifier, GroundSpeed.minWalkModifier(attribute)));
    }

    /**
     * Ends the move at once: the animal sits or lies down.
     *
     * @return the speed modifier of this tick, 0
     */
    double stop() {
        this.stoppedByGuard(0);
        return 0;
    }

    /** After the guard of a tick: takes over the speed of a body that it stopped. */
    void afterGuard(Dinosaur animal) {
        if (this.isMoving() && animal.zza <= 0F) {
            this.followBody(animal);
        }
    }

    /**
     * Takes over the speed of a body that something else moves or stops in this tick, such as a
     * jump, a reverse, the water or the edge of its home.
     */
    void followBody(Dinosaur animal) {
        this.stoppedByGuard(speedAhead(animal));
    }

    /** How far the body moves along its heading in this tick when nothing pushes it. */
    private static double speedAhead(Dinosaur animal) {
        Vec3 motion = animal.getDeltaMovement();
        return Math.max(0, motion.horizontal().dot(heading(animal)));
    }

    private static Vec3 heading(Dinosaur animal) {
        return Vec3.directionFromRotation(0, animal.getYRot());
    }

    /**
     * Whether a body with no goal may take one more step along its heading. The step and the glide
     * after it must end on ground, inside the home of a lone lab hatchling, and in no hazard that
     * is new to the body ({@link BlockReads#entersHazard}). So the roll-out ends in time: the glide
     * alone, the 1.2 times of its last move that friction leaves, was part of the test one tick
     * before.
     *
     * @param speed the ground speed of this tick
     */
    private static boolean mayRollOn(Dinosaur animal, double speed) {
        double glide = speedAhead(animal) / (1 - GroundSpeed.VELOCITY_KEPT) + speed;
        Vec3 way = heading(animal).scale(glide);
        Level level = animal.level();
        BlockFilter filter = animal.blockFilter();
        AABB body = animal.getBoundingBox();
        AABB ahead = body.move(way);
        return BlockReads.fullSupport(level, ahead, filter)
                && !BlockReads.entersHazard(level, body, ahead, filter)
                && !LabHatchling.blocksMove(animal, animal.getX() + way.x, animal.getZ() + way.z);
    }
}
