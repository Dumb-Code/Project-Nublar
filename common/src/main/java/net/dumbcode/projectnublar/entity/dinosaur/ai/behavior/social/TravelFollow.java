package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.Arrays;
import java.util.UUID;
import java.util.function.DoublePredicate;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchControl;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * How a follower travels (spec "Following", F2.2): it steers to a look-ahead point on the leader's
 * trail, moved out by its lane, at a speed from the arc gap to its own slot ({@link TravelOrder}).
 *
 * <ul>
 *   <li>Ahead of its slot it waits in place, and steps out of the leader's line first ({@link
 *       #makeWay}).
 *   <li>Far beside the trail it asks for a path to its place on the trail and steers there.
 *   <li>Stuck, it asks for a path to the trail point {@link #FALLBACK_AHEAD} ahead, in its own
 *       lane.
 *   <li>Before and in a place where only one can pass, the one that is nearest to it goes first
 *       ({@link #waitsInFile}), so a herd does not block its own way.
 *   <li>While its slot lies behind the end of the trail, it follows the mates that it sees ahead
 *       ({@link #followMates}), so nobody stands because the trail is too short for its place.
 *   <li>When mates in between keep it away from its slot, it changes slots with one of them ({@link
 *       HoleWatch}), so the herd does not walk with a hole.
 *   <li>At the end of a journey it goes straight to its slot, also from ahead or from beside it.
 * </ul>
 *
 * <p>One per follower.
 */
final class TravelFollow implements FollowFormation.Follower {
    /**
     * Spec "Joining": a follower farther than this from the trail asks for a fallback path to its
     * projection.
     */
    static final double JOIN_PATH_DISTANCE = 12D;

    /** The projection searches the trail this far either side of last tick's arc. */
    static final double PROJECT_WINDOW = 12D;

    /**
     * Spec "Fallback goal": the trail point this far ahead of the follower's projection (the leader
     * stood there).
     */
    static final double FALLBACK_AHEAD = 8D;

    /**
     * While a member goes 8 blocks on a path, at 0.198 blocks per tick, the leader walks 3.6: a
     * goal so far past the slot is at the slot when the member comes there.
     */
    private static final double SLOT_MOVES_ON = 4D;

    /** A member with no slot on the trail follows the mates that it sees within this distance. */
    static final double MATE_RANGE = 16D;

    /** What a mate of another band counts, against 1 for one of the own band. */
    static final double OTHER_BAND_WEIGHT = 0.35D;

    /**
     * Review Focus 7: a follower this far ahead of the leader at most checks whether it stands in
     * its line.
     */
    private static final double MAKE_WAY_RANGE = 16D;

    /**
     * It steps out until it is the standing personal space (the hard minimum once it is up) plus
     * this margin beside the leader's line toward the journey target.
     */
    private static final double MAKE_WAY_MARGIN = 0.5D;

    /**
     * A band lead that made no progress for this many ticks leads no more: its band goes on without
     * it.
     */
    private static final int LEAD_STUCK_TICKS = 100;

    /** A member looks this often for a mate to change slots with. */
    private static final int CHANGE_LOOK_TICKS = 10;

    /** A test of {@link MateView} whether a mate takes a place from an animal. */
    @FunctionalInterface
    private interface PlaceTest {
        boolean test(
                LevelBodies.Body self,
                LevelBodies.Body mate,
                double x,
                double z,
                double dirX,
                double dirZ);
    }

    /** What the follower walks to. Its progress to one says nothing of its progress to another. */
    private enum Aim {
        SLOT,
        SLOT_AT_THE_END,
        TRAIL,
        BANK,
        MATES,
        TAIL
    }

    private final FollowFormation.Headway headway;
    private Aim aim = Aim.SLOT;

    /** Its place in the travel order in this tick ({@link #noteRank}). */
    private int rank;

    /** Last tick's arc on the trail, the hint for the next projection; NaN on entering. */
    private double lastArc = Double.NaN;

    /**
     * Set once the member has checked whether it stands in the leader's line at a journey start.
     */
    private boolean madeWay;

    /** The journey limits of the navigation are those of a fallback path of this follower. */
    private boolean hasLimits;

    /**
     * The way that it has come toward the points to which it steered, in blocks: its progress to
     * the slot. The arc alone would call a member stuck that walks sideways into the file.
     */
    private double way;

    private double lastX = Double.NaN;
    private double lastZ = Double.NaN;

    /** How long it has got no farther before a narrow place. */
    private final FileWait fileWait = new FileWait();

    /** How long mates have kept it away from its slot on the way. */
    private final HoleWatch hole = new HoleWatch();

    /** The game time of its last look at that. */
    private long lastHoleLook = DinoGroup.UNSET;

    /** For whom it waits in single file. */
    private final TravelOrder.Turn turn = new TravelOrder.Turn();

    /**
     * The mate with which it changes places in this tick, or null: in single file the first of
     * those that are ahead of it and come after it in the order.
     */
    private @Nullable UUID front;

    /** The mate ahead for which it waits in this tick and for which it closes every way. */
    private LevelBodies.@Nullable Body blocked;

    /** What {@link #isFree} found. */
    private boolean isPlaceFree;

    private double frontPlace;

    /** The mates in view: their offsets and weights. Kept from tick to tick. */
    private double[] mateOffsets = new double[0];

    private double[] mateWeights = new double[0];
    private int mateCount;
    private double nearestMate;
    private final MateView.Progress towardMates = new MateView.Progress();
    private final double[] meanOffset = new double[2];

    TravelFollow() {
        this(new FollowFormation.Headway());
    }

    /** Makes one that gets on with this headway, for unit tests. */
    TravelFollow(FollowFormation.Headway headway) {
        this.headway = headway;
    }

    @Override
    public FollowFormation.Headway headway() {
        return this.headway;
    }

    @Override
    public void enter(Dinosaur animal, DinoGroup group, long now) {
        // The wedge re-forms from where this member is.
        this.aim = Aim.SLOT;
        this.lastArc = Double.NaN;
        this.madeWay = false;
        this.turn.clear();
        this.hole.reset();
        this.lastX = Double.NaN;
        this.clearLimits(animal);
    }

    /**
     * Whether a band can go behind this lead animal: it follows, on its own feet or on a fallback
     * path of the herd, and it gets on. One that left for a need, rests or is stuck does not hold
     * its band.
     */
    static boolean walksAlong(Dinosaur animal) {
        HerdMoveControl control = FollowFormation.control(animal);
        return control != null
                && FollowFormation.canFollow(animal)
                && (control.ghosting()
                        || !BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET))
                && animal.level().getGameTime() - control.lastProgressTick() <= LEAD_STUCK_TICKS;
    }

    @Override
    public void tick(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            Dinosaur leader,
            HerdMoveControl control,
            long now) {
        if (group.state() == HerdState.TRAVEL) {
            group.refreshLayout(level);
        }
        LeaderTrail trail = group.trail();
        double slot = group.targetArcOf(animal.getUUID());
        if (Double.isNaN(slot) || trail.size() == 0) {
            // The leader has not recorded its first point yet.
            control.stopSteering();
            this.headway.rest(control, Double.NaN, now);
            return;
        }
        this.noteRank(
                group.rank(animal.getUUID()), group.journey().closesUp(animal.getUUID()), now);
        double arc = this.placeOnTrail(animal, trail);
        control.setSwimAllowed(HerdLeading.mayEnterWater(animal, trail, arc));
        double ahead = arc + TravelOrder.SLOT_ROOM_AHEAD;
        control.setInFile(TravelOrder.isSingleFile(trail, arc, ahead, animal.spacingWidth()));
        if (this.leaveWater(level, animal, group, control, arc, now)) {
            return;
        }
        double shore =
                group.journey().goesAshore(animal.getUUID())
                        ? HerdLeading.shoreFor(animal, trail, slot)
                        : Double.NaN;
        if (!Double.isNaN(shore)) {
            // Its slot lies in or behind the water: the far bank is as near as it can come.
            this.walkToSlot(level, animal, group, leader, control, shore, arc, now);
            return;
        }
        if (slot < trail.tailArc()) {
            this.walkWithNoSlot(level, animal, group, leader, control, slot, arc, now);
        } else if (!this.closeUp(level, animal, group, control, slot, arc, now)) {
            // It can have changed slots with a mate in this tick.
            double ownSlot = group.targetArcOf(animal.getUUID());
            this.walkToSlot(level, animal, group, leader, control, ownSlot, arc, now);
        }
    }

    /**
     * Notes the place in the travel order. Another place is another slot, also when a mate changed
     * with this member. While the herd closes up a path leads to the slot itself, so one that is
     * asked to the old slot is given up. On the way it leads to a place of the trail and stays.
     *
     * @param closesUp whether the member goes to its slot at the end of a journey
     */
    void noteRank(int newRank, boolean closesUp, long now) {
        if (closesUp && newRank != this.rank) {
            this.headway.restart(now);
        }
        this.rank = newRank;
    }

    /**
     * The arc of the animal on the trail, below the tail behind it. It is looked for round the last
     * one; an animal that is far from the trail there looks at the whole trail.
     */
    private double placeOnTrail(Dinosaur animal, LeaderTrail trail) {
        double x = animal.getX();
        double z = animal.getZ();
        double arc = trail.placeOf(x, z, this.lastArc, PROJECT_WINDOW);
        if (!Double.isNaN(this.lastArc)
                && this.distanceToTrail(animal, trail, arc) > JOIN_PATH_DISTANCE) {
            arc = trail.placeOf(x, z, Double.NaN, PROJECT_WINDOW);
        }
        this.lastArc = arc;
        return arc;
    }

    private double distanceToTrail(Dinosaur animal, LeaderTrail trail, double arc) {
        LeaderTrail.TrailPoint point = trail.pointAt(arc);
        return FollowFormation.horizontalDistance(animal, point.x(), point.z());
    }

    /** Changes what the follower walks to; what it asked for the old aim is given up. */
    private void aimAt(Aim newAim, long now) {
        if (this.aim != newAim) {
            this.aim = newAim;
            this.towardMates.restart();
            this.headway.restart(now);
        }
    }

    /**
     * A swimmer whose leader came out of the water near by goes out there too, wherever its slot is
     * ({@link HerdLeading#wayOut}). It asks for the path at once: only a path climbs a bank, and
     * the mates behind it wait in the water as long as it does.
     *
     * @return whether it does so in this tick
     */
    private boolean leaveWater(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            HerdMoveControl control,
            double arc,
            long now) {
        double wayOut = HerdLeading.wayOut(animal, group.trail(), arc);
        if (Double.isNaN(wayOut)) {
            return false;
        }
        this.aimAt(Aim.BANK, now);
        double lane = group.laneOffsetOf(animal.getUUID());
        TravelOrder.Target target = TravelOrder.follow(group.trail(), arc, wayOut, lane);
        control.steerTo(target.x(), target.z(), TravelOrder.CATCH_UP_SPEED);
        // One that gets no path and no farther counts as stuck, so it does not hold its band.
        this.headway.isStuck(animal, control, arc, now);
        if (this.headway.isAsking() || this.headway.mayAsk(now)) {
            this.askPathOnTrail(level, animal, group, control, wayOut, now);
        }
        return true;
    }

    // On the way to the slot.

    private void walkToSlot(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            Dinosaur leader,
            HerdMoveControl control,
            double slot,
            double arc,
            long now) {
        LeaderTrail trail = group.trail();
        double lane = group.laneOffsetOf(animal.getUUID());
        TravelOrder.Target target = TravelOrder.follow(trail, arc, slot, lane);
        this.measureWay(animal, target.x(), target.z());
        if (target.speed() <= 0D) {
            this.waitForSlot(animal, group, leader, control, target, now);
            return;
        }
        if (this.distanceToTrail(animal, trail, arc) > JOIN_PATH_DISTANCE) {
            this.walkToTrail(level, animal, group, control, arc, now);
            return;
        }
        this.aimAt(Aim.SLOT, now);
        if (this.waitsInFile(level, animal, group, control, arc)) {
            if (this.blocked != null) {
                double mateX = this.blocked.x();
                target =
                        TravelOrder.stepBack(
                                animal.getX(), target.y(), animal.getZ(), mateX, this.blocked.z());
                control.stepBackTo(target.x(), target.z(), target.speed());
            } else {
                control.steerTo(target.x(), target.z(), 0D);
            }
            this.headway.rest(control, Double.NaN, now);
            return;
        }
        if (GapTurns.isPassing(level, group) || GapTurns.isLeaderWaiting(level, leader, group)) {
            this.hole.reset();
        } else {
            this.closeHole(level, animal, group, control, slot, arc, now);
        }
        control.steerTo(target.x(), target.z(), target.speed());
        if (group.rank(animal.getUUID()) != this.rank) {
            // It changed places in this tick: a path now would go by the slot that it gave away.
            return;
        }
        // P13a: a paused journey (the leader rests) counts as a standing leader; the straggler wait
        // no longer stops the leader (a slow walk, ruling 3a).
        boolean leaderStands = group.journey().leaderStands();
        // A real block stop (blocks or guard walls counted), not a yield to members that outlasted
        // ContextSteering.MAX_WAIT_TICKS while the leader stands: the leader's pause and settle are
        // longer than that time-out, and the fallback goal ahead is the leader's own position for a
        // front row.
        boolean blockStop =
                control.blockedTicks() >= FollowFormation.BLOCKED_FALLBACK_TICKS
                        && !(leaderStands && control.yieldTimedOut());
        if (TravelOrder.easesIn(slot, arc, leaderStands) && !blockStop) {
            // Easing into the slot, also while the leader stands for the herd: too little arc is
            // left to show progress, and the spec says a waiting leader is not stuck. Keep easing
            // in; no stuck window, or the fallback goal ahead would send a front-row member into
            // the
            // leader's feet. A member pressing into blocks all the while is still stuck (lead
            // decision 14), as is one stopped behind members longer than the time-out while the
            // leader walks: they fall through.
            this.headway.rest(control, Double.NaN, now);
            return;
        }
        boolean isWaiting = waitsOnPurpose(level, animal, group, control);
        boolean waitsTooLong =
                control.isInFile()
                        && this.fileWait.isTooLong(
                                arc, isHeldOnPurpose(control), this.headway.mayAsk(now), now);
        if (this.headway.wantsPath(animal, control, this.way, isWaiting, now) || waitsTooLong) {
            double farthest = leaderStands ? slot : slot + SLOT_MOVES_ON;
            double width = animal.spacingWidth();
            double goalArc = Double.NaN;
            if (!this.headway.isAsking()) {
                DoublePredicate isFree = place -> this.isFreeOfMates(level, animal, group, place);
                if (closesUpNow(animal, group)) {
                    DoublePredicate isClear =
                            place -> this.isClearOfMates(level, animal, group, place);
                    goalArc = TravelOrder.arcAtTheEnd(trail, arc, slot, width, isFree, isClear);
                } else {
                    goalArc = TravelOrder.fallbackArc(trail, arc, farthest, width, isFree);
                }
                double ahead = Math.min(arc + FALLBACK_AHEAD, farthest);
                if (Double.isNaN(goalArc)
                        && (blockStop && !control.yieldTimedOut() || waitsTooLong)
                        && isFree.test(ahead)) {
                    // Blocks stop it and no mate, or it waited too long: it needs a way also where
                    // only one fits.
                    goalArc = ahead;
                }
            }
            this.askPathOnTrail(level, animal, group, control, goalArc, now);
        }
    }

    /** Whether it stands with no mate in its way: another herd has the turn at the gap ahead. */
    private static boolean isHeldOnPurpose(HerdMoveControl control) {
        return control.isWaiting() && control.yieldBlocker() == null;
    }

    private void measureWay(Dinosaur animal, double targetX, double targetZ) {
        double x = animal.getX();
        double z = animal.getZ();
        if (!Double.isNaN(this.lastX)) {
            this.way +=
                    Math.hypot(targetX - this.lastX, targetZ - this.lastZ)
                            - Math.hypot(targetX - x, targetZ - z);
        }
        this.lastX = x;
        this.lastZ = z;
    }

    /**
     * Point 7 of the herd model: the body behind does the waiting for the body in front. In open
     * ground the steering sees to it. Before a gap many members that are late want to pass at once,
     * and each would wait for the others there. So the one with the shortest way to the gap goes,
     * and the next one when that is a tight row step ahead. A mate that does not get on holds it no
     * longer than one that blocks the steering.
     *
     * <p>Nobody can overtake there. A member whose place in the order comes before that of a mate
     * ahead of it changes places with it, or the mate would stand in its way until its own slot
     * comes up.
     */
    private boolean waitsInFile(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            HerdMoveControl control,
            double arc) {
        LeaderTrail trail = group.trail();
        this.front = null;
        this.blocked = null;
        this.turn.look();
        if (!control.isInFile()) {
            this.turn.clear();
        } else {
            double width = animal.spacingWidth();
            // As far as from one side of a row of three to the other.
            double range = 2 * TravelOrder.openSpacing(HerdSpacing.personalSpace(width, width));
            double place = TravelOrder.placeInFile(trail, animal.getX(), animal.getZ(), arc);
            this.frontPlace = place + TravelOrder.CLEARLY_AHEAD;
            LevelBodies.of(level)
                    .forEachNear(
                            animal.getX(),
                            animal.getZ(),
                            range,
                            body -> {
                                if (body.herd() == group
                                        && body.entityId() != animal.getId()
                                        && !body.resting()
                                        && !body.onFallbackPath()) {
                                    this.lookInFile(animal, group, body, arc, place, range);
                                }
                            });
        }
        if (this.front != null) {
            group.changePlaces(animal.getUUID(), this.front);
        }
        return this.turn.waits(ContextSteering.MAX_WAIT_TICKS);
    }

    /** Whether a mate stands because this animal closes every way for it. */
    private static boolean isHeldBy(Dinosaur animal, LevelBodies.Body mate) {
        return animal.level().getEntity(mate.entityId()) instanceof Dinosaur other
                && FollowFormation.control(other) instanceof HerdMoveControl control
                && animal.getUUID().equals(control.yieldBlocker());
    }

    /** One mate near the animal, in single file. */
    private void lookInFile(
            Dinosaur animal,
            DinoGroup group,
            LevelBodies.Body mate,
            double arc,
            double place,
            double range) {
        LeaderTrail trail = group.trail();
        double mateArc = trail.placeOf(mate.x(), mate.z(), arc, range);
        double matePlace = TravelOrder.placeInFile(trail, mate.x(), mate.z(), mateArc);
        double slot = group.targetArcOf(mate.id());
        int rank = group.rank(animal.getUUID());
        int mateRank = group.rank(mate.id());
        // A mate that is out of the narrow part walks to its lane, so its place in the file does
        // not get on. It is no reason to stand in the exit.
        double ahead = mateArc + TravelOrder.LOOK_AHEAD + TravelOrder.ROOM_AHEAD;
        boolean isMateGoing =
                TravelOrder.followSpeed(slot - mateArc) > 0D
                        && TravelOrder.isSingleFile(trail, mateArc, ahead, animal.spacingWidth());
        if (TravelOrder.waitsInFile(
                place,
                rank,
                matePlace,
                mateRank,
                isMateGoing,
                group.tightPitchOf(mate.id(), animal.getUUID()))) {
            this.turn.see(mate.id(), mateRank);
            if (isHeldBy(animal, mate)) {
                if (matePlace > place) {
                    this.blocked = mate;
                } else if (this.front == null) {
                    // It is behind and cannot get on because of this animal, so this one goes
                    // first.
                    this.front = mate.id();
                }
            }
        }
        if (mateRank > rank && !Double.isNaN(slot) && matePlace > this.frontPlace) {
            this.frontPlace = matePlace;
            this.front = mate.id();
        }
    }

    /** The animal is ahead of its slot: it stands until the slot has come up to it. */
    private void waitForSlot(
            Dinosaur animal,
            DinoGroup group,
            Dinosaur leader,
            HerdMoveControl control,
            TravelOrder.Target target,
            long now) {
        this.makeWay(animal, group, leader, control);
        control.steerTo(target.x(), target.z(), 0D);
        this.headway.rest(control, Double.NaN, now);
    }

    /**
     * Spec "Joining": from far beside the trail the member goes to its place on it. It asks for a
     * path at once, and steers there until it holds it.
     */
    private void walkToTrail(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            HerdMoveControl control,
            double arc,
            long now) {
        this.aimAt(Aim.TRAIL, now);
        LeaderTrail.TrailPoint point = group.trail().pointAt(arc);
        control.steerTo(point.x(), point.z(), TravelOrder.CATCH_UP_SPEED);
        if (this.headway.isAsking() || this.headway.mayAsk(now)) {
            this.askPathFrom(level, animal, group, control, arc, now);
        }
        control.markProgress(now);
    }

    /**
     * D478: when the journey ends, a member has arrived only at its slot. One that stands ahead of
     * its slot or beside its lane goes straight to it; from far behind it comes along the trail
     * ({@link TravelOrder#goesStraightToSlot}).
     *
     * @return whether it does so in this tick
     */
    private boolean closeUp(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            HerdMoveControl control,
            double slot,
            double arc,
            long now) {
        if (!group.journey().closesUp(animal.getUUID())) {
            return false;
        }
        double ownSlot = slot;
        double away = group.blocksFromSlot(animal);
        if (!TravelOrder.goesStraightToSlot(ownSlot, arc, away)) {
            return false;
        }
        if ((now + animal.getId()) % CHANGE_LOOK_TICKS == 0
                && this.changeSlotsAtTheEnd(level, animal, group, away, now)) {
            // From this tick on it goes to its new slot.
            ownSlot = group.targetArcOf(animal.getUUID());
            away = group.blocksFromSlot(animal);
            if (!TravelOrder.goesStraightToSlot(ownSlot, arc, away)) {
                return false;
            }
        }
        this.aimAt(Aim.SLOT_AT_THE_END, now);
        double lane = group.laneOffsetOf(animal.getUUID());
        TravelOrder.Target place = TravelOrder.slot(group.trail(), ownSlot, lane);
        double speed = TravelOrder.followSpeed(away - JourneyPolicy.ARRIVED_BLOCKS);
        control.steerTo(place.x(), place.z(), speed);
        if (away <= FollowFormation.FALLBACK_CLOSE_ENOUGH) {
            // As near as a path would bring it: mates that stand there hold it, and it is not
            // stuck.
            this.headway.rest(control, Double.NaN, now);
        } else if (this.headway.wantsPath(
                animal, control, -away, waitsOnPurpose(level, animal, group, control), now)) {
            this.askPathOnTrail(level, animal, group, control, ownSlot, now);
        }
        return true;
    }

    /**
     * Changes slots with a mate when the ways of both together get shorter, so nobody has to cross
     * the way of the other.
     *
     * @return whether it has another slot now
     */
    private boolean changeSlotsAtTheEnd(
            ServerLevel level, Dinosaur animal, DinoGroup group, double away, long now) {
        long settled = group.journey().settledTicks(now);
        this.changeSlots(
                level,
                animal,
                group,
                away,
                // A mate on a path of its own goes to its slot, and would still go there
                // afterwards.
                (mate, mateAway, toMateSlot, mateToSlot) ->
                        !mate.onFallbackPath()
                                && TravelOrder.shouldChangeSlots(
                                        away, mateAway, toMateSlot, mateToSlot)
                                && TravelOrder.mayChangeSlots(
                                        away, mateAway, toMateSlot, mateToSlot, settled));
        int newRank = group.rank(animal.getUUID());
        boolean isChanged = newRank != this.rank;
        this.noteRank(newRank, true, now);
        return isChanged;
    }

    /** {@link TravelOrder#waitsOnPurpose} for the mate to which the member yields in this tick. */
    private static boolean waitsOnPurpose(
            ServerLevel level, Dinosaur animal, DinoGroup group, HerdMoveControl control) {
        if (!control.isWaiting()) {
            return false;
        }
        UUID id = control.yieldBlocker();
        LevelBodies.Body mate = id == null ? null : LevelBodies.of(level).bodyOf(id);
        if (mate == null || mate.herd() != group) {
            return true;
        }
        double mateFromSlot = group.isLeader(id) ? 0 : group.blocksFromSlot(id, mate.x(), mate.z());
        return TravelOrder.waitsOnPurpose(closesUpNow(animal, group), mateFromSlot);
    }

    /**
     * On the way in open ground: a member that mates have kept away from its slot for some time
     * changes slots with one of them ({@link TravelOrder#closesHole}). Not where the order must
     * stay: in single file and before it, and while the leader stands. {@link #walkToSlot} does not
     * ask while the herd takes its turn at a gap.
     */
    private void closeHole(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            HerdMoveControl control,
            double slot,
            double arc,
            long now) {
        if (now != this.lastHoleLook + 1) {
            // It drank, or it was on a path: the time of the walk before does not count.
            this.hole.reset();
        }
        this.lastHoleLook = now;
        if (control.isInFile() || control.ghosting() || group.journey().leaderStands()) {
            this.hole.reset();
            return;
        }
        double away = group.blocksFromSlot(animal);
        boolean isKeptAway = this.hole.update(away, group.rank(animal.getUUID()));
        if (!isKeptAway || (now + animal.getId()) % CHANGE_LOOK_TICKS != 0) {
            return;
        }
        double nearest = Math.min(arc, slot);
        double farthest = Math.max(arc, slot) + TravelOrder.ROOM_AHEAD;
        if (group.leadsBand(animal.getUUID())
                || TravelOrder.isSingleFile(
                        group.trail(), nearest, farthest, animal.spacingWidth())) {
            return;
        }
        this.changeSlots(
                level,
                animal,
                group,
                away,
                (mate, mateAway, toMateSlot, mateToSlot) ->
                        TravelOrder.closesHole(away, mateAway, toMateSlot, mateToSlot)
                                && mayGoAhead(level, animal, group, mate));
    }

    /** Whether a mate on the way can take the slot of an animal: it walks freely in its band. */
    private static boolean mayGoAhead(
            ServerLevel level, Dinosaur animal, DinoGroup group, LevelBodies.Body mate) {
        return group.isSameBand(animal.getUUID(), mate.id())
                && !group.leadsBand(mate.id())
                && !mate.resting()
                && !mate.onFallbackPath()
                && level.getEntity(mate.entityId()) instanceof Dinosaur other
                && FollowFormation.control(other) instanceof HerdMoveControl control
                && !control.isInFile();
    }

    /** A test whether an animal should change slots with a mate. */
    @FunctionalInterface
    private interface ChangeTest {
        boolean test(LevelBodies.Body mate, double mateAway, double toMateSlot, double mateToSlot);
    }

    /** Changes slots with the first mate near by that passes a test. */
    private void changeSlots(
            ServerLevel level, Dinosaur animal, DinoGroup group, double away, ChangeTest test) {
        UUID own = animal.getUUID();
        double width = animal.spacingWidth();
        double range = 2 * TravelOrder.openSpacing(HerdSpacing.personalSpace(width, width));
        this.front = null;
        LevelBodies.of(level)
                .forEachNear(
                        animal.getX(),
                        animal.getZ(),
                        range,
                        mate -> {
                            UUID id = mate.id();
                            if (this.front == null
                                    && mate.herd() == group
                                    && !id.equals(own)
                                    && test.test(
                                            mate,
                                            group.blocksFromSlot(id, mate.x(), mate.z()),
                                            group.blocksFromSlot(id, animal.getX(), animal.getZ()),
                                            group.blocksFromSlot(own, mate.x(), mate.z()))) {
                                this.front = id;
                            }
                        });
        if (this.front != null) {
            group.changePlaces(own, this.front);
            Dinosaur mate = GroupManager.resolve(level, this.front);
            if (mate != null
                    && FollowFormation.control(mate) instanceof HerdMoveControl mateControl) {
                mateControl.endMakingWay(group);
            }
        }
    }

    // With no slot on the trail.

    /**
     * The slot lies behind the end of the trail. An animal that is ahead of it waits, as at the
     * start of each journey, while the trail is still short. One that is behind it goes on.
     */
    private void walkWithNoSlot(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            Dinosaur leader,
            HerdMoveControl control,
            double slot,
            double arc,
            long now) {
        LeaderTrail trail = group.trail();
        if (group.journey().closesUp(animal.getUUID()) && !HerdLeading.hasArrived(animal, group)) {
            // The way was shorter than the herd. From far off the member comes to the others first.
            this.walkToTrail(level, animal, group, control, trail.tailArc(), now);
            return;
        }
        boolean isTrailMovingOn = trail.tailArc() > 0D;
        boolean isAhead = slot - arc <= TravelOrder.AHEAD_GAP;
        if (isAhead
                && !(isTrailMovingOn
                        && this.distanceToTrail(animal, trail, arc) > JOIN_PATH_DISTANCE)) {
            TravelOrder.Target target = TravelOrder.follow(trail, arc, slot, 0D);
            this.waitForSlot(animal, group, leader, control, target, now);
            return;
        }
        this.followMates(level, animal, group, control, now);
    }

    /**
     * Point 7 of the herd model: the member steers to the weighted mean place of the mates that it
     * sees, at the catch-up pace. It gets on when it comes nearer to one of them or goes its way
     * toward them ({@link MateView.Progress}); as near as a row is to the next one, it walks in
     * company and has nothing to catch up. With no mate in view it goes to the tail of the trail.
     */
    private void followMates(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            HerdMoveControl control,
            long now) {
        this.lookAtMates(level, animal, group);
        if (!MateView.meanOffset(
                this.mateOffsets, this.mateWeights, this.mateCount, this.meanOffset)) {
            this.walkToTail(level, animal, group, control, now);
            return;
        }
        this.aimAt(Aim.MATES, now);
        double x = animal.getX() + this.meanOffset[0];
        double z = animal.getZ() + this.meanOffset[1];
        control.steerTo(x, z, TravelOrder.CATCH_UP_SPEED);
        this.measureWay(animal, x, z);
        double gained = this.towardMates.update(this.way, this.nearestMate);
        double company = group.pitchOf(animal.getUUID()) + ProgressMonitor.MIN_PROGRESS;
        if (this.nearestMate <= company
                && control.blockedTicks() < FollowFormation.BLOCKED_FALLBACK_TICKS) {
            this.headway.rest(control, Double.NaN, now);
        } else if (this.headway.wantsPath(animal, control, gained, now)) {
            this.askPathFrom(level, animal, group, control, group.trail().tailArc(), now);
        }
    }

    /** Notes the offsets and the weights of the herd mates in view, and the nearest of them. */
    private void lookAtMates(ServerLevel level, Dinosaur animal, DinoGroup group) {
        double yaw = Math.toRadians(animal.getYRot());
        double headingX = -Math.sin(yaw);
        double headingZ = Math.cos(yaw);
        this.mateCount = 0;
        this.nearestMate = Double.POSITIVE_INFINITY;
        LevelBodies.of(level)
                .forEachNear(
                        animal.getX(),
                        animal.getZ(),
                        MATE_RANGE,
                        body -> {
                            double x = body.x() - animal.getX();
                            double z = body.z() - animal.getZ();
                            if (body.herd() == group
                                    && body.entityId() != animal.getId()
                                    && MateView.sees(headingX, headingZ, x, z)) {
                                boolean isOwnBand = group.isSameBand(animal.getUUID(), body.id());
                                this.noteMate(x, z, isOwnBand ? 1D : OTHER_BAND_WEIGHT);
                            }
                        });
    }

    private void noteMate(double x, double z, double weight) {
        if (this.mateCount == this.mateWeights.length) {
            int more = Math.max(8, 2 * this.mateCount);
            this.mateWeights = Arrays.copyOf(this.mateWeights, more);
            this.mateOffsets = Arrays.copyOf(this.mateOffsets, 2 * more);
        }
        this.mateOffsets[2 * this.mateCount] = x;
        this.mateOffsets[2 * this.mateCount + 1] = z;
        this.mateWeights[this.mateCount] = weight;
        this.mateCount++;
        this.nearestMate = Math.min(this.nearestMate, Math.hypot(x, z));
    }

    /** With nobody in view, a path to the end of the trail brings the member back to the herd. */
    private void walkToTail(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            HerdMoveControl control,
            long now) {
        this.aimAt(Aim.TAIL, now);
        LeaderTrail trail = group.trail();
        LeaderTrail.TrailPoint tail = trail.pointAt(trail.tailArc());
        control.steerTo(tail.x(), tail.z(), TravelOrder.CATCH_UP_SPEED);
        double distance = FollowFormation.horizontalDistance(animal, tail.x(), tail.z());
        if (distance <= FollowFormation.FALLBACK_MIN_DISTANCE) {
            this.headway.giveUpAsk();
        } else if (this.headway.isAsking() || this.headway.mayAsk(now)) {
            this.askPathFrom(level, animal, group, control, trail.tailArc(), now);
        }
        control.markProgress(now);
    }

    // The fallback path.

    /** Asks for a path to the trail at an arc, or a little farther on when a mate stands there. */
    private void askPathFrom(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            HerdMoveControl control,
            double arc,
            long now) {
        double goalArc = Double.NaN;
        if (!this.headway.isAsking()) {
            DoublePredicate isFree = place -> this.isFreeOfMates(level, animal, group, place);
            goalArc = TravelOrder.firstFreeArc(group.trail(), arc, FALLBACK_AHEAD, isFree);
        }
        this.askPathOnTrail(level, animal, group, control, goalArc, now);
    }

    /**
     * Whether no mate stands in the member's lane at an arc. On its path a member goes through its
     * mates, so a path that ends in a mate leaves the two inside each other.
     */
    private boolean isFreeOfMates(ServerLevel level, Dinosaur animal, DinoGroup group, double arc) {
        return this.isFree(level, animal, group, arc, MateView::isTaken);
    }

    /**
     * Whether the member goes to its slot while the herd closes up behind its standing leader. Not
     * a member that is still late when the herd grazes: the mates leave their slots then.
     */
    private static boolean closesUpNow(Dinosaur animal, DinoGroup group) {
        return group.journey().leaderStands() && group.journey().closesUp(animal.getUUID());
    }

    /** Whether no mate stands in the member's lane at an arc; one may be too near to it. */
    private boolean isClearOfMates(
            ServerLevel level, Dinosaur animal, DinoGroup group, double arc) {
        return this.isFree(level, animal, group, arc, MateView::standsIn);
    }

    private boolean isFree(
            ServerLevel level, Dinosaur animal, DinoGroup group, double arc, PlaceTest isTaken) {
        LeaderTrail.TrailPoint point = group.trail().pointAt(arc);
        TravelOrder.Target place =
                TravelOrder.inLane(group.trail(), arc, group.laneOffsetOf(animal.getUUID()));
        LevelBodies.Body self = LevelBodies.bodyOf(animal, group);
        this.isPlaceFree = true;
        LevelBodies.of(level)
                .forEachNear(
                        place.x(),
                        place.z(),
                        MATE_RANGE,
                        mate -> {
                            if (mate.herd() == group
                                    && mate.entityId() != animal.getId()
                                    && isTaken.test(
                                            self,
                                            mate,
                                            place.x(),
                                            place.z(),
                                            point.dirX(),
                                            point.dirZ())) {
                                this.isPlaceFree = false;
                            }
                        });
        return this.isPlaceFree;
    }

    /**
     * Asks for a path to the member's own lane at a place of the trail; a pending ask keeps its
     * goal, and with it its turn in the line. Each ask gets the limits of the herd's journey as
     * they are now: on a roaming journey no fallback path has a jump that a leg of the leader may
     * not have.
     *
     * @param goalArc the place of a new goal; NaN when there is none, and then it steers on
     */
    private void askPathOnTrail(
            ServerLevel level,
            Dinosaur animal,
            DinoGroup group,
            HerdMoveControl control,
            double goalArc,
            long now) {
        if (HerdLeading.leavesWaterAlone(animal)) {
            // Another behaviour asks for its way to a bank.
            this.headway.giveUpAsk();
            return;
        }
        BlockPos goal = this.headway.pendingGoal();
        if (goal == null) {
            if (Double.isNaN(goalArc)) {
                this.headway.findsNoGoal(animal, now);
                return;
            }
            goal = this.goalInLane(level, animal, group, goalArc);
        }
        this.setLimits(animal, group, goal);
        this.headway.ask(animal, control, goal, TravelOrder.CATCH_UP_SPEED, now);
    }

    /**
     * The cell of the member's lane at an arc, held inside the side room there. Where the animal
     * cannot stand in its lane, the trail itself: the leader stood there.
     */
    private BlockPos goalInLane(
            ServerLevel level, Dinosaur animal, DinoGroup group, double goalArc) {
        LeaderTrail trail = group.trail();
        double lane = group.laneOffsetOf(animal.getUUID());
        TravelOrder.Target place = TravelOrder.inLane(trail, goalArc, lane);
        double feetY = group.fit().standY(level, animal, place.x(), place.y(), place.z());
        if (!Double.isNaN(feetY)) {
            return BlockPos.containing(place.x(), feetY, place.z());
        }
        LeaderTrail.TrailPoint point = trail.pointAt(goalArc);
        return BlockPos.containing(point.x(), point.y(), point.z());
    }

    private void setLimits(Dinosaur animal, DinoGroup group, BlockPos goal) {
        SearchControl search = SearchControl.of(animal);
        if (search == null) {
            return;
        }
        if (group.journeyKind() == JourneyPolicy.Kind.ROAM) {
            boolean maySwim = HerdLeading.maySwim(group.trail(), this.lastArc);
            // One that is outside the pen of its herd may jump back in, and none jumps out to its
            // leader.
            double jumpRise =
                    RoomRecords.memberJumpLimit(
                            animal, goal, LeaderJourney.roamJumpLimit(group, goal));
            // The way home has no limit at all.
            double stepRise = Double.isInfinite(jumpRise) ? jumpRise : group.journey().climbLimit();
            search.setJourneyLimits(goal, jumpRise, stepRise, maySwim);
            this.hasLimits = true;
        } else {
            this.clearLimits(animal);
        }
    }

    private void clearLimits(Dinosaur animal) {
        SearchControl search = SearchControl.of(animal);
        if (this.hasLimits && search != null) {
            search.clearJourneyLimits();
        }
        this.hasLimits = false;
    }

    // At the start of a journey.

    /**
     * Review Focus 7: followers whose slot is not on the trail yet stand still, and the leader
     * walks a vanilla path that cannot go round them. So a follower standing ahead of the leader,
     * within {@link #MAKE_WAY_RANGE}, inside the standing hard minimum (tight where either stands
     * in tight ground, {@link HerdSpacing#hardMinimum}) plus {@link #MAKE_WAY_MARGIN} of the
     * leader's line toward the journey target, steps out of that line once, perpendicular to it
     * ({@link HerdMoveControl#requestSideStepOutOf}). The standing minimum, not the resting one:
     * this behaviour runs only while the member is up (a member that sits down or rests is never
     * asked to step aside, playtest 4 fix P12b).
     */
    private void makeWay(
            Dinosaur animal, DinoGroup group, Dinosaur leader, HerdMoveControl control) {
        if (this.madeWay) {
            return;
        }
        this.madeWay = true;
        double dirX = group.journeyX() - leader.getX();
        double dirZ = group.journeyZ() - leader.getZ();
        double length = Math.sqrt(dirX * dirX + dirZ * dirZ);
        if (length < 1.0E-6D) {
            return;
        }
        dirX /= length;
        dirZ /= length;
        double along =
                (animal.getX() - leader.getX()) * dirX + (animal.getZ() - leader.getZ()) * dirZ;
        if (along <= 0D || along > MAKE_WAY_RANGE) {
            return;
        }
        boolean tight = control.tightGround() || HerdSpacing.tightGroundOf(leader);
        double clear =
                HerdSpacing.hardMinimum(leader.spacingWidth(), animal.spacingWidth(), false, tight)
                        + MAKE_WAY_MARGIN;
        control.requestSideStepOutOf(leader.getX(), leader.getZ(), dirX, dirZ, clear);
    }
}
