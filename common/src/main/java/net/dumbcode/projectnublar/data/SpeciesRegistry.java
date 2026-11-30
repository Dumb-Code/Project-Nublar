package net.dumbcode.projectnublar.data;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.minecraft.world.entity.EntityType;

/**
 * The species records of the last data pack load, by entity type (engineering backlog M0.B00
 * "Species data"). {@link SpeciesReloadListener} fills it on every load and reload. A type with
 * no record, because it has no species file or its file was left out, gets
 * {@link SpeciesData#FALLBACK}.
 *
 * <p>Thread-safe. Each load is one snapshot, published through one {@code volatile} write, so a
 * reader on any thread (the server thread, or a client thread in an integrated game) sees the whole
 * old load or the whole new one, never a mix. {@link #get} takes no lock and, after its first call
 * for a missing type in a load, neither allocates nor logs. Calls to {@link #replace} are
 * serialised. A null argument throws a {@link NullPointerException}.
 */
public final class SpeciesRegistry {
    private static final Object REPLACE_LOCK = new Object();
    private static final Consumer<String> MISSING_LOG =
            message -> Constants.LOG.warn("{}", message);

    /** Before the first load: no record, generation 0. */
    private static volatile Snapshot current = new Snapshot(Map.of(), 0);

    private SpeciesRegistry() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the species record of {@code type}: the one its species file gave in the last load,
     * or {@link SpeciesData#FALLBACK} when that load has none. The first call for a missing type
     * after each load logs one warning that names the type. Safe to call every tick.
     *
     * @param type an entity type
     * @return the record; never null
     */
    public static SpeciesData get(EntityType<?> type) {
        return get(type, MISSING_LOG);
    }

    /**
     * Returns the record as {@link #get(EntityType)} does, and sends the one line for a missing
     * type to {@code missingLog} instead of the server log. Package-private for
     * {@code SpeciesReloadTest}.
     */
    static SpeciesData get(EntityType<?> type, Consumer<String> missingLog) {
        Objects.requireNonNull(type, "type");
        Snapshot snapshot = current;
        SpeciesData data = snapshot.records.get(type);
        if (data != null) {
            return data;
        }
        // contains first: a lock-free read, so a repeat call for a missing type takes no bin lock.
        if (!snapshot.reported.contains(type) && snapshot.reported.add(type)) {
            missingLog.accept("Entity type " + EntityType.getKey(type)
                    + " has no species record; it uses the fallback record");
        }
        return SpeciesData.FALLBACK;
    }

    /**
     * Returns the number of loads published so far: 0 before the first load, one more after each
     * {@link #replace}. Code that keeps values from a record can compare it to see a reload.
     *
     * @return the generation of the current load
     */
    public static int generation() {
        return current.generation;
    }

    /**
     * Publishes {@code loaded} as the current load, as an immutable copy in one assignment. Raises
     * {@link #generation()} by one, and each missing type logs once again. For
     * {@link SpeciesReloadListener} and GameTests.
     *
     * @param loaded the records of one load, by entity type; the registry keeps its own copy
     * @throws NullPointerException if {@code loaded}, one of its keys or one of its values is null
     */
    public static void replace(Map<EntityType<?>, SpeciesData> loaded) {
        Map<EntityType<?>, SpeciesData> copy = Map.copyOf(loaded);
        synchronized (REPLACE_LOCK) {
            current = new Snapshot(copy, current.generation + 1);
        }
    }

    /**
     * One load. The records and the generation never change; {@code reported} holds the missing
     * types already logged in this load, in a concurrent set, so a new load starts it empty.
     */
    private static final class Snapshot {
        private final Map<EntityType<?>, SpeciesData> records;
        private final int generation;
        private final Set<EntityType<?>> reported = ConcurrentHashMap.newKeySet();

        Snapshot(Map<EntityType<?>, SpeciesData> records, int generation) {
            this.records = records;
            this.generation = generation;
        }
    }
}
