package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;

/**
 * The independent parts of one playtest scene. A failed part does not stop the next one: {@link
 * #finish} throws once, with the message of each part that failed. GameTest thread only.
 */
final class SceneParts {
    private final String scene;
    private final List<String> messages = new ArrayList<>();
    private final List<Throwable> causes = new ArrayList<>();
    private int count;

    SceneParts(String scene) {
        this.scene = scene;
    }

    /** Runs one part. A failure goes to the log at once and into the report of the scene. */
    void run(String name, Runnable part) {
        count++;
        try {
            part.run();
            Constants.LOG.info("[F18] {} part {} passed", scene, name);
        } catch (RuntimeException | AssertionError failure) {
            // Fabric's waits throw AssertionError. This is the boundary between two parts.
            Constants.LOG.error("[F18] {} part {} FAILED", scene, name, failure);
            messages.add(name + ": " + failure.getMessage());
            causes.add(failure);
        }
    }

    /**
     * Ends the scene.
     *
     * @throws IllegalStateException when a part failed or none ran
     */
    void finish() {
        if (count > 0 && messages.isEmpty()) {
            return;
        }
        var all =
                new IllegalStateException(
                        scene
                                + ": "
                                + messages.size()
                                + " of "
                                + count
                                + " parts failed\n"
                                + String.join("\n", messages));
        causes.forEach(all::addSuppressed);
        throw all;
    }
}
