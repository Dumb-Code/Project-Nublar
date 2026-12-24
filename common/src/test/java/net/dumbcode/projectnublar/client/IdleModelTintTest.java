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
import java.util.HashSet;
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
    void theRearHandlesKeepTheirPixelsAndHaveGreyNeighbours() throws IOException {
        var body = EggPrinterIdleModelTest.bones().get("Body");
        var glow = texture("egg_printer_glow");
        for (var model : models()) {
            var texture = printerTexture(model);
            var base =
                    model.getAsJsonObject("textures").has("glow")
                            ? texture("egg_printer_lights_off")
                            : texture;
            var mip = halfSize(texture);
            assertFalse(model.get("ambientocclusion").getAsBoolean());
            samePixels(base, texture, glow, body.get(2), "west", faces(model, "Body 2"));
            samePixels(base, texture, glow, body.get(3), "east", faces(model, "Body 3"));

            // The original north face has all three handle greys.
            var greys = colours(base, 40, 79, 2, 3);
            assertEquals(3, greys.size());
            var left = handleFaces(model, "Body 16");
            var right = handleFaces(model, "Body 17");
            for (String side : List.of("north", "south", "east", "west", "up", "down")) {
                String other =
                        switch (side) {
                            case "west" -> "east";
                            case "east" -> "west";
                            default -> side;
                        };
                var a = samePixels(base, texture, glow, body.get(16), side, left);
                var b = samePixels(base, texture, glow, body.get(17), other, right);
                // Sample the same strip on the atlas, including at lower mip levels.
                assertEquals(new Uv(a.endU, a.v, a.u, a.endV), b, side);
                checkHandleEdge(texture, mip, a, greys);
            }
        }
    }

    private static JsonObject handleFaces(JsonObject model, String name) {
        var handle = part(model, name);
        assertFalse(handle.has("rotation"));
        assertFalse(handle.has("light_emission"));
        assertTrue(!handle.has("shade") || handle.get("shade").getAsBoolean());
        return handle.getAsJsonObject("faces");
    }

    private static Uv samePixels(
            BufferedImage base,
            BufferedImage texture,
            BufferedImage glow,
            JsonObject cube,
            String side,
            JsonObject faces) {
        var geo = cube.getAsJsonObject("uv").getAsJsonObject(side);
        int u = (int) number(geo, "uv", 0);
        int v = (int) number(geo, "uv", 1);
        int w = (int) number(geo, "uv_size", 0);
        int h = (int) number(geo, "uv_size", 1);
        var face = faces.getAsJsonObject(side);
        assertFalse(face.has("rotation"));
        var uv = Uv.of(face);
        assertEquals(w, Math.abs(uv.endU - uv.u));
        assertEquals(Math.abs(h), Math.abs(uv.endV - uv.v));
        // The block model turns the top and bottom texture rectangles through 180 degrees.
        boolean turn = side.equals("up") || side.equals("down");
        for (int y = 0; y < Math.abs(h); y++) {
            int fromY = turn ? texel(v + h, v, y) : texel(v, v + h, y);
            for (int x = 0; x < w; x++) {
                int fromX = turn ? u + w - 1 - x : u + x;
                assertEquals(0, ARGB.alpha(glow.getRGB(fromX, fromY)));
                assertEquals(
                        base.getRGB(fromX, fromY),
                        texture.getRGB(texel(uv.u, uv.endU, x), texel(uv.v, uv.endV, y)));
            }
        }
        return uv;
    }

    private static void checkHandleEdge(
            BufferedImage image, BufferedImage mip, Uv uv, Set<Integer> greys) {
        int x = Math.min(uv.u, uv.endU);
        int y = Math.min(uv.v, uv.endV);
        int w = Math.abs(uv.endU - uv.u);
        int h = Math.abs(uv.endV - uv.v);
        // The terrain sampler can blend in the next texel even at full size.
        assertTrue(greys.containsAll(colours(image, x - 1, y - 1, w + 2, h + 2)), uv::toString);
        for (int shift : List.of(16, 8, 0)) {
            int difference = 0;
            for (int row = y; row < y + h; row++) {
                for (int column = x; column < x + w; column++) {
                    difference += (image.getRGB(column, row) >> shift) & 255;
                    difference -= (mip.getRGB(column / 2, row / 2) >> shift) & 255;
                }
            }
            assertTrue(Math.abs(difference) <= w * h, "mip 1 mean off by more than 1 " + uv);
        }
    }

    /** Corners in pixels on a 128 by 128 machine texture. */
    private record Uv(int u, int v, int endU, int endV) {
        static Uv of(JsonObject face) {
            return new Uv(pixel(face, 0), pixel(face, 1), pixel(face, 2), pixel(face, 3));
        }

        private static int pixel(JsonObject face, int index) {
            double value = number(face, "uv", index) * 8;
            assertEquals((int) value, value, 0.0001, face::toString);
            return (int) value;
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
            var image = texture(suffix.isEmpty() ? "sequencer" : "sequencer_dark");
            var door = part(model, "Door 0");
            var tops =
                    layer(model, "#texture").stream()
                            .filter(e -> e.get("name").getAsString().startsWith("mainBody 2 top "))
                            .toList();
            var mip = image;
            for (int level = 0; level <= 4; level++) {
                if (level > 0) {
                    mip = halfSize(mip);
                }
                // Each reduced texel must be a blue that the roof itself has at this level.
                var blues = colours(mip, 16 >> level, 48 >> level, 16 >> level, 16 >> level);
                checkTop(door, image, mip, level, blues);
                for (var top : tops) {
                    checkTop(top, image, mip, level, blues);
                }
            }
            assertFalse(tops.isEmpty());
        }
    }

    private static void checkTop(
            JsonObject part,
            BufferedImage image,
            BufferedImage mip,
            int level,
            Set<Integer> blues) {
        String name = part.get("name").getAsString();
        boolean door = name.equals("Door 0");
        var face = part.getAsJsonObject("faces").getAsJsonObject("up");
        int z = (int) number(part, "from", 2);
        int depth = (int) number(part, "to", 2) - z;
        var uv = Uv.of(face);
        int turn = face.has("rotation") ? face.get("rotation").getAsInt() : 0;
        if (turn == 180 || turn == 270) {
            uv = new Uv(uv.endU, uv.endV, uv.u, uv.v);
            turn -= 180;
        }
        assertTrue(turn == 0 || turn == 90);
        assertEquals(turn == 90 ? depth : 16, Math.abs(uv.endU - uv.u));
        assertEquals(turn == 90 ? 16 : depth, Math.abs(uv.endV - uv.v));
        for (int row = 0; row < depth; row++) {
            for (int x = 0; x < 16; x++) {
                int column = texel(uv.u, uv.endU, turn == 90 ? row : x);
                int line = turn == 90 ? texel(uv.endV, uv.v, x) : texel(uv.v, uv.endV, row);
                int colour = mip.getRGB(column >> level, line >> level);
                if (level == 0) {
                    // Both original up faces run backwards along X and Z.
                    int sourceX = (door ? 108 : 31) - x;
                    int sourceY = door ? 68 - row : 67 - (z - 6) - row;
                    assertEquals(image.getRGB(sourceX, sourceY), colour, name);
                } else {
                    assertTrue(
                            blues.contains(colour),
                            name + " mip " + level + " at " + x + "," + row);
                }
            }
        }
    }

    private static BufferedImage texture(String name) throws IOException {
        var path = Path.of("common/src/main/resources/assets/projectnublar/textures/block");
        return ImageIO.read(RepositoryFiles.resolve(path.resolve(name + ".png")).toFile());
    }

    private static Set<Integer> colours(BufferedImage image, int x, int y, int w, int h) {
        Set<Integer> result = new HashSet<>();
        for (int colour : image.getRGB(x, y, w, h, null, 0, w)) {
            result.add(colour);
        }
        return Set.copyOf(result);
    }

    private static BufferedImage halfSize(BufferedImage image) {
        int width = image.getWidth() / 2;
        int height = image.getHeight() / 2;
        var mip = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int u = x * 2;
                int v = y * 2;
                mip.setRGB(
                        x,
                        y,
                        ARGB.meanLinear(
                                image.getRGB(u, v),
                                image.getRGB(u + 1, v),
                                image.getRGB(u, v + 1),
                                image.getRGB(u + 1, v + 1)));
            }
        }
        return mip;
    }

    private static JsonObject faces(JsonObject model, String name) {
        return part(model, name).getAsJsonObject("faces");
    }

    private static JsonObject part(JsonObject model, String name) {
        for (var element : layer(model, "#texture")) {
            if (name.equals(element.get("name").getAsString())) {
                return element;
            }
        }
        throw new AssertionError("Missing " + name);
    }
}
