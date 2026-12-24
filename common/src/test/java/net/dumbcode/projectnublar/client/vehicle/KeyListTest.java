package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The list of keys that a rider of a parked vehicle reads. A common test has no language of the
 * mod, so an action shows as its translation key. It has no window system either, which names the
 * keys of a keyboard, so the player of this test has bound everything to the buttons of his mouse.
 */
class KeyListTest {
    private static final String KEY = "key.projectnublar.vehicle.";

    /** Vanilla's own key for sneaking, as {@code Options.keyShift} is made. */
    private final KeyMapping sneak =
            new KeyMapping("key.sneak", InputConstants.KEY_LSHIFT, KeyMapping.Category.MOVEMENT);

    @BeforeEach
    void bindToTheMouse() {
        VehicleKeys.HANDBRAKE.setKey(button(4));
        VehicleKeys.HORN.setKey(button(5));
        VehicleKeys.SEAT.setKey(button(6));
        VehicleKeys.LOOK_BACK.setKey(button(7));
        sneak.setKey(button(8));
    }

    private static InputConstants.Key button(int number) {
        return InputConstants.Type.MOUSE.getOrCreate(number - 1);
    }

    @AfterEach
    void bindAsBefore() {
        VehicleKeys.ALL.forEach(key -> key.setKey(key.getDefaultKey()));
    }

    @Test
    void aDriverReadsFiveKeysAndTheLastOneIsVanillasSneakKey() {
        assertEquals(
                List.of(
                        KEY + "handbrake [Button 4]",
                        KEY + "horn [Button 5]",
                        KEY + "seat [Button 6]",
                        KEY + "look_back [Button 7]",
                        "gui.projectnublar.vehicle.get_out [Button 8]"),
                texts(0));
    }

    /** The handbrake and the horn work for the driver only. */
    @Test
    void aPassengerReadsOnlyTheKeysThatWorkForHim() {
        List<String> keys =
                List.of(
                        KEY + "seat [Button 6]",
                        KEY + "look_back [Button 7]",
                        "gui.projectnublar.vehicle.get_out [Button 8]");
        for (int seat = 1; seat <= 3; seat++) {
            assertEquals(keys, texts(seat), "seat " + seat);
        }
    }

    @Test
    void aChangedHornKeyShowsItsNewName() {
        assertEquals(KEY + "horn [Button 5]", texts(0).get(1));
        VehicleKeys.HORN.setKey(button(9));
        assertEquals(KEY + "horn [Button 9]", texts(0).get(1));
        VehicleKeys.HORN.setKey(InputConstants.UNKNOWN);
        assertEquals(KEY + "horn [Not Bound]", texts(0).get(1));
    }

    /** A driver who brakes and goes into reverse stands for six ticks: no list flashes up. */
    @Test
    void theListIsEmptyWhileTheVehicleMoves() {
        assertFalse(KeyList.shows(true, 0, 0));
        assertFalse(KeyList.shows(true, 6, 0));
        assertFalse(KeyList.shows(true, 9, 1));
        assertTrue(KeyList.shows(true, 10, 0));
        assertTrue(KeyList.shows(true, 72_000, 3));
        assertFalse(KeyList.shows(true, 72_000, -1), "his seat is not known yet");
    }

    @Test
    void theListIsEmptyWithTheSettingOff() {
        assertFalse(KeyList.shows(false, 0, 0));
        assertFalse(KeyList.shows(false, 10, 0));
        assertFalse(KeyList.shows(false, 72_000, 1));
    }

    // ---- The game's own line "Press Left Shift to Dismount", 142 pixels wide ----

    /** The list is 100 pixels wide and ends 9 pixels from the right edge. */
    @Test
    void theGamesOwnLineReachesTheListOnlyInANarrowWindow() {
        assertTrue(KeyList.hintReaches(320, 142, 211), "640 x 480 at GUI scale 2");
        assertTrue(KeyList.hintReaches(364, 142, 255), "it ends at 253, its backdrop at 255");
        assertFalse(KeyList.hintReaches(366, 142, 257));
        assertFalse(KeyList.hintReaches(427, 142, 318), "854 x 480 at GUI scale 2");
        assertFalse(KeyList.hintReaches(480, 142, 371), "1920 x 1080 at GUI scale 4");
    }

    /** That line and its backdrop begin 74 pixels above the lower edge. */
    @Test
    void theListStandsAboveTheGamesOwnLineUntilThatHasGone() {
        // Five lines end 49 pixels below their top, three lines 29.
        assertEquals(240 - 75 - 49, KeyList.topAboveHint(141, 5, 240, 0.0F));
        assertEquals(240 - 75 - 29, KeyList.topAboveHint(141, 3, 240, 0.0F));
        assertEquals(240 - 75 - 49, KeyList.topAboveHint(122, 5, 240, 0.0F), "left-handed");
        for (float ticks = 0.0F; ticks <= 60.0F; ticks += 0.25F) {
            assertEquals(116, KeyList.topAboveHint(141, 5, 240, ticks), "at " + ticks);
        }

        // Then it goes down by 25 pixels in five ticks.
        assertEquals(121, KeyList.topAboveHint(141, 5, 240, 61.0F));
        assertEquals(131, KeyList.topAboveHint(141, 5, 240, 63.0F));
        assertEquals(141, KeyList.topAboveHint(141, 5, 240, 65.0F));
        assertEquals(141, KeyList.topAboveHint(141, 5, 240, 72_000.0F));
    }

    @Test
    void aListThatWouldLeaveTheWindowKeepsItsPlace() {
        assertEquals(0, KeyList.topAboveHint(25, 5, 124, 0.0F), "it just fits");
        assertEquals(24, KeyList.topAboveHint(24, 5, 123, 0.0F));
        assertEquals(1, KeyList.topAboveHint(1, 5, 100, 0.0F));
    }

    @Test
    void theTicksCountFromTheLastMoveOfTheVehicle() {
        assertEquals(10, VehicleHud.stillTicks(7, 100, 0.0), "he gets into a parked vehicle");
        assertEquals(0, VehicleHud.stillTicks(7, 101, 1.4), "it drives");
        assertEquals(0, VehicleHud.stillTicks(7, 101, 1.4), "the next frame of the same tick");
        assertEquals(0, VehicleHud.stillTicks(7, 102, 0.02), "it rolls to its end");
        assertEquals(1, VehicleHud.stillTicks(7, 103, 0.0));
        assertEquals(9, VehicleHud.stillTicks(7, 111, 0.0));
        assertEquals(10, VehicleHud.stillTicks(7, 112, 0.0001), "its place was sent again");

        assertEquals(0, VehicleHud.stillTicks(8, 5000, 0.5), "he gets into one that rolls");
        assertEquals(3, VehicleHud.stillTicks(8, 5003, 0.0));
        assertEquals(10, VehicleHud.stillTicks(9, 5004, 0.0), "and into the next, a parked one");
        assertEquals(10, VehicleHud.stillTicks(9, 20, 0.0), "it comes into view again");
    }

    @Test
    void theRideBeginsWhenThePlayerGetsInAndNotWhenTheVehicleStops() {
        VehicleHud.stillTicks(17, 300, 0.0);
        assertEquals(0.5F, VehicleHud.ridingTicks(300, 0.5F));
        VehicleHud.stillTicks(17, 310, 1.4);
        VehicleHud.stillTicks(17, 340, 0.0);
        assertEquals(40.25F, VehicleHud.ridingTicks(340, 0.25F), "he has driven in between");
        VehicleHud.stillTicks(18, 7000, 0.0);
        assertEquals(0.0F, VehicleHud.ridingTicks(7000, 0.0F), "he gets into another one");
    }

    private List<String> texts(int seat) {
        return KeyList.lines(seat, sneak).stream().map(Component::getString).toList();
    }
}
