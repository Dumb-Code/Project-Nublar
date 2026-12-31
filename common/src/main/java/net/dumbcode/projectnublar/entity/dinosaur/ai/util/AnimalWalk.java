package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.function.Consumer;
import java.util.function.Predicate;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach;
import net.dumbcode.projectnublar.entity.dinosaur.ActReach.Aim;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.Trunk;
import net.dumbcode.projectnublar.entity.dinosaur.WaterNodes;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WalkCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Limits;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The walk of one animal in the game (F2.2): it shows the {@link WalkPlanner} the animal and its
 * path, and it gives the planner its tick. {@link FenceAwareNavigation} calls it once per tick.
 *
 * <ul>
 *   <li><b>A path</b> comes into use only through the planner. One that it refuses, and one on
 *       which a corner failed, is given up, and the animal asks a new one.
 *   <li><b>A run of a stuck animal</b> ({@link DinoMoveControl#freeRunEnd}) comes before the path.
 *   <li><b>A place with no path</b> ({@link #walkStraightTo}) is walked to straight.
 *   <li><b>A jump</b> begins at its take-off ({@link JumpEdge.TakeOffs}), and <b>a climb</b> out of
 *       the water at its ledge, as soon as each is possible.
 *   <li><b>Doors, gates, take-offs and the edge of deep water</b> are entered on their line ({@link
 *       PassPoints}).
 *   <li><b>A walk to an act</b> ends where the animal can eat, drink or bite ({@link ActStand}).
 *   <li><b>With no room to turn</b> the animal goes back by the way that it came, once ({@link
 *       BackOut}), and asks a new path when it walks forward again.
 *   <li><b>Another animal or a player in the way</b>: it goes round or waits ({@link Meetings}).
 * </ul>
 *
 * <p>The server thread only.
 */
final class AnimalWalk implements BackOut.Body, WalkPlanner.Route {
    /** How near a wide body comes to the end of its path, in blocks on each axis. */
    private static final double END_REACH = 0.5;

    /** So many radii a swimmer needs to line up with its ledge (as at a pass point). */
    private static final double LINE_UP_RADII = 2;

    /** The height of one stair, in blocks. */
    private static final double STAIR_BLOCKS = 1;

    /** A body this near a block does not lie in it, in blocks. */
    private static final double TOUCH_BLOCKS = 1.0E-4;

    /** A body that lies deeper than this in a block is stopped by the game, in blocks. */
    private static final double GAME_TOUCH_BLOCKS = 1.0E-7;

    /** The speed modifier of a calm walk: that of the run of a stuck animal too. */
    private static final double WALK_MODIFIER = 1;

    /**
     * A turn that has no room is looked for at so many places, from so far away and from so much
     * beside the heading (guesses).
     */
    private static final int TURN_PLACES = 4;

    private static final double TURN_BLOCKS = 0.5;

    private static final double TURN_COS = Math.cos(Math.toRadians(30));

    /**
     * So many radii from the body it shows where a path leads, for the smallest circle ends there
     * (a guess).
     */
    private static final double ROUND_RADII = 2;

    /** Places are level with the body when they lie less than this above or below it, in blocks. */
    private static final double LEVEL_BLOCKS = 0.6;

    /** An interval test is at most this share of the width of the body long, as in the plan. */
    private static final double INTERVAL_WIDTHS = 0.25;

    private static final double LEAST_INTERVAL = 0.2;

    private final FenceAwareNavigation navigation;
    private final Dinosaur animal;
    private final Level level;
    private final WalkPlanner planner;
    private final OrderProgress progress = new OrderProgress();
    private final JumpEdge.TakeOffs takeOffs;
    private final PassPoints passPoints = new PassPoints();
    private final ActStand stand;
    private final BackOut backOut = new BackOut(this);

    /** That of the planner on its own way back. */
    private final BackOut.Headway headway = new BackOut.Headway();

    private final EntryCheck entry = new EntryCheck(this, this::comesTo);

    /** Whether a test asks for the blocks alone, and not for its path. */
    private boolean asksBlocksOnly;

    /**
     * The path that came while the planner led the animal out backward; null for none. It was
     * searched from where the animal was then.
     */
    private @Nullable Path pathOnWayOut;

    /** The way by which the animal came. */
    private final BackOut.Trail trail = new BackOut.Trail();

    /** The block that is read; it is moved for each one. */
    private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();

    /** The last place that the body went past without coming to it. */
    private final CutCorner cutCorner = new CutCorner();

    private final Meetings meetings;

    /** The path that the planner walks; null with none. */
    private @Nullable Path path;

    /** The place of the last walk with no path; null before the first one. */
    private @Nullable Vec3 straightTo;

    /** Whether that path is one for the low pose ({@link PathSearch#isLow}). */
    private boolean isLow;

    /** Its next place at the last tick, and the last place to which the body can walk. */
    private int place;

    private int lastPlace;

    /** The last place to which a curve can lead now ({@link CurveLook#sight}). */
    private int inSight;

    /** Whether the way to there leads over an edge that is higher than a step. */
    private boolean hasDrop;

    /** The gates that count on it. */
    private DoorAim.Gates gates = DoorAim.Gates.NONE;

    /** The path that failed: the animal stands until its order brings one ({@link #lookAgain}). */
    private @Nullable Path failedPath;

    /** The first place on a ledge up to which the swimmer has to climb, and when it was found. */
    private int ledgePlace;

    private int ledgeTick = -1;

    /**
     * What the way out backward closed: the way through the corner at which the animal has no room.
     * Null when no block closes one.
     */
    private OrderProgress.@Nullable Closure closedBehind;

    /**
     * The order in which the way out backward began ({@link OrderProgress#order}), also one of the
     * planner. Another one can begin meanwhile: when the way out fails, that is no fault of the new
     * one.
     */
    private int orderOfWayOut;

    /** Whether it goes out because it has no room to face what it wants to act on. */
    private boolean isForAct;

    /** Whether the way out backward is for the turn to a ledge, out of water. */
    private boolean isForLedge;

    /** Whether the way out backward is for another animal that wants to come past. */
    private boolean isForOther;

    /** The corner before which it stood when it began to look for that way. */
    private BlockPos cornerOfOther = BlockPos.ZERO;

    /** The path that leads round the closed corner, once the way out has it. */
    private @Nullable Path wayRound;

    /**
     * Makes the walk of an animal. It reads nothing of the animal yet.
     *
     * @param navigation the navigation, which keeps the path in use
     * @param animal the animal
     * @param level its level
     * @param evaluator the node evaluator of its searches
     */
    AnimalWalk(
            FenceAwareNavigation navigation,
            Dinosaur animal,
            Level level,
            FenceAwareNodeEvaluator evaluator) {
        this.navigation = navigation;
        this.animal = animal;
        this.level = level;
        this.takeOffs = new JumpEdge.TakeOffs(animal, level, evaluator);
        this.stand = new ActStand(animal, this::hasRoomFor);
        this.meetings = new Meetings(navigation, animal, this.progress, this.takeOffs);
        this.planner = new WalkPlanner(this, this, this.progress);
    }

    private DinoMoveControl control() {
        return this.animal.ownMoveControl();
    }

    // The tick.

    /**
     * Leads the animal for one tick: at most one drive of its control. While a test counts the work
     * ({@link WalkCount}), it also notes what the tick cost.
     */
    void tick() {
        if (!WalkCount.isOn()) {
            this.walk();
            return;
        }
        if (this.planner.looks() == null) {
            this.planner.recordLooks(true);
        }
        long boxesBefore = this.boxTests();
        WalkCount.begin(this.animal.getType());
        this.walk();
        WalkCount.end(this.boxTests() - boxesBefore);
    }

    /** Hears that a jump or a climb moves the body. It cannot walk back over that. */
    void noteFlight() {
        this.trail.clear();
    }

    private void walk() {
        Pose now = this.pose();
        if (this.animal.isInWater()
                || (this.animal.onGround() && !this.animal.sweptBody().isOverWater(now))) {
            // After a climb its way begins on the bank, and not at its edge over the water.
            this.trail.note(now);
        }
        this.headway.begin(this.pose());
        Vec3 runEnd = this.control().freeRunEnd();
        if (runEnd != null && this.control().isFreeRunBack()) {
            this.leavePath();
            this.control().noteCalmOrder();
            this.control().noteWalk(runEnd.x, runEnd.y, runEnd.z, WALK_MODIFIER);
            this.planner.tick();
            this.goStraightBack();
        } else if (runEnd != null) {
            this.leavePath();
            this.walkStraightTo(runEnd.x, runEnd.y, runEnd.z, WALK_MODIFIER);
            this.control().noteWalk(runEnd.x, runEnd.y, runEnd.z, WALK_MODIFIER);
            this.planner.tick();
        } else if (this.navigation.isDone()) {
            this.leavePath();
            this.planner.tick();
        } else if (!this.meetings.waitsOutside()) {
            Path path = this.pathFromHere();
            if (path != null) {
                this.walkPath(path);
            }
        }
    }

    /**
     * Returns the path to walk. One that came on the way out backward is searched anew once the
     * animal is out: null when there is none now.
     */
    private @Nullable Path pathFromHere() {
        if (this.navigation.getPath() == this.pathOnWayOut) {
            this.navigation.giveUpPath();
        }
        this.pathOnWayOut = null;
        return this.navigation.getPath();
    }

    /**
     * Goes on straight back for one tick, as far as nothing is in the way. The planner goes
     * backward for the room of one turn only. The ladder looked at the lane once and a block at a
     * time, and since then something can have pushed the body beside it.
     */
    private void goStraightBack() {
        Pose now = this.pose();
        double pace = this.backPace();
        Pose next = CurveStep.next(now, -pace, 0, this.limits(), false);
        boolean mayDuck = LowPose.isOpenTo(this.animal);
        if (this.mayAimAt(next.x(), next.z())
                && SweptBody.isFree(this.animal, now, next, 0, mayDuck)
                && !this.meetsBody(now, next)) {
            this.drive(-pace, 0, false);
        } else {
            this.halt();
        }
    }

    private void walkPath(Path path) {
        if (path == this.failedPath) {
            return;
        }
        this.failedPath = null;
        boolean isInUse = path == this.path && this.planner.isInUse(path);
        if ((!isInUse && !this.takeUp(path)) || !this.mayGoIn(path)) {
            return;
        }
        if (path.getNextNodeIndex() != this.place) {
            this.notePlace(path);
        }
        int planned = this.planner.plannedPlace();
        if (this.passPoints.takeUpGapAgain(path, this.walker(), this.limits().radius(), planned)) {
            this.planner.noteNewLine();
        }
        this.readPassPoints(path);
        if (this.hasOperation()) {
            // It hears that something else has the body.
            this.planner.tick();
            return;
        }
        if (this.isJumping(path)) {
            return;
        }
        double modifier = this.navigation.speedModifier();
        this.control().noteOrder(modifier);
        Vec3 next = ProbeGrid.nextOnPath(path, this.animal);
        this.control().noteWalk(next.x, next.y, next.z, modifier);
        boolean isStanding = this.keptCurve() == null && this.pose().speed() == 0;
        if (this.meetings.looksAtPress() && isStanding) {
            this.planner.lookAnew();
        }
        if (this.standsForOthers(path, isStanding, this.groundSpeed(modifier))) {
            return;
        }
        if (this.meetings.lookAhead(path, this, this.keptCurve(), this.groundSpeed(modifier))) {
            this.planner.lookAnew();
        }
        this.comeInAgain(path);
        if (this.isOffItsPath()) {
            return;
        }
        if (this.looksForAWayIn()) {
            // It is at its food and waits for nobody.
            this.meetings.end();
            if (!this.progress.pauseAtRing(this.level.getGameTime())) {
                this.findNoWayIn();
                return;
            }
        } else if (isStanding) {
            this.lookForAWait(path, this.groundSpeed(modifier));
        }
        if (!this.planner.isBackingOut()) {
            // A way back of its own begins in this order, if it begins now.
            this.orderOfWayOut = this.progress.order();
        }
        this.planner.tick();
    }

    /**
     * Whether the walk does no more in this tick because of others: the animal waits, looks for its
     * way back for one, or has waited in vain.
     *
     * @param pace how fast it walks, in blocks per tick
     */
    private boolean standsForOthers(Path path, boolean isStanding, double pace) {
        if (isStanding && this.meetings.wantsWayBack()) {
            this.looksForAWayBack(path.getNextNodePos());
            return true;
        }
        if (this.meetings.holds(isStanding)) {
            if (this.meetings.isRoomBeingMade()) {
                // What it found so far leads past a body that is about to be gone.
                this.planner.brakeAnew();
            }
            return true;
        }
        if (this.meetings.hasWaitedInVain()) {
            // That one can have gone since the last look: then the wait was not in vain.
            this.lookForAWait(path, pace);
        }
        if (this.meetings.hasWaitedInVain()) {
            this.meetings.end();
            this.giveUp(path);
            return true;
        }
        return false;
    }

    /**
     * Begins the wait for one that stands in the way, or ends the wait for one that does not any
     * more. Then the planner looks anew: with that one there it could find no curve.
     */
    private void lookForAWait(Path path, double pace) {
        if (this.meetings.beginWait(this.meetings.nextInWay(path, this, pace))) {
            this.planner.lookAnew();
        }
    }

    /**
     * Takes a new path into use. One that the planner refuses is given up. While the planner still
     * tests the way to its first place the body brakes, and the next tick goes on with it.
     *
     * @return whether the path is in use now
     */
    private boolean takeUp(Path path) {
        if (path != this.path) {
            this.path = path;
            this.meetings.end();
            this.isLow = this.navigation.isLow(path);
            this.endAtAct(path);
            this.passPoints.findEdges(path, this.walker(), this.limits().radius());
            this.notePlace(path);
        }
        this.readPassPoints(path);
        int next = path.getNextNodeIndex();
        int proposed = this.planner.connectingPlace(path);
        if (proposed < 0) {
            // The place was looked up on the whole path, and a walk to an act ends sooner.
            proposed = Math.min(this.navigation.proposedPlace(path), path.getNodeCount() - 1);
        }
        boolean isInUse = this.planner.adopt(path, proposed);
        if (!isInUse && proposed > next && this.planner.connectingPlace(path) < 0) {
            isInUse = this.planner.adopt(path, next);
        }
        if (isInUse) {
            this.lookAtEntry(path);
        } else if (this.planner.connectingPlace(path) < 0) {
            this.stop();
            this.giveUp(path);
        }
        return isInUse;
    }

    /** Looks at the rest of the path from its next place on. */
    private void notePlace(Path path) {
        this.place = path.getNextNodeIndex();
        this.lastPlace = this.place;
        while (this.lastPlace < path.getNodeCount() - 1
                && !JumpEdge.isTakeOff(path, this.lastPlace)) {
            this.lastPlace++;
        }
        this.hasDrop = false;
        for (int i = Math.max(1, this.place); i <= this.lastPlace; i++) {
            this.hasDrop |= this.isDrop(path, i);
        }
        this.passPoints.noteTakeOff(path, this.lastPlace, this.walker());
        this.inSight = this.lastInSight(path);
        this.gates = DoorAim.markGates(this.level, path, this.inSight, this.animal);
        if (this.passPoints.findGaps(
                this::isWall, path, this.inSight, this.walker(), this.limits().radius())) {
            // The way in use leads past the line of the gap that came into sight.
            this.planner.lookAnew();
        }
        this.takeOffs.begin();
        this.ledgeTick = -1;
    }

    /** Returns the last place to which a look can lead a curve, from the next place on. */
    private int lastInSight(Path path) {
        double pace = this.groundSpeed(this.navigation.speedModifier());
        double left = CurveLook.sight(this.limits(), pace);
        int last = Math.min(this.place + CurveLook.PLACES_AHEAD, path.getNodeCount() - 1);
        for (int i = this.place + 1; i < path.getNodeCount() && left > 0; i++) {
            left -=
                    Mth.length(
                            path.getNode(i).x - path.getNode(i - 1).x,
                            path.getNode(i).z - path.getNode(i - 1).z);
            last = Math.max(last, i);
        }
        return last;
    }

    private void readPassPoints(Path path) {
        this.passPoints.read(this.level, path, this.inSight, this.walker(), this.gates);
    }

    /** Whether a column holds a block that the body can neither step over nor go under. */
    private boolean isWall(int x, int feet, int z) {
        if (!BlockReads.isLoaded(this.level, x, z, x, z)) {
            return false;
        }
        double top = feet + this.animal.getBbHeight();
        double step = feet + this.animal.maxUpStep();
        for (int y = Math.max(feet, Mth.floor(step) - 1); y < top; y++) {
            this.cell.set(x, y, z);
            BlockState state = this.level.getBlockState(this.cell);
            VoxelShape shape =
                    BlockReads.shape(this.level, this.cell, state, this.animal.blockFilter());
            if (!shape.isEmpty() && y + shape.max(Direction.Axis.Y) > step) {
                return true;
            }
        }
        return false;
    }

    private PassPoints.Walker walker() {
        return new PassPoints.Walker(
                this.animal.position(),
                this.pose(),
                this.animal.getBbWidth(),
                Trunk.reach(this.animal));
    }

    private void leavePath() {
        if (this.path != null) {
            this.stop();
        }
    }

    /** Forgets the path: it ended. */
    void stop() {
        this.path = null;
        this.meetings.end();
        this.meetings.stopPressing();
        this.isLow = false;
        this.stand.clear();
        this.passPoints.clear();
        this.planner.stop();
    }

    /**
     * Asks for a walk straight to a place in the next tick, with no path ({@link
     * WalkPlanner#direct}).
     */
    void walkStraightTo(double x, double y, double z, double speedModifier) {
        this.control().noteCalmOrder();
        this.straightTo = new Vec3(x, y, z);
        this.planner.direct(x, y, z, speedModifier);
    }

    /** Returns the state of the order of the animal. */
    OrderProgress orderProgress() {
        return this.progress;
    }

    /** Tells the others that it met when the animal gets on, forward or backward. */
    void noteWay() {
        if (this.control().ownMove() != 0) {
            this.meetings.passage().noteWay(this.level.getGameTime());
        }
    }

    /** Hears that a search for a path begins ({@link Meetings#forgetWhoLeft}). */
    void forgetWhoLeft() {
        this.meetings.forgetWhoLeft();
    }

    /** Returns what the animal does when it meets others. */
    Meetings meetings() {
        return this.meetings;
    }

    /** Returns the ticks of the kept curves from their starts; 0 for none. */
    int curveTicks() {
        CurveStep.Curve curve = this.planner.curve();
        CurveStep.Curve turn = this.planner.turn();
        return (curve == null ? 0 : CurveStep.arrivalTicks(curve, this.limits()))
                + (turn == null ? 0 : CurveStep.arrivalTicks(turn, this.limits()));
    }

    CurveStep.@Nullable Curve keptCurve() {
        return this.planner.curve();
    }

    /**
     * Returns whether the animal stands and tries the poses from which it can act. With no speed at
     * all it tries none.
     */
    private boolean looksForAWayIn() {
        return this.stand.comesInAgain()
                && this.keptCurve() == null
                && this.groundSpeed(this.speedModifier()) > 0;
    }

    /** Returns the last corner that the body cut, also on a path before this one. */
    CutCorner cutCorner() {
        return this.cutCorner;
    }

    // The end of a walk to an act.

    /**
     * Ends a new path at the first place from which the animal goes straight in to its act. A
     * hunter bites as it runs, so its path goes on to its prey.
     */
    private void endAtAct(Path path) {
        this.stand.clear();
        Aim aim = this.navigation.actAim();
        if (aim == null || isAtAnySide(aim) || this.animal.getTarget() != null) {
            return;
        }
        int count = path.getNodeCount();
        for (int i = path.getNextNodeIndex(); i < count; i++) {
            if (!JumpEdge.isLandingAt(path, i)
                    && this.stand.goesStraightIn(
                            aim, this.feetAt(path.getNode(i)), i == count - 1)) {
                path.truncateNodes(i + 1);
                return;
            }
        }
    }

    /** Returns where the feet stand at a node: on a carpet in its cell, else on the block below. */
    private Vec3 feetAt(Node node) {
        double x = this.nodeX(node);
        double z = this.nodeZ(node);
        double cover =
                BlockReads.groundTop(this.level, node.asBlockPos(), this.animal.blockFilter());
        double floor = this.navigation.groundYAt(new Vec3(x, node.y, z));
        return new Vec3(x, Double.isNaN(cover) ? floor : cover, z);
    }

    /**
     * Lets an animal that stands in the reach of its act and faces wrong walk a curve and come in
     * again: no body turns where it stands. A prey that moves is followed along the path.
     */
    private void comeInAgain(Path path) {
        if (this.stand.comesInAgain() || this.keptCurve() != null || this.pose().speed() != 0) {
            return;
        }
        Aim aim = this.navigation.actAim();
        LivingEntity prey = this.animal.getTarget();
        boolean isMoving = prey != null && prey.getKnownSpeed().horizontalDistanceSqr() > 0;
        if (aim == null
                || isMoving
                || isAtAnySide(aim)
                || ActReach.canAct(this.animal, aim)
                || !ActReach.canActFrom(this.animal, aim, this.animal.position())) {
            return;
        }
        path.truncateNodes(this.place + 1);
        this.notePlace(path);
        this.planner.lookAnew();
        if (!this.takesRing(aim)) {
            this.findNoWayIn();
        }
    }

    /**
     * Ends the walk at a pose on the ring round its aim. Returns false when there is none, and
     * where the ring failed in this order: the animal stands at its food for one ring at most.
     */
    private boolean takesRing(Aim aim) {
        if (!this.progress.mayTryRing(this.animal.position())) {
            return false;
        }
        Limits limits = this.limits();
        double pace = this.groundSpeed(this.speedModifier());
        pace = Math.max(limits.slowestPace(), Math.min(pace, limits.calmRate() * limits.radius()));
        return this.stand.comeInAgain(aim, this.pose(), limits, pace);
    }

    /** Whether the last block of the way to a pose is free. */
    private boolean hasRoomFor(Pose pose) {
        double x = pose.x() + Math.sin(pose.yaw());
        double z = pose.z() - Math.cos(pose.yaw());
        return this.isFree(new Pose(x, z, pose.yaw(), 0, 0), pose, 0);
    }

    private static boolean isAtAnySide(Aim aim) {
        return aim.halfAngle() >= ActReach.ANY_SIDE;
    }

    /**
     * No curve leads to a pose from which the animal can act. It goes back, once, and then in
     * again. With no way back the way of the order failed, and its next try is due.
     */
    private void findNoWayIn() {
        this.progress.ringFailed(this.animal.position());
        this.isForAct = this.beginsWayOut(this.path.getNodePos(Math.max(this.place - 1, 0)), null);
        if (!this.isForAct) {
            this.hasNoWayIn();
        }
    }

    private void hasNoWayIn() {
        this.progress.wayFailed(this.level.getGameTime());
        this.navigation.stop();
    }

    @Override
    public boolean endsAtAct(Path path, int index) {
        return path == this.path && index == path.getNodeCount() - 1 && !this.stand.isNone();
    }

    @Override
    public boolean isAsNearAsItsEnd(Path path, Pose pose) {
        BlockPos goal = path.getTarget();
        double width = this.animal.getBbWidth();
        double goalX = ProbeGrid.nodeCentre(goal.getX(), width);
        double goalZ = ProbeGrid.nodeCentre(goal.getZ(), width);
        double left =
                Mth.length(
                        this.nodeX(path.getEndNode()) - goalX,
                        this.nodeZ(path.getEndNode()) - goalZ);
        return path.canReach() && Mth.length(pose.x() - goalX, pose.z() - goalZ) < left;
    }

    @Override
    public boolean canAct() {
        return this.stand.canAct();
    }

    @Override
    public boolean mayEndAt(Path path, int index, Pose end) {
        if (!this.endsAtAct(path, index)) {
            return true;
        }
        double feetY = this.animal.sweptBody().feetAt(end);
        return this.stand.canActFrom(new Vec3(end.x(), feetY, end.z()));
    }

    @Override
    public boolean mayCreepTo(Path path, int index) {
        return !this.endsAtAct(path, index) || !this.stand.comesInAgain();
    }

    @Override
    public boolean mayGoBackFor(Path path, int index) {
        return !this.isInADeadEnd(path)
                && (!this.endsAtAct(path, index) || this.stand.mayGoBack())
                && !this.meetings.goesFirstPast(
                        this.meetings.nextInWay(
                                path, this, this.groundSpeed(this.speedModifier())));
    }

    /**
     * Whether the way leads straight back between two walls that leave no room for the smallest
     * circle. There the way back is the way itself, up to the first place with room for the whole
     * turn: that is the job of the way out ({@link BackOut}). Out of water a part of the turn can
     * be enough.
     */
    private boolean isInADeadEnd(Path path) {
        // The first places can lie beside the body, or before it.
        int place = Math.min(path.getNextNodeIndex() + TURN_PLACES, path.getNodeCount()) - 1;
        Vec3 heading = Vec3.directionFromRotation(0, this.animal.getYRot());
        double x = this.x(path, place) - this.animal.getX();
        double z = this.z(path, place) - this.animal.getZ();
        boolean leadsBack = x * heading.x + z * heading.z < -TURN_COS * Mth.length(x, z);
        return leadsBack
                && this.ledgeOn(path) == path.getNodeCount()
                && this.isInALane(this.pose());
    }

    @Override
    public boolean isInALane(Pose pose) {
        return this.isBetweenWalls(pose, this.limits().radius());
    }

    /**
     * Returns whether blocks leave the body less room than this on both sides, in blocks. A side on
     * which another body stands before the wall counts as open: see {@link #isInLane}.
     */
    boolean isBetweenWalls(double blocks) {
        return this.isBetweenWalls(this.pose(), blocks);
    }

    private boolean isBetweenWalls(Pose pose, double blocks) {
        return this.isClosedBeside(pose, blocks) && this.isClosedBeside(pose, -blocks);
    }

    /** Returns {@link #isBetweenWalls(double)} of the blocks alone, whoever stands beside it. */
    boolean isInLane(double blocks) {
        Pose pose = this.pose();
        return !SweptBody.isFreeOfBlocks(this.animal, pose, beside(pose, blocks), this.isLow)
                && !SweptBody.isFreeOfBlocks(this.animal, pose, beside(pose, -blocks), this.isLow);
    }

    /** Whether a block stops the body on so much way to its left; below 0 to its right. */
    private boolean isClosedBeside(Pose pose, double left) {
        return !SweptBody.isFree(this.animal, pose, beside(pose, left), 0, this.isLow)
                && this.animal.sweptBody().touched() == null;
    }

    private static Pose beside(Pose pose, double left) {
        double x = pose.x() + left * Math.cos(pose.yaw());
        double z = pose.z() + left * Math.sin(pose.yaw());
        return new Pose(x, z, pose.yaw(), 0, 0);
    }

    /**
     * Tries the next pose of the ring. A walk straight in begins with the first one when only its
     * last step is left: so near no curve may lead to the middle of its aim.
     */
    @Override
    public boolean comesInElsewhere() {
        Aim aim = this.navigation.actAim();
        boolean isOnRing = this.stand.comesInAgain();
        boolean isLastStep = this.path.getNextNodeIndex() == this.path.getNodeCount() - 1;
        if (this.stand.isNone() || aim == null || (!isOnRing && !isLastStep)) {
            return false;
        }
        if (isOnRing ? this.stand.takeNext() : this.takesRing(aim)) {
            return true;
        }
        if (ActReach.canActFrom(this.animal, aim, this.animal.position())) {
            this.findNoWayIn();
            return true;
        }
        // Another path may come in from elsewhere.
        this.progress.ringFailed(this.animal.position());
        this.stand.goStraightIn();
        return false;
    }

    // Jumps, climbs and ways that fail.

    /** Starts the jump at a take-off, or gives the path up where it cannot jump. */
    private boolean isJumping(Path path) {
        int next = path.getNextNodeIndex();
        if (JumpEdge.isLandingAt(path, next) && !this.isOver(path, next)) {
            // Something stopped the jump beside its landing, and no step leads there.
            this.refuseJump(path, next - 1);
            return true;
        }
        if (next != this.lastPlace || !JumpEdge.isTakeOff(path, next)) {
            return false;
        }
        double reachY = this.navigation.getMaxVerticalDistanceToWaypoint();
        switch (this.takeOffs.tick(path, this.passPoints.flight(), reachY)) {
            case JUMPS -> {
                this.meetings.end();
                this.planner.passJump(path);
            }
            case LANDING_TAKEN -> {
                return !this.waitsForLanding(path);
            }
            case REFUSED -> this.refuseJump(path, next);
            case NOT_YET -> {
                if (this.takeOffs.waitsForGap()) {
                    // It is not stuck: the config holds the jump.
                    this.progress.pause(this.level.getGameTime());
                }
                return false;
            }
        }
        return true;
    }

    /**
     * Whether the animal waits at its take-off for the one on the landing, by the rules of any
     * other way in use. When that wait is over the way failed. The next searches still take the
     * jump, but not where the other one rests, or is a vehicle that stands or a boat: that one
     * stays there.
     */
    private boolean waitsForLanding(Path path) {
        Obstacle other = this.takeOffs.onLanding();
        int takeOff = path.getNextNodeIndex();
        // Before the fence it is not at its goal, whoever stands there.
        if (this.meetings.waitsBefore(other)) {
            return true;
        }
        this.meetings.end();
        if (!other.isCreature()) {
            this.refuseJump(path, takeOff);
            return false;
        }
        if (Meetings.isResting(other)) {
            this.takeOffs.refuse(path, takeOff);
        }
        this.giveUp(path);
        return false;
    }

    /** Whether the body is at a place, or in the air above it. */
    private boolean isOver(Path path, int index) {
        double reach = this.reach(path, index);
        return this.isAtHeight(path, index)
                && Math.abs(this.animal.getX() - this.x(path, index)) <= reach
                && Math.abs(this.animal.getZ() - this.z(path, index)) <= reach;
    }

    private void refuseJump(Path path, int takeOff) {
        this.takeOffs.refuse(path, takeOff);
        this.navigation.giveUpPath();
    }

    /**
     * Stands, because no curve leads on along this path: the next try of the order is due ({@link
     * OrderProgress#wayFailed}), and the stuck steps begin it. On a lead or with a rider it is not
     * stuck: somebody else leads it, and the clock of its order stands.
     */
    private void giveUp(Path failed) {
        this.failedPath = failed;
        if (!this.animal.isLeashed() && !this.animal.isVehicle()) {
            this.progress.wayFailed(this.level.getGameTime());
        }
    }

    /** Returns whether the path in use is the one that failed: the animal stands. */
    boolean hasPathFailed() {
        return this.failedPath != null && this.failedPath == this.navigation.getPath();
    }

    /** The animal sets off on a path: it looks at it, also when it is the one that failed. */
    void lookAgain() {
        this.failedPath = null;
    }

    /**
     * No curve leads on from where the body stands. When the way turns off here, the animal goes
     * backward first ({@link BackOut}), and asks a new path from there. Else the way through this
     * corner is closed for the order, and a try is due. Where an animal or a player closes it, it
     * waits first, and the corner stays open: the other one can go at any time.
     */
    @Override
    public void cornerFailed(OrderProgress.Closure way) {
        Path failed = this.path;
        int next = failed.getNextNodeIndex();
        double pace = this.groundSpeed(this.speedModifier());
        Obstacle inWay = this.meetings.nextInWay(failed, this, pace);
        // Nobody is on the path, but one that walks past beside it can close the curves.
        Obstacle other = inWay == null ? this.meetings.walkerIn(way.tested()) : inWay;
        if (this.meetings.stopsBefore(other, failed)) {
            return;
        }
        if (JumpEdge.isTakeOff(failed, next)) {
            double reachY = this.navigation.getMaxVerticalDistanceToWaypoint();
            if (!this.takeOffs.isLinedUp(failed, this.passPoints.flight(), reachY)) {
                // From another side it can still line up there, so only this way in is closed.
                this.progress.close(way);
                this.giveUp(failed);
            }
            // Else it waits there for its jump, and that has a time limit of its own.
            return;
        }
        if (this.giveUpGap() || this.passPoints.releaseWayOut(this.inSight)) {
            // The next look leads it on as it is.
            return;
        }
        boolean isAtLedge = this.isNearLedge(failed);
        boolean goesBack =
                !WalkPlanner.isNearAShortEnd(failed)
                        && this.needsTurn(failed, next)
                        && this.beginsWayOut(way.corner(), way);
        this.isForLedge = goesBack && isAtLedge;
        if (!goesBack && isAtLedge) {
            this.progress.close(way);
            this.leaveLedge();
        } else if (!goesBack) {
            if (!Meetings.leavesWayOpen(other)) {
                this.progress.close(way);
            }
            this.giveUp(failed);
        }
    }

    /**
     * Whether the way goes on beside the heading, at one of the next places. Then the turn has too
     * little room, and there is more of it farther back. A way that is closed straight ahead needs
     * another path.
     */
    private boolean needsTurn(Path path, int next) {
        Vec3 heading = Vec3.directionFromRotation(0, this.animal.getYRot());
        int last = Math.min(next + TURN_PLACES, path.getNodeCount());
        for (int i = next; i < last; i++) {
            double x = this.x(path, i) - this.animal.getX();
            double z = this.z(path, i) - this.animal.getZ();
            double way = Mth.length(x, z);
            if (way > TURN_BLOCKS && x * heading.x + z * heading.z < TURN_COS * way) {
                return true;
            }
        }
        return false;
    }

    /** No way leads out over this ledge. The same path again would be no better. */
    private void leaveLedge() {
        this.progress.wayFailed(this.level.getGameTime());
        this.navigation.stop();
    }

    /** Returns the place to which the path leads from here, behind the first turn. */
    private Vec3 farPlace(Path path) {
        double far = ROUND_RADII * this.limits().radius();
        int last = path.getNodeCount() - 1;
        int i = Math.min(path.getNextNodeIndex(), last);
        while (i < last
                && Mth.length(
                                this.x(path, i) - this.animal.getX(),
                                this.z(path, i) - this.animal.getZ())
                        < far) {
            i++;
        }
        return new Vec3(this.x(path, i), 0, this.z(path, i));
    }

    // The way in.

    /**
     * Looks whether the animal can get out again, when it could not go back by the way that it came
     * ({@link BackOut}): the path leads down over an edge, or by a jump to an end between walls. A
     * hunter follows its prey anywhere, and out of water leads another search.
     */
    private void lookAtEntry(Path path) {
        this.entry.stop();
        int last = path.getNodeCount() - 1;
        Node end = path.getNode(last);
        if (this.animal.getTarget() != null
                || this.isOverWater(this.nodeX(end), end.y, this.nodeZ(end))) {
            return;
        }
        for (int i = last; i >= Math.max(1, path.getNextNodeIndex()); i--) {
            if (this.isPastStepDown(path, i)
                    || (this.isPastFence(path, i) && this.endsBetweenWalls(path))) {
                this.entry.begin(path, i);
                return;
            }
        }
    }

    /**
     * Whether a path comes to a place by a jump over something. From a ledge onto which it jumped
     * the animal gets down again.
     */
    private boolean isPastFence(Path path, int index) {
        return JumpEdge.isLandingAt(path, index)
                && path.getNode(index).y <= path.getNode(index - 1).y;
    }

    /** Whether the end of a path has less room on both sides than the smallest circle needs. */
    private boolean endsBetweenWalls(Path path) {
        Pose end = this.comesTo(path, path.getNodeCount() - 1);
        return this.isBetweenWalls(end, this.limits().radius());
    }

    private boolean isPastStepDown(Path path, int index) {
        if (!this.isDrop(path, index)) {
            return false;
        }
        double above = this.feetAt(path.getNode(index - 1)).y;
        return above - this.feetAt(path.getNode(index)).y > this.animal.maxUpStep();
    }

    /** Whether the animal may go on. Where it could not leave again, that way is closed. */
    private boolean mayGoIn(Path path) {
        if (!this.entry.isLooking()) {
            return true;
        }
        this.asksBlocksOnly = true;
        this.entry.tick();
        this.asksBlocksOnly = false;
        if (this.entry.isClosed()) {
            this.progress.close(this.entry.closure(this.pose()));
            this.giveUp(path);
        }
        return !this.entry.isLooking() && !this.entry.isClosed();
    }

    /** Returns the pose in which the animal comes to a place behind the first one. */
    private Pose comesTo(Path path, int index) {
        double x = this.x(path, index);
        double z = this.z(path, index);
        double wayX = x - this.x(path, index - 1);
        double wayZ = z - this.z(path, index - 1);
        Pose pose = new Pose(x, z, Math.atan2(-wayX, wayZ), 0, 0);
        this.animal.sweptBody().noteFeet(pose, this.feetAt(path.getNode(index)).y);
        return pose;
    }

    // The way out backward.

    /**
     * Lets the animal go back by the way that it came, once for each turn of its order.
     *
     * @param corner the corner at which it has no room
     * @param closed the way through that corner, which is closed from now on; null when no block
     *     closes one
     * @return false when it may not go back now
     */
    private boolean beginsWayOut(BlockPos corner, OrderProgress.@Nullable Closure closed) {
        if (this.backPace() == 0 || !this.progress.beginBackOut(corner)) {
            return false;
        }
        this.orderOfWayOut = this.progress.order();
        this.isForAct = false;
        this.isForLedge = false;
        this.isForOther = false;
        this.closedBehind = closed;
        this.wayRound = null;
        Vec3 far = this.farPlace(this.path);
        Pose now = this.pose();
        boolean isBack =
                (far.x - now.x()) * Math.sin(now.yaw()) > (far.z - now.z()) * Math.cos(now.yaw());
        this.backOut.begin(this.trail, from -> this.yawOut(from, isBack ? null : far));
        this.progress.grantTime(this.backOut.workedOutTicks(), this.level.getGameTime());
        if (closed != null) {
            // Not again to where it has no room. It asks one other path, and goes back meanwhile.
            this.progress.close(closed);
            this.navigation.recomputePath();
        }
        return true;
    }

    /**
     * Looks for the way back out of the passage of another one, once for each meeting. The animal
     * goes it when it is free: that is its one way back for this turn.
     */
    private void looksForAWayBack(BlockPos corner) {
        this.meetings.beginWayBack();
        if (this.backPace() == 0 || !this.progress.mayBackOut(corner)) {
            return;
        }
        this.orderOfWayOut = this.progress.order();
        this.isForAct = false;
        this.isForLedge = false;
        this.isForOther = true;
        this.closedBehind = null;
        this.wayRound = null;
        this.cornerOfOther = corner;
        this.backOut.beginForOther(this.trail);
    }

    /** Leads the animal for one tick of that look. With no free way back it only waits on. */
    private void lookForAWayBack() {
        BackOut.Answer answer = this.backOut.tick();
        long now = this.level.getGameTime();
        if (answer != BackOut.Answer.GOES_ON || this.backOut.looksToEnd()) {
            this.progress.pause(now);
            return;
        }
        this.progress.beginBackOut(this.cornerOfOther);
        this.progress.grantTime(this.backOut.workedOutTicks(), now);
        this.meetings.tellThatItGoesBack();
    }

    /**
     * Returns the yaw in which the path round the closed corner leads on from a pose. With none it
     * is that to a place, or back.
     */
    private double yawOut(Pose from, @Nullable Vec3 far) {
        if (this.wayRound == null) {
            return far == null
                    ? from.yaw() + Math.PI
                    : Math.atan2(from.x() - far.x, far.z - from.z());
        }
        int last = this.wayRound.getNodeCount() - 1;
        int near = 0;
        double least = Double.POSITIVE_INFINITY;
        for (int i = 0; i <= last; i++) {
            double way = this.blocksTo(this.wayRound, i, from);
            if (way <= least) {
                near = i;
                least = way;
            }
        }
        while (near < last
                && this.blocksTo(this.wayRound, near, from)
                        < ROUND_RADII * this.limits().radius()) {
            near++;
        }
        return Math.atan2(
                from.x() - this.x(this.wayRound, near), this.z(this.wayRound, near) - from.z());
    }

    private double blocksTo(Path path, int index, Pose from) {
        return Mth.length(this.x(path, index) - from.x(), this.z(path, index) - from.z());
    }

    /**
     * Returns whether the animal goes out backward now, or on its curve out: a way of the planner
     * or of {@link BackOut} has the body until its end.
     */
    boolean isBackingOut() {
        return this.backOut.isRunning() || this.planner.isBackingOut();
    }

    /** Lets a test hear why the looks of this animal refuse each way. */
    void tellRefusals(Consumer<String> listener) {
        this.planner.tellRefusals(listener);
    }

    /** Returns whether it goes out by the way that it came, and not on a way of the planner. */
    boolean isOffItsPath() {
        return this.backOut.isRunning();
    }

    /** Returns {@link BackOut#comesTo}. */
    boolean comesToOnItsWayOut(double blocks, double partBlocks, Predicate<Pose> kind) {
        return this.backOut.comesTo(blocks, partBlocks, kind);
    }

    /** Leads the animal out for one tick. A new path waits for the end. */
    void goOut() {
        if (!this.isOffItsPath()) {
            this.goOutOnPath();
            return;
        }
        if (this.hasOperation()) {
            this.backOut.stop();
            return;
        }
        if (this.backOut.looksToEnd()) {
            this.lookForAWayBack();
            return;
        }
        Path waiting = this.navigation.getPath();
        boolean isNew = waiting != null && waiting != this.path;
        if (this.wayRound == null && this.closedBehind != null && isNew) {
            this.wayRound = waiting;
            this.backOut.noteNewWay();
        }
        BackOut.Answer answer = this.backOut.tick();
        if (this.backOut.isWaiting()) {
            this.progress.pause(this.level.getGameTime());
        }
        if (answer == BackOut.Answer.GOES_ON || waiting == null) {
            return;
        }
        if (answer == BackOut.Answer.HELD && this.closedBehind != null) {
            this.progress.open(this.closedBehind);
        }
        if (answer == BackOut.Answer.IS_OUT && this.isForOther) {
            this.meetings.waitOutside();
        } else if (answer == BackOut.Answer.IS_OUT) {
            this.navigation.giveUpPath();
        } else if (this.orderOfWayOut != this.progress.order()) {
            // The new order goes on along its own path from where it stands.
            return;
        } else if (this.isForAct) {
            this.hasNoWayIn();
        } else if (this.isForLedge) {
            this.leaveLedge();
        } else if (this.wayRound == null) {
            this.giveUp(waiting);
        }
        // Else it tries the way round from where it stands.
    }

    /**
     * The planner leads it out along the path for which it went back. With another animal behind it
     * for too long that way failed: the planner would only find the same one again. An order that
     * began meanwhile goes on along its own path from there.
     */
    private void goOutOnPath() {
        this.trail.note(this.pose());
        boolean isLost = this.headway.isLost(this.pose());
        if (isLost) {
            this.planner.lookAnew();
        }
        if (!isLost || !this.control().isHeldBackward()) {
            this.walkPath(this.path);
        } else if (this.orderOfWayOut == this.progress.order()) {
            this.giveUp(this.path);
        }
        if (this.control().isHeldBackward()) {
            this.progress.pause(this.level.getGameTime());
        }
        Path waiting = this.navigation.getPath();
        this.pathOnWayOut = waiting == this.path ? null : waiting;
    }

    @Override
    public double straightBehind() {
        return this.trail.straightBehind(this.pose());
    }

    @Override
    public void takeBend(double bend) {
        this.control().takeBend(bend);
    }

    @Override
    public boolean hasNoseRoom(Pose pose) {
        return this.animal.sweptBody().hasNoseRoom(pose);
    }

    @Override
    public boolean meetsBody(Pose from, Pose to) {
        return SweptBody.meetsBody(this.animal, from, to);
    }

    @Override
    public boolean isStoppedByBody() {
        return Meetings.leavesWayOpen(this.animal.sweptBody().touched());
    }

    @Override
    public boolean leadsIntoWater(Pose from, Pose to) {
        return this.animal.sweptBody().leadsIntoWater(from, to);
    }

    @Override
    public double calmPace() {
        return this.groundSpeed(WALK_MODIFIER);
    }

    // A swimmer before its ledge.

    /** Whether the swimmer has to climb out within the room that it needs to line up. */
    private boolean isNearLedge(Path path) {
        int ledge = this.ledgeOn(path);
        double x = this.x(path, Math.min(ledge, path.getNodeCount() - 1)) - this.animal.getX();
        double z = this.z(path, Math.min(ledge, path.getNodeCount() - 1)) - this.animal.getZ();
        return ledge < path.getNodeCount()
                && Mth.length(x, z) <= LINE_UP_RADII * this.limits().radius();
    }

    /**
     * Returns the first place from the next one on that lies on a ledge up to which the swimmer has
     * to climb; the count of the places for none.
     */
    private int ledgeOn(Path path) {
        if (this.ledgeTick != this.animal.tickCount) {
            this.ledgeTick = this.animal.tickCount;
            this.ledgePlace = path.getNextNodeIndex();
            int last = Math.min(this.ledgePlace + CurveLook.PLACES_AHEAD, path.getNodeCount());
            while (this.ledgePlace < last && !this.control().isLedgeAt(path, this.ledgePlace)) {
                this.ledgePlace++;
            }
            this.ledgePlace = this.ledgePlace == last ? path.getNodeCount() : this.ledgePlace;
        }
        return this.ledgePlace;
    }

    @Override
    public boolean isBeforeLedge(Path path, int index) {
        int ledge = this.ledgeOn(path);
        return index < ledge && ledge < path.getNodeCount();
    }

    // The animal.

    @Override
    public Pose pose() {
        return this.control().pose();
    }

    @Override
    public Limits limits() {
        return this.control().limits();
    }

    @Override
    public boolean hasOperation() {
        return this.control().moveOperation() != MoveOperation.NONE;
    }

    /**
     * As {@link SweptBody#isFree}, and a path that goes round water is not cut short through it.
     * The body still may hang over the water, as at a place of the search. Where the path leads
     * over an edge that is higher than a step, the body may take that drop along its line, and so
     * it may on a walk straight to a place. In a pass point it goes straight. On its way out
     * backward the body leaves the path, and it goes where it came from.
     */
    @Override
    public boolean isFree(Pose from, Pose to, double margin) {
        if (this.isOffItsPath() || this.asksBlocksOnly) {
            // One that ducks gets low where it needs to, as it did on its way in.
            boolean mayDuck = LowPose.isOpenTo(this.animal);
            return SweptBody.isFree(this.animal, from, to, margin, mayDuck)
                    && !(this.control().isSwimming() && this.swimsIntoFence(from, to));
        }
        if (this.passPoints.isLineLeftBy(from, to)) {
            return false;
        }
        SweptBody body = this.animal.sweptBody();
        body.keepOff(this.stand.solidGoal());
        int drop = this.dropNear(to);
        if (drop > 0) {
            Node above = this.path.getNode(drop - 1);
            Node below = this.path.getNode(drop);
            double yaw = Math.atan2(above.x - below.x, below.z - above.z);
            body.mayDropTo(below.y, yaw);
        } else if (this.path == null && this.straightTo != null) {
            // No path says where the ground lies: it goes as deep as the animal may.
            double yaw =
                    Math.atan2(
                            this.animal.getX() - this.straightTo.x,
                            this.straightTo.z - this.animal.getZ());
            body.mayDropTo(Double.NEGATIVE_INFINITY, yaw);
        }
        boolean isFree = SweptBody.isFree(this.animal, from, to, margin, this.isLow);
        body.mayDropTo(SweptBody.NO_DROP, 0);
        if (!isFree || this.control().isSwimming()) {
            return isFree && !this.swimsIntoFence(from, to);
        }
        return this.path == null || this.animal.isInWater() || !this.cutsThroughWater(from, to);
    }

    /**
     * Whether the way of a swimmer leads into an electric fence. The body can fit under a wire, but
     * the search takes it through none. A body that is in one already may leave it.
     */
    private boolean swimsIntoFence(Pose from, Pose to) {
        AABB now = this.animal.getBoundingBox();
        double top = Math.max(now.maxY, this.animal.waterTopY() + 1) - now.minY;
        AABB body = now.setMaxY(now.minY + top).deflate(1.0E-7);
        AABB start = body.move(from.x() - this.animal.getX(), 0, from.z() - this.animal.getZ());
        Level level = this.animal.level();
        double x = to.x() - from.x();
        double z = to.z() - from.z();
        int parts = Math.max(1, Mth.ceil(Mth.length(x, z)));
        for (int i = 0; i < parts; i++) {
            AABB part =
                    start.move(x * i / parts, 0, z * i / parts)
                            .expandTowards(x / parts, 0, z / parts);
            if (BlockReads.hasElectricFence(level, part)) {
                return !BlockReads.hasElectricFence(level, start);
            }
        }
        return false;
    }

    /**
     * Whether the way down to a place can be higher than a step. The rows of the path do not tell
     * by themselves: from a lily pad or a slab the ground lies up to a block deeper than the row.
     */
    private boolean isDrop(Path path, int index) {
        int down = path.getNode(index - 1).y - path.getNode(index).y;
        return down > 0 && down + 1 > this.animal.maxUpStep();
    }

    /** Returns the first place below an edge of the path near a pose, or 0 for none. */
    private int dropNear(Pose at) {
        if (this.path == null || !this.hasDrop) {
            return 0;
        }
        double near = this.animal.getBbWidth() / 2 + 1;
        for (int i = Math.max(1, this.place); i <= this.lastPlace; i++) {
            Node below = this.path.getNode(i);
            if (this.isDrop(this.path, i)
                    && Math.abs(this.nodeX(below) - at.x()) <= near
                    && Math.abs(this.nodeZ(below) - at.z()) <= near) {
                return i;
            }
        }
        return 0;
    }

    /**
     * Whether a way goes through water where the path does not. It looks at each block of it but
     * the first one: a body that came up onto a sill still hangs over the water behind it.
     */
    private boolean cutsThroughWater(Pose from, Pose to) {
        double x = to.x() - from.x();
        double z = to.z() - from.z();
        int parts = Math.max(1, Mth.ceil(Mth.length(x, z)));
        for (int i = 1; i <= parts; i++) {
            double placeX = from.x() + x * i / parts;
            double placeZ = from.z() + z * i / parts;
            boolean isInSameCell =
                    Mth.floor(placeX) == Mth.floor(from.x())
                            && Mth.floor(placeZ) == Mth.floor(from.z());
            if (!isInSameCell
                    && this.isOverWater(placeX, this.animal.getY(), placeZ)
                    && !this.leadsThroughWater(placeX, placeZ)) {
                return true;
            }
        }
        return false;
    }

    private boolean isOverWater(double x, double feetY, double z) {
        BlockPos feet = BlockPos.containing(x, feetY + TOUCH_BLOCKS, z);
        return this.isWater(feet) || this.isWater(feet.below());
    }

    private boolean isWater(BlockPos pos) {
        return !this.level.getFluidState(pos).isEmpty();
    }

    /** Whether the path itself goes through water near a place, within a block of the body. */
    private boolean leadsThroughWater(double x, double z) {
        double near = this.animal.getBbWidth() / 2 + 1;
        int last = Math.min(this.place + CurveLook.PLACES_AHEAD, this.path.getNodeCount() - 1);
        for (int i = Math.max(0, this.place - 1); i <= last; i++) {
            Node node = this.path.getNode(i);
            if (Math.abs(this.nodeX(node) - x) <= near
                    && Math.abs(this.nodeZ(node) - z) <= near
                    && this.isOverWater(node.x + 0.5, node.y, node.z + 0.5)) {
                return true;
            }
        }
        return false;
    }

    /**
     * As long as the parts in which {@link SweptBody} tests an interval, but not so short that a
     * small body needs many ticks for one look.
     */
    @Override
    public double interval() {
        return Math.max(INTERVAL_WIDTHS * this.animal.getBbWidth(), LEAST_INTERVAL);
    }

    @Override
    public boolean isOnABank(Pose end) {
        double above = this.animal.sweptBody().feetAt(end) - this.animal.getY();
        return this.animal.isInWater() && above > LEVEL_BLOCKS;
    }

    @Override
    public void resetTested() {
        this.animal.sweptBody().resetTested();
    }

    @Override
    public AABB testedBox() {
        return SweptBody.testedBox(this.animal);
    }

    @Override
    public long boxTests() {
        return this.animal.sweptBody().boxTests();
    }

    @Override
    public boolean mayAimAt(double x, double z) {
        return !LabHatchling.blocksMove(this.animal, x, z);
    }

    @Override
    public double groundSpeed(double speedModifier) {
        return this.control().groundSpeed(speedModifier);
    }

    @Override
    public double fastestStroll() {
        return this.control().fastestStroll();
    }

    @Override
    public double backPace() {
        return this.control().backPace();
    }

    @Override
    public boolean isInAir() {
        return this.control().isInAir();
    }

    /**
     * Whether a block stopped the last move, or the body lies in one: something set a block into
     * its side. A body in a long wall has no free step along it, so it has to get out first.
     */
    @Override
    public boolean isBlocked() {
        return this.animal.horizontalCollision || !this.isFreeAt(0, 0);
    }

    @Override
    public boolean isStopped() {
        return this.animal.horizontalCollision;
    }

    @Override
    public boolean hasRoomAt(double x, double z) {
        return this.isFreeAt(x, z, GAME_TOUCH_BLOCKS);
    }

    /** Whether no block is in the movement box after a step to the side. */
    private boolean isFreeAt(double x, double z) {
        return this.isFreeAt(x, z, TOUCH_BLOCKS);
    }

    /**
     * As {@link #isFreeAt(double, double)}.
     *
     * @param touch how deep each side may lie in a block, in blocks
     */
    private boolean isFreeAt(double x, double z, double touch) {
        AABB box = this.animal.getBoundingBox().move(x, 0, z).deflate(touch, TOUCH_BLOCKS, touch);
        return BlockReads.isFreeFor(
                this.level,
                this.animal,
                box,
                ThinCover.readAsAir(this.animal),
                this.animal.blockFilter());
    }

    /**
     * A body that lies in a block or in another body may slide too, as long as it goes no deeper.
     * It slides into no block that hurts it. Such a block can have no shape that stops it: fire has
     * none.
     */
    @Override
    public boolean slide(double x, double z) {
        Pose now = this.pose();
        Pose aside = new Pose(now.x() + x, now.z() + z, now.yaw(), now.speed(), 0);
        boolean isFree =
                this.isFreeAt(x, z) || SweptBody.isFree(this.animal, now, aside, 0, this.isLow);
        if (!isFree || this.entersHarm(x, z) || this.meetsBody(now, aside)) {
            return false;
        }
        this.animal.setPos(this.animal.getX() + x, this.animal.getY(), this.animal.getZ() + z);
        return true;
    }

    /**
     * Whether a step to the side leads into a block that hurts the body. The patch in which it
     * stands already does not count, so it can slide out of that.
     */
    private boolean entersHarm(double x, double z) {
        AABB here = this.animal.getBoundingBox().deflate(GAME_TOUCH_BLOCKS);
        AABB way = here.minmax(here.move(x, 0, z));
        return BlockReads.entersHarm(this.level, here, way, this.animal.blockFilter());
    }

    @Override
    public void drive(double wantedSpeed, double wantedBend, boolean isSprint) {
        if (wantedSpeed != 0) {
            this.passPoints.noteWay(wantedSpeed < 0);
        }
        this.control().drive(wantedSpeed, wantedBend, isSprint);
    }

    @Override
    public void halt() {
        this.control().halt();
    }

    // Its path.

    private double nodeX(Node node) {
        return ProbeGrid.nodeCentre(node.x, this.animal.getBbWidth());
    }

    private double nodeZ(Node node) {
        return ProbeGrid.nodeCentre(node.z, this.animal.getBbWidth());
    }

    @Override
    public double x(Path path, int index) {
        if (this.endsAtAct(path, index)) {
            return this.stand.x();
        }
        Vec3 onLine = this.passPoints.placeOf(path, index);
        return onLine == null ? this.nodeX(path.getNode(index)) : onLine.x;
    }

    @Override
    public double z(Path path, int index) {
        if (this.endsAtAct(path, index)) {
            return this.stand.z();
        }
        Vec3 onLine = this.passPoints.placeOf(path, index);
        return onLine == null ? this.nodeZ(path.getNode(index)) : onLine.z;
    }

    /**
     * Vanilla's rule, measured from the place that the body walks to. A wide body walks on to
     * {@value #END_REACH} from the last place: half of its width would end the path of the widest
     * species more than a block before it.
     */
    @Override
    public double reach(Path path, int index) {
        float width = this.animal.getBbWidth();
        if (width > 1 && index == path.getNodeCount() - 1) {
            return END_REACH;
        }
        return width > 0.75F ? width / 2 : 0.75 - width / 2;
    }

    /** On land a place is on another floor when the whole body has room between the two. */
    @Override
    public boolean isOnFloorOf(Path path, int index, Pose end) {
        double above = this.animal.sweptBody().feetAt(end) - path.getNode(index).y;
        return this.animal.isInWater() || Math.abs(above) <= this.animal.getBbHeight();
    }

    /**
     * A swimmer has its feet deep below the surface, where a swim node lies, so it is at the height
     * of each place under the surface. The last place also counts from the next stair above it.
     */
    @Override
    public boolean isAtHeight(Path path, int index) {
        double height = path.getNode(index).y;
        double above = this.animal.getY() - height;
        return Math.abs(above) < this.navigation.getMaxVerticalDistanceToWaypoint()
                || (above > 0 && !this.animal.onGround())
                || (above < 0 && this.isBelowPassPoint(path, index, -above))
                || height <= this.swimRow()
                || (index == path.getNodeCount() - 1 && this.isOnStairAbove(path));
    }

    /**
     * Whether the body only has to step up to a pass point. The point lies before its opening, so
     * the body lines up there before it steps onto the sill.
     */
    private boolean isBelowPassPoint(Path path, int index, double rise) {
        return rise <= this.animal.maxUpStep() && !Double.isNaN(this.lineYaw(path, index));
    }

    /**
     * Whether the body came up or level to the last place of its path and stands on the next stair,
     * at most a block above that place: a part of the body lies on the stair. For vanilla the place
     * is not reached, and a hunter went round it once more before it looked for a new way.
     *
     * <p>With a last step that leads down, or with no place before the last one, the body can still
     * lie on the ledge that it has to leave. Then it walks on until it stands at its place.
     */
    private boolean isOnStairAbove(Path path) {
        int last = path.getNodeCount() - 1;
        if (last == 0 || path.getNode(last - 1).y > path.getNode(last).y) {
            return false;
        }
        double above = this.animal.getY() - path.getNode(last).y;
        return this.animal.onGround() && above > 0 && above <= STAIR_BLOCKS;
    }

    @Override
    public boolean isLevel(Path path, int from, int to) {
        double feet = this.animal.getY();
        for (int i = from; i <= to; i++) {
            if (Math.abs(path.getNode(i).y - feet) > LEVEL_BLOCKS) {
                return false;
            }
        }
        return true;
    }

    @Override
    public double lineYaw(Path path, int index) {
        return this.endsAtAct(path, index)
                ? this.stand.lineYaw()
                : this.passPoints.lineYaw(path, index);
    }

    @Override
    public boolean isOnLine(Pose pose) {
        return this.passPoints.isOnLine(pose);
    }

    @Override
    public boolean giveUpGap() {
        return this.passPoints.releaseGap(this.inSight);
    }

    /** A swimmer has no free way over a bank before it climbs out, so that way is not tested. */
    @Override
    public double wayThrough(Path path, int index, Pose end) {
        PassPoints.Straight straight = this.passPoints.straightAt(path, index);
        return straight == null || this.control().isLedgeAt(path, index + 1)
                ? Double.NaN
                : straight.from(end).blocks();
    }

    /** In the air nothing turns the animal, so it jumps only when it is lined up. */
    @Override
    public boolean isFlightFree(Path path, int index, Pose end) {
        PassPoints.Straight straight = this.passPoints.straightAt(path, index);
        return straight == null
                || !JumpEdge.isTakeOff(path, index)
                || (WalkPlanner.isOnLine(end, straight.x(), straight.z(), straight.yaw())
                        && this.takeOffs.isFlightFree(
                                path, index, end, this.animal.sweptBody().feetAt(end)));
    }

    @Override
    public int lastPlace(Path path) {
        return path == this.path ? this.lastPlace : path.getNodeCount() - 1;
    }

    @Override
    public void moveOn(Path path, boolean isThere) {
        this.cutCorner.goOn(path, isThere, this.level.getGameTime());
        path.advance();
    }

    @Override
    public double speedModifier() {
        return this.navigation.speedModifier();
    }

    @Override
    public boolean isSprint() {
        return this.control().isSprint();
    }

    @Override
    public double stopDistance() {
        boolean isEnd = this.path != null && this.lastPlace == this.path.getNodeCount() - 1;
        return isEnd ? this.stand.stopDistance() : 0;
    }

    /**
     * So far from the end of its path vanilla takes a mob of this width for arrived. Beside a pose
     * on the ring the animal would face past its aim.
     */
    @Override
    public double besideGoal() {
        return this.stand.comesInAgain() ? 0 : this.animal.getBbWidth() / 2;
    }

    /**
     * The speed of the prey of a hunter: it runs on after the path was planned, so the end of the
     * path is no place to brake for.
     */
    @Override
    public double goalSpeedX() {
        LivingEntity prey = this.preyAtTheEnd();
        return prey == null ? 0 : prey.getKnownSpeed().x;
    }

    @Override
    public double goalSpeedZ() {
        LivingEntity prey = this.preyAtTheEnd();
        return prey == null ? 0 : prey.getKnownSpeed().z;
    }

    private @Nullable LivingEntity preyAtTheEnd() {
        boolean leadsToGoal =
                this.path != null
                        && this.path.canReach()
                        && this.lastPlace == this.path.getNodeCount() - 1;
        return leadsToGoal ? this.animal.getTarget() : null;
    }

    // Its place on the path.

    /**
     * The row of the swim node in which the animal swims; NaN, which no place is below, while it
     * does not swim.
     */
    private double swimRow() {
        return WaterNodes.swimRow(this.animal);
    }

    /**
     * Returns vanilla's place of the animal on its path. A swimmer is at the surface, as the swim
     * nodes are.
     */
    Vec3 feet() {
        double row = this.swimRow();
        return Double.isNaN(row)
                ? this.navigation.feetAsVanilla()
                : new Vec3(this.animal.getX(), row, this.animal.getZ());
    }
}
