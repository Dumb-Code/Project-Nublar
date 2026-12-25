package net.dumbcode.projectnublar.client.renderer.detail;

import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import it.unimi.dsi.fastutil.objects.ReferenceSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Counts how often animals are drawn, for a look at the render cost. An animal that is drawn more
 * than once in a frame (its shadow pass, a second view) counts as one first and some repeated
 * submissions. It only counts: it reads and changes no render setting. Render thread only.
 */
public final class RenderCounts {
    /** The length of one capture, in frames (start value). */
    private static final int FRAMES_PER_LINE = 600;

    private static final Logger LOG = LoggerFactory.getLogger("Project Nublar");

    /** What {@link #count} got in the present frame already, by identity. */
    private static final ReferenceSet<Object> drawn = new ReferenceOpenHashSet<>();

    private static boolean counting;
    private static long firstFrame;
    private static long presentFrame;
    private static long firstSubmissions;
    private static long repeatedSubmissions;

    private RenderCounts() {
        throw new AssertionError();
    }

    /**
     * Counts one submission of an animal. Each 600 frames it logs the counts and starts again; the
     * line comes with the first submission after those frames.
     *
     * @param frame the number of the present frame
     * @param animal an object that belongs to this animal alone. Not its entity id: the animals of
     *     all carcasses and screens have the id -1
     * @param on if the counts are switched on; {@code false} drops a capture that has begun
     */
    public static void count(long frame, Object animal, boolean on) {
        if (!on) {
            if (counting) {
                counting = false;
                drawn.clear();
            }
            return;
        }
        if (!counting) {
            counting = true;
            startCapture(frame);
        } else if (frame - firstFrame >= FRAMES_PER_LINE) {
            LOG.info(
                    "Animals drawn in {} frames: {} first submissions, {} repeated submissions",
                    frame - firstFrame,
                    firstSubmissions,
                    repeatedSubmissions);
            startCapture(frame);
        }

        if (frame != presentFrame) {
            presentFrame = frame;
            drawn.clear();
        }
        if (drawn.add(animal)) {
            firstSubmissions++;
        } else {
            repeatedSubmissions++;
        }
    }

    private static void startCapture(long frame) {
        firstFrame = frame;
        presentFrame = frame;
        firstSubmissions = 0;
        repeatedSubmissions = 0;
        drawn.clear();
    }
}
