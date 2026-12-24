package net.dumbcode.projectnublar.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Optional;
import net.dumbcode.projectnublar.config.NublarFeatures;
import net.minecraft.gametest.framework.GameTestHelper;

/** Checks the recipe conditions of the active loader on the game thread. */
public final class FeatureConditionGameTests {
    /** The test of the error that the loader logs with the recipe id. */
    public static final String WRONG_NAME = "arecipewithbredinggivesonelinewiththerecipeandthename";

    /** The test of a valid condition in its own batch. */
    public static final String SWITCHED_OFF =
            "arecipewithbreedingswitchedoffisnotthereandgivesnoline";

    private FeatureConditionGameTests() {
        throw new AssertionError("No instances");
    }

    /** The active loader's checks of the conditions in a recipe file. */
    public interface ConditionProbe {
        /** Returns the error the loader logs with the file id, or empty on success. */
        Optional<String> errorOf(JsonObject recipeFile);

        /** Returns whether the conditions let the recipe load. */
        boolean loads(JsonObject recipeFile);
    }

    /** Checks the single error text without putting a broken recipe in the data pack. */
    public static void aRecipeWithBredingGivesOneLineWithTheRecipeAndTheName(
            GameTestHelper helper, ConditionProbe probe) {
        helper.assertTrue(probe.errorOf(recipe("breeding")).isEmpty(), "breeding must decode");
        String error = probe.errorOf(recipe("breding")).orElse("");
        helper.assertTrue(
                error.lines().count() == 1 && error.contains("breding"),
                "Expected one error with breding, got " + error);
        helper.succeed();
    }

    /** Checks the same file with breeding on and off, then restores the server value. */
    public static void aRecipeWithBreedingSwitchedOffIsNotThereAndGivesNoLine(
            GameTestHelper helper, ConditionProbe probe) {
        JsonObject file = recipe("breeding");
        var previous = NublarFeatures.acceptServerValue(true);
        try {
            helper.assertTrue(probe.loads(file), "The recipe did not load with breeding on");
            NublarFeatures.acceptServerValue(false);
            helper.assertTrue(probe.errorOf(file).isEmpty(), "A known switch must decode");
            helper.assertTrue(!probe.loads(file), "The recipe loaded with breeding off");
        } finally {
            NublarFeatures.readServerValueFrom(previous);
        }
        helper.succeed();
    }

    private static JsonObject recipe(String name) {
        return JsonParser.parseString(
                        """
                        {
                          "fabric:load_conditions": [
                            {"condition":"projectnublar:feature_enabled","feature":"%1$s"}
                          ],
                          "neoforge:conditions": [
                            {"type":"projectnublar:feature_enabled","feature":"%1$s"}
                          ],
                          "type":"minecraft:crafting_shapeless",
                          "ingredients":["minecraft:barrier"],
                          "result":{"id":"minecraft:barrier"}
                        }
                        """
                                .formatted(name))
                .getAsJsonObject();
    }
}
