package net.dumbcode.projectnublar.client.renderer.detail;

import java.util.ArrayList;
import java.util.List;

/**
 * The number of the frame that the game draws now. The skin bake, the frame skip and the render
 * counts share it, so an animal of the world and one on a screen have the same number in one frame.
 * Render thread only.
 */
public final class FrameCount {
    /** What ends with each frame. It is filled when the classes load, and never empties. */
    private static final List<Runnable> ENDS = new ArrayList<>();

    private static long frame;

    private FrameCount() {
        throw new AssertionError();
    }

    /** Returns the number of the present frame. */
    public static long now() {
        return frame;
    }

    /** Starts the next frame. Call it once per presented frame, before the level is extracted. */
    public static void next() {
        // By index: an iterator would be an object in each frame.
        for (int i = 0; i < ENDS.size(); i++) {
            ENDS.get(i).run();
        }
        frame++;
    }

    /**
     * Runs a task at the end of each frame, when everything of the frame is drawn.
     *
     * @param task the task; it runs until the game ends, so add it once, when a class loads
     */
    public static void atEnd(Runnable task) {
        ENDS.add(task);
    }
}
