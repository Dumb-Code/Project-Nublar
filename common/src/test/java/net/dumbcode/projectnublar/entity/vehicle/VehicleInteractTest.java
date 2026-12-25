package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** Which clicked places the server takes from a client. A section of the truck is 2.4 wide. */
class VehicleInteractTest {
    @Test
    void aPlaceOnTheEdgeOfTheClickedBoxCountsAlsoWhenThePacketHasRoundedIt() {
        assertTrue(VehicleInteract.isOn(new Vec3(1.2, 0.5, -1.2), 2.4));
        assertTrue(VehicleInteract.isOn(new Vec3(-1.2002, 0.5, 0.3), 2.4));
    }

    @Test
    void aPlaceBesideTheClickedBoxDoesNotCount() {
        assertFalse(VehicleInteract.isOn(new Vec3(0.0, 0.5, -8.0), 2.4));
        assertFalse(VehicleInteract.isOn(new Vec3(1.3, 0.5, 0.0), 2.4));
    }
}
