package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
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
import net.dumbcode.projectnublar.api.animation.Act;
import net.dumbcode.projectnublar.api.animation.IdleHabits;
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
 * and no data folder holds it. And the smallest file, {@code minimal.json} of the test resources.
 */
class SpeciesSampleTest {
    private static final Path SAMPLE =
            Path.of("docs", "samples", "species", "example_species.json");
    private static final Identifier ID = Constants.modLoc("example_species");
    private static final String MINIMAL = "/species_examples/minimal.json";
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

    /** The list is written out here, so a record that the key walk does not know fails too. */
    @Test
    void theFullExampleHoldsEveryKeyOfTheIdleBlock() throws IOException {
        Set<String> inSample = new TreeSet<>();
        addPaths("", sample(), inSample);
        for (String key :
                List.of(
                        "calm_ticks",
                        "acts",
                        "strolls.name",
                        "strolls.walk_ticks",
                        "strolls.walk_blocks",
                        "strolls.stand_ticks",
                        "strolls.weight",
                        "looks.chance",
                        "looks.range_blocks",
                        "looks.again_after_ticks",
                        "looks.check_every_ticks",
                        "looks.own_group_every_ticks",
                        "relaxed_after_ticks",
                        "used_to_ticks",
                        "shallows")) {
            assertTrue(inSample.contains("behaviour.idle." + key), key);
            assertTrue(SpeciesValidation.knownKeyPaths().contains("behaviour.idle." + key), key);
        }
        for (Act act : Act.values()) {
            if (!act.key().isEmpty()) {
                String path = "behaviour.idle.act_chances." + act.key();
                assertTrue(inSample.contains(path), path);
            }
        }
    }

    @Test
    void aBadStrollStopsTheFileAndNamesTheSpeciesTheKindAndTheKey() throws IOException {
        for (String key : List.of("walk_blocks", "stand_ticks")) {
            JsonObject file = sample();
            JsonObject stroll =
                    file.getAsJsonObject("behaviour")
                            .getAsJsonObject("idle")
                            .getAsJsonArray("strolls")
                            .get(1)
                            .getAsJsonObject();
            stroll.add(key, JsonParser.parseString("[40, 30]"));
            List<String> lines = new ArrayList<>();

            assertEquals(Map.of(), load(file, lines));
            assertEquals(1, lines.size(), lines.toString());
            for (String name : List.of("example_species", stroll.get("name").getAsString(), key)) {
                assertTrue(lines.getFirst().contains(name), lines.getFirst());
            }
        }
    }

    /**
     * {@code minimal.json} has the required keys alone: without any one of them it does not load,
     * and what it leaves out has the value of the fallback record, which names no optional key.
     */
    @Test
    void theMinimalFileLoadsWithEveryDefault() throws IOException {
        JsonObject file = minimal();
        assertEquals(List.of(), SpeciesValidation.unknownKeys(file));
        SpeciesData data = SpeciesData.CODEC.parse(JsonOps.INSTANCE, file).getOrThrow();
        assertEquals(List.of(), SpeciesValidation.ruleBreaks(data));
        assertEquals(IdleHabits.DEFAULT, data.behaviour().idle());
        assertEquals(SpeciesData.FALLBACK, data);

        for (String block : file.keySet()) {
            JsonObject without = minimal();
            without.remove(block);
            assertTrue(SpeciesData.CODEC.parse(JsonOps.INSTANCE, without).isError(), block);
            if (file.get(block).isJsonObject()) {
                for (String key : file.getAsJsonObject(block).keySet()) {
                    JsonObject shorter = minimal();
                    shorter.getAsJsonObject(block).remove(key);
                    assertTrue(
                            SpeciesData.CODEC.parse(JsonOps.INSTANCE, shorter).isError(),
                            block + "." + key);
                }
            }
        }
    }

    private static JsonObject minimal() throws IOException {
        try (InputStream stream = SpeciesSampleTest.class.getResourceAsStream(MINIMAL)) {
            assertNotNull(stream, MINIMAL);
            Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8);
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    /** Loads {@code file} as {@link #ID}, with the lines of its problems into {@code lines}. */
    private static Map<EntityType<?>, SpeciesData> load(JsonObject file, List<String> lines) {
        return SpeciesReloadListener.decodeAll(
                Map.of(ID, file),
                _ -> Optional.empty(),
                _ -> Optional.of(EntityTypes.COW),
                ColourGates.DEFAULTS,
                lines::add,
                lines::add,
                new SpeciesReloadListener.BodySheets(
                        WeightClassReloadListener.builtIn(),
                        WeightClassReloadListener.builtIn(),
                        lines::add,
                        lines::add),
                new ReferenceReport.SpeciesCheck(Set.of(Constants.modLoc("velociraptor"))));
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
