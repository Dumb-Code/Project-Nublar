package net.dumbcode.projectnublar.client.sequencer.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.api.dinosaur.LayerColour;
import net.dumbcode.projectnublar.gui.motion.ContrastLevel;
import net.dumbcode.projectnublar.gui.widget.BrightnessStrip;
import net.dumbcode.projectnublar.gui.widget.ColourSwatch;
import net.dumbcode.projectnublar.gui.widget.ColourWheel;
import net.dumbcode.projectnublar.gui.widget.ShareSlider;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The tools of the colour window ({@link ColourControl}, F1.5 Task 20): the colour wheel, its
 * brightness strip and the saturation, opacity and tint strength sliders of the selected layer. A
 * change of a tool hands the layer's new colour to the window, which makes it a try. The tools
 * follow the selected layer's colour, but not a colour that they made themselves, so a drag does
 * not jump; the sliders' fill and values always show the colour. Needs no screen, so the unit tests
 * drive the same widgets. Client thread only.
 */
final class ColourTools {
    /** The three percents under the wheel, in the order of the window. */
    static final List<ColourRules.Setting> SETTINGS = List.of(ColourRules.Setting.values());

    /** Each name and track must fit above the notes row. */
    static final int SLIDER_PITCH = 13;

    private static final int WHEEL_SIZE = 82;
    private static final int STRIP_WIDTH = 3;
    private static final int SLIDER_WIDTH = 68;

    /** Leave the full line of the name and its shadow above the handle. */
    private static final int SLIDER_DOWN = 9;

    /** The handle ends 1 px above the next name, else it looks like a stroke of its first letter. */
    private static final int SLIDER_HEIGHT = SLIDER_PITCH - SLIDER_DOWN - 1;

    /** The last three rows of the name give the 4 px track a 7 px grab area. */
    private static final int SLIDER_GRAB_ABOVE = 3;

    /**
     * The room of a slider's name, from the slider's left edge: it ends 1 px left of the handle at
     * 100 %, so a handle at the full share covers no letter. A longer name is cut.
     */
    static final int NAME_ROOM = ShareSlider.handleLeft(SLIDER_WIDTH, 100) - 1;

    private final Consumer<LayerColour> onChange;
    private final ColourWheel wheel;
    private final BrightnessStrip strip;
    private final List<ShareSlider> sliders;
    private final Component[] values;
    private LayerColour colour = LayerColour.UNSET;
    private @Nullable LayerColour toolColour;
    private ColourSwatch fill = ColourSwatch.WHITE;

    /**
     * Makes the tools with no place.
     *
     * @param contrast the player's contrast level
     * @param onChange takes the selected layer's new colour after a change of a tool
     */
    ColourTools(ContrastLevel contrast, Consumer<LayerColour> onChange) {
        this.onChange = Objects.requireNonNull(onChange, "onChange");
        ColourWheel.Texts texts =
                new ColourWheel.Texts(
                        Component.translatable(ColourControl.KEY + "wheel"),
                        Component.translatable(ColourControl.KEY + "hue"),
                        Component.translatable(ColourControl.KEY + "saturation"),
                        Component.translatable(ColourControl.KEY + "wheel_usage"));
        this.wheel =
                new ColourWheel(
                        SequencerWidgetLooks.COLOUR_WHEEL, texts, this::wheelChanged, () -> {});
        this.strip =
                new BrightnessStrip(
                        SequencerWidgetLooks.BRIGHTNESS_STRIP,
                        Component.translatable(ColourControl.KEY + "brightness"),
                        this::stripChanged,
                        () -> {});
        List<ShareSlider> made = new ArrayList<>(SETTINGS.size());
        this.values = new Component[SETTINGS.size()];
        for (int i = 0; i < SETTINGS.size(); i++) {
            ColourRules.Setting setting = SETTINGS.get(i);
            int index = i;
            ShareSlider slider =
                    new ShareSlider(
                            SequencerWidgetLooks.shareSlider(contrast),
                            setting.label(),
                            percent -> percentChanged(index, setting, percent),
                            ignored -> {});
            slider.setGrabMargin(SLIDER_GRAB_ABOVE, 1, 0);
            made.add(slider);
            this.values[i] = Component.empty();
        }
        this.sliders = List.copyOf(made);
    }

    /**
     * Returns true on the rows where the track and handle are drawn.
     *
     * @param y the height from the top of the first slider's name
     */
    static boolean isOnSliderRow(int y) {
        int row = Math.floorMod(y, SLIDER_PITCH);
        return y >= 0 && y < SETTINGS.size() * SLIDER_PITCH && row >= SLIDER_DOWN;
    }

    /**
     * Returns the slider whose name is at this height, or -1. The name includes the grab margin.
     *
     * @param y the height from the top of the first slider's name
     */
    static int nameAt(int y) {
        if (y < 0 || y >= SETTINGS.size() * SLIDER_PITCH || isOnSliderRow(y)) {
            return -1;
        }
        return y / SLIDER_PITCH;
    }

    /** Returns the colour wheel. */
    ColourWheel wheel() {
        return this.wheel;
    }

    /** Returns the brightness strip. */
    BrightnessStrip strip() {
        return this.strip;
    }

    /**
     * Returns a slider, in the order of {@link #SETTINGS}.
     *
     * @param index the slider's place
     */
    ShareSlider slider(int index) {
        return this.sliders.get(index);
    }

    /**
     * Returns the value text of a slider, "72%".
     *
     * @param index the slider's place
     */
    Component value(int index) {
        return this.values[index];
    }

    /** Returns the sliders' fill: the selected layer's colour. */
    ColourSwatch fill() {
        return this.fill;
    }

    /**
     * Places the tools.
     *
     * @param wheelX the wheel's left edge in GUI pixels
     * @param wheelY the top of the wheel and the strip
     * @param stripX the strip's left edge
     * @param sliderX the sliders' left edge
     * @param labelY the top of the first slider's name
     */
    void place(int wheelX, int wheelY, int stripX, int sliderX, int labelY) {
        this.wheel.setRectangle(WHEEL_SIZE, WHEEL_SIZE, wheelX, wheelY);
        this.strip.setRectangle(STRIP_WIDTH, WHEEL_SIZE, stripX, wheelY);
        for (int i = 0; i < this.sliders.size(); i++) {
            int sliderY = labelY + i * SLIDER_PITCH + SLIDER_DOWN;
            this.sliders.get(i).setRectangle(SLIDER_WIDTH, SLIDER_HEIGHT, sliderX, sliderY);
        }
    }

    /**
     * Shows or hides the tools.
     *
     * @param visible true while the window shows
     * @param active true while the tools take input: shown and not locked
     */
    void show(boolean visible, boolean active) {
        this.wheel.visible = visible;
        this.wheel.active = active;
        this.strip.visible = visible;
        this.strip.active = active;
        for (int i = 0; i < this.sliders.size(); i++) {
            ShareSlider slider = this.sliders.get(i);
            slider.visible = visible;
            slider.active = active;
        }
    }

    /** Lets the next {@link #follow} set the tools again, after another layer was selected. */
    void reselect() {
        this.toolColour = null;
    }

    /**
     * Shows the selected layer's colour: the wheel, the strip and the sliders move to it unless the
     * tools made it; the sliders' fill and values always show it. The first move of a tool on a
     * layer with no colour starts from what the animal shows.
     *
     * @param next the selected layer's colour, or unset
     * @param startRgb the colour that the layer shows while it has none ({@link
     *     ColourRules#startRgb}), {@code 0xRRGGBB}
     */
    void follow(LayerColour next, int startRgb) {
        LayerColour shown = next.isUnset() ? LayerColour.of(startRgb) : next;
        this.colour = shown;
        if (!shown.equals(this.toolColour)) {
            ColourRules.Hsv hsv = ColourRules.hsv(shown.rgb());
            this.wheel.setColour(hsv.hue(), hsv.saturation());
            this.wheel.setBrightness(hsv.value());
            this.strip.setBrightness(hsv.value());
            updateStripTint();
            for (int i = 0; i < this.sliders.size(); i++) {
                this.sliders.get(i).setValue(percentOf(shown, SETTINGS.get(i)));
            }
        }
        this.toolColour = shown;
        int rgb = ARGB.opaque(shown.rgb());
        if (this.fill.top() != rgb) {
            this.fill = new ColourSwatch(rgb, rgb, rgb);
            for (int i = 0; i < this.sliders.size(); i++) {
                this.sliders.get(i).setColours(this.fill);
            }
        }
        for (int i = 0; i < this.sliders.size(); i++) {
            this.values[i] = Component.literal(percentOf(shown, SETTINGS.get(i)) + "%");
        }
    }

    private static int percentOf(LayerColour colour, ColourRules.Setting setting) {
        return switch (setting) {
            case SATURATION -> colour.saturationPercent();
            case OPACITY -> colour.opacityPercent();
            case TINT_STRENGTH -> colour.tintStrengthPercent();
        };
    }

    private void updateStripTint() {
        this.strip.setTint(
                Mth.hsvToRgb((float) this.wheel.hue(), (float) this.wheel.saturation(), 1F));
    }

    private void wheelChanged(double hue, double saturation) {
        updateStripTint();
        change(ColourRules.pick(this.colour, hue, saturation, this.strip.brightness()));
    }

    private void stripChanged(double brightness) {
        this.wheel.setBrightness(brightness);
        change(
                ColourRules.pick(
                        this.colour, this.wheel.hue(), this.wheel.saturation(), brightness));
    }

    private void percentChanged(int index, ColourRules.Setting setting, int percent) {
        this.values[index] = Component.literal(percent + "%");
        change(ColourRules.withPercent(this.colour, setting, percent));
    }

    private void change(LayerColour next) {
        this.toolColour = next;
        this.onChange.accept(next);
    }
}
