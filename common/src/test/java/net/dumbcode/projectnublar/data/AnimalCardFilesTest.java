package net.dumbcode.projectnublar.data;

import static java.util.Map.entry;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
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
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Checks the shipped Sequencer cards against vanilla gene donors and the F2.0 species table. */
class AnimalCardFilesTest {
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
                    entry("wolf", "carnivore"));
    private static final Map<String, String> SPECIES_DIETS =
            Map.of(
                    "tyrannosaurus_rex", "carnivore",
                    "velociraptor", "carnivore",
                    "dilophosaurus", "carnivore",
                    "triceratops", "herbivore",
                    "brachiosaurus", "herbivore",
                    "gallimimus", "omnivore");
    private static final Set<String> DONORS_WITHOUT_CARDS = Set.of("silverfish");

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
    void sixSpeciesCardsMatchTheSpeciesTable() throws IOException {
        for (var species : SPECIES_DIETS.entrySet()) {
            assertEquals(
                    species.getValue(),
                    diet("projectnublar", species.getKey() + ".json"),
                    species.getKey());
        }
    }

    @Test
    void allayAndGlowSquidUseTheirAssignedDiets() throws IOException {
        assertEquals("omnivore", diet("minecraft", "allay.json"));
        assertEquals("carnivore", diet("minecraft", "glow_squid.json"));
    }

    @Test
    void theSilverfishHasNoCard() {
        assertNotNull(getClass().getResource("/data/minecraft/gene_data/silverfish.json"));
        assertNull(getClass().getResource("/data/minecraft/animal_card/silverfish.json"));
    }

    private static String diet(String namespace, String file) throws IOException {
        String path = "/data/" + namespace + "/animal_card/" + file;
        InputStream stream = AnimalCardFilesTest.class.getResourceAsStream(path);
        assertNotNull(stream, path);
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var card = JsonParser.parseReader(reader).getAsJsonObject();
            assertEquals(Set.of("diet"), card.keySet(), path);
            JsonElement diet = card.get("diet");
            assertTrue(diet.isJsonPrimitive() && diet.getAsJsonPrimitive().isString(), path);
            return diet.getAsString();
        }
    }
}
