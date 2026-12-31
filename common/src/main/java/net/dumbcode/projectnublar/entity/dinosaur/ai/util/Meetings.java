package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.api.VehiclePart;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.dumbcode.projectnublar.entity.dinosaur.Trunk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WalkCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Curve;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.Passage.Meeting;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.Passage.Side;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.Passage.Turn;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * What an animal on a path does about another animal or a player in its way (F2.2, rule 8).
 *
 * <ul>
 *   <li><b>In open ground it goes round.</b> It sees ahead that the two would meet, and asks one
 *       new path round that place, as for a block that was set on its way ({@link PathReplan}). The
 *       path leads round all others that stand in sight too. Of two animals that walk only one does
 *       so, or both would turn aside to the same side: the one that does not go first ({@link
 *       Passage}).
 *   <li><b>In a lane it stops and waits</b> until the way is free, or until the {@link Meeting} is
 *       over: 5 seconds in which nobody got on. The clock of the order stands meanwhile, so it uses
 *       no try. Then the way failed, and the next try of the order is due. A body with no order, as
 *       a player or an animal that rests, gets the same time. It waits only for one that is on its
 *       path, or on the landing of its jump.
 *   <li><b>In a queue it waits as long as that gets on</b> ({@link QueueWait}). The 5 seconds are
 *       for two that block each other: they do not run while the one in its way waits for a third.
 *   <li><b>In a lane for one the one that does not go first backs out</b> when its whole way back
 *       is free, up to a place where it can turn aside ({@link BackOut}). The other one stops
 *       meanwhile and goes on when it is out. It stands there until that one is past. With no such
 *       way back it waits as above.
 *   <li><b>In a crowd in open ground it presses on</b> ({@link PressPast}) after a short wait for
 *       one that walks too. The push by weight moves the bodies apart.
 *   <li><b>A stroll ends</b> before a body that stands at its goal.
 * </ul>
 *
 * <p>Nobody waits for a vehicle that stands, or for a boat: the next search leads round it.
 *
 * <p>One per animal, a part of {@link AnimalWalk}. The server thread only.
 */
final class Meetings {
    /** An animal looks ahead so often, and one that waits looks for its way on. In ticks. */
    private static final int LOOK_TICKS = 5;

    private static final int WAIT_LOOK_TICKS = 10;

    /** It looks no farther ahead on its curve, in ticks. */
    private static final int MOST_TICKS = 200;

    /** The parts in which it tests its path for that, in blocks: less than any body is wide. */
    private static final double STEP_BLOCKS = 0.5;

    /** A body that went farther is not there any more, in blocks. */
    private static final double LEFT_BLOCKS = 0.5;

    /** The way of a body is taken for so long after the two would have met (a guess). */
    private static final int PASS_TICKS = 20;

    /** So much room a way round a body leaves beside it, in blocks: more than a curve keeps. */
    private static final double ROOM_BLOCKS = 0.75;

    /** With so many others that walk so near round its body it is in a crowd (start values). */
    private static final int CROWD_OTHERS = 2;

    private static final double CROWD_BLOCKS = 8;

    private final FenceAwareNavigation navigation;
    private final Dinosaur animal;
    private final OrderProgress progress;
    private final JumpEdge.TakeOffs takeOffs;
    private final Passage passage = new Passage();

    /** The game time until which it keeps the curve in use, although it would meet somebody. */
    private long keepsCurveUntil;

    /** The bodies round which the animal asked its last way, and the order that it had then. */
    private final List<Avoided> avoided = new ArrayList<>();

    private int avoidedOrder;

    /** The meeting in which the animal stands and waits, and for whom; null while it does not. */
    private @Nullable Meeting waited;

    private @Nullable Entity waitedFor;

    /** The way back that it goes for another one, or on which it was last; null before one. */
    private @Nullable Yield yield;

    /** Whether it is out on that way, and stands until the other one is past. */
    private boolean isOutside;

    /** The game time of the next look for a way on. */
    private long nextLook;

    /** How long it waited at its present place. */
    private final QueueWait queue = new QueueWait();

    /** Whether it presses past others, after it waited for one. */
    private final PressPast press = new PressPast();

    private final Sight sight;

    private boolean isPressing;

    private long nextPressLook;

    Meetings(
            FenceAwareNavigation navigation,
            Dinosaur animal,
            OrderProgress progress,
            JumpEdge.TakeOffs takeOffs) {
        this.navigation = navigation;
        this.animal = animal;
        this.progress = progress;
        this.takeOffs = takeOffs;
        this.sight = new Sight(animal);
    }

    /**
     * A body round which the ways lead.
     *
     * @param place where it was
     * @param until until this game time it goes over that ground
     */
    private record Avoided(Entity body, Vec3 place, long until, TakenWay ground) {
        private boolean isStillThere() {
            return this.body.isAlive() && this.body.position().closerThan(this.place, LEFT_BLOCKS);
        }
    }

    /** Returns what the animal settled with the others that it met. */
    Passage passage() {
        return this.passage;
    }

    /**
     * A way back for another animal. It outlasts the meeting, so it holds no animal.
     *
     * @param otherId the entity id of the other one
     * @param order the order of the animal itself
     * @param otherOrder that of the other one
     * @param place where the animal stood
     * @param from where the other one stood
     */
    private record Yield(
            Meeting meeting, int otherId, int order, int otherOrder, Vec3 place, Vec3 from) {
        /** Whether the other one went past that place and is out of the passage. */
        private boolean isPast(Dinosaur other, double blocks) {
            Vec3 way = this.place.subtract(this.from);
            return other.position().subtract(this.place).dot(way) > 0
                    && !isOtherBetweenWalls(other, blocks);
        }
    }

    // Ahead.

    /**
     * Looks as far ahead along the path as the planner does ({@link CurveLook#sight}), and asks a
     * way round a body that the animal would meet. The curve in use was free when the planner took
     * it, but the other one can have turned since.
     *
     * @param path the path in use
     * @param route the places of the path
     * @param curve the curve in use, or null for none
     * @param pace how fast the animal walks, in blocks per tick
     * @return whether the animal needs another curve to the same path
     */
    boolean lookAhead(Path path, WalkPlanner.Route route, @Nullable Curve curve, double pace) {
        // One that sets off with others looks first when all of them walk.
        if ((this.animal.tickCount + this.animal.getId()) % LOOK_TICKS != 0
                || this.animal.ownMoveControl().ownMove() <= 0) {
            return false;
        }
        this.noteWhoPassed();
        double blocks = CurveLook.sight(this.animal.ownMoveControl().limits(), pace);
        if (!SweptBody.isBodyIn(this.animal, this.animal.getBoundingBox().inflate(blocks))) {
            return false;
        }
        Ahead ahead = new Ahead(this.animal.ownMoveControl().pose(), path.getNextNodeIndex(), 0);
        Obstacle beside = null;
        if (curve != null && curve.wantedSpeed() > 0) {
            Ahead end = this.goAlong(curve, path, route);
            beside = end == null ? this.animal.sweptBody().touched() : null;
            ahead = end == null ? ahead : end;
        }
        Obstacle other = this.nextOn(path, route, ahead, pace, blocks, false);
        if (other == null) {
            this.goRoundLanding(path, route.lastPlace(path), blocks);
            return beside != null
                    && beside.isCreature()
                    && this.goesRound(beside.entity())
                    && this.mayDropCurve();
        }
        if (!other.isCreature()) {
            // The search leads round the vehicles itself.
            return false;
        }
        // Who goes first can depend on the walls, and that test of the body has its own ticks.
        double ticks = this.animal.sweptBody().ticks();
        boolean isEndTaken = other.isStanding() && this.isEndIn(other.boxes().getFirst(), path);
        if (!isEndTaken && this.goesRound(other.entity())) {
            this.goRound(other, ticks + PASS_TICKS, blocks);
        }
        return false;
    }

    /**
     * Asks a way round a body that rests where the next jump of the path lands. One that walks is
     * gone when the animal comes there, or the animal waits for it at the take-off.
     */
    private void goRoundLanding(Path path, int takeOff, double sight) {
        if (!JumpEdge.isTakeOff(path, takeOff)
                || path.getNodePos(takeOff).distToCenterSqr(this.animal.position())
                        > sight * sight) {
            return;
        }
        Obstacle other = this.takeOffs.bodyOnLanding(path, takeOff);
        if (other != null && isResting(other) && this.goesRound(other.entity())) {
            this.goRound(other, 0, sight);
        }
    }

    /** Tells each meeting where the two are, so that it hears when they are past each other. */
    private void noteWhoPassed() {
        for (Meeting meeting : this.passage.meetings()) {
            int otherId = meeting.otherThan(this.animal.getId());
            if (this.animal.level().getEntity(otherId) instanceof Dinosaur other) {
                meeting.notePlaces(
                        this.animal.getId(),
                        this.animal.position(),
                        this.turnBlocks(),
                        other.position(),
                        other.ownNavigation().meetings().turnBlocks(),
                        this.now());
            }
        }
    }

    /** Whether so long went by since the last such curve that the animal got on on this one. */
    private boolean mayDropCurve() {
        boolean may = this.now() >= this.keepsCurveUntil;
        if (may) {
            this.keepsCurveUntil = this.now() + PathReplan.PLAN_GAP_TICKS;
        }
        return may;
    }

    /**
     * Where the animal will be.
     *
     * @param next the place of the path to which it goes on from there
     * @param ticks how long after now
     */
    private record Ahead(Pose pose, int next, double ticks) {}

    /** Returns the end of a curve, or null when the animal would come into a body before it. */
    private @Nullable Ahead goAlong(Curve curve, Path path, WalkPlanner.Route route) {
        SweptBody body = this.animal.sweptBody();
        Pose at = this.animal.ownMoveControl().pose();
        int ticks = 0;
        while (ticks < MOST_TICKS && !CurveStep.isAtEnd(curve, at)) {
            at = CurveStep.along(curve, at, this.animal.ownMoveControl().limits());
            ticks++;
            if (ticks % LOOK_TICKS == 0 && body.meetsBody(at, ticks, 0)) {
                return null;
            }
        }
        int next = path.getNextNodeIndex();
        while (next < path.getNodeCount()
                && Mth.length(
                                route.x(path, next) - curve.placeX(),
                                route.z(path, next) - curve.placeZ())
                        > STEP_BLOCKS) {
            next++;
        }
        return new Ahead(at, next, ticks);
    }

    /**
     * Returns the first body that the animal would come into along its path; null for none. It
     * looks no farther than its next jump: on another path it could lose the room to line up for
     * that.
     *
     * @param isRightBefore whether the animal is right before that stretch: then vehicles and boats
     *     count too, and who stands so near beside the path that no curve leads past
     */
    private @Nullable Obstacle nextOn(
            Path path,
            WalkPlanner.Route route,
            Ahead from,
            double pace,
            double blocks,
            boolean isRightBefore) {
        SweptBody body = this.animal.sweptBody();
        double x = from.pose.x();
        double z = from.pose.z();
        double gone = from.ticks * pace;
        for (int i = from.next; i <= route.lastPlace(path) && gone < blocks; i++) {
            double wayX = route.x(path, i) - x;
            double wayZ = route.z(path, i) - z;
            double way = Mth.length(wayX, wayZ);
            double yaw = Math.atan2(-wayX, wayZ);
            for (double along = STEP_BLOCKS; along <= way; along += STEP_BLOCKS) {
                double share = along / way;
                Pose at = new Pose(x + wayX * share, z + wayZ * share, yaw, pace, 0);
                double ticks = (gone + along) / pace;
                if (body.meetsBody(at, ticks, isRightBefore ? ROOM_BLOCKS : 0)
                        || (isRightBefore && body.meetsSolid(at))) {
                    return body.touched();
                }
            }
            gone += way;
            x += wayX;
            z += wayZ;
        }
        return null;
    }

    /**
     * Whether the animal goes round another one. Of two that walk the one that goes first walks on:
     * a way round for both could lead them together again. But it goes round one that waits, which
     * has found no way round itself. In a lane for one it first tries to go back for it.
     */
    private boolean goesRound(Entity other) {
        Meeting meeting = this.settle(other);
        if (this.goesBackFor(other, meeting) && this.isInLaneForOne((Dinosaur) other)) {
            return false;
        }
        Turn turn = meeting.turnOf(this.animal.getId(), false, this.now());
        return turn == Turn.WAIT
                || (other instanceof Dinosaur dinosaur
                        && dinosaur.orderProgress().answer() == Answer.WAITING
                        && !isBackingOut(other));
    }

    /**
     * Asks one new path round a body and its way for some ticks, once for each place of it. The
     * path leads round all others that stand in sight too, or it would lead over the next one, and
     * the way round that one over the first again.
     *
     * @param sight how far the animal sees, in blocks
     */
    private void goRound(Obstacle other, double ticks, double sight) {
        if (this.wayLeft() < this.animal.ownMoveControl().limits().radius()) {
            // So near its goal it waits: no way round is worth it.
            return;
        }
        for (Avoided one : this.avoided) {
            if (one.body == other.entity() && one.isStillThere()) {
                return;
            }
        }
        this.avoided.clear();
        this.avoidedOrder = this.progress.order();
        this.avoid(other, ticks);
        for (Obstacle one : this.animal.sweptBody().bodiesWithin(sight)) {
            if (one.isStanding() && one.entity() != other.entity()) {
                this.avoid(one, 0);
            }
        }
        this.tellSearch();
        this.navigation.askPathRound();
    }

    /** Returns how long the rest of the path is, in blocks. */
    private double wayLeft() {
        Path path = this.navigation.getPath();
        Vec3 at = this.animal.position();
        double blocks = 0;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            Vec3 next = ProbeGrid.placeOnPath(path, i, this.animal);
            blocks += next.subtract(at).horizontalDistance();
            at = next;
        }
        return blocks;
    }

    private void avoid(Obstacle other, double ticks) {
        double aside = this.animal.sweptBody().halfWidth() + ROOM_BLOCKS;
        this.avoided.add(
                new Avoided(
                        other.entity(),
                        other.entity().position(),
                        this.now() + (long) ticks,
                        other.wayFor(ticks, this.turnBlocks(), aside, this.animal.position())));
    }

    /** Returns the way that the animal needs to turn aside with its whole trunk, in blocks. */
    private double turnBlocks() {
        return Trunk.reach(this.animal) + this.animal.ownMoveControl().limits().radius();
    }

    private void tellSearch() {
        this.navigation.goRound(this.avoided.stream().map(Avoided::ground).toList());
    }

    /**
     * The searches lead round a body only until it went past, or as long as it stands there, and
     * not in the next order. Call it before each one.
     */
    void forgetWhoLeft() {
        boolean isOfOldOrder = this.avoidedOrder != this.progress.order();
        if (this.avoided.removeIf(
                one -> isOfOldOrder || (this.now() >= one.until && !one.isStillThere()))) {
            this.tellSearch();
        }
    }

    /** Whether a body stays where it is: one that walks, or waits on its way, goes on. */
    static boolean isResting(Obstacle other) {
        return other.isStanding() && orderOf(other.entity()) == Passage.NO_ORDER;
    }

    /** Whether a body stands at the end of a path. */
    private boolean isEndIn(AABB place, Path path) {
        Node end = path.getEndNode();
        float width = this.animal.getBbWidth();
        double x = ProbeGrid.nodeCentre(end.x, width);
        double z = ProbeGrid.nodeCentre(end.z, width);
        return path.canReach() && place.inflate(width / 2, 1, width / 2).contains(x, end.y, z);
    }

    // Right before it.

    /**
     * Returns the first body, vehicle or boat on the next stretch of the path: as far as the animal
     * needs to turn aside. Null when nothing but blocks can close the way there.
     *
     * @param pace how fast the animal walks, in blocks per tick
     */
    @Nullable
    Obstacle nextInWay(Path path, WalkPlanner.Route route, double pace) {
        Ahead here = new Ahead(this.animal.ownMoveControl().pose(), path.getNextNodeIndex(), 0);
        return pace > 0 ? this.nextOn(path, route, here, pace, this.turnBlocks(), true) : null;
    }

    /** Returns the first animal or player that walks through a space, or null for none. */
    @Nullable
    Obstacle walkerIn(AABB space) {
        for (Obstacle one : this.animal.sweptBody().bodiesWithin(this.turnBlocks())) {
            if (!one.isStanding() && one.boxes().getFirst().intersects(space)) {
                return one;
            }
        }
        return null;
    }

    /**
     * Stands before a body past which no curve leads, or ends the walk there.
     *
     * @param met what is on the next stretch of the path ({@link #nextInWay}), or null for nothing
     * @param path the path in use
     * @return false when the way failed: nothing is there for which it waits, or the wait is over
     */
    boolean stopsBefore(@Nullable Obstacle met, Path path) {
        Entity other = met == null ? null : met.entity();
        if (other instanceof LivingEntity
                && isResting(met)
                && this.navigation.actAim() == null
                && this.isEndIn(other.getBoundingBox(), path)) {
            path.setNextNodeIndex(path.getNodeCount());
            return true;
        }
        return this.waitsBefore(met);
    }

    /**
     * Stands before a body until that is out of the way, and asks a way round it. The walk goes on
     * after that, also when the body stands at its goal.
     *
     * @param met the body, or null for nothing
     * @return false when nothing is there for which it waits, or the wait is over
     */
    boolean waitsBefore(@Nullable Obstacle met) {
        Entity other = met == null ? null : met.entity();
        if (!this.waitsFor(other)) {
            return false;
        }
        this.nextLook = this.now() + WAIT_LOOK_TICKS;
        if (other instanceof LivingEntity && this.goesRound(other)) {
            this.goRound(met, 0, this.turnBlocks());
        }
        return true;
    }

    /**
     * Returns whether an animal at its side lets this one go first: for that it does not go
     * backward, but waits until that one makes room.
     *
     * @param met what is on the next stretch of the path ({@link #nextInWay}), or null for nothing
     */
    boolean goesFirstPast(@Nullable Obstacle met) {
        return met != null
                && met.entity() instanceof Dinosaur other
                && orderOf(other) != Passage.NO_ORDER
                && !isAhead(this.animal, other)
                && this.settle(other).turnOf(this.animal.getId(), false, this.now()) == Turn.GO
                && !this.hasWaitedLong(other);
    }

    /** Begins the wait for a body, or goes on with it. */
    private boolean waitsFor(@Nullable Entity other) {
        if (!(other instanceof LivingEntity) && !isMovingVehicle(other)) {
            return false;
        }
        Meeting meeting = this.settle(other);
        if (meeting.isOver(this.now()) || this.hasWaitedLong(other)) {
            return false;
        }
        this.waited = meeting;
        this.waitedFor = other;
        this.pause();
        return true;
    }

    /** Lets the clock of the order stand for this tick, and counts it for the present place. */
    private void pause() {
        Entity other = bodyOf(this.waitedFor);
        boolean gotOn =
                this.queue.look(
                        this.progress.order(),
                        this.animal.position(),
                        other.getId(),
                        other.position());
        if (gotOn || this.waitsForAThird(other)) {
            // The two do not block each other.
            this.waited.noteWay(this.now());
        }
        if (isWalker(other)) {
            this.press.countWait(this.progress.order(), this.now());
        }
        if (!isBackingOut(other)) {
            // While the other one goes back for it, it waits as long as that takes.
            this.queue.count(this.now());
        }
        this.progress.pause(this.now());
    }

    /**
     * Looks every few ticks whether the animal presses on now ({@link PressPast}): for as long as
     * it is in a crowd in open ground. Two that meet settle it by the rules above, and so do all in
     * a lane, where pressing on would make no room.
     *
     * @return whether that changed: what the animal has seen so far is a way round the others
     */
    boolean looksAtPress() {
        boolean before = this.isPressing;
        if (!this.press.isOn(this.progress.order(), this.now())) {
            this.isPressing = false;
        } else if (this.now() >= this.nextPressLook) {
            this.nextPressLook = this.now() + LOOK_TICKS;
            this.isPressing = isWalker(this.animal) && this.isInCrowd() && !this.isPressInLane();
        }
        return this.isPressing != before;
    }

    /**
     * Ends the press with the path: on a run straight to a place nobody looks whether it goes on.
     */
    void stopPressing() {
        this.isPressing = false;
    }

    /** Whether the animal, or the one for which it waits, has no room beside it for another one. */
    private boolean isPressInLane() {
        return this.navigation.isInLane(2 * this.animal.sweptBody().halfWidth())
                || (this.waitedFor instanceof Dinosaur other
                        && other.ownNavigation().isInLane(this.roomFor(other)));
    }

    /** Whether so many others that walk too are near that there may be no way round them. */
    private boolean isInCrowd() {
        WalkCount.addEntitySearch();
        AABB space = this.animal.getBoundingBox().inflate(CROWD_BLOCKS);
        List<Dinosaur> others = new ArrayList<>(CROWD_OTHERS);
        this.animal
                .level()
                .getEntities(
                        EntityTypeTest.forClass(Dinosaur.class),
                        space,
                        other -> other != this.animal && isWalker(other),
                        others,
                        CROWD_OTHERS);
        return others.size() == CROWD_OTHERS;
    }

    /**
     * Whether a body is an animal that walks on land by an order of its own, or waits on its way.
     */
    private static boolean isWalker(@Nullable Entity body) {
        return body instanceof Dinosaur dinosaur
                && orderOf(dinosaur) != Passage.NO_ORDER
                && !dinosaur.isVehicle()
                && !dinosaur.isPassenger()
                && !dinosaur.isLeashed()
                && !dinosaur.isInWater()
                && !dinosaur.isStandingOnPurpose();
    }

    /**
     * Returns whether the animal walks on against another body, for it waited too long in a crowd:
     * only against an animal that walks too, and that does not go back to make room.
     */
    boolean pressesPast(@Nullable Entity met) {
        return this.isPressing && isWalker(met) && !isBackingOut(met);
    }

    /** Returns what the others see of the animal. */
    Sight sight() {
        return this.sight;
    }

    /** Returns whether the animal walks on against others now ({@link #pressesPast}). */
    boolean isPressing() {
        return this.isPressing;
    }

    /** Whether a body stands in the queue itself: another one than this animal is in its way. */
    private boolean waitsForAThird(Entity other) {
        if (!(other instanceof Dinosaur dinosaur)) {
            return false;
        }
        Entity next = dinosaur.ownNavigation().meetings().waitedFor;
        return next != null && next != this.animal;
    }

    /** Whether the order has used up its time to wait at this place, with this one in the way. */
    private boolean hasWaitedLong(Entity met) {
        Entity other = bodyOf(met);
        return this.queue.isOver(
                this.progress.order(), this.animal.position(), other.getId(), other.position());
    }

    private static boolean isMovingVehicle(@Nullable Entity other) {
        return other instanceof VehiclePart part
                && part.vehicle() != null
                && !part.vehicle().isStanding();
    }

    /**
     * Returns whether a way that this closed stays open for the next search: an animal can go, and
     * the search sees a vehicle itself. It sees no boat.
     */
    static boolean leavesWayOpen(@Nullable Obstacle met) {
        return met != null && (met.isCreature() || met.entity() instanceof VehiclePart);
    }

    /**
     * Holds the animal in this tick when it waits. While the other one goes back for it, it stops
     * also on its way: right behind that one it would take the room for its curve out.
     *
     * @param isStanding whether it stands and the planner has no way on yet
     * @return true when the animal only stands; false when it walks, or looks for its way on
     */
    boolean holds(boolean isStanding) {
        if (this.waited == null) {
            return false;
        }
        if (!isStanding && !this.isRoomBeingMade()) {
            this.end();
            return false;
        }
        if (this.hasWaitedInVain()) {
            return false;
        }
        if (this.pressesPast(this.waitedFor)) {
            this.end();
            return false;
        }
        this.pause();
        return this.now() < this.nextLook || isBackingOut(this.waitedFor);
    }

    /** Returns whether the one for which the animal waits goes back for it now. */
    boolean isRoomBeingMade() {
        return this.waitedFor instanceof Dinosaur other
                && other.ownNavigation().meetings().isGoingBackFor(this.animal);
    }

    private boolean isGoingBackFor(Dinosaur other) {
        return this.yield != null
                && this.yield.otherId == other.getId()
                && !this.isOutside
                && this.navigation.isOffItsPath();
    }

    /**
     * Begins the wait of an animal that stands and looks for its way past a body that stands too:
     * the look can take long, and nobody gets on meanwhile. The wait for a body that does not close
     * the way any more ends first.
     *
     * @param met what is on the next stretch of the path ({@link #nextInWay}), or null for nothing
     * @return whether a wait ended: what the animal has seen so far is a way with that body in it
     */
    boolean beginWait(@Nullable Obstacle met) {
        boolean isOver = this.waited != null && (met == null || met.entity() != this.waitedFor);
        if (isOver) {
            this.end();
        }
        if (this.waited == null
                && met != null
                && met.isStanding()
                && !this.pressesPast(met.entity())
                && this.waitsFor(met.entity())) {
            this.nextLook = this.now();
        }
        return isOver;
    }

    /**
     * Returns whether the animal still waits, and nobody got on for so long that its way failed.
     */
    boolean hasWaitedInVain() {
        return this.waited != null
                && (this.waited.isOver(this.now()) || this.hasWaitedLong(this.waitedFor));
    }

    /** Ends the wait. What was settled stands. */
    void end() {
        this.waited = null;
        this.waitedFor = null;
        this.isOutside = false;
    }

    private static boolean isBackingOut(@Nullable Entity body) {
        return body instanceof Dinosaur dinosaur && dinosaur.ownNavigation().isBackingOut();
    }

    // Back for the other one.

    /**
     * Returns whether the animal goes back now for the one for which it waits, if it can: in a lane
     * for one at once, and elsewhere when no path led round the other one.
     */
    boolean wantsWayBack() {
        if (this.waited == null || !this.goesBackFor(this.waitedFor, this.waited)) {
            return false;
        }
        Dinosaur other = (Dinosaur) this.waitedFor;
        return this.isInLaneForOne(other)
                || (isOtherBetweenWalls(other, other.ownMoveControl().limits().radius())
                        && !this.navigation.asksPathRound());
    }

    /**
     * Whether another one comes at the animal and goes first, and it has not looked for its way
     * back yet in this meeting.
     */
    private boolean goesBackFor(Entity met, Meeting meeting) {
        return met instanceof Dinosaur other
                && (this.yield == null || this.yield.meeting != meeting)
                && this.comesAtIt(other)
                && meeting.turnOf(this.animal.getId(), true, this.now()) == Turn.BACK_OUT;
    }

    /** Whether another one goes toward the animal, or would when nobody stood there. */
    private boolean comesAtIt(Dinosaur other) {
        return isBackingOut(other) ? isBehind(other, this.animal) : isAhead(other, this.animal);
    }

    /** Whether the one looks to the other. */
    private static boolean isAhead(Dinosaur one, Dinosaur other) {
        return cosTo(one, other) > Obstacle.COMES_AT_COS;
    }

    private static boolean isBehind(Dinosaur one, Dinosaur other) {
        return cosTo(one, other) < -Obstacle.COMES_AT_COS;
    }

    /** The cosine of the angle between the heading of the one and the way to the other. */
    private static double cosTo(Dinosaur one, Dinosaur other) {
        Vec3 way = other.position().subtract(one.position()).horizontal().normalize();
        return way.dot(Vec3.directionFromRotation(0, one.getYRot()));
    }

    /** The animal looks for its way back now, and goes it when that is free. */
    void beginWayBack() {
        Dinosaur other = (Dinosaur) this.waitedFor;
        this.yield =
                new Yield(
                        this.waited,
                        other.getId(),
                        this.progress.order(),
                        orderOf(other),
                        this.animal.position(),
                        other.position());
    }

    /**
     * The animal sets off: the other one stops until it is out. A hunter does not stop for its
     * prey, and one that goes backward itself needs its way to the end.
     */
    void tellThatItGoesBack() {
        Dinosaur other = this.otherOnWayBack();
        if (other == null || other.getTarget() == this.animal || isBackingOut(other)) {
            return;
        }
        Meetings others = other.ownNavigation().meetings();
        others.waited = this.yield.meeting;
        others.waitedFor = this.animal;
    }

    /** Returns the one for which it goes back, or null when that is gone. */
    private @Nullable Dinosaur otherOnWayBack() {
        return this.animal.level().getEntity(this.yield.otherId) instanceof Dinosaur other
                ? other
                : null;
    }

    /** The animal came out on its way back, and stands there from now on. */
    void waitOutside() {
        this.isOutside = true;
    }

    /**
     * Holds the animal at the place where it came out until the other one is past, or has another
     * order, or does not get on. Then it asks its way anew from there.
     *
     * @return true when the animal only stands
     */
    boolean waitsOutside() {
        if (!this.isOutside) {
            return false;
        }
        Yield now = this.yield;
        if (now.order != this.progress.order()) {
            this.end();
            return false;
        }
        Dinosaur other = this.otherOnWayBack();
        boolean isPast = other != null && now.isPast(other, this.roomFor(other));
        if (isPast) {
            now.meeting.noteClear();
        }
        if (isPast
                || other == null
                || orderOf(other) != now.otherOrder
                || now.meeting.isOver(this.now())) {
            this.end();
            this.navigation.giveUpPath();
        } else {
            this.progress.pause(this.now());
        }
        return true;
    }

    // Who goes first.

    /** Returns how far beside each other the animal and another one can pass, in blocks. */
    private double roomFor(Dinosaur other) {
        return this.animal.sweptBody().halfWidth() + other.sweptBody().halfWidth();
    }

    /** Whether the animal has no room to pass beside another one where it is. */
    private boolean isInLaneForOne(Dinosaur other) {
        return this.navigation.isBetweenWalls(this.roomFor(other));
    }

    /**
     * Whether blocks leave another animal less room than this on both sides. The bodies that this
     * test finds are not kept for it: one of them can move before that animal has its turn in the
     * same tick.
     */
    private static boolean isOtherBetweenWalls(Dinosaur other, double blocks) {
        boolean isBetween = other.ownNavigation().isBetweenWalls(blocks);
        other.sweptBody().forgetObstacles();
        return isBetween;
    }

    /** Returns the vehicle of a part, and any other body itself. */
    private static Entity bodyOf(Entity met) {
        return met instanceof VehiclePart part && part.vehicle() instanceof Entity vehicle
                ? vehicle
                : met;
    }

    private Meeting settle(Entity met) {
        Entity body = bodyOf(met);
        BlockPos place =
                BlockPos.containing(this.animal.position().add(body.position()).scale(0.5));
        Side self = sideOf(this.animal);
        Side side = sideOf(body);
        Meeting known = this.passage.known(place, self, side, this.now());
        if (known != null) {
            return known;
        }
        if (side.order() == Passage.NO_ORDER) {
            return this.passage.settle(place, self, side, null, this.now());
        }
        Dinosaur other = (Dinosaur) body;
        return this.passage.settle(
                place,
                self.at(this.isInLaneForOne(other)),
                side.at(isOtherBetweenWalls(other, this.roomFor(other))),
                other.ownNavigation().meetings().passage(),
                this.now());
    }

    /** Returns one of the two, as if it was not inside the passage. */
    private static Side sideOf(Entity body) {
        return body instanceof Dinosaur dinosaur
                ? new Side(
                        body.getId(),
                        orderOf(body),
                        false,
                        dinosaur.leastNeedShare(),
                        BodyMass.currentKg(dinosaur),
                        body.position())
                : new Side(body.getId(), Passage.NO_ORDER, false, 1, 0, body.position());
    }

    /** The order of an animal with no AI stands still for ever, so it counts as none. */
    private static int orderOf(Entity body) {
        return body instanceof Dinosaur dinosaur
                        && !dinosaur.isNoAi()
                        && dinosaur.orderProgress().isRunning()
                ? dinosaur.orderProgress().order()
                : Passage.NO_ORDER;
    }

    private long now() {
        return this.animal.level().getGameTime();
    }
}
