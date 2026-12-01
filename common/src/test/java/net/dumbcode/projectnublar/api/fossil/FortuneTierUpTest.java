package net.dumbcode.projectnublar.api.fossil;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FortuneTierUpTest {
    @Test
    void fortuneThreeIs22Point5Percent() {
        assertEquals(Quality.PRISTINE, FortuneTierUp.apply(Quality.COMMON, 3, 0.075, 0.224));
        assertEquals(Quality.COMMON, FortuneTierUp.apply(Quality.COMMON, 3, 0.075, 0.225));
    }

    @Test
    void pristineStays() {
        assertEquals(Quality.PRISTINE, FortuneTierUp.apply(Quality.PRISTINE, 3, 0.075, 0));
    }

    @Test
    void noFortuneNeverRaises() {
        assertEquals(Quality.COMMON, FortuneTierUp.apply(Quality.COMMON, 0, 0.075, 0));
    }
}
