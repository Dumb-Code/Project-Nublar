package net.dumbcode.projectnublar.entity.dinosaur;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.GeneFactors;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariant;
import net.dumbcode.projectnublar.api.dinosaur.NamedVariantPreview;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.registry.GeneInit;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Tells a pack author which genes of a named variant the slider range cuts (F1.5b Task 26): one
 * info line per such variant ({@link NamedVariantPreview#logLine}), at each load of the species
 * data and each time that {@code editing.slider_range.at_full} changes.
 *
 * <p>Thread-safe: a species load runs on the server thread, and a change of the server file can
 * come from the thread of the file watcher.
 */
public final class NamedVariantLog {
    /**
     * The mod's logger. {@code Constants.LOG} is the same one, but a read of it would close a new
     * package cycle; the name is a compile-time constant, which makes no dependency.
     */
    private static final Logger LOG = LoggerFactory.getLogger(Constants.MOD_NAME);

    private static final Consumer<String> TO_LOG = line -> LOG.info("{}", line);

    /** Receives each line: the mod's log, or the receiver of {@link #runWithOutput}. */
    private static volatile Consumer<String> output = TO_LOG;

    /** What the last log read; null before the first one. */
    private static @Nullable Source lastLogged;

    private NamedVariantLog() {
        throw new AssertionError("No NamedVariantLog instances");
    }

    /**
     * Logs the lines of the loaded species, when the species load or the slider range is not the
     * one of the last log. Does nothing while the server file is not loaded: at a world start the
     * data packs load first, and the load of the file then logs them. The set-up of each loader
     * adds it one time per game to {@code RuleReloads.onChange}, after {@code ColourConfigCheck},
     * which can load the species again.
     */
    public static synchronized void log() {
        if (!NublarConfig.SERVER_SPEC.isLoaded()) {
            return;
        }
        int sliderRange = NublarConfig.editing().gates().sliderRangeAtFull();
        // One load: a load on another thread can come between the two reads, and each load
        // raises the generation, so an equal generation after the read means the same load.
        int generation;
        Collection<SpeciesData> records;
        do {
            generation = SpeciesRegistry.generation();
            records = SpeciesRegistry.records().values();
        } while (generation != SpeciesRegistry.generation());
        var source = new Source(generation, sliderRange);
        if (source.equals(lastLogged)) {
            return;
        }
        lastLogged = source;

        List<SpeciesData> loaded =
                records.stream().sorted(Comparator.comparing(SpeciesData::entityType)).toList();
        for (SpeciesData species : loaded) {
            for (NamedVariant variant : species.look().namedVariants()) {
                NamedVariantPreview.logLine(
                                species.entityType().getPath(),
                                variant,
                                sliderRange,
                                (gene, percent) -> effectOf(species, gene, percent))
                        .ifPresent(output);
            }
        }
    }

    /**
     * Runs an action, and gives the lines that it would log to a receiver in place of the mod's
     * log. For GameTests.
     *
     * @param receiver receives each line during the action
     * @param action the action, such as a load of the species data
     */
    public static void runWithOutput(Consumer<String> receiver, Runnable action) {
        output = Objects.requireNonNull(receiver, "receiver");
        try {
            action.run();
        } finally {
            output = TO_LOG;
        }
    }

    /**
     * Returns what a gene at a percent does to an adult of a species, from the rule that the animal
     * itself uses. Only the social gene has such a rule today ({@link
     * GenomeEffects#groupCapacity}); the others get theirs with their readers (F2.0).
     *
     * @param species the species record
     * @param gene the gene's name, such as {@code social}
     * @param appliedPercent the gene's percent
     * @return the effect in plain English; empty for a gene with no reader, and for the social gene
     *     of a species that forms no groups
     * @throws NullPointerException if {@code species} or {@code gene} is null
     */
    public static Optional<String> effectOf(
            SpeciesData species, String gene, double appliedPercent) {
        Objects.requireNonNull(species, "species");
        Objects.requireNonNull(gene, "gene");
        boolean setsGroupSize =
                gene.equals(GeneInit.SOCIAL.getId().getPath())
                        && species.carriedOver().canFormGroup();
        if (!setsGroupSize) {
            return Optional.empty();
        }
        double factor = GeneFactors.factorOf(appliedPercent, 1);
        int capacity = GenomeEffects.groupCapacity(species.group().groupSizeMax(), factor);
        return Optional.of("group size up to " + capacity);
    }

    /**
     * What the lines of one log come from.
     *
     * @param speciesLoad the generation of the species records
     * @param sliderRange the slider range at 100 % DNA
     */
    private record Source(int speciesLoad, int sliderRange) {}
}
