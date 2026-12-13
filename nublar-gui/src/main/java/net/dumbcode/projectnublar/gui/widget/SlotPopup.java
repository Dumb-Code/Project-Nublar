package net.dumbcode.projectnublar.gui.widget;

import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.inventory.Slot;

/**
 * The pop-up of a machine slot: a click on a slot of a page opens a small dialog with a title, the
 * one machine slot and the player inventory, and the main screen dims behind it (the {@code
 * drawPop} container transform of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). The dim starts at once. The frame and
 * inventory appear when the outline reaches the pop-up after {@link
 * Easing#POPUP_OUTLINE_IN_SECONDS}. On close the pop-up goes at once and the outline goes back into
 * the slot in {@link Easing#POPUP_OUTLINE_OUT_SECONDS} while the dim fades. With reduced motion the
 * pop-up and the dim show and go at once, with no outline.
 *
 * <p>This object draws only: the screen switches the menu's slots on and off, closes the pop-up on
 * a click outside it and draws the slots' items after it. It draws a slot well under each active
 * slot inside the pop-up. Machine-neutral (D513): the screen passes a {@link Look} with the sprites
 * and the colours. The screen reads {@link #title} into its narration while {@link #isOpen}.
 *
 * <p>Call {@link #place} when the screen places its parts, {@link #open} and {@link #close} on the
 * clicks, and {@link #extract} once per frame over the page and under the slots. Client thread
 * only.
 */
public final class SlotPopup {
    /** The size of a slot well in GUI pixels: an 18 px slot frame around the 16 px item. */
    public static final int WELL_SIZE = 18;

    /** The time in which the dim comes in (the mock-up's 150 ms). */
    private static final double DIM_IN_SECONDS = 0.15;

    private static final int TITLE_X = 8;
    private static final int TITLE_Y = 7;

    private final Look look;
    private ScreenRectangle box = ScreenRectangle.empty();
    private int screenWidth;
    private int screenHeight;
    private ScreenRectangle from = ScreenRectangle.empty();
    private Component title = Component.empty();
    private Component boldTitle = Component.empty();
    private boolean open;
    private boolean closing;
    private double changedAtSeconds;

    /**
     * Makes a closed pop-up.
     *
     * @param look the sprites and the colours
     * @throws NullPointerException if {@code look} is null
     */
    public SlotPopup(Look look) {
        this.look = Objects.requireNonNull(look, "look");
    }

    /**
     * Places the pop-up. Call it when the screen places its parts, on open and on resize.
     *
     * @param box the pop-up's box in GUI pixels
     * @param screenWidth the width of the screen, which the dim covers
     * @param screenHeight the height of the screen
     * @throws NullPointerException if {@code box} is null
     */
    public void place(ScreenRectangle box, int screenWidth, int screenHeight) {
        this.box = Objects.requireNonNull(box, "box");
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;
    }

    /**
     * Opens the pop-up from this frame on.
     *
     * @param title the title, such as "Insert Hard Drive"; empty for none
     * @param from the box of the clicked slot, where the outline starts
     * @param nowSeconds the frame time in seconds
     * @throws NullPointerException if an argument is null
     */
    public void open(Component title, ScreenRectangle from, double nowSeconds) {
        this.title = Objects.requireNonNull(title, "title");
        this.boldTitle = title.copy().withStyle(ChatFormatting.BOLD);
        this.from = Objects.requireNonNull(from, "from");
        this.open = true;
        this.closing = false;
        this.changedAtSeconds = nowSeconds;
    }

    /**
     * Closes the pop-up from this frame on. Does nothing when it is closed.
     *
     * @param nowSeconds the frame time in seconds
     */
    public void close(double nowSeconds) {
        if (!this.open) {
            return;
        }
        this.open = false;
        this.closing = true;
        this.changedAtSeconds = nowSeconds;
    }

    /** Returns true while the pop-up is open. */
    public boolean isOpen() {
        return this.open;
    }

    /**
     * Returns whether the frame, title, wells and items should show at this frame time.
     *
     * @param nowSeconds the frame time in seconds
     */
    public boolean isContentShown(double nowSeconds) {
        return isContentShown(
                this.open, nowSeconds - this.changedAtSeconds, MotionSettings.reducedMotion());
    }

    /**
     * Returns false for a closed pop-up. An open pop-up shows its content when the outline arrives,
     * or immediately with reduced motion.
     *
     * @param open whether the pop-up is open
     * @param ageSeconds the time in seconds since the pop-up opened
     * @param reducedMotion whether to show the content without waiting for the outline
     */
    public static boolean isContentShown(boolean open, double ageSeconds, boolean reducedMotion) {
        return open && (reducedMotion || ageSeconds >= Easing.POPUP_OUTLINE_IN_SECONDS);
    }

    /** Returns the title of the pop-up that is open or was open last. */
    public Component title() {
        return this.title;
    }

    /**
     * Draws the dim, the pop-up, its title and its slot wells, and the outline while it moves.
     * Draws nothing while the pop-up is closed and its outline is gone.
     *
     * @param graphics the graphics of the frame
     * @param font the screen's font
     * @param slots the menu's slots; a well goes under each active one inside the pop-up
     * @param slotOrigin the screen's corner, which slot places are relative to
     * @param nowSeconds the frame time in seconds
     */
    public void extract(
            GuiGraphicsExtractor graphics,
            Font font,
            List<Slot> slots,
            ScreenRectangle slotOrigin,
            double nowSeconds) {
        double age = nowSeconds - this.changedAtSeconds;
        if (this.closing) {
            extractClosing(graphics, age);
            return;
        }
        if (!this.open) {
            return;
        }
        double dimIn =
                MotionSettings.reducedMotion()
                        ? 1
                        : Easing.EMPHASIZED_DECELERATE.apply(age / DIM_IN_SECONDS);
        extractDim(graphics, dimIn);
        if (!isContentShown(nowSeconds)) {
            double progress = age / Easing.POPUP_OUTLINE_IN_SECONDS;
            double grown = Easing.STANDARD.apply(progress);
            extractOutline(graphics, this.from, this.box, grown, 1 - progress * progress);
            return;
        }
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.look.frame(),
                this.box.left(),
                this.box.top(),
                this.box.width(),
                this.box.height());
        graphics.text(
                font,
                this.boldTitle,
                this.box.left() + TITLE_X,
                this.box.top() + TITLE_Y,
                this.look.titleColour(),
                true);
        extractWells(graphics, slots, slotOrigin);
    }

    /** The outline shrinks back into the slot while the dim fades; then the pop-up is gone. */
    private void extractClosing(GuiGraphicsExtractor graphics, double age) {
        double progress =
                MotionSettings.reducedMotion() ? 1 : age / Easing.POPUP_OUTLINE_OUT_SECONDS;
        if (progress >= 1) {
            this.closing = false;
            return;
        }
        extractDim(graphics, 1 - progress);
        extractOutline(
                graphics, this.box, this.from, Easing.STANDARD.apply(progress), 1 - progress);
    }

    private void extractDim(GuiGraphicsExtractor graphics, double strength) {
        graphics.fill(
                0,
                0,
                this.screenWidth,
                this.screenHeight,
                ARGB.multiplyAlpha(this.look.dimColour(), (float) strength));
    }

    private void extractWells(
            GuiGraphicsExtractor graphics, List<Slot> slots, ScreenRectangle slotOrigin) {
        int inset = (WELL_SIZE - EmptySlotIcon.SIZE) / 2;
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            int x = slotOrigin.left() + slot.x;
            int y = slotOrigin.top() + slot.y;
            if (slot.isActive() && this.box.containsPoint(x, y)) {
                graphics.blitSprite(
                        RenderPipelines.GUI_TEXTURED,
                        this.look.well(),
                        x - inset,
                        y - inset,
                        WELL_SIZE,
                        WELL_SIZE);
            }
        }
    }

    /** Draws the outline between two boxes, {@code part} of the way from the first. */
    private void extractOutline(
            GuiGraphicsExtractor graphics,
            ScreenRectangle start,
            ScreenRectangle end,
            double part,
            double alpha) {
        int left = lerp(start.left(), end.left(), part);
        int top = lerp(start.top(), end.top(), part);
        int width = lerp(start.width(), end.width(), part);
        int height = lerp(start.height(), end.height(), part);
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                this.look.outline(),
                left,
                top,
                width,
                height,
                ARGB.white((float) Math.clamp(alpha, 0.0, 1.0)));
    }

    private static int lerp(int start, int end, double part) {
        return (int) Math.round(start + (end - start) * part);
    }

    /**
     * The sprites and the colours of a machine's slot pop-up.
     *
     * @param frame the nine-slice dialog frame, such as {@code machine/slot_dialog}
     * @param outline the nine-slice outline that grows out of the slot, in its own colour
     * @param well the {@value #WELL_SIZE} px slot frame under each slot in the pop-up
     * @param titleColour the ARGB colour of the title, which has the vanilla shadow
     * @param dimColour the ARGB colour over the main screen while the pop-up is open
     */
    public record Look(
            Identifier frame, Identifier outline, Identifier well, int titleColour, int dimColour) {
        /**
         * Checks the sprites.
         *
         * @throws NullPointerException if a sprite is null
         */
        public Look {
            Objects.requireNonNull(frame, "frame");
            Objects.requireNonNull(outline, "outline");
            Objects.requireNonNull(well, "well");
        }
    }
}
