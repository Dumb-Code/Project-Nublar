package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.client.model.GlowMasks;
import net.dumbcode.projectnublar.client.model.GlowRig;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.BoneMask;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Which cubes a masked pass draws, and where. The right answer is always what GeckoLib itself draws
 * for the same bones of the same animal in the same pose.
 */
class MaskedPassTest {
    private static final int VERTICES_PER_CUBE = 24;
    private static final Identifier MASK = GlowRig.id("textures/entity/raptor/glow/test.png");
    private static final int LIGHT = 0x00F000F0;

    /** The red of a hurt animal. */
    private static final int OVERLAY = OverlayTexture.pack(0, true);

    private static final int COLOUR = 0xFF123456;

    private final GlowRig rig = new GlowRig();

    /** A body with a neck, a head and an eye in a chain, and a tail beside them. */
    private final BakedGeoModel chain =
            this.rig.model(
                    "chain",
                    "body - 0 0",
                    "neck body 4 0",
                    "head neck 8 0",
                    "eye head 12 0",
                    "tail body 0 2");

    @BeforeEach
    @AfterEach
    void forgetTheNotices() {
        RenderNotices.clear();
    }

    @Test
    void onlyMaskedBonesAreDrawn() {
        Animal animal = new Animal(this.chain, MaskedPassTest::turned);

        assertEquals(
                animal.cubesOf("neck", "tail"), animal.masked(maskOf(this.chain, "neck", "tail")));
        assertEquals(
                2 * VERTICES_PER_CUBE, animal.masked(maskOf(this.chain, "neck", "tail")).size());
    }

    @Test
    void aDrawingGrandchildOfAClearBoneIsReached() {
        Animal animal = new Animal(this.chain, MaskedPassTest::turned);

        List<Vertex> drawn = animal.masked(maskOf(this.chain, "eye"));

        assertEquals(VERTICES_PER_CUBE, drawn.size());
        assertEquals(
                animal.cubesOf("eye"), drawn, "in the pose of the body, the neck and the head");
    }

    /** The bones {@code forehead} and {@code headA} have faces on the texels of the eyes too. */
    @Test
    void theEyeshineOfTheVelociraptorDrawsItsTwoEyeBonesAndNoForeheadFace() throws IOException {
        var amber = new SpeciesData.Eyeshine(0xFFB93C, 0.55);
        for (Gender sex : Gender.values()) {
            GlowMasks.Pass eyes =
                    this.rig.shippedEyeshine("velociraptor", "velociraptor", sex, amber);
            Animal animal = new Animal(this.rig.shippedModel("velociraptor"), _ -> {});

            List<Vertex> drawn = animal.masked(eyes);

            assertEquals(2 * VERTICES_PER_CUBE, drawn.size(), sex::toString);
            assertEquals(animal.cubesOf("eye_Left", "eye_Right"), drawn, sex::toString);
        }
    }

    @Test
    void aBadMaskDrawsTheWholeModelAndLogsOnce() {
        Animal animal = new Animal(this.chain, MaskedPassTest::turned);
        GlowMasks.Pass bad = maskOf(this.chain);

        List<String> lines =
                BakerRig.linesOf(() -> {
                    assertEquals(animal.whole(), animal.masked(bad));
                    assertEquals(animal.whole(), animal.masked(bad));
                });

        assertEquals(5 * VERTICES_PER_CUBE, animal.whole().size());
        assertEquals(1, lines.size(), lines::toString);
        assertTrue(
                lines.getFirst().contains("Bad mask: textures/entity/raptor/glow/test.png"),
                lines::toString);
    }

    /** The model has the crests of both sexes, one bone below the other. */
    @Test
    void aHiddenCrestStaysHiddenInAMaskedPass() throws IOException {
        BakedGeoModel model = this.rig.shippedModel("brachiosaurus");
        GlowMasks.Pass crests =
                maskOf(model, "head1", "crestMale4", "crestFemale1", "crestFemale5");

        Animal male = new Animal(model, bones -> hide(bones, "crestFemale1"));
        assertEquals(male.cubesOf("head1", "crestMale4"), male.masked(crests));
        assertEquals(2 * VERTICES_PER_CUBE, male.masked(crests).size());

        Animal female = new Animal(model, bones -> hide(bones, "crestMale1"));
        assertEquals(
                female.cubesOf("head1", "crestFemale1", "crestFemale5"), female.masked(crests));
        assertEquals(3 * VERTICES_PER_CUBE, female.masked(crests).size());

        Animal bad = new Animal(model, bones -> hide(bones, "crestFemale1"));
        assertEquals(bad.whole(), bad.masked(maskOf(model)), "a bad mask hides it too");
    }

    /** The game collects the draws of a whole herd before it draws the first one. */
    @Test
    void drawsThatWaitTogetherKeepTheirOwnAnimalAndMask() {
        Animal turned = new Animal(this.chain, MaskedPassTest::turned);
        Animal still = new Animal(this.chain, _ -> {});
        List<Vertex> eye = turned.cubesOf("eye");
        List<Vertex> tail = still.cubesOf("tail");
        for (int frame = 0; frame < 3; frame++) {
            Waiting first = turned.submit(maskOf(this.chain, "eye"));
            Waiting second = still.submit(maskOf(this.chain, "tail"));

            assertEquals(tail, second.draw());
            assertEquals(eye, first.draw());
        }
    }

    // The poses of the test.

    private static void turned(BoneSnapshots bones) {
        bones.ifPresent("body", bone -> bone.setTranslateY(3));
        bones.ifPresent("neck", bone -> bone.setRotX(0.5F));
        bones.ifPresent("head", bone -> bone.setRotY(-0.25F));
    }

    /** What the renderer does with the crest of the other sex. */
    private static void hide(BoneSnapshots bones, String crest) {
        bones.ifPresent(crest, bone -> bone.skipRender(true).skipChildrenRender(true));
    }

    /** A mask of these bones; with none it is a bad one. */
    private static GlowMasks.Pass maskOf(BakedGeoModel model, String... bones) {
        List<ModelSurface.Face> faces = new ArrayList<>();
        Map<String, String> parents = new HashMap<>();
        for (GeoBone bone : model.boneLookup().get().values()) {
            faces.add(new ModelSurface.Face(bone.name(), new float[12], 0, 0, 1, 1));
            if (bone.parent() != null) {
                parents.put(bone.name(), bone.parent().name());
            }
        }
        ModelSurface surface = ModelSurface.of(faces, parents, 1, 1);
        return new GlowMasks.Pass(MASK, BoneMask.ofBones(surface, Set.of(bones)));
    }

    /** One vertex that was drawn. */
    private record Vertex(
            float x, float y, float z, int colour, float u, float v, int overlay, int light) {}

    /** A draw that was submitted and waits for the end of the frame. */
    private record Waiting(
            PoseStack.Pose pose, SubmitNodeCollector.CustomGeometryRenderer renderer) {
        List<Vertex> draw() {
            Vertices vertices = new Vertices();
            this.renderer.render(this.pose, vertices);
            return vertices.drawn;
        }
    }

    /** One animal in one frame. It draws nothing on a screen. */
    private static final class Animal {
        private final RenderPassInfo<GeoRenderState.Impl> pass;

        private Animal(BakedGeoModel model, Consumer<BoneSnapshots> pose) {
            this.pass =
                    RenderPassInfo.create(
                            new BareRenderer(model, pose),
                            new GeoRenderState.Impl(),
                            new PoseStack(),
                            null,
                            true);
        }

        /**
         * Runs a task while the stack stands where the animal stands. As in the game, the stack is
         * somewhere else again when the draws that wait are drawn.
         */
        private void inPlace(Runnable task) {
            PoseStack poses = this.pass.poseStack();
            poses.pushPose();
            poses.translate(10, 64, -5);
            poses.scale(2, 2, 2);
            task.run();
            poses.popPose();
        }

        private Waiting submit(GlowMasks.Pass mask) {
            List<Waiting> submitted = new ArrayList<>();
            inPlace(() ->
                    MaskedPass.submit(
                            this.pass, collector(submitted), null, mask, LIGHT, OVERLAY, COLOUR));
            assertEquals(1, submitted.size());
            return submitted.getFirst();
        }

        private List<Vertex> masked(GlowMasks.Pass mask) {
            return submit(mask).draw();
        }

        /** What GeckoLib draws of this animal. */
        private List<Vertex> whole() {
            Vertices vertices = new Vertices();
            inPlace(() ->
                    this.pass.renderPosed(() ->
                            this.pass.model().render(this.pass, vertices, LIGHT, OVERLAY, COLOUR)));
            return vertices.drawn;
        }

        /** The part of {@link #whole} that these bones draw themselves, in the same order. */
        private List<Vertex> cubesOf(String... bones) {
            Vertices vertices = new Vertices();
            Set<String> wanted = Set.of(bones);
            inPlace(() ->
                    this.pass.renderPosed(() -> {
                        for (GeoBone bone : this.pass.model().topLevelBones()) {
                            draw(bone, wanted, vertices);
                        }
                    }));
            return vertices.drawn;
        }

        private void draw(GeoBone bone, Set<String> wanted, Vertices vertices) {
            PoseStack poses = new PoseStack();
            poses.last().set(this.pass.poseStack().last());
            for (GeoBone above : withAncestors(bone)) {
                RenderUtil.prepMatrixForBone(poses, above);
            }
            vertices.isRecording = wanted.contains(bone.name());
            bone.render(this.pass, poses, vertices, LIGHT, OVERLAY, COLOUR);
            for (GeoBone child : bone.children()) {
                draw(child, wanted, vertices);
            }
        }

        private static List<GeoBone> withAncestors(GeoBone bone) {
            List<GeoBone> chain = new ArrayList<>();
            for (GeoBone next = bone; next != null; next = next.parent()) {
                chain.addFirst(next);
            }
            return chain;
        }
    }

    /** Takes the draws, and copies the pose as the game does. */
    private static OrderedSubmitNodeCollector collector(List<Waiting> submitted) {
        return (OrderedSubmitNodeCollector)
                Proxy.newProxyInstance(
                        MaskedPassTest.class.getClassLoader(),
                        new Class<?>[] {OrderedSubmitNodeCollector.class},
                        (_, method, arguments) -> {
                            assertEquals("submitCustomGeometry", method.getName());
                            submitted.add(
                                    new Waiting(
                                            ((PoseStack) arguments[0]).last().copy(),
                                            (SubmitNodeCollector.CustomGeometryRenderer)
                                                    arguments[2]));
                            return null;
                        });
    }

    /** Notes each vertex. */
    private static final class Vertices implements VertexConsumer {
        private final List<Vertex> drawn = new ArrayList<>();
        private boolean isRecording = true;

        @Override
        public void addVertex(
                float x,
                float y,
                float z,
                int color,
                float u,
                float v,
                int overlayCoords,
                int lightCoords,
                float nx,
                float ny,
                float nz) {
            if (this.isRecording) {
                this.drawn.add(new Vertex(x, y, z, color, u, v, overlayCoords, lightCoords));
            }
        }

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setColor(int r, int g, int b, int a) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setColor(int color) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            throw new UnsupportedOperationException();
        }

        @Override
        public VertexConsumer setLineWidth(float width) {
            throw new UnsupportedOperationException();
        }
    }

    /** A renderer that only gives the model and the pose. */
    private static final class BareRenderer
            implements GeoRenderer<GeoAnimatable, Void, GeoRenderState.Impl> {
        private final GeoModel<GeoAnimatable> model;
        private final Consumer<BoneSnapshots> pose;

        private BareRenderer(BakedGeoModel model, Consumer<BoneSnapshots> pose) {
            this.pose = pose;
            this.model =
                    new GeoModel<>() {
                        @Override
                        public Identifier getModelResource(GeoRenderState renderState) {
                            return MASK;
                        }

                        @Override
                        public Identifier getTextureResource(GeoRenderState renderState) {
                            return MASK;
                        }

                        @Override
                        public Identifier getAnimationResource(GeoAnimatable animatable) {
                            return MASK;
                        }

                        @Override
                        public BakedGeoModel getBakedModel(Identifier location) {
                            return model;
                        }
                    };
        }

        @Override
        public GeoModel<GeoAnimatable> getGeoModel() {
            return this.model;
        }

        @Override
        public void adjustModelBonesForRender(
                RenderPassInfo<GeoRenderState.Impl> renderPassInfo, BoneSnapshots snapshots) {
            this.pose.accept(snapshots);
        }

        @Override
        public GeoRenderState.Impl createRenderState(
                GeoAnimatable animatable, @Nullable Void relatedObject) {
            return new GeoRenderState.Impl();
        }

        @Override
        public void fireCompileRenderLayersEvent() {}

        @Override
        public void fireCompileRenderStateEvent(
                GeoAnimatable animatable,
                @Nullable Void relatedObject,
                GeoRenderState.Impl renderState,
                float partialTick) {}

        @Override
        public boolean firePreRenderEvent(
                RenderPassInfo<GeoRenderState.Impl> renderPassInfo,
                SubmitNodeCollector renderTasks) {
            return true;
        }
    }
}
