package net.dumbcode.projectnublar.entity.vehicle;

import java.util.Objects;
import net.dumbcode.projectnublar.machine.MachinePartItem;
import net.dumbcode.projectnublar.machine.rule.DyeUse;
import net.dumbcode.projectnublar.machine.rule.MachineDye;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

/**
 * The colours of a vehicle in one number: five bits per zone, 0 for the artist's own colour, else
 * the id of the dye + 1. The vehicle syncs this number. The body and the stripes have the save keys
 * of a machine; the number and the seats have a key of their own here.
 *
 * <p>A part that comes off takes the colours of its zones with it on its item, and gives them back
 * when it goes on again.
 */
public final class VehiclePaint {
    /** The saved colour of the number. */
    static final String NUMBER_KEY = "number_dye_color";

    /** The saved colour of the seats. */
    static final String SEATS_KEY = "seat_dye_color";

    private static final int ZONE_BITS = 5;
    private static final int ZONE_MASK = (1 << ZONE_BITS) - 1;

    private VehiclePaint() {
        throw new AssertionError("No instances");
    }

    /** A part of a vehicle that takes a dye of its own. */
    public enum Zone {
        /** The body of the Jeep; the camouflage of the truck. */
        BODY(0),

        /** The stripes of the Jeep. */
        STRIPES(ZONE_BITS),

        /** The number on both sides of the Jeep and the lettering on its hood. */
        NUMBER(2 * ZONE_BITS),

        /** The cushions and backrests of both vehicles. */
        SEATS(3 * ZONE_BITS);

        private final int firstBit;

        Zone(int firstBit) {
            this.firstBit = firstBit;
        }
    }

    /**
     * Returns the dye of one zone, or null when the zone has the artist's own colour.
     *
     * @param paint the colours of a vehicle ({@link VehicleEntity#paint()})
     * @param zone the zone
     */
    public static @Nullable DyeColor colour(int paint, Zone zone) {
        int packed = (paint >> zone.firstBit) & ZONE_MASK;
        return packed == 0 ? null : DyeColor.byId(packed - 1);
    }

    /**
     * Returns the colours with one zone changed; the other zones keep theirs.
     *
     * @param paint the colours of a vehicle ({@link VehicleEntity#paint()})
     * @param zone the zone that changes
     * @param colour its new dye, or null for the artist's own colour
     */
    public static int with(int paint, Zone zone, @Nullable DyeColor colour) {
        int packed = colour == null ? 0 : colour.getId() + 1;
        return (paint & ~(ZONE_MASK << zone.firstBit)) | (packed << zone.firstBit);
    }

    // ---- The colours on the items of the parts ----

    /**
     * Returns the zones whose colours go with a part, or none. The first one is the colour that the
     * item of the part shows.
     *
     * @param kind the kind of vehicle
     * @param bit the part bit
     */
    static Zone[] zonesOf(VehicleKind kind, int bit) {
        if (bit == VehicleSpec.BODY) {
            return new Zone[] {Zone.BODY, Zone.STRIPES, Zone.NUMBER};
        }
        return bit == kind.spec().seatsBit() ? new Zone[] {Zone.SEATS} : new Zone[0];
    }

    /**
     * Writes the colours of some zones onto the item of a part. A zone with no dye writes nothing,
     * so a part with no colour stacks with a new one.
     *
     * @param stack the new item of the part
     * @param paint the colours of the vehicle
     * @param zones the zones that go with the part ({@link #zonesOf})
     */
    static void onItem(ItemStack stack, int paint, Zone[] zones) {
        int others = 0;
        for (Zone zone : zones) {
            DyeColor colour = colour(paint, zone);
            DataComponentType<DyeColor> own = componentOf(zone, zones);
            if (own == null) {
                others = with(others, zone, colour);
            } else {
                stack.set(own, colour);
            }
        }
        if (others != 0) {
            stack.set(DataComponentInit.VEHICLE_PAINT.get(), others);
        }
    }

    /**
     * Returns the colours of a vehicle after a part has gone on: the zones of the part have the
     * colours of its item, also none, and the others keep theirs.
     *
     * @param stack the item of the part
     * @param paint the colours of the vehicle before
     * @param zones the zones that go with the part ({@link #zonesOf})
     */
    static int fromItem(ItemStack stack, int paint, Zone[] zones) {
        int others = stack.getOrDefault(DataComponentInit.VEHICLE_PAINT.get(), 0);
        int result = paint;
        for (Zone zone : zones) {
            DataComponentType<DyeColor> own = componentOf(zone, zones);
            result = with(result, zone, own == null ? colour(others, zone) : stack.get(own));
        }
        return result;
    }

    /**
     * Returns the colours of a vehicle after a part has come off: its zones have none.
     *
     * @param paint the colours of the vehicle before
     * @param zones the zones that go with the part ({@link #zonesOf})
     */
    static int without(int paint, Zone[] zones) {
        int result = paint;
        for (Zone zone : zones) {
            result = with(result, zone, null);
        }
        return result;
    }

    /**
     * Returns the component that holds the colour of a zone alone: that of the paint for the first
     * zone of the part, and that of the glass for the stripes, as {@link VehicleEntity#dye} names
     * them. All other zones share one number, and this is null.
     */
    private static @Nullable DataComponentType<DyeColor> componentOf(Zone zone, Zone[] zones) {
        if (zone == zones[0]) {
            return MachinePartItem.BODY_DYE;
        }
        return zone == Zone.STRIPES ? MachinePartItem.GLASS_DYE : null;
    }

    // ---- Dyes ----

    /**
     * Colours one zone with a dye, or clears it with a wet sponge. A dye is used up only when the
     * colour changes, and never in creative mode; the sponge stays wet. Any other item does
     * nothing.
     *
     * <p>Server only. The caller has checked that the player may build.
     *
     * @param vehicle the vehicle
     * @param player the player who holds the item
     * @param held the item in his hand
     * @param zone the zone that he aims at
     */
    static void use(VehicleEntity vehicle, Player player, ItemStack held, Zone zone) {
        int paint = vehicle.paint();
        MachineDye before = new MachineDye(colour(paint, zone), null);
        MachineDye after = DyeUse.apply(before, MachineDye.Zone.BODY, held, player);
        vehicle.setPaint(with(paint, zone, after.body()));
    }

    /**
     * Colours the seats of the vehicle that a player rides when he uses a dye from his seat, and
     * clears them when he uses a wet sponge. Under a closed roof this is the only way to the seats.
     *
     * <p>Both sides ask this, for a click that nothing under the crosshair has taken. The server
     * does the work.
     *
     * @param player the player who uses an item
     * @param hand the hand that holds it
     * @return true when the click was for the seats; false when the game goes on with the item
     */
    public static boolean useFromSeat(Player player, InteractionHand hand) {
        Objects.requireNonNull(player, "player");
        ItemStack held = player.getItemInHand(hand);
        if (!(player.getVehicle() instanceof VehicleEntity vehicle)
                || !DyeUse.isTool(held)
                || !player.mayBuild()) {
            return false;
        }
        if (!vehicle.level().isClientSide()) {
            use(vehicle, player, held, Zone.SEATS);
        }
        return true;
    }

    /**
     * Returns whether the game must not use the held item on a block: a rider never puts his wet
     * sponge down there. A wet sponge is a block, so without this rule he would place it on the
     * road, and the click would never come to {@link #useFromSeat}.
     *
     * <p>Both sides ask this after the block itself had its turn, so a rider with a wet sponge
     * still pulls a lever and opens a chest.
     *
     * @param click the item, the block and the player, who can be missing
     */
    public static boolean isSpongeOfRider(UseOnContext click) {
        Player player = click.getPlayer();
        return player != null
                && player.getVehicle() instanceof VehicleEntity
                && click.getItemInHand().is(Items.WET_SPONGE)
                && player.mayBuild();
    }

    // ---- The save ----

    /**
     * Saves the colours of the number and the seats. A zone with no dye has no key. The body and
     * the stripes are saved by the vehicle.
     *
     * @param output the save data of the vehicle
     * @param paint its colours
     */
    static void save(ValueOutput output, int paint) {
        output.storeNullable(NUMBER_KEY, DyeColor.CODEC, colour(paint, Zone.NUMBER));
        output.storeNullable(SEATS_KEY, DyeColor.CODEC, colour(paint, Zone.SEATS));
    }

    /**
     * Returns all colours of a saved vehicle. A save from before the number and the seats took a
     * dye has no key for them: they keep the artist's own colours.
     *
     * @param input the save data of the vehicle
     * @param bodyAndStripes the colours of the body and the stripes
     */
    static int load(ValueInput input, int bodyAndStripes) {
        int withNumber =
                with(
                        bodyAndStripes,
                        Zone.NUMBER,
                        input.read(NUMBER_KEY, DyeColor.CODEC).orElse(null));
        return with(withNumber, Zone.SEATS, input.read(SEATS_KEY, DyeColor.CODEC).orElse(null));
    }
}
