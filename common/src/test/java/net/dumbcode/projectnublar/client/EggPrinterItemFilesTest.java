package net.dumbcode.projectnublar.client;

import static net.dumbcode.projectnublar.client.EggPrinterIdleModelTest.bones;
import static net.dumbcode.projectnublar.client.EggPrinterIdleModelTest.checkPaintedBack;
import static net.dumbcode.projectnublar.client.EggPrinterIdleModelTest.layer;
import static net.dumbcode.projectnublar.client.EggPrinterIdleModelTest.models;
import static net.dumbcode.projectnublar.client.EggPrinterIdleModelTest.number;
import static net.dumbcode.projectnublar.client.EggPrinterIdleModelTest.objects;
import static net.dumbcode.projectnublar.client.EggPrinterIdleModelTest.read;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

final class EggPrinterItemFilesTest {
    private static final Map<String, List<String>> PARTS =
            Map.of(
                    "base", List.of("base"),
                    "needle", List.of("rail", "needle"),
                    "platform", List.of("Panel"),
                    "body", List.of("Body", "power_port", "Door"));

    private static JsonObject item(String part) throws IOException {
        return read("models/item/egg_printer_" + part);
    }

    @Test
    void eachPartItemHasItsModelFromItsBones() throws IOException {
        var geometry = bones();
        var counts = Map.of("base", 8, "needle", 2, "platform", 2, "body", 36);
        for (var part : PARTS.entrySet()) {
            List<JsonObject> cubes = new ArrayList<>();
            for (String bone : part.getValue()) {
                cubes.addAll(geometry.get(bone));
            }
            var elements = objects(item(part.getKey()).getAsJsonArray("elements"));
            assertEquals(counts.get(part.getKey()).intValue(), elements.size());
            assertEquals(cubes.size(), elements.size());
            for (int i = 0; i < cubes.size(); i++) {
                checkFaces(part.getKey(), i, cubes.get(i), elements.get(i));
            }
        }
    }

    private static void checkFaces(String part, int index, JsonObject cube, JsonObject element) {
        var uv = cube.getAsJsonObject("uv");
        var faces = element.getAsJsonObject("faces");
        assertEquals(uv.keySet(), faces.keySet());
        for (String side : uv.keySet()) {
            String paintedSide =
                    switch (part + " " + index + " " + side) {
                        case "body 2 east" -> "west";
                        case "body 3 west" -> "east";
                        case "needle 1 south" -> "north";
                        default -> side;
                    };
            var source = uv.getAsJsonObject(paintedSide);
            var target = faces.getAsJsonObject(side);
            int start = side.equals("up") || side.equals("down") ? 2 : 0;
            for (int axis = 0; axis < 2; axis++) {
                double low = number(source, "uv", axis);
                double high = low + number(source, "uv_size", axis);
                int offset = axis == 0 && !paintedSide.equals(side) ? 2 : start;
                assertEquals(low / 8, number(target, "uv", offset + axis), 0.0001);
                assertEquals(high / 8, number(target, "uv", 2 - offset + axis), 0.0001);
            }
        }
    }

    @Test
    void thePartHandlesAndNeedleShowTheirPaintFromBothSides() throws IOException {
        var body = item("body");
        var image = EggPrinterIdleModelTest.printerTexture(body);
        var handles = objects(body.getAsJsonArray("elements"));
        checkPaintedBack(image, handles.get(2), "west", "east", 13);
        checkPaintedBack(image, handles.get(3), "east", "west", 13);

        var needle = item("needle");
        checkPaintedBack(
                EggPrinterIdleModelTest.printerTexture(needle),
                needle.getAsJsonArray("elements").get(1).getAsJsonObject(),
                "north",
                "south",
                2);
    }

    @Test
    void everyFaceUsesThePrinterTexture() throws IOException {
        for (String part : PARTS.keySet()) {
            JsonObject model = item(part);
            var textures = model.getAsJsonObject("textures");
            assertEquals("projectnublar:block/egg_printer", textures.get("texture").getAsString());
            assertEquals(model.getAsJsonArray("elements").size(), layer(model, "#texture").size());
        }
    }

    @Test
    void theGhostEggItemHasTheSameFacesAsTheIdleModel() throws IOException {
        var ghost = item("ghost_egg");
        assertEquals(
                "projectnublar:block/egg_printer_ghost",
                ghost.getAsJsonObject("textures").get("ghost").getAsString());
        assertEquals(
                JsonParser.parseString(
                        """
                        {"model":{"type":"minecraft:model","model":"projectnublar:item/egg_printer_ghost_egg"}}
                        """),
                read("items/egg_printer_ghost_egg"));
        var elements = objects(ghost.getAsJsonArray("elements"));
        assertEquals(21, elements.size());
        for (JsonObject model : models()) {
            var idle = layer(model, "#ghost");
            assertEquals(elements.size(), idle.size());
            for (int i = 0; i < elements.size(); i++) {
                var piece = elements.get(i);
                assertEquals(idle.get(i).get("faces"), piece.get("faces"));
                assertFalse(piece.has("rotation"));
                for (String corner : List.of("from", "to")) {
                    for (int axis = 0; axis < 3; axis++) {
                        double offset = List.of(8.0, -3.5, 0.0).get(axis);
                        assertEquals(
                                number(idle.get(i), corner, axis) + offset,
                                number(piece, corner, axis),
                                0.0001);
                    }
                }
            }
        }
    }

    @Test
    void theGhostEggItemStandsOnItsBaseCentre() throws IOException {
        var faces = layer(item("ghost_egg"), "#ghost");
        double bottom =
                faces.stream().mapToDouble(face -> number(face, "from", 1)).min().orElseThrow();
        assertEquals(0, bottom, 0.0001);
        var base = faces.stream().filter(face -> number(face, "from", 1) < 0.001).toList();
        assertEquals(4, base.size());
        for (int axis : List.of(0, 2)) {
            double low =
                    base.stream()
                            .mapToDouble(face -> number(face, "from", axis))
                            .min()
                            .orElseThrow();
            double high =
                    base.stream().mapToDouble(face -> number(face, "to", axis)).max().orElseThrow();
            assertEquals(8, (low + high) / 2, 0.0001);
        }
    }
}
