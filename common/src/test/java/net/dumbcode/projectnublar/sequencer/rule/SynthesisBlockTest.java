package net.dumbcode.projectnublar.sequencer.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** The ids that the menu data sends for the reasons of the Synthesis tab. */
class SynthesisBlockTest {

    @Test
    void everyIdReadsBack() {
        for (SynthesisBlock reason : SynthesisBlock.values()) {
            assertSame(reason, SynthesisBlock.byId(reason.id()), "two reasons share an id");
        }
    }

    @Test
    void anUnknownIdIsWait() {
        assertSame(SynthesisBlock.WAIT, SynthesisBlock.byId(-1));
        assertSame(SynthesisBlock.WAIT, SynthesisBlock.byId(12));
    }

    /** A menu with no data yet reads 0, which must never read as "can start". */
    @Test
    void idZeroIsWaitAndNeverNone() {
        assertSame(SynthesisBlock.WAIT, SynthesisBlock.byId(0));
        assertEquals(0, SynthesisBlock.WAIT.id());
        assertEquals(1, SynthesisBlock.NONE.id());
    }
}
