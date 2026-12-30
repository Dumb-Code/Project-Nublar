package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a client does itself with an animal that a vehicle carries. */
class DeckPlacesTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** It lay across the deck after a turn, because its yaw comes from the server ticks later. */
    @Test
    void theVehicleTurnsADinosaurThatIsDown() {
        BareDinosaur animal = this.onATruckThatTurns(true);
        assertEquals(35.0F, animal.yBodyRotO, "the body before");
        assertEquals(125.0F, animal.yBodyRot, "the body now");
        assertEquals(10.0F, animal.getYRot(), "its yaw comes from the server");
    }

    /** One that stands there turns with it too, and only once. */
    @Test
    void theVehicleTurnsADinosaurOnItsFeet() {
        BareDinosaur animal = this.onATruckThatTurns(false);
        assertEquals(125.0F, animal.yBodyRot);
    }

    /** A truck at 5 degrees turns by 90, and the animal on it lies 30 degrees to the right. */
    private BareDinosaur onATruckThatTurns(boolean rests) {
        BareDinosaur animal = BareDinosaur.make();
        animal.setState(Dinosaur.IS_RESTING_STATE, rests);
        animal.turnWithDeck(10.0F);
        DeckPlace place = new DeckPlace();
        place.tell(7, true, -5.0, 0.0, 1.94);
        place.tellYaw(30.0F);
        for (float truck : new float[] {5.0F, 95.0F}) {
            DeckPlaces.turn(animal, place, truck);
            place.ride(Vec3.ZERO, this, (vehicle, forward, left, up, partialTick, out) -> {});
        }
        return animal;
    }
}
