package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.config.ColourConfig;
import net.dumbcode.projectnublar.config.ColourGates;
import net.dumbcode.projectnublar.config.InMemoryConfig;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * {@link ColourConfigCheck}: shade values of the server config that a species file of the mod
 * cannot meet are the defaults for the whole game, also when the config loads after the species,
 * and only for the world that has them. The one built-in file here has two layers about 7 apart, so
 * it meets a {@code min_difference} of {@link #POSSIBLE} and not one of {@link #IMPOSSIBLE}.
 *
 * <p>Also the species files of a world start: {@link SpeciesReloadListener} judges them with the
 * defaults, and again when the server config loads with other shade values.
 */
class ColourConfigCheckTest {
    private static final double POSSIBLE = 5;
    private static final double IMPOSSIBLE = 10;

    /** A least difference below the default, 3.5: the layers of {@link #CLOSE_BELLY} meet it. */
    private static final double LOOSE = 2;

    /** The lightness of a belly that is about 7 from the base, and of one that is about 3. */
    private static final int FAR_BELLY = 37;

    private static final int CLOSE_BELLY = 33;

    private static final Identifier COW_FILE = Constants.modLoc("cow");

    /** The species of a load: one has a built-in file, the other is of a data pack. */
    private static final List<Identifier> SPECIES =
            List.of(COW_FILE, Constants.modLoc("of_a_data_pack"));

    private final Map<EntityType<?>, SpeciesData> oldRecords = SpeciesRegistry.records();
    private final ColourConfig colours = NublarConfig.colours();
    private final List<String> warnings = new ArrayList<>();
    private final ColourConfigCheck check =
            new ColourConfigCheck(colours, this::builtInFile, warnings::add);

    /** How many times the check has read the built-in cow file. */
    private int tests;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @AfterEach
    void putTheConfigBack() {
        unloadServerFile();
        colours.useShades(ColourConfig.Shades.DEFAULTS);
        SpeciesRegistry.replace(oldRecords);
    }

    @Test
    void impossibleValuesFallBackAtASpeciesLoadAndGoodOnesEndIt() {
        loadServerFile(IMPOSSIBLE);
        check.test(SPECIES);

        assertFallenBack();
        assertEquals(fileValues(IMPOSSIBLE), colours.configured(), "the file's own values stay");
        assertEquals(1, warnings.size(), warnings.toString());
        for (String part :
                List.of(
                        COW_FILE.toString(),
                        "colors.min_difference",
                        "colors.family_hue_span",
                        "colors.lightness_step")) {
            assertTrue(warnings.getFirst().contains(part), warnings.getFirst());
        }

        loadServerFile(POSSIBLE);
        check.test(SPECIES);

        assertEquals(fileValues(POSSIBLE), colours.gates());
        assertEquals(1, warnings.size(), "good values log nothing: " + warnings);
    }

    /** A world start: the data packs load first, the server file after them. */
    @Test
    void impossibleValuesThatLoadAfterTheSpeciesFallBackToo() {
        check.test(SPECIES);
        assertEquals(ColourGates.DEFAULTS, colours.gates());

        loadServerFile(IMPOSSIBLE);
        check.testChangedValues(SPECIES);

        assertFallenBack();
        assertEquals(1, warnings.size(), warnings.toString());
    }

    /** A species load and a gene load each tell the listener after the load has made its test. */
    @Test
    void theSameValuesAreTestedOneTime() {
        loadServerFile(IMPOSSIBLE);
        check.test(SPECIES);
        assertEquals(1, tests);

        check.testChangedValues(SPECIES);
        check.testChangedValues(SPECIES);

        assertEquals(1, tests);
        assertEquals(1, warnings.size(), warnings.toString());
        assertFallenBack();
    }

    @Test
    void withNoSpeciesLoadedNothingIsTested() {
        loadServerFile(IMPOSSIBLE);

        check.testChangedValues(List.of());

        assertEquals(0, tests);
        assertEquals(fileValues(IMPOSSIBLE), colours.gates());
        assertEquals(List.of(), warnings);

        check.testChangedValues(SPECIES);
        assertFallenBack();
    }

    @Test
    void theNextWorldGetsTheAnswerForItsOwnValues() {
        startWorld(IMPOSSIBLE);
        assertFallenBack();

        unloadServerFile();
        startWorld(POSSIBLE);
        assertEquals(fileValues(POSSIBLE), colours.gates());

        unloadServerFile();
        startWorld(IMPOSSIBLE);
        assertFallenBack();
    }

    /** Between the load of its file and the test, a new world has the defaults. */
    @Test
    void theNextWorldNeverSeesTheShadeValuesOfTheLastOne() {
        startWorld(POSSIBLE);
        assertEquals(fileValues(POSSIBLE), colours.gates());
        unloadServerFile();

        check.test(SPECIES);
        loadServerFile(IMPOSSIBLE);

        assertFallenBack();
    }

    /** A hatch between a change of the file and the test reads the values of before. */
    @Test
    void aChangedFileShowsItsShadeValuesOnlyAfterTheTest() {
        startWorld(POSSIBLE);

        loadServerFile(IMPOSSIBLE);
        assertEquals(fileValues(POSSIBLE), colours.gates());

        check.testChangedValues(SPECIES);
        assertFallenBack();
    }

    @Test
    void aPackFileIsJudgedAgainWhenTheServerConfigLoads() {
        SpeciesReloadListener.load(Map.of(COW_FILE, cowFile(FAR_BELLY)));
        assertEquals(Set.of(EntityTypes.COW), SpeciesRegistry.records().keySet());
        int generation = SpeciesRegistry.generation();

        loadServerFile(IMPOSSIBLE);
        ColourConfigCheck.rulesChanged();

        assertEquals(Map.of(), SpeciesRegistry.records(), "too close for the config");
        assertEquals(generation + 1, SpeciesRegistry.generation());

        ColourConfigCheck.rulesChanged();
        loadServerFile(POSSIBLE);
        ColourConfigCheck.rulesChanged();
        assertEquals(generation + 1, SpeciesRegistry.generation(), "the files are gone");
    }

    @Test
    void aPackFileThatTheFirstLoadRefusedLoadsWithLooserValues() {
        SpeciesReloadListener.load(Map.of(COW_FILE, cowFile(CLOSE_BELLY)));
        assertEquals(Map.of(), SpeciesRegistry.records());

        loadServerFile(LOOSE);
        ColourConfigCheck.rulesChanged();

        assertEquals(Set.of(EntityTypes.COW), SpeciesRegistry.records().keySet());
    }

    @Test
    void aServerConfigWithTheSameShadeValuesLoadsNoFileAgain() {
        SpeciesReloadListener.load(Map.of(COW_FILE, cowFile(FAR_BELLY)));
        int generation = SpeciesRegistry.generation();

        CommentedConfig file = CommentedConfig.inMemory();
        NublarConfig.SERVER_SPEC.correct(file);
        file.set("colors.family_chance", 0.25);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(file));
        ColourConfigCheck.rulesChanged();

        assertEquals(generation, SpeciesRegistry.generation());
    }

    /** A reload runs with the config, so it judges its files one time and keeps none. */
    @Test
    void aReloadKeepsNoFiles() {
        loadServerFile(POSSIBLE);
        SpeciesReloadListener.load(Map.of(COW_FILE, cowFile(FAR_BELLY)));
        int generation = SpeciesRegistry.generation();

        loadServerFile(IMPOSSIBLE);
        ColourConfigCheck.rulesChanged();

        assertEquals(generation, SpeciesRegistry.generation());
        assertEquals(Set.of(EntityTypes.COW), SpeciesRegistry.records().keySet());
    }

    private void startWorld(double minDifference) {
        check.test(SPECIES);
        loadServerFile(minDifference);
        check.testChangedValues(SPECIES);
    }

    /** The three shade values are the defaults, and the other three are the owner's. */
    private void assertFallenBack() {
        assertEquals(new ColourGates(0.25, 30, 4, 3.5, 8, 0.75), colours.gates());
    }

    /** The values of {@link #loadServerFile}: all differ from the defaults. */
    private static ColourGates fileValues(double minDifference) {
        return new ColourGates(0.25, 45, 6, minDifference, 8, 0.75);
    }

    private static void loadServerFile(double minDifference) {
        CommentedConfig file = CommentedConfig.inMemory();
        NublarConfig.SERVER_SPEC.correct(file);
        file.set("colors.family_chance", 0.25);
        file.set("colors.family_hue_span", 45);
        file.set("colors.lightness_step", 6);
        file.set("colors.min_difference", minDifference);
        file.set("colors.max_draws", 8);
        file.set("colors.donor_tint_strength", 0.75);
        NublarConfig.SERVER_SPEC.acceptConfig(new InMemoryConfig(file));
    }

    private static void unloadServerFile() {
        NublarConfig.SERVER_SPEC.acceptConfig(null);
    }

    private Optional<JsonElement> builtInFile(Identifier fileId) {
        if (!fileId.equals(COW_FILE)) {
            return Optional.empty();
        }
        tests++;
        return Optional.of(cowFile(FAR_BELLY));
    }

    /** A file of the cow with two layers: a base of lightness 30, and a belly. */
    private static JsonObject cowFile(int bellyLightness) {
        JsonObject json =
                SpeciesData.CODEC
                        .encodeStart(JsonOps.INSTANCE, SpeciesData.FALLBACK)
                        .getOrThrow()
                        .getAsJsonObject();
        json.addProperty("entity_type", "minecraft:cow");
        json.add(
                "look",
                JsonParser.parseString(
                        """
                        {"palettes": [
                          {"layer": "base", "median": {"saturation": 20, "lightness": 40},
                           "palettes": [{"hue": 30, "saturation": 20, "lightness": 30}]},
                          {"layer": "belly", "median": {"saturation": 20, "lightness": 40},
                           "palettes": [{"hue": 30, "saturation": 20, "lightness": %d}]}]}\
                        """
                                .formatted(bellyLightness)));
        return json;
    }
}
