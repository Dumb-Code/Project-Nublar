package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import java.util.function.IntConsumer;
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
 * The slider of a share, such as a donor's share of the DNA mix: a whole percent from 0 to a
 * maximum ({@code slider} of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). The track is the scale from 0 to 100 %, so
 * shares of different rows line up; the value stops at the row's maximum. The filled part is in the
 * gradient of the animal's three colours, a thin white handle stands in a gap of 1 px on each side,
 * and a dot marks the end of the track.
 *
 * <p>A click or a drag sets the value; the left and right keys step it by 1 %. The widget calls
 * {@code onChange} for each new value and {@code onRelease} when the player lets go, with the value
 * then. A key step is a change and a release at once; a key at a limit sends nothing. It plays no
 * sound: the page plays the click on release, as the vanilla slider does. Machine-neutral (D513):
 * the screen passes the sprites and the colours. Client thread only.
 */
public final class ShareSlider extends AbstractWidget {
    /** The default height of the widget and the maximum height of its handle in GUI pixels. */
    public static final int HEIGHT = 10;

    private static final int TRACK_HEIGHT = 4;
    private static final int HANDLE_WIDTH = 2;
    private static final int GAP = 1;
    private static final int END_DOT_SIZE = 2;
    private static final int FULL_PERCENT = 100;

    private final Look look;
    private final Component name;
    private final IntConsumer onChange;
    private final IntConsumer onRelease;
    private ColourSwatch colours = ColourSwatch.WHITE;
    private int value;
    private int maximum = FULL_PERCENT;
    private boolean dragging;
    private boolean movable = true;
    private int grabAbove;
    private int grabBelow;
    private int grabEnds;

    /**
     * Makes a slider at 0 % with a maximum of 100 % and no place. Place it with {@link
     * #setRectangle}.
     *
     * @param look the sprites
     * @param name the name of the share, such as the animal; the narration reads it with the value
     * @param onChange called with each new value while the player changes it
     * @param onRelease called with the value when the player lets go
     * @throws NullPointerException if an argument is null
     */
    public ShareSlider(Look look, Component name, IntConsumer onChange, IntConsumer onRelease) {
        super(0, 0, 0, HEIGHT, Component.empty());
        this.look = Objects.requireNonNull(look, "look");
        this.name = Objects.requireNonNull(name, "name");
        this.onChange = Objects.requireNonNull(onChange, "onChange");
        this.onRelease = Objects.requireNonNull(onRelease, "onRelease");
        updateMessage();
    }

    /** Returns the share in whole percent. */
    public int value() {
        return this.value;
    }

    /** Returns the highest share that the slider takes, in whole percent. */
    public int maximum() {
        return this.maximum;
    }

    /**
     * Sets the share from the page, with no call: for example when the server's genome changes.
     *
     * @param percent the share; it is held to 0 and the maximum
     */
    public void setValue(int percent) {
        this.value = Mth.clamp(percent, 0, this.maximum);
        updateMessage();
    }

    /**
     * Sets the highest share, for example what the base can give. A value above it comes down to
     * it, with no call.
     *
     * @param percent the maximum, held to 0 and 100
     */
    public void setMaximum(int percent) {
        this.maximum = Mth.clamp(percent, 0, FULL_PERCENT);
        setValue(this.value);
    }

    /**
     * Sets the three colours of the filled part.
     *
     * @param colours the animal's colours
     * @throws NullPointerException if {@code colours} is null
     */
    public void setColours(ColourSwatch colours) {
        this.colours = Objects.requireNonNull(colours, "colours");
    }

    /**
     * Sets whether the share can move. A slider that cannot move still draws its value, but takes
     * no click, key or focus ({@link #isActive}), so no drag starts on it and a click on it reaches
     * the widget under it, such as the row that the slider lies in.
     *
     * @param movable true when the player can change the share
     */
    public void setMovable(boolean movable) {
        this.movable = movable;
    }

    /**
     * Returns true while the slider takes input: shown, active and movable ({@link #setMovable}).
     */
    @Override
    public boolean isActive() {
        return super.isActive() && this.movable;
    }

    /**
     * Sets how far outside its box the slider still takes a press, so that its thin handle is easy
     * to grab. The default is 0 on each side. The drawn parts do not move, and a press past an end
     * of the track gives the value of that end.
     *
     * @param above the GUI pixels above the box
     * @param below the GUI pixels below the box
     * @param ends the GUI pixels past the left and the right end
     */
    public void setGrabMargin(int above, int below, int ends) {
        this.grabAbove = above;
        this.grabBelow = below;
        this.grabEnds = ends;
    }

    /**
     * Returns true while the slider takes input and the pointer is on its box or in its margin
     * ({@link #setGrabMargin}).
     */
    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return isActive()
                && mouseX >= getX() - this.grabEnds
                && mouseX < getRight() + this.grabEnds
                && mouseY >= getY() - this.grabAbove
                && mouseY < getBottom() + this.grabBelow;
    }

    /**
     * Returns the share that a mouse x gives: its place on the track, rounded to the nearest whole
     * percent and held to 0 and the maximum.
     *
     * @param mouseX the mouse x in GUI pixels
     */
    public int valueAt(double mouseX) {
        if (getWidth() <= 0) {
            return 0;
        }
        int percent = (int) Math.round((mouseX - getX()) * FULL_PERCENT / getWidth());
        return Mth.clamp(percent, 0, this.maximum);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        this.dragging = true;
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
            this.onRelease.accept(this.value);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isActive() || !(event.isLeft() || event.isRight())) {
            return false;
        }
        int stepped = Mth.clamp(this.value + (event.isLeft() ? -1 : 1), 0, this.maximum);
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
        setMessage(Component.translatable("options.percent_value", this.name, this.value));
    }

    /** Plays no sound: the page plays the click when the player lets go. */
    @Override
    public void playDownSound(SoundManager soundManager) {
        // The page plays the click on release.
    }

    /** Draws the fill, the track, the end dot and the handle. */
    @Override
    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = getX();
        int right = getX() + getWidth();
        int height = handleHeight();
        int trackY = getY() + (height - TRACK_HEIGHT) / 2;
        int handle = handleCentre();
        int gap = GAP + HANDLE_WIDTH / 2;
        this.colours.extractGradient(
                graphics, this.look.fill(), left, trackY, handle - left - gap, TRACK_HEIGHT);
        blit(graphics, this.look.track(), handle + gap, trackY, right - handle - gap, TRACK_HEIGHT);
        blit(
                graphics,
                this.look.endDot(),
                right - END_DOT_SIZE - 1,
                trackY + 1,
                END_DOT_SIZE,
                END_DOT_SIZE);
        blit(graphics, this.look.handle(), handle - HANDLE_WIDTH / 2, getY(), HANDLE_WIDTH, height);
    }

    /** Returns the height of the handle, limited to the room of the slider. */
    public int handleHeight() {
        return Math.min(HEIGHT, getHeight());
    }

    /** The handle's middle: its share of the track, kept 2 px inside each end. */
    private int handleCentre() {
        return getX() + handleCentre(getWidth(), this.value);
    }

    private static int handleCentre(int width, int percent) {
        int place = (int) Math.round(width * (double) percent / FULL_PERCENT);
        return Mth.clamp(place, 2, width - 2);
    }

    /**
     * Returns the left edge of the handle at a share, from the slider's left edge, so a screen can
     * keep a text clear of it.
     *
     * @param width the slider's width in GUI pixels
     * @param percent the share, 0 to 100
     */
    public static int handleLeft(int width, int percent) {
        return handleCentre(width, percent) - HANDLE_WIDTH / 2;
    }

    private static void blit(
            GuiGraphicsExtractor graphics, Identifier sprite, int x, int y, int width, int height) {
        if (width > 0) {
            graphics.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(
                NarratedElementType.TITLE,
                Component.translatable("gui.narrate.slider", getMessage()));
        if (isActive()) {
            output.add(
                    NarratedElementType.USAGE,
                    Component.translatable(
                            isFocused()
                                    ? "narration.slider.usage.focused"
                                    : "narration.slider.usage.hovered"));
        }
    }

    /**
     * The sprites of a share slider.
     *
     * @param track the empty track after the handle: a nine-slice, 4 px high
     * @param fill the white filled part before the handle, which the slider tints in the gradient
     *     of its colours
     * @param handle the white 2 x 10 handle
     * @param endDot the 2 x 2 dot at the end of the track
     */
    public record Look(Identifier track, Identifier fill, Identifier handle, Identifier endDot) {
        /**
         * Checks the sprites.
         *
         * @throws NullPointerException if a sprite is null
         */
        public Look {
            Objects.requireNonNull(track, "track");
            Objects.requireNonNull(fill, "fill");
            Objects.requireNonNull(handle, "handle");
            Objects.requireNonNull(endDot, "endDot");
        }
    }
}
