package net.dumbcode.projectnublar.datagen;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

/** Splits a Common bone across its principal axis to make its Poor overlay. */
final class PoorLook {
    static final int FRAME = 16;
    private static final double BREAK_TILT_DEGREES = 20;
    private static final double GAP_WIDTH_PIXELS = 1;
    private static final int MOVE_PIXELS = 1;

    private PoorLook() {
        throw new AssertionError();
    }

    /** Returns a new row-major ARGB image, retaining the exact colours of both pieces. */
    static int[] breakInTwo(int[] common) {
        if (common.length != FRAME * FRAME) {
            throw new IllegalArgumentException("Expected a 16 x 16 overlay, got "
                    + common.length + " pixels");
        }
        List<Point> bone = new ArrayList<>();
        for (int i = 0; i < common.length; i++) {
            if ((common[i] >>> 24) != 0) {
                bone.add(new Point(i % FRAME, i / FRAME));
            }
        }
        int[] poor = new int[common.length];
        if (bone.isEmpty()) {
            return poor;
        }

        Cut cut = Cut.throughCentre(bone);
        List<Point> negative = new ArrayList<>();
        List<Point> positive = new ArrayList<>();
        for (Point pixel : bone) {
            double distance = cut.distance(pixel.x, pixel.y);
            if (Math.abs(distance) >= cut.halfWidth) {
                (distance < 0 ? negative : positive).add(pixel);
            }
        }

        boolean negativeSmaller = negative.size() < positive.size();
        List<Point> first = negativeSmaller ? negative : positive;
        List<Point> second = negativeSmaller ? positive : negative;
        int firstSign = negativeSmaller ? -1 : 1;
        Point firstMove = cut.move(first, firstSign);
        Point secondMove = new Point();
        if (firstMove.x == 0 && firstMove.y == 0) {
            secondMove = cut.move(second, -firstSign);
        }
        copyPiece(common, poor, first, firstMove);
        copyPiece(common, poor, second, secondMove);
        return poor;
    }

    private static void copyPiece(int[] common, int[] poor, List<Point> piece, Point move) {
        for (Point pixel : piece) {
            poor[(pixel.y + move.y) * FRAME + pixel.x + move.x] = common[pixel.y * FRAME + pixel.x];
        }
    }

    private record Cut(double cx, double cy, double nx, double ny, double halfWidth) {
        static Cut throughCentre(List<Point> bone) {
            // All pixel centres use the same half-pixel offset, which cancels in the distances.
            double cx = bone.stream().mapToInt(p -> p.x).average().orElseThrow();
            double cy = bone.stream().mapToInt(p -> p.y).average().orElseThrow();
            double xx = 0;
            double xy = 0;
            double yy = 0;
            for (Point pixel : bone) {
                double x = pixel.x - cx;
                double y = pixel.y - cy;
                xx += x * x;
                xy += x * y;
                yy += y * y;
            }
            // Principal eigenvector of the 2-D covariance, facing right (down if vertical).
            double axis = xy == 0 && yy > xx ? Math.PI / 2 : Math.atan2(2 * xy, xx - yy) / 2;
            double angle = axis + Math.toRadians(BREAK_TILT_DEGREES);
            double nx = -Math.cos(angle);
            double ny = -Math.sin(angle);
            // Project a pixel square onto the normal so every pixel touched by the line is cut.
            double halfWidth = GAP_WIDTH_PIXELS * (Math.abs(nx) + Math.abs(ny)) / 2;
            return new Cut(cx, cy, nx, ny, halfWidth);
        }

        double distance(int x, int y) {
            return (x - cx) * nx + (y - cy) * ny;
        }

        Point move(List<Point> piece, int sign) {
            int alongX = (int) Math.rint(ny) * MOVE_PIXELS;
            int alongY = (int) Math.rint(-nx) * MOVE_PIXELS;
            Point away = Math.abs(nx) >= Math.abs(ny)
                    ? new Point((int) Math.signum(nx) * sign * MOVE_PIXELS, 0)
                    : new Point(0, (int) Math.signum(ny) * sign * MOVE_PIXELS);
            for (Point step : List.of(new Point(alongX, alongY), new Point(-alongX, -alongY),
                    away)) {
                if (piece.stream().allMatch(p -> fits(p.x + step.x, p.y + step.y, sign))) {
                    return step;
                }
            }
            return new Point();
        }

        private boolean fits(int x, int y, int sign) {
            // Staying wholly on this side of the gap also rules out overlap with the other piece.
            return x >= 0 && x < FRAME && y >= 0 && y < FRAME && sign * distance(x, y) >= halfWidth;
        }
    }
}
