package net.dumbcode.projectnublar.client.renderer.detail;

/**
 * The number of the frame that the game draws now. The skin bake, the frame skip and the render
 * counts share it, so an animal of the world and one on a screen have the same number in one frame.
 * Render thread only.
 */
public final class FrameCount {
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
        frame++;
    }
}
