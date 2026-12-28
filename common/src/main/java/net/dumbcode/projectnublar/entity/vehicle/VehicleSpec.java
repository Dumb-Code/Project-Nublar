package net.dumbcode.projectnublar.entity.vehicle;

import java.util.List;
import java.util.Objects;
import org.jetbrains.annotations.Nullable;

/**
 * The fixed measures of one kind of vehicle: its size, wheels, seats, solid sections and parts. The
 * numbers are blocks in the game, with the {@link #scale} already in them. They come from the
 * exported models; how the vehicle drives is {@code VehicleHandling}, which a server can change.
 *
 * <p>A place on a vehicle is given in the vehicle's own frame: forward, left and up from the
 * entity's place on the ground. {@link #offsetX} and {@link #offsetZ} turn it into the world,
 * {@link #forwardOf} and {@link #leftOf} turn a place in the world back.
 *
 * <p>Immutable, but for the arrays of {@link #wheelForward} and {@link #wheelLeft}, which nobody
 * may write.
 */
public final class VehicleSpec {
    /** The part bit of the body or the chassis, the first part of every vehicle. */
    public static final int BODY = 0;

    /** What {@link #cabBit} and {@link #deckBit} answer for a vehicle that has no such part. */
    public static final int NO_PART = -1;

    /** The highest ledge that a vehicle climbs, in blocks; the same for every kind. */
    public static final double STEP_HEIGHT = 1.0;

    /** The Jeep, 1.4 times as large as its model file (D1160). */
    public static final VehicleSpec JEEP = jeep();

    /** The FMTV truck, as large as its model file. */
    public static final VehicleSpec TRUCK = truck();

    private final double scale;
    private final Outline outline;
    private final Axles axles;
    private final List<Point> seats;
    private final List<Section> sections;
    private final Assembly assembly;
    private final Fittings fittings;
    private final double[] wheelForward;
    private final double[] wheelLeft;

    private VehicleSpec(
            double scale,
            Outline outline,
            Axles axles,
            List<Point> seats,
            List<Section> sections,
            Assembly assembly,
            Fittings fittings) {
        this.scale = scale;
        this.outline = outline;
        this.axles = axles;
        this.seats = List.copyOf(seats);
        this.sections = List.copyOf(sections);
        this.assembly = assembly;
        this.fittings = fittings;

        // The wheels of the left side come first, then those of the right side, each from the front
        // to the rear: the order of the wheel bones and of the part bits.
        int perSide = axles.forward().size();
        wheelForward = new double[2 * perSide];
        wheelLeft = new double[2 * perSide];
        for (int axle = 0; axle < perSide; axle++) {
            wheelForward[axle] = axles.forward().get(axle);
            wheelForward[perSide + axle] = axles.forward().get(axle);
            wheelLeft[axle] = axles.halfTrack();
            wheelLeft[perSide + axle] = -axles.halfTrack();
        }
    }

    /**
     * A place on a vehicle, in its own frame.
     *
     * @param forward blocks ahead of the entity's place
     * @param left blocks to the left of it
     * @param up blocks above it
     */
    public record Point(double forward, double left, double up) {}

    /**
     * One solid box of the body. Its middle turns with the vehicle, the box itself does not turn.
     *
     * @param forward the middle, in blocks ahead of the entity's place
     * @param left the middle, in blocks to the left of it
     * @param size the width and the length of the box
     * @param bottom the bottom of the box once every wheel is on, in blocks above the entity's
     *     place
     * @param openTop the top while the roof is open
     * @param closedTop the top while the roof is closed ({@link VehicleSpec#closedRoof})
     */
    public record Section(
            double forward,
            double left,
            double size,
            double bottom,
            double openTop,
            double closedTop) {
        /**
         * Returns the top of the box, in blocks above the entity's place.
         *
         * @param closedRoof whether the vehicle's roof is closed
         */
        public double top(boolean closedRoof) {
            return closedRoof ? closedTop : openTop;
        }

        /**
         * Returns the bottom of the box, in blocks above the entity's place. While a wheel is
         * missing, the box reaches down to the ground: a player who looks at the place of that
         * wheel must meet the vehicle, and not the ground behind it.
         *
         * @param allWheelsOn whether no wheel is missing ({@link VehicleSpec#hasAllWheels})
         */
        public double bottom(boolean allWheelsOn) {
            return allWheelsOn ? bottom : 0.0;
        }
    }

    /** The outer measures. {@code bodyWidth} leaves the mirrors out. */
    private record Outline(
            double nose,
            double tail,
            double length,
            double width,
            double bodyWidth,
            List<Double> heights,
            float mainWidth,
            float mainHeight) {}

    /** The axles from the front to the rear, and what the steering and the ground pitch use. */
    private record Axles(
            List<Double> forward,
            double halfTrack,
            double radius,
            double wheelbase,
            double rearPoint,
            double baseline) {}

    /**
     * What a player builds. {@code closedVariation} is the variation whose roof is closed, 0 when
     * the cab closes the roof.
     */
    private record Assembly(
            boolean hasCabAndDeck, int variations, int closedVariation, int goodsSlots) {}

    /** The middle of the outlet, and the way that the smoke leaves it: one step of length 1. */
    private record Exhaust(Point outlet, Point direction) {}

    /**
     * Where lamps, smoke and cable come out, the tyre tread, what the outside view looks at, and
     * how much lower each seat is under the closed roof. {@code roofLamps} has one list for each
     * variation.
     */
    private record Fittings(
            Point headlight,
            List<Point> tailLamps,
            Exhaust exhaust,
            @Nullable Point winch,
            double tyreWidth,
            double treadLength,
            Point viewTarget,
            List<Double> closedSeatDrops,
            List<List<Point>> roofLamps) {}

    private static VehicleSpec jeep() {
        // On the frame of the windscreen; the open Jeep has none.
        List<Point> roofLamps =
                List.of(
                        new Point(0.10, 0.66, 2.76),
                        new Point(0.10, 0.24, 2.76),
                        new Point(0.10, -0.24, 2.76),
                        new Point(0.10, -0.66, 2.76));
        return new VehicleSpec(
                1.4,
                new Outline(2.80, -3.09, 5.89, 2.97, 2.80, List.of(2.85, 2.85, 2.65), 0.8F, 1.75F),
                new Axles(List.of(1.69, -1.69), 1.08, 0.55, 3.37, -1.69, 3.37),
                List.of(
                        new Point(-0.43, 0.57, 1.14),
                        new Point(-0.43, -0.57, 1.14),
                        new Point(-1.67, 0.47, 1.38),
                        new Point(-1.67, -0.47, 1.38)),
                List.of(
                        new Section(1.85, 0.52, 1.9, 0.5, 1.75, 1.75),
                        new Section(1.85, -0.52, 1.9, 0.5, 1.75, 1.75),
                        new Section(0.52, 0.52, 1.9, 0.5, 1.75, 1.75),
                        new Section(0.52, -0.52, 1.9, 0.5, 1.75, 1.75),
                        new Section(-0.81, 0.52, 1.9, 0.5, 1.75, 2.66),
                        new Section(-0.81, -0.52, 1.9, 0.5, 1.75, 2.66),
                        new Section(-2.14, 0.52, 1.9, 0.5, 1.75, 2.66),
                        new Section(-2.14, -0.52, 1.9, 0.5, 1.75, 2.66)),
                new Assembly(false, 3, 2, 0),
                new Fittings(
                        new Point(2.38, 0.91, 1.43),
                        List.of(new Point(-2.62, 0.79, 1.05), new Point(-2.62, -0.79, 1.05)),
                        // The model has no pipe: the smoke leaves the end of the left frame beam.
                        new Exhaust(new Point(-2.92, 0.61, 0.59), new Point(-1.0, 0.0, 0.0)),
                        new Point(2.80, 0.0, 0.8),
                        0.467,
                        0.919,
                        new Point(0.0, 0.0, 1.57),
                        // Higher up, the hair of the two rear riders would lie on the canvas.
                        List.of(0.02, 0.02, 0.06, 0.06),
                        List.of(roofLamps, roofLamps, List.of())));
    }

    private static VehicleSpec truck() {
        return new VehicleSpec(
                1.0,
                new Outline(1.63, -10.04, 11.67, 3.99, 3.63, List.of(3.81), 0.8F, 3.0F),
                new Axles(List.of(-0.50, -6.00, -7.82), 1.37, 0.66, 6.41, -6.91, 7.32),
                List.of(new Point(0.0, 0.69, 2.06), new Point(0.0, -0.69, 2.06)),
                List.of(
                        new Section(0.43, 0.62, 2.4, 0.4, 1.9, 3.81),
                        new Section(0.43, -0.62, 2.4, 0.4, 1.9, 3.81),
                        new Section(-1.12, 0.62, 2.4, 0.4, 1.9, 3.81),
                        new Section(-1.12, -0.62, 2.4, 0.4, 1.9, 3.81),
                        new Section(-2.66, 0.62, 2.4, 0.9, 1.94, 1.94),
                        new Section(-2.66, -0.62, 2.4, 0.9, 1.94, 1.94),
                        new Section(-4.21, 0.62, 2.4, 0.9, 1.94, 1.94),
                        new Section(-4.21, -0.62, 2.4, 0.9, 1.94, 1.94),
                        new Section(-5.75, 0.62, 2.4, 0.9, 1.94, 1.94),
                        new Section(-5.75, -0.62, 2.4, 0.9, 1.94, 1.94),
                        new Section(-7.30, 0.62, 2.4, 0.9, 1.94, 1.94),
                        new Section(-7.30, -0.62, 2.4, 0.9, 1.94, 1.94),
                        new Section(-8.84, 0.62, 2.4, 0.9, 1.94, 1.94),
                        new Section(-8.84, -0.62, 2.4, 0.9, 1.94, 1.94)),
                new Assembly(true, 1, 0, 27),
                new Fittings(
                        new Point(1.37, 1.18, 1.36),
                        List.of(
                                new Point(-10.04, 1.50, 1.69),
                                new Point(-10.04, -1.50, 1.69),
                                new Point(-10.04, 0.78, 1.69),
                                new Point(-10.04, -0.78, 1.69)),
                        // The black opening of the stack is on its left side, not on its top.
                        new Exhaust(new Point(-1.41, 1.375, 3.575), new Point(0.0, 1.0, 0.0)),
                        null,
                        0.5625,
                        0.5625,
                        new Point(-4.16, 0.0, 2.35),
                        List.of(0.0, 0.0),
                        List.of(List.of())));
    }

    /**
     * Returns how far east of the vehicle's place a point on it lies.
     *
     * @param forward blocks ahead of the vehicle's place
     * @param left blocks to the left of it
     * @param yawDegrees the yaw of the vehicle
     */
    public static double offsetX(double forward, double left, float yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        return left * Math.cos(yaw) - forward * Math.sin(yaw);
    }

    /**
     * Returns how far south of the vehicle's place a point on it lies.
     *
     * @param forward blocks ahead of the vehicle's place
     * @param left blocks to the left of it
     * @param yawDegrees the yaw of the vehicle
     */
    public static double offsetZ(double forward, double left, float yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        return left * Math.sin(yaw) + forward * Math.cos(yaw);
    }

    /**
     * Returns how far ahead of a vehicle a place lies. With {@link #leftOf} it undoes {@link
     * #offsetX} and {@link #offsetZ}.
     *
     * @param x blocks to the east of the vehicle's place
     * @param z blocks to the south of it
     * @param yawDegrees the yaw of the vehicle
     */
    public static double forwardOf(double x, double z, double yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        return z * Math.cos(yaw) - x * Math.sin(yaw);
    }

    /**
     * Returns how far to the left of a vehicle a place lies.
     *
     * @param x blocks to the east of the vehicle's place
     * @param z blocks to the south of it
     * @param yawDegrees the yaw of the vehicle
     */
    public static double leftOf(double x, double z, double yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        return x * Math.cos(yaw) + z * Math.sin(yaw);
    }

    /** Returns the size of the vehicle in the game as a share of its model file. */
    public double scale() {
        return scale;
    }

    /** Returns the length from the nose to the tail. */
    public double length() {
        return outline.length();
    }

    /** Returns the width with the mirrors. */
    public double width() {
        return outline.width();
    }

    /** Returns the width without the mirrors: that of the boxes that meet walls. */
    public double bodyWidth() {
        return outline.bodyWidth();
    }

    /**
     * Returns the height of the finished vehicle.
     *
     * @param variation the variation, from 1
     */
    public double height(int variation) {
        return outline.heights().get(Objects.checkIndex(variation - 1, assembly.variations()));
    }

    /** Returns the nose, in blocks ahead of the entity's place. */
    public double nose() {
        return outline.nose();
    }

    /** Returns the tail, in blocks ahead of the entity's place; it is below 0. */
    public double tail() {
        return outline.tail();
    }

    /** Returns the width of the entity's own box, which stands at the seats and is not solid. */
    public float mainWidth() {
        return outline.mainWidth();
    }

    /** Returns the height of the entity's own box. */
    public float mainHeight() {
        return outline.mainHeight();
    }

    /** Returns the number of wheels. */
    public int wheelCount() {
        return wheelForward.length;
    }

    /**
     * Returns where the wheels stand along the vehicle: the left side from the front to the rear,
     * then the right side. The array is shared, so never write it.
     */
    public double[] wheelForward() {
        return wheelForward;
    }

    /** Returns where the wheels stand across the vehicle, in the order of {@link #wheelForward}. */
    public double[] wheelLeft() {
        return wheelLeft;
    }

    /** Returns whether a wheel turns with the steering: those of the first axle do. */
    public boolean steers(int wheel) {
        return wheel % (wheelCount() / 2) == 0;
    }

    /** Returns the radius of a wheel. */
    public double wheelRadius() {
        return axles.radius();
    }

    /** Returns the distance between the left and the right wheels. */
    public double track() {
        return 2.0 * axles.halfTrack();
    }

    /** Returns the distance from the front axle to {@link #rearPoint}, which sets the turns. */
    public double wheelbase() {
        return axles.wheelbase();
    }

    /** Returns the point about which the vehicle turns, in blocks ahead of the entity's place. */
    public double rearPoint() {
        return axles.rearPoint();
    }

    /** Returns the distance from the first to the last axle, which sets the pitch on a slope. */
    public double baseline() {
        return axles.baseline();
    }

    /**
     * Returns the tops of the seat cushions: the driver, the front passenger, and in the Jeep the
     * rear left and the rear right one.
     */
    public List<Point> seats() {
        return seats;
    }

    /**
     * Returns the top of a seat cushion. Under the soft top the riders of the Jeep sit a little
     * lower, those in the rear the most.
     *
     * @param seat the seat, from 0
     * @param variation the variation, from 1
     */
    public double seatUp(int seat, int variation) {
        double up = seats.get(seat).up();
        return variation == assembly.closedVariation()
                ? up - fittings.closedSeatDrops().get(seat)
                : up;
    }

    /** Returns the solid boxes from the nose to the tail, in pairs: first left, then right. */
    public List<Section> sections() {
        return sections;
    }

    /**
     * Returns the top of the solid body at a place along the vehicle, in blocks above the entity's
     * place. Where two sections overlap, the higher one counts.
     *
     * @param forward the place, in blocks ahead of the entity's place
     * @param closedRoof whether the roof is closed ({@link #closedRoof})
     */
    public double topAt(double forward, boolean closedRoof) {
        double top = 0.0;
        double nearest = Double.POSITIVE_INFINITY;
        double topOfNearest = 0.0;
        for (int i = 0; i < sections.size(); i++) {
            Section section = sections.get(i);
            double distance = Math.abs(forward - section.forward());
            if (distance <= section.size() / 2.0) {
                top = Math.max(top, section.top(closedRoof));
            }
            if (distance < nearest) {
                nearest = distance;
                topOfNearest = section.top(closedRoof);
            }
        }
        return top > 0.0 ? top : topOfNearest;
    }

    /**
     * Returns whether the riders sit behind a closed roof: under the Jeep's soft top, or in the
     * truck once its cab is on.
     *
     * @param variation the variation, from 1
     * @param parts the parts that are on, one bit per part
     */
    public boolean closedRoof(int variation, int parts) {
        if (assembly.hasCabAndDeck()) {
            return (parts & (1 << cabBit())) != 0;
        }
        return variation == assembly.closedVariation();
    }

    /** Returns the number of parts, with the body and the doors. */
    public int partCount() {
        return doorBit(false) + 1;
    }

    /** Returns the parts mask of the finished vehicle with its doors. */
    public int allParts() {
        return (1 << partCount()) - 1;
    }

    /** Returns the parts mask of what a vehicle needs to drive: everything but the doors. */
    public int requiredParts() {
        return (1 << (seatsBit() + 1)) - 1;
    }

    /**
     * Returns whether a vehicle has every part that it needs to drive. A door is extra.
     *
     * @param parts the parts that are on, one bit per part
     */
    public boolean isComplete(int parts) {
        return (parts & requiredParts()) == requiredParts();
    }

    /**
     * Returns the part bit of a wheel.
     *
     * @param wheel the wheel, from 0, in the order of {@link #wheelForward}
     */
    public int wheelBit(int wheel) {
        return BODY + 1 + Objects.checkIndex(wheel, wheelCount());
    }

    /**
     * Returns whether every wheel is on.
     *
     * @param parts the parts that are on, one bit per part
     */
    public boolean hasAllWheels(int parts) {
        return (parts & allWheels()) == allWheels();
    }

    private int allWheels() {
        return ((1 << wheelCount()) - 1) << wheelBit(0);
    }

    /**
     * Returns the parts that must be on before a part, one bit per part. The seats of a truck stand
     * in its cab; those of a car with no cab need every wheel. The doors of a truck hang on its
     * cab. Every other part needs the body.
     *
     * @param bit the part bit
     */
    public int needs(int bit) {
        if (bit == BODY) {
            return 0;
        }
        int body = 1 << BODY;
        if (bit < seatsBit()) {
            return body;
        }
        if (assembly.hasCabAndDeck()) {
            return body | 1 << cabBit();
        }
        return bit == seatsBit() ? body | allWheels() : body;
    }

    /** Returns the part bit of the truck's cab, or {@link #NO_PART}. */
    public int cabBit() {
        return assembly.hasCabAndDeck() ? wheelCount() + 1 : NO_PART;
    }

    /** Returns the part bit of the truck's deck, or {@link #NO_PART}. */
    public int deckBit() {
        return assembly.hasCabAndDeck() ? wheelCount() + 2 : NO_PART;
    }

    /** Returns the part bit of the seats, the last part that a vehicle needs to drive. */
    public int seatsBit() {
        return assembly.hasCabAndDeck() ? wheelCount() + 3 : wheelCount() + 1;
    }

    /**
     * Returns the part bit of a door.
     *
     * @param left true for the door on the left side, false for the one on the right
     */
    public int doorBit(boolean left) {
        return seatsBit() + (left ? 1 : 2);
    }

    /** Returns the number of variations that the Wrench goes through. */
    public int variationCount() {
        return assembly.variations();
    }

    /** Returns the number of slots for goods; 0 = the vehicle carries none. */
    public int goodsSlots() {
        return assembly.goodsSlots();
    }

    /** Returns the left headlight; the right one has the opposite {@code left}. */
    public Point headlight() {
        return fittings.headlight();
    }

    /**
     * Returns the middle of each lamp on the roof, on the face that shines, from the left to the
     * right. They shine with the headlights.
     *
     * @param variation the variation, from 1
     */
    public List<Point> roofLamps(int variation) {
        return fittings.roofLamps().get(Objects.checkIndex(variation - 1, assembly.variations()));
    }

    /** Returns the middle of each rear lamp, on the face that shines. */
    public List<Point> tailLamps() {
        return fittings.tailLamps();
    }

    /** Returns the middle of the opening that the exhaust smoke comes out of. */
    public Point exhaust() {
        return fittings.exhaust().outlet();
    }

    /** Returns the way in which the smoke leaves the exhaust, as a step of 1 block. */
    public Point exhaustDirection() {
        return fittings.exhaust().direction();
    }

    /** Returns where the winch cable comes out, or null for a vehicle with no winch. */
    public @Nullable Point winchPoint() {
        return fittings.winch();
    }

    /** Returns the width of a tyre mark. */
    public double tyreWidth() {
        return fittings.tyreWidth();
    }

    /** Returns the length of one print of the tread. */
    public double treadLength() {
        return fittings.treadLength();
    }

    /** Returns the point that the outside view looks at. */
    public Point viewTarget() {
        return fittings.viewTarget();
    }
}
