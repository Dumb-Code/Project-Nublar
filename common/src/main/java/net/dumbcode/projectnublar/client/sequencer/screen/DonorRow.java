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
    /** The width of a row in GUI pixels. */
    static final int WIDTH = 128;

    /** The distance from one row to the next. */
    static final int PITCH = 15;

    /** The bar starts here in the mock-up; longer names move it right, up to {@link #MAX_BAR_X}. */
    private static final int BAR_X = 50;

    /** The shortest bar is as long as the bar of a species row. */
    private static final int MAX_BAR_X = 72;

    private static final int BAR_RIGHT = 98;
    private static final int BAR_Y = 4;
    private static final int SWATCH_SIZE = 6;
    private static final int SWATCH_Y = 3;
    private static final int NAME_X = 9;
    private static final int NAME_GAP = 3;
    private static final int TEXT_Y = 2;
    private static final int TICK_WIDTH = 6;
    private static final int TICK_HEIGHT = 7;
    private static final int TICK_X = 123;
    private static final int TEXT_COLOUR = 0xFFFFFFFF;

    private final Component name;
    private final PercentBar bar;
    private GeneProgress.Need need;
    private int barX = BAR_X;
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
     * Returns where the bars of a card start, so that the longest of its names fits when it can.
     *
     * @param longestName the width of the longest name
     */
    static int barX(int longestName) {
        return Math.clamp(NAME_X + longestName + NAME_GAP, BAR_X, MAX_BAR_X);
    }

    /**
     * Takes what the drive now has of the same animal; the bar and the number move to it. After a
     * data pack reload the animal can have another colour, which shows at once.
     */
    void update(GeneProgress.Need changed) {
        this.need = changed;
    }

    /** Sets where the bar starts. Call {@link #fit} after it. */
    void setBarX(int barX) {
        this.barX = barX;
    }

    @Override
    public void fit(ToIntFunction<String> textWidth) {
        String full = this.name.getString();
        String fitted = TextFit.fit(full, this.barX - NAME_GAP - NAME_X, textWidth);
        this.nameCut = !fitted.equals(full);
        this.shownName = this.nameCut ? Component.literal(fitted) : this.name;
        this.measuredPercent = null;
        this.bar.place(this.barX, BAR_Y, BAR_RIGHT - this.barX);
    }

    @Override
    public Component name() {
        return this.name;
    }

    @Override
    public boolean isNameCut() {
        return this.nameCut;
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
                    TICK_X,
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
        graphics.text(font, percent, WIDTH - this.percentWidth, TEXT_Y, dimText, true);
    }
}
