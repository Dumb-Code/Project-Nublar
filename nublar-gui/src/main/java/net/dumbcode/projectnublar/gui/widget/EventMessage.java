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
 * the approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). It slides up
 * into its place, stays and slides down out of it. At most one shows: a new message replaces the
 * old one at once. The text never fades; only its place moves. With reduced motion it shows and
 * goes at once.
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

    /** The clip of a sliding message: the mock-up's 2 px each side and 5 px below the body. */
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
        Motion motion = this.look.motion();
        double end =
                MotionSettings.reducedMotion() ? motion.outStartSeconds() : motion.lifeSeconds();
        return age >= 0 && age < end;
    }

    /**
     * Returns how far below its place the message is at a time, in GUI pixels: the full travel at
     * the start of the slide in and the end of the slide out, 0 while it stays. Always 0 with
     * reduced motion.
     *
     * @param nowSeconds the frame time in seconds
     */
    public int slideOffset(double nowSeconds) {
        if (MotionSettings.reducedMotion()) {
            return 0;
        }
        Motion motion = this.look.motion();
        double age = nowSeconds - this.shownAtSeconds;
        double outAge = age - motion.outStartSeconds();
        double out;
        if (age < motion.inSeconds()) {
            out = 1 - Easing.EMPHASIZED_DECELERATE.apply(age / motion.inSeconds());
        } else if (outAge > 0) {
            out = Easing.EMPHASIZED_ACCELERATE.apply(outAge / motion.outSeconds());
        } else {
            out = 0;
        }
        return (int) Math.round(motion.travelPixels() * out);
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
        int width = this.textWidth + ROOM;
        int left = this.centreX - width / 2;
        int offset = slideOffset(nowSeconds);
        // A message that travels its own height comes out of an edge: the clip is its box. A
        // shorter travel moves the whole message.
        boolean clipped = offset > 0 && this.look.motion().travelPixels() >= HEIGHT;
        if (clipped && offset >= HEIGHT) {
            return;
        }
        if (clipped) {
            graphics.enableScissor(
                    left - CLIP_SIDE,
                    this.top,
                    left + width + CLIP_SIDE,
                    this.top + HEIGHT + CLIP_BELOW);
        }
        int y = this.top + offset;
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
     * @param motion the times and the travel of the slide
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

    /**
     * The times of a message and how far it slides.
     *
     * @param inSeconds the time of the slide in
     * @param staySeconds how long the message stays at its place
     * @param outSeconds the time of the slide out
     * @param travelPixels how far below its place the slide starts and ends. From {@value #HEIGHT}
     *     on, the message comes out of an edge below it: its own box clips it. With less, the whole
     *     message shows while it moves
     */
    public record Motion(
            double inSeconds, double staySeconds, double outSeconds, int travelPixels) {
        /**
         * Checks the values.
         *
         * @throws IllegalArgumentException if a time is not above 0 or not finite, or {@code
         *     travelPixels} is below 0
         */
        public Motion {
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
            if (travelPixels < 0) {
                throw new IllegalArgumentException("message travel below 0: " + travelPixels);
            }
        }

        /** Returns the time from the start of a message to the start of its slide out. */
        public double outStartSeconds() {
            return this.inSeconds + this.staySeconds;
        }

        /** Returns how long a message is on the screen with full motion: in, stay and out. */
        public double lifeSeconds() {
            return outStartSeconds() + this.outSeconds;
        }
    }
}
