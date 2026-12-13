package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The survival recipe for upgrading a batch of Power Conduits. */
final class ConduitRecipesTest {
    private static final String COPPER = "projectnublar:power_conduit";
    private static final String GOLD = "projectnublar:gold_power_conduit";

    @Test
    void eightPowerConduitsAroundAGoldIngotGiveEightGoldPowerConduits() throws IOException {
        JsonObject recipe = read("recipe");
        assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
        assertEquals(
                List.of("CCC", "CGC", "CCC"),
                recipe.getAsJsonArray("pattern").asList().stream()
                        .map(JsonElement::getAsString)
                        .toList());
        JsonObject key = new JsonObject();
        key.addProperty("C", COPPER);
        key.addProperty("G", "#c:ingots/gold");
        assertEquals(key, recipe.getAsJsonObject("key"));
        JsonObject result = recipe.getAsJsonObject("result");
        assertEquals(GOLD, result.get("id").getAsString());
        assertEquals(8, result.get("count").getAsInt());
    }

    @Test
    void aPowerConduitUnlocksTheGoldRecipe() throws IOException {
        JsonObject advancement = read("advancement/recipes/misc");
        JsonObject criterion =
                advancement.getAsJsonObject("criteria").getAsJsonObject("has_power_conduit");
        assertEquals("minecraft:inventory_changed", criterion.get("trigger").getAsString());
        JsonElement items = criterion.getAsJsonObject("conditions").getAsJsonArray("items").get(0);
        assertEquals(COPPER, items.getAsJsonObject().get("items").getAsString());
        JsonObject rewards = advancement.getAsJsonObject("rewards");
        assertEquals(GOLD, rewards.getAsJsonArray("recipes").get(0).getAsString());
    }

    private static JsonObject read(String folder) throws IOException {
        String path = "/data/projectnublar/" + folder + "/gold_power_conduit.json";
        var stream = ConduitRecipesTest.class.getResourceAsStream(path);
        assertNotNull(stream, path);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }
}
