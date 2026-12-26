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

    /**
     * When true, herd travel rows use the tight spacing everywhere (3.2 for Gallimimus) instead of the open
     * spacing in open ground (4.2), so the lead can compare the two (plan review decision 9). Server side.
     */
    public static volatile boolean fixedTravelSpacing = false;

    private DebugFlags() {
    }

    /**
     * Puts the server's switches back. The entry point of each loader calls it when a server has stopped, so
     * in single player they do not go on in the next world.
     */
    public static void forgetServer() {
        fixedTravelSpacing = false;
    }
}
