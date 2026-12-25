package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ReverseLimits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.ReverseMove.Trigger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * How one animal, in a herd or alone, takes the turn to the point that it walks to.
 *
 * <ul>
 *   <li><b>Open ground:</b> it walks a curve ({@link TurnCircle}), at its walk when the point is
 *       beside or behind it ({@link #curveSpeed}). A nearer point it takes slower, on a tighter
 *       curve ({@link BendBrake#speedForTurn}), so it never walks round and round a point.
 *   <li><b>Tight ground, before an edge or a hazard, or a point right beside it:</b> it stops,
 *       turns slowly with small steps and walks on. So in a pen it does not swing into the fence.
 *   <li><b>No room for the turn</b> ({@link TurnRoom}): with the point behind it, it backs out of
 *       the lane ({@link ReverseMove}). Else, or with something right behind it, it walks slowly
 *       through the turn.
 *   <li><b>At the point</b> it keeps its heading, so it does not circle a point beside its feet.
 * </ul>
 *
 * <p>A swimmer only slows down: the stand test finds no ground in water, so it always reads tight.
 * An animal that wades does not read tight either, but it keeps the rule for an edge.
 *
 * <p>A part of {@link HerdMoveControl}, which keeps the order of the tick. The server thread only.
 */
final class TurnGate {
    /**
     * What the animal does in this tick. {@link #STEP_TURN} and {@link #REVERSE} are on purpose: an
     * animal that stands or backs with one of them is not stuck.
     */
    enum Verdict {
        /** It walks on: its way is ahead. */
        WALK,
        /** It walks through the turn, on a curve. */
        WALK_SLOWER,
        /** It stands and turns slowly, with small steps. */
        STEP_TURN,
        /**
         * It walks backward, because it has no room to turn round. Or it stands, because a mate
         * right behind it backs out too and will leave its way back free.
         */
        REVERSE
    }

    /**
     * An animal so near its point does not turn to it any more: the square of the horizontal
     * distance, in blocks.
     */
    private static final double AT_POINT_SQR = 0.12;

    /** With more than this left of the turn, an animal with no room backs out. In degrees. */
    private static final double REVERSE_DEGREES = 120;

    /**
     * A half turn on the spot takes the longest animal, an adult Brachiosaurus with average genes,
     * 79 ticks. What waits for a turn waits so long at most: an animal that turns for longer has
     * found no end to its turn.
     */
    static final int HALF_TURN_TICKS = 85;

    /**
     * The share of the ground speed that a swimmer, or an animal with no room, keeps with its point
     * straight behind it.
     */
    private static final double LEAST_SPEED_SHARE = 0.1;

    /** The answer of {@link TurnRoom} holds so long: a block can change. In ticks. */
    private static final int ROOM_TICKS = 20;

    /** The answer of {@link TurnRoom} holds until the animal is so far away, squared, in blocks. */
    private static final double ROOM_MOVE_SQR = 0.25 * 0.25;

    /**
     * A reverse that ends before this share of its longest way and of its longest time was stopped
     * by something behind the animal (start value).
     */
    private static final double CUT_SHORT_SHARE = 0.75;

    /**
     * An animal that backed for a turn with no room goes on without the wait between two reverses
     * for so long, in ticks (start value). A walk ends after 150 to 249 ticks and the next one
     * begins up to 40 later, so the way out of most lanes takes more than one walk.
     */
    private static final int BACKING_OUT_TICKS = 100;

    /**
     * An animal waits so long for a mate behind it that backs out too, in ticks (start value). A
     * walk backward takes up to 60 ticks, and the mate can need three of them.
     */
    private static final int MATE_WAIT_TICKS = 200;

    /** A mate that backs out pauses for less than so many ticks: the time between two walks. */
    private static final int MATE_PAUSE_TICKS = 40;

    /**
     * An animal this far from the end of its last reverse, squared, is away from there: its ground
     * is measured anew ({@link TightGround}).
     */
    private static final double AWAY_SQR =
            TightGround.TIGHT_REFRESH_DISTANCE * TightGround.TIGHT_REFRESH_DISTANCE;

    private final Dinosaur dinosaur;
    private final HerdMoveControl control;
    private Verdict verdict = Verdict.WALK;
    private double speedShare = 1;

    /** For how many ticks in a row the animal has had a part of its turn left. */
    private int turnTicks;

    /** The turn began in tight ground, so it stays a turn on the spot to its end. */
    private boolean isHardTurn;

    /**
     * The animal backed for a turn, and found no room for it since. The end of a walk or a short
     * stroll ahead does not change that ({@link #lookBack}): the next walk goes on with it (D1115).
     */
    private boolean isBackingOut;

    /** The start of the last reverse of the gate, until the gate has looked at its end. */
    private long reverseTick = DinoGroup.UNSET;

    private double reverseX;
    private double reverseZ;

    /**
     * The gate started the last reverse, for a turn. Only such a one can hold the next reverse of
     * the gate back. One with another cause does not: the step back from food or water (D1115).
     */
    private boolean isLastReverseOwn;

    /** The end of the last reverse of the gate. */
    private long backedTick;

    private double backedX;
    private double backedZ;

    /**
     * Something behind the animal stopped or refused a reverse of this turn at this place. Here a
     * reverse gives no room, and trying it again and again would make the animal shuffle.
     */
    private boolean isBackBlocked;

    private long blockedTick;
    private double blockedX;
    private double blockedZ;

    /** When the wait for a mate behind that backs out too began, and when that mate last did so. */
    private long mateWaitTick = DinoGroup.UNSET;

    private long mateTick = DinoGroup.UNSET;

    /** The last answer of {@link TurnRoom}; null before the first. */
    private @Nullable RoomAnswer roomAnswer;

    TurnGate(Dinosaur dinosaur, HerdMoveControl control) {
        this.dinosaur = dinosaur;
        this.control = control;
    }

    /** What the animal did in the last tick in which it had a point to walk to. */
    Verdict verdict() {
        return this.verdict;
    }

    /** Returns the share of the wanted ground speed that the turn of this tick leaves, 0 to 1. */
    double speedShare() {
        return this.speedShare;
    }

    /**
     * The animal has no point to walk to in this tick: its walk ended, or it rests or eats. It
     * takes no turn and starts no reverse. The next walk goes on with a turn that has no room
     * ({@link #lookBack}).
     */
    void pause(long now) {
        this.lookBack(now);
        this.rest();
    }

    /**
     * Whether the animal is in a turn that still has its time ({@link #HALF_TURN_TICKS}). It gets
     * no nearer to its point then, and it is not stuck.
     */
    boolean isTurning() {
        return this.turnTicks > 0 && this.turnTicks <= HALF_TURN_TICKS;
    }

    private void rest() {
        this.verdict = Verdict.WALK;
        this.speedShare = 1;
        this.turnTicks = 0;
        this.isHardTurn = false;
    }

    /** Whether the animal is so near its point that it keeps its heading. */
    static boolean isAtPoint(double dx, double dz) {
        return dx * dx + dz * dz <= AT_POINT_SQR;
    }

    /** Returns the yaw of a way, in degrees. */
    static float yawTo(double dx, double dz) {
        return (float) Math.toDegrees(Mth.atan2(dz, dx)) - 90F;
    }

    /**
     * Whether the body faces a yaw better than the yaw of the animal does: the look of a standing
     * animal turned it. A runner starts from its body then, and does not first swing it back.
     */
    private boolean isBodyNearer(float wantedYaw) {
        return degreesLeft(this.dinosaur.yBodyRot, wantedYaw)
                < degreesLeft(this.dinosaur.getYRot(), wantedYaw);
    }

    /**
     * Decides how the animal takes the turn to its point in this tick. With {@link Verdict#REVERSE}
     * the reverse has started, and it has the tick.
     *
     * @param dx the way to the point along x, in blocks
     * @param dz the way to the point along z, in blocks
     * @param goal the way to the place for which the animal turns: the point, or for a steered
     *     animal, whose point only gives a direction, its place in the herd
     * @param reach how near the animal has to come to that place, in blocks
     * @param wantedSpeed the ground speed that the walk asks for, in blocks per tick
     * @param isDangerAhead whether the animal would go on over an edge or into a hazard while it
     *     turns
     * @param isCurveClosed whether a wall stands on the curve that it would walk
     */
    Verdict pass(
            ServerLevel level,
            double dx,
            double dz,
            Vec3 goal,
            double reach,
            double wantedSpeed,
            boolean isDangerAhead,
            boolean isCurveClosed) {
        this.lookBack(level.getGameTime());
        if (isAtPoint(dx, dz)) {
            this.rest();
            return this.verdict;
        }
        boolean isTight = !this.isInWater() && (this.isHardTurn || this.control.tightGround());
        boolean isRoomAsked = isTight || isDangerAhead;
        TurnCircle circle = this.dinosaur.turnCircle();
        float wantedYaw = yawTo(dx, dz);
        if (!this.control.swims()
                && (isRoomAsked || !circle.isRunning() || this.isBodyNearer(wantedYaw))) {
            this.dinosaur.turnFromBody();
        }
        double left = degreesLeft(this.dinosaur.getYRot(), wantedYaw);
        if (left <= HerdMoveControl.TURN_DEGREES) {
            this.isBackBlocked = false;
            this.rest();
            return this.verdict;
        }

        boolean isFree = isRoomAsked && this.askRoom(level, wantedYaw);
        this.isBackingOut &= !isFree;
        this.verdict = decide(left, isTight, isDangerAhead, isFree);
        this.isHardTurn = isTight;
        if (this.verdict == Verdict.REVERSE && !this.startReverse(level.getGameTime())) {
            this.verdict = withNoReverse(isDangerAhead);
        }
        this.verdict = onClosedCurve(this.verdict, isCurveClosed);
        this.speedShare =
                this.verdict == Verdict.WALK_SLOWER
                        ? this.shareInTurn(circle, left, isTight, goal, reach, wantedSpeed)
                        : 0;
        if (this.speedShare == 0 && this.verdict == Verdict.WALK_SLOWER) {
            this.verdict = Verdict.STEP_TURN;
        }
        this.turnTicks++;
        return this.verdict;
    }

    /**
     * Returns the share of the wanted speed at which the animal walks through this tick of its
     * turn; 0 when even its slowest walk would take it round the place in a circle.
     */
    private double shareInTurn(
            TurnCircle circle,
            double left,
            boolean isTight,
            Vec3 goal,
            double reach,
            double wantedSpeed) {
        if (this.control.swims()) {
            return walkingTurnShare(left);
        }
        float yawToGoal = yawTo(goal.x, goal.z);
        double limit =
                BendBrake.speedForTurn(
                        circle,
                        degreesLeft(this.dinosaur.getYRot(), yawToGoal),
                        goal.horizontalDistance(),
                        reach);
        if (limit < GroundSpeed.MIN_WALK_BLOCKS_PER_TICK || wantedSpeed <= 0) {
            return 0;
        }
        double speed =
                isTight
                        ? wantedSpeed * walkingTurnShare(left)
                        : curveSpeed(wantedSpeed, circle.walkSpeed(), left);
        return Math.min(speed, limit) / wantedSpeed;
    }

    /**
     * Returns the ground speed of an animal on a curve in open ground. A runner comes down to its
     * walk for a point beside or behind it, where it turns fastest.
     *
     * @param wantedSpeed the ground speed that its walk asks for, in blocks per tick
     * @param walkSpeed its walk, in blocks per tick
     * @param degreesLeft how much of the turn is left, 0 to 180
     */
    static double curveSpeed(double wantedSpeed, double walkSpeed, double degreesLeft) {
        if (wantedSpeed <= walkSpeed) {
            return wantedSpeed;
        }
        double ahead = Math.max(0, Math.cos(Math.toRadians(degreesLeft)));
        return walkSpeed + (wantedSpeed - walkSpeed) * ahead;
    }

    private boolean isInWater() {
        Mode mode = this.dinosaur.waterMode();
        return mode == Mode.SWIM || mode == Mode.WADE;
    }

    /** Returns how much of a turn is left, 0 to 180 degrees. */
    static double degreesLeft(float yawNow, float yawWanted) {
        return Math.abs(Mth.wrapDegrees(yawWanted - yawNow));
    }

    /**
     * Returns what an animal does with a part of its turn left.
     *
     * @param degreesLeft how much of the turn is left, 0 to 180
     * @param isTight whether it stands in tight ground
     * @param isDangerAhead whether it would go on over an edge or into a hazard while it turns
     * @param hasRoom whether its trunk is free through the turn; read only in tight ground or with
     *     a danger ahead
     */
    static Verdict decide(
            double degreesLeft, boolean isTight, boolean isDangerAhead, boolean hasRoom) {
        if (degreesLeft <= HerdMoveControl.TURN_DEGREES) {
            return Verdict.WALK;
        }
        if (!isTight && !isDangerAhead) {
            return Verdict.WALK_SLOWER;
        }
        if (hasRoom) {
            return Verdict.STEP_TURN;
        }
        return degreesLeft > REVERSE_DEGREES ? Verdict.REVERSE : withNoReverse(isDangerAhead);
    }

    /**
     * Returns what an animal does that has no room and does not back. It walks slowly through the
     * turn, so that no lane holds it for ever. Not before an edge or a hazard: there it turns where
     * it stands.
     */
    static Verdict withNoReverse(boolean isDangerAhead) {
        return isDangerAhead ? Verdict.STEP_TURN : Verdict.WALK_SLOWER;
    }

    /**
     * Returns what an animal does in place of a curve that leads into a wall: it turns where it
     * stands. It backs out only of tight ground or before a danger. Beside one long wall the way
     * back leads along the wall, so it would walk backward to its goal.
     */
    static Verdict onClosedCurve(Verdict verdict, boolean isCurveClosed) {
        return isCurveClosed && verdict == Verdict.WALK_SLOWER ? Verdict.STEP_TURN : verdict;
    }

    /**
     * Returns the share of the wanted ground speed for the turn of a swimmer, and of an animal with
     * no room for its turn: 1 with the point ahead, 0.55 with it at the side, 0.1 with it behind.
     *
     * @param degreesLeft how much of the turn is left, 0 to 180
     */
    static double walkingTurnShare(double degreesLeft) {
        double ahead = (1 + Math.cos(Math.toRadians(degreesLeft))) / 2;
        return LEAST_SPEED_SHARE + (1 - LEAST_SPEED_SHARE) * ahead;
    }

    /**
     * Starts the walk backward. One reverse is shorter than most lanes. While the animal has found
     * no room since the last one, the next one starts without the wait between two reverses: in the
     * wait the animal would turn round in the lane (D1115). The same after the step back from a
     * meal at the end of a lane. None starts with something right behind the animal, until it is
     * away from there. For a mate that backs out too the animal waits.
     *
     * @return whether the reverse runs, or the animal waits for it
     */
    private boolean startReverse(long now) {
        if (this.isBackBlocked) {
            return false;
        }
        if (this.isBackingOut || !this.isLastReverseOwn) {
            this.dinosaur.skipReverseWait();
        }
        if (ReverseMove.tryStart(this.dinosaur, Trigger.TIGHT_TURN, null)) {
            this.isBackingOut = true;
            this.isLastReverseOwn = true;
            this.reverseTick = now;
            this.reverseX = this.dinosaur.getX();
            this.reverseZ = this.dinosaur.getZ();
            return true;
        }
        if (this.waitsForMate(now)) {
            return true;
        }
        if (this.dinosaur.isReverseReady()) {
            this.blockBack(now);
        }
        return false;
    }

    /**
     * Whether a mate behind the animal backs out of the same lane, so the way back will be free.
     * The wait has a limit, so that no two animals can wait for each other for ever.
     */
    private boolean waitsForMate(long now) {
        boolean isNewWait =
                this.mateTick == DinoGroup.UNSET || now - this.mateTick > MATE_PAUSE_TICKS;
        if (ReverseMove.isMateBackingOut(this.dinosaur)) {
            this.mateTick = now;
            this.mateWaitTick = isNewWait ? now : this.mateWaitTick;
        } else if (isNewWait) {
            return false;
        }
        return now - this.mateWaitTick < MATE_WAIT_TICKS;
    }

    /** The control tells of each reverse that starts, also of one that the gate did not ask for. */
    void noteReverse() {
        this.isLastReverseOwn = false;
    }

    /**
     * Looks at what is left of the last reverse, in each tick in which no operation has the body.
     * In the first tick after a reverse: whether it ended because the next step back was not free.
     * Later: whether the animal still backs out of the same lane. That ends after {@link
     * #BACKING_OUT_TICKS}, when it is away from there, and when the turn has room ({@link #pass}).
     */
    private void lookBack(long now) {
        if (this.reverseTick != DinoGroup.UNSET) {
            double blocks =
                    Math.hypot(
                            this.dinosaur.getX() - this.reverseX,
                            this.dinosaur.getZ() - this.reverseZ);
            if (wasCutShort(now - this.reverseTick, blocks, ReverseLimits.current())
                    && !this.waitsForMate(now)) {
                this.blockBack(now);
            }
            this.reverseTick = DinoGroup.UNSET;
            this.backedTick = now;
            this.backedX = this.dinosaur.getX();
            this.backedZ = this.dinosaur.getZ();
        }
        this.isBackingOut &=
                isRecent(now, this.backedTick)
                        && this.isWithin(this.backedX, this.backedZ, AWAY_SQR);
        this.isBackBlocked &=
                isRecent(now, this.blockedTick)
                        && this.isWithin(this.blockedX, this.blockedZ, ROOM_MOVE_SQR);
    }

    /** Whether the end of a reverse still counts for the turn of this tick. */
    static boolean isRecent(long now, long then) {
        return now - then < BACKING_OUT_TICKS;
    }

    private void blockBack(long now) {
        this.isBackBlocked = true;
        this.blockedTick = now;
        this.blockedX = this.dinosaur.getX();
        this.blockedZ = this.dinosaur.getZ();
    }

    /**
     * Returns whether a reverse ended long before its limits, so that something stopped it.
     *
     * @param ticks how long it took
     * @param blocks how far it went
     */
    static boolean wasCutShort(long ticks, double blocks, ReverseLimits limits) {
        return ticks < limits.maxTicks() * CUT_SHORT_SHARE
                && blocks < limits.maxBlocks() * CUT_SHORT_SHARE;
    }

    /** Whether the animal is still so near a place, with the distance squared, in blocks. */
    private boolean isWithin(double x, double z, double blocksSqr) {
        double movedX = this.dinosaur.getX() - x;
        double movedZ = this.dinosaur.getZ() - z;
        return movedX * movedX + movedZ * movedZ < blocksSqr;
    }

    /** Whether the trunk is free through the turn. Reads the blocks only when the answer is old. */
    private boolean askRoom(ServerLevel level, float wantedYaw) {
        long now = level.getGameTime();
        Vec3 feet = this.dinosaur.position();
        float yaw = this.dinosaur.getYRot();
        if (this.roomAnswer == null || !this.roomAnswer.holdsFor(now, feet, yaw, wantedYaw)) {
            boolean hasRoom =
                    TurnRoom.hasRoom(
                            level,
                            this.dinosaur.blockFilter(),
                            this.dinosaur.bodySpine(),
                            BodyMass.sizeRatio(this.dinosaur),
                            feet,
                            yaw,
                            wantedYaw);
            this.roomAnswer = new RoomAnswer(now, feet, yaw, wantedYaw, hasRoom);
        }
        return this.roomAnswer.hasRoom();
    }

    /**
     * An answer of {@link TurnRoom}, and for what it holds.
     *
     * @param tick the game time of the answer
     * @param feet the place of the animal
     * @param yaw the yaw at the start of the turn, in degrees
     * @param wantedYaw the yaw at its end, in degrees
     * @param hasRoom the answer
     */
    record RoomAnswer(long tick, Vec3 feet, float yaw, float wantedYaw, boolean hasRoom) {
        /**
         * Returns whether the answer holds for a turn: soon after, near the place and to almost the
         * same yaw. A turn to the other side goes through other blocks, also when it ends there.
         */
        boolean holdsFor(long now, Vec3 feetNow, float yawNow, float yawWanted) {
            return now - this.tick < ROOM_TICKS
                    && this.feet.distanceToSqr(feetNow) < ROOM_MOVE_SQR
                    && degreesLeft(this.wantedYaw, yawWanted) <= HerdMoveControl.TURN_DEGREES
                    && isToTheLeft(this.yaw, this.wantedYaw) == isToTheLeft(yawNow, yawWanted);
        }

        private static boolean isToTheLeft(float from, float to) {
            return Mth.wrapDegrees(to - from) < 0;
        }
    }
}
