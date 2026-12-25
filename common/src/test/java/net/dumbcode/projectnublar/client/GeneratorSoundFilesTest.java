package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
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
                    GeneratorSounds.ADVANCED.ignite(),
                    GeneratorSounds.ADVANCED.run(),
                    GeneratorSounds.ADVANCED.fuelOut(),
                    GeneratorSounds.OVERLOAD_ID,
                    GeneratorSounds.TRIP_ID);

    @Test
    void soundsJsonHasEachGeneratorEventAsABlockSound() throws IOException {
        JsonObject sounds = read(SOUNDS);
        for (Identifier event : EVENTS) {
            JsonObject entry = sounds.getAsJsonObject(event.getPath());
            assertNotNull(entry, "no sounds.json entry for " + event);
            assertEquals("block", entry.get("category").getAsString(), event.toString());
            assertEquals(
                    GeneratorSounds.subtitleKey(event),
                    entry.get("subtitle").getAsString(),
                    event.toString());
            if (!GeneratorSounds.ADVANCED.run().equals(event)) {
                assertTrue(entry.getAsJsonArray("sounds").isEmpty(), event.toString());
            }
        }
    }

    @Test
    void theAdvancedRunLoopHasItsOneFileAndTheFileExists()
            throws IOException, NoSuchAlgorithmException {
        JsonArray files =
                read(SOUNDS)
                        .getAsJsonObject("block.advanced_generator.run")
                        .getAsJsonArray("sounds");
        assertEquals(1, files.size());
        assertEquals(new JsonPrimitive("projectnublar:block/advanced_generator/run"), files.get(0));

        Path loop = SOUNDS.resolveSibling("sounds/block/advanced_generator/run.ogg");
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(loop));
        assertEquals(
                "c01f157f4dad0f30f1751fad15b90383cb72d371fc7714cc1a62dbdb9fba581e",
                HexFormat.of().formatHex(hash),
                loop.toString());
    }

    @Test
    void theAdvancedGeneratorHasItsOwnSubtitles() throws IOException {
        JsonObject lang = read(LANG);
        GeneratorSounds.Events events = GeneratorSounds.ADVANCED;
        assertSubtitle(lang, events.ignite(), "Advanced Generator starts");
        assertSubtitle(lang, events.run(), "Advanced Generator runs");
        assertSubtitle(lang, events.fuelOut(), "Advanced Generator stops");
        assertSubtitle(lang, GeneratorSounds.OVERLOAD_ID, "Generator overload warning");
        assertSubtitle(lang, GeneratorSounds.TRIP_ID, "Breaker trips");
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
