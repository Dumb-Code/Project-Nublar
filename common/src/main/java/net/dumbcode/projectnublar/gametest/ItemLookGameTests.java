package net.dumbcode.projectnublar.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import org.jetbrains.annotations.Nullable;

/** Each item of the mod has the files that it needs to draw: definition, models and textures. */
public final class ItemLookGameTests {
    private static final String OWN_ID = Constants.MODID + ":";
    private static final String ASSETS = "/assets/" + Constants.MODID + "/";

    /** The keys of an item definition that name a model file. */
    private static final Set<String> MODEL_KEYS = Set.of("model", "base");

    /** The items that have no art yet. An item that gets its files must leave this list. */
    private static final Set<String> WITHOUT_ART =
            Set.of(
                    "dev_bulb",
                    "dev_filter",
                    "dev_ssd",
                    "electric_fence",
                    "gold_plant_tank_upgrade",
                    "iron_plant_tank_ugprade",
                    "leveling_sensor");

    private ItemLookGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks every registered item: a missing file draws the magenta and black texture. */
    public static void everyItemHasItsModelAndTexture(GameTestHelper helper) {
        var withoutDefinition = new TreeSet<String>();
        var missing = new TreeSet<String>();
        for (var id : BuiltInRegistries.ITEM.keySet()) {
            if (!id.getNamespace().equals(Constants.MODID)) {
                continue;
            }
            var definition = read("items/" + id.getPath() + ".json");
            if (definition == null) {
                withoutDefinition.add(id.getPath());
            } else {
                checkModels(definition, missing);
            }
        }
        helper.assertTrue(
                withoutDefinition.equals(WITHOUT_ART),
                "Expected no item definition for " + WITHOUT_ART + ", got " + withoutDefinition);
        helper.assertTrue(missing.isEmpty(), "Missing item files: " + missing);
        helper.succeed();
    }

    /** Adds the missing files of each model that the item definition names, at any depth. */
    private static void checkModels(JsonElement element, Set<String> missing) {
        if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(child -> checkModels(child, missing));
        } else if (element.isJsonObject()) {
            for (var entry : element.getAsJsonObject().entrySet()) {
                var value = entry.getValue();
                if (MODEL_KEYS.contains(entry.getKey()) && value.isJsonPrimitive()) {
                    checkModel(value.getAsString(), missing);
                } else {
                    checkModels(value, missing);
                }
            }
        }
    }

    private static void checkModel(String id, Set<String> missing) {
        if (!id.startsWith(OWN_ID)) {
            return;
        }
        String path = "models/" + id.substring(OWN_ID.length()) + ".json";
        var model = read(path);
        if (model == null) {
            missing.add(path);
            return;
        }
        if (!model.has("textures")) {
            return;
        }
        for (var texture : model.getAsJsonObject("textures").asMap().values()) {
            var sprite = texture.isJsonObject() ? texture.getAsJsonObject().get("sprite") : texture;
            String name = sprite.getAsString();
            if (name.startsWith(OWN_ID)) {
                checkTexture("textures/" + name.substring(OWN_ID.length()) + ".png", missing);
            }
        }
    }

    private static void checkTexture(String path, Set<String> missing) {
        if (ItemLookGameTests.class.getResource(ASSETS + path) == null) {
            missing.add(path);
        }
    }

    /** Returns the JSON file of the mod's assets, or null when the mod has no such file. */
    private static @Nullable JsonObject read(String path) {
        try (InputStream stream = ItemLookGameTests.class.getResourceAsStream(ASSETS + path)) {
            if (stream == null) {
                return null;
            }
            try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        } catch (IOException exception) {
            throw new UncheckedIOException("Could not read " + path, exception);
        }
    }
}
