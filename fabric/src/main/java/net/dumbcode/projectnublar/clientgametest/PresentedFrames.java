package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.concurrent.TimeUnit;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.client.renderer.detail.FrameCount;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

/**
 * The frames that the game itself shows, one after the other. A step runs at the end of the drawing
 * of each: the skin job of that frame is done by then, and its animals are drawn.
 *
 * <p>A picture of a test draws the world once more outside of the game's frame loop. The number of
 * the frame stands still in it, so it counts for nothing here.
 *
 * <p>Each wait ends after a number of frames, and after a time that is long enough for a machine
 * with no graphics card. GameTest thread only; the steps run on the client thread.
 */
final class PresentedFrames {
    private static final long LEAST_SECONDS = 180;
    private static final long MOST_SECONDS = 1200;

    /** Client thread only, as each field below. An event has no way to take a listener back. */
    private static boolean isRegistered;

    private static long lastNumber = Long.MIN_VALUE;
    private static @Nullable Watch running;

    private PresentedFrames() {
        throw new AssertionError("No instances");
    }

    /** A question that is asked at the end of a frame. Client thread. */
    @FunctionalInterface
    interface Check {
        /**
         * Answers for the frame that was just drawn.
         *
         * @param number the number of the frame ({@link FrameCount#now})
         */
        boolean test(Minecraft client, long number);
    }

    /** Work at the end of a frame. Client thread. */
    @FunctionalInterface
    interface Step {
        /**
         * Runs for the frame that was just drawn.
         *
         * @param number the number of the frame ({@link FrameCount#now})
         */
        void run(Minecraft client, long number);
    }

    /** Lets the game show some frames. */
    static void pass(ClientGameTestContext context, int frames) {
        each(context, frames, (client, number) -> {});
    }

    /** Runs a step at the end of each of the next frames. */
    static void each(ClientGameTestContext context, int frames, Step step) {
        int[] left = {frames};
        until(
                context,
                frames,
                "frame " + frames,
                (client, number) -> {
                    step.run(client, number);
                    return --left[0] == 0;
                });
    }

    /**
     * Waits for the first frame that passes a check. The log gets the number of frames and the time
     * of the longest one, for a person who looks for a hitch; no check reads a time.
     *
     * @param limit how many frames may pass
     * @param what what the frame must show, for the failure message
     * @return how many frames it took, the one that passed among them
     * @throws IllegalStateException if none of the frames passes the check
     */
    static int until(ClientGameTestContext context, int limit, String what, Check check) {
        require(limit > 0, "No frame to wait for: " + what);
        Watch watch = new Watch(limit, check);
        long seconds = Math.clamp(limit, LEAST_SECONDS, MOST_SECONDS);
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        context.runOnClient(client -> start(watch));
        try {
            while (!context.computeOnClient(client -> watch.isOver())) {
                require(
                        System.nanoTime() < end,
                        watch.seen + " frames in " + seconds + " s: " + what);
                context.waitTick();
            }
        } finally {
            context.runOnClient(client -> running = null);
        }
        if (watch.failure != null) {
            throw new IllegalStateException("In a frame: " + what, watch.failure);
        }
        require(watch.hasPassed, "Not in " + limit + " frames: " + what);
        Constants.LOG.info(
                "Playtest: {} frames, the longest {} ms: {}",
                watch.seen,
                TimeUnit.NANOSECONDS.toMillis(watch.longestNanos),
                what);
        return watch.seen;
    }

    private static void start(Watch watch) {
        if (!isRegistered) {
            LevelRenderEvents.END_MAIN.register(level -> atEnd(Minecraft.getInstance()));
            isRegistered = true;
        }
        require(running == null, "Another wait for frames is running");
        lastNumber = FrameCount.now();
        running = watch;
    }

    private static void atEnd(Minecraft client) {
        long number = FrameCount.now();
        Watch watch = running;
        if (watch == null || number == lastNumber || watch.isOver()) {
            return;
        }
        lastNumber = number;
        watch.ask(client, number);
    }

    /** One wait. */
    private static final class Watch {
        private final int limit;
        private final Check check;
        private int seen;
        private long lastNanos = System.nanoTime();
        private long longestNanos;
        private boolean hasPassed;
        private @Nullable RuntimeException failure;

        private Watch(int limit, Check check) {
            this.limit = limit;
            this.check = check;
        }

        private boolean isOver() {
            return this.hasPassed || this.failure != null || this.seen >= this.limit;
        }

        /** Keeps a failure for the GameTest thread: here it would end the game. */
        private void ask(Minecraft client, long number) {
            this.seen++;
            long now = System.nanoTime();
            this.longestNanos = Math.max(this.longestNanos, now - this.lastNanos);
            this.lastNanos = now;
            try {
                this.hasPassed = this.check.test(client, number);
            } catch (RuntimeException exception) {
                this.failure = exception;
            }
        }
    }
}
