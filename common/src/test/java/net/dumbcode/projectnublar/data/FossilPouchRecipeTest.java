package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/** Checks the generated recipe against the approved pouch crafting table. */
class FossilPouchRecipeTest {
    private static final String RECIPE_PATH = "/data/projectnublar/recipe/fossil_pouch.json";

    @Test
    void theRecipeMatchesTheApprovedTable() throws IOException {
        try (InputStream stream = FossilPouchRecipeTest.class.getResourceAsStream(RECIPE_PATH)) {
            assertNotNull(stream, "Missing generated recipe " + RECIPE_PATH);
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                JsonObject recipe = JsonParser.parseReader(reader).getAsJsonObject();
                assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());

                JsonArray pattern = new JsonArray();
                pattern.add(" X ");
                pattern.add("HJH");
                pattern.add("HHH");
                assertEquals(pattern, recipe.getAsJsonArray("pattern"));

                JsonObject ingredients = new JsonObject();
                ingredients.addProperty("X", "minecraft:string");
                ingredients.addProperty("H", "minecraft:leather");
                ingredients.addProperty("J", "minecraft:chest");
                assertEquals(ingredients, recipe.getAsJsonObject("key"));

                JsonObject result = recipe.getAsJsonObject("result");
                assertEquals("projectnublar:fossil_pouch", result.get("id").getAsString());
                assertEquals(1, result.has("count") ? result.get("count").getAsInt() : 1);
            }
        }
    }
}
