package net.dumbcode.projectnublar.clientgametest;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.util.DinoAnimationUtils;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Ground-truth screenshots for the offline effect mock-up renderer: three adult males with default
 * genes, one at a time, alone on flat grass at noon in clear weather, with the HUD hidden. Each
 * animal has {@code NoAI} and faces -X, so the camera on its -Z side sees its right side with the
 * head at the right of the frame.
 *
 * <ul>
 *   <li>{@code gt_<species>_idle}: the animal standing in its main idle ({@code misc.idle}), whole
 *       in frame, camera level with the body centre, looking straight along +Z.
 *   <li>{@code gt_<species>_<clip>_tickNNN}: the same view, NNN game ticks after the tick the
 *       clip's start reached the client (tick 000). The main controller blends in from the idle
 *       over {@value #BLEND_TICKS} ticks, so tick NNN shows clip time (NNN - 5) / 20 s; the log
 *       line of each screenshot gives the clip time GeckoLib drew.
 *   <li>{@code gt_<species>_<clip>_head_side}, {@code _head_threequarter}, {@code _head_front}: the
 *       head close up at a {@value #HEAD_FOV} degree field of view, camera level with the head, at
 *       the clip's widest jaw opening (the peak of the {@code jawLower1} keyframes), held there.
 * </ul>
 *
 * <p>Roar and drink start as the game starts them, with the synced animation state ({@link
 * DinoAnimationUtils#setAnimationState}). No game code plays the Dilophosaurus {@code spit} clip,
 * so the test triggers it on the client's main GeckoLib controller.
 */
public final class EffectMockupGroundTruthClientGameTest implements FabricClientGameTest {
    private static final String MAIN_CONTROLLER = "dino_controller";

    /** {@code DinoAnimator.MAIN_TRANSITION_TICKS}: the main controller's blend into a new clip. */
    private static final int BLEND_TICKS = 5;

    private static final float FACING_YAW = 90.0F;
    private static final float YAW_TOLERANCE = 1.0F;
    private static final double ANIMAL_X = 0.5D;
    private static final double ANIMAL_Z = 0.5D;
    private static final double GROUND_Y = -60.0D;
    private static final double FRAME_MARGIN = 1.1D;
    private static final int SPAWN_SETTLE_TICKS = 40;
    private static final int CAMERA_SETTLE_TICKS = 5;
    private static final int RESET_TICKS = 40;
    private static final double MALE_GENE = 2.0D;
    private static final int ADULT_STAGE = 4;
    private static final double TICKS_PER_SECOND = 20.0D;
    private static final String MAIN_IDLE = "misc.idle";
    private static final int IDLE_WAIT_TICKS = 1200;
    private static final double HALF_TICK_SECONDS = 0.025D;

    /** Field of view for the head close-ups: narrow, so the camera stays clear of the body. */
    private static final int HEAD_FOV = 30;

    /** The head close-ups wait for this much before the peak, then hold the clip at the peak. */
    private static final double HOLD_LEAD_SECONDS = 0.2D;

    private static final double HOLD_SPEED = 1.0E-4D;

    private static final List<Subject> SUBJECTS =
            List.of(
                    new Subject(
                            EntityInit.TYRANNOSAURUS_REX::get,
                            "tyrannosaurus_rex",
                            "roar",
                            Trigger.ROAR,
                            5,
                            7.5417D,
                            1.96D,
                            new HeadFrame(2.9D, 1.6D, 2.25D, 1.6D)),
                    new Subject(
                            EntityInit.DILOPHOSAURUS::get,
                            "dilophosaurus",
                            "spit",
                            Trigger.SPIT,
                            2,
                            1.9167D,
                            0.375D,
                            new HeadFrame(2.4D, 0.0D, 2.1D, 1.3D)),
                    new Subject(
                            EntityInit.TRICERATOPS::get,
                            "triceratops",
                            "drink",
                            Trigger.DRINK,
                            5,
                            7.0833D,
                            2.708D,
                            new HeadFrame(2.5D, 0.0D, 0.8D, 1.8D)));

    /** Captures every subject's idle, clip series and head close-ups. */
    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(EffectMockupGroundTruthClientGameTest.class)) {
            return;
        }
        try (TestSingleplayerContext world =
                context.worldBuilder()
                        .adjustSettings(ClientGameTestScreenshots::configureWorld)
                        .create()) {
            world.getConnection().waitForChunksRender();
            // A spectator camera does not collide with the animal or the ground.
            world.getServer().runCommand("gamemode spectator @p");
            setHudHidden(context, true);
            for (Subject subject : SUBJECTS) {
                captureSubject(context, world, subject);
            }
        }
    }

    private static void captureSubject(
            ClientGameTestContext context, TestSingleplayerContext world, Subject subject) {
        world.getServer().runCommand("time set noon");
        world.getServer().runCommand("weather clear");
        UUID id = world.getServer().computeOnServer(server -> spawnMale(server, subject));
        faceAlongMinusX(context, world, id);
        Size size = world.getServer().computeOnServer(server -> sizeOf(server, id));
        Lens lens = context.computeOnClient(Lens::of);

        double halfLength = size.length() / 2.0D;
        double halfHeight = size.height() / 2.0D;
        double distance =
                FRAME_MARGIN
                                * Math.max(
                                        halfLength / lens.tanHalfHorizontal(),
                                        halfHeight / lens.tanHalfVertical())
                        + size.scale();
        Vec3 sideEye = new Vec3(ANIMAL_X, GROUND_Y + halfHeight, ANIMAL_Z - distance);
        moveCamera(context, world, sideEye, 0.0F);
        context.waitTicks(SPAWN_SETTLE_TICKS);
        awaitMainIdle(context, id);
        captureWhole(context, id, subject.species() + "_idle");

        captureSeries(context, world, subject, id);
        captureHead(context, world, subject, id);

        world.getServer().runOnServer(server -> requireAnimal(server.overworld(), id).discard());
        context.waitTicks(CAMERA_SETTLE_TICKS);
    }

    private static UUID spawnMale(MinecraftServer server, Subject subject) {
        EntityType<? extends Dinosaur> type = subject.type().get();
        Dinosaur animal =
                type.spawn(
                        server.overworld(),
                        BlockPos.containing(ANIMAL_X, GROUND_Y, ANIMAL_Z),
                        EntitySpawnReason.COMMAND);
        if (animal == null) {
            throw new IllegalStateException("No " + subject.species() + " spawned");
        }
        animal.setNoAi(true);
        DinoData data = animal.getDinoData().copy();
        data.setGeneValue(GeneInit.GENDER.get(), MALE_GENE);
        animal.setDinoData(data);
        if (!animal.isMale() || animal.getGrowthStage() != ADULT_STAGE) {
            throw new IllegalStateException(
                    subject.species()
                            + " is not an adult male: male="
                            + animal.isMale()
                            + ", stage="
                            + animal.getGrowthStage());
        }
        Constants.LOG.info(
                "Ground truth {}: male adult, scale {}, layer colours {}",
                subject.species(),
                animal.scaleFactor(),
                data.getLayerColors());
        return animal.getUUID();
    }

    private static Size sizeOf(MinecraftServer server, UUID id) {
        Dinosaur animal = requireAnimal(server.overworld(), id);
        float scale = animal.scaleFactor();
        return new Size(
                animal.modelBounds().width() * scale, animal.modelBounds().height() * scale, scale);
    }

    private static void faceAlongMinusX(
            ClientGameTestContext context, TestSingleplayerContext world, UUID id) {
        world.getServer()
                .runCommand(
                        String.format(
                                Locale.ROOT,
                                "tp %s %.2f %.2f %.2f %.1f 0",
                                id,
                                ANIMAL_X,
                                GROUND_Y,
                                ANIMAL_Z,
                                FACING_YAW));
        // Dinosaur.setYRot eases the turn over several server ticks, even after teleporting.
        world.getServer().waitFor(server -> face(server.overworld(), id));
        world.getConnection().waitForChunksRender();
        context.waitTicks(CAMERA_SETTLE_TICKS);
        // The client computes body yaw locally. Settle both ends of the render interpolation.
        context.runOnClient(client -> face(client.level, id));
        context.waitFor(client ->
                client.level.getEntity(id) instanceof Dinosaur animal
                        && isFacing(animal.yBodyRotO)
                        && isFacing(animal.yBodyRot)
                        && isFacing(animal.yHeadRotO)
                        && isFacing(animal.getYHeadRot()));
    }

    private static boolean face(Level level, UUID id) {
        Dinosaur animal = requireAnimal(level, id);
        animal.setYRot(FACING_YAW);
        animal.setYBodyRot(FACING_YAW);
        animal.setYHeadRot(FACING_YAW);
        return Mth.degreesDifferenceAbs(animal.getYRot(), FACING_YAW) == 0.0F;
    }

    private static boolean isFacing(float yaw) {
        return Mth.degreesDifferenceAbs(yaw, FACING_YAW) <= YAW_TOLERANCE;
    }

    private static void captureSeries(
            ClientGameTestContext context,
            TestSingleplayerContext world,
            Subject subject,
            UUID id) {
        startClip(context, world, subject, id);
        int interval = subject.intervalTicks();
        for (int tick = 0; clipSeconds(tick) <= subject.clipSeconds(); tick += interval) {
            if (tick > 0 && tick < BLEND_TICKS) {
                context.waitTicks(interval);
            } else if (tick > 0) {
                awaitClipTime(context, id, clipSeconds(tick), 2 * interval + BLEND_TICKS);
            }
            captureWhole(
                    context,
                    id,
                    String.format(
                            Locale.ROOT,
                            "%s_%s_tick%03d",
                            subject.species(),
                            subject.clip(),
                            tick));
            if (tick >= 2 * BLEND_TICKS && clipSeconds(tick) < subject.clipSeconds() - 0.1D) {
                requireClipPlaying(context, subject, id);
            }
        }
        stopClip(context, world, subject, id);
    }

    private static void captureHead(
            ClientGameTestContext context,
            TestSingleplayerContext world,
            Subject subject,
            UUID id) {
        HeadFrame head = subject.head();
        Vec3 headAt =
                new Vec3(ANIMAL_X - head.forward(), GROUND_Y + head.up(), ANIMAL_Z + head.left());
        int normalFov = context.computeOnClient(client -> client.options.fov().get());
        context.runOnClient(client -> client.options.fov().set(HEAD_FOV));
        double distance = head.radius() / context.computeOnClient(Lens::of).tanHalfVertical();
        int maxWait = (int) Math.ceil(subject.clipSeconds() * TICKS_PER_SECOND) + 4 * BLEND_TICKS;
        try {
            for (HeadView view : HeadView.values()) {
                Vec3 eye = headAt.add(view.offsetX * distance, 0.0D, view.offsetZ * distance);
                moveCamera(context, world, eye, view.yaw);
                startClip(context, world, subject, id);
                awaitClipTime(context, id, subject.widestJawSeconds() - HOLD_LEAD_SECONDS, maxWait);
                holdClipAt(context, id, subject.widestJawSeconds());
                capture(
                        context,
                        id,
                        subject.species() + "_" + subject.clip() + "_head_" + view.suffix);
                context.runOnClient(client -> mainController(client, id).setAnimationSpeed(1.0D));
                stopClip(context, world, subject, id);
            }
        } finally {
            context.runOnClient(client -> client.options.fov().set(normalFov));
        }
    }

    /**
     * Holds the playing clip at {@code seconds}: the screenshot frames move the test's GeckoLib
     * clock on unevenly, so a waited-for time misses a short peak such as the spit's. The speed is
     * near zero, not zero: GeckoLib makes no new pose from a time step of zero.
     */
    private static void holdClipAt(ClientGameTestContext context, UUID id, double seconds) {
        context.runOnClient(client -> {
            AnimationController<Dinosaur> controller = mainController(client, id);
            controller.setAnimationSpeed(HOLD_SPEED);
            controller.setAnimationTime(seconds);
        });
        context.waitTicks(1);
    }

    /** The clip time that game tick {@code tick} after the clip's start shows in game. */
    private static double clipSeconds(int tick) {
        return Math.max(0, tick - BLEND_TICKS) / TICKS_PER_SECOND;
    }

    /**
     * Waits until the main controller has blended in and its clip time is within half a tick of
     * {@code seconds}, at most {@code maxTicks} ticks. The clip clock, not the tick count, sets the
     * pace: in the test each screenshot frame moves the GeckoLib clock on by about one more tick.
     */
    private static void awaitClipTime(
            ClientGameTestContext context, UUID id, double seconds, int maxTicks) {
        for (int waited = 0; waited < maxTicks; waited++) {
            boolean reached =
                    context.computeOnClient(client -> {
                        AnimationController<Dinosaur> controller = mainController(client, id);
                        return !controller.isTransitioning()
                                && controller.getCurrentAnimationTime()
                                        >= seconds - HALF_TICK_SECONDS;
                    });
            if (reached) {
                return;
            }
            context.waitTicks(1);
        }
        Constants.LOG.warn(
                "Ground truth: clip time {} s not reached in {} ticks", seconds, maxTicks);
    }

    private static void startClip(
            ClientGameTestContext context,
            TestSingleplayerContext world,
            Subject subject,
            UUID id) {
        Trigger trigger = subject.trigger();
        if (trigger.state != null) {
            world.getServer()
                    .runOnServer(server ->
                            DinoAnimationUtils.setAnimationState(
                                    requireAnimal(server.overworld(), id), trigger.state, true));
            context.waitFor(client -> trigger.clientStarted.test(requireAnimal(client.level, id)));
            return;
        }
        context.runOnClient(client -> {
            AnimationController<Dinosaur> controller = mainController(client, id);
            controller.triggerableAnim(
                    subject.clip(), RawAnimation.begin().thenPlay(subject.clip()));
            if (!controller.triggerAnimation(subject.clip())) {
                throw new IllegalStateException("Could not trigger " + subject.clip());
            }
        });
    }

    private static void stopClip(
            ClientGameTestContext context,
            TestSingleplayerContext world,
            Subject subject,
            UUID id) {
        Trigger trigger = subject.trigger();
        if (trigger.state != null) {
            world.getServer()
                    .runOnServer(server ->
                            DinoAnimationUtils.setAnimationState(
                                    requireAnimal(server.overworld(), id), trigger.state, false));
        } else {
            context.runOnClient(client -> mainController(client, id).stopTriggeredAnimation());
        }
        context.waitTicks(RESET_TICKS);
    }

    private static void requireClipPlaying(
            ClientGameTestContext context, Subject subject, UUID id) {
        String playing = context.computeOnClient(client -> clipName(mainController(client, id)));
        if (!subject.clip().equals(playing)) {
            throw new IllegalStateException(
                    subject.species() + " plays " + playing + ", not " + subject.clip());
        }
    }

    /** Waits, at most {@value #IDLE_WAIT_TICKS} ticks, until the main idle plays unblended. */
    private static void awaitMainIdle(ClientGameTestContext context, UUID id) {
        for (int waited = 0; waited < IDLE_WAIT_TICKS; waited++) {
            boolean mainIdle =
                    context.computeOnClient(client -> {
                        AnimationController<Dinosaur> controller = mainController(client, id);
                        return MAIN_IDLE.equals(clipName(controller))
                                && !controller.isTransitioning();
                    });
            if (mainIdle) {
                return;
            }
            context.waitTicks(1);
        }
        Constants.LOG.warn("Ground truth: no main idle within {} ticks", IDLE_WAIT_TICKS);
    }

    /** Captures a whole-animal view, after a check that the animal is in the camera's view. */
    private static void captureWhole(ClientGameTestContext context, UUID id, String name) {
        ClientGameTestScreenshots.requireEntityInView(context, id, "gt_" + name);
        capture(context, id, name);
    }

    /**
     * Captures {@code name} and logs the main controller's clip and clip time. A head close-up
     * calls it directly: its frustum may miss the hitbox, which ends behind the head.
     */
    private static void capture(ClientGameTestContext context, UUID id, String name) {
        String screenshot = "gt_" + name;
        ClientGameTestScreenshots.capture(context, screenshot);
        context.runOnClient(client -> {
            AnimationController<Dinosaur> controller = mainController(client, id);
            Constants.LOG.info(
                    "Ground truth {}: main clip {} at {} s, blending {}",
                    screenshot,
                    clipName(controller),
                    controller.getCurrentAnimationTime(),
                    controller.isTransitioning());
        });
    }

    private static void moveCamera(
            ClientGameTestContext context, TestSingleplayerContext world, Vec3 eye, float yaw) {
        TestServerConnection connection = world.getConnection();
        double eyeHeight =
                world.getServer()
                        .computeOnServer(server -> {
                            ServerPlayer player = connection.getServerPlayer();
                            player.getAbilities().flying = true;
                            player.onUpdateAbilities();
                            return player.getEyeY() - player.getY();
                        });
        world.getServer()
                .runCommand(
                        String.format(
                                Locale.ROOT,
                                "tp @p %.3f %.3f %.3f %.2f 0",
                                eye.x,
                                eye.y - eyeHeight,
                                eye.z,
                                yaw));
        connection.waitForClientboundPackets();
        connection.waitForChunksRender();
        context.waitTicks(CAMERA_SETTLE_TICKS);
    }

    private static void setHudHidden(ClientGameTestContext context, boolean hidden) {
        context.runOnClient(client -> {
            if (client.gui.hud.isHidden() != hidden) {
                client.gui.hud.toggle();
            }
        });
        context.waitTicks(1);
    }

    private static AnimationController<Dinosaur> mainController(Minecraft client, UUID id) {
        Dinosaur animal = requireAnimal(client.level, id);
        AnimatableManager<Dinosaur> manager =
                animal.getAnimatableInstanceCache().getManagerForId(animal.getId());
        AnimationController<Dinosaur> controller =
                manager.getAnimationControllers().get(MAIN_CONTROLLER);
        if (controller == null) {
            throw new IllegalStateException("No " + MAIN_CONTROLLER + " on " + id);
        }
        return controller;
    }

    private static String clipName(AnimationController<Dinosaur> controller) {
        RawAnimation raw = controller.getCurrentRawAnimation();
        return raw == null || raw.getStageCount() == 0
                ? "none"
                : raw.getAnimationStages().getFirst().animationName();
    }

    private static Dinosaur requireAnimal(Level level, UUID id) {
        if (!(level.getEntity(id) instanceof Dinosaur animal)) {
            throw new IllegalStateException("Missing ground-truth animal " + id);
        }
        return animal;
    }

    /** How a clip starts: a synced animation state the game sets, or a client GeckoLib trigger. */
    private enum Trigger {
        ROAR("roar", Dinosaur::isRoaring),
        DRINK("drink", Dinosaur::isDrinking),
        SPIT(null, animal -> true);

        private final @Nullable String state;
        private final Predicate<Dinosaur> clientStarted;

        Trigger(@Nullable String state, Predicate<Dinosaur> clientStarted) {
            this.state = state;
            this.clientStarted = clientStarted;
        }
    }

    /** Camera directions for the head close-ups; the animal faces -X. */
    private enum HeadView {
        SIDE("side", 0.0D, -1.0D, 0.0F),
        THREE_QUARTER("threequarter", -Math.sqrt(0.5D), -Math.sqrt(0.5D), -45.0F),
        FRONT("front", -1.0D, 0.0D, -90.0F);

        private final String suffix;
        private final double offsetX;
        private final double offsetZ;
        private final float yaw;

        HeadView(String suffix, double offsetX, double offsetZ, float yaw) {
            this.suffix = suffix;
            this.offsetX = offsetX;
            this.offsetZ = offsetZ;
            this.yaw = yaw;
        }
    }

    /** One animal and its clip; tick and second values come from the species' animation file. */
    private record Subject(
            Supplier<EntityType<? extends Dinosaur>> type,
            String species,
            String clip,
            Trigger trigger,
            int intervalTicks,
            double clipSeconds,
            double widestJawSeconds,
            HeadFrame head) {}

    /**
     * The head's centre at the widest jaw opening, ahead of, to the left of and above the feet, and
     * half the close-up frame height, in blocks for these adult default-gene animals. Measured from
     * the side and front screenshots of the first run.
     */
    private record HeadFrame(double forward, double left, double up, double radius) {}

    private record Size(double length, double height, double scale) {}

    /** Tangents of half the camera's field of view, from the FOV option and the window. */
    private record Lens(double tanHalfVertical, double tanHalfHorizontal) {
        static Lens of(Minecraft client) {
            double vertical = Math.tan(Math.toRadians(client.options.fov().get() / 2.0D));
            double aspect = (double) client.getWindow().getWidth() / client.getWindow().getHeight();
            return new Lens(vertical, vertical * aspect);
        }
    }
}
