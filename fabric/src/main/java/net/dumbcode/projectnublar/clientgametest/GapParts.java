package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;

/**
 * The parts of a scene that fills a gap of the 0.0.34 checklist. The parts do not depend on each
 * other: a part that fails does not stop the next one, and {@link #finish} throws once for all.
 * GameTest thread only.
 */
final class GapParts {
    private static final String PREFIX = "[W34] ";

    private final String scene;
    private final List<String> failures = new ArrayList<>();
    private final List<Throwable> causes = new ArrayList<>();
    private int count;

    GapParts(String scene) {
        this.scene = scene;
    }

    /** Runs one part and keeps its failure. */
    void run(String line, Runnable part) {
        this.count++;
        try {
            part.run();
            log(line, "part passed");
        } catch (RuntimeException | AssertionError failure) {
            // Fabric's waits throw an AssertionError. This is the border between two parts.
            Constants.LOG.error("{}{} part FAILED", PREFIX, line, failure);
            this.failures.add(line + ": " + failure.getMessage());
            this.causes.add(failure);
        }
    }

    /**
     * Ends the scene.
     *
     * @throws IllegalStateException when a part failed or no part ran
     */
    void finish() {
        if (this.count > 0 && this.failures.isEmpty()) {
            return;
        }
        var all =
                new IllegalStateException(
                        "%s: %d of %d parts failed%n%s"
                                .formatted(
                                        this.scene,
                                        this.failures.size(),
                                        this.count,
                                        String.join("\n", this.failures)));
        this.causes.forEach(all::addSuppressed);
        throw all;
    }

    /** Writes a measured value of a checklist line to the log. */
    static void log(String line, String message) {
        Constants.LOG.info("{}{} {}", PREFIX, line, message);
    }
}
