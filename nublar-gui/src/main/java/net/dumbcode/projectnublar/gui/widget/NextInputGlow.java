package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import net.dumbcode.projectnublar.gui.motion.Easing;
import net.dumbcode.projectnublar.gui.motion.MotionSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import org.jetbrains.annotations.Nullable;

/**
 * The soft glow on the one input that a machine screen needs next (D305, lead decision L3). One
 * glow sprite for each shape (slot, button, panel); code pulses its opacity, one pulse in {@link
 * Easing#GLOW_PULSE_SECONDS}. No shader. One object shows at most one glow, so a screen that has
 * one shows one glow at a time.
 *
 * <p>The opacity is {@code 0.3 + 0.35 x pulse}, the {@code glowP} of the approved mock-up {@code
 * docs/mockups/2026-10-30-sequencer-m3e-mockup.html}, with the cosine {@link Easing#pulse} from 0
 * to 1. With reduced motion the pulse holds at {@value #REDUCED_MOTION_PULSE}, the mock-up's value.
 *
 * <p>Machine-neutral (D513): the screen passes a {@link Look} for each shape, with the sprite, its
 * halo room and the opacity that its alpha already holds, so every sprite glows at the same
 * strength. A decoration with no input and no narration: the empty-slot label and the status chip
 * say what is needed. Client thread only.
 */
public final class NextInputGlow {
    /** The pulse that the glow holds with reduced motion. */
    public static final double REDUCED_MOTION_PULSE = 0.5;

    private static final double BASE_OPACITY = 0.3;
    private static final double PULSE_OPACITY = 0.35;

    /** The opacity of the glow at the peak of its pulse: 65 %. */
    public static final double PEAK_OPACITY = BASE_OPACITY + PULSE_OPACITY;

    private @Nullable Look look;
    private int x;
    private int y;
    private int width;
    private int height;

    /**
     * Shows the glow around a target, in place of any glow that shows. Allocation-free, so a screen
     * may call it in each frame.
     *
     * @param look the glow of the target's shape
     * @param targetX the left edge of the target in GUI pixels
     * @param targetY the top edge of the target in GUI pixels
     * @param targetWidth the width of the target in GUI pixels
     * @param targetHeight the height of the target in GUI pixels
     * @throws NullPointerException if {@code look} is null
     */
    public void show(Look look, int targetX, int targetY, int targetWidth, int targetHeight) {
        this.look = Objects.requireNonNull(look, "look");
        this.x = targetX - look.clearance();
        this.y = targetY - look.clearance();
        this.width = targetWidth + 2 * look.clearance();
        this.height = targetHeight + 2 * look.clearance();
    }

    /** Hides the glow: no input is needed next. */
    public void hide() {
        this.look = null;
    }

    /** Returns true while the glow shows. */
    public boolean isShown() {
        return this.look != null;
    }

    /**
     * Returns the opacity of the glow at a time: 0.3 to {@link #PEAK_OPACITY} and back in {@link
     * Easing#GLOW_PULSE_SECONDS}, or the opacity of the held pulse with reduced motion.
     *
     * @param nowSeconds the frame time in seconds
     */
    public static double opacityAt(double nowSeconds) {
        double pulse =
                MotionSettings.reducedMotion()
                        ? REDUCED_MOTION_PULSE
                        : Easing.pulse(nowSeconds, Easing.GLOW_PULSE_SECONDS);
        return BASE_OPACITY + PULSE_OPACITY * pulse;
    }

    /**
     * Draws the glow at this frame's opacity, or nothing while it is hidden.
     *
     * @param graphics the graphics of the frame
     * @param nowSeconds the frame time in seconds
     */
    public void extract(GuiGraphicsExtractor graphics, double nowSeconds) {
        Look shown = this.look;
        if (shown == null) {
            return;
        }
        graphics.blitSprite(
                RenderPipelines.GUI_TEXTURED,
                shown.sprite(),
                this.x,
                this.y,
                this.width,
                this.height,
                ARGB.white((float) shown.alphaFor(opacityAt(nowSeconds))));
    }

    /**
     * The glow of one shape, such as a slot or a button.
     *
     * @param sprite the glow sprite; a nine-slice for a shape of any size
     * @param clearance the halo room of the sprite around its target, on each side, in GUI pixels
     * @param bakedOpacity the opacity that the sprite's alpha already holds: {@link #PEAK_OPACITY}
     *     for a sprite that is the peak frame of the pulse, 1 for a sprite at full alpha
     */
    public record Look(Identifier sprite, int clearance, double bakedOpacity) {
        /**
         * Checks the values.
         *
         * @throws NullPointerException if {@code sprite} is null
         * @throws IllegalArgumentException if {@code clearance} is below 0, or {@code bakedOpacity}
         *     is not {@link #PEAK_OPACITY} to 1: a fainter sprite cannot show the peak
         */
        public Look {
            Objects.requireNonNull(sprite, "sprite");
            if (clearance < 0) {
                throw new IllegalArgumentException("glow clearance below 0: " + clearance);
            }
            if (!(bakedOpacity >= PEAK_OPACITY && bakedOpacity <= 1)) {
                throw new IllegalArgumentException("glow opacity out of range: " + bakedOpacity);
            }
        }

        /**
         * Returns the alpha to draw the sprite with, so that the glow has an opacity.
         *
         * @param opacity the opacity of the glow, 0 to {@link #PEAK_OPACITY}
         * @return the alpha, 0 to 1
         */
        public double alphaFor(double opacity) {
            return opacity / this.bakedOpacity;
        }
    }
}
