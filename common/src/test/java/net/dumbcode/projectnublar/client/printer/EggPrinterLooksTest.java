package net.dumbcode.projectnublar.client.printer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

final class EggPrinterLooksTest {
    static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final String PREFIX = "projectnublar:block/egg_printer_";
    private static final List<String> SHADES =
            List.of("light_orange", "dark_amber", "bright_green", "royal_blue");
    private final List<DyeColor> bodies =
            List.of(DyeColor.RED, DyeColor.YELLOW, DyeColor.GREEN, DyeColor.LIGHT_BLUE);

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void theRendererNamesFilesThatExist() {
        checkFile("dark", EggPrinterRenderer.LOOK.darkTexture());
        checkFile("glow", EggPrinterRenderer.LOOK.glowMask());
        checkFile("lights_off", EggPrinterRenderer.LIGHTS_OFF);
        checkFile("dye_mask", EggPrinterRenderer.DYE_MASK);
        checkFile("glass_mask", EggPrinterRenderer.GLASS_MASK);
    }

    private static void checkFile(String suffix, Identifier file) {
        assertEquals(
                "projectnublar:textures/block/egg_printer_" + suffix + ".png", file.toString());
        assertFileExists(file);
    }

    static void assertFileExists(Identifier file) {
        assertTrue(Files.isRegularFile(ASSETS.resolve(file.getPath())), file.toString());
    }

    @Test
    void theRendererPairsEachShadeWithItsLitAndDarkOverlaysAndGlow() throws IOException {
        var textures = idle(false).getAsJsonObject("textures");
        assertEquals(PREFIX + "glow", textures.get("glow").getAsString());
        assertEquals(
                sprite(EggPrinterRenderer.LOOK.glowMask()), textures.get("glow").getAsString());
        assertFalse(textures.toString().contains("egg_printer_glow_"));
        var unlit = idle(true).getAsJsonObject("textures");
        assertFalse(unlit.toString().contains("egg_printer_glow_"));

        for (int i = 0; i < bodies.size(); i++) {
            DyeColor body = bodies.get(i);
            String shade = SHADES.get(i);
            assertEquals(PREFIX + "glow_" + shade, sprite(EggPrinterShades.glowMask(body)));
            for (boolean dark : List.of(false, true)) {
                var overlays = EggPrinterShades.overlays(body, dark);
                assertEquals(1, overlays.size());
                String expected = PREFIX + "shade_" + shade + (dark ? "_dark" : "");
                assertEquals(expected, sprite(overlays.getFirst()));
            }
        }
    }

    @Test
    void eachBodyGetsItsOwnColourAndOnlyItsMatchingShadeUnderTheGlass() {
        var glass = new MachineDye(null, DyeColor.RED);
        assertEquals(0, EggPrinterRenderer.bodyColour(glass.body(), false));
        assertEquals(0, EggPrinterRenderer.windowColour(MachineDye.NONE));
        for (DyeColor body : DyeColor.VALUES) {
            var dye = new MachineDye(body, DyeColor.RED);
            int colour = ARGB.opaque(body.getTextureDiffuseColor());
            assertEquals(colour, EggPrinterRenderer.bodyColour(body, false));
            assertEquals(ARGB.scaleRGB(colour, 0.835F), EggPrinterRenderer.bodyColour(body, true));
            assertEquals(
                    ARGB.color(77, DyeColor.RED.getTextureDiffuseColor()),
                    EggPrinterRenderer.windowColour(dye));
            int index = body == DyeColor.CYAN ? 3 : bodies.indexOf(body);
            for (boolean dark : List.of(false, true)) {
                var overlays = EggPrinterShades.overlays(body, dark);
                assertEquals(index < 0 ? 0 : 1, overlays.size());
                if (index >= 0) {
                    String suffix = SHADES.get(index) + (dark ? "_dark" : "");
                    assertEquals(PREFIX + "shade_" + suffix, sprite(overlays.getFirst()));
                }
            }
        }
    }

    private static String sprite(Identifier file) {
        String path = file.getPath();
        return file.getNamespace() + ":" + path.substring("textures/".length(), path.length() - 4);
    }

    private static JsonObject idle(boolean dark) throws IOException {
        String name = dark ? "egg_printer_idle_unlit" : "egg_printer_idle";
        var path = ASSETS.resolve("models/block/" + name + ".json");
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
