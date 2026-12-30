package net.dumbcode.projectnublar.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** The generated tag that keeps other mods from picking up a dinosaur or a vehicle (F1.15). */
final class CapturingTagFileTest {
    @Test
    void theTagNamesEachDinosaurAndVehicleWithItsParts() throws IOException {
        Path tag =
                RepositoryFiles.resolve(
                        Path.of(
                                "common/src/generated/resources/data/c/tags/entity_type/"
                                        + "capturing_not_supported.json"));
        assertTrue(Files.isRegularFile(tag), "Missing generated tag " + tag);
        var values = JsonParser.parseString(Files.readString(tag)).getAsJsonObject();
        Set<String> types = new HashSet<>();
        for (var entry : values.getAsJsonArray("values")) {
            types.add(entry.getAsString());
        }
        // Not the placed egg, the egg shell and the carcass: they have no parts to lose.
        assertEquals(
                Set.of(
                        "projectnublar:tyrannosaurus_rex",
                        "projectnublar:velociraptor",
                        "projectnublar:dilophosaurus",
                        "projectnublar:triceratops",
                        "projectnublar:brachiosaurus",
                        "projectnublar:gallimimus",
                        "projectnublar:parasaurolophus",
                        "projectnublar:dinosaur_part_entity",
                        "projectnublar:jeep",
                        "projectnublar:truck",
                        "projectnublar:vehicle_section"),
                types);
    }
}
