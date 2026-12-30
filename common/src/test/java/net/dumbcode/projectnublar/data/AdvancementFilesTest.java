package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** The generated advancements "Raised to adult", one for each species. */
final class AdvancementFilesTest {
    private static final Path RESOURCES =
            RepositoryFiles.resolve(Path.of("common/src/generated/resources"));
    private static final Path SPECIES_FOLDER =
            RESOURCES.resolve("data/projectnublar/advancement/species");
    private static final Path ASSETS = RESOURCES.resolve("assets/projectnublar");
    private static final Set<String> SPECIES =
            Set.of(
                    "brachiosaurus",
                    "dilophosaurus",
                    "gallimimus",
                    "parasaurolophus",
                    "triceratops",
                    "tyrannosaurus_rex",
                    "velociraptor");

    @Test
    void eachOfTheSixSpeciesHasItsFile() throws IOException {
        Set<String> expected =
                SPECIES.stream()
                        .map(species -> species + "/raised_to_adult.json")
                        .collect(Collectors.toCollection(TreeSet::new));
        assertEquals(expected, files());
        for (String species : SPECIES) {
            JsonObject advancement = advancement(species);
            assertEquals(
                    "minecraft:husbandry/root", advancement.get("parent").getAsString(), species);

            JsonObject criteria = advancement.getAsJsonObject("criteria");
            assertEquals(Set.of("raised"), criteria.keySet(), species);
            assertEquals(
                    "minecraft:impossible",
                    criteria.getAsJsonObject("raised").get("trigger").getAsString(),
                    species);

            String item = "stone_" + species + "_fossil";
            JsonObject icon = advancement.getAsJsonObject("display").getAsJsonObject("icon");
            assertEquals("projectnublar:" + item, icon.get("id").getAsString(), species);
            assertTrue(
                    Files.isRegularFile(ASSETS.resolve("items/" + item + ".json")),
                    "no item " + item);
        }
    }

    /** The toast and the chat line are vanilla's default, which the file leaves out. */
    @Test
    void eachFilePutsTheSpeciesNameIntoTheTwoTexts() throws IOException {
        JsonObject language = read(ASSETS.resolve("lang/en_us.json"));
        for (String species : SPECIES) {
            JsonObject display = advancement(species).getAsJsonObject("display");
            assertEquals(Set.of("description", "icon", "title"), display.keySet(), species);
            for (String text : List.of("title", "description")) {
                String key = "advancements.projectnublar.raised_to_adult." + text;
                String name = "entity.projectnublar." + species;
                JsonObject component = display.getAsJsonObject(text);
                assertEquals(key, component.get("translate").getAsString(), species);
                assertEquals(
                        name,
                        component
                                .getAsJsonArray("with")
                                .get(0)
                                .getAsJsonObject()
                                .get("translate")
                                .getAsString(),
                        species);
                assertTrue(language.get(key).getAsString().contains("%s"), key);
                assertTrue(language.has(name), name);
            }
        }
    }

    private static Set<String> files() throws IOException {
        try (Stream<Path> files = Files.walk(SPECIES_FOLDER)) {
            return files.filter(Files::isRegularFile)
                    .map(file -> SPECIES_FOLDER.relativize(file).toString().replace('\\', '/'))
                    .collect(Collectors.toCollection(TreeSet::new));
        }
    }

    private static JsonObject advancement(String species) throws IOException {
        return read(SPECIES_FOLDER.resolve(species).resolve("raised_to_adult.json"));
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
