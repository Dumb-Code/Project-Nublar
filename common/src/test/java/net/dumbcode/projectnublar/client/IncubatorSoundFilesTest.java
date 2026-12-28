package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.block.entity.IncubatorSounds;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

final class IncubatorSoundFilesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final Path LANG =
            RepositoryFiles.resolve(
                    Path.of("common/src/generated/resources/assets/projectnublar/lang/en_us.json"));
    private static final String PREFIX = "block.incubator.";

    private static final List<Event> EVENTS =
            List.of(
                    new Event(IncubatorSounds.START_ID, "start", "Incubator starts"),
                    new Event(IncubatorSounds.HUM_ID, "hum", "Incubator hums"),
                    new Event(IncubatorSounds.EGG_PLACED_ID, "egg_placed", "Egg placed"),
                    new Event(IncubatorSounds.EGG_DONE_ID, "egg_done", "Egg is ready"),
                    new Event(IncubatorSounds.EGG_DIES_ID, "egg_dies", "Egg dies"),
                    new Event(IncubatorSounds.ARM_SWING_ID, "arm_swing", "Incubator arm swings"),
                    new Event(IncubatorSounds.ARM_REACH_ID, "arm_reach", "Incubator arm reaches"),
                    new Event(IncubatorSounds.ARM_GRIP_ID, "arm_grip", "Incubator claw moves"),
                    new Event(IncubatorSounds.ARM_TURN_ID, "arm_turn", "Incubator arm turns egg"),
                    new Event(IncubatorSounds.LID_OPEN_ID, "lid_open", "Incubator lid opens"),
                    new Event(IncubatorSounds.LID_CLOSE_ID, "lid_close", "Incubator lid closes"),
                    new Event(
                            IncubatorSounds.POWER_DOWN_ID, "power_down", "Incubator powers down"));

    /**
     * The ticks from each event of the arm to the next sound of the arm, where they are fewest: the
     * swing to the reach, the fold to the swing back, the grip to the turn, the turn to the
     * release.
     */
    private static final Map<String, Integer> ARM_GAP_TICKS =
            Map.of("arm_swing", 35, "arm_reach", 20, "arm_grip", 10, "arm_turn", 50);

    private static final int TICKS_PER_SECOND = 20;

    /** An event with the name that its entry and its subtitle key have. */
    private record Event(Identifier id, String name, String subtitle) {
        /**
         * Returns the names of the event's sound files. The hum has two. The swing of the arm has
         * the one file of the arm, and the other three moves have none until the lead picks them.
         */
        List<String> files() {
            return switch (name) {
                case "hum" -> List.of("hum_1", "hum_2");
                case "arm_swing" -> List.of("arm_move");
                case "arm_reach", "arm_grip", "arm_turn" -> List.of();
                default -> List.of(name);
            };
        }
    }

    @Test
    void eachOfTheTwelveEventsHasItsOwnEntry() throws IOException {
        var sounds = read(ASSETS.resolve("sounds.json"));
        var lang = read(LANG);
        Set<String> expected = new TreeSet<>();
        for (Event event : EVENTS) {
            String path = PREFIX + event.name();
            expected.add(path);
            assertEquals("projectnublar:" + path, event.id().toString());
            var entry = sounds.getAsJsonObject(path);
            assertNotNull(entry, path);
            assertEquals("block", entry.get("category").getAsString(), path);
            String key = "subtitles.projectnublar." + path;
            assertEquals(key, entry.get("subtitle").getAsString(), path);
            assertTrue(lang.has(key), key);
            assertEquals(event.subtitle(), lang.get(key).getAsString(), key);
        }
        Set<String> entries = new TreeSet<>(sounds.keySet());
        entries.removeIf(key -> !key.startsWith(PREFIX));
        assertEquals(12, entries.size());
        assertEquals(expected, entries);
    }

    /** Each entry lists the files of its event and no other. */
    @Test
    void eachEntryNamesFilesThatExist() throws IOException {
        var sounds = read(ASSETS.resolve("sounds.json"));
        for (Event event : EVENTS) {
            List<String> listed = new ArrayList<>();
            for (var file :
                    sounds.getAsJsonObject(PREFIX + event.name()).getAsJsonArray("sounds")) {
                // The hum is softer than its files (D1070), so its entries are objects.
                boolean hum = event.id().equals(IncubatorSounds.HUM_ID);
                assertEquals(hum, file.isJsonObject(), event.name());
                if (hum) {
                    assertEquals(0.4F, file.getAsJsonObject().get("volume").getAsFloat());
                }
                listed.add(
                        hum
                                ? file.getAsJsonObject().get("name").getAsString()
                                : file.getAsString());
            }
            List<String> expected = new ArrayList<>();
            for (String name : event.files()) {
                expected.add("projectnublar:block/incubator/" + name);
                assertTrue(Files.isRegularFile(soundFile(name)), name);
            }
            assertEquals(expected, listed, event.name());
        }
    }

    @Test
    void eachFileIsMono() throws IOException {
        String identification = "\u0001vorbis";
        for (Event event : EVENTS) {
            for (String name : event.files()) {
                byte[] bytes = Files.readAllBytes(soundFile(name));
                int header = new String(bytes, StandardCharsets.ISO_8859_1).indexOf(identification);
                assertTrue(header >= 0, "missing Vorbis identification header in " + name);
                int channels = header + identification.length() + Integer.BYTES;
                assertTrue(channels < bytes.length, "truncated Vorbis header in " + name);
                assertEquals(1, Byte.toUnsignedInt(bytes[channels]), name);
            }
        }
    }

    /** No sound of the arm plays into the next one. */
    @Test
    void aTemporaryFileFitsTheShortestUseOfItsEvent() throws IOException {
        for (Event event : EVENTS) {
            Integer gapTicks = ARM_GAP_TICKS.get(event.name());
            if (gapTicks == null) {
                continue;
            }
            for (String name : event.files()) {
                double ticks = seconds(soundFile(name)) * TICKS_PER_SECOND;
                assertTrue(ticks > 0 && ticks <= gapTicks, name + " has " + ticks + " ticks");
            }
        }
    }

    /** Reads the length from the sample rate and from the sample count of the last Ogg page. */
    private static double seconds(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        String text = new String(bytes, StandardCharsets.ISO_8859_1);
        var buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        // The rate follows the header's name, the version and the channels.
        int sampleRate = buffer.getInt(text.indexOf("\u0001vorbis") + 12);
        // The count follows the page's name, the version and the type.
        long samples = buffer.getLong(text.lastIndexOf("OggS") + 6);
        return (double) samples / sampleRate;
    }

    @Test
    void noEntryStreams() throws IOException {
        var sounds = read(ASSETS.resolve("sounds.json"));
        for (Event event : EVENTS) {
            String entry = sounds.getAsJsonObject(PREFIX + event.name()).toString();
            assertFalse(entry.contains("\"stream\""), entry);
        }
    }

    private static Path soundFile(String name) {
        return ASSETS.resolve("sounds/block/incubator/" + name + ".ogg");
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
