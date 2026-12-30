package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.Test;

/**
 * Each shipped species names a diet file that ships too: {@code DietReloadListener} keys the diets
 * by file id, so the {@code diet} id of a species file is the path of its diet file
 * (engineering backlog M0.B00). A species whose diet id names no file has no diet: it eats
 * nothing.
 */
class DietFilesTest {
    private static final String SPECIES_FOLDER = "/data/projectnublar/species/";
    private static final List<String> SPECIES = List.of("tyrannosaurus_rex", "velociraptor",
            "dilophosaurus", "gallimimus", "triceratops", "brachiosaurus", "parasaurolophus");

    private static SpeciesData species(String species) throws IOException {
        InputStream stream = DietFilesTest.class.getResourceAsStream(
                SPECIES_FOLDER + species + ".json");
        assertNotNull(stream, species + " species file is not on the test class path");
        JsonObject json;
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            json = GsonHelper.parse(reader);
        }
        DataResult<SpeciesData> result = SpeciesData.CODEC.parse(JsonOps.INSTANCE, json);
        assertTrue(result.error().isEmpty(), () -> species + " does not decode: "
                + result.error().orElseThrow().message());
        return result.getOrThrow();
    }

    @Test
    void everySpeciesDietFileExists() throws IOException {
        for (String species : SPECIES) {
            Identifier diet = species(species).diet().diet();
            String path = "/data/" + diet.getNamespace() + "/diet/" + diet.getPath() + ".json";
            URL file = DietFilesTest.class.getResource(path);
            assertNotNull(file, species + " names diet " + diet + ", but " + path
                    + " is not on the test class path");
        }
    }
}
