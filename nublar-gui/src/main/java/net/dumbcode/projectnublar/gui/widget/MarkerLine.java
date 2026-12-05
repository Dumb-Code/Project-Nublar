package net.dumbcode.projectnublar.gui.widget;

import java.util.Objects;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * A short line under the chosen item of a row, such as the tab line and the view line. When the
 * choice changes, its x and its width slide to the new item on the marker spring ({@link
 * ExactSpring#MARKER}, D312); with reduced motion they move at once.
 *
 * <p>The line is a sprite, stretched to its width and drawn whole with {@code blitSprite}. It is a
 * decoration with no input and no narration: the control that it marks narrates the choice. Call
 * {@link #place} when the screen places its parts, {@link #moveTo} on a new choice, {@link #step}
 * once per frame and then {@link #extract}. Client thread only.
 */
public final class MarkerLine {
    private final Identifier sprite;
    private final int height;
    private final ExactSpring left = new ExactSpring(ExactSpring.MARKER, 0);
    private final ExactSpring width = new ExactSpring(ExactSpring.MARKER, 0);
    private int top;

    /**
     * Makes a line of no width at (0, 0). Place it with {@link #place}.
     *
     * @param sprite the sprite of the line
     * @param height the height of the line in GUI pixels, 1 or more
     * @throws NullPointerException if {@code sprite} is null
     * @throws IllegalArgumentException if {@code height} is below 1
     */
    public MarkerLine(Identifier sprite, int height) {
        this.sprite = Objects.requireNonNull(sprite, "sprite");
        if (height < 1) {
            throw new IllegalArgumentException("marker line height must be 1 or more: " + height);
        }
        this.height = height;
    }

    /**
     * Puts the line at once on an item, with no motion. Use it when the screen places its parts, on
     * open and on resize.
     *
     * @param x the left edge of the line in GUI pixels
     * @param y the top edge of the line in GUI pixels
     * @param width the width of the line in GUI pixels, 0 or more
     * @throws IllegalArgumentException if {@code width} is below 0
     */
    public void place(int x, int y, int width) {
        checkWidth(width);
        this.left.snap(x);
        this.width.snap(width);
        this.top = y;
    }

    /**
     * Starts the slide to a newly chosen item. The line keeps its top edge.
     *
     * @param x the new left edge in GUI pixels
     * @param width the new width in GUI pixels, 0 or more
     * @throws IllegalArgumentException if {@code width} is below 0
     */
    public void moveTo(int x, int width) {
        checkWidth(width);
        this.left.set(x);
        this.width.set(width);
    }

    private static void checkWidth(int width) {
        if (width < 0) {
            throw new IllegalArgumentException("marker line width must be 0 or more: " + width);
        }
    }

    /**
     * Moves the slide on by one frame.
     *
     * @param dtSeconds the frame time in seconds
     */
    public void step(double dtSeconds) {
        this.left.step(dtSeconds);
        this.width.step(dtSeconds);
    }

    /** Returns the left edge of the line at this frame, in whole GUI pixels. */
    public int x() {
        return (int) Math.round(this.left.value());
    }

    /** Returns the width of the line at this frame, in whole GUI pixels; never below 0. */
    public int width() {
        return Math.max(0, (int) Math.round(this.width.value()));
    }

    /**
     * Draws the line where it is at this frame. A line of no width draws nothing.
     *
     * @param graphics the graphics of the frame
     */
    public void extract(GuiGraphicsExtractor graphics) {
        int drawnWidth = width();
        if (drawnWidth > 0) {
            graphics.blitSprite(
                    RenderPipelines.GUI_TEXTURED,
                    this.sprite,
                    x(),
                    this.top,
                    drawnWidth,
                    this.height);
        }
    }
}
