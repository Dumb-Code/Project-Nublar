package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.dumbcode.projectnublar.entity.dinosaur.BodyRoom;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.Trunk;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * The low pose of a species that ducks ({@code movement.heights.duck}; F2.2, rule 12): vanilla's
 * crouching pose with a lower box, as a crouching player has. In game a Tyrannosaurus gets under an
 * opening 3 blocks high.
 *
 * <p>The blocks decide on the pose in each tick, before the animal moves ({@link #tick}). It is on
 * where the animal lacks its upright room, and on a low path ({@link PathSearch#isLow}) also one
 * trunk length before a low roof, along the path and along the curve that the planner keeps,
 * forward or backward. A wall is no low roof. So a push, a load or an order that ends never stands
 * the animal up into a roof.
 *
 * <p>The server only: a client gets the pose, and keeps the upright box.
 */
public final class LowPose {
    /**
     * The low box is so much lower than its head room, in blocks: the size ratio is a float, and a
     * box a hair higher than an opening does not get in.
     */
    private static final double ROUNDING = 1.0E-4;

    /** The way ahead is looked at in parts of about this length, in blocks. */
    private static final double PART_BLOCKS = 0.25;

    /**
     * An animal that is low looks so much farther, in blocks: the pose changes its pace, and a new
     * curve would switch it off and on again.
     */
    private static final double MARGIN_BLOCKS = 1;

    /** A look along a curve ends after so many ticks of it: a slow body gets nowhere near. */
    private static final int CURVE_TICKS = 200;

    private LowPose() {
        throw new AssertionError("No LowPose instances");
    }

    /** Returns whether the species of an animal ducks. */
    public static boolean isOpenTo(Dinosaur animal) {
        return BodyRoom.duckHeight(animal).isPresent();
    }

    /**
     * Returns the movement box of an adult in the low pose, with its eyes inside it.
     *
     * @param animal the animal; its species gives the height
     * @param upright the movement box of an adult that stands
     * @return the low box, or the upright one for a species that does not duck
     */
    public static EntityDimensions boxOf(Dinosaur animal, EntityDimensions upright) {
        double low = BodyRoom.duckHeight(animal).orElse(Double.POSITIVE_INFINITY) - ROUNDING;
        return low < upright.height()
                ? EntityDimensions.scalable(upright.width(), (float) low)
                : upright;
    }

    /** Returns the height of the movement box that an animal has in the low pose, in blocks. */
    static float height(Dinosaur animal) {
        return animal.getDimensions(Pose.CROUCHING).height();
    }

    /** Puts the pose on or takes it off. Call it on the server before the animal moves. */
    public static void tick(Dinosaur animal) {
        if (animal.isDeadOrDying() || !isOpenTo(animal)) {
            return;
        }
        boolean isLow = isUnderLowRoof(animal) || isRoofAhead(animal);
        animal.setPose(isLow ? Pose.CROUCHING : Pose.STANDING);
    }

    /** Returns whether an animal of a species that ducks lacks its upright room where it is. */
    static boolean isUnderLowRoof(Dinosaur animal) {
        return lacksRoomAt(animal, animal.position());
    }

    /**
     * Whether a block hangs in the space between the low box and the upright head room. A swimmer
     * needs no head room ({@link SweptBody}), so for it the space ends at its upright box.
     */
    private static boolean lacksRoomAt(Dinosaur animal, Vec3 feet) {
        double upright =
                animal.ownMoveControl().isSwimming()
                        ? animal.getDimensions(Pose.STANDING).height()
                        : BodyRoom.walkHeight(animal);
        return hasBlockBetween(animal, feet, height(animal), upright);
    }

    /**
     * Whether the pose helps at a place ahead: the animal lacks its upright room there, and its low
     * box fits. Else the block is a wall or a trunk, and the animal goes round it. The box counts
     * from one step above the feet, so a floor that rises is no wall.
     */
    private static boolean isRoofAt(Dinosaur animal, Vec3 feet) {
        return lacksRoomAt(animal, feet)
                && !hasBlockBetween(animal, feet, animal.maxUpStep(), height(animal));
    }

    /** Whether a block is over the footprint of an animal between two heights above its feet. */
    private static boolean hasBlockBetween(Dinosaur animal, Vec3 feet, double from, double to) {
        return BodyRoom.isUnderRoof(
                animal.level(),
                animal.blockFilter(),
                ThinCover.readAsAir(animal),
                BodyRoom.roofZone(feet.x, feet.y, feet.z, animal.getBbWidth(), from, to),
                BodyRoom.ANY_COLUMN);
    }

    /**
     * Whether the way of an animal on a low path comes to a low roof within one trunk length. The
     * planner cuts the corners of the path and walks backward, so its curve counts too. While it
     * has none a low animal stays low: the next curve can lead anywhere.
     */
    private static boolean isRoofAhead(Dinosaur animal) {
        if (!(animal.getNavigation() instanceof FenceAwareNavigation navigation)) {
            return false;
        }
        double way = Trunk.length(animal) + (animal.isCrouching() ? MARGIN_BLOCKS : 0);
        if (navigation.isOffItsPath()) {
            // It walks by no path, and on the floor on which it stands.
            return navigation.comesToOnItsWayOut(
                    way, PART_BLOCKS, pose -> isRoofAt(animal, besideIt(animal, navigation, pose)));
        }
        Path path = navigation.lowPath();
        if (path == null) {
            return animal.isCrouching() && navigation.isBackingOut();
        }
        CurveStep.Curve curve = navigation.keptCurve();
        return isRoofOnPath(animal, navigation, path, way)
                || (curve == null
                        ? animal.isCrouching()
                        : isRoofOnCurve(animal, navigation, path, curve, way));
    }

    private static boolean isRoofOnPath(
            Dinosaur animal, FenceAwareNavigation navigation, Path path, double way) {
        double left = way;
        Vec3 from = animal.position();
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount() && left > 0; i++) {
            Vec3 to = onFloor(navigation, ProbeGrid.placeOnPath(path, i, animal));
            double length = to.subtract(from).horizontalDistance();
            double seen = Math.min(left, length);
            int parts = Math.max(1, Mth.ceil(seen / PART_BLOCKS));
            for (int part = 1; part <= parts; part++) {
                double share = length == 0 ? 1 : seen * part / parts / length;
                if (isRoofAt(animal, from.lerp(to, share))) {
                    return true;
                }
            }
            left -= length;
            from = to;
        }
        return false;
    }

    private static boolean isRoofOnCurve(
            Dinosaur animal,
            FenceAwareNavigation navigation,
            Path path,
            CurveStep.Curve curve,
            double way) {
        CurveStep.Limits limits = animal.ownMoveControl().limits();
        CurveStep.Pose pose = animal.ownMoveControl().pose();
        double done = 0;
        double seen = 0;
        for (int tick = 0;
                tick < CURVE_TICKS && done < way && !CurveStep.isAtEnd(curve, pose);
                tick++) {
            pose = CurveStep.along(curve, pose, limits);
            done += Math.abs(pose.speed());
            if (done - seen < PART_BLOCKS && done < way) {
                continue;
            }
            seen = done;
            if (isRoofAt(animal, placeOf(animal, navigation, path, pose))) {
                return true;
            }
        }
        // The end of the curve, which is less than a part behind the last look.
        return done > seen && isRoofAt(animal, placeOf(animal, navigation, path, pose));
    }

    /** The place on the floor below a pose. The path tells which floor. */
    private static Vec3 placeOf(
            Dinosaur animal, FenceAwareNavigation navigation, Path path, CurveStep.Pose pose) {
        double y = nearestPlace(animal, path, pose).y;
        return onFloor(navigation, new Vec3(pose.x(), y, pose.z()));
    }

    private static Vec3 besideIt(
            Dinosaur animal, FenceAwareNavigation navigation, CurveStep.Pose pose) {
        return onFloor(navigation, new Vec3(pose.x(), animal.getY(), pose.z()));
    }

    /** The place of the path, from the one before the next on, that lies nearest to a pose. */
    private static Vec3 nearestPlace(Dinosaur animal, Path path, CurveStep.Pose pose) {
        int first = Math.max(0, path.getNextNodeIndex() - 1);
        int last = Math.min(first + CurveLook.PLACES_AHEAD, path.getNodeCount() - 1);
        Vec3 nearest = ProbeGrid.placeOnPath(path, first, animal);
        for (int i = first + 1; i <= last; i++) {
            Vec3 place = ProbeGrid.placeOnPath(path, i, animal);
            if (squareTo(place, pose) < squareTo(nearest, pose)) {
                nearest = place;
            }
        }
        return nearest;
    }

    private static double squareTo(Vec3 place, CurveStep.Pose pose) {
        double x = place.x - pose.x();
        double z = place.z - pose.z();
        return x * x + z * z;
    }

    private static Vec3 onFloor(FenceAwareNavigation navigation, Vec3 place) {
        return new Vec3(place.x, navigation.groundYAt(place), place.z);
    }
}
