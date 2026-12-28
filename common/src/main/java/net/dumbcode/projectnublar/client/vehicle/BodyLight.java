package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

/**
 * The block light on the body of a vehicle and on its riders. The game lights a whole entity by the
 * one block at its eyes. The real light of the headlights ({@link HeadlightField}) comes from light
 * blocks that jump on while the car drives, so that block gets lighter and darker many times a
 * second, and the whole vehicle with it. Here a vehicle with this light keeps one brightness, and
 * the light of another car's headlights does not count for it.
 *
 * <p>Client render thread only. A question makes no object.
 */
public final class BodyLight {
    /** Whether every entity has the light that the game finds: see {@link #switchOffForTests}. */
    private static boolean isOff;

    private BodyLight() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the block light that an entity is drawn with: its own for all but a vehicle and its
     * riders.
     *
     * @param entity an entity of the client's level that is about to be drawn
     * @param probe the block at its eyes, in which the game has looked
     * @param found the block light that the game has found there, 0 to 15
     */
    public static int drawn(Entity entity, BlockPos probe, int found) {
        if (isOff) {
            return found;
        }
        if (entity instanceof VehicleEntity vehicle) {
            return drawn(
                    VehicleClientState.of(vehicle).bodyLight,
                    probe,
                    found,
                    HeadlightField.mostFromCells(probe),
                    HeadlightField.glow(vehicle));
        }
        return entity.getVehicle() instanceof VehicleEntity vehicle
                ? Math.max(found, HeadlightField.glow(vehicle))
                : found;
    }

    /**
     * Returns the block light that a vehicle is drawn with.
     *
     * @param held what the vehicle knows; it learns from this look
     * @param probe the block at its eyes
     * @param found the block light in it
     * @param mostFromCells the most that the cells can give to it, 0 when none is near
     * @param glow the light that the vehicle has at least, 0 while it has no real light
     */
    static int drawn(Held held, BlockPos probe, int found, int mostFromCells, int glow) {
        return Math.max(held.withoutCells(probe, found, mostFromCells), glow);
    }

    /**
     * Gives every entity the light that the game finds, so that a playtest scene can show what this
     * class changes.
     *
     * @param off whether the rule of this class is off
     */
    public static void switchOffForTests(boolean off) {
        isOff = off;
    }

    /**
     * What a vehicle knows about the light that is there without the cells of any headlight. The
     * game's light engine keeps only the brightest light of a block, so inside a beam nobody can
     * read the light of the world. But it cannot be brighter than what is found, and it changes by
     * one level at most from a free block to the next one.
     */
    static final class Held {
        private static final long NOWHERE = LightCells.Sight.NOWHERE;

        /** The block that {@link #light} belongs to, or {@link #NOWHERE} before the first look. */
        private long probe = NOWHERE;

        private int light;

        /**
         * Returns the light in the block of a vehicle without the cells, as far as the client can
         * know it. It is never darker than the world is there, unless somebody has changed the
         * world inside the beam.
         *
         * @param place the block at the eyes of the vehicle
         * @param found the block light in it
         * @param mostFromCells the most that the cells can give to it, 0 when none is near
         */
        int withoutCells(BlockPos place, int found, int mostFromCells) {
            boolean isFromCells = found <= mostFromCells;
            light =
                    isFromCells && probe != NOWHERE
                            ? Math.min(found, light + LightCells.blocksBetween(place, probe))
                            : found;
            probe = place.asLong();
            return light;
        }
    }
}
