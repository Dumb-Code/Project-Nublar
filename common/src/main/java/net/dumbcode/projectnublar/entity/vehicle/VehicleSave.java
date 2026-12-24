package net.dumbcode.projectnublar.entity.vehicle;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * What a vehicle writes into the save file of its chunk, and how it reads that back. The goods of a
 * truck are not here: {@link TruckEntity} saves them itself. Game thread only.
 */
final class VehicleSave {
    private static final Codec<List<Byte>> PART_ORDER_CODEC = Codec.BYTE.listOf();

    private VehicleSave() {
        throw new AssertionError("No instances");
    }

    /**
     * Writes a vehicle. A key may never change, or every saved vehicle would lose that value.
     *
     * @param vehicle the vehicle
     * @param output takes its values
     */
    static void write(VehicleEntity vehicle, ValueOutput output) {
        output.putInt("Parts", vehicle.parts());
        output.store("PartOrder", PART_ORDER_CODEC, vehicle.partOrder());
        output.putByte("Variation", (byte) vehicle.variation());
        output.putByte("OpenVariation", (byte) vehicle.openVariation);
        MachineDye colours = vehicle.dye();
        output.storeNullable(MachineDye.BODY_KEY, DyeColor.CODEC, colours.body());
        output.storeNullable(MachineDye.GLASS_KEY, DyeColor.CODEC, colours.glass());
        VehiclePaint.save(output, vehicle.paint());
        if (!vehicle.savedSeats.isEmpty()) {
            output.store("Seats", SavedSeats.codec(), vehicle.savedSeats.copy());
        }
        output.storeNullable("DotOwner", UUIDUtil.CODEC, vehicle.dotOwner);
        if (!vehicle.disc().isEmpty()) {
            output.store("Disc", ItemStack.CODEC, vehicle.disc());
        }
        output.putBoolean("ManualLights", vehicle.manualLights);
        output.putBoolean("Lights", vehicle.flag(VehicleEntity.LIGHTS));
    }

    /**
     * Reads a vehicle back. A value that is missing or wrong takes its start value and never stops
     * the load. A vehicle with no parts in its data is a summoned one: it has every part.
     *
     * @param vehicle takes the values
     * @param input its values in the save file
     */
    static void read(VehicleEntity vehicle, ValueInput input) {
        VehicleSpec spec = vehicle.spec();
        vehicle.setParts(
                partsOf(
                        spec,
                        input.getIntOr("Parts", spec.allParts()),
                        input.read("PartOrder", PART_ORDER_CODEC).orElse(List.of())));
        vehicle.setVariation(
                readVariation(spec, input, "Variation", VehicleEntity.FIRST_VARIATION));
        vehicle.openVariation = readVariation(spec, input, "OpenVariation", 0);
        vehicle.setDye(
                new MachineDye(
                        input.read(MachineDye.BODY_KEY, DyeColor.CODEC).orElse(null),
                        input.read(MachineDye.GLASS_KEY, DyeColor.CODEC).orElse(null)));
        vehicle.setPaint(VehiclePaint.load(input, vehicle.paint()));
        vehicle.savedSeats.replaceWith(
                input.read("Seats", SavedSeats.codec()).orElse(Map.of()), vehicle.seatCount());
        vehicle.dotOwner = input.read("DotOwner", UUIDUtil.CODEC).orElse(null);
        vehicle.setDisc(input.read("Disc", ItemStack.CODEC).orElse(ItemStack.EMPTY));
        vehicle.manualLights = input.getBooleanOr("ManualLights", false);
        vehicle.setFlag(VehicleEntity.LIGHTS, input.getBooleanOr("Lights", false));
    }

    /**
     * Returns the parts of a save file in the order in which they went on. The body is always the
     * first one, a bit of no part is dropped, and a part that the saved order does not name counts
     * as put on last.
     *
     * @param spec the kind of vehicle
     * @param savedParts the parts that are on, one bit per part
     * @param savedOrder the bit of each part, as they went on
     */
    static List<Byte> partsOf(VehicleSpec spec, int savedParts, List<Byte> savedOrder) {
        int parts = (savedParts & spec.allParts()) | (1 << VehicleSpec.BODY);
        List<Byte> order = new ArrayList<>();
        order.add((byte) VehicleSpec.BODY);
        int listed = 1 << VehicleSpec.BODY;
        for (byte bit : savedOrder) {
            int mask = bit >= 0 && bit < spec.partCount() ? 1 << bit : 0;
            if ((parts & ~listed & mask) != 0) {
                order.add(bit);
                listed |= mask;
            }
        }
        for (int bit = 0; bit < spec.partCount(); bit++) {
            if ((parts & ~listed & (1 << bit)) != 0) {
                order.add((byte) bit);
            }
        }
        return order;
    }

    /** Returns a saved variation, or the fallback when this kind has no such one. */
    private static int readVariation(VehicleSpec spec, ValueInput input, String key, int fallback) {
        int saved = input.getByteOr(key, (byte) fallback);
        return saved >= VehicleEntity.FIRST_VARIATION && saved <= spec.variationCount()
                ? saved
                : fallback;
    }
}
