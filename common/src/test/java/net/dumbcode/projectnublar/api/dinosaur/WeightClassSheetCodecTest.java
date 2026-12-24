package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
import java.util.Map;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.Test;

/**
 * {@link WeightClassSheet#CODEC} (engineering backlog F2.1 "Weight classes"): the shipped file
 * holds the four classes of D758. A sheet with a wrong key, name or value fails as a whole, and its
 * error names the place in the file.
 */
class WeightClassSheetCodecTest {
    private static final String SHIPPED_FILE = "/data/projectnublar/body/weight_classes.json";
    private static final String HEAVY =
            """
            {"classes": {"heavy": {"adult_mass_kg": 2400, "acceleration_ticks": 20,
                                   "wade_share": 0.55, "waterline": 0.5}}}
            """;

    @Test
    void theShippedFileDecodesToFourClasses() throws IOException {
        InputStream stream = WeightClassSheetCodecTest.class.getResourceAsStream(SHIPPED_FILE);
        assertNotNull(stream, SHIPPED_FILE + " is not on the test class path");
        JsonObject json;
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            json = GsonHelper.parse(reader);
        }

        assertEquals(
                Map.of(
                        "light", new WeightClass(150, 6, 0.55, 0.5),
                        "medium", new WeightClass(900, 8, 0.55, 0.5),
                        "heavy", new WeightClass(2_400, 20, 0.55, 0.5),
                        "titanic", new WeightClass(8_000, 30, 0.55, 0.5)),
                parse(json).getOrThrow().classes());
    }

    @Test
    void aSheetSurvivesEncodeAndDecode() {
        WeightClassSheet sheet = parse(heavySheet()).getOrThrow();
        JsonElement encoded =
                WeightClassSheet.CODEC.encodeStart(JsonOps.INSTANCE, sheet).getOrThrow();
        assertEquals(sheet, parse(encoded).getOrThrow());
    }

    @Test
    void anUnknownClassKeyFailsAndNamesItsPath() {
        JsonObject json = heavySheet();
        heavy(json).addProperty("mass", 5);
        assertFailsWith("unknown key classes.heavy.mass", json);
    }

    @Test
    void anUnknownRootKeyFailsAndNamesItsPath() {
        JsonObject json = heavySheet();
        json.add("fabric:load_conditions", JsonParser.parseString("[]"));
        assertFailsWith("unknown key fabric:load_conditions", json);
    }

    @Test
    void aNoteKeyPasses() {
        JsonObject json = heavySheet();
        json.addProperty("_basis", "a note");
        json.getAsJsonObject("classes").addProperty("_basis", "a note");
        heavy(json).addProperty("_basis", "a note");
        assertEquals(
                Map.of("heavy", new WeightClass(2_400, 20, 0.55, 0.5)),
                parse(json).getOrThrow().classes());
    }

    @Test
    void aWadeShareOfOnePointFiveFails() {
        JsonObject json = heavySheet();
        heavy(json).addProperty("wade_share", 1.5);
        assertFailsWith("classes.heavy: wade_share: ", json);
    }

    @Test
    void theEndsOfEachRangePassAndAValueOutsideItFails() {
        assertRange("adult_mass_kg", 0.1, 200_000, 0.09, 200_001);
        assertRange("acceleration_ticks", 1, 200, 0, 201);
        assertRange("wade_share", 0.2, 1.0, 0.19, 1.01);
        assertRange("waterline", 0.2, 0.9, 0.19, 0.91);
    }

    @Test
    void aFractionOfATickFails() {
        JsonObject json = heavySheet();
        heavy(json).addProperty("acceleration_ticks", 6.5);
        assertFailsWith("classes.heavy: acceleration_ticks: Not a whole number: 6.5", json);
    }

    @Test
    void aClassNeedsAllFourKeys() {
        for (String key :
                new String[] {"adult_mass_kg", "acceleration_ticks", "wade_share", "waterline"}) {
            JsonObject json = heavySheet();
            heavy(json).remove(key);
            assertFailsWith(key, json);
        }
    }

    @Test
    void noClassesFails() {
        String message = "classes needs at least one class";
        assertFailsWith(message, JsonParser.parseString("{\"classes\": {}}"));
        assertFailsWith(message, JsonParser.parseString("{\"classes\": {\"_basis\": \"a note\"}}"));
        assertFailsWith("the key classes is missing", new JsonObject());
    }

    @Test
    void aClassNameWithAnUpperCaseLetterFails() {
        assertFailsWith("classes.Heavy: a class name", renamedTo("Heavy"));
    }

    @Test
    void aClassNameHasAtMost32Characters() {
        String longest = "a".repeat(32);
        assertTrue(parse(renamedTo(longest)).getOrThrow().byName(longest).isPresent());
        assertFailsWith("a class name", renamedTo("a".repeat(33)));
    }

    private static void assertRange(
            String key, double lowest, double highest, double below, double above) {
        for (double value : new double[] {lowest, highest}) {
            JsonObject json = heavySheet();
            heavy(json).addProperty(key, value);
            assertTrue(parse(json).isSuccess(), () -> key + " " + value + " must pass");
        }
        for (double value : new double[] {below, above}) {
            JsonObject json = heavySheet();
            heavy(json).addProperty(key, value);
            assertFailsWith("classes.heavy: " + key + ": ", json);
        }
    }

    /** Fails when {@code json} decodes, or when its error does not hold {@code part}. */
    private static void assertFailsWith(String part, JsonElement json) {
        DataResult<WeightClassSheet> result = parse(json);
        assertTrue(result.isError(), () -> json + " must fail");
        String message = result.error().orElseThrow().message();
        assertTrue(message.contains(part), message);
    }

    private static DataResult<WeightClassSheet> parse(JsonElement json) {
        return WeightClassSheet.CODEC.parse(JsonOps.INSTANCE, json);
    }

    private static JsonObject heavySheet() {
        return JsonParser.parseString(HEAVY).getAsJsonObject();
    }

    private static JsonObject heavy(JsonObject sheet) {
        return sheet.getAsJsonObject("classes").getAsJsonObject("heavy");
    }

    private static JsonObject renamedTo(String name) {
        JsonObject json = heavySheet();
        JsonObject classes = json.getAsJsonObject("classes");
        classes.add(name, classes.remove("heavy"));
        return json;
    }
}
