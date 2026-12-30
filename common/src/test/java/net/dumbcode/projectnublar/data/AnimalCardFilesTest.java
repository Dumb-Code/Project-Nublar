package net.dumbcode.projectnublar.data;

import static java.util.Map.entry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Checks the shipped Sequencer cards against vanilla gene donors and the F2.0 species table, and
 * the three-colour sets of the Edit tab (F1.5 decision 15): the ten animals of the approved mock-up
 * keep its sets, each other animal takes its set by rule from its gene-data colours, and no
 * dinosaur has a set.
 */
class AnimalCardFilesTest {
    /** The second colour of a one-colour animal: its first colour, 25 % darker. */
    private static final float SECOND_SHADE = 0.75F;

    /** The third colour of a set made by rule: the first colour, 45 % darker. */
    private static final float THIRD_SHADE = 0.55F;

    /**
     * The ten sets of the {@code GR} table of the approved mock-up ({@code
     * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}), as they are.
     */
    private static final Map<String, List<Integer>> MOCK_UP_SETS =
            Map.ofEntries(
                    entry("turtle", List.of(0x4E_9E_40, 0x8F_A8_4A, 0xC9_BC_86)),
                    entry("wolf", List.of(0xED_ED_ED, 0xB8_B0_A4, 0x7E_6E_5A)),
                    entry("pig", List.of(0xFB_C6_CA, 0xF2_A0_A6, 0xD9_70_7C)),
                    entry("cow", List.of(0x5E_3B_24, 0x9A_6A_48, 0xEA_E4_DA)),
                    entry("horse", List.of(0xE0_9A_58, 0xB0_70_3A, 0x5A_34_18)),
                    entry("panda", List.of(0xF4_F4_F4, 0x9A_9A_9A, 0x2A_2A_2A)),
                    entry("chicken", List.of(0xFF_FF_FF, 0xE8_E2_D6, 0xD8_4A_3A)),
                    entry("sheep", List.of(0xF2_EF_E8, 0xD9_D3_C7, 0xB5_AA_9A)),
                    entry("frog", List.of(0x8F_D4_5A, 0x5E_9E_3A, 0xD9_C2_7A)),
                    entry("parrot", List.of(0xE2_3B_2E, 0x3B_7B_E2, 0xF2_D2_3A)));

    private static final Map<String, String> VANILLA_DIETS =
            Map.ofEntries(
                    entry("axolotl", "carnivore"),
                    entry("bat", "carnivore"),
                    entry("bee", "herbivore"),
                    entry("cat", "carnivore"),
                    entry("cave_spider", "carnivore"),
                    entry("chicken", "omnivore"),
                    entry("cod", "carnivore"),
                    entry("cow", "herbivore"),
                    entry("dolphin", "carnivore"),
                    entry("donkey", "herbivore"),
                    entry("fox", "omnivore"),
                    entry("glow_squid", "carnivore"),
                    entry("goat", "herbivore"),
                    entry("hoglin", "herbivore"),
                    entry("horse", "herbivore"),
                    entry("llama", "herbivore"),
                    entry("mooshroom", "herbivore"),
                    entry("mule", "herbivore"),
                    entry("ocelot", "carnivore"),
                    entry("panda", "herbivore"),
                    entry("parrot", "herbivore"),
                    entry("pig", "omnivore"),
                    entry("polar_bear", "carnivore"),
                    entry("pufferfish", "omnivore"),
                    entry("rabbit", "herbivore"),
                    entry("salmon", "carnivore"),
                    entry("sheep", "herbivore"),
                    entry("spider", "carnivore"),
                    entry("squid", "carnivore"),
                    entry("tropical_fish", "omnivore"),
                    entry("turtle", "herbivore"),
                    entry("wolf", "carnivore"),
                    entry("armadillo", "carnivore"),
                    entry("frog", "carnivore"),
                    entry("nautilus", "carnivore"),
                    entry("camel", "herbivore"),
                    entry("sniffer", "herbivore"),
                    entry("villager", "omnivore"));

    /** The keys that a card file may hold. */
    private static final Set<String> KEYS = Set.of("diet", "colours");

    private static final Map<String, String> SPECIES_DIETS =
            Map.of(
                    "tyrannosaurus_rex", "carnivore",
                    "velociraptor", "carnivore",
                    "dilophosaurus", "carnivore",
                    "triceratops", "herbivore",
                    "brachiosaurus", "herbivore",
                    "parasaurolophus", "herbivore",
                    "gallimimus", "omnivore");
    private static final Set<String> DONORS_WITHOUT_CARDS = Set.of("silverfish");

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void everyVanillaGeneDonorHasACardWithAKnownDiet() throws IOException, URISyntaxException {
        URL folder = getClass().getResource("/data/minecraft/gene_data");
        assertNotNull(folder, "Missing vanilla gene data");
        Map<String, String> actual = new HashMap<>();
        try (var files = Files.newDirectoryStream(Path.of(folder.toURI()), "*.json")) {
            for (Path donor : files) {
                String file = donor.getFileName().toString();
                String animal = file.substring(0, file.length() - ".json".length());
                if (DONORS_WITHOUT_CARDS.contains(animal)) {
                    assertNull(getClass().getResource("/data/minecraft/animal_card/" + file), file);
                    continue;
                }
                actual.put(animal, diet("minecraft", file));
            }
        }
        assertEquals(VANILLA_DIETS, actual);
    }

    @Test
    void theSpeciesCardsMatchTheSpeciesTable() throws IOException {
        for (var species : SPECIES_DIETS.entrySet()) {
            assertEquals(
                    species.getValue(),
                    diet("projectnublar", species.getKey() + ".json"),
                    species.getKey());
        }
    }

    @Test
    void theGlowSquidIsACarnivore() throws IOException {
        assertEquals("carnivore", diet("minecraft", "glow_squid.json"));
    }

    @Test
    void theSilverfishHasNoCard() {
        assertNotNull(getClass().getResource("/data/minecraft/gene_data/silverfish.json"));
        assertNull(getClass().getResource("/data/minecraft/animal_card/silverfish.json"));
    }

    @Test
    void theTenMockUpAnimalsHaveTheirSets() throws IOException {
        for (var animal : MOCK_UP_SETS.entrySet()) {
            assertEquals(
                    animal.getValue(),
                    colours("minecraft", animal.getKey() + ".json"),
                    animal.getKey());
        }
    }

    /** The base dinosaur uses the screen's cyan-to-blue set, never its skin colours (D300). */
    @Test
    void noDinosaurCardHasColours() throws IOException {
        for (String species : SPECIES_DIETS.keySet()) {
            assertFalse(hasColours("projectnublar", species + ".json"), species);
        }
    }

    /** An animal that gives no DNA, such as the allay, never shows on the info card. */
    @Test
    void everyVanillaCardIsOfADonor() throws IOException, URISyntaxException {
        URL folder = getClass().getResource("/data/minecraft/animal_card");
        assertNotNull(folder, "Missing vanilla animal cards");
        try (var files = Files.newDirectoryStream(Path.of(folder.toURI()), "*.json")) {
            for (Path card : files) {
                String file = card.getFileName().toString();
                assertNotNull(getClass().getResource("/data/minecraft/gene_data/" + file), file);
            }
        }
    }

    /**
     * Each vanilla card outside the mock-up takes its set by rule from the animal's gene-data
     * colours: the first colour; the second colour, or the first one 25 % darker when there is one
     * colour only; the first one 45 % darker. The first colour is the first base colour, else the
     * first colour of the first coat in file order, as the Isolated view's swatch reads it. The
     * card of an animal with no gene-data colour, or no gene data, has no {@code colours} key.
     */
    @Test
    void everyOtherAnimalTakesItsSetFromItsGeneDataColours()
            throws IOException, URISyntaxException {
        URL folder = getClass().getResource("/data/minecraft/animal_card");
        assertNotNull(folder, "Missing vanilla animal cards");
        int checked = 0;
        try (var files = Files.newDirectoryStream(Path.of(folder.toURI()), "*.json")) {
            for (Path card : files) {
                String file = card.getFileName().toString();
                String animal = file.substring(0, file.length() - ".json".length());
                if (MOCK_UP_SETS.containsKey(animal)) {
                    continue;
                }
                List<Integer> expected = ruleSet(firstCoat(file));
                if (expected.isEmpty()) {
                    assertFalse(hasColours("minecraft", file), animal);
                } else {
                    assertEquals(expected, colours("minecraft", file), animal);
                }
                checked++;
            }
        }
        assertEquals(VANILLA_DIETS.size() - MOCK_UP_SETS.size(), checked);
    }

    private static List<Integer> ruleSet(List<Integer> coat) {
        if (coat.isEmpty()) {
            return List.of();
        }
        int first = coat.getFirst();
        int second = coat.size() > 1 ? coat.get(1) : ARGB.scaleRGB(first, SECOND_SHADE);
        return List.of(first, second, ARGB.scaleRGB(first, THIRD_SHADE));
    }

    /**
     * The colours of the animal's first coat with a colour: {@code base} first, then file order.
     */
    private static List<Integer> firstCoat(String file) throws IOException {
        InputStream stream =
                AnimalCardFilesTest.class.getResourceAsStream("/data/minecraft/gene_data/" + file);
        if (stream == null) {
            return List.of();
        }
        JsonObject coats;
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            coats = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("colors");
        }
        List<Integer> base = numbers(coats.get("base"));
        if (!base.isEmpty()) {
            return base;
        }
        for (Map.Entry<String, JsonElement> coat : coats.entrySet()) {
            List<Integer> colours = numbers(coat.getValue());
            if (!colours.isEmpty()) {
                return colours;
            }
        }
        return List.of();
    }

    private static String diet(String namespace, String file) throws IOException {
        String path = "/data/" + namespace + "/animal_card/" + file;
        JsonElement diet = card(path).get("diet");
        assertTrue(diet.isJsonPrimitive() && diet.getAsJsonPrimitive().isString(), path);
        return diet.getAsString();
    }

    /** The card's {@code colours}, or an empty list when it has none. */
    private static List<Integer> colours(String namespace, String file) throws IOException {
        return numbers(card("/data/" + namespace + "/animal_card/" + file).get("colours"));
    }

    /** Whether the card holds the {@code colours} key at all, also as an empty list. */
    private static boolean hasColours(String namespace, String file) throws IOException {
        return card("/data/" + namespace + "/animal_card/" + file).has("colours");
    }

    private static JsonObject card(String path) throws IOException {
        InputStream stream = AnimalCardFilesTest.class.getResourceAsStream(path);
        assertNotNull(stream, path);
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            JsonObject card = JsonParser.parseReader(reader).getAsJsonObject();
            assertTrue(KEYS.containsAll(card.keySet()), path + " has " + card.keySet());
            return card;
        }
    }

    private static List<Integer> numbers(@Nullable JsonElement list) {
        if (list == null) {
            return List.of();
        }
        List<Integer> numbers = new ArrayList<>();
        for (JsonElement number : list.getAsJsonArray()) {
            numbers.add(number.getAsInt());
        }
        return List.copyOf(numbers);
    }
}
