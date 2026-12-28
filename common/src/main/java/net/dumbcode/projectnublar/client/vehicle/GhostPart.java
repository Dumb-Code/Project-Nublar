package net.dumbcode.projectnublar.client.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleBuild;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleInteract;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePartItem;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSectionEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSpec;
import net.dumbcode.projectnublar.entity.vehicle.VehicleWinch;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The part that the local player would put on with a click now: he holds it and aims at a vehicle
 * that can take it. The vehicle shows it see-through at its place, in red when the part has no room
 * there. The choice is the server's own rule, so the ghost of a wheel stands where the wheel will
 * go. Nothing is sent.
 *
 * <p>There is one crosshair, so at most one vehicle has a ghost. Client thread only.
 */
public final class GhostPart {
    /** No part shows. */
    static final int NONE = VehicleSpec.NO_PART;

    /** The entity id of the vehicle that the player aims at; it counts only with a part. */
    private static int vehicleId;

    private static int part = NONE;

    /** Whether the part has no room, so that a click says so; it counts only with a part. */
    private static boolean blocked;

    private GhostPart() {
        throw new AssertionError("No instances");
    }

    /** Looks the ghost up. Runs once per client tick, however many vehicles are near. */
    public static void tick() {
        part = NONE;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || !(client.hitResult instanceof EntityHitResult aim)) {
            return;
        }
        VehicleEntity vehicle = vehicleAt(aim.getEntity());
        if (vehicle != null) {
            vehicleId = vehicle.getId();
            part = of(client.player, vehicle, aim.getLocation());
            blocked =
                    part != NONE
                            && !VehicleBuild.hasRoomFor(
                                    vehicle, vehicle.variation(), vehicle.parts() | 1 << part);
        }
    }

    private static @Nullable VehicleEntity vehicleAt(Entity aimed) {
        if (aimed instanceof VehicleSectionEntity section) {
            return section.parent();
        }
        return aimed instanceof VehicleEntity vehicle ? vehicle : null;
    }

    /**
     * Returns the bit of the part that shows see-through on a vehicle, or {@link #NONE}.
     *
     * @param vehicle a vehicle on the client
     */
    static int shownOn(VehicleEntity vehicle) {
        return vehicle.getId() == vehicleId ? part : NONE;
    }

    /** Returns whether the part that shows see-through now has no room. */
    static boolean isBlocked() {
        return blocked;
    }

    /**
     * Returns the bit of the part that a player would put on a vehicle with a click now, or {@link
     * #NONE}. A click that is for the hook of a winch puts no part on.
     *
     * @param player the player
     * @param vehicle the vehicle under his crosshair, within his reach
     * @param aim the place on it that he aims at
     */
    static int of(Player player, VehicleEntity vehicle, Vec3 aim) {
        VehiclePartItem.Part held = heldPart(player, vehicle.isComplete());
        if (held == null || player.isSpectator() || VehicleWinch.isForHook(vehicle, player, aim)) {
            return NONE;
        }
        return next(
                vehicle.spec(),
                vehicle.parts(),
                held,
                aim.subtract(vehicle.position()),
                vehicle.getYRot());
    }

    private static VehiclePartItem.@Nullable Part heldPart(Player player, boolean complete) {
        ItemStack main = player.getMainHandItem();
        return firstToGoOn(
                partOf(main),
                VehicleInteract.takesApart(player, main),
                partOf(player.getOffhandItem()),
                complete);
    }

    private static VehiclePartItem.@Nullable Part partOf(ItemStack held) {
        return held.getItem() instanceof VehiclePartItem item ? item.part() : null;
    }

    /**
     * Returns the part that a click uses: the one in the main hand, else the one in the other hand.
     * While the main hand takes a part off, the click ends there and no part goes on. So it does on
     * a complete vehicle, which lacks doors at most: a main hand with no part gets in, dyes the
     * vehicle or changes its roof.
     *
     * @param main the part in the main hand, or null for anything else
     * @param takesApart whether the main hand takes a part off ({@link VehicleInteract#takesApart})
     * @param other the part in the other hand, or null for anything else
     * @param complete whether the vehicle has all that it needs to drive
     */
    static VehiclePartItem.@Nullable Part firstToGoOn(
            VehiclePartItem.@Nullable Part main,
            boolean takesApart,
            VehiclePartItem.@Nullable Part other,
            boolean complete) {
        if (main != null) {
            return main;
        }
        return takesApart || complete ? null : other;
    }

    /**
     * Returns the bit of the part that goes on now, or {@link #NONE}.
     *
     * @param spec the measures of the vehicle
     * @param parts the parts that are on, one bit per part
     * @param held the kind of part in the hand, or null for anything else
     * @param way the way from the vehicle's place to the aimed place, in the world
     * @param yaw the yaw of the vehicle
     */
    static int next(
            VehicleSpec spec, int parts, VehiclePartItem.@Nullable Part held, Vec3 way, float yaw) {
        if (held == null) {
            return NONE;
        }
        double forward = VehicleSpec.forwardOf(way.x, way.z, yaw);
        double left = VehicleSpec.leftOf(way.x, way.z, yaw);
        return VehicleInteract.partToPlace(spec, parts, held, forward, left);
    }
}
