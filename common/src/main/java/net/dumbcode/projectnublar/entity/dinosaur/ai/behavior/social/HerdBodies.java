package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.Arrays;
import java.util.UUID;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;

/**
 * The bodies of the loaded members of one herd in one tick: its part of the snapshot of the level
 * ({@link LevelBodies}), in the order of its ranks, the leader first. For the questions in which
 * two herds must not mix: the rank, the travel order and the gathering of the leader. How near two
 * bodies come to each other asks {@link LevelBodies}, which knows the animals of every herd.
 *
 * <p>The herd keeps one instance ({@link DinoGroup#bodies}), and {@link LevelBodies#partOf} fills
 * it at the first question of a tick. The server thread only.
 */
final class HerdBodies {
    /** Masks look this many ticks ahead (spec: "within 10 ticks"). */
    static final int PREDICT_TICKS = 10;

    /** A body that moves at least this many blocks per tick counts as walking. */
    static final double WALKING_SPEED = 0.01D;

    private static final int FIRST_SIZE = 8;

    private long tick = Long.MIN_VALUE;
    private int count;
    private Body[] bodies = new Body[FIRST_SIZE];
    private int[] ranks = new int[FIRST_SIZE];

    /** Returns the game time for which this part was filled. */
    long tick() {
        return this.tick;
    }

    int count() {
        return this.count;
    }

    /** Empties the part for the bodies of a new tick. */
    void begin(long now) {
        Arrays.fill(this.bodies, 0, this.count, null);
        this.tick = now;
        this.count = 0;
    }

    /**
     * Adds a member behind each one that goes before it.
     *
     * @param rank 0 for the leader, then the place in the travel order ({@link DinoGroup#rank}); of
     *     two equal ranks the lower id goes first
     */
    void add(Body body, int rank) {
        if (this.count == this.bodies.length) {
            this.bodies = Arrays.copyOf(this.bodies, this.count * 2);
            this.ranks = Arrays.copyOf(this.ranks, this.count * 2);
        }
        int place = this.count++;
        while (place > 0 && goesBefore(body, rank, place - 1)) {
            this.bodies[place] = this.bodies[place - 1];
            this.ranks[place] = this.ranks[place - 1];
            place--;
        }
        this.bodies[place] = body;
        this.ranks[place] = rank;
    }

    private boolean goesBefore(Body body, int rank, int place) {
        return rank != this.ranks[place]
                ? rank < this.ranks[place]
                : body.id().compareTo(this.bodies[place].id()) < 0;
    }

    /** Returns the place of a member in the order of the ranks, or -1. */
    int indexOf(UUID id) {
        for (int i = 0; i < this.count; i++) {
            if (this.bodies[i].id().equals(id)) {
                return i;
            }
        }
        return -1;
    }

    UUID id(int i) {
        return this.bodies[i].id();
    }

    double x(int i) {
        return this.bodies[i].x();
    }

    double z(int i) {
        return this.bodies[i].z();
    }

    /**
     * Playtest 4 fix P12b, fix round 1: whether a standing member answers a make-way ask ({@code
     * HerdMoveControl.askToMakeWay}). A member that is up always answers. A resting member answers
     * only a herd leader, and gets up for it: the leader walks a vanilla path that cannot go round
     * the body, and the guard holds it at speed 0, so without this it would wait for the whole
     * rest. A follower goes round a resting member (or waits, then walks a fallback path) instead.
     * A member that still sits down (the ~69-tick sit phase of {@code Rest}) answers nobody: the
     * leader's wait is bounded by that phase.
     *
     * @param sitting the member is in its sit-down phase
     * @param resting the member rests (lies down, after the sit-down phase)
     * @param askedByLeader the walker that asks is the leader of the member's own herd
     */
    static boolean answersMakeWay(boolean sitting, boolean resting, boolean askedByLeader) {
        return !sitting && (!resting || askedByLeader);
    }
}
