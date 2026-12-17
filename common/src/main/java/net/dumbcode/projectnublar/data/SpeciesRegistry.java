package net.dumbcode.projectnublar.data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.api.dinosaur.Palette;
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
 *   <li>The client projections ({@link #acceptProjections}, {@link #projection},
 *       {@link #clearProjections}): what the server sent in its {@link SpeciesSyncPayload}, kept
 *       apart from the records, so in an integrated game the payload never replaces the records
 *       that the server reads.</li>
 * </ul>
 *
 * <p>Thread-safe. Each load, with its fossil depths, is one immutable snapshot, published through
 * one {@code volatile} write, so a reader on any thread (the server thread, a worldgen thread, or
 * a client thread in an integrated game) sees the whole old load or the whole new one, never a
 * mix. {@link #get} takes no lock and, after its first call for a missing type in a load, neither
 * allocates nor logs. Calls to {@link #replace} are serialised. The projections are one immutable
 * map, also published through one {@code volatile} write. A null argument throws a
 * {@link NullPointerException}.
 */
public final class SpeciesRegistry {
    private static final Object REPLACE_LOCK = new Object();
    private static final Consumer<String> MISSING_LOG =
            message -> Constants.LOG.warn("{}", message);

    /** Before the first load: no record, generation 0. */
    private static volatile Snapshot current = new Snapshot(Map.of(), 0);

    /** The projections that the server sent, by entity type; empty when none came. */
    private static volatile Map<EntityType<?>, SpeciesProjection> projections = Map.of();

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
     * empty. Package-private for {@code SpeciesReloadTest}, which builds one at generation 0.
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
    }

    // The client projection. The server builds the sync payload from the current load; a client
    // keeps what it received in a field of its own, so in an integrated game the payload never
    // replaces the records that the server reads through get.

    /**
     * Returns the payload that tells a client the breeding switch,
     * {@link NublarFeatures#breeding()} at this call, and the projection of each record of the
     * current load, with its base height, its fossil period, the median of each colour layer that
     * names one (the recolour of a clone's layers reads it, F1.5 Task 8c) and the painted colour of
     * each colour layer ({@link SpeciesProjection#paintedOf}). Server side: the
     * loaders call it when a player joins and after {@code /reload}. A load with more than
     * {@link SpeciesSyncPayload#MAX_SPECIES} records sends that many and logs one warning. The
     * medians stop at {@link SpeciesSyncPayload#MAX_MEDIANS} in all: a species whose medians no
     * longer fit still sends every layer key and sex. As with the species count, the byte limit
     * stops the list at a whole projection, never partway through a species.
     *
     * @return a new payload
     * @throws IllegalStateException if the switch needs the common file before the loader loads it
     */
    public static SpeciesSyncPayload syncPayload() {
        Map<EntityType<?>, SpeciesData> records = current.records;
        List<SpeciesProjection> species = new ArrayList<>(records.size());
        int medianBudget = SpeciesSyncPayload.MAX_MEDIANS;
        int mediansLeftOut = 0;
        int bytesLeft = SpeciesSyncPayload.MAX_PROJECTION_BYTES;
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
            float height = (float) data.growth().baseHeightBlocks();
            SpeciesProjection projection = new SpeciesProjection(EntityType.getKey(entry.getKey()),
                    height, data.fossil().period(), layersOf(data, includeMedians),
                    data.look().eggModel(), data.look().eggTint(),
                    data.breeding().labHatchSuccess());
            bytesLeft -= projection.encodedBytes();
            if (bytesLeft < 0) {
                Constants.LOG.warn("The species sync fits {} of {} records in {} bytes",
                        species.size(), records.size(), SpeciesSyncPayload.MAX_PROJECTION_BYTES);
                break;
            }
            if (includeMedians) {
                medianBudget -= count;
            } else {
                mediansLeftOut += count;
            }
            species.add(projection);
        }
        if (mediansLeftOut > 0) {
            Constants.LOG.warn("The species sync leaves out {} layer medians over its limit of {};"
                    + " those layers of a clone take the rolled hue only on clients",
                    mediansLeftOut, SpeciesSyncPayload.MAX_MEDIANS);
        }
        return new SpeciesSyncPayload(NublarFeatures.breeding(), species);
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

    /**
     * Returns every projection that the server sent, by entity type: an immutable map. Each sync
     * makes another map, so a screen sees a data pack reload as another one ({@code !=}). Client
     * side; safe to call every frame.
     *
     * @return the projections; empty before the first sync
     */
    public static Map<EntityType<?>, SpeciesProjection> projections() {
        return projections;
    }

    /** Removes the projections that the server sent; a client calls it when it leaves a server. */
    public static void clearProjections() {
        projections = Map.of();
    }
}
