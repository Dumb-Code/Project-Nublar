package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.List;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.dumbcode.projectnublar.gui.widget.BrightnessStrip;
import net.dumbcode.projectnublar.gui.widget.CentredSlider;
import net.dumbcode.projectnublar.gui.widget.ColourWheel;
import net.dumbcode.projectnublar.gui.widget.CycleChip;
import net.dumbcode.projectnublar.gui.widget.EmptySlotIcon;
import net.dumbcode.projectnublar.gui.widget.EventMessage;
import net.dumbcode.projectnublar.gui.widget.NextInputGlow;
import net.dumbcode.projectnublar.gui.widget.RaisedPanel;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.dumbcode.projectnublar.gui.widget.SlotPopup;
import net.dumbcode.projectnublar.gui.widget.StatusChip;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * What the Sequencer passes to the shared screen widgets (D513): its sprites, its navy palette and
 * its times, from the approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}.
 */
final class SequencerWidgetLooks {
    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    /** The cyan of progress and of the chosen item ({@code P.hi}). */
    static final int HIGHLIGHT = 0xFF5FD3F3;

    /** The amber of the input needed next ({@code P.warn}). */
    static final int NEXT_COLOUR = 0xFFF0B43C;

    /** The purple of an isolated gene ({@code P.iso}). */
    static final int ISOLATED = 0xFFB07CFF;

    /** The spring of a colour that changes with the state of a gene ({@code ctw}). */
    static final ExactSpring.Tuning COLOUR_CHANGE = new ExactSpring.Tuning(500, 1);

    /** The dark plate of a chip ({@code P.dark}, rgba(11, 26, 40, 0.88)). */
    static final int CHIP_PLATE = 0xE00B1A28;

    /** How many run icons a second the chip shows ({@code morph}). */
    private static final int RUN_ICONS_PER_SECOND = 7;

    /** The chip of an input needed next or a fault: amber at 20 %, with the "!". */
    static final StatusChip.Look CHIP_NEXT =
            new StatusChip.Look(
                    chipFrame(0x33F0B43C),
                    StatusChip.IconSteps.still(SequencerSprites.CHIP_ALERT),
                    TEXT_COLOUR,
                    false);

    /** The chip of a fault that holds the run: red at 20 %, with the red "!" (D533). */
    static final StatusChip.Look CHIP_FAULT =
            new StatusChip.Look(
                    chipFrame(0x33DC2828),
                    StatusChip.IconSteps.still(SequencerSprites.CHIP_ALERT_FAULT),
                    TEXT_COLOUR,
                    false);

    /** The chip of a run: cyan ({@code P.hi}) at 20 %, with the three run shapes in turn. */
    static final StatusChip.Look CHIP_RUN =
            new StatusChip.Look(
                    chipFrame(0x335FD3F3),
                    new StatusChip.IconSteps(
                            List.of(
                                    SequencerSprites.RUN_CIRCLE,
                                    SequencerSprites.RUN_DIAMOND,
                                    SequencerSprites.RUN_CIRCLE,
                                    SequencerSprites.RUN_SQUARE),
                            RUN_ICONS_PER_SECOND),
                    TEXT_COLOUR,
                    false);

    /** The chip of a finished run: green ({@code P.ok}) at 20 %, with the tick and a bold text. */
    static final StatusChip.Look CHIP_DONE =
            new StatusChip.Look(
                    chipFrame(0x336EE36E),
                    StatusChip.IconSteps.still(SequencerSprites.CHIP_TICK),
                    TEXT_COLOUR,
                    true);

    /** The chip that counts the isolated genes: purple at 20 %, with the dot and a bold text. */
    static final StatusChip.Look CHIP_ISOLATED = isolatedChip(true);

    /** The same chip with a plain text, for a count that does not fit in bold. */
    static final StatusChip.Look CHIP_ISOLATED_PLAIN = isolatedChip(false);

    /** The glow of a 21 px slot box: the sprite is the peak frame with 8 px of halo room (D540). */
    static final NextInputGlow.Look SLOT_GLOW =
            new NextInputGlow.Look(SequencerSprites.GLOW_SLOT, 8, NextInputGlow.PEAK_OPACITY);

    /** The glow of the "+ Add donor" row: the peak frame with 12 px of halo room. */
    static final NextInputGlow.Look BUTTON_GLOW =
            new NextInputGlow.Look(SequencerSprites.GLOW_BUTTON, 12, NextInputGlow.PEAK_OPACITY);

    /**
     * The glow of the open picker: the peak frame with 12 px of halo room. Its ring lies on the
     * panel's edge, so the page draws it over the panel; under the panel only a faint halo shows.
     */
    static final NextInputGlow.Look PANEL_GLOW =
            new NextInputGlow.Look(SequencerSprites.GLOW_PANEL, 12, NextInputGlow.PEAK_OPACITY);

    /**
     * The event message: the frame sprite has 8 px of shadow room, and 12 px below; the message is
     * uncovered in its place in 0.25 s, and shows for 2.4 s in all.
     */
    static final EventMessage.Look MESSAGE =
            new EventMessage.Look(
                    new EventMessage.FrameInsets(8, 8, 8, 12),
                    TEXT_COLOUR,
                    new EventMessage.Uncover(0.25, Easing.MESSAGE_STAY_SECONDS, 0.25));

    /** The slot pop-up; the dim is rgba(4, 10, 16, 0.55). */
    static final SlotPopup.Look POPUP =
            new SlotPopup.Look(
                    SequencerSprites.SLOT_DIALOG,
                    SequencerSprites.POPUP_OUTLINE,
                    SequencerSprites.SLOT_WELL,
                    TEXT_COLOUR,
                    0x8C040A10);

    /** The green of a gain ({@code P.ok}), the start of the {@code up} gradient. */
    static final int GAIN = 0xFF6EE36E;

    /** The end of the {@code up} gradient of a gain's fill. */
    static final int GAIN_END = 0xFF3FE0A0;

    /** The red of a loss ({@code P.bad}). */
    static final int LOSS = 0xFFE08080;

    /** The light of a chip under the mouse: white at 9 % ({@code hov}). */
    private static final int CHIP_LIGHT = 0x17FFFFFF;

    /** The DNA mix bar's part sprite. */
    static final Identifier MIX_PART = SequencerSprites.EDIT_MIX_PART;

    /** The swatch band of an animal's three colours. */
    static final Identifier SWATCH_BAND = SequencerSprites.EDIT_SWATCH_BAND;

    /** The colour wheel of the colour window. */
    static final ColourWheel.Look COLOUR_WHEEL =
            new ColourWheel.Look(
                    SequencerSprites.EDIT_COLOUR_WHEEL,
                    SequencerSprites.EDIT_COLOUR_WHEEL_SHADE,
                    SequencerSprites.EDIT_COLOUR_WHEEL_BLIP,
                    SequencerSprites.EDIT_COLOUR_WHEEL_BLIP_DRAGGED);

    /** The brightness strip of the colour window. */
    static final BrightnessStrip.Look BRIGHTNESS_STRIP =
            new BrightnessStrip.Look(
                    SequencerSprites.EDIT_BRIGHTNESS_STRIP,
                    SequencerSprites.EDIT_BRIGHTNESS_MARKER,
                    SequencerSprites.EDIT_BRIGHTNESS_MARKER_DRAGGED);

    /** The place of a slot's label: 21 px below the top of the item ("Disc"). */
    private static final int LABEL_TOP = 21;

    static final int SYNTH_TEXT = TEXT_COLOUR;
    static final int BEGIN_DIM_TEXT = 0xFF5E7C98;
    static final NextInputGlow.Look BEGIN_GLOW =
            new NextInputGlow.Look(
                    SequencerSprites.SYNTH_GLOW_BEGIN, 8, NextInputGlow.PEAK_OPACITY);
    static final NextInputGlow.Look WELL_GLOW =
            new NextInputGlow.Look(SequencerSprites.SYNTH_GLOW_WELL, 8, NextInputGlow.PEAK_OPACITY);
    static final NextInputGlow.Look RESULT_GLOW =
            new NextInputGlow.Look(
                    SequencerSprites.SYNTH_GLOW_WELL_DONE, 8, NextInputGlow.PEAK_OPACITY);

    private SequencerWidgetLooks() {
        throw new AssertionError("no instances");
    }

    /**
     * Returns the donor share slider of a contrast level. Call it when the page places its parts.
     *
     * @param contrast the player's contrast level
     */
    static ShareSlider.Look shareSlider(ContrastLevel contrast) {
        return new ShareSlider.Look(
                contrast.sprite(SequencerSprites.EDIT_SHARE_TRACK),
                SequencerSprites.EDIT_SHARE_FILL,
                SequencerSprites.EDIT_SHARE_HANDLE,
                SequencerSprites.EDIT_SHARE_END_DOT);
    }

    /**
     * Returns the gene slider of a contrast level: the dim centre mark, the green gain in two
     * slices of the {@code up} gradient, the red loss. Call it when the page places its parts.
     *
     * @param contrast the player's contrast level
     */
    static CentredSlider.Look centredSlider(ContrastLevel contrast) {
        return new CentredSlider.Look(
                contrast.sprite(SequencerSprites.EDIT_CENTRE_TRACK),
                SequencerSprites.EDIT_CENTRE_MARK,
                SequencerSprites.EDIT_CENTRE_FILL,
                SequencerSprites.EDIT_SHARE_HANDLE,
                contrast.dimText(),
                GAIN,
                GAIN_END,
                LOSS);
    }

    /**
     * Returns the gender and reset chip of a contrast level. Call it when the page places its
     * parts.
     *
     * @param contrast the player's contrast level
     */
    static CycleChip.Look cycleChip(ContrastLevel contrast) {
        return new CycleChip.Look(
                contrast.sprite(SequencerSprites.EDIT_CHIP_BUTTON),
                SequencerSprites.CHIP_FRAME,
                CHIP_LIGHT);
    }

    /**
     * Returns the raised panel of the picker and the gene control at a contrast level, with the
     * close mark in the dim text colour. Call it when the page places its parts.
     *
     * @param contrast the player's contrast level
     */
    static RaisedPanel.Look raisedPanel(ContrastLevel contrast) {
        return new RaisedPanel.Look(
                contrast.sprite(SequencerSprites.EDIT_PANEL_RAISED),
                SequencerSprites.EDIT_PANEL_SHADOW,
                SequencerSprites.EDIT_ICON_CLOSE,
                contrast.dimText());
    }

    /**
     * Returns the look of the fault chip: red when the top issue of the mask is no power or a full
     * output, which stop the run (D533); amber for any other issue.
     *
     * @param issues the machine's issue mask, one bit per {@link MachineIssue}
     */
    static StatusChip.Look faultChip(int issues) {
        MachineIssue top = MachineIssue.top(issues);
        return top == MachineIssue.NO_POWER || top == MachineIssue.OUTPUT_FULL
                ? CHIP_FAULT
                : CHIP_NEXT;
    }

    private static StatusChip.Frame chipFrame(int stateColour) {
        return new StatusChip.MaskFrame(SequencerSprites.CHIP_FRAME, CHIP_PLATE, stateColour);
    }

    private static StatusChip.Look isolatedChip(boolean bold) {
        return new StatusChip.Look(
                chipFrame(0x33B07CFF),
                StatusChip.IconSteps.still(SequencerSprites.CHIP_DOT),
                TEXT_COLOUR,
                bold);
    }

    /**
     * Returns a colour between two others. At an end it is that colour, so a still screen computes
     * none.
     *
     * @param part how far the colour is from the first to the second, 0 to 1
     * @param from the first ARGB colour
     * @param to the second ARGB colour
     */
    static int mix(float part, int from, int to) {
        if (part <= 0) {
            return from;
        }
        return part >= 1 ? to : ARGB.srgbLerp(part, from, to);
    }

    /**
     * Makes the faint icon of an empty slot, with an amber label under it.
     *
     * @param sprite the icon sprite, at full alpha
     * @param label the label that shows while the slot is needed next, such as "Drive"
     * @param labelMiddle the middle of the label from the left edge of the slot's item
     */
    static EmptySlotIcon slotIcon(Identifier sprite, Component label, int labelMiddle) {
        return new EmptySlotIcon(
                sprite,
                EmptySlotIcon.Shade.BY_CONTRAST,
                new EmptySlotIcon.Label(label, NEXT_COLOUR, labelMiddle, LABEL_TOP, true));
    }
}
