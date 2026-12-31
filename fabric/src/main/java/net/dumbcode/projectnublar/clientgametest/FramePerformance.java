package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordingFile;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.GraphicsPreset;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector.CustomGeometryRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Times the frames of a client test and logs one line per stage, which starts with "Performance:".
 * It only logs. No number here passes or fails a test: they depend on the computer and on what else
 * runs on it. It names nothing of the baked skins, and the mod has no timing code for it.
 *
 * <p>Each time has four values over the frames of the stage: the median, the value that 95 % and
 * the one that 99 % of the frames do not pass, and the longest. The frame has a fifth, the mean of
 * the slowest 1 % of the frames: it shows how bad the stutters are, not only where they start.
 *
 * <ul>
 *   <li><b>frame</b>: from one picture to the next one. It is the whole loop of the client thread:
 *       a client tick when one is due, the extraction, the drawing and the hand-over to the screen.
 *       Two things are taken out of it: the work of the test itself, and the <b>wait</b>. A client
 *       test runs at most one tick in a frame, and in a frame with a tick the client waits for the
 *       server's tick and for the test. This wait is a number of its own in the line, and the step
 *       of the animated block textures is in it. A frame limit would be a wait too: {@link
 *       #fixedSettings} switches it off, with V-Sync and the lower limit of an idle player, and the
 *       line has a warning when a frame had a limit.
 *   <li><b>fps</b>: the pictures in a second of the game itself. It runs 20 client ticks in a
 *       second at any rate, and a slow one runs several in one frame, which a test does not. So the
 *       ticks take 20 times the mean tick of each second, and the frames share the rest: {@code
 *       (1000 - 20 x mean tick) / mean of (frame - tick)}, in milliseconds. 0 stands for a computer
 *       that cannot run the ticks alone in time.
 *   <li><b>client tick</b>: the part of the frame that a client tick takes, over the frames that
 *       had one, and how many those are.
 *   <li><b>before the screen</b>: the part of the frame from the start of the extraction to the
 *       hand-over of the picture. What is missing to the whole frame, but for the tick, is the wait
 *       for the graphics card and its driver. A frame in which it is short is held up by the
 *       processor.
 *   <li><b>dinosaurs</b>: the part of the frame that the render thread spends in the renderer of
 *       the animals: to ask whether each is in view, to extract its state, to submit it and to
 *       write its vertices. What the graphics card or its driver does with them is not in it.
 *       Without a graphics card that work runs on other threads of the processor, and shows only in
 *       the frame. The clock itself adds less than 1 microsecond per pass.
 *   <li><b>skin job</b>: the calls of the method that the test gives to {@link #timeCalls}, one in
 *       each frame. The game makes them; the recorder of the JDK only takes their times.
 *   <li><b>animals, passes and vertices</b>: what one frame draws of the animals. The passes are
 *       the median of the frames, the vertices those at the end of the stage.
 *   <li><b>heap</b>: the Java heap in use after a full collection at the end of the stage, of the
 *       client and the server together.
 * </ul>
 *
 * <p>GameTest thread only, but for the checks, which run on the client thread.
 */
final class FramePerformance implements AutoCloseable {
    private static final int UNLIMITED = 260;
    private static final int DISTANCE_CHUNKS = 12;

    /** The end of the sliders of the render and the simulation distance. */
    private static final int MOST_CHUNKS = 32;

    private static final long LONGEST_STAGE_MINUTES = 40;
    private static final int BYTES_PER_MB = 1 << 20;

    /** The event of the JDK's Flight Recorder for one call of a method. */
    private static final String CALL = "jdk.MethodTrace";

    private static final String RECORDING = "f24_frame_calls.jfr";

    /** The events have no way to leave them, so they are entered once. Client thread only. */
    private static boolean isRegistered;

    private static @Nullable FramePerformance running;

    private final ClientGameTestContext context;
    private final EntityRenderDispatcher dispatcher;
    private final Map<EntityType<?>, EntityRenderer<?, ?>> renderersBefore;

    // Of the present frame. Client thread only.
    private long resumedNanos;
    private long tasksNanos;
    private long tickNanos;
    private long tickedNanos;
    private long extractNanos;
    private long submitNanos;
    private long drawNanos;
    private int passes;
    private int drawnAnimals;
    private long kinds;

    /** Whether the present frame began in the middle: it does not count. */
    private boolean isCut;

    private long kindsBefore;
    private int sameFrames;
    private @Nullable Recording calls;
    private @Nullable Stage stage;
    private @Nullable Check check;
    private @Nullable Throwable failure;

    private FramePerformance(
            ClientGameTestContext context, Minecraft client, List<EntityType<?>> animals) {
        this.context = context;
        this.dispatcher = client.getEntityRenderDispatcher();
        this.renderersBefore = Renderers.of(this.dispatcher);
        Map<EntityType<?>, EntityRenderer<?, ?>> timed = new HashMap<>(this.renderersBefore);
        var rendering =
                new EntityRendererProvider.Context(
                        this.dispatcher,
                        null,
                        null,
                        null,
                        client.getResourceManager(),
                        null,
                        null,
                        client.getAtlasManager(),
                        client.font,
                        null);
        for (EntityType<?> type : animals) {
            timed.computeIfPresent(
                    type, (_, renderer) -> new TimedRenderer<>(this, rendering, renderer));
        }
        Renderers.set(this.dispatcher, timed);
    }

    /** Asks something after a frame. Its time does not count. */
    @FunctionalInterface
    interface Check {
        /**
         * Returns whether the stage is over.
         *
         * @param client the client
         * @param frames the frames of this stage so far, this one included
         */
        boolean isOver(Minecraft client, int frames);
    }

    /**
     * Starts to time the renderers of some animals. The resources must not load again before the
     * end.
     *
     * @param animals the types whose drawing counts as that of the dinosaurs
     */
    static FramePerformance start(ClientGameTestContext context, List<EntityType<?>> animals) {
        return context.computeOnClient(client -> {
            require(running == null, "The frames are timed already");
            if (!isRegistered) {
                isRegistered = true;
                LevelRenderEvents.END_MAIN.register(_ -> onFrame(Minecraft.getInstance()));
                ClientTickEvents.START_CLIENT_TICK.register(_ -> onTick());
                ClientTickEvents.END_CLIENT_TICK.register(_ -> onTicked());
            }
            running = new FramePerformance(context, client, animals);
            return running;
        });
    }

    @Override
    public void close() {
        this.context.runOnClient(_ -> {
            running = null;
            Renderers.set(this.dispatcher, this.renderersBefore);
            if (this.calls != null) {
                this.calls.close();
            }
        });
    }

    // The settings.

    /**
     * Sets the client settings of {@code docs/performance-baseline.md} that make no frame wait:
     * V-Sync off, no frame limit, and none for an idle player.
     */
    static Restore fixedSettings(ClientGameTestContext context) {
        return context.computeOnClient(client -> {
            var options = client.options;
            Runnable vsync = kept(options.enableVsync());
            Runnable limit = kept(options.framerateLimit());
            Runnable idle = kept(options.inactivityFpsLimit());
            options.enableVsync().set(false);
            options.framerateLimit().set(UNLIMITED);
            options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
            return () ->
                    context.runOnClient(_ -> List.of(vsync, limit, idle).forEach(Runnable::run));
        });
    }

    /**
     * Sets a graphics preset, and then the render and the simulation distance of {@code
     * docs/performance-baseline.md}, 12 chunks each, which the presets have otherwise. Wait for the
     * chunks after it with {@link #awaitChunks}.
     *
     * <p>It also tells the server, as the options screen does when it closes. An option alone does
     * not: the server would go on with the distance that the player joined with, which is 5 chunks
     * in a client test. It sends no chunk and no animal beyond that.
     *
     * @param preset the preset, or null for the graphics that the client test has
     */
    static Restore graphics(ClientGameTestContext context, @Nullable GraphicsPreset preset) {
        return graphics(context, preset, DISTANCE_CHUNKS);
    }

    /** As {@link #graphics(ClientGameTestContext, GraphicsPreset)}, with another distance. */
    static Restore graphics(
            ClientGameTestContext context, @Nullable GraphicsPreset preset, int chunks) {
        return context.computeOnClient(client -> {
            var options = client.options;
            List<Runnable> before =
                    List.of(
                            kept(options.biomeBlendRadius()),
                            kept(options.renderDistance()),
                            kept(options.prioritizeChunkUpdates()),
                            kept(options.simulationDistance()),
                            kept(options.ambientOcclusion()),
                            kept(options.cloudStatus()),
                            kept(options.particles()),
                            kept(options.mipmapLevels()),
                            kept(options.entityShadows()),
                            kept(options.entityDistanceScaling()),
                            kept(options.menuBackgroundBlurriness()),
                            kept(options.cloudRange()),
                            kept(options.cutoutLeaves()),
                            kept(options.improvedTransparency()),
                            kept(options.weatherRadius()),
                            kept(options.maxAnisotropyBit()),
                            kept(options.textureFiltering()));
            if (preset != null) {
                options.applyGraphicsPreset(preset);
            }
            options.renderDistance().set(chunks);
            options.simulationDistance().set(DISTANCE_CHUNKS);
            options.broadcastOptions();
            return () ->
                    context.runOnClient(_ -> {
                        before.forEach(Runnable::run);
                        options.broadcastOptions();
                    });
        });
    }

    /**
     * Sets every graphics option to the most that the options screen offers: the Fabulous preset,
     * and each slider at its end, with 32 chunks of render and of simulation distance. Wait for the
     * chunks after it with {@link #awaitChunks}.
     */
    static Restore mostGraphics(ClientGameTestContext context) {
        Restore before = graphics(context, GraphicsPreset.FABULOUS);
        context.runOnClient(client -> {
            var options = client.options;
            options.renderDistance().set(MOST_CHUNKS);
            options.simulationDistance().set(MOST_CHUNKS);
            options.biomeBlendRadius().set(7);
            options.mipmapLevels().set(4);
            options.maxAnisotropyBit().set(3);
            options.entityDistanceScaling().set(5.0);
            options.cloudRange().set(128);
            options.weatherRadius().set(10);
            options.menuBackgroundBlurriness().set(10);
            options.improvedTransparency().set(true);
            options.broadcastOptions();
        });
        return before;
    }

    /**
     * Waits until the client has every chunk of the render distance that is set, and has built the
     * ones in view. Fabric's own wait for the download wants a square of chunks, but the server
     * sends a round area.
     */
    static void awaitChunks(
            ClientGameTestContext context, TestSingleplayerContext world, int timeoutTicks) {
        var connection = world.getConnection();
        int distance = context.computeOnClient(client -> client.options.renderDistance().get());
        ChunkWait wait = new ChunkWait(distance);
        world.getServer().waitFor(_ -> wait.isOver(connection.getServerPlayer()), timeoutTicks);
        connection.waitForClientboundPackets();
        connection.waitForChunksRender(false, timeoutTicks);
        int chunks =
                context.computeOnClient(
                        client -> client.level.getChunkSource().getLoadedChunksCount());
        Constants.LOG.info("Playtest: the client has {} chunks", chunks);
    }

    /**
     * Waits for all chunks round the place of a player to be sent. It breaks off with the state of
     * the wait when the server gets no further for a minute. Server thread only.
     *
     * <p>When a player crosses the border of a chunk and comes back within a few ticks, the
     * outermost chunks can stay away until he has gone farther. Nobody sees them, so the wait ends
     * without them after a few seconds.
     */
    private static final class ChunkWait {
        private static final int STALLED_TICKS = 1200;
        private static final int EDGE_TICKS = 100;

        /** The chunks at the edge: the outermost ones of the distance, and the ring round it. */
        private static final int EDGE_CHUNKS = 2;

        private final int distance;
        private int fewestMissing = Integer.MAX_VALUE;
        private int ticksWithNoGain;

        private ChunkWait(int distance) {
            this.distance = distance;
        }

        private boolean isOver(ServerPlayer player) {
            int[] missing = {0, 0};
            boolean[] isNearMissing = {false};
            ChunkPos middle = player.chunkPosition();
            boolean isInPlace =
                    player.getChunkTrackingView() instanceof ChunkTrackingView.Positioned view
                            && view.viewDistance() == this.distance
                            && view.center().equals(player.chunkPosition());
            var chunks = player.level().getChunkSource().chunkMap;
            player.getChunkTrackingView()
                    .forEach(place -> {
                        long key = place.pack();
                        boolean isReady = chunks.getChunkToSend(key) != null;
                        boolean isPending = player.connection.chunkSender.isPending(key);
                        missing[0] += isReady ? 0 : 1;
                        missing[1] += isPending ? 1 : 0;
                        isNearMissing[0] |=
                                (!isReady || isPending)
                                        && middle.getChessboardDistance(place)
                                                <= this.distance - EDGE_CHUNKS;
                    });
            int allMissing = missing[0] + missing[1];
            if (isInPlace && allMissing == 0) {
                return true;
            }
            this.ticksWithNoGain = allMissing < this.fewestMissing ? 0 : this.ticksWithNoGain + 1;
            this.fewestMissing = Math.min(this.fewestMissing, allMissing);
            if (isInPlace && !isNearMissing[0] && this.ticksWithNoGain >= EDGE_TICKS) {
                Constants.LOG.info("Playtest: {} chunks at the edge stay away", allMissing);
                return true;
            }
            require(
                    this.ticksWithNoGain < STALLED_TICKS,
                    "The chunks do not come: %d not ready, %d not sent, view %s, %d chunks wanted, player in chunk %s, rides %s"
                            .formatted(
                                    missing[0],
                                    missing[1],
                                    player.getChunkTrackingView(),
                                    this.distance,
                                    player.chunkPosition(),
                                    player.getVehicle()));
            return false;
        }
    }

    private static <T> Runnable kept(OptionInstance<T> option) {
        T before = option.get();
        return () -> option.set(before);
    }

    /**
     * Logs the settings that are in force, with the window and the computer.
     *
     * @param what what they are the settings of
     */
    static void logSettings(ClientGameTestContext context, String what) {
        context.runOnClient(client -> {
            var options = client.options;
            var window = client.getWindow();
            Constants.LOG.info(
                    "Performance: settings of {}: window {} x {}, GUI scale {}; {} processors, Java"
                            + " heap up to {} MB; V-Sync {}, frame limit {} (260 is none), limit when"
                            + " idle: {}; render distance {}, simulation distance {}, entity distance"
                            + " {}; clouds {} to {} chunks, smooth light {}, entity shadows {}, biome"
                            + " blend {}, improved transparency {}, anisotropy bit {}, mipmaps {}, texture"
                            + " filter {}; the mipmaps are those of the option, and the block textures"
                            + " do not follow it: they keep the mipmaps that they loaded with; no"
                            + " shader pack, no optimization mod",
                    what,
                    window.getWidth(),
                    window.getHeight(),
                    window.getGuiScale(),
                    Runtime.getRuntime().availableProcessors(),
                    Runtime.getRuntime().maxMemory() / BYTES_PER_MB,
                    options.enableVsync().get() ? "on" : "off",
                    client.getFramerateLimitTracker().getFramerateLimit(),
                    options.inactivityFpsLimit().get().getSerializedName(),
                    options.renderDistance().get(),
                    options.simulationDistance().get(),
                    options.entityDistanceScaling().get(),
                    options.cloudStatus().get(),
                    options.cloudRange().get(),
                    options.ambientOcclusion().get(),
                    options.entityShadows().get(),
                    options.biomeBlendRadius().get(),
                    options.improvedTransparency().get(),
                    options.maxAnisotropyBit().get(),
                    options.mipmapLevels().get(),
                    options.textureFiltering().get());
        });
    }

    // The stages.

    /**
     * Times each call that the game itself makes of a method, in every stage until the end. The
     * Flight Recorder puts its clock into the method, so the test calls nothing and the mod needs
     * no code for it.
     *
     * @param owner the class of the method
     * @param method its name; the game calls it once in each frame
     */
    void timeCalls(Class<?> owner, String method) {
        this.context.runOnClient(_ -> {
            require(this.calls == null, "The calls of a method are timed already");
            this.calls = new Recording();
            this.calls
                    .enable(CALL)
                    .with("filter", owner.getName() + "::" + method)
                    .withoutThreshold()
                    .withoutStackTrace();
            this.calls.start();
        });
    }

    /**
     * Returns the times of the last calls, one for each frame of a stage that ends now; fewer when
     * the recorder did not see them all.
     */
    private static long[] lastCalls(Recording calls, Path file, int frames) {
        try {
            calls.dump(file);
            long[] nanos =
                    RecordingFile.readAllEvents(file).stream()
                            .filter(event -> event.getEventType().getName().equals(CALL))
                            .sorted(Comparator.comparing(RecordedEvent::getStartTime))
                            .mapToLong(event -> event.getDuration().toNanos())
                            .toArray();
            return Arrays.copyOfRange(nanos, Math.max(0, nanos.length - frames), nanos.length);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot record the calls in " + file, exception);
        }
    }

    /** Starts a stage with the next frame. */
    void begin(String name) {
        this.context.runOnClient(_ -> {
            require(this.stage == null, "A stage is still running");
            this.stage = new Stage(name);
            this.isCut = true;
            resume();
        });
    }

    /** Lets the stage run until a check says that it is over. */
    void until(Check over) {
        this.context.runOnClient(_ -> this.check = over);
        long end = System.nanoTime() + TimeUnit.MINUTES.toNanos(LONGEST_STAGE_MINUTES);
        while (this.context.computeOnClient(_ -> this.check != null && this.failure == null)) {
            require(System.nanoTime() < end, "A stage took " + LONGEST_STAGE_MINUTES + " minutes");
            this.context.waitTick();
        }
        this.context.runOnClient(_ -> {
            if (this.failure != null) {
                throw new IllegalStateException("A stage failed", this.failure);
            }
        });
    }

    /** A snapshot of one stage. The test owns the sorted copy after the stage ends. */
    static final class FrameSample {
        private final long[] nanos;
        final int ticked;
        final int lowestLimit;

        private FrameSample(Stage stage) {
            this.nanos = Stage.sorted(stage.whole, stage.frames);
            this.ticked = stage.ticked;
            this.lowestLimit = stage.lowestLimit;
        }

        int count() {
            return this.nanos.length;
        }

        long nanos(int index) {
            return this.nanos[index];
        }

        long p99Nanos() {
            return nanos(Stage.place(99, count()));
        }

        double slowestMeanNanos() {
            return Stage.slowestMean(this.nanos);
        }

        boolean hasFrameLimit() {
            return this.lowestLimit < UNLIMITED;
        }
    }

    /** Ends a stage and takes both the frame times and the tick count on the client thread. */
    FrameSample finishFrameNanos() {
        return this.context.computeOnClient(_ -> {
            Stage ended = this.stage;
            this.stage = null;
            require(ended != null && ended.frames > 0, "No stage ran");
            return new FrameSample(ended);
        });
    }

    /** Ends the stage with no line. */
    void drop() {
        this.context.runOnClient(_ -> this.stage = null);
    }

    /**
     * Ends the stage and logs its line.
     *
     * @param more what the caller knows of the stage, or an empty text; asked on the client thread
     */
    void end(Supplier<String> more) {
        this.context.runOnClient(client -> {
            Stage ended = this.stage;
            this.stage = null;
            require(ended != null && ended.frames > 0, "No stage ran");
            long vertices = verticesOf(client);
            System.gc();
            long heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();
            long[] jobs =
                    this.calls == null
                            ? null
                            : lastCalls(
                                    this.calls,
                                    client.gameDirectory.toPath().resolve(RECORDING),
                                    ended.frames);
            ended.log(vertices, heap, jobs, more.get());
        });
    }

    /**
     * Times a view in which nothing changes any more. First it waits for {@code warmUp} frames in a
     * row that draw the same passes with the same textures.
     *
     * @param warmUp frames before the first timed one
     * @param frames the timed frames
     * @param animals how many of the timed animals each frame must draw
     * @param more what the caller knows of the stage, or an empty text; asked on the client thread
     */
    void settled(String name, int warmUp, int frames, int animals, Supplier<String> more) {
        warmUp(name, warmUp);
        begin(name);
        until((_, count) -> count >= frames);
        this.context.runOnClient(_ ->
                require(
                        this.stage.fewestAnimals == animals && this.stage.mostAnimals == animals,
                        "%s: the frames draw %d to %d animals, not %d"
                                .formatted(
                                        name,
                                        this.stage.fewestAnimals,
                                        this.stage.mostAnimals,
                                        animals)));
        end(more);
    }

    /**
     * Times a view in which the animals move, so that no two frames need to draw the same passes.
     *
     * @param over says when there are enough frames
     * @param fewest how many of the timed animals each frame must draw at least
     */
    void moving(String name, Check over, int fewest, Supplier<String> more) {
        begin(name);
        until(over);
        this.context.runOnClient(_ ->
                require(
                        this.stage.fewestAnimals >= fewest,
                        "%s: a frame draws only %d animals, not %d"
                                .formatted(name, this.stage.fewestAnimals, fewest)));
        end(more);
    }

    /**
     * Waits for some frames in a row that draw the same passes with the same textures, and logs
     * nothing. Java compiles the code of the drawing in the first of them, so they are slower.
     *
     * @param frames how many frames
     */
    void warmUp(String name, int frames) {
        begin(name);
        this.context.runOnClient(_ -> this.sameFrames = 0);
        until((_, _) -> this.sameFrames >= frames);
        drop();
    }

    /** Counts the vertices of every dinosaur of the level: each stage has all in view. */
    private static long verticesOf(Minecraft client) {
        long vertices = 0;
        for (Entity entity : client.level.entitiesForRendering()) {
            if (entity instanceof Dinosaur) {
                vertices += DrawnAnimal.of(client, entity).vertices();
            }
        }
        return vertices;
    }

    // The frames. Client thread only.

    private static void onFrame(Minecraft client) {
        FramePerformance timer = running;
        if (timer != null && timer.stage != null && timer.failure == null) {
            timer.endFrame(client, System.nanoTime());
        }
    }

    private void endFrame(Minecraft client, long now) {
        if (this.isCut) {
            this.isCut = false;
            resume();
            return;
        }
        long wait = this.tickNanos > this.tasksNanos ? this.tickNanos - this.tasksNanos : 0;
        this.stage.addTick(this.tickedNanos);
        // The game knows it at the end of a frame, so it is that of the frame before.
        this.stage.beforeScreen[this.stage.frames % this.stage.beforeScreen.length] =
                client.getFrameTimeNs();
        this.stage.add(
                now - this.resumedNanos - wait,
                wait,
                new long[] {this.extractNanos, this.submitNanos, this.drawNanos},
                this.passes,
                this.drawnAnimals,
                client.getFramerateLimitTracker().getFramerateLimit());
        this.sameFrames = this.kinds == this.kindsBefore ? this.sameFrames + 1 : 0;
        this.kindsBefore = this.kinds;
        try {
            if (this.check != null && this.check.isOver(client, this.stage.frames)) {
                this.check = null;
            }
        } catch (RuntimeException | AssertionError thrown) {
            this.failure = thrown;
        }
        resume();
    }

    /** Starts the clock of the next frame. */
    private void resume() {
        this.extractNanos = 0;
        this.submitNanos = 0;
        this.drawNanos = 0;
        this.passes = 0;
        this.drawnAnimals = 0;
        this.kinds = 0;
        this.tickNanos = 0;
        this.tickedNanos = 0;
        this.tasksNanos = Long.MAX_VALUE;
        // The client runs its tasks, then waits for the server and the test, then ticks.
        Minecraft.getInstance().schedule(() -> this.tasksNanos = System.nanoTime());
        this.resumedNanos = System.nanoTime();
    }

    private static void onTick() {
        if (running != null) {
            running.tickNanos = System.nanoTime();
        }
    }

    private static void onTicked() {
        // The timer can start in the middle of a tick.
        if (running != null && running.tickNanos > 0) {
            running.tickedNanos = System.nanoTime() - running.tickNanos;
        }
    }

    /** The frames of one stage. Client thread only. */
    private static final class Stage {
        private static final int FIRST_ROOM = 1024;

        private static final int TICKS_PER_SECOND = 20;

        private final String name;
        private long[] whole = new long[FIRST_ROOM];
        private long[] waits = new long[FIRST_ROOM];
        private long[] ticks = new long[FIRST_ROOM];

        /** Of the last frames only: enough for its median. */
        private final long[] beforeScreen = new long[FIRST_ROOM];

        private long[] animals = new long[FIRST_ROOM];
        private long[] passes = new long[FIRST_ROOM];
        private final long[] parts = new long[3];
        private int frames;

        /** How many frames had a client tick: so many values has {@link #ticks}. */
        private int ticked;

        private int fewestAnimals = Integer.MAX_VALUE;
        private int mostAnimals;
        private int lowestLimit = Integer.MAX_VALUE;

        Stage(String name) {
            this.name = name;
        }

        /** Adds the time of the client tick of a frame, or nothing for 0. */
        void addTick(long nanos) {
            if (nanos > 0) {
                if (this.ticked == this.ticks.length) {
                    this.ticks = Arrays.copyOf(this.ticks, 2 * this.ticked);
                }
                this.ticks[this.ticked++] = nanos;
            }
        }

        void add(
                long frame,
                long wait,
                long[] ofAnimals,
                int passCount,
                int animalCount,
                int limit) {
            if (this.frames == this.whole.length) {
                int room = 2 * this.frames;
                this.whole = Arrays.copyOf(this.whole, room);
                this.waits = Arrays.copyOf(this.waits, room);
                this.animals = Arrays.copyOf(this.animals, room);
                this.passes = Arrays.copyOf(this.passes, room);
            }
            this.whole[this.frames] = frame;
            this.waits[this.frames] = wait;
            for (int part = 0; part < ofAnimals.length; part++) {
                this.animals[this.frames] += ofAnimals[part];
                this.parts[part] += ofAnimals[part];
            }
            this.passes[this.frames] = passCount;
            this.fewestAnimals = Math.min(this.fewestAnimals, animalCount);
            this.mostAnimals = Math.max(this.mostAnimals, animalCount);
            this.lowestLimit = Math.min(this.lowestLimit, limit);
            this.frames++;
        }

        /**
         * Logs the line of the stage.
         *
         * @param jobs the times of the calls of {@link #timeCalls}, or null when none are timed
         */
        void log(long vertices, long heap, long @Nullable [] jobs, String more) {
            var line = new StringBuilder(this.name);
            line.append(": ").append(this.frames).append(" frames; ms as median / 95 % / 99 % /");
            line.append(" longest: frame ").append(times(this.whole, this.frames));
            line.append(String.format(Locale.ROOT, " (%.1f fps)", framesPerSecond()));
            line.append(
                    String.format(
                            Locale.ROOT,
                            ", slowest 1 %% mean %.3f",
                            slowestMean(sorted(this.whole, this.frames)) / 1e6));
            line.append(", with no wait of ").append(times(this.waits, this.frames));
            line.append("; a client tick in ").append(this.ticked).append(" frames");
            if (this.ticked > 0) {
                line.append(" of ").append(times(this.ticks, this.ticked));
            }
            line.append("; before the screen ")
                    .append(
                            times(
                                    this.beforeScreen,
                                    Math.min(this.frames, this.beforeScreen.length)));
            long drawn = sorted(this.passes, this.frames)[this.frames / 2];
            if (drawn > 0) {
                line.append("; dinosaurs ").append(times(this.animals, this.frames));
                line.append(
                        String.format(
                                Locale.ROOT,
                                " (mean: extract %.3f, submit %.3f, vertices %.3f)",
                                mean(0),
                                mean(1),
                                mean(2)));
            }
            if (jobs != null) {
                line.append("; skin job ");
                line.append(jobs.length == 0 ? "not seen" : times(jobs, jobs.length));
                if (jobs.length < this.frames) {
                    line.append(" (seen in ").append(jobs.length).append(" frames only)");
                }
            }
            line.append("; ").append(this.mostAnimals).append(" animals, ");
            line.append(drawn).append(" passes and ");
            line.append(vertices)
                    .append(" vertices in a frame; heap ")
                    .append(heap / BYTES_PER_MB)
                    .append(" MB");
            if (!more.isEmpty()) {
                line.append("; ").append(more);
            }
            if (this.lowestLimit < UNLIMITED) {
                line.append("; WARNING: a frame limit of ").append(this.lowestLimit);
            }
            Constants.LOG.info("Performance: {}", line);
        }

        /** By the formula in the comment of the class. */
        private double framesPerSecond() {
            double ticks = milliseconds(Arrays.stream(this.ticks, 0, this.ticked).sum());
            double all = milliseconds(Arrays.stream(this.whole, 0, this.frames).sum());
            double tick = this.ticked > 0 ? ticks / this.ticked : 0;
            double left = Math.max(0, 1000 - TICKS_PER_SECOND * tick);
            return left * this.frames / (all - ticks);
        }

        private double mean(int part) {
            return milliseconds(this.parts[part]) / this.frames;
        }

        private static String times(long[] nanos, int count) {
            long[] sorted = sorted(nanos, count);
            return String.format(
                    Locale.ROOT,
                    "%.3f / %.3f / %.3f / %.3f",
                    milliseconds(sorted[count / 2]),
                    milliseconds(sorted[place(95, count)]),
                    milliseconds(sorted[place(99, count)]),
                    milliseconds(sorted[count - 1]));
        }

        /** The place of the value that a percent of the values do not pass. */
        private static int place(int percent, int count) {
            return Math.max(0, (int) Math.ceil(count * percent / 100.0) - 1);
        }

        /** The mean of the slowest 1 % of the sorted times, of one time at least. */
        private static double slowestMean(long[] sorted) {
            int slowest = Math.ceilDiv(sorted.length, 100);
            return Arrays.stream(sorted, sorted.length - slowest, sorted.length)
                    .average()
                    .orElse(0);
        }

        private static long[] sorted(long[] values, int count) {
            long[] sorted = Arrays.copyOf(values, count);
            Arrays.sort(sorted);
            return sorted;
        }

        private static double milliseconds(long nanos) {
            return nanos / 1e6;
        }
    }

    /** The renderers of the game by entity type, which have no public way in. */
    private static final class Renderers {
        private static final Field FIELD = field();

        private Renderers() {
            throw new AssertionError("No instances");
        }

        private static Field field() {
            try {
                Field field = EntityRenderDispatcher.class.getDeclaredField("renderers");
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException missing) {
                throw new IllegalStateException("The game has no map of renderers", missing);
            }
        }

        @SuppressWarnings("unchecked") // The type of the field.
        static Map<EntityType<?>, EntityRenderer<?, ?>> of(EntityRenderDispatcher dispatcher) {
            try {
                return (Map<EntityType<?>, EntityRenderer<?, ?>>) FIELD.get(dispatcher);
            } catch (IllegalAccessException refused) {
                throw new IllegalStateException(refused);
            }
        }

        static void set(
                EntityRenderDispatcher dispatcher,
                Map<EntityType<?>, EntityRenderer<?, ?>> renderers) {
            try {
                FIELD.set(dispatcher, renderers);
            } catch (IllegalAccessException refused) {
                throw new IllegalStateException(refused);
            }
        }
    }

    /** Hands each call of the game on to the renderer of an animal, and takes the time. */
    private static final class TimedRenderer<T extends Entity, S extends EntityRenderState>
            extends EntityRenderer<T, S> {
        private static final Method FINALIZE = finalizeMethod();

        private final FramePerformance timer;
        private final EntityRenderer<T, S> renderer;

        TimedRenderer(
                FramePerformance timer,
                EntityRendererProvider.Context context,
                EntityRenderer<T, S> renderer) {
            super(context);
            this.timer = timer;
            this.renderer = renderer;
        }

        /** The method is protected, and that of another object. */
        private static Method finalizeMethod() {
            try {
                Method method =
                        EntityRenderer.class.getDeclaredMethod(
                                "finalizeRenderState", Entity.class, EntityRenderState.class);
                method.setAccessible(true);
                return method;
            } catch (NoSuchMethodException missing) {
                throw new IllegalStateException("A renderer has another last step", missing);
            }
        }

        @Override
        public boolean shouldRender(T entity, Frustum culler, double x, double y, double z) {
            long start = System.nanoTime();
            boolean isInView = this.renderer.shouldRender(entity, culler, x, y, z);
            this.timer.extractNanos += System.nanoTime() - start;
            return isInView;
        }

        /**
         * GeckoLib's renderers answer null here. In the game they make the state in {@code
         * createRenderState(entity, partialTicks)}, which a test cannot override: for a living
         * animal a new {@link LivingEntityRenderState}, and then the same two steps as vanilla's
         * method, which calls this one.
         */
        @Override
        @SuppressWarnings("unchecked") // The state type of every renderer that answers null.
        public S createRenderState() {
            S state = this.renderer.createRenderState();
            return state == null ? (S) new LivingEntityRenderState() : state;
        }

        @Override
        public void extractRenderState(T entity, S state, float partialTicks) {
            this.timer.drawnAnimals++;
            long start = System.nanoTime();
            this.renderer.extractRenderState(entity, state, partialTicks);
            this.timer.extractNanos += System.nanoTime() - start;
        }

        @Override
        protected void finalizeRenderState(T entity, S state) {
            long start = System.nanoTime();
            invoke(FINALIZE, this.renderer, entity, state);
            this.timer.extractNanos += System.nanoTime() - start;
        }

        @Override
        public Vec3 getRenderOffset(S state) {
            return this.renderer.getRenderOffset(state);
        }

        @Override
        public void submit(
                S state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            long start = System.nanoTime();
            this.renderer.submit(state, pose, timed(SubmitNodeCollector.class, collector), camera);
            this.timer.submitNanos += System.nanoTime() - start;
        }

        /** Returns the same collector, but one that takes the time of each vertex writer. */
        private <C extends OrderedSubmitNodeCollector> C timed(Class<C> type, C collector) {
            return type.cast(
                    Proxy.newProxyInstance(
                            type.getClassLoader(),
                            new Class<?>[] {type},
                            (_, method, arguments) -> {
                                if (method.getName().equals("submitCustomGeometry")) {
                                    count(arguments);
                                }
                                Object result = invoke(method, collector, arguments);
                                return result instanceof OrderedSubmitNodeCollector ordered
                                        ? timed(OrderedSubmitNodeCollector.class, ordered)
                                        : result;
                            }));
        }

        /** The arguments are the pose, the render type and what writes the vertices. */
        private void count(Object[] arguments) {
            this.timer.passes++;
            // A sum, so the order of the animals does not matter. The game keeps one object for
            // each render type.
            this.timer.kinds += System.identityHashCode(arguments[1]);
            CustomGeometryRenderer writer = (CustomGeometryRenderer) arguments[2];
            arguments[2] =
                    (CustomGeometryRenderer)
                            (pose, buffer) -> {
                                long start = System.nanoTime();
                                writer.render(pose, buffer);
                                this.timer.drawNanos += System.nanoTime() - start;
                            };
        }

        private static Object invoke(Method method, Object target, Object... arguments) {
            try {
                return method.invoke(target, arguments);
            } catch (IllegalAccessException refused) {
                throw new IllegalStateException(refused);
            } catch (InvocationTargetException thrown) {
                throw new IllegalStateException(method.getName() + " failed", thrown.getCause());
            }
        }
    }
}
