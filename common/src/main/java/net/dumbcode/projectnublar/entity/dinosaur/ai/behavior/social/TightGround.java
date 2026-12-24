package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.server.level.ServerLevel;

/**
 * Whether one herd member stands in tight ground, measured again when it has walked on. A part of
 * {@link HerdMoveControl}, which keeps the order of the tick. The server thread only.
 */
final class TightGround {
    /**
     * Tight ground ({@link #tightGround}) is re-measured once the body has moved this far since the
     * measure (a standing member keeps its measure): at most two {@code BodyFit.sideRoom} calls
     * (7-8 stand probes each in the open, 1-2 in a passage) per member per refresh, never per
     * steering probe. 2 blocks: a walker at the catch-up speed (0.20 blocks per tick) refreshes
     * about every 10 ticks, at the graze speed every 40.
     */
    static final double TIGHT_REFRESH_DISTANCE = 2.0D;

    private final Dinosaur dinosaur;
    private final HerdMoveControl control;

    /**
     * Whether the ground across the body was tight at the last measure ({@link
     * #refreshTightGround}).
     */
    private boolean tightGround;

    /** Whether tight ground was ever measured, and where. */
    private boolean tightMeasured;

    private double tightMeasuredX;
    private double tightMeasuredZ;

    TightGround(Dinosaur dinosaur, HerdMoveControl control) {
        this.dinosaur = dinosaur;
        this.control = control;
    }

    /**
     * Whether the ground across this body was tight at the last measure ({@link
     * #refreshTightGround}): neither side has {@link HerdSpacing#tightThreshold} of room for its
     * clearance box. The hard minimum to every herd mate is then the tight one ({@link
     * HerdSpacing#hardMinimum}). Open before the first measure (a member that just joined).
     */
    boolean tightGround() {
        return this.tightGround;
    }

    /**
     * Measures whether the ground across the body is tight ({@link HerdSpacing#tightGround}): the
     * clearance box's side room on both sides of the body yaw against {@link
     * HerdSpacing#tightLimit} (the threshold, one step more while it was tight: hysteresis), the
     * second side only when the first falls short. Measured once, then again each time the body has
     * moved {@link #TIGHT_REFRESH_DISTANCE}; the yaw is the way the body walked or walks, so the
     * sides lie across the passage it is in. Read through {@link #tightGround} by the herd's
     * snapshot.
     */
    void refreshTightGround(ServerLevel level, DinoGroup group) {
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
        ClearanceBox box = this.control.box();
        BodyFit fit = group.fit();
        double threshold =
                HerdSpacing.tightThreshold(
                        this.dinosaur.spacingWidth(), HerdSpacing.spacingBoxWidth(this.dinosaur));
        double limit = HerdSpacing.tightLimit(threshold, this.tightGround);
        double yaw = Math.toRadians(this.dinosaur.getYRot());
        double sideX = Math.cos(yaw);
        double sideZ = Math.sin(yaw);
        float roomOneSide =
                fit.sideRoom(
                        level, this.dinosaur, box, x, this.dinosaur.getY(), z, sideX, sideZ, limit);
        float roomOtherSide =
                roomOneSide >= limit
                        ? 0F
                        : fit.sideRoom(
                                level,
                                this.dinosaur,
                                box,
                                x,
                                this.dinosaur.getY(),
                                z,
                                -sideX,
                                -sideZ,
                                limit);
        this.tightGround =
                HerdSpacing.tightGround(roomOneSide, roomOtherSide, threshold, this.tightGround);
    }
}
