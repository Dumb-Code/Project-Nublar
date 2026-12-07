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
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The shipped crafting recipes for the Sequencer parts and drives. */
class SequencerRecipesTest {
    private static final String FOLDER = "/data/projectnublar/recipe/";
    private static final String IRON = "#c:ingots/iron";
    private static final String COPPER = "#c:ingots/copper";
    private static final String GOLD = "#c:ingots/gold";
    private static final String REDSTONE = "#c:dusts/redstone";
    private static final String GLASS_PANE = "#c:glass_panes/colorless";
    private static final String QUARTZ = "#c:gems/quartz";

    private static final List<ShapedRow> SHAPED_ROWS =
            List.of(
                    new ShapedRow(
                            "sequencer_base",
                            List.of("IRI", "CCC"),
                            Map.of("I", IRON, "R", REDSTONE, "C", COPPER)),
                    new ShapedRow(
                            "sequencer_door",
                            List.of("ITI"),
                            Map.of("I", IRON, "T", "minecraft:iron_trapdoor")),
                    new ShapedRow(
                            "sequencer_computer",
                            List.of(" O ", "RER", "III"),
                            Map.of("O", GOLD, "R", REDSTONE, "E", "minecraft:repeater", "I", IRON)),
                    new ShapedRow(
                            "sequencer_monitor",
                            List.of("CCC", "CQC", "IRI"),
                            Map.of("C", COPPER, "Q", GLASS_PANE, "I", IRON, "R", REDSTONE)),
                    new ShapedRow(
                            "hard_drive",
                            List.of("III", "RCR", "III"),
                            Map.of("I", IRON, "R", REDSTONE, "C", COPPER)),
                    new ShapedRow(
                            "ssd",
                            List.of("ORO", "RAR", "ORO"),
                            Map.of("O", GOLD, "R", REDSTONE, "A", QUARTZ)));

    @Test
    void everyRowHasItsFile() throws IOException {
        for (ShapedRow row : SHAPED_ROWS) {
            JsonObject recipe = recipe(row.id());
            assertEquals(
                    "minecraft:crafting_shaped",
                    recipe.get("type").getAsString(),
                    row.id() + " recipe type");
            assertEquals(
                    row.pattern(),
                    recipe.getAsJsonArray("pattern").asList().stream()
                            .map(JsonElement::getAsString)
                            .toList(),
                    row.id() + " pattern");

            JsonObject key = new JsonObject();
            row.ingredients().forEach(key::addProperty);
            assertEquals(key, recipe.getAsJsonObject("key"), row.id() + " ingredients");

            JsonObject result = recipe.getAsJsonObject("result");
            assertEquals(
                    "projectnublar:" + row.id(),
                    result.get("id").getAsString(),
                    row.id() + " result");
            int count = result.has("count") ? result.get("count").getAsInt() : 1;
            assertEquals(1, count, row.id() + " count");
        }
    }

    private static JsonObject recipe(String id) throws IOException {
        String path = FOLDER + id + ".json";
        InputStream stream = SequencerRecipesTest.class.getResourceAsStream(path);
        assertNotNull(stream, path + " is missing from the test classpath");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private record ShapedRow(String id, List<String> pattern, Map<String, String> ingredients) {}
}
