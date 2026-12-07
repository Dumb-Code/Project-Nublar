package net.dumbcode.projectnublar.client.sequencer.screen;

import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;

/**
 * The thin bar of a row with its percent, as {@code prog} and {@code wave} of the approved mock-up
 * {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html} draw it: the fill, the empty track
 * after a gap of 1 px, and a mark in its end until the bar is full.
 *
 * <p>The bar and the number move to a new percent in about 0.15 s. The number is rounded down, so
 * only a full bar reads 100 %. While a sample of the row runs the fill waves, and the wave goes
 * flat when the run ends. With reduced motion every value shows at once and nothing waves. The bar
 * makes a new text only when the number changes. Client thread only.
 */
final class PercentBar {
    /** The height of the bar in GUI pixels. */
    static final int HEIGHT = 3;

    /** The strip of the wave has two periods of 10 px, and its bar is 1 px from each edge. */
    private static final int WAVE_STRIP_WIDTH = 20;

    private static final int WAVE_STRIP_HEIGHT = 5;
    private static final int WAVE_PERIOD = 10;

    /** The wave moves right by 6 radians a second. */
    private static final double WAVE_PIXELS_PER_SECOND = WAVE_PERIOD * 6 / (2 * Math.PI);

    private static final float HALF_WAVE = 0.5F;

    /**
     * The soft light around a bar, 1 px and 2 px from it: what the mock-up's shadow of blur 4 has
     * there. The inner one is drawn over the outer one.
     */
    private static final float OUTER_LIGHT = 0.06F;

    private static final float INNER_LIGHT = 0.26F;

    private static final double FULL_PERCENT = 100;

    /** From this shown percent on a full bar looks full. */
    private static final double FULL_LOOK_PERCENT = 99.5;

    private static final ExactSpring.Tuning VALUE = new ExactSpring.Tuning(900, 1);
    private static final ExactSpring.Tuning WAVE = new ExactSpring.Tuning(300, 1);

    private final ExactSpring value;
    private final ExactSpring wave = new ExactSpring(WAVE, 0);
    private int x;
    private int y;
    private int width;

    /** The percent that the bar and the number move to. */
    private double percent;

    private boolean full;

    /** False until the first frame, which shows every value with no motion. */
    private boolean stepped;

    private int wholePercent = -1;
    private Component text = Component.empty();

    /**
     * Makes a bar that shows a percent.
     *
     * @param percent the percent, 0 to 100
     * @param full true when the row has all of its DNA
     */
    PercentBar(double percent, boolean full) {
        this.value = new ExactSpring(VALUE, percent);
        set(percent, full);
        updateText();
    }

    /**
     * Places the bar in its row. Call it when the row fits its texts.
     *
     * @param x the left edge from the left of the row
     * @param y the top edge from the top of the row
     * @param width the width of the full bar
     */
    void place(int x, int y, int width) {
        this.x = x;
        this.y = y;
        this.width = width;
    }

    /**
     * Sets the percent that the bar and the number move to.
     *
     * @param percent the percent, 0 to 100
     * @param full true when the row has all of its DNA; only then the number can be 100
     */
    void set(double percent, boolean full) {
        this.percent = percent;
        this.full = full;
        this.value.set(percent);
    }

    /**
     * Moves the bar on by one frame.
     *
     * @param stepSeconds the frame time in seconds
     * @param running true while a sample of the row runs
     */
    void step(double stepSeconds, boolean running) {
        this.wave.set(running && !MotionSettings.reducedMotion() ? 1 : 0);
        double seconds = this.stepped ? stepSeconds : Double.POSITIVE_INFINITY;
        this.stepped = true;
        this.value.step(seconds);
        this.wave.step(seconds);
        updateText();
    }

    /**
     * Makes the text of the moving value. The spring takes long for its last part, so a rising
     * value is rounded, up to the percent of the row.
     */
    private void updateText() {
        double shown = this.value.value();
        int target = (int) Math.floor(this.percent);
        int whole =
                shown < this.percent
                        ? Math.min((int) Math.round(shown), target)
                        : (int) Math.floor(shown);
        if (!this.full) {
            whole = Math.min(whole, (int) FULL_PERCENT - 1);
        }
        if (whole != this.wholePercent) {
            this.wholePercent = whole;
            this.text = Component.literal(whole + "%");
        }
    }

    /** Returns the percent of this frame, such as "88%"; the same object until it changes. */
    Component text() {
        return this.text;
    }

    /** Returns true when the row has all of its DNA and the bar has reached its end. */
    boolean isFull() {
        return this.full && this.value.value() >= FULL_LOOK_PERCENT;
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

    private int filledWidth() {
        return (int) Math.round(this.width * this.value.value() / FULL_PERCENT);
    }

    /**
     * Draws the soft cyan light around the filled part, under the bar.
     *
     * @param graphics the graphics of the frame
     * @param artColour white with the alpha of the row's art
     */
    void extractLight(GuiGraphicsExtractor graphics, int artColour) {
        int filled = filledWidth();
        if (filled > 0) {
            int light = ARGB.multiply(SequencerWidgetLooks.HIGHLIGHT, artColour);
            extractAround(graphics, filled, 2, ARGB.multiplyAlpha(light, OUTER_LIGHT));
            extractAround(graphics, filled, 1, ARGB.multiplyAlpha(light, INNER_LIGHT));
        }
    }

    private void extractAround(GuiGraphicsExtractor graphics, int filled, int room, int colour) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.ROW_BAR_FILL,
                this.x - room,
                this.y - room,
                filled + 2 * room,
                HEIGHT + 2 * room,
                colour);
    }

    /**
     * Draws the bar in its row.
     *
     * @param graphics the graphics of the frame
     * @param track the sprite of the empty part
     * @param fillColour the ARGB colour of the filled part
     * @param artColour white with the alpha of the row's art
     * @param nowSeconds the frame time in seconds
     */
    void extract(
            GuiGraphicsExtractor graphics,
            Identifier track,
            int fillColour,
            int artColour,
            double nowSeconds) {
        int filled = filledWidth();
        int colour = ARGB.multiply(fillColour, artColour);
        if (filled > 0 && waveHeight() > 0) {
            extractWave(graphics, filled, colour, nowSeconds);
        } else if (filled > 0) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ROW_BAR_FILL,
                    this.x,
                    this.y,
                    filled,
                    HEIGHT,
                    colour);
        }
        if (isFull()) {
            return;
        }
        int rest = this.width - filled - 1;
        if (rest > 0) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    track,
                    this.x + filled + 1,
                    this.y,
                    rest,
                    HEIGHT,
                    artColour);
        }
        // The track sprite has this mark too, but a track of 1 or 2 px cuts it off.
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                SequencerSprites.ROW_BAR_FILL,
                this.x + this.width - 2,
                this.y + 1,
                1,
                1,
                ARGB.multiply(SequencerWidgetLooks.HIGHLIGHT, artColour));
    }

    /**
     * Draws the waving fill: the strip moves to the right behind a clip of the filled part. Half a
     * wave is the strip at half its height, two times, so that the bar stays 3 px thick.
     */
    private void extractWave(
            GuiGraphicsExtractor graphics, int filled, int colour, double nowSeconds) {
        double moved = nowSeconds * WAVE_PIXELS_PER_SECOND % WAVE_PERIOD;
        float shift = Math.round(moved * 2) / 2F - WAVE_PERIOD;
        graphics.enableScissor(
                this.x, this.y - 2, this.x + filled, this.y - 2 + WAVE_STRIP_HEIGHT + 2);
        if (waveHeight() > HALF_WAVE) {
            extractWaveStrip(graphics, filled, shift, 0, colour);
        } else {
            float apart = HEIGHT * HALF_WAVE / 2;
            extractWaveStrip(graphics, filled, shift, -apart, colour);
            extractWaveStrip(graphics, filled, shift, apart, colour);
        }
        graphics.disableScissor();
    }

    /**
     * Draws the strip of the wave over the filled part.
     *
     * @param offsetY 0 for the strip at its full height; else the strip is half as high, this far
     *     from the middle of the bar
     */
    private void extractWaveStrip(
            GuiGraphicsExtractor graphics, int filled, float shift, float offsetY, int colour) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(this.x + shift, this.y + HEIGHT / 2F + offsetY);
        graphics.pose().scale(1, offsetY == 0 ? 1 : HALF_WAVE);
        graphics.pose().translate(0, -WAVE_STRIP_HEIGHT / 2F);
        for (int left = 0; left < filled + WAVE_PERIOD; left += WAVE_STRIP_WIDTH) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    SequencerSprites.ROW_BAR_WAVE,
                    left,
                    0,
                    WAVE_STRIP_WIDTH,
                    WAVE_STRIP_HEIGHT,
                    colour);
        }
        graphics.pose().popMatrix();
    }
}
