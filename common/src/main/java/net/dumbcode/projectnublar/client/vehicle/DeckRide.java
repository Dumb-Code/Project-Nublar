package net.dumbcode.projectnublar.client.vehicle;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDeck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Carries the local player along while he stands, walks or jumps on a vehicle. {@link VehicleDeck}
 * does the carrying; this class finds the vehicle and calls it once per tick. Client thread only.
 */
public final class DeckRide {
    /** No entity has this id. */
    private static final int NONE = 0;

    /** A vehicle further off than this, in blocks, cannot be under the player. */
    private static final double NEAR_BLOCKS = 24.0;

    /** Vanilla adds this share of each step to the way that swings the view on foot. */
    private static final float VIEW_SWING_SHARE = 0.6F;

    /** The vehicles near the player that have ticked in this client tick, by their ids. */
    private static final IntList TICKED = new IntArrayList();

    /** The vehicle that carried the player in the last tick; only from there a jump counts. */
    private static int carriedBy = NONE;

    /** By how many degrees that vehicle turned him in the last tick. */
    private static float lastTurn;

    private DeckRide() {
        throw new AssertionError("No instances");
    }

    /**
     * Notes a vehicle that has just ticked. In a paused or frozen game none does, so nobody is
     * carried twice by the same move.
     *
     * @param vehicle the vehicle
     */
    static void seen(VehicleEntity vehicle) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null
                && Math.abs(player.getX() - vehicle.getX()) <= NEAR_BLOCKS
                && Math.abs(player.getZ() - vehicle.getZ()) <= NEAR_BLOCKS) {
            TICKED.add(vehicle.getId());
        }
    }

    /** Runs at the end of each client tick, after every entity has ticked. */
    public static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isPaused()) {
            return;
        }
        int before = carriedBy;
        carriedBy = NONE;
        lastTurn = 0.0F;
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        if (player != null && level != null) {
            for (int i = 0; i < TICKED.size() && carriedBy == NONE; i++) {
                int id = TICKED.getInt(i);
                if (level.getEntity(id) instanceof VehicleEntity vehicle
                        && carry(player, vehicle, id == before)) {
                    carriedBy = id;
                }
            }
        }
        TICKED.clear();
    }

    private static boolean carry(LocalPlayer player, VehicleEntity vehicle, boolean wasOn) {
        double x = player.getX();
        double z = player.getZ();
        boolean carried = VehicleDeck.carry(player, vehicle, wasOn);
        // Vanilla has counted the way as walked, and his view would swing as in a mad run.
        float way = Mth.length((float) (player.getX() - x), (float) (player.getZ() - z));
        player.avatarState().addWalkDistance(-way * VIEW_SWING_SHARE);
        if (carried) {
            lastTurn = Mth.wrapDegrees(vehicle.getYRot() - vehicle.yRotO);
            // His hand lags behind the mouse, but not behind the vehicle that he stands on.
            player.yBob += lastTurn;
            player.yBobO += lastTurn;
        }
        return carried;
    }

    /**
     * Returns by how many degrees the camera of the local player is behind his view while a vehicle
     * turns under him. On foot the game draws the view of the tick at once, and the vehicle between
     * its last place and the new one: without this the view would turn in steps.
     *
     * @param viewer the entity through whose eyes the camera looks
     * @param partialTick the part of the running tick, 0 to 1
     * @return the degrees to add to his yaw; 0 for everybody who does not ride along on a deck
     */
    public static float viewTurn(@Nullable Entity viewer, float partialTick) {
        return viewer != null && viewer == Minecraft.getInstance().player
                ? viewTurn(lastTurn, partialTick)
                : 0.0F;
    }

    /** As {@link #viewTurn(Entity, float)}, from the turn of the last tick. */
    static float viewTurn(float turn, float partialTick) {
        return (partialTick - 1.0F) * turn;
    }
}
