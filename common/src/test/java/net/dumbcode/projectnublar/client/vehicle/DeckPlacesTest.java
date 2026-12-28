package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.entity.dinosaur.BareDinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a client does itself with an animal that a vehicle carries. */
class DeckPlacesTest {
    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    /** It lay across the deck after a turn, because a client never turns the body of one. */
    @Test
    void theVehicleTurnsADinosaurThatIsDown() {
        BareDinosaur animal = BareDinosaur.make();
        animal.setState(Dinosaur.IS_RESTING_STATE, true);
        animal.setYBodyRot(10.0F);
        DeckPlaces.turnWhoIsDown(animal, 90.0F);
        assertEquals(100.0F, animal.yBodyRot);
    }

    /** The body of an animal on its feet follows the yaw, which has the turn already. */
    @Test
    void aDinosaurOnItsFeetIsNotTurnedTwice() {
        BareDinosaur animal = BareDinosaur.make();
        animal.setYBodyRot(10.0F);
        DeckPlaces.turnWhoIsDown(animal, 90.0F);
        assertEquals(10.0F, animal.yBodyRot);
    }
}
