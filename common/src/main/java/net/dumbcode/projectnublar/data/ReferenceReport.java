package net.dumbcode.projectnublar.data;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.SpecialGenes;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesValidation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * The one report of the bad references of a data load: a name in a species file or in its diet file
 * that names nothing. The log gets one error line per species, and one per named variant, with
 * every bad reference in it: {@code <id>: <n> bad references: <file> <path> <value> (<reason>);
 * ...}. The id of a named variant is {@code <species id>/<variant id>}. A species with none gets no
 * line.
 *
 * <p>Checked are {@code behaviour.default_special_gene}, {@code body.weight_class}, {@code
 * fossil.fossil_set}, the {@code skin} of each named variant, {@code diet.diet}, and every item of
 * the diet file that the species file names, also when the species file itself does not load. A
 * diet file that did not load counts as missing; {@code projectnublar:none} is the name for no
 * diet. A diet file that no species names is in no line. The report only names the faults: each
 * listener keeps its own fallback.
 *
 * <p>The species listener and the diet listener each store the faults of their last apply, in any
 * order. {@link #afterReload()} runs when both are done, so the two lists are of one load.
 *
 * <p>Thread-safe: each list is immutable and published through one {@code volatile} write. The
 * writers and the report run one after the other, on the thread that drives the load.
 */
public final class ReferenceReport {
    private static volatile SpeciesFaults speciesFaults = SpeciesFaults.NONE;

    /** The diet id of a species that eats nothing, as the fallback record names it. */
    private static final Identifier NO_DIET = SpeciesData.FALLBACK.diet().diet();

    /** The faults of each loaded diet file, by file id; null while no diet load has finished. */
    private static volatile @Nullable Map<Identifier, List<Fault>> dietFaults;

    /** The lines of the last report; empty before the first one. */
    private static volatile List<String> lastReport = List.of();

    private ReferenceReport() {
        throw new AssertionError("No ReferenceReport instances");
    }

    /**
     * Builds and logs the report of the data load that just ended. It reads no item component:
     * NeoForge binds these after the load.
     */
    public static void afterReload() {
        List<String> report = lines(speciesFaults, dietFaults);
        lastReport = report;
        report.forEach(line -> Constants.LOG.error("{}", line));
    }

    /** Returns whether the stored faults give other lines than the last report had. */
    static boolean differsFromLastReport() {
        return !lines(speciesFaults, dietFaults).equals(lastReport);
    }

    /** Replaces the faults of the species files, after an apply of their listener. */
    static void storeSpeciesFaults(SpeciesFaults faults) {
        speciesFaults = Objects.requireNonNull(faults, "faults");
    }

    /**
     * Forgets the diet files, before an apply of their listener. Until {@link #storeDietFaults}
     * runs, the report checks no diet.
     */
    static void clearDietFaults() {
        dietFaults = null;
    }

    /**
     * Replaces the faults of the diet files, after an apply of their listener.
     *
     * @param faults the faults of each diet file that loaded, by file id; an empty list for a file
     *     with none, because a file with no entry counts as missing
     */
    static void storeDietFaults(Map<Identifier, List<Fault>> faults) {
        dietFaults = copyOf(faults);
    }

    /**
     * Returns the description id of every registered item, such as {@code item.minecraft.beef}: the
     * names that a diet file uses. It reads the whole registry, so call it once per load.
     */
    static Set<String> itemDescriptionIds() {
        return BuiltInRegistries.ITEM.stream()
                .map(Item::getDescriptionId)
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Returns the lines of a report, sorted by id.
     *
     * @param species the faults of the species files
     * @param diets the faults of each loaded diet file, by file id; null to check no diet
     */
    static List<String> lines(SpeciesFaults species, @Nullable Map<Identifier, List<Fault>> diets) {
        Map<String, List<Fault>> faultsById = new TreeMap<>();
        species.byId().forEach((id, faults) -> faultsById.put(id, new ArrayList<>(faults)));
        if (diets != null) {
            species.dietsOf()
                    .forEach((id, uses) -> {
                        Set<Fault> faults = dietFaultsOf(uses, diets);
                        if (!faults.isEmpty()) {
                            faultsById.computeIfAbsent(id, _ -> new ArrayList<>()).addAll(faults);
                        }
                    });
        }
        return faultsById.entrySet().stream()
                .map(entry -> line(entry.getKey(), entry.getValue()))
                .toList();
    }

    /** The diet files that are not there, and the faults in those that are, each one time. */
    private static Set<Fault> dietFaultsOf(List<DietUse> uses, Map<Identifier, List<Fault>> diets) {
        Set<Fault> faults = new LinkedHashSet<>();
        for (DietUse use : uses) {
            List<Fault> inFile = diets.get(use.diet());
            if (inFile != null) {
                faults.addAll(inFile);
            } else if (!use.diet().equals(NO_DIET)) {
                faults.add(
                        new Fault(
                                use.file(),
                                "diet.diet",
                                use.diet().toString(),
                                "no such diet file"));
            }
        }
        return faults;
    }

    private static String line(String id, List<Fault> faults) {
        return id
                + ": "
                + faults.size()
                + " bad references: "
                + faults.stream().map(Fault::text).collect(Collectors.joining("; "));
    }

    private static <K, V> Map<K, List<V>> copyOf(Map<K, ? extends Collection<V>> lists) {
        return lists.entrySet().stream()
                .collect(
                        Collectors.toUnmodifiableMap(
                                Map.Entry::getKey, entry -> List.copyOf(entry.getValue())));
    }

    /**
     * One bad reference.
     *
     * @param file the data file, such as {@code projectnublar:species/velociraptor.json}
     * @param path the path of the key in the file
     * @param value the name that names nothing
     * @param reason what the value must be, or what is wrong
     */
    record Fault(Identifier file, String path, String value, String reason) {
        /** Checks the components. */
        Fault {
            Objects.requireNonNull(file, "file");
            Objects.requireNonNull(path, "path");
            Objects.requireNonNull(value, "value");
            Objects.requireNonNull(reason, "reason");
        }

        private String text() {
            return file + " " + path + " " + value + " (" + reason + ")";
        }
    }

    /**
     * The diet that one species file names.
     *
     * @param file the species file
     * @param diet the id of the diet file
     */
    record DietUse(Identifier file, Identifier diet) {}

    /**
     * The faults of the species files of one load. Immutable.
     *
     * @param byId the faults of each species id and of each named variant's id
     * @param dietsOf the diets that the files of each species id name
     */
    record SpeciesFaults(Map<String, List<Fault>> byId, Map<String, List<DietUse>> dietsOf) {
        /** No fault and no species. */
        static final SpeciesFaults NONE = new SpeciesFaults(Map.of(), Map.of());

        /** Copies both maps. */
        SpeciesFaults {
            byId = copyOf(byId);
            dietsOf = copyOf(dietsOf);
        }
    }

    /**
     * Collects the bad references of the species files of one load. A data pack file and the mod's
     * built-in file that replaces it have one file id: a fault that both have counts one time. Not
     * thread-safe; one per load.
     */
    static final class SpeciesCheck {
        private static final String SPECIAL_GENE_RULE =
                "must be one of " + new TreeSet<>(SpecialGenes.NAMES);

        private final Set<Identifier> fossilSets;
        private final Map<String, Set<Fault>> faults = new HashMap<>();
        private final Map<String, Set<DietUse>> diets = new HashMap<>();

        /**
         * Creates an empty list.
         *
         * @param fossilSets the ids of the loaded fossil sets
         */
        SpeciesCheck(Set<Identifier> fossilSets) {
            this.fossilSets = Set.copyOf(fossilSets);
        }

        /**
         * Checks the special gene, the fossil set and the skins of one decoded file, and keeps the
         * id of its diet file for the report. The load resolves the weight class itself ({@link
         * #addUnknownWeightClass}).
         *
         * @param file the data file
         * @param data its record
         * @return how many of the faults stop the file: the unknown skins
         */
        int check(Identifier file, SpeciesData data) {
            String species = data.entityType().toString();
            diets.computeIfAbsent(species, _ -> new LinkedHashSet<>())
                    .add(new DietUse(file, data.diet().diet()));
            data.behaviour()
                    .defaultSpecialGene()
                    .filter(gene -> !SpecialGenes.NAMES.contains(gene))
                    .ifPresent(gene ->
                            add(
                                    species,
                                    new Fault(
                                            file,
                                            "behaviour.default_special_gene",
                                            gene,
                                            SPECIAL_GENE_RULE)));
            data.fossil()
                    .fossilSet()
                    .filter(set -> !isLoaded(set))
                    .ifPresent(set ->
                            add(
                                    species,
                                    new Fault(
                                            file,
                                            "fossil.fossil_set",
                                            set,
                                            "must be a loaded fossil set")));
            List<SpeciesValidation.UnknownSkin> skins = SpeciesValidation.unknownSkins(data.look());
            for (SpeciesValidation.UnknownSkin unknown : skins) {
                add(
                        species + "/" + unknown.variantId(),
                        new Fault(
                                file,
                                unknown.field(),
                                unknown.skin(),
                                "must be " + unknown.rule()));
            }
            return skins.size();
        }

        /**
         * Adds a {@code body.weight_class} that the load could not resolve.
         *
         * @param file the data file
         * @param species the species id
         * @param weightClass the name in the file
         * @param known the names of the installed weight classes
         */
        void addUnknownWeightClass(
                Identifier file, Identifier species, String weightClass, Set<String> known) {
            add(
                    species.toString(),
                    new Fault(
                            file,
                            "body.weight_class",
                            weightClass,
                            "must be a class of the weight class file " + new TreeSet<>(known)));
        }

        /** Returns the faults found so far, with the diets of each species. */
        SpeciesFaults faults() {
            return new SpeciesFaults(copyOf(faults), copyOf(diets));
        }

        private boolean isLoaded(String fossilSet) {
            return Optional.ofNullable(Identifier.tryParse(fossilSet))
                    .filter(fossilSets::contains)
                    .isPresent();
        }

        private void add(String id, Fault fault) {
            faults.computeIfAbsent(id, _ -> new LinkedHashSet<>()).add(fault);
        }
    }
}
