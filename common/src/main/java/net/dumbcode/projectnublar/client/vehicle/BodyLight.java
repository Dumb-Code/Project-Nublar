package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;

/**
 * The block light on the body of a vehicle and on its riders. The game lights a whole entity by the
 * one block at its eyes. The real light of the headlights ({@link HeadlightField}) comes from light
 * blocks that jump on while the car drives, so that block gets lighter and darker many times a
 * second, and the whole vehicle with it. That can harm a player. Here a vehicle keeps one
 * brightness, whoever those headlights belong to:
 *
 * <ul>
 *   <li>With its own lights on it is always as bright as the brightest of those light blocks.
 *   <li>With its lights off it gets just as bright when it drives through the light of another
 *       vehicle, however slowly, and stays so for a second after that.
 *   <li>When it stands with its lights off, the headlights of another vehicle do not count for it.
 *   <li>Its riders, their hands and the items in them are as bright as the vehicle.
 * </ul>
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
            return HeadlightField.lightOnBody(vehicle, probe, found);
        }
        // The game draws a burning rider at full light.
        return entity.getVehicle() instanceof VehicleEntity vehicle && !entity.isOnFire()
                ? VehicleClientState.of(vehicle).bodyLight.onRider(found)
                : found;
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

    /** What one vehicle keeps from frame to frame. */
    static final class Held {
        /** So long the light of a beam stays on a vehicle that has left it or stands, in ticks. */
        private static final int BEAM_TICKS = 20;

        private static final long NOWHERE = LightCells.Sight.NOWHERE;

        /** The block of the last look, or {@link #NOWHERE} before the first one. */
        private long probe = NOWHERE;

        /**
         * The light in that block without the light blocks of any headlight, as far as the client
         * can know it. The game's light engine keeps only the brightest light of a block, so inside
         * a beam nobody can read the light of the world. But that is never brighter than what is
         * found, and it changes by one level at most from a free block to the next one. So this
         * value is never darker than the world, unless somebody changes the world inside the beam.
         */
        private int withoutCells;

        /** In this tick of the vehicle the light of the beam goes off it. */
        private int beamEnd = Integer.MIN_VALUE;

        private int drawn;

        /**
         * Returns the light that the vehicle is drawn with, and keeps it for its riders.
         *
         * @param field the headlights
         * @param vehicleId the entity id of the vehicle
         * @param tick the ticks that the vehicle has lived
         * @param way how far it moves in this tick, in blocks
         * @param place the block at its eyes
         * @param found the block light in it
         */
        int onBody(
                HeadlightField field,
                int vehicleId,
                int tick,
                double way,
                BlockPos place,
                int found) {
            // Behind a wall nothing is found, however near the light blocks are.
            boolean isFromCells = found > 0 && found <= field.strongestAt(place);
            int blocks = probe == NOWHERE ? 0 : LightCells.blocksBetween(place, probe);
            withoutCells =
                    isFromCells && probe != NOWHERE
                            ? Math.min(found, withoutCells + blocks)
                            : found;
            probe = place.asLong();

            boolean hasLights = field.hasLights(vehicleId);
            // A slow vehicle needs more than a second for a block. It has to keep the light too.
            boolean drives = blocks > 0 || way > 0.0 && tick < beamEnd;
            if (isFromCells && drives && !hasLights) {
                beamEnd = tick + BEAM_TICKS;
            }
            drawn =
                    hasLights || tick < beamEnd
                            ? Math.max(withoutCells, field.glow())
                            : withoutCells;
            return drawn;
        }

        /**
         * Returns the light that a rider is drawn with: that of the vehicle.
         *
         * @param found the block light at his own eyes; it counts until the vehicle is drawn
         */
        int onRider(int found) {
            return probe == NOWHERE ? found : drawn;
        }
    }
}
