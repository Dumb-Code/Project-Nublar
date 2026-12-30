package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The areas that a click with a dye looks for, against the model files and the masks. After a new
 * export of a model a test here fails when the areas of {@link DyeAreas} need a new measure.
 *
 * <p>A {@link Vec3} of this test is a place in the frame of the vehicle: forward, left and up.
 */
class DyeTargetTest {
    private static final double MARGIN = 0.15;

    /** The textures of both vehicles are this many pixels wide and high. */
    private static final int TEXTURE_SIZE = 512;

    private static final int SOFT_TOP = 2;

    // ---- The areas ----

    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "2, jeep_soft_top", "3, jeep_open"})
    void theNumberBoxesOfTheAimAreTheLetteringOfTheModelWithItsMargin(int variation, String name)
            throws IOException {
        List<Vec3> lettering = lettering(name, List.of(Vec2.ZERO, Vec2.UNIT_X, Vec2.UNIT_Y));
        assertFalse(lettering.isEmpty());

        int found = 0;
        for (DyeAim.Plate plate : numbers(DyeAreas.jeep(variation, true, true))) {
            Vec3 length = way(plate.halfLength());
            Vec3 width = way(plate.halfWidth());
            Vec3 out = length.cross(width).normalize();
            List<Vec3> own =
                    lettering.stream()
                            .map(place -> place.subtract(way(plate.middle())))
                            .filter(place -> Math.abs(place.dot(out)) < 0.005)
                            .toList();
            found += own.size();
            assertSpan(own, length);
            assertSpan(own, width);
        }
        assertEquals(lettering.size(), found, "corners of lettering that lie on an area");
    }

    /** The lettering ends 0.15 before the edge of the area; on the hood of one model 0.19. */
    private static void assertSpan(List<Vec3> places, Vec3 half) {
        double end = half.length() - MARGIN;
        double least =
                places.stream().mapToDouble(p -> p.dot(half.normalize())).min().orElseThrow();
        double most = places.stream().mapToDouble(p -> p.dot(half.normalize())).max().orElseThrow();
        assertEquals(-end, least, 0.03);
        assertEquals(end, most, 0.045);
    }

    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "3, jeep_open"})
    void theMiddleOfEachSeatBoxOfTheAimLiesInACubeOfTheSeatBones(int variation, String name)
            throws IOException {
        Collection<List<ModelFaces.Face>> cubes =
                ModelFaces.of(name).faces().stream()
                        .filter(DyeTargetTest::isOfASeat)
                        .collect(Collectors.groupingBy(face -> face.bone() + face.cube()))
                        .values();
        List<DyeAim.Box> seats = seats(variation);
        assertEquals(6, seats.size());

        for (DyeAim.Box seat : seats) {
            Vec3 middle = way(seat.low()).add(way(seat.high())).scale(0.5);
            assertTrue(cubes.stream().anyMatch(cube -> holds(cube, middle)), seat::toString);
        }
    }

    /** So a wider bench in a new model does not keep an edge that takes no dye. */
    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "3, jeep_open"})
    void theSeatAreasEndWhereTheSeatBonesEnd(int variation, String name) throws IOException {
        List<Vec3> bones =
                ModelFaces.of(name).faces().stream()
                        .filter(DyeTargetTest::isOfASeat)
                        .flatMap(face -> face.corners().stream())
                        .map(DyeTargetTest::way)
                        .toList();
        List<Vec3> areas =
                seats(variation).stream()
                        .flatMap(seat -> Stream.of(way(seat.low()), way(seat.high())))
                        .toList();

        // The rear bench, the driver's seat and the passenger's seat.
        assertSameEnds(bones, areas, place -> place.x < -1.2);
        assertSameEnds(bones, areas, place -> place.x > -1.2 && place.y > 0.0);
        assertSameEnds(bones, areas, place -> place.x > -1.2 && place.y < 0.0);
    }

    private static void assertSameEnds(
            List<Vec3> bones, List<Vec3> areas, Predicate<Vec3> ofOneSeat) {
        AABB model = around(bones.stream().filter(ofOneSeat).toList());
        AABB aim = around(areas.stream().filter(ofOneSeat).toList());
        for (Direction side : Direction.values()) {
            assertEquals(end(model, side), end(aim, side), 0.03, () -> side + " of " + model);
        }
    }

    private static AABB around(List<Vec3> places) {
        return places.stream()
                .map(place -> new AABB(place, place))
                .reduce(AABB::minmax)
                .orElseThrow();
    }

    private static double end(AABB box, Direction side) {
        return side.getAxisDirection() == Direction.AxisDirection.POSITIVE
                ? box.max(side.getAxis())
                : box.min(side.getAxis());
    }

    /** Whether a place is behind every face of a cube. */
    private static boolean holds(List<ModelFaces.Face> cube, Vec3 place) {
        Vec3 inside =
                cube.stream()
                        .flatMap(face -> face.corners().stream())
                        .map(DyeTargetTest::way)
                        .reduce(Vec3.ZERO, Vec3::add)
                        .scale(1.0 / (4 * cube.size()));
        return cube.stream()
                .map(Quad::of)
                .allMatch(face ->
                        face.out().dot(place.subtract(face.corner()))
                                        * face.out().dot(inside.subtract(face.corner()))
                                >= 0.0);
    }

    // ---- Clicks ----

    /**
     * A player beside the Jeep hits the number wherever he aims at its pixels: on the sides from
     * the ground, upright and bent down, and on the hood from a horse and from a block.
     */
    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "2, jeep_soft_top", "3, jeep_open"})
    void everyPixelOfTheLetteringIsFoundFromOneToThreeBlocksAway(int variation, String name)
            throws IOException {
        DyeAim.Shape jeep = DyeAreas.jeep(variation, true, true);
        for (Vec3 pixel : lettering(name, List.of(new Vec2(0.5F, 0.5F)))) {
            boolean onTheHood = Math.abs(pixel.y) < 1.0;
            double[] heights = onTheHood ? new double[] {2.46, 2.62} : new double[] {1.27, 1.62};
            // Farther back a mirror stands before the hood.
            double farthestBack = onTheHood ? 0.0 : -1.0;
            for (double up : heights) {
                for (double away = 1.0; away <= 3.0; away += 1.0) {
                    for (double along = farthestBack; along <= 1.0; along += 1.0) {
                        double side = Math.copySign(1.05 + away, pixel.y);
                        Vec3 eye = new Vec3(pixel.x + along, side, up);
                        assertEquals(DyeAim.Target.NUMBER, aim(jeep, eye, pixel), eye::toString);
                    }
                }
            }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 3})
    void withAnOpenRoofASeatIsReachedOverTheDoorAndNotThroughIt(int variation) {
        DyeAim.Shape jeep = DyeAreas.jeep(variation, true, true);
        Vec3 eye = new Vec3(-0.85, 3.0, 1.62);

        assertEquals(DyeAim.Target.SEATS, aim(jeep, eye, new Vec3(-0.85, 0.92, 1.75)));
        assertEquals(DyeAim.Target.DOORS, aim(jeep, eye, new Vec3(-0.85, 0.57, 1.05)));
    }

    @Test
    void underTheSoftTopNoSeatIsReached() {
        DyeAim.Shape jeep = DyeAreas.jeep(SOFT_TOP, true, true);
        Vec3 eye = new Vec3(-0.85, 3.0, 1.62);

        assertEquals(DyeAim.Target.SOFT_TOP, aim(jeep, eye, new Vec3(-0.85, 0.92, 1.75)));
        assertEquals(DyeAim.Target.NUMBER, aim(jeep, eye, new Vec3(0.76, 1.05, 1.33)));
        // The windscreen has no colour of its own.
        Vec3 onABlock = new Vec3(2.9, 0.3, 2.62);
        assertEquals(DyeAim.Target.NONE, aim(jeep, onABlock, new Vec3(-0.65, 0.3, 2.0)));
    }

    /** Also under the soft top: the canvas ends over the opening. */
    @ParameterizedTest
    @ValueSource(ints = {1, SOFT_TOP, 3})
    void aFrontSeatIsReachedThroughTheOpeningOfADoorThatIsOff(int variation) {
        Vec3 leftEye = new Vec3(-0.4, 3.0, 1.62);
        Vec3 leftSeat = new Vec3(-0.5, 0.57, 1.05);
        Vec3 rightEye = new Vec3(-0.6, -3.0, 1.62);
        Vec3 rightSeat = new Vec3(-0.85, -0.6, 1.3);

        DyeAim.Shape noLeftDoor = DyeAreas.jeep(variation, false, true);
        assertEquals(DyeAim.Target.SEATS, aim(noLeftDoor, leftEye, leftSeat));
        assertEquals(DyeAim.Target.DOORS, aim(noLeftDoor, rightEye, rightSeat));
        DyeAim.Shape noRightDoor = DyeAreas.jeep(variation, true, false);
        assertEquals(DyeAim.Target.DOORS, aim(noRightDoor, leftEye, leftSeat));
        assertEquals(DyeAim.Target.SEATS, aim(noRightDoor, rightEye, rightSeat));
    }

    @Test
    void aSeatOfTheTruckIsReachedThroughTheOpeningOfADoorThatIsOff() {
        Vec3 eye = new Vec3(1.0, 2.6, 1.62);
        Vec3 seat = new Vec3(-0.4, 0.7, 2.7);

        assertEquals(DyeAim.Target.DOORS, aim(DyeAreas.truck(true, true), eye, seat));
        assertEquals(DyeAim.Target.SEATS, aim(DyeAreas.truck(false, true), eye, seat));
    }

    /** From the left, from the right, and from above over the hood. */
    @ParameterizedTest
    @ValueSource(ints = {1, SOFT_TOP, 3})
    void aClickOnTheStripeIsTheStripes(int variation) {
        DyeAim.Shape jeep = DyeAreas.jeep(variation, true, true);
        Vec3 left = new Vec3(0.76, 3.05, 1.62);
        Vec3 right = new Vec3(0.76, -3.05, 1.62);
        Vec3 above = new Vec3(0.7, 2.6, 2.62);

        assertEquals(DyeAim.Target.STRIPES, aim(jeep, left, new Vec3(0.76, 1.045, 0.9)));
        assertEquals(DyeAim.Target.STRIPES, aim(jeep, right, new Vec3(0.76, -1.045, 0.9)));
        assertEquals(DyeAim.Target.STRIPES, aim(jeep, above, new Vec3(0.7, 0.6, 1.786)));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, SOFT_TOP, 3})
    void theNumberInsideTheStripeIsStillTheNumber(int variation) {
        DyeAim.Shape jeep = DyeAreas.jeep(variation, true, true);
        for (double side : new double[] {1.0, -1.0}) {
            Vec3 eye = new Vec3(0.76, 3.05 * side, 1.62);
            Vec3 number = new Vec3(0.76, 1.05 * side, 1.33);
            Vec3 stripe = new Vec3(0.76, 1.045 * side, 0.9);
            assertEquals(DyeAim.Target.NUMBER, aim(jeep, eye, number));
            assertEquals(DyeAim.Target.STRIPES, aim(jeep, eye, stripe));
        }
    }

    /** Beside each wheel of the Jeep. Those of the truck have no coloured part. */
    @Test
    void aClickOnAWheelIsTheWheels() {
        assertEquals(4, clicksOnWheels(VehicleKind.JEEP, DyeAim.Target.WHEELS));
        assertEquals(6, clicksOnWheels(VehicleKind.TRUCK, DyeAim.Target.NONE));
    }

    /** Returns at how many wheels a player who looks at the hub from beside it finds a target. */
    private static long clicksOnWheels(VehicleKind kind, DyeAim.Target expected) {
        VehicleSpec spec = kind.spec();
        DyeAim.Shape shape =
                kind == VehicleKind.JEEP
                        ? DyeAreas.jeep(1, true, true)
                        : DyeAreas.truck(true, true);
        return IntStream.range(0, spec.wheelCount())
                .filter(wheel -> {
                    double side = Math.signum(spec.wheelLeft()[wheel]);
                    double outside = spec.wheelLeft()[wheel] + side * spec.tyreWidth() / 2.0;
                    double forward = spec.wheelForward()[wheel];
                    Vec3 eye = new Vec3(forward, outside + 2.0 * side, 1.62);
                    Vec3 hub = new Vec3(forward, outside, spec.wheelRadius());
                    return aim(shape, eye, hub) == expected;
                })
                .count();
    }

    /** On a side, on the roof and on the rear; the other Jeeps have no canvas. */
    @Test
    void aClickOnTheCanvasIsTheSoftTop() {
        DyeAim.Shape jeep = DyeAreas.jeep(SOFT_TOP, true, true);
        Vec3 beside = new Vec3(-1.8, 2.6, 1.62);
        Vec3 over = new Vec3(-1.1, 2.6, 3.62);
        Vec3 behind = new Vec3(-5.2, 0.5, 1.62);

        assertEquals(DyeAim.Target.SOFT_TOP, aim(jeep, beside, new Vec3(-1.8, 1.05, 2.0)));
        assertEquals(DyeAim.Target.SOFT_TOP, aim(jeep, over, new Vec3(-1.1, 0.5, 2.65)));
        assertEquals(DyeAim.Target.SOFT_TOP, aim(jeep, behind, new Vec3(-2.5, 0.5, 2.1)));
        DyeAim.Shape rollBar = DyeAreas.jeep(1, true, true);
        assertEquals(DyeAim.Target.NONE, aim(rollBar, over, new Vec3(-1.1, 0.5, 2.65)));
    }

    @ParameterizedTest
    @ValueSource(doubles = {1.0, -1.0})
    void aClickOnADoorIsTheDoors(double side) {
        Vec3 besideJeep = new Vec3(-0.85, 3.05 * side, 1.62);
        Vec3 jeepDoor = new Vec3(-0.5, 1.05 * side, 1.2);
        for (int variation = 1; variation <= 3; variation++) {
            DyeAim.Shape jeep = DyeAreas.jeep(variation, true, true);
            assertEquals(DyeAim.Target.DOORS, aim(jeep, besideJeep, jeepDoor));
        }
        Vec3 besideTruck = new Vec3(0.3, 3.9 * side, 1.62);
        Vec3 truckDoor = new Vec3(0.4, 1.6 * side, 2.4);
        assertEquals(DyeAim.Target.DOORS, aim(DyeAreas.truck(true, true), besideTruck, truckDoor));
    }

    /**
     * The ray goes over the solid boxes of the open Jeep, which end at 1.75. The canvas of the soft
     * top stands before the backrest.
     */
    @ParameterizedTest
    @CsvSource({"1, 1.0", "2, 0.9394", "3, 1.0"})
    void theTopOfABackrestIsAsFarAwayAsItIsAimed(int variation, double expected) {
        double[] eye = {-0.95, 3.05, 1.62};
        double[] look = {0.0, -2.13, 0.36};

        double distance = DyeAim.distance(DyeAreas.jeep(variation, true, true), eye, look);
        assertEquals(expected, distance, 1.0E-4);
    }

    /**
     * Each ray goes on to a seat or, past the mirror, to the lettering on the hood. The mirrors are
     * on the body, so they are there with and without the doors.
     */
    @Test
    void theSpareWheelARollAndAMirrorHideWhatIsBehindThem() {
        DyeAim.Shape jeep = DyeAreas.jeep(3, true, true);

        Vec3 behind = new Vec3(-5.0, 0.0, 1.62);
        assertEquals(DyeAim.Target.NONE, aim(jeep, behind, new Vec3(-2.0, 0.0, 1.70)));
        Vec3 beside = new Vec3(-1.7, 3.0, 1.62);
        assertEquals(DyeAim.Target.NONE, aim(jeep, beside, new Vec3(-2.0, 0.45, 1.70)));
        Vec3 onAHorse = new Vec3(-1.2, 2.6, 2.46);
        Vec3 lettering = new Vec3(1.45, 0.3, 1.71);
        Vec3 besideTheArm = new Vec3(0.27, 3.0, 1.81);
        Vec3 arm = new Vec3(0.27, 1.2, 1.81);
        for (boolean hasDoors : new boolean[] {true, false}) {
            DyeAim.Shape open = DyeAreas.jeep(3, hasDoors, hasDoors);
            for (double side : new double[] {1.0, -1.0}) {
                Vec3 to = new Vec3(1.0, side, 1.0);
                assertEquals(
                        DyeAim.Target.STRIPES,
                        aim(open, onAHorse.multiply(to), lettering.multiply(to)));
                assertEquals(
                        DyeAim.Target.NONE, aim(open, besideTheArm.multiply(to), arm.multiply(to)));
            }
        }
    }

    /**
     * Looks from many places round the Jeep at many places on it. Each place that the player sees
     * takes the dye itself. A few rays may miss: the areas are boxes and fields, and the parts of
     * the model are not. Of the canvas he sees some from inside, through the windscreen.
     */
    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "2, jeep_soft_top", "3, jeep_open"})
    void aDyeColoursWhatThePlayerSees(int variation, String name) throws IOException {
        DyeAim.Shape jeep = DyeAreas.jeep(variation, true, true);
        Tally tally = tally(name, jeep, List.of(), eyes(), aimedPlaces());

        tally.assertFound(DyeAim.Target.NONE, 2500, 0.98);
        tally.assertFound(DyeAim.Target.STRIPES, 900, 0.90);
        tally.assertFound(DyeAim.Target.DOORS, 1500, 0.90);
        tally.assertFound(DyeAim.Target.WHEELS, 300, 0.90);
        if (variation == SOFT_TOP) {
            tally.assertFound(DyeAim.Target.SOFT_TOP, 2000, 0.90);
            assertEquals(0, tally.found(DyeAim.Target.SEATS), tally::toString);
        } else {
            tally.assertFound(DyeAim.Target.SEATS, 1000, 0.95);
        }
    }

    /**
     * The same for the cab of the truck, with both doors on and with both off. The player also sees
     * a little of the ceiling through the windows.
     */
    @Test
    void aDyeOnTheCabOfTheTruckColoursWhatThePlayerSees() throws IOException {
        List<Vec3> eyes = eyesBesideTheCab();
        List<Vec3> places = placesOfTheCab();
        Tally closed = tally("truck_fmtv", DyeAreas.truck(true, true), List.of(), eyes, places);
        closed.assertFound(DyeAim.Target.NONE, 4000, 0.92);
        closed.assertFound(DyeAim.Target.DOORS, 3000, 0.95);
        assertEquals(0, closed.found(DyeAim.Target.SEATS), closed::toString);

        List<String> doors = List.of("door_left", "door_right");
        Tally open = tally("truck_fmtv", DyeAreas.truck(false, false), doors, eyes, places);
        open.assertFound(DyeAim.Target.NONE, 4000, 0.98);
        open.assertFound(DyeAim.Target.SEATS, 600, 0.90);
        assertEquals(0, open.seen(DyeAim.Target.DOORS), open::toString);
    }

    /**
     * Compares what a player sees with what his dye colours.
     *
     * @param name the name of the model
     * @param shape its areas
     * @param off the bones of the parts that are off
     * @param eyes the places of his eye
     * @param aimed the places that he looks at from each of them
     */
    private static Tally tally(
            String name, DyeAim.Shape shape, List<String> off, List<Vec3> eyes, List<Vec3> aimed)
            throws IOException {
        ModelFaces model = ModelFaces.of(name);
        List<Quad> quads =
                model.faces().stream()
                        .filter(face -> !off.contains(face.bone()))
                        .map(Quad::of)
                        .toList();
        Masks masks = Masks.of(name);
        Tally tally =
                new Tally(new EnumMap<>(DyeAim.Target.class), new EnumMap<>(DyeAim.Target.class));
        for (Vec3 eye : eyes) {
            for (Vec3 place : aimed) {
                Seen seen = firstSeen(model, quads, eye, place);
                DyeAim.Target drawn = seen == null ? null : masks.at(seen);
                boolean isPaint = drawn == DyeAim.Target.NONE || drawn == DyeAim.Target.STRIPES;
                // A click beside the lettering counts for the number.
                if (drawn != null && !(isPaint && isNearANumber(shape, seen.place()))) {
                    tally.add(drawn, aim(shape, eye, place));
                }
            }
        }
        return tally;
    }

    /** Twelve places round the Jeep, two blocks from its body, for three heights of the eye. */
    private static List<Vec3> eyes() {
        List<Vec3> eyes = new ArrayList<>();
        for (int turn = 0; turn < 12; turn++) {
            double angle = Math.toRadians(30.0 * turn + 10.0);
            for (double up : new double[] {1.27, 1.62, 2.62}) {
                eyes.add(new Vec3(4.9 * Math.cos(angle), 3.3 * Math.sin(angle), up));
            }
        }
        return eyes;
    }

    /**
     * Four places on each side of the cab, near and far, for a player on the ground and on a block.
     */
    private static List<Vec3> eyesBesideTheCab() {
        List<Vec3> eyes = new ArrayList<>();
        for (double forward = -1.0; forward <= 2.0; forward += 1.0) {
            for (double left : new double[] {-4.5, -3.0, 3.0, 4.5}) {
                eyes.add(new Vec3(forward, left, 1.62));
                eyes.add(new Vec3(forward, left, 2.62));
            }
        }
        return eyes;
    }

    private static List<Vec3> placesOfTheCab() {
        List<Vec3> places = new ArrayList<>();
        for (double forward = -0.9; forward < 1.7; forward += 0.25) {
            for (double left : new double[] {-1.5, -0.6, 0.6, 1.5}) {
                for (double up = 1.5; up < 3.7; up += 0.3) {
                    places.add(new Vec3(forward, left, up));
                }
            }
        }
        return places;
    }

    private static List<Vec3> aimedPlaces() {
        List<Vec3> places = new ArrayList<>();
        for (double forward = -2.55; forward < 2.6; forward += 0.3) {
            for (double left = -0.9; left < 1.0; left += 0.6) {
                for (double up = 0.75; up < 2.1; up += 0.25) {
                    places.add(new Vec3(forward, left, up));
                }
            }
        }
        return places;
    }

    /** Whether a place is a quarter of a block or less from the lettering, or only just more. */
    private static boolean isNearANumber(DyeAim.Shape jeep, Vec3 place) {
        return numbers(jeep).stream()
                .anyMatch(plate -> {
                    Vec3 way = place.subtract(way(plate.middle()));
                    Vec3 length = way(plate.halfLength());
                    Vec3 width = way(plate.halfWidth());
                    Vec3 out = length.cross(width).normalize();
                    double more = 0.1;
                    return Math.abs(way.dot(out)) <= MARGIN + more
                            && Math.abs(way.dot(length.normalize())) <= length.length() + more
                            && Math.abs(way.dot(width.normalize())) <= width.length() + more;
                });
    }

    private static List<DyeAim.Plate> numbers(DyeAim.Shape jeep) {
        return jeep.of(DyeAim.Target.NUMBER).stream().map(DyeAim.Plate.class::cast).toList();
    }

    private static List<DyeAim.Box> seats(int variation) {
        return DyeAreas.jeep(variation, true, true).of(DyeAim.Target.SEATS).stream()
                .map(DyeAim.Box.class::cast)
                .toList();
    }

    // ---- The model ----

    private static DyeAim.Target aim(DyeAim.Shape shape, Vec3 eye, Vec3 aimed) {
        Vec3 look = aimed.subtract(eye);
        return DyeAim.first(
                shape, new double[] {eye.x, eye.y, eye.z}, new double[] {look.x, look.y, look.z});
    }

    private static boolean isOfASeat(ModelFaces.Face face) {
        return face.bone().equals("seats") || face.bone().equals("backrest_driver");
    }

    /**
     * Returns where the pixels lie that a dye for the number colours.
     *
     * @param inPixel the places inside each pixel, from 0 to 1
     */
    private static List<Vec3> lettering(String name, List<Vec2> inPixel) throws IOException {
        ModelFaces model = ModelFaces.of(name);
        BufferedImage mask = ModelFaces.image(name + "_dye_number");
        List<Vec3> places = new ArrayList<>();
        for (ModelFaces.Face face : model.bodyFaces()) {
            // Two opposite corners of the face on the texture.
            Vec2 from = face.uv().get(0);
            Vec2 to = face.uv().get(2);
            for (int v = lower(from.y, to.y); v < upper(from.y, to.y); v++) {
                for (int u = lower(from.x, to.x); u < upper(from.x, to.x); u++) {
                    if (isDrawn(mask, u, v)) {
                        for (Vec2 at : inPixel) {
                            places.add(way(model.at(face, u + at.x, v + at.y)));
                        }
                    }
                }
            }
        }
        return places;
    }

    private static int lower(float a, float b) {
        return Math.round(Math.min(a, b));
    }

    private static int upper(float a, float b) {
        return Math.round(Math.max(a, b));
    }

    /**
     * Returns the first pixel of the model that a ray meets, or null. What is clear in the texture
     * is a hole, such as the windscreen.
     */
    private static @Nullable Seen firstSeen(
            ModelFaces model, List<Quad> quads, Vec3 eye, Vec3 aimed) {
        Vec3 look = aimed.subtract(eye);
        Seen first = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (Quad quad : quads) {
            double distance = quad.corner().subtract(eye).dot(quad.out()) / look.dot(quad.out());
            if (!(distance > 0.0 && distance < nearest)) {
                continue;
            }
            Vec3 place = eye.add(look.scale(distance));
            Seen seen = quad.at(place);
            if (seen != null && ARGB.alpha(model.argb(seen.u(), seen.v())) > 0) {
                first = seen;
                nearest = distance;
            }
        }
        return first;
    }

    private static boolean isDrawn(BufferedImage image, int u, int v) {
        return ARGB.alpha(image.getRGB(u, v)) > 0;
    }

    private static Vec3 way(DyeAim.Place place) {
        return new Vec3(place.forward(), place.left(), place.up());
    }

    private static Vec3 way(VehicleSpec.Point point) {
        return new Vec3(point.forward(), point.left(), point.up());
    }

    /**
     * How often a player saw each place, and how often his dye went to it.
     *
     * @param seen by what he saw
     * @param found of these, by what he saw, the rays that found the same
     */
    private record Tally(Map<DyeAim.Target, Integer> seen, Map<DyeAim.Target, Integer> found) {
        void add(DyeAim.Target drawn, DyeAim.Target aimed) {
            seen.merge(drawn, 1, Integer::sum);
            found.merge(drawn, drawn == aimed ? 1 : 0, Integer::sum);
        }

        int seen(DyeAim.Target target) {
            return seen.getOrDefault(target, 0);
        }

        int found(DyeAim.Target target) {
            return found.getOrDefault(target, 0);
        }

        void assertFound(DyeAim.Target target, int least, double share) {
            assertTrue(seen(target) >= least, () -> "too few rays at " + target + ": " + this);
            assertTrue(found(target) >= share * seen(target), () -> target + " missed: " + this);
        }
    }

    /**
     * What a pixel of a model takes a dye for.
     *
     * @param body the camouflage or the body paint
     * @param stripes the stripes, or null
     * @param number the lettering, or null
     * @param softTop the canvas, or null
     */
    private record Masks(
            BufferedImage body,
            @Nullable BufferedImage stripes,
            @Nullable BufferedImage number,
            @Nullable BufferedImage softTop) {
        static Masks of(String name) throws IOException {
            boolean jeep = name.startsWith("jeep");
            return new Masks(
                    ModelFaces.image(name + "_dye_body"),
                    jeep ? ModelFaces.image(name + "_dye_stripes") : null,
                    jeep ? ModelFaces.image(name + "_dye_number") : null,
                    name.equals("jeep_soft_top") ? ModelFaces.image(name + "_dye_soft_top") : null);
        }

        /** Returns the place that a pixel belongs to, or null for one that takes no dye. */
        DyeAim.@Nullable Target at(Seen seen) {
            String bone = seen.face().bone();
            if (isDrawn(number, seen)) {
                return DyeAim.Target.NUMBER;
            }
            if (isDrawn(stripes, seen)) {
                return DyeAim.Target.STRIPES;
            }
            if (isOfASeat(seen.face())) {
                return DyeAim.Target.SEATS;
            }
            if (bone.startsWith("door_")) {
                return DyeAim.Target.DOORS;
            }
            if (stripes != null && bone.startsWith("wheel_")) {
                return DyeAim.Target.WHEELS;
            }
            if (isDrawn(softTop, seen)) {
                return DyeAim.Target.SOFT_TOP;
            }
            return isDrawn(body, seen) ? DyeAim.Target.NONE : null;
        }

        private static boolean isDrawn(@Nullable BufferedImage mask, Seen seen) {
            return mask != null && DyeTargetTest.isDrawn(mask, seen.u(), seen.v());
        }
    }

    /** A pixel of the model that a player sees. */
    private record Seen(ModelFaces.Face face, Vec3 place, int u, int v) {}

    /** A face with its first corner, its two edges from there and the way out of its plane. */
    private record Quad(ModelFaces.Face face, Vec3 corner, Vec3 along, Vec3 across, Vec3 out) {
        static Quad of(ModelFaces.Face face) {
            Vec3 corner = way(face.corners().get(0));
            Vec3 along = way(face.corners().get(1)).subtract(corner);
            Vec3 across = way(face.corners().get(3)).subtract(corner);
            return new Quad(face, corner, along, across, along.cross(across));
        }

        /** Returns the pixel at a place in the plane of this face, or null beside the face. */
        @Nullable
        Seen at(Vec3 place) {
            Vec3 way = place.subtract(corner);
            double a = way.dot(along) / along.lengthSqr();
            double b = way.dot(across) / across.lengthSqr();
            if (!(a >= 0.0 && a < 1.0 && b >= 0.0 && b < 1.0)) {
                return null;
            }
            Vec2 start = face.uv().get(0);
            Vec2 alongEnd = face.uv().get(1);
            Vec2 acrossEnd = face.uv().get(3);
            double u = start.x + a * (alongEnd.x - start.x) + b * (acrossEnd.x - start.x);
            double v = start.y + a * (alongEnd.y - start.y) + b * (acrossEnd.y - start.y);
            return new Seen(face, place, inTexture(u), inTexture(v));
        }

        private static int inTexture(double pixel) {
            return Math.clamp((long) pixel, 0, TEXTURE_SIZE - 1);
        }
    }
}
