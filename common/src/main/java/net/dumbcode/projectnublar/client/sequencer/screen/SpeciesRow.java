package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * One row of the species list: the name of a drive entry with its variant, a thin bar and the
 * percent ({@link PercentBar}). The places and colours are those of {@code drawSeq} and {@code
 * prog} in the approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}. In the
 * narrow frame ({@code drawSeqN}) the bar is longer, and the time period of the species is between
 * the name and the bar.
 *
 * <p>The bar is cyan, and green at 100 %. The fill of the selected row grows to its full width and
 * then has cut corners ({@link RowHighlight}). Client thread only.
 */
final class SpeciesRow implements ScrollingRows.Row {
    private static final int NAME_X = 4;
    private static final int TEXT_Y = 4;
    private static final int BAR_Y = 6;

    /** The free room between a text and what is right of it. */
    private static final int TEXT_GAP = 2;

    /** Where the time period of a row is in the narrow frame. */
    private static final int PERIOD_X = 90;

    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    /** The cut of the selected fill's corners. */
    private static final int CORNER_CUT = 2;

    private static final int HUNDREDTHS_PER_PERCENT = 100;

    private final String id;
    private final EntityType<?> species;
    private final @Nullable String variant;
    private final Component name;
    private final PercentBar bar;
    private final RowHighlight highlight = new RowHighlight();
    private Places places = Places.WIDE;
    private Component shownName;
    private Component shownPeriod = Component.empty();
    private @Nullable Component cutText;
    private boolean selected;

    /** The percent text that {@link #percentWidth} is the width of; null until a frame measures. */
    private @Nullable Component measuredPercent;

    private int percentWidth;

    /**
     * Makes the row of a drive entry.
     *
     * @param id the entry's id
     * @param entry the entry
     */
    SpeciesRow(String id, DriveData.Entry entry) {
        this.id = id;
        this.species = entry.entityType();
        this.variant = entry.variant();
        this.name = nameOf(entry);
        this.shownName = this.name;
        this.bar = new PercentBar(percentOf(entry), isDone(entry));
    }

    /** Returns the name of an entry: the species, with its variant in front ("Tabby Cat"). */
    static Component nameOf(DriveData.Entry entry) {
        Component species = entry.entityType().getDescription();
        String variant = entry.variant();
        if (variant == null || variant.isBlank()) {
            return species;
        }
        String path = variant.substring(variant.indexOf(Identifier.NAMESPACE_SEPARATOR) + 1);
        return Component.literal(ProjectNublar.checkReplace(path) + " ").append(species);
    }

    private static double percentOf(DriveData.Entry entry) {
        return entry.percentHundredths() / (double) HUNDREDTHS_PER_PERCENT;
    }

    private static boolean isDone(DriveData.Entry entry) {
        return entry.percentHundredths() >= DriveData.FULL_HUNDREDTHS;
    }

    /** Takes a new percent of the same entry; the bar and the number move to it. */
    void update(DriveData.Entry entry) {
        this.bar.set(percentOf(entry), isDone(entry));
    }

    /** Sets the places of the frame. Call {@link #fit} after it. */
    void setPlaces(Places places) {
        this.places = places;
    }

    @Override
    public void fit(ToIntFunction<String> textWidth) {
        boolean narrow = this.places == Places.NARROW;
        int nameRight = (narrow ? PERIOD_X : this.places.barX) - TEXT_GAP;
        this.shownName = fitted(this.name, nameRight - NAME_X, textWidth);
        this.cutText = this.shownName == this.name ? null : this.name;
        if (narrow) {
            Component period = InfoCard.period(SpeciesRegistry.projection(this.species));
            int periodWidth = this.places.barX - TEXT_GAP - PERIOD_X;
            this.shownPeriod = fitted(period, periodWidth, textWidth);
            if (this.shownPeriod != period) {
                this.cutText =
                        this.cutText == null
                                ? period
                                : CommonComponents.joinLines(this.name, period);
            }
        }
        this.bar.place(this.places.barX, BAR_Y, this.places.barWidth);
        this.measuredPercent = null;
    }

    /** Returns the text itself when it fits, else its start with "…" (D353). */
    private static Component fitted(Component text, int width, ToIntFunction<String> textWidth) {
        String full = text.getString();
        String fitted = TextFit.fit(full, width, textWidth);
        return fitted.equals(full) ? text : Component.literal(fitted);
    }

    /** Returns the id of the row's drive entry. */
    String id() {
        return this.id;
    }

    /** Returns the species of the row's drive entry. */
    EntityType<?> species() {
        return this.species;
    }

    /** Returns the variant of the row's drive entry, or null for none. */
    @Nullable
    String variant() {
        return this.variant;
    }

    @Override
    public Component name() {
        return this.name;
    }

    @Override
    public @Nullable Component cutText() {
        return this.cutText;
    }

    /** Returns true when the entry is at 100 % and the bar has reached its end. */
    boolean isDone() {
        return this.bar.isFull();
    }

    /** Returns the percent text of this frame, such as "88%". */
    Component percent() {
        return this.bar.text();
    }

    /** Returns the height of the bar's wave at this frame: 0 for a flat bar, 0.5 or 1. */
    float waveHeight() {
        return this.bar.waveHeight();
    }

    /**
     * Moves the row on by one frame.
     *
     * @param stepSeconds the frame time in seconds
     * @param selected true for the selected row
     * @param lit true while the pointer, or the keyboard focus, is on the row
     * @param running true while a sample of the entry runs
     */
    void step(double stepSeconds, boolean selected, boolean lit, boolean running) {
        this.selected = selected;
        this.highlight.step(stepSeconds, selected, lit);
        this.bar.step(stepSeconds, running);
    }

    /**
     * Draws the row with its top left corner at the origin of the pose.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param look the sprites and colours of the player's contrast level
     * @param artAlpha the alpha of the bars and fills, 0 to 1; the text keeps its full alpha
     * @param nowSeconds the frame time in seconds
     */
    void extract(
            GuiGraphicsExtractor graphics,
            Font font,
            Look look,
            float artAlpha,
            double nowSeconds) {
        int width = this.places.rowWidth;
        this.highlight.extractFill(
                graphics, SequencerSprites.ROW_SELECTED, width, CORNER_CUT, artAlpha);
        this.highlight.extractLight(graphics, width, artAlpha);
        graphics.text(font, this.shownName, NAME_X, TEXT_Y, TEXT_COLOUR, true);
        if (this.places == Places.NARROW) {
            graphics.text(font, this.shownPeriod, PERIOD_X, TEXT_Y, look.dimText(), true);
            SelectableRows.extractOpensCard(graphics, font, TEXT_Y, look.dimText());
        }
        extractBar(graphics, look, ARGB.white(artAlpha), nowSeconds);
        Component percent = this.bar.text();
        if (percent != this.measuredPercent) {
            this.measuredPercent = percent;
            this.percentWidth = font.width(percent);
        }
        graphics.text(
                font,
                percent,
                this.places.percentRight - this.percentWidth,
                TEXT_Y,
                this.selected ? TEXT_COLOUR : look.dimText(),
                true);
    }

    private void extractBar(
            GuiGraphicsExtractor graphics, Look look, int artColour, double nowSeconds) {
        if (this.bar.isFull()) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ROW_BAR_DONE,
                    this.places.barX,
                    BAR_Y,
                    this.places.barWidth,
                    PercentBar.HEIGHT,
                    artColour);
            return;
        }
        this.bar.extract(
                graphics,
                this.selected ? SequencerSprites.ROW_BAR_TRACK_SELECTED : look.track(),
                SequencerWidgetLooks.HIGHLIGHT,
                artColour,
                nowSeconds);
    }

    /** The places of a row in GUI pixels from its left edge, for each frame. */
    enum Places {
        /** The wide frame: the places of {@code drawSeq}. */
        WIDE(SelectableRows.WIDE_ROW_WIDTH, 86, 26, 139),
        /** The narrow frame: the places of {@code drawSeqN}. */
        NARROW(SelectableRows.NARROW_ROW_WIDTH, 158, 66, 249);

        private final int rowWidth;
        private final int barX;
        private final int barWidth;

        /** The right edge of the percent, with the free pixel column after its last character. */
        private final int percentRight;

        Places(int rowWidth, int barX, int barWidth, int percentRight) {
            this.rowWidth = rowWidth;
            this.barX = barX;
            this.barWidth = barWidth;
            this.percentRight = percentRight;
        }
    }

    /**
     * What the rows take from the player's contrast level, worked out when the screen places its
     * parts.
     *
     * @param dimText the ARGB colour of the percent of a row that is not selected
     * @param track the empty part of the bar
     */
    record Look(int dimText, Identifier track) {
        /** Returns the look of a contrast level. */
        static Look of(ContrastLevel contrast) {
            return new Look(contrast.dimText(), contrast.sprite(SequencerSprites.ROW_BAR_TRACK));
        }
    }
}
