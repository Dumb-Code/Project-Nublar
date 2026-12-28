package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.vehicle.VehiclePaint.Zone;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

/**
 * How the four colours of a vehicle lie in the one number that it syncs, and which part takes which
 * of them along.
 */
class VehiclePaintTest {
    @Test
    void fourZonesPackIntoTwentyBitsAndEachComesBackAlone() {
        // Red is dye 14, yellow 4, white 0 and black 15; each is packed as its id + 1.
        int paint = VehiclePaint.with(0, Zone.BODY, DyeColor.RED);
        paint = VehiclePaint.with(paint, Zone.STRIPES, DyeColor.YELLOW);
        paint = VehiclePaint.with(paint, Zone.NUMBER, DyeColor.WHITE);
        paint = VehiclePaint.with(paint, Zone.SEATS, DyeColor.BLACK);

        assertEquals(0b10000_00001_00101_01111, paint);
        assertEquals(DyeColor.RED, VehiclePaint.colour(paint, Zone.BODY));
        assertEquals(DyeColor.YELLOW, VehiclePaint.colour(paint, Zone.STRIPES));
        assertEquals(DyeColor.WHITE, VehiclePaint.colour(paint, Zone.NUMBER));
        assertEquals(DyeColor.BLACK, VehiclePaint.colour(paint, Zone.SEATS));

        assertEquals(0b10000, VehiclePaint.with(0, Zone.BODY, DyeColor.BLACK));
        assertEquals(0b10000_00000, VehiclePaint.with(0, Zone.STRIPES, DyeColor.BLACK));
        assertEquals(0b10000_00000_00000, VehiclePaint.with(0, Zone.NUMBER, DyeColor.BLACK));
        assertEquals(0b10000_00000_00000_00000, VehiclePaint.with(0, Zone.SEATS, DyeColor.BLACK));
    }

    /** An old value holds a blue body and lime stripes only: 12 + 6 x 32. */
    @Test
    void theFirstTenBitsAreTheBodyAndTheStripesOfToday() {
        int old = 204;

        assertEquals(DyeColor.BLUE, VehiclePaint.colour(old, Zone.BODY));
        assertEquals(DyeColor.LIME, VehiclePaint.colour(old, Zone.STRIPES));
        assertNull(VehiclePaint.colour(old, Zone.NUMBER));
        assertNull(VehiclePaint.colour(old, Zone.SEATS));
        for (Zone zone : Zone.values()) {
            assertNull(VehiclePaint.colour(0, zone), () -> "no dye at all, " + zone);
        }
    }

    @Test
    void clearingOneZoneLeavesTheOtherThree() {
        int all = 0b10000_00001_00101_01111;

        assertEquals(0b10000_00001_00101_00000, VehiclePaint.with(all, Zone.BODY, null));
        assertEquals(0b10000_00001_00000_01111, VehiclePaint.with(all, Zone.STRIPES, null));
        assertEquals(0b10000_00000_00101_01111, VehiclePaint.with(all, Zone.NUMBER, null));
        assertEquals(0b00000_00001_00101_01111, VehiclePaint.with(all, Zone.SEATS, null));
        // A new colour goes in place of the old one and does not mix with it: cyan is dye 9.
        assertEquals(0b10000_01010_00101_01111, VehiclePaint.with(all, Zone.NUMBER, DyeColor.CYAN));
    }

    @Test
    void eachZoneBelongsToOnePart() {
        for (VehicleKind kind : VehicleKind.values()) {
            List<Zone> found = new ArrayList<>();
            for (int bit = 0; bit < kind.spec().partCount(); bit++) {
                found.addAll(List.of(VehiclePaint.zonesOf(kind, bit)));
            }
            // The body is the first part and the seats come after it, as the zones do.
            assertEquals(List.of(Zone.values()), found, () -> "the zones of the parts of " + kind);
        }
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
    void aPartThatComesOffTakesOnlyItsOwnColours() {
        int all = 0b10000_00001_00101_01111;
        Zone[] seats = VehiclePaint.zonesOf(VehicleKind.JEEP, VehicleSpec.JEEP.seatsBit());

        assertEquals(0b00000_00001_00101_01111, VehiclePaint.without(all, seats));
        assertEquals(all, VehiclePaint.without(all, VehiclePaint.zonesOf(VehicleKind.JEEP, 1)));
    }
}
