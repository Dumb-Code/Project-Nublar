package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.InactiveProfiler;
import org.junit.jupiter.api.Test;

/**
 * How {@link DietReloadListener} reads one diet file: the diet takes the file id, and a file
 * without {@code valid_food_items} is an error, so the listener skips it with its log line
 * instead of loading a diet that throws later.
 */
class DietReloadListenerTest {
    private static final Identifier VELOCIRAPTOR = Constants.modLoc("velociraptor");

    @Test
    void twoPacksHoldTheSameFileAndTheLineNamesThePackThatWins() {
        checkBrokenFile("{}");
    }

    @Test
    void aFileThatIsNotJsonIsNamedWithItsPack() {
        checkBrokenFile("{");
    }

    private static void checkBrokenFile(String broken) {
        TestBootstrap.ensure();
        try {
            WeightClassReloadTest.assertPackError(
                    "diet", VELOCIRAPTOR, "{\"valid_food_items\":{}}", broken,
                    (files, packs) -> new DietReloadListener()
                            .apply(files, packs, InactiveProfiler.INSTANCE));
        } finally {
            ReferenceReport.clearDietFaults();
        }
    }

    @Test
    void aShippedDietFileReadsItsFoodsUnderItsFileId() throws IOException {
        InputStream stream = DietReloadListenerTest.class.getResourceAsStream(
                "/data/projectnublar/diet/velociraptor.json");
        assertNotNull(stream, "the Velociraptor diet file is not on the test class path");
        JsonObject json;
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            json = GsonHelper.parse(reader);
        }
        DinoDietData diet = DietReloadListener.parseDietData(VELOCIRAPTOR, json);
        assertEquals(VELOCIRAPTOR.toString(), diet.dietType());
        assertEquals(5.0D, diet.foodMap().get("item.minecraft.beef"), 1e-9);
    }

    /**
     * A food with no number (JSON null) or a number that is not finite ({@code 1e400} reads as
     * Infinity) is an error: {@code DinoNeedsUtils.feed} unboxes the value.
     */
    @Test
    void aFoodWithoutAFiniteValueIsAnError() {
        for (String value : new String[] {"null", "1e400"}) {
            JsonObject json = JsonParser.parseString(
                    "{\"valid_food_items\": {\"item.minecraft.beef\": " + value + "}}")
                    .getAsJsonObject();
            JsonSyntaxException error = assertThrows(JsonSyntaxException.class,
                    () -> DietReloadListener.parseDietData(VELOCIRAPTOR, json), value);
            assertTrue(error.getMessage().contains("item.minecraft.beef"),
                    "the error names the food: " + error.getMessage());
        }
    }

    @Test
    void aDietFileWithoutFoodsIsAnError() {
        JsonObject noFoods = JsonParser.parseString("{}").getAsJsonObject();
        JsonSyntaxException error = assertThrows(JsonSyntaxException.class,
                () -> DietReloadListener.parseDietData(VELOCIRAPTOR, noFoods));
        assertTrue(error.getMessage().contains("valid_food_items"),
                "the error names the missing key: " + error.getMessage());
    }
}
