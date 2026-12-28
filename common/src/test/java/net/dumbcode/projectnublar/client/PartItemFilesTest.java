package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.machine.MachinePart;
import net.minecraft.world.item.DyeColor;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Each part item shows the dye that it carries, and only a part with paint can show one. */
final class PartItemFilesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final Path GENERATED =
            RepositoryFiles.resolve(Path.of("common/src/generated/resources/assets/projectnublar"));
    private static final String MOD = "projectnublar:";
    private static final String BODY = MOD + "body_dye";
    private static final String GLASS = MOD + "glass_dye";
    private static final int OPAQUE = 255;

    /** The part items by paint, from the machines' own definitions. */
    private static final List<String> painted = new ArrayList<>();

    private static final List<String> plain = new ArrayList<>();

    @BeforeAll
    static void sortTheParts() {
        TestBootstrap.ensure();
        for (var machine :
                List.of(
                        ProcessorMachine.DEFINITION,
                        SequencerMachine.DEFINITION,
                        EggPrinterMachine.DEFINITION,
                        IncubatorMachine.DEFINITION)) {
            for (MachinePart part : machine.parts()) {
                (part.painted() ? painted : plain).add(machine.name() + "_" + part.name());
            }
        }
        for (String part :
                List.of("chassis", "housing", "power_rack", "breaker_unit", "control_console")) {
            painted.add("advanced_generator_" + part);
        }
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private static JsonObject definition(String item) throws IOException {
        return read(GENERATED.resolve("items/" + item + ".json")).getAsJsonObject("model");
    }

    private static JsonObject model(String id) throws IOException {
        String file = "models/" + id.substring(MOD.length()) + ".json";
        Path written = ASSETS.resolve(file);
        return read(Files.exists(written) ? written : GENERATED.resolve(file));
    }

    /** Returns the part of a definition that chooses by this component, or null for none. */
    private static @Nullable JsonObject select(JsonObject definition, String component) {
        return switch (definition.get("type").getAsString()) {
            case "minecraft:select" ->
                    component.equals(definition.get("component").getAsString()) ? definition : null;
            case "minecraft:composite" -> {
                for (var entry : definition.getAsJsonArray("models")) {
                    JsonObject found = select(entry.getAsJsonObject(), component);
                    if (found != null) {
                        yield found;
                    }
                }
                yield null;
            }
            default -> null;
        };
    }

    /** Returns the model with the mask in one case: alone, or over the plain model. */
    private static JsonObject tinted(JsonObject model) {
        if (model.get("type").getAsString().equals("minecraft:composite")) {
            JsonArray layers = model.getAsJsonArray("models");
            assertEquals(2, layers.size());
            return layers.get(1).getAsJsonObject();
        }
        return model;
    }

    /** Checks the 16 cases of a choice and returns the ids of the mask textures that they use. */
    private static Set<String> masks(String item, JsonObject select) throws IOException {
        Set<String> masks = new HashSet<>();
        Set<DyeColor> dyes = new HashSet<>();
        for (var entry : select.getAsJsonArray("cases")) {
            JsonObject choice = entry.getAsJsonObject();
            DyeColor dye = DyeColor.byName(choice.get("when").getAsString(), null);
            assertNotNull(dye, item);
            dyes.add(dye);
            JsonObject layer = tinted(choice.getAsJsonObject("model"));
            JsonArray tints = layer.getAsJsonArray("tints");
            int tint = tints.get(tints.size() - 1).getAsJsonObject().get("value").getAsInt();
            assertEquals(MachineDyeTint.bodyTint(dye, false, 1.0F), tint, item + " " + dye);
            for (var texture :
                    model(layer.get("model").getAsString())
                            .getAsJsonObject("textures")
                            .asMap()
                            .values()) {
                String sprite =
                        texture.isJsonObject()
                                ? texture.getAsJsonObject().get("sprite").getAsString()
                                : texture.getAsString();
                if (sprite.endsWith("_mask")) {
                    masks.add(sprite);
                }
            }
        }
        assertEquals(DyeColor.VALUES.size(), dyes.size(), item);
        return masks;
    }

    private static BufferedImage image(String sprite) throws IOException {
        String path = sprite.substring(MOD.length());
        return ImageIO.read(ASSETS.resolve("textures/" + path + ".png").toFile());
    }

    private static int solidPixels(BufferedImage image) {
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                count += image.getRGB(x, y) >>> 24 == OPAQUE ? 1 : 0;
            }
        }
        return count;
    }

    @Test
    void eachPaintedPartItemHasATintedLayerAndItsMaskFile() throws IOException {
        assertEquals(16, painted.size());
        for (String item : painted) {
            JsonObject select = select(definition(item), BODY);
            assertNotNull(select, item + " shows no body dye");
            Set<String> masks = masks(item, select);
            assertEquals(1, masks.size(), item + " masks " + masks);
            String mask = masks.iterator().next();
            assertTrue(mask.endsWith("_dye_mask"), mask);
            assertTrue(solidPixels(image(mask)) > 0, mask + " paints nothing");
        }
    }

    @Test
    void noPartItemWithoutPaintHasATintedLayer() throws IOException {
        assertEquals(6, plain.size());
        for (String item : plain) {
            assertFalse(definition(item).toString().contains("_dye"), item);
        }
    }

    @Test
    void thePaintAndTheGlassOfAPartShowApart() throws IOException {
        for (String item : List.of("egg_printer_body", "incubator_lid")) {
            JsonArray layers = definition(item).getAsJsonArray("models");
            assertEquals(3, layers.size(), item);
            assertEquals(
                    MOD + "item/" + item,
                    layers.get(0).getAsJsonObject().get("model").getAsString());
            List<String> components = List.of(BODY, GLASS);
            for (int i = 0; i < components.size(); i++) {
                JsonObject layer = layers.get(i + 1).getAsJsonObject();
                assertEquals(components.get(i), layer.get("component").getAsString(), item);
                String without = layer.getAsJsonObject("fallback").get("type").getAsString();
                assertEquals("minecraft:empty", without, item);
                assertEquals(1, masks(item, layer).size(), item);
            }
        }
        for (String item : painted) {
            boolean glass = select(definition(item), GLASS) != null;
            assertEquals(Set.of("egg_printer_body", "incubator_lid").contains(item), glass, item);
        }
    }

    @Test
    void aFlatMaskIsGreyAndPaintsOnlyItsOwnPicture() throws IOException {
        // The numbers of pixels are those of the tool. Another number is another picture.
        checkFlat("sequencer_door", 32);
        checkFlat("sequencer_computer", 28);
        checkFlat("incubator_lid", 26);
        checkFlat("incubator_arm_base", 67);
        // The lamp cap of the lid is above its glass, so the two dyes share no pixel.
        BufferedImage cap = image(MOD + "item/incubator_lid_dye_mask");
        BufferedImage dome = image(MOD + "item/incubator_lid_glass_mask");
        for (int y = 0; y < cap.getHeight(); y++) {
            for (int x = 0; x < cap.getWidth(); x++) {
                assertTrue(cap.getRGB(x, y) >>> 24 == 0 || dome.getRGB(x, y) >>> 24 == 0);
            }
        }
    }

    private static void checkFlat(String item, int painted) throws IOException {
        BufferedImage picture = image(MOD + "item/" + item);
        BufferedImage mask = image(MOD + "item/" + item + "_dye_mask");
        assertEquals(painted, solidPixels(mask), item);
        for (int y = 0; y < mask.getHeight(); y++) {
            for (int x = 0; x < mask.getWidth(); x++) {
                int pixel = mask.getRGB(x, y);
                if (pixel >>> 24 == 0) {
                    continue;
                }
                assertEquals(OPAQUE, pixel >>> 24, item);
                assertEquals(0xff000000 | (pixel & 255) * 0x010101, pixel, item + " is no grey");
                assertEquals(OPAQUE, picture.getRGB(x, y) >>> 24, item + " paints the air");
            }
        }
    }
}
