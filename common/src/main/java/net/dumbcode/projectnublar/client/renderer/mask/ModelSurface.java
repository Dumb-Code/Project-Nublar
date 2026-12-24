package net.dumbcode.projectnublar.client.renderer.mask;

import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The skin of one model in 3D: which cube faces it has, and where on the standing animal each small
 * square of its texture lies. A patch that is made here runs across the joins of the cubes.
 *
 * <p><b>Space.</b> The points are those of the rest pose, with every rest rotation of the bones and
 * cubes applied, as GeckoLib bakes the model: x is mirrored against the geo file, y points up and
 * the nose points toward -z. So the animal's own left is x &lt; 0, and its middle plane is x = 0.
 * The unit is that of the geo file, 16 to a block: a vertex of a baked GeckoLib model is multiplied
 * by 16.
 *
 * <p><b>Texture blocks.</b> The texture is cut into squares of {@code grid} × {@code grid} texels.
 * A block that lies on more than one face has the point of the first of them in the order of the
 * list, and every one of these faces draws the same block. Immutable.
 */
public final class ModelSurface {
    /** The points are kept as whole numbers, this many to a unit, so that a mask is exact maths. */
    static final int STEPS_PER_UNIT = 16;

    private static final int NO_FACE = -1;

    private final List<Face> faces;
    private final Map<String, String> parentOfBone;
    private final int textureSize;
    private final int grid;
    private final BitSet coveredTexels;
    private final int[] blocks;
    private final int[] faceOfBlock;
    private final int[][] points;

    private ModelSurface(
            List<Face> faces, Map<String, String> parentOfBone, int textureSize, int grid) {
        this.faces = List.copyOf(faces);
        this.parentOfBone = Collections.unmodifiableMap(new LinkedHashMap<>(parentOfBone));
        this.textureSize = textureSize;
        this.grid = grid;
        this.coveredTexels = new BitSet(textureSize * textureSize);

        int columns = textureSize / grid;
        int[] firstFace = new int[columns * columns];
        Arrays.fill(firstFace, NO_FACE);
        for (int number = 0; number < this.faces.size(); number++) {
            cover(this.faces.get(number), number, firstFace);
        }

        this.blocks = new int[(int) Arrays.stream(firstFace).filter(face -> face >= 0).count()];
        this.faceOfBlock = new int[blocks.length];
        this.points = new int[3][blocks.length];
        int found = 0;
        for (int block = 0; block < firstFace.length; block++) {
            if (firstFace[block] != NO_FACE) {
                blocks[found] = block;
                faceOfBlock[found] = firstFace[block];
                Face face = this.faces.get(firstFace[block]);
                for (int axis = 0; axis < 3; axis++) {
                    points[axis][found] = pointOn(face, block, axis);
                }
                found++;
            }
        }
    }

    /**
     * Lays the texture of a model on its cube faces.
     *
     * @param faces the cube faces in the order of the model file
     * @param parentOfBone the name of the parent of each bone that has one
     * @param textureSize the width and the height of the skin in texels
     * @param grid the side of a texture block in texels
     * @return the surface
     * @throws IllegalArgumentException if the texture is not a whole number of blocks wide
     */
    public static ModelSurface of(
            List<Face> faces, Map<String, String> parentOfBone, int textureSize, int grid) {
        if (textureSize <= 0 || grid <= 0 || textureSize % grid != 0) {
            throw new IllegalArgumentException(
                    "A skin of %d texels has no whole blocks of %d".formatted(textureSize, grid));
        }
        return new ModelSurface(faces, parentOfBone, textureSize, grid);
    }

    /**
     * Returns the cube faces.
     *
     * @return the faces in the order of the model file, unmodifiable
     */
    public List<Face> faces() {
        return faces;
    }

    /**
     * Returns the parent of each bone.
     *
     * @return the parent's name by the bone's name, unmodifiable; a bone at the top is no key
     */
    public Map<String, String> parentOfBone() {
        return parentOfBone;
    }

    /**
     * Returns the width and the height of the skin.
     *
     * @return the size in texels
     */
    public int textureSize() {
        return textureSize;
    }

    /**
     * Returns the side of a texture block.
     *
     * @return the side in texels
     */
    public int grid() {
        return grid;
    }

    /** Returns how many texture blocks lie on the model. */
    int size() {
        return blocks.length;
    }

    /** Returns how many blocks one row of the texture has. */
    int columns() {
        return textureSize / grid;
    }

    /**
     * Returns the place of block {@code i} in the texture: row × columns + column. It rises with i.
     */
    int block(int i) {
        return blocks[i];
    }

    /** Returns the number of block {@code i} on the model by its place, or a negative number. */
    int find(int block) {
        return Arrays.binarySearch(blocks, block);
    }

    /** Returns the bone of the first face that has block {@code i}. */
    String boneOf(int i) {
        return faces.get(faceOfBlock[i]).bone();
    }

    /**
     * Returns one coordinate (0 = x, 1 = y, 2 = z) of block {@code i} in {@link #STEPS_PER_UNIT}.
     */
    int point(int axis, int i) {
        return points[axis][i];
    }

    /** Returns whether a face of the model shows a texel. */
    boolean covers(int texel) {
        return coveredTexels.get(texel);
    }

    /**
     * Returns one coordinate of the middle of the part of a block that lies on a face, in steps.
     */
    int pointOn(Face face, int block, int axis) {
        int column = block % columns();
        int row = block / columns();
        double u = middle(column * grid, face.left(), face.right());
        double v = middle(row * grid, face.top(), face.bottom());
        return (int) Math.floor(face.at(axis, u, v) * STEPS_PER_UNIT + 0.5);
    }

    private double middle(int start, int low, int high) {
        return (Math.max(start, low) + Math.min(start + grid, high)) / 2.0;
    }

    private void cover(Face face, int number, int[] firstFace) {
        int left = Math.max(0, face.left());
        int right = Math.min(textureSize, face.right());
        int top = Math.max(0, face.top());
        int bottom = Math.min(textureSize, face.bottom());
        if (left >= right) {
            return;
        }
        for (int v = top; v < bottom; v++) {
            coveredTexels.set(v * textureSize + left, v * textureSize + right);
            int row = v / grid * columns();
            for (int column = left / grid; column <= (right - 1) / grid; column++) {
                if (firstFace[row + column] == NO_FACE) {
                    firstFace[row + column] = number;
                }
            }
        }
    }

    /**
     * One face of a cube: its four corners on the animal and its box in the texture. Two faces are
     * equal only when they share one corner array; nothing compares them.
     *
     * @param bone the name of the bone that carries the cube
     * @param corners x, y and z of the four corners, twelve numbers, in the order of the texture:
     *     (u0, v0), (u1, v0), (u1, v1), (u0, v1); in the space of {@link ModelSurface}
     * @param u0 the first column of the texture box in texels; it is above {@code u1} on a mirrored
     *     face
     * @param v0 the first row of the texture box; it is above {@code v1} on a face that is upside
     *     down
     * @param u1 the end of the texture box across; the texels run between the two ends
     * @param v1 the end of the texture box down
     */
    public record Face(String bone, float[] corners, int u0, int v0, int u1, int v1) {
        private static final int NUMBERS = 12;
        private static final int ALONG_U = 3;
        private static final int ALONG_V = 9;

        /**
         * Keeps a copy of the corners.
         *
         * @throws IllegalArgumentException if there are not twelve numbers
         */
        public Face {
            Objects.requireNonNull(bone);
            if (corners.length != NUMBERS) {
                throw new IllegalArgumentException(
                        "A face of %s has %d corner numbers, not 12"
                                .formatted(bone, corners.length));
            }
            corners = corners.clone();
        }

        /** Returns a copy of the corners. */
        @Override
        public float[] corners() {
            return corners.clone();
        }

        int left() {
            return Math.min(u0, u1);
        }

        int right() {
            return Math.max(u0, u1);
        }

        int top() {
            return Math.min(v0, v1);
        }

        int bottom() {
            return Math.max(v0, v1);
        }

        /** Returns one coordinate of a place of the texture box, in the unit of the corners. */
        double at(int axis, double u, double v) {
            double start = corners[axis];
            double across = (u - u0) / (u1 - u0);
            double down = (v - v0) / (v1 - v0);
            return start
                    + across * (corners[ALONG_U + axis] - start)
                    + down * (corners[ALONG_V + axis] - start);
        }
    }
}
