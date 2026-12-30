package net.dumbcode.projectnublar.client.renderer.mask;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.util.RenderUtil;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;
import net.dumbcode.projectnublar.Constants;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** The eyes of an animal that shine in the dark: their colours, their bones and their sides. */
class EyeshineMaskTest {
    private static final String ASSETS = "/assets/projectnublar/";
    private static final int SKIN = 1024;
    private static final int GRID = 4;
    private static final int PIXELS_PER_BLOCK = 16;

    /** The amber gold of the Velociraptor, and the brightness of its pupil. */
    private static final int AMBER = 0xFFB93C;

    private static final double PUPIL = 0.55;

    /**
     * The skins of the hunters, each as the model, the species and the folder of the eyes, with the
     * texels of one eye.
     */
    private static final Map<String, Integer> HUNTERS =
            Map.of(
                    "tyrannosaurus_rex tyrannosaurus_rex female", 25,
                    "tyrannosaurus_rex_male tyrannosaurus_rex male", 25,
                    "velociraptor velociraptor female", 21,
                    "velociraptor velociraptor male", 21,
                    "velociraptor_sorna velociraptor sorna/female", 21,
                    "velociraptor_sorna velociraptor sorna/male", 21,
                    "dilophosaurus dilophosaurus female", 25,
                    "dilophosaurus dilophosaurus male", 21,
                    "dilophosaurus dilophosaurus jptg/shared", 21);

    /** The same of the plant eaters, which have no bone for an eye. */
    private static final Map<String, Integer> PLANT_EATERS =
            Map.ofEntries(
                    Map.entry("triceratops triceratops female", 26),
                    Map.entry("triceratops triceratops male", 26),
                    Map.entry("triceratops triceratops sorna/shared", 26),
                    Map.entry("gallimimus gallimimus shared", 16),
                    Map.entry("gallimimus gallimimus jw/shared", 16),
                    Map.entry("brachiosaurus brachiosaurus female", 21),
                    Map.entry("brachiosaurus brachiosaurus male", 21),
                    Map.entry("brachiosaurus_sorna brachiosaurus sorna/shared", 21),
                    Map.entry("parasaurolophus parasaurolophus shared", 21),
                    Map.entry("parasaurolophus parasaurolophus jp3/female", 21),
                    Map.entry("parasaurolophus parasaurolophus jp3/male", 21),
                    Map.entry("parasaurolophus parasaurolophus jw/shared", 21),
                    Map.entry("parasaurolophus parasaurolophus tlw/female", 21),
                    Map.entry("parasaurolophus parasaurolophus tlw/male", 21));

    @Test
    void aNearBlackPupilOfTheVelociraptorTakesFiftyFivePercentOfTheColour() {
        SparseLayer shine = shineOf(0xFF000004, 0xFF070202, 0xFF24162C, 0xFF2D0000).texels();

        assertEquals(0xFF8C6621, shine.argb(0));
        assertEquals(0xFF8C6621, shine.argb(1));
        assertEquals(0xFF8C6621, shine.argb(2));
        assertEquals(0xFFFFB93C, shine.argb(3), "a channel of 45 is iris");
    }

    /** An eye whose painted pupil is not quite black must not shine as one patch. */
    @Test
    void everyEyeThatShinesHasADarkerPupil() throws IOException {
        assertPupils(12, shipped("tyrannosaurus_rex", "tyrannosaurus_rex", "female"));
        assertPupils(12, shipped("tyrannosaurus_rex_male", "tyrannosaurus_rex", "male"));
        assertPupils(6, shipped("velociraptor", "velociraptor", "female"));
        assertPupils(6, shipped("velociraptor", "velociraptor", "male"));
        assertPupils(16, shipped("velociraptor_sorna", "velociraptor", "sorna/female"));
        assertPupils(16, shipped("velociraptor_sorna", "velociraptor", "sorna/male"));
        assertPupils(8, shipped("dilophosaurus", "dilophosaurus", "female"));
        assertPupils(16, shipped("dilophosaurus", "dilophosaurus", "male"));
        assertPupils(16, shipped("dilophosaurus", "dilophosaurus", "jptg/shared"));
    }

    private static void assertPupils(int expected, EyeshineMask mask) {
        SparseLayer shine = mask.texels();
        int dark = 0;
        for (int i = 0; i < shine.size(); i++) {
            dark += shine.argb(i) == 0xFF8C6621 ? 1 : 0;
        }
        assertEquals(expected, dark);
    }

    @Test
    void aNearWhiteHighlightStaysWhite() {
        SparseLayer shine = shineOf(0xFFE5E5E5, 0xFFFDFEFF, 0xFFDCDCDC, 0xFFFFFFDB).texels();

        assertEquals(0xFFFFFFFF, shine.argb(0));
        assertEquals(0xFFFFFFFF, shine.argb(1));
        assertEquals(0xFFFFFFFF, shine.argb(2));
        assertEquals(0xFFFFB93C, shine.argb(3), "a channel of 219 is iris");
    }

    @Test
    void theIrisTakesTheSpeciesColour() {
        SparseLayer shine = shineOf(0xFFA4AF4F, 0x1A77403B, 0xFFD7D84A, 0xFF778A3B).texels();

        assertEquals(4, shine.size());
        for (int i = 0; i < shine.size(); i++) {
            assertEquals(0xFFFFB93C, shine.argb(i));
        }
    }

    /** A black texel that is too faint for the eyes layer must not become an opaque black one. */
    @Test
    void everyOtherTexelIsFullyClear() {
        SparseLayer shine = shineOf(0xFF000000, 0x19000000, 0x00FFFFFF, 0xFFA4AF4F).texels();

        assertEquals(2, shine.size());
        assertEquals(0, shine.index(0));
        assertEquals(0xFF8C6621, shine.argb(0));
        assertEquals(3, shine.index(1));
        assertEquals(0xFFFFB93C, shine.argb(1));
    }

    /** The two sexes have different texture maps, so their eyes are painted in other columns. */
    @Test
    void theEyeTexelsOfATyrannosaurusPartIntoALeftAndARightEyeWithNoEyeBone() throws IOException {
        assertTwoEyes(shipped("tyrannosaurus_rex", "tyrannosaurus_rex", "female"), 932, 964);
        assertTwoEyes(shipped("tyrannosaurus_rex_male", "tyrannosaurus_rex", "male"), 924, 980);
    }

    /** Each eye has 25 texels, all in the eight columns of the side of the head that it is on. */
    private static void assertTwoEyes(EyeshineMask mask, int leftFrom, int rightFrom) {
        assertEquals(Set.of("newcube", "newcube0"), mask.bones());
        assertEquals(25, countInColumns(mask.eyeTexels(true), leftFrom, leftFrom + 8));
        assertEquals(25, mask.eyeTexels(true).count());
        assertEquals(25, countInColumns(mask.eyeTexels(false), rightFrom, rightFrom + 8));
        assertEquals(25, mask.eyeTexels(false).count());
    }

    /** The female also has eye paint on a face of {@code headA} that no eye bone shares. */
    @Test
    void theVelociraptorsEyeBonesAreItsTwoEyeBonesAndNotItsForehead() throws IOException {
        for (String sex : List.of("male", "female")) {
            EyeshineMask mask = shipped("velociraptor", "velociraptor", sex);

            assertEquals(Set.of("eye_Left", "eye_Right"), mask.bones());
        }
    }

    /** The left eye is painted from column 544 on, the right eye from column 508 on. */
    @Test
    void theFortyTwoEyeTexelsOfTheVelociraptorPartIntoTwentyOneAndTwentyOne() throws IOException {
        EyeshineMask male = shipped("velociraptor", "velociraptor", "male");
        EyeshineMask female = shipped("velociraptor", "velociraptor", "female");

        assertEquals(42, male.texels().size());
        for (EyeshineMask mask : List.of(male, female)) {
            assertEquals(21, mask.eyeTexels(true).count());
            assertEquals(21, countInColumns(mask.eyeTexels(true), 544, 556));
            assertEquals(21, mask.eyeTexels(false).count());
            assertEquals(21, countInColumns(mask.eyeTexels(false), 508, 520));
        }
    }

    /** A patch of a quarter of the iris can be an eye; with less it is a stray patch. */
    @Test
    void withNoEyeBoneAPatchWithLessThanAQuarterOfTheIrisDoesNotShine() {
        assertEquals(Set.of("head", "jaw"), shineOfHeadAndJaw(3).bones());
        assertEquals(4, shineOfHeadAndJaw(3).texels().size());

        EyeshineMask stray = shineOfHeadAndJaw(4);
        assertEquals(Set.of("head"), stray.bones());
        assertEquals(4, stray.texels().size());
        assertEquals(3, stray.texels().index(3), "the last texel of the head");
    }

    /** Iris texels in the first row of the head, and one on the jaw in the second row. */
    private static EyeshineMask shineOfHeadAndJaw(int onHead) {
        int size = 4;
        int[] argb = new int[size * size];
        Arrays.fill(argb, 0, onHead, 0xFFA4AF4F);
        argb[size] = 0xFFA4AF4F;
        ModelSurface surface =
                ModelSurface.of(
                        List.of(
                                new ModelSurface.Face("head", new float[12], 0, 0, 4, 1),
                                new ModelSurface.Face("jaw", new float[12], 0, 1, 4, 2)),
                        Map.of(),
                        size,
                        1);
        return EyeshineMask.eyeshine(SparseLayer.of(argb, size, size), surface, AMBER, PUPIL);
    }

    /** The artist's eyes picture has a patch of the iris on the jaw. */
    @Test
    void theJawOfTheSornaBrachiosaurusDoesNotGlow() throws IOException {
        EyeshineMask mask = shipped("brachiosaurus_sorna", "brachiosaurus", "sorna/shared");
        Occupancy jaw = Occupancy.ofBones(surface("brachiosaurus_sorna"), Set.of("jawUpper2"));

        assertEquals(Set.of("head1"), mask.bones());
        assertEquals(42, mask.texels().size());
        for (int i = 0; i < mask.texels().size(); i++) {
            assertFalse(jaw.contains(mask.texels().index(i)), "texel " + mask.texels().index(i));
        }
    }

    /** Every skin of the ten models. */
    @Test
    void bothEyesGlow() throws IOException {
        for (Map.Entry<String, Integer> skin : HUNTERS.entrySet()) {
            assertBothEyes(skin.getKey(), skin.getValue());
        }
        for (Map.Entry<String, Integer> skin : PLANT_EATERS.entrySet()) {
            int texels = assertBothEyes(skin.getKey(), skin.getValue()).texels().size();
            assertEquals(2 * skin.getValue(), texels, skin.getKey() + ": only the eyes shine");
        }
    }

    private static EyeshineMask assertBothEyes(String skin, int texels) throws IOException {
        EyeshineMask mask = shipped(skin);
        assertEquals(texels, mask.eyeTexels(true).count(), skin + ", left");
        assertEquals(texels, mask.eyeTexels(false).count(), skin + ", right");
        return mask;
    }

    /** Every texel that the artist painted for a hunter shines as before, also beside the eyes. */
    @Test
    void theMasksOfTheThreeHuntersAreUnchanged() throws IOException {
        for (String skin : HUNTERS.keySet()) {
            SparseLayer painted = eyes(skin);
            SparseLayer shine = shipped(skin).texels();

            assertEquals(painted.size(), shine.size(), skin);
            for (int i = 0; i < painted.size(); i++) {
                assertEquals(painted.index(i), shine.index(i), skin);
            }
        }
    }

    /** The eyeshine of four painted texels, which one face of an eye bone holds. */
    private static EyeshineMask shineOf(int first, int second, int third, int fourth) {
        ModelSurface surface =
                ModelSurface.of(
                        List.of(new ModelSurface.Face("eye", new float[12], 0, 0, 2, 2)),
                        Map.of(),
                        2,
                        1);
        SparseLayer eyes = SparseLayer.of(new int[] {first, second, third, fourth}, 2, 2);
        return EyeshineMask.eyeshine(eyes, surface, AMBER, PUPIL);
    }

    private static int countInColumns(Occupancy texels, int from, int to) {
        int count = 0;
        for (int y = 0; y < texels.height(); y++) {
            for (int x = from; x < to; x++) {
                if (texels.contains(y * texels.width() + x)) {
                    count++;
                }
            }
        }
        return count;
    }

    private static EyeshineMask shipped(String model, String species, String sex)
            throws IOException {
        return shipped(model + " " + species + " " + sex);
    }

    /** The eyeshine of a skin: the model, the species and the folder of the eyes. */
    private static EyeshineMask shipped(String skin) throws IOException {
        return EyeshineMask.eyeshine(eyes(skin), surface(skin.split(" ")[0]), AMBER, PUPIL);
    }

    private static SparseLayer eyes(String skin) throws IOException {
        String[] words = skin.split(" ");
        String path = ASSETS + "textures/entity/" + words[1] + "/" + words[2] + "/eyes.png";
        try (InputStream stream = EyeshineMaskTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            BufferedImage image = ImageIO.read(stream);
            int[] argb = image.getRGB(0, 0, SKIN, SKIN, null, 0, SKIN);
            return SparseLayer.of(argb, SKIN, SKIN);
        }
    }

    /** The faces of a shipped model in its rest pose, baked and turned by GeckoLib's own code. */
    private static ModelSurface surface(String model) throws IOException {
        String path = ASSETS + "geckolib/models/entity/" + model + ".geo.json";
        BakedGeoModel baked;
        try (InputStream stream = EyeshineMaskTest.class.getResourceAsStream(path)) {
            assertNotNull(stream, path);
            JsonObject file =
                    JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))
                            .getAsJsonObject();
            baked =
                    Geometry.GSON
                            .fromJson(file, Geometry.class)
                            .bake(Constants.modLoc("entity/" + model));
        }

        List<ModelSurface.Face> faces = new ArrayList<>();
        Map<String, String> parents = new HashMap<>();
        for (GeoBone bone : baked.topLevelBones()) {
            addFaces(bone, new PoseStack(), faces, parents);
        }
        assertTrue(faces.size() > 100, path);
        return ModelSurface.of(faces, parents, SKIN, GRID);
    }

    private static void addFaces(
            GeoBone bone,
            PoseStack poses,
            List<ModelSurface.Face> faces,
            Map<String, String> parents) {
        poses.pushPose();
        RenderUtil.prepMatrixForBone(poses, bone);
        if (bone.parent() != null) {
            parents.put(bone.name(), bone.parent().name());
        }
        if (bone instanceof CuboidGeoBone cuboid) {
            for (GeoCube cube : cuboid.cubes) {
                poses.pushPose();
                cube.translateToPivotPoint(poses);
                cube.rotate(poses);
                cube.translateAwayFromPivotPoint(poses);
                for (GeoQuad quad : cube.quads()) {
                    if (quad != null) {
                        faces.add(face(bone.name(), quad, poses));
                    }
                }
                poses.popPose();
            }
        }
        for (GeoBone child : bone.children()) {
            addFaces(child, poses, faces, parents);
        }
        poses.popPose();
    }

    /** A face with its corners in the order (u0, v0), (u1, v0), (u1, v1), (u0, v1). */
    private static ModelSurface.Face face(String bone, GeoQuad quad, PoseStack poses) {
        float u0 = Float.MAX_VALUE;
        float v0 = Float.MAX_VALUE;
        float u1 = -Float.MAX_VALUE;
        float v1 = -Float.MAX_VALUE;
        for (GeoVertex vertex : quad.vertices()) {
            u0 = Math.min(u0, vertex.texU());
            v0 = Math.min(v0, vertex.texV());
            u1 = Math.max(u1, vertex.texU());
            v1 = Math.max(v1, vertex.texV());
        }

        float[] corners = new float[12];
        for (GeoVertex vertex : quad.vertices()) {
            boolean right = vertex.texU() == u1;
            boolean bottom = vertex.texV() == v1;
            int corner = bottom ? (right ? 2 : 3) : (right ? 1 : 0);
            Vector3f place =
                    poses.last()
                            .pose()
                            .transformPosition(
                                    new Vector3f(vertex.posX(), vertex.posY(), vertex.posZ()));
            corners[corner * 3] = place.x * PIXELS_PER_BLOCK;
            corners[corner * 3 + 1] = place.y * PIXELS_PER_BLOCK;
            corners[corner * 3 + 2] = place.z * PIXELS_PER_BLOCK;
        }
        return new ModelSurface.Face(
                bone,
                corners,
                Math.round(u0 * SKIN),
                Math.round(v0 * SKIN),
                Math.round(u1 * SKIN),
                Math.round(v1 * SKIN));
    }
}
