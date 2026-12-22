package net.dumbcode.projectnublar.client.printer;

/** Geometry of a printed shell. All positions and the cut use the same unit. */
public final class EggCutMath {
    /** A face outside the print or on the cut. */
    public static final int DROPPED = 0;

    /** A complete face below the cut. */
    public static final int KEPT = 1;

    /** A side that now ends at the cut. */
    public static final int CUT = 2;

    private EggCutMath() {
        throw new AssertionError("No EggCutMath instances");
    }

    /**
     * Clips an axis-aligned face to the part below {@code cutY}. Supply four corners in winding
     * order as XYZ triples and the matching UV pairs. Only {@link #CUT} changes the arrays.
     *
     * @return {@link #DROPPED}, {@link #KEPT} or {@link #CUT}
     * @throws IllegalArgumentException if the arrays do not describe four corners
     */
    public static int cut(float[] xyz, float[] uv, float cutY) {
        if (xyz.length != 12 || uv.length != 8) {
            throw new IllegalArgumentException(
                    "Invalid quad lengths " + xyz.length + " and " + uv.length);
        }

        boolean over = false;
        boolean under = false;
        for (int i = 1; i < xyz.length; i += 3) {
            over |= xyz[i] > cutY;
            under |= xyz[i] < cutY;
        }
        // The cap replaces a top here. A bottom here belongs to the next box.
        if (!over && !under) {
            return DROPPED;
        }
        if (!over) {
            return KEPT;
        }
        if (!under) {
            return DROPPED;
        }

        for (int corner = 0; corner < 4; corner++) {
            int y = 3 * corner + 1;
            if (xyz[y] <= cutY) {
                continue;
            }
            // Only one neighbour lies below the cut, even after the other top corner moves.
            int next = (corner + 1) % 4;
            int below = xyz[3 * next + 1] < cutY ? next : (corner + 3) % 4;
            float share = (xyz[y] - cutY) / (xyz[y] - xyz[3 * below + 1]);
            xyz[y] = cutY;
            int start = 2 * corner;
            int end = 2 * below;
            uv[start] += share * (uv[end] - uv[start]);
            uv[start + 1] += share * (uv[end + 1] - uv[start + 1]);
        }
        return CUT;
    }

    /** Includes only shell material immediately below the cut in the caller's rectangle. */
    static void includeInCap(
            Cap cap, float[] xyz, float cutY, int result, boolean shell, boolean up) {
        boolean replacesTop = result == DROPPED && up && xyz[1] == cutY;
        if (!shell || (result != CUT && !replacesTop)) {
            return;
        }
        for (int i = 0; i < xyz.length; i += 3) {
            if (xyz[i + 1] == cutY) {
                cap.minX = Math.min(cap.minX, xyz[i]);
                cap.minZ = Math.min(cap.minZ, xyz[i + 2]);
                cap.maxX = Math.max(cap.maxX, xyz[i]);
                cap.maxZ = Math.max(cap.maxZ, xyz[i + 2]);
            }
        }
    }

    /** Bounds of the top, reused for each cut of one egg. */
    static final class Cap {
        float minX;
        float minZ;
        float maxX;
        float maxZ;

        Cap() {
            clear();
        }

        void clear() {
            minX = Float.POSITIVE_INFINITY;
            minZ = Float.POSITIVE_INFINITY;
            maxX = Float.NEGATIVE_INFINITY;
            maxZ = Float.NEGATIVE_INFINITY;
        }

        boolean isEmpty() {
            return minX > maxX;
        }
    }
}
