package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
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
 * seats, the rear lamps and the exhaust. After a new export a test here fails when a place needs a
 * new measure.
 *
 * <p>A {@link Vec3} of this test is a place in the frame of the vehicle: forward, left and up.
 */
class VehicleModelMeasuresTest {
    /** The table gives two decimals. */
    private static final double MEASURE = 0.02;

    /** Half the width of a player's head as the game draws it: 8 of his pixels. */
    private static final double HALF_HEAD = 0.235;

    /** A sitting player's head, in blocks above his cushion. He is drawn 1.876 blocks high. */
    private static final double CHIN = 0.807;

    private static final double CROWN = 1.276;

    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "2, jeep_soft_top", "3, jeep_open", "1, truck_fmtv"})
    void everySeatPointLiesOnACushionOfTheSeatsBone(int variation, String name) throws IOException {
        VehicleSpec spec = name.startsWith("jeep") ? VehicleSpec.JEEP : VehicleSpec.TRUCK;
        List<ModelFaces.Face> cushions = faces(name, "seats", face -> face.normal().up() > 0.999);

        for (int seat = 0; seat < spec.seats().size(); seat++) {
            VehicleSpec.Point point = spec.seats().get(seat);
            double up = spec.seatUp(seat, variation);
            assertTrue(
                    cushions.stream()
                            .anyMatch(cushion ->
                                    isBetween(cushion, VehicleSpec.Point::forward, point.forward())
                                            && isBetween(
                                                    cushion, VehicleSpec.Point::left, point.left())
                                            && Math.abs(middle(cushion).z - up) < 0.03),
                    "seat " + seat);
        }
    }

    /**
     * Straight ahead. The canvas of the soft top is 0.017 above the two heads and the roll bars are
     * 0.018 beside them, so no rear seat goes higher or farther out.
     */
    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "2, jeep_soft_top", "3, jeep_open"})
    void theHeadsOfTheRearRidersTouchNoCubeOfAnyJeepModel(int variation, String name)
            throws IOException {
        Collection<List<ModelFaces.Face>> cubes =
                faces(name, "", face -> true).stream()
                        .collect(Collectors.groupingBy(face -> face.bone() + " " + face.cube()))
                        .values();
        for (int seat = 2; seat < 4; seat++) {
            VehicleSpec.Point point = VehicleSpec.JEEP.seats().get(seat);
            double up = VehicleSpec.JEEP.seatUp(seat, variation);
            Vec3 middle = new Vec3(point.forward(), point.left(), up + (CHIN + CROWN) / 2.0);
            Vec3 half = new Vec3(HALF_HEAD, HALF_HEAD, (CROWN - CHIN) / 2.0);
            for (List<ModelFaces.Face> cube : cubes) {
                assertTrue(
                        gap(cube, middle, half) > 0.01,
                        () -> "the head at " + middle + " touches " + cube.getFirst());
            }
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

    /** The lamps of the open Jeep are 0.04 higher than those of the two others. */
    @ParameterizedTest
    @CsvSource({"jeep_roll_bar", "jeep_soft_top", "jeep_open", "truck_fmtv"})
    void theTailLampsOfEachModelAreWhereTheSpecHasThem(String name) throws IOException {
        VehicleSpec spec = name.startsWith("jeep") ? VehicleSpec.JEEP : VehicleSpec.TRUCK;
        List<List<Vec3>> lamps = groups(shining(name));
        assertEquals(spec.tailLamps().size(), lamps.size());

        for (VehicleSpec.Point lamp : spec.tailLamps()) {
            Vec3 nearest = middle(lamps.getFirst());
            for (List<Vec3> pixels : lamps) {
                Vec3 middle = middle(pixels);
                if (Math.abs(middle.y - lamp.left()) < Math.abs(nearest.y - lamp.left())) {
                    nearest = middle;
                }
            }
            assertPlace(nearest, lamp, 0.05);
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

    /** Returns the middle of every pixel of the model that glows with the rear lamps. */
    private static List<Vec3> shining(String name) throws IOException {
        ModelFaces model = ModelFaces.of(name);
        BufferedImage mask = ModelFaces.image(name + "_lamps_tail");
        List<Vec3> places = new ArrayList<>();
        for (ModelFaces.Face face : model.faces()) {
            places.addAll(pixels(model, face, (u, v) -> ARGB.alpha(mask.getRGB(u, v)) > 0));
        }
        return places;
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
     * Returns the widest gap between a cube of the model and an upright box, in blocks; below 0
     * they meet. Two boxes that do not meet have a gap across a side of one of them, or across an
     * edge of each.
     */
    private static double gap(List<ModelFaces.Face> cube, Vec3 middle, Vec3 half) {
        List<Vec3> own = List.of(new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, 0, 1));
        List<Vec3> ways = new ArrayList<>(own);
        for (ModelFaces.Face face : cube) {
            Vec3 out = place(face.normal());
            ways.add(out);
            own.forEach(axis -> ways.add(axis.cross(out)));
        }

        double widest = Double.NEGATIVE_INFINITY;
        for (Vec3 way : ways) {
            if (way.length() < 1.0E-3) {
                continue;
            }
            Vec3 axis = way.normalize();
            double reach =
                    Math.abs(axis.x) * half.x
                            + Math.abs(axis.y) * half.y
                            + Math.abs(axis.z) * half.z;
            var places =
                    cube.stream()
                            .flatMap(face -> face.corners().stream())
                            .mapToDouble(corner -> place(corner).subtract(middle).dot(axis))
                            .summaryStatistics();
            widest = Math.max(widest, Math.max(places.getMin(), -places.getMax()) - reach);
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
