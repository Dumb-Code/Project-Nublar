package net.dumbcode.projectnublar.client.sequencer.screen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import net.dumbcode.projectnublar.api.gene.GeneGroup;
import net.dumbcode.projectnublar.api.gene.GeneKind;
import net.dumbcode.projectnublar.api.gene.Genes;
import net.dumbcode.projectnublar.client.widget.GeneButton;
import org.junit.jupiter.api.Test;

/** The sliders of the Edit tab's Basic view, and the gene buttons of its Advanced view. */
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

    /**
     * Cat and sheep DNA make stress tolerance unlockable, and the old page has no control for it: a
     * click on its button opens nothing and writes nothing, instead of a crash.
     */
    @Test
    void aClickOnAGeneWithNoOldControlOpensNothing() {
        Genes.Gene stressTolerance =
                new Genes.Gene("stress_tolerance", GeneGroup.BEHAVIOUR, GeneKind.NUMBER);

        assertFalse(GeneButton.opensControl(stressTolerance));
        assertFalse(GeneButton.opensControl(null));
    }
}
