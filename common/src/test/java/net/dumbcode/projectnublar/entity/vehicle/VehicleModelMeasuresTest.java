package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * The places of {@link VehicleSpec} against the exported models and the artist's textures: the
 * seats, the lamps on the roof and at the rear, and the exhaust. After a new export a test here
 * fails when a place needs a new measure.
 *
 * <p>A {@link Vec3} of this test is a place in the frame of the vehicle: forward, left and up.
 */
class VehicleModelMeasuresTest {
    /** The table gives two decimals. */
    private static final double MEASURE = 0.02;

    /** The game draws a player's pixel this large, in blocks. */
    private static final double PIXEL = 0.9375 / 16.0;

    /** The neck of a sitting player, about which his head turns, in blocks above his cushion. */
    private static final double NECK = 0.8072;

    /** The second layer of a skin, his hair or his hat, is this many pixels larger all round. */
    private static final double HAIR = 0.5;

    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "2, jeep_soft_top", "3, jeep_open", "1, truck_fmtv"})
    void everySeatPointLiesOnACushionOfTheSeatsBone(int variation, String name) throws IOException {
        VehicleSpec spec = name.startsWith("jeep") ? VehicleSpec.JEEP : VehicleSpec.TRUCK;
        List<ModelFaces.Face> cushions = faces(name, "seats", face -> face.normal().up() > 0.999);

        for (int seat = 0; seat < spec.seats().size(); seat++) {
            VehicleSpec.Point point = spec.seats().get(seat);
            double up = spec.seatUp(seat, variation);
            // Under the soft top the two rear riders sink into their cushion to clear the roof.
            double sunk = variation == 2 && seat >= 2 ? 0.06 : 0.03;
            assertTrue(
                    cushions.stream()
                            .anyMatch(cushion ->
                                    isBetween(cushion, VehicleSpec.Point::forward, point.forward())
                                            && isBetween(
                                                    cushion, VehicleSpec.Point::left, point.left())
                                            && up - middle(cushion).z < 0.03
                                            && middle(cushion).z - up < sunk),
                    "seat " + seat);
        }
    }

    /**
     * He looks straight ahead, 30 degrees down and 30 degrees up. The canvas of the soft top is
     * 0.0025 above the tilted head, so no rear seat under it goes higher.
     */
    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "2, jeep_soft_top", "3, jeep_open"})
    void theHeadsOfTheRearRidersTouchNoCubeOfAnyJeepModel(int variation, String name)
            throws IOException {
        for (int seat = 2; seat < 4; seat++) {
            assertTrue(gapToTheHead(variation, name, seat, 0.0, 0.0) > 0.01, "ahead");
            // One corner may lie against a roll bar.
            assertTrue(gapToTheHead(variation, name, seat, 30.0, 0.0) > -0.001, "down");
            assertTrue(gapToTheHead(variation, name, seat, -30.0, 0.0) > -0.001, "up");
        }
    }

    /** Else it would lie on the canvas, for everybody outside to see. */
    @ParameterizedTest
    @CsvSource({"2, jeep_soft_top", "3, jeep_open"})
    void theHairOfTheRearRidersStaysUnderTheRoof(int variation, String name) throws IOException {
        for (int seat = 2; seat < 4; seat++) {
            assertTrue(gapToTheHead(variation, name, seat, 0.0, HAIR) > 0.02, "seat " + seat);
        }
    }

    /** The hair goes a quarter of a pixel into the bar beside each head. */
    @Test
    void theHairOfTheRearRidersTouchesTheRollBarsOnlyJust() throws IOException {
        for (int seat = 2; seat < 4; seat++) {
            double gap = gapToTheHead(1, "jeep_roll_bar", seat, 0.0, HAIR);
            assertEquals(-0.016, gap, 0.002, "seat " + seat);
        }
    }

    /** The stack ends in a face with a dark hole. It looks to the left, and so goes the smoke. */
    @Test
    void theTruckExhaustIsTheMiddleOfTheBlackOpeningOfItsStackAndItFacesLeft() throws IOException {
        ModelFaces truck = ModelFaces.of("truck_fmtv");
        List<ModelFaces.Face> holes =
                faces(
                        "truck_fmtv",
                        "body",
                        face ->
                                face.corners().stream().allMatch(corner -> corner.up() > 3.0)
                                        && !darkPixels(truck, face).isEmpty());
        assertEquals(1, holes.size(), "faces with a black opening");

        ModelFaces.Face hole = holes.getFirst();
        VehicleSpec.Point exhaust = VehicleSpec.TRUCK.exhaust();
        assertPlace(middle(darkPixels(truck, hole)), exhaust, MEASURE);
        assertEquals(new VehicleSpec.Point(0.0, 1.0, 0.0), VehicleSpec.TRUCK.exhaustDirection());
        assertEquals(1.0, hole.normal().left(), 1.0E-6);
    }

    @ParameterizedTest
    @CsvSource({"jeep_roll_bar", "jeep_soft_top", "jeep_open"})
    void theJeepExhaustLiesOnTheRearFaceOfTheLeftFrameEnd(String name) throws IOException {
        // The frame beams end below the body; the spare wheel behind them hangs higher.
        List<ModelFaces.Face> ends =
                faces(
                        name,
                        "body",
                        face ->
                                face.normal().forward() < -0.999
                                        && middle(face).x < -2.8
                                        && middle(face).y > 0.0
                                        && middle(face).z < 0.7);
        assertEquals(1, ends.size(), "ends of the left beam");
        assertPlace(middle(ends.getFirst()), VehicleSpec.JEEP.exhaust(), MEASURE);
        assertEquals(new VehicleSpec.Point(-1.0, 0.0, 0.0), VehicleSpec.JEEP.exhaustDirection());
    }

    /** The faces that glow with the headlights and stand higher than the hood are roof lamps. */
    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "2, jeep_soft_top", "3, jeep_open"})
    void theRoofLampsAreWhereTheModelHasThem(int variation, String name) throws IOException {
        double hood = VehicleSpec.JEEP.topAt(2.0, false);
        List<Vec3> measured =
                shining(name, "_lamps_head").stream()
                        .map(VehicleModelMeasuresTest::middle)
                        .filter(lamp -> lamp.z > hood)
                        .sorted((a, b) -> Double.compare(b.y, a.y))
                        .toList();
        List<VehicleSpec.Point> lamps = VehicleSpec.JEEP.roofLamps(variation);
        assertEquals(measured.size(), lamps.size());
        for (int lamp = 0; lamp < lamps.size(); lamp++) {
            assertPlace(measured.get(lamp), lamps.get(lamp), MEASURE);
        }
    }

    /** The lamps of the open Jeep are 0.04 higher than those of the two others. */
    @ParameterizedTest
    @CsvSource({"jeep_roll_bar", "jeep_soft_top", "jeep_open", "truck_fmtv"})
    void theTailLampsOfEachModelAreWhereTheSpecHasThem(String name) throws IOException {
        VehicleSpec spec = name.startsWith("jeep") ? VehicleSpec.JEEP : VehicleSpec.TRUCK;
        List<Vec3> lamps =
                groups(shining(name, "_lamps_tail").stream().flatMap(List::stream).toList())
                        .stream()
                        .map(VehicleModelMeasuresTest::middle)
                        .collect(Collectors.toCollection(ArrayList::new));
        assertEquals(spec.tailLamps().size(), lamps.size());

        for (VehicleSpec.Point lamp : spec.tailLamps()) {
            Vec3 nearest = lamps.getFirst();
            for (Vec3 place : lamps) {
                if (Math.abs(place.y - lamp.left()) < Math.abs(nearest.y - lamp.left())) {
                    nearest = place;
                }
            }
            assertPlace(nearest, lamp, 0.05);
            // Each lamp of the model belongs to one of the table only.
            lamps.remove(nearest);
        }
    }

    // ---- Helpers ----

    private static List<ModelFaces.Face> faces(
            String name, String bone, Predicate<ModelFaces.Face> filter) throws IOException {
        return ModelFaces.of(name).faces().stream()
                .filter(face -> bone.isEmpty() || face.bone().equals(bone))
                .filter(filter)
                .toList();
    }

    /**
     * Returns the middle of every pixel that glows with some lamps, in one list for each face of
     * the model that has any.
     *
     * @param mask the ending of the mask of the lamps
     */
    private static List<List<Vec3>> shining(String name, String mask) throws IOException {
        ModelFaces model = ModelFaces.of(name);
        BufferedImage image = ModelFaces.image(name + mask);
        List<List<Vec3>> faces = new ArrayList<>();
        for (ModelFaces.Face face : model.faces()) {
            List<Vec3> lit = pixels(model, face, (u, v) -> ARGB.alpha(image.getRGB(u, v)) > 0);
            if (!lit.isEmpty()) {
                faces.add(lit);
            }
        }
        return faces;
    }

    private static List<Vec3> darkPixels(ModelFaces model, ModelFaces.Face face) {
        return pixels(
                model,
                face,
                (u, v) -> {
                    int argb = model.argb(u, v);
                    int lightest =
                            Math.max(ARGB.red(argb), Math.max(ARGB.green(argb), ARGB.blue(argb)));
                    return ARGB.alpha(argb) > 0 && lightest < 30;
                });
    }

    /** Returns the middle of each pixel of a face that a test names. */
    private static List<Vec3> pixels(ModelFaces model, ModelFaces.Face face, PixelTest test) {
        Vec2 from = face.uv().get(0);
        Vec2 to = face.uv().get(2);
        List<Vec3> places = new ArrayList<>();
        for (int v = Math.round(Math.min(from.y, to.y)); v < Math.max(from.y, to.y); v++) {
            for (int u = Math.round(Math.min(from.x, to.x)); u < Math.max(from.x, to.x); u++) {
                if (test.holds(u, v)) {
                    places.add(place(model.at(face, u + 0.5, v + 0.5)));
                }
            }
        }
        return places;
    }

    /** Parts the pixels of the lamps, from the left to the right: between two is a gap. */
    private static List<List<Vec3>> groups(List<Vec3> pixels) {
        List<List<Vec3>> groups = new ArrayList<>();
        double before = Double.POSITIVE_INFINITY;
        for (Vec3 pixel : pixels.stream().sorted((a, b) -> Double.compare(b.y, a.y)).toList()) {
            if (before - pixel.y > 0.3) {
                groups.add(new ArrayList<>());
            }
            groups.getLast().add(pixel);
            before = pixel.y;
        }
        return groups;
    }

    private static boolean isBetween(
            ModelFaces.Face face, ToDoubleFunction<VehicleSpec.Point> axis, double place) {
        var places = face.corners().stream().mapToDouble(axis).summaryStatistics();
        return places.getMin() < place && place < places.getMax();
    }

    /**
     * Returns the gap between the head of a rider and the nearest cube of a Jeep, in blocks; below
     * 0 the head is in it by that much.
     *
     * @param tilt how far he looks down, in degrees
     * @param larger how much larger the head is on each side, in pixels of his skin
     */
    private static double gapToTheHead(
            int variation, String name, int seat, double tilt, double larger) throws IOException {
        VehicleSpec.Point point = VehicleSpec.JEEP.seats().get(seat);
        double up = VehicleSpec.JEEP.seatUp(seat, variation);
        Vec3 neck = new Vec3(point.forward(), point.left(), up + NECK);
        double sin = Math.sin(Math.toRadians(tilt));
        double cos = Math.cos(Math.toRadians(tilt));
        List<Vec3> ways = List.of(new Vec3(cos, 0, -sin), new Vec3(0, 1, 0), new Vec3(sin, 0, cos));

        // The head is a cube of 8 pixels that stands on the neck.
        double half = (4.0 + larger) * PIXEL;
        Vec3 middle = neck.add(ways.get(2).scale(4.0 * PIXEL));
        List<Vec3> corners = new ArrayList<>();
        for (int corner = 0; corner < 8; corner++) {
            corners.add(
                    middle.add(ways.get(0).scale((corner & 1) == 0 ? half : -half))
                            .add(ways.get(1).scale((corner & 2) == 0 ? half : -half))
                            .add(ways.get(2).scale((corner & 4) == 0 ? half : -half)));
        }
        return faces(name, "", face -> true).stream()
                .collect(Collectors.groupingBy(face -> face.bone() + " " + face.cube()))
                .values()
                .stream()
                .mapToDouble(cube -> gap(cube, corners, ways))
                .min()
                .orElseThrow();
    }

    /**
     * Returns the widest gap between a cube of the model and a box, in blocks; below 0 they meet.
     * Two boxes that do not meet have a gap across a side of one of them, or across an edge of
     * each.
     *
     * @param corners the corners of the box
     * @param ways the three ways out of its sides
     */
    private static double gap(List<ModelFaces.Face> cube, List<Vec3> corners, List<Vec3> ways) {
        List<Vec3> all = new ArrayList<>(ways);
        for (ModelFaces.Face face : cube) {
            Vec3 out = place(face.normal());
            all.add(out);
            ways.forEach(way -> all.add(way.cross(out)));
        }

        double widest = Double.NEGATIVE_INFINITY;
        for (Vec3 way : all) {
            if (way.length() < 1.0E-3) {
                continue;
            }
            Vec3 axis = way.normalize();
            var own = corners.stream().mapToDouble(axis::dot).summaryStatistics();
            var other =
                    cube.stream()
                            .flatMap(face -> face.corners().stream())
                            .mapToDouble(corner -> axis.dot(place(corner)))
                            .summaryStatistics();
            double gap = Math.max(other.getMin() - own.getMax(), own.getMin() - other.getMax());
            widest = Math.max(widest, gap);
        }
        return widest;
    }

    private static void assertPlace(Vec3 measured, VehicleSpec.Point expected, double within) {
        assertEquals(measured.x, expected.forward(), within, "forward");
        assertEquals(measured.y, expected.left(), within, "left");
        assertEquals(measured.z, expected.up(), within, "up");
    }

    private static Vec3 middle(ModelFaces.Face face) {
        return middle(face.corners().stream().map(VehicleModelMeasuresTest::place).toList());
    }

    /** Returns the middle between the outermost places. */
    private static Vec3 middle(List<Vec3> places) {
        var forward = places.stream().mapToDouble(place -> place.x).summaryStatistics();
        var left = places.stream().mapToDouble(place -> place.y).summaryStatistics();
        var up = places.stream().mapToDouble(place -> place.z).summaryStatistics();
        return new Vec3(
                (forward.getMin() + forward.getMax()) / 2.0,
                (left.getMin() + left.getMax()) / 2.0,
                (up.getMin() + up.getMax()) / 2.0);
    }

    private static Vec3 place(VehicleSpec.Point point) {
        return new Vec3(point.forward(), point.left(), point.up());
    }

    @FunctionalInterface
    private interface PixelTest {
        boolean holds(int u, int v);
    }
}
