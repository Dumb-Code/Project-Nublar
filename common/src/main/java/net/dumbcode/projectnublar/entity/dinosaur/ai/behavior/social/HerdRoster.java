package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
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
 * <p>The id and the Social factor of the founder stay as long as the herd: each member saves them
 * ({@link GroupManager}).
 *
 * <p>The capacity of a herd in play follows the species record (F2.2): a {@code /reload} that
 * changes {@code group_size_max} reaches the herds that exist at their next newcomer. A herd that
 * is over a lowered capacity stays as it is.
 *
 * <p>Each member has an index ({@link #indexOf}), so a table of the herd needs no search in a list.
 * {@link #version} tells when such a table is old.
 *
 * <p>The young of the herd, up to half grown, are no members and are not here: they belong to it
 * through the adult that they follow ({@link HerdYoung}).
 *
 * <p>Each change of the lead is told to the herd at once, with the leader before the change. Game
 * thread only.
 */
final class HerdRoster {

    /** In place of a fixed capacity: the capacity follows the species record. */
    static final int LIMIT_OF_RECORD = 0;

    private static final int NO_MEMBER = -1;

    private final UUID id;
    private final int fixedCapacity;

    /** The factor of the Social gene of the animal that started the herd. */
    private final double socialFactor;

    /** The members by their index. */
    private final List<UUID> members = new ArrayList<>();

    private final Object2IntOpenHashMap<UUID> indexes = new Object2IntOpenHashMap<>();
    private final Set<UUID> memberView = Collections.unmodifiableSet(this.indexes.keySet());

    /** The indexes of the members that were loaded at the last {@link #noteLoaded}. */
    private final BitSet loaded = new BitSet();

    private long loadedNotedAt = DinoGroup.UNSET;
    private int version;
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

    /**
     * Makes an empty roster.
     *
     * @param id the id of the herd ({@link DinoGroup#id})
     * @param fixedCapacity the most members, or {@link #LIMIT_OF_RECORD}
     * @param socialFactor the factor of the Social gene of the founder; the maximum of the species
     *     record is multiplied by it
     * @param onLeaderChange gets the leader before each change
     */
    HerdRoster(UUID id, int fixedCapacity, double socialFactor, Consumer<UUID> onLeaderChange) {
        this.id = id;
        this.fixedCapacity = fixedCapacity;
        this.socialFactor = socialFactor;
        this.onLeaderChange = onLeaderChange;
        this.indexes.defaultReturnValue(NO_MEMBER);
    }

    UUID id() {
        return this.id;
    }

    /** The fixed capacity, or {@link #LIMIT_OF_RECORD}. */
    int fixedCapacity() {
        return this.fixedCapacity;
    }

    double socialFactor() {
        return this.socialFactor;
    }

    /**
     * Returns the most members that the herd may have now. With {@link #LIMIT_OF_RECORD} it is the
     * {@code group_size_max} of the species record of the asker, times the founder's Social factor.
     *
     * @param asker the animal that wants to join, or the leader of a herd that wants to merge
     */
    int capacity(UUID asker, DinoGroup.Roster roster) {
        return this.fixedCapacity == LIMIT_OF_RECORD
                ? GroupManager.capacity(roster.groupSizeMax(asker), this.socialFactor)
                : this.fixedCapacity;
    }

    int size() {
        return this.members.size();
    }

    /** A read-only view of the member UUIDs. */
    Set<UUID> memberIds() {
        return this.memberView;
    }

    boolean contains(UUID member) {
        return this.indexes.containsKey(member);
    }

    /**
     * Returns the index of a member, from 0 to {@link #size} - 1, or -1 for another animal. A leave
     * can change the index of one other member; {@link #version} rises then.
     */
    int indexOf(UUID member) {
        return this.indexes.getInt(member);
    }

    /**
     * Returns a number that rises with each join, each leave and each change of the loaded members.
     */
    int version() {
        return this.version;
    }

    /**
     * Looks which members are loaded. The first call of a tick does it. When it differs from the
     * last time, {@link #version} rises.
     */
    void noteLoaded(long now, DinoGroup.Roster roster) {
        if (this.loadedNotedAt == now) {
            return;
        }
        this.loadedNotedAt = now;
        boolean isChanged = false;
        for (int i = 0; i < this.members.size(); i++) {
            boolean isLoaded = roster.isPresent(this.members.get(i));
            if (isLoaded != this.loaded.get(i)) {
                this.loaded.set(i, isLoaded);
                isChanged = true;
            }
        }
        if (isChanged) {
            this.version++;
        }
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
        if (this.contains(member)) {
            return;
        }
        int index = this.members.size();
        this.indexes.put(member, index);
        this.members.add(member);
        // Until the next look it counts as loaded; a merge also brings members that are not.
        this.loaded.set(index);
        this.version++;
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

    /**
     * Takes the member out of the set; the last member gets its index. {@link #dropLeader} follows,
     * for the lead.
     */
    void remove(UUID member) {
        int free = this.indexes.removeInt(member);
        if (free == NO_MEMBER) {
            return;
        }
        int last = this.members.size() - 1;
        UUID moved = this.members.remove(last);
        if (free != last) {
            this.members.set(free, moved);
            this.indexes.put(moved, free);
            this.loaded.set(free, this.loaded.get(last));
        }
        this.loaded.clear(last);
        this.version++;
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
                || !this.contains(challenger)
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

    /**
     * Notes that the first leader of this herd followed another one until now ({@link
     * DinoGroup#emptyPart}).
     */
    void noteNewLead() {
        this.leaderChanged = true;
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
