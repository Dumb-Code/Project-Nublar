package net.dumbcode.projectnublar.api.dinosaur;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.util.ExtraCodecs;

/**
 * The weight classes that species files name (D758), from the one file {@code
 * data/projectnublar/body/weight_classes.json}.
 *
 * <p>Immutable: the constructor copies the map.
 *
 * @param classes the classes by name, in no fixed order
 */
public record WeightClassSheet(Map<String, WeightClass> classes) {
    private static final String CLASSES_KEY = "classes";

    /** A key that starts with this is a note, such as {@code _basis}, at each level of the file. */
    private static final String NOTE_PREFIX = "_";

    private static final Pattern CLASS_NAME = Pattern.compile("[a-z0-9_]{1,32}");
    private static final Set<String> CLASS_KEYS =
            WeightClass.MAP_CODEC
                    .keys(JsonOps.INSTANCE)
                    .map(JsonElement::getAsString)
                    .collect(Collectors.toUnmodifiableSet());

    /** The form that {@link #CODEC} writes. */
    private static final Codec<WeightClassSheet> FIELDS =
            Codec.unboundedMap(Codec.STRING, WeightClass.CODEC)
                    .fieldOf(CLASSES_KEY)
                    .codec()
                    .xmap(WeightClassSheet::new, WeightClassSheet::classes);

    /**
     * The weight class file: an object with the one key {@code classes}, which holds at least one
     * class by its name (1 to 32 characters of {@code a-z}, {@code 0-9} and {@code _}). A key that
     * starts with {@code _} is a note and is skipped, so no class has such a name. Every other key
     * fails the sheet, also a load condition of a loader: the game reads this file past the
     * loaders' condition check. The error has one message for each problem, joined by {@code "; "},
     * and names each key by its path, such as {@code unknown key classes.heavy.mass}.
     */
    public static final Codec<WeightClassSheet> CODEC =
            ExtraCodecs.JSON.flatXmap(
                    WeightClassSheet::read, sheet -> FIELDS.encodeStart(JsonOps.INSTANCE, sheet));

    /** Copies the map. */
    public WeightClassSheet {
        classes = Map.copyOf(classes);
    }

    /**
     * Returns the class with this name, empty when the sheet has none.
     *
     * @param name a class name, such as {@code heavy}
     */
    public Optional<WeightClass> byName(String name) {
        return Optional.ofNullable(classes.get(name));
    }

    private static DataResult<WeightClassSheet> read(JsonElement file) {
        if (!file.isJsonObject()) {
            return DataResult.error(() -> "the file is not a JSON object");
        }
        JsonObject root = file.getAsJsonObject();
        List<String> problems = new ArrayList<>();
        addUnknownKeys("", root, Set.of(CLASSES_KEY), problems);

        Map<String, WeightClass> classes = new HashMap<>();
        JsonElement classesJson = root.get(CLASSES_KEY);
        if (classesJson == null) {
            problems.add("the key " + CLASSES_KEY + " is missing");
        } else if (!classesJson.isJsonObject()) {
            problems.add(CLASSES_KEY + " is not a JSON object");
        } else {
            classes = readClasses(classesJson.getAsJsonObject(), problems);
        }

        if (!problems.isEmpty()) {
            String message = String.join("; ", problems);
            return DataResult.error(() -> message);
        }
        return DataResult.success(new WeightClassSheet(classes));
    }

    /** Returns the classes that decode, and adds one message for each problem. */
    private static Map<String, WeightClass> readClasses(JsonObject json, List<String> problems) {
        Map<String, WeightClass> classes = new HashMap<>();
        boolean noClass = true;
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String name = entry.getKey();
            if (name.startsWith(NOTE_PREFIX)) {
                continue;
            }
            noClass = false;
            String path = CLASSES_KEY + "." + name;
            if (!CLASS_NAME.matcher(name).matches()) {
                problems.add(path + ": a class name has 1 to 32 characters of a-z, 0-9 and _");
            }
            JsonElement value = entry.getValue();
            if (value.isJsonObject()) {
                addUnknownKeys(path + ".", value.getAsJsonObject(), CLASS_KEYS, problems);
            }
            WeightClass.CODEC
                    .parse(JsonOps.INSTANCE, value)
                    .ifSuccess(weightClass -> classes.put(name, weightClass))
                    .ifError(error -> problems.add(path + ": " + error.message()));
        }
        if (noClass) {
            problems.add(CLASSES_KEY + " needs at least one class");
        }
        return classes;
    }

    private static void addUnknownKeys(
            String pathPrefix, JsonObject json, Set<String> known, List<String> problems) {
        for (String key : json.keySet()) {
            if (!key.startsWith(NOTE_PREFIX) && !known.contains(key)) {
                problems.add("unknown key " + pathPrefix + key);
            }
        }
    }
}
