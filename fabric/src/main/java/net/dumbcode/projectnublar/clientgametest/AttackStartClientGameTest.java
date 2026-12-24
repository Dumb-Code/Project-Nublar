package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.StringJoiner;
import java.util.UUID;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.clientgametest.BonePose.Playing;
import net.dumbcode.projectnublar.clientgametest.BonePose.Step;
import net.dumbcode.projectnublar.clientgametest.ClipChangesClientGameTest.Gait;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * Line G3 of the 0.0.34 checklist, out of a run: a Velociraptor and a Tyrannosaurus run at a pig
 * and bite it by their own will. The scene measures whether the attack clip starts twice and
 * whether a bone jumps there. A jump is a finding in the log and no failure; the scene fails only
 * when no attack comes or nothing was drawn.
 *
 * <p>The attack flag can reach the client between two of its ticks. The next frame then plays an
 * attack, and the next tick picks one again and starts it anew ({@code DinoAnimator}). A flag that
 * comes just before a tick, in the same frame, gives one start. The GameTest sends the packets of a
 * tick right after the client's own tick, so here the first case is the rule. In a game it depends
 * on the frame rate: at 20 frames per second or fewer each frame has a tick.
 *
 * <p>In a world that runs, each animal bites {@value #ATTACKS} times and each frame counts. For
 * comparison the same animal changes from a walk to a run, a clip that starts once. The pictures
 * are from one more attack in a stopped world:
 *
 * <ul>
 *   <li>{@code w34_g3_run_velociraptor} and {@code w34_g3_run_tyrannosaurus_rex}: five frames from
 *       the side, the head to the left, row by row from the top left: the run in the tick before
 *       the attack; the end of the attack's first tick; a tenth of a tick later; and the next two
 *       whole ticks. The legs go from the run into the attack little by little. Between the second
 *       and the third frame almost no time goes by, so the two look the same.
 *   <li>{@code w34_g3_run_<species>_before}, {@code _last}, {@code _restart}, {@code _tick_1} and
 *       {@code _tick_2}: the single frames.
 * </ul>
 */
public final class AttackStartClientGameTest implements FabricClientGameTest {
    private static final int ATTACKS = 5;
    private static final Vec3 START = new Vec3(0.5, AnimalScene.GROUND_Y, 0.5);
    private static final Vec3 SIDE = new Vec3(0, 0.1, -1);
    private static final double RUN_UP_BLOCKS = 12;
    private static final double REACH_WIDTHS = 3;
    private static final double GAIT_BLOCKS = 30;
    private static final int UNLIMITED_FRAME_RATE = 260;

    private static final String MAIN = "dino_controller";
    private static final String MOVEMENT = ClipChangesClientGameTest.MOVEMENT;
    private static final String WALK = "move.walk";
    private static final String RUN = "run";

    private static final int REST_TICKS = 20;
    private static final int WALK_TICKS = 40;
    private static final int TIMEOUT_TICKS = 400;
    private static final int BEFORE_TICKS = 5;
    private static final int AFTER_TICKS = 10;

    /** A second start comes in the client tick after the first one. */
    private static final int RESTART_TICKS = 3;

    private static final double JUMP_DEGREES = 20;

    /** A jump counts only between two frames that are nearer than this, in ticks. */
    private static final double NEAR_TICKS = 0.5;

    /** Two frames at nearly the same time would give a rate with no meaning. */
    private static final double LEAST_TIME = 0.01;

    private static final int LOGGED_FRAMES = 3;
    private static final int PICTURE_WIDTH = 960;
    private static final int PICTURE_HEIGHT = 540;
    private static final int COLUMNS = 3;

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRunOptIn(getClass())) {
            return;
        }
        GapParts parts = new GapParts("The start of an attack out of a run");
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .setUseConsistentSettings(true)
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.narrowView();
                    Restore _ = manyFrames(context)) {
                for (EntityType<? extends Dinosaur> type :
                        List.of(
                                EntityInit.VELOCIRAPTOR.get(),
                                EntityInit.TYRANNOSAURUS_REX.get())) {
                    String name = ClipChangesClientGameTest.name(type);
                    play(scene, parts, "G3 attacks of " + name, () -> attacks(scene, type, name));
                    play(scene, parts, "G3 control of " + name, () -> control(scene, type, name));
                    play(scene, parts, "G3 pictures of " + name, () -> pictures(scene, type, name));
                }
            }
        }
        parts.finish();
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
        scene.context.waitTicks(REST_TICKS);
    }

    /** Lets the game draw as many frames as it can; it takes 30 when no key was pressed. */
    private static Restore manyFrames(ClientGameTestContext context) {
        int limit = context.computeOnClient(client -> client.options.framerateLimit().get());
        InactivityFpsLimit idle =
                context.computeOnClient(client -> client.options.inactivityFpsLimit().get());
        boolean isSynced = context.computeOnClient(client -> client.options.enableVsync().get());
        setFrames(context, UNLIMITED_FRAME_RATE, InactivityFpsLimit.MINIMIZED, false);
        return () -> setFrames(context, limit, idle, isSynced);
    }

    private static void setFrames(
            ClientGameTestContext context, int limit, InactivityFpsLimit idle, boolean isSynced) {
        context.runOnClient(client -> {
            client.options.framerateLimit().set(limit);
            client.options.inactivityFpsLimit().set(idle);
            client.options.enableVsync().set(isSynced);
        });
    }

    // The attacks of a world that runs.

    private static void attacks(
            AnimalScene scene, EntityType<? extends Dinosaur> type, String name) {
        Hunt hunt = new Hunt(scene, type);
        AABB body = scene.onClient(hunt.animal, AnimalScene::modelBox);
        scene.look(body.minmax(body.move(hunt.pigPlace.subtract(START))), SIDE);
        PoseLog bones = hunt.startBones();
        List<Start> starts = new ArrayList<>();
        try {
            for (int attack = 1; attack <= ATTACKS; attack++) {
                hunt.goBack();
                scene.context.runOnClient(_ -> bones.takeAll());
                hunt.begin();
                List<BonePose> frames =
                        record(
                                scene,
                                bones,
                                () -> {},
                                hunt::describe,
                                AttackStartClientGameTest::isAttack);
                Start start =
                        Start.of(
                                name + " attack " + attack,
                                frames,
                                MAIN,
                                AttackStartClientGameTest::isAttack);
                start.log();
                starts.add(start);
                scene.waitForClient(
                        hunt.animal,
                        animal -> !animal.isAttacking(),
                        TIMEOUT_TICKS,
                        "the end of the attack");
            }
        } finally {
            scene.context.runOnClient(_ -> bones.stop());
        }

        long twice = starts.stream().filter(Start::isTwice).count();
        long jumps = starts.stream().filter(start -> !start.jump().isEmpty()).count();
        long late = starts.stream().filter(Start::isBetweenTicks).count();
        GapParts.log(
                "G3",
                ("%s%s: in %d of %d attacks the clip starts twice, in %d a bone jumps by more than"
                                + " %.0f degrees between two frames less than half a tick apart; in"
                                + " %d the flag came between two client ticks")
                        .formatted(
                                jumps > 0 ? "FINDING " : "",
                                name,
                                twice,
                                starts.size(),
                                jumps,
                                JUMP_DEGREES,
                                late));
    }

    /**
     * Keeps every frame that the game draws, until {@link #AFTER_TICKS} after the first one with
     * the wanted clip.
     *
     * @param eachTick runs before each tick
     * @param describe the animal, for the error text
     */
    private static List<BonePose> record(
            AnimalScene scene,
            PoseLog bones,
            Runnable eachTick,
            Supplier<String> describe,
            Predicate<BonePose> isWanted) {
        List<BonePose> frames = new ArrayList<>();
        for (int tick = 0; tick < TIMEOUT_TICKS; tick++) {
            eachTick.run();
            scene.context.waitTick();
            frames.addAll(scene.context.computeOnClient(_ -> bones.takeAll()));
            int first = firstIndex(frames, isWanted);
            if (first >= 0 && frames.getLast().age() >= frames.get(first).age() + AFTER_TICKS) {
                return frames;
            }
        }
        throw new IllegalStateException(
                "The clip never came in "
                        + TIMEOUT_TICKS
                        + " ticks and "
                        + frames.size()
                        + " frames: "
                        + describe.get());
    }

    /** Returns the first frame that has the clip while the one before it has not, or -1. */
    private static int firstIndex(List<BonePose> frames, Predicate<BonePose> isWanted) {
        for (int i = 1; i < frames.size(); i++) {
            if (isWanted.test(frames.get(i)) && !isWanted.test(frames.get(i - 1))) {
                return i;
            }
        }
        return -1;
    }

    // The control: a clip that starts once.

    private static void control(
            AnimalScene scene, EntityType<? extends Dinosaur> type, String name) {
        UUID id = scene.spawnWithNoWill(type, 1, START, AnimalScene.EAST);
        AABB body = scene.onClient(id, AnimalScene::modelBox);
        scene.look(body.minmax(body.move(GAIT_BLOCKS, 0, 0)), SIDE);
        PoseLog bones =
                scene.onClient(id, animal -> DinosaurBones.start(Minecraft.getInstance(), animal));
        try {
            for (int tick = 0; tick < WALK_TICKS; tick++) {
                scene.runOnServer(id, Gait.WALK::ask);
                scene.context.waitTick();
            }
            scene.context.runOnClient(_ -> bones.takeAll());
            Predicate<BonePose> isRun = pose -> pose.playing(MOVEMENT).clip().equals(RUN);
            List<BonePose> frames =
                    record(
                            scene,
                            bones,
                            () -> scene.runOnServer(id, Gait.RUN::ask),
                            () -> scene.onClient(id, AnimalScene::describe),
                            isRun);
            Start.of(name + " control, walk to run", frames, MOVEMENT, isRun).log();
        } finally {
            scene.context.runOnClient(_ -> bones.stop());
        }
    }

    // The pictures of one attack in a stopped world.

    private static void pictures(
            AnimalScene scene, EntityType<? extends Dinosaur> type, String name) {
        Hunt hunt = new Hunt(scene, type);
        // The camera goes with the animal, so it can be as near as the whole body allows.
        scene.look(scene.onClient(hunt.animal, AnimalScene::modelBox), SIDE);
        Vec3 toCamera =
                scene.onClient(
                        hunt.animal,
                        animal ->
                                Minecraft.getInstance()
                                        .player
                                        .position()
                                        .subtract(animal.position()));
        PoseLog bones = hunt.startBones();
        try (StoppedWorld stopped = new StoppedWorld(scene.context, scene.world)) {
            Album album = new Album(scene, hunt.animal, toCamera, bones, "w34_g3_run_" + name);
            hunt.begin();
            Shot before = album.shoot("before");
            stopped.stepInParts(hunt.animal, bones);
            Shot last = album.shootIfAttack("last");
            for (int tick = 0; last == null; tick++) {
                require(tick < TIMEOUT_TICKS, "No attack: " + hunt.describe());
                delete(before.picture());
                before = album.shoot("before");
                stopped.stepInParts(hunt.animal, bones);
                last = album.shootIfAttack("last");
            }
            Shot[] paused = new Shot[1];
            stopped.stepWithPause(hunt.animal, () -> paused[0] = album.shoot("restart"));
            Shot restart = paused[0];
            Shot firstTick = album.afterTick(stopped, "tick_1");
            Shot secondTick = album.afterTick(stopped, "tick_2");

            List<Shot> shots = List.of(before, last, restart, firstTick, secondTick);
            FrameStrip strip = new FrameStrip(COLUMNS);
            shots.forEach(shot -> strip.add(shot.picture(), 1));
            strip.save("w34_g3_run_" + name);
            for (int i = 1; i < shots.size(); i++) {
                shots.get(i).log(shots.get(i - 1));
            }
            boolean isTwice = isRestart(last.pose().playing(MAIN), restart.pose().playing(MAIN));
            double jump = restart.pose().largestTurn(last.pose(), BonePose.ALL).amount();
            GapParts.log(
                    "G3",
                    "%sw34_g3_run_%s: the clip starts %s; a bone turns %.1f degrees in that tenth"
                            .formatted(
                                    jump > JUMP_DEGREES ? "FINDING " : "",
                                    name,
                                    isTwice ? "twice" : "once",
                                    jump));
        } finally {
            scene.context.runOnClient(_ -> bones.stop());
        }
    }

    private static void delete(Path picture) {
        try {
            Files.delete(picture);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot delete " + picture, exception);
        }
    }

    /** Whether the clip of a later frame began again or is another one. */
    private static boolean isRestart(Playing before, Playing now) {
        return !now.clip().equals(before.clip()) || now.seconds() < before.seconds();
    }

    private static boolean isAttack(BonePose pose) {
        return pose.playing(MAIN).clip().toLowerCase(Locale.ROOT).startsWith("attack");
    }

    /** One animal and a pig so far off that the animal has to run. */
    private static final class Hunt {
        private final AnimalScene scene;
        private final UUID animal;
        private final Vec3 pigPlace;
        private final UUID pig;

        Hunt(AnimalScene scene, EntityType<? extends Dinosaur> type) {
            this.scene = scene;
            this.animal = scene.spawn(type, 1, START, AnimalScene.EAST);
            double width = scene.onClient(this.animal, body -> (double) body.getBbWidth());
            this.pigPlace = START.add(RUN_UP_BLOCKS + REACH_WIDTHS * width, 0, 0);
            this.pig =
                    scene.world
                            .getServer()
                            .computeOnServer(server ->
                                    ClipChangesClientGameTest.toughPig(
                                            server.overworld(), this.pigPlace));
            scene.context.waitFor(client -> client.level.getEntity(this.pig) instanceof Pig);
        }

        PoseLog startBones() {
            return this.scene.onClient(
                    this.animal, body -> DinosaurBones.start(Minecraft.getInstance(), body));
        }

        /** Puts the animal back to the start, with nothing to hunt, until the client has it. */
        void goBack() {
            this.scene.runOnServer(
                    this.animal,
                    body -> {
                        BrainUtil.setTargetOfEntity(body, null);
                        body.getNavigation().stop();
                        body.snapTo(START.x, START.y, START.z, AnimalScene.EAST, 0F);
                        body.setYBodyRot(AnimalScene.EAST);
                        body.setYHeadRot(AnimalScene.EAST);
                        body.setDeltaMovement(Vec3.ZERO);
                    });
            this.scene.context.waitTicks(REST_TICKS);
        }

        /** Gives the animal the pig as its target. The rest is its own will. */
        void begin() {
            this.scene.runOnServer(
                    this.animal,
                    body ->
                            BrainUtil.setTargetOfEntity(
                                    body, (Pig) ((ServerLevel) body.level()).getEntity(this.pig)));
        }

        String describe() {
            return this.scene.onClient(this.animal, AnimalScene::describe);
        }
    }

    /**
     * The frames round the start of a clip.
     *
     * @param name what starts
     * @param frames the drawn frames
     * @param controller the controller that plays the clip
     * @param first the first frame with the clip
     * @param restart the first frame of a second start, or -1
     */
    private record Start(
            String name, List<BonePose> frames, String controller, int first, int restart) {
        static Start of(
                String name,
                List<BonePose> frames,
                String controller,
                Predicate<BonePose> isWanted) {
            int first = firstIndex(frames, isWanted);
            double end = frames.get(first).age() + RESTART_TICKS;
            for (int i = first + 1; i < frames.size() && frames.get(i).age() <= end; i++) {
                Playing now = frames.get(i).playing(controller);
                if (isRestart(frames.get(i - 1).playing(controller), now)) {
                    return new Start(name, frames, controller, first, i);
                }
            }
            return new Start(name, frames, controller, first, -1);
        }

        boolean isTwice() {
            return this.restart > 0;
        }

        /** Whether the clip came in a frame that belongs to the same tick as the one before it. */
        boolean isBetweenTicks() {
            return tick(this.first) == tick(this.first - 1);
        }

        private long tick(int frame) {
            return (long) Math.floor(this.frames.get(frame).age());
        }

        private double time(int frame) {
            return this.frames.get(frame).age() - this.frames.get(frame - 1).age();
        }

        private Step turn(int frame) {
            return this.frames.get(frame).largestTurn(this.frames.get(frame - 1), BonePose.ALL);
        }

        private boolean isShown(int frame) {
            double off = this.frames.get(frame).age() - this.frames.get(this.first).age();
            return off >= -BEFORE_TICKS && off <= AFTER_TICKS;
        }

        /** Whether the legs play one clip in this frame and the one before it, and nothing else. */
        private boolean isInsideGait(int frame) {
            Playing before = this.frames.get(frame - 1).playing(MOVEMENT);
            Playing now = this.frames.get(frame).playing(MOVEMENT);
            return frame < this.first
                    && !now.clip().isEmpty()
                    && !now.isBlend()
                    && !before.isBlend()
                    && !isRestart(before, now)
                    && this.frames.get(frame).playing(MAIN).clip().isEmpty()
                    && this.frames.get(frame - 1).playing(MAIN).clip().isEmpty();
        }

        /** Returns the first jump between two frames that are near each other, or an empty text. */
        String jump() {
            for (int i = 1; i < this.frames.size(); i++) {
                if (isShown(i) && time(i) < NEAR_TICKS && turn(i).amount() > JUMP_DEGREES) {
                    return describe(i);
                }
            }
            return "";
        }

        private String describe(int frame) {
            Step turn = turn(frame);
            return "%s %.2f degrees in %.3f ticks (%.1f per tick) into frame %+d"
                    .formatted(
                            turn.bone(),
                            turn.amount(),
                            time(frame),
                            turn.amount() / Math.max(time(frame), LEAST_TIME),
                            frame - this.first);
        }

        /** Returns the frame with the largest turn, or with the fastest one, as text. */
        private String largest(IntPredicate isWanted, boolean isRate) {
            int largest = -1;
            double most = -1;
            for (int i = 1; i < this.frames.size(); i++) {
                if (isWanted.test(i)) {
                    double turn = turn(i).amount();
                    double value = isRate ? turn / Math.max(time(i), LEAST_TIME) : turn;
                    if (value > most) {
                        most = value;
                        largest = i;
                    }
                }
            }
            return largest < 0 ? "not measured" : describe(largest);
        }

        void log() {
            long shown = 0;
            for (int i = 1; i < this.frames.size(); i++) {
                shown += isShown(i) ? 1 : 0;
            }
            GapParts.log(
                    "G3",
                    "%s: %d frames in %d ticks; the clip came %s two client ticks and starts %s"
                            .formatted(
                                    this.name,
                                    shown,
                                    BEFORE_TICKS + AFTER_TICKS,
                                    isBetweenTicks() ? "between" : "with the second of",
                                    isTwice()
                                            ? "twice, %d client tick later, after %.3f ticks"
                                                    .formatted(
                                                            tick(this.restart) - tick(this.first),
                                                            this.frames.get(this.restart).age()
                                                                    - this.frames
                                                                            .get(this.first)
                                                                            .age())
                                            : "once"));
            StringJoiner clips = new StringJoiner("; ");
            int from = Math.max(0, this.first - LOGGED_FRAMES);
            int to = Math.max(this.first, this.restart) + LOGGED_FRAMES;
            for (int i = from; i <= to && i < this.frames.size(); i++) {
                BonePose frame = this.frames.get(i);
                clips.add(
                        "%+d, age %.3f: legs %s, main %s"
                                .formatted(
                                        i - this.first,
                                        frame.age(),
                                        frame.playing(MOVEMENT),
                                        frame.playing(MAIN)));
            }
            GapParts.log("G3", this.name + ", frames from the first one of the clip: " + clips);
            GapParts.log(
                    "G3",
                    "%s: largest turn %s; fastest %s; inside the walk or run before it %s"
                            .formatted(
                                    this.name,
                                    largest(this::isShown, false),
                                    largest(this::isShown, true),
                                    largest(this::isInsideGait, true)));
            if (!jump().isEmpty()) {
                GapParts.log("G3", "FINDING " + this.name + " jumps: " + jump());
            }
        }
    }

    /**
     * A picture and the bones in it.
     *
     * @param name the end of its name
     * @param picture the file
     * @param pose the bones
     */
    private record Shot(String name, Path picture, BonePose pose) {
        void log(Shot before) {
            Step turn = this.pose.largestTurn(before.pose, BonePose.ALL);
            GapParts.log(
                    "G3",
                    "%s: legs %s, main %s; from the picture before it %s turns most, by %.2f degrees"
                            .formatted(
                                    this.picture.getFileName(),
                                    this.pose.playing(MOVEMENT),
                                    this.pose.playing(MAIN),
                                    turn.bone(),
                                    turn.amount()));
        }
    }

    /** Takes the pictures of one animal in a stopped world, with the camera beside it. */
    private static final class Album {
        private final AnimalScene scene;
        private final UUID animal;
        private final Vec3 toCamera;
        private final PoseLog bones;
        private final String name;

        Album(AnimalScene scene, UUID animal, Vec3 toCamera, PoseLog bones, String name) {
            this.scene = scene;
            this.animal = animal;
            this.toCamera = toCamera;
            this.bones = bones;
            this.name = name;
        }

        Shot shoot(String end) {
            this.scene.onClient(
                    this.animal,
                    body -> {
                        ClipChangesClientGameTest.follow(body, this.toCamera);
                        return null;
                    });
            BonePose pose = ClipChangesClientGameTest.drawnPose(this.scene, this.bones);
            Path picture =
                    this.scene.context.takeScreenshot(
                            TestScreenshotOptions.of(this.name + "_" + end)
                                    .withSize(PICTURE_WIDTH, PICTURE_HEIGHT));
            return new Shot(end, picture, pose);
        }

        /** Takes the picture only when the animal attacks in it. */
        @Nullable
        Shot shootIfAttack(String end) {
            BonePose pose = ClipChangesClientGameTest.drawnPose(this.scene, this.bones);
            return isAttack(pose) ? shoot(end) : null;
        }

        Shot afterTick(StoppedWorld stopped, String end) {
            stopped.stepInParts(this.animal, this.bones);
            return shoot(end);
        }
    }
}
