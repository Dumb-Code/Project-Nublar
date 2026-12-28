package net.dumbcode.projectnublar.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
import net.dumbcode.projectnublar.api.dinosaur.SkinData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesProjection;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.api.fossil.Band;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.NublarFeatures;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.network.s2c.SpeciesSyncPayload;
import net.dumbcode.projectnublar.worldgen.FossilDepthBands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.TriState;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * The species records of the last data pack load, by entity type (engineering backlog M0.B00
 * "Species data"), and the client's projections of the server's records. Three parts:
 * <ul>
 *   <li>The records, server only. {@link SpeciesReloadListener} fills them on every load and
 *       reload in this game. A type with no record, because it has no species file or its file
 *       was left out, gets {@link SpeciesData#FALLBACK}. The records are static and only a local
 *       data pack load fills them, so on a client connected to a dedicated server {@link #get}
 *       never returns the server's records: it returns the fallback, or the records of an
 *       earlier single-player world in the same game run. Client code reads
 *       {@link #projection} instead.</li>
 *   <li>The fossil depths of each load ({@link #fossilDepth}), built with the records in
 *       {@link #replace}.</li>
 *   <li>The client snapshot ({@link #acceptSync}, {@link #projection},
 *       {@link #projectionGeneration}, {@link #clearProjections}): the projections, the generation
 *       and the breeding switch that the server sent in its {@link SpeciesSyncPayload} chunks,
 *       kept apart from the records, so in an integrated game the payloads never replace the
 *       records that the server reads.</li>
 * </ul>
 *
 * <p>Thread-safe. Each load, with its fossil depths, is one immutable snapshot, published through
 * one {@code volatile} write, so a reader on any thread (the server thread, a worldgen thread, or
 * a client thread in an integrated game) sees the whole old load or the whole new one, never a
 * mix. {@link #get} takes no lock and, after its first call for a missing type in a load, neither
 * allocates nor logs. Calls to {@link #replace} are serialised. The client snapshot is one
 * immutable object, also published through one {@code volatile} write, so its readers take no
 * lock. One lock guards its changes and the chunks that wait: the sync comes on the client thread,
 * but Fabric can run the log-out on a network thread. A null argument throws a
 * {@link NullPointerException}.
 */
public final class SpeciesRegistry {
    private static final Object REPLACE_LOCK = new Object();
    /**
     * Guards {@link #staging} and each change of {@link #client}. Hold it for plain map work only:
     * no log line and no call that could take another lock.
     */
    private static final Object CLIENT_LOCK = new Object();
    private static final Consumer<String> MISSING_LOG =
            message -> Constants.LOG.warn("{}", message);

    /** Before the first load: no record, generation 0. */
    private static volatile Snapshot current = new Snapshot(Map.of(), 0);

    /** What the server sent; {@link ClientSnapshot#NONE} when none came. Read with no lock. */
    private static volatile ClientSnapshot client = ClientSnapshot.NONE;

    /** The chunks of a snapshot that is not complete yet, or null; {@link #CLIENT_LOCK}. */
    private static @Nullable Staging staging;

    static {
        NublarFeatures.readServerValueFrom(() -> client.breeding);
    }

    private SpeciesRegistry() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the species record of {@code type}: the one its species file gave in the last load,
     * or {@link SpeciesData#FALLBACK} when that load has none. The first call for a missing type
     * after each load logs one warning that names the type. Before the first load (generation 0)
     * every type gets the fallback and nothing is logged. Safe to call every tick.
     *
     * <p>Server only: the records come from a data pack load in this game, never from the server
     * a client is connected to. On a client of a dedicated server this returns the fallback (no
     * load has run), or the records of an earlier single-player world in the same game run (the
     * records stay after that world closes). Client code uses {@link #projection}.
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
     * {@link #generation()} by one, and each missing type logs once again; then counts a reload of
     * the rules ({@link RuleReloads#changed}). For {@link SpeciesReloadListener} and GameTests.
     *
     * <p>The same load holds the depths of {@link #fossilDepth}, built once here: each record's
     * own depth pair, and the period bands of the fossil column of the common file. The load has
     * no period band while the common file is not loaded, which happens only in unit tests (every
     * loader loads it at game start, before the first data pack load), or, after one error line,
     * when the column has fewer layers than periods.
     *
     * @param loaded the records of one load, by entity type; the registry keeps its own copy
     * @throws NullPointerException     if {@code loaded}, one of its keys or one of its values is
     *                                  null
     * @throws IllegalArgumentException if a record has {@code depth_min} above {@code depth_max},
     *                                  which no loaded species file has; the current load stays
     */
    public static void replace(Map<EntityType<?>, SpeciesData> loaded) {
        Map<EntityType<?>, SpeciesData> copy = Map.copyOf(loaded);
        Depths depths = new Depths(ownPairs(copy), loadPeriodBands());
        synchronized (REPLACE_LOCK) {
            current = new Snapshot(copy, depths, current.generation + 1);
            FossilSetReloadListener.rebuildTable();
        }
        RuleReloads.changed();
    }

    /**
     * Returns the fossil depth of {@code type}'s species (engineering backlog M0.B00 "Fossil
     * depth"): the record's own {@code depth_min} to {@code depth_max} when it has both, else the
     * band of its {@code period} in the current load (see {@link #replace}). A record with one end
     * only (no loaded file has one) counts as no pair. A type with no record uses
     * {@link SpeciesData#FALLBACK}, as {@link #get} does, but logs nothing. No worldgen reads it
     * yet (F1.1): today's veins keep {@code fossils.periods.<name>.min_y} and {@code max_y}.
     *
     * <p>Empty when the record has no pair and its period has no band: no
     * {@code fossils.periods.<period>.length_my} key exists for that period, or the load has no
     * band. The species then has no fossil depth. Safe on any thread; reads one load only, and
     * builds no band.
     *
     * @param type an entity type
     * @return the band, or empty when the species has none
     */
    public static Optional<Band> fossilDepth(EntityType<?> type) {
        Objects.requireNonNull(type, "type");
        Snapshot snapshot = current;
        Band own = snapshot.depths.byType().get(type);
        if (own != null) {
            return Optional.of(own);
        }
        String period = snapshot.records.getOrDefault(type, SpeciesData.FALLBACK).fossil().period();
        return Optional.ofNullable(snapshot.depths.byPeriod().get(period));
    }

    /** The own depth pair of each record that has both ends, as {@link #replace} documents. */
    private static Map<EntityType<?>, Band> ownPairs(
            Map<EntityType<?>, SpeciesData> records) {
        Map<EntityType<?>, Band> pairs = new HashMap<>();
        for (Map.Entry<EntityType<?>, SpeciesData> entry : records.entrySet()) {
            SpeciesData.Fossil fossil = entry.getValue().fossil();
            if (fossil.depthMin().isEmpty() || fossil.depthMax().isEmpty()) {
                continue;
            }
            int depthMin = fossil.depthMin().orElseThrow();
            int depthMax = fossil.depthMax().orElseThrow();
            if (depthMin > depthMax) {
                throw new IllegalArgumentException("The species record of "
                        + EntityType.getKey(entry.getKey()) + " has depth_min " + depthMin
                        + " above depth_max " + depthMax);
            }
            pairs.put(entry.getKey(), new Band(depthMin, depthMax));
        }
        return Map.copyOf(pairs);
    }

    /** Returns the immutable period bands of the current load. */
    public static Map<String, Band> periodBands() {
        return current.depths.byPeriod();
    }

    /** The period bands of one load, as {@link #replace} documents. */
    private static Map<String, Band> loadPeriodBands() {
        if (!NublarConfig.COMMON_SPEC.isLoaded()) {
            return Map.of();
        }
        int bottomY = NublarConfig.fossilColumnBottomY();
        int topY = NublarConfig.fossilColumnTopY();
        List<Map.Entry<String, Integer>> lengths = NublarConfig.periodLengthsOldestFirst();
        if (topY - bottomY + 1 < lengths.size()) {
            Constants.LOG.error("The fossil column y {} to {} has fewer layers than the {} periods;"
                    + " no period has a fossil depth band in this load", bottomY, topY,
                    lengths.size());
            return Map.of();
        }
        return FossilDepthBands.split(bottomY, topY, lengths);
    }

    /**
     * The fossil depths of one load, as {@link #replace} builds them. Immutable.
     *
     * @param byType   each record's own depth pair, for the records that have both ends
     * @param byPeriod the band of each period in the fossil column
     */
    private record Depths(Map<EntityType<?>, Band> byType,
                          Map<String, Band> byPeriod) {
    }

    /**
     * One load. The records, the depths and the generation never change; {@code reported} holds
     * the missing types already logged in this load, in a concurrent set, so a new load starts it
     * empty. Package-private for {@code SpeciesReloadTest} and {@code SpeciesRegistryTest}, which
     * build one.
     */
    static final class Snapshot {
        private final Map<EntityType<?>, SpeciesData> records;
        private final Depths depths;
        private final int generation;
        private final Set<EntityType<?>> reported = ConcurrentHashMap.newKeySet();

        /** A load with no fossil depth, as before the first load or in a test. */
        Snapshot(Map<EntityType<?>, SpeciesData> records, int generation) {
            this(records, new Depths(Map.of(), Map.of()), generation);
        }

        Snapshot(Map<EntityType<?>, SpeciesData> records, Depths depths, int generation) {
            this.records = records;
            this.depths = depths;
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

        /**
         * The sync payloads of this load, as {@link SpeciesRegistry#syncPayloads} returns them.
         * The records and the generation are this load's own, so a reload that runs meanwhile
         * cannot mix two loads.
         */
        List<SpeciesSyncPayload> payloads(boolean breeding) {
            return SpeciesSyncPayload.ofSnapshot(
                    breeding, this.generation, projectionsOf(this.records));
        }
    }

    // The client projection. The server builds the sync payloads from the current load; a client
    // keeps what it received in a field of its own, so in an integrated game the payloads never
    // replace the records that the server reads through get.

    /**
     * Returns the payloads that tell a client the breeding switch,
     * {@link NublarFeatures#breeding()} at this call, and the projection of each record of the
     * current load, with its base height, its growth, turn and mass values, its fossil period, the
     * median of each colour layer that names one (the recolour of a clone's layers reads it, F1.5
     * Task 8c), the painted colour of each colour layer ({@link SpeciesProjection#paintedOf}), the
     * skin sets with the eyeshine ({@link SkinData}) and the idle habits. Server side: the loaders
     * call it when a player joins and after {@code /reload}, and send every payload, in this order.
     *
     * <p>The records and the generation are those of one load, also when a reload runs at the same
     * time. Each payload is one chunk of whole projections and takes at most
     * {@link SpeciesSyncPayload#MAX_SNAPSHOT_BYTES}. A load with more than
     * {@link SpeciesSyncPayload#MAX_SPECIES} records sends that many and logs one warning. The
     * medians stop at {@link SpeciesSyncPayload#MAX_MEDIANS} in all: a species whose medians no
     * longer fit still sends every layer key and sex.
     *
     * @return new payloads, at least one; the list cannot be changed
     * @throws IllegalStateException if the switch needs the common file before the loader loads it
     * @throws io.netty.handler.codec.EncoderException if a record has a text over its bound in
     *     {@link SpeciesProjection}; the load refuses such a species file, or drops the skin set
     *     that has the text
     */
    public static List<SpeciesSyncPayload> syncPayloads() {
        return current.payloads(NublarFeatures.breeding());
    }

    /** The projections of {@code records}, within the species and median limits of one snapshot. */
    private static List<SpeciesProjection> projectionsOf(Map<EntityType<?>, SpeciesData> records) {
        List<SpeciesProjection> species = new ArrayList<>(records.size());
        int medianBudget = SpeciesSyncPayload.MAX_MEDIANS;
        int mediansLeftOut = 0;
        for (Map.Entry<EntityType<?>, SpeciesData> entry : records.entrySet()) {
            if (species.size() == SpeciesSyncPayload.MAX_SPECIES) {
                Constants.LOG.warn("The species sync sends {} of {} species records; clients get "
                        + "no projection for the rest", SpeciesSyncPayload.MAX_SPECIES,
                        records.size());
                break;
            }
            SpeciesData data = entry.getValue();
            int count = 0;
            for (Palette.Layer layer : data.look().palettes()) {
                if (layer.median().isPresent()) {
                    count++;
                }
            }
            boolean includeMedians = count <= medianBudget;
            if (includeMedians) {
                medianBudget -= count;
            } else {
                mediansLeftOut += count;
            }
            species.add(projectionOf(entry.getKey(), data, includeMedians));
        }
        if (mediansLeftOut > 0) {
            Constants.LOG.warn("The species sync leaves out {} layer medians over its limit of {};"
                    + " those layers of a clone take the rolled hue only on clients",
                    mediansLeftOut, SpeciesSyncPayload.MAX_MEDIANS);
        }
        return species;
    }

    private static SpeciesProjection projectionOf(
            EntityType<?> type, SpeciesData data, boolean includeMedians) {
        return new SpeciesProjection(EntityType.getKey(type),
                (float) data.growth().baseHeightBlocks(), data.fossil().period(),
                layersOf(data, includeMedians), data.look().eggModel(), data.look().eggTint(),
                data.breeding().labHatchSuccess(), data.growth().growthDays(),
                (float) data.movement().turnRateDegPerTick(),
                (float) data.movement().hatchlingTurnRateDegPerTick(),
                (float) data.bodyProfile().adultMassKg(), data.look().eggScale(),
                SkinData.of(data), data.growth().genderSizeWeights(), data.behaviour().idle());
    }

    /** Projects every palette in file order, even when its median does not fit. */
    private static List<SpeciesProjection.LayerMedian> layersOf(
            SpeciesData data, boolean includeMedians) {
        List<Palette.Layer> palettes = data.look().palettes();
        List<SpeciesProjection.LayerMedian> layers = new ArrayList<>(palettes.size());
        for (Palette.Layer layer : palettes) {
            layers.add(new SpeciesProjection.LayerMedian(layer.key(), layer.sex().orElse(null),
                    includeMedians ? layer.median().orElse(null) : null,
                    paintedRgb(layer, palettes)));
        }
        return layers;
    }

    /**
     * The painted colour of one palette entry ({@link Palette.Layer#paintedRgb}): an offset layer
     * takes it from the first entry of its source with palettes that shares a sex with it. White
     * for an entry that has no palettes and no such source, which the species check reports.
     */
    private static int paintedRgb(Palette.Layer layer, List<Palette.Layer> palettes) {
        if (!layer.palettes().isEmpty()) {
            return layer.paintedRgb(null);
        }
        if (layer.offset().isEmpty()) {
            return LayerColour.MAX_RGB;
        }
        VariantLayer source = layer.offset().orElseThrow().source(layer.key());
        for (Palette.Layer entry : palettes) {
            boolean sharesSex = entry.sex().isEmpty() || layer.sex().isEmpty()
                    || entry.sex().equals(layer.sex());
            if (sharesSex && entry.key().equals(source) && !entry.palettes().isEmpty()) {
                return layer.paintedRgb(entry);
            }
        }
        return LayerColour.MAX_RGB;
    }

    /**
     * Takes one chunk of the server's species snapshot, and installs the snapshot when every chunk
     * is there: the projections, the generation and the breeding switch, in one assignment in place
     * of the ones before. Until then the client keeps the old snapshot. Client side: the species
     * sync handler calls it on the client thread, and a log-out on another thread
     * ({@link #clearProjections}) comes before or after it as a whole. The records that
     * {@link #get} returns do not change.
     *
     * <p>A chunk of another generation, or with another chunk count, drops the chunks that wait and
     * starts anew. A second chunk with the same index is left out with one warning. A chunk that
     * takes the snapshot over {@link SpeciesSyncPayload#MAX_SPECIES} projections or
     * {@link SpeciesSyncPayload#MAX_MEDIANS} medians drops the chunks that wait, itself included,
     * with one error. A projection whose entity type is not registered on this client is left out
     * with one warning; a later projection of one type wins over an earlier one.
     *
     * @param payload one chunk
     */
    public static void acceptSync(SpeciesSyncPayload payload) {
        Map<EntityType<?>, SpeciesProjection> species = byType(payload.species());
        ChunkResult result;
        synchronized (CLIENT_LOCK) {
            result = stage(payload, species);
        }

        // After the lock, because a log appender takes locks of its own.
        switch (result) {
            case TAKEN -> { }
            case SENT_TWICE -> Constants.LOG.warn(
                    "The species sync sent {} twice; the second one is left out", payload.chunk());
            case OVER_THE_LIMITS -> Constants.LOG.error("The species sync goes over {} species or"
                    + " {} layer medians with {}; the client keeps its old species values",
                    SpeciesSyncPayload.MAX_SPECIES, SpeciesSyncPayload.MAX_MEDIANS,
                    payload.chunk());
        }
    }

    /**
     * Does the work of {@link #acceptSync}; the caller holds {@link #CLIENT_LOCK}.
     *
     * @param species the projections of {@code payload} whose type this client has
     */
    private static ChunkResult stage(
            SpeciesSyncPayload payload, Map<EntityType<?>, SpeciesProjection> species) {
        Staging target = staging;
        if (target == null || !target.isFor(payload.chunk())) {
            target = new Staging(payload.chunk());
            staging = target;
        }
        if (target.holds(payload.chunk())) {
            return ChunkResult.SENT_TWICE;
        }
        if (!target.hasRoomFor(payload)) {
            staging = null;
            return ChunkResult.OVER_THE_LIMITS;
        }
        target.add(payload, species);
        if (target.isComplete()) {
            staging = null;
            client = new ClientSnapshot(target.species(), payload.chunk().generation(),
                    TriState.from(payload.breedingEnabled()));
        }
        return ChunkResult.TAKEN;
    }

    /**
     * Stores {@code received} in place of the projections of the client snapshot; its generation
     * and its breeding switch stay. For tests that show a client another species value; the game
     * installs whole snapshots ({@link #acceptSync}). A projection whose entity type is not
     * registered on this client is left out with one warning; a later projection of one type wins
     * over an earlier one.
     *
     * @param received the projections
     * @throws NullPointerException if {@code received} or one of its projections is null
     */
    public static void acceptProjections(List<SpeciesProjection> received) {
        Map<EntityType<?>, SpeciesProjection> species = byType(received);
        synchronized (CLIENT_LOCK) {
            client = new ClientSnapshot(species, client.generation, client.breeding);
        }
    }

    /** The projections of the types that this client has; it logs, so call it with no lock. */
    private static Map<EntityType<?>, SpeciesProjection> byType(List<SpeciesProjection> received) {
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
        return byType;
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
        return client.projections.get(type);
    }

    /**
     * Returns every projection that the server sent, by entity type: an immutable map. Each sync
     * makes another map, so a screen sees a data pack reload as another one ({@code !=}). Client
     * side; safe to call every frame.
     *
     * @return the projections; empty before the first sync
     */
    public static Map<EntityType<?>, SpeciesProjection> projections() {
        return client.projections;
    }

    /**
     * Returns the server's {@link #generation()} of the projections that this client uses. It
     * changes in the same step as they do, so code that keeps values from a projection can compare
     * it to see a new species sync. Client side; safe to call every frame.
     *
     * @return the generation of the client snapshot; 0 before the first sync and after
     *     {@link #clearProjections()}
     */
    public static int projectionGeneration() {
        return client.generation;
    }

    /**
     * Drops what the server sent: the projections, the generation, the breeding switch and the
     * chunks that wait. The log-out hook of each loader calls it when the client leaves a server:
     * NeoForge on the client thread, Fabric also on a network thread.
     */
    public static void clearProjections() {
        synchronized (CLIENT_LOCK) {
            staging = null;
            client = ClientSnapshot.NONE;
        }
    }

    /** What became of one chunk of the species sync. */
    private enum ChunkResult {
        TAKEN,
        SENT_TWICE,
        OVER_THE_LIMITS
    }

    /**
     * What a client knows of the server's species, as one value. Immutable.
     *
     * @param projections the projections by entity type
     * @param generation  the server's generation of the records behind them
     * @param breeding    the server's breeding switch; {@code DEFAULT} when it sent none
     */
    private record ClientSnapshot(Map<EntityType<?>, SpeciesProjection> projections, int generation,
                                  TriState breeding) {
        /** Before the first sync and after a log-out. */
        static final ClientSnapshot NONE = new ClientSnapshot(Map.of(), 0, TriState.DEFAULT);

        ClientSnapshot {
            projections = Map.copyOf(projections);
        }
    }

    /** The chunks of one snapshot that came so far, by index; {@link #CLIENT_LOCK} guards it. */
    private static final class Staging {
        private final SpeciesSyncPayload.Chunk first;
        private final Map<Integer, Map<EntityType<?>, SpeciesProjection>> chunks = new TreeMap<>();
        private int speciesCount;
        private int medianCount;

        /** An empty staging for the snapshot that {@code first} belongs to. */
        Staging(SpeciesSyncPayload.Chunk first) {
            this.first = first;
        }

        boolean isFor(SpeciesSyncPayload.Chunk chunk) {
            return chunk.generation() == this.first.generation()
                    && chunk.count() == this.first.count();
        }

        boolean holds(SpeciesSyncPayload.Chunk chunk) {
            return this.chunks.containsKey(chunk.index());
        }

        boolean hasRoomFor(SpeciesSyncPayload payload) {
            return this.speciesCount + payload.species().size() <= SpeciesSyncPayload.MAX_SPECIES
                    && this.medianCount + SpeciesSyncPayload.medianCount(payload.species())
                            <= SpeciesSyncPayload.MAX_MEDIANS;
        }

        void add(SpeciesSyncPayload payload, Map<EntityType<?>, SpeciesProjection> species) {
            this.chunks.put(payload.chunk().index(), species);
            this.speciesCount += payload.species().size();
            this.medianCount += SpeciesSyncPayload.medianCount(payload.species());
        }

        boolean isComplete() {
            return this.chunks.size() == this.first.count();
        }

        /** The projections of every chunk; of one type, the one of the last chunk. */
        Map<EntityType<?>, SpeciesProjection> species() {
            Map<EntityType<?>, SpeciesProjection> species = HashMap.newHashMap(this.speciesCount);
            this.chunks.values().forEach(species::putAll);
            return species;
        }
    }
}
