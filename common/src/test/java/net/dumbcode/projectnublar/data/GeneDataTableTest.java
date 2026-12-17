package net.dumbcode.projectnublar.data;

import static java.util.Map.entry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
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
import net.dumbcode.projectnublar.api.dinosaur.EditRules;
import net.dumbcode.projectnublar.api.gene.GeneData;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.client.color.ColorLerper;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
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
                    new Row("wolf", "social", 75),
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
                    new Row("goat", "social", 25),
                    new Row("goat", "intelligence", 25),
                    new Row("goat", "strength", 16),
                    new Row("goat", "speed", 10),
                    new Row("dolphin", "underwater_capacity", 75),
                    new Row("dolphin", "speed", 35),
                    new Row("dolphin", "intelligence", 75),
                    new Row("dolphin", "social", 20),
                    new Row("fox", "speed", 70),
                    new Row("fox", "intelligence", 30),
                    new Row("sheep", "intelligence", -25),
                    new Row("sheep", "social", 50),
                    new Row("sheep", "stress_tolerance", 20),
                    new Row("cow", "social", 50),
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
                    new Row("frog", "fertility", 25),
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
                    "chestnut", List.of(0xE1C0AE),
                    "pale", List.of(0xD3CFCF),
                    "rusty", List.of(0x6B4234),
                    "snowy", List.of(0xD0D9DA),
                    "spotted", List.of(0x302F37),
                    "striped", List.of(0xBFA779),
                    "woods", List.of(0x493B2A));

    /**
     * The coats of the other animals whose variants' vanilla 26.2 textures give them: the most
     * common opaque colour, then the most common one that is clearly another colour.
     */
    private static final Map<String, Map<String, List<Integer>>> MEASURED_COATS =
            Map.of(
                    "cat",
                    Map.ofEntries(
                            entry("base", List.of()),
                            entry("tabby", List.of(0x74563E, 0xE9D9C2)),
                            entry("black", List.of(0x1C1827, 0xEAEAEA)),
                            entry("red", List.of(0xEAA939, 0xEAEAEA)),
                            entry("siamese", List.of(0xE9DCC7, 0x312720)),
                            entry("british_shorthair", List.of(0x999D9B)),
                            entry("calico", List.of(0xDCDEDE, 0xDB9C3E)),
                            entry("persian", List.of(0xFFE0B2, 0xD0A46E)),
                            entry("ragdoll", List.of(0xDAD6D2, 0xAB9E94)),
                            entry("white", List.of(0xFDF9FB, 0xD3D3D3)),
                            entry("jellie", List.of(0x4B4A4A, 0xD7D7D7)),
                            entry("all_black", List.of(0x161524))),
                    "cow",
                    Map.of(
                            "base", List.of(),
                            "temperate", List.of(0x443626, 0xB3B3B3),
                            "warm", List.of(0x7B311F, 0xD19985),
                            "cold", List.of(0xC77A48, 0x884A30)),
                    "pig",
                    Map.of(
                            "base", List.of(0xB2B2B2),
                            "temperate", List.of(0xE6918B, 0xC6615A),
                            "warm", List.of(0xCE7439, 0x893B34),
                            "cold", List.of(0xBF8C6D, 0xE6CB95)),
                    "chicken",
                    Map.of(
                            "base", List.of(0xB2B2B2, 0xD40409),
                            "temperate", List.of(0xD3D3D3, 0xFFFFFF),
                            "warm", List.of(0xF3AC60, 0xFFDD95),
                            "cold", List.of(0x81768A, 0x524D60)),
                    "frog",
                    Map.of(
                            "base", List.of(),
                            "temperate", List.of(0xAB623D, 0xE58857),
                            "warm", List.of(0xBCB9A2, 0x91917F),
                            "cold", List.of(0x496B1E, 0xBEAD6A)),
                    "axolotl",
                    Map.of(
                            "base", List.of(),
                            "lucy", List.of(0xFBC1E3, 0xC8629E),
                            "wild", List.of(0xA27A56, 0x604C3B),
                            "gold", List.of(0xFFD11B, 0xD69A1F),
                            "cyan", List.of(0xE2EEFF, 0x8FBFF3),
                            "blue", List.of(0xAFB2FF, 0x6874EC)),
                    "llama",
                    Map.of(
                            "base", List.of(0xB2B2B2),
                            "creamy", List.of(0xF5E2B8),
                            "white", List.of(0xF4F4EB, 0xC8C8C8),
                            "brown", List.of(0x774D1C),
                            "gray", List.of(0xE6E6D5, 0xACAAA4)));

    /**
     * The {@code base} coat of each donor with one vanilla 26.2 texture and no variant that F1.5b
     * measured: the most common opaque colour, then the most common one that differs from it by
     * more than 30 in a channel. Two second colours are picked to look like the animal: the green
     * of the sniffer's back, and the brown of the villager's robe, which is in the plains overlay.
     */
    private static final Map<String, List<Integer>> MEASURED_BASE_COATS =
            Map.of(
                    "armadillo", List.of(0x824848, 0xB67B76),
                    "camel", List.of(0xCB9337, 0xF5BA5D),
                    "glow_squid", List.of(0x095656, 0x32A1A1),
                    "goat", List.of(0xFAFAFA, 0xDBD5C2),
                    "nautilus", List.of(0xED634C, 0xE1D7CD),
                    "sniffer", List.of(0x500808, 0x2C734D),
                    "villager", List.of(0xBE886C, 0x71544D));

    /** The variants of each vanilla animal that has any, by the coat name that its id gives. */
    private static final Map<String, String> VARIANTS =
            Map.ofEntries(
                    entry("wolf", "ashen black chestnut pale rusty snowy spotted striped woods"),
                    entry(
                            "cat",
                            "tabby black red siamese british_shorthair calico persian ragdoll white"
                                    + " jellie all_black"),
                    entry("cow", "temperate warm cold"),
                    entry("pig", "temperate warm cold"),
                    entry("chicken", "temperate warm cold"),
                    entry("frog", "temperate warm cold"),
                    entry("axolotl", "lucy wild gold cyan blue"),
                    entry("parrot", "red_blue blue green yellow_blue gray"),
                    entry("rabbit", "brown white black white_splotched gold salt evil"),
                    entry("mooshroom", "red brown"),
                    entry("sheep", "white pink gray light_gray brown black"),
                    entry("horse", "white creamy chestnut brown black gray dark_brown"),
                    entry("llama", "creamy white brown gray"));

    /** The second colour of a wool coat: the first one, 25 % darker. */
    private static final float DARKER_WOOL = 0.75F;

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
            assertEquals(measuredCoats(donor), colours(files.get(donor)), donor);
        }
    }

    /**
     * No donor shows the dim grey of an animal with no colours on the Edit tab: its card has a set,
     * or it has no card, as the silverfish with no diet, and its gene data gives the set.
     */
    @Test
    void everyDonorHasAColourSet() throws IOException, URISyntaxException {
        Map<String, JsonObject> files = shippedFiles();
        for (String donor : files.keySet()) {
            String path = "/data/minecraft/animal_card/" + donor + ".json";
            URL card = GeneDataTableTest.class.getResource(path);
            if (card == null) {
                GeneData data = new GeneData(Map.of(), colours(files.get(donor)));
                assertFalse(EditRules.donorSwatchColours(data, null).isEmpty(), donor);
                continue;
            }
            JsonObject file =
                    JsonParser.parseString(Files.readString(Path.of(card.toURI())))
                            .getAsJsonObject();
            assertTrue(file.has("colours"), donor + " has a card with no colour set");
        }
    }

    /** Also a coat with one colour, and a coat with none, which falls back to another one. */
    @Test
    void everyCoatOfEveryDonorGivesTwoSwatches() throws IOException, URISyntaxException {
        for (Map.Entry<String, JsonObject> file : shippedFiles().entrySet()) {
            Map<String, List<Integer>> coats = colours(file.getValue());
            GeneData data = new GeneData(Map.of(), coats);
            for (String coat : coats.keySet()) {
                String name = file.getKey() + " " + coat;
                List<Integer> swatches = EditRules.donorSwatchColours(data, coat);
                assertEquals(2, swatches.size(), name);
                assertNotEquals(swatches.get(0), swatches.get(1), name);
            }
        }
    }

    /** "Group size" of the table sets the one group gene (D889). */
    @Test
    void groupSizeSetsSocial() throws IOException, URISyntaxException {
        Map<String, JsonObject> files = shippedFiles();
        for (String donor : List.of("wolf", "goat", "dolphin", "sheep", "cow")) {
            assertTrue(genes(files.get(donor)).containsKey("social"), donor);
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

    @Test
    void theMeasuredCoatsShip() throws IOException, URISyntaxException {
        Map<String, JsonObject> files = shippedFiles();
        for (Map.Entry<String, Map<String, List<Integer>>> animal : MEASURED_COATS.entrySet()) {
            assertEquals(animal.getValue(), colours(files.get(animal.getKey())), animal.getKey());
        }
        for (String animal : MEASURED_BASE_COATS.keySet()) {
            assertEquals(measuredCoats(animal), colours(files.get(animal)), animal);
        }
    }

    /**
     * A sheep has a coat for its natural wool colours only: the colour that the game draws the wool
     * in, then that one darker.
     */
    @Test
    void aSheepsCoatIsItsWoolColour() throws IOException, URISyntaxException {
        Map<String, List<Integer>> expected = new HashMap<>();
        expected.put("base", List.of(0xB4947D, 0xB2B2B2));
        for (String colour : VARIANTS.get("sheep").split(" ")) {
            DyeColor dye = DyeColor.byName(colour, null);
            int wool = ARGB.transparent(ColorLerper.Type.SHEEP.getColor(dye));
            expected.put(colour, List.of(wool, ARGB.scaleRGB(wool, DARKER_WOOL)));
        }
        assertEquals(expected, colours(shippedFiles().get("sheep")));
    }

    /** The file itself holds a colour for each variant, so no donor falls back to another coat. */
    @Test
    void everyVariantHasItsOwnCoat() throws IOException, URISyntaxException {
        Map<String, JsonObject> files = shippedFiles();
        for (Map.Entry<String, String> animal : VARIANTS.entrySet()) {
            Map<String, List<Integer>> coats = colours(files.get(animal.getKey()));
            for (String variant : animal.getValue().split(" ")) {
                assertFalse(
                        coats.getOrDefault(variant, List.of()).isEmpty(),
                        animal.getKey() + " has no coat for " + variant);
            }
        }
    }

    /** The coats that were measured for an animal, with one {@code base} coat or with variants. */
    private static Map<String, List<Integer>> measuredCoats(String animal) {
        List<Integer> base = MEASURED_BASE_COATS.get(animal);
        return base == null ? MEASURED_COATS.get(animal) : Map.of("base", base);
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
