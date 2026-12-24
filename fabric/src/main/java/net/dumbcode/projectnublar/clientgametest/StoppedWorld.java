package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.animation.AnimationController;
import com.geckolib.animation.RawAnimation;
import com.geckolib.animation.object.PlayState;
import com.geckolib.constant.DataTickets;
import com.geckolib.renderer.base.GeoRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.clientgametest.PlacedEggLookClientGameTest.EggScene;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.TickRateManager;

/**
 * A world whose ticks stand still until {@link #close}, and run only when the test asks. A picture
 * takes one or two ticks of the game, so in a world that runs, frames with a picture between them
 * are not one tick apart. Here they are. GameTest thread only.
 *
 * <p>The clips need help. The game draws a stopped world with the partial tick 1, and GeckoLib
 * 5.5.8 does not move a clip in such a frame ({@code AnimationController.checkControllerState}).
 * Only the few frames between the tick of a step and the next client tick have another partial
 * tick, which follows the real clock. So this class ends the step before those frames, and then
 * moves the clips itself by one tick for each tick of the world. Each frame of the game then shows
 * the same moment of the clip, on a whole tick.
 */
final class StoppedWorld implements AutoCloseable {
    private static final int TIMEOUT_TICKS = 200;

    /** The partial tick with which the game draws a stopped world. */
    private static final float STILL = 1;

    /**
     * The clips go through a tick in ten parts, as in a game with many frames: a controller plays a
     * whole frame at the speed that it had before it, so one long frame would leave a blend too
     * fast. The last part is nearly a whole tick, because GeckoLib moves no clip at 1.
     */
    private static final float[] PARTS = {
        0.1F, 0.2F, 0.3F, 0.4F, 0.5F, 0.6F, 0.7F, 0.8F, 0.9F, 0.999F
    };

    /** The poses that {@link #stepInParts} gives for a tick. */
    static final int PARTS_IN_TICK = PARTS.length;

    private static final double CLIP_TICK_TOLERANCE = 0.02;
    private static final double TICKS_PER_SECOND = 20;

    /** Client thread only. The game's events keep a listener for ever, so there is one for all. */
    private static boolean isStopped;

    static {
        ClientTickEvents.END_CLIENT_TICK.register(StoppedWorld::endStep);
    }

    private final ClientGameTestContext context;
    private final TestSingleplayerContext world;

    /**
     * Stops the ticks and waits until the client's game time is the server's. When that fails, the
     * world runs again, so the next part of the scene does not start in a stopped one.
     */
    StoppedWorld(ClientGameTestContext context, TestSingleplayerContext world) {
        this.context = context;
        this.world = world;
        try {
            context.runOnClient(_ -> isStopped = true);
            world.getServer().runCommand("tick freeze");
            awaitStill(context);
            awaitClock();
        } catch (RuntimeException | AssertionError failure) {
            run();
            throw failure;
        }
    }

    /**
     * Ends the last tick of a step at once, not at the start of the next client tick. Without it a
     * later frame of the same tick can have a smaller partial tick, and the clips go back: there
     * GeckoLib 5.5.8 takes the wrong key for one frame ({@code
     * AnimationPoint.findKeyframePointReverse}).
     */
    private static void endStep(Minecraft client) {
        if (!isStopped || client.level == null) {
            return;
        }
        TickRateManager ticks = client.level.tickRateManager();
        if (ticks.isFrozen() && !ticks.isSteppingForward()) {
            ticks.tick();
        }
        // The game tells its timer only after the next frame.
        if (!ticks.runsNormally() && client.getDeltaTracker() instanceof DeltaTracker.Timer timer) {
            timer.updateFrozenState(true);
        }
    }

    /**
     * Waits until the client has run every tick of a step and draws a stopped world again. Before
     * that, the partial tick is a part of the real clock, so a value read now and a picture made
     * after it can show two different ticks.
     */
    static void awaitStill(ClientGameTestContext context) {
        context.waitFor(
                client -> {
                    TickRateManager ticks = client.level.tickRateManager();
                    return ticks.isFrozen()
                            && !ticks.isSteppingForward()
                            && !ticks.runsNormally()
                            && client.getDeltaTracker().getGameTimeDeltaPartialTick(false) == STILL;
                },
                TIMEOUT_TICKS);
    }

    /** Runs ticks and waits until the client's animal and its clips have gone through each. */
    void step(int ticks, UUID animal) {
        for (int tick = 0; tick < ticks; tick++) {
            step(animal);
            this.context.runOnClient(client -> playClips(frames(client, animal), _ -> {}));
        }
    }

    /**
     * Runs one tick as {@link #step(int, UUID)} does and returns the pose of each part of it. So a
     * snap shows that a whole tick mixes with the motion of the clip.
     *
     * @param bones the running log of the animal's species
     */
    List<BonePose> stepInParts(UUID animal, PoseLog bones) {
        step(animal);
        return this.context.computeOnClient(client -> {
            List<BonePose> poses = new ArrayList<>();
            var camera = client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState;
            playClips(
                    frames(client, animal),
                    state -> {
                        client.getEntityRenderDispatcher()
                                .submit(
                                        state,
                                        camera,
                                        0,
                                        0,
                                        0,
                                        new PoseStack(),
                                        new SubmitNodeStorage());
                        poses.add(bones.takeLast().orElseThrow());
                    });
            return poses;
        });
    }

    /**
     * Runs one tick as {@link #step(int, UUID)} does, and stops after the first tenth of it.
     *
     * @param pause runs while the clips stand there; it may make a picture
     */
    void stepWithPause(UUID animal, Runnable pause) {
        step(animal);
        this.context.runOnClient(client -> {
            var frames = frames(client, animal);
            frames.read(STILL);
            frames.read(PARTS[0]);
        });
        pause.run();
        this.context.runOnClient(client -> {
            // The frames of the pause set the clock of the clips to the whole tick, so the nine
            // tenths that are left count from 0 again and end at 0.9, not at the last part.
            var frames = frames(client, animal);
            frames.read(STILL);
            for (int part = 0; part < PARTS.length - 1; part++) {
                frames.read(PARTS[part]);
            }
        });
    }

    /** Runs one tick and requires that the client's animal lived through it, and only it. */
    private void step(UUID animal) {
        int target = age(animal) + 1;
        step();
        require(age(animal) == target, "The client's animal is " + age(animal) + " ticks old");
    }

    private static FrameReader<EntityRenderState> frames(Minecraft client, UUID animal) {
        Dinosaur drawn = EggScene.dinosaur(client.level, animal);
        return partialTick -> client.getEntityRenderDispatcher().extractEntity(drawn, partialTick);
    }

    /** Runs ticks and waits until the clips of the client's block have gone through each. */
    void step(int ticks, BlockPos block) {
        for (int tick = 0; tick < ticks; tick++) {
            step();
            this.context.runOnClient(client ->
                    playClips(
                            partialTick ->
                                    client.getBlockEntityRenderDispatcher()
                                            .tryExtractRenderState(
                                                    client.level.getBlockEntity(block),
                                                    partialTick,
                                                    null,
                                                    true),
                            _ -> {}));
        }
    }

    /** Runs one tick and waits until the game has drawn a frame of it. */
    void step() {
        var server = this.world.getServer();
        long target = server.computeOnServer(s -> s.overworld().getGameTime()) + 1;
        server.runCommand("tick step 1");
        server.waitFor(s -> s.overworld().getGameTime() >= target, TIMEOUT_TICKS);
        this.world.getConnection().waitForClientboundPackets();
        awaitStill(this.context);
        awaitClock();
        this.context.waitTick();
    }

    /**
     * Moves the clips on by one tick, as a running game does in its frames.
     *
     * @param extract makes the render state of a partial tick, which moves the clips
     * @param look gets the state of each part of the tick
     * @param <S> the type of the render state
     * @throws IllegalStateException when a clip that plays on goes by another time than one tick
     */
    private static <S extends GeoRenderState> void playClips(
            FrameReader<S> extract, Consumer<S> look) {
        // This starts a new clip and moves none.
        GeoRenderState still = Objects.requireNonNull(extract.read(STILL), "Nothing is drawn");
        AnimatableManager<?> manager =
                Objects.requireNonNull(
                        still.getGeckolibData(DataTickets.ANIMATABLE_MANAGER), "No clips");
        List<ClipTime> before = new ArrayList<>();
        manager.getAnimationControllers()
                .values()
                .forEach(controller -> before.add(ClipTime.of(controller)));
        for (float part : PARTS) {
            look.accept(extract.read(part));
        }
        before.forEach(ClipTime::requireOneTick);
    }

    private int age(UUID animal) {
        return this.context.computeOnClient(client -> {
            require(client.level.getEntity(animal) instanceof Dinosaur, "No animal " + animal);
            return client.level.getEntity(animal).tickCount;
        });
    }

    private void awaitClock() {
        long now =
                this.world
                        .getServer()
                        .computeOnServer(server -> {
                            server.forceGameTimeSynchronization();
                            return server.overworld().getGameTime();
                        });
        this.context.waitFor(client -> client.level.getGameTime() == now);
    }

    /** Lets the ticks run again, without a wait for the client. */
    private void run() {
        this.context.runOnClient(_ -> isStopped = false);
        this.world.getServer().runCommand("tick unfreeze");
    }

    @Override
    public void close() {
        run();
        this.context.waitFor(client -> !client.level.tickRateManager().isFrozen());
    }

    /**
     * Makes the render state of a frame.
     *
     * @param <S> the type of the state
     */
    @FunctionalInterface
    private interface FrameReader<S extends GeoRenderState> {
        /** Returns the state at a partial tick. */
        S read(float partialTick);
    }

    /**
     * Where a controller was before a tick.
     *
     * @param controller the controller
     * @param clip what it played
     * @param seconds its place on its timeline; below 0 when it stands before or after the clip
     * @param speed how fast it plays
     * @param isBlend whether it blended into the clip, which has another speed than the clip
     */
    private record ClipTime(
            AnimationController<?> controller,
            RawAnimation clip,
            double seconds,
            double speed,
            boolean isBlend) {
        static ClipTime of(AnimationController<?> controller) {
            return new ClipTime(
                    controller,
                    controller.getCurrentRawAnimation(),
                    controller.getCurrentTimelineTime(),
                    controller.getAnimationSpeed(),
                    controller.isTransitioning());
        }

        void requireOneTick() {
            double now = this.controller.getCurrentTimelineTime();
            var timeline = this.controller.getTimeline();
            boolean isPlayingOn =
                    this.clip != null
                            && !this.isBlend
                            && this.clip == this.controller.getCurrentRawAnimation()
                            && this.controller.getPlayState() == PlayState.CONTINUE
                            && this.seconds >= 0;
            // A loop goes back to its start, and the end of a clip cuts its last tick short.
            if (!isPlayingOn
                    || timeline == null
                    || now < this.seconds
                    || now >= timeline.lastAnimationEndTime()) {
                return;
            }
            double ticks = (now - this.seconds) * TICKS_PER_SECOND;
            require(
                    Math.abs(ticks - this.speed) <= CLIP_TICK_TOLERANCE * Math.max(1, this.speed),
                    "The clip of %s went on by %.3f ticks at speed %.3f in one tick"
                            .formatted(this.controller.getName(), ticks, this.speed));
        }
    }
}
