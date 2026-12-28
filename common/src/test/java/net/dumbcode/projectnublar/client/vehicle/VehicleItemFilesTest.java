package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** The pictures of the vehicle parts that show the dye that they carry. */
class VehicleItemFilesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final Path GENERATED =
            RepositoryFiles.resolve(Path.of("common/src/generated/resources/assets/projectnublar"));
    private static final int DYES = 16;

    /** The wheel and the two door items have a tinted layer and a mask file, as the others have. */
    @ParameterizedTest
    @ValueSource(
            strings = {
                "vehicle_wheel",
                "jeep_door",
                "truck_door",
                "jeep_body",
                "truck_chassis",
                "vehicle_seats"
            })
    void aPaintedPartHasATintedLayerWithItsMask(String item) throws IOException {
        JsonObject select = json("items/" + item).getAsJsonObject("model");
        assertEquals("minecraft:select", select.get("type").getAsString());
        assertEquals("projectnublar:body_dye", select.get("component").getAsString());
        assertEquals(DYES, select.getAsJsonArray("cases").size());
        String plain = "projectnublar:item/" + item;
        assertEquals(plain, select.getAsJsonObject("fallback").get("model").getAsString());

        // Layer 0 is the sprite in its own colours, and layer 1 the mask in the colour of the dye.
        Set<Integer> tints = new HashSet<>();
        select.getAsJsonArray("cases")
                .forEach(element -> {
                    JsonObject model = element.getAsJsonObject().getAsJsonObject("model");
                    assertEquals(plain + "_dyed", model.get("model").getAsString());
                    var layers = model.getAsJsonArray("tints");
                    assertEquals(2, layers.size());
                    assertEquals(-1, layers.get(0).getAsJsonObject().get("value").getAsInt());
                    tints.add(layers.get(1).getAsJsonObject().get("value").getAsInt());
                });
        assertEquals(DYES, tints.size(), "colours");
        JsonObject layers = json("models/item/" + item + "_dyed").getAsJsonObject("textures");
        assertEquals(plain, layers.get("layer0").getAsString());
        assertEquals(plain + "_dye_mask", layers.get("layer1").getAsString());
    }

    /** The red rim and hub of the wheel, and the painted panels of the doors with their sills. */
    @ParameterizedTest
    @CsvSource({"vehicle_wheel, 34, 164", "jeep_door, 67, 157", "truck_door, 78, 169"})
    void theMaskHasThePaintOfTheSprite(String item, int painted, int solid) throws IOException {
        BufferedImage sprite = image(item);
        BufferedImage mask = image(item + "_dye_mask");
        assertEquals(sprite.getWidth(), mask.getWidth());
        assertEquals(sprite.getHeight(), mask.getHeight());

        int paint = 0;
        int pixels = 0;
        for (int y = 0; y < sprite.getHeight(); y++) {
            for (int x = 0; x < sprite.getWidth(); x++) {
                boolean isSolid = sprite.getRGB(x, y) >>> 24 != 0;
                int grey = mask.getRGB(x, y);
                pixels += isSolid ? 1 : 0;
                if (grey >>> 24 != 0) {
                    paint++;
                    assertTrue(isSolid, "the mask is wider than the sprite at " + x + ", " + y);
                    assertTrue(
                            (grey >> 16 & 0xFF) == (grey & 0xFF)
                                    && (grey >> 8 & 0xFF) == (grey & 0xFF),
                            "the mask has a colour at " + x + ", " + y);
                }
            }
        }
        assertEquals(painted, paint);
        assertEquals(solid, pixels);
    }

    /** The cab, the deck and the Wrench carry no colour. */
    @Test
    void aPartWithNoColourOfItsOwnHasOnePlainPicture() throws IOException {
        for (String item : new String[] {"truck_cab", "truck_deck", "wrench"}) {
            JsonObject model = json("items/" + item).getAsJsonObject("model");
            assertEquals("minecraft:model", model.get("type").getAsString(), item);
        }
    }

    private static JsonObject json(String file) throws IOException {
        return JsonParser.parseString(Files.readString(GENERATED.resolve(file + ".json")))
                .getAsJsonObject();
    }

    private static BufferedImage image(String item) throws IOException {
        return ImageIO.read(ASSETS.resolve("textures/item/" + item + ".png").toFile());
    }
}
