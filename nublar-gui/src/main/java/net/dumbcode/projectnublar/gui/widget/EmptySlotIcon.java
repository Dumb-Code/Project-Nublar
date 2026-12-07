package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * A faint item icon in an empty machine slot, and a label under the slot while it is the slot
 * needed next (the {@code faint} icons and the "Disc" label of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). The icon is a {@value #SIZE} px sprite.
 * Machine-neutral (D513): the screen passes the sprite, how it is {@link Shade shaded}, and the
 * {@link Label} with its text, colour and place.
 *
 * <p>Call {@link #place} when the screen places its parts and {@link #extract} once per frame while
 * the slot is empty, under the slot's item. A decoration: the slot's tooltip and the status chip
 * name what goes in it. Client thread only.
 */
public final class EmptySlotIcon {
    /** The size of the icon in GUI pixels: an item. */
    public static final int SIZE = 16;

    private static final int AS_DRAWN = 0xFFFFFFFF;

    private final Identifier sprite;
    private final Shade shade;
    private final Label label;
    private int x;
    private int y;

    /**
     * Makes the icon of a slot.
     *
     * @param sprite the icon sprite
     * @param shade what makes the icon faint
     * @param label the label that shows while the slot is needed next
     * @throws NullPointerException if an argument is null
     */
    public EmptySlotIcon(Identifier sprite, Shade shade, Label label) {
        this.sprite = Objects.requireNonNull(sprite, "sprite");
        this.shade = Objects.requireNonNull(shade, "shade");
        this.label = Objects.requireNonNull(label, "label");
    }

    /**
     * Places the icon where the slot draws its item.
     *
     * @param x the left edge of the slot's item in GUI pixels
     * @param y the top edge of the slot's item in GUI pixels
     */
    public void place(int x, int y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Draws the faint icon, and its label when the slot is needed next. Call it only while the slot
     * is empty.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param neededNext true when this slot is the input needed next
     */
    public void extract(GuiGraphicsExtractor graphics, Font font, boolean neededNext) {
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.sprite,
                this.x,
                this.y,
                SIZE,
                SIZE,
                this.shade == Shade.BAKED ? AS_DRAWN : MotionSettings.contrast().faintIcon());
        if (neededNext) {
            this.label.extract(graphics, font, this.x, this.y);
        }
    }

    /** What makes the icon of an empty slot faint. */
    public enum Shade {
        /**
         * The sprite has full alpha. The player's contrast level makes it faint ({@code
         * ContrastLevel#faintIcon}).
         */
        BY_CONTRAST,
        /** The sprite is faint already and is drawn as it is. */
        BAKED
    }

    /**
     * The short label of a slot, such as "Drive". A screen can also draw it with no icon, for a
     * slot whose icon is in the machine's texture.
     *
     * @param text the label
     * @param colour the ARGB colour of the text, which has the vanilla shadow
     * @param offsetX the label's left edge, or its middle when it is centred, from the left edge of
     *     the slot's item in GUI pixels
     * @param offsetY the label's top from the top edge of the slot's item in GUI pixels
     * @param centred true for a label that is centred on {@code offsetX}
     */
    public record Label(Component text, int colour, int offsetX, int offsetY, boolean centred) {
        /**
         * Checks the text.
         *
         * @throws NullPointerException if {@code text} is null
         */
        public Label {
            Objects.requireNonNull(text, "text");
        }

        /**
         * Draws the label of a slot.
         *
         * @param graphics the graphics of the frame
         * @param font the screen's font
         * @param itemX the left edge of the slot's item in GUI pixels
         * @param itemY the top edge of the slot's item in GUI pixels
         */
        public void extract(GuiGraphicsExtractor graphics, Font font, int itemX, int itemY) {
            int x = itemX + this.offsetX;
            int y = itemY + this.offsetY;
            if (this.centred) {
                graphics.centeredText(font, this.text, x, y, this.colour);
            } else {
                graphics.text(font, this.text, x, y, this.colour, true);
            }
        }
    }
}
