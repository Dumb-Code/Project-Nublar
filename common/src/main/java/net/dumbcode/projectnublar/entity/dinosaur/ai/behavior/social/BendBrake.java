package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import java.util.function.DoubleUnaryOperator;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Slows an animal down in time for the next bend of its path and for the goal (audit 873). A
 * running Tyrannosaurus needs 2 blocks to stop and swings wide, so without this it slides into the
 * wall at a corner, or walks in a circle round a place that lies inside its turning circle.
 *
 * <p>It looks along the path as far as the animal needs to brake from its run. At each place the
 * limit is the highest speed whose turning circle ({@link TurnCircle}) fits the bend. In tight
 * ground an animal turns slowly on the spot ({@link TurnGate}), so there the limit at a bend is the
 * slowest walk. At the goal it is the slowest walk too, so the roll-out ({@link SpeedStep}) is
 * short. The limit now is the speed from which the animal still brakes to that limit before the
 * place. It never stops an animal and never speeds it up. All speeds are ground speeds, in blocks
 * per tick.
 *
 * <p>On a straight way the animal left places of its path out, so the bend at the next place is
 * that between this way and the path behind it.
 *
 * <p>Pure, but for the readers of one animal ({@link #modifier}, {@link #rollBlocks(Dinosaur)},
 * {@link #speedOf}). Cost: at most as many places as the braking distance has blocks (0 to 3), and
 * a few small objects per walking animal and tick. It reads no block.
 */
public final class BendBrake {
    /** How far the way of a turning body may cut a corner of its path, in blocks (start value). */
    private static final double CUT_BLOCKS = 0.5;

    /**
     * The angle of a bend is taken over so many places to each side. A path on the block grid takes
     * most corners in two halves of 45 degrees, and the slant way over an open field in steps of 0
     * and 45 degrees: over two places the first is a bend of 63 degrees and the second is none.
     */
    private static final int BEND_PLACES = 2;

    /**
     * Halvings of the speed range up to the walk, or up to the run: to a millionth of the range.
     */
    private static final int SEARCH_STEPS = 20;

    private static final double SLOWEST = GroundSpeed.MIN_WALK_BLOCKS_PER_TICK;
    private static final double NO_LIMIT = Double.POSITIVE_INFINITY;

    private BendBrake() {
        throw new AssertionError("No BendBrake instances");
    }

    // One animal.

    /**
     * Returns the highest speed modifier with which an animal gets round the next place of its path
     * and the bends after it, and stops at the goal. A swimmer brakes for the next place only: the
     * water stops it.
     *
     * @param animal the animal
     * @param path the path in use, not done
     * @param wayFrom where the straight way to the next place began, or null when the animal goes
     *     along each place of its path
     * @param angleDegrees the angle between the heading and the way to the point that the animal
     *     walks to now, -180 to 180
     * @param distance the horizontal distance to that point, in blocks
     * @param reach how near the animal has to come to that point, in blocks
     * @param wantedModifier the wanted speed modifier
     * @return the limit, at least that of the slowest walk; infinite when the animal needs none for
     *     its wanted speed. So a slow walk keeps the floor that the move control gives it
     */
    public static double modifier(
            Dinosaur animal,
            Path path,
            @Nullable Vec3 wayFrom,
            double angleDegrees,
            double distance,
            double reach,
            double wantedModifier) {
        double attribute = animal.getAttributeValue(Attributes.MOVEMENT_SPEED);
        double wanted = GroundSpeed.groundSpeed(wantedModifier, attribute);
        if (wanted <= SLOWEST) {
            return NO_LIMIT;
        }
        TurnCircle circle = animal.turnCircle();
        double walk = circle.walkSpeed();
        double run = circle.runSpeed();
        DoubleUnaryOperator radiusAtSpeed = circle::radiusBlocks;
        double limit = speedToPlace(angleDegrees, distance, reach, radiusAtSpeed, walk, run);
        if (animal.waterMode() != Mode.SWIM) {
            double braking = brakingBlocks(run, BodyMass.brakingTicks(animal));
            Vec3 glide = glideOnNodes(animal, path);
            boolean stopsToTurn =
                    stopsToTurn(animal.waterMode(), HerdSpacing.tightGroundOf(animal));
            DoubleUnaryOperator radius = stopsToTurn ? null : radiusAtSpeed;
            double beyondEnd = blocksToPrey(animal, path);
            Vec3 onNodes = wayFrom == null ? null : onNodes(animal, path, wayFrom);
            limit =
                    Math.min(
                            limit,
                            speedLimit(
                                    path, onNodes, glide, beyondEnd, braking, radius, walk, run));
        }
        return limit >= wanted ? NO_LIMIT : GroundSpeed.modifierFor(limit, attribute);
    }

    /**
     * Returns the speed modifier with which an animal goes at the slowest walk.
     *
     * @param animal the animal
     */
    public static double slowestModifier(Dinosaur animal) {
        return GroundSpeed.modifierFor(
                SLOWEST, animal.getAttributeValue(Attributes.MOVEMENT_SPEED));
    }

    /**
     * Returns the highest ground speed at which an animal that turns to a point does not walk in a
     * circle round it, in blocks per tick. With a reach of 0 the angle to the point then falls in
     * each tick by half of the turn or more, wherever the point is.
     *
     * @param circle how far the animal turns at each speed
     * @param angleDegrees the angle between its heading and the way to the point, -180 to 180
     * @param distance the horizontal distance to the point, in blocks, above 0
     * @param reach how near the animal has to come to the point, in blocks
     * @return the limit, 0 or more; below the slowest walk the animal has to turn where it stands.
     *     Infinite when it needs none
     */
    static double speedForTurn(
            TurnCircle circle, double angleDegrees, double distance, double reach) {
        return speedOnCircle(
                radiusToPlace(angleDegrees, distance, reach),
                circle::radiusBlocks,
                circle.walkSpeed(),
                circle.runSpeed());
    }

    /**
     * Whether an animal stops at each bend to turn on the spot, as {@link TurnGate} decides it. An
     * animal that wades does not: the test for tight ground finds no ground under water, so it
     * always reads tight there.
     *
     * @param mode how the animal moves now
     * @param isTight whether its ground reads as tight
     */
    static boolean stopsToTurn(Mode mode, boolean isTight) {
        return isTight && mode != Mode.WADE && mode != Mode.SWIM;
    }

    /**
     * The place where the body comes to rest when nothing pushes it any more, measured as the nodes
     * of its path are. Friction leaves a body behind the step of its speed, and this place moves on
     * by exactly that speed in each tick. So the brake begins as early as the friction asks for.
     */
    private static Vec3 glideOnNodes(Dinosaur animal, Path path) {
        Vec3 glide = animal.getDeltaMovement().scale(1 / (1 - GroundSpeed.VELOCITY_KEPT));
        return onNodes(animal, path, animal.position().add(glide));
    }

    /** A place of the body, measured as the nodes of its path are. */
    private static Vec3 onNodes(Dinosaur animal, Path path, Vec3 place) {
        Node next = path.getNextNode();
        return place.subtract(path.getNextEntityPos(animal)).add(next.x, next.y, next.z);
    }

    /**
     * How far the prey of a hunter is from the end of its path now, in blocks: 0 for an animal that
     * does not hunt. Prey runs on after the path was planned, so the end of the path is no place to
     * brake for.
     */
    private static double blocksToPrey(Dinosaur animal, Path path) {
        LivingEntity prey = animal.getTarget();
        if (prey == null || !path.canReach()) {
            return 0;
        }
        Vec3 middle = Vec3.atBottomCenterOf(path.getNodePos(path.getNodeCount() - 1));
        return prey.position().subtract(middle).horizontalDistance();
    }

    /**
     * Returns how far an animal rolls from the speed that its body has now ({@link
     * #rollBlocks(double, int)}).
     *
     * @param animal the animal, on the server
     */
    public static double rollBlocks(Dinosaur animal) {
        return rollBlocks(speedOf(animal), BodyMass.brakingTicks(animal));
    }

    /**
     * Returns how far the body of an animal on land went in the last tick, in blocks.
     *
     * @param animal the animal, on the server
     */
    public static double speedOf(Dinosaur animal) {
        return animal.getDeltaMovement().horizontalDistance() / GroundSpeed.VELOCITY_KEPT;
    }

    // Along the path.

    /**
     * Returns the highest speed now from which an animal still brakes in time for each bend of its
     * path and for the goal, in open ground.
     *
     * @param path the path; the places before the next one count for the angle of a bend only
     * @param feet the place of the body, measured as the nodes are: a body in the middle of the
     *     place of a node is at the block position of that node
     * @param brakingDistance the way in which the animal comes from its run to rest: its run × its
     *     braking ticks ÷ 2, in blocks, above 0. It looks no farther than this
     * @param radiusAtSpeed the radius of the turning circle at a speed; it does not fall with the
     *     speed, and it is 0 for an animal that stands
     * @param walkSpeed the walk of the animal, above 0
     * @param runSpeed the run of the animal, above 0
     * @return the limit, at least the slowest walk; infinite when nothing in reach asks for one
     */
    public static double speedLimit(
            Path path,
            Vec3 feet,
            double brakingDistance,
            DoubleUnaryOperator radiusAtSpeed,
            double walkSpeed,
            double runSpeed) {
        return speedLimit(path, null, feet, 0, brakingDistance, radiusAtSpeed, walkSpeed, runSpeed);
    }

    /**
     * Returns the limit of the public method of this name, also for a straight way, for tight
     * ground and for a hunt. The parameters are the same, but for three.
     *
     * @param wayFrom where the straight way to the next place began, measured as the nodes are, or
     *     null for none
     * @param beyondEnd how far the goal lies beyond the end of the path, in blocks
     * @param radiusAtSpeed the radius of the turning circle at a speed; null in tight ground, where
     *     the animal stops to turn and so comes to each bend at its slowest walk
     */
    static double speedLimit(
            Path path,
            @Nullable Vec3 wayFrom,
            Vec3 feet,
            double beyondEnd,
            double brakingDistance,
            @Nullable DoubleUnaryOperator radiusAtSpeed,
            double walkSpeed,
            double runSpeed) {
        int goal = path.getNodeCount() - 1;
        int place = path.getNextNodeIndex();
        if (place > goal) {
            return NO_LIMIT;
        }
        double blocksPerSpeed = brakingDistance / runSpeed;
        double way = blocksTo(path, place, feet.x, feet.z);
        double limit = NO_LIMIT;
        while (way <= brakingDistance) {
            double limitThere;
            if (place == goal) {
                way += beyondEnd;
                limitThere = SLOWEST;
            } else if (radiusAtSpeed == null) {
                limitThere = isTurnOnTheSpot(path, place, wayFrom) ? SLOWEST : NO_LIMIT;
            } else {
                double radius = bendRadius(bendAngle(path, place, BEND_PLACES, wayFrom));
                limitThere = speedOnCircle(radius, radiusAtSpeed, walkSpeed, runSpeed);
            }
            limit = Math.min(limit, speedBefore(limitThere, way, blocksPerSpeed));
            if (place == goal) {
                break;
            }
            Node here = path.getNode(place);
            place++;
            way += blocksTo(path, place, here.x, here.z);
        }
        return Math.max(limit, SLOWEST);
    }

    /** The horizontal distance from a point to a place of the path. */
    private static double blocksTo(Path path, int place, double x, double z) {
        Node node = path.getNode(place);
        return Math.hypot(node.x - x, node.z - z);
    }

    /**
     * Whether an animal in tight ground stops at a place to turn. The slant way over the grid bends
     * at each place, but not over two places: a wide animal takes the next place before it has
     * turned, and walks on. One of up to a block stops there all the same ({@link TurnGate}).
     */
    private static boolean isTurnOnTheSpot(Path path, int place, @Nullable Vec3 wayFrom) {
        double leastAngle = Math.toRadians(HerdMoveControl.TURN_DEGREES);
        return bendAngle(path, place, 1, wayFrom) > leastAngle
                && bendAngle(path, place, BEND_PLACES, wayFrom) > leastAngle;
    }

    /** The angle by which the path bends at a place, in radians: 0 for straight on. */
    private static double bendAngle(Path path, int place, int places, @Nullable Vec3 wayFrom) {
        Node here = path.getNode(place);
        Vec3 before = placeBefore(path, Math.max(place - places, 0), wayFrom);
        Node after = path.getNode(Math.min(place + places, path.getNodeCount() - 1));
        double inX = here.x - before.x;
        double inZ = here.z - before.z;
        double outX = after.x - here.x;
        double outZ = after.z - here.z;
        return Math.atan2(Math.abs(inX * outZ - inZ * outX), inX * outX + inZ * outZ);
    }

    /**
     * Where the animal was or will be about one block before the place after it. The places before
     * the next one lie on the straight way, when there is one, a block apart: the body left those
     * of the path out.
     */
    private static Vec3 placeBefore(Path path, int place, @Nullable Vec3 wayFrom) {
        int next = path.getNextNodeIndex();
        if (wayFrom == null || place >= next) {
            Node node = path.getNode(place);
            return new Vec3(node.x, node.y, node.z);
        }
        Node here = path.getNode(next);
        Vec3 end = new Vec3(here.x, here.y, here.z);
        Vec3 back = wayFrom.subtract(end).multiply(1, 0, 1);
        double blocks = Math.min(next - place, back.length());
        return end.add(back.normalize().scale(blocks));
    }

    /**
     * The radius of the arc that rounds a bend and leaves its corner by {@link #CUT_BLOCKS} at
     * most; infinite where the path goes straight on.
     */
    private static double bendRadius(double angle) {
        return CUT_BLOCKS / (1 / Math.cos(angle / 2) - 1);
    }

    // One place.

    /**
     * Returns the highest speed at which the body turns tightly enough to reach a place.
     *
     * @param angleDegrees the angle between the heading and the way to the place, -180 to 180
     * @param distance the horizontal distance to the place, in blocks
     * @param reach how near the body has to come to the place, in blocks
     * @param radiusAtSpeed the radius of the turning circle at a speed, as in {@code speedLimit}
     * @param walkSpeed the walk of the animal, above 0
     * @param runSpeed the run of the animal, above 0
     * @return the limit, at least the slowest walk; infinite for a body that is at the place or
     *     that reaches it at its run
     */
    static double speedToPlace(
            double angleDegrees,
            double distance,
            double reach,
            DoubleUnaryOperator radiusAtSpeed,
            double walkSpeed,
            double runSpeed) {
        if (distance == 0) {
            return NO_LIMIT;
        }
        double radius = radiusToPlace(angleDegrees, distance, reach);
        return Math.max(speedOnCircle(radius, radiusAtSpeed, walkSpeed, runSpeed), SLOWEST);
    }

    /**
     * Returns the radius of the widest circle that touches the heading at the body and comes within
     * the reach of a place; infinite when the straight way does so. With a reach of 0 it leads
     * through the place, and is half the distance divided by the sine of the angle. A place behind
     * the body counts as one beside it.
     */
    private static double radiusToPlace(double angleDegrees, double distance, double reach) {
        double angle = Math.toRadians(Math.min(Math.abs(angleDegrees), 90));
        double aside = distance * Math.sin(angle);
        return aside <= reach
                ? Double.POSITIVE_INFINITY
                : (distance * distance - reach * reach) / (2 * (aside - reach));
    }

    /**
     * The highest speed whose turning circle is not larger than a radius. A species with no circle
     * at the run can turn tighter there than at its walk, so both have to fit.
     */
    private static double speedOnCircle(
            double radius, DoubleUnaryOperator radiusAtSpeed, double walkSpeed, double runSpeed) {
        double atWalk = radiusAtSpeed.applyAsDouble(walkSpeed);
        if (radius >= atWalk && radius >= radiusAtSpeed.applyAsDouble(runSpeed)) {
            return NO_LIMIT;
        }
        boolean isSlow = radius <= atWalk;
        double low = isSlow ? 0 : walkSpeed;
        double high = isSlow ? walkSpeed : runSpeed;
        for (int i = 0; i < SEARCH_STEPS; i++) {
            double middle = (low + high) / 2;
            if (radiusAtSpeed.applyAsDouble(middle) <= radius) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return low;
    }

    // The braking.

    /**
     * The highest speed from which a braking that begins now comes down to a limit within a way.
     * From a speed {@code v} it takes off the same step in each tick, so to the limit {@code u} it
     * needs {@code (v - u * u / v) * blocksPerSpeed} blocks. This is that equation, solved for
     * {@code v}.
     *
     * @param blocksPerSpeed the braking distance to rest for each block per tick of speed
     */
    private static double speedBefore(double limit, double way, double blocksPerSpeed) {
        double half = way / blocksPerSpeed / 2;
        return half + Math.sqrt(half * half + limit * limit);
    }

    /**
     * Returns how far a body goes on when it begins to brake now: its braking distance, and one
     * move more, because friction carries it on for about 0.7 ticks behind the step of its speed.
     *
     * @param groundSpeed the speed of the body
     * @param brakingTicks the ticks in which it comes to rest
     * @return the distance, in blocks
     */
    public static double rollBlocks(double groundSpeed, int brakingTicks) {
        return brakingBlocks(groundSpeed, brakingTicks) + groundSpeed;
    }

    /** The braking distance: half the speed for the braking ticks. */
    private static double brakingBlocks(double groundSpeed, int brakingTicks) {
        return groundSpeed * brakingTicks / 2;
    }
}
