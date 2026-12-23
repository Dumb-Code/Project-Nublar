package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

/** The shipped crafting recipes and lid ingredients for the Incubator. */
class IncubatorRecipesTest {
    private static final String RECIPE_FOLDER = "/data/projectnublar/recipe/";
    private static final String LIGHT_BLOCKS_PATH =
            "/data/projectnublar/tags/item/light_blocks.json";
    private static final String IRON = "#c:ingots/iron";
    private static final String GOLD = "#c:ingots/gold";
    private static final String REDSTONE = "#c:dusts/redstone";
    private static final String GLASS = "#c:glass_blocks/colorless";
    private static final String WOOL = "#minecraft:wool";
    private static final String WOODEN_CHESTS = "#c:chests/wooden";
    private static final Set<String> PLANT_TANK_IDS =
            Set.of(
                    "projectnublar:iron_plant_tank_ugprade",
                    "projectnublar:iron_plant_tank_upgrade",
                    "projectnublar:gold_plant_tank_upgrade");

    private static final List<ShapedRow> SHAPED_ROWS =
            List.of(
                    new ShapedRow(
                            "incubator_base",
                            List.of("IFI", "UUU"),
                            Map.of(
                                    "I", IRON,
                                    "F", "minecraft:furnace",
                                    "U", "minecraft:quartz_slab")),
                    new ShapedRow(
                            "incubator_nest",
                            List.of("I I", "INI"),
                            Map.of("I", IRON, "N", "#c:nuggets/iron")),
                    new ShapedRow(
                            "incubator_lid",
                            List.of("LAL", "I I"),
                            Map.of("L", GLASS, "A", "#projectnublar:light_blocks", "I", IRON)),
                    new ShapedRow(
                            "incubator_arm_base",
                            List.of(" C ", "IRI"),
                            Map.of("C", "#c:ingots/copper", "I", IRON, "R", REDSTONE)),
                    new ShapedRow(
                            "incubator_arm",
                            List.of("I I", " I ", "ROR"),
                            Map.of("I", IRON, "R", REDSTONE, "O", GOLD)),
                    new ShapedRow(
                            "warm_bulb",
                            List.of(" L ", "IRI", " I "),
                            Map.of("L", GLASS, "I", IRON, "R", REDSTONE)),
                    new ShapedRow(
                            "warmer_bulb",
                            List.of(" L ", "ORO", " I "),
                            Map.of("L", GLASS, "O", GOLD, "R", REDSTONE, "I", IRON)),
                    new ShapedRow(
                            "hot_bulb",
                            List.of(" L ", "BRB", " O "),
                            Map.of(
                                    "L", GLASS,
                                    "B", "minecraft:blaze_powder",
                                    "R", REDSTONE,
                                    "O", GOLD)),
                    new ShapedRow(
                            "small_container_upgrade",
                            List.of("IWI", "WXW", "IWI"),
                            Map.of("I", IRON, "W", WOOL, "X", WOODEN_CHESTS)),
                    new ShapedRow(
                            "large_container_upgrade",
                            List.of("OWO", "WXW", "OWO"),
                            Map.of("O", GOLD, "W", WOOL, "X", WOODEN_CHESTS)));

    @Test
    void everyRowHasItsFile() throws IOException {
        for (ShapedRow row : SHAPED_ROWS) {
            JsonObject recipe = readResource(RECIPE_FOLDER + row.id() + ".json");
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

    @Test
    void noRecipeMakesAPlantTank() throws IOException, URISyntaxException {
        URL folder = IncubatorRecipesTest.class.getResource(RECIPE_FOLDER);
        assertNotNull(folder, RECIPE_FOLDER + " is missing from the test classpath");
        try (var files = Files.walk(Path.of(folder.toURI()))) {
            for (Path path : files.filter(file -> file.toString().endsWith(".json")).toList()) {
                try (Reader reader = Files.newBufferedReader(path)) {
                    JsonElement result =
                            JsonParser.parseReader(reader).getAsJsonObject().get("result");
                    assertFalse(isPlantTank(result), path + " makes a plant tank");
                }
            }
        }
    }

    @Test
    void theLightBlocksTagHoldsItsItems() throws IOException {
        Set<String> expected =
                Set.of(
                        "minecraft:copper_bulb",
                        "minecraft:copper_lantern",
                        "minecraft:exposed_copper_bulb",
                        "minecraft:exposed_copper_lantern",
                        "minecraft:glowstone",
                        "minecraft:lantern",
                        "minecraft:ochre_froglight",
                        "minecraft:oxidized_copper_bulb",
                        "minecraft:oxidized_copper_lantern",
                        "minecraft:pearlescent_froglight",
                        "minecraft:redstone_lamp",
                        "minecraft:sea_lantern",
                        "minecraft:shroomlight",
                        "minecraft:soul_lantern",
                        "minecraft:verdant_froglight",
                        "minecraft:waxed_copper_bulb",
                        "minecraft:waxed_copper_lantern",
                        "minecraft:waxed_exposed_copper_bulb",
                        "minecraft:waxed_exposed_copper_lantern",
                        "minecraft:waxed_oxidized_copper_bulb",
                        "minecraft:waxed_oxidized_copper_lantern",
                        "minecraft:waxed_weathered_copper_bulb",
                        "minecraft:waxed_weathered_copper_lantern",
                        "minecraft:weathered_copper_bulb",
                        "minecraft:weathered_copper_lantern");
        List<JsonElement> values =
                readResource(LIGHT_BLOCKS_PATH).getAsJsonArray("values").asList();
        assertEquals(expected.size(), values.size(), "light blocks tag entry count");
        assertEquals(
                expected,
                values.stream().map(JsonElement::getAsString).collect(Collectors.toSet()));
    }

    private static boolean isPlantTank(JsonElement result) {
        if (result == null || result.isJsonNull()) {
            return false;
        }
        JsonElement id = result.isJsonObject() ? result.getAsJsonObject().get("id") : result;
        return id != null && id.isJsonPrimitive() && PLANT_TANK_IDS.contains(id.getAsString());
    }

    private static JsonObject readResource(String path) throws IOException {
        InputStream stream = IncubatorRecipesTest.class.getResourceAsStream(path);
        assertNotNull(stream, path + " is missing from the test classpath");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private record ShapedRow(String id, List<String> pattern, Map<String, String> ingredients) {
        private ShapedRow {
            pattern = List.copyOf(pattern);
            ingredients = Map.copyOf(ingredients);
        }
    }
}
