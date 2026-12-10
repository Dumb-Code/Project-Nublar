package net.dumbcode.projectnublar.api.dinosaur;

/**
 * The gender that the player picks for a genome in the Sequencer's Edit tab. The hatch roll turns
 * it into a {@link Gender}; whether the pick is sure depends on the drive's DNA of the base
 * dinosaur.
 */
public enum GenderChoice {
    /** The player asks for a male. */
    MALE,
    /** The player asks for a female. */
    FEMALE,
    /** The player leaves the gender to chance. */
    RANDOM
}
