package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.ActivityWindow;
import net.dumbcode.projectnublar.api.dinosaur.SleepWindow;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesValidation;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.Test;

/**
 * The six shipped species files, {@code data/projectnublar/species/<species>.json} (engineering
 * backlog M0.B00 "Filling the files"): each decodes with no unknown key and no rule break, holds
 * the working stats, names the source of every block, and keeps the sleep windows of the backlog
 * F2.0 table. The sleep cases are those of {@code SleepWindowsTest}, read through
 * {@link SpeciesData}.
 */
class ShippedSpeciesFilesTest {
    private static final String FOLDER = "/data/projectnublar/species/";
    private static final String BASIS_KEY = "_basis";
    private static final double DELTA = 1e-9;
    private static final List<String> CARNIVORES =
            List.of("tyrannosaurus_rex", "velociraptor", "dilophosaurus");
    private static final List<String> HERBIVORES =
            List.of("gallimimus", "triceratops", "brachiosaurus");
    private static final List<String> SPECIES = List.of("tyrannosaurus_rex", "velociraptor",
            "dilophosaurus", "gallimimus", "triceratops", "brachiosaurus");

    /** The M0.B00 table rows that this test pins: section 11.16 and the T. rex card (L3). */
    private static final List<WorkingStats> WORKING_STATS = List.of(
            new WorkingStats("tyrannosaurus_rex", 155, 203, 2),
            new WorkingStats("velociraptor", 35, 149, 6),
            new WorkingStats("dilophosaurus", 40, 135, 3),
            new WorkingStats("gallimimus", 40, 203, 20),
            new WorkingStats("triceratops", 140, 162, 6),
            new WorkingStats("brachiosaurus", 300, 244, 5));

    /** Backlog M0.B00 table: the windows of a herbivore that the nocturnal gene shifts. */
    private static final Map<String, List<SleepWindow>> SHIFTED_WINDOWS = Map.of(
            "gallimimus", List.of(new SleepWindow(17000, 21000), new SleepWindow(3500, 5000)),
            "triceratops", List.of(new SleepWindow(18000, 22000), new SleepWindow(5000, 7000)),
            "brachiosaurus", List.of(new SleepWindow(19000, 22000), new SleepWindow(9000, 10000)));

    private static JsonObject file(String species) throws IOException {
        InputStream stream = ShippedSpeciesFilesTest.class.getResourceAsStream(
                FOLDER + species + ".json");
        assertNotNull(stream, species + " species file is not on the test class path");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return GsonHelper.parse(reader);
        }
    }

    /** Decodes {@code json}; a result with an error fails even when it has a partial value. */
    private static SpeciesData decode(String species, JsonObject json) {
        DataResult<SpeciesData> result = SpeciesData.CODEC.parse(JsonOps.INSTANCE, json);
        assertTrue(result.error().isEmpty(), () -> species + " does not decode: "
                + result.error().orElseThrow().message());
        return result.getOrThrow();
    }

    private static SpeciesData species(String species) throws IOException {
        return decode(species, file(species));
    }

    /** Asleep from {@code start} to the tick before {@code end}; awake just before and at end. */
    private static void assertSleeps(String species, SpeciesData data, int start, int end) {
        String who = species + " ";
        assertFalse(data.inSleepWindow(start - 1), who + "awake at " + (start - 1));
        assertTrue(data.inSleepWindow(start), who + "asleep at " + start);
        assertTrue(data.inSleepWindow(end - 1), who + "asleep at " + (end - 1));
        assertFalse(data.inSleepWindow(end), who + "awake at " + end);
    }

    @Test
    void everyShippedFileParsesWithNoUnknownKeyAndNoRuleBreak() throws IOException {
        for (String species : SPECIES) {
            JsonObject json = file(species);
            assertEquals(List.of(), SpeciesValidation.unknownKeys(json), species);
            SpeciesData data = decode(species, json);
            assertEquals(List.of(), SpeciesValidation.ruleBreaks(data), species);
            assertEquals(Constants.modLoc(species), data.entityType(),
                    species + ": the file name is the registered entity path");
        }
    }

    @Test
    void statsMatchTheWorkingValues() throws IOException {
        for (WorkingStats expected : WORKING_STATS) {
            SpeciesData data = species(expected.species());
            assertEquals(expected.maxHealth(), data.stats().maxHealth(), DELTA,
                    expected.species() + " max_health");
            assertEquals(expected.energy(), data.stats().energy(), DELTA,
                    expected.species() + " energy");
            assertEquals(expected.groupSizeMax(), data.group().groupSizeMax(),
                    expected.species() + " group_size_max");
        }
    }

    @Test
    void everyBlockNamesItsBasis() throws IOException {
        for (String species : SPECIES) {
            JsonObject json = file(species);
            int blocks = 0;
            for (String block : SpeciesData.BLOCK_CODECS.keySet()) {
                if (!json.has(block)) {
                    continue;
                }
                blocks++;
                JsonElement basis = json.getAsJsonObject(block).get(BASIS_KEY);
                String where = species + " " + block + "." + BASIS_KEY;
                assertNotNull(basis, where + " is missing");
                assertTrue(basis.isJsonPrimitive() && basis.getAsJsonPrimitive().isString(),
                        where + " is not a string");
                assertFalse(basis.getAsString().isBlank(), where + " is empty");
            }
            assertTrue(blocks > 0, species + " has no block");
        }
    }

    @Test
    void theSleepWindowsMatchTheBacklogTable() throws IOException {
        SpeciesData rex = species("tyrannosaurus_rex");
        assertSleeps("tyrannosaurus_rex", rex, 16000, 21000);
        assertSleeps("tyrannosaurus_rex", rex, 7000, 9000);
        SpeciesData raptor = species("velociraptor");
        assertSleeps("velociraptor", raptor, 20000, 23000);
        assertSleeps("velociraptor", raptor, 6000, 8500);
        SpeciesData dilophosaurus = species("dilophosaurus");
        assertSleeps("dilophosaurus", dilophosaurus, 2000, 5000);
        assertSleeps("dilophosaurus", dilophosaurus, 8000, 10000);
        for (String carnivore : CARNIVORES) {
            SpeciesData.Behaviour behaviour = species(carnivore).behaviour();
            assertEquals(ActivityWindow.CATHEMERAL, behaviour.activityWindow(), carnivore);
            assertEquals(2, behaviour.sleepWindows().size(),
                    carnivore + ": two windows, no others");
            assertEquals(List.of(), behaviour.shiftedSleepWindows(), carnivore);
        }
        for (String herbivore : HERBIVORES) {
            SpeciesData data = species(herbivore);
            assertEquals(ActivityWindow.DIURNAL, data.behaviour().activityWindow(), herbivore);
            // The window ends at 24,000, which is 0 of the next day: awake at dawn.
            assertSleeps(herbivore, data, 16000, 24000);
            assertFalse(data.inSleepWindow(12500L), herbivore + " is still awake after sunset");
            assertEquals(SHIFTED_WINDOWS.get(herbivore), data.behaviour().shiftedSleepWindows(),
                    herbivore + " shifted_sleep_windows");
        }
        // 26.2 "/time set day" moves the clock to 1,000: every species is awake.
        for (String species : SPECIES) {
            assertFalse(species(species).inSleepWindow(1000L), species + " awake at 1,000");
        }
        // At 17,000 the T. rex sleeps; the Velociraptor's night sleep starts only at 20,000.
        assertTrue(rex.inSleepWindow(17000L));
        assertFalse(raptor.inSleepWindow(17000L));
        assertTrue(rex.inSleepWindow(10L * SleepWindow.DAY_TICKS + 17000L), "on any day");
    }

    @Test
    void aSleepWindowThatEndsBeforeItStartsFailsTheDecode() throws IOException {
        JsonObject backwards = file("tyrannosaurus_rex");
        JsonArray windows = JsonParser.parseString("[{\"start\": 21000, \"end\": 16000}]")
                .getAsJsonArray();
        backwards.getAsJsonObject("behaviour").add("sleep_windows", windows);
        assertTrue(SpeciesData.CODEC.parse(JsonOps.INSTANCE, backwards).error().isPresent(),
                "a window that ends before it starts");
    }

    /** One species' pinned values of the M0.B00 table. */
    private record WorkingStats(String species, double maxHealth, double energy,
                                int groupSizeMax) {
    }
}
