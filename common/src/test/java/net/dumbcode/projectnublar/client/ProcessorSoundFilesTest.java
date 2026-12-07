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
import org.junit.jupiter.api.Test;

final class ProcessorSoundFilesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final Path LANG =
            RepositoryFiles.resolve(
                    Path.of("common/src/generated/resources/assets/projectnublar/lang/en_us.json"));
    private static final Map<String, List<String>> FILES =
            Map.of(
                    "run",
                    List.of("run_1", "run_2"),
                    "finished",
                    List.of("finished"),
                    "power_down",
                    List.of("power_down"));

    @Test
    void eachEventHasItsOwnEntry() throws IOException {
        var sounds = read(ASSETS.resolve("sounds.json"));
        var lang = read(LANG);
        var subtitles =
                Map.of(
                        "start",
                        "Fossil Processor starts",
                        "run",
                        "Fossil Processor runs",
                        "finished",
                        "Fossil Processor finishes",
                        "power_down",
                        "Fossil Processor powers down");
        for (var subtitle : subtitles.entrySet()) {
            String event = "block.processor." + subtitle.getKey();
            var entry = sounds.getAsJsonObject(event);
            assertNotNull(entry, event);
            assertEquals("block", entry.get("category").getAsString(), event);
            String key = "subtitles.projectnublar." + event;
            assertEquals(key, entry.get("subtitle").getAsString(), event);
            assertTrue(lang.has(key), key);
            assertEquals(subtitle.getValue(), lang.get(key).getAsString(), key);
        }
        assertTrue(
                sounds.getAsJsonObject("block.processor.start").getAsJsonArray("sounds").isEmpty());
    }

    @Test
    void theThreeEventsWithFilesNameFilesThatExist() throws IOException {
        var sounds = read(ASSETS.resolve("sounds.json"));
        for (var event : FILES.entrySet()) {
            var entry = sounds.getAsJsonObject("block.processor." + event.getKey());
            assertNotNull(entry, event.getKey());
            var files = entry.getAsJsonArray("sounds");
            assertEquals(event.getValue().size(), files.size(), event.getKey());
            for (int i = 0; i < files.size(); i++) {
                var file = files.get(i);
                if (file.isJsonObject()) {
                    assertFalse(file.getAsJsonObject().has("stream"), file.toString());
                    file = file.getAsJsonObject().get("name");
                }
                String name = event.getValue().get(i);
                assertEquals("projectnublar:block/processor/" + name, file.getAsString());
                assertTrue(Files.isRegularFile(soundFile(name)), name);
            }
        }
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

    private static Path soundFile(String name) {
        return ASSETS.resolve("sounds/block/processor/" + name + ".ogg");
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
