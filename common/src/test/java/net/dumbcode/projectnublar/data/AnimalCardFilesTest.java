package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Checks the shipped Sequencer cards against vanilla gene donors and the F2.0 species table. */
class AnimalCardFilesTest {
    private static final Set<String> DIETS = Set.of("carnivore", "herbivore", "omnivore");
    private static final Map<String, String> SPECIES_DIETS =
            Map.of(
                    "tyrannosaurus_rex", "carnivore",
                    "velociraptor", "carnivore",
                    "dilophosaurus", "carnivore",
                    "triceratops", "herbivore",
                    "brachiosaurus", "herbivore",
                    "gallimimus", "omnivore");

    @Test
    void everyVanillaGeneDonorHasACardWithAKnownDiet() throws IOException, URISyntaxException {
        URL folder = getClass().getResource("/data/minecraft/gene_data");
        assertNotNull(folder, "Missing vanilla gene data");
        try (var files = Files.newDirectoryStream(Path.of(folder.toURI()), "*.json")) {
            var donors = files.iterator();
            assertTrue(donors.hasNext(), "Empty vanilla gene data");
            while (donors.hasNext()) {
                String file = donors.next().getFileName().toString();
                assertTrue(DIETS.contains(diet("minecraft", file)), file);
            }
        }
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
