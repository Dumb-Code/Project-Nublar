package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

/**
 * The vanilla ground speed law and the walk-animation floor, in one place (playtest 1 fix P1). Pure.
 * <p>
 * A mob's ground speed is <b>quadratic</b> in its effective speed {@code s = modifier x MOVEMENT_SPEED}
 * (26.2, Mojang names): {@code MoveControl.tick} calls {@code Mob.setSpeed(s)}, which also sets the
 * forward input {@code zza = s}. 26.2 {@code LivingEntity.aiStep} damps the input ({@code applyInput},
 * times 0.98) before {@code serverAiStep} runs the move control, and builds the travel input after it
 * (vanilla 26.2 sources, which {@code common} compiles against: {@code LivingEntity.java} lines 3057, 3064
 * and 3103), so {@code travel} gets the full {@code s} ({@link #INPUT_DAMPING} 1.0).
 * {@code moveRelative(getFrictionInfluencedSpeed(0.6), input)} scales the input (length s, under 1 so not
 * normalised) by {@code s x 0.216 / 0.6^3 = s}. So the push per
 * tick is {@code s^2}, and after the move the horizontal velocity keeps {@link #VELOCITY_KEPT}. At steady
 * state the move per tick is {@code d = s^2 / (1 - 0.546) = 2.20 s^2}: {@code 0.138 x modifier^2} blocks
 * for a dinosaur (attribute 0.25). (1.20.1 damped the input after the AI step: {@code 0.98 s^2} per tick,
 * {@code 2.16 s^2}, 2 % slower for the same modifier.) Vanilla's {@code PathNavigation.doStuckDetection}
 * squares the speed for the same reason.
 * <p>
 * Every slow-down factor is meant for the ground speed, so the modifier takes its square root
 * ({@link #modifierFactor}). The client plays the walk animation only while the synced velocity (the stored
 * one, {@code 0.546 d}) has {@code (|vx| + |vz|) / 2 >= 0.005} ({@code DinosaurRenderer}), so a walking
 * animal is never driven below {@link #MIN_WALK_BLOCKS_PER_TICK}, whatever its own speed is
 * ({@link #minWalkModifier}); a steering member with a much lower wanted speed stands instead
 * ({@link #walkModifier}).
 */
public final class GroundSpeed {

    /** Friction of ordinary ground blocks (the vanilla default). */
    static final double BLOCK_FRICTION = 0.6D;
    /** Vanilla drag on a living entity's horizontal velocity, multiplied by the block friction on ground. */
    static final double AIR_DRAG = 0.91D;
    /** The fraction of the horizontal velocity kept after each tick on ordinary ground: 0.546. */
    static final double VELOCITY_KEPT = BLOCK_FRICTION * AIR_DRAG;
    /**
     * The share of the move control's forward input that reaches {@code travel}: all of it. 26.2
     * {@code LivingEntity.aiStep} damps the input by 0.98 ({@code applyInput}, line 3057 of the vanilla 26.2
     * sources) before {@code serverAiStep} (line 3064) sets it, and builds the travel input after that (line
     * 3103). 1.20.1 damped it after the AI step, which is where the old 0.98 here came from (Task 54).
     */
    static final double INPUT_DAMPING = 1D;
    /** Blocks per tick per unit of the effective speed squared, at steady state on ordinary ground: 2.20. */
    static final double BLOCKS_PER_SPEED_SQUARED = INPUT_DAMPING / (1D - VELOCITY_KEPT);
    /** The client's walk-animation threshold on (|vx| + |vz|) / 2 of the synced velocity ({@code DinosaurRenderer.getMotionAnimThreshold}). */
    static final double WALK_ANIMATION_VELOCITY = 0.005D;
    /**
     * The move per tick that just reaches the threshold on an axis heading, the tightest case
     * ({@code |vx| + |vz| = v}; a diagonal gives sqrt(2) more): {@code 2 x 0.005 / 0.546 = 0.0183}.
     */
    static final double WALK_ANIMATION_BLOCKS_PER_TICK = 2D * WALK_ANIMATION_VELOCITY / VELOCITY_KEPT;
    /**
     * The least modifier an animal with the attribute 0.25 or more walks at. The threshold modifier is
     * {@code sqrt(0.0183 / 2.20) / 0.25 = 0.36}; 0.45 moves 0.0279 blocks per tick, which is 1.52 times the
     * threshold on an axis heading and 2.15 times on a diagonal ({@code GroundSpeedTest}): room for the
     * velocity sync, a step up or a turn.
     */
    static final double MIN_WALK_MODIFIER = 0.45D;
    /**
     * Below this wanted modifier (a fifth of the floor's ground speed) a steering member with the attribute 0.25
     * or more stands instead of creeping. A slower animal stops at the same share of its own floor.
     */
    static final double WALK_STOP_MODIFIER = 0.2D;
    /** The attribute that {@link #MIN_WALK_MODIFIER} is tuned for. */
    private static final double TUNED_ATTRIBUTE = 0.25D;
    /** The least ground speed of a walk, for every species: 0.0279 blocks per tick. */
    public static final double MIN_WALK_BLOCKS_PER_TICK = groundSpeed(MIN_WALK_MODIFIER, TUNED_ATTRIBUTE);
    /**
     * A stored horizontal velocity (what is left after friction, {@link #storedVelocity}) above this counts as
     * moving: the walking threshold {@link HerdBodies#WALKING_SPEED} after friction, 0.0055. The slowest herd
     * walk (graze at 0.6: 0.050 blocks per tick, 0.027 stored) is well above it; a body the guard holds (its
     * velocity cut to a fifth each tick) is under it within a tick.
     */
    static final double MOVING_STORED_SPEED = storedVelocity(HerdBodies.WALKING_SPEED);

    private GroundSpeed() {
    }

    /** Steady-state blocks per tick on ordinary ground for a speed modifier and a {@code MOVEMENT_SPEED} attribute. */
    public static double groundSpeed(double modifier, double attribute) {
        double speed = modifier * attribute;
        return BLOCKS_PER_SPEED_SQUARED * speed * speed;
    }

    /**
     * Returns whether a body that moved this far in one tick walked: at the least speed of a walk or faster
     * ({@link #MIN_WALK_BLOCKS_PER_TICK}). A slower body stands, or starts or stops.
     *
     * @param dx the way along x, in blocks
     * @param dz the way along z, in blocks
     */
    public static boolean isWalk(double dx, double dz) {
        return dx * dx + dz * dz >= MIN_WALK_BLOCKS_PER_TICK * MIN_WALK_BLOCKS_PER_TICK;
    }

    /**
     * The speed modifier that moves {@code groundSpeed} blocks per tick: the inverse of {@link #groundSpeed}. 0
     * for an attribute of 0 (a strong slowness effect): no modifier moves that animal, and a division would make
     * its speed NaN.
     */
    static double modifierFor(double groundSpeed, double attribute) {
        if (attribute <= 0D) {
            return 0D;
        }
        return Math.sqrt(groundSpeed / BLOCKS_PER_SPEED_SQUARED) / attribute;
    }

    /** The factor on the modifier that scales the ground speed by {@code groundSpeedFactor}: its square root. */
    static double modifierFactor(double groundSpeedFactor) {
        return Math.sqrt(groundSpeedFactor);
    }

    /** The horizontal velocity stored (and sent to the client) after a move of {@code groundSpeed} blocks. */
    static double storedVelocity(double groundSpeed) {
        return groundSpeed * VELOCITY_KEPT;
    }

    /** Whether a stored horizontal velocity (vx, vz) is above {@link #MOVING_STORED_SPEED}: the body moves. */
    static boolean moving(double storedVx, double storedVz) {
        return storedVx * storedVx + storedVz * storedVz > MOVING_STORED_SPEED * MOVING_STORED_SPEED;
    }

    /**
     * The least modifier an animal with this {@code MOVEMENT_SPEED} walks at: {@link #MIN_WALK_MODIFIER}, or more
     * for a slow animal, so that it still moves {@link #MIN_WALK_BLOCKS_PER_TICK}.
     */
    static double minWalkModifier(double attribute) {
        return Math.max(MIN_WALK_MODIFIER, modifierFor(MIN_WALK_BLOCKS_PER_TICK, attribute));
    }

    /**
     * The modifier of a walk to a wanted position: at least {@link #minWalkModifier}. A wanted 0 (or less) stays 0:
     * navigation stops the body with it, to turn on the spot at an edge or a hazard.
     */
    static double pathModifier(double wanted, double attribute) {
        return wanted <= 0D ? 0D : Math.max(minWalkModifier(attribute), wanted);
    }

    /**
     * The modifier a steering member walks at for a wanted one: 0 (stand) under the stop share of its floor
     * ({@link #WALK_STOP_MODIFIER} to {@link #MIN_WALK_MODIFIER}), otherwise at least {@link #minWalkModifier}, so
     * the walk animation plays whenever the body moves.
     */
    static double walkModifier(double wanted, double attribute) {
        double floor = minWalkModifier(attribute);
        if (wanted < floor * WALK_STOP_MODIFIER / MIN_WALK_MODIFIER) {
            return 0D;
        }
        return Math.max(floor, wanted);
    }
}
