package net.dumbcode.projectnublar.api.gene;

/** The kind of value that a gene holds, which decides the control that edits it. */
public enum GeneKind {
    /** A percent change of a stat, edited with a slider. */
    NUMBER,
    /** The layer colours, edited with the colour control. */
    COLOUR,
    /** The gender choice: male, female or random. */
    GENDER
}
