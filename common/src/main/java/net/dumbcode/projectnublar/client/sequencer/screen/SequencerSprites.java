package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;

/** The textures and GUI sprites of the Sequencer screen frame. */
final class SequencerSprites {
    /** The frame art: the frame at the top half, the tabs, lines and corner piece below it. */
    static final Identifier FRAME = Constants.modLoc("textures/gui/sequencer.png");

    /** The ring arcs and the "PN" logo. */
    static final Identifier CENTER = Constants.modLoc("textures/gui/center_pieces.png");

    /** The brighter tab shape of the chosen tab (Task 14, a recolour of the frame's tab). */
    static final Identifier TAB_SELECTED = sprite("tab_selected");

    /** The light over a tab under the mouse or with keyboard focus: the tab shape, white 9 %. */
    static final Identifier TAB_HOVER = sprite("tab_hover");

    /** The short cyan line under the chosen tab's name. */
    static final Identifier MARKER_LINE = sprite("marker_line");

    /** The size of {@link #FRAME} in pixels. */
    static final int FRAME_TEXTURE_WIDTH = 351;

    /** The size of {@link #FRAME} in pixels. */
    static final int FRAME_TEXTURE_HEIGHT = 398;

    /** The size of {@link #CENTER} in pixels. */
    static final int CENTER_TEXTURE_WIDTH = 525;

    /** The size of {@link #CENTER} in pixels. */
    static final int CENTER_TEXTURE_HEIGHT = 350;

    private SequencerSprites() {
        throw new AssertionError("no instances");
    }

    private static Identifier sprite(String name) {
        return Constants.modLoc("sequencer/" + name);
    }
}
