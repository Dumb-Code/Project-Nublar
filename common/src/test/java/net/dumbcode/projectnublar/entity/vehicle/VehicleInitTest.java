package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The finished vehicles of the creative tab: their place in it, and that nobody crafts them. */
class VehicleInitTest {
    private static final List<String> FINISHED =
            List.of("jeep_roll_bar", "jeep_soft_top", "jeep_open", "fmtv_truck");

    private static final Path RECIPES =
            RepositoryFiles.resolve(
                    Path.of("common/src/generated/resources/data/projectnublar/recipe"));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theTabStartsWithTheFourVehicles() {
        List<Identifier> first =
                VehicleInit.tabItems().stream()
                        .limit(FINISHED.size())
                        .map(item -> item.getId())
                        .toList();
        assertEquals(FINISHED.stream().map(Constants::modLoc).toList(), first);
    }

    @Test
    void noRecipeMakesAFinishedVehicle() throws IOException {
        List<Path> recipes;
        try (var files = Files.walk(RECIPES)) {
            recipes = files.filter(file -> file.toString().endsWith(".json")).toList();
        }
        assertTrue(recipes.contains(RECIPES.resolve("jeep_body.json")), "the recipes are not here");
        for (Path recipe : recipes) {
            String text = Files.readString(recipe);
            for (String name : FINISHED) {
                assertFalse(
                        text.contains('"' + Constants.MODID + ":" + name + '"'),
                        recipe + " names " + name);
            }
        }
    }
}
