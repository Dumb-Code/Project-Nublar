package net.dumbcode.projectnublar.client.renderer.mask;

import java.util.BitSet;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Which texels of a texture file are in a set, one bit per texel: the texels that a mask file
 * lights up at all, or the texels on the faces of some bones.
 *
 * <p>A mask pass blends by alpha, so a texel with an alpha of 1 draws already. A bone scan reads
 * this set, never a {@link SparseLayer}, which leaves faint texels out. Immutable.
 */
public final class Occupancy {
    /** The ends of a part are whole texels but for the rounding of its shares, in texels. */
    private static final double ROUNDING = 1.0E-3;

    private final int width;
    private final int height;
    private final BitSet texels;

    /** Keeps the set as it is: the caller gives it away. */
    Occupancy(int width, int height, BitSet texels) {
        this.width = width;
        this.height = height;
        this.texels = texels;
    }

    /**
     * Returns the texels of a file that are not fully clear.
     *
     * @param argb the texels of the file as ARGB, row by row; it is not kept
     * @param width the width of the file in texels
     * @param height the height of the file in texels
     * @return the texels with an alpha above 0
     * @throws IllegalArgumentException if the array does not hold width × height texels
     */
    public static Occupancy of(int[] argb, int width, int height) {
        checkSize(argb.length, width, height);
        BitSet texels = new BitSet(argb.length);
        for (int index = 0; index < argb.length; index++) {
            if (argb[index] >>> 24 != 0) {
                texels.set(index);
            }
        }
        return new Occupancy(width, height, texels);
    }

    /**
     * Returns the texels of a file that are fully clear.
     *
     * @param argb the texels of the file as ARGB, row by row; it is not kept
     * @param width the width of the file in texels
     * @param height the height of the file in texels
     * @return the texels with an alpha of 0
     * @throws IllegalArgumentException if the array does not hold width × height texels
     */
    public static Occupancy ofClear(int[] argb, int width, int height) {
        Occupancy painted = of(argb, width, height);
        painted.texels.flip(0, argb.length);
        return painted;
    }

    /**
     * Returns every texel that lies on a face of some bones, painted or not. A texel that these
     * bones share with another bone is in the set too.
     *
     * @param surface the faces of the model
     * @param bones the names of the bones; a name that the model does not have adds nothing
     * @return the texels, for a file of the size of the model's skin
     */
    public static Occupancy ofBones(ModelSurface surface, Set<String> bones) {
        int size = surface.textureSize();
        return onFaces(surface, size, size, bones::contains);
    }

    /**
     * The texels on the faces of the bones that pass the test, for a file of any size: a file of
     * another size than the skin is stretched over the model as the skin is.
     */
    static Occupancy onFaces(ModelSurface surface, int width, int height, Predicate<String> bones) {
        BitSet texels = new BitSet(width * height);
        for (ModelSurface.Face face : surface.faces()) {
            if (bones.test(face.bone())) {
                Box box = Box.of(face, surface.textureSize(), width, height);
                for (int y = box.top; y < box.bottom; y++) {
                    texels.set(y * width + box.left, y * width + box.right);
                }
            }
        }
        return new Occupancy(width, height, texels);
    }

    /**
     * Returns whether a texel is in the set.
     *
     * @param index the index of the texel in the file: y × width + x
     * @return whether it is in the set
     * @throws IndexOutOfBoundsException if the file has no such texel
     */
    public boolean contains(int index) {
        return texels.get(Objects.checkIndex(index, width * height));
    }

    /**
     * Returns how many texels the set holds.
     *
     * @return the count of texels
     */
    public int count() {
        return texels.cardinality();
    }

    /**
     * Returns the width of the file.
     *
     * @return the width in texels
     */
    public int width() {
        return width;
    }

    /**
     * Returns the height of the file.
     *
     * @return the height in texels
     */
    public int height() {
        return height;
    }

    /** Whether the UV box of a face holds a texel of the set; the skin has {@code textureSize}. */
    boolean anyOn(ModelSurface.Face face, int textureSize) {
        Box box = Box.of(face, textureSize, width, height);
        if (box.left == box.right) {
            return false;
        }
        for (int y = box.top; y < box.bottom; y++) {
            int next = texels.nextSetBit(y * width + box.left);
            if (next >= 0 && next < y * width + box.right) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns whether a part of the texture holds a texel of the set. A texel counts when the part
     * touches it. A part with no width or no height shows one texel or one row of them, as the game
     * draws it.
     *
     * @param left the left end as a share of the width, 0 to 1
     * @param top the top end as a share of the height
     * @param right the right end
     * @param bottom the bottom end
     * @return whether it holds one
     */
    public boolean anyIn(float left, float top, float right, float bottom) {
        int firstX = first(left, width);
        int endX = end(right, width, firstX);
        int firstY = first(top, height);
        int endY = end(bottom, height, firstY);
        for (int y = firstY; y < endY; y++) {
            int next = texels.nextSetBit(y * width + firstX);
            if (next >= 0 && next < y * width + endX) {
                return true;
            }
        }
        return false;
    }

    private static int first(float share, int size) {
        return Math.clamp((int) Math.floor(share * size + ROUNDING), 0, size - 1);
    }

    private static int end(float share, int size, int first) {
        return Math.clamp((int) Math.ceil(share * size - ROUNDING), first + 1, size);
    }

    /** Refuses an array that is not a whole file of this size. */
    static void checkSize(int length, int width, int height) {
        if (width <= 0 || height <= 0 || length != width * height) {
            throw new IllegalArgumentException(
                    "%d texels are not a file of %d x %d".formatted(length, width, height));
        }
    }

    /**
     * The texels that the UV box of a face touches in a file, the right and bottom ends left out. A
     * box that runs backwards (a mirrored face) holds the same texels.
     */
    private record Box(int left, int top, int right, int bottom) {
        private static Box of(ModelSurface.Face face, int textureSize, int width, int height) {
            return new Box(
                    low(face.u0(), face.u1(), textureSize, width),
                    low(face.v0(), face.v1(), textureSize, height),
                    high(face.u0(), face.u1(), textureSize, width),
                    high(face.v0(), face.v1(), textureSize, height));
        }

        private static int low(int from, int to, int textureSize, int fileSize) {
            return Math.clamp(
                    Math.floorDiv((long) Math.min(from, to) * fileSize, textureSize), 0, fileSize);
        }

        private static int high(int from, int to, int textureSize, int fileSize) {
            return Math.clamp(
                    Math.ceilDiv((long) Math.max(from, to) * fileSize, textureSize), 0, fileSize);
        }
    }
}
