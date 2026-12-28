package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * One press of a vehicle key is one action, and the key comes up once after it. The events come in
 * as {@code KeyboardHandler} hands them on: a press and each repeat set the key down and count a
 * click, a release sets it up.
 */
class VehicleKeysTest {
    private static final VehicleKeys.ActionKey SEAT = (VehicleKeys.ActionKey) VehicleKeys.SEAT;
    private static final InputConstants.Key BUTTON = SEAT.getDefaultKey();

    @AfterEach
    void letGo() {
        KeyMapping.releaseAll();
        SEAT.takePresses();
        SEAT.takeRelease();
    }

    @Test
    void aHeldKeyIsOnePress() {
        pressOrRepeat();
        assertEquals(1, SEAT.takePresses(), "the tick of the press");
        for (int tick = 0; tick < 40; tick++) {
            pressOrRepeat();
            pressOrRepeat();
            assertEquals(0, SEAT.takePresses(), "repeats in tick " + tick);
        }
    }

    @Test
    void aKeyLetGoAndPressedAgainBetweenTwoTicksIsASecondPress() {
        pressOrRepeat();
        assertEquals(1, SEAT.takePresses());
        KeyMapping.set(BUTTON, false);
        pressOrRepeat();
        assertEquals(1, SEAT.takePresses());
    }

    /** Also after a second in which the system has repeated the key. */
    @Test
    void aSecondPressAfterALongHoldCountsToo() {
        pressOrRepeat();
        for (int tick = 0; tick < 20; tick++) {
            pressOrRepeat();
            SEAT.takePresses();
        }
        pressOrRepeat();
        KeyMapping.set(BUTTON, false);
        pressOrRepeat();
        assertEquals(1, SEAT.takePresses());
    }

    @Test
    void twoPressesInOneTickAreTwoActions() {
        pressOrRepeat();
        KeyMapping.set(BUTTON, false);
        pressOrRepeat();
        KeyMapping.set(BUTTON, false);
        assertEquals(2, SEAT.takePresses());
        assertEquals(0, SEAT.takePresses(), "each press counts once");
    }

    /** {@code KeyMapping.setAll} sets the keys down that are held while a screen closes. */
    @Test
    void aKeyHeldWhileAScreenClosesIsNoPress() {
        pressOrRepeat();
        KeyMapping.releaseAll();
        assertEquals(0, SEAT.takePresses(), "a screen has opened");
        SEAT.setDown(true);
        assertEquals(0, SEAT.takePresses(), "the screen has closed");
        pressOrRepeat();
        assertEquals(0, SEAT.takePresses(), "a repeat after that");
    }

    @Test
    void aHeldKeyComesUpOnceWhenItIsLetGo() {
        pressOrRepeat();
        SEAT.takePresses();
        for (int tick = 0; tick < 40; tick++) {
            pressOrRepeat();
            SEAT.takePresses();
            assertFalse(SEAT.takeRelease(), "it is held in tick " + tick);
        }
        KeyMapping.set(BUTTON, false);
        assertEquals(0, SEAT.takePresses());
        assertTrue(SEAT.takeRelease());
        assertFalse(SEAT.takeRelease(), "each press comes up once");
    }

    @Test
    void aTapInsideOneTickIsAPressAndARelease() {
        pressOrRepeat();
        KeyMapping.set(BUTTON, false);
        assertEquals(1, SEAT.takePresses());
        assertTrue(SEAT.takeRelease());
    }

    /** The chat opens while the horn sounds. The key that is still held then is no new press. */
    @Test
    void aScreenThatOpensLetsTheKeyGo() {
        pressOrRepeat();
        SEAT.takePresses();
        KeyMapping.releaseAll();
        SEAT.takePresses();
        assertTrue(SEAT.takeRelease());
        SEAT.setDown(true);
        assertEquals(0, SEAT.takePresses());
        SEAT.setDown(false);
        assertFalse(SEAT.takeRelease(), "nobody was told of a press");
    }

    private static void pressOrRepeat() {
        KeyMapping.set(BUTTON, true);
        KeyMapping.click(BUTTON);
    }
}
