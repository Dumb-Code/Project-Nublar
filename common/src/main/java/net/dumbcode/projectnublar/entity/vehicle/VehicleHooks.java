package net.dumbcode.projectnublar.entity.vehicle;

import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.InteractionEvent;
import dev.architectury.event.events.common.PlayerEvent;
import net.dumbcode.projectnublar.network.c2s.DeckPlacePayload;
import net.dumbcode.projectnublar.network.c2s.VehicleActionPayload;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * The way in from outside: what the loader entry points and the three packets of a player call. A
 * packet comes from a client that can be changed, so its sender is checked before any vehicle rule
 * runs: here for the two packets of a rider, in {@link VehicleDeck#takePlace} for that of a player
 * on the deck. Server thread, but for {@link #install}.
 */
public final class VehicleHooks {
    private VehicleHooks() {
        throw new AssertionError("No instances");
    }

    /**
     * Gives the three payloads their handlers and listens for a dye that no click on a vehicle
     * brings: that of a rider in his seat, and one on a part of a Jeep over its boxes. It also
     * takes the dot of a parked vehicle off the locator bar of a player who goes to another level.
     * Each loader entry point calls it once.
     */
    public static void install() {
        VehicleStatePayload.setHandler(VehicleHooks::takeState);
        VehicleActionPayload.setHandler(VehicleHooks::takeAction);
        DeckPlacePayload.setHandler(VehicleDeck::takePlace);
        // The dye or the wet sponge is for the seats, when nothing under his crosshair takes it.
        InteractionEvent.RIGHT_CLICK_ITEM.register((player, hand) ->
                VehiclePaint.useFromSeat(player, hand)
                                || VehicleInteract.useDyeOverTheBoxes(player, hand)
                        ? EventResult.interruptTrue()
                        : EventResult.pass());
        // The game would put his wet sponge on the block under his crosshair. The empty answer
        // stops only that: the block had its turn already, and the click goes on to the seats.
        InteractionEvent.USE_ITEM_ON.register(click ->
                VehiclePaint.isSpongeOfRider(click) || VehicleInteract.isSpongeOverTheBoxes(click)
                        ? EventResult.interruptDefault()
                        : EventResult.pass());
        PlayerEvent.CHANGE_DIMENSION.register((player, from, to) -> {
            ServerLevel before = player.level().getServer().getLevel(from);
            if (before != null) {
                VehicleDot.playerLeaves(player, before);
            }
        });
        // After his death a player is a new entity, often in another level. In the same level the
        // vehicle shows him the dot again in its next tick.
        PlayerEvent.PLAYER_CLONE.register(
                (before, now, wonGame) -> VehicleDot.playerLeaves(before, before.level()));
    }

    /**
     * Takes a click on a block for the winch hook that the player carries, or for one that is on
     * the block. Both sides ask it, and before the block's own use: a chest or a door stays shut.
     * Each loader calls it from its own event, because the common one does not tell the clicked
     * place.
     *
     * @param player the player who clicks
     * @param hit the clicked block and place
     * @return whether the click was for a hook; then nothing else may use it
     */
    public static boolean useBlock(Player player, BlockHitResult hit) {
        return VehicleWinch.useOnBlock(player, hit);
    }

    /**
     * Gives a player who joins the game the seat back in which he has left it, when that vehicle is
     * within 8 blocks and the seat is free. The vehicle goes on looking for him for 40 ticks.
     *
     * @param player the player, already in his level
     */
    public static void onJoin(ServerPlayer player) {
        VehicleRiders.comeBack(player);
    }

    /**
     * Puts a player who leaves the game beside the vehicle that he rides or stands on. So the
     * vehicle stays in the park, and he does not come back in the air.
     *
     * @param player the player, still in his level and not saved yet
     */
    public static void onLeave(ServerPlayer player) {
        VehicleRiders.leave(player);
        VehicleDot.playerLeaves(player, player.level());
    }

    /**
     * Returns whether damage may reach a creature; false when the closed roof of the vehicle in
     * which it rides stops it. The creature stays a target, so a hunter goes on attacking it.
     *
     * @param victim the creature
     * @param source the damage
     */
    public static boolean allowDamage(LivingEntity victim, DamageSource source) {
        return VehicleRiders.allowDamage(victim, source);
    }

    /**
     * Returns whether a stab with a spear reaches its target; false when the closed roof of the
     * vehicle in which the target rides stops it. Then it neither hurts nor pushes him, and he
     * stays on his seat.
     *
     * @param attacker who stabs
     * @param weaponSlot the slot that holds the spear
     * @param target who is in its way
     */
    public static boolean allowStab(
            LivingEntity attacker, EquipmentSlot weaponSlot, Entity target) {
        return !(target instanceof LivingEntity victim)
                || !(victim.getVehicle() instanceof VehicleEntity)
                || allowDamage(
                        victim, attacker.getItemBySlot(weaponSlot).getDamageSource(attacker));
    }

    /**
     * Returns whether the server acts on a key that a player pressed. He must ride that vehicle and
     * be no spectator, and only the driver has the winch and the horn and drives off a deck.
     *
     * @param sender the player who pressed the key
     * @param vehicleId the entity id that his client sent
     * @param action the action that his client sent; an unknown one is refused
     */
    public static boolean mayAct(ServerPlayer sender, int vehicleId, int action) {
        VehicleEntity vehicle = riddenVehicle(sender, vehicleId);
        if (vehicle == null) {
            return false;
        }
        return switch (action) {
            case VehicleActionPayload.SEAT,
                    VehicleActionPayload.LIGHTS,
                    VehicleActionPayload.ROOF ->
                    vehicle.seatOf(sender) != SavedSeats.NONE;
            case VehicleActionPayload.WINCH,
                    VehicleActionPayload.HORN,
                    VehicleActionPayload.HORN_OFF,
                    VehicleActionPayload.UNLASH ->
                    vehicle.seatOf(sender) == 0;
            default -> false;
        };
    }

    private static void takeState(VehicleStatePayload payload, ServerPlayer sender) {
        VehicleEntity vehicle = riddenVehicle(sender, payload.vehicleId());
        // A word about a car that drove comes late when the car is fixed on a deck by now.
        if (vehicle != null && !VehicleLashing.isLashed(vehicle)) {
            VehicleDriverLink.state(
                    vehicle, sender, payload.bits(), payload.roll(), payload.landing());
        }
    }

    private static void takeAction(VehicleActionPayload payload, ServerPlayer sender) {
        VehicleEntity vehicle = riddenVehicle(sender, payload.vehicleId());
        if (vehicle == null || !mayAct(sender, payload.vehicleId(), payload.action())) {
            return;
        }
        switch (payload.action()) {
            case VehicleActionPayload.SEAT -> VehicleSeats.next(vehicle, sender);
            case VehicleActionPayload.LIGHTS -> VehicleLights.toggle(vehicle);
            case VehicleActionPayload.HORN -> VehicleNoise.horn(vehicle);
            case VehicleActionPayload.HORN_OFF -> VehicleNoise.hornOff(vehicle);
            case VehicleActionPayload.UNLASH -> VehicleLashing.free(vehicle);
            default -> VehicleExtras.action(vehicle, sender, payload.action());
        }
    }

    /** Returns the vehicle that a player rides, or null when it is not the one he names. */
    private static @Nullable VehicleEntity riddenVehicle(ServerPlayer sender, int vehicleId) {
        return !sender.isSpectator()
                        && sender.getVehicle() instanceof VehicleEntity vehicle
                        && vehicle.getId() == vehicleId
                ? vehicle
                : null;
    }
}
