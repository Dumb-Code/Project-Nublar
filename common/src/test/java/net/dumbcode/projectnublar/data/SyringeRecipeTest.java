package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The shipped crafting recipe for the empty syringe. */
class SyringeRecipeTest {
    private static final String PATH = "/data/projectnublar/recipe/syringe.json";

    @Test
    void theSyringeRowHasItsFile() throws IOException {
        InputStream stream = SyringeRecipeTest.class.getResourceAsStream(PATH);
        assertNotNull(stream, PATH + " is missing from the test classpath");
        JsonObject recipe;
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            recipe = JsonParser.parseReader(reader).getAsJsonObject();
        }

        assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
        assertEquals(
                List.of("I", "L", "N"),
                recipe.getAsJsonArray("pattern").asList().stream()
                        .map(JsonElement::getAsString)
                        .toList());

        JsonObject key = new JsonObject();
        key.addProperty("I", "#c:ingots/iron");
        key.addProperty("L", "#c:glass_blocks/colorless");
        key.addProperty("N", "#c:nuggets/iron");
        assertEquals(key, recipe.getAsJsonObject("key"));

        JsonObject result = recipe.getAsJsonObject("result");
        assertEquals("projectnublar:syringe", result.get("id").getAsString());
        int count = result.has("count") ? result.get("count").getAsInt() : 1;
        assertEquals(1, count);
    }
}
