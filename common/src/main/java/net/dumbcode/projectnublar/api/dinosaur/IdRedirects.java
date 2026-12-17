package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Map;
import java.util.Objects;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.minecraft.resources.Identifier;

/**
 * Old id to new id for renamed species and genes, so that saved data with an old id still loads.
 *
 * <p>The saved-data codecs pass each saved species id and gene name through this class before
 * they look it up: the entity type ids of {@link DinoData} and {@link DNAData}, and the gene names
 * of {@link DinoData}, {@link CloneVariation} and the {@code gene_data} files. A rename adds one
 * entry, old id to new id, to the table of its kind. A lookup takes one step, so a second rename of
 * the same species or gene also points the older entries at the newest id. Two old genes can point
 * at one gene; {@link #putMerged} then joins their values.
 *
 * <p>Immutable and thread-safe. No argument may be null.
 */
public final class IdRedirects {
    /**
     * Saved species (entity type) id to the id it has now. Package-private so that the entity type
     * id codec of {@link DinoData} can pass it to {@link #species(Identifier, Map)}.
     */
    static final Map<Identifier, Identifier> SPECIES = Map.of();

    /** Saved gene name to the name it has now: the genes that D889 merged. */
    private static final Map<String, String> GENES =
            Map.of("egg_clutch", "fertility", "herd_size", "social", "pack_size", "social");

    private IdRedirects() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the current id of a saved species id.
     *
     * @param saved the entity type id read from saved data
     * @return the new id when the species was renamed, otherwise {@code saved}
     */
    public static Identifier species(Identifier saved) {
        return species(saved, SPECIES);
    }

    /**
     * Returns the current id of a saved species id in {@code table}; {@link #species(Identifier)}
     * passes {@link #SPECIES}, and a test passes a table of its own.
     *
     * @param saved the entity type id read from saved data
     * @param table old id to new id
     * @return the new id when {@code table} has {@code saved}, otherwise {@code saved}
     */
    static Identifier species(Identifier saved, Map<Identifier, Identifier> table) {
        Objects.requireNonNull(saved, "saved");
        return table.getOrDefault(saved, saved);
    }

    /**
     * Returns the current name of a saved gene name.
     *
     * @param saved the gene name read from saved data
     * @return the new name when the gene was renamed, otherwise {@code saved}
     */
    public static String gene(String saved) {
        Objects.requireNonNull(saved, "saved");
        return GENES.getOrDefault(saved, saved);
    }

    /**
     * Puts {@code value} under {@code gene}. When the gene is there already, because two saved
     * names are one gene now, it keeps the value farther from 0, and the larger one on a tie, so
     * the order of the saved names does not matter.
     *
     * @param genes the values read so far; changed in place
     * @param gene the gene that the saved name has now
     * @param value the value read from saved data
     */
    public static void putMerged(Map<Genes.Gene, Double> genes, Genes.Gene gene, double value) {
        Objects.requireNonNull(gene, "gene");
        genes.merge(gene, value, IdRedirects::fartherFromZero);
    }

    private static double fartherFromZero(double first, double second) {
        int order = Double.compare(Math.abs(first), Math.abs(second));
        if (order == 0) {
            return Math.max(first, second);
        }
        return order > 0 ? first : second;
    }
}
