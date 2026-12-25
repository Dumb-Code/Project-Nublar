package net.dumbcode.projectnublar.client.vehicle;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.dumbcode.projectnublar.entity.vehicle.VehicleDeck;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.network.c2s.DeckPlacePayload;
import net.dumbcode.projectnublar.platform.Services;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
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

    /** Others see him move on the vehicle from this way on, in blocks. */
    private static final double TELLS_FROM_BLOCKS = 0.02;

    /** While he stands still his client tells his place once in this many ticks. */
    private static final int TELLS_AGAIN_TICKS = 20;

    /** The part of the way by which his picture goes to the drawn deck in each tick. */
    private static final double SHIFT_SHARE = 0.5;

    /** A shift that is smaller than this, in blocks, is over. */
    private static final double NO_SHIFT_BLOCKS = 1.0E-3;

    /** What the server knows: the vehicle under him, or none, and his place on it. */
    private static int toldVehicle = NONE;

    private static Vec3 toldPlace = Vec3.ZERO;
    private static int ticksSinceTold;

    /** How far the drawn deck is off the solid one under him, now and one tick ago. */
    private static Vec3 shift = Vec3.ZERO;

    private static Vec3 oldShift = Vec3.ZERO;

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

        VehicleEntity vehicle =
                level != null && level.getEntity(carriedBy) instanceof VehicleEntity found
                        ? found
                        : null;
        if (player == null) {
            toldVehicle = NONE;
        } else {
            tell(player, vehicle);
        }
        followDrawnDeck(player, vehicle);
        DeckPlaces.tick(level);
    }

    /** Tells the server where he is on the vehicle, so that others see him there. */
    private static void tell(LocalPlayer player, @Nullable VehicleEntity vehicle) {
        ticksSinceTold++;
        if (toldVehicle != NONE && (vehicle == null || vehicle.getId() != toldVehicle)) {
            Services.NETWORK.sendToServer(
                    new DeckPlacePayload(toldVehicle, false, 0.0F, 0.0F, 0.0F));
            toldVehicle = NONE;
        }
        if (vehicle == null) {
            return;
        }
        Vec3 place = placeOn(vehicle, player);
        if (toldVehicle == NONE
                || ticksSinceTold >= TELLS_AGAIN_TICKS
                || !place.closerThan(toldPlace, TELLS_FROM_BLOCKS)) {
            Services.NETWORK.sendToServer(
                    new DeckPlacePayload(
                            vehicle.getId(),
                            true,
                            (float) place.x,
                            (float) place.z,
                            (float) place.y));
            toldVehicle = vehicle.getId();
            toldPlace = place;
            ticksSinceTold = 0;
        }
    }

    /** Returns his place on the solid body: blocks ahead (x), up (y) and to the left (z). */
    private static Vec3 placeOn(VehicleEntity vehicle, LocalPlayer player) {
        Vec3 way = player.position().subtract(vehicle.position());
        float yaw = vehicle.getYRot();
        return new Vec3(
                VehicleSpec.forwardOf(way.x, way.z, yaw),
                way.y,
                VehicleSpec.leftOf(way.x, way.z, yaw));
    }

    /**
     * Finds how far the drawn deck is off the solid one. The solid one is always level, so on a
     * slope his picture and his eyes go down, or up, to the deck that he sees.
     */
    private static void followDrawnDeck(
            @Nullable LocalPlayer player, @Nullable VehicleEntity vehicle) {
        oldShift = shift;
        Vec3 wanted = Vec3.ZERO;
        if (player != null && vehicle != null) {
            Vec3 place = placeOn(vehicle, player);
            wanted =
                    RiderPose.seatShift(
                            VehicleClientState.of(vehicle).body.seatPose(),
                            place.x,
                            place.z,
                            place.y,
                            vehicle.getYRot());
        }
        shift =
                wanted.equals(Vec3.ZERO) && shift.lengthSqr() < NO_SHIFT_BLOCKS * NO_SHIFT_BLOCKS
                        ? Vec3.ZERO
                        : shift.lerp(wanted, SHIFT_SHARE);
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

    /**
     * Returns how far the picture of the local player is off his place, because the deck under him
     * is drawn with the tilt of the ground.
     *
     * @param partialTick the part of the running tick, 0 to 1
     */
    static Vec3 shift(float partialTick) {
        return oldShift.lerp(shift, partialTick);
    }

    /**
     * Returns how far the eyes of the local player go up with the drawn deck, in blocks; below 0
     * they go down.
     *
     * @param viewer the entity through whose eyes the camera looks
     * @param partialTick the part of the running tick, 0 to 1
     * @return the blocks to add to the height of the camera; 0 for everybody else
     */
    public static double viewUp(@Nullable Entity viewer, float partialTick) {
        return viewer != null && viewer == Minecraft.getInstance().player
                ? shift(partialTick).y
                : 0.0;
    }
}
