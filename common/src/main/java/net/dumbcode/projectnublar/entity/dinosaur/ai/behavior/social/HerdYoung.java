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
 * Which adult each young animal follows (F2.2). A young is up to half grown ({@link
 * Dinosaur#isYoung}).
 *
 * <p>{@link CalfFollow} sets the bond when the young takes an adult. The bond stays when the walk
 * to the adult ends, also when the adult is far away or one of the two is not loaded. It ends when
 * one of the two dies or is gone ({@link #forget}), when the young takes another adult, and when
 * the young is more than half grown ({@link #leaveAdult}).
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
     * Returns the adult that a young animal follows, also when it is far away.
     *
     * @param animal the animal
     * @return the adult; {@code null} for a young with none that is alive and loaded, for an animal
     *     that is more than half grown, and on the client
     */
    public static @Nullable Dinosaur adultOf(Dinosaur animal) {
        if (!animal.isYoung() || !(animal.level() instanceof ServerLevel level)) {
            return null;
        }
        UUID adult = of(level).adultOf(animal.getUUID());
        return adult == null ? null : GroupManager.resolve(level, adult);
    }

    /** Returns the herd of the adult that a young follows; {@code null} with none. */
    static @Nullable DinoGroup herdOf(Dinosaur young) {
        Dinosaur adult = adultOf(young);
        return adult == null ? null : GroupManager.groupOf(adult);
    }

    /**
     * Goes through the loaded young of a herd: those that follow one of its members.
     *
     * @param herd the herd
     * @param visitor gets each young once; it must not change who follows whom, so it must not kill
     *     or remove an animal
     */
    static void forEachYoung(DinoGroup herd, Consumer<Dinosaur> visitor) {
        // A herd does not know its level.
        for (Map.Entry<ServerLevel, HerdYoung> entry : BY_LEVEL.entrySet()) {
            Predicate<UUID> keeps = id -> meet(entry.getKey(), id, visitor);
            for (UUID member : herd.memberIds()) {
                entry.getValue().visit(member, keeps);
            }
        }
    }

    /**
     * Goes through the loaded young that follow one adult.
     *
     * @param adult the adult
     * @param visitor gets each young once, with the limits of {@link #forEachYoung}
     */
    static void forEachYoungOf(Dinosaur adult, Consumer<Dinosaur> visitor) {
        if (adult.level() instanceof ServerLevel level) {
            of(level).visit(adult.getUUID(), id -> meet(level, id, visitor));
        }
    }

    /** Ends the bond of an animal to its adult. It is for one that is more than half grown. */
    static void leaveAdult(Dinosaur grown) {
        if (grown.level() instanceof ServerLevel level) {
            of(level).leaveAdult(grown.getUUID());
        }
    }

    /** Makes {@code adult} the adult of {@code young}, in place of the one before. */
    static void take(Dinosaur young, Dinosaur adult) {
        if (young.level() instanceof ServerLevel level) {
            of(level).take(young.getUUID(), adult.getUUID());
        }
    }

    /**
     * Ends the bond of an animal to its adult and the bond of each young to this animal. Does
     * nothing for an animal with neither. Call it when the animal dies, is taken out of the world
     * or goes to another dimension.
     */
    public static void forget(Dinosaur animal) {
        if (animal.level() instanceof ServerLevel level) {
            of(level).forget(animal.getUUID());
        }
    }

    private static HerdYoung of(ServerLevel level) {
        return BY_LEVEL.computeIfAbsent(level, key -> new HerdYoung());
    }

    /**
     * Gives an animal to the visitor when it is loaded and young.
     *
     * @return whether its bond stays: not for one that is more than half grown
     */
    private static boolean meet(ServerLevel level, UUID id, Consumer<Dinosaur> visitor) {
        Dinosaur animal = GroupManager.resolve(level, id);
        if (animal == null) {
            return true;
        }
        boolean isYoung = animal.isYoung();
        if (isYoung) {
            visitor.accept(animal);
        }
        return isYoung;
    }

    // The bonds of one level, by id.

    /** The adult that {@code young} took last, loaded or not. */
    @Nullable
    UUID adultOf(UUID young) {
        return this.adultByYoung.get(young);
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
