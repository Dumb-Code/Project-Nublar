package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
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
 * The areas that a click with a dye looks for, against the model files of the Jeep. After a new
 * export of a model a test here fails when the areas of {@link DyeTarget} need a new measure.
 *
 * <p>A {@link Vec3} of this test is a place in the frame of the Jeep: forward, left and up.
 */
class DyeTargetTest {
    private static final double MARGIN = 0.15;

    /** The textures of the Jeep are this many pixels wide and high. */
    private static final int TEXTURE_SIZE = 512;

    // ---- The areas ----

    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "2, jeep_soft_top", "3, jeep_open"})
    void theNumberBoxesOfTheAimAreTheLetteringOfTheModelWithItsMargin(int variation, String name)
            throws IOException {
        List<Vec3> lettering = lettering(name, List.of(Vec2.ZERO, Vec2.UNIT_X, Vec2.UNIT_Y));
        assertFalse(lettering.isEmpty());

        int found = 0;
        for (DyeAim.Plate plate : DyeTarget.jeep(variation).numbers()) {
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
        List<DyeAim.Box> seats = DyeTarget.jeep(variation).seats();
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
                DyeTarget.jeep(variation).seats().stream()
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
        DyeAim.Shape jeep = DyeTarget.jeep(variation);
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
        DyeAim.Shape jeep = DyeTarget.jeep(variation);
        Vec3 eye = new Vec3(-0.85, 3.0, 1.62);

        assertEquals(DyeAim.Target.SEATS, aim(jeep, eye, new Vec3(-0.85, 0.92, 1.75)));
        assertEquals(DyeAim.Target.NONE, aim(jeep, eye, new Vec3(-0.85, 0.57, 1.05)));
    }

    @ParameterizedTest
    @ValueSource(ints = 2)
    void underTheSoftTopNoSeatIsReached(int variation) {
        DyeAim.Shape jeep = DyeTarget.jeep(variation);
        Vec3 eye = new Vec3(-0.85, 3.0, 1.62);

        assertEquals(DyeAim.Target.NONE, aim(jeep, eye, new Vec3(-0.85, 0.92, 1.75)));
        assertEquals(DyeAim.Target.NUMBER, aim(jeep, eye, new Vec3(0.76, 1.05, 1.33)));
    }

    /** The ray goes over the solid boxes of the open Jeep, which end at 1.75. */
    @ParameterizedTest
    @CsvSource({"1, 1.0", "2, Infinity", "3, 1.0"})
    void theTopOfABackrestIsAsFarAwayAsItIsAimed(int variation, double expected) {
        double[] eye = {-0.95, 3.05, 1.62};
        double[] look = {0.0, -2.13, 0.36};

        double distance = DyeAim.distanceToSeat(DyeTarget.jeep(variation), eye, look);
        assertEquals(expected, distance, 1.0E-9);
    }

    /** Each ray goes on to a seat or, past the mirror, to the lettering on the hood. */
    @Test
    void theSpareWheelARollAndAMirrorHideWhatIsBehindThem() {
        DyeAim.Shape jeep = DyeTarget.jeep(3);

        Vec3 behind = new Vec3(-5.0, 0.0, 1.62);
        assertEquals(DyeAim.Target.NONE, aim(jeep, behind, new Vec3(-2.0, 0.0, 1.70)));
        Vec3 beside = new Vec3(-1.7, 3.0, 1.62);
        assertEquals(DyeAim.Target.NONE, aim(jeep, beside, new Vec3(-2.0, 0.45, 1.70)));
        Vec3 onAHorse = new Vec3(-1.2, 2.6, 2.46);
        assertEquals(DyeAim.Target.NONE, aim(jeep, onAHorse, new Vec3(1.45, 0.3, 1.71)));
    }

    /**
     * Looks from many places round the Jeep at many places on it. Where the player sees body paint
     * the body takes the dye, and where he sees a seat the seats do. A few rays may miss: the areas
     * are boxes, and the parts of the model are not.
     */
    @ParameterizedTest
    @CsvSource({"1, jeep_roll_bar", "2, jeep_soft_top", "3, jeep_open"})
    void aDyeColoursWhatThePlayerSees(int variation, String name) throws IOException {
        ModelFaces model = ModelFaces.of(name);
        List<Quad> quads = model.faces().stream().map(Quad::of).toList();
        BufferedImage body = ModelFaces.image(name + "_dye_body");
        BufferedImage stripes = ModelFaces.image(name + "_dye_stripes");
        DyeAim.Shape jeep = DyeTarget.jeep(variation);

        int paint = 0;
        int paintMissed = 0;
        int seats = 0;
        int seatsFound = 0;
        for (Vec3 eye : eyes()) {
            for (Vec3 aimed : aimedPlaces()) {
                Seen seen = firstSeen(model, quads, eye, aimed);
                if (seen == null) {
                    continue;
                }
                DyeAim.Target target = aim(jeep, eye, aimed);
                boolean painted =
                        isDrawn(body, seen.u(), seen.v()) || isDrawn(stripes, seen.u(), seen.v());
                if (painted && !isNearANumber(jeep, seen.place())) {
                    paint++;
                    paintMissed += target == DyeAim.Target.NONE ? 0 : 1;
                } else if (isOfASeat(seen.face())) {
                    seats++;
                    seatsFound += target == DyeAim.Target.SEATS ? 1 : 0;
                }
            }
        }

        String counts = paintMissed + " of " + paint + ", " + seatsFound + " of " + seats;
        assertTrue(paint > 4000 && seats > 500, counts);
        assertTrue(paintMissed <= 0.015 * paint, counts);
        assertTrue(variation == 2 ? seatsFound == 0 : seatsFound >= 0.95 * seats, counts);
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
        return jeep.numbers().stream()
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

    // ---- The model ----

    private static DyeAim.Target aim(DyeAim.Shape jeep, Vec3 eye, Vec3 aimed) {
        Vec3 look = aimed.subtract(eye);
        return DyeAim.first(
                jeep, new double[] {eye.x, eye.y, eye.z}, new double[] {look.x, look.y, look.z});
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
        for (ModelFaces.Face face : model.faces()) {
            if (!face.bone().equals("body")) {
                continue;
            }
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
