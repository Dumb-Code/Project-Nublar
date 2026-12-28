package net.dumbcode.projectnublar.entity.vehicle;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Area;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Box;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Place;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Plate;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Shape;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Target;
import net.dumbcode.projectnublar.entity.vehicle.rule.DyeAim.Wheel;

/**
 * The places of each vehicle that take a dye of their own, and what hides them. They are measured
 * from the exported models at the size of the game, and {@code DyeTargetTest} holds them against
 * the model files and the masks. Every place is forward, left and up from the vehicle's place, in
 * blocks.
 *
 * <p>The left side is written down, and the right side is its mirror image. A field and a wall that
 * lie on one face of the model stand a hundredth of a block apart, the field outside.
 *
 * <p>What has no colour of its own is not here, such as the wheels of a truck, a roll bar or a
 * lamp: a dye on it colours the body.
 */
final class DyeAreas {
    /** A click this close beside the lettering still counts for it, in blocks. */
    private static final double MARGIN = 0.15;

    private static final List<Area> NUMBERS = numbers();
    private static final List<Area> STRIPES = stripes();

    /** The mirror housings are red like the stripes; each hangs on its door. */
    private static final Box LEFT_MIRROR = box(at(0.167, 1.208, 1.9), at(0.317, 1.485, 2.164));

    private static final List<Area> SEATS = seats();
    private static final List<Area> WHEELS = wheels(VehicleSpec.JEEP);
    private static final List<Area> CANVAS = canvas();

    /**
     * The panel with its sill, two steps of the rail that rises to the front, and the mirror arm.
     */
    private static final List<Area> LEFT_DOOR =
            List.of(
                    box(at(-0.956, 0.958, 0.764), at(0.365, 1.05, 1.551)),
                    box(at(-0.1, 0.956, 1.551), at(0.365, 1.05, 1.68)),
                    box(at(0.12, 0.956, 1.68), at(0.365, 1.05, 1.8)),
                    box(at(0.206, 1.05, 1.726), at(0.343, 1.3, 1.9)));

    /** By the variation, from 1. */
    private static final List<List<Area>> WALLS =
            List.of(walls(), wallsUnderTheSoftTop(), wallsOfTheOpenJeep());

    private static final List<Area> TRUCK_SEATS = truckSeats();
    private static final List<Area> TRUCK_WALLS = truckWalls();

    /** The panel in two parts, the frame of its window in two, and the two mirrors. */
    private static final List<Area> TRUCK_LEFT_DOOR =
            List.of(
                    box(at(-0.1, 1.48, 2.07), at(1.03, 1.63, 2.84)),
                    box(at(0.28, 1.39, 1.88), at(1.03, 1.52, 2.08)),
                    box(at(-0.1, 1.39, 2.8), at(0.9, 1.6, 3.12)),
                    box(at(-0.1, 1.39, 3.12), at(0.7, 1.6, 3.62)),
                    box(at(0.63, 1.6, 2.75), at(0.78, 2.0, 3.56)));

    /** The variation whose roof is canvas. */
    private static final int SOFT_TOP = 2;

    private DyeAreas() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the places of a vehicle as it is now. Only a finished vehicle takes a dye, so only
     * its doors can be missing.
     *
     * @param vehicle a finished vehicle
     */
    static Shape of(VehicleEntity vehicle) {
        boolean left = vehicle.hasPart(vehicle.spec().doorBit(true));
        boolean right = vehicle.hasPart(vehicle.spec().doorBit(false));
        return switch (vehicle.kind()) {
            case JEEP -> jeep(vehicle.variation(), left, right);
            case TRUCK -> truck(left, right);
        };
    }

    /**
     * Returns the places of a Jeep. Where a door is off, the opening hides nothing.
     *
     * @param variation the variation, from 1
     * @param leftDoor whether the left door is on
     * @param rightDoor whether the right door is on
     */
    static Shape jeep(int variation, boolean leftDoor, boolean rightDoor) {
        List<Area> stripes = new ArrayList<>(STRIPES);
        if (leftDoor) {
            stripes.add(LEFT_MIRROR);
        }
        if (rightDoor) {
            stripes.add(mirrored(LEFT_MIRROR));
        }

        Map<Target, List<Area>> areas = new EnumMap<>(Target.class);
        areas.put(Target.NUMBER, NUMBERS);
        areas.put(Target.STRIPES, stripes);
        areas.put(Target.SEATS, SEATS);
        areas.put(Target.DOORS, doors(LEFT_DOOR, leftDoor, rightDoor));
        areas.put(Target.WHEELS, WHEELS);
        if (variation == SOFT_TOP) {
            areas.put(Target.SOFT_TOP, CANVAS);
        }
        return new Shape(areas, WALLS.get(variation - 1));
    }

    /**
     * Returns the places of a truck. Through its windows nobody reaches a seat, but through the
     * opening of a door that is off.
     *
     * @param leftDoor whether the left door is on
     * @param rightDoor whether the right door is on
     */
    static Shape truck(boolean leftDoor, boolean rightDoor) {
        Map<Target, List<Area>> areas = new EnumMap<>(Target.class);
        areas.put(Target.SEATS, TRUCK_SEATS);
        areas.put(Target.DOORS, doors(TRUCK_LEFT_DOOR, leftDoor, rightDoor));
        return new Shape(areas, TRUCK_WALLS);
    }

    private static List<Area> doors(List<Area> leftDoor, boolean left, boolean right) {
        List<Area> doors = new ArrayList<>();
        for (Area part : leftDoor) {
            if (left) {
                doors.add(part);
            }
            if (right) {
                doors.add(mirrored(part));
            }
        }
        return doors;
    }

    // ---- The Jeep ----

    /**
     * The number on the left and on the right side, and the lettering on the hood: 21 and JP21 with
     * the roll bar, 13 and JP13 with the soft top, 10 and JP10 on the open Jeep. The areas fit all
     * three.
     */
    private static List<Area> numbers() {
        List<Area> plates = new ArrayList<>();
        addPair(
                plates,
                plate(
                        at(0.7555, 1.05, 1.3325),
                        at(0.0, 0.0, 0.219 + MARGIN),
                        at(0.222 + MARGIN, 0.0, 0.0)));
        // The hood falls toward the nose by 5.6 degrees.
        double slope = Math.toRadians(5.584);
        double halfHood = 0.265 + MARGIN;
        plates.add(
                plate(
                        at(1.56, 0.0205, 1.7006),
                        at(halfHood * Math.cos(slope), 0.0, -halfHood * Math.sin(slope)),
                        at(0.0, 0.585 + MARGIN, 0.0)));
        return plates;
    }

    /** What the stripe masks paint, but for a few pixels here and there. It fits all three. */
    private static List<Area> stripes() {
        List<Area> stripes = new ArrayList<>();
        // The side beside the number and below it, and the cowl over it.
        addPair(stripes, box(at(0.42, 0.963, 1.2), at(0.977, 1.045, 1.726)));
        addPair(stripes, box(at(0.53, 0.963, 0.764), at(0.977, 1.045, 1.2)));
        addPair(
                stripes,
                plate(at(0.661, 1.052, 1.741), at(-0.004, 0.0, -0.044), at(-0.309, 0.0, 0.03)));
        // The side behind the door, and its stripe toward the tail.
        addPair(stripes, box(at(-1.219, 0.963, 0.764), at(-0.948, 1.045, 1.463)));
        addPair(stripes, box(at(-1.562, 0.963, 1.289), at(-1.21, 1.045, 1.463)));
        // Both ends of the running board.
        addPair(stripes, box(at(0.625, 1.05, 0.676), at(0.977, 1.225, 0.764)));
        addPair(stripes, box(at(-1.131, 1.05, 0.676), at(-0.868, 1.225, 0.764)));
        // The front end of the rear mudguard: its top, then the outside, the front and the inside
        // of its slope.
        addPair(stripes, box(at(-1.466, 1.05, 1.2), at(-1.289, 1.225, 1.289)));
        addPair(
                stripes,
                plate(at(-1.192, 1.225, 0.997), at(-0.04, 0.0, -0.018), at(-0.131, 0.0, 0.282)));
        addPair(
                stripes,
                plate(at(-1.153, 1.137, 1.015), at(0.131, 0.0, -0.282), at(0.0, 0.088, 0.0)));
        addPair(
                stripes,
                plate(at(-1.232, 1.137, 0.978), at(0.0, 0.088, 0.0), at(0.131, 0.0, -0.282)));
        // The slope at the rear end of the front mudguard: the same three.
        addPair(
                stripes,
                plate(at(1.094, 1.225, 0.91), at(0.035, 0.0, -0.026), at(-0.161, 0.0, -0.212)));
        addPair(
                stripes,
                plate(at(1.059, 1.094, 0.936), at(0.161, 0.0, 0.212), at(0.0, 0.131, 0.0)));
        addPair(
                stripes,
                plate(at(1.129, 1.137, 0.883), at(0.0, 0.088, 0.0), at(0.161, 0.0, 0.212)));
        // The post of the windscreen: its outside, front, rear and inside.
        addPair(
                stripes,
                plate(at(0.279, 1.05, 2.203), at(0.218, 0.0, -0.429), at(-0.043, 0.0, -0.022)));
        addPair(
                stripes,
                plate(at(0.321, 1.006, 2.225), at(0.218, 0.0, -0.429), at(0.0, 0.044, 0.0)));
        addPair(
                stripes,
                plate(at(0.236, 1.006, 2.181), at(0.218, 0.0, -0.429), at(0.0, -0.044, 0.0)));
        addPair(
                stripes,
                plate(at(0.279, 0.962, 2.203), at(0.218, 0.0, -0.429), at(0.043, 0.0, 0.022)));
        // The lower bar of the windscreen, and the front, rear, top and bottom of the upper one.
        stripes.add(plate(at(0.5, 0.0, 1.874), at(0.04, 0.0, -0.078), at(0.0, 0.962, 0.0)));
        stripes.add(plate(at(0.123, 0.0, 2.615), at(0.02, 0.0, -0.039), at(0.0, 0.962, 0.0)));
        stripes.add(plate(at(0.037, 0.0, 2.571), at(0.02, 0.0, -0.039), at(0.0, -0.962, 0.0)));
        stripes.add(plate(at(0.06, 0.0, 2.632), at(0.043, 0.0, 0.022), at(0.0, 0.962, 0.0)));
        stripes.add(plate(at(0.1, 0.0, 2.554), at(0.0, 0.962, 0.0), at(0.043, 0.0, 0.022)));
        // Before the windscreen, the rear edge of the hood with its sides, and the dashboard.
        stripes.add(plate(at(0.689, 0.0, 1.786), at(0.266, 0.0, -0.026), at(0.0, 1.05, 0.0)));
        stripes.add(plate(at(1.034, 0.0, 1.752), at(0.088, 0.0, -0.009), at(0.0, 1.04, 0.0)));
        stripes.add(plate(at(0.214, 0.0, 1.967), at(0.044, 0.0, -0.01), at(0.0, 0.962, 0.0)));
        return stripes;
    }

    private static List<Area> seats() {
        List<Area> boxes = new ArrayList<>();
        // The cushions and the backrests in front.
        addPair(boxes, box(at(-0.82, 0.22, 0.94), at(-0.03, 0.92, 1.11)));
        addPair(boxes, box(at(-1.06, 0.22, 0.94), at(-0.65, 0.92, 2.09)));
        // The cushion and the backrest in the rear.
        boxes.add(box(at(-2.05, -0.52, 1.03), at(-1.25, 0.52, 1.38)));
        boxes.add(box(at(-2.20, -0.52, 1.28), at(-1.86, 0.52, 2.09)));
        return boxes;
    }

    /** The wheels of {@link AimShape}, but round. */
    private static List<Area> wheels(VehicleSpec spec) {
        List<Area> wheels = new ArrayList<>();
        double radius = spec.wheelRadius();
        for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
            Place middle = at(spec.wheelForward()[wheel], spec.wheelLeft()[wheel], radius);
            wheels.add(new Wheel(middle, radius, spec.tyreWidth() / 2.0));
        }
        return wheels;
    }

    /**
     * The soft top from outside, with its windows: the roof, the rear, and each side in three steps
     * that follow the slope of the windscreen.
     */
    private static List<Area> canvas() {
        List<Area> canvas = new ArrayList<>();
        canvas.add(plate(at(-1.149, 0.0, 2.657), at(1.269, 0.0, 0.0), at(0.0, 1.05, 0.0)));
        canvas.add(plate(at(-2.52, 0.0, 2.095), at(-0.099, 0.0, -0.561), at(0.0, -1.05, 0.0)));
        addPair(canvas, plate(at(-1.22, 1.049, 2.103), at(0.0, 0.0, 0.553), at(1.39, 0.0, 0.0)));
        addPair(canvas, plate(at(0.285, 1.049, 1.85), at(0.0, 0.0, 0.3), at(0.115, 0.0, 0.0)));
        addPair(canvas, plate(at(0.235, 1.049, 2.275), at(0.0, 0.0, 0.125), at(0.065, 0.0, 0.0)));
        return canvas;
    }

    /**
     * What hides such a place from the player. Over the sides, which end at 1.55, he reaches the
     * seats; the windscreen and the thin bars hide nothing. The doors are no walls: one that is on
     * takes the dye itself.
     */
    private static List<Area> walls() {
        List<Area> walls = new ArrayList<>();
        // The side behind the door and ahead of it, and the sill with the running board.
        addPair(walls, box(at(-2.62, 0.96, 0.76), at(-0.956, 1.035, 1.55)));
        addPair(walls, box(at(0.365, 0.96, 0.76), at(0.97, 1.035, 1.72)));
        addPair(walls, box(at(-1.13, 0.96, 0.68), at(0.97, 1.21, 0.755)));
        // The front mudguard: its top, the slope to the nose and the slope to the door.
        addPair(walls, box(at(0.98, 0.7, 1.2), at(2.29, 1.04, 1.375)));
        addPair(walls, box(at(1.32, 1.04, 1.2), at(2.29, 1.22, 1.29)));
        addPair(walls, plate(at(2.359, 1.137, 1.182), at(0.082, 0.0, -0.108), at(0.0, 0.088, 0.0)));
        addPair(walls, plate(at(2.385, 0.879, 1.235), at(0.109, 0.0, -0.143), at(0.0, 0.179, 0.0)));
        addPair(walls, plate(at(1.121, 0.612, 1.001), at(0.215, 0.0, 0.282), at(0.0, 0.612, 0.0)));
        addPair(walls, plate(at(1.175, 0.612, 0.96), at(0.0, 0.612, 0.0), at(0.215, 0.0, 0.282)));
        // The rear mudguard: its top and the slope to the tail.
        addPair(walls, box(at(-2.36, 0.52, 1.2), at(-1.3, 1.21, 1.285)));
        addPair(walls, plate(at(-2.199, 0.919, 1.048), at(0.123, 0.0, 0.237), at(0.0, 0.306, 0.0)));
        addPair(
                walls,
                plate(at(-2.17, 1.215, 1.032), at(0.039, 0.0, -0.02), at(-0.123, 0.0, -0.237)));
        // The side of the hood, the grille, the engine and the bumper.
        addPair(
                walls,
                plate(at(1.582, 0.924, 1.389), at(-0.029, 0.0, -0.305), at(-0.648, 0.115, 0.062)));
        walls.add(plate(at(2.251, 0.0, 1.456), at(0.0, 0.0, -0.175), at(0.0, 0.823, 0.0)));
        walls.add(box(at(0.98, -0.8, 0.94), at(2.2, 0.8, 1.55)));
        walls.add(box(at(2.33, -1.4, 0.68), at(2.64, 1.4, 0.94)));
        // The dashboard, the rear end and the spare wheel.
        walls.add(box(at(0.1, -0.96, 0.5), at(0.45, 0.96, 1.94)));
        walls.add(box(at(-2.62, -1.0, 0.0), at(-2.52, 1.0, 1.55)));
        walls.add(box(at(-3.05, -0.46, 1.0), at(-2.61, 0.41, 1.8)));
        return walls;
    }

    /** Behind the glass of the windscreen the cabin is closed. */
    private static List<Area> wallsUnderTheSoftTop() {
        List<Area> walls = walls();
        walls.add(plate(at(0.254, 0.0, 2.24), at(0.159, 0.0, -0.312), at(0.0, 0.962, 0.0)));
        return walls;
    }

    /** The open Jeep has a thick roll on top of each side, beside its rear seat. */
    private static List<Area> wallsOfTheOpenJeep() {
        List<Area> walls = walls();
        addPair(walls, box(at(-2.35, 0.8, 1.38), at(-1.12, 1.22, 1.8)));
        return walls;
    }

    // ---- The truck ----

    /** The cushion, the backrest and the headrest of each seat. */
    private static List<Area> truckSeats() {
        List<Area> boxes = new ArrayList<>();
        addPair(boxes, box(at(-0.35, 0.25, 1.75), at(0.34, 1.125, 2.06)));
        addPair(boxes, box(at(-0.73, 0.25, 1.84), at(-0.29, 1.13, 2.99)));
        addPair(boxes, box(at(-0.73, 0.375, 2.94), at(-0.48, 1.0, 3.31)));
        return boxes;
    }

    /** The cab with its glass; only the openings of the doors are free. */
    private static List<Area> truckWalls() {
        List<Area> walls = new ArrayList<>();
        // Behind the door, below it and ahead of it.
        addPair(walls, box(at(-1.03, 1.3, 0.7), at(-0.1, 1.55, 2.9)));
        addPair(walls, box(at(-1.03, 1.28, 2.9), at(-0.1, 1.46, 3.7)));
        addPair(walls, box(at(-0.1, 1.3, 0.7), at(0.28, 1.46, 2.07)));
        addPair(walls, box(at(0.28, 1.3, 0.7), at(1.03, 1.45, 1.87)));
        addPair(walls, box(at(1.03, 1.3, 0.7), at(1.55, 1.6, 2.9)));
        addPair(walls, box(at(0.9, 1.39, 2.76), at(1.12, 1.58, 3.12)));
        addPair(walls, box(at(0.72, 1.39, 3.12), at(1.0, 1.56, 3.7)));
        // The floor, the rear, the roof, the front and the windscreen.
        walls.add(box(at(-1.03, -1.3, 0.7), at(1.6, 1.3, 1.74)));
        walls.add(box(at(-1.04, -1.45, 0.7), at(-0.75, 1.45, 3.8)));
        walls.add(box(at(-1.04, -1.4, 3.62), at(1.0, 1.4, 3.81)));
        walls.add(box(at(1.1, -1.5, 0.7), at(1.55, 1.5, 2.8)));
        walls.add(box(at(0.85, -1.45, 2.76), at(1.25, 1.45, 3.7)));
        return walls;
    }

    // ---- Making them ----

    private static Place at(double forward, double left, double up) {
        return new Place(forward, left, up);
    }

    private static Box box(Place low, Place high) {
        return new Box(low, high);
    }

    private static Plate plate(Place middle, Place halfLength, Place halfWidth) {
        return new Plate(middle, halfLength, halfWidth);
    }

    /** Adds a piece on the left side and the same one on the right side. */
    private static void addPair(List<Area> areas, Area left) {
        areas.add(left);
        areas.add(mirrored(left));
    }

    /** Returns the piece at the same place of the other side. */
    private static Area mirrored(Area area) {
        return switch (area) {
            // The two ways change places, so that the field still looks out of the body.
            case Plate(Place middle, Place halfLength, Place halfWidth) ->
                    new Plate(mirrored(middle), mirrored(halfWidth), mirrored(halfLength));
            case Box(Place low, Place high) ->
                    new Box(
                            at(low.forward(), -high.left(), low.up()),
                            at(high.forward(), -low.left(), high.up()));
            case Wheel(Place middle, double radius, double halfWidth) ->
                    new Wheel(mirrored(middle), radius, halfWidth);
        };
    }

    private static Place mirrored(Place place) {
        return at(place.forward(), -place.left(), place.up());
    }
}
