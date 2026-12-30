package net.dumbcode.projectnublar.entity.dinosaur.animation;

import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.RunGait;
import net.minecraft.util.Mth;

/**
 * Stand, walk or run for the leg animation, and the leg cycle rate (fix P12a). Pure; one per animal, fed once per
 * client tick.
 * <p>
 * The client sees the body's position in 3-tick pieces, so the distance moved in one tick is noisy: a late packet
 * gives a still tick, two close packets a burst, and a guard tick on the server a near stop. To keep one such tick
 * from changing the gait:
 * <ul>
 *   <li>the gait reads an exponential average of the ground speed ({@link #SMOOTHING}), and one tick counts at most
 *       {@link #MAX_GROUND_SPEED};</li>
 *   <li>a gait lasts at least {@link #HOLD_TICKS} before the next change (the first change after a long stand is
 *       free). A stand ends sooner when the body speeds up for two ticks in a row: the legs go on from the pose that
 *       shows, and do not slide until the hold ends;</li>
 *   <li>walk or run uses the {@link RunGait} hysteresis on the smoothed speed.</li>
 * </ul>
 * The leg cycle's target rate is the ground speed over the speed the clip was made for ({@link #authoredSpeed}:
 * the species' measured stride, Task 45), clamped, so the planted feet keep pace with the ground. It reads the move of
 * the tick itself and no average: the game draws that move over the tick, and the feet must not slide on it (D525).
 * The walk and the run each have their own stride, so the walk and the run target different step rates at the same
 * ground speed (a Brachiosaurus at the run switch: 12 % fewer steps per tick in the run).
 * <p>
 * <b>No foot slides in a start or a stop</b> (F2.2): a walk begins with the first tick on which the body speeds up
 * ({@link #STARTING_SPEED}), not when the average reaches a walk. In a start the legs take the target rate on every
 * tick, and in a stop also at a switch between walk and run. A light animal reaches its run while the hold still plays
 * the walk clip, so that clip then steps as fast as the ground asks for ({@link #MAX_HELD_WALK_RATE}).
 * <p>
 * Else the step rate does not jump at a switch between walk and run (Task 52): on that tick the legs keep the step rate
 * (cycles per tick) of the gait before, which is the rate times the new cycle over the old cycle, as on 1.20.1. On the
 * following ticks it moves toward the target, by at most {@link #RATE_STEP_AFTER_SWITCH} on the first, twice that on
 * the second, and so on until it is there; on a tick with no switch before it by at most {@link #MAX_RATE_STEP}. So the
 * step rate changes smoothly over 3 to 5 ticks. A carried rate can lie outside the clamp for those few ticks; the
 * target never does.
 * <p>
 * <b>Back steps</b> ({@link #backTick}): while the server walks an animal backward, the gait reads the way of the tick
 * against the facing of the body, and no average. The animal steps back ({@link Gait#BACK}), or it stands while its body
 * is slower than {@link #MOVING_SPEED}. It never walks forward then.
 * <p>
 * The limit only softens the rate; it does not protect the leg phase. GeckoLib 5 adds each frame's time times the
 * speed to the clip's time ({@code AnimationController.checkControllerState}, 5.5.8 source), so a change of the
 * speed never moves the leg phase. (GeckoLib 4 played a cycle at the speed times the ticks since its start, so there a
 * change also moved the phase, and 1.20.1 limited the change for that reason.)
 */
public final class MovementGait {
    /** Weight of the newest tick in the exponential average of the ground speed (time constant about 3 ticks). */
    public static final double SMOOTHING = 0.3D;
    /**
     * A smoothed ground speed (blocks per tick) at or above this is a walk: under the steering floor (modifier 0.45,
     * 0.028 blocks per tick) and above GeckoLib's old walk threshold for a body on an axis heading (0.018).
     */
    public static final double MOVING_SPEED = 0.015D;
    /**
     * The same limit for an animal that swims ({@link #swimTick}). Its slowest stroke, at the steering floor, moves
     * it 0.0113 blocks per tick (vanilla's water: a tenth of the speed), under the limit of a walk. This is about a
     * third of that, so a stroke that the body misses does not end the swim clip. It is above 0.003, the motion that
     * vanilla takes for none, so an animal that floats still does not paddle.
     */
    public static final double SWIMMING_SPEED = 0.004D;
    /**
     * A body that speeds up walks from this ground speed on (blocks per tick), the motion that vanilla takes for none.
     * The average needs 3 ticks to reach {@link #MOVING_SPEED} for a Gallimimus and 13 for a Brachiosaurus: they slid
     * by 0.06 and 0.1 blocks on still legs.
     */
    static final double STARTING_SPEED = 0.003D;
    /** A body speeds up while it is faster than its average ({@link #SMOOTHING}) by this factor. */
    private static final double SPEEDING_UP_FACTOR = 1.1D;
    /**
     * A gait plays at least this many ticks before it changes. It is longer than the movement
     * controller's transition ticks ({@link DinoAnimator#MOVEMENT_TRANSITION_TICKS}, 5), so a
     * change of gait is over before the next one begins. Only a walk from a stand eases in for
     * longer ({@link Stance#blendTicks}). A change inside a blend goes on from the pose shown
     * ({@link RestartableAnimationController}).
     */
    public static final int HOLD_TICKS = 8;
    /**
     * Clamp of the leg cycle rate, as a multiple of the rate the animation was made for. The floor is low because a
     * long-stride walk is made for a fast ground speed: the Velociraptor's first walk clip played at about 0.25 when it
     * grazed (modifier 0.6), so a floor of 0.5 made its feet twice as fast as the ground. It is lower than any steady
     * walk needs, for the last ticks of a stop: a Tyrannosaurus that comes to rest plays 0.02 there. It is not 0, so a
     * body that already stands shows no legs that walk on, and GeckoLib still gets a speed.
     */
    public static final double MIN_ANIMATION_SPEED = 0.01D;
    public static final double MAX_ANIMATION_SPEED = 2.0D;
    /**
     * The clamp of a walk clip that the hold ({@link #HOLD_TICKS}) keeps on a body that already runs, for some ticks at
     * the start of a hunt or a catch-up. An adult Gallimimus needs 6.0 there, a Velociraptor 5.3: with
     * {@link #MAX_ANIMATION_SPEED} their feet slid by 2.0 and 1.3 blocks.
     */
    static final double MAX_HELD_WALK_RATE = 6.5D;
    /**
     * An animal that stood at most this many ticks ago is in its start: the 30 ticks of a Brachiosaurus and the lag of
     * the smoothed speed.
     */
    static final int START_TICKS = 40;
    /** A body that loses more than this share of its speed in a tick brakes. The heaviest loses 5 % per tick. */
    private static final double BRAKING_SHARE = 0.02D;
    /** A body makes up for a late position packet within this many ticks: two pieces of 3 ticks, and some more. */
    private static final int LATE_PACKET_TICKS = 8;
    /** A body brakes for this many ticks after a loss of speed: the client gets its place in pieces of 3 ticks. */
    private static final int BRAKING_TICKS = 3;
    /**
     * Most the leg cycle rate moves toward its target in one tick, but in a start. A starting value: the lead tunes it
     * by eye in game. A Gallimimus brakes from its walk in 4 ticks, and the client sees that in pieces of 3 ticks: its
     * legs need up to 1.5 in the first tick of a piece.
     */
    public static final double MAX_RATE_STEP = 1.5D;
    /**
     * The rate step of the first tick after a switch between walk and run; each tick after it adds as much again (Task
     * 52). A starting value: the lead tunes it by eye in game. Larger is a harder change of the step rate at the switch.
     */
    static final double RATE_STEP_AFTER_SWITCH = 0.05D;
    /**
     * Most blocks one tick counts in the average (P12a fix round 1). It was made for a chase of 0.31 blocks per tick,
     * the speed of every species before F2.1, where a burst tick moves 4/3 of that (0.41). Each species now has its own
     * run ({@code Dinosaur.runModifier}): a Velociraptor runs 0.375, and this cuts its burst ticks.
     * A longer move in one tick is a teleport or a position correction, not a step: it counts as one fast step, so a
     * standing animal walks for the hold and does not run, and the average is back down within a few ticks.
     */
    public static final double MAX_GROUND_SPEED = 0.42D;

    /** The leg animation state. */
    public enum Gait {
        IDLE,
        WALK,
        RUN,
        /** The walk clip from its end ({@link ReversedClip}), while the body goes backward. */
        BACK
    }

    /**
     * The ground the planted feet cover in one leg cycle, in blocks at render scale 1: the walk ({@code move.walk}) and
     * the run (the species' {@link AnimationChoice#RUN} clip).
     *
     * @param upright the walk on two legs of an animal that else walks on four ({@link TwoLegs}); 0 for none
     */
    public record Strides(double walk, double run, double upright) {
        /** A species with no measurement: its leg clips play at rate 1. */
        public static final Strides NOT_MEASURED = new Strides(0D, 0D);

        /** The strides of an animal with one walk. */
        public Strides(double walk, double run) {
            this(walk, run, 0D);
        }
    }

    /**
     * A leg clip as the gait reads it on one tick.
     *
     * @param authoredSpeed {@link #authoredSpeed} of the clip; 0 when not known (the clip then plays at rate 1)
     * @param cycleTicks    the clip's length in ticks; 0 or less when not known (a switch then takes the target rate)
     */
    public record LegClip(double authoredSpeed, int cycleTicks) {
        /** A clip with no known speed or length: it plays at rate 1. */
        public static final LegClip NOT_MEASURED = new LegClip(0D, 0);

        /** The clip of a stride and length at a render scale ({@link MovementGait#authoredSpeed} gives its speed). */
        public static LegClip of(double strideBlocks, double scale, int cycleTicks) {
            return new LegClip(MovementGait.authoredSpeed(strideBlocks, scale, cycleTicks), cycleTicks);
        }
    }

    private double groundSpeed;
    /** The way that a still tick owes, in blocks, and for how many ticks more it can be paid ({@link #evened}). */
    private double owedBlocks;
    private int owedTicks;
    /**
     * Whether the body sped up in the last tick. A start holds for one tick more: a late position packet gives one still
     * tick, and a heavy animal in its start is still slower than {@link #MOVING_SPEED}.
     */
    private boolean spedUp;
    /** The ground speed of this tick, which the leg rate reads. */
    private double legSpeed;
    /** For how many ticks more the body brakes ({@link #BRAKING_TICKS}). */
    private int brakingTicks;
    /** The most that the leg rate moves on this tick: lower for some ticks after a switch between walk and run. */
    private double rateStep = MAX_RATE_STEP;
    private int ticksSinceStand;
    private Gait gait = Gait.IDLE;
    private int heldTicks = HOLD_TICKS;
    private double animationSpeed = 1D;

    /**
     * The strides of the species, or of the model of its own, with the id {@code speciesId}. Measured from the species' model and clip
     * files, not seen in game (Task 15 round 2, R3): the foot contact point followed through one cycle of GeckoLib
     * 5.5.6's own evaluation of the clip at render scale 1; the stride is the mean of two estimates, the planted foot's
     * backward speed times the cycle (D1) and twice the foot's front-to-back range (D3). The comments give the clip
     * length and D1 / D3 in blocks. Starting values: the lead tunes them by eye in game.
     */
    public static Strides strides(String speciesId) {
        return switch (speciesId) {
            // move.walk 26.6 ticks: 2.90 / 3.57; run 15 ticks: 5.28 / 6.32
            case "velociraptor" -> new Strides(3.2D, 5.8D);
            // move.walk 26.6 ticks: 2.90 / 3.53; run 15 ticks: 5.34 / 6.36
            case "velociraptor_sorna" -> new Strides(3.2D, 5.8D);
            // move.walk 33.4 ticks: 4.28 / 5.28; run 25 ticks: 8.47 / 7.86
            case "tyrannosaurus_rex" -> new Strides(4.7D, 8.3D);
            // move.walk 33.4 ticks: 3.99 / 4.85; run 25 ticks: 8.96 / 8.03
            case "tyrannosaurus_rex_male" -> new Strides(4.4D, 8.5D);
            // move.walk 37.5 ticks: 2.40 / 2.96; run 15.8 ticks: 6.71 / 5.21
            case "gallimimus" -> new Strides(2.7D, 6.0D);
            // move.walk 26.7 ticks: 3.85 / 3.95; run 20 ticks: 6.11 / 5.84
            case "dilophosaurus" -> new Strides(3.9D, 6.0D);
            // move.walk 60 ticks: 1.63 / 2.17; run ("Sprint ") 18.3 ticks: 2.70 / 2.78
            case "triceratops" -> new Strides(1.9D, 2.7D);
            // move.walk 82.4 ticks: 3.03 / 3.37; run 50 ticks: 3.78 / 3.74
            case "brachiosaurus" -> new Strides(3.2D, 3.8D);
            // move.walk 80.8 ticks: 2.02 / 2.72; run 55.8 ticks: 2.22 / 3.12
            case "brachiosaurus_sorna" -> new Strides(2.4D, 2.8D);
            // move.walk 33.2 ticks: 2.45 / 2.30 (hind feet 3.06 / 2.61, front feet 1.81 / 1.98); run 25 ticks:
            // 7.29 / 5.12; move.walk_upright 33.2 ticks: 4.07 / 3.32
            case "parasaurolophus" -> new Strides(2.4D, 6.2D, 3.7D);
            default -> Strides.NOT_MEASURED;
        };
    }

    /**
     * Ground speed in blocks per tick that a leg cycle is made for: the ground the planted feet cover in one cycle at
     * render scale 1 ({@code strideBlocks}, measured per species and clip), times the animal's render scale, over the
     * clip's length. Played at this ground speed at rate 1, the planted feet stay put on the ground.
     *
     * @param strideBlocks the clip's stride per cycle at render scale 1, in blocks; 0 when not measured
     * @param scale        the animal's render scale ({@code Dinosaur.scaleFactor()})
     * @param cycleTicks   the clip's length in ticks; 0 or less when not known
     * @return the speed, or 0 when the stride or the length is not known
     */
    public static double authoredSpeed(double strideBlocks, double scale, int cycleTicks) {
        return cycleTicks > 0 ? strideBlocks * scale / cycleTicks : 0D;
    }

    /**
     * One client tick of an animal that swims: as {@link #tick}, but it moves from {@link #SWIMMING_SPEED} on.
     *
     * @param groundSpeed horizontal blocks moved on this tick
     * @param attribute   the animal's {@code MOVEMENT_SPEED} attribute
     * @param walk        the walk clip
     * @param run         the run clip, as in {@link #tick}
     */
    public void swimTick(double groundSpeed, double attribute, LegClip walk, LegClip run) {
        advance(groundSpeed, attribute, walk, run, SWIMMING_SPEED, false);
    }

    /**
     * One client tick of an animal that does not swim.
     *
     * @param groundSpeed horizontal blocks moved on this tick
     * @param attribute   the animal's {@code MOVEMENT_SPEED} attribute
     * @param walk        the walk clip
     * @param run         the run clip (the walk clip for a species that plays its walk for a run)
     */
    public void tick(double groundSpeed, double attribute, LegClip walk, LegClip run) {
        boolean speedsUp = groundSpeed >= STARTING_SPEED && groundSpeed > this.groundSpeed * SPEEDING_UP_FACTOR;
        advance(groundSpeed, attribute, walk, run, speedsUp || this.spedUp ? 0D : MOVING_SPEED,
                speedsUp && this.spedUp);
        this.spedUp = speedsUp;
    }

    /**
     * One client tick of an animal that the server walks backward ({@code Dinosaur.REVERSING}).
     *
     * @param backwardSpeed the blocks that the body moved against its facing on this tick; below 0 for a move ahead
     * @param walk          the walk clip, which the back step plays from its end
     */
    public void backTick(double backwardSpeed, LegClip walk) {
        this.legSpeed = Math.clamp(backwardSpeed, 0D, MAX_GROUND_SPEED);
        // The client draws some steps back after the flag is off. With an average that lags they look like a walk that
        // sets off.
        this.groundSpeed = Math.max(this.legSpeed, Mth.lerp(SMOOTHING, this.groundSpeed, this.legSpeed));
        this.spedUp = false;
        this.owedTicks = 0;
        this.ticksSinceStand = 0;
        this.rateStep = MAX_RATE_STEP;
        Gait now = backwardSpeed > MOVING_SPEED ? Gait.BACK : Gait.IDLE;
        this.heldTicks = now == this.gait ? Math.min(HOLD_TICKS, this.heldTicks + 1) : 0;
        this.gait = now;
        this.animationSpeed = now == Gait.BACK && walk.authoredSpeed() > 0D
                ? Math.clamp(this.legSpeed / walk.authoredSpeed(), MIN_ANIMATION_SPEED, MAX_ANIMATION_SPEED)
                : 1D;
    }

    /**
     * One client tick.
     *
     * @param movingSpeed the average ground speed from which on the body moves
     * @param walksAgain  whether the body has begun to walk again, so that a stand does not wait for its hold
     */
    private void advance(double groundSpeed, double attribute, LegClip walk, LegClip run, double movingSpeed,
            boolean walksAgain) {
        if (this.gait == Gait.BACK) {
            // The flag is off, but the client still draws the last steps back: the legs stand, and do not walk forward.
            this.gait = Gait.IDLE;
            this.heldTicks = 0;
        }
        double step = Math.min(groundSpeed, MAX_GROUND_SPEED);
        this.groundSpeed += SMOOTHING * (evened(step) - this.groundSpeed);
        this.brakingTicks = step < this.legSpeed * (1D - BRAKING_SHARE)
                ? BRAKING_TICKS
                : Math.max(0, this.brakingTicks - 1);
        this.legSpeed = step;
        Gait wanted;
        if (this.groundSpeed < movingSpeed) {
            wanted = Gait.IDLE;
        } else {
            wanted = RunGait.running(this.gait == Gait.RUN, this.groundSpeed, attribute) ? Gait.RUN : Gait.WALK;
        }
        if (this.heldTicks < HOLD_TICKS) {
            this.heldTicks++;
        }
        Gait previous = this.gait;
        boolean mayChange = this.heldTicks >= HOLD_TICKS || walksAgain && this.gait == Gait.IDLE;
        if (wanted != this.gait && mayChange) {
            this.gait = wanted;
            this.heldTicks = 0;
        }
        this.ticksSinceStand = this.gait == Gait.IDLE ? 0 : this.ticksSinceStand + 1;
        LegClip clip = this.gait == Gait.RUN ? run : walk;
        if (this.gait == Gait.IDLE || clip.authoredSpeed() <= 0D) {
            this.animationSpeed = 1D;
            this.rateStep = MAX_RATE_STEP;
            return;
        }
        double fastest = isRunHeldBack(run, attribute) ? MAX_HELD_WALK_RATE : MAX_ANIMATION_SPEED;
        double target = Math.max(MIN_ANIMATION_SPEED, Math.min(fastest, this.legSpeed / clip.authoredSpeed()));
        this.animationSpeed = nextRate(previous, previous == Gait.RUN ? run : walk, clip, target);
    }

    /**
     * Returns the move of a tick for the average. A late position packet gives one still tick, and the body makes up for
     * it by some faster ones. That is no run: an animal at its walk would show its run clip, and it would keep it, because
     * a walk is faster than the speed at which a run ends ({@link RunGait}). So the still tick counts as one at the
     * average, and the faster ticks count for less until its way is paid.
     */
    private double evened(double step) {
        if (step == 0D && this.legSpeed > 0D && this.owedTicks == 0 && this.gait == Gait.WALK) {
            this.owedBlocks = this.groundSpeed;
            this.owedTicks = LATE_PACKET_TICKS;
            return this.groundSpeed;
        }
        this.owedTicks = Math.max(0, this.owedTicks - 1);
        double paid = this.owedTicks == 0 ? 0D : Math.clamp(step - this.groundSpeed, 0D, this.owedBlocks);
        this.owedBlocks -= paid;
        return step - paid;
    }

    /**
     * Whether the walk clip plays in a start although the body already runs, at a speed that the run clip keeps pace
     * with. A hatchling runs faster than both of its clips can step, so its walk keeps the clamp of its run.
     */
    private boolean isRunHeldBack(LegClip run, double attribute) {
        return this.gait == Gait.WALK
                && isInStart()
                && RunGait.running(false, this.legSpeed, attribute)
                && this.legSpeed <= MAX_ANIMATION_SPEED * run.authoredSpeed();
    }

    private boolean isInStart() {
        return this.ticksSinceStand <= START_TICKS;
    }

    /**
     * The leg cycle rate on a moving tick (class comment): the target in a start and at a switch in a stop, the step
     * rate of the gait before at any other walk to run or run to walk switch, else one limited step toward the target.
     */
    private double nextRate(Gait previous, LegClip from, LegClip to, double target) {
        boolean switches = previous != this.gait;
        if (isInStart() || switches && this.brakingTicks > 0) {
            this.rateStep = MAX_RATE_STEP;
            return target;
        }
        if (switches) {
            boolean lengthsKnown = from.cycleTicks() > 0 && to.cycleTicks() > 0;
            this.rateStep = 0D;
            return lengthsKnown ? this.animationSpeed * to.cycleTicks() / from.cycleTicks() : target;
        }
        this.rateStep = Math.min(MAX_RATE_STEP, this.rateStep + RATE_STEP_AFTER_SWITCH);
        double change = target - this.animationSpeed;
        if (Math.abs(change) <= this.rateStep) {
            this.rateStep = MAX_RATE_STEP;
            return target;
        }
        return this.animationSpeed + Math.copySign(this.rateStep, change);
    }

    public Gait gait() {
        return this.gait;
    }

    /** Whether the legs walk, run or step back. */
    public boolean moving() {
        return this.gait != Gait.IDLE;
    }

    /** The leg cycle rate for the movement controller: 1 plays the animation as made. */
    public double animationSpeed() {
        return this.animationSpeed;
    }

    /** The smoothed ground speed, blocks per tick. */
    public double groundSpeed() {
        return this.groundSpeed;
    }
}
