package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.server.level.ServerLevel;
import org.jetbrains.annotations.Nullable;

/**
 * Which adult each young animal follows, and so to which herd it belongs (F2.2). An animal up to
 * half grown ({@link Dinosaur#isYoung}) is no member of a herd: it has no slot and no rank, and it
 * takes no place of the capacity. It belongs to the herd of the adult that it follows, so the herd
 * can go round a fence for it and wait for it at a river.
 *
 * <p>{@link CalfFollow} sets the bond when the young takes an adult. The bond stays when the walk
 * to the adult ends, also when the adult is far away or one of the two is not loaded. It ends when
 * one of the two dies or is gone ({@link GroupManager#leave}), when the young takes another adult,
 * and when the young is more than half grown ({@link #leaveAdult}).
 *
 * <p>The bond names the adult and not its herd. So an adult that joins a herd, leaves it or merges
 * into another one takes its young along, and there is no second list of who is in which herd.
 *
 * <p>One instance per level. It holds ids only, no entity and no level, and it is not saved: after
 * a restart each young takes an adult again. Cost: a few map look-ups per call, and in {@link
 * #forEachYoung} one more for each member of the herd and each of its young. Server thread only.
 */
public final class HerdYoung {
    /** Weak keys, as in {@link GroupManager}: the bonds go with a level that the server unloads. */
    private static final Map<ServerLevel, HerdYoung> BY_LEVEL = new WeakHashMap<>();

    private final Map<UUID, UUID> adultByYoung = new HashMap<>();

    /** The other direction of {@link #adultByYoung}; it holds no empty list. */
    private final Map<UUID, List<UUID>> youngByAdult = new HashMap<>();

    HerdYoung() {}

    // For the animals of a level.

    /**
     * Returns the herd to which a young animal belongs: that of the adult that it follows.
     *
     * @param young the animal
     * @return the herd; {@code null} for a young with no adult or whose adult has no herd, for an
     *     animal that is more than half grown, and on the client
     */
    public static @Nullable DinoGroup herdOf(Dinosaur young) {
        return young.isYoung() && young.level() instanceof ServerLevel level
                ? of(level).herdOf(young.getUUID(), GroupManager.of(level))
                : null;
    }

    /**
     * Goes through the loaded young of a herd: those that follow one of its members.
     *
     * @param herd the herd
     * @param visitor gets each young once; it must not change who follows whom, so it must not kill
     *     or remove an animal
     */
    static void forEachYoung(DinoGroup herd, Consumer<Dinosaur> visitor) {
        for (Map.Entry<ServerLevel, HerdYoung> entry : BY_LEVEL.entrySet()) {
            ServerLevel level = entry.getKey();
            if (isHerdOf(level, herd)) {
                Predicate<UUID> keeps = id -> meet(level, id, visitor);
                for (UUID member : herd.memberIds()) {
                    entry.getValue().visit(member, keeps);
                }
                return;
            }
        }
    }

    /**
     * Goes through the loaded young that follow one adult. The adult can be in no herd.
     *
     * @param adult the adult
     * @param visitor gets each young once, with the limits of {@link #forEachYoung}
     */
    static void forEachYoungOf(Dinosaur adult, Consumer<Dinosaur> visitor) {
        if (adult.level() instanceof ServerLevel level) {
            of(level).visit(adult.getUUID(), id -> meet(level, id, visitor));
        }
    }

    /**
     * Ends the bond of an animal to its adult. It is for one that is more than half grown.
     *
     * @return the herd of that adult, which the animal joins first ({@link JoinGroup}); {@code
     *     null} with none
     */
    static @Nullable DinoGroup leaveAdult(Dinosaur grown) {
        if (!(grown.level() instanceof ServerLevel level)) {
            return null;
        }
        HerdYoung bonds = of(level);
        DinoGroup herd = bonds.herdOf(grown.getUUID(), GroupManager.of(level));
        bonds.leaveAdult(grown.getUUID());
        return herd;
    }

    /**
     * Whether an animal has just grown past half and has not looked for a herd since: it first
     * tries that of its adult, so no other animal starts a herd with it ({@link JoinGroup}).
     */
    static boolean goesToHerdOfAdult(Dinosaur grown) {
        return grown.level() instanceof ServerLevel level
                && of(level).herdOf(grown.getUUID(), GroupManager.of(level)) != null;
    }

    /** Returns the adult that an animal took last; {@code null} with none that is loaded. */
    static @Nullable Dinosaur adultOf(Dinosaur animal) {
        if (!(animal.level() instanceof ServerLevel level)) {
            return null;
        }
        UUID adult = of(level).adultOf(animal.getUUID());
        return adult == null ? null : GroupManager.resolve(level, adult);
    }

    /** Makes {@code adult} the adult of {@code young}, in place of the one before. */
    static void take(Dinosaur young, Dinosaur adult) {
        if (young.level() instanceof ServerLevel level) {
            of(level).take(young.getUUID(), adult.getUUID());
        }
    }

    /**
     * Ends the bond of an animal to its adult and the bond of each young to this animal. Does
     * nothing for an animal with neither.
     */
    static void forget(Dinosaur animal) {
        if (animal.level() instanceof ServerLevel level) {
            of(level).forget(animal.getUUID());
        }
    }

    private static HerdYoung of(ServerLevel level) {
        return BY_LEVEL.computeIfAbsent(level, key -> new HerdYoung());
    }

    /** Whether the members of the herd live in this level: a herd does not know its level. */
    private static boolean isHerdOf(ServerLevel level, DinoGroup herd) {
        Iterator<UUID> members = herd.memberIds().iterator();
        return members.hasNext() && GroupManager.of(level).groupOf(members.next()) == herd;
    }

    /**
     * Gives an animal to the visitor when it is loaded and young.
     *
     * @return whether its bond stays. One that is more than half grown can still need it: {@link
     *     JoinGroup} reads and ends it in the animal's own next tick
     */
    private static boolean meet(ServerLevel level, UUID id, Consumer<Dinosaur> visitor) {
        Dinosaur animal = GroupManager.resolve(level, id);
        if (animal == null) {
            return true;
        }
        if (animal.isYoung()) {
            visitor.accept(animal);
            return true;
        }
        return !animal.isAdult() && !animal.hasGroup();
    }

    // The bonds of one level, by id.

    /** The adult that {@code young} took last, loaded or not. */
    @Nullable
    UUID adultOf(UUID young) {
        return this.adultByYoung.get(young);
    }

    /** The herd in which the adult of {@code young} is now. */
    @Nullable
    DinoGroup herdOf(UUID young, GroupManager herds) {
        UUID adult = adultOf(young);
        return adult == null ? null : herds.groupOf(adult);
    }

    void take(UUID young, UUID adult) {
        UUID before = this.adultByYoung.put(young, adult);
        if (adult.equals(before)) {
            return;
        }
        if (before != null) {
            removeFromList(before, young);
        }
        this.youngByAdult.computeIfAbsent(adult, key -> new ArrayList<>()).add(young);
    }

    void leaveAdult(UUID young) {
        UUID adult = this.adultByYoung.remove(young);
        if (adult != null) {
            removeFromList(adult, young);
        }
    }

    void forget(UUID animal) {
        leaveAdult(animal);
        List<UUID> young = this.youngByAdult.remove(animal);
        if (young != null) {
            young.forEach(this.adultByYoung::remove);
        }
    }

    /**
     * Goes through the young of {@code adult}, loaded or not.
     *
     * @param keeps gets each young; the bond of one for which it returns {@code false} ends
     */
    void visit(UUID adult, Predicate<UUID> keeps) {
        List<UUID> young = this.youngByAdult.get(adult);
        if (young == null) {
            return;
        }
        for (Iterator<UUID> ids = young.iterator(); ids.hasNext(); ) {
            UUID id = ids.next();
            if (!keeps.test(id)) {
                ids.remove();
                this.adultByYoung.remove(id);
            }
        }
        if (young.isEmpty()) {
            this.youngByAdult.remove(adult);
        }
    }

    private void removeFromList(UUID adult, UUID young) {
        List<UUID> others = this.youngByAdult.get(adult);
        others.remove(young);
        if (others.isEmpty()) {
            this.youngByAdult.remove(adult);
        }
    }
}
