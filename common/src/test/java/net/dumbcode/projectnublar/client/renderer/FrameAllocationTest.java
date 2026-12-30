package net.dumbcode.projectnublar.client.renderer;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.geckolib.cache.model.BakedGeoModel;
import com.geckolib.cache.model.GeoBone;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.sun.management.ThreadMXBean;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.model.GlowRig;
import net.dumbcode.projectnublar.client.renderer.bake.DrawnSkin;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.minecraft.TracingExecutor;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Util;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The objects that the mod makes while the bodies of a herd are posed and drawn: none, on any
 * thread, once the storage is as big as the herd. The JDK counts the bytes that each thread
 * allocates. What GeckoLib makes for a clip is not in it, and neither is what the executor makes
 * for a call.
 */
class FrameAllocationTest {
    private static final int HERD = 100;

    /** So many frames warm up, and so many are one measured round. */
    private static final int FRAMES = 200;

    /** The most rounds, until one of them has nothing of the JVM in it ({@link #leastOf}). */
    private static final int ROUNDS = 5;

    /** The animals of a whole herd that go to the worker before the first draw: 16 full batches. */
    private static final int BEFORE_THE_DRAWS = 96;

    private static final int LIGHT = 0x00F000F0;
    private static final int OVERLAY = OverlayTexture.NO_OVERLAY;
    private static final int COLOUR = 0xFF123456;

    private static final ThreadMXBean THREADS = (ThreadMXBean) ManagementFactory.getThreadMXBean();

    private final Worker worker = new Worker();
    private final List<Animal> herd = new ArrayList<>();
    private final PosedBody[] bodies = new PosedBody[HERD];

    /** Where the bodies are drawn to. Its memory is used again in each frame. */
    private BufferBuilder buffer;

    private final ByteBufferBuilder memory = new ByteBufferBuilder(1024);
    private DrawnBones bones;
    private ThroatBones throats;

    /** One object poses every animal of a model, as in the renderer. */
    private final PosedBody.Poser poser = this::pose;

    private final FarPose farPose = new FarPose(this::bend);
    private final AtomicInteger poses = new AtomicInteger();

    /** What the renderer gives to the body of an animal. */
    private record Animal(RenderPassInfo<LivingEntityRenderState> pass, DrawnSkin drawn) {}

    @BeforeEach
    void makeTheHerd() throws IOException {
        BakedGeoModel model = new GlowRig().shippedModel("gallimimus");
        this.bones = DrawnBones.ofAnimal(model, new CubeMeshes());
        this.throats = ThroatBones.of(model);
        for (int i = 0; i < HERD; i++) {
            PoseStack place = new PoseStack();
            place.translate(i, 64, -5);
            var pass = MaskedPassTest.passOf(model, _ -> {}, place);
            DrawnSkin skin = new DrawnSkin();
            pass.renderState().addGeckolibData(FarPose.DRAWN, skin);
            this.herd.add(new Animal(pass, skin));
        }
    }

    @AfterEach
    void giveTheThreadsBack() {
        FrameCount.next();
        PosedBody.executor = Util.backgroundExecutor();
        this.worker.close();
        this.memory.close();
    }

    @Test
    void aFrameOfAHundredAnimalsAllocatesNothingOnTheRenderThread() {
        warmUp(HERD);

        long made = leastOf(() -> bytesOfFrames(HERD));

        Constants.LOG.info(
                "{} frames of {} animals: {} bytes on the render thread, without the {} bytes of"
                        + " each call of execute",
                FRAMES,
                HERD,
                made,
                this.worker.inExecute / this.worker.calls);
        assertEquals(0, made, "bytes in " + FRAMES + " frames");
    }

    @Test
    void theRunOfABatchAllocatesNothingOnItsWorker() {
        warmUp(HERD);

        long made = leastOf(this::bytesOfRuns);

        Constants.LOG.info("{} frames of {} animals: {} bytes in the runs", FRAMES, HERD, made);
        assertEquals(0, made, "bytes in " + FRAMES + " frames");
    }

    @Test
    void aGrowingHerdAllocatesOnlyWhileItGrows() {
        int half = HERD / 2;
        warmUp(half);
        assertEquals(0, leastOf(() -> bytesOfFrames(half)), "half of the herd");

        assertTrue(growTo(HERD) > 0, "the new animals need bodies");
        assertEquals(0, leastOf(() -> bytesOfFrames(HERD)), "the whole herd");
        assertEquals(0, leastOf(() -> bytesOfFrames(half)), "a herd that shrinks");
        assertEquals(0, leastOf(() -> bytesOfFrames(HERD)), "and one that comes back");
    }

    /**
     * Returns the bytes of the best round. The JVM makes objects of its own in some rounds, as when
     * its compiler looks up a class. What the code makes is there in each round.
     */
    private static long leastOf(LongSupplier round) {
        long least = Long.MAX_VALUE;
        for (int i = 0; i < ROUNDS && least > 0; i++) {
            least = Math.min(least, round.getAsLong());
        }
        return least;
    }

    private void warmUp(int size) {
        growTo(size);
        bytesOfFrames(size);
    }

    /**
     * Draws a frame while the worker is as late as it can be. The frame then needs every batch at
     * once, so no later one of this size needs more.
     *
     * @return the bytes of the render thread
     */
    private long growTo(int size) {
        // With room for all, so that the list itself makes nothing in the frame.
        List<Runnable> late = new ArrayList<>(size);
        PosedBody.executor = late::add;
        long made = bytesOfFrame(size);
        late.forEach(Runnable::run);
        PosedBody.executor = this.worker;
        return made;
    }

    private long bytesOfFrames(int size) {
        long made = 0;
        for (int frame = 0; frame < FRAMES; frame++) {
            made += bytesOfFrame(size);
        }
        return made;
    }

    /** Returns the bytes of a frame on this thread, without those of the executor. */
    private long bytesOfFrame(int size) {
        beginFrame(size);
        long executor = this.worker.onRender;
        long before = THREADS.getCurrentThreadAllocatedBytes();
        submit(size);
        draw(size);
        long made = THREADS.getCurrentThreadAllocatedBytes() - before;
        endFrame();
        return made - (this.worker.onRender - executor);
    }

    /**
     * Returns the bytes of a round on the worker, inside its runs. The draws begin when the worker
     * is done, so it does all the work that it was given.
     */
    private long bytesOfRuns() {
        this.worker.inRuns.set(0);
        for (int frame = 0; frame < FRAMES; frame++) {
            beginFrame(HERD);
            this.poses.set(0);
            submit(HERD);
            this.worker.awaitRuns();
            assertEquals(BEFORE_THE_DRAWS, this.poses.get());
            draw(HERD);
            endFrame();
        }
        return this.worker.inRuns.get();
    }

    /** Each second animal takes a new pose from its clips. The others hold their last one. */
    private void beginFrame(int size) {
        for (int i = 0; i < size; i++) {
            this.herd.get(i).drawn.posesIn(FrameCount.now(), DrawnSkin.View.GOES_ON, i % 2 == 0);
        }
        this.buffer =
                new BufferBuilder(this.memory, PrimitiveTopology.QUADS, DefaultVertexFormat.ENTITY);
    }

    private void submit(int size) {
        for (int i = 0; i < size; i++) {
            Animal animal = this.herd.get(i);
            PosedBody body =
                    PosedBody.of(
                            this.bones,
                            animal.pass,
                            this.poser,
                            animal.drawn,
                            LIGHT,
                            OVERLAY,
                            COLOUR);
            body.start();
            this.bodies[i] = body;
        }
    }

    private void draw(int size) {
        for (int i = 0; i < size; i++) {
            this.bodies[i].draw(null, this.buffer, LIGHT, OVERLAY, COLOUR);
        }
        FrameCount.next();
    }

    /** A batch whose run is not over cannot be used again, so the next frame would make one. */
    private void endFrame() {
        this.memory.build().close();
        this.worker.awaitRuns();
    }

    /** What the renderer does with the bones of an animal. */
    private void pose(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots) {
        this.poses.incrementAndGet();
        this.farPose.pose(pass, this.bones.all(), snapshots);
        this.throats.sway(snapshots, 1.5, 1);
        // An open mouth, so that the skins of the cheeks are drawn too.
        snapshots.get("jawLower1").orElseThrow().setRotX(-0.6F);
    }

    /** Stands for the clips: what GeckoLib makes for them is its own. */
    private void bend(RenderPassInfo<LivingEntityRenderState> pass, BoneSnapshots snapshots) {
        List<GeoBone> all = this.bones.all();
        for (int i = 0; i < all.size(); i++) {
            snapshots
                    .get(all.get(i))
                    .setRotation(0.1F, -0.2F, 0.05F)
                    .setTranslation(0.5F, 1, -0.25F)
                    .setScale(1, 1.1F, 1);
        }
    }

    /** The executor of the game, with one thread. It counts the bytes on both sides of it. */
    private static final class Worker implements Executor, AutoCloseable {
        private final TracingExecutor executor =
                new TracingExecutor(
                        new ForkJoinPool(
                                1, ForkJoinPool.defaultForkJoinWorkerThreadFactory, null, true));

        /** What the runs made on the thread of the worker. */
        private final AtomicLong inRuns = new AtomicLong();

        private final Semaphore ended = new Semaphore(0);
        private int running;

        /** What {@link #execute} made: the object that counts a run, and {@link #inExecute}. */
        private long onRender;

        /** What the executor of the game made on the render thread, in how many calls. */
        private long inExecute;

        private int calls;

        @Override
        public void execute(Runnable batch) {
            long before = THREADS.getCurrentThreadAllocatedBytes();
            Runnable counted = () -> run(batch);
            long counting = THREADS.getCurrentThreadAllocatedBytes();
            this.executor.execute(counted);
            long after = THREADS.getCurrentThreadAllocatedBytes();
            this.onRender += after - before;
            this.inExecute += after - counting;
            this.calls++;
            this.running++;
        }

        private void run(Runnable batch) {
            long before = THREADS.getCurrentThreadAllocatedBytes();
            batch.run();
            this.inRuns.addAndGet(THREADS.getCurrentThreadAllocatedBytes() - before);
            this.ended.release();
        }

        private void awaitRuns() {
            int runs = this.running;
            this.running = 0;
            assertTrue(assertDoesNotThrow(() -> this.ended.tryAcquire(runs, 60, TimeUnit.SECONDS)));
        }

        @Override
        public void close() {
            this.executor.service().close();
        }
    }
}
