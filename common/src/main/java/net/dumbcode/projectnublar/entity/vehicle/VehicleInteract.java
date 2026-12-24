package net.dumbcode.projectnublar.entity.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.rule.WheelPick;
import net.dumbcode.projectnublar.machine.rule.DyeUse;
import net.dumbcode.projectnublar.machine.rule.MachineAssembly;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What a click on a vehicle does, by the item in the hand. */
public final class VehicleInteract {
    private static final String PART_FIRST = "message.projectnublar.vehicle.part_first";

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
     * @param vehicle the vehicle
     * @param player the player who clicks; a rider of this vehicle does nothing here
     * @param hand the hand that he uses
     * @param hitForward the clicked place, in blocks ahead of the vehicle's place
     * @param hitLeft the clicked place, in blocks to the left of it
     * @return PASS when the click does nothing
     */
    public static InteractionResult interact(
            VehicleEntity vehicle,
            Player player,
            InteractionHand hand,
            double hitForward,
            double hitLeft) {
        if (vehicle.isRemoved() || player.getVehicle() == vehicle) {
            return InteractionResult.PASS;
        }

        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof VehiclePartItem item) {
            return placePart(vehicle, player, held, item.part(), hitForward, hitLeft);
        }
        if (held.getItem() instanceof WrenchItem) {
            return useWrench(vehicle, player);
        }
        if (!vehicle.isComplete()) {
            return InteractionResult.PASS;
        }
        if (DyeUse.isTool(held)) {
            return useDye(vehicle, player, held);
        }
        if (VehicleRadio.takes(held)) {
            if (!vehicle.level().isClientSide()) {
                VehicleRadio.insert(vehicle, player, held);
            }
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            return takesDiscOut(vehicle, player, hand)
                    ? InteractionResult.SUCCESS
                    : openGoods(vehicle, player);
        }
        if (!vehicle.level().isClientSide()) {
            VehicleSeats.board(vehicle, player);
        }
        return InteractionResult.SUCCESS;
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
                    case SEATS -> spec.seatsBit();
                    case CAB -> spec.cabBit();
                    case DECK -> spec.deckBit();
                };
        return bit != VehicleSpec.NO_PART && MachineAssembly.canPlace(parts, bit, needs(spec, part))
                ? bit
                : VehicleSpec.NO_PART;
    }

    private static int freeWheelBit(
            VehicleSpec spec, int parts, double hitForward, double hitLeft) {
        int wheel =
                WheelPick.nearestFree(
                        hitForward, hitLeft, spec.wheelForward(), spec.wheelLeft(), parts);
        return wheel == WheelPick.NONE ? VehicleSpec.NO_PART : spec.wheelBit(wheel);
    }

    /**
     * Returns the parts that must be on before a part, one bit per part. The seats of a truck stand
     * in its cab; those of a car with no cab need every wheel.
     */
    private static int needs(VehicleSpec spec, VehiclePartItem.Part part) {
        int needs = 1 << VehicleSpec.BODY;
        if (part != VehiclePartItem.Part.SEATS) {
            return needs;
        }
        if (spec.cabBit() != VehicleSpec.NO_PART) {
            return needs | (1 << spec.cabBit());
        }
        for (int wheel = 0; wheel < spec.wheelCount(); wheel++) {
            needs |= 1 << spec.wheelBit(wheel);
        }
        return needs;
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
            tellMissingPart(vehicle, player, part);
            return InteractionResult.CONSUME;
        }
        if (!VehicleBuild.hasRoomFor(vehicle, vehicle.variation(), vehicle.parts() | (1 << bit))) {
            VehicleBuild.tellNoRoom(player);
            return InteractionResult.CONSUME;
        }

        if (vehicle.level() instanceof ServerLevel level) {
            float yaw = vehicle.getYRot();
            vehicle.addPart(bit);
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
            case CAB, DECK -> VehicleInit.BUILDING_THE_CAR_BODY.get();
        };
    }

    /**
     * Shows "Add the &lt;part&gt; first". A part that is spare here, such as a fifth wheel, names
     * what the vehicle still lacks. A finished vehicle lacks nothing, and a cab never fits a Jeep:
     * they show no text.
     */
    private static void tellMissingPart(
            VehicleEntity vehicle, Player player, VehiclePartItem.Part part) {
        VehicleSpec spec = vehicle.spec();
        boolean truckPart = part == VehiclePartItem.Part.CAB || part == VehiclePartItem.Part.DECK;
        if (truckPart && spec.cabBit() == VehicleSpec.NO_PART) {
            return;
        }

        int missing = MachineAssembly.firstMissing(vehicle.parts(), needs(spec, part));
        if (missing < 0) {
            missing = MachineAssembly.firstMissing(vehicle.parts(), spec.allParts());
        }
        if (missing >= 0) {
            Component name =
                    Component.translatable(
                            VehicleBuild.partItem(vehicle.kind(), missing).getDescriptionId());
            VehicleBuild.tell(player, Component.translatable(PART_FIRST, name));
        }
    }

    // ---- Tools ----

    /**
     * The next variation of a finished vehicle, if its roof has room to close; with sneak, the last
     * part comes off. A half-built vehicle has no variation to change, so the part in the other
     * hand gets its turn.
     */
    private static InteractionResult useWrench(VehicleEntity vehicle, Player player) {
        if (player.isSecondaryUseActive()) {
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
     * Colours what the player aims at: the number, the seats or the body. With sneak it is always
     * the stripes of a Jeep. From outside a truck takes a dye only on its camouflage.
     */
    private static InteractionResult useDye(VehicleEntity vehicle, Player player, ItemStack held) {
        if (!vehicle.level().isClientSide() && player.mayBuild()) {
            boolean stripes = vehicle.kind() == VehicleKind.JEEP && player.isSecondaryUseActive();
            VehiclePaint.Zone zone =
                    stripes ? VehiclePaint.Zone.STRIPES : DyeTarget.of(vehicle, player);
            VehiclePaint.use(vehicle, player, held, zone);
        }
        return InteractionResult.SUCCESS;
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
