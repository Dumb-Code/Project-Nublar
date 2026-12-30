package net.dumbcode.projectnublar.client.vehicle;

import java.util.Arrays;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.config.VehicleConfig;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.RiderSeats;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDrive;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleLashing;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.WheelStance;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarState;
import net.dumbcode.projectnublar.entity.vehicle.rule.EdgeSlide;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.dumbcode.projectnublar.entity.vehicle.rule.LashRule;
import net.minecraft.SharedConstants;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How one vehicle stands and moves on screen: the tilt of the ground or of the flight, each wheel
 * on its own ground, the body on its springs and the shake of the engine. Nothing here moves the
 * vehicle itself or its solid parts.
 *
 * <p>The drawn tilt follows the ground by a few degrees per tick. Only the pitch goes faster, with
 * the speed of the car, because a ramp lifts the front wheels as fast as the car drives. The height
 * is always one that fits the drawn tilt, and an end of the car that is over an edge stays down
 * while the other end climbs ({@link WheelStance}). So a wheel that loses the ground beside a ramp,
 * a landing on one corner and the change between ground and air give no jerk, and no tyre is drawn
 * deep in the ground.
 *
 * <p>A car that goes over the side of a ramp never stops on its way down. The corner that touches
 * the ground first stays there while the rest comes down.
 *
 * <p>A vehicle that is fixed on the deck of another one ({@link VehicleLashing}) stands level on
 * that deck, and the whole of it is drawn with the tilt and the springs of the other one.
 *
 * <p>Client thread only.
 */
public final class BodyMotion {
    /** The drawn pitch and the drawn roll change by at most this many degrees in a tick. */
    static final double MAX_TURN = WheelStance.MAX_TURN;

    /** A turn that is this near to its end, in degrees, is over. */
    private static final double SETTLED = WheelStance.SETTLED;

    /** A car that tips over an edge, or flies, turns faster by this in each tick, in degrees. */
    private static final double TIP_GROWTH = 1.6;

    /**
     * A body that turns one way must first stop before it turns back, so it starts with this step,
     * in degrees. A wheel that finds and loses the jagged edge of a ramp then rocks nothing.
     */
    private static final double TURN_BACK = 0.8;

    /** A turn that is slower than this, in degrees per tick, needs no stop. */
    private static final double SLOW_TURN = 0.5;

    /** After a wheel has lost its ground the body turns this softly for so many ticks. */
    private static final int LOOSE_TICKS = 4;

    /**
     * In a jump the turn of the nose in a tick differs from that of the tick before by at most
     * this, in degrees. So the nose never gets faster or slower all at once.
     */
    private static final double FLIGHT_JERK = 0.5;

    /**
     * A nose that turns on the ramp goes on with that turn into the jump, up to this much in a
     * tick, in degrees. The end of a ramp of slabs sinks it by 2.4. From a faster start it would
     * swing far past the pitch of the car.
     */
    private static final double FASTEST_START = 2.5;

    /** In a jump the nose turns the way that the car turns, by at least this share of its turn. */
    private static final double LEAST_FOLLOW = 0.5;

    /** A sinking body falls faster by this in each tick, in blocks: about as things fall. */
    private static final double FALL_GROWTH = 0.08;

    /** The body rises by at most this and the way of the tick, in blocks. */
    private static final double MAX_RISE = 0.5;

    /** A body that rises must first stop before it sinks, so it starts with this, in blocks. */
    private static final double FIRST_FALL = 0.1;

    /** A rise that is slower than this, in blocks per tick, needs no stop. */
    private static final double SLOW_RISE = 0.02;

    /** With a new driver the speed can be unknown for a tick or two. No push comes from that. */
    private static final int HAND_OVER_TICKS = 3;

    /**
     * A model that is this much above the vehicle's place, or this much below the lowest ground
     * that its wheels can reach, was teleported, in blocks.
     */
    private static final double TELEPORT = 3.0;

    /** A teleported vehicle with no wheel on the ground is drawn this far down, in blocks. */
    private static final double LOWEST_ON_EDGE = 1.5;

    /** A car that slides off over the side of a ramp sinks by this much per tick, in blocks. */
    private static final double SLIDE_SINKS = 0.05;

    /** A slide lasts no longer than this, in ticks. After it the model stays where it is. */
    private static final int LONGEST_SLIDE = 12;

    /** The same for a car of another player. A longer one only lies across a ditch. */
    private static final int LONGEST_SEEN_SLIDE = 4;

    /** Ground that is lower than the edge of a ramp by this is beside the ramp, in blocks. */
    private static final double BELOW_THE_EDGE = 0.3;

    /** A car that another player sees sink faster than this is still in its fall, in blocks. */
    private static final double FALLS_STILL = 0.05;

    /** The blocks under a car on a steep ramp lift it by at most the way of the tick and this. */
    private static final double CARRIED_RISE = 0.25;

    /** In the air the model comes to the place of the vehicle by at most this per tick. */
    private static final double AIR_HEIGHT_STEP = 0.1;

    /** The same as a share of the fall of the tick, so that a falling car never rises. */
    private static final double AIR_HEIGHT_SHARE = 0.5;

    /** On a cable the model comes to its height by at most this per tick, in blocks. */
    private static final double CABLE_STEP = 0.2;

    /** A wheel goes down to its ground by at most this many blocks in a tick. */
    private static final double WHEEL_STEP = 0.1;

    /**
     * The ground pushes a wheel up faster than that: by up to this share of the way of the tick.
     */
    private static final double WHEEL_CLIMB = 0.4;

    /**
     * The smooth ground cuts the corners of steps and edges. The springs lift a wheel until its
     * tyre is only this far in the block that it stands on.
     */
    private static final double CORNER_CUT = 0.2;

    /** Far below any wheel: the ground of one that has none, in blocks below the vehicle. */
    private static final double DEEP = 100.0;

    /** A parked vehicle looks at its ground once in this many ticks. */
    private static final int GROUND_CHECK_TICKS = 20;

    /** Another player's client sends the pitch in the air, and it takes this long to be here. */
    private static final int PITCH_DELAY_TICKS = 3;

    /** The weakest landing presses the body down as a fall with this speed, in blocks per tick. */
    private static final double SOFTEST_LANDING = 0.36;

    private static final double SECONDS_PER_TICK = 1.0 / SharedConstants.TICKS_PER_SECOND;

    /** The deck of another vehicle takes this one over by this share per tick, and lets it go. */
    private static final double HOLD_STEP = 0.1;

    private static final GroundPose.Heights FLAT_DECK = (forward, left) -> 0.0;

    private final BodySprings.State springs = new BodySprings.State();
    private final Tick now = new Tick();
    private final Pose drawn = new Pose();
    private final Pose asked = new Pose();

    /** The pose that the vehicle on the deck of this one asks for; null before it asks. */
    private @Nullable Pose forLoad;

    /** On whose deck this vehicle stands or has just stood, and where; null = on none. */
    private @Nullable BodyMotion carrier;

    private LashRule.Place place = LashRule.Place.NONE;

    /** How far the deck has taken this vehicle over, 0 to 1, now and one tick ago. */
    private double hold;

    private double oldHold;

    /** Kept here, so that a tick makes no new one. */
    private final Consumer<GroundPose> deck = this::standLevel;

    /** The ground under this vehicle; null before the first tick. It keeps its last tilt. */
    private @Nullable GroundPose ground;

    /** Asks the terrain for {@link #ground}. One object per vehicle, so a tick makes none. */
    private @Nullable Consumer<GroundPose> probe;

    private VehicleKind kind = VehicleKind.JEEP;

    /** The wheels on the ground under the body; null before the first tick. */
    private @Nullable WheelStance stance;

    /** Per wheel: how far it moves up from its place in the tilted model, in blocks. */
    private double[] wheelOffset = {};

    private double[] oldWheelOffset = {};

    /** The drawn tilt in degrees, as {@link GroundPose} counts it, now and one tick ago. */
    private double pitch;

    private double oldPitch;

    /** The pitch for the tilt of the driver's camera: it follows {@link #pitch} more calmly. */
    private double viewPitch;

    private double oldViewPitch;
    private double roll;
    private double oldRoll;

    /** The tilt that the drawn one goes to, and the last steps toward it. */
    private double wantedPitch;

    private double wantedRoll;

    /** How far the wanted pitch has turned in the last tick of a jump, in degrees. */
    private double wantedTurn;

    private double pitchStep;
    private double rollStep;

    /** How far the model stands above the vehicle's place, now and one tick ago. */
    private double height;

    private double oldHeight;

    /** How far the model sank in the last tick, in blocks. */
    private double sinking;

    private int looseTicks;

    /** Whether the car is in the air ({@link Tick#flies}), as the one who looks sees it. */
    private boolean flies;

    /** The ticks for which the car has slid off over a side with no wheel on the ground. */
    private int slideTicks;

    /** Whether it sinks in this tick, because it slides off. */
    private boolean slideSinks;

    /** Whether the car slides off over a side, or flies since it did. */
    private boolean fallsOff;

    /** The height of the edge over which it falls, in the world. */
    private double edgeY;

    /** Whether a corner of the model stands on the ground in that fall. */
    private boolean comesDown;

    private int airTicks;

    /** Whether the model still turns onto its wheels after a flight. */
    private boolean settles;

    /** Whether the model still stands on its front wheels alone after it hung on its cable. */
    private boolean cameFromCable;

    /** The rise of the model in the last tick, for the bumps of the springs. */
    private double climb;

    private double seenSpeed;
    private double seenHeading;
    private double seenFall;
    private @Nullable GroundKind seenGround;
    private boolean landingEvent;

    /** Whether this client ran the car in the last tick, and the ticks since that has changed. */
    private boolean drove;

    private int handOverTicks;

    /** The strength of the engine shake and of the road rumble, now and one tick ago. */
    private double revs;

    private double oldRevs;
    private double rumble;
    private double oldRumble;
    private long ticks;

    /**
     * What one tick of a vehicle says about its movement. The driver's client reads his own car
     * state, every other client what it sees of the car. One object is reused.
     */
    static final class Tick {
        /** Spreads the looks of parked vehicles at their ground over the ticks. */
        int count;

        /** The height of the vehicle's place, before and after this tick. */
        double oldY;

        double y;

        /** The way over the ground in this tick, in blocks. */
        double way;

        /** Whether the vehicle turned. */
        boolean turned;

        /** Whether it is in a flight, and its tilt there, as {@link GroundPose} counts it. */
        boolean air;

        double airPitch;
        double airRoll;

        /**
         * Whether the vehicle hangs on the cable of its winch, with the nose up at a bank and the
         * rear wheels on the ground below it.
         */
        boolean hangs;

        /** Whether the pitch in the air comes from another client. */
        boolean pitchComesLate;

        /** Whether the vehicle stands on something. */
        boolean stands;

        /** Whether it lies on the side edge of a ramp with its body only, and slides off. */
        boolean slidesOff;

        /** Whether a flight that begins now is a fall over a side, and no jump. */
        boolean leansOver;

        /** The fall speed of a landing in this tick, in blocks per tick; below 0 for none. */
        double landing;

        /** Blocks per second, below 0 in reverse, and radians that grow to the left. */
        double speed;

        double heading;
        double topSpeed;
        boolean drifting;
        boolean braking;
        boolean burnout;

        /** Whether the car has just gone to another driver or to another side. */
        boolean handedOver;

        boolean engineOn;
        GroundKind ground = GroundKind.ROAD;
        BodySprings.Setting setting = BodySprings.Setting.STRONG;

        /** Whether the ground under the vehicle can be another one than a tick ago. */
        private boolean moves() {
            return way > 1.0E-4 || turned || air || Math.abs(y - oldY) > 1.0E-4;
        }

        /**
         * Whether the vehicle is off the ground. What stands does not fly, whatever its flight
         * says: beside the edge of a ramp the two can change in turns. But one on its cable keeps
         * its tilt until the front wheels are on the bank, also when its nose lies on it already.
         */
        private boolean flies() {
            return hangs || (air && !stands);
        }

        /**
         * Whether a ramp throws the car in this tick. Its front wheels are over the end of the ramp
         * then, and it still stands.
         */
        private boolean takesOff() {
            return air && stands && !hangs && !leansOver;
        }
    }

    /**
     * Runs at the end of each client tick of the vehicle.
     *
     * @param vehicle the vehicle
     */
    void tick(VehicleEntity vehicle) {
        if (probe == null) {
            probe =
                    pose -> {
                        VehicleTerrain.groundPose(vehicle, pose);
                        stance.readTops(vehicle);
                    };
        }
        VehicleEntity below = VehicleLashing.carrier(vehicle);
        standOn(
                below == null ? null : VehicleClientState.of(below).body,
                VehicleLashing.placeOf(vehicle));
        if (VehicleLashing.isLashed(vehicle)) {
            readOnTheDeck(vehicle);
            step(vehicle.kind(), now, deck);
        } else {
            read(vehicle);
            step(vehicle.kind(), now, probe);
        }
    }

    /**
     * Says on whose deck this vehicle is fixed. Called in each tick, before {@link #step}. A
     * vehicle comes into the tilt of the deck and out of it in half a second; one that has just
     * come into view has it at once.
     *
     * @param below the body of the vehicle below, or null when it is fixed on none
     * @param where its place on that one
     */
    void standOn(@Nullable BodyMotion below, LashRule.Place where) {
        boolean first = ground == null;
        oldHold = hold;
        if (below != null) {
            carrier = below;
            place = where;
            hold = first ? 1.0 : Math.min(1.0, hold + HOLD_STEP);
            oldHold = first ? 1.0 : oldHold;
        } else if (hold > 0.0) {
            hold = Math.max(0.0, hold - HOLD_STEP);
        } else {
            carrier = null;
        }
    }

    /** The deck is flat, and all wheels are on it. */
    private void standLevel(GroundPose pose) {
        VehicleSpec spec = kind.spec();
        GroundPose.solve(
                pose,
                FLAT_DECK,
                spec.wheelForward(),
                spec.wheelLeft(),
                spec.baseline(),
                spec.track(),
                BodySprings.Setting.STRONG.travel(heavy()));
        Arrays.fill(stance.tops(), 0.0);
    }

    /** A vehicle on a deck is at rest: the way that it goes is that of the other one. */
    private void readOnTheDeck(VehicleEntity vehicle) {
        now.count = vehicle.tickCount + vehicle.getId();
        now.y = vehicle.getY();
        now.oldY = now.y;
        now.way = 0.0;
        // So the flat deck counts from the first tick on.
        now.turned = true;
        now.air = false;
        now.hangs = false;
        now.pitchComesLate = false;
        now.stands = true;
        now.slidesOff = false;
        now.leansOver = false;
        now.landing = -1.0;
        now.speed = 0.0;
        now.heading = -Math.toRadians(vehicle.getYRot());
        now.drifting = false;
        now.braking = false;
        now.burnout = false;
        now.handedOver = true;
        now.engineOn = vehicle.isEngineOn();
        now.topSpeed = vehicle.topSpeedBlocksPerSecond();
        now.setting = VehicleConfig.looks().bodyMovement();
        drove = false;
        landingEvent = false;
        seenFall = 0.0;
    }

    /**
     * Takes a door or a landing event of the vehicle.
     *
     * @param vehicle the vehicle
     * @param id {@link VehicleEntity#EVENT_LANDING} or one of the three beside it
     */
    void event(VehicleEntity vehicle, byte id) {
        landingEvent |= id == VehicleEntity.EVENT_LANDING || id == VehicleEntity.EVENT_BAD_LANDING;
    }

    private void read(VehicleEntity vehicle) {
        now.count = vehicle.tickCount + vehicle.getId();
        now.oldY = vehicle.yo;
        now.y = vehicle.getY();
        now.way = Math.hypot(vehicle.getX() - vehicle.xo, vehicle.getZ() - vehicle.zo);
        now.turned = vehicle.getYRot() != vehicle.yRotO;
        now.topSpeed = vehicle.topSpeedBlocksPerSecond();
        now.engineOn = vehicle.isEngineOn();
        now.setting = VehicleConfig.looks().bodyMovement();
        if (now.way > 0.0 || seenGround == null) {
            now.ground = VehicleTerrain.kind(vehicle);
        }

        boolean drives = vehicle.isLocalInstanceAuthoritative();
        handOverTicks = drives == drove ? Math.max(0, handOverTicks - 1) : HAND_OVER_TICKS;
        drove = drives;
        now.handedOver = handOverTicks > 0;
        if (drives) {
            CarState car = vehicle.car();
            now.air = car.airTicks > 0;
            now.airPitch = car.airPitch;
            now.airRoll = car.airRoll;
            now.hangs = car.winch.isLifted();
            now.pitchComesLate = false;
            now.stands = car.standing;
            now.slidesOff = car.slides && car.overSide;
            now.leansOver = car.sideFall;
            now.landing = car.landingSpeed > 0.0 ? car.landingSpeed : -1.0;
            now.speed = car.speed;
            now.heading = car.heading;
            now.drifting = car.drift != 0;
            now.braking = car.braking;
            now.burnout = car.burnTicks > 0;
        } else {
            now.air = vehicle.flag(CarModel.AIR);
            now.airPitch = -vehicle.getXRot();
            now.airRoll = vehicle.roll();
            now.hangs = VehicleDrive.isOnItsCable(vehicle);
            now.pitchComesLate = true;
            now.stands = vehicle.onGround();
            // A fast car can fly for its driver while it is still drawn on the ramp here.
            boolean leans = now.air ? now.leansOver : VehicleTerrain.wasOverASide(vehicle, false);
            now.leansOver = leans || vehicle.flag(CarModel.SIDE_FALL);
            now.slidesOff =
                    now.stands && now.way > 0.0 && VehicleTerrain.wasOverASide(vehicle, true);
            now.landing = landingEvent ? seenFall : -1.0;
            now.speed = WheelSpin.wayForward(vehicle) * SharedConstants.TICKS_PER_SECOND;
            now.heading = -Math.toRadians(vehicle.getYRot());
            now.drifting = vehicle.flag(CarModel.DRIFT_LEFT) || vehicle.flag(CarModel.DRIFT_RIGHT);
            now.braking = vehicle.flag(CarModel.BRAKING);
            now.burnout = vehicle.flag(CarModel.BURNOUT);
        }
        landingEvent = false;
        seenFall = Math.max(0.0, now.oldY - now.y);
    }

    /**
     * Moves the picture on by one tick.
     *
     * @param vehicleKind the kind of the vehicle, always the same one
     * @param tick what the vehicle did in this tick
     * @param terrain writes the pose on the ground under the wheels; asked in each tick of a
     *     vehicle that moves, and once in 20 ticks of a parked one
     */
    void step(VehicleKind vehicleKind, Tick tick, Consumer<GroundPose> terrain) {
        boolean first = ground == null;
        if (first) {
            start(vehicleKind, tick);
        }
        // Between two ticks a packet can set the vehicle to another place. The model goes along.
        double drawnY = tick.oldY + height;
        oldHeight = height;
        oldPitch = pitch;
        oldViewPitch = viewPitch;
        oldRoll = roll;
        System.arraycopy(wheelOffset, 0, oldWheelOffset, 0, wheelOffset.length);

        if (first || tick.moves() || Math.floorMod(tick.count, GROUND_CHECK_TICKS) == 0) {
            terrain.accept(ground);
        }
        stance.read(ground, tick.y);
        // Another player's client still sees the car fall when it has landed for its driver.
        boolean fallsStill = tick.pitchComesLate && tick.oldY - tick.y > FALLS_STILL;
        flies = tick.flies() || (fallsOff && fallsStill);
        findWantedTilt(tick, first);
        if (first) {
            pitch = wantedPitch;
            roll = wantedRoll;
            cameFromCable = tick.hangs;
            height = firstHeight(tick);
        } else {
            turn(tick, drawnY);
            boolean tilted = Math.abs(wantedPitch - pitch) > SETTLED;
            cameFromCable = tick.hangs || (cameFromCable && (tilted || flies));
            height = nextHeight(tick, drawnY) - tick.y;
        }
        viewPitch += Math.clamp(pitch - viewPitch, -MAX_TURN, MAX_TURN);
        moveWheels(tick, first);
        moveSprings(tick, first, drawnY);
        shake(tick);
        if (first) {
            keepAsOld();
        }
        sinking = Math.max(0.0, drawnY - tick.y - height);
        ticks++;
    }

    private void start(VehicleKind vehicleKind, Tick tick) {
        kind = vehicleKind;
        int wheels = vehicleKind.spec().wheelCount();
        ground = new GroundPose(wheels);
        stance = new WheelStance(vehicleKind);
        wheelOffset = new double[wheels];
        oldWheelOffset = new double[wheels];
        seenSpeed = tick.speed;
        seenHeading = tick.heading;
        seenGround = tick.ground;
    }

    /** A vehicle that has just come into view does not move there from the zero of its fields. */
    private void keepAsOld() {
        oldPitch = pitch;
        viewPitch = pitch;
        oldViewPitch = pitch;
        oldRoll = roll;
        oldHeight = height;
        System.arraycopy(wheelOffset, 0, oldWheelOffset, 0, wheelOffset.length);
        oldRevs = revs;
        oldRumble = rumble;
    }

    /** Returns the tops of the blocks under the wheels, for the terrain of a test to fill. */
    double[] wheelTops() {
        return stance.tops();
    }

    /** Returns the even ground of a wheel in the world, or a very low one when it has none. */
    double groundOfWheel(int wheel) {
        return stance.touches(wheel) ? stance.ground(wheel) : -DEEP;
    }

    private boolean heavy() {
        return kind == VehicleKind.TRUCK;
    }

    // ---- The tilt ----

    private void findWantedTilt(Tick tick, boolean first) {
        airTicks = flies ? airTicks + 1 : 0;
        looseTicks = stance.aCornerHangs() ? LOOSE_TICKS : Math.max(0, looseTicks - 1);
        int longest = tick.pitchComesLate ? LONGEST_SEEN_SLIDE : LONGEST_SLIDE;
        boolean slides = tick.slidesOff && !flies;
        slideSinks = slides && slideTicks < longest;
        slideTicks = slides ? Math.min(slideTicks + 1, longest) : 0;
        boolean fell = fallsOff;
        fallsOff = slideTicks > 0 || (flies && (fell || (airTicks == 1 && tick.leansOver)));
        if (fallsOff && !fell) {
            edgeY = tick.oldY;
        }
        if (first && flies) {
            // A car that comes into view in its flight has brought its pitch along.
            airTicks = PITCH_DELAY_TICKS + 1;
        }
        double before = wantedPitch;
        if (!flies) {
            wantedPitch = ground.pitchDegrees();
            wantedRoll = ground.rollDegrees();
        } else if (tick.hangs || !tick.pitchComesLate || airTicks > PITCH_DELAY_TICKS) {
            wantedPitch = tick.airPitch;
            wantedRoll = tick.airRoll;
        } else if (fallsOff) {
            wantedPitch = pitch - EdgeSlide.NOSE_SINKS;
        }
        // The first pitch of a flight is no turn: the one before it was that of the ground.
        int known = tick.pitchComesLate ? PITCH_DELAY_TICKS + 1 : 1;
        wantedTurn = airTicks > known ? Math.clamp(wantedPitch - before, -MAX_TURN, MAX_TURN) : 0.0;
    }

    private void turn(Tick tick, double drawnY) {
        boolean tilted =
                Math.abs(wantedPitch - pitch) > SETTLED || Math.abs(wantedRoll - roll) > SETTLED;
        settles = flies || (settles && tilted);
        // After a jump the body goes to the ground only when the car has landed.
        double falls = tick.oldY - tick.y;
        boolean touches =
                fallsOff && flies && (comesDown || isOnLowerGround(tick.y, drawnY - falls));
        double share = touches ? tiltOnOneCorner(tick.y, heightInTheAir(tick, drawnY)) : 1.0;
        // A wheel that only brushed the ramp on its way down has no ground in the next tick.
        comesDown = touches && (share < 1.0 || !comesDown);
        if (comesDown) {
            wantedPitch = share * pitch;
            wantedRoll = share * roll;
        }
        double free = settles && (!flies || comesDown) ? MAX_TURN : 0.0;
        // Nothing beside a car comes fast, so the roll always starts softly.
        rollStep = nextStep(wantedRoll - roll, rollStep, flies, true, MAX_TURN, free);
        roll += rollStep;

        boolean takesOff = tick.takesOff() && !settles;
        if (takesOff || (flies && !fallsOff && !tick.hangs)) {
            if (airTicks <= 1) {
                pitchStep = Math.clamp(pitchStep, -FASTEST_START, FASTEST_START);
            }
            // The hole behind the ramp would pull the nose down in the tick of the take-off.
            double rest = takesOff ? 0.0 : wantedPitch - pitch;
            pitchStep = flightStep(rest, wantedTurn, pitchStep);
            pitch += pitchStep;
            return;
        }
        if (!settles) {
            wantedPitch = stance.pitchAboutTheWheels(ground, tick.y, pitch, roll, drawnY);
            wantedPitch -= EdgeSlide.NOSE_SINKS * slideTicks;
        }
        double most = settles ? MAX_TURN : stance.mostPitch(tick.way);
        pitchStep = nextStep(wantedPitch - pitch, pitchStep, flies, flies, most, free);
        pitch += pitchStep;
    }

    /**
     * Returns the turn of the nose in one tick of a jump. It follows the car's own pitch, which
     * turns at once when the driver presses or lets go of a key, with no jerk of its own: it is as
     * fast as it can be and still come to the turn of the car just when it reaches its pitch. A
     * nose that has gone past that pitch lets the car come up to it. It never stops there and never
     * swings back against the turn of the car: with the gas held it goes down all the time.
     *
     * @param rest what is left to the pitch of the car, in degrees
     * @param carStep how far the car itself turned in this tick
     * @param lastStep the turn of the nose in the tick before
     */
    private static double flightStep(double rest, double carStep, double lastStep) {
        double gap = rest - carStep;
        double size = Math.abs(gap);
        double closes = FLIGHT_JERK * (Math.sqrt(0.25 + 2.0 * size / FLIGHT_JERK) - 0.5);
        double wanted = carStep + Math.copySign(Math.min(closes, size), gap);
        if (Math.abs(carStep) > SLOW_TURN) {
            double least = LEAST_FOLLOW * carStep;
            wanted = carStep > 0.0 ? Math.max(wanted, least) : Math.min(wanted, least);
        }
        double step = Math.clamp(wanted, lastStep - FLIGHT_JERK, lastStep + FLIGHT_JERK);
        return Math.clamp(step, -MAX_TURN, MAX_TURN);
    }

    /**
     * Returns the share of its tilt with which a falling model stands on the corner that touches
     * the ground. So the rest comes down as fast as the car falls.
     */
    private double tiltOnOneCorner(double placeY, double nextY) {
        double level = placeY + stance.highestTop(0.0, 0.0);
        double tilted = placeY + stance.highestTop(pitch, roll);
        return tilted > level ? Math.clamp((nextY - level) / (tilted - level), 0.0, 1.0) : 0.0;
    }

    /** Returns whether a wheel of the model has come down to ground that is lower than the edge. */
    private boolean isOnLowerGround(double placeY, double drawnY) {
        for (int wheel = 0; wheel < wheelOffset.length; wheel++) {
            double top = placeY + stance.tops()[wheel];
            if (top < edgeY - BELOW_THE_EDGE && top - stance.rise(wheel, pitch, roll) > drawnY) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the turn of one tick.
     *
     * @param rest what is left to the wanted angle, in degrees
     * @param lastStep the turn of the tick before
     * @param flies whether the vehicle is in the air
     * @param soft whether the turn starts slowly, as that of a car that tips over
     * @param most the largest turn
     * @param free the turn that is always allowed: all of it after a landing
     */
    private static double nextStep(
            double rest, double lastStep, boolean flies, boolean soft, double most, double free) {
        double size = flies ? Math.min(Math.abs(rest), most) : WheelStance.turnOnGround(rest, most);
        boolean turnsBack = rest * lastStep < 0.0 && Math.abs(lastStep) > SLOW_TURN;
        if (turnsBack) {
            size = Math.min(size, Math.max(free, TURN_BACK));
        } else if (soft) {
            double before = rest * lastStep > 0.0 ? Math.abs(lastStep) : 0.0;
            size = Math.min(size, Math.max(free, before + TIP_GROWTH));
        }
        return Math.copySign(size, rest);
    }

    // ---- The height ----

    /**
     * Returns how far above the vehicle's place a model stands that has just come into view. One in
     * the air is where the vehicle is, also when its wheels can reach the ground far below it.
     */
    private double firstHeight(Tick tick) {
        if (tick.hangs) {
            return RiderSeats.heightOnTheCable(kind.spec(), pitch);
        }
        return flies ? Math.max(0.0, stance.highest(pitch, roll) - tick.y) : ground.chassisHeight();
    }

    /**
     * Returns the height of the model in the world. On the ground it stands on the wheels that fit
     * the drawn tilt, as near to its last height as their springs allow. In the air it goes with
     * the vehicle, on a cable only with its front wheels, and no wheel goes into the ground.
     */
    private double nextHeight(Tick tick, double drawnY) {
        double way = tick.y - tick.oldY;
        if (cameFromCable) {
            // Only a vehicle that still hangs can have its tail up.
            double raised = tick.hangs ? pitch : Math.max(0.0, pitch);
            double onCable = RiderSeats.heightOnTheCable(kind.spec(), raised);
            double next = drawnY + way + Math.clamp(onCable - height, -CABLE_STEP, CABLE_STEP);
            return tick.hangs ? next : Math.max(next, highestGroundBelow(tick.y));
        }
        double highest = stance.highest(pitch, roll);
        if (flies) {
            double next = heightInTheAir(tick, drawnY);
            // What the wheels are above stops a fall, and only what they touch lifts the car.
            next = Math.max(next, Math.min(tick.y + stance.highestTop(pitch, roll), drawnY));
            return Math.max(next, Math.min(highest, drawnY + tick.way + MAX_RISE));
        }
        if (slideSinks) {
            double onBlocks = tick.y + stance.highestTop(pitch, roll);
            return Math.max(drawnY - SLIDE_SINKS, Math.min(onBlocks, drawnY));
        }
        double deepest = tick.y - kind.spec().length() / 2.0;
        boolean teleported = drawnY > tick.y + TELEPORT || drawnY < deepest - TELEPORT;
        double lowest = stance.lowest(pitch, roll);
        boolean liesOnAnEdge = highest == Double.NEGATIVE_INFINITY;
        if (liesOnAnEdge) {
            // The vehicle's place hops there with each slab that it finds and loses, and the model
            // stays where it is. Only the blocks of a steep ramp carry it up, as fast as it drives.
            double stays = drawnY - tick.y;
            double carried = stance.carried(ground, pitch, roll);
            carried = Math.min(carried, stays + tick.way + CARRIED_RISE);
            lowest = teleported ? -LOWEST_ON_EDGE : Math.max(stays, carried);
            lowest = tick.y + Math.min(lowest, 0.0);
            highest = tick.y;
        }
        // After a flight the lowest corner carries the car until it is on all its wheels.
        boolean onOneCorner = settles && !liesOnAnEdge;
        double wanted = onOneCorner ? highest : Math.clamp(drawnY, lowest, highest);
        if (teleported) {
            return wanted;
        }
        double fall = Math.max(tick.way, sinking + FALL_GROWTH);
        if (climb > SLOW_RISE) {
            fall = Math.min(fall, FIRST_FALL);
        }
        return Math.clamp(wanted, drawnY - fall, drawnY + tick.way + MAX_RISE);
    }

    /** Returns the height to which the model goes in a tick of a flight with no ground near. */
    private double heightInTheAir(Tick tick, double drawnY) {
        double way = tick.y - tick.oldY;
        double step = Math.min(AIR_HEIGHT_STEP, AIR_HEIGHT_SHARE * Math.abs(way));
        double next = drawnY + way + Math.clamp(-height, -step, step);
        if (!fallsOff) {
            return next;
        }
        // It falls on at least as fast as in the tick before, also when its nose is down.
        return Math.min(next, drawnY + Math.min(fallOffASide(way, step), -sinking));
    }

    /**
     * Returns the way up of the model in a tick of a fall over a side; below 0 it goes down. A
     * model that leaned on the edge is lower than the vehicle's place. It lags behind the fall
     * until the two agree, but only as far as its tail does not go up with the sinking nose.
     */
    private double fallOffASide(double way, double most) {
        double tail = ground.pivotForward() - kind.spec().tail();
        double lifted =
                tail * (Math.sin(Math.toRadians(oldPitch)) - Math.sin(Math.toRadians(pitch)));
        double lags = Math.clamp(-way - lifted, 0.0, most);
        return way + Math.clamp(-height, 0.0, lags);
    }

    /**
     * Returns the height that the model needs over the ground that is below a place. In a hole the
     * ground pose can take the edge of the bank for the ground of every wheel, and that one is
     * above the vehicle.
     */
    private double highestGroundBelow(double place) {
        double highest = Double.NEGATIVE_INFINITY;
        for (int wheel = 0; wheel < wheelOffset.length; wheel++) {
            if (stance.touches(wheel) && stance.ground(wheel) <= place) {
                highest = Math.max(highest, stance.ground(wheel) - stance.rise(wheel, pitch, roll));
            }
        }
        return highest;
    }

    // ---- The wheels ----

    /** Each wheel goes to its own ground, up or down, as far as the springs let it. */
    private void moveWheels(Tick tick, boolean first) {
        BodySprings.Setting setting =
                tick.setting == BodySprings.Setting.OFF ? BodySprings.Setting.STRONG : tick.setting;
        double travel = setting.travel(heavy());
        for (int wheel = 0; wheel < wheelOffset.length; wheel++) {
            double wanted = -travel;
            if (cameFromCable) {
                boolean front = kind.spec().wheelForward()[wheel] > ground.pivotForward();
                wanted = front ? -travel : 0.0;
            } else {
                double place = tick.y + height + stance.rise(wheel, pitch, roll);
                double under = stance.touches(wheel) ? stance.ground(wheel) : tick.y - DEEP;
                double top = tick.y + stance.tops()[wheel] - CORNER_CUT;
                if (top > under) {
                    under = top;
                }
                wanted = Math.clamp(under - place, -travel, travel);
            }
            double down = first ? 2.0 * travel : WHEEL_STEP;
            double up = Math.max(down, WHEEL_CLIMB * tick.way);
            wheelOffset[wheel] += Math.clamp(wanted - wheelOffset[wheel], -down, up);
        }
    }

    // ---- The body ----

    private void moveSprings(Tick tick, boolean first, double drawnY) {
        boolean lands = tick.landing >= 0.0;
        double rise = first || flies || lands ? 0.0 : tick.y + height - drawnY;
        double landing = lands ? 2.0 * Math.max(tick.landing, SOFTEST_LANDING) : 0.0;
        if (tick.handedOver) {
            seenSpeed = tick.speed;
            seenHeading = tick.heading;
        }
        BodySprings.step(
                springs,
                tick.setting,
                heavy(),
                BodySprings.accel(tick.speed, seenSpeed),
                BodySprings.side(tick.speed, tick.heading, seenHeading, tick.drifting),
                tick.flies(),
                tick.braking,
                landing,
                BodySprings.rough(rise, climb, tick.ground != seenGround));
        climb = rise;
        seenSpeed = tick.speed;
        seenHeading = tick.heading;
        seenGround = tick.ground;
    }

    /** The engine shakes the body most at idle and in a burnout; the road adds to it with speed. */
    private void shake(Tick tick) {
        oldRevs = revs;
        oldRumble = rumble;
        revs = 0.0;
        rumble = 0.0;
        if (!tick.engineOn || tick.setting == BodySprings.Setting.OFF) {
            return;
        }
        double speedShare = Math.min(1.0, Math.abs(tick.speed) / tick.topSpeed);
        revs = tick.burnout ? 1.5 : 1.0 - 0.75 * Math.min(1.0, 4.0 * speedShare);
        rumble = tick.flies() ? 0.0 : speedShare * roughness(tick.ground);
    }

    private static double roughness(GroundKind ground) {
        return switch (ground) {
            case ROAD -> 0.35;
            case SAND -> 0.7;
            case GRASS, DIRT, MUD, ICE -> 1.0;
        };
    }

    // ---- What a frame reads ----

    /** Returns the ground under the vehicle in its last tick, and a road before the first one. */
    GroundKind seenGround() {
        return seenGround == null ? GroundKind.ROAD : seenGround;
    }

    /** Returns the drawn tilt along the length in degrees; above 0 the nose is up. */
    double pitchDegrees() {
        return pitch;
    }

    /** Returns the drawn tilt to the side in degrees; above 0 the right side is up. */
    double rollDegrees() {
        return roll;
    }

    /** Returns how many blocks the model stands above the vehicle's place. */
    double height() {
        return height;
    }

    /** Returns how many blocks a wheel stands above its place in the tilted model. */
    double wheelOffset(int wheel) {
        return wheelOffset[wheel];
    }

    /** Returns the springs, without the shake of the engine. */
    BodySprings.State springs() {
        return springs;
    }

    /**
     * Returns the pose for the renderer of this frame. The object is reused, so only the renderer
     * asks here: it draws after others have asked for a pose of their own.
     *
     * @param partialTick the part of the running tick, 0 to 1
     */
    Pose drawnPose(float partialTick) {
        return pose(drawn, partialTick);
    }

    /**
     * Returns the pose for the camera or a rider. The object is reused: read it at once and do not
     * keep it.
     *
     * @param partialTick the part of the running tick, 0 to 1
     */
    Pose pose(float partialTick) {
        return pose(asked, partialTick);
    }

    /**
     * Returns the pose at the end of this tick without the shake of the engine and of the road: the
     * riders themselves sit in it. The object is reused, as that of {@link #pose(float)}.
     */
    Pose seatPose() {
        return pose(asked, 1.0F, false);
    }

    private Pose pose(Pose out, float partialTick) {
        return pose(out, partialTick, true);
    }

    private Pose pose(Pose out, float partialTick, boolean shakes) {
        double engine = shakes ? Mth.lerp(partialTick, oldRevs, revs) : 0.0;
        double road = shakes ? Mth.lerp(partialTick, oldRumble, rumble) : 0.0;
        double seconds = (ticks + partialTick) * SECONDS_PER_TICK;
        double shakeLean = Math.toRadians(shakeDegrees(engine, road, seconds, heavy()));
        double hop = hop(engine, road, seconds, heavy());

        out.kind = kind;
        out.pivotForward = ground == null ? 0.0 : ground.pivotForward();
        out.pitch = Math.toRadians(Mth.lerp(partialTick, oldPitch, pitch));
        out.viewPitch = Math.toRadians(Mth.lerp(partialTick, oldViewPitch, viewPitch));
        out.roll = Math.toRadians(Mth.lerp(partialTick, oldRoll, roll));
        out.height = Mth.lerp(partialTick, oldHeight, height);
        out.nose = Mth.lerp(partialTick, springs.oldNoseRadians(), springs.noseRadians());
        out.lean =
                Mth.lerp(partialTick, springs.oldLeanRadians(), springs.leanRadians()) + shakeLean;
        // The body hops by as much as its edge sinks in the shake, so the shake never presses it.
        out.lift =
                Mth.lerp(partialTick, springs.oldLiftBlocks(), springs.liftBlocks())
                        + hop
                        + Math.abs(shakeLean) * (heavy() ? 1.8 : 1.4);
        if (out.wheels.length != wheelOffset.length) {
            out.wheels = new double[wheelOffset.length];
        }
        for (int wheel = 0; wheel < wheelOffset.length; wheel++) {
            out.wheels[wheel] = Mth.lerp(partialTick, oldWheelOffset[wheel], wheelOffset[wheel]);
        }
        out.update();
        double held = Mth.lerp(partialTick, oldHold, hold);
        if (carrier != null && held > 0.0) {
            out.goWith(carrier.poseForLoad(partialTick, shakes), place, held);
        }
        return out;
    }

    private Pose poseForLoad(float partialTick, boolean shakes) {
        if (forLoad == null) {
            forLoad = new Pose();
        }
        return pose(forLoad, partialTick, shakes);
    }

    /** Returns the roll of the engine shake and of the road at a moment, in degrees. */
    private static double shakeDegrees(double engine, double road, double seconds, boolean heavy) {
        return engine * (heavy ? 0.08 : 0.1375) * Math.sin(engineAngle(seconds, heavy))
                + road * 0.1125 * Math.sin(23.0 * seconds) * Math.sin(37.7 * seconds + 1.0);
    }

    /** Returns how far the engine and the road lift the body at a moment, in blocks. */
    private static double hop(double engine, double road, double seconds, boolean heavy) {
        return engine
                        * (heavy ? 0.003 : 0.00225)
                        * (1.0 + Math.sin(2.0 * engineAngle(seconds, heavy)))
                + road * 0.0075 * (1.0 + Math.sin(41.0 * seconds) * Math.sin(29.3 * seconds + 2.0));
    }

    /** The engine of the Jeep shakes 9 times in a second, that of the truck 6.5 times. */
    private static double engineAngle(double seconds, boolean heavy) {
        return 2.0 * Math.PI * (heavy ? 6.5 : 9.0) * seconds;
    }

    /**
     * How a vehicle is drawn at one moment. The numbers count in blocks of the game and in the
     * frame of GeckoLib's models: x to the right, y up and z to the rear, from the vehicle's place.
     *
     * <p>The whole model turns about the point between its first and last axle at the height of the
     * ground, first by the roll and then by the pitch. The body turns on its springs in the same
     * order, about a point inside it. After that the deck of another vehicle can move all of it.
     */
    static final class Pose {
        private VehicleKind kind = VehicleKind.JEEP;
        private double pivotForward;
        private double pitch;
        private double viewPitch;
        private double roll;
        private double height;
        private double nose;
        private double lean;
        private double lift;
        private double[] wheels = {};

        private final Matrix4f ground = new Matrix4f();
        private final Matrix4f spring = new Matrix4f();
        private final Matrix4f body = new Matrix4f();
        private final Quaternionf turn = new Quaternionf();
        private final Vector3f springAngles = new Vector3f();
        private final Vector3f springWay = new Vector3f();
        private final Vector3f worldUp = new Vector3f(0.0F, 1.0F, 0.0F);

        // For a vehicle on the deck of another one.
        private final Matrix4f onDeck = new Matrix4f();
        private final Matrix4f moveOfDeck = new Matrix4f();
        private final Quaternionf part = new Quaternionf();
        private final Vector3f way = new Vector3f();

        private void update() {
            float pivot = (float) pivotForward;
            ground.translation(0.0F, (float) height, -pivot)
                    .rotateX((float) pitch)
                    .rotateZ((float) roll)
                    .translate(0.0F, 0.0F, pivot);
            float middleUp = kind == VehicleKind.TRUCK ? 1.8F : 1.4F;
            float middleForward = kind == VehicleKind.TRUCK ? -3.16F : 0.0F;
            spring.translation(0.0F, middleUp + (float) lift, -middleForward)
                    .rotateX((float) nose)
                    .rotateZ((float) lean)
                    .translate(0.0F, -middleUp, middleForward);
            ground.mul(spring, body);
            spring.getUnnormalizedRotation(turn).getEulerAnglesZYX(springAngles);
            ground.getUnnormalizedRotation(turn).transformInverse(worldUp.set(0.0F, 1.0F, 0.0F));
        }

        /**
         * Moves this vehicle as the drawn body of another one moves its deck. The numbers for the
         * camera and the lamps become those of the vehicle as it is drawn then.
         *
         * @param below the pose of the other vehicle
         * @param at where this one stands on it
         * @param share the part of that move, 0 to 1
         */
        private void goWith(Pose below, LashRule.Place at, double share) {
            // From this vehicle into the frame of the other one, where its body moves, and back.
            onDeck.translation(-at.left(), at.up(), -at.forward())
                    .rotateY((float) -Math.toRadians(at.yaw()));
            onDeck.invert(moveOfDeck).mul(below.body).mul(onDeck);
            if (share < 1.0) {
                moveOfDeck.getTranslation(way).mul((float) share);
                moveOfDeck.getUnnormalizedRotation(turn);
                moveOfDeck.translationRotate(way, part.identity().slerp(turn, (float) share));
            }
            moveOfDeck.mul(ground, ground);
            ground.mul(spring, body);
            ground.getUnnormalizedRotation(turn).transformInverse(worldUp.set(0.0F, 1.0F, 0.0F));

            double ownPitch = pitch;
            pitch = Math.asin(Math.clamp(-ground.m21(), -1.0F, 1.0F));
            roll = Math.atan2(ground.m01(), ground.m11());
            double calmer = (below.viewPitch - below.pitch) * Math.cos(Math.toRadians(at.yaw()));
            viewPitch += pitch - ownPitch + share * calmer;
            height = ground.transformPosition(0.0F, 0.0F, (float) -pivotForward, way).y;
        }

        /** Returns the tilt of the whole model along its length in radians; above 0 = nose up. */
        double groundPitch() {
            return pitch;
        }

        /** Returns the pitch of the body with its springs in radians; above 0 = nose up. */
        double bodyPitch() {
            return pitch + nose;
        }

        /**
         * Returns {@link #bodyPitch} for the tilt of the driver's camera. A ramp at top speed turns
         * the body by up to 17 degrees in a tick; the view follows by at most 4.9.
         */
        double viewPitch() {
            return viewPitch + nose;
        }

        /** Returns the roll of the body with its springs in radians; above 0 = right side up. */
        double bodyRoll() {
            return roll + lean;
        }

        /** Returns how many blocks the model stands above the vehicle's place. */
        double height() {
            return height;
        }

        /**
         * Returns how far a wheel stands above its place in the tilted model, in blocks; 0 before
         * the first tick of the vehicle.
         */
        double wheel(int wheel) {
            return wheel < wheels.length ? wheels[wheel] : 0.0;
        }

        /** Returns the move of the whole model; nobody may write it. */
        Matrix4f ground() {
            return ground;
        }

        /**
         * Returns the turn of the body on its springs, inside the model: the angles about x, y and
         * z in radians, for a bone that turns about z, then y, then x. Nobody may write it.
         */
        Vector3f springAngles() {
            return springAngles;
        }

        /**
         * Returns how far the springs carry a point in the middle of the vehicle, at the height of
         * the ground, inside the model. The object is reused.
         *
         * @param forward the point, in blocks ahead of the vehicle's place
         */
        Vector3f springWay(double forward) {
            float rear = (float) -forward;
            return spring.transformPosition(0.0F, 0.0F, rear, springWay).sub(0.0F, 0.0F, rear);
        }

        /** Returns the direction straight up in the world, inside the model; do not write it. */
        Vector3f worldUp() {
            return worldUp;
        }

        /**
         * Moves a point of the body with the body.
         *
         * @param forward blocks ahead of the vehicle's place
         * @param left blocks to the left of it
         * @param up blocks above it
         * @param out takes the moved point: x to the right, y up, z to the rear
         * @return {@code out}
         */
        Vector3f moveWithBody(double forward, double left, double up, Vector3f out) {
            return body.transformPosition((float) -left, (float) up, (float) -forward, out);
        }

        /** As {@link #moveWithBody}, for a point that does not feel the springs. */
        Vector3f moveWithGround(double forward, double left, double up, Vector3f out) {
            return ground.transformPosition((float) -left, (float) up, (float) -forward, out);
        }

        /** Writes the turn of the body, springs and all, into a quaternion and returns it. */
        Quaternionf turnOfBody(Quaternionf out) {
            return body.getUnnormalizedRotation(out);
        }
    }
}
