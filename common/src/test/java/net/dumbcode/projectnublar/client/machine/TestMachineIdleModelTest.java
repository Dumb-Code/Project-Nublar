package net.dumbcode.projectnublar.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Playtest P9 for the test machine: the block model that an idle machine shows
 * ({@code ANIMATED} false) has the same cubes as the geo model that the renderer draws at rest,
 * and is lit the way the renderer lights the geo model, so a machine does not change its look or
 * its brightness when it goes idle.
 */
class TestMachineIdleModelTest {
    private static final String IDLE_MODEL =
            "/assets/projectnublar/models/block/gametest_machine_idle.json";
    private static final String GEO_MODEL =
            "/assets/projectnublar/geckolib/models/block/gametest_machine.geo.json";
    /** A geo model's x and z count from the block's centre; a block model's from its corner. */
    private static final int HALF_BLOCK_PIXELS = 8;

    @Test
    void theIdleModelHasTheCubesOfTheGeoModelAtRest() throws IOException {
        List<String> idleCubes = new ArrayList<>();
        for (JsonElement element : read(IDLE_MODEL).getAsJsonArray("elements")) {
            JsonArray from = element.getAsJsonObject().getAsJsonArray("from");
            JsonArray to = element.getAsJsonObject().getAsJsonArray("to");
            idleCubes.add(cube(from.get(0).getAsInt(), from.get(1).getAsInt(),
                    from.get(2).getAsInt(), to.get(0).getAsInt(), to.get(1).getAsInt(),
                    to.get(2).getAsInt()));
        }

        List<String> geoCubes = new ArrayList<>();
        JsonObject geometry = read(GEO_MODEL).getAsJsonArray("minecraft:geometry").get(0)
                .getAsJsonObject();
        for (JsonElement bone : geometry.getAsJsonArray("bones")) {
            for (JsonElement cube : bone.getAsJsonObject().getAsJsonArray("cubes")) {
                JsonArray origin = cube.getAsJsonObject().getAsJsonArray("origin");
                JsonArray size = cube.getAsJsonObject().getAsJsonArray("size");
                // The test machine's cubes are centred, so the sign of x does not matter.
                int x = origin.get(0).getAsInt() + HALF_BLOCK_PIXELS;
                int y = origin.get(1).getAsInt();
                int z = origin.get(2).getAsInt() + HALF_BLOCK_PIXELS;
                geoCubes.add(cube(x, y, z, x + size.get(0).getAsInt(),
                        y + size.get(1).getAsInt(), z + size.get(2).getAsInt()));
            }
        }

        assertEquals(geoCubes, idleCubes);
    }

    /**
     * The renderer lights the model as the game lights a block model with no ambient occlusion
     * and the default face shade ({@code MachineRenderer}, "One brightness"), so the idle model
     * turns ambient occlusion off and no face turns its shade off.
     */
    @Test
    void theIdleModelIsLitFlatWithFaceShade() throws IOException {
        JsonObject model = read(IDLE_MODEL);
        assertTrue(model.has("ambientocclusion")
                && !model.get("ambientocclusion").getAsBoolean(),
                "the idle model sets \"ambientocclusion\": false");
        for (JsonElement element : model.getAsJsonArray("elements")) {
            JsonObject cube = element.getAsJsonObject();
            assertTrue(!cube.has("shade") || cube.get("shade").getAsBoolean(),
                    "an element turns its face shade off: " + cube);
        }
    }

    private static String cube(int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
        return "[" + fromX + ", " + fromY + ", " + fromZ + "] to [" + toX + ", " + toY + ", "
                + toZ + "]";
    }

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = TestMachineIdleModelTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing " + path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }
    }
}
