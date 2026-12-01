package net.dumbcode.projectnublar.client.machine;

/**
 * The nine-slice cut of a frame sprite for drawing in the world (T14), where {@code blitSprite}
 * cannot run. It gives the nine quads of a frame of any size from a square source image: the four
 * corners at the source's border size, the four edges stretched along their length and the centre
 * stretched to fill. Stretched and tiled look the same for the frames that use it, whose edges and
 * centre are rows and columns of one colour each.
 */
public final class WorldNineSlice {
    /** The quads per frame: three rows of three. */
    private static final int SLICES = 3;

    private WorldNineSlice() {
        throw new AssertionError("No instances");
    }

    /**
     * Takes one quad of a frame: its corners in the frame's pixels, with x to the right and y
     * down from the frame's top left, and its texture corners, 0 to 1 across the source image.
     */
    @FunctionalInterface
    public interface QuadSink {
        /**
         * Takes one quad.
         *
         * @param x0 the left edge, in frame pixels
         * @param y0 the top edge, in frame pixels
         * @param x1 the right edge, in frame pixels
         * @param y1 the bottom edge, in frame pixels
         * @param u0 the texture's left edge, 0 to 1
         * @param v0 the texture's top edge, 0 to 1
         * @param u1 the texture's right edge, 0 to 1
         * @param v1 the texture's bottom edge, 0 to 1
         */
        void quad(float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1);
    }

    /**
     * Gives the nine quads of a frame to the sink, row by row from the top and left to right in
     * each row; the first quad is the top-left corner. Together they cover the frame's rectangle
     * once. Allocates nothing.
     *
     * @param width      the frame's width, in pixels; at least two borders
     * @param height     the frame's height, in pixels; at least two borders
     * @param border     the source's border on each side, in pixels, 0 or more
     * @param sourceSize the width and height of the square source image, in pixels; more than
     *                   two borders
     * @param sink       takes each quad
     * @throws IllegalArgumentException if the frame is smaller than its two borders on an axis,
     *                                  the border is below 0 or the source has no centre
     */
    public static void quads(float width, float height, int border, int sourceSize,
            QuadSink sink) {
        if (border < 0 || sourceSize <= 2 * border) {
            throw new IllegalArgumentException("border " + border + " does not fit a source of "
                    + sourceSize + " pixels");
        }
        // Written as "not at least two borders" so that NaN fails too.
        if (!(width >= 2 * border && height >= 2 * border)) {
            throw new IllegalArgumentException("frame " + width + " x " + height
                    + " is smaller than its borders of " + border);
        }
        for (int row = 0; row < SLICES; row++) {
            for (int column = 0; column < SLICES; column++) {
                sink.quad(edge(column, width, border), edge(row, height, border),
                        edge(column + 1, width, border), edge(row + 1, height, border),
                        textureEdge(column, border, sourceSize),
                        textureEdge(row, border, sourceSize),
                        textureEdge(column + 1, border, sourceSize),
                        textureEdge(row + 1, border, sourceSize));
            }
        }
    }

    /** Returns one of the four cut lines on an axis: 0, border, size - border, size. */
    private static float edge(int line, float size, int border) {
        return switch (line) {
            case 0 -> 0.0F;
            case 1 -> border;
            case 2 -> size - border;
            default -> size;
        };
    }

    /** Returns one of the four cut lines on an axis of the source, 0 to 1. */
    private static float textureEdge(int line, int border, int sourceSize) {
        return edge(line, sourceSize, border) / sourceSize;
    }
}
