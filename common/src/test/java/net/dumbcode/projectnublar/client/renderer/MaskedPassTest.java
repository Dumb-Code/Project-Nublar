package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.animatable.GeoAnimatable;
import com.geckolib.animation.state.BoneSnapshot;
import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.cache.model.cuboid.CuboidGeoBone;
import com.geckolib.cache.model.cuboid.GeoCube;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.model.GeoModel;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.GeoRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.util.RenderUtil;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.client.model.GlowMasks;
import net.dumbcode.projectnublar.client.model.GlowRig;
import net.dumbcode.projectnublar.client.renderer.bake.BakerRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.client.renderer.detail.RenderNotices;
import net.dumbcode.projectnublar.client.renderer.mask.BoneMask;
import net.dumbcode.projectnublar.client.renderer.mask.ModelSurface;
import net.dumbcode.projectnublar.client.renderer.mask.Occupancy;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * Which cubes a masked pass draws, and where. The right answer is always what GeckoLib itself draws
 * for the same bones of the same animal in the same pose.
 */
class MaskedPassTest {
    private static final int VERTICES_PER_CUBE = 24;

    /** The width and the height of a skin, in texels. */
    private static final int SKIN = 256;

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

    /** Also after a test that failed: the frame and the executor are the same for all tests. */
    @AfterEach
    void endTheFrameAndGiveTheThreadsBack() {
        FrameCount.next();
        PosedBody.executor = Util.backgroundExecutor();
    }

    @Test
    void onlyMaskedBonesAreDrawn() {
        Animal animal = new Animal(this.chain, MaskedPassTest::turned);

        assertSameVertices(
                animal.cubesOf("neck", "tail"),
                animal.masked(maskOf(this.chain, "neck", "tail")),
                "neck and tail");
        assertEquals(
                2 * VERTICES_PER_CUBE, animal.masked(maskOf(this.chain, "neck", "tail")).size());
    }

    @Test
    void aDrawingGrandchildOfAClearBoneIsReached() {
        Animal animal = new Animal(this.chain, MaskedPassTest::turned);

        List<Vertex> drawn = animal.masked(maskOf(this.chain, "eye"));

        assertEquals(VERTICES_PER_CUBE, drawn.size());
        assertSameVertices(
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
            assertSameVertices(animal.cubesOf("eye_Left", "eye_Right"), drawn, sex.toString());
        }
    }

    @Test
    void aBadMaskDrawsTheWholeModelAndLogsOnce() {
        Animal animal = new Animal(this.chain, MaskedPassTest::turned);
        GlowMasks.Pass bad = maskOf(this.chain);

        List<String> lines =
                BakerRig.linesOf(() -> {
                    assertSameVertices(animal.whole(), animal.masked(bad), "the whole model");
                    assertSameVertices(animal.whole(), animal.masked(bad), "the whole model");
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
        assertSameVertices(male.cubesOf("head1", "crestMale4"), male.masked(crests), "male");
        assertEquals(2 * VERTICES_PER_CUBE, male.masked(crests).size());

        Animal female = new Animal(model, bones -> hide(bones, "crestMale1"));
        assertSameVertices(
                female.cubesOf("head1", "crestFemale1", "crestFemale5"),
                female.masked(crests),
                "female");
        assertEquals(3 * VERTICES_PER_CUBE, female.masked(crests).size());

        Animal bad = new Animal(model, bones -> hide(bones, "crestFemale1"));
        assertSameVertices(bad.whole(), bad.masked(maskOf(model)), "a bad mask hides it too");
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

            assertSameVertices(tail, second.draw(), "tail");
            assertSameVertices(eye, first.draw(), "eye");
        }
    }

    /** The shipped models have turned cubes, flat cubes and faces with no texture. */
    @Test
    void theBodyIsTheOneThatGeckoLibDraws() throws IOException {
        for (String species :
                List.of(
                        "brachiosaurus",
                        "dilophosaurus",
                        "gallimimus",
                        "parasaurolophus",
                        "triceratops",
                        "tyrannosaurus_rex",
                        "velociraptor")) {
            BakedGeoModel model = this.rig.shippedModel(species);
            Animal animal =
                    new Animal(
                            model,
                            bones -> {
                                hide(bones, "crestFemale1");
                                for (String bone : model.boneLookup().get().keySet()) {
                                    bones.ifPresent(bone, MaskedPassTest::bent);
                                }
                            });

            List<Vertex> wanted = animal.whole();
            assertSameVertices(wanted, animal.body(), species);
            assertSameVertices(wanted, animal.body(), species + " with the kept cubes");
        }
    }

    /** Else the mask would flicker through the body: both lie on the same place. */
    @Test
    void aMaskHasTheVerticesOfTheBodyToTheLastBit() throws IOException {
        BakedGeoModel model = this.rig.shippedModel("velociraptor");
        Animal animal = new Animal(model, MaskedPassTest::turned);

        List<Vertex> eyes = animal.masked(maskOf(model, "eye_Left", "eye_Right"));

        assertEquals(2 * VERTICES_PER_CUBE, eyes.size());
        assertTrue(animal.body().containsAll(eyes));
    }

    /** The block goes past {@code addVertex} of the game, so its bytes must be the same. */
    @Test
    void theBlocksOfTwoBodiesHaveTheBytesOfVanilla() throws IOException {
        Animal animal = new Animal(this.rig.shippedModel("velociraptor"), MaskedPassTest::turned);
        List<Vertex> vertices = animal.body();
        // Single vertices around the blocks, as when something else draws with the same texture.
        Vertex single = vertices.getFirst();

        byte[] blocks =
                bytesOf(buffer -> {
                    single.addTo(buffer);
                    animal.drawBody(buffer);
                    assertEquals(vertices.size() + 1, buffer.vertices);
                    animal.drawBody(buffer);
                    single.addTo(buffer);
                    assertEquals(2, buffer.singles, "a body goes in as blocks alone");
                });
        byte[] vanilla =
                bytesOf(buffer -> {
                    single.addTo(buffer);
                    vertices.forEach(vertex -> vertex.addTo(buffer));
                    vertices.forEach(vertex -> vertex.addTo(buffer));
                    single.addTo(buffer);
                });

        assertEquals((2 * vertices.size() + 2) * EntityVertices.BYTES, blocks.length);
        assertArrayEquals(vanilla, blocks);
    }

    /** The parts of the next vertex would else go to a wrong place. */
    @Test
    void aBlockEndsAtItsLastVertex() {
        bytesOf(buffer -> {
            long first = EntityVertices.begin(buffer, 3);
            for (int i = 0; i < 3; i++) {
                EntityVertices.put(
                        first + (long) i * EntityVertices.BYTES, i, 0, 0, 0, 0, 0, 0, 0, 0);
            }
            assertEquals(3, buffer.vertices);
            assertEquals(first + 2L * EntityVertices.BYTES, buffer.vertexPointer);
        });
    }

    /** As the game does for its own vertices. */
    @Test
    void aBlockAfterHalfAVertexIsRefused() {
        bytesOf(buffer -> {
            buffer.addVertex(1, 2, 3);
            assertThrows(IllegalStateException.class, () -> EntityVertices.begin(buffer, 4));
            buffer.setColor(-1).setUv(0, 0).setOverlay(0).setLight(0).setNormal(0, 1, 0);
        });
    }

    /** A buffer with another format, as Iris makes them, gets each vertex by itself. */
    @Test
    void onlyABufferOfEntityQuadsWithRoomTakesABlock() {
        try (var memory = new ByteBufferBuilder(1024)) {
            var quads =
                    new BufferBuilder(memory, PrimitiveTopology.QUADS, DefaultVertexFormat.ENTITY);
            var blocks =
                    new BufferBuilder(memory, PrimitiveTopology.QUADS, DefaultVertexFormat.BLOCK);
            var lines =
                    new BufferBuilder(memory, PrimitiveTopology.LINES, DefaultVertexFormat.ENTITY);

            assertTrue(EntityVertices.canWrite(quads, 24));
            assertFalse(EntityVertices.canWrite(quads, 0), "a bone with no cube");
            assertFalse(EntityVertices.canWrite(blocks, 24));
            assertFalse(EntityVertices.canWrite(lines, 24), "the game writes them twice");
            assertFalse(EntityVertices.canWrite(new Vertices(), 24));

            quads.vertices = 16_777_215 - 24;
            assertTrue(EntityVertices.canWrite(quads, 24));
            assertFalse(EntityVertices.canWrite(quads, 25), "more than the game takes");
        }
    }

    /** The vertices in the memory of the game after a draw. */
    private static byte[] bytesOf(Consumer<CountingBuffer> draw) {
        try (var memory = new ByteBufferBuilder(1024)) {
            var buffer = new CountingBuffer(memory);
            draw.accept(buffer);
            try (MeshData mesh = buffer.buildOrThrow()) {
                byte[] bytes = new byte[mesh.vertexBuffer().remaining()];
                mesh.vertexBuffer().get(bytes);
                // The game leaves the last byte of a vertex as it was in the memory.
                for (int i = EntityVertices.BYTES - 1;
                        i < bytes.length;
                        i += EntityVertices.BYTES) {
                    bytes[i] = 0;
                }
                return bytes;
            }
        }
    }

    /** A buffer of the game that counts the vertices that come one by one. */
    private static final class CountingBuffer extends BufferBuilder {
        private int singles;

        private CountingBuffer(ByteBufferBuilder memory) {
            super(memory, PrimitiveTopology.QUADS, DefaultVertexFormat.ENTITY);
        }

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
            this.singles++;
            super.addVertex(x, y, z, color, u, v, overlayCoords, lightCoords, nx, ny, nz);
        }
    }

    /** The game and other mods may draw what they collected more than once. */
    @Test
    void aDrawCanBeDrawnAgainUntilTheFrameEnds() {
        FrameCount.next();
        Animal animal = new Animal(this.chain, MaskedPassTest::turned);
        Waiting body = animal.submit(null);
        Waiting eye = animal.submit(maskOf(this.chain, "eye"));

        List<Vertex> first = body.draw();
        assertEquals(first, body.draw());
        assertEquals(eye.draw(), eye.draw());

        FrameCount.next();
        assertThrows(NullPointerException.class, body::draw, "it holds the animal no longer");
        assertSame(body.renderer(), animal.submit(null).renderer(), "and is used again");
    }

    @Test
    void theBodyTellsWhoListensForThePlaceOfABoneAndAMaskDoesNot() {
        Animal animal = new Animal(this.chain, MaskedPassTest::turned);
        List<String> heard = new ArrayList<>();
        // As GeckoLib does before it submits an animal.
        animal.inPlace(animal.pass::captureModelRenderPose);
        animal.pass.addBonePositionListener("eye", (_, _, _) -> heard.add("eye"));

        animal.masked(maskOf(this.chain, "eye"));
        assertEquals(List.of(), heard);
        animal.body();
        assertEquals(List.of("eye"), heard);
    }

    /** GeckoLib catches the fault, and the next animal uses the same stack. */
    @Test
    void aDrawThatFailsLeavesTheStackAsItWas() {
        Animal animal = new Animal(this.chain, MaskedPassTest::turned);
        List<Vertex> wanted = animal.body();
        Waiting body = animal.submit(null);
        Vertices failing =
                new Vertices() {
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
                        throw new AssertionError("a fault in the first bone");
                    }
                };
        PoseStack poses = animal.pass.poseStack();
        poses.pushPose();
        PoseStack.Pose before = poses.last();

        try {
            body.renderer().render(body.pose(), failing);
        } catch (AssertionError | NoClassDefFoundError fault) {
            // GeckoLib's own log needs a loader, which a unit test has not.
            assertNotNull(fault);
        }

        assertSame(before, poses.last());
        poses.popPose();
        assertEquals(wanted, animal.body());
    }

    // The bodies that other threads pose (PosedBody).

    private static final List<String> SPECIES =
            List.of(
                    "brachiosaurus",
                    "dilophosaurus",
                    "gallimimus",
                    "parasaurolophus",
                    "triceratops",
                    "tyrannosaurus_rex",
                    "velociraptor");

    /** Equal, not nearly equal: the player must not see which thread did the work. */
    @Test
    void aPosedBodyHasTheVerticesOfTheWalkToTheLastBit() throws IOException {
        for (String species : SPECIES) {
            BakedGeoModel model = this.rig.shippedModel(species);
            Animal animal = new Animal(model, bones -> bendAll(model, bones));
            GlowMasks.Pass mask = maskOf(model, "head1", "neck1", "crestMale4", "crestFemale5");

            List<Vertex> body = animal.body();
            Waiting posed = animal.submitPosed(null);
            Waiting posedMask = animal.submitPosed(mask);
            animal.startPosed();

            assertEquals(body, posed.draw(), species);
            assertEquals(body, posed.draw(), species + ", drawn again");
            if (!mask.bones().isBad()) {
                assertEquals(animal.masked(mask), posedMask.draw(), species + ", a mask");
            }
            FrameCount.next();
        }
    }

    @Test
    void aPosedBodyGoesIntoABufferOfTheGameAsOneBlockWithTheSameBytes() throws IOException {
        for (String species : SPECIES) {
            BakedGeoModel model = this.rig.shippedModel(species);
            Animal animal = new Animal(model, bones -> bendAll(model, bones));

            byte[] posed =
                    bytesOf(buffer -> {
                        animal.drawPosed(buffer);
                        // The first body of a kind may have no block yet.
                        FrameCount.next();
                        animal.drawPosed(buffer);
                        assertEquals(0, buffer.singles, species);
                    });
            byte[] walked =
                    bytesOf(buffer -> {
                        animal.drawBody(buffer);
                        animal.drawBody(buffer);
                    });

            assertArrayEquals(walked, posed, species);
            FrameCount.next();
        }
    }

    /** The skins are in the block of the body too, and a mask on a cheek draws the same skin. */
    @Test
    void aPosedAnimalHasCheekSkinsInPlaceOfItsCheekBoxes() throws IOException {
        for (String species : SPECIES) {
            BakedGeoModel model = this.rig.shippedModel(species);
            CubeMeshes meshes = new CubeMeshes();
            Consumer<BoneSnapshots> open =
                    bones -> bones.ifPresent("jawLower1", jaw -> jaw.setRotX(-0.6F));
            Animal boxes = new Animal(model, meshes, DrawnBones.of(model, meshes), open);
            DrawnBones withSkins = DrawnBones.ofAnimal(model, meshes);
            Animal animal = new Animal(model, meshes, withSkins, open);

            List<Vertex> body = drawPosed(animal, null);
            String[] cheeks =
                    species.equals("parasaurolophus")
                            ? new String[] {"cheek1", "cheek2"}
                            : new String[] {"cheekLeft", "cheekRight"};
            List<Vertex> flat = boxes.masked(maskOf(model, cheeks));
            List<Vertex> skins = drawPosed(animal, maskOf(model, cheeks));
            List<Vertex> rest = new ArrayList<>(boxes.body());
            rest.removeAll(flat);

            assertTrue(Collections.disjoint(body, flat), species + " still draws the flat cheeks");
            assertTrue(!skins.isEmpty(), species + " has no cheek skin");
            assertEquals(rest, body.subList(0, body.size() - skins.size()), species);
            assertEquals(skins, body.subList(body.size() - skins.size(), body.size()), species);

            bytesOf(animal::drawPosed);
            FrameCount.next();
            byte[] singles = bytesOf(buffer -> body.forEach(vertex -> vertex.addTo(buffer)));
            assertArrayEquals(singles, bytesOf(animal::drawPosed), species + ", as one block");
            FrameCount.next();
        }
    }

    private static List<Vertex> drawPosed(Animal animal, GlowMasks.@Nullable Pass mask) {
        Waiting waiting = animal.submitPosed(mask);
        animal.startPosed();
        List<Vertex> drawn = waiting.draw();
        FrameCount.next();
        return drawn;
    }

    /** Each has a pose of its own, and the threads work on many at once. */
    @Test
    void aHerdOfPosedBodiesKeepsItsPosesApart() throws IOException {
        BakedGeoModel model = this.rig.shippedModel("gallimimus");
        CubeMeshes meshes = new CubeMeshes();
        DrawnBones bones = DrawnBones.of(model, meshes);
        List<Animal> herd = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            float turn = i / 100F;
            herd.add(
                    new Animal(
                            model,
                            meshes,
                            bones,
                            snapshots -> snapshots.ifPresent("neck1", bone -> bone.setRotX(turn))));
        }
        List<List<Vertex>> wanted = herd.stream().map(Animal::body).toList();
        assertNotEquals(wanted.get(1), wanted.get(2));

        for (int frame = 0; frame < 20; frame++) {
            List<Waiting> waiting = new ArrayList<>();
            for (Animal animal : herd) {
                waiting.add(animal.submitPosed(null));
                animal.startPosed();
            }
            for (int i = 0; i < herd.size(); i++) {
                assertEquals(wanted.get(i), waiting.get(i).draw(), "animal " + i);
            }
            FrameCount.next();
        }
    }

    /**
     * The camera stands at the origin of the pose. Whatever is left out of a body must lie behind
     * another side of the same box, from there.
     */
    @Test
    void onlySidesThatNobodySeesAreLeftOut() throws IOException {
        BakedGeoModel model = this.rig.shippedModel("brachiosaurus_sorna");
        for (float turn = 0; turn < 6; turn += 0.7F) {
            float yaw = turn;
            Animal animal =
                    new Animal(
                            model,
                            bones -> {
                                bones.ifPresent("neck1", bone -> bone.setRotX(yaw / 6));
                                bones.ifPresent(topOf(model), bone -> bone.setRotY(yaw));
                            });
            List<Vertex> all = animal.body();
            assertEquals(0, all.size() % VERTICES_PER_CUBE, "each box has six sides");
            animal.solid = animal.bones.solidSides(clearTexels(-1));
            List<Vertex> seen = blockOf(animal, all);

            assertTrue(seen.size() < 0.6 * all.size(), seen.size() + " of " + all.size());
            assertHiddenSidesLieBehind(all, seen);
        }
    }

    /** Through a clear texel a player sees the inside of the far sides. */
    @Test
    void aBoxWithAHoleInItsSkinKeepsAllSides() throws IOException {
        BakedGeoModel model = this.rig.shippedModel("gallimimus");
        Animal animal = new Animal(model, _ -> {});
        List<Vertex> all = animal.body();
        animal.solid = animal.bones.solidSides(clearTexels(-1));
        int solid = blockOf(animal, all).size();

        // One texel in the middle of a side of the first box.
        List<Vertex> side = all.subList(0, 4);
        float u = (side.get(0).u + side.get(2).u) / 2;
        float v = (side.get(0).v + side.get(2).v) / 2;
        int hole = (int) (v * SKIN) * SKIN + (int) (u * SKIN);
        animal.solid = animal.bones.solidSides(clearTexels(hole));
        List<Vertex> withHole = blockOf(animal, all);
        assertEquals(
                all.subList(0, VERTICES_PER_CUBE),
                withHole.subList(0, VERTICES_PER_CUBE),
                "the box with the hole");
        assertTrue(
                withHole.size() > solid && withHole.size() < all.size(),
                "the other boxes are solid");

        int[] nothing = new int[SKIN * SKIN];
        animal.solid = animal.bones.solidSides(Occupancy.ofClear(nothing, SKIN, SKIN));
        assertEquals(all, blockOf(animal, all), "a skin that is clear everywhere");
    }

    /** A flat box has two sides in one place, and both show. */
    @Test
    void aFlatBoxAndABoxWithAMissingSideKeepTheirSides() {
        int[] skin = new int[SKIN * SKIN];
        Arrays.fill(skin, -1);
        Occupancy noHole = Occupancy.ofClear(skin, SKIN, SKIN);
        for (String species : SPECIES) {
            BakedGeoModel model = assertDoesNotThrow(() -> this.rig.shippedModel(species));
            for (GeoBone bone : model.boneLookup().get().values()) {
                CuboidGeoBone cuboid = (CuboidGeoBone) bone;
                BitSet solid = new BitSet();
                CubeMesh.of(cuboid, _ -> true).addSolid(noHole, solid, 0);
                int face = 0;
                for (GeoCube cube : cuboid.cubes) {
                    int sides = (int) Arrays.stream(cube.quads()).filter(Objects::nonNull).count();
                    boolean isOpen =
                            sides < 6
                                    || cube.size().x == 0
                                    || cube.size().y == 0
                                    || cube.size().z == 0;
                    if (isOpen) {
                        assertEquals(0, solid.get(face, face + sides).cardinality(), bone.name());
                    }
                    face += sides;
                }
            }
        }
    }

    /** On a screen the camera is somewhere else, and right before the eyes a box is cut open. */
    @Test
    void onlyAnAnimalOfTheWorldThatIsNotTooNearLosesItsHiddenSides() {
        Matrix4f place = new Matrix4f().translation(12, -9, 20).scale(1.2F);
        assertTrue(PosedBody.isSeenFromOutside(place, 625, 22));
        assertFalse(PosedBody.isSeenFromOutside(place, 625, 24), "the eyes may be in the body");
        assertFalse(PosedBody.isSeenFromOutside(place, 900, 5), "it is drawn on a screen");
        assertFalse(PosedBody.isSeenFromOutside(new Matrix4f(), 625, 5), "it is on a screen");
        assertFalse(PosedBody.isSeenFromOutside(new Matrix4f(), 0, 5), "the camera is in it");
    }

    /** A skin of one colour, with one clear texel or with -1 none. */
    private static Occupancy clearTexels(int hole) {
        int[] skin = new int[SKIN * SKIN];
        Arrays.fill(skin, -1);
        if (hole >= 0) {
            skin[hole] = 0;
        }
        return Occupancy.ofClear(skin, SKIN, SKIN);
    }

    private static String topOf(BakedGeoModel model) {
        return model.topLevelBones()[0].name();
    }

    /** Those vertices of a whole body that the posed one puts into a buffer of the game. */
    private static List<Vertex> blockOf(Animal animal, List<Vertex> all) {
        // The first body of a test can come when the one before it found no room for a block.
        bytesOf(animal::drawPosed);
        FrameCount.next();
        byte[] bytes = bytesOf(animal::drawPosed);
        FrameCount.next();
        byte[] whole = bytesOf(buffer -> all.forEach(vertex -> vertex.addTo(buffer)));
        int side = 4 * EntityVertices.BYTES;
        List<Vertex> found = new ArrayList<>();
        int next = 0;
        for (int at = 0; at < bytes.length; at += side) {
            // The order stays, so each side is the next equal one of the whole body.
            while (!Arrays.equals(bytes, at, at + side, whole, next, next + side)) {
                next += side;
            }
            int first = next / EntityVertices.BYTES;
            found.addAll(all.subList(first, first + 4));
            next += side;
        }
        return found;
    }

    private static void assertHiddenSidesLieBehind(List<Vertex> all, List<Vertex> seen) {
        Set<Vertex> kept = Collections.newSetFromMap(new IdentityHashMap<>());
        kept.addAll(seen);
        for (int box = 0; box < all.size(); box += VERTICES_PER_CUBE) {
            List<List<Vertex>> front = new ArrayList<>();
            List<List<Vertex>> hidden = new ArrayList<>();
            for (int side = box; side < box + VERTICES_PER_CUBE; side += 4) {
                (kept.contains(all.get(side)) ? front : hidden).add(all.subList(side, side + 4));
            }
            for (List<Vertex> side : hidden) {
                for (float a = 0.1F; a < 1; a += 0.2F) {
                    for (float b = 0.1F; b < 1; b += 0.2F) {
                        Vector3f point = pointOn(side, a, b);
                        assertTrue(
                                front.stream().anyMatch(before -> liesBefore(before, point)),
                                "box " + box / VERTICES_PER_CUBE + ": a point of a side shows");
                    }
                }
            }
        }
    }

    private static Vector3f pointOn(List<Vertex> side, float a, float b) {
        Vector3f corner = place(side.get(0));
        Vector3f along = place(side.get(1)).sub(corner).mul(a);
        Vector3f up = place(side.get(3)).sub(corner).mul(b);
        return corner.add(along).add(up);
    }

    /** Whether the line from the origin to a point goes through a side before it gets there. */
    private static boolean liesBefore(List<Vertex> side, Vector3f point) {
        Vector3f corner = place(side.get(0));
        Vector3f along = place(side.get(1)).sub(corner);
        Vector3f up = place(side.get(3)).sub(corner);
        Vector3f normal = new Vector3f(along).cross(up);
        float share = corner.dot(normal) / point.dot(normal);
        if (!(share > 0 && share < 1)) {
            return false;
        }
        Vector3f hit = new Vector3f(point).mul(share).sub(corner);
        float a = hit.dot(along) / along.lengthSquared();
        float b = hit.dot(up) / up.lengthSquared();
        float edge = 1e-3F;
        return a > -edge && a < 1 + edge && b > -edge && b < 1 + edge;
    }

    private static Vector3f place(Vertex vertex) {
        return new Vector3f(vertex.x, vertex.y, vertex.z);
    }

    /** A body that no draw waits for must not work on into the next frame. */
    @Test
    void theEndOfTheFrameWaitsForAPosedBodyThatWasNeverDrawn() {
        AtomicInteger poses = new AtomicInteger();
        Animal animal = new Animal(this.chain, _ -> poses.incrementAndGet());
        animal.submitPosed(null);
        animal.startPosed();
        FrameCount.next();
        assertEquals(1, poses.get());
    }

    /** With a shader pack a shadow draws the same animal again. Both change its last pose. */
    @Test
    void twoPosedBodiesOfOneAnimalNeverWorkAtTheSameTime() {
        DrawnSkin drawn = new DrawnSkin();
        AtomicInteger atWork = new AtomicInteger();
        AtomicInteger most = new AtomicInteger();
        for (int frame = 0; frame < 200; frame++) {
            for (int view = 0; view < 2; view++) {
                Animal animal =
                        new Animal(
                                this.chain,
                                _ -> {
                                    most.accumulateAndGet(atWork.incrementAndGet(), Math::max);
                                    LockSupport.parkNanos(1000);
                                    atWork.decrementAndGet();
                                });
                animal.drawn = drawn;
                animal.submitPosed(null);
                animal.startPosed();
            }
            FrameCount.next();
        }
        assertEquals(1, most.get());
    }

    /** A test draws an animal at once, so its draw needs the body before the submit is over. */
    @Test
    void aSecondStartKeepsTheFirstWork() {
        AtomicInteger poses = new AtomicInteger();
        Animal animal =
                new Animal(
                        this.chain,
                        bones -> {
                            float turn = poses.incrementAndGet();
                            bones.ifPresent("neck", bone -> bone.setRotX(turn));
                        });
        animal.drawn = new DrawnSkin();
        Waiting body = animal.submitPosed(null);
        PosedBody posed = animal.posed;
        assertFalse(posed.isStarted());
        List<Vertex> drawn = body.draw();
        assertTrue(posed.isStarted(), "the draw started the work");

        animal.startPosed();

        assertEquals(1, poses.get());
        assertEquals(drawn, body.draw());
        FrameCount.next();
        assertEquals(1, poses.get());
    }

    /** As when a layer of the renderer draws the same animal again, somewhere else. */
    @Test
    void anInnerSubmitLeavesTheOuterBody() {
        PosedBody.Submitted submitted = new PosedBody.Submitted();
        Animal outer = new Animal(this.chain, MaskedPassTest::turned);
        Animal inner = new Animal(this.chain, _ -> {});

        PosedBody aroundOuter = submitted.begin();
        assertNull(aroundOuter);
        outer.submitPosed(null);
        submitted.use(outer.posed);

        PosedBody aroundInner = submitted.begin();
        assertNull(submitted.body(), "the inner submit makes a body of its own");
        inner.submitPosed(null);
        submitted.use(inner.posed);
        submitted.end(aroundInner);

        assertSame(outer.posed, submitted.body(), "the layers after it draw with the outer body");
        assertTrue(inner.posed.isStarted());
        assertFalse(outer.posed.isStarted(), "the outer layers can still change the render state");

        // An animal with no model has no body.
        submitted.end(submitted.begin());
        assertSame(outer.posed, submitted.body());
        assertFalse(outer.posed.isStarted());

        submitted.end(aroundOuter);
        assertNull(submitted.body());
        assertTrue(outer.posed.isStarted());
        FrameCount.next();
    }

    @Test
    void aPoserThatFailsHidesItsAnimalForThisFrameOnly() {
        boolean[] fails = {true};
        Animal animal =
                new Animal(
                        this.chain,
                        bones -> {
                            turned(bones);
                            if (fails[0]) {
                                throw new IllegalStateException("a fault in a clip");
                            }
                        });
        List<String> lines =
                BakerRig.linesOf(() -> {
                    Waiting body = animal.submitPosed(null);
                    animal.startPosed();
                    assertEquals(List.of(), body.draw());
                });
        assertEquals("Cannot pose an animal", lines.getFirst(), lines::toString);
        FrameCount.next();

        fails[0] = false;
        Waiting body = animal.submitPosed(null);
        animal.startPosed();
        assertEquals(5 * VERTICES_PER_CUBE, body.draw().size());
        FrameCount.next();
    }

    // The life of a submitted body. A test that holds the runs picks the moment of each one.

    /** Takes the runs in place of the threads of the game, as when all of them are busy. */
    private static List<Runnable> holdRuns() {
        List<Runnable> runs = new ArrayList<>();
        PosedBody.executor = runs::add;
        return runs;
    }

    /** Animals of one model, each with its own turn of the neck. Each pose is counted. */
    private List<Animal> herdOf(int size, AtomicInteger poses) {
        CubeMeshes meshes = new CubeMeshes();
        DrawnBones bones = DrawnBones.of(this.chain, meshes);
        List<Animal> herd = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            float turn = i / 100F;
            herd.add(
                    new Animal(
                            this.chain,
                            meshes,
                            bones,
                            snapshots -> {
                                poses.incrementAndGet();
                                snapshots.ifPresent("neck", bone -> bone.setRotX(turn));
                            }));
        }
        return herd;
    }

    private static List<Waiting> submitAndStart(List<Animal> herd) {
        List<Waiting> waiting = new ArrayList<>();
        for (Animal animal : herd) {
            waiting.add(animal.submitPosed(null));
            animal.startPosed();
        }
        return waiting;
    }

    @Test
    void aLateWorkerSkipsABodyThatWasGivenOutAgain() {
        List<Runnable> runs = holdRuns();
        AtomicInteger poses = new AtomicInteger();
        Animal animal = herdOf(1, poses).getFirst();
        Waiting first = animal.submitPosed(null);
        PosedBody body = animal.posed;
        animal.startPosed();
        first.draw();
        assertEquals(1, runs.size(), "a draw sends the batch and then does the work itself");
        // An animal that still knows the first submission of the body, which has the number 1.
        DrawnSkin late = new DrawnSkin();
        late.posesWith(body, 1);
        FrameCount.next();

        Waiting second = animal.submitPosed(null);
        assertSame(body, animal.posed);
        animal.startPosed();
        runs.getFirst().run();
        late.finishPose();
        assertEquals(1, poses.get(), "only the first submission had the number of the late ones");

        second.draw();
        assertEquals(2, poses.get());
    }

    /** The executor is so late that the render thread did all the work for two frames. */
    @Test
    void aBatchWhoseRunIsLateIsNotFilledAgain() {
        List<Runnable> runs = holdRuns();
        AtomicInteger poses = new AtomicInteger();
        List<Animal> herd = herdOf(6, poses);
        for (int frame = 0; frame < 2; frame++) {
            submitAndStart(herd).forEach(Waiting::draw);
            FrameCount.next();
        }
        submitAndStart(herd);
        assertEquals(3, runs.size());
        assertNotSame(runs.get(0), runs.get(1));
        assertNotSame(runs.get(0), runs.get(2));
        assertNotSame(runs.get(1), runs.get(2));

        runs.get(0).run();
        runs.get(1).run();
        assertEquals(12, poses.get(), "a late run has nothing to do");
        runs.get(2).run();
        assertEquals(18, poses.get(), "the run of this frame does all of it");
        FrameCount.next();

        submitAndStart(herd);
        assertTrue(runs.subList(0, 3).contains(runs.get(3)), "a batch whose run is over");
    }

    @Test
    void aBodyThatTheDrawTookIsNotRunTwice() {
        List<Runnable> runs = holdRuns();
        AtomicInteger poses = new AtomicInteger();
        List<Animal> herd = herdOf(6, poses);
        List<Waiting> waiting = submitAndStart(herd);
        List<Vertex> drawn = waiting.get(3).draw();
        assertEquals(1, poses.get());

        runs.getFirst().run();

        assertEquals(6, poses.get(), "the run does the five others");
        assertEquals(drawn, waiting.get(3).draw());
        waiting.forEach(Waiting::draw);
        assertEquals(6, poses.get(), "and the draws do none again");
    }

    /**
     * The thread goes on only when the draw waits for it, so the test needs no sleep. An interrupt
     * does not end the wait, and is not lost.
     */
    @Test
    @Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void aDrawWaitsForTheThreadThatHasItsBody() throws InterruptedException {
        List<Runnable> runs = holdRuns();
        Thread render = Thread.currentThread();
        CountDownLatch taken = new CountDownLatch(1);
        AtomicBoolean isDrawn = new AtomicBoolean();
        Animal animal =
                new Animal(
                        this.chain,
                        bones -> {
                            taken.countDown();
                            awaitWaiting(render, isDrawn);
                            render.interrupt();
                            awaitWaiting(render, isDrawn);
                            turned(bones);
                        });
        List<Animal> herd = new ArrayList<>(List.of(animal));
        herd.addAll(herdOf(5, new AtomicInteger()));
        Waiting body = submitAndStart(herd).getFirst();
        Util.backgroundExecutor().execute(runs.getFirst());
        taken.await();

        List<Vertex> drawn = body.draw();
        isDrawn.set(true);

        assertEquals(new Animal(this.chain, MaskedPassTest::turned).body(), drawn);
        assertTrue(Thread.interrupted());
    }

    /** Returns when a thread waits for a body, or when its draw did not wait and is over. */
    private static void awaitWaiting(Thread render, AtomicBoolean isDrawn) {
        while (!isDrawn.get()
                && (render.isInterrupted()
                        || !(LockSupport.getBlocker(render) instanceof PosedBody))) {
            Thread.onSpinWait();
        }
    }

    @Test
    void aPartBatchEndsWithTheFrame() {
        List<Runnable> runs = holdRuns();
        AtomicInteger poses = new AtomicInteger();
        List<Animal> herd = herdOf(8, poses);
        submitAndStart(herd);
        assertEquals(1, runs.size(), "two of the eight wait for more");
        Animal idle = herdOf(1, poses).getFirst();
        idle.submitPosed(null);
        PosedBody neverStarted = idle.posed;
        idle.posed = null;

        FrameCount.next();
        assertEquals(8, poses.get(), "all but the one that nothing started");
        assertEquals(2, runs.size());
        idle.submitPosed(null);
        assertSame(neverStarted, idle.posed, "it serves the next frame too");

        idle.startPosed();
        FrameCount.next();
        assertEquals(9, poses.get(), "nothing of the frame before is left");
        runs.forEach(Runnable::run);
        assertEquals(9, poses.get());
    }

    /** With an error the game stops. The frame has to end before that, and not wait for ever. */
    @Test
    @Timeout(value = 60, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
    void aPoserThatThrowsStillEndsTheFrame() {
        List<Runnable> runs = holdRuns();
        AtomicBoolean fails = new AtomicBoolean();
        Consumer<BoneSnapshots> fault =
                _ -> {
                    if (fails.get()) {
                        throw new IllegalStateException("a fault in a clip");
                    }
                };
        Consumer<BoneSnapshots> error =
                _ -> {
                    if (fails.get()) {
                        throw new AssertionError("an error in a clip");
                    }
                };
        List<Animal> herd = new ArrayList<>();
        herd.add(new Animal(this.chain, fault));
        herd.add(new Animal(this.chain, error));
        herd.addAll(herdOf(4, new AtomicInteger()));
        assertAllAreDrawn(submitAndStart(herd));
        FrameCount.next();

        fails.set(true);
        List<Waiting> waiting = submitAndStart(herd);
        BakerRig.linesOf(() -> assertThrows(AssertionError.class, runs.getLast()::run));
        assertEquals(List.of(), waiting.get(0).draw());
        assertEquals(List.of(), waiting.get(1).draw());
        assertAllAreDrawn(waiting.subList(2, 6));
        FrameCount.next();

        fails.set(false);
        assertAllAreDrawn(submitAndStart(herd));
    }

    private static void assertAllAreDrawn(List<Waiting> herd) {
        for (Waiting body : herd) {
            assertEquals(5 * VERTICES_PER_CUBE, body.draw().size());
        }
    }

    /**
     * Both lie in one batch: the draw does the second one, and the run then does the first. One
     * poser serves both, so only the pass tells it which animal it is. The first animal leaves out
     * its hidden sides, and the second one gets the same body later and shows all of its own.
     */
    @Test
    void twoAnimalsOfOneModelKeepTheirOwnInputs() {
        List<Runnable> runs = holdRuns();
        DrawnBones bones = new Animal(this.chain, _ -> {}).bones;
        BitSet solid = bones.solidSides(clearTexels(-1));
        Inputs one = new Inputs(passAt(3, 0.5F), solid, LIGHT, OVERLAY, COLOUR);
        Inputs other =
                new Inputs(passAt(-7, 0), null, 0x00700030, OverlayTexture.NO_OVERLAY, 0xFFABCDEF);
        // The first body of a test can come when the one before it found no room for a block.
        one.bytesOf(one.submit(bones));
        FrameCount.next();
        PosedBody shared = one.submit(bones);
        byte[] oneAlone = one.bytesOf(shared);
        FrameCount.next();
        assertSame(shared, other.submit(bones));
        byte[] otherAlone = other.bytesOf(shared);
        FrameCount.next();
        int whole = 5 * VERTICES_PER_CUBE * EntityVertices.BYTES;
        assertTrue(oneAlone.length < whole, oneAlone.length + " of " + whole);
        assertEquals(whole, otherAlone.length);

        PosedBody first = one.submit(bones);
        PosedBody second = other.submit(bones);
        assertArrayEquals(otherAlone, other.bytesOf(second));
        runs.getLast().run();
        assertArrayEquals(oneAlone, one.bytesOf(first));
        assertArrayEquals(otherAlone, other.bytesOf(second));
    }

    /** The pass of an animal of the chain, with a turn of its neck in its render state. */
    private RenderPassInfo<LivingEntityRenderState> passAt(float x, float turn) {
        PoseStack place = new PoseStack();
        place.translate(x, 64, -5);
        var pass = passOf(this.chain, _ -> {}, place);
        pass.renderState().xRot = turn;
        return pass;
    }

    private static void turnNeck(
            RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots bones) {
        bones.ifPresent("neck", bone -> bone.setRotX(pass.renderState().xRot));
    }

    /** What an animal gives to its body. */
    private record Inputs(
            RenderPassInfo<LivingEntityRenderState> pass,
            @Nullable BitSet solid,
            int light,
            int overlay,
            int colour) {
        private PosedBody submit(DrawnBones bones) {
            PosedBody body =
                    PosedBody.of(
                            bones,
                            this.pass,
                            MaskedPassTest::turnNeck,
                            null,
                            this.light,
                            this.overlay,
                            this.colour);
            if (this.solid != null) {
                body.hideSides(this.solid);
            }
            body.start();
            return body;
        }

        private byte[] bytesOf(PosedBody body) {
            return MaskedPassTest.bytesOf(
                    buffer -> body.draw(null, buffer, this.light, this.overlay, this.colour));
        }
    }

    @Test
    void aSecondHerdInOneFrameGrowsTheStorage() {
        AtomicInteger poses = new AtomicInteger();
        List<Animal> herds = herdOf(200, poses);
        List<List<Vertex>> wanted = herds.stream().map(Animal::body).toList();
        assertNotEquals(wanted.get(99), wanted.get(199));
        poses.set(0);
        int all = 0;
        for (int size : new int[] {100, 100, 200, 100, 200}) {
            List<Waiting> waiting = submitAndStart(herds.subList(0, size));
            for (int i = 0; i < size; i++) {
                assertEquals(wanted.get(i), waiting.get(i).draw(), "animal " + i + " of " + size);
            }
            FrameCount.next();
            all += size;
            assertEquals(all, poses.get());
        }
    }

    private static void bendAll(BakedGeoModel model, BoneSnapshots bones) {
        hide(bones, "crestFemale1");
        for (String bone : model.boneLookup().get().keySet()) {
            bones.ifPresent(bone, MaskedPassTest::bent);
        }
    }

    private static void assertSameVertices(List<Vertex> wanted, List<Vertex> drawn, String what) {
        assertTrue(!wanted.isEmpty(), what);
        assertEquals(wanted.size(), drawn.size(), what);
        for (int i = 0; i < wanted.size(); i++) {
            Vertex a = wanted.get(i);
            Vertex b = drawn.get(i);
            // One matrix in place of two rounds a little differently.
            float[] numbersA = {a.x, a.y, a.z, a.normalX, a.normalY, a.normalZ, a.u, a.v};
            float[] numbersB = {b.x, b.y, b.z, b.normalX, b.normalY, b.normalZ, b.u, b.v};
            assertArrayEquals(numbersA, numbersB, 1e-4F, what + ", vertex " + i);
            assertEquals(a.colour, b.colour, what);
            assertEquals(a.overlay, b.overlay, what);
            assertEquals(a.light, b.light, what);
        }
    }

    // The poses of the test.

    /** A little of everything that a clip can do to a bone. */
    private static void bent(BoneSnapshot bone) {
        bone.setRotation(0.1F, -0.2F, 0.05F).setTranslation(0.5F, 1, -0.25F).setScale(1, 1.1F, 1);
    }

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
            float x,
            float y,
            float z,
            int colour,
            float u,
            float v,
            int overlay,
            int light,
            float normalX,
            float normalY,
            float normalZ) {
        void addTo(VertexConsumer buffer) {
            buffer.addVertex(
                    this.x,
                    this.y,
                    this.z,
                    this.colour,
                    this.u,
                    this.v,
                    this.overlay,
                    this.light,
                    this.normalX,
                    this.normalY,
                    this.normalZ);
        }
    }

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
        private final RenderPassInfo<LivingEntityRenderState> pass;
        private final CubeMeshes meshes;
        private final DrawnBones bones;
        private final Consumer<BoneSnapshots> pose;
        private @Nullable DrawnSkin drawn;
        private @Nullable PosedBody posed;
        private @Nullable BitSet solid;

        private Animal(BakedGeoModel model, Consumer<BoneSnapshots> pose) {
            this(model, new CubeMeshes(), null, pose);
        }

        private Animal(
                BakedGeoModel model,
                CubeMeshes meshes,
                @Nullable DrawnBones bones,
                Consumer<BoneSnapshots> pose) {
            this.meshes = meshes;
            this.bones = bones == null ? DrawnBones.of(model, meshes) : bones;
            this.pose = pose;
            this.pass = passOf(model, pose, new PoseStack());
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

        /** As {@link #submit}, with a body that another thread poses after {@link #startPosed}. */
        private Waiting submitPosed(GlowMasks.@Nullable Pass mask) {
            inPlace(() -> {
                if (this.posed == null) {
                    this.posed =
                            PosedBody.of(
                                    this.bones,
                                    this.pass,
                                    (_, snapshots) -> this.pose.accept(snapshots),
                                    this.drawn,
                                    LIGHT,
                                    OVERLAY,
                                    COLOUR);
                }
            });
            return submit(mask);
        }

        private void startPosed() {
            if (this.solid != null) {
                this.posed.hideSides(this.solid);
            }
            this.posed.start();
            this.posed = null;
        }

        private void drawPosed(VertexConsumer buffer) {
            Waiting body = submitPosed(null);
            startPosed();
            body.renderer().render(body.pose(), buffer);
        }

        /** Submits a mask, or with null the whole body. */
        private Waiting submit(GlowMasks.@Nullable Pass mask) {
            List<Waiting> submitted = new ArrayList<>();
            inPlace(() ->
                    MaskedPass.submit(
                            this.pass,
                            collector(submitted),
                            null,
                            this.meshes,
                            this.posed,
                            mask,
                            LIGHT,
                            OVERLAY,
                            COLOUR));
            assertEquals(1, submitted.size());
            return submitted.getFirst();
        }

        private List<Vertex> masked(GlowMasks.Pass mask) {
            return submit(mask).draw();
        }

        /** Draws the whole body into a buffer of the game. */
        private void drawBody(VertexConsumer buffer) {
            Waiting body = submit(null);
            body.renderer().render(body.pose(), buffer);
        }

        private List<Vertex> body() {
            return submit(null).draw();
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
    private static class Vertices implements VertexConsumer {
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
                this.drawn.add(
                        new Vertex(x, y, z, color, u, v, overlayCoords, lightCoords, nx, ny, nz));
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

    /**
     * Makes the pass of an animal that draws nothing on a screen.
     *
     * @param pose poses its bones when GeckoLib walks them
     * @param place where it stands
     */
    static RenderPassInfo<LivingEntityRenderState> passOf(
            BakedGeoModel model, Consumer<BoneSnapshots> pose, PoseStack place) {
        return RenderPassInfo.create(
                new BareRenderer(model, pose), new State(), place, new CameraRenderState(), true);
    }

    /** The render state of an animal. In the game GeckoLib adds the data to vanilla's class. */
    private static final class State extends LivingEntityRenderState {
        private final Map<DataTicket<?>, Object> data = new IdentityHashMap<>();

        @Override
        public Map<DataTicket<?>, Object> getDataMap() {
            return this.data;
        }
    }

    /** A renderer that only gives the model and the pose. */
    private static final class BareRenderer
            implements GeoRenderer<GeoAnimatable, Void, LivingEntityRenderState> {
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
                RenderPassInfo<LivingEntityRenderState> renderPassInfo, BoneSnapshots snapshots) {
            this.pose.accept(snapshots);
        }

        @Override
        public LivingEntityRenderState createRenderState(
                GeoAnimatable animatable, @Nullable Void relatedObject) {
            return new State();
        }

        @Override
        public void fireCompileRenderLayersEvent() {}

        @Override
        public void fireCompileRenderStateEvent(
                GeoAnimatable animatable,
                @Nullable Void relatedObject,
                LivingEntityRenderState renderState,
                float partialTick) {}

        @Override
        public boolean firePreRenderEvent(
                RenderPassInfo<LivingEntityRenderState> renderPassInfo,
                SubmitNodeCollector renderTasks) {
            return true;
        }
    }
}
