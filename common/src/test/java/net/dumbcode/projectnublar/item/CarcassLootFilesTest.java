package net.dumbcode.projectnublar.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** The generated harvest tables of a carcass and the imported meat sprites. */
final class CarcassLootFilesTest {
    private static final Path TABLES =
            RepositoryFiles.resolve(
                    Path.of(
                            "common/src/generated/resources/data/projectnublar",
                            "loot_table/carcass"));
    private static final Path SPRITES =
            RepositoryFiles.resolve(
                    Path.of(
                            "common/src/main/resources/assets/projectnublar",
                            "textures/item/meat"));
    private static final List<String> SPECIES =
            List.of(
                    "brachiosaurus",
                    "dilophosaurus",
                    "gallimimus",
                    "parasaurolophus",
                    "triceratops",
                    "tyrannosaurus_rex",
                    "velociraptor");

    @Test
    void eachSpeciesHasAHarvestAndACookedHarvestTable() throws IOException {
        Set<String> expected = new TreeSet<>();
        for (String species : SPECIES) {
            expected.add(species + "/harvest.json");
            expected.add(species + "/harvest_cooked.json");
        }
        Set<String> found =
                tableFiles().stream()
                        .map(file -> TABLES.relativize(file).toString().replace('\\', '/'))
                        .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(expected, found);
    }

    @Test
    void aHarvestTableDropsOnlyTheRawMeatOfItsSpeciesOneToTwo() throws IOException {
        for (String species : SPECIES) {
            assertDropsOneToTwo(species + "/harvest", species + "_raw_meat");
        }
    }

    @Test
    void aCookedTableDropsOnlyTheCookedMeatOfItsSpecies() throws IOException {
        for (String species : SPECIES) {
            assertDropsOneToTwo(species + "/harvest_cooked", species + "_cooked_meat");
        }
    }

    @Test
    void everyHarvestTableKnowsTheTool() throws IOException {
        for (String name : tableNames()) {
            assertEquals("minecraft:entity_interact", table(name).get("type").getAsString(), name);
        }
    }

    @Test
    void everyHarvestTableAddsOnePiecePerLootingLevel() throws IOException {
        for (String name : tableNames()) {
            JsonObject bonus = entryFunctions(name).get(1).getAsJsonObject();
            assertEquals("minecraft:apply_bonus", bonus.get("function").getAsString(), name);
            assertEquals("minecraft:looting", bonus.get("enchantment").getAsString(), name);
            assertEquals(
                    "minecraft:binomial_with_bonus_count",
                    bonus.get("formula").getAsString(),
                    name);
            assertFalse(bonus.has("conditions"), name);
            JsonObject parameters = bonus.getAsJsonObject("parameters");
            assertEquals(0, parameters.get("extra").getAsInt(), name);
            assertEquals(1, parameters.get("probability").getAsDouble(), 1e-6, name);
        }
    }

    @Test
    void noTableNamesAToothAClawAHornOrTissue() throws IOException {
        List<Path> files = tableFiles();
        assertFalse(files.isEmpty(), "No harvest table in " + TABLES);
        for (Path file : files) {
            String table = Files.readString(file);
            for (String part : List.of("tooth", "claw", "horn", "tissue")) {
                assertFalse(table.contains(part), file + " names a " + part);
            }
        }
    }

    @Test
    void eachMeatSpriteIs16By16AndExists() throws IOException {
        for (String species : SPECIES) {
            for (String state : List.of("raw", "cooked")) {
                Path file = SPRITES.resolve(species + "_" + state + ".png");
                assertTrue(Files.isRegularFile(file), "Missing " + file);
                BufferedImage sprite = ImageIO.read(file.toFile());
                assertNotNull(sprite, file.toString());
                assertEquals(16, sprite.getWidth(), file.toString());
                assertEquals(16, sprite.getHeight(), file.toString());
            }
        }
    }

    /**
     * Checks the whole table: one roll, one item, the count of 1 to 2 and then the Looting bonus.
     */
    private static void assertDropsOneToTwo(String name, String item) throws IOException {
        JsonObject table = table(name);
        assertFalse(table.has("functions"), name);

        JsonObject pool = only(table, "pools", name);
        assertEquals(1, pool.get("rolls").getAsDouble(), 1e-6, name);
        assertFalse(pool.has("functions"), name);
        assertFalse(pool.has("conditions"), name);

        JsonObject entry = only(pool, "entries", name);
        assertEquals("minecraft:item", entry.get("type").getAsString(), name);
        assertEquals("projectnublar:" + item, entry.get("name").getAsString(), name);
        assertFalse(entry.has("conditions"), name);

        JsonArray functions = entryFunctions(name);
        assertEquals(2, functions.size(), name);
        JsonObject function = functions.get(0).getAsJsonObject();
        assertEquals("minecraft:set_count", function.get("function").getAsString(), name);
        assertFalse(function.has("conditions"), name);
        JsonObject count = function.getAsJsonObject("count");
        assertEquals("minecraft:uniform", count.get("type").getAsString(), name);
        assertEquals(1, count.get("min").getAsDouble(), 1e-6, name);
        assertEquals(2, count.get("max").getAsDouble(), 1e-6, name);
    }

    private static List<String> tableNames() {
        return SPECIES.stream()
                .flatMap(species -> Stream.of(species + "/harvest", species + "/harvest_cooked"))
                .toList();
    }

    private static JsonObject table(String name) throws IOException {
        return JsonParser.parseString(Files.readString(TABLES.resolve(name + ".json")))
                .getAsJsonObject();
    }

    private static JsonArray entryFunctions(String name) throws IOException {
        return only(only(table(name), "pools", name), "entries", name).getAsJsonArray("functions");
    }

    private static JsonObject only(JsonObject parent, String key, String name) {
        JsonArray array = parent.getAsJsonArray(key);
        assertEquals(1, array.size(), name + " " + key);
        return array.get(0).getAsJsonObject();
    }

    private static List<Path> tableFiles() throws IOException {
        assertTrue(Files.isDirectory(TABLES), "Missing " + TABLES);
        try (var files = Files.walk(TABLES)) {
            return files.filter(Files::isRegularFile).toList();
        }
    }
}
