package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

/** The files of the shell pieces: a piece with the printer's stamp has a twin without it. */
class EggPieceFilesTest {
    private static final String STAMP = "stamp";

    @Test
    void theStampFlagPicksTheStampedPieceOrItsPlainTwin() {
        for (Identifier egg : EggModels.all()) {
            List<Piece> stamped = pieces(egg).stream().filter(Piece::isStamped).toList();
            assertFalse(stamped.isEmpty(), egg + " opens with no stamp on its pieces");
            for (Piece piece : stamped) {
                JsonElement expected =
                        JsonParser.parseString(
                                """
                                {
                                  "type": "minecraft:condition",
                                  "property": "minecraft:custom_model_data",
                                  "index": 0,
                                  "on_true": %s,
                                  "on_false": %s
                                }
                                """
                                        .formatted(tinted(piece.name), tinted(piece.plainName())));
                assertEquals(expected, piece.definition(), piece.name);
            }
        }
    }

    @Test
    void thePlainTwinHasAllOfThePieceButItsStamp() {
        for (Identifier egg : EggModels.all()) {
            for (Piece piece : pieces(egg)) {
                if (!piece.isStamped()) {
                    continue;
                }
                JsonObject plain = read("models", piece.plainName());
                assertNotNull(plain, piece.plainName());
                JsonObject expected = piece.model.deepCopy();
                expected.getAsJsonObject("textures").remove(STAMP);
                List<JsonElement> elements = expected.getAsJsonArray("elements").asList();
                elements.removeIf(EggPieceFilesTest::bearsStamp);
                assertEquals(expected, plain, piece.plainName());
            }
        }
    }

    @Test
    void aPieceWithNoStampHasOneLookAndNoTwin() {
        for (Identifier egg : EggModels.all()) {
            for (Piece piece : pieces(egg)) {
                if (!piece.isStamped()) {
                    assertEquals(tinted(piece.name), piece.definition(), piece.name);
                    assertNull(read("models", piece.plainName()), piece.plainName());
                }
            }
        }
    }

    private static List<Piece> pieces(Identifier egg) {
        List<Piece> pieces = new ArrayList<>();
        for (int i = 0; i < EggOpening.pieceCount(egg); i++) {
            String name = EggOpening.pieceItemModel(egg, i).getPath();
            JsonObject model = read("models", name);
            assertNotNull(model, name);
            pieces.add(new Piece(name, model));
        }
        return pieces;
    }

    private static boolean bearsStamp(JsonElement element) {
        return element.getAsJsonObject().getAsJsonObject("faces").entrySet().stream()
                .map(face -> face.getValue().getAsJsonObject().get("texture").getAsString())
                .anyMatch(("#" + STAMP)::equals);
    }

    private static JsonElement tinted(String name) {
        return JsonParser.parseString(
                """
                {
                  "type": "minecraft:model",
                  "model": "projectnublar:%s",
                  "tints": [
                    {"type": "minecraft:custom_model_data", "index": 0, "default": -1}
                  ]
                }
                """
                        .formatted(name));
    }

    private static @Nullable JsonObject read(String folder, String name) {
        String path = "/assets/projectnublar/" + folder + "/" + name + ".json";
        URL file = EggPieceFilesTest.class.getResource(path);
        if (file == null) {
            return null;
        }
        try (var reader = new InputStreamReader(file.openStream(), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException error) {
            throw new UncheckedIOException("Cannot read " + path, error);
        }
    }

    /**
     * One piece of an opened shell.
     *
     * @param name the path of its item definition and of its model, such as {@code
     *     egg/round_piece_0}
     * @param model the model with every element of the piece
     */
    private record Piece(String name, JsonObject model) {
        boolean isStamped() {
            return model.getAsJsonArray("elements").asList().stream()
                    .anyMatch(EggPieceFilesTest::bearsStamp);
        }

        String plainName() {
            return name + "_plain";
        }

        JsonElement definition() {
            JsonObject definition = read("items", name);
            assertNotNull(definition, name);
            return definition.get("model");
        }
    }
}
