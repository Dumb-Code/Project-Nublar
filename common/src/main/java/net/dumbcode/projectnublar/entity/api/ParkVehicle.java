package net.dumbcode.projectnublar.entity.api;

import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A vehicle that players drive through the park: what the rest of the mod may ask it. Code outside
 * the vehicle package names this interface only, never a vehicle class. {@code player.getVehicle()
 * instanceof ParkVehicle} finds the vehicle of a player, and a search with {@code entity -> entity
 * instanceof ParkVehicle} finds the vehicles near a place.
 */
public interface ParkVehicle {
    /** No solid box of a vehicle reaches farther than this from its place, in blocks. */
    double REACH_BLOCKS = 12;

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

    /**
     * Returns whether the vehicle stands still, with somebody in it or not. One that falls does
     * not, and neither does one that is fixed on a truck that rolls. Server side.
     */
    boolean isStanding();

    /**
     * Returns whether no animal can push it now: somebody sits in it, deep water has stalled it, or
     * it is fixed on another vehicle.
     */
    boolean isFixed();

    /** Returns the solid boxes of its body, where they are now. An animal can stand on each. */
    List<AABB> solidBoxes();

    /**
     * Returns whether an animal can step up onto the body. A heavy one cannot: where the body is as
     * low as its step, it is not solid for it, and the animal walks on and pushes it ahead.
     */
    boolean takesStepOf(LivingEntity animal);

    /**
     * Returns whether a heavy animal that walks against the vehicle pushes it out of its way
     * (D1161), as a Tyrannosaurus does with a Jeep.
     */
    boolean givesWayTo(LivingEntity animal);
}
