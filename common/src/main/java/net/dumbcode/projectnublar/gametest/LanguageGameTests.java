package net.dumbcode.projectnublar.gametest;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** English names that players see for registered objects and creative tabs. */
public final class LanguageGameTests {
    private static final String EN_US = "/assets/projectnublar/lang/en_us.json";

    private LanguageGameTests() {
        throw new AssertionError("No instances");
    }

    /** Checks the keys against the mod's English file on the server class path. */
    public static void everyItemBlockAnimalAndTabOfTheModHasAnEnglishLine(GameTestHelper helper) {
        Set<String> keys = new TreeSet<>();
        addNames(BuiltInRegistries.ITEM, Item::getDescriptionId, keys);
        addNames(BuiltInRegistries.BLOCK, Block::getDescriptionId, keys);
        addNames(BuiltInRegistries.ENTITY_TYPE, EntityType::getDescriptionId, keys);
        for (var entry : BuiltInRegistries.CREATIVE_MODE_TAB.entrySet()) {
            Identifier id = entry.getKey().identifier();
            if (!isModEntry(id)) {
                continue;
            }
            var contents = entry.getValue().getDisplayName().getContents();
            if (contents instanceof TranslatableContents title) {
                keys.add(title.getKey());
            } else {
                helper.fail("Creative tab " + id + " has no translation key");
            }
        }

        keys.removeAll(englishKeys());
        helper.assertTrue(keys.isEmpty(), "Missing keys in " + EN_US + ": " + keys);
        helper.succeed();
    }

    private static <T> void addNames(
            Registry<T> registry, Function<T, String> descriptionId, Set<String> keys) {
        for (var entry : registry.entrySet()) {
            Identifier id = entry.getKey().identifier();
            if (!isModEntry(id)) {
                continue;
            }
            // DebugStick.getName supplies a fixed name for this item.
            if (registry == BuiltInRegistries.ITEM && id.getPath().equals("dev_stick")) {
                continue;
            }
            keys.add(descriptionId.apply(entry.getValue()));
        }
    }

    private static boolean isModEntry(Identifier id) {
        // The gametest_ entries are fixtures that only the tests use.
        return id.getNamespace().equals(Constants.MODID) && !id.getPath().startsWith("gametest_");
    }

    private static Set<String> englishKeys() {
        InputStream stream = LanguageGameTests.class.getResourceAsStream(EN_US);
        if (stream == null) {
            throw new IllegalStateException("Missing class path resource " + EN_US);
        }
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject().keySet();
        } catch (IOException failure) {
            throw new UncheckedIOException("Cannot read " + EN_US, failure);
        }
    }
}
