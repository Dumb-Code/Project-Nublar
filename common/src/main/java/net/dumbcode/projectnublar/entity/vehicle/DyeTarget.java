package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Finds what a player outside a vehicle aims at with a dye: a place that has a colour of its own,
 * or the body.
 *
 * <p>The clicked place alone does not tell it, because the boxes that take the click do not turn
 * with the vehicle and stand out from its body. So the look ray is followed through that place to
 * the areas of {@link DyeAreas}.
 */
final class DyeTarget {
    /** The numbers of a place in the frame of the body: forward, left and up. */
    static final int AXES = 3;

    /** No place of a Jeep over its boxes is farther from its own place than this, in blocks. */
    private static final double FARTHEST_PLACE = 3.0;

    private DyeTarget() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the zone that a dye colours with a click from outside and with no sneak.
     *
     * @param vehicle a finished vehicle
     * @param eye the eye of the player who clicks, in the level; he does not ride the vehicle
     * @param look the way from his eye to what he aims at, of any length
     * @return the first zone that the ray meets on the drawn vehicle, and the body for all that has
     *     none, such as the wheels of a truck
     */
    static VehiclePaint.Zone of(VehicleEntity vehicle, Vec3 eye, Vec3 look) {
        double[] eyeOnBody = new double[AXES];
        double[] lookOnBody = new double[AXES];
        intoBodyFrame(vehicle, eye, look, eyeOnBody, lookOnBody);
        return switch (DyeAim.first(DyeAreas.of(vehicle), eyeOnBody, lookOnBody)) {
            case NUMBER -> VehiclePaint.Zone.NUMBER;
            case STRIPES -> VehiclePaint.Zone.STRIPES;
            case SEATS -> VehiclePaint.Zone.SEATS;
            case DOORS -> VehiclePaint.Zone.DOORS;
            case WHEELS -> VehiclePaint.Zone.WHEELS;
            case SOFT_TOP -> VehiclePaint.Zone.SOFT_TOP;
            case NONE -> VehiclePaint.Zone.BODY;
        };
    }

    /**
     * Returns the vehicle at whose colour of its own a player aims over the boxes that take a
     * click, or null. Those boxes stay low so that an open Jeep fits under a low roof: the
     * backrests, the frame of the windscreen and the mirrors stand higher. As for a click on a box,
     * the place must be within his reach, and nothing may stand before it.
     *
     * @param player the player who clicks
     * @param look the direction in which he looks, of any length
     */
    static @Nullable VehicleEntity vehicleOverTheBoxes(Player player, Vec3 look) {
        double reach = player.entityInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 way = look.normalize().scale(reach);
        AABB near = player.getBoundingBox().inflate(reach + FARTHEST_PLACE);
        for (VehicleEntity vehicle :
                player.level()
                        .getEntitiesOfClass(VehicleEntity.class, near, VehicleEntity::isComplete)) {
            double share = shareOfTheWay(vehicle, eye, way);
            if (share <= 1.0 && isFree(player, eye, eye.add(way.scale(share)))) {
                return vehicle;
            }
        }
        return null;
    }

    /** Returns which share of a way the first place with a colour of its own takes. */
    private static double shareOfTheWay(VehicleEntity vehicle, Vec3 eye, Vec3 way) {
        double[] eyeOnBody = new double[AXES];
        double[] wayOnBody = new double[AXES];
        intoBodyFrame(vehicle, eye, way, eyeOnBody, wayOnBody);
        return DyeAim.distance(DyeAreas.of(vehicle), eyeOnBody, wayOnBody);
    }

    /** Returns whether no block and no entity takes a click before a place, as the game picks. */
    private static boolean isFree(Player player, Vec3 eye, Vec3 place) {
        ClipContext toThePlace =
                new ClipContext(
                        eye, place, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player);
        return player.level().clip(toThePlace).getType() == HitResult.Type.MISS
                && ProjectileUtil.getEntityHitResult(
                                player,
                                eye,
                                place,
                                new AABB(eye, place).inflate(1.0),
                                EntitySelector.CAN_BE_PICKED,
                                eye.distanceToSqr(place))
                        == null;
    }

    /**
     * Turns a look ray from the level into the frame of a vehicle's body, as the ground under its
     * wheels tilts it now. A place in that frame is forward, left and up from the vehicle's place.
     *
     * @param vehicle the vehicle; it stands
     * @param eye the start of the ray in the level, or any other place
     * @param way the way of the ray in the level, of any length
     * @param eyeOut takes the start, three numbers
     * @param wayOut takes the way, three numbers
     */
    static void intoBodyFrame(
            VehicleEntity vehicle, Vec3 eye, Vec3 way, double[] eyeOut, double[] wayOut) {
        GroundPose pose = new GroundPose(vehicle.spec().wheelCount());
        VehicleTerrain.groundPose(vehicle, pose);
        intoBodyFrame(vehicle, pose, eye, way, eyeOut, wayOut);
    }

    /**
     * Does the same with a pose that the caller has.
     *
     * @param pose how the body lies on the ground
     */
    static void intoBodyFrame(
            VehicleEntity vehicle,
            GroundPose pose,
            Vec3 eye,
            Vec3 way,
            double[] eyeOut,
            double[] wayOut) {
        intoFrame(vehicle, eye.subtract(vehicle.position()), eyeOut);
        intoFrame(vehicle, way, wayOut);
        DyeAim.turnIntoBody(pose, eyeOut, wayOut);
    }

    /** Turns a way by the yaw of a vehicle only. */
    private static void intoFrame(VehicleEntity vehicle, Vec3 way, double[] out) {
        float yaw = vehicle.getYRot();
        out[0] = VehicleSpec.forwardOf(way.x, way.z, yaw);
        out[1] = VehicleSpec.leftOf(way.x, way.z, yaw);
        out[2] = way.y;
    }
}
