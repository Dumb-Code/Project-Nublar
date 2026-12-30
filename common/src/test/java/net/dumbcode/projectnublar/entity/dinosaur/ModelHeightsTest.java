package net.dumbcode.projectnublar.entity.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.util.RenderUtil;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.JsonOps;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.api.dinosaur.SkinModel;
import net.dumbcode.projectnublar.api.dinosaur.SkinProfile;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.DilophosaurusEntity;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.TyrannosaurusRexEntity;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.VelociraptorEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.BrachiosaurusEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.ParasaurolophusEntity;
import net.dumbcode.projectnublar.entity.dinosaur.herbivore.TriceratopsEntity;
import net.dumbcode.projectnublar.entity.dinosaur.omnivore.GallimimusEntity;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A grown animal is as tall as its species file says. The renderer scales the model by a constant,
 * so this measures each shipped model at rest as GeckoLib bakes it, with the rotations of its bones
 * and cubes, and compares model times constant with the base height.
 */
class ModelHeightsTest {
    private static final String ASSETS = "/assets/projectnublar/geckolib/models/entity/";
    private static final String SPECIES = "/data/projectnublar/species/";

    /** How far a measured model may be from the number of this test, in blocks. */
    private static final double MEASURED = 0.002;

    /** How far the drawn height may be from the base height, as a share of it. */
    private static final double SHARE = 0.02;

    /** The male's model of the Tyrannosaurus, here also the model of a Velociraptor skin set. */
    private static final double MALE_TYRANNOSAURUS_HEIGHT = 4.140;

    private static final List<Shipped> MODELS =
            List.of(
                    new Shipped(
                            "tyrannosaurus_rex",
                            "tyrannosaurus_rex",
                            4.029,
                            TyrannosaurusRexEntity.ADULT_SCALE_OFFSET,
                            4.0),
                    new Shipped(
                            "tyrannosaurus_rex_male",
                            "tyrannosaurus_rex",
                            MALE_TYRANNOSAURUS_HEIGHT,
                            TyrannosaurusRexEntity.MALE_ADULT_SCALE_OFFSET,
                            4.0),
                    new Shipped(
                            "velociraptor",
                            "velociraptor",
                            3.502,
                            VelociraptorEntity.ADULT_SCALE_OFFSET,
                            2.1),
                    new Shipped(
                            "dilophosaurus",
                            "dilophosaurus",
                            3.588,
                            DilophosaurusEntity.ADULT_SCALE_OFFSET,
                            3.01),
                    new Shipped(
                            "gallimimus",
                            "gallimimus",
                            3.305,
                            GallimimusEntity.ADULT_SCALE_OFFSET,
                            3.3),
                    new Shipped(
                            "triceratops",
                            "triceratops",
                            2.265,
                            TriceratopsEntity.ADULT_SCALE_OFFSET,
                            3.0),
                    new Shipped(
                            "brachiosaurus",
                            "brachiosaurus",
                            8.219,
                            BrachiosaurusEntity.ADULT_SCALE_OFFSET,
                            12.43),
                    // With the Tubicen crest, the highest of its three.
                    new Shipped(
                            "parasaurolophus",
                            "parasaurolophus",
                            2.489,
                            ParasaurolophusEntity.ADULT_SCALE_OFFSET,
                            4.25));

    /** The model of each skin set that has one: its height, and two times its reach. */
    private static final Map<String, SkinModel> MODELS_OF_SETS =
            Map.of(
                    "velociraptor",
                    new SkinModel(Constants.modLoc("velociraptor_sorna"), 3.515, 10.348, 3.515),
                    "brachiosaurus",
                    new SkinModel(Constants.modLoc("brachiosaurus_sorna"), 7.768, 10.057, 7.768));

    /** GeckoLib and the species files need vanilla's registries. */
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void eachShippedModelTimesItsConstantIsTheBaseHeightOfItsSpecies() throws IOException {
        for (Shipped model : MODELS) {
            double height = heightOf(model.file());
            assertEquals(model.height(), height, MEASURED, model.file());
            assertEquals(
                    model.baseHeight(),
                    species(model.species()).growth().baseHeightBlocks(),
                    1.0E-9,
                    model.species());
            assertEquals(
                    model.baseHeight(),
                    height * model.scaleOffset(),
                    SHARE * model.baseHeight(),
                    model.file() + " is drawn too high or too low");
        }
    }

    /**
     * An animal of a set with its own model is as tall as its species, and the space that the game
     * keeps for its culling holds the whole model at rest.
     */
    @Test
    void eachSetWithItsOwnModelNamesTheMeasuredHeightAndBounds() throws IOException {
        for (String name :
                List.of(
                        "tyrannosaurus_rex",
                        "velociraptor",
                        "dilophosaurus",
                        "gallimimus",
                        "triceratops",
                        "brachiosaurus",
                        "parasaurolophus")) {
            List<SkinModel> models =
                    species(name).look().variants().stream()
                            .flatMap(set -> set.model().stream())
                            .toList();
            SkinModel expected = MODELS_OF_SETS.get(name);
            assertEquals(expected == null ? List.of() : List.of(expected), models, name);
            if (expected != null) {
                String file = expected.files().getPath();
                assertEquals(expected.heightBlocks(), heightOf(file), MEASURED, file);
                assertEquals(expected.boundsHeight(), heightOf(file), MEASURED, file);
                assertEquals(expected.boundsWidth(), 2 * reachOf(file), 2 * MEASURED, file);
            }
        }
    }

    /** With the constant of the female a male would be 4.14 blocks high. */
    @Test
    void theMaleTyrannosaurusHasItsOwnConstant() throws IOException {
        assertEquals(1.0F, TyrannosaurusRexEntity.ADULT_SCALE_OFFSET, 1.0E-6F);
        assertEquals(0.966184F, TyrannosaurusRexEntity.MALE_ADULT_SCALE_OFFSET, 1.0E-6F);
        assertEquals(
                4.0,
                heightOf("tyrannosaurus_rex_male") * TyrannosaurusRexEntity.MALE_ADULT_SCALE_OFFSET,
                MEASURED);
    }

    /**
     * A Velociraptor whose skin set has the model of the male Tyrannosaurus is 2.1 blocks high, as
     * every Velociraptor ({@code BrokenSkinSetsTest} asks an animal for its scale). It needs the
     * bounds of that model, not of its own.
     */
    @Test
    void aSetWithItsOwnModelScalesByThatModelsHeight() throws IOException {
        SkinModel model =
                new SkinModel(
                        Constants.modLoc("tyrannosaurus_rex_male"),
                        MALE_TYRANNOSAURUS_HEIGHT,
                        13.5,
                        4.2);
        SkinState skin = new SkinState();

        skin.onServer(withSet(species("velociraptor"), "big", model), "big");

        SkinState.OwnModel own = skin.ownModel();
        assertNotNull(own, "the set has no model");
        assertEquals(Constants.modLoc("tyrannosaurus_rex_male"), own.files());
        assertEquals(4.140F, own.height(), 1.0E-6F);
        float scaleOffset = own.scaleOffset(2.1F);
        assertEquals(0.507246F, scaleOffset, 1.0E-6F);
        assertEquals(2.1, heightOf("tyrannosaurus_rex_male") * scaleOffset, MEASURED);
        assertEquals(13.5F, own.bounds().width(), 1.0E-6F);
        assertEquals(4.2F, own.bounds().height(), 1.0E-6F);
        // Its own size comes on top, as for every animal: 1.1 times as large is 2.31 blocks.
        assertEquals(
                2.31, MALE_TYRANNOSAURUS_HEIGHT * Dinosaur.scaleFactor(scaleOffset, 1.1), MEASURED);
    }

    /** The record of a species with one more skin set, which has this model and nothing else. */
    static SpeciesData withSet(SpeciesData species, String id, SkinModel model) {
        SpeciesData.Variant set =
                new SpeciesData.Variant(
                        id, id, List.of(), Optional.of(model), 1, SkinProfile.Overrides.NONE);
        return species.withLook(species.look().withVariants(List.of(set)));
    }

    /** Reads a shipped species file. */
    static SpeciesData species(String name) throws IOException {
        try (Reader reader = open(SPECIES + name + ".json")) {
            return SpeciesData.CODEC
                    .parse(JsonOps.INSTANCE, JsonParser.parseReader(reader))
                    .getOrThrow();
        }
    }

    private static Reader open(String path) {
        var stream = ModelHeightsTest.class.getResourceAsStream(path);
        assertNotNull(stream, path);
        return new InputStreamReader(stream, StandardCharsets.UTF_8);
    }

    /** The highest vertex of a model in its rest pose, in blocks above the feet. */
    private static double heightOf(String name) throws IOException {
        return largest(name, place -> place.y);
    }

    /** The largest distance to the side of a vertex from the middle of the model, in blocks. */
    private static double reachOf(String name) throws IOException {
        return largest(name, place -> Math.hypot(place.x, place.z));
    }

    private static double largest(String name, ToDoubleFunction<Vector3f> value)
            throws IOException {
        try (Reader reader = open(ASSETS + name + ".geo.json")) {
            Geometry geometry = Geometry.GSON.fromJson(reader, Geometry.class);
            double largest = Double.NEGATIVE_INFINITY;
            for (GeoBone bone : geometry.bake(Constants.modLoc("entity/" + name)).topLevelBones()) {
                largest = Math.max(largest, largest(bone, new PoseStack(), value));
            }
            return largest;
        }
    }

    private static double largest(GeoBone bone, PoseStack poses, ToDoubleFunction<Vector3f> value) {
        double largest = Double.NEGATIVE_INFINITY;
        poses.pushPose();
        RenderUtil.prepMatrixForBone(poses, bone);
        if (bone instanceof CuboidGeoBone cuboid) {
            for (GeoCube cube : cuboid.cubes) {
                largest = Math.max(largest, largest(cube, poses, value));
            }
        }
        for (GeoBone child : bone.children()) {
            largest = Math.max(largest, largest(child, poses, value));
        }
        poses.popPose();
        return largest;
    }

    private static double largest(GeoCube cube, PoseStack poses, ToDoubleFunction<Vector3f> value) {
        double largest = Double.NEGATIVE_INFINITY;
        poses.pushPose();
        cube.translateToPivotPoint(poses);
        cube.rotate(poses);
        cube.translateAwayFromPivotPoint(poses);
        for (GeoQuad quad : cube.quads()) {
            if (quad == null) {
                continue;
            }
            for (GeoVertex vertex : quad.vertices()) {
                Vector3f place = new Vector3f(vertex.posX(), vertex.posY(), vertex.posZ());
                poses.last().pose().transformPosition(place);
                largest = Math.max(largest, value.applyAsDouble(place));
            }
        }
        poses.popPose();
        return largest;
    }

    /**
     * A shipped model.
     *
     * @param file the name of the model file
     * @param species the name of the species file
     * @param height the measured height of the model, in blocks
     * @param scaleOffset the constant of the game
     * @param baseHeight the height that the species file gives, in blocks
     */
    private record Shipped(
            String file, String species, double height, float scaleOffset, double baseHeight) {}
}
