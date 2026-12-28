package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.loading.definition.geometry.Geometry;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.zip.CRC32;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.ModelFaces;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec2;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * The exported vehicle models bake with GeckoLib and hold every bone that the code turns or hides.
 * The doors of the Jeeps are cut out of the body by {@code tools/vehicle-doors/split_doors.py}, and
 * a Jeep with closed doors shows what the artist's own model shows.
 */
class VehicleModelFilesTest {
    /** A thousandth of a pixel of a model file, in blocks of the game. */
    private static final double SAME_PLACE = 0.001 / 16.0 * VehicleSpec.JEEP.scale();

    private static final double SAME_TEXEL = 0.001;

    /** The images of the Jeeps are twice as large as their model files say. */
    private static final double PIXELS_PER_TEXEL = 2.0;

    /** Panel, top rail, front corner, sign and the front of the sill. */
    private static final int CUBES_OF_A_DOOR = 5;

    private static final int CORNERS = 4;

    private static final List<String> SHARED =
            List.of(
                    "wheel_front_left",
                    "wheel_front_right",
                    "wheel_rear_left",
                    "wheel_rear_right",
                    "seats",
                    "backrest_driver",
                    "steering_wheel",
                    "wiper_left",
                    "wiper_right",
                    "speed_dial");

    @ParameterizedTest
    @ValueSource(strings = {"jeep_roll_bar", "jeep_soft_top", "jeep_open", "truck_fmtv"})
    void everyModelHoldsTheSharedBonesUnderItsBody(String name) throws IOException {
        BakedGeoModel model = bake(name);

        for (String bone : SHARED) {
            GeoBone root = model.getBone(bone).orElseThrow(() -> new AssertionError(bone));
            while (root.parent() != null) {
                root = root.parent();
            }
            assertEquals(bone.startsWith("wheel") ? bone : "body", root.name());
        }
    }

    @Test
    void theCabOfTheTruckCarriesItsDoorsWipersAndSteering() throws IOException {
        BakedGeoModel truck = bake("truck_fmtv");

        for (String bone : List.of("door_left", "door_right", "wiper_left", "steering_column")) {
            assertEquals("cab", truck.getBone(bone).orElseThrow().parent().name());
        }
        assertEquals("wiper_left", truck.getBone("wiper_blade_left").orElseThrow().parent().name());
        for (String bone :
                List.of("cab", "deck", "spare_wheel", "wheel_middle_left", "wheel_middle_right")) {
            assertTrue(truck.getBone(bone).isPresent(), bone);
        }
    }

    // ---- The doors of the Jeeps ----

    @ParameterizedTest
    @ValueSource(strings = {"jeep_roll_bar", "jeep_soft_top", "jeep_open"})
    void eachJeepHasADoorBoneOnEachSideWithItsHinge(String name) throws IOException {
        BakedGeoModel model = bake(name);
        List<ModelFaces.Face> faces = ModelFaces.of(name).faces();

        for (String door : List.of("door_left", "door_right")) {
            // GeckoLib's x goes to the right.
            int side = door.equals("door_left") ? 1 : -1;
            GeoBone bone = model.getBone(door).orElseThrow(() -> new AssertionError(door));
            assertEquals("body", bone.parent().name());
            assertEquals(-12.0 * side, bone.pivotX(), 1.0E-4, door);
            assertEquals(-4.17, bone.pivotZ(), 1.0E-4, door);

            List<ModelFaces.Face> own =
                    faces.stream().filter(face -> face.bone().equals(door)).toList();
            assertEquals(
                    CUBES_OF_A_DOOR, own.stream().map(ModelFaces.Face::cube).distinct().count());
            assertTrue(
                    own.stream()
                            .flatMap(face -> face.corners().stream())
                            .mapToDouble(corner -> corner.left() * side)
                            .allMatch(left -> left > 0.9 && left < 1.1),
                    door);
            double widest =
                    faces.stream()
                            .filter(face -> face.bone().equals("body"))
                            .flatMap(face -> face.corners().stream())
                            .mapToDouble(corner -> corner.left() * side)
                            .max()
                            .orElseThrow();
            assertEquals(1.485, widest, 0.001, "the mirror stays on the body");
        }
    }

    /**
     * Each face of the artist's model is there once, with its corners and its texels. Only the
     * sills are in two parts, and the two parts together are the face that they were.
     */
    @ParameterizedTest
    @ValueSource(strings = {"jeep_roll_bar", "jeep_soft_top", "jeep_open"})
    void theSplitChangesNoFace(String name) throws IOException {
        Split split = Split.of(name);
        int all = ModelFaces.beforeTheDoorsWereCut(name).faces().size();
        assertEquals(all - 8, split.same, "the four long sides of two sills are cut");
        assertEquals(8, split.cut.size());

        List<ModelFaces.Face> parts = new ArrayList<>(split.added);
        for (ModelFaces.Face whole : split.cut) {
            removeTheTwoPartsOf(whole, parts, ModelFaces.beforeTheDoorsWereCut(name));
        }
        assertEquals(4, parts.size(), "only the ends at the two cuts are new");
    }

    /** They are inside the closed sill. An open door shows them, painted as the rear end of it. */
    @ParameterizedTest
    @ValueSource(strings = {"jeep_roll_bar", "jeep_soft_top", "jeep_open"})
    void theTwoNewEndFacesUseTexelsOfTheOldEndFace(String name) throws IOException {
        Split split = Split.of(name);
        List<Integer> sills = split.cut.stream().map(ModelFaces.Face::cube).distinct().toList();
        assertEquals(2, sills.size());

        for (int sill : sills) {
            ModelFaces.Face end =
                    ModelFaces.beforeTheDoorsWereCut(name).faces().stream()
                            .filter(isOfTheSill(sill))
                            .filter(face -> face.side() == Direction.SOUTH)
                            .findFirst()
                            .orElseThrow();
            List<ModelFaces.Face> newEnds =
                    split.added.stream()
                            .filter(face -> isAnEnd(face) && isOnTheSideOf(face, end))
                            .toList();
            assertEquals(2, newEnds.size());
            assertNotEquals(newEnds.get(0).bone(), newEnds.get(1).bone());
            for (ModelFaces.Face newEnd : newEnds) {
                for (int corner = 0; corner < CORNERS; corner++) {
                    assertTrue(isSame(end.uv().get(corner), newEnd.uv().get(corner)));
                }
            }
        }
    }

    /**
     * The checksums of the three textures and of their masks, as the artist and the tool of the
     * masks made them. A new texture of the artist needs a new number here.
     */
    @ParameterizedTest
    @CsvSource({
        "'',             1b835f8d, 82b89675, 6c5c859c",
        "_dye_body,      4c8cba48, c6e7970b, 259b7780",
        "_dye_stripes,   d2811009, b597b0ae, 23e238df",
        "_dye_number,    106311a9, 649a330c, 5056df51",
        "_dye_seats,     95b0ba96, 9b01cadd, 9ee2e71f",
        "_lamps_head,    c98412cb, 97d7fd02, 8707525f",
        "_lamps_tail,    506aeffe, b8f3c20d, f6c69c78",
        "_lamps_reverse, c1aad9af, 78591a65, eaea6250"
    })
    void noTextureFileChanged(String ending, String open, String rollBar, String softTop)
            throws IOException {
        assertEquals(open, checksum("jeep_open" + ending));
        assertEquals(rollBar, checksum("jeep_roll_bar" + ending));
        assertEquals(softTop, checksum("jeep_soft_top" + ending));
    }

    private static String checksum(String texture) throws IOException {
        String path = "/assets/projectnublar/textures/entity/vehicle/" + texture + ".png";
        try (var stream = VehicleModelFilesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            CRC32 checksum = new CRC32();
            checksum.update(stream.readAllBytes());
            return String.format("%08x", checksum.getValue());
        }
    }

    /**
     * What the cut did to the faces of a Jeep.
     *
     * @param same the number of faces that are the same in both models
     * @param cut the faces that only the artist's model has
     * @param added the faces that only the model with the doors has
     */
    private record Split(int same, List<ModelFaces.Face> cut, List<ModelFaces.Face> added) {
        static Split of(String name) throws IOException {
            List<ModelFaces.Face> added = new ArrayList<>(ModelFaces.of(name).faces());
            List<ModelFaces.Face> cut = new ArrayList<>();
            int same = 0;
            for (ModelFaces.Face face : ModelFaces.beforeTheDoorsWereCut(name).faces()) {
                if (removeFirst(added, other -> isSame(face, other))) {
                    same++;
                } else {
                    cut.add(face);
                }
            }
            return new Split(same, cut, added);
        }
    }

    private static boolean removeFirst(
            List<ModelFaces.Face> faces, Predicate<ModelFaces.Face> wanted) {
        for (int i = 0; i < faces.size(); i++) {
            if (wanted.test(faces.get(i))) {
                faces.remove(i);
                return true;
            }
        }
        return false;
    }

    /** Finds the two faces that make up a face when they are joined, and takes them away. */
    private static void removeTheTwoPartsOf(
            ModelFaces.Face whole, List<ModelFaces.Face> parts, ModelFaces artist) {
        for (ModelFaces.Face first : parts) {
            for (ModelFaces.Face second : parts) {
                for (int corner = 0; corner < CORNERS; corner++) {
                    if (areThePartsOf(whole, first, second, corner)) {
                        assertCutOnATexelLine(whole, first, corner, artist);
                        parts.remove(first);
                        parts.remove(second);
                        return;
                    }
                }
            }
        }
        throw new AssertionError("no two parts make up " + whole);
    }

    /**
     * Whether the first part has the corners before and at an index of the face, the second part
     * has the two others, and the two parts share the edge between them.
     */
    private static boolean areThePartsOf(
            ModelFaces.Face whole, ModelFaces.Face first, ModelFaces.Face second, int corner) {
        int next = (corner + 1) % CORNERS;
        int across = (corner + 2) % CORNERS;
        int last = (corner + 3) % CORNERS;
        return isSameCorner(whole, corner, first, corner)
                && isSameCorner(whole, last, first, last)
                && isSameCorner(whole, next, second, next)
                && isSameCorner(whole, across, second, across)
                && isSameCorner(first, next, second, corner)
                && isSameCorner(first, across, second, last);
    }

    /** The cut lies between two texels, and each texel is where it was on the face. */
    private static void assertCutOnATexelLine(
            ModelFaces.Face whole, ModelFaces.Face first, int corner, ModelFaces artist) {
        for (int end = corner + 1; end <= corner + 2; end++) {
            Vec2 uv = first.uv().get(end % CORNERS);
            assertEquals(Math.round(uv.x / PIXELS_PER_TEXEL), uv.x / PIXELS_PER_TEXEL, SAME_TEXEL);
            assertEquals(Math.round(uv.y / PIXELS_PER_TEXEL), uv.y / PIXELS_PER_TEXEL, SAME_TEXEL);
            assertTrue(
                    isSame(artist.at(whole, uv.x, uv.y), first.corners().get(end % CORNERS)),
                    "the texels of the sill moved");
        }
    }

    private static Predicate<ModelFaces.Face> isOfTheSill(int cube) {
        return face -> face.bone().equals("body") && face.cube() == cube;
    }

    /** Whether a face looks to the front or to the rear. */
    private static boolean isAnEnd(ModelFaces.Face face) {
        return face.side().getAxis() == Direction.Axis.Z;
    }

    private static boolean isOnTheSideOf(ModelFaces.Face face, ModelFaces.Face other) {
        return face.corners().getFirst().left() * other.corners().getFirst().left() > 0.0;
    }

    private static boolean isSame(ModelFaces.Face face, ModelFaces.Face other) {
        for (int corner = 0; corner < CORNERS; corner++) {
            if (!isSameCorner(face, corner, other, corner)) {
                return false;
            }
        }
        return face.side() == other.side();
    }

    private static boolean isSameCorner(
            ModelFaces.Face face, int corner, ModelFaces.Face other, int otherCorner) {
        return isSame(face.corners().get(corner), other.corners().get(otherCorner))
                && isSame(face.uv().get(corner), other.uv().get(otherCorner));
    }

    private static boolean isSame(VehicleSpec.Point place, VehicleSpec.Point other) {
        return Math.abs(place.forward() - other.forward()) < SAME_PLACE
                && Math.abs(place.left() - other.left()) < SAME_PLACE
                && Math.abs(place.up() - other.up()) < SAME_PLACE;
    }

    private static boolean isSame(Vec2 texel, Vec2 other) {
        return Math.abs(texel.x - other.x) < SAME_TEXEL && Math.abs(texel.y - other.y) < SAME_TEXEL;
    }

    private static BakedGeoModel bake(String name) throws IOException {
        String path = "/assets/projectnublar/geckolib/models/entity/vehicle/" + name + ".geo.json";
        try (var stream = VehicleModelFilesTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            return Geometry.GSON
                    .fromJson(
                            JsonParser.parseReader(
                                    new InputStreamReader(stream, StandardCharsets.UTF_8)),
                            Geometry.class)
                    .bake(Constants.modLoc("entity/vehicle/" + name));
        }
    }
}
