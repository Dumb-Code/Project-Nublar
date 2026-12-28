package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * How one herd member gets out of a crowd: it steers away from an animal that goes before it and in
 * which it stands, it steps out of the line of a walker, and as a walker it asks a standing animal
 * to make way. The other animal can be of another herd: {@link HerdSpacing#yields} says who goes
 * first. A part of {@link HerdMoveControl}, which keeps the order of the tick. The server thread
 * only.
 */
final class CrowdRelief {
    /**
     * Spec "Unstack": closer than the hard minimum to a higher rank for this many ticks, the lower
     * rank steers away. 10, not the spec's 20: a legal pair that becomes too close (a resting body
     * gets up) must be apart again inside T4's one second.
     */
    static final int UNSTACK_AFTER_TICKS = 10;

    /**
     * An unstacking member steers toward a point this far away from the members inside its hard
     * minimum.
     */
    static final double UNSTACK_REACH = 3.0D;

    /** Speed modifier of an unstacking member. */
    static final double UNSTACK_SPEED = 0.6D;

    /**
     * Spec "Leader blocked": the leader is held at the same standing member for this many ticks,
     * then it asks it to make way. A follower that an animal of another herd holds does so too.
     */
    static final int LEADER_BLOCKED_TICKS = 10;

    /**
     * Playtest 2 fix P8b (traffic causes R1, R5): a follower held by the same lower-ranked standing
     * member, by the guard or by a yield to it, for this many ticks asks it to make way ({@link
     * #makeWay}). Twice the leader's 10: a follower queues behind stop-and-go members all the time,
     * and a short stop must not send them sideways. Well under {@link
     * ContextSteering#MAX_WAIT_TICKS} (160), the last resort before a path.
     */
    static final int MAKE_WAY_ASK_TICKS = 20;

    /**
     * The blocking member steps sideways until it is the hard minimum plus this margin beside the
     * walker's line (2.3 for Gallimimus in the open, 1.8 in tight ground). With no margin the
     * walker would stop at the member again.
     */
    static final double SIDE_STEP_MARGIN = 0.5D;

    /** Speed modifier of a side-stepping member. */
    static final double SIDE_STEP_SPEED = 0.6D;

    /** A side step gives up after this many ticks. */
    static final int SIDE_STEP_MAX_TICKS = 40;

    /**
     * A side step that steering has stood on (no open heading) for this many ticks in a row has no
     * room and ends.
     */
    static final int SIDE_STEP_STUCK_TICKS = 10;

    /**
     * A member asked to make way is not asked again for this long: one side step ({@link
     * #SIDE_STEP_MAX_TICKS}) plus one ask, so the asker has walked on before anyone asks the member
     * again, and two members can never ping-pong requests inside a side step.
     */
    static final int MAKE_WAY_COOLDOWN_TICKS = SIDE_STEP_MAX_TICKS + MAKE_WAY_ASK_TICKS;

    /**
     * A mate that stepped aside stands for at most so many ticks until the walker that asked it has
     * passed (start value: after that time the walker can ask it again).
     */
    static final int LET_PASS_MAX_TICKS = 60;

    /**
     * Debug log lines for this walker's make-way asks come at most this often (P13a fix round 1,
     * item 7). Debug only.
     */
    static final int MAKE_WAY_LOG_MIN_TICKS = 100;

    /**
     * An unstack that steering has stood on (no open heading) for this many ticks in a row tries
     * the next way out. The four ways fit into {@link #UNSTACK_MAX_TICKS}.
     */
    static final int WAY_OUT_STUCK_TICKS = 10;

    /**
     * An unstack gives up after this many ticks (a stack the masks cannot leave, such as a corner).
     * If the member is still crowded it starts again after another {@link #UNSTACK_AFTER_TICKS}.
     */
    static final int UNSTACK_MAX_TICKS = 40;

    /**
     * So many ticks in which an unstack or a side step still turns do not count: the time of a half
     * turn. Without a limit two ways out that take turns would keep the body turning for ever.
     */
    static final int TURN_TICKS = TurnGate.HALF_TURN_TICKS;

    private final Dinosaur dinosaur;
    private final HerdMoveControl control;
    private final HerdSteering steering;
    private final BodyGuard guard;
    private final TightGround tight;

    /**
     * Ticks in a row inside a higher rank's hard minimum, counted up to {@link
     * #UNSTACK_AFTER_TICKS}.
     */
    private int crowdedTicks;

    private boolean unstacking;

    /** Ticks the current unstack has run ({@link #isUnstackOver}). */
    private int unstackTicks;

    /** The ticks of these in which the body still turned to its way out. */
    private int unstackTurnTicks;

    /** The way out that the current unstack tries ({@link HerdSpacing#wayOut}). */
    private int wayOut;

    private boolean sideStepping;
    private double sideX;
    private double sideZ;
    private int sideTicks;
    private int sideTurnTicks;

    /** The side step goes on although a path is in progress ({@link #stepsOffPath}). */
    private boolean leavesPath;

    /** The side step goes across the walker's line, not to the side where the body stands. */
    private boolean isAcross;

    /** The mate that asked for the last side step and has not passed yet, or null. */
    private @Nullable UUID passer;

    /** The unit direction of the way of {@link #passer}. */
    private double passDirX;

    private double passDirZ;

    /** Ticks for which the animal has stood aside for {@link #passer}. */
    private int passTicks;

    /** The side on which the last side step found no heading, or null. */
    private @Nullable Side closedSide;

    /** The game time at which {@link #closedSide} was found closed. */
    private long closedSideTick = DinoGroup.UNSET;

    /**
     * Ticks in a row this walker was held (guard or yield) by {@link #makeWayBlocker}, a standing
     * animal that yields to it or does not want to move.
     */
    private int makeWayTicks;

    private @Nullable UUID makeWayBlocker;

    /** The last tick this walker logged a make-way ask ({@link #MAKE_WAY_LOG_MIN_TICKS}). */
    private long makeWayLogTick = DinoGroup.UNSET;

    /**
     * Game time this member was last asked to make way ({@link #askToMakeWay}); {@link
     * DinoGroup#UNSET} never.
     */
    private long askedTick = DinoGroup.UNSET;

    CrowdRelief(
            Dinosaur dinosaur,
            HerdMoveControl control,
            HerdSteering steering,
            BodyGuard guard,
            TightGround tight) {
        this.dinosaur = dinosaur;
        this.control = control;
        this.steering = steering;
        this.guard = guard;
        this.tight = tight;
    }

    /** {@code true} while an unstack or side step moves the animal instead of follower steering. */
    boolean overriding() {
        return this.unstacking || this.sideStepping;
    }

    /**
     * The unstack ended: stop, unless a side step is running too (it keeps the heading and goes
     * on).
     */
    private void endUnstack() {
        this.unstacking = false;
        this.unstackTicks = 0;
        this.unstackTurnTicks = 0;
        this.wayOut = 0;
        if (!this.sideStepping) {
            this.steering.resetHeading();
            this.control.setWait();
        }
    }

    /**
     * The side step ended: stop and start afresh (an unstack that is still due re-arms next tick).
     */
    private void endSideStep() {
        this.sideStepping = false;
        this.leavesPath = false;
        this.steering.resetHeading();
        this.control.setWait();
    }

    /**
     * The animal has changed its slot with a mate. So it makes no room for a follower any more and
     * goes to its new slot at once. A step aside for the leader, for another herd or out of the
     * lane of a gap goes on.
     */
    void endMakingWay(DinoGroup group) {
        if (this.passer != null && !group.isLeader(this.passer)) {
            this.sideStepping = false;
            this.leavesPath = false;
            this.passer = null;
            this.steering.resetHeading();
        }
    }

    /**
     * A path, or the loss of the group, cancels every override. The heading and the counts are
     * reset as {@link HerdSteering#stopSteering} would have (it returns early during an override),
     * so a blocked count from the override does not read as stuck after the path; the operation is
     * left to navigation. The wait for a mate that passes ends too.
     */
    void cancelOverrides() {
        this.passer = null;
        if (overriding()) {
            this.unstacking = false;
            this.unstackTicks = 0;
            this.unstackTurnTicks = 0;
            this.wayOut = 0;
            this.sideStepping = false;
            this.leavesPath = false;
            this.steering.resetHeading();
        }
    }

    /**
     * Whether the animal steps out of the way of another herd while its own path is in progress.
     * The path stays, and the animal walks on along it after the step. In one herd a path wins over
     * a side step, because only the leader walks a journey path there, and nobody asks the leader.
     * Two herds have two leaders, and two that meet head-on on their paths would hold each other.
     */
    boolean stepsOffPath() {
        return this.sideStepping && this.leavesPath;
    }

    /**
     * Idle and fully up: no steering while it sits down ({@code isIdle} ignores that) or during the
     * get-up animation. An animal that arrived at its water is busy before its clip starts too.
     */
    private boolean standingIdle() {
        return this.dinosaur.isIdle()
                && !this.dinosaur.isSitting()
                && !this.dinosaur.isRising()
                && !BrainUtil.hasMemory(this.dinosaur, MemoryModuleTypeInit.IS_DRINKING.get());
    }

    /** Read-only: an unstack moves the animal ({@link #updateUnstack}). */
    boolean unstacking() {
        return this.unstacking;
    }

    /**
     * Read-only: a side step (a make-way step out of a walker's line) is in progress, its wait
     * through a get-up included. {@code HerdNeeds.mayRest} starts no rest meanwhile (playtest 4 fix
     * P12b, fix round 2).
     */
    boolean sideStepping() {
        return this.sideStepping;
    }

    /** Whether a standing animal holds this walker ({@link #makeWay}: the count runs). */
    boolean isAsking() {
        return this.makeWayTicks > 0;
    }

    /** Forgets the member that held this walker. */
    void clearMakeWay() {
        this.makeWayTicks = 0;
        this.makeWayBlocker = null;
    }

    /**
     * Spec "Leader blocked" and Review Focus 7: step to (x, z), beside the leader's line. A side
     * step itself never gets a sitting or resting animal up (playtest 4 fix P12b): only the
     * leader's make-way ask gets a resting member up, and never during its sit-down phase ({@link
     * #askToMakeWay}); an override that is running ends when the animal sits down ({@link
     * HerdMoveControl#tick}).
     */
    void requestSideStep(double x, double z) {
        this.sideStepping = true;
        this.leavesPath = false;
        this.isAcross = false;
        this.sideX = x;
        this.sideZ = z;
        this.sideTicks = 0;
        this.sideTurnTicks = 0;
        this.passer = null;
        // Afresh: the counts of the steering it overrides (a long yield) must not end it as stuck
        // at once.
        this.steering.resetHeading();
    }

    /** A side of a walker's line, seen from an animal that is asked to step out of it. */
    enum Side {
        /** The side on which the middle of the animal stands. */
        OWN,
        /** The side beyond the line. */
        ACROSS
    }

    /**
     * Whether a side step goes across the walker's line. The side on which the last step found no
     * heading counts as a side with no room ({@link HerdSpacing#crossesLine}). A long animal of
     * another herd can often turn to one side only, and without this it tried the closed one again
     * and again.
     *
     * @param closedSide the side on which the last step found no heading a moment ago, or null
     */
    static boolean stepsAcross(
            @Nullable Side closedSide,
            float ownRoom,
            float otherRoom,
            double lateral,
            double needed) {
        return HerdSpacing.crossesLine(
                closedSide == Side.OWN ? 0F : ownRoom,
                closedSide == Side.ACROSS ? 0F : otherRoom,
                lateral,
                needed);
    }

    /** The side that a step found closed within the last {@link #MAKE_WAY_COOLDOWN_TICKS}. */
    private @Nullable Side closedSide(long now) {
        boolean isRecent =
                this.closedSide != null && now - this.closedSideTick <= MAKE_WAY_COOLDOWN_TICKS;
        return isRecent ? this.closedSide : null;
    }

    /**
     * Step out of the line through (lineX, lineZ) along the unit direction (dirX, dirZ): sideways,
     * perpendicular to the line, until the body is {@code clear} beside the line, so one step
     * clears the way. On this body's own side ({@link HerdSpacing#sideStep}) unless that side has
     * less room than the step needs and crossing the line ends clearer of it ({@link
     * HerdSpacing#crossesLine}: the side with room, playtest 2 fix P8b; at most two {@code
     * BodyFit.sideRoom} measures per request), or the last step found no heading there a moment ago
     * ({@link #stepsAcross}); a step goes no farther than the room found on its side (fix P12c for
     * its own side, {@link HerdSpacing#ownSideReach}: the room ends at a wall or a rim). The target
     * lies one {@link HerdSteering#ARRIVED} beyond that, because steering stops ARRIVED short of
     * its target. A walker's guard uses the direction of its member test as the line ({@link
     * BodyGuard#guardDirection}), a yield the heading it yielded on; a journey start the line to
     * the journey target.
     *
     * @return {@code false} if the body already stands {@code clear} beside the line (nothing
     *     requested)
     */
    boolean requestSideStepOutOf(
            double lineX, double lineZ, double dirX, double dirZ, double clear) {
        double x = this.dinosaur.getX();
        double z = this.dinosaur.getZ();
        double dx = x - lineX;
        double dz = z - lineZ;
        double lateral = Math.abs(dz * dirX - dx * dirZ);
        if (lateral >= clear) {
            return false;
        }
        Vec3 side = HerdSpacing.sideStep(dirX, dirZ, dx, dz);
        // How far the body must get on its own side; the target lies ARRIVED beyond it.
        double needed = clear - lateral;
        double reach = needed + HerdSteering.ARRIVED;
        boolean goesAcross = false;
        DinoGroup group = GroupManager.groupOf(this.dinosaur);
        if (group != null && this.dinosaur.level() instanceof ServerLevel level) {
            BodyFit fit = group.fit();
            Side closed = closedSide(level.getGameTime());
            float ownRoom =
                    fit.sideRoom(
                            level,
                            this.dinosaur,
                            x,
                            this.dinosaur.getY(),
                            z,
                            side.x,
                            side.z,
                            needed);
            // Fix P12c: on its own side the step goes no farther than the room there (a wall, a
            // rim).
            reach = HerdSpacing.ownSideReach(needed, ownRoom, HerdSteering.ARRIVED);
            if (ownRoom < needed || closed == Side.OWN) {
                // Crossing the line: from lateral on this side to clear on the other.
                double crossNeeded = clear + lateral;
                float otherRoom =
                        fit.sideRoom(
                                level,
                                this.dinosaur,
                                x,
                                this.dinosaur.getY(),
                                z,
                                -side.x,
                                -side.z,
                                crossNeeded);
                goesAcross = stepsAcross(closed, ownRoom, otherRoom, lateral, needed);
                if (goesAcross) {
                    side = new Vec3(-side.x, 0D, -side.z);
                    reach = Math.min(crossNeeded, otherRoom) + HerdSteering.ARRIVED;
                }
            }
        }
        requestSideStep(x + side.x * reach, z + side.z * reach);
        this.isAcross = goesAcross;
        return true;
    }

    /**
     * A walker held by this standing member asks it to step out of its line ({@link #makeWay}):
     * honoured at most once per {@link #MAKE_WAY_COOLDOWN_TICKS}, never during a side step, and
     * during a path of this member's own only for a walker of another herd ({@link #stepsOffPath}).
     * The step goes through {@link #requestSideStepOutOf}. A member that sits down or rests answers
     * only by {@link HerdBodies#answersMakeWay} (playtest 4 fix P12b, fix round 1): the ask of its
     * own leader gets a resting member up (its resting memory is cleared, so {@code Rest} stops and
     * the getting-up behaviour plays; the side step waits for it, {@link #continueSideStep}), once
     * its sit-down phase has ended. A follower's ask never gets it up: the follower goes round it,
     * waits, or after the yield time-out walks a fallback path. A refusal for lying down does not
     * start the cooldown.
     *
     * @return {@code true} if a side step was requested
     */
    boolean askToMakeWay(long now, MakeWayAsk ask) {
        boolean byOwnLeader = ask.byLeader() && !ask.byOtherHerd();
        if (!HerdBodies.answersMakeWay(
                this.dinosaur.isSitting(), this.dinosaur.isResting(), byOwnLeader)) {
            return false;
        }
        if (this.askedTick != DinoGroup.UNSET && now - this.askedTick < MAKE_WAY_COOLDOWN_TICKS) {
            return false;
        }
        boolean isOnPath = this.dinosaur.getNavigation().isInProgress();
        if (this.sideStepping || (isOnPath && !ask.byOtherHerd())) {
            return false;
        }
        this.askedTick = now;
        boolean requested =
                requestSideStepOutOf(
                        ask.lineX(), ask.lineZ(), ask.dirX(), ask.dirZ(), ask.clearBlocks());
        if (requested) {
            this.leavesPath = isOnPath;
        }
        if (requested
                && !ask.byOtherHerd()
                && ask.walker() != null
                && hasRoomToPass(ask.walker(), ask.dirX(), ask.dirZ())) {
            this.passer = ask.walker();
            this.passDirX = ask.dirX();
            this.passDirZ = ask.dirZ();
            this.passTicks = 0;
        }
        if (requested && this.dinosaur.isResting()) {
            // The leader's ask (answersMakeWay): get up first, as before P12b. Rest stops on the
            // brain's next tick, which runs before this move control's next tick, so
            // HerdMoveControl.tick() no longer sees it lying down.
            BrainUtil.clearMemory(this.dinosaur, MemoryModuleTypeInit.IS_RESTING.get());
        }
        return requested;
    }

    /**
     * Whether a mate can pass this animal here once it has stepped aside ({@link
     * HerdSpacing#roomToPass}): the room on both sides of the way of the mate together, because the
     * step leaves all of it on one side. In a passage with less room the step leads along it, and
     * the animal walks on after it. Before, it stood there for the mate that could not pass, and
     * held the whole file behind it, again with each ask.
     *
     * <p>The room is how far the body of this animal can shift, so it has to hold the whole width
     * of the mate and the gap between the two.
     *
     * @param walkerId the mate
     * @param dirX the unit direction of the way of the mate
     * @param dirZ the unit direction of the way of the mate
     */
    private boolean hasRoomToPass(UUID walkerId, double dirX, double dirZ) {
        DinoGroup group = GroupManager.groupOf(this.dinosaur);
        if (group == null || !(this.dinosaur.level() instanceof ServerLevel level)) {
            return true;
        }
        Dinosaur walker = GroupManager.resolve(level, walkerId);
        if (walker == null) {
            return false;
        }
        double width = walker.spacingWidth();
        double minimum = HerdSpacing.hardMinimum(width, width, false, true);
        float oneSide = sideRoom(level, group, -dirZ, dirX, minimum);
        float otherSide = oneSide >= minimum ? 0F : sideRoom(level, group, dirZ, -dirX, minimum);
        return HerdSpacing.roomToPass(oneSide + otherSide, 0F, minimum);
    }

    private float sideRoom(
            ServerLevel level, DinoGroup group, double sideX, double sideZ, double enough) {
        return group.fit()
                .sideRoom(
                        level,
                        this.dinosaur,
                        this.dinosaur.getX(),
                        this.dinosaur.getY(),
                        this.dinosaur.getZ(),
                        sideX,
                        sideZ,
                        enough);
    }

    /**
     * What a walker asks of an animal that stands in its way: to leave its line.
     *
     * @param walker the walker, for which a mate stands aside until it has passed, or null
     * @param lineX a point of the line: where the walker stands
     * @param lineZ a point of the line: where the walker stands
     * @param dirX the unit direction of the line
     * @param dirZ the unit direction of the line
     * @param clearBlocks how far beside the line the way is clear
     * @param byLeader whether the walker leads its herd
     * @param byOtherHerd whether the walker is of another herd than the animal that it asks
     */
    record MakeWayAsk(
            @Nullable UUID walker,
            double lineX,
            double lineZ,
            double dirX,
            double dirZ,
            double clearBlocks,
            boolean byLeader,
            boolean byOtherHerd) {

        /** An ask for which nobody has to stand aside after the step. */
        MakeWayAsk(
                double lineX,
                double lineZ,
                double dirX,
                double dirZ,
                double clearBlocks,
                boolean byLeader,
                boolean byOtherHerd) {
            this(null, lineX, lineZ, dirX, dirZ, clearBlocks, byLeader, byOtherHerd);
        }
    }

    /**
     * Spec "Unstack": after {@link #UNSTACK_AFTER_TICKS} inside the hard minimum of an animal to
     * which it yields, an idle member steers away until clear; an eating member finishes first
     * ({@code Eat} runs on a timer, and ending it early would skip the meal). A member that sits
     * down or rests ({@link HerdMoveControl#lyingDown}) stays down (playtest 4 fix P12b, replacing
     * lead decision 7's get-up): crowding never clears its rest state, and herd mates walk round
     * it. Its count is kept, so once it is up and idle it unstacks at once if still crowded.
     */
    void updateUnstack(ServerLevel level, LevelBodies bodies, Body self) {
        // Not armed while ghosting through herd mates on a fallback path, nor for GHOST_GRACE_TICKS
        // after it.
        boolean ghostGrace = this.guard.isInGhostGrace(level.getGameTime());
        if (ghostGrace || bodies.crowdedBy(self) == null) {
            this.crowdedTicks = 0;
            if (this.unstacking) {
                endUnstack();
            }
            return;
        }
        if (this.crowdedTicks < UNSTACK_AFTER_TICKS) {
            this.crowdedTicks++;
        }
        if (this.crowdedTicks < UNSTACK_AFTER_TICKS) {
            return;
        }
        if (this.control.lyingDown()) {
            // An unstack that was running ended in HerdMoveControl.tick() (cancelOverrides); none
            // starts while it lies down.
            return;
        }
        boolean next = standingIdle() && !this.dinosaur.getNavigation().isInProgress();
        if (this.unstacking && !next) {
            endUnstack();
        }
        this.unstacking = next;
    }

    /**
     * Steer away from the members inside the hard minimum (masks as usual: moving apart is never
     * masked). When its time is over ({@link #isUnstackOver}) it gives up and the crowded count
     * starts over.
     *
     * <p>Between two mates the way straight out can lead into the next one, and the ways beside it
     * score under standing still in a crowd. So a body that stands tries the sides and the way back
     * too ({@link HerdSpacing#wayOut}). The masks close each way that brings it nearer to a mate.
     */
    private void unstack(ServerLevel level, DinoGroup group, LevelBodies bodies, Body self) {
        Vec3 away = HerdSpacing.away(bodies.inside(self));
        this.unstackTicks++;
        this.unstackTurnTicks += this.control.isInTurn() ? 1 : 0;
        if (isOver(this.unstackTicks, this.unstackTurnTicks, UNSTACK_MAX_TICKS)
                || away.lengthSqr() < 1.0E-12D) {
            this.crowdedTicks = 0;
            endUnstack();
            return;
        }
        if (this.steering.heading() == ContextSteering.STOP
                && this.steering.stopTicks() >= WAY_OUT_STUCK_TICKS) {
            this.wayOut++;
            this.steering.resetHeading();
        }
        Vec3 way = HerdSpacing.wayOut(away, this.wayOut);
        this.steering.moveToward(
                level,
                group,
                bodies,
                self,
                this.dinosaur.getX() + way.x * UNSTACK_REACH,
                this.dinosaur.getZ() + way.z * UNSTACK_REACH,
                UNSTACK_SPEED);
    }

    /**
     * Whether an unstack or a side step has used up its time: its most ticks, and up to {@link
     * #TURN_TICKS} more in which it turned. Without these the time ended just before a body was
     * clear that had to turn round first.
     */
    static boolean isOver(int ticks, int turnTicks, int mostTicks) {
        return ticks - Math.min(turnTicks, TURN_TICKS) > mostTicks;
    }

    /**
     * After how many ticks a held walker asks the animal in its way to step aside. A follower
     * queues behind stop-and-go mates, but not behind the animals of another herd.
     */
    static int askAfterTicks(boolean isLeader, boolean isOtherHerd) {
        return isLeader || isOtherHerd ? LEADER_BLOCKED_TICKS : MAKE_WAY_ASK_TICKS;
    }

    /**
     * One tick of the side step or the unstack that runs; a side step goes first. After a side step
     * the animal stands aside ({@link #standsAside}).
     *
     * @return {@code false} if none of them runs
     */
    boolean continueOverride(ServerLevel level, DinoGroup group, LevelBodies bodies, Body self) {
        if (this.sideStepping) {
            continueSideStep(level, group, bodies, self);
        } else if (this.unstacking) {
            unstack(level, group, bodies, self);
        } else {
            return standsAside(level, group, bodies, self);
        }
        return true;
    }

    /**
     * Whether the animal stepped aside for a mate and lets it pass, or will do so after the step.
     */
    boolean letsMatePass() {
        return this.passer != null;
    }

    /**
     * Stands after a side step until the mate that asked for it has passed ({@link
     * HerdSpacing#hasPassed}), for at most {@link #LET_PASS_MAX_TICKS}. Before, the animal went
     * back to its place at once, into the way of that mate. An urgent journey ends the wait, and so
     * does each path of its own, to water or in a fight ({@link #cancelOverrides}). Between two
     * herds nobody waits: in a simulation of two herds that cross, that held more leaders for good.
     * Nobody waits either where the mate cannot pass ({@link #hasRoomToPass}).
     *
     * @return {@code false} if it waits for nobody
     */
    private boolean standsAside(ServerLevel level, DinoGroup group, LevelBodies bodies, Body self) {
        if (this.passer == null) {
            return false;
        }
        Body walker = bodies.bodyOf(this.passer);
        boolean isUrgent =
                group.state() == HerdState.TRAVEL
                        && group.journeyKind() == JourneyPolicy.Kind.URGENT;
        if (isUrgent
                || walker == null
                || ++this.passTicks > LET_PASS_MAX_TICKS
                || HerdSpacing.hasPassed(walker, self, this.passDirX, this.passDirZ)) {
            this.passer = null;
            this.steering.resetHeading();
            return false;
        }
        // Speed 0: it stands on purpose, and nobody takes it for stuck.
        this.steering.moveToward(level, group, bodies, self, this.sideX, this.sideZ, 0);
        return true;
    }

    /**
     * Walk the requested side step; wait while not idle (getting up, eating); give up after {@link
     * #SIDE_STEP_MAX_TICKS} of walking (the wait does not count: a get-up alone takes up to about
     * 140 ticks).
     */
    private void continueSideStep(
            ServerLevel level, DinoGroup group, LevelBodies bodies, Body self) {
        double dx = this.sideX - this.dinosaur.getX();
        double dz = this.sideZ - this.dinosaur.getZ();
        if (dx * dx + dz * dz < HerdSteering.ARRIVED * HerdSteering.ARRIVED) {
            endSideStep();
            return;
        }
        if (!standingIdle()) {
            this.control.setWait();
            return;
        }
        if (this.steering.heading() == ContextSteering.STOP
                && this.steering.stopTicks() >= SIDE_STEP_STUCK_TICKS) {
            // No room: steering has stood on the step (every heading masked) for a while. The ask
            // cooldown is dropped, so the walker may ask again as soon as its own count runs out,
            // not 60 ticks later. That step tries the other side.
            this.askedTick = DinoGroup.UNSET;
            this.closedSide = this.isAcross ? Side.ACROSS : Side.OWN;
            this.closedSideTick = level.getGameTime();
            this.passer = null;
            endSideStep();
            return;
        }
        this.sideTicks++;
        this.sideTurnTicks += this.control.isInTurn() ? 1 : 0;
        if (isOver(this.sideTicks, this.sideTurnTicks, SIDE_STEP_MAX_TICKS)) {
            endSideStep();
            return;
        }
        this.steering.moveToward(
                level, group, bodies, self, this.sideX, this.sideZ, SIDE_STEP_SPEED);
    }

    /**
     * Spec "Leader blocked", for every walker (playtest 2 fix P8b, traffic causes R1 and R5): this
     * walker was held by the same <b>standing</b> animal, one that does not want to move or one
     * that <b>yields</b> to it ({@link HerdSpacing#asksToMakeWay}, {@link HerdSpacing#yields}; the
     * leader of the walker's own herd is never asked, spec "Who yields: leader first": followers go
     * round a standing leader or wait), for {@link #LEADER_BLOCKED_TICKS} (a leader) or {@link
     * #MAKE_WAY_ASK_TICKS} (a follower) ticks in a row, by the guard (on a heading or on a path) or
     * by a yield to it (steering stopped because that animal masked the heading it would have
     * walked, {@link HerdSteering#yieldBlocker}). That animal is asked to step out of the walker's
     * line, the guard's member-test direction for a guard hold ({@link BodyGuard#guardDirection})
     * or the yielded heading, until it is the standing hard minimum (tight where either stands in
     * tight ground) plus {@link #SIDE_STEP_MARGIN} beside it ({@link #askToMakeWay}; a blocker that
     * sits down refuses, and a resting one gets up only for its own leader, playtest 4 fix P12b and
     * its fix round 1). Two walkers that meet head-on both stop; the one that goes first asks, the
     * other one steps aside, or in a corridor walks along it away from the asker (the headings
     * toward it are masked), which is its back-off. Between two animals that want to move, asks go
     * one way only; an animal that does not want to move is never held, so it never asks back; and
     * each one answers at most once per {@link #MAKE_WAY_COOLDOWN_TICKS} (sooner after a side step
     * that found no room): requests never ping-pong. A walking blocker is not a hold.
     */
    void makeWay(ServerLevel level, DinoGroup group, LevelBodies bodies, Body self) {
        Body blocker = null;
        double dirX = 0D;
        double dirZ = 0D;
        if (this.guard.blocker() != null) {
            blocker = this.guard.blocker();
            dirX = this.guard.dirX();
            dirZ = this.guard.dirZ();
        } else if (this.steering.isActive()
                && this.steering.heading() == ContextSteering.STOP
                && this.steering.yieldBlocker() != null) {
            blocker = bodies.bodyOf(this.steering.yieldBlocker());
            dirX = this.steering.yieldDirX();
            dirZ = this.steering.yieldDirZ();
        }
        boolean isOwnLeader =
                blocker != null && blocker.herd() == self.herd() && group.isLeader(blocker.id());
        if (blocker == null
                || !HerdSpacing.asksToMakeWay(
                        isOwnLeader
                                && HerdSpacing.leaderGoesFirst(
                                        group.state(),
                                        blocker.wantsToMove(),
                                        this.dinosaur.getNavigation().isInProgress()),
                        blocker.isWalking(),
                        blocker.wantsToMove(),
                        HerdSpacing.yields(blocker, self))) {
            clearMakeWay();
            return;
        }
        this.makeWayTicks = blocker.id().equals(this.makeWayBlocker) ? this.makeWayTicks + 1 : 1;
        this.makeWayBlocker = blocker.id();
        boolean leader = group.isLeader(self.id());
        boolean isOtherHerd = blocker.herd() != self.herd();
        if (this.makeWayTicks < askAfterTicks(leader, isOtherHerd)) {
            return;
        }
        this.makeWayTicks = 0;
        Dinosaur member = GroupManager.resolve(level, blocker.id());
        if (member != null && member.getMoveControl() instanceof HerdMoveControl control) {
            boolean tight = this.tight.tightGround() || this.control.isInFile() || blocker.tight();
            double least = HerdSpacing.clearOfLine(self, blocker, tight);
            if (isOtherHerd && this.guard.holdsTurn()) {
                least = Math.max(least, HerdSpacing.clearOfTurn(self, blocker));
            }
            double clear = least + SIDE_STEP_MARGIN;
            MakeWayAsk ask =
                    new MakeWayAsk(
                            self.id(),
                            this.dinosaur.getX(),
                            this.dinosaur.getZ(),
                            dirX,
                            dirZ,
                            clear,
                            leader,
                            isOtherHerd);
            boolean stepped = control.askToMakeWay(level.getGameTime(), ask);
            logAsk(level, group, blocker.id(), leader, stepped);
        }
    }

    /**
     * P13a item 8: make-way asks while the herd's debug visuals are on, at most one line per
     * interval.
     */
    private void logAsk(
            ServerLevel level, DinoGroup group, UUID asked, boolean byLeader, boolean stepped) {
        long now = level.getGameTime();
        boolean isTooSoon =
                this.makeWayLogTick != DinoGroup.UNSET
                        && now - this.makeWayLogTick < MAKE_WAY_LOG_MIN_TICKS;
        if (!group.debugVisuals() || isTooSoon) {
            return;
        }
        this.makeWayLogTick = now;
        Constants.LOG.info(
                "[herd debug] make-way ask: {} {} asks {}: {}",
                byLeader ? "leader" : "member",
                this.dinosaur.getUUID(),
                asked,
                stepped ? "steps aside" : "refused (lying down, cooldown, own path or no room)");
    }
}
