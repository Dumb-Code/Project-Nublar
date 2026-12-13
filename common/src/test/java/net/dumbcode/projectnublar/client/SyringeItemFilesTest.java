package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** Shipped syringe art, model branches and embryo donors. */
final class SyringeItemFilesTest {
    private static final Path GENERATED =
            RepositoryFiles.resolve(Path.of("common/src/generated/resources"));

    @Test
    void embryoSpriteMatchesTheOriginal() throws IOException, NoSuchAlgorithmException {
        Path sprite =
                RepositoryFiles.resolve(
                        Path.of(
                                "common/src/main/resources/assets/projectnublar/textures/item/syringe_embryo.png"));
        byte[] hash = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(sprite));
        assertEquals(
                "78040db5d98e592e88ac9689120af7d2f39934303481611d9e831f5d5f1df745",
                HexFormat.of().formatHex(hash));
    }

    @Test
    void itemModelSelectsTheEmbryoDnaAndEmptyLooks() throws IOException {
        JsonObject model = read("assets/projectnublar/items/syringe.json").getAsJsonObject("model");
        assertEquals("projectnublar:embryo", model.get("component").getAsString());
        assertEquals("projectnublar:item/syringe_embryo", modelName(model, "on_true"));
        JsonObject dna = model.getAsJsonObject("on_false");
        assertEquals("projectnublar:dna_data", dna.get("component").getAsString());
        assertEquals("projectnublar:item/syringe_dna", modelName(dna, "on_true"));
        assertEquals("projectnublar:item/syringe", modelName(dna, "on_false"));
    }

    private static String modelName(JsonObject condition, String branch) {
        return condition.getAsJsonObject(branch).get("model").getAsString();
    }

    @Test
    void onlyChickenAndTurtleGiveEmbryos() throws IOException {
        var tag = read("data/projectnublar/tags/entity_type/embryo_entity.json");
        assertEquals(
                List.of("minecraft:chicken", "minecraft:turtle"),
                tag.getAsJsonArray("values").asList().stream()
                        .map(JsonElement::getAsString)
                        .sorted()
                        .toList());
    }

    private static JsonObject read(String path) throws IOException {
        return JsonParser.parseString(Files.readString(GENERATED.resolve(path))).getAsJsonObject();
    }
}
