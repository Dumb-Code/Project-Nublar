package net.dumbcode.projectnublar.gui.widget;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.dumbcode.projectnublar.gui.motion.ExactSpring;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * A bar of shares, such as the DNA mix of the Edit tab: one part per share, in the gradient of that
 * animal's three colours, with a gap of 1 px after each part (the {@code DNA mix} bar of {@code
 * drawEB} in the approved mock-up {@code docs/mockups/2026-10-30-sequencer-m3e-mockup.html}). The
 * part widths add up to the bar's width. A share of 0 has no part.
 *
 * <p>When the shares change, each width moves to its new value in about 0.15 s, on the spring of a
 * value change (900, 1; D312). A new part shows from the frame of the change: it is at least 1 px
 * wide while its share is above 0. A part whose share falls to 0 goes at once, and the parts that
 * stay fill the bar, so the bar has no hole while they move. The first frame shows the shares with
 * no motion, and with reduced motion every change shows at once.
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

    /** The right edge of each part at this frame, from the bar's left edge; one per part. */
    private int[] edges = new int[0];

    private int x;
    private int y;
    private int width;

    /** False until the first frame, which shows every width with no motion. */
    private boolean stepped;

    /**
     * Makes an empty bar of no width. Place it with {@link #place}.
     *
     * @param partSprite the white nine-slice of a part, {@value #HEIGHT} px high, which the bar
     *     tints in the gradient of the animal's colours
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
        layOut();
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
        if (this.edges.length != this.parts.size()) {
            this.edges = new int[this.parts.size()];
        }
        retarget();
        layOut();
    }

    /** Points each part's spring at its share of the bar's width. */
    private void retarget() {
        long total = 0;
        for (Part part : this.parts) {
            total += part.share();
        }
        for (int i = 0; i < this.widths.size(); i++) {
            int share = i < this.parts.size() ? this.parts.get(i).share() : 0;
            this.widths.get(i).set(total == 0 ? 0 : (double) this.width * share / total);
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
        layOut();
    }

    /**
     * Sets the part edges of this frame. The parts with a share above 0 share the whole bar in the
     * ratio of their springs' widths (evenly while every one of them is still at 0), each edge
     * rounded to a whole pixel. Each such part keeps at least 1 px while the bar has room for it,
     * and the last one ends at the bar's right edge, so the widths add up to the bar.
     */
    private void layOut() {
        double total = 0;
        int shown = 0;
        for (int i = 0; i < this.parts.size(); i++) {
            if (this.parts.get(i).share() > 0) {
                total += weight(i);
                shown++;
            }
        }
        boolean even = total <= 0;
        double whole = even ? shown : total;
        double sum = 0;
        int edge = 0;
        for (int i = 0; i < this.parts.size(); i++) {
            if (this.parts.get(i).share() > 0) {
                sum += even ? 1 : weight(i);
                shown--;
                int wanted = (int) Math.round(this.width * sum / whole);
                int roomForTheRest = this.width - shown;
                edge = Math.max(edge, Math.min(roomForTheRest, Math.max(edge + 1, wanted)));
            }
            this.edges[i] = edge;
        }
    }

    /** The share of the bar of a part at this frame: its spring's width, never below 0. */
    private double weight(int index) {
        return Math.max(0, this.widths.get(index).value());
    }

    /** Returns the number of parts of the last {@link #set}, with the parts of share 0. */
    public int partCount() {
        return this.parts.size();
    }

    /**
     * Returns the width of a part at this frame in whole GUI pixels, with its gap: 0 for a share of
     * 0, at least 1 for a share above 0 while the bar has room. The widths add up to the bar.
     *
     * @param index the part's place in the list of the last {@link #set}
     * @throws IndexOutOfBoundsException if {@code index} is not a part
     */
    public int partWidth(int index) {
        Objects.checkIndex(index, this.parts.size());
        return this.edges[index] - leftOf(index);
    }

    private int leftOf(int index) {
        return index == 0 ? 0 : this.edges[index - 1];
    }

    /**
     * Draws each part at this frame's width, less its gap, in its three colours. A part of 1 px has
     * no gap, so a new part shows from the frame of the change.
     *
     * @param graphics the graphics of the frame
     */
    public void extract(GuiGraphicsExtractor graphics) {
        for (int i = 0; i < this.parts.size(); i++) {
            int partWidth = partWidth(i);
            if (partWidth > 0) {
                int drawn = Math.max(1, partWidth - GAP);
                this.parts
                        .get(i)
                        .colours()
                        .extractGradient(
                                graphics,
                                this.partSprite,
                                this.x + leftOf(i),
                                this.y,
                                drawn,
                                HEIGHT);
            }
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
