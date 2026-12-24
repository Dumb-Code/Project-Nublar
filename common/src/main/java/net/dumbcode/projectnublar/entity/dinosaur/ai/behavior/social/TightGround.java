package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.server.level.ServerLevel;

/**
 * Whether one animal stands in tight ground, measured again when it has walked on. A herd member
 * then stands closer to its mates, and every animal turns on the spot there ({@link TurnGate}). A
 * part of {@link HerdMoveControl}, which keeps the order of the tick. The server thread only.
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

    /**
     * No body asks for more side room than this to stand in open ground. Side room is measured up
     * to {@link BodyFit#MAX_SIDE_ROOM}, and a body in tight ground needs one step more to leave it.
     * An adult Brachiosaurus would ask for 5.9 blocks, so with no such limit it would stand in
     * tight ground on an open field too, and turn on the spot at each bend.
     */
    static final double WIDEST_THRESHOLD = BodyFit.MAX_SIDE_ROOM - HerdSpacing.TIGHT_HYSTERESIS;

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
     * #refreshTightGround}): neither side has {@link HerdSpacing#tightThreshold} of room for its
     * movement box. The hard minimum to every herd mate is then the tight one ({@link
     * HerdSpacing#hardMinimum}). Open before the first measure (a member that just joined).
     */
    boolean tightGround() {
        return this.tightGround;
    }

    /**
     * Measures whether the ground across the body is tight ({@link HerdSpacing#tightGround}): the
     * movement box's side room on both sides of the body yaw against {@link HerdSpacing#tightLimit}
     * (the threshold, one step more while it was tight: hysteresis), the second side only when the
     * first falls short. Measured once, then again each time the body has moved {@link
     * #TIGHT_REFRESH_DISTANCE}; the yaw is the way the body walked or walks, so the sides lie
     * across the passage it is in. Read through {@link #tightGround} by the herd's snapshot.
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
        double threshold =
                Math.min(
                        HerdSpacing.tightThreshold(
                                this.dinosaur.spacingWidth(),
                                HerdSpacing.spacingBoxWidth(this.dinosaur)),
                        WIDEST_THRESHOLD);
        double limit = HerdSpacing.tightLimit(threshold, this.tightGround);
        double yaw = Math.toRadians(this.dinosaur.getYRot());
        double sideX = Math.cos(yaw);
        double sideZ = Math.sin(yaw);
        double y = this.dinosaur.getY();
        float roomOneSide = fit.sideRoom(level, this.dinosaur, x, y, z, sideX, sideZ, limit);
        float roomOtherSide =
                roomOneSide >= limit
                        ? 0F
                        : fit.sideRoom(level, this.dinosaur, x, y, z, -sideX, -sideZ, limit);
        this.tightGround =
                HerdSpacing.tightGround(roomOneSide, roomOtherSide, threshold, this.tightGround);
    }
}
