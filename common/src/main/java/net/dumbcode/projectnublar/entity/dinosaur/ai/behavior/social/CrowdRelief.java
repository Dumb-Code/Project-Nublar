package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * How one herd member gets out of a crowd: it steers away from a higher rank that it stands in, it
 * steps out of the line of a walker, and as a walker it asks a standing member to make way. A part
 * of {@link HerdMoveControl}, which keeps the order of the tick. The server thread only.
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
     * then it asks it to make way.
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
     * walker's line (2.7 for Gallimimus in the open, 2.2 in tight ground). The spec's fixed 2
     * blocks lie inside the 2.2-block minimum of lead decision 4, so the walker would stop at the
     * member again.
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
     * Debug log lines for this walker's make-way asks come at most this often (P13a fix round 1,
     * item 7). Debug only.
     */
    static final int MAKE_WAY_LOG_MIN_TICKS = 100;

    /**
     * An unstack gives up after this many ticks (a stack the masks cannot leave, such as a corner).
     * If the member is still crowded it starts again after another {@link #UNSTACK_AFTER_TICKS}.
     */
    static final int UNSTACK_MAX_TICKS = 40;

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

    /** Ticks the current unstack has run, against {@link #UNSTACK_MAX_TICKS}. */
    private int unstackTicks;

    private boolean sideStepping;
    private double sideX;
    private double sideZ;
    private int sideTicks;

    /**
     * Ticks in a row this walker was held (guard or yield) by {@link #makeWayBlocker}, a
     * lower-ranked standing member.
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
        this.steering.resetHeading();
        this.control.setWait();
    }

    /**
     * A path, or the loss of the group, cancels every override. The heading and the counts are
     * reset as {@link HerdSteering#stopSteering} would have (it returns early during an override),
     * so a blocked count from the override does not read as stuck after the path; the operation is
     * left to navigation.
     */
    void cancelOverrides() {
        if (overriding()) {
            this.unstacking = false;
            this.unstackTicks = 0;
            this.sideStepping = false;
            this.steering.resetHeading();
        }
    }

    /**
     * Idle and fully up: no steering while it sits down ({@code isIdle} ignores that) or during the
     * get-up animation.
     */
    private boolean standingIdle() {
        return this.dinosaur.isIdle() && !this.dinosaur.isSitting() && !this.dinosaur.isRising();
    }

    /**
     * Read-only: a side step (a make-way step out of a walker's line) is in progress, its wait
     * through a get-up included. {@code HerdNeeds.mayRest} starts no rest meanwhile (playtest 4 fix
     * P12b, fix round 2).
     */
    boolean sideStepping() {
        return this.sideStepping;
    }

    /**
     * Whether a lower-ranked standing member holds this walker ({@link #makeWay}: the count runs).
     */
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
        this.sideX = x;
        this.sideZ = z;
        this.sideTicks = 0;
        // Afresh: the counts of the steering it overrides (a long yield) must not end it as stuck
        // at once.
        this.steering.resetHeading();
    }

    /**
     * Step out of the line through (lineX, lineZ) along the unit direction (dirX, dirZ): sideways,
     * perpendicular to the line, until the body is {@code clear} beside the line, so one step
     * clears the way. On this body's own side ({@link HerdSpacing#sideStep}) unless that side has
     * less room than the step needs and crossing the line ends clearer of it ({@link
     * HerdSpacing#crossesLine}: the side with room, playtest 2 fix P8b; at most two {@code
     * BodyFit.sideRoom} measures per request); a step goes no farther than the room found on its
     * side (fix P12c for its own side, {@link HerdSpacing#ownSideReach}: the room ends at a wall or
     * a rim). The target lies one {@link HerdSteering#ARRIVED} beyond that, because steering stops
     * ARRIVED short of its target. A walker's guard uses the direction of its member test as the
     * line ({@link BodyGuard#guardDirection}), a yield the heading it yielded on; a journey start
     * the line to the journey target.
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
        DinoGroup group = GroupManager.groupOf(this.dinosaur);
        if (group != null && this.dinosaur.level() instanceof ServerLevel level) {
            BodyFit fit = group.fit();
            ClearanceBox box = this.control.box();
            float ownRoom =
                    fit.sideRoom(
                            level,
                            this.dinosaur,
                            box,
                            x,
                            this.dinosaur.getY(),
                            z,
                            side.x,
                            side.z,
                            needed);
            // Fix P12c: on its own side the step goes no farther than the room there (a wall, a
            // rim).
            reach = HerdSpacing.ownSideReach(needed, ownRoom, HerdSteering.ARRIVED);
            if (ownRoom < needed) {
                // Crossing the line: from lateral on this side to clear on the other.
                double crossNeeded = clear + lateral;
                float otherRoom =
                        fit.sideRoom(
                                level,
                                this.dinosaur,
                                box,
                                x,
                                this.dinosaur.getY(),
                                z,
                                -side.x,
                                -side.z,
                                crossNeeded);
                if (HerdSpacing.crossesLine(ownRoom, otherRoom, lateral, needed)) {
                    side = new Vec3(-side.x, 0D, -side.z);
                    reach = Math.min(crossNeeded, otherRoom) + HerdSteering.ARRIVED;
                }
            }
        }
        requestSideStep(x + side.x * reach, z + side.z * reach);
        return true;
    }

    /**
     * A walker held by this standing member asks it to step out of its line ({@link #makeWay}):
     * honoured at most once per {@link #MAKE_WAY_COOLDOWN_TICKS}, never during a side step or a
     * path of this member's own, through {@link #requestSideStepOutOf}. A member that sits down or
     * rests answers only by {@link HerdBodies#answersMakeWay} (playtest 4 fix P12b, fix round 1):
     * the leader's ask gets a resting member up (its resting memory is cleared, so {@code Rest}
     * stops and the getting-up behaviour plays; the side step waits for it, {@link
     * #continueSideStep}), once its sit-down phase has ended. A follower's ask never gets it up:
     * the follower goes round it, waits, or after the yield time-out walks a fallback path. A
     * refusal for lying down does not start the cooldown.
     *
     * @param byLeader the walker that asks is the herd leader
     * @return {@code true} if a side step was requested
     */
    boolean askToMakeWay(
            long now,
            double lineX,
            double lineZ,
            double dirX,
            double dirZ,
            double clear,
            boolean byLeader) {
        if (!HerdBodies.answersMakeWay(
                this.dinosaur.isSitting(), this.dinosaur.isResting(), byLeader)) {
            return false;
        }
        if (this.askedTick != DinoGroup.UNSET && now - this.askedTick < MAKE_WAY_COOLDOWN_TICKS) {
            return false;
        }
        if (this.sideStepping || this.dinosaur.getNavigation().isInProgress()) {
            return false;
        }
        this.askedTick = now;
        boolean requested = requestSideStepOutOf(lineX, lineZ, dirX, dirZ, clear);
        if (requested && this.dinosaur.isResting()) {
            // The leader's ask (answersMakeWay): get up first, as before P12b. Rest stops on the
            // brain's next tick, which runs before this move control's next tick, so
            // HerdMoveControl.tick() no longer sees it lying down.
            BrainUtil.clearMemory(this.dinosaur, MemoryModuleTypeInit.IS_RESTING.get());
        }
        return requested;
    }

    /**
     * Spec "Unstack": after {@link #UNSTACK_AFTER_TICKS} inside a higher rank's hard minimum, an
     * idle member steers away until clear; an eating member finishes first ({@code Eat} runs on a
     * timer, and ending it early would skip the meal). A member that sits down or rests ({@link
     * HerdMoveControl#lyingDown}) stays down (playtest 4 fix P12b, replacing lead decision 7's
     * get-up): crowding never clears its rest state, and herd mates walk round it. Its count is
     * kept, so once it is up and idle it unstacks at once if still crowded.
     */
    void updateUnstack(ServerLevel level, HerdBodies bodies, int self) {
        // Not armed while ghosting through herd mates on a fallback path, nor for GHOST_GRACE_TICKS
        // after it.
        boolean ghostGrace = this.guard.isInGhostGrace(level.getGameTime());
        if (ghostGrace || bodies.crowdedBy(self) < 0) {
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
     * masked). After {@link #UNSTACK_MAX_TICKS} it gives up and the crowded count starts over.
     */
    private void unstack(ServerLevel level, DinoGroup group, HerdBodies bodies, int self) {
        List<HerdSpacing.Neighbour> inside = bodies.inside(self);
        Vec3 away = HerdSpacing.away(inside);
        if (++this.unstackTicks > UNSTACK_MAX_TICKS || away.lengthSqr() < 1.0E-12D) {
            this.crowdedTicks = 0;
            endUnstack();
            return;
        }
        this.steering.moveToward(
                level,
                group,
                bodies,
                self,
                this.dinosaur.getX() + away.x * UNSTACK_REACH,
                this.dinosaur.getZ() + away.z * UNSTACK_REACH,
                UNSTACK_SPEED);
    }

    /**
     * One tick of the side step or the unstack that runs; a side step goes first.
     *
     * @return {@code false} if none of the two runs
     */
    boolean continueOverride(ServerLevel level, DinoGroup group, HerdBodies bodies, int self) {
        if (this.sideStepping) {
            continueSideStep(level, group, bodies, self);
        } else if (this.unstacking) {
            unstack(level, group, bodies, self);
        } else {
            return false;
        }
        return true;
    }

    /**
     * Walk the requested side step; wait while not idle (getting up, eating); give up after {@link
     * #SIDE_STEP_MAX_TICKS} of walking (the wait does not count: a get-up alone takes about 69
     * ticks).
     */
    private void continueSideStep(ServerLevel level, DinoGroup group, HerdBodies bodies, int self) {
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
            // not 60 ticks later.
            this.askedTick = DinoGroup.UNSET;
            endSideStep();
            return;
        }
        if (++this.sideTicks > SIDE_STEP_MAX_TICKS) {
            endSideStep();
            return;
        }
        this.steering.moveToward(
                level, group, bodies, self, this.sideX, this.sideZ, SIDE_STEP_SPEED);
    }

    /**
     * Spec "Leader blocked", for every walker (playtest 2 fix P8b, traffic causes R1 and R5): this
     * walker was held by the same <b>standing</b> member, one that does not want to move or one it
     * <b>outranks</b> ({@link HerdSpacing#asksToMakeWay}; the herd leader is never asked, spec "Who
     * yields: leader first": followers go round a standing leader or wait), for {@link
     * #LEADER_BLOCKED_TICKS} (the leader) or {@link #MAKE_WAY_ASK_TICKS} (a follower) ticks in a
     * row, by the guard (on a heading or on a path) or by a yield to it (steering stopped because
     * that member masked the heading it would have walked, {@link HerdSteering#yieldBlocker}). That
     * member is asked to step out of the walker's line, the guard's member-test direction for a
     * guard hold ({@link BodyGuard#guardDirection}) or the yielded heading, until it is the
     * standing hard minimum (tight where either stands in tight ground) plus {@link
     * #SIDE_STEP_MARGIN} beside it ({@link #askToMakeWay}; a blocker that sits down refuses, and a
     * resting one gets up only for the leader, playtest 4 fix P12b and its fix round 1). Two
     * walkers that meet head-on both stop; the higher rank asks, the lower one steps aside, or in a
     * corridor walks along it away from the asker (the headings toward it are masked), which is its
     * back-off. Between two members that want to move, asks go down the ranks only; a member that
     * does not want to move is never held, so it never asks back; and each member answers at most
     * once per {@link #MAKE_WAY_COOLDOWN_TICKS} (sooner after a side step that found no room):
     * requests never ping-pong. A walking blocker is not a hold.
     */
    void makeWay(ServerLevel level, DinoGroup group, HerdBodies bodies, int self) {
        int blocker = -1;
        double dirX = 0D;
        double dirZ = 0D;
        if (this.guard.blocker() >= 0) {
            blocker = this.guard.blocker();
            dirX = this.guard.dirX();
            dirZ = this.guard.dirZ();
        } else if (this.steering.isActive()
                && this.steering.heading() == ContextSteering.STOP
                && this.steering.yieldBlocker() != null) {
            blocker = bodies.indexOf(this.steering.yieldBlocker());
            dirX = this.steering.yieldDirX();
            dirZ = this.steering.yieldDirZ();
        }
        if (blocker < 0
                || !HerdSpacing.asksToMakeWay(
                        group.isLeader(bodies.id(blocker)),
                        bodies.walking(blocker),
                        bodies.wantsToMove(blocker),
                        bodies.outranks(self, blocker))) {
            clearMakeWay();
            return;
        }
        UUID id = bodies.id(blocker);
        this.makeWayTicks = id.equals(this.makeWayBlocker) ? this.makeWayTicks + 1 : 1;
        this.makeWayBlocker = id;
        boolean leader = group.isLeader(this.dinosaur.getUUID());
        int askAfter = leader ? LEADER_BLOCKED_TICKS : MAKE_WAY_ASK_TICKS;
        if (this.makeWayTicks < askAfter) {
            return;
        }
        this.makeWayTicks = 0;
        Dinosaur member = GroupManager.resolve(level, id);
        if (member != null && member.getMoveControl() instanceof HerdMoveControl control) {
            boolean tight = this.tight.tightGround() || bodies.tight(blocker);
            double clear =
                    HerdSpacing.hardMinimum(
                                    this.dinosaur.spacingWidth(),
                                    member.spacingWidth(),
                                    false,
                                    tight)
                            + SIDE_STEP_MARGIN;
            boolean stepped =
                    control.askToMakeWay(
                            level.getGameTime(),
                            this.dinosaur.getX(),
                            this.dinosaur.getZ(),
                            dirX,
                            dirZ,
                            clear,
                            leader);
            long now = level.getGameTime();
            if (group.debugVisuals()
                    && (this.makeWayLogTick == DinoGroup.UNSET
                            || now - this.makeWayLogTick >= MAKE_WAY_LOG_MIN_TICKS)) {
                // P13a item 8: make-way asks while the herd's debug visuals are on, at most one
                // line per interval.
                this.makeWayLogTick = now;
                Constants.LOG.info(
                        "[herd debug] make-way ask: {} {} asks {}: {}",
                        leader ? "leader" : "member",
                        this.dinosaur.getUUID(),
                        id,
                        stepped
                                ? "steps aside"
                                : "refused (lying down, cooldown, own path or no room)");
            }
        }
    }
}
