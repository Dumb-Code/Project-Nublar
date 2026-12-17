package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.config.EditGates;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.dumbcode.projectnublar.gui.widget.MixBar;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * The left column of the Edit tab's Basic view ({@code drawEB} of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}): the base row, a row for each donor, the "+
 * Add donor" row while the mix has room for one more donor, the locked row with the DNA percent
 * that opens it, and the DNA mix bar under them. Each base or donor row has the animal's swatch and
 * its name, and under them a {@link ShareSlider} in its three colours with the share at its end
 * (D926).
 *
 * <p>A drag of a donor's slider takes from the base or gives back to it; a drag of the base's
 * slider changes the donors in proportion; a donor that the player lets go at 0 % leaves the mix,
 * and so does a donor whose × the player clicks. Below the clone threshold no slider moves. A click
 * on a row opens the animal picker through the page. The rows follow the page's {@link EditModel}:
 * {@link #show} when it changes, never per frame. Client thread only.
 */
final class DonorRows {
    /** The key of the dim "Base" mark after the base dinosaur's name. */
    static final String BASE_KEY = key("base");

    /** The key of the "+ Add donor (3)" row, with the number of animals that the picker lists. */
    static final String ADD_KEY = key("add_donor");

    /** The key of the "+ Add donor" row's text while its picker is open: "Pick one →". */
    static final String PICK_ONE_KEY = key("pick_one");

    /** The key of the base picker's title while the genome has no base dinosaur. */
    static final String PICK_BASE_KEY = key("pick_base");

    /**
     * The key of the first row while the drive has no dinosaur DNA to be the base: "Sequence a
     * dinosaur".
     */
    static final String NO_DINOSAUR_KEY = key("no_dinosaur");

    /** The key of the locked row's "Locked". */
    static final String LOCKED_KEY = key("locked");

    /** The key of the DNA percent that opens the locked row: "75% DNA". */
    static final String OPENS_AT_KEY = key("opens_at");

    /** The key of the "DNA mix" label over the bar. */
    static final String MIX_KEY = key("mix");

    /** The key of the screen reader's name of the base's slider. */
    static final String BASE_SHARE_KEY = key("share.base");

    /** The key of the screen reader's name of a donor's slider, with the donor row's number. */
    static final String DONOR_SHARE_KEY = key("share.donor");

    /** The key of a donor row's × for its tooltip and the screen reader: "Remove Wolf". */
    static final String REMOVE_KEY = key("remove");

    /** The rows that the column has room for: the base and three donors. */
    static final int SLOTS = 4;

    /** The top of the first row's text, from the top of the page. */
    static final int FIRST_ROW_Y = 32;

    /** The distance from one row to the next. */
    static final int ROW_PITCH = 28;

    /** The left edge of a row's slider, from the left edge of the page. */
    static final int SLIDER_X = 12;

    /** The width of a row's slider; the share stands right of it. */
    static final int SLIDER_WIDTH = 58;

    /** The top of a row's slider, from the top of the row's name. */
    static final int SLIDER_DOWN = 9;

    private static final int FULL_PERCENT = 100;

    /**
     * How far below its box and past its ends a slider takes a press. The line above the box is the
     * row's name, whose click opens the picker, so the slider takes none of it.
     */
    static final int SLIDER_GRAB = 3;

    private static final int MIX_LABEL_X = 12;
    private static final int MIX_LABEL_Y = 142;
    private static final int MIX_RIGHT = 98;
    private static final int MIX_BAR_X = 12;
    private static final int MIX_BAR_Y = 153;
    private static final int MIX_BAR_WIDTH = 87;
    private static final int TEXT_COLOUR = 0xFFFFFFFF;
    private static final int TEXT_GAP = 4;
    private static final int TEXT_HEIGHT = 9;

    private final Host host;
    private final DonorRowWidget[] rows = new DonorRowWidget[SLOTS];
    private final ShareSlider[] sliders = new ShareSlider[SLOTS];
    private final MixBar mixBar = new MixBar(SequencerWidgetLooks.MIX_PART);
    private final Component mixLabel = Component.translatable(MIX_KEY);
    private List<Line> lines = List.of();
    private Component mixTotal = Component.literal(FULL_PERCENT + "%");
    private Component shownMixLabel = this.mixLabel;
    private int mixLabelRoom;
    private @Nullable Font font;
    private int mixTotalWidth;
    private EditGates gates = EditGates.DEFAULTS;
    private int left;
    private int top;
    private int dimText = ContrastLevel.STANDARD.dimText();
    private boolean shown;

    /** The candidate when the base's slider began a drag; null while it is not dragged. */
    private @Nullable DinoData baseDragStart;

    /**
     * Makes the column with its rows and sliders, all hidden until {@link #show}.
     *
     * @param host the page that holds the candidate and opens the picker
     * @throws NullPointerException if {@code host} is null
     */
    DonorRows(Host host) {
        this.host = Objects.requireNonNull(host, "host");
        ShareSlider.Look look = SequencerWidgetLooks.shareSlider(MotionSettings.contrast());
        for (int slot = 0; slot < SLOTS; slot++) {
            int index = slot;
            Component name =
                    slot == 0
                            ? Component.translatable(BASE_SHARE_KEY)
                            : Component.translatable(DONOR_SHARE_KEY, slot);
            this.sliders[slot] =
                    new ShareSlider(
                            look, name, value -> changed(index, value), value -> released(index));
            this.sliders[slot].setGrabMargin(0, SLIDER_GRAB, SLIDER_GRAB);
            this.sliders[slot].visible = false;
            this.rows[slot] =
                    new DonorRowWidget(host::openPicker, donor -> removeDonor(index, donor));
        }
    }

    private static String key(String name) {
        return "gui." + Constants.MODID + ".sequencer.edit." + name;
    }

    /**
     * Returns the rows of a model from the top down: the base row (or, with no dinosaur DNA on the
     * drive, a row that says to sequence one), the donor rows, the "+ Add donor" row while the mix
     * has room, then the locked row while a donor row is still locked. At most {@link #SLOTS} rows:
     * a genome of the legacy form can hold more donors than the column shows.
     *
     * @param model the page's model
     * @param donorChoices the number of animals that the picker lists for a new donor
     * @param gates the editing values
     */
    static List<Line> linesOf(EditModel model, int donorChoices, EditGates gates) {
        List<Line> lines = new ArrayList<>(SLOTS);
        for (EditModel.MixRow row : model.mixRows()) {
            if (row.base()) {
                lines.add(new BaseLine(row, model.slidersMove()));
            }
        }
        if (lines.isEmpty()) {
            lines.add(new NoBaseLine());
        }
        DinoData candidate = model.candidate();
        for (EditModel.MixRow row : model.mixRows()) {
            if (!row.base()) {
                DinoData.EntityInfo key = EditModel.donorKey(candidate, row.animal());
                DinoData.EntityInfo donor =
                        key != null ? key : new DinoData.EntityInfo(row.animal(), null);
                int maximum = EditModel.mostDonorShare(candidate, donor, gates);
                lines.add(new DonorLine(row, donor, maximum, model.slidersMove()));
            }
        }
        if (model.hasOpenRow()) {
            lines.add(new AddLine(donorChoices, EditModel.canAddDonor(candidate, gates)));
        }
        model.lockedRowOpensAt().ifPresent(percent -> lines.add(new LockedLine(percent)));
        return List.copyOf(lines.subList(0, Math.min(SLOTS, lines.size())));
    }

    /**
     * Returns the widgets of the column for the screen: the sliders first, so a click on a slider
     * reaches it before the row under it.
     */
    List<AbstractWidget> widgets() {
        List<AbstractWidget> widgets = new ArrayList<>(2 * SLOTS);
        widgets.addAll(List.of(this.sliders));
        widgets.addAll(List.of(this.rows));
        return List.copyOf(widgets);
    }

    /**
     * Places the rows, the sliders and the mix bar and takes the player's contrast level. Call it
     * when the page places its parts, on open and on resize.
     *
     * @param left the left edge of the page
     * @param top the top edge of the page
     * @param font the screen's font
     * @param contrast the player's contrast level
     */
    void place(int left, int top, Font font, ContrastLevel contrast) {
        this.left = left;
        this.top = top;
        this.dimText = contrast.dimText();
        this.font = font;
        fitMixTexts(font);
        for (int slot = 0; slot < SLOTS; slot++) {
            int rowY = top + FIRST_ROW_Y + slot * ROW_PITCH;
            this.rows[slot].place(left, rowY, font, contrast);
            this.sliders[slot].setRectangle(
                    SLIDER_WIDTH, ShareSlider.HEIGHT, left + SLIDER_X, rowY + SLIDER_DOWN);
        }
        this.mixBar.place(left + MIX_BAR_X, top + MIX_BAR_Y, MIX_BAR_WIDTH);
    }

    /**
     * Shows the rows of a new model: the texts, the slider places and colours, and the mix bar's
     * parts, which move to their new widths.
     *
     * @param model the page's model
     * @param donorChoices the number of animals that the picker lists for a new donor
     * @param gates the editing values
     */
    void show(EditModel model, int donorChoices, EditGates gates) {
        this.gates = gates;
        this.lines = linesOf(model, donorChoices, gates);
        int total = 0;
        List<MixBar.Part> parts = new ArrayList<>(model.mixRows().size());
        for (EditModel.MixRow row : model.mixRows()) {
            parts.add(new MixBar.Part(row.colours(), row.share()));
            total += row.share();
        }
        this.mixBar.set(parts);
        this.mixTotal = Component.literal(total + "%");
        Font placed = this.font;
        if (placed != null) {
            fitMixTexts(placed);
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            Line line = lineAt(slot);
            this.rows[slot].show(line);
            showSlider(this.sliders[slot], line);
        }
        applyShown();
    }

    /** Measures the mix total and cuts "DNA mix" to the room left of it (D353). */
    private void fitMixTexts(Font font) {
        this.mixTotalWidth = font.width(this.mixTotal);
        int room = MIX_RIGHT - this.mixTotalWidth - TEXT_GAP - MIX_LABEL_X;
        String full = this.mixLabel.getString();
        String fitted = TextFit.fit(full, room, font::width);
        this.shownMixLabel = fitted.equals(full) ? this.mixLabel : Component.literal(fitted);
        this.mixLabelRoom = room;
    }

    /**
     * Shows a base or donor line in its slider. A slider that cannot move takes no click, so a
     * click on it opens the row's picker: below the clone threshold, and the base's slider while no
     * donor has a share to give back (lead's bug, 2026-12-13: the base row's middle is its slider).
     */
    private static void showSlider(ShareSlider slider, @Nullable Line line) {
        if (line instanceof BaseLine base) {
            slider.setColours(base.row().colours());
            slider.setMaximum(FULL_PERCENT);
            slider.setValue(base.row().share());
            slider.setMovable(base.moves() && base.row().share() < FULL_PERCENT);
        } else if (line instanceof DonorLine donor) {
            slider.setColours(donor.row().colours());
            slider.setMaximum(donor.maximum());
            slider.setValue(donor.row().share());
            slider.setMovable(donor.moves());
        }
    }

    /**
     * Shows or hides the column's widgets: shown on the Edit tab's Basic view only.
     *
     * @param shown true while the Basic view shows
     */
    void setShown(boolean shown) {
        if (shown != this.shown) {
            this.shown = shown;
            applyShown();
        }
    }

    private void applyShown() {
        for (int slot = 0; slot < SLOTS; slot++) {
            Line line = lineAt(slot);
            this.rows[slot].visible = this.shown && line != null;
            this.sliders[slot].visible =
                    this.shown && (line instanceof BaseLine || line instanceof DonorLine);
        }
    }

    private @Nullable Line lineAt(int slot) {
        return slot < this.lines.size() ? this.lines.get(slot) : null;
    }

    /** Returns the box of the row that asks for the next input, for its glow; null for none. */
    @Nullable
    DonorRowWidget nextInputRow() {
        for (int slot = 0; slot < SLOTS; slot++) {
            Line line = lineAt(slot);
            if (line instanceof AddLine add && add.canAdd()) {
                return this.rows[slot];
            }
        }
        return null;
    }

    /**
     * Returns the tooltip of the row under the pointer ({@link DonorRowWidget#tooltip}), or the
     * whole "DNA mix" under the pointer when it is cut, else null.
     */
    @Nullable
    Component tooltip(int mouseX, int mouseY) {
        for (DonorRowWidget row : this.rows) {
            if (row.visible && row.isMouseOver(mouseX, mouseY)) {
                return row.tooltip(mouseX, mouseY);
            }
        }
        int labelX = this.left + MIX_LABEL_X;
        int labelY = this.top + MIX_LABEL_Y;
        boolean onLabel =
                mouseX >= labelX
                        && mouseX < labelX + this.mixLabelRoom
                        && mouseY >= labelY
                        && mouseY < labelY + TEXT_HEIGHT;
        return this.shown && onLabel && this.shownMixLabel != this.mixLabel ? this.mixLabel : null;
    }

    /**
     * Draws the rows, the sliders, "DNA mix" with the total and the mix bar.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     * @param pickingFor the target of the open picker, or null while it is closed
     * @param stepSeconds the time since the last frame in seconds
     */
    void extract(
            GuiGraphicsExtractor graphics,
            Font font,
            int mouseX,
            int mouseY,
            AnimalPicker.@Nullable Target pickingFor,
            double stepSeconds) {
        for (DonorRowWidget row : this.rows) {
            row.setPicking(pickingFor);
            row.extractRenderState(graphics, mouseX, mouseY, 0);
        }
        for (ShareSlider slider : this.sliders) {
            slider.extractRenderState(graphics, mouseX, mouseY, 0);
        }
        graphics.text(
                font,
                this.shownMixLabel,
                this.left + MIX_LABEL_X,
                this.top + MIX_LABEL_Y,
                this.dimText,
                true);
        graphics.text(
                font,
                this.mixTotal,
                this.left + MIX_RIGHT - this.mixTotalWidth,
                this.top + MIX_LABEL_Y,
                TEXT_COLOUR,
                true);
        this.mixBar.step(stepSeconds);
        this.mixBar.extract(graphics);
    }

    /**
     * Takes a new value of a slider: the share changes in the candidate at once. A base that the
     * picker holds only to look at is dropped first, so the slider starts from the genome that the
     * server holds and nothing of the look is ever sent.
     */
    private void changed(int slot, int value) {
        Line line = lineAt(slot);
        ShareSlider slider = this.sliders[slot];
        if (line instanceof BaseLine base && base.moves()) {
            DinoData start = this.baseDragStart;
            if (start == null) {
                this.host.dropLook();
                start = this.host.model().candidate();
                this.baseDragStart = start;
            }
            this.host.change(slider, EditModel.withBaseShare(start, value, this.gates));
        } else if (line instanceof DonorLine donor && donor.moves()) {
            this.host.dropLook();
            DinoData candidate = this.host.model().candidate();
            this.host.change(
                    slider, EditModel.withDonorShare(candidate, donor.donor(), value, this.gates));
        } else if (line instanceof BaseLine base) {
            slider.setValue(base.row().share());
        } else if (line instanceof DonorLine donor) {
            slider.setValue(donor.row().share());
        }
    }

    /**
     * Ends a slider's drag or key step: a donor at 0 % leaves the mix with the swatch colours that
     * only it gave ({@link EditModel#withoutEmptyDonors}), then the page sends the candidate or
     * takes it back, and plays the click ({@link Host#release}).
     */
    private void released(int slot) {
        this.baseDragStart = null;
        ShareSlider slider = this.sliders[slot];
        EditModel model = this.host.model();
        DinoData candidate = model.candidate();
        DinoData kept = model.withoutEmptyDonors();
        if (!kept.equals(candidate)) {
            this.host.change(slider, kept);
        }
        this.host.release(slider);
    }

    /**
     * Takes a donor out of the mix at once, as a click on its × asks: the base gets its share, then
     * the page sends the candidate or takes it back, and plays the click. The row is the control of
     * both steps, because only the control that holds the candidate can send it.
     */
    private void removeDonor(int slot, DinoData.EntityInfo donor) {
        DonorRowWidget row = this.rows[slot];
        this.host.dropLook();
        this.host.change(row, this.host.model().withoutDonor(donor));
        this.host.release(row);
    }

    /** What the column needs of the page. */
    interface Host {
        /** Returns the page's model of the candidate. */
        EditModel model();

        /**
         * Installs a changed candidate from a control, which holds it until its release.
         *
         * @param control the control
         * @param next the new candidate
         */
        void change(Object control, DinoData next);

        /**
         * Ends the hold of a slider or of a row whose donor was removed: sends the candidate or
         * takes it back, and plays the click.
         *
         * @param control the control that the player let go of
         */
        void release(Object control);

        /**
         * Drops a candidate that the picker holds only to look at, such as a base below the clone
         * threshold, and sends nothing; the candidate goes back to the genome that the server
         * holds. Does nothing while no such candidate is held.
         */
        void dropLook();

        /**
         * Opens the animal picker for a row.
         *
         * @param target what a pick fills
         */
        void openPicker(AnimalPicker.Target target);
    }

    /** One row of the column. */
    sealed interface Line permits BaseLine, DonorLine, AddLine, LockedLine, NoBaseLine {
        /** Returns the main text of the row: the animal's name, or the row's label. */
        Component label();

        /** Returns the second text of the row, such as the share "90%"; empty for none. */
        Component detail();
    }

    /**
     * The base dinosaur's row.
     *
     * @param row the base dinosaur's share and colours
     * @param moves true when its slider moves
     */
    record BaseLine(EditModel.MixRow row, boolean moves) implements Line {
        /** Checks the row. */
        BaseLine {
            Objects.requireNonNull(row, "row");
        }

        @Override
        public Component label() {
            return this.row.animal().getDescription();
        }

        @Override
        public Component detail() {
            return Component.literal(this.row.share() + "%");
        }
    }

    /**
     * A donor's row.
     *
     * @param row the donor's share and colours
     * @param donor the donor's key in the genome, with its variant
     * @param maximum the highest share of its slider ({@link EditModel#mostDonorShare})
     * @param moves true when its slider moves
     */
    record DonorLine(EditModel.MixRow row, DinoData.EntityInfo donor, int maximum, boolean moves)
            implements Line {
        /** Checks the row and the key. */
        DonorLine {
            Objects.requireNonNull(row, "row");
            Objects.requireNonNull(donor, "donor");
        }

        @Override
        public Component label() {
            return this.row.animal().getDescription();
        }

        @Override
        public Component detail() {
            return Component.literal(this.row.share() + "%");
        }
    }

    /**
     * The "+ Add donor" row, while the mix has room for one more donor. It is closed (dim, with a
     * lock) while the base has no share to give a new donor ({@link EditModel#canAddDonor}).
     *
     * @param choices the number of animals that the picker lists
     * @param canAdd true when the base has a share to give a new donor
     */
    record AddLine(int choices, boolean canAdd) implements Line {
        @Override
        public Component label() {
            return Component.translatable(ADD_KEY, this.choices);
        }

        @Override
        public Component detail() {
            return Component.empty();
        }
    }

    /**
     * The next donor row that the drive's DNA of the base dinosaur has not opened.
     *
     * @param opensAtPercent the DNA percent that opens it
     */
    record LockedLine(int opensAtPercent) implements Line {
        @Override
        public Component label() {
            return Component.translatable(LOCKED_KEY);
        }

        @Override
        public Component detail() {
            return Component.translatable(OPENS_AT_KEY, this.opensAtPercent);
        }
    }

    /**
     * The first row while the genome has no base dinosaur, which the page gives it only when the
     * drive has no dinosaur DNA: "Sequence a dinosaur", with the lock. It takes no input.
     */
    record NoBaseLine() implements Line {
        @Override
        public Component label() {
            return Component.translatable(NO_DINOSAUR_KEY);
        }

        @Override
        public Component detail() {
            return Component.empty();
        }
    }
}
