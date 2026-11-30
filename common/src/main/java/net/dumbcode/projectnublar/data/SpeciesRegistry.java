package net.dumbcode.projectnublar.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.config.NublarFeatures;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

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
     * after each load logs one warning that names the type. Before the first load (generation 0)
     * every type gets the fallback and nothing is logged: a client connected to a dedicated
     * server never loads the server's data. Safe to call every tick.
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
        return current.get(type, missingLog);
    }

    /**
     * Returns the records of the current load, by entity type: an immutable map, without the
     * fallback. For GameTests that {@link #replace} the records and must put them back.
     *
     * @return the loaded records; empty before the first load
     */
    public static Map<EntityType<?>, SpeciesData> records() {
        return current.records;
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
     * Package-private for {@code SpeciesReloadTest}, which builds one at generation 0.
     */
    static final class Snapshot {
        private final Map<EntityType<?>, SpeciesData> records;
        private final int generation;
        private final Set<EntityType<?>> reported = ConcurrentHashMap.newKeySet();

        Snapshot(Map<EntityType<?>, SpeciesData> records, int generation) {
            this.records = records;
            this.generation = generation;
        }

        /** The record of {@code type} in this load, as {@link SpeciesRegistry#get} returns it. */
        SpeciesData get(EntityType<?> type, Consumer<String> missingLog) {
            Objects.requireNonNull(type, "type");
            SpeciesData data = this.records.get(type);
            if (data != null) {
                return data;
            }
            // Generation 0: no load has run here, so a missing record is no fault to report.
            if (this.generation == 0) {
                return SpeciesData.FALLBACK;
            }
            // contains first: a lock-free read, so a repeat call for a missing type takes no
            // bin lock.
            if (!this.reported.contains(type) && this.reported.add(type)) {
                missingLog.accept("Entity type " + EntityType.getKey(type)
                        + " has no species record; it uses the fallback record");
            }
            return SpeciesData.FALLBACK;
        }
    }

    // The client projection. The server builds the sync payload from the current load; a client
    // keeps what it received in a field of its own, so in an integrated game the payload never
    // replaces the records that the server reads through get.

    /** The projections that the server sent, by entity type; empty when none came. */
    private static volatile Map<EntityType<?>, SpeciesProjection> projections = Map.of();

    /**
     * Returns the payload that tells a client the breeding switch,
     * {@link NublarFeatures#breeding()} at this call, and the projection of each record of the
     * current load. Server side: the loaders call it when a player joins and after
     * {@code /reload}. A load with more than {@link SpeciesSyncPayload#MAX_SPECIES} records sends
     * that many and logs one warning.
     *
     * @return a new payload
     * @throws IllegalStateException if the switch needs the common file before the loader loads it
     */
    public static SpeciesSyncPayload syncPayload() {
        Map<EntityType<?>, SpeciesData> records = current.records;
        List<SpeciesProjection> species = new ArrayList<>(records.size());
        for (Map.Entry<EntityType<?>, SpeciesData> entry : records.entrySet()) {
            float height = (float) entry.getValue().growth().baseHeightBlocks();
            species.add(new SpeciesProjection(EntityType.getKey(entry.getKey()), height));
        }
        if (species.size() > SpeciesSyncPayload.MAX_SPECIES) {
            Constants.LOG.warn("The species sync sends {} of {} species records; clients get no "
                    + "projection for the rest", SpeciesSyncPayload.MAX_SPECIES, species.size());
            species = species.subList(0, SpeciesSyncPayload.MAX_SPECIES);
        }
        return new SpeciesSyncPayload(NublarFeatures.breeding(), species);
    }

    /**
     * Stores the projections that the server sent, in place of the ones before, as an immutable
     * map in one assignment. Client side: the species sync handler calls it on the client thread.
     * A projection whose entity type is not registered on this client is left out with one
     * warning; a later projection of one type wins over an earlier one. The records that
     * {@link #get} returns do not change.
     *
     * @param received the projections of one {@link SpeciesSyncPayload}
     * @throws NullPointerException if {@code received} or one of its projections is null
     */
    public static void acceptProjections(List<SpeciesProjection> received) {
        Map<EntityType<?>, SpeciesProjection> byType = HashMap.newHashMap(received.size());
        for (SpeciesProjection projection : received) {
            EntityType<?> type =
                    BuiltInRegistries.ENTITY_TYPE.getOptional(projection.entityType()).orElse(null);
            if (type == null) {
                Constants.LOG.warn("Species sync names entity type {}, which this client does not "
                        + "have; it is left out", projection.entityType());
                continue;
            }
            byType.put(type, projection);
        }
        projections = Map.copyOf(byType);
    }

    /**
     * Returns the projection that the server sent for {@code type}, or null when none came:
     * before the first sync, after {@link #clearProjections()}, or when the server has no record
     * of the type. Client side; safe to call every frame: it takes no lock and does not allocate.
     *
     * @param type an entity type
     * @return the projection, or null
     */
    public static @Nullable SpeciesProjection projection(EntityType<?> type) {
        Objects.requireNonNull(type, "type");
        return projections.get(type);
    }

    /** Removes the projections that the server sent; a client calls it when it leaves a server. */
    public static void clearProjections() {
        projections = Map.of();
    }
}
