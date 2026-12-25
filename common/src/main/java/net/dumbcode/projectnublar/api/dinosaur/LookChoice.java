package net.dumbcode.projectnublar.api.dinosaur;

/**
 * A look of the animal that the player picks from a list in the Edit tab, not a gene of the gene
 * registry (decision 11). Each has its own gate; {@link LookChoices} holds what a genome picked.
 */
public enum LookChoice {
    /**
     * The Phenotype gene (D811): the variant picks; it takes the place of the skin variant list.
     */
    PHENOTYPE,
    /** The Triceratops horn set. */
    HORN_SET,
    /** The Triceratops horn colour. */
    HORN_COLOUR,
    /** The yellow tips of the Triceratops horns. */
    YELLOW_TIPS,
    /** A special gene. */
    SPECIAL_GENE
}
