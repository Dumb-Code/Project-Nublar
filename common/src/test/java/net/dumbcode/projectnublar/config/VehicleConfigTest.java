package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import com.electronwill.nightconfig.toml.TomlWriter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.rule.BodySprings;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The keys of the vehicles: how each one drives (server file) and how it looks to each player
 * (client file). The numbers of the handling table stand in {@link #HANDLING}, so a changed start
 * value, range or key name fails here.
 */
class VehicleConfigTest {
    private static final double TOLERANCE = 1.0E-9;
    private static final double THIRD = 0.333_333_333_333;
    private static final List<String> VEHICLES = List.of("jeep", "truck");

    /** Where the test values of a vehicle start in the range of a key ({@link Key#inRange}). */
    private static final double JEEP_BASE = 0.1;

    private static final double TRUCK_BASE = 0.5;

    /** The one key of a vehicle that is no number. */
    private static final String DRIFT = "drift";

    /** The table "Handling values" of the F4.3 plan, one line per key, in its order. */
    private static final List<Key> HANDLING =
            List.of(
                    number("top_speed", 28, 20, 5, 44, h -> h.engine().topSpeed()),
                    number(
                            "seconds_to_top_speed",
                            8.0,
                            10.0,
                            0.5,
                            30,
                            h -> h.engine().secondsToTopSpeed()),
                    number("engine_trim", 1.012, 1.00001, 1, 1.1, h -> h.engine().engineTrim()),
                    number("reverse_share", THIRD, THIRD, 0, 1, h -> h.engine().reverseShare()),
                    number("braking", 20, 13, 1, 60, h -> h.engine().braking()),
                    number("hard_brake_share", 0.5, 0.5, 0.1, 1, h -> h.engine().hardBrakeShare()),
                    number("coasting", 3, 3, 0, 20, h -> h.engine().coasting()),
                    number(
                            "steering_sharpness",
                            1.0,
                            1.0,
                            0.5,
                            1.8,
                            h -> h.steering().steeringSharpness()),
                    number("max_wheel_angle", 34, 34, 10, 45, h -> h.steering().maxWheelAngle()),
                    number("grip", 20, 11, 2, 40, h -> h.steering().grip()),
                    number("drift_slide", 38, 38, 10, 50, h -> h.drift().driftSlide()),
                    number("drift_min_speed", 0.4, 0.4, 0.1, 1, h -> h.drift().driftMinSpeed()),
                    number(
                            "drift_speed_loss",
                            0.045,
                            0.055,
                            0,
                            0.5,
                            h -> h.drift().driftSpeedLoss()),
                    ticks("drift_small_ticks", 20, h -> h.drift().driftSmallTicks()),
                    ticks("drift_full_ticks", 40, h -> h.drift().driftFullTicks()),
                    number("drift_boost", 0.25, 0.25, 0.05, 0.6, h -> h.drift().driftBoost()),
                    ticks("drift_boost_small_ticks", 20, h -> h.drift().driftBoostSmallTicks()),
                    ticks("drift_boost_full_ticks", 40, h -> h.drift().driftBoostFullTicks()),
                    ticks("burnout_boost_ticks", 20, h -> h.drift().burnoutBoostTicks()),
                    number("slipstream_range", 6, 6, 0, 16, h -> h.slipstream().slipstreamRange()),
                    number(
                            "slipstream_half_width",
                            2,
                            2,
                            0,
                            16,
                            h -> h.slipstream().slipstreamHalfWidth()),
                    ticks("slipstream_ticks", 30, h -> h.slipstream().slipstreamTicks()),
                    ticks("slipstream_keep_ticks", 40, h -> h.slipstream().slipstreamKeepTicks()),
                    number(
                            "slipstream_boost",
                            0.15,
                            0.15,
                            0,
                            0.6,
                            h -> h.slipstream().slipstreamBoost()),
                    number("air_launch_max", 0.7, 0.7, 0, 1.4, h -> h.air().airLaunchMax()),
                    number("air_tilt_max", 20, 20, 0, 45, h -> h.air().airTiltMax()),
                    number("air_tilt_rate", 2.2, 2.2, 0, 10, h -> h.air().airTiltRate()),
                    number("air_nose_drop", 1.26, 1.26, 0, 5, h -> h.air().airNoseDrop()),
                    number("bad_landing_degrees", 30, 30, 5, 90, h -> h.air().badLandingDegrees()),
                    number("bad_landing_speed", 0.5, 0.5, 0, 1, h -> h.air().badLandingSpeed()),
                    number("downhill_hold", 1.0, 1.0, 0, 2, h -> h.air().downhillHold()),
                    number("fall_safe_blocks", 10, 10, 0, 64, h -> h.air().fallSafeBlocks()),
                    number("fall_damage_share", 0.5, 0.5, 0, 1, h -> h.air().fallDamageShare()),
                    ground("ground.road.speed", 1.0, h -> h.ground().road().speed()),
                    ground("ground.road.grip", 1.0, h -> h.ground().road().grip()),
                    ground("ground.grass.speed", 0.9, h -> h.ground().grass().speed()),
                    ground("ground.grass.grip", 0.85, h -> h.ground().grass().grip()),
                    ground("ground.dirt.speed", 0.95, h -> h.ground().dirt().speed()),
                    ground("ground.dirt.grip", 0.8, h -> h.ground().dirt().grip()),
                    ground("ground.sand.speed", 0.7, h -> h.ground().sand().speed()),
                    ground("ground.sand.grip", 0.65, h -> h.ground().sand().grip()),
                    ground("ground.mud.speed", 0.7, h -> h.ground().mud().speed()),
                    ground("ground.mud.grip", 0.65, h -> h.ground().mud().grip()),
                    ground("ground.ice.speed", 1.0, h -> h.ground().ice().speed()),
                    ground("ground.ice.grip", 0.25, h -> h.ground().ice().grip()),
                    number("wade_speed_share", 0.5, 0.5, 0, 1, h -> h.ground().wadeSpeedShare()),
                    number("deep_water_speed", 4.3, 4.3, 0, 20, h -> h.ground().deepWaterSpeed()),
                    number("hurt_speed", 0.5, 0.5, 0.1, 1, h -> h.hits().hurtSpeed()),
                    number("hurt_damage_min", 4, 4, 0, 100, h -> h.hits().hurtDamageMin()),
                    number("hurt_damage_max", 20, 20, 0, 100, h -> h.hits().hurtDamageMax()),
                    number("foliage_break_speed", 4, 4, 0, 44, h -> h.hits().foliageBreakSpeed()),
                    number("foliage_slowdown", 6, 6, 0, 40, h -> h.hits().foliageSlowdown()),
                    number("push_speed", 2, 1, 0, 10, h -> h.hits().pushSpeed()),
                    number("animal_push_speed", 1.0, 0.5, 0, 10, h -> h.hits().animalPushSpeed()),
                    number("animal_nudge_speed", 0.25, 0, 0, 10, h -> h.hits().animalNudgeSpeed()),
                    number("winch_range", 24, 0, 0, 32, h -> h.extras().winchRange()),
                    number("winch_speed", 3, 0, 0, 10, h -> h.extras().winchSpeed()),
                    number("winch_lift_speed", 1, 0, 0, 10, h -> h.extras().winchLiftSpeed()),
                    number("camera_distance", 6.8, 13.4, 1, 32, h -> h.extras().cameraDistance()));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void unload() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);
        NublarConfig.CLIENT_SPEC.acceptConfig(null);
    }

    @Test
    void theDefaultsOfTheJeepAreTheStartRecord() {
        assertEquals(VehicleHandling.JEEP_START, handling("jeep"), "no server file loaded");
        loadServer(defaults(NublarConfig.SERVER_SPEC));

        assertEquals(VehicleHandling.JEEP_START, handling("jeep"));
        for (Key key : HANDLING) {
            assertEquals(
                    key.jeep(), key.field().applyAsDouble(handling("jeep")), TOLERANCE, key.path());
        }
    }

    @Test
    void theDefaultsOfTheTruckAreTheStartRecord() {
        assertEquals(VehicleHandling.TRUCK_START, handling("truck"), "no server file loaded");
        loadServer(defaults(NublarConfig.SERVER_SPEC));

        assertEquals(VehicleHandling.TRUCK_START, handling("truck"));
        for (Key key : HANDLING) {
            assertEquals(
                    key.truck(),
                    key.field().applyAsDouble(handling("truck")),
                    TOLERANCE,
                    key.path());
        }
    }

    @Test
    void everyHandlingKeyExistsForBothVehicles() {
        Set<String> expected =
                HANDLING.stream().map(Key::path).collect(Collectors.toCollection(TreeSet::new));
        expected.add(DRIFT);
        for (String vehicle : VEHICLES) {
            String section = "vehicles." + vehicle + ".";
            Set<String> keys = new TreeSet<>();
            collectKeys(
                    assertInstanceOf(
                            UnmodifiableConfig.class,
                            NublarConfig.SERVER_SPEC.getSpec().get("vehicles." + vehicle)),
                    "",
                    keys);
            assertEquals(expected, keys, vehicle);
            for (Key key : HANDLING) {
                assertRange(NublarConfig.SERVER_SPEC, section + key.path(), key.min(), key.max());
                assertEquals(
                        key.wholeTicks() ? Integer.class : Double.class,
                        valueSpec(NublarConfig.SERVER_SPEC, section + key.path())
                                .getDefault()
                                .getClass(),
                        section + key.path());
            }
        }
    }

    /** Each part of the record reads its own key: every key has another value inside its range. */
    @Test
    void everyLoadedValueReachesItsPartOfItsVehicle() {
        CommentedConfig file = defaults(NublarConfig.SERVER_SPEC);
        for (int i = 0; i < HANDLING.size(); i++) {
            Key key = HANDLING.get(i);
            file.set("vehicles.jeep." + key.path(), key.inRange(i, JEEP_BASE));
            file.set("vehicles.truck." + key.path(), key.inRange(i, TRUCK_BASE));
        }
        loadServer(file);

        for (int i = 0; i < HANDLING.size(); i++) {
            Key key = HANDLING.get(i);
            assertEquals(
                    key.inRange(i, JEEP_BASE).doubleValue(),
                    key.field().applyAsDouble(handling("jeep")),
                    TOLERANCE,
                    "jeep." + key.path());
            assertEquals(
                    key.inRange(i, TRUCK_BASE).doubleValue(),
                    key.field().applyAsDouble(handling("truck")),
                    TOLERANCE,
                    "truck." + key.path());
        }
    }

    /** The server sends its whole file, so the key must be in it and reach the right vehicle. */
    @Test
    void theDriftKeyOfEachVehicleIsReadAndSent() {
        for (String off : VEHICLES) {
            CommentedConfig file = defaults(NublarConfig.SERVER_SPEC);
            for (String vehicle : VEHICLES) {
                assertEquals(true, file.get("vehicles." + vehicle + "." + DRIFT), vehicle);
            }
            file.set("vehicles." + off + "." + DRIFT, false);
            loadServer(writtenAndRead(file));

            for (String vehicle : VEHICLES) {
                assertEquals(!vehicle.equals(off), handling(vehicle).drift().enabled(), vehicle);
            }
        }
    }

    @Test
    void aTopSpeedAboveFortyFourIsClamped() {
        CommentedConfig file = defaults(NublarConfig.SERVER_SPEC);
        file.set("vehicles.jeep.top_speed", 60.0);
        file.set("vehicles.truck.top_speed", 44.5);
        loadServer(file);

        assertEquals(44.0, handling("jeep").engine().topSpeed(), TOLERANCE);
        assertEquals(44.0, handling("truck").engine().topSpeed(), TOLERANCE);
    }

    /** TOML reads {@code 30} as a whole number. The loader's range correction leaves NaN. */
    @Test
    void aWholeNumberIsASpeedAndNaNGivesTheDefault() {
        CommentedConfig file = defaults(NublarConfig.SERVER_SPEC);
        file.set("vehicles.jeep.top_speed", 30);
        file.set("vehicles.truck.top_speed", Double.NaN);
        loadServer(file);

        assertEquals(30.0, handling("jeep").engine().topSpeed(), TOLERANCE);
        assertEquals(20.0, handling("truck").engine().topSpeed(), TOLERANCE);
    }

    /** {@code nan} in a tick count passes the loader and reads as 0, which no record takes. */
    @Test
    void nanInATickCountGivesItsDefault() {
        for (Key key : HANDLING) {
            if (!key.wholeTicks()) {
                continue;
            }
            CommentedConfig file = defaults(NublarConfig.SERVER_SPEC);
            file.set("vehicles.jeep." + key.path(), Double.NaN);
            file.set("vehicles.truck." + key.path(), Double.NaN);
            loadServer(writtenAndRead(file));

            assertEquals(key.jeep(), key.field().applyAsDouble(handling("jeep")), key.path());
            assertEquals(key.truck(), key.field().applyAsDouble(handling("truck")), key.path());
        }
    }

    @Test
    void nanInTheTicksOfTheServerCheckGivesTheDefault() {
        CommentedConfig file = defaults(NublarConfig.SERVER_SPEC);
        file.set("vehicles.server_check.budget_ticks", Double.NaN);
        loadServer(writtenAndRead(file));

        assertEquals(10, NublarConfig.vehicles().serverCheckBudgetTicks());
    }

    /** The ranges stand in the keys and in the record: a key that lets more through fails here. */
    @Test
    void theRecordTakesTheLowestAndTheHighestValueOfEachKey() {
        for (String vehicle : VEHICLES) {
            for (Key key : HANDLING) {
                String path = "vehicles." + vehicle + "." + key.path();
                ModConfigSpec.Range<?> range = valueSpec(NublarConfig.SERVER_SPEC, path).getRange();
                for (Object end : List.of(range.getMin(), range.getMax())) {
                    CommentedConfig file = defaults(NublarConfig.SERVER_SPEC);
                    file.set(path, end);
                    loadServer(file);

                    VehicleHandling record =
                            assertDoesNotThrow(() -> handling(vehicle), path + " = " + end);
                    assertEquals(
                            ((Number) end).doubleValue(),
                            key.field().applyAsDouble(record),
                            TOLERANCE,
                            path);
                }
            }
        }
    }

    @Test
    void aVehicleWithNoKeysIsRefused() {
        var refused = assertThrows(IllegalArgumentException.class, () -> handling("explorer"));
        assertTrue(refused.getMessage().contains("explorer"), refused.getMessage());
    }

    /** What {@code VehicleKind} does: it keeps the record until the hook says that it is old. */
    @Test
    void aReloadDropsTheCachedRecord() {
        loadServer(defaults(NublarConfig.SERVER_SPEC));
        AtomicReference<VehicleHandling> cache = new AtomicReference<>(handling("jeep"));
        VehicleConfig.onHandlingChange(() -> cache.set(null));
        assertEquals(28.0, cache.get().engine().topSpeed(), TOLERANCE);

        CommentedConfig changed = defaults(NublarConfig.SERVER_SPEC);
        changed.set("vehicles.jeep.top_speed", 35.0);
        loadServer(changed);
        RuleReloads.changed();

        assertNull(cache.get(), "the reload drops the cached record");
        assertEquals(35.0, handling("jeep").engine().topSpeed(), TOLERANCE);
    }

    @Test
    void aReloadWithTheDriftOffReachesTheHandling() {
        loadServer(defaults(NublarConfig.SERVER_SPEC));
        AtomicReference<VehicleHandling> cache = new AtomicReference<>(handling("truck"));
        VehicleConfig.onHandlingChange(() -> cache.set(null));
        assertTrue(cache.get().drift().enabled());

        CommentedConfig changed = defaults(NublarConfig.SERVER_SPEC);
        changed.set("vehicles.truck." + DRIFT, false);
        loadServer(changed);
        RuleReloads.changed();

        assertNull(cache.get(), "the reload drops the cached record");
        assertFalse(handling("truck").drift().enabled());
    }

    @Test
    void theServerKeysOfAllVehiclesHaveTheirDefaultsAndRanges() {
        VehicleConfig vehicles = NublarConfig.vehicles();

        assertEquals(0.95, vehicles.pushFullResistance(), TOLERANCE);
        assertEquals(0.9, vehicles.pushNudgeMinWidth(), TOLERANCE);
        assertEquals(10, vehicles.serverCheckBudgetTicks());
        assertEquals(7, vehicles.headlightDarkLevel());
        assertRange(NublarConfig.SERVER_SPEC, "vehicles.push.full_resistance", 0, 1);
        assertRange(NublarConfig.SERVER_SPEC, "vehicles.push.nudge_min_width", 0, 8);
        assertRange(NublarConfig.SERVER_SPEC, "vehicles.server_check.budget_ticks", 1, 10);
        assertRange(NublarConfig.SERVER_SPEC, "vehicles.headlight_dark_level", 0, 15);
    }

    @Test
    void theServerValuesOfAllVehiclesReachTheirGetters() {
        CommentedConfig file = defaults(NublarConfig.SERVER_SPEC);
        file.set("vehicles.push.full_resistance", 0.8);
        file.set("vehicles.push.nudge_min_width", 1.5);
        file.set("vehicles.server_check.budget_ticks", 9);
        file.set("vehicles.headlight_dark_level", 3);
        loadServer(file);
        VehicleConfig vehicles = NublarConfig.vehicles();

        assertEquals(0.8, vehicles.pushFullResistance(), TOLERANCE);
        assertEquals(1.5, vehicles.pushNudgeMinWidth(), TOLERANCE);
        assertEquals(9, vehicles.serverCheckBudgetTicks());
        assertEquals(3, vehicles.headlightDarkLevel());
    }

    @Test
    void theLooksHaveTheirDefaultsWithNoFile() {
        VehicleConfig.Looks looks = VehicleConfig.looks();

        assertEquals(BodySprings.Setting.STRONG, looks.bodyMovement());
        assertTrue(looks.driverHands());
        assertTrue(looks.driverViewTilt());
        assertTrue(looks.viewShake());
        assertTrue(looks.viewRecentre());
        assertTrue(looks.fovChange());
        assertTrue(looks.headlightBeam());
        assertTrue(looks.headlightSoftLight());
        assertTrue(looks.headlightRealLight());
        assertEquals(4, looks.headlightCars());
        assertTrue(looks.tailLightGlow());
        assertEquals(1.0, looks.driftSmoke(), TOLERANCE);
        assertTrue(looks.tyreMarks());
        assertTrue(looks.slipstreamLines());
        assertTrue(looks.slipstreamSound());
        assertTrue(looks.slipstreamView());
        assertTrue(looks.keyList());
        assertTrue(looks.speedDisplay());
        assertRange(NublarConfig.CLIENT_SPEC, "vehicles.headlight_cars", 0, 8);
        assertRange(NublarConfig.CLIENT_SPEC, "vehicles.drift_smoke", 0, 1);
    }

    /** No player switch may touch the speed, so the client file holds no key for it. */
    @Test
    void theSlipstreamHasThreePlayerSwitchesAndAllAreOnAtTheStart() {
        Set<String> keys = new TreeSet<>();
        collectKeys(NublarConfig.CLIENT_SPEC.getSpec(), "", keys);
        keys.removeIf(key -> !key.contains("slipstream"));

        assertEquals(
                Set.of(
                        "vehicles.slipstream_lines",
                        "vehicles.slipstream_sound",
                        "vehicles.slipstream_view"),
                keys);
        CommentedConfig file = defaults(NublarConfig.CLIENT_SPEC);
        keys.forEach(key -> assertEquals(true, file.get(key), key));
    }

    /** One switch at a time is off, so a getter that reads another key fails. */
    @Test
    void eachSwitchOfTheLooksTurnsOffItsOwnGetterOnly() {
        Map<String, Predicate<VehicleConfig.Looks>> switches =
                Map.ofEntries(
                        Map.entry("driver_hands", VehicleConfig.Looks::driverHands),
                        Map.entry("driver_view_tilt", VehicleConfig.Looks::driverViewTilt),
                        Map.entry("view_shake", VehicleConfig.Looks::viewShake),
                        Map.entry("view_recentre", VehicleConfig.Looks::viewRecentre),
                        Map.entry("fov_change", VehicleConfig.Looks::fovChange),
                        Map.entry("headlight_beam", VehicleConfig.Looks::headlightBeam),
                        Map.entry("headlight_soft_light", VehicleConfig.Looks::headlightSoftLight),
                        Map.entry("headlight_real_light", VehicleConfig.Looks::headlightRealLight),
                        Map.entry("tail_light_glow", VehicleConfig.Looks::tailLightGlow),
                        Map.entry("tyre_marks", VehicleConfig.Looks::tyreMarks),
                        Map.entry("slipstream_lines", VehicleConfig.Looks::slipstreamLines),
                        Map.entry("slipstream_sound", VehicleConfig.Looks::slipstreamSound),
                        Map.entry("slipstream_view", VehicleConfig.Looks::slipstreamView),
                        Map.entry("key_list", VehicleConfig.Looks::keyList),
                        Map.entry("speed_display", VehicleConfig.Looks::speedDisplay));
        for (String off : switches.keySet()) {
            CommentedConfig file = defaults(NublarConfig.CLIENT_SPEC);
            switches.keySet().forEach(key -> file.set("vehicles." + key, !key.equals(off)));
            loadClient(file);

            switches.forEach((key, getter) ->
                    assertEquals(
                            !key.equals(off),
                            getter.test(VehicleConfig.looks()),
                            key + " with " + off + " off"));
        }
    }

    @Test
    void theOtherValuesOfTheLooksReachTheirGetters() {
        CommentedConfig file = defaults(NublarConfig.CLIENT_SPEC);
        file.set("vehicles.headlight_cars", 6);
        file.set("vehicles.drift_smoke", 0.4);
        loadClient(file);

        assertEquals(6, VehicleConfig.looks().headlightCars());
        assertEquals(0.4, VehicleConfig.looks().driftSmoke(), TOLERANCE);
    }

    /** A player writes the names of the settings in any letter case. */
    @Test
    void theBodyMovementTakesItsFourNamesInAnyLetterCase() {
        Map<String, BodySprings.Setting> names =
                Map.of(
                        "off", BodySprings.Setting.OFF,
                        "light", BodySprings.Setting.LIGHT,
                        "strong", BodySprings.Setting.STRONG,
                        "very_soft", BodySprings.Setting.VERY_SOFT,
                        "VERY_SOFT", BodySprings.Setting.VERY_SOFT,
                        "wobbly", BodySprings.Setting.STRONG);
        names.forEach((name, setting) -> {
            CommentedConfig file = defaults(NublarConfig.CLIENT_SPEC);
            file.set("vehicles.body_movement", name);
            loadClient(file);
            assertEquals(setting, VehicleConfig.looks().bodyMovement(), name);
        });
    }

    /** Each player owns his looks: the server neither reads nor sends them, and the other way. */
    @Test
    void theLooksStandInTheClientFileOnly() {
        for (String key : List.of("vehicles.body_movement", "vehicles.headlight_cars")) {
            assertTrue(NublarConfig.CLIENT_SPEC.getSpec().contains(key), key);
            assertFalse(NublarConfig.SERVER_SPEC.getSpec().contains(key), key);
        }
        assertFalse(NublarConfig.CLIENT_SPEC.getSpec().contains("vehicles.jeep"));
    }

    private static VehicleHandling handling(String vehicle) {
        return NublarConfig.vehicles().handling(vehicle);
    }

    private static void loadServer(CommentedConfig file) {
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(file));
    }

    private static void loadClient(CommentedConfig file) {
        NublarConfig.CLIENT_SPEC.acceptConfig(new InMemoryConfig(file));
    }

    /** The file as the loader sees it after a save: written as TOML text and parsed again. */
    private static CommentedConfig writtenAndRead(CommentedConfig file) {
        return new TomlParser().parse(new TomlWriter().writeToString(file));
    }

    /** A file with every key at its default, as a loader writes it for a missing file. */
    private static CommentedConfig defaults(ModConfigSpec spec) {
        CommentedConfig config = CommentedConfig.inMemory();
        spec.correct(config);
        return config;
    }

    private static void collectKeys(UnmodifiableConfig section, String prefix, Set<String> keys) {
        section.valueMap()
                .forEach((name, entry) -> {
                    if (entry instanceof UnmodifiableConfig child) {
                        collectKeys(child, prefix + name + ".", keys);
                    } else {
                        keys.add(prefix + name);
                    }
                });
    }

    private static void assertRange(ModConfigSpec spec, String path, double min, double max) {
        ModConfigSpec.Range<?> range = valueSpec(spec, path).getRange();
        assertEquals(min, ((Number) range.getMin()).doubleValue(), TOLERANCE, path);
        assertEquals(max, ((Number) range.getMax()).doubleValue(), TOLERANCE, path);
    }

    private static ModConfigSpec.ValueSpec valueSpec(ModConfigSpec spec, String path) {
        return assertInstanceOf(ModConfigSpec.ValueSpec.class, spec.getSpec().get(path), path);
    }

    private static Key number(
            String path,
            double jeep,
            double truck,
            double min,
            double max,
            ToDoubleFunction<VehicleHandling> field) {
        return new Key(path, jeep, truck, min, max, false, field);
    }

    /** A tick count: the same start value for both vehicles, 1 to 200. */
    private static Key ticks(String path, int start, ToDoubleFunction<VehicleHandling> field) {
        return new Key(path, start, start, 1, 200, true, field);
    }

    /** A factor of a ground: the same start value for both vehicles, 0.1 to 1.5. */
    private static Key ground(String path, double start, ToDoubleFunction<VehicleHandling> field) {
        return new Key(path, start, start, 0.1, 1.5, false, field);
    }

    /** One line of the table: the path under the vehicle, the start values and the range. */
    private record Key(
            String path,
            double jeep,
            double truck,
            double min,
            double max,
            boolean wholeTicks,
            ToDoubleFunction<VehicleHandling> field) {

        /**
         * A value inside the range that differs from the value of each other key with this range:
         * each line of the table is 0.65 % of the range further, more than 1 tick for a tick count.
         */
        private Number inRange(int line, double base) {
            double value = min + (max - min) * (base + line * 0.0065);
            if (wholeTicks) {
                return (int) Math.round(value);
            }
            return value;
        }
    }
}
