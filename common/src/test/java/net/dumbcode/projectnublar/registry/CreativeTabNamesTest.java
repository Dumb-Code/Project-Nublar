package net.dumbcode.projectnublar.registry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The English names of the seven creative tabs that {@link CreativeTabInit} registers. */
class CreativeTabNamesTest {
    private static final String EN_US = "/assets/projectnublar/lang/en_us.json";

    @Test
    void everyTabHasItsEnglishName() throws IOException {
        Map<String, String> names =
                Map.of(
                        "fossil_ores", "Project Nublar: Fossil Ores",
                        "fossil_items", "Project Nublar: Fossil Items",
                        "machines", "Project Nublar: Machines",
                        "misc", "Project Nublar: Misc",
                        "dna", "Project Nublar: DNA",
                        "syringe", "Project Nublar: Syringes",
                        "egg", "Project Nublar: Eggs");
        JsonObject language = language();
        for (var tab : names.entrySet()) {
            String key = "itemGroup.projectnublar." + tab.getKey();
            assertNotNull(language.get(key), () -> "Missing translation in " + EN_US + ": " + key);
            assertEquals(tab.getValue(), language.get(key).getAsString(), key);
        }
    }

    private static JsonObject language() throws IOException {
        InputStream stream = CreativeTabNamesTest.class.getResourceAsStream(EN_US);
        assertNotNull(stream, EN_US + " is missing from the test classpath");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
