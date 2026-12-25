package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit.Footing;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LevelBodies.Body;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * Two herds that meet at a gap or a gate go through one after the other. A gap is a place on the
 * route of a leader where two animals of its size cannot pass beside each other. The leader looks
 * for one on its path every {@value #LOOK_TICKS} ticks, and the herds take turns there ({@link
 * Turn}). The herd whose turn it is not stops {@value #WAIT_BLOCKS} blocks before the opening:
 *
 * <ul>
 *   <li>its leader ({@link #holdsLeader}), which asks for its way again when its turn comes,
 *   <li>a member that steers ({@link #holdsSteering}), and one that walks on a path of its own
 *       ({@link #holdsWalk}).
 * </ul>
 *
 * <p>An animal that is in the gap already is never held: it goes on and leaves it free. The herd
 * that waits leaves a lane free for the other one ({@link Lane}). An animal that has to wait looks
 * itself whose turn it is, once per {@value #LOOK_TICKS} ticks and gap: so no turn lasts longer
 * than the herd that has it. A gap that nobody uses for {@value #IDLE_TICKS} ticks is forgotten,
 * but not while an animal stands in it or still comes behind its leader. Nothing of this is saved.
 *
 * <p>Cost: a leader on a journey tests the room beside the places of its path on the next 6 blocks,
 * once per 5 ticks. A member reads the map of the gaps for the next blocks of its way, and only
 * while the level has a gap in use. The server thread only.
 */
final class GapTurns {
    /** A leader looks for a gap on its way once in so many ticks. */
    static final int LOOK_TICKS = 5;

    /** It looks so far ahead of its chest, in blocks (start value). */
    private static final double LOOK_BLOCKS = 6;

    /** Who has to wait stands with its chest so far before the opening, in blocks (start value). */
    static final double WAIT_BLOCKS = 3;

    /**
     * The order changes when the first herd does not get on for so long, in ticks (start value).
     */
    static final int PATIENCE_TICKS = 200;

    /**
     * Who comes out of a gap and stops on its way lets the next herd in after so many ticks (start
     * value). The herd that waits needs up to 60 ticks to step aside for it.
     */
    static final int LEAVE_TICKS = 100;

    /**
     * A herd that has got the turn waits until the last one of the other herd is past it. Its time
     * does not run meanwhile, but for so many ticks at most (start value): an animal that walks to
     * and fro behind the gap must not hold the turn for good. It holds the next herd for so many
     * ticks too, from when it came no farther out.
     */
    static final int WAY_OUT_TICKS = 300;

    /**
     * A leader that may go on asks for a new path first, and keeps its turn for so many ticks
     * without one (start value). It has the path within some ticks, more when many animals want
     * one.
     */
    static final int NEW_PATH_TICKS = 100;

    /** A gap is forgotten after so many ticks in which nobody uses it (start value). */
    static final int IDLE_TICKS = 200;

    /** The trunk of the longest animal reaches less far from its middle, in blocks. */
    private static final double LONGEST_REACH = 5;

    /** Two narrow places so near to each other are one gap, in blocks (start value). */
    private static final double SAME_GAP_BLOCKS = 2;

    /** Half the step from one place of a path to the next, slanted ones too, in blocks. */
    private static final double HALF_STEP = 0.75;

    /** An animal so near to a place of its path is right beside it, in blocks. */
    private static final double BESIDE_BLOCKS = 1;

    /**
     * A member so near a gap that its leader has passed still wants to come through, in blocks
     * (start value). One that is farther off comes later, and nobody waits for it.
     */
    private static final double COMING_BLOCKS = 16;

    /** The herd that waits opens a lane of this length before the gap, in blocks (start value). */
    private static final double LANE_BLOCKS = 20;

    /** The place of a member on the trail is looked for this far on both sides of the gap. */
    private static final double PROJECT_WINDOW = 12;

    /**
     * A leader that came so much nearer to the gap gets on, in blocks. So does an animal on its way
     * out that came so much farther from it.
     */
    private static final double NEARER_BLOCKS = 0.5;

    /**
     * Weak keys, as in {@link LevelBodies}: no value may reach its level, so no entity lies here.
     */
    private static final Map<ServerLevel, GapTurns> BY_LEVEL = new WeakHashMap<>();

    private final List<Gap> gaps = new ArrayList<>();

    /** The gap of each block in which a body stands in one, as {@link BlockPos#asLong}. */
    private final Long2ObjectOpenHashMap<Gap> gapsByCell = new Long2ObjectOpenHashMap<>();

    /** The herds whose leader stands before a gap, or stood there and is on its way in. */
    private final Map<DinoGroup, Wait> waits = new HashMap<>();

    /** The way that each herd before a gap leaves free for the one that comes out. */
    private final Map<DinoGroup, KeptLane> lanes = new HashMap<>();

    /** The last tick in which an animal on a path was held before a gap. */
    private final Object2LongOpenHashMap<UUID> heldTicks = new Object2LongOpenHashMap<>();

    GapTurns() {
        this.heldTicks.defaultReturnValue(DinoGroup.UNSET);
    }

    // The questions of the herd code.

    /**
     * Returns whether a herd may go into the gap at a place now: another herd does not have its
     * turn there. True for a place that is in no gap.
     *
     * @param gap a place in the gap
     */
    static boolean mayEnter(ServerLevel level, DinoGroup herd, BlockPos gap) {
        GapTurns turns = BY_LEVEL.get(level);
        Gap at = turns == null ? null : turns.gapAt(gap.getX(), gap.getY(), gap.getZ());
        return at == null || at.mayEnter(herd, WAIT_BLOCKS);
    }

    /**
     * Returns whether an animal on a path stands before a gap in this tick, because another herd
     * goes first.
     */
    static boolean isHeld(Dinosaur animal) {
        if (!(animal.level() instanceof ServerLevel level)) {
            return false;
        }
        GapTurns turns = BY_LEVEL.get(level);
        // The look can come before the tick of the leader.
        return turns != null
                && turns.heldTicks.getLong(animal.getUUID()) >= level.getGameTime() - 1;
    }

    /**
     * One tick of a leader on a journey: every {@value #LOOK_TICKS} ticks it looks for a gap on its
     * way and asks for its turn there.
     *
     * @return whether the leader has to stand in this tick
     */
    static boolean holdsLeader(ServerLevel level, Dinosaur leader, DinoGroup herd) {
        GapTurns turns = BY_LEVEL.computeIfAbsent(level, key -> new GapTurns());
        long now = level.getGameTime();
        Wait wait = turns.waits.get(herd);
        boolean isOld = wait != null && !wait.isOf(leader, now);
        if (isOld || (now + leader.getId()) % LOOK_TICKS == 0) {
            wait = turns.look(level, leader, herd, now);
        }
        if (wait == null || !wait.isStanding()) {
            return false;
        }
        turns.heldTicks.put(leader.getUUID(), now);
        return true;
    }

    /** Returns whether the leader of a herd stood before a gap at its last look. */
    static boolean isLeaderWaiting(ServerLevel level, Dinosaur leader, DinoGroup herd) {
        GapTurns turns = BY_LEVEL.get(level);
        Wait wait = turns == null ? null : turns.waits.get(herd);
        return wait != null && wait.isStanding() && wait.isOf(leader, level.getGameTime());
    }

    /**
     * Returns whether a herd is on its way through a gap: its leader has it right ahead or is in
     * it, or the herd has the turn and another one waits. Its leader does not slow down for
     * stragglers then, because all behind it, and the other herd, would wait longer.
     */
    static boolean isPassing(ServerLevel level, DinoGroup herd) {
        GapTurns turns = BY_LEVEL.get(level);
        if (turns == null) {
            return false;
        }
        for (Gap gap : turns.gaps) {
            if (gap.isPassedBy(herd, level.getGameTime())) {
                return true;
            }
        }
        return false;
    }

    /** Returns whether a member that steers to a point has to stand before a gap in this tick. */
    static boolean holdsSteering(ServerLevel level, Body self, double toX, double toZ) {
        GapTurns turns = BY_LEVEL.get(level);
        if (turns == null || turns.gaps.isEmpty()) {
            return false;
        }
        if (turns.isIn(self)) {
            return false;
        }
        KeptLane kept = turns.lanes.get(self.herd());
        if (kept != null && kept.closes(toX, toZ, level.getGameTime())) {
            // It would only be asked to step aside again.
            return true;
        }
        double dx = toX - self.x();
        double dz = toZ - self.z();
        double length = Math.hypot(dx, dz);
        if (length < HerdSteering.ARRIVED) {
            return false;
        }
        // Not past the point to which it steers.
        double last = Math.min(waitReach(self), length + waitReach(self) - WAIT_BLOCKS);
        for (double blocks = 1; blocks < last + 1; blocks++) {
            double part = Math.min(blocks, last) / length;
            Gap gap = turns.gapAt(self.x() + dx * part, self.y(), self.z() + dz * part);
            if (gap != null) {
                return turns.refuses(level, gap, self);
            }
        }
        return false;
    }

    /** Returns whether a member that walks on a path has to stand before a gap in this tick. */
    static boolean holdsWalk(ServerLevel level, Dinosaur member) {
        GapTurns turns = BY_LEVEL.get(level);
        Path path = member.getNavigation().getPath();
        if (turns == null || turns.gaps.isEmpty() || path == null || path.isDone()) {
            return false;
        }
        Body self = LevelBodies.of(level).bodyOf(member.getUUID());
        if (self == null || turns.isIn(self)) {
            return false;
        }
        Vec3 from = member.position();
        double blocks = 0;
        for (int i = placeAhead(member, path); i < path.getNodeCount(); i++) {
            Vec3 place = path.getEntityPosAtNode(member, i);
            blocks += place.subtract(from).horizontalDistance();
            if (blocks > waitReach(self) + HALF_STEP) {
                return false;
            }
            Gap gap = turns.gapAt(place.x, place.y, place.z);
            if (gap != null) {
                boolean isRefused = turns.refuses(level, gap, self);
                if (isRefused) {
                    turns.heldTicks.put(self.id(), level.getGameTime());
                }
                return isRefused;
            }
            from = place;
        }
        return false;
    }

    /**
     * Whether a member of a herd that comes to a gap has to wait there now. The leader of the herd
     * with the turn can be far away, dead or at rest, so the member looks whose turn it is when
     * nobody else did so for some ticks, also when the turn is its own. It also sees that its herd
     * leaves the way out free: the leader can be through already. A refusal is no use of the gap.
     */
    private boolean refuses(ServerLevel level, Gap gap, Body self) {
        long now = level.getGameTime();
        DinoGroup herd = self.herd();
        double away = gap.blocksTo(self.x(), self.z());
        if (gap.memberComes(herd, now)) {
            gap.settle(level, this, LevelBodies.of(level), now);
        }
        if (gap.mayEnter(herd, away)) {
            gap.lastUse = now;
            return false;
        }
        gap.visitOf(herd).noteRefused(now);
        this.keepLane(level, gap, self, now);
        return true;
    }

    /**
     * Whether an animal is in a gap, so that it goes on and leaves it free. Its middle counts: one
     * that has only its chest in the opening can still step back, and it stands in the way out.
     */
    private boolean isIn(Body self) {
        return this.gapAt(self.x(), self.y(), self.z()) != null;
    }

    /**
     * The place of a path to which an animal comes next. The next one of the path can be far ahead:
     * on open ground it walks straight there, and a gap can lie on the way. A place that it has
     * passed does not count: else one that has just come out of a gap still has it ahead.
     */
    private static int placeAhead(Dinosaur animal, Path path) {
        Vec3 from = animal.position();
        int nearest = path.getNextNodeIndex();
        Vec3 place = path.getEntityPosAtNode(animal, nearest);
        while (nearest > 0) {
            Vec3 before = path.getEntityPosAtNode(animal, nearest - 1);
            if (before.distanceToSqr(from) >= place.distanceToSqr(from)) {
                break;
            }
            nearest--;
            place = before;
        }
        if (nearest + 1 == path.getNodeCount()) {
            return nearest;
        }
        boolean isPast =
                isPast(from, place, path.getEntityPosAtNode(animal, nearest + 1))
                        || nearest > 0
                                && isOutBeside(
                                        from, path.getEntityPosAtNode(animal, nearest - 1), place);
        return isPast ? nearest + 1 : nearest;
    }

    /**
     * Whether an animal is past a place of its path, on the way to the one after it. The edge of a
     * gap is such a place: right behind it the leader must not ask for the gap again, or its herd
     * no longer counts as coming behind it and loses the turn.
     */
    static boolean isPast(Vec3 animal, Vec3 place, Vec3 next) {
        return animal.subtract(place).dot(next.subtract(place).horizontal()) > 0;
    }

    /**
     * Whether an animal right beside a place of its path is past it on the way that led there.
     * Where the path turns at the edge of a gap, one that comes out on the outer side of the turn
     * is not {@link #isPast} yet.
     */
    static boolean isOutBeside(Vec3 animal, Vec3 before, Vec3 place) {
        return animal.subtract(place).horizontalDistanceSqr() < BESIDE_BLOCKS * BESIDE_BLOCKS
                && isPast(animal, place, place.add(place.subtract(before)));
    }

    /** How far from the middle of a body the opening is when the body has to stop before it. */
    private static double waitReach(Body body) {
        return body.reach(body.spine().chestReach()) + WAIT_BLOCKS;
    }

    // The look of a leader.

    /**
     * Looks for the next gap on the path of the leader, and settles whose turn it is there.
     *
     * @return how the leader waits or was let go, or null when it has not stopped before a gap
     */
    private @Nullable Wait look(ServerLevel level, Dinosaur leader, DinoGroup herd, long now) {
        this.forgetIdle(level, now);
        Wait before = this.waits.remove(herd);
        if (before != null && !before.isOf(leader, now)) {
            before = null;
        }
        Wait wait = this.waitAhead(level, leader, herd, before, now);
        if (wait != null) {
            this.waits.put(herd, wait);
        }
        boolean isStanding = wait != null && wait.isStanding();
        if (before != null && before.walk() != null && !isStanding) {
            before.walk().giveBack(leader);
        }
        return wait;
    }

    private @Nullable Wait waitAhead(
            ServerLevel level, Dinosaur leader, DinoGroup herd, @Nullable Wait before, long now) {
        LevelBodies bodies = LevelBodies.of(level);
        Body self = bodies.bodyOf(leader.getUUID());
        if (self == null
                || HerdNeeds.isDown(leader)
                || leader.waterMode() == WaterMotion.Mode.SWIM) {
            return null;
        }
        Gap inside = this.gapAt(self.x(), self.y(), self.z());
        if (inside != null) {
            inside.visitOf(herd).leaderIsInside(herd, now);
            inside.settle(level, this, bodies, now);
            return null;
        }

        double chest = self.reach(self.spine().chestReach());
        Path path = leader.getNavigation().getPath();
        boolean hasPath = path != null && !path.isDone();
        // It has stepped aside meanwhile, so its way to the gap is longer.
        double aside = before == null ? 0 : before.stop().distanceTo(leader.position());
        double farthest = LOOK_BLOCKS + chest + aside;
        Ahead ahead = hasPath ? this.findAhead(level, leader, herd, path, farthest) : null;
        if (!hasPath && before != null && before.asksWithoutPath(leader, now)) {
            // Its leg is given up, or it has no new one yet: it is where it stopped.
            ahead = new Ahead(before.gap(), before.blocks());
        }
        if (ahead == null) {
            return null;
        }
        Gap gap = ahead.gap();
        boolean stands =
                this.hasToStand(level, gap, self, ahead.blocks() - chest, before != null, now);
        if (!stands && before == null) {
            return null;
        }
        long goTick = DinoGroup.UNSET;
        if (!stands) {
            goTick = before.isStanding() ? now : before.goTick();
        }
        return new Wait(
                gap,
                ahead.blocks(),
                before == null ? leader.position() : before.stop(),
                leader.getId(),
                now,
                goTick,
                stands ? NeedWalk.of(leader, before) : null);
    }

    /**
     * The leader of a herd asks for the turn at the gap ahead. The herd leaves the way out free.
     *
     * @param blocks the way from its chest to the opening
     * @param hasStopped whether it has stopped before this gap already
     * @return whether it has to stand now
     */
    private boolean hasToStand(
            ServerLevel level, Gap gap, Body self, double blocks, boolean hasStopped, long now) {
        DinoGroup herd = self.herd();
        Visit visit = gap.visitOf(herd);
        visit.ask(now, blocks);
        gap.settle(level, this, LevelBodies.of(level), now);
        double away = gap.blocksTo(self.x(), self.z());
        boolean mayEnter = gap.mayEnter(herd, away);
        visit.passLine(mayEnter, blocks);
        if (!mayEnter) {
            visit.noteRefused(now);
        }
        // One that waits does so until its turn: it does not step back into the way out before.
        boolean stands = gap.stopsLeader(herd, blocks, away) || hasStopped && !mayEnter;
        if (stands || gap.leavingBefore(herd, LANE_BLOCKS) != null) {
            // Also when it goes: its mates behind it stay aside until the last one is past them.
            this.keepLane(level, gap, self, now);
        }
        return stands;
    }

    /**
     * A gap ahead on a path.
     *
     * @param blocks the way along the path from the middle of the leader to the opening
     */
    private record Ahead(Gap gap, double blocks) {}

    /**
     * How the leader of a herd waits before a gap. When it is let go, it keeps asking for the turn
     * until it is in the gap, also while it has no new path: else its herd wants nothing for a
     * moment, and loses the turn that it has just got.
     *
     * @param blocks its way from its middle to the opening at the last look with a path
     * @param stop where it stopped
     * @param lookTick its last look
     * @param goTick the look that let it go; unset while it stands
     */
    private record Wait(
            Gap gap,
            double blocks,
            Vec3 stop,
            int leaderId,
            long lookTick,
            long goTick,
            @Nullable NeedWalk walk) {
        /** Whether this leader waits still. One whose journey ended meanwhile does not. */
        boolean isOf(Dinosaur leader, long now) {
            return this.leaderId == leader.getId() && now - this.lookTick <= LOOK_TICKS;
        }

        boolean isStanding() {
            return this.goTick == DinoGroup.UNSET;
        }

        /** An open search for a leg always ends: with a path, or with the end of the journey. */
        boolean asksWithoutPath(Dinosaur leader, long now) {
            return this.isStanding()
                    || leader.legSearch().isOpen()
                    || now - this.goTick < NEW_PATH_TICKS;
        }

        Wait at(Gap joined) {
            return new Wait(
                    joined,
                    this.blocks,
                    this.stop,
                    this.leaderId,
                    this.lookTick,
                    this.goTick,
                    this.walk);
        }
    }

    /**
     * The walk to food or water that a leader had when it stopped. It can end while the leader
     * stands, and then the leader gets it back. It names a place, never an entity.
     */
    private record NeedWalk(BlockPos goal, float speed, int closeEnough) {
        static @Nullable NeedWalk of(Dinosaur leader, @Nullable Wait before) {
            WalkTarget walk = BrainUtil.getMemory(leader, MemoryModuleType.WALK_TARGET);
            if (walk == null) {
                return before == null ? null : before.walk();
            }
            if (leader.legSearch().isLeg(walk)) {
                return null;
            }
            return new NeedWalk(
                    walk.getTarget().currentBlockPosition(),
                    walk.getSpeedModifier(),
                    walk.getCloseEnoughDist());
        }

        void giveBack(Dinosaur leader) {
            if (!BrainUtil.hasMemory(leader, MemoryModuleType.WALK_TARGET)) {
                BrainUtil.setMemory(
                        leader,
                        MemoryModuleType.WALK_TARGET,
                        new WalkTarget(this.goal, this.speed, this.closeEnough));
            }
        }
    }

    // The way out for the other herd.

    /**
     * The way on which another herd comes out of a gap: the line from the gap to where that herd
     * goes. The herd that waits leaves it free.
     *
     * @param exit where the gap ends
     * @param way its unit direction
     * @param from how far behind the exit it begins, in blocks: the last one is past that place
     * @param clear how far beside its middle it is free, in blocks
     */
    record Lane(Vec3 exit, Vec3 way, double from, double clear) {
        double along(double x, double z) {
            return (x - this.exit.x) * this.way.x + (z - this.exit.z) * this.way.z;
        }

        /** How far beside the middle a place lies; above 0 to the left of the way. */
        double beside(double x, double z) {
            return (z - this.exit.z) * this.way.x - (x - this.exit.x) * this.way.z;
        }

        boolean covers(double x, double z) {
            return this.isBeside(x, z) && Math.abs(this.beside(x, z)) < this.clear;
        }

        /** Whether a place lies in the lane or beside it. */
        boolean isBeside(double x, double z) {
            double along = this.along(x, z);
            return along > this.from && along < LANE_BLOCKS;
        }
    }

    /**
     * The lane that a herd leaves free.
     *
     * @param lane the way out of the other herd, or null when that one goes another way
     * @param lookTick the last tick in which one of the herd had to wait and looked
     */
    private record KeptLane(@Nullable Lane lane, long lookTick) {
        /** Whether a place lies in the lane. */
        boolean closes(double x, double z, long now) {
            return this.lane != null && now - this.lookTick <= LOOK_TICKS && this.lane.covers(x, z);
        }
    }

    /** One of a herd has to wait: the herd leaves the way out free. It looks once per 5 ticks. */
    private void keepLane(ServerLevel level, Gap gap, Body self, long now) {
        KeptLane kept = this.lanes.get(self.herd());
        if (kept != null && now - kept.lookTick() < LOOK_TICKS) {
            return;
        }
        Lane lane = laneBefore(level, gap, self);
        if (lane != null) {
            this.clear(level, self.herd(), lane);
        }
        this.lanes.put(self.herd(), new KeptLane(lane, now));
    }

    /**
     * Returns the lane before a gap, or null when the other herd does not come out on this side.
     */
    private static @Nullable Lane laneBefore(ServerLevel level, Gap gap, Body self) {
        DinoGroup other = gap.comingOut(self.herd());
        Dinosaur otherLeader = other == null ? null : GroupManager.leaderOf(other, level);
        if (otherLeader == null) {
            return null;
        }
        Vec3 exit = gap.placeNearest(self.x(), self.z());
        // The members of a herd whose journey has ended still come out: straight on, then.
        Vec3 goal =
                other.journeyActive()
                        ? new Vec3(other.journeyX(), 0, other.journeyZ())
                        : exit.add(gap.outward(self.x(), self.z()));
        Vec3 way = new Vec3(goal.x - exit.x, 0, goal.z - exit.z).normalize();
        // An animal that has stepped aside looks away from the way: its hip is the nearest part.
        double clear =
                self.reach(self.spine().hipReach())
                        + otherLeader.spacingWidth() / 2
                        + HerdSpacing.GAP
                        + CrowdRelief.SIDE_STEP_MARGIN;
        Lane lane = new Lane(exit, way, gap.laneStart(self.herd()), clear);
        return lane.along(self.x(), self.z()) > 0 ? lane : null;
    }

    /**
     * Each member in the lane steps aside, and one that stands right beside it on its way makes
     * room for it. The others stay.
     */
    private void clear(ServerLevel level, DinoGroup herd, Lane lane) {
        List<InLane> members = this.membersInLane(level, herd, lane);
        settleLane(members, lane.clear());
        for (InLane member : members) {
            Dinosaur animal =
                    member.stepsAside() ? GroupManager.resolve(level, member.body.id()) : null;
            if (animal != null) {
                stepAside(animal, lane.exit(), lane.way(), member.wanted);
            }
        }
    }

    /**
     * Settles how far beside the middle of the lane each member has to stand.
     *
     * @param members the members beside the lane, the nearest to its middle first
     * @param clear how far beside it the lane is free
     */
    static void settleLane(List<InLane> members, double clear) {
        for (int i = 0; i < members.size(); i++) {
            InLane member = members.get(i);
            member.wanted = Math.max(clear, member.blocks);
            for (InLane nearer : members.subList(0, i)) {
                // A mate that stays where it is needs no room.
                if (nearer.stepsAside() && nearer.isBefore(member)) {
                    member.wanted = Math.max(member.wanted, nearer.wanted + nearer.length);
                }
            }
        }
    }

    private static void stepAside(Dinosaur animal, Vec3 exit, Vec3 way, double blocks) {
        if (!(animal.getMoveControl() instanceof HerdMoveControl control)
                || control.sideStepping()
                || control.lyingDown()) {
            return;
        }
        if (animal.getNavigation().isInProgress()) {
            // Only a step for another herd leaves a path in use, such as the walk of a leader to
            // water.
            control.askToMakeWay(
                    animal.level().getGameTime(),
                    new CrowdRelief.MakeWayAsk(exit.x, exit.z, way.x, way.z, blocks, false, true));
        } else {
            control.requestSideStepOutOf(exit.x, exit.z, way.x, way.z, blocks);
        }
    }

    /** The members beside the way out, the nearest to its middle first. */
    private List<InLane> membersInLane(ServerLevel level, DinoGroup herd, Lane lane) {
        List<InLane> members = new ArrayList<>();
        HerdBodies bodies = LevelBodies.of(level).partOf(herd);
        for (int i = 0; i < bodies.count(); i++) {
            Body body = LevelBodies.of(level).bodyOf(bodies.id(i));
            if (lane.isBeside(body.x(), body.z())) {
                double along = lane.along(body.x(), body.z());
                members.add(new InLane(body, along, lane.beside(body.x(), body.z())));
            }
        }
        members.sort(Comparator.comparingDouble(member -> member.blocks));
        return members;
    }

    /** A member of the herd that waits, beside the way out of the other one. */
    static final class InLane {
        private final Body body;
        private final double along;

        /** On which side of the way it steps aside, as {@link HerdSpacing#sideStep} has it. */
        private final boolean isLeft;

        /** How far beside the middle of the way it stands, and where it has to stand. */
        private final double blocks;

        private double wanted;

        /** The step from one trunk to the next one behind it, and to the next one beside it. */
        private final double length;

        private final double width;

        InLane(Body body, double along, double beside) {
            this.body = body;
            this.length = body.reach(body.spine().trunkLength()) + HerdSpacing.GAP;
            this.width = 2 * body.reach(body.spine().halfWidth()) + HerdSpacing.GAP;
            this.along = along;
            this.isLeft = beside >= 0;
            this.blocks = Math.abs(beside);
        }

        double blocks() {
            return this.blocks;
        }

        /** How far beside the middle of the lane it has to stand ({@link #settleLane}). */
        double wanted() {
            return this.wanted;
        }

        /** Whether it stands too near to the middle of the lane. */
        boolean stepsAside() {
            return this.wanted > this.blocks;
        }

        /** Whether another one stands behind this one on its way aside. */
        boolean isBefore(InLane farther) {
            return this.isLeft == farther.isLeft
                    && Math.abs(this.along - farther.along) < this.width;
        }
    }

    /**
     * Finds the first gap that begins within {@link #LOOK_BLOCKS} of the chest of the leader, and
     * notes all of its places to the end of the path. So the herd at its other end finds the same
     * gap.
     *
     * @param lastStart the longest way to the opening, from the middle of the leader
     */
    private @Nullable Ahead findAhead(
            ServerLevel level, Dinosaur leader, DinoGroup herd, Path path, double lastStart) {
        BodyFit fit = herd.fit();
        List<Place> places = new ArrayList<>();
        Vec3 from = leader.position();
        double blocks = 0;
        double start = 0;
        for (int i = placeAhead(leader, path); i < path.getNodeCount(); i++) {
            Vec3 at = path.getEntityPosAtNode(leader, i);
            blocks += at.subtract(from).horizontalDistance();
            boolean isOver =
                    places.isEmpty()
                            ? blocks > lastStart
                            : at.subtract(places.getLast().at()).horizontalDistance()
                                    > SAME_GAP_BLOCKS;
            if (isOver) {
                break;
            }
            // The way there from the place before: the leader itself can stand beside its path.
            Vec3 step =
                    at.subtract(i > 0 ? path.getEntityPosAtNode(leader, i - 1) : from).horizontal();
            from = at;
            if (step.lengthSqr() < 1.0E-6) {
                continue;
            }
            Place place = this.narrowPlace(level, leader, fit, at, step.normalize());
            if (place != null) {
                start = places.isEmpty() ? blocks : start;
                places.add(place);
            }
        }
        return places.isEmpty()
                ? null
                : new Ahead(this.gapWith(places), Math.max(0, start - HALF_STEP));
    }

    /**
     * One narrow place of a gap.
     *
     * @param at where the middle of a body comes through
     * @param dirX the unit direction of the way
     * @param dirZ the unit direction of the way
     * @param reach how far beside the way a body can stand there, in blocks
     */
    record Place(Vec3 at, double dirX, double dirZ, double reach) {}

    /**
     * Returns a place of a path when it is narrow, else null: the room of both sides together is
     * too small for a second animal of that size. A place at one wall with open ground on its other
     * side is not narrow. Deep water beside a path in water is no wall. A place in a gap that
     * another herd found is one for this herd too, also when its animals are smaller.
     */
    private @Nullable Place narrowPlace(
            ServerLevel level, Dinosaur leader, BodyFit fit, Vec3 at, Vec3 dir) {
        double width = leader.spacingWidth();
        double need = width + HerdSpacing.TIGHT_GAP;
        double room = need;
        if (!Double.isNaN(fit.standY(level, leader, at.x, at.y, at.z, Footing.WADE))) {
            room = fit.sideRoom(level, leader, at.x, at.y, at.z, -dir.z, dir.x, need);
            if (room < need) {
                room += fit.sideRoom(level, leader, at.x, at.y, at.z, dir.z, -dir.x, need);
            }
        } else if (RoomFills.isInOpenGate(level, leader, fit, at.x, at.y, at.z)) {
            room = sideRoomInGate(level, leader, fit, at, -dir.z, dir.x, need);
            if (room < need) {
                room += sideRoomInGate(level, leader, fit, at, dir.z, -dir.x, need);
            }
        }
        if (room >= need && this.gapAt(at.x, at.y, at.z) == null) {
            return null;
        }
        return new Place(at, dir.x, dir.z, width / 2 + 1);
    }

    /**
     * The room beside a body in an open gate, as {@link BodyFit#sideRoom} measures it on the
     * ground. A second open gate beside the first one is room too.
     */
    private static double sideRoomInGate(
            ServerLevel level,
            Dinosaur leader,
            BodyFit fit,
            Vec3 at,
            double sideX,
            double sideZ,
            double need) {
        double room = 0;
        while (room < need) {
            double next = room + BodyFit.SIDE_ROOM_STEP;
            double x = at.x + sideX * next;
            double z = at.z + sideZ * next;
            if (!fit.canStand(level, leader, x, at.y, z, Footing.WADE)
                    && !RoomFills.isInOpenGate(level, leader, fit, x, at.y, z)) {
                break;
            }
            room = next;
        }
        return room;
    }

    // The gaps of a level.

    /** The gap in whose places a body stands, or null: its middle, its chest or its hip. */
    private @Nullable Gap gapOf(Body body) {
        double yaw = Math.toRadians(body.yaw());
        double headingX = -Math.sin(yaw);
        double headingZ = Math.cos(yaw);
        double chest = body.reach(body.spine().chestReach());
        double hip = -body.reach(body.spine().hipReach());
        Gap gap = this.gapAt(body.x(), body.y(), body.z());
        if (gap == null) {
            gap = this.gapAt(body.x() + headingX * chest, body.y(), body.z() + headingZ * chest);
        }
        return gap != null
                ? gap
                : this.gapAt(body.x() + headingX * hip, body.y(), body.z() + headingZ * hip);
    }

    /** The gap at a place, or null. One read of the map. */
    @Nullable
    Gap gapAt(double x, double y, double z) {
        return this.gapsByCell.get(BlockPos.asLong(Mth.floor(x), Mth.floor(y), Mth.floor(z)));
    }

    /** Returns the gap to which narrow places belong, a new one when none is near. */
    Gap gapWith(List<Place> places) {
        Gap found = null;
        for (Iterator<Gap> each = this.gaps.iterator(); each.hasNext(); ) {
            Gap gap = each.next();
            if (!gap.isNear(places)) {
                continue;
            }
            if (found == null) {
                found = gap;
            } else {
                // The new places join two gaps. The one that is known longer keeps its turn.
                each.remove();
                this.addPlaces(found, gap.places);
                Gap joined = found;
                // Also the cells of a place that was in both gaps, which is not added again.
                this.gapsByCell.replaceAll((cell, owner) -> owner == gap ? joined : owner);
                this.waits.replaceAll((herd, wait) -> wait.gap() == gap ? wait.at(joined) : wait);
            }
        }
        if (found == null) {
            found = new Gap();
            this.gaps.add(found);
        }
        this.addPlaces(found, places);
        return found;
    }

    private void addPlaces(Gap gap, List<Place> places) {
        for (Place place : places) {
            if (this.gapAt(place.at().x, place.at().y, place.at().z) == gap) {
                continue;
            }
            if (!gap.hasPlaceIn(BlockPos.containing(place.at()))) {
                gap.places.add(place);
                gap.minY = Math.min(gap.minY, place.at().y);
                gap.maxY = Math.max(gap.maxY, place.at().y);
            }
            // Also for a place that it has: a wide gap beside it can have taken the cells.
            this.addCells(gap, place);
        }
    }

    /**
     * Notes the cells from side to side of the way, for the length of one step of it, and some rows
     * over and under them. A gap on another floor has rows of its own.
     */
    private void addCells(Gap gap, Place place) {
        int around = Mth.ceil(place.reach());
        int blockX = Mth.floor(place.at().x);
        int row = Mth.floor(place.at().y);
        int blockZ = Mth.floor(place.at().z);
        for (int x = blockX - around; x <= blockX + around; x++) {
            for (int z = blockZ - around; z <= blockZ + around; z++) {
                double dx = x + 0.5 - place.at().x;
                double dz = z + 0.5 - place.at().z;
                double along = Math.abs(dx * place.dirX() + dz * place.dirZ());
                double beside = Math.abs(dz * place.dirX() - dx * place.dirZ());
                if (along <= HALF_STEP && beside <= place.reach()) {
                    for (int y = row - Gap.ROWS_OFF; y <= row + Gap.ROWS_OFF; y++) {
                        this.gapsByCell.put(BlockPos.asLong(x, y, z), gap);
                    }
                }
            }
        }
    }

    private void forgetIdle(ServerLevel level, long now) {
        for (Gap gap : this.gaps) {
            if (gap.isIdle(now)) {
                // Nobody asked, but one that a mate holds in the gap asks nothing: without the gap
                // the other herd would come into its way out.
                gap.settle(level, this, LevelBodies.of(level), now);
            }
        }
        if (this.gaps.removeIf(gap -> gap.isIdle(now))) {
            this.gapsByCell.values().removeIf(gap -> !this.gaps.contains(gap));
            this.waits.values().removeIf(wait -> !this.gaps.contains(wait.gap()));
        }
        // A herd that is gone never looks again.
        this.waits.values().removeIf(wait -> now - wait.lookTick() > IDLE_TICKS);
        this.lanes.values().removeIf(kept -> now - kept.lookTick() > IDLE_TICKS);
        this.heldTicks.values().removeIf(tick -> now - tick > IDLE_TICKS);
    }

    /** One gap: its places, the herds that want to go through, and whose turn it is. */
    static final class Gap {
        /** A body with its feet more rows above or below a place of the gap is not in it. */
        private static final int ROWS_OFF = 2;

        private final List<Place> places = new ArrayList<>();
        private double minY = Double.POSITIVE_INFINITY;
        private double maxY = Double.NEGATIVE_INFINITY;

        /** The last tick in which the herd with the turn used the gap. */
        private long lastUse;

        private long settledTick = DinoGroup.UNSET;
        private final Map<DinoGroup, Visit> visits = new HashMap<>();
        private final Turn turn = new Turn();

        boolean isIdle(long now) {
            return now - this.lastUse >= IDLE_TICKS;
        }

        /** Whether one of the places lies in a block. */
        private boolean hasPlaceIn(BlockPos block) {
            for (Place place : this.places) {
                if (block.equals(BlockPos.containing(place.at()))) {
                    return true;
                }
            }
            return false;
        }

        /** Whether one of the places is so near to one of this gap that they are one gap. */
        boolean isNear(List<Place> others) {
            for (Place place : this.places) {
                for (Place other : others) {
                    if (place.at().distanceTo(other.at()) <= SAME_GAP_BLOCKS) {
                        return true;
                    }
                }
            }
            return false;
        }

        Vec3 placeNearest(double x, double z) {
            Vec3 nearest = this.places.getFirst().at();
            for (Place place : this.places) {
                if (Math.hypot(place.at().x - x, place.at().z - z)
                        < Math.hypot(nearest.x - x, nearest.z - z)) {
                    nearest = place.at();
                }
            }
            return nearest;
        }

        Visit visitOf(DinoGroup herd) {
            return this.visits.computeIfAbsent(herd, key -> new Visit());
        }

        /**
         * A member comes to the gap.
         *
         * @return whether it has to look whose turn it is, because nobody did so for some ticks. It
         *     does so in its own turn too: with both leaders through nobody else looks, and the
         *     turn would stay where it is for good
         */
        boolean memberComes(DinoGroup herd, long now) {
            this.visitOf(herd).noteMember(now);
            return this.settledTick == DinoGroup.UNSET || now - this.settledTick >= LOOK_TICKS;
        }

        /** How far a place is from the nearest place of the gap, in blocks. */
        double blocksTo(double x, double z) {
            Vec3 place = this.placeNearest(x, z);
            return Math.hypot(place.x - x, place.z - z);
        }

        /** The direction in which the gap leads out on the side of a place. */
        Vec3 outward(double x, double z) {
            Vec3 exit = this.placeNearest(x, z);
            for (Place place : this.places) {
                if (place.at().equals(exit)) {
                    Vec3 way = new Vec3(place.dirX(), 0, place.dirZ());
                    return way.x * (x - exit.x) + way.z * (z - exit.z) < 0 ? way.reverse() : way;
                }
            }
            return Vec3.ZERO;
        }

        /**
         * Whether an animal may go in now. It is the turn of its herd, and the last one of the
         * other herd is out and past it: else the two would meet on the way.
         *
         * @param away how far the animal is from the gap
         */
        boolean mayEnter(DinoGroup herd, double away) {
            return this.turn.first() == null
                    || this.turn.first() == herd && this.leavingBefore(herd, away) == null;
        }

        /**
         * Whether a leader has to stand. It comes up to the line {@value #WAIT_BLOCKS} blocks
         * before the gap. But while an animal of another herd is on its way out and not past it, it
         * stands where it is.
         *
         * @param blocks its way from the chest to the opening
         * @param away how far it is from the gap
         */
        boolean stopsLeader(DinoGroup herd, double blocks, double away) {
            return !this.mayEnter(herd, away)
                    && (blocks <= WAIT_BLOCKS || this.leavingBefore(herd, away) != null);
        }

        /** See {@link GapTurns#isPassing}. */
        boolean isPassedBy(DinoGroup herd, long now) {
            Visit visit = this.visits.get(herd);
            return visit != null
                    && (visit.isLeaderAt(now)
                            || this.turn.first() == herd && this.visits.size() > 1);
        }

        /** The other herd that comes through while this one waits, or null. */
        @Nullable
        DinoGroup comingOut(DinoGroup waiting) {
            if (this.turn.first() != waiting) {
                return this.turn.first();
            }
            return this.leavingBefore(waiting, LANE_BLOCKS);
        }

        /**
         * Another herd of which an animal is on its way out, in the gap or less than so many blocks
         * behind it, or null.
         */
        @Nullable
        DinoGroup leavingBefore(DinoGroup waiting, double blocks) {
            for (Map.Entry<DinoGroup, Visit> visit : this.visits.entrySet()) {
                if (visit.getKey() != waiting && visit.getValue().leavingBlocks() < blocks) {
                    return visit.getKey();
                }
            }
            return null;
        }

        /**
         * How far behind the gap the way out begins that a herd leaves free. When its own turn has
         * come, the part that the last one of the other herd is past does not count any more.
         */
        double laneStart(DinoGroup waiting) {
            if (this.turn.first() != waiting) {
                return 0;
            }
            double nearest = LANE_BLOCKS;
            for (Map.Entry<DinoGroup, Visit> visit : this.visits.entrySet()) {
                if (visit.getKey() != waiting) {
                    nearest = Math.min(nearest, visit.getValue().leavingBlocks());
                }
            }
            return nearest;
        }

        /** Looks who is in the gap and who still wants to come through, and settles the turn. */
        void settle(ServerLevel level, GapTurns turns, LevelBodies bodies, long now) {
            this.countInside(level, turns, bodies, now);
            this.visits.forEach(
                    (herd, visit) -> visit.noteComing(this.countComing(herd, visit, bodies)));
            this.settleTurn(now, herd -> Leader.of(GroupManager.leaderOf(herd, level)));
        }

        /**
         * Settles the turn when the animals of each herd are counted. A herd that is through and
         * away, or that has no leader now, is forgotten.
         */
        void settleTurn(long now, Function<DinoGroup, @Nullable Leader> leaders) {
            this.settledTick = now;
            List<Claim> claims = new ArrayList<>(this.visits.size());
            for (Iterator<Map.Entry<DinoGroup, Visit>> each = this.visits.entrySet().iterator();
                    each.hasNext(); ) {
                Map.Entry<DinoGroup, Visit> entry = each.next();
                Visit visit = entry.getValue();
                Leader leader = leaders.apply(entry.getKey());
                if (leader != null && visit.wantsThrough(now)) {
                    claims.add(visit.claim(entry.getKey(), leader.kg(), leader.id(), now));
                } else if (leader == null || visit.leavingBlocks() >= LANE_BLOCKS) {
                    each.remove();
                }
            }
            this.turn.settle(now, claims);
            this.visits.forEach((herd, visit) -> visit.noteTurn(herd == this.turn.first(), now));
            if (this.turn.first() != null) {
                this.lastUse = now;
            }
        }

        /**
         * Counts the animals of each herd in the gap, the young that follow a member too, and looks
         * how far the last one behind it is.
         */
        private void countInside(ServerLevel level, GapTurns turns, LevelBodies bodies, long now) {
            this.visits.values().forEach(Visit::startCount);
            Vec3 middle = this.places.get(this.places.size() / 2).at();
            double radius = 0;
            for (Place place : this.places) {
                radius = Math.max(radius, middle.distanceTo(place.at()));
            }
            bodies.forEachNear(
                    middle.x,
                    middle.z,
                    radius + LANE_BLOCKS,
                    body -> {
                        if (turns.gapOf(body) == this) {
                            this.visitOf(body.herd()).countInside(body.id(), body.isWalking(), now);
                            return;
                        }
                        Visit visit = this.visits.get(body.herd());
                        if (visit != null && visit.hasComeOut(body, now)) {
                            double blocks = this.blocksTo(body.x(), body.z());
                            visit.countOut(body.id(), blocks, body.isWalking(), now);
                        }
                    });
            AABB box =
                    AABB.ofSize(middle, 2 * radius, 0, 2 * radius)
                            .setMinY(this.minY)
                            .setMaxY(this.maxY)
                            .inflate(LONGEST_REACH, ROWS_OFF + 1, LONGEST_REACH);
            for (Dinosaur young :
                    level.getEntitiesOfClass(Dinosaur.class, box, Dinosaur::isYoung)) {
                DinoGroup herd = HerdYoung.herdOf(young);
                if (herd != null && turns.gapOf(LevelBodies.bodyOf(young, herd)) == this) {
                    Vec3 speed = young.getDeltaMovement();
                    boolean isWalking = GroundSpeed.moving(speed.x, speed.z);
                    this.visitOf(herd).countInside(young.getUUID(), isWalking, now);
                }
            }
        }

        /**
         * Returns how many animals of a herd come behind their leader, which has passed the gap,
         * and are not through yet.
         */
        private int countComing(DinoGroup herd, Visit visit, LevelBodies bodies) {
            if (!visit.knowsExit(herd)) {
                return 0;
            }
            int[] coming = new int[1];
            HerdBodies members = bodies.partOf(herd);
            for (int i = 0; i < members.count(); i++) {
                if (!herd.isLeader(members.id(i))
                        && visit.isExpected(
                                herd, members.id(i), bodies.bodyOf(members.id(i)).resting())
                        && this.isComing(herd, visit, members.x(i), members.z(i))) {
                    coming[0]++;
                }
            }
            HerdYoung.forEachYoung(
                    herd,
                    young ->
                            coming[0] +=
                                    herd.journeyActive()
                                                    && this.isComing(
                                                            herd, visit, young.getX(), young.getZ())
                                            ? 1
                                            : 0);
            return coming[0];
        }

        private boolean isComing(DinoGroup herd, Visit visit, double x, double z) {
            return this.blocksTo(x, z) <= COMING_BLOCKS && !visit.isBehindExit(herd, x, z);
        }
    }

    /** What decides between two leaders before a gap: the mass, and then the entity id. */
    record Leader(double kg, int id) {
        static @Nullable Leader of(@Nullable Dinosaur leader) {
            return leader == null ? null : new Leader(BodyMass.currentKg(leader), leader.getId());
        }
    }

    /** What a gap knows of one herd. */
    static final class Visit {
        /** The last tick in which the leader asked, and in which a member came to the gap. */
        private long askTick = DinoGroup.UNSET;

        private long memberTick = DinoGroup.UNSET;

        /** The last look in which the leader was in the gap. */
        private long insideTick = DinoGroup.UNSET;

        /** The way of the leader to the opening at the last ask that counted as nearer. */
        private double nearest = Double.POSITIVE_INFINITY;

        /** The leader had the turn when it came to the line, so it is on its way in. */
        private boolean isPastLine;

        private boolean getsOn;

        /** The animals in the gap at the last look, and whether one of them walks. */
        private int inside;

        private boolean isWalkingInside;

        /** The last look in which each animal in the gap or behind it walked. */
        private final Object2LongOpenHashMap<UUID> walkTicks = new Object2LongOpenHashMap<>();

        /** How far each animal has come out of the gap; again 0 for one that is in it. */
        private final Map<UUID, WayOut> waysOut = new HashMap<>();

        /** How far the last one on its way out is from the gap; 0 in the gap. */
        private double leavingBlocks = Double.POSITIVE_INFINITY;

        /** The animals that were not through at the last look. */
        private int coming;

        /** Where the leader was on its trail when it was last in the gap; NaN before that. */
        private double exitArc = Double.NaN;

        /** The journey to which the trail belongs. */
        private int journey;

        /** Since when another herd has had the turn; unset while this one has it. */
        private long waitTick = DinoGroup.UNSET;

        /** Since when this herd has had the turn; unset while another one has it. */
        private long turnTick = DinoGroup.UNSET;

        /** The last tick in which one of the herd had to wait. */
        private long refusedTick = DinoGroup.UNSET;

        /**
         * The leader asks for the turn. Call {@link #passLine} when it is settled.
         *
         * @param blocks from the chest of the leader to the opening
         */
        void ask(long now, double blocks) {
            this.askTick = now;
            this.isPastLine &= blocks <= WAIT_BLOCKS;
            this.exitArc = Double.NaN;
            if (blocks < this.nearest - NEARER_BLOCKS || blocks > this.nearest + WAIT_BLOCKS) {
                this.getsOn |= blocks < this.nearest;
                this.nearest = blocks;
            }
        }

        /**
         * Notes whether the leader goes in now. Only one that may enter passes the line; else the
         * one that comes first would take the turn from a heavier one that is on its way.
         */
        void passLine(boolean mayEnter, double blocks) {
            this.isPastLine = mayEnter && blocks <= WAIT_BLOCKS;
        }

        /** The leader is in the gap. The last such place on its trail is the exit. */
        void leaderIsInside(DinoGroup herd, long now) {
            this.insideTick = now;
            this.nearest = Double.POSITIVE_INFINITY;
            this.exitArc = herd.trail().headArc();
            this.journey = herd.journeys();
        }

        /** Whether the leader had the gap right ahead at its last look, or was in it. */
        boolean isLeaderAt(long now) {
            return this.leaderAsks(now) || isRecent(this.insideTick, now);
        }

        void startCount() {
            this.inside = 0;
            this.isWalkingInside = false;
            this.leavingBlocks = Double.POSITIVE_INFINITY;
        }

        void countInside(UUID animal, boolean isWalking, long now) {
            this.inside++;
            this.isWalkingInside |= isWalking;
            this.countOut(animal, 0, isWalking, now);
        }

        /**
         * Counts an animal on its way out. The next herd waits until it is past, also when it stops
         * for a moment: else that herd comes into its way, and none of them gets on any more. One
         * that stays there, asleep or held by a fence, holds nobody for longer than {@value
         * #LEAVE_TICKS} ticks, and one that walks to and fro there for no longer than {@value
         * #WAY_OUT_TICKS}. When its herd is through, that time does not begin again as it touches
         * the gap once more: it holds the next herd only while it is in the gap.
         *
         * @param blocks how far behind the gap it is; 0 in the gap
         */
        void countOut(UUID animal, double blocks, boolean isWalking, long now) {
            if (isWalking) {
                this.walkTicks.put(animal, now);
            }
            WayOut way = this.waysOut.get(animal);
            boolean isBack =
                    blocks == 0 && (way == null || way.farthest() == 0 || this.isAwaited(now));
            if (way == null || isBack || blocks >= way.farthest() + NEARER_BLOCKS) {
                way = new WayOut(blocks, now);
                this.waysOut.put(animal, way);
            }
            if (this.walkTicks.containsKey(animal)
                    && now - this.walkTicks.getLong(animal) < LEAVE_TICKS
                    && (blocks == 0 || now - way.tick() < WAY_OUT_TICKS)) {
                this.leavingBlocks = Math.min(this.leavingBlocks, blocks);
            }
        }

        /** Whether one of the herd still has to come through. */
        private boolean isAwaited(long now) {
            return this.leaderAsks(now) || isRecent(this.memberTick, now) || this.coming > 0;
        }

        /**
         * How far an animal has come out of the gap.
         *
         * @param farthest the blocks behind the gap at the last look that saw it get on
         * @param tick that look
         */
        private record WayOut(double farthest, long tick) {}

        /** How far the last animal on its way out is from the gap; infinite when there is none. */
        double leavingBlocks() {
            return this.leavingBlocks;
        }

        /**
         * Whether an animal that is not in the gap has come out of it: it is behind the exit of its
         * leader, or on no journey it was seen in the gap before. While its leader asks, it had
         * only its chest in the opening and stepped back.
         */
        boolean hasComeOut(Body body, long now) {
            return this.hasExit(body.herd())
                    ? this.isBehindExit(body.herd(), body.x(), body.z())
                    : !this.leaderAsks(now) && this.walkTicks.containsKey(body.id());
        }

        /** Whether the leader has passed the gap on the journey that the herd is on. */
        boolean hasExit(DinoGroup herd) {
            return this.knowsExit(herd) && herd.journeyActive();
        }

        /** Whether the exit still lies on the trail of the herd: until its next journey begins. */
        boolean knowsExit(DinoGroup herd) {
            return !Double.isNaN(this.exitArc) && this.journey == herd.journeys();
        }

        /**
         * Whether a member follows its leader through the gap. When the journey ends, only the late
         * members still do: each until it is at its slot or finds no way ({@link
         * JourneyState#followLate}), and not while it sleeps. The others graze.
         */
        boolean isExpected(DinoGroup herd, UUID member, boolean isResting) {
            return this.knowsExit(herd)
                    && (herd.journeyActive() || !isResting && herd.journey().isLate(member));
        }

        boolean isBehindExit(DinoGroup herd, double x, double z) {
            return herd.trail().project(x, z, this.exitArc, PROJECT_WINDOW) > this.exitArc;
        }

        void noteComing(int now) {
            this.getsOn |= now < this.coming || this.isWalkingInside;
            this.coming = now;
        }

        void noteTurn(boolean hasTurn, long now) {
            if (!hasTurn) {
                this.turnTick = DinoGroup.UNSET;
                this.waitTick = this.waitTick == DinoGroup.UNSET ? now : this.waitTick;
            } else if (this.turnTick == DinoGroup.UNSET) {
                this.turnTick = now;
                this.waitTick = DinoGroup.UNSET;
                this.refusedTick = DinoGroup.UNSET;
            }
        }

        /** One of the herd has to wait: for its turn, or in its turn until the way out is free. */
        void noteRefused(long now) {
            this.refusedTick = now;
        }

        /** Whether the herd has the turn and waits for the last one of the other herd. */
        private boolean waitsForWay(long now) {
            return this.turnTick != DinoGroup.UNSET
                    && now - this.turnTick < WAY_OUT_TICKS
                    && isRecent(this.refusedTick, now);
        }

        /** A member comes to the gap, or stands before it. */
        void noteMember(long now) {
            this.memberTick = now;
        }

        private boolean leaderAsks(long now) {
            return isRecent(this.askTick, now);
        }

        private static boolean isRecent(long tick, long now) {
            return tick != DinoGroup.UNSET && now - tick <= 2 * LOOK_TICKS;
        }

        boolean wantsThrough(long now) {
            return this.isAwaited(now) || this.inside > 0;
        }

        /** Returns the claim of the herd at this look, and forgets that it got on. */
        Claim claim(DinoGroup herd, double leaderKg, int leaderId, long now) {
            boolean isInside = this.inside > 0 || this.isPastLine && this.leaderAsks(now);
            long since = this.waitTick == DinoGroup.UNSET ? now : this.waitTick;
            boolean isOn = this.getsOn || this.waitsForWay(now);
            Claim claim = new Claim(herd, leaderKg, leaderId, isInside, isOn, since);
            this.getsOn = false;
            return claim;
        }
    }

    // Whose turn it is.

    /**
     * A herd that wants to go through a gap.
     *
     * @param herd the herd
     * @param leaderKg the mass of its leader
     * @param leaderId the entity id of its leader
     * @param isInside whether one of its animals is in the gap, or its leader is right before it
     * @param getsOn whether it got on since the last look: an animal came through, one in the gap
     *     walks, or the leader came nearer to the gap; also while it has the turn and waits for the
     *     last one of the other herd
     * @param waitsSince the tick since which it has waited for another herd
     */
    record Claim(
            DinoGroup herd,
            double leaderKg,
            int leaderId,
            boolean isInside,
            boolean getsOn,
            long waitsSince) {
        /** Whether this herd goes before another one when nobody has the turn. */
        private boolean goesBefore(Claim other) {
            if (this.isInside != other.isInside) {
                return this.isInside;
            }
            int byMass = Double.compare(this.leaderKg, other.leaderKg);
            return byMass != 0 ? byMass > 0 : this.leaderId < other.leaderId;
        }

        private boolean waitsLongerThan(Claim other) {
            return this.waitsSince != other.waitsSince
                    ? this.waitsSince < other.waitsSince
                    : this.goesBefore(other);
        }
    }

    /**
     * The turn at one gap. The herd with a member in the gap goes first. With nobody in it the herd
     * with the heavier leader does, and of two equal ones the one with the lower entity id. A herd
     * keeps its turn until all of it is through. When it does not get on for {@value
     * #PATIENCE_TICKS} ticks, the turn goes to the herd that has waited longest, also when an
     * animal of the first herd is still in the gap. So it does when the first herd is through and
     * more than one waits. It holds no entity and no level.
     */
    static final class Turn {
        private @Nullable DinoGroup first;

        /** A member went in, or the order has changed: a heavier herd does not take the turn. */
        private boolean isFixed;

        private long progressTick;
        private long settledTick = DinoGroup.UNSET;

        /** The herd whose turn it is, or null when nobody wants to go through. */
        @Nullable
        DinoGroup first() {
            return this.first;
        }

        /**
         * Settles the turn.
         *
         * @param claims the herds that want to go through now
         */
        void settle(long now, List<Claim> claims) {
            // Nobody waited since the last look, so the time of a wait begins now.
            boolean isNewWait =
                    claims.size() < 2
                            || this.settledTick == DinoGroup.UNSET
                            || now - this.settledTick > 2 * LOOK_TICKS;
            this.settledTick = now;
            Claim own = null;
            Claim best = null;
            Claim next = null;
            for (Claim claim : claims) {
                best = best == null || claim.goesBefore(best) ? claim : best;
                if (claim.herd() == this.first) {
                    own = claim;
                } else if (next == null || claim.waitsLongerThan(next)) {
                    next = claim;
                }
            }
            if (own == null) {
                // A heavier herd that came later does not go before those that wait already.
                boolean isHandedOn = this.first != null && claims.size() > 1;
                boolean isByWait = isHandedOn && !best.isInside();
                this.give(isByWait ? next : best, now, isHandedOn);
                return;
            }
            if (isNewWait || own.getsOn()) {
                this.progressTick = now;
            }
            this.isFixed |= own.isInside();
            if (next != null && now - this.progressTick >= PATIENCE_TICKS) {
                this.give(next, now, true);
            } else if (!this.isFixed && best != own) {
                this.give(best, now, false);
            }
        }

        private void give(@Nullable Claim next, long now, boolean fixed) {
            this.first = next == null ? null : next.herd();
            this.isFixed = fixed || next != null && next.isInside();
            this.progressTick = now;
        }
    }
}
