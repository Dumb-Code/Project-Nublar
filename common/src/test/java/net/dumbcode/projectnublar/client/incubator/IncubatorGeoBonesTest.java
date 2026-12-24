package net.dumbcode.projectnublar.client.incubator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The Incubator's arm bends at its own joints and the cable meets the back of the pedestal. */
final class IncubatorGeoBonesTest {
    private static final String MODEL =
            "/assets/projectnublar/geckolib/models/block/incubator.geo.json";
    private static final String TEXTURE = "/assets/projectnublar/textures/block/incubator.png";
    private static final int TEXTURE_SIZE = 128;
    private static final int PORT_U = 110;
    private static final int PORT_V = 124;
    private static final int PORT_PIXELS = 36;
    private static final int DECIMAL_PLACES = 4;
    private static final double TOLERANCE = 1.0e-4;
    private static final double LINK_LENGTH = 10;
    private static final double OLD_UPPER_ARM_LENGTH = 6.5;
    // From the elbow joint to the back of the hand, 0.025 px before the wrist joint.
    private static final double OLD_FOREARM_REACH = 6.487_5;
    private static final double FOREARM_REACH = 9.975;
    private static final double ELBOW_LIFT = 3.5;
    private static final double WRIST_SHIFT = -3.487_5;
    private static final String OUTSIDE_SHA256 =
            "d260722b029332fb7447f1e8c208dc6a2ce75d21a97beed32f2087ea641f5b29";
    private static final String PORT_SHA256 =
            "cf084a376c70191e2e448f8939ae37ec65c584346347c42b12b72931243f7f97";
    private static final Map<String, List<Double>> ARM_PIVOTS =
            Map.of(
                    "RoboticHand1", List.of(-1.5, 19.035_66, 0.037_57),
                    "RoboticHand2", List.of(-1.5, 21.5, -2.0),
                    "RoboticHand3", List.of(-1.5, 31.5, -2.012_5),
                    "RoboticHand4", List.of(-1.5, 31.5, -12.012_5),
                    "RoboticHand5", List.of(-2.987_5, 31.5, -13.987_5),
                    "RoboticHand6", List.of(-0.012_5, 31.5, -13.987_5));
    private static final Set<String> SHAFTS =
            Set.of("RoboticHand2.0", "RoboticHand3.2", "RoboticHand3.3");

    // The name, the parent and the pivot of each bone before the change.
    private static final String OLD_HEADERS =
            """
            [
              {"name":"Incubator2","pivot":[0,7,0]},
              {"name":"RoboticHand1","parent":"Incubator2","pivot":[1.5,19.03566,-0.03757]},
              {"name":"RoboticHand2","parent":"RoboticHand1","pivot":[1.5,21.5,2]},
              {"name":"RoboticHand3","parent":"RoboticHand2","pivot":[1.5,28,2.0125]},
              {"name":"RoboticHand4","parent":"RoboticHand3","pivot":[1.5,28,8.525]},
              {"name":"RoboticHand5","parent":"RoboticHand4","pivot":[2.9875,28,10.5]},
              {"name":"RoboticHand6","parent":"RoboticHand4","pivot":[0.0125,28,10.5]},
              {"name":"body","parent":"Incubator2","pivot":[0,7,0]},
              {"name":"cover","parent":"body","pivot":[-26.5,18.75,0]},
              {"name":"nest","parent":"body","pivot":[16,19.92866,0]},
              {"name":"arm_base","parent":"body","pivot":[-4.5,21,0]}
            ]
            """;

    // The size of each arm cube before the change, in file order.
    private static final Map<String, String> OLD_ARM_SIZES =
            Map.of(
                    "RoboticHand1", "[[4,2,7],[4,1,6],[4.05,3,3],[3.95,1,1.425],[2,1,2]]",
                    "RoboticHand2", "[[3,6,3]]",
                    "RoboticHand3", "[[4.55,2,2],[4.05,3,3],[3.5,2,5],[3,3,6]]",
                    "RoboticHand4", "[[1,1,1],[3,3,1]]",
                    "RoboticHand5", "[[1.025,3,3]]",
                    "RoboticHand6", "[[1.025,3,3]]");

    // Each list follows the cube order before the change.
    private static final List<String> TURNTABLE =
            List.of(
                    "aef8814a265b66d21d24fb44be020a87f85d695b5c9da6ed22ca199c3f9ad99b",
                    "8e42a1807ecbc4ae7d81853fa3e374318e4b486adf3d2ebc203c11b215fa221b",
                    "e83248f0f9b4cb0115cb9ec1a3962df2b651486ca2eb79782099084488ff35c2",
                    "fc87c5b2b4bf3469545e5bea86adfb7438ef7d3f214d0fa815d836a1f72d0bfb",
                    "4278ad1fb3d541865ceca085424d5209233b90ef4e9a72e155ff80bd2b429ba7");
    private static final List<String> UPPER_ARM =
            List.of("04ca954baffb39c1dcae488c3666adc92883415fce3876233c6d9efacb7be303");
    private static final List<String> FOREARM =
            List.of(
                    "8682ca352782aef670e5d598a897459d64f2456203f052e305e9bf0b9916248f",
                    "f1694ab2272558f7e0ee3df7ca9e21fa52f184ae53de2a14c25690adb62dbf77",
                    "9aef608d9fbb29818cb55403e2200b24376968d435ff0cd9a905b35a9af19364",
                    "1a035a53455cb4b1587caa4579b51bb4117d4d218e04bb13b0d6f58314299933");
    private static final List<String> HAND =
            List.of(
                    "69d8380313d51677190cdb00ff22744e53941dd1056be5399775ded662a9475f",
                    "c50b89e71e20c5199551014b90ee6c3d95830a6d93e61772a0684fcb890178dc");
    private static final List<String> LEFT_FINGER =
            List.of("a0a94edfde2ed546cd66f246366a8c7ff7d721dd7c3cc92e4b59d951a890ddf3");
    private static final List<String> RIGHT_FINGER =
            List.of("543531d29b24204e6c22b33c9a43559d02e62e1aba8d97b56d72ad7b05cbf452");
    private static final List<String> BODY =
            List.of(
                    "42d3ee967ce5b1181c5a011580a01b676bb8b511c733929b87eb8db066301f4d",
                    "d6d226f9b9ff7b060462bd3cc290460fe7851402ebde7dfd02fff5f625d01318",
                    "42af91189f3c6c0320e5c5678b71f4a8076980b84c6923f6df35710f869cd04a",
                    "d83e942007fc83bb34e63db223a63051ef9f8c640a454dbee9c1f1af0b25fcf2",
                    "89ec268ba4a84e04231d4579da9b7a4f33d692feaa9038b6d67151f1ca30cdf6");
    private static final List<String> COVER =
            List.of(
                    "b468a76e9d37c8096b1274898d16048b3adfc41f8723a7714b1d17df3a5bd91d",
                    "83497f43202b80a9969eb196d4f22d9380a56342a7977fb0160f46bc3c4f6dad",
                    "0c53c588ef093c650116852d16a95f33cc3dab9a1b7adf7d6de3de2623d282fe",
                    "bedf71a8235a8642116243f2541dee303f493bc25183288e6f00560016f6e13e",
                    "cd0a0f3310e93ce0d024f9534f46b67785deaff68b0835e109f79521bdf47249");
    private static final List<String> NEST =
            List.of(
                    "8148cb4f4ffb910b2fc78b4324f6592e7ebf5c8eeef538bf9fb699f87dda8f79",
                    "ee02ad1e62dd2915b493858f77f8699b4a7338e73adadbfe37e3ee613a9723c2",
                    "581448e6fca142d4c5ead1bf2289eba4fb406a6270199dc0b458492a65025e73",
                    "872ce9fd2b633d5b8e75c02a83a36cba0ff4f79b889386405ad06abe89b497dc",
                    "dddbed39a892cee8807f844a16d0f0a6eea6e4f4a0d494d66475d83c9d4f08f3",
                    "608938853c8e9fd4e6ad93a710c91798a9d297537c85a1071c74e3c5efe6ac90",
                    "e8021ce7633de1e056d31e146447c983c5185f996af16720177df96a5519e057",
                    "1ae096bb08efc52e28bb8956ab7eb6a51484aa6a391fbe58160b2470af2b3f7f",
                    "98a13b2bcd10d7be0da142de9348383b37005042d4cc0dd4513e68a0895da162",
                    "499451f8d78a6f0b4d1532003634cc7db0de7d89f31cfa02097266b19779bf91",
                    "fccc91ce67e0c62b96ac41c3486e0c00180921521d7f772dbf2f53833513c4b8");
    private static final List<String> ARM_BASE =
            List.of(
                    "b2e5bca5630f93e328f7d2a8ee5edef259af2bcd943a600216398a837ac3be5c",
                    "44d8b15f295224ebd614843bea3972e9c1c9f170f51349e43ba9e6d0812acf53",
                    "54b795b9a7224d2eb067f97f3e9ae5a819f53b07c965b1dac67cde5635ffcdfe",
                    "7898a04aac923d51a4f078f02e47d1298e138a5115b26e3081457c5047393b44",
                    "761681309fff6b249fa7650736f0464308f8de53017062a1db40b7711410ba59",
                    "862c2c96332ac424b75a7d9eace02ac788bc72e487b0c0a4bab079299e279327",
                    "213a3a9e2995fdba3a7c992dc57d09b851b1681f028eaaa8616758c358c5a13f");

    // The six cubes of the port, with their texture rectangles.
    private static final List<String> PORT =
            List.of(
                    "073b1cf1363ef4fd99bd2d70edab31eeaecfe95584fbe14e58fac517a27cfca3",
                    "7d2e6d462e1d535f518a31466afb9f6f59c89f5267ee1c732c01ee2ebcccbe9e",
                    "64180518b90636e7b7dbe8821d13b68e929c03bde136619a9b0760e6b24faf8a",
                    "726f9af84f0289d3c98c98dd63c22193fe4d0a5823f2672321978bdb68ddcca5",
                    "9ab535d77131f242a9619a7bb3565580461a973d9050ab732cf483c4a7f58ab0",
                    "7a3e9c276df2c73677721e27b8c6286250f75f84558e4563fbcf69bd8671f9fd");
    private static final List<Integer> STRIPS = List.of(1, 2, 3, 4, 5, 6, 7, 10);
    private static final List<Integer> TRAY_AND_BUTTON = List.of(0, 8, 9);

    /**
     * The artist's own cubes that share a plane. Each pair was there before the longer arm. The two
     * pairs of the elbow lie beside the joint, the others are inside or under other cubes.
     */
    private static final Set<String> OLD_SHARED_PLANES =
            Set.of(
                    "RoboticHand2.0 RoboticHand3.3 east",
                    "RoboticHand2.0 RoboticHand3.3 west",
                    "body.0 body.1 down",
                    "body.3 body.4 down",
                    "body.3 body.4 up");

    private final Map<String, JsonObject> bones = new LinkedHashMap<>();
    private JsonObject description;

    @BeforeEach
    void loadModel() throws IOException {
        try (var stream = getClass().getResourceAsStream(MODEL)) {
            assertNotNull(stream, MODEL);
            JsonObject geometry =
                    JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                            .getAsJsonObject()
                            .getAsJsonArray("minecraft:geometry")
                            .get(0)
                            .getAsJsonObject();
            description = geometry.getAsJsonObject("description");
            for (JsonObject bone : objects(geometry.getAsJsonArray("bones"))) {
                String name = bone.get("name").getAsString();
                assertFalse(bones.containsKey(name), name);
                bones.put(name, bone);
            }
        }
    }

    @Test
    void eachArmPivotLiesInsideOrOnItsOwnLink() {
        for (String name : ARM_PIVOTS.keySet()) {
            List<Box> boxes = boxes(name);
            for (int axis = 0; axis < 3; axis++) {
                int side = axis;
                double low = boxes.stream().mapToDouble(box -> box.min(side)).min().orElseThrow();
                double high = boxes.stream().mapToDouble(box -> box.max(side)).max().orElseThrow();
                double pivot = value(bone(name), "pivot", axis);
                assertTrue(pivot >= low - 1 && pivot <= high + 1, name + " axis " + axis);
            }
        }
    }

    @Test
    void theSixPivotsAreTheOnesOfThePlan() {
        ARM_PIVOTS.forEach((name, pivot) -> {
            for (int axis = 0; axis < 3; axis++) {
                assertEquals(tidy(pivot.get(axis)), tidy(value(bone(name), "pivot", axis)), name);
            }
        });
    }

    @Test
    void theUpperArmIsTenPixelsFromShoulderToElbow() {
        double length =
                value(bone("RoboticHand3"), "pivot", 1) - value(bone("RoboticHand2"), "pivot", 1);
        assertEquals(LINK_LENGTH, length, TOLERANCE);
        // The top of the shaft lies on the elbow.
        assertEquals(
                value(bone("RoboticHand3"), "pivot", 1),
                boxes("RoboticHand2").getFirst().max(1),
                TOLERANCE);
    }

    @Test
    void theForearmIsTenPixelsFromElbowToWrist() {
        double wrist = value(bone("RoboticHand4"), "pivot", 2);
        assertEquals(LINK_LENGTH, value(bone("RoboticHand3"), "pivot", 2) - wrist, TOLERANCE);
        // The far end of the shaft touches the back of the hand.
        double handBack = boxes("RoboticHand4").getFirst().max(2);
        assertEquals(tidy(handBack), tidy(boxes("RoboticHand3").get(3).min(2)));
    }

    @Test
    void onlyTheThreeShaftCubesChangeTheirSize() {
        Set<String> changed = new TreeSet<>();
        OLD_ARM_SIZES.forEach((name, sizes) -> changed.addAll(resizedCubes(name, sizes)));
        assertEquals(new TreeSet<>(SHAFTS), changed);
        assertSize(cubes("RoboticHand2").getFirst(), 3, 9.230_77, 3);
        assertSize(cubes("RoboticHand3").get(2), 3.5, 2, 7.667_86);
        assertSize(cubes("RoboticHand3").get(3), 3, 3, 9.225_43);
    }

    private List<String> resizedCubes(String name, String oldSizes) {
        JsonArray old = JsonParser.parseString(oldSizes).getAsJsonArray();
        List<JsonObject> cubes = cubes(name);
        assertEquals(old.size(), cubes.size(), name);
        List<String> resized = new ArrayList<>();
        for (int i = 0; i < cubes.size(); i++) {
            if (!normalize(old.get(i)).equals(normalize(cubes.get(i).get("size")))) {
                resized.add(name + "." + i);
            }
        }
        return List.copyOf(resized);
    }

    private static void assertSize(JsonObject cube, double x, double y, double z) {
        assertEquals(x, value(cube, "size", 0), TOLERANCE);
        assertEquals(y, value(cube, "size", 1), TOLERANCE);
        assertEquals(z, value(cube, "size", 2), TOLERANCE);
    }

    /** With the stretch taken off, the whole old cube comes back, its UV rectangles included. */
    @Test
    void aStretchedCubeKeepsItsUvRectangles() {
        JsonObject upperArm = cubes("RoboticHand2").getFirst().deepCopy();
        shrink(upperArm, 1, 21.5, OLD_UPPER_ARM_LENGTH / LINK_LENGTH);
        assertEquals(UPPER_ARM.getFirst(), cubeHash(upperArm));
        for (int index : List.of(2, 3)) {
            JsonObject forearm = cubes("RoboticHand3").get(index).deepCopy();
            shift(forearm, "origin", 1, -ELBOW_LIFT);
            if (index == 2) {
                // Its hidden end stands 0.02 short of cube 3 inside the elbow.
                shift(forearm, "size", 2, 0.02);
            }
            shrink(forearm, 2, -2.012_5, OLD_FOREARM_REACH / FOREARM_REACH);
            assertEquals(FOREARM.get(index), cubeHash(forearm));
        }
    }

    @Test
    void theJointTheHandAndTheFingersKeepTheirSizeAndMoveWithTheLinks() {
        List<JsonObject> joint = cubes("RoboticHand3").subList(0, 2);
        assertEquals(FOREARM.subList(0, 2), hashesBeforeTheMove(joint, 0));
        assertEquals(HAND, hashesBeforeTheMove(cubes("RoboticHand4"), WRIST_SHIFT));
        assertEquals(LEFT_FINGER, hashesBeforeTheMove(cubes("RoboticHand5"), WRIST_SHIFT));
        assertEquals(RIGHT_FINGER, hashesBeforeTheMove(cubes("RoboticHand6"), WRIST_SHIFT));
    }

    private static List<String> hashesBeforeTheMove(List<JsonObject> cubes, double moveZ) {
        List<String> hashes = new ArrayList<>();
        for (JsonObject cube : cubes) {
            JsonObject old = cube.deepCopy();
            for (String key : List.of("origin", "pivot")) {
                if (old.has(key)) {
                    shift(old, key, 1, -ELBOW_LIFT);
                    shift(old, key, 2, -moveZ);
                }
            }
            hashes.add(cubeHash(old));
        }
        return List.copyOf(hashes);
    }

    @Test
    void everyCubeOfTheOtherBonesIsUnchanged() {
        assertTrue(cubes("Incubator2").isEmpty());
        assertEquals(TURNTABLE, hashes("RoboticHand1"));
        assertEquals(BODY, hashes("body"));
        assertEquals(COVER, hashes("cover"));
        assertEquals(ARM_BASE, hashes("arm_base"));
    }

    @Test
    void thePortHasItsSixCubesUnderTheBody() {
        JsonObject port = bone("power_port");
        assertEquals("body", port.get("parent").getAsString());
        assertFalse(port.has("rotation"));
        assertFalse(port.has("locators"));
        assertEquals(PORT, hashes("power_port"));
    }

    @Test
    void thePortMouthIsTheMiddleOfThePedestalCellsBackFace() {
        assertEquals(JsonParser.parseString("[16,8,8]"), bone("power_port").get("pivot"));
        List<Box> rim = boxes("power_port").subList(1, 5);
        double left = rim.stream().mapToDouble(Box::x).min().orElseThrow();
        double right = rim.stream().mapToDouble(Box::endX).max().orElseThrow();
        double bottom = rim.stream().mapToDouble(Box::y).min().orElseThrow();
        double top = rim.stream().mapToDouble(Box::endY).max().orElseThrow();
        assertEquals(16, (left + right) / 2, TOLERANCE);
        assertEquals(8, (bottom + top) / 2, TOLERANCE);
        for (Box part : rim) {
            assertEquals(8, part.endZ(), TOLERANCE);
        }
    }

    @Test
    void thePortContactIsFlatOnZWithOneFace() {
        JsonObject contact = cubes("power_port").getLast();
        assertSize(contact, 2, 2, 0);
        assertEquals(Set.of("south"), contact.getAsJsonObject("uv").keySet());
    }

    @Test
    void noCubeButThePortsUsesAPortPixel() {
        for (String name : bones.keySet()) {
            if (name.equals("power_port")) {
                continue;
            }
            for (JsonObject cube : cubes(name)) {
                for (JsonElement element : cube.getAsJsonObject("uv").asMap().values()) {
                    JsonObject face = element.getAsJsonObject();
                    double u = value(face, "uv", 0);
                    double v = value(face, "uv", 1);
                    double endU = u + value(face, "uv_size", 0);
                    double endV = v + value(face, "uv_size", 1);
                    boolean usesPort = Math.max(u, endU) > PORT_U && Math.max(v, endV) > PORT_V;
                    assertFalse(usesPort, name + " " + face);
                }
            }
        }
    }

    @Test
    void theTextureChangesOnlyInThePortPixels() throws IOException, NoSuchAlgorithmException {
        BufferedImage texture;
        try (var stream = getClass().getResourceAsStream(TEXTURE)) {
            assertNotNull(stream, TEXTURE);
            texture = ImageIO.read(stream);
        }
        assertEquals(TEXTURE_SIZE, texture.getWidth());
        assertEquals(TEXTURE_SIZE, texture.getHeight());
        MessageDigest outside = MessageDigest.getInstance("SHA-256");
        MessageDigest port = MessageDigest.getInstance("SHA-256");
        int portPixels = 0;
        for (int y = 0; y < TEXTURE_SIZE; y++) {
            for (int x = 0; x < TEXTURE_SIZE; x++) {
                int argb = texture.getRGB(x, y);
                boolean inPort = x >= PORT_U && y >= PORT_V;
                if (inPort && argb >>> 24 != 0) {
                    portPixels++;
                }
                // Hash RGBA bytes in row order, including transparent pixels.
                MessageDigest digest = inPort ? port : outside;
                digest.update((byte) (argb >>> 16));
                digest.update((byte) (argb >>> 8));
                digest.update((byte) argb);
                digest.update((byte) (argb >>> 24));
            }
        }
        assertEquals(PORT_PIXELS, portPixels);
        assertEquals(PORT_SHA256, HexFormat.of().formatHex(port.digest()));
        assertEquals(OUTSIDE_SHA256, HexFormat.of().formatHex(outside.digest()));
    }

    @Test
    void theArmAtRestIsBesideTheClosedLid() {
        double nearest = Double.MAX_VALUE;
        for (int link = 2; link <= 6; link++) {
            for (Box arm : boxes("RoboticHand" + link)) {
                for (Box lid : boxes("cover")) {
                    nearest = Math.min(nearest, arm.distanceTo(lid));
                }
            }
        }
        assertTrue(nearest >= 5, "The arm is " + nearest + " px from the lid.");
    }

    @Test
    void theBeddingHoldsTheEightLeafStripsUnchanged() {
        JsonObject bedding = bone("bedding");
        assertEquals("nest", bedding.get("parent").getAsString());
        assertEquals(bone("nest").get("pivot"), bedding.get("pivot"));
        assertFalse(bedding.has("rotation"));
        assertEquals(STRIPS.stream().map(NEST::get).toList(), hashes("bedding"));
    }

    @Test
    void theNestKeepsTheTrayAndTheButton() {
        assertEquals(TRAY_AND_BUTTON.stream().map(NEST::get).toList(), hashes("nest"));
    }

    /** Two such faces flicker in the game. Only the artist's own six pairs may stay. */
    @Test
    void noTwoCubesHaveFacesInOnePlaneThatOverlap() {
        List<String> names = new ArrayList<>();
        List<JsonObject> upright = new ArrayList<>();
        for (String name : bones.keySet()) {
            List<JsonObject> cubes = cubes(name);
            for (int i = 0; i < cubes.size(); i++) {
                if (!cubes.get(i).has("rotation")) {
                    names.add(name + "." + i);
                    upright.add(cubes.get(i));
                }
            }
        }
        Set<String> shared = new TreeSet<>();
        for (int i = 0; i < upright.size(); i++) {
            for (int j = i + 1; j < upright.size(); j++) {
                for (String side : sharedPlanes(upright.get(i), upright.get(j))) {
                    shared.add(names.get(i) + " " + names.get(j) + " " + side);
                }
            }
        }
        assertEquals(new TreeSet<>(OLD_SHARED_PLANES), shared);
    }

    private static List<String> sharedPlanes(JsonObject first, JsonObject second) {
        Set<String> secondFaces = second.getAsJsonObject("uv").keySet();
        Box a = Box.of(first);
        Box b = Box.of(second);
        return first.getAsJsonObject("uv").keySet().stream()
                .filter(side -> secondFaces.contains(side) && a.sharesPlane(b, side))
                .toList();
    }

    @Test
    void theTextureSizeIsUnchangedAndTheOldBonesKeepTheirOrder() {
        assertEquals(TEXTURE_SIZE, description.get("texture_width").getAsInt());
        assertEquals(TEXTURE_SIZE, description.get("texture_height").getAsInt());
        List<String> names = new ArrayList<>(bones.keySet());
        assertEquals(names.indexOf("body") + 1, names.indexOf("power_port"));
        assertEquals(names.indexOf("nest") + 1, names.indexOf("bedding"));
        names.removeAll(List.of("power_port", "bedding"));

        List<JsonObject> oldHeaders = objects(JsonParser.parseString(OLD_HEADERS).getAsJsonArray());
        assertEquals(oldHeaders.stream().map(old -> old.get("name").getAsString()).toList(), names);
        for (JsonObject old : oldHeaders) {
            String name = old.get("name").getAsString();
            JsonObject header = bone(name).deepCopy();
            header.remove("cubes");
            if (ARM_PIVOTS.containsKey(name)) {
                // Another test holds the new pivots.
                header.add("pivot", old.get("pivot"));
            }
            assertEquals(old, header);
        }
    }

    private JsonObject bone(String name) {
        JsonObject bone = bones.get(name);
        assertNotNull(bone, name);
        return bone;
    }

    private List<JsonObject> cubes(String name) {
        JsonObject bone = bone(name);
        return bone.has("cubes") ? objects(bone.getAsJsonArray("cubes")) : List.of();
    }

    private List<Box> boxes(String name) {
        return cubes(name).stream().map(Box::of).toList();
    }

    private static List<JsonObject> objects(JsonArray array) {
        return array.asList().stream().map(JsonElement::getAsJsonObject).toList();
    }

    private static double value(JsonObject object, String key, int axis) {
        return object.getAsJsonArray(key).get(axis).getAsDouble();
    }

    private static void shift(JsonObject cube, String key, int axis, double distance) {
        cube.getAsJsonArray(key)
                .set(axis, new JsonPrimitive(tidy(value(cube, key, axis) + distance)));
    }

    private static void shrink(JsonObject cube, int axis, double start, double factor) {
        double origin = start + (value(cube, "origin", axis) - start) * factor;
        cube.getAsJsonArray("origin").set(axis, new JsonPrimitive(tidy(origin)));
        double size = value(cube, "size", axis) * factor;
        cube.getAsJsonArray("size").set(axis, new JsonPrimitive(tidy(size)));
    }

    // The file has five places, so a sum or a product of its numbers is exact to four.
    private static BigDecimal tidy(double value) {
        return BigDecimal.valueOf(value).setScale(DECIMAL_PLACES, RoundingMode.HALF_UP);
    }

    private List<String> hashes(String name) {
        return cubes(name).stream().map(IncubatorGeoBonesTest::cubeHash).toList();
    }

    private static String cubeHash(JsonObject cube) {
        byte[] bytes = normalize(cube).toString().getBytes(StandardCharsets.UTF_8);
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException cause) {
            throw new AssertionError(cause);
        }
    }

    // The number and key order rules of EggPrinterGeoBonesTest.
    private static JsonElement normalize(JsonElement value) {
        if (value.isJsonObject()) {
            JsonObject sorted = new JsonObject();
            new TreeMap<>(value.getAsJsonObject().asMap())
                    .forEach((key, child) -> sorted.add(key, normalize(child)));
            return sorted;
        }
        if (value.isJsonArray()) {
            JsonArray array = new JsonArray();
            for (JsonElement child : value.getAsJsonArray()) {
                array.add(normalize(child));
            }
            return array;
        }
        if (value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) {
            BigDecimal rounded =
                    value.getAsBigDecimal()
                            .setScale(DECIMAL_PLACES, RoundingMode.HALF_UP)
                            .stripTrailingZeros();
            return new JsonPrimitive(rounded.scale() < 0 ? rounded.setScale(0) : rounded);
        }
        return value;
    }

    /** The upright box around a cube. A turned cube gets a larger box than its own. */
    private record Box(double x, double y, double z, double endX, double endY, double endZ) {
        private static Box of(JsonObject cube) {
            double[] low = new double[3];
            double[] high = new double[3];
            for (int axis = 0; axis < 3; axis++) {
                low[axis] = value(cube, "origin", axis);
                high[axis] = low[axis] + value(cube, "size", axis);
            }
            if (cube.has("rotation")) {
                turn(cube, low, high);
            }
            return new Box(low[0], low[1], low[2], high[0], high[1], high[2]);
        }

        // The cubes that this test boxes turn about x only.
        private static void turn(JsonObject cube, double[] low, double[] high) {
            assertEquals(0, value(cube, "rotation", 1));
            assertEquals(0, value(cube, "rotation", 2));
            double angle = Math.toRadians(value(cube, "rotation", 0));
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double middleY = (low[1] + high[1]) / 2 - value(cube, "pivot", 1);
            double middleZ = (low[2] + high[2]) / 2 - value(cube, "pivot", 2);
            double halfY = value(cube, "size", 1) / 2;
            double halfZ = value(cube, "size", 2) / 2;
            double turnedY = value(cube, "pivot", 1) + cos * middleY + sin * middleZ;
            double turnedZ = value(cube, "pivot", 2) + cos * middleZ - sin * middleY;
            double reachY = Math.abs(cos) * halfY + Math.abs(sin) * halfZ;
            double reachZ = Math.abs(sin) * halfY + Math.abs(cos) * halfZ;
            low[1] = turnedY - reachY;
            high[1] = turnedY + reachY;
            low[2] = turnedZ - reachZ;
            high[2] = turnedZ + reachZ;
        }

        private double min(int axis) {
            return switch (axis) {
                case 0 -> x;
                case 1 -> y;
                default -> z;
            };
        }

        private double max(int axis) {
            return switch (axis) {
                case 0 -> endX;
                case 1 -> endY;
                default -> endZ;
            };
        }

        private double distanceTo(Box other) {
            double squares = 0;
            for (int axis = 0; axis < 3; axis++) {
                double gap = Math.max(other.min(axis) - max(axis), min(axis) - other.max(axis));
                squares += gap > 0 ? gap * gap : 0;
            }
            return Math.sqrt(squares);
        }

        // The model mirrors x. East is the low x end.
        private boolean sharesPlane(Box other, String side) {
            int normal =
                    switch (side) {
                        case "east", "west" -> 0;
                        case "down", "up" -> 1;
                        case "north", "south" -> 2;
                        default -> throw new AssertionError(side);
                    };
            boolean lowEnd = Set.of("east", "down", "north").contains(side);
            double plane = lowEnd ? min(normal) : max(normal);
            double otherPlane = lowEnd ? other.min(normal) : other.max(normal);
            if (Math.abs(plane - otherPlane) > TOLERANCE) {
                return false;
            }
            for (int axis = 0; axis < 3; axis++) {
                double overlap =
                        Math.min(max(axis), other.max(axis)) - Math.max(min(axis), other.min(axis));
                if (axis != normal && overlap <= TOLERANCE) {
                    return false;
                }
            }
            return true;
        }
    }
}
