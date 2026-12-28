package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.RepositoryFiles;
import org.junit.jupiter.api.Test;

/** Checks the shipped eggs using only the mod checkout and the import manifest. */
final class EggAssetFilesTest {
    private static final Path ASSETS =
            RepositoryFiles.resolve(Path.of("common/src/main/resources/assets/projectnublar"));
    private static final Path MANIFEST =
            RepositoryFiles.resolve(Path.of("tools/eggs/egg_manifest.json"));
    private static final List<String> EGGS =
            List.of("round", "normal", "tall_3", "tyrannosaurus", "velociraptor");
    private static final List<String> MODELS =
            List.of("", "_stamp", "_crack_1", "_crack_2", "_broken");
    private static final String CUSTOM_DATA = "minecraft:custom_model_data";
    private static final int SHELL_SIZE = 64;
    private static final int PIXELS_PER_UV = SHELL_SIZE / 16;
    private static final double STAMP_OFFSET = 0.01;

    /** The width of the code in texels: 25 squares and a clear border of 4 on each side. */
    private static final int CODE_WITH_BORDER = 33 * 8;

    private static final double CRACK_OFFSET = 0.02;
    private static final double EPSILON = 1.0E-6;
    private static final int PIECES = 7;

    /** The pieces that hold a part of the code; each has a twin with no code. */
    private static final List<Integer> STAMPED_PIECES = List.of(0, 2, 3, 4);

    // Alpha bytes of the approved style B cracks before the split, in EGGS and stage order.
    private static final String APPROVED_CRACK_MASK =
            "ea791cc08e4474a890b2681236c2001d770e173ba180b812cfc263ef85c54542";
    // The neutral PNGs in the same order, dark then highlight for each stage.
    private static final String APPROVED_CRACK_HASH =
            "36c59a99b6958b2cd44f97108ff1651b7ee6b47666c4b6967d3a2e356081517f";

    @Test
    void everyEggModelHasItsFilesAndTheyMatchTheManifestHashes()
            throws IOException, NoSuchAlgorithmException {
        JsonObject manifest = read(MANIFEST);
        assertEquals(Set.copyOf(EGGS), manifest.keySet());
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        for (String egg : EGGS) {
            Set<String> expected = new HashSet<>();
            for (String suffix : MODELS) {
                expected.add("models/egg/" + egg + suffix + ".json");
            }
            for (String suffix :
                    List.of(
                            "_shell",
                            "_stamp",
                            "_crack_1",
                            "_crack_2",
                            "_inner",
                            "_crack_1_highlight",
                            "_crack_2_highlight")) {
                expected.add("textures/item/egg/" + egg + suffix + ".png");
            }
            for (int i = 0; i < PIECES; i++) {
                String name = egg + "_piece_" + i + ".json";
                expected.add("models/egg/" + name);
                expected.add("items/egg/" + name);
            }
            for (int i : STAMPED_PIECES) {
                expected.add("models/egg/" + egg + "_piece_" + i + "_plain.json");
            }
            expected.add("items/egg/" + egg + ".json");
            expected.add("items/egg/" + egg + "_shell.json");

            JsonObject hashes = manifest.getAsJsonObject(egg).getAsJsonObject("sha256");
            assertEquals(expected, hashes.keySet(), egg);
            for (String file : expected) {
                byte[] hash = digest.digest(Files.readAllBytes(ASSETS.resolve(file)));
                assertEquals(hashes.get(file).getAsString(), HexFormat.of().formatHex(hash), file);
            }
        }
    }

    @Test
    void noShellPixelUnderAFaceIsClear() throws IOException {
        for (String egg : EGGS) {
            Path path = ASSETS.resolve("textures/item/egg/" + egg + "_shell.png");
            BufferedImage shell = ImageIO.read(path.toFile());
            assertEquals(SHELL_SIZE, shell.getWidth(), egg);
            assertEquals(SHELL_SIZE, shell.getHeight(), egg);
            for (JsonElement element : elements(egg)) {
                JsonObject faces = element.getAsJsonObject().getAsJsonObject("faces");
                assertEquals(6, faces.size(), egg);
                for (String side : faces.keySet()) {
                    JsonObject face = faces.getAsJsonObject(side);
                    assertEquals(0, face.get("tintindex").getAsInt(), egg);
                    checkFace(shell, face.getAsJsonArray("uv"), egg + " " + side);
                }
            }
        }
    }

    private static void checkFace(BufferedImage shell, JsonArray uv, String label) {
        int u = pixel(uv, 0);
        int v = pixel(uv, 1);
        int endU = pixel(uv, 2);
        int endV = pixel(uv, 3);
        assertTrue(u != endU && v != endV, label);
        for (int y = Math.min(v, endV); y < Math.max(v, endV); y++) {
            for (int x = Math.min(u, endU); x < Math.max(u, endU); x++) {
                assertEquals(255, shell.getRGB(x, y) >>> 24, label + " at " + x + "," + y);
            }
        }
    }

    private static int pixel(JsonArray uv, int index) {
        return Math.round(uv.get(index).getAsFloat() * PIXELS_PER_UV);
    }

    @Test
    void bothCrackStagesSitOutsideThePrintedStamp() throws IOException {
        for (String egg : EGGS) {
            JsonArray shell = elements(egg);
            for (String suffix : List.of("_crack_1", "_crack_2")) {
                JsonArray cracks = elements(egg + suffix);
                assertEquals(2 * shell.size(), cracks.size(), egg + suffix);
                for (int i = 0; i < shell.size(); i++) {
                    JsonObject base = shell.get(i).getAsJsonObject();
                    JsonObject layer = cracks.get(i).getAsJsonObject();
                    JsonObject highlight = cracks.get(i + shell.size()).getAsJsonObject();
                    assertEquals(layer.get("from"), highlight.get("from"), egg + suffix);
                    assertEquals(layer.get("to"), highlight.get("to"), egg + suffix);
                    for (String edge : List.of("from", "to")) {
                        double offset = edge.equals("from") ? -CRACK_OFFSET : CRACK_OFFSET;
                        for (int axis = 0; axis < 3; axis++) {
                            assertEquals(
                                    coordinate(base, edge, axis) + offset,
                                    coordinate(layer, edge, axis),
                                    EPSILON,
                                    egg + suffix);
                        }
                    }
                }
            }
        }
    }

    @Test
    void theDarkFacesOfEachCrackTakeTheTintOfTheShell() throws IOException {
        for (String egg : EGGS) {
            for (int stage = 1; stage <= 2; stage++) {
                String name = egg + "_crack_" + stage;
                assertTrue(
                        resolve(definition(egg), stage, List.of(false, false))
                                .contains("projectnublar:egg/" + name),
                        name);
                JsonObject model = read(ASSETS.resolve("models/egg/" + name + ".json"));
                JsonObject textures = model.getAsJsonObject("textures");
                assertEquals(
                        "projectnublar:item/egg/" + name, textures.get("texture").getAsString());
                JsonArray layers = model.getAsJsonArray("elements");
                for (int i = 0; i < layers.size() / 2; i++) {
                    JsonObject faces = layers.get(i).getAsJsonObject().getAsJsonObject("faces");
                    assertEquals(6, faces.size(), name);
                    for (JsonElement value : faces.asMap().values()) {
                        JsonObject face = value.getAsJsonObject();
                        assertEquals("#texture", face.get("texture").getAsString(), name);
                        assertEquals(0, face.get("tintindex").getAsInt(), name);
                    }
                }
            }
        }
    }

    @Test
    void noHighlightAndNoStampTakesATint() throws IOException {
        for (String egg : EGGS) {
            for (JsonElement stamp : elements(egg + "_stamp")) {
                JsonObject faces = stamp.getAsJsonObject().getAsJsonObject("faces");
                for (JsonElement face : faces.asMap().values()) {
                    assertFalse(face.getAsJsonObject().has("tintindex"), egg);
                }
            }
            for (String stage : List.of("_crack_1", "_crack_2")) {
                String name = egg + stage;
                JsonObject model = read(ASSETS.resolve("models/egg/" + name + ".json"));
                assertEquals(
                        "projectnublar:item/egg/" + name + "_highlight",
                        model.getAsJsonObject("textures").get("highlight").getAsString());
                JsonArray layers = model.getAsJsonArray("elements");
                int count = elements(egg).size();
                assertEquals(2 * count, layers.size(), name);
                for (int i = 0; i < count; i++) {
                    JsonObject dark = layers.get(i).getAsJsonObject().getAsJsonObject("faces");
                    JsonObject lit =
                            layers.get(i + count).getAsJsonObject().getAsJsonObject("faces");
                    assertEquals(dark.keySet(), lit.keySet(), name);
                    for (String side : dark.keySet()) {
                        JsonObject face = lit.getAsJsonObject(side);
                        assertEquals("#highlight", face.get("texture").getAsString(), name);
                        assertEquals(dark.getAsJsonObject(side).get("uv"), face.get("uv"), name);
                        assertFalse(face.has("tintindex"), name);
                    }
                }
            }
        }
    }

    @Test
    void aDarkCrackTexelTimesItsSpeciesTintIsTodaysColourWithinOne() throws IOException {
        // Dark points sampled from the five approved stage-one pictures before the split.
        checkDarkTexel("normal", 12, 36, 0xE0E4EC, 0x292826);
        checkDarkTexel("round", 34, 18, 0xDDE8D0, 0x272821);
        checkDarkTexel("tall_3", 30, 20, 0xE8DFC8, 0x2A2720);
        checkDarkTexel("tyrannosaurus", 30, 23, 0xE8D8C0, 0x2A261F);
        checkDarkTexel("velociraptor", 14, 37, 0xEAD9C9, 0x27241F);
    }

    private static void checkDarkTexel(String egg, int x, int y, int tint, int old)
            throws IOException {
        for (String stage : List.of("_crack_1", "_crack_2")) {
            int dark = texture(egg + stage).getRGB(x, y);
            assertEquals(255, dark >>> 24, egg);
            for (int shift = 0; shift < 24; shift += 8) {
                int channel = (tint >>> shift) & 255;
                int expected = Math.min(channel, (old >>> shift) & 255);
                long actual = Math.round(((dark >>> shift) & 255) * channel / 255.0);
                assertTrue(Math.abs(actual - expected) <= 1, egg + stage + " channel " + shift);
            }
        }
    }

    @Test
    void noCrackPictureHoldsTheTintOfASpecies() throws IOException {
        for (String egg : EGGS) {
            BufferedImage shell = texture(egg + "_shell");
            for (String stage : List.of("_crack_1", "_crack_2")) {
                BufferedImage dark = texture(egg + stage);
                BufferedImage light = texture(egg + stage + "_highlight");
                int highlights = 0;
                for (int y = 0; y < SHELL_SIZE; y++) {
                    for (int x = 0; x < SHELL_SIZE; x++) {
                        int base = shell.getRGB(x, y);
                        int ink = dark.getRGB(x, y);
                        if ((ink >>> 24) != 0) {
                            assertTrue(
                                    isDarkenedShell(base, ink), egg + stage + " at " + x + "," + y);
                        }
                        int rim = light.getRGB(x, y);
                        if ((rim >>> 24) != 0) {
                            highlights++;
                            assertTrue(
                                    rim == highlight(base, 1.12) || rim == highlight(base, 1.13),
                                    egg + stage + " at " + x + "," + y);
                        }
                    }
                }
                assertTrue(highlights > 0, egg + stage);
            }
        }
    }

    // All three channels must admit the same factor after rounding.
    private static boolean isDarkenedShell(int base, int ink) {
        double low = 0;
        double high = 1;
        for (int shift = 0; shift < 24; shift += 8) {
            int source = (base >>> shift) & 255;
            int value = (ink >>> shift) & 255;
            low = Math.max(low, (value - 0.5) / source);
            high = Math.min(high, (value + 0.5) / source);
        }
        return low <= high;
    }

    private static int highlight(int base, double factor) {
        int rgb = 0xFF00_0000;
        for (int shift = 0; shift < 24; shift += 8) {
            int value = (base >>> shift) & 255;
            rgb |= Math.min(255, (int) Math.rint(value * factor)) << shift;
        }
        return rgb;
    }

    @Test
    void eachStampHasAllItsFacesOnOneSideOfTheBiggestBox() throws IOException {
        for (String egg : EGGS) {
            JsonArray stamps = elements(egg + "_stamp");
            assertEquals(1, stamps.size(), egg);
            JsonObject stamp = stamps.get(0).getAsJsonObject();
            assertFalse(stamp.has("rotation"), egg);
            JsonObject faces = stamp.getAsJsonObject("faces");
            assertEquals(Set.of("north"), faces.keySet(), egg);
            JsonObject face = faces.getAsJsonObject("north");
            assertFalse(face.has("rotation"), egg);
            assertFalse(face.has("tintindex"), egg);
            assertEquals("#texture", face.get("texture").getAsString(), egg);
            assertEquals(JsonParser.parseString("[0,0,16,16]"), face.get("uv"), egg);
            Patch shell = widestNorth(egg);
            Patch print = widestNorth(egg + "_stamp");
            assertEquals(shell.depth() + STAMP_OFFSET, print.depth(), EPSILON, egg);
            assertTrue(shell.sameBounds(print), egg);
        }
    }

    private static Patch widestNorth(String name) throws IOException {
        return patches(elements(name), "north", "#texture").stream()
                .max(Comparator.comparingDouble(patch -> patch.right() - patch.left()))
                .orElseThrow();
    }

    private static BufferedImage texture(String name) throws IOException {
        return ImageIO.read(ASSETS.resolve("textures/item/egg/" + name + ".png").toFile());
    }

    @Test
    void theMiddleOfEachStampIsWithinHalfAPixelOfItsFace() throws IOException {
        for (String egg : EGGS) {
            BufferedImage stamp = texture(egg + "_stamp");
            Patch face = widestNorth(egg);
            double dx = (face.right() - face.left()) / stamp.getWidth();
            double dy = (face.bottom() - face.top()) / stamp.getHeight();
            int left = stamp.getWidth();
            int top = stamp.getHeight();
            int right = 0;
            int bottom = 0;
            for (int y = 0; y < stamp.getHeight(); y++) {
                for (int x = 0; x < stamp.getWidth(); x++) {
                    if (stamp.getRGB(x, y) == 0xFF00_0000) {
                        left = Math.min(left, x);
                        right = Math.max(right, x + 1);
                        top = Math.min(top, y);
                        bottom = Math.max(bottom, y + 1);
                    }
                }
            }
            double width = (right - left) * dx;
            assertTrue(width >= 140.0 / 64, egg);
            assertEquals(width, (bottom - top) * dy, EPSILON, egg);
            assertEquals(0, (left + right - stamp.getWidth()) * dx / 2, 0.5, egg);
            assertEquals(0, (top + bottom - stamp.getHeight()) * dy / 2, 0.5, egg);
        }
    }

    /** The code is black print on the bare shell, as on the artist's eggs: no white label. */
    @Test
    void eachStampIsOnlyBlackSquaresOnAClearPicture() throws IOException {
        for (String egg : EGGS) {
            BufferedImage stamp = texture(egg + "_stamp");
            int[] pixels =
                    stamp.getRGB(
                            0, 0, stamp.getWidth(), stamp.getHeight(), null, 0, stamp.getWidth());
            Set<Integer> found = Arrays.stream(pixels).boxed().collect(Collectors.toSet());
            assertEquals(Set.of(0, 0xFF00_0000), found, egg);
        }
    }

    @Test
    void noLongCrackCrossesTheStamp() throws IOException {
        for (String egg : EGGS) {
            BufferedImage stamp = texture(egg + "_stamp");
            Patch face = widestNorth(egg + "_stamp");
            double dx = (face.right() - face.left()) / stamp.getWidth();
            double dy = (face.bottom() - face.top()) / stamp.getHeight();
            for (String stage : List.of("_crack_1", "_crack_2")) {
                String name = egg + stage;
                BufferedImage cracks = texture(name);
                BufferedImage highlights = texture(name + "_highlight");
                Patch layer = widestNorth(name);
                for (int y = 0; y < stamp.getHeight(); y++) {
                    double v = face.top() + (y + 0.5) * dy;
                    int row = (int) (layer.v(v) * PIXELS_PER_UV);
                    for (int x = 0; x < stamp.getWidth(); x++) {
                        if (Math.abs(2 * x + 1 - stamp.getWidth()) < CODE_WITH_BORDER
                                && Math.abs(2 * y + 1 - stamp.getHeight()) < CODE_WITH_BORDER) {
                            double u = face.left() + (x + 0.5) * dx;
                            int column = (int) (layer.u(u) * PIXELS_PER_UV);
                            assertEquals(0, cracks.getRGB(column, row) >>> 24, name);
                            assertEquals(0, highlights.getRGB(column, row) >>> 24, name);
                        }
                    }
                }
            }
        }
    }

    private static double coordinate(JsonObject cube, String edge, int axis) {
        return cube.getAsJsonArray(edge).get(axis).getAsDouble();
    }

    @Test
    void bothStagesMatchTheApprovedChippedCracks() throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        MessageDigest mask = MessageDigest.getInstance("SHA-256");
        for (String egg : EGGS) {
            for (String suffix : List.of("_crack_1", "_crack_2")) {
                String file = "textures/item/egg/" + egg + suffix + ".png";
                String highlight = "textures/item/egg/" + egg + suffix + "_highlight.png";
                digest.update(Files.readAllBytes(ASSETS.resolve(file)));
                digest.update(Files.readAllBytes(ASSETS.resolve(highlight)));
                BufferedImage image = ImageIO.read(ASSETS.resolve(file).toFile());
                BufferedImage light = texture(egg + suffix + "_highlight");
                assertEquals(SHELL_SIZE, image.getWidth(), file);
                assertEquals(SHELL_SIZE, image.getHeight(), file);
                assertEquals(SHELL_SIZE, light.getWidth(), file);
                assertEquals(SHELL_SIZE, light.getHeight(), file);
                for (int y = 0; y < SHELL_SIZE; y++) {
                    for (int x = 0; x < SHELL_SIZE; x++) {
                        int dark = image.getRGB(x, y) >>> 24;
                        int lit = light.getRGB(x, y) >>> 24;
                        assertTrue(dark == 0 || lit == 0, file);
                        mask.update((byte) (dark | lit));
                    }
                }
            }
        }
        assertEquals(APPROVED_CRACK_MASK, HexFormat.of().formatHex(mask.digest()));
        assertEquals(APPROVED_CRACK_HASH, HexFormat.of().formatHex(digest.digest()));
    }

    @Test
    void insideFacesUseTheDarkenedShellPixels() throws IOException {
        for (String egg : EGGS) {
            Path directory = ASSETS.resolve("textures/item/egg");
            BufferedImage shell = ImageIO.read(directory.resolve(egg + "_shell.png").toFile());
            BufferedImage inner = ImageIO.read(directory.resolve(egg + "_inner.png").toFile());
            assertEquals(SHELL_SIZE, inner.getWidth(), egg);
            assertEquals(SHELL_SIZE, inner.getHeight(), egg);
            for (int y = 0; y < SHELL_SIZE; y++) {
                for (int x = 0; x < SHELL_SIZE; x++) {
                    int pixel = shell.getRGB(x, y);
                    int expected = pixel & 0xFF00_0000;
                    for (int shift = 0; shift < 24; shift += 8) {
                        int channel = (pixel >>> shift) & 255;
                        expected |= (int) Math.round(channel * 0.56) << shift;
                    }
                    assertEquals(expected, inner.getRGB(x, y), egg);
                }
            }
        }
    }

    @Test
    void thePiecesTogetherCoverTheWholeEgg() throws IOException {
        for (String egg : EGGS) {
            JsonArray pieces = new JsonArray();
            for (int i = 0; i < PIECES; i++) {
                String name = egg + "_piece_" + i;
                assertEquals(
                        List.of("projectnublar:egg/" + name),
                        resolve(definition(name), 2, List.of(true, false)),
                        name);
                JsonObject model = read(ASSETS.resolve("models/egg/" + name + ".json"));
                JsonObject textures = model.getAsJsonObject("textures");
                String base = "projectnublar:item/egg/" + egg + "_";
                assertEquals(base + "shell", textures.get("particle").getAsString());
                for (String layer :
                        List.of("shell", "inner", "stamp", "crack_2", "crack_2_highlight")) {
                    assertEquals(base + layer, textures.get(layer).getAsString());
                }
                JsonArray boxes = model.getAsJsonArray("elements");
                assertFalse(boxes.isEmpty(), name);
                Set<String> layers = new HashSet<>();
                for (JsonElement box : boxes) {
                    JsonObject faces = box.getAsJsonObject().getAsJsonObject("faces");
                    for (JsonElement value : faces.asMap().values()) {
                        JsonObject face = value.getAsJsonObject();
                        String material = face.get("texture").getAsString();
                        layers.add(material);
                        if (material.equals("#shell")
                                || material.equals("#inner")
                                || material.equals("#crack_2")) {
                            assertEquals(0, face.get("tintindex").getAsInt(), name);
                        } else {
                            assertTrue(
                                    material.equals("#stamp")
                                            || material.equals("#crack_2_highlight"));
                            assertFalse(face.has("tintindex"), name);
                        }
                    }
                }
                assertTrue(
                        layers.containsAll(
                                List.of("#shell", "#inner", "#crack_2", "#crack_2_highlight")),
                        name);
                pieces.addAll(boxes);
            }
            JsonArray shell = elements(egg);
            checkSurface(shell, pieces, "#shell");
            checkSurface(elements(egg + "_crack_2"), pieces, "#crack_2");
            checkSurface(elements(egg + "_crack_2"), pieces, "#crack_2_highlight");
        }
    }

    @Test
    void eachOpeningPieceShowsItsPartOfTheStamp() throws IOException {
        for (String egg : EGGS) {
            JsonArray pieces = new JsonArray();
            double depth = widestNorth(egg).depth();
            for (int i = 0; i < PIECES; i++) {
                String name = egg + "_piece_" + i;
                JsonArray boxes = elements(name);
                pieces.addAll(boxes);
                List<Patch> prints = patches(boxes, "north", "#stamp");
                int count = 0;
                for (Patch panel : patches(boxes, "north", "#shell")) {
                    if (Math.abs(panel.depth() - depth) < EPSILON) {
                        count++;
                        assertTrue(prints.stream().anyMatch(panel::sameBounds), name);
                    }
                }
                assertEquals(count, prints.size(), name);
            }
            checkSurface(elements(egg + "_stamp"), pieces, "#stamp");
        }
    }

    // All five eggs are stacks of concentric boxes. From each of the six directions the
    // outermost source face must be covered exactly once, even on subpixel ledges.
    private static void checkSurface(JsonArray whole, JsonArray pieces, String material) {
        for (String side : List.of("west", "east", "down", "up", "north", "south")) {
            List<Patch> original = patches(whole, side, "#texture");
            List<Patch> parts = patches(pieces, side, material);
            Set<Double> horizontal = new TreeSet<>();
            Set<Double> vertical = new TreeSet<>();
            for (List<Patch> layer : List.of(original, parts)) {
                for (Patch patch : layer) {
                    horizontal.add(patch.left());
                    horizontal.add(patch.right());
                    vertical.add(patch.top());
                    vertical.add(patch.bottom());
                }
            }
            List<Double> rows = midpoints(vertical);
            for (double u : midpoints(horizontal)) {
                for (double v : rows) {
                    checkSample(original, parts, u, v, material + " " + side);
                }
            }
        }
    }

    private static List<Double> midpoints(Set<Double> edges) {
        List<Double> points = new ArrayList<>();
        double previous = Double.NaN;
        for (double edge : edges) {
            if (!Double.isNaN(previous)) {
                points.add((previous + edge) / 2);
            }
            previous = edge;
        }
        return List.copyOf(points);
    }

    private static void checkSample(
            List<Patch> original, List<Patch> parts, double u, double v, String label) {
        Patch expected = null;
        for (Patch patch : original) {
            if (patch.contains(u, v) && (expected == null || patch.depth() > expected.depth())) {
                expected = patch;
            }
        }
        int hits = 0;
        for (Patch part : parts) {
            if (part.contains(u, v)) {
                hits++;
                if (expected != null) {
                    assertEquals(expected.depth(), part.depth(), EPSILON, label);
                    assertEquals(expected.u(u), part.u(u), EPSILON, label);
                    assertEquals(expected.v(v), part.v(v), EPSILON, label);
                }
            }
        }
        assertEquals(expected == null ? 0 : 1, hits, label + " at " + u + "," + v);
    }

    private static List<Patch> patches(JsonArray boxes, String side, String material) {
        // Signed one-based axes in the direction of increasing face U and V.
        int normal =
                switch (side) {
                    case "west" -> -1;
                    case "east" -> 1;
                    case "down" -> -2;
                    case "up" -> 2;
                    case "north" -> -3;
                    case "south" -> 3;
                    default -> throw new AssertionError(side);
                };
        int u =
                switch (side) {
                    case "west" -> 3;
                    case "east" -> -3;
                    case "north" -> -1;
                    default -> 1;
                };
        int v = Math.abs(normal) == 2 ? (normal > 0 ? 3 : -3) : -2;
        List<Patch> result = new ArrayList<>();
        for (JsonElement element : boxes) {
            JsonObject box = element.getAsJsonObject();
            JsonObject face = box.getAsJsonObject("faces").getAsJsonObject(side);
            if (face != null && face.get("texture").getAsString().equals(material)) {
                if (material.equals("#stamp")) {
                    assertFalse(box.has("rotation") || face.has("rotation"), side);
                }
                result.add(
                        new Patch(
                                extent(box, normal),
                                -extent(box, -u),
                                extent(box, u),
                                -extent(box, -v),
                                extent(box, v),
                                face.getAsJsonArray("uv")));
            }
        }
        return List.copyOf(result);
    }

    private static double extent(JsonObject box, int direction) {
        return direction > 0
                ? coordinate(box, "to", direction - 1)
                : -coordinate(box, "from", -direction - 1);
    }

    private record Patch(
            double depth, double left, double right, double top, double bottom, JsonArray uv) {
        boolean sameBounds(Patch other) {
            return Math.abs(left - other.left) < EPSILON
                    && Math.abs(right - other.right) < EPSILON
                    && Math.abs(top - other.top) < EPSILON
                    && Math.abs(bottom - other.bottom) < EPSILON;
        }

        boolean contains(double u, double v) {
            return u > left && u < right && v > top && v < bottom;
        }

        double u(double x) {
            double start = uv.get(0).getAsDouble();
            return start + (uv.get(2).getAsDouble() - start) * (x - left) / (right - left);
        }

        double v(double y) {
            double start = uv.get(1).getAsDouble();
            return start + (uv.get(3).getAsDouble() - start) * (y - top) / (bottom - top);
        }
    }

    @Test
    void theBrokenModelHoldsExactlyTheKeptCubes() throws IOException {
        JsonObject manifest = read(MANIFEST);
        for (String egg : EGGS) {
            JsonObject entry = manifest.getAsJsonObject(egg);
            JsonArray kept = entry.getAsJsonArray("kept");
            JsonArray omitted = entry.getAsJsonArray("left_out");
            assertFalse(kept.isEmpty(), egg);
            assertFalse(omitted.isEmpty(), egg);
            JsonArray intact = elements(egg);
            JsonArray broken = elements(egg + "_broken");
            assertEquals(kept, boxes(broken), egg);
            JsonArray all = kept.deepCopy();
            all.addAll(omitted);
            assertEquals(all, boxes(intact), egg);
            for (int i = 0; i < broken.size(); i++) {
                assertEquals(intact.get(i), broken.get(i), egg);
            }
        }
    }

    // The artist uses the same cube name twice on several eggs.
    private static JsonArray boxes(JsonArray elements) {
        JsonArray boxes = new JsonArray();
        for (JsonElement element : elements) {
            JsonObject box = new JsonObject();
            for (String key : List.of("name", "from", "to")) {
                box.add(key, element.getAsJsonObject().get(key));
            }
            boxes.add(box);
        }
        return boxes;
    }

    @Test
    void eachBranchOfTheDefinitionPicksItsModel() throws IOException {
        for (String egg : EGGS) {
            String id = "projectnublar:egg/" + egg;
            JsonObject root = definition(egg);
            JsonObject shell = definition(egg + "_shell");
            assertEquals("minecraft:model", shell.get("type").getAsString(), egg);
            assertEquals(id, shell.get("model").getAsString(), egg);
            assertFalse(shell.has("tints"), egg);
            for (int stage = 0; stage <= 2; stage++) {
                for (boolean printed : List.of(false, true)) {
                    List<String> expected = new ArrayList<>();
                    expected.add(id);
                    if (printed) {
                        expected.add(id + "_stamp");
                    }
                    if (stage > 0) {
                        expected.add(id + "_crack_" + stage);
                    }
                    assertEquals(expected, resolve(root, stage, List.of(printed, false)), egg);
                    assertEquals(
                            List.of(id + "_broken"),
                            resolve(root, stage, List.of(printed, true)),
                            egg);
                }
            }
        }
    }

    private static List<String> resolve(JsonObject node, int stage, List<Boolean> flags) {
        return switch (node.get("type").getAsString()) {
            case "minecraft:empty" -> List.of();
            case "minecraft:model" -> {
                String id = node.get("model").getAsString();
                if (id.endsWith("_stamp")) {
                    assertFalse(node.has("tints"), id);
                } else {
                    JsonArray tints = node.getAsJsonArray("tints");
                    assertEquals(1, tints.size(), id);
                    JsonObject tint = tints.get(0).getAsJsonObject();
                    assertEquals(CUSTOM_DATA, tint.get("type").getAsString(), id);
                    assertEquals(0, tint.get("index").getAsInt(), id);
                    assertEquals(-1, tint.get("default").getAsInt(), id);
                }
                yield List.of(id);
            }
            case "minecraft:composite" -> {
                List<String> layers = new ArrayList<>();
                for (JsonElement child : node.getAsJsonArray("models")) {
                    layers.addAll(resolve(child.getAsJsonObject(), stage, flags));
                }
                yield List.copyOf(layers);
            }
            case "minecraft:condition" -> {
                assertEquals(CUSTOM_DATA, node.get("property").getAsString());
                boolean enabled = flags.get(node.get("index").getAsInt());
                yield resolve(node.getAsJsonObject(enabled ? "on_true" : "on_false"), stage, flags);
            }
            case "minecraft:range_dispatch" -> {
                assertEquals(CUSTOM_DATA, node.get("property").getAsString());
                assertEquals(0, node.get("index").getAsInt());
                JsonObject selected = node.getAsJsonObject("fallback");
                JsonArray entries = node.getAsJsonArray("entries");
                assertEquals(2, entries.size());
                for (int i = 0; i < entries.size(); i++) {
                    JsonObject entry = entries.get(i).getAsJsonObject();
                    float threshold = entry.get("threshold").getAsFloat();
                    assertEquals(i + 1, threshold, 0.0F);
                    if (stage >= threshold) {
                        selected = entry.getAsJsonObject("model");
                    }
                }
                yield resolve(selected, stage, flags);
            }
            default -> throw new AssertionError(node);
        };
    }

    @Test
    void everyModelNamesItsShellAsParticle() throws IOException {
        for (String egg : EGGS) {
            String particle = "projectnublar:item/egg/" + egg + "_shell";
            for (String suffix : MODELS) {
                JsonObject model = read(ASSETS.resolve("models/egg/" + egg + suffix + ".json"));
                JsonObject textures = model.getAsJsonObject("textures");
                assertEquals(particle, textures.get("particle").getAsString(), egg + suffix);
            }
        }
    }

    private static JsonArray elements(String name) throws IOException {
        return read(ASSETS.resolve("models/egg/" + name + ".json")).getAsJsonArray("elements");
    }

    private static JsonObject definition(String name) throws IOException {
        return read(ASSETS.resolve("items/egg/" + name + ".json")).getAsJsonObject("model");
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }
}
