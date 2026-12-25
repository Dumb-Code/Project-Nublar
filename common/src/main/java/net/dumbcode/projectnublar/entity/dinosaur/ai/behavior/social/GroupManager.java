package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import com.mojang.serialization.Codec;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.dumbcode.projectnublar.entity.dinosaur.NublarSaveContainer;
import net.dumbcode.projectnublar.world.LevelWork;
import net.minecraft.core.UUIDUtil;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;

/**
 * The record of who is in which group (plan B18). One instance per level, indexed by member UUID.
 * <p>
 * <b>What an animal saves (F2.2).</b> A group has one id ({@link DinoGroup#id}). Each member saves it, with the
 * Social factor of the founder, so a herd is the same herd after a restart: the first member that ticks makes the
 * herd of the id again, and each other one comes back into it ({@link #returnToHerd}), at any distance and also over
 * the capacity, which limits only newcomers and merges. For these the members that are not back yet count too
 * ({@link HerdReserve}). An animal whose herd changed by a split or a merge also saves the herd before it: a member
 * that was not loaded then still counts it there, and the two herds find by it that they are one ({@link #tryMerge}).
 * While the server runs, this record goes before the saved id:
 * an animal that was not loaded when its herd merged is in the merged herd when it loads. The id, the factor and
 * the stamp change only when the herd of the animal changes, never at a save, and a save writes the number of places
 * only for an animal that is in this record. So an animal that is saved before its first tick keeps all keys.
 * <p>
 * <b>A part that stays apart</b> gets a stamp on each member, and after 3 Minecraft days it is a group of its own
 * ({@link ApartRule}). Each group is looked at every {@value ApartRule#CHECK_TICKS} ticks.
 * <p>
 * A member leaves its group only when it dies, is discarded or changes dimension: {@code Dinosaur.onRemoval}
 * calls {@link #leave}. An animal that unloads keeps its place (its graze spot and its place in the travel
 * order), and is in its group again when it loads. After a restart the leader is the best of each group again,
 * because {@link DinoGroup#add} promotes a member that outranks the leader and the rank order is total.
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

    /** The saved id of the herd of an animal, in its {@link NublarSaveContainer}. */
    private static final String HERD_KEY = "herd";

    /** The saved id of the herd in which an animal was before a split or a merge took it into this one. */
    private static final String FORMER_HERD_KEY = "herd_former";

    /** The saved game time at which the animal left its former herd. */
    private static final String FORMER_SINCE_KEY = "herd_former_since";

    /** Saved as true when the former herd merged into this one, and as false when this one split off from it. */
    private static final String FORMER_MERGED_KEY = "herd_former_merged";

    /** The saved factor of the Social gene of the animal that started the herd. */
    private static final String SOCIAL_FACTOR_KEY = "herd_social_factor";

    /** The saved game time since which an animal is apart from its herd. It has no key while it is not. */
    private static final String APART_SINCE_KEY = "herd_apart_since";

    /** The saved number of places that the herd had taken at the save ({@link DinoGroup#places}). */
    private static final String SIZE_KEY = "herd_size";

    /** The game time at which that number was saved. */
    private static final String SIZE_AT_KEY = "herd_size_at";

    /** The saved game time since which places wait for members ({@link HerdReserve#since}). No key while none do. */
    private static final String RESERVED_SINCE_KEY = "herd_reserved_since";

    static {
        LevelWork.everyTick(GroupManager::lookForParts);
    }

    private final Map<UUID, DinoGroup> groupByMember = new HashMap<>();

    /**
     * Each group that has members or waits for some, by its id. The id of a group that merged gives the group that
     * took it, for a member that was never loaded since the server started.
     */
    private final Map<UUID, DinoGroup> groupById = new HashMap<>();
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
     * done. A refused join tells nobody, and neither does a member that comes back into its herd or a part that
     * becomes a herd of its own: nobody there is new.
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
     * Takes the animal out of its group and the group out of what it saves, and ends the bonds between it and the
     * animals that it follows or that follow it ({@link HerdYoung#forget}), also when it is in no group. Call it on
     * death, discard, change of dimension and taming (B19).
     */
    public static void leave(Dinosaur dinosaur) {
        if (dinosaur.level() instanceof ServerLevel level) {
            GroupManager manager = of(level);
            if (manager.groupOf(dinosaur.getUUID()) == null) {
                manager.releasePlace(savedId(dinosaur, HERD_KEY));
            }
            manager.remove(dinosaur.getUUID());
            forgetSavedHerd(dinosaur);
        }
        HerdYoung.forget(dinosaur);
    }

    /**
     * Puts an animal that was loaded back into its herd: the one that this record gives, else the one whose id it
     * saved. {@code Dinosaur} calls it in the first server tick. Does nothing for an animal with neither, and nothing
     * for one that may not be in a herd now ({@link JoinGroup#canBeGrouped}).
     */
    public static void returnToHerd(Dinosaur dinosaur) {
        if (!(dinosaur.level() instanceof ServerLevel level) || !JoinGroup.canBeGrouped(dinosaur)) {
            return;
        }
        GroupManager manager = of(level);
        UUID member = dinosaur.getUUID();
        DinoGroup group = manager.groupOf(member);
        if (group != null) {
            saveHerd(dinosaur, group);
            return;
        }
        NublarSaveContainer saved = dinosaur.saveContainer();
        UUID id = savedId(dinosaur, HERD_KEY);
        if (id != null) {
            SavedHerd herd = new SavedHerd(id,
                    saved.get(SOCIAL_FACTOR_KEY, Codec.DOUBLE).orElse(1D),
                    saved.get(SIZE_KEY, Codec.INT).orElse(0),
                    saved.get(RESERVED_SINCE_KEY, Codec.LONG).orElse(DinoGroup.UNSET));
            long now = level.getGameTime();
            long countedAt = saved.get(SIZE_AT_KEY, Codec.LONG).orElse(now);
            manager.putBack(herd, member, manager.roster, countedAt, now);
        }
    }

    /**
     * What a member saves of its herd.
     *
     * @param id            the id of the herd
     * @param socialFactor  the factor of the founder, which a herd that is made again takes
     * @param places        the places that the herd had taken; 0 for an animal saved without the number
     * @param reservedSince the game time since which places waited for members, or {@link DinoGroup#UNSET}
     */
    record SavedHerd(UUID id, double socialFactor, int places, long reservedSince) {

        /** A factor that no founder can have comes from a damaged save. The whole herd would take it over. */
        SavedHerd {
            socialFactor = Double.isFinite(socialFactor) && socialFactor > 0 ? socialFactor : 1;
        }
    }

    /**
     * Writes how many places the herd of an animal has taken into what the animal saves. {@code Dinosaur} calls it at
     * each save. It changes nothing for an animal with no herd in this record, and for one whose herd merged while it
     * was not loaded and that has not ticked since: both keep what they saved before, number and id of one herd.
     */
    public static void saveHerdSize(Dinosaur dinosaur) {
        DinoGroup group = groupOf(dinosaur);
        NublarSaveContainer saved = dinosaur.saveContainer();
        if (group != null && group.id().equals(savedId(dinosaur, HERD_KEY))) {
            long since = group.reserve().since();
            saved.put(SIZE_KEY, Codec.INT, group.places());
            saved.put(SIZE_AT_KEY, Codec.LONG, dinosaur.level().getGameTime());
            saved.put(RESERVED_SINCE_KEY, Codec.LONG, since == DinoGroup.UNSET ? null : since);
        }
    }

    /**
     * Takes the herd out of what an animal saves. {@link #leave} does it; {@code Dinosaur} calls it for the copy of an
     * animal that arrives in another dimension, which is made before the animal leaves its herd, and for a new animal
     * that a spawn egg makes from the data of another one.
     */
    public static void forgetSavedHerd(Dinosaur dinosaur) {
        NublarSaveContainer saved = dinosaur.saveContainer();
        saved.put(HERD_KEY, UUIDUtil.CODEC, null);
        saved.put(FORMER_HERD_KEY, UUIDUtil.CODEC, null);
        saved.put(FORMER_SINCE_KEY, Codec.LONG, null);
        saved.put(FORMER_MERGED_KEY, Codec.BOOL, null);
        saved.put(SOCIAL_FACTOR_KEY, Codec.DOUBLE, null);
        saved.put(SIZE_KEY, Codec.INT, null);
        saved.put(SIZE_AT_KEY, Codec.LONG, null);
        saved.put(RESERVED_SINCE_KEY, Codec.LONG, null);
        setApartSince(dinosaur, ApartRule.NO_STAMP);
    }

    /**
     * For a GameTest that restarts the world for one herd: drops the group from the record and leaves what its
     * members saved, as a stop of the server does.
     */
    public static void dropRecord(DinoGroup group, ServerLevel level) {
        GroupManager manager = of(level);
        manager.groupByMember.values().removeIf(other -> other == group);
        manager.dropIds(group);
    }

    private static void saveHerd(Dinosaur member, DinoGroup group) {
        NublarSaveContainer saved = member.saveContainer();
        UUID before = savedId(member, HERD_KEY);
        if (before != null && !before.equals(group.id())) {
            saved.put(FORMER_HERD_KEY, UUIDUtil.CODEC, before);
            saved.put(FORMER_SINCE_KEY, Codec.LONG, member.level().getGameTime());
            saved.put(FORMER_MERGED_KEY, Codec.BOOL, hasMergedInto(member, before, group));
        }
        saved.put(HERD_KEY, UUIDUtil.CODEC, group.id());
        saved.put(SOCIAL_FACTOR_KEY, Codec.DOUBLE, group.socialFactor());
    }

    private static boolean hasMergedInto(Dinosaur member, UUID former, DinoGroup group) {
        return member.level() instanceof ServerLevel level && of(level).groupById.get(former) == group;
    }

    private static @Nullable UUID savedId(Dinosaur animal, String key) {
        return animal.saveContainer().get(key, UUIDUtil.CODEC).orElse(null);
    }

    private static long apartSince(Dinosaur member) {
        return member.saveContainer().get(APART_SINCE_KEY, Codec.LONG).orElse(ApartRule.NO_STAMP);
    }

    private static void setApartSince(Dinosaur member, long gameTime) {
        member.saveContainer().put(APART_SINCE_KEY, Codec.LONG, gameTime == ApartRule.NO_STAMP ? null : gameTime);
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
     * Adds a groupless animal if the group has room for it now ({@link DinoGroup#places}, {@link DinoGroup#capacity}).
     *
     * @return {@code true} if the animal joined
     */
    boolean tryJoin(DinoGroup group, UUID member, DinoGroup.Roster roster) {
        if (group.places() + 1 > group.capacity(member, roster)) {
            return false;
        }
        List<UUID> residents = List.copyOf(group.memberIds());
        put(group, member, roster);
        tellJoined(List.of(member), residents);
        return true;
    }

    /**
     * Moves every member of {@code from} into {@code into} if they all fit. The leader of {@code from} asks, so a
     * group with no loaded member does not merge. When one of the two came out of the other, a place that waits in the
     * one for an animal of the other is no place: that animal is here.
     *
     * @return {@code true} if the groups merged
     */
    boolean tryMerge(DinoGroup from, DinoGroup into, DinoGroup.Roster roster) {
        UUID asker = from.leader(roster);
        if (asker == null) {
            return false;
        }
        int intoHere = placesFor(into, from);
        int fromHere = placesFor(from, into);
        if (into.places() + from.places() - intoHere - fromHere > into.capacity(asker, roster)) {
            return false;
        }
        List<UUID> entrants = List.copyOf(from.memberIds());
        List<UUID> residents = List.copyOf(into.memberIds());
        // A member of it that was not loaded since the start of the server asks with the old id. First, because each
        // entrant saves whether its old herd merged into this one.
        this.groupById.replaceAll((id, group) -> group == from ? into : group);
        for (UUID member : entrants) {
            from.remove(member);
            put(into, member, roster);
        }
        into.reserve().release(intoHere);
        from.reserve().release(fromHere);
        into.reserve().takeOver(from.reserve());
        // Nobody settles the emptied group: its old leader's walk is reset with the merged herd's.
        into.takeDeposed(from);
        tellJoined(entrants, residents);
        return true;
    }

    /**
     * Returns how many of the places that wait in {@code group} are of animals that are in {@code other}. The number
     * that the group waits for was counted at one time. It holds the animals that left the group for the other herd
     * after that time. When the other herd merged into this group before that time, it holds the members of the other
     * one, which missed the merge.
     */
    private int placesFor(DinoGroup group, DinoGroup other) {
        int waiting = group.reserve().places();
        if (waiting == 0) {
            return 0;
        }
        long countedAt = group.reserve().countedAt();
        int left = 0;
        for (UUID member : other.memberIds()) {
            Dinosaur animal = animal(member);
            if (animal != null && wasIn(animal, group) && countedAt <= formerSince(animal)) {
                left++;
            }
        }
        if (left > 0) {
            return Math.min(waiting, left);
        }
        for (UUID member : group.memberIds()) {
            Dinosaur animal = animal(member);
            if (animal != null
                    && wasIn(animal, other)
                    && animal.saveContainer().get(FORMER_MERGED_KEY, Codec.BOOL).orElse(false)
                    && countedAt >= formerSince(animal)) {
                return Math.min(waiting, other.size());
            }
        }
        return 0;
    }

    /** Whether a group is the herd in which an animal was before its present one. */
    private boolean wasIn(Dinosaur animal, DinoGroup group) {
        UUID before = savedId(animal, FORMER_HERD_KEY);
        return before != null && this.groupById.get(before) == group;
    }

    private static long formerSince(Dinosaur animal) {
        return animal.saveContainer().get(FORMER_SINCE_KEY, Codec.LONG).orElse(0L);
    }

    /** An animal that saved this herd and was not back in it is gone for good: nobody waits for it any more. */
    void releasePlace(@Nullable UUID savedHerd) {
        DinoGroup group = savedHerd == null ? null : this.groupById.get(savedHerd);
        if (group != null) {
            group.reserve().release(1);
            dropIfEmpty(group);
        }
    }

    void remove(UUID member) {
        DinoGroup group = this.groupByMember.remove(member);
        if (group != null) {
            group.remove(member);
            dropIfEmpty(group);
        }
    }

    /**
     * Puts an animal into the herd that it saved, over the capacity too, and tells no listener. The first one makes
     * the herd again.
     *
     * @param countedAt the game time at which the animal saved the number of places
     * @param now the game time
     */
    void putBack(SavedHerd saved, UUID member, DinoGroup.Roster roster, long countedAt, long now) {
        DinoGroup group = this.groupById.get(saved.id());
        if (group == null) {
            group = DinoGroup.ofSaved(saved.id(), saved.socialFactor());
            group.reserve().open(now);
        }
        put(group, member, roster);
        group.reserve().memberIsBack(group.size(), saved.places(), saved.reservedSince(), countedAt, now);
    }

    /**
     * Makes a part of a group a group of its own, with a new id, the limit of the old group and the strongest of the
     * part as its leader. Tells no listener.
     *
     * @return the new group
     */
    DinoGroup splitOff(DinoGroup group, List<UUID> part, DinoGroup.Roster roster) {
        DinoGroup own = group.emptyPart();
        for (UUID member : part) {
            group.remove(member);
            put(own, member, roster);
        }
        dropIfEmpty(group);
        return own;
    }

    /** The step of each level tick: the groups whose turn it is look for parts that are apart. */
    private static void lookForParts(ServerLevel level) {
        GroupManager manager = BY_LEVEL.get(level);
        if (manager != null) {
            long now = level.getGameTime();
            for (DinoGroup group : manager.dueForLook(now)) {
                manager.lookForParts(level, group, now);
            }
        }
    }

    /** The groups whose turn it is. Their ids spread them over the ticks. */
    private List<DinoGroup> dueForLook(long now) {
        List<DinoGroup> due = List.of();
        for (Map.Entry<UUID, DinoGroup> entry : this.groupById.entrySet()) {
            UUID id = entry.getKey();
            // The second test leaves out the old id of a group that merged.
            if (Math.floorMod(now + id.hashCode(), ApartRule.CHECK_TICKS) == 0 && id.equals(entry.getValue().id())) {
                if (due.isEmpty()) {
                    due = new ArrayList<>();
                }
                due.add(entry.getValue());
            }
        }
        return due;
    }

    /**
     * One look at a group: gives free the places that waited too long, sets and takes off the stamps of the
     * {@link ApartRule}, and splits off a part that is due.
     */
    private void lookForParts(ServerLevel level, DinoGroup group, long now) {
        group.reserve().endWhenOver(now);
        dropIfEmpty(group);
        Object2LongOpenHashMap<UUID> apartSince = new Object2LongOpenHashMap<>(group.size());
        for (UUID member : group.memberIds()) {
            Dinosaur animal = animal(member);
            if (animal != null) {
                apartSince.put(member, apartSince(animal));
            }
        }
        if (apartSince.isEmpty()) {
            return;
        }
        ApartRule.Verdict verdict =
                ApartRule.look(LevelBodies.of(level), apartSince, group.leader(this.roster), now);
        stamp(verdict.rejoined(), ApartRule.NO_STAMP);
        stamp(verdict.strayed(), now);
        for (List<UUID> part : verdict.ownHerds()) {
            splitOff(group, part, this.roster);
            stamp(part, ApartRule.NO_STAMP);
        }
    }

    private void stamp(List<UUID> members, long gameTime) {
        for (UUID member : members) {
            Dinosaur animal = animal(member);
            if (animal != null) {
                setApartSince(animal, gameTime);
            }
        }
    }

    /** Drops a group with no member. While places wait in it, it stays for the members that come back. */
    private void dropIfEmpty(DinoGroup group) {
        if (group.places() == 0) {
            dropIds(group);
        }
    }

    /** Drops the id of a group, and the ids of those that merged into it. */
    private void dropIds(DinoGroup group) {
        this.groupById.values().removeIf(other -> other == group);
    }

    private void tellJoined(List<UUID> entrants, List<UUID> residents) {
        for (JoinListener listener : JOIN_LISTENERS) {
            listener.joined(this, entrants, residents);
        }
    }

    /** The one way into a group. A loaded member saves the group now, another one when it loads. */
    private void put(DinoGroup group, UUID member, DinoGroup.Roster roster) {
        group.add(member, roster);
        this.groupByMember.put(member, group);
        this.groupById.put(group.id(), group);
        Dinosaur animal = animal(member);
        if (animal != null) {
            saveHerd(animal, group);
        }
    }

    /** The living, loaded animal with this UUID, or {@code null}. */
    static @Nullable Dinosaur resolve(ServerLevel level, UUID id) {
        Entity entity = level.getEntity(id);
        return entity instanceof Dinosaur dinosaur && dinosaur.isAlive() ? dinosaur : null;
    }
}
