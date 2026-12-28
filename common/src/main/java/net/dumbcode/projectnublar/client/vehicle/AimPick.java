package net.dumbcode.projectnublar.client.vehicle;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.dumbcode.projectnublar.entity.vehicle.VehicleAim;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.HitResult;

/**
 * The crosshair of the local player on a vehicle: it meets the drawn body on a slope and the lower
 * half of a wheel too ({@link VehicleAim}). With no vehicle near it does nothing. Client thread
 * only.
 */
public final class AimPick {
    /** The vehicles that the player may reach, by their ids, from the last tick that had one. */
    private static final IntList NEAR = new IntArrayList();

    private static final VehicleAim AIM = new VehicleAim();

    /** He and the vehicle come this much nearer at most until the vehicle ticks again. */
    private static final double STEP_BLOCKS = 1.0;

    /**
     * Whether {@link #NEAR} is from an earlier client tick. The next vehicle that ticks empties it
     * then. In a paused game none does, and in a frozen one only a vehicle with a player on it.
     */
    private static boolean isOld;

    private AimPick() {
        throw new AssertionError("No instances");
    }

    /**
     * Notes a vehicle that has just ticked.
     *
     * @param vehicle the vehicle
     */
    static void seen(VehicleEntity vehicle) {
        if (isOld) {
            isOld = false;
            NEAR.clear();
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && mayReach(player, vehicle)) {
            NEAR.add(vehicle.getId());
        }
    }

    /** Returns whether some part of a vehicle may be in reach, on any slope: a cheap test. */
    private static boolean mayReach(LocalPlayer player, VehicleEntity vehicle) {
        return VehicleBones.cullingBox(
                        vehicle.spec(),
                        vehicle.variation(),
                        vehicle.getX(),
                        vehicle.getY(),
                        vehicle.getZ())
                .inflate(player.entityInteractionRange() + STEP_BLOCKS)
                .contains(player.getEyePosition());
    }

    /** Runs at the end of each client tick, after every entity has ticked. */
    static void tick() {
        isOld = true;
    }

    /**
     * Returns what is under the crosshair. The game asks this once per frame and once per tick.
     *
     * @param vanilla what the game has found
     * @param camera whose eyes the player looks through; only his own ones click
     * @param partialTick the part of the tick that has passed
     */
    public static HitResult correct(HitResult vanilla, Entity camera, float partialTick) {
        return !NEAR.isEmpty() && camera instanceof LocalPlayer player
                ? AIM.correct(vanilla, player, partialTick, NEAR)
                : vanilla;
    }

    /**
     * Returns whether a click on what is under the crosshair goes to the server although the box of
     * the entity is out of reach. On a slope the box of a section can stand blocks above the drawn
     * place that he aims at, and it was that place that had to be within his reach. {@link
     * VehicleAim#correct} names no section whose click the server would drop.
     *
     * @param aimed the entity under the crosshair
     */
    public static boolean isInReach(Entity aimed) {
        return aimed instanceof VehicleSectionEntity;
    }
}
