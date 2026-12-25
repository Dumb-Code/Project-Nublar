package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/** Who gets his seat back after a trip through a portal, a save or a login. */
class SavedSeatsTest {
    private static final UUID PASSENGER = player(100);

    private final SavedSeats seats = new SavedSeats();

    /** Fifteen drivers leave the game at the wheel, and the sixteenth one takes the vehicle. */
    @Test
    void aRiderKeepsHisSeatHoweverManyPlayersHaveLeftTheGame() {
        put(PASSENGER, 1, PASSENGER);
        for (int driver = 0; driver < 16; driver++) {
            put(player(driver), 0, PASSENGER, player(driver));
        }
        assertEquals(1, seats.seatOf(PASSENGER), "the seat of the passenger");
        assertEquals(0, seats.seatOf(player(15)), "the seat of the driver");
        assertEquals(SavedSeats.NONE, seats.seatOf(player(0)), "the first who left the game");
        assertEquals(0, seats.seatOf(player(1)), "the second who left the game");
        assertEquals(16, seats.copy().size(), "entries in the save file");
    }

    @Test
    void withNobodyInTheVehicleTheOldestEntryGoes() {
        for (int gone = 0; gone < 17; gone++) {
            put(player(gone), gone % 4);
        }
        assertEquals(SavedSeats.NONE, seats.seatOf(player(0)));
        assertEquals(1, seats.seatOf(player(1)));
        assertEquals(0, seats.seatOf(player(16)));
    }

    /** He is not in the vehicle any more when his seat is saved for him. */
    @Test
    void whoLeavesTheGameNowKeepsHisSeatWhenTheListIsFull() {
        for (int gone = 0; gone < 16; gone++) {
            put(player(gone), 0);
        }
        put(PASSENGER, 3);
        assertEquals(3, seats.seatOf(PASSENGER));
    }

    @Test
    void aSeatThatTheVehicleDoesNotHaveIsNotRead() {
        Map<UUID, Integer> saved = new HashMap<>();
        saved.put(player(0), 0);
        saved.put(player(1), 2);
        saved.put(player(2), -1);
        seats.replaceWith(saved, 2);
        assertEquals(Map.of(player(0), 0), seats.copy());
    }

    private void put(UUID player, int seat, UUID... aboard) {
        seats.put(player, seat, Set.of(aboard)::contains);
    }

    private static UUID player(int number) {
        return new UUID(0L, number);
    }
}
