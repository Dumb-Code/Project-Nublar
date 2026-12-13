package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Objects;
import net.dumbcode.projectnublar.api.gene.GeneTable;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.config.NublarConfig;

/**
 * What the edit check ({@link EditRules#check}) knows besides the wish: the drive in the
 * Sequencer's slot, the gene table, the editing values of the server file and the facts of the
 * wish's base species. Immutable.
 *
 * @param drive the drive in the slot; {@link DriveData#EMPTY} when the slot holds none
 * @param table the gene table that names the animals that give each gene
 * @param gates the editing values
 * @param base the facts of the wish's base species
 */
public record EditContext(DriveData drive, GeneTable table, EditGates gates, BaseSpecies base) {
    /**
     * Checks that no component is null.
     *
     * @throws NullPointerException if a component is null
     */
    public EditContext {
        Objects.requireNonNull(drive, "drive");
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(gates, "gates");
        Objects.requireNonNull(base, "base");
    }

    /**
     * Returns the context of the game: {@link GeneTable#current()} and the editing values of the
     * loaded server file.
     *
     * @param drive the drive in the slot; {@link DriveData#EMPTY} when the slot holds none
     * @param base the facts of the wish's base species
     * @return the context
     * @throws IllegalStateException if the server file is not loaded
     */
    public static EditContext of(DriveData drive, BaseSpecies base) {
        return new EditContext(drive, GeneTable.current(), NublarConfig.editing().gates(), base);
    }
}
