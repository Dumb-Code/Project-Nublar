package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/**
 * What one copy of a pigment gene can be: normal, or one of 14 conditions that change the colours
 * of an animal, for example a white albino. The conditions of one gene stand in the order of the
 * gene's list: of two that are equally rare, the first one shows ({@link PigmentGenes#shown}).
 */
public enum PigmentCondition implements StringRepresentable {
    /** No condition: the copy that every gene can have. */
    NORMAL(null, null),
    /** No dark pigment and no other colour: a white animal. */
    ALBINO(PigmentGene.DARK, PigmentTier.RARE),
    /** No dark pigment; the yellow and the red stay. */
    AMELANISTIC(PigmentGene.DARK, PigmentTier.RARE),
    /** Almost no dark pigment: a very pale animal. */
    INO(PigmentGene.DARK, PigmentTier.RARE),
    /** Less dark pigment: a lighter animal. */
    HYPOMELANISTIC(PigmentGene.DARK, PigmentTier.COMMON),
    /** A washed-out, sandy animal. */
    ISABELLINE(PigmentGene.DARK, PigmentTier.UNCOMMON),
    /** More dark pigment: a dark animal. */
    MELANISTIC(PigmentGene.DARK, PigmentTier.COMMON),
    /** No yellow pigment. */
    AXANTHIC(PigmentGene.YELLOW, PigmentTier.RARE),
    /** More yellow pigment. */
    XANTHIC(PigmentGene.YELLOW, PigmentTier.UNCOMMON),
    /** A blue-green shift. */
    CYAN(PigmentGene.YELLOW, PigmentTier.VERY_RARE),
    /** No red pigment. */
    ANERYTHRISTIC(PigmentGene.RED, PigmentTier.RARE),
    /** More red pigment. */
    ERYTHRISTIC(PigmentGene.RED, PigmentTier.COMMON),
    /** No pigment cells in the skin: a white animal with normal eyes. */
    LEUCISTIC(PigmentGene.CELLS, PigmentTier.RARE),
    /** White patches with no pigment cells. */
    PIEBALD(PigmentGene.CELLS, PigmentTier.UNCOMMON),
    /** The dark patterns spread over the skin. */
    ABUNDANT(PigmentGene.CELLS, PigmentTier.UNCOMMON);

    /** The saved form: the lower-case name. */
    public static final EnumCodec<PigmentCondition> CODEC =
            StringRepresentable.fromEnum(PigmentCondition::values);

    private final String serializedName = name().toLowerCase(Locale.ROOT);
    private final @Nullable PigmentGene gene;
    private final @Nullable PigmentTier tier;

    PigmentCondition(@Nullable PigmentGene gene, @Nullable PigmentTier tier) {
        this.gene = gene;
        this.tier = tier;
    }

    /** Returns the gene that this is a condition of; null for {@link #NORMAL}, which all have. */
    public @Nullable PigmentGene gene() {
        return gene;
    }

    /** Returns how rare the condition is; null for {@link #NORMAL}. */
    public @Nullable PigmentTier tier() {
        return tier;
    }

    /** Returns true if a copy of {@code gene} can be this: normal, or a condition of that gene. */
    boolean fits(PigmentGene gene) {
        return this == NORMAL || this.gene == gene;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
