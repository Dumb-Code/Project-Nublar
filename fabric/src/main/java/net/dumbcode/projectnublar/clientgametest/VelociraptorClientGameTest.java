package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.AnimalScene.EAST;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.GROUND_Y;
import static net.dumbcode.projectnublar.clientgametest.AnimalScene.WEST;
import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import java.util.NavigableMap;
import java.util.Set;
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
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.protocol.game.ClientboundTeleportEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionMoveRotation;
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
 * <li>A raptor walks round to the other side while the player looks at it, and then it is taken to
 * two other places with another yaw: 20 blocks away, and then over 64. The renderer draws its body
 * at the yaw of the raptor, also in the first frame after a teleport over 64 blocks, before any
 * tick there, and the head is never more than 2 degrees from the body (F2.2). Beside Entity
 * Culling it only walks.</li>
 * <li>Only beside Entity Culling: a raptor walks round while the player looks away for 40 ticks.
 * The case counts only when the client left out ticks of the raptor and the server's direction
 * changed in that gap; a run with no gap fails with "no gap". After it the body is drawn at the
 * yaw of the raptor on the server. {@code f114_raptor_turned_unseen.png}: the
 * raptor stands side-on with its head to the left. Without the mod the log says that the case did
 * not run.</li>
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

    /** A calm walk of a raptor. */
    private static final double SLOW_WALK = 0.7;
    private static final int VIEW_FOV = 60;

    /** The smoothed speed reaches a run in this time, and the run clip has come in. */
    private static final int RUN_UP_TICKS = 26;

    /** Each attack is one of two clips by chance: with six, both come up in 31 of 32 runs. */
    private static final int ATTACKS = 6;
    private static final int ATTACK_TICKS = 14;
    private static final int PICTURE_AFTER_TICKS = 5;
    private static final double MOST_DEGREES_IN_A_FRAME = 25;
    /** A frame that is longer than this: about 40 frames per second and less. */
    private static final double LONG_FRAME_TICKS = 0.5;
    /** The clip attack2 itself turns this finger by more than 25 degrees in one tick. */
    private static final String FAST_FINGER = "leftMiddleFinger";

    private static final float HEAD_LIMIT = 2;
    private static final float ANGLE_SLACK = 0.01F;
    /** A move sends a yaw in steps of 1.4 degrees, and a standing body keeps such a one. */
    private static final float YAW_STEP = 360 / 256.0F;
    private static final int TURN_TICKS = 60;
    private static final float LEAST_TURN = 45;
    /** To the east. Vanilla draws it over some ticks. */
    private static final double SHORT_TELEPORT_BLOCKS = 20;
    /** To the west, to the other side of the player. Vanilla draws one over 64 blocks at once. */
    private static final double LONG_TELEPORT_BLOCKS = -75;
    /** The yaw that each teleport adds to that of the raptor. */
    private static final float TELEPORT_DEGREES = 100;
    private static final int TELEPORT_TICKS = 10;
    /** At its run a raptor walks a half turn in about 28 ticks. */
    private static final int AWAY_TICKS = 40;
    private static final int LOOK_AWAY_FIRST_TICKS = 3;
    private static final int LOOK_BACK_TICKS = 20;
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
        require(scene.onClient(id, AnimalScene::runShare) > 0,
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
        require(first.mainClip() == null && AnimalScene.GAIT.equals(first.gaitClip()),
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

    /** Sends a raptor to the east for some ticks: at the run of its species, or at a slow walk. */
    private static void go(AnimalScene scene, UUID id, boolean run, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            scene.runOnServer(id, animal -> animal.getMoveControl().setWantedPosition(
                    animal.getX() + AHEAD_BLOCKS, animal.getY(), START.z,
                    run ? animal.runModifier() : SLOW_WALK));
            scene.context.waitTick();
        }
    }

    // The yaw of the drawn body (F2.2).

    /**
     * A tick of the client's body control.
     *
     * @param time the game time
     * @param age the ticks that the raptor counted, also those that a culling mod cut short
     * @param place where the raptor is after it
     * @param bodyBefore the direction of the body from which the frames start
     * @param body the direction of the body to which the frames go
     * @param head the direction of the head
     */
    private record BodyTick(long time, int age, Vec3 place, float bodyBefore, float body,
                            float head) {
        static BodyTick of(Dinosaur animal) {
            return new BodyTick(animal.level().getGameTime(), animal.tickCount, animal.position(),
                    animal.yBodyRotO, animal.yBodyRot, animal.yHeadRot);
        }

        void requireHeadAtBody() {
            require(Mth.degreesDifferenceAbs(this.body, this.head) <= HEAD_LIMIT + ANGLE_SLACK,
                    "The head is too far from the body: " + this);
        }
    }

    private static void turnInView(AnimalScene scene) {
        UUID id = standing(scene);
        List<BodyTick> ticks = new ArrayList<>();
        watchBody(scene, id, ticks);
        try {
            go(scene, id, false, TURN_TICKS);
            require(ticks.size() >= TURN_TICKS - 1,
                    "The control ran only " + ticks.size() + " ticks");
            float turned = Mth.degreesDifferenceAbs(
                    ticks.getFirst().body(), ticks.getLast().body());
            scene.note("Turn in view: " + turned + " degrees in " + ticks.size() + " ticks");
            require(turned > LEAST_TURN, "The raptor turned by only " + turned + " degrees");
            scene.context.runOnClient(client -> {
                Dinosaur animal = raptor(client.level, id);
                requireDrawnAt(client, animal, animal.yRotO, animal.getYRot());
            });
            for (int i = 1; i < ticks.size(); i++) {
                require(ticks.get(i).age() - ticks.get(i - 1).age() == 1,
                        "The client left out a tick: " + ticks.get(i));
            }
            // Both places are out of view, where Entity Culling leaves out the ticks.
            if (!FabricLoader.getInstance().isModLoaded(ENTITY_CULLING)) {
                teleport(scene, id, ticks, SHORT_TELEPORT_BLOCKS);
                teleport(scene, id, ticks, LONG_TELEPORT_BLOCKS);
                requireNoTurnAt(ticks.getLast(), ticks);
                requireFirstFrame(scene, id);
            }
        } finally {
            scene.context.runOnClient(_ -> DinoBodyRotationControl.observeClientTicks(null));
        }
        ticks.forEach(BodyTick::requireHeadAtBody);
        scene.discard(id);
    }

    /** Requires the body to have its last yaw in each tick at its last place, from the first on. */
    private static void requireNoTurnAt(BodyTick last, List<BodyTick> ticks) {
        for (BodyTick tick : ticks) {
            require(tick.place().distanceTo(last.place()) > 1
                            || Mth.degreesDifferenceAbs(tick.bodyBefore(), last.body()) < 1,
                    "The body turned at the end of a long teleport: " + tick);
        }
    }

    /**
     * Gives the client the packet of a teleport over 64 blocks, and requires the next frame, with
     * no tick before it, to have the body at the new yaw. Only the renderer can set it there. The
     * server has not moved the raptor, so this is the last look at it.
     */
    private static void requireFirstFrame(AnimalScene scene, UUID id) {
        scene.context.runOnClient(client -> {
            Dinosaur animal = raptor(client.level, id);
            float yaw = Mth.wrapDegrees(animal.getYRot() + TELEPORT_DEGREES);
            Vec3 goal = animal.position().add(-LONG_TELEPORT_BLOCKS, 0, 0);
            client.getConnection().handleTeleportEntity(ClientboundTeleportEntityPacket.teleport(
                    animal.getId(), new PositionMoveRotation(goal, Vec3.ZERO, yaw, 0), Set.of(),
                    true));
            require(animal.position().distanceTo(goal) < ANGLE_SLACK,
                    "The client did not take the raptor to " + goal + " at once");
            requireDrawnAt(client, animal, yaw, yaw);
        });
    }

    /**
     * Requires the renderer to draw the body between two yaws.
     *
     * @param before the yaw at the start of the tick
     * @param now the yaw at its end
     */
    private static void requireDrawnAt(
            Minecraft client, Dinosaur animal, float before, float now) {
        for (float partialTick : new float[] {0, 0.5F, 1}) {
            EntityRenderState drawn =
                    client.getEntityRenderDispatcher().extractEntity(animal, partialTick);
            float body = ((LivingEntityRenderState) drawn).bodyRot;
            float wanted = Mth.rotLerp(partialTick, before, now);
            require(Mth.degreesDifferenceAbs(body, wanted) <= YAW_STEP + ANGLE_SLACK,
                    "At " + partialTick + " of the tick the body is drawn at " + body + ", not at "
                            + wanted);
        }
    }

    /** Takes the raptor so far to the east with another yaw, and requires the client to follow. */
    private static void teleport(AnimalScene scene, UUID id, List<BodyTick> ticks, double blocks) {
        BodyTick last = ticks.getLast();
        float yaw = Mth.wrapDegrees(last.body() + TELEPORT_DEGREES);
        Vec3 goal = last.place().add(blocks, 0, 0);
        scene.runOnServer(id, animal -> {
            animal.getMoveControl().setWait();
            animal.teleportTo((ServerLevel) animal.level(), goal.x, goal.y, goal.z, Set.of(), yaw,
                    0, true);
        });
        scene.context.waitTicks(TELEPORT_TICKS);
        BodyTick there = ticks.getLast();
        require(there.place().distanceTo(goal) < 1
                        && Mth.degreesDifferenceAbs(there.body(), yaw) <= YAW_STEP + ANGLE_SLACK,
                "The raptor was taken " + blocks + " blocks to " + goal + " and the yaw " + yaw
                        + ", and the client has " + there);
        scene.context.runOnClient(client ->
                requireDrawnAt(client, raptor(client.level, id), yaw, yaw));
    }

    private static void turnUnseen(AnimalScene scene) {
        UUID id = standing(scene);
        List<BodyTick> ticks = new ArrayList<>();
        NavigableMap<Long, Float> server = new TreeMap<>();
        scene.runOnServer(id, animal ->
                server.put(animal.level().getGameTime() - 1, animal.getYRot()));
        watchBody(scene, id, ticks);
        try {
            scene.context.runOnClient(client -> client.player.setYRot(180));
            for (int tick = 0; tick < AWAY_TICKS; tick++) {
                if (tick >= LOOK_AWAY_FIRST_TICKS) {
                    go(scene, id, true, 1);
                } else {
                    scene.context.waitTick();
                }
                scene.runOnServer(id, animal ->
                        server.put(animal.level().getGameTime(), animal.getYRot()));
            }
            scene.context.runOnClient(client -> client.player.setYRot(0));
            int last = ticks.isEmpty() ? 0 : ticks.size() - 1;
            scene.context.waitTicks(LOOK_BACK_TICKS);
            requireGap(ticks, last, server);
            float wanted = scene.onServer(id, Entity::getYRot);
            scene.context.runOnClient(client ->
                    requireDrawnAt(client, raptor(client.level, id), wanted, wanted));
        } finally {
            scene.context.runOnClient(_ -> DinoBodyRotationControl.observeClientTicks(null));
        }
        ticks.forEach(BodyTick::requireHeadAtBody);
        scene.look(scene.onClient(id, AnimalScene::modelBox), AnimalScene.FROM_NORTH);
        scene.capture("f114_raptor_turned_unseen", id);
        scene.discard(id);
    }

    /** Requires a gap in the client's ticks in which the server's direction changed. */
    private static void requireGap(List<BodyTick> ticks, int last,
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

    private static void watchBody(AnimalScene scene, UUID id, List<BodyTick> ticks) {
        scene.context.runOnClient(_ -> DinoBodyRotationControl.observeClientTicks(animal -> {
            if (animal.getUUID().equals(id)) {
                ticks.add(BodyTick.of(animal));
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
