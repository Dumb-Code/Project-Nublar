package net.dumbcode.projectnublar.clientgametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The poses that the game drew since the last look, in the order of drawing. Client thread only.
 */
final class PoseLog {
    private final List<BonePose> poses = new ArrayList<>();
    private boolean isOn;

    /** Forgets the old poses and starts to keep new ones. */
    void start() {
        this.poses.clear();
        this.isOn = true;
    }

    /** Forgets the poses and keeps no more. */
    void stop() {
        this.poses.clear();
        this.isOn = false;
    }

    /** Returns whether a pose is wanted now. */
    boolean isOn() {
        return this.isOn;
    }

    /** Keeps a pose. */
    void add(BonePose pose) {
        this.poses.add(pose);
    }

    /** Returns every pose since the last look, in the order of drawing. */
    List<BonePose> takeAll() {
        List<BonePose> all = List.copyOf(this.poses);
        this.poses.clear();
        return all;
    }

    /** Returns the last pose since the last look, or nothing when the game drew none. */
    Optional<BonePose> takeLast() {
        Optional<BonePose> last =
                this.poses.isEmpty() ? Optional.empty() : Optional.of(this.poses.getLast());
        this.poses.clear();
        return last;
    }
}
