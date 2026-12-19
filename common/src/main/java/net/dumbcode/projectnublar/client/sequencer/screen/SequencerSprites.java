package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.Constants;
import net.minecraft.resources.Identifier;

/** The textures and GUI sprites of the Sequencer screen frame and its Sequence and Edit tabs. */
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

    /** The amber glow around the Edit tab's "+ Add donor" row, the peak of its pulse. */
    static final Identifier GLOW_BUTTON = sprite("glow_button");

    /** The glow around the Edit tab's open animal picker, the peak of its pulse. */
    static final Identifier GLOW_PANEL = sprite("glow_panel");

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

    /** The red "!" of the chip: a fault that holds the run, no power or a full output (D533). */
    static final Identifier CHIP_ALERT_FAULT = sprite("chip_alert_fault");

    /** The green tick of the chip: a finished run. */
    static final Identifier CHIP_TICK = sprite("chip_tick");

    /** The purple dot of the chip that counts the isolated genes. */
    static final Identifier CHIP_DOT = sprite("chip_dot");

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

    /** The purple accent of the message of an isolated gene. */
    static final Identifier MESSAGE_ACCENT_ISOLATED = sprite("message_accent_isolated");

    /** The cyan outline that grows from a clicked slot to its pop-up. */
    static final Identifier POPUP_OUTLINE = sprite("popup_outline");

    /** The frame of a slot pop-up: the shared machine dialog of F1.10. */
    static final Identifier SLOT_DIALOG = Constants.modLoc("machine/slot_dialog");

    /** The dark 18 px well with a blue border of the pop-up's slots. */
    static final Identifier SLOT_WELL = sprite("slot_well");

    /** The panel of the species list with its thin border, of the standard contrast level. */
    static final Identifier LIST_PANEL = sprite("list_panel");

    /** The panel of the info card, of the standard contrast level. */
    static final Identifier CARD_PANEL = sprite("card_panel");

    /** The white corner brackets of the info card. */
    static final Identifier CARD_BRACKET = sprite("card_bracket");

    /** The fill of the selected row, with cut corners. */
    static final Identifier ROW_SELECTED = sprite("row_selected");

    /** The light over a row under the mouse: white 9 %. */
    static final Identifier ROW_HOVER = sprite("row_hover");

    /** The fill of the selected gene's row. */
    static final Identifier ROW_SELECTED_GENE = sprite("row_selected_gene");

    /** The purple fill of the selected gene's row when the gene is isolated. */
    static final Identifier ROW_SELECTED_ISOLATED = sprite("row_selected_isolated");

    /** The square of an animal that is not at 100 %, of the standard contrast level. */
    static final Identifier GENE_SQUARE = sprite("gene_square");

    /** The cyan square of an animal at 100 %. */
    static final Identifier GENE_SQUARE_FILLED = sprite("gene_square_filled");

    /** The purple square of an isolated gene. */
    static final Identifier GENE_SQUARE_ISOLATED = sprite("gene_square_isolated");

    /** The mark in the row of an isolated gene (D354). */
    static final Identifier GENE_MARK = sprite("gene_mark");

    /** The badge of a locked gene, of the standard contrast level. */
    static final Identifier BADGE_LOCKED = sprite("badge_locked");

    /** The purple badge of an isolated gene. */
    static final Identifier BADGE_ISOLATED = sprite("badge_isolated");

    /** The white mask of the lock in the badge of a locked gene. */
    static final Identifier ICON_LOCK = sprite("icon_lock");

    /** The green tick of an animal at 100 %. */
    static final Identifier ANIMAL_TICK = sprite("animal_tick");

    /** The cyan "‹" of the link from a card back to its list, in the narrow frame. */
    static final Identifier BACK_ARROW = sprite("back_arrow");

    /** The white fill of a row's bar, which the bar tints. */
    static final Identifier ROW_BAR_FILL = sprite("row_bar_fill");

    /** The green bar of an entry at 100 %. */
    static final Identifier ROW_BAR_DONE = sprite("row_bar_fill_done");

    /** The empty part of a row's bar, of the standard contrast level. */
    static final Identifier ROW_BAR_TRACK = sprite("row_bar_track");

    /** The empty part of the selected row's bar. */
    static final Identifier ROW_BAR_TRACK_SELECTED = sprite("row_bar_track_selected");

    /** Two periods of the waving bar of a row whose sample runs, in white. */
    static final Identifier ROW_BAR_WAVE = sprite("row_bar_wave");

    /** The helix of {@code gui/dna_spiral.png} in white: its light and its glow. */
    static final Identifier HELIX_LIGHT = sprite("helix_light");

    /** The read head at the fill edge of the helix, with its glow. */
    static final Identifier HELIX_READ_HEAD = sprite("helix_read_head");

    /** The empty track of a donor's share slider, of the standard contrast level. */
    static final Identifier EDIT_SHARE_TRACK = sprite("edit/share_track");

    /** The white filled part of a share slider, which the slider tints with its gradient. */
    static final Identifier EDIT_SHARE_FILL = sprite("edit/share_fill");

    /** The thin white handle of the share slider and the gene slider. */
    static final Identifier EDIT_SHARE_HANDLE = sprite("edit/share_handle");

    /** The cyan dot at the end of a share slider's track. */
    static final Identifier EDIT_SHARE_END_DOT = sprite("edit/share_end_dot");

    /** The white band of an animal's three-colour swatch. */
    static final Identifier EDIT_SWATCH_BAND = sprite("edit/swatch_band");

    /** The white part of the DNA mix bar, which the bar tints with a gradient per part. */
    static final Identifier EDIT_MIX_PART = sprite("edit/mix_part");

    /** The track of the gene slider, of the standard contrast level. */
    static final Identifier EDIT_CENTRE_TRACK = sprite("edit/centre_track");

    /** The white centre mark of the gene slider. */
    static final Identifier EDIT_CENTRE_MARK = sprite("edit/centre_mark");

    /** The white fill of the gene slider. */
    static final Identifier EDIT_CENTRE_FILL = sprite("edit/centre_fill");

    /** The hue and saturation disc at full brightness. */
    static final Identifier EDIT_COLOUR_WHEEL = sprite("edit/colour_wheel");

    /** The black disc that darkens the wheel for the brightness. */
    static final Identifier EDIT_COLOUR_WHEEL_SHADE = sprite("edit/colour_wheel_shade");

    /** The blip on the wheel's colour. */
    static final Identifier EDIT_COLOUR_WHEEL_BLIP = sprite("edit/colour_wheel_blip");

    /** The blip while the player drags it, with corner ticks (D354). */
    static final Identifier EDIT_COLOUR_WHEEL_BLIP_DRAGGED =
            sprite("edit/colour_wheel_blip_highlighted");

    /** The white-to-black brightness strip, which the strip tints. */
    static final Identifier EDIT_BRIGHTNESS_STRIP = sprite("edit/brightness_strip");

    /** The marker of the brightness strip. */
    static final Identifier EDIT_BRIGHTNESS_MARKER = sprite("edit/brightness_marker");

    /** The marker of the brightness strip while the player drags it. */
    static final Identifier EDIT_BRIGHTNESS_MARKER_DRAGGED =
            sprite("edit/brightness_marker_highlighted");

    /** The cut-corner chip of the gender and reset buttons, of the standard contrast level. */
    static final Identifier EDIT_CHIP_BUTTON = sprite("edit/chip_button");

    /** The raised panel of the picker and the gene control, of the standard contrast level. */
    static final Identifier EDIT_PANEL_RAISED = sprite("edit/panel_raised");

    /** The shadow under a raised panel. */
    static final Identifier EDIT_PANEL_SHADOW = sprite("edit/panel_shadow");

    /** The white close mark of a raised panel. */
    static final Identifier EDIT_ICON_CLOSE = sprite("edit/icon_close");

    /** The size of {@link #FRAME} in pixels. */
    static final int FRAME_TEXTURE_WIDTH = 351;

    /** The size of {@link #FRAME} in pixels. */
    static final int FRAME_TEXTURE_HEIGHT = 398;

    /** The size of {@link #CENTER} in pixels. */
    static final int CENTER_TEXTURE_WIDTH = 525;

    /** The size of {@link #CENTER} in pixels. */
    static final int CENTER_TEXTURE_HEIGHT = 350;

    static final Identifier SYNTH_PAGE = Constants.modLoc("textures/gui/synth_page.png");
    static final Identifier SYNTH_TANK_TRACK = sprite("synthesis/tank_track");
    static final Identifier SYNTH_FILL_WATER = sprite("synthesis/fill_water");
    static final Identifier SYNTH_FILL_SUGAR = sprite("synthesis/fill_sugar");
    static final Identifier SYNTH_FILL_BONE = sprite("synthesis/fill_bone");
    static final Identifier SYNTH_FILL_PLANT = sprite("synthesis/fill_plant");
    static final Identifier SYNTH_TICK = sprite("synthesis/tick");
    static final Identifier SYNTH_BEGIN_DIM = sprite("synthesis/begin_dim");
    static final Identifier SYNTH_BEGIN_READY = sprite("synthesis/begin_ready");
    static final Identifier SYNTH_BEGIN_RUNNING = sprite("synthesis/begin_running");
    static final Identifier SYNTH_BEGIN_HOVER = sprite("synthesis/begin_hover");
    static final Identifier SYNTH_GLOW_BEGIN = sprite("synthesis/glow_begin");
    static final Identifier SYNTH_UPGRADES_BOX = sprite("synthesis/upgrades_box");
    static final Identifier SYNTH_GLOW_WELL = sprite("synthesis/glow_well");
    static final Identifier SYNTH_GLOW_WELL_DONE = sprite("synthesis/glow_well_done");
    static final Identifier SYNTH_SLOT_WATER = sprite("synthesis/slot_water");
    static final Identifier SYNTH_SLOT_SUGAR = sprite("synthesis/slot_sugar");
    static final Identifier SYNTH_SLOT_BONE = sprite("synthesis/slot_bone");
    static final Identifier SYNTH_SLOT_PLANT = sprite("synthesis/slot_plant");
    static final Identifier SYNTH_SLOT_EMBRYO = sprite("synthesis/slot_embryo");
    static final Identifier SYNTH_SLOT_RESULT = sprite("synthesis/slot_result");
    static final Identifier SYNTH_SLOT_CHIP = sprite("synthesis/slot_chip");
    static final Identifier SYNTH_SLOT_TANK = sprite("synthesis/slot_tank");

    private SequencerSprites() {
        throw new AssertionError("no instances");
    }

    private static Identifier sprite(String name) {
        return Constants.modLoc("sequencer/" + name);
    }
}
