package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import org.jetbrains.annotations.Nullable;

/**
 * Who belongs to a herd and who leads it: the members, the capacity, the leader, and the leaders
 * that lost the lead and still have to be settled. Part of {@link DinoGroup}, which holds the
 * contract of each call. It works on UUIDs only and asks a {@link DinoGroup.Roster} which members
 * are present and how dominant they are.
 *
 * <p>The young of the herd, up to half grown, are no members and are not here: they belong to it
 * through the adult that they follow ({@link HerdYoung}).
 *
 * <p>Each change of the lead is told to the herd at once, with the leader before the change. Game
 * thread only.
 */
final class HerdRoster {

    private final int capacity;
    private final Set<UUID> members = new HashSet<>();
    private final Set<UUID> memberView = Collections.unmodifiableSet(this.members);
    private @Nullable UUID leader;

    /**
     * The lead changed hands and the walks of the leaders involved are not reset yet ({@link
     * DinoGroup#leaderChanged}).
     */
    private boolean leaderChanged;

    /** Leaders that lost the lead since the last {@link #leaderChangeSettled}. */
    private final List<UUID> deposed = new ArrayList<>();

    private final List<UUID> deposedView = Collections.unmodifiableList(this.deposed);

    /** Gets the leader before the change, or {@code null} if the herd had none. */
    private final Consumer<UUID> onLeaderChange;

    HerdRoster(int capacity, Consumer<UUID> onLeaderChange) {
        this.capacity = capacity;
        this.onLeaderChange = onLeaderChange;
    }

    int capacity() {
        return this.capacity;
    }

    int size() {
        return this.members.size();
    }

    /** A read-only view of the member UUIDs. */
    Set<UUID> memberIds() {
        return this.memberView;
    }

    boolean contains(UUID member) {
        return this.members.contains(member);
    }

    boolean isLeader(UUID member) {
        return member.equals(this.leader);
    }

    /** The stored leader, present or not; {@code null} without one. */
    @Nullable
    UUID storedLeader() {
        return this.leader;
    }

    /** Puts the member into the set. {@link #contest} follows, for the lead. */
    void add(UUID member) {
        this.members.add(member);
    }

    /** The lead after {@code member} joined ({@link DinoGroup#add}). */
    void contest(UUID member, DinoGroup.Roster roster) {
        if (this.leader == null || !roster.isPresent(this.leader)) {
            electLeader(roster);
        } else if (roster.isPresent(member)
                && Dominance.outranks(
                        roster.dominance(member),
                        member,
                        roster.dominance(this.leader),
                        this.leader)) {
            UUID previous = this.leader;
            this.leader = member;
            this.onLeaderChange.accept(previous);
        }
    }

    /** Takes the member out of the set. {@link #dropLeader} follows, for the lead. */
    void remove(UUID member) {
        this.members.remove(member);
    }

    /** If {@code member} led, the herd has no leader until the next {@link #leader} call. */
    void dropLeader(UUID member) {
        if (member.equals(this.leader)) {
            this.leader = null;
            this.onLeaderChange.accept(member);
        }
    }

    /** See {@link DinoGroup#leader}. */
    @Nullable
    UUID leader(DinoGroup.Roster roster) {
        if (this.leader == null || !roster.isPresent(this.leader)) {
            electLeader(roster);
        }
        return this.leader;
    }

    /** See {@link DinoGroup#challenge}. */
    boolean challenge(UUID challenger, float margin, DinoGroup.Roster roster) {
        UUID current = leader(roster);
        if (current == null
                || current.equals(challenger)
                || !this.members.contains(challenger)
                || !roster.isPresent(challenger)
                || roster.dominance(challenger) <= roster.dominance(current) + margin) {
            return false;
        }
        this.leader = challenger;
        this.onLeaderChange.accept(current);
        return true;
    }

    /** Notes that {@code previous} lost the lead, for the reset of the walks. */
    void noteLeaderChange(UUID previous) {
        this.leaderChanged = true;
        depose(previous);
    }

    boolean leaderChanged() {
        return this.leaderChanged;
    }

    /** See {@link DinoGroup#deposedLeaders}. */
    List<UUID> deposedLeaders() {
        return this.deposedView;
    }

    void leaderChangeSettled() {
        this.leaderChanged = false;
        this.deposed.clear();
    }

    /** See {@link DinoGroup#takeDeposed}. */
    void takeDeposed(HerdRoster from) {
        for (UUID member : from.deposed) {
            depose(member);
        }
        from.leaderChangeSettled();
    }

    private void depose(UUID member) {
        if (!member.equals(this.leader) && !this.deposed.contains(member)) {
            this.deposed.add(member);
        }
    }

    private void electLeader(DinoGroup.Roster roster) {
        UUID best = null;
        float bestDominance = 0F;
        for (UUID member : this.members) {
            if (!roster.isPresent(member)) {
                continue;
            }
            float dominance = roster.dominance(member);
            if (best == null || Dominance.outranks(dominance, member, bestDominance, best)) {
                best = member;
                bestDominance = dominance;
            }
        }
        boolean changed = best == null ? this.leader != null : !best.equals(this.leader);
        UUID previous = this.leader;
        this.leader = best;
        if (changed) {
            this.onLeaderChange.accept(previous);
        }
    }
}
