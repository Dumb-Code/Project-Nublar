package net.dumbcode.projectnublar.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The keys of the vehicles (F4.3), under {@code vehicles} in two files. The server file ({@link
 * NublarConfig#SERVER_FILE}) holds how each vehicle drives, {@link #handling}, and what holds for
 * all of them; the server sends it to each client, so the client that drives uses the server's
 * values. {@link NublarConfig#vehicles()} gives the one instance. The client file ({@link
 * NublarConfig#CLIENT_FILE}) holds what each player sees and hears in his own game, {@link
 * #looks()}.
 *
 * <p>Each getter reads the loaded value, so a reload reaches the next call. While its file is not
 * loaded, it returns the default of its key. The defaults of the handling are the start records of
 * {@link VehicleHandling}.
 *
 * <p>The loader holds a number inside the range of its key, but it lets {@code nan} through. A
 * getter then returns the default too. Only {@link #headlightDarkLevel()} and {@link
 * Looks#headlightCars()} return 0, which their ranges allow.
 *
 * <p>Thread-safe: it holds no changing state of its own, and the server thread and the client
 * thread only read the values that the loader's thread loads.
 */
public final class VehicleConfig {
    private static final String SECTION = "vehicles";
    private static final String TUNED = "Start value, tuned in game.";
    private static final int MOST_TICKS = 200;

    /** The vehicles that have keys of their own, in the order of the file. */
    private static final List<Vehicle> VEHICLES =
            List.of(
                    new Vehicle("jeep", VehicleHandling.JEEP_START),
                    new Vehicle("truck", VehicleHandling.TRUCK_START));

    private final Map<String, HandlingKeys> handling = new LinkedHashMap<>();
    private final ModConfigSpec.DoubleValue pushFullResistance;
    private final ModConfigSpec.DoubleValue pushNudgeMinWidth;
    private final ModConfigSpec.IntValue serverCheckBudgetTicks;
    private final ModConfigSpec.IntValue headlightDarkLevel;

    /**
     * Defines the {@code vehicles} block in the server spec. The server holder of {@link
     * NublarConfig} calls it once.
     */
    VehicleConfig(ModConfigSpec.Builder builder) {
        builder.push(SECTION);
        for (Vehicle vehicle : VEHICLES) {
            builder.push(vehicle.name());
            handling.put(vehicle.name(), new HandlingKeys(builder, vehicle.start()));
            builder.pop();
        }
        pushFullResistance =
                builder.comment(
                                "The knockback resistance from which an animal stops a",
                                "vehicle as a wall does and can move a parked one, 0 to 1.",
                                TUNED)
                        .defineInRange("push.full_resistance", 0.95, 0.0, 1.0);
        pushNudgeMinWidth =
                builder.comment(
                                "The width in blocks from which a lighter animal shoves a",
                                "parked vehicle a little. A cow is 0.9 wide.",
                                TUNED)
                        .defineInRange("push.nudge_min_width", 0.9, 0.0, 8.0);
        serverCheckBudgetTicks =
                builder.comment(
                                "The ticks of driving that the server saves up for a driver",
                                "whose packets come late. The default is the highest value.",
                                "With a lower value a changed client can jump less far, but a",
                                "driver with a bad connection is set back more often.",
                                TUNED)
                        .defineInRange("server_check.budget_ticks", 10, 1, 10);
        headlightDarkLevel =
                builder.comment(
                                "The headlights go on by themselves when the light level at",
                                "the vehicle is below this. At 0 only the key turns them on.",
                                TUNED)
                        .defineInRange("headlight_dark_level", 7, 0, 15);
        builder.pop();
    }

    /**
     * Returns the driving values of one vehicle as one immutable record. It is built new at each
     * call: keep it, and drop it when {@link #onHandlingChange} says so.
     *
     * @param vehicle the name of the vehicle's section in the file: {@code jeep} or {@code truck}
     * @throws IllegalArgumentException if no vehicle with this name has keys
     */
    public VehicleHandling handling(String vehicle) {
        HandlingKeys keys = handling.get(vehicle);
        if (keys == null) {
            throw new IllegalArgumentException(
                    "No handling keys for the vehicle "
                            + vehicle
                            + ", only for "
                            + handling.keySet());
        }
        return keys.read();
    }

    /**
     * Returns the knockback resistance from which an animal stops a vehicle and moves a parked one
     * ({@code vehicles.push.full_resistance}), 0 to 1.
     */
    public double pushFullResistance() {
        return serverValue(pushFullResistance);
    }

    /**
     * Returns the box width in blocks from which a lighter animal shoves a parked vehicle ({@code
     * vehicles.push.nudge_min_width}), 0 to 8.
     */
    public double pushNudgeMinWidth() {
        return serverValue(pushNudgeMinWidth);
    }

    /**
     * Returns the ticks of way and of turn that the server's guard saves up for late packets
     * ({@code vehicles.server_check.budget_ticks}), 1 to 10.
     */
    public int serverCheckBudgetTicks() {
        return serverValue(serverCheckBudgetTicks);
    }

    /**
     * Returns the raw brightness below which the headlights go on by themselves ({@code
     * vehicles.headlight_dark_level}), 0 to 15. The value {@code nan} in the file counts as 0.
     */
    public int headlightDarkLevel() {
        return serverValue(headlightDarkLevel);
    }

    /** Returns what this player sees of the vehicles: the values of the client file. */
    public static Looks looks() {
        return NublarConfig.vehicleLooks();
    }

    /**
     * Adds the action that drops the kept records of {@link #handling}. It runs after each load and
     * reload of the server file, on a client also when the server's values arrive, and after a load
     * of the species or gene data ({@link RuleReloads#onChange}). Add it once, at set-up.
     *
     * @param dropCaches runs on the thread that loads, which can be the file watcher's: it must be
     *     safe for each thread
     * @throws NullPointerException if {@code dropCaches} is null
     */
    public static void onHandlingChange(Runnable dropCaches) {
        RuleReloads.onChange(dropCaches);
    }

    private static double serverValue(ModConfigSpec.DoubleValue setting) {
        return read(NublarConfig.SERVER_SPEC, setting);
    }

    private static int serverValue(ModConfigSpec.IntValue setting) {
        return read(NublarConfig.SERVER_SPEC, setting);
    }

    private static boolean serverValue(ModConfigSpec.BooleanValue setting) {
        return NublarConfig.SERVER_SPEC.isLoaded() ? setting.getAsBoolean() : setting.getDefault();
    }

    /** The loader's range correction leaves NaN in the file, so this read gives the default. */
    private static double read(ModConfigSpec file, ModConfigSpec.DoubleValue setting) {
        if (!file.isLoaded()) {
            return setting.getDefault();
        }
        double value = setting.getAsDouble();
        return Double.isNaN(value) ? setting.getDefault() : value;
    }

    /**
     * The loader's range correction leaves NaN in the file here too, and it reads as 0. So a value
     * outside the range of its key gives the default.
     */
    private static int read(ModConfigSpec file, ModConfigSpec.IntValue setting) {
        if (!file.isLoaded()) {
            return setting.getDefault();
        }
        Integer value = setting.get();
        return setting.getSpec().getRange().test(value) ? value : setting.getDefault();
    }

    /** One vehicle: the name of its section and the defaults of its keys. */
    private record Vehicle(String name, VehicleHandling start) {}

    /** The keys of one vehicle, one group for each part of its {@link VehicleHandling}. */
    private static final class HandlingKeys {
        private final EngineKeys engine;
        private final SteeringKeys steering;
        private final DriftKeys drift;
        private final SlipstreamKeys slipstream;
        private final AirKeys air;
        private final GroundKeys ground;
        private final HitKeys hits;
        private final ExtraKeys extras;

        private HandlingKeys(ModConfigSpec.Builder builder, VehicleHandling start) {
            engine = new EngineKeys(builder, start.engine());
            steering = new SteeringKeys(builder, start.steering());
            drift = new DriftKeys(builder, start.drift());
            slipstream = new SlipstreamKeys(builder, start.slipstream());
            air = new AirKeys(builder, start.air());
            ground = new GroundKeys(builder, start.ground());
            hits = new HitKeys(builder, start.hits());
            extras = new ExtraKeys(builder, start.extras());
        }

        private VehicleHandling read() {
            return new VehicleHandling(
                    engine.read(),
                    steering.read(),
                    drift.read(),
                    slipstream.read(),
                    air.read(),
                    ground.read(),
                    hits.read(),
                    extras.read());
        }
    }

    /** The keys of {@link VehicleHandling.Engine}: gas, brake and reverse. */
    private static final class EngineKeys {
        private final ModConfigSpec.DoubleValue topSpeed;
        private final ModConfigSpec.DoubleValue secondsToTopSpeed;
        private final ModConfigSpec.DoubleValue engineTrim;
        private final ModConfigSpec.DoubleValue reverseShare;
        private final ModConfigSpec.DoubleValue braking;
        private final ModConfigSpec.DoubleValue hardBrakeShare;
        private final ModConfigSpec.DoubleValue coasting;

        private EngineKeys(ModConfigSpec.Builder builder, VehicleHandling.Engine start) {
            topSpeed =
                    builder.comment(
                                    "The top speed on a road, in blocks per second. A boost adds",
                                    "to it, but no vehicle is ever faster than 44.",
                                    TUNED)
                            .defineInRange(
                                    "top_speed", start.topSpeed(), 5.0, VehicleHandling.MAX_SPEED);
            secondsToTopSpeed =
                    builder.comment(
                                    "The seconds from rest to 95 % of the top speed. A lower",
                                    "value pulls away faster.", TUNED)
                            .defineInRange(
                                    "seconds_to_top_speed", start.secondsToTopSpeed(), 0.5, 30.0);
            engineTrim =
                    builder.comment(
                                    "A fine factor on the pull of the engine. It makes the time",
                                    "of seconds_to_top_speed exact.",
                                    TUNED)
                            .defineInRange("engine_trim", start.engineTrim(), 1.0, 1.1);
            reverseShare =
                    builder.comment("The top speed in reverse, as a part of top_speed.", TUNED)
                            .defineInRange("reverse_share", start.reverseShare(), 0.0, 1.0);
            braking =
                    builder.comment(
                                    "The speed that the brake takes away each second, in blocks",
                                    "per second.",
                                    TUNED)
                            .defineInRange("braking", start.braking(), 1.0, 60.0);
            hardBrakeShare =
                    builder.comment(
                                    "A brake that starts above this part of top_speed leaves tire",
                                    "marks under every wheel.",
                                    TUNED)
                            .defineInRange("hard_brake_share", start.hardBrakeShare(), 0.1, 1.0);
            coasting =
                    builder.comment(
                                    "The speed that a rolling vehicle loses each second while the",
                                    "driver holds no key, in blocks per second.",
                                    TUNED)
                            .defineInRange("coasting", start.coasting(), 0.0, 20.0);
        }

        private VehicleHandling.Engine read() {
            return new VehicleHandling.Engine(
                    serverValue(topSpeed),
                    serverValue(secondsToTopSpeed),
                    serverValue(engineTrim),
                    serverValue(reverseShare),
                    serverValue(braking),
                    serverValue(hardBrakeShare),
                    serverValue(coasting));
        }
    }

    /** The keys of {@link VehicleHandling.Steering}. */
    private static final class SteeringKeys {
        private final ModConfigSpec.DoubleValue steeringSharpness;
        private final ModConfigSpec.DoubleValue maxWheelAngle;
        private final ModConfigSpec.DoubleValue grip;

        private SteeringKeys(ModConfigSpec.Builder builder, VehicleHandling.Steering start) {
            steeringSharpness =
                    builder.comment(
                                    "How fast the front wheels turn. At 1 they reach the full",
                                    "angle in 4 ticks; at a higher value they are faster.",
                                    TUNED)
                            .defineInRange(
                                    "steering_sharpness", start.steeringSharpness(), 0.5, 1.8);
            maxWheelAngle =
                    builder.comment(
                                    "The largest angle of the front wheels, in degrees. Only a",
                                    "slow vehicle reaches it.",
                                    TUNED)
                            .defineInRange("max_wheel_angle", start.maxWheelAngle(), 10.0, 45.0);
            grip =
                    builder.comment(
                                    "How hard the tires hold the vehicle in a turn, in blocks per",
                                    "second, each second. A higher value gives tighter turns at",
                                    "speed.",
                                    TUNED)
                            .defineInRange("grip", start.grip(), 2.0, 40.0);
        }

        private VehicleHandling.Steering read() {
            return new VehicleHandling.Steering(
                    serverValue(steeringSharpness), serverValue(maxWheelAngle), serverValue(grip));
        }
    }

    /** The keys of {@link VehicleHandling.Drift}, with its boosts and the burnout start. */
    private static final class DriftKeys {
        private final ModConfigSpec.BooleanValue enabled;
        private final ModConfigSpec.DoubleValue driftSlide;
        private final ModConfigSpec.DoubleValue driftMinSpeed;
        private final ModConfigSpec.DoubleValue driftSpeedLoss;
        private final ModConfigSpec.IntValue driftSmallTicks;
        private final ModConfigSpec.IntValue driftFullTicks;
        private final ModConfigSpec.DoubleValue driftBoost;
        private final ModConfigSpec.IntValue driftBoostSmallTicks;
        private final ModConfigSpec.IntValue driftBoostFullTicks;
        private final ModConfigSpec.IntValue burnoutBoostTicks;

        @SuppressWarnings("checkstyle:methodlength")
        private DriftKeys(ModConfigSpec.Builder builder, VehicleHandling.Drift start) {
            enabled =
                    builder.comment(
                                    "The vehicle drifts when the driver steers with the handbrake",
                                    "held. When this is off, the handbrake only brakes.")
                            .define("drift", start.enabled());
            driftSlide =
                    builder.comment(
                                    "How far the vehicle turns sideways in a drift, in degrees.",
                                    TUNED)
                            .defineInRange("drift_slide", start.driftSlide(), 10.0, 50.0);
            driftMinSpeed =
                    builder.comment(
                                    "A drift starts above this part of top_speed and ends below",
                                    "it.",
                                    TUNED)
                            .defineInRange("drift_min_speed", start.driftMinSpeed(), 0.1, 1.0);
            driftSpeedLoss =
                    builder.comment(
                                    "The part of its speed that a drifting vehicle loses each",
                                    "second with the gas held.",
                                    TUNED)
                            .defineInRange("drift_speed_loss", start.driftSpeedLoss(), 0.0, 0.5);
            driftSmallTicks =
                    builder.comment("The ticks of drift that charge the small boost.", TUNED)
                            .defineInRange(
                                    "drift_small_ticks", start.driftSmallTicks(), 1, MOST_TICKS);
            driftFullTicks =
                    builder.comment("The ticks of drift that charge the full boost.", TUNED)
                            .defineInRange(
                                    "drift_full_ticks", start.driftFullTicks(), 1, MOST_TICKS);
            driftBoost =
                    builder.comment(
                                    "The extra speed of a boost after a drift or a burnout start,",
                                    "as a part of top_speed.",
                                    TUNED)
                            .defineInRange("drift_boost", start.driftBoost(), 0.05, 0.6);
            driftBoostSmallTicks =
                    builder.comment("The ticks that the small boost lasts.", TUNED)
                            .defineInRange(
                                    "drift_boost_small_ticks",
                                    start.driftBoostSmallTicks(),
                                    1,
                                    MOST_TICKS);
            driftBoostFullTicks =
                    builder.comment("The ticks that the full boost lasts.", TUNED)
                            .defineInRange(
                                    "drift_boost_full_ticks",
                                    start.driftBoostFullTicks(),
                                    1,
                                    MOST_TICKS);
            burnoutBoostTicks =
                    builder.comment(
                                    "The ticks that the boost of a burnout start lasts. The",
                                    "driver holds gas and brake at rest and lets the brake go.",
                                    TUNED)
                            .defineInRange(
                                    "burnout_boost_ticks",
                                    start.burnoutBoostTicks(),
                                    1,
                                    MOST_TICKS);
        }

        private VehicleHandling.Drift read() {
            return new VehicleHandling.Drift(
                    serverValue(driftSlide),
                    serverValue(driftMinSpeed),
                    serverValue(driftSpeedLoss),
                    serverValue(driftSmallTicks),
                    serverValue(driftFullTicks),
                    serverValue(driftBoost),
                    serverValue(driftBoostSmallTicks),
                    serverValue(driftBoostFullTicks),
                    serverValue(burnoutBoostTicks),
                    serverValue(enabled));
        }
    }

    /** The keys of {@link VehicleHandling.Slipstream}. */
    private static final class SlipstreamKeys {
        private final ModConfigSpec.DoubleValue slipstreamRange;
        private final ModConfigSpec.DoubleValue slipstreamHalfWidth;
        private final ModConfigSpec.IntValue slipstreamTicks;
        private final ModConfigSpec.IntValue slipstreamKeepTicks;
        private final ModConfigSpec.DoubleValue slipstreamBoost;

        private SlipstreamKeys(ModConfigSpec.Builder builder, VehicleHandling.Slipstream start) {
            slipstreamRange =
                    builder.comment(
                                    "How far ahead the tail of another vehicle can be, in blocks,",
                                    "to pull this one along in its slipstream.",
                                    TUNED)
                            .defineInRange("slipstream_range", start.slipstreamRange(), 0.0, 16.0);
            slipstreamHalfWidth =
                    builder.comment(
                                    "How far to the side that tail can be, in blocks. At 0 there",
                                    "is no slipstream.",
                                    TUNED)
                            .defineInRange(
                                    "slipstream_half_width",
                                    start.slipstreamHalfWidth(),
                                    0.0,
                                    16.0);
            slipstreamTicks =
                    builder.comment(
                                    "The ticks behind the other vehicle until the boost of the",
                                    "slipstream starts.",
                                    TUNED)
                            .defineInRange(
                                    "slipstream_ticks", start.slipstreamTicks(), 1, MOST_TICKS);
            slipstreamKeepTicks =
                    builder.comment(
                                    "The ticks that this boost still lasts after the vehicle",
                                    "leaves the slipstream.",
                                    TUNED)
                            .defineInRange(
                                    "slipstream_keep_ticks",
                                    start.slipstreamKeepTicks(),
                                    1,
                                    MOST_TICKS);
            slipstreamBoost =
                    builder.comment(
                                    "The extra speed in a slipstream, as a part of top_speed.",
                                    TUNED)
                            .defineInRange("slipstream_boost", start.slipstreamBoost(), 0.0, 0.6);
        }

        private VehicleHandling.Slipstream read() {
            return new VehicleHandling.Slipstream(
                    serverValue(slipstreamRange),
                    serverValue(slipstreamHalfWidth),
                    serverValue(slipstreamTicks),
                    serverValue(slipstreamKeepTicks),
                    serverValue(slipstreamBoost));
        }
    }

    /** The keys of {@link VehicleHandling.Air}: jumps, landings and falls. */
    private static final class AirKeys {
        private final ModConfigSpec.DoubleValue airLaunchMax;
        private final ModConfigSpec.DoubleValue airTiltMax;
        private final ModConfigSpec.DoubleValue airTiltRate;
        private final ModConfigSpec.DoubleValue airNoseDrop;
        private final ModConfigSpec.DoubleValue badLandingDegrees;
        private final ModConfigSpec.DoubleValue badLandingSpeed;
        private final ModConfigSpec.DoubleValue downhillHold;
        private final ModConfigSpec.DoubleValue fallSafeBlocks;
        private final ModConfigSpec.DoubleValue fallDamageShare;

        @SuppressWarnings("checkstyle:methodlength")
        private AirKeys(ModConfigSpec.Builder builder, VehicleHandling.Air start) {
            airLaunchMax =
                    builder.comment(
                                    "The largest upward speed at the top of a ramp, in blocks per",
                                    "tick. A higher value gives higher jumps.",
                                    TUNED)
                            .defineInRange("air_launch_max", start.airLaunchMax(), 0.0, 1.4);
            airTiltMax =
                    builder.comment(
                                    "How far gas and brake tilt the nose in the air, in degrees.",
                                    TUNED)
                            .defineInRange("air_tilt_max", start.airTiltMax(), 0.0, 45.0);
            airTiltRate =
                    builder.comment(
                                    "How fast gas and brake tilt the nose in the air, in degrees",
                                    "per tick.",
                                    TUNED)
                            .defineInRange("air_tilt_rate", start.airTiltRate(), 0.0, 10.0);
            airNoseDrop =
                    builder.comment(
                                    "How fast the nose drops by itself in the air, in degrees per",
                                    "tick.",
                                    TUNED)
                            .defineInRange("air_nose_drop", start.airNoseDrop(), 0.0, 5.0);
            badLandingDegrees =
                    builder.comment(
                                    "A landing is bad when the vehicle is tilted against the",
                                    "ground by more than this, in degrees.",
                                    TUNED)
                            .defineInRange(
                                    "bad_landing_degrees", start.badLandingDegrees(), 5.0, 90.0);
            badLandingSpeed =
                    builder.comment(
                                    "The part of its speed that the vehicle keeps after a bad",
                                    "landing.",
                                    TUNED)
                            .defineInRange("bad_landing_speed", start.badLandingSpeed(), 0.0, 1.0);
            downhillHold =
                    builder.comment(
                                    "How far the ground can drop under the wheels before the",
                                    "vehicle leaves it, in blocks. A higher value holds it on",
                                    "steeper ways down.",
                                    TUNED)
                            .defineInRange("downhill_hold", start.downhillHold(), 0.0, 2.0);
            fallSafeBlocks =
                    builder.comment(
                                    "The riders take no damage when the vehicle falls this far or",
                                    "less, in blocks.",
                                    TUNED)
                            .defineInRange("fall_safe_blocks", start.fallSafeBlocks(), 0.0, 64.0);
            fallDamageShare =
                    builder.comment(
                                    "The part of the vanilla fall damage that the riders take",
                                    "after a longer fall. At 0 they take none.",
                                    TUNED)
                            .defineInRange("fall_damage_share", start.fallDamageShare(), 0.0, 1.0);
        }

        private VehicleHandling.Air read() {
            return new VehicleHandling.Air(
                    serverValue(airLaunchMax),
                    serverValue(airTiltMax),
                    serverValue(airTiltRate),
                    serverValue(airNoseDrop),
                    serverValue(badLandingDegrees),
                    serverValue(badLandingSpeed),
                    serverValue(downhillHold),
                    serverValue(fallSafeBlocks),
                    serverValue(fallDamageShare));
        }
    }

    /** The keys of {@link VehicleHandling.GroundTable}: what each ground and water do. */
    private static final class GroundKeys {
        private final SurfaceKeys road;
        private final SurfaceKeys grass;
        private final SurfaceKeys dirt;
        private final SurfaceKeys sand;
        private final SurfaceKeys mud;
        private final SurfaceKeys ice;
        private final ModConfigSpec.DoubleValue wadeSpeedShare;
        private final ModConfigSpec.DoubleValue deepWaterSpeed;

        private GroundKeys(ModConfigSpec.Builder builder, VehicleHandling.GroundTable start) {
            road =
                    SurfaceKeys.define(
                            builder, "road", "a road (building blocks and paths)", start.road());
            grass =
                    SurfaceKeys.define(
                            builder, "grass", "grass and on each other ground", start.grass());
            dirt = SurfaceKeys.define(builder, "dirt", "dirt", start.dirt());
            sand = SurfaceKeys.define(builder, "sand", "sand", start.sand());
            mud = SurfaceKeys.define(builder, "mud", "mud", start.mud());
            ice = SurfaceKeys.define(builder, "ice", "ice", start.ice());
            wadeSpeedShare =
                    builder.comment(
                                    "The part of its speed that the vehicle keeps in water less",
                                    "than 1 block deep.",
                                    TUNED)
                            .defineInRange("wade_speed_share", start.wadeSpeedShare(), 0.0, 1.0);
            deepWaterSpeed =
                    builder.comment(
                                    "The top speed on the bottom of water 2 blocks deep, in blocks",
                                    "per second. In water of 3 blocks the engine stalls.",
                                    TUNED)
                            .defineInRange("deep_water_speed", start.deepWaterSpeed(), 0.0, 20.0);
        }

        private VehicleHandling.GroundTable read() {
            return new VehicleHandling.GroundTable(
                    road.read(),
                    grass.read(),
                    dirt.read(),
                    sand.read(),
                    mud.read(),
                    ice.read(),
                    serverValue(wadeSpeedShare),
                    serverValue(deepWaterSpeed));
        }
    }

    /** The two keys of one ground, {@code ground.<name>.speed} and {@code .grip}. */
    private record SurfaceKeys(ModConfigSpec.DoubleValue speed, ModConfigSpec.DoubleValue grip) {
        private static final double LOWEST = 0.1;
        private static final double HIGHEST = 1.5;

        private static SurfaceKeys define(
                ModConfigSpec.Builder builder,
                String name,
                String place,
                VehicleHandling.Surface start) {
            String path = "ground." + name + ".";
            return new SurfaceKeys(
                    builder.comment(
                                    "The top speed on " + place + ",",
                                    "as a part of top_speed.",
                                    TUNED)
                            .defineInRange(path + "speed", start.speed(), LOWEST, HIGHEST),
                    builder.comment(
                                    "The hold of the tires on " + place + ",",
                                    "as a part of the key grip.",
                                    TUNED)
                            .defineInRange(path + "grip", start.grip(), LOWEST, HIGHEST));
        }

        private VehicleHandling.Surface read() {
            return new VehicleHandling.Surface(serverValue(speed), serverValue(grip));
        }
    }

    /** The keys of {@link VehicleHandling.Hits}: animals, leaves and other vehicles. */
    private static final class HitKeys {
        private static final double MOST_DAMAGE = 100.0;
        private static final double MOST_PUSH_SPEED = 10.0;

        private final ModConfigSpec.DoubleValue hurtSpeed;
        private final ModConfigSpec.DoubleValue hurtDamageMin;
        private final ModConfigSpec.DoubleValue hurtDamageMax;
        private final ModConfigSpec.DoubleValue foliageBreakSpeed;
        private final ModConfigSpec.DoubleValue foliageSlowdown;
        private final ModConfigSpec.DoubleValue pushSpeed;
        private final ModConfigSpec.DoubleValue animalPushSpeed;
        private final ModConfigSpec.DoubleValue animalNudgeSpeed;

        @SuppressWarnings("checkstyle:methodlength")
        private HitKeys(ModConfigSpec.Builder builder, VehicleHandling.Hits start) {
            hurtSpeed =
                    builder.comment(
                                    "The vehicle hurts what it hits from this part of top_speed",
                                    "on.",
                                    TUNED)
                            .defineInRange("hurt_speed", start.hurtSpeed(), 0.1, 1.0);
            hurtDamageMin =
                    builder.comment("The damage of a hit at hurt_speed, in half hearts.", TUNED)
                            .defineInRange(
                                    "hurt_damage_min", start.hurtDamageMin(), 0.0, MOST_DAMAGE);
            hurtDamageMax =
                    builder.comment("The damage of a hit at top speed, in half hearts.", TUNED)
                            .defineInRange(
                                    "hurt_damage_max", start.hurtDamageMax(), 0.0, MOST_DAMAGE);
            foliageBreakSpeed =
                    builder.comment(
                                    "The vehicle breaks leaves and vines above this speed, in",
                                    "blocks per second.",
                                    TUNED)
                            .defineInRange(
                                    "foliage_break_speed",
                                    start.foliageBreakSpeed(),
                                    0.0,
                                    VehicleHandling.MAX_SPEED);
            foliageSlowdown =
                    builder.comment(
                                    "The speed that the vehicle loses each second while leaves",
                                    "break, in blocks per second.",
                                    TUNED)
                            .defineInRange("foliage_slowdown", start.foliageSlowdown(), 0.0, 40.0);
            pushSpeed =
                    builder.comment(
                                    "How fast this vehicle moves when another vehicle pushes it,",
                                    "in blocks per second.",
                                    TUNED)
                            .defineInRange("push_speed", start.pushSpeed(), 0.0, MOST_PUSH_SPEED);
            animalPushSpeed =
                    builder.comment(
                                    "How fast a heavy animal moves this vehicle when it is",
                                    "parked, in blocks per second.",
                                    TUNED)
                            .defineInRange(
                                    "animal_push_speed",
                                    start.animalPushSpeed(),
                                    0.0,
                                    MOST_PUSH_SPEED);
            animalNudgeSpeed =
                    builder.comment(
                                    "How fast an animal of about the size of a cow moves this",
                                    "vehicle when it is parked, in blocks per second.",
                                    TUNED)
                            .defineInRange(
                                    "animal_nudge_speed",
                                    start.animalNudgeSpeed(),
                                    0.0,
                                    MOST_PUSH_SPEED);
        }

        private VehicleHandling.Hits read() {
            return new VehicleHandling.Hits(
                    serverValue(hurtSpeed),
                    serverValue(hurtDamageMin),
                    serverValue(hurtDamageMax),
                    serverValue(foliageBreakSpeed),
                    serverValue(foliageSlowdown),
                    serverValue(pushSpeed),
                    serverValue(animalPushSpeed),
                    serverValue(animalNudgeSpeed));
        }
    }

    /** The keys of {@link VehicleHandling.Extras}: the winch and the outside view. */
    private static final class ExtraKeys {
        private final ModConfigSpec.DoubleValue winchRange;
        private final ModConfigSpec.DoubleValue winchSpeed;
        private final ModConfigSpec.DoubleValue winchLiftSpeed;
        private final ModConfigSpec.DoubleValue cameraDistance;

        private ExtraKeys(ModConfigSpec.Builder builder, VehicleHandling.Extras start) {
            winchRange =
                    builder.comment(
                                    "How far the winch cable reaches, in blocks. At 0 the vehicle",
                                    "has no winch.",
                                    TUNED)
                            .defineInRange("winch_range", start.winchRange(), 0.0, 32.0);
            winchSpeed =
                    builder.comment(
                                    "How fast the winch pulls the vehicle, in blocks per second.",
                                    TUNED)
                            .defineInRange("winch_speed", start.winchSpeed(), 0.0, 10.0);
            winchLiftSpeed =
                    builder.comment(
                                    "How fast the winch lifts the vehicle out of a hole, in",
                                    "blocks per second.",
                                    TUNED)
                            .defineInRange("winch_lift_speed", start.winchLiftSpeed(), 0.0, 10.0);
            cameraDistance =
                    builder.comment(
                                    "How far the outside view is from the vehicle, in blocks.",
                                    TUNED)
                            .defineInRange("camera_distance", start.cameraDistance(), 1.0, 32.0);
        }

        private VehicleHandling.Extras read() {
            return new VehicleHandling.Extras(
                    serverValue(winchRange),
                    serverValue(winchSpeed),
                    serverValue(winchLiftSpeed),
                    serverValue(cameraDistance));
        }
    }

    /**
     * What each player sees and hears of the vehicles in his own game ({@code vehicles} in the
     * client file). No server reads or sends it. The getters are cheap enough for each frame. Call
     * them on the client only: a dedicated server has no client file, and they give the defaults
     * there.
     */
    public static final class Looks {
        private final ModConfigSpec.EnumValue<BodySprings.Setting> bodyMovement;
        private final ModConfigSpec.BooleanValue driverHands;
        private final ModConfigSpec.BooleanValue driverViewTilt;
        private final ModConfigSpec.BooleanValue viewShake;
        private final ModConfigSpec.BooleanValue viewRecentre;
        private final ModConfigSpec.BooleanValue fovChange;
        private final ModConfigSpec.BooleanValue headlightBeam;
        private final ModConfigSpec.BooleanValue headlightSoftLight;
        private final ModConfigSpec.BooleanValue headlightRealLight;
        private final ModConfigSpec.IntValue headlightCars;
        private final ModConfigSpec.BooleanValue tailLightGlow;
        private final ModConfigSpec.DoubleValue driftSmoke;
        private final ModConfigSpec.BooleanValue tyreMarks;
        private final ModConfigSpec.BooleanValue slipstreamLines;
        private final ModConfigSpec.BooleanValue slipstreamSound;
        private final ModConfigSpec.BooleanValue slipstreamView;
        private final ModConfigSpec.BooleanValue keyList;
        private final ModConfigSpec.BooleanValue speedDisplay;

        /**
         * Defines the {@code vehicles} block in the client spec. The client holder of {@link
         * NublarConfig} calls it once.
         */
        @SuppressWarnings("checkstyle:methodlength")
        Looks(ModConfigSpec.Builder builder) {
            builder.push(SECTION);
            bodyMovement =
                    builder.comment(
                                    "How much the body of a vehicle dips, leans and bounces when",
                                    "it starts, stops, turns and lands. OFF also stops the shake",
                                    "of a running engine.")
                            .defineEnum("body_movement", BodySprings.Setting.STRONG);
            driverHands =
                    builder.comment(
                                    "Show your hands on the steering wheel while you drive in",
                                    "first person.")
                            .define("driver_hands", true);
            driverViewTilt =
                    builder.comment("Tilt your view a little with the vehicle while you drive.")
                            .define("driver_view_tilt", true);
            viewShake =
                    builder.comment("Shake your view when your vehicle lands.")
                            .define("view_shake", true);
            viewRecentre =
                    builder.comment(
                                    "Turn your view back to straight ahead a moment after you",
                                    "last moved the mouse, while you drive.")
                            .define("view_recentre", true);
            fovChange =
                    builder.comment(
                                    "Widen your view at speed and in a boost. The vanilla setting",
                                    "FOV Effects scales it too.")
                            .define("fov_change", true);
            headlightBeam =
                    builder.comment("Show a beam in the air in front of headlights that are on.")
                            .define("headlight_beam", true);
            headlightSoftLight =
                    builder.comment(
                                    "Show a soft, even light on the ground in front of headlights",
                                    "that are on.")
                            .define("headlight_soft_light", true);
            headlightRealLight =
                    builder.comment(
                                    "Headlights that are on give real light on walls and animals,",
                                    "and on the ground. It moves in steps of 2 blocks. Turn it off",
                                    "when the game stutters at night near vehicles.")
                            .define("headlight_real_light", true);
            headlightCars =
                    builder.comment(
                                    "How many vehicles near you light up the ground, the nearest",
                                    "ones first. They have the soft light. The real light comes",
                                    "from the two nearest of them only, your own one first: for",
                                    "it the game builds the land around a moving vehicle again",
                                    "and again. A lower value costs less frame time.")
                            .defineInRange("headlight_cars", 4, 0, 8);
            tailLightGlow =
                    builder.comment(
                                    "Show a red glow at the rear lights and on the ground behind",
                                    "them. It is stronger while the driver brakes.")
                            .define("tail_light_glow", true);
            driftSmoke =
                    builder.comment(
                                    "How much smoke comes from tires and exhausts, 0 to 1. At 0",
                                    "there is none.")
                            .defineInRange("drift_smoke", 1.0, 0.0, 1.0);
            tyreMarks =
                    builder.comment("Show the tire marks of a drift and of a hard brake.")
                            .define("tyre_marks", true);
            slipstreamLines =
                    builder.comment("Show lines of wind around a vehicle in a slipstream.")
                            .define("slipstream_lines", true);
            slipstreamSound =
                    builder.comment(
                                    "Play the sound of wind while you ride in a vehicle that is in",
                                    "a slipstream. You do not hear the wind of other vehicles.")
                            .define("slipstream_sound", true);
            slipstreamView =
                    builder.comment(
                                    "Widen your view while a slipstream pulls your vehicle. A",
                                    "boost after a drift or a burnout still widens it. The extra",
                                    "speed is the same with this on and off.")
                            .define("slipstream_view", true);
            keyList =
                    builder.comment("Show the list of the vehicle keys while your vehicle stands.")
                            .define("key_list", true);
            speedDisplay =
                    builder.comment(
                                    "Show your speed in the corner of the screen while you drive,",
                                    "in blocks per second.")
                            .define("speed_display", true);
            builder.pop();
        }

        /** Returns how much the body of a vehicle moves ({@code vehicles.body_movement}). */
        public BodySprings.Setting bodyMovement() {
            return isLoaded() ? bodyMovement.get() : bodyMovement.getDefault();
        }

        /** Returns whether the driver sees his hands on the wheel ({@code driver_hands}). */
        public boolean driverHands() {
            return isOn(driverHands);
        }

        /** Returns whether the driver's view tilts with the body ({@code driver_view_tilt}). */
        public boolean driverViewTilt() {
            return isOn(driverViewTilt);
        }

        /** Returns whether a landing shakes the view ({@code view_shake}). */
        public boolean viewShake() {
            return isOn(viewShake);
        }

        /** Returns whether the driver's view turns back to the front ({@code view_recentre}). */
        public boolean viewRecentre() {
            return isOn(viewRecentre);
        }

        /** Returns whether speed and a boost widen the view ({@code fov_change}). */
        public boolean fovChange() {
            return isOn(fovChange);
        }

        /** Returns whether headlights show a beam in the air ({@code headlight_beam}). */
        public boolean headlightBeam() {
            return isOn(headlightBeam);
        }

        /** Returns whether headlights light the road softly ({@code headlight_soft_light}). */
        public boolean headlightSoftLight() {
            return isOn(headlightSoftLight);
        }

        /**
         * Returns whether headlights give real light on walls, animals and the ground ({@code
         * headlight_real_light}).
         */
        public boolean headlightRealLight() {
            return isOn(headlightRealLight);
        }

        /**
         * Returns how many of the nearest vehicles light up the ground with the soft light ({@code
         * headlight_cars}), 0 to 8. The nearest two of them have the real light too. The value
         * {@code nan} in the file counts as 0.
         */
        public int headlightCars() {
            return read(NublarConfig.CLIENT_SPEC, headlightCars);
        }

        /** Returns whether the rear lights glow red ({@code tail_light_glow}). */
        public boolean tailLightGlow() {
            return isOn(tailLightGlow);
        }

        /** Returns the share of the smoke that shows ({@code drift_smoke}), 0 to 1. */
        public double driftSmoke() {
            return read(NublarConfig.CLIENT_SPEC, driftSmoke);
        }

        /** Returns whether tires leave marks on the ground ({@code tyre_marks}). */
        public boolean tyreMarks() {
            return isOn(tyreMarks);
        }

        /** Returns whether a slipstream shows lines of wind ({@code slipstream_lines}). */
        public boolean slipstreamLines() {
            return isOn(slipstreamLines);
        }

        /** Returns whether a rider hears the wind of a slipstream ({@code slipstream_sound}). */
        public boolean slipstreamSound() {
            return isOn(slipstreamSound);
        }

        /**
         * Returns whether the pull of a slipstream widens the view ({@code slipstream_view}). A
         * fired boost widens it with this off too.
         */
        public boolean slipstreamView() {
            return isOn(slipstreamView);
        }

        /** Returns whether a standing vehicle shows the list of its keys ({@code key_list}). */
        public boolean keyList() {
            return isOn(keyList);
        }

        /** Returns whether the driver sees his speed on the screen ({@code speed_display}). */
        public boolean speedDisplay() {
            return isOn(speedDisplay);
        }

        private static boolean isLoaded() {
            return NublarConfig.CLIENT_SPEC.isLoaded();
        }

        private static boolean isOn(ModConfigSpec.BooleanValue setting) {
            return isLoaded() ? setting.getAsBoolean() : setting.getDefault();
        }
    }
}
