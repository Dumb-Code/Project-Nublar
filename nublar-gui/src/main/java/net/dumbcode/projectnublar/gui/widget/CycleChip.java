package net.dumbcode.projectnublar.gui.widget;

import java.util.List;
import java.util.Objects;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;

/**
 * A cut-corner chip that steps through a list of values on a click or on Enter, such as the gender
 * chip of the gene control ("Male", "Female", "Random"; {@code drawEA} of the approved mock-up
 * {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). Each value has its text, its text
 * colour and an optional icon at the right end, so a colour is never the only cue (D354). A chip
 * with one value is a plain button, such as "Reset Gene". A light in the chip's shape shows under
 * the mouse and on keyboard focus.
 *
 * <p>The page gives the chip a width that fits its widest value (D353) and draws it with {@link
 * #extract}, which takes the screen's font. A press steps to the next value and calls {@code
 * onChange} with its place in the list. It plays no sound: the page plays the click in {@code
 * onChange}. Machine-neutral (D513): the screen passes the sprites and the colours. Client thread
 * only.
 */
public final class CycleChip extends AbstractButton {
    /** The height of the chip in GUI pixels. */
    public static final int HEIGHT = 11;

    /** The width that an icon adds to a chip: the icon and its room. */
    public static final int ICON_ROOM = 9;

    private static final int TEXT_LEFT = 4;
    private static final int TEXT_TOP = 2;
    private static final int ICON_SIZE = 7;
    private static final int ICON_RIGHT = 10;

    private final Look look;
    private final List<Entry> entries;
    private final IntConsumer onChange;
    private int index;

    /**
     * Makes a chip on its first value, with no place. Place it with {@link #setRectangle}, {@value
     * #HEIGHT} px high.
     *
     * @param look the sprites and the colours
     * @param entries the values in the order a press steps through them, one or more
     * @param onChange called with the new value's place in the list after each press
     * @throws NullPointerException if an argument is null or {@code entries} holds null
     * @throws IllegalArgumentException if {@code entries} is empty
     */
    public CycleChip(Look look, List<Entry> entries, IntConsumer onChange) {
        super(0, 0, 0, HEIGHT, Component.empty());
        this.look = Objects.requireNonNull(look, "look");
        this.entries = List.copyOf(entries);
        if (this.entries.isEmpty()) {
            throw new IllegalArgumentException("a cycle chip needs one value or more");
        }
        this.onChange = Objects.requireNonNull(onChange, "onChange");
        setMessage(this.entries.get(0).label());
    }

    /** Returns the place of the shown value in the list. */
    public int index() {
        return this.index;
    }

    /**
     * Shows a value from the page, with no call: for example the genome's gender choice.
     *
     * @param index the place of the value in the list
     * @throws IndexOutOfBoundsException if {@code index} is not a place in the list
     */
    public void setIndex(int index) {
        this.index = Objects.checkIndex(index, this.entries.size());
        setMessage(this.entries.get(index).label());
    }

    /** Steps to the next value, after the last back to the first, and calls {@code onChange}. */
    @Override
    public void onPress(InputWithModifiers input) {
        setIndex((this.index + 1) % this.entries.size());
        this.onChange.accept(this.index);
    }

    /**
     * Steps on Enter or Space, as vanilla's button does, without vanilla's call for the sound
     * manager: the page plays the click in {@code onChange}.
     */
    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isActive() || !event.isSelection()) {
            return false;
        }
        onPress(event);
        return true;
    }

    /** Plays no sound: the page plays the click in {@code onChange}. */
    @Override
    public void playDownSound(SoundManager soundManager) {
        // The page plays the click.
    }

    /** Draws nothing: the page draws the chip with {@link #extract}, which has the font. */
    @Override
    protected void extractContents(
            GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // The page calls extract with the screen's font.
    }

    /**
     * Draws the chip, the light under the mouse or on keyboard focus, the value's text and its
     * icon.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param mouseX the mouse x in GUI pixels
     * @param mouseY the mouse y in GUI pixels
     */
    public void extract(GuiGraphicsExtractor graphics, Font font, int mouseX, int mouseY) {
        if (!this.visible) {
            return;
        }
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.look.frame(),
                getX(),
                getY(),
                getWidth(),
                getHeight());
        if (isMouseOver(mouseX, mouseY) || (isActive() && isFocused())) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    this.look.light(),
                    getX(),
                    getY(),
                    getWidth(),
                    getHeight(),
                    this.look.lightColour());
        }
        Entry entry = this.entries.get(this.index);
        graphics.text(
                font, entry.label(), getX() + TEXT_LEFT, getY() + TEXT_TOP, entry.colour(), true);
        Identifier icon = entry.icon();
        if (icon != null) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    icon,
                    getX() + getWidth() - ICON_RIGHT,
                    getY() + TEXT_TOP,
                    ICON_SIZE,
                    ICON_SIZE);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }

    /**
     * One value of a chip.
     *
     * @param label the text, such as "‹ Male ›"
     * @param colour the ARGB colour of the text
     * @param icon a 7 x 7 icon at the right end, such as the tick of a sure gender; null for none
     */
    public record Entry(Component label, int colour, @Nullable Identifier icon) {
        /**
         * Checks the text.
         *
         * @throws NullPointerException if {@code label} is null
         */
        public Entry {
            Objects.requireNonNull(label, "label");
        }
    }

    /**
     * The sprites and the colours of a chip.
     *
     * @param frame the nine-slice chip with its cut corners, fill and edge
     * @param light the white mask of the chip's shape for the light
     * @param lightColour the ARGB colour of the light, such as white at 9 %
     */
    public record Look(Identifier frame, Identifier light, int lightColour) {
        /**
         * Checks the sprites.
         *
         * @throws NullPointerException if a sprite is null
         */
        public Look {
            Objects.requireNonNull(frame, "frame");
            Objects.requireNonNull(light, "light");
        }
    }
}
