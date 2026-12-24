package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * The only record of who is in which group (plan B18). One instance per level, indexed by member UUID.
 * Nothing is stored on the entity, so there is no second copy to drift out of step.
 * <p>
 * A member leaves its group only when it dies, is discarded or changes dimension: {@code Dinosaur.onRemoval}
 * calls {@link #leave}. An animal that unloads keeps its place (its graze spot and its place in the travel
 * order), and is in its group again when it loads.
 * Groups are not saved: after a restart every animal is groupless and the groups form again within
 * seconds. The leader is then the best of each group again, because {@link DinoGroup#add} promotes a
 * newcomer that outranks the leader and the rank order is total.
 * <p>
 * The instance methods work on UUIDs and a {@link DinoGroup.Roster}, so a unit test can drive them.
 * The static methods are the entity-facing entry points. Lookups never change state. Server thread only.
 */
public final class GroupManager {

    /**
     * Weak keys: a level that the server unloads is collected. A value must never reach its level
     * (no level field, no entity), or the key stays strongly reachable and the map leaks.
     */
    private static final Map<ServerLevel, GroupManager> BY_LEVEL = new WeakHashMap<>();

    /** The listeners of {@link #onJoin}. Each is a part of the mod, so none leaves. */
    private static final List<JoinListener> JOIN_LISTENERS = new CopyOnWriteArrayList<>();

    private final Map<UUID, DinoGroup> groupByMember = new HashMap<>();
    private final LiveRoster roster;

    /** Hears of newcomers in the herds ({@link #onJoin}). */
    @FunctionalInterface
    interface JoinListener {

        /**
         * A join, a merge or a new group is done. In a new group both animals are newcomers to each other, so both
         * are in both lists; a listener that matches the lists leaves an animal out against itself.
         *
         * @param manager   the manager of the level ({@link GroupManager#animal})
         * @param entrants  the animals that came
         * @param residents the members before they came
         */
        void joined(GroupManager manager, List<UUID> entrants, List<UUID> residents);
    }

    /** What the herds of one level know about their members: present means alive and loaded. */
    private static final class LiveRoster implements DinoGroup.Roster {

        /** Weak, because a value of {@link #BY_LEVEL} holds this roster. */
        private final WeakReference<ServerLevel> level;

        private LiveRoster(@Nullable ServerLevel level) {
            this.level = new WeakReference<>(level);
        }

        private @Nullable Dinosaur find(UUID animal) {
            ServerLevel here = this.level.get();
            return here == null ? null : resolve(here, animal);
        }

        @Override
        public boolean isPresent(UUID member) {
            return find(member) != null;
        }

        @Override
        public float dominance(UUID member) {
            Dinosaur dinosaur = find(member);
            return dinosaur == null ? 0F : Dominance.of(dinosaur);
        }

        /** 0 for an animal that is not loaded: it gets no place. */
        @Override
        public int groupSizeMax(UUID animal) {
            Dinosaur dinosaur = find(animal);
            return dinosaur == null ? 0 : dinosaur.getSpeciesData().group().groupSizeMax();
        }
    }

    /** A manager with no level, for a unit test: it brings its own roster. */
    GroupManager() {
        this(null);
    }

    private GroupManager(@Nullable ServerLevel level) {
        this.roster = new LiveRoster(level);
    }

    /** The manager of a level. Fetch it once per scan, not once per animal. */
    static GroupManager of(ServerLevel level) {
        return BY_LEVEL.computeIfAbsent(level, GroupManager::new);
    }

    /**
     * Tells a listener of each join, each merge and each new group of all levels from now on, once and after it is
     * done. A refused join tells nobody.
     */
    static void onJoin(JoinListener listener) {
        JOIN_LISTENERS.add(listener);
    }

    /**
     * Returns the most members of a group: the species {@code group_size_max} (lead decision L3)
     * times the founder's group size factor, rounded, at least 1 ({@link
     * GenomeEffects#groupCapacity}). It is asked at each start, join and merge, so a changed species
     * record counts from then on (D437). An animal with a capacity of 1 starts no group.
     *
     * @param groupSizeMax the species {@code group_size_max}
     * @param groupSizeFactor the founder's factor of the gene that sizes its group: pack size for
     *     a carnivore, herd size for any other animal ({@code JoinGroup.groupSizeFactor})
     * @return the capacity, 1 or more
     */
    static int capacity(int groupSizeMax, double groupSizeFactor) {
        return GenomeEffects.groupCapacity(groupSizeMax, groupSizeFactor);
    }

    /** The animal's group, or {@code null}. Always {@code null} on the client. */
    public static @Nullable DinoGroup groupOf(Dinosaur dinosaur) {
        return dinosaur.level() instanceof ServerLevel level ? of(level).groupOf(dinosaur.getUUID()) : null;
    }

    /** {@code true} if the animal is the stored leader of its group. Always {@code false} on the client. */
    public static boolean isLeader(Dinosaur dinosaur) {
        DinoGroup group = groupOf(dinosaur);
        return group != null && group.isLeader(dinosaur.getUUID());
    }

    /**
     * Takes the animal out of its group, and ends the bonds between it and the animals that it follows or that
     * follow it ({@link HerdYoung#forget}), also when it is in no group. Call it on death, discard, change of
     * dimension and taming (B19).
     */
    public static void leave(Dinosaur dinosaur) {
        if (dinosaur.level() instanceof ServerLevel level) {
            of(level).remove(dinosaur.getUUID());
        }
        HerdYoung.forget(dinosaur);
    }

    /**
     * The leader of {@code group} as an entity, or {@code null} if no member is present. The first call of a tick
     * also looks which members are loaded ({@link DinoGroup#noteLoaded}).
     */
    public static @Nullable Dinosaur leaderOf(DinoGroup group, ServerLevel level) {
        DinoGroup.Roster roster = roster(level);
        group.noteLoaded(level.getGameTime(), roster);
        UUID leader = group.leader(roster);
        return leader == null ? null : resolve(level, leader);
    }

    /** The live roster of a level: present means alive and loaded. The same object on every call. */
    static DinoGroup.Roster roster(ServerLevel level) {
        return of(level).roster;
    }

    /**
     * Gives each loaded member of each herd of a level to a visitor, once and in no fixed order. The visitor may not
     * change a herd. Cost: one look-up per member, loaded or not.
     */
    static void forEachLoaded(ServerLevel level, BiConsumer<DinoGroup, Dinosaur> visitor) {
        for (Map.Entry<UUID, DinoGroup> entry : of(level).groupByMember.entrySet()) {
            Dinosaur member = resolve(level, entry.getKey());
            if (member != null) {
                visitor.accept(entry.getValue(), member);
            }
        }
    }

    /**
     * The herd's part of the snapshot of this tick ({@link LevelBodies}): its loaded members in rank order. The first
     * call of a tick also looks which members are loaded ({@link DinoGroup#noteLoaded}).
     */
    static HerdBodies bodiesOf(DinoGroup group, ServerLevel level) {
        group.noteLoaded(level.getGameTime(), roster(level));
        return LevelBodies.of(level).partOf(group);
    }

    @Nullable DinoGroup groupOf(UUID member) {
        return this.groupByMember.get(member);
    }

    /** The living, loaded animal of this level with this UUID, or {@code null}. */
    @Nullable Dinosaur animal(UUID id) {
        return this.roster.find(id);
    }

    /**
     * Starts a new group of two whose capacity follows the species record: the {@code group_size_max} at each join and
     * each merge, times the founder's Social factor, which the group keeps ({@link #capacity}). The caller checks that
     * both animals are groupless.
     */
    void createLive(UUID founder, UUID partner, double socialFactor, DinoGroup.Roster roster) {
        start(DinoGroup.ofFounder(socialFactor), founder, partner, roster);
    }

    /** Starts a new group of two with a fixed capacity, as {@link #createLive}. */
    void create(UUID founder, UUID partner, int capacity, DinoGroup.Roster roster) {
        start(new DinoGroup(capacity), founder, partner, roster);
    }

    /**
     * Puts the first two animals into a group.
     *
     * <p>Neither of them led or followed before, so nobody has a walk of an old role to drop, also
     * when the partner outranks the founder and leads at once: each goes on to where it went.
     */
    private void start(DinoGroup group, UUID founder, UUID partner, DinoGroup.Roster roster) {
        put(group, founder, roster);
        put(group, partner, roster);
        group.leaderChangeSettled();
        List<UUID> both = List.of(founder, partner);
        tellJoined(both, both);
    }

    /**
     * Adds a groupless animal if the group has room for it now ({@link DinoGroup#capacity}).
     *
     * @return {@code true} if the animal joined
     */
    boolean tryJoin(DinoGroup group, UUID member, DinoGroup.Roster roster) {
        if (group.size() + 1 > group.capacity(member, roster)) {
            return false;
        }
        List<UUID> residents = List.copyOf(group.memberIds());
        put(group, member, roster);
        tellJoined(List.of(member), residents);
        return true;
    }

    /**
     * Moves every member of {@code from} into {@code into} if they all fit. The leader of {@code from} asks, so a
     * group with no loaded member does not merge.
     *
     * @return {@code true} if the groups merged
     */
    boolean tryMerge(DinoGroup from, DinoGroup into, DinoGroup.Roster roster) {
        UUID asker = from.leader(roster);
        if (asker == null || into.size() + from.size() > into.capacity(asker, roster)) {
            return false;
        }
        List<UUID> entrants = List.copyOf(from.memberIds());
        List<UUID> residents = List.copyOf(into.memberIds());
        for (UUID member : entrants) {
            from.remove(member);
            put(into, member, roster);
        }
        // Nobody settles the emptied group: its old leader's walk is reset with the merged herd's.
        into.takeDeposed(from);
        tellJoined(entrants, residents);
        return true;
    }

    void remove(UUID member) {
        DinoGroup group = this.groupByMember.remove(member);
        if (group != null) {
            group.remove(member);
        }
    }

    private void tellJoined(List<UUID> entrants, List<UUID> residents) {
        for (JoinListener listener : JOIN_LISTENERS) {
            listener.joined(this, entrants, residents);
        }
    }

    private void put(DinoGroup group, UUID member, DinoGroup.Roster roster) {
        group.add(member, roster);
        this.groupByMember.put(member, group);
    }

    /** The living, loaded animal with this UUID, or {@code null}. */
    static @Nullable Dinosaur resolve(ServerLevel level, UUID id) {
        Entity entity = level.getEntity(id);
        return entity instanceof Dinosaur dinosaur && dinosaur.isAlive() ? dinosaur : null;
    }
}
