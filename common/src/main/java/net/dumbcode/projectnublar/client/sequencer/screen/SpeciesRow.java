package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * One row of the species list: the name of a drive entry with its variant, a thin bar and the
 * percent ({@link PercentBar}). The places and colours are those of {@code drawSeq} and {@code
 * prog} in the approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}.
 *
 * <p>The bar is cyan, and green at 100 %. The fill of the selected row grows to its full width and
 * then has cut corners ({@link RowHighlight}). Client thread only.
 */
final class SpeciesRow implements ScrollingRows.Row {
    private static final int NAME_X = 4;
    private static final int NAME_WIDTH = 80;
    private static final int TEXT_Y = 4;
    private static final int BAR_X = 86;
    private static final int BAR_Y = 6;
    private static final int BAR_WIDTH = 26;
    private static final int PERCENT_RIGHT = 139;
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
    private Component shownName;
    private boolean nameCut;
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
        this.bar.place(BAR_X, BAR_Y, BAR_WIDTH);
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

    @Override
    public void fit(ToIntFunction<String> textWidth) {
        String full = this.name.getString();
        String fitted = TextFit.fit(full, NAME_WIDTH, textWidth);
        this.nameCut = !fitted.equals(full);
        this.shownName = this.nameCut ? Component.literal(fitted) : this.name;
        this.measuredPercent = null;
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
    public boolean isNameCut() {
        return this.nameCut;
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
        this.highlight.extractFill(graphics, SequencerSprites.ROW_SELECTED, CORNER_CUT, artAlpha);
        this.highlight.extractLight(graphics, artAlpha);
        graphics.text(font, this.shownName, NAME_X, TEXT_Y, TEXT_COLOUR, true);
        extractBar(graphics, look, ARGB.white(artAlpha), nowSeconds);
        Component percent = this.bar.text();
        if (percent != this.measuredPercent) {
            this.measuredPercent = percent;
            this.percentWidth = font.width(percent);
        }
        graphics.text(
                font,
                percent,
                PERCENT_RIGHT - this.percentWidth,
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
                    BAR_X,
                    BAR_Y,
                    BAR_WIDTH,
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
