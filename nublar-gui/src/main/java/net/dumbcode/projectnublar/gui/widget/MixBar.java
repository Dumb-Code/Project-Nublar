package net.dumbcode.projectnublar.gui.widget;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * A bar of shares, such as the DNA mix of the Edit tab: one part per share, in that animal's three
 * colours, with a gap of 1 px after each part (the {@code DNA mix} bar of {@code drawEB} in the
 * approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). The part widths add
 * up to the bar's width. A share of 0 has no part.
 *
 * <p>When the shares change, each width moves to its new value in about 0.15 s, on the spring of a
 * value change (900, 1; D312). A new part shows from the frame of the change: it is at least 1 px
 * wide while its share is above 0. The first frame shows the shares with no motion, and with
 * reduced motion every change shows at once.
 *
 * <p>A decoration with no input and no narration: the page reads the shares in its rows. Call
 * {@link #place} when the screen places its parts, {@link #set} when the shares change, {@link
 * #step} once per frame and then {@link #extract}. {@code step} and {@code extract} make no
 * allocation. Machine-neutral (D513): the screen passes the white part sprite. Client thread only.
 */
public final class MixBar {
    /** The height of the bar in GUI pixels. */
    public static final int HEIGHT = 5;

    private static final ExactSpring.Tuning VALUE_CHANGE = new ExactSpring.Tuning(900, 1);
    private static final int GAP = 1;

    private final Identifier partSprite;
    private final List<ExactSpring> widths = new ArrayList<>();
    private List<Part> parts = List.of();
    private int x;
    private int y;
    private int width;

    /** False until the first frame, which shows every width with no motion. */
    private boolean stepped;

    /**
     * Makes an empty bar of no width. Place it with {@link #place}.
     *
     * @param partSprite the white nine-slice of a part, {@value #HEIGHT} px high, which the bar
     *     tints in three slices
     * @throws NullPointerException if {@code partSprite} is null
     */
    public MixBar(Identifier partSprite) {
        this.partSprite = Objects.requireNonNull(partSprite, "partSprite");
    }

    /**
     * Places the bar. Call it when the screen places its parts, on open and on resize; the widths
     * then show at once.
     *
     * @param x the left edge in GUI pixels
     * @param y the top edge in GUI pixels
     * @param width the width of the whole bar in GUI pixels, 0 or more
     * @throws IllegalArgumentException if {@code width} is below 0
     */
    public void place(int x, int y, int width) {
        if (width < 0) {
            throw new IllegalArgumentException("mix bar width below 0: " + width);
        }
        this.x = x;
        this.y = y;
        this.width = width;
        this.stepped = false;
        retarget();
    }

    /**
     * Sets the shares. A part keeps its place in the list from one set to the next, so the page
     * passes every row in a fixed order, with a share of 0 for an empty row.
     *
     * @param parts the parts from left to right
     * @throws NullPointerException if {@code parts} is null or holds null
     */
    public void set(List<Part> parts) {
        this.parts = List.copyOf(parts);
        while (this.widths.size() < this.parts.size()) {
            this.widths.add(new ExactSpring(VALUE_CHANGE, 0));
        }
        retarget();
    }

    /** Points each part's spring at its width: the edges are the rounded running sums of shares. */
    private void retarget() {
        long total = 0;
        for (Part part : this.parts) {
            total += part.share();
        }
        long sum = 0;
        int edge = 0;
        for (int i = 0; i < this.widths.size(); i++) {
            int share = i < this.parts.size() ? this.parts.get(i).share() : 0;
            sum += share;
            int nextEdge = total == 0 ? 0 : (int) Math.round((double) this.width * sum / total);
            this.widths.get(i).set(nextEdge - edge);
            edge = nextEdge;
        }
    }

    /**
     * Moves the widths on by one frame.
     *
     * @param stepSeconds the frame time in seconds
     */
    public void step(double stepSeconds) {
        double seconds = this.stepped ? stepSeconds : Double.POSITIVE_INFINITY;
        this.stepped = true;
        for (int i = 0; i < this.widths.size(); i++) {
            this.widths.get(i).step(seconds);
        }
    }

    /** Returns the number of parts of the last {@link #set}, with the parts of share 0. */
    public int partCount() {
        return this.parts.size();
    }

    /**
     * Returns the width of a part at this frame in whole GUI pixels, with its gap: 0 for a share of
     * 0, at least 1 for a share above 0.
     *
     * @param index the part's place in the list of the last {@link #set}
     * @throws IndexOutOfBoundsException if {@code index} is not a part
     */
    public int partWidth(int index) {
        Objects.checkIndex(index, this.parts.size());
        return partWidth(index, leftOf(index));
    }

    private int partWidth(int index, double left) {
        if (this.parts.get(index).share() <= 0) {
            return 0;
        }
        double right = left + this.widths.get(index).value();
        return Math.max(1, (int) Math.round(right) - (int) Math.round(left));
    }

    private double leftOf(int index) {
        double left = 0;
        for (int i = 0; i < index; i++) {
            left += this.widths.get(i).value();
        }
        return left;
    }

    /**
     * Draws each part at this frame's width, less its gap, in its three colours. A part of 1 px has
     * no gap, so a new part shows from the frame of the change.
     *
     * @param graphics the graphics of the frame
     */
    public void extract(GuiGraphicsExtractor graphics) {
        double left = 0;
        for (int i = 0; i < this.parts.size(); i++) {
            int partX = this.x + (int) Math.round(left);
            Part part = this.parts.get(i);
            if (part.share() > 0) {
                int drawn = Math.max(1, partWidth(i, left) - GAP);
                part.colours()
                        .extractSlices(graphics, this.partSprite, partX, this.y, drawn, HEIGHT);
            }
            left += this.widths.get(i).value();
        }
    }

    /**
     * One share of the bar.
     *
     * @param colours the animal's three colours
     * @param share the share in whole percent, 0 or more; the bar divides by the sum of all shares
     */
    public record Part(ColourSwatch colours, int share) {
        /**
         * Checks the values.
         *
         * @throws NullPointerException if {@code colours} is null
         * @throws IllegalArgumentException if {@code share} is below 0
         */
        public Part {
            Objects.requireNonNull(colours, "colours");
            if (share < 0) {
                throw new IllegalArgumentException("mix bar share below 0: " + share);
            }
        }
    }
}
