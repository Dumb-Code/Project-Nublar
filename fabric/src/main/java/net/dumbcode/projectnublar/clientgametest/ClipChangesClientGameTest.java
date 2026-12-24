package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.renderer.GeoBlockRenderer;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.GeoRenderLayer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.client.renderer.CarnivoreFeederRenderer;
import net.dumbcode.projectnublar.clientgametest.BonePose.Playing;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.WindowSize;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.animation.DinoAnimator;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * Lines G2, G3 and G4 of the 0.0.34 checklist: the changes from clip to clip of real animals, and
 * the door of the Carnivore Feeder, with what a click with meat does to it. G2 and G3 ask a person
 * whether a body part jumps, so they measure and show, and fail only when the change does not come.
 * The bones are those that the game itself drew.
 *
 * <p>In each strip the first frame is at the top left, and the frames run to the right, row by row.
 * The world stands still between the ticks, so the frames of G2 and G3 are one tick apart, and the
 * numbers have every tick in them. Each bone is compared with its own largest step inside the
 * clips.
 *
 * <ul>
 *   <li>{@code w34_g2_<species>_walk}, {@code _run} and {@code _stop}, for {@code brachiosaurus},
 *       {@code dilophosaurus} and {@code gallimimus}: one adult from the side, its head to the
 *       left. The camera goes with it. It starts to walk, starts to run, and stops: the change is
 *       in the second or third frame. A stop has two changes: the run becomes a walk in the third
 *       frame, and the animal stands 8 ticks later. The whole pose changes little by little from
 *       frame to frame; no leg, neck, head or tail is suddenly somewhere else.
 *   <li>{@code w34_g3_velociraptor} and {@code w34_g3_tyrannosaurus_rex}: the animal bites a pig
 *       for the second time; its second attack starts in the third frame. The head, the neck and
 *       the tail go into the attack with no snap. GeckoLib counts the 2 ticks of the blend into an
 *       attack as 3, so the blend breaks off at two thirds and the clip steps the rest. A whole
 *       tick mixes that step with the motion of the clip, so the log also gives the largest turn in
 *       a tenth of a tick.
 *   <li>{@code w34_g4_feeder}: a Carnivore Feeder from above. The two halves of its door slide
 *       apart evenly, then the meat comes up. The frames are 2 ticks apart, and only those in which
 *       a part moved are here. In the last one the door is wide open.
 * </ul>
 */
public final class ClipChangesClientGameTest implements FabricClientGameTest {
    private static final int FRAME_WIDTH = 640;
    private static final int FRAME_HEIGHT = 360;
    private static final int COLUMNS = 4;

    /** The frames of a strip before and after the first tick of the new clip. */
    private static final int FRAMES_BEFORE = 2;

    private static final int FRAMES_AFTER = 9;

    // G2.
    private static final Vec3 START = new Vec3(0.5, AnimalScene.GROUND_Y, 0.5);
    private static final Vec3 SIDE = new Vec3(0, 0.1, -1);
    private static final String IDLE = "misc.idle";
    private static final String WALK = "move.walk";
    private static final String RUN = "run";
    static final String MOVEMENT = "movement";
    private static final int STAND_TICKS = 40;

    /** More than one whole cycle of each walk and run at the speed of the animal. */
    private static final int GAIT_TICKS = 60;

    private static final int CHANGE_TIMEOUT_TICKS = 100;
    private static final double GOAL_BLOCKS = 20;

    /** The blend into a walk, a run or an idle, and the steps into and out of it. */
    private static final int BLEND_TICKS = DinoAnimator.MOVEMENT_TRANSITION_TICKS + 3;

    private static final int LATE_TICKS = 5;

    // G3.
    private static final int FIRST_ATTACK_TICKS = 400;
    private static final int NEXT_ATTACK_TICKS = 200;
    private static final int LEAST_ATTACK_TICKS = 15;
    private static final int REACTION_TICKS = DinoAnimator.REACTION_TRANSITION_TICKS + 3;
    private static final double PIG_HEALTH = 1000;
    private static final int PLACE_TICKS = 20;

    // G4.
    private static final BlockPos FEEDER = new BlockPos(8, -60, -7);
    private static final BlockPos FILLED_FEEDER = new BlockPos(20, -60, -7);
    private static final int FULL_FOOD = 20;
    private static final int COOL_DOWN_TIMEOUT_TICKS = 300;
    private static final Vec3 FEEDER_VIEW = new Vec3(0, 1.4, -1);
    private static final WindowSize FEEDER_WINDOW = new WindowSize(480, 480, 1);
    private static final int FEEDER_COLUMNS = 6;
    private static final int FEEDER_WATCH_TICKS = 110;
    private static final int FEEDER_FRAME_TICKS = 2;
    private static final String DOOR = "Right_door";
    private static final String OTHER_DOOR = "Left_door";
    private static final String MEAT = "Food_Panel";
    private static final int LEAST_DOOR_FRAMES = 6;

    /** The clip slides the two halves by 17 and 16 units. */
    private static final double OPEN_UNITS = 15.5;

    /** The clip slides a door 17 units in 25 ticks, 0.68 in each. */
    private static final double MOST_DOOR_STEP = 2;

    private static final double STILL_UNITS = 0.01;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        GapParts parts = new GapParts("The changes of the clips");
        parts.run("G2 and G3", () -> animals(context, parts));
        parts.run("G4", () -> feeders(context, parts));
        parts.finish();
    }

    private static void animals(ClientGameTestContext context, GapParts parts) {
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView()) {
                for (EntityType<? extends Dinosaur> type :
                        List.of(
                                EntityInit.BRACHIOSAURUS.get(),
                                EntityInit.DILOPHOSAURUS.get(),
                                EntityInit.GALLIMIMUS.get())) {
                    play(scene, parts, "G2 " + name(type), () -> gaits(scene, parts, type));
                }
                for (EntityType<? extends Dinosaur> type :
                        List.of(
                                EntityInit.VELOCIRAPTOR.get(),
                                EntityInit.TYRANNOSAURUS_REX.get())) {
                    play(scene, parts, "G3 " + name(type), () -> attacks(scene, type));
                }
            }
        }
    }

    /** Runs one part and takes its animals out of the world. */
    private static void play(AnimalScene scene, GapParts parts, String line, Runnable part) {
        parts.run(line, part);
        scene.world
                .getServer()
                .runOnServer(server -> {
                    List<Entity> left = new ArrayList<>();
                    server.overworld().getAllEntities().forEach(left::add);
                    left.removeIf(entity -> !(entity instanceof Dinosaur || entity instanceof Pig));
                    left.forEach(Entity::discard);
                });
        scene.context.waitTicks(LATE_TICKS);
    }

    static String name(EntityType<?> type) {
        return EntityType.getKey(type).getPath();
    }

    // G2: idle, walk, run, stop.

    private static void gaits(
            AnimalScene scene, GapParts parts, EntityType<? extends Dinosaur> type) {
        UUID id = scene.spawnWithNoWill(type, 1, START, AnimalScene.EAST);
        scene.keepMainIdle(id);
        scene.look(scene.onClient(id, AnimalScene::modelBox), SIDE);
        try (StoppedWorld stopped = new StoppedWorld(scene.context, scene.world);
                Walker walker = new Walker(scene, stopped, id)) {
            walker.watch(STAND_TICKS, Gait.STAND);
            // Each change is a part of its own: the stop also shows when no run came before it.
            for (Gait gait : List.of(Gait.WALK, Gait.RUN, Gait.STAND)) {
                String change = name(type) + "_" + gait.change;
                parts.run("G2 " + change, () -> walker.change("w34_g2_" + change, gait));
            }
        }
    }

    /** What the animal is asked to do, and the clip that shows it. */
    enum Gait {
        STAND("stop", IDLE),
        WALK("walk", ClipChangesClientGameTest.WALK),
        RUN("run", ClipChangesClientGameTest.RUN);

        private final String change;
        private final String clip;

        Gait(String change, String clip) {
            this.change = change;
            this.clip = clip;
        }

        /** Asks the server's animal for one tick of it. A stand is no request. */
        void ask(Dinosaur animal) {
            if (this != STAND) {
                animal.getMoveControl()
                        .setWantedPosition(
                                animal.getX() + GOAL_BLOCKS,
                                animal.getY(),
                                START.z,
                                this == RUN ? animal.runModifier() : 1);
            }
        }
    }

    /** Finds the tick in which the walk clip replaces the run clip, and how long it blends. */
    private static final class Slowing {
        private String before = "";
        private int first = Integer.MIN_VALUE / 2;
        private int blendParts;
        private boolean isBlending;

        void look(int tick, Playing now) {
            if (now.clip().equals(WALK) && this.before.equals(RUN)) {
                this.first = tick;
                this.blendParts = 0;
                this.isBlending = true;
            }
            this.isBlending &= now.isBlend();
            this.blendParts += this.isBlending ? 1 : 0;
            this.before = now.clip();
        }

        /** Returns the last tick with a step out of the blend. */
        int end() {
            return this.first + Math.ceilDiv(this.blendParts, StoppedWorld.PARTS_IN_TICK) + 1;
        }
    }

    /** One animal that walks east, with the camera beside it and a look at its bones each tick. */
    private static final class Walker implements AutoCloseable {
        private final AnimalScene scene;
        private final StoppedWorld stopped;
        private final UUID id;
        private final Vec3 toCamera;
        private final PoseLog bones;
        private final ClipSteps steps = new ClipSteps(BonePose.ALL);
        private final List<String> clipTimes = new ArrayList<>(List.of("no tick yet"));
        private int tick;

        /** The last change from the run to the walk. A stop from a run goes through it. */
        private final Slowing slowing = new Slowing();

        /** The first tick of the clip that plays now. */
        private int lastChange;

        Walker(AnimalScene scene, StoppedWorld stopped, UUID id) {
            this.scene = scene;
            this.stopped = stopped;
            this.id = id;
            this.toCamera =
                    scene.onClient(
                            id,
                            animal ->
                                    Minecraft.getInstance()
                                            .player
                                            .position()
                                            .subtract(animal.position()));
            this.bones =
                    scene.onClient(
                            id, animal -> DinosaurBones.start(Minecraft.getInstance(), animal));
        }

        /** Plays one tick; returns whether the clip of the gait plays on the client. */
        private boolean play(Gait gait) {
            // One request for each tick: the move control forgets it when it has used it.
            this.scene.runOnServer(this.id, gait::ask);
            for (BonePose part : this.stopped.stepInParts(this.id, this.bones)) {
                this.slowing.look(this.tick + 1, part.playing(MOVEMENT));
            }
            this.scene.onClient(
                    this.id,
                    animal -> {
                        follow(animal, this.toCamera);
                        return null;
                    });
            this.tick++;
            BonePose pose = drawnPose(this.scene, this.bones);
            this.steps.add(this.tick, pose);
            this.clipTimes.add(
                    "age %.2f: %s"
                            .formatted(
                                    pose.age(),
                                    this.scene.onClient(this.id, DinosaurBones::clipTimes)));
            return this.scene.onClient(this.id, AnimalScene::clips).contains(gait.clip);
        }

        void watch(int ticks, Gait gait) {
            for (int i = 0; i < ticks; i++) {
                play(gait);
            }
        }

        /**
         * Asks for another gait, saves the frames of the change, lets the new clip play on and logs
         * the steps of the change.
         */
        void change(String name, Gait gait) {
            List<Path> frames = new ArrayList<>();
            frames.add(picture(name, frames.size()));
            int asked = this.tick;
            while (!play(gait)) {
                require(
                        this.tick - asked < CHANGE_TIMEOUT_TICKS,
                        "The clip " + gait.clip + " does not play: " + describe());
                frames.add(picture(name, frames.size()));
            }
            int previous = this.lastChange;
            int first = this.tick;
            this.lastChange = first;
            int firstFrame = frames.size();
            frames.add(picture(name, frames.size()));
            for (int i = 0; i < FRAMES_AFTER; i++) {
                play(gait);
                frames.add(picture(name, frames.size()));
            }
            boolean isSlowing = this.slowing.first > asked && this.slowing.first < first;
            strip(
                    "G2",
                    name,
                    frames,
                    isSlowing ? this.slowing.first - asked : firstFrame,
                    firstFrame);
            GapParts.log(
                    "G2",
                    "%s: %s plays %d ticks after the request, from tick %d"
                            .formatted(name, gait.clip, first - asked, first));
            watch(GAIT_TICKS, gait);
            report(name, previous, first);
            if (isSlowing) {
                reportSlowing(name, previous, first);
            }
            require(
                    play(gait),
                    "The clip %s did not go on for %d ticks: %s"
                            .formatted(gait.clip, GAIT_TICKS, describe()));
        }

        private Path picture(String name, int number) {
            return frame(this.scene, "%s_%02d".formatted(name, number));
        }

        private String describe() {
            return this.scene.onClient(this.id, AnimalScene::describe);
        }

        /** Logs the steps at a change against those inside the clips before and after it. */
        private void report(String name, int previous, int first) {
            GapParts.log(
                    "G2",
                    "%s: the clock of the clips round tick %d: %s"
                            .formatted(
                                    name,
                                    first,
                                    String.join(
                                            "; then ",
                                            this.clipTimes.subList(first - 1, first + 2))));
            GapParts.log(
                    "G2",
                    name
                            + ": "
                            + this.steps.compare(
                                    tick -> tick >= first - 1 && tick <= first + BLEND_TICKS,
                                    tick -> isInsideClips(tick, previous, first)));
        }

        /** Logs the change from the run to the walk, which comes before the idle clip. */
        private void reportSlowing(String name, int previous, int first) {
            int from = this.slowing.first;
            GapParts.log(
                    "G2",
                    ("%s: before that, move.walk replaces run in tick %d; that blend takes about"
                                    + " %.1f ticks, not %d; %s")
                            .formatted(
                                    name,
                                    from,
                                    this.slowing.blendParts / (double) StoppedWorld.PARTS_IN_TICK,
                                    DinoAnimator.MOVEMENT_TRANSITION_TICKS,
                                    this.steps.compare(
                                            tick -> tick >= from - 1 && tick <= this.slowing.end(),
                                            tick -> isInsideClips(tick, previous, first))));
        }

        private boolean isInsideClips(int tick, int previous, int first) {
            boolean isSlowing = tick >= this.slowing.first - 1 && tick <= this.slowing.end();
            return !isSlowing
                    && (tick > previous + BLEND_TICKS && tick < first - LATE_TICKS
                            || tick > first + BLEND_TICKS);
        }

        @Override
        public void close() {
            this.scene.context.runOnClient(_ -> this.bones.stop());
        }
    }

    /**
     * Moves the spectator's eyes beside the animal, so that its body stays in its place. Client
     * thread only.
     */
    static void follow(Dinosaur animal, Vec3 toCamera) {
        var player = Minecraft.getInstance().player;
        player.setPos(animal.position().add(toCamera));
        player.setDeltaMovement(Vec3.ZERO);
        player.setOldPosAndRot();
    }

    /** Returns the bones that the game draws of the present tick of a stopped world. */
    static BonePose drawnPose(AnimalScene scene, PoseLog bones) {
        // A frame from before the tick, or one that a picture drew, may still be there.
        scene.context.runOnClient(_ -> bones.takeLast());
        scene.context.waitTick();
        return scene.context
                .computeOnClient(_ -> bones.takeLast())
                .orElseThrow(() -> new IllegalStateException("The game does not draw the animal"));
    }

    private static Path frame(AnimalScene scene, String name) {
        return scene.context.takeScreenshot(
                TestScreenshotOptions.of(name).withSize(FRAME_WIDTH, FRAME_HEIGHT));
    }

    /** Saves the frames from two before {@code shown} until the new clip has played on. */
    private static void strip(String line, String name, List<Path> frames, int shown, int first) {
        FrameStrip strip = new FrameStrip(COLUMNS);
        int from = Math.max(0, shown - FRAMES_BEFORE);
        int to = Math.min(frames.size(), first + FRAMES_AFTER + 1);
        frames.subList(from, to).forEach(frame -> strip.add(frame, 1));
        strip.save(name);
        GapParts.log(
                line,
                name + ": the new clip starts in frame " + (first - from + 1) + " of the strip");
    }

    // G3: two attacks in a row.

    private static void attacks(AnimalScene scene, EntityType<? extends Dinosaur> type) {
        String name = "w34_g3_" + name(type);
        UUID id = scene.spawn(type, 1, START, AnimalScene.EAST);
        // Inside the reach of the bite, three body widths, and clear of the body itself.
        double width = scene.onClient(id, animal -> (double) animal.getBbWidth());
        Vec3 place = START.add(width * 1.5 + 0.5, 0, 0);
        UUID pig =
                scene.world
                        .getServer()
                        .computeOnServer(server -> toughPig(server.overworld(), place));
        scene.context.waitFor(client -> client.level.getEntity(pig) instanceof Pig, PLACE_TICKS);
        AABB body = scene.onClient(id, AnimalScene::modelBox);
        scene.look(body.minmax(new AABB(place, place)).inflate(0.5, 0, 0), SIDE);
        PoseLog bones =
                scene.onClient(id, animal -> DinosaurBones.start(Minecraft.getInstance(), animal));
        try {
            scene.runOnServer(
                    id,
                    animal ->
                            BrainUtil.setTargetOfEntity(
                                    animal, (Pig) ((ServerLevel) animal.level()).getEntity(pig)));
            try (StoppedWorld stopped = new StoppedWorld(scene.context, scene.world)) {
                new Fight(scene, stopped, id, bones, name).watch();
            }
        } finally {
            scene.context.runOnClient(_ -> bones.stop());
        }
    }

    /** Adds a pig that stays where it is and lives through every bite. */
    static UUID toughPig(ServerLevel level, Vec3 place) {
        Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.EVENT);
        require(pig != null, "No pig");
        pig.snapTo(place.x, place.y, place.z, 0F, 0F);
        pig.setNoAi(true);
        pig.getAttribute(Attributes.MAX_HEALTH).setBaseValue(PIG_HEALTH);
        pig.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        pig.setHealth(pig.getMaxHealth());
        require(level.addFreshEntity(pig), "The pig was not added");
        return pig.getUUID();
    }

    private static boolean isHeadNeckOrTail(String bone) {
        return bone.startsWith("head") || bone.startsWith("neck") || bone.startsWith("tail");
    }

    /**
     * The largest turn of one bone into a tenth of a tick.
     *
     * @param tick the tick
     * @param part which tenth, from 1
     * @param step the bone and its turn
     */
    private record PartStep(int tick, int part, BonePose.Step step) {}

    /** Two attacks in a row of one animal, tick by tick. */
    private static final class Fight {
        private final AnimalScene scene;
        private final StoppedWorld stopped;
        private final UUID id;
        private final PoseLog bones;
        private final String name;
        private final ClipSteps steps = new ClipSteps(ClipChangesClientGameTest::isHeadNeckOrTail);
        private final List<Path> frames = new ArrayList<>();
        private final List<PartStep> parts = new ArrayList<>();
        private @Nullable BonePose lastPart;
        private int tick;

        Fight(AnimalScene scene, StoppedWorld stopped, UUID id, PoseLog bones, String name) {
            this.scene = scene;
            this.stopped = stopped;
            this.id = id;
            this.bones = bones;
            this.name = name;
        }

        void watch() {
            until(true, FIRST_ATTACK_TICKS, false);
            int first = this.tick;
            // The controller takes the new clip only in a frame after the flag.
            play();
            Set<String> firstClips = clips();
            until(false, NEXT_ATTACK_TICKS, false);
            int firstEnd = this.tick;
            require(
                    firstEnd - first >= LEAST_ATTACK_TICKS,
                    "The first attack lasted only " + (firstEnd - first) + " ticks");
            this.frames.add(picture());
            until(true, NEXT_ATTACK_TICKS, true);
            int second = this.tick;
            int firstFrame = this.frames.size() - 1;
            play();
            this.frames.add(picture());
            Set<String> secondClips = clips();
            require(
                    isAttack(secondClips),
                    "The second attack plays " + secondClips + ": no attack clip");
            for (int i = 1; i < FRAMES_AFTER; i++) {
                play();
                this.frames.add(picture());
            }
            until(false, NEXT_ATTACK_TICKS, false);
            int end = this.tick;
            strip("G3", this.name, this.frames, firstFrame, firstFrame);

            GapParts.log(
                    "G3",
                    ("%s: the first attack plays %s from tick %d to %d, the second one %s from"
                                    + " tick %d to %d")
                            .formatted(
                                    this.name,
                                    firstClips,
                                    first,
                                    firstEnd,
                                    secondClips,
                                    second,
                                    end));
            GapParts.log(
                    "G3",
                    this.name
                            + ", head, neck and tail: "
                            + this.steps.compare(
                                    tick -> tick >= second - 1 && tick <= second + REACTION_TICKS,
                                    tick ->
                                            tick > first + REACTION_TICKS && tick < firstEnd
                                                    || tick > second + REACTION_TICKS
                                                            && tick < end));
            reportParts(first, firstEnd, second);
        }

        private void reportParts(int first, int firstEnd, int second) {
            for (int start : List.of(first, second)) {
                GapParts.log(
                        "G3",
                        "%s: the attack at tick %d turns %s; inside the first attack's clip %s"
                                .formatted(
                                        this.name,
                                        start,
                                        largestPart(start, start + REACTION_TICKS),
                                        largestPart(first + REACTION_TICKS + 1, firstEnd - 1)));
            }
        }

        private static boolean isAttack(Set<String> clips) {
            return clips.stream()
                    .anyMatch(clip -> clip.toLowerCase(Locale.ROOT).startsWith("attack"));
        }

        private String largestPart(int from, int to) {
            PartStep largest =
                    this.parts.stream()
                            .filter(part -> part.tick() >= from && part.tick() <= to)
                            .max(Comparator.comparingDouble(part -> part.step().amount()))
                            .orElseThrow();
            return "at most %.2f degrees in a tenth of a tick (%s, part %d of tick %d)"
                    .formatted(
                            largest.step().amount(),
                            largest.step().bone(),
                            largest.part(),
                            largest.tick());
        }

        /** Plays ticks until the client's animal attacks, or no longer does. */
        private void until(boolean attacks, int timeoutTicks, boolean isShown) {
            for (int i = 0; i < timeoutTicks; i++) {
                play();
                if (isShown) {
                    this.frames.add(picture());
                }
                if (this.scene.onClient(this.id, Dinosaur::isAttacking) == attacks) {
                    return;
                }
            }
            throw new IllegalStateException(
                    "The animal "
                            + (attacks ? "starts" : "ends")
                            + " no attack in "
                            + timeoutTicks
                            + " ticks: "
                            + this.scene.onClient(this.id, AnimalScene::describe));
        }

        private void play() {
            List<BonePose> poses = this.stopped.stepInParts(this.id, this.bones);
            this.tick++;
            for (int part = 0; part < poses.size(); part++) {
                BonePose pose = poses.get(part);
                if (this.lastPart != null) {
                    this.parts.add(
                            new PartStep(
                                    this.tick,
                                    part + 1,
                                    pose.largestTurn(
                                            this.lastPart,
                                            ClipChangesClientGameTest::isHeadNeckOrTail)));
                }
                this.lastPart = pose;
            }
            this.steps.add(this.tick, drawnPose(this.scene, this.bones));
        }

        private Set<String> clips() {
            return this.scene.onClient(this.id, AnimalScene::clips);
        }

        private Path picture() {
            return frame(this.scene, "%s_%03d".formatted(this.name, this.frames.size()));
        }
    }

    // G4: the door of the feeder.

    private static void feeders(ClientGameTestContext context, GapParts parts) {
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            EggScene scene = new EggScene(context, world);
            try (Restore _ = scene.processor.window(FEEDER_WINDOW);
                    Restore _ = scene.narrowView()) {
                parts.run("G4 meat click", () -> meatClick(scene));
                parts.run("G4 door", () -> emptyClick(scene));
            }
        }
    }

    private static Vec3 beside(BlockPos feeder) {
        return new Vec3(feeder.getX() + 0.5, feeder.getY(), feeder.getZ() - 2.2);
    }

    /**
     * A player who is not hungry clicks a feeder with one piece of raw beef. The game then sends
     * the click of the empty other hand too, and that click can open the door. Logs what happened,
     * and when the next click with an empty hand works.
     */
    private static void meatClick(EggScene scene) {
        scene.processor.scene.place(FEEDER, BlockInit.CARNIVORE_FEEDER_ONE.get());
        scene.input.gameMode(GameType.SURVIVAL);
        scene.world
                .getServer()
                .runOnServer(_ -> scene.input.player().getFoodData().setFoodLevel(FULL_FOOD));
        scene.input.give(Map.of(0, new ItemStack(Items.BEEF)));
        scene.input.select(0);
        scene.input.useOn(beside(FEEDER), FEEDER, Direction.UP);
        boolean isOpen =
                scene.onServer(level -> {
                    DinosaurFeederBlockEntity feeder = feeder(level, FEEDER);
                    require(feeder.getItem(0).is(Items.BEEF), "The click put no beef in");
                    require(
                            scene.input.player().getMainHandItem().isEmpty(),
                            "The player still holds the beef");
                    return feeder.shouldDispenseFood;
                });
        GapParts.log(
                "G4",
                isOpen
                        ? "FINDING the meat click also opened the door"
                        : "the meat click filled the feeder and left the door shut");

        int ticks = 0;
        while (scene.onServer(level -> feeder(level, FEEDER).coolDown)) {
            require(ticks < COOL_DOWN_TIMEOUT_TICKS, "The feeder never takes a click again");
            scene.context.waitTick();
            ticks++;
        }
        scene.input.useOn(beside(FEEDER), FEEDER, Direction.UP);
        boolean isOpenAfter = scene.onServer(level -> feeder(level, FEEDER).shouldDispenseFood);
        GapParts.log(
                "G4",
                "about %d ticks after the meat click the feeder takes a click with an empty hand,"
                                .formatted(ticks)
                        + " which "
                        + (isOpenAfter ? "opens" : "shuts")
                        + " the door");
        require(isOpenAfter != isOpen, "The click with an empty hand left the door as it was");
    }

    /** One click with an empty hand opens a feeder that has meat in it; shows the door's move. */
    private static void emptyClick(EggScene scene) {
        scene.processor.scene.place(FILLED_FEEDER, BlockInit.CARNIVORE_FEEDER_ONE.get());
        scene.world
                .getServer()
                .runOnServer(server ->
                        require(
                                feeder(server.overworld(), FILLED_FEEDER)
                                        .fill(new ItemStack(Items.BEEF, 4)),
                                "The feeder took no beef"));
        scene.input.gameMode(GameType.SURVIVAL);
        scene.input.give(Map.of());
        PoseLog bones = scene.context.computeOnClient(FeederBones::start);
        try {
            scene.input.useOn(beside(FILLED_FEEDER), FILLED_FEEDER, Direction.UP);
            // The door starts to move 15 ticks after the click.
            try (StoppedWorld stopped = new StoppedWorld(scene.context, scene.world)) {
                scene.context.waitFor(
                        client -> feeder(client.level, FILLED_FEEDER).shouldDispenseFood);
                watchDoor(scene, stopped, bones);
            }
        } finally {
            scene.context.runOnClient(_ -> bones.stop());
        }
    }

    private static DinosaurFeederBlockEntity feeder(BlockGetter level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof DinosaurFeederBlockEntity feeder) {
            return feeder;
        }
        throw new IllegalStateException("No feeder at " + pos);
    }

    private static void watchDoor(EggScene scene, StoppedWorld stopped, PoseLog bones) {
        scene.input.gameMode(GameType.SPECTATOR);
        // The open door lies beside the frame of the feeder, a block farther out on each side.
        scene.look(new AABB(FILLED_FEEDER).inflate(1.6, 0, 1), FEEDER_VIEW);
        FrameStrip strip = new FrameStrip(FEEDER_COLUMNS);
        List<BonePose> poses = new ArrayList<>();
        BonePose shown = null;
        for (int tick = 0; tick < FEEDER_WATCH_TICKS; tick++) {
            stopped.step(1, FILLED_FEEDER);
            scene.context.runOnClient(_ -> bones.takeLast());
            scene.context.waitTick();
            BonePose pose =
                    scene.context
                            .computeOnClient(_ -> bones.takeLast())
                            .orElseThrow(
                                    () -> new IllegalStateException("The game draws no feeder"));
            poses.add(pose);
            boolean isMoved =
                    shown == null || pose.largestMove(shown, BonePose.ALL).amount() > STILL_UNITS;
            if (tick % FEEDER_FRAME_TICKS == 0 && isMoved) {
                Path picture = scene.picture("w34_g4_feeder_%03d".formatted(tick));
                strip.add(picture, 1);
                GapParts.log(
                        "G4",
                        "%s: age %.1f, door %.2f and %.2f units open, meat %.2f"
                                .formatted(
                                        picture.getFileName(),
                                        pose.age(),
                                        shift(pose, DOOR),
                                        shift(pose, OTHER_DOOR),
                                        shift(pose, MEAT)));
                shown = pose;
            }
        }
        strip.save("w34_g4_feeder");
        checkDoor(DOOR, poses);
        checkDoor(OTHER_DOOR, poses);
    }

    private static double shift(BonePose pose, String bone) {
        BonePose.Bone found = pose.bones().get(bone);
        require(found != null, "The feeder draws no bone " + bone + ": " + pose.bones().keySet());
        return found.shift().length();
    }

    /** Requires a door that opens in many small steps, never goes back, and stays open. */
    private static void checkDoor(String name, List<BonePose> poses) {
        int growing = 0;
        double largest = 0;
        for (int i = 1; i < poses.size(); i++) {
            double step = shift(poses.get(i), name) - shift(poses.get(i - 1), name);
            require(step > -STILL_UNITS, name + " goes back by " + -step + " units");
            largest = Math.max(largest, step);
            growing += step > STILL_UNITS ? 1 : 0;
        }
        double first = shift(poses.getFirst(), name);
        double last = shift(poses.getLast(), name);
        GapParts.log(
                "G4",
                "%s: %.2f units open at the end, after %d steps, the largest of %.2f units"
                        .formatted(name, last, growing, largest));
        require(first < STILL_UNITS, name + " is open before the clip opens it");
        require(
                growing >= LEAST_DOOR_FRAMES && largest <= MOST_DOOR_STEP,
                name + " opens in " + growing + " steps, the largest of " + largest + " units");
        require(last >= OPEN_UNITS, name + " ends " + last + " units open");
    }

    /** Keeps the bones of each frame that the game draws of the filled feeder. Client thread. */
    private static final class FeederBones
            extends GeoRenderLayer<DinosaurFeederBlockEntity, Void, BlockEntityRenderState> {
        private final PoseLog poses = new PoseLog();

        private FeederBones(
                GeoBlockRenderer<DinosaurFeederBlockEntity, BlockEntityRenderState> renderer) {
            super(renderer);
        }

        static PoseLog start(Minecraft client) {
            var found =
                    client.getBlockEntityRenderDispatcher()
                            .getRenderer(feeder(client.level, FILLED_FEEDER));
            if (!(found instanceof CarnivoreFeederRenderer renderer)) {
                throw new IllegalStateException("The feeder's renderer is " + found);
            }
            FeederBones bones = new FeederBones(renderer);
            renderer.withRenderLayer(bones);
            bones.poses.start();
            return bones.poses;
        }

        @Override
        public void submitRenderTask(
                RenderPassInfo<BlockEntityRenderState> info, SubmitNodeCollector renderTasks) {
            if (this.poses.isOn() && info.renderState().blockPos.equals(FILLED_FEEDER)) {
                this.poses.add(BonePose.read(info));
            }
        }
    }
}
