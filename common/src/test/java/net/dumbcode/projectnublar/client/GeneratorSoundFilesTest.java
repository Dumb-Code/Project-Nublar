package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

final class GeneratorSoundFilesTest {
    private static final Path SOUNDS =
            RepositoryFiles.resolve(
                    Path.of("common/src/main/resources/assets/projectnublar/sounds.json"));
    private static final Path LANG =
            RepositoryFiles.resolve(
                    Path.of("common/src/generated/resources/assets/projectnublar/lang/en_us.json"));
    private static final List<Identifier> EVENTS =
            List.of(
                    GeneratorSounds.IGNITE_ID,
                    GeneratorSounds.RUN_ID,
                    GeneratorSounds.FUEL_OUT_ID,
                    GeneratorSounds.LARGE.ignite(),
                    GeneratorSounds.LARGE.run(),
                    GeneratorSounds.LARGE.fuelOut());

    @Test
    void soundsJsonHasEachGeneratorEventAsABlockSoundWithNoFileYet() throws IOException {
        JsonObject sounds = read(SOUNDS);
        for (Identifier event : EVENTS) {
            JsonObject entry = sounds.getAsJsonObject(event.getPath());
            assertNotNull(entry, "no sounds.json entry for " + event);
            assertEquals("block", entry.get("category").getAsString(), event.toString());
            assertEquals(
                    GeneratorSounds.subtitleKey(event),
                    entry.get("subtitle").getAsString(),
                    event.toString());
            assertTrue(entry.getAsJsonArray("sounds").isEmpty(), event.toString());
        }
    }

    @Test
    void theLargeGeneratorHasItsOwnSubtitles() throws IOException {
        JsonObject lang = read(LANG);
        GeneratorSounds.Events events = GeneratorSounds.LARGE;
        assertSubtitle(lang, events.ignite(), "Large Generator starts");
        assertSubtitle(lang, events.run(), "Large Generator runs");
        assertSubtitle(lang, events.fuelOut(), "Large Generator stops");
    }

    private static void assertSubtitle(JsonObject lang, Identifier event, String expected) {
        String key = GeneratorSounds.subtitleKey(event);
        assertTrue(lang.has(key), "no English text for " + key);
        assertEquals(expected, lang.get(key).getAsString(), key);
    }

    @Test
    void eachSubtitleHasEnglishText() throws IOException {
        JsonObject lang = read(LANG);
        for (Identifier event : EVENTS) {
            String key = GeneratorSounds.subtitleKey(event);
            assertTrue(lang.has(key), "no English text for " + key);
        }
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
