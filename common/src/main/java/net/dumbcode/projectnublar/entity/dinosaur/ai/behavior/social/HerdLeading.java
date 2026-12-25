package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.Profiler;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * The leader's per-tick part of herd movement (spec "Leader", "Herd area"), called from every dinosaur's
 * server tick; for non-leaders it only settles a change of lead ({@link #settleLeaderChange}) and returns.
 * <ul>
 *   <li><b>TRAVEL</b>: record the trail every block walked, with the leader's jumps and swims, and measure the
 *       side room of each new point with its own box; on a roaming journey ask for the first
 *       leg when the leader's journey-start call ends (fix P10, {@code DinoOneShots}), and for the next
 *       leg each time the walk ends while the leader still gets on (a vanilla walk reaches at most the follow
 *       range and runs 150-249 ticks; legs toward a far target, fix P11, {@link LeaderJourney.LegSearch}); arrival
 *       (within 3 blocks, or the walk ended twice in one place, or no leg is usable, or an urgent trip's walk ended)
 *       holds TRAVEL until the herd has closed up (D478, {@link #closeUp}), then GRAZE and recentre. While the
 *       leader of a roaming journey walks to food or water, eats or drinks, no leg is asked and no path end counts
 *       (D36). After deep water it waits on the far bank until the herd is across (A10, {@link #crossWater}). A pack
 *       ends its journey where it finds what its home area lacked (A15). Roaming
 *       journeys wait for stragglers (a slow walk with the walk target kept, never a stop, P13a ruling 3a; at
 *       most 200 ticks; each follower measured against its own slot, and only followers whose slot is on the
 *       trail count); urgent trips never wait. A roaming journey pauses while the leader is down
 *       ({@link #paused}, P13a): no path end, no leg, no wait; then it walks on to the same target. In the
 *       species' rest hours (its sleep window) the leader lies down, so a journey caught by them pauses until
 *       they end. Each journey end gives one server log line ({@link #logEnd}). A drag journey (below) ends when the leader has stood still
 *       for {@link JourneyPolicy#DRAG_SETTLE_TICKS}, or becomes an ordinary urgent trip when the leader (not
 *       leashed) takes a walk target. A leashed leader turns any journey into a drag (trail and slots kept).</li>
 *   <li><b>GRAZE</b>: a leader that moves out of the herd area with no walk of its own (dragged on a lead,
 *       pushed, knocked back, a short teleport) starts a drag journey at once, so the herd follows its trail
 *       (playtest 2 fix P8c); a walk target the herd did not plan (water, food, a feeder) that leaves the area
 *       starts an urgent journey (decision 16); otherwise recentre after 100 ticks outside the herd area (a
 *       leader standing outside it, or one whose own walk inside the area took it out).</li>
 * </ul>
 */
public final class HerdLeading {

    /** The ticks between two looks at the whole herd: who is across the water, held by a jump, or late. */
    private static final int LOOK_TICKS = 5;
    /** The ticks between two looks for what changes slowly: the jumps of the herd, and what a pack misses. */
    private static final int SLOW_LOOK_TICKS = 20;
    /** The top of a jump lies so far above what the animal jumps over, in blocks ({@code JumpEdge}). */
    private static final double JUMP_CLEARANCE = 0.25D;
    /** A follower may swim from so far before a swim of its leader on the trail, in blocks ... */
    private static final double SWIM_AHEAD = 8D;
    /** ... to so far behind it: until it has climbed out. */
    private static final double SWIM_BEHIND = 3D;

    /** A member that swam so long with its herd takes the nearest bank (start value). In ticks. */
    private static final int LOST_SWIMMER_TICKS = 600;
    /** The leader takes no shorter leg than this many blocks to make room for the herd: it ends one block before. */
    private static final double SHORTEST_LEG = 2D;
    /** A slot nearer than this to the place where the leader came out of the water is no place to stand. */
    private static final double EDGE_BLOCKS = 0.9D;

    private HerdLeading() {
    }

    public static void tick(Dinosaur dinosaur) {
        if (!(dinosaur.level() instanceof ServerLevel level)) {
            return;
        }
        DinoGroup group = GroupManager.groupOf(dinosaur);
        if (group == null) {
            dinosaur.youngGuard().tickAlone(level, dinosaur);
            return;
        }
        followJumps(level, dinosaur, group);
        // A brain this tick may have changed the lead (a join, a challenge): settle it before the leader's
        // graze sees a leftover follower walk as a need outside the area (L2).
        settleLeaderChange(level, group);
        // A leader change ended the journey (any member's tick logs it).
        logEnd(group);
        if (!group.isLeader(dinosaur.getUUID())) {
            replaceFrozenLeader(level, dinosaur, group);
            // Not in a fight: then no rule of the herd holds an animal.
            if (HerdSpacing.applies(dinosaur) && GapTurns.holdsWalk(level, dinosaur)) {
                dinosaur.getMoveControl().setWait();
            }
            return;
        }
        long start = System.nanoTime();
        Profiler.get().push("herdLead");
        long now = level.getGameTime();
        double width = dinosaur.spacingWidth();
        double radius = group.radius(HerdSpacing.personalSpace(width, width), width);
        if (!group.hasCentre()) {
            // At the start, and after a leader change ended a journey: the area forms on the current leader.
            group.recentre(dinosaur.getX(), dinosaur.getY(), dinosaur.getZ());
        }
        // Every leader tick, so the step is always one tick's move (a drag shows in it, P8c).
        double step = group.leaderStep(dinosaur.getX(), dinosaur.getZ(), now);
        if (group.state() == HerdState.TRAVEL) {
            travel(level, dinosaur, group, now);
        } else {
            graze(level, dinosaur, group, radius, step, now);
            followLate(level, group, now);
            if (group.journey().hasGuards() && isDue(dinosaur, now, SLOW_LOOK_TICKS)) {
                // An adult stays with a young that cannot follow until the next journey.
                YoungGuard.look(level, dinosaur, group);
            }
        }
        if (!group.journeyActive()) {
            // A journey that ended outside a pause's end (arrival, drag, leader change): no tired mark stays.
            dropUnusedTiredMarks(level, group);
        }
        Profiler.get().pop();
        HerdTimings.record(now, System.nanoTime() - start);
        logEnd(group);
        // After the timing: the debug particles (lead's toggle) must not count as herd AI cost.
        HerdDebugVisuals.tick(level, dinosaur, group, now);
    }

    /**
     * Land can be loaded and not tick: its animals stand still there, and members nearer to a player go on. A leader
     * there would never end its journey. So the strongest member that ticks takes the lead from it, and the journey
     * ends, as when the leader is not loaded. The old leader stays a member. Any member that ticks looks.
     */
    private static void replaceFrozenLeader(ServerLevel level, Dinosaur member, DinoGroup group) {
        long now = level.getGameTime();
        if (!group.journeyActive() || !isDue(member, now, SLOW_LOOK_TICKS)) {
            return;
        }
        Dinosaur leader = GroupManager.leaderOf(group, level);
        if (leader != null && !ticks(level, leader) && group.journey().leaderStaysFrozen(now)) {
            group.leader(new TickingMembers(level));
        }
    }

    private static boolean ticks(ServerLevel level, Dinosaur animal) {
        return level.isPositionEntityTicking(animal.blockPosition());
    }

    /** The members that can lead a herd on: the land where they are ticks. */
    private record TickingMembers(ServerLevel level) implements DinoGroup.Roster {

        @Override
        public boolean isPresent(UUID member) {
            Dinosaur animal = GroupManager.resolve(this.level, member);
            return animal != null && ticks(this.level, animal);
        }

        @Override
        public float dominance(UUID member) {
            Dinosaur animal = GroupManager.resolve(this.level, member);
            return animal == null ? 0F : Dominance.of(animal);
        }
    }

    /**
     * The way back of a parent to its young: only the leader can need it in a herd, because the other adults go back
     * as guards ({@link YoungGuard#look}).
     */
    private static void followJumps(ServerLevel level, Dinosaur dinosaur, DinoGroup group) {
        if (group.isLeader(dinosaur.getUUID())) {
            dinosaur.youngGuard().tickLeader(level, dinosaur, group);
        } else {
            dinosaur.youngGuard().forgetJump();
        }
    }

    /**
     * Settles a change of lead in the animal's group ({@link #settleLeaderChange(ServerLevel, DinoGroup)}).
     * {@code Dinosaur} calls it before its brain ticks, so no brain runs on a stale walk.
     */
    public static void settleLeaderChange(Dinosaur dinosaur) {
        if (dinosaur.level() instanceof ServerLevel level) {
            DinoGroup group = GroupManager.groupOf(dinosaur);
            if (group != null) {
                settleLeaderChange(level, group);
            }
        }
    }

    /**
     * After a change of lead (playtest 1, L1 and L2), every deposed leader and the new leader drop their walk
     * target and stop their navigation: a deposed leader kept the journey walk, slowed to 0 or 0.3 while it
     * waited for stragglers, for up to 249 ticks; a new leader kept a follower's fallback walk, which could
     * start an urgent trip back to the old trail. A won challenge does this too ({@link ChallengeGroupLeader}).
     * Nothing to do (one check) unless the lead changed. An animal that is not loaded is skipped.
     */
    static void settleLeaderChange(ServerLevel level, DinoGroup group) {
        if (!group.leaderChanged() && group.deposedLeaders().isEmpty()) {
            return;
        }
        // First: the lookup may elect a new leader, which adds to the deposed list.
        Dinosaur leader = group.leaderChanged() ? GroupManager.leaderOf(group, level) : null;
        for (UUID id : group.deposedLeaders()) {
            Dinosaur deposed = GroupManager.resolve(level, id);
            if (deposed != null) {
                dropWalk(deposed);
            }
        }
        if (leader != null) {
            dropWalk(leader);
        }
        group.leaderChangeSettled();
    }

    private static void dropWalk(Dinosaur dinosaur) {
        dinosaur.legSearch().leave(dinosaur);
        BrainUtil.clearMemory(dinosaur, MemoryModuleType.WALK_TARGET);
        dinosaur.getNavigation().stop();
    }

    /** The present followers, nearest to the leader first (spec "Travel order"). */
    static List<UUID> followersByDistance(ServerLevel level, DinoGroup group, Dinosaur leader) {
        HerdBodies bodies = GroupManager.bodiesOf(group, level);
        List<UUID> ids = new ArrayList<>(bodies.count());
        double[] xs = new double[bodies.count()];
        double[] zs = new double[bodies.count()];
        for (int i = 0; i < bodies.count(); i++) {
            if (bodies.id(i).equals(leader.getUUID())) {
                continue;
            }
            xs[ids.size()] = bodies.x(i);
            zs[ids.size()] = bodies.z(i);
            ids.add(bodies.id(i));
        }
        return TravelOrder.byDistance(leader.getX(), leader.getZ(), ids, xs, zs);
    }

    private static void travel(ServerLevel level, Dinosaur leader, DinoGroup group, long now) {
        if (!GapTurns.isLeaderWaiting(level, leader, group)) {
            // Before a gap it steps aside for the other herd: its followers do not come after it.
            recordTrail(level, leader, group);
        }
        group.refreshLayout(level);
        if (isDue(leader, now, SLOW_LOOK_TICKS)) {
            YoungGuard.look(level, leader, group);
        }
        if (group.settling()) {
            closeUp(level, leader, group, now);
            return;
        }
        if (leader.getMoveControl() instanceof HerdMoveControl control && control.isHeldByAnimal()) {
            group.journey().leaderIsHeld(now);
        }
        boolean roams = group.journeyKind() == JourneyPolicy.Kind.ROAM;
        if (!HerdSpacing.applies(leader)) {
            // A fighting leader's walk is the fight's (the chase at its own speed): no re-issue, no arrival by
            // a walk's end and no gathering until spacing applies again. The trail and order above still run.
            leader.legSearch().leave(leader);
            if (roams && !leader.getSpeciesData().group().roamsFreely()) {
                // A15: the hunt of a pack comes first. The herd area moves to the leader, so its chase leads the pack.
                recordEnd(leader, group, JourneyPolicy.End.HUNT, now);
                group.endJourney(leader.getX(), leader.getY(), leader.getZ());
            }
            return;
        }
        if (leader.isLeashed() && !group.dragged()) {
            // P8c fix round 1: the lead decides where a leashed leader goes, so any journey becomes a drag; the
            // trail, order and slots stay. Undo a straggler slow-down first: the walk it slowed is dropped.
            endSlowWalk(leader, group);
            leader.legSearch().leave(leader);
            BrainUtil.clearMemory(leader, MemoryModuleType.WALK_TARGET);
            group.becomeDrag(leader.getX(), leader.getY(), leader.getZ());
        }
        if (group.dragged()) {
            WalkTarget walkTarget = BrainUtil.getMemory(leader, MemoryModuleType.WALK_TARGET);
            if (walkTarget == null || leader.isLeashed()) {
                if (walkTarget != null) {
                    // A leashed leader stays dragged: a need's walk set during the drag would fight the lead.
                    BrainUtil.clearMemory(leader, MemoryModuleType.WALK_TARGET);
                }
                followDrag(level, leader, group);
                return;
            }
            // Free, with a walk of its own (a need): from now on the usual urgent arrival rules.
            Vec3 target = walkTarget.getTarget().currentPosition();
            group.adoptTarget(target.x, target.y, target.z);
            group.journey().setNeed(HerdNeeds.needOfWalk(leader, walkTarget));
        }
        roams = group.journeyKind() == JourneyPolicy.Kind.ROAM;
        if (leader.oneShots().journeyCallWaiting()) {
            // Fix P10: a roaming journey's first walk waits for the leader's call (LeaderJourney.begin); no path
            // end or arrival is counted meanwhile. Any other journey never waits.
            if (!roams) {
                leader.oneShots().cancelJourneyCall();
            } else if (!leader.oneShots().countDownJourneyCall()) {
                return;
            }
        }
        group.journey().setOff();
        if (standsAtGap(level, leader, group, roams)) {
            return;
        }
        if (!roams) {
            walkToNeed(leader, group, now);
        } else if (!endsPackJourney(leader, group, now) && !crossWater(level, leader, group, now)
                && !paused(level, leader, group, now) && !isBusyWithNeed(leader, group)) {
            roam(level, leader, group, now);
        }
    }

    /**
     * While another herd has its turn at the gap ahead, the leader stands before it ({@link GapTurns}). As with a leg
     * that is asked: no path end, no arrival and no wait for stragglers counts. A leg is given up, and asked again when
     * the turn comes. A walk to food or water stays.
     */
    private static boolean standsAtGap(ServerLevel level, Dinosaur leader, DinoGroup group, boolean roams) {
        boolean stood = GapTurns.isLeaderWaiting(level, leader, group);
        if (!GapTurns.holdsLeader(level, leader, group)) {
            if (stood && roams && walkEnded(leader)) {
                group.journey().forgetPathEnd();
                leader.legSearch().open();
            }
            return false;
        }
        endSlowWalk(leader, group);
        WalkTarget walk = BrainUtil.getMemory(leader, MemoryModuleType.WALK_TARGET);
        if (roams && (walk == null ? leader.getNavigation().isInProgress() : leader.legSearch().isLeg(walk))) {
            dropWalk(leader);
        }
        leader.getMoveControl().setWait();
        return true;
    }

    /**
     * Returns whether an animal on a path stands before a gap on purpose, because another herd goes through first.
     */
    public static boolean waitsAtGap(Dinosaur animal) {
        return GapTurns.isHeld(animal);
    }

    /** Whether a look that comes once per so many ticks is due now; the animals of a level look in different ticks. */
    private static boolean isDue(Dinosaur animal, long now, int ticks) {
        return (now + animal.getId()) % ticks == 0;
    }

    /** One tick of an urgent journey: it ends within 3 blocks of the target or with the walk of the need. */
    private static void walkToNeed(Dinosaur leader, DinoGroup group, long now) {
        double distance = distanceToTarget(leader, group);
        if (JourneyPolicy.arrived(distance, walkEnded(leader))) {
            arrive(leader, group, JourneyPolicy.endReason(distance, group.journeyKind(), false), now);
        }
    }

    /**
     * One tick of a roaming journey, while nothing holds the leader back: the open search for a leg, the end of a
     * walk with the next leg or the arrival, and the wait for stragglers. While a leg is asked and too many animals
     * want a path, the leader has no walk and no path. That is no end of a walk: nothing is counted until the answer
     * comes (A10).
     */
    private static void roam(ServerLevel level, Dinosaur leader, DinoGroup group, long now) {
        LeaderJourney.LegSearch legs = leader.legSearch();
        if (isDue(leader, now, SLOW_LOOK_TICKS)) {
            // A young or a member that came along can jump and step lower than the others.
            refreshJumpLimit(level, group);
            legs.followJumpLimit(leader, group);
        }
        if (group.journey().makesRoom()) {
            makeRoom(level, leader, group, now);
            return;
        }
        if (legs.isOpen()) {
            askLeg(level, leader, group, now);
            return;
        }
        legs.dropEndedWalk(leader);
        double distance = distanceToTarget(leader, group);
        // P13a ruling 3a: the leader never stands for stragglers (a slow walk), so every walk end is a path end.
        boolean pathEnded = walkEnded(leader);
        if (pathEnded && distance > JourneyPolicy.ARRIVE_DISTANCE && group.pathEnded(leader.getX(), leader.getZ(), now)) {
            // Review Focus 6: a vanilla walk reaches at most the follow range (35 blocks) and MoveToWalkTarget
            // runs 150-249 ticks, then erases the walk target. The leader got on since the last end: walk the
            // next leg (fix P11). (An urgent trip's walk target belongs to the need, so that journey ends with it.)
            JourneyPolicy.Missing missing = group.journey().missing();
            if (missing.isAny() && !swims(leader) && !missing.isStillMissing(leader.hasWaterInReach(), leader.hasFoodInReach())) {
                // A15: at each new leg a pack makes the whole check, with its look for a carcass.
                arriveOnLand(leader, group, JourneyPolicy.End.FOUND_WHAT_WAS_MISSING, now);
                return;
            }
            openLeg(leader, group);
            askLeg(level, leader, group, now);
            return;
        }
        if (JourneyPolicy.arrived(distance, pathEnded)) {
            arriveOnLand(leader, group, JourneyPolicy.endReason(distance, group.journeyKind(), false), now);
            return;
        }
        if (GapTurns.isPassing(level, group)) {
            group.setStragglerSlow(false);
            endSlowWalk(leader, group);
        } else {
            gather(level, leader, group);
        }
    }

    /**
     * Opens the search for the next leg. With the herd still in the water behind it the leader swims no farther. After
     * a walk that ended while another animal held it, it begins with another heading, but not near its target.
     */
    private static void openLeg(Dinosaur leader, DinoGroup group) {
        if (group.journey().hasWaterBehind()) {
            leader.legSearch().openDry();
        } else {
            leader.legSearch().open();
        }
        if (JourneyPolicy.mayTurn(distanceToTarget(leader, group), LedgeSearch.bodyLength(leader))) {
            leader.legSearch().beginWith(group.journey().turn());
        }
    }

    /**
     * Asks for the leg of the open search. With no way at all the journey ends where the leader is, as an arrival
     * (fix P11). On land between two waters the leader makes room for the herd instead, and waits there.
     */
    private static void askLeg(ServerLevel level, Dinosaur leader, DinoGroup group, long now) {
        LeaderJourney.LegSearch legs = leader.legSearch();
        boolean isFirst = legs.isFirst();
        if (legs.next(level, leader, group) == LeaderJourney.LegSearch.Answer.NONE) {
            if (group.journey().hasWaterBehind()) {
                group.journey().makeRoom();
                group.journey().forgetPathEnd();
                return;
            }
            JourneyPolicy.End reason = isFirst ? JourneyPolicy.End.NO_FIRST_LEG
                    : JourneyPolicy.endReason(distanceToTarget(leader, group), group.journeyKind(), true);
            arriveOnLand(leader, group, reason, now);
        }
    }

    /**
     * The arrival of a roaming journey. With water behind the leader the herd gathers first, and the journey ends at the
     * place of that wait. When the herd has no room on land yet, the leader walks on to make it ({@link #makeRoom}).
     * A leader that swims gets out of the water first ({@link #leaveWater}).
     */
    private static void arriveOnLand(Dinosaur leader, DinoGroup group, JourneyPolicy.End reason, long now) {
        boolean isInWater = group.journey().isInCrossing() && !wades(leader);
        if (isInWater || group.journey().hasWaterBehind()) {
            group.journey().endAfterWater(reason);
            group.journey().forgetPathEnd();
            if (!isInWater) {
                dropWalk(leader);
            }
        } else {
            arrive(leader, group, reason, now);
        }
    }

    /**
     * One tick of a leader with water behind it that has no way on, or whose journey is at its end: it goes on along
     * its leg, and then away from the water, until the herd has room on land ({@link #crossWater} sees that). Where the
     * land is too short for that, it tries half the way again and again, and waits at the far end.
     */
    private static void makeRoom(ServerLevel level, Dinosaur leader, DinoGroup group, long now) {
        if (group.journey().isInCrossing()) {
            leaveWater(leader, group, now);
            return;
        }
        LeaderJourney.LegSearch legs = leader.legSearch();
        if (!legs.isOpen()) {
            legs.dropEndedWalk(leader);
            if (!walkEnded(leader)) {
                return;
            }
            if (!group.pathEnded(leader.getX(), leader.getZ(), now)
                    || !openLegInland(leader, group, blocksOfLegInland(leader, group))) {
                waitForHerd(leader, group, now);
                return;
            }
        }
        double tried = legs.blocksAway(leader);
        if (legs.next(level, leader, group) != LeaderJourney.LegSearch.Answer.NONE) {
            return;
        }
        double next = Double.isNaN(tried) ? blocksOfLegInland(leader, group) : tried / 2D;
        if (!openLegInland(leader, group, next)) {
            waitForHerd(leader, group, now);
        }
    }

    /**
     * One tick of a leader that is at the end of its way and still in the water. It goes on along its leg. When that
     * is over it has no leg to ask for, so it looks for the nearest bank by itself ({@link #swimsWithHerd}). One that
     * finds none ends the journey in the water, and so does one whose leg ends where it can stand in the water.
     */
    private static void leaveWater(Dinosaur leader, DinoGroup group, long now) {
        leader.legSearch().dropEndedWalk(leader);
        boolean isLost = leader.getMoveControl() instanceof HerdMoveControl control
                && control.swimTicks() > LOST_SWIMMER_TICKS;
        if (isLost || walkEnded(leader) && wades(leader)) {
            JourneyPolicy.End reason = group.journey().endAfterWater();
            arrive(leader, group, reason == null ? JourneyPolicy.End.NO_LEG : reason, now);
        }
    }

    /** The length of a leg that makes the room which is still missing. It ends up to one block before its point. */
    private static double blocksOfLegInland(Dinosaur leader, DinoGroup group) {
        return blocksToWalkInland(leader, group) + 1D;
    }

    /**
     * Opens the search for a leg of so many blocks away from the water.
     *
     * @return {@code false} when it is too short to be worth a walk
     */
    private static boolean openLegInland(Dinosaur leader, DinoGroup group, double blocks) {
        LeaderTrail.TrailPoint shore = group.trail().pointAt(group.journey().landArc() - LeaderTrail.SPACING);
        Vec3 way = new Vec3(leader.getX() - shore.x(), 0D, leader.getZ() - shore.z());
        if (blocks < SHORTEST_LEG || way.lengthSqr() < LeaderTrail.SPACING * LeaderTrail.SPACING / 4D) {
            return false;
        }
        Vec3 goal = leader.position().add(way.normalize().scale(blocks));
        leader.legSearch().openAway(goal.x, goal.z);
        return true;
    }

    private static void arrive(Dinosaur leader, DinoGroup group, JourneyPolicy.End reason, long now) {
        // Arrived while slowed for stragglers: let the walk finish at its own speed.
        endSlowWalk(leader, group);
        leader.legSearch().leave(leader);
        recordEnd(leader, group, reason, now);
        LeaderTrail trail = group.trail();
        if (trail.size() > 0 && trail.hasSwim(trail.tailArc(), trail.headArc())) {
            // The herd has room on land as one short column. Opened up, its last slots would lie in the water.
            group.journey().closeRanks();
        }
        group.arrive(now);
    }

    private static void recordEnd(Dinosaur leader, DinoGroup group, JourneyPolicy.End reason, long now) {
        group.recordEnd(reason, leader.getUUID(), leader.getX(), leader.getZ(), now);
    }

    private static double distanceToTarget(Dinosaur leader, DinoGroup group) {
        double dx = group.journeyX() - leader.getX();
        double dz = group.journeyZ() - leader.getZ();
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static boolean walkEnded(Dinosaur leader) {
        return !BrainUtil.hasMemory(leader, MemoryModuleType.WALK_TARGET) && !leader.getNavigation().isInProgress();
    }

    /** Gives the leader the speed of its walk back, if the wait for stragglers slowed it. */
    private static void endSlowWalk(Dinosaur leader, DinoGroup group) {
        if (group.leaderSlowed()) {
            group.setLeaderSlowed(false);
            if (leader.getNavigation().isInProgress()) {
                leader.getNavigation().setSpeedModifier(JourneyPolicy.JOURNEY_SPEED);
            }
        }
    }

    /**
     * Records the place of the leader on the trail, with its jump, high step or swim, and measures the room beside
     * each new point. A jump counts by what the leader jumps over, not by the top of its flight. The edge of a step
     * lies half a body ahead of the leader, and farther on a slanted way: up to there a young stands before it.
     */
    private static void recordTrail(ServerLevel level, Dinosaur leader, DinoGroup group) {
        LeaderTrail trail = group.trail();
        LeaderTrail.Mark mark = LeaderTrail.Mark.NONE;
        double rise = 0D;
        if (leader.getMoveControl() instanceof HerdMoveControl control && control.moveOperation() == MoveOperation.JUMP) {
            mark = LeaderTrail.Mark.JUMP;
            rise = Math.max(0D, group.journey().followJump(leader.getY()) - JUMP_CLEARANCE);
        } else {
            group.journey().endJump();
            if (leader.waterMode() == WaterMotion.Mode.SWIM) {
                mark = LeaderTrail.Mark.SWIM;
            }
        }
        int index = trail.record(leader.getX(), leader.getY(), leader.getZ(), mark, rise);
        double stepRise = leader.youngGuard().stepRise();
        if (stepRise > 0D) {
            trail.markStep(leader.getX(), leader.getZ(), stepRise, leader.getBbWidth() / 2D * Mth.SQRT_OF_TWO);
        }
        if (index >= 0) {
            if (trail.size() == 2) {
                // The first point had no direction when it was recorded, so its room could not be measured
                // then; it gets the first segment's direction now.
                measureRoom(level, leader, group, trail.before(index), trail.pointAt(trail.tailArc()));
            }
            measureRoom(level, leader, group, index, trail.newest());
        }
    }

    /**
     * Returns whether a follower may swim where it is on the trail: its leader swam there, or a little farther on. In
     * other places deep water stays closed to its steering and to its fallback paths.
     *
     * @param arc the place of the follower on the trail
     */
    static boolean maySwim(LeaderTrail trail, double arc) {
        return trail.hasSwim(arc - SWIM_BEHIND, arc + SWIM_AHEAD);
    }

    /**
     * Returns whether the steering of a follower may take it into deep water. Not when it stands on land and has the
     * last water of its leader behind it: a step out of the way of a mate would lead it back in.
     *
     * @param arc the place of the follower on the trail
     */
    static boolean mayEnterWater(Dinosaur follower, LeaderTrail trail, double arc) {
        DinoGroup group = GroupManager.groupOf(follower);
        double middle = group == null ? Double.NaN : group.journey().waterMiddle();
        return maySwim(trail, arc) && (follower.isInWater() || hasWaterAhead(trail, middle, arc));
    }

    /**
     * Whether deep water lies between a place on the trail and the leader, or a little farther on.
     *
     * @param middle the middle of the last water, if the journey noted it ({@link JourneyState#waterMiddle}); else
     *     NaN, and the marks of the trail tell it
     */
    static boolean hasWaterAhead(LeaderTrail trail, double middle, double arc) {
        return Double.isNaN(middle) ? trail.hasSwim(arc + LeaderTrail.SPACING, arc + SWIM_AHEAD) : arc < middle;
    }

    /**
     * Returns the place on the trail to which a swimming follower goes to leave the water: one body length past the
     * point where its leader came out ({@link #bankAhead}). The steering alone presses the animal against the bank,
     * and only a path starts the climb ({@link BodyOperations#climbOnPath}), so the follower asks for one as soon as
     * the bank is near.
     *
     * @param arc the place of the follower on the trail
     * @return NaN for one that does not swim behind its leader ({@link #swimsWithHerd}), and while no bank is near
     */
    static double wayOut(Dinosaur follower, LeaderTrail trail, double arc) {
        if (follower.seeksBank() || !swimsWithHerd(follower)) {
            return Double.NaN;
        }
        // Not past the leader. NaN stays NaN.
        return Math.min(bankAhead(trail, arc) + LedgeSearch.bodyLength(follower), trail.headArc());
    }

    /**
     * Returns where the leader stood on land again after it swam through this part of the trail, or the given place
     * when that lies past the water already.
     *
     * @return NaN when the leader did not swim here ({@link #maySwim}), and while its way out of the water is more
     *         than {@value #SWIM_AHEAD} blocks ahead
     */
    static double bankAhead(LeaderTrail trail, double arc) {
        double bank = Math.min(arc + SWIM_AHEAD, trail.headArc());
        if (!maySwim(trail, arc) || trail.hasSwim(bank, bank)) {
            return Double.NaN;
        }
        while (bank > arc && !trail.hasSwim(bank - LeaderTrail.SPACING, bank)) {
            bank -= LeaderTrail.SPACING;
        }
        return Math.max(bank, arc);
    }

    /**
     * Whether an animal swims, but not where its herd did. Then the behaviours that look for a bank have it, and its
     * follower asks for no path: two that ask for one animal take the turn from each other.
     */
    static boolean leavesWaterAlone(Dinosaur follower) {
        return follower.waterMode() == WaterMotion.Mode.SWIM && !swimsWithHerd(follower);
    }

    /**
     * Returns whether an animal swims because its herd does: a follower behind its leader, or a leader that asks for
     * its next leg. It does not look for the nearest bank then, which can be the one from which the herd came. One that
     * has swum for {@value #LOST_SWIMMER_TICKS} ticks found no way out with its herd, so it looks for one again.
     *
     * @param animal the animal
     */
    public static boolean swimsWithHerd(Dinosaur animal) {
        DinoGroup group = animal.waterMode() == WaterMotion.Mode.SWIM ? GroupManager.groupOf(animal) : null;
        if (group == null || !(animal.getMoveControl() instanceof HerdMoveControl control)
                || control.swimTicks() > LOST_SWIMMER_TICKS) {
            return false;
        }
        if (group.isLeader(animal.getUUID())) {
            return animal.legSearch().isOpen();
        }
        JourneyState journey = group.journey();
        LeaderTrail trail = group.trail();
        return (journey.journeyActive() && !journey.guardsYoung(animal.getUUID()) || journey.isLate(animal.getUUID()))
                && !RoomRecords.isCutOff(animal)
                && maySwim(trail, trail.project(animal.getX(), animal.getZ(), Double.NaN, 0D));
    }

    /**
     * Measures again how high a roaming journey of the herd may jump and step ({@link LeaderJourney#roamJumpLimit}).
     * Cost: one look-up for each member and each young of the herd.
     */
    static void refreshJumpLimit(ServerLevel level, DinoGroup group) {
        HerdReach[] lowest = {HerdReach.ANY};
        for (UUID id : group.memberIds()) {
            Dinosaur member = GroupManager.resolve(level, id);
            if (member != null) {
                lowest[0] = lowest[0].and(HerdReach.of(member));
            }
        }
        HerdYoung.forEachYoung(group, young -> lowest[0] = lowest[0].and(HerdReach.of(young)));
        group.journey().setReach(lowest[0]);
    }

    /**
     * A15: every 20 ticks the leader of a pack looks whether it still misses what its home area lacked. When it has
     * all of it in reach, the journey ends there. This look reads its memories only; the whole check with the search
     * for a carcass comes with each new leg ({@link #roam}, {@link #comesOnLand}).
     */
    private static boolean endsPackJourney(Dinosaur leader, DinoGroup group, long now) {
        JourneyPolicy.Missing missing = group.journey().missing();
        // A pack does not end its journey in a river: it looks again on the other side, once the landing is noted.
        if (!missing.isAny() || !isDue(leader, now, SLOW_LOOK_TICKS) || group.journey().phase() == JourneyState.Phase.GATHERING
                || swims(leader) || group.journey().isInCrossing()
                || missing.isStillMissing(leader.hasWaterInReach(), leader.remembersFood())) {
            return false;
        }
        if (group.journey().hasWaterBehind()) {
            // The leader goes on along its leg until the pack has room on land. The journey ends there.
            group.journey().endAfterWater(JourneyPolicy.End.FOUND_WHAT_WAS_MISSING);
            return false;
        }
        WalkTarget walk = BrainUtil.getMemory(leader, MemoryModuleType.WALK_TARGET);
        if (walk == null || leader.legSearch().isLeg(walk)) {
            // It stops here. A walk to food or water goes on.
            dropWalk(leader);
        }
        arriveOnLand(leader, group, JourneyPolicy.End.FOUND_WHAT_WAS_MISSING, now);
        return true;
    }

    /**
     * D36: while the leader of a roaming journey walks to a need, eats or drinks, it asks for no leg, and nothing
     * counts as the end of a walk. The leg and its limits end when it leaves. When the need is met, the next walk end
     * is a first one, so the leader asks for the next leg to the same target.
     */
    private static boolean isBusyWithNeed(Dinosaur leader, DinoGroup group) {
        WalkTarget walk = BrainUtil.getMemory(leader, MemoryModuleType.WALK_TARGET);
        LeaderJourney.LegSearch legs = leader.legSearch();
        if (walk != null && !legs.isLeg(walk) || HerdNeeds.eatsOrDrinks(leader)) {
            endSlowWalk(leader, group);
            legs.leave(leader);
            group.journey().forgetPathEnd();
            return true;
        }
        // It backs away from its food, or it jumps on its way: no walk ends in that time either.
        return leader.getMoveControl() instanceof HerdMoveControl control && control.moveOperation() != MoveOperation.NONE;
    }

    // Deep water on the way (A10).

    /**
     * A10: notes where the leader swims and where it comes out. Then it walks on until the whole herd has room behind
     * it on land ({@link JourneyPolicy#isFarEnoughInland}), and waits there until every loaded member and every young
     * of the herd is across. When the time runs out, the journey ends on that bank, and the leader never walks on
     * without the others: they come on by the normal catch-up.
     *
     * @return {@code true} while the leader waits
     */
    private static boolean crossWater(ServerLevel level, Dinosaur leader, DinoGroup group, long now) {
        JourneyState journey = group.journey();
        if (journey.phase() == JourneyState.Phase.GATHERING) {
            if (isDue(leader, now, LOOK_TICKS)) {
                lookForHerd(level, leader, group, now);
            }
            return true;
        }
        double arc = group.trail().headArc();
        if (leader.waterMode() == WaterMotion.Mode.SWIM) {
            journey.leaderSwims(arc, placeAhead(group.trail(), leader.getX(), leader.getZ()));
        } else if (leader.onGround() && !leader.isInWater() && journey.leaderIsOnLand(arc)) {
            comesOnLand(leader, journey);
        }
        if (!isDue(leader, now, LOOK_TICKS) || !journey.hasWaterBehind() || journey.journeyPaused()
                || blocksToWalkInland(leader, group) > 0D) {
            return false;
        }
        waitForHerd(leader, group, now);
        return true;
    }

    /** The leader stands on land again after a swim. */
    private static void comesOnLand(Dinosaur leader, JourneyState journey) {
        JourneyPolicy.Missing missing = journey.missing();
        if (missing.isAny() && !missing.isStillMissing(leader.hasWaterInReach(), leader.hasFoodInReach())) {
            // A15: a new leg begins here, so a pack makes the whole check, with its look for a carcass.
            journey.endAfterWater(JourneyPolicy.End.FOUND_WHAT_WAS_MISSING);
        }
        if (leader.legSearch().mayLeadIntoWater()) {
            // The rest of a leg that may swim can lead into the next water, before the herd is out of this one. So can
            // a search that began while the leader climbed out, before it stood on land.
            dropWalk(leader);
            journey.forgetPathEnd();
            leader.legSearch().openDry();
        }
    }

    /** The place of the leader on the trail, past its last point: that one is up to a block behind the leader. */
    static double placeAhead(LeaderTrail trail, double x, double z) {
        LeaderTrail.TrailPoint last = trail.pointAt(trail.headArc());
        return trail.headArc() + Math.hypot(x - last.x(), z - last.z());
    }

    private static boolean swims(Dinosaur animal) {
        return animal.waterMode() == WaterMotion.Mode.SWIM;
    }

    /** Whether an animal stands in water that is not deep. */
    private static boolean wades(Dinosaur animal) {
        return animal.isInWater() && !swims(animal);
    }

    private static void waitForHerd(Dinosaur leader, DinoGroup group, long now) {
        endSlowWalk(leader, group);
        dropWalk(leader);
        group.journey().gather(now);
    }

    /**
     * How much farther the leader has to walk until the herd has room on land behind it ({@link
     * JourneyPolicy#isFarEnoughInland}).
     */
    private static double blocksToWalkInland(Dinosaur leader, DinoGroup group) {
        return JourneyPolicy.blocksToWalkInland(group.journey().inlandBlocks(group.trail().headArc()),
                LedgeSearch.bodyLength(leader), group.columnBlocks());
    }

    private static void lookForHerd(ServerLevel level, Dinosaur leader, DinoGroup group, long now) {
        List<UUID> behind = new ArrayList<>();
        for (UUID id : group.memberIds()) {
            Dinosaur member = GroupManager.resolve(level, id);
            if (member != null && member != leader && !isAcross(member, group) && !RoomRecords.isCutOff(member)) {
                behind.add(id);
            }
        }
        HerdYoung.forEachYoung(group, young -> {
            if (!isAcross(young, group) && !RoomRecords.isCutOff(young)) {
                behind.add(young.getUUID());
            }
        });
        if (behind.isEmpty()) {
            JourneyPolicy.End end = group.journey().endAfterWater();
            if (end == null) {
                group.journey().goOn();
            } else {
                arrive(leader, group, end, now);
            }
        } else if (group.journey().gatherTimeIsOver(now)) {
            recordEnd(leader, group, JourneyPolicy.End.GATHER_TIME_OVER, now);
            group.journey().addToEnd(", still behind the water: " + behind);
            group.arrive(now);
        }
    }

    private static boolean isAcross(Dinosaur animal, DinoGroup group) {
        LeaderTrail trail = group.trail();
        return !animal.isInWater() && group.journey().isAcross(trail.project(animal.getX(), animal.getZ(), Double.NaN, 0D));
    }

    // The close-up (D478).

    /**
     * D478: at the end of a journey the herd stays in TRAVEL until every loaded member stands at its slot behind the
     * leader, at least {@link JourneyPolicy#SETTLE_TICKS} and at most {@link JourneyPolicy#CLOSE_UP_TICKS}. It waits
     * longer for an adult that goes back to a young ({@link #closeUpIsOver}).
     */
    private static void closeUp(ServerLevel level, Dinosaur leader, DinoGroup group, long now) {
        leader.legSearch().dropEndedWalk(leader);
        if (!group.settleDone(now) || !isDue(leader, now, LOOK_TICKS)) {
            return;
        }
        List<UUID> late = lateMembers(level, leader, group);
        if (closeUpIsOver(level, leader, group, group.journey().settledTicks(now), late.size())) {
            beginGrazing(leader, group, late);
        }
    }

    /**
     * {@link JourneyPolicy#closeUpIsOver}, but not while an adult is on its way back to a young that cannot follow
     * (A9), up to {@link JourneyPolicy#GUARD_WAY_TICKS}. That adult can stand at its slot when it gets its order, and
     * the leader can step over an obstacle at the last moment, so the end comes only after a new look.
     */
    private static boolean closeUpIsOver(ServerLevel level, Dinosaur leader, DinoGroup group, long ticks, int late) {
        if (!JourneyPolicy.closeUpIsOver(ticks, late)) {
            return false;
        }
        YoungGuard.look(level, leader, group);
        return ticks >= JourneyPolicy.GUARD_WAY_TICKS || !YoungGuard.isOnItsWay(level, group);
    }

    /**
     * The herd grazes from now on. The members that are not at their slot go on to it first, but not one that stays
     * with a young.
     */
    private static void beginGrazing(Dinosaur leader, DinoGroup group, List<UUID> late) {
        late.removeIf(group.journey()::guardsYoung);
        if (!late.isEmpty()) {
            group.journey().addToEnd(String.format(Locale.ROOT, ", close-up not complete: %d of %d members are not at their slots",
                    late.size(), group.size() - 1));
        }
        if (LeaderJourney.isAwayFromHome(leader) && group.journeyKind() == JourneyPolicy.Kind.ROAM) {
            // It left its pen on the way, to drink. The area stays, and the leader goes home.
            group.endJourney(group.centreX(), group.centreY(), group.centreZ());
        } else {
            group.endJourney(leader.getX(), leader.getY(), leader.getZ());
        }
        group.journey().noteLate(late, leader.level().getGameTime());
    }

    private static List<UUID> lateMembers(ServerLevel level, Dinosaur leader, DinoGroup group) {
        List<UUID> late = new ArrayList<>();
        for (UUID id : group.memberIds()) {
            Dinosaur member = GroupManager.resolve(level, id);
            if (member != null && member != leader && !hasArrived(member, group) && !RoomRecords.isCutOff(member)) {
                late.add(id);
            }
        }
        return late;
    }

    /**
     * Whether a member is at its place behind the head of the trail ({@link JourneyPolicy#hasArrived}). One that swims
     * is not, wherever its slot is. When its slot has no place on the far bank ({@link #shoreFor}), it has arrived once
     * it is out of the water there.
     */
    static boolean hasArrived(Dinosaur member, DinoGroup group) {
        if (swims(member)) {
            return false;
        }
        LeaderTrail trail = group.trail();
        double slot = group.targetArcOf(member.getUUID());
        if (!Double.isNaN(shoreFor(member, trail, slot))) {
            return !member.isInWater() && isOnLeadersSide(member, group);
        }
        double fromHead = Double.NaN;
        if (trail.size() > 0) {
            LeaderTrail.TrailPoint head = trail.pointAt(trail.headArc());
            fromHead = Math.hypot(head.x() - member.getX(), head.z() - member.getZ());
        }
        return JourneyPolicy.hasArrived(group.blocksFromSlot(member), fromHead, group.slotDistanceOf(member.getUUID()));
    }

    /**
     * Returns where a member goes when its leader found no room for all on the far bank, so that the slot of the member
     * lies in the water or behind it ({@link JourneyState#goesAshore}): one body length up the bank, to clear the way
     * out for the others. When all are across it stays where it is. Else they all press toward one point, and the crowd
     * pushes the last ones into the water.
     *
     * @param slot its place on the trail, also one behind the tail
     * @return NaN when no deep water lies between the slot and the leader, or when the leader itself stands in it
     */
    static double shoreFor(Dinosaur member, LeaderTrail trail, double slot) {
        DinoGroup group = GroupManager.groupOf(member);
        double land = group == null ? Double.NaN : group.journey().shoreArc();
        double shore = shoreBehind(trail, land, slot);
        if (!Double.isNaN(shore) && group != null && group.journey().phase() != JourneyState.Phase.GATHERING
                && !member.isInWater() && isOnLeadersSide(member, group)) {
            // A block behind its place: a member that is ahead of its slot stands.
            return trail.project(member.getX(), member.getZ(), Double.NaN, 0D) - LeaderTrail.SPACING;
        }
        return Math.min(shore + LedgeSearch.bodyLength(member), trail.headArc());
    }

    /**
     * Returns where the leader came out of the last deep water, when a slot has no place on the land between that and
     * the leader ({@link #shoreFor}). A slot at the very edge has none either: the body on it falls into the water. The
     * room that the leader makes ({@link #blocksToWalkInland}) begins two blocks from the edge.
     *
     * @param land where the leader came on land, if the journey noted it; else NaN, and the marks of the trail tell it
     */
    static double shoreBehind(LeaderTrail trail, double land, double slot) {
        if (!Double.isNaN(land)) {
            return slot < land + EDGE_BLOCKS ? land : Double.NaN;
        }
        double head = trail.headArc();
        if (Double.isNaN(slot) || trail.hasSwim(head, head) || !trail.hasSwim(slot, head)) {
            return Double.NaN;
        }
        double shore = head;
        while (!trail.hasSwim(shore - LeaderTrail.SPACING, head)) {
            shore -= LeaderTrail.SPACING;
        }
        return shore;
    }

    /** Whether no deep water lies between a member and the leader on the trail. */
    private static boolean isOnLeadersSide(Dinosaur member, DinoGroup group) {
        LeaderTrail trail = group.trail();
        double arc = trail.project(member.getX(), member.getZ(), Double.NaN, 0D);
        double middle = group.journey().waterMiddle();
        return Double.isNaN(middle) ? !trail.hasSwim(arc, trail.headArc()) : arc >= middle;
    }

    private static boolean isOnLastRung(Dinosaur member) {
        return member.getMoveControl() instanceof HerdMoveControl control && control.stuckRung() == HerdMoveControl.StuckRung.SNAP;
    }

    /**
     * Looks how the late members get on, after the herd began to graze. One that eats or drinks on its way stays
     * late: it can be in the river or on the wrong bank then, and only a late member swims after its herd.
     */
    private static void followLate(ServerLevel level, DinoGroup group, long now) {
        if (now % LOOK_TICKS != 0) {
            return;
        }
        for (UUID id : group.journey().lateMembers()) {
            Dinosaur member = GroupManager.resolve(level, id);
            if (member != null) {
                boolean isDone = hasArrived(member, group) || RoomRecords.isCutOff(member);
                group.journey().followLate(id, isDone, isOnLastRung(member));
            }
        }
    }

    /**
     * P13a items 1 and 3: the pause of a roaming journey ({@link JourneyPolicy#pause}) while the leader is down
     * (sits down, rests, gets up: {@link HerdNeeds#isDown}). While paused: no path end, no leg, no wait ticks.
     * In the species' rest hours (its sleep window, {@link JourneyPolicy#restHours}) the leader lies down
     * ({@link HerdNeeds#lieDown}) once it is on dry ground (fix round 1: it walks on out of water first), so a
     * journey caught by them pauses until they end: {@code Rest} ends then, at full stamina. A rest pause in the
     * rest hours or longer than {@link JourneyPolicy#SHORT_REST_PAUSE_TICKS} lets the herd spread out to rest
     * ({@link DinoGroup#spreadHerd}), but no spread starts while the leader gets up. The first tick the leader is up ends the pause
     * ({@link #resume}); the usual walk-end handling below then walks the next leg toward the same target.
     *
     * @return {@code true} while the journey is paused this tick
     */
    private static boolean paused(ServerLevel level, Dinosaur leader, DinoGroup group, long now) {
        boolean restHours =
                JourneyPolicy.restHours(level.getOverworldClockTime(), leader.getSpeciesData());
        boolean down = HerdNeeds.isDown(leader);
        if (restHours && !down && leader.onGround() && !leader.isInWater()) {
            // Ruling Q2: the leader lies down for its sleep window; Rest starts on a later brain tick.
            HerdNeeds.lieDown(leader, group);
        }
        JourneyPolicy.Pause pause = JourneyPolicy.pause(down);
        if (pause == JourneyPolicy.Pause.NONE) {
            if (group.journeyPaused()) {
                resume(level, leader, group, now);
            }
            return false;
        }
        if (group.startPause(pause, now)) {
            // The leg ends with the pause: the leader asks for the next one when it is up.
            group.setLeaderSlowed(false);
            dropWalk(leader);
            if (group.debugVisuals()) {
                Constants.LOG.info("[herd debug] leader {}: journey paused ({}), {} blocks from the target", leader.getUUID(), pause,
                        String.format(Locale.ROOT, "%.1f", Math.hypot(group.journeyX() - leader.getX(), group.journeyZ() - leader.getZ())));
            }
        }
        // Fix round 1, item 2: members at a rest spot stop lying down once the leader gets up.
        boolean rising = HerdNeeds.isRising(leader);
        group.setLeaderRising(rising);
        if (!group.herdSpread() && JourneyPolicy.herdSpreads(group.pausedTicks(now), restHours, rising)) {
            group.spreadHerd();
            if (group.debugVisuals()) {
                Constants.LOG.info("[herd debug] leader {}: the herd spreads out to rest after {} paused ticks{}", leader.getUUID(),
                        group.pausedTicks(now), restHours ? " (rest hours)" : "");
            }
        }
        return true;
    }

    /**
     * The leader is up and done: the pause ends and the previous path end is forgotten ({@link DinoGroup#endPause}).
     * A herd that spread out gets a new travel order, nearest first, so the wedge re-forms from where the members
     * are; members still lying down follow when they are up (the straggler wait covers them).
     */
    private static void resume(ServerLevel level, Dinosaur leader, DinoGroup group, long now) {
        JourneyPolicy.Pause pause = group.pause();
        int ticks = group.pausedTicks(now);
        if (group.endPause()) {
            group.setTravelOrder(followersByDistance(level, group, leader));
        }
        dropUnusedTiredMarks(level, group);
        if (group.debugVisuals()) {
            Constants.LOG.info("[herd debug] leader {}: journey goes on after a {} pause of {} ticks", leader.getUUID(), pause, ticks);
        }
    }

    /**
     * Fix round 1, item 5: members (and the leader) that {@link HerdNeeds#lieDown} marked tired but that never
     * started {@code Rest} lose the tired memory again, so they do not sit down later for nothing. Called when a
     * pause ends and once a journey has ended in any other way ({@link #tick}). A marked animal that rests keeps
     * it ({@code Rest.stop} clears it), as does one whose stamina really is low.
     */
    private static void dropUnusedTiredMarks(ServerLevel level, DinoGroup group) {
        if (!group.hasTiredMarks()) {
            return;
        }
        for (UUID id : group.takeTiredMarks()) {
            Dinosaur member = GroupManager.resolve(level, id);
            if (member != null) {
                HerdNeeds.dropUnusedTired(member);
            }
        }
    }

    /**
     * Logs the journey end the group recorded ({@link DinoGroup#recordEnd}), once: one INFO line per journey
     * (P13a item 8) with the herd size, the leader, the kind, the reason, the distance left to the target, the
     * straight distance from the start, the trail length walked and the journey's ticks. It also names the animals
     * that did not come across deep water in time, and how many members were not at their slot when the herd began to
     * graze.
     */
    private static void logEnd(DinoGroup group) {
        if (group.settling()) {
            // The line names who was late, which is known only when the herd has closed up (D478).
            return;
        }
        JourneyPolicy.JourneyEnd end = group.takeEnd();
        if (end != null) {
            group.journey().setLastEnd(end.describe() + group.journey().endNote());
            Constants.LOG.info("[herd] Herd of {} led by {}: {}", group.size(), end.leader(), group.journey().lastEnd());
        }
    }

    /**
     * Returns the text of the log line for the last journey of an animal's herd, for GameTests; empty with no herd or
     * before the end of its first journey.
     */
    public static String lastJourneyEnd(Dinosaur member) {
        DinoGroup group = GroupManager.groupOf(member);
        return group == null ? "" : group.journey().lastEnd();
    }

    /**
     * A drag journey (playtest 2 fix P8c): its target follows the leader ({@link DinoGroup#followDrag}), and it ends (GRAZE, recentre on the
     * leader) once the leader has stood still for {@link JourneyPolicy#DRAG_SETTLE_TICKS}. Unleashing does
     * not end it; standing still does. The still time doubles as the settle: the herd closes up while the
     * leader stands, so the drag goes on until the members are at their slots, as after every journey (D478).
     */
    private static void followDrag(ServerLevel level, Dinosaur leader, DinoGroup group) {
        group.followDrag(leader.getX(), leader.getY(), leader.getZ());
        int stillTicks = group.countStill(leader.getX(), leader.getZ());
        if (!JourneyPolicy.dragSettled(stillTicks) || stillTicks % LOOK_TICKS != 0) {
            return;
        }
        List<UUID> late = lateMembers(level, leader, group);
        if (closeUpIsOver(level, leader, group, stillTicks, late.size())) {
            recordEnd(leader, group, JourneyPolicy.End.DRAG_SETTLED, level.getGameTime());
            beginGrazing(leader, group, late);
        }
    }

    /**
     * Spec "Wait for stragglers" (roaming journeys only). The count is {@link JourneyPolicy.Tally}, from the
     * latest layout: only followers whose slot is on the trail count, each close when it is within its own
     * slot's distance of the leader plus a margin. P13a ruling 3a: the wait is a slow walk for the whole wait
     * (at most {@link JourneyPolicy#MAX_WAIT_TICKS} per journey), never a stop. Only the navigation speed
     * changes; the walk target and path stay, so no new path is computed. (SmartBrainLib's walk cooldown of up
     * to 39 ticks applies only after a stuck stop; a time-out or a reached leg restarts the walk on the next
     * tick.) The speed is restored only after the slow walk changed it, so another task's walk is never
     * touched. While the herd's debug visuals are on, the start and end of each slow walk give a log line.
     */
    private static void gather(ServerLevel level, Dinosaur leader, DinoGroup group) {
        JourneyPolicy.Tally tally = new JourneyPolicy.Tally();
        double trailTail = group.trail().tailArc();
        HerdBodies bodies = GroupManager.bodiesOf(group, level);
        for (int i = 0; i < bodies.count(); i++) {
            UUID id = bodies.id(i);
            // The leader waits for its own band; the bands behind follow the route at their own pace.
            if (id.equals(leader.getUUID()) || !group.inLeadersBand(id)) {
                continue;
            }
            double dx = bodies.x(i) - leader.getX();
            double dz = bodies.z(i) - leader.getZ();
            tally.add(Math.sqrt(dx * dx + dz * dz), group.slotDistanceOf(id), group.targetArcOf(id), trailTail);
        }
        JourneyPolicy.Gathering gathering = JourneyPolicy.gathering(group.journeyKind(), tally.gathered(),
                group.waitedTicks());
        switch (gathering) {
            case GO -> {
                if (group.stragglerSlow()) {
                    group.setStragglerSlow(false);
                    // Only the end of a slow walk whose start was logged (DinoGroup.STRAGGLER_LOG_MIN_TICKS).
                    if (group.takeStragglerStartLogged() && group.debugVisuals()) {
                        Constants.LOG.info("[herd debug] leader {}: straggler slow walk ends ({}), waited {} of {} ticks",
                                leader.getUUID(), tally.gathered() ? "gathered" : "wait used up", group.waitedTicks(),
                                JourneyPolicy.MAX_WAIT_TICKS);
                    }
                }
                endSlowWalk(leader, group);
            }
            case SLOW -> {
                group.addWait();
                if (!group.stragglerSlow()) {
                    group.setStragglerSlow(true);
                    if (group.debugVisuals() && group.mayLogStragglerStart(level.getGameTime())) {
                        Constants.LOG.info("[herd debug] leader {}: straggler slow walk starts ({} of {} counted followers close), waited {} of {} ticks",
                                leader.getUUID(), tally.close(), tally.counted(), group.waitedTicks(), JourneyPolicy.MAX_WAIT_TICKS);
                    }
                }
                if (leader.getNavigation().isInProgress()) {
                    group.setLeaderSlowed(true);
                    leader.getNavigation().setSpeedModifier(JourneyPolicy.WAIT_SLOW_SPEED);
                }
            }
        }
    }

    /**
     * The leader's graze checks, in this order (playtest 2 fix P8c): a drag ({@link JourneyPolicy#dragStarts},
     * not while fighting or riding) starts an urgent journey and nothing else runs; then the recentre after 100
     * ticks outside (only a leader that is not dragged gets that far); then decision 16, a walk target of its
     * own (not leashed) that leaves the area.
     *
     * @param step the leader's horizontal move since its previous tick ({@link DinoGroup#leaderStep})
     */
    private static void graze(ServerLevel level, Dinosaur leader, DinoGroup group, double radius, double step, long now) {
        // The last leg of the journey can end after the arrival. With its target left, no graze move and no journey starts.
        leader.legSearch().dropEndedWalk(leader);
        double fromCentreX = leader.getX() - group.centreX();
        double fromCentreZ = leader.getZ() - group.centreZ();
        double fromCentre = Math.sqrt(fromCentreX * fromCentreX + fromCentreZ * fromCentreZ);
        boolean outside = !HerdArea.inside(group.centreX(), group.centreZ(), radius, leader.getX(), leader.getZ());
        WalkTarget walkTarget = BrainUtil.getMemory(leader, MemoryModuleType.WALK_TARGET);
        // A leashed leader has no walk of its own: the lead moves it, whatever walk target it still holds.
        boolean ownWalk = walkTarget != null && !leader.isLeashed();
        // Not a drag: a fight's knockback (the fight owns the leader's moves), a ride (the vehicle moves it), or a
        // step of its own with no walk target, out of the way of a member (with its roll-out). On a lead it is one.
        boolean movesItself = !leader.isLeashed()
                && leader.getMoveControl() instanceof HerdMoveControl control
                && control.movesItself();
        boolean free = HerdSpacing.applies(leader) && !leader.isPassenger() && !movesItself;
        // A leader that left its pen on its own eats and drinks out there alone: its herd does not jump after it.
        boolean isAlone = LeaderJourney.isOutOfPen(leader);
        if (!group.grazePinned() && free && !isAlone && JourneyPolicy.dragStarts(fromCentre, radius, ownWalk, step)) {
            if (walkTarget != null) {
                // A graze move (or a need's walk) would pull against the lead.
                BrainUtil.clearMemory(leader, MemoryModuleType.WALK_TARGET);
            }
            group.startDrag(leader.getX(), leader.getY(), leader.getZ(), followersByDistance(level, group, leader), now);
            return;
        }
        if (JourneyPolicy.shouldRecentre(group.countOutside(outside)) && !isAlone) {
            group.recentre(leader.getX(), leader.getY(), leader.getZ());
        }
        if (!ownWalk || isAlone || group.grazePinned()) {
            // A leashed leader's need walk starts no urgent trip against the lead (P8c fix round 1).
            return;
        }
        Vec3 target = walkTarget.getTarget().currentPosition();
        if (JourneyPolicy.leadsOutOfArea(group.centreX(), group.centreZ(), radius, target.x, target.z,
                group.spotOf(leader.getUUID()))) {
            // A need's walk target (water, food, a feeder) that leaves the herd area: an urgent journey.
            if (group.startJourney(JourneyPolicy.Kind.URGENT, target.x, target.y, target.z,
                    followersByDistance(level, group, leader), now)) {
                group.journey().setNeed(HerdNeeds.needOfWalk(leader, walkTarget));
            }
        }
    }

    /**
     * Side room of a trail point on both sides, with the leader's own box (spec: "measured once").
     * Nothing is measured for a point without a direction (a one-point trail).
     */
    private static void measureRoom(ServerLevel level, Dinosaur leader, DinoGroup group, int index, @Nullable LeaderTrail.TrailPoint point) {
        if (point == null || point.dirX() == 0D && point.dirZ() == 0D) {
            return;
        }
        BodyFit fit = group.fit();
        float roomPos = fit.sideRoom(level, leader, point.x(), point.y(), point.z(), -point.dirZ(), point.dirX());
        float roomNeg = fit.sideRoom(level, leader, point.x(), point.y(), point.z(), point.dirZ(), -point.dirX());
        group.trail().setRoom(index, roomPos, roomNeg);
    }
}
