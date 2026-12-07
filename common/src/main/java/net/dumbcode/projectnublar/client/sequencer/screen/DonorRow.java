package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.gui.TextFit;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * One animal, or one fish colour, on the gene card: its colour swatch, its name, a bar in its
 * colour and its percent, as {@code drawIso} of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html} draws it. At 100 % a tick replaces the
 * percent. While a sample of the animal runs, its bar fills and waves with a soft light around it.
 * Client thread only.
 */
final class DonorRow implements ScrollingRows.Row {
    /** The distance from one row to the next. */
    static final int PITCH = 15;

    private static final int BAR_Y = 4;

    /** The shortest bar is as long as the bar of a species row in the wide frame. */
    private static final int MIN_BAR_WIDTH = 26;

    private static final int SWATCH_SIZE = 6;
    private static final int SWATCH_Y = 3;
    private static final int NAME_X = 9;
    private static final int NAME_GAP = 3;
    private static final int TEXT_Y = 2;
    private static final int TICK_WIDTH = 6;
    private static final int TICK_HEIGHT = 7;

    /** The tick ends 1 px right of the percents: its last column is its shadow. */
    private static final int TICK_STEP = 5;

    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    private final Component name;
    private final PercentBar bar;
    private GeneProgress.Need need;
    private Places places = Places.WIDE;
    private int barX = Places.WIDE.barX;
    private Component shownName;
    private boolean nameCut;
    private boolean running;

    /** The percent text that {@link #percentWidth} is the width of; null until a frame measures. */
    private @Nullable Component measuredPercent;

    private int percentWidth;

    /**
     * Makes the row of something that a gene needs.
     *
     * @param need the animal or the fish colour
     * @param runProgress the progress of the run in the machine, 0 to 1
     */
    DonorRow(GeneProgress.Need need, double runProgress) {
        this.need = need;
        this.name = need.name();
        this.shownName = this.name;
        this.bar = new PercentBar(need.percentAt(runProgress), need.isFull());
    }

    /**
     * Takes what the drive now has of the same animal; the bar and the number move to it. After a
     * data pack reload the animal can have another colour, which shows at once.
     */
    void update(GeneProgress.Need changed) {
        this.need = changed;
    }

    /**
     * Sets the places of the card and where the bar starts. Call {@link #fit} after it.
     *
     * @param places the places of the card
     * @param longestName the width of the longest name of the card, which moves every bar right
     */
    void setPlaces(Places places, int longestName) {
        this.places = places;
        this.barX =
                Math.clamp(
                        NAME_X + longestName + NAME_GAP,
                        places.barX,
                        places.barRight - MIN_BAR_WIDTH);
    }

    @Override
    public void fit(ToIntFunction<String> textWidth) {
        String full = this.name.getString();
        String fitted = TextFit.fit(full, this.barX - NAME_GAP - NAME_X, textWidth);
        this.nameCut = !fitted.equals(full);
        this.shownName = this.nameCut ? Component.literal(fitted) : this.name;
        this.measuredPercent = null;
        this.bar.place(this.barX, BAR_Y, this.places.barRight - this.barX);
    }

    @Override
    public Component name() {
        return this.name;
    }

    @Override
    public @Nullable Component cutText() {
        return this.nameCut ? this.name : null;
    }

    /** Returns the ARGB colour of the swatch and the bar. */
    int colour() {
        return this.need.colour();
    }

    /** Returns what the drive has of it, such as "94%", for the screen reader. */
    Component drivePercent() {
        return Component.literal((int) this.need.percentAt(0) + "%");
    }

    /**
     * Moves the row on by one frame.
     *
     * @param stepSeconds the frame time in seconds
     * @param sampleRuns true while the sample in the machine makes progress
     * @param runProgress the progress of the run, 0 to 1; 0 for no run
     */
    void step(double stepSeconds, boolean sampleRuns, double runProgress) {
        this.running = sampleRuns && this.need.growsInRun();
        this.bar.set(this.need.percentAt(runProgress), this.need.isFull());
        this.bar.step(stepSeconds, this.running);
    }

    /**
     * Draws the row with its top left corner at the origin of the pose.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param track the sprite of the empty part of the bar
     * @param dimText the ARGB colour of the percent
     * @param artAlpha the alpha of the art, 0 to 1; the text keeps its full alpha
     * @param nowSeconds the frame time in seconds
     */
    void extract(
            GuiGraphicsExtractor graphics,
            Font font,
            Identifier track,
            int dimText,
            float artAlpha,
            double nowSeconds) {
        graphics.fill(
                0,
                SWATCH_Y,
                SWATCH_SIZE,
                SWATCH_Y + SWATCH_SIZE,
                ARGB.multiplyAlpha(colour(), artAlpha));
        graphics.text(font, this.shownName, NAME_X, TEXT_Y, TEXT_COLOUR, true);
        int artColour = ARGB.white(artAlpha);
        if (this.running) {
            this.bar.extractLight(graphics, artColour);
        }
        this.bar.extract(graphics, track, colour(), artColour, nowSeconds);
        if (this.bar.isFull()) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ANIMAL_TICK,
                    this.places.width - TICK_STEP,
                    TEXT_Y,
                    TICK_WIDTH,
                    TICK_HEIGHT,
                    artColour);
            return;
        }
        Component percent = this.bar.text();
        if (percent != this.measuredPercent) {
            this.measuredPercent = percent;
            this.percentWidth = font.width(percent);
        }
        graphics.text(font, percent, this.places.width - this.percentWidth, TEXT_Y, dimText, true);
    }

    /** The places of a row in GUI pixels from its left edge, for each frame. */
    enum Places {
        /** The wide frame: the places of {@code drawIso}. */
        WIDE(128, 50, 98),
        /** The narrow frame: the places of {@code drawIsoN}. */
        NARROW(252, 56, 206);

        private final int width;

        /** Where the bar starts in the mock-up; longer names move it right. */
        private final int barX;

        private final int barRight;

        Places(int width, int barX, int barRight) {
            this.width = width;
            this.barX = barX;
            this.barRight = barRight;
        }

        /** Returns the width of a row, which ends with the percent. */
        int width() {
            return this.width;
        }
    }
}
