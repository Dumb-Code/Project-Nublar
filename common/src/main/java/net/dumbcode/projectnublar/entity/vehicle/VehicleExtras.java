package net.dumbcode.projectnublar.entity.vehicle;

import java.util.UUID;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.JukeboxSong;
import org.jetbrains.annotations.Nullable;

/** The extras of a vehicle: the winch, the car radio and the soft top key. */
public final class VehicleExtras {
    /** The variation with the canvas roof closed. */
    private static final int SOFT_TOP = 2;

    /** The variation with no roof and no roll bar. */
    private static final int OPEN = 3;

    /** The server looks for an anchor, or for room for the roof, at most once in these ticks. */
    private static final int TICKS_BETWEEN_ACTIONS = 2;

    private VehicleExtras() {
        throw new AssertionError("No instances");
    }

    /**
     * Runs the winch and the radio. Server side, once per tick.
     *
     * @param vehicle the vehicle
     */
    public static void tick(VehicleEntity vehicle) {
        VehicleWinch.tick(vehicle);
        VehicleRadio.tick(vehicle);
    }

    /**
     * Stops the music and lets the hook go. A portal to another level makes a new vehicle, which
     * has neither of them on.
     *
     * @param vehicle the vehicle, at its new place
     */
    static void wentThroughPortal(VehicleEntity vehicle) {
        VehicleRadio.stop(vehicle);
        VehicleWinch.letGo(vehicle);
    }

    /**
     * Acts on the soft top key or the winch key of a rider. {@link VehicleHooks} has checked that
     * he may do it.
     *
     * @param vehicle the vehicle that he rides
     * @param player the rider; behind the wheel for the winch
     * @param action {@code VehicleActionPayload.ROOF} or {@code VehicleActionPayload.WINCH}
     */
    public static void action(VehicleEntity vehicle, Player player, int action) {
        int seat = vehicle.seatOf(player);
        if (seat < 0) {
            return;
        }
        long[] next =
                action == VehicleActionPayload.WINCH
                        ? vehicle.extras.nextWinchKey
                        : vehicle.extras.nextRoofKey;
        long now = vehicle.level().getGameTime();
        if (now < next[seat]) {
            return;
        }
        next[seat] = now + TICKS_BETWEEN_ACTIONS;
        if (action == VehicleActionPayload.WINCH) {
            VehicleWinch.useKey(vehicle);
        } else if (action == VehicleActionPayload.ROOF) {
            moveRoof(vehicle, player);
        }
    }

    /**
     * Closes the canvas roof of a Jeep, or opens it to the form that it had before. Without room
     * for the closed roof it stays open.
     */
    private static void moveRoof(VehicleEntity vehicle, Player player) {
        if (vehicle.kind() != VehicleKind.JEEP) {
            return;
        }
        int now = vehicle.variation();
        int next = now == SOFT_TOP ? openForm(vehicle.openVariation) : SOFT_TOP;
        if (!VehicleBuild.hasRoomFor(vehicle, next, vehicle.parts())) {
            VehicleBuild.tellNoRoom(player);
            return;
        }
        if (next == SOFT_TOP) {
            vehicle.openVariation = now;
        }
        vehicle.setVariation(next);
    }

    private static int openForm(int saved) {
        return saved == VehicleEntity.FIRST_VARIATION ? saved : OPEN;
    }

    /** What the extras keep for one vehicle, in the field {@code extras} of the vehicle. */
    static final class State {
        /** The driver who set the hook of the winch; null while it hangs on the car. */
        @Nullable UUID hookedBy;

        /** The song that the radio plays, or null. */
        @Nullable JukeboxSong song;

        /** The ticks since that song began. */
        long songTicks;

        /**
         * Per seat: the game time from which the server listens to the next press of a key. So no
         * rider can keep a key from another one.
         */
        private final long[] nextWinchKey = new long[VehicleEntity.MOST_SEATS];

        private final long[] nextRoofKey = new long[VehicleEntity.MOST_SEATS];
    }
}
