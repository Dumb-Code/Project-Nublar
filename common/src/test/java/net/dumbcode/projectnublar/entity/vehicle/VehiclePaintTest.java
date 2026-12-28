package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint.Zone;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

/**
 * How the seven colours of a vehicle lie in the one number that it syncs, and which part takes
 * which of them along.
 */
class VehiclePaintTest {
    /** Another colour for each zone: red, yellow, white, black, cyan, lime and blue. */
    private static final int ALL = paint(14, 4, 0, 15, 9, 5, 11);

    @Test
    void sevenZonesPackAndUnpackInEveryCombinationOfTwo() {
        for (Zone first : Zone.values()) {
            for (Zone second : Zone.values()) {
                if (first != second) {
                    for (DyeColor one : DyeColor.values()) {
                        for (DyeColor two : DyeColor.values()) {
                            assertPair(first, one, second, two);
                        }
                    }
                }
            }
        }
    }

    private static void assertPair(Zone first, DyeColor one, Zone second, DyeColor two) {
        int paint = VehiclePaint.with(VehiclePaint.with(0, first, one), second, two);
        for (Zone zone : Zone.values()) {
            DyeColor expected = zone == first ? one : zone == second ? two : null;
            assertEquals(expected, VehiclePaint.colour(paint, zone), () -> zone + " of " + paint);
        }
        assertEquals(paint, VehiclePaint.with(VehiclePaint.with(0, second, two), first, one));
    }

    /** The client reads the number that the server has packed, so its layout stands here. */
    @Test
    void eachZoneIsADigitOfBaseSeventeenAndSevenBlackZonesFitAnInt() {
        int[] units = {1, 17, 289, 4913, 83_521, 1_419_857, 24_137_569};
        int black = 0;
        for (Zone zone : Zone.values()) {
            assertNull(VehiclePaint.colour(0, zone), () -> "no dye at all, " + zone);
            int unit = units[zone.ordinal()];
            // Blue is dye 11.
            assertEquals(12 * unit, VehiclePaint.with(0, zone, DyeColor.BLUE), zone::name);
            black = VehiclePaint.with(black, zone, DyeColor.BLACK);
        }
        assertEquals(410_338_672, black);
    }

    @Test
    void clearingOneZoneLeavesTheOtherSix() {
        assertEquals(paint(-1, 4, 0, 15, 9, 5, 11), VehiclePaint.with(ALL, Zone.BODY, null));
        assertEquals(paint(14, -1, 0, 15, 9, 5, 11), VehiclePaint.with(ALL, Zone.STRIPES, null));
        assertEquals(paint(14, 4, -1, 15, 9, 5, 11), VehiclePaint.with(ALL, Zone.NUMBER, null));
        assertEquals(paint(14, 4, 0, -1, 9, 5, 11), VehiclePaint.with(ALL, Zone.SEATS, null));
        assertEquals(paint(14, 4, 0, 15, -1, 5, 11), VehiclePaint.with(ALL, Zone.WHEELS, null));
        assertEquals(paint(14, 4, 0, 15, 9, -1, 11), VehiclePaint.with(ALL, Zone.SOFT_TOP, null));
        assertEquals(paint(14, 4, 0, 15, 9, 5, -1), VehiclePaint.with(ALL, Zone.DOORS, null));
        // A new colour goes in place of the old one and does not mix with it: pink is dye 6.
        assertEquals(
                paint(14, 4, 0, 15, 6, 5, 11), VehiclePaint.with(ALL, Zone.WHEELS, DyeColor.PINK));
    }

    @Test
    void eachPartTakesItsOwnZones() {
        List<Zone> none = List.of();
        List<Zone> wheel = List.of(Zone.WHEELS);
        List<Zone> seats = List.of(Zone.SEATS);
        List<Zone> door = List.of(Zone.DOORS);
        List<Zone> body = List.of(Zone.BODY, Zone.STRIPES, Zone.NUMBER, Zone.SOFT_TOP);
        assertEquals(
                List.of(body, wheel, wheel, wheel, wheel, seats, door, door),
                zonesOfAllParts(VehicleKind.JEEP));
        // Six wheels, the cab and the deck have no colour of their own.
        List<Zone> chassis = List.of(Zone.BODY);
        assertEquals(
                List.of(chassis, none, none, none, none, none, none, none, none, seats, door, door),
                zonesOfAllParts(VehicleKind.TRUCK));
    }

    private static List<List<Zone>> zonesOfAllParts(VehicleKind kind) {
        List<List<Zone>> zones = new ArrayList<>();
        for (int bit = 0; bit < kind.spec().partCount(); bit++) {
            zones.add(List.of(VehiclePaint.zonesOf(kind, bit)));
        }
        return zones;
    }

    /** The seats have a colour here, and it is no business of any other part. */
    @Test
    void aPartWithNoColourGetsNoComponent() {
        TestBootstrap.ensure();
        int seatsOnly = VehiclePaint.with(0, Zone.SEATS, DyeColor.RED);
        int seats = VehicleSpec.JEEP.seatsBit();
        for (int bit = 0; bit < VehicleSpec.JEEP.partCount(); bit++) {
            ItemStack part = new ItemStack(Items.STICK);
            VehiclePaint.onItem(part, 0, VehiclePaint.zonesOf(VehicleKind.JEEP, bit));
            assertTrue(part.getComponentsPatch().isEmpty(), "no paint, part " + bit);

            VehiclePaint.onItem(part, seatsOnly, VehiclePaint.zonesOf(VehicleKind.JEEP, bit));
            assertEquals(bit != seats, part.getComponentsPatch().isEmpty(), "part " + bit);
        }
    }

    @Test
    void theWheelColourGoesWithEachWheelItem() {
        TestBootstrap.ensure();
        for (int wheel = 0; wheel < VehicleSpec.JEEP.wheelCount(); wheel++) {
            Zone[] zones = VehiclePaint.zonesOf(VehicleKind.JEEP, VehicleSpec.JEEP.wheelBit(wheel));
            ItemStack item = new ItemStack(Items.STICK);
            VehiclePaint.onItem(item, ALL, zones);

            // The picture of the item shows the colour of this component.
            assertEquals(DyeColor.CYAN, item.get(DataComponentInit.BODY_DYE.get()));
            assertEquals(1, item.getComponentsPatch().size());
            int cyan = VehiclePaint.with(0, Zone.WHEELS, DyeColor.CYAN);
            assertEquals(cyan, VehiclePaint.fromItem(item, 0, zones));
        }
    }

    /** The body item shows the body alone; the soft top is with the number in the one number. */
    @Test
    void theBodyItemCarriesTheColourOfTheSoftTop() {
        TestBootstrap.ensure();
        Zone[] zones = VehiclePaint.zonesOf(VehicleKind.JEEP, VehicleSpec.BODY);
        ItemStack item = new ItemStack(Items.STICK);
        VehiclePaint.onItem(item, ALL, zones);

        int expected = paint(14, 4, 0, -1, -1, 5, -1);
        assertEquals(expected, VehiclePaint.fromItem(item, 0, zones));
    }

    @Test
    void aPartThatComesOffTakesOnlyItsOwnColours() {
        Zone[] seats = VehiclePaint.zonesOf(VehicleKind.JEEP, VehicleSpec.JEEP.seatsBit());

        assertEquals(paint(14, 4, 0, -1, 9, 5, 11), VehiclePaint.without(ALL, seats));
        // The cab of the truck has no zone.
        Zone[] cab = VehiclePaint.zonesOf(VehicleKind.TRUCK, VehicleSpec.TRUCK.cabBit());
        assertEquals(ALL, VehiclePaint.without(ALL, cab));
    }

    /**
     * Packs one dye for each zone by hand.
     *
     * @param dyes the ids of the dyes in the order of the zones; -1 is no dye
     */
    private static int paint(int... dyes) {
        int paint = 0;
        for (int zone = dyes.length - 1; zone >= 0; zone--) {
            paint = 17 * paint + dyes[zone] + 1;
        }
        return paint;
    }
}
