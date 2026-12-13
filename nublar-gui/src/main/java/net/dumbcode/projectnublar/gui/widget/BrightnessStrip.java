package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import java.util.function.DoubleConsumer;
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
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * The brightness strip beside a {@link ColourWheel} (picture C5 option B, D583): a vertical strip
 * from full brightness at the top to none at the bottom, in the wheel's colour, with a marker at
 * the chosen brightness. The strip sprite is white to black, and the page tints it with the wheel's
 * colour at full brightness. The marker is centred on the strip and is the highlighted sprite while
 * the player drags it (D354).
 *
 * <p>A click or a drag gives a brightness; the arrow keys step it by 1 %. The widget calls {@code
 * onChange} with each new brightness and {@code onRelease} when the player lets go; a key step is a
 * change and a release at once; a key at a limit sends nothing. It plays no sound: the page plays
 * the click on release. Client thread only.
 */
public final class BrightnessStrip extends AbstractWidget {
    private static final int MARKER_WIDTH = 10;
    private static final int MARKER_HEIGHT = 5;
    private static final double KEY_STEP = 0.01;

    private final Look look;
    private final DoubleConsumer onChange;
    private final Runnable onRelease;
    private double brightness = 1;
    private int tint = 0xFFFFFFFF;
    private boolean dragging;

    /**
     * Makes a strip at full brightness, white, with no place. Place it with {@link #setRectangle}.
     *
     * @param look the sprites
     * @param name what the strip changes, such as "Brightness"; the narration reads it
     * @param onChange called with each new brightness while the player changes it
     * @param onRelease called when the player lets go
     * @throws NullPointerException if an argument is null
     */
    public BrightnessStrip(Look look, Component name, DoubleConsumer onChange, Runnable onRelease) {
        super(0, 0, 0, 0, Objects.requireNonNull(name, "name"));
        this.look = Objects.requireNonNull(look, "look");
        this.onChange = Objects.requireNonNull(onChange, "onChange");
        this.onRelease = Objects.requireNonNull(onRelease, "onRelease");
    }

    /** Returns the brightness, from 0 to 1. */
    public double brightness() {
        return this.brightness;
    }

    /**
     * Sets the brightness from the page, with no call.
     *
     * @param brightness the brightness, held to 0 and 1
     */
    public void setBrightness(double brightness) {
        this.brightness = Mth.clamp(brightness, 0.0, 1.0);
    }

    /**
     * Sets the colour of the strip: the wheel's colour at full brightness.
     *
     * @param argb the ARGB colour
     */
    public void setTint(int argb) {
        this.tint = argb;
    }

    /**
     * Returns the brightness that a mouse y gives: 1 at the top edge, 0 at the bottom edge, held to
     * 0 and 1 beyond them.
     *
     * @param mouseY the mouse y in GUI pixels
     */
    public double brightnessAt(double mouseY) {
        if (getHeight() <= 0) {
            return this.brightness;
        }
        return Mth.clamp(1 - (mouseY - getY()) / getHeight(), 0.0, 1.0);
    }

    /** Returns the y of the marker's middle in GUI pixels: the place of the brightness. */
    public double markerCentreY() {
        return getY() + (1 - this.brightness) * getHeight();
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        this.dragging = true;
        change(brightnessAt(event.y()));
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        if (this.dragging) {
            change(brightnessAt(event.y()));
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        if (this.dragging) {
            this.dragging = false;
            this.onRelease.run();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean up = event.isUp() || event.isRight();
        if (!isActive() || !(up || event.isDown() || event.isLeft())) {
            return false;
        }
        double stepped = Mth.clamp(this.brightness + (up ? KEY_STEP : -KEY_STEP), 0.0, 1.0);
        if (stepped != this.brightness) {
            change(stepped);
            this.onRelease.run();
        }
        return true;
    }

    private void change(double newBrightness) {
        if (newBrightness != this.brightness) {
            this.brightness = newBrightness;
            this.onChange.accept(newBrightness);
        }
    }

    /** Plays no sound: the page plays the click when the player lets go. */
    @Override
    public void playDownSound(SoundManager soundManager) {
        // The page plays the click on release.
    }

    /** Draws the tinted strip and the marker. */
    @Override
    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.look.strip(),
                getX(),
                getY(),
                getWidth(),
                getHeight(),
                ARGB.opaque(this.tint));
        int markerX = getX() + Math.floorDiv(getWidth() - MARKER_WIDTH, 2);
        int markerY = (int) Math.round(markerCentreY()) - MARKER_HEIGHT / 2;
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.dragging ? this.look.markerDragged() : this.look.marker(),
                markerX,
                markerY,
                MARKER_WIDTH,
                MARKER_HEIGHT);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(
                NarratedElementType.TITLE,
                Component.translatable(
                        "options.percent_value",
                        getMessage(),
                        (int) Math.round(this.brightness * 100)));
        if (this.active) {
            output.add(
                    NarratedElementType.USAGE,
                    Component.translatable(
                            isFocused()
                                    ? "narration.slider.usage.focused"
                                    : "narration.slider.usage.hovered"));
        }
    }

    /**
     * The sprites of a brightness strip.
     *
     * @param strip the white-to-black strip, stretched to the widget's size and tinted
     * @param marker the 10 x 5 marker, centred on the strip at the brightness
     * @param markerDragged the marker while the player drags it
     */
    public record Look(Identifier strip, Identifier marker, Identifier markerDragged) {
        /**
         * Checks the sprites.
         *
         * @throws NullPointerException if a sprite is null
         */
        public Look {
            Objects.requireNonNull(strip, "strip");
            Objects.requireNonNull(marker, "marker");
            Objects.requireNonNull(markerDragged, "markerDragged");
        }
    }
}
