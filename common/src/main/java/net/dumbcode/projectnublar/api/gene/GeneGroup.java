package net.dumbcode.projectnublar.api.gene;

import net.dumbcode.projectnublar.Constants;

/**
 * The group of a gene: the part of the animal that it changes. The Edit tab's gene grid shows each
 * group as one block of bars with its own colour strip, in the order of the constants.
 */
public enum GeneGroup {
    /** Health, regeneration, strength, defense, speed and size. */
    CORE("core"),
    /** Stomach capacity, eat rate, thirst and energy. */
    NEEDS("needs"),
    /** Aggression, intelligence, group sizes, tamability, night activity and stress tolerance. */
    BEHAVIOUR("behaviour"),
    /** Fertility, clutch, gestation, immunity, underwater capacity, heat resistance and jump. */
    BREEDING_SURVIVAL("breeding_survival"),
    /** The colour and the gender. */
    LOOK("look");

    private final String translationKey;

    GeneGroup(String id) {
        this.translationKey = "gene_group." + Constants.MODID + "." + id;
    }

    /**
     * Returns the language key of the group's name, such as {@code gene_group.projectnublar.core}.
     */
    public String translationKey() {
        return this.translationKey;
    }
}
