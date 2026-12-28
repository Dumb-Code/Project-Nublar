package net.dumbcode.projectnublar.entity.dinosaur;

import net.minecraft.server.level.ServerLevel;

/**
 * Whether one animal stands in tight ground, measured again when it has walked on. It turns on the
 * spot there ({@link TurnGate}). A part of {@link HerdMoveControl}, which keeps the order of the
 * tick. The server thread only.
 */
final class TightGround {
    /**
     * Tight ground ({@link #tightGround}) is re-measured once the body has moved this far since the
     * measure (a standing animal keeps its measure): at most two {@code BodyFit.sideRoom} calls
     * (7-8 stand probes each in the open, 1-2 in a passage) per animal per refresh. 2 blocks: a
     * walker at 0.20 blocks per tick refreshes about every 10 ticks.
     */
    static final double TIGHT_REFRESH_DISTANCE = 2.0D;

    /**
     * Once tight, the ground stays tight until its side room is this much past the threshold: one
     * step of the measure. So an animal that walks along an uneven wall does not change its answer
     * at every measure.
     */
    static final double TIGHT_HYSTERESIS = BodyFit.SIDE_ROOM_STEP;

    /** The spare room beside two bodies in open ground, in blocks. */
    private static final double SPARE_ROOM = 1;

    /**
     * No body asks for more side room than this to stand in open ground. Side room is measured up
     * to {@link BodyFit#MAX_SIDE_ROOM}, and a body in tight ground needs one step more to leave it.
     * An adult Brachiosaurus would ask for 5.7 blocks, so with no such limit it would stand in
     * tight ground on an open field too, and turn on the spot at each bend.
     */
    static final double WIDEST_THRESHOLD = BodyFit.MAX_SIDE_ROOM - TIGHT_HYSTERESIS;

    private final Dinosaur dinosaur;

    /**
     * Whether the ground across the body was tight at the last measure ({@link
     * #refreshTightGround}).
     */
    private boolean tightGround;

    /** Whether tight ground was ever measured, and where. */
    private boolean tightMeasured;

    private double tightMeasuredX;
    private double tightMeasuredZ;

    TightGround(Dinosaur dinosaur) {
        this.dinosaur = dinosaur;
    }

    /**
     * Whether the ground across this body was tight at the last measure ({@link
     * #refreshTightGround}): neither side has {@link #tightThreshold} of room for its movement box.
     * Open before the first measure.
     */
    boolean tightGround() {
        return this.tightGround;
    }

    /** Whether an animal stands in tight ground ({@link #tightGround()}); no without a control. */
    static boolean tightGroundOf(Dinosaur animal) {
        return animal.getMoveControl() instanceof HerdMoveControl control && control.tightGround();
    }

    /**
     * Returns the side room below which the ground of a body is tight: its own width twice, and one
     * block. That is 2.6 blocks for a Gallimimus. Side room comes in steps of half a block ({@link
     * BodyFit#sideRoom}), so 3.0 is the least that counts as open for it. No body needs more than
     * {@link #WIDEST_THRESHOLD}.
     */
    static double tightThreshold(double width) {
        return Math.min(width + SPARE_ROOM + width, WIDEST_THRESHOLD);
    }

    /** The side room that a body needs in open ground: one step more while its ground was tight. */
    static double tightLimit(double threshold, boolean wasTight) {
        return wasTight ? threshold + TIGHT_HYSTERESIS : threshold;
    }

    /** Whether neither side of a body has the room of {@link #tightLimit}. */
    static boolean isTight(
            float roomOneSide, float roomOtherSide, double threshold, boolean wasTight) {
        return Math.max(roomOneSide, roomOtherSide) < tightLimit(threshold, wasTight);
    }

    /**
     * Measures whether the ground across the body is tight ({@link #isTight}): the movement box's
     * side room on both sides of the body yaw, the second side only when the first falls short.
     * Measured once, then again each time the body has moved {@link #TIGHT_REFRESH_DISTANCE}; the
     * yaw is the way the body walked or walks, so the sides lie across the passage it is in.
     */
    void refreshTightGround(ServerLevel level) {
        double x = this.dinosaur.getX();
        double z = this.dinosaur.getZ();
        if (this.tightMeasured) {
            double dx = x - this.tightMeasuredX;
            double dz = z - this.tightMeasuredZ;
            if (dx * dx + dz * dz < TIGHT_REFRESH_DISTANCE * TIGHT_REFRESH_DISTANCE) {
                return;
            }
        }
        this.tightMeasured = true;
        this.tightMeasuredX = x;
        this.tightMeasuredZ = z;
        BodyFit fit = BodyFit.of(this.dinosaur);
        double threshold = tightThreshold(this.dinosaur.getBbWidth());
        double limit = tightLimit(threshold, this.tightGround);
        double yaw = Math.toRadians(this.dinosaur.getYRot());
        double sideX = Math.cos(yaw);
        double sideZ = Math.sin(yaw);
        double y = this.dinosaur.getY();
        float roomOneSide = fit.sideRoom(level, this.dinosaur, x, y, z, sideX, sideZ, limit);
        float roomOtherSide =
                roomOneSide >= limit
                        ? 0F
                        : fit.sideRoom(level, this.dinosaur, x, y, z, -sideX, -sideZ, limit);
        this.tightGround = isTight(roomOneSide, roomOtherSide, threshold, this.tightGround);
    }
}
