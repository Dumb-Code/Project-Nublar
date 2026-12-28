package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.WheelPick;
import net.dumbcode.projectnublar.machine.rule.DyeUse;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

/** What a click on a vehicle does, by the item in the hand. */
public final class VehicleInteract {
    private static final String PART_FIRST = "message.projectnublar.vehicle.part_first";
    private static final String NO_PLACE = "message.projectnublar.vehicle.no_place";
    private static final String WRONG_DOOR = "message.projectnublar.vehicle.wrong_door";

    /** A packet rounds the clicked place, but by less than this, in blocks. */
    private static final double ROUNDING = 0.01;

    /** The first section of the truck that is its deck; the ones before it are the cab. */
    private static final int FIRST_DECK_SECTION = 4;

    private VehicleInteract() {
        throw new AssertionError("No instances");
    }

    /**
     * Acts on a click on a vehicle, on both sides. The client only answers whether the click does
     * something; it reads the same synced values as the server, which does the work.
     *
     * <p>A part, the Wrench and a dye end the click also when they change nothing. Else the game
     * would go on to the other hand, and an empty one gets in.
     *
     * <p>The place comes from the player's client. One that is neither on the clicked box nor on
     * the drawn body at that section ({@link VehicleAim}) does nothing: else a changed client could
     * put a wheel on at the far end of a truck.
     *
     * @param vehicle the vehicle
     * @param clicked what the player has clicked: the vehicle itself or one of its sections
     * @param player the player who clicks; a rider of this vehicle does nothing here
     * @param hand the hand that he uses
     * @param location the clicked place, seen from the place of {@code clicked}
     * @return PASS when the click does nothing
     */
    public static InteractionResult interact(
            VehicleEntity vehicle,
            Entity clicked,
            Player player,
            InteractionHand hand,
            Vec3 location) {
        if (vehicle.isRemoved() || player.getVehicle() == vehicle) {
            return InteractionResult.PASS;
        }
        Vec3 place = clicked.position().add(location);
        if (!isOn(location, clicked.getBbWidth())
                && !VehicleAim.isOnTheBody(vehicle, clicked, place)) {
            return InteractionResult.PASS;
        }

        // First of all: who carries a hook puts it on, with a Wrench or a part in his hand too.
        if (hand == InteractionHand.MAIN_HAND
                && VehicleWinch.useOnVehicle(vehicle, player, place)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof VehiclePartItem item) {
            Vec3 way = place.subtract(vehicle.position());
            float yaw = vehicle.getYRot();
            return placePart(
                    vehicle,
                    player,
                    held,
                    item.part(),
                    VehicleSpec.forwardOf(way.x, way.z, yaw),
                    VehicleSpec.leftOf(way.x, way.z, yaw));
        }
        if (held.getItem() instanceof WrenchItem) {
            return useWrench(vehicle, player, held);
        }
        if (!vehicle.isComplete()) {
            return InteractionResult.PASS;
        }
        if (DyeUse.isTool(held)) {
            return useDye(vehicle, player, held, place.subtract(player.getEyePosition()));
        }
        if (VehicleRadio.takes(held)) {
            if (!vehicle.level().isClientSide()) {
                VehicleRadio.insert(vehicle, player, held);
            }
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            return !isOnTheDeck(vehicle, clicked) && takesDiscOut(vehicle, player, hand)
                    ? InteractionResult.SUCCESS
                    : openGoods(vehicle, player);
        }
        if (!vehicle.level().isClientSide()) {
            VehicleSeats.board(vehicle, player);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Returns whether a clicked place lies on the clicked box, seen from above. Its height does not
     * count: the server makes a box lower when the last wheel goes on, and a click that is on its
     * way at that moment still holds.
     *
     * @param location the clicked place, seen from the middle of the box
     * @param width the width of the box
     */
    static boolean isOn(Vec3 location, double width) {
        double most = width / 2.0 + ROUNDING;
        return Math.abs(location.x) <= most && Math.abs(location.z) <= most;
    }

    // ---- Parts ----

    /**
     * Returns where a part goes on with a click now. The server places the part there, and the
     * client shows its ghost there.
     *
     * @param spec the vehicle that is clicked
     * @param parts the parts that it has, one bit per part
     * @param part the part in the hand
     * @param hitForward the clicked place, in blocks ahead of the vehicle's place
     * @param hitLeft the clicked place, in blocks to the left of it
     * @return the part bit, or {@link VehicleSpec#NO_PART} when the part cannot go on: it is on
     *     already, a part that it needs is missing, or this vehicle has no place for it
     */
    public static int partToPlace(
            VehicleSpec spec,
            int parts,
            VehiclePartItem.Part part,
            double hitForward,
            double hitLeft) {
        int bit =
                switch (part) {
                    case WHEEL -> freeWheelBit(spec, parts, hitForward, hitLeft);
                    case JEEP_DOOR, TRUCK_DOOR -> freeDoorBit(spec, parts, part, hitLeft);
                    case SEATS, CAB, DECK -> firstBit(spec, part);
                };
        return bit != VehicleSpec.NO_PART && MachineAssembly.canPlace(parts, bit, spec.needs(bit))
                ? bit
                : VehicleSpec.NO_PART;
    }

    /**
     * Returns the bit of a kind of part: that of the first wheel for all wheels, and that of the
     * left door for both doors.
     */
    private static int firstBit(VehicleSpec spec, VehiclePartItem.Part part) {
        return switch (part) {
            case WHEEL -> spec.wheelBit(0);
            case SEATS -> spec.seatsBit();
            case CAB -> spec.cabBit();
            case DECK -> spec.deckBit();
            case JEEP_DOOR, TRUCK_DOOR ->
                    part == doorOf(spec) ? spec.doorBit(true) : VehicleSpec.NO_PART;
        };
    }

    /** Returns the only kind of door that fits a vehicle. */
    private static VehiclePartItem.Part doorOf(VehicleSpec spec) {
        return spec.cabBit() == VehicleSpec.NO_PART
                ? VehiclePartItem.Part.JEEP_DOOR
                : VehiclePartItem.Part.TRUCK_DOOR;
    }

    /**
     * Returns the door on the clicked side, or the other one when that side has its door. With both
     * doors on, it is one that is on already.
     */
    private static int freeDoorBit(
            VehicleSpec spec, int parts, VehiclePartItem.Part part, double hitLeft) {
        if (part != doorOf(spec)) {
            return VehicleSpec.NO_PART;
        }
        boolean left = hitLeft >= 0.0;
        int clicked = spec.doorBit(left);
        return (parts & (1 << clicked)) == 0 ? clicked : spec.doorBit(!left);
    }

    private static int freeWheelBit(
            VehicleSpec spec, int parts, double hitForward, double hitLeft) {
        int wheel =
                WheelPick.nearestFree(
                        hitForward, hitLeft, spec.wheelForward(), spec.wheelLeft(), parts);
        return wheel == WheelPick.NONE ? VehicleSpec.NO_PART : spec.wheelBit(wheel);
    }

    private static InteractionResult placePart(
            VehicleEntity vehicle,
            Player player,
            ItemStack held,
            VehiclePartItem.Part part,
            double hitForward,
            double hitLeft) {
        int bit = partToPlace(vehicle.spec(), vehicle.parts(), part, hitForward, hitLeft);
        if (bit == VehicleSpec.NO_PART) {
            tellWhyNot(vehicle, player, part);
            return InteractionResult.CONSUME;
        }
        if (!VehicleBuild.hasRoomFor(vehicle, vehicle.variation(), vehicle.parts() | (1 << bit))) {
            VehicleBuild.tellNoRoom(player);
            return InteractionResult.CONSUME;
        }

        if (vehicle.level() instanceof ServerLevel level) {
            float yaw = vehicle.getYRot();
            vehicle.addPart(bit);
            vehicle.setPaint(VehiclePaint.afterPutOn(vehicle, bit, held));
            held.consume(1, player);
            VehicleBuild.playBuildSound(
                    level,
                    vehicle.getX() + VehicleSpec.offsetX(hitForward, hitLeft, yaw),
                    vehicle.getY(),
                    vehicle.getZ() + VehicleSpec.offsetZ(hitForward, hitLeft, yaw),
                    buildSound(part));
        }
        return InteractionResult.SUCCESS;
    }

    private static SoundEvent buildSound(VehiclePartItem.Part part) {
        return switch (part) {
            case WHEEL -> VehicleInit.BUILDING_THE_CAR_WHEEL.get();
            case SEATS -> VehicleInit.BUILDING_THE_CAR_SEAT.get();
            case CAB, DECK, JEEP_DOOR, TRUCK_DOOR -> VehicleInit.BUILDING_THE_CAR_BODY.get();
        };
    }

    /**
     * Shows "Add the &lt;part&gt; first". A part that needs nothing more is spare here, such as a
     * fifth wheel: the text says that it has no free place. The door of the other kind of vehicle
     * does not fit, and the text says that. A cab never fits a Jeep: it shows no text.
     */
    private static void tellWhyNot(
            VehicleEntity vehicle, Player player, VehiclePartItem.Part part) {
        VehicleSpec spec = vehicle.spec();
        int bit = firstBit(spec, part);
        if (bit == VehicleSpec.NO_PART) {
            if (part == VehiclePartItem.Part.JEEP_DOOR || part == VehiclePartItem.Part.TRUCK_DOOR) {
                VehicleBuild.tell(player, Component.translatable(WRONG_DOOR));
            }
            return;
        }

        int missing = MachineAssembly.firstMissing(vehicle.parts(), spec.needs(bit));
        if (missing < 0) {
            VehicleBuild.tell(player, Component.translatable(NO_PLACE));
            return;
        }
        Component name =
                Component.translatable(
                        VehicleBuild.partItem(vehicle.kind(), missing).getDescriptionId());
        VehicleBuild.tell(player, Component.translatable(PART_FIRST, name));
    }

    // ---- Tools ----

    /**
     * Returns whether a click on a vehicle with an item takes the last part off: sneak with the
     * Wrench. The click ends there, also when nothing comes off, so the other hand gets no turn.
     *
     * @param player the player who clicks
     * @param held the item in the hand that he uses
     */
    public static boolean takesApart(Player player, ItemStack held) {
        return held.getItem() instanceof WrenchItem && player.isSecondaryUseActive();
    }

    /**
     * The next variation of a finished vehicle, if its roof has room to close; with sneak, the last
     * part comes off. A half-built vehicle has no variation to change, so the part in the other
     * hand gets its turn.
     */
    private static InteractionResult useWrench(
            VehicleEntity vehicle, Player player, ItemStack held) {
        if (takesApart(player, held)) {
            if (vehicle.level() instanceof ServerLevel level) {
                VehicleBuild.takeOffLastPart(vehicle, level, player);
            }
            return InteractionResult.SUCCESS;
        }
        if (!vehicle.isComplete()) {
            return InteractionResult.PASS;
        }
        if (!vehicle.level().isClientSide()) {
            // The first variation is 1, so the one after the last is 1 again.
            int next = vehicle.variation() % vehicle.spec().variationCount() + 1;
            if (VehicleBuild.hasRoomFor(vehicle, next, vehicle.parts())) {
                vehicle.setVariation(next);
            } else {
                VehicleBuild.tellNoRoom(player);
            }
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Colours what the player aims at: the number, the stripes, the seats, the doors, the wheels or
     * the soft top of a Jeep, and the doors of a truck; everything else is the body. With sneak it
     * is always the stripes of a Jeep. A wet sponge clears the same place.
     *
     * @param look the way from his eye to the place that he aims at, of any length. A click on a
     *     box gives the clicked place: the game sends his turn of the same tick only after it, so
     *     the server does not know yet where he looks.
     */
    private static InteractionResult useDye(
            VehicleEntity vehicle, Player player, ItemStack held, Vec3 look) {
        if (!vehicle.level().isClientSide() && player.mayBuild()) {
            boolean stripes = vehicle.kind() == VehicleKind.JEEP && player.isSecondaryUseActive();
            VehiclePaint.Zone zone =
                    stripes
                            ? VehiclePaint.Zone.STRIPES
                            : DyeTarget.of(vehicle, player.getEyePosition(), look);
            VehiclePaint.use(vehicle, player, held, zone);
        }
        return InteractionResult.SUCCESS;
    }

    /**
     * Uses a dye or a wet sponge on a part of a Jeep that stands higher than the boxes that take a
     * click, such as the top of a backrest or the frame of the windscreen ({@link
     * DyeTarget#vehicleOverTheBoxes}). The crosshair finds no vehicle there.
     *
     * <p>Both sides ask this, for a click that nothing under the crosshair has taken. The server
     * does the work.
     *
     * @param player the player who uses an item; he rides no vehicle
     * @param hand the hand that holds it
     * @return true when the click was for a Jeep; false when the game goes on with the item
     */
    static boolean useDyeOverTheBoxes(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!DyeUse.isTool(held) || !player.mayBuild()) {
            return false;
        }
        Vec3 look = player.getLookAngle();
        VehicleEntity vehicle = DyeTarget.vehicleOverTheBoxes(player, look);
        if (vehicle == null) {
            return false;
        }
        useDye(vehicle, player, held, look);
        return true;
    }

    /**
     * Returns whether a player aims with a wet sponge at such a high part and not at the block
     * behind it. The game would put the sponge down on that block, and the click would never come
     * to {@link #useDyeOverTheBoxes}.
     *
     * @param click the item, the block and the player, who can be missing
     */
    static boolean isSpongeOverTheBoxes(UseOnContext click) {
        Player player = click.getPlayer();
        if (player == null || !click.getItemInHand().is(Items.WET_SPONGE) || !player.mayBuild()) {
            return false;
        }
        Vec3 look = click.getClickLocation().subtract(player.getEyePosition());
        return DyeTarget.vehicleOverTheBoxes(player, look) != null;
    }

    /** Returns whether a click is on the deck of a truck: there it is for the goods alone. */
    private static boolean isOnTheDeck(VehicleEntity vehicle, Entity clicked) {
        return vehicle.kind() == VehicleKind.TRUCK
                && clicked instanceof VehicleSectionEntity section
                && section.index() >= FIRST_DECK_SECTION;
    }

    /** An empty main hand takes the disc out of the radio, before it opens the goods. */
    private static boolean takesDiscOut(
            VehicleEntity vehicle, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND
                || !player.getItemInHand(hand).isEmpty()
                || vehicle.disc().isEmpty()) {
            return false;
        }
        if (!vehicle.level().isClientSide()) {
            VehicleRadio.takeOut(vehicle, player, hand);
        }
        return true;
    }

    /** Opens the goods of a truck. A Jeep has none, so the item in the hand gets its turn. */
    private static InteractionResult openGoods(VehicleEntity vehicle, Player player) {
        if (!(vehicle instanceof TruckEntity truck)) {
            return InteractionResult.PASS;
        }
        if (!vehicle.level().isClientSide()) {
            truck.openCustomInventoryScreen(player);
        }
        return InteractionResult.SUCCESS;
    }
}
