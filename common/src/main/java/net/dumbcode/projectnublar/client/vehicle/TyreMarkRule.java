package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.GroundKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleParticleOptions.Tread;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Which wheels of a vehicle leave marks on the ground, and how a mark is cut into pieces. A
 * particle is always a square, so a mark is a row of squares as wide as the tyre. One print of the
 * Jeep's tread is two squares long, each with half of the picture; one of the truck's is a square.
 */
final class TyreMarkRule {
    private static final int REAR_WHEELS_MARK =
            CarModel.DRIFT_LEFT | CarModel.DRIFT_RIGHT | CarModel.BURNOUT | CarModel.WHEELS_LOCKED;

    /** A mark lies this far above the ground, in blocks. */
    static final double HEIGHT = 0.013;

    /** A mark on sand or mud has the colour of its block on a map, with this share of its light. */
    private static final float LOOSE_LIGHT = 0.6F;

    /** The same on mud, which is much lighter on a map than its picture is. */
    private static final float MUD_LIGHT = 0.43F;

    private TyreMarkRule() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether a wheel of a car marks the ground now, if the ground takes marks.
     *
     * @param flags the state bits of the car
     * @param rearWheel whether it is a wheel that does not steer
     */
    static boolean marks(int flags, boolean rearWheel) {
        if ((flags & CarModel.AIR) != 0) {
            return false;
        }
        return (flags & CarModel.HARD_BRAKE) != 0 || (rearWheel && (flags & REAR_WHEELS_MARK) != 0);
    }

    /** Returns whether tyres leave marks on a kind of ground. */
    static boolean takesMarks(GroundKind ground) {
        return ground != GroundKind.ICE;
    }

    /**
     * Returns whether a tyre presses its mark into the ground: then the mark has the colour of the
     * ground, and elsewhere it is the black of the tyre.
     */
    static boolean isLoose(GroundKind ground) {
        return switch (ground) {
            case SAND, MUD -> true;
            case ROAD, GRASS, DIRT, ICE -> false;
        };
    }

    /**
     * Returns the colour of a mark on a block of sand, snow or mud: that of the block, but darker.
     *
     * @param state the block
     * @param blocks the blocks of the level
     * @param pos where the block is
     */
    static int looseColour(BlockState state, BlockGetter blocks, BlockPos pos) {
        float light = state.is(BlockTags.MUD) ? MUD_LIGHT : LOOSE_LIGHT;
        return ARGB.scaleRGB(state.getMapColor(blocks, pos).col, light);
    }

    /**
     * Returns the height in the world on which a mark lies on a block. A car sinks into snow and
     * mud, so there the block that a player sees is higher than the one that carries the wheel.
     *
     * @param state the block at the place
     * @param blocks the blocks of the level
     * @param pos where the block is
     * @param x the middle of the mark
     * @param z the middle of the mark
     * @return minus infinity when the block has nothing there
     */
    static double top(BlockState state, BlockGetter blocks, BlockPos pos, double x, double z) {
        VoxelShape shape =
                isLoose(GroundKind.of(state))
                        ? state.getShape(blocks, pos)
                        : state.getCollisionShape(blocks, pos);
        return pos.getY() + shape.max(Direction.Axis.Y, z - pos.getZ(), x - pos.getX());
    }

    /** Returns the tread of a kind of vehicle. */
    static Tread tread(VehicleKind kind) {
        return switch (kind) {
            case JEEP -> Tread.JEEP;
            case TRUCK -> Tread.TRUCK;
        };
    }

    /** Returns the side of one square of a mark, in blocks: the width of the tyre. */
    static double width(Tread tread) {
        return spec(tread).tyreWidth();
    }

    /** Returns how many squares show one print of a tread. */
    static int squaresPerPrint(Tread tread) {
        VehicleSpec spec = spec(tread);
        return Math.max(1, (int) Math.round(spec.treadLength() / spec.tyreWidth()));
    }

    /**
     * Returns the way from one square of a mark to the next one, in blocks. On the Jeep it is a
     * hair shorter than a square, so the mark has no gaps.
     */
    static double step(Tread tread) {
        return spec(tread).treadLength() / squaresPerPrint(tread);
    }

    private static VehicleSpec spec(Tread tread) {
        return switch (tread) {
            case JEEP -> VehicleSpec.JEEP;
            case TRUCK -> VehicleSpec.TRUCK;
        };
    }

    /**
     * The room for the squares of all vehicles. The newest squares have it, and an older one goes
     * when so many newer ones lie on the ground. So no new square is left out, however many
     * vehicles brake together and whichever of them the game asks first, and with room for all of
     * them each square shows for its whole time.
     *
     * <p>It counts squares and no ticks, so a change of the world needs no care: the squares there
     * have only newer ones of that world.
     */
    static final class Room {
        /** Below this share of the room the newer squares take nothing from an old one. */
        private static final double FREE_SHARE = 0.5;

        private final int squares;

        /** The squares that were laid so far. */
        private long laid;

        /**
         * Makes the room.
         *
         * @param squares the most squares that may lie on the ground at the end of a tick
         */
        Room(int squares) {
            this.squares = squares;
        }

        /** Counts a new square and returns its number. */
        long add() {
            return ++laid;
        }

        /**
         * Returns how far newer squares push one out: 0 while there is room enough, then more with
         * each new one, and 1 when it has to go.
         *
         * @param number the number of the square, from {@link #add}
         */
        float pushedOut(long number) {
            double newer = (double) (laid - number) / squares;
            return (float) Math.clamp((newer - FREE_SHARE) / (1.0 - FREE_SHARE), 0.0, 1.0);
        }
    }

    /**
     * The mark of one wheel. It lays a square as soon as the wheel has left it, so the mark ends at
     * most one square behind the wheel, under the car. The print goes on from square to square and
     * from mark to mark.
     */
    static final class Trail {
        /**
         * A mark that runs ends at most one square behind its wheel. When the end is farther away
         * than so many squares, the car was set to another place.
         */
        private static final double MOST_SQUARES_BEHIND = 2.0;

        /** Whether the wheel marks the ground now. */
        private boolean runs;

        /** Where the last square ends. */
        private double endX;

        private double endZ;

        /** The next square of the print, from 0. */
        private int square;

        // The square that next() has laid.
        private double middleX;
        private double middleZ;
        private float yaw;
        private float printStart;
        private float printEnd;
        private double left;

        /**
         * Begins a mark. A mark that runs goes on, but not when the car was set to another place
         * since the last tick: then a new mark begins there.
         *
         * @param tread the tread of the tyre
         * @param x the place of the wheel at the begin of the tick
         * @param z the place of the wheel at the begin of the tick
         */
        void start(Tread tread, double x, double z) {
            if (!runs || Math.hypot(x - endX, z - endZ) > MOST_SQUARES_BEHIND * step(tread)) {
                runs = true;
                endX = x;
                endZ = z;
            }
        }

        /** Ends the mark. */
        void stop() {
            runs = false;
        }

        /**
         * Lays the next square on the way to where the wheel is now.
         *
         * @param tread the tread of the tyre
         * @param x the place of the wheel on the ground
         * @param z the place of the wheel on the ground
         * @return false when the wheel has not left the next square yet
         */
        boolean next(Tread tread, double x, double z) {
            double wayX = x - endX;
            double wayZ = z - endZ;
            double way = Math.sqrt(wayX * wayX + wayZ * wayZ);
            double step = step(tread);
            if (way < step) {
                return false;
            }
            double stepX = wayX / way * step;
            double stepZ = wayZ / way * step;
            middleX = endX + stepX / 2.0;
            middleZ = endZ + stepZ / 2.0;
            yaw = (float) Math.toDegrees(Math.atan2(-wayX, wayZ));
            endX += stepX;
            endZ += stepZ;
            left = way - step;

            int squares = squaresPerPrint(tread);
            printStart = (float) square / squares;
            printEnd = (float) (square + 1) / squares;
            square = (square + 1) % squares;
            return true;
        }

        /** Returns the middle of the square. */
        double middleX() {
            return middleX;
        }

        /** Returns the middle of the square. */
        double middleZ() {
            return middleZ;
        }

        /** Returns the way of the wheel over the square, in degrees as an entity's yaw. */
        float yaw() {
            return yaw;
        }

        /** Returns where the square begins on the print, 0 to 1. */
        float printStart() {
            return printStart;
        }

        /** Returns where the square ends on the print, 0 to 1. */
        float printEnd() {
            return printEnd;
        }

        /** Returns how far the wheel is past the square now, in blocks. */
        double left() {
            return left;
        }
    }
}
