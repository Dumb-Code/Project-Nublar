package net.dumbcode.projectnublar.client.sequencer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.dumbcode.projectnublar.TestBootstrap;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** The open Sequencer shows the installed chips and keeps the other parts in place. */
final class SequencerGeoBonesTest {
    private static final String MODEL =
            "/assets/projectnublar/geckolib/models/block/sequencer.geo.json";
    private static final String TEXTURE = "/assets/projectnublar/textures/block/sequencer.png";
    private static final String TEXTURE_SHA256 =
            "3b50026e0d5960dfc56fda8fe69c232e5f35fa30a838c70a991ff81ea516e9c5";
    private static final String DOOR_PIVOT = "[23.5,13.5,-2]";
    private static final int DECIMAL_PLACES = 4;

    // Each hash covers one bone before the split. Only mainBody excludes the four chip cubes.
    private static final List<OldBone> OLD_BONES =
            List.of(
                    new OldBone(
                            "Sequencer",
                            null,
                            "[13,16,14]",
                            "d5f8a8ff6fe810aaae78eb32048985a83cc6686a062b2ea4fa42785da1791a72"),
                    new OldBone(
                            "computer",
                            "Sequencer",
                            "[16,0,8]",
                            "241934a2df2fa390eb4bc51850edb7cc2819c4a7e2e2d32c4013e5b654aabc9f"),
                    new OldBone(
                            "monitor_primary",
                            "computer",
                            "[13,16,14]",
                            "de1412c55eebcc6cc4ecac26c6a0091c69d35a9a345acea3562b9a7d18b494e3"),
                    new OldBone(
                            "mainBody",
                            "Sequencer",
                            "[13,42,8]",
                            "b256e42fc452f4cf3779cab03f5285562b9914ecf31b58da82f5a594710d8bdc"),
                    new OldBone(
                            "Door",
                            "mainBody",
                            DOOR_PIVOT,
                            "4abf817d1ec09409fc1c3c296fb7b6ca87459091a5249dbede04799fe05d33ca"));

    private static final List<Chip> CHIPS =
            List.of(
                    new Chip(
                            "computer_chip01",
                            "[18.1375,23.3,-0.25]",
                            "e1a18f335ec278b1ad953135189a365d8f87eddaba9eb09ae37c665f703c95a3"),
                    new Chip(
                            "computer_chip02",
                            "[20.1375,23.3,-0.25]",
                            "2dc80abf43234203394904f355a8c3a76d33a63003d00000d9af322a7aaf70c3"),
                    new Chip(
                            "computer_chip03",
                            "[20.1375,19.3,-0.25]",
                            "1c2b4beda66d2aa9ad49cfc4d30af72b5af8df7e38b54681b699c9dbcd09ab49"),
                    new Chip(
                            "computer_chip04",
                            "[16.1375,15.3,-0.25]",
                            "20e6d56858945a634a7910fda46545086536d8bd074108182d9f643b2903a60e"));

    private final Map<String, JsonObject> bones = new HashMap<>();
    private JsonObject description;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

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
                assertNull(bones.put(name, bone), "duplicate bone " + name);
            }
        }
    }

    @Test
    void eachOldBoneKeepsExactlyItsCubes() throws NoSuchAlgorithmException {
        assertEquals(25, bone("mainBody").getAsJsonArray("cubes").size());
        for (OldBone expected : OLD_BONES) {
            JsonArray cubes = bone(expected.name()).getAsJsonArray("cubes");
            assertEquals(expected.sha256(), cubeHash(cubes), expected.name());
        }
    }

    @Test
    void eachChipHasItsOwnBoneUnderMainBodyWithItsOneCube() throws NoSuchAlgorithmException {
        for (Chip chip : CHIPS) {
            JsonObject bone = bone(chip.name());
            assertEquals("mainBody", bone.get("parent").getAsString(), chip.name());
            JsonArray cubes = bone.getAsJsonArray("cubes");
            assertEquals(1, cubes.size(), chip.name());
            JsonObject cube = cubes.get(0).getAsJsonObject();
            assertEquals(JsonParser.parseString(chip.origin()), cube.get("origin"), chip.name());
            assertEquals(JsonParser.parseString("[0.7,1.4,3]"), cube.get("size"), chip.name());
            assertEquals(chip.sha256(), cubeHash(cubes), chip.name());
        }
        assertEquals(OLD_BONES.size() + CHIPS.size(), bones.size());
    }

    @Test
    void noChipBoneHasARotation() {
        for (Chip chip : CHIPS) {
            assertFalse(bone(chip.name()).has("rotation"), chip.name());
        }
    }

    @Test
    void theOldBonesKeepTheirParentAndPivot() {
        for (OldBone expected : OLD_BONES) {
            JsonObject bone = bone(expected.name());
            JsonElement parent = bone.get("parent");
            assertEquals(
                    expected.parent(),
                    parent == null ? null : parent.getAsString(),
                    expected.name());
            assertEquals(
                    JsonParser.parseString(expected.pivot()), bone.get("pivot"), expected.name());
        }
    }

    @Test
    void theDoorKeepsItsPivot() {
        assertEquals(JsonParser.parseString(DOOR_PIVOT), bone("Door").get("pivot"));
    }

    @Test
    void theVisibleBoundsAndTheTextureSizeAreUnchanged() {
        assertEquals(JsonParser.parseString("4"), description.get("visible_bounds_width"));
        assertEquals(JsonParser.parseString("3.5"), description.get("visible_bounds_height"));
        assertEquals(
                JsonParser.parseString("[0,1.25,0]"), description.get("visible_bounds_offset"));
        assertEquals(JsonParser.parseString("128"), description.get("texture_width"));
        assertEquals(JsonParser.parseString("128"), description.get("texture_height"));
    }

    @Test
    void theTextureFileIsUnchanged() throws IOException, NoSuchAlgorithmException {
        try (var stream = getClass().getResourceAsStream(TEXTURE)) {
            assertNotNull(stream, TEXTURE);
            assertEquals(TEXTURE_SHA256, sha256(stream.readAllBytes()));
        }
    }

    @Test
    void eachChipTierHidesItsChips() {
        assertEquals(
                Set.of("computer_chip01", "computer_chip02", "computer_chip03", "computer_chip04"),
                SequencerRenderer.hiddenChipBones(0));
        assertEquals(
                Set.of("computer_chip02", "computer_chip03", "computer_chip04"),
                SequencerRenderer.hiddenChipBones(1));
        assertEquals(
                Set.of("computer_chip03", "computer_chip04"), SequencerRenderer.hiddenChipBones(2));
        assertEquals(Set.of(), SequencerRenderer.hiddenChipBones(3));
        assertEquals(Set.of(), SequencerRenderer.hiddenChipBones(4));
    }

    @Test
    void everyHiddenBoneIsInTheModel() {
        for (int tier = 0; tier <= 4; tier++) {
            for (String name : SequencerRenderer.hiddenChipBones(tier)) {
                assertTrue(bones.containsKey(name), name);
            }
        }
    }

    private JsonObject bone(String name) {
        JsonObject bone = bones.get(name);
        assertNotNull(bone, name);
        return bone;
    }

    private static String cubeHash(JsonArray cubes) throws NoSuchAlgorithmException {
        List<String> sorted = new ArrayList<>(cubes.size());
        for (JsonElement cube : cubes) {
            sorted.add(normalize(cube).toString());
        }
        sorted.sort(null);
        String json = "[" + String.join(",", sorted) + "]";
        return sha256(json.getBytes(StandardCharsets.UTF_8));
    }

    // Keep vector order. Sort object keys and write each number without trailing zeros.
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

    private static String sha256(byte[] bytes) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private record OldBone(String name, @Nullable String parent, String pivot, String sha256) {}

    private record Chip(String name, String origin, String sha256) {}
}
