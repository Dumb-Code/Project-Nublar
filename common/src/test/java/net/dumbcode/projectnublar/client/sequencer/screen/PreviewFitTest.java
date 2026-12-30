package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.AnimationProcessor;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.animation.state.ControllerState;
import com.geckolib.cache.animation.Animation;
import com.geckolib.cache.animation.BakedAnimations;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.GeoQuad;
import com.geckolib.cache.model.GeoVertex;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.loading.definition.geometry.Geometry;
import com.geckolib.loading.loader.GeckoLibGsonLoader;
import com.geckolib.loading.math.MathParser;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.animation.IdleSway;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EntityDimensions;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * No head and no crest of a dinosaur reaches under the name above it, and no tail tip is cut while
 * the animal turns: on the Edit preview, in the Inspect view and on the info card. A dinosaur there
 * plays its main idle and breathes, so it needs more room than its model at rest. The real models
 * and clips play here in GeckoLib.
 */
class PreviewFitTest {
    private static final String ASSETS = "/assets/projectnublar/geckolib/";
    private static final String MAIN_IDLE = "misc.idle";

    /** How far a measured model may be from the number of this test, in blocks at scale 1. */
    private static final double MEASURED = 0.001;

    /** A tenth of a GUI pixel: the numbers of the fit have three decimals. */
    private static final double PIXEL_PART = 0.1;

    private static final double PER_BLOCK = 0.01;

    /** The longest main idle lasts 8 s, and a breath with its slow part 7.2 s. */
    private static final int CLIP_TICKS = 160;

    private static final int BREATH_TICKS = 144;

    /** The time between two poses of the clip, and between two poses of the breath, in ticks. */
    private static final int CLIP_STEP = 2;

    private static final int BREATH_STEP = 4;

    private static final EntityDimensions PLAYER = EntityDimensions.scalable(0.6F, 1.8F);

    private static final Shown TYRANNOSAURUS =
            new Shown("tyrannosaurus_rex", 12.388F, 4.023F, 1, 6.201, 4.075, 4.075);

    /**
     * Its bounds are those of the female, and its model is larger at rest too: 4.140 blocks high,
     * with a tail that reaches 6.716 blocks.
     */
    private static final Shown MALE_TYRANNOSAURUS =
            new Shown("tyrannosaurus_rex_male", 12.388F, 4.023F, 0.966184F, 6.745, 4.195, 4.195);

    private static final Shown VELOCIRAPTOR =
            new Shown("velociraptor", 10.348F, 3.490F, 0.6F, 5.192, 3.585, 3.585);

    /** Its file has no main idle, so it only breathes. */
    private static final Shown SORNA_VELOCIRAPTOR =
            new Shown("velociraptor_sorna", 10.348F, 3.515F, 0.597440F, 5.184, 3.535, 3.535);

    /** Its bounds have room for a raised snout, far over the crests of the main idle. */
    private static final Shown DILOPHOSAURUS =
            new Shown("dilophosaurus", 9.830F, 4.248F, 0.84F, 4.954, 3.658, 4.248);

    private static final Shown FEMALE_DILOPHOSAURUS =
            new Shown("dilophosaurus", 9.830F, 4.248F, 0.924F, 4.954, 3.658, 4.248);

    private static final Shown GALLIMIMUS =
            new Shown("gallimimus", 5.900F, 3.301F, 1, 2.952, 3.348, 3.348);

    private static final Shown TRICERATOPS =
            new Shown("triceratops", 5.890F, 2.267F, 1.32F, 3.018, 2.292, 2.292);

    /** Measured with the crests of both sexes: they are 0.001 blocks apart. */
    private static final Shown BRACHIOSAURUS =
            new Shown("brachiosaurus", 10.352F, 8.219F, 1.51F, 5.322, 8.392, 8.392);

    private static final Shown SORNA_BRACHIOSAURUS =
            new Shown("brachiosaurus_sorna", 10.057F, 7.768F, 1.600154F, 5.093, 7.894, 7.894);

    /** Measured with all three crests. */
    private static final Shown PARASAUROLOPHUS =
            new Shown("parasaurolophus", 6.724F, 2.489F, 1.731F, 3.487, 2.584, 2.584);

    private static final List<Shown> TYRANNOSAURS = List.of(TYRANNOSAURUS, MALE_TYRANNOSAURUS);

    /** The species, and the models of their skin sets, with the sexes that differ. */
    private static final List<List<Shown>> SPECIES =
            List.of(
                    TYRANNOSAURS,
                    List.of(VELOCIRAPTOR),
                    List.of(SORNA_VELOCIRAPTOR),
                    List.of(DILOPHOSAURUS, FEMALE_DILOPHOSAURUS),
                    List.of(GALLIMIMUS),
                    List.of(TRICERATOPS),
                    List.of(BRACHIOSAURUS),
                    List.of(SORNA_BRACHIOSAURUS),
                    List.of(PARASAUROLOPHUS));

    private static final List<Shown> ANIMALS = SPECIES.stream().flatMap(List::stream).toList();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** A new model or clip file with another highest point needs a new number in the fit. */
    @Test
    void theFitHasTheHighestPointAndTheReachOfEachMainIdle() throws IOException {
        for (Shown animal : ANIMALS) {
            Extent measured = new Idle(animal.file).extent();
            assertEquals(animal.idleTop, measured.top, MEASURED, "the top of " + animal.file);
            assertEquals(animal.idleReach, measured.reach, MEASURED, "the tail of " + animal.file);
            EntityDimensions fitted = sizeOf(animal);
            assertEquals(
                    animal.fittedTop,
                    fitted.height() / animal.scale,
                    MEASURED,
                    "the height that fits " + animal.file);
            assertEquals(
                    2 * animal.idleReach,
                    fitted.width() / animal.scale,
                    2 * MEASURED,
                    "the width that fits " + animal.file);
        }
    }

    @Test
    void noHeadReachesUnderTheNameInAnyView() {
        eachView((animal, view, perBlock) -> {
            double head = animal.idleTop * animal.scale * perBlock;
            assertTrue(
                    head <= view.height + PIXEL_PART,
                    "the head of %s in %s: %.1f of %d px"
                            .formatted(animal.file, view.name, head, view.height));
        });
    }

    /** The tail tip turns round the middle of the picture, which ends 1 px inside the box. */
    @Test
    void noTailTipIsCutAtAnyAngleInAnyView() {
        eachView((animal, view, perBlock) -> {
            double tail = animal.idleReach * animal.scale * perBlock;
            int room = view.width / 2 - 1;
            assertTrue(
                    tail <= room + PIXEL_PART,
                    "the tail of %s in %s: %.1f of %d px"
                            .formatted(animal.file, view.name, tail, room));
        });
    }

    /** Only an animal that reached out of its room gets smaller. */
    @Test
    void anAnimalWithRoomKeepsItsScale() {
        ScreenRectangle edit = EditLayout.forFrame(false).preview;
        ScreenRectangle inspect = EditLayout.forFrame(false).inspect;
        PreviewFit.Stage preview = PreviewFit.Stage.PREVIEW;
        assertEquals(20.74, perBlock(edit, preview, DILOPHOSAURUS), PER_BLOCK);
        assertEquals(18.85, perBlock(edit, preview, FEMALE_DILOPHOSAURUS), PER_BLOCK);
        assertEquals(34.75, perBlock(inspect, PreviewFit.Stage.INSPECT, DILOPHOSAURUS), PER_BLOCK);

        // The card has free room beside the model, and the tail needs only a part of it.
        assertEquals(9.69, perBlock(CardModel.Area.WIDE, TYRANNOSAURS), PER_BLOCK);
        assertEquals(11.62, perBlock(CardModel.Area.NARROW, TYRANNOSAURS), PER_BLOCK);
        List<Shown> triceratops = List.of(TRICERATOPS);
        assertEquals(18.52, perBlock(CardModel.Area.NARROW, triceratops), PER_BLOCK);
        assertEquals(40.90, perBlock(CardModel.Area.WIDE_INSPECT, triceratops), PER_BLOCK);
    }

    /** A model of a data pack has no number here, so its bounds count, as before. */
    @Test
    void anUnknownModelNeedsItsBounds() {
        EntityDimensions size =
                PreviewFit.sizeOf(
                        Constants.modLoc("of_a_data_pack"), EntityDimensions.scalable(4, 2), 1.5F);
        assertEquals(6, size.width(), MEASURED);
        assertEquals(3, size.height(), MEASURED);
    }

    private static EntityDimensions sizeOf(Shown animal) {
        return PreviewFit.sizeOf(
                Constants.modLoc(animal.file),
                EntityDimensions.scalable(animal.width, animal.height),
                animal.scale);
    }

    private static float perBlock(ScreenRectangle box, PreviewFit.Stage stage, Shown animal) {
        return PreviewFit.perBlockAt(box.width(), box.height(), stage, sizeOf(animal), PLAYER);
    }

    /** The scale of the card, which is the same for both sexes of a species. */
    private static float perBlock(CardModel.Area area, List<Shown> sexes) {
        return CardModel.perBlockAt(
                area,
                sexes.stream()
                        .map(animal ->
                                CardModel.sizeOf(
                                        Constants.modLoc(animal.file),
                                        EntityDimensions.scalable(animal.width, animal.height),
                                        animal.scale))
                        .reduce(CardFit.Size::with)
                        .orElseThrow());
    }

    /**
     * Shows each animal in each view that a dinosaur stands in: the boxes of the Edit preview and
     * its Inspect view, and the areas of the info card, in both frames of the page.
     */
    private static void eachView(Check check) {
        for (boolean narrow : new boolean[] {false, true}) {
            EditLayout layout = EditLayout.forFrame(narrow);
            Map<String, ScreenRectangle> boxes =
                    Map.of(
                            "the preview", layout.preview,
                            "the preview beside a panel", layout.besidePanel,
                            "the preview beside the colours", layout.besideColour);
            for (Shown animal : ANIMALS) {
                boxes.forEach((name, box) ->
                        check.accept(
                                animal,
                                new View(name, box.width(), box.height() - 12 - 15),
                                perBlock(box, PreviewFit.Stage.PREVIEW, animal)));
                ScreenRectangle inspect = layout.inspect;
                check.accept(
                        animal,
                        new View("Inspect", inspect.width(), inspect.height() - 20 - 16),
                        perBlock(inspect, PreviewFit.Stage.INSPECT, animal));
            }
        }
        Map<CardModel.Area, Integer> heights =
                Map.of(
                        CardModel.Area.WIDE, 40,
                        CardModel.Area.NARROW, 57,
                        CardModel.Area.WIDE_INSPECT, 124,
                        CardModel.Area.NARROW_INSPECT, 124);
        heights.forEach((area, height) -> {
            View view = new View("the card, " + area, area.width(), height);
            for (List<Shown> sexes : SPECIES) {
                float perBlock = perBlock(area, sexes);
                sexes.forEach(animal -> check.accept(animal, view, perBlock));
            }
        });
    }

    /** Checks an animal in a view at the GUI pixels per block that it gets there. */
    @FunctionalInterface
    private interface Check {
        void accept(Shown animal, View view, float perBlock);
    }

    /**
     * A view of a dinosaur.
     *
     * @param name what the view is
     * @param width the width of its box in GUI pixels
     * @param height the free height from the feet to the row of the name, in GUI pixels
     */
    private record View(String name, int width, int height) {}

    /**
     * A dinosaur as the screen shows it.
     *
     * @param file the name of its model and clip file
     * @param width the width of its model bounds, in blocks at scale 1
     * @param height the height of its model bounds
     * @param scale its scale as an adult of average size
     * @param idleReach how far its tail reaches to the side in its main idle, in blocks at scale 1
     * @param idleTop the highest point of its main idle, in blocks at scale 1
     * @param fittedTop the height that the fit leaves room for
     */
    private record Shown(
            String file,
            float width,
            float height,
            float scale,
            double idleReach,
            double idleTop,
            double fittedTop) {}

    /** A model that plays its main idle, if its file has one, and breathes as every dinosaur. */
    private static final class Idle implements GeoAnimatable {
        private final BakedGeoModel model;
        private final BakedAnimations clips;
        private final AnimationController<Idle> controller =
                new AnimationController<>(
                        "main",
                        0,
                        test -> test.setAndContinue(RawAnimation.begin().thenLoop(MAIN_IDLE)));
        private final GeoRenderState frame = new Frame();
        private final GeoModel<Idle> files = new Files();
        private double age;

        private Idle(String name) throws IOException {
            Identifier id = Constants.modLoc("entity/" + name);
            try (Reader geometry = open("models/entity/" + name + ".geo.json");
                    Reader animations = open("animations/entity/" + name + ".animation.json")) {
                this.model = Geometry.GSON.fromJson(geometry, Geometry.class).bake(id);
                this.clips =
                        new GeckoLibGsonLoader()
                                .bakeGeckoLibAnimationsFile(
                                        id,
                                        GsonHelper.parse(animations),
                                        MathParser.createWithDeduplication());
            }
        }

        private static Reader open(String file) {
            return new InputStreamReader(
                    Objects.requireNonNull(
                            PreviewFitTest.class.getResourceAsStream(ASSETS + file), file),
                    StandardCharsets.UTF_8);
        }

        /**
         * How far the model reaches in all poses. The clip and the breath last not equally long, so
         * in the game each part of the one meets each part of the other.
         */
        private Extent extent() {
            Extent extent = new Extent();
            for (int clip = 0; clip < CLIP_TICKS; clip += CLIP_STEP) {
                this.age = clip;
                ControllerState played = played();
                for (int breath = 0; breath < BREATH_TICKS; breath += BREATH_STEP) {
                    List<BoneSnapshot> bones = List.copyOf(pose(played, breath / 20.0).values());
                    bones.forEach(BoneSnapshot::apply);
                    for (GeoBone bone : this.model.topLevelBones()) {
                        extent.add(bone, new PoseStack());
                    }
                    bones.forEach(BoneSnapshot::cleanup);
                }
            }
            return extent;
        }

        /** The clip at the age, or null when the file has none. */
        private @Nullable ControllerState played() {
            if (this.clips.getAnimation(MAIN_IDLE) == null) {
                return null;
            }
            MolangQueries.Actor<Idle> actor =
                    new MolangQueries.Actor<>(
                            this,
                            this.frame,
                            this.controller,
                            this.age,
                            this.frame.getPartialTick(),
                            null,
                            null,
                            null);
            return this.controller.extractControllerState(
                    this, this.frame, null, actor, this.files);
        }

        /** The pose of the clip, and the breath on it as {@code ThroatBones.sway} adds it. */
        private Map<String, BoneSnapshot> pose(@Nullable ControllerState played, double seconds) {
            Map<String, BoneSnapshot> pose = new HashMap<>();
            for (GeoBone bone : this.model.boneLookup().get().values()) {
                pose.put(bone.name(), BoneSnapshot.create(bone));
            }
            if (played != null) {
                AnimationProcessor.createBoneSnapshots(
                        played, name -> Optional.ofNullable(pose.get(name)));
            }
            for (int index = 0; index < IdleSway.BONE_COUNT; index++) {
                BoneSnapshot bone = pose.get(IdleSway.bone(index));
                if (bone != null) {
                    double pitch = Math.toRadians(IdleSway.pitchDegrees(index, seconds));
                    double yaw = Math.toRadians(IdleSway.yawDegrees(index, seconds));
                    bone.setRotX(bone.getRotX() - (float) pitch);
                    bone.setRotY(bone.getRotY() - (float) yaw);
                }
            }
            return pose;
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return null;
        }

        /** A partial tick of 1 would ask the Minecraft client for its clock. */
        private final class Frame implements GeoRenderState {
            private final Map<DataTicket<?>, Object> data = new IdentityHashMap<>();

            @Override
            public Map<DataTicket<?>, Object> getDataMap() {
                return this.data;
            }

            @Override
            public float getPartialTick() {
                return 0.5F;
            }

            @Override
            public double getAnimatableAge() {
                return Idle.this.age;
            }
        }

        private final class Files extends GeoModel<Idle> {
            @Override
            public Identifier getModelResource(GeoRenderState renderState) {
                return null;
            }

            @Override
            public Identifier getTextureResource(GeoRenderState renderState) {
                return null;
            }

            @Override
            public Identifier getAnimationResource(Idle animal) {
                return null;
            }

            @Override
            public Animation getBakedAnimation(Idle animal, String name) {
                return Objects.requireNonNull(Idle.this.clips.getAnimation(name), name);
            }
        }
    }

    /** How far the vertices of a model reach from its feet, in blocks at scale 1. */
    private static final class Extent {
        private double top;
        private double reach;

        private void add(GeoBone bone, PoseStack poses) {
            poses.pushPose();
            RenderUtil.prepMatrixForBone(poses, bone);
            if (bone instanceof CuboidGeoBone cuboid) {
                for (GeoCube cube : cuboid.cubes) {
                    add(cube, poses);
                }
            }
            for (GeoBone child : bone.children()) {
                add(child, poses);
            }
            poses.popPose();
        }

        private void add(GeoCube cube, PoseStack poses) {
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
                    this.top = Math.max(this.top, place.y);
                    this.reach = Math.max(this.reach, Math.hypot(place.x, place.z));
                }
            }
            poses.popPose();
        }
    }
}
