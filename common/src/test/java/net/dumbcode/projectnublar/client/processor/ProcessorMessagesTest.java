package net.dumbcode.projectnublar.client.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.client.processor.ProcessorMessages.Change;
import org.junit.jupiter.api.Test;

class ProcessorMessagesTest {
    private final ProcessorMessages messages = new ProcessorMessages(0.3, 2.4);

    @Test
    void firstSynchronizedReadingEnablesGuidanceWithoutAnnouncingExistingWaterOrTubes() {
        assertEquals(Change.NONE, messages.read(0, 0, false, 0));
        assertFalse(messages.hasReadings());
        assertEquals(Change.NONE, messages.read(500, 2000, true, 1));
        assertTrue(messages.hasReadings());
    }

    @Test
    void whatCameWhileTheProcessorWasAwayGivesNoMessage() {
        messages.read(0, 2000, false, 0);
        messages.settled(1);
        assertEquals(Change.NONE, messages.read(1000, 2000, true, 1));
        assertTrue(messages.hasReadings());

        messages.settled(1);
        assertEquals(Change.WATER, messages.read(1050, 2000, false, 2), "the next rise is news");
        assertEquals(50, messages.waterGainMb());
        assertEquals(Change.TUBE, messages.read(1050, 2000, true, 3), "the next tube is news");
    }

    @Test
    void tubeDropsLaterWaterRisesUntilItExpires() {
        messages.read(0, 2000, false, 0);
        assertEquals(Change.TUBE, messages.read(0, 2000, true, 1));
        assertEquals(Change.NONE, messages.read(50, 2000, false, 1.05));
        assertEquals(Change.NONE, messages.read(100, 2000, false, 3.39));
        assertEquals(Change.WATER, messages.read(150, 2000, false, 3.41));
        assertEquals(50, messages.waterGainMb());
    }

    @Test
    void aTubeReplacesWaterEvenIfWaterRisesInTheSameReading() {
        messages.read(0, 2000, false, 0);
        assertEquals(Change.WATER, messages.read(50, 2000, false, 1));
        assertEquals(Change.TUBE, messages.read(100, 2000, true, 1.05));
        assertEquals(1.05, messages.startedAtSeconds(), 1e-9);
    }

    @Test
    void risesJoinWithoutRestartingTheSlideAndExtendTheStay() {
        messages.read(0, 2000, false, 0);
        assertEquals(Change.WATER, messages.read(50, 2000, false, 1));
        assertEquals(Change.WATER, messages.read(100, 2000, false, 1.1));
        assertEquals(100, messages.waterGainMb());
        assertEquals(1, messages.startedAtSeconds(), 1e-9);
        assertEquals(Change.WATER, messages.read(150, 2000, false, 3.3));
        assertEquals(150, messages.waterGainMb());
        assertEquals(3, messages.startedAtSeconds(), 1e-9);
        assertEquals(Change.WATER, messages.read(200, 2000, false, 5.39));
        assertEquals(200, messages.waterGainMb());
    }

    @Test
    void aRiseAfterExpiryStartsAFreshSlideAndAmount() {
        messages.read(0, 2000, false, 0);
        messages.read(50, 2000, false, 1);
        assertEquals(Change.WATER, messages.read(75, 2000, false, 3.41));
        assertEquals(25, messages.waterGainMb());
        assertEquals(3.41, messages.startedAtSeconds(), 1e-9);
    }
}
