package net.dumbcode.projectnublar.api.fossil;

import it.unimi.dsi.fastutil.objects.Object2IntArrayMap;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntMaps;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * Immutable fossil generation data shared by worldgen workers after a server data reload.
 *
 * @param species eligible species in id order
 * @param bands the configured column bands by period
 * @param maxPeriodRarity the highest rarity among eligible species, or zero for an empty table
 */
public record FossilTable(List<Entry> species, Map<DepthBand, Band> bands, double maxPeriodRarity) {
    private static final List<DepthBand> PERIODS = List.of(DepthBand.values());
    /** The table used before the server has loaded its data and common config. */
    public static final FossilTable EMPTY = new FossilTable(List.of(), Map.of(), 0);
    private static volatile FossilTable current = EMPTY;

    /** Copies the entries in id order and retains an immutable copy of the bands. */
    public FossilTable {
        species = species.stream().sorted(Comparator.comparing(Entry::species)).toList();
        bands = Map.copyOf(bands);
    }

    /** Joins one load of species, sets and period settings, reporting each omitted species once. */
    public static FossilTable build(Collection<SpeciesData> records, Map<Identifier, FossilSet> sets,
                                   Map<String, Band> periodBands,
                                   ToDoubleFunction<String> periodRarity, Consumer<String> log) {
        Map<DepthBand, Band> bands = new EnumMap<>(DepthBand.class);
        for (DepthBand period : PERIODS) {
            Band band = periodBands.get(period.getSerializedName());
            if (band != null) {
                bands.put(period, band);
            }
        }
        List<Entry> species = new ArrayList<>();
        Map<Identifier, Set<String>> warned = new HashMap<>();
        double maxRarity = 0;
        for (SpeciesData record : records) {
            Identifier id = record.entityType();
            SpeciesData.Fossil fossil = record.fossil();
            Band depth = fossil.depthMin().isPresent() && fossil.depthMax().isPresent()
                    ? new Band(fossil.depthMin().orElseThrow(), fossil.depthMax().orElseThrow())
                    : periodBands.get(fossil.period());
            String setName = fossil.fossilSet().orElse(null);
            Identifier setId = setName == null ? null : Identifier.tryParse(setName);
            FossilSet set = setId == null ? null : sets.get(setId);
            if (depth == null) {
                log.accept("Species " + id + " left out of fossil table: no fossil depth");
            } else if (setName == null) {
                log.accept("Species " + id + " left out of fossil table: missing fossil_set");
            } else if (set == null) {
                log.accept("Species " + id + " left out of fossil table: unknown set " + setName);
            } else if (SpeciesPieces.of(id).isEmpty()) {
                log.accept("Species " + id + " left out of fossil table: no block pieces");
            } else {
                for (FossilSet.Entry piece : set.pieces()) {
                    if (SpeciesPieces.blockPiece(id, piece.piece()) == null
                            && warned.computeIfAbsent(setId, ignored -> new HashSet<>())
                                    .add(piece.piece())) {
                        log.accept("Fossil set " + setId + " piece " + piece.piece()
                                + " has no block for " + id + "; its positions stay host stone");
                    }
                }
                double rarity = periodRarity.applyAsDouble(fossil.period());
                species.add(new Entry(id, depth, rarity, biomePercent(fossil), set,
                        fossil.amberWeight().orElse(0.0)));
                maxRarity = Math.max(maxRarity, rarity);
            }
        }
        return new FossilTable(species, bands, maxRarity);
    }

    private static Object2IntMap<BiomeGroup> biomePercent(SpeciesData.Fossil fossil) {
        var percents = new Object2IntArrayMap<BiomeGroup>();
        fossil.biomes().forEach((name, percent) -> {
            BiomeGroup group = BiomeGroup.byName(name);
            if (group != null) {
                percents.put(group, percent.intValue());
            }
        });
        return percents;
    }

    /** Returns a caller-owned list of species with a positive percentage at this depth and group. */
    public List<Entry> validAt(int y, BiomeGroup group) {
        List<Entry> matches = new ArrayList<>(species.size());
        for (int i = 0; i < species.size(); i++) {
            Entry entry = species.get(i);
            if (contains(entry.depth(), y) && entry.biomePercent().getOrDefault(group, 0) > 0) {
                matches.add(entry);
            }
        }
        return matches;
    }

    /** Returns the period of this layer, or null outside the configured bands. */
    public @Nullable DepthBand depthBandAt(int y) {
        for (int i = 0; i < PERIODS.size(); i++) {
            DepthBand period = PERIODS.get(i);
            Band band = bands.get(period);
            if (band != null && contains(band, y)) {
                return period;
            }
        }
        return null;
    }

    private static boolean contains(Band band, int y) {
        return y >= band.minY() && y <= band.maxY();
    }

    /** Returns the last snapshot published on the reload apply thread. */
    public static FossilTable current() {
        return current;
    }

    /** Makes one complete immutable snapshot visible to all readers. */
    public static void publish(FossilTable table) {
        current = Objects.requireNonNull(table);
    }

    /**
     * One species eligible for fossil generation.
     *
     * @param species the species entity id
     * @param depth the species' inclusive fossil layers
     * @param periodRarity the rarity configured for the species' period
     * @param biomePercent the species' percentage in each listed biome group
     * @param set the pieces drawn for this species
     * @param amberWeight the relative weight for amber selection
     */
    public record Entry(Identifier species, Band depth, double periodRarity,
                        Object2IntMap<BiomeGroup> biomePercent, FossilSet set, double amberWeight) {
        /** Retains an immutable biome map and requires the joined species data. */
        public Entry {
            Objects.requireNonNull(species);
            Objects.requireNonNull(depth);
            biomePercent = Object2IntMaps.unmodifiable(new Object2IntArrayMap<>(biomePercent));
            Objects.requireNonNull(set);
        }

        /** Creates an entry from biome percentages supplied as a regular map. */
        public Entry(Identifier species, Band depth, double periodRarity,
                     Map<BiomeGroup, Integer> biomePercent, FossilSet set, double amberWeight) {
            this(species, depth, periodRarity, new Object2IntArrayMap<>(biomePercent),
                    set, amberWeight);
        }
    }
}
