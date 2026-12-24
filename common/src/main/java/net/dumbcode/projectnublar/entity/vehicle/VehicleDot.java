package net.dumbcode.projectnublar.entity.vehicle;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.waypoints.Waypoint;
import org.jetbrains.annotations.Nullable;

/**
 * The dot of one parked vehicle on the locator bar of the player who got out of it last. Nobody
 * else gets it. It has the colour of the body.
 *
 * <p>The vehicle asks once per tick who should see the dot now and tells the client only what has
 * changed. So the dot also comes back when its owner joins, returns from another dimension or walks
 * near enough that the vehicle loads. A vehicle far from every player does not tick, so an owner
 * who leaves its level loses the dot at once ({@link #playerLeaves}). Server thread only.
 */
final class VehicleDot {
    private static final int WHITE = 0xFF_FFFF;

    private static final EntityTypeTest<Entity, VehicleEntity> VEHICLES =
            EntityTypeTest.forClass(VehicleEntity.class);

    /** The player whose client shows the dot now, or null. */
    private @Nullable ServerPlayer shownTo;

    private BlockPos place = BlockPos.ZERO;
    private int colour;

    /** Shows, moves or hides the dot. */
    void tick(VehicleEntity vehicle, ServerLevel level) {
        ServerPlayer owner = ownerWhoSeesIt(vehicle, level);
        if (owner != shownTo) {
            hide(vehicle);
        }
        if (owner == null) {
            return;
        }

        BlockPos nowAt = vehicle.blockPosition();
        int nowColour = colourOf(vehicle);
        if (shownTo == null || nowColour != colour) {
            send(
                    owner,
                    ClientboundTrackedWaypointPacket.addWaypointPosition(
                            vehicle.getUUID(), icon(nowColour), nowAt));
        } else if (!nowAt.equals(place)) {
            send(
                    owner,
                    ClientboundTrackedWaypointPacket.updateWaypointPosition(
                            vehicle.getUUID(), icon(nowColour), nowAt));
        }
        shownTo = owner;
        place = nowAt;
        colour = nowColour;
    }

    /** Takes the dot off the bar on which it is now; also when the vehicle goes or unloads. */
    void hide(VehicleEntity vehicle) {
        if (shownTo != null) {
            send(shownTo, ClientboundTrackedWaypointPacket.removeWaypoint(vehicle.getUUID()));
            shownTo = null;
        }
    }

    /**
     * Takes every dot in a level off the bar of a player who leaves that level or the game.
     *
     * @param player the player, as he was in that level
     * @param level the level that he leaves
     */
    static void playerLeaves(ServerPlayer player, ServerLevel level) {
        for (VehicleEntity vehicle :
                level.getEntities(VEHICLES, parked -> parked.riders.dot.shownTo == player)) {
            vehicle.riders.dot.hide(vehicle);
        }
    }

    /**
     * Returns the owner of the dot, when he is in the vehicle's level and the vehicle is parked and
     * whole. With the game rule for the locator bar off nobody sees a dot, as with vanilla's dots.
     */
    private static @Nullable ServerPlayer ownerWhoSeesIt(VehicleEntity vehicle, ServerLevel level) {
        return vehicle.dotOwner != null
                        && !vehicle.isVehicle()
                        && vehicle.isComplete()
                        && level.getEntity(vehicle.dotOwner) instanceof ServerPlayer owner
                        && level.getGameRules().get(GameRules.LOCATOR_BAR)
                ? owner
                : null;
    }

    private static void send(ServerPlayer player, Packet<?> packet) {
        if (!player.hasDisconnected()) {
            player.connection.send(packet);
        }
    }

    private static int colourOf(VehicleEntity vehicle) {
        DyeColor dye = vehicle.dye().body();
        return dye == null ? WHITE : dye.getTextureDiffuseColor() & WHITE;
    }

    private static Waypoint.Icon icon(int colour) {
        Waypoint.Icon icon = new Waypoint.Icon();
        icon.color = Optional.of(colour);
        return icon;
    }
}
