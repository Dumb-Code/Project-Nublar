package net.dumbcode.projectnublar.processor.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WaterGaugeTest {
    @Test
    void theFillFollowsTheAmount() {
        assertEquals(0, WaterGauge.fillRows(0, 2000, 46));
        assertEquals(23, WaterGauge.fillRows(1000, 2000, 46));
        assertEquals(46, WaterGauge.fillRows(2000, 2000, 46));
        assertEquals(1, WaterGauge.fillRows(1, 2000, 46));
        assertEquals(46, WaterGauge.fillRows(8000, 2000, 46));
    }

    @Test
    void theNotchMarksOneRun() {
        assertEquals(6, WaterGauge.notchRow(250, 2000, 46));
        assertEquals(0, WaterGauge.notchRow(0, 2000, 46));
    }

    @Test
    void theNotchIsLowBelowOneRun() {
        assertTrue(WaterGauge.isLow(249, 250));
        assertFalse(WaterGauge.isLow(250, 250));
        assertFalse(WaterGauge.isLow(0, 0));
    }
}
