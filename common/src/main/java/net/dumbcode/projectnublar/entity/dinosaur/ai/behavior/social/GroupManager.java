package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GenomeEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * The questions that the herd classes ask about a group. No animal is in one: nothing forms a group and nothing
 * brings one back from a save. Server thread only.
 */
public final class GroupManager {

    /** Weak keys: a level that the server unloads is collected. */
    private static final Map<ServerLevel, LiveRoster> ROSTERS = new WeakHashMap<>();

    private GroupManager() {
        throw new AssertionError("No GroupManager instances");
    }

    /** What the herds of one level know about their members: present means alive and loaded. */
    private static final class LiveRoster implements DinoGroup.Roster {

        /** Weak, because {@link #ROSTERS} holds this roster by its level. */
        private final WeakReference<ServerLevel> level;

        private LiveRoster(ServerLevel level) {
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
    }

    /**
     * Returns the most members of a group: the species {@code group_size_max} (lead decision L3)
     * times the founder's group size factor, rounded, at least 1 ({@link
     * GenomeEffects#groupCapacity}).
     *
     * @param groupSizeMax the species {@code group_size_max}
     * @param groupSizeFactor the founder's factor of the Social gene
     * @return the capacity, 1 or more
     */
    static int capacity(int groupSizeMax, double groupSizeFactor) {
        return GenomeEffects.groupCapacity(groupSizeMax, groupSizeFactor);
    }

    /** Returns the group of an animal: {@code null}, because no animal is in one. */
    public static @Nullable DinoGroup groupOf(Dinosaur dinosaur) {
        return null;
    }

    /** Returns whether an animal leads its group. */
    public static boolean isLeader(Dinosaur dinosaur) {
        DinoGroup group = groupOf(dinosaur);
        return group != null && group.isLeader(dinosaur.getUUID());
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
    private static DinoGroup.Roster roster(ServerLevel level) {
        return ROSTERS.computeIfAbsent(level, LiveRoster::new);
    }

    /**
     * The herd's part of the snapshot of this tick ({@link LevelBodies}): its loaded members in rank order. The first
     * call of a tick also looks which members are loaded ({@link DinoGroup#noteLoaded}).
     */
    static HerdBodies bodiesOf(DinoGroup group, ServerLevel level) {
        group.noteLoaded(level.getGameTime(), roster(level));
        return LevelBodies.of(level).partOf(group);
    }

    /** The living, loaded animal with this UUID, or {@code null}. */
    static @Nullable Dinosaur resolve(ServerLevel level, UUID id) {
        Entity entity = level.getEntity(id);
        return entity instanceof Dinosaur dinosaur && dinosaur.isAlive() ? dinosaur : null;
    }
}
