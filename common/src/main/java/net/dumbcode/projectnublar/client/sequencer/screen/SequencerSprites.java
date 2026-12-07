package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;

/** The textures and GUI sprites of the Sequencer screen frame and its slot guidance. */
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

    /** The amber glow around a 21 px slot box, the peak of its pulse (Task 14). */
    static final Identifier GLOW_SLOT = sprite("glow_slot");

    /** The faint icon of the empty drive slot: the Hard Drive at full alpha. */
    static final Identifier SLOT_DRIVE = sprite("slot_drive");

    /** The faint icon of the empty input slot: a full test tube. */
    static final Identifier SLOT_SAMPLE = sprite("slot_sample");

    /** The faint icon of the empty leftover slot: an empty test tube. */
    static final Identifier SLOT_LEFTOVER = sprite("slot_leftover");

    /** The white cut-corner mask of the status chip. */
    static final Identifier CHIP_FRAME = sprite("chip_frame");

    /** The amber "!" of the chip: an input needed next or a fault. */
    static final Identifier CHIP_ALERT = sprite("chip_alert");

    /** The green tick of the chip: a finished run. */
    static final Identifier CHIP_TICK = sprite("chip_tick");

    /** The cyan run icons that a running chip steps through. */
    static final Identifier RUN_SQUARE = sprite("run_square");

    /** The cyan run icons that a running chip steps through; the icon at rest. */
    static final Identifier RUN_CIRCLE = sprite("run_circle");

    /** The cyan run icons that a running chip steps through. */
    static final Identifier RUN_DIAMOND = sprite("run_diamond");

    /** The event message frame of the standard contrast level. */
    static final Identifier MESSAGE_FRAME = sprite("message_frame");

    /** The cyan accent of a DNA event message. */
    static final Identifier MESSAGE_ACCENT = sprite("message_accent");

    /** The cyan outline that grows from a clicked slot to its pop-up. */
    static final Identifier POPUP_OUTLINE = sprite("popup_outline");

    /** The frame of a slot pop-up: the shared machine dialog of F1.10. */
    static final Identifier SLOT_DIALOG = Constants.modLoc("machine/slot_dialog");

    /** The 18 px slot well of the pop-up's slots: vanilla's container slot. */
    static final Identifier SLOT_WELL = Identifier.withDefaultNamespace("container/slot");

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
