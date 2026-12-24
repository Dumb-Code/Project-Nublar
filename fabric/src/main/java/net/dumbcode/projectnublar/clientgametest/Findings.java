package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;

/**
 * What is wrong in the parts of one scene, kept until its end, so that one run gives every picture
 * and every fault. Call {@link #report} last.
 */
final class Findings {
    private final String line;
    private final List<String> all = new ArrayList<>();

    /**
     * Starts with no finding.
     *
     * @param line the checklist line or lines for the log
     */
    Findings(String line) {
        this.line = line;
    }

    /** Keeps the finding when the check does not hold. */
    void check(boolean holds, String finding) {
        if (!holds) {
            Constants.LOG.error("[F18] {} finding: {}", line, finding);
            all.add(finding);
        }
    }

    /** Runs a part of the scene and keeps the failure that would end the scene. */
    void collect(String part, Runnable step) {
        try {
            step.run();
        } catch (IllegalStateException | AssertionError failure) {
            // The waits of the GameTest API end in an AssertionError.
            Constants.LOG.error("[F18] {} finding: {} stopped", line, part, failure);
            all.add(part + " stopped: " + failure.getMessage());
        }
    }

    /**
     * Fails when there is a finding.
     *
     * @throws IllegalStateException with every finding
     */
    void report() {
        Constants.LOG.info("[F18] {}: {} findings", line, all.size());
        require(all.isEmpty(), line + ", " + all.size() + " findings: " + String.join("; ", all));
    }
}
