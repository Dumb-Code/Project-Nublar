package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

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

/** The shipped crafting recipes for the tank upgrades, computer chips and Leveling Sensor. */
class MachineUpgradeRecipesTest {
    private static final String FOLDER = "/data/projectnublar/recipe/";
    private static final String IRON = "#c:ingots/iron";
    private static final String GOLD = "#c:ingots/gold";
    private static final String DIAMOND = "#c:gems/diamond";
    private static final String COPPER = "#c:ingots/copper";
    private static final String REDSTONE = "#c:dusts/redstone";
    private static final String GLASS = "#c:glass_blocks/colorless";
    private static final String BUCKET = "minecraft:bucket";

    private static final List<ShapedRow> SHAPED_ROWS = List.of(
            new ShapedRow("iron_tank_upgrade", List.of("ILI", "LBL", "ILI"),
                    Map.of("I", IRON, "L", GLASS, "B", BUCKET)),
            new ShapedRow("gold_tank_upgrade", List.of("OLO", "LBL", "OLO"),
                    Map.of("O", GOLD, "L", GLASS, "B", BUCKET)),
            new ShapedRow("diamond_tank_upgrade", List.of("ODO", "LBL", "ODO"),
                    Map.of("O", GOLD, "D", DIAMOND, "L", GLASS, "B", BUCKET)),
            new ShapedRow("iron_computer_chip", List.of("RIR", "ICI", "RIR"),
                    Map.of("R", REDSTONE, "I", IRON, "C", COPPER)),
            new ShapedRow("gold_computer_chip", List.of("ROR", "OCO", "ROR"),
                    Map.of("R", REDSTONE, "O", GOLD, "C", COPPER)),
            new ShapedRow("diamond_computer_chip", List.of("RDR", "OCO", "RDR"),
                    Map.of("R", REDSTONE, "D", DIAMOND, "O", GOLD, "C", COPPER)),
            new ShapedRow("leveling_sensor", List.of(" A ", "CRC", " O "),
                    Map.of("A", "#c:gems/quartz", "C", COPPER, "R", REDSTONE, "O", GOLD)));

    @Test
    void everyRowHasItsFile() throws IOException {
        for (ShapedRow row : SHAPED_ROWS) {
            JsonObject recipe = recipe(row.id(), "minecraft:crafting_shaped");
            assertEquals(row.pattern(), recipe.getAsJsonArray("pattern").asList().stream()
                    .map(element -> element.getAsString()).toList(), row.id() + " pattern");

            JsonObject key = new JsonObject();
            row.ingredients().forEach(key::addProperty);
            assertEquals(key, recipe.getAsJsonObject("key"), row.id() + " ingredients");
        }

        String netherite = "netherite_tank_upgrade";
        JsonObject recipe = recipe(netherite, "minecraft:crafting_shapeless");
        List<String> ingredients = recipe.getAsJsonArray("ingredients").asList().stream()
                .map(element -> element.getAsString()).sorted().toList();
        assertEquals(List.of("#c:ingots/netherite", "projectnublar:diamond_tank_upgrade"),
                ingredients, netherite + " ingredients");
    }

    private static JsonObject recipe(String id, String type) throws IOException {
        String path = FOLDER + id + ".json";
        InputStream stream = MachineUpgradeRecipesTest.class.getResourceAsStream(path);
        assertNotNull(stream, path + " is missing from the test classpath");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            JsonObject recipe = JsonParser.parseReader(reader).getAsJsonObject();
            assertEquals(type, recipe.get("type").getAsString(), id + " recipe type");
            JsonObject result = recipe.getAsJsonObject("result");
            assertEquals("projectnublar:" + id, result.get("id").getAsString(), id + " result");
            return recipe;
        }
    }

    private record ShapedRow(String id, List<String> pattern, Map<String, String> ingredients) {
    }
}
