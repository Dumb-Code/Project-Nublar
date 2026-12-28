package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.config.VehicleConfig;
import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleClientHooks;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDrive;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleLashing;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.Tread;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleTerrain;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.UniformFloat;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * What the smoke, the sparks and the tyre marks of one vehicle need to know from tick to tick.
 *
 * <p>The game draws a vehicle between its place one tick ago and its place now. A car at top speed
 * goes 1.4 blocks in that time. So everything here is born on the way between the two, at the
 * moment in which the drawn wheel or the drawn exhaust is there: {@link BodyMotion} gives both ends
 * of the way.
 *
 * <p>Client thread only.
 */
public final class EffectState {
    /**
     * A vehicle that goes farther than this in one tick, in blocks, was teleported and leaves
     * nothing on the way: a little more than the fastest car, as in {@link WheelSpin}.
     */
    private static final double MAX_WAY = 2.5;

    /** A wheel that goes less than this in a tick stands, in blocks. */
    private static final double STANDS = 1.0E-3;

    /** Three thirds of a puff are a whole one. */
    private static final double ROUNDING = 1.0E-6;

    private static final int NO_BOOST = -1;

    // Below, speeds are in blocks per second and seen from the car, sizes and places in blocks, and
    // lives in ticks.

    // A puff of the exhaust, and the dark one of a backfire.
    private static final UniformInt EXHAUST_TICKS = UniformInt.of(16, 26);
    private static final int POP_SMOKE = 0x383434;
    private static final double POP_SMOKE_SIZE = 0.26;
    private static final double POP_SMOKE_OPACITY = 0.64;
    private static final int POP_SMOKE_TICKS = 6;

    // A puff of a tyre. It is born up to so far beside the point where the drawn wheel stands.
    private static final double TYRE_ASIDE = 0.34;
    private static final UniformFloat TYRE_ABOVE = UniformFloat.of(0.1F, 0.23F);
    private static final UniformFloat TYRE_BACKWARD = UniformFloat.of(0.33F, 1.55F);
    private static final UniformFloat TYRE_OUTWARD = UniformFloat.of(0.3F, 1.7F);
    private static final UniformFloat TYRE_SIDEWAYS = UniformFloat.of(-1.5F, 1.5F);
    private static final UniformFloat TYRE_UPWARD = UniformFloat.of(0.08F, 0.85F);
    private static final UniformInt TYRE_TICKS = UniformInt.of(20, 30);

    // Grass that a wheel throws up.
    private static final double GRASS_ASIDE = 0.2;
    private static final double GRASS_ABOVE = 0.1;
    private static final UniformFloat GRASS_BACKWARD = UniformFloat.of(0.5F, 2.0F);
    private static final UniformFloat GRASS_SIDEWAYS = UniformFloat.of(-0.9F, 0.9F);
    private static final UniformFloat GRASS_UPWARD = UniformFloat.of(0.7F, 1.7F);
    private static final UniformFloat GRASS_SIZE = UniformFloat.of(0.22F, 0.44F);
    private static final double GRASS_OPACITY = 0.8;
    private static final UniformInt GRASS_TICKS = UniformInt.of(7, 12);

    // A spark of a tyre or of a bad landing.
    private static final double SPARK_ABOVE = 0.12;
    private static final UniformFloat SPARK_BACKWARD = UniformFloat.of(1.0F, 4.0F);
    private static final UniformFloat SPARK_SIDEWAYS = UniformFloat.of(-1.7F, 1.7F);
    private static final UniformFloat SPARK_UPWARD = UniformFloat.of(1.0F, 2.2F);
    private static final UniformFloat SPARK_SIZE = UniformFloat.of(0.18F, 0.33F);
    private static final UniformInt SPARK_TICKS = UniformInt.of(4, 10);

    // A line of wind, one on each side of the car. The places along the car are those of a car of
    // the scale 1.
    /** White with 86 % opacity. */
    private static final int WIND = 0xDBF6FCFF;

    private static final double JEEP_WIND_ASIDE = 1.9;
    private static final double TRUCK_WIND_ASIDE = 2.2;
    private static final UniformFloat WIND_ALONG = UniformFloat.of(-1.0F, 2.0F);
    private static final UniformFloat WIND_ABOVE = UniformFloat.of(0.4F, 1.5F);
    private static final UniformFloat WIND_BACKWARD = UniformFloat.of(4.0F, 10.0F);
    private static final UniformFloat WIND_LENGTH = UniformFloat.of(0.55F, 1.17F);
    private static final UniformInt WIND_TICKS = UniformInt.of(3, 6);

    /**
     * A car that lands on its nose sets its rear wheels down some ticks later, and the server tells
     * of the landing of another player's car two or three ticks before it is drawn on the ground.
     * The dust of each wheel waits for the wheel, but not longer than this, in ticks.
     */
    private static final int LANDING_WAIT = 10;

    // The ring of dust that a wheel throws up as it lands.
    private static final int RING_PUFFS = 12;
    private static final double RING_ABOVE = 0.08;
    private static final double RING_OUTWARD = 3.0;
    private static final UniformFloat RING_UPWARD = UniformFloat.of(0.3F, 1.1F);
    private static final UniformFloat RING_SIZE = UniformFloat.of(0.38F, 0.76F);
    private static final double RING_OPACITY = 0.9;
    private static final UniformInt RING_TICKS = UniformInt.of(10, 21);

    // The sparks under the body of a car that lands badly.
    private static final int LANDING_SPARKS = 45;
    private static final int LANDING_SPARK = 0xFFAC37;
    private static final double LANDING_SPARK_ABOVE = 0.13;

    /** A square of a mark reaches from its middle to each side by this part of its width. */
    private static final double MARK_REACH = 0.5;

    /** An edge that is lower than this is none, in blocks: a path beside grass. */
    private static final double MARK_EDGE = 0.1;

    private final RandomSource random = RandomSource.create();
    private final Drive drive = new Drive();
    private final Ground ground = new Ground();
    private final VehicleEffects.Birth birth = new VehicleEffects.Birth();
    private final SmokeRule.Outlet oldOutlet = new SmokeRule.Outlet();
    private final SmokeRule.Outlet outlet = new SmokeRule.Outlet();
    private final Vector3f point = new Vector3f();

    /** One per wheel, in the order of the spec; empty before the first tick. */
    private Wheel[] wheels = {};

    private boolean seen;

    /** The ticks since the driver sat down; 0 = nobody sits at the wheel. */
    private int engineTicks;

    /** The part of the next puff of the exhaust that is due. */
    private double exhaustDue;

    private boolean boosted;

    /** The ticks since the last boost was fired, or {@link #NO_BOOST}. */
    private int boostTicks = NO_BOOST;

    /** The landing that the server has told since the last tick. */
    private byte toldLanding = VehicleStatePayload.NO_LANDING;

    /** The landing that no wheel has shown yet, and the ticks since the last landing. */
    private byte landing = VehicleStatePayload.NO_LANDING;

    private int landingTicks;

    /**
     * What one tick of a vehicle says about its movement. The driver's client reads his own car
     * state, every other client what it sees of the car. One object is reused.
     */
    static final class Drive {
        VehicleKind kind = VehicleKind.JEEP;

        /** The time of the level, in ticks. */
        long gameTime;

        /** The drawn place and yaw at the begin of the running tick and at its end. */
        double oldX;

        double oldY;
        double oldZ;
        float oldYaw;
        double x;
        double y;
        double z;
        float yaw;

        /** The state bits. */
        int flags;

        /** The speed without a sign, and the top speed, in blocks per second. */
        double speed;

        double topSpeed;
        boolean engineOn;
        boolean hasAllWheels = true;

        /** The landing of this tick, as {@link VehicleStatePayload} names it. */
        byte landing;

        /** Whether the local player sits in the vehicle. */
        boolean localRider;

        /** The opening of the exhaust and the way out of it, on the vehicle. */
        VehicleSpec.@Nullable Point opening;

        VehicleSpec.@Nullable Point direction;
        VehicleEffects.View view = VehicleEffects.View.ALL;

        /** The settings of the player: how much smoke, 0 to 1, and whether the others show. */
        double smoke = 1.0;

        boolean marks = true;
        boolean windLines = true;

        private double way() {
            double way = Math.hypot(x - oldX, z - oldZ);
            return Math.hypot(way, y - oldY);
        }

        private boolean flag(int bit) {
            return (flags & bit) != 0;
        }
    }

    /** Where one wheel touches the ground, and what it leaves there. */
    private static final class Wheel {
        /** Its number in the order of the spec. */
        private final int index;

        private final double forward;
        private final double left;
        private final boolean rear;
        private final boolean lastAxle;
        private final TyreMarkRule.Trail trail = new TyreMarkRule.Trail();
        private final SmokeRule.Drops smoke = new SmokeRule.Drops();

        /** Whether the vehicle has landed and this wheel is not on the ground yet. */
        private boolean lands;

        /** The lowest point of the drawn wheel at the begin of the running tick and at its end. */
        private double oldX;

        private double oldY;
        private double oldZ;
        private double x;
        private double y;
        private double z;

        private Wheel(VehicleSpec spec, int wheel) {
            int perSide = spec.wheelCount() / 2;
            index = wheel;
            forward = spec.wheelForward()[wheel];
            left = spec.wheelLeft()[wheel];
            rear = !spec.steers(wheel);
            lastAxle = wheel % perSide == perSide - 1;
        }

        private double way() {
            return Math.hypot(x - oldX, z - oldZ);
        }

        /** Keeps the place that was found last as that at the begin of the tick. */
        private void keepAsOld() {
            oldX = x;
            oldY = y;
            oldZ = z;
        }

        /** Forgets what is due: the wheel leaves nothing now. */
        private void rest() {
            trail.stop();
            smoke.take(0.0);
        }
    }

    // ---- Each tick ----

    /**
     * Runs at the end of each client tick of the vehicle, after {@link BodyMotion}.
     *
     * @param vehicle the vehicle
     */
    void tick(VehicleEntity vehicle) {
        VehicleEffects.CLIENT.enter(vehicle.level());
        read(vehicle);
        ground.blocks = vehicle.level();
        step(drive, VehicleClientState.of(vehicle).body, ground, VehicleEffects.CLIENT);
        ground.blocks = null;
    }

    /**
     * Takes a door or a landing event of the vehicle.
     *
     * @param vehicle the vehicle
     * @param id {@link VehicleEntity#EVENT_LANDING} or one of the three beside it
     */
    void event(VehicleEntity vehicle, byte id) {
        if (id == VehicleEntity.EVENT_BAD_LANDING) {
            toldLanding = VehicleStatePayload.BAD_LANDING;
        } else if (id == VehicleEntity.EVENT_LANDING) {
            toldLanding = VehicleStatePayload.GOOD_LANDING;
        }
    }

    /**
     * Returns the ticks since the exhaust began to pop for a boost, or a number below 0 when no
     * flame shows.
     *
     * @param partialTick the part of the running tick, 0 to 1
     */
    float backfire(float partialTick) {
        return boostTicks == NO_BOOST ? NO_BOOST : boostTicks + partialTick;
    }

    private void read(VehicleEntity vehicle) {
        VehicleSpec spec = vehicle.spec();
        drive.kind = vehicle.kind();
        drive.gameTime = vehicle.level().getGameTime();
        drive.oldX = vehicle.xo;
        drive.oldY = vehicle.yo;
        drive.oldZ = vehicle.zo;
        drive.oldYaw = vehicle.yRotO;
        drive.x = vehicle.getX();
        drive.y = vehicle.getY();
        drive.z = vehicle.getZ();
        drive.yaw = vehicle.getYRot();
        drive.topSpeed = vehicle.topSpeedBlocksPerSecond();
        drive.engineOn = vehicle.isEngineOn();
        drive.hasAllWheels = spec.hasAllWheels(vehicle.parts());
        drive.opening = spec.exhaust();
        drive.direction = spec.exhaustDirection();
        drive.localRider = VehicleClientHooks.localRides.test(vehicle);
        drive.view = VehicleEffects.CLIENT.viewOf(drive.x, drive.y, drive.z);

        if (vehicle.isLocalInstanceAuthoritative()) {
            CarInput input = CarInput.ofBits(VehicleClientHooks.localHeld.getAsInt());
            drive.flags = CarModel.bits(vehicle.car(), input);
            drive.speed = Math.abs(vehicle.car().speed);
            drive.landing = VehicleDrive.landing(vehicle);
        } else {
            drive.flags = vehicle.flags();
            // On the deck of another vehicle its engine only idles.
            drive.speed = VehicleLashing.isLashed(vehicle) ? 0.0 : SmokeRule.perSecond(drive.way());
            drive.landing = toldLanding;
        }
        toldLanding = VehicleStatePayload.NO_LANDING;

        VehicleConfig.Looks looks = VehicleConfig.looks();
        drive.smoke = looks.driftSmoke();
        drive.marks = looks.tyreMarks();
        drive.windLines = looks.slipstreamLines();
    }

    /**
     * Makes all that a vehicle leaves behind in one tick.
     *
     * @param tick what the vehicle did in this tick
     * @param body how it is drawn in the running tick
     * @param floor finds the ground under its wheels
     * @param effects makes the particles
     */
    void step(Drive tick, BodyMotion body, Ground floor, VehicleEffects effects) {
        boolean first = !seen;
        seen = true;
        if (first) {
            wheels = wheelsOf(tick.kind.spec());
        }
        countEngine(tick.engineOn, first);
        countBoost(tick.flag(CarModel.BOOST), first);
        countLanding(tick.landing);
        double way = tick.way();
        boolean parked = !tick.engineOn && way < STANDS && !waitsForAWheel();
        if (parked || tick.view == VehicleEffects.View.NONE || way > MAX_WAY) {
            rest();
            return;
        }

        find(tick, body);
        if (tick.view == VehicleEffects.View.ALL) {
            exhaust(tick, effects);
            wind(tick, body, effects);
        }
        double share = effects.smokeShare(tick.gameTime);
        for (Wheel wheel : wheels) {
            roll(tick, wheel, floor, effects, share);
        }
        land(tick, floor, effects);
    }

    private static Wheel[] wheelsOf(VehicleSpec spec) {
        Wheel[] wheels = new Wheel[spec.wheelCount()];
        for (int wheel = 0; wheel < wheels.length; wheel++) {
            wheels[wheel] = new Wheel(spec, wheel);
        }
        return wheels;
    }

    private void rest() {
        exhaustDue = 0.0;
        for (Wheel wheel : wheels) {
            wheel.rest();
        }
    }

    /** A car that comes into view with its driver in it started long ago. */
    private void countEngine(boolean on, boolean first) {
        if (!on) {
            engineTicks = 0;
        } else if (first) {
            engineTicks = SmokeRule.START_TICKS + 1;
        } else {
            engineTicks++;
        }
    }

    /** Each boost turns its bit on anew. A car that comes into view with a boost has popped. */
    private void countBoost(boolean on, boolean first) {
        if (on && !boosted && !first) {
            boostTicks = 0;
        } else if (boostTicks != NO_BOOST) {
            boostTicks = boostTicks < BackfireLayer.END_TICKS ? boostTicks + 1 : NO_BOOST;
        }
        boosted = on;
    }

    private void countLanding(byte told) {
        if (told != VehicleStatePayload.NO_LANDING) {
            landing = told;
            landingTicks = 0;
            for (Wheel wheel : wheels) {
                wheel.lands = true;
            }
        } else if (++landingTicks > LANDING_WAIT) {
            landing = VehicleStatePayload.NO_LANDING;
            for (Wheel wheel : wheels) {
                wheel.lands = false;
            }
        }
    }

    private boolean waitsForAWheel() {
        for (Wheel wheel : wheels) {
            if (wheel.lands) {
                return true;
            }
        }
        return false;
    }

    /** Finds the wheels and the exhaust of the drawn vehicle at both ends of the running tick. */
    private void find(Drive tick, BodyMotion body) {
        BodyMotion.Pose pose = body.pose(0.0F);
        for (Wheel wheel : wheels) {
            place(wheel, pose, tick.oldX, tick.oldY, tick.oldZ, tick.oldYaw);
            wheel.keepAsOld();
        }
        oldOutlet.find(
                pose, tick.opening, tick.direction, tick.oldX, tick.oldY, tick.oldZ, tick.oldYaw);

        pose = body.pose(1.0F);
        for (Wheel wheel : wheels) {
            place(wheel, pose, tick.x, tick.y, tick.z, tick.yaw);
        }
        outlet.find(pose, tick.opening, tick.direction, tick.x, tick.y, tick.z, tick.yaw);
    }

    /** Finds the lowest point of a wheel of the vehicle that is drawn at a place. */
    private void place(Wheel wheel, BodyMotion.Pose pose, double x, double y, double z, float yaw) {
        pose.moveWithGround(wheel.forward, wheel.left, 0.0, point);
        wheel.x = x + VehicleSpec.offsetX(-point.z, -point.x, yaw);
        wheel.y = y + point.y + pose.wheel(wheel.index);
        wheel.z = z + VehicleSpec.offsetZ(-point.z, -point.x, yaw);
    }

    // ---- The exhaust ----

    private void exhaust(Drive tick, VehicleEffects effects) {
        SmokeRule.Pipe pipe = SmokeRule.Pipe.of(tick.kind);
        SmokeRule.Engine engine =
                SmokeRule.engine(engineTicks, tick.flags, tick.speed, tick.topSpeed);
        if (engine == SmokeRule.Engine.OFF) {
            exhaustDue = 0.0;
            return;
        }

        double wanted = tick.smoke * pipe.puffs(engine, outlet.distanceTo(oldOutlet));
        exhaustDue += wanted * effects.smokeShare(tick.gameTime);
        effects.wantSmoke(wanted, outlet.x, outlet.y, outlet.z);
        int puffs = (int) (exhaustDue + ROUNDING);
        exhaustDue = Math.max(0.0, exhaustDue - puffs);
        for (int i = 0; i < puffs; i++) {
            double size = pipe.size(engine, random.nextDouble());
            int colour = SmokeRule.argb(engine.opacity(), pipe.colour(engine));
            int life = EXHAUST_TICKS.sample(random);
            puffOut(pipe, engine, (double) i / puffs, colour, size, life, effects);
        }
        if (BackfireLayer.Pop.beginsIn(boostTicks) && tick.smoke > 0.0) {
            int dark = SmokeRule.argb(POP_SMOKE_OPACITY, POP_SMOKE);
            puffOut(
                    pipe,
                    SmokeRule.Engine.WORK,
                    0.0,
                    dark,
                    POP_SMOKE_SIZE,
                    POP_SMOKE_TICKS,
                    effects);
        }
    }

    private void puffOut(
            SmokeRule.Pipe pipe,
            SmokeRule.Engine engine,
            double partOfTick,
            int argb,
            double size,
            int lifeTicks,
            VehicleEffects effects) {
        double speed = SmokeRule.perTick(pipe.leavingSpeed(engine));
        birth.at(partOfTick, outlet.x, outlet.y, outlet.z);
        birth.speedX = outlet.outX * speed;
        birth.speedY = outlet.outY * speed;
        birth.speedZ = outlet.outZ * speed;
        effects.exhaustPuff(
                oldOutlet,
                birth,
                outlet,
                pipe.rise(random.nextDouble()),
                argb,
                size,
                lifeTicks,
                pipe.birthShare(size));
    }

    // ---- The wheels ----

    private void roll(Drive tick, Wheel wheel, Ground floor, VehicleEffects effects, double share) {
        boolean marks = tick.marks && TyreMarkRule.marks(tick.flags, wheel.rear);
        boolean moves = wheel.way() > STANDS || tick.flag(CarModel.BURNOUT);
        boolean leavesTraces = tick.hasAllWheels && !tick.flag(CarModel.AIR);
        if (!moves
                || !leavesTraces
                || !(marks || wheel.rear)
                || !floor.find(wheel.x, wheel.y, wheel.z)
                || floor.wet) {
            wheel.rest();
            return;
        }

        if (wheel.rear && tick.view == VehicleEffects.View.ALL) {
            smoke(tick, wheel, floor, effects, share);
            sparks(tick, wheel, effects);
            grass(tick, wheel, floor, effects, share);
        }
        if (marks) {
            mark(tick, wheel, floor, effects);
        } else {
            wheel.trail.stop();
        }
    }

    private void smoke(
            Drive tick, Wheel wheel, Ground floor, VehicleEffects effects, double share) {
        double wanted = tick.smoke * SmokeRule.tyrePuffs(tick.flags, floor.kind, wheel.way());
        effects.wantSmoke(wanted, wheel.x, wheel.y, wheel.z);
        int puffs = wheel.smoke.take(wanted * share);
        int side = SmokeRule.driftSide(tick.flags);
        for (int i = 0; i < puffs; i++) {
            atWheel(wheel, wheel.smoke.partOfTick(i), TYRE_ASIDE, TYRE_ABOVE.sample(random))
                    .flying(
                            -TYRE_BACKWARD.sample(random),
                            -side * TYRE_OUTWARD.sample(random) + TYRE_SIDEWAYS.sample(random),
                            TYRE_UPWARD.sample(random),
                            tick.yaw);
            double opacity = SmokeRule.tyreOpacity(tick.flags, random.nextDouble());
            effects.puff(
                    birth,
                    SmokeRule.argb(opacity, floor.tint),
                    SmokeRule.tyreSize(tick.flags, random.nextDouble(), random.nextDouble()),
                    TYRE_TICKS.sample(random));
        }
    }

    private void sparks(Drive tick, Wheel wheel, VehicleEffects effects) {
        int sparks = wheel.lastAxle ? SmokeRule.sparks(tick.flags) : 0;
        for (int i = 0; i < sparks; i++) {
            atWheel(wheel, (i + random.nextDouble()) / sparks, 0.0, SPARK_ABOVE);
            throwSpark(SmokeRule.sparkColour(tick.flags), tick.yaw, effects);
        }
    }

    private void grass(
            Drive tick, Wheel wheel, Ground floor, VehicleEffects effects, double share) {
        double chance = tick.smoke * SmokeRule.grassChance(floor.kind, tick.speed);
        effects.wantSmoke(chance, wheel.x, wheel.y, wheel.z);
        if (random.nextDouble() < chance * share) {
            atWheel(wheel, random.nextDouble(), GRASS_ASIDE, GRASS_ABOVE)
                    .flying(
                            -GRASS_BACKWARD.sample(random),
                            GRASS_SIDEWAYS.sample(random),
                            GRASS_UPWARD.sample(random),
                            tick.yaw);
            effects.puff(
                    birth,
                    SmokeRule.argb(GRASS_OPACITY, floor.tint),
                    GRASS_SIZE.sample(random),
                    GRASS_TICKS.sample(random));
        }
    }

    private void mark(Drive tick, Wheel wheel, Ground floor, VehicleEffects effects) {
        Tread tread = TyreMarkRule.tread(tick.kind);
        TyreMarkRule.Trail trail = wheel.trail;
        double way = wheel.way();
        trail.start(tread, wheel.oldX, wheel.oldZ);
        while (trail.next(tread, wheel.x, wheel.z)) {
            // The square shows when the drawn wheel has left it, and never ahead of the wheel.
            double partOfTick = Math.clamp(1.0 - trail.left() / way, 0.0, 1.0);
            double y = Mth.lerp(partOfTick, wheel.oldY, wheel.y);
            if (liesFlat(trail, tread, y, floor)) {
                double height = floor.top + TyreMarkRule.HEIGHT;
                birth.at(partOfTick, trail.middleX(), height, trail.middleZ())
                        .flying(0.0, 0.0, 0.0, 0.0F);
                effects.mark(birth, tread, trail);
            }
        }
    }

    /**
     * Returns whether the ground takes a square of a mark and holds all of it. The top of {@code
     * floor} then is the height of the mark.
     */
    private static boolean liesFlat(TyreMarkRule.Trail trail, Tread tread, double y, Ground floor) {
        double x = trail.middleX();
        double z = trail.middleZ();
        if (!floor.find(x, y, z) || floor.wet || !TyreMarkRule.takesMarks(floor.kind)) {
            return false;
        }
        double top = floor.markTop();
        double reach = MARK_REACH * TyreMarkRule.width(tread);
        for (int side = 0; side < 4; side++) {
            double ahead = side == 0 ? reach : side == 1 ? -reach : 0.0;
            double aside = side == 2 ? reach : side == 3 ? -reach : 0.0;
            boolean holds =
                    floor.find(
                            x + VehicleSpec.offsetX(ahead, aside, trail.yaw()),
                            y,
                            z + VehicleSpec.offsetZ(ahead, aside, trail.yaw()));
            if (!holds || floor.markTop() < top - MARK_EDGE) {
                return false;
            }
        }
        floor.top = top;
        return true;
    }

    /** Puts a birth on the way of a wheel, at a random place up to {@code aside} blocks off it. */
    private VehicleEffects.Birth atWheel(Wheel wheel, double partOfTick, double aside, double up) {
        return birth.at(
                partOfTick,
                Mth.lerp(partOfTick, wheel.oldX, wheel.x) + between(-aside, aside),
                Mth.lerp(partOfTick, wheel.oldY, wheel.y) + up,
                Mth.lerp(partOfTick, wheel.oldZ, wheel.z) + between(-aside, aside));
    }

    /** Throws a spark from the place and at the moment that {@link #birth} has. */
    private void throwSpark(int colour, float yaw, VehicleEffects effects) {
        birth.flying(
                -SPARK_BACKWARD.sample(random),
                SPARK_SIDEWAYS.sample(random),
                SPARK_UPWARD.sample(random),
                yaw);
        effects.spark(birth, colour, SPARK_SIZE.sample(random), SPARK_TICKS.sample(random));
    }

    // ---- The slipstream ----

    private void wind(Drive tick, BodyMotion body, VehicleEffects effects) {
        if (!tick.windLines || !tick.flag(CarModel.SLIPSTREAM)) {
            return;
        }
        BodyMotion.Pose pose = body.pose(1.0F);
        double aside = tick.kind == VehicleKind.TRUCK ? TRUCK_WIND_ASIDE : JEEP_WIND_ASIDE;
        for (int side = -1; side <= 1; side += 2) {
            double partOfTick = random.nextDouble();
            float yaw = Mth.rotLerp((float) partOfTick, tick.oldYaw, tick.yaw);
            double forward = WIND_ALONG.sample(random) * tick.kind.spec().scale();
            pose.moveWithGround(forward, side * aside, WIND_ABOVE.sample(random), point);
            birth.at(
                    partOfTick,
                    Mth.lerp(partOfTick, tick.oldX, tick.x)
                            + VehicleSpec.offsetX(-point.z, -point.x, yaw),
                    Mth.lerp(partOfTick, tick.oldY, tick.y) + point.y,
                    Mth.lerp(partOfTick, tick.oldZ, tick.z)
                            + VehicleSpec.offsetZ(-point.z, -point.x, yaw));
            double speed = WIND_BACKWARD.sample(random);
            double pitch = pose.groundPitch();
            birth.flying(-speed * Math.cos(pitch), 0.0, -speed * Math.sin(pitch), yaw);
            effects.windLine(birth, WIND, WIND_LENGTH.sample(random), WIND_TICKS.sample(random));
        }
    }

    // ---- The landing ----

    /** Throws up dust under each wheel of a car that has landed, as the drawn wheel comes down. */
    private void land(Drive tick, Ground floor, VehicleEffects effects) {
        for (Wheel wheel : wheels) {
            if (wheel.lands && floor.find(wheel.x, wheel.y, wheel.z)) {
                wheel.lands = false;
                hit(tick, floor, effects);
                if (tick.view == VehicleEffects.View.ALL && !floor.wet) {
                    ring(tick, wheel, floor, effects);
                }
            }
        }
    }

    /** The first wheel that comes down shakes the view, and throws the sparks of a bad landing. */
    private void hit(Drive tick, Ground floor, VehicleEffects effects) {
        if (landing == VehicleStatePayload.NO_LANDING) {
            return;
        }
        if (landing == VehicleStatePayload.BAD_LANDING
                && tick.view == VehicleEffects.View.ALL
                && !floor.wet) {
            sparksUnderTheBody(tick, floor.top, effects);
        }
        if (tick.localRider) {
            effects.shakeView();
        }
        landing = VehicleStatePayload.NO_LANDING;
    }

    private void ring(Drive tick, Wheel wheel, Ground floor, VehicleEffects effects) {
        int puffs = (int) Math.round(RING_PUFFS * tick.smoke);
        effects.wantSmoke(puffs, wheel.x, wheel.y, wheel.z);
        for (int i = 0; i < puffs; i++) {
            double angle = 2.0 * Math.PI * i / puffs;
            // The wheel is on the ground at the end of the running tick.
            birth.at(1.0, wheel.x, floor.top + RING_ABOVE, wheel.z)
                    .flying(
                            RING_OUTWARD * Math.cos(angle),
                            RING_OUTWARD * Math.sin(angle),
                            RING_UPWARD.sample(random),
                            tick.yaw);
            effects.landingPuff(
                    birth,
                    SmokeRule.argb(RING_OPACITY, floor.tint),
                    RING_SIZE.sample(random),
                    RING_TICKS.sample(random));
        }
    }

    private void sparksUnderTheBody(Drive tick, double top, VehicleEffects effects) {
        VehicleSpec spec = tick.kind.spec();
        double front = spec.wheelForward()[0];
        double rear = spec.wheelForward()[spec.wheelCount() - 1];
        for (int i = 0; i < LANDING_SPARKS; i++) {
            double forward = between(rear, front);
            double left = between(-0.5, 0.5) * spec.track();
            birth.at(
                    1.0,
                    tick.x + VehicleSpec.offsetX(forward, left, tick.yaw),
                    top + LANDING_SPARK_ABOVE,
                    tick.z + VehicleSpec.offsetZ(forward, left, tick.yaw));
            throwSpark(LANDING_SPARK, tick.yaw, effects);
        }
    }

    private double between(double least, double most) {
        return least + (most - least) * random.nextDouble();
    }

    /**
     * Finds the ground under a drawn wheel: how high it is, what it is made of and its colour. The
     * drawn wheel rolls smoothly over a step that the blocks do not have, so it can be a little
     * above or below them.
     */
    static class Ground {
        /** A wheel that is farther than this from the ground is in the air, in blocks. */
        private static final double REACH = 0.6;

        private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();

        /** The blocks of the level; set only while a tick runs. */
        @Nullable BlockGetter blocks;

        /** The height of the ground in the world, and what it is made of. */
        double top;

        /** The top of the sand, snow or mud that a player sees there; none on other ground. */
        private double looseTop = Double.NEGATIVE_INFINITY;

        GroundKind kind = GroundKind.GRASS;

        /** The colour of its dust. */
        int tint;

        /** Whether it lies under water or another fluid. */
        boolean wet;

        /**
         * Looks for the ground at a place.
         *
         * @param x the lowest point of a wheel
         * @param y the lowest point of a wheel
         * @param z the lowest point of a wheel
         * @return false when the wheel is in the air or beside a wall
         */
        boolean find(double x, double y, double z) {
            int column = Mth.floor(x);
            int row = Mth.floor(z);
            top = Double.NaN;
            looseTop = Double.NEGATIVE_INFINITY;
            wet = false;
            boolean known = false;
            int lowest = Mth.floor(y - REACH) - 1;
            for (int layer = Mth.floor(y + REACH); layer >= lowest; layer--) {
                BlockState state = blocks.getBlockState(cell.set(column, layer, row));
                if (state.isAir()) {
                    continue;
                }
                VoxelShape shape = state.getCollisionShape(blocks, cell);
                if (Double.isNaN(top)) {
                    double height = layer + shape.max(Direction.Axis.Y, z - row, x - column);
                    if (Double.isFinite(height)) {
                        top = height;
                    }
                    FluidState fluid = state.getFluidState();
                    // The water in a slab can be lower than the top of the slab.
                    boolean covers = Double.isNaN(top) || layer + fluid.getOwnHeight() > top;
                    wet |= covers && !fluid.isEmpty();
                }
                if (!known) {
                    // A plant or a carpet does not count, a thin layer of snow does.
                    kind = GroundKind.of(state);
                    tint = SmokeRule.tint(state.getMapColor(blocks, cell).col);
                    known =
                            kind != GroundKind.GRASS
                                    || shape.max(Direction.Axis.Y) > VehicleTerrain.THIN_COVER;
                    if (TyreMarkRule.isLoose(kind)) {
                        looseTop = TyreMarkRule.top(state, blocks, cell, x, z);
                    }
                }
                if (known && !Double.isNaN(top)) {
                    break;
                }
            }
            return Math.abs(top - y) <= REACH;
        }

        /** Returns the height on which a mark lies there, which is what a player sees. */
        double markTop() {
            return Math.max(top, looseTop);
        }
    }
}
