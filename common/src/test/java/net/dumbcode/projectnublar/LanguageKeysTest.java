package net.dumbcode.projectnublar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/**
 * English lines for keys that occur in full in the Java source.
 *
 * <p>The scan cannot join parts of a key. MachineLangKeysTest checks machine issues and upgrade
 * kinds. CreativeTabNamesTest checks the tab titles. LanguageGameTests checks the registered items,
 * blocks, entities and tabs. GeneNamesTest and GeneRegistryTest check genes and their groups.
 * NublarConfigTest checks config names. The scan also misses numbered Incubator tasks, fossil
 * labels, debug activities and needs, and screen and egg tooltip keys built from parts.
 */
final class LanguageKeysTest {
    private static final String SPOOL_KEY = "projectnublar.fences.length.notenough";
    private static final Set<String> EXCLUDED_FOLDERS =
            Set.of("gametest", "clientgametest", "datagen");

    // IncubateTask adds the place number. Only egg_1 through egg_9 are keys.
    private static final Set<String> KEY_PARTS = Set.of("task.projectnublar.incubator.egg_");

    // Skip comments, text blocks and character literals so their quotes cannot start a key.
    private static final Pattern JAVA_TOKEN =
            Pattern.compile(
                    "//[^\\r\\n]*|/\\*.*?\\*/|\"\"\".*?\"\"\""
                            + "|'(?:\\\\.|[^'])'|\"((?:\\\\.|[^\"\\\\])*+)\"",
                    Pattern.DOTALL);

    /** The name of a block or an entity, not a longer key under it. */
    private static final Pattern LOOKED_AT =
            Pattern.compile("(?:block|entity)\\.projectnublar\\.[a-z0-9_]+");

    private static final Pattern INTERNAL_NAME =
            Pattern.compile(".*\\b(?:Part|Part Entity|Section)");

    private static final Pattern KEY = Pattern.compile("[a-z0-9_]+(?:\\.[a-z0-9_]+){2,}");

    @Test
    void everyWholeTextKeyOfTheCodeHasAnEnglishLine() throws IOException {
        Set<String> english = englishLines().keySet();
        Set<String> missing = new TreeSet<>();
        for (String module : List.of("common", "fabric", "neoforge")) {
            Path root = RepositoryFiles.resolve(Path.of(module, "src/main/java"));
            try (var paths = Files.walk(root)) {
                for (Path file : paths.filter(path -> isSource(root.relativize(path))).toList()) {
                    missing.addAll(missingKeys(Files.readString(file), english));
                }
            }
        }
        assertTrue(missing.isEmpty(), () -> "Missing keys in en_us.json: " + missing);
    }

    private static boolean isSource(Path relative) {
        if (!relative.toString().endsWith(".java")) {
            return false;
        }
        for (Path part : relative) {
            if (EXCLUDED_FOLDERS.contains(part.toString())) {
                return false;
            }
        }
        return true;
    }

    private static Set<String> missingKeys(String source, Set<String> english) {
        Set<String> missing = new TreeSet<>();
        Matcher tokens = JAVA_TOKEN.matcher(source);
        while (tokens.find()) {
            String key = tokens.group(1);
            if (key != null
                    && KEY.matcher(key).matches()
                    && !key.startsWith("net.")
                    && ("." + key + ".").contains(".projectnublar.")
                    && !KEY_PARTS.contains(key)
                    && !english.contains(key)) {
                missing.add(key);
            }
        }
        return missing;
    }

    @Test
    void theTestFindsAKeyThatHasNoLine() {
        String source =
                """
                String item = "item.projectnublar.wire_spool";
                String message = "projectnublar.example.missing";
                String prefix = "tooltip.projectnublar.egg.";
                String type = "net.dumbcode.projectnublar";
                // "item.projectnublar.comment"
                """;
        String item = "item.projectnublar.wire_spool";
        String message = "projectnublar.example.missing";
        assertEquals(Set.of(), missingKeys(source, Set.of(item, message)));
        assertEquals(Set.of(message), missingKeys(source, Set.of(item)));
    }

    @Test
    void theSpoolMessageHasItsLine() throws IOException {
        JsonObject english = englishLines();
        assertTrue(english.has(SPOOL_KEY), () -> "Missing key in en_us.json: " + SPOOL_KEY);
        assertEquals(
                "Not enough cable. Need a total of %s cable. (You have %s)",
                english.get(SPOOL_KEY).getAsString(), SPOOL_KEY);
    }

    /** A look-at tool such as Jade shows these names to the player. */
    @Test
    void noNameIsAnInternalName() throws IOException {
        Set<String> internal = new TreeSet<>();
        for (Map.Entry<String, JsonElement> line : englishLines().entrySet()) {
            if (LOOKED_AT.matcher(line.getKey()).matches()
                    && INTERNAL_NAME.matcher(line.getValue().getAsString()).matches()) {
                internal.add(line.getKey());
            }
        }
        assertEquals(Set.of(), internal, "names of a block or an entity that are internal");
    }

    private static JsonObject englishLines() throws IOException {
        Path file = Path.of("common/src/generated/resources/assets/projectnublar/lang/en_us.json");
        return JsonParser.parseString(Files.readString(RepositoryFiles.resolve(file)))
                .getAsJsonObject();
    }
}
