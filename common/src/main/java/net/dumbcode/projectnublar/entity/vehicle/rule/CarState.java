package net.dumbcode.projectnublar.entity.vehicle.rule;

/**
 * What one car does at the end of a tick. The side that runs the car keeps one state per vehicle
 * and changes it in place, so a tick makes no new object. Not thread-safe.
 *
 * <p>{@link #heading}, {@link #slip}, {@link #skid} and {@link #steer} are in radians and grow to
 * the left. The nose points along {@code heading + slip}; {@link #yawDegrees()} gives that as an
 * entity yaw, which is in degrees and grows to the right. The rear point rolls along {@code angle =
 * heading − skid}: a way of {@code d} blocks forward moves it by {@code d × sin(angle)} in x and
 * {@code d × cos(angle)} in z.
 */
public final class CarState {

    /** The speed of the rear point along the heading, in blocks per second; below 0 in reverse. */
    public double speed;

    /** {@link #speed} before the last step. */
    public double oldSpeed;

    /** The direction in which the wheels roll. It is not kept inside one full turn. */
    public double heading;

    /** {@link #heading} before the last step. */
    public double oldHeading;

    /** How far the nose points away from the heading in a drift. */
    public double slip;

    /** How far the car moves away from its heading after a glancing hit. */
    public double skid;

    /** The place of the steering wheel, −1 (full right) to +1 (full left). */
    public double lock;

    /** The angle of the front wheels. */
    public double steer;

    /**
     * The steering key that counted in the last step: +1 left, −1 right, 0 none. A tight winch
     * cable takes it from the driver.
     */
    int steerKey;

    /** The side of the drift: +1 left, −1 right, 0 no drift. */
    public int drift;

    /** Whether a counter-steer blocks a new drift until the handbrake is let go. */
    public boolean driftLatch;

    /** The ticks of drift since the handbrake went on. */
    public int charge;

    /** The ticks of the running burnout at rest; 0 = none. */
    public int burnTicks;

    /** The ticks for which the brake was held at rest. */
    public int reverseHold;

    /** The extra speed of the boost or the slipstream now, as a share of the top speed. */
    public double boostShare;

    /** The ticks that are left of a fired boost; 0 also while only the slipstream pulls. */
    public int boostTicks;

    /** The ticks for which the car has been behind a leader; 0 = it is behind none. */
    public int slipstreamTicks;

    /** The ticks for which the slipstream still pulls after the car leaves its leader. */
    public int slipstreamKeep;

    /** The speed upward, in blocks per tick; below 0 in a fall. */
    public double verticalSpeed;

    /** Whether the car stands on something. The mover's answer is written here after each move. */
    public boolean standing = true;

    /** The ticks of the running flight; 0 = the car is not in the air. */
    public int airTicks;

    /** The pitch in the air, in degrees; above 0 the nose is up, as in {@link GroundPose}. */
    public double airPitch;

    /** The roll in the air, in degrees; above 0 the right side is up. */
    public double airRoll;

    /** The part of the pitch that gas and brake gave in the air, in degrees. */
    public double trim;

    /** Whether a wheel has met the ground again in this flight; the car tilts no further then. */
    public boolean touched;

    /**
     * Whether the car has gone over the side of a ramp or a ledge, and not over its end ({@link
     * WheelGround#isOverASide}). The last tick on the ground says how a flight begins.
     */
    public boolean overSide;

    /** Whether the running flight began over a side ({@link #overSide}): it is a fall, no jump. */
    public boolean sideFall;

    /**
     * The gas and the brake as they were held in the last step, as {@link CarInput} counts them.
     */
    int heldKeys;

    /** Those of them that were held when a fall over a side began, and have been held since. */
    int muteKeys;

    /** The tilt in the air before a wheel met the ground, in degrees. */
    double touchPitch;

    double touchRoll;

    /** How far the ground under the car rose in the last tick, in blocks. */
    public double lastClimb;

    /** {@link #lastClimb} one tick before. */
    public double climbBefore;

    /** The height of the ground under the car after the last tick, or NaN when nobody knows it. */
    public double groundHeight = Double.NaN;

    /** The pitch of the ground under the car, in degrees. A flight starts with it. */
    public double groundPitch;

    /** The roll of the ground under the car, in degrees. */
    public double groundRoll;

    /** The lowest ground on which a wheel stands, in the world; NaN = all of them hang. */
    public double lowestWheel = Double.NaN;

    /** Whether the axle that rolls ahead is beyond the edge of a cliff or the end of a ramp. */
    public boolean overLip;

    /**
     * Whether the edge of its ground is between two boxes of the car, so that it does not stand.
     */
    public boolean atEdge;

    /** The way since the car stood, where 1 is the longest one on an edge. */
    public double edgeWay;

    /** Whether the car has no wheel on the ground and slides off an edge ({@link EdgeSlide}). */
    public boolean slides;

    /**
     * The speed of that slide to the east, in blocks per tick. It runs out when the car is free.
     */
    public double slideX;

    /** The speed of that slide to the south, in blocks per tick. */
    public double slideZ;

    /** The ticks for which that slide has gone on. */
    int slideTicks;

    /** The side to which that slide goes, as {@link EdgeSlide} counts them. */
    int slideWay;

    /** How far it still is to where the car is free, in blocks. */
    double slideLeft;

    /** The ticks for which nothing has held the car, in a flight or before one. */
    public int unheldTicks;

    /**
     * The fall speed with which a flight ended in the last tick, in blocks per tick; 0 = the car
     * did not land in it.
     */
    public double landingSpeed;

    /** Whether the car is so deep in water that it sinks slowly and has no flight. */
    public boolean deepWater;

    /**
     * The share of the brake that the ground leaves; below 1 the car is on ice. The caller sets it
     * before each step, as {@code GroundKind.Factors} has it.
     */
    public double brakeGrip = 1.0;

    /** Whether the brake or the handbrake slowed the car in the last step. */
    public boolean braking;

    /** Whether the running brake started fast enough to mark the ground under every wheel. */
    public boolean hardBrake;

    /** Whether the handbrake holds the rear wheels still. */
    public boolean wheelsLocked;

    /** The way that the front wheels have rolled, in blocks. */
    public double wheelTravel;

    /** The way that the rear wheels have turned, in blocks; they spin in a burnout. */
    public double rearWheelTravel;

    /** What the winch does with the car; it stays empty for a car that has none. */
    public final WinchRule.State winch = new WinchRule.State();

    /** The step of the charge: 0 none, 1 small, 2 full. {@link CarModel#bits} reads it. */
    int chargeLevel;

    /**
     * Whether a boost was fired in the last step while another one ran. {@link CarModel#bits} then
     * leaves the boost bit out for this tick, so it comes on again for the new boost.
     */
    boolean boostGap;

    /**
     * Returns the yaw of the body as an entity yaw: in degrees, growing to the right. It is not
     * kept inside one full turn.
     */
    public float yawDegrees() {
        return (float) -Math.toDegrees(heading + slip);
    }

    /**
     * Turns the car to an entity yaw, with no slide: it rolls straight along its nose.
     *
     * @param yaw the yaw in degrees
     */
    public void faceYaw(float yaw) {
        heading = -Math.toRadians(yaw);
        oldHeading = heading;
        slip = 0.0;
        skid = 0.0;
    }

    /**
     * Copies every value of another state into this one.
     *
     * @param other the state to copy
     */
    public void copyFrom(CarState other) {
        speed = other.speed;
        oldSpeed = other.oldSpeed;
        heading = other.heading;
        oldHeading = other.oldHeading;
        slip = other.slip;
        skid = other.skid;
        lock = other.lock;
        steer = other.steer;
        steerKey = other.steerKey;
        drift = other.drift;
        driftLatch = other.driftLatch;
        charge = other.charge;
        burnTicks = other.burnTicks;
        reverseHold = other.reverseHold;
        boostShare = other.boostShare;
        boostTicks = other.boostTicks;
        slipstreamTicks = other.slipstreamTicks;
        slipstreamKeep = other.slipstreamKeep;
        verticalSpeed = other.verticalSpeed;
        standing = other.standing;
        copyFlight(other);
        lastClimb = other.lastClimb;
        climbBefore = other.climbBefore;
        groundHeight = other.groundHeight;
        groundPitch = other.groundPitch;
        groundRoll = other.groundRoll;
        lowestWheel = other.lowestWheel;
        overLip = other.overLip;
        atEdge = other.atEdge;
        edgeWay = other.edgeWay;
        slides = other.slides;
        slideX = other.slideX;
        slideZ = other.slideZ;
        slideTicks = other.slideTicks;
        slideWay = other.slideWay;
        slideLeft = other.slideLeft;
        unheldTicks = other.unheldTicks;
        landingSpeed = other.landingSpeed;
        deepWater = other.deepWater;
        brakeGrip = other.brakeGrip;
        braking = other.braking;
        hardBrake = other.hardBrake;
        wheelsLocked = other.wheelsLocked;
        wheelTravel = other.wheelTravel;
        rearWheelTravel = other.rearWheelTravel;
        chargeLevel = other.chargeLevel;
        boostGap = other.boostGap;
        winch.copyFrom(other.winch);
    }

    private void copyFlight(CarState other) {
        airTicks = other.airTicks;
        airPitch = other.airPitch;
        airRoll = other.airRoll;
        trim = other.trim;
        touched = other.touched;
        overSide = other.overSide;
        sideFall = other.sideFall;
        heldKeys = other.heldKeys;
        muteKeys = other.muteKeys;
        touchPitch = other.touchPitch;
        touchRoll = other.touchRoll;
    }

    /**
     * Sets every value back to that of a new car that stands still. The heading is 0 then, so call
     * {@link #faceYaw} after it.
     */
    public void clear() {
        copyFrom(new CarState());
    }
}
