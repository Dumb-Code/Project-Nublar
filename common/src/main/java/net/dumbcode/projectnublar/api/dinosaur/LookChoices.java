package net.dumbcode.projectnublar.api.dinosaur;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The looks that a genome picked from the Edit tab's lists ({@link LookChoice}), each empty when
 * not picked. The Triceratops lists its horns ({@link HornLook}). Later packages fill the other
 * lists (decision 12): the variants with F2.2, the special genes with F2.7. Immutable.
 *
 * @param phenotype the Phenotype gene's picks (D811); {@link Phenotype#NONE} when none
 * @param hornSet the Triceratops horn set
 * @param hornColour the Triceratops horn colour
 * @param yellowTips whether the horns of the Triceratops have yellow tips; empty for no pick, and
 *     then the hatch rolls them
 * @param specialGenes the special genes, at most {@link #MAX_SPECIAL_GENES}
 */
public record LookChoices(
        Phenotype phenotype,
        Optional<String> hornSet,
        Optional<String> hornColour,
        Optional<Boolean> yellowTips,
        List<String> specialGenes) {
    /** The most special genes a genome holds: one per special slot. */
    public static final int MAX_SPECIAL_GENES = 3;

    /** Nothing picked. */
    public static final LookChoices NONE =
            new LookChoices(Phenotype.NONE, Optional.empty(), Optional.empty(), List.of());

    /**
     * The saved form: {@code phenotype}, {@code hornSet}, {@code hornColour}, {@code yellowTips}
     * and {@code specialGenes}, each optional. A list of more than {@link #MAX_SPECIAL_GENES}
     * special genes, or an id longer than {@link VariantLayer#MAX_ID_LENGTH}, fails the decode.
     */
    public static final Codec<LookChoices> CODEC =
            RecordCodecBuilder.create(instance ->
                    instance.group(
                                    Phenotype.CODEC
                                            .optionalFieldOf("phenotype", Phenotype.NONE)
                                            .forGetter(LookChoices::phenotype),
                                    VariantLayer.ID
                                            .optionalFieldOf("hornSet")
                                            .forGetter(LookChoices::hornSet),
                                    VariantLayer.ID
                                            .optionalFieldOf("hornColour")
                                            .forGetter(LookChoices::hornColour),
                                    Codec.BOOL
                                            .optionalFieldOf("yellowTips")
                                            .forGetter(LookChoices::yellowTips),
                                    VariantLayer.ID
                                            .sizeLimitedListOf(MAX_SPECIAL_GENES)
                                            .optionalFieldOf("specialGenes", List.of())
                                            .forGetter(LookChoices::specialGenes))
                            .apply(instance, LookChoices::new));

    /**
     * Checks the components and copies the special genes.
     *
     * @throws NullPointerException if a component or a special gene is null
     * @throws IllegalArgumentException if there are more than {@link #MAX_SPECIAL_GENES} special
     *     genes, or an id is empty or longer than {@link VariantLayer#MAX_ID_LENGTH}, which the
     *     codec would refuse to save
     */
    public LookChoices {
        Objects.requireNonNull(phenotype, "phenotype");
        Objects.requireNonNull(hornSet, "hornSet");
        Objects.requireNonNull(hornColour, "hornColour");
        Objects.requireNonNull(yellowTips, "yellowTips");
        specialGenes = List.copyOf(specialGenes);
        if (specialGenes.size() > MAX_SPECIAL_GENES) {
            throw new IllegalArgumentException(
                    "At most " + MAX_SPECIAL_GENES + " special genes: " + specialGenes);
        }
        hornSet.ifPresent(id -> VariantLayer.checkId("hornSet", id));
        hornColour.ifPresent(id -> VariantLayer.checkId("hornColour", id));
        for (String gene : specialGenes) {
            VariantLayer.checkId("specialGene", gene);
        }
    }

    /**
     * Makes the looks with no pick of the yellow tips. The record names the components.
     *
     * @throws NullPointerException if a component or a special gene is null
     * @throws IllegalArgumentException if an id or the number of special genes is one that the
     *     record refuses
     */
    public LookChoices(
            Phenotype phenotype,
            Optional<String> hornSet,
            Optional<String> hornColour,
            List<String> specialGenes) {
        this(phenotype, hornSet, hornColour, Optional.empty(), specialGenes);
    }

    /**
     * Returns these looks with other picks of the Phenotype gene; every other pick stays.
     *
     * @param picks the picks
     * @return the new looks; these do not change
     */
    public LookChoices withPhenotype(Phenotype picks) {
        return new LookChoices(picks, hornSet, hornColour, yellowTips, specialGenes);
    }

    /**
     * Returns the looks that a bred young takes over from this parent: without the pigment pick and
     * the pick of the yellow tips. The young has the pigment genes of both parents, not a pick.
     *
     * @return the new looks; these do not change
     */
    LookChoices forBredYoung() {
        return new LookChoices(
                phenotype.withPigment(null), hornSet, hornColour, Optional.empty(), specialGenes);
    }
}
