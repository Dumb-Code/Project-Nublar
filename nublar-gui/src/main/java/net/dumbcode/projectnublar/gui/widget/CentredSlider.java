package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import java.util.function.IntConsumer;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

/**
 * A slider centred on 0, such as a gene edit: a whole percent from {@code -range} to {@code
 * +range}, with the range at each end ("-22%", "+22%"), as the gene control of the approved mock-up
 * {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html} ({@code drawEA}) draws it. A mark shows
 * the centre. The fill grows from the centre to the handle: in the two gain colours to the right,
 * in the loss colour to the left. The white handle gets thinner while the player drags it, on a
 * spring (500, 0.8); with reduced motion it changes at once. A range of 0 is a locked slider: it
 * takes no input, keeps 0 and shows no range texts.
 *
 * <p>A click or a drag sets the value; the left and right keys step it by 1 %. The widget calls
 * {@code onChange} for each new value and {@code onRelease} when the player lets go, with the value
 * then. A key step is a change and a release at once; a key at a limit sends nothing. It plays no
 * sound: the page plays the click on release.
 *
 * <p>The page draws it with {@link #extract}, which takes the screen's font, after {@link #step}
 * once per frame. Machine-neutral (D513): the screen passes the sprites and the colours. Client
 * thread only.
 */
public final class CentredSlider extends AbstractWidget {
    /** The height of the widget in GUI pixels: the handle and the range texts under the track. */
    public static final int HEIGHT = 19;

    private static final int TRACK_TOP = 3;
    private static final int TRACK_HEIGHT = 4;
    private static final int MARK_TOP = 1;
    private static final int MARK_WIDTH = 1;
    private static final int MARK_HEIGHT = 8;
    private static final int HANDLE_HEIGHT = 10;
    private static final int TEXT_TOP = 12;
    private static final double HANDLE_AT_REST = 2.5;
    private static final double HANDLE_DRAGGED = 1;
    private static final ExactSpring.Tuning HANDLE_SPRING = new ExactSpring.Tuning(500, 0.8);

    private final Look look;
    private final Component name;
    private final IntConsumer onChange;
    private final IntConsumer onRelease;
    private final ExactSpring handleWidth = new ExactSpring(HANDLE_SPRING, HANDLE_AT_REST);
    private int range;
    private int value;
    private boolean dragging;
    private Component lowText = Component.empty();
    private Component highText = Component.empty();

    /**
     * Makes a locked slider at 0 with no place. Place it with {@link #setRectangle} and give it a
     * range with {@link #setRange}.
     *
     * @param look the sprites and the colours
     * @param name the name of the value, such as the gene; the narration reads it with the value
     * @param onChange called with each new value while the player changes it
     * @param onRelease called with the value when the player lets go
     * @throws NullPointerException if an argument is null
     */
    public CentredSlider(Look look, Component name, IntConsumer onChange, IntConsumer onRelease) {
        super(0, 0, 0, HEIGHT, Component.empty());
        this.look = Objects.requireNonNull(look, "look");
        this.name = Objects.requireNonNull(name, "name");
        this.onChange = Objects.requireNonNull(onChange, "onChange");
        this.onRelease = Objects.requireNonNull(onRelease, "onRelease");
        updateMessage();
    }

    /** Returns the value in whole percent, from {@code -range()} to {@code range()}. */
    public int value() {
        return this.value;
    }

    /** Returns the range in whole percent; 0 for a locked slider. */
    public int range() {
        return this.range;
    }

    /** Returns true for a range of 0: the slider takes no input. */
    public boolean isLocked() {
        return this.range == 0;
    }

    /**
     * Sets the range and the texts at the ends. A value outside the new range comes in to it, with
     * no call.
     *
     * @param percent the range in whole percent, 0 or more
     * @throws IllegalArgumentException if {@code percent} is below 0
     */
    public void setRange(int percent) {
        if (percent < 0) {
            throw new IllegalArgumentException("slider range below 0: " + percent);
        }
        this.range = percent;
        this.lowText = percent == 0 ? Component.empty() : Component.literal("-" + percent + "%");
        this.highText = percent == 0 ? Component.empty() : Component.literal("+" + percent + "%");
        setValue(this.value);
    }

    /**
     * Returns the text at the left end, such as "-22%"; empty for a locked slider. Number texts are
     * literal, as {@code PercentBar}'s are.
     */
    public Component lowRangeText() {
        return this.lowText;
    }

    /** Returns the text at the right end, such as "+22%"; empty for a locked slider. */
    public Component highRangeText() {
        return this.highText;
    }

    /**
     * Sets the value from the page, with no call: for example when the server's genome changes.
     *
     * @param percent the value; it is held to the range
     */
    public void setValue(int percent) {
        this.value = Mth.clamp(percent, -this.range, this.range);
        updateMessage();
    }

    /**
     * Returns the value that a mouse x gives: its distance from the centre as a share of the half
     * width times the range, rounded to the nearest whole percent and held to the range.
     *
     * @param mouseX the mouse x in GUI pixels
     */
    public int valueAt(double mouseX) {
        int half = halfWidth();
        if (half <= 0) {
            return 0;
        }
        int percent = (int) Math.round((mouseX - centreX()) / half * this.range);
        return Mth.clamp(percent, -this.range, this.range);
    }

    /**
     * The whole pixels from the centre to each end of the range. The ends lie at the same distance
     * on both sides, at the track's ends for an odd width (the mock-up's 100 px track has its
     * centre mark at 50 and its range ends at 0 and 100).
     */
    private int halfWidth() {
        return getWidth() / 2;
    }

    private int centreX() {
        return getX() + halfWidth();
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (isLocked()) {
            return;
        }
        this.dragging = true;
        this.handleWidth.set(HANDLE_DRAGGED);
        change(valueAt(event.x()));
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        if (this.dragging) {
            change(valueAt(event.x()));
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        if (this.dragging) {
            this.dragging = false;
            this.handleWidth.set(HANDLE_AT_REST);
            this.onRelease.accept(this.value);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (isLocked() || !isActive() || !(event.isLeft() || event.isRight())) {
            return false;
        }
        int stepped = Mth.clamp(this.value + (event.isLeft() ? -1 : 1), -this.range, this.range);
        if (stepped != this.value) {
            change(stepped);
            this.onRelease.accept(stepped);
        }
        return true;
    }

    private void change(int percent) {
        if (percent != this.value) {
            this.value = percent;
            updateMessage();
            this.onChange.accept(percent);
        }
    }

    private void updateMessage() {
        String signed = this.value > 0 ? "+" + this.value : Integer.toString(this.value);
        setMessage(Component.translatable("options.percent_value", this.name, signed));
    }

    /**
     * Moves the handle's width on by one frame.
     *
     * @param stepSeconds the frame time in seconds
     */
    public void step(double stepSeconds) {
        this.handleWidth.step(stepSeconds);
    }

    /** Returns the width of the handle at this frame in whole GUI pixels: 3 at rest, 1 dragged. */
    public int handleWidth() {
        return Math.max(1, (int) Math.round(this.handleWidth.value()));
    }

    /** Plays no sound: the page plays the click when the player lets go. */
    @Override
    public void playDownSound(SoundManager soundManager) {
        // The page plays the click on release.
    }

    /** Draws nothing: the page draws the slider with {@link #extract}, which has the font. */
    @Override
    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // The page calls extract with the screen's font.
    }

    /**
     * Draws the track, the centre mark, the fill, the handle and the range texts.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     */
    public void extract(GuiGraphicsExtractor graphics, Font font) {
        if (!this.visible) {
            return;
        }
        int trackY = getY() + TRACK_TOP;
        int centre = centreX();
        int handleWide = handleWidth();
        int handle = centre + handleOffset();
        blit(graphics, this.look.track(), getX(), trackY, getWidth(), TRACK_HEIGHT, -1);
        int markColour = this.look.markColour();
        blit(
                graphics,
                this.look.mark(),
                centre,
                getY() + MARK_TOP,
                MARK_WIDTH,
                MARK_HEIGHT,
                markColour);
        extractFill(graphics, centre, handle, handleWide);
        blit(
                graphics,
                this.look.handle(),
                handle - handleWide / 2,
                getY(),
                handleWide,
                HANDLE_HEIGHT,
                -1);
        int textY = getY() + TEXT_TOP;
        graphics.text(font, this.lowText, getX(), textY, this.look.lossColour(), true);
        int highX = getX() + getWidth() - font.width(this.highText);
        graphics.text(font, this.highText, highX, textY, this.look.gainColour(), true);
    }

    /** The handle's distance from the centre: the value's share of the half width. */
    private int handleOffset() {
        if (this.range == 0) {
            return 0;
        }
        return (int) Math.round((double) this.value / this.range * halfWidth());
    }

    /** The fill from beside the centre mark up to the handle's edge, as the mock-up draws it. */
    private void extractFill(
            GuiGraphicsExtractor graphics, int centre, int handle, int handleWide) {
        int trackY = getY() + TRACK_TOP;
        int gap = 1 + handleWide / 2;
        if (this.value > 0) {
            int width = handle - centre - gap;
            int firstHalf = width / 2;
            blit(
                    graphics,
                    this.look.fill(),
                    centre + 1,
                    trackY,
                    firstHalf,
                    TRACK_HEIGHT,
                    this.look.gainColour());
            blit(
                    graphics,
                    this.look.fill(),
                    centre + 1 + firstHalf,
                    trackY,
                    width - firstHalf,
                    TRACK_HEIGHT,
                    this.look.gainEndColour());
        } else if (this.value < 0) {
            int left = handle + gap;
            blit(
                    graphics,
                    this.look.fill(),
                    left,
                    trackY,
                    centre - left,
                    TRACK_HEIGHT,
                    this.look.lossColour());
        }
    }

    private static void blit(
            GuiGraphicsExtractor graphics,
            Identifier sprite,
            int x,
            int y,
            int width,
            int height,
            int colour) {
        if (width > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, colour);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(
                NarratedElementType.TITLE,
                Component.translatable("gui.narrate.slider", getMessage()));
        if (this.active && !isLocked()) {
            output.add(
                    NarratedElementType.USAGE,
                    Component.translatable(
                            isFocused()
                                    ? "narration.slider.usage.focused"
                                    : "narration.slider.usage.hovered"));
        }
    }

    /**
     * The sprites and the colours of a centred slider.
     *
     * @param track the empty track: a nine-slice, 4 px high, with its end dots
     * @param mark the white 1 x 8 centre mark, which the slider tints {@code markColour}
     * @param fill the white fill, which the slider tints
     * @param handle the white handle, 10 px high, stretched to its width
     * @param markColour the ARGB colour of the centre mark, such as the dim text colour
     * @param gainColour the ARGB colour of the left half of a gain's fill and of the "+" text
     * @param gainEndColour the ARGB colour of the right half of a gain's fill
     * @param lossColour the ARGB colour of a loss's fill and of the "-" text
     */
    public record Look(
            Identifier track,
            Identifier mark,
            Identifier fill,
            Identifier handle,
            int markColour,
            int gainColour,
            int gainEndColour,
            int lossColour) {
        /**
         * Checks the sprites.
         *
         * @throws NullPointerException if a sprite is null
         */
        public Look {
            Objects.requireNonNull(track, "track");
            Objects.requireNonNull(mark, "mark");
            Objects.requireNonNull(fill, "fill");
            Objects.requireNonNull(handle, "handle");
        }
    }
}
