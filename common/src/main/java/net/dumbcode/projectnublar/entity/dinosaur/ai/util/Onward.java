package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.dumbcode.projectnublar.entity.dinosaur.ProbeGrid;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * Where a body will be: along its path and up to its goal, or straight on for one with no path. So
 * an animal sees in time that another one comes at it, and also that this one goes round it.
 *
 * <p>Nobody knows it farther than {@value #MOST_BLOCKS} blocks: there it counts as standing.
 */
final class Onward {
    private static final int MOST_BLOCKS = 12;

    /** One that stands. */
    static final Onward NOWHERE = new Onward(0);

    /** The way in blocks per tick. */
    private final double pace;

    /** Its places after 0, 1, 2 blocks and so on, from where it is now. */
    private final double[] placesX = new double[MOST_BLOCKS + 1];

    private final double[] placesZ = new double[MOST_BLOCKS + 1];

    private Onward(double pace) {
        this.pace = pace;
    }

    /**
     * Returns the way of a body that goes straight on.
     *
     * @param speedX its speed, in blocks per tick
     * @param speedZ its speed, in blocks per tick
     */
    static Onward straight(double speedX, double speedZ) {
        double pace = Mth.length(speedX, speedZ);
        if (pace == 0) {
            return NOWHERE;
        }
        Onward onward = new Onward(pace);
        for (int blocks = 1; blocks <= MOST_BLOCKS; blocks++) {
            onward.placesX[blocks] = blocks * speedX / pace;
            onward.placesZ[blocks] = blocks * speedZ / pace;
        }
        return onward;
    }

    /**
     * Returns the way of an animal along its path.
     *
     * @param path the path, which is not done
     * @param pace how fast it walks, in blocks per tick
     */
    static Onward along(Path path, Mob animal, double pace) {
        Onward onward = new Onward(pace);
        double x = 0;
        double z = 0;
        int blocks = 1;
        double left = 1;
        // Its next place can lie beside it already.
        int next = Math.min(path.getNextNodeIndex() + 1, path.getNodeCount() - 1);
        for (int i = next; i < path.getNodeCount() && blocks <= MOST_BLOCKS; i++) {
            Vec3 place = ProbeGrid.placeOnPath(path, i, animal);
            double wayX = place.x - animal.getX() - x;
            double wayZ = place.z - animal.getZ() - z;
            double way = Mth.length(wayX, wayZ);
            double gone = left;
            for (; gone <= way && blocks <= MOST_BLOCKS; gone++) {
                onward.placesX[blocks] = x + wayX * gone / way;
                onward.placesZ[blocks] = z + wayZ * gone / way;
                blocks++;
            }
            left = gone - way;
            x += wayX;
            z += wayZ;
        }
        for (; blocks <= MOST_BLOCKS; blocks++) {
            onward.placesX[blocks] = x;
            onward.placesZ[blocks] = z;
        }
        return onward;
    }

    /** Returns whether it stands. */
    boolean isStanding() {
        return this.pace == 0;
    }

    /** Returns how far it will have gone to the east after some ticks, in blocks. */
    double x(double ticks) {
        return this.placeAt(this.placesX, ticks);
    }

    /** Returns how far it will have gone to the south after some ticks, in blocks. */
    double z(double ticks) {
        return this.placeAt(this.placesZ, ticks);
    }

    private double placeAt(double[] places, double ticks) {
        double blocks = Math.min(this.pace * ticks, MOST_BLOCKS);
        int whole = Math.min((int) blocks, MOST_BLOCKS - 1);
        return Mth.lerp(blocks - whole, places[whole], places[whole + 1]);
    }
}
