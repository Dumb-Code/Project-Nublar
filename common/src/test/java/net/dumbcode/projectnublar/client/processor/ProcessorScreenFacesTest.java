package net.dumbcode.projectnublar.client.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.client.machine.ScreenLayer;
import net.dumbcode.projectnublar.client.machine.ScreenLayer.Box;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

class ProcessorScreenFacesTest {
    private record Face(int cube, Box box) {}

    private static final List<Face> FACES =
            List.of(
                    new Face(6, new Box(84, 8, 10, 8)),
                    new Face(5, new Box(83, 76, 10, 8)),
                    new Face(2, new Box(88, 56, 6, 8)),
                    new Face(3, new Box(78, 107, 1, 6)),
                    new Face(4, new Box(107, 103, 1, 6)),
                    new Face(8, new Box(84, 34, 8, 6)),
                    new Face(9, new Box(94, 77, 5, 4)),
                    new Face(10, new Box(58, 104, 2, 8)),
                    new Face(11, new Box(45, 106, 2, 8)));

    @Test
    void everyBoxHasExactlyOneNorthFaceOnTheBody() throws IOException {
        String path = "/assets/projectnublar/geckolib/models/block/processor.geo.json";
        var file = Objects.requireNonNull(getClass().getResourceAsStream(path));
        try (var reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            var model =
                    Geometry.GSON
                            .fromJson(root, Geometry.class)
                            .bake(Identifier.withDefaultNamespace("processor"));
            JsonArray bones =
                    root.getAsJsonArray("minecraft:geometry")
                            .get(0)
                            .getAsJsonObject()
                            .getAsJsonArray("bones");
            for (Face face : FACES) {
                assertUniqueFace(bones, face);
                assertTrue(new ScreenLayer("body", face.box()).resolve(model), face.toString());
            }
        }
    }

    private static void assertUniqueFace(JsonArray bones, Face expected) {
        int matches = 0;
        for (var element : bones) {
            JsonObject bone = element.getAsJsonObject();
            if (!bone.has("cubes")) {
                continue;
            }
            JsonArray cubes = bone.getAsJsonArray("cubes");
            for (int i = 0; i < cubes.size(); i++) {
                var faces = cubes.get(i).getAsJsonObject().getAsJsonObject("uv");
                for (var entry : faces.entrySet()) {
                    if (contains(entry.getValue().getAsJsonObject(), expected.box())) {
                        matches++;
                        assertEquals("body", bone.get("name").getAsString());
                        assertEquals(expected.cube(), i);
                        assertEquals("north", entry.getKey());
                    }
                }
            }
        }
        assertEquals(1, matches, expected.toString());
    }

    private static boolean contains(JsonObject face, Box box) {
        var uv = face.getAsJsonArray("uv");
        var size = face.getAsJsonArray("uv_size");
        double x = uv.get(0).getAsDouble();
        double y = uv.get(1).getAsDouble();
        double endX = x + size.get(0).getAsDouble();
        double endY = y + size.get(1).getAsDouble();
        return Math.min(x, endX) <= box.u()
                && Math.max(x, endX) >= box.u() + box.width()
                && Math.min(y, endY) <= box.v()
                && Math.max(y, endY) >= box.v() + box.height();
    }
}
