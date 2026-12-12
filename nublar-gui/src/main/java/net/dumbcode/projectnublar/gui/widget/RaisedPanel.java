package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * A panel that opens on demand over a page, such as the animal picker and the gene control of the
 * Edit tab ({@code drawEB} and {@code drawEA} of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}): a raised frame on a shadow, a bold title at
 * the top left and a close mark at the top right. The panel is there in the frame it opens and
 * slides {@value #SLIDE_PIXELS} px in from the right in {@link Easing#PANEL_SLIDE_SECONDS}, on the
 * emphasized decelerate curve; with reduced motion it does not slide. It closes at once.
 *
 * <p>This object draws only. The page closes it on a click on the close mark ({@link
 * #isOnCloseMark}), on a click outside it ({@link #contains}) and on Esc; both hit tests take the
 * frame time, so they follow the panel while it slides. The page plays the click, draws the panel's
 * content after {@link #extract} at the same {@link #slideOffset}, and reads {@link #title} into
 * its narration while {@link #isOpen}. Machine-neutral (D513): the screen passes the sprites and
 * the colours. Client thread only.
 */
public final class RaisedPanel {
    /** How far the panel slides in, in GUI pixels. */
    public static final int SLIDE_PIXELS = 8;

    /** The shadow lies 2 px to the left of the panel and 3 px down. */
    private static final int SHADOW_LEFT = 2;

    private static final int SHADOW_DOWN = 3;
    private static final int TITLE_LEFT = 5;
    private static final int TITLE_TOP = 4;
    private static final int CLOSE_SIZE = 5;
    private static final int CLOSE_RIGHT = 11;
    private static final int CLOSE_TOP = 5;

    /** The click box of the close mark: 11 px square, 3 px round the mark. */
    private static final int CLOSE_HIT_SIZE = 11;

    private static final int CLOSE_HIT_ROOM = 3;

    private final Look look;
    private ScreenRectangle box = ScreenRectangle.empty();
    private Component title = Component.empty();
    private Component boldTitle = Component.empty();
    private int titleColour;
    private boolean open;
    private double openedAtSeconds;

    /**
     * Makes a closed panel.
     *
     * @param look the sprites and the colours
     * @throws NullPointerException if {@code look} is null
     */
    public RaisedPanel(Look look) {
        this.look = Objects.requireNonNull(look, "look");
    }

    /**
     * Places the panel where it rests after its slide. Call it when the screen places its parts, on
     * open and on resize.
     *
     * @param box the panel's box in GUI pixels
     * @throws NullPointerException if {@code box} is null
     */
    public void place(ScreenRectangle box) {
        this.box = Objects.requireNonNull(box, "box");
    }

    /** Returns the panel's box where it rests, in GUI pixels. */
    public ScreenRectangle box() {
        return this.box;
    }

    /**
     * Opens the panel from this frame on, or gives an open panel a new title.
     *
     * @param title the title, such as "Pick a donor"
     * @param titleColour the ARGB colour of the title
     * @param nowSeconds the frame time in seconds
     * @throws NullPointerException if {@code title} is null
     */
    public void open(Component title, int titleColour, double nowSeconds) {
        this.title = Objects.requireNonNull(title, "title");
        this.boldTitle = title.copy().withStyle(ChatFormatting.BOLD);
        this.titleColour = titleColour;
        if (!this.open) {
            this.open = true;
            this.openedAtSeconds = nowSeconds;
        }
    }

    /** Closes the panel at once. Does nothing when it is closed. */
    public void close() {
        this.open = false;
    }

    /** Returns true while the panel is open. */
    public boolean isOpen() {
        return this.open;
    }

    /** Returns the title of the panel that is open or was open last. */
    public Component title() {
        return this.title;
    }

    /**
     * Returns how far right of its resting place the panel is at a time, in whole GUI pixels:
     * {@link #SLIDE_PIXELS} in the frame it opens, 0 from the end of the slide on, and 0 with
     * reduced motion.
     *
     * @param nowSeconds the frame time in seconds
     */
    public int slideOffset(double nowSeconds) {
        if (MotionSettings.reducedMotion()) {
            return 0;
        }
        double progress =
                Easing.EMPHASIZED_DECELERATE.apply(
                        (nowSeconds - this.openedAtSeconds) / Easing.PANEL_SLIDE_SECONDS);
        return (int) Math.round((1 - progress) * SLIDE_PIXELS);
    }

    /**
     * Returns true when a point is on the open panel where it is drawn at a time: during the slide
     * that is right of where it rests. A closed panel holds no point.
     *
     * @param x the x in GUI pixels
     * @param y the y in GUI pixels
     * @param nowSeconds the frame time in seconds
     */
    public boolean contains(double x, double y, double nowSeconds) {
        if (!this.open) {
            return false;
        }
        int left = this.box.left() + slideOffset(nowSeconds);
        return x >= left
                && x < left + this.box.width()
                && y >= this.box.top()
                && y < this.box.bottom();
    }

    /**
     * Returns true when a point is on the click box of the open panel's close mark where it is
     * drawn at a time.
     *
     * @param x the x in GUI pixels
     * @param y the y in GUI pixels
     * @param nowSeconds the frame time in seconds
     */
    public boolean isOnCloseMark(double x, double y, double nowSeconds) {
        if (!this.open) {
            return false;
        }
        int left = this.box.right() + slideOffset(nowSeconds) - CLOSE_RIGHT - CLOSE_HIT_ROOM;
        int top = this.box.top() + CLOSE_TOP - CLOSE_HIT_ROOM;
        return x >= left && x < left + CLOSE_HIT_SIZE && y >= top && y < top + CLOSE_HIT_SIZE;
    }

    /**
     * Draws the shadow, the panel, the title and the close mark at this frame's slide. Draws
     * nothing while the panel is closed.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param nowSeconds the frame time in seconds
     */
    public void extract(GuiGraphicsExtractor graphics, Font font, double nowSeconds) {
        if (!this.open) {
            return;
        }
        int left = this.box.left() + slideOffset(nowSeconds);
        int top = this.box.top();
        int width = this.box.width();
        int height = this.box.height();
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.look.shadow(),
                left - SHADOW_LEFT,
                top + SHADOW_DOWN,
                width,
                height);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED, this.look.panel(), left, top, width, height);
        graphics.text(
                font, this.boldTitle, left + TITLE_LEFT, top + TITLE_TOP, this.titleColour, true);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.look.closeIcon(),
                left + width - CLOSE_RIGHT,
                top + CLOSE_TOP,
                CLOSE_SIZE,
                CLOSE_SIZE,
                this.look.closeColour());
    }

    /**
     * The sprites and the colours of a raised panel.
     *
     * @param panel the nine-slice panel with its edge and its light top edge
     * @param shadow the nine-slice shadow under the panel
     * @param closeIcon the white 5 x 5 close mark, which the panel tints {@code closeColour}
     * @param closeColour the ARGB colour of the close mark, such as the dim text colour
     */
    public record Look(Identifier panel, Identifier shadow, Identifier closeIcon, int closeColour) {
        /**
         * Checks the sprites.
         *
         * @throws NullPointerException if a sprite is null
         */
        public Look {
            Objects.requireNonNull(panel, "panel");
            Objects.requireNonNull(shadow, "shadow");
            Objects.requireNonNull(closeIcon, "closeIcon");
        }
    }
}
