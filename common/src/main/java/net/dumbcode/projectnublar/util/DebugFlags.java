package net.dumbcode.projectnublar.util;

/**
 * Switches for measuring, toggled in game and never saved. They live in common code so items can flip
 * them without loading client classes.
 */
public final class DebugFlags {

    /**
     * When true, every dinosaur draws the base layer file of its skin set alone, with no colour, to measure what
     * its finished skin costs. Client side.
     */
    public static volatile boolean skipDinoColourLayers = false;

    /**
     * When true, a dinosaur also draws the sides of its boxes that nothing can see, to compare the two pictures.
     * Client side.
     */
    public static volatile boolean drawHiddenSides = false;

    private DebugFlags() {
    }
}
