package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The shipped {@code gene_data} files hold the column "Current table (wins)" of the donor catalogue
 * ({@code docs/ai-behaviour-genetics-reconciliation.md}) as percent deltas: +75 is "plus 75 %". A
 * unit test has no built gene registry, so the test reads the files by gene name through {@link
 * Genes#byName}, which needs none; {@code GeneDataGameTests} reads them through the codec.
 */
class GeneDataTableTest {
    private static final String FOLDER = "/data/minecraft/gene_data";

    /** One row per catalogue value that has a gene. Scent and vision values have none (D585). */
    private static final List<Row> CATALOGUE =
            List.of(
                    new Row("bat", "size", -25),
                    new Row("bat", "nocturnal", 25),
                    new Row("polar_bear", "strength", 50),
                    new Row("polar_bear", "defense", 75),
                    new Row("polar_bear", "speed", 20),
                    new Row("polar_bear", "size", 50),
                    new Row("polar_bear", "health", 35),
                    new Row("polar_bear", "aggression", 45),
                    new Row("panda", "strength", 25),
                    new Row("panda", "defense", -50),
                    new Row("panda", "eat_rate", -10),
                    new Row("panda", "stomach_capacity", 75),
                    new Row("panda", "fertility", -25),
                    new Row("panda", "speed", 10),
                    new Row("turtle", "defense", 50),
                    new Row("turtle", "health", 75),
                    new Row("turtle", "underwater_capacity", 125),
                    new Row("turtle", "speed", -50),
                    new Row("turtle", "immunity", 125),
                    new Row("wolf", "herd_size", 75),
                    new Row("wolf", "pack_size", 75),
                    new Row("wolf", "speed", 25),
                    new Row("wolf", "intelligence", 75),
                    new Row("wolf", "tamability", 100),
                    new Row("hoglin", "heat_resistance", 55),
                    new Row("hoglin", "size", 75),
                    new Row("hoglin", "tamability", -75),
                    new Row("hoglin", "strength", 50),
                    new Row("hoglin", "defense", 30),
                    new Row("hoglin", "aggression", 87),
                    new Row("axolotl", "health_regen", 55),
                    new Row("axolotl", "tamability", 15),
                    new Row("axolotl", "aggression", 15),
                    new Row("axolotl", "size", -35),
                    new Row("goat", "herd_size", 25),
                    new Row("goat", "pack_size", 25),
                    new Row("goat", "intelligence", 25),
                    new Row("goat", "strength", 16),
                    new Row("goat", "speed", 10),
                    new Row("dolphin", "underwater_capacity", 75),
                    new Row("dolphin", "speed", 35),
                    new Row("dolphin", "intelligence", 75),
                    new Row("dolphin", "herd_size", 20),
                    new Row("dolphin", "pack_size", 20),
                    new Row("fox", "speed", 70),
                    new Row("fox", "intelligence", 30),
                    new Row("sheep", "intelligence", -25),
                    new Row("sheep", "herd_size", 50),
                    new Row("sheep", "pack_size", 50),
                    new Row("sheep", "stress_tolerance", 20),
                    new Row("cow", "herd_size", 50),
                    new Row("cow", "pack_size", 50),
                    new Row("pig", "defense", 20),
                    new Row("pig", "immunity", 25),
                    new Row("rabbit", "speed", 50),
                    new Row("rabbit", "size", -75),
                    new Row("chicken", "intelligence", -50),
                    new Row("parrot", "intelligence", 25),
                    new Row("parrot", "tamability", 30),
                    new Row("llama", "defense", 25),
                    new Row("llama", "stomach_capacity", 30),
                    new Row("llama", "tamability", 25),
                    new Row("horse", "speed", 15),
                    new Row("horse", "tamability", 40),
                    new Row("horse", "jump", 30),
                    new Row("mule", "speed", -20),
                    new Row("mule", "tamability", 30),
                    new Row("mule", "fertility", -40),
                    new Row("mule", "intelligence", 20),
                    new Row("donkey", "speed", -20),
                    new Row("donkey", "intelligence", 25),
                    new Row("donkey", "strength", 25),
                    new Row("cat", "intelligence", 50),
                    new Row("cat", "tamability", 45),
                    new Row("cat", "size", -60),
                    new Row("cat", "stress_tolerance", 30),
                    new Row("ocelot", "speed", 50),
                    new Row("ocelot", "tamability", -35),
                    new Row("ocelot", "size", -60),
                    new Row("mooshroom", "immunity", 50),
                    new Row("cod", "underwater_capacity", 30),
                    new Row("cod", "size", -50),
                    new Row("cod", "health", -50),
                    new Row("salmon", "underwater_capacity", 30),
                    new Row("salmon", "size", -50),
                    new Row("salmon", "health", -50),
                    new Row("pufferfish", "underwater_capacity", 30),
                    new Row("pufferfish", "size", -50),
                    new Row("pufferfish", "health", -50),
                    new Row("tropical_fish", "underwater_capacity", 30),
                    new Row("tropical_fish", "size", -50),
                    new Row("tropical_fish", "health", -50),
                    new Row("squid", "health_regen", 25),
                    new Row("squid", "underwater_capacity", 50),
                    new Row("squid", "health", -30),
                    new Row("glow_squid", "health_regen", 30),
                    new Row("glow_squid", "underwater_capacity", 50),
                    new Row("glow_squid", "health", -30),
                    new Row("bee", "speed", 30),
                    new Row("bee", "size", -50),
                    new Row("bee", "health", -30),
                    new Row("spider", "nocturnal", 75),
                    new Row("cave_spider", "size", -50),
                    // The lead set these; the donor catalogue has no Silverfish row.
                    new Row("silverfish", "speed", 30),
                    new Row("silverfish", "size", -50),
                    new Row("armadillo", "immunity", 15),
                    new Row("armadillo", "defense", 55),
                    new Row("armadillo", "gestation_time", 40),
                    new Row("sniffer", "energy", -25),
                    new Row("sniffer", "speed", -30),
                    new Row("sniffer", "health_regen", 43),
                    new Row("frog", "jump", 43),
                    new Row("frog", "egg_clutch", 25),
                    new Row("frog", "underwater_capacity", 15),
                    new Row("camel", "thirst", -30),
                    new Row("camel", "stomach_capacity", -25),
                    new Row("camel", "energy", 35),
                    new Row("camel", "health", 25),
                    new Row("nautilus", "underwater_capacity", 35),
                    new Row("nautilus", "health_regen", 25),
                    new Row("nautilus", "speed", -5),
                    // Agility is not in the catalogue: the lead's donor values of D757.
                    new Row("ocelot", "agility", 30),
                    new Row("cat", "agility", 20),
                    new Row("rabbit", "agility", 20),
                    new Row("turtle", "agility", -30));

    /** Donors that ship with no gene value: the villager's genes are rolled at hatch (D578). */
    private static final List<String> NO_VALUE = List.of("villager");

    private static final List<String> NEW_DONORS =
            List.of("frog", "camel", "sniffer", "armadillo", "nautilus", "villager");

    /** The most common opaque colour of each wolf variant's vanilla 26.2 texture. */
    private static final Map<String, List<Integer>> WOLF_COATS =
            Map.of(
                    "base", List.of(0xB2B2B2),
                    "ashen", List.of(0x948B93),
                    "black", List.of(0x39363C),
                    "pale", List.of(0xD3CFCF),
                    "rusty", List.of(0x6B4234),
                    "snowy", List.of(0xD0D9DA),
                    "spotted", List.of(0x302F37),
                    "striped", List.of(0xBFA779),
                    "woods", List.of(0x493B2A));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** Each shipped file holds exactly its catalogue rows, so a missing or extra value fails. */
    @Test
    void everyShippedValueIsTheCatalogueValue() throws IOException, URISyntaxException {
        Map<String, Map<String, Double>> expected = new TreeMap<>();
        for (Row row : CATALOGUE) {
            expected.computeIfAbsent(row.donor(), donor -> new TreeMap<>())
                    .put(row.gene(), row.percent());
        }
        for (String donor : NO_VALUE) {
            expected.put(donor, new TreeMap<>());
        }

        Map<String, Map<String, Double>> shipped = new TreeMap<>();
        shippedFiles().forEach((donor, file) -> shipped.put(donor, new TreeMap<>(genes(file))));

        assertEquals(expected, shipped);
    }

    @Test
    void allayHasNoEntry() throws IOException, URISyntaxException {
        assertFalse(shippedFiles().containsKey("allay"));
    }

    @Test
    void theSixNewDonorsHaveEntries() throws IOException, URISyntaxException {
        Map<String, JsonObject> files = shippedFiles();
        for (String donor : NEW_DONORS) {
            assertTrue(files.containsKey(donor), donor + " has no gene data");
            assertEquals(Map.of("base", List.of()), colours(files.get(donor)), donor);
        }
    }

    /** "Group size" of the table sets both group genes (decision 6). */
    @Test
    void groupSizeSetsHerdAndPackSize() throws IOException, URISyntaxException {
        Map<String, JsonObject> files = shippedFiles();
        for (String donor : List.of("wolf", "goat", "dolphin", "sheep", "cow")) {
            Map<String, Double> genes = genes(files.get(donor));
            assertTrue(genes.containsKey("herd_size"), donor);
            assertEquals(genes.get("herd_size"), genes.get("pack_size"), donor);
        }
    }

    /** Beta has no scent gene (D48) and no vision gene (D262); every value names a real gene. */
    @Test
    void noScentOrVisionValueShips() throws IOException, URISyntaxException {
        for (Map.Entry<String, JsonObject> file : shippedFiles().entrySet()) {
            for (String gene : genes(file.getValue()).keySet()) {
                assertNotNull(Genes.byName(gene), file.getKey() + " names no gene: " + gene);
                for (String word : List.of("scent", "smell", "vision", "sight")) {
                    assertFalse(gene.contains(word), file.getKey() + " ships " + gene);
                }
            }
        }
    }

    @Test
    void wolfHasItsVariantPalettes() throws IOException, URISyntaxException {
        assertEquals(WOLF_COATS, colours(shippedFiles().get("wolf")));
    }

    /** Reads every shipped gene data file, by entity path. */
    private static Map<String, JsonObject> shippedFiles() throws IOException, URISyntaxException {
        URL folder = GeneDataTableTest.class.getResource(FOLDER);
        assertNotNull(folder, "Missing vanilla gene data");
        Map<String, JsonObject> files = new HashMap<>();
        try (var paths = Files.newDirectoryStream(Path.of(folder.toURI()), "*.json")) {
            for (Path path : paths) {
                String name = path.getFileName().toString();
                files.put(
                        name.substring(0, name.length() - ".json".length()),
                        JsonParser.parseString(Files.readString(path)).getAsJsonObject());
            }
        }
        return files;
    }

    /** The gene values of a file, by gene name without the mod's namespace. */
    private static Map<String, Double> genes(JsonObject file) {
        Map<String, Double> genes = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> gene : file.getAsJsonObject("genes").entrySet()) {
            genes.put(Identifier.parse(gene.getKey()).getPath(), gene.getValue().getAsDouble());
        }
        return genes;
    }

    /** The coats of a file and their colours. */
    private static Map<String, List<Integer>> colours(JsonObject file) {
        Map<String, List<Integer>> coats = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> coat : file.getAsJsonObject("colors").entrySet()) {
            List<Integer> colours = new ArrayList<>();
            for (JsonElement colour : coat.getValue().getAsJsonArray()) {
                colours.add(colour.getAsInt());
            }
            coats.put(coat.getKey(), colours);
        }
        return coats;
    }

    /**
     * One catalogue value.
     *
     * @param donor the donor's entity path in the {@code minecraft} namespace
     * @param gene the gene name
     * @param percent the value, a percent delta
     */
    private record Row(String donor, String gene, double percent) {}
}
