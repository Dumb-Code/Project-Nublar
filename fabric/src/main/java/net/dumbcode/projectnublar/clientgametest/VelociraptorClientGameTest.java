package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.WEST;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.DrawnPoses.Frame;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.DinoBodyRotationControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.carnivore.VelociraptorEntity;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Observes a Velociraptor for five seconds, then freezes its movement with {@code NoAI} and
 * moves it to a fixed spot. In {@code velociraptor_after_5s.png}, one living raptor stands
 * side-on in the centre of the frame on flat grass, five blocks from the player.
 *
 * <p>Then, on raptors that do only what the test asks, with the ticks and the frames in the order
 * in which the game runs them ({@link DrawnPoses} keeps each frame that the game draws):
 *
 * <ul>
 * <li>An attack out of a run starts one clip, and no bone of the attack turns by more than 25
 * degrees from one frame to the next, so the pose never jumps (P4). A frame that is more than a
 * tick after the last one may turn a bone by as much more. {@code f114_raptor_attack_in_run.png}:
 * the raptor runs to the left with its jaws or its claws in the attack, five ticks after its
 * start; the legs are in a stride and no limb points to a wrong side.</li>
 * <li>The blend from walk to run and from run to walk lasts 5 ticks (P16).</li>
 * <li>A raptor that stands turns to the other side while the player looks at it. No client tick is
 * left out, so its body turns as before Task 33: at most 15 degrees in a tick, the head never more
 * than 2 degrees from the body, and no catching up (P3).</li>
 * <li>Only beside Entity Culling: a raptor turns by 180 degrees while the player looks away for 40
 * ticks. The case counts only when the client left out ticks of the raptor and the server's
 * direction changed in that gap; a run with no gap fails with "no gap". Within 20 ticks after the
 * player looks back, the body is within 2 degrees of the server's direction (P3). {@code
 * f114_raptor_turned_unseen.png}: the raptor stands side-on with its head to the left. Without
 * the mod the log says that the case did not run.</li>
 * </ul>
 */
public final class VelociraptorClientGameTest implements FabricClientGameTest {
    /** Ticks the raptor gets to run its AI and animations before the screenshot (5 seconds). */
    private static final int OBSERVE_TICKS = 100;
    private static final int CAMERA_SETTLE_TICKS = 5;
    private static final float SIDE_ON_YAW = 90.0F;
    private static final float YAW_TOLERANCE = 1.0F;
    private static final String SCREENSHOT = "velociraptor_after_5s";

    /** The lane of the runs. The camera looks to higher z, so the east is on its left. */
    private static final Vec3 START = new Vec3(100.5, GROUND_Y, 100.5);
    private static final double LANE_BLOCKS = 26;
    private static final double LANE_HEIGHT = 2.5;
    private static final double AHEAD_BLOCKS = 12;
    private static final int VIEW_FOV = 60;

    private static final String WALK_CLIP = "move.walk";
    private static final String RUN_CLIP = "run";
    /** Under the walk speed, so that a runner changes to its walk clip. */
    private static final double SLOW_WALK = 0.7;
    /** The smoothed speed reaches a run in this time, and the blend into the run is over. */
    private static final int RUN_UP_TICKS = 26;
    private static final int WALK_TICKS = 30;

    /** Each attack is one of two clips by chance: with six, both come up in 31 of 32 runs. */
    private static final int ATTACKS = 6;
    private static final int ATTACK_TICKS = 14;
    private static final int PICTURE_AFTER_TICKS = 5;
    private static final double MOST_DEGREES_IN_A_FRAME = 25;
    /** A frame that is longer than this: about 40 frames per second and less. */
    private static final double LONG_FRAME_TICKS = 0.5;
    /** The clip attack2 itself turns this finger by more than 25 degrees in one tick. */
    private static final String FAST_FINGER = "leftMiddleFinger";

    private static final double GAIT_BLEND_TICKS = 5;
    private static final double TICK_SLACK = 0.05;

    private static final float MOST_BODY_STEP = 15;
    private static final float HEAD_LIMIT = 2;
    private static final float ANGLE_SLACK = 0.01F;
    private static final int TURN_TICKS = 60;
    private static final float LEAST_TURN = 45;
    /** The server stands still for 10 ticks after its first step, then turns 15 degrees a tick. */
    private static final int AWAY_TICKS = 40;
    private static final float LOOK_DEGREES = 180;
    private static final int LOOK_AWAY_FIRST_TICKS = 3;
    private static final int CATCH_UP_TICKS = 20;
    private static final float SAME_DIRECTION = 2;
    private static final String ENTITY_CULLING = "entityculling";

    /** Captures the raptor after it has run its AI for five seconds. */
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(VelociraptorClientGameTest.class)) {
            return;
        }
        // Creative, so a raptor that attacks cannot kill the player and end the scene early.
        try (TestSingleplayerContext world = context.worldBuilder()
                .adjustSettings(ClientGameTestScreenshots::configureWorld)
                .create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand(
                    "execute as @p at @s run summon projectnublar:velociraptor ^ ^ ^5");
            world.getConnection().waitForClientboundEntityUpdates(EntityInit.VELOCIRAPTOR.get());

            context.waitTicks(OBSERVE_TICKS);
            UUID raptor = requireLivingRaptor(world);
            frameRaptor(context, world, raptor);
            ClientGameTestScreenshots.requireEntityInView(context, raptor, SCREENSHOT);
            ClientGameTestScreenshots.capture(context, SCREENSHOT);
            requireLivingRaptor(world);
        }
        try (TestSingleplayerContext world = context.worldBuilder()
                .setUseConsistentSettings(true)
                .adjustSettings(ClientGameTestScreenshots::configureWorld)
                .create()) {
            AnimalScene scene = new AnimalScene(context, world);
            try (Restore _ = scene.hiddenHudView(VIEW_FOV)) {
                playMoves(scene);
            }
            scene.saveNotes("f114_velociraptor_notes");
        }
    }

    private static void playMoves(AnimalScene scene) {
        scene.look(new AABB(START.x, GROUND_Y, START.z, START.x + LANE_BLOCKS,
                GROUND_Y + LANE_HEIGHT, START.z), AnimalScene.FROM_NORTH);
        for (int attack = 0; attack < ATTACKS; attack++) {
            attackOutOfARun(scene, attack);
        }
        blendTheGaits(scene);
        turnInView(scene);
        if (FabricLoader.getInstance().isModLoaded(ENTITY_CULLING)) {
            turnUnseen(scene);
        } else {
            Constants.LOG.info("No Entity Culling: the turn while the player looks away"
                    + " did not run");
        }
    }

    // The attack out of a run (P4).

    private static void attackOutOfARun(AnimalScene scene, int attack) {
        UUID id = scene.spawnWithNoWill(EntityInit.VELOCIRAPTOR.get(), 1, START, EAST);
        go(scene, id, true, RUN_UP_TICKS);
        require(scene.onClient(id, AnimalScene::clips).contains(RUN_CLIP),
                "The raptor does not run before its attack: "
                        + scene.onClient(id, AnimalScene::describe));
        DrawnPoses poses = scene.context.computeOnClient(client ->
                DrawnPoses.start(client, raptor(client.level, id)));
        // Some frames of the run alone, so the first frame of the attack has one before it.
        go(scene, id, true, 2);
        setAttacking(scene, id, true);
        go(scene, id, true, ATTACK_TICKS);
        List<Frame> frames = scene.context.computeOnClient(_ -> poses.stop());
        checkAttack(scene, frames, attack);
        if (attack == 0) {
            setAttacking(scene, id, false);
            go(scene, id, true, RUN_UP_TICKS / 2);
            setAttacking(scene, id, true);
            go(scene, id, true, PICTURE_AFTER_TICKS);
            scene.capture("f114_raptor_attack_in_run", id);
        }
        scene.discard(id);
    }

    /** Sets the synced flag that a bite of the game sets ({@code Dinosaur.isAttacking}). */
    private static void setAttacking(AnimalScene scene, UUID id, boolean attacking) {
        scene.runOnServer(id, animal ->
                animal.getEntityData().set(Dinosaur.IS_ATTACKING_STATE, attacking));
    }

    private static void checkAttack(AnimalScene scene, List<Frame> frames, int attack) {
        require(frames.size() > ATTACK_TICKS,
                "The game drew only " + frames.size() + " frames of attack " + attack);
        Frame first = frames.getFirst();
        require(first.mainClip() == null && RUN_CLIP.equals(first.gaitClip()),
                "Attack " + attack + " did not start out of a plain run: " + names(frames));
        int starts = 0;
        double most = 0;
        String mostBone = "";
        for (int i = 1; i < frames.size(); i++) {
            Frame before = frames.get(i - 1);
            Frame now = frames.get(i);
            if (now.mainStart() != null && now.mainStart() != before.mainStart()) {
                starts++;
            }
            double ticks = now.age() - before.age();
            for (String bone : now.mainBones()) {
                if (ticks > LONG_FRAME_TICKS && bone.equals(FAST_FINGER)) {
                    continue;
                }
                double degrees = degreesBetween(before, now, bone) / Math.max(1, ticks);
                if (degrees > most) {
                    most = degrees;
                    mostBone = bone + " in frame " + i + " of " + now.mainClip();
                }
            }
        }
        scene.note("Attack " + attack + ": " + names(frames) + " in " + frames.size()
                + " frames, at most " + most + " degrees, " + mostBone);
        require(starts == 1,
                "Attack " + attack + " started " + starts + " clips: " + names(frames));
        require(most > 0, "Attack " + attack + " moved no bone");
        require(most <= MOST_DEGREES_IN_A_FRAME,
                "In attack " + attack + " " + mostBone + " turned by " + most + " degrees");
    }

    private static double degreesBetween(Frame before, Frame now, String bone) {
        Quaternionf from = before.rotations().getOrDefault(bone, new Quaternionf());
        Quaternionf to = now.rotations().getOrDefault(bone, new Quaternionf());
        return Math.toDegrees(2 * Math.acos(Math.min(1, Math.abs(from.dot(to)))));
    }

    /** Returns the clips of the main controller in the order in which they showed. */
    private static List<String> names(List<Frame> frames) {
        List<String> names = new ArrayList<>();
        for (Frame frame : frames) {
            String name = String.valueOf(frame.mainClip());
            if (names.isEmpty() || !names.getLast().equals(name)) {
                names.add(name);
            }
        }
        return names;
    }

    // The blend between walk and run (P16).

    private static void blendTheGaits(AnimalScene scene) {
        UUID id = scene.spawnWithNoWill(EntityInit.VELOCIRAPTOR.get(), 1, START, EAST);
        go(scene, id, false, WALK_TICKS);
        DrawnPoses poses = scene.context.computeOnClient(client ->
                DrawnPoses.start(client, raptor(client.level, id)));
        go(scene, id, true, RUN_UP_TICKS);
        go(scene, id, false, WALK_TICKS);
        List<Frame> frames = scene.context.computeOnClient(_ -> poses.stop());
        checkBlend(scene, frames, WALK_CLIP, RUN_CLIP);
        checkBlend(scene, frames, RUN_CLIP, WALK_CLIP);
        scene.discard(id);
    }

    /** Requires the first blend from one gait to the other to end with the frame after 5 ticks. */
    private static void checkBlend(AnimalScene scene, List<Frame> frames, String from, String to) {
        int start = 1;
        while (start < frames.size() && !(from.equals(frames.get(start - 1).gaitClip())
                && to.equals(frames.get(start).gaitClip()))) {
            start++;
        }
        require(start < frames.size(), "The raptor never went from " + from + " to " + to);
        int end = start;
        while (end < frames.size() && frames.get(end).isGaitBlending()) {
            require(to.equals(frames.get(end).gaitClip()),
                    "The clip " + to + " did not play to the end of its blend");
            end++;
        }
        require(end > start && end < frames.size(),
                "The blend from " + from + " to " + to + " has no frame or no end");
        double begin = frames.get(start).age();
        double last = frames.get(end - 1).age() - begin;
        double after = frames.get(end).age() - begin;
        scene.note("From " + from + " to " + to + ": blends at " + last + " ticks, done at "
                + after);
        require(last < GAIT_BLEND_TICKS + TICK_SLACK && after >= GAIT_BLEND_TICKS - TICK_SLACK,
                "The blend from " + from + " to " + to + " ends between " + last + " and " + after
                        + " ticks, not at " + GAIT_BLEND_TICKS);
    }

    /** Sends a raptor to the east for some ticks: at the run of its species, or at a slow walk. */
    private static void go(AnimalScene scene, UUID id, boolean run, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            scene.runOnServer(id, animal -> animal.getMoveControl().setWantedPosition(
                    animal.getX() + AHEAD_BLOCKS, animal.getY(), START.z,
                    run ? animal.runModifier() : SLOW_WALK));
            scene.context.waitTick();
        }
    }

    // The turn on the spot (P3).

    /**
     * A tick of the client's body control.
     *
     * @param time the game time
     * @param age the ticks that the raptor counted, also those that a culling mod cut short
     * @param body the direction of the body after it
     * @param head the direction of the head after it
     * @param recoveries how often the control had to catch up until now
     */
    private record TurnTick(long time, int age, float body, float head, int recoveries) {}

    private static void turnInView(AnimalScene scene) {
        UUID id = standing(scene);
        List<TurnTick> ticks = new ArrayList<>();
        watchTurns(scene, id, ticks);
        try {
            for (int tick = 0; tick < TURN_TICKS; tick++) {
                turnHead(scene, id);
                scene.context.waitTick();
            }
        } finally {
            scene.context.runOnClient(_ -> DinoBodyRotationControl.observeClientTicks(null));
        }
        require(ticks.size() >= TURN_TICKS - 1, "The control ran only " + ticks.size() + " ticks");
        float turned = 0;
        for (int i = 1; i < ticks.size(); i++) {
            TurnTick before = ticks.get(i - 1);
            TurnTick now = ticks.get(i);
            float step = Mth.degreesDifferenceAbs(before.body(), now.body());
            turned += step;
            require(now.age() - before.age() == 1, "The client left out a tick: " + now);
            require(step <= MOST_BODY_STEP + ANGLE_SLACK
                            && Mth.degreesDifferenceAbs(now.body(), now.head())
                                    <= HEAD_LIMIT + ANGLE_SLACK
                            && now.recoveries() == ticks.getFirst().recoveries(),
                    "A turn with all its ticks changed: " + before + " to " + now);
        }
        scene.note("Turn in view: " + turned + " degrees in " + ticks.size() + " ticks");
        require(turned > LEAST_TURN, "The raptor turned by only " + turned + " degrees");
        scene.discard(id);
    }

    private static void turnUnseen(AnimalScene scene) {
        UUID id = standing(scene);
        AABB box = scene.onClient(id, AnimalScene::modelBox);
        List<TurnTick> ticks = new ArrayList<>();
        NavigableMap<Long, Float> server = new TreeMap<>();
        scene.runOnServer(id, animal ->
                server.put(animal.level().getGameTime() - 1, animal.yBodyRot));
        watchTurns(scene, id, ticks);
        try {
            scene.context.runOnClient(client -> client.player.setYRot(180));
            for (int tick = 0; tick < AWAY_TICKS; tick++) {
                if (tick >= LOOK_AWAY_FIRST_TICKS) {
                    turnHead(scene, id);
                }
                scene.context.waitTick();
                scene.runOnServer(id, animal ->
                        server.put(animal.level().getGameTime(), animal.yBodyRot));
            }
            scene.context.runOnClient(client -> client.player.setYRot(0));
            int last = ticks.isEmpty() ? 0 : ticks.size() - 1;
            scene.context.waitTicks(CATCH_UP_TICKS);
            requireGap(ticks, last, server);
            float wanted = scene.onServer(id, animal -> animal.yBodyRot);
            float body = scene.onClient(id, animal -> animal.yBodyRot);
            require(Mth.degreesDifferenceAbs(wanted, EAST) < SAME_DIRECTION,
                    "The server's raptor did not turn: " + wanted);
            require(Mth.degreesDifferenceAbs(wanted, body) <= SAME_DIRECTION,
                    CATCH_UP_TICKS + " ticks after the player looked back, the body is at " + body
                            + ", the server's at " + wanted);
        } finally {
            scene.context.runOnClient(_ -> DinoBodyRotationControl.observeClientTicks(null));
        }
        scene.look(box, AnimalScene.FROM_NORTH);
        scene.capture("f114_raptor_turned_unseen", id);
        scene.discard(id);
    }

    /** Requires a gap in the client's ticks in which the server's direction changed. */
    private static void requireGap(List<TurnTick> ticks, int last,
            NavigableMap<Long, Float> server) {
        for (int i = Math.max(1, last); i < ticks.size(); i++) {
            long from = ticks.get(i - 1).time();
            long to = ticks.get(i).time();
            var before = server.floorEntry(from);
            var after = server.lowerEntry(to);
            if (to - from > 1 && before != null && after != null
                    && Mth.degreesDifferenceAbs(before.getValue(), after.getValue()) > 90) {
                return;
            }
        }
        throw new IllegalStateException("no gap: Entity Culling left out no ticks of the raptor"
                + " while it turned; the control ran " + ticks.size() + " ticks");
    }

    /** Adds a raptor that stands and looks west, near the camera's middle. */
    private static UUID standing(AnimalScene scene) {
        UUID id = scene.spawnWithNoWill(EntityInit.VELOCIRAPTOR.get(), 1,
                START.add(LANE_BLOCKS / 2, 0, 0), WEST);
        scene.context.waitTicks(20);
        return id;
    }

    /** Lets the raptor look east; the body of an animal that stands follows its head. */
    private static void turnHead(AnimalScene scene, UUID id) {
        scene.runOnServer(id, animal -> animal.getLookControl().setLookAt(
                animal.getX() + AHEAD_BLOCKS, animal.getEyeY(), animal.getZ(),
                LOOK_DEGREES, LOOK_DEGREES));
    }

    private static void watchTurns(AnimalScene scene, UUID id, List<TurnTick> ticks) {
        scene.context.runOnClient(_ ->
                DinoBodyRotationControl.observeClientTicks((animal, control) -> {
                    if (animal.getUUID().equals(id)) {
                        ticks.add(new TurnTick(control.lastTickTime(), animal.tickCount,
                                animal.yBodyRot, animal.yHeadRot, control.recoveriesStarted()));
                    }
                }));
    }

    private static Dinosaur raptor(Level level, UUID id) {
        require(level.getEntity(id) instanceof Dinosaur, "No raptor " + id);
        return (Dinosaur) level.getEntity(id);
    }

    private static void frameRaptor(ClientGameTestContext context, TestSingleplayerContext world,
                                    UUID id) {
        // Stop movement after the observation period and place the animal across the camera.
        world.getServer().runCommand(
                "data merge entity " + id + " {NoAI:1b,Motion:[0.0d,0.0d,0.0d]}");
        world.getServer().runCommand("tp @p 0.5 -60 -4.5 0 12");
        world.getConnection().waitForChunksDownload();
        world.getServer().runCommand("tp " + id + " 0.5 -60 0.5 " + SIDE_ON_YAW + " 0");
        // Dinosaur.setYRot eases the turn over several server ticks, even after teleporting.
        world.getServer().waitFor(server -> faceSideOn(server.overworld(), id));
        world.getConnection().waitForClientboundEntityUpdates(EntityInit.VELOCIRAPTOR.get());
        world.getConnection().waitForChunksRender();
        context.waitTicks(CAMERA_SETTLE_TICKS);
        // The client computes body yaw locally. Settle both ends of the render interpolation.
        context.runOnClient(client -> faceSideOn(client.level, id));
        context.waitFor(client -> client.level.getEntity(id) instanceof VelociraptorEntity raptor
                && isSideOn(raptor.yBodyRotO) && isSideOn(raptor.yBodyRot)
                && isSideOn(raptor.yHeadRotO) && isSideOn(raptor.getYHeadRot()));
    }

    private static boolean faceSideOn(Level level, UUID id) {
        if (!(level.getEntity(id) instanceof VelociraptorEntity raptor)) {
            return false;
        }
        raptor.setYRot(SIDE_ON_YAW);
        raptor.setYBodyRot(SIDE_ON_YAW);
        raptor.setYHeadRot(SIDE_ON_YAW);
        return Mth.degreesDifferenceAbs(raptor.getYRot(), SIDE_ON_YAW) == 0.0F;
    }

    private static boolean isSideOn(float yaw) {
        return Mth.degreesDifferenceAbs(yaw, SIDE_ON_YAW) <= YAW_TOLERANCE;
    }

    private static UUID requireLivingRaptor(TestSingleplayerContext world) {
        return world.getServer().computeOnServer(server -> {
            List<? extends Entity> living = server.overworld()
                    .getEntities(EntityInit.VELOCIRAPTOR.get(), Entity::isAlive);
            if (living.size() != 1) {
                throw new IllegalStateException("Expected 1 live velociraptor after "
                        + OBSERVE_TICKS + " ticks, found " + living.size());
            }
            return living.getFirst().getUUID();
        });
    }
}
