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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.RepositoryFiles;
import net.dumbcode.projectnublar.block.ConduitBlock;
import org.junit.jupiter.api.Test;

/**
 * Checks the generated files of the Power Conduit's placeholder look (F1.11 Task 17): a thin copper
 * cable, 4 px across, from one core model and one arm model.
 */
final class ConduitFilesTest {
    private static final Path GENERATED =
            RepositoryFiles.resolve(Path.of("common/src/generated/resources/assets/projectnublar"));
    private static final String CORE = "projectnublar:block/power_conduit_core";
    private static final String ARM = "projectnublar:block/power_conduit_arm";
    private static final String ITEM_MODEL = "projectnublar:item/power_conduit";
    private static final String COPPER = "minecraft:block/copper_block";
    private static final List<String> SIDES =
            List.of("north", "east", "south", "west", "up", "down");
    private static final double THICKNESS = ConduitBlock.THICKNESS_PIXELS;
    private static final double BLOCK_SIZE = 16.0;
    private static final double LOW_EDGE = BLOCK_SIZE / 2.0 - THICKNESS / 2.0;
    private static final double HIGH_EDGE = BLOCK_SIZE / 2.0 + THICKNESS / 2.0;
    private static final double EPSILON = 1.0E-6;

    @Test
    void blockStateHasTheCoreAndOneArmPerConnection() throws IOException {
        JsonArray parts = read("blockstates/power_conduit.json").getAsJsonArray("multipart");
        assertEquals(1 + SIDES.size(), parts.size());

        Map<String, Integer> armsBySide = new HashMap<>();
        int cores = 0;
        for (JsonElement element : parts) {
            JsonObject part = element.getAsJsonObject();
            String model = part.getAsJsonObject("apply").get("model").getAsString();
            if (!part.has("when")) {
                assertEquals(CORE, model);
                cores++;
                continue;
            }
            assertEquals(ARM, model);
            JsonObject when = part.getAsJsonObject("when");
            assertEquals(1, when.size(), when.toString());
            String side = when.keySet().iterator().next();
            assertEquals("true", when.get(side).getAsString(), side);
            assertArmTurn(side, part.getAsJsonObject("apply"));
            armsBySide.merge(side, 1, Integer::sum);
        }
        assertEquals(1, cores);
        for (String side : SIDES) {
            assertEquals(1, armsBySide.getOrDefault(side, 0), side);
        }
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
    void itemUsesTheItemModel() throws IOException {
        JsonObject model = read("items/power_conduit.json").getAsJsonObject("model");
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
        for (JsonObject model : models()) {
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
    void armReachesTheBlockFaceAndItemIsTheCoreWithTwoArms() throws IOException {
        JsonArray arm = read("models/block/power_conduit_arm.json").getAsJsonArray("elements");
        assertEquals(1, arm.size());
        assertEquals(0.0, vector(arm.get(0).getAsJsonObject(), "from")[2], EPSILON);

        JsonArray core = read("models/block/power_conduit_core.json").getAsJsonArray("elements");
        assertEquals(1, core.size());
        assertEquals(6, faces(read("models/block/power_conduit_core.json")).size());

        JsonArray item = read("models/item/power_conduit.json").getAsJsonArray("elements");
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
        return List.of(
                read("models/block/power_conduit_core.json"),
                read("models/block/power_conduit_arm.json"),
                read("models/item/power_conduit.json"));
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
