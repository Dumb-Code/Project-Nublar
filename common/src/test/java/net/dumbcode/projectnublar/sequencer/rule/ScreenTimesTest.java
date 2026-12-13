package net.dumbcode.projectnublar.sequencer.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ScreenTimesTest {
    @Test
    void motionWindowsUseGameTicksAndExcludeTheirEnd() {
        assertEquals(14, ScreenTimes.TURN_OFF);
        assertEquals(10, ScreenTimes.HOUSING_FADE);
        assertEquals(15, ScreenTimes.POWER_UP);
        assertEquals(24, ScreenTimes.METER_LOAD);
        assertTrue(ScreenTimes.inPowerMotion(false, 0, 0));
        assertTrue(ScreenTimes.inPowerMotion(false, 100, 113));
        assertFalse(ScreenTimes.inPowerMotion(false, 100, 114));
        assertTrue(ScreenTimes.inPowerMotion(true, 100, 114));
        assertFalse(ScreenTimes.inPowerMotion(true, 100, 115));
        assertFalse(ScreenTimes.inPowerMotion(true, -1, 0));
        assertTrue(ScreenTimes.inPowerMotion(false, 101, 100));
    }

    @Test
    void powerUpStartsInMotionWhenTheClientClockIsTwoTicksBehind() {
        assertTrue(ScreenTimes.inPowerMotion(true, 102, 100));
    }
}
