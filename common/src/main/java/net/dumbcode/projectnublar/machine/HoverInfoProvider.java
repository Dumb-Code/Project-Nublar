package net.dumbcode.projectnublar.machine;

import java.util.function.Consumer;
import net.minecraft.network.chat.Component;

/**
 * Something that a player can look at to see its hover box: the few lines near the crosshair
 * that tell its state. Machines and generators give their lines here; feeders (F3.3) and
 * dinosaurs (F2.0) come later.
 * <p>
 * The client asks for the lines once per client tick while the box shows, so an implementation
 * reads only the values that the client has: the fields that the server syncs. A line's colour
 * comes from its component's style; a line with no colour draws white. The colours below are the
 * shared ones, so every hover box reads the same. No colour is the only cue: a fault line holds
 * the fault's words.
 * <p>
 * Client thread only.
 */
public interface HoverInfoProvider {
    /**
     * The ARGB colour of a fault line, such as "No power" (start value). A component's colour
     * keeps the RGB part ({@code withColor}).
     */
    int FAULT_COLOUR = 0xFFFF5555;
    /** The ARGB colour of a detail line, such as an installed upgrade (start value). */
    int DETAIL_COLOUR = 0xFFAAAAAA;

    /**
     * Gives the hover box lines, top first: the name, then the state, then the details.
     *
     * @param lines    takes each line in order
     * @param gameTime the client level's game time, for values that the client works out from a
     *                 synced clock
     */
    void addHoverLines(Consumer<Component> lines, long gameTime);
}
