package net.dumbcode.projectnublar.client.printer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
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
    void theRendererAndTheIdleModelsNameTheSameBodyGlassAndOverlayFiles() throws IOException {
        for (boolean dark : List.of(false, true)) {
            var textures = tintedSprites(idle(dark));
            assertEquals(6, textures.size());
            assertEquals(sprite(EggPrinterRenderer.DYE_MASK), textures.get(0));
            assertEquals(sprite(EggPrinterRenderer.GLASS_MASK), textures.get(1));
            for (int i = 0; i < bodies.size(); i++) {
                var overlay = EggPrinterShades.overlays(bodies.get(i), dark).getFirst();
                assertEquals(sprite(overlay), textures.get(i + 2));
            }
        }
    }

    @Test
    void theShadeGlowMasksAreTheRenderersAloneAndFitTheIdleModelsOverlays() throws IOException {
        var lit = idle(false);
        var dark = idle(true);
        var textures = lit.getAsJsonObject("textures");
        assertEquals(PREFIX + "glow", textures.get("glow").getAsString());
        assertEquals(
                sprite(EggPrinterRenderer.LOOK.glowMask()), textures.get("glow").getAsString());
        var tinted = tintedSprites(lit);
        for (int i = 0; i < bodies.size(); i++) {
            String shade = SHADES.get(i);
            String glow = sprite(EggPrinterShades.glowMask(bodies.get(i)));
            assertEquals(PREFIX + "glow_" + shade, glow);
            assertEquals(PREFIX + "shade_" + shade, tinted.get(i + 2));
        }
        assertFalse(textures.toString().contains("egg_printer_glow_"));
        assertFalse(dark.getAsJsonObject("textures").toString().contains("egg_printer_glow_"));
    }

    @Test
    void theSixTintsAreInTheOrderOfTheIdleModelsTintIndices() {
        var cache = new MachineDyeCache();
        var tints = EggPrinterRenderer.idleTints(cache);
        var unlit = state(false);
        var lit = state(true);
        var pos = BlockPos.ZERO;
        assertEquals(6, tints.size());
        assertEquals(Set.of(MachineBlock.POWERED), tints.getFirst().relevantProperties());
        for (var tint : tints) {
            assertEquals(0, tint.colorInWorld(lit, null, pos));
        }

        for (DyeColor body : DyeColor.VALUES) {
            cache.put(pos, new MachineDye(body, DyeColor.RED));
            int colour = ARGB.opaque(body.getTextureDiffuseColor());
            assertEquals(colour, tints.getFirst().colorInWorld(lit, null, pos));
            assertEquals(
                    ARGB.scaleRGB(colour, 0.835F), tints.getFirst().colorInWorld(unlit, null, pos));
            for (var state : List.of(lit, unlit)) {
                assertEquals(
                        ARGB.color(77, DyeColor.RED.getTextureDiffuseColor()),
                        tints.get(1).colorInWorld(state, null, pos));
                for (int i = 0; i < bodies.size(); i++) {
                    boolean visible = body == bodies.get(i) || i == 3 && body == DyeColor.CYAN;
                    assertEquals(visible ? -1 : 0, tints.get(i + 2).colorInWorld(state, null, pos));
                }
            }
        }
    }

    private static BlockState state(boolean powered) {
        // StateHolder compares properties by identity. Vanilla's powered property is distinct.
        return new BlockState(
                Blocks.STONE, new Property<?>[] {MachineBlock.POWERED}, new Boolean[] {powered});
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

    private static Map<Integer, String> tintedSprites(JsonObject model) {
        Map<Integer, String> result = new HashMap<>();
        var textures = model.getAsJsonObject("textures");
        for (var element : model.getAsJsonArray("elements")) {
            for (var entry : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                var face = entry.getValue().getAsJsonObject();
                if (face.has("tintindex")) {
                    int index = face.get("tintindex").getAsInt();
                    String slot = face.get("texture").getAsString().substring(1);
                    String sprite = textures.getAsJsonObject(slot).get("sprite").getAsString();
                    result.putIfAbsent(index, sprite);
                    assertEquals(sprite, result.get(index), "mixed sprites at tint " + index);
                }
            }
        }
        return result;
    }
}
