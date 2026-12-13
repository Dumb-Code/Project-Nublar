package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * A short event message of a machine screen, such as "+4% Velociraptor DNA" (the {@code toast} of
 * the approved mock-ups {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html} and {@code
 * 2026-10-29-processor-screen-approved.html}). It comes in, stays and goes out, in one of two ways:
 * {@link Uncover} or {@link Slide}. At most one shows: a new message replaces the old one at once.
 * The text never fades. With reduced motion the message shows and goes at once.
 *
 * <p>The frame sprite is a nine-slice of the message body, {@value #HEIGHT} px high and as wide as
 * the text plus 16 px. It can have room for a shadow around the body ({@link FrameInsets}). The
 * accent sprite is a 2 x 8 strip at the body's left. Machine-neutral (D513): the screen passes both
 * sprites and a {@link Look} with the insets, the text colour and the {@link Motion}.
 *
 * <p>Call {@link #place} when the screen places its parts, {@link #show} for a new message and
 * {@link #extract} once per frame. The screen reads {@link #text} into its narration while {@link
 * #isShowing}. Client thread only.
 */
public final class EventMessage {
    /** The height of the message body in GUI pixels. */
    public static final int HEIGHT = 14;

    private static final int ROOM = 16;
    private static final int ACCENT_X = 4;
    private static final int ACCENT_Y = 3;
    private static final int ACCENT_WIDTH = 2;
    private static final int ACCENT_HEIGHT = 8;
    private static final int TEXT_X = 10;
    private static final int TEXT_Y = 4;

    /** The clip of an uncovered message: the mock-up's 2 px each side and 5 px below the body. */
    private static final int CLIP_SIDE = 2;

    private static final int CLIP_BELOW = 5;

    private final Look look;
    private Identifier frame;
    private int centreX;
    private int top;
    private @Nullable Component text;
    private @Nullable Identifier accent;
    private double shownAtSeconds;

    /** The width of {@link #text} in the screen's font; -1 until the next frame measures it. */
    private int textWidth = -1;

    /**
     * Makes a message area with no message.
     *
     * @param frame the frame sprite of the standard contrast level
     * @param look the insets, the text colour and the motion
     * @throws NullPointerException if an argument is null
     */
    public EventMessage(Identifier frame, Look look) {
        this.frame = Objects.requireNonNull(frame, "frame");
        this.look = Objects.requireNonNull(look, "look");
    }

    /**
     * Returns the width of the message body for a text: the text and its room.
     *
     * @param textWidth the width of the text in the screen's font
     */
    public static int bodyWidth(int textWidth) {
        return textWidth + ROOM;
    }

    /**
     * Places the message area. Call it when the screen places its parts, on open and on resize.
     *
     * @param frame the frame sprite of the player's contrast level
     * @param centreX the middle of the message body in GUI pixels
     * @param top the top edge of the message body in GUI pixels
     * @throws NullPointerException if {@code frame} is null
     */
    public void place(Identifier frame, int centreX, int top) {
        this.frame = Objects.requireNonNull(frame, "frame");
        this.centreX = centreX;
        this.top = top;
    }

    /**
     * Shows a new message from this frame on, in place of any message that shows.
     *
     * @param text the message
     * @param accent the accent sprite, in the colour of the event
     * @param nowSeconds the frame time in seconds
     * @throws NullPointerException if {@code text} or {@code accent} is null
     */
    public void show(Component text, Identifier accent, double nowSeconds) {
        this.text = Objects.requireNonNull(text, "text");
        this.accent = Objects.requireNonNull(accent, "accent");
        this.shownAtSeconds = nowSeconds;
        this.textWidth = -1;
    }

    /** Returns the last message shown, or null before the first one. */
    public @Nullable Component text() {
        return this.text;
    }

    /**
     * Returns true while the message is on the screen.
     *
     * @param nowSeconds the frame time in seconds
     */
    public boolean isShowing(double nowSeconds) {
        if (this.text == null) {
            return false;
        }
        double age = nowSeconds - this.shownAtSeconds;
        return age >= 0 && age < this.look.motion().lifeSeconds();
    }

    /**
     * Returns how much of the message body is uncovered at a time, from its bottom edge up, in GUI
     * pixels: 0 to {@link #HEIGHT} with {@link Uncover}. Always {@link #HEIGHT} with {@link Slide}
     * and with reduced motion.
     *
     * @param nowSeconds the frame time in seconds
     */
    public int uncoveredHeight(double nowSeconds) {
        return switch (this.look.motion()) {
            case Uncover _ -> (int) Math.round(HEIGHT * shownPart(nowSeconds));
            case Slide _ -> HEIGHT;
        };
    }

    /**
     * Returns how far below its place the message is at a time, in GUI pixels: the full travel of a
     * {@link Slide} at the start and the end, 0 while it stays. Always 0 with {@link Uncover} and
     * with reduced motion.
     *
     * @param nowSeconds the frame time in seconds
     */
    public int slideOffset(double nowSeconds) {
        return switch (this.look.motion()) {
            case Uncover _ -> 0;
            case Slide slide ->
                    (int) Math.round(slide.travelPixels() * (1 - shownPart(nowSeconds)));
        };
    }

    /** Returns how far the message has come in at a time: 0 at both ends, 1 while it stays. */
    private double shownPart(double nowSeconds) {
        if (MotionSettings.reducedMotion()) {
            return 1;
        }
        Motion motion = this.look.motion();
        double age = nowSeconds - this.shownAtSeconds;
        if (age < motion.inSeconds()) {
            return Easing.EMPHASIZED_DECELERATE.apply(age / motion.inSeconds());
        }
        double outAge = age - motion.outStartSeconds();
        return 1 - Easing.EMPHASIZED_ACCELERATE.apply(outAge / motion.outSeconds());
    }

    /**
     * Draws the message where it is at this frame, or nothing when none shows.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param nowSeconds the frame time in seconds
     */
    public void extract(GuiGraphicsExtractor graphics, Font font, double nowSeconds) {
        Component shown = this.text;
        Identifier shownAccent = this.accent;
        if (shown == null || shownAccent == null || !isShowing(nowSeconds)) {
            return;
        }
        if (this.textWidth < 0) {
            this.textWidth = font.width(shown);
        }
        int uncovered = uncoveredHeight(nowSeconds);
        if (uncovered == 0) {
            return;
        }
        int width = bodyWidth(this.textWidth);
        int left = this.centreX - width / 2;
        // The mock-up keeps the clip while the message stays, so its shadow does not jump.
        boolean clipped = this.look.motion() instanceof Uncover;
        if (clipped) {
            graphics.enableScissor(
                    left - CLIP_SIDE,
                    this.top + HEIGHT - uncovered,
                    left + width + CLIP_SIDE,
                    this.top + HEIGHT + CLIP_BELOW);
        }
        int y = this.top + slideOffset(nowSeconds);
        FrameInsets insets = this.look.insets();
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.frame,
                left - insets.left(),
                y - insets.top(),
                width + insets.left() + insets.right(),
                HEIGHT + insets.top() + insets.bottom());
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                shownAccent,
                left + ACCENT_X,
                y + ACCENT_Y,
                ACCENT_WIDTH,
                ACCENT_HEIGHT);
        graphics.text(font, shown, left + TEXT_X, y + TEXT_Y, this.look.textColour(), true);
        if (clipped) {
            graphics.disableScissor();
        }
    }

    /**
     * What a machine sets for its messages.
     *
     * @param insets the room of the frame sprite around the message body
     * @param textColour the ARGB colour of the text, which has the vanilla shadow
     * @param motion how the message comes in and goes out
     */
    public record Look(FrameInsets insets, int textColour, Motion motion) {
        /**
         * Checks the parts.
         *
         * @throws NullPointerException if {@code insets} or {@code motion} is null
         */
        public Look {
            Objects.requireNonNull(insets, "insets");
            Objects.requireNonNull(motion, "motion");
        }
    }

    /**
     * The room of a frame sprite around the message body, in GUI pixels, for example for a shadow.
     *
     * @param left the room left of the body
     * @param top the room above the body
     * @param right the room right of the body
     * @param bottom the room below the body
     */
    public record FrameInsets(int left, int top, int right, int bottom) {
        /** The frame sprite is the message body, with nothing around it. */
        public static final FrameInsets NONE = new FrameInsets(0, 0, 0, 0);
    }

    /** How a message comes in and goes out, and its times. Immutable. */
    public sealed interface Motion permits Uncover, Slide {
        /** Returns the time in which the message comes in. */
        double inSeconds();

        /** Returns how long the message stays between its motion in and its motion out. */
        double staySeconds();

        /** Returns the time in which the message goes out. */
        double outSeconds();

        /** Returns the time from the start of a message to the start of its motion out. */
        default double outStartSeconds() {
            return inSeconds() + staySeconds();
        }

        /** Returns how long a message is on the screen, also with reduced motion. */
        default double lifeSeconds() {
            return outStartSeconds() + outSeconds();
        }
    }

    /**
     * The message stays in its place and is uncovered from its bottom edge up, then covered again.
     *
     * @param inSeconds the time in which it is uncovered
     * @param staySeconds how long it stays fully shown
     * @param outSeconds the time in which it is covered again
     */
    public record Uncover(double inSeconds, double staySeconds, double outSeconds)
            implements Motion {
        /**
         * Checks the times.
         *
         * @throws IllegalArgumentException if a time is not above 0 or not finite
         */
        public Uncover {
            checkTimes(inSeconds, staySeconds, outSeconds);
        }
    }

    /**
     * The whole message moves up into its place, then down out of it. Nothing covers it.
     *
     * @param inSeconds the time of the move in
     * @param staySeconds how long it stays at its place
     * @param outSeconds the time of the move out
     * @param travelPixels how far below its place the message starts and ends, in GUI pixels
     */
    public record Slide(double inSeconds, double staySeconds, double outSeconds, int travelPixels)
            implements Motion {
        /**
         * Checks the values.
         *
         * @throws IllegalArgumentException if a time is not above 0 or not finite, or {@code
         *     travelPixels} is below 0
         */
        public Slide {
            checkTimes(inSeconds, staySeconds, outSeconds);
            if (travelPixels < 0) {
                throw new IllegalArgumentException("message travel below 0: " + travelPixels);
            }
        }
    }

    private static void checkTimes(double inSeconds, double staySeconds, double outSeconds) {
        if (!(inSeconds > 0 && staySeconds > 0 && outSeconds > 0)
                || !Double.isFinite(inSeconds + staySeconds + outSeconds)) {
            throw new IllegalArgumentException(
                    "message times must be above 0: "
                            + inSeconds
                            + ", "
                            + staySeconds
                            + ", "
                            + outSeconds);
        }
    }
}
