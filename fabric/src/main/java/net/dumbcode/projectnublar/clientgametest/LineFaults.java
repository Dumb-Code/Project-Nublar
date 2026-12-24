package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;

/**
 * The faults of a scene that checks several lines of the 0.0.34 checklist. A failed check ends the
 * whole client run, so a scene notes each fault here, goes on, and throws once at its end. GameTest
 * thread only.
 */
final class LineFaults {
    private final List<String> faults = new ArrayList<>();

    /** Writes a measured value to the log, with the prefix that the readers of the run look for. */
    static void log(String line, String text) {
        Constants.LOG.info("[W34] {} {}", line, text);
    }

    /** Runs a part of the scene and notes how it failed; the parts after it still run. */
    void part(String line, Runnable part) {
        try {
            part.run();
            log(line, "part ended");
        } catch (RuntimeException | AssertionError failure) {
            // Fabric's waits report a timeout with an AssertionError. Any fault ends this part
            // only.
            Constants.LOG.error("[W34] {} FAILED", line, failure);
            this.faults.add(line + ": " + failure);
        }
    }

    /** Notes a fault when a check did not pass, and goes on. */
    void check(String line, boolean passed, String fault) {
        if (!passed) {
            Constants.LOG.error("[W34] {} FAILED: {}", line, fault);
            this.faults.add(line + ": " + fault);
        }
    }

    /**
     * Ends the scene.
     *
     * @throws IllegalStateException with every fault of the scene
     */
    void report() {
        if (!this.faults.isEmpty()) {
            throw new IllegalStateException(
                    this.faults.size() + " faults:\n" + String.join("\n", this.faults));
        }
    }
}
