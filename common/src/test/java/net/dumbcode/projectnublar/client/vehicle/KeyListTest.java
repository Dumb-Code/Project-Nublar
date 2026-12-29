package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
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

    /** "Get Out [Left Shift]", the widest line with the keys of the game. */
    private static final int USUAL = 96;

    private static final String WORDS = "gui.projectnublar.vehicle.";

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
        VehicleKeys.LIGHTS.setKey(button(9));
        VehicleKeys.WINCH.setKey(button(10));
        VehicleKeys.ROOF.setKey(button(11));
        VehicleKeys.GAS.setKey(button(12));
    }

    private static InputConstants.Key button(int number) {
        return InputConstants.Type.MOUSE.getOrCreate(number - 1);
    }

    @AfterEach
    void bindAsBefore() {
        VehicleKeys.ALL.forEach(key -> key.setKey(key.getDefaultKey()));
    }

    @Test
    void theDriverOfAJeepReadsSevenKeysWhileNothingHoldsTheHook() {
        assertEquals(
                List.of(
                        KEY + "handbrake [Button 4]",
                        KEY + "horn [Button 5]",
                        KEY + "lights [Button 9]",
                        KEY + "roof [Button 11]",
                        KEY + "seat [Button 6]",
                        KEY + "look_back [Button 7]",
                        WORDS + "get_out [Button 8]"),
                texts(VehicleKind.JEEP, 0, KeyList.Hook.FREE));
    }

    @Test
    void withTheHookOnABlockTheDriverReadsWinchOffAndWinchPull() {
        List<String> lines = texts(VehicleKind.JEEP, 0, KeyList.Hook.ON_BLOCK);
        assertEquals(9, lines.size());
        assertEquals(WORDS + "winch_pull [Button 12]", lines.get(3));
        assertEquals(WORDS + "winch_off [Button 10]", lines.get(4));
        assertEquals(KEY + "roof [Button 11]", lines.get(5));
        assertEquals(
                texts(VehicleKind.JEEP, 1, KeyList.Hook.FREE),
                texts(VehicleKind.JEEP, 1, KeyList.Hook.ON_BLOCK),
                "a passenger cannot use the winch");
    }

    @Test
    void withTheHookOnAVehicleTheDriverReadsHowToTowAndHowToLetGo() {
        List<String> lines = texts(VehicleKind.JEEP, 0, KeyList.Hook.ON_VEHICLE);
        assertEquals(9, lines.size());
        assertEquals(WORDS + "winch_tow", lines.get(3));
        assertEquals(WORDS + "winch_off [Button 10]", lines.get(4));
    }

    @Test
    void theDriverOfATruckReadsNoWinchAndNoSoftTop() {
        assertEquals(
                List.of(
                        KEY + "handbrake [Button 4]",
                        KEY + "horn [Button 5]",
                        KEY + "lights [Button 9]",
                        KEY + "seat [Button 6]",
                        KEY + "look_back [Button 7]",
                        WORDS + "get_out [Button 8]"),
                texts(VehicleKind.TRUCK, 0, KeyList.Hook.FREE));
    }

    @Test
    void aPassengerOfAnOpenJeepReadsLightsAndSoftTop() {
        for (int seat = 1; seat <= 3; seat++) {
            List<String> lines = texts(VehicleKind.JEEP, seat, KeyList.Hook.FREE);
            assertEquals(KEY + "lights [Button 9]", lines.get(0), "seat " + seat);
            assertEquals(KEY + "roof [Button 11]", lines.get(1), "seat " + seat);
        }
    }

    /** The handbrake, the horn and the winch work for the driver only. */
    @Test
    void aPassengerReadsNoHornAndNoWinch() {
        List<String> last =
                List.of(
                        KEY + "seat [Button 6]",
                        KEY + "look_back [Button 7]",
                        WORDS + "get_out [Button 8]");
        List<String> jeep = texts(VehicleKind.JEEP, 1, KeyList.Hook.FREE);
        assertEquals(5, jeep.size());
        assertEquals(last, jeep.subList(2, 5));
        List<String> truck = texts(VehicleKind.TRUCK, 1, KeyList.Hook.FREE);
        assertEquals(4, truck.size());
        assertEquals(last, truck.subList(1, 4));
    }

    @Test
    void aChangedLightsKeyShowsItsNewName() {
        VehicleKeys.LIGHTS.setKey(button(13));
        assertEquals(
                KEY + "lights [Button 13]",
                texts(VehicleKind.TRUCK, 1, KeyList.Hook.FREE).getFirst());
        VehicleKeys.LIGHTS.setKey(InputConstants.UNKNOWN);
        assertEquals(
                KEY + "lights [Not Bound]",
                texts(VehicleKind.TRUCK, 1, KeyList.Hook.FREE).getFirst());
    }

    @Test
    void aChangedHornKeyShowsItsNewName() {
        VehicleKeys.HORN.setKey(button(9));
        assertEquals(KEY + "horn [Button 9]", texts(VehicleKind.JEEP, 0, KeyList.Hook.FREE).get(1));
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

    // ---- The place ----

    @Test
    void theLastLineIs132PixelsAboveTheBottomWhateverTheLength() {
        for (int count = 1; count <= 9; count++) {
            int lastLine = KeyList.top(count, 240) + (count - 1) * KeyList.LINE_STEP;
            assertEquals(240 - 132, lastLine, count + " lines");
        }
        assertEquals(240 - 122 - 80, KeyList.top(8, 240));
    }

    /** The limits are those of the gauges: the truck has the wider one. */
    @Test
    void inTheNarrowWindowTheListStandsOnTheLeft() {
        assertEquals(8, KeyList.left(VehicleKind.JEEP, 320, USUAL), "640 x 480 at GUI scale 2");
        assertEquals(8, KeyList.left(VehicleKind.TRUCK, 320, USUAL));
        assertEquals(203 - 152, KeyList.left(VehicleKind.JEEP, 406, USUAL));
        assertEquals(407 - 114, KeyList.left(VehicleKind.JEEP, 407, USUAL));
        assertEquals(208 - 152, KeyList.left(VehicleKind.TRUCK, 416, USUAL));
        assertEquals(417 - 114, KeyList.left(VehicleKind.TRUCK, 417, USUAL));
        assertEquals(1280 - 114, KeyList.left(VehicleKind.JEEP, 1280, USUAL));
    }

    /** "Change Seat [Right Control]" is 139 pixels wide. */
    @Test
    void aLongKeyNameIsNotCutAtTheEdgeOfTheWindow() {
        assertEquals(1280 - 114, KeyList.left(VehicleKind.JEEP, 1280, 110), "it just fits");
        assertEquals(1280 - 115, KeyList.left(VehicleKind.JEEP, 1280, 111));
        assertEquals(427 - 4 - 139, KeyList.left(VehicleKind.JEEP, 427, 139));
        assertEquals(8, KeyList.left(VehicleKind.JEEP, 320, 139), "narrow: there is room");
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

    private List<String> texts(VehicleKind kind, int seat, KeyList.Hook hook) {
        return KeyList.lines(kind, seat, hook, sneak).stream().map(Component::getString).toList();
    }
}
