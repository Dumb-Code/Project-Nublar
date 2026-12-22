package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesValidation;
import net.dumbcode.projectnublar.config.ColourGates;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The documented species sample, {@code docs/samples/species/example_species.json} (F2.1A): it
 * loads as a data pack file does, it has every key that a species file can have, each with a note,
 * and no data folder holds it.
 */
class SpeciesSampleTest {
    private static final Path SAMPLE =
            Path.of("docs", "samples", "species", "example_species.json");
    private static final Identifier ID = Constants.modLoc("example_species");
    private static final String NOTE_PREFIX = "_";

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** The cow type stands for the entity type of the sample, which no mod registers. */
    @Test
    void theSampleDecodesWithNoProblems() throws IOException {
        List<String> lines = new ArrayList<>();
        var references = new ReferenceReport.SpeciesCheck(Set.of(Constants.modLoc("velociraptor")));

        Map<EntityType<?>, SpeciesData> loaded =
                SpeciesReloadListener.decodeAll(
                        Map.of(ID, sample()),
                        _ -> Optional.empty(),
                        id -> id.equals(ID) ? Optional.of(EntityTypes.COW) : Optional.empty(),
                        ColourGates.DEFAULTS,
                        lines::add,
                        lines::add,
                        new SpeciesReloadListener.BodySheets(
                                WeightClassReloadListener.builtIn(),
                                WeightClassReloadListener.builtIn(),
                                lines::add,
                                lines::add),
                        references);

        assertEquals(List.of(), lines);
        assertEquals(Set.of(EntityTypes.COW), loaded.keySet());
        assertEquals(
                List.of(),
                ReferenceReport.lines(
                        references.faults(), Map.of(Constants.modLoc("velociraptor"), List.of())));
    }

    @Test
    void everyKnownKeyIsInTheSample() throws IOException {
        Set<String> inSample = new TreeSet<>();
        addPaths("", sample(), inSample);
        Set<String> missing = new TreeSet<>();
        for (String path : SpeciesValidation.knownKeyPaths()) {
            int key = path.lastIndexOf('.') + 1;
            String note = path.substring(0, key) + NOTE_PREFIX + path.substring(key);
            if (!inSample.contains(path)) {
                missing.add(path);
            }
            if (!inSample.contains(note)) {
                missing.add(note);
            }
        }
        assertEquals(Set.of(), missing);
    }

    @Test
    void theSampleIsInNoDataFolder() throws IOException {
        Path sample = RepositoryFiles.resolve(SAMPLE);
        assertTrue(Files.isRegularFile(sample), "no sample at " + sample);
        for (Path folder : SAMPLE) {
            assertFalse(folder.toString().equals("data"), SAMPLE.toString());
        }
        assertEquals(Optional.empty(), SpeciesReloadListener.builtInFile(ID));
    }

    private static JsonObject sample() throws IOException {
        String text = Files.readString(RepositoryFiles.resolve(SAMPLE), StandardCharsets.UTF_8);
        return JsonParser.parseString(text).getAsJsonObject();
    }

    /** Adds the path of each key at any depth; a key inside a list entry has no list index. */
    private static void addPaths(String prefix, JsonElement element, Set<String> paths) {
        if (element.isJsonObject()) {
            for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject().entrySet()) {
                paths.add(prefix + entry.getKey());
                addPaths(prefix + entry.getKey() + ".", entry.getValue(), paths);
            }
        } else if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(entry -> addPaths(prefix, entry, paths));
        }
    }
}
