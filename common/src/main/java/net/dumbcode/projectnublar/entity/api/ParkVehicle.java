package net.dumbcode.projectnublar.entity.api;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A vehicle that players drive through the park: what the rest of the mod may ask it. Code outside
 * the vehicle package names this interface only, never a vehicle class. {@code player.getVehicle()
 * instanceof ParkVehicle} finds the vehicle of a player, and a search with {@code entity -> entity
 * instanceof ParkVehicle} finds the vehicles near a place.
 */
public interface ParkVehicle {

    /**
     * Returns whether the engine runs: a player sits behind the wheel, and no deep water has
     * stopped it.
     */
    boolean isEngineOn();

    /**
     * Returns whether a closed roof is over the riders, which keeps bites and punches from them:
     * the Jeep with its soft top, or the truck with its cab on.
     */
    boolean coversRiders();

    /** Returns the player behind the wheel, or null. */
    @Nullable
    Player driver();

    /** Returns the top speed on a road that the server's config gives this vehicle. */
    double topSpeedBlocksPerSecond();

    /**
     * Shoves a vehicle that has no driver, as a ram does. A wall stops it, and one that stands in
     * water three blocks deep does not move. Server side.
     *
     * @param push the way of the shove, in blocks
     */
    void jolt(Vec3 push);
}
