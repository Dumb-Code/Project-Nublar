package net.dumbcode.projectnublar.gui.widget;

import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * The status chip of a machine screen: a cut-corner chip with an icon and a text for the machine's
 * state, such as "Insert a drive", "Sequencing 42%" or "Done" (the {@code chip} of the approved
 * mock-ups {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html} and {@code
 * 2026-10-29-processor-screen-approved.html}). Its right edge stays put and its width follows the
 * text. The text changes in place and never fades. Colour and icon follow the state, so a colour is
 * never the only cue (D354).
 *
 * <p>Machine-neutral (D513): each state has a {@link Look} with its own {@link Frame}, {@link Icon}
 * and text colour, and the screen passes them all.
 *
 * <p>Call {@link #place} when the screen places its parts, {@link #show} when the state changes
 * (not in each frame: it may allocate) and {@link #extract} once per frame. The screen reads {@link
 * #text} into its narration. Client thread only.
 */
public final class StatusChip {
    /** The height of the chip in GUI pixels. */
    public static final int HEIGHT = 11;

    /** The width and height of a chip icon, and of one frame of an {@link IconStrip}. */
    public static final int ICON_SIZE = 7;

    private static final int ROOM = 18;
    private static final int ICON_X = 3;
    private static final int ICON_Y = 2;
    private static final int TEXT_X = 13;
    private static final int TEXT_Y = 2;

    private int right;
    private int top;
    private Component text = Component.empty();
    private Component drawnText = Component.empty();
    private Look look;

    /** The width of {@link #drawnText}; -1 until the next frame measures it. */
    private int textWidth = -1;

    /**
     * Makes a chip with no text.
     *
     * @param look the look until the first {@link #show}
     * @throws NullPointerException if {@code look} is null
     */
    public StatusChip(Look look) {
        this.look = Objects.requireNonNull(look, "look");
    }

    /**
     * Places the chip. Call it when the screen places its parts, on open and on resize.
     *
     * @param right the right edge of the chip in GUI pixels
     * @param top the top edge of the chip in GUI pixels
     */
    public void place(int right, int top) {
        this.right = right;
        this.top = top;
    }

    /**
     * Shows a new state from this frame on.
     *
     * @param text the text, such as "Sequencing 42%"
     * @param look the look of the state
     * @throws NullPointerException if an argument is null
     */
    public void show(Component text, Look look) {
        this.text = Objects.requireNonNull(text, "text");
        this.look = Objects.requireNonNull(look, "look");
        this.drawnText = look.bold() ? text.copy().withStyle(ChatFormatting.BOLD) : text;
        this.textWidth = -1;
    }

    /** Returns the chip's text, as {@link #show} last set it. */
    public Component text() {
        return this.text;
    }

    /**
     * Draws the chip.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param nowSeconds the frame time in seconds
     * @param stepping true while the machine makes progress: an icon with more than one frame steps
     *     through them; otherwise it shows its first frame
     */
    public void extract(
            GuiGraphicsExtractor graphics, Font font, double nowSeconds, boolean stepping) {
        if (this.textWidth < 0) {
            this.textWidth = font.width(this.drawnText);
        }
        Look shown = this.look;
        int width = this.textWidth + ROOM;
        int left = this.right - width;
        shown.frame().extract(graphics, left, this.top, width);
        int iconFrame = stepping ? shown.icon().frameAt(nowSeconds) : 0;
        shown.icon().extract(graphics, left + ICON_X, this.top + ICON_Y, iconFrame);
        graphics.text(
                font, this.drawnText, left + TEXT_X, this.top + TEXT_Y, shown.textColour(), true);
    }

    /**
     * The look of a chip state.
     *
     * @param frame the frame, in the colour of the state
     * @param icon the icon of the state
     * @param textColour the ARGB colour of the text, which has the vanilla shadow
     * @param bold true for a bold text, such as a finished state of the Sequencer
     */
    public record Look(Frame frame, Icon icon, int textColour, boolean bold) {
        /**
         * Checks the parts.
         *
         * @throws NullPointerException if {@code frame} or {@code icon} is null
         */
        public Look {
            Objects.requireNonNull(frame, "frame");
            Objects.requireNonNull(icon, "icon");
        }
    }

    /** The frame of a chip: a nine-slice sprite {@value #HEIGHT} px high. Immutable. */
    public sealed interface Frame permits MaskFrame, ColouredFrame {
        /**
         * Draws the frame, {@value #HEIGHT} px high.
         *
         * @param graphics the graphics of the frame
         * @param x the left edge in GUI pixels
         * @param y the top edge in GUI pixels
         * @param width the width in GUI pixels
         */
        void extract(GuiGraphicsExtractor graphics, int x, int y, int width);
    }

    /**
     * A frame from a white mask, drawn two times: in the plate colour, then in the state colour.
     *
     * @param mask the white mask sprite
     * @param plateColour the ARGB colour of the plate
     * @param stateColour the ARGB colour over the plate, with its own alpha
     */
    public record MaskFrame(Identifier mask, int plateColour, int stateColour) implements Frame {
        /**
         * Checks the mask.
         *
         * @throws NullPointerException if {@code mask} is null
         */
        public MaskFrame {
            Objects.requireNonNull(mask, "mask");
        }

        @Override
        public void extract(GuiGraphicsExtractor graphics, int x, int y, int width) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED, this.mask, x, y, width, HEIGHT, this.plateColour);
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED, this.mask, x, y, width, HEIGHT, this.stateColour);
        }
    }

    /**
     * A frame sprite that has the colours of its state, drawn as it is.
     *
     * @param sprite the frame sprite of one state
     */
    public record ColouredFrame(Identifier sprite) implements Frame {
        /**
         * Checks the sprite.
         *
         * @throws NullPointerException if {@code sprite} is null
         */
        public ColouredFrame {
            Objects.requireNonNull(sprite, "sprite");
        }

        @Override
        public void extract(GuiGraphicsExtractor graphics, int x, int y, int width) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, this.sprite, x, y, width, HEIGHT);
        }
    }

    /**
     * The icon of a chip: one or more frames of {@value #ICON_SIZE} x {@value #ICON_SIZE} px, the
     * frame at rest first. Immutable.
     */
    public sealed interface Icon permits IconSteps, IconStrip {
        /** Returns how many frames the icon has, 1 or more. */
        int frameCount();

        /** Returns how many frames a second the icon shows while it steps, 1 or more. */
        int framesPerSecond();

        /**
         * Draws one frame.
         *
         * @param graphics the graphics of the frame
         * @param x the left edge in GUI pixels
         * @param y the top edge in GUI pixels
         * @param frame the frame to draw, 0 to {@link #frameCount} - 1
         */
        void extract(GuiGraphicsExtractor graphics, int x, int y, int frame);

        /**
         * Returns the frame of a stepping icon at a time. With one frame, and always with reduced
         * motion, it is 0: the frame at rest.
         *
         * @param nowSeconds the frame time in seconds
         * @return the frame, 0 to {@link #frameCount} - 1
         */
        default int frameAt(double nowSeconds) {
            if (frameCount() == 1 || MotionSettings.reducedMotion()) {
                return 0;
            }
            return Math.floorMod((long) Math.floor(nowSeconds * framesPerSecond()), frameCount());
        }
    }

    /**
     * An icon with one sprite for each frame. A sprite may come more than one time.
     *
     * @param sprites the {@value #ICON_SIZE} px sprites in the order of the steps, the one at rest
     *     first
     * @param framesPerSecond how many steps a second
     */
    public record IconSteps(List<Identifier> sprites, int framesPerSecond) implements Icon {
        /**
         * Copies the list and checks the values.
         *
         * @throws NullPointerException if {@code sprites} is or holds null
         * @throws IllegalArgumentException if {@code sprites} is empty or {@code framesPerSecond}
         *     is below 1
         */
        public IconSteps {
            sprites = List.copyOf(sprites);
            checkFrames(sprites.size(), framesPerSecond);
        }

        /**
         * Returns an icon that does not move.
         *
         * @param sprite the {@value #ICON_SIZE} px sprite
         * @throws NullPointerException if {@code sprite} is null
         */
        public static IconSteps still(Identifier sprite) {
            return new IconSteps(List.of(sprite), 1);
        }

        @Override
        public int frameCount() {
            return this.sprites.size();
        }

        @Override
        public void extract(GuiGraphicsExtractor graphics, int x, int y, int frame) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    this.sprites.get(frame),
                    x,
                    y,
                    ICON_SIZE,
                    ICON_SIZE);
        }
    }

    /**
     * An icon whose frames are one under the other in one sprite, {@value #ICON_SIZE} px wide and
     * {@value #ICON_SIZE} px high for each frame. The first frame is at the top.
     *
     * @param sprite the strip
     * @param frameCount how many frames the strip has
     * @param framesPerSecond how many frames a second
     */
    public record IconStrip(Identifier sprite, int frameCount, int framesPerSecond)
            implements Icon {
        /**
         * Checks the values.
         *
         * @throws NullPointerException if {@code sprite} is null
         * @throws IllegalArgumentException if {@code frameCount} or {@code framesPerSecond} is
         *     below 1
         */
        public IconStrip {
            Objects.requireNonNull(sprite, "sprite");
            checkFrames(frameCount, framesPerSecond);
        }

        @Override
        public void extract(GuiGraphicsExtractor graphics, int x, int y, int frame) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    this.sprite,
                    ICON_SIZE,
                    ICON_SIZE * this.frameCount,
                    0,
                    ICON_SIZE * frame,
                    x,
                    y,
                    ICON_SIZE,
                    ICON_SIZE);
        }
    }

    private static void checkFrames(int frameCount, int framesPerSecond) {
        if (frameCount < 1 || framesPerSecond < 1) {
            throw new IllegalArgumentException(
                    "a chip icon needs a frame and a rate: "
                            + frameCount
                            + " frames, "
                            + framesPerSecond
                            + " a second");
        }
    }
}
