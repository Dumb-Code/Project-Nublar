package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** The sound files of the vehicles, as the game needs them. What they sound like is no test. */
class VehicleSoundFilesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));

    /** What the names of all vehicle events start with. */
    private static final String EVENTS = "vehicle.";

    /** The 27 files of the lead's picks (D1164). */
    private static final List<String> FILES =
            List.of(
                    "boost_play",
                    "building_the_car_body",
                    "building_the_car_seat",
                    "building_the_car_wheel",
                    "crash_hard_crash",
                    "crash_slow_bump",
                    "drift_and_drive_on_dirt_dirt",
                    "drift_charge_full",
                    "drift_charge_small",
                    "drift_on_road_drift",
                    "jeep_door_close",
                    "jeep_door_open",
                    "jeep_engine_driving",
                    "jeep_engine_idle",
                    "jeep_horn_play",
                    "jeep_starts_and_stops_start",
                    "jeep_starts_and_stops_stop",
                    "landing_play",
                    "slipstream_wind",
                    "truck_door_close",
                    "truck_door_open",
                    "truck_engine_driving",
                    "truck_engine_idle",
                    "truck_horn_play",
                    "truck_starts_and_stops_start",
                    "truck_starts_and_stops_stop",
                    "winch_winch");

    /** The events that have no file of their own yet, and the file that each of them borrows. */
    private static final Map<String, String> BORROWED =
            Map.of(
                    "vehicle.jeep_horn.loop", "jeep_horn_play",
                    "vehicle.truck_horn.loop", "truck_horn_play",
                    "vehicle.landing.heavy", "landing_play",
                    "vehicle.drift_and_drive_on_grass.grass", "drift_and_drive_on_dirt_dirt",
                    "vehicle.drift_and_drive_on_sand.sand", "drift_and_drive_on_dirt_dirt",
                    "vehicle.drift_and_drive_on_mud.mud", "drift_and_drive_on_dirt_dirt");

    /** A name in another letter case works on Windows and fails on Linux. */
    @Test
    void theFolderHasExactlyTheseFilesInThisLetterCase() throws IOException {
        try (Stream<Path> files = Files.list(ASSETS.resolve("sounds/vehicle"))) {
            assertEquals(
                    FILES.stream().map(name -> name + ".ogg").toList(),
                    files.map(file -> file.getFileName().toString()).sorted().toList());
        }
    }

    /**
     * The entry {@code vehicle.jeep_horn.play} plays the file {@code jeep_horn_play}; one with no
     * file of its own plays the one that it borrows. So no entry is without a file.
     */
    @Test
    void eachFileIsPlayedByTheEntryOfItsOwnName() throws IOException {
        JsonObject sounds =
                JsonParser.parseString(Files.readString(ASSETS.resolve("sounds.json")))
                        .getAsJsonObject();
        TreeSet<String> named = new TreeSet<>();
        for (String event : sounds.keySet()) {
            if (event.startsWith(EVENTS)) {
                String own = event.substring(EVENTS.length()).replace('.', '_');
                String file = BORROWED.getOrDefault(event, own);
                assertEquals(
                        "[\"projectnublar:vehicle/" + file + "\"]",
                        sounds.getAsJsonObject(event).getAsJsonArray("sounds").toString(),
                        event);
                named.add(file);
            }
        }
        assertEquals(FILES, List.copyOf(named));
        assertTrue(sounds.keySet().containsAll(BORROWED.keySet()));
    }

    /** The game places only a sound with one channel to the left or the right, near or far. */
    @Test
    void eachFileIsMono() throws IOException {
        for (String name : FILES) {
            assertEquals(1, Vorbis.read(name).channels(), name);
        }
    }

    /**
     * {@code LoopSet} plays the closing door 18 and 25 ticks after the opening one, a skid clip
     * every 35 ticks, at up to 1.05 times its speed, and goes on with a horn 24 and 22 ticks after
     * its press. A new file with another length needs other numbers there.
     */
    @Test
    void theClipsAreAsLongAsTheCodeTakesThem() throws IOException {
        assertTicks("jeep_door_open", 17.0, 18.0);
        assertTicks("truck_door_open", 24.0, 25.0);
        assertTicks("drift_on_road_drift", 35.0 * 1.05, 60.0);
        assertTicks("jeep_horn_play", 23.0, 24.0);
        assertTicks("truck_horn_play", 22.0, 22.5);
    }

    private static void assertTicks(String name, double above, double most) throws IOException {
        double ticks = Vorbis.read(name).seconds() * 20.0;
        assertTrue(ticks > above && ticks <= most, name + " is " + ticks + " ticks long");
    }

    /**
     * What the head and the end of an Ogg Vorbis file say.
     *
     * @param channels the number of channels
     * @param seconds the length
     */
    private record Vorbis(int channels, double seconds) {
        private static final String IDENTIFICATION = "\u0001vorbis";
        private static final String PAGE = "OggS";

        private static Vorbis read(String name) throws IOException {
            byte[] bytes = Files.readAllBytes(ASSETS.resolve("sounds/vehicle/" + name + ".ogg"));
            String text = new String(bytes, StandardCharsets.ISO_8859_1);
            int head = text.indexOf(IDENTIFICATION);
            assertTrue(head >= 0, "no Vorbis head in " + name);
            int channels = head + IDENTIFICATION.length() + Integer.BYTES;
            ByteBuffer data = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
            int samplesPerSecond = data.getInt(channels + 1);
            // Each page counts the samples up to its end, 6 bytes after its start.
            long samples = data.getLong(text.lastIndexOf(PAGE) + 6);
            return new Vorbis(
                    Byte.toUnsignedInt(bytes[channels]), (double) samples / samplesPerSecond);
        }
    }
}
