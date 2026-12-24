package net.dumbcode.projectnublar.entity.vehicle;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps a vehicle at the same place for everybody who sees it.
 *
 * <p>Vanilla's small move packets round the place, and the yaw by up to 1.4 degrees: 0.2 block at
 * the tail of a truck. The body of a vehicle is solid on both sides, so a player who walks against
 * a parked one that his client has a little further in would be set back again and again. While the
 * pose changes, the tracker therefore sends it exactly, as it does for a happy ghast that somebody
 * stands on. A parked vehicle costs no packet.
 *
 * <p>The tracker sends before the entities tick. So what is set here holds for the packet of the
 * next tick, and the last change of a pose always goes out exactly.
 *
 * <p>One per vehicle, on the server. Game thread only.
 */
final class VehicleExactPose {
    /** The pose at the end of the last tick; null before the first one. */
    private @Nullable Vec3 place;

    private float yaw;
    private float pitch;
    private boolean newWatcher;

    /** Somebody new sees the vehicle. The packet that adds it has a rounded yaw. */
    void watched() {
        newWatcher = true;
    }

    /** Says for the next packet whether it must be exact. Called at the end of each server tick. */
    void tick(VehicleEntity vehicle) {
        Vec3 now = vehicle.position();
        boolean moved =
                !now.equals(place) || yaw != vehicle.getYRot() || pitch != vehicle.getXRot();
        vehicle.setRequiresPrecisePosition(moved || newWatcher);
        newWatcher = false;
        place = now;
        yaw = vehicle.getYRot();
        pitch = vehicle.getXRot();
    }
}
