package net.dumbcode.projectnublar.client.printer;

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
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The printer parts move separately and the cable meets the back of the master block. */
final class EggPrinterGeoBonesTest {
    private static final String MODEL =
            "/assets/projectnublar/geckolib/models/block/egg_printer.geo.json";
    private static final String TEXTURE = "/assets/projectnublar/textures/block/egg_printer.png";
    private static final int TEXTURE_SIZE = 128;
    private static final int PORT_U = 110;
    private static final int PORT_V = 126;
    private static final int DECIMAL_PLACES = 4;
    private static final String OUTSIDE_SHA256 =
            "f8b750dce7f7ff7eaf84dfb5ae5699253139d0d234d2593847baa35bdb1725fd";
    private static final List<Integer> PORT_ARGB =
            List.of(
                    0xFF5C666E,
                    0xFF5C666E,
                    0xFF5C666E,
                    0xFF5C666E,
                    0xFFC8825A,
                    0xFFE8B088,
                    0xFF454C54,
                    0xFF454C54,
                    0xFF454C54,
                    0xFF454C54,
                    0xFF4E575F,
                    0xFF4E575F,
                    0xFF4E575F,
                    0xFF4E575F,
                    0xFF6C7981,
                    0xFF6C7981,
                    0xFF6C7981,
                    0xFF6C7981,
                    0xFF5C666E,
                    0xFF5C666E,
                    0xFF5C666E,
                    0xFF5C666E,
                    0xFFE8B088,
                    0xFFC8825A);

    // Each list follows the cube order before the port and the split.
    private static final List<String> PANEL =
            List.of(
                    "21aa3b8b2936a9266550476b53193dd5aaa64dd7f07f5fc9bddcfd8bde181c0f",
                    "676f3678dd1131f2c311ba4908fb5f8f82cda12d6b800f0e344c44977f907b94");
    private static final List<String> BODY =
            List.of(
                    "e131d18192dba6aa707c52f7d25b4f74d4f2770366374270ef4012eb97e4ce62",
                    "eb9cbc932062d1729cda5f63337d59ed06c38447f6e57f189fd4c6779ae2a6b6",
                    "4af293cfe2f084dda732de4ee66491e6ce24ac387cd228b611fc04b86c72cac6",
                    "8f00452d15ec98dca98fba53f243f0bb10d4b41cd118e13e68f729cf0e720734",
                    "d42411ebae0785c63fb93e04ff7bb480ec6d641e90caccf16b509e172bb9da33",
                    "966e821ddfd037b41081df446bb5273515802b0c6770dfaf6963f97323194097",
                    "61da02b1fc1a979a0a952051a7c0cb5e8a42c2d39b39b8c12ff7020fce8f26b3",
                    "46e2559feac38791e168f3c772dd5763db9233db6233d6a7a040c2568ceddba3",
                    "ba17b7cc46e63ff239503a2420bcc4967be601c8ff51e3c960271724614bba76",
                    "1286f0fdf113a5e2f577909fafbdb768b03cc04ee1b50db0d76c894085345263",
                    "ea7439d244150d49e241f3a22b82984770eb6541c64cfb857372815289d33bb2",
                    "902ffbbf79fe9ea8ad4d906df91b5fe6570da35b292afbfd20d44367010564ea",
                    "39d7f5c2c6266b4f28b2dd3b32255eee351b91b79cc48df0c67f6da8b28b93c4",
                    "64f2d36ba1e34477cbfda750595af43672f35c8e49883d3b9b8e569a7c45476e",
                    "d9b9e46cf20406e2b1008be68dde5c33d1dc0d31fc6643c18776cbfe15145d44",
                    "c72433019a127a6bc7900b19b96750e096d15b5d9ca4f5f5f0ca5d6b4f6e91a8",
                    "c7ff307177d2accdafad53b278c50e66a9054a6fcd1966fe9a354b8681a4e31d",
                    "915ac84b9ad9580d87216a3b7db58d41f16ee531ec140e722842abf940e3a18c",
                    "1d51a6418b39442a743d3a3dbccebfae183a1b36eef556932f4b08fb19b4ccfa",
                    "c4035ead3f2b1ab15fd3d7da7a357bff9f206a519a7bc8c8a09ed0ebdf597be3",
                    "d3b608d5bcf01e81c450bcb090e8b2b1cfad5c9983d6972c2fb3cf6d07258658",
                    "e1d27776eb1ecd6c0bb76c10a8be7c632687308a73fce86f317845a1b9ae36e3");
    private static final List<String> EGG =
            List.of(
                    "ff604abbf2f06b19220c4ca18b0ecd4279633e7275b2987ecf6dbb4e52f36a6b",
                    "625104c8589cb194ef8f278bd9451b14bee96f901af6db204542e90011cfdb61",
                    "e3f1f456190618ee387ac4636bbbbf538d40037ee4f00070f390eadf23e15951");
    private static final List<String> DOOR =
            List.of(
                    "fae4539a8ea9e63f0979d733001576e71f6ffad98679453dd15fae55b7b2cc99",
                    "a5c15d0d0eeb13b3804983dd367088f7ae1054064d73628ab923087a8a05a0ae",
                    "6e5bdf1c398eecd8288b857c14bfeac7238d9883429876e7c54ff9a370fc6a8b",
                    "e78dd264adedd25646223ab724ceaf08c04f660a51fe107231e58af5acb40c7b",
                    "75946d73d564d27bdf472946c8df498e5834c464578f69a6b80dc47972919b7a",
                    "781a4f6a3c3fc5e788dcc69c9e9d52f707223bfb090dbf462fcf17fe2e204c85",
                    "abe7c91b6ff31bbde6c2df76001e56d86b35a9c9fdf3650173ba9bb9b1c86e97",
                    "9644becf054be90887bd0e2de1ff5aa705a6073ca1eb3a6259f1eba0d41c96c0",
                    "e6c92a2de7a85fb0d1e0b642478e276b85fdb12177cee1f434d22ad46915075b",
                    "3c0c38a7adde819a8b703349a6f911c51608d68cc080c5b1a5b40e422106c719",
                    "272d10de7d11051ab170fcfda26f87a6941eba7c252f4382156c9cc196b01ebc",
                    "1b4a07cabbc300487214248864e45fd0a3950b852cb1085af801368fc3ca1471",
                    "a6725737fb4807b350539174a43e442fd2ae29388deb837b7caea11a869c548e");
    private static final List<Integer> LOW_CUBES = List.of(0, 1, 2, 13, 14, 15, 16, 18);
    private static final int SIDE_WALL = 12;
    private static final int BACK_WALL = 19;
    private static final Box HOLE = new Box(-2, 6, 7, 2, 10, 8);
    private static final String OLD_HEADERS =
            """
            [
              {"name":"Printer","pivot":[8,0,0]},
              {"name":"Panel","parent":"Printer","pivot":[8,0.5,0]},
              {"name":"Body","parent":"Printer","pivot":[8,0,0]},
              {"name":"Egg","parent":"Printer","pivot":[8,0.5,0]},
              {"name":"Door","parent":"Printer","pivot":[8,16.61889,7.16643]}
            ]
            """;
    private static final String DESCRIPTION =
            """
            {"identifier":"geometry.unknown","texture_width":128,"texture_height":128,
             "visible_bounds_width":3,"visible_bounds_height":2.5,
             "visible_bounds_offset":[0,0.75,0]}
            """;

    private static final String OLD_WALLS =
            """
            [
              {"origin":[-5,4,-10],"size":[5,10,18],"uv":{
                "down":{"uv":[45,66],"uv_size":[5,-18]},
                "east":{"uv":[0,46],"uv_size":[18,10]},
                "north":{"uv":[60,54],"uv_size":[5,10]},
                "south":{"uv":[0,64],"uv_size":[5,10]},
                "up":{"uv":[40,48],"uv_size":[5,18]},
                "west":{"uv":[46,0],"uv_size":[18,10]}
              }},
              {"origin":[0,2,6],"size":[16,14,2],"uv":{
                "down":{"uv":[66,66],"uv_size":[16,-2]},
                "east":{"uv":[20,71],"uv_size":[2,14]},
                "north":{"uv":[16,28],"uv_size":[16,14]},
                "south":{"uv":[0,32],"uv_size":[16,14]},
                "up":{"uv":[28,66],"uv_size":[16,2]},
                "west":{"uv":[22,71],"uv_size":[2,14]}
              }}
            ]
            """;

    // The first four pieces replace the side wall. The last four replace the back wall.
    private static final String WALL_PIECES =
            """
            [
              {"origin":[-5,4,-10],"size":[5,10,17],"uv":{
                "down":{"uv":[45,66],"uv_size":[5,-17]},
                "east":{"uv":[1,46],"uv_size":[17,10]},
                "north":{"uv":[60,54],"uv_size":[5,10]},
                "up":{"uv":[40,49],"uv_size":[5,17]},
                "west":{"uv":[46,0],"uv_size":[17,10]}
              }},
              {"origin":[-5,4,7],"size":[3,10,1],"uv":{
                "down":{"uv":[45,49],"uv_size":[3,-1]},
                "east":{"uv":[0,46],"uv_size":[1,10]},
                "south":{"uv":[2,64],"uv_size":[3,10]},
                "up":{"uv":[40,48],"uv_size":[3,1]}
              }},
              {"origin":[-2,10,7],"size":[2,4,1],"uv":{
                "south":{"uv":[0,64],"uv_size":[2,4]},
                "up":{"uv":[43,48],"uv_size":[2,1]},
                "west":{"uv":[63,0],"uv_size":[1,4]}
              }},
              {"origin":[-2,4,7],"size":[2,2,1],"uv":{
                "down":{"uv":[48,49],"uv_size":[2,-1]},
                "south":{"uv":[0,72],"uv_size":[2,2]},
                "west":{"uv":[63,8],"uv_size":[1,2]}
              }},
              {"origin":[0,2,6],"size":[16,14,1],"uv":{
                "down":{"uv":[66,66],"uv_size":[16,-1]},
                "east":{"uv":[21,71],"uv_size":[1,14]},
                "north":{"uv":[16,28],"uv_size":[16,14]},
                "up":{"uv":[28,67],"uv_size":[16,1]},
                "west":{"uv":[22,71],"uv_size":[1,14]}
              }},
              {"origin":[2,2,7],"size":[14,14,1],"uv":{
                "down":{"uv":[68,65],"uv_size":[14,-1]},
                "south":{"uv":[0,32],"uv_size":[14,14]},
                "up":{"uv":[30,66],"uv_size":[14,1]},
                "west":{"uv":[23,71],"uv_size":[1,14]}
              }},
              {"origin":[0,10,7],"size":[2,6,1],"uv":{
                "east":{"uv":[20,71],"uv_size":[1,6]},
                "south":{"uv":[14,32],"uv_size":[2,6]},
                "up":{"uv":[28,66],"uv_size":[2,1]}
              }},
              {"origin":[0,2,7],"size":[2,4,1],"uv":{
                "down":{"uv":[66,65],"uv_size":[2,-1]},
                "east":{"uv":[20,81],"uv_size":[1,4]},
                "south":{"uv":[14,42],"uv_size":[2,4]}
              }}
            ]
            """;

    private static final String PORT =
            """
            [
              {"origin":[-2,9,7],"size":[4,1,1],"uv":{
                "down":{"uv":[120,127],"uv_size":[-4,-1]},
                "south":{"uv":[110,126],"uv_size":[4,1]}
              }},
              {"origin":[-2,6,7],"size":[4,1,1],"uv":{
                "south":{"uv":[120,126],"uv_size":[4,1]},
                "up":{"uv":[128,127],"uv_size":[-4,-1]}
              }},
              {"origin":[1,7,7],"size":[1,2,1],"uv":{
                "east":{"uv":[110,126],"uv_size":[1,2]},
                "south":{"uv":[110,126],"uv_size":[1,2]},
                "west":{"uv":[110,126],"uv_size":[1,2]}
              }},
              {"origin":[-2,7,7],"size":[1,2,1],"uv":{
                "east":{"uv":[110,126],"uv_size":[1,2]},
                "south":{"uv":[110,126],"uv_size":[1,2]},
                "west":{"uv":[110,126],"uv_size":[1,2]}
              }},
              {"origin":[-1,7,7],"size":[2,2,0],"uv":{
                "south":{"uv":[114,126],"uv_size":[2,2]}
              }}
            ]
            """;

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
            for (JsonElement element : geometry.getAsJsonArray("bones")) {
                JsonObject bone = element.getAsJsonObject();
                String name = bone.get("name").getAsString();
                assertFalse(bones.containsKey(name), name);
                bones.put(name, bone);
            }
        }
    }

    @Test
    void thirtyEightOldCubesAreThereOnceAndUnchanged() {
        Set<String> expected = new HashSet<>(BODY);
        expected.remove(BODY.get(SIDE_WALL));
        expected.remove(BODY.get(BACK_WALL));
        expected.addAll(PANEL);
        expected.addAll(EGG);
        expected.addAll(DOOR);
        assertEquals(38, expected.size());

        List<String> actual =
                bones.keySet().stream().flatMap(name -> hashes(name).stream()).toList();
        assertEquals(51, actual.size());
        assertEquals(51, new HashSet<>(actual).size());
        assertTrue(actual.containsAll(expected));
        assertFalse(actual.contains(BODY.get(SIDE_WALL)));
        assertFalse(actual.contains(BODY.get(BACK_WALL)));
    }

    @Test
    void theEightWallPiecesFillTheTwoOldWallsButTheHole() {
        List<JsonObject> walls = objects(OLD_WALLS);
        assertEquals(List.of(BODY.get(SIDE_WALL), BODY.get(BACK_WALL)), hashes(walls));
        Set<Cell> expected = new HashSet<>();
        for (JsonObject wall : walls) {
            box(wall).fill(expected);
        }
        Set<Cell> actual = new HashSet<>();
        HOLE.fill(actual);
        for (JsonObject piece : wallPieces()) {
            box(piece).fill(actual);
        }
        assertEquals(expected, actual);
    }

    @Test
    void eachWallPieceKeepsTheTexelsOfItsPartOfTheOldFace() {
        List<JsonObject> walls = objects(OLD_WALLS);
        for (JsonObject piece : wallPieces()) {
            Box part = box(piece);
            JsonObject wall = walls.get(part.x() < 0 ? 0 : 1);
            JsonObject expected = new JsonObject();
            for (var face : wall.getAsJsonObject("uv").entrySet()) {
                String side = face.getKey();
                if (part.onFace(box(wall), side)) {
                    JsonObject rectangle = face.getValue().getAsJsonObject();
                    expected.add(side, part.crop(box(wall), side, rectangle));
                }
            }
            assertEquals(expected, piece.getAsJsonObject("uv"), part.toString());
        }
    }

    private List<JsonObject> wallPieces() {
        List<JsonObject> pieces = objects(WALL_PIECES);
        List<JsonObject> actual = cubes("Body").stream().filter(pieces::contains).toList();
        assertEquals(8, actual.size());
        assertTrue(actual.containsAll(pieces));
        return actual;
    }

    @Test
    void thePortHasItsFiveCubesUnderTheBody() {
        assertEquals("Body", bone("power_port").get("parent").getAsString());
        assertFalse(bone("power_port").has("locators"));
        List<JsonObject> actual = cubes("power_port");
        assertEquals(5, actual.size());
        assertTrue(actual.containsAll(objects(PORT)));
    }

    @Test
    void thePortFillsTheRimOfTheHoleAndItsContactIsOnePixelBack() {
        Set<Cell> expected = new HashSet<>();
        HOLE.fill(expected);
        Set<Cell> actual = new HashSet<>();
        new Box(-1, 7, 7, 1, 9, 8).fill(actual);
        int contacts = 0;
        for (JsonObject cube : cubes("power_port")) {
            Box part = box(cube);
            if (part.z() == part.endZ()) {
                assertEquals(new Box(-1, 7, 7, 1, 9, 7), part);
                assertEquals(Set.of("south"), cube.getAsJsonObject("uv").keySet());
                contacts++;
            } else {
                part.fill(actual);
            }
        }
        assertEquals(1, contacts);
        assertEquals(expected, actual);
    }

    @Test
    void thePortMouthIsTheCentreOfTheMasterBlocksBackFace() {
        assertEquals(JsonParser.parseString("[0,8,8]"), bone("power_port").get("pivot"));
        List<Box> rim = cubes("power_port").stream().map(EggPrinterGeoBonesTest::box).toList();
        int left = rim.stream().mapToInt(Box::x).min().orElseThrow();
        int right = rim.stream().mapToInt(Box::endX).max().orElseThrow();
        int bottom = rim.stream().mapToInt(Box::y).min().orElseThrow();
        int top = rim.stream().mapToInt(Box::endY).max().orElseThrow();
        assertEquals(0, left + right);
        assertEquals(16, bottom + top);
        assertEquals(8, rim.stream().mapToInt(Box::endZ).max().orElseThrow());
    }

    @Test
    void theBaseHoldsTheEightLowCubes() {
        assertPart("base", "Printer", "[8,0,0]");
        assertEquals(
                LOW_CUBES.stream().map(BODY::get).sorted().toList(),
                hashes("base").stream().sorted().toList());
        for (JsonObject cube : cubes("base")) {
            assertTrue(value(cube, "origin", 1) + value(cube, "size", 1) <= 4);
        }
    }

    @Test
    void theRailHoldsItsOneCube() {
        assertPart("rail", "Printer", "[8,15.5,0]");
        assertEquals(List.of(BODY.get(4)), hashes("rail"));
    }

    @Test
    void theNeedleIsAChildOfTheRailWithItsOneCube() {
        assertPart("needle", "rail", "[8,15.5,0]");
        assertEquals(List.of(BODY.get(5)), hashes("needle"));
    }

    private void assertPart(String name, String parent, String pivot) {
        assertEquals(parent, bone(name).get("parent").getAsString());
        assertEquals(JsonParser.parseString(pivot), bone(name).get("pivot"));
    }

    @Test
    void theBodyKeepsEighteenCubesWithBothSideRails() {
        Set<String> expected = new HashSet<>(hashes(objects(WALL_PIECES)));
        for (int index : List.of(3, 6, 7, 8, 9, 10, 11, 17, 20, 21)) {
            expected.add(BODY.get(index));
        }
        List<String> actual = hashes("Body");
        assertEquals(18, actual.size());
        assertEquals(expected, Set.copyOf(actual));
        assertTrue(actual.containsAll(List.of(BODY.get(7), BODY.get(8))));
    }

    @Test
    void panelEggAndDoorKeepExactlyTheirCubes() {
        assertEquals(PANEL, hashes("Panel"));
        assertEquals(EGG, hashes("Egg"));
        assertEquals(DOOR, hashes("Door"));
        assertTrue(cubes("Printer").isEmpty());
    }

    @Test
    void noNewBoneHasARotation() {
        for (String name : List.of("base", "power_port", "rail", "needle")) {
            assertFalse(bone(name).has("rotation"), name);
        }
    }

    @Test
    void theOldBonesKeepTheirParentAndPivot() {
        for (JsonObject expected : objects(OLD_HEADERS)) {
            JsonObject header = bone(expected.get("name").getAsString()).deepCopy();
            header.remove("cubes");
            assertEquals(expected, header);
        }
    }

    @Test
    void theDoorIsTheLastBone() {
        assertEquals(
                List.of(
                        "Printer",
                        "base",
                        "Panel",
                        "Body",
                        "power_port",
                        "rail",
                        "needle",
                        "Egg",
                        "Door"),
                List.copyOf(bones.keySet()));
    }

    @Test
    void theVisibleBoundsAndTheTextureSizeAreUnchanged() {
        assertEquals(JsonParser.parseString(DESCRIPTION), description);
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
        int index = 0;
        for (int y = 0; y < TEXTURE_SIZE; y++) {
            for (int x = 0; x < TEXTURE_SIZE; x++) {
                int argb = texture.getRGB(x, y);
                if (x >= PORT_U && y >= PORT_V) {
                    int expected = index < PORT_ARGB.size() ? PORT_ARGB.get(index) : 0;
                    assertEquals(expected, argb, x + "," + y);
                    index++;
                } else {
                    // Hash RGBA bytes in row order, including transparent pixels.
                    outside.update((byte) (argb >>> 16));
                    outside.update((byte) (argb >>> 8));
                    outside.update((byte) argb);
                    outside.update((byte) (argb >>> 24));
                }
            }
        }
        assertEquals(OUTSIDE_SHA256, HexFormat.of().formatHex(outside.digest()));
    }

    @Test
    void noFaceButThePortsUsesAPortPixel() {
        for (String name : bones.keySet()) {
            if (name.equals("power_port")) {
                continue;
            }
            for (JsonObject cube : cubes(name)) {
                for (JsonElement face : cube.getAsJsonObject("uv").asMap().values()) {
                    assertNoPortPixel(face.getAsJsonObject(), name);
                }
            }
        }
    }

    private static void assertNoPortPixel(JsonObject face, String name) {
        double u = value(face, "uv", 0);
        double v = value(face, "uv", 1);
        double endU = u + value(face, "uv_size", 0);
        double endV = v + value(face, "uv_size", 1);
        for (int i = 0; i < PORT_ARGB.size(); i++) {
            int x = PORT_U + i % (TEXTURE_SIZE - PORT_U);
            int y = PORT_V + i / (TEXTURE_SIZE - PORT_U);
            boolean overlaps =
                    Math.min(u, endU) < x + 1
                            && Math.max(u, endU) > x
                            && Math.min(v, endV) < y + 1
                            && Math.max(v, endV) > y;
            assertFalse(overlaps, name + " " + face);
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

    private static List<JsonObject> objects(String json) {
        return objects(JsonParser.parseString(json).getAsJsonArray());
    }

    private static List<JsonObject> objects(JsonArray array) {
        return array.asList().stream().map(JsonElement::getAsJsonObject).toList();
    }

    private List<String> hashes(String name) {
        return hashes(cubes(name));
    }

    private static List<String> hashes(List<JsonObject> cubes) {
        return cubes.stream().map(EggPrinterGeoBonesTest::cubeHash).toList();
    }

    private static String cubeHash(JsonObject cube) {
        byte[] bytes = normalize(cube).toString().getBytes(StandardCharsets.UTF_8);
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException cause) {
            throw new AssertionError(cause);
        }
    }

    // Use the Sequencer's number and key order rules, one cube at a time.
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

    private static double value(JsonObject object, String key, int axis) {
        return object.getAsJsonArray(key).get(axis).getAsDouble();
    }

    private static Box box(JsonObject cube) {
        JsonArray origin = cube.getAsJsonArray("origin");
        JsonArray size = cube.getAsJsonArray("size");
        int x = origin.get(0).getAsBigDecimal().intValueExact();
        int y = origin.get(1).getAsBigDecimal().intValueExact();
        int z = origin.get(2).getAsBigDecimal().intValueExact();
        return new Box(
                x,
                y,
                z,
                x + size.get(0).getAsBigDecimal().intValueExact(),
                y + size.get(1).getAsBigDecimal().intValueExact(),
                z + size.get(2).getAsBigDecimal().intValueExact());
    }

    private record Cell(int x, int y, int z) {}

    private record Box(int x, int y, int z, int endX, int endY, int endZ) {
        private void fill(Set<Cell> cells) {
            for (int i = x; i < endX; i++) {
                for (int j = y; j < endY; j++) {
                    for (int k = z; k < endZ; k++) {
                        Cell cell = new Cell(i, j, k);
                        assertTrue(cells.add(cell), cell::toString);
                    }
                }
            }
        }

        // The model mirrors x. East is the low x end.
        private boolean onFace(Box wall, String side) {
            return switch (side) {
                case "east" -> x == wall.x;
                case "west" -> endX == wall.endX;
                case "north" -> z == wall.z;
                case "south" -> endZ == wall.endZ;
                case "down" -> y == wall.y;
                case "up" -> endY == wall.endY;
                default -> throw new AssertionError(side);
            };
        }

        // Each wall unit covers one texel. The bottom face runs towards decreasing v.
        private JsonObject crop(Box wall, String side, JsonObject rectangle) {
            int offsetU =
                    switch (side) {
                        case "south" -> wall.endX - endX;
                        case "east" -> wall.endZ - endZ;
                        case "west" -> z - wall.z;
                        default -> x - wall.x;
                    };
            int offsetV =
                    switch (side) {
                        case "up" -> wall.endZ - endZ;
                        case "down" -> wall.z - z;
                        default -> wall.endY - endY;
                    };
            int width = side.equals("east") || side.equals("west") ? endZ - z : endX - x;
            int height =
                    switch (side) {
                        case "up" -> endZ - z;
                        case "down" -> z - endZ;
                        default -> endY - y;
                    };
            JsonArray start = rectangle.getAsJsonArray("uv");
            JsonObject face = new JsonObject();
            int u = start.get(0).getAsInt() + offsetU;
            int v = start.get(1).getAsInt() + offsetV;
            face.add("uv", pair(u, v));
            face.add("uv_size", pair(width, height));
            return face;
        }

        private static JsonArray pair(int u, int v) {
            JsonArray result = new JsonArray();
            result.add(u);
            result.add(v);
            return result;
        }
    }
}
