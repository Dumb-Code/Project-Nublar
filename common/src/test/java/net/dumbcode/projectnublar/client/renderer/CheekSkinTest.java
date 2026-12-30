package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.client.model.GlowRig;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The skins that code stretches over the cheeks of the animals. */
class CheekSkinTest {
    private static final String MODELS = "/assets/projectnublar/geckolib/models/entity";
    private static final String ENDING = ".geo.json";
    private static final float UNITS = JawBoxes.UNITS_PER_BLOCK;
    private static final float DELTA = 1.0E-3F;

    /** How far a jaw turns for a wide open mouth, in radians. */
    private static final float OPEN = -0.6F;

    /** The corners of an edge on both sides of a step in the lip are so near to each other. */
    private static final float STEEP = 0.05F;

    /** The jaws of the male Tyrannosaurus and of the Triceratops stand a little open at rest. */
    private static final List<String> SHUT_AT_REST =
            List.of(
                    "tyrannosaurus_rex",
                    "velociraptor",
                    "velociraptor_sorna",
                    "dilophosaurus",
                    "gallimimus",
                    "brachiosaurus",
                    "brachiosaurus_sorna");

    private final GlowRig rig = new GlowRig();

    /** The lead set them by eye, so none may go lost with a renamed file. */
    @Test
    void everyShippedModelHasThePointsOfTheLead() throws IOException {
        List<String> names = new ArrayList<>(SHUT_AT_REST);
        names.addAll(List.of("tyrannosaurus_rex_male", "triceratops", "parasaurolophus"));
        for (String name : names) {
            CheekPoints points = CheekPoints.of(name);
            assertNotNull(points, name);
            for (CheekSkin skin : drawn(this.rig.shippedModel(name)).cheeks()) {
                assertEquals(points.middle(), skin.middle(), name);
            }
        }
    }

    @Test
    void anAnimalOfNoSizeShowsNoSkin() throws IOException {
        DrawnBones bones = drawn(this.rig.shippedModel("gallimimus"));
        CheekPose pose = new CheekPose(bones.cheeks().getFirst());
        PoseStack flat = new PoseStack();
        flat.scale(0, 0, 0);

        pose.pose(flat.last(), flat.last());

        assertEquals(0, pose.put(0, 0, 0, 0));
    }

    /**
     * The rule of the lead (2026-12-29): every animal of the mod has it, the later ones too. A
     * model that fails here needs the bones {@code cheekLeft} and {@code cheekRight}, each with a
     * thin box that holds the paint, below a bone with {@code jaw} in its name. The Parasaurolophus
     * has boxes across the mouth instead, and both of its skins begin with the first one.
     */
    @Test
    void everyAnimalOfTheModHasASkinOnBothCheeks() throws IOException, URISyntaxException {
        List<String> models = models();
        assertTrue(models.size() >= 10, models::toString);
        for (String name : models) {
            DrawnBones bones = drawn(this.rig.shippedModel(name));
            assertEquals(
                    name.equals("parasaurolophus")
                            ? List.of("cheek1", "cheek1")
                            : List.of("cheekLeft", "cheekRight"),
                    cheeksOf(bones),
                    name);
            for (CheekSkin skin : bones.cheeks()) {
                assertTrue(!vertices(bones, skin, OPEN).isEmpty(), name + " shows no skin");
            }
        }
    }

    private static List<String> models() throws IOException, URISyntaxException {
        URL url = CheekSkinTest.class.getResource(MODELS);
        assertNotNull(url);
        try (Stream<Path> files = Files.list(Path.of(url.toURI()))) {
            return files.map(file -> file.getFileName().toString())
                    .filter(file -> file.endsWith(ENDING))
                    .map(file -> file.substring(0, file.length() - ENDING.length()))
                    .sorted()
                    .toList();
        }
    }

    /** A new animal has no points yet, and its skin still reaches a third of its mouth. */
    @Test
    void anAnimalWithNoPointsOfItsOwnGetsASkinThatFitsItsMouth() throws IOException {
        assertNull(CheekPoints.of("new_animal"));
        for (String file : List.of("tyrannosaurus_rex", "gallimimus", "brachiosaurus")) {
            DrawnBones bones = drawn(this.rig.shippedModel(file, "new_animal"));

            assertEquals(2, bones.cheeks().size(), file);
            for (CheekSkin skin : bones.cheeks()) {
                float length = length(skin);
                assertTrue(length > 0.5F && length < 10, file + ": " + length);
                assertTrue(!vertices(bones, skin, OPEN).isEmpty(), file);
            }
        }
    }

    /** The Parasaurolophus has its cheeks as boxes across the whole mouth, one before the other. */
    @Test
    void cheeksThatAreBoxesBecomeASkinOnEachSideOfTheSameReach() throws IOException {
        BakedGeoModel model =
                this.rig.shippedModel(
                        "tyrannosaurus_rex", "new_animal", CheekSkinTest::makeCheekABox);
        DrawnBones bones = drawn(model);

        assertEquals(List.of("cheek1", "cheek1"), cheeksOf(bones));
        List<Vector3f> left = vertices(bones, bones.cheeks().get(0), OPEN);
        List<Vector3f> right = vertices(bones, bones.cheeks().get(1), OPEN);
        assertTrue(!left.isEmpty() && left.stream().allMatch(place -> place.x < 0));
        assertTrue(!right.isEmpty() && right.stream().allMatch(place -> place.x > 0));
        for (String name : List.of("cheek1", "cheek2")) {
            assertEquals(0, bones.meshOf(bones.placeOf(name)).vertices(), name + " is drawn");
        }
        for (CheekSkin skin : bones.cheeks()) {
            assertEquals(BOX_FRONT, length(skin), 1);
            assertEquals(2, skin.paints().size());
            CheekSkin.Paint behind = skin.paints().getFirst();
            CheekSkin.Paint before = skin.paints().getLast();
            assertEquals(behind.length() * 2, before.length(), DELTA);
            assertNotEquals(behind.outer(), before.outer());
            assertEquals(behind.last() + 1, before.first());
            assertTrue(skin.isSeam(behind.last()));
        }
    }

    @Test
    void theParasaurolophusHasThePaintOfBothItsCheekBoxes() throws IOException {
        DrawnBones bones = drawn(this.rig.shippedModel("parasaurolophus"));

        for (CheekSkin skin : bones.cheeks()) {
            assertEquals(2, skin.paints().size());
        }
        for (String name : List.of("cheek1", "cheek2")) {
            assertEquals(0, bones.meshOf(bones.placeOf(name)).vertices(), name + " is drawn");
        }
    }

    /** The front of the boxes below, before the joint of the jaw. */
    private static final float BOX_FRONT = 7;

    /** Makes two boxes with one front end: the first has only the half behind of the panel. */
    private static void makeCheekABox(JsonObject bone) {
        String name = bone.get("name").getAsString();
        if (!name.startsWith("cheek")) {
            return;
        }
        boolean isBehind = name.equals("cheekLeft");
        bone.addProperty("name", isBehind ? "cheek1" : "cheek2");
        JsonObject cube = bone.getAsJsonArray("cubes").get(0).getAsJsonObject();
        if (isBehind) {
            float length = cube.getAsJsonArray("size").get(2).getAsFloat();
            float front = cube.getAsJsonArray("origin").get(2).getAsFloat();
            cube.getAsJsonArray("size").set(2, new JsonPrimitive(length / 2));
            cube.getAsJsonArray("origin").set(2, new JsonPrimitive(front + length / 2));
        }
        cube.getAsJsonArray("origin").set(0, new JsonPrimitive(-3));
        cube.getAsJsonArray("size").set(0, new JsonPrimitive(6));
    }

    /** The upper lip of the Sorna raptor ends at once behind its joint, where a hole once was. */
    @Test
    void theEdgeGoesStraightUpWhereALipEndsAtOnce() throws IOException {
        for (CheekSkin skin : drawn(this.rig.shippedModel("velociraptor_sorna")).cheeks()) {
            Vector3f first = skin.top(0, new Vector3f());
            Vector3f second = skin.top(1, new Vector3f());
            assertTrue(second.y - first.y > 0.1F, first + " " + second);
            assertEquals(first.z, second.z, STEEP);
        }
    }

    private static float length(CheekSkin skin) {
        return skin.top(0, new Vector3f()).distance(skin.top(skin.corners() - 1, new Vector3f()));
    }

    @Test
    void aModelWithNoCheekBonesHasNoSkin() {
        BakedGeoModel model = this.rig.model("plain", "body - 0 0", "head body 4 0");

        assertEquals(List.of(), drawn(model).cheeks());
    }

    @Test
    void theEdgesStayOnTheLipsWhileTheMouthOpens() throws IOException {
        DrawnBones bones = drawn(this.rig.shippedModel("tyrannosaurus_rex"));
        for (CheekSkin skin : bones.cheeks()) {
            for (float turn : new float[] {OPEN / 3, OPEN}) {
                List<Vector3f> drawn = vertices(bones, skin, turn);
                int last = skin.corners() - 1;
                Matrix4f skull = place(bones, skin.skull(), skin.jaw(), turn);
                Matrix4f jaw = place(bones, skin.jaw(), skin.jaw(), turn);

                assertHas(drawn, skull.transformPosition(skin.top(last, new Vector3f())));
                assertHas(drawn, jaw.transformPosition(skin.bottom(last, new Vector3f())));
            }
        }
    }

    private static void assertHas(List<Vector3f> drawn, Vector3f corner) {
        corner.div(UNITS);
        assertTrue(drawn.stream().anyMatch(place -> place.equals(corner, DELTA)), "" + corner);
    }

    /** Else a herd at rest would draw thousands of vertices that nobody sees. */
    @Test
    void aShutMouthDrawsNoSkin() throws IOException {
        for (String name : SHUT_AT_REST) {
            DrawnBones bones = drawn(this.rig.shippedModel(name));
            for (CheekSkin skin : bones.cheeks()) {
                // The lips of the Velociraptor do not quite meet at the end of its skin.
                int most = name.equals("velociraptor") ? 16 : 0;
                assertTrue(vertices(bones, skin, 0).size() <= most, name);
            }
        }
    }

    private static DrawnBones drawn(BakedGeoModel model) {
        DrawnBones bones = DrawnBones.ofAnimal(model, new CubeMeshes());
        assertNotNull(bones);
        return bones;
    }

    private static List<String> cheeksOf(DrawnBones bones) {
        return bones.cheeks().stream().map(skin -> bones.all().get(skin.cheek()).name()).toList();
    }

    /** The places of the vertices that a skin draws while only the jaw is turned. */
    private static List<Vector3f> vertices(DrawnBones bones, CheekSkin skin, float turn) {
        CheekPose pose = new CheekPose(skin);
        pose.pose(
                poseOf(place(bones, skin.skull(), skin.jaw(), turn)),
                poseOf(place(bones, skin.jaw(), skin.jaw(), turn)));
        List<Vector3f> places = new ArrayList<>();
        VertexConsumer buffer =
                (VertexConsumer)
                        Proxy.newProxyInstance(
                                CheekSkinTest.class.getClassLoader(),
                                new Class<?>[] {VertexConsumer.class},
                                (_, _, numbers) -> {
                                    places.add(
                                            new Vector3f(
                                                    (float) numbers[0],
                                                    (float) numbers[1],
                                                    (float) numbers[2]));
                                    return null;
                                });
        pose.write(buffer, 0, 0, -1);
        return places;
    }

    private static PoseStack.Pose poseOf(Matrix4f units) {
        PoseStack stack = new PoseStack();
        stack.mulPose(units.scaleLocal(1 / UNITS).scale(UNITS));
        return stack.last();
    }

    /** The matrix of a bone in units of the model file, with a turn of the jaw. */
    private static Matrix4f place(DrawnBones bones, int bone, int jaw, float turn) {
        return place(bones.all().get(bone), bones.all().get(jaw), turn);
    }

    private static Matrix4f place(GeoBone bone, GeoBone jaw, float turn) {
        Matrix4f above = bone.parent() == null ? new Matrix4f() : place(bone.parent(), jaw, turn);
        return above.translate(bone.pivotX(), bone.pivotY(), bone.pivotZ())
                .rotateZYX(
                        bone.baseRotZ(),
                        bone.baseRotY(),
                        bone.baseRotX() + (bone == jaw ? turn : 0))
                .translate(-bone.pivotX(), -bone.pivotY(), -bone.pivotZ());
    }
}
