package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.config.SpeciesNameTranslations;
import org.junit.jupiter.api.Test;

/**
 * The pictures of the spawn eggs, which {@code tools/eggs/make_spawn_eggs.py} makes as the approved
 * page {@code docs/mockups/f1.15/eggs-and-eyes} shows them in row B.
 */
final class SpawnEggFilesTest {
    private static final String ASSETS = "/assets/projectnublar/";
    private static final int SIZE = 16;

    private static final List<String> EGGS =
            List.of(
                    "tyrannosaurus_rex_spawn_egg",
                    "velociraptor_spawn_egg",
                    "velociraptor_sorna_spawn_egg",
                    "dilophosaurus_spawn_egg",
                    "dilophosaurus_jptg_spawn_egg",
                    "triceratops_spawn_egg",
                    "triceratops_sorna_spawn_egg",
                    "brachiosaurus_spawn_egg",
                    "brachiosaurus_sorna_spawn_egg",
                    "gallimimus_spawn_egg",
                    "gallimimus_jw_spawn_egg",
                    "parasaurolophus_spawn_egg",
                    "parasaurolophus_tlw_spawn_egg",
                    "parasaurolophus_jp3_spawn_egg",
                    "parasaurolophus_jw_spawn_egg");

    @Test
    void eachEggHasItsOwnSprite() throws IOException {
        for (String egg : EGGS) {
            JsonObject definition = json("items/" + egg + ".json").getAsJsonObject("model");
            assertEquals("projectnublar:item/" + egg, definition.get("model").getAsString());
            JsonObject textures = json("models/item/" + egg + ".json").getAsJsonObject("textures");
            assertEquals(
                    "projectnublar:item/spawn_egg/" + egg, textures.get("layer0").getAsString());
            BufferedImage sprite = sprite(egg);
            assertEquals(SIZE, sprite.getWidth(), egg);
            assertEquals(SIZE, sprite.getHeight(), egg);
        }
    }

    /**
     * The crest of the animal is random, so no Parasaurolophus egg has a full name, which would
     * name one crest. A base set that the Edit tab calls JP has that name on its egg.
     */
    @Test
    void theNamesOfTheEggsPromiseNoCrestAndNameTheJpLook() throws IOException {
        JsonObject lang = json("lang/en_us.json");
        for (String look : List.of("", "_tlw", "_jp3", "_jw")) {
            String key = "item.projectnublar.parasaurolophus" + look + "_spawn_egg";
            assertTrue(lang.has(key), key);
            assertFalse(lang.has(key + SpeciesNameTranslations.FULL_NAME_SUFFIX), key);
        }
        for (String species : List.of("Dilophosaurus", "Gallimimus", "Parasaurolophus")) {
            String key = "item.projectnublar." + species.toLowerCase(Locale.ROOT) + "_spawn_egg";
            assertEquals(species + " JP Spawn Egg", lang.get(key).getAsString());
        }
    }

    /**
     * The number of pixels of each shade. The two eggs use every ramp of the page: a dark shell
     * with bright markings, and a bright shell with dark ones. The first six shades of each are the
     * shell's, the last three the markings'.
     */
    @Test
    void theShadesAreThoseOfThePage() throws IOException {
        assertEquals(
                Map.of(
                        0x12_1214, 10,
                        0x1A_1A1D, 13,
                        0x24_2528, 13,
                        0x2E_2F33, 21,
                        0x53_5458, 9,
                        0x80_8184, 12,
                        0x69_6F75, 14,
                        0x9D_A5AE, 16,
                        0xCF_D9E5, 4),
                shades("velociraptor_sorna_spawn_egg"));
        assertEquals(
                Map.of(
                        0x4A_4839, 10,
                        0x66_644E, 13,
                        0x87_8468, 13,
                        0xAF_AB86, 21,
                        0xD9_D5A7, 9,
                        0xFB_F8D5, 12,
                        0x22_110D, 14,
                        0x4B_261D, 19,
                        0x75_544D, 1),
                shades("dilophosaurus_jptg_spawn_egg"));
    }

    private static Map<Integer, Integer> shades(String egg) throws IOException {
        BufferedImage sprite = sprite(egg);
        Map<Integer, Integer> shades = new HashMap<>();
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                int argb = sprite.getRGB(x, y);
                if (argb >>> 24 != 0) {
                    shades.merge(argb & 0xFF_FFFF, 1, Integer::sum);
                }
            }
        }
        return shades;
    }

    private static BufferedImage sprite(String egg) throws IOException {
        String path = "textures/item/spawn_egg/" + egg + ".png";
        try (InputStream stream = open(path)) {
            BufferedImage image = ImageIO.read(stream);
            assertNotNull(image, path + " is no image");
            return image;
        }
    }

    private static JsonObject json(String path) throws IOException {
        try (Reader reader = new InputStreamReader(open(path), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static InputStream open(String path) {
        InputStream stream = SpawnEggFilesTest.class.getResourceAsStream(ASSETS + path);
        assertNotNull(stream, path + " is missing");
        return stream;
    }
}
