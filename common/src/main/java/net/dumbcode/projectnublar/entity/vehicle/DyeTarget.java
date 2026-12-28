package net.dumbcode.projectnublar.entity.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Box;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Place;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Plate;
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
 * Finds what a player outside a vehicle aims at with a dye: the number of a Jeep, its seats over
 * the open top, or its body.
 *
 * <p>The clicked place alone does not tell it, because the boxes that take the click do not turn
 * with the vehicle and stand out from its body. So the look ray is followed through that place to
 * the areas below. They are measured from the exported models at the size of the game, and {@code
 * DyeTargetTest} holds them against the model files.
 */
final class DyeTarget {
    /** The numbers of a place in the frame of the body: forward, left and up. */
    static final int AXES = 3;

    /** A click this close beside the lettering still counts for it, in blocks. */
    private static final double MARGIN = 0.15;

    /** No seat of a Jeep is farther from its place than this, in blocks. */
    private static final double FARTHEST_SEAT = 3.0;

    /** The variations of the Jeep in their order: roll bar, soft top, open. */
    private static final List<DyeAim.Shape> JEEPS =
            List.of(
                    new DyeAim.Shape(numbers(), seats(), walls()),
                    // Its sides and its roof are canvas: from outside nobody reaches a seat.
                    new DyeAim.Shape(numbers(), List.of(), walls()),
                    new DyeAim.Shape(numbers(), seats(), wallsOfTheOpenJeep()));

    private DyeTarget() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the zone that a dye colours with a click from outside and with no sneak.
     *
     * @param vehicle a finished vehicle
     * @param eye the eye of the player who clicks, in the level; he does not ride the vehicle
     * @param look the way from his eye to what he aims at, of any length
     * @return the number or the seats of a Jeep, else the body; a truck has only its camouflage
     */
    static VehiclePaint.Zone of(VehicleEntity vehicle, Vec3 eye, Vec3 look) {
        if (vehicle.kind() != VehicleKind.JEEP) {
            return VehiclePaint.Zone.BODY;
        }

        double[] eyeOnBody = new double[AXES];
        double[] lookOnBody = new double[AXES];
        intoBodyFrame(vehicle, eye, look, eyeOnBody, lookOnBody);
        return switch (DyeAim.first(jeep(vehicle.variation()), eyeOnBody, lookOnBody)) {
            case NUMBER -> VehiclePaint.Zone.NUMBER;
            case SEATS -> VehiclePaint.Zone.SEATS;
            case NONE -> VehiclePaint.Zone.BODY;
        };
    }

    /**
     * Returns the open Jeep whose seat a player aims at, or null. It is for a click that no box of
     * the Jeep has taken: the backrests stand up to 0.34 block over those boxes, which stay low so
     * that an open Jeep fits under a low roof. As for a click on a box, the seat must be within his
     * reach, and nothing may stand before it.
     *
     * @param player the player who clicks
     * @param look the direction in which he looks, of any length
     */
    static @Nullable VehicleEntity seatOverTheBoxes(Player player, Vec3 look) {
        double reach = player.entityInteractionRange();
        Vec3 eye = player.getEyePosition();
        Vec3 way = look.normalize().scale(reach);
        AABB near = player.getBoundingBox().inflate(reach + FARTHEST_SEAT);
        for (VehicleEntity vehicle :
                player.level()
                        .getEntitiesOfClass(VehicleEntity.class, near, VehicleEntity::isComplete)) {
            double share = shareOfTheWayToASeat(vehicle, eye, way);
            if (share <= 1.0 && isFree(player, eye, eye.add(way.scale(share)))) {
                return vehicle;
            }
        }
        return null;
    }

    /** Returns which share of a way the nearest seat takes that nothing of its Jeep hides. */
    private static double shareOfTheWayToASeat(VehicleEntity vehicle, Vec3 eye, Vec3 way) {
        if (vehicle.kind() != VehicleKind.JEEP) {
            return Double.POSITIVE_INFINITY;
        }
        double[] eyeOnBody = new double[AXES];
        double[] wayOnBody = new double[AXES];
        intoBodyFrame(vehicle, eye, way, eyeOnBody, wayOnBody);
        return DyeAim.distanceToSeat(jeep(vehicle.variation()), eyeOnBody, wayOnBody);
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
     * Returns the areas of a Jeep.
     *
     * @param variation the variation, from 1
     */
    static DyeAim.Shape jeep(int variation) {
        return JEEPS.get(variation - 1);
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
        intoBodyFrame(
                vehicle, new GroundPose(vehicle.spec().wheelCount()), eye, way, eyeOut, wayOut);
    }

    /**
     * Does the same with a pose that the caller keeps, for a look in each frame.
     *
     * @param pose any pose for the number of wheels of the vehicle; what it holds does not count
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
        pose.setLevel();
        VehicleTerrain.groundPose(vehicle, pose);
        DyeAim.turnIntoBody(pose, eyeOut, wayOut);
    }

    /** Turns a way by the yaw of a vehicle only. */
    private static void intoFrame(VehicleEntity vehicle, Vec3 way, double[] out) {
        float yaw = vehicle.getYRot();
        out[0] = VehicleSpec.forwardOf(way.x, way.z, yaw);
        out[1] = VehicleSpec.leftOf(way.x, way.z, yaw);
        out[2] = way.y;
    }

    // ---- The areas of the Jeep ----

    /**
     * The number on the left and on the right side, and the lettering on the hood: 21 and JP21 with
     * the roll bar, 13 and JP13 with the soft top, 10 and JP10 on the open Jeep. The areas fit all
     * three.
     */
    private static List<Plate> numbers() {
        Place along = new Place(0.222 + MARGIN, 0.0, 0.0);
        Place upward = new Place(0.0, 0.0, 0.219 + MARGIN);
        // The hood falls toward the nose by 5.6 degrees.
        double slope = Math.toRadians(5.584);
        double halfHood = 0.265 + MARGIN;
        Place downTheHood = new Place(halfHood * Math.cos(slope), 0.0, -halfHood * Math.sin(slope));
        return List.of(
                new Plate(new Place(0.7555, 1.05, 1.3325), upward, along),
                new Plate(new Place(0.7555, -1.05, 1.3325), along, upward),
                new Plate(
                        new Place(1.56, 0.0205, 1.7006),
                        downTheHood,
                        new Place(0.0, 0.585 + MARGIN, 0.0)));
    }

    private static List<Box> seats() {
        List<Box> boxes = new ArrayList<>();
        // The cushions and the backrests in front.
        addPair(boxes, new Place(-0.82, 0.22, 0.94), new Place(-0.03, 0.92, 1.11));
        addPair(boxes, new Place(-1.06, 0.22, 0.94), new Place(-0.65, 0.92, 2.09));
        // The cushion and the backrest in the rear.
        boxes.add(new Box(new Place(-2.05, -0.52, 1.03), new Place(-1.25, 0.52, 1.38)));
        boxes.add(new Box(new Place(-2.20, -0.52, 1.28), new Place(-1.86, 0.52, 2.09)));
        return boxes;
    }

    /**
     * What hides a seat or a number from the player. Over the sides, which end at 1.55, he reaches
     * the seats; the windscreen and the thin bars hide nothing.
     */
    private static List<Box> walls() {
        List<Box> boxes = new ArrayList<>();
        // The two sides, and the doors where they rise toward the windscreen.
        addPair(boxes, new Place(-2.62, 0.96, 0.0), new Place(0.40, 1.04, 1.55));
        addPair(boxes, new Place(-0.10, 0.96, 1.50), new Place(0.40, 1.04, 1.72));
        // The front mudguards and the mirrors.
        addPair(boxes, new Place(1.32, 1.05, 0.70), new Place(2.29, 1.22, 1.29));
        addPair(boxes, new Place(0.17, 1.21, 1.90), new Place(0.32, 1.48, 2.16));
        // The dashboard, the rear end and the spare wheel.
        boxes.add(new Box(new Place(0.10, -0.96, 0.50), new Place(0.50, 0.96, 1.94)));
        boxes.add(new Box(new Place(-2.62, -1.00, 0.0), new Place(-2.52, 1.00, 1.55)));
        boxes.add(new Box(new Place(-3.05, -0.46, 1.00), new Place(-2.61, 0.41, 1.80)));
        return boxes;
    }

    /** The open Jeep has a thick roll on top of each side, beside its rear seat. */
    private static List<Box> wallsOfTheOpenJeep() {
        List<Box> boxes = walls();
        addPair(boxes, new Place(-2.35, 0.80, 1.38), new Place(-1.12, 1.22, 1.80));
        return boxes;
    }

    /** Adds a box on the left side and the same one on the right side. */
    private static void addPair(List<Box> boxes, Place low, Place high) {
        boxes.add(new Box(low, high));
        boxes.add(
                new Box(
                        new Place(low.forward(), -high.left(), low.up()),
                        new Place(high.forward(), -low.left(), high.up())));
    }
}
