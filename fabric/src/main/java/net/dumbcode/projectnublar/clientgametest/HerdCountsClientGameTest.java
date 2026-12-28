package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import jdk.jfr.Recording;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.renderer.bake.BakeKey;
import net.dumbcode.projectnublar.client.renderer.bake.SkinBaker;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.dumbcode.projectnublar.clientgametest.DrawnFrames.Frame;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What a herd costs to draw: 20 Gallimimus and behind them ten Dilophosaurus, each in its own
 * colours, at the places of the picture that was taken before the skins were baked. Before, the 20
 * Gallimimus drew 360 passes with 570,240 vertices in each frame and the ten Dilophosaurus 200
 * passes with 504,000. The test reads no time: this machine may have no graphics card.
 *
 * <ul>
 *   <li>{@code f24_herd}: both herds from above at noon. Each animal is whole and coloured, no two
 *       of a species alike, and none is grey, black or checked in pink.
 *   <li>{@code f24_herd_beside}: the picture from before at the left, when the run finds it, and
 *       this one at the right. The same animal has the same colours in both, but for the male
 *       Dilophosaurus: they have a new skin with fewer layers. The females are a tenth larger now.
 * </ul>
 */
public final class HerdCountsClientGameTest implements FabricClientGameTest {
    private static final WindowSize WINDOW = new WindowSize(1280, 720, 2);

    /** The ground below the camera. */
    private static final Vec3 HERD_GROUND = new Vec3(8.5, EggScene.FLOOR_Y, -28);

    /** The picture of the same herds before the bake. It is in no jar and in no commit. */
    private static final Path BEFORE =
            Path.of(
                    ".superpowers",
                    "sdd",
                    "2026-12-23-f2.4-appearance",
                    "before",
                    "f24_reference_herd.png");

    private static final Vec3 NEAR_EYE = new Vec3(0, 12, 0);
    private static final Vec3 NEAR_TARGET = new Vec3(0, 1.5, 9.5);

    /** The front row of the Gallimimus is 60 blocks away from here, the last one 68. */
    private static final Vec3 FAR_EYE = new Vec3(0, 12, -54);

    private static final Expected GALLIMIMUS =
            new Expected(HerdCostCases.GALLIMIMUS, 360, 570_240, 31_680);
    private static final Expected DILOPHOSAURUS =
            new Expected(HerdCostCases.DILOPHOSAURUS, 200, 504_000, 25_200);
    private static final double VERTICES_TOLERANCE = 0.02;

    private static final int ANIMALS = HerdCostCases.GALLIMIMUS + HerdCostCases.DILOPHOSAURUS;

    /** One skin comes in each frame, after the layer files are read. */
    private static final int SKIN_FRAMES = 1200;

    private static final int WATCHED_FRAMES = 30;
    private static final int CHUNK_TIMEOUT_TICKS = 1200;
    private static final int EFFECT_TIMEOUT_TICKS = 100;
    private static final int HALF_A_DAY = 12_000;

    /** What midnight takes from the light of the sky, of 15. */
    private static final int MIDNIGHT_DARK = 11;

    /** At 60 blocks a Gallimimus takes a new pose in one frame of so many. */
    private static final int FAR_TURNS = 3;

    private static final int FAR_FRAMES = 90;

    // The clip can stand still for a moment, so not each new pose shows.
    private static final double FEWEST_NEW_POSES = 0.27;
    private static final double FEWEST_NEW_POSES_NEAR = 0.95;
    private static final double SAME_POSE = 1e-6;

    // The recording.
    private static final int WARM_UP_FRAMES = 60;
    private static final int RECORDED_FRAMES = 2400;
    private static final int LEAST_SAMPLES = 100;

    /** So often the recording must show the one box that each animal makes in each round. */
    private static final int LEAST_ALLOWED = 12;

    private static final String RECORDING = "f24_herd_garbage.jfr";
    private static final int RESTING = 5;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (LogLines log = LogLines.start();
                TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            try (Restore _ = scene.eggs.processor.window(WINDOW);
                    Restore _ = scene.noHud()) {
                world.getConnection().waitForChunksRender();
                Run run = new Run(scene, HerdCostCases.place(context, world, HERD_GROUND));
                run.eachAnimalGetsItsOwnSkin();
                run.eachAnimalIsOnePass();
                run.photograph();
                run.aFarHerdTakesNewPosesLessOften();
                run.nothingIsMadeInAFrameWhileNothingChanges();
            }
            scene.check(
                    log.with("Error while rendering GeckoLib model").isEmpty(),
                    "GeckoLib could not draw a model; the log says why");
            scene.report();
        }
    }

    /**
     * What a herd draws in each frame.
     *
     * @param animals the animals of the herd, and so the passes now
     * @param passesBefore the passes of a drawing layer by layer
     * @param verticesBefore the vertices of a drawing layer by layer
     * @param vertices the vertices of one pass for each animal
     */
    private record Expected(int animals, int passesBefore, int verticesBefore, int vertices) {
        void check(StillAnimalScene scene, String who, int passes, int drawn) {
            scene.check(
                    passes == this.animals,
                    who + " draw " + passes + " passes in a frame, not " + this.animals);
            scene.check(
                    Math.abs((double) drawn / this.vertices - 1) < VERTICES_TOLERANCE,
                    who + " draw " + drawn + " vertices in a frame, not " + this.vertices);
        }
    }

    /** The steps with their scene. GameTest thread only. */
    private static final class Run {
        private final StillAnimalScene scene;
        private final ClientGameTestContext context;
        private final HerdCostCases herds;

        private Run(StillAnimalScene scene, HerdCostCases herds) {
            this.scene = scene;
            this.context = scene.eggs.context;
            this.herds = herds;
        }

        /** No two animals have the same colours, so 30 different skins are their own ones. */
        void eachAnimalGetsItsOwnSkin() {
            int frames =
                    PresentedFrames.until(
                            this.context,
                            SKIN_FRAMES,
                            "a skin of its own for each of the " + ANIMALS + " animals",
                            (client, number) -> skins(dinosaurs(client), number).size() == ANIMALS);
            Constants.LOG.info("Playtest: {} skins after {} frames", ANIMALS, frames);
        }

        /** Returns the skins that some animals draw in a frame; none for a layer file. */
        private static Set<BakeKey> skins(List<Dinosaur> animals, long number) {
            Set<BakeKey> skins = new HashSet<>();
            for (Dinosaur animal : animals) {
                Identifier texture = animal.drawnSkin().textureOf(number);
                BakeKey key = texture == null ? null : SkinBaker.get().keyOf(texture);
                if (key != null) {
                    skins.add(key);
                }
            }
            return skins;
        }

        private static List<Dinosaur> dinosaurs(Minecraft client, Body body) {
            return dinosaurs(client).stream()
                    .filter(animal -> animal.getType() == body.type())
                    .toList();
        }

        private static List<Dinosaur> dinosaurs(Minecraft client) {
            List<Dinosaur> found = new ArrayList<>();
            for (Entity entity : client.level.entitiesForRendering()) {
                if (entity instanceof Dinosaur animal) {
                    found.add(animal);
                }
            }
            return found;
        }

        // The passes and the vertices.

        void eachAnimalIsOnePass() {
            List<HerdCostCases.Count> counts = this.herds.count();
            check(counts.getFirst(), GALLIMIMUS);
            check(counts.getLast(), DILOPHOSAURUS);
            checkFrames(Body.GALLIMIMUS, GALLIMIMUS);
            checkFrames(Body.DILOPHOSAURUS, DILOPHOSAURUS);
        }

        private void check(HerdCostCases.Count count, Expected expected) {
            Constants.LOG.info(
                    "Herd counts: {}; before the bake {} passes and {} vertices",
                    count,
                    expected.passesBefore(),
                    expected.verticesBefore());
            expected.check(
                    this.scene,
                    count.animals() + " " + count.species(),
                    count.passes(),
                    count.vertices());
        }

        /** The same counts in the frames that the game itself drew. */
        private void checkFrames(Body body, Expected expected) {
            for (List<Frame> frame : GameDraws.ofSpecies(this.context, one(body), WATCHED_FRAMES)) {
                int passes = 0;
                int vertices = 0;
                for (Frame animal : frame) {
                    passes += animal.drawn().types().size();
                    vertices += animal.drawn().vertices();
                }
                expected.check(this.scene, frame.size() + " " + body, passes, vertices);
            }
        }

        private UUID one(Body body) {
            return all(body).getFirst();
        }

        private List<UUID> all(Body body) {
            return this.context.computeOnClient(
                    client -> dinosaurs(client, body).stream().map(Entity::getUUID).toList());
        }

        void photograph() {
            Path picture = this.scene.picture("f24_herd");
            Path before = before(picture);
            if (before == null) {
                Constants.LOG.warn("Playtest: no picture {} to put beside f24_herd", BEFORE);
                return;
            }
            PictureSheet.beside(
                    picture, "f24_herd_beside", Pictures.read(before), Pictures.read(picture));
        }

        private static @Nullable Path before(Path picture) {
            for (Path folder = picture.toAbsolutePath().normalize().getParent();
                    folder != null;
                    folder = folder.getParent()) {
                if (Files.isRegularFile(folder.resolve(BEFORE))) {
                    return folder.resolve(BEFORE);
                }
            }
            return null;
        }

        // The far herd.

        void aFarHerdTakesNewPosesLessOften() {
            double near = shareOf(newPoses(WATCHED_FRAMES));
            this.scene.check(
                    near >= FEWEST_NEW_POSES_NEAR,
                    "Near the camera only " + near + " of the Gallimimus take a new pose");
            stand(FAR_EYE, NEAR_TARGET);
            Map<Long, Set<Integer>> moved = newPoses(FAR_FRAMES);
            double far = shareOf(moved);
            Constants.LOG.info(
                    "Playtest: {} of the Gallimimus take a new pose in a frame, near {}",
                    far,
                    near);
            this.scene.check(
                    far >= FEWEST_NEW_POSES,
                    "At 60 blocks "
                            + far
                            + " of the Gallimimus take a new pose in a frame, not a third");
            checkTurns(moved);
            stand(NEAR_EYE, NEAR_TARGET);
        }

        /**
         * Checks each frame of the far herd: only those animals take a new pose whose turn it is by
         * their entity ids, so the work of the herd is spread over the frames. And each animal has
         * its turn.
         */
        private void checkTurns(Map<Long, Set<Integer>> moved) {
            Set<Integer> herd =
                    this.context.computeOnClient(client ->
                            dinosaurs(client, Body.GALLIMIMUS).stream()
                                    .map(Entity::getId)
                                    .collect(Collectors.toSet()));
            long turns = herd.stream().map(id -> id % FAR_TURNS).distinct().count();
            require(turns == FAR_TURNS, "The ids of the herd have only " + turns + " turns");

            Map<Long, List<Integer>> outOfTurn = new LinkedHashMap<>();
            Set<Integer> still = new HashSet<>(herd);
            moved.forEach((number, animals) -> {
                still.removeAll(animals);
                List<Integer> wrong =
                        animals.stream().filter(id -> (number + id) % FAR_TURNS != 0).toList();
                if (!wrong.isEmpty()) {
                    outOfTurn.put(number, wrong);
                }
            });
            this.scene.check(
                    outOfTurn.isEmpty(),
                    "At 60 blocks animals take a new pose out of their turn, by frame: "
                            + outOfTurn);
            this.scene.check(still.isEmpty(), "At 60 blocks these animals never move: " + still);
        }

        /** Returns the share of the Gallimimus that take a new pose in a frame. */
        private static double shareOf(Map<Long, Set<Integer>> moved) {
            int poses = moved.values().stream().mapToInt(Set::size).sum();
            return (double) poses / (moved.size() * HerdCostCases.GALLIMIMUS);
        }

        /**
         * Returns the entity ids of the Gallimimus whose model moved since the frame before, by the
         * number of the frame.
         */
        private Map<Long, Set<Integer>> newPoses(int frames) {
            Map<Integer, DrawnAnimal> last = new HashMap<>();
            Map<Long, Set<Integer>> moved = new LinkedHashMap<>();
            for (List<Frame> frame :
                    GameDraws.ofSpecies(this.context, one(Body.GALLIMIMUS), frames + 1)) {
                require(
                        frame.size() == HerdCostCases.GALLIMIMUS,
                        "A frame draws " + frame.size() + " Gallimimus");
                boolean isFirst = last.isEmpty();
                Set<Integer> inFrame = new HashSet<>();
                for (Frame animal : frame) {
                    DrawnAnimal before = last.put(animal.entityId(), animal.drawn());
                    if (before != null && animal.drawn().farthest(before) > SAME_POSE) {
                        inFrame.add(animal.entityId());
                    }
                }
                require(
                        last.size() == HerdCostCases.GALLIMIMUS,
                        "The frames draw " + last.size() + " different Gallimimus");
                if (!isFirst) {
                    moved.put(frame.getFirst().number(), inFrame);
                }
            }
            require(moved.size() == frames, "Only " + moved.size() + " frames");
            return moved;
        }

        private void stand(Vec3 eye, Vec3 target) {
            double eyeHeight =
                    this.context.computeOnClient(client -> (double) client.player.getEyeHeight());
            Vec3 place = HERD_GROUND.add(eye);
            this.scene.eggs.input.stand(place.subtract(0, eyeHeight, 0), HERD_GROUND.add(target));
            this.scene.eggs.world.getConnection().waitForChunksRender(false, CHUNK_TIMEOUT_TICKS);
            PresentedFrames.until(
                    this.context,
                    SKIN_FRAMES,
                    "every Gallimimus with its skin from the new place",
                    (client, number) ->
                            skins(dinosaurs(client, Body.GALLIMIMUS), number).size()
                                    == HerdCostCases.GALLIMIMUS);
            // The sway fades out, and the distance band settles.
            PresentedFrames.pass(this.context, FAR_FRAMES);
        }

        // The garbage.

        /**
         * Records many drawings of the herds by night. Some of the animals rest and one glows, so
         * the shining eyes, the eyelids and the outline are among them.
         */
        void nothingIsMadeInAFrameWhileNothingChanges() {
            this.scene.eggs.input.command("time add " + HALF_A_DAY);
            for (UUID id : all(Body.GALLIMIMUS).subList(0, RESTING)) {
                this.scene.change(
                        id, animal -> animal.getEntityData().set(Dinosaur.IS_RESTING_STATE, true));
            }
            UUID glowing = one(Body.DILOPHOSAURUS);
            this.scene.change(
                    glowing,
                    animal ->
                            animal.addEffect(
                                    new MobEffectInstance(
                                            MobEffects.GLOWING,
                                            MobEffectInstance.INFINITE_DURATION)));
            this.context.waitFor(
                    client ->
                            client.level.getSkyDarken() >= MIDNIGHT_DARK
                                    && client.shouldEntityAppearGlowing(
                                            EggScene.dinosaur(client.level, glowing)),
                    EFFECT_TIMEOUT_TICKS);

            HerdLoad load = new HerdLoad();
            PresentedFrames.each(this.context, WARM_UP_FRAMES, load::draw);
            requireEveryKindOfPass();
            Baker before = this.context.computeOnClient(client -> Baker.now());
            RenderGarbage garbage = record(load);
            Baker after = this.context.computeOnClient(client -> Baker.now());

            this.scene.check(
                    before.equals(after),
                    "With nothing changing the baker went from " + before + " to " + after);
            Constants.LOG.info(
                    "Playtest: {} allocation samples, {} of them in {} drawings of an animal."
                            + " Allowed: {}, because: {}. In other packages: {}. The pose list of"
                            + " the game grew in {}",
                    garbage.samples(),
                    garbage.drawing(),
                    load.drawings,
                    garbage.allowed(),
                    RenderGarbage.reasons(),
                    garbage.elsewhere(),
                    garbage.poseList());
            require(
                    garbage.drawing() >= LEAST_SAMPLES,
                    "The recording has only "
                            + garbage.drawing()
                            + " samples of the drawing: it shows nothing");
            // This box is small and made once in each round, as a fault would be.
            int boxes = garbage.allowed().values().stream().mapToInt(Integer::intValue).sum();
            require(
                    boxes >= LEAST_ALLOWED,
                    "The recording shows the one box of each drawing only "
                            + boxes
                            + " times, so it can miss an object as small");
            // For each animal it would show as often as the box, and more.
            this.scene.check(
                    garbage.poseList() < LEAST_ALLOWED,
                    "The pose list grows for each animal: " + garbage.poseList() + " samples");
            this.scene.check(
                    garbage.faults().isEmpty(),
                    "The drawing makes garbage in each frame: " + garbage.faults());
        }

        /** The recording says nothing about a pass that no animal draws. */
        private void requireEveryKindOfPass() {
            int lights = 0;
            int outlines = 0;
            for (Frame frame :
                    GameDraws.ofSpecies(this.context, one(Body.DILOPHOSAURUS), 1).getFirst()) {
                lights += GameDraws.passes(frame.drawn(), GameDraws::isGlow).size();
                outlines += GameDraws.passes(frame.drawn(), RenderType::isOutline).size();
            }
            require(
                    lights == HerdCostCases.DILOPHOSAURUS && outlines == 1,
                    "By night the Dilophosaurus draw "
                            + lights
                            + " passes of light and "
                            + outlines
                            + " outlines");
            int lids = 0;
            int allEyes = 0;
            for (Frame frame :
                    GameDraws.ofSpecies(this.context, one(Body.GALLIMIMUS), 1).getFirst()) {
                int eyes = GameDraws.passes(frame.drawn(), GameDraws::isGlow).size();
                allEyes += eyes;
                lids += frame.drawn().types().size() - 1 - eyes;
            }
            require(lids == RESTING, "The resting Gallimimus draw " + lids + " passes of eyelids");
            require(
                    allEyes == HerdCostCases.GALLIMIMUS - RESTING,
                    "Not only the eyes of the standing Gallimimus shine: " + allEyes);
        }

        private RenderGarbage record(HerdLoad load) {
            Path file =
                    this.context.computeOnClient(
                            client -> client.gameDirectory.toPath().resolve(RECORDING));
            try (Recording recording = RenderGarbage.newRecording()) {
                recording.start();
                PresentedFrames.each(this.context, RECORDED_FRAMES, load::draw);
                recording.stop();
                recording.dump(file);
            } catch (IOException exception) {
                throw new UncheckedIOException("Cannot write " + file, exception);
            }
            return RenderGarbage.of(file);
        }
    }

    /**
     * What the skin baker did since the client started.
     *
     * @param bakes the skins that it made
     * @param evictions the skins that gave their slot to another one
     * @param lookups the looks for a file
     */
    private record Baker(int bakes, int evictions, int lookups) {
        static Baker now() {
            SkinBaker baker = SkinBaker.get();
            return new Baker(baker.bakesMade(), baker.evictions(), baker.lookups());
        }
    }

    /**
     * Draws the herds some times more in each frame, into nothing. The recorder sees one of some
     * ten thousand objects, so the frames of the game alone would show no object of one animal.
     *
     * <p>Each round is a frame of its own for the renderer, with the steps of the game for each
     * animal: is it in view, extract it, draw it. With one number for all rounds the renderer would
     * take each round after the first for another view of the same frame, and look up no skin and
     * take no pose. The second drawing in a round is such another view: it holds the pose, as a far
     * animal does. Client thread only.
     */
    private static final class HerdLoad {
        private static final int ROUNDS = 30;
        private static final int VIEWS = 2;
        private static final int MOST_FILL_BYTES = 4096;

        private final Random random = new Random(1);
        private final SubmitNodeStorage nothing = new Nothing();
        private int drawings;

        /** Of a random size, so that the samples hit each object ({@link RenderGarbage}). */
        private byte[] fill = {};

        void draw(Minecraft client, long number) {
            var dispatcher = client.getEntityRenderDispatcher();
            Camera camera = client.gameRenderer.mainCamera();
            Frustum frustum = camera.getCullFrustum();
            Vec3 eye = camera.position();
            var view = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            float partialTick = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
            List<Dinosaur> animals = Run.dinosaurs(client);
            require(animals.size() == ANIMALS, "Only " + animals.size() + " animals are left");
            // One for all, as the game has one for all animals of a frame: a new one grows its
            // list.
            PoseStack poses = new PoseStack();
            for (int round = 0; round < ROUNDS; round++) {
                FrameCount.next();
                for (Dinosaur animal : animals) {
                    require(
                            dispatcher.shouldRender(animal, frustum, eye.x, eye.y, eye.z),
                            "An animal of the herd is out of view");
                    for (int again = 0; again < VIEWS; again++) {
                        this.fill = new byte[this.random.nextInt(MOST_FILL_BYTES)];
                        EntityRenderState state = dispatcher.extractEntity(animal, partialTick);
                        dispatcher.submit(state, view, 0, 0, 0, poses, this.nothing);
                        this.drawings++;
                    }
                }
            }
        }
    }

    /** Runs each submitted draw at once and keeps nothing of it. */
    private static final class Nothing extends SubmitNodeStorage {
        private final SubmitNodeCollection order =
                new SubmitNodeCollection() {
                    private final VertexReader vertices = new VertexReader() {};

                    @Override
                    public void submitShadow(
                            PoseStack pose,
                            float radius,
                            List<EntityRenderState.ShadowPiece> pieces) {}

                    @Override
                    public void submitCustomGeometry(
                            PoseStack pose,
                            RenderType type,
                            SubmitNodeCollector.CustomGeometryRenderer geometry) {
                        geometry.render(pose.last(), this.vertices);
                    }
                };

        @Override
        public SubmitNodeCollection order(int order) {
            return this.order;
        }
    }
}
