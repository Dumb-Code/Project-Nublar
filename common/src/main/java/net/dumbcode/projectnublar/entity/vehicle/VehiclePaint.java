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
 * The colours of a vehicle in one number of base 17: one digit per zone, 0 for the artist's own
 * colour, else the id of the dye + 1. The vehicle syncs this number, and the save has a key for
 * each zone instead: the body and the stripes those of a machine, the others one of their own here.
 *
 * <p>A part that comes off takes the colours of its zones with it on its item, and gives them back
 * when it goes on again.
 */
public final class VehiclePaint {
    /** The saved colour of the number. */
    static final String NUMBER_KEY = "number_dye_color";

    /** The saved colour of the seats. */
    static final String SEATS_KEY = "seat_dye_color";

    /** The saved colour of the wheels. */
    static final String WHEELS_KEY = "wheel_dye_color";

    /** The saved colour of the soft top. */
    static final String SOFT_TOP_KEY = "soft_top_dye_color";

    /** The saved colour of the doors. */
    static final String DOORS_KEY = "door_dye_color";

    /**
     * The 16 dyes and no dye. Seven such digits fit an {@code int}; seven zones of 5 bits do not.
     */
    private static final int BASE = 17;

    private VehiclePaint() {
        throw new AssertionError("No instances");
    }

    /** A place on a vehicle that takes a dye of its own. Not every model has every one. */
    public enum Zone {
        /** The body of the Jeep; the camouflage of the truck. */
        BODY(1),

        /** The stripes of the Jeep. */
        STRIPES(BASE),

        /** The number on both sides of the Jeep and the lettering on its hood. */
        NUMBER(BASE * STRIPES.unit),

        /** The cushions and backrests of both vehicles. */
        SEATS(BASE * NUMBER.unit),

        /** The coloured part of all wheels of the Jeep. Those of the truck have none. */
        WHEELS(BASE * SEATS.unit),

        /** The canvas of the Jeep with the soft top. */
        SOFT_TOP(BASE * WHEELS.unit),

        /** The paint of both doors, also those of the truck. With no dye they look as the body. */
        DOORS(BASE * SOFT_TOP.unit);

        /** What a 1 in the digit of this zone counts. */
        private final int unit;

        Zone(int unit) {
            this.unit = unit;
        }
    }

    /**
     * Returns the dye of one zone, or null when the zone has the artist's own colour.
     *
     * @param paint the colours of a vehicle ({@link VehicleEntity#paint()})
     * @param zone the zone
     */
    public static @Nullable DyeColor colour(int paint, Zone zone) {
        int digit = digit(paint, zone);
        return digit == 0 ? null : DyeColor.byId(digit - 1);
    }

    /**
     * Returns the colours with one zone changed; the other zones keep theirs.
     *
     * @param paint the colours of a vehicle ({@link VehicleEntity#paint()})
     * @param zone the zone that changes
     * @param colour its new dye, or null for the artist's own colour
     */
    public static int with(int paint, Zone zone, @Nullable DyeColor colour) {
        int digit = colour == null ? 0 : colour.getId() + 1;
        return paint + (digit - digit(paint, zone)) * zone.unit;
    }

    private static int digit(int paint, Zone zone) {
        return paint / zone.unit % BASE;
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
        VehicleSpec spec = kind.spec();
        boolean jeep = kind == VehicleKind.JEEP;
        if (bit == VehicleSpec.BODY) {
            return jeep
                    ? new Zone[] {Zone.BODY, Zone.STRIPES, Zone.NUMBER, Zone.SOFT_TOP}
                    : new Zone[] {Zone.BODY};
        }
        if (bit == spec.seatsBit()) {
            return new Zone[] {Zone.SEATS};
        }
        if (bit == spec.doorBit(true) || bit == spec.doorBit(false)) {
            return new Zone[] {Zone.DOORS};
        }
        // The other parts of the truck are the wheels, which have no coloured part, the cab and
        // the deck: these two show the colour of the chassis.
        return jeep ? new Zone[] {Zone.WHEELS} : new Zone[0];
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
     * Returns the colours of a vehicle after a player has put a part on. All wheels share one
     * colour, and so do both doors: the first one that goes on brings it, and a later one takes the
     * colour of those that are on.
     *
     * @param vehicle the vehicle, which has the part already
     * @param bit the part bit
     * @param stack the item of the part
     */
    static int afterPutOn(VehicleEntity vehicle, int bit, ItemStack stack) {
        int paint = vehicle.paint();
        return isOnAnother(vehicle, bit)
                ? paint
                : fromItem(stack, paint, zonesOf(vehicle.kind(), bit));
    }

    /**
     * Returns the colours of a vehicle after a part has come off. The colour of the wheels stays
     * while a wheel is on, and that of the doors while a door is on.
     *
     * @param vehicle the vehicle, which has the part no more
     * @param bit the part bit
     */
    static int afterTakenOff(VehicleEntity vehicle, int bit) {
        int paint = vehicle.paint();
        return isOnAnother(vehicle, bit) ? paint : without(paint, zonesOf(vehicle.kind(), bit));
    }

    /** Returns whether another part that is on shows the zone of a part too. */
    private static boolean isOnAnother(VehicleEntity vehicle, int bit) {
        for (Zone zone : zonesOf(vehicle.kind(), bit)) {
            if ((vehicle.parts() & partsOf(vehicle.kind(), zone) & ~(1 << bit)) != 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns the parts that show a zone, one bit per part; 0 when this kind does not have it. The
     * zone shows while one of them is on.
     *
     * @param kind the kind of vehicle
     * @param zone the zone
     */
    public static int partsOf(VehicleKind kind, Zone zone) {
        int parts = 0;
        for (int bit = 0; bit < kind.spec().partCount(); bit++) {
            for (Zone own : zonesOf(kind, bit)) {
                if (own == zone) {
                    parts |= 1 << bit;
                }
            }
        }
        return parts;
    }

    /**
     * Returns whether a model has a zone: not every one has stripes or wheels to colour, and only
     * one roof is canvas.
     *
     * @param kind the kind of vehicle
     * @param variation its variation, from 1
     * @param zone the zone
     */
    public static boolean has(VehicleKind kind, int variation, Zone zone) {
        VehicleSpec spec = kind.spec();
        return partsOf(kind, zone) != 0
                && (zone != Zone.SOFT_TOP || spec.closedRoof(variation, spec.allParts()));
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
     * Saves the colours of all zones but the body and the stripes, which the vehicle saves. A zone
     * with no dye has no key.
     *
     * @param output the save data of the vehicle
     * @param paint its colours
     */
    static void save(ValueOutput output, int paint) {
        for (Zone zone : Zone.values()) {
            String key = keyOf(zone);
            if (key != null) {
                output.storeNullable(key, DyeColor.CODEC, colour(paint, zone));
            }
        }
    }

    /**
     * Returns all colours of a saved vehicle. A zone with no key has the artist's own colour.
     *
     * @param input the save data of the vehicle
     * @param bodyAndStripes the colours of the body and the stripes
     */
    static int load(ValueInput input, int bodyAndStripes) {
        int paint = bodyAndStripes;
        for (Zone zone : Zone.values()) {
            String key = keyOf(zone);
            if (key != null) {
                paint = with(paint, zone, input.read(key, DyeColor.CODEC).orElse(null));
            }
        }
        return paint;
    }

    /** Returns the save key of a zone, or null for the two that {@link VehicleSave} writes. */
    private static @Nullable String keyOf(Zone zone) {
        return switch (zone) {
            case BODY, STRIPES -> null;
            case NUMBER -> NUMBER_KEY;
            case SEATS -> SEATS_KEY;
            case WHEELS -> WHEELS_KEY;
            case SOFT_TOP -> SOFT_TOP_KEY;
            case DOORS -> DOORS_KEY;
        };
    }
}
