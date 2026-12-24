package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.Gender;
import net.dumbcode.projectnublar.clientgametest.DrawnFrames.Frame;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.clientgametest.StillAnimalScene.Body;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * What a dinosaur far away draws: a new pose in some of the frames only, no breathing sway, and its
 * present pose in the first frame after the player looked away. And the size of the shadow near by.
 * The test counts frames and measures the drawn corners; it reads no frame time.
 *
 * <ul>
 *   <li>{@code f24_distance_walk}: a Triceratops 52 blocks away in a narrow view, seen from the
 *       side in the middle of a step: its legs stand apart and its body is whole. {@code _enlarged}
 *       is the middle of the same picture.
 *   <li>{@code f24_distance_back}: a Tyrannosaurus 90 blocks away in a narrow view. It lies on the
 *       ground with its legs under it; it does not stand and is not half way down. {@code
 *       _enlarged} is the middle of the same picture.
 *   <li>{@code f24_distance_shadows}: a grown Triceratops, one of half its growth and a hatchling,
 *       from the left to the right, at noon. Each has one round shadow under its body, and a
 *       smaller animal has a smaller one.
 * </ul>
 */
public final class DistanceClientGameTest implements FabricClientGameTest {
    private static final WindowSize WINDOW = new WindowSize(1280, 720, 2);

    /** Where the far animals stand. The camera is north of it. */
    private static final Vec3 PLACE = new Vec3(8.5, EggScene.FLOOR_Y, 40.5);

    private static final double EYE_ABOVE_GROUND = 1.62;

    // A Triceratops has a step of 30 blocks: its box is 3 blocks, and 2 blocks have 20.
    private static final double WALK_BLOCKS = 52;
    private static final double FAR_WALK_BLOCKS = 75;

    /** 1.4 blocks in a second, as the species file says. */
    private static final double WALK_BLOCKS_PER_TICK = 0.07;

    /** The walk starts so far east of the place, and passes it. */
    private static final double WALK_START_BLOCKS = 9;

    private static final String WALK = "move.walk";

    /** The legs go farther than this from one frame to the next, and a held pose never does. */
    private static final double LEG_BLOCKS = 5e-4;

    // A Tyrannosaurus has a step of 40 blocks: its box is 4 blocks.
    private static final double SPYGLASS_BLOCKS = 100;
    private static final float SPYGLASS_FOV = 7;
    private static final int WIDE_FOV = 90;
    private static final int NORMAL_FOV = 70;
    private static final int NARROW_FOV = 30;

    /** An animal that stands still draws a held pose at the very same corners. */
    private static final double SAME_POSE = 1e-6;

    private static final double MOST_FRAMES = 0.8;

    private static final double SWAY_BLOCKS = 28;
    private static final double NO_SWAY_BLOCKS = 36;

    /** The sway turns this bone against the one before it, and the idle clip does not. */
    private static final String SWAYING = "tail2";

    private static final String BEFORE_SWAYING = "tail1";
    private static final double SWAYS = 5e-3;
    private static final double RIGID = 5e-4;

    private static final double AWAY_BLOCKS = 90;

    /** The clip that lies down takes 4 seconds. */
    private static final int AWAY_TICKS = 160;

    private static final double LYING_SHARE = 0.75;

    /** The most that a lying animal moves in its rest, in the mean of its corners. */
    private static final double RESTING_BLOCKS = 0.1;

    private static final double SHADOW_TOLERANCE = 0.05;
    private static final double SHADOW_VIEW_BLOCKS = 16;

    private static final int WATCHED_FRAMES = 60;
    private static final int SWAY_FRAMES = 120;
    private static final int SETTLE_FRAMES = 30;
    private static final int LIMIT_FRAMES = 1200;
    private static final int CLIENT_TIMEOUT_TICKS = 200;
    private static final int CHUNK_TIMEOUT_TICKS = 2400;
    private static final int QUIET_TICKS = 40;
    private static final int ENLARGED = 4;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (LogLines log = LogLines.start();
                TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            StillAnimalScene scene = new StillAnimalScene(context, world);
            Run run = new Run(scene);
            try (Restore _ = scene.eggs.processor.window(WINDOW);
                    Restore _ = scene.noHud();
                    Restore _ = run.fieldOfView()) {
                // The wait for the chunks of this step needs the short distances.
                run.aShadowHasTheSizeOfItsAnimal(true);
                run.aShadowHasTheSizeOfItsAnimal(false);
                try (Restore _ = FramePerformance.graphics(context, null)) {
                    run.aFarAnimalWalksInFewerFrames(WALK_BLOCKS, 1);
                    run.aFarAnimalWalksInFewerFrames(FAR_WALK_BLOCKS, 2);
                    run.aNearAnimalSways();
                    run.anAnimalThatLayDownUnseenLies();
                    run.aSpyglassBringsTheAnimalNear();
                }
            }
            scene.check(
                    log.with("Error while rendering GeckoLib model").isEmpty(),
                    "GeckoLib could not draw a model; the log says why");
            scene.report();
        }
    }

    /** The steps with their scene. GameTest thread only. */
    private static final class Run {
        private final StillAnimalScene scene;
        private final ClientGameTestContext context;

        private Run(StillAnimalScene scene) {
            this.scene = scene;
            this.context = scene.eggs.context;
        }

        /** Restores the view angle at the end. */
        Restore fieldOfView() {
            int before = this.context.computeOnClient(client -> client.options.fov().get());
            setFieldOfView(NORMAL_FOV);
            return () -> setFieldOfView(before);
        }

        private void setFieldOfView(int degrees) {
            this.context.runOnClient(client -> client.options.fov().set(degrees));
            this.context.waitTicks(2);
        }

        // The place.

        /** Puts the eyes so far north of the place, on the height of a player. */
        private void standAway(double blocks) {
            Vec3 eye = PLACE.add(0, EYE_ABOVE_GROUND, -blocks);
            double eyeHeight =
                    this.context.computeOnClient(client -> (double) client.player.getEyeHeight());
            this.scene.eggs.input.stand(
                    eye.subtract(0, eyeHeight, 0), PLACE.add(0, EYE_ABOVE_GROUND, 0));
            BlockPos place = BlockPos.containing(PLACE);
            this.scene
                    .eggs
                    .world
                    .getServer()
                    .waitFor(server -> server.overworld().isLoaded(place), CHUNK_TIMEOUT_TICKS);
            // The server sends a round area, for which Fabric's wait for the download never ends.
            int[] chunks = {0, 0};
            this.context.waitFor(
                    client -> {
                        int now = client.level.getChunkSource().getLoadedChunksCount();
                        chunks[1] = now == chunks[0] ? chunks[1] + 1 : 0;
                        chunks[0] = now;
                        return chunks[1] >= QUIET_TICKS;
                    },
                    CHUNK_TIMEOUT_TICKS);
            this.scene.eggs.world.getConnection().waitForChunksRender(false, CHUNK_TIMEOUT_TICKS);
        }

        /** Adds an adult side-on, and waits until some frames drew it. */
        private UUID add(Body body, Vec3 feet) {
            DinoData genome = HerdCostCases.genome(body, Gender.FEMALE, Map.of());
            UUID id =
                    this.scene.eggs.onServer(
                            level -> HerdCostCases.addStill(level, body, genome, feet));
            this.context.waitFor(
                    client -> client.level.getEntity(id) instanceof Dinosaur, CLIENT_TIMEOUT_TICKS);
            GameDraws.until(this.context, id, LIMIT_FRAMES, "the new animal in view", _ -> true);
            PresentedFrames.pass(this.context, SETTLE_FRAMES);
            return id;
        }

        // The poses.

        /**
         * An animal that walks past, so far away that it takes a new pose in one frame and holds it
         * for {@code skip} more.
         */
        void aFarAnimalWalksInFewerFrames(double blocks, int skip) {
            standAway(blocks);
            UUID id = add(Body.TRICERATOPS, PLACE.add(WALK_START_BLOCKS, 0, 0));
            try (Restore _ = Walk.start(this.context, id)) {
                PresentedFrames.until(
                        this.context,
                        LIMIT_FRAMES,
                        "the walk clip of the Triceratops",
                        (client, _) -> {
                            PlayedClip clip = clipOf(client, id, WALK);
                            return clip != null && clip.seconds() > 1;
                        });
                List<Seen> seen = watch(id, WATCHED_FRAMES + 1, WALK);
                String who = "A Triceratops " + blocks + " blocks away";
                checkFrames(id, seen, skip, LEG_BLOCKS, 1, who);
                for (int i = 1; i < seen.size(); i++) {
                    PlayedClip before = seen.get(i - 1).clip();
                    PlayedClip now = seen.get(i).clip();
                    this.scene.check(
                            before != null && now != null && before.seconds() != now.seconds(),
                            who + " has its walk clip at " + before + " and then at " + now);
                }
                if (skip == 1) {
                    PresentedFrames.until(
                            this.context,
                            LIMIT_FRAMES,
                            "the Triceratops in the middle of the picture",
                            (client, _) -> EggScene.dinosaur(client.level, id).getX() <= PLACE.x);
                    setFieldOfView(NARROW_FOV);
                    photograph("f24_distance_walk");
                    setFieldOfView(NORMAL_FOV);
                }
            }
            this.scene.discard(id);
        }

        /**
         * What one frame drew of the animal.
         *
         * @param number the number of the frame
         * @param drawn the drawing
         * @param clip a clip that it plays, or null
         */
        private record Seen(long number, DrawnAnimal drawn, @Nullable PlayedClip clip) {}

        private List<Seen> watch(UUID id, int frames, String clip) {
            int entity = GameDraws.entityId(this.context, id);
            DrawnFrames layer = GameDraws.start(this.context, id);
            List<Seen> seen = new ArrayList<>();
            try {
                PresentedFrames.each(
                        this.context,
                        frames,
                        (client, number) -> {
                            List<Frame> drawn =
                                    GameDraws.inFrame(layer, number).stream()
                                            .filter(frame -> frame.entityId() == entity)
                                            .toList();
                            require(
                                    drawn.size() == 1,
                                    "A frame drew it " + drawn.size() + " times");
                            seen.add(
                                    new Seen(
                                            number,
                                            drawn.getFirst().drawn(),
                                            clipOf(client, id, clip)));
                        });
            } finally {
                this.context.runOnClient(_ -> layer.stop());
            }
            return seen;
        }

        private static @Nullable PlayedClip clipOf(Minecraft client, UUID id, String name) {
            Dinosaur animal = EggScene.dinosaur(client.level, id);
            return PlayedClip.of(
                    animal.getAnimatableInstanceCache().getManagerForId(animal.getId()), name);
        }

        /**
         * Checks in which frames the animal moved: only in those whose number, with the id of the
         * animal, is a multiple of the skip and one.
         *
         * @param blocks a corner that goes farther than this has moved
         * @param least the least share of those frames in which it must move
         */
        private void checkFrames(
                UUID id, List<Seen> seen, int skip, double blocks, double least, String who) {
            int entity = GameDraws.entityId(this.context, id);
            int due = 0;
            int moved = 0;
            int wrong = 0;
            for (int i = 1; i < seen.size(); i++) {
                Seen now = seen.get(i);
                require(
                        now.number() == seen.get(i - 1).number() + 1,
                        "The test missed a frame before " + now.number());
                boolean isDue = (now.number() + entity) % (skip + 1) == 0;
                boolean hasMoved = now.drawn().farthest(seen.get(i - 1).drawn()) > blocks;
                due += isDue ? 1 : 0;
                moved += isDue && hasMoved ? 1 : 0;
                wrong += !isDue && hasMoved ? 1 : 0;
            }
            Constants.LOG.info(
                    "Playtest: {}: a new pose in {} of {} due frames, and in {} others",
                    who,
                    moved,
                    due,
                    wrong);
            require(due > 0, "No frame was due");
            this.scene.check(wrong == 0, who + " took a new pose in " + wrong + " wrong frames");
            this.scene.check(
                    moved >= least * due, who + " took a new pose in " + moved + " of " + due);
        }

        /** A Tyrannosaurus breathes with its tail near the camera, and not far away. */
        void aNearAnimalSways() {
            double near = sway(SWAY_BLOCKS);
            double far = sway(NO_SWAY_BLOCKS);
            Constants.LOG.info("Playtest: the tail bends by {} near and {} far", near, far);
            this.scene.check(near > SWAYS, "At 28 blocks the tail bends only by " + near);
            this.scene.check(far < RIGID, "At 36 blocks the tail still bends by " + far);
        }

        /** Returns how much the distance between corners of two tail bones changes. */
        private double sway(double blocks) {
            standAway(blocks);
            // A new animal: one that comes nearer or goes away has a margin at the line.
            UUID id = add(Body.TYRANNOSAURUS, PLACE);
            List<DrawnAnimal> drawn = GameDraws.ofAnimal(this.context, id, SWAY_FRAMES);
            double bend =
                    this.scene.onClient(
                            id,
                            (_, animal) ->
                                    ModelBones.of(animal).bend(drawn, SWAYING, BEFORE_SWAYING));
            this.scene.discard(id);
            return bend;
        }

        /** The first frame that shows the animal again has it on the ground, with no blend. */
        void anAnimalThatLayDownUnseenLies() {
            standAway(AWAY_BLOCKS);
            UUID id = add(Body.TYRANNOSAURUS, PLACE);
            int entity = GameDraws.entityId(this.context, id);
            DrawnAnimal standing = GameDraws.ofAnimal(this.context, id, 1).getFirst();
            DrawnFrames layer = GameDraws.start(this.context, id);
            DrawnAnimal[] back = {null};
            try {
                this.context.runOnClient(Run::turnRound);
                PresentedFrames.pass(this.context, 2);
                this.context.runOnClient(_ -> layer.take());
                this.scene.change(
                        id, animal -> animal.getEntityData().set(Dinosaur.IS_RESTING_STATE, true));
                this.context.waitTicks(AWAY_TICKS);
                int unseen = this.context.computeOnClient(_ -> layer.take().size());
                require(unseen == 0, "The animal was drawn " + unseen + " times while away");
                boolean isResting = this.scene.onClient(id, (_, animal) -> animal.isResting());
                require(isResting, "The client does not know that the animal rests");

                this.context.runOnClient(Run::turnRound);
                PresentedFrames.until(
                        this.context,
                        LIMIT_FRAMES,
                        "the animal back in view",
                        (_, number) -> {
                            for (Frame frame : GameDraws.inFrame(layer, number)) {
                                if (frame.entityId() == entity) {
                                    back[0] = frame.drawn();
                                    return true;
                                }
                            }
                            return false;
                        });
            } finally {
                this.context.runOnClient(_ -> layer.stop());
            }

            PresentedFrames.pass(this.context, WATCHED_FRAMES);
            DrawnAnimal later = GameDraws.ofAnimal(this.context, id, 1).getFirst();
            double top = back[0].top() / standing.top();
            double way = back[0].mean(later);
            Constants.LOG.info(
                    "Playtest: back in view at {} of its height, {} blocks from its rest",
                    top,
                    way);
            require(later.top() < LYING_SHARE * standing.top(), "The animal never lay down");
            this.scene.check(top < LYING_SHARE, "Back in view it is " + top + " of its height");
            this.scene.check(way < RESTING_BLOCKS, "Back in view it is " + way + " blocks off");

            setFieldOfView(NARROW_FOV);
            photograph("f24_distance_back");
            setFieldOfView(NORMAL_FOV);
            this.scene.discard(id);
        }

        private static void turnRound(Minecraft client) {
            float yaw = client.player.getYRot() + 180;
            client.player.setYRot(yaw);
            client.player.yRotO = yaw;
        }

        /** Through a spyglass an animal at 100 blocks moves as one at 10 blocks does. */
        void aSpyglassBringsTheAnimalNear() {
            this.scene.eggs.input.gameMode(GameType.CREATIVE);
            this.scene.eggs.input.give(Map.of(0, new ItemStack(Items.SPYGLASS)));
            this.context.waitFor(client -> client.player.getMainHandItem().is(Items.SPYGLASS));
            standAway(SPYGLASS_BLOCKS);
            UUID id = add(Body.TYRANNOSAURUS, PLACE);

            setFieldOfView(WIDE_FOV);
            PresentedFrames.pass(this.context, SETTLE_FRAMES);
            List<Seen> wide = watch(id, SWAY_FRAMES + 1, PlayedClip.IDLE);
            checkFrames(id, wide, 2, SAME_POSE, MOST_FRAMES, "At a view of 90 degrees it");

            setFieldOfView(NORMAL_FOV);
            this.context.getInput().holdMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            try {
                this.context.waitFor(
                        client ->
                                Math.abs(client.gameRenderer.mainCamera().getFov() - SPYGLASS_FOV)
                                        < 0.1,
                        CLIENT_TIMEOUT_TICKS);
                PresentedFrames.pass(this.context, SETTLE_FRAMES);
                List<Seen> near = watch(id, SWAY_FRAMES + 1, PlayedClip.IDLE);
                checkFrames(id, near, 0, SAME_POSE, MOST_FRAMES, "Through a spyglass it");
            } finally {
                this.context.getInput().releaseMouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            }
            this.scene.discard(id);
            this.scene.eggs.input.gameMode(GameType.SPECTATOR);
        }

        // The shadows.

        /** An adult, a half grown animal and a hatchling, near the camera. */
        void aShadowHasTheSizeOfItsAnimal(boolean isScaleModeOn) {
            Body body = Body.TRICERATOPS;
            String mode = "With the scale mode " + (isScaleModeOn ? "on" : "off");
            Vec3 spot = StillAnimalScene.SPOT;
            // The west is at the right of the picture.
            Map<Double, Vec3> places = new LinkedHashMap<>();
            places.put(1.0, spot.add(3, 0, 0));
            places.put(0.5, spot.add(-3.5, 0, 0));
            places.put(0.0, spot.add(-7, 0, 0));
            this.scene.look(
                    new AABB(spot.add(-7.5, 0, -1), spot.add(7, 0, 1))
                            .expandTowards(0, body.boxHeight, 0));
            Map<Double, UUID> animals = new LinkedHashMap<>();
            boolean before = this.scene.setScaleMode(isScaleModeOn);
            try {
                places.forEach((growth, place) ->
                        animals.put(growth, this.scene.spawn(body, growth, place)));
            } finally {
                this.scene.setScaleMode(before);
            }
            PresentedFrames.pass(this.context, SETTLE_FRAMES);

            double last = Double.POSITIVE_INFINITY;
            for (Map.Entry<Double, UUID> one : animals.entrySet()) {
                String who = mode + " the shadow at growth " + one.getKey();
                Shadow shadow = this.scene.onClient(one.getValue(), Run::shadowOf);
                Constants.LOG.info("Playtest: {}: {}", who, shadow);
                require(
                        shadow.blocksAway() < SHADOW_VIEW_BLOCKS,
                        "The camera is " + shadow.blocksAway() + " blocks away");
                double expected = body.shadowRadius * shadow.size();
                this.scene.check(
                        Math.abs(shadow.radius() / expected - 1) <= SHADOW_TOLERANCE,
                        who + " has a radius of " + shadow.radius() + ", not " + expected);
                require(shadow.size() < last, "A younger animal is not smaller: " + shadow);
                last = shadow.size();
            }
            if (isScaleModeOn) {
                this.scene.picture("f24_distance_shadows");
            }
            this.scene.eggs.clear();
        }

        /**
         * The shadow of one animal.
         *
         * @param radius the radius that the game draws, in blocks
         * @param size how large the model is drawn against one that is grown up
         * @param blocksAway how far away the camera is
         */
        private record Shadow(double radius, double size, double blocksAway) {}

        private static Shadow shadowOf(Minecraft client, Dinosaur animal) {
            DrawnAnimal drawn = DrawnAnimal.of(client, animal);
            List<Float> radii = drawn.shadowRadii();
            require(radii.size() == 1, "The animal has " + radii.size() + " shadows");
            Body body = Body.TRICERATOPS;
            DinoData genome = animal.getDinoData();
            DrawnAnimal adult =
                    DrawnAnimal.of(client, StillAnimalScene.display(client, body, genome), 0);
            Vec3 eye = client.gameRenderer.mainCamera().position();
            return new Shadow(
                    radii.getFirst(), drawn.sizeAgainst(adult), eye.distanceTo(animal.position()));
        }

        // The pictures.

        /** Saves what the camera sees, and the middle of it as large pixels. */
        private void photograph(String name) {
            PresentedFrames.pass(this.context, 2);
            Path picture = this.scene.picture(name);
            BufferedImage whole = Pictures.read(picture);
            int width = whole.getWidth() / ENLARGED;
            int height = whole.getHeight() / ENLARGED;
            int left = (whole.getWidth() - width) / 2;
            int top = (whole.getHeight() - height) / 2;
            BufferedImage large =
                    new BufferedImage(
                            width * ENLARGED, height * ENLARGED, BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < large.getHeight(); y++) {
                for (int x = 0; x < large.getWidth(); x++) {
                    large.setRGB(x, y, whole.getRGB(left + x / ENLARGED, top + y / ENLARGED));
                }
            }
            TileSheet.save(picture, name + "_enlarged", large);
        }
    }

    /**
     * Moves an animal with no will west on the server, a step in each tick, at the speed of a walk.
     * The client works out the walk from the way that the animal goes.
     */
    private static final class Walk {
        /** The event has no way to leave it, so it is entered once. Client thread. */
        private static boolean isRegistered;

        private static volatile @Nullable UUID walker;

        private Walk() {
            throw new AssertionError("No instances");
        }

        static Restore start(ClientGameTestContext context, UUID id) {
            context.runOnClient(_ -> {
                if (!isRegistered) {
                    isRegistered = true;
                    ServerTickEvents.END_SERVER_TICK.register(Walk::step);
                }
            });
            walker = id;
            return () -> walker = null;
        }

        private static void step(MinecraftServer server) {
            UUID id = walker;
            Entity animal = id == null ? null : server.overworld().getEntity(id);
            if (animal != null) {
                animal.setPos(animal.getX() - WALK_BLOCKS_PER_TICK, animal.getY(), animal.getZ());
            }
        }
    }
}
