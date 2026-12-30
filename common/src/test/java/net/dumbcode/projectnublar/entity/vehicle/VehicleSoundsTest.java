package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.registry.registries.RegistrySupplier;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.sounds.SoundEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The 33 sounds: each event, its file and its subtitle. The 27 files are the lead's picks (D1164);
 * the six events of F1.15 borrow one of them until they have a pick of their own.
 */
class VehicleSoundsTest {
    private static final Path SOUNDS =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/sounds.json"));
    private static final Path LANG =
            RepositoryFiles.resolve(
                    Path.of("common/src/generated/resources/assets/projectnublar/lang/en_us.json"));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** One sound: its constant, the event that it must register and the file that it plays. */
    private record Row(RegistrySupplier<SoundEvent> constant, String event, String file) {}

    // A method, because VehicleInit needs the game's registries first.
    private static List<Row> rows() {
        return List.of(
                new Row(
                        VehicleInit.JEEP_ENGINE_IDLE,
                        "vehicle.jeep_engine.idle",
                        "jeep_engine_idle"),
                new Row(
                        VehicleInit.JEEP_ENGINE_DRIVING,
                        "vehicle.jeep_engine.driving",
                        "jeep_engine_driving"),
                new Row(
                        VehicleInit.TRUCK_ENGINE_IDLE,
                        "vehicle.truck_engine.idle",
                        "truck_engine_idle"),
                new Row(
                        VehicleInit.TRUCK_ENGINE_DRIVING,
                        "vehicle.truck_engine.driving",
                        "truck_engine_driving"),
                new Row(
                        VehicleInit.JEEP_STARTS_AND_STOPS_START,
                        "vehicle.jeep_starts_and_stops.start",
                        "jeep_starts_and_stops_start"),
                new Row(
                        VehicleInit.JEEP_STARTS_AND_STOPS_STOP,
                        "vehicle.jeep_starts_and_stops.stop",
                        "jeep_starts_and_stops_stop"),
                new Row(
                        VehicleInit.TRUCK_STARTS_AND_STOPS_START,
                        "vehicle.truck_starts_and_stops.start",
                        "truck_starts_and_stops_start"),
                new Row(
                        VehicleInit.TRUCK_STARTS_AND_STOPS_STOP,
                        "vehicle.truck_starts_and_stops.stop",
                        "truck_starts_and_stops_stop"),
                new Row(VehicleInit.JEEP_HORN_PLAY, "vehicle.jeep_horn.play", "jeep_horn_play"),
                new Row(VehicleInit.TRUCK_HORN_PLAY, "vehicle.truck_horn.play", "truck_horn_play"),
                new Row(VehicleInit.JEEP_HORN_LOOP, "vehicle.jeep_horn.loop", "jeep_horn_loop"),
                new Row(VehicleInit.TRUCK_HORN_LOOP, "vehicle.truck_horn.loop", "truck_horn_loop"),
                new Row(VehicleInit.JEEP_DOOR_OPEN, "vehicle.jeep_door.open", "jeep_door_open"),
                new Row(VehicleInit.JEEP_DOOR_CLOSE, "vehicle.jeep_door.close", "jeep_door_close"),
                new Row(VehicleInit.TRUCK_DOOR_OPEN, "vehicle.truck_door.open", "truck_door_open"),
                new Row(
                        VehicleInit.TRUCK_DOOR_CLOSE,
                        "vehicle.truck_door.close",
                        "truck_door_close"),
                new Row(VehicleInit.CRASH_SLOW_BUMP, "vehicle.crash.slow_bump", "crash_slow_bump"),
                new Row(
                        VehicleInit.CRASH_HARD_CRASH,
                        "vehicle.crash.hard_crash",
                        "crash_hard_crash"),
                new Row(
                        VehicleInit.DRIFT_ON_ROAD_DRIFT,
                        "vehicle.drift_on_road.drift",
                        "drift_on_road_drift"),
                new Row(
                        VehicleInit.DRIFT_AND_DRIVE_ON_DIRT_DIRT,
                        "vehicle.drift_and_drive_on_dirt.dirt",
                        "drift_and_drive_on_dirt_dirt"),
                new Row(
                        VehicleInit.DRIFT_AND_DRIVE_ON_GRASS_GRASS,
                        "vehicle.drift_and_drive_on_grass.grass",
                        "drift_and_drive_on_grass_grass"),
                new Row(
                        VehicleInit.DRIFT_AND_DRIVE_ON_SAND_SAND,
                        "vehicle.drift_and_drive_on_sand.sand",
                        "drift_and_drive_on_sand_sand"),
                new Row(
                        VehicleInit.DRIFT_AND_DRIVE_ON_MUD_MUD,
                        "vehicle.drift_and_drive_on_mud.mud",
                        "drift_and_drive_on_mud_mud"),
                new Row(VehicleInit.BOOST_PLAY, "vehicle.boost.play", "boost_play"),
                new Row(VehicleInit.SLIPSTREAM_WIND, "vehicle.slipstream.wind", "slipstream_wind"),
                new Row(VehicleInit.LANDING_PLAY, "vehicle.landing.play", "landing_play"),
                new Row(VehicleInit.LANDING_HEAVY, "vehicle.landing.heavy", "landing_heavy"),
                new Row(
                        VehicleInit.BUILDING_THE_CAR_BODY,
                        "vehicle.building_the_car.body",
                        "building_the_car_body"),
                new Row(
                        VehicleInit.BUILDING_THE_CAR_WHEEL,
                        "vehicle.building_the_car.wheel",
                        "building_the_car_wheel"),
                new Row(
                        VehicleInit.BUILDING_THE_CAR_SEAT,
                        "vehicle.building_the_car.seat",
                        "building_the_car_seat"),
                new Row(VehicleInit.WINCH_WINCH, "vehicle.winch.winch", "winch_winch"),
                new Row(
                        VehicleInit.WINCH_HOOK_LOOSE,
                        "vehicle.winch.hook_loose",
                        "winch_hook_loose"),
                new Row(
                        VehicleInit.DRIFT_CHARGE_SMALL,
                        "vehicle.drift_charge.small",
                        "drift_charge_small"),
                new Row(
                        VehicleInit.DRIFT_CHARGE_FULL,
                        "vehicle.drift_charge.full",
                        "drift_charge_full"));
    }

    @Test
    void eachConstantRegistersItsOwnEventAndThereAreNoOthers() {
        for (Row row : rows()) {
            assertEquals("projectnublar:" + row.event(), row.constant().getId().toString());
        }
        int registered = 0;
        for (RegistrySupplier<SoundEvent> _ : VehicleInit.SOUNDS) {
            registered++;
        }
        assertEquals(34, registered);
        assertEquals(34, rows().size());
    }

    @Test
    void eachEventPlaysItsOwnFile() throws IOException {
        JsonObject sounds = read(SOUNDS);
        List<String> events =
                sounds.keySet().stream().filter(event -> event.startsWith("vehicle.")).toList();
        assertEquals(34, events.size());

        for (Row row : rows()) {
            String event = row.event();
            JsonObject entry = sounds.getAsJsonObject(event);
            assertNotNull(entry, event);
            assertEquals(
                    "[\"projectnublar:vehicle/" + row.file() + "\"]",
                    entry.getAsJsonArray("sounds").toString(),
                    event);
            assertEquals(
                    "subtitles.projectnublar." + event, entry.get("subtitle").getAsString(), event);
        }
    }

    @Test
    void eachEventHasASubtitleText() throws IOException {
        JsonObject lang = read(LANG);
        for (Row row : rows()) {
            String key = "subtitles.projectnublar." + row.event();
            assertTrue(lang.has(key), key);
            assertFalse(lang.get(key).getAsString().isBlank(), key);
        }
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
