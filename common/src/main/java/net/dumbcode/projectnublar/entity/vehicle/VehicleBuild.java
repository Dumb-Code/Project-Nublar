package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.GameRules;

/**
 * How a vehicle is placed, and how the Wrench and the hits of a player take it apart. Each stack
 * leaves the vehicle before it drops, so nothing can drop twice; {@code /kill}, the void and the
 * hit of a creative player drop the goods and the disc through {@link TruckEntity#remove} and
 * {@link VehicleEntity#remove}.
 */
public final class VehicleBuild {
    /** So many hits in a row break a parked vehicle. */
    private static final int HITS_TO_BREAK = 5;

    /** A hit that comes later than this after the one before starts a new row. */
    private static final int TICKS_BETWEEN_HITS = 40;

    private static final String NO_ROOM = "message.projectnublar.vehicle.no_room";
    private static final String NOT_EMPTY = "message.projectnublar.vehicle.not_empty";
    private static final String LOAD_FIRST = "message.projectnublar.vehicle.load_first";

    private VehicleBuild() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether a player may place a body, a chassis or a finished vehicle: the finished
     * vehicle has room there.
     *
     * @param level the level
     * @param kind the kind of vehicle
     * @param variation the variation of the finished vehicle, from 1
     * @param x the place of the vehicle
     * @param y the place of the vehicle
     * @param z the place of the vehicle
     * @param yaw the yaw of the vehicle
     */
    public static boolean fitsBody(
            Level level, VehicleKind kind, int variation, double x, double y, double z, float yaw) {
        return VehicleMover.fits(level, kind, variation, null, x, y, z, yaw);
    }

    /**
     * Returns whether a vehicle has room at its place for another variation or another part. Only a
     * roof that closes makes it taller: the Jeep's soft top and the truck's cab. Every other change
     * has room, so a roof that has closed under a ceiling in some way can always open again. Both
     * sides may ask: the see-through part of the client is red where the answer is no.
     *
     * @param vehicle the vehicle as it is now
     * @param variation the variation that it would have
     * @param parts the parts that it would have, one bit per part
     */
    public static boolean hasRoomFor(VehicleEntity vehicle, int variation, int parts) {
        return vehicle.coversRiders()
                || !vehicle.spec().closedRoof(variation, parts)
                || VehicleMover.fits(
                        vehicle.level(),
                        vehicle.kind(),
                        variation,
                        vehicle,
                        vehicle.getX(),
                        vehicle.getY(),
                        vehicle.getZ(),
                        vehicle.getYRot());
    }

    /** Returns the item of a part. All wheels are the same item, and so are the two doors. */
    static Item partItem(VehicleKind kind, int bit) {
        VehicleSpec spec = kind.spec();
        if (bit == VehicleSpec.BODY) {
            return kind.bodyItem();
        }
        if (bit == spec.seatsBit()) {
            return VehicleInit.SEATS.get();
        }
        if (bit == spec.doorBit(true) || bit == spec.doorBit(false)) {
            return switch (kind) {
                case JEEP -> VehicleInit.JEEP_DOOR.get();
                case TRUCK -> VehicleInit.TRUCK_DOOR.get();
            };
        }
        if (bit == spec.cabBit()) {
            return VehicleInit.TRUCK_CAB.get();
        }
        return bit == spec.deckBit() ? VehicleInit.TRUCK_DECK.get() : VehicleInit.WHEEL.get();
    }

    /**
     * Returns the item that places a finished vehicle. It is for creative mode: no vehicle drops
     * it.
     *
     * @param kind the kind of vehicle
     * @param variation the variation, from 1
     */
    static Item finishedItem(VehicleKind kind, int variation) {
        return switch (kind) {
            case JEEP ->
                    switch (variation) {
                        case 2 -> VehicleInit.JEEP_SOFT_TOP.get();
                        case 3 -> VehicleInit.JEEP_OPEN.get();
                        default -> VehicleInit.JEEP_ROLL_BAR.get();
                    };
            case TRUCK -> VehicleInit.FMTV_TRUCK.get();
        };
    }

    /** Plays the sound of a part that goes on, for everyone near. */
    static void playBuildSound(ServerLevel level, double x, double y, double z, SoundEvent sound) {
        level.playSound(null, x, y, z, sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
    }

    /**
     * Shows a text above the hotbar. On the client, and for a GameTest's player with no connection,
     * it does nothing.
     */
    static void tell(Player player, Component text) {
        if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection != null) {
            serverPlayer.sendOverlayMessage(text);
        }
    }

    /** Shows "Not enough room for the vehicle". */
    static void tellNoRoom(Player player) {
        tell(player, Component.translatable(NO_ROOM));
    }

    /**
     * Returns whether a vehicle stands still with nobody in it, so that it can be taken apart. One
     * that falls or slides off an edge does not stand still.
     */
    private static boolean isParked(VehicleEntity vehicle) {
        return !vehicle.isRemoved() && !vehicle.isVehicle() && CarModel.isAtRest(vehicle.car());
    }

    // ---- The Wrench ----

    /**
     * Takes the part off that went on last and drops it at the player; the body comes last, and the
     * vehicle goes with it. The goods of a truck drop before its deck. The colours of the part go
     * with it. Nothing happens to a vehicle that rolls or falls, and one with riders gives a text.
     * So does a deck with another vehicle on it.
     */
    static void takeOffLastPart(VehicleEntity vehicle, ServerLevel level, Player player) {
        if (vehicle.isVehicle()) {
            tell(player, Component.translatable(NOT_EMPTY));
            return;
        }
        if (!isParked(vehicle)) {
            return;
        }

        int bit = vehicle.lastPart();
        if (bit == vehicle.spec().deckBit() && VehicleLashing.load(vehicle) != null) {
            tell(player, Component.translatable(LOAD_FIRST));
            return;
        }
        // A half-built vehicle takes no click on its radio, so the disc comes out first.
        dropDisc(vehicle, level, player);
        if (bit == vehicle.spec().deckBit()) {
            dropGoods(vehicle, level, player);
        }
        ItemStack part = partStack(vehicle, bit);
        if (bit == VehicleSpec.BODY) {
            vehicle.discard();
        } else {
            vehicle.removeLastPart();
            vehicle.setPaint(VehiclePaint.afterTakenOff(vehicle, bit));
        }
        player.spawnAtLocation(level, part);
    }

    // ---- Hits ----

    /**
     * Counts a hit on a vehicle and breaks it into its parts after enough of them. Only a player
     * who hits it with his own hand counts, whatever he holds and however hard he hits. In creative
     * mode one hit removes the vehicle. As with a chest boat, what is inside then drops, for it can
     * belong to somebody else, but no part of the vehicle.
     *
     * @param vehicle the vehicle that was hit, itself or through a section
     * @param level its level
     * @param source the damage
     * @param amount the size of the damage; it changes nothing
     * @return whether the hit counts
     */
    public static boolean hit(
            VehicleEntity vehicle, ServerLevel level, DamageSource source, float amount) {
        if (!(source.getDirectEntity() instanceof Player player)
                || source.is(DamageTypeTags.IS_EXPLOSION)
                || !isParked(vehicle)) {
            return false;
        }
        if (player.hasInfiniteMaterials()) {
            vehicle.discard();
            return true;
        }
        if (!vehicle.build.countHit(player, level.getGameTime())) {
            return false;
        }
        if (vehicle.build.hits >= HITS_TO_BREAK) {
            breakApart(vehicle, level);
        }
        return true;
    }

    /**
     * Drops the goods first, then the disc, then each part once, and removes the vehicle. As with a
     * chest boat, the game rule for entity drops keeps the parts back, never what is inside.
     */
    private static void breakApart(VehicleEntity vehicle, ServerLevel level) {
        dropGoods(vehicle, level, vehicle);
        dropDisc(vehicle, level, vehicle);
        if (level.getGameRules().get(GameRules.ENTITY_DROPS)) {
            dropParts(vehicle, level);
        }
        vehicle.kill(level);
    }

    private static void dropParts(VehicleEntity vehicle, ServerLevel level) {
        for (int bit = 0; bit < vehicle.spec().partCount(); bit++) {
            if (vehicle.hasPart(bit)) {
                vehicle.spawnAtLocation(level, partStack(vehicle, bit));
            }
        }
    }

    // ---- Drops ----

    /**
     * Returns the item of a part with the colours that go with it. The body also keeps the name
     * that an anvil gave it, as a boat does.
     */
    private static ItemStack partStack(VehicleEntity vehicle, int bit) {
        ItemStack stack = new ItemStack(partItem(vehicle.kind(), bit));
        if (bit == VehicleSpec.BODY) {
            stack.set(DataComponents.CUSTOM_NAME, vehicle.getCustomName());
        }
        VehiclePaint.onItem(stack, vehicle.paint(), VehiclePaint.zonesOf(vehicle.kind(), bit));
        return stack;
    }

    private static void dropGoods(VehicleEntity vehicle, ServerLevel level, Entity at) {
        if (vehicle instanceof TruckEntity truck) {
            for (int slot = 0; slot < truck.getContainerSize(); slot++) {
                at.spawnAtLocation(level, truck.removeItemNoUpdate(slot));
            }
        }
    }

    /** Takes the disc out of the radio, which stops, and drops it at an entity. */
    static void dropDisc(VehicleEntity vehicle, ServerLevel level, Entity at) {
        ItemStack disc = vehicle.disc().copy();
        vehicle.setDisc(ItemStack.EMPTY);
        vehicle.setFlag(VehicleEntity.RADIO_ON, false);
        at.spawnAtLocation(level, disc);
    }

    /** What this class keeps for one vehicle, in the field {@code build} of the vehicle. */
    static final class State {
        /** The hits of the running row. */
        private int hits;

        private long lastHitTime;
        private int lastHitter;

        /** Counts a hit, but not the second one of the same swing. */
        private boolean countHit(Player player, long gameTime) {
            boolean inRow = hits > 0 && gameTime - lastHitTime <= TICKS_BETWEEN_HITS;
            if (inRow && gameTime == lastHitTime && player.getId() == lastHitter) {
                return false;
            }
            hits = inRow ? hits + 1 : 1;
            lastHitTime = gameTime;
            lastHitter = player.getId();
            return true;
        }
    }
}
