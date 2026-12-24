package net.dumbcode.projectnublar.client;

import static net.dumbcode.projectnublar.client.EggPrinterIdleModelTest.layer;
import static net.dumbcode.projectnublar.client.EggPrinterIdleModelTest.models;
import static net.dumbcode.projectnublar.client.EggPrinterIdleModelTest.number;
import static net.dumbcode.projectnublar.client.EggPrinterIdleModelTest.printerTexture;
import static net.dumbcode.projectnublar.client.EggPrinterIdleModelTest.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.client.machine.MachineDyeTint;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.machine.rule.MachineDyeCache;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The section mesh needs no translucent tint to hide a face. */
final class IdleModelTintTest {
    private static final Path GENERATED =
            RepositoryFiles.resolve(Path.of("common/src/generated/resources/assets/projectnublar"));

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void noIdleModelHasAMaskFaceATintIndexOrAGhostEgg() throws IOException {
        for (String machine : List.of("sequencer", "egg_printer")) {
            for (String suffix : List.of("_idle", "_idle_unlit")) {
                var model = read("models/block/" + machine + suffix);
                assertPlain(model, Set.of("#texture", "#glow"));
                var textures = model.getAsJsonObject("textures");
                assertEquals(
                        suffix.equals("_idle")
                                ? Set.of("texture", "particle", "glow")
                                : Set.of("texture", "particle"),
                        textures.keySet());
                assertFalse(model.toString().contains("ghost"));
                for (var texture : textures.entrySet()) {
                    assertTrue(texture.getValue().isJsonPrimitive(), texture::getKey);
                }
            }
        }
    }

    private static void assertPlain(JsonObject model, Set<String> slots) {
        for (var element : model.getAsJsonArray("elements")) {
            for (var entry : element.getAsJsonObject().getAsJsonObject("faces").entrySet()) {
                var face = entry.getValue().getAsJsonObject();
                assertTrue(slots.contains(face.get("texture").getAsString()), face::toString);
                assertFalse(face.has("tintindex"), face::toString);
            }
        }
    }

    private static JsonObject generatorStates() throws IOException {
        String json = Files.readString(GENERATED.resolve("blockstates/basic_generator.json"));
        return JsonParser.parseString(json).getAsJsonObject().getAsJsonObject("variants");
    }

    @Test
    void eachBlockStateNamesAModelThatExists() throws IOException {
        for (var states :
                List.of(
                        read("blockstates/egg_printer").getAsJsonObject("variants"),
                        read("blockstates/sequencer").getAsJsonObject("variants"),
                        generatorStates())) {
            for (var variant : states.entrySet()) {
                String id = variant.getValue().getAsJsonObject().get("model").getAsString();
                assertTrue(id.startsWith("projectnublar:block/"), id);
                read("models/" + id.substring("projectnublar:".length()));
            }
        }
        assertEquals(16, generatorStates().size());
    }

    @Test
    void theBasicGeneratorTintIsOpaqueForAnUnknownDyeAndThe16Dyes() {
        var cache = new MachineDyeCache();
        var tint = MachineDyeTint.body(cache);
        var state = Blocks.STONE.defaultBlockState();
        assertEquals(-1, tint.color(state));
        assertEquals(-1, tint.colorInWorld(state, null, BlockPos.ZERO));
        assertEquals(16, DyeColor.VALUES.size());
        for (var colour : DyeColor.VALUES) {
            cache.put(BlockPos.ZERO, new MachineDye(colour, null));
            int actual = tint.colorInWorld(state, null, BlockPos.ZERO);
            assertEquals(255, ARGB.alpha(actual));
            assertEquals(ARGB.opaque(colour.getTextureDiffuseColor()), actual);
        }
    }

    @Test
    void anUndyedBasicGeneratorShowsTheModelWithNoMaskFace() throws IOException {
        int plain = 0;
        for (var variant : generatorStates().entrySet()) {
            if (variant.getKey().contains("dyed=false")) {
                assertEquals(
                        "projectnublar:block/basic_generator",
                        variant.getValue().getAsJsonObject().get("model").getAsString());
                plain++;
            }
        }
        assertEquals(8, plain);
        assertPlain(read("models/block/basic_generator"), Set.of("#texture"));
        var masks = layer(read("models/block/basic_generator_dyeable"), "#dye");
        assertFalse(masks.isEmpty());
        for (var mask : masks) {
            for (var face : mask.getAsJsonObject("faces").entrySet()) {
                assertEquals(0, face.getValue().getAsJsonObject().get("tintindex").getAsInt());
            }
        }
    }

    @Test
    void theRearHandlesHaveOneShadeInBothModels() throws IOException {
        var body = EggPrinterIdleModelTest.bones().get("Body");
        for (var model : models()) {
            var texture = printerTexture(model);
            samePixels(texture, body.get(2), "west", faces(model, "Body 2"));
            samePixels(texture, body.get(3), "east", faces(model, "Body 3"));

            var left = faces(model, "Body 16");
            var right = faces(model, "Body 17");
            for (String side : List.of("north", "south", "east", "west", "up", "down")) {
                String other =
                        switch (side) {
                            case "west" -> "east";
                            case "east" -> "west";
                            default -> side;
                        };
                samePixels(texture, body.get(16), side, left);
                samePixels(texture, body.get(17), other, right);
                // Sample the same strip on the atlas, including at lower mip levels.
                var a = left.getAsJsonObject(side);
                var b = right.getAsJsonObject(other);
                assertEquals(number(a, "uv", 0), number(b, "uv", 2), 0.0001);
                assertEquals(number(a, "uv", 2), number(b, "uv", 0), 0.0001);
                assertEquals(number(a, "uv", 1), number(b, "uv", 1), 0.0001);
                assertEquals(number(a, "uv", 3), number(b, "uv", 3), 0.0001);
            }
        }
    }

    private static void samePixels(
            BufferedImage texture, JsonObject cube, String side, JsonObject faces) {
        var geo = cube.getAsJsonObject("uv").getAsJsonObject(side);
        int u = (int) number(geo, "uv", 0);
        int v = (int) number(geo, "uv", 1);
        int w = (int) number(geo, "uv_size", 0);
        int h = (int) number(geo, "uv_size", 1);
        var face = faces.getAsJsonObject(side);
        int left = (int) (number(face, "uv", 0) * 8);
        int top = (int) (number(face, "uv", 1) * 8);
        int right = (int) (number(face, "uv", 2) * 8);
        int bottom = (int) (number(face, "uv", 3) * 8);
        assertEquals(w, Math.abs(right - left));
        assertEquals(Math.abs(h), Math.abs(bottom - top));
        // The block model turns the top and bottom texture rectangles through 180 degrees.
        boolean turn = side.equals("up") || side.equals("down");
        for (int y = 0; y < Math.abs(h); y++) {
            int fromY = turn ? texel(v + h, v, y) : texel(v, v + h, y);
            for (int x = 0; x < w; x++) {
                int fromX = turn ? u + w - 1 - x : u + x;
                assertEquals(
                        texture.getRGB(fromX, fromY),
                        texture.getRGB(texel(left, right, x), texel(top, bottom, y)));
            }
        }
    }

    private static int texel(int start, int end, int index) {
        return start < end ? start + index : start - 1 - index;
    }

    @Test
    void clearPaneEdgesAndRailBacksCannotPickUpDarkNeighboursInMipmaps() throws IOException {
        for (var model : models()) {
            assertEquals(Set.of("north"), faces(model, "Door 4").keySet());
            assertEquals(Set.of("up"), faces(model, "Door 6").keySet());
            assertEquals(Set.of("up"), faces(model, "Door 8").keySet());
            assertEquals(Set.of("up"), faces(model, "rail 0").keySet());
        }
    }

    @Test
    void theClosedDoorHasNoBuriedRoofEdgeAndSamplesTheSameBlueStrip() throws IOException {
        for (String suffix : List.of("", "_unlit")) {
            var model = read("models/block/sequencer_idle" + suffix);
            var roof = faces(model, "mainBody 2");
            assertFalse(roof.has("north"));
            for (String wall : List.of("mainBody 0", "mainBody 1", "mainBody 4")) {
                assertFalse(faces(model, wall).has("up"));
            }
            var top = faces(model, "Door 0").getAsJsonObject("up");
            assertEquals(JsonParser.parseString("[4,6,2,5.75]"), top.get("uv"));
            String name = suffix.isEmpty() ? "sequencer" : "sequencer_dark";
            var path = Path.of("common/src/main/resources/assets/projectnublar/textures/block");
            var image = ImageIO.read(RepositoryFiles.resolve(path.resolve(name + ".png")).toFile());
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 2; y++) {
                    assertEquals(image.getRGB(93 + x, 67 + y), image.getRGB(16 + x, 46 + y));
                }
            }
        }
    }

    private static JsonObject faces(JsonObject model, String name) {
        for (var element : layer(model, "#texture")) {
            if (name.equals(element.get("name").getAsString())) {
                return element.getAsJsonObject("faces");
            }
        }
        throw new AssertionError("Missing " + name);
    }
}
