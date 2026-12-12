package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;

/**
 * A colour wheel: the hue round the disc and the saturation out from its centre, with a blip on the
 * chosen colour (picture C5 option B, D583). It draws three shipped sprites and makes no texture
 * (decision 26): the disc at full brightness, a black shade over it with the alpha of 1 minus the
 * brightness, and the blip, which is the highlighted sprite while the player drags it (D354). The
 * hue turns as the disc sprite has it: red to the right, yellow above it, counter-clockwise.
 *
 * <p>A click inside the disc, or a drag that started there, gives a hue and a saturation; a drag
 * past the edge stays on the edge. The hit test uses the widget's place at the time of the input,
 * so it follows the wheel when the page moves it. The widget calls {@code onChange} with each new
 * colour and {@code onRelease} when the player lets go. It plays no sound: the page plays the click
 * on release. The brightness comes from a {@link BrightnessStrip} through the page. The narration
 * reads the name, the hue and the saturation as percents, and the page's usage text; the page gives
 * these texts (D513). Client thread only.
 */
public final class ColourWheel extends AbstractWidget {
    private static final int BLIP_SIZE = 7;
    private static final int BLIP_HALF = BLIP_SIZE / 2;
    private static final int FULL_PERCENT = 100;

    private final Look look;
    private final Texts texts;
    private final Listener onChange;
    private final Runnable onRelease;
    private double hue;
    private double saturation;
    private double brightness = 1;
    private boolean dragging;
    private Component hueText = Component.empty();
    private Component saturationText = Component.empty();

    /**
     * Makes a wheel on red at no saturation and full brightness, with no place. Place it with
     * {@link #setRectangle}, as a square.
     *
     * @param look the sprites
     * @param texts the name, the value names and the usage that the narration reads
     * @param onChange called with each new hue and saturation while the player changes them
     * @param onRelease called when the player lets go
     * @throws NullPointerException if an argument is null
     */
    public ColourWheel(Look look, Texts texts, Listener onChange, Runnable onRelease) {
        super(0, 0, 0, 0, Objects.requireNonNull(texts, "texts").name());
        this.look = Objects.requireNonNull(look, "look");
        this.texts = texts;
        this.onChange = Objects.requireNonNull(onChange, "onChange");
        this.onRelease = Objects.requireNonNull(onRelease, "onRelease");
        updateValueTexts();
    }

    /** Returns the hue, from 0 (red) up to 1. */
    public double hue() {
        return this.hue;
    }

    /** Returns the saturation, from 0 at the centre to 1 at the edge. */
    public double saturation() {
        return this.saturation;
    }

    /**
     * Sets the colour from the page, with no call: for example when the player picks a layer.
     *
     * @param hue the hue; it wraps round to 0 up to 1
     * @param saturation the saturation, held to 0 and 1
     */
    public void setColour(double hue, double saturation) {
        this.hue = Mth.positiveModulo(hue, 1.0);
        this.saturation = Mth.clamp(saturation, 0.0, 1.0);
        updateValueTexts();
    }

    /**
     * Sets the brightness that the shade shows.
     *
     * @param brightness the brightness, held to 0 and 1
     */
    public void setBrightness(double brightness) {
        this.brightness = Mth.clamp(brightness, 0.0, 1.0);
    }

    private double radius() {
        return getWidth() / 2.0;
    }

    private double centreX() {
        return getX() + radius();
    }

    private double centreY() {
        return getY() + radius();
    }

    /**
     * Returns true when a point is on the disc.
     *
     * @param x the x in GUI pixels
     * @param y the y in GUI pixels
     */
    public boolean isInDisc(double x, double y) {
        double radius = radius();
        return radius > 0 && Math.hypot(x - centreX(), y - centreY()) <= radius;
    }

    /**
     * Returns the saturation of a point: its distance from the centre as a share of the radius. A
     * point outside the disc gives more than 1.
     *
     * @param x the x in GUI pixels
     * @param y the y in GUI pixels
     */
    public double saturationAt(double x, double y) {
        double radius = radius();
        return radius > 0 ? Math.hypot(x - centreX(), y - centreY()) / radius : 0;
    }

    /**
     * Returns the hue of a point: its angle round the centre, counter-clockwise from the right, as
     * a share of a full turn, 0 up to 1. The centre gives 0.
     *
     * @param x the x in GUI pixels
     * @param y the y in GUI pixels
     */
    public double hueAt(double x, double y) {
        double angle = Math.atan2(centreY() - y, x - centreX());
        return Mth.positiveModulo(angle / (2 * Math.PI), 1.0);
    }

    /** Returns the x of the blip's centre in GUI pixels: the place of the colour on the disc. */
    public double blipCentreX() {
        return centreX() + Math.cos(2 * Math.PI * this.hue) * this.saturation * radius();
    }

    /** Returns the y of the blip's centre in GUI pixels: the place of the colour on the disc. */
    public double blipCentreY() {
        return centreY() - Math.sin(2 * Math.PI * this.hue) * this.saturation * radius();
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        if (isInDisc(event.x(), event.y())) {
            this.dragging = true;
            pick(event.x(), event.y());
        }
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dragX, double dragY) {
        if (this.dragging) {
            pick(event.x(), event.y());
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        if (this.dragging) {
            this.dragging = false;
            this.onRelease.run();
        }
    }

    private void pick(double x, double y) {
        double newHue = hueAt(x, y);
        double newSaturation = Math.min(1.0, saturationAt(x, y));
        if (newHue != this.hue || newSaturation != this.saturation) {
            this.hue = newHue;
            this.saturation = newSaturation;
            updateValueTexts();
            this.onChange.onChange(newHue, newSaturation);
        }
    }

    /** Plays no sound: the page plays the click when the player lets go. */
    @Override
    public void playDownSound(SoundManager soundManager) {
        // The page plays the click on release.
    }

    /** Draws the disc, the shade of the brightness and the blip. */
    @Override
    protected void extractWidgetRenderState(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int size = getWidth();
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED, this.look.wheel(), getX(), getY(), size, size);
        float shade = (float) (1 - this.brightness);
        if (shade > 0) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    this.look.shade(),
                    getX(),
                    getY(),
                    size,
                    size,
                    ARGB.white(shade));
        }
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.dragging ? this.look.blipDragged() : this.look.blip(),
                (int) Math.round(blipCentreX()) - BLIP_HALF,
                (int) Math.round(blipCentreY()) - BLIP_HALF,
                BLIP_SIZE,
                BLIP_SIZE);
    }

    /** Builds the narration's value texts; called only when the colour changes. */
    private void updateValueTexts() {
        int huePercent = Math.floorMod((int) Math.round(this.hue * FULL_PERCENT), FULL_PERCENT);
        int saturationPercent = (int) Math.round(this.saturation * FULL_PERCENT);
        this.hueText =
                Component.translatable("options.percent_value", this.texts.hue(), huePercent);
        this.saturationText =
                Component.translatable(
                        "options.percent_value", this.texts.saturation(), saturationPercent);
    }

    /** Reads the name, the hue and the saturation, and how to use the wheel while it is active. */
    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, getMessage(), this.hueText, this.saturationText);
        if (this.active) {
            output.add(NarratedElementType.USAGE, this.texts.usage());
        }
    }

    /**
     * The texts of a colour wheel, which the page gives from its lang keys.
     *
     * @param name what the wheel colours, such as the selected layer
     * @param hue the name of the hue; the narration reads it with the hue as a percent of a turn
     * @param saturation the name of the saturation; the narration reads it with its percent
     * @param usage how to use the wheel, such as "Click or drag on the wheel to pick a colour"
     */
    public record Texts(Component name, Component hue, Component saturation, Component usage) {
        /**
         * Checks the texts.
         *
         * @throws NullPointerException if a text is null
         */
        public Texts {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(hue, "hue");
            Objects.requireNonNull(saturation, "saturation");
            Objects.requireNonNull(usage, "usage");
        }
    }

    /** What the wheel calls with a new colour. */
    @FunctionalInterface
    public interface Listener {
        /**
         * Takes a new colour.
         *
         * @param hue the hue, 0 up to 1
         * @param saturation the saturation, 0 to 1
         */
        void onChange(double hue, double saturation);
    }

    /**
     * The sprites of a colour wheel.
     *
     * @param wheel the disc at full brightness, as large as the widget
     * @param shade the disc in black, drawn with the alpha of 1 minus the brightness
     * @param blip the 7 x 7 blip, drawn with its middle on the colour
     * @param blipDragged the blip while the player drags it
     */
    public record Look(
            Identifier wheel, Identifier shade, Identifier blip, Identifier blipDragged) {
        /**
         * Checks the sprites.
         *
         * @throws NullPointerException if a sprite is null
         */
        public Look {
            Objects.requireNonNull(wheel, "wheel");
            Objects.requireNonNull(shade, "shade");
            Objects.requireNonNull(blip, "blip");
            Objects.requireNonNull(blipDragged, "blipDragged");
        }
    }
}
