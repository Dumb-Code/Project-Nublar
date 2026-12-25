package net.dumbcode.projectnublar.client.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.processor.rule.ProcessorStatus;
import org.junit.jupiter.api.Test;

class ProcessorScreenTest {
    @Test
    void doneHasNoArrowGlowEvenOnTheLastPaidTick() {
        TestBootstrap.ensure();
        var running = ProcessorStatus.of(true, true, true, true, true, 0);
        assertTrue(ProcessorScreen.showsArrowGlow(true, running));
        assertFalse(ProcessorScreen.showsArrowGlow(false, running));
        var finished = ProcessorStatus.of(true, true, true, false, true, 0);
        assertEquals(ProcessorStatus.Kind.DONE, finished);
        assertFalse(ProcessorScreen.showsArrowGlow(true, finished));
        assertFalse(ProcessorScreen.showsArrowGlow(false, finished));
    }
}
