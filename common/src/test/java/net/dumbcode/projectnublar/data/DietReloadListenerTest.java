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
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.DinoDietData;
import net.dumbcode.projectnublar.api.dinosaur.PlantFood;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.InclusiveRange;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.level.block.Block;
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
        DinoDietData diet = shippedDiet("velociraptor");
        assertEquals(VELOCIRAPTOR.toString(), diet.dietType());
        assertEquals(5.0D, diet.foodMap().get("item.minecraft.beef"), 1e-9);
    }

    /** The numbers of the plan, F1.15 task D12. */
    @Test
    void eachPlantEaterEatsItsPlantsAndNoMeatEaterEatsAny() throws IOException {
        InclusiveRange<Double> low = new InclusiveRange<>(0.0, 1.5);
        InclusiveRange<Double> high = new InclusiveRange<>(2.0, 11.0);
        InclusiveRange<Double> browse = new InclusiveRange<>(3.0, 5.5);
        Map<String, List<PlantFood>> expected =
                Map.of(
                        "triceratops",
                        List.of(new PlantFood(plants("triceratops"), 4, low, 0)),
                        "gallimimus",
                        List.of(new PlantFood(plants("gallimimus"), 3, low, 0)),
                        "brachiosaurus",
                        List.of(
                                new PlantFood(plants("brachiosaurus"), 6, high, 0),
                                new PlantFood(plants("triceratops"), 3, low, 5)),
                        "parasaurolophus",
                        List.of(
                                new PlantFood(plants("parasaurolophus"), 3.5F, low, 0),
                                new PlantFood(plants("brachiosaurus"), 3.5F, browse, 0)),
                        "velociraptor",
                        List.of(),
                        "dilophosaurus",
                        List.of(),
                        "tyrannosaurus_rex",
                        List.of());
        for (Map.Entry<String, List<PlantFood>> species : expected.entrySet()) {
            assertEquals(
                    species.getValue(),
                    shippedDiet(species.getKey()).foodBlocks(),
                    species.getKey());
        }
    }

    private static TagKey<Block> plants(String species) {
        return TagKey.create(Registries.BLOCK, Constants.modLoc("diet/" + species));
    }

    private static DinoDietData shippedDiet(String species) throws IOException {
        InputStream stream = DietReloadListenerTest.class.getResourceAsStream(
                "/data/projectnublar/diet/" + species + ".json");
        assertNotNull(stream, "the diet file of " + species + " is not on the test class path");
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return DietReloadListener.parseDietData(
                    Constants.modLoc(species), GsonHelper.parse(reader));
        }
    }

    @Test
    void aPlantWithNoPointsIsAnError() {
        JsonObject json = JsonParser.parseString(
                "{\"valid_food_items\": {}, \"food_blocks\": ["
                        + "{\"tag\": \"minecraft:leaves\", \"reach_blocks\": [0, 1]}]}")
                .getAsJsonObject();
        JsonSyntaxException error = assertThrows(JsonSyntaxException.class,
                () -> DietReloadListener.parseDietData(VELOCIRAPTOR, json));
        assertTrue(error.getMessage().contains("points"),
                "the error names the missing key: " + error.getMessage());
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
