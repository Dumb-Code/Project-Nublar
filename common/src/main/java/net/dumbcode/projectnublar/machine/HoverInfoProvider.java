package net.dumbcode.projectnublar.machine;

import java.util.function.Consumer;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Something that a player can look at to see its hover box: the few lines near the crosshair
 * that tell its state. Machines and generators give their lines here; feeders (F3.3) and
 * dinosaurs (F2.0) come later.
 * <p>
 * While the box shows, the client asks {@link #hoverLinesKey} and {@link #heldPart} at each client
 * tick and asks for the lines again only when one of them changes, so a steady box builds no text.
 * An implementation reads only the values that the client has: the fields that the server syncs.
 * A line's colour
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

    /**
     * Gives the hover box lines for a player who holds a part of this build. The default ignores
     * the part: only something that is built from parts has a line that depends on it.
     *
     * @param lines takes each line in order
     * @param gameTime the client level's game time
     * @param heldPart the {@link #heldPart} of the player who looks
     */
    default void addHoverLines(Consumer<Component> lines, long gameTime, int heldPart) {
        addHoverLines(lines, gameTime);
    }

    /**
     * Returns the index of the part of this build that the player holds in the main hand, else in
     * the off hand, or {@link MachineAssembly#NO_PART}. It must not allocate or box.
     *
     * @param viewer the player who looks
     * @return the part index; the default holds none
     */
    default int heldPart(Player viewer) {
        return MachineAssembly.NO_PART;
    }

    /**
     * Returns a value that changes whenever the lines of {@link #addHoverLines} would change, so
     * the client builds the lines again only then. It must not allocate or box.
     * <p>
     * The default returns {@code gameTime}, so the lines are built at every client tick; an
     * implementation overrides it to build them less often.
     *
     * @param gameTime the client level's game time
     * @return the key of the lines now
     */
    default long hoverLinesKey(long gameTime) {
        return gameTime;
    }
}
