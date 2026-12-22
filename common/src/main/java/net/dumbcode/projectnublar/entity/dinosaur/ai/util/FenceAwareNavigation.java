package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.Set;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.TurnBrake;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The dinosaurs' navigation: vanilla's ground navigation with the mod's path search
 * ({@link FenceAwareNodeEvaluator}) and five changes of its own.
 * <ul>
 *   <li><b>Goal tolerance</b> (row B53b, {@link #reachRange}): a wide body reaches its goal when it is near it,
 *       because it cannot stand on a goal in a niche that is narrower than the body.</li>
 *   <li><b>Open doors</b> (row B52b, {@link DoorAim}): the search marks each path node whose footprint holds an
 *       open door. From 3 blocks before such a node to 1 block past it the body walks on the middle line of the
 *       free part of the opening, beside the door's panel. The doors are read again in each of these ticks, so a
 *       door that closes ends this at once. A path with no marked node reads no block for it.</li>
 *   <li><b>Places of the path</b> ({@link #followThePath}): a wide body reaches a path node where it walks to, and it
 *       walks on to the last one.</li>
 *   <li><b>Straight run</b> ({@link #runStraight}): on open ground a hunter runs straight at a place farther
 *       on along its path, and not from block centre to block centre.</li>
 *   <li><b>Turns</b> ({@link #turnSpeed}, {@link TurnBrake}): an animal slows down when the next place lies inside its
 *       turning circle, and at an edge or a hazard it turns on the spot. Without this a large hunter walks round the
 *       place, also over an edge beside it.</li>
 * </ul>
 */
public class FenceAwareNavigation extends GroundPathNavigation {

    /** How near a wide body comes to the end of its path, in blocks on each axis. */
    private static final float END_TOLERANCE = 0.5F;
    /** The longest straight run of a hunter, in blocks. */
    private static final int STRAIGHT_BLOCKS = 4;
    /** A place of the path this much higher or lower than the body can lie on another floor. In blocks. */
    private static final double LEVEL_BLOCKS = 1.0;

    /** The place that a hunter last chose for a straight run, on the path of that time. */
    private @Nullable Node straightPlace;

    public FenceAwareNavigation(Mob mob, Level level) {
        super(mob, level);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        this.nodeEvaluator = new FenceAwareNodeEvaluator();
        this.nodeEvaluator.setCanPassDoors(true);
        return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
    }

    @Override
    protected @Nullable Path createPath(
            Set<BlockPos> targets, int radiusOffset, boolean above, int reachRange, float maxPathLength) {
        int range = reachRange(reachRange, this.mob.getBbWidth());
        Path found = super.createPath(targets, radiusOffset, above, range, maxPathLength);
        // Vanilla gives the path in use back for the same target: no search ran, and its doors are marked.
        if (found != null && found != this.path) {
            this.markDoors(found);
        }
        return found;
    }

    /**
     * Returns the distance to its goal at which a search ends: at least half the block columns of the body.
     *
     * @param given the distance that the caller asked for, in blocks
     * @param width the hitbox width, in blocks
     */
    static int reachRange(int given, float width) {
        return Math.max(given, BodyFit.cells(width) / 2);
    }

    private void markDoors(Path found) {
        FenceAwareNodeEvaluator evaluator = (FenceAwareNodeEvaluator) this.nodeEvaluator;
        for (int i = 0; i < found.getNodeCount(); i++) {
            Node node = found.getNode(i);
            if (evaluator.holdsOpenDoor(node)) {
                found.replaceNode(i, new DoorAim.DoorNode(node));
            }
        }
    }

    /**
     * Vanilla's rule, with one change: each distance is measured from the place that the body walks to
     * ({@link Path#getEntityPosAtNode}). Vanilla measures from the middle of the node's own block, half a block or more
     * beside that place for a body wider than a block, so a wide body can circle a node that it already stood on.
     * NeoForge corrects one of the two tests, so without this the loaders also walk differently.
     *
     * <p>A wide body walks on to {@link #END_TOLERANCE} from the last node; vanilla's half body width would end the
     * path of the widest species more than a block before it.
     *
     * <p>For a hunter the next place is the farthest one that it can run straight at.
     */
    @Override
    protected void followThePath() {
        if (this.mob.getTarget() != null) {
            this.runStraight();
        }
        Vec3 feet = this.getTempMobPos();
        Vec3 place = this.path.getNextEntityPos(this.mob);
        float width = this.mob.getBbWidth();
        this.maxDistanceToWaypoint = width > 0.75F ? width / 2.0F : 0.75F - width / 2.0F;
        if (width > 1.0F && this.path.getNextNodeIndex() == this.path.getNodeCount() - 1) {
            this.maxDistanceToWaypoint = END_TOLERANCE;
        }
        boolean isThere = Math.abs(this.mob.getX() - place.x) < this.maxDistanceToWaypoint
                && Math.abs(this.mob.getZ() - place.z) < this.maxDistanceToWaypoint
                && Math.abs(this.mob.getY() - place.y) < this.getMaxVerticalDistanceToWaypoint();
        if (isThere || this.canCutCorner(this.path.getNextNode().type) && this.isPast(feet, place)) {
            this.path.advance();
        }
        this.doStuckDetection(feet);
    }

    /** Vanilla's test whether the body went past a place: the place lies behind it, on the way to the one after. */
    private boolean isPast(Vec3 feet, Vec3 place) {
        int after = this.path.getNextNodeIndex() + 1;
        if (after >= this.path.getNodeCount() || !feet.closerThan(place, 2.0)) {
            return false;
        }
        Vec3 back = place.subtract(feet);
        Vec3 on = this.path.getEntityPosAtNode(this.mob, after).subtract(feet);
        boolean isNear = on.lengthSqr() < back.lengthSqr() || back.lengthSqr() < 0.5;
        return isNear && on.normalize().dot(back.normalize()) < 0.0;
    }

    /**
     * Vanilla walks to the next path node. Near an open door the body walks on the door's line instead, and in a turn
     * it slows down.
     */
    @Override
    public void tick() {
        super.tick();
        if (this.isDone()) {
            return;
        }
        MoveControl<?> control = this.mob.getMoveControl();
        Vec3 aim = DoorAim.steer(this.level, this.path, this.mob.position(), this.mob.getBbWidth());
        if (aim != null) {
            control.setWantedPosition(aim.x, this.getGroundY(aim), aim.z, this.speedModifier);
        }
        if (this.mob instanceof Dinosaur dinosaur) {
            control.setWantedPosition(control.getWantedX(), control.getWantedY(), control.getWantedZ(),
                    this.turnSpeed(dinosaur, control.getWantedX(), control.getWantedZ()));
        }
    }

    /**
     * Ends the path. Vanilla keeps a new plan that it still owes; here that plan belongs to the hunt that ends, and
     * the animal would walk to the old place of its prey.
     */
    @Override
    public void stop() {
        super.stop();
        this.hasDelayedRecomputation = false;
        this.straightPlace = null;
    }

    /**
     * Makes the farthest place of the path that the body can run straight at the next one. A path goes from block
     * centre to block centre, so behind prey that flees at a slant to the grid it bends at most of its places. A body
     * that turns slowly swings from side to side on it and loses a tenth of its speed.
     */
    private void runStraight() {
        int next = this.path.getNextNodeIndex();
        for (int i = Math.min(next + STRAIGHT_BLOCKS, this.path.getNodeCount() - 1); i > next; i--) {
            if (this.isStraightWayFree(this.path.getEntityPosAtNode(this.mob, i))) {
                this.path.setNextNodeIndex(i);
                this.straightPlace = this.path.getNode(i);
                return;
            }
        }
        if (this.path.getNextNode() == this.straightPlace
                && !this.isStraightWayFree(this.path.getNextEntityPos(this.mob))) {
            // The body was pushed aside, or a block changed. Vanilla plans a new path at its next tick.
            this.hasDelayedRecomputation = true;
        }
    }

    /**
     * Whether the way to a place is short, free and level, with ground under all of it and no block that the path
     * search avoids. The lane is the box round the way, so it is wider than the way itself.
     */
    private boolean isStraightWayFree(Vec3 place) {
        Vec3 way = place.subtract(this.mob.position());
        if (Math.abs(way.y) > LEVEL_BLOCKS || way.horizontalDistanceSqr() > STRAIGHT_BLOCKS * STRAIGHT_BLOCKS) {
            return false;
        }
        AABB lane = this.mob.getBoundingBox().expandTowards(way.x, 0, way.z);
        return this.level.noCollision(this.mob, lane) && BodyFit.fullSupport(this.level, lane)
                && !BodyFit.touchesHazard(this.level, lane);
    }

    /**
     * Returns the speed modifier for the way to a place. A body moves along its heading while it turns, so a turn that
     * takes more than one tick is made on the spot before an edge or a hazard; elsewhere {@link TurnBrake} gives the
     * speed.
     */
    private double turnSpeed(Dinosaur dinosaur, double x, double z) {
        double dx = x - dinosaur.getX();
        double dz = z - dinosaur.getZ();
        double yaw = Math.toDegrees(Mth.atan2(dz, dx)) - 90;
        double angle = Mth.wrapDegrees(yaw - dinosaur.getYRot());
        double maxTurn = dinosaur.maxTurnDegrees();
        double speed = dinosaur.getAttributeValue(Attributes.MOVEMENT_SPEED);
        if (Math.abs(angle) > maxTurn && this.rollsIntoDanger(dinosaur, speed)) {
            return 0;
        }
        return TurnBrake.modifier(this.speedModifier, speed, maxTurn, angle, Math.sqrt(dx * dx + dz * dz));
    }

    /** Whether the body would go on over an edge, or into a hazard that it does not touch yet. */
    private boolean rollsIntoDanger(Dinosaur dinosaur, double speed) {
        AABB body = dinosaur.getBoundingBox();
        double roll = TurnBrake.rollBlocks(this.speedModifier, speed);
        AABB ahead = body.move(Vec3.directionFromRotation(0, dinosaur.getYRot()).scale(roll));
        return !BodyFit.fullSupport(this.level, ahead)
                || (BodyFit.touchesHazard(this.level, ahead) && !BodyFit.touchesHazard(this.level, body));
    }
}
