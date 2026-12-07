package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.ProjectNublar;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.gui.TextFit;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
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
 * percent. The places, colours and springs are those of {@code drawSeq} and {@code prog} in the
 * approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}.
 *
 * <ul>
 *   <li>The bar is cyan, and green at 100 %. While a sample of the entry runs it waves, and the
 *       wave goes flat when the run ends.
 *   <li>A row under the pointer is lighter. The fill of the selected row grows to its full width
 *       and then has cut corners.
 *   <li>The percent and the bar move to a new value in about 0.15 s. The percent of an entry is
 *       rounded down, so only a full entry reads 100 %.
 * </ul>
 *
 * The row keeps its texts, and makes a new percent text only when the number changes. With reduced
 * motion every value shows at once and nothing waves. Client thread only.
 */
final class SpeciesRow {
    /** The size of a row in GUI pixels. */
    static final int WIDTH = 140;

    /** The size of a row in GUI pixels. */
    static final int HEIGHT = 15;

    private static final int NAME_X = 4;
    private static final int NAME_WIDTH = 80;
    private static final int TEXT_Y = 4;
    private static final int BAR_X = 86;
    private static final int BAR_Y = 6;
    private static final int BAR_WIDTH = 26;
    private static final int BAR_HEIGHT = 3;

    /** The 1 px mark in the empty end of the bar, which shows until the bar is full. */
    private static final int DOT_X = BAR_X + BAR_WIDTH - 2;

    private static final int DOT_Y = BAR_Y + 1;
    private static final int PERCENT_RIGHT = 139;
    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    /** The strip of the wave has two periods of 10 px, and its bar is 1 px from each edge. */
    private static final int WAVE_STRIP_WIDTH = 20;

    private static final int WAVE_STRIP_HEIGHT = 5;
    private static final int WAVE_PERIOD = 10;

    /** The wave moves right by 6 radians a second. */
    private static final double WAVE_PIXELS_PER_SECOND = WAVE_PERIOD * 6 / (2 * Math.PI);

    private static final float HALF_WAVE = 0.5F;

    /** The width of the selected fill when it starts to grow, as a share of the full width. */
    private static final double FILL_START = 0.85;

    /** The cut of the selected fill's corners. */
    private static final int CORNER_CUT = 2;

    private static final double FULL_PERCENT = 100;

    /** From this shown percent on the bar of a full entry is green. */
    private static final double GREEN_PERCENT = 99.5;

    private static final int HUNDREDTHS_PER_PERCENT = 100;
    private static final float VISIBLE = 0.01F;
    private static final ExactSpring.Tuning FAST = new ExactSpring.Tuning(900, 1);
    private static final ExactSpring.Tuning APPEAR = new ExactSpring.Tuning(1200, 1);
    private static final ExactSpring.Tuning WAVE = new ExactSpring.Tuning(300, 1);

    private final String id;
    private final EntityType<?> species;
    private final @Nullable String variant;
    private final Component name;
    private final ExactSpring value;
    private final ExactSpring hoverLight = new ExactSpring(FAST, 0);
    private final ExactSpring fillStrength = new ExactSpring(APPEAR, 0);
    private final ExactSpring fillGrowth = new ExactSpring(ExactSpring.SELECTED_ROW, 0);
    private final ExactSpring wave = new ExactSpring(WAVE, 0);
    private Component shownName;
    private boolean nameCut;
    private boolean done;
    private boolean selected;

    /** False until the first frame, which shows every value with no motion. */
    private boolean stepped;

    /** The percent of the entry, which the bar and the number move to. */
    private double entryPercent;

    private int wholePercent = -1;
    private Component percent = Component.empty();

    /** The width of {@link #percent} in the screen's font; -1 until the next frame measures it. */
    private int percentWidth = -1;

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
        this.value = new ExactSpring(FAST, percentOf(entry));
        update(entry);
        updatePercentText();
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

    /** Takes a new percent of the same entry; the bar and the number move to it. */
    void update(DriveData.Entry entry) {
        this.done = entry.percentHundredths() >= DriveData.FULL_HUNDREDTHS;
        this.entryPercent = percentOf(entry);
        this.value.set(this.entryPercent);
    }

    /**
     * Cuts the name to its box (D353). Call it for a new row and when the font can change.
     *
     * @param width the width of a text in the font that draws the row
     */
    void fitName(ToIntFunction<String> width) {
        String full = this.name.getString();
        String fitted = TextFit.fit(full, NAME_WIDTH, width);
        this.nameCut = !fitted.equals(full);
        this.shownName = this.nameCut ? Component.literal(fitted) : this.name;
        this.percentWidth = -1;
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

    /** Returns the whole name, also when the row shows a cut one. */
    Component name() {
        return this.name;
    }

    /** Returns true when the row shows only the start of its name. */
    boolean isNameCut() {
        return this.nameCut;
    }

    /** Returns true when the entry is at 100 %. */
    boolean isDone() {
        return this.done;
    }

    /** Returns the percent text of this frame, such as "88%". */
    Component percent() {
        return this.percent;
    }

    /**
     * Returns the height of the wave at this frame, in the steps of half a pixel that the mock-up
     * draws: 0 for a flat bar, 0.5 or 1.
     */
    float waveHeight() {
        double height = this.wave.value();
        if (height >= 0.75) {
            return 1;
        }
        return height > 0.25 ? HALF_WAVE : 0;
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
        this.hoverLight.set(lit ? 1 : 0);
        this.fillStrength.set(selected ? 1 : 0);
        this.fillGrowth.set(selected ? 1 : 0);
        this.wave.set(running && !MotionSettings.reducedMotion() ? 1 : 0);
        double seconds = this.stepped ? stepSeconds : Double.POSITIVE_INFINITY;
        this.stepped = true;
        this.value.step(seconds);
        this.hoverLight.step(seconds);
        this.fillStrength.step(seconds);
        this.fillGrowth.step(seconds);
        this.wave.step(seconds);
        updatePercentText();
    }

    /**
     * Makes the percent text of the moving value. The spring takes long for its last part, so a
     * rising value is rounded, up to the percent of the entry.
     */
    private void updatePercentText() {
        double shown = this.value.value();
        int entryWhole = (int) Math.floor(this.entryPercent);
        int whole =
                shown < this.entryPercent
                        ? Math.min((int) Math.round(shown), entryWhole)
                        : (int) Math.floor(shown);
        if (whole != this.wholePercent) {
            this.wholePercent = whole;
            this.percent = Component.literal(whole + "%");
            this.percentWidth = -1;
        }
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
        extractFill(graphics, artAlpha);
        float light = (float) this.hoverLight.value() * artAlpha;
        if (light > VISIBLE) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ROW_HOVER,
                    0,
                    0,
                    WIDTH,
                    HEIGHT,
                    ARGB.white(light));
        }
        graphics.text(font, this.shownName, NAME_X, TEXT_Y, TEXT_COLOUR, true);
        extractBar(graphics, look, ARGB.white(artAlpha), nowSeconds);
        if (this.percentWidth < 0) {
            this.percentWidth = font.width(this.percent);
        }
        graphics.text(
                font,
                this.percent,
                PERCENT_RIGHT - this.percentWidth,
                TEXT_Y,
                this.selected ? TEXT_COLOUR : look.dimText(),
                true);
    }

    /**
     * Draws the fill of the selected row, which grows from its middle and then cuts its corners.
     */
    private void extractFill(GuiGraphicsExtractor graphics, float artAlpha) {
        float strength = (float) Math.min(1, this.fillStrength.value()) * artAlpha;
        if (strength < VISIBLE) {
            return;
        }
        double growth = this.fillGrowth.value();
        int width = (int) Math.round(WIDTH * (FILL_START + (1 - FILL_START) * growth));
        // Until half way the corners of the sprite lie outside the drawn part, so it is square.
        int outside = growth < 0.5 ? CORNER_CUT : 0;
        graphics.pose().pushMatrix();
        graphics.pose().translate((WIDTH - width) / 2F, 0);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.ROW_SELECTED,
                width + 2 * outside,
                HEIGHT + 2 * outside,
                outside,
                outside,
                0,
                0,
                width,
                HEIGHT,
                ARGB.white(strength));
        graphics.pose().popMatrix();
    }

    private void extractBar(
            GuiGraphicsExtractor graphics, Look look, int artColour, double nowSeconds) {
        double shown = this.value.value();
        if (this.done && shown >= GREEN_PERCENT) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ROW_BAR_DONE,
                    BAR_X,
                    BAR_Y,
                    BAR_WIDTH,
                    BAR_HEIGHT,
                    artColour);
            return;
        }
        int filled = (int) Math.round(BAR_WIDTH * shown / FULL_PERCENT);
        if (filled > 0 && waveHeight() > 0) {
            extractWave(graphics, filled, artColour, nowSeconds);
        } else if (filled > 0) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ROW_BAR_FILL,
                    BAR_X,
                    BAR_Y,
                    filled,
                    BAR_HEIGHT,
                    artColour);
        }
        int rest = BAR_WIDTH - filled - 1;
        if (rest > 0) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    this.selected ? SequencerSprites.ROW_BAR_TRACK_SELECTED : look.track(),
                    BAR_X + filled + 1,
                    BAR_Y,
                    rest,
                    BAR_HEIGHT,
                    artColour);
        }
        // The track sprite has this pixel too, but a track of 1 or 2 px cuts it off.
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.ROW_BAR_FILL,
                DOT_X,
                DOT_Y,
                1,
                1,
                artColour);
    }

    /**
     * Draws the waving fill: the strip moves to the right behind a clip of the filled part. Half a
     * wave is the strip at half its height, two times, so that the bar stays 3 px thick.
     */
    private void extractWave(
            GuiGraphicsExtractor graphics, int filled, int artColour, double nowSeconds) {
        double moved = nowSeconds * WAVE_PIXELS_PER_SECOND % WAVE_PERIOD;
        float shift = Math.round(moved * 2) / 2F - WAVE_PERIOD;
        graphics.enableScissor(BAR_X, BAR_Y - 2, BAR_X + filled, BAR_Y - 2 + WAVE_STRIP_HEIGHT + 2);
        if (waveHeight() > HALF_WAVE) {
            extractWaveStrip(graphics, filled, shift, 0, artColour);
        } else {
            float apart = BAR_HEIGHT * HALF_WAVE / 2;
            extractWaveStrip(graphics, filled, shift, -apart, artColour);
            extractWaveStrip(graphics, filled, shift, apart, artColour);
        }
        graphics.disableScissor();
    }

    /**
     * Draws the strip of the wave over the filled part.
     *
     * @param offsetY 0 for the strip at its full height; else the strip is half as high, this far
     *     from the middle of the bar
     */
    private static void extractWaveStrip(
            GuiGraphicsExtractor graphics, int filled, float shift, float offsetY, int artColour) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(BAR_X + shift, BAR_Y + BAR_HEIGHT / 2F + offsetY);
        graphics.pose().scale(1, offsetY == 0 ? 1 : HALF_WAVE);
        graphics.pose().translate(0, -WAVE_STRIP_HEIGHT / 2F);
        for (int x = 0; x < filled + WAVE_PERIOD; x += WAVE_STRIP_WIDTH) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ROW_BAR_WAVE,
                    x,
                    0,
                    WAVE_STRIP_WIDTH,
                    WAVE_STRIP_HEIGHT,
                    artColour);
        }
        graphics.pose().popMatrix();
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
