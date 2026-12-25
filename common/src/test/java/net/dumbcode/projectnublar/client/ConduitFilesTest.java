package net.dumbcode.projectnublar.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.block.AdvancedGeneratorCells;
import net.dumbcode.projectnublar.block.ConduitBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/**
 * Checks the generated files of the Power Cable's placeholder look (F1.11 Task 17): a thin copper
 * cable, 4 px across, from one core model and one arm model. Toward a Basic Generator the arm runs
 * on into the generator's block through one extension model, so it meets the generator (D555).
 */
final class ConduitFilesTest {
    private static final Path GENERATED =
            RepositoryFiles.resolve(Path.of("common/src/generated/resources/assets/projectnublar"));
    private static final String CORE = "projectnublar:block/power_cable_core";
    private static final String ARM = "projectnublar:block/power_cable_arm";
    private static final String EXTENSION = "projectnublar:block/power_cable_arm_extension";
    private static final String EXTENSION_FILE = "models/block/power_cable_arm_extension.json";
    private static final String EXTENSION_UP_FILE =
            "models/block/power_cable_arm_extension_up.json";
    private static final String EXTENSION_DOWN_FILE =
            "models/block/power_cable_arm_extension_down.json";
    private static final String ITEM_MODEL = "projectnublar:item/power_cable";
    private static final String COPPER = "minecraft:block/copper_block";
    private static final List<String> SIDES =
            List.of("north", "east", "south", "west", "up", "down");
    private static final List<String> HORIZONTAL_SIDES = SIDES.subList(0, 4);
    private static final String GENERATOR_PREFIX = "generator_";
    private static final Path BASIC_GENERATOR_MODEL =
            RepositoryFiles.resolve(
                    Path.of(
                            "common/src/main/resources/assets/projectnublar/models/block/"
                                    + "basic_generator.json"));
    private static final double THICKNESS = ConduitBlock.THICKNESS_PIXELS;
    private static final double BLOCK_SIZE = 16.0;
    private static final double LOW_EDGE = BLOCK_SIZE / 2.0 - THICKNESS / 2.0;
    private static final double HIGH_EDGE = BLOCK_SIZE / 2.0 + THICKNESS / 2.0;
    private static final double EPSILON = 1.0E-6;

    /** Step of the depth scan and of the point grid in the generator checks, in pixels. */
    private static final double SAMPLE_STEP = 1.0 / 16.0;

    /** How far the sampled points keep off the arm's surface, so they never lie on an edge. */
    private static final double SURFACE_MARGIN = 1.0E-3;

    @Test
    void blockStateHasTheCoreAndOneArmPerConnection() throws IOException {
        JsonArray parts = read("blockstates/power_cable.json").getAsJsonArray("multipart");
        assertEquals(1 + 2 * SIDES.size(), parts.size());

        Map<String, Integer> armsBySide = new HashMap<>();
        Map<String, Integer> extensionsBySide = new HashMap<>();
        int cores = 0;
        for (JsonElement element : parts) {
            JsonObject part = element.getAsJsonObject();
            String model = part.getAsJsonObject("apply").get("model").getAsString();
            if (!part.has("when")) {
                assertEquals(CORE, model);
                cores++;
                continue;
            }
            JsonObject when = part.getAsJsonObject("when");
            assertEquals(1, when.size(), when.toString());
            String property = when.keySet().iterator().next();
            assertEquals("true", when.get(property).getAsString(), property);
            if (property.startsWith(GENERATOR_PREFIX)) {
                String side = property.substring(GENERATOR_PREFIX.length());
                String expected =
                        switch (side) {
                            case "up" -> EXTENSION + "_up";
                            case "down" -> EXTENSION + "_down";
                            default -> EXTENSION;
                        };
                assertEquals(expected, model, property);
                assertArmTurn(side, part.getAsJsonObject("apply"));
                extensionsBySide.merge(side, 1, Integer::sum);
                continue;
            }
            assertEquals(ARM, model);
            assertArmTurn(property, part.getAsJsonObject("apply"));
            armsBySide.merge(property, 1, Integer::sum);
        }
        assertEquals(1, cores);
        for (String side : SIDES) {
            assertEquals(1, armsBySide.getOrDefault(side, 0), side);
        }
        for (String side : SIDES) {
            assertEquals(1, extensionsBySide.getOrDefault(side, 0), side);
        }
        assertEquals(SIDES.size(), extensionsBySide.size(), extensionsBySide.toString());
    }

    /**
     * Checks that the arm, which points north in its model, is turned toward its side as vanilla's
     * chorus plant does: the north arm unturned, the others turned with uvlock.
     */
    private static void assertArmTurn(String side, JsonObject apply) {
        int[] expected =
                switch (side) {
                    case "north" -> new int[] {0, 0};
                    case "east" -> new int[] {0, 90};
                    case "south" -> new int[] {0, 180};
                    case "west" -> new int[] {0, 270};
                    case "up" -> new int[] {270, 0};
                    case "down" -> new int[] {90, 0};
                    default -> throw new AssertionError("unknown side " + side);
                };
        assertEquals(expected[0], apply.has("x") ? apply.get("x").getAsInt() : 0, side + " x");
        assertEquals(expected[1], apply.has("y") ? apply.get("y").getAsInt() : 0, side + " y");
        boolean uvLock = apply.has("uvlock") && apply.get("uvlock").getAsBoolean();
        assertEquals(!"north".equals(side), uvLock, side + " uvlock");
    }

    @Test
    void goldUsesTheSameCableAndItemOnTheGoldBlockTexture() throws IOException {
        for (String file :
                List.of(
                        "blockstates/power_cable.json",
                        "items/power_cable.json",
                        "models/block/power_cable_core.json",
                        "models/block/power_cable_arm.json",
                        EXTENSION_FILE,
                        EXTENSION_UP_FILE,
                        EXTENSION_DOWN_FILE,
                        "models/item/power_cable.json")) {
            String goldFile = file.replace("power_cable", "gold_power_cable");
            String expected =
                    read(file)
                            .toString()
                            .replace("power_cable", "gold_power_cable")
                            .replace(COPPER, "minecraft:block/gold_block");
            assertEquals(JsonParser.parseString(expected), read(goldFile), goldFile);
        }
    }

    @Test
    void eachConduitDropsItself() throws IOException {
        Path loot =
                RepositoryFiles.resolve(
                        Path.of(
                                "common/src/generated/resources/data/projectnublar",
                                "loot_table/blocks"));
        for (String id : List.of("power_cable", "gold_power_cable")) {
            JsonObject table =
                    JsonParser.parseString(Files.readString(loot.resolve(id + ".json")))
                            .getAsJsonObject();
            JsonArray pools = table.getAsJsonArray("pools");
            assertEquals(1, pools.size(), id);
            JsonArray entries = pools.get(0).getAsJsonObject().getAsJsonArray("entries");
            assertEquals(1, entries.size(), id);
            JsonObject drop = entries.get(0).getAsJsonObject();
            assertEquals("minecraft:item", drop.get("type").getAsString(), id);
            assertEquals("projectnublar:" + id, drop.get("name").getAsString(), id);
        }
    }

    @Test
    void itemUsesTheItemModel() throws IOException {
        JsonObject model = read("items/power_cable.json").getAsJsonObject("model");
        assertEquals("minecraft:model", model.get("type").getAsString());
        assertEquals(ITEM_MODEL, model.get("model").getAsString());
    }

    @Test
    void everyFaceShowsTheCopperBlockTexture() throws IOException {
        for (JsonObject model : models()) {
            JsonObject textures = model.getAsJsonObject("textures");
            assertEquals(COPPER, textures.get("particle").getAsString());
            for (JsonObject face : faces(model)) {
                String texture = face.get("texture").getAsString();
                if (texture.startsWith("#")) {
                    texture = textures.get(texture.substring(1)).getAsString();
                }
                assertEquals(COPPER, texture);
            }
        }
    }

    @Test
    void cubesAreFourPixelsAcrossAndCentredInsideTheBlock() throws IOException {
        for (JsonObject model : modelsInsideTheBlock()) {
            for (JsonElement element : model.getAsJsonArray("elements")) {
                double[] from = vector(element.getAsJsonObject(), "from");
                double[] to = vector(element.getAsJsonObject(), "to");
                int thinAxes = 0;
                for (int axis = 0; axis < 3; axis++) {
                    assertTrue(from[axis] >= 0.0 && to[axis] <= BLOCK_SIZE, element.toString());
                    assertTrue(from[axis] < to[axis], element.toString());
                    if (Math.abs(to[axis] - from[axis] - THICKNESS) < EPSILON) {
                        assertEquals(LOW_EDGE, from[axis], EPSILON, element.toString());
                        assertEquals(HIGH_EDGE, to[axis], EPSILON, element.toString());
                        thinAxes++;
                    }
                }
                assertTrue(thinAxes >= 2, element.toString());
            }
        }
    }

    @Test
    void theArmEndsOnTheSocketInAll4Facings() throws IOException {
        TestBootstrap.ensure();
        var arm =
                read("models/block/power_cable_arm.json")
                        .getAsJsonArray("elements")
                        .get(0)
                        .getAsJsonObject();
        double[] from = vector(arm, "from");
        double[] to = vector(arm, "to");
        Path model =
                RepositoryFiles.resolve(
                        Path.of(
                                "common/src/main/resources/assets/projectnublar/geckolib/models/block/"
                                        + "advanced_generator.geo.json"));
        var bones =
                JsonParser.parseString(Files.readString(model))
                        .getAsJsonObject()
                        .getAsJsonArray("minecraft:geometry")
                        .get(0)
                        .getAsJsonObject()
                        .getAsJsonArray("bones");
        int sockets = 0;
        for (var element : bones) {
            var bone = element.getAsJsonObject();
            String name = bone.get("name").getAsString();
            if (!name.equals("power_port_left") && !name.equals("power_port_right")) {
                continue;
            }
            sockets++;
            double[] centre = vector(bone.getAsJsonObject("locators"), name);
            // The outer lip and the back plate together bound the 8 by 8 socket.
            double outerFace = 0;
            boolean plate = false;
            for (var part : bone.getAsJsonArray("cubes")) {
                double[] origin = vector(part.getAsJsonObject(), "origin");
                double[] size = vector(part.getAsJsonObject(), "size");
                double edge = centre[0] < 0 ? -origin[0] : origin[0] + size[0];
                outerFace = Math.max(outerFace, edge);
                if (size[1] == 8 && size[2] == 8) {
                    plate = true;
                    assertEquals(centre[1], origin[1] + 4, EPSILON);
                    assertEquals(centre[2], origin[2] + 4, EPSILON);
                    assertTrue(origin[1] <= from[1] && to[1] <= origin[1] + size[1]);
                    assertTrue(origin[2] <= from[0] && to[0] <= origin[2] + size[2]);
                }
            }
            assertTrue(plate, name);
            assertEquals(Math.abs(centre[0]), outerFace, EPSILON);
            int cell = name.equals("power_port_left") ? 2 : 3;
            for (Direction facing : Direction.Plane.HORIZONTAL) {
                var side = AdvancedGeneratorCells.socketFace(facing, cell);
                var pos = AdvancedGeneratorCells.cellPos(BlockPos.ZERO, facing, cell);
                var end =
                        Vec3.atCenterOf(pos.relative(side))
                                .relative(side.getOpposite(), 0.5 - from[2] / BLOCK_SIZE);
                // The geometry file has its X axis reversed.
                var socket =
                        AdvancedGeneratorCells.toWorld(
                                BlockPos.ZERO, facing, -centre[0], centre[1], centre[2]);
                assertEquals(socket, end, name + " " + facing);
            }
        }
        assertEquals(2, sockets);
    }

    @Test
    void armReachesTheBlockFaceAndItemIsTheCoreWithTwoArms() throws IOException {
        JsonArray arm = read("models/block/power_cable_arm.json").getAsJsonArray("elements");
        assertEquals(1, arm.size());
        assertEquals(0.0, vector(arm.get(0).getAsJsonObject(), "from")[2], EPSILON);

        JsonArray core = read("models/block/power_cable_core.json").getAsJsonArray("elements");
        assertEquals(1, core.size());
        assertEquals(6, faces(read("models/block/power_cable_core.json")).size());

        JsonArray item = read("models/item/power_cable.json").getAsJsonArray("elements");
        assertEquals(3, item.size());
        double minZ = BLOCK_SIZE;
        double maxZ = 0.0;
        for (JsonElement element : item) {
            minZ = Math.min(minZ, vector(element.getAsJsonObject(), "from")[2]);
            maxZ = Math.max(maxZ, vector(element.getAsJsonObject(), "to")[2]);
        }
        assertEquals(0.0, minZ, EPSILON);
        assertEquals(BLOCK_SIZE, maxZ, EPSILON);
    }

    /**
     * Checks D555 against the generator's own model: the extension is 4 px across and runs from the
     * arm's end at the block face into the next block. On each of the four sides of the Basic
     * Generator's model it reaches the face that the arm points at, and the part that runs on past
     * a face lies inside the generator's cubes, so it never shows. The test turns the arm to the
     * four sides of the unturned model; a turned generator turns its whole model with it.
     */
    @Test
    void armTowardABasicGeneratorReachesItsFaceOnEachOfItsFourSides() throws IOException {
        double reach = extensionReach(EXTENSION_FILE);
        List<GeneratorCube> generator = generatorCubes();
        double centre = BLOCK_SIZE / 2.0;
        double deepestFace = 0.0;
        for (String side : HORIZONTAL_SIDES) {
            double face = firstHit(generator, side, centre, centre);
            assertTrue(face <= reach + EPSILON, side + ": gap of " + (face - reach) + " px");
            assertHiddenPastTheFace(generator, side, face, reach);
            deepestFace = Math.max(deepestFace, face);
        }
        assertEquals(deepestFace, reach, SAMPLE_STEP, "the extension ends at the deepest face");
    }

    /**
     * Checks D555 above and below the Basic Generator: the arm toward a generator above runs up to
     * the bottom of its model, and the arm toward a generator below runs down to the top of its
     * body. Under every point of the arm's end the generator's model starts within the reach, so no
     * gap shows, and the arm runs no further than the deepest of those points. Parts of the
     * generator that start nearer (its handle) cross the arm.
     */
    @Test
    void armTowardABasicGeneratorAboveOrBelowMeetsItWithNoGap() throws IOException {
        List<GeneratorCube> generator = generatorCubes();
        // The up arm enters a generator above through the generator's bottom face; the down arm
        // enters a generator below through its top face.
        assertMeetsUnderTheWholeEnd(generator, "down", extensionReach(EXTENSION_UP_FILE));
        assertMeetsUnderTheWholeEnd(generator, "up", extensionReach(EXTENSION_DOWN_FILE));
    }

    private static void assertMeetsUnderTheWholeEnd(
            List<GeneratorCube> generator, String face, double reach) {
        double deepest = 0.0;
        for (double across : samples(LOW_EDGE, HIGH_EDGE)) {
            for (double along : samples(LOW_EDGE, HIGH_EDGE)) {
                deepest = Math.max(deepest, firstHit(generator, face, across, along));
            }
        }
        assertEquals(deepest, reach, SAMPLE_STEP, "through the generator's " + face + " face");
    }

    /**
     * Returns how far the extension in this model file runs past the block face, after it checks
     * that it is one 4 px cube that starts at the arm's end.
     */
    private static double extensionReach(String file) throws IOException {
        JsonArray cubes = read(file).getAsJsonArray("elements");
        assertEquals(1, cubes.size(), file);
        JsonObject cube = cubes.get(0).getAsJsonObject();
        double[] from = vector(cube, "from");
        double[] to = vector(cube, "to");
        for (int axis = 0; axis < 2; axis++) {
            assertEquals(LOW_EDGE, from[axis], EPSILON, cube.toString());
            assertEquals(HIGH_EDGE, to[axis], EPSILON, cube.toString());
        }
        assertEquals(0.0, to[2], EPSILON, file + ": the extension starts where the arm ends");
        assertTrue(from[2] < 0.0, cube.toString());
        return -from[2];
    }

    /**
     * Depth in pixels, from the block face on this side of the unturned Basic Generator, at which
     * the line into the block at {@code across} and {@code along} first meets one of the
     * generator's cubes.
     */
    private static double firstHit(
            List<GeneratorCube> generator, String side, double across, double along) {
        for (double depth = 0.0; depth <= BLOCK_SIZE; depth += SAMPLE_STEP) {
            if (insideAny(generator, pointFromSide(side, depth, across, along))) {
                return depth;
            }
        }
        throw new AssertionError(
                "the line at " + across + ", " + along + " never meets the generator: " + side);
    }

    /** Checks that every point of the arm between the face and the arm's end is in a cube. */
    private static void assertHiddenPastTheFace(
            List<GeneratorCube> generator, String side, double face, double reach) {
        for (double depth : samples(face, reach)) {
            for (double across : samples(LOW_EDGE, HIGH_EDGE)) {
                for (double height : samples(LOW_EDGE, HIGH_EDGE)) {
                    double[] point = pointFromSide(side, depth, across, height);
                    assertTrue(
                            insideAny(generator, point),
                            side + ": the arm shows at " + Arrays.toString(point));
                }
            }
        }
    }

    /** Points from {@code low} to {@code high}, kept off both ends by the surface margin. */
    private static List<Double> samples(double low, double high) {
        List<Double> points = new ArrayList<>();
        if (high - low <= 2.0 * SURFACE_MARGIN) {
            return points;
        }
        for (double value = low + SURFACE_MARGIN; value < high; value += SAMPLE_STEP) {
            points.add(value);
        }
        points.add(high - SURFACE_MARGIN);
        return points;
    }

    /**
     * A point in the unturned generator's model, {@code depth} px into the block from the face on
     * this side, at {@code across} and {@code along} on that face: on the four sides {@code along}
     * is the height; on the top and bottom {@code across} is x and {@code along} is z.
     */
    private static double[] pointFromSide(String side, double depth, double across, double along) {
        return switch (side) {
            case "north" -> new double[] {across, along, depth};
            case "south" -> new double[] {across, along, BLOCK_SIZE - depth};
            case "west" -> new double[] {depth, along, across};
            case "east" -> new double[] {BLOCK_SIZE - depth, along, across};
            case "up" -> new double[] {across, BLOCK_SIZE - depth, along};
            case "down" -> new double[] {across, depth, along};
            default -> throw new AssertionError("not a side of the generator: " + side);
        };
    }

    private static boolean insideAny(List<GeneratorCube> generator, double[] point) {
        for (GeneratorCube cube : generator) {
            if (cube.contains(point)) {
                return true;
            }
        }
        return false;
    }

    private static List<GeneratorCube> generatorCubes() throws IOException {
        assertTrue(Files.isRegularFile(BASIC_GENERATOR_MODEL), BASIC_GENERATOR_MODEL.toString());
        JsonObject model =
                JsonParser.parseString(Files.readString(BASIC_GENERATOR_MODEL)).getAsJsonObject();
        List<GeneratorCube> cubes = new ArrayList<>();
        for (JsonElement element : model.getAsJsonArray("elements")) {
            cubes.add(GeneratorCube.of(element.getAsJsonObject()));
        }
        return cubes;
    }

    /**
     * One cube of the generator's model, with its optional turn about one axis.
     *
     * @param from the low corner before the turn
     * @param to the high corner before the turn
     * @param origin the point the cube turns about
     * @param axis the axis it turns about: 0 for x, 1 for y, 2 for z
     * @param angleRadians the turn, counter-clockwise about the positive axis as in vanilla's
     *     {@code CuboidRotation.SingleAxisRotation}; 0 for none
     */
    private record GeneratorCube(
            double[] from, double[] to, double[] origin, int axis, double angleRadians) {
        static GeneratorCube of(JsonObject element) {
            double[] from = vector(element, "from");
            double[] to = vector(element, "to");
            if (!element.has("rotation")) {
                return new GeneratorCube(from, to, new double[3], 0, 0.0);
            }
            JsonObject rotation = element.getAsJsonObject("rotation");
            int axis = "xyz".indexOf(rotation.get("axis").getAsString());
            assertTrue(axis >= 0, rotation.toString());
            return new GeneratorCube(
                    from,
                    to,
                    vector(rotation, "origin"),
                    axis,
                    Math.toRadians(rotation.get("angle").getAsDouble()));
        }

        /** Returns true when the point lies inside the turned cube. */
        boolean contains(double[] point) {
            double[] local = point.clone();
            if (angleRadians != 0.0) {
                // Turn the point back by the cube's angle; then the unturned cube holds it.
                int first = (axis + 1) % 3;
                int second = (axis + 2) % 3;
                double a = point[first] - origin[first];
                double b = point[second] - origin[second];
                double cos = Math.cos(-angleRadians);
                double sin = Math.sin(-angleRadians);
                local[first] = origin[first] + a * cos - b * sin;
                local[second] = origin[second] + a * sin + b * cos;
            }
            for (int i = 0; i < 3; i++) {
                if (local[i] < from[i] || local[i] > to[i]) {
                    return false;
                }
            }
            return true;
        }
    }

    @Test
    void faceUvsStayOnTheTexture() throws IOException {
        for (JsonObject model : models()) {
            for (JsonObject face : faces(model)) {
                for (JsonElement value : face.getAsJsonArray("uv")) {
                    double uv = value.getAsDouble();
                    assertTrue(uv >= 0.0 && uv <= BLOCK_SIZE, face.toString());
                }
            }
        }
    }

    @Test
    void faceUvsMatchTheFaceSize() throws IOException {
        for (JsonObject model : models()) {
            for (JsonElement element : model.getAsJsonArray("elements")) {
                JsonObject cube = element.getAsJsonObject();
                double[] size = new double[3];
                for (int axis = 0; axis < 3; axis++) {
                    size[axis] = vector(cube, "to")[axis] - vector(cube, "from")[axis];
                }
                JsonObject faces = cube.getAsJsonObject("faces");
                for (String side : faces.keySet()) {
                    JsonArray uv = faces.getAsJsonObject(side).getAsJsonArray("uv");
                    double width = Math.abs(uv.get(2).getAsDouble() - uv.get(0).getAsDouble());
                    double height = Math.abs(uv.get(3).getAsDouble() - uv.get(1).getAsDouble());
                    double[] expected = faceSize(side, size);
                    assertEquals(expected[0], width, EPSILON, side + " " + cube);
                    assertEquals(expected[1], height, EPSILON, side + " " + cube);
                }
            }
        }
    }

    /** Width and height of a face of a cube with these x, y and z sizes. */
    private static double[] faceSize(String side, double[] size) {
        return switch (side) {
            case "north", "south" -> new double[] {size[0], size[1]};
            case "east", "west" -> new double[] {size[2], size[1]};
            case "up", "down" -> new double[] {size[0], size[2]};
            default -> throw new AssertionError("unknown face " + side);
        };
    }

    private static List<JsonObject> models() throws IOException {
        List<JsonObject> models = new ArrayList<>(modelsInsideTheBlock());
        models.add(read(EXTENSION_FILE));
        models.add(read(EXTENSION_UP_FILE));
        models.add(read(EXTENSION_DOWN_FILE));
        return models;
    }

    private static List<JsonObject> modelsInsideTheBlock() throws IOException {
        return List.of(
                read("models/block/power_cable_core.json"),
                read("models/block/power_cable_arm.json"),
                read("models/item/power_cable.json"));
    }

    private static List<JsonObject> faces(JsonObject model) {
        List<JsonObject> faces = new ArrayList<>();
        for (JsonElement element : model.getAsJsonArray("elements")) {
            JsonObject sides = element.getAsJsonObject().getAsJsonObject("faces");
            for (String side : sides.keySet()) {
                faces.add(sides.getAsJsonObject(side));
            }
        }
        return faces;
    }

    private static double[] vector(JsonObject cube, String key) {
        JsonArray values = cube.getAsJsonArray(key);
        return new double[] {
            values.get(0).getAsDouble(), values.get(1).getAsDouble(), values.get(2).getAsDouble()
        };
    }

    private static JsonObject read(String file) throws IOException {
        Path path = GENERATED.resolve(file);
        assertTrue(Files.isRegularFile(path), path.toString());
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }
}
