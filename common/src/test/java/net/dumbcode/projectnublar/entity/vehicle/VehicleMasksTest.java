package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The masks that a dye shows through on the number, the seats, the wheels, the soft top and the
 * doors. {@code tools/vehicle-masks/cut_masks.py} cuts them from the artist's textures; run it
 * again after a new export of a model or a texture. The last three have their pixel counts here, so
 * a changed model or texture shows.
 */
class VehicleMasksTest {
    private static final Set<String> SEAT_BONES = Set.of("seats", "backrest_driver");
    private static final Set<String> DOOR_BONES = Set.of("door_left", "door_right");
    private static final Set<String> WHEEL_BONES =
            Set.of("wheel_front_left", "wheel_front_right", "wheel_rear_left", "wheel_rear_right");

    /** A pixel with less colour than this is a hinge, a seat frame or a belt. */
    private static final int MIN_COLOUR = 20;

    private static final double EXACT = 0.002;

    static Stream<Mask> newMasks() {
        return Stream.of(
                new Mask("jeep_roll_bar", "_dye_number"),
                new Mask("jeep_soft_top", "_dye_number"),
                new Mask("jeep_open", "_dye_number"),
                new Mask("jeep_roll_bar", "_dye_seats"),
                new Mask("jeep_soft_top", "_dye_seats"),
                new Mask("jeep_open", "_dye_seats"),
                new Mask("truck_fmtv", "_dye_seats"),
                new Mask("jeep_roll_bar", "_dye_wheels"),
                new Mask("jeep_soft_top", "_dye_wheels"),
                new Mask("jeep_open", "_dye_wheels"),
                new Mask("jeep_soft_top", "_dye_soft_top"));
    }

    // ---- The zones that each model has ----

    /** A place without a row here has no mask, and a dye on it colours the body. */
    @ParameterizedTest
    @CsvSource({
        "jeep_open, _dye_wheels, 4440",
        "jeep_roll_bar, _dye_wheels, 4440",
        "jeep_soft_top, _dye_wheels, 4440",
        "jeep_soft_top, _dye_soft_top, 6028",
        "jeep_open, _dye_doors, 1944",
        "jeep_roll_bar, _dye_doors, 1942",
        "jeep_soft_top, _dye_doors, 1942",
        "truck_fmtv, _dye_doors, 1085"
    })
    void eachMaskHasThePixelsThatWereCountedForIt(String vehicle, String ending, int count)
            throws IOException {
        assertEquals(count, drawn(ModelFaces.image(vehicle + ending)).cardinality());
    }

    @Test
    void theTruckHasNoWheelMask() {
        assertNoMask("truck_fmtv_dye_wheels");
    }

    @Test
    void onlyTheSoftTopJeepHasASoftTopMask() {
        assertNoMask("jeep_roll_bar_dye_soft_top");
        assertNoMask("jeep_open_dye_soft_top");
        assertNoMask("truck_fmtv_dye_soft_top");
    }

    private static void assertNoMask(String name) {
        String path = "/assets/projectnublar/textures/entity/vehicle/" + name + ".png";
        assertNull(VehicleMasksTest.class.getResource(path), path);
    }

    /**
     * The mask of the body holds the doors too, so doors with no dye have the colour of the body.
     * The greys are the same, so doors in the dye of the body look as the body does.
     */
    @ParameterizedTest
    @ValueSource(strings = {"jeep_roll_bar", "jeep_soft_top", "jeep_open", "truck_fmtv"})
    void theDoorMaskIsThePartOfTheBodyMaskThatOnlyTheDoorsShow(String name) throws IOException {
        BufferedImage body = ModelFaces.image(name + "_dye_body");
        BufferedImage doors = ModelFaces.image(name + "_dye_doors");
        List<ModelFaces.Face> own = facesOf(ModelFaces.of(name), DOOR_BONES);
        List<ModelFaces.Face> others = new ArrayList<>(ModelFaces.of(name).faces());
        others.removeAll(own);

        BitSet expected = pixels(own, body);
        expected.and(drawn(body));
        expected.andNot(pixels(others, body));
        assertEquals(expected, drawn(doors));
        expected.stream()
                .forEach(pixel -> {
                    int u = pixel % body.getWidth();
                    int v = pixel / body.getWidth();
                    assertEquals(body.getRGB(u, v), doors.getRGB(u, v), () -> u + ", " + v);
                });
    }

    // ---- The pixels ----

    @ParameterizedTest
    @ValueSource(strings = {"jeep_roll_bar", "jeep_soft_top", "jeep_open"})
    void everyPixelOfANumberMaskLiesOnOneOfItsThreeFaces(String name) throws IOException {
        BufferedImage mask = ModelFaces.image(name + "_dye_number");
        List<ModelFaces.Face> faces = letteredFaces(ModelFaces.of(name));
        assertEquals(3, faces.size(), "faces with lettering");

        BitSet outside = drawn(mask);
        for (ModelFaces.Face face : faces) {
            BitSet shown = pixels(List.of(face), mask);
            assertTrue(shown.intersects(drawn(mask)), () -> "no lettering on " + face);
            outside.andNot(shown);
        }
        assertEquals(new BitSet(), outside);
    }

    @ParameterizedTest
    @ValueSource(strings = {"jeep_roll_bar", "jeep_soft_top", "jeep_open", "truck_fmtv"})
    void everyPixelOfASeatMaskLiesOnAFaceOfTheSeatBones(String name) throws IOException {
        BufferedImage mask = ModelFaces.image(name + "_dye_seats");

        BitSet outside = drawn(mask);
        outside.andNot(pixels(seatFaces(ModelFaces.of(name)), mask));
        assertEquals(new BitSet(), outside);
    }

    /** Else a dye would colour a second place of the vehicle. */
    @ParameterizedTest
    @MethodSource("newMasks")
    void noFaceOfAnotherBoneShowsAPixelOfANewMask(Mask cut) throws IOException {
        BufferedImage mask = ModelFaces.image(cut.file());
        ModelFaces model = ModelFaces.of(cut.vehicle());

        List<ModelFaces.Face> own = cut.faces(model);
        List<ModelFaces.Face> others = new ArrayList<>(model.faces());
        others.removeAll(own);
        assertFalse(own.isEmpty());
        assertFalse(others.isEmpty());
        assertFalse(pixels(others, mask).intersects(drawn(mask)));
    }

    /**
     * Two zones that share a pixel would lie in each other, and the later one would win. The doors
     * do that on purpose, so they are not here.
     */
    @ParameterizedTest
    @ValueSource(strings = {"jeep_roll_bar", "jeep_soft_top", "jeep_open", "truck_fmtv"})
    void noPixelIsInTwoMasks(String name) throws IOException {
        List<String> endings = new ArrayList<>(List.of("_dye_body", "_dye_seats"));
        if (name.startsWith("jeep")) {
            endings.addAll(List.of("_dye_stripes", "_dye_number", "_dye_wheels"));
        }
        if (name.equals("jeep_soft_top")) {
            endings.add("_dye_soft_top");
        }

        BitSet taken = new BitSet();
        for (String ending : endings) {
            BitSet mask = drawn(ModelFaces.image(name + ending));
            assertFalse(taken.intersects(mask), ending);
            taken.or(mask);
        }
    }

    @ParameterizedTest
    @MethodSource("newMasks")
    void noNewMaskIsEmptyAndNoPixelOfOneIsGreyInTheTexture(Mask cut) throws IOException {
        BufferedImage mask = ModelFaces.image(cut.file());
        ModelFaces model = ModelFaces.of(cut.vehicle());

        BitSet drawn = drawn(mask);
        assertFalse(drawn.isEmpty());
        drawn.stream()
                .forEach(pixel -> {
                    int u = pixel % mask.getWidth();
                    int v = pixel / mask.getWidth();
                    assertTrue(isColoured(model.argb(u, v)), () -> u + ", " + v);
                });
    }

    /** A new export of a model needs a new cut: else a part of its seats would take no dye. */
    @ParameterizedTest
    @MethodSource("newMasks")
    void noColouredPixelOfAZoneIsMissing(Mask cut) throws IOException {
        BufferedImage mask = ModelFaces.image(cut.file());
        ModelFaces model = ModelFaces.of(cut.vehicle());

        BitSet missing = pixels(cut.faces(model), mask);
        missing.andNot(drawn(mask));
        if (cut.isOfTheNumber()) {
            missing.andNot(drawn(ModelFaces.image(cut.vehicle() + "_dye_body")));
            missing.andNot(drawn(ModelFaces.image(cut.vehicle() + "_dye_stripes")));
        }
        missing.stream()
                .forEach(pixel -> {
                    int u = pixel % mask.getWidth();
                    int v = pixel / mask.getWidth();
                    assertFalse(isColoured(model.argb(u, v)), () -> u + ", " + v);
                });
    }

    /** So a dye keeps the painted shading. The hood, the two sides and the seats are one each. */
    @ParameterizedTest
    @MethodSource("newMasks")
    void theBrightestShadeOfEachFaceGroupIsTwoHundredThirtyAndADarkerShadeIsDarker(Mask cut)
            throws IOException {
        BufferedImage mask = ModelFaces.image(cut.file());
        ModelFaces model = ModelFaces.of(cut.vehicle());

        for (List<ModelFaces.Face> group : cut.groups(model)) {
            // The grey of the mask for each shade of the texture, the darkest shade first.
            TreeMap<Integer, Integer> greys = new TreeMap<>();
            BitSet pixels = pixels(group, mask);
            pixels.and(drawn(mask));
            for (int pixel = pixels.nextSetBit(0);
                    pixel >= 0;
                    pixel = pixels.nextSetBit(pixel + 1)) {
                int u = pixel % mask.getWidth();
                int v = pixel / mask.getWidth();
                int grey = grey(mask.getRGB(u, v));
                Integer other = greys.put(brightness(model.argb(u, v)), grey);
                assertTrue(other == null || other == grey, () -> u + ", " + v);
            }

            assertFalse(greys.isEmpty(), "a group with no pixel");
            assertEquals(230, greys.lastEntry().getValue());
            int darker = 0;
            for (Map.Entry<Integer, Integer> shade : greys.entrySet()) {
                assertTrue(shade.getValue() > darker, () -> "shade " + shade);
                darker = shade.getValue();
            }
        }
    }

    // ---- Which faces a mask belongs to ----

    /**
     * One of the masks that show a zone of their own.
     *
     * @param vehicle the name of the model and its texture
     * @param ending the ending of the mask
     */
    record Mask(String vehicle, String ending) {
        String file() {
            return vehicle + ending;
        }

        boolean isOfTheNumber() {
            return ending.equals("_dye_number");
        }

        List<ModelFaces.Face> faces(ModelFaces model) throws IOException {
            return switch (ending) {
                case "_dye_number" -> letteredFaces(model);
                case "_dye_seats" -> seatFaces(model);
                case "_dye_wheels" -> facesOf(model, WHEEL_BONES);
                case "_dye_soft_top" -> softTopFaces(model);
                default -> throw new IllegalArgumentException(ending);
            };
        }

        /** The faces whose brightest shade counts together. */
        List<List<ModelFaces.Face>> groups(ModelFaces model) throws IOException {
            return isOfTheNumber()
                    ? List.of(
                            bodyFaces(model, VehicleMasksTest::isSidePanel),
                            bodyFaces(model, VehicleMasksTest::isHood))
                    : List.of(faces(model));
        }
    }

    private static List<ModelFaces.Face> facesOf(ModelFaces model, Set<String> bones) {
        return model.faces().stream().filter(face -> bones.contains(face.bone())).toList();
    }

    /** The canvas and its two bows: the faces of the body that no other Jeep has. */
    private static List<ModelFaces.Face> softTopFaces(ModelFaces model) throws IOException {
        Set<List<VehicleSpec.Point>> others = new HashSet<>();
        for (String name : List.of("jeep_roll_bar", "jeep_open")) {
            ModelFaces.of(name).faces().forEach(face -> others.add(face.corners()));
        }
        return bodyFaces(model, face -> !others.contains(face.corners()));
    }

    private static List<ModelFaces.Face> seatFaces(ModelFaces model) {
        return facesOf(model, SEAT_BONES);
    }

    private static List<ModelFaces.Face> letteredFaces(ModelFaces model) {
        return bodyFaces(model, face -> isSidePanel(face) || isHood(face));
    }

    private static List<ModelFaces.Face> bodyFaces(
            ModelFaces model, Predicate<ModelFaces.Face> filter) {
        return model.bodyFaces().stream().filter(filter).toList();
    }

    /** The outer face of the panel ahead of a door, 1.05 blocks from the middle of the Jeep. */
    private static boolean isSidePanel(ModelFaces.Face face) {
        return face.corners().stream()
                        .allMatch(corner -> Math.abs(Math.abs(corner.left()) - 1.05) < EXACT)
                && Math.abs(extent(face, VehicleSpec.Point::up) - 0.9625) < EXACT
                && Math.abs(extent(face, VehicleSpec.Point::forward) - 0.62125) < EXACT;
    }

    /** The top of the hood: 1.645 blocks wide and 1.321 long, and it slopes 5.6 degrees. */
    private static boolean isHood(ModelFaces.Face face) {
        return face.side() == Direction.UP
                && Math.abs(extent(face, VehicleSpec.Point::left) - 1.645) < EXACT
                && Math.abs(extent(face, VehicleSpec.Point::forward) - 1.315) < EXACT;
    }

    private static double extent(ModelFaces.Face face, ToDoubleFunction<VehicleSpec.Point> axis) {
        var places = face.corners().stream().mapToDouble(axis).summaryStatistics();
        return places.getMax() - places.getMin();
    }

    // ---- Pixels: the index of a pixel is u + v x width ----

    /** Returns each pixel that at least one of the faces shows, also in part. */
    private static BitSet pixels(List<ModelFaces.Face> faces, BufferedImage image) {
        BitSet pixels = new BitSet();
        for (ModelFaces.Face face : faces) {
            var across = face.uv().stream().mapToDouble(corner -> corner.x).summaryStatistics();
            var down = face.uv().stream().mapToDouble(corner -> corner.y).summaryStatistics();
            int left = (int) Math.floor(across.getMin() + EXACT);
            int right = (int) Math.ceil(across.getMax() - EXACT);
            for (int v = (int) Math.floor(down.getMin() + EXACT);
                    v < Math.ceil(down.getMax() - EXACT);
                    v++) {
                pixels.set(left + v * image.getWidth(), right + v * image.getWidth());
            }
        }
        return pixels;
    }

    /** Returns the pixels that the game draws of an image. */
    private static BitSet drawn(BufferedImage image) {
        BitSet pixels = new BitSet();
        for (int v = 0; v < image.getHeight(); v++) {
            for (int u = 0; u < image.getWidth(); u++) {
                pixels.set(u + v * image.getWidth(), ARGB.alpha(image.getRGB(u, v)) != 0);
            }
        }
        return pixels;
    }

    private static boolean isColoured(int argb) {
        int darkest = Math.min(ARGB.red(argb), Math.min(ARGB.green(argb), ARGB.blue(argb)));
        return ARGB.alpha(argb) == 255 && brightness(argb) - darkest >= MIN_COLOUR;
    }

    private static int brightness(int argb) {
        return Math.max(ARGB.red(argb), Math.max(ARGB.green(argb), ARGB.blue(argb)));
    }

    /** Returns the shade of a mask pixel; any other colour than an opaque grey fails. */
    private static int grey(int argb) {
        int grey = ARGB.blue(argb);
        assertEquals(ARGB.color(255, grey, grey, grey), argb);
        return grey;
    }
}
