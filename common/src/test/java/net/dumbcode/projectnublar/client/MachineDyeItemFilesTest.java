package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.Test;

/**
 * The dye on a machine base or a generator changes its picture only when the stack carries that
 * dye. {@link PartItemFilesTest} checks the items of all parts.
 */
final class MachineDyeItemFilesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final Path GENERATED =
            RepositoryFiles.resolve(Path.of("common/src/generated/resources/assets/projectnublar"));
    private static final String MOD = "projectnublar:";
    private static final List<String> ITEMS =
            List.of(
                    "sequencer_base",
                    "incubator_base",
                    "egg_printer_base",
                    "processor_base",
                    "basic_generator",
                    "advanced_generator_chassis");
    private static final Map<String, String> SPRITES =
            Map.of(
                    "sequencer_base", "sequencer",
                    "incubator_base", "incubator",
                    "incubator_lid", "incubator_lid");

    /** The mask model of each 3D item, with the mask in the machine's own block texture. */
    private static final Map<String, String> OVERLAYS =
            Map.ofEntries(
                    Map.entry("egg_printer_base_dye", "egg_printer_dye_mask"),
                    Map.entry("egg_printer_body_dye", "egg_printer_dye_mask"),
                    Map.entry("egg_printer_body_glass", "egg_printer_glass_item_mask"),
                    Map.entry("processor_base_dye", "processor_dye_mask"),
                    Map.entry("processor_body_dye", "processor_dye_mask"),
                    Map.entry("processor_lid_dye", "processor_dye_mask"),
                    Map.entry("advanced_generator_chassis_dye", "advanced_generator_dye_mask"),
                    Map.entry("advanced_generator_housing_dye", "advanced_generator_dye_mask"),
                    Map.entry("advanced_generator_power_rack_dye", "advanced_generator_dye_mask"),
                    Map.entry("advanced_generator_breaker_unit_dye", "advanced_generator_dye_mask"),
                    Map.entry(
                            "advanced_generator_control_console_dye",
                            "advanced_generator_dye_mask"));

    private static JsonObject read(Path root, String path) throws IOException {
        return JsonParser.parseString(Files.readString(root.resolve(path + ".json")))
                .getAsJsonObject();
    }

    private static JsonObject definition(String item) throws IOException {
        return read(GENERATED, "items/" + item).getAsJsonObject("model");
    }

    private static String plain(String item) {
        return switch (item) {
            case "basic_generator" -> "block/basic_generator";
            case "incubator_base" -> "item/incubator";
            default -> "item/" + item;
        };
    }

    private static String dyed(String item) {
        if (SPRITES.containsKey(item)) {
            return "item/" + item + "_dyed";
        }
        return item.equals("basic_generator")
                ? "block/basic_generator_dyeable"
                : "item/" + item + "_dye";
    }

    private static String flatMask(String item) {
        return "item/" + item + (item.equals("incubator_lid") ? "_glass_mask" : "_dye_mask");
    }

    private static void assertPlain(JsonObject model, String path) {
        assertEquals(Set.of("type", "model"), model.keySet(), path);
        assertEquals("minecraft:model", model.get("type").getAsString(), path);
        assertEquals(MOD + path, model.get("model").getAsString(), path);
    }

    @Test
    void eachDefinitionSelectsOnTheBodyDyeWith16CasesAndTodaysModelAsFallback() throws IOException {
        for (String item : ITEMS) {
            JsonObject select = definition(item);
            assertEquals("minecraft:select", select.get("type").getAsString(), item);
            assertEquals("minecraft:component", select.get("property").getAsString(), item);
            assertEquals(MOD + "body_dye", select.get("component").getAsString(), item);
            assertPlain(select.getAsJsonObject("fallback"), plain(item));
            assertEquals(16, select.getAsJsonArray("cases").size(), item);
            if (SPRITES.containsKey(item)) {
                JsonObject model = read(GENERATED, "models/" + dyed(item));
                assertEquals("minecraft:item/generated", model.get("parent").getAsString());
                JsonObject layers = model.getAsJsonObject("textures");
                assertEquals(MOD + "item/" + SPRITES.get(item), layers.get("layer0").getAsString());
                assertEquals(MOD + flatMask(item), layers.get("layer1").getAsString());
            }
        }
    }

    @Test
    void noDefinitionHasACaseForNoDye() throws IOException {
        Set<String> dyes = new HashSet<>();
        for (DyeColor dye : DyeColor.VALUES) {
            dyes.add(dye.getSerializedName());
        }
        for (String item : ITEMS) {
            Set<String> remaining = new HashSet<>(dyes);
            for (JsonElement entry : definition(item).getAsJsonArray("cases")) {
                String name = entry.getAsJsonObject().get("when").getAsString();
                assertTrue(remaining.remove(name), item + " unexpected or repeated dye " + name);
            }
            assertTrue(remaining.isEmpty(), item + " missing " + remaining);
        }
    }

    private static JsonArray tints(String item, JsonObject entry) {
        JsonObject model = entry.getAsJsonObject("model");
        if (!SPRITES.containsKey(item) && !item.equals("basic_generator")) {
            assertEquals("minecraft:composite", model.get("type").getAsString(), item);
            JsonArray parts = model.getAsJsonArray("models");
            assertEquals(2, parts.size(), item);
            assertPlain(parts.get(0).getAsJsonObject(), plain(item));
            model = parts.get(1).getAsJsonObject();
        }
        assertEquals("minecraft:model", model.get("type").getAsString(), item);
        assertEquals(MOD + dyed(item), model.get("model").getAsString(), item);
        JsonArray tints = model.getAsJsonArray("tints");
        assertEquals(SPRITES.containsKey(item) ? 2 : 1, tints.size(), item);
        return tints;
    }

    @Test
    void the16TintsOfABodyItemAreTheBodyTintsOfThe16Dyes() throws IOException {
        for (String item : ITEMS) {
            JsonArray cases = definition(item).getAsJsonArray("cases");
            assertEquals(16, cases.size(), item);
            for (JsonElement element : cases) {
                JsonObject entry = element.getAsJsonObject();
                String name = entry.get("when").getAsString();
                DyeColor dye = DyeColor.byName(name, null);
                assertNotNull(dye, name);
                JsonArray tints = tints(item, entry);
                if (SPRITES.containsKey(item)) {
                    assertEquals(-1, tints.get(0).getAsJsonObject().get("value").getAsInt(), item);
                }
                // The powered body uses the full diffuse colour.
                int actual = tints.get(tints.size() - 1).getAsJsonObject().get("value").getAsInt();
                assertEquals(dye.getTextureDiffuseColor(), actual, item + " " + name);
            }
        }
    }

    @Test
    void noTintHasAnAlphaBelow255() throws IOException {
        for (String item : ITEMS) {
            JsonArray cases = definition(item).getAsJsonArray("cases");
            assertEquals(16, cases.size(), item);
            for (JsonElement entry : cases) {
                for (JsonElement element : tints(item, entry.getAsJsonObject())) {
                    JsonObject tint = element.getAsJsonObject();
                    assertEquals("minecraft:constant", tint.get("type").getAsString(), item);
                    assertEquals(255, tint.get("value").getAsInt() >>> 24, item);
                }
            }
        }
    }

    @Test
    void theAssembledGeneratorTakesNoDye() throws IOException {
        assertPlain(definition("advanced_generator"), "item/advanced_generator");
        assertFalse(Files.exists(ASSETS.resolve("models/item/advanced_generator_dye.json")));
    }

    @Test
    void theAssembledAndMaxUpgradedDefinitionsHaveNoSelect() throws IOException {
        for (String machine : List.of("sequencer", "processor", "incubator", "egg_printer")) {
            JsonObject base = definition(machine + "_base");
            assertEquals("minecraft:select", base.get("type").getAsString(), machine);
        }
        for (String suffix : List.of("_assembled", "_max_upgraded")) {
            assertPlain(definition("sequencer" + suffix), "item/sequencer" + suffix);
            assertPlain(definition("processor" + suffix), "item/processor" + suffix);
            assertPlain(definition("incubator" + suffix), "item/incubator");
            assertPlain(definition("egg_printer" + suffix), "item/egg_printer");
        }
    }

    @Test
    void thePlainModelsAreUnchanged() throws IOException, NoSuchAlgorithmException {
        Map<String, String> hashes =
                Map.of(
                        "sequencer_base",
                        "fec2d0994ae366496c6aade2651fee99381a02129ea15896a53e80abe662c8ee",
                        "incubator_base",
                        "925a1edf312ef49e23c5ec0e6f929ae4dba0c6877e50c28abedf71dad73c2699",
                        "incubator_lid",
                        "671da2635a5ec5a7da297d92601404091cdefc14ef217cd334c6b4decaa65bbd",
                        "processor_base",
                        "9088b6af76faccd3fa8f34668f1e33e435923dcc4358acd2c68e0f28696d1a74",
                        "egg_printer_base",
                        "e79f9a9bf7df6488dbb3eeefe68b2089e03aed1cb0b6b35abea14657f99d0e1f",
                        "egg_printer_body",
                        "d975754255420ff1958cbbfb332644857bcf45c378e6c6e72a4d7c973c8b0cb5",
                        "advanced_generator",
                        "1f7a25a1c7407f555d21af9765a4f3f7a10f42ef249d1ceea51f9795d6b34ce7",
                        "basic_generator",
                        "2b6ef6da236efdfd33c56d371cf96bcf271417fa759863a991df55dc3f75dca2");
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        for (String item : hashes.keySet()) {
            JsonObject definition = definition(item);
            JsonObject fallback =
                    switch (definition.get("type").getAsString()) {
                        case "minecraft:select" -> definition.getAsJsonObject("fallback");
                        case "minecraft:composite" ->
                                definition.getAsJsonArray("models").get(0).getAsJsonObject();
                        default -> definition;
                    };
            assertNotNull(fallback, item);
            String path = fallback.get("model").getAsString();
            assertEquals(MOD + plain(item), path, item);
            Path root = SPRITES.containsKey(item) ? GENERATED : ASSETS;
            Path file = root.resolve("models/" + path.substring(MOD.length()) + ".json");
            String hash = HexFormat.of().formatHex(digest.digest(Files.readAllBytes(file)));
            assertEquals(hashes.get(item), hash, item);
        }
    }

    private static BufferedImage image(String texture) throws IOException {
        return ImageIO.read(ASSETS.resolve("textures/" + texture + ".png").toFile());
    }

    @Test
    void eachDyeModelOfA3dItemHasOnlyFacesWithMaskPixelsATintIndexAndAForcedTranslucentMask()
            throws IOException {
        for (String item : OVERLAYS.keySet()) {
            String maskPath = "block/" + OVERLAYS.get(item);
            BufferedImage mask = image(maskPath);
            String part = item.substring(0, item.lastIndexOf('_'));
            JsonObject source = read(ASSETS, "models/item/" + part);
            JsonObject overlay = read(ASSETS, "models/item/" + item);
            JsonObject texture = overlay.getAsJsonObject("textures").getAsJsonObject("texture");
            assertEquals(MOD + maskPath, texture.get("sprite").getAsString(), item);
            assertTrue(texture.get("force_translucent").getAsBoolean(), item);
            assertEquals(source.get("parent"), overlay.get("parent"), item);
            assertEquals(source.get("display"), overlay.get("display"), item);
            assertEquals(source.get("ambientocclusion"), overlay.get("ambientocclusion"), item);

            JsonArray expected = new JsonArray();
            for (JsonElement element : source.getAsJsonArray("elements")) {
                JsonObject faces = element.getAsJsonObject().getAsJsonObject("faces");
                faces.asMap().values().removeIf(face -> !hasPaint(face.getAsJsonObject(), mask));
                for (JsonElement face : faces.asMap().values()) {
                    face.getAsJsonObject().addProperty("tintindex", 0);
                }
                if (faces.size() > 0) {
                    expected.add(element);
                }
            }
            assertFalse(expected.isEmpty(), item);
            assertEquals(expected, overlay.getAsJsonArray("elements"), item);
        }
    }

    private static boolean hasPaint(JsonObject face, BufferedImage mask) {
        JsonArray uv = face.getAsJsonArray("uv");
        int scale = mask.getWidth() / 16;
        int u = (int) (uv.get(0).getAsDouble() * scale);
        int v = (int) (uv.get(1).getAsDouble() * scale);
        int endU = (int) (uv.get(2).getAsDouble() * scale);
        int endV = (int) (uv.get(3).getAsDouble() * scale);
        for (int y = Math.min(v, endV); y < Math.max(v, endV); y++) {
            for (int x = Math.min(u, endU); x < Math.max(u, endU); x++) {
                if ((mask.getRGB(x, y) >>> 24) != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void eachFlatMaskIs16By16GreyWithAlpha0Or255OnlyOnItsNamedColours() throws IOException {
        assertMask("sequencer_base", Map.of(0x41bbd7, 255));
        assertMask(
                "incubator_base",
                Map.of(0x51484a, 243, 0x43383c, 228, 0x5b5556, 255, 0x2b2126, 205, 0x181016, 187));
        assertMask(
                "incubator_lid",
                Map.of(0xc2dce1, 213, 0xffffff, 255, 0xa3a2b6, 165, 0xbbbbc4, 188, 0x828196, 132));
    }

    private static void assertMask(String item, Map<Integer, Integer> shades) throws IOException {
        BufferedImage source = image("item/" + SPRITES.get(item));
        BufferedImage mask = image(flatMask(item));
        assertEquals(16, mask.getWidth());
        assertEquals(16, mask.getHeight());
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int pixel = source.getRGB(x, y);
                int grey = shades.getOrDefault(pixel & 0xffffff, 0);
                int expected = grey == 0 || (pixel >>> 24) == 0 ? 0 : 0xff000000 | grey * 0x010101;
                assertEquals(expected, mask.getRGB(x, y), item + " at " + x + ", " + y);
            }
        }
    }

    @Test
    void theSequencerMaskHasExactlyThe10StripePixels() throws IOException {
        assertEquals(10, paintedPixels("sequencer_base"));
    }

    @Test
    void theLidMaskHasExactlyThe42PixelsOfItsFiveColours() throws IOException {
        assertEquals(42, paintedPixels("incubator_lid"));
    }

    private static int paintedPixels(String item) throws IOException {
        BufferedImage mask = image(flatMask(item));
        int count = 0;
        for (int y = 0; y < mask.getHeight(); y++) {
            for (int x = 0; x < mask.getWidth(); x++) {
                if ((mask.getRGB(x, y) >>> 24) == 255) {
                    count++;
                }
            }
        }
        return count;
    }

    @Test
    void theGlassItemMaskHasAlpha77WhereTheGlassMaskHas255() throws IOException {
        BufferedImage glass = image("block/egg_printer_glass_mask");
        BufferedImage item = image("block/egg_printer_glass_item_mask");
        BufferedImage printer = image("block/egg_printer");
        assertEquals(glass.getWidth(), item.getWidth());
        assertEquals(glass.getHeight(), item.getHeight());
        int window = 0;
        for (int y = 0; y < glass.getHeight(); y++) {
            for (int x = 0; x < glass.getWidth(); x++) {
                int pixel = glass.getRGB(x, y);
                if ((pixel >>> 24) == 255) {
                    assertEquals(0, printer.getRGB(x, y) >>> 24);
                    pixel = (77 << 24) | (pixel & 0xffffff);
                    window++;
                }
                assertEquals(pixel, item.getRGB(x, y), x + ", " + y);
            }
        }
        assertEquals(420, window);
    }
}
