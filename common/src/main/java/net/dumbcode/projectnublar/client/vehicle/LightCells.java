package net.dumbcode.projectnublar.client.vehicle;

import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Which cells of air ahead of a vehicle hold the real light of its headlights, how bright each one
 * is, and which vehicles get this light at all. {@link HeadlightField} lays the cells.
 *
 * <p>Pure: it reads no world.
 */
final class LightCells {
    /** Each vehicle has this many cells, one behind the other. */
    static final int PER_CAR = 3;

    /**
     * A cell can stand this many blocks above the lamps when the place at their height is taken.
     */
    static final int BLOCKS_ABOVE = 2;

    /** The way from the lamps to each cell, in blocks. */
    private static final double[] BLOCKS_AHEAD = {4.0, 10.0, 16.0};

    private static final int[] LEVELS = {14, 13, 11};

    /** Under the soft light the cells are weaker, so that their shape shows less through it. */
    private static final int[] LEVELS_UNDER_SOFT_LIGHT = {10, 10, 9};

    /** A cell moves on by this many blocks at once. */
    private static final int STEP = 2;

    /**
     * A vehicle that has the light keeps it until another one is nearer by more than this, in
     * blocks: two cars side by side would else take it from each other in every tick.
     */
    private static final double MARGIN = 2.0;

    /** A cell that was hidden comes back when the lamps have seen it for so many ticks. */
    private static final int SEEN_TICKS = 5;

    /** The air gets thick or clear within ten ticks. */
    private static final float HAZE_STEP = 0.1F;

    private LightCells() {
        throw new AssertionError("No instances");
    }

    /** What a vehicle knows about one of its cells: where it can stand, and since when. */
    static final class Sight {
        /** No block has this place: it is beyond the border of every world. */
        static final long NOWHERE = Long.MIN_VALUE;

        private long lookedFor = NOWHERE;
        private long found = NOWHERE;
        private int seenTicks = SEEN_TICKS;

        /** Returns whether the last look was not for this place. */
        boolean isNew(BlockPos lowest) {
            return lookedFor != lowest.asLong();
        }

        /**
         * Notes a look.
         *
         * @param lowest the lowest place of the cell, as {@link LightCells#place} gives it
         * @param place where the cell can stand, or {@link #NOWHERE}
         */
        void look(long lowest, long place) {
            lookedFor = lowest;
            found = place;
        }

        /** Returns where the cell can stand, or {@link #NOWHERE}. */
        long found() {
            return found;
        }

        /**
         * Counts one tick, and returns whether the cell has its light. A hidden one is dark at once
         * and stays so for a moment: a row of posts that passes would else make it flicker.
         */
        boolean isLit() {
            seenTicks = found == NOWHERE ? 0 : Math.min(seenTicks + 1, SEEN_TICKS);
            return seenTicks == SEEN_TICKS;
        }
    }

    /** A vehicle with its lights on, as the client has it at the end of a tick. */
    static final class Car {
        final int id;

        /** Whether the player rides it, or the one whose eyes he looks through. */
        boolean own;

        /** The way to him, in blocks. */
        double distance;

        /** One for each cell. */
        final List<Sight> sights = List.of(new Sight(), new Sight(), new Sight());

        private final VehicleSpec.Point lamp;
        double x;
        double y;
        double z;
        float yaw;

        /** How far the nose is up, in radians, as the vehicle is drawn. */
        double pitch;

        /** Whether the client has ticked it in this tick. */
        boolean seen;

        /** Whether it is one of the nearest vehicles, so that it lights the road. */
        boolean ranked;

        /** Whether it also has the real light: only the very nearest of the ranked ones have it. */
        boolean hasRealLight;

        /** Whether it had the light that is given out now. */
        private boolean hadIt;

        /** How thick rain, snow or smoke is before its lamps, 0 to 1, now and one tick ago. */
        private float haze;

        private float oldHaze;
        private boolean hazeKnown;

        /**
         * Makes a vehicle that is not ranked yet.
         *
         * @param id its entity id
         * @param lamp the left headlight
         */
        Car(int id, VehicleSpec.Point lamp) {
            this.id = id;
            this.lamp = lamp;
        }

        private boolean comesBefore(Car other) {
            if (own != other.own) {
                return own;
            }
            int byDistance = Double.compare(rankDistance(), other.rankDistance());
            return byDistance < 0 || byDistance == 0 && id < other.id;
        }

        private double rankDistance() {
            return hadIt ? distance - MARGIN : distance;
        }

        /**
         * Lets the air before the lamps get thicker or clearer by one tick. The beam then swells
         * and fades and does not jump. A vehicle that is new here has its haze at once.
         *
         * @param thick whether rain, snow or smoke is in the air
         */
        void thicken(boolean thick) {
            float wanted = thick ? 1.0F : 0.0F;
            oldHaze = hazeKnown ? haze : wanted;
            haze = hazeKnown ? haze + Math.clamp(wanted - haze, -HAZE_STEP, HAZE_STEP) : wanted;
            hazeKnown = true;
        }

        /** Returns the haze in a frame, 0 to 1. */
        float haze(float partialTick) {
            return Mth.lerp(partialTick, oldHaze, haze);
        }
    }

    /**
     * Finds the vehicles that light the road: the player's own one first, then the nearest ones.
     *
     * @param cars every vehicle with its lights on; {@link Car#ranked} of each one is set
     * @param most how many get the light
     */
    static void rank(List<Car> cars, int most) {
        for (int i = 0; i < cars.size(); i++) {
            Car car = cars.get(i);
            car.hadIt = car.ranked;
            car.ranked = false;
        }
        for (int place = 0; place < Math.min(most, cars.size()); place++) {
            next(cars).ranked = true;
        }
    }

    /**
     * Finds the ranked vehicles that also have the real light, in the same way. With an order of
     * its own it is steady too when two ranked vehicles are about equally far.
     *
     * @param cars the vehicles after {@link #rank}; {@link Car#hasRealLight} of each one is set
     * @param most how many get the real light
     */
    static void rankRealLight(List<Car> cars, int most) {
        for (int i = 0; i < cars.size(); i++) {
            Car car = cars.get(i);
            car.hadIt = car.hasRealLight;
            car.hasRealLight = false;
        }
        for (int place = 0; place < most; place++) {
            Car first = null;
            for (int i = 0; i < cars.size(); i++) {
                Car car = cars.get(i);
                boolean isOpen = car.ranked && !car.hasRealLight;
                if (isOpen && (first == null || car.comesBefore(first))) {
                    first = car;
                }
            }
            if (first == null) {
                return;
            }
            first.hasRealLight = true;
        }
    }

    /** Returns the first vehicle in the ranking that has no place yet. */
    private static Car next(List<Car> cars) {
        Car first = null;
        for (int i = 0; i < cars.size(); i++) {
            Car car = cars.get(i);
            if (!car.ranked && (first == null || car.comesBefore(first))) {
                first = car;
            }
        }
        return first;
    }

    /**
     * Returns the block light level of a cell.
     *
     * @param cell the cell, 0 for the nearest one
     * @param softLight whether the soft light lies on the road too
     */
    static int level(int cell, boolean softLight) {
        return softLight ? LEVELS_UNDER_SOFT_LIGHT[cell] : LEVELS[cell];
    }

    /**
     * Returns the way that light has to go from one block to another through free air. It loses one
     * level for each block of it.
     *
     * @param place a block
     * @param other the other block, as {@link BlockPos#asLong} gives it
     */
    static int blocksBetween(BlockPos place, long other) {
        return Math.abs(place.getX() - BlockPos.getX(other))
                + Math.abs(place.getY() - BlockPos.getY(other))
                + Math.abs(place.getZ() - BlockPos.getZ(other));
    }

    /**
     * Finds the lowest place of a cell, at the height of the lamps. The cell stands in the middle
     * of the light and moves in steps of two blocks: along the axis of the world to which the
     * vehicle points most it only takes every second block. So it stays where it is while the
     * vehicle drives on by less than that. All cells of a vehicle move in the same tick, for each
     * move makes the game build the land around the light anew: the farther ones stand a number of
     * whole blocks from the nearest one.
     *
     * @param car the vehicle
     * @param cell the cell, 0 for the nearest one
     * @param out takes the block place
     */
    static void place(Car car, int cell, BlockPos.MutableBlockPos out) {
        double yaw = Math.toRadians(car.yaw);
        double east = -Math.sin(yaw);
        double south = Math.cos(yaw);
        double nearest = car.lamp.forward() + BLOCKS_AHEAD[0];
        double further = BLOCKS_AHEAD[cell] - BLOCKS_AHEAD[0];
        double x = car.x + east * nearest;
        double z = car.z + south * nearest;
        if (Math.abs(south) >= Math.abs(east)) {
            double middle = middleOfStep(z) + Math.round(south * further);
            x += (middle - z) * east / south;
            z = middle;
        } else {
            double middle = middleOfStep(x) + Math.round(east * further);
            z += (middle - x) * south / east;
            x = middle;
        }
        out.set(Mth.floor(x), Mth.floor(car.y + car.lamp.up()), Mth.floor(z));
    }

    /**
     * Returns the point between the two headlights of a vehicle. It goes up with the nose: on a
     * steep way up it would else be inside the hill, and the vehicle would see none of its cells.
     */
    static Vec3 lamps(Car car) {
        double cos = Math.cos(car.pitch);
        double sin = Math.sin(car.pitch);
        double ahead = car.lamp.forward() * cos - car.lamp.up() * sin;
        return new Vec3(
                car.x + VehicleSpec.offsetX(ahead, 0.0, car.yaw),
                car.y + car.lamp.up() * cos + car.lamp.forward() * sin,
                car.z + VehicleSpec.offsetZ(ahead, 0.0, car.yaw));
    }

    private static double middleOfStep(double place) {
        return STEP * Math.floor(place / STEP) + STEP / 2.0;
    }
}
