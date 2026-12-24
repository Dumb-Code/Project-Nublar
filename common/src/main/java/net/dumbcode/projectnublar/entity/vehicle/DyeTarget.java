package net.dumbcode.projectnublar.entity.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Box;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Place;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Plate;
import net.dumbcode.projectnublar.entity.vehicle.rule.GroundPose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Finds what a player outside a vehicle aims at with a dye: the number of a Jeep, its seats over
 * the open top, or its body.
 *
 * <p>The clicked place does not tell it, because the boxes that take the click do not turn with the
 * vehicle and stand out from its body. So the look ray is followed to the areas below. They are
 * measured from the exported models at the size of the game, and {@code DyeTargetTest} holds them
 * against the model files.
 */
final class DyeTarget {
    /** A click this close beside the lettering still counts for it, in blocks. */
    private static final double MARGIN = 0.15;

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
     * @param player the player who clicks; he does not ride the vehicle
     * @return the number or the seats of a Jeep, else the body; a truck has only its camouflage
     */
    static VehiclePaint.Zone of(VehicleEntity vehicle, Player player) {
        if (vehicle.kind() != VehicleKind.JEEP) {
            return VehiclePaint.Zone.BODY;
        }

        double[] eye = inFrame(vehicle, player.getEyePosition().subtract(vehicle.position()));
        double[] look = inFrame(vehicle, player.getLookAngle());
        GroundPose pose = new GroundPose(vehicle.spec().wheelCount());
        VehicleTerrain.groundPose(vehicle, pose);
        DyeAim.turnIntoBody(pose, eye, look);
        return switch (DyeAim.first(jeep(vehicle.variation()), eye, look)) {
            case NUMBER -> VehiclePaint.Zone.NUMBER;
            case SEATS -> VehiclePaint.Zone.SEATS;
            case NONE -> VehiclePaint.Zone.BODY;
        };
    }

    /**
     * Returns the areas of a Jeep.
     *
     * @param variation the variation, from 1
     */
    static DyeAim.Shape jeep(int variation) {
        return JEEPS.get(variation - 1);
    }

    private static double[] inFrame(VehicleEntity vehicle, Vec3 way) {
        float yaw = vehicle.getYRot();
        return new double[] {
            VehicleSpec.forwardOf(way.x, way.z, yaw), VehicleSpec.leftOf(way.x, way.z, yaw), way.y
        };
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
