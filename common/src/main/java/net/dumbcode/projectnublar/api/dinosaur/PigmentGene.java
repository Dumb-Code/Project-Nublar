package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/**
 * One of the four pigment genes of an animal. An animal has two copies of each ({@link
 * PigmentGenes}); each copy is normal or one of the gene's conditions ({@link PigmentCondition}).
 * The constants stand in the order in which the shown conditions act on a colour.
 */
public enum PigmentGene implements StringRepresentable {
    /** The dark pigment: how much of it the skin has. */
    DARK,
    /** The yellow pigment. */
    YELLOW,
    /** The red pigment. */
    RED,
    /** The pigment cells: where on the body they are. */
    CELLS;

    /** The saved form: the lower-case name. */
    public static final EnumCodec<PigmentGene> CODEC =
            StringRepresentable.fromEnum(PigmentGene::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
