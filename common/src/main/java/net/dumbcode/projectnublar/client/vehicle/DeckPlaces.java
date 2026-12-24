package net.dumbcode.projectnublar.client.vehicle;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.network.s2c.DeckRiderPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Draws the players who ride on top of a vehicle where they are: on its deck or roof, also while it
 * tilts on a slope. {@link DeckPlace} has the way of one of them; {@link DeckRide} moves the local
 * player himself. Client thread only.
 *
 * <p>Only the picture changes, and the box with which the game decides whether he is in view and
 * under the crosshair. The server has his real place, and a hit counts there.
 */
public final class DeckPlaces {
    /** The players whom this client sees on top of a vehicle, by their entity ids. */
    private static final Int2ObjectMap<DeckPlace> PLACES = new Int2ObjectOpenHashMap<>();

    private DeckPlaces() {
        throw new AssertionError("No instances");
    }

    /**
     * Takes the word of the server about another player.
     *
     * @param word his place on a vehicle, or that he has left it
     */
    static void take(DeckRiderPayload word) {
        DeckPlace place = PLACES.get(word.playerId());
        if (place == null) {
            if (!word.rides()) {
                return;
            }
            place = new DeckPlace();
            PLACES.put(word.playerId(), place);
        }
        place.tell(word.vehicleId(), word.rides(), word.forward(), word.left(), word.up());
    }

    /**
     * Moves every one of them on. Runs at the end of each client tick, after every entity.
     *
     * @param level the level of the client, or null when it is in none
     */
    static void tick(@Nullable ClientLevel level) {
        if (level == null) {
            PLACES.clear();
        }
        if (PLACES.isEmpty()) {
            return;
        }
        ObjectIterator<Int2ObjectMap.Entry<DeckPlace>> places =
                PLACES.int2ObjectEntrySet().iterator();
        while (places.hasNext()) {
            Int2ObjectMap.Entry<DeckPlace> entry = places.next();
            Entity rider = level.getEntity(entry.getIntKey());
            if (!(rider instanceof Player player)
                    || player == Minecraft.getInstance().player
                    || player.isPassenger()) {
                // He is out of sight, or sits on a seat now.
                places.remove();
            } else if (!move(level, player, entry.getValue())) {
                // Back to his own box.
                player.setPos(player.position());
                places.remove();
            }
        }
    }

    private static boolean move(ClientLevel level, Player player, DeckPlace place) {
        Vec3 before = place.drawn();
        if (place.rides() && level.getEntity(place.vehicleId()) instanceof VehicleEntity vehicle) {
            if (before == null) {
                before = new Vec3(player.xo, player.yo, player.zo);
                place.startLegs(player.walkAnimation.position(), player.walkAnimation.speed());
            }
            place.ride(before, on(vehicle));
        } else if (!place.leave(player.position())) {
            return false;
        }
        Vec3 now = place.drawn();
        if (now != null) {
            // The game leaves out whoever has his box out of view: at full speed his real place is
            // behind the camera of the driver's outside view.
            player.setBoundingBox(
                    boxAt(player, before == null ? now : before).minmax(boxAt(player, now)));
        }
        return true;
    }

    private static AABB boxAt(Player player, Vec3 place) {
        return player.getDimensions(player.getPose()).makeBoundingBox(place);
    }

    private static DeckPlace.Finder on(VehicleEntity vehicle) {
        return (forward, left, up, partialTick) -> find(vehicle, forward, left, up, partialTick);
    }

    /**
     * Returns where a point on a vehicle is drawn. The solid body is always level; the drawn one
     * goes with the ground and its springs.
     */
    private static Vec3 find(
            VehicleEntity vehicle, double forward, double left, double up, float partialTick) {
        float yaw = vehicle.getYRot(partialTick);
        BodyMotion.Pose pose = VehicleClientState.of(vehicle).body.pose(partialTick);
        return vehicle.getPosition(partialTick)
                .add(
                        VehicleSpec.offsetX(forward, left, yaw),
                        up,
                        VehicleSpec.offsetZ(forward, left, yaw))
                .add(RiderPose.seatShift(pose, forward, left, up, yaw));
    }

    /**
     * Puts the picture of a player onto the vehicle on which he rides. Called for each player who
     * sits on no seat, when the rest of his state is filled. Everybody else stays as he is.
     *
     * @param avatar the player
     * @param state his render state
     * @param partialTick the part of the running tick, 0 to 1
     */
    public static void draw(Avatar avatar, AvatarRenderState state, float partialTick) {
        if (avatar == Minecraft.getInstance().player) {
            Vec3 shift = DeckRide.shift(partialTick);
            state.x += shift.x;
            state.y += shift.y;
            state.z += shift.z;
            return;
        }
        DeckPlace place = PLACES.isEmpty() ? null : PLACES.get(avatar.getId());
        if (place == null || place.drawn() == null) {
            return;
        }
        Vec3 at = place.at(partialTick, finderOf(avatar, place));
        state.x = at.x;
        state.y = at.y;
        state.z = at.z;
        if (place.isOnBoard()) {
            // The game takes the way of the vehicle for his own and lets him run.
            state.walkAnimationPos = place.legSwing(partialTick);
            state.walkAnimationSpeed = place.legSpeed(partialTick);
        }
    }

    private static DeckPlace.Finder finderOf(Avatar avatar, DeckPlace place) {
        if (place.isOnBoard()
                && avatar.level().getEntity(place.vehicleId()) instanceof VehicleEntity vehicle) {
            return on(vehicle);
        }
        // The vehicle has gone since the last tick: he stays where he was drawn until the next one.
        Vec3 drawn = place.drawn();
        return (forward, left, up, partialTick) -> drawn == null ? avatar.position() : drawn;
    }
}
