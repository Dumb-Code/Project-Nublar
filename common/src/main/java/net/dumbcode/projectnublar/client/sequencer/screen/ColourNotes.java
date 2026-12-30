package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.Objects;
import net.dumbcode.projectnublar.api.dinosaur.VariantLayer;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.network.s2c.EditViewPayload;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * What the server's view ({@link EditView}) tells the colour window ({@link ColourControl}, F1.5b
 * Task 22) about the saved genome, in one row under the sliders: at the left the hidden colour of
 * the selected layer (D799), at the right the pair of layers that the next clone shifts ("Too
 * close", D796). It also names the lead of a linked follower. All of it is information: nothing
 * here refuses an edit, and the client works none of it out, because it does not know the values of
 * a dedicated server. A text that does not fit is cut and shows whole under the pointer (D353).
 * Client thread only.
 */
final class ColourNotes {
    /** The line of a layer with no hidden colour: "Hidden: none". */
    static final Component HIDDEN_NONE = Component.translatable(ColourControl.KEY + "hidden.none");

    /** The line of a layer with a hidden colour, before its swatch: "Hidden". */
    static final Component HIDDEN = Component.translatable(ColourControl.KEY + "hidden.colour");

    private static final HiddenLine NOTHING_HIDDEN = new HiddenLine(HIDDEN_NONE, null);

    /** The places of the row inside the window, from its left top corner. */
    private static final int LEFT = 4;

    private static final int TOP = 141;
    private static final int HEIGHT = 9;
    private static final int RIGHT = 194;

    /** The hidden line ends with the sliders' values. */
    private static final int HIDDEN_ROOM = 96;

    /** "Too close" starts under the lists' headings, or further left when it needs the room. */
    private static final int TOO_CLOSE_LEFT = 106;

    private static final int SWATCH_GAP = 3;
    private static final int LINE_GAP = 6;

    private final Font font;
    private final int dim;
    private @Nullable EditViewPayload view;
    private @Nullable Component linked;
    private boolean windowLocked;
    private FittedText hidden = FittedText.EMPTY;
    private @Nullable ColourSwatch hiddenSwatch;
    private FittedText tooClose = FittedText.EMPTY;
    private int tooCloseLeft = RIGHT;

    /**
     * Makes the notes with no view.
     *
     * @param font the font that draws them
     * @param dim the ARGB colour of their text
     */
    ColourNotes(Font font, int dim) {
        this.font = font;
        this.dim = dim;
        follow(null, null, null, false);
    }

    // ---- What the view says ------------------------------------------------------------------

    /**
     * Returns the hidden line of a layer: "Hidden: none", or "Hidden" with a swatch of the colour.
     *
     * @param view the server's view, or null before the first one
     * @param layer the layer, or null for none
     */
    static HiddenLine hiddenLine(@Nullable EditViewPayload view, @Nullable VariantLayer layer) {
        Integer rgb = view == null || layer == null ? null : view.hidden().byLayer().get(layer);
        if (rgb == null) {
            return NOTHING_HIDDEN;
        }
        int colour = ARGB.opaque(rgb);
        return new HiddenLine(HIDDEN, new ColourSwatch(colour, colour, colour));
    }

    /**
     * Returns "Linked to Base" for a linked follower, or null for any other layer.
     *
     * @param view the server's view, or null before the first one
     * @param species the species of the genome, or null for none
     * @param layer the layer, or null for none
     */
    static @Nullable Component linkedLine(
            @Nullable EditViewPayload view,
            @Nullable EntityType<?> species,
            @Nullable VariantLayer layer) {
        VariantLayer lead = view == null || layer == null ? null : view.leadOfFollower().get(layer);
        return lead == null ? null : linkedTo(species, lead);
    }

    /**
     * Returns "Linked to Base" for a lead layer.
     *
     * @param species the species of the genome, or null for none
     * @param lead the lead layer
     */
    static Component linkedTo(@Nullable EntityType<?> species, VariantLayer lead) {
        return Component.translatable(
                ColourControl.KEY + "linked_to", ColourRules.layerName(species, lead));
    }

    /**
     * Returns "Too close: Base and Belly" for the view's pair, or null with no such pair.
     *
     * @param view the server's view, or null before the first one
     * @param species the species of the genome, or null for none
     */
    static @Nullable Component tooCloseLine(
            @Nullable EditViewPayload view, @Nullable EntityType<?> species) {
        EditViewPayload.ClosePair pair = view == null ? null : view.tooClose().orElse(null);
        if (pair == null) {
            return null;
        }
        return Component.translatable(
                ColourControl.KEY + "too_close",
                ColourRules.layerName(species, pair.first()),
                ColourRules.layerName(species, pair.second()));
    }

    // ---- The row in the window -----------------------------------------------------------------

    /**
     * Shows what a view says about the selected layer. Call it when one of them changed, not in
     * each frame.
     *
     * @param next the server's view, or null before the first one
     * @param species the species of the genome, or null for none
     * @param selected the selected layer, or null for none
     * @param locked true while the whole window is locked ({@link ColourRules#isLocked})
     */
    void follow(
            @Nullable EditViewPayload next,
            @Nullable EntityType<?> species,
            @Nullable VariantLayer selected,
            boolean locked) {
        this.view = next;
        this.windowLocked = locked;
        this.linked = linkedLine(next, species, selected);
        HiddenLine line = hiddenLine(next, selected);
        this.hiddenSwatch = line.swatch();
        int swatchRoom = line.swatch() == null ? 0 : SWATCH_GAP + ColourSwatch.SIZE;
        this.hidden = FittedText.of(line.text(), HIDDEN_ROOM - swatchRoom, this.font, false);
        Component close = tooCloseLine(next, species);
        int room = RIGHT - (LEFT + this.hidden.width() + swatchRoom + LINE_GAP);
        this.tooClose =
                close == null ? FittedText.EMPTY : FittedText.of(close, room, this.font, false);
        this.tooCloseLeft = Math.min(TOO_CLOSE_LEFT, RIGHT - this.tooClose.width());
    }

    /** Returns the view that the notes show, by identity, or null before the first one. */
    @Nullable
    EditViewPayload view() {
        return this.view;
    }

    /**
     * Returns why the tools of the selected layer take no input, or null when they do: "No free
     * edit slot" while the window is locked, else "Linked to Base" for a linked follower, which
     * moves with its lead.
     */
    @Nullable
    Component lock() {
        return this.windowLocked ? ColourRules.NO_SLOT : this.linked;
    }

    /**
     * Returns the reason of the lock ({@link #lock}) for the pointer, or null: in the whole window
     * while it is locked, and on the wheel and its strip for a linked follower.
     *
     * @param tools the window's tools
     * @param x the mouse x in GUI pixels, inside the window
     * @param y the mouse y in GUI pixels, inside the window
     */
    @Nullable
    Component lockTooltip(ColourTools tools, int x, int y) {
        boolean shows =
                this.windowLocked
                        || tools.wheel().getRectangle().containsPoint(x, y)
                        || tools.strip().getRectangle().containsPoint(x, y);
        return shows ? lock() : null;
    }

    /** Returns what the screen reader says of the row, also the texts that are cut. */
    Component narration() {
        return this.tooClose == FittedText.EMPTY
                ? this.hidden.full()
                : CommonComponents.joinForNarration(this.hidden.full(), this.tooClose.full());
    }

    /**
     * Returns the whole of a cut line under the pointer, or null.
     *
     * @param x the x from the window's left edge
     * @param y the y from the window's top edge
     */
    @Nullable
    Component tooltip(int x, int y) {
        if (y < TOP || y >= TOP + HEIGHT || x < LEFT || x >= RIGHT) {
            return null;
        }
        if (x < LEFT + this.hidden.width()) {
            return this.hidden.cut() ? this.hidden.full() : null;
        }
        return this.tooClose.cut() && x >= this.tooCloseLeft ? this.tooClose.full() : null;
    }

    /**
     * Draws the row.
     *
     * @param graphics the graphics of the frame
     * @param x the window's left edge in GUI pixels
     * @param y the window's top edge in GUI pixels
     */
    void extract(GuiGraphicsExtractor graphics, int x, int y) {
        int textY = y + TOP;
        graphics.text(this.font, this.hidden.shown(), x + LEFT, textY, this.dim, true);
        ColourSwatch swatch = this.hiddenSwatch;
        if (swatch != null) {
            int swatchX = x + LEFT + this.hidden.width() + SWATCH_GAP;
            swatch.extract(graphics, SequencerWidgetLooks.SWATCH_BAND, swatchX, textY, 1);
        }
        graphics.text(
                this.font, this.tooClose.shown(), x + this.tooCloseLeft, textY, this.dim, true);
    }

    /**
     * The hidden line of a layer.
     *
     * @param text "Hidden: none" or "Hidden"
     * @param swatch the hidden colour after the text, or null for none
     */
    record HiddenLine(Component text, @Nullable ColourSwatch swatch) {
        HiddenLine {
            Objects.requireNonNull(text, "text");
        }
    }
}
