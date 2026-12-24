package net.dumbcode.projectnublar.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.dumbcode.projectnublar.TestBootstrap;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

/** A new key is safe. A missing key or a new default needs an update for existing files. */
class ConfigDefaultsGuardTest {
    private static final String ACTION =
            "Raise the version, add a step, store a new list of defaults.";
    private static final Gson GSON = new Gson();

    @Test
    void eachStoredKeyStillHasItsDefaultInTheSameFile() throws IOException {
        TestBootstrap.ensure();
        String path = "/config/defaults-v" + NublarConfig.CONFIG_VERSION + ".json";
        JsonObject defaults;
        try (var stream = ConfigDefaultsGuardTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path + " is missing. " + ACTION);
            defaults =
                    JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                            .getAsJsonObject();
        }
        checkFile(defaults, NublarConfig.COMMON_FILE, NublarConfig.COMMON_SPEC);
        checkFile(defaults, NublarConfig.SERVER_FILE, NublarConfig.SERVER_SPEC);
        checkFile(defaults, NublarConfig.CLIENT_FILE, NublarConfig.CLIENT_SPEC);
    }

    private static void checkFile(JsonObject defaults, String name, ModConfigSpec spec) {
        JsonObject stored = defaults.getAsJsonObject(name);
        assertNotNull(stored, name + " is missing. " + ACTION);
        assertNotNull(stored.get("config_version"), name + " has no version. " + ACTION);
        for (var entry : stored.entrySet()) {
            String path = entry.getKey();
            String message = name + " / " + path + " changed. " + ACTION;
            var value =
                    assertInstanceOf(
                            ModConfigSpec.ValueSpec.class, spec.getSpec().get(path), message);
            assertEquals(entry.getValue(), GSON.toJsonTree(value.getDefault()), message);
        }
    }
}
