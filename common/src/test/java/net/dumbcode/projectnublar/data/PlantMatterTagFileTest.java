package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.Test;

/**
 * The generated item tag {@code data/projectnublar/tags/item/plant_matter.json}: datagen writes
 * its values in a stable order, so two datagen runs with no change give no diff.
 */
class PlantMatterTagFileTest {
    private static final String FILE = "/data/projectnublar/tags/item/plant_matter.json";
    private static final String LEAVES_TAG = "#minecraft:leaves";

    @Test
    void theValuesAreInAStableOrder() throws IOException {
        List<String> values = values();
        assertFalse(values.isEmpty(), FILE + " has no value");
        assertEquals(LEAVES_TAG, values.get(0), "the first value of " + FILE);

        List<String> items = values.subList(1, values.size());
        List<String> sortedItems = new ArrayList<>(items);
        sortedItems.sort(Comparator.naturalOrder());
        assertEquals(sortedItems, items, "the values after " + LEAVES_TAG + " are not sorted");

        Set<String> seen = new HashSet<>();
        List<String> repeated = new ArrayList<>();
        for (String value : values) {
            if (!seen.add(value)) {
                repeated.add(value);
            }
        }
        assertEquals(List.of(), repeated, "values that are in " + FILE + " twice");
    }

    private static List<String> values() throws IOException {
        InputStream stream = PlantMatterTagFileTest.class.getResourceAsStream(FILE);
        assertNotNull(stream, FILE + " is not on the test class path");
        JsonObject json;
        try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            json = GsonHelper.parse(reader);
        }
        JsonArray array = GsonHelper.getAsJsonArray(json, "values");
        List<String> values = new ArrayList<>(array.size());
        for (JsonElement element : array) {
            values.add(element.getAsString());
        }
        return values;
    }
}
