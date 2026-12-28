package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.dumbcode.projectnublar.RepositoryFiles;

import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Checks that no block state, item definition or model of the mod names a file that does not exist,
 * and that each block has a block state. The game logs each such fault at a resource reload and
 * draws the purple and black texture. The test reads files only, the hand-written and the generated
 * ones, and finds vanilla's files on the test classpath.
 */
class AssetReferencesTest {
    private static final String NAMESPACE = "projectnublar";
    private static final List<String> ROOTS =
            List.of("common/src/main/resources/assets", "common/src/generated/resources/assets");
    private static final String LANGUAGE = "projectnublar/lang/en_us.json";
    private static final String BLOCK_NAME_KEY = "block." + NAMESPACE + ".";

    /** The parent that the game makes in code for flat items; its particle is the first layer. */
    private static final String GENERATED_PARENT = "minecraft:builtin/generated";

    private final Set<String> faults = new TreeSet<>();
    private final Map<String, JsonObject> models = new HashMap<>();

    @Test
    void everyReferenceHasAFile() throws IOException {
        Map<String, JsonObject> modModels = jsonFiles("models");
        Map<String, String> usedModels = usedModels();
        assertFalse(modModels.isEmpty(), "no models found");
        assertFalse(usedModels.isEmpty(), "no used models found");
        models.putAll(modModels);

        Set<String> parents = new HashSet<>();
        for (var model : modModels.entrySet()) {
            String parent = parentOf(model.getValue());
            if (parent != null) {
                parents.add(parent);
                if (model(parent) == null) {
                    faults.add("model " + model.getKey() + ": no parent " + parent);
                }
            }
        }
        for (var used : usedModels.entrySet()) {
            if (model(used.getKey()) == null) {
                faults.add(used.getValue() + ": no model " + used.getKey());
            } else {
                checkTextures(used.getKey());
            }
        }
        // A model that is only a parent is a template: its children replace its textures.
        for (String model : modModels.keySet()) {
            if (!usedModels.containsKey(model) && !parents.contains(model)) {
                checkTextures(model);
            }
        }
        assertTrue(faults.isEmpty(), () -> "Missing files\n" + String.join("\n", faults));
    }

    @Test
    void everyBlockHasABlockstate() throws IOException {
        // Each block has its English name in the language file, so its keys list the blocks.
        Path language = file(LANGUAGE);
        assertTrue(language != null, "no " + LANGUAGE);
        Set<String> blocks = new TreeSet<>();
        for (String key : read(language).keySet()) {
            if (key.startsWith(BLOCK_NAME_KEY)) {
                String id = key.substring(BLOCK_NAME_KEY.length());
                if (id.indexOf('.') < 0) {
                    blocks.add(NAMESPACE + ":" + id);
                }
            }
        }
        assertFalse(blocks.isEmpty(), "no block names in " + LANGUAGE);
        blocks.removeAll(jsonFiles("blockstates").keySet());
        assertTrue(blocks.isEmpty(), () -> "Blocks with no block state: " + blocks);
    }

    /** Checks the particle and each texture that the faces or the model itself name. */
    private void checkTextures(String id) throws IOException {
        Map<String, String> textures = new HashMap<>();
        JsonObject geometry = null;
        String next = id;
        while (next != null) {
            JsonObject model = model(next);
            if (model == null) {
                // The missing parent is a fault of its own.
                return;
            }
            if (model.has("textures")) {
                for (var slot : model.getAsJsonObject("textures").entrySet()) {
                    textures.putIfAbsent(slot.getKey(), textureOf(slot.getValue()));
                }
            }
            if (geometry == null && model.has("elements")) {
                geometry = model;
            }
            next = parentOf(model);
        }

        Set<String> slots = new TreeSet<>(textures.keySet());
        slots.add("particle");
        if (geometry != null) {
            for (JsonElement element : geometry.getAsJsonArray("elements")) {
                JsonObject faces = element.getAsJsonObject().getAsJsonObject("faces");
                for (JsonElement face : faces.asMap().values()) {
                    String slot = face.getAsJsonObject().get("texture").getAsString();
                    slots.add(slot.startsWith("#") ? slot.substring(1) : slot);
                }
            }
        }
        for (String slot : slots) {
            String texture = resolve(slot, textures);
            if (texture == null) {
                faults.add("model " + id + ": no texture for #" + slot);
            } else if (!isSprite(texture)) {
                faults.add("model " + id + ": no texture " + texture + " for #" + slot);
            }
        }
    }

    /** Follows references from slot to slot; {@code null} when none ends at a texture. */
    private static @Nullable String resolve(String slot, Map<String, String> textures) {
        String texture = textures.get(slot);
        Set<String> seen = new HashSet<>();
        while (texture != null && texture.startsWith("#")) {
            if (!seen.add(texture)) {
                return null;
            }
            texture = textures.get(texture.substring(1));
        }
        return texture;
    }

    /** A model finds only the sprites of the block and item atlases, not every texture file. */
    private static boolean isSprite(String texture) throws IOException {
        String id = withNamespace(texture);
        String path = id.substring(id.indexOf(':') + 1);
        return (path.startsWith("block/") || path.startsWith("item/"))
                && exists(assetPath(id, "textures", ".png"));
    }

    /** Each model that a block state or an item definition names, and one file that names it. */
    private static Map<String, String> usedModels() throws IOException {
        Map<String, String> used = new TreeMap<>();
        for (String folder : List.of("blockstates", "items")) {
            for (var file : jsonFiles(folder).entrySet()) {
                collectModels(file.getValue(), folder + " " + file.getKey(), used);
            }
        }
        return used;
    }

    /** A model id is the text of a {@code model} key, or of the {@code base} of a special model. */
    private static void collectModels(JsonElement json, String user, Map<String, String> used) {
        if (json.isJsonArray()) {
            for (JsonElement element : json.getAsJsonArray()) {
                collectModels(element, user, used);
            }
        } else if (json.isJsonObject()) {
            for (var entry : json.getAsJsonObject().entrySet()) {
                boolean namesModel =
                        entry.getKey().equals("model") || entry.getKey().equals("base");
                if (namesModel && entry.getValue().isJsonPrimitive()) {
                    used.putIfAbsent(withNamespace(entry.getValue().getAsString()), user);
                } else {
                    collectModels(entry.getValue(), user, used);
                }
            }
        }
    }

    /** The model with this id, of the mod or of vanilla; {@code null} when it has no file. */
    private @Nullable JsonObject model(String id) throws IOException {
        JsonObject known = models.get(id);
        if (known != null) {
            return known;
        }
        JsonObject model = null;
        if (id.equals(GENERATED_PARENT)) {
            model =
                    JsonParser.parseString("{\"textures\":{\"particle\":\"#layer0\"}}")
                            .getAsJsonObject();
        } else {
            try (InputStream stream = vanillaStream(assetPath(id, "models", ".json"))) {
                if (stream != null) {
                    model = parse(new InputStreamReader(stream, StandardCharsets.UTF_8));
                }
            }
        }
        if (model != null) {
            models.put(id, model);
        }
        return model;
    }

    private static @Nullable String parentOf(JsonObject model) {
        return model.has("parent") ? withNamespace(model.get("parent").getAsString()) : null;
    }

    /** A texture is an id, or an object with the id in {@code sprite}. */
    private static String textureOf(JsonElement value) {
        return value.isJsonObject()
                ? value.getAsJsonObject().get("sprite").getAsString()
                : value.getAsString();
    }

    private static String withNamespace(String id) {
        return id.indexOf(':') < 0 ? "minecraft:" + id : id;
    }

    /** The path below {@code assets} of the file of an id with a namespace. */
    private static String assetPath(String id, String folder, String extension) {
        int colon = id.indexOf(':');
        return id.substring(0, colon) + "/" + folder + "/" + id.substring(colon + 1) + extension;
    }

    private static boolean exists(String assetPath) throws IOException {
        if (file(assetPath) != null) {
            return true;
        }
        try (InputStream stream = vanillaStream(assetPath)) {
            return stream != null;
        }
    }

    /** Only vanilla's files come from the classpath; the mod's come from the repository. */
    private static @Nullable InputStream vanillaStream(String assetPath) {
        return assetPath.startsWith("minecraft/")
                ? AssetReferencesTest.class.getResourceAsStream("/assets/" + assetPath)
                : null;
    }

    /** The hand-written or generated file of the mod at this path; {@code null} without one. */
    private static @Nullable Path file(String assetPath) {
        for (String root : ROOTS) {
            Path file = RepositoryFiles.resolve(Path.of(root, assetPath));
            if (Files.isRegularFile(file)) {
                return file;
            }
        }
        return null;
    }

    /** Every JSON file of the mod in this asset folder, by its id. */
    private static Map<String, JsonObject> jsonFiles(String folder) throws IOException {
        Map<String, JsonObject> found = new TreeMap<>();
        for (String root : ROOTS) {
            Path base = RepositoryFiles.resolve(Path.of(root, NAMESPACE, folder));
            if (!Files.isDirectory(base)) {
                continue;
            }
            List<Path> files = new ArrayList<>();
            try (var paths = Files.walk(base)) {
                paths.filter(path -> path.toString().endsWith(".json")).forEach(files::add);
            }
            for (Path file : files) {
                String name = base.relativize(file).toString().replace('\\', '/');
                String id = name.substring(0, name.length() - ".json".length());
                found.put(NAMESPACE + ":" + id, read(file));
            }
        }
        return found;
    }

    private static JsonObject read(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file)) {
            return parse(reader);
        }
    }

    private static JsonObject parse(Reader reader) {
        return JsonParser.parseReader(reader).getAsJsonObject();
    }
}
