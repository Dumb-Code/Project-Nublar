package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The sliders of the Edit tab's Basic view. */
class LegacyEditPageTest {
    @Test
    void theBasePickerShowsWithNoDnaOfTheBaseDinosaur() {
        assertEquals(1, LegacyEditPage.sliderCount(0));
        assertEquals(1, LegacyEditPage.sliderCount(0.3));
    }

    @Test
    void moreDnaOfTheBaseDinosaurShowsMoreSliders() {
        assertEquals(2, LegacyEditPage.sliderCount(0.45));
        assertEquals(3, LegacyEditPage.sliderCount(0.5));
        assertEquals(9, LegacyEditPage.sliderCount(1));
    }
}
