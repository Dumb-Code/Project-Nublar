package net.dumbcode.projectnublar.api.dinosaur;

/** The source of the hatch chance carried by a dinosaur egg. */
public enum EggOrigin {
    /** A printed egg uses the species' lab rate. */
    LAB,
    /** A bred egg uses the rate on the animal card. */
    NEST
}
