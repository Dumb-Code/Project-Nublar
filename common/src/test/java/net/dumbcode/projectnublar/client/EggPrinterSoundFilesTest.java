package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.block.entity.EggPrinterSounds;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

final class EggPrinterSoundFilesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final Path LANG =
            RepositoryFiles.resolve(
                    Path.of("common/src/generated/resources/assets/projectnublar/lang/en_us.json"));
    private static final String PREFIX = "block.egg_printer.";
    private static final Map<String, List<String>> FILES =
            Map.of(
                    "start", List.of("start"),
                    "print", List.of("print"),
                    "finished", List.of("finished"),
                    "lid_open", List.of("lid_open"),
                    "lid_close", List.of("lid_close"),
                    "power_down", List.of("power_down"));

    @Test
    void eachOfTheSevenEventsHasItsOwnEntry() throws IOException {
        var sounds = read(ASSETS.resolve("sounds.json"));
        var lang = read(LANG);
        assertEquals(7, sounds.keySet().stream().filter(key -> key.startsWith(PREFIX)).count());
        checkEntry(sounds, lang, EggPrinterSounds.START_ID, "start", "Egg Printer starts");
        checkEntry(sounds, lang, EggPrinterSounds.PRINT_ID, "print", "Egg Printer prints");
        checkEntry(sounds, lang, EggPrinterSounds.FINISHED_ID, "finished", "Egg Printer finishes");
        checkEntry(sounds, lang, EggPrinterSounds.EGG_BREAK_ID, "egg_break", "Egg breaks");
        checkEntry(sounds, lang, EggPrinterSounds.LID_OPEN_ID, "lid_open", "Egg Printer lid opens");
        checkEntry(
                sounds, lang, EggPrinterSounds.LID_CLOSE_ID, "lid_close", "Egg Printer lid closes");
        checkEntry(
                sounds,
                lang,
                EggPrinterSounds.POWER_DOWN_ID,
                "power_down",
                "Egg Printer powers down");

        var broken = sounds.getAsJsonObject(PREFIX + "egg_break").getAsJsonArray("sounds");
        assertEquals(1, broken.size(), "egg break variants");
        var reference = broken.get(0).getAsJsonObject();
        assertEquals("event", reference.get("type").getAsString());
        assertEquals("minecraft:entity.turtle.egg_break", reference.get("name").getAsString());
    }

    private static void checkEntry(
            JsonObject sounds, JsonObject lang, Identifier id, String name, String text) {
        String path = PREFIX + name;
        assertEquals("projectnublar:" + path, id.toString());
        var entry = sounds.getAsJsonObject(path);
        assertNotNull(entry, path);
        assertEquals("block", entry.get("category").getAsString(), path);
        String key = "subtitles.projectnublar." + path;
        assertEquals(key, entry.get("subtitle").getAsString(), path);
        assertTrue(lang.has(key), key);
        assertEquals(text, lang.get(key).getAsString(), key);
    }

    @Test
    void theEventsWithFilesNameFilesThatExist() throws IOException {
        var sounds = read(ASSETS.resolve("sounds.json"));
        for (var event : FILES.entrySet()) {
            var entry = sounds.getAsJsonObject(PREFIX + event.getKey());
            var files = entry.getAsJsonArray("sounds");
            assertEquals(event.getValue().size(), files.size(), event.getKey());
            for (int i = 0; i < files.size(); i++) {
                String name = event.getValue().get(i);
                var file = files.get(i);
                if (file.isJsonObject()) {
                    var object = file.getAsJsonObject();
                    if (object.has("type")) {
                        assertEquals("file", object.get("type").getAsString(), name);
                    }
                    file = object.get("name");
                }
                assertEquals("projectnublar:block/egg_printer/" + name, file.getAsString());
                assertTrue(Files.isRegularFile(soundFile(name)), name);
            }
        }
    }

    @Test
    void thePrintLoopHasOneFileAndNoVolumeLine() throws IOException {
        var entry = read(ASSETS.resolve("sounds.json")).getAsJsonObject(PREFIX + "print");
        assertFalse(entry.has("volume"));
        var sounds = entry.getAsJsonArray("sounds");
        assertEquals(1, sounds.size());
        assertTrue(sounds.get(0).isJsonPrimitive());
        assertEquals("projectnublar:block/egg_printer/print", sounds.get(0).getAsString());
        assertTrue(Files.isRegularFile(soundFile("print")));
        assertFalse(Files.exists(soundFile("print_1")));
        assertFalse(Files.exists(soundFile("print_2")));
    }

    @Test
    void eachFileIsMono() throws IOException {
        String identification = "\u0001vorbis";
        for (var variants : FILES.values()) {
            for (String name : variants) {
                byte[] bytes = Files.readAllBytes(soundFile(name));
                int header = new String(bytes, StandardCharsets.ISO_8859_1).indexOf(identification);
                assertTrue(header >= 0, "missing Vorbis identification header in " + name);
                int channels = header + identification.length() + Integer.BYTES;
                assertTrue(channels < bytes.length, "truncated Vorbis header in " + name);
                assertEquals(1, Byte.toUnsignedInt(bytes[channels]), name);
            }
        }
    }

    @Test
    void noEntryStreams() throws IOException {
        var sounds = read(ASSETS.resolve("sounds.json"));
        for (var event : sounds.entrySet()) {
            if (!event.getKey().startsWith(PREFIX)) {
                continue;
            }
            var entry = event.getValue().getAsJsonObject();
            assertFalse(entry.has("stream"), event.getKey());
            for (var sound : entry.getAsJsonArray("sounds")) {
                if (sound.isJsonObject()) {
                    assertFalse(sound.getAsJsonObject().has("stream"), event.getKey());
                }
            }
        }
    }

    private static Path soundFile(String name) {
        return ASSETS.resolve("sounds/block/egg_printer/" + name + ".ogg");
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
