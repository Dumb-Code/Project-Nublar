package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Set;
import net.dumbcode.projectnublar.Constants;
import net.minecraft.util.GsonHelper;
import org.junit.jupiter.api.Test;

/** The seven species files and the item definitions share five egg models. */
class EggModelsTest {
    @Test
    void eachBetaSpeciesNamesItsBacklogModel() throws IOException {
        assertEquals(
                Set.of(
                        EggModels.ROUND,
                        EggModels.TYRANNOSAURUS,
                        EggModels.TALL_3,
                        EggModels.NORMAL,
                        EggModels.VELOCIRAPTOR),
                EggModels.all());
        checkSpecies("brachiosaurus", "round", 0xDDE8D0);
        checkSpecies("tyrannosaurus_rex", "tyrannosaurus", 0xE8D8C0);
        checkSpecies("triceratops", "tall_3", 0xE8DFC8);
        checkSpecies("gallimimus", "normal", 0xE0E4EC);
        checkSpecies("parasaurolophus", "normal", 0xDADFC0);
        checkSpecies("velociraptor", "velociraptor", 0xEAD9C9);
        checkSpecies("dilophosaurus", "velociraptor", 0xD8E8DC);
    }

    private static void checkSpecies(String species, String name, int tint) throws IOException {
        String path = "/data/projectnublar/species/" + species + ".json";
        var stream = EggModelsTest.class.getResourceAsStream(path);
        assertNotNull(stream, path);
        try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            var look =
                    SpeciesData.CODEC
                            .parse(JsonOps.INSTANCE, GsonHelper.parse(reader))
                            .getOrThrow()
                            .look();
            var model = EggModels.orDefault(look.eggModel());
            assertEquals(Optional.of(Constants.modLoc(name)), look.eggModel(), species);
            assertEquals(tint, look.eggTint(), species);
            assertEquals(Constants.modLoc("egg/" + name), EggModels.itemModel(model));
            assertEquals(
                    Constants.modLoc("egg/" + name + "_shell"), EggModels.shellItemModel(model));
        }
    }

    @Test
    void aSpeciesWithNoModelGetsNormal() {
        assertEquals(EggModels.NORMAL, EggModels.orDefault(SpeciesData.Look.NONE.eggModel()));
    }

    @Test
    void theHeightsAreTheModelFiles() throws IOException {
        for (var model : EggModels.all()) {
            String path = "/assets/projectnublar/models/egg/" + model.getPath() + ".json";
            var stream = EggModelsTest.class.getResourceAsStream(path);
            assertNotNull(stream, path);
            try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                float highest = 0;
                for (var box : GsonHelper.parse(reader).getAsJsonArray("elements")) {
                    float top = box.getAsJsonObject().getAsJsonArray("to").get(1).getAsFloat();
                    highest = Math.max(highest, top);
                }
                assertEquals(highest, EggModels.heightPx(model), path);
            }
        }
        assertThrows(
                IllegalArgumentException.class, () -> EggModels.heightPx(Constants.mcLoc("round")));
    }
}
