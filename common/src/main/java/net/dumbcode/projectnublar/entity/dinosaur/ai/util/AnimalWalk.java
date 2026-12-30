package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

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

    /** The way by which the animal came. */
    private final BackOut.Trail trail = new BackOut.Trail();

    /** The block that is read; it is moved for each one. */
    private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();

    /** The last place that the body went past without coming to it. */
    private final CutCorner cutCorner = new CutCorner();

    /** The path that the planner walks; null with none. */
    private @Nullable Path path;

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
     * What is closed when the animal finds no way out backward: the way through its corner. Null
     * when it only has no room to face what it wants to act on.
     */
    private OrderProgress.@Nullable Closure closedBehind;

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
        this.planner = new WalkPlanner(this, this, this.progress);
    }

    private DinoMoveControl control() {
        return this.animal.ownMoveControl();
    }

    // The tick.

    /** Leads the animal for one tick: at most one drive of its control. */
    void tick() {
        this.trail.note(this.pose(), this.limits().radius());
        Vec3 runEnd = this.control().freeRunEnd();
        if (runEnd != null && this.control().isFreeRunBack()) {
            this.leavePath();
            this.control().noteCalmOrder();
            this.control().noteWalk(runEnd.x, runEnd.y, runEnd.z, WALK_MODIFIER);
            this.planner.tick();
            // The planner goes backward for the room of one turn only. The control tests each step.
            this.control().drive(-this.control().backPace(), 0, false);
        } else if (runEnd != null) {
            this.leavePath();
            this.walkStraightTo(runEnd.x, runEnd.y, runEnd.z, WALK_MODIFIER);
            this.control().noteWalk(runEnd.x, runEnd.y, runEnd.z, WALK_MODIFIER);
            this.planner.tick();
        } else if (this.navigation.isDone()) {
            this.leavePath();
            this.planner.tick();
        } else {
            this.walkPath(this.navigation.getPath());
        }
    }

    private void walkPath(Path path) {
        if (path == this.failedPath) {
            return;
        }
        this.failedPath = null;
        if (path != this.path && !this.takeUp(path)) {
            return;
        }
        if (path.getNextNodeIndex() != this.place) {
            this.notePlace(path);
        }
        if (this.passPoints.takeUpGapAgain(path, this.walker(), this.limits().radius())) {
            this.planner.lookAnew();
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
        this.comeInAgain(path);
        if (this.isBackingOut()) {
            return;
        }
        if (this.looksForAWayIn() && !this.progress.pauseAtRing(this.level.getGameTime())) {
            this.findNoWayIn();
            return;
        }
        this.planner.tick();
    }

    /** Takes a new path into use. One that the planner refuses is given up. */
    private boolean takeUp(Path path) {
        this.path = path;
        this.isLow = this.navigation.isLow(path);
        this.endAtAct(path);
        this.passPoints.findEdges(path, this.walker(), this.limits().radius());
        this.notePlace(path);
        this.readPassPoints(path);
        int next = path.getNextNodeIndex();
        // The place was looked up on the whole path, and a walk to an act ends sooner.
        int proposed = Math.min(this.navigation.proposedPlace(path), path.getNodeCount() - 1);
        if (this.planner.adopt(path, proposed)
                || (proposed > next && this.planner.adopt(path, next))) {
            return true;
        }
        this.stop();
        this.giveUp(path);
        return false;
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
                    Math.hypot(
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
        this.planner.direct(x, y, z, speedModifier);
    }

    /** Returns the state of the order of the animal. */
    OrderProgress orderProgress() {
        return this.progress;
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
        if (!this.beginsWayOut(this.path.getNodePos(Math.max(this.place - 1, 0)), null)) {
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
        return !this.endsAtAct(path, index) || this.stand.mayGoBack();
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
            case JUMPS -> this.planner.passJump(path);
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
     * OrderProgress#wayFailed}), and the stuck steps begin it.
     */
    private void giveUp(Path failed) {
        this.failedPath = failed;
        this.progress.wayFailed(this.level.getGameTime());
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
     * corner is closed for the order, and a try is due.
     */
    @Override
    public void cornerFailed(OrderProgress.Closure way) {
        Path failed = this.path;
        int next = failed.getNextNodeIndex();
        if (JumpEdge.isTakeOff(failed, next)) {
            double reachY = this.navigation.getMaxVerticalDistanceToWaypoint();
            if (!this.takeOffs.isLinedUp(failed, this.passPoints.flight(), reachY)) {
                this.refuseJump(failed, next);
            }
            // Else it waits there for its jump, and that has a time limit of its own.
            return;
        }
        if (this.giveUpGap() || this.passPoints.releaseWayOut(this.inSight)) {
            // The next look leads it on as it is.
            return;
        }
        if (this.isNearLedge(failed)) {
            // No way leads out over this ledge. The same path again would be no better.
            this.progress.close(way);
            this.progress.wayFailed(this.level.getGameTime());
            this.navigation.stop();
            return;
        }
        if (WalkPlanner.isNearAShortEnd(failed)
                || !this.needsTurn(failed, next)
                || !this.beginsWayOut(way.corner(), way)) {
            this.progress.close(way);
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
            double way = Math.hypot(x, z);
            if (way > TURN_BLOCKS && x * heading.x + z * heading.z < TURN_COS * way) {
                return true;
            }
        }
        return false;
    }

    /** Returns the place to which the path leads from here, behind the first turn. */
    private Vec3 farPlace(Path path) {
        double far = ROUND_RADII * this.limits().radius();
        int last = path.getNodeCount() - 1;
        int i = Math.min(path.getNextNodeIndex(), last);
        while (i < last
                && Math.hypot(
                                this.x(path, i) - this.animal.getX(),
                                this.z(path, i) - this.animal.getZ())
                        < far) {
            i++;
        }
        return new Vec3(this.x(path, i), 0, this.z(path, i));
    }

    // The way out backward.

    /**
     * Lets the animal go back by the way that it came, once for each turn of its order.
     *
     * @param corner the corner at which it has no room
     * @param closed what is closed when no way out is found, or null
     * @return false when it may not go back now
     */
    private boolean beginsWayOut(BlockPos corner, OrderProgress.@Nullable Closure closed) {
        if (this.backPace() == 0 || !this.progress.beginBackOut(corner)) {
            return false;
        }
        this.closedBehind = closed;
        Vec3 far = this.farPlace(this.path);
        this.backOut.begin(this.trail, far.x, far.z);
        this.progress.grantTime(this.backOut.workedOutTicks(), this.level.getGameTime());
        return true;
    }

    /** Returns whether the animal goes out backward now, or on its curve out: it has the body. */
    boolean isBackingOut() {
        return this.backOut.isRunning();
    }

    /** Returns {@link BackOut#comesTo}. */
    boolean comesToOnItsWayOut(double blocks, double partBlocks, Predicate<Pose> kind) {
        return this.backOut.comesTo(blocks, partBlocks, kind);
    }

    /** Leads the animal out for one tick. The path waits, and so does a new one. */
    void goOut() {
        if (this.hasOperation()) {
            this.backOut.stop();
            return;
        }
        BackOut.Answer answer = this.backOut.tick();
        if (this.backOut.isWaiting()) {
            this.progress.pause(this.level.getGameTime());
        }
        Path waiting = this.navigation.getPath();
        if (answer == BackOut.Answer.GOES_ON || waiting == null) {
            return;
        }
        if (answer == BackOut.Answer.IS_OUT) {
            this.navigation.giveUpPath();
        } else if (this.closedBehind == null) {
            this.hasNoWayIn();
        } else {
            this.progress.close(this.closedBehind);
            this.giveUp(waiting);
        }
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
                && Math.hypot(x, z) <= LINE_UP_RADII * this.limits().radius();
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
     * over an edge that is higher than a step, the body may take that drop along its line. In a
     * pass point it goes straight. On its way out backward the body leaves the path, and it goes
     * where it came from.
     */
    @Override
    public boolean isFree(Pose from, Pose to, double margin) {
        if (this.isBackingOut()) {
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
        }
        boolean isFree = SweptBody.isFree(this.animal, from, to, margin, this.isLow);
        if (drop > 0) {
            body.mayDropTo(SweptBody.NO_DROP, 0);
        }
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
        int parts = Math.max(1, Mth.ceil(Math.hypot(x, z)));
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
        int parts = Math.max(1, Mth.ceil(Math.hypot(x, z)));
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
    public double backPace() {
        return this.control().backPace();
    }

    @Override
    public boolean isInAir() {
        return !this.animal.onGround() && !this.animal.isInWater() && !this.animal.isInLava();
    }

    /**
     * Whether a block stopped the last move, or the body lies in one: something set a block into
     * its side. A body in a long wall has no free step along it, so it has to get out first.
     */
    @Override
    public boolean isBlocked() {
        return this.animal.horizontalCollision || !this.isFreeAt(0, 0);
    }

    /** Whether no block is in the movement box after a step to the side. */
    private boolean isFreeAt(double x, double z) {
        AABB box = this.animal.getBoundingBox().move(x, 0, z).deflate(TOUCH_BLOCKS);
        return BlockReads.isFreeFor(
                this.level,
                this.animal,
                box,
                ThinCover.readAsAir(this.animal),
                this.animal.blockFilter());
    }

    /** A body that lies in a block may slide too, as long as it goes no deeper. */
    @Override
    public boolean slide(double x, double z) {
        Pose now = this.pose();
        Pose aside = new Pose(now.x() + x, now.z() + z, now.yaw(), now.speed(), 0);
        if (!this.isFreeAt(x, z) && !SweptBody.isFree(this.animal, now, aside, 0, this.isLow)) {
            return false;
        }
        this.animal.setPos(this.animal.getX() + x, this.animal.getY(), this.animal.getZ() + z);
        return true;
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
    public boolean isWayOnFree(Path path, int index, Pose end) {
        PassPoints.Straight straight = this.passPoints.straightAt(path, index);
        if (straight == null || this.control().isLedgeAt(path, index + 1)) {
            return true;
        }
        PassPoints.Straight way = straight.from(end);
        Pose at = end;
        for (double along = this.interval(); along < way.blocks(); along += this.interval()) {
            Pose next = way.at(along);
            if (!this.isFree(at, next, 0)) {
                return false;
            }
            at = next;
        }
        Pose last = way.at(way.blocks());
        if (!this.isFree(at, last, 0)) {
            return false;
        }
        // In the air nothing turns it, so it jumps only when it is lined up.
        return !JumpEdge.isTakeOff(path, index)
                || (WalkPlanner.isOnLine(last, straight.x(), straight.z(), straight.yaw())
                        && this.takeOffs.isFlightFree(
                                path, index, last, this.animal.sweptBody().feetAt(last)));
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
